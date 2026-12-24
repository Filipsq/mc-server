package pl.mchosting.server.legendy;

import org.joml.Vector3f;
import pl.mchosting.server.legendy.WyrmFight.Act;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;
import pl.mchosting.server.legendy.rig.Stance.Foot;

/**
 * Moves Skeld in his lair: he hangs on the edge of the abyss with his front paws on the ice, leans over the arena as far
 * as a paw or his jaws have to reach, and flies when the blizzard blows. The {@link WyrmFight} says what he does and
 * when; every blow lands in the very tick the damage is dealt. Pure logic, no Bukkit.
 */
final class WyrmMotion {
    /** The edge of the abyss: where his place on the arena's z axis is. */
    static final double EDGE = -10;
    /** Where his head lies when he is stunned or dead, on the arena, and how it is turned. */
    static final double LIES_X = -1.2, LIES_Z = -4.4, LIES_YAW = -.22;
    /** Nobody sees farther than this through the blizzard. */
    private static final double SIGHT = 72;
    /** Ticks of his fall into the abyss. */
    static final int FALL = 66;

    /** Height of the ankle over the ice, and of the joint of the head when the jaw lies on it. */
    private static final float ANKLE = 5.6f, LYING = 7.4f;
    /** How far a front leg and the neck reach, in units. */
    private static final float ARM = 42.5f, NECK = 43;
    /** From the joint of the head to the tip of the nose. */
    private static final float SKULL = 23.5f;

    private static final Foot HIND_R = new Foot(13, -44, -60, .5f, .2f), HIND_L = new Foot(-13, -44, -60, .5f, -.2f);

    /** Units to a block. */
    private final double units;

    private final WyrmFight fight;

    private Act act;
    private int since;
    private Stance shown, before;
    private double lookX, lookZ;
    /** Ticks since he died, or -1. */
    private int died = -1;

    private float jolt, joltSpeed;

    /** Where he is besides his place at the edge, in blocks, and the way he faces, for flying. */
    double x, y, z, yaw;

    private double lastX, lastY, lastZ;
    /** True in the tick his wings beat down. */
    private boolean beat;

    WyrmMotion(Rig rig, WyrmFight fight) {
        units = 16 / rig.scale();
        this.fight = fight;
    }

    boolean beats() {
        return beat;
    }

    /** He was hit and jerks. */
    void hurt() {
        joltSpeed += .05f;
    }

    void die() {
        if (died < 0) died = 0;
    }

    boolean dying() {
        return died >= 0;
    }

    /** Whether the abyss has swallowed him. */
    boolean gone() {
        return died >= FALL;
    }

    private double toX(double blocks) {
        return blocks * units;
    }

    private double toZ(double arena) {
        return (arena - EDGE) * units;
    }

    /** From 0 to 1, slow at both ends. */
    private static float soft(double t) {
        float x = (float) Math.clamp(t, 0, 1);
        return x * x * (3 - 2 * x);
    }

    /** From 0 to 1, faster and faster: something heavy comes down. */
    private static float drop(double t) {
        float x = (float) Math.clamp(t, 0, 1);
        return x * x;
    }

    private static double mix(double a, double b, double t) {
        return a + (b - a) * t;
    }

    // ---------------------------------------------------------------- how he holds himself

    private Foot rest(int side) {
        return new Foot((float) (side * toX(6.8)), ANKLE, (float) toZ(-7.3), 0, side * .16f);
    }

    private Stance ready(int t) {
        double breath = Math.sin(t * .07), slow = Math.sin(t * .031);
        Stance s = new Stance(HIND_R, HIND_L).foreFeet(rest(1), rest(-1)).free("head");
        s.arms = true;
        s.hips(0, 5 + .7 * breath, 0)
                .set("hips", -.62, 0, 0)
                .set("chest", .30 + .02 * breath, 0, 0)
                .set("neck1", -.95, 0, 0)
                .set("neck2", -.35, 0, 0)
                .set("neck3", .35, 0, 0)
                .set("neck4", .65, 0, 0)
                .set("neck5", .5, 0, 0)
                .set("jaw", .10 + .05 * breath, 0, 0)
                .set("tail1", .2, .1 * slow, 0)
                .set("tail2", .1, .16 * Math.sin(t * .031 - .7), 0)
                .set("tail3", .1, .2 * Math.sin(t * .031 - 1.4), 0);
        return folded(horned(s), .03 * breath);
    }

