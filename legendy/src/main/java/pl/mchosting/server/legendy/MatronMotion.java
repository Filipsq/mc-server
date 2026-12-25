package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.MatronFight.BURST;
import static pl.mchosting.server.legendy.MatronFight.CLOUDS;
import static pl.mchosting.server.legendy.MatronFight.FOLDS;
import static pl.mchosting.server.legendy.MatronFight.SHOOTS;
import static pl.mchosting.server.legendy.MatronFight.TIME;
import static pl.mchosting.server.legendy.MatronFight.UNFOLDS;
import static pl.mchosting.server.legendy.MatronFight.WARNS;

import java.util.List;
import java.util.function.IntFunction;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.DuelFight.Prey;
import pl.mchosting.server.legendy.FootMotion.Loose;
import pl.mchosting.server.legendy.MatronFight.Act;
import pl.mchosting.server.legendy.MatronFight.Lash;
import pl.mchosting.server.legendy.Vine.Pose;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;

/**
 * How the mother of spores moves. She has no feet to go anywhere: her stalk bends, her head follows whoever she is after,
 * the petals of her cap fold like an umbrella, lie flat like a roof or open like a flower, and she strikes with two
 * {@link Vine vines}. The {@link MatronFight} says what she does and when.
 */
final class MatronMotion extends DuelMotion<Act> {
    /** Units to a block. */
    private static final double UNITS = 4;
    /** Where a vine comes out of her, seen from the joint of her stalk, and how high that is; in blocks. */
    private static final float ASIDE = 1.7f, UP = 3.2f, JOINT = 1.5f;
    /** How high the middle of her face is. */
    private static final double FACE = 6.5;
    /** How much of her one can turn round in a tick. */
    private static final double TURNS = .34;
    /** Ticks in which a fist comes down, and how long one stays there that is not stuck. */
    static final int COMES = 7;

    private static final int LIES = 6;
    /** How large she is in her egg, and ticks in which she shoots up to all of her size. */
    private static final double YOUNG = .3;

    private static final int SHOOTING = 9;
    /** How far a petal is let down (its angle, those in between) when it hides her face. */
    private static final double[] FOLDED = {1.32, 1.22};

    private static final double[] SPREAD = {.10, .12}, FLOWER = {-.62, -.38}, HALF = {-.40, -.18}, ROOF = {-.03, 0};
    private static final double[] WITHERED = {.55, .72};

    /** Ticks of her end: she screams, withers, shrinks into the ground, and only a little toadstool is left of her. */
    static final int SCREAMS = 16, SHRINKS = 50, VANISHES = 88, ENDS = 132;

    private final MatronFight fight;
    /** Ticks since she is here; the clock of the fight stops when she dies. */
    private int clock;

    final Vine right = new Vine(1, idle(1, 0)), left = new Vine(-1, idle(-1, 0));
    final List<Vine> vines = List.of(right, left);
    /** The last blow of either vine. */
    private Lash fromRight, fromLeft;

    /** The way she looked a tick ago, and what she still has to turn. */
    private double faced, late;
    /** Where her head looks, seen from the way she is turned, and how far down. */
    private double looks, down;

    private final Loose swayAside = new Loose(), swayAhead = new Loose(), flaps = new Loose(), nods = new Loose();
    private double leanedAside, leanedAhead;

    MatronMotion(Rig rig, MatronFight fight) {
        super(rig, fight, 0, ENDS);
        this.fight = fight;
        faced = fight.faces;
        if (fight.act() == Act.ENTER) hides();
    }

    /** In her egg nothing of her is to be seen. */
    private void hides() {
        size = YOUNG;
        for (Vine vine : vines) vine.grown = 0;
    }

    // ---------------------------------------------------------------- where she is

