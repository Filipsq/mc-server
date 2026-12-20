package pl.mchosting.server.legendy;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import pl.mchosting.server.legendy.Expedition.Member;

/**
 * Guild data of Legends (see "Gildie: dane" in docs/legendy-przebudowa.md): one properties file.
 * Every change happens in memory on the main thread in one step (a deposit takes from the wallet and
 * adds to the treasury together); the file is written by the writer thread, newest state last.
 */
final class Guilds {
    // Kept for older callers; the tree logic lives in GuildTree.
    static final int[] COST = GuildTree.COST;
    static final String[] BRANCH = {
        "Furia • +3% obrażeń broni", "Bastion • +3 osłony na salę", "Więź • +5% mocy aktywnej pomocników"
    };
    static final String[] CROWNS = {
        "Rozpęd • krytyk daje 10 energii",
        "Aegis • perfekcyjny unik daje 12 osłony",
        "Rezonans • kombinacja odnawia moc broni"
    };
    static final String[] TITLES = GuildTree.TITLES;
    /** How long an invitation stays valid. */
    static final long INVITE_MILLIS = 5 * 60_000L;

    private static final Logger LOG = Logger.getLogger("Legendy");

    final Properties data = new Properties();
    final Path file;
    private final ExecutorService writer;
    private final AtomicReference<Properties> queued = new AtomicReference<>();

    /** Invitation from {@code inviter} (leader or deputy) to {@code guild}, valid until {@code until}. */
    record Invite(String guild, UUID leader, long until) {}

    /** Invitations per invited player, newest last, by guild. */
    final Map<UUID, Map<String, Invite>> pending = new HashMap<>();

    /** Opens the main Legends menu (set by the plugin). */
    Consumer<Member> legends = m -> m.player.closeInventory();
    /** Whether a player is in Legends right now (set by the plugin). */
    Predicate<UUID> playing = id -> Bukkit.getPlayer(id) != null;

    enum Role {
        LEADER("Lider"),
        OFFICER("Zastępca"),
        MEMBER("Członek"),
        NONE("Bez gildii");

        final String label;

        Role(String label) {
            this.label = label;
        }
    }

    /** Saves synchronously (tests). */
    Guilds(Path file) {
        this(file, null);
    }

