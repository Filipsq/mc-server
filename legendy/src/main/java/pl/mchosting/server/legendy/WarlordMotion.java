package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.CAMP;

import org.joml.Vector3f;
import pl.mchosting.server.legendy.WarlordFight.Act;
import pl.mchosting.server.legendy.WarlordFight.Drum;
import pl.mchosting.server.legendy.WarlordFight.Rush;
import pl.mchosting.server.legendy.WarlordFight.Trunk;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;
import pl.mchosting.server.legendy.rig.Stance.Foot;
import pl.mchosting.server.legendy.rig.Stance.Grip;

/**
 * How the goblin king moves about his camp, on two feet that stay where they come down. As long as his axe lies on his
 * shoulder nothing happens; whenever he takes it off, something is about to. The {@link WarlordFight} says what he does
 * and when.
 */
final class WarlordMotion extends DuelMotion<Act> {
    /** Ticks of his end: when his knees give way, when he loses the crown, and when he is as small as he used to be. */
    static final int KNEELS = 12, LOSES = 24, SMALL = 44, ENDS = 70;
    /** Ticks he is on his way from the throne to the ground of the yard, head over heels. */
    static final int TUMBLES = 15;

    /** Height of an ankle over the floor, in units. */
    private static final float ANKLE = 1.4f;
    /** Half his height, in blocks: around this he turns when he is thrown through the air. */
    private static final double WAIST = 2.7;
    /** How far he spins with his axe in a tick. */
    private static final double SPIN = .62;

    private final WarlordFight fight;
    private final Rig rig;

    /** The way he looked a tick ago, and units he has gone in this tick, less than 0 for backwards. */
    private double faced, pace;
    /** Steps he has gone, how much of them is seen, and how much of it is running. */
    private double steps, treads, runs;

    /** The foot that has come down in this tick: 1 the right one, -1 the left one, else 0. */
    private int trod;

    /** How far he has turned with his axe. */
    private double spun;
    /** The fight may make up its mind in one tick; he turns round before the eyes of everybody, this much at most. */
    private static final double TURNS = .42;

    /** What he still has to turn. */
    private double late;
    /** Whether he is falling from his throne. */
    private boolean tumbles;
    /** How many drums were whole a tick ago, and how angry he is that there are fewer now. */
    private int whole;

    private double anger;

    /** What hangs on him and swings: his cloaks, his flag and his ears. */
    private final Loose cape = new Loose(), hem = new Loose(), flag = new Loose(), ears = new Loose();

    /** A part that follows whatever pulls at it, a little late and a little too far. */
    private static final class Loose {
        private double at, speed;

        double pulled(double to, double stiff, double drag) {
            speed = (speed + (to - at) * stiff) * drag;
            at += speed;
            return at;
        }
    }

    WarlordMotion(Rig rig, WarlordFight fight) {
        super(rig, fight, 0, ENDS);
        this.fight = fight;
        this.rig = rig;
        faced = fight.faces;
        x = fight.x;
        z = fight.z;
    }

    /** The foot that has come down in this tick: 1 the right one, -1 the left one, else 0. */
    int trod() {
        return trod;
    }

    /** Whether he moves so fast that the client has to follow every tick. */
    boolean hurries() {
        return Math.abs(pace) > 3 || spun != 0 || tumbles;
    }

    // ---------------------------------------------------------------- where he is

    /** How high the floor is under him: the mound of his throne, what is left of a trunk, or the yard. */
    private double ground(double px, double pz) {
        if (pz < CAMP.north - 1) return CampLair.MOUND;
        double high = 0;
        for (Trunk trunk : fight.trunks) {
            double far = Math.hypot(px - trunk.x, pz - trunk.z);
            if (!trunk.stands()) high = Math.max(high, CampLair.STUMP * soft((Lair.TRUNK + 1.2 - far) / 1.1));
        }
        return high;
    }

    @Override
    void place(Act act) {
        double dx = fight.x - x, dz = fight.z - z, ahead = dx * Math.sin(fight.faces) + dz * Math.cos(fight.faces);
        double turn = Math.IEEEremainder(fight.faces - faced, 2 * Math.PI);
        if (Math.abs(turn) > TURNS) {
            late = Math.IEEEremainder(late - turn, 2 * Math.PI);
            turn = 0;
        }
        double comes = Math.clamp(-.34 * late, -TURNS, TURNS);
        late += comes;
        pace = Math.hypot(dx, dz) > 3 ? 0 : Math.signum(ahead) * toX(Math.hypot(dx, dz));
        faced = fight.faces;
        x = fight.x;
        z = fight.z;
        y = ground(x, z);
        yaw = fight.faces + late + spun;
        pitch = roll = 0;
        treads(Math.abs(turn + comes));
    }

    private void treads(double turn) {
        double fast = Math.abs(pace);
        treads += (Math.min(1, fast / .35 + 9 * turn) - treads) * .3;
        if (treads < .02) treads = 0;
        runs += (Math.clamp((fast - 1.4) / 4.5, 0, 1) - runs) * .35;
        double before = steps;
        steps += Math.signum(pace == 0 ? 1 : pace) * Math.max(fast * stands() / stride(), turn * 1.1);
        trod = treads < .25
                ? 0
                : Math.floor(steps) > Math.floor(before)
                        ? 1
                        : Math.floor(steps + .5) > Math.floor(before + .5) ? -1 : 0;
    }

    /** Units he goes while a foot stands: longer ones when he runs, and then it stands for a shorter time. */
    private double stride() {
        return mix(13, 25, runs);
    }

    private double stands() {
        return mix(.6, .38, runs);
    }

    /** His feet go with him wherever the act takes him. */
    private Stance walks(Stance s) {
        return s.feet(walks(s.right, 0), walks(s.left, .5));
    }

    private Foot walks(Foot foot, double late) {
        return foot.move(0, 0, (float) (-.8 * treads * foot.z()))
                .step(steps + late, (float) stride(), (float) stands(), (float) treads, mix(4.2, 7, runs));
    }

