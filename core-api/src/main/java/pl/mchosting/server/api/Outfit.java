package pl.mchosting.server.api;

import java.util.List;
import java.util.Map;

/**
 * A suit of armour a game puts on a player (see {@link Outfits}). Models, layers and names are those of the resource
 * pack, without its namespace.
 *
 * @param worn what is worn in each place; places that are not there stay bare
 * @param parts models that hang on the body and may move
 */
public record Outfit(Map<Place, Piece> worn, List<Part> parts) {

    public static final Outfit NONE = new Outfit(Map.of(), List.of());

    public Outfit {
        worn = Map.copyOf(worn);
        parts = List.copyOf(parts);
    }

    public enum Place {
        HEAD,
        CHEST,
        LEGS,
        FEET
    }

    /**
     * An item in an armour slot of the player.
     *
     * @param model the item model: the helmet on the head, for the other places only the icon in the inventory
     * @param layer the equipment picture the game wraps around the body, or null on the head, where the model shows
     * @param name name of the item, in MiniMessage
     * @param lines what it does, in MiniMessage
     */
    public record Piece(String model, String layer, String name, List<String> lines) {
        public Piece {
            lines = List.copyOf(lines);
        }
    }

    /**
     * Who sees a part. The wearer has it right before their eyes, so they get a part of their own instead: a copy without
     * the sides that look at their eyes covers nothing, yet it is whole when they look at themselves from outside.
     */
    public enum Seen {
        EVERYBODY,
        OTHERS,
        WEARER
    }

    /**
     * A model that hangs on the body.
     *
     * @param back worn on the back: it gives way to a cape, wings or a backpack the player bought
     * @param facing always turned to whoever looks at it; its place is then counted as if the player stood face to
     *     face with them
     */
    public record Part(String model, Seen seen, boolean back, boolean facing) {}

    /**
     * Where a part is. Places are pixels of the player's skin: {@code x} to the right hand, {@code y} up from the
     * ground, {@code z} to the back. A standing player's neck is at height 24. Turns are radians, first around z, then
     * around y, then around x.
     *
     * @param size of the model, 1 for the size it was made in
     * @param ticks how long the part takes to get there, 0 for a jump
     */
    public record Pose(
            double x, double y, double z, double turnX, double turnY, double turnZ, double size, int ticks) {}
}
