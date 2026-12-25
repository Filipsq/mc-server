package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LancerFight.PLINTH;

import pl.mchosting.server.legendy.LancerFight.Act;
import pl.mchosting.server.legendy.LancerFight.Dash;
import pl.mchosting.server.legendy.LancerFight.Obelisk;
import pl.mchosting.server.legendy.LancerFight.Wall;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;
import pl.mchosting.server.legendy.rig.Stance.Foot;

/**
 * How Avar fences. His left side is ahead and the point of the lance before the eyes of whoever he looks at; when he
 * draws it back, he is about to come after it. On foot he goes sideways round them, and once the sun has given him his
 * wings of light he does not touch the floor any more. The {@link LancerFight} says what he does and when.
 */
final class LancerMotion extends FootMotion<Act> {
    /** Ticks of his entrance: the sun falls on the statue, the stone cracks, and he steps out of it. */
    static final int SHINES = 8, CRACKS = 20, WAKES = 34;
    /** Ticks of his end: when he kneels, when he is of stone again, when that falls to dust, and when all is over. */
    static final int KNEELS = 14, STONE = 40, CRUMBLES = 58, ENDS = 100;

    /** Height of an ankle over the floor, and from the middle of the lance to its point, in units. */
    private static final float ANKLE = 2.6f;

    static final double TIP = 39.5;
    /** Where on the lance his right hand is as a rule. */
    private static final double GRIP = -14;
    /** How high over the floor he hovers, in blocks. */
    private static final double HOVERS = .55;
    /** How high over the court he disappears in the sun, in blocks. */
    private static final double SUN = 38;

    private final LancerFight fight;

    /** How far his wings are to be open, 0 to 1, how far lifted or beaten down, and how far they are laid round him. */
    private double spread, beat, wrap;

    private final Loose open = new Loose(), beats = new Loose(), wraps = new Loose();
    /** What hangs on him: his cape, its hem, his apron and the feathers of his crest. */
    private final Loose cape = new Loose(), hem = new Loose(), apron = new Loose(), crest = new Loose();
    /** How far the sun behind his shoulders has turned. */
    private double sun;
    /** How much of him is in the air, 0 to 1. */
    private double aloft;
    /** The way he looks while he commands the storm, seen from the way the fight says. */
    private double swung;
    /** How high he was when he was stunned. */
    private double over;

    LancerMotion(Rig rig, LancerFight fight) {
        super(rig, fight, ENDS, "lance", ANKLE, 4.9);
        this.fight = fight;
        aloft = fight.awakened() ? 1 : 0;
    }

    /** Whether he moves so fast that the client has to follow every tick. */
    boolean hurries() {
        return Math.abs(pace) > 3 || spun != 0;
    }

    // ---------------------------------------------------------------- where he is

    /** How high the floor is under him: what his statue stood on, what is left of an obelisk, or the court. */
    @Override
    double ground(double px, double pz) {
        if (pz < PLINTH + 2) return CourtLair.PLINTH;
        double high = 0;
        for (Obelisk obelisk : fight.obelisks) {
            double far = Math.hypot(px - obelisk.x, pz - obelisk.z);
            if (!obelisk.stands()) high = Math.max(high, CourtLair.STUMP * soft((Lair.OBELISK + 1.2 - far) / 1.1));
        }
        return high;
    }

    // ---------------------------------------------------------------- how he holds himself

    private static Stance stance(Foot right, Foot left) {
        Stance s = new Stance(right, left);
        s.arms = true;
        return s.elbows(.6, -.6, -.5).foreFeet(hand(15, 20, 3), hand(-15, 20, 3));
    }

    /** Holds his head so that he looks down and to his right side by so much, however his back is bent and turned. */
    private static Stance head(Stance s, double down, double turn, double lean) {
        return s.set("head", down - bent(s, 0), turn - bent(s, 1), lean);
    }

    /**
     * Holds the lance so that it goes through a spot.
     *
     * @param along which point of the lance is there
     * @param down how far its point looks down, and to his right side {@code turn}
     */
    private Stance lance(Stance s, double hx, double hy, double hz, double along, double down, double turn) {
        double flat = Math.cos(down);
        return weapon(
                s,
                hx - along * flat * Math.sin(turn),
                hy + along * Math.sin(down),
                hz - along * flat * Math.cos(turn),
                down,
                turn,
                0);
    }

    /** The lance upright, its point up. */
    private Stance upright(Stance s, double ax, double ay, double az, double leans) {
        return weapon(s, ax, ay, az, -Math.PI / 2 + leans, 0, 0);
    }

