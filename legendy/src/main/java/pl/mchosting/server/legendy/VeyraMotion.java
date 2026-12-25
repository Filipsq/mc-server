package pl.mchosting.server.legendy;

import org.joml.Vector3d;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.VeyraFight.Act;
import pl.mchosting.server.legendy.VeyraFight.Lane;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;
import pl.mchosting.server.legendy.rig.Stance.Foot;

/**
 * How Veyra moves: on the rim of her summit she stands on the hands of her wings and leans over it as far as a wing or
 * her beak has to reach; in between she flies. The {@link VeyraFight} says what she does and when.
 *
 * <p>Where she sits, everything is counted from the rim, z the way she looks. In the air the middle of her body is the
 * middle of everything, and that is how every stance ends up ({@link #seated}).
 */
final class VeyraMotion extends DuelMotion<Act> {
    /** Where her head lies when she is stunned, seen from her place on the rim, and how it is turned. */
    static final double LIES_X = -1.4, LIES_Z = 7.4, LIES_YAW = -.24;
    /** Ticks of her end, and when the lightning strikes her and she falls. */
    static final int END = 92, STRUCK = 26;
    /** How far from the middle and how high she circles. */
    private static final double CIRCLE = 30, HEIGHT = 11;

    /** Height of the wrist over the floor, and of the joint of the head when the beak lies on it. */
    private static final float WRIST = 5, LYING = 6.4f;
    /** How far a wing and the neck reach, in units, and from the joint of the head to the tip of the beak. */
    private static final float ARM = 43, NECK = 49, BEAK = 23;
    /** The middle of her body while she sits, seen from the rim. */
    private static final float BODY_Y = 20, BODY_Z = -16;

    private final VeyraFight fight;
    private final double units;

    /** The stretch of her way through the air she is on, and the tick of the act in which it began. */
    private Curve curve;

    private int began;
    /** How fast she flies, in blocks a tick. */
    private final Vector3d speed = new Vector3d();

    private double wings;
    /** True in the tick her wings beat down. */
    private boolean beat;

    VeyraMotion(Rig rig, VeyraFight fight) {
        super(rig, fight, 0, END);
        this.fight = fight;
        units = 16 / rig.scale();
        yaw = fight.perch + Math.PI;
    }

    boolean beats() {
        return beat;
    }

    // ---------------------------------------------------------------- her way through the air

    /** A curve from one spot, passed at a speed, to another one. */
    private record Curve(Vector3d from, Vector3d fast, Vector3d to, Vector3d slow, int ticks) {
        Vector3d at(double t) {
            double k = Math.clamp(t / ticks, 0, 1), k2 = k * k, k3 = k2 * k;
            return new Vector3d(from)
                    .mul(2 * k3 - 3 * k2 + 1)
                    .add(new Vector3d(fast).mul((k3 - 2 * k2 + k) * ticks))
                    .add(new Vector3d(to).mul(3 * k2 - 2 * k3))
                    .add(new Vector3d(slow).mul((k3 - k2) * ticks));
        }
    }

    private void flies(int t, Vector3d to, Vector3d slow, int ticks) {
        curve = new Curve(new Vector3d(x, y, z), new Vector3d(speed), to, slow, ticks);
        began = t;
    }

    private void moves(Vector3d to) {
        speed.set(to).sub(x, y, z);
        x = to.x;
        y = to.y;
        z = to.z;
    }

    /** A spot beside or behind a place on the rim: so far ahead of the rim and so high over the floor, in blocks. */
    private static Vector3d over(double perch, double aside, double high, double ahead) {
        return new Vector3d(VeyraFight.east(perch, aside, ahead), high, VeyraFight.south(perch, aside, ahead));
    }

    /** A spot on her circle round the island, and the way she flies there. */
    private static Vector3d circle(double angle, double wide, double high) {
        return new Vector3d(wide * Math.sin(angle), high, wide * Math.cos(angle));
    }

    private static Vector3d along(double angle, int way, double fast) {
        return new Vector3d(way * fast * Math.cos(angle), 0, -way * fast * Math.sin(angle));
    }

    /** Where the middle of her body is while she sits. */
    private Vector3d seat(double perch) {
        return over(perch, 0, BODY_Y / units, BODY_Z / units);
    }

    private void sits(double perch) {
        at = perch;
        moves(seat(perch));
        speed.zero();
        yaw = perch + Math.PI;
        pitch = roll = 0;
    }

    /** Where on the rim she sat last. */
    private double at = Math.PI;

    /** Turns to where she wants to look, no faster than she can, and leans into the turn. */
    private void faces(double want, double most, double nose, double leans) {
        double turn = Math.clamp(Math.IEEEremainder(want - yaw, 2 * Math.PI), -most, most);
        yaw += turn;
        roll += (Math.clamp(-turn * leans, -.95, .95) - roll) * .22;
        pitch += (nose - pitch) * .25;
    }

    /** Looks where she flies. */
    private void follows(double most, double leans) {
        double flat = Math.hypot(speed.x, speed.z);
        double want = flat < .05 ? yaw : Math.atan2(speed.x, speed.z);
        faces(want, most, -Math.atan2(speed.y, Math.max(flat, .6)) * .8, leans);
    }

