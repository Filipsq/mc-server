package pl.mchosting.server.legendy;

import java.util.List;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;
import pl.mchosting.server.legendy.rig.Stance.Foot;

/**
 * The goblin king: a heavy walk whose feet stay where they step, an entrance, four attacks with the axe, the rage
 * between his two phases, flinches and his fall.
 */
final class KingMotion extends BossMotion {
    /** The moves of {@link Hazard}: 0 the axe, 1 the whirl, 2 the boulders, {@link Hazard#SIGNATURE} the siege. */
    enum Blow {
        CHOP(4),
        WHIRL(6),
        HURL(4),
        SIEGE(5);

        /** Ticks the swing itself takes. */
        final int swing;

        Blow(int swing) {
            this.swing = swing;
        }

        static Blow of(int move) {
            return switch (move) {
                case 0 -> CHOP;
                case 1 -> WHIRL;
                case Hazard.SIGNATURE -> SIEGE;
                default -> HURL;
            };
        }
    }

    /** How deep the blade may sink into the floor, in units. */
    private static final float BITE = -2;

    private static final float ANKLE = 3.2f;
    private static final Foot RIGHT = new Foot(5.6f, ANKLE, 0, 0, .3f), LEFT = new Foot(-5.6f, ANKLE, 0, 0, -.3f);
    private static final List<String> LATE = List.of("fore_r", "fore_l", "head", "jaw");

    // Loose parts: how far each swung from where it belongs and how fast it moves.
    private float cape, capeSpeed, ears, earSpeed;
    private float lastLean;

    KingMotion(Rig rig, int now, boolean entrance) {
        super(rig, now, entrance);
    }

    private Blow blow() {
        return Blow.of(move);
    }

    @Override
    int swing(int move) {
        return Blow.of(move).swing;
    }

    @Override
    float stride() {
        return 13;
    }

    @Override
    float stands() {
        return .6f;
    }

    @Override
    List<String> late() {
        return LATE;
    }

    @Override
    Point edge() {
        return new Point("axe", new Vector3f(0, -9, 16));
    }

    @Override
    void hurt(boolean fromRight) {
        super.hurt(fromRight);
        earSpeed += .08f;
    }

    @Override
    Stance tick() {
        Stance s = super.tick();
        for (int i = 0; i < 24 && sunk(s); i++) s.add("axe", -.06, 0, 0);
        return s;
    }

    /** Whether the axe would go through the floor instead of biting into it. */
    private boolean sunk(Stance s) {
        Rig.Placed axe = rig.solve(s)[rig.index("axe")];
        for (float z : new float[] {9, 16, 23})
            if (axe.turn().transform(new Vector3f(0, z == 16 ? -13 : -11, z)).y + axe.at().y < BITE) return true;
        return false;
    }

    /** Hunched, the axe low at his side, ready. */
    private static Stance ready() {
        return new Stance(RIGHT, LEFT)
                .hips(0, -1, 0)
                .set("spine", .12, 0, 0)
                .set("chest", .22, 0, 0)
                .set("head", -.3, 0, 0)
                .set("jaw", .08, 0, 0)
                .both("ear", 0, .3, .2)
                .set("arm_r", -.25, 0, .24)
                .set("fore_r", -.95, 0, 0)
                .set("axe", .25, 0, 0)
                .set("arm_l", .08, 0, -.28)
                .set("fore_l", -.45, 0, 0)
                .set("cape", -.1, 0, 0);
    }

