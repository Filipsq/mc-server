package pl.mchosting.server.kosmetyki;

/**
 * Whether a player's arms and legs hang still, so that 3D gloves and boots can be held at them. The game swings the limbs
 * of everybody who walks, but never tells the server how: a model could not follow. On a moving limb there is only the
 * painted layer, and once it is still the model grows out of it again. Plain logic.
 */
final class Stance {

    /** The game's step fades out over this many ticks after the last movement, and after a blow that shakes the limbs. */
    static final int STEP = 10;

    /** An arm is back at the side this many ticks after a swing. */
    static final int SWING = 8;

    /** Moving less than this in a tick, in blocks, is standing. */
    private static final double MOVING = 0.002;

    private int still;
    private int calm = SWING;

    /**
     * One tick later.
     *
     * @param moved how far the player went sideways in this tick, in blocks; the game does not step for a jump on the spot
     * @param shaken whether something shook their limbs: a blow, or a seat they sat on until now
     * @param busy whether their arms do something: a swing, a drawn bow, a raised shield
     */
    void tick(double moved, boolean shaken, boolean busy) {
        still = moved > MOVING || shaken ? 0 : Math.min(STEP, still + 1);
        calm = busy ? 0 : Math.min(SWING, calm + 1);
    }

    boolean legs() {
        return still >= STEP;
    }

    boolean arms() {
        return legs() && calm >= SWING;
    }
}