    // ---------------------------------------------------------------- how she holds herself on the rim

    private Foot rest(int side) {
        return new Foot(side * 19, WRIST, 8, 0, side * .12f);
    }

    private Stance ready(int t) {
        double breath = Math.sin(t * .07), slow = Math.sin(t * .031);
        Stance s = new Stance(new Foot(9, 2.5f, -8, .3f, .1f), new Foot(-9, 2.5f, -8, .3f, -.1f))
                .foreFeet(rest(1), rest(-1))
                .elbows(.6, .15, -.85)
                .free("head");
        s.arms = true;
        s.hips(0, 13 + .6 * breath, -30)
                .set("hips", -.34, 0, 0)
                .set("chest", .10 + .02 * breath, 0, 0)
                .set("neck1", -1.05, 0, 0)
                .set("neck2", -.45, 0, 0)
                .set("neck3", .15, 0, 0)
                .set("neck4", .65, 0, 0)
                .set("neck5", .7, 0, 0)
                .set("neck6", .45, 0, 0)
                .set("jaw", .06 + .04 * breath, 0, 0)
                .set("crest", -.75 + .05 * slow, 0, 0)
                .both("antler", -.42, 0, -.2)
                .both("quill", 1.95, 0, 0)
                .both("tip", .15, 0, 0)
                .set("tail1", -.45, .1 * slow, 0)
                .set("tail2", .05, .16 * Math.sin(t * .031 - .7), 0)
                .set("tail3", .25, .2 * Math.sin(t * .031 - 1.4), 0)
                .set("fan", .25, .1 * Math.sin(t * .031 - 1.8), 0);
        return s;
    }

    private static Stance head(Stance s, double x, double y, double z, double pitch, double yaw, double roll) {
        return s.reach(x, y, z).set("head", pitch, yaw, roll);
    }

    private double asides(double x, double z) {
        return VeyraFight.aside(fight.perch, x, z);
    }

    private double aheads(double x, double z) {
        return VeyraFight.ahead(fight.perch, x, z);
    }

    /** Watching: the head hangs high over the summit and follows whoever she has chosen. */
    private Stance watching(int t) {
        Stance s = ready(t);
        double breath = Math.sin(t * .07), slow = Math.sin(t * .031), sway = Math.sin(t * .047);
        double lx = asides(lookX, lookZ), lz = aheads(lookX, lookZ);
        double hx = Math.clamp(lx * .42, -7, 7) + .5 * sway, hz = 5.2 + .35 * slow, hy = 8.4 + .25 * breath + .3 * slow;
        double turn = Math.clamp(Math.atan2(lx - hx, Math.max(3, lz - 3)), -1.1, 1.1) * .85;
        head(s, hx * units, hy * units, hz * units, .50 + .03 * breath, turn, .05 * sway);
        s.x = (float) (hx * .16 * units);
        return s;
    }

    /** Everything a stance says is seen from the rim; from now on it is seen from the middle of her body. */
    private static Stance seated(Stance s) {
        return shifted(s, -BODY_Y, -BODY_Z);
    }

    private static Stance shifted(Stance s, float up, float ahead) {
        s.move(0, up, ahead)
                .feet(s.right.move(0, up, ahead), s.left.move(0, up, ahead))
                .foreFeet(s.foreRight.move(0, up, ahead), s.foreLeft.move(0, up, ahead));
        s.reach.add(0, up, ahead);
        return s;
    }

    /** Leans the body until a limb reaches a spot; whatever is in reach already is left where it is. */
    private static void lean(Stance s, Vector3f from, double gx, double gy, double gz, double reach, double share) {
        Vector3f way = new Vector3f((float) gx, (float) gy, (float) gz).sub(from);
        float far = way.length();
        if (far <= reach) return;
        way.mul((float) ((1 - reach / far) * share));
        s.move(way.x, way.y * .5f, way.z);
    }

    private static Vector3f shoulder(int side) {
        return new Vector3f(side * 8.5f, 29, -5);
    }

    private static Vector3f nape() {
        return new Vector3f(0, 31, 3);
    }

    // ---------------------------------------------------------------- blows