    /** The horns grow out to the sides, back and then up. */
    private static Stance horned(Stance s) {
        return s.both("horn", -.35, 2.15, 0).both("horn2", -.75, .35, 0);
    }

    /** Wings half folded, their elbows high over his back. */
    private static Stance folded(Stance s, double more) {
        return s.both("wing", .25, .62, .92 + more).both("wing2", 0, .5, -1.75).both("wing3", 0, .45, -.55);
    }

    private static Stance spread(Stance s, double lift, double curl, double back) {
        return s.both("wing", 0, back, lift).both("wing2", 0, back * .4, -curl).both("wing3", 0, back * .5 + .1, -curl);
    }

    private static Stance flap(Stance s, double beat) {
        return spread(s, .25 + .7 * Math.sin(beat), .2 + .42 * Math.sin(beat + 1.1), .1);
    }

    /** The head held at a spot, in units over the edge, looking along {@code yaw} and down by {@code pitch}. */
    private static Stance head(Stance s, double x, double y, double z, double pitch, double yaw, double roll) {
        return s.reach(x, y, z).set("head", pitch, yaw, roll);
    }

    /** Watching: the head hangs high over the arena and follows whoever he has chosen. */
    private Stance watching(int t) {
        Stance s = ready(t);
        double breath = Math.sin(t * .07), slow = Math.sin(t * .031), sway = Math.sin(t * .047);
        double x = Math.clamp(lookX * .42, -7, 7) + .5 * sway, z = -7.6 + .35 * slow;
        double y = 8.1 + .25 * breath + .3 * slow;
        double yaw = Math.atan2(lookX - x, Math.max(3, lookZ + 9)) * .8;
        head(s, toX(x), toX(y), toZ(z), .52 + .03 * breath, yaw, .05 * sway);
        s.x = (float) toX(x * .16);
        return s;
    }

    /** Leans the body until a paw reaches a spot; whatever is in reach already is left where it is. */
    private static void lean(Stance s, Vector3f shoulder, double gx, double gy, double gz, double reach, double share) {
        Vector3f way = new Vector3f((float) gx, (float) gy, (float) gz).sub(shoulder);
        float far = way.length();
        if (far <= reach) return;
        way.mul((float) ((1 - reach / far) * share));
        s.move(way.x, way.y * .5f, way.z);
    }

    private static Vector3f shoulder(int side) {
        return new Vector3f(side * 12.5f, 11, -17);
    }

    private static Vector3f nape() {
        return new Vector3f(0, 18, -13);
    }

    // ---------------------------------------------------------------- blows

    /** The way of a paw that is lifted, thrown down in tick {@code impact} and stuck for a while. */
    private Foot slam(int side, double gx, double gz, double t, int impact, int open) {
        Foot rest = rest(side);
        double ux = toX(gx), uz = toZ(gz);
        Foot high = new Foot((float) mix(rest.x(), ux, .75), 40, (float) mix(rest.z(), uz, .35), .75f, side * .3f);
        Foot down =
                new Foot((float) ux, ANKLE - 1.4f, (float) uz, 0, (float) Math.atan2(ux - side * 12, uz + 17) * .6f);
        double up = Math.min(impact * .55, 16);
        if (t < up) return rest.towards(high, soft(t / up));
        if (t < impact - 5) return high.move(0, 1.2f * (float) Math.sin(t * 1.1), 0);
        if (t < impact) return high.towards(down, drop((t - impact + 5) / 5));
        double stuck = t - impact;
        if (stuck < open) {
            // He pulls at it, harder and harder.
            float tug = soft((stuck - open * .45) / (open * .5)) * (float) Math.max(0, Math.sin(stuck * .8));
            return down.move(0, tug * 1.1f, -tug * .8f).pitched(-.10f * tug);
        }
        double back = Math.min(1, (stuck - open) / 14);
        return down.towards(rest, soft(back)).move(0, 13 * (float) Math.sin(back * Math.PI), 0);
    }

