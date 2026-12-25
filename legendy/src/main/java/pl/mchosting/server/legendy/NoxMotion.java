package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.NoxFight.CLIMBS;
import static pl.mchosting.server.legendy.NoxFight.COMES;
import static pl.mchosting.server.legendy.NoxFight.CROUCHES;
import static pl.mchosting.server.legendy.NoxFight.GROWS;
import static pl.mchosting.server.legendy.NoxFight.RISES;
import static pl.mchosting.server.legendy.NoxFight.STANDS_AT;
import static pl.mchosting.server.legendy.NoxFight.TIME;

import pl.mchosting.server.legendy.NoxFight.Act;
import pl.mchosting.server.legendy.NoxFight.Sickle;
import pl.mchosting.server.legendy.NoxFight.Star;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;
import pl.mchosting.server.legendy.rig.Stance.Foot;

/**
 * How Nox moves. He has no legs: he hovers over his own shadow, leans to where he goes, and all that hangs on him follows
 * a moment later. Whenever he disappears he goes down into the floor as if it were water, and he comes out of it like
 * that somewhere else. The {@link NoxFight} says what he does and when.
 */
final class NoxMotion extends FootMotion<Act> {
    /** Ticks of his end: when the light has him on the floor, when he melts, when he is gone, and when all is over. */
    static final int COWERS = 18, MELTS = 46, FADED = 74, ENDS = 214;

    /** How high over the floor he hovers, and how far he goes down until nothing of him is to be seen. */
    private static final double HOVERS = .75, DEEP = 7.8;
    /** How high the point of his hood is over his feet, and how far it looks out of the floor while he hunts. */
    private static final double HOOD = 6.8, FIN = 2.3;
    /** From the fist to the point of a dagger, in units: ahead and up. */
    static final double POINT = 20.7, CURVE = 4.7;
    /** What he hides behind when he is up in the sky: how far under the middle of the sun his feet are. */
    private static final double UNDER = 3;

    private final NoxFight fight;

    /** How deep he is in the floor, 0 to 1. */
    private double deep;
    /** Whether he has been in the sky and comes down from there. */
    private boolean aloft;
    /** How far under the floor he was when he was caught. */
    private double under;
    /** The sickle of his that he throws next or has just thrown, and from which side. */
    private Sickle mine;

    private int side = 1;

    /** What hangs on him: the smoke, the strips of his robe, the cape, the scarves and the point of his hood. */
    private final Loose smoke = new Loose(), smoke2 = new Loose(), smoke3 = new Loose(), drifts = new Loose();

    private final Loose robe = new Loose(), wide = new Loose(), cape = new Loose(), hem = new Loose();
    private final Loose scarf = new Loose(), scarf2 = new Loose(), hood = new Loose(), hood2 = new Loose();
    /** How far the sun behind him has turned. */
    private double sun;

    NoxMotion(Rig rig, NoxFight fight) {
        super(rig, fight, ENDS, "blade_r", 0, 5.2);
        this.fight = fight;
    }

    @Override
    double ground(double px, double pz) {
        return 0;
    }

    /** Whether he moves so fast that the client has to follow every tick. */
    boolean hurries() {
        return Math.hypot(x - lastX, z - lastZ) > .5 || Math.abs(y - lastY) > .3;
    }

    /** Whether he is up in the sky or on his way down from there, so that no shadow lies under him. */
    boolean aloft() {
        return aloft;
    }

    // ---------------------------------------------------------------- how he holds himself

    /** Without legs, a dagger in each hand. */
    private static Stance floats(Foot right, Foot left) {
        Stance s = Stance.floating();
        s.arms = true;
        return s.elbows(.8, -.35, -.5).foreFeet(right, left);
    }

    /** Where a fist is, how far its dagger looks down, and how far to his right side. */
    private static Foot fist(double x, double y, double z, double down, double turn) {
        return new Foot((float) x, (float) y, (float) z, (float) down, (float) turn);
    }

    /** Both hands as mirror images of each other, seen from the right one. */
    private static Stance floats(double x, double y, double z, double down, double turn) {
        return floats(fist(x, y, z, down, turn), fist(-x, y, z, down, -turn));
    }

    /** Holds his head so that he looks down and to his right side by so much, however his back is bent and turned. */
    private static Stance head(Stance s, double down, double turn, double lean) {
        return s.set("head", down - bent(s, 0), turn - bent(s, 1), lean);
    }

