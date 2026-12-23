package pl.mchosting.server.legendy;

import org.joml.Vector3f;

/**
 * The opening of the rainbow egg as numbers, in ticks. Ten shells fly from the player and circle round the egg while it
 * comes down to its altar; they fall into it one after another; it shakes harder and harder; then its halves fly up and
 * leave a light on the altar, whose colour climbs the prizes one by one up to the one that was in the egg, and there it
 * stands. Pure, no Bukkit; {@link RainbowStand} draws it. Places are in blocks from the middle of the altar's top.
 */
final class RainbowTimeline {
    /** The shells gather, fall into the egg, it shakes. */
    static final int GATHER = 36, FEED = 38, TENSION = 28;
    /** The light on the altar: its first colour, every further one, and the way back of the egg at the end. */
    static final int LIGHT = 14, CLIMB = 7, FADE = 16;
    /** How high the egg hangs: at rest, over every sight line to the other eggs, and while a prize stands under it. */
    static final float FLOAT = 2.3f, HIGH = 4.1f;
    /** The middle of the egg over its foot. */
    static final float MIDDLE = 1.45f;
    /** The light column between the altar and the egg: how wide it is at rest and round the light in it. */
    static final float BEAM = .8f, THIN = .45f;
    /** How far from the egg the shells circle. */
    static final float ORBIT = 1.9f;

    /** Ticks between two shells that leave the player, and that fall into the egg; how long either way takes. */
    private static final int LEAVE = 2, FALL = 3, FLIGHT = 14, DROP = 7;

    /** Number of colours the light climbs before that of the prize. */
    final int climb;
    /** Ticks the prize stands there. */
    final int stay;

    RainbowTimeline(UltimateEgg.Prize prize) {
        climb = prize.ordinal();
        stay = prize == UltimateEgg.Prize.GEMS ? 50 : prize == UltimateEgg.Prize.ULTIMATE ? 110 : 80;
    }

    /** The egg flies apart. */
    static int burst() {
        return GATHER + FEED + TENSION;
    }

    /** The prize stands on the altar. */
    int reveal() {
        return burst() + LIGHT + CLIMB * climb;
    }

    /** The prize goes and the egg returns to its place. */
    int leave() {
        return reveal() + stay;
    }

    int end() {
        return leave() + FADE;
    }

    /** Where a player who skips lands: right before the egg flies apart; never backwards. */
    static int skip(int t) {
        return Math.max(t, burst() - 4);
    }

    /** The egg: its foot over the altar, how far its top is off, how it leans (radians), its size, how fast it lives. */
    record Egg(float lift, float open, float lean, float size, float pace) {}

    Egg egg(int t) {
        if (t < burst()) {
            float lift = FLOAT * (1 - smooth((t - 4f) / (GATHER - 4))), size = 1, lean = 0, open = 0;
            // It swells a little with every shell.
            int fed = t - GATHER - DROP;
            if (fed >= 0 && fed / FALL < UltimateEgg.SHELLS) size += .06f * (1 - fed % FALL / (float) FALL);
            float p = Math.clamp((t - GATHER - FEED) / (float) TENSION, 0, 1);
            if (p > 0) {
                int since = t - GATHER - FEED;
                lean = (float) (Math.toRadians(1.5 + 8 * p) * Math.sin(since * 2 * Math.PI / 5));
                open = (float) (.14 * p * Math.abs(Math.sin(since * 2 * Math.PI / 7)));
                size += .06f * p;
            }
            return new Egg(lift, open, lean, size, 1 + 5f * Math.clamp(t / (float) burst(), 0, 1));
        }
        int since = t - burst();
        float lift = HIGH * over(since / 14f), open = 1.25f * Math.clamp(since / 5f, 0, 1);
        open *= 1 - smooth((since - 20) / 14f);
        lift += (FLOAT - HIGH) * smooth((t - leave()) / (float) FADE);
        return new Egg(lift, open, 0, 1, 1 + 5 * (1 - Math.clamp(since / 40f, 0, 1)));
    }

    /** A shell on its way: its place, its size (0 before it leaves and after it is gone) and its turn (radians). */
    record Shell(float x, float y, float z, float size, float turn) {}

    /** Shell {@code k} at tick {@code t}; {@code hand} is where the player holds them. */
    Shell shell(int k, int t, Vector3f hand) {
        int leaves = LEAVE * k, falls = GATHER + FALL * k;
        if (t < leaves || t >= falls + DROP) return new Shell(hand.x, hand.y, hand.z, 0, 0);
        double angle = 2 * Math.PI * k / UltimateEgg.SHELLS + .05 * t + .0011 * t * t;
        float in = Math.clamp((t - falls) / (float) DROP, 0, 1), radius = ORBIT * (1 - in * in);
        float x = (float) (Math.cos(angle) * radius), z = (float) (Math.sin(angle) * radius);
        float y = egg(t).lift + MIDDLE + (float) (.3 * Math.sin(2 * angle)) * (1 - in);
        float p = smooth((t - leaves) / (float) FLIGHT);
        return new Shell(
                hand.x + (x - hand.x) * p,
                hand.y + (y - hand.y) * p + (float) (.7 * Math.sin(Math.PI * p)),
                hand.z + (z - hand.z) * p,
                Math.min(1, .2f + (t - leaves) / 6f) * (1 - .85f * in * in),
                (float) (.16 * t + k));
    }

    /** The shell that falls into the egg at this very tick, or -1. */
    static int swallowed(int t) {
        int since = t - GATHER - DROP;
        return since >= 0 && since % FALL == 0 && since / FALL < UltimateEgg.SHELLS ? since / FALL : -1;
    }

    /** Which prize's colour the light shows (its index in {@link UltimateEgg.Prize}). */
    int colour(int t) {
        return Math.clamp((t - burst() - LIGHT / 2) / CLIMB, 0, climb);
    }

    /**
     * Size of the light on the altar, from 0; it beats with every new colour. The prize steps out of it at its
     * brightest, and then it glows behind the prize until that leaves.
     */
    float light(int t) {
        int since = t - burst();
        if (since < 0) return 0;
        if (t >= reveal()) return (1.5f - .4f * smooth((t - reveal()) / 12f)) * (1 - smooth((t - leave()) / 10f));
        float beat = 1 - Math.floorMod(since - LIGHT / 2, CLIMB) / (float) CLIMB;
        return (.35f + .65f * smooth(since / 12f)) * (1 + (colour(t) > 0 ? .25f * beat : 0));
    }

    /** Size of the ring that turns behind the prize. */
    float halo(int t) {
        int since = t - reveal();
        return since < 0 ? 0 : over(since / 16f) * (1 - smooth((t - leave()) / 10f));
    }

    /** Width of the light column; there is none while the prize stands in its place. */
    float beam(int t) {
        if (t < burst()) return BEAM;
        if (t < reveal()) return THIN;
        return BEAM * smooth((t - leave()) / (float) FADE);
    }

    /** Size of the prize: it springs up, stands, and goes at the end. */
    float grow(int t) {
        int since = t - reveal();
        if (since < 0) return 0;
        return Math.max(0, over(since / 9f)) * (1 - smooth((t - leave()) / 10f));
    }

    /** 0 to 1 with a soft start and end. */
    static float smooth(float p) {
        p = Math.clamp(p, 0, 1);
        return p * p * (3 - 2 * p);
    }

    /** 0 to 1, a little beyond it on the way. */
    static float over(float p) {
        p = Math.clamp(p, 0, 1) - 1;
        return 1 + 2.7f * p * p * p + 1.7f * p * p;
    }
}
