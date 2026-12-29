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

    private static final AuraPattern.Offset HERE = new AuraPattern.Offset(0, 0, 0);

    private final World world;
    private final UUID owner;
    private final List<Player> players;
    /** How much further on the owner gets a particle, and how much everybody else. */
    private final AuraPattern.Offset own;

    private final AuraPattern.Offset others;

    private Viewers(World world, UUID owner, List<Player> players, AuraPattern.Offset own, AuraPattern.Offset others) {
        this.world = world;
        this.owner = owner;
        this.players = players;
        this.own = own;
        this.others = others;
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
        return new Viewers(world, owner, players, HERE, HERE);
    }

    /**
     * The same ones, for something on the body of the owner: everybody gets it where that is in their own game.
     *
     * @param carried whether the owner sits on something, which takes them along in their own game as in all others
     * @param early how many ticks from now the body is to be there (see {@link Lag#others})
     */
    Viewers onBody(Lag lag, int ping, boolean carried, int early) {
        AuraPattern.Offset seen = lag.others(early);
        return new Viewers(world, owner, players, carried ? seen : lag.own(ping, early), seen);
    }

    /** Only the owner of these, or only everybody else: the two do not see the arms of the owner alike. */
    Viewers only(boolean own) {
        List<Player> some = players.stream()
                .filter(viewer -> viewer.getUniqueId().equals(owner) == own)
                .toList();
        return new Viewers(world, owner, some, this.own, others);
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
            AuraPattern.Offset on = viewer.getUniqueId().equals(owner) ? own : others;
            viewer.spawnParticle(
                    particle, x + on.x(), y + on.y(), z + on.z(), count, offsetX, offsetY, offsetZ, extra, data);
        }
    }
}
