package pl.mchosting.server.lowisko;

import java.util.function.DoubleUnaryOperator;

/**
 * The end of a won fight with a big fish, after its last leap: it comes to the boat, puts its head out of the water and says
 * something, the trophy flies out of its mouth, the camera clicks, and it swims away. Nobody ever takes one home, and here
 * everybody sees why.
 */
final class Finale {

    /** What happens in a tick. */
    enum Cue {
        NOTHING,
        /** Its head is out of the water, and its words are there. */
        SPEAKS,
        /** The trophy leaves its mouth. From now on the anglers may go when they like. */
        GIVES,
        /** The camera clicks: the card is there instead of the words. */
        FLASHES,
        /** The hands of the anglers are free again. */
        FREES,
        /** It swims away. */
        GOES
    }

    /** Ticks in which its head comes out of the water, and goes back into it. */
    static final int RISES = 12;

    /** Its words can be read for so long before anything else happens: for every letter, and to look up. */
    private static final double LETTER = 1.2;

    private static final int LOOKS_UP = 26;

    /** Ticks until the trophy is before the eyes, see {@link TrophyShow}. */
    private static final int FLIES = 22;

    /** Ticks to look at the card before the line comes in by itself, and before the fish goes. */
    private static final int CARD = 50;

    private static final int WAVES = 26;

    /** So long its words are there at least: nobody clicks them away with the last click of the fight. */
    private static final int HEARD = 10;

    /** So far to the left of the middle its mouth is, in radians: the board of the game covers the right side of the screen. */
    static final double LEFT = 0.07;

    /** The farthest to the left and to the right that its whole head is on the screen beside that board. */
    static final double FAR_LEFT = 0.5;

    static final double FAR_RIGHT = -0.2;

    /** So many radians aside are as bad as something that hides all of it. */
    private static final double HIDDEN = 2;

    private final int comes;
    private final int speaks;
    private final int gives;
    private final int flashes;
    private final int goes;
    private int clock;
    private boolean free;

    /**
     * @param comes ticks it needs to the boat
     * @param letters how much it says
     * @param trophy whether somebody gets one
     */
    Finale(int comes, int letters, boolean trophy) {
        this.comes = comes;
        this.speaks = comes + RISES;
        this.gives = speaks + LOOKS_UP + (int) (letters * LETTER);
        this.flashes = gives + (trophy ? FLIES : 4);
        this.goes = flashes + CARD + WAVES;
    }

    /**
     * How far to the left of where the angler looks its mouth comes out of the water, in radians: near the middle, but where no mast
     * and no lantern of their boat is before it.
     *
     * @param blocks how much the boat hides of what is so far to the left, from 0 to 1
     */
    static double aside(DoubleUnaryOperator blocks) {
        double best = LEFT;
        double least = blocks.applyAsDouble(LEFT) * HIDDEN;
        for (double left = FAR_RIGHT; left <= FAR_LEFT; left += 0.03) {
            double bad = blocks.applyAsDouble(left) * HIDDEN + Math.abs(left - LEFT);
            if (bad < least) {
                least = bad;
                best = left;
            }
        }
        return best;
    }

    /**
     * One tick later.
     *
     * @param enough everybody on the line has pressed something: first that ends its words, and then the rest
     */
    Cue tick(boolean enough) {
        clock++;
        if (enough && clock >= speaks + HEARD && clock < gives) {
            clock = gives;
        }
        if (clock == speaks) {
            return Cue.SPEAKS;
        }
        if (clock == gives) {
            return Cue.GIVES;
        }
        if (clock == flashes) {
            return Cue.FLASHES;
        }
        if (!free && (clock >= flashes + CARD || enough && clock > gives)) {
            free = true;
            return Cue.FREES;
        }
        return clock == goes ? Cue.GOES : Cue.NOTHING;
    }

    /** How much of its way to the boat it has made, from 0 to 1. */
    double way() {
        return Act.rise(clock, 0, comes);
    }

    /** Whether it is where it speaks: from then on it does not follow the boat any more. */
    boolean stays() {
        return clock >= speaks;
    }

    /** How far its head is out of the water, from 0 to 1. */
    double raised() {
        return Act.rise(clock, comes, speaks) * (1 - Act.rise(clock, goes - RISES, goes));
    }

    /** Whether it turns to go. */
    boolean leaves() {
        return clock > goes - RISES;
    }
}
