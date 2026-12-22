package pl.mchosting.server.legendy;

import java.util.List;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;
import pl.mchosting.server.legendy.rig.Stance.Foot;

/**
 * The Mother of Spores: she waddles on two stumps of root, and her cap, much too big for her, wobbles after every
 * step. She puffs spores out of the cap, whirls her vines, whips them down and opens the cap for the bloom.
 */
final class SporeMotion extends BossMotion {
    private static final int PUFF = 0, WHIRL = 1, WHIP = 2;

    private static final float ANKLE = 3;
    private static final Foot RIGHT = new Foot(4.4f, ANKLE, 0, 0, .25f), LEFT = new Foot(-4.4f, ANKLE, 0, 0, -.25f);
    private static final String[] SIDES = {"_r", "_l"};
    private static final List<String> LATE = List.of("fore_r", "fore_l", "hand_r", "hand_l", "veil");
    private static final float ROUND = (float) (2 * Math.PI);

    private final Sway nod = new Sway(), roll = new Sway(), lift = new Sway();
    private float lastY;

    SporeMotion(Rig rig, int now, boolean entrance) {
        super(rig, now, entrance);
    }

    @Override
    int swing(int move) {
        return switch (move) {
            case WHIRL -> 7;
            case WHIP -> 4;
            default -> 3;
        };
    }

    @Override
    float stride() {
        return 6.5f;
    }

    @Override
    float stands() {
        return .56f;
    }

    @Override
    int drop() {
        return 12;
    }

    @Override
    List<String> late() {
        return LATE;
    }

    @Override
    Point edge() {
        return move == WHIRL || move == WHIP ? new Point("hand_r", new Vector3f(0, -4, 0)) : null;
    }

    @Override
    Breath breath() {
        boolean blows = (move == PUFF || move == Hazard.SIGNATURE) && now >= impact - 1 && now <= impact + 6;
        return blows ? new Breath("cap2", new Vector3f(0, 7, 0), new Vector3f(0, 1, 0), 1.6f) : null;
    }

    @Override
    Stance tick() {
        Stance s = super.tick();
        if (now - born < drop()) return s;
        for (String side : SIDES) lift(s, "arm" + side, new Point("hand" + side, new Vector3f(0, -8, 0)));
        return s;
    }

    private static Stance ready() {
        return vines(new Stance(RIGHT, LEFT).hips(0, -.6, 0), -.1, .5, -.35, .1).set("jaw", .05, 0, 0);
    }

    /** Both arms alike: lifted ahead by a negative pitch, away from the body by a positive roll. */
    private static Stance vines(Stance s, double pitch, double wide, double elbow, double bend) {
        return s.both("arm", pitch, 0, wide).both("fore", elbow, 0, bend).both("hand", elbow * .6, 0, bend);
    }

    @Override
    Stance standing(int t) {
        Stance s = ready();
        float breath = (float) Math.sin(t * .08), slow = (float) Math.sin(t * .036);
        s.y += .3f * breath;
        s.add("spine", .02 * breath, 0, .05 * slow)
                .add("head", -.02 * breath, look * .7 + .15 * slow, -.04 * slow)
                .add("cap", .03 * Math.sin(t * .08 - .8), 0, 0)
                .add("arm_r", 0, 0, .05 * breath)
                .add("arm_l", 0, 0, -.05 * breath)
                .add("fore_r", .12 * Math.sin(t * .08 - 1), 0, 0)
                .add("fore_l", .12 * Math.sin(t * .08 - 1.6), 0, 0);
        if (stepping < .02) return s;

        float a = (float) stepping;
        double p = phase(t), w = p * 2 * Math.PI;
        s.feet(step(RIGHT, p, a, 2.6), step(LEFT, p + .5, a, 2.6));
        float side = (float) Math.sin(w + .4);
        s.x += 1.6f * a * side;
        s.y += a * (.3f - .6f * (float) Math.cos(2 * w - .5));
        s.add("hips", 0, .16 * a * Math.cos(w), -.12 * a * side)
                .add("spine", .07 * a, -.1 * a * Math.cos(w), .05 * a * side)
                .add("arm_r", .35 * a * Math.cos(w), 0, .1 * a)
                .add("arm_l", -.35 * a * Math.cos(w), 0, -.1 * a);
        return s;
    }

    // ---------------------------------------------------------------- attacks