    /** The same the other way round, when {@code to} is -1. */
    private static Stance mirrored(Stance s, int to) {
        if (to > 0) return s;
        for (String bone : new String[] {"hips", "spine", "chest", "head"}) {
            float[] a = s.angles(bone);
            s.set(bone, a[0], -a[1], -a[2]);
        }
        s.x = -s.x;
        return s.foreFeet(mirrored(s.foreLeft), mirrored(s.foreRight));
    }

    private static Foot mirrored(Foot hand) {
        return new Foot(-hand.x(), hand.y(), hand.z(), hand.pitch(), -hand.yaw());
    }

    /** He is so far ahead of where the fight has him. */
    private void lunges(double far) {
        x += far * Math.sin(yaw);
        z += far * Math.cos(yaw);
    }

    /** He goes on hovering before whoever he looks at, one dagger ahead of the other. */
    private Stance guards() {
        double b = breath(), w = sways();
        Stance s = floats(fist(13.5, 27 + .5 * b, 11, -.15 + .04 * b, -.45), fist(-14.5, 24.5 - .4 * b, 7.5, .45, .55));
        back(s, .17 + .03 * b, .16 * w, .04 * w);
        return head(s, .8 * looksDown(), .9 * looks(), .06 * w);
    }

    /** His arms crossed over his chest, his head bowed. */
    private Stance sleeps() {
        Stance s = floats(fist(-5, 36, 11, -1.25, -.9), fist(5, 34, 12, -1.25, .9));
        back(s, .1, 0, 0).elbows(.9, -.4, .1);
        return head(s, .7, 0, 0);
    }

    /** Out of breath, his arms hang down. */
    private Stance spent(double since) {
        double pant = Math.sin(since * .4);
        Stance s = floats(fist(11, 15 + .6 * pant, 9, 1.0, -.15), fist(-11, 14 - .5 * pant, 10, 1.05, .15));
        back(s.hips(0, -4 + .7 * pant, 0), .62 + .07 * pant, 0, .06 * Math.sin(since * .19));
        return head(s, .95 + .1 * pant, .16 * Math.sin(since * .17), .1 * Math.sin(since * .13));
    }

    /** What he does after a blow: he lies open for a while, and then he is on his guard again. */
    private Stance recovers(int t, Stance open) {
        int since = t - fight.weary() - fight.open();
        return since < 0 ? open : blend(open, guards(), soft(since / 10.0));
    }

    // ---------------------------------------------------------------- from behind

    /** Out of the floor, both daggers raised behind his head. */
    private Stance raises(double more) {
        Stance s = floats(13, 51 + more, -2 - more, -2.1, .2);
        back(s.hips(0, 1, -1.5), -.20 - .04 * more, 0, 0).elbows(1, .2, -.2);
        return head(s, .5, .6 * looks(), 0);
    }

    /** They come down before him, as far out as he can reach. */
    private Stance slashes() {
        Stance s = floats(10, 17, 22, .5, .55);
        back(s.hips(0, -5, 7), .62, 0, 0).elbows(1, -.1, 0);
        return head(s, .3, 0, 0);
    }

    /** Both are in the floor, and he pulls at them. */
    private Stance stuck(double since, double open) {
        double tug = tugs(since, open), rings = Math.exp(-since * .3) * Math.sin(since * 2.1);
        Stance s = floats(
                fist(8.5, 9 + .7 * tug, 21, 1.12 + .05 * rings, .25),
                fist(-8.5, 9 + .7 * tug, 20, 1.12 - .05 * rings, -.25));
        back(s.hips(0, -9.5 + 2 * tug, 3 - 3 * tug), .95 - .42 * tug, .08 * tug * Math.sin(since * .6), 0);
        return head(s, .8 - .35 * tug + .06 * Math.sin(since * .3), .16 * tug * Math.sin(since * .5), 0);
    }

    /** How far he throws himself forward, so that the points of his daggers come down just before the edge of the cut. */
    private static final double LUNGES = .3;

    private Stance stabs(int t) {
        int impact = fight.impact(), left = impact - t;
        if (fight.cuts > 0 || t < fight.slides() + 2) return part(0, t, 5, sleeps());
        if (left > 4) return part(1, t, 3, raises(0));
        if (left > 0) {
            lunges(LUNGES * drop((4 - left) / 4.0));
            return part(2, t, 0, blend(raises(1.5), slashes(), drop((4 - left) / 4.0)));
        }
        lunges(LUNGES * (1 - soft((-left - 40) / 20.0)));
        if (left == 0) return part(3, t, 0, slashes());
        return part(4, t, 4, recovers(t, stuck(-left, fight.open())));
    }

