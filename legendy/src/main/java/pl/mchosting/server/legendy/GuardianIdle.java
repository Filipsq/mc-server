package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.List;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;

/**
 * How the four champions on the Colosseum bastions move. No Bukkit here: {@link Guardians} moves the item displays to
 * these placements.
 *
 * <p>Each of them is a skeleton (resourcepack/legendy_guardians.py) with its feet and hands on fixed spots, so the
 * weapon stays planted while the chest breathes above it. The head follows a player, the cape hangs in the wind, the
 * heart pulses, and every {@link #PERIOD} ticks the champion does something of its own: one after another, never two
 * at once.
 */
final class GuardianIdle {
    /** One of the four champions: models {@code mchosting:legendy/champion_<id>_<bone>}. */
    enum Kind {
        KOLOS("kolos", 55),
        TROLL("troll", 50),
        TYTAN("tytan", 54),
        MAGMA("magma", 55);

        final String id;
        final Rig rig;
        /** Top of the figure at rest, in model units above its feet. */
        private final int top;

        Kind(String id, int top) {
            this.id = id;
            this.top = top;
            rig = RigBoss.load("champion_" + id);
        }

        /** Displays of one champion: one for every bone. */
        int parts() {
            return rig.bones().size();
        }

        /** Height of the top of the champion above its feet, in blocks. */
        double height() {
            return top * rig.scale() / 16;
        }
    }

    /** Ticks of one breath and of the energy pulse. */
    static final int BREATH = 110, PULSE = 70;

    /** A champion shows its gesture once in this many ticks; the gesture itself and the blow that ends it. */
    static final int PERIOD = 720, GESTURE = 132, BLOW = 92;

    /** Furthest the head turns from looking at the arena, radians. */
    static final double REACH = .75;

    /** Fastest head turn, radians per tick: slow and heavy. */
    static final double TURN = .012;

    /** Height of the ankles above the floor. */
    private static final float SOLE = 4.2f;

    private GuardianIdle() {}

    /** Where a champion's head is turned; the one bit of state, so the head never snaps to a new target. */
    static final class Gaze {
        double yaw;

        /** Turns towards {@code target} (clamped to {@link #REACH}) for {@code ticks} ticks at most {@link #TURN}. */
        void follow(double target, double ticks) {
            double want = Math.clamp(target, -REACH, REACH);
            double most = TURN * ticks;
            yaw += Math.clamp(want - yaw, -most, most);
        }
    }

    /** Where the head looks when nobody is near: a slow look along the wall, different for every champion. */
    static double scan(Kind kind, double t) {
        double phase = kind.ordinal() * 1.9;
        return .55 * Math.sin(t / 190 + phase) * Math.max(0, Math.sin(t / 470 + phase * .7) + .3);
    }

    /**
     * The head turn (relative to facing the arena) that looks at a point {@code dx, dz} blocks from the champion,
     * or NaN when it is behind the champion's shoulders.
     */
    static double lookAt(Skyline.Bastion base, double dx, double dz) {
        // A turn by a around +y sends the face (-z) to (-sin a, 0, -cos a).
        double toward = Math.atan2(-dx, -dz);
        double rel = Math.IEEEremainder(toward - base.facing(), 2 * Math.PI);
        return Math.abs(rel) > Math.PI / 2 + .2 ? Double.NaN : rel;
    }

    private static double wave(double t, int period, double phase) {
        return Math.sin(2 * Math.PI * t / period + phase);
    }

    /** Ticks since the gesture of this round began; from {@link #GESTURE} on the champion only stands. */
    static int gesture(Kind kind, double t) {
        return (int) Math.floorMod((long) Math.floor(t) + (long) kind.ordinal() * PERIOD / 4, (long) PERIOD);
    }

    /** Whether the weapon hit the floor after tick {@code from}, at the latest at tick {@code to}. */
    static boolean struck(Kind kind, long from, long to) {
        return gesture(kind, to) >= BLOW && gesture(kind, to) - (to - from) < BLOW;
    }

    /** Whether the energy pulse is at its brightest (the heart swaps to its hot model), always so in a gesture. */
    static boolean hot(Kind kind, double t) {
        int g = gesture(kind, t);
        return g > 30 && g < BLOW + 12 || wave(t, PULSE, kind.ordinal() * 2.3) > .45;
    }

    // ---------------------------------------------------------------- stances

    private static Stance.Foot hand(double x, double y, double z, double pitch, double yaw) {
        return new Stance.Foot((float) x, (float) y, (float) z, (float) pitch, (float) yaw);
    }

