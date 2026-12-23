package pl.mchosting.server.legendy;

/**
 * How the armourer of the square moves ({@link Armourer}), pure numbers: the blows of his hammer and where he looks. Time
 * is counted in frames of the lobby, a quarter of a second each.
 */
final class ArmourerMotion {
    /** Frames from one pair of blows to the next. */
    static final int ROUND = 14;
    /** The arm with the hammer flat on the work, in degrees (STRIKE in legendy_armorer.py). */
    static final float DOWN = 30;
    /** He looks at a player this close, otherwise at his work. */
    static final double NOTICES = 12;
    /** As far as his head turns to the sides and down; further, and the beard would sink into the breastplate. */
    static final float ASIDE = 62, BELOW = 14;

    /** A blow: the frame of a round in which the hammer arrives, and how hard, for the sparks. */
    static final int BLOW = 5, TAP = 7;

    /**
     * The arm sets off.
     *
     * @param lift where to, in degrees from hanging down
     * @param ticks how long it takes
     */
    record Swing(float lift, int ticks) {}

    /**
     * Where the head is turned, in degrees.
     *
     * @param aside to his right, seen from above clockwise
     * @param down positive when he looks down
     */
    record Look(float aside, float down) {}

    /** At the breastplate on the stump. */
    static final Look WORK = new Look(12, BELOW);

    /** What the arm begins in this frame, or null when it only goes on: up, a moment of aim, a blow and a tap. */
    static Swing swing(int frame) {
        return switch (Math.floorMod(frame, ROUND)) {
            case 0 -> new Swing(96, 15);
            case 3 -> new Swing(104, 5);
            case BLOW - 1, TAP - 1 -> new Swing(DOWN, 5);
            case BLOW -> new Swing(DOWN + 10, 5);
            default -> null;
        };
    }

    /**
     * The look at a player, or at {@code work} when the player is too far away or behind the back.
     *
     * @param yaw where he faces, as the game counts it
     * @param dx from him to the player, to the east
     * @param dy from his eyes to the eyes of the player, upwards
     * @param dz from him to the player, to the south
     */
    static Look at(Look work, float yaw, double dx, double dy, double dz) {
        double far = Math.hypot(dx, dz);
        if (far > NOTICES || far < .3) return work;
        float aside = (float) Math.IEEEremainder(Math.toDegrees(Math.atan2(-dx, dz)) - yaw, 360);
        // Whoever walks behind his back does not make him twist his neck from one side to the other.
        if (Math.abs(aside) > 125) return work;
        float down = (float) -Math.toDegrees(Math.atan2(dy, far));
        return new Look(Math.clamp(aside, -ASIDE, ASIDE), Math.clamp(down, -8, BELOW));
    }

    private ArmourerMotion() {}
}