    /** How far the body is thrown into a blow: 0 before it, 1 while the paw is down. */
    private static float weight(double t, int impact, int open) {
        if (t < impact - 5) return -.12f * soft(t / 12);
        if (t < impact) return -.12f + 1.12f * drop((t - impact + 5) / 5);
        return 1 - soft((t - impact - open) / 14);
    }

    private Stance slamming(int t) {
        int side = fight.side(), impact = fight.impact(), open = fight.open(), echo = impact + WyrmFight.ECHO;
        double gx = fight.goalX(), gz = fight.goalZ();
        Stance s = watching(t);
        Foot first = slam(side, gx, gz, t, impact, open), other = rest(-side);
        float a = weight(t, impact, open), b = 0;
        if (fight.twice() && t >= impact - WyrmFight.EARLY) {
            // The other paw goes up when its mark appears.
            int own = t - impact + WyrmFight.EARLY, blow = echo - impact + WyrmFight.EARLY;
            other = slam(-side, fight.secondX(), fight.secondZ(), own, blow, open);
            b = weight(own, blow, open);
        }
        s.foreFeet(side > 0 ? first : other, side > 0 ? other : first);
        lean(s, shoulder(side), toX(gx), ANKLE, toZ(gz), ARM, Math.max(0, a));
        if (b > 0) lean(s, shoulder(-side), toX(fight.secondX()), ANKLE, toZ(fight.secondZ()), ARM, b * .7);
        s.add("chest", .10 * a, 0, -side * .16 * a).add("hips", 0, 0, side * .06 * a);
        if (a < 0) s.move(0, -40 * a, 0);
        // The head comes along and stays over the paw, lower while it is stuck.
        double down = Math.max(0, Math.max(a, b));
        s.reach.lerp(
                new Vector3f((float) toX(gx * .4 - side * 1.5), (float) toX(6.9), (float) toZ(gz * .5 - 6)),
                (float) down);
        s.add("head", .1 * down, side * .1 * down, .14 * side * down);
        s.add("jaw", .35 * down * (t < impact + 14 ? 1 : .4), 0, 0);
        return s;
    }

    private Stance sweeping(int t) {
        int side = fight.side(), impact = fight.impact(), across = WyrmFight.ACROSS, open = fight.open();
        Stance s = watching(t);
        Foot rest = rest(side);
        double z = toZ(-4.6);
        Foot out = new Foot((float) toX(side * 17.5), 13, (float) z - 6, .2f, side * 1.1f);
        Foot foot;
        float a;
        if (t < impact - 2) {
            foot = rest.towards(out, soft(t / (impact * .7)))
                    .move(0, 7 * (float) Math.sin(Math.min(1, t / 14.0) * 3), 0);
            a = soft(t / 16.0);
        } else if (t < impact + across) {
            double k = t - impact;
            Foot low = new Foot((float) toX(WyrmFight.sweeping(side, k)), ANKLE, (float) z, 0, -side * .75f);
            foot = out.towards(low, soft((k + 2) / 3));
            a = 1;
        } else {
            Foot end = new Foot((float) toX(WyrmFight.sweeping(side, across)), ANKLE - 1, (float) z, 0, -side * .55f);
            double k = t - impact - across, back = Math.clamp((k - open) / 16, 0, 1);
            float tug = soft((k - open * .5) / (open * .5)) * (float) Math.max(0, Math.sin(k * .8));
            foot = end.towards(rest, soft(back)).move(0, tug + 12 * (float) Math.sin(back * Math.PI), 0);
            a = 1 - soft(back);
        }
        s.foreFeet(side > 0 ? foot : rest(1), side > 0 ? rest(-1) : foot);
        lean(s, shoulder(side), foot.x(), foot.y(), foot.z(), ARM, a);
        double across01 = Math.clamp((t - impact) / (double) across, 0, 1);
        s.add("chest", .05 * a, side * a * mix(.35, -.35, across01), -side * a * mix(.12, -.1, across01));
        s.reach.add((float) toX(-side * 2 * a * across01), (float) toX(1.2 * a), 0);
        s.add("jaw", .3 * a, 0, 0);
        return s;
    }