    private Stance pecking(int t) {
        int impact = fight.impact(), aimed = fight.aimed, open = fight.open();
        boolean last = fight.pecked >= fight.pecks - 1;
        double gx = asides(fight.goalX(), fight.goalZ()) * units, gz = aheads(fight.goalX(), fight.goalZ()) * units;
        double turn = Math.clamp(Math.atan2(gx, gz - 4), -1.2, 1.2), steep = last ? .78 : .62;
        Stance s = watching(t);
        Vector3f calm = new Vector3f(s.reach);
        float[] looks = s.angles("head").clone();
        float flat = (float) (BEAK * Math.cos(steep));
        Vector3f down =
                new Vector3f((float) (gx - flat * Math.sin(turn)), (float) (BEAK * Math.sin(steep) + 1.5), (float)
                        (gz - flat * Math.cos(turn)));
        // Before a blow the head draws back over the spot like a snake's.
        Vector3f high = new Vector3f(down).lerp(new Vector3f(0, 34, 12), .55f).add(0, last ? 14 : 8, 0);
        int fast = 5;
        float a, jaw;
        Vector3f to = down;
        if (t < impact - fast && pecks != null) {
            // The last blow of this row still sticks for a moment before she draws back for the next one.
            float k = soft((t - aimed - 2) / (double) (impact - fast - aimed - 2));
            s.reach.set(pecks).lerp(high, k);
            s.reach.y += 6 * (float) Math.sin(k * Math.PI);
            s.set("head", mix(pecked[0], .35, k), mix(pecked[1], turn, k), .03 * Math.sin(t * 1.9) * k);
            jaw = .06f + (last ? .6f : .35f) * k;
            a = 1 - 1.1f * k;
            to = pecks;
        } else if (t < impact - fast) {
            float k = soft((t - aimed) / (double) (impact - fast - aimed));
            s.reach.set(calm).lerp(high, k);
            s.reach.y += 6 * (float) Math.sin(k * Math.PI);
            s.set("head", mix(looks[0], .35, k), mix(looks[1], turn, k), .03 * Math.sin(t * 1.9) * k);
            jaw = .1f + (last ? .55f : .3f) * k;
            a = -.1f * k;
        } else if (t < impact) {
            float k = drop((t - impact + fast) / (double) fast);
            s.reach.set(high).lerp(down, k);
            s.set("head", mix(.35, steep, k), turn, 0);
            jaw = .4f - .34f * k;
            a = -.1f + 1.1f * k;
        } else {
            double stuck = t - impact;
            float free = soft((stuck - open) / 15);
            float tug =
                    soft((stuck - open * .35) / (open * .5)) * (float) Math.max(0, Math.sin(stuck * .7)) * (1 - free);
            float bounce = (float) (Math.exp(-stuck * .35) * Math.sin(stuck * 1.2));
            s.reach.set(down).add(0, 1.6f * tug + bounce, -2 * tug).lerp(calm, free);
            s.reach.y += 10 * (float) Math.sin(free * Math.PI);
            s.set("head", mix(steep - .1 * tug, looks[0], free), mix(turn, looks[1], free), .1 * tug);
            jaw = .06f + .12f * tug;
            a = 1 - free;
        }
        if (t == impact - 1 || t == impact) {
            pecks = new Vector3f(down);
            pecked = new double[] {steep, turn};
        }
        s.set("jaw", jaw, 0, 0).set("crest", -.15, 0, 0);
        lean(s, nape(), to.x, to.y, to.z, NECK, Math.max(0, a));
        if (a > 0) {
            // The neck lies stretched out over the floor.
            s.set("neck1", mix(-1.05, -.25, a), 0, 0)
                    .set("neck2", mix(-.45, .1, a), 0, 0)
                    .set("neck3", mix(.15, .25, a), 0, 0)
                    .set("neck4", mix(.65, .25, a), 0, 0)
                    .set("neck5", mix(.7, .15, a), 0, 0)
                    .set("neck6", mix(.45, .1, a), 0, 0)
                    .add("chest", .16 * a, .22 * turn * a, 0);
            s.move(0, -3 * a, 0);
        } else {
            s.add("chest", .4 * a, 0, 0);
            s.move(0, 0, 18 * a);
        }
        return s;
    }

    /** Where the last peck of this row has struck, or null, and how her head was turned. */
    private Vector3f pecks;

    private double[] pecked = new double[2];

    private Stance slamming(int t) {
        int side = fight.side(), impact = fight.impact(), open = fight.open(), fast = 6;
        double gx = asides(fight.goalX(), fight.goalZ()) * units, gz = aheads(fight.goalX(), fight.goalZ()) * units;
        Stance s = watching(t);
        Foot rest = rest(side);
        // Raised, the wing is a wall of feathers beside her head.
        Foot high = new Foot(side * 41, 47, 0, -.9f, side * .5f);
        Foot down = new Foot((float) gx, WRIST - 1.5f, (float) gz, .1f, (float) fight.lean);
        double stuck = t - impact, back = Math.clamp((stuck - open) / 16, 0, 1);
        Foot foot;
        float a, spread, hangs = 0;
        if (t < impact - fast) {
            float k = soft(t / (impact - fast - 5.0));
            foot = rest.towards(high, k).move(side * 8 * (float) Math.sin(k * Math.PI), 0, 0);
            if (k >= 1) foot = foot.move(0, .8f * (float) Math.sin(t * 1.3), 0);
            a = -.25f * k;
            hangs = k;
            spread = soft((t - 5) / 14.0);
        } else if (t < impact) {
            float k = drop((t - impact + fast) / (double) fast);
            foot = high.towards(down, k)
                    .move(0, 16 * (float) Math.sin(k * Math.PI), 10 * (float) Math.sin(k * Math.PI));
            a = -.25f + 1.25f * k;
            spread = 1;
            hangs = 1 - k;
        } else {
            float tug = soft((stuck - open * .4) / (open * .5)) * (float) Math.max(0, Math.sin(stuck * .8));
            if (stuck >= open) tug = 0;
            foot = down.move(0, tug * 1.4f, -tug * 1.2f)
                    .pitched(-.12f * tug)
                    .towards(rest, soft(back))
                    .move(0, 14 * (float) Math.sin(back * Math.PI), 0);
            a = 1 - soft(back);
            spread = a;
        }
        s.foreFeet(side > 0 ? foot : rest(1), side > 0 ? rest(-1) : foot);
        // The feathers hang from the raised wing and lie flat on the floor when it is down: that is where the elbow
        // points.
        s.elbows(
                mix(mix(.6, 1, spread), .1, hangs),
                mix(mix(.15, .25, spread), -.9, hangs),
                mix(mix(-.85, -.05, spread), -.35, hangs));
        String end = side > 0 ? "_r" : "_l";
        double flat = spread * (1 - hangs);
        s.set("quill" + end, mix(1.95, -.05, spread), 0, side * (.1 * spread + .38 * flat));
        s.set("tip" + end, mix(.15, .1, spread), 0, side * .1 * spread);
        s.move(0, -9 * Math.max(0, a), 0);
        lean(s, shoulder(side).add(0, -9 * Math.max(0, a), 0), foot.x(), foot.y(), foot.z(), ARM, 1);
        s.add("chest", .12 * a, side * -.10 * a, -side * .18 * a).add("hips", 0, 0, side * .08 * a);
        float low = Math.max(0, a);
        s.reach.lerp(
                new Vector3f((float) (-side * 3.4 * units), (float) (7.4 * units), (float) (6.4 * units)), low * .8f);
        s.add("head", .08 * low, side * .22 * low, .12 * side * low);
        s.add("jaw", .4 * Math.abs(a) * (t < impact + 14 ? 1 : .4), 0, 0)
                .set("crest", mix(-.75, -.05, Math.abs(a)), 0, 0);
        return s;
    }

