package pl.mchosting.server.lowisko;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.random.RandomGenerator;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import pl.mchosting.server.api.UnderConstruction;

/** The {@link Trophies} of everybody: what somebody gets for a won fight and for a skull from the bottom, and how they see it. */
final class Cabinet implements Part {

    /** A skull that nobody needs any more still brings as much as so many chests from the bottom. */
    private static final int SPARE = 3;

    private final LowiskoPlugin game;
    private final RandomGenerator random = RandomGenerator.getDefault();

    /** Ticks after which a trophy does not wait for its fish any longer. */
    private static final int LATE = 20 * 25;

    /** Trophies beside the picture with a big fish. */
    private final Map<UUID, TrophyShow> shows = new HashMap<>();

    /** Trophies that are won, saved and still in the mouth of a big fish, see {@link Finale}. */
    private final Map<UUID, Waiting> waiting = new HashMap<>();

    private record Waiting(Player player, Journal journal, Trophies.Rise rise, Component words, int since) {}

    private int ticks;

    Cabinet(LowiskoPlugin game) {
        this.game = game;
    }

    @Override
    public void tick() {
        ticks++;
        waiting.values().stream()
                .filter(one -> ticks - one.since > LATE)
                .toList()
                .forEach(one -> gives(one.player, null));
        shows.values().removeIf(show -> !show.tick());
    }

    @Override
    public void leave(Player player) {
        TrophyShow show = shows.remove(player.getUniqueId());
        if (show != null) {
            show.remove();
        }
        Waiting left = waiting.remove(player.getUniqueId());
        if (left != null) {
            left.journal.trophies.arrived(left.rise.trophy());
        }
    }

    @Override
    public void close() {
        shows.values().forEach(TrophyShow::remove);
        shows.clear();
        waiting.clear();
    }

    /** A trophy as an item, with the colours of its grade. */
    ItemStack item(Trophies.Hung one) {
        return item(game, one);
    }

    static ItemStack item(LowiskoPlugin game, Trophies.Hung one) {
        ItemStack item = Vessel.item(game, "trofeum_" + one.trophy().id());
        Vessel.colour(item, List.of(one.grade().rim, one.grade().board));
        return item;
    }

    /**
     * A big fish was won. The trophy is there from now on, but its show waits for {@link #gives}.
     *
     * @return what the picture says about it; empty when the trophy shows itself
     */
    String won(Player player, Journal journal, Giant giant) {
        Trophies.Rise rise = journal.trophies.add(Trophy.of(giant));
        if (!rise.better()) {
            return rise.left() == 0 ? "" : rise.grade().next().orElseThrow().label + " trofeum: jeszcze " + rise.left();
        }
        String above = rise.first() ? "NOWE TROFEUM!" : rise.grade().label.toUpperCase(Texts.POLISH) + " TROFEUM!";
        gives(player, null);
        journal.trophies.comes(rise.trophy());
        waiting.put(
                player.getUniqueId(),
                new Waiting(player, journal, rise, TrophyShow.words(rise, above, notes(journal, rise)), ticks));
        return "";
    }

    /** Whether a trophy waits for somebody. */
    boolean waits(Player player) {
        return waiting.containsKey(player.getUniqueId());
    }

    /**
     * A trophy that waits flies to whoever has won it.
     *
     * @param mouth where it comes from; null if there is no fish to hand it over
     */
    void gives(Player player, Location mouth) {
        Waiting one = waiting.remove(player.getUniqueId());
        if (one == null) {
            return;
        }
        TrophyShow old = shows.remove(player.getUniqueId());
        if (old != null) {
            old.remove();
        }
        Journal journal = one.journal;
        Trophy trophy = one.rise.trophy();
        shows.put(
                player.getUniqueId(),
                TrophyShow.won(
                        game,
                        player,
                        item(new Trophies.Hung(trophy, one.rise.grade())),
                        one.words,
                        mouth,
                        () -> place(player, journal, trophy),
                        () -> journal.trophies.arrived(trophy)));
    }

    /** A skull came out of the water instead of a fish. */
    TrophyShow found(Player player, Journal journal, Trophy skull, Location water, Island market) {
        Trophies.Rise rise = journal.trophies.add(skull);
        List<String> notes = new ArrayList<>(notes(journal, rise));
        if (rise.better()) {
            journal.trophies.comes(skull);
        } else {
            long shells = 0;
            for (int i = 0; i < SPARE; i++) {
                shells += Knack.sunken(market, random);
            }
            journal.purse = journal.purse.plus(shells);
            notes.add("+" + Texts.shells(shells));
        }
        game.practise(player, Practice.CHEST);
        game.save(player);
        player.sendActionBar(Component.empty());
        String above = rise.first()
                ? "NOWE TROFEUM Z DNA!"
                : rise.better() ? rise.grade().label.toUpperCase(Texts.POLISH) + " TROFEUM!" : "CZASZKA Z DNA!";
        return TrophyShow.sunken(
                game,
                player,
                item(new Trophies.Hung(skull, rise.grade())),
                TrophyShow.words(rise, above, notes),
                water,
                () -> place(player, journal, skull),
                () -> journal.trophies.arrived(skull));
    }