    @Override
    void place(Act act) {
        clock++;
        double turn = Math.IEEEremainder(fight.faces - faced, 2 * Math.PI);
        faced = fight.faces;
        if (Math.abs(turn) > TURNS) late = Math.IEEEremainder(late - turn, 2 * Math.PI);
        late -= Math.clamp(.34 * late, -TURNS, TURNS);
        x = y = z = pitch = roll = 0;
        yaw = Math.IEEEremainder(fight.faces + late, 2 * Math.PI);
        size = 1;
        Prey prey = fight.prey();
        double to = Math.IEEEremainder(Math.atan2(lookX, lookZ) - yaw, 2 * Math.PI);
        // Somebody behind her back: she looks over the shoulder she has looked over so far.
        looks += (Math.clamp(to, -.75, .75) - looks) * .16;
        double far = Math.max(4, Math.hypot(prey.x(), prey.z()));
        down += (Math.clamp(.55 * Math.atan2(FACE - 1.6 - prey.y(), far), 0, .42) - down) * .12;
    }

    /** Whether something of her moves so fast that the client has to follow every tick. */
    boolean hurries() {
        for (Vine vine : vines) {
            Lash lash = last(vine.side);
            if (fight.act() == Act.WHIP && lash != null && near(fight.now(), lash.hit())) return true;
        }
        return false;
    }

    private static boolean near(int now, int hit) {
        return now >= hit - COMES - 1 && now <= hit + 2;
    }

    // ---------------------------------------------------------------- how she holds herself

    /** Slow waves that never stop. */
    private double wave(double fast, double late) {
        return Math.sin(clock * fast + late);
    }

    /**
     * She stands there and breathes.
     *
     * @param follows how much her head follows whoever she is after, 0 to 1
     */
    private Stance stance(double follows) {
        double breath = wave(.07, 0);
        return Stance.floating()
                .set("foot2", 0, Math.PI / 4, 0)
                .set("skirt2", 0, Math.PI / 4, 0)
                .set("cap2", 0, Math.PI / 4, 0)
                .set("stem", .012 * breath, .25 * looks * follows, .028 * wave(.043, 1))
                .set("trunk", .02 * breath + down * follows, .75 * looks * follows, .035 * wave(.043, .2))
                .set("cap", .015 * wave(.07, .8), 0, -.02 * wave(.043, 0));
    }

    /** The petals of her cap; each of them has a will of its own. */
    private Stance petals(Stance s, double[] how) {
        double flap = flaps.pulled(0, .16, .82);
        for (int i = 0; i < 8; i++)
            s.set("petal" + (i + 1), how[i % 2] + flap + .022 * wave(.09, i * 1.9), i * Math.PI / 4, 0);
        return s;
    }

    /** What her cap is like between two blows. */
    private double[] cap() {
        return fight.awakened() ? HALF : SPREAD;
    }

    private static double[] between(double[] a, double[] b, double t) {
        return new double[] {mix(a[0], b[0], t), mix(a[1], b[1], t)};
    }

    /**
     * Her face.
     *
     * @param open how far her eyes are open, 0 to 1
     * @param brow how her brows are drawn: more than 0 is anger, less is sorrow
     * @param mouth how far her mouth is open, 0 to 1
     */
    private Stance face(Stance s, double open, double brow, double mouth) {
        // Now and then she blinks, and not always at the same time.
        int beat = clock % 127;
        double lids = open * (beat < 6 || beat > 60 && beat < 66 ? Math.abs(beat % 60 - 3) / 3.0 : 1);
        return s.shiftBoth("lid", 0, 2.7 * lids, -1.7 * lids)
                .set("brow_r", 0, 0, brow)
                .set("brow_l", 0, 0, -brow)
                .shift("jaw", 0, -2.6 * mouth, 0)
                .set("jaw", .35 * mouth, 0, 0);
    }

    // ---------------------------------------------------------------- how she holds her vines

    private static Vector3f at(int side, double x, double y, double z) {
        return new Vector3f((float) (side * x), (float) y, (float) z);
    }

    private static Pose pose(Vector3f fist, Vector3f way, Vector3f near, Vector3f far) {
        return new Pose(fist, way.normalize(), near, far);
    }

    /** Like two snakes at her sides that wait for somebody. */
    private static Pose idle(int side, double clock) {
        double own = side > 0 ? 0 : 2.2;
        double up = .45 * Math.sin(clock * .061 + own), ahead = .5 * Math.sin(clock * .047 + own + 1);
        return pose(
                at(side, 5.5 + .3 * Math.sin(clock * .053 + own), 4.4 + up, 3.1 + ahead),
                at(side, -.22, -.5 + .12 * Math.sin(clock * .061 + own + .6), .85),
                at(side, 5.4, 3.9, -.6),
                at(side, 7.4, 7.4 + .5 * up, -1.5 + .4 * ahead));
    }