    /** He is in the air from one tick to another, on his way from where the act began. */
    private void flies(double t, double from, double to, double endX, double endZ, double high) {
        if (t <= from || t >= to) return;
        double k = (t - from) / (to - from);
        y = mix(ground(fight.fromX, fight.fromZ), ground(endX, endZ), k) + 4 * high * k * (1 - k);
    }

    // ---------------------------------------------------------------- how he holds himself

    private static Stance stance(Foot right, Foot left) {
        Stance s = new Stance(right, left);
        s.arms = true;
        return s.elbows(.75, -.35, -.5).foreFeet(hand(18, 11, 3), hand(-18, 11, 3));
    }

    private static Foot sole(double x, double z, double way) {
        return new Foot((float) x, ANKLE, (float) z, 0, (float) way);
    }

    private static Foot hand(double x, double y, double z) {
        return new Foot((float) x, (float) y, (float) z, 0, 0);
    }

    /** Bends his back by so much in all, turns it to his right and leans it. */
    private static Stance back(Stance s, double bend, double turn, double lean) {
        return s.set("hips", .22 * bend, .25 * turn, .3 * lean)
                .set("spine", .36 * bend, .33 * turn, .35 * lean)
                .set("chest", .42 * bend, .42 * turn, .35 * lean);
    }

    private static double bent(Stance s, int angle) {
        return s.angles("hips")[angle] + s.angles("spine")[angle] + s.angles("chest")[angle];
    }

    /** Holds his head so that he looks up or down by so much in all, however his back is bent. */
    private static Stance head(Stance s, double down, double turn, double lean, double jaw) {
        return s.set("head", down - bent(s, 0), turn, lean).set("jaw", jaw, 0, 0);
    }

    /** Where the middle of the axe is and how it is turned, seen from his feet. */
    private static Stance axe(Stance s, double ax, double ay, double az, double pitch, double yaw, double roll) {
        return s.shift("axe", ax - s.x, ay - s.y, az - s.z).set("axe", pitch, yaw, roll);
    }

    /** Both hands on the axe. */
    private static Stance grips(Stance s, double right, double left) {
        return s.hold(new Grip("axe", (float) right), new Grip("axe", (float) left));
    }

    /** The axe in his right hand, and the left one free. */
    private static Stance grips(Stance s, double right, Foot left) {
        s.hold(new Grip("axe", (float) right), null);
        return s.foreFeet(s.foreRight, left);
    }

    /** His right hand does not let go of the axe; the left one finds its way to it and away from it on its own. */
    @Override
    Stance blend(Stance from, Stance to, float k) {
        Stance s = from.towards(to, k);
        s.gripRight = slides(from.gripRight, to.gripRight, k);
        s.gripLeft = slides(from.gripLeft, to.gripLeft, k);
        if (s.gripRight == null) s.foreRight = wrist(from, 1).towards(wrist(to, 1), k);
        if (s.gripLeft == null) s.foreLeft = wrist(from, -1).towards(wrist(to, -1), k);
        return s;
    }

    private static Grip slides(Grip from, Grip to, float k) {
        return from == null || to == null ? null : new Grip("axe", (float) mix(from.along(), to.along(), k));
    }

    private Foot wrist(Stance s, int side) {
        if ((side > 0 ? s.gripRight : s.gripLeft) == null) return side > 0 ? s.foreRight : s.foreLeft;
        Vector3f at = rig.solve(s)[rig.index(side > 0 ? "paw_r" : "paw_l")].at();
        return hand(at.x, at.y, at.z);
    }

    /** Which way whoever he looks at is, seen from the way he stands. */
    private double looks() {
        return Math.clamp(Math.IEEEremainder(Math.atan2(lookX - x, lookZ - z) - yaw, 2 * Math.PI), -1.1, 1.1);
    }

    /** How far he has to look down at them. */
    private double looksDown() {
        return Math.atan2(3.2 + y, Math.max(3, Math.hypot(lookX - x, lookZ - z)));
    }

    /** Slow waves that never stop: he breathes, and he is never quite still. */
    private double breath() {
        return Math.sin(fight.now() * .075);
    }

    private double sways() {
        return Math.sin(fight.now() * .033);
    }

    // ---------------------------------------------------------------- between the blows

    /** The axe on his shoulder, the other arm swings: nothing comes yet. */
    private Stance strolls() {
        double a = treads, w = 2 * Math.PI * steps, side = Math.sin(w + .4), dip = Math.cos(2 * w - .5);
        Stance s = stance(sole(7.4, -1.4, .3), sole(-7.4, 1.6, -.3));
        s.hips(1.2 * a * side + .5 * sways(), -1.9 + .3 * breath() - a * (.5 + .9 * dip), 0);
        back(s, .36 + .04 * breath() + .08 * a, -.05 - .24 * a * Math.cos(w), .10 * a * side);
        head(
                s,
                .8 * looksDown() - .04 * breath(),
                .75 * looks() + .16 * a * Math.cos(w),
                -.08 * a * side + .05 * sways(),
                .1 + .05 * breath());
        axe(s, 16 + .8 * a * side, 31.4 + .5 * breath() - 1.1 * a * dip, 5, -2.18 + .05 * a * dip, .06, 1.0);
        grips(
                s,
                -12,
                hand(-18 + .6 * side, 11 + .5 * breath() + 1.2 * a * Math.abs(Math.cos(w)), 3 + 7 * a * Math.cos(w))
                        .pitched((float) (-.3 * a * Math.cos(w))));
        return walks(s);
    }

    /** Both hands on the axe: whatever he does with it begins like this. */
    private Stance ready() {
        Stance s = stance(sole(8.4, -3, .4), sole(-8.4, 3.4, -.4)).hips(0, -2.4, 0);
        back(s, .56 + .02 * breath(), -.22, 0);
        head(s, .8 * looksDown(), .7 * looks(), 0, .1);
        return grips(axe(s, 6, 14.6, 15, .3, 1.1, .2), 5, -8);
    }