    /** What the player should know next: that it goes to the boat or how to hang it there, and what brings a better one. */
    private static List<String> notes(Journal journal, Trophies.Rise rise) {
        List<String> notes = new ArrayList<>();
        boolean hangs = journal.trophies.hung(journal.boat).stream().anyMatch(one -> one.trophy() == rise.trophy());
        if (rise.better()) {
            notes.add(hangs ? "Zawiśnie na Twojej łódce" : "Powieś: łódka w ręce, lewy przycisk");
        }
        if (rise.left() > 0) {
            notes.add(left(rise));
        }
        return notes;
    }

    /** "Jeszcze 3, a będzie srebrne". */
    private static String left(Trophies.Rise rise) {
        return "Jeszcze " + rise.left() + ", a będzie "
                + rise.grade().next().orElseThrow().label.toLowerCase(Texts.POLISH);
    }

    /** Where it hangs on the boat the player sits in, or null. */
    private Location place(Player player, Journal journal, Trophy trophy) {
        return game.boats()
                .steered(player)
                .flatMap(vessel -> vessel.nail(trophy))
                .orElse(null);
    }

    /** Opens one of the windows about the boat of a player. */
    void show(Player player, TabWindow.Tab tab) {
        game.journal(player)
                .ifPresentOrElse(
                        journal -> TabWindow.of(game, player, journal, tab).open(),
                        () -> player.sendMessage(Texts.text("<red>Najpierw wejdź na łowisko: <yellow>/lowisko")));
    }

    private LiteralArgumentBuilder<CommandSourceStack> window(String name, TabWindow.Tab tab) {
        return Commands.literal(name).executes(context -> {
            if (context.getSource().getExecutor() instanceof Player player) {
                show(player, tab);
            }
            return 1;
        });
    }

    // ---------------------------------------------------------------- to try them out

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> commands() {
        return List.of(
                window("trofea", TabWindow.Tab.TROFEA),
                window("zwierzaki", TabWindow.Tab.ZWIERZAKI),
                window("statystyki", TabWindow.Tab.STATYSTYKI),
                Commands.literal("trofeum")
                        .requires(source -> source.getSender().hasPermission(UnderConstruction.ENTER))
                        .then(named().executes(context -> {
                                    if (context.getSource().getExecutor() instanceof Player player) {
                                        give(player, StringArgumentType.getString(context, "trofeum"), 1);
                                    }
                                    return 1;
                                })
                                .then(Commands.argument("ile", IntegerArgumentType.integer(1, 50))
                                        .executes(context -> {
                                            if (context.getSource().getExecutor() instanceof Player player) {
                                                give(
                                                        player,
                                                        StringArgumentType.getString(context, "trofeum"),
                                                        IntegerArgumentType.getInteger(context, "ile"));
                                            }
                                            return 1;
                                        }))),
                Commands.literal("czaszka")
                        .requires(source -> source.getSender().hasPermission(UnderConstruction.ENTER))
                        .executes(context -> {
                            if (context.getSource().getExecutor() instanceof Player player) {
                                sink(player);
                            }
                            return 1;
                        }));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> named() {
        return Commands.argument("trofeum", StringArgumentType.word()).suggests((context, list) -> {
            Arrays.stream(Trophy.values())
                    .map(Trophy::id)
                    .filter(id -> id.startsWith(list.getRemainingLowerCase()))
                    .forEach(list::suggest);
            return list.buildFuture();
        });
    }

    /** As if a trophy had been won so many times. */
    private void give(Player player, String id, int times) {
        Optional<Journal> journal = game.journal(player);
        Optional<Trophy> trophy = Trophy.named(id);
        if (journal.isEmpty()) {
            player.sendMessage(Texts.text("<red>Najpierw wejdź na łowisko: <yellow>/lowisko"));
        } else if (trophy.isEmpty()) {
            player.sendMessage(Texts.text("<red>Nie ma takiego trofeum. Wybierz z podpowiedzi."));
        } else {
            Trophies.Rise rise = journal.get().trophies.add(trophy.get());
            for (int i = 1; i < times; i++) {
                rise = journal.get().trophies.add(trophy.get());
            }
            game.save(player);
            player.sendMessage(Texts.text("<white>Trofeum: " + coloured(trophy.get(), rise.grade()) + "<white>, razem "
                    + rise.times() + ". " + String.join(", ", trophy.get().lines(rise.grade()))));
        }
    }

    /** The next bite is the skull of the waters where the player is. */
    private void sink(Player player) {
        Optional<Journal> journal = game.journal(player);
        Optional<Angler> angler = game.angler(player);
        if (journal.isEmpty() || angler.isEmpty()) {
            player.sendMessage(Texts.text("<red>Najpierw wejdź na łowisko: <yellow>/lowisko"));
            return;
        }
        Trophy skull = Trophy.of(Voyage.waters(journal.get(), player.getX(), player.getZ()));
        angler.get().order(skull);
        player.sendMessage(Texts.text("<green>Następna weźmie: <white>" + skull.label));
    }

    /** The name of a trophy in the colour of its grade. */
    static String coloured(Trophy trophy, Grade grade) {
        return String.format("<#%06x><b>%s</b></#%06x>", grade.colour, trophy.label, grade.colour);
    }
}