    // ---------------------------------------------------------------- the knives

    /** Knives between his fingers, his arms crossed before him. */
    private Stance loads(double k) {
        Stance s = floats(fist(-6, 38, 13, -.8, -1.1), fist(6, 35, 15, -.8, 1.1));
        back(s.hips(0, 0, -2.5 * k), -.06 - .16 * k, 0, 0).elbows(.9, -.3, .2);
        return head(s, .7 * looksDown(), .8 * looks(), 0);
    }

    /** They have left his hands. */
    private Stance flings() {
        Stance s = floats(20, 32, 8, .1, 1.1);
        back(s.hips(0, -1.5, 4), .34, 0, 0).elbows(.7, -.1, -.6);
        return head(s, .6 * looksDown(), .8 * looks(), 0);
    }

    /** He reaches out for them, and then he pulls. */
    private Stance calls(double pull) {
        Stance s =
                floats(mix(9, 15, pull), mix(37, 26, pull), mix(17, -5, pull), mix(-.5, .3, pull), mix(-.1, .5, pull));
        back(s.hips(0, 0, mix(3, -4, pull)), mix(.3, -.24, pull), 0, 0);
        return head(s, .7 * looksDown(), .8 * looks(), 0);
    }

    private Stance juggles(int t) {
        if (t < COMES || fight.flight < 0) return part(0, t, 8, guards());
        if (t >= fight.weary()) return part(9, t, 9, recovers(t, spent(t - fight.weary())));
        int left = fight.impact() - t, since = t - fight.throwing();
        // Between two flights he is on his way through the floor.
        if (since < 0) return part(8, t, 6, left > -5 ? fight.flight == 2 ? calls(1) : flings() : loads(0));
        if (fight.flight == 1)
            return part(1, t, left > 3 ? 7 : 2, calls(left > 3 ? 0 : 1)).add("chest", 0, .01 * Math.sin(t * 2.4), 0);
        return left > 3
                ? part(2 + 2 * fight.flight, t, 7, loads(soft(since / 20.0)))
                : part(3 + 2 * fight.flight, t, 2, flings());
    }

    // ---------------------------------------------------------------- the sickles

    /** Both daggers far back on his right side, close over the floor. */
    private Stance winds(double k) {
        Stance s = floats(fist(17, 22 - 2 * k, -9, .2, 2.3), fist(8, 25 - 2 * k, 9, .1, 1.3));
        back(s.hips(1, -3 - 2 * k, -1), .30, .55 + .35 * k, .08);
        return head(s, .7 * looksDown(), .9 * looks(), 0);
    }

    /** They have gone round to the other side, and the sickle has left them. */
    private Stance sweeps() {
        Stance s = floats(fist(-8, 18, 20, .1, -.8), fist(-19, 21, 4, .1, -1.9));
        back(s.hips(-1, -4, 3), .36, -.85, -.08);
        return head(s, .7 * looksDown(), .8 * looks(), 0);
    }

    private Stance reaps(int t) {
        if (t >= fight.weary()) return part(1, t, 9, recovers(t, spent(t - fight.weary())));
        for (Sickle sickle : fight.sickles)
            if (sickle.who == 0 && sickle != mine && fight.now() < sickle.born) {
                mine = sickle;
                side = -side;
            }
        int left = mine == null ? -100 : mine.born - fight.now();
        if (left > 0) return part(2 * mine.born, t, 8, mirrored(winds(1 - soft(left / 16.0)), side));
        if (left > -14) return part(2 * mine.born + 1, t, 3, mirrored(sweeps(), side));
        return part(0, t, 8, guards());
    }

    // ---------------------------------------------------------------- the star

    /** How much lower he is when he pierces: the dagger goes through people, not over their heads. */
    private static final double SKIMS = 1.9;

    private double skims;

    /** He is that low from a moment before the first cut of his star to the last one. */
    private void skims(Act act) {
        Star star = act == Act.STAR ? fight.star : null;
        boolean low = star != null && star.who() == 0 && fight.now() >= star.first() - 4 && fight.now() < star.ends();
        skims += ((low ? SKIMS : 0) - skims) * .45;
        y -= skims;
    }