    private Stance biting(int t) {
        int impact = fight.impact(), open = fight.open();
        double gx = toX(fight.goalX()), gz = toZ(fight.goalZ()), nz = toZ(WyrmFight.NECK_Z);
        double yaw = Math.atan2(gx, gz - nz);
        Stance s = watching(t);
        Vector3f rest = new Vector3f(s.reach);
        float[] calm = s.angles("head").clone();
        Vector3f back = new Vector3f((float) (-gx * .10), (float) toX(11.5), (float) toZ(-13.5));
        Vector3f down = new Vector3f((float) (gx - SKULL * Math.sin(yaw)), LYING, (float) (gz - SKULL * Math.cos(yaw)));
        float a, jaw;
        if (t < impact - 5) {
            float k = soft(t / (impact * .6));
            s.reach.set(rest).lerp(back, k);
            s.set("head", mix(calm[0], .55, k), mix(calm[1], yaw * .8, k), .02 * Math.sin(t * 1.7) * k);
            jaw = .1f + .75f * k;
            a = -.2f * k;
        } else if (t < impact) {
            float k = drop((t - impact + 5) / 5.0);
            s.reach.set(back).lerp(down, k);
            s.reach.y += 9 * (float) Math.sin(k * Math.PI);
            s.set("head", mix(.55, .02, k), yaw, 0);
            jaw = .95f - .7f * k * k;
            a = -.2f + 1.2f * k;
        } else {
            double stuck = t - impact;
            float free = soft((stuck - open) / 16);
            float tug =
                    soft((stuck - open * .4) / (open * .5)) * (float) Math.max(0, Math.sin(stuck * .7)) * (1 - free);
            float bounce = (float) (Math.exp(-stuck * .35) * Math.sin(stuck * 1.2));
            s.reach.set(down).add(0, 1.4f * tug + 1.2f * bounce, -1.6f * tug).lerp(rest, free);
            s.reach.y += 12 * (float) Math.sin(free * Math.PI);
            s.set(
                    "head",
                    mix(.02 - .08 * tug, calm[0], free),
                    mix(yaw, calm[1], free),
                    (.10 * Math.sin(stuck * .35) * Math.min(1, stuck / 14)) * (1 - free));
            jaw = .22f + .1f * tug;
            a = 1 - free;
        }
        s.set("jaw", jaw, 0, 0);
        lean(s, nape(), down.x, down.y, down.z, NECK, Math.max(0, a));
        if (a > 0) {
            // The neck lies stretched out over the ice.
            s.set("neck1", mix(-.95, .1, a), 0, 0)
                    .set("neck2", mix(-.35, .3, a), 0, 0)
                    .set("neck3", mix(.35, .1, a), 0, 0)
                    .set("neck4", mix(.65, -.1, a), 0, 0)
                    .set("neck5", mix(.5, -.1, a), 0, 0)
                    .add("chest", .16 * a, .18 * yaw * a, 0);
            s.move(0, -3 * a, 0);
        } else {
            s.add("chest", .5 * a, 0, 0);
            s.move(0, 0, 30 * a);
        }
        return s;
    }

    /** Neck stretched up, jaws wide, wings open. */
    private Stance roaring(int t, double share) {
        double shake = .035 * Math.sin(t * 1.9);
        Stance s = watching(t);
        Vector3f high = new Vector3f(0, (float) toX(12.2), (float) toZ(-9.5));
        s.reach.lerp(high, (float) share);
        float[] calm = s.angles("head").clone();
        s.set("head", mix(calm[0], -.42 + shake, share), mix(calm[1], shake * 2, share), mix(calm[2], shake, share));
        s.set("jaw", mix(.1, 1.0 + shake, share), 0, 0);
        Stance open = spread(s.copy(), .72 + shake, .12, .16);
        s = s.towards(open, (float) share);
        s.move(0, 5 * share, 0);
        return s;
    }

    // ---------------------------------------------------------------- feats

