package pl.mchosting.server.legendy;

import java.util.List;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;
import pl.mchosting.server.legendy.rig.Stance.Foot;

/**
 * A dragon on four legs. It walks one leg after the other, carries its head level on a neck that sways against the
 * tail, folds its wings when it does not need them, breathes, rears up and stamps, sends a gale with its wings and
 * takes off to come down on the arena.
 *
 * <p>The head keeps its aim however the neck bends ({@link Stance#free}): 0 looks straight ahead, positive down.
 */
final class DragonMotion extends BossMotion {
    private static final int BREATH = 0, STAMP = 1, GALE = 2;

    private static final float ANKLE = 2.8f;
    private static final Foot HIND_R = new Foot(6.4f, ANKLE, -9.4f, 0, .2f),
            HIND_L = new Foot(-6.4f, ANKLE, -9.4f, 0, -.2f);
    private static final Foot FORE_R = new Foot(6.4f, ANKLE, 5.4f, 0, .12f),
            FORE_L = new Foot(-6.4f, ANKLE, 5.4f, 0, -.12f);
    private static final String[] TAIL = {"tail1", "tail2", "tail3", "tail4"};
    private static final String[] NECK = {"neck1", "neck2", "neck3"};
    private static final List<String> LATE = List.of("head", "jaw", "wing3_r", "wing3_l");

    /** How far the tail lags behind a turn, link by link. */
    private final float[] lag = new float[TAIL.length];

    DragonMotion(Rig rig, int now, boolean entrance) {
        super(rig, now, entrance);
    }

    @Override
    int swing(int move) {
        return move == GALE ? 6 : move == STAMP ? 5 : 4;
    }

    @Override
    float stride() {
        return 12;
    }

    @Override
    float stands() {
        return .7f;
    }

    @Override
    int steps() {
        return 4;
    }

    @Override
    int drop() {
        return 16;
    }

    @Override
    List<String> late() {
        return LATE;
    }

    @Override
    Breath breath() {
        boolean blows = move == BREATH && now >= impact - 3 && now <= impact + 9;
        return blows ? new Breath("head", new Vector3f(0, -1, 10), new Vector3f(0, -.12f, 1), .22f) : null;
    }

    @Override
    List<Cue> cues() {
        List<Cue> out = super.cues();
        int k = now - born;
        boolean lifts = move == Hazard.SIGNATURE && now >= impact - 26 && now < impact - 3 && (impact - now) % 8 == 0;
        if (lifts || move == GALE && now == impact - 4 || k == 1 || k == 9 || raged >= 0 && now - raged == BURST)
            out.add(Cue.WINGS);
        return out;
    }

    private static Stance ready() {
        return folded(new Stance(HIND_R, HIND_L)
                .foreFeet(FORE_R, FORE_L)
                .free("head")
                .hips(0, -1.4, 0)
                .set("chest", .02, 0, 0)
                .set("neck1", -.85, 0, 0)
                .set("neck2", -.3, 0, 0)
                .set("neck3", .45, 0, 0)
                .set("head", .22, 0, 0)
                .set("jaw", .06, 0, 0)
                .set("tail1", -.28, 0, 0)
                .set("tail2", .06, 0, 0)
                .set("tail3", .14, 0, 0)
                .set("tail4", .16, 0, 0));
    }

    /** Wings laid against the flanks: the arm goes up and back, the rest comes down along the body. */
    private static Stance folded(Stance s) {
        return s.both("wing", .1, .75, 1.0).both("wing2", 0, 1.15, -.95).both("wing3", 0, .55, -.3);
    }

    /**
     * Wings opened.
     *
     * @param lift how high the arms are, in radians over the horizon
     * @param curl how far the outer half bends down (up when negative)
     */
    private static Stance spread(Stance s, double lift, double curl, double back) {
        return s.both("wing", 0, back, lift).both("wing2", 0, back * .4, -curl).both("wing3", 0, back * .5 + .1, -curl);
    }

    /** One moment of beating wings; {@code beat} runs through a full circle for every beat. */
    private static Stance flap(Stance s, double beat) {
        return spread(s, .35 + .75 * Math.sin(beat), .25 + .4 * Math.sin(beat + 1.1), .12);
    }

