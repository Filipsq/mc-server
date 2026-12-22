package pl.mchosting.server.legendy.vfx;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.joml.Vector3fc;

/**
 * The way the weapon in a player's hands goes during one attack: from the hand, through the blow, back into the hand.
 * Swings are data, read from {@code walka/ruch.yml}. Ticks are counted from the tick the damage is applied.
 */
public record Swing(String name, List<Key> keys, int rest) {
    /** How large a weapon that reaches for its spot may be. */
    private static final double SHORTEST = 1.3, LONGEST = 4;

    /** Ticks a weapon stays where its last blow ended, unless the swing says otherwise. */
    private static final int REST = 3;

    /**
     * One pose of the weapon.
     *
     * @param at the tick it is reached
     * @param level true when it belongs to the ground, like a hammer that lies on it; false when it goes up and down
     *     with the view, like everything held in the hand
     * @param reach true when the weapon grows until its head lands on the spot the attack was aimed at
     */
    public record Key(int at, Grip grip, boolean level, boolean reach) {}

    /**
     * How a weapon looks in the hand when nothing is happening, so that a swing can begin and end there.
     *
     * @param model the model with the end of the handle on its origin
     * @param length from there to the middle of the head
     * @param girth from the middle of the head to the side that strikes
     * @param eyes in the player's own view
     * @param side as others see it, in the frame of the player's eyes
     */
    public record Carry(String model, double length, double girth, Grip eyes, Grip side) {
        /** Drawn back a little: the answer to a click before the server has said anything. */
        public Grip ready() {
            return lean(eyes, 14);
        }

        /** Below the edge of the screen, where the game raises an item from when it comes into the hand. */
        public Grip lowered() {
            return eyes.moved(0, -.6, 0);
        }

        private static Grip lean(Grip grip, double degrees) {
            return new Grip(
                    grip.place(),
                    new org.joml.Quaternionf(grip.turn()).rotateZ((float) Math.toRadians(degrees)),
                    grip.size());
        }
    }

    /** The swings of the book and the weapons they are drawn for. */
    public record Book(Map<String, Carry> weapons, Map<String, Swing> swings) {}

    private static final String WEAPONS = "_w_dloni";

    @SuppressWarnings("unchecked")
    public static Book parse(Map<String, Object> raw) {
        Map<String, Carry> weapons = new LinkedHashMap<>();
        Map<String, Swing> swings = new LinkedHashMap<>();
        for (var entry : raw.entrySet())
            try {
                if (entry.getKey().equals(WEAPONS))
                    for (var one : ((Map<String, Map<String, Object>>) entry.getValue()).entrySet())
                        weapons.put(
                                one.getKey(),
                                new Carry(
                                        one.getValue().get("model").toString(),
                                        Layer.number(one.getValue(), "length", 1),
                                        Layer.number(one.getValue(), "girth", 0),
                                        Grip.parse((Map<String, Object>)
                                                one.getValue().get("eyes")),
                                        Grip.parse((Map<String, Object>)
                                                one.getValue().get("side"))));
                else swings.put(entry.getKey(), read(entry.getKey(), (List<Map<String, Object>>) entry.getValue()));
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Swing " + entry.getKey() + ": " + e.getMessage(), e);
            }
        return new Book(weapons, swings);
    }

    private static Swing read(String name, List<Map<String, Object>> rows) {
        List<Key> keys = new ArrayList<>();
        int rest = REST;
        for (Map<String, Object> row : rows) {
            if (row.containsKey("rest")) rest = (int) Layer.number(row, "rest", REST);
            if (!row.containsKey("at")) continue;
            int at = (int) Layer.number(row, "at", 0);
            if (!keys.isEmpty() && at <= keys.getLast().at())
                throw new IllegalArgumentException("ticks must grow, " + at);
            keys.add(new Key(
                    at, Grip.parse(row), Boolean.TRUE.equals(row.get("level")), Boolean.TRUE.equals(row.get("reach"))));
        }
        if (keys.isEmpty()) throw new IllegalArgumentException("no poses");
        return new Swing(name, List.copyOf(keys), rest);
    }

    /** Tick on which the weapon starts back to the hand. */
    public int back() {
        return keys.getLast().at() + rest;
    }

    /** The first pose reached after {@code clock}, or null when the blow is over. */
    public Key after(int clock) {
        for (Key key : keys) if (key.at() > clock) return key;
        return null;
    }

    /** The grip of a key for an attack aimed at {@code spot} (in the frame of the eyes, level with the ground). */
    static Grip aimed(Key key, Carry carry, Vector3fc spot) {
        if (!key.reach() || spot == null) return key.grip();
        return key.grip().reaching(spot, carry.length(), carry.girth(), SHORTEST, LONGEST);
    }
}
