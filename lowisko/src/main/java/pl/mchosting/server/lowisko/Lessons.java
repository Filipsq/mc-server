package pl.mchosting.server.lowisko;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import pl.mchosting.server.api.UnderConstruction;

/**
 * Leads new players through the game, see {@link Course}: {@link ArrowLesson} from the first cast to the first fight, then
 * {@link TourLesson} to the own house, to everybody at the market and back to the port. It begins by itself and goes on where it
 * ended when the player comes back.
 */
final class Lessons implements Part, Listener {

    private final LowiskoPlugin game;
    private final Map<UUID, Lesson> lessons = new HashMap<>();

    Lessons(LowiskoPlugin game) {
        this.game = game;
    }

    /** Whether these are the very first minutes of a player: then there is only one voice, and nothing else is on the screen. */
    boolean teaches(Player player) {
        return lessons.get(player.getUniqueId()) instanceof ArrowLesson;
    }

    /** Whether the boat has to wait: the first lesson begins on the pier of the port, and the fisherman is there too. */
    boolean early(Player player, Journal journal) {
        return teaches(player) && journal.sold == 0 && Island.PORT.away(player.getX(), player.getZ()) < Lesson.PORT;
    }

    /** Whether somebody may not go to a settlement yet, because the first lesson goes on in the port; says so. */
    boolean stays(Player player) {
        if (!teaches(player) || Lagoon.here(player.getX())) {
            return false;
        }
        player.closeInventory();
        game.cheers().word(player, "", "<yellow>Najpierw naucz się łowić. <white>Dom poczeka!", 50);
        return true;
    }

    /** Whether a player is still led through the game: then nothing calls them away from the way. */
    boolean guides(Player player) {
        return lessons.containsKey(player.getUniqueId());
    }

    /** Whether the line above the hotbar belongs to a lesson now, see {@link Lesson#points}. */
    boolean points(Player player) {
        return of(player).filter(Lesson::points).isPresent();
    }

    private Optional<Lesson> of(Player player) {
        return Optional.ofNullable(lessons.get(player.getUniqueId()));
    }

    /** See {@link Lesson#wants}. */
    Optional<Species> wants(Player player) {
        return of(player).flatMap(Lesson::wants);
    }

    /** Whether the board at the side is away, see {@link Lesson#board}. */
    boolean hidesBoard(Player player) {
        return of(player).filter(lesson -> !lesson.board()).isPresent();
    }

    /** The player talks to somebody. Only those in a settlement count: the lesson shows where everybody is there. */
    void met(Player player, Journal journal, Isle.Role role) {
        if (!Lagoon.here(player.getX())) {
            return;
        }
        Course.with(role).filter(step -> Course.meet(journal, step)).ifPresent(step -> {
            game.save(player);
            of(player).ifPresent(lesson -> lesson.met(step));
        });
    }

    @Override
    public void join(Player player, Journal journal) {
        // Whoever has done something already has picked up the shells on the way, too.
        begin(player, journal, journal.caught == 0);
    }

    /** The lesson that is next, if there is any. */
    private void begin(Player player, Journal journal, boolean fresh) {
        Course.next(journal).ifPresent(next -> {
            game.getServer().getScheduler().runTaskAsynchronously(game, Fairway::prepare);
            Lesson lesson = next.compareTo(Course.Step.OSADA) < 0
                    ? new ArrowLesson(game, player, journal, fresh)
                    : new TourLesson(game, player, journal, fresh);
            lessons.put(player.getUniqueId(), lesson);
            lesson.begin();
            quiet(player, lesson);
            game.chart().turn(player);
        });
    }

    @Override
    public void tick(Player player, Journal journal) {
        Lesson lesson = lessons.get(player.getUniqueId());
        if (lesson == null) {
            return;
        }
        // The picture of a fight takes the board away, and brings it back.
        if (lesson.ticks % 20 == 0 && !game.angler(player).filter(Angler::away).isPresent()) {
            quiet(player, lesson);
        }
        lesson.ticks++;
        lesson.uses = false;
        // A race has its own arrow to the next gate and its clock, in the same line.
        if (game.races().racing(player)) {
            lesson.pause();
            return;
        }
        if (lesson.tick()) {
            lesson.arrows.tick();
            return;
        }
        stop(player);
        begin(player, journal, lesson.fresh);
        if (!guides(player)) {
            game.tried(player);
        }
    }

    /** The boat in the hand is meant and not the cook behind it: whoever has just talked to somebody still looks at them. */
    @EventHandler(priority = EventPriority.LOWEST)
    void onUse(PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();
        if (of(player).filter(lesson -> lesson.uses).isEmpty()) {
            return;
        }
        event.setCancelled(true);
        if (event.getHand() == EquipmentSlot.HAND) {
            int slot = player.getInventory().getHeldItemSlot();
            game.getServer().getScheduler().runTask(game, () -> game.click(player, slot, false));
        }
    }

    private void quiet(Player player, Lesson lesson) {
        game.occasions().quiet(player, true);
        game.panel().show(player, lesson.board());
    }

    private void stop(Player player) {
        Lesson lesson = lessons.remove(player.getUniqueId());
        if (lesson != null) {
            lesson.end();
            game.occasions().quiet(player, false);
            game.panel().show(player, true);
            game.chart().turn(player);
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
                .executes(context -> {
                    if (context.getSource().getExecutor() instanceof Player player) {
                        rehearse(player, Course.Step.values()[0]);
                    }
                    return 1;
                })
                .then(Commands.literal("stop").executes(context -> {
                    if (context.getSource().getExecutor() instanceof Player player) {
                        game.tried(player);
                    }
                    return 1;
                }))
                .then(Commands.argument("krok", StringArgumentType.word())
                        .suggests((context, list) -> {
                            Arrays.stream(Course.Step.values())
                                    .map(Course.Step::id)
                                    .filter(id -> id.startsWith(list.getRemainingLowerCase()))
                                    .forEach(list::suggest);
                            return list.buildFuture();
                        })
                        .executes(context -> {
                            if (context.getSource().getExecutor() instanceof Player player) {
                                String wanted = StringArgumentType.getString(context, "krok");
                                Arrays.stream(Course.Step.values())
                                        .filter(step -> step.id().equals(wanted))
                                        .findFirst()
                                        .ifPresentOrElse(
                                                step -> rehearse(player, step),
                                                () -> player.sendMessage(Texts.text(
                                                        "<red>Nie ma takiego kroku. Wybierz z podpowiedzi.")));
                            }
                            return 1;
                        })));
    }

    /** To try the lessons: with a journal of its own that is thrown away afterwards. */
    private void rehearse(Player player, Course.Step step) {
        Journal journal = new Journal();
        Course.skip(journal, step);
        game.rehearse(player, journal);
        if (Course.athome(step)) {
            game.homes().start(player);
        }
        player.sendMessage(Texts.text("<#8fe9ff>Próba samouczka. <white>Twój prawdziwy dziennik czeka bez zmian. "
                + "<click:run_command:'/lowisko samouczek stop'><yellow><u>Zakończ próbę</u></yellow></click>"));
    }
}