    /** How far the lance has to look down from so high to point at the breast of whoever he looks at. */
    private double dips(double high) {
        double far = Math.max(3.5, Math.hypot(lookX - x, lookZ - z));
        return Math.atan2(high / 16 * 1.8 + y - 1.2, far);
    }

    /** How far it has to look down, held at a height in units, for its point to be so many blocks over the floor. */
    private double lowers(double from, double high) {
        return Math.asin(Math.clamp((from - (high - y) * 16 / 1.8) / (TIP - GRIP), -1, 1));
    }

    /** Whoever is nearer than the point of the lance has it beside them and not in their eyes. */
    private double passes() {
        double far = Math.hypot(lookX - x, lookZ - z);
        return soft((7 - far) / 2) * Math.atan2(1.3, Math.max(2, far));
    }

    /** His feet hang down while he hovers. */
    private Stance hangs(Stance s, double much) {
        double sway = .6 * Math.sin(fight.now() * .09);
        Foot right = new Foot(3.5f, ANKLE + 1.2f, (float) (-2.5 + sway), .62f, .12f),
                left = new Foot(-3.5f, ANKLE + 3.4f, (float) (1.2 - sway), .42f, -.12f);
        return s.feet(s.right.towards(right, (float) much), s.left.towards(left, (float) much));
    }

    private Stance goes(Stance s) {
        return fight.awakened() ? hangs(s, aloft) : walks(s);
    }

    // ---------------------------------------------------------------- between the blows

    /** The guard of a fencer. */
    private Stance guards() {
        double a = treads, w = 2 * Math.PI * steps, side = Math.sin(w + .4), dip = Math.cos(2 * w - .5);
        Stance s = stance(sole(5, -4.4, .85), sole(-4.2, 4.4, .05));
        s.hips(.5 * a * side, -2 + .25 * breath() - a * (.2 + .5 * dip), -.6);
        back(s, .16 + .03 * breath(), .62 + .05 * sways(), .03 * a * side);
        head(s, .7 * looksDown(), .9 * looks(), .04 * sways());
        double high = 26 + .4 * breath() - .4 * a * dip;
        lance(s, 8.6, high, -4.5, GRIP, dips(high) + .03 * sways(), .9 * looks() - .07 + .03 * breath() + passes());
        spread = fight.awakened() ? .8 : 0;
        beat = fight.awakened() ? .55 * Math.sin(fight.now() * .17) : 0;
        return goes(grips(s, GRIP, 3));
    }

    // ---------------------------------------------------------------- three thrusts

    /** The lance drawn back as far as it goes, and all of him behind it. */
    private Stance draws(double k) {
        Stance s = stance(sole(6.4, -8.4, 1), sole(-4, 7, .05)).hips(0, -3.6 - 1.4 * k, -2.6 - 1.6 * k);
        back(s, .12 + .08 * k, 1.0, 0);
        head(s, .75 * looksDown(), .9 * looks(), 0).elbows(.8, .3, -.5);
        double high = 28.5 + k;
        lance(s, 9.4, high, -11 - 3.5 * k, GRIP, dips(high), .9 * looks() - .05 + passes());
        spread = .45 + .3 * k;
        beat = .8 * k;
        return grips(s, GRIP, 3);
    }

    /** How high over the floor the point hits the foot of an obelisk, in blocks. */
    private static final double IN_STONE = 1.2;

    /** Stretched out behind the point. */
    private Stance thrusts(double reach) {
        Stance s = stance(sole(4.4, 13, .05), new Foot(-4, ANKLE + 2, -15, .75f, .1f));
        s.hips(0, -6.2, mix(-2, 3, reach));
        back(s, .46, -.72 * reach, 0).elbows(.4, -.7, -.6);
        head(s, .30, 0, 0);
        lance(s, 5, 30, mix(-9, 17, reach), GRIP, lowers(30, IN_STONE), 0);
        spread = .35;
        beat = -1;
        return grips(s, GRIP, hand(-16, 34, -12).pitched(.9f));
    }

    /** How far he can stretch before the point is in the stone: 0 to 1. */
    private double reaches(Dash dash) {
        return Math.clamp(1 - (LancerFight.REACHES - dash.lane().length()) / 2.9, 0, 1);
    }