    @Override
    Stance standing(int t) {
        Stance s = ready();
        float breath = (float) Math.sin(t * .11), slow = (float) Math.sin(t * .047);
        s.y += .35f * breath;
        s.add("chest", .035 * breath, 0, 0)
                .add("head", -.03 * breath, .12 * slow, .04 * slow)
                .add("jaw", .05 + .05 * breath, 0, 0);
        s.set("arm_r", -.25 + .03 * breath, 0, .24 + .03 * breath)
                .set("arm_l", .08 - .03 * breath, 0, -.28 - .03 * breath)
                .add("axe", .05 * slow, 0, 0);
        s.add("head", 0, look, 0).add("chest", 0, look * .25, 0);
        if (stepping < .02) return s;

        float a = (float) stepping;
        double p = phase(t);
        s.feet(step(RIGHT, p, a, 4.2), step(LEFT, p + .5, a, 4.2));
        double w = p * 2 * Math.PI;
        // The weight comes down on each foot in turn: the hips drop, tip and turn, the shoulders turn against them.
        float side = (float) Math.sin(w + .4), dip = (float) Math.cos(2 * w - .5);
        s.x += 1.3f * a * side;
        s.y += a * (-.5f - .75f * dip);
        s.add("hips", 0, .13 * a * Math.cos(w), -.05 * a * side)
                .add("spine", .05 * a, -.10 * a * Math.cos(w), .06 * a * side)
                .add("chest", .07 * a + .03 * a * dip, -.16 * a * Math.cos(w), .05 * a * side)
                .add("head", -.05 * a - .04 * a * dip, .15 * a * Math.cos(w), -.05 * a * side)
                .add("arm_r", .30 * a * Math.cos(w), 0, 0)
                .add("fore_r", -.12 * a * Math.cos(w), 0, 0)
                .add("arm_l", -.55 * a * Math.cos(w), 0, 0)
                .add("fore_l", -.25 * a + .2 * a * Math.cos(w), 0, 0)
                .add("cloth", .25 * a * Math.sin(2 * w), 0, .06 * side * a);
        return s;
    }

    // ---------------------------------------------------------------- attacks

    /** The first half of the warning: he turns aside, sinks and drags the axe back. */
    @Override
    Stance gather() {
        Stance s = ready();
        switch (blow()) {
            case CHOP ->
                s.hips(1, -2.4, -2)
                        .set("spine", .2, -.25, 0)
                        .set("chest", .25, -.35, 0)
                        .set("head", -.35, .5, 0)
                        .set("arm_r", .55, 0, .4)
                        .set("fore_r", -.7, 0, 0)
                        .set("arm_l", -.5, 0, -.25)
                        .set("fore_l", -.9, 0, 0);
            case WHIRL ->
                s.hips(0, -3, 0)
                        .spin(-.5)
                        .set("spine", .15, -.35, 0)
                        .set("chest", .2, -.45, 0)
                        .set("head", -.2, .7, 0)
                        .set("arm_r", .3, 0, .9)
                        .set("fore_r", -.5, 0, 0)
                        .set("arm_l", -.7, 0, -.3)
                        .set("fore_l", -.8, 0, 0);
            case HURL ->
                s.hips(0, -4, 1)
                        .set("spine", .35, 0, 0)
                        .set("chest", .45, 0, 0)
                        .set("head", -.55, 0, 0)
                        .set("arm_r", -.3, 0, .55)
                        .set("fore_r", -.5, 0, 0)
                        .set("arm_l", -.3, 0, -.55)
                        .set("fore_l", -.5, 0, 0);
            case SIEGE ->
                s.hips(0, -4.4, -1)
                        .set("spine", .3, 0, 0)
                        .set("chest", .4, 0, 0)
                        .set("head", -.5, 0, 0)
                        .set("arm_r", -.7, 0, .1)
                        .set("fore_r", -.9, 0, -.5)
                        .set("arm_l", -.7, 0, -.1)
                        .set("fore_l", -.9, 0, .6);
        }
        return s;
    }

