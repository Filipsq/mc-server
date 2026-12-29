package pl.mchosting.server.lowisko;

import org.joml.Vector3f;

/**
 * What the double does after a fight that was won ({@link Stance}): it jumps for joy while the fish is in the air, catches it with one
 * hand, which goes down under the weight, and then stands there proudly with the rod on its shoulder. It is never quite still.
 *
 * <p>Pixels and degrees as in {@link Stance}; sides as there, too: 1 is its right and -1 its left.
 */
final class Cheer {

    /** Ticks from one jump to the next, the part of them in which it is still on the ground and how high it goes. */
    private static final int JUMPS = 13;

    private static final double CROUCHES = 0.3;
    private static final double HIGH = 7;

    /** So long before the fish is there it is back on the ground after its last jump. */
    private static final int LANDS = 2;

    /** Until so many ticks after that it moves as fast as it can. */
    private static final int CALM = 8;

    /** Where the hand holds the end of the tail: beside the body and ahead of it. */
    static final float PALM = 11;

    private static final float BEFORE = 3.2f;

    /** How high it likes to hold a light fish, how much lower a heavy one and how high it can. */
    private static final double LIFTED = 20.5;

    private static final double PULLS = 2.5;
    static final double HIGHEST = 25;

    /** After so many ticks it holds the fish up once more. */
    private static final int PROUD = 22;

    /** Ticks in which it looks at its fish and back into the picture. */
    private static final double GLANCES = 64;

    private final int side;
    private final double heavy;
    private final double hand;
    private final int arrives;
    private int tick;

    /**
     * @param side where the fish comes
     * @param heavy how heavy it is, 0 to 1
     * @param hand how high above the ground it is held
     * @param arrives the tick in which it is there
     */
    Cheer(int side, double heavy, double hand, int arrives) {
        this.side = side;
        this.heavy = heavy;
        this.hand = hand;
        this.arrives = arrives;
    }

    /** How high the hand is with a fish that can be held at any height. */
    static double lifted(double heavy) {
        return LIFTED - PULLS * heavy;
    }

    /**
     * Pixels between the feet, with the one ahead that is farther from the eyes: they look from the side of the fish, and the other
     * way around one leg hides the other.
     */
    private double stride(double wide) {
        return side * wide;
    }

    /** Whether it moves faster than somebody who fights: until the fish lies in its hand. */
    boolean quick() {
        return tick < arrives + CALM;
    }

    void tick(Stance stance) {
        int since = tick - arrives;
        if (since < -LANDS) {
            joy(stance);
        } else if (since < 0) {
            stance.hops(0);
            waits(stance);
        } else {
            carries(stance, since);
        }
        tick++;
    }

    /** The fish is still in the air: up and down, with the fist as high as it goes. In the last jump the hand is already open. */
    private void joy(Stance stance) {
        double all = arrives - LANDS;
        int jumps = Math.max(1, (int) (all / JUMPS));
        double done = tick * jumps / all;
        double way = (done - Math.floor(done) - CROUCHES) / (1 - CROUCHES);
        boolean crouches = way < 0;
        stance.hops(crouches ? 0 : 4 * HIGH * way * (1 - way));
        if (done > jumps - 1 && way > 0.5) {
            waits(stance);
            return;
        }
        stance.take(new Stance.Pose(
                crouches ? 2 : 14,
                side * 10,
                0,
                crouches ? 4.5 : 0,
                1,
                stride(9),
                -side * 20,
                74,
                6,
                1.5,
                16,
                -side * 3,
                side * 8));
        stance.opens(side, new Vector3f(-side * 8.5f, crouches ? -3 : 8.5f, crouches ? 5 : 1.5f));
    }

    /** It goes down into the knees and looks where the fish is. */
    private void waits(Stance stance) {
        stance.take(new Stance.Pose(
                2, side * 8, 0, 3.4, 0.2, stride(9.5), side * 34, 112, 5, 2, 18, -side * 5.5, side * 26));
        stance.holds(side, new Vector3f(-side * PALM, (float) hand - 1, BEFORE));
    }

    private void carries(Stance stance, int since) {
        double sinks = sinks(heavy, since);
        double sways = Math.sin(since * 2 * Math.PI / 46) * (1 - Math.exp(-since / 14.0));
        double glances = Math.clamp(1.6 * Math.cos((since - 6) * 2 * Math.PI / GLANCES) - 0.4, 0, 1);
        // Against the weight the body hangs over to the other side.
        double leans = 4 * heavy * (1 - Math.exp(-since / 9.0));
        stance.hops(hop(heavy, since));
        stance.take(new Stance.Pose(
                3 - sinks * 0.8 + sways,
                side * 9 + sways * 5,
                side * (sinks * 1.3 - leans) + sways * 2.5,
                0.8 + 1.4 * heavy + Math.max(0, sinks) * 0.9 + 0.4 * Math.abs(sways),
                0.3 + sways * 0.4,
                stride(8.5),
                side * 34,
                114 + sways * 4 + sinks * 1.5,
                5,
                2,
                4 + 6 * glances,
                -side * 5.5,
                side * 34 * glances));
        stance.holds(side, new Vector3f(-side * PALM, (float) (hand - sinks + idle(since)), BEFORE));
    }

    /** The hand and what lies in it give way under the weight, come back and are calm soon. */
    private static double sinks(double heavy, double since) {
        return (2 + 5 * heavy) * Math.exp(-since / 6) * Math.sin(since * 0.42);
    }

    private static double idle(double since) {
        return 0.9 * Math.sin(since * 0.12);
    }

    /** One more little jump, the lighter the fish the higher. */
    private static double hop(double heavy, double since) {
        double way = (since - PROUD) / 8;
        return way <= 0 || way >= 1 ? 0 : (4 - 2.6 * heavy) * 4 * way * (1 - way);
    }

    /**
     * How much higher the fish is than when it came, in blocks, so that it always lies in the hand.
     *
     * @param since ticks since it is there
     */
    static double lifts(double heavy, double since) {
        return (hop(heavy, since) + idle(since) - sinks(heavy, since)) * Stance.PIXEL;
    }
}