    /** Standing at ease with the weapon on the floor. */
    private static Stance rest(Kind kind) {
        Stance s = new Stance(hand(7.2, SOLE, 1.6, 0, .28), hand(-7.2, SOLE, -.6, 0, -.28)).free("weapon");
        s.arms = true;
        return switch (kind) {
            case KOLOS -> s.foreFeet(hand(3, 23.5, 9.6, -.35, -.35), hand(-3, 23.9, 9.8, -.35, .35));
            case TROLL ->
                s.foreFeet(hand(16, 24.8, 6, -.3, .1), hand(-17, 17.6, 4, -.1, -.1))
                        .set("chest", .14, 0, 0)
                        .set("head", -.1, 0, 0)
                        .set("weapon", 0, .3, 0);
            case TYTAN ->
                s.foreFeet(hand(16.5, 24.4, 5, -.2, .2), hand(-14, 29, 11, -1.4, 0))
                        .set("weapon", 0, .75, 0)
                        .free("orb");
            case MAGMA ->
                s.foreFeet(hand(15.5, 25.4, 7, -.3, .15), hand(-11.5, 22.6, 7, -.2, 0))
                        .set("weapon", 0, .2, 0)
                        .free("shield")
                        .set("shield", 0, -.2, 0);
        };
    }

    /** The weapon goes up to the sky; the other hand joins in the way of each champion. */
    private static Stance raised(Kind kind) {
        Stance s = rest(kind).set("chest", -.1, 0, 0).set("head", -.2, 0, 0);
        return switch (kind) {
            // A salute: the sword to the sky and the fist on the heart.
            case KOLOS ->
                s.foreFeet(hand(15.5, 49, 6, -2.7, 0), hand(-3.4, 32, 10, -.9, 1.2))
                        .set("weapon", -2.95, 0, -.08);
            // A roar with the club over the head.
            case TROLL ->
                s.foreFeet(hand(16, 47, 9, -2.5, 0), hand(-22, 34, 9, -1.6, -.5))
                        .set("weapon", -2.75, .3, 0)
                        .set("head", -.38, 0, 0)
                        .set("jaw", .62, 0, 0);
            // The orb is lifted over the head and the wheel turns.
            case TYTAN ->
                s.foreFeet(rest(kind).foreRight, hand(-13, 46, 9, -1.7, 0)).set("head", -.24, 0, 0);
            case MAGMA ->
                s.foreFeet(hand(16, 48, 8, -2.6, 0), hand(-12.5, 28, 10, -.4, 0))
                        .set("weapon", -2.8, 0, -.1)
                        .set("shield", -.12, -.3, 0)
                        .set("jaw", .4, 0, 0);
        };
    }

    /** Both feet firm, everything thrown into the floor. */
    private static Stance blow(Kind kind) {
        Stance s = rest(kind).hips(0, -1.7, .8);
        s.add("chest", .16, 0, 0).add("head", -.05, 0, 0);
        // The hammer was lifted a little while the orb was up; the orb comes down with it.
        if (kind == Kind.TYTAN) s.foreFeet(s.foreRight, hand(-14.5, 27, 12, -1.4, 0));
        return s;
    }

    private static Stance stance(Kind kind, double t, double yaw) {
        double phase = kind.ordinal() * 1.7;
        double breath = wave(t, BREATH, phase);
        Stance s = rest(kind);
        int g = gesture(kind, t);
        if (g < GESTURE) {
            Stance up = raised(kind), over = up.copy().hips(0, .3, -.6);
            if (kind == Kind.TYTAN) over.foreRight = over.foreRight.move(0, 7, 0);
            s = BossMotion.film(
                    g,
                    BossMotion.key(0, s),
                    BossMotion.key(38, up),
                    BossMotion.key(74, over),
                    BossMotion.key(BLOW, blow(kind)),
                    BossMotion.key(GESTURE, s));
            // On its way up and down the weapon passes in front of the shoulder, not through it.
            double way = g < 38 ? g / 38. : g > 74 && g < BLOW ? (g - 74.) / (BLOW - 74) : 0;
            if (kind != Kind.TYTAN) s.foreRight = s.foreRight.move(0, 0, (float) (7 * Math.sin(Math.PI * way)));
        }
        // Breath and weight: the hips drift over planted feet, the chest swells after them.
        s.x += (float) (.55 * Math.sin(t / 97 + phase));
        s.y += (float) (.3 * breath - .35);
        s.add("hips", 0, 0, .012 * Math.sin(t / 97 + phase))
                .add("chest", .022 * breath, yaw * .25, 0)
                .add("head", .05 * Math.sin(t / 77 + phase) - .03 * breath, yaw * .75, 0)
                .add("jaw", .03 + .03 * breath, 0, 0);
        // The wind in cloth, every lower piece a moment later.
        double wind = .13 + .07 * Math.sin(t / 23 + phase) + .03 * Math.sin(t / 9.7);
        double after = .1 + .11 * Math.sin(t / 23 + phase - .9) + .04 * Math.sin(t / 9.7 - .8);
        s.add("cape", wind, 0, .02 * Math.sin(t / 31)).add("cape2", after, 0, .03 * Math.sin(t / 31 - .7));
        s.add("apron", -.05 - .04 * Math.sin(t / 19 + phase), 0, .03 * Math.sin(t / 27));
        own(kind, s, t);
        return s;
    }

