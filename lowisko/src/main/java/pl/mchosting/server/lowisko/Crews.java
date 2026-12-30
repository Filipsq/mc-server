package pl.mchosting.server.lowisko;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Player;
import pl.mchosting.server.api.FriendService;
import pl.mchosting.server.api.UnderConstruction;

/**
 * Brings the crews into the game: who founds one, who comes in and who goes, what is put into the chest and what is bought from
 * it. The rules are in {@link Crew} and {@link Roster}.
 */
final class Crews implements Part {

    /** Ticks in which an invitation can be accepted. */
    private static final int WAITS = 5 * 60 * 20;

    /** Points and who was seen when are saved this often, in ticks; everything else at once. */
    private static final int SAVE = 2 * 60 * 20;

    /** Somebody wants somebody in their crew. */
    record Invitation(UUID crew, UUID by, int at) {}

    private final LowiskoPlugin game;

    /** Whom each player was invited by; only for as long as they play. */
    private final Map<UUID, List<Invitation>> invitations = new HashMap<>();

    /** Crews with something new that can wait until the next save. */
    private final Set<Crew> stale = new HashSet<>();

    /** What the people of the crews look like, as far as they have played since the server started. */
    private final Map<UUID, PlayerProfile> faces = new HashMap<>();

    private CrewStore store;

    /** Null until the files are read. */
    private Roster roster;

    private int now;

    Crews(LowiskoPlugin game) {
        this.game = game;
    }

    // ---------------------------------------------------------------- the files

    @Override
    public void open(World world) {
        store = new CrewStore(
                game.getDataFolder().toPath().resolve("zalogi"), game.journals()::write, game.getLogger());
        game.getServer().getScheduler().runTaskAsynchronously(game, () -> {
            Optional<CrewStore.Found> found = store.read();
            if (found.isPresent() && game.isEnabled()) {
                game.getServer().getScheduler().runTask(game, () -> begin(found.get()));
            }
        });
    }

    private void begin(CrewStore.Found found) {
        roster = new Roster(found.crews(), found.over(), seconds());
        roster.mended().forEach(this::save);
        for (Player player : game.getServer().getOnlinePlayers()) {
            game.journal(player).ifPresent(journal -> enters(player, journal));
        }
    }

    static long seconds() {
        return System.currentTimeMillis() / 1000;
    }

    /** Whether the crews are read already. Until then nobody has one. */
    boolean ready() {
        return roster != null;
    }

    private void save(Crew crew) {
        stale.remove(crew);
        store.put(crew);
        write();
    }

    private void write() {
        // While the server stops no task may be started; then close() writes everything that waits.
        if (game.isEnabled()) {
            game.getServer().getScheduler().runTaskAsynchronously(game, store::write);
        }
    }

    @Override
    public void close() {
        if (roster != null) {
            stale.forEach(store::put);
            stale.clear();
            store.write();
        }
    }

    // ---------------------------------------------------------------- players

    @Override
    public void join(Player player, Journal journal) {
        if (roster != null) {
            enters(player, journal);
        }
    }

    private void enters(Player player, Journal journal) {
        UUID id = player.getUniqueId();
        Roster.Settled settled = roster.settle(id, journal);
        if (settled.older()) {
            game.getLogger().warning("Dziennik gracza " + player.getName() + " jest starszy niż jego załoga.");
        }
        if (settled.refund() > 0) {
            game.getLogger()
                    .warning("Załoga gracza " + player.getName() + " nie zdążyła się zapisać, zwrot: "
                            + settled.refund());
            player.sendMessage(Texts.text("<#ffc93c>⚓ <white>Załoga nie zdążyła się zapisać. Wraca do Ciebie "
                    + Words.shells(settled.refund()) + "."));
        }
        game.save(player);
        settled.crews().forEach(this::save);
        roster.of(id).ifPresent(crew -> {
            crew.sees(id, player.getName(), seconds());
            crew.succeed(seconds()).ifPresent(captain -> {
                tell(crew, "Nowy kapitan załogi: <nick>. Poprzedni nie gra od miesiąca.", nick(crew, captain));
                save(crew);
            });
            stale.add(crew);
        });
        equip(id);
    }

