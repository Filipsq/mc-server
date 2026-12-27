package pl.mchosting.server.lowisko;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.bukkit.World;
import org.bukkit.entity.Player;
import pl.mchosting.server.api.UnderConstruction;

/** The {@link Flock}s over the sea: whoever is near sees and hears them, and a float under them has more luck. */
final class Birds implements Part {

    /** Players this near see them. */
    private static final double SEEN = 170;

    /** Ticks between two looks at the clock and at who is near. */
    private static final int LOOK = 20;

    private final LowiskoPlugin game;

    /** One of the flocks and what is shown of it, null while nobody is near. */
    private static final class Swarm {
        private final Island island;
        private final int index;
        private Flock flock;
        private Scenery scenery;

        Swarm(Island island, int index) {
            this.island = island;
            this.index = index;
        }

        void hide() {
            if (scenery != null) {
                scenery.remove();
                scenery = null;
            }
        }
    }

    private final List<Swarm> swarms = new ArrayList<>();
    private World world;
    private int ticks;

    Birds(LowiskoPlugin game) {
        this.game = game;
        for (Island island : Island.values()) {
            for (int index = 0; index < Flock.EACH; index++) {
                swarms.add(new Swarm(island, index));
            }
        }
    }

    @Override
    public void open(World opened) {
        world = opened;
        look();
    }

    /** Whether birds circle over a place. */
    boolean over(double x, double z) {
        return swarms.stream().anyMatch(swarm -> swarm.flock.over(x, z));
    }

    /** The nearest flock that a boat can sail to. */
    Optional<Flock> nearest(double x, double z, Boat boat) {
        return swarms.stream()
                .map(swarm -> swarm.flock)
                .filter(flock -> boat.sails(flock.island().water))
                .min(Comparator.comparingDouble(flock -> flock.away(x, z)));
    }

    private static long millis() {
        return System.currentTimeMillis();
    }

    @Override
    public void tick() {
        if (world == null) {
            return;
        }
        if (ticks++ % LOOK == 0) {
            look();
        }
        for (Swarm swarm : swarms) {
            if (swarm.scenery != null) {
                swarm.scenery.tick((int) ((millis() - swarm.flock.begins() * 1000) / 50));
            }
        }
    }

    private void look() {
        long second = Math.floorDiv(millis(), 1000L);
        for (Swarm swarm : swarms) {
            if (swarm.flock == null || second >= swarm.flock.ends()) {
                swarm.hide();
                swarm.flock = Flock.at(swarm.island, swarm.index, second);
            }
            Flock flock = swarm.flock;
            boolean seen =
                    world.getPlayers().stream().anyMatch(player -> flock.away(player.getX(), player.getZ()) < SEEN);
            if (!seen) {
                swarm.hide();
            } else if (swarm.scenery == null) {
                swarm.scenery = Scenery.of(game, world, flock.x(), flock.z(), new FlockAct(flock));
            }
        }
    }

    @Override
    public void close() {
        swarms.forEach(Swarm::hide);
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> commands() {
        return List.of(Commands.literal("ptaki")
                .requires(source -> source.getSender().hasPermission(UnderConstruction.ENTER))
                .executes(context -> {
                    if (context.getSource().getExecutor() instanceof Player player) {
                        swarms.stream()
                                .map(swarm -> swarm.flock)
                                .sorted(Comparator.comparingDouble(flock -> flock.away(player.getX(), player.getZ())))
                                .limit(3)
                                .forEach(flock -> player.sendMessage(Texts.text("<#fff3b0>Ptaki: <white>"
                                        + Math.round(flock.away(player.getX(), player.getZ())) + " m "
                                        + Tide.way(flock.x() - player.getX(), flock.z() - player.getZ())
                                        + "<gray>, jeszcze " + (flock.ends() - millis() / 1000) + " s (x " + flock.x()
                                        + ", z " + flock.z() + ")")));
                    }
                    return 1;
                }));
    }
}
