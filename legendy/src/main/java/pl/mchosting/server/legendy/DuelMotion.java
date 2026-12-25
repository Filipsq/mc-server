package pl.mchosting.server.legendy;

import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;

/**
 * Moves the boss of a {@link Lair}: asks for the stance of every tick of an act, blends from one act into the next and
 * lets him jerk when he is hit. Every blow lands in the very tick the {@link DuelFight} deals its damage. Pure logic, no
 * Bukkit.
 *
 * @param <A> what this boss can do
 */
abstract class DuelMotion<A extends Enum<A> & DuelFight.Step> {
    /** Ticks from the last stance of one act into the next one. */
    private static final double BLENDS = 9;

    private final DuelFight<A> fight;
    /** Units of his model to a block. */
    private final double units;
    /** Where his place on the arena's z axis is; on the x axis he stands in the middle. */
    final double home;
    /** Ticks of his end. */
    private final int ends;

    private A act;
    private int since;
    /** The last stance, and the one from which the act under way began. */
    Stance shown;

    private Stance before;
    /** Whom he looks at, a little late. */
    double lookX, lookZ;
    /** Ticks since he died, or -1. */
    private int died = -1;

    private float jolt, joltSpeed;

    private static final int NONE = Integer.MIN_VALUE;
    /** The part of a long act he is in, the tick in which it began, and how he stood then. */
    private int part = NONE, began;

    private Stance left;

    /** Where he is besides his place, in blocks, and the way he faces. */
    double x, y, z, yaw;
    /** How far a flying one dips his nose and leans to his right side. */
    double pitch, roll;
    /** How large he is, 1 for as large as he was made. */
    double size = 1;

    /** Where he was a tick ago. */
    double lastX, lastY, lastZ;

    DuelMotion(Rig rig, DuelFight<A> fight, double home, int ends) {
        units = 16 / rig.scale();
        this.fight = fight;
        this.home = home;
        this.ends = ends;
    }

    /** He was hit and jerks. */
    final void hurt() {
        joltSpeed += .05f;
    }

    final void die() {
        if (died < 0) died = 0;
    }

    final boolean dying() {
        return died >= 0;
    }

    /** Whether nothing more is to be seen of his end. */
    final boolean gone() {
        return died >= ends;
    }

    final double toX(double blocks) {
        return blocks * units;
    }

    final double toZ(double arena) {
        return (arena - home) * units;
    }

    /** From 0 to 1, slow at both ends. */
    static float soft(double t) {
        float x = (float) Math.clamp(t, 0, 1);
        return x * x * (3 - 2 * x);
    }

    /** From 0 to 1, faster and faster: something heavy comes down. */
    static float drop(double t) {
        float x = (float) Math.clamp(t, 0, 1);
        return x * x;
    }

    static double mix(double a, double b, double t) {
        return a + (b - a) * t;
    }

    /** How he holds himself in a tick of an act; may move him with {@link #x} and the others. */
    abstract Stance hold(A act, int t);

    /** The same after his death. */
    abstract Stance falls(int t);

    /** A blow shakes him by so much. */
    abstract void shake(Stance s, float jolt);

    /** A stance on the way from one to another. */
    Stance blend(Stance from, Stance to, float k) {
        return from.towards(to, k);
    }

    /**
     * Leads from the last stance of one part of a long act into the next part.
     *
     * @param next any number that no neighbouring part has
     * @param ticks how long it takes to get there
     */
    final Stance part(int next, int t, double ticks, Stance s) {
        if (next != part) {
            part = next;
            began = t;
            left = shown;
        }
        return left == null || t - began >= ticks ? s : blend(left, s, soft((t - began) / ticks));
    }

    /** Before every stance: where he is besides his place, unless the act moves him. */
    void place(A act) {
        x = y = z = yaw = pitch = roll = 0;
    }

    /** One tick later. */
    final Stance tick() {
        lastX = x;
        lastY = y;
        lastZ = z;
        DuelFight.Prey prey = fight.prey();
        lookX += (prey.x() - lookX) * .09;
        lookZ += (prey.z() - lookZ) * .09;
        int t = fight.at();
        if (act != fight.act() || t < since) {
            before = shown;
            act = fight.act();
            part = NONE;
        }
        since = t;
        place(act);
        Stance s;
        if (died >= 0) s = falls(Math.min(ends, died++));
        else {
            s = hold(act, t);
            if (before != null && t < BLENDS) s = blend(before, s, soft(t / BLENDS));
            shown = s.copy();
        }
        joltSpeed = (joltSpeed - jolt * .30f) * .72f;
        jolt += joltSpeed;
        shake(s, jolt);
        return s;
    }

    /** Whether he moved so far in this tick that nobody should see him glide there. */
    final boolean jumped() {
        return Math.abs(x - lastX) + Math.abs(y - lastY) + Math.abs(z - lastZ) > 11;
    }
}