    @Override
    public void leave(Player player) {
        UUID id = player.getUniqueId();
        invitations.remove(id);
        of(id).ifPresent(crew -> {
            crew.sees(id, player.getName(), seconds());
            stale.add(crew);
        });
    }

    @Override
    public void tick() {
        now++;
        if (now % 20 == 0) {
            invitations.values().forEach(all -> all.removeIf(one -> now - one.at > WAITS));
            invitations.values().removeIf(List::isEmpty);
        }
        if (now % SAVE == 0 && !stale.isEmpty()) {
            stale.forEach(store::put);
            stale.clear();
            write();
        }
    }

    /** What the crew has bought counts for a player from now on, and its flag flies on their boat. */
    private void equip(UUID player) {
        Player one = game.getServer().getPlayer(player);
        if (one != null) {
            Optional<Crew> crew = of(player);
            if (crew.isPresent()) {
                faces.put(player, one.getPlayerProfile());
            }
            game.journal(one).ifPresent(journal -> {
                journal.perks = crew.map(Crew::perks).orElse(Perks.NONE);
                journal.banner = crew.map(Crew::banner);
            });
        }
    }

    private void equip(Crew crew) {
        crew.members().keySet().forEach(this::equip);
    }

    // ---------------------------------------------------------------- who is who

    /** For the picture of the head of somebody, whether they play right now or not. */
    PlayerProfile face(UUID player, String nick) {
        Player one = game.getServer().getPlayer(player);
        return one != null
                ? one.getPlayerProfile()
                : faces.computeIfAbsent(player, id -> game.getServer().createProfile(id, nick));
    }

    Optional<Crew> of(UUID player) {
        return Optional.ofNullable(roster).flatMap(all -> all.of(player));
    }

    boolean together(UUID one, UUID other) {
        return roster != null && roster.together(one, other);
    }

    /** What somebody is to a player. Without the plugin of the friends nobody is a friend. */
    Set<Kin> kin(UUID player, UUID other) {
        Set<Kin> kin = EnumSet.noneOf(Kin.class);
        if (together(player, other)) {
            kin.add(Kin.ZALOGA);
        }
        FriendService friends = game.getServer().getServicesManager().load(FriendService.class);
        if (friends != null && friends.areFriends(player, other)) {
            kin.add(Kin.ZNAJOMY);
        }
        if (kin.isEmpty()) {
            kin.add(Kin.OBCY);
        }
        return kin;
    }

    /** Whether one never takes anything from another: they are friends or of one crew, or were it a short time ago. */
    boolean close(UUID one, UUID other) {
        return !kin(one, other).contains(Kin.OBCY) || roster != null && roster.parted(one, other, seconds());
    }

    /** The people of a crew who play right now. */
    Set<UUID> playing(Crew crew) {
        return crew.members().keySet().stream().filter(game::isPlaying).collect(Collectors.toSet());
    }

    private Stream<Player> here(Crew crew) {
        return playing(crew).stream().map(game.getServer()::getPlayer).filter(Objects::nonNull);
    }

    private static TagResolver nick(Player player) {
        return Placeholder.unparsed("nick", player.getName());
    }

    private static TagResolver nick(Crew crew, UUID player) {
        return Placeholder.unparsed("nick", crew.member(player).orElseThrow().nick());
    }

    private static TagResolver name(Crew crew) {
        return Placeholder.unparsed("nazwa", crew.name());
    }

    /** Everybody of the crew who plays reads it. */
    private void tell(Crew crew, String words, TagResolver... with) {
        Component line = Texts.text("<#ffc93c>⚓ <white>" + words, with);
        here(crew).forEach(player -> player.sendMessage(line));
    }

    private static void no(Player player, String why, TagResolver... with) {
        player.sendMessage(Texts.text("<yellow>" + why, with));
        player.playSound(player, Sound.ENTITY_VILLAGER_NO, SoundCategory.PLAYERS, 0.5f, 1);
    }