    /** The point is in the floor or in an obelisk and does not come out. */
    private Stance stuck(int since, int open, boolean stone, double reach) {
        double tug = tugs(since, open), rings = Math.exp(-since * .28) * Math.sin(since * 2.2);
        Stance s = stance(sole(6.2, mix(6, -2, soft(since / 8.0)), .6), sole(-4.8, mix(-4, 8.5, soft(since / 8.0)), 0))
                .hips(0, -5 - .8 * tug, mix(1, 5, reach) - 3.6 * tug);
        back(s, .42 - .4 * tug, .5, .05 * tug * Math.sin(since * .7));
        head(s, .45 - .2 * tug, .12 * tug * Math.sin(since * .6), 0);
        double down = lowers(28, stone ? IN_STONE : -.35), far = mix(1, 17, reach);
        double tz = far + (TIP - GRIP) * Math.cos(down), ty = 28 - (TIP - GRIP) * Math.sin(down);
        // The point stays where it is, whatever he does with the other end.
        double bends = down + .03 * tug + .035 * rings, turns = .02 * Math.sin(since * .7) * tug + .03 * rings;
        lance(
                s,
                -TIP * Math.cos(bends) * Math.sin(turns),
                ty + TIP * Math.sin(bends),
                tz - TIP * Math.cos(bends),
                0,
                bends,
                turns);
        spread = .5 * tug;
        beat = -tug;
        return grips(s, GRIP + 6 * reach, 4 + 6 * reach);
    }

    private Stance lunges(int t) {
        Dash dash = fight.dash;
        if (dash == null || t > fight.aimed && t < fight.fixes) {
            double k = soft((t - fight.aimed) / (double) (fight.fixes - fight.aimed));
            return part(0, t, 7, goes(draws(.6 * k)));
        }
        int now = fight.now();
        if (now <= dash.leaves()) {
            // He draws himself back like a bow, and trembles.
            double k = soft((t - fight.fixes) / 8.0), left = dash.leaves() - now;
            Stance s = draws(k);
            s.add("chest", 0, .012 * k * Math.sin(t * 2.3), 0);
            return part(1, t, 6, left < 3 ? s.move(0, -.5 * (3 - left), .8 * (3 - left)) : goes(s));
        }
        double reach = reaches(dash);
        int since = now - dash.ends(), open = fight.open();
        if (since <= 0 || fight.impact() == FootFight.NEVER) return part(2, t, 2, thrusts(reach));
        Stance s = part(3, t, 3, stuck(since, open, dash.lane().into() != null, reach));
        return since < open ? s : blend(s, guards(), soft((since - open) / 12.0));
    }

    // ---------------------------------------------------------------- the lance goes round

    /** The lance held out as far as he can, close over the floor. */
    private Stance sweeps(double way, double low) {
        Stance s = stance(sole(7, -3, .7), sole(-7, 3.5, -.4)).hips(0, -4.4, 0);
        back(s, .24, .45 * way, .10);
        head(s, .3, .3 * way, 0).elbows(.8, .1, -.4);
        double arm = .75 * way;
        lance(s, 3 + 13 * Math.sin(arm), 26 - 3 * low, 13 * Math.cos(arm), GRIP - 4, .13 + .06 * low, way);
        spread = .6;
        beat = .3;
        return grips(s, GRIP - 4, hand(-15 + 3 * way, 26, 8 - 5 * way));
    }

    /** The lance upright before him, lifted off the floor or standing on it. */
    private Stance plants(double up) {
        Stance s = stance(sole(6.4, -2.4, .5), sole(-6.4, 3, -.3)).hips(0, mix(-6, -.6, up), 0);
        back(s, mix(.52, -.14, up), 0, 0);
        head(s, mix(.55, .2, up), 0, 0).elbows(.9, -.2, -.3);
        upright(s, 2.5, 24.4 + 15 * up, 14.5, 0);
        spread = mix(.25, .8, up);
        beat = mix(-1, 1, up);
        return grips(s, 6, -3);
    }

    /** How long he turns with the lance held out until it hits, and how long he goes on turning. */
    static final int SWINGS = 7, CARRIES = 6;

    private Stance wheels(int t) {
        int done = fight.strokes, left = fight.impact() - t;
        // Once it has hit for the last time there is no next blow to wait for.
        boolean round = done % 2 == 0, over = left <= 0;
        int last = over ? -left : t - fight.wound;
        // The blow lands in the middle of the turn, so half of it comes after the next one has begun.
        int turned = round && !over ? SWINGS - left : !round && last < CARRIES ? SWINGS + last : -1;
        if (turned >= 0) {
            double on = soft(turned / (double) (SWINGS + CARRIES));
            spun = -2 * Math.PI * on;
            return part(10 * (done + (round ? 1 : 0)), t, 2, sweeps(mix(2.2, -.9, on), .6));
        }
        spun = 0;
        if (over) return last < 12 ? part(100, t, 5, round ? plants(0) : sweeps(-.9, 1)) : part(101, t, 10, guards());
        if (round) return part(10 * (done + 1) - 1, t, 8, sweeps(2.2 * soft(last / 10.0), .3 * soft(last / 12.0)));
        double up = left > 4 ? soft((last - CARRIES) / 6.0) : drop(left / 4.0);
        return part(10 * done + 5, t, 6, plants(up));
    }