    /** His horns before his feet, the axe drags behind him. */
    private Stance lowered() {
        Stance s = stance(sole(8.4, -9, .1), sole(-8.4, 6, -.1)).hips(0, -4.6, 2);
        back(s, 1.08 + .02 * breath(), 0, 0);
        head(s, 1.32, 0, 0, .3);
        return grips(axe(s, 21.5, 9, -7, .20, 2.75, 1.45), -8, hand(-18, 13, -8).pitched(.5f));
    }

    private Stance lowers(double low) {
        return blend(ready(), lowered(), (float) low);
    }

    // ---------------------------------------------------------------- the axe

    /** The axe behind his head, as high as he can reach. */
    private static Stance high(double shake) {
        Stance s = stance(sole(8, -5, .3), sole(-8, 5, -.3)).hips(0, -1, -3);
        back(s, -.32 + shake, 0, 0).elbows(.9, .1, .3);
        head(s, .12, 0, 0, .45);
        return grips(axe(s, 0, 45, -6, -2.3 + shake, 0, 0), 5, -8);
    }

    /** The blade in the ground before him. */
    private static Stance hit() {
        Stance s = stance(sole(8, -7, .3).pitched(.4f), sole(-8, 7, -.3)).hips(0, -5, 4);
        back(s, 1.05, 0, 0);
        head(s, .45, 0, 0, .3);
        return grips(axe(s, 0, 12, 28, .42, 0, 0), 5, -8);
    }

    /** From the one to the other: the axe goes ahead first and then down, or it would go through his head. */
    private Stance swings(double t) {
        float k = drop(t);
        double way = k * Math.PI / 2;
        Stance high = high(0), hit = hit(), s = blend(high, hit, k);
        return axe(s, 0, mix(12, 45, Math.cos(way)), mix(-6, 28, Math.sin(way)), mix(-2.3, .42, k), 0, 0);
    }

    /** He pulls at an axe that is stuck, harder and harder: 0 to 1. */
    private static double tugs(double since, double open) {
        return soft((since - open * .3) / (open * .4)) * Math.max(0, Math.sin(since * .55));
    }

    private Stance chops(int t) {
        int k = t - fight.lifted, warn = fight.impact() - fight.lifted, left = fight.impact() - t;
        if (fight.chopped == fight.chops) {
            int since = t - fight.impact(), open = fight.open();
            double tug = tugs(since, open);
            Stance s = hit();
            s.move(0, 1.2 * tug, -2.4 * tug);
            back(s, 1.05 - .18 * tug, .05 * Math.sin(since * .4), .06 * tug);
            head(s, .45 - .3 * tug, 0, .12 * tug * Math.sin(since * .7), .3 + .4 * tug);
            axe(s, 0, 11 + .5 * tug, 27.6, .46 - .05 * tug, .03 * Math.sin(since * .55), 0);
            return since < open ? s : blend(s, strolls(), soft((since - open) / 12.0));
        }
        double up = Math.min(warn * .55, 12);
        if (k < up) return walks(blend(fight.chopped == 0 ? strolls() : hit(), high(0), soft(k / up)));
        if (left > 5) return high(.025 * Math.sin(t * 2.2));
        return swings((5 - left) / 5.0);
    }

    /**
     * The axe flat over the floor, all the way round before him.
     *
     * @param way where it points, seen from the way he stands
     */
    private Stance sweeps(double way, double low) {
        Stance s = stance(sole(10, -2, .5), sole(-10, 3, -.5)).hips(0, -4.5, 0);
        back(s, .44, .42 * way, 0);
        head(s, .35, -.2 * way, 0, .4);
        double arms = .60 * way;
        axe(s, 14 * Math.sin(arms), 19 - 5 * low, 14 * Math.cos(arms), .34 + .22 * low, .74 * way, -1.45 + .5 * low);
        return grips(s, 0, -9);
    }

    private Stance sweeps(int t) {
        int k = t - fight.impact(), open = fight.open();
        double back = -WarlordFight.ROUND, way;
        if (k < -4) way = 2.3 * soft(t / (fight.impact() - 9.0)) + .03 * Math.sin(t * 2.1);
        else way = mix(2.3, back, soft((k + 4) / 8.0));
        turns(.26 * way);
        if (k < -4) {
            Stance s = blend(lowers(0), sweeps(way, 0), soft(t / 9.0));
            return s.move(0, -1.5 * soft(t / 12.0), 0);
        }
        if (k < 5) return sweeps(way, soft((k - 1) / 4.0));
        // The weight of the axe has pulled him round, and now it sits in the ground behind his left foot.
        double tug = tugs(k, open);
        Stance s = sweeps(back + .12 * tug, 1);
        s.move(1.5 * tug, .8 * tug, 0);
        back(s, .62 - .1 * tug, .42 * back, -.10 + .06 * tug);
        head(s, .5, .3 + .1 * Math.sin(k * .5), .1 * tug, .3 + .3 * tug);
        turns(.26 * back * (1 - soft((k - open) / 12.0)));
        return k < open ? s : blend(s, strolls(), soft((k - open) / 12.0));
    }

    private void turns(double way) {
        yaw += way;
    }

    /** The axe held out with both hands while he spins. */
    private Stance spins(double k) {
        double w = 2 * Math.PI * k;
        Stance s = stance(
                sole(7.5, 0, .5).move(0, (float) (2 * Math.max(0, Math.sin(w))), 0),
                sole(-7.5, 0, -.5).move(0, (float) (2 * Math.max(0, -Math.sin(w))), 0));
        s.hips(0, -3.4 + .5 * Math.sin(2 * w), -2);
        back(s, .10, .25, .05 * Math.sin(w));
        head(s, .1, .1, .06, .75);
        axe(s, 5, 19.5, 14.5, .12, .5, -1.5);
        return grips(s, 4, -6);
    }