    /** The moment before the blow: as high, or as far back, as he can reach; he trembles with the effort. */
    @Override
    Stance high(int t) {
        Stance s = ready();
        double shake = .02 * Math.sin(t * 2.3);
        switch (blow()) {
            case CHOP ->
                s.hips(1, .6, -2.5)
                        .set("spine", -.12, -.2, 0)
                        .set("chest", -.25 + shake, -.4, .05)
                        .set("head", -.05, .45, 0)
                        .set("jaw", .45, 0, 0)
                        .both("ear", 0, .7, .35)
                        .set("arm_r", -2.75, 0, .35)
                        .set("fore_r", -.75, 0, -.1)
                        .set("axe", -.35, 0, 0)
                        .set("arm_l", -1.1, 0, -.5)
                        .set("fore_l", -.7, 0, 0)
                        .feet(RIGHT.move(0, 0, -4.5f), LEFT.move(0, 0, 3.5f));
            case WHIRL ->
                s.hips(0, -3.4, 0)
                        .spin(-1)
                        .set("spine", .1, -.4, 0)
                        .set("chest", .15 + shake, -.6, 0)
                        .set("head", -.15, .9, 0)
                        .set("jaw", .3, 0, 0)
                        .both("ear", 0, .7, .3)
                        .set("arm_r", .15, 0, 1.45)
                        .set("fore_r", -.25, 0, .1)
                        .set("axe", .5, 0, 0)
                        .set("arm_l", -1, 0, -.5)
                        .set("fore_l", -.8, 0, 0)
                        .feet(RIGHT.move(2, 0, -2), LEFT.move(-2, 0, 2));
            case HURL ->
                s.hips(0, .8, -1.5)
                        .set("spine", -.18, 0, 0)
                        .set("chest", -.35 + shake, 0, 0)
                        .set("head", -.1, 0, 0)
                        .set("jaw", .6, 0, 0)
                        .both("ear", 0, .6, .5)
                        .set("arm_r", -2.6, 0, .6)
                        .set("fore_r", -.5, 0, -.2)
                        .set("axe", .9, 0, 0)
                        .set("arm_l", -2.6, 0, -.6)
                        .set("fore_l", -.5, 0, .2)
                        .feet(RIGHT.move(1, 0, -3), LEFT.move(-1, 0, 2));
            case SIEGE ->
                // In the air: the leap starts before the axe comes down.
                s.hips(0, 1 + 15 * hop(t), 0)
                        .set("spine", -.2, 0, 0)
                        .set("chest", -.4 + shake, 0, 0)
                        .set("head", .05, 0, 0)
                        .set("jaw", .7, 0, 0)
                        .both("ear", 0, .7, .6)
                        .set("arm_r", -2.75, 0, -.12)
                        .set("fore_r", -.7, 0, -.5)
                        .set("axe", -.3, 0, 0)
                        .set("arm_l", -2.75, 0, .12)
                        .set("fore_l", -.7, 0, .65)
                        .feet(tuck(RIGHT, t), tuck(LEFT, t));
        }
        return s;
    }

    /** 0 on the floor to 1 at the top of the leap, over the last ticks before the siege lands. */
    private float hop(int t) {
        float k = Math.clamp((t - (impact - 14)) / 9f, 0, 1);
        return k * (2 - k);
    }

    private Foot tuck(Foot foot, int t) {
        float k = hop(t);
        return foot.move(0, 13 * k, -3 * k).pitched(.6f * k);
    }

    /** The tick the damage is dealt. */
    @Override
    Stance hit() {
        Stance s = ready();
        switch (blow()) {
            case CHOP ->
                s.hips(0, -4.5, 5)
                        .set("spine", .45, .2, 0)
                        .set("chest", .6, .3, 0)
                        .set("head", -.75, -.35, 0)
                        .set("jaw", .5, 0, 0)
                        .both("ear", 0, -.1, .1)
                        .set("arm_r", -.95, 0, .0)
                        .set("fore_r", -.15, 0, 0)
                        .set("axe", .35, 0, 0)
                        .set("arm_l", .7, 0, -.7)
                        .set("fore_l", -.5, 0, 0)
                        .feet(RIGHT.move(0, 0, -4), LEFT.move(0, 0, 8));
            case WHIRL ->
                s.hips(0, -3.6, 0)
                        .spin(3.4)
                        .set("spine", .15, .25, 0)
                        .set("chest", .25, .4, 0)
                        .set("head", -.2, .2, 0)
                        .set("jaw", .6, 0, 0)
                        .set("arm_r", -.5, 0, 1.4)
                        .set("fore_r", -.15, 0, 0)
                        .set("axe", .4, 0, 0)
                        .set("arm_l", .3, 0, -1.2)
                        .set("fore_l", -.3, 0, 0)
                        .feet(RIGHT.move(3, 0, -2), LEFT.move(-3, 0, 2));
            case HURL ->
                s.hips(0, -3.5, 5)
                        .set("spine", .4, 0, 0)
                        .set("chest", .55, 0, 0)
                        .set("head", -.6, 0, 0)
                        .set("jaw", .7, 0, 0)
                        .set("arm_r", -1.1, 0, .3)
                        .set("fore_r", -.2, 0, 0)
                        .set("axe", .5, 0, 0)
                        .set("arm_l", -1.2, 0, -.3)
                        .set("fore_l", -.1, 0, 0)
                        .feet(RIGHT.move(1, 0, -4), LEFT.move(-1, 0, 7));
            case SIEGE ->
                s.hips(0, -6, 2)
                        .set("spine", .5, 0, 0)
                        .set("chest", .65, 0, 0)
                        .set("head", -.85, 0, 0)
                        .set("jaw", .6, 0, 0)
                        .set("arm_r", -.95, 0, -.1)
                        .set("fore_r", -.15, 0, -.35)
                        .set("axe", .35, 0, 0)
                        .set("arm_l", -.95, 0, .1)
                        .set("fore_l", -.15, 0, .5)
                        .feet(RIGHT.move(3, 0, 1), LEFT.move(-3, 0, 1));
        }
        return s;
    }