    /** What only this champion has: the bird, the raven and the banner, the wheel and the orb. */
    private static void own(Kind kind, Stance s, double t) {
        switch (kind) {
            case KOLOS -> {
                s.set("orbit", 0, t * .011, 0).shift("orbit", 0, .7 * Math.sin(t / 33), 0);
                // The bird looks to the left and to the right, then pecks.
                double look = Math.sin(t / 41);
                double peck = Math.max(0, Math.sin(t / 7)) * Math.max(0, Math.sin(t / 90) - .6) * 2;
                s.set("bird", peck * .5, .9 * look, 0);
            }
            case TROLL -> {
                s.set("pole", -.04, 0, .025 * Math.sin(t / 47));
                s.set("flag", .16 * Math.sin(t / 21), .12 * Math.sin(t / 26), .03 * Math.sin(t / 17));
                // The raven is thrown up by the roar and settles after the blow.
                int g = gesture(kind, t);
                double hop = g < GESTURE ? Math.sin(Math.PI * Math.clamp((g - 24) / 96., 0, 1)) : 0;
                s.set("raven", -.3 * hop, .7 * Math.sin(t / 37) + hop, hop * .4 * Math.sin(t * .9))
                        .shift("raven", -3 * hop, 9 * hop + hop * Math.sin(t * .5), 0);
            }
            case TYTAN -> {
                // One more quarter turn in every gesture: a whole number of quarters keeps the wheel in step.
                long round = Math.floorDiv((long) Math.floor(t) + (long) kind.ordinal() * PERIOD / 4, (long) PERIOD);
                double extra = (round % 4 + BossMotion.soft(gesture(kind, t) / (float) GESTURE)) * Math.PI / 2;
                s.set("orbit", 0, 0, t * .006 + extra);
                s.set("orb", 0, t * .04, .2 * Math.sin(t / 29)).shift("orb", 0, .6 * Math.sin(t / 25), 0);
            }
            case MAGMA -> {}
        }
    }

    // ---------------------------------------------------------------- placements

    /** Blocks from the pivot of a part turned by {@code rotation}, for a point given in model units. */
    private static Vector3d local(Quaternionf rotation, float scale, Vector3f p) {
        return AurelionFlight.local(rotation, scale, p.x, p.y, p.z);
    }

    /**
     * Every display of the champion at tick {@code t} with its head turned {@code yaw} radians from looking at the
     * arena, in the order of its bones.
     */
    static List<ShowPart> pose(Kind kind, Skyline.Bastion base, double t, double yaw) {
        float scale = kind.rig.scale();
        Quaternionf root = new Quaternionf().rotateY((float) base.facing());
        Rig.Placed[] placed = kind.rig.solve(stance(kind, t, yaw));
        List<ShowPart> out = new ArrayList<>(placed.length);
        for (int i = 0; i < placed.length; i++) {
            Quaternionf q = placed[i].turn();
            // Displays show our models turned by 180 degrees, so the turn is seen from the other side too.
            Quaternionf turn = new Quaternionf(root).mul(new Quaternionf(-q.x, q.y, -q.z, q.w));
            Vector3d at = new Vector3d(base.x(), base.y(), base.z()).add(local(root, scale, placed[i].at()));
            String bone = kind.rig.bones().get(i).name();
            if (bone.equals("heart") && hot(kind, t)) bone = "heart_hot";
            out.add(new ShowPart("champion_" + kind.id + "_" + bone, at, turn, scale));
        }
        return out;
    }

    /** A point of one bone in a pose, in blocks from the lobby centre. */
    static Vector3d point(Kind kind, List<ShowPart> pose, String bone, double x, double y, double z) {
        ShowPart part = pose.get(kind.rig.index(bone));
        return new Vector3d(part.position())
                .add(AurelionFlight.local(part.rotation(), part.scale(), (float) x, (float) y, (float) z));
    }
}