    private Stance breathing(int t) {
        int inhale = fight.inhale();
        double k = soft((t - 4) / 18.0), end = soft((t - fight.length() + 12) / 12.0);
        boolean blows = !Double.isNaN(fight.breath);
        double way = fight.facing(), side = Math.sin(way), draw = t < inhale ? 0 : soft((t - inhale) / 20.0);
        // He sinks back behind the edge, so that the neck stands up like a snake's.
        Stance rest = watching(t), s = rest.copy();
        s.move(0, -13, -8);
        double pivot = toZ(WyrmFight.MOUTH_Z), height = toX(10.4);
        if (blows) {
            head(s, 0, height, pivot, .40 + .02 * Math.sin(t * 2.9), way, -.10 * side)
                    .set("jaw", .92, 0, 0);
            s.add("chest", .04, .14 * side, 0);
            return spread(s, .55, .3, .35);
        }
        double shake = .03 * Math.sin(t * 2.3) * draw;
        head(s, 0, height + 3 * draw, pivot - 5 * draw, .34 - .24 * draw + shake, way + shake, -.10 * side);
        s.set("jaw", .12 + .5 * draw, 0, 0).add("chest", -.10 * draw, .14 * side, 0);
        s = s.towards(spread(s.copy(), .62, .22, .3), (float) (.8 * draw));
        return rest.towards(s, (float) (k * (1 - end)));
    }

    private Stance avalanching(int t) {
        if (t < 34) {
            // He rears up and brings both paws down on the edge: the cliffs answer.
            double up = t < 24 ? soft(t / 16.0) : 1 - drop((t - 24) / 5.0);
            Stance s = roaring(t, up);
            s.move(0, 16 * up, -4 * up);
            s.add("chest", -.2 * up, 0, 0);
            return s.foreFeet(
                    rest(1).move(3 * (float) up, 30 * (float) up, 6 * (float) up)
                            .pitched(.6f * (float) up),
                    rest(-1).move(-3 * (float) up, 30 * (float) up, 6 * (float) up)
                            .pitched(.6f * (float) up));
        }
        // Then he waits below the edge until the snow has passed.
        double low = soft((t - 36) / 14.0) * (1 - soft((t - fight.length() + 14) / 12.0));
        Stance s = watching(t);
        s.reach.lerp(new Vector3f((float) toX(lookX * .2), (float) toX(4.4), (float) toZ(-13.5)), (float) low);
        s.move(0, -22 * low, -4 * low);
        s.set("head", mix(.5, .12, low), s.angles("head")[1], 0);
        return s.towards(spread(s.copy(), .35, .7, .5), (float) (.6 * low));
    }

    private Stance raging(int t) {
        Stance s = watching(t);
        double shake = .05 * Math.sin(t * 2.6) * Math.min(1, t / 10.0);
        Stance curled = ready(t).foreFeet(rest(1).move(-6, 0, -3), rest(-1).move(6, 0, -3));
        head(curled, toX(1.5), toX(3), toZ(-9.5), 1.1, .5 + shake, .2);
        spread(curled, .5 + shake, .85, -.25);
        curled.move(0, -8, 0);
        if (t < WyrmFight.BURST) return s.towards(curled, soft(t / 11.0));
        double burst = soft((t - WyrmFight.BURST) / 6.0);
        Stance roar = roaring(t, 1);
        if (t < WyrmFight.CHANGE - 12) return curled.towards(roar, (float) burst);
        return roar.towards(s, soft((t - WyrmFight.CHANGE + 12) / 12.0));
    }

    private Stance armoured(int t) {
        double shake = .012 * Math.sin(t * 2.4), slow = Math.sin(t * .05);
        Stance s = ready(t).foreFeet(rest(1).move(-5, 0, -1), rest(-1).move(5, 0, -1));
        head(s, toX(.6 * slow), toX(4.6), toZ(-8.2), .30 + shake, .10 * slow, 0);
        spread(s, .62 + shake, .95, -.15);
        s.set("jaw", .05, 0, 0);
        s.move(0, -3, 0);
        Stance now = watching(t).towards(s, soft(t / 18.0));
        int late = t - WyrmFight.ARMOUR;
        if (late <= 0) return now;
        return now.towards(roaring(t, 1), soft((late - WyrmFight.NOVA + 9) / 8.0));
    }

