package pl.mchosting.server.legendy;

import java.util.List;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;
import pl.mchosting.server.legendy.rig.Stance.Foot;

/**
 * Avar, the Golden Lance: proud and light on his feet, where the goblin king is heavy. He thrusts the lance, whirls it
 * around himself, drives it into the sand and, for the cross of the sun, rises into the air and comes down with it. The
 * wings on his back stay folded until his second phase opens them.
 *
 * <p>The lance keeps its aim whatever the arm does ({@link Stance#free}): its pitch is 0 for straight ahead,
 * {@link #UP} for upright and {@link #DOWN} for the point in the floor.
 */
final class AvarMotion extends BossMotion {
    private static final int THRUST = 0, DISC = 1, SANDS = 2;
    private static final float UP = -1.5f, DOWN = 1.52f;

    private static final float ANKLE = 3.4f;
    private static final Foot RIGHT = new Foot(3.8f, ANKLE, -1.2f, 0, .35f),
            LEFT = new Foot(-3.6f, ANKLE, 1.6f, 0, -.2f);
    private static final List<String> LATE = List.of("fore_l", "head", "plume");

    private float cape, capeSpeed, plume, plumeSpeed, lastLean, sun, sunSpeed = .02f;

    AvarMotion(Rig rig, int now, boolean entrance) {
        super(rig, now, entrance);
    }

    @Override
    int swing(int move) {
        return switch (move) {
            case THRUST -> 3;
            case DISC -> 6;
            default -> 4;
        };
    }

    @Override
    float stride() {
        return 15;
    }

    @Override
    float stands() {
        return .58f;
    }

    @Override
    List<String> late() {
        return LATE;
    }

    @Override
    Point edge() {
        return new Point("lance", new Vector3f(0, 0, 22));
    }

    @Override
    List<Cue> cues() {
        List<Cue> out = super.cues();
        // The beat that carries him up before he comes down with the cross of the sun.
        if (move == Hazard.SIGNATURE && now == impact - 16 || raged >= 0 && now - raged == BURST + 1)
            out.add(Cue.WINGS);
        return out;
    }

    @Override
    Stance tick() {
        Stance s = super.tick();
        // The point and the butt bite into the sand at most; the arm gives way.
        for (int i = 0; i < 30 && sunk(s); i++) s.add("arm_r", -.05, 0, 0);
        return s;
    }

    private boolean sunk(Stance s) {
        Rig.Placed lance = rig.solve(s)[rig.index("lance")];
        float ahead = lance.turn().transform(new Vector3f(0, 0, 1)).y;
        return lance.at().y + Math.min(24 * ahead, -20 * ahead) < -2.5f;
    }

    /** Upright, the lance at his side, the shield before him. */
    private Stance ready() {
        Stance s = new Stance(RIGHT, LEFT)
                .hips(0, -.7, 0)
                .free("lance")
                .set("hips", 0, .18, 0)
                .set("chest", -.04, .06, 0)
                .set("head", .06, -.2, 0)
                .set("arm_r", -.32, 0, .30)
                .set("fore_r", -.85, 0, .05)
                .set("lance", UP + .12, 0, -.04)
                .set("arm_l", -.35, 0, -.22)
                .set("fore_l", -.95, 0, .35)
                .both("tasset", 0, 0, .06);
        return wings(s, awake ? .35f : 0);
    }

    /** The wings: 0 folded behind the back, 1 opened wide and high. */
    private static Stance wings(Stance s, float open) {
        float k = Math.clamp(open, 0, 1.2f);
        return s.both("wing", -.15 + .1 * k, 1.15 - .95 * k, .35 + .55 * k)
                .both("wing2", 0, .35 - .3 * k, -1.55 + 1.35 * k);
    }