    private Pose idle(Vine vine) {
        return idle(vine.side, clock);
    }

    /** High over her cap. */
    private static Pose raised(int side, double x, double y, double z) {
        return pose(
                at(side, x, y, z),
                at(side, -.15, .8, .35),
                at(side, 10.2, 4.6, -.4 + .1 * z),
                at(side, 8.2, y - 4.2, z - 2.6));
    }

    private static Pose raised(int side) {
        return raised(side, 4.8, 13, -1.8);
    }

    /** On the floor, where she has struck. */
    private Pose landed(Lash lash, double back) {
        double way = Math.atan2(lash.wayX(), lash.wayZ()) - yaw, far = lash.reach() - back;
        float sin = (float) Math.sin(way), cos = (float) Math.cos(way);
        return pose(
                new Vector3f((float) far * sin, 1.2f, (float) far * cos),
                new Vector3f(sin, -.46f, cos),
                new Vector3f((float) (.3 * far) * sin, .2f, (float) (.3 * far) * cos),
                new Vector3f((float) (.74 * far) * sin, -.7f, (float) (.74 * far) * cos));
    }

    /** Both fists in the ground right before her. */
    private static Pose dug(int side) {
        return pose(at(side, 3.9, 1.1, 3.4), at(side, 0, -1, .16), at(side, 5.6, 7, .4), at(side, 4.8, 6.4, 3));
    }

    private static Pose limp(int side) {
        return pose(at(side, 5.3, 1.15, 3.2), at(side, .3, -.7, .6), at(side, 4.4, 3.2, .6), at(side, 5.2, 2.6, 1.8));
    }

    /** Wide to her sides. */
    private static Pose wide(int side, double up, double ahead) {
        return pose(
                at(side, 7.2, 5.4 + up, ahead),
                at(side, .5, .2, .6),
                at(side, 5.2, 4, -.8),
                at(side, 7.6, 4.4 + .6 * up, ahead - 3.4));
    }

    private Lash last(int side) {
        return side > 0 ? fromRight : fromLeft;
    }

    /** Leads both vines into a pose. */
    private void both(int next, double ticks, IntFunction<Pose> how) {
        for (Vine vine : vines) vine.hold(next, clock, ticks, how.apply(vine.side));
    }

    // ---------------------------------------------------------------- how she wakes up

    private Stance enters(int t) {
        if (t < SHOOTS) {
            hides();
            return face(petals(stance(0), FOLDED), 0, 0, 0);
        }
        int k = t - SHOOTS;
        // She shoots up like a toadstool after the rain, a little too high.
        size = k < SHOOTING
                ? mix(YOUNG, 1.14, soft(k / (double) SHOOTING))
                : 1 + .14 * Math.exp(-(k - SHOOTING) * .22) * Math.cos((k - SHOOTING) * .62);
        for (Vine vine : vines) vine.grown = soft((t - UNFOLDS - 6) / 12.0);
        if (t < UNFOLDS) {
            both(1, 1, side -> limp(side));
            double shakes = .05 * Math.sin(t * 2.1) * soft((k - SHOOTING) / 4.0);
            Stance s = face(petals(stance(0), FOLDED), 0, 0, 0);
            return s.add("stem", 0, 0, shakes).add("cap", 0, 0, -shakes);
        }
        int open = t - UNFOLDS;
        // Her cap snaps open like an umbrella.
        double over = Math.exp(-open * .16) * Math.cos(open * .5);
        double[] cap =
                open < 4 ? between(FOLDED, SPREAD, 1.25 * drop(open / 4.0)) : between(SPREAD, FOLDED, -.25 * over);
        if (open < 22) {
            // She stretches and yawns.
            double yawns = soft((open - 4) / 8.0) * soft((24 - open) / 6.0);
            both(2, 14, side -> raised(side, 6.6, 11 + .4 * wave(.3, side), .6));
            Stance s = face(petals(stance(0), cap), .12 * soft((open - 14) / 6.0), -.2, yawns);
            return s.add("trunk", -.22 * yawns, 0, .06 * wave(.2, 0)).add("stem", -.05 * yawns, 0, 0);
        }
        // Somebody is here!
        double roars = soft((open - 24) / 4.0) * soft((44 - open) / 6.0), shakes = roars * .05 * Math.sin(t * 2.3);
        both(3, 9, side -> raised(side, 7, 9.4, 3.4));
        Stance s = face(petals(stance(1), cap), 1, .26, roars);
        return part(1, t, 5, s.add("trunk", .16 * roars, shakes, shakes).add("stem", .08 * roars, 0, 0));
    }