    @Override
    Stance gather() {
        Stance s = ready();
        return switch (move) {
            case PUFF ->
                vines(s, -.3, .3, -.9, 0)
                        .hips(0, -2.6, 0)
                        .set("spine", .2, 0, 0)
                        .set("cap", .15, 0, 0);
            case WHIRL -> vines(s, -.2, .9, -.2, .2).hips(0, -2, 0).set("spine", .1, .5, 0);
            case WHIP -> vines(s, -1.4, .5, -.4, 0).hips(0, -1.6, -1).set("spine", -.1, 0, 0);
            default ->
                vines(s, -.9, -.1, -1.4, -.2)
                        .hips(0, -3, 0)
                        .set("spine", .4, 0, 0)
                        .set("head", .3, 0, 0);
        };
    }

    @Override
    Stance high(int t) {
        Stance s = ready();
        double shake = .025 * Math.sin(t * 2.4);
        return switch (move) {
            // She pulls the cap down over her face; it swells with spores.
            case PUFF ->
                vines(s, -.5, .15, -1.5, -.1)
                        .hips(0, -3.4, 0)
                        .set("spine", .38, 0, shake)
                        .set("head", .2, 0, 0)
                        .set("cap", .2 + shake, 0, shake)
                        .shift("cap", 0, -2.6, 0);
            case WHIRL ->
                vines(s, -.1, 1.25 + shake, 0, .15).hips(0, -2.4, 0).spin(-.9).set("spine", .08, .6, 0);
            case WHIP ->
                vines(s, -2.7 + shake, .35, -.5, 0)
                        .hips(0, .6, -2.4)
                        .set("spine", -.3, 0, 0)
                        .set("head", .25, 0, 0)
                        .set("cap", -.2, 0, 0)
                        .set("jaw", .5, 0, 0);
            default ->
                vines(s, -1.1, -.2, -1.6, -.3)
                        .hips(0, -4.2, 0)
                        .set("spine", .6 + shake, 0, 0)
                        .set("head", .45, 0, shake)
                        .set("cap", .3, 0, 0)
                        .shift("cap", 0, -3, 0)
                        .shift("cap2", 0, -2, 0);
        };
    }

    @Override
    Stance hit() {
        Stance s = ready();
        return switch (move) {
            case PUFF ->
                vines(s, .3, 1.0, 0, .2)
                        .hips(0, .6, 0)
                        .set("spine", -.16, 0, 0)
                        .set("head", -.15, 0, 0)
                        .set("cap", -.35, 0, 0)
                        .shift("cap", 0, 2.2, 0)
                        .shift("cap2", 0, 2.4, 0)
                        .set("jaw", .8, 0, 0);
            case WHIRL ->
                vines(s, -.1, 1.5, 0, 0).hips(0, -2.8, 0).spin(ROUND - .4).set("spine", .1, -.3, 0);
            case WHIP ->
                vines(s, -1.0, .1, -.1, 0)
                        .hips(0, -3.4, 2.6)
                        .set("spine", .45, 0, 0)
                        .set("head", -.25, 0, 0)
                        .set("cap", .25, 0, 0)
                        .set("jaw", .7, 0, 0)
                        .feet(RIGHT.move(.6f, 0, 2), LEFT.move(-.6f, 0, -2.6f));
            default ->
                vines(s, -.2, 2.3, 0, .2)
                        .hips(0, 1, 0)
                        .set("spine", -.24, 0, 0)
                        .set("head", -.35, 0, 0)
                        .set("cap", -.3, ROUND / 4, 0)
                        .shift("cap", 0, 2.4, -1)
                        .shift("cap2", 0, 4, 0)
                        .set("cap2", 0, -ROUND / 4, 0)
                        .set("jaw", .9, 0, 0);
        };
    }

    @Override
    Stance after() {
        Stance s = hit();
        return switch (move) {
            case WHIRL -> s.spin(ROUND);
            case WHIP -> s.hips(0, s.y - .6f, s.z + .4f).add("spine", .08, 0, 0);
            default -> s.shift("cap", 0, 1, 0).shift("cap2", 0, .8, 0);
        };
    }

    /** She sags on her roots, the vines drag on the floor: the moment to strike back. */
    @Override
    Stance open(int t) {
        float pant = (float) Math.sin(t * .4);
        return vines(ready(), -.5, .3, -.1, .1)
                .spin(move == WHIRL ? ROUND : 0)
                .hips(0, -3 + .35 * pant, 0)
                .set("spine", .34 + .05 * pant, 0, .05)
                .set("head", .3 - .05 * pant, .1, .08)
                .set("cap", .22, 0, .1)
                .shift("cap", 0, -1.4 + .3 * pant, 0)
                .set("jaw", .35 + .15 * pant, 0, 0);
    }

    // ---------------------------------------------------------------- entrance, rage, fall