    @Override
    Stance standing(int t) {
        Stance s = ready();
        float breath = (float) Math.sin(t * .085), slow = (float) Math.sin(t * .037);
        s.y += .3f * breath;
        s.add("chest", .015 * breath, 0, 0)
                .add("neck1", .03 * breath, .10 * slow, 0)
                .add("neck2", 0, .08 * slow, 0)
                .add("neck3", -.03 * breath, .06 * slow, 0)
                .add("head", 0, .3 * slow, .04 * slow)
                .add("jaw", .04 + .04 * breath, 0, 0);
        s.both("wing", .1, .75, 1.0 + .03 * breath);
        for (int i = 0; i < NECK.length; i++) s.add(NECK[i], 0, look * .28, 0);
        s.add("head", 0, look, 0);
        if (stepping < .02) return s;

        float a = (float) stepping;
        double p = phase(t), w = p * 2 * Math.PI;
        // A hind leg, the front leg of the same side, then the other side: there are always three feet down.
        s.feet(step(HIND_R, p, a, 3.4), step(HIND_L, p + .5, a, 3.4));
        s.foreFeet(step(FORE_R, p + .75, a, 3.6), step(FORE_L, p + .25, a, 3.6));
        float side = (float) Math.sin(w), dip = (float) Math.cos(2 * w);
        s.x += .9f * a * side;
        s.y += a * (-.5f - .35f * dip);
        s.add("hips", .015 * a * dip, .07 * a * Math.cos(w), -.045 * a * side)
                .add("chest", -.03 * a * dip, -.11 * a * Math.cos(w), .07 * a * side)
                .add("neck1", .12 * a + .04 * a * dip, .07 * a * Math.cos(w), 0)
                .add("neck2", .05 * a, .05 * a * Math.cos(w), 0)
                .add("neck3", -.05 * a, 0, 0)
                .add("wing_r", .03 * a * dip, 0, 0)
                .add("wing_l", .03 * a * dip, 0, 0);
        return s;
    }

    // ---------------------------------------------------------------- attacks

    @Override
    Stance gather() {
        Stance s = ready();
        return switch (move) {
            // The neck draws back like a bow while the chest fills.
            case BREATH ->
                spread(s, .5, .5, .5)
                        .hips(0, -.6, -2)
                        .set("chest", -.12, 0, 0)
                        .set("neck1", -1.25, 0, 0)
                        .set("neck2", -.45, 0, 0)
                        .set("neck3", .9, 0, 0)
                        .set("head", .35, 0, 0);
            case STAMP ->
                spread(s, .3, .6, .6)
                        .hips(0, -4, -2)
                        .set("chest", .08, 0, 0)
                        .set("neck1", -.5, 0, 0)
                        .set("neck2", -.3, 0, 0)
                        .set("neck3", .4, 0, 0)
                        .set("head", .1, 0, 0);
            case GALE ->
                spread(s, .9, .3, .5).hips(0, -3, -1).set("chest", .05, 0, 0).set("neck1", -.6, 0, 0);
            default ->
                spread(s, .7, -.1, .2)
                        .hips(0, -5, 0)
                        .set("chest", .1, 0, 0)
                        .set("neck1", -.4, 0, 0)
                        .set("neck3", .3, 0, 0)
                        .set("head", -.1, 0, 0);
        };
    }

