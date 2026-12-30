package pl.mchosting.server.lowisko;

/**
 * When a boat has foam around its bow. One that lies still has none, and then nothing about it is sent to the players any more:
 * fifty boats lie in a harbour.
 */
final class Foam {

    /** What to do with it in a beat. */
    enum Step {
        /** It is there: draw it as big as the boat is fast. */
        DRAWN,
        /** It has just ended: draw it once more, too small to see. */
        LAST,
        /** Nobody has to look for it any more. */
        HIDDEN,
        NOTHING
    }

    /** Blocks a tick from which on there is some, and with which it is over: a little less, so that it never flickers. */
    private static final double BEGINS = 0.05;

    private static final double ENDS = 0.035;

    /** A new boat has it for a moment, so that its first pose is the tiny one. */
    private boolean there = true;

    private boolean hidden;

    /**
     * One beat later.
     *
     * @param floats whether the boat lies in the water as boats do
     * @param ahead its way, in blocks a tick; less than nothing is backwards
     */
    Step beat(boolean floats, double ahead) {
        if (floats && ahead > (there ? ENDS : BEGINS)) {
            there = true;
            hidden = false;
            return Step.DRAWN;
        }
        if (there) {
            there = false;
            return Step.LAST;
        }
        if (!hidden) {
            hidden = true;
            return Step.HIDDEN;
        }
        return Step.NOTHING;
    }
}
