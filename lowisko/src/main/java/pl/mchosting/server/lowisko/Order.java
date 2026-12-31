package pl.mchosting.server.lowisko;

/** What a fight with a better fish asks its angler to do, see {@link Tussle}. Every order is one key of the keyboard. */
enum Order {
    /** The fish runs to the right, and the rod pulls it to the left. */
    LEFT("A", -1, 0),
    RIGHT("D", 1, 0),
    /** The fish dives. */
    UP("W", 0, 1),
    /** The fish wants to leap, and the line must not tear. */
    DOWN("S", 0, -1),
    /** The space bar lifts the green field, and without it the field sinks. */
    HOLD("SPACJA", 0, 0),
    /** The fish is tired: the space bar pulls it out of the water. */
    LAND("SPACJA", 0, 0);

    /** What stands on the key. */
    final String label;

    /** Where the rod goes: to the right and up are positive. */
    final int x;

    final int y;

    Order(String label, int x, int y) {
        this.label = label;
        this.x = x;
        this.y = y;
    }

    /** Whether it answers a jerk of the fish: one of the four keys that anybody walks with. */
    boolean pulls() {
        return x != 0 || y != 0;
    }

    /** The other way. */
    Order opposite() {
        return switch (this) {
            case LEFT -> RIGHT;
            case RIGHT -> LEFT;
            case UP -> DOWN;
            case DOWN -> UP;
            default -> throw new IllegalStateException(this + " goes nowhere");
        };
    }
}
