package pl.mchosting.server.legendy;

import org.joml.Vector3f;
import pl.mchosting.server.legendy.KragorFight.Act;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;
import pl.mchosting.server.legendy.rig.Stance.Foot;

/**
 * How Kragor moves in his crater: he stands in the lava up to his waist, his fists rest on the rock in front of him, and
 * he turns and bends as far as a fist has to reach. The {@link KragorFight} says what he does and when.
 */
final class KragorMotion extends DuelMotion<Act> {
    /** Where his head lies when he is stunned, on the arena, and how it is turned. */
    static final double LIES_X = .6, LIES_Z = .4, LIES_YAW = .16;
    /** Ticks in which he goes cold and sinks. */
    static final int FALL = 72;
    /** The ticks of the entrance in which his fists come down on the edge. */
    static final int FIRST = 20, SECOND = 34;
    /** The ticks of the flood in which he pounds the rock until the columns come out of it. */
    static final int POUNDS = 14;
    /** Ticks after his death until his left fist comes down on the edge and holds on to it. */
    static final int HOLDS = 29;

    /** Height of the wrist over the rock when the fist lies on it, and how far an arm reaches, in units. */
    private static final float WRIST = 12.6f, ARM = 44;
    /** A fist that hangs over his head points up and a little back. */
    private static final float COCKED = -3.3f;

    private final KragorFight fight;
    private final Rig rig;
    /** The part of a long act he is in, the tick in which it began, and how he stood then. */
    private int part, began;

    private Stance left;

    KragorMotion(Rig rig, KragorFight fight) {
        super(rig, fight, KragorFight.HOME, FALL);
        this.fight = fight;
        this.rig = rig;
    }

    // ---------------------------------------------------------------- how he holds himself

    private Foot rest(int side) {
        return new Foot((float) (side * toX(9.4)), WRIST, (float) toZ(-5), 0, -side * .14f);
    }

    /** Bends his back: the mountain on it stays upright as well as it can. */
    private static Stance back(Stance s, double belly, double chest, double yaw, double roll) {
        return s.set("belly", belly, yaw * .35, roll * .4)
                .set("chest", chest, yaw * .65, roll * .6)
                .set("cone", -.62 * (belly + chest), 0, -roll * .5)
                .set("peak", -.14 * (belly + chest), 0, -roll * .2);
    }

    private Stance ready(int t) {
        double breath = Math.sin(t * .062), slow = Math.sin(t * .029);
        Stance s = Stance.floating().foreFeet(rest(1), rest(-1)).free("head").elbows(.9, .25, -.35);
        s.arms = true;
        s.hips(0, .8 * breath, 0);
        back(s, .10 + .012 * breath, .17 + .02 * breath, 0, .015 * slow);
        return s.set("head", .16 + .02 * breath, 0, .02 * slow)
                .set("jaw", .10 + .06 * breath, 0, 0)
                .set("fire", 0, t * .02, 0);
    }

    /** Watching: his whole body follows whoever he has chosen, the head more than the rest. */
    private Stance watching(int t) {
        Stance s = ready(t);
        double way = Math.atan2(lookX, Math.max(4, lookZ - home));
        double breath = Math.sin(t * .062), slow = Math.sin(t * .029);
        back(s, .10 + .012 * breath, .17 + .02 * breath, way * .45, .015 * slow);
        double near = Math.hypot(lookX, lookZ - home);
        s.set("head", Math.clamp(.62 - near * .017, .10, .42) + .02 * breath, way * .85, .03 * slow);
        return s;
    }

    /** Moves him until a fist reaches where it is; what is in reach already leaves him where he is. */
    private void lean(Stance s, int side, double share) {
        Rig.Placed shoulder = rig.solve(s)[rig.index(side > 0 ? "upper_r" : "upper_l")];
        Foot fist = side > 0 ? s.foreRight : s.foreLeft;
        Vector3f way = new Vector3f(fist.x(), fist.y(), fist.z()).sub(shoulder.at());
        float far = way.length();
        if (far <= ARM) return;
        way.mul((float) ((1 - ARM / far) * share));
        s.move(way.x, way.y * .4f, way.z);
    }

