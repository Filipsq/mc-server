package pl.mchosting.server.lowisko;

/** What a fight with a better fish asks its angler to do, see {@link Tussle}. Every order has one sign and one way to follow it. */
enum Order {
    LEFT("W LEWO", -1, 0),
    RIGHT("W PRAWO", 1, 0),
    /** The fish dives. */
    UP("W GÓRĘ", 0, 1),
    /** The fish wants to leap, and the line must not tear. */
    DOWN("W DÓŁ", 0, -1),
    /** The fish pulls straight away: stand firm with the space bar and let go in the golden field. */
    HOLD("TRZYMAJ SPACJĘ", 0, 0),
    /** The fish shakes its head: strike with the left button when the ring closes. */
    STRIKE("LEWY PRZYCISK", 0, 0),
    /** The fish is tired: reel in with the right button. */
    REEL("KLIKAJ PRAWYM", 0, 0);

    /** What the angler reads. */
    final String label;

    /** Where the mouse has to go: to the right and up are positive. */
    final int x;

    final int y;

    Order(String label, int x, int y) {
        this.label = label;
        this.x = x;
        this.y = y;
    }

    /** Whether the rod is swung with the mouse. */
    boolean swings() {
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