    /** Saves on {@code writer} (null: synchronously, errors thrown). */
    Guilds(Path file, ExecutorService writer) {
        this.file = file;
        this.writer = writer;
        if (Files.exists(file))
            try (var in = Files.newInputStream(file)) {
                data.load(in);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
    }

    // ------------------------------------------------------------------------------------------
    // Storage

    void commit(Map<String, String> changes) {
        data.putAll(changes);
        Properties snapshot = new Properties();
        snapshot.putAll(data);
        if (writer == null) {
            write(snapshot);
            return;
        }
        if (queued.getAndSet(snapshot) == null) writer.execute(this::writeQueued);
    }

    private void writeQueued() {
        Properties next = queued.getAndSet(null);
        if (next == null) return;
        try {
            write(next);
        } catch (UncheckedIOException e) {
            LOG.log(Level.SEVERE, "Could not save guilds.properties", e);
        }
    }

    private void write(Properties next) {
        Path tmp = file.resolveSibling("guilds.tmp");
        try {
            Files.createDirectories(file.getParent());
            try (var out = Files.newOutputStream(tmp)) {
                next.store(out, "Legendy");
            }
            Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Waits for the last save (plugin shutdown). */
    void close() {
        if (writer == null) return;
        writer.shutdown();
        try {
            if (!writer.awaitTermination(10, TimeUnit.SECONDS)) LOG.severe("Guild save did not finish in 10 s");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        writeQueued();
    }

    long amount(String key) {
        return GuildLedger.number(data.getProperty(key));
    }

    // ------------------------------------------------------------------------------------------
    // Reading

    String guild(UUID id) {
        return data.getProperty("member." + id, "");
    }

    boolean exists(String g) {
        return !g.isEmpty() && !data.getProperty("owner." + g, "").isEmpty();
    }

    boolean owner(String g, UUID id) {
        return id.toString().equals(data.getProperty("owner." + g));
    }

    UUID leader(String g) {
        String value = data.getProperty("owner." + g, "");
        try {
            return value.isEmpty() ? null : UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    Role role(String g, UUID id) {
        if (g.isEmpty() || !g.equals(guild(id))) return Role.NONE;
        if (owner(g, id)) return Role.LEADER;
        return "1".equals(data.getProperty("officer." + g + "." + id)) ? Role.OFFICER : Role.MEMBER;
    }

    boolean canInvite(String g, UUID id) {
        Role r = role(g, id);
        return r == Role.LEADER || r == Role.OFFICER;
    }

    /** Leader: anyone but self; deputy: ordinary members only. */
    boolean canKick(String g, UUID actor, UUID target) {
        if (actor.equals(target) || role(g, target) == Role.NONE) return false;
        Role r = role(g, actor);
        return r == Role.LEADER || r == Role.OFFICER && role(g, target) == Role.MEMBER;
    }

    static boolean available(int mask, int index) {
        return GuildTree.available(mask, index);
    }

    int mask(String g) {
        return (int) amount("tree." + g);
    }

    boolean crown(UUID id, int branch) {
        return GuildTree.owned(mask(guild(id)), GuildTree.index(branch, GuildTree.CROWN));
    }

    int rank(UUID id, int branch) {
        return GuildTree.rank(mask(guild(id)), branch);
    }

    long given(String g, UUID id) {
        return amount("given." + g + "." + id);
    }

    long spent(String g) {
        return GuildTree.spent(mask(g));
    }

    long bank(String g) {
        return amount("bank." + g);
    }

    long wallet(UUID id) {
        return amount("points." + id);
    }

    /** Shared goal: node index or -1. */
    int goal(String g) {
        long value = GuildLedger.number(data.getProperty("goal." + g, "-1"));
        String raw = data.getProperty("goal." + g, "");
        if (raw.isEmpty() || value < 0 || value >= GuildTree.SIZE) return -1;
        return GuildTree.owned(mask(g), (int) value) ? -1 : (int) value;
    }

    /** Current members: leader first, then deputies, then by deposits and name. */
    List<UUID> members(String g) {
        if (g.isEmpty()) return List.of();
        return data.stringPropertyNames().stream()
                .filter(k -> k.startsWith("member.") && g.equals(data.getProperty(k)))
                .map(k -> UUID.fromString(k.substring(7)))
                .sorted(Comparator.comparingLong((UUID id) -> given(g, id))
                        .reversed()
                        .thenComparing(UUID::toString))
                .toList();
    }

    List<UUID> roster(String g) {
        List<UUID> out = new ArrayList<>(members(g));
        out.sort(Comparator.comparingInt((UUID id) -> role(g, id).ordinal()));
        return out;
    }

    String name(UUID id) {
        String saved = data.getProperty("name." + id);
        if (saved != null) return saved;
        String cached = Bukkit.getOfflinePlayer(id).getName();
        return cached == null ? id.toString().substring(0, 8) : cached;
    }

    /** Name for the chronicle without touching Bukkit. */
    String savedName(UUID id) {
        return data.getProperty("name." + id, id.toString().substring(0, 8));
    }

    void remember(Member m) {
        UUID id = m.player.getUniqueId();
        if (!m.player.getName().equals(data.getProperty("name." + id)))
            commit(Map.of("name." + id, m.player.getName()));
    }

    // ------------------------------------------------------------------------------------------
    // Chronicle

    /** Adds an entry in the new format to {@code updates} and commits everything together. */
    void log(
            String g,
            Chronicle.Type type,
            UUID id,
            String player,
            long amount,
            String detail,
            Map<String, String> updates) {
        long n = amount("seq." + g) + 1;
        updates.put("seq." + g, "" + n);
        if (amount("logFrom." + g) <= 0) updates.put("logFrom." + g, "" + n);
        updates.put(
                "log." + g + "." + n % Chronicle.RING,
                Chronicle.format(n, System.currentTimeMillis() / 1000, type, id, player, amount, detail));
        commit(updates);
    }

    private void log(String g, Chronicle.Type type, UUID id, long amount, String detail, Map<String, String> updates) {
        log(g, type, id, id == null ? "" : savedName(id), amount, detail, updates);
    }

    /** Readable chronicle entries, newest first (old and new format). */
    List<Chronicle.Entry> chronicle(String g) {
        long seq = amount("seq." + g), from = amount("logFrom." + g);
        List<Chronicle.Entry> out = new ArrayList<>();
        for (long n : Chronicle.readable(seq, from)) {
            Chronicle.Entry entry;
            if (Chronicle.isNew(n, from)) {
                String text = data.getProperty("log." + g + "." + n % Chronicle.RING);
                entry = text == null ? null : Chronicle.parse(n, text);
            } else {
                String text = data.getProperty("event." + g + "." + n % Chronicle.OLD_RING);
                entry = text == null ? null : Chronicle.parseOld(n, text);
            }
            if (entry != null) out.add(entry);
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------
    // Changes (all on the main thread)

    /** Leader transfers power ({@code transfer}) or the actor removes {@code target} from the guild. */
    boolean manage(UUID actor, String g, UUID target, boolean transfer) {
        if (!guild(actor).equals(g) || !guild(target).equals(g) || actor.equals(target)) return false;
        var updates = new HashMap<String, String>();
        if (transfer) {
            if (!owner(g, actor)) return false;
            updates.put("owner." + g, target.toString());
            updates.put("officer." + g + "." + target, "");
            updates.put("officer." + g + "." + actor, "1");
            log(g, Chronicle.Type.LEADER, actor, 0, savedName(target), updates);
        } else {
            if (!canKick(g, actor, target)) return false;
            updates.put("member." + target, "");
            updates.put("officer." + g + "." + target, "");
            log(g, Chronicle.Type.KICK, actor, 0, savedName(target), updates);
        }
        notify(g, "<#F6C453>Gildia • " + (transfer ? "nowy lider: " : "usunięto: ") + "<#F1F5FF><who>", target);
        return true;
    }

    /** Leader gives or takes the deputy rank. */
    boolean promote(UUID leader, String g, UUID target, boolean officer) {
        if (!owner(g, leader) || role(g, target) != (officer ? Role.MEMBER : Role.OFFICER)) return false;
        var updates = new HashMap<String, String>();
        updates.put("officer." + g + "." + target, officer ? "1" : "");
        log(g, officer ? Chronicle.Type.OFFICER : Chronicle.Type.DEMOTE, leader, 0, savedName(target), updates);
        return true;
    }

    boolean leave(UUID id) {
        String g = guild(id);
        if (g.isEmpty() || owner(g, id)) return false;
        var updates = new HashMap<String, String>();
        updates.put("member." + id, "");
        updates.put("officer." + g + "." + id, "");
        log(g, Chronicle.Type.LEAVE, id, 0, "", updates);
        return true;
    }

    /** Admin test command: adds (or takes) guild points in a player's own wallet. Returns the new balance. */
    long addPoints(UUID id, long value) {
        String wallet = "points." + id;
        long total = Math.max(0, Math.addExact(amount(wallet), value));
        commit(Map.of(wallet, "" + total));
        return total;
    }

    GuildLedger.Check checkDeposit(UUID id, long value) {
        String g = guild(id);
        return GuildLedger.deposit(exists(g), value, wallet(id), bank(g), given(g, id));
    }

    /** Moves {@code value} PG from the player's wallet to the guild treasury in one step. */
    boolean donate(UUID id, long value) {
        if (checkDeposit(id, value) != GuildLedger.Check.OK) return false;
        String g = guild(id), wallet = "points." + id, bank = "bank." + g;
        long before = amount(bank), after = before + value;
        var changes = new HashMap<String, String>();
        changes.put(wallet, "" + (amount(wallet) - value));
        changes.put(bank, "" + after);
        changes.put("given." + g + "." + id, "" + (given(g, id) + value));
        int goal = goal(g);
        log(g, Chronicle.Type.DEPOSIT, id, value, "", changes);
        if (goal >= 0 && before < GuildTree.cost(goal) && after >= GuildTree.cost(goal))
            log(g, Chronicle.Type.GOAL_FUNDED, null, "", GuildTree.cost(goal), GuildTree.label(goal), new HashMap<>());
        return true;
    }

    /** Buys node {@code index}: only the leader, only when available and paid for (checked now). */
    boolean buy(UUID id, int index) {
        String g = guild(id), tree = "tree." + g, bank = "bank." + g;
        int mask = mask(g);
        if (index < 0
                || index >= GuildTree.SIZE
                || !owner(g, id)
                || !GuildTree.available(mask, index)
                || amount(bank) < GuildTree.cost(index)) return false;
        var changes = new HashMap<String, String>();
        changes.put(tree, "" + (mask | (1 << index)));
        changes.put(bank, "" + (amount(bank) - GuildTree.cost(index)));
        if (goal(g) == index) changes.put("goal." + g, "");
        log(g, Chronicle.Type.UPGRADE, id, GuildTree.cost(index), GuildTree.label(index), changes);
        notify(g, "<#64E99B>Gildia • nowe ulepszenie: <#F1F5FF>" + GuildTree.label(index), null);
        return true;
    }

    /** Leader or deputy marks the next shared goal ({@code -1} clears it). */
    boolean setGoal(UUID id, int index) {
        String g = guild(id);
        if (!canInvite(g, id) || index >= GuildTree.SIZE || index >= 0 && GuildTree.owned(mask(g), index)) return false;
        var changes = new HashMap<String, String>();
        changes.put("goal." + g, index < 0 ? "" : "" + index);
        if (index >= 0) log(g, Chronicle.Type.GOAL_SET, id, GuildTree.cost(index), GuildTree.label(index), changes);
        else commit(changes);
        return true;
    }

    static boolean validName(String name) {
        return name.matches("[a-z0-9_]{3,16}");
    }

    /** Creates guild {@code name} led by {@code id}; false when taken, invalid or already in a guild. */
    boolean create(UUID id, String name) {
        if (!guild(id).isEmpty() || !validName(name) || data.containsKey("owner." + name)) return false;
        pending.remove(id);
        log(
                name,
                Chronicle.Type.FOUNDED,
                id,
                0,
                "",
                new HashMap<>(Map.of("owner." + name, id.toString(), "member." + id, name)));
        return true;
    }

    /** Sends an invitation; returns null when sent, else the reason in Polish. */
    String invite(UUID inviter, Player friend) {
        String g = guild(inviter);
        if (!canInvite(g, inviter)) return "Zapraszać mogą lider i zastępcy.";
        if (friend == null) return "Ten gracz nie jest online.";
        if (friend.getUniqueId().equals(inviter)) return "Nie możesz zaprosić siebie.";
        if (!guild(friend.getUniqueId()).isEmpty()) return "Ten gracz ma już gildię.";
        pending.computeIfAbsent(friend.getUniqueId(), k -> new LinkedHashMap<>())
                .put(g, new Invite(g, inviter, System.currentTimeMillis() + INVITE_MILLIS));
        friend.sendMessage(LegendStyle.text(
                        "<#F6C453>Gildia <#F1F5FF><guild></#F1F5FF> zaprasza cię (od <who>). ",
                        Placeholder.unparsed("guild", g),
                        Placeholder.unparsed("who", savedName(inviter)))
                .append(LegendStyle.text("<#64E99B>[Dołącz]")
                        .clickEvent(
                                net.kyori.adventure.text.event.ClickEvent.runCommand("/legendy gildia dolacz " + g)))
                .append(LegendStyle.text(" "))
                .append(LegendStyle.text("<#FF6464>[Odrzuć]")
                        .clickEvent(
                                net.kyori.adventure.text.event.ClickEvent.runCommand("/legendy gildia odrzuc " + g)))
                .append(LegendStyle.text(" <#9AA8C4>• ważne 5 min, przyjmij w Legendach")));
        return null;
    }

    /** Valid invitations of a player, newest first (expired ones are dropped). */
    List<Invite> invites(UUID id) {
        Map<String, Invite> map = pending.get(id);
        if (map == null) return List.of();
        long now = System.currentTimeMillis();
        map.values().removeIf(i -> i.until() < now || !exists(i.guild()) || !canInvite(i.guild(), i.leader()));
        if (map.isEmpty()) pending.remove(id);
        List<Invite> out = new ArrayList<>(map.values());
        java.util.Collections.reverse(out);
        return out;
    }

    /** Accepts the invitation of {@code g} (or the newest when empty). */
    boolean join(UUID id, String g) {
        if (!guild(id).isEmpty()) return false;
        List<Invite> list = invites(id);
        Invite invite = list.stream()
                .filter(i -> g.isEmpty() || i.guild().equals(g))
                .findFirst()
                .orElse(null);
        if (invite == null) return false;
        pending.remove(id);
        log(invite.guild(), Chronicle.Type.JOIN, id, 0, "", new HashMap<>(Map.of("member." + id, invite.guild())));
        notify(invite.guild(), "<#64E99B>Gildia • dołącza <#F1F5FF><who>", id);
        return true;
    }

    void decline(UUID id, String g) {
        Map<String, Invite> map = pending.get(id);
        if (map != null) {
            map.remove(g);
            if (map.isEmpty()) pending.remove(id);
        }
    }

    /** A message to the guild's members who play Legends now ({@code <who>} = the nick of {@code who}). */
    void notify(String g, String miniMessage, UUID who) {
        send(g, miniMessage, who, null);
    }

    /** Like {@link #notify}, without the player {@code who} (who already got their own message). */
    void notifyOthers(String g, String miniMessage, UUID who) {
        send(g, miniMessage, who, who);
    }

    private void send(String g, String miniMessage, UUID who, UUID skip) {
        if (Bukkit.getServer() == null) return; // tests
        TagResolver resolver = Placeholder.unparsed("who", who == null ? "" : savedName(who));
        for (UUID id : members(g)) {
            Player p = Bukkit.getPlayer(id);
            if (p != null && !id.equals(skip) && playing.test(id))
                p.sendMessage(LegendStyle.text(miniMessage, resolver));
        }
    }

    // ------------------------------------------------------------------------------------------
    // Commands: /legendy gildia [akcja]

    void command(Member m, String input) {
        UUID id = m.player.getUniqueId();
        String g = guild(id);
        String[] words = input.trim().split(" +", 2);
        String arg = words.length == 2 ? words[1].trim() : "";
        switch (words[0].toLowerCase(Locale.ROOT)) {
            case "stworz" -> {
                String name = arg.toLowerCase(Locale.ROOT);
                if (!create(id, name)) {
                    m.tell(
                            g.isEmpty()
                                    ? "<#FFB454>Wybierz wolną nazwę: 3–16 znaków, małe litery a–z, cyfry lub _."
                                    : "<#FFB454>Możesz należeć tylko do jednej gildii.");
                    return;
                }
                m.player.sendMessage(LegendStyle.text(
                        "<#64E99B>Założono gildię <#F1F5FF><guild></#F1F5FF>!", Placeholder.unparsed("guild", name)));
            }
            case "zapros" -> {
                String reason = invite(id, arg.isEmpty() ? null : Bukkit.getPlayerExact(arg));
                if (reason != null) {
                    m.tell("<#FFB454>" + reason);
                    return;
                }
                m.player.sendMessage(LegendStyle.text(
                        "<#64E99B>Wysłano zaproszenie do <#F1F5FF><who></#F1F5FF>.", Placeholder.unparsed("who", arg)));
                return;
            }
            case "dolacz" -> {
                if (!join(id, arg.toLowerCase(Locale.ROOT))) {
                    m.tell("<#FFB454>Potrzebujesz ważnego zaproszenia i nie możesz mieć gildii.");
                    return;
                }
            }
            case "odrzuc" -> decline(id, arg.toLowerCase(Locale.ROOT));
            case "odejdz" -> {
                if (owner(g, id)) {
                    m.tell("<#FFB454>Najpierw przekaż przywództwo (Członkowie → profil → Przekaż).");
                    return;
                }
                leave(id);
            }
            case "lider" -> {
                var other = Bukkit.getPlayerExact(arg);
                if (!owner(g, id) || other == null || !g.equals(guild(other.getUniqueId()))) {
                    m.tell("<#FFB454>Wybierz członka swojej gildii, który jest online.");
                    return;
                }
                manage(id, g, other.getUniqueId(), true);
            }
            case "wplac" -> {
                long value = GuildLedger.parseAmount(arg);
                var check = value < 0 ? GuildLedger.Check.NOT_POSITIVE : checkDeposit(id, value);
                if (check != GuildLedger.Check.OK) {
                    m.tell("<#FFB454>" + check.message + ".");
                    return;
                }
                GuildMenu.of(this, m).confirmDeposit(value, true);
                return;
            }
            default -> {}
        }
        open(m);
    }

    /** Entry point: the guild panel (or the screen for players without a guild). */
    void open(Member m) {
        GuildMenu.of(this, m).open();
    }

    // ------------------------------------------------------------------------------------------
    // Rewards and the world raid

    void reward(List<Member> party, Challenge mode, int level, int day) {
        Map<String, String> changes = new HashMap<>();
        int points = switch (mode) {
            case NORMAL -> 50 + level * 5;
            case NIGHTMARE -> 200 + 10 * level;
            case RAID -> 250;
            case TOWER, RUSH -> 80 + level * 3;
        };
        String raid = "raid." + day;
        if (mode == Challenge.RAID && amount(raid) < Challenge.GOAL) changes.put(raid, "" + (amount(raid) + 1));
        Map<String, List<UUID>> byGuild = new LinkedHashMap<>();
        for (Member m : party) {
            UUID id = m.player.getUniqueId();
            String group = guild(id);
            if (!group.isEmpty()) {
                String key = "bosses." + group + "." + id;
                changes.put(key, "" + (amount(key) + 1));
                changes.put("last." + group + "." + id, "" + Plaza.today());
                byGuild.computeIfAbsent(group, k -> new ArrayList<>()).add(id);
            }
            String wallet = "points." + id;
            changes.put(wallet, "" + (amount(wallet) + points));
            if (mode == Challenge.RAID) changes.put("raidPlayer." + id, "" + day);
        }
        commit(changes);
        String boss = switch (mode) {
            case NORMAL -> "loch " + Atlas.dungeon(level);
            case NIGHTMARE -> "Koszmar, loch " + Atlas.dungeon(level);
            default -> mode.title;
        };
        byGuild.forEach((group, ids) -> log(
                group,
                Chronicle.Type.BOSS,
                ids.size() == 1 ? ids.getFirst() : null,
                String.join(" i ", ids.stream().map(this::savedName).toList()),
                0,
                boss,
                new HashMap<>()));
        for (Member m : party) m.tell("<#F6C453>+" + points + " PG • wpłać je w skarbcu gildii (/legendy gildia)");
    }

    boolean raidReady(Member m) {
        int day = Plaza.today();
        if (amount("raid." + day) < Challenge.GOAL) return true;
        UUID id = m.player.getUniqueId();
        if (amount("raidPlayer." + id) == day && amount("claimed." + id) != day) {
            commit(Map.of("points." + id, "" + (amount("points." + id) + 1000), "claimed." + id, "" + day));
            m.tell("<green>Premia rajdowa • 1000 PG");
        } else m.tell("<yellow>Rajd zakończony. Nowy cel o północy.");
        return false;
    }
}