    /** She rears up on her hind legs with her wings wide open; {@code spread} from 0 to 1. */
    private Stance rearing(int t, double spread) {
        Stance s = watching(t), open = watching(t);
        double shake = .03 * Math.sin(t * 1.9);
        open.move(0, 6, 3).set("hips", -.72, 0, 0).set("chest", -.05, 0, 0);
        open.foreFeet(new Foot(45, 50, 2, -.3f, .7f), new Foot(-45, 50, 2, -.3f, -.7f))
                .elbows(.05, -.85, -.5);
        open.both("quill", -.12, 0, .12 + shake).both("tip", .1, 0, .1 + shake);
        open.reach.add(0, 8, -2);
        return s.towards(open, (float) spread);
    }

    private Stance flinging(int t) {
        int flings = VeyraFight.FLINGS;
        double up = soft((t - 1) / 12.0), swing = drop((t - flings + 5) / 6.0), back = soft((t - flings - 5) / 12.0);
        Stance s = rearing(t, up);
        s.set("jaw", .1 + .6 * up, 0, 0).set("crest", -.75 + .75 * up, 0, 0);
        if (swing > 0) {
            // Both wings sweep forward and the feathers come out of them.
            Stance swept = rearing(t, 1);
            swept.foreFeet(new Foot(27, 26, 32, .4f, 0), new Foot(-27, 26, 32, .4f, 0));
            swept.both("quill", .1, 0, -.35).both("tip", .1, 0, -.3).set("hips", -.45, 0, 0);
            swept.set("jaw", .7, 0, 0).set("crest", 0, 0, 0);
            s = s.towards(swept, (float) swing);
        }
        if (back <= 0) return s;
        double rest = soft((t - fight.length() + 14) / 14.0);
        Stance calm = watching(t);
        // She crouches and waits for the lightning.
        calm.move(0, -3 * (1 - rest), 0).set("crest", mix(-.1, -.75, rest), 0, 0);
        calm.set("jaw", mix(.4, .06, rest) + .05 * Math.sin(t * 1.7), 0, 0);
        return s.towards(calm, (float) back);
    }

    /** Neck stretched up, beak wide open, wings wide. */
    private Stance roaring(int t, double share) {
        double shake = .035 * Math.sin(t * 1.9);
        Stance s = rearing(t, share);
        s.reach.lerp(new Vector3f(0, (float) (14 * units), (float) (5.5 * units)), (float) share);
        float[] calm = s.angles("head").clone();
        s.set("head", mix(calm[0], -.35 + shake, share), mix(calm[1], shake * 2, share), mix(calm[2], shake, share));
        return s.set("jaw", mix(.1, .95 + shake, share), 0, 0).set("crest", mix(-.75, .1, share), 0, 0);
    }

    /** She has come down hard: the wings sink, the head hangs low where everybody reaches it. */
    private Stance crashed(int t, int open) {
        double back = soft((t - open) / 14.0), pant = Math.sin(t * .24), hit = Math.exp(-t * .22) * Math.cos(t * .5);
        Stance s = watching(t), low = ready(t);
        low.move(0, -6 - 4 * hit, 4);
        head(low, 1.2 * units, 9.5 + .6 * pant + 3 * Math.max(0, hit), 24, .30 + .05 * pant, .12, -.12);
        low.set("neck1", -.55, 0, 0)
                .set("neck2", .1, 0, 0)
                .set("neck3", .4, 0, 0)
                .set("neck4", .3, 0, 0);
        low.set("neck5", .1, 0, 0)
                .set("neck6", 0, 0, 0)
                .set("jaw", .28 + .1 * pant, 0, 0)
                .set("crest", -1.1, 0, 0);
        low.foreFeet(rest(1).move(5, 0, 4), rest(-1).move(-5, 0, 4));
        double droop = 1 - .8 * soft((t - 6) / 26.0);
        low.both("quill", mix(1.95, .5, droop), 0, .1 * droop).both("tip", .2, 0, 0);
        if (t < 4) low = shifted(alights(t, 1), BODY_Y, BODY_Z).towards(low, drop((t + 1) / 4.0));
        return low.towards(s, (float) back);
    }