    private Stance flying(int t) {
        int length = fight.length(), landing = length - WyrmFight.LANDING;
        WyrmFight.Swoop swoop = fight.swoop;
        beat = t % 12 == 4;
        if (t < WyrmFight.LIFT) {
            double crouch = soft(t / 9.0), up = drop((t - 9) / 34.0);
            Stance s = roaring(t, .5 * crouch);
            if (t < 9) {
                s.move(0, -12 * crouch, 0);
                return s;
            }
            y = 46 * up;
            z = -10 * up;
            Stance air = air(t);
            return s.towards(air, soft((t - 9) / 10.0));
        }
        if (t >= landing) {
            double k = (t - landing) / (double) WyrmFight.LANDING, left = Math.max(0, 1 - k / .6);
            x = 0;
            y = 34 * left * left;
            z = -6 * left;
            yaw = 0;
            Stance rest = roaring(t, k < .6 ? .3 + .7 * soft((k - .3) / .3) : 1 - soft((k - .6) / .4));
            return left > 0 ? air(t).towards(rest, soft(1 - left * 3)) : rest;
        }
        double far = swoop == null ? SIGHT : swoop.flown(fight.now());
        if (Math.abs(far) < SIGHT) {
            double over = Math.max(0, Math.abs(far) - 15);
            x = swoop.x() + far * swoop.wayX();
            z = swoop.z() + far * swoop.wayZ() - EDGE;
            y = Math.min(46, 6.2 + .55 * over + .018 * over * over);
            yaw = Math.atan2(swoop.wayX(), swoop.wayZ());
            Stance s = air(t);
            s.set("jaw", .9, 0, 0);
            return Math.abs(far) < 34 ? spread(s, .16 + .05 * Math.sin(t * .6), .05, .05) : s;
        }
        // Somewhere up in the snow.
        x = 0;
        y = 60;
        z = -20;
        return air(t);
    }

    /** Level in the air: neck ahead, legs tucked up, the tail behind him. */
    private Stance air(int t) {
        double beats = t * Math.PI / 6;
        Stance s = new Stance(new Foot(11, -26, -74, 1.2f, 0), new Foot(-11, -26, -74, 1.2f, 0))
                .foreFeet(new Foot(15, -30, -14, .9f, 0), new Foot(-15, -30, -14, .9f, 0))
                .free("head");
        s.arms = true;
        s.hips(0, 18 - 3 * Math.cos(beats), 8)
                .set("hips", -.06, 0, 0)
                .set("chest", .04, 0, 0)
                .set("neck1", -.35, 0, 0)
                .set("neck2", 0, 0, 0)
                .set("neck3", .1, 0, 0)
                .set("neck4", .1, 0, 0)
                .set("neck5", .05, 0, 0)
                .set("jaw", .2, 0, 0)
                .set("tail1", .05 + .08 * Math.cos(beats - 1), 0, 0)
                .set("tail2", .1 * Math.cos(beats - 1.8), 0, 0)
                .set("tail3", .12 * Math.cos(beats - 2.6), 0, 0);
        head(s, 0, 6 - 2 * Math.cos(beats), 44, .28, 0, 0);
        return flap(horned(s), beats);
    }

    /** The head lies on the ice and the paws hold on to it. */
    private Stance lying(int t) {
        double pant = Math.sin(t * .30);
        Stance s = ready(t);
        head(s, toX(LIES_X), LYING + .5 * pant, toZ(LIES_Z), .05, LIES_YAW, .20);
        s.set("neck1", -.2, 0, 0)
                .set("neck2", .4, 0, 0)
                .set("neck3", .3, 0, 0)
                .set("neck4", -.1, 0, 0)
                .set("neck5", -.2, 0, 0)
                .set("jaw", .3 + .05 * pant, 0, 0)
                .add("chest", .12, .06, .05);
        s.move(0, -7, 8);
        spread(s, .10 + .03 * pant, .62, .75);
        return s.foreFeet(rest(1).move(9, -.6f, 2), rest(-1).move(-8, -.6f, 5));
    }

    private Stance stunned(int t) {
        Stance rest = watching(t), s = lying(t);
        if (t < 9) return rest.towards(s, drop(t / 9.0));
        return s.towards(rest, soft((t - fight.length() + 14) / 14.0));
    }