    /** Stretched out behind the point of a dagger, and the other one cuts beside him. */
    private Stance pierces() {
        Stance s = floats(fist(6, 26, 28, .1, -.1), fist(-17, 17, 0, .1, -1.3));
        s.hips(0, -6, 4).set("hips", 1.05, 0, 0).set("spine", .15, 0, 0).set("chest", .1, -.25, 0);
        return head(s.elbows(.6, .2, .2), .2, 0, 0);
    }

    /** Both daggers over his head, their points down. */
    private Stance plunges() {
        Stance s = floats(7, 51, 9, 1.35, .1);
        back(s, -.24, 0, 0).elbows(1, .2, 0);
        return head(s, .75, 0, 0);
    }

    /** How high he leaps before he comes down on the middle of the star, in blocks, and ticks of the leap. */
    private static final double LEAPS = 7.5;

    private static final int UP = 22, DOWN = 7;

    private Stance draws(int t) {
        Star star = fight.star;
        int now = fight.now();
        if (star == null) return part(0, t, 5, sleeps());
        if (now < star.first() && star.who() == 0) {
            // Like somebody who waits for the start of a race.
            double k = soft((now - star.first() + 10) / 9.0);
            Stance s = blend(loads(0), mirrored(winds(1), -1), (float) k);
            return part(1, t, 4, s);
        }
        if (now < star.ends()) {
            if (star.who() != 0) return part(2, t, 8, sleeps());
            int cut = (now - star.first()) / star.every();
            return part(10 + cut, t, 2, mirrored(pierces(), cut % 2 == 0 ? 1 : -1));
        }
        int left = fight.impact() - t;
        if (left > 0) {
            y += left > DOWN
                    ? LEAPS * soft((UP - left) / (double) (UP - DOWN))
                    : LEAPS * (1 - drop((DOWN - left) / (double) DOWN));
            if (left > UP) return part(3, t, 5, winds(.5));
            return left > 3
                    ? part(4, t, 8, plunges())
                    : part(5, t, 0, blend(plunges(), stuck(0, 60), drop((4 - left) / 4.0)));
        }
        return part(6, t, 0, recovers(t, stuck(-left, fight.open())));
    }

    // ---------------------------------------------------------------- the chessboard

    /** One hand is lifted and comes down on the board: 0 is at rest, 1 lifted, 2 down. */
    private Stance deals(double hand) {
        double up = Math.min(1, hand), down = Math.max(0, hand - 1);
        Foot right = fist(15, 30, 10, -.2, .3)
                .towards(fist(11, 55, 1, -2.0, .1), (float) up)
                .towards(fist(8, 23, 21, .7, .1), (float) down);
        Stance s = floats(right, fist(-18, 31, 6, -.15, -.8));
        back(s, .1 - .22 * up + .5 * down, .3 * up - .5 * down, 0);
        return head(s, .75 * looksDown(), .8 * looks(), 0);
    }

    private Stance plays(int t) {
        if (t >= fight.weary()) return part(100, t, 10, recovers(t, spent(t - fight.weary())));
        y += 1.8 * soft((t - 4) / 14.0);
        int left = fight.impact() - t;
        if (left > NoxFight.BEATS) return part(0, t, 8, deals(0));
        double hand = left > 4 ? soft((NoxFight.BEATS - left) / 16.0) : 1 + drop((4 - left) / 4.0);
        // In the tick in which the squares close the next ones are dealt.
        int turn = left <= 0 ? fight.beat + 1 : fight.beat;
        return part(1 + turn, t, 5, mirrored(deals(hand), turn % 2 == 0 ? 1 : -1));
    }

    // ---------------------------------------------------------------- darkness

    private Stance darkens(int t) {
        if (t >= fight.back() - GROWS) return part(3, t, 6, guards());
        int left = fight.impact() - t;
        if (!fight.dashes.isEmpty() && left <= 4 && left > -6) {
            deep = 0;
            y -= SKIMS - skims;
            return part(2, t, 0, pierces());
        }
        // One hand puts out the light over his head.
        double up = soft(t / 9.0), shut = drop((t - 11) / 5.0);
        Foot high = fist(9, 27, 8, -.2, .1)
                .towards(fist(8, 57, 4, -1.6, 0), (float) up)
                .towards(fist(4, 38, 14, -1.2, -.6), (float) shut);
        Stance s = floats(high, fist(-13, 25, 8, .3, .4));
        back(s, -.2 * up + .4 * shut, 0, 0);
        return part(1, t, 0, head(s, -.3 * up + .9 * shut, 0, 0));
    }

