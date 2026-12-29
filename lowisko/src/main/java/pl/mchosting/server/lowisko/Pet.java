package pl.mchosting.server.lowisko;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Player;

/** The little Lewiatan of everybody who has learned the whole tree: it goes with their boat, see {@link Calf}. */
final class Pet implements Part {

    /** Ticks between two poses; the players' games draw everything between. */
    private static final int BEAT = 2;

    /** The same beside a boat that lies still: there it only swims slow circles. */
    private static final int CALM = 4;

    /** Ticks between two looks at the ground below. */
    private static final int LOOK = 5;

    /** Where its middle is when only the back is over the water. */
    private static final double SWIMS = Beast.SURFACE - 0.22;

    /** A place is deep enough when the ground is so far below the water. */
    private static final int DEEP = 3;

    private static final class Little {
        private final Calf calf = new Calf(ThreadLocalRandom.current());
        private GiantBody body;
        private boolean out;
    }

    private final LowiskoPlugin game;
    private final Map<UUID, Little> pets = new HashMap<>();
    private World world;
    private int ticks;

    Pet(LowiskoPlugin game) {
        this.game = game;
    }

    @Override
    public void open(World opened) {
        world = opened;
    }

    @Override
    public void tick() {
        ticks++;
    }

    @Override
    public void tick(Player player, Journal journal) {
        Optional<Vessel> boat = journal.can(Skill.KORONA) ? game.boats().steered(player) : Optional.empty();
        if (boat.isEmpty()) {
            dive(pets.get(player.getUniqueId()));
            return;
        }
        Little little = pets.computeIfAbsent(player.getUniqueId(), key -> new Little());
        Vessel vessel = boat.get();
        Hull hull = vessel.hull;
        double wide = vessel.look.width() / 2;
        if (!little.out) {
            little.out = true;
            little.calf.appear(hull.x(), hull.z(), hull.yaw(), wide);
        }
        Calf.Turn turn = little.calf.swim(hull.x(), hull.z(), hull.yaw(), hull.pace(), vessel.look.length() / 2, wide);
        if (turn != Calf.Turn.SWIMS && little.body != null) {
            splash(little.calf, turn == Calf.Turn.LEAPS);
        }
        if (ticks % LOOK == 0) {
            look(little);
        }
        int beat = little.calf.flies() || hull.pace() > 0.02 ? BEAT : CALM;
        if (little.body != null && ticks % beat == 0) {
            little.body.pose(little.calf.pose(SWIMS), beat);
        }
    }

    /** Over the shallows it is not there at all: it would swim through the sand. */
    private void look(Little little) {
        int x = (int) Math.floor(little.calf.x());
        int z = (int) Math.floor(little.calf.z());
        boolean deep = Sea.floor(x, z) <= Sea.LEVEL - DEEP;
        if (little.body != null && little.body.broken()) {
            hide(little);
        }
        if (deep && little.body == null && world.isChunkLoaded(x >> 4, z >> 4)) {
            little.body = new GiantBody(
                    game,
                    world,
                    Giant.LEWIATAN,
                    little.calf.pose(SWIMS),
                    GiantBody.Look.BRIGHT,
                    false,
                    Calf.LONG / Giant.LEWIATAN.length);
        } else if (!deep) {
            little.calf.cross();
            hide(little);
        }
    }

    private void splash(Calf calf, boolean leaps) {
        Location at = new Location(world, calf.x(), Vessel.WATER + 0.1, calf.z());
        world.spawnParticle(Particle.SPLASH, at, leaps ? 16 : 28, 0.5, 0.05, 0.5, 0.1);
        world.spawnParticle(Particle.BUBBLE_POP, at, 8, 0.5, 0.02, 0.5, 0.02);
        world.playSound(
                at,
                leaps ? Sound.ENTITY_DOLPHIN_JUMP : Sound.ENTITY_DOLPHIN_SPLASH,
                SoundCategory.PLAYERS,
                0.35f,
                leaps ? 1.3f : 1.2f);
    }

    private void hide(Little little) {
        if (little.body != null) {
            little.body.remove();
            little.body = null;
        }
    }

    /** The player is ashore: it goes, and next time it comes up anew. */
    private void dive(Little little) {
        if (little == null || !little.out) {
            return;
        }
        if (little.body != null) {
            splash(little.calf, false);
        }
        hide(little);
        little.out = false;
    }

    @Override
    public void leave(Player player) {
        Little little = pets.remove(player.getUniqueId());
        if (little != null) {
            hide(little);
        }
    }

    @Override
    public void close() {
        pets.values().forEach(this::hide);
        pets.clear();
    }
}