    /** At least two of a crew sail together again, and what they have bought for that begins to work. */
    void sailTogether(List<Player> aboard, UUID owner) {
        Optional<Crew> crew = of(owner);
        if (crew.isEmpty()
                || Stream.of(Perk.values())
                        .noneMatch(perk -> perk.together && crew.get().perks().level(perk) > 0)) {
            return;
        }
        for (Player player : aboard) {
            if (crew.get().has(player.getUniqueId())) {
                game.boats().tell(player, "<#8df07e><b>Płyniecie razem!</b> <white>Działają ulepszenia załogi.");
                player.playSound(player, Sound.BLOCK_NOTE_BLOCK_CHIME, SoundCategory.PLAYERS, 0.6f, 1.2f);
            }
        }
    }

    // ---------------------------------------------------------------- founding, coming and going

    /** Why somebody cannot found a crew, in words for them; empty if they can. */
    Optional<String> hindersFounding(Player player, Journal journal) {
        return roster == null
                ? Optional.of("Chwilka, załogi jeszcze się wczytują.")
                : roster.hindersFounding(player.getUniqueId(), journal, seconds());
    }

    /**
     * @param typed whatever a player has written
     * @return why there is no crew now, in words for them; empty if there is one
     */
    Optional<String> found(Player player, Journal journal, String typed) {
        String name = CrewName.neat(typed);
        Optional<String> why = hindersFounding(player, journal).or(() -> roster.wrong(name, Optional.empty()));
        if (why.isPresent()) {
            return why;
        }
        UUID id = player.getUniqueId();
        Crew crew = roster.found(
                UUID.randomUUID(),
                name,
                Banner.first(ThreadLocalRandom.current()),
                id,
                player.getName(),
                journal,
                seconds());
        game.getLogger().info(player.getName() + " zakłada załogę " + name + " (" + crew.id + ")");
        game.save(player);
        save(crew);
        equip(id);
        game.cheers()
                .now(
                        player,
                        "<#8df07e><b>Masz swoją załogę!",
                        "<white>Zaproś znajomych i płyńcie razem",
                        80,
                        Cheers.Size.HUGE);
        player.sendMessage(Texts.text(
                "<#ffc93c>⚓ <white>Nowa załoga: <#ffd36b><b><nazwa></b></#ffd36b>. Zapraszasz w oknie „Moja łódka”, zakładka Załoga.",
                name(crew)));
        return Optional.empty();
    }