    private Stance whirls(int t) {
        if (t < WarlordFight.SPINS) {
            double wind = soft((t - 10) / 10.0);
            turns(.45 * wind);
            Stance s = blend(lowers(.2), spins(0), soft((t - 8) / 10.0));
            return walks(s).move(0, -1.5 * wind, 0);
        }
        int since = t - fight.impact();
        if (since < 0) {
            double k = t - WarlordFight.SPINS;
            spun -= SPIN * Math.min(1, (k + 1) / 5);
            turns(.45 * (1 - soft(k / 6)));
            return spins(k / 9);
        }
        // Whatever stops him, he comes round to look at it.
        spun = since > 3 ? 0 : Math.IEEEremainder(spun, 2 * Math.PI) * (1 - since / 4.0);
        Stance s = part(
                1, t, fight.bitten == null ? 8 : 3, fight.bitten == null ? dizzy(since) : bites(since, fight.open()));
        return since < fight.open() ? s : blend(s, strolls(), soft((since - fight.open()) / 12.0));
    }

    /** The axe sits in a trunk, and he hangs on to it. */
    private Stance bites(int since, int open) {
        double tug = tugs(since, open), hits = Math.exp(-since * .3) * Math.sin(since * 1.4);
        Stance s = stance(sole(9, -4, .5), sole(-9, 7, -.4)).hips(0, -3.4 - 1.2 * tug, 4 - 5 * tug);
        back(s, .30 - .42 * tug, .30, .04 * hits);
        head(s, .3 - .25 * tug, -.25, .10 * Math.sin(since * .7) * tug, .2 + .5 * tug);
        axe(s, 9, 19.5 + hits, 20, .05 + .03 * tug, .85 + .03 * hits, -1.4);
        return grips(s, -1, -10);
    }

    /** Everything goes round before his eyes; he holds himself up on the axe. */
    private Stance dizzy(int since) {
        double w = since * .26, faint = Math.exp(-since * .02);
        Stance s = stance(sole(9, -2, .5), sole(-9, 4, -.5));
        s.hips(2.2 * Math.sin(w) * faint, -4.5, 2 * Math.cos(w) * faint);
        back(s, .72 + .10 * Math.cos(w), .12 * Math.sin(w), .24 * Math.sin(w) * faint);
        head(s, .5 + .22 * Math.cos(w + .8), .35 * Math.sin(w + .8), .3 * Math.sin(w), .45);
        axe(s, 5, 13, 22, .62, .15, .1);
        return grips(s, -4, -12);
    }

    // ---------------------------------------------------------------- the charge

    /** The whole of him is so far behind his place that his horns are where the lane says. */
    private static final double SET_BACK = -14;

    private Stance moved(Stance s, double ahead) {
        s.move(0, 0, ahead);
        s.feet(s.right.move(0, 0, (float) ahead), s.left.move(0, 0, (float) ahead));
        return s.foreFeet(s.foreRight.move(0, 0, (float) ahead), s.foreLeft.move(0, 0, (float) ahead));
    }

    private Stance charges(int t) {
        int now = fight.now();
        Rush rush = fight.rush;
        if (fight.leapt >= 0 && t >= fight.leapt)
            return part(-1, t, 5, slams(t - fight.leapt, WarlordFight.NOVA, 10, 11));
        if (rush == null || t < fight.fixes)
            return part(10 * fight.set, t, 10, paws(t - fight.set, fight.fixes - fight.set));
        int part = 10 * fight.set;
        if (now <= rush.leaves()) {
            // He draws himself back like a bow.
            double k = soft((t - fight.fixes) / 9.0), all = rush.leaves() - now, shake = .015 * Math.sin(t * 2.4);
            Stance s = moved(lowered(), SET_BACK * k - 3.5 * k * (all < 4 ? all / 4 : 1));
            s.add("chest", shake, 0, shake).add("jaw", .2 * k, 0, 0);
            return part(part + 1, t, 8, s);
        }
        if (now <= rush.ends()) return part(part + 2, t, 3, gallops());
        int since = now - rush.ends();
        if (rush.into() != null) return part(part + 3, t, 2, rams(since, fight.open()));
        return part(part + 4, t, 4, brakes(since));
    }

    /** One hoof scrapes the ground while he looks for somebody to run down. */
    private Stance paws(int k, int aims) {
        double low = soft(k / 18.0) * .62, c = k % 15 / 15.0, on = soft((k - 4) / 6.0);
        // The scrape itself is slow, the way back is a quick one through the air.
        double along = c < .6 ? mix(5, -9, soft(c / .6)) : mix(-9, 5, soft((c - .6) / .4));
        double up = c < .6 ? 0 : 3.4 * Math.sin((c - .6) / .4 * Math.PI);
        Stance s = lowers(low);
        s.right = s.right.move(0, (float) (up * on), (float) (along * on)).pitched((float) ((c < .6 ? .25 : .5) * on));
        s.add("chest", .05 * on * Math.sin(c * 2 * Math.PI), 0, 0)
                .add("head", -.08 * on * Math.sin(c * 2 * Math.PI + 1), 0, .1 * on * Math.sin(k * .21));
        s.move(-.8 * on, .5 * on * Math.sin(c * 2 * Math.PI), 0);
        return walks(s);
    }

    private Stance gallops() {
        double w = 2 * Math.PI * steps;
        Stance s = lowered();
        s.feet(sole(6.6, -8, .05), sole(-6.6, -8, -.05)).move(0, 1.4, 0);
        s.move(1.2 * Math.sin(w), 1.4 * Math.cos(2 * w - .6), 0);
        s.add("hips", .05 * Math.sin(2 * w), .10 * Math.cos(w), .05 * Math.sin(w))
                .add("chest", .05 * Math.sin(2 * w + .5), -.12 * Math.cos(w), 0);
        s.add("head", -.04 * Math.sin(2 * w), 0, 0).add("jaw", .35, 0, 0);
        // His feet are under him wherever he is set back to.
        Foot right = s.right.step(steps, (float) stride(), (float) stands(), 1, 7),
                left = s.left.step(steps + .5, (float) stride(), (float) stands(), 1, 7);
        s.feet(right, left);
        return moved(s, SET_BACK);
    }

