package pl.mchosting.server.legendy.vfx;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * The way the weapon in a player's hands goes during one attack: from the hand, through the blow, back into the hand.
 * Swings are data, read from {@code walka/ruch.yml}. Ticks are counted from the tick the damage is applied.
 *
 * @param right the way of the weapon in the right hand, or null when that hand stays where it is
 * @param left the same for the second weapon of a pair (gauntlets, daggers), written as if it were in the right hand:
 *     the game shows it in a mirror
 * @param muzzles where its projectiles leave the weapon, one place after another; none when nothing special is said
 */
public record Swing(String name, Track right, Track left, List<Vector3fc> muzzles) {
    /** How large a weapon that reaches for its spot may be. */
    private static final double SHORTEST = 1.3, LONGEST = 4;

    /**
     * The look of a weapon that was thrown: the hand is empty while the weapon itself is the projectile. It is caught
     * again ({@link #CATCH}), or a later pose of the same swing has a new one in the hand.
     */
    public static final String THROWN = "rzucona";
    /** What the name of a swing ends with that shows how a thrown weapon is caught; its ticks count from the catch. */
    public static final String CATCH = "_powrot";

    /** Ticks a weapon stays where its last blow ended, unless the swing says otherwise. */
    private static final int REST = 3;

    /**
     * One pose of the weapon.
     *
     * @param at the tick it is reached
     * @param level true when it belongs to the ground, like a hammer that lies on it; false when it goes up and down
     *     with the view, like everything held in the hand
     * @param reach true when the weapon grows until its head lands on the spot the attack was aimed at
     * @param look the model the weapon turns into on the way here (a crossbow that unfolds), {@link #THROWN} when it
     *     has left the hand, or null for its own
     */
    public record Key(int at, Grip grip, boolean level, boolean reach, String look) {}

    /** The way of the weapon in one hand: its poses in order and how many ticks it stays in the last one. */
    public record Track(List<Key> keys, int rest) {
        /** Tick on which the weapon starts back to the hand. */
        public int back() {
            return keys.getLast().at() + rest;
        }

        /** True when the weapon is thrown on this way. */
        public boolean throwsIt() {
            return keys.stream().anyMatch(key -> THROWN.equals(key.look()));
        }

        /** True when the hand is still empty at the end of the way: somebody has to catch the weapon. */
        public boolean endsEmpty() {
            return THROWN.equals(keys.getLast().look());
        }

        /** The first pose reached after {@code clock}, or null when the blow is over. */
        public Key after(int clock) {
            for (Key key : keys) if (key.at() > clock) return key;
            return null;
        }
    }

    /**
     * How a weapon looks in the hand when nothing is happening, so that a swing can begin and end there.
     *
     * @param model the model with the end of the handle on its origin
     * @param length from there to the middle of the head
     * @param girth from the middle of the head to the side that strikes
     * @param eyes in the player's own view
     * @param side as others see it, in the frame of the player's eyes
     * @param ready drawn back a little, in the player's own view: the answer to a click before the server has said
     *     anything
     */
    public record Carry(String model, double length, double girth, Grip eyes, Grip side, Grip ready) {
        /** Below the edge of the screen, where the game raises an item from when it comes into the hand. */
        public Grip lowered() {
            return eyes.moved(0, -.6, 0);
        }

        @SuppressWarnings("unchecked")
        private static Carry parse(Map<String, Object> raw) {
            return new Carry(
                    raw.get("model").toString(),
                    Layer.number(raw, "length", 1),
                    Layer.number(raw, "girth", 0),
                    Grip.parse((Map<String, Object>) raw.get("eyes")),
                    Grip.parse((Map<String, Object>) raw.get("side")),
                    Grip.parse((Map<String, Object>) raw.get("ready")));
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
                        weapons.put(one.getKey(), Carry.parse(one.getValue()));
                else swings.put(entry.getKey(), swing(entry.getKey(), entry.getValue()));
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Swing " + entry.getKey() + ": " + e.getMessage(), e);
            }
        for (Swing swing : swings.values())
            if (swing.right != null && swing.right.endsEmpty() && !swings.containsKey(swing.name + CATCH))
                throw new IllegalArgumentException(swing.name + " throws the weapon and nobody catches it");
        return new Book(weapons, swings);
    }

    /** Reads the way of one weapon, a list of poses, or of a pair: {@code right} and {@code left}, each such a list. */
    @SuppressWarnings("unchecked")
    private static Swing swing(String name, Object raw) {
        if (raw instanceof Map<?, ?> hands) {
            var right = (List<Map<String, Object>>) hands.get("right");
            var left = (List<Map<String, Object>>) hands.get("left");
            return new Swing(name, read(right), read(left), muzzles(right));
        }
        var rows = (List<Map<String, Object>>) raw;
        return new Swing(name, read(rows), null, muzzles(rows));
    }

    /** Reads {@code {muzzle: [[right, up, ahead], ...]}}. */
    private static List<Vector3fc> muzzles(List<Map<String, Object>> rows) {
        List<Vector3fc> places = new ArrayList<>();
        if (rows != null)
            for (Map<String, Object> row : rows)
                if (row.get("muzzle") instanceof List<?> list)
                    for (Object place : list) {
                        double[] at = Layer.list(place, 3, 0);
                        places.add(new Vector3f((float) at[0], (float) at[1], (float) -at[2]));
                    }
        return List.copyOf(places);
    }

    private static Track read(List<Map<String, Object>> rows) {
        if (rows == null) return null;
        List<Key> keys = new ArrayList<>();
        int rest = REST;
        String look = null;
        for (Map<String, Object> row : rows) {
            // The weapon stays what it turned into until another pose says otherwise.
            if (row.containsKey("look")) look = (String) row.get("look");
            if (row.containsKey("rest")) rest = (int) Layer.number(row, "rest", REST);
            if (!row.containsKey("at")) continue;
            int at = (int) Layer.number(row, "at", 0);
            if (!keys.isEmpty() && at <= keys.getLast().at())
                throw new IllegalArgumentException("ticks must grow, " + at);
            keys.add(new Key(
                    at,
                    Grip.parse(row),
                    Boolean.TRUE.equals(row.get("level")),
                    Boolean.TRUE.equals(row.get("reach")),
                    look));
        }
        if (keys.isEmpty()) throw new IllegalArgumentException("no poses");
        return new Track(List.copyOf(keys), rest);
    }

    /** The ways of the hands that strike. */
    public List<Track> tracks() {
        return Stream.of(right, left).filter(Objects::nonNull).toList();
    }

    /** Tick on which the last weapon starts back to its hand. */
    public int back() {
        return tracks().stream().mapToInt(Track::back).max().orElseThrow();
    }

    /**
     * Where a projectile leaves the weapon, in the view of its player: the place the book names or, for a weapon that
     * shoots, its front at the moment of the shot. Null for a blade that throws a wave: that one starts in the middle.
     */
    public Vector3fc muzzle(Carry carry, boolean shoots, int lane) {
        if (!muzzles.isEmpty()) return muzzles.get(lane % muzzles.size());
        if (!shoots || right == null) return null;
        for (Key key : right.keys()) if (key.at() == 0) return key.grip().along(carry.length());
        return null;
    }

    /** The grip of a key for an attack aimed at {@code spot} (in the frame of the eyes, level with the ground). */
    static Grip aimed(Key key, Carry carry, Vector3fc spot) {
        if (!key.reach() || spot == null) return key.grip();
        return key.grip().reaching(spot, carry.length(), carry.girth(), SHORTEST, LONGEST);
    }
}
