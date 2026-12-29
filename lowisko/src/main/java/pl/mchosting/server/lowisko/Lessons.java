package pl.mchosting.server.lowisko;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.entity.Player;
import pl.mchosting.server.api.UnderConstruction;

/**
 * Versions of a tutorial for new players, to look at and to choose from (Fiq 2026-12-29: "kilka preview jakie są opcje").
 * Nobody gets one by themselves yet: {@code /lowisko samouczek <wersja>} begins one with an empty journal.
 */
final class Lessons implements Part {

    private interface Maker {
        Lesson make(LowiskoPlugin game, Player player, Journal journal);
    }

    /** What there is to choose from. */
    enum Kind {
        STRZALKI(ArrowLesson::new),
        KAPITAN(CaptainLesson::new),
        MALY(CalfLesson::new),
        SZTORM(StormLesson::new);

        private final Maker maker;

        Kind(Maker maker) {
            this.maker = maker;
        }

        String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private final LowiskoPlugin game;
    private final Map<UUID, Lesson> lessons = new HashMap<>();

    Lessons(LowiskoPlugin game) {
        this.game = game;
    }

    /** Whether a player is being taught: then nothing else calls them. */
    boolean teaches(Player player) {
        return lessons.containsKey(player.getUniqueId());
    }

    Optional<Lesson> of(Player player) {
        return Optional.ofNullable(lessons.get(player.getUniqueId()));
    }

    /** See {@link Lesson#dreams}. */
    boolean dreams(Player player) {
        return of(player).filter(Lesson::dreams).isPresent();
    }

    /** See {@link Lesson#wants}. */
    Optional<Species> wants(Player player) {
        return of(player).flatMap(Lesson::wants);
    }

    /** Whether the board at the side is away, see {@link Lesson#board}. */
    boolean hidesBoard(Player player) {
        return of(player).filter(lesson -> !lesson.board()).isPresent();
    }

    /** See {@link Lesson#uses}. */
    boolean uses(Player player) {
        return of(player).filter(Lesson::uses).isPresent();
    }

    private void begin(Player player, Kind kind) {
        game.afresh(player);
        game.journal(player).ifPresent(journal -> {
            Lesson lesson = kind.maker.make(game, player, journal);
            lessons.put(player.getUniqueId(), lesson);
            // The map comes into the other hand when all is told.
            player.getInventory().setItemInOffHand(null);
            // Everybody else arrives anywhere around that place, but a scene is set to the block.
            player.teleport(game.start());
            game.panel().show(player, false);
            lesson.begin();
        });
    }

    @Override
    public void tick(Player player, Journal journal) {
        Lesson lesson = lessons.get(player.getUniqueId());
        if (lesson == null) {
            return;
        }
        if (lesson.ticks % 20 == 0) {
            game.occasions().quiet(player, true);
            game.panel().show(player, lesson.board());
        }
        lesson.ticks++;
        if (lesson.tick()) {
            lesson.arrows.tick();
        } else {
            stop(player);
        }
    }

    private void stop(Player player) {
        Lesson lesson = lessons.remove(player.getUniqueId());
        if (lesson != null) {
            lesson.end();
            game.occasions().quiet(player, false);
            game.panel().show(player, true);
        }
    }

    @Override
    public void leave(Player player) {
        stop(player);
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> commands() {
        return List.of(Commands.literal("samouczek")
                .requires(source -> source.getSender().hasPermission(UnderConstruction.ENTER))
                .then(Commands.argument("wersja", StringArgumentType.word())
                        .suggests((context, list) -> {
                            Arrays.stream(Kind.values()).map(Kind::id).forEach(list::suggest);
                            return list.suggest("stop").buildFuture();
                        })
                        .executes(context -> {
                            if (context.getSource().getExecutor() instanceof Player player) {
                                // "maly.4" goes on from the fourth step, only to try it out.
                                String[] words = StringArgumentType.getString(context, "wersja")
                                        .split("\\.");
                                String wanted = words[0];
                                stop(player);
                                Arrays.stream(Kind.values())
                                        .filter(kind -> kind.id().equals(wanted))
                                        .findFirst()
                                        .ifPresent(kind -> begin(player, kind));
                                if (words.length > 1) {
                                    of(player).ifPresent(lesson -> lesson.skip(Integer.parseInt(words[1])));
                                }
                            }
                            return 1;
                        })));
    }
}