    /** His horns are in a trunk, and they do not come out again. */
    private Stance rams(int since, int open) {
        // Everything behind his head still wants to go on.
        double thrown = Math.exp(-since * .22) * Math.cos(since * .42), tug = tugs(since, open), k = soft(since / 6.0);
        double twist = soft((since - 10) / 8.0) * Math.sin(since * .75);
        Stance s = lowered();
        s.feet(sole(8.6, -9, .3), sole(-8.6, mix(4, -4, k), -.3));
        s.hips(0, -5 + 5 * Math.max(0, thrown) - 1.5 * tug, 2 + 5 * thrown - 3 * tug);
        back(s, 1.0 + .20 * Math.max(0, thrown) - .08 * tug, .04 * twist, .07 * twist);
        head(s, 1.30 + .05 * tug, .10 * twist, .14 * twist, .35 + .35 * tug);
        axe(s, 22, 8.5 + 3 * Math.max(0, thrown), -5, .20, 2.6 + .1 * twist, 1.45);
        grips(s, -8, hand(-12, 15.5 + tug, 25).pitched(-1.2f));
        if (thrown > 0)
            s.feet(
                    s.right.move(0, (float) (4 * thrown), 0).pitched((float) (.7 * thrown)),
                    s.left.move(0, (float) (2.4 * thrown), 0).pitched((float) (.5 * thrown)));
        moved(s, SET_BACK);
        if (since < open) return s;
        // Out they come, and he nearly falls over backwards.
        double out = (since - open) / 12.0;
        Stance back = moved(lowers(0), -5);
        back.add("chest", -.5, 0, 0)
                .add("head", -.4, 0, .3 * Math.sin(since * 1.3))
                .add("jaw", .4, 0, 0);
        return blend(blend(s, back, soft(out * 2.6)), strolls(), soft(out * 1.6 - .6));
    }

    /** Nothing has stopped him: he digs his heels in. */
    private Stance brakes(int since) {
        double k = Math.exp(-since * .16);
        Stance s = stance(
                sole(8.5, mix(1, 11, k), .3).pitched((float) (-.45 * k)),
                sole(-8.5, mix(-1, 6, k), -.4).pitched((float) (-.35 * k)));
        s.hips(0, -3 - 3.5 * k, -2 - 4 * k);
        back(s, mix(.4, -.25, k), .2 * k, .12 * k * Math.sin(since * .8));
        head(s, .3, .4 * looks(), 0, .5 * k + .1);
        axe(s, 17, 22, 5, -.7, 1.0, .3);
        return grips(s, -4, hand(-22 - 3 * k, 22 + 7 * k, 6));
    }

    // ---------------------------------------------------------------- leaps

    private static Stance crouches(double k) {
        Stance s = stance(sole(9.4, -1.5, .4), sole(-9.4, 1.5, -.4)).hips(0, mix(-2.4, -8.6, k), -1.5 * k);
        back(s, mix(.5, 1.02, k), 0, 0);
        head(s, .25, 0, 0, .15);
        axe(s, 9, mix(15, 9, k), mix(14, 11, k), .25, .9, .2);
        return grips(s, 2, -9);
    }

    /** In the air, knees drawn up and the axe behind his head. */
    private static Stance soars(double k) {
        Stance s = high(0);
        s.hips(0, 0, -2);
        s.feet(
                new Foot(7.4f, (float) (ANKLE + 9 * k), (float) (-3 - 5 * k), (float) (.8 * k), .3f),
                new Foot(-7.4f, (float) (ANKLE + 6.4 * k), (float) (2 + 3 * k), (float) (.35 * k), -.3f));
        return s.add("jaw", .3, 0, 0);
    }

    /** He has come down on both feet and one fist. */
    private static Stance lands(double k) {
        Stance s = stance(sole(10.5, -4, .5), sole(-10.5, 4, -.5)).hips(0, -9.4 * k - 2 * (1 - k), 1);
        back(s, .4 + .72 * k, -.12, .06 * k);
        head(s, .2, .1, 0, .5);
        s.elbows(.8, .35, -.3);
        axe(s, 23, mix(22, 25, k), -3, -.85, 1.05, .4);
        return grips(s, -5, hand(-8, mix(14, 4.4, k), 15));
    }

    private Stance leaps(int t) {
        int impact = fight.impact(), from = WarlordFight.CROUCHES;
        flies(t, from, impact, fight.goalX(), fight.goalZ(), 6.2);
        if (t <= from) return walks(blend(lowers(0), crouches(1), soft(t / (from - 3.0))));
        if (t < impact) {
            double k = (t - from) / (double) (impact - from);
            Stance s = blend(crouches(0), soars(soft((k - .1) / .3)), soft(k / .22));
            return k < .74 ? s : blend(s, lands(.1), soft((k - .74) / .26));
        }
        return risen(t - impact, 30);
    }

    /** Up again after he has come down. */
    private Stance risen(int since, int ends) {
        Stance s = lands(since < 2 ? .8 + .2 * since : 1);
        return since < 9 ? s : blend(s, strolls(), soft((since - 9) / (ends - 9.0)));
    }

    /** The leap with which he shakes the whole yard: the axe comes down with him. */
    private Stance slams(int t, int impact, int from, double high) {
        flies(t, from, impact, 0, 0, high);
        if (t <= from) return blend(lowers(0), crouches(1), soft(t / (from - 2.0)));
        if (t < impact) {
            double k = (t - from) / (double) (impact - from);
            if (impact - t <= 5) return swings((5 - impact + t) / 5.0);
            return blend(crouches(0), soars(soft((k - .1) / .3)), soft(k / .22));
        }
        int since = t - impact;
        Stance s = hit().move(0, -2 * Math.exp(-since * .3), 0);
        return since < 8 ? s : blend(s, strolls(), soft((since - 8) / 12.0));
    }

