package pl.mchosting.server.kosmetyki;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * Who sees the particles of one player's cosmetics: everyone near, except the players who hid other
 * players' effects or do not see this player at all. The owner always sees their own. Main thread only.
 */
final class Viewers {

    /** Particles further away than this are not sent at all. */
    static final double RANGE = 48;

    private final World world;
    private final List<Player> players;

    private Viewers(World world, List<Player> players) {
        this.world = world;
        this.players = players;
    }

    /**
     * The players near {@code at} who see the effects of {@code owner}.
     *
     * @param blind those who do not see the owner (see {@link Unseen})
     */
    static Viewers of(UUID owner, Location at, Set<UUID> hidingOthers, Set<UUID> blind) {
        World world = at.getWorld();
        List<Player> players = new ArrayList<>();
        for (Player viewer : world.getPlayers()) {
            if (EffectSettings.sees(viewer.getUniqueId(), owner, hidingOthers)
                    && !blind.contains(viewer.getUniqueId())
                    && viewer.getLocation().distanceSquared(at) <= RANGE * RANGE) {
                players.add(viewer);
            }
        }
        return new Viewers(world, players);
    }

    World world() {
        return world;
    }

    /** Like {@link World#spawnParticle}, but only to these viewers. */
    <T> void spawnParticle(
            Particle particle,
            double x,
            double y,
            double z,
            int count,
            double offsetX,
            double offsetY,
            double offsetZ,
            double extra,
            T data,
            @SuppressWarnings("unused") boolean force) {
        // Sent to each viewer on its own; all of them are within RANGE, so "force" (far away) is not needed.
        for (Player viewer : players) {
            viewer.spawnParticle(particle, x, y, z, count, offsetX, offsetY, offsetZ, extra, data);
        }
    }
}