    // ---------------------------------------------------------------- her blows

    private Stance whips(int t) {
        Lash lash = fight.lash;
        if (lash != null) {
            if (lash.side() > 0) fromRight = lash;
            else fromLeft = lash;
        }
        for (Vine vine : vines) whips(vine);
        if (lash == null) return face(petals(stance(1), cap()), 1, .22, 0);
        int left = lash.hit() - fight.now();
        int side = lash.side();
        // She leans away from the blow before it, and into it.
        double back = soft((lash.hit() - lash.born() - left) / 14.0);
        if (left > COMES) {
            Stance s = face(petals(stance(1), cap()), 1, .26, .25 * back);
            return part(
                    lash.born(),
                    t,
                    8,
                    s.add("stem", -.08 * back, 0, .10 * side * back)
                            .add("trunk", -.08 * back, -.22 * side * back, .10 * side * back));
        }
        if (left >= 0) {
            double k = drop(1 - left / (double) COMES);
            Stance s = face(petals(stance(1), cap()), 1, .3, .25 + .7 * k);
            return s.add("stem", mix(-.08, .13, k), 0, side * mix(.10, -.06, k))
                    .add("trunk", mix(-.08, .16, k), side * mix(-.22, .14, k), side * mix(.10, -.05, k));
        }
        int since = -left, open = fight.open();
        double tug = tugs(since, open), out = soft((since - open) / 8.0);
        Stance s = face(petals(stance(1), cap()), 1, mix(-.1, .2, out), .3 * tug);
        return part(
                -lash.born(),
                t,
                10,
                s.add("stem", mix(.10 - .16 * tug, 0, out), 0, -.05 * side * (1 - out))
                        .add("trunk", mix(.10 - .12 * tug, 0, out), .10 * side * (1 - out), 0));
    }

    /** She pulls at what is stuck, harder and harder: 0 to 1. */
    private static double tugs(double since, double open) {
        return soft((since - open * .3) / (open * .4))
                * Math.max(0, Math.sin(since * .55))
                * soft((open - since) / 3.0);
    }

    private void whips(Vine vine) {
        Lash lash = last(vine.side);
        if (lash == null) {
            vine.hold(10, clock, 12, idle(vine));
            return;
        }
        int since = fight.now() - lash.hit();
        boolean sticks = lash == fight.lash && fight.lashed == fight.lashes;
        int lies = sticks ? fight.open() : LIES;
        if (since < -COMES) vine.hold(lash.born(), clock, 13, raised(vine.side).moved(0, .25 * wave(.9, 0), 0));
        else if (since <= 0) vine.strikes(-lash.born(), clock, COMES, landed(lash, 0));
        else if (since < lies) vine.hold(11, clock, 1, landed(lash, sticks ? .35 * tugs(since, lies) : 0));
        else vine.hold(12, clock, 14, idle(vine));
    }