    // ---------------------------------------------------------------- the bombs

    private Stance hurls(int t) {
        double k = (t - WarlordFight.FIRST) / (double) WarlordFight.EACH;
        int all = fight.awakened() ? 6 : 4;
        double on = soft(t / 8.0) * (1 - soft((t - WarlordFight.FIRST - all * WarlordFight.EACH) / 10.0));
        // 0 when a bomb leaves his hand; then down to his belt for the next one, and back over his shoulder.
        double c = k - Math.floor(k);
        Foot thrown = hand(-9, 33, 24).pitched(-1.9f),
                belt = hand(-12, 14, 9).pitched(-.3f),
                over = hand(-17, 45, -5).pitched(-3f);
        Foot left = c < .4
                ? thrown.towards(belt, soft(c / .4))
                : c < .8 ? belt.towards(over, soft((c - .4) / .4)) : over.towards(thrown, drop((c - .8) / .2));
        if (k < -.6 || k > all - .8) left = belt;
        double heave = c < .4 ? 1 - c / .4 : c < .8 ? -(c - .4) / .4 : (c - .8) / .2 * 2 - 1;
        Stance s = stance(sole(8.6, 4, .3), sole(-8.6, -4, -.3)).hips(0, -2.6, .8 * heave);
        back(s, .26 + .16 * heave, .30 * heave, .05 * heave);
        head(s, .5 * looksDown(), .7 * looks(), .06 * Math.sin(t * .5), .65);
        // The axe stands beside him on its spike.
        axe(s, 19, 24, 6, -1.5, 0, 0);
        grips(s, -2, left);
        return blend(strolls(), s, (float) on);
    }

    // ---------------------------------------------------------------- the throne

    /** He sits, one hand on the axe that stands beside him. */
    private Stance sits(Foot left) {
        Stance s = stance(sole(8, 6.5, .35), sole(-8, 7.5, -.35)).hips(0, -6.8 + .15 * breath(), -4.5);
        back(s, .16 + .03 * breath(), 0, .02 * sways());
        head(s, .7 * looksDown(), .8 * looks(), .04 * sways(), .1 + .04 * breath());
        s.set("cloth", -1.05, 0, 0);
        axe(s, 20.5, 24, 9, -Math.PI / 2, 0, 0);
        return grips(s, -1, left);
    }

    /** Left on the arm of the throne. */
    private static final Foot RESTS = hand(-20.5, 19.4, 3);

    /** He lifts the axe and lets it drop on its spike: 0 to 1. */
    private static Stance thumps(Stance s, double up) {
        float[] at = s.angles("axe");
        return s.shift("axe", at[3], at[4] + 6 * up, at[5]);
    }

    /** How high the axe is when it comes down in tick 0. */
    private static double heaved(double t) {
        return t < -12 || t > 0 ? 0 : t < -3 ? soft((t + 12) / 9) : 1 - drop((t + 3) / 3);
    }

    /** Up to the throne in one leap. */
    private Stance mounts(int t) {
        int from = WarlordFight.SETS_OUT, sits = WarlordFight.SITS;
        flies(t, from, sits, 0, WarlordFight.THRONE, 7);
        if (t <= from) return blend(lowers(0), crouches(1), soft(t / 8.0));
        if (t < sits) {
            double k = (t - from) / (double) (sits - from);
            Stance s = blend(crouches(0), soars(soft((k - .1) / .3)), soft(k / .22));
            return k < .7 ? s : blend(s, sits(hand(-23, 27, 8)), soft((k - .7) / .3));
        }
        return sits(RESTS);
    }

    private Stance drums(int t) {
        int horn = WarlordFight.HORN,
                time = WarlordFight.TIME,
                whole = (int) fight.drums.stream().filter(Drum::whole).count();
        if (whole < this.whole && t < time) anger = 1;
        this.whole = whole;
        anger = Math.max(0, anger - .022);
        if (t <= WarlordFight.SITS) return mounts(t);
        if (t >= time) {
            // Nobody has stopped the drums: he stands up and brings the axe down on the yard.
            int k = t - time, impact = 30;
            if (k < impact - 5)
                return part(
                        3,
                        t,
                        8,
                        k < 9 ? crouches(.5) : blend(crouches(.5), high(.02 * Math.sin(t * 2.2)), soft((k - 9) / 9.0)));
            return k <= impact ? part(3, t, 8, swings((k - impact + 5) / 5.0)) : hit();
        }
        Stance s = sits(RESTS);
        double beat = t < WarlordFight.BEGINS ? -100 : (t - WarlordFight.BEGINS) % WarlordFight.PULSE;
        double next = t < WarlordFight.BEGINS ? t - WarlordFight.BEGINS : beat - WarlordFight.PULSE;
        thumps(s, heaved(next));
        double nods = beat >= 0 ? Math.exp(-beat * .25) : 0;
        s.add("head", .16 * nods, 0, 0).add("chest", .04 * nods, 0, 0);
        // The horn that calls the drums is his own voice.
        double calls = soft((t - horn) / 5.0) * (1 - soft((t - horn - 24) / 10.0));
        if (calls > 0) s = blend(s, bellows(t, hand(-22, 46, 6)), (float) calls);
        return anger > 0 ? blend(s, shakesFist(t), soft(anger * 2.2)) : s;
    }

    /** Head thrown back, on his throne. */
    private Stance bellows(int t, Foot left) {
        double shake = .03 * Math.sin(t * 1.9);
        Stance s = sits(left);
        back(s, -.10 + shake, 0, 0);
        return head(s, -.75 + shake, 2 * shake, 0, 1.0 + shake);
    }

