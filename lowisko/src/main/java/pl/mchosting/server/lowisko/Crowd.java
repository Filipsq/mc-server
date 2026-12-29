package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.joml.Vector3f;

/**
 * The players around a scene on the water, by how far away they are: who is near gets every spark, everybody on this part of the sea
 * only what can be seen from there. Places are in blocks from its middle at the top of the water.
 */
final class Crowd implements Scenery {

    private static final double NEAR = 64;

    /** Behind this there is nothing but the haze. */
    private static final double FAR = 240;

    /** Ticks between two looks at who is where. */
    private static final int LOOK = 10;

    private final World world;
    private final double x;
    private final double z;
    private List<Player> near = List.of();
    private List<Player> far = List.of();
    private int ticks;

    Crowd(World world, double x, double z) {
        this.world = world;
        this.x = x;
        this.z = z;
    }

    @Override
    public void tick(int age) {
        if (ticks++ % LOOK == 0) {
            near = within(0, NEAR);
            far = within(NEAR, FAR);
        }
    }

    private List<Player> within(double from, double to) {
        return world.getPlayers().stream()
                .filter(player -> away(player) >= from && away(player) < to)
                .toList();
    }

    double away(Player player) {
        return Math.hypot(player.getX() - x, player.getZ() - z);
    }

    /** Whether this is true for one of the players in so many blocks around. */
    boolean anybody(double reach, Predicate<Player> which) {
        return near.stream().anyMatch(player -> away(player) < reach && which.test(player));
    }

    Location at(Vector3f place) {
        return new Location(world, x + place.x, Vessel.WATER + place.y, z + place.z);
    }

    /** Particles for those who are near. */
    void near(Particle kind, Vector3f place, int count, double wide, double high, double speed, Object data) {
        spawn(near, kind, at(place), count, wide, high, wide, speed, data);
    }

    void near(Particle kind, Vector3f place, int count, double wide, double high, double speed) {
        near(kind, place, count, wide, high, speed, null);
    }

    /** One particle that flies a way of its own, in blocks a tick. */
    void near(Particle kind, Vector3f place, Vector3f way) {
        spawn(near, kind, at(place), 0, way.x, way.y, way.z, 1, null);
    }

    /** Particles for everybody from whose place they can be seen. */
    void everybody(Particle kind, Vector3f place, int count, double wide, double high, double speed, Object data) {
        near(kind, place, count, wide, high, speed, data);
        spawn(far, kind, at(place), count, wide, high, wide, speed, data);
    }

    void everybody(Particle kind, Vector3f place, Vector3f way) {
        near(kind, place, way);
        spawn(far, kind, at(place), 0, way.x, way.y, way.z, 1, null);
    }

    /** Only for those far away. */
    void far(Particle kind, Vector3f place, Object data) {
        spawn(far, kind, at(place), 1, 0, 0, 0, 0, data);
    }

    private static void spawn(
            List<Player> players,
            Particle kind,
            Location at,
            int count,
            double x,
            double y,
            double z,
            double speed,
            Object data) {
        for (Player player : players) {
            // Without the last word the game shows nothing that is more than 32 blocks away.
            player.spawnParticle(kind, at, count, x, y, z, speed, data, true);
        }
    }

    /** @param volume above 1 it is not louder but heard from farther away: 16 blocks for each */
    void sound(Vector3f place, Sound sound, double volume, double pitch) {
        world.playSound(at(place), sound, SoundCategory.AMBIENT, (float) volume, (float) pitch);
    }
}
