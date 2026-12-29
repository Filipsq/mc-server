package pl.mchosting.server.kosmetyki;

/**
 * How a pair of 3D wings is held at one moment, in radians: {@code fold} swings the tips back towards
 * each other behind the player (0 = spread wide to the sides), {@code lift} raises the tips. The wings
 * get from one pose to the next by {@link WingFlow}.
 */
record WingPose(float fold, float lift) {

    /** Sprinting: the wings lie along the back. */
    static final float FOLDED = 1.15f;

    /** Walking: behind the hands, which swing back with every step. */
    static final float WALKS = 0.9f;

    /** Standing: a little behind the shoulders. */
    static final WingPose RESTING = new WingPose(0.38f, 0.04f);

    /** One slow beat of the wings and the rest after it take this many ticks while standing. */
    static final int IDLE_BEAT = 80;

    /** Going up or down faster than this, in blocks a tick, is a jump or a fall; faster over the ground is walking. */
    private static final double JUMPING = 0.1;

    private static final double FALLING = -0.15;
    private static final double WALKING = 0.05;

    /** Whether a player is in the air: the wings open at once then. */
    static boolean flies(double rising) {
        return rising > JUMPING || rising < FALLING;
    }

    /** Whether a player stands: their wings rest. */
    static boolean rests(double speed, double rising, boolean sneaking, boolean sprinting) {
        return speed <= WALKING && !flies(rising) && !sneaking && !sprinting;
    }

    /**
     * The pose for a player moving at {@code speed} blocks a tick over the ground and {@code rising}
     * blocks a tick upwards (negative while falling).
     */
    static WingPose of(double speed, double rising, boolean sneaking, boolean sprinting, long tick) {
        if (rising < FALLING) { // spread wide, trembling in the wind
            return new WingPose(0.05f, 0.3f + 0.08f * (float) Math.sin(tick * 0.5));
        }
        if (rising > JUMPING) { // a quick stroke open
            return new WingPose(0.1f, 0.38f);
        }
        if (sneaking) {
            return new WingPose(1.0f, -0.08f);
        }
        if (sprinting) {
            return new WingPose(FOLDED, -0.04f + 0.03f * (float) Math.sin(tick * 0.4));
        }
        if (speed > WALKING) { // they rise and sink gently with the steps
            return new WingPose(WALKS, 0.08f + 0.06f * (float) Math.sin(tick * 0.3));
        }
        return RESTING;
    }

    /**
     * The pose for a player who has been standing for {@code still} ticks: the wings lie still at first, then there is one
     * slow beat every few seconds.
     */
    static WingPose resting(int still) {
        int into = still % IDLE_BEAT - IDLE_BEAT / 2;
        if (into <= 0) {
            return RESTING;
        }
        float stroke = (float) Math.pow(Math.sin(2 * Math.PI * into / IDLE_BEAT), 3);
        return new WingPose(RESTING.fold - 0.2f * stroke, RESTING.lift + 0.16f * stroke);
    }
}