    /** First only a cap grows out of the floor, then the whole mother underneath. */
    @Override
    Stance entrance(int k, int t) {
        Stance bud = vines(ready(), .1, .05, 0, 0)
                .hips(0, -34, 0)
                .feet(RIGHT.move(0, -34, 0), LEFT.move(0, -34, 0))
                .shift("cap", 0, -4, 0)
                .set("head", 0, -1.6, 0);
        Stance up = vines(ready(), -.3, .7, -.4, .2)
                .hips(0, 1, 0)
                .set("spine", -.1, 0, 0)
                .shift("cap", 0, 1, 0);
        return film(
                k,
                key(0, bud),
                key(
                        5,
                        bud.copy()
                                .hips(0, -24, 0)
                                .feet(RIGHT.move(0, -24, 0), LEFT.move(0, -24, 0))
                                .set("head", 0, -.8, 0)),
                key(drop(), up),
                key(drop() + 5, ready().hips(0, -2.8, 0).set("cap", .2, 0, 0)),
                key(drop() + 10, scream(t)),
                key(ENTRANCE - 8, scream(t)),
                key(ENTRANCE, standing(t)));
    }

    /** Vines wide, the face lifted out from under the cap. */
    private static Stance scream(int t) {
        double shake = .04 * Math.sin(t * 1.8);
        return vines(ready(), -.5, 1.7 + shake, -.4, .4)
                .hips(0, .4, 0)
                .set("spine", -.2, shake, 0)
                .set("head", -.3, 0, shake)
                .set("cap", -.25, 0, -shake)
                .shift("cap", 0, 1, 0)
                .set("jaw", .9 + shake, 0, 0);
    }

    /** She rots into herself, small under the cap, until the plague bursts out. */
    @Override
    Stance rage(int k, Stance rest) {
        double shake = .05 * Math.sin(k * 2.7) * Math.min(1, k / 8.0);
        Stance shut = vines(ready(), -1.0, -.1, -1.7, -.2)
                .hips(0, -4.4, 0)
                .set("spine", .5, shake, shake)
                .set("head", .4, 0, -shake)
                .set("cap", .35, 0, shake * 2)
                .shift("cap", 0, -4, 0);
        return film(
                k,
                key(0, rest),
                key(7, shut),
                key(BURST - 2, shut),
                key(BURST + 3, scream(k)),
                key(RAGE - 8, scream(k)),
                key(RAGE, rest));
    }

    /** She sways, folds in the middle and falls on her face; the cap comes off and rolls to the side. */
    @Override
    Stance fall(int k) {
        Stance reel = vines(ready(), .3, 1.3, 0, .2)
                .hips(0, 0, -2)
                .set("spine", -.35, .2, .1)
                .set("jaw", .9, 0, 0);
        Stance knees = vines(ready(), -.3, .3, -.2, 0)
                .hips(0, -4.4, 0)
                .set("spine", .5, 0, .1)
                .set("head", .35, 0, .1)
                .set("cap", .3, 0, .15);
        Stance flat = vines(ready(), -2.5, .5, -.1, 0)
                .hips(0, -.6, -3)
                .set("hips", 1.0, .1, 0)
                .set("spine", .5, 0, .05)
                .set("head", -.15, .3, .2)
                .shift("cap", 5, 5, -1)
                .set("cap", -.9, .3, .55)
                .feet(RIGHT.move(1, 3, -7).pitched(1.2f), LEFT.move(-1, 3, -7).pitched(1.2f));
        return film(k, key(0, ready()), key(4, reel), key(11, knees), key(14, knees), key(FALL, flat));
    }

    @Override
    void loose(Stance s) {
        stride(.18);
        spring();
        s.add("spine", -jolt, twist * .6, twist * .3).add("head", -jolt * .8, twist * .5, 0);
        s.z -= jolt * 4;
        if (died >= 0) return;
        // The cap is heavy: it goes on when she stops, and it bounces on her head when she drops.
        float lean = s.angles("spine")[0], tip = s.angles("hips")[2] + s.angles("spine")[2];
        float n = nod.pull(-lean * .35f - jolt * 2.2f, .14f, .84f);
        float r = roll.pull(-tip * 1.6f - turning * 3, .12f, .86f);
        float bounce = lift.pull((lastY - s.y) * 1.4f, .25f, .72f);
        lastY = s.y;
        s.add("cap", n, 0, r).add("cap2", n * .7, 0, r * .8).add("veil", -n * .4, 0, -r * .4);
        float[] at = s.angles("cap").clone();
        s.shift("cap", at[3], at[4] + Math.clamp(bounce, -1.5f, 1.5f), at[5]);
    }
}
