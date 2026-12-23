package pl.mchosting.server.lowy;

/**
 * One throw of the two dice: they fly from the hunter, bounce off the ground before the animal and
 * stop beside it. When the first one shows a six the second keeps rolling longer, on a lucky throw
 * and on an unlucky one alike, so the wait never gives the result away.
 */
record DiceThrow(DiceRoll.Pair pair, boolean tense) {

    /** The first throws are too quick for a wait. */
    private static final int FIRST_TENSE = 2;

    /** Part of the throw when a die stops: usually, and the second one of a tense throw. */
    private static final double FIRST_REST = .5;

    private static final double REST = .68;
    private static final double LATE_REST = .9;

    /** Part of a die's way when it touches the ground. */
    static final double BOUNCE = .5;

    static DiceThrow of(DiceRoll.Pair pair, int round) {
        return new DiceThrow(pair, round >= FIRST_TENSE && (pair.left() == 6 || pair.right() == 6));
    }

    int face(int die) {
        return die == 0 ? pair.left() : pair.right();
    }

    /** The die that stops last: never the only six. */
    private int last() {
        return tense && pair.left() != 6 ? 0 : 1;
    }

    /** The part of the throw, from 0 to 1, when this die stops. */
    double rest(int die) {
        return die == last() ? tense ? LATE_REST : REST : FIRST_REST;
    }

    /** How far this die got on its way: 0 in the hand, 1 when it lies beside the animal. */
    double way(int die, double phase) {
        return Math.clamp(phase / rest(die), 0, 1);
    }

    /** Turns this die still has to make; the late one slows down like a real die. */
    double turnsLeft(int die, double phase) {
        double left = 1 - way(die, phase);
        return tense && die == last() ? 2.4 * left * left : 2.2 * left;
    }

    /** From 0 to 1 while one six lies and the other die still rolls, 0 otherwise. */
    double tension(double phase) {
        if (!tense || phase <= FIRST_REST || phase >= LATE_REST) {
            return 0;
        }
        return RevealMotion.ease((phase - FIRST_REST) / (LATE_REST - FIRST_REST) * 1.6);
    }

    /** Where a die is on its way from the hand over the bounce to its place beside the animal. */
    static Point path(Point hand, Point ground, Point place, double way) {
        if (way < BOUNCE) {
            double t = way / BOUNCE;
            return between(hand, ground, t, .9 * Math.sin(t * Math.PI));
        }
        double t = (way - BOUNCE) / (1 - BOUNCE);
        return between(ground, place, RevealMotion.ease(t), .8 * Math.sin(t * Math.PI));
    }

    private static Point between(Point from, Point to, double t, double lift) {
        return new Point(
                from.x() + (to.x() - from.x()) * t,
                from.y() + (to.y() - from.y()) * t + lift,
                from.z() + (to.z() - from.z()) * t);
    }
}
