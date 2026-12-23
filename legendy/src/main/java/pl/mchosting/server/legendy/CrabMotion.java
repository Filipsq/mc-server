package pl.mchosting.server.legendy;

import java.util.List;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;
import pl.mchosting.server.legendy.rig.Stance.Foot;

/**
 * The Crowned Crab: six legs that always leave three on the floor, eyes that wander on their stalks and two claws he
 * thrusts, sweeps, drives into the sand or whirls around himself.
 *
 * <p>His arms run ahead from the shoulder: a turn outwards opens them, a negative pitch lifts them.
 */
final class CrabMotion extends BossMotion {
    private static final int PINCH = 0, SWEEP = 1, WEDGE = 2;

    private static final float ANKLE = 1.6f;
    private static final Foot HIND_R = new Foot(18.5f, ANKLE, -13, 0, 2.0f),
            HIND_L = new Foot(-18.5f, ANKLE, -13, 0, -2.0f);
    private static final Foot MID_R = new Foot(22.5f, ANKLE, -1.5f, 0, 1.57f),
            MID_L = new Foot(-22.5f, ANKLE, -1.5f, 0, -1.57f);
    private static final Foot FORE_R = new Foot(20, ANKLE, 9.5f, 0, 1.1f),
            FORE_L = new Foot(-20, ANKLE, 9.5f, 0, -1.1f);
    private static final String[] SIDES = {"_r", "_l"};
    private static final List<String> LATE = List.of("claw_r", "claw_l", "crown");
    private static final float ROUND = (float) (2 * Math.PI);

    private final Sway eyes = new Sway(), tilt = new Sway();

    CrabMotion(Rig rig, int now, boolean entrance) {
        super(rig, now, entrance);
    }

    @Override
    int swing(int move) {
        return switch (move) {
            case PINCH -> 3;
            case SWEEP -> 5;
            case WEDGE -> 4;
            default -> 12;
        };
    }

    @Override
    float stride() {
        return 9;
    }

    @Override
    float stands() {
        return .56f;
    }

    @Override
    int drop() {
        return 14;
    }

    @Override
    List<String> late() {
        return LATE;
    }

    @Override
    Point edge() {
        return new Point("claw_r", new Vector3f(0, -1, 17));
    }

    @Override
    Stance tick() {
        Stance s = super.tick();
        if (now - born < drop()) return s;
        for (String side : SIDES) lift(s, "arm" + side, new Point("claw" + side, new Vector3f(0, -4.6f, 11)));
        return s;
    }

    private static Stance ready() {
        return arms(new Stance(HIND_R, HIND_L).midFeet(MID_R, MID_L).foreFeet(FORE_R, FORE_L), .95, -.25, -1.5, .3, .35)
                .hips(0, -1, 0)
                .both("eye", 0, .1, -.1);
    }

    /**
     * Both arms as mirror images.
     *
     * @param open how far the upper arm turns outwards, and {@code lift} upwards (negative is up)
     * @param elbow the turn of the forearm, inwards when negative
     * @param claw the turn of the claw
     * @param gape how wide the pincers stand open
     */
    private static Stance arms(Stance s, double open, double lift, double elbow, double claw, double gape) {
        return s.both("arm", lift, open, 0)
                .both("fore", .1, elbow, 0)
                .both("claw", 0, claw, 0)
                .both("pincer", -gape, 0, 0);
    }

    /** All six feet moved outwards by {@code wide} and along by {@code y}. */
    private static Stance feet(Stance s, float wide, float y) {
        return s.feet(HIND_R.move(wide, y, -wide * .5f), HIND_L.move(-wide, y, -wide * .5f))
                .midFeet(MID_R.move(wide, y, 0), MID_L.move(-wide, y, 0))
                .foreFeet(FORE_R.move(wide, y, wide * .5f), FORE_L.move(-wide, y, wide * .5f));
    }