    // ---------------------------------------------------------------- the hunt

    /** Only the point of his hood, the horns of the moon and two blades look out of the floor. */
    private Stance hunts() {
        Stance s = floats(9.5, 35, 12, -1.4, .12);
        back(s, .12, 0, 0);
        return head(s, .2, 0, 0);
    }

    /** He is out of it down to his belt. */
    private Stance pounces() {
        Stance s = floats(8, 41, 22, -.05, .15);
        back(s, .7, 0, 0).elbows(1, .1, -.1);
        return head(s, .25, 0, 0);
    }

    private Stance prowls(int t) {
        if (t >= TIME) {
            // He has all of the night to himself, and grows with it.
            int left = fight.impact() - t;
            double k = soft((t - TIME) / 24.0);
            deep = 1 - k;
            size = 1 + .4 * k * (1 - soft((-left - 4) / 12.0));
            if (left > 4) return part(3, t, 6, raises(2));
            return left > 0
                    ? part(4, t, 0, blend(raises(2), slashes(), drop((4 - left) / 4.0)))
                    : part(5, t, 8, left > -4 ? slashes() : guards());
        }
        if (t < NoxFight.GUARDS) {
            // He laughs at them, and is gone.
            double laughs = Math.abs(Math.sin(t * .8)) * soft((t - 4) / 5.0) * (1 - soft((t - 18) / 5.0));
            Stance s = floats(19, 32 + 2 * laughs, 5, -.2, .9);
            back(s, -.22 + .10 * laughs, 0, 0);
            return part(0, t, 7, head(s, -.15 + .12 * laughs, 0, .06 * Math.sin(t * .4)));
        }
        deep = 0;
        int crouches = fight.crouches();
        double
                pounce =
                        crouches < CROUCHES - 3
                                ? 0
                                : Math.sin(Math.PI * Math.min(1, (crouches - CROUCHES + 4) / (NoxFight.POUNCES + 2.0))),
                ducks = crouches < 0 ? 0 : soft(crouches / 10.0) * (1 - pounce);
        double out = FIN + .15 * Math.sin(fight.now() * .16) - .8 * ducks + 3 * pounce;
        out = mix(0, out, soft((t - NoxFight.GUARDS) / 14.0));
        y = out - HOOD - HOVERS;
        if (pounce > 0) return part(2, t, 3, pounces());
        return part(1, t, 6, hunts()).add("chest", 0, 0, ducks * .03 * Math.sin(t * 2.6));
    }

    // ---------------------------------------------------------------- the eye

    /** He is so far on his way to the eye in the sky, 0 to 1, and grows small with the distance. */
    private void soars(double k) {
        x = mix(x, fight.eyeX(), k);
        z = mix(z, fight.eyeZ(), k);
        y = mix(y, NoxFight.HIGH - UNDER * .3, k);
        size = mix(1, .3, k);
    }

    private Stance climbs(int t) {
        aloft = t > CLIMBS - 6;
        deep = 0;
        if (t < 7) return part(0, t, 5, winds(1));
        Stance up = floats(12, 20, -7, .9, .3);
        back(up, .5, 0, 0);
        head(up, -.3, 0, 0);
        double k = drop((t - 6) / (CLIMBS - 6.0));
        if (t > CLIMBS) k = 1 - soft((t - fight.back() + GROWS) / (double) GROWS);
        soars(k);
        if (k >= 1) size = 0;
        return k > .01 ? part(1, t, 5, up) : part(2, t, 8, guards());
    }

    // ---------------------------------------------------------------- when he is beaten for a while, and when he is
    // not

    /** The light is in his eyes: he sags, and one arm is before his mask. */
    private Stance dazed(double t) {
        double w = t * .15;
        Stance s =
                floats(fist(12, 9 + .5 * Math.sin(w), 11, .75, .1), fist(-2.5, 34 + Math.sin(w * 1.3), 17, -.2, 1.2));
        back(
                s.hips(.6 * Math.sin(w), -10 + .8 * Math.sin(w * 1.7), -2),
                .62 + .05 * Math.sin(w * 1.6),
                .1 * Math.sin(w),
                .08 * Math.sin(w));
        return head(s, .9 + .1 * Math.cos(w), .2 * Math.sin(w), .22 * Math.sin(w + .8));
    }

