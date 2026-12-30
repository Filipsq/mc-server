package pl.mchosting.server.lowisko;

/**
 * What a fight with a better fish asks its angler to do, see {@link Tussle}: a key of the keyboard, or a quick move of the mouse. All of
 * them are seen as moving pictures, see {@link Gestures}.
 */
enum Order {
    /** The fish runs to the right, and the rod pulls it to the left. */
    LEFT("A", -1, 0),
    RIGHT("D", 1, 0),
    /** The fish dives. */
    UP("W", 0, 1),
    /** The fish wants to leap, and the line must not tear. */
    DOWN("S", 0, -1),
    /** The same with the mouse, see {@link Wrist}. */
    SWING_LEFT("← MYSZKA", -1, 0),
    SWING_RIGHT("MYSZKA →", 1, 0),
    SWING_UP("↑ MYSZKA", 0, 1),
    SWING_DOWN("↓ MYSZKA", 0, -1),
    /** The space bar lifts the green field, and without it the field sinks. */
    HOLD("SPACJA", 0, 0),
    /** The fish is tired: the space bar pulls it out of the water. */
    LAND("SPACJA", 0, 0);

    /** What stands on the key, and what somebody without our pictures reads. */
    final String label;

    /** Where the rod goes: to the right and up are positive. */
    final int x;

    final int y;

    Order(String label, int x, int y) {
        this.label = label;
        this.x = x;
        this.y = y;
    }

    /** Whether it answers a jerk of the fish: one of the four keys that anybody walks with, or the mouse. */
    boolean pulls() {
        return x != 0 || y != 0;
    }

    /** Whether it is the mouse that has to move. */
    boolean swings() {
        return pulls() && ordinal() >= SWING_LEFT.ordinal();
    }

    /** The key that sends the rod the same way; itself if it is one. */
    Order way() {
        return swings() ? values()[ordinal() - SWING_LEFT.ordinal()] : this;
    }

    /** The other way. */
    Order opposite() {
        return switch (this) {
            case LEFT -> RIGHT;
            case RIGHT -> LEFT;
            case UP -> DOWN;
            case DOWN -> UP;
            case SWING_LEFT -> SWING_RIGHT;
            case SWING_RIGHT -> SWING_LEFT;
            case SWING_UP -> SWING_DOWN;
            case SWING_DOWN -> SWING_UP;
            case HOLD, LAND -> throw new IllegalStateException(this + " goes nowhere");
        };
    }
}