    /** The head lies on the floor and the wings are spread as they fell. */
    private Stance lying(int t) {
        double pant = Math.sin(t * .30);
        Stance s = ready(t);
        head(s, LIES_X * units, LYING + .5 * pant, LIES_Z * units, .04, LIES_YAW, .18);
        s.set("neck1", -.35, 0, 0)
                .set("neck2", .35, 0, 0)
                .set("neck3", .4, 0, 0)
                .set("neck4", .15, 0, 0)
                .set("neck5", -.15, 0, 0)
                .set("neck6", -.2, 0, 0)
                .set("jaw", .26 + .06 * pant, 0, 0)
                .set("crest", -1.25, 0, 0)
                .add("chest", .16, .06, .05);
        s.move(0, -8, 6);
        s.elbows(.8, .5, -.6).both("quill", 1.0 + .03 * pant, 0, -.05).both("tip", .35, 0, -.05);
        return s.foreFeet(rest(1).move(9, -.8f, 5), rest(-1).move(-8, -.8f, 8));
    }

    private Stance stunned(int t) {
        Stance rest = watching(t), s = lying(t);
        if (t < 9) return rest.towards(s, drop(t / 9.0));
        return s.towards(rest, soft((t - fight.length() + 14) / 14.0));
    }

    // ---------------------------------------------------------------- in the air

    /**
     * Level in the air: the neck ahead, the legs behind her. Everything is seen from the middle of her body.
     *
     * @param power how wide her wings beat, 0 for a glide
     * @param fast how much of a beat they do in a tick
     */
    private Stance air(double power, double fast) {
        double before = wings;
        wings += fast;
        beat = Math.floor((wings - 1.2) / (2 * Math.PI)) > Math.floor((before - 1.2) / (2 * Math.PI));
        double sin = Math.sin(wings), cos = Math.cos(wings);
        Stance s = new Stance(new Foot(7, -7, -45, 1.1f, 0), new Foot(-7, -7, -45, 1.1f, 0));
        s.arms = true;
        s.free("head").elbows(0, .12, -1);
        // Drawn in on the way up, stretched on the way down.
        double lift = .13 + .62 * power * sin, wide = 42.5 - 7 * power * Math.max(0, cos), sweep = -3 - 4 * power * cos;
        float px = (float) (8.5 + wide * Math.cos(lift)), py = (float) (6 + wide * Math.sin(lift));
        s.foreFeet(
                new Foot(px, py, (float) (12 + sweep), .9f, .4f), new Foot(-px, py, (float) (12 + sweep), .9f, -.4f));
        double lag = -.42 * power * cos + .06;
        s.both("quill", .10 + .22 * power * Math.max(0, cos), 0, lag).both("tip", .14, 0, lag * .8 + .05);
        s.hips(0, -1 - 2.4 * power * sin, -14)
                .set("hips", -.02, 0, 0)
                .set("chest", -.02, 0, 0)
                .set("neck1", -.35, 0, 0)
                .set("neck2", -.05, 0, 0)
                .set("neck3", .12, 0, 0)
                .set("neck4", .14, 0, 0)
                .set("neck5", .1, 0, 0)
                .set("neck6", .05, 0, 0)
                .set("jaw", .12, 0, 0)
                .set("crest", -1.1, 0, 0)
                .both("antler", -.7, 0, -.14)
                .set("tail1", .05 + .07 * power * cos, 0, 0)
                .set("tail2", .09 * power * Math.cos(wings - .8), 0, 0)
                .set("tail3", .11 * power * Math.cos(wings - 1.6), 0, 0)
                .set("fan", .1 * power * Math.cos(wings - 2.2), 0, 0);
        return head(s, 0, 8 - 1.8 * power * sin, 66, .16, 0, 0);
    }

    /** Upright before the summit, held by the beat of her wings. */
    private Stance hovering(double power, double fast) {
        Stance s = air(power, fast);
        s.elbows(0, -.7, -.7).feet(new Foot(9, -26, -14, .5f, .1f), new Foot(-9, -26, -14, .5f, -.1f));
        s.set("neck1", -.1, 0, 0).set("neck2", .3, 0, 0).set("neck3", .35, 0, 0).set("neck4", .3, 0, 0);
        s.set("tail1", -.25, 0, 0)
                .set("tail2", -.15, 0, 0)
                .set("tail3", .1, 0, 0)
                .set("crest", 0, 0, 0);
        return head(s, 0, 12, 50, .75, 0, 0).set("jaw", .5, 0, 0);
    }

