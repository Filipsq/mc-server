package pl.mchosting.server.lowy;

import org.bukkit.Location;
import org.bukkit.entity.Entity;

/**
 * Moves the animals that must stay where the game has them. {@link GameListener} stops Minecraft's own teleports of
 * these, like an enderman's, and Paper asks it about every move by a plugin too, so the game's moves go through here.
 * Main thread only.
 */
final class OwnMoves {

    private static Entity moving;

    private OwnMoves() {}

    static void teleport(Entity entity, Location to) {
        moving = entity;
        try {
            entity.teleport(to);
        } finally {
            moving = null;
        }
    }

    /** Whether the game itself is moving this animal just now. */
    static boolean moves(Entity entity) {
        return entity.equals(moving);
    }
}