    /** Both fists go up, and down into the ground. */
    private Stance spikes(int t) {
        int left = fight.impact() - t;
        if (left > COMES) {
            double back = soft(t / 12.0);
            both(20, 13, side -> raised(side, 6.2, 11.6 + .2 * wave(.9, side), 1.8));
            return face(petals(stance(.6), between(cap(), FLOWER, .5 * back)), 1, .26, .3 * back)
                    .add("trunk", -.16 * back, 0, 0)
                    .add("stem", -.05 * back, 0, 0);
        }
        if (left >= 0) {
            double k = drop(1 - left / (double) COMES);
            for (Vine vine : vines) vine.strikes(21, clock, COMES, dug(vine.side));
            return face(petals(stance(.6), between(cap(), FLOWER, .5 * (1 - k))), 1, .3, .3 + .7 * k)
                    .add("trunk", mix(-.16, .22, k), 0, 0)
                    .add("stem", mix(-.05, .08, k), 0, 0);
        }
        int since = -left, rings = fight.awakened() ? 3 : 1, over = MatronFight.EACH * (rings - 1) + 12;
        double shakes = .04 * Math.sin(t * 2.2) * (since < over ? 1 : 0), out = soft((since - over) / 12.0);
        both(
                since < over ? 22 : 23,
                since < over ? 1 : 14,
                side -> since < over ? dug(side).moved(0, -.12 * Math.abs(Math.sin(t * .9)), 0) : idle(side, clock));
        return face(petals(stance(.6), cap()), 1, .26, .8 * (1 - out))
                .add("trunk", mix(.18, 0, out) + shakes, 0, shakes)
                .add("stem", mix(.06, 0, out), 0, 0);
    }

    /** She stirs the air like a witch her brew, and lets go of it. */
    private Stance dances(int t) {
        int left = fight.impact() - t;
        if (left > 3) {
            both(30, 12, side -> {
                double round = clock * .34 + (side > 0 ? 0 : Math.PI);
                return pose(
                        at(side, 3.9 + 1.1 * Math.cos(round), 5.2 + 1.1 * Math.sin(round), 5.4),
                        at(side, -.35, .75, .5),
                        at(side, 5.8, 3.6, 0),
                        at(side, 6.2, 2.6, 3.8));
            });
            return face(petals(stance(1), cap()), .8, .16, .25 + .15 * wave(.5, 0))
                    .add("trunk", .06, .05 * wave(.34, 0), .06 * wave(.34, 1.5));
        }
        both(31, 5, side -> raised(side, 6.8, 9.4, 4).moved(0, .3 * wave(.4, side), 0));
        double after = soft(-left / 8.0);
        return part(
                31,
                t,
                4,
                face(petals(stance(1), between(FLOWER, cap(), after)), 1, .24, 1 - .7 * after)
                        .add("trunk", -.14 * (1 - after), 0, 0));
    }

    /** All the air of the glade, and out with it again. */
    private Stance breathes(int t) {
        int left = fight.impact() - t, since = -left;
        if (left > 0) {
            double full = soft((t - fight.inhaled) / Math.max(1.0, fight.impact() - fight.inhaled - 6.0));
            double blows = drop((4 - left) / 4.0), shakes = .02 * full * Math.sin(t * 1.9);
            both(40, 14, side -> wide(side, 1.2 * full, -1.8 * full));
            Stance s = face(petals(stance(1 - .4 * full), between(cap(), FLOWER, .7 * full)), .9, .3, .35 + .65 * full);
            return part(
                    fight.inhaled,
                    t,
                    8,
                    s.add("trunk", mix(-.34 * full, .20, blows) + shakes, 0, shakes)
                            .add("stem", mix(-.10 * full, .10, blows), 0, 0));
        }
        if (since < 12) {
            both(41, 6, side -> wide(side, 2.4, -3));
            return face(petals(stance(.5), between(ROOF, SPREAD, .5)), 1, .3, 1)
                    .add("trunk", .20 + .03 * Math.sin(t * 2.3), 0, .03 * Math.sin(t * 1.7))
                    .add("stem", .10, 0, 0);
        }
        // She coughs until there is nothing left to cough.
        double cough = Math.max(0, Math.sin((since - 12) * .5)), out = soft((since - fight.open()) / 8.0);
        both(
                42,
                12,
                side -> limp(side).towards(idle(side, clock), .35 + .65 * out).moved(0, .5 * cough, 0));
        return part(
                42,
                t,
                8,
                face(petals(stance(.4), cap()), .1 + .9 * out, mix(-.28, .2, out), (.25 + .7 * cough) * (1 - out))
                        .add("trunk", (.16 + .20 * cough) * (1 - out), 0, 0)
                        .add("stem", .06 * (1 - out), 0, 0));
    }

