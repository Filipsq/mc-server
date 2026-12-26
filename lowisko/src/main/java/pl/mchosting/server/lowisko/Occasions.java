package pl.mchosting.server.lowisko;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.bukkit.World;
import org.bukkit.entity.Player;
import pl.mchosting.server.api.UnderConstruction;

/** The events of the {@link Almanac} in the game: who is told, what is shown and what a float there catches. */
final class Occasions implements Part {

    /** Players this near see the {@link Scenery}. */
    private static final int NEAR = 150;

    private final LowiskoPlugin game;
    private World world;
    private Almanac.Entry shown;
    private Scenery scenery;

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

    /** The event that is on now. */
    Optional<Almanac.Entry> now() {
        long second = Math.floorDiv(clock(), 1000L);
        return Optional.of(Almanac.next(second)).filter(entry -> entry.on(second));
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
                .then(Commands.argument("rodzaj", StringArgumentType.word())
                        .suggests((context, list) -> {
                            Arrays.stream(Occasion.values())
                                    .map(Occasion::id)
                                    .filter(id -> id.startsWith(list.getRemainingLowerCase()))
                                    .forEach(list::suggest);
                            return list.buildFuture();
                        })
                        .executes(context -> {
                            start(
                                    (Player) context.getSource().getExecutor(),
                                    StringArgumentType.getString(context, "rodzaj"));
                            return 1;
                        })));
    }

    /** Sets the clock of the events to five seconds before the next one of this kind, until the server restarts. */
    private void start(Player player, String kind) {
        Optional<Occasion> wanted = Arrays.stream(Occasion.values())
                .filter(each -> each.id().equals(kind))
                .findFirst();
        if (wanted.isEmpty()) {
            player.sendMessage(Texts.text("<red>Nie ma takiego eventu. Wybierz z podpowiedzi."));
            return;
        }
        Almanac.Entry entry = Almanac.next(Math.floorDiv(clock(), 1000L) + Almanac.STAYS);
        while (entry.occasion() != wanted.get()) {
            entry = Almanac.entry(entry.number() + 1);
        }
        ahead += entry.begins() - 5 - Math.floorDiv(clock(), 1000L);
        player.sendMessage(Texts.text("<green>Za chwilę: <white>" + entry.occasion().label + "</white>, x "
                + entry.spot().x() + ", z " + entry.spot().z()));
    }
}