    @Override
    Stance standing(int t) {
        Stance s = ready();
        float breath = (float) Math.sin(t * .09), slow = (float) Math.sin(t * .04);
        s.y += .22f * breath;
        s.add("chest", .02 * breath, 0, 0)
                .add("head", -.02 * breath, .10 * slow + look * .9, 0)
                .add("arm_r", 0, 0, .02 * breath)
                .add("arm_l", 0, 0, -.02 * breath)
                .add("chest", 0, look * .25, 0)
                .add("lance", .02 * slow, 0, .01 * breath);
        if (awake) s.both("wing2", 0, .25 + .05 * breath, -1.1 + .1 * breath);
        if (stepping < .02) return s;

        float a = (float) stepping;
        double p = phase(t), w = p * 2 * Math.PI;
        s.feet(
                step(new Foot(3.2f, ANKLE, 0, 0, .12f), p, a, 3.6),
                step(new Foot(-3.2f, ANKLE, 0, 0, -.12f), p + .5, a, 3.6));
        float side = (float) Math.sin(w + .4), dip = (float) Math.cos(2 * w - .5);
        s.x += .7f * a * side;
        s.y += a * (-.7f - .55f * dip);
        s.add("hips", .03 * a, -.18 * a + .10 * a * Math.cos(w), -.03 * a * side)
                .add("spine", .04 * a, -.08 * a * Math.cos(w), .03 * a * side)
                .add("chest", .03 * a, -.06 * a - .10 * a * Math.cos(w), .02 * a * side)
                .add("head", -.05 * a - .02 * a * dip, .2 * a + .08 * a * Math.cos(w), 0)
                .add("arm_r", .22 * a * Math.cos(w), 0, 0)
                .add("lance", .05 * a * Math.cos(w), 0, 0)
                .add("arm_l", -.22 * a * Math.cos(w), 0, 0)
                .add("fore_l", .10 * a * Math.cos(w), 0, 0)
                .add("cloth", .22 * a * Math.sin(2 * w), 0, .04 * side * a)
                .add("tasset_r", -.25 * a * Math.cos(w), 0, 0)
                .add("tasset_l", .25 * a * Math.cos(w), 0, 0);
        return s;
    }

    // ---------------------------------------------------------------- attacks

    @Override
    Stance gather() {
        Stance s = ready();
        return switch (move) {
            // The lance comes level beside the hip while he turns his shield side to the prey.
            case THRUST ->
                s.hips(0, -2.4, -1.5)
                        .set("hips", 0, .45, 0)
                        .set("chest", 0, .35, 0)
                        .set("head", .05, -.75, 0)
                        .set("arm_r", .5, 0, .35)
                        .set("fore_r", -1.3, 0, 0)
                        .set("lance", .02, 0, 0)
                        .set("arm_l", -1.0, 0, -.1)
                        .set("fore_l", -.7, 0, .3)
                        .feet(RIGHT.move(.5f, 0, -3.5f), LEFT.move(0, 0, 2.5f));
            case DISC ->
                s.hips(0, -1.8, 0)
                        .set("chest", .05, .4, 0)
                        .set("head", .05, -.4, 0)
                        .set("arm_r", -.4, 0, .9)
                        .set("fore_r", -.5, 0, 0)
                        .set("lance", 0, 1.9, 0)
                        .set("arm_l", -.7, 0, -.3)
                        .feet(RIGHT.move(1.4f, 0, 0), LEFT.move(-1.4f, 0, 0));
            default ->
                s.hips(0, -2.6, 0)
                        .set("spine", .12, 0, 0)
                        .set("chest", .15, .1, 0)
                        .set("head", -.1, -.1, 0)
                        .set("arm_r", -1.2, 0, .2)
                        .set("fore_r", -1.2, 0, 0)
                        .set("lance", 0, -.3, 0)
                        .set("arm_l", -.9, 0, -.1);
        };
    }

