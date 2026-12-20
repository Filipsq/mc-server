package pl.mchosting.server.kosmetyki;

/**
 * How a pair of 3D wings is held at one moment, in radians: {@code fold} swings the tips back towards
 * each other behind the player (0 = spread wide to the sides), {@code lift} raises the tips.
 */
record WingPose(float fold, float lift) {

    /** Sprinting: the wings lie along the back. */
    static final float FOLDED = 1.15f;

    /** Standing: a little behind the shoulders. */
    static final float RESTING = 0.38f;

    /** One slow beat of the wings takes this many ticks while standing. */
    static final int IDLE_BEAT = 80;

    /**
     * The pose for a player moving at {@code speed} blocks a tick over the ground and {@code rising}
     * blocks a tick upwards (negative while falling).
     */
    static WingPose of(double speed, double rising, boolean sneaking, boolean sprinting, long tick) {
        if (rising < -0.15) { // falling: spread wide, trembling in the wind
            return new WingPose(0.05f, 0.3f + 0.08f * (float) Math.sin(tick * 0.5));
        }
        if (rising > 0.1) { // jumping: a quick stroke open
            return new WingPose(0.1f, 0.38f);
        }
        if (sneaking) {
            return new WingPose(1.0f, -0.08f);
        }
        if (sprinting) {
            return new WingPose(FOLDED, -0.04f + 0.03f * (float) Math.sin(tick * 0.4));
        }
        if (speed > 0.05) { // walking: they rise and sink gently with the steps
            return new WingPose(0.5f, 0.08f + 0.06f * (float) Math.sin(tick * 0.3));
        }
        // Standing: still most of the time, one slow beat every few seconds.
        double beat = Math.sin(2 * Math.PI * (tick % IDLE_BEAT) / IDLE_BEAT);
        float stroke = (float) Math.pow(Math.max(0, beat), 3);
        return new WingPose(RESTING - 0.2f * stroke, 0.04f + 0.16f * stroke);
    }
}
