package pl.mchosting.server.lowisko;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.LongStream;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.World;
import org.bukkit.entity.Player;
import pl.mchosting.server.api.UnderConstruction;

/** The events of the {@link Almanac} in the game: who is told, what is shown and what a float there catches. */
final class Occasions implements Part {

    /** Players this near see the {@link Scenery} and the bar with the time. */
    static final int NEAR = 150;

    /** Seconds before the beginning when the trial command calls an event. */
    private static final int SOON = 5;

    /** Ticks between two looks at what a player has to be told. */
    private static final int LOOK = 10;

    private final LowiskoPlugin game;
    private World world;
    private Almanac.Entry shown;
    private Scenery scenery;

    /** What a player was told, and the bar on top of the screen while they are near. */
    private static final class Guest {
        private final Herald herald = new Herald();
        private BossBar bar;
        private boolean quiet;

        /** Whether the player was told of the event before it began. */
        private boolean called;
    }

    private final Map<UUID, Guest> guests = new HashMap<>();

    /** Seconds the clock of the events is ahead, for the trial command. */
    private long ahead;

    Occasions(LowiskoPlugin game) {
        this.game = game;
    }

    @Override
    public void open(World world) {
        this.world = world;
    }

    /** The clock of the events, in milliseconds since 1970. */
    long clock() {
        return System.currentTimeMillis() + ahead * 1000;
    }

    private long second() {
        return Math.floorDiv(clock(), 1000L);
    }

    /** The event that is on now. */
    Optional<Almanac.Entry> now() {
        long second = second();
        return Optional.of(Almanac.next(second)).filter(entry -> entry.on(second));
    }

    /** The event that is announced or on. */
    Optional<Almanac.Entry> told() {
        long second = second();
        return Optional.of(Almanac.next(second)).filter(entry -> entry.told(second));
    }

    /** For the line above the hotbar of a sailor who is not there yet and still comes in time. */
    Optional<Instruments.Fish> ahead(Journal journal, Boat boat, double x, double z) {
        return told().filter(entry -> !entry.reaches(x, z) && calls(journal, boat, entry, x, z))
                .map(entry -> new Instruments.Fish(
                        entry.occasion().label, entry.spot().x(), entry.spot().z()));
    }

    /**
     * Whether an event is for a player: somebody new learns to fish and to sail first, and nobody is sent to one that is over
     * when they arrive. Whoever is there anyway sees all of it.
     */
    private boolean calls(Journal journal, Boat boat, Almanac.Entry entry, double x, double z) {
        // The houses lie beyond the edge of the sea: from there everybody comes out in the port.
        boolean home = Lagoon.here(x);
        double speed = boat.speed * journal.speed(boat) / 100;
        return Voyage.knows(journal, Island.ZATOKA)
                && entry.inTime(home ? Harbour.START_X : x, home ? Harbour.START_Z : z, speed, second());
    }

    /**
     * A player has caught something at an event; with enough of it comes the treasure map.
     *
     * @param worth for how many fish it counts, see {@link Feast}
     */
    void took(Player player, Journal journal, Almanac.Entry entry, int worth) {
        if (!journal.feast.count(entry, worth)) {
            return;
        }
        game.treasures().bottle(player, journal);
    }

    @Override
    public void tick() {
        if (world == null) {
            return;
        }
        long now = clock();
        Almanac.Entry entry = Almanac.next(Math.floorDiv(now, 1000L));
        boolean seen = entry.told(Math.floorDiv(now, 1000L))
                && world.getPlayers().stream().anyMatch(player -> entry.away(player.getX(), player.getZ()) < NEAR);
        if (scenery != null && (!seen || !entry.equals(shown))) {
            hide();
        }
        if (seen) {
            if (scenery == null) {
                shown = entry;
                scenery = Scenery.of(game, world, entry);
            }
            scenery.tick((int) Math.floorDiv(now - entry.begins() * 1000, 50L));
        }
    }

    @Override
    public void join(Player player, Journal journal) {
        guests.put(player.getUniqueId(), new Guest());
    }

    @Override
    public void leave(Player player) {
        Guest guest = guests.remove(player.getUniqueId());
        if (guest != null) {
            away(player, guest);
        }
    }

