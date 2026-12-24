package pl.mchosting.server.legendy;

import java.util.List;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;
import pl.mchosting.server.legendy.rig.Stance.Foot;

/**
 * What the mini bosses of all regions share: two legs that step, a cape, a tail or wings that follow, the leap into
 * the hall and the fall. The three kinds ({@link GateMotion}, {@link HeadsmanMotion}, {@link ChampionMotion}) say how
 * they stand and fight.
 *
 * <p>Weapon and shield ("main" and "off") are placed in front of the chest and the hands follow them, see {@link
 * Stance.Grip}. Every kind has one attack in the rules of the fight and two ways to strike it, which take turns.
 */
abstract class MiniMotion extends BossMotion {
    private static final float ANKLE = 2.2f;

    /** Where the feet stand at rest. */
    protected final Foot right, left;

    private final float tip;
    private int blows;
    private final Sway cape = new Sway(), tail = new Sway();
    private float lean;

    /**
     * @param apart how far each foot stands from the middle
     * @param tip where the weapon ends, on its z axis
     */
    MiniMotion(Rig rig, int now, boolean entrance, float apart, float tip) {
        super(rig, now, entrance);
        right = new Foot(apart, ANKLE, -.6f, 0, .28f);
        left = new Foot(-apart, ANKLE, .8f, 0, -.28f);
        this.tip = tip;
    }

    static MiniMotion of(int kind, Rig rig, int now, boolean entrance) {
        return switch (kind) {
            case 1 -> new GateMotion(rig, now, entrance);
            case 2 -> new HeadsmanMotion(rig, now, entrance);
            default -> new ChampionMotion(rig, now, entrance);
        };
    }

    /** At rest, weapon in hand. */
    abstract Stance ready();

    /** His sign to the players after he lands. */
    abstract Stance salute(int t);

    /** On his knees, when it is over. */
    abstract Stance beaten();

    /** Puts something held in front of the chest: where its handle is and which way it points. */
    protected static Stance held(
            Stance s, String bone, double x, double y, double z, double pitch, double yaw, double roll) {
        return s.shift(bone, x, y, z).set(bone, pitch, yaw, roll);
    }

    /** The second of the two ways to strike. */
    protected boolean second() {
        return blows % 2 == 0;
    }

    @Override
    void attack(int move, int lands) {
        super.attack(move, lands);
        blows++;
    }

    @Override
    int swing(int move) {
        return 4;
    }

    @Override
    float stride() {
        return 11;
    }

    @Override
    float stands() {
        return .6f;
    }

    @Override
    List<String> late() {
        return List.of("head");
    }

    @Override
    Point edge() {
        return new Point("main", new Vector3f(0, -3, tip - 3));
    }

    @Override
    Stance standing(int t) {
        Stance s = ready();
        float breath = (float) Math.sin(t * .11), slow = (float) Math.sin(t * .043);
        s.y += .3f * breath;
        s.add("chest", .03 * breath, .02 * slow, 0).add("head", -.03 * breath, .12 * slow + look, .03 * slow);
        s.add("chest", 0, look * .2, 0);
        s.both("wing", -.1, .2 + .06 * breath, .22 + .05 * breath).both("tip", 0, .3 + .05 * breath, -.55);
        if (stepping < .02) return s;
        float a = (float) stepping;
        double p = phase(t), w = p * 2 * Math.PI;
        s.feet(step(right, p, a, 3.4), step(left, p + .5, a, 3.4));
        float side = (float) Math.sin(w + .4), dip = (float) Math.cos(2 * w - .5);
        s.x += a * side;
        s.y += a * (-.5f - .6f * dip);
        s.add("hips", 0, .12 * a * Math.cos(w), -.045 * a * side)
                .add("chest", .08 * a + .03 * a * dip, -.2 * a * Math.cos(w), .06 * a * side)
                .add("head", -.06 * a, .1 * a * Math.cos(w), -.03 * a * side)
                .add("apron", -.22 * a - .2 * a * Math.sin(2 * w), 0, .06 * a * side);
        return s;
    }