    private Stance shakesFist(int t) {
        Stance s = sits(hand(-16, 38 + 5 * Math.sin(t * .9), 15).pitched(-2.6f));
        back(s, .52, .12, 0);
        return head(s, .5, .6 * looks(), .08 * Math.sin(t * .9), .7);
    }

    private Stance sieges(int t) {
        if (t <= WarlordFight.SITS) return mounts(t);
        Stance s = sits(RESTS);
        double calls = soft((t - WarlordFight.SITS) / 4.0) * (1 - soft((t - WarlordFight.OPENS + 2) / 6.0));
        if (calls > 0) return blend(s, bellows(t, hand(-22, 46, 6)), (float) calls);
        if (t < WarlordFight.LAST) {
            // The arm goes up when he has chosen where, and down when the catapults have hit it.
            int k = (t - WarlordFight.OPENS) % WarlordFight.SALVO, down = WarlordFight.HEEDS;
            double up = soft(k / 9.0) * (1 - drop((k - down + 5) / 5.0));
            Stance points = sits(
                    hand(-17, 53, 8).pitched(-3.1f).towards(hand(-9, 30, 25).pitched(-1.7f), (float) (1 - up)));
            back(points, mix(.42, -.02, up), mix(.22, 0, up), 0);
            return head(points, mix(.42, .1, up), .5 * looks(), 0, mix(.75, .35, up));
        }
        // The last one was not aimed at all.
        int left = WarlordFight.LAST + WarlordFight.GREAT - t;
        double sees = soft((t - WarlordFight.LAST - 6) / 8.0), ducks = soft((13 - left) / 6.0);
        Stance looks = sits(RESTS);
        head(back(looks, -.06, 0, 0), -.85, .15 * Math.sin(t * .35), 0, .8);
        Stance hides = sits(hand(-9, 40, 14).pitched(-2.4f));
        head(back(hides, .55, 0, .1), .75, 0, .1 + .05 * Math.sin(t * 2), .6);
        return blend(blend(s, looks, (float) sees), hides, (float) ducks);
    }

    // ---------------------------------------------------------------- when he is beaten for a while, and when he is
    // not

    /** Sitting on the ground with the axe across his feet, stars before his eyes. */
    private Stance dazed(int t) {
        double w = t * .17;
        Stance s = stance(
                        sole(9.6, 11, .45).pitched(-.55f), sole(-9.6, 12.5, -.5).pitched(-.6f))
                .hips(0, -11.4, -4);
        back(s, .46 + .04 * Math.sin(w * 1.7), .05 * Math.sin(w), .10 * Math.sin(w));
        head(s, .62 + .13 * Math.cos(w), .30 * Math.sin(w), .22 * Math.sin(w + .9), .5);
        s.set("cloth", -1.15, 0, 0);
        axe(s, 17, 5, 8, .17, 1.15, 1.35);
        return grips(s, -6, hand(-19, 4.2, -5));
    }

    private Stance stunned(int t) {
        int ends = fight.length() - 14;
        if (t <= 1) tumbles = fight.z == WarlordFight.FOOT && fight.x == 0 && fight.faces == 0;
        Stance s = dazed(t);
        if (tumbles) {
            double k = t / (double) TUMBLES;
            if (k >= 1) tumbles = false;
            else {
                // Head over heels, around his own middle.
                double over = 2 * Math.PI * soft(k), high = mix(CampLair.MOUND, 0, k) + 4 * 3.4 * k * (1 - k);
                pitch = over;
                z = mix(WarlordFight.THRONE, WarlordFight.FOOT, k) - WAIST * Math.sin(over);
                y = high + WAIST * (1 - Math.cos(over));
                Stance flung = soars(1).hips(0, -1, 0);
                back(flung, .9, 0, 0);
                axe(flung, 21, 24, 8, -.4, .9, .3);
                grips(flung, -4, hand(-23, 36, 8));
                return blend(flung, s, soft((k - .7) / .3));
            }
        }
        double thud = Math.exp(-Math.max(0, t - (t < TUMBLES ? 8 : TUMBLES)) * .35);
        s.move(0, -.6 * thud, 0).add("chest", .2 * thud, 0, 0);
        return t < ends ? s : blend(s, strolls(), soft((t - ends) / 14.0));
    }

    /** Arms wide open, his head thrown back. */
    private static Stance roars(double t) {
        double shake = .035 * Math.sin(t * 1.9);
        Stance s = stance(sole(10, -3, .45), sole(-10, 3.5, -.45)).hips(0, -2.6, -1);
        back(s, -.30 + shake, 0, .4 * shake);
        head(s, -.62 + shake, 2 * shake, shake, 1.05 + shake).elbows(.6, -.6, -.4);
        axe(s, 27, 34 + 20 * shake, 4, -1.0, .75, .2);
        return grips(s, -3, hand(-27, 35 - 20 * shake, 5).pitched(-1.9f));
    }

    /** What is in the crown breaks out of him: he bends under it, and then he has it. */
    private Stance rages(int t) {
        double shake = .05 * Math.sin(t * 2.6) * soft(t / 10.0);
        Stance s = stance(sole(9, -3, .4), sole(-9, 3, -.4)).hips(0, -7.4, 0);
        back(s, .98 + shake, 0, shake);
        head(s, 1.0 + shake, .2 * shake, 2 * shake, .5);
        axe(s, 13, 24, 13, -1.45, 0, 0);
        grips(s, 1, hand(-8, 21 + 14 * shake, 19).pitched(-2.6f));
        int since = t - WarlordFight.BURST;
        if (since < 0) return blend(strolls(), s, soft(t / 10.0));
        Stance out = blend(s, roars(t), soft(since / 4.0));
        return since < 22 ? out : blend(out, strolls(), soft((since - 22) / 10.0));
    }

    // ---------------------------------------------------------------- the beginning and the end