    // ---------------------------------------------------------------- light

    /** He gathers light: bent over the lance, his wings laid round him. */
    private Stance gathers(double shake) {
        Stance s = stance(sole(6, -3.4, .4), sole(-5.6, 3.4, -.3)).hips(0, -5.4, -1);
        back(s, .62 + shake, 0, shake);
        head(s, .95 + shake, 0, shake).elbows(.8, -.5, .1);
        upright(s, 1.5, 33, 13.5, .06);
        spread = .75;
        beat = -.3;
        wrap = 1;
        return grips(s, 2, -7);
    }

    /** And lets it go: everything he has is wide open. */
    private Stance bursts(double shake) {
        Stance s = stance(sole(6.6, -3, .5), sole(-6.6, 3.4, -.4)).hips(0, -1, 1);
        back(s, -.34 + shake, 0, 0);
        head(s, -.05, 0, shake).elbows(.7, -.4, -.4);
        upright(s, 23, 35, 4, .10 + shake);
        spread = 1;
        beat = .1;
        // Not swept back like in flight, but straight out to his sides.
        wrap = .22;
        return grips(s, 0, hand(-24, 36 - 20 * shake, 5).pitched(-1.7f));
    }

    private Stance fans(int t) {
        if (t <= LancerFight.LANDS) {
            flies(t, 2, LancerFight.LANDS, fight.goalX(), fight.goalZ(), 1.7);
            double k = t / (double) LancerFight.LANDS;
            Stance s = guards();
            s.move(0, -2 * Math.sin(Math.PI * k), 1.5);
            back(s, -.12, .3, 0);
            head(s, .3, 0, 0);
            spread = .9;
            beat = Math.cos(k * 2 * Math.PI);
            return part(0, t, 5, hangs(s, Math.sin(Math.PI * k)));
        }
        int since = fight.now() - fight.shot, left = fight.impact() - t;
        double shake = .015 * Math.sin(t * 2.4);
        if (since >= 0 && since < 9 || left < 0) {
            Stance s = part(1000 + fight.volleys, t, 3, goes(bursts(shake * Math.max(0, 1 - since * .1))));
            return left < -16 ? part(2000, t, 10, guards()) : s;
        }
        return part(fight.volleys, t, 7, goes(gathers(shake)));
    }

    // ---------------------------------------------------------------- out of the sun

    /** Straight up, behind the point. */
    private Stance soars() {
        Stance s = stance(new Foot(3, ANKLE - 3, -3, 1.0f, .1f), new Foot(-3, ANKLE - 1, -5, 1.0f, -.1f));
        back(s.hips(0, 1, 0), -.10, 0, 0).elbows(.7, .3, .1);
        head(s, -.75, 0, 0);
        upright(s, 4, 50, 5, 0);
        spread = .85;
        return grips(s, 0, -8);
    }

    /** Head first behind the point, his wings close behind him. */
    private Stance dives() {
        Stance s = stance(new Foot(3.4f, 31, -21, 1.3f, .1f), new Foot(-3.4f, 27, -23, 1.2f, -.1f));
        s.hips(0, 12, -6);
        back(s, 1.5, 0, 0).elbows(.8, .3, .2);
        head(s, 1.1, 0, 0);
        lance(s, 3, 30, 14, 0, 1.36, 0);
        spread = .55;
        beat = 1.2;
        return grips(s, 1, -9);
    }

    /** The lance stands in the floor before him. */
    private Stance plunged(int since, int open) {
        double tug = tugs(since, open),
                low = Math.exp(-since * .18),
                rings = Math.exp(-since * .25) * Math.sin(since * 2);
        Stance s = stance(sole(7, -5, .5), sole(-6, 6.5, -.2)).hips(0, -6 - 4 * low + 2 * tug, -3 - 2 * tug);
        back(s, .66 + .3 * low - .5 * tug, 0, .06 * tug * Math.sin(since * .7));
        head(s, .6 - .3 * tug, .1 * tug * Math.sin(since * .5), 0).elbows(.9, 0, -.2);
        double down = 1.40 + .04 * rings - .05 * tug;
        lance(s, 1.5, 32 + 1.2 * tug, 11, 0, down, .05 * Math.sin(since * .6) * tug);
        spread = .3 + .6 * low;
        beat = 1 - 1.6 * tug;
        return grips(s, 2, 10);
    }

