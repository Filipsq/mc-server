package pl.mchosting.server.legendy;

import org.joml.Vector3f;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;
import pl.mchosting.server.legendy.rig.Stance.Foot;
import pl.mchosting.server.legendy.rig.Stance.Grip;

/**
 * How a boss moves who goes about on two feet that stay where they come down, and who holds a long weapon in one hand or
 * in both. The {@link FootFight} says where he is and which way he looks. Pure logic, no Bukkit.
 *
 * @param <A> what this boss can do
 */
abstract class FootMotion<A extends Enum<A> & DuelFight.Step> extends DuelMotion<A> {
    /** The fight may make up its mind in one tick; he turns round before the eyes of everybody, this much at most. */
    private static final double TURNS = .42;

    /** A part that follows whatever pulls at it, a little late and a little too far. */
    static final class Loose {
        private double at, speed;

        double pulled(double to, double stiff, double drag) {
            speed = (speed + (to - at) * stiff) * drag;
            at += speed;
            return at;
        }

        /** It is held there and nothing swings. */
        double held(double to) {
            at = to;
            speed = 0;
            return at;
        }

        /** Something has hit it. */
        void kicked(double by) {
            speed += by;
        }
    }

    private final FootFight<A> fight;
    private final Rig rig;
    /** The bone he holds, the height of an ankle over the floor in units, and that of his eyes in blocks. */
    private final String weapon;

    private final float ankle;
    private final double eyes;

    /** The way he looked a tick ago, and what he still has to turn. */
    private double faced, late;
    /** Units he has gone in this tick, less than 0 for backwards. */
    double pace;
    /** Steps he has gone, how much of them is seen, and how much of it is running. */
    double steps, treads, runs;

    /** 1 as long as he goes ahead, -1 when he goes back, and how far to his right side that way leads him. */
    private int heads = 1;

    private double aslant;

    /** The foot that has come down in this tick: 1 the right one, -1 the left one, else 0. */
    private int trod;

    /** How far he has spun round with his weapon. */
    double spun;

    FootMotion(Rig rig, FootFight<A> fight, int ends, String weapon, float ankle, double eyes) {
        super(rig, fight, 0, ends);
        this.fight = fight;
        this.rig = rig;
        this.weapon = weapon;
        this.ankle = ankle;
        this.eyes = eyes;
        faced = fight.faces;
        x = fight.x;
        z = fight.z;
    }

    /** The foot that has come down in this tick: 1 the right one, -1 the left one, else 0. */
    final int trod() {
        return trod;
    }

    // ---------------------------------------------------------------- where he is

    /** How high the floor is under him, in blocks. */
    abstract double ground(double px, double pz);

