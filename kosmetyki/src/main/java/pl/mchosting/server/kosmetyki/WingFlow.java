package pl.mchosting.server.kosmetyki;

/**
 * How a pair of 3D wings moves. {@link WingPose} says where they belong at a moment; they go there quickly at first and
 * softly at the end, so they settle when the player stops, and they do not stir before the next slow beat. Plain logic.
 */
final class WingFlow {

    /** The wings are sent on once in this many ticks. */
    static final int STEP = 2;

    /** How long they are on their way then: longer than a step, or they would halt whenever the next one comes late. */
    static final int GLIDE = 3;

    /** How much of the way to where they belong they go in a tick, and how much in a jump or a fall. */
    private static final float SOFT = 0.3f;

    private static final float QUICK = 0.5f;

    /** So close to where they belong, in radians, they are there. */
    private static final float THERE = 0.002f;

    private WingPose now = WingPose.RESTING;
    private long age;
    private int still;

    /**
     * One tick later.
     *
     * @param speed of the player over the ground, and {@code rising} upwards, blocks a tick
     * @return where the wings are now
     */
    WingPose tick(double speed, double rising, boolean sneaking, boolean sprinting) {
        age++;
        still = WingPose.rests(speed, rising, sneaking, sprinting) ? still + 1 : 0;
        WingPose goal = still > 0 ? WingPose.resting(still) : WingPose.of(speed, rising, sneaking, sprinting, age);
        float way = WingPose.flies(rising) ? QUICK : SOFT;
        now = new WingPose(towards(now.fold(), goal.fold(), way), towards(now.lift(), goal.lift(), way));
        return now;
    }

    private static float towards(float from, float to, float way) {
        return Math.abs(to - from) < THERE ? to : from + (to - from) * way;
    }
}