    private Stance leaps(int t) {
        int leaps = LancerFight.LEAPS, high = LancerFight.HIGH, impact = fight.impact();
        if (t <= leaps) {
            Stance s = plants(0);
            s.move(0, -3 * soft(t / 6.0), 0);
            spread = .9;
            beat = 1.2;
            return part(0, t, 6, s);
        }
        if (t < impact) {
            double up = (t - leaps) / (double) (high - leaps), down = (impact - t) / 7.0;
            // For a while he is where nobody can look.
            size = up < 1 || down < 1 ? 1 : 0;
            y = up < 1 ? SUN * up * (.45 + .55 * up) : SUN * Math.min(1, down);
            beat = 1.3 * Math.cos((t - leaps) * .9);
            return up < 1 ? part(1, t, 4, soars()) : part(3, t, 0, dives());
        }
        int since = t - impact, open = fight.open();
        Stance s = part(2, t, 4, plunged(since, open));
        return since < open ? s : blend(s, guards(), soft((since - open) / 12.0));
    }

    // ---------------------------------------------------------------- feathers

    private Stance rains(int t) {
        double k = (t - LancerFight.FIRST) / (double) LancerFight.EACH, c = k - Math.floor(k);
        boolean on = k > -.8 && k < 3;
        Stance s = stance(sole(4, -2, .1), sole(-4, 2, -.1)).hips(0, 1.6 * (on ? Math.sin(2 * Math.PI * c) : 0), 0);
        double throwsUp = on ? Math.exp(-c * 3) : 0;
        back(s, -.10 - .16 * throwsUp, .15, 0);
        head(s, .6 * looksDown() - .3 * throwsUp, .8 * looks(), 0);
        upright(s, 17, 33, 4, .14);
        spread = 1;
        // They go up slowly and come down in one blow, and that is when the feathers leave them.
        beat = !on ? .2 : c < .3 ? mix(1.2, -1.1, c / .3) : mix(-1.1, 1.2, (c - .3) / .7);
        return goes(grips(s, -2, hand(-17, 34 + 13 * throwsUp, 13).pitched((float) (-1.6 - throwsUp))));
    }

    // ---------------------------------------------------------------- the storm

    /** The lance goes round over his head, and his other hand says from where the sand comes. */
    private Stance storms(int t) {
        double up = soft((t - LancerFight.GETS_THERE) / 14.0);
        y = Math.max(y, 2.5 * up + .15 * Math.sin(t * .13));
        Wall wall = fight.walls.isEmpty() ? null : fight.walls.getLast();
        double goal =
                wall == null ? 0 : Math.IEEEremainder(Math.atan2(wall.wayX, wall.wayZ) - fight.faces, 2 * Math.PI);
        swung += Math.IEEEremainder(goal - swung, 2 * Math.PI) * .14;
        turns(swung);
        int left = wall == null ? 100 : wall.leaves - fight.now();
        double calls = left > 0 ? soft((26 - left) / 14.0) : 1 - soft((-left - 10) / 12.0),
                falls = drop((5 - left) / 5.0);
        Stance s = stance(sole(5, -2, .3), sole(-5, 2, -.3)).hips(0, -1 + .5 * breath(), 0);
        back(s, mix(-.08, .24 * falls, calls), .2 - .5 * calls * falls, 0);
        head(s, .35, 0, 0).elbows(.7, -.1, -.3);
        // Only as far round as it is now, or he would wind it all back in the next act.
        double round = -.62 * t;
        weapon(s, 10, 55, 2, 0, t < 10 ? round : Math.IEEEremainder(round, 2 * Math.PI), 0);
        spread = 1;
        beat = .5 * Math.sin(t * .2) - calls * falls;
        Foot rests = hand(-17, 26, 6),
                raised = hand(-13, 55, -2).pitched(-3f),
                points = hand(-8, 34, 21).pitched(-1.6f);
        s = grips(s, 0, rests.towards(raised.towards(points, (float) falls), (float) calls));
        return hangs(s, up);
    }

    // ---------------------------------------------------------------- the shell of light

    /** Hovering, the lance in both hands like something that shoots. */
    private Stance shoots(double kick) {
        Stance s = stance(sole(4.6, -5, .5), sole(-4.4, 4, 0)).hips(0, 0, -3 * kick);
        back(s, .10 - .25 * kick, .75, 0);
        head(s, .7 * looksDown(), .9 * looks(), 0).elbows(.8, .1, -.4);
        lance(s, 9, 29 + 2 * kick, -5 - 5 * kick, GRIP, dips(29) - .12 * kick, .9 * looks());
        spread = 1;
        beat = .5 * Math.sin(fight.now() * .15) + kick;
        return hangs(grips(s, GRIP, 3), 1);
    }