    @Override
    Stance high(int t) {
        Stance s = ready();
        double shake = .015 * Math.sin(t * 2.1);
        switch (move) {
            case BREATH ->
                spread(s, .85, .2, .45)
                        .hips(0, .2, -3.4)
                        .set("hips", -.08, 0, 0)
                        .set("chest", -.24 + shake, 0, 0)
                        .set("neck1", -1.35, 0, 0)
                        .set("neck2", -.75, 0, 0)
                        .set("neck3", .9, 0, 0)
                        .set("head", .25 + shake, 0, 0)
                        .set("jaw", .22, 0, 0)
                        .set("tail1", -.45, 0, 0);
            case STAMP ->
                // Up on the hind legs, front claws folded under the chest, wings against the sky.
                spread(s, 1.0, -.1, .1)
                        .hips(0, 1.5, 2.5)
                        .set("hips", -.72, 0, 0)
                        .set("chest", -.16 + shake, 0, 0)
                        .set("neck1", -.35, 0, 0)
                        .set("neck2", .2, 0, 0)
                        .set("neck3", .7, 0, 0)
                        .set("head", .3, 0, 0)
                        .set("jaw", .55, 0, 0)
                        .set("tail1", .3, 0, 0)
                        .set("tail2", .22, 0, 0)
                        .set("tail3", .2, 0, 0)
                        .feet(HIND_R.move(1, 0, 1), HIND_L.move(-1, 0, 1))
                        .foreFeet(
                                FORE_R.move(-1, 17, 1).pitched(.9f),
                                FORE_L.move(1, 15.5f, 2).pitched(.9f));
            case GALE ->
                spread(s, 1.25 + shake, -.25, .1)
                        .hips(0, .6, -1)
                        .set("hips", -.3, 0, 0)
                        .set("chest", -.14, 0, 0)
                        .set("neck1", -.65, 0, 0)
                        .set("neck2", -.2, 0, 0)
                        .set("neck3", .7, 0, 0)
                        .set("head", .1, 0, 0)
                        .set("jaw", .3, 0, 0)
                        .foreFeet(
                                FORE_R.move(0, 5, 1).pitched(.5f),
                                FORE_L.move(0, 5, 1).pitched(.5f));
            default -> {
                // Eight ticks a beat: it climbs with every one of them and hangs there until it folds and drops.
                float up = soft((t - (impact - 28)) / 20f);
                double beat = (t - impact) * Math.PI / 4;
                flap(s, beat);
                float y = 24 * up + 1.6f * (float) Math.cos(beat) * up;
                s.hips(0, y, 0)
                        .set("hips", -.22 * up, 0, 0)
                        .set("chest", -.05, 0, 0)
                        .set("neck1", -.4, 0, 0)
                        .set("neck2", .1, 0, 0)
                        .set("neck3", .5, 0, 0)
                        .set("head", .5, 0, 0)
                        .set("jaw", .35, 0, 0)
                        .set("tail1", .1 + .12 * Math.cos(beat - 1), 0, 0)
                        .set("tail2", .16 * Math.cos(beat - 1.8), 0, 0)
                        .set("tail3", .18 * Math.cos(beat - 2.6), 0, 0)
                        .feet(dangle(HIND_R, y, up), dangle(HIND_L, y, up))
                        .foreFeet(dangle(FORE_R, y + 4 * up, up), dangle(FORE_L, y + 4 * up, up));
            }
        }
        return s;
    }

    /** A foot carried through the air {@code up} units over the floor, half pulled in, toes down. */
    private static Foot dangle(Foot foot, float up, float share) {
        return foot.move(-Math.signum(foot.x()) * share, up + 1.5f * share, -3 * share)
                .pitched(.8f * share);
    }

    @Override
    Stance hit() {
        Stance s = ready();
        return switch (move) {
            case BREATH ->
                spread(s, .45, .7, .75)
                        .hips(0, -2.6, 2.4)
                        .set("chest", .10, 0, 0)
                        .set("neck1", -.18, 0, 0)
                        .set("neck2", .04, 0, 0)
                        .set("neck3", .12, 0, 0)
                        .set("head", .38, 0, 0)
                        .set("jaw", .8, 0, 0)
                        .set("tail1", -.15, 0, 0);
            case STAMP ->
                spread(s, .15, .5, .3)
                        .hips(0, -4.4, 1.5)
                        .set("hips", .1, 0, 0)
                        .set("chest", .1, 0, 0)
                        .set("neck1", -.35, 0, 0)
                        .set("neck2", .1, 0, 0)
                        .set("neck3", .2, 0, 0)
                        .set("head", .15, 0, 0)
                        .set("jaw", .75, 0, 0)
                        .set("tail1", -.5, 0, 0)
                        .foreFeet(FORE_R.move(1.6f, 0, 1.5f), FORE_L.move(-1.6f, 0, 1.5f));
            case GALE ->
                spread(s, .02, .16, -.6)
                        .hips(0, -3, 2)
                        .set("chest", .08, 0, 0)
                        .set("neck1", -.4, 0, 0)
                        .set("neck2", 0, 0, 0)
                        .set("neck3", .2, 0, 0)
                        .set("head", .1, 0, 0)
                        .set("jaw", .8, 0, 0)
                        .set("tail1", -.4, 0, 0);
            default ->
                spread(s, .3, .35, 0)
                        .hips(0, -6, 0)
                        .set("chest", .06, 0, 0)
                        .set("neck1", -.3, 0, 0)
                        .set("neck2", .1, 0, 0)
                        .set("neck3", .1, 0, 0)
                        .set("head", .1, 0, 0)
                        .set("jaw", .85, 0, 0)
                        .set("tail1", -.35, 0, 0)
                        .feet(HIND_R.move(2, 0, 0), HIND_L.move(-2, 0, 0))
                        .foreFeet(FORE_R.move(2, 0, 1), FORE_L.move(-2, 0, 1));
        };
    }

