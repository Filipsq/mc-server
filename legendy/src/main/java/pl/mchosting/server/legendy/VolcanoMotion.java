package pl.mchosting.server.legendy;

import java.util.List;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;
import pl.mchosting.server.legendy.rig.Stance.Foot;

/**
 * Kragor, the Living Volcano: slow, bent and heavy, on his feet and his knuckles. He punches the floor, brings both
 * fists down on it, bows so that the crater on his back spits its embers ahead, and tears his own chest open.
 */
final class VolcanoMotion extends BossMotion {
    private static final int PUNCH = 0, SLAM = 1, RAIN = 2;

    private static final float ANKLE = 2.6f;
    private static final Foot RIGHT = new Foot(6, ANKLE, 0, 0, .3f), LEFT = new Foot(-6, ANKLE, 0, 0, -.3f);
    private static final String[] SIDES = {"_r", "_l"};
    private static final List<String> LATE = List.of("fore_r", "fore_l", "fist_r", "fist_l", "jaw");

    private final Sway cone = new Sway();

    VolcanoMotion(Rig rig, int now, boolean entrance) {
        super(rig, now, entrance);
    }

    @Override
    int swing(int move) {
        return move == Hazard.SIGNATURE ? 3 : 4;
    }

    @Override
    float stride() {
        return 10;
    }

    @Override
    float stands() {
        return .62f;
    }

    @Override
    int drop() {
        return 10;
    }

    @Override
    List<String> late() {
        return LATE;
    }

    @Override
    Point edge() {
        return move == PUNCH || move == SLAM ? new Point("fist_r", new Vector3f(0, -5, 0)) : null;
    }

    @Override
    Breath breath() {
        boolean erupts = move == RAIN && now >= impact - 4 && now <= impact + 10
                || move == Hazard.SIGNATURE && now >= impact - 1 && now <= impact + 6
                || raged >= 0 && now - raged >= BURST && now - raged < BURST + 12;
        return erupts ? new Breath("cone", new Vector3f(0, 9, -1), new Vector3f(0, 1, 0), .7f) : null;
    }

    @Override
    Stance tick() {
        Stance s = super.tick();
        for (String side : SIDES) lift(s, "arm" + side, new Point("fist" + side, new Vector3f(0, -6.5f, 3)));
        return s;
    }

    private static Stance ready() {
        return arms(new Stance(RIGHT, LEFT).hips(0, -2.2, -1), -.42, .22, -.35)
                .set("spine", .12, 0, 0)
                .set("chest", .26, 0, 0)
                .set("head", -.3, 0, 0)
                .set("jaw", .05, 0, 0);
    }

    /** Both arms alike: a negative pitch lifts them ahead, a positive {@code wide} away from the body. */
    private static Stance arms(Stance s, double pitch, double wide, double elbow) {
        return s.both("arm", pitch, 0, wide).both("fore", elbow, 0, -wide * .5).both("fist", -elbow * .3, 0, 0);
    }

    @Override
    Stance standing(int t) {
        Stance s = ready();
        float breath = (float) Math.sin(t * .07), slow = (float) Math.sin(t * .03);
        s.y += .3f * breath;
        s.add("chest", .035 * breath, .03 * slow, 0)
                .add("head", -.03 * breath, look * .6 + .08 * slow, 0)
                .add("jaw", .05 + .05 * breath, 0, 0)
                .add("arm_r", -.02 * breath, 0, .02 * breath)
                .add("arm_l", -.02 * breath, 0, -.02 * breath);
        if (stepping < .02) return s;

        float a = (float) stepping;
        double p = phase(t), w = p * 2 * Math.PI;
        s.feet(step(RIGHT, p, a, 3.2), step(LEFT, p + .5, a, 3.2));
        float side = (float) Math.sin(w + .4), dip = (float) Math.cos(2 * w - .6);
        s.x += 1.4f * a * side;
        s.y += a * (-.4f - .7f * dip);
        // The fist of the other side goes ahead and takes the weight.
        s.add("hips", .04 * a, .14 * a * Math.cos(w), -.06 * a * side)
                .add("chest", .06 * a + .03 * a * dip, -.22 * a * Math.cos(w), .05 * a * side)
                .add("head", -.05 * a, .1 * a * Math.cos(w), 0)
                .add("arm_r", .4 * a * Math.cos(w), 0, 0)
                .add("arm_l", -.4 * a * Math.cos(w), 0, 0)
                .add("fore_r", -.2 * a * Math.max(0, Math.sin(w)), 0, 0)
                .add("fore_l", .2 * a * Math.min(0, Math.sin(w)), 0, 0);
        return s;
    }

    // ---------------------------------------------------------------- attacks