    /** Turns and bends him towards a spot he strikes with the arm of one side. */
    private Stance towards(Stance s, int side, double gx, double gz, double share) {
        double way = KragorFight.way(gx, gz), far = KragorFight.far(gx, gz), ahead = Math.max(0, Math.cos(way));
        Stance bent = s.copy();
        back(
                bent,
                .16 + .20 * ahead * Math.clamp((far - 11) / 9, 0, 1),
                .26 + .24 * ahead * Math.clamp((far - 11) / 9, 0, 1),
                way * .62 - side * .42 * ahead,
                side * .10);
        bent.set("head", Math.clamp(.70 - far * .02, .25, .5), way * .9, -side * .05);
        return s.towards(bent, (float) share);
    }

    // ---------------------------------------------------------------- blows

    /** A fist between two places on its way over his head: first ahead, then down. */
    private static Foot hammer(Foot high, Foot down, double t) {
        double k = drop(t) * Math.PI / 2, ahead = Math.sin(k), left = Math.cos(k);
        return new Foot(
                (float) mix(high.x(), down.x(), ahead),
                (float) mix(down.y(), high.y(), left),
                (float) mix(high.z(), down.z(), ahead),
                (float) mix(high.pitch(), down.pitch(), drop(t)),
                (float) mix(high.yaw(), down.yaw(), drop(t)));
    }

    private Foot over(int side, double gx, double gz) {
        Foot rest = rest(side);
        return new Foot(
                (float) mix(side * 24, toX(gx), .35),
                58,
                (float) mix(rest.z() - 14, toZ(gz), .12),
                COCKED,
                (float) KragorFight.way(gx, gz) * .5f);
    }

    private Foot at(double gx, double gz, double high) {
        return new Foot(
                (float) toX(gx),
                WRIST - 1.4f + (float) toX(high),
                (float) toZ(gz),
                0,
                (float) KragorFight.way(gx, gz) * .8f);
    }

    /** The way of a fist that is lifted, comes down in tick {@code impact} and is stuck for a while. */
    private Foot strike(int side, Foot down, double gx, double gz, double t, int impact, int open) {
        Foot rest = rest(side), high = over(side, gx, gz);
        double up = Math.min(impact * .55, 17);
        if (t < up) return hammer(high, rest, 1 - Math.sqrt(soft(t / up)));
        if (t < impact - 5) return high.move(0, 1.6f * (float) Math.sin(t * .9), 0);
        if (t < impact) return hammer(high, down, (t - impact + 5) / 5);
        double stuck = t - impact;
        if (stuck < open) {
            // He pulls at it, harder and harder.
            float tug = soft((stuck - open * .45) / (open * .5)) * (float) Math.max(0, Math.sin(stuck * .8));
            return down.move(0, tug * 1.3f, -tug).pitched(-.08f * tug);
        }
        double back = Math.min(1, (stuck - open) / 13);
        return down.towards(rest, soft(back)).move(0, 15 * (float) Math.sin(back * Math.PI), 0);
    }

    /** How far the body is thrown into a blow: a little back before it, 1 while the fist is down. */
    private static float weight(double t, int impact, int open) {
        if (t < impact - 5) return -.35f * soft(t / 14);
        if (t < impact) return -.35f + 1.35f * drop((t - impact + 5) / 5);
        return 1 - soft((t - impact - open) / 13);
    }

    private Stance punching(Stance from, int t, int impact, int open, double high) {
        int side = fight.side();
        double gx = fight.goalX(), gz = fight.goalZ();
        Stance s = from;
        float a = weight(t, impact, open);
        Foot fist = strike(side, at(gx, gz, high), gx, gz, t, impact, open);
        s.foreFeet(side > 0 ? fist : s.foreRight, side > 0 ? s.foreLeft : fist);
        if (a < 0) {
            // He draws himself up and turns the shoulder away.
            s.add("belly", .25 * a, 0, 0)
                    .add("chest", .5 * a, -side * .7 * a, 0)
                    .add("cone", -.4 * a, 0, 0);
            s.move(0, -10 * a, 0);
        } else s = towards(s, side, gx, gz, a);
        lean(s, side, Math.max(0, a));
        s.add("jaw", (t < impact + 12 ? .5 : .12) * Math.abs(a), 0, 0);
        return s;
    }