    /** His own light in his eyes. */
    private Stance blinded(int t) {
        double shake = .04 * Math.sin(t * 2.2);
        Stance s = stance(sole(5, -4, .4), sole(-5, 2, -.4)).hips(0, -1, -4);
        back(s, -.30 + shake, -.2, .1 * shake);
        head(s, -.2 + shake, .4, .2).elbows(.8, .2, .4);
        lance(s, 17, 24, -2, 0, .5, .8);
        spread = 1;
        beat = 1.2;
        return hangs(grips(s, -4, hand(-3, 41, 12).pitched(-2.4f)), 1);
    }

    private Stance mirrors(int t) {
        double up = soft((t - LancerFight.GETS_THERE) / 14.0);
        y = Math.max(y, 1.2 * up + .15 * Math.sin(t * .11));
        if (t < LancerFight.WAKES)
            return t < LancerFight.GROWS + 6
                    ? part(0, t, 9, hangs(gathers(.01), up))
                    : part(2, t, 3, hangs(bursts(0), 1));
        if (!fight.mirrors.isEmpty() && fight.shining() == fight.mirrors.size()) return part(3, t, 3, blinded(t));
        if (t >= LancerFight.TIME) {
            // Nobody has turned the mirrors: all of the light is his.
            int left = fight.impact() - t;
            return left > 0
                    ? part(4, t, 8, hangs(gathers(.03 * Math.sin(t * 2.3)), 1))
                    : part(5, t, 2, hangs(bursts(0), 1));
        }
        int since = fight.now() - fight.shot;
        return part(1, t, 9, shoots(since < 0 ? 0 : Math.exp(-since * .3)));
    }

    // ---------------------------------------------------------------- the great ray

    /** How high over the floor the great ray is, in blocks. */
    static final double RAY_HIGH = 1.5;
    /** Ticks the client is behind with what glides: so far ahead is the great ray shown, and he with it. */
    static final int LATE = 2;

    /** The lance calls the sun, and then all of it comes out of its point. */
    private Stance beams(int t) {
        double hovers = .9 * soft((t - LancerFight.GETS_THERE) / 12.0);
        y = Math.max(y, hovers + .06 * Math.sin(t * .12));
        int left = LancerFight.CHARGES - t;
        if (left > 18) {
            Stance s = stance(sole(5, -2, .3), sole(-5, 2, -.3)).hips(0, 1, 0);
            back(s, -.26, 0, 0);
            head(s, -.7, 0, 0);
            upright(s, 7, 56, 4, 0);
            spread = 1;
            beat = 1;
            return part(0, t, 10, hangs(grips(s, -4, hand(-19, 47, 6).pitched(-2.6f)), soft(t / 14.0)));
        }
        // As far ahead as the ray itself is shown.
        turns(fight.points(t + LATE) - fight.points());
        double burns = fight.burns() ? 1 : 0, shake = burns * .012 * Math.sin(t * 2.7);
        Stance s = stance(sole(5, -6, .5), sole(-4.6, 4, 0)).hips(0, -2, -2 - 2 * burns);
        back(s, .20 + shake, .75, 0);
        head(s, .42, 0, shake).elbows(.8, .1, -.4);
        lance(s, 6, 24, -6, GRIP, lowers(24, RAY_HIGH) + shake, -.10);
        spread = 1;
        beat = .35 * Math.sin(t * .21) + .4;
        return part(1, t, 10, hangs(grips(s, GRIP, 3), .8));
    }

    // ---------------------------------------------------------------- when he is beaten for a while, and when he is
    // not

    /** On one knee, one hand on the lance, the other one before his eyes. */
    private Stance dazed(int t) {
        double w = t * .15;
        Stance s = stance(new Foot(5, 2.4f, -10, 1.35f, .2f), sole(-5, 7, -.1)).hips(.6 * Math.sin(w), -10.8, -1.5);
        back(s, .60 + .05 * Math.sin(w * 1.6), .08 * Math.sin(w), .10 * Math.sin(w));
        head(s, .95 + .10 * Math.cos(w), .22 * Math.sin(w), .2 * Math.sin(w + .8));
        upright(s, 11, 24.4, 12, .05 * Math.sin(w));
        spread = .35;
        beat = -1.1;
        return grips(s, 4, hand(-3.5, 27, 17).pitched(-2.2f));
    }

