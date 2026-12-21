package pl.mchosting.server.kosmetyki;

import com.destroystokyo.paper.ParticleBuilder;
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
 * players' effects. The owner always sees their own. Main thread only.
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

    /** The players near {@code at} who see the effects of {@code owner}. */
    static Viewers of(UUID owner, Location at, Set<UUID> hidingOthers) {
        World world = at.getWorld();
        List<Player> players = new ArrayList<>();
        for (Player viewer : world.getPlayers()) {
            if (EffectSettings.sees(viewer.getUniqueId(), owner, hidingOthers)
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
            boolean force) {
        if (players.isEmpty()) {
            return;
        }
        new ParticleBuilder(particle)
                .location(world, x, y, z)
                .count(count)
                .offset(offsetX, offsetY, offsetZ)
                .extra(extra)
                .data(data)
                .force(force)
                .receivers(players)
                .spawn();
    }
}