    private Stance stunned(int t) {
        if (t == 0) under = aloft ? 0 : Math.min(0, lastY - HOVERS);
        if (aloft) {
            soars(1 - drop((t + 1) / 12.0));
            if (t >= 11) aloft = false;
        }
        // The light drags him out of the floor.
        y += under * (1 - soft((t + 1) / 8.0));
        int ends = fight.length() - 14;
        double thud = Math.exp(-Math.max(0, t - 9) * .35);
        Stance s = dazed(t);
        s.move(0, -1.2 * thud, 0).add("chest", .2 * thud, 0, 0);
        return t < ends ? s : blend(s, guards(), soft((t - ends) / 14.0));
    }

    /** What he has hidden under his hood wants out, and he shows it. */
    private Stance rages(int t) {
        int since = t - NoxFight.BURST;
        double shake = .05 * Math.sin(t * 2.6) * soft(t / 12.0);
        if (since < 0) {
            Stance s = floats(5, 45, 13, -1.45, -.25);
            back(s.hips(0, -4 * soft(t / 20.0), 0), .6 + shake, 0, shake).elbows(1, 0, 0);
            return part(0, t, 9, head(s, .95 + shake, 0, -shake));
        }
        y += 1.7 * soft(since / 7.0) * (1 - soft((since - 16) / 14.0));
        shake *= Math.exp(-since * .1);
        Stance s = floats(21, 43, -3, -.8, 1.0);
        back(s, -.38 + shake, 0, 0).elbows(.7, -.2, -.3);
        head(s, -.12, 0, shake);
        return since < 20 ? part(1, t, 3, s) : part(2, t, 12, guards());
    }

    // ---------------------------------------------------------------- how he comes and how he goes

    private Stance enters(int t) {
        deep = 1 - soft((t - RISES) / (double) (STANDS_AT - RISES));
        if (t < STANDS_AT) return part(0, t, 0, sleeps());
        if (t < STANDS_AT + 16) {
            Stance s = floats(20, 34, 4, -.3, 1.15);
            back(s.hips(0, .5, 0), -.16, 0, 0);
            return part(1, t, 6, head(s, .3 * looksDown(), 0, 0));
        }
        return part(2, t, 11, guards());
    }

    private double overX, overY, overZ;

    /** The light of a whole sun falls on a shadow: both arms before his face, he goes down and melts away. */
    @Override
    Stance falls(int k) {
        if (k == 0) {
            overX = lastX - x;
            overY = lastY - HOVERS;
            overZ = lastZ - z;
        }
        double air = 1 - drop((k + 1) / 10.0), pain = Math.sin(k * 1.9) * (1 - soft((k - 30) / 20.0));
        x += overX * air;
        y += HOVERS + overY * air;
        z += overZ * air;
        double low = soft((k - 6) / (double) COWERS), melts = soft((k - MELTS) / (double) (FADED - MELTS));
        size = k < FADED ? 1 : 0;
        y -= DEEP * melts;
        Stance s = floats(
                fist(4, mix(48, 38, low), 15, -1.2, -.9 + .06 * pain),
                fist(-3, mix(44, 34, low), 17, -1.1, 1.0 - .06 * pain));
        back(s.hips(0, -11 * low, -3 * low), mix(-.35, .55, low) + .03 * pain, .05 * pain, 0)
                .elbows(1, .1, 0);
        head(s, mix(-.1, .9, low), .3, .1 + .04 * pain);
        // One hand is the last thing that is to be seen of him.
        Foot begs = fist(5, 58, 6, -1.5, 0);
        s.foreFeet(s.foreRight.towards(begs, (float) melts), s.foreLeft);
        return loose(blend(shown, s, soft(k / 9.0)));
    }

    // ---------------------------------------------------------------- all of it

    @Override
    Stance hold(Act act, int t) {
        size = 1;
        deep = soft(fight.sunk(t));
        if (act != Act.EYE && act != Act.STUN) aloft = false;
        y += HOVERS + .12 * Math.sin(fight.now() * .09);
        skims(act);
        Stance s = acts(act, t);
        y -= DEEP * deep * size;
        if (deep > .99) size = 0;
        return loose(s);
    }