    @Override
    Stance high(int t) {
        Stance s = ready();
        double shake = .012 * Math.sin(t * 2.3);
        switch (move) {
            case THRUST ->
                wings(s, awake ? .7f : 0)
                        .hips(0, -3.4, -3.4)
                        .set("hips", 0, .55, 0)
                        .set("chest", -.05, .55, 0)
                        .set("head", .1, -1.0, 0)
                        .set("arm_r", 1.0 + shake, 0, .35)
                        .set("fore_r", -1.75, 0, 0)
                        .set("lance", .02 + shake, 0, 0)
                        .set("arm_l", -1.25, 0, 0)
                        .set("fore_l", -.5, 0, .3)
                        .feet(RIGHT.move(.8f, 0, -6), LEFT.move(0, 0, 3.4f));
            case DISC ->
                wings(s, awake ? .9f : .15f)
                        .hips(0, -2.6, 0)
                        .spin(-.9)
                        .set("chest", .05, .55, 0)
                        .set("head", .05, .25, 0)
                        .set("arm_r", -.2, 0, 1.35 + shake)
                        .set("fore_r", -.2, 0, 0)
                        .set("lance", 0, 2.1, 0)
                        .set("arm_l", -.9, 0, -.2)
                        .feet(RIGHT.move(2, 0, -1.4f), LEFT.move(-2, 0, 1));
            case SANDS ->
                wings(s, awake ? .8f : .15f)
                        .hips(0, .5, -1)
                        .set("spine", -.08, 0, 0)
                        .set("chest", -.18 + shake, 0, 0)
                        .set("head", .3, -.15, 0)
                        .set("arm_r", -2.55, 0, .1)
                        .set("fore_r", -.5, 0, -.2)
                        .set("lance", DOWN - .1, 0, 0)
                        .set("arm_l", -2.3, 0, -.35)
                        .set("fore_l", -.7, 0, .5)
                        .feet(RIGHT.move(0, 0, -2), LEFT.move(0, 0, 1.5f));
            default -> {
                // Borne up by light: he hangs over the arena with wide wings and the lance lifted to the sun.
                float up = rise(t);
                double beat = Math.sin((t - impact) * .55);
                wings(s, .9f + .15f * (float) beat);
                s.hips(0, .5 + 19 * up + 1.2 * beat * up, 0)
                        .set("spine", -.08, 0, 0)
                        .set("chest", -.25 + shake, 0, 0)
                        .set("head", -.15, -.1, 0)
                        .set("arm_r", -2.7, 0, .35)
                        .set("fore_r", -.25, 0, 0)
                        .set("lance", t < impact - 9 ? UP : UP + (DOWN - UP) * soft((t - impact + 9) / 5f), 0, 0)
                        .set("arm_l", -.5, 0, -1.3)
                        .set("fore_l", -.3, 0, .3)
                        .feet(hang(RIGHT, up, .2f), hang(LEFT, up, .75f));
            }
        }
        return s;
    }

    /** 0 on the floor to 1 at the top, over the last ticks before he comes down. */
    private float rise(int t) {
        return soft((t - (impact - 22)) / 12f);
    }

    /** A foot that hangs below him, toes down. */
    private static Foot hang(Foot foot, float up, float bend) {
        return foot.move(0, (15.5f + 4 * bend) * up, -6 * bend * up).pitched(.7f * up);
    }

    @Override
    Stance hit() {
        Stance s = ready();
        return switch (move) {
            case THRUST ->
                wings(s, awake ? .2f : 0)
                        .hips(0, -5, 5.5)
                        .set("hips", .06, -.25, 0)
                        .set("spine", .16, -.1, 0)
                        .set("chest", .16, -.4, 0)
                        .set("head", -.2, .7, 0)
                        .set("arm_r", -1.35, 0, .05)
                        .set("fore_r", -.08, 0, 0)
                        .set("lance", .06, 0, 0)
                        .set("arm_l", .5, 0, -.55)
                        .set("fore_l", -.5, 0, .2)
                        .feet(RIGHT.move(0, 1, -5.4f).pitched(.3f), LEFT.move(0, 0, 9));
            case DISC ->
                wings(s, awake ? 1 : .15f)
                        .hips(0, -3.4, 0)
                        .spin(3.6)
                        .set("chest", .12, -.15, 0)
                        .set("head", .0, .15, 0)
                        .set("arm_r", -.5, 0, 1.45)
                        .set("fore_r", -.1, 0, 0)
                        .set("lance", 0, 1.35, 0)
                        .set("arm_l", .2, 0, -1.0)
                        .feet(RIGHT.move(2.6f, 0, -1.6f), LEFT.move(-2.6f, 0, 1.4f));
            case SANDS ->
                wings(s, awake ? .3f : 0)
                        .hips(0, -6, 1)
                        .set("spine", .28, 0, 0)
                        .set("chest", .34, 0, 0)
                        .set("head", -.25, -.1, 0)
                        .set("arm_r", -1.75, 0, -.05)
                        .set("fore_r", -.05, 0, 0)
                        .set("lance", DOWN, 0, 0)
                        .set("arm_l", -1.6, 0, .1)
                        .set("fore_l", -.3, 0, .5)
                        .feet(RIGHT.move(0, 2.2f, -7).pitched(.55f), LEFT.move(0, 0, 4));
            default ->
                wings(s, 1.2f)
                        .hips(0, -7.6, 0)
                        .set("spine", .3, 0, 0)
                        .set("chest", .4, 0, 0)
                        .set("head", -.3, 0, 0)
                        .set("arm_r", -1.95, 0, -.05)
                        .set("fore_r", -.05, 0, 0)
                        .set("lance", DOWN, 0, 0)
                        .set("arm_l", .3, 0, -.9)
                        .set("fore_l", -.3, 0, .2)
                        .feet(RIGHT.move(0, 2.2f, -8).pitched(.8f), LEFT.move(0, 0, 4.5f));
        };
    }