    @Override
    Stance gather() {
        Stance s = ready();
        return switch (move) {
            case PUNCH ->
                s.hips(0, -3, -1.5)
                        .set("chest", .2, -.4, 0)
                        .add("head", 0, .3, 0)
                        .set("arm_r", .2, 0, .6);
            case SLAM -> arms(s, -1.1, .35, -.8).hips(0, -3.4, -1).set("chest", .15, 0, 0);
            case RAIN -> arms(s, -.7, .5, -.3).hips(0, -3, -1).set("chest", .35, 0, 0);
            default ->
                arms(s, -.7, -.1, -1.4).hips(0, -3.6, 0).set("chest", .4, 0, 0).set("head", .1, 0, 0);
        };
    }

    @Override
    Stance high(int t) {
        Stance s = ready();
        double shake = .015 * Math.sin(t * 2.2);
        return switch (move) {
            case PUNCH ->
                s.hips(-1, -1.6, -3)
                        .set("hips", 0, -.25, 0)
                        .set("spine", 0, -.2, 0)
                        .set("chest", -.02, -.6, 0)
                        .set("head", -.05, .85, 0)
                        .set("arm_r", 1.0 + shake, 0, .85)
                        .set("fore_r", -1.5, 0, 0)
                        .set("arm_l", -1.0, 0, -.2)
                        .set("fore_l", -.5, 0, 0)
                        .set("jaw", .3, 0, 0)
                        .feet(RIGHT.move(.6f, 0, -4), LEFT.move(0, 0, 3));
            case SLAM ->
                arms(s, -2.75 + shake, .3, -.45)
                        .hips(0, -.4, -2.6)
                        .set("spine", -.18, 0, 0)
                        .set("chest", -.16, 0, 0)
                        .set("head", .1, 0, 0)
                        .set("jaw", .5, 0, 0);
            // On his knuckles, the crater swelling.
            case RAIN ->
                arms(s, -.95, .5, -.2)
                        .hips(0, -1.4, -3)
                        .set("spine", .05 + shake, 0, 0)
                        .set("chest", .1, 0, 0)
                        .set("head", .1, 0, shake)
                        .set("cone", -.1, 0, 2 * shake)
                        .shift("cone", 0, 1 + 20 * shake, 0);
            default ->
                arms(s, -.75, -.35, -1.75)
                        .hips(0, -4.2, 0)
                        .set("spine", .3, 0, shake)
                        .set("chest", .5 + shake, 0, 0)
                        .set("head", .3, 0, shake);
        };
    }

    @Override
    Stance hit() {
        Stance s = ready();
        return switch (move) {
            case PUNCH ->
                s.hips(1, -3.8, 4)
                        .set("hips", .06, .3, 0)
                        .set("spine", .26, .15, 0)
                        .set("chest", .4, .45, 0)
                        .set("head", -.5, -.7, 0)
                        .set("arm_r", -1.55, 0, -.15)
                        .set("fore_r", -.05, 0, 0)
                        .set("fist_r", .35, 0, 0)
                        .set("arm_l", .5, 0, -.6)
                        .set("fore_l", -.7, 0, 0)
                        .set("jaw", .6, 0, 0)
                        .feet(RIGHT.move(0, .6f, -4).pitched(.25f), LEFT.move(0, 0, 5));
            case SLAM ->
                arms(s, -1.38, .06, -.05)
                        .hips(0, -4.2, 2.4)
                        .set("spine", .4, 0, 0)
                        .set("chest", .48, 0, 0)
                        .set("head", -.6, 0, 0)
                        .set("jaw", .8, 0, 0)
                        .feet(RIGHT.move(1, 0, -1.6f), LEFT.move(-1, 0, -1.6f));
            case RAIN ->
                arms(s, -1.45, .5, -.1)
                        .hips(0, -3.6, 1)
                        .set("spine", .35, 0, 0)
                        .set("chest", .5, 0, 0)
                        .set("head", -.45, 0, 0)
                        .set("cone", .15, 0, 0)
                        .shift("cone", 0, -.6, 0)
                        .set("jaw", .8, 0, 0);
            default ->
                arms(s, .25, 1.35, -.45)
                        .hips(0, -1.4, 0)
                        .set("spine", -.22, 0, 0)
                        .set("chest", -.3, 0, 0)
                        .set("head", -.3, 0, 0)
                        .set("jaw", 1, 0, 0)
                        .feet(RIGHT.move(1.6f, 0, 1), LEFT.move(-1.6f, 0, 1));
        };
    }

    @Override
    Stance after() {
        Stance s = hit();
        return switch (move) {
            case PUNCH, SLAM -> s.hips(s.x, s.y - .5f, s.z + .4f).add("chest", .05, 0, 0);
            case RAIN -> s.add("spine", -.05, 0, 0);
            default -> s.add("chest", .08, 0, 0);
        };
    }