    /** The last moment before she sits: claws ahead, wings like sails. */
    private Stance alights(int t, double near) {
        Stance s = rearing(t, 1);
        double open = 1 - near;
        s.foreFeet(
                rest(1).move((float) (24 * open), (float) (34 * open), (float) (-2 * open))
                        .pitched((float) (-.6 * open)),
                rest(-1).move((float) (-24 * open), (float) (34 * open), (float) (-2 * open))
                        .pitched((float) (-.6 * open)));
        s.both("quill", mix(1.2, -.1, open), 0, .3 * open).set("hips", mix(-.4, -.8, open), 0, 0);
        s.feet(s.right.move(0, (float) (10 * open), 0), s.left.move(0, (float) (10 * open), 0));
        return seated(s.set("crest", 0, 0, 0).set("jaw", .8, 0, 0));
    }

    /** Jumps off the rim and gets on her circle, flies round the island and comes down on another side of it. */
    private Stance diving(int t) {
        int up = VeyraFight.CROUCHES, out = 22, in = VeyraFight.SETS_OUT - out, impact = fight.impact();
        if (t >= impact) {
            return sitting(crashed(t - impact, fight.open()));
        }
        if (t < up) return crouching(t, up);
        double from = fight.left + fight.way * .75;
        if (t == up) flies(t, circle(from, CIRCLE, HEIGHT), along(from, fight.way, CIRCLE * VeyraFight.TURNS), out);
        if (t < up + out) {
            moves(curve.at(t - began + 1));
            follows(.17, 6);
            return takesOff(t - up);
        }
        if (t < impact - in) {
            double angle = from + fight.way * (t - up - out + 1) * VeyraFight.TURNS;
            moves(circle(angle, CIRCLE, HEIGHT + 1.5 * Math.sin(t * .12)));
            follows(.17, 8);
            return air(.55 + .3 * Math.sin(t * .09), .34);
        }
        return comesDown(t, impact, in);
    }

    /** The last stretch: from wherever she is down onto the rim. */
    private Stance comesDown(int t, int lands, int ticks) {
        if (t == lands - ticks || curve == null) {
            Vector3d ahead = over(fight.perch, 0, 0, 1).sub(over(fight.perch, 0, 0, 0));
            flies(t, seat(fight.perch), ahead.mul(1.0).add(0, -1.2, 0), ticks);
            cuts(t);
        }
        moves(curve.at(t - began + 1));
        int left = lands - t;
        double near = 1 - left / 11.0;
        if (left > 11) follows(.17, 6);
        else {
            // From here on she only turns to the middle, and is level when she touches the rim.
            yaw += Math.IEEEremainder(fight.perch + Math.PI - yaw, 2 * Math.PI) / left;
            pitch -= pitch / left;
            roll -= roll / left;
        }
        Stance s = grows(t, air(.9, .38));
        return near <= 0 ? s : s.towards(alights(t, drop(near)), soft(near * 1.4));
    }

    private Stance crouching(int t, int ticks) {
        sits(fight.leaves());
        double low = soft(t / (double) ticks);
        Stance s = watching(t);
        s.move(0, -7 * low, -2 * low).add("chest", .15 * low, 0, 0).set("crest", mix(-.75, 0, low), 0, 0);
        s.both("quill", mix(1.95, 1.4, low), 0, 0);
        if (t < ticks - 1) return seated(s);
        // The last moment before the leap: this is where the way through the air begins.
        wings = Math.PI * .45;
        speed.set(.25 * Math.sin(at), .75, .25 * Math.cos(at));
        leaves = seated(s);
        cut = -99;
        return leaves;
    }

    /** How she held herself when the movement under way began, and the tick of the act in which it did. */
    private Stance leaves;

    private int cut;

    /** Another movement begins within an act. */
    private void cuts(int t) {
        leaves = shown;
        cut = t;
    }

    /** It grows out of the last one. */
    private Stance grows(int t, Stance s) {
        return leaves == null || t - cut >= 9 ? s : leaves.towards(s, soft((t - cut + 1) / 9.0));
    }

    /** The first ticks in the air: she throws herself up with her wings raised high, and then they beat. */
    private Stance takesOff(int t) {
        if (t >= 18) return air(1, .40);
        Stance push = seated(rearing(t, 1));
        push.move(0, -3, 0);
        if (t < 7) return leaves.towards(push, soft((t + 1) / 7.0));
        return push.towards(air(1, .40), soft((t - 6) / 12.0));
    }