    @Override
    Stance after() {
        Stance s = hit();
        return switch (move) {
            case THRUST -> s.hips(0, -5.6, 6.6).add("chest", .06, -.1, 0);
            case DISC -> s.spin(2 * Math.PI + .2).add("chest", .04, .1, 0);
            default -> s.hips(s.x, s.y - .8f, s.z + .4f).add("chest", .08, 0, 0);
        };
    }

    /** On one knee, holding on to the upright lance: the moment to strike back. */
    @Override
    Stance open(int t) {
        float pant = (float) Math.sin(t * .4);
        return wings(ready(), awake ? .15f : 0)
                .spin(move == DISC ? 2 * Math.PI : 0)
                .hips(0, -7.4 + .35 * pant, 0)
                .set("hips", .05, .1, 0)
                .set("spine", .2, 0, 0)
                .set("chest", .28 + .05 * pant, .08, .05)
                .set("head", .3 - .05 * pant, -.05, .08)
                .set("arm_r", -1.55, 0, .12)
                .set("fore_r", -.65, 0, 0)
                .set("lance", UP, 0, .04)
                .set("arm_l", -.45, 0, -.15)
                .set("fore_l", -.5, 0, .1)
                .feet(RIGHT.move(0, 2.2f, -7).pitched(.9f), LEFT.move(0, 0, 4.4f));
    }

    // ---------------------------------------------------------------- entrance, rage, fall

    @Override
    int drop() {
        return 14;
    }

    /** He glides down from the sun with open wings, kneels to break the fall and lifts the lance in a salute. */
    @Override
    Stance entrance(int k, int t) {
        Stance rest = standing(t);
        Stance kneel = wings(open(0), .8f).spin(0).set("arm_l", .2, 0, -.8).set("head", .1, 0, 0);
        if (k < drop()) {
            float left = 1 - (k + 1f) / drop(), up = 70 * left * left;
            Stance s = wings(ready(), 1.1f + .1f * (float) Math.sin(k * .8));
            s.hips(0, up, 0)
                    .set("arm_l", -.2, 0, -1.2)
                    .set("arm_r", -.4, 0, .9)
                    .set("head", .25, -.1, 0)
                    .feet(
                            RIGHT.move(0, up - 2 * Math.min(1, up / 10), -3).pitched(.6f * Math.min(1, up / 10)),
                            LEFT.move(0, up - 1 * Math.min(1, up / 10), 1).pitched(.6f * Math.min(1, up / 10)));
            return s.towards(kneel.copy(), 0);
        }
        if (k < drop() + 3) return wings(ready(), 1).towards(kneel, soft((k - drop() + 1) / 3f));
        if (k < drop() + 6) return kneel;
        if (k < drop() + 11) return kneel.towards(salute(t, .9f), soft((k - drop() - 6) / 5f));
        if (k < ENTRANCE - 7) return salute(t, .9f);
        return salute(t, .9f).towards(rest, soft((k - ENTRANCE + 7) / 7f));
    }

    /** The lance lifted straight to the sky. */
    private Stance salute(int t, float open) {
        double shake = .015 * Math.sin(t * 1.9);
        return wings(ready(), open)
                .hips(0, 0, 0)
                .set("spine", -.06, 0, 0)
                .set("chest", -.2 + shake, 0, 0)
                .set("head", -.25, 0, 0)
                .set("arm_r", -2.75, 0, .2 + shake)
                .set("fore_r", -.15, 0, 0)
                .set("lance", UP - .05, 0, 0)
                .set("arm_l", -.25, 0, -.85)
                .set("fore_l", -.45, 0, .2);
    }

    /** Beaten to his knees, he folds up around the light; then the wings of the Seraph burst open and lift him. */
    @Override
    Stance rage(int k, Stance rest) {
        double shake = .035 * Math.sin(k * 2.6) * Math.min(1, k / 8.0);
        Stance folded = wings(ready(), 0)
                .hips(0, -8, 0)
                .set("spine", .35, shake, 0)
                .set("chest", .5, -shake, shake)
                .set("head", .45, shake, 0)
                .set("arm_r", -1.2, 0, -.1)
                .set("fore_r", -1.0, 0, -.2)
                .set("lance", UP, 0, 0)
                .set("arm_l", -1.0, 0, .3)
                .set("fore_l", -1.3, 0, .3)
                .feet(RIGHT.move(0, 2.2f, -7).pitched(.9f), LEFT.move(0, 0, 4));
        double beat = Math.sin(k * .5);
        float up = soft((k - BURST) / 6f) * (1 - soft((k - RAGE + 9) / 8f));
        Stance burst = salute(k, 1.05f + .12f * (float) beat);
        burst.hips(0, 8 * up + .8 * beat * up, 0)
                .set("arm_l", -.3, 0, -1.5)
                .feet(hang(RIGHT, up * .5f, .2f), hang(LEFT, up * .5f, .75f));
        if (k < 7) return rest.towards(folded, soft(k / 7f));
        if (k < BURST - 2) return folded;
        if (k < BURST + 3) return folded.towards(burst, soft((k - BURST + 2) / 5f));
        if (k < RAGE - 7) return burst;
        return burst.towards(rest, soft((k - RAGE + 7) / 7f));
    }