    /** He faces the middle of the arena until it is over in tick {@code ends}. */
    private Stance square(int t, int ends) {
        return watching(t).towards(ready(t), soft(t / 10.0) * (1 - soft((t - ends) / 13.0)));
    }

    private Stance pounding(int t) {
        int impact = fight.impact(), open = fight.open();
        Stance s = square(t, impact + open);
        float a = weight(t, impact, open);
        for (int side = -1; side <= 1; side += 2) {
            double gx = side * KragorFight.POUND_X, gz = KragorFight.POUND_Z;
            Foot fist = strike(side, at(gx, gz, 0), gx, gz, t, impact, open);
            s.foreFeet(side > 0 ? fist : s.foreRight, side > 0 ? s.foreLeft : fist);
        }
        if (a < 0) {
            back(s, .10 + .30 * a, .17 + .9 * a, 0, 0).move(0, -26 * a, 4 * a);
            s.set("head", .16 + .9 * a, 0, 0);
        } else {
            Stance bent = s.copy();
            back(bent, .24, .42, 0, 0).set("head", .34, 0, 0).move(0, -2, 5);
            s = s.towards(bent, a);
        }
        s.add("jaw", (t < impact + 14 ? .8 : .15) * Math.abs(a), 0, 0);
        return s;
    }

    /** A fist on its way round him, {@code way} to its side of where he looks. */
    private Foot round(int side, double way, double high) {
        double far = fight.goalX();
        return new Foot(
                (float) toX(side * far * Math.sin(way)),
                WRIST - .4f + (float) high,
                (float) toX(far * Math.cos(way)),
                0,
                (float) Math.atan2(-side * Math.cos(way), Math.sin(way)));
    }

    private Stance clapping(int t) {
        int impact = fight.impact(), across = KragorFight.ACROSS, open = fight.open();
        Stance s = square(t, impact + across + open);
        double k = t - impact, done = k - across;
        float a;
        for (int side = -1; side <= 1; side += 2) {
            Foot rest = rest(side), wide = round(side, KragorFight.OPENS, 15), fist;
            if (k < -2) {
                double up = soft(t / (impact * .7));
                fist = rest.towards(wide, (float) up).move(0, 16 * (float) Math.sin(up * Math.PI), 0);
            } else if (done < 0) {
                float low = soft((k + 2) / 3);
                fist = round(side, fight.sweeping(Math.max(0, k)), 15 * (1 - low));
            } else {
                Foot end = round(side, fight.sweeping(across), -.8);
                double back = Math.clamp((done - open) / 15, 0, 1);
                float tug = soft((done - open * .5) / (open * .5)) * (float) Math.max(0, Math.sin(done * .8 + side));
                fist = end.towards(rest, soft(back))
                        .move(side * tug * .8f, tug + 14 * (float) Math.sin(back * Math.PI), 0);
            }
            s.foreFeet(side > 0 ? fist : s.foreRight, side > 0 ? s.foreLeft : fist);
        }
        if (k < 0) a = -soft(t / (impact * .7));
        else if (done < 0) a = (float) mix(-1, 1, soft(k / across));
        else a = 1 - soft((done - open) / 15);
        Stance bent = s.copy();
        // First he opens his chest, then he throws himself after his fists.
        if (a < 0) back(bent, .02, -.12, 0, 0).set("head", -.05, 0, 0).move(0, 5, 0);
        else back(bent, .22, .40, 0, 0).set("head", .32, 0, 0).move(0, -2, 4);
        s = s.towards(bent, Math.abs(a));
        lean(s, 1, a > 0 ? a : 0);
        s.add("jaw", (done < 10 ? .7 : .1) * Math.abs(a), 0, 0);
        return s;
    }

