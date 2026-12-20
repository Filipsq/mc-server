package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.*;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.bukkit.*;
import pl.mchosting.server.legendy.Expedition.Member;

final class Guilds {
    static final int[] COST = {10000, 25000, 25000, 60000, 90000, 90000, 250000};
    static final int[] OFFSET = {37, 27, 29, 19, 9, 11, 1};
    static final String[] BRANCH = {
        "Furia • +3% obrażeń broni", "Bastion • +3 osłony na salę", "Więź • +5% mocy aktywnej pomocników"
    };
    static final String[] CROWNS = {
        "Rozpęd • krytyk daje 10 energii",
        "Aegis • perfekcyjny unik daje 12 osłony",
        "Rezonans • kombinacja odnawia moc broni"
    };

    boolean crown(UUID id, int branch) {
        return (amount("tree." + guild(id)) & (1L << (branch * 7 + 6))) != 0;
    }

    static final String[] TITLES = {"Iskra", "Lewy szlak", "Prawy szlak", "Splot", "Lewy filar", "Prawy filar", "Korona"
    };
    final Properties data = new Properties();
    final Path file;

    record Invite(String guild, UUID leader, long until) {}

    final Map<UUID, Invite> pending = new HashMap<>();

    Guilds(Path file) {
        this.file = file;
        if (Files.exists(file))
            try (var in = Files.newInputStream(file)) {
                data.load(in);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
    }

    void commit(Map<String, String> changes) {
        Properties next = new Properties();
        next.putAll(data);
        next.putAll(changes);
        Path tmp = file.resolveSibling("guilds.tmp");
        try {
            Files.createDirectories(file.getParent());
            try (var out = Files.newOutputStream(tmp)) {
                next.store(out, "Legendy");
            }
            Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            data.putAll(changes);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    long amount(String key) {
        return Long.parseLong(data.getProperty(key, "0"));
    }

    String guild(UUID id) {
        return data.getProperty("member." + id, "");
    }

    boolean owner(String g, UUID id) {
        return id.toString().equals(data.getProperty("owner." + g));
    }

    static boolean available(int mask, int index) {
        int local = index % 7, branch = mask >> (index / 7 * 7);
        if ((mask & (1 << index)) != 0) return false;
        return switch (local) {
            case 0 -> true;
            case 1, 2 -> (branch & 1) != 0;
            case 3 -> (branch & 6) != 0;
            case 4, 5 -> (branch & 8) != 0;
            default -> (branch & 48) == 48;
        };
    }

    int rank(UUID id, int branch) {
        return Integer.bitCount(((int) amount("tree." + guild(id)) >> (branch * 7)) & 127);
    }

    long given(String g, UUID id) {
        return amount("given." + g + "." + id);
    }

    long spent(String g) {
        int mask = (int) amount("tree." + g);
        long sum = 0;
        for (int i = 0; i < 21; i++) if ((mask & (1 << i)) != 0) sum += COST[i % 7];
        return sum;
    }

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

    String name(UUID id) {
        String saved = data.getProperty("name." + id);
        if (saved != null) return saved;
        String cached = Bukkit.getOfflinePlayer(id).getName();
        return cached == null ? id.toString().substring(0, 8) : cached;
    }

    void remember(Member m) {
        UUID id = m.player.getUniqueId();
        if (!m.player.getName().equals(data.getProperty("name." + id)))
            commit(Map.of("name." + id, m.player.getName()));
    }

    void logChange(String g, UUID id, String action, Map<String, String> updates) {
        long n = amount("seq." + g) + 1;
        updates.put("seq." + g, "" + n);
        String time = java.time.ZonedDateTime.now(java.time.ZoneId.of("Europe/Warsaw"))
                .format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"));
        updates.put(
                "event." + g + "." + n % 90,
                time + " • " + data.getProperty("name." + id, id.toString().substring(0, 8)) + " • " + action);
        commit(updates);
    }

    boolean manage(UUID leader, String g, UUID target, boolean transfer) {
        if (!owner(g, leader) || !guild(leader).equals(g) || !guild(target).equals(g) || leader.equals(target))
            return false;
        var updates = new HashMap<String, String>();
        if (transfer) updates.put("owner." + g, target.toString());
        else updates.put("member." + target, "");
        logChange(
                g,
                leader,
                (transfer ? "Przekazanie władzy • " : "Usunięcie • ")
                        + data.getProperty("name." + target, target.toString()),
                updates);
        return true;
    }

    /** Admin test command: adds (or takes) guild points in a player's own wallet. Returns the new balance. */
    long addPoints(UUID id, long value) {
        String wallet = "points." + id;
        long total = Math.max(0, Math.addExact(amount(wallet), value));
        commit(Map.of(wallet, "" + total));
        return total;
    }

    boolean donate(UUID id, long value) {
        String g = guild(id), wallet = "points." + id, bank = "bank." + g;
        if (g.isEmpty() || value <= 0 || amount(wallet) < value) return false;
        var changes = new HashMap<String, String>();
        changes.put(wallet, "" + (amount(wallet) - value));
        changes.put(bank, "" + Math.addExact(amount(bank), value));
        changes.put("given." + g + "." + id, "" + Math.addExact(given(g, id), value));
        logChange(g, id, "+" + value + " PG", changes);
        return true;
    }

    boolean buy(UUID id, int index) {
        String g = guild(id), tree = "tree." + g, bank = "bank." + g;
        int mask = (int) amount(tree);
        if (!owner(g, id) || !available(mask, index) || amount(bank) < COST[index % 7]) return false;
        var changes = new HashMap<String, String>();
        changes.put(tree, "" + (mask | (1 << index)));
        changes.put(bank, "" + (amount(bank) - COST[index % 7]));
        logChange(
                g,
                id,
                "−" + COST[index % 7] + " PG • " + BRANCH[index / 7].split(" • ")[0] + " / " + TITLES[index % 7],
                changes);
        return true;
    }

    void command(Member m, String input) {
        UUID id = m.player.getUniqueId();
        String g = guild(id);
        String[] words = input.trim().split(" +");
        String arg = words.length == 2 ? words[1] : "";
        switch (words[0]) {
            case "stworz" -> {
                String name = arg.toLowerCase(Locale.ROOT);
                if (!g.isEmpty() || !name.matches("[a-z0-9_]{3,16}") || data.containsKey("owner." + name)) {
                    m.tell("<yellow>Wybierz wolną nazwę 3–16 znaków A–Z, 0–9 lub _. Możesz należeć do jednej gildii.");
                    return;
                }
                logChange(
                        name,
                        id,
                        "Założenie gildii",
                        new HashMap<>(Map.of("owner." + name, id.toString(), "member." + id, name)));
            }
            case "zapros" -> {
                var friend = Bukkit.getPlayerExact(arg);
                if (!owner(g, id)
                        || friend == null
                        || !guild(friend.getUniqueId()).isEmpty()) {
                    m.tell("<yellow>Lider może zaprosić gracza online bez gildii.");
                    return;
                }
                pending.put(friend.getUniqueId(), new Invite(g, id, System.currentTimeMillis() + 60000));
                friend.sendMessage(text(
                        "<gold>Gildia " + g + " zaprasza • w Legendach wpisz /legendy gildia dolacz w ciągu 60 s."));
                m.tell("<green>Zaproszenie wysłane.");
                return;
            }
            case "dolacz" -> {
                Invite invite = pending.remove(id);
                if (!g.isEmpty()
                        || invite == null
                        || !owner(invite.guild(), invite.leader())
                        || invite.until() < System.currentTimeMillis()) {
                    m.tell("<yellow>Potrzebujesz aktualnego zaproszenia i wolnego miejsca na gildię.");
                    return;
                }
                logChange(invite.guild(), id, "Dołączenie", new HashMap<>(Map.of("member." + id, invite.guild())));
            }
            case "odejdz" -> {
                if (owner(g, id)) {
                    m.tell("<yellow>Najpierw przekaż przywództwo przez /legendy gildia lider NICK");
                    return;
                }
                if (!g.isEmpty()) logChange(g, id, "Odejście", new HashMap<>(Map.of("member." + id, "")));
            }
            case "lider" -> {
                var other = Bukkit.getPlayerExact(arg);
                if (!owner(g, id) || other == null || !g.equals(guild(other.getUniqueId()))) {
                    m.tell("<yellow>Wybierz członka swojej gildii online.");
                    return;
                }
                manage(id, g, other.getUniqueId(), true);
            }
            case "wplac" -> {
                if (!arg.matches("[0-9]{1,15}") || !donate(id, Long.parseLong(arg))) {
                    m.tell("<yellow>Sprawdź kwotę, saldo i członkostwo.");
                    return;
                }
            }
            default -> {}
        }
        open(m);
    }

    void open(Member m) {
        new GuildMenu(this, m).home();
    }

    void tree(Member m) {
        UUID id = m.player.getUniqueId();
        String g = guild(id);
        var inv = Bukkit.createInventory(null, 54, text("<gold>Gildia • " + (g.isEmpty() ? "Załóż lub dołącz" : g)));
        int mask = (int) amount("tree." + g);
        for (int i = 0; i < 21; i++) {
            int n = i % 7, branch = i / 7;
            boolean active = (mask & (1 << i)) != 0;
            inv.setItem(
                    OFFSET[n] + 3 * branch,
                    item(
                            active
                                    ? Material.EMERALD
                                    : available(mask, i) ? Material.AMETHYST_SHARD : Material.GRAY_DYE,
                            (active ? "<green>" : "<gold>") + TITLES[n],
                            BRANCH[branch],
                            n == 6 ? CROWNS[branch] : "Premie sumują się od następnej wyprawy",
                            n == 0
                                    ? "Start gałęzi"
                                    : n == 6
                                            ? "Wymaga obu filarów"
                                            : n == 3
                                                    ? "Wymaga dowolnego szlaku"
                                                    : n < 3 ? "Wymaga Iskry" : "Wymaga Splotu",
                            active ? "Aktywne" : "Lider • Shift+LPM za " + COST[n] + " PG"));
        }
        inv.setItem(
                45,
                item(
                        Material.BOOK,
                        "<aqua>/legendy gildia",
                        "stworz NAZWA • zapros NICK • dolacz",
                        "lider NICK • odejdz",
                        "wplac KWOTA • wpłaty są stałe",
                        "Punkty zdobywasz za głównych bossów."));
        inv.setItem(
                47,
                item(
                        Material.GOLD_INGOT,
                        "<gold>Skarbiec • " + amount("bank." + g) + " PG",
                        "Twoje punkty • " + amount("points." + id),
                        "Kliknij, aby wybrać kwotę",
                        "Potwierdź wpłatę w skarbcu"));
        inv.setItem(49, item(Material.NETHER_STAR, "<aqua>Powrót"));
        inv.setItem(51, item(Material.NETHERITE_INGOT, "<red>Wyzwania końcowe", "Kliknij, aby wybrać tryb"));
        m.panel = 9;
        m.menu = inv;
        m.player.openInventory(inv);
    }

    void click(Member m, int slot, boolean shift) {
        UUID id = m.player.getUniqueId();
        if (slot == 47) {
            new GuildMenu(this, m).bank();
            return;
        }
        if (shift)
            for (int i = 0; i < 21; i++)
                if (OFFSET[i % 7] + 3 * (i / 7) == slot && !buy(id, i))
                    m.tell("<yellow>Sprawdź wymagania, skarbiec i uprawnienia lidera.");
        tree(m);
    }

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
        for (Member m : party) {
            UUID id = m.player.getUniqueId();
            String group = guild(id);
            if (!group.isEmpty()) {
                String key = "bosses." + group + "." + id;
                changes.put(key, "" + (amount(key) + 1));
                changes.put("last." + group + "." + id, "" + Plaza.today());
            }
            String wallet = "points." + id;
            changes.put(wallet, "" + (amount(wallet) + points));
            if (mode == Challenge.RAID) changes.put("raidPlayer." + id, "" + day);
        }
        commit(changes);
        for (Member m : party) m.tell("<gold>+" + points + " PG • /legendy gildia wplac KWOTA");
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