    /** He sways, sinks to his knees behind the lance, bows his head and tips over to the side. */
    @Override
    Stance fall(int k) {
        Stance struck = wings(ready(), .9f)
                .hips(0, -1, -2)
                .set("chest", -.35, .2, 0)
                .set("head", -.5, .2, .15)
                .set("arm_r", -.3, 0, .9)
                .set("arm_l", .2, 0, -1);
        Stance knees = wings(ready(), .1f)
                .hips(0, -11.4, 0)
                .set("spine", .15, 0, 0)
                .set("chest", .25, 0, 0)
                .set("head", .55, 0, .1)
                .set("arm_r", -1.35, 0, .1)
                .set("fore_r", -.7, 0, 0)
                .set("lance", UP, 0, .05)
                .set("arm_l", .1, 0, -.3)
                .set("fore_l", -.2, 0, 0)
                .feet(
                        RIGHT.move(0, 1.4f, -7).pitched(1.3f),
                        LEFT.move(0, 1.4f, -9.6f).pitched(1.3f));
        Stance flat = wings(knees.copy(), .45f)
                .hips(-3, -13.6, 3)
                .set("hips", 1.35, .3, .12)
                .set("spine", .1, 0, 0)
                .set("chest", .08, 0, .1)
                .set("head", .1, .5, .1)
                .set("arm_r", -2.75, 0, .5)
                .set("fore_r", -.3, 0, 0)
                .set("lance", .02, .8, 0)
                .set("arm_l", -2.7, 0, -.9)
                .feet(RIGHT.move(0, 1, -13).pitched(1.5f), LEFT.move(-1, 1, -14).pitched(1.5f));
        if (k < 3) return ready().towards(struck, soft(k / 3f));
        if (k < 10) return struck.towards(knees, soft((k - 3) / 7f));
        if (k < 15) return knees;
        float f = Math.min(1, (k - 15f) / (FALL - 15));
        return knees.towards(flat, f * f);
    }

    // ---------------------------------------------------------------- loose parts

    @Override
    void loose(Stance s) {
        stride(.16);
        float lean = s.angles("spine")[0] + s.angles("chest")[0] + s.angles("hips")[0];
        float moved = lean - lastLean;
        lastLean = lean;
        float hang = -Math.clamp(lean, -.3f, 1.2f) * .85f + (float) (pace * 4);
        capeSpeed = (capeSpeed + (hang - cape) * .10f + moved * .25f) * .80f;
        float back = -.05f - .6f * Math.max(0, s.angles("chest")[0]);
        cape = Math.clamp(cape + capeSpeed, back, Math.max(back, Math.min(.9f, 1 - lean)));
        float side = .05f * (float) Math.sin(phase * 2 * Math.PI) * (float) stepping;
        s.set("cape", cape, 0, side)
                .set("cape2", Math.clamp(capeSpeed * 2.4f, -.5f, .5f) + .05 + .04 * Math.sin(now * .12), 0, side);
        float bow = s.angles("hips")[0];
        s.add("cloth", -Math.clamp(bow, -.2f, .35f) * Math.max(0, 1 - bow) + .02 * Math.sin(now * .1), 0, 0);

        plumeSpeed = (plumeSpeed - plume * .2f - moved * .6f) * .78f;
        plume += plumeSpeed;
        s.add("plume", plume + .12 * Math.min(1, pace * 10), 0, 0);

        // The sun behind him turns, and spins up whenever he gathers his strength.
        float want = move >= 0 && now <= impact || raging() ? .22f : died >= 0 ? 0 : awake ? .05f : .02f;
        sunSpeed += (want - sunSpeed) * .12f;
        sun += sunSpeed;
        s.set("halo", 0, 0, sun);

        spring();
        s.add("chest", -jolt, twist, 0).add("head", -jolt * 1.1, twist * .5, 0);
        s.z -= jolt * 5;
    }
}