    @Override
    Stance after() {
        Stance s = hit();
        return switch (move) {
            // It sweeps the breath to the side before it runs dry.
            case BREATH ->
                s.add("neck1", 0, .16, 0)
                        .add("neck2", 0, .16, 0)
                        .add("neck3", 0, .1, 0)
                        .add("head", 0, .42, 0);
            case GALE -> spread(s, -.04, .1, -.75);
            default -> s.hips(0, s.y - .8f, s.z + .4f).add("neck1", .12, 0, 0);
        };
    }

    /** The head hangs low and the wings trail on the floor. */
    @Override
    Stance open(int t) {
        float pant = (float) Math.sin(t * .42);
        return spread(ready(), .12 + .04 * pant, .42, .85)
                .hips(0, -3.4 + .4 * pant, 0)
                .set("chest", .06 + .02 * pant, 0, 0)
                .set("neck1", -.12 + .04 * pant, .08, 0)
                .set("neck2", .16, .08, 0)
                .set("neck3", .2, 0, 0)
                .set("head", .45 - .06 * pant, .1, .08)
                .set("jaw", .35 + .12 * pant, 0, 0);
    }

    // ---------------------------------------------------------------- entrance, rage, fall

    /** It comes down out of the snow on beating wings, lands and roars. */
    @Override
    Stance entrance(int k, int t) {
        Stance rest = standing(t);
        Stance landed = spread(ready(), .5, .3, .2)
                .hips(0, -5, 0)
                .set("neck1", -.4, 0, 0)
                .set("neck2", 0, 0, 0)
                .set("neck3", .3, 0, 0)
                .set("head", .2, 0, 0);
        if (k < drop()) {
            float left = 1 - (k + 1f) / drop(), up = 90 * left * left, air = Math.min(1, up / 12);
            Stance s = flap(ready(), k * Math.PI / 4)
                    .hips(0, up - 2, 0)
                    .set("hips", -.3 * air, 0, 0)
                    .set("neck1", -.4, 0, 0)
                    .set("neck3", .5, 0, 0)
                    .set("head", .5, 0, 0)
                    .set("jaw", .3, 0, 0);
            return s.feet(dangle(HIND_R, up, air), dangle(HIND_L, up, air))
                    .foreFeet(dangle(FORE_R, up + 3 * air, air), dangle(FORE_L, up + 3 * air, air));
        }
        if (k < drop() + 4) return landed;
        if (k < drop() + 9) return landed.towards(roar(t), soft((k - drop() - 4) / 5f));
        if (k < ENTRANCE - 7) return roar(t);
        return roar(t).towards(rest, soft((k - ENTRANCE + 7) / 7f));
    }

    /** Neck stretched up, jaw wide, wings open. */
    private static Stance roar(int t) {
        double shake = .03 * Math.sin(t * 1.9);
        return spread(ready(), .95 + shake, -.05, .1)
                .hips(0, -.4, -1)
                .set("hips", -.06, 0, 0)
                .set("chest", -.16, 0, 0)
                .set("neck1", -.95, 0, 0)
                .set("neck2", -.1 + shake, 0, 0)
                .set("neck3", .25, 0, 0)
                .set("head", -.45 + shake, shake * 2, 0)
                .set("jaw", .95 + shake, 0, 0)
                .set("tail1", -.4, 0, 0);
    }