    /** The weight of the axe pulls him on after the blow. */
    @Override
    Stance after() {
        Stance s = hit();
        switch (blow()) {
            case CHOP -> s.hips(0, -5.6, 5.6).add("chest", .12, .1, 0).add("arm_r", .1, 0, 0);
            case WHIRL -> s.spin(2 * Math.PI + .25).add("chest", .1, .15, 0).add("arm_r", .2, 0, -.5);
            case HURL ->
                s.hips(0, -5, 5.8)
                        .add("chest", .15, 0, 0)
                        .add("arm_r", .8, 0, 0)
                        .add("arm_l", .9, 0, 0);
            case SIEGE -> s.hips(0, -7, 2).add("chest", .1, 0, 0);
        }
        return s;
    }

    /** Out of breath, leaning on the axe: the moment to strike back. */
    @Override
    Stance open(int t) {
        float pant = (float) Math.sin(t * .55);
        Stance s = hit().spin(blow() == Blow.WHIRL ? 2 * Math.PI : 0);
        return s.hips(0, -4.2 + .5 * pant, 2.5)
                .set("spine", .38, 0, 0)
                .set("chest", .5 + .07 * pant, .1, 0)
                .set("head", .05 - .08 * pant, 0, .08)
                .set("jaw", .4 + .12 * pant, 0, 0)
                .both("ear", 0, .1, -.35)
                .set("arm_r", -.75, 0, .12)
                .set("fore_r", -.5, 0, 0)
                .set("axe", .75, 0, 0)
                .set("arm_l", -.35 + .04 * pant, 0, -.12)
                .set("fore_l", -.35, 0, 0);
    }

    // ---------------------------------------------------------------- entrance, rage, fall

    /** He drops from above, the floor stops him, he rises and roars. */
    @Override
    Stance entrance(int k, int t) {
        Stance rest = standing(t);
        Stance crouch = ready().hips(0, -7, 1)
                .set("spine", .5, 0, 0)
                .set("chest", .6, 0, 0)
                .set("head", -.3, 0, 0)
                .set("arm_r", -.5, 0, .7)
                .set("fore_r", -.5, 0, 0)
                .set("arm_l", -1.1, 0, -.3)
                .set("fore_l", -.1, 0, 0)
                .feet(RIGHT.move(2.5f, 0, -3), LEFT.move(-2.5f, 0, 4));
        if (k < drop()) {
            float high = 1 - (k + 1f) / drop();
            Stance s = crouch.copy();
            float up = 95 * (1 - (1 - high) * (1 - high));
            s.y += up;
            s.set("arm_r", -2.4, 0, .5).set("arm_l", -2.2, 0, -.8).set("spine", 0, 0, 0);
            return s.feet(s.right.move(0, up, 0), s.left.move(0, up, 0));
        }
        if (k < 14) return crouch;
        if (k < 20) return crouch.towards(roar(t), soft((k - 14) / 6f));
        if (k < 31) return roar(t);
        return roar(t).towards(rest, soft((k - 31) / (float) (ENTRANCE - 31)));
    }

    /** Chest out, arms wide, the whole head thrown into the roar. */
    private static Stance roar(int t) {
        double shake = .04 * Math.sin(t * 1.9);
        return ready().hips(0, .4, -1.5)
                .set("spine", -.2, 0, 0)
                .set("chest", -.3 + shake, 0, 0)
                .set("head", -.35, shake * 2, 0)
                .set("jaw", .85 + shake, 0, 0)
                .both("ear", 0, .9, .4)
                .set("arm_r", -.3, 0, 1.15 + shake)
                .set("fore_r", -.7, 0, .15)
                .set("axe", -.2, 0, 0)
                .set("arm_l", -.3, 0, -1.15 - shake)
                .set("fore_l", -.9, 0, -.15)
                .feet(RIGHT.move(2, 0, -2), LEFT.move(-2, 0, 2));
    }