    /** A jolt that is strongest in tick 0: it swells for four ticks and fades slowly. */
    private static double heave(int since, double fades) {
        return since < 0 ? drop((since + 4) / 4.0) : Math.exp(-since * fades);
    }

    /** Both hands on the edge, he heaves and the mountain on his back spits. */
    private Stance spitting(int t) {
        double k = soft(t / 14.0) * (1 - soft((t - fight.length() + 12) / 12.0));
        Stance s = watching(t), low = s.copy();
        int since = t - KragorFight.SPITS;
        double heave = Math.max(heave(since < 0 ? since : since % 16, .28), heave(since % 16 - 16, .28));
        back(low, .26 - .22 * heave, .34 - .30 * heave, lookX * .012, 0)
                .set("head", .45 - .5 * heave, low.angles("head")[1], .04 * Math.sin(t * 1.3))
                .set("jaw", .2 + .8 * heave, 0, 0)
                .move(0, -5 + 8 * heave, 2);
        return s.towards(low, (float) k);
    }

    /** Arms wide open, his head thrown back. */
    private Stance roaring(int t, double share) {
        double shake = .03 * Math.sin(t * 1.9);
        Stance s = watching(t), high = s.copy();
        back(high, -.10 + shake * .3, -.26 + shake, 0, shake * .5)
                .set("head", -.62 + shake, shake * 2, shake)
                .set("jaw", 1.05 + shake, 0, 0)
                .move(0, 9, 2);
        for (int side = -1; side <= 1; side += 2) {
            Foot up = new Foot(side * 46, 46 + 14 * (float) shake, 14, COCKED + .5f, side * .5f);
            high.foreFeet(side > 0 ? up : high.foreRight, side > 0 ? high.foreLeft : up);
        }
        return s.towards(high, (float) share);
    }

    // ---------------------------------------------------------------- feats

    private Stance raining(int t) {
        // He ducks, and then everything goes up at once.
        Stance s = watching(t);
        if (t < 18) return s.towards(ducked(t), soft(t / 14.0));
        return ducked(t).towards(roaring(t, 1), soft((t - 18) / 8.0));
    }

    private Stance ducked(int t) {
        double shake = .03 * Math.sin(t * 2.4);
        Stance s = ready(t);
        back(s, .28, .42 + shake, 0, shake).set("head", .55 + shake, 0, 0).set("jaw", .05, 0, 0);
        return s.move(0, -8, -4);
    }

    /** Behind his fists, as small as he gets. */
    private Stance hidden(int t) {
        double shake = .008 * Math.sin(t * 2.6), slow = Math.sin(t * .045);
        Stance s = ready(t);
        back(s, .20, .34 + shake, .05 * slow, 0)
                .set("head", .50 + .03 * slow, .08 * slow, 0)
                .set("jaw", 0, 0, 0);
        for (int side = -1; side <= 1; side += 2) {
            Foot guard = new Foot(side * 11, 21 + (float) slow * .6f, 36, -.75f, -side * .35f);
            s.foreFeet(side > 0 ? guard : s.foreRight, side > 0 ? s.foreLeft : guard);
        }
        return s.move(0, -7, 0);
    }

    private Stance shelled(int t) {
        Stance s = hidden(t);
        if (t < KragorFight.HIDES) return watching(t).towards(s, soft(t / 20.0));
        int late = t - KragorFight.SHELL;
        if (late > 0) return s.towards(roaring(t, 1), soft((late - KragorFight.NOVA + 9) / 8.0));
        int k = t - fight.blow();
        // Nothing follows any more: he only waits for his shell to burst.
        if (k > KragorFight.EACH || fight.blow() + KragorFight.EACH > KragorFight.SHELL) return s;
        Stance blow = punching(ready(t), k, KragorFight.STRIKES, 1, 0);
        // The other fist stays before his face.
        if (fight.side() > 0) blow.foreLeft = s.foreLeft;
        else blow.foreRight = s.foreRight;
        blow.set("jaw", 0, 0, 0);
        return s.towards(blow, soft(k / 8.0) * (1 - soft((k - KragorFight.STRIKES - 2) / 8.0)));
    }

