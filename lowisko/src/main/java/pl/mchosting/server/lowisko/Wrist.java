package pl.mchosting.server.lowisko;

import java.util.Optional;

/**
 * Finds the swings in what the mouse of an angler does. A swing is a quick move to one side. It counts once, however far it goes; the next
 * one to the same side needs a hand that has rested before, and one to another side may follow at once. Slow looking around is none.
 */
final class Wrist {

    /** Degrees that count as a swing; what was moved before is soon forgotten. */
    static final double FLICK = 9;

    private static final double FORGETS = 0.76;

    /** A move in between two sides has to go so much more to one of them, or so many times as far. */
    private static final double CLEARLY = 1.4;

    private static final double FAR = 2;

    /** Degrees in one tick below which the hand rests, and for how many ticks: now and then the look of a player comes late. */
    private static final double CALM = 1.5;

    private static final int RESTS = 3;

    private double x;
    private double y;

    /** The last swing, as long as the hand has not rested since, and for how many ticks it rests. */
    private Order last;

    private int calm;

    /**
     * One tick.
     *
     * @param right degrees to the right
     * @param up degrees upwards
     * @return the swing that this move has completed
     */
    Optional<Order> moves(double right, double up) {
        calm = Math.hypot(right, up) < CALM ? calm + 1 : 0;
        if (calm >= RESTS) {
            last = null;
        }
        x = x * FORGETS + right;
        y = y * FORGETS + up;
        double most = Math.max(Math.abs(x), Math.abs(y));
        double least = Math.min(Math.abs(x), Math.abs(y));
        double far = Math.hypot(x, y);
        if (far < FLICK || most < least * CLEARLY && far < FLICK * FAR) {
            return Optional.empty();
        }
        Order swing = Math.abs(x) >= Math.abs(y)
                ? x < 0 ? Order.SWING_LEFT : Order.SWING_RIGHT
                : y < 0 ? Order.SWING_DOWN : Order.SWING_UP;
        x = 0;
        y = 0;
        if (swing == last) {
            // Still the same one.
            return Optional.empty();
        }
        last = swing;
        return Optional.of(swing);
    }
}