    @Override
    Stance standing(int t) {
        Stance s = ready();
        float breath = (float) Math.sin(t * .1), slow = (float) Math.sin(t * .043);
        s.y += .35f * breath;
        // He never holds the claws quite still: one snaps, then the other.
        double snapR = Math.max(0, Math.sin(t * .21)) * .25, snapL = Math.max(0, Math.sin(t * .21 + 2.4)) * .25;
        s.add("hips", .012 * breath, look * .2, .02 * slow)
                .add("arm_r", .04 * breath, .06 * slow, 0)
                .add("arm_l", -.04 * breath, .06 * slow, 0)
                .add("pincer_r", -snapR, 0, 0)
                .add("pincer_l", -snapL, 0, 0)
                .add("eye_r", .08 * Math.sin(t * .13), look + .25 * slow, 0)
                .add("eye_l", .08 * Math.sin(t * .13 + 1), look + .25 * slow, 0)
                .both("jaw", 0, .12 * Math.sin(t * .5), 0);
        if (stepping < .02) return s;

        float a = (float) stepping;
        double p = phase(t), w = p * 2 * Math.PI;
        // Two tripods take turns: the hind and front foot of one side with the middle foot of the other.
        s.feet(step(HIND_R, p, a, 4), step(HIND_L, p + .5, a, 4))
                .midFeet(step(MID_R, p + .5, a, 4), step(MID_L, p, a, 4))
                .foreFeet(step(FORE_R, p + .08, a, 4), step(FORE_L, p + .58, a, 4));
        s.y += a * (-.3f + .5f * (float) Math.cos(2 * w));
        s.x += .8f * a * (float) Math.sin(w);
        s.add("hips", .02 * a * Math.cos(2 * w), .05 * a * Math.cos(w), .05 * a * Math.sin(w))
                .add("arm_r", .08 * a * Math.sin(2 * w), 0, 0)
                .add("arm_l", -.08 * a * Math.sin(2 * w), 0, 0);
        return s;
    }

    // ---------------------------------------------------------------- attacks

    @Override
    Stance gather() {
        Stance s = ready();
        return switch (move) {
            case PINCH -> arms(s, 1.3, -.2, -2.0, .5, .5).hips(0, -2.5, -2);
            case SWEEP -> s.hips(-1, -2, 0).add("hips", 0, .25, 0).add("arm_r", -.2, .5, 0);
            case WEDGE -> arms(s, .7, -.6, -.8, .1, .5).hips(0, -3, -1);
            default -> arms(s, .8, 0, -1.6, .2, .1).hips(0, -4.5, 0);
        };
    }

    @Override
    Stance high(int t) {
        Stance s = ready();
        double shake = .02 * Math.sin(t * 2.3);
        return switch (move) {
            // Claws drawn back beside the shell and wide open.
            case PINCH ->
                arms(s, 1.55 + shake, -.3, -2.35, .7, .85).hips(0, -1.5, -4.5).set("hips", -.12, 0, 0);
            case SWEEP ->
                s.hips(-2, -.5, -1)
                        .set("hips", -.05, .6, -.08)
                        .set("arm_r", -.35, 1.2 + shake, 0)
                        .set("fore_r", 0, .1, 0)
                        .set("claw_r", 0, .1, 0)
                        .set("pincer_r", -.7, 0, 0)
                        .set("arm_l", -.1, -.7, 0);
            // Reared up on the hind legs, both claws against the sky.
            case WEDGE ->
                arms(s, .45, -1.35 + shake, -.4, 0, .75)
                        .hips(0, 3.5, -3)
                        .set("hips", -.42, 0, 0)
                        .foreFeet(FORE_R.move(-2, 5, 1), FORE_L.move(2, 5, 1));
            default ->
                arms(s, 1.1, .1, -1.2, .1, .3).hips(0, -5 + 10 * shake, 0).spin(-.7);
        };
    }

    @Override
    Stance hit() {
        Stance s = ready();
        return switch (move) {
            case PINCH -> arms(s, .12, .02, -.05, 0, 0).hips(0, -2.6, 6).set("hips", .1, 0, 0);
            case SWEEP ->
                s.hips(1.5, -2.8, 2)
                        .set("hips", .05, -.55, .06)
                        .set("arm_r", .05, -.35, 0)
                        .set("fore_r", 0, -.35, 0)
                        .set("claw_r", 0, -.1, 0)
                        .set("pincer_r", 0, 0, 0)
                        .set("arm_l", -.35, -1.3, 0);
            case WEDGE -> arms(s, .3, .42, -.45, 0, 0).hips(0, -3.4, 4).set("hips", .16, 0, 0);
            default -> feet(arms(s, 1.5, 0, 0, 0, .8), 1.5f, 0).hips(0, -4, 0).spin(2 * ROUND - .5);
        };
    }