    /** She shakes her daughters out of her cap. */
    private Stance swarms(int t) {
        double shakes = soft(t / 8.0) * soft((44 - t) / 8.0);
        both(50, 12, side -> raised(side, 6.6, 9.8 + .8 * wave(.7, side), 1.4));
        return face(petals(stance(.5), between(cap(), SPREAD, shakes)), 1, .2, .5 * shakes)
                .add("cap", 0, .28 * shakes * Math.sin(t * .7), .10 * shakes * Math.sin(t * .7 + 1))
                .add("trunk", -.08 * shakes, .12 * shakes * Math.sin(t * .7 - .5), 0);
    }

    // ---------------------------------------------------------------- her feats

    /** She calls the rain down; in the last shower her cap is the only roof there is. */
    private Stance rains(int t) {
        double calls = soft(t / 16.0);
        if (fight.shower >= fight.showers) {
            both(63, 14, side -> idle(side, clock));
            return part(3, t, 12, face(petals(stance(1), cap()), .8, 0, .2));
        }
        boolean last = fight.last() && t >= CLOUDS;
        int since = fight.since();
        double pours = since >= WARNS ? 1 : soft((since - WARNS + 8) / 8.0);
        both(
                last ? 62 : 60,
                14,
                side -> last
                        ? wide(side, .8 + .4 * wave(.12, side), 1)
                        : raised(
                                side,
                                7 + .8 * wave(.11, side),
                                11.4 - 2.6 * pours + .5 * wave(.2, side),
                                1.4 + 1.6 * pours + .8 * wave(.11, side + 1.5)));
        // Her cap goes up and down like something that pumps.
        double pumps = .5 + .5 * wave(.16, 0);
        if (last)
            // She holds quite still: whoever is under it must know where it ends.
            return part(2, t, 14, face(petals(stance(0), ROOF), .8, .3, .35).add("trunk", 0, .5 * looks, 0));
        return part(
                1,
                t,
                14,
                face(
                                petals(stance(.2), between(cap(), FLOWER, .6 * calls * pumps * (1 - pours))),
                                1,
                                .1,
                                .3 + .4 * pours)
                        .add("trunk", -.20 * calls, .10 * wave(.11, 0), .05 * wave(.11, 1)));
    }

    /** Under her folded cap nothing hurts her, and she drinks. */
    private Stance drinks(int t) {
        double folds = drop(t / (FOLDS - 6.0)), drinks = .5 + .5 * wave(.17, 0);
        if (t < fight.impact() || t < TIME) both(70, 18, side -> dug(side).moved(side * .5, 0, -1.6));
        if (t < TIME) {
            // Whatever she drinks runs up in her.
            double jolts = nods.pulled(0, .2, .8);
            return face(petals(stance(0), between(cap(), FOLDED, folds)), 1 - folds, .1, 0)
                    .hips(0, .5 * drinks * folds, 0)
                    .add("stem", .02 * drinks + jolts, 0, .02 * wave(.085, 0))
                    .add("cap", .03 * drinks, 0, .03 * wave(.17, 1));
        }
        int left = fight.impact() - t;
        if (left > 0) {
            double full = soft((t - TIME) / 26.0);
            double shakes = .05 * full * Math.sin(t * 2.3);
            size = 1 + .10 * full;
            return face(petals(stance(0), between(FOLDED, SPREAD, -.06 * full)), 0, .3, 0)
                    .add("stem", 0, 0, shakes)
                    .add("cap", 0, 0, -shakes);
        }
        double after = soft((-left - 6) / 10.0);
        size = mix(1.1, 1, soft(-left / 6.0));
        both(71, 5, side -> raised(side, 7.4, 10.4, 2.4));
        return part(
                7,
                t,
                3,
                face(petals(stance(.4), between(FLOWER, cap(), after)), 1, .3, 1 - .6 * after)
                        .add("trunk", -.12 * (1 - after), 0, 0));
    }