    private Stance stunned(int t) {
        if (t <= 1) over = Math.max(0, lastY - ground(x, z));
        y += over * (1 - drop((t + 1) / 9.0));
        int ends = fight.length() - 14;
        double thud = Math.exp(-Math.max(0, t - 8) * .35);
        Stance s = dazed(t);
        s.move(0, -.8 * thud, 0).add("chest", .18 * thud, 0, 0);
        return t < ends ? s : blend(s, guards(), soft((t - ends) / 14.0));
    }

    /** The sun itself comes down on him, and he has wings of light. */
    private Stance rages(int t) {
        double shake = .04 * Math.sin(t * 2.6) * soft(t / 10.0);
        int since = t - LancerFight.BURST;
        if (since < 0) {
            Stance s = dazed(0);
            back(s, .8 + shake, 0, shake);
            head(s, 1.1 + shake, 0, shake);
            grips(s, 4, 10);
            wrap = 1;
            spread = .8;
            return part(0, t, 9, s);
        }
        y = Math.max(y, 2.2 * soft(since / 9.0) * (1 - .75 * soft((since - 14) / 16.0)));
        Stance s = hangs(bursts(.03 * Math.sin(t * 2.1) * Math.exp(-since * .08)), soft(since / 5.0));
        return since < 20 ? part(1, t, 3, s) : part(2, t, 12, guards());
    }

    // ---------------------------------------------------------------- how he comes and how he goes

    /** The way the statue stands: upright, the lance beside him. */
    private Stance statue() {
        Stance s = stance(sole(3.9, -.6, .22), sole(-3.9, .6, -.22)).hips(0, -.3, 0);
        back(s, -.05, 0, 0);
        head(s, .16, 0, 0);
        upright(s, 14.5, 24.2, 5, 0);
        spread = beat = 0;
        return grips(s, 1, hand(-11, 23, 8));
    }

    /** Upright, the lance before his face. */
    private Stance salutes() {
        Stance s = stance(sole(3.6, -1, .3), sole(-3.6, 1, -.3)).hips(0, -.2, 0);
        back(s, -.06, 0, 0);
        head(s, .28, 0, 0).elbows(.8, -.5, -.1);
        upright(s, 1, 40, 15, -.03);
        spread = .1;
        return grips(s, -2, hand(-13, 23, -2));
    }

    private Stance enters(int t) {
        int jumps = LancerFight.JUMPS, alights = LancerFight.ALIGHTS;
        flies(t, jumps, alights, 0, LancerFight.FOOT, 3.6);
        if (t < WAKES) {
            double trembles = t < CRACKS ? 0 : .014 * Math.sin(t * 2.9) * (t - CRACKS) / (WAKES - CRACKS);
            return statue().add("chest", trembles, 0, trembles);
        }
        if (t < jumps) {
            // He breathes in for the first time in a thousand years, and crouches.
            double k = soft((t - jumps + 7) / 6.0);
            Stance wakes = statue();
            back(wakes, -.22, 0, 0);
            head(wakes, -.25, 0, 0);
            Stance low = plants(0);
            low.move(0, -2.5, 0);
            spread = 1;
            beat = mix(.6, 1.3, k);
            return part(1, t, 6, blend(wakes, low, (float) k));
        }
        if (t <= alights) {
            double k = (t - jumps) / (double) (alights - jumps);
            Stance s = stance(new Foot(4, ANKLE + 2, -5, .7f, .1f), new Foot(-4, ANKLE + 7, 0, .5f, -.1f))
                    .hips(0, 2, 0);
            back(s, .18, .2, 0);
            head(s, .5, 0, 0);
            lance(s, 17, 41, 3, 0, -.9 + .4 * k, .25);
            spread = 1;
            beat = Math.cos(k * 3 * Math.PI);
            return part(2, t, 5, grips(s, -5, hand(-19, 37, 6).pitched(-1.2f)));
        }
        if (t < LancerFight.SALUTES) return part(3, t, 2, plants(0));
        if (t < LancerFight.ENTRANCE - 14) return part(4, t, 8, salutes());
        return part(5, t, 11, guards());
    }

    /** How far he was from his place when he died, and how he turned to stone. */
    private double overX, overZ;

    private Stance still;

