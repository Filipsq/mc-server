package pl.mchosting.server.kosmetyki;

/**
 * Whether a player's arms and legs hang still, so that 3D gloves and boots can be held at them. The game swings the limbs
 * of everybody who walks, but never tells the server how: a model could not follow. On a moving limb there is only the
 * painted layer, and once it is still the model grows out of it again. A swing of an arm is different: the server knows
 * when it starts and how it goes ({@link Swing}). Plain logic.
 */
final class Stance {

    /** The game's step fades out over this many ticks after the last movement, and after a blow that shakes the limbs. */
    static final int STEP = 10;

    /**
     * The players see their own arm swing before the server hears of it: their gloves could only come late. So they see the
     * painted ones until they have not swung an arm for this long, in ticks.
     */
    static final int CALM = 30;

    /** Moving less than this in a tick, in blocks, is standing. */
    private static final double MOVING = 0.002;

    private int still;
    private int calm = CALM;
    private boolean busy;

    /**
     * One tick later.
     *
     * @param moved how far the player walked in this tick, in blocks; the game does not step for a jump on the spot
     * @param shaken whether something shook their limbs, like a blow
     * @param swinging whether an arm swings
     * @param busy whether the arms are held up for something: a drawn bow, a raised shield
     */
    void tick(double moved, boolean shaken, boolean swinging, boolean busy) {
        still = moved > MOVING || shaken ? 0 : Math.min(STEP, still + 1);
        calm = swinging || busy ? 0 : Math.min(CALM, calm + 1);
        this.busy = busy;
    }

    boolean legs() {
        return still >= STEP;
    }

    /** Whether everybody else knows where the arms are: they hang, or one of them swings. */
    boolean arms() {
        return legs() && !busy;
    }

    /** Whether the player's own game and the server agree about the arms. */
    boolean ownArms() {
        return arms() && calm >= CALM;
    }
}