    private Stance flooding(int t) {
        if (t < KragorFight.RISES - 6) {
            // Both fists on the rock, and the columns jump out of it.
            Stance s = ready(t);
            for (int side = -1; side <= 1; side += 2) {
                Foot rest = rest(side);
                Foot fist = strike(side, rest.move(0, -1, 0), side * 9.4, -5, t, POUNDS, 12);
                s.foreFeet(side > 0 ? fist : s.foreRight, side > 0 ? s.foreLeft : fist);
            }
            float a = weight(t, POUNDS, 12);
            return a < 0
                    ? back(s, .10 + .2 * a, .17 + .7 * a, 0, 0).move(0, -20 * a, 0)
                    : back(s, .10 + .12 * a, .17 + .2 * a, 0, 0);
        }
        if (fight.flooded >= 0)
            return after(ducked(t).towards(watching(t), soft((t - fight.flooded - 6) / 18.0)), -1, t);
        int k = t - KragorFight.SMASHES;
        // He lifts the lava with both arms.
        if (k < 0) return after(lifting(t), 1, t);
        int each = k % KragorFight.NEXT;
        boolean far = KragorFight.far(fight.goalX(), fight.goalZ()) > KragorFight.LONGEST;
        return after(
                far ? hurling(t, each) : punching(watching(t), each, KragorFight.WARNS, 5, 1),
                2 + k / KragorFight.NEXT,
                t);
    }

    /** Leads from the last stance of one part of a long act into the next part. */
    private Stance after(Stance s, int next, int t) {
        if (next != part || t < began) {
            part = next;
            began = t;
            left = shown;
        }
        return left == null ? s : left.towards(s, soft((t - began) / 10.0));
    }

    private Stance lifting(int t) {
        double up = Math.clamp((t - KragorFight.RISES) / 50.0, 0, 1), shake = .02 * Math.sin(t * 2.1);
        Stance s = ready(t);
        back(s, .12 - .16 * up, .20 - .30 * up + shake, 0, 0)
                .set("head", .3 - .45 * up, 0, shake)
                .set("jaw", .3 + .4 * up, 0, 0);
        for (int side = -1; side <= 1; side += 2) {
            Foot hand = new Foot(
                    side * (30 + 8 * (float) up), 14 + 30 * (float) up, 26, -1.7f - .8f * (float) up, side * .3f);
            s.foreFeet(side > 0 ? hand : s.foreRight, side > 0 ? s.foreLeft : hand);
        }
        return s;
    }

    /** What is too far for his fists gets a rock out of the volcano. */
    private Stance hurling(int t, int each) {
        double heave = heave(each - KragorFight.WARNS + KragorFight.FLIES, .16);
        Stance s = watching(t);
        double way = KragorFight.way(fight.goalX(), fight.goalZ());
        back(s, .24 - .26 * heave, .32 - .36 * heave, way * .4, 0)
                .set("head", .40 - .7 * heave, way * .8, 0)
                .set("jaw", .2 + .8 * heave, 0, 0);
        return s.move(0, -6 + 10 * heave, 0);
    }

    /** His chest lies over the edge and his head on the rock. */
    private Stance lying(int t) {
        double pant = Math.sin(t * .28);
        Stance s = ready(t);
        s.hips(0, 7 + .4 * pant, 9);
        s.set("belly", .74 + .01 * pant, .04, 0)
                .set("chest", .52 + .015 * pant, .05, .04)
                .set("cone", -.62, 0, 0)
                .set("peak", -.14, 0, 0)
                .set("head", -.18 + .02 * pant, LIES_YAW, .16)
                .set("jaw", .42 + .06 * pant, 0, 0);
        return s.foreFeet(
                rest(1).move(9, -1, 14).pitched(.05f), rest(-1).move(-11, -1, 9).pitched(.05f));
    }

