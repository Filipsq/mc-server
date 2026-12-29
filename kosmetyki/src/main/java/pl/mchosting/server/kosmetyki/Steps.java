package pl.mchosting.server.kosmetyki;

/**
 * How the game of a player swings the limbs of that player who walks: by how far they went in each of its ticks. Their game
 * tells the server of every tick, so the server can count along. It only holds for their own game: everybody else's counts
 * from another moment, and by the steps it saw itself. Plain logic.
 */
final class Steps {

    private static final double QUICK = 0.4;

    /** No step is this long, in blocks: somebody was put somewhere else. */
    private static final double JUMP = 2;

    private double speed;
    private double position;
    private double last;
    private int coasting;

    /** One tick of the player's game later, in which it moved them this far over the ground, in blocks. */
    void step(double way) {
        if (coasting > 0) {
            coasting--;
        } else {
            last = way < JUMP ? way : 0;
        }
        speed += (target(last) - speed) * QUICK;
        position += speed;
    }

    /** The game does not know yet that the player was put somewhere else: for this many ticks they walk on over there. */
    void coast(int ticks) {
        coasting = ticks;
    }

    /** The limbs of somebody who sits, or whom their game made anew, start anew. */
    void stop() {
        speed = 0;
        position = 0;
        last = 0;
        coasting = 0;
    }

    /** A blow makes the limbs swing once. */
    void shake() {
        speed = 1.5;
    }

    private static double target(double way) {
        return Math.min(way * 4, 1);
    }

    /**
     * How the limbs will be in this many ticks, if the player goes on like now.
     *
     * @return where in the stride they are, in radians, and how far they swing: 0 to 1
     */
    Stride ahead(double ticks) {
        double fast = speed;
        double at = position;
        for (double rest = ticks; rest > 0; rest--) {
            double part = Math.min(1, rest);
            double next = fast + (target(last) - fast) * QUICK;
            at += next * part;
            fast += (next - fast) * part;
        }
        return new Stride((float) (at * 0.6662 % (2 * Math.PI)), (float) Math.min(1, fast));
    }

    /** @param phase of the left arm and the right leg, the others are half a circle ahead; {@code wide}: 0 for standing */
    record Stride(float phase, float wide) {

        static final Stride NONE = new Stride(0, 0);
    }
}