    /** He has fallen asleep over his own drums, his chin on his fist. Then he sees who has come. */
    private Stance enters(int t) {
        int jumps = WarlordFight.JUMPS, down = WarlordFight.ALIGHTS, roar = WarlordFight.ROAR;
        flies(t, jumps, down, 0, -9.5, 5.5);
        if (t <= jumps) {
            Stance s = sits(hand(-6.5, 23.5, 7).pitched(-2.8f)).elbows(.75, -.6, .2);
            back(s, .42 + .02 * breath(), -.16, -.10);
            head(s, .55, .1, -.14, .06);
            double wakes = soft((t - 12) / 7.0), stands = soft((t - 27) / 9.0);
            Stance sees = sits(RESTS);
            head(sees, .1, 0, 0, .3 + .3 * Math.sin(t * .8));
            s = blend(s, thumps(sees, heaved(t - 26)), (float) wakes);
            return stands == 0 ? s : blend(s, crouches(soft((t - 35) / 7.0)), (float) stands);
        }
        if (t < down) {
            double k = (t - jumps) / (double) (down - jumps);
            Stance s = blend(crouches(0), soars(soft((k - .1) / .3)), soft(k / .22));
            return k < .74 ? s : blend(s, lands(.1), soft((k - .74) / .26));
        }
        int since = t - down;
        Stance s = lands(since < 2 ? .8 + .2 * since : 1);
        if (since > 4) s = blend(s, roars(t), soft((t - roar + 5) / 7.0));
        return t < roar + 20 ? s : blend(s, strolls(), soft((t - roar - 20) / 12.0));
    }

    /** Whoever kills him in the middle of a leap sees him come down first: how far he was from his place. */
    private double overX, overY, overZ, overPitch;

    /**
     * His knees give way, the crown leaves him, and with it goes all that it had made of him: he is the smallest goblin
     * of the valley again.
     */
    @Override
    Stance falls(int k) {
        spun *= .7;
        if (k == 0) {
            overX = lastX - x;
            overY = lastY - y;
            overZ = lastZ - z;
            overPitch = Math.IEEEremainder(wasPitch, 2 * Math.PI);
        }
        double air = 1 - drop((k + 1) / 9.0);
        x += overX * air;
        y += overY * air;
        z += overZ * air;
        pitch = overPitch * air;
        Stance reels = stance(sole(9, -5, .4), sole(-9, 2, -.4)).hips(0, -2.6, -4);
        back(reels, -.22 + .05 * Math.sin(k * 1.7), .1, .10 * Math.sin(k * .9));
        head(reels, -.45, .2, .2 * Math.sin(k * 1.1), 1.0);
        axe(reels, 20, 16, 6, .5, .9, .4);
        grips(reels, -6, hand(-9, 38, 9).pitched(-2.8f));
        if (k < KNEELS) return blend(shown, reels, soft(k / 6.0));
        double pant = Math.sin(k * .5);
        Stance s = stance(new Foot(7, 2, -9, 1.3f, .2f), new Foot(-7, 2, -9, 1.3f, -.2f))
                .hips(0, -8.2, -2);
        back(s, .62 + .03 * pant, 0, .05 * Math.sin(k * .4));
        head(s, .85, 0, .1 * Math.sin(k * .7), .5 + .1 * pant);
        s.set("cloth", -.7, 0, 0);
        axe(s, 18, 3.4, 9, .10, .5, 1.45);
        grips(s, -8, hand(-15, 6, 9));
        size = mix(1, .36, soft((k - LOSES) / (double) (SMALL - LOSES)));
        return blend(reels, s, drop((k - KNEELS) / 7.0));
    }

    // ---------------------------------------------------------------- all of it

    @Override
    Stance hold(Act act, int t) {
        Stance s = acts(act, t);
        return loose(s);
    }

    private Stance acts(Act act, int t) {
        if (act != Act.STUN) tumbles = false;
        if (act != Act.WHIRL) spun = 0;
        return switch (act) {
            case ENTER -> enters(t);
            case WATCH -> fight.enthroned() ? sits(RESTS) : strolls();
            case CHOP -> chops(t);
            case SWEEP -> sweeps(t);
            case WHIRL -> whirls(t);
            case RUSH, BULL -> charges(t);
            case LEAP -> leaps(t);
            case BOMBS -> hurls(t);
            case DRUMS -> drums(t);
            case SIEGE -> sieges(t);
            case RAGE -> rages(t);
            case STUN -> stunned(t);
        };
    }

    private double wasY, wasPitch;

    /** What hangs on him follows a moment later. */
    private Stance loose(Stance s) {
        double bend = bent(s, 0),
                rises = Math.clamp(y - wasY, -1.5, 1.5),
                wind = Math.sin(fight.now() * .11) + .5 * Math.sin(fight.now() * .27);
        wasY = y;
        wasPitch = pitch;
        double back = Math.clamp(.10 * pace, -.3, .9) - .7 * Math.min(0, rises) + .9 * Math.abs(spun == 0 ? 0 : SPIN);
        s.set("cape", cape.pulled(.12 + back + .02 * wind, .16, .78), 0, .03 * wind);
        s.set("cape2", hem.pulled(.10 + .5 * back + .04 * wind, .11, .82), 0, .02 * wind);
        // The pole stays upright, more or less, and the flag blows out behind it.
        s.set("pole", .36 - bend - .035 * pace, 0, .32);
        s.set("flag", flag.pulled(.12 - .09 * pace + .8 * rises + .05 * wind, .15, .8), .10 * wind, 0);
        double up = ears.pulled(.6 * rises - .03 * Math.abs(pace), .22, .74);
        s.both("ear", 0, .25 + .02 * wind, .12 - up);
        return s;
    }

    @Override
    void shake(Stance s, float jolt) {
        s.add("chest", -jolt * .35, 0, 0).add("head", -jolt * .9, jolt * .5, 0).add("jaw", jolt * 1.2, 0, 0);
        s.both("ear", 0, .25, s.angles("ear_r")[2] - jolt * 2);
    }
}