    /** It curls up under its wings while the blizzard gathers, then throws them open. */
    @Override
    Stance rage(int k, Stance rest) {
        double shake = .04 * Math.sin(k * 2.6) * Math.min(1, k / 8.0);
        Stance curled = spread(ready(), .5 + shake, .75, -.25)
                .hips(0, -6, 0)
                .set("chest", .12, shake, 0)
                .set("neck1", -.2, .3, 0)
                .set("neck2", .35, .4, 0)
                .set("neck3", .5, .4, 0)
                .set("head", .9, .9 + shake, 0)
                .set("tail1", -.2, .25, 0)
                .set("tail2", .1, .4, 0)
                .set("tail3", .1, .4, 0);
        if (k < 7) return rest.towards(curled, soft(k / 7f));
        if (k < BURST - 2) return curled;
        if (k < BURST + 3) return curled.towards(roar(k), soft((k - BURST + 2) / 5f));
        if (k < RAGE - 8) return roar(k);
        return roar(k).towards(rest, soft((k - RAGE + 8) / 8f));
    }

    /** A last cry; the front legs give in, then the whole body drops and the neck follows. */
    @Override
    Stance fall(int k) {
        Stance cry = roar(0).set("head", -.8, .3, .2);
        Stance kneels = spread(ready(), .4, .7, .5)
                .hips(0, -3, 1)
                .set("hips", .28, 0, .05)
                .set("chest", .12, 0, 0)
                .set("neck1", -.6, .15, 0)
                .set("neck2", -.1, .15, 0)
                .set("neck3", .3, .1, 0)
                .set("head", .3, .3, .15)
                .set("jaw", .5, 0, 0)
                .foreFeet(
                        FORE_R.move(2, 2.6f, -7).pitched(.9f),
                        FORE_L.move(-2, 2.6f, -7).pitched(.9f));
        Stance flat = spread(kneels.copy(), .06, .06, .35)
                .hips(0, -9.8, 1)
                .set("hips", .03, 0, .10)
                .set("chest", 0, 0, .04)
                .set("neck1", .12, .3, 0)
                .set("neck2", .1, .3, 0)
                .set("neck3", .0, .3, 0)
                .set("head", .14, 1.1, .35)
                .set("jaw", .3, 0, 0)
                .set("tail1", .12, .15, 0)
                .set("tail2", 0, .2, 0)
                .set("tail3", 0, .2, 0)
                .set("tail4", 0, .2, 0)
                .feet(HIND_R.move(5, -.6f, 3), HIND_L.move(-4, -.6f, 3))
                .foreFeet(
                        FORE_R.move(5, -.6f, -3).pitched(.4f),
                        FORE_L.move(-5, -.6f, -2).pitched(.4f));
        if (k < 3) return ready().towards(cry, soft(k / 3f));
        if (k < 6) return cry;
        if (k < 12) return cry.towards(kneels, soft((k - 6) / 6f));
        if (k < 14) return kneels;
        float f = Math.min(1, (k - 14f) / (FALL - 14));
        return kneels.towards(flat, f * f);
    }

    // ---------------------------------------------------------------- loose parts

    @Override
    void loose(Stance s) {
        stride(.12);
        // The tail sways in a wave that runs to its tip, and every link follows a turn later than the one before.
        float wave = died >= 0 ? 0 : 1 + .8f * (float) stepping;
        for (int i = 0; i < TAIL.length; i++) {
            float want = i == 0 ? -turning * 7 : lag[i - 1];
            lag[i] += (want - lag[i]) * .18f;
            s.add(
                    TAIL[i],
                    .02 * wave * Math.sin(now * .07 - i * .8),
                    lag[i] + .10 * wave * Math.sin(now * .055 - i * .75),
                    0);
        }
        spring();
        s.add("neck1", -jolt * .6, twist * .5, 0)
                .add("neck2", -jolt * .8, twist * .6, 0)
                .add("head", -jolt * 1.4, twist, twist * .5)
                .add("jaw", jolt * 1.8, 0, 0)
                .add("chest", 0, twist * .3, 0);
        s.z -= jolt * 4;
    }
}
