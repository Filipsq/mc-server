package pl.mchosting.server.legendy.rig;

/** How a creature carries itself when it stands and moves; one for each region's creature. */
public enum Gait {
    //      leg   arm   bob   sway  lean  stride hover flap
    SCURRY(.70f, .60f, .035f, .05f, .12f, .80f, 0, false),
    SHUFFLE(.35f, .08f, .010f, .09f, .05f, .70f, 0, false),
    STOMP(.55f, .50f, .050f, .08f, .10f, 1.10f, 0, false),
    WALK(.60f, .50f, .030f, .06f, .10f, .90f, 0, false),
    WADDLE(.50f, .30f, .020f, .16f, .04f, .60f, 0, false),
    HOP(.60f, .35f, .220f, .03f, .15f, 1.40f, 0, false),
    FLAP(.30f, .70f, .030f, .05f, .25f, 1.20f, .25f, true),
    FLOAT(0, .25f, .020f, .05f, .12f, 1.00f, .12f, false);

    /** Largest swing of the legs and of the arms, in radians. */
    final float leg, arm;
    /** How high each step lifts the body, and how far it rolls from side to side. */
    final float bob, sway;
    /** Forward lean at full speed. */
    final float lean;
    /** Blocks covered by one full step cycle of a creature one block tall. */
    final float stride;
    /** Height the creature floats above the floor. */
    final float hover;
    /** Whether the arms are wings that beat. */
    final boolean flap;

    Gait(float leg, float arm, float bob, float sway, float lean, float stride, float hover, boolean flap) {
        this.leg = leg;
        this.arm = arm;
        this.bob = bob;
        this.sway = sway;
        this.lean = lean;
        this.stride = stride;
        this.hover = hover;
        this.flap = flap;
    }

    private static final Gait[] REGIONS = {SCURRY, SHUFFLE, STOMP, WALK, WADDLE, SCURRY, HOP, STOMP, FLAP, FLOAT};

    public static Gait ofRegion(int region) {
        return REGIONS[Math.floorMod(region, REGIONS.length)];
    }
}
