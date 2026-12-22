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
        KOLOS("kolos", 55, 44),
        TROLL("troll", 50, 122),
        TYTAN("tytan", 54, 92),
        MAGMA("magma", 55, 40);

        final String id;
        final Rig rig;
        /** Top of the figure at rest, in model units above its feet. */
        private final int top;
        /** Tick of the gesture at which the weapon hits the floor. */
        final int blow;

        Kind(String id, int top, int blow) {
            this.id = id;
            this.blow = blow;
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

    /** A champion shows its gesture once in this many ticks, and how long the gesture takes. */
    static final int PERIOD = 720, GESTURE = 160;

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
        return gesture(kind, to) >= kind.blow && gesture(kind, to) - (to - from) < kind.blow;
    }

    /** Whether the energy pulse is at its brightest (the heart swaps to its hot model), always so in a gesture. */
    static boolean hot(Kind kind, double t) {
        return power(kind, t) > .3 || wave(t, PULSE, kind.ordinal() * 2.3) > .45;
    }

    /** 0 at ease, 1 at the height of the gesture: the fires flare up, the rune stones spread. */
    static double power(Kind kind, double t) {
        int g = gesture(kind, t);
        int from = kind == Kind.KOLOS || kind == Kind.MAGMA ? kind.blow : 24;
        return BossMotion.soft((g - from) / 18f) * (1 - BossMotion.soft((g - 122) / 26f));
    }

    // ---------------------------------------------------------------- stances

    private static Stance.Foot hand(double x, double y, double z, double pitch, double yaw) {
        return new Stance.Foot((float) x, (float) y, (float) z, (float) pitch, (float) yaw);
    }

    /** Puts the weapon somewhere: the place of its origin, about 20 units above its lower end, and its lean. */
    private static Stance weapon(Stance s, double x, double y, double z, double pitch, double yaw, double roll) {
        return s.set("weapon", pitch, yaw, roll).shift("weapon", x, y, z);
    }

    /** The wrist of a fist that is closed around the weapon at the height {@code y} of its handle. */
    private static Stance.Foot grip(Stance s, double y, double pitch, double yaw) {
        float[] w = s.angles("weapon");
        Vector3f at = new Quaternionf()
                .rotateY(w[1])
                .rotateX(w[0])
                .rotateZ(w[2])
                .transform(new Vector3f(0, (float) y, 0))
                .add(w[3], w[4], w[5]);
        // The handle runs through the fist 3.2 units from the wrist.
        new Quaternionf()
                .rotateY((float) yaw)
                .rotateX((float) pitch)
                .transform(new Vector3f(0, 3.2f, 0))
                .add(at, at);
        return new Stance.Foot(at.x, at.y, at.z, (float) pitch, (float) yaw);
    }

    /** Both hands (Kolos) or the right one close around the weapon where it is now. */
    private static Stance hold(Kind kind, Stance s) {
        return switch (kind) {
            case KOLOS -> s.foreFeet(grip(s, 6.2, -1.45, -.6), grip(s, 1, -1.45, .6));
            case TROLL -> s.foreFeet(grip(s, 2, -1.35, 0), s.foreLeft);
            case TYTAN -> s.foreFeet(grip(s, 1.4, -1.35, 0), s.foreLeft);
            case MAGMA -> s.foreFeet(grip(s, 2.4, -1.35, 0), s.foreLeft);
        };
    }

    /** Standing at ease with the weapon on the floor. */
    private static Stance rest(Kind kind) {
        Stance s = new Stance(hand(7.2, SOLE, 1.6, 0, .28), hand(-7.2, SOLE, -.6, 0, -.28));
        s.arms = true;
        return hold(
                kind,
                switch (kind) {
                    case KOLOS ->
                        weapon(s, 0, 19, 9.8, 0, 0, 0).set("chest", .08, 0, 0).set("head", -.06, 0, 0);
                    case TROLL ->
                        weapon(s, 16, 20.6, 8, -.12, .3, -.06)
                                .foreFeet(null, hand(-17, 17.6, 4, -.1, -.1))
                                .set("chest", .14, 0, 0)
                                .set("head", -.1, 0, 0);
                    case TYTAN ->
                        weapon(s, 16.5, 20.4, 7, 0, .75, 0)
                                .foreFeet(null, hand(-14, 29, 11, -1.4, 0))
                                .free("orb");
                    case MAGMA ->
                        weapon(s, 16.5, 19.7, 8.5, 0, .2, 0)
                                .foreFeet(null, hand(-11.5, 22.6, 7, -.2, 0))
                                .free("shield")
                                .set("shield", 0, -.2, 0);
                });
    }

    /** At ease, but with the weapon {@code up} units higher (or driven into the floor) and still in the hand. */
    private static Stance lifted(Kind kind, double up) {
        Stance s = rest(kind);
        float[] w = s.angles("weapon");
        return hold(kind, s.shift("weapon", w[3], w[4] + up, w[5]));
    }

    /** An oath: the sword goes into the stone, the knight goes down on one knee and bows his head over it. */
    private static Stance oath(int g, Stance rest) {
        Stance up = lifted(Kind.KOLOS, 4).hips(0, .2, -.4).set("chest", 0, 0, 0).set("head", -.16, 0, 0);
        Stance down = lifted(Kind.KOLOS, -3.4)
                .hips(0, -8.2, -2.4)
                .set("chest", .2, 0, 0)
                .set("head", .2, 0, 0)
                .feet(hand(7.6, SOLE, 5, 0, .2), hand(-6.6, 5, -10.5, 1.05, -.1));
        Stance bow = down.copy().set("chest", .26, 0, 0).set("head", .5, 0, 0);
        return BossMotion.film(
                g,
                BossMotion.key(0, rest),
                BossMotion.key(26, up),
                BossMotion.key(44, down),
                BossMotion.key(64, bow),
                BossMotion.key(118, bow),
                BossMotion.key(GESTURE, rest));
    }

    /** A roar: the free fist drums on the chest three times, then the club thumps on the floor. */
    private static Stance roar(int g, Stance rest) {
        Stance out = rest.copy()
                .hips(0, -.6, -.6)
                .set("chest", -.08, .1, 0)
                .set("head", -.34, 0, 0)
                .set("jaw", .6, 0, 0);
        out.foreLeft = hand(-16, 25, 15.5, -1.5, .6);
        Stance hit = out.copy().set("chest", 0, -.06, 0);
        hit.foreLeft = hand(-9, 25.5, 13.6, -1.5, 1.2);
        Stance up = lifted(Kind.TROLL, 6.5).set("chest", .04, 0, 0).set("head", -.2, 0, 0);
        Stance thump = rest.copy().hips(0, -1.8, .8).set("chest", .26, 0, 0).set("jaw", .3, 0, 0);
        return BossMotion.film(
                g,
                BossMotion.key(0, rest),
                BossMotion.key(26, out),
                BossMotion.key(36, hit),
                BossMotion.key(46, out),
                BossMotion.key(56, hit),
                BossMotion.key(66, out),
                BossMotion.key(76, hit),
                BossMotion.key(86, out),
                BossMotion.key(110, up),
                BossMotion.key(Kind.TROLL.blow, thump),
                BossMotion.key(130, thump),
                BossMotion.key(GESTURE, rest));
    }

    /** The orb is lifted over the head and the wheel turns, then the hammer comes down. */
    private static Stance winter(int g, Stance rest) {
        Stance high = rest.copy().set("chest", -.1, 0, 0).set("head", -.24, 0, 0);
        high.foreLeft = hand(-13, 46, 9, -1.7, 0);
        Stance over = lifted(Kind.TYTAN, 6).set("chest", -.1, 0, 0).set("head", -.24, 0, 0);
        over.foreLeft = high.foreLeft;
        Stance down = rest.copy().hips(0, -1.7, .8).set("chest", .16, 0, 0);
        down.foreLeft = hand(-14.5, 27, 12, -1.4, 0);
        return BossMotion.film(
                g,
                BossMotion.key(0, rest),
                BossMotion.key(38, high),
                BossMotion.key(78, over),
                BossMotion.key(Kind.TYTAN.blow, down),
                BossMotion.key(104, down),
                BossMotion.key(GESTURE, rest));
    }

    /** The sword is driven into the floor and left there; the free fist goes up and the fires with it. */
    private static Stance eruption(int g, Stance rest) {
        Stance up = lifted(Kind.MAGMA, 5).hips(0, .2, -.5).set("chest", -.06, 0, 0);
        Stance stuck =
                lifted(Kind.MAGMA, -4).hips(0, -2, 1).set("chest", .2, 0, 0).set("head", .1, 0, 0);
        Stance fist = stuck.copy().hips(0, 0, -.4).set("chest", -.1, 0, 0).set("head", -.26, 0, 0);
        fist.set("jaw", .5, 0, 0).set("shield", -.1, -.45, 0);
        fist.foreRight = hand(20.5, 46.5, 7.5, -3, -.15);
        fist.foreLeft = hand(-13.5, 24.5, 8, -.3, 0);
        Stance open = stuck.copy().hips(0, -1, .4).set("chest", .08, 0, 0);
        open.foreRight = hand(20, 28, 9, -2.1, .1);
        return BossMotion.film(
                g,
                BossMotion.key(0, rest),
                BossMotion.key(26, up),
                BossMotion.key(Kind.MAGMA.blow, stuck),
                BossMotion.key(50, stuck),
                BossMotion.key(58, open),
                BossMotion.key(72, fist),
                BossMotion.key(116, fist),
                BossMotion.key(128, open),
                BossMotion.key(138, stuck),
                BossMotion.key(GESTURE, rest));
    }

    private static Stance stance(Kind kind, double t, double yaw) {
        double phase = kind.ordinal() * 1.7;
        double breath = wave(t, BREATH, phase);
        Stance s = rest(kind);
        int g = gesture(kind, t);
        if (g < GESTURE)
            s = switch (kind) {
                case KOLOS -> oath(g, s);
                case TROLL -> roar(g, s);
                case TYTAN -> winter(g, s);
                case MAGMA -> eruption(g, s);
            };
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
        // The weapon stands on the floor and does not follow the hips.
        float[] w = s.angles("weapon");
        return s.shift("weapon", w[3] - s.x, w[4] - s.y, w[5] - s.z);
    }

    /** What only this champion has: the bird, the raven and the banner, the wheel and the orb. */
    private static void own(Kind kind, Stance s, double t) {
        switch (kind) {
            case KOLOS -> {
                s.set("orbit", 0, t * .011 + turns(kind, t), 0).shift("orbit", 0, .7 * Math.sin(t / 33), 0);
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
                double hop = g < GESTURE ? Math.sin(Math.PI * Math.clamp((g - 14) / 116., 0, 1)) : 0;
                s.set("raven", -.3 * hop, .7 * Math.sin(t / 37) + hop, hop * .4 * Math.sin(t * .9))
                        .shift("raven", -3 * hop, 9 * hop + hop * Math.sin(t * .5), 0);
            }
            case TYTAN -> {
                s.set("orbit", 0, 0, t * .006 + turns(kind, t));
                s.set("orb", 0, t * .04, .2 * Math.sin(t / 29)).shift("orb", 0, .6 * Math.sin(t / 25), 0);
            }
            case MAGMA -> {}
        }
    }

    /** What circles a champion makes one more quarter turn in every gesture; four of them bring it back. */
    private static double turns(Kind kind, double t) {
        long round = Math.floorDiv((long) Math.floor(t) + (long) kind.ordinal() * PERIOD / 4, (long) PERIOD);
        return (round % 4 + BossMotion.soft(gesture(kind, t) / (float) GESTURE)) * Math.PI / 2;
    }

    /** How much larger than drawn a bone is: fires flicker and flare up, the rune stones spread. */
    private static float size(Kind kind, String bone, double t) {
        double power = power(kind, t);
        if (bone.startsWith("blaze")) {
            double own = bone.length() * 1.3 + (bone.endsWith("_l") ? 2 : 0);
            double calm = kind == Kind.MAGMA && !bone.equals("blaze") ? .55 : .9;
            return (float) ((calm + 1.05 * power) * (1 + .09 * Math.sin(t / 5 + own) + .05 * Math.sin(t / 2.3 + own)));
        }
        return kind == Kind.KOLOS && bone.equals("orbit") ? (float) (1 + .45 * power) : 1;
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
            out.add(new ShowPart("champion_" + kind.id + "_" + bone, at, turn, scale * size(kind, bone, t)));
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