    private Stance acts(Act act, int t) {
        return switch (act) {
            case ENTER -> enters(t);
            case WATCH -> guards();
            case BACKSTAB -> stabs(t);
            case KNIVES -> juggles(t);
            case SICKLES -> reaps(t);
            case STAR -> draws(t);
            case BOARD -> plays(t);
            case DARKNESS -> darkens(t);
            case BRAZIERS -> prowls(t);
            case EYE -> climbs(t);
            case RAGE -> rages(t);
            case STUN -> stunned(t);
        };
    }

    /** What hangs on him goes where he came from, and is never quite still. */
    private Stance loose(Stance s) {
        double dx = x - lastX, dz = z - lastZ, rises = y - lastY;
        // Whoever comes out of the floor somewhere else has not gone there.
        if (Math.hypot(dx, dz) > 4 || Math.abs(rises) > 3) dx = dz = rises = 0;
        double sin = Math.sin(yaw), cos = Math.cos(yaw);
        double ahead = Math.clamp(dx * sin + dz * cos, -.8, 1.1), aside = Math.clamp(dx * cos - dz * sin, -.8, .8);
        rises = Math.clamp(rises, -.9, .9);
        int now = fight.now();
        double wind = Math.sin(now * .11) + .5 * Math.sin(now * .27), hips = s.angles("hips")[0], bend = bent(s, 0);
        // He leans to where he goes.
        s.add("hips", .5 * Math.clamp(ahead, -.4, .5), 0, -.5 * Math.clamp(aside, -.5, .5));
        double back = 1.0 * ahead + .25 * Math.abs(aside);

        double drift = drifts.pulled(-.7 * aside + .05 * Math.sin(now * .13), .2, .7);
        double lies = Math.max(0, -s.y - 5) * .11, falls = .5 * Math.max(0, -rises);
        s.set("tail1", smoke.pulled(.10 + back + lies - .8 * hips + falls + .04 * wind, .20, .66), 0, drift);
        s.set(
                "tail2",
                smoke2.pulled(.18 + .4 * back + lies + .10 * Math.sin(now * .15), .16, .70),
                0,
                .16 * Math.sin(now * .12));
        s.set(
                "tail3",
                smoke3.pulled(.22 + .5 * back + lies + .16 * Math.sin(now * .15 - .9), .13, .74),
                0,
                .24 * Math.sin(now * .12 - 1));
        double swings = robe.pulled(.8 * back - .8 * hips + falls, .18, .70),
                open = wide.pulled(.12 + .5 * falls + .35 * Math.min(1, Math.abs(ahead)) + .5 * lies, .2, .68);
        s.both("front", Math.max(-.5, swings - .10 - open * .6) + .03 * wind, 0, .5 * open);
        s.both("side", swings * .9 + .03 * wind, 0, open + .03 * wind - .4 * drift);
        s.set("back", Math.max(.04, swings + .10 + open * .5) + .04 * wind, 0, .02 * wind);

        double hangs = Math.max(
                .05, cape.pulled(.14 + 1.1 * back - .8 * bend + 1.4 * falls - .3 * Math.max(0, rises), .16, .76));
        s.set("cape", Math.min(1.7, hangs + .02 * wind), 0, .03 * wind);
        s.set("cape2", hem.pulled(.10 + .4 * back + falls + .05 * wind, .11, .82), 0, .03 * wind);
        double flies = Math.max(.1, scarf.pulled(.34 + 1.3 * back - .8 * bend + 1.6 * falls, .14, .80));
        s.both("scarf", Math.min(2, flies + .06 * wind), .1, .16 + .05 * wind);
        s.both(
                "scarf2",
                scarf2.pulled(.2 + .3 * back + .12 * Math.sin(now * .17), .11, .84),
                0,
                .1 * Math.sin(now * .13));
        s.set("peak", hood.pulled(.5 - .35 * ahead - .5 * rises - .3 * (s.angles("head")[0]), .2, .74), 0, 0);
        s.set("peak2", hood2.pulled(-.75 + .5 * Math.abs(ahead) - .7 * rises + .04 * wind, .14, .80), 0, 0);
        sun += .012;
        s.set("halo", -.5 * bend, 0, 0);
        return s;
    }

    @Override
    void shake(Stance s, float jolt) {
        s.add("chest", -jolt * .3, 0, 0).add("head", -jolt * .8, jolt * .4, 0);
        // The flames of the covered sun go round; the moon lies still on its back.
        s.add("halo", 0, 0, fight.awakened() ? sun % (2 * Math.PI) : .03 * Math.sin(fight.now() * .05));
    }
}
