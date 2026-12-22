package pl.mchosting.server.lowy;

import org.bukkit.Location;
import org.bukkit.entity.Entity;

/** The moves of animals by the game itself. Main thread only. */
final class OwnMoves {

    /**
     * Ticks between the move of an animal and the moment the players see it there. Blocks and lights of a show come
     * at once.
     */
    static final int LATE = 2;

    /** Too little to see. */
    private static final double SWAY = .003;

    private static Entity moving;

    private OwnMoves() {}

    /**
     * Moves an animal that must stay where the game has it. {@link GameListener} stops Minecraft's own teleports of
     * these, like an enderman's, and Paper asks it about every move by a plugin too, so the game's moves go through
     * here.
     */
    static void teleport(Entity entity, Location to) {
        moving = entity;
        try {
            entity.teleport(to);
        } finally {
            moving = null;
        }
    }

    /**
     * A step of an animal in a show, for every tick. Minecraft tells the players about an animal only every third
     * tick, and when it stands still only its head turns while the body follows in jerks: too rough next to the
     * dice, blocks and lights of a show. Here it sways a little, which counts as walking, so the whole animal turns,
     * and its frost changes, because a change of its data is sent at once, together with its place and size.
     */
    static void show(Entity entity, Location to, int tick) {
        boolean even = tick % 2 == 0;
        teleport(entity, to.clone().add(even ? SWAY : -SWAY, 0, 0));
        entity.setFreezeTicks(even ? 1 : 2);
    }

    /** Whether the game itself is moving this animal just now. */
    static boolean moves(Entity entity) {
        return entity.equals(moving);
    }
}