    /** She coughs the plague on somebody, and enjoys what comes next. */
    private Stance plagues(int t) {
        if (fight.ill < 0) {
            double coughs = fight.round == 0 ? soft(t / 8.0) : .6;
            double up = Math.max(0, Math.sin(t * .42)) * coughs;
            both(80, 12, side -> wide(side, .6 * up, 1));
            return part(
                    8,
                    t,
                    8,
                    face(petals(stance(1), cap()), .7, .1, .2 + .7 * up).add("trunk", -.10 * coughs + .24 * up, 0, 0));
        }
        int since = fight.now() - fight.infected;
        if (since < 9) {
            // Out with it.
            both(81, 5, side -> wide(side, 1.6, -2));
            return part(
                    9,
                    t,
                    3,
                    face(petals(stance(1), FLOWER), 1, .3, 1).add("trunk", .22 * soft((9 - since) / 5.0), 0, 0));
        }
        // She laughs.
        double laughs = Math.abs(Math.sin(t * .28));
        both(
                82,
                12,
                side -> pose(
                        at(side, 5, 4.9 + 1.1 * Math.max(0, Math.sin(t * .28 + (side > 0 ? 0 : Math.PI))), 4.6),
                        at(side, -.2, -.55, .8),
                        at(side, 5.6, 4, 0),
                        at(side, 6.6, 7.2, 1)));
        return part(
                10,
                t,
                8,
                face(petals(stance(1), cap()), .7, .24, .25 + .35 * laughs)
                        .add("trunk", -.05 - .07 * laughs, 0, .05 * wave(.14, 0))
                        .hips(0, .35 * laughs, 0));
    }

    /** Her cap folds once more, and what opens is no toadstool any longer. */
    private Stance rages(int t) {
        if (t < BURST) {
            double full = soft(t / (BURST - 4.0)), shakes = (.02 + .06 * full) * Math.sin(t * 2.3);
            size = 1 + .08 * full;
            both(
                    90,
                    12,
                    side -> pose(
                            at(side, 2.6, 4.6 + .2 * Math.sin(t * 2.1), 5),
                            at(side, -.85, .1, .4),
                            at(side, 6.4, 4, 1),
                            at(side, 6.8, 4.2, 4.4)));
            return face(petals(stance(.3), between(SPREAD, FOLDED, .75 * full)), .1, .3, .2)
                    .add("trunk", .20 * full + shakes, 0, shakes)
                    .add("stem", 0, 0, -shakes);
        }
        int k = t - BURST;
        double roars = soft((28 - k) / 8.0), shakes = .05 * roars * Math.sin(t * 2.4);
        size = 1 + .08 * Math.exp(-k * .3);
        both(91, 5, side -> raised(side, 7.6, 11.4, 2.4).moved(0, .3 * wave(.8, side), 0));
        double[] cap = between(FLOWER, HALF, 1 - roars);
        return part(
                1,
                t,
                3,
                face(petals(stance(.6), cap), 1, .3, roars)
                        .add("trunk", -.18 * roars + shakes, 0, shakes)
                        .add("stem", -.05 * roars, 0, 0));
    }

    /** Everything about her hangs down. */
    private Stance withers(int t) {
        boolean dry = fight.dazed > 1.4;
        int left = fight.length() - t;
        double ends = soft((14 - left) / 14.0);
        double deep = (dry ? 1 : .6) * soft(t / 9.0) * (1 - ends), nod = nods.pulled(0, .12, .86);
        both(ends > 0 ? 101 : 100, ends > 0 ? 13 : 10, side -> ends > 0 ? idle(side, clock) : limp(side));
        return face(
                        petals(stance(1 - deep), between(cap(), WITHERED, deep)),
                        mix(1, .16, deep),
                        mix(.2, -.3, deep),
                        .35 * deep)
                .add("stem", .15 * deep, 0, .09 * deep + .02 * wave(.06, 0))
                .add("trunk", .28 * deep + nod, 0, .12 * deep + .03 * wave(.06, 1))
                .add("cap", .22 * deep, 0, .12 * deep);
    }

    // ---------------------------------------------------------------- everything together

