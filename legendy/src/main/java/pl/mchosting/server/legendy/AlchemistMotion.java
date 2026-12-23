package pl.mchosting.server.legendy;

import pl.mchosting.server.legendy.ArmourerMotion.Look;

/**
 * How the alchemist of the square works ({@link Alchemist}), pure numbers: he stirs all the time, and once in a round he
 * pours the flask in his left hand into the kettle, whose brew takes its colour. Then he has a flask of the next potion.
 * Time is counted in frames of the lobby, a quarter of a second each.
 */
final class AlchemistMotion {
    /** Frames from one pouring to the next, and of one turn of the spoon. */
    static final int ROUND = 48, CIRCLE = 8;
    /** Of a round: his arm sets off, the flask runs out from here to there, the arm goes back, there is a new flask. */
    static final int POUR = 30, FLOWS = 33, EMPTY = 37, NEXT = 42;
    /** The frame of a round in which the brew changes its colour. */
    static final int TURNS = 35;
    /** The potions, in the order of the shop. */
    static final int BREWS = 4;

    /** How far the spoon goes to the sides and back and forth, as degrees of the arm. */
    private static final float WIDE = 8, DEEP = 4.5f;

    /**
     * How an arm is turned from the pose it is drawn in (legendy_alchemist.py), in degrees.
     *
     * @param aside to his left, seen from above counter-clockwise
     * @param up away from the ground
     * @param over around the way he looks, his right side down
     * @param reach how far the shoulder goes forward, in pixels of his model
     * @param ticks how long it takes to get there
     */
    record Arm(float aside, float up, float over, float reach, int ticks) {}

    /** The arm with the flask at rest and over the kettle. */
    static final Arm HOLDS = new Arm(0, 0, 0, 0, 12), POURS = new Arm(31, -24, 133, 2, 14);

    /** At the brew. */
    static final Look WORK = new Look(0, 16);

    /** Where the arm with the spoon is one frame from now: on its way round the kettle. */
    static Arm stir(int frame) {
        double turn = 2 * Math.PI * (frame + 1) / CIRCLE;
        return new Arm((float) (WIDE * Math.sin(turn)), (float) (DEEP * Math.cos(turn)), 0, 0, 5);
    }

    /** What the arm with the flask begins in this frame, or null when it goes on with what it does. */
    static Arm flask(int frame) {
        return switch (Math.floorMod(frame, ROUND)) {
            case POUR -> POURS;
            case EMPTY -> HOLDS;
            default -> null;
        };
    }

    /** Whether the arm is out over the kettle or on its way there. */
    static boolean pouring(int frame) {
        int now = Math.floorMod(frame, ROUND);
        return now >= POUR && now < EMPTY;
    }

    /** Whether something runs out of the flask. */
    static boolean flows(int frame) {
        int now = Math.floorMod(frame, ROUND);
        return now >= FLOWS && now < EMPTY;
    }

    /** Which potion the kettle has the colour of. */
    static int brew(int frame) {
        return Math.floorMod(Math.floorDiv(frame - TURNS, ROUND), BREWS);
    }

    /** Which potion is in the flask: the one that goes into the kettle next. */
    static int held(int frame) {
        return Math.floorMod(Math.floorDiv(frame - NEXT, ROUND) + 1, BREWS);
    }

    private AlchemistMotion() {}
}