    private Stance stunned(int t) {
        Stance rest = watching(t), s = lying(t);
        if (t < 10) return rest.towards(s, drop(t / 10.0));
        return s.towards(rest, soft((t - fight.length() + 15) / 15.0));
    }

    // ---------------------------------------------------------------- the beginning and the end

    /**
     * An island comes out of the lava, and it is the mountain on his back. One fist grabs the edge, then the other; he
     * pulls himself up and roars.
     */
    private Stance entering(int t) {
        Stance s = watching(t), low = ready(t);
        back(low, .35, .45, 0, 0).set("head", .5, 0, 0).move(0, mix(-104, -48, soft((t - 1) / 18.0)), 0);
        float up = soft((t - SECOND - 2) / 24.0);
        s = low.towards(s, up);
        s.foreFeet(climbing(1, t - FIRST), climbing(-1, t - SECOND));
        if (t < KragorFight.ROAR - 8) return s;
        double roar = soft((t - KragorFight.ROAR + 8) / 8.0) * (1 - soft((t - KragorFight.ENTRANCE + 12) / 12.0));
        return s.towards(roaring(t, 1), (float) roar);
    }

    private Foot climbing(int side, int t) {
        Foot rest = rest(side),
                below = rest.move(-side * 6, -70, -18),
                over = rest.move(0, 17, -5).pitched(-1.5f);
        if (t < -11) return below;
        if (t < -4) {
            // Out of the lava first, and only then forward, or the fist would come through the rock.
            double k = (t + 11) / 7.0, ahead = k * k * k, high = 1 - (1 - k) * (1 - k);
            return new Foot(
                    (float) mix(below.x(), over.x(), ahead),
                    (float) mix(below.y(), over.y(), high),
                    (float) mix(below.z(), over.z(), ahead),
                    (float) mix(below.pitch(), over.pitch(), high),
                    over.yaw());
        }
        return hammer(over, rest, (t + 4) / 4.0);
    }

    /** He rears up once more, goes cold and sinks; one fist holds on to the edge a little longer. */
    @Override
    Stance falls(int k) {
        Stance cry = roaring(k, 1);
        if (k < 16) return shown.towards(cry, soft(k / 9.0));
        double sinks = Math.pow(Math.clamp((k - 22) / (FALL - 30.0), 0, 1), 1.5), stiff = soft((k - 16) / 10.0);
        Stance s = cry.copy();
        back(s, mix(-.10, -.16, stiff), mix(-.26, -.10, stiff), 0, .16 * sinks)
                .set("head", mix(-.62, -.30, stiff), .15 * stiff, .22 * stiff)
                .set("jaw", mix(1.05, .5, stiff), 0, 0);
        float down = (float) (92 * sinks);
        s.move(0, -down, -8 * sinks);
        Foot rest = rest(-1);
        // The right arm goes down with him; the left one falls on the rock, slides back and is gone.
        Foot falls = s.foreRight.move(0, -down * 1.1f, 0);
        Foot holds = hammer(s.foreLeft, rest, (k - HOLDS + 9) / 9.0);
        double slides = drop((k - 48) / (FALL - 50.0));
        return s.foreFeet(
                falls,
                k < HOLDS - 9 ? s.foreLeft : holds.move(0, (float) (-60 * slides), (float) (-20 * Math.sqrt(slides))));
    }

    @Override
    Stance hold(Act act, int t) {
        return switch (act) {
            case ENTER -> entering(t);
            case WATCH -> watching(t);
            case PUNCH -> punching(watching(t), t, fight.impact(), fight.open(), 0);
            case POUND -> pounding(t);
            case CLAP -> clapping(t);
            case SPIT -> spitting(t);
            case RAIN -> raining(t);
            case SHELL -> shelled(t);
            case FLOOD -> flooding(t);
            case STUN -> stunned(t);
        };
    }

    @Override
    void shake(Stance s, float jolt) {
        s.add("chest", -jolt * .4, 0, 0).add("head", -jolt * 1.1, jolt * .5, 0).add("jaw", jolt * 1.3, 0, 0);
    }
}