    @Override
    void place(A act) {
        double dx = fight.x - x, dz = fight.z - z, sin = Math.sin(fight.faces), cos = Math.cos(fight.faces);
        double ahead = dx * sin + dz * cos, aside = dx * cos - dz * sin, gone = Math.hypot(dx, dz);
        double turn = Math.IEEEremainder(fight.faces - faced, 2 * Math.PI);
        if (Math.abs(turn) > TURNS) {
            late = Math.IEEEremainder(late - turn, 2 * Math.PI);
            turn = 0;
        }
        double comes = Math.clamp(-.34 * late, -TURNS, TURNS);
        late += comes;
        if (gone > 3 || gone < 1e-3) pace = 0;
        else {
            // Whoever goes sideways does not change his feet when he comes a little closer or goes a little back.
            if (heads * ahead < -.75 * gone) heads = -heads;
            pace = heads * toX(gone);
            aslant += (Math.atan2(heads * aside, heads * ahead) - aslant) * .3;
        }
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
    final double stride() {
        return mix(13, 25, runs) * (1 - .45 * Math.abs(Math.sin(aslant)));
    }

    final double stands() {
        return mix(.6, .38, runs);
    }

    /** His feet go with him wherever the act takes him. */
    final Stance walks(Stance s) {
        return s.feet(walks(s.right, 0), walks(s.left, .5));
    }

    private Foot walks(Foot foot, double late) {
        float sin = (float) Math.sin(aslant), cos = (float) Math.cos(aslant);
        Foot from = foot.move(0, 0, (float) (-.8 * treads * cos * foot.z()));
        Foot to = from.step(steps + late, (float) stride(), (float) stands(), (float) treads, mix(4.2, 7, runs));
        float along = to.z() - from.z();
        return new Foot(
                from.x() + along * sin,
                to.y(),
                from.z() + along * cos,
                (float) mix(foot.pitch(), to.pitch(), cos),
                foot.yaw());
    }

    /** He is in the air from one tick to another, on his way from where the act began. */
    final void flies(double t, double from, double to, double endX, double endZ, double high) {
        if (t <= from || t >= to) return;
        double k = (t - from) / (to - from);
        y = mix(ground(fight.fromX, fight.fromZ), ground(endX, endZ), k) + 4 * high * k * (1 - k);
    }

    /** He turns so far besides where he looks. */
    final void turns(double way) {
        yaw += way;
    }

    // ---------------------------------------------------------------- how he holds himself

    final Foot sole(double x, double z, double way) {
        return new Foot((float) x, ankle, (float) z, 0, (float) way);
    }

    static Foot hand(double x, double y, double z) {
        return new Foot((float) x, (float) y, (float) z, 0, 0);
    }

    /** Bends his back by so much in all, turns it to his right and leans it. */
    static Stance back(Stance s, double bend, double turn, double lean) {
        return s.set("hips", .22 * bend, .25 * turn, .3 * lean)
                .set("spine", .36 * bend, .33 * turn, .35 * lean)
                .set("chest", .42 * bend, .42 * turn, .35 * lean);
    }

    static double bent(Stance s, int angle) {
        return s.angles("hips")[angle] + s.angles("spine")[angle] + s.angles("chest")[angle];
    }

    /** Where the middle of his weapon is and how it is turned, seen from his feet. */
    final Stance weapon(Stance s, double ax, double ay, double az, double pitch, double yaw, double roll) {
        return s.shift(weapon, ax - s.x, ay - s.y, az - s.z).set(weapon, pitch, yaw, roll);
    }

    /** Both hands on it. */
    final Stance grips(Stance s, double right, double left) {
        return s.hold(new Grip(weapon, (float) right), new Grip(weapon, (float) left));
    }

    /** His right hand on it, and the left one free. */
    final Stance grips(Stance s, double right, Foot left) {
        s.hold(new Grip(weapon, (float) right), null);
        return s.foreFeet(s.foreRight, left);
    }

    /** His right hand does not let go of it; the left one finds its way to it and away from it on its own. */
    @Override
    final Stance blend(Stance from, Stance to, float k) {
        Stance s = from.towards(to, k);
        s.gripRight = slides(from.gripRight, to.gripRight, k);
        s.gripLeft = slides(from.gripLeft, to.gripLeft, k);
        if (s.gripRight == null) s.foreRight = wrist(from, 1).towards(wrist(to, 1), k);
        if (s.gripLeft == null) s.foreLeft = wrist(from, -1).towards(wrist(to, -1), k);
        return s;
    }

    private Grip slides(Grip from, Grip to, float k) {
        return from == null || to == null ? null : new Grip(weapon, (float) mix(from.along(), to.along(), k));
    }

    private Foot wrist(Stance s, int side) {
        if ((side > 0 ? s.gripRight : s.gripLeft) == null) return side > 0 ? s.foreRight : s.foreLeft;
        Vector3f at = rig.solve(s)[rig.index(side > 0 ? "paw_r" : "paw_l")].at();
        return hand(at.x, at.y, at.z);
    }

    /** Which way whoever he looks at is, seen from the way he stands. */
    final double looks() {
        return Math.clamp(Math.IEEEremainder(Math.atan2(lookX - x, lookZ - z) - yaw, 2 * Math.PI), -1.1, 1.1);
    }

    /** How far he has to look down at them. */
    final double looksDown() {
        return Math.atan2(eyes + y, Math.max(3, Math.hypot(lookX - x, lookZ - z)));
    }

    /** Slow waves that never stop: he breathes, and he is never quite still. */
    final double breath() {
        return Math.sin(fight.now() * .075);
    }

    final double sways() {
        return Math.sin(fight.now() * .033);
    }

    /** He pulls at a weapon that is stuck, harder and harder: 0 to 1. */
    static double tugs(double since, double open) {
        return soft((since - open * .3) / (open * .4)) * Math.max(0, Math.sin(since * .55));
    }
}