    private Stance storming(int t) {
        int up = VeyraFight.CROUCHES, blows = VeyraFight.BLOWS;
        if (fight.lands >= 0) return t >= fight.lands ? sitting(lying(9)) : comesDown(t, fight.lands, VeyraFight.SINKS);
        if (t < up) return crouching(t, up);
        Vector3d hover = over(fight.perch, 0, 9.5, -8);
        if (t == up) {
            Vector3d in = over(fight.perch, 0, 0, 1).sub(over(fight.perch, 0, 0, 0));
            flies(t, hover, in.mul(.1), blows - up);
        }
        if (t < blows) {
            Vector3d to = curve.at(t - began + 1);
            // Over whoever is in the way.
            double high = Math.sin(Math.PI * (t - up) / (blows - up));
            moves(to.add(0, 9 * high, 0));
            if (t < blows - 16) follows(.2, 6);
            else faces(fight.perch + Math.PI, .24, -.5, 4);
            Stance s = takesOff(t - up);
            return s.towards(hovering(1, 0), soft((t - blows + 12) / 12.0));
        }
        if (fight.gust != null) gust = fight.gust.hit();
        // She draws her wings back and throws the storm at them with one great beat.
        int left = gust - fight.now();
        moves(hover.add(0, .8 * Math.sin(t * .16), 0));
        faces(fight.perch + Math.PI, .2, left < 14 && left > -8 ? -.75 : -.5, 0);
        boolean swings = left <= 16 && left > -9;
        if (swings != swung) cuts(t);
        swung = swings;
        if (!swings) return grows(t, hovering(1, .42));
        double swing = left < 6 ? drop((6 - left) / 6.0) : 0, after = left < 0 ? .16 * Math.sin(-left * .4) : 0;
        // The next beat begins where this one ends.
        wings = Math.PI * 1.5;
        Stance s = hovering(1, 0);
        for (int side = -1; side <= 1; side += 2) {
            // She is upright: behind her back is up, and before her breast is down.
            double wide = side * mix(36, 27, swing), high = mix(32, -16, swing + after), ahead = mix(-6, 34, swing);
            Foot foot = new Foot((float) wide, (float) high, (float) ahead, .4f, side * .4f);
            s.foreFeet(side > 0 ? foot : s.foreRight, side < 0 ? foot : s.foreLeft);
        }
        s.both("quill", mix(.1, -.1, swing), 0, mix(.35, -.5, swing)).set("jaw", .9, 0, 0);
        return grows(t, s);
    }

    /** When the last gust hit or the next one will, and whether her wings throw it now. */
    private int gust = -99;

    private boolean swung;

    private Stance circling(int t) {
        int up = VeyraFight.CROUCHES, out = 30;
        double round = .055, wide = 27, high = 17;
        if (fight.lands >= 0) {
            if (t >= fight.lands) return sitting(lying(9));
            Stance s = comesDown(t, fight.lands, fight.lands - falls);
            // Struck by lightning she tumbles.
            if (fight.struck() && fight.lands - t > 11) {
                roll += .32 * Math.sin(t * .55);
                s = s.towards(limp(t), .8f);
            }
            return s;
        }
        falls = t + 1;
        if (t < up) return crouching(t, up);
        double from = fight.perch + .8;
        if (t == up) flies(t, circle(from, wide, high), along(from, 1, wide * round), out);
        if (t < up + out) {
            moves(curve.at(t - began + 1));
            follows(.17, 6);
            return takesOff(t - up);
        }
        moves(circle(from + (t - up - out + 1) * round, wide, high + 1.5 * Math.sin(t * .07)));
        follows(.17, 8);
        Stance s = air(.45 + .3 * Math.sin(t * .11), .30);
        // She keeps an eye on them.
        return s.set("head", .35, .7, 0);
    }

    /** The tick in which she began to fall. */
    private int falls;

    private Stance limp(int t) {
        Stance s = air(0, .2);
        float x = 34, y = 22 + 5 * (float) Math.sin(t * .8);
        s.foreFeet(new Foot(x, y, 2, .2f, .3f), new Foot(-x, y + 4, -4, .2f, -.3f))
                .both("quill", .3, 0, .5);
        s.set("neck1", .3, .2, 0).set("neck3", .3, -.2, 0).set("jaw", .7, 0, 0);
        return head(s, 8, -6, 50, .7, .4, .4);
    }

    /** Under the clouds, out of them on one side of the island and into them again on the other. */
    private Stance passing(int t) {
        int up = VeyraFight.CROUCHES, away = 20;
        if (fight.lands >= 0) {
            if (t >= fight.lands) return sitting(lying(9));
            int ticks = 32;
            if (t == fight.lands - ticks) {
                moves(over(fight.perch, 0, -30, -17));
                speed.set(0, 2.2, 0);
            }
            if (t >= fight.lands - ticks) return comesDown(t, fight.lands, ticks);
        }
        if (t < up) return crouching(t, up);
        if (t == up) {
            Vector3d back = over(fight.perch, 0, 0, -1).sub(over(fight.perch, 0, 0, 0));
            flies(t, over(fight.perch, 4, -34, -19), back.mul(.6).add(0, -2.4, 0), away);
        }
        if (t < up + away) {
            moves(curve.at(t - began + 1));
            faces(fight.perch + Math.PI / 2, .14, Math.clamp(-speed.y * .6, -.6, 1.1), 5);
            return takesOff(t - up);
        }
        Lane lane = fight.pass();
        double far = lane == null ? 99 : lane.flown(fight.now());
        if (Math.abs(far) > DEEP) {
            // Nobody sees her under the clouds.
            x = z = 0;
            y = -44;
            return air(.6, .34);
        }
        double over = Math.max(0, Math.abs(far) - 21);
        Vector3d to =
                new Vector3d(lane.x() + far * lane.wayX(), 5.6 - .062 * over * over, lane.z() + far * lane.wayZ());
        if (y < -40) {
            x = to.x;
            y = to.y;
            z = to.z;
            yaw = Math.atan2(lane.wayX(), lane.wayZ());
            roll = 0;
            speed.set(lane.wayX(), 0, lane.wayZ()).mul(Lane.FAST);
            pitch = -.9;
        } else moves(to);
        follows(.17, 0);
        Stance s = air(Math.abs(far) < 24 ? .12 : .8, .36);
        s.set("jaw", .85, 0, 0).set("crest", -.6, 0, 0);
        // Her claws hang down before her: it is they that strike.
        double low = soft(1 - Math.max(0, Math.abs(far) - 22) / 14);
        s.feet(
                new Foot(8, (float) mix(-7, -14.5, low), (float) mix(-45, 3, low), (float) mix(1.1, -.25, low), .1f),
                new Foot(-8, (float) mix(-7, -14.5, low), (float) mix(-45, 3, low), (float) mix(1.1, -.25, low), -.1f));
        return head(s, 0, 2, 64, .22, 0, 0);
    }
    /** So far from the middle of the summit she has vanished in the clouds. */
    private static final double DEEP = 47;