    /** He goes down on his knee and leans on the lance, and then he is what he was before. */
    @Override
    Stance falls(int k) {
        // Of stone he does not move any more.
        if (k >= STONE) return still.copy();
        spun *= .7;
        if (k == 0) {
            overX = lastX - x;
            overZ = lastZ - z;
            over = lastY - y;
            size = 1;
        }
        double air = 1 - drop((k + 1) / 9.0);
        x += overX * air;
        y += over * air;
        z += overZ * air;
        aloft = 0;
        wrap = 0;
        double sinks = soft((k - KNEELS - 4) / 16.0), pant = Math.sin(k * .3) * (1 - sinks);
        Stance s = stance(new Foot(5, 2.4f, -10, 1.35f, .2f), sole(-5, 7, -.1)).hips(0, -10.8, -1.5);
        back(s, .50 + .16 * sinks + .03 * pant, 0, .04 * sinks);
        head(s, .75 + .35 * sinks + .03 * pant, 0, .06 * sinks);
        upright(s, 6, 24.2, 14, 0);
        grips(s, 1, 7);
        spread = .3 * (1 - sinks);
        beat = -1.2;
        still = loose(blend(shown, s, soft(k / (double) KNEELS)));
        return still.copy();
    }

    // ---------------------------------------------------------------- all of it

    @Override
    Stance hold(Act act, int t) {
        // What an act has turned him by he turns back in the next one.
        if (act != Act.WHEEL) spun = unwinds(spun);
        if (act != Act.STORM) turns(swung = unwinds(swung));
        wrap = 0;
        size = 1;
        aloft += ((fight.awakened() ? 1 : 0) - aloft) * .12;
        if (aloft > .01) y += aloft * (HOVERS + .10 * Math.sin(fight.now() * .1));
        return loose(acts(act, t));
    }

    private static double unwinds(double turned) {
        double left = .75 * Math.IEEEremainder(turned, 2 * Math.PI);
        return Math.abs(left) < .02 ? 0 : left;
    }

    private Stance acts(Act act, int t) {
        return switch (act) {
            case ENTER -> enters(t);
            case WATCH -> guards();
            case LUNGE -> lunges(t);
            case WHEEL -> wheels(t);
            case FAN -> fans(t);
            case DIVE -> leaps(t);
            case RAIN -> rains(t);
            case STORM -> storms(t);
            case MIRRORS -> mirrors(t);
            case BEAM -> beams(t);
            case RAGE -> rages(t);
            case STUN -> stunned(t);
        };
    }

    private double wasY;

    /** His wings, and what hangs on him and follows a moment later. */
    private Stance loose(Stance s) {
        double wide = Math.clamp(open.pulled(spread, .20, .62), 0, 1.15),
                round = Math.clamp(wraps.pulled(wrap, .20, .62), 0, 1.1),
                up = beats.pulled(beat, .30, .55) * Math.min(1, wide),
                bend = bent(s, 0);
        // Folded, the outer half of a wing lies on the inner one and both hang down his back. Open, they stay upright
        // when he throws himself back.
        s.both(
                "wing",
                mix(-.06, -.05, wide) - .22 * up - wide * Math.min(0, bend),
                mix(mix(.80, .30, wide), -1.05, round),
                mix(.24, .40, wide) + .5 * up);
        s.both("wing2", 0, mix(mix(2.92, .10, wide), -.75, round), mix(.06, .10, wide) + .4 * up);

        double rises = Math.clamp(y - wasY, -1.5, 1.5),
                wind = Math.sin(fight.now() * .11) + .5 * Math.sin(fight.now() * .27);
        wasY = y;
        double back = Math.clamp(.07 * Math.abs(pace), 0, .95) - .6 * Math.min(0, rises) + (spun == 0 ? 0 : .7);
        s.set("cape", cape.pulled(.12 + back + .02 * wind, .16, .78), 0, .03 * wind);
        s.set("cape2", hem.pulled(.10 + .5 * back + .04 * wind, .11, .82), 0, .02 * wind);
        // The apron hangs down from his hips, but not through his knees.
        double knee = Math.max(s.right.z(), s.left.z()) - s.z;
        double lifts = Math.clamp((knee - 6) * .05, 0, .5) + .4 * Math.max(0, -s.y - 8) / 3;
        s.set(
                "cloth",
                apron.pulled(-s.angles("hips")[0] - lifts - .03 * wind - .3 * Math.max(0, rises), .2, .7),
                0,
                .02 * wind);
        s.both("tasset", 0, 0, .10 + .06 * Math.max(0, -s.y - 3));
        s.set("crest", crest.pulled(-.05 * Math.min(6, Math.abs(pace)) - .4 * rises + .03 * wind, .2, .75), 0, 0);
        sun += fight.awakened() ? .05 : .012;
        s.set("halo", -.5 * bend, 0, 0);
        return s;
    }

    @Override
    void shake(Stance s, float jolt) {
        s.add("chest", -jolt * .3, 0, 0).add("head", -jolt * .8, jolt * .4, 0);
        // It turns on its own, whatever he does.
        s.add("halo", 0, 0, sun % (2 * Math.PI));
    }
}