    /** He leaps in from above, the floor stops him, and he greets the players with his weapon. */
    @Override
    Stance entrance(int k, int t) {
        Stance crouch = beaten().feet(right.move(1, 0, -4), left.move(-1, 0, 3));
        if (k < drop()) {
            float high = 1 - (k + 1f) / drop(), up = 80 * (1 - (1 - high) * (1 - high));
            Stance s = ready();
            s.y += up;
            return s.feet(
                    right.move(0, up + 3, -4).pitched(.5f),
                    left.move(0, up + 3, 0).pitched(.4f));
        }
        if (k < 13) return crouch;
        if (k < 19) return crouch.towards(salute(t), soft((k - 13) / 6f));
        if (k < 30) return salute(t);
        return salute(t).towards(standing(t), soft((k - 30) / (float) (ENTRANCE - 30)));
    }

    /** Mini bosses have no second phase. */
    @Override
    Stance rage(int k, Stance rest) {
        return rest;
    }

    @Override
    Stance fall(int k) {
        Stance knees = beaten();
        Stance flat = knees.copy()
                .hips(0, 3.4 - rig.bones().getFirst().joint().y, -4)
                .set("hips", 1.35, 0, .12)
                .set("chest", .12, .1, 0)
                .set("head", -.2, .5, 0)
                .feet(
                        right.move(.6f, 0, -15).pitched(1.3f),
                        left.move(-.6f, 0, -14).pitched(1.3f));
        flat.shift("main", 9, 1, 5).set("main", -.3, .9, 1.5);
        if (flat.gripLeft != null && flat.gripLeft.bone().equals("off"))
            flat.shift("off", -9, 1, 5).set("off", -.3, -.9, -1.5);
        return film(k, key(0, standing(born + ENTRANCE)), key(8, knees), key(12, knees), key(FALL, flat));
    }

    @Override
    void loose(Stance s) {
        stride(2.2);
        spring();
        s.add("chest", -jolt * .8, twist, 0).add("head", -jolt * .6, twist * .6, 0);
        s.z -= jolt * 7;
        // The cape hangs straight down whatever the body does, and is a moment late.
        float bend = s.angles("hips")[0] + s.angles("chest")[0];
        float goal = -Math.clamp(bend, -.4f, 1.2f) + (float) stepping * .3f + Math.abs(bend - lean) * 1.5f;
        lean = bend;
        float swung = cape.pull(Math.clamp(goal, -.9f, .8f), .16f, .74f);
        s.add("cape", Math.max(.06f - Math.max(0, bend) * .3f, swung), twist * .4, 0)
                .add("cape2", .1 + swung * .3, 0, 0);
        float wag = tail.pull((float) Math.sin(now * .09) * .35f - turning * 3 - s.angles("hips")[1], .12f, .8f);
        s.add("tail", -.75 - s.angles("hips")[0], wag, 0).add("tail2", .35, wag * .8, 0);
    }

    @Override
    Stance tick() {
        Stance s = super.tick();
        // The weapon may bite into the floor, not go through it.
        for (int i = 0; i < 20 && sunk(s, "main", tip); i++) s.add("main", -.06, 0, 0);
        if (s.gripLeft != null && s.gripLeft.bone().equals("off"))
            for (int i = 0; i < 20 && sunk(s, "off", offTip()); i++) {
                float[] t = s.angles("off");
                s.shift("off", t[3], t[4] + .5, t[5]);
            }
        return s;
    }

    /** The lowest point of what the left hand holds, on its z axis. */
    abstract float offTip();

    private boolean sunk(Stance s, String bone, float end) {
        Rig.Placed held = rig.solve(s)[rig.index(bone)];
        return held.turn().transform(new Vector3f(0, 0, end)).y + held.at().y < -1.5f;
    }
}