    @Override
    Stance after() {
        Stance s = hit();
        return switch (move) {
            case PINCH, WEDGE -> s.hips(0, s.y - .8f, s.z + .6f);
            case SWEEP -> s.add("hips", 0, -.2, 0);
            default -> s.spin(2 * ROUND);
        };
    }

    /** Down on his belly, claws on the floor, eyes rolling: the moment to strike back. */
    @Override
    Stance open(int t) {
        float pant = (float) Math.sin(t * .4);
        return arms(ready(), .75, .22, -.9, .1, .35 + .1 * pant)
                .spin(move == Hazard.SIGNATURE ? 2 * ROUND : 0)
                .hips(0, -5.2 + .4 * pant, 0)
                .set("hips", .06, 0, .03 * pant)
                .set("eye_r", .3 + .15 * pant, .3, .35)
                .set("eye_l", .3 - .15 * pant, -.3, -.35)
                .set("crown", 0, 0, .1);
    }

    // ---------------------------------------------------------------- entrance, rage, fall

    /** The sand breaks open: he digs himself out, claws first, and snaps at the sky. */
    @Override
    Stance entrance(int k, int t) {
        Stance deep = feet(arms(ready(), .5, -1.2, -.6, 0, .6), -4, -30).hips(0, -30, 0);
        Stance half = feet(arms(ready(), .6, -1.0, -.8, 0, .1), -4, -14)
                .hips(0, -14, 0)
                .set("hips", -.25, .15, 0);
        Stance out = feet(ready(), 2, 0).hips(0, -4, 0);
        return film(
                k,
                key(0, deep),
                key(7, half),
                key(drop() - 4, half.towards(out, .2f)),
                key(drop() + 2, out),
                key(drop() + 8, threat(t)),
                key(ENTRANCE - 8, threat(t)),
                key(ENTRANCE, standing(t)));
    }

    /** High on all six legs, claws lifted and snapping. */
    private static Stance threat(int t) {
        double snap = Math.abs(Math.sin(t * .8));
        return feet(arms(ready(), .75, -1.0, -.9, .1, .7 * snap), -1, 0)
                .hips(0, 3, 0)
                .set("hips", -.2, 0, .04 * Math.sin(t * 1.1))
                .both("eye", -.2, .2, -.2);
    }

    /** He shuts himself behind his claws and shakes, then the sea rises in him. */
    @Override
    Stance rage(int k, Stance rest) {
        double shake = .04 * Math.sin(k * 2.7) * Math.min(1, k / 8.0);
        Stance shut = feet(arms(ready(), .9, -.1, -2.0, -.2, 0), -3, 0)
                .hips(0, -6.4, 0)
                .set("hips", .05 + shake, shake, shake)
                .both("eye", .9, .4, 0);
        return film(
                k,
                key(0, rest),
                key(7, shut),
                key(BURST - 2, shut),
                key(BURST + 3, threat(k)),
                key(RAGE - 8, threat(k)),
                key(RAGE, rest));
    }

    /** The legs give way one after the other and he drops flat, claws spread on the sand. */
    @Override
    Stance fall(int k) {
        Stance reel = arms(ready(), 1.2, -.9, -.4, 0, .9).hips(1, 1, -3).set("hips", -.3, .15, .15);
        Stance lame = arms(ready(), 1.0, -.2, -.7, 0, .6)
                .hips(2, -4, -1)
                .set("hips", .08, .1, -.24)
                .midFeet(MID_R.move(4, 0, 0), MID_L);
        Stance flat = feet(arms(ready(), 1.15, .12, -.5, .1, .3), 4, .4f)
                .hips(1, -6.6, 0)
                .set("hips", .03, .12, .05)
                .set("crown", .2, .3, .32)
                .shift("crown", 3, -.6, 1)
                .set("eye_r", .9, .4, .8)
                .set("eye_l", 1.0, -.2, -.6);
        return film(k, key(0, ready()), key(4, reel), key(11, lame), key(14, lame), key(FALL, flat));
    }

    @Override
    void loose(Stance s) {
        stride(.13);
        spring();
        s.add("hips", -jolt * .7, twist * .4, twist * .3);
        s.z -= jolt * 6;
        float lean = s.angles("hips")[0];
        float eye = eyes.pull(-lean * .8f - jolt * 2, .2f, .75f), roll = tilt.pull(-turning * 4 + twist, .2f, .78f);
        s.add("eye_r", eye, 0, roll).add("eye_l", eye, 0, roll).add("crown", eye * .15, 0, roll * .3);
    }
}