    @Override
    Stance hold(Act act, int t) {
        for (Vine vine : vines) vine.grown = 1;
        if (act != Act.WHIP) fromRight = fromLeft = null;
        return switch (act) {
            case ENTER -> enters(t);
            case WHIP -> whips(t);
            case SPIKES -> spikes(t);
            case FAIRY -> dances(t);
            case BREATH -> breathes(t);
            case SWARM -> swarms(t);
            case RAIN -> rains(t);
            case ROOTS -> drinks(t);
            case PLAGUE -> plagues(t);
            case RAGE -> rages(t);
            case STUN -> withers(t);
            case WATCH -> {
                both(0, 12, side -> idle(side, clock));
                yield face(petals(stance(1), cap()), 1, .16, .06 + .05 * wave(.11, 0));
            }
        };
    }

    @Override
    Stance falls(int t) {
        if (t < SCREAMS) {
            double k = soft(t / 5.0), shakes = .07 * Math.sin(t * 2.4);
            both(110, 6, side -> raised(side, 7, 11, 1));
            Stance s = face(petals(stance(0), FLOWER), 1, -.3, 1)
                    .add("trunk", -.24 * k, shakes, shakes)
                    .add("stem", -.06 * k, 0, 0);
            return shown == null ? s : blend(shown, s, (float) k);
        }
        double dry = soft((t - SCREAMS) / 22.0), sinks = soft((t - SHRINKS) / (double) (VANISHES - SHRINKS));
        both(111, 20, side -> limp(side));
        for (Vine vine : vines) vine.grown = 1 - soft((t - SHRINKS + 10) / 26.0);
        size = Math.max(.02, 1 - .98 * sinks);
        double[] cap = between(FLOWER, new double[] {.95, 1.1}, dry);
        return face(petals(stance(0), cap), mix(1, 0, dry), -.3, mix(1, .2, dry))
                .add("stem", .30 * dry, 0, .16 * dry)
                .add("trunk", mix(-.24, .42, dry), 0, .20 * dry)
                .add("cap", .30 * dry, 0, .16 * dry);
    }

    @Override
    void shake(Stance s, float jolt) {
        s.add("trunk", -.5 * jolt, 0, .35 * jolt).add("cap", .7 * jolt, 0, -.3 * jolt);
        hangs(s);
        // Her cap does not nod as far as her head, or it would hide her face from everybody before her.
        float[] stem = s.angles("stem");
        s.add("cap", -.55 * Math.max(0, s.angles("trunk")[0] + stem[0]), 0, 0);
        Quaternionf bent = new Quaternionf().rotateY(stem[1]).rotateX(stem[0]).rotateZ(stem[2]);
        Quaternionf body = new Quaternionf().rotateY((float) yaw);
        for (Vine vine : vines) {
            Vector3f shoulder =
                    bent.transform(new Vector3f(vine.side * ASIDE, UP, .3f)).add(0, JOINT + (float) (s.y / UNITS), 0);
            vine.solve(shoulder, body, (float) y, (float) size);
        }
    }

    /** Her hair and the edge of her cap come after the rest of her. */
    private void hangs(Stance s) {
        float[] stem = s.angles("stem"), trunk = s.angles("trunk");
        double ahead = stem[0] + trunk[0], aside = stem[2] + trunk[2];
        double fastAhead = ahead - leanedAhead, fastAside = aside - leanedAside;
        leanedAhead = ahead;
        leanedAside = aside;
        double back = Math.clamp(swayAhead.pulled(-2.4 * fastAhead - .5 * ahead, .10, .82), -.5, .5);
        double over = Math.clamp(swayAside.pulled(-2.4 * fastAside - .6 * aside, .10, .82), -.4, .4);
        for (String hair : List.of("hair_r", "hair_l", "tress"))
            s.set(hair, back + .03 * wave(.08, hair.length()), 0, over + .03 * wave(.06, hair.length()));
        for (int i = 0; i < 8; i++)
            s.add("petal" + (i + 1), Math.clamp(.9 * fastAhead * Math.cos(i * Math.PI / 4), -.2, .2), 0, 0);
    }

    /** Something heavy has come down: the petals of her cap flap. */
    void thuds(double hard) {
        flaps.kicked(hard);
    }

    /** Somebody has cut one of her roots. */
    void jolts(double hard) {
        nods.kicked(hard);
    }

    /** Where a fist is, in blocks from the middle of the arena. */
    Vector3f fist(int side) {
        return new Vector3f((side > 0 ? right : left).fist);
    }
}