    /** He rests on his fists and gasps, embers dying: the moment to strike back. */
    @Override
    Stance open(int t) {
        float pant = (float) Math.sin(t * .36);
        return arms(ready(), -1.05, .3, -.35)
                .hips(0, -4 + .3 * pant, 0)
                .set("spine", .3, 0, 0)
                .set("chest", .42 + .05 * pant, 0, .04)
                .set("head", .1 - .06 * pant, .1, .08)
                .set("jaw", .4 + .15 * pant, 0, 0);
    }

    // ---------------------------------------------------------------- entrance, rage, fall

    /** He crashes down like a rock from an eruption, stays bent for a moment and stands up roaring. */
    @Override
    Stance entrance(int k, int t) {
        Stance ball = arms(ready(), -1.2, -.1, -1.6)
                .hips(0, 110, 0)
                .set("spine", .5, 0, 0)
                .set("chest", .6, 0, 0)
                .set("head", .4, 0, 0)
                .feet(RIGHT.move(0, 107, 3), LEFT.move(0, 107, 3));
        if (k < drop()) {
            float left = 1 - (k + 1f) / drop(), up = 110 * left;
            return ball.hips(0, up - 4, 0).feet(RIGHT.move(0, up, 2 * left), LEFT.move(0, up, 2 * left));
        }
        Stance landed = arms(ready(), -1.3, .15, -.2)
                .hips(0, -4.4, 0)
                .set("spine", .42, 0, 0)
                .set("chest", .5, 0, 0)
                .set("head", 0, 0, 0);
        return film(
                k,
                key(drop() - 1, landed),
                key(drop() + 5, landed),
                key(drop() + 10, roar(t)),
                key(ENTRANCE - 8, roar(t)),
                key(ENTRANCE, standing(t)));
    }

    /** Fists beside him, the chest thrown out, the jaw as wide as it goes. */
    private static Stance roar(int t) {
        double shake = .03 * Math.sin(t * 1.8);
        return arms(ready(), -.1, .8 + shake, -.8)
                .hips(0, -1.6, 0)
                .set("spine", -.12, 0, 0)
                .set("chest", -.12 + shake, 0, 0)
                .set("head", -.5, shake * 2, 0)
                .set("jaw", 1 + shake, 0, 0);
    }

    @Override
    Stance rage(int k, Stance rest) {
        double shake = .04 * Math.sin(k * 2.6) * Math.min(1, k / 8.0);
        Stance shut = arms(ready(), -.9, -.25, -1.8)
                .hips(0, -4.4, 0)
                .set("spine", .4, shake, 0)
                .set("chest", .55, -shake, shake)
                .set("head", .4, shake, 0)
                .set("cone", 0, 0, shake);
        return film(
                k,
                key(0, rest),
                key(7, shut),
                key(BURST - 2, shut),
                key(BURST + 3, roar(k)),
                key(RAGE - 8, roar(k)),
                key(RAGE, rest));
    }

    /** The fire goes out: he drops on his knuckles, then his arms give in and he lies there like a hill. */
    @Override
    Stance fall(int k) {
        Stance reel = roar(0).hips(0, -1.6, -3).add("chest", -.15, .2, 0);
        Stance knees = arms(ready(), -1.2, .3, -.2)
                .hips(0, -6.4, 0)
                .set("spine", .35, 0, 0)
                .set("chest", .4, 0, .05)
                .set("head", .1, 0, .1)
                .set("jaw", .3, 0, 0)
                .feet(
                        RIGHT.move(1, 3.6f, -5).pitched(1.1f),
                        LEFT.move(-1, 3.6f, -5).pitched(1.1f));
        Stance flat = arms(ready(), -2.35, .55, -.2)
                .hips(0, -5.4, -3)
                .set("hips", .85, 0, .05)
                .set("spine", .35, 0, 0)
                .set("chest", .25, 0, .06)
                .set("head", -.35, .4, .2)
                .set("jaw", .3, 0, 0)
                .feet(RIGHT.move(2, 4, -8).pitched(1.3f), LEFT.move(-2, 4, -8).pitched(1.3f));
        return film(k, key(0, ready()), key(4, reel), key(11, knees), key(14, knees), key(FALL, flat));
    }

    @Override
    void loose(Stance s) {
        stride(.12);
        spring();
        // A mountain hardly notices a blow.
        s.add("chest", -jolt * .5, twist * .4, 0).add("head", -jolt * .9, twist * .8, 0);
        s.z -= jolt * 2.5f;
        float shiver = move == RAIN && now < impact || raging() ? .03f : .008f;
        s.add("cone", cone.pull(-s.angles("chest")[0] * .06f, .2f, .8f), 0, shiver * Math.sin(now * 1.9));
    }
}