    /** Everybody who plays and has no crew: friends first. */
    List<Player> free(Player player) {
        FriendService friends = game.getServer().getServicesManager().load(FriendService.class);
        Set<UUID> known = friends == null ? Set.of() : friends.friends(player.getUniqueId());
        return game.getServer().getOnlinePlayers().stream()
                .filter(one -> !one.equals(player)
                        && game.isPlaying(one.getUniqueId())
                        && of(one.getUniqueId()).isEmpty())
                .map(Player.class::cast)
                .sorted(Comparator.comparing((Player one) -> !known.contains(one.getUniqueId()))
                        .thenComparing(Player::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    /** Whether somebody was invited into a crew and has not answered yet. */
    boolean invited(Crew crew, Player player) {
        return invitations.getOrDefault(player.getUniqueId(), List.of()).stream()
                .anyMatch(one -> one.crew.equals(crew.id) && now - one.at <= WAITS);
    }

    /** The crews that want this player, the newest invitation first, and who of them has asked. */
    List<LonerWindow.Invited> invitations(Player player) {
        return invitations.getOrDefault(player.getUniqueId(), List.of()).stream()
                .sorted(Comparator.comparingInt(Invitation::at).reversed())
                .map(one -> roster.crew(one.crew))
                .flatMap(Optional::stream)
                .distinct()
                .flatMap(crew -> inviter(player, crew).map(by -> new LonerWindow.Invited(crew, by.nick())).stream())
                .toList();
    }

    /** Who has invited a player into a crew, if they may still do that. */
    Optional<Crew.Member> inviter(Player player, Crew crew) {
        return invitations.getOrDefault(player.getUniqueId(), List.of()).stream()
                .filter(one -> one.crew.equals(crew.id) && now - one.at <= WAITS && crew.may(one.by, Duty.ZAPRASZAC))
                .max(Comparator.comparingInt(Invitation::at))
                .flatMap(one -> crew.member(one.by));
    }

    void invite(Player player, Player other) {
        Crew crew = of(player.getUniqueId()).orElse(null);
        if (crew == null || !crew.may(player.getUniqueId(), Duty.ZAPRASZAC)) {
            no(player, crew == null ? "Najpierw załóż załogę." : "Zaprasza Kapitan albo ktoś, komu na to pozwala.");
        } else if (crew.full()) {
            no(player, "Nie ma wolnej koi. Kupcie ulepszenie „Więcej koi”.");
        } else if (!game.isPlaying(other.getUniqueId())) {
            no(player, "<nick> nie łowi teraz ryb.", nick(other));
        } else if (of(other.getUniqueId()).isPresent()) {
            no(player, "<nick> ma już załogę.", nick(other));
        } else if (invited(crew, other)) {
            no(player, "Zaproszenie już poszło. Czekaj na odpowiedź.");
        } else {
            invitations
                    .computeIfAbsent(other.getUniqueId(), id -> new ArrayList<>())
                    .add(new Invitation(crew.id, player.getUniqueId(), now));
            player.sendMessage(Texts.text(
                    "<#ffc93c>⚓ <white>Zaproszenie poszło do gracza <#ffd36b><nick></#ffd36b>. Jest ważne 5 minut.",
                    nick(other)));
            player.playSound(player, Sound.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, 0.6f, 1.2f);
            Component yes = Texts.text("<#8df07e><b>[Dołącz]")
                    .hoverEvent(Texts.text("<white>Nic nie kosztuje. Odejść można zawsze."))
                    .clickEvent(ClickEvent.runCommand("/lowisko zaloga dolacz " + player.getName()));
            other.sendMessage(Texts.text(
                    "<#ffc93c>⚓ <#ffd36b><b><nick></b></#ffd36b> <white>zaprasza Cię do załogi <#ffd36b><b><nazwa></b></#ffd36b>. <yes>",
                    nick(player),
                    name(crew),
                    Placeholder.component("yes", yes)));
            other.playSound(other, Sound.BLOCK_BELL_USE, SoundCategory.PLAYERS, 0.5f, 1.2f);
        }
    }

    /** The answer to an invitation. Much may have changed since it was sent, so everything is looked at once more. */
    boolean accept(Player player, Journal journal, Crew crew) {
        UUID id = player.getUniqueId();
        Optional<String> why = inviter(player, crew).isEmpty()
                ? Optional.of("To zaproszenie już nie jest ważne.")
                : roster.hindersJoining(id, crew, seconds());
        if (why.isPresent()) {
            no(player, why.get());
            return false;
        }
        roster.join(crew, id, player.getName(), journal, seconds());
        invitations.remove(id);
        game.save(player);
        save(crew);
        equip(id);
        tell(
                crew,
                "<#ffd36b><nick></#ffd36b> dołącza do załogi. Jest Was teraz "
                        + crew.members().size() + ".",
                nick(player));
        game.cheers()
                .now(
                        player,
                        "<#8df07e><b>Jesteś w załodze!",
                        "<white>Ich łódki są teraz także dla Ciebie",
                        80,
                        Cheers.Size.BIG);
        return true;
    }

    /** Somebody has typed that they want to go: they are asked whether they mean it. */
    private void reallyLeave(Player player) {
        UUID id = player.getUniqueId();
        of(id).ifPresentOrElse(
                        crew -> {
                            Component yes = Texts.text("<#ff9a8a><b>[Tak]")
                                    .clickEvent(ClickEvent.runCommand("/lowisko zaloga odejdz tak"));
                            player.sendMessage(Texts.text(
                                    "<#ffc93c>⚓ <white>Na pewno chcesz odejść z załogi <nazwa>? "
                                            + (crew.alone(id)
                                                    ? "Zniknie razem ze Skarbcem i ulepszeniami."
                                                    : "Twoje muszelki zostają w Skarbcu.")
                                            + " <yes>",
                                    name(crew),
                                    Placeholder.component("yes", yes)));
                        },
                        () -> no(player, "Nie masz załogi."));
    }

    /** Somebody has had enough of their crew. If nobody else is in it, it ends with that. */
    void leave(Player player, Journal journal) {
        UUID id = player.getUniqueId();
        Crew crew = of(id).orElse(null);
        if (crew == null) {
            return;
        }
        if (crew.alone(id)) {
            game.getLogger().info(player.getName() + " rozwiązuje załogę " + crew.name() + " (" + crew.id + ")");
            store.end(crew);
            stale.remove(crew);
            roster.end(crew, id);
            write();
            player.sendMessage(Texts.text("<#ffc93c>⚓ <white>Załogi <nazwa> już nie ma.", name(crew)));
        } else if (crew.mayLeave(id)) {
            roster.leave(crew, id, seconds());
            save(crew);
            player.sendMessage(Texts.text(
                    "<#ffc93c>⚓ <white>Nie jesteś już w załodze <nazwa>. Możesz do niej wrócić, gdy ktoś Cię zaprosi.",
                    name(crew)));
            tell(crew, "<nick> odchodzi z załogi.", nick(player));
        } else {
            no(player, "Najpierw oddaj komuś dowodzenie.");
            return;
        }
        equip(id);
        game.save(player);
    }

    void dismiss(Player player, UUID who) {
        Crew crew = of(player.getUniqueId()).orElse(null);
        if (crew == null || !crew.mayDismiss(player.getUniqueId(), who)) {
            return;
        }
        TagResolver nick = nick(crew, who);
        roster.dismiss(crew, who, seconds());
        game.getLogger().info(player.getName() + " wyrzuca " + who + " z załogi " + crew.name());
        save(crew);
        equip(who);
        tell(crew, "<nick> nie jest już w załodze.", nick);
        Player other = game.getServer().getPlayer(who);
        if (other != null) {
            other.sendMessage(Texts.text(
                    "<#ffc93c>⚓ <white>Nie jesteś już w załodze <nazwa>. <gray>Do innej możesz wejść od razu.",
                    name(crew)));
        }
    }

    /** The captain makes a boatswain of a sailor, or the other way round. */
    void promote(Player captain, UUID who) {
        lead(captain, who).ifPresent(crew -> {
            crew.promote(who, seconds());
            save(crew);
            tell(
                    crew,
                    "<nick>: nowa rola <#ffd36b>"
                            + crew.member(who).orElseThrow().rank().label + "</#ffd36b>.",
                    nick(crew, who));
        });
    }

    /** The captain lets somebody else lead. */
    void hand(Player captain, UUID who) {
        lead(captain, who).ifPresent(crew -> {
            crew.hand(who, seconds());
            save(crew);
            tell(crew, "Załogą dowodzi teraz <#ffd36b><nick></#ffd36b>.", nick(crew, who));
        });
    }

    /** The crew of a captain, if somebody else is in it as well. */
    private Optional<Crew> lead(Player captain, UUID who) {
        return of(captain.getUniqueId())
                .filter(crew -> crew.captain(captain.getUniqueId())
                        && crew.has(who)
                        && !captain.getUniqueId().equals(who));
    }

    /** The captain turns the answer whether a rank may do something. */
    void rule(Player captain, Rank rank, Duty duty) {
        rules(captain, crew -> crew.turn(rank, duty));
    }

    /** Every rank may do again what it could at the beginning. */
    void firstRules(Player captain) {
        rules(captain, Crew::firstDuties);
    }

    private void rules(Player captain, Consumer<Crew> change) {
        of(captain.getUniqueId())
                .filter(crew -> crew.captain(captain.getUniqueId()))
                .ifPresent(crew -> {
                    change.accept(crew);
                    save(crew);
                });
    }

    // ---------------------------------------------------------------- name and flag

    boolean flies(Player player, Banner banner) {
        UUID id = player.getUniqueId();
        Crew crew = of(id).filter(one -> one.may(id, Duty.FLAGA)).orElse(null);
        if (crew == null || !banner.clear() || !crew.open(banner) || banner.equals(crew.banner())) {
            return false;
        }
        crew.flies(banner, player.getName(), seconds());
        save(crew);
        equip(crew);
        tell(crew, "<nick> wywiesza nową flagę.", nick(player));
        return true;
    }

    /** The captain finds a better name. Returns why that cannot be, in words for them; empty if it is done. */
    Optional<String> rename(Player captain, String typed) {
        UUID id = captain.getUniqueId();
        Crew crew = of(id).filter(one -> one.captain(id)).orElse(null);
        if (crew == null) {
            return Optional.of("Nazwę zmienia tylko Kapitan.");
        }
        String name = CrewName.neat(typed);
        long waits = crew.renames(seconds());
        Optional<String> why = waits > 0
                ? Optional.of(tooEarly(waits))
                : name.equals(crew.name())
                        ? Optional.of("Ta nazwa już jest. Wpisz nową.")
                        : roster.wrong(name, Optional.of(crew));
        if (why.isEmpty()) {
            rename(crew, name);
        }
        return why;
    }

    static String tooEarly(long seconds) {
        long days = Math.ceilDiv(seconds, 24 * 3600);
        return "Nazwę można zmienić raz na tydzień. Jeszcze " + days + " " + Words.form(days, "dzień", "dni", "dni")
                + ".";
    }

    private void rename(Crew crew, String name) {
        crew.rename(name, seconds());
        save(crew);
        tell(crew, "Nowa nazwa załogi: <#ffd36b><b><nazwa>", name(crew));
    }

    /** The owner of the server takes a bad name away. */
    private void rename(CommandContext<CommandSourceStack> context) {
        String text = StringArgumentType.getString(context, "nazwy");
        String[] names = text.split("=", 2);
        Optional<Crew> crew = roster == null || names.length < 2 ? Optional.empty() : roster.named(names[0]);
        Optional<String> why = crew.isEmpty()
                ? Optional.of("Nie ma takiej załogi. Wpisz: stara nazwa = nowa nazwa")
                : roster.wrong(CrewName.neat(names[1]), crew);
        why.ifPresentOrElse(
                words -> context.getSource().getSender().sendMessage(Texts.text("<yellow>" + words)),
                () -> rename(crew.orElseThrow(), CrewName.neat(names[1])));
    }

    // ---------------------------------------------------------------- the chest

    /** Shells of a player go into the chest and never come out again. */
    boolean give(Player player, Journal journal, long shells) {
        UUID id = player.getUniqueId();
        Crew crew = of(id).orElse(null);
        Optional<Purse> left = journal.purse.minus(shells);
        if (crew == null || shells <= 0 || left.isEmpty() || game.rehearses(player)) {
            return false;
        }
        journal.purse = left.get();
        journal.dues.gives(crew.id, shells);
        crew.give(id, shells);
        // The journal first, see CrewStore.
        game.save(player);
        save(crew);
        game.getLogger().info(player.getName() + " wpłaca " + shells + " do załogi " + crew.name());
        return true;
    }

    /** Buys the next step of a perk for everybody. */
    Crew.Purchase buy(Player player, Perk perk) {
        Crew crew = of(player.getUniqueId()).orElseThrow();
        Crew.Purchase result = crew.buy(player.getUniqueId(), perk, seconds());
        if (result == Crew.Purchase.DONE) {
            save(crew);
            equip(crew);
            int level = crew.perks().level(perk);
            game.getLogger().info(player.getName() + " kupuje " + perk + " " + level + " dla załogi " + crew.name());
            tell(
                    crew,
                    "<nick> kupuje ulepszenie <#8df07e><b>" + perk.label + "</b></#8df07e>: " + perk.words(level) + ".",
                    nick(player));
            here(crew)
                    .forEach(one -> one.playSound(one, Sound.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.5f, 1.3f));
        }
        return result;
    }

    /** A fish is out of the water, away from the shore. */
    void landed(Player player, Journal journal, Rarity rarity) {
        UUID id = player.getUniqueId();
        Crew crew = of(id).orElse(null);
        if (crew == null || game.rehearses(player)) {
            return;
        }
        boolean higher = crew.earns(id, journal.dues.earns(Crew.points(rarity), Races.today()));
        stale.add(crew);
        if (higher) {
            rises(crew);
        }
    }

    private void rises(Crew crew) {
        save(crew);
        int level = crew.level();
        String opens = Stream.of(Perk.values())
                .filter(perk ->
                        crew.next(perk).filter(step -> step.level() == level).isPresent())
                .map(perk -> perk.label)
                .collect(Collectors.joining(", "));
        tell(
                crew,
                "<#ffc93c><b>Załoga ma poziom " + level + "!</b></#ffc93c>"
                        + (opens.isEmpty() ? "" : " Można kupić: <#8df07e>" + opens + "</#8df07e>."));
        here(crew)
                .forEach(player -> game.cheers()
                        .say(
                                player,
                                "<#ffc93c><b>Załoga: poziom " + level,
                                "<white>Nowe ulepszenia czekają",
                                70,
                                Cheers.Size.BIG));
    }

    // ---------------------------------------------------------------- the leap onto the boat of somebody else

    /** Why a player cannot get onto the boat of somebody of their crew right now, see {@link Skiff}; empty if they can. */
    Optional<String> hindersLeap(Player player, Journal journal, Player captain) {
        long rests = Skiff.rests(journal, seconds());
        if (journal.perks.level(Perk.SZALUPA) == 0) {
            return Optional.of("Szalupę kupujecie w ulepszeniach załogi.");
        }
        if (!together(player.getUniqueId(), captain.getUniqueId())) {
            return Optional.of("Szalupa pływa tylko do osób z Twojej załogi.");
        }
        if (rests > 0) {
            return Optional.of("Szalupa odpoczywa jeszcze " + Math.ceilDiv(rests, 60) + " min.");
        }
        if (game.barters().busy(player)) {
            return Optional.of("Najpierw skończ to, co robisz.");
        }
        if (!game.boats().guestsOf(player).isEmpty()) {
            return Optional.of("Najpierw odstaw swoich pasażerów na brzeg.");
        }
        return game.homes().laden(player)
                ? Optional.of("Masz ryby na pokładzie. Najpierw dopłyń na wyspę.")
                : game.boats().hindersLeap(player, journal, captain);
    }

    void leap(Player player, Journal journal, Player captain) {
        Optional<String> why = hindersLeap(player, journal, captain);
        if (why.isPresent()) {
            no(player, why.get());
        } else if (game.boats().leap(player, captain)) {
            Skiff.used(journal, seconds());
            game.save(player);
            game.cheers().word(player, "<#8df07e><b>Szalupa!", "<white>Jesteś na łódce kogoś z załogi", 50);
            captain.sendMessage(
                    Texts.text("<#ffc93c>⚓ <#ffd36b><nick></#ffd36b> <white>wskakuje na Twoją łódkę.", nick(player)));
            captain.playSound(captain, Sound.ENTITY_PLAYER_SPLASH, SoundCategory.PLAYERS, 0.4f, 1.3f);
        }
    }

    // ---------------------------------------------------------------- commands

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> commands() {
        return List.of(Commands.literal("zaloga")
                .executes(playing((player, journal) -> game.trophies().show(player, TabWindow.Tab.ZALOGA)))
                .then(Commands.literal("stworz")
                        .then(text("nazwa")
                                .executes(typed(
                                        "nazwa",
                                        (player, name) -> game.journal(player)
                                                .flatMap(journal -> found(player, journal, name))
                                                .ifPresent(why -> no(player, why))))))
                .then(Commands.literal("nazwa")
                        .then(text("nazwa")
                                .executes(typed(
                                        "nazwa",
                                        (player, name) -> rename(player, name).ifPresent(why -> no(player, why))))))
                .then(about("zapros", this::free, this::invite))
                .then(about(
                        "dolacz",
                        player -> invitations.getOrDefault(player.getUniqueId(), List.of()).stream()
                                .map(one -> game.getServer().getPlayer(one.by))
                                .filter(Objects::nonNull)
                                .toList(),
                        (player, other) -> game.journal(player)
                                .ifPresent(journal -> of(other.getUniqueId())
                                        .ifPresentOrElse(
                                                crew -> accept(player, journal, crew),
                                                () -> no(player, "Tej załogi już nie ma.")))))
                .then(about(
                        "skok",
                        player -> of(player.getUniqueId())
                                .map(crew -> here(crew)
                                        .filter(one -> !one.equals(player))
                                        .toList())
                                .orElse(List.of()),
                        (player, other) -> game.journal(player).ifPresent(journal -> leap(player, journal, other))))
                .then(Commands.literal("odejdz")
                        .executes(playing((player, journal) -> reallyLeave(player)))
                        .then(Commands.literal("tak").executes(playing(this::leave))))
                .then(Commands.literal("wplac")
                        .then(Commands.argument("ile", LongArgumentType.longArg(1))
                                .executes(context -> playing((player, journal) -> {
                                            long shells = LongArgumentType.getLong(context, "ile");
                                            if (of(player.getUniqueId()).isEmpty()) {
                                                no(player, "Nie masz załogi.");
                                            } else if (give(player, journal, shells)) {
                                                player.sendMessage(Texts.text(
                                                        "<#ffc93c>⚓ <white>Do Skarbca: " + Words.shells(shells) + "."));
                                            } else {
                                                no(player, "Nie masz tylu muszelek.");
                                            }
                                        })
                                        .run(context))))
                .then(Commands.literal("zmien")
                        .requires(source -> source.getSender().hasPermission(UnderConstruction.ENTER))
                        .then(text("nazwy").executes(context -> {
                            rename(context);
                            return 1;
                        })))
                .then(Commands.literal("punkty")
                        .requires(source -> source.getSender().hasPermission(UnderConstruction.ENTER))
                        .then(Commands.argument("ile", LongArgumentType.longArg(1, 100_000))
                                .executes(context -> playing((player, journal) -> of(player.getUniqueId())
                                                .ifPresent(crew -> {
                                                    int more = (int) LongArgumentType.getLong(context, "ile");
                                                    if (crew.earns(player.getUniqueId(), more)) {
                                                        rises(crew);
                                                    } else {
                                                        save(crew);
                                                    }
                                                }))
                                        .run(context)))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> text(String name) {
        return Commands.argument(name, StringArgumentType.greedyString());
    }

    private com.mojang.brigadier.Command<CommandSourceStack> playing(BiConsumer<Player, Journal> then) {
        return context -> {
            Player player = (Player) Objects.requireNonNull(context.getSource().getExecutor());
            game.journal(player)
                    .ifPresentOrElse(
                            journal -> then.accept(player, journal),
                            () -> player.sendMessage(Texts.text("<red>Najpierw wejdź na łowisko: <yellow>/lowisko")));
            return 1;
        };
    }

    private com.mojang.brigadier.Command<CommandSourceStack> typed(String name, BiConsumer<Player, String> then) {
        return context -> playing((player, journal) -> then.accept(player, StringArgumentType.getString(context, name)))
                .run(context);
    }

    /** A command about somebody else in the game. */
    private LiteralArgumentBuilder<CommandSourceStack> about(
            String name, Function<Player, List<Player>> who, BiConsumer<Player, Player> then) {
        return Commands.literal(name)
                .then(Commands.argument("nick", StringArgumentType.word())
                        .suggests((context, list) -> {
                            if (context.getSource().getExecutor() instanceof Player player) {
                                names(who.apply(player), list.getRemainingLowerCase(), list::suggest);
                            }
                            return list.buildFuture();
                        })
                        .executes(typed("nick", (player, nick) -> {
                            Player other = game.getServer().getPlayerExact(nick);
                            if (other == null) {
                                no(player, "Nie ma teraz takiego gracza.");
                            } else {
                                then.accept(player, other);
                            }
                        })));
    }

    private static void names(Collection<Player> players, String begin, Consumer<String> then) {
        players.stream()
                .map(Player::getName)
                .filter(nick -> nick.toLowerCase(Locale.ROOT).startsWith(begin))
                .forEach(then);
    }
}