    // ---------------------------------------------------------------- the beginning and the end

    /** She shoots up out of the clouds, opens her wings against the sky, comes down on the rim and roars. */
    private Stance entering(int t) {
        int up = 26, hangs = 40, lands = VeyraFight.ALIGHTS;
        if (t >= lands) {
            double roar = soft((t - VeyraFight.ROAR + 8) / 8.0) * (1 - soft((t - VeyraFight.ENTRANCE + 12) / 12.0));
            Stance s = crashed(t - lands, 4);
            return sitting(s.towards(roaring(t, 1), (float) roar));
        }
        double perch = fight.perch;
        if (t < up) {
            double k = t / (double) up, rise = 1 - (1 - k) * (1 - k);
            moves(over(perch, 0, -46 + 70 * rise, -13));
            yaw = perch + Math.PI;
            pitch = -1.25;
            return arrow();
        }
        if (t < hangs) {
            double k = (t - up) / (double) (hangs - up);
            moves(over(perch, 0, 24 + 2 * Math.sin(k * Math.PI), -13));
            faces(perch + Math.PI, .2, -.6, 0);
            wings = Math.PI * .5 + 2.2 * k;
            Stance s = hovering(1, 0);
            s.set("jaw", .8, 0, 0).set("crest", 0, 0, 0);
            return arrow().towards(s, soft((t - up + 1) / 8.0));
        }
        return comesDown(t, lands, lands - hangs);
    }

    /** The wings drawn in along her body. */
    private Stance arrow() {
        return air(0, .02)
                .foreFeet(new Foot(15, 4, -22, .4f, 0), new Foot(-15, 4, -22, .4f, 0))
                .both("quill", .5, 0, 0)
                .set("jaw", .5, 0, 0);
    }

    /** One last time she tries to fly; then the lightning takes her, and the clouds. */
    @Override
    Stance falls(int k) {
        if (k == 0) {
            // Whatever she was at: from here she goes.
            end = new Vector3d(x, y, z);
            flew = fight.airborne();
        }
        if (k < STRUCK) {
            if (flew) {
                moves(new Vector3d(end).add(0, 2 * Math.sin(k * .12), 0));
                faces(yaw, .1, -.4, 0);
                return shown.towards(hovering(1, .5), soft(k / 8.0));
            }
            sits(at);
            Stance cry = seated(roaring(k, 1));
            return shown.towards(cry, soft(k / 9.0));
        }
        double t = k - STRUCK;
        if (t == 0) {
            double out = Math.hypot(x, z) < 6 ? at : Math.atan2(x, z);
            speed.set(.42 * Math.sin(out), .5, .42 * Math.cos(out));
        }
        // Backwards over the rim, and down.
        speed.add(0, -.052, 0);
        x += speed.x;
        y += speed.y;
        z += speed.z;
        yaw += .012;
        roll += (.5 - roll) * .05;
        pitch += (-1.75 - pitch) * .055;
        Stance s = limp(k);
        Stance from = flew ? hovering(1, 0) : seated(roaring(STRUCK, 1));
        return t < 8 ? from.towards(s, soft(t / 8)) : s;
    }

    private Vector3d end = new Vector3d();
    private boolean flew;

    /** On the rim, whatever she did before. */
    private Stance sitting(Stance s) {
        sits(fight.perch);
        return seated(s);
    }

    @Override
    void place(Act act) {
        beat = false;
        if (act != Act.PECK) pecks = null;
    }

    @Override
    Stance hold(Act act, int t) {
        return switch (act) {
            case ENTER -> entering(t);
            case WATCH -> sitting(watching(t));
            case PECK -> sitting(pecking(t));
            case WING -> sitting(slamming(t));
            case QUILLS -> sitting(flinging(t));
            case DIVE -> diving(t);
            case GALE -> storming(t);
            case THUNDER -> circling(t);
            case PASSES -> passing(t);
            case STUN -> sitting(stunned(t));
        };
    }

    @Override
    void shake(Stance s, float jolt) {
        s.add("neck1", -jolt * .5, 0, 0).add("head", -jolt * 1.2, jolt * .6, 0).add("jaw", jolt * 1.4, 0, 0);
    }
}