    // ---------------------------------------------------------------- the beginning and the end

    /** One paw comes over the edge, then the other; he pulls himself up and roars. */
    private Stance entering(int t) {
        Stance s = watching(t);
        double up = soft((t - 24) / 24.0);
        Stance low = ready(t);
        head(low, 0, toX(-6), toZ(-15), -.2, 0, 0);
        low.move(0, -62, -14);
        s = low.towards(s, (float) up);
        s.foreFeet(climb(1, t - 12), climb(-1, t - 24));
        if (t < WyrmFight.ROAR - 8) return s;
        double roar = soft((t - WyrmFight.ROAR + 8) / 8.0) * (1 - soft((t - WyrmFight.ENTRANCE + 12) / 12.0));
        return s.towards(roaring(t, 1), (float) roar);
    }

    private Foot climb(int side, int t) {
        Foot rest = rest(side),
                below = rest.move(0, -52, -22),
                over = rest.move(0, 24, 3).pitched(.7f);
        if (t < -6) return below;
        if (t < 2) return below.towards(over, soft((t + 6) / 8.0));
        return over.towards(rest, drop((t - 2) / 5.0));
    }

    /** A last cry, then his head comes down on the ice, slides back and is gone. */
    private Stance falling(int k) {
        Stance cry = roaring(k, 1).set("head", -.8, .3, .25);
        if (k < 12) return shown.towards(cry, soft(k / 8.0));
        Stance flat = lying(12);
        if (k < 26) return cry.towards(flat, drop((k - 12) / 9.0));
        double slide = drop((k - 26) / (double) (FALL - 26));
        Stance s = flat.copy();
        float down = (float) (150 * slide), back = (float) (34 * Math.min(1, slide * 2.4));
        s.move(0, -down, -back * .5f);
        s.add("hips", -.5 * slide, 0, .15 * slide);
        s.reach.add(0, -Math.max(0, down - 26), -back - (float) (10 * slide));
        // The claws hold on for a moment.
        float claws = (float) Math.min(26, 60 * slide), gone = Math.max(0, down - 40);
        s.foreFeet(s.foreRight.move(0, -gone, -claws), s.foreLeft.move(0, -gone, -claws * .8f));
        return s;
    }

    /** One tick later. */
    Stance tick() {
        beat = false;
        lastX = x;
        lastY = y;
        lastZ = z;
        WyrmFight.Prey prey = fight.prey();
        lookX += (prey.x() - lookX) * .09;
        lookZ += (prey.z() - lookZ) * .09;
        int t = fight.at();
        if (act != fight.act() || t < since) {
            before = shown;
            act = fight.act();
        }
        since = t;
        if (act != Act.BLIZZARD) x = y = z = yaw = 0;
        Stance s;
        if (died >= 0) s = falling(Math.min(FALL, died++));
        else {
            s = switch (act) {
                case ENTER -> entering(t);
                case WATCH -> watching(t);
                case SLAM -> slamming(t);
                case SWEEP -> sweeping(t);
                case BITE -> biting(t);
                case SHARDS -> roaring(t, soft(t / 9.0) * (1 - soft((t - fight.length() + 12) / 12.0)));
                case BREATH -> breathing(t);
                case AVALANCHE -> avalanching(t);
                case RAGE -> raging(t);
                case ARMOUR -> armoured(t);
                case BLIZZARD -> flying(t);
                case STUN -> stunned(t);
            };
            if (before != null && t < 9) s = before.towards(s, soft(t / 9.0));
            shown = s.copy();
        }
        joltSpeed = (joltSpeed - jolt * .30f) * .72f;
        jolt += joltSpeed;
        s.add("neck1", -jolt * .5, 0, 0).add("head", -jolt * 1.2, jolt * .6, 0).add("jaw", jolt * 1.4, 0, 0);
        return s;
    }

    /** Whether he moved so far in this tick that nobody should see him glide there. */
    boolean jumped() {
        return Math.abs(x - lastX) + Math.abs(y - lastY) + Math.abs(z - lastZ) > 11;
    }
}