    @Override
    public void tick(Player player, Journal journal) {
        Guest guest = guests.get(player.getUniqueId());
        if (guest == null || (game.getServer().getCurrentTick() + player.getEntityId()) % LOOK != 0) {
            return;
        }
        long second = second();
        Almanac.Entry entry = Almanac.next(second);
        // Whoever has a fish on the line hears of it afterwards. The herald tells what is true then.
        Herald.Word word = game.cheers().busy(player) ? Herald.Word.NOTHING : guest.herald.turn(entry, second);
        if (word != Herald.Word.NOTHING) {
            boolean goes = word == Herald.Word.ENDS
                    || entry.reaches(player.getX(), player.getZ())
                    || calls(journal, journal.boat, entry, player.getX(), player.getZ());
            Calls loud =
                    goes ? Calls.event(word, guest.called, journal.feast.points(guest.herald.entry())) : Calls.NOTHING;
            guest.called = goes && word == Herald.Word.CALLS;
            if (loud != Calls.NOTHING) {
                Occasion about = guest.herald.entry().occasion();
                game.cheers()
                        .news(
                                player,
                                () -> Texts.text(
                                        word == Herald.Word.ENDS
                                                ? Notices.over(about, entry, ahead)
                                                : Notices.call(
                                                        entry,
                                                        Notices.when(entry, second()),
                                                        player.getX(),
                                                        player.getZ())));
            }
            if (loud == Calls.LOUD) {
                Sounds.horn(player);
            }
        }
        if (!guest.quiet && entry.told(second) && entry.away(player.getX(), player.getZ()) < NEAR) {
            if (guest.bar == null) {
                guest.bar = BossBar.bossBar(Component.empty(), 1, BossBar.Color.WHITE, BossBar.Overlay.PROGRESS);
                player.showBossBar(guest.bar);
            }
            guest.bar.color(colour(entry.occasion()));
            guest.bar.name(Texts.text(
                    Notices.bar(entry, second, journal.feast.points(entry), entry.away(player.getX(), player.getZ()))));
            guest.bar.progress(Notices.part(entry, second));
        } else {
            away(player, guest);
        }
    }

    private static BossBar.Color colour(Occasion occasion) {
        return switch (occasion) {
            case LAWICA -> BossBar.Color.YELLOW;
            case GALEON -> BossBar.Color.RED;
            case GWIAZDY -> BossBar.Color.PURPLE;
            case WIR -> BossBar.Color.GREEN;
        };
    }

    /** Whether the top of the screen belongs to something else for a while: the signs of a {@link Tussle}. */
    void quiet(Player player, boolean on) {
        Guest guest = guests.get(player.getUniqueId());
        if (guest != null) {
            guest.quiet = on;
            if (on) {
                away(player, guest);
            }
        }
    }

    private static void away(Player player, Guest guest) {
        if (guest.bar != null) {
            player.hideBossBar(guest.bar);
            guest.bar = null;
        }
    }

    private void hide() {
        Scenery gone = scenery;
        scenery = null;
        shown = null;
        gone.remove();
    }

    @Override
    public void close() {
        if (scenery != null) {
            hide();
        }
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> commands() {
        return List.of(Commands.literal("event")
                .requires(source -> source.getSender().hasPermission(UnderConstruction.ENTER))
                .then(Commands.literal("koniec").executes(context -> {
                    stop((Player) context.getSource().getExecutor());
                    return 1;
                }))
                .then(Commands.argument("rodzaj", StringArgumentType.word())
                        .suggests((context, list) -> {
                            Arrays.stream(Occasion.values())
                                    .map(Occasion::id)
                                    .filter(id -> id.startsWith(list.getRemainingLowerCase()))
                                    .forEach(list::suggest);
                            return list.buildFuture();
                        })
                        .executes(context -> start(context, SOON))
                        .then(Commands.argument("sekundy", IntegerArgumentType.integer(0, Almanac.CALL))
                                .executes(context ->
                                        start(context, IntegerArgumentType.getInteger(context, "sekundy"))))));
    }

    /**
     * Sets the clock of the events, until the server restarts, to a few seconds before one of this kind: of those that
     * come next the one nearest to the player.
     */
    private int start(CommandContext<CommandSourceStack> context, int seconds) {
        Player player = (Player) context.getSource().getExecutor();
        String kind = StringArgumentType.getString(context, "rodzaj");
        Optional<Occasion> wanted = Arrays.stream(Occasion.values())
                .filter(each -> each.id().equals(kind))
                .findFirst();
        if (wanted.isEmpty()) {
            player.sendMessage(Texts.text("<red>Nie ma takiego eventu. Wybierz z podpowiedzi."));
            return 1;
        }
        long first = Almanac.next(second() + Almanac.STAYS).number();
        int all = Occasion.values().length * Almanac.SPOTS.size();
        Almanac.Entry entry = LongStream.range(first, first + all)
                .mapToObj(Almanac::entry)
                .filter(each -> each.occasion() == wanted.get())
                .min(Comparator.comparingDouble(each -> each.away(player.getX(), player.getZ())))
                .orElseThrow();
        ahead += entry.begins() - seconds - second();
        player.sendMessage(Texts.text("<green>Za " + seconds + " s: <white>" + entry.occasion().label + "</white>, "
                + entry.spot().where() + " (x " + entry.spot().x() + ", z "
                + entry.spot().z() + ")"));
        return 1;
    }

    /** Sets the clock to the end of what is on or announced. */
    private void stop(Player player) {
        Optional<Almanac.Entry> entry = told();
        if (entry.isEmpty()) {
            player.sendMessage(Texts.text("<red>Teraz nie ma żadnego eventu."));
            return;
        }
        ahead += entry.get().ends() - second();
        player.sendMessage(Texts.text("<green>Koniec eventu."));
    }
}