    /** Between the phases: he folds up shuddering while the fire gathers, then bursts open with a roar. */
    @Override
    Stance rage(int k, Stance rest) {
        double shake = .06 * Math.sin(k * 2.6) * Math.min(1, k / 8.0);
        Stance folded = ready().hips(0, -6.5, 0)
                .set("spine", .45, shake, 0)
                .set("chest", .65, -shake, shake)
                .set("head", .5, shake, 0)
                .set("jaw", .05, 0, 0)
                .both("ear", 0, 0, -.4)
                .set("arm_r", -1, 0, -.25)
                .set("fore_r", -1.5, 0, -.3)
                .set("arm_l", -1, 0, .25)
                .set("fore_l", -1.7, 0, .4);
        if (k < 7) return rest.towards(folded, soft(k / 7f));
        if (k < BURST - 2) return folded;
        if (k < BURST + 2) return folded.towards(roar(k), soft((k - BURST + 2) / 4f));
        if (k < RAGE - 8) return roar(k);
        return roar(k).towards(rest, soft((k - RAGE + 8) / 8f));
    }

    /** His knees give in, he sways, holds on to the axe and falls on his face. */
    @Override
    Stance fall(int k) {
        Stance knees = ready().hips(0, -10.5, 1)
                .set("spine", .1, .1, 0)
                .set("chest", .15, .1, .12)
                .set("head", -.6, .2, .25)
                .set("jaw", .6, 0, 0)
                .both("ear", 0, .2, -.4)
                .set("arm_r", -.2, 0, .3)
                .set("fore_r", -.3, 0, 0)
                .set("axe", 1.1, 0, 0)
                .set("arm_l", .1, 0, -.4)
                .set("fore_l", -.2, 0, 0)
                .feet(
                        RIGHT.move(1, -.6f, -9).pitched(1.3f),
                        LEFT.move(-1, -.6f, -8).pitched(1.3f));
        Stance flat = knees.copy()
                .hips(0, -12, 3)
                .set("hips", 1.25, 0, .06)
                .set("spine", .12, 0, 0)
                .set("chest", .05, 0, 0)
                .set("head", -.35, .5, .2)
                .set("arm_r", -1.9, 0, .7)
                .set("arm_l", -2.3, 0, -.6)
                .set("cape", .1, 0, 0)
                .feet(RIGHT.move(1, 0, -14).pitched(1.5f), LEFT.move(-1, 0, -13).pitched(1.5f));
        Stance start = roar(0).set("head", -.7, .3, .2).set("jaw", .9, 0, 0);
        if (k < 3) return ready().towards(start, soft(k / 3f));
        if (k < 10) return start.towards(knees, soft((k - 3) / 7f));
        if (k < 15) return knees;
        float f = Math.min(1, (k - 15f) / (FALL - 15));
        return knees.towards(flat, f * f);
    }

    // ---------------------------------------------------------------- loose parts

    @Override
    void loose(Stance s) {
        stride(.18);

        // The cape hangs straight down however far he leans, and lags behind every move.
        float lean = s.angles("spine")[0] + s.angles("chest")[0] + s.angles("hips")[0];
        float moved = lean - lastLean;
        lastLean = lean;
        float hang = -Math.clamp(lean, -.3f, 1.2f) * .8f + (float) (pace * 3.2);
        capeSpeed = (capeSpeed + (hang - cape) * .10f + moved * .25f) * .80f;
        // It lies on his back at most, never goes through it.
        float back = -.08f - .6f * Math.max(0, s.angles("chest")[0]);
        cape = Math.clamp(cape + capeSpeed, back, Math.max(back, Math.min(.9f, 1 - lean)));
        float side = .06f * (float) Math.sin(phase * 2 * Math.PI) * (float) stepping;
        s.set("cape", cape, 0, side).set("cape2", Math.clamp(capeSpeed * 2.2f, -.5f, .5f) + .06, 0, side);
        float belly = s.angles("spine")[0] + s.angles("hips")[0];
        s.add("cloth", -Math.max(-.2f, s.angles("hips")[0]) + .1f * belly, 0, 0);

        earSpeed = (earSpeed - ears * .22f - moved * .5f) * .78f;
        ears += earSpeed;
        s.add("ear_r", 0, 0, ears).add("ear_l", 0, 0, -ears);

        // A hit throws the chest back; a spring brings it home.
        spring();
        s.add("chest", -jolt, twist, 0).add("head", -jolt * 1.3, twist * .6, 0).add("jaw", jolt * 1.5, 0, 0);
        s.z -= jolt * 5;
    }
}
