package pl.mchosting.server.legendy;

import java.util.List;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.FootMotion.Loose;
import pl.mchosting.server.legendy.VixenFight.Act;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;
import pl.mchosting.server.legendy.rig.Stance.Foot;

/**
 * How the jade kitsune moves: her paws stand on the floor and not under her (see {@link PlantedFeet}), she looks at
 * whoever she is after wherever the rest of her goes, and her nine tails follow whatever she does, link after link. The
 * {@link VixenFight} says what she does and when.
 *
 * <p>All spots of a stance are in units of her model, seen from her middle on the ground: to her right side, up, ahead.
 * The tails hang down in the model: a lift of 0 leaves them there, a quarter turn holds them straight behind her, half a
 * turn upright, whichever way her back goes.
 */
final class VixenMotion extends DuelMotion<Act> {
    /** Units to a block. */
    static final double UNITS = 16 / 2.7;
    /** Where her hips are, and where the tails grow seen from there: the middle one highest. */
    private static final Vector3f HIPS = new Vector3f(0, 17.6f, -8), TAIL = new Vector3f(0, 3.5f, -5.2f);
    /** How long the first two links of a tail are and the last one, and half of how thick they are. */
    private static final double LINK = 9.5, LAST = 16, THICK = 3;
    /** The heights of the joints of a hind foot and of a paw over the floor. */
    private static final float HOCK = 6.2f, WRIST = 2.6f;
    /** Her feet as they stand at rest, the hind ones first: to the side, ahead, and which way the knees look. */
    private static final double[][] REST = {{3.9, -12.6, .1}, {3.6, 6.8, .05}};
    /** How much of her one can turn round in a tick, when she prowls and when she leaps. */
    private static final double PROWLS = .16, TURNS = .5;
    /** How far behind her middle her tails grow while she strikes with them, and how far out they lie then. */
    private static final double GROWS_AT = 1.85, LIES_AT = 6.5;
    /** How much her nose can rise or fall in a tick. */
    private static final double LEANS = .3;

    /** How high the beam is on which she waits, in blocks. */
    static final double BEAM = 14;
    /** Ticks of the entrance from one tail that opens to the next. */
    static final int UNFOLDS = 4;

    /** Ticks of her end: her flames leave her one after another, she lies down, and what was she goes out. */
    static final int FLAMES_LEAVE = 26, EACH = 6, LIES = 84, FADES = 96, GONE = 110, ENDS = 236;

    static final int TAILS = VixenFight.NINE;

    /** How far under the floor her bones wait while nothing is to be seen of her. */
    private static final double DEEP = -4;

    private final VixenFight fight;
    private final PlantedFeet legs = new PlantedFeet(UNITS, .62, REST);
    private final Tail[] tails = new Tail[TAILS];

    /** How much her feet do what the stance says, 0 to 1, and how much they should. */
    private double folded, folds;
    /** Whether nothing was to be seen of her a tick ago: she comes out of her leaves wherever she likes. */
    private boolean lost;
    /** Blocks she goes in a tick, how much she turns in one, how fast she rises, and how far her head points down. */
    private double fast, turning, rises, leans;
    /** Whom she looks at, seen from the way she stands: aside and down. */
    private double looks, down;
    /** How much of her looks there, 0 to 1. */
    private double heeds;

    private final Loose earR = new Loose(), earL = new Loose(), bell = new Loose(), swings = new Loose();
    /** How wide her mouth is open, and how much it should be. */
    private double gape, gapes;
    /** 1 while something so sudden happens that the client has to see every tick of it. */
    private double jolts;

    /** One of her tails: what the stance wants of it, and three links that follow, each a little later. */
    private static final class Tail {
        /** How far from the middle one, -4 to 4. */
        final int off;

        double lift, aside, turn, curl;
        /** How stiff it is now: 1 when it is held up, less for a feather. */
        double stiff = 1;
        /** Whether it does what the stance says at once: it strikes, or it is stuck in the floor. */
        boolean strikes;

        final Loose[] ups = {new Loose(), new Loose(), new Loose()}, sides = {new Loose(), new Loose(), new Loose()};
        final Loose turns = new Loose();

        Tail(int off) {
            this.off = off;
        }

        private double pulled(Loose link, double to, double keen, double drag) {
            return strikes ? link.held(to) : link.pulled(to, keen, drag);
        }

        void wants(double lift, double aside, double turn, double curl) {
            this.lift = lift;
            this.aside = aside;
            this.turn = turn;
            this.curl = curl;
        }
    }

    VixenMotion(Rig rig, VixenFight fight) {
        super(rig, fight, 0, ENDS);
        this.fight = fight;
        x = fight.x;
        z = fight.z;
        yaw = fight.faces;
        for (int i = 0; i < TAILS; i++) tails[i] = new Tail(i - TAILS / 2);
        legs.plant(x, z, yaw);
    }

    /** Where paws have come down in this tick, as spots in the arena; none while she does not walk. */
    List<double[]> trod() {
        return folded > .4 ? List.of() : legs.trod();
    }

    /** Whether she moves so fast that the client has to follow every tick. */
    boolean hurries() {
        return fast > .45 || Math.abs(rises) > .3 || jolts > .1;
    }

    // ---------------------------------------------------------------- where she is

    @Override
    void place(Act act) {
        // While there are nine of her nothing may tell which of them she is.
        boolean nowhere = fight.hidden() && act == Act.MIRRORS;
        double toX = nowhere ? 0 : fight.x, toZ = nowhere ? 0 : fight.z;
        double dx = toX - x, dz = toZ - z, gone = Math.hypot(dx, dz);
        fast = gone > 6 ? 0 : gone;
        x = toX;
        z = toZ;
        y = pitch = roll = 0;
        // Round somebody she goes like every beast of prey: ahead, with her head turned to them.
        boolean prowls = act == Act.WATCH && gone > .05;
        double goal = prowls ? Math.atan2(dx, dz) : fight.faces;
        double most = prowls || act == Act.WATCH ? PROWLS : TURNS;
        double turn = Math.clamp(Math.IEEEremainder(goal - yaw, 2 * Math.PI) * (prowls ? .3 : .6), -most, most);
        if (fight.hidden()) turn = Math.IEEEremainder(goal - yaw, 2 * Math.PI);
        turning = turn;
        yaw = Math.IEEEremainder(yaw + turn, 2 * Math.PI);
        double far = Math.max(2, Math.hypot(lookX - x, lookZ - z));
        looks = Math.clamp(Math.IEEEremainder(Math.atan2(lookX - x, lookZ - z) - yaw, 2 * Math.PI), -1.9, 1.9);
        down = Math.clamp(Math.atan2(3, far), 0, .8);
        folds = 0;
        heeds = 1;
        gapes = 0;
        for (Tail tail : tails) {
            tail.stiff = 1;
            tail.strikes = false;
        }
    }

    /** She is in the air from one tick to another. */
    private void flies(double t, double from, double to, double low, double end, double high) {
        double k = Math.clamp((t - from) / (to - from), 0, 1);
        y = low + (end - low) * k + 4 * high * k * (1 - k);
    }

    // ---------------------------------------------------------------- how she holds herself

    private static Foot hind(int side, double wide, double up, double ahead) {
        return new Foot((float) (side * wide), (float) (HOCK + up), (float) ahead, 0, side * .1f);
    }

    private static Foot fore(int side, double wide, double up, double ahead) {
        return new Foot((float) (side * wide), (float) (WRIST + up), (float) ahead, 0, side * .05f);
    }

    private static Stance stand() {
        return new Stance(hind(1, 3.9, 0, -12.6), hind(-1, 3.9, 0, -12.6))
                .foreFeet(fore(1, 3.6, 0, 6.8), fore(-1, 3.6, 0, 6.8))
                .hips(0, -1.2, 0)
                .set("neck", .12, 0, 0)
                .set("head", .1, 0, 0)
                .both("ear", .05, .25, -.16);
    }

    /** All four feet as far apart as they go. */
    private static Stance stretched() {
        return new Stance(
                        hind(1, 4.2, .8, -20).pitched(.75f),
                        hind(-1, 4.2, 1.6, -17.5).pitched(.75f))
                .foreFeet(
                        fore(1, 3.2, 4.4, 14.6).pitched(-.5f),
                        fore(-1, 3.2, 3, 16.6).pitched(-.5f))
                .hips(0, 1.6, 0)
                .set("chest", -.1, 0, 0)
                .set("neck", .5, 0, 0)
                .set("head", -.42, 0, 0)
                .both("ear", -.5, .2, -.1);
    }

    /** All four under her. */
    private static Stance gathered() {
        return new Stance(
                        hind(1, 3.6, 1.4, -2.5).pitched(-.3f),
                        hind(-1, 3.6, .6, -.5).pitched(-.3f))
                .foreFeet(fore(1, 3.4, 1, .5).pitched(.5f), fore(-1, 3.4, 2, -1).pitched(.5f))
                .hips(0, -.6, -1)
                .set("hips", .22, 0, 0)
                .set("chest", -.34, 0, 0)
                .set("neck", .42, 0, 0)
                .set("head", -.3, 0, 0)
                .both("ear", -.4, .2, -.1);
    }

    /** Low on all fours, ready to spring. */
    private static Stance crouch() {
        return new Stance(hind(1, 4.6, 0, -10.4), hind(-1, 4.6, 0, -10.4))
                .foreFeet(fore(1, 4.4, 0, 8.6), fore(-1, 4.4, 0, 8.6))
                .hips(0, -5.4, -2)
                .set("chest", .16, 0, 0)
                .set("neck", .4, 0, 0)
                .set("head", -.36, 0, 0)
                .both("ear", -.5, .25, -.1);
    }

    /** On her haunches, upright, her fore feet before her. */
    private static Stance sits() {
        return new Stance(hind(1, 5.2, 0, -7.6), hind(-1, 5.2, 0, -7.6))
                .foreFeet(fore(1, 2.6, 0, 2.8), fore(-1, 2.6, 0, 2.8))
                .hips(0, -8.8, -.4)
                .set("hips", -.74, 0, 0)
                .set("chest", .12, 0, 0)
                .set("neck", .3, 0, 0)
                .set("head", .42, 0, 0)
                .both("ear", .05, .25, -.16);
    }

    /** On her hind legs, her paws lifted before her. */
    private static Stance rears(double paws) {
        return new Stance(hind(1, 4.6, 0, -9.4), hind(-1, 4.6, 0, -9.4))
                .foreFeet(
                        new Foot(3.2f, (float) (20 + paws), 7.5f, .9f, 0),
                        new Foot(-3.2f, (float) (20 + paws), 7.5f, .9f, 0))
                .hips(0, -3.4, -1)
                .set("hips", -.98, 0, 0)
                .set("chest", .08, 0, 0)
                .set("neck", .34, 0, 0)
                .set("head", .5, 0, 0)
                .both("ear", -.1, .25, -.16);
    }

    /** Down on her belly, her chin on her paws. */
    private static Stance lies() {
        return new Stance(hind(1, 6.4, -3.4, -8), hind(-1, 6.4, -3.4, -8))
                .foreFeet(fore(1, 4, -1.4, 14), fore(-1, 4, -1.4, 14))
                .hips(0, -11.6, 0)
                .set("chest", .04, 0, 0)
                .set("neck", .62, 0, 0)
                .set("head", -.46, 0, 0)
                .both("ear", -.7, .1, -.3);
    }

    /** She runs: from one leap into the next. */
    private static Stance gallops(double beat) {
        return gathered().towards(stretched(), (float) (.5 - .5 * Math.cos(beat)));
    }

    /**
     * All her tails as a fan.
     *
     * @param lift how high they are held, see above
     * @param wide how far it is open, 1 for half a circle
     * @param curl how much the tips bend on, upwards when they are held behind her
     */
    private void fan(double lift, double wide, double curl) {
        for (Tail tail : tails)
            tail.wants(
                    lift - Math.abs(tail.off) * .09 * wide,
                    tail.off * .31 * wide,
                    0,
                    curl * (1 - .1 * Math.abs(tail.off)));
    }

    /** Whoever she is after, she looks at: her neck does most of it. */
    private void heed(Stance s) {
        double aside = looks * heeds, low = down * heeds;
        s.add("chest", 0, .14 * aside, 0)
                .add("neck", .12 * low, .36 * aside, -.10 * aside)
                .add("head", .60 * low, .44 * aside, -.14 * aside);
    }

    /** Slow waves that never stop. */
    private double wave(double fast, double late) {
        return Math.sin(fight.now() * fast + late);
    }

    private Stance breathes(Stance s, double much) {
        double breath = wave(.09, 0);
        s.y += (float) (.3 * much * breath);
        return s.add("chest", .016 * much * breath, 0, 0).add("neck", -.02 * much * breath, 0, .02 * wave(.031, 1));
    }

    // ---------------------------------------------------------------- act by act

    @Override
    Stance hold(Act what, int t) {
        Stance s = switch (what) {
            case ENTER -> enters(t);
            case WATCH -> prowls();
            case STALK -> stalks(t);
            case FAN -> strikes(t);
            case SWIRL -> whirls(t);
            case CHARMS -> casts(t);
            case GATES -> runs(t);
            case MIRRORS -> parts(t);
            case FLAMES -> guards(t);
            case LANTERNS -> dances(t);
            case RAGE -> rages(t);
            case STUN -> stunned(t);
        };
        // Whoever dissolves shrinks into her leaves, and springs out of them again.
        if (fight.hidden()) {
            size = .02;
            y = DEEP;
        } else if (fight.fading() > 0 && fight.fading() <= VixenFight.FADES)
            size = 1 - .7 * drop((double) fight.fading() / VixenFight.FADES);
        else size = Math.min(1, size + .3);
        return s;
    }

    private Stance prowls() {
        fan(1.9, .62 + .10 * wave(.05, 0), .5);
        gapes = .12 * Math.max(0, wave(.021, 0));
        Stance s = stand().hips(0, -2.6, 0).set("chest", .06, 0, 0);
        double step = Math.sin(Math.PI * legs.swing()) * (legs.standing() < 4 ? 1 : 0);
        s.y += (float) (.5 * step);
        // Now and then an ear turns to a sound behind her.
        if (fight.now() % 74 < 7) s.add("ear_r", 0, .5, -.12);
        if (fight.now() % 97 < 7) s.add("ear_l", 0, -.5, .12);
        return breathes(s, 1);
    }

    /** On the beam of the gate before the moon: she opens tail after tail, and leaps. */
    private Stance enters(int t) {
        if (t < VixenFight.JUMPS) {
            y = BEAM;
            int open = Math.clamp((t - VixenFight.OPENS) / UNFOLDS, -1, TAILS);
            for (Tail tail : tails) {
                // From the middle one outwards, first the one and then the other side.
                int turn = tail.off == 0 ? 0 : 2 * Math.abs(tail.off) - (tail.off > 0 ? 1 : 0);
                boolean up = turn <= open;
                tail.wants(up ? 2.95 : .5, up ? tail.off * .33 : tail.off * .05, 0, up ? -.12 : .2);
                tail.stiff = up ? .6 : 1;
            }
            heeds = soft((t - 30) / 20.0);
            Stance s = sits();
            s.add("head", .5 * (1 - soft((t - 8) / 26.0)), 0, 0);
            int gather = VixenFight.JUMPS - 10;
            if (t >= gather) s = s.towards(crouch(), soft((t - gather) / 9.0));
            return breathes(s, 1);
        }
        if (t <= VixenFight.ALIGHTS) {
            folds = 1;
            double k = (double) (t - VixenFight.JUMPS) / (VixenFight.ALIGHTS - VixenFight.JUMPS);
            flies(t, VixenFight.JUMPS, VixenFight.ALIGHTS, BEAM, 0, 4.6);
            pitch = mix(-.55, .75, soft(k));
            fan(1.7, .7, .1);
            gapes = .5;
            return lands(stretched(), k);
        }
        int since = t - VixenFight.ALIGHTS;
        fan(since < 6 ? 2.6 : 2.85, 1.1, -.1);
        // She comes down low, then she lifts her head and barks at them.
        double bark = soft((since - 7) / 6.0) * (1 - soft((since - 22) / 8.0));
        gapes = .9 * bark;
        jolts = since < 3 ? 1 : 0;
        Stance s = crouch().towards(stand(), soft((since - 4) / 8.0));
        return s.add("neck", -.35 * bark, 0, 0)
                .add("head", -.25 * bark + .05 * bark * wave(1.9, 0), 0, 0)
                .add("chest", -.10 * bark, 0, 0);
    }

    /** The end of a leap: her fore feet reach for the floor. */
    private static Stance lands(Stance s, double k) {
        Stance down = new Stance(
                        hind(1, 4.2, 4, -15).pitched(.6f), hind(-1, 4.2, 5, -14).pitched(.6f))
                .foreFeet(fore(1, 3.8, -1.5, 11), fore(-1, 3.8, -1.5, 10))
                .hips(0, 1, 0)
                .set("neck", .1, 0, 0)
                .set("head", 0, 0, 0)
                .both("ear", -.5, .2, -.1);
        return s.towards(down, soft((k - .6) / .4));
    }

    /**
     * A leap over the floor from one tick of the act to another.
     *
     * @param high blocks
     */
    private Stance leaps(double t, double from, double to, double high) {
        double k = Math.clamp((t - from) / (to - from), 0, 1);
        folds = 1;
        flies(t, from, to, 0, 0, high);
        pitch = mix(-.32, .30, soft(k));
        heeds = .5;
        fan(1.5, .4, .05);
        return lands(gathered().towards(stretched(), soft(k / .35)), k);
    }

    /** A short leap to where a blow begins; the fight glides her there from tick 2 to {@link VixenFight#COMES}. */
    private Stance comes(double t, double high) {
        return leaps(t, 2, VixenFight.COMES, high);
    }

    private Stance stalks(int t) {
        int shows = fight.shows(), lands = shows + VixenFight.LEAPS;
        if (fight.lane == null || t < shows) {
            // She sinks down and springs into her own leaves.
            int since = t - fight.hid;
            fan(2.3, .5, .4);
            folds = since >= VixenFight.FADES - 3 ? 1 : 0;
            if (since >= VixenFight.FADES - 3) y = .5 * (since - VixenFight.FADES + 3);
            return stand().towards(crouch(), soft(since / 4.0));
        }
        if (t <= lands) return leaps(t, shows, lands, 1.5);
        return ploughed(t - lands);
    }

    /** She has come down so hard that her paws are stuck in the floor; she tears at them. */
    private Stance ploughed(int since) {
        double tugs = tugs(since, fight.open), out = soft((since - fight.open + 4) / 10.0);
        fan(2.2 + .5 * tugs, .9, .3);
        gapes = .35 + .3 * Math.max(0, wave(.42, 0));
        jolts = since < 3 ? 1 : 0;
        Stance stuck = new Stance(hind(1, 5, 0, -11.5), hind(-1, 5, 0, -11.5))
                .foreFeet(fore(1, 4.6, -2, 12.5), fore(-1, 4.6, -2, 12.5))
                .hips(0, -2.4 + .8 * tugs, -1.6 - 2.6 * tugs)
                .set("hips", .34 - .10 * tugs, 0, .05 * wave(.5, 0))
                .set("chest", .10, 0, 0)
                .set("neck", .16 - .35 * tugs, 0, .1 * wave(.23, 1))
                .set("head", -.10 - .3 * tugs, .16 * wave(.23, 0), 0)
                .both("ear", -.6, .1, -.4);
        heeds = .5;
        folds = 1 - out;
        return stuck.towards(stand(), soft(out));
    }

    /** She pulls at what is stuck, harder and harder: 0 to 1. */
    private static double tugs(double since, double open) {
        return soft((since - open * .25) / (open * .4)) * Math.max(0, Math.sin(since * .52));
    }

    /** The tails that strike together, by the number of the ray, and the ray of each. */
    private static int struck(boolean second, int ray) {
        return second ? 2 * ray + 1 : 2 * ray;
    }

    /**
     * Which way a tail goes to lie on a ray, both seen from straight behind her: the rays begin under her middle, and the
     * tails where her back ends.
     */
    private static double aims(double ray) {
        return Math.atan2(LIES_AT * Math.sin(ray), LIES_AT * Math.cos(ray) - GROWS_AT);
    }

    /** Her back to them, she lifts tail after tail and strikes them down like whips. */
    private Stance strikes(int t) {
        if (t < VixenFight.COMES) return comes(t, 2.2);
        boolean second = fight.second;
        int hit = fight.impact(), first = VixenFight.COMES + VixenFight.RAISES;
        boolean two = fight.awakened(), over = fight.tired() || t > hit && (second || !two);
        double pull = over ? tugs(t - hit, fight.open + 2) : 0, out = over ? soft((t - fight.length() + 12) / 9.0) : 0;
        for (int half = 0; half < (two ? 2 : 1); half++) {
            boolean later = half == 1;
            int down = later ? first + VixenFight.NEXT : first;
            for (int i = 0; i < VixenFight.rays(later); i++) {
                Tail tail = tails[struck(later, i)];
                double way = aims(VixenFight.ray(later, i));
                double raised = soft((t - down + 29 - 2 * i) / 12.0), falls = drop((t - down + 6) / 5.0);
                // Upright and bent back, and then flat on the floor as far as it reaches.
                double lift = mix(mix(1.9, 3.5, raised), .55, falls);
                tail.wants(
                        lift + .20 * pull * (i % 2),
                        0,
                        -way * mix(.35, 1, Math.max(raised, falls)),
                        mix(-.30, .86, falls));
                tail.strikes = falls > 0 && out == 0;
                if (out > 0) tail.wants(mix(lift, 1.9, out), tail.off * .2 * out, -way * (1 - out), mix(.86, .3, out));
            }
        }
        if (!two)
            for (int i = 0; i < 4; i++) {
                Tail tail = tails[struck(true, i)];
                tail.wants(2.1, tail.off * .22, 0, .4);
            }
        jolts = t >= first && t < first + 3 || two && t >= first + VixenFight.NEXT && t < first + VixenFight.NEXT + 3
                ? 1
                : 0;
        // She looks back over her shoulder to see where they are.
        double side = looks < 0 ? -1 : 1, braced = soft((t - VixenFight.COMES) / 10.0);
        heeds = 0;
        Stance s = stand().hips(0, -1.2 - 2.4 * braced + 1.6 * pull, 1.4 * braced + 3.4 * pull)
                .set("hips", .24 * braced - .16 * pull, 0, 0)
                .set("chest", -.10 * braced, .22 * side, 0)
                .set("neck", -.05, .62 * side, -.1 * side)
                .set("head", .05, .66 * side, -.14 * side);
        gapes = over ? .35 + .25 * wave(.42, 0) : .2;
        return s.towards(stand(), (float) out);
    }

    /** She winds herself up, whirls about, and does not know where she is after that. */
    private Stance whirls(int t) {
        if (t < VixenFight.COMES) return comes(t, 1.8);
        int hit = VixenFight.COMES + VixenFight.CURLS, last = fight.awakened() ? hit + VixenFight.WAVES : hit;
        double wound = soft((t - VixenFight.COMES) / 16.0);
        if (t < hit - 6) {
            fan(1.7, .25 + .2 * wound, .3);
            for (Tail tail : tails) tail.aside += .75 * wound;
            heeds = 1 - .5 * wound;
            return stand().towards(crouch(), (float) wound)
                    .add("hips", 0, -.45 * wound, .08 * wound)
                    .spin(-.5 * wound);
        }
        double spin = -.5;
        for (int end = hit; end <= last; end += VixenFight.WAVES)
            spin += (end == hit ? .5 + 4 * Math.PI : -4 * Math.PI) * soft((t - end + 6) / 13.0);
        boolean turns = t < hit + 7 || t >= last - 6 && t < last + 7 && last > hit;
        if (turns) {
            folds = 1;
            heeds = 0;
            fan(1.52, .95, 0);
            gapes = .6;
            jolts = 1;
            double k = Math.clamp((t - (t < hit + 7 ? hit : last) + 6) / 13.0, 0, 1);
            y = 1.1 * Math.sin(Math.PI * k);
            return stretched().towards(crouch(), .55f).spin(spin);
        }
        if (t < last) {
            fan(1.7, .4, .3);
            return crouch().spin(spin);
        }
        int since = t - last - 7;
        double out = soft((t - fight.length() + 10) / 9.0), dizzy = 1 - out;
        fan(1.5 + .2 * wave(.2, 0), .75, .3);
        heeds = .2;
        gapes = .3 * dizzy;
        return stand().hips(1.6 * dizzy * wave(.17, 0), -2.6, .8 * dizzy * wave(.21, 1))
                .add("hips", 0, 0, .09 * dizzy * wave(.17, .4))
                .add(
                        "neck",
                        .16 * dizzy + .12 * dizzy * Math.cos(since * .24),
                        .34 * dizzy * Math.sin(since * .24),
                        .1 * dizzy)
                .add(
                        "head",
                        .10 * dizzy * Math.cos(since * .24 - .8),
                        .30 * dizzy * Math.sin(since * .24 - .8),
                        .22 * dizzy * wave(.24, 2))
                .both("ear", -.3 * dizzy, .3, -.5 * dizzy)
                .spin(spin);
    }

    /** She throws the charms, holds the spell with lifted paws and brings them down when it bursts. */
    private Stance casts(int t) {
        int hit = fight.impact(), begins = hit - VixenFight.HOT - VixenFight.SEALED, into = t - begins;
        if (fight.tired() || t > hit) return pants(t - hit, fight.length() - t);
        if (into < VixenFight.COMES) return leaps(into, 2, VixenFight.COMES, 1.9);
        double up = soft((into - VixenFight.COMES) / 8.0), slam = drop((t - hit + 4) / 4.0);
        fan(mix(2.0, 3.0, up), 1.05, -.05);
        gapes = .25 + .15 * wave(.5, 0);
        Stance s = stand().towards(rears(1.4 * wave(.26, 0)), (float) up);
        if (slam > 0) {
            jolts = 1;
            fan(2.3, 1, .2);
            s = s.towards(crouch().hips(0, -4, 2), (float) slam);
        }
        return s;
    }

    /** Out of breath: her head hangs, her tails lie on the floor. */
    private Stance pants(int since, int left) {
        double out = soft((10 - left) / 9.0), low = soft(since / 7.0) * (1 - out), pant = wave(.45, 0);
        fan(mix(1.9, 1.18, low), .8, mix(.4, .15, low));
        gapes = .55 + .25 * pant;
        heeds = 1 - .7 * low;
        return stand().towards(crouch(), .7f * (float) low)
                .add("hips", .05 * low + .02 * pant, 0, 0)
                .add("chest", .10 * low + .03 * low * pant, 0, 0)
                .add("neck", .34 * low + .05 * low * pant, 0, 0)
                .add("head", .10 * low, .12 * low * wave(.11, 0), 0)
                .both("ear", -.45 * low, 0, -.45 * low);
    }

    /** Through the nearest gate and out of another one, three times. */
    private Stance runs(int t) {
        if (t <= VixenFight.LEAVES) {
            folds = 1;
            fan(1.5, .35, .05);
            heeds = .2;
            y = .5 * Math.abs(Math.sin(t * .42));
            return stand().towards(gallops(t * .84), soft(t / 4.0));
        }
        int from = fight.impact() - VixenFight.HITS;
        if (t >= from && t <= from + VixenFight.CROSSES) {
            double k = (double) (t - from) / VixenFight.CROSSES;
            folds = 1;
            heeds = 0;
            fan(1.5, .4, 0);
            gapes = .6;
            // Two leaps from one gate to the other.
            y = 1.3 * Math.abs(Math.sin(2 * Math.PI * k));
            pitch = -.22 * Math.sin(4 * Math.PI * k);
            return gallops(4 * Math.PI * k);
        }
        return pants(t - from - VixenFight.CROSSES, fight.length() - t);
    }

    /** She leaps into the middle and falls apart into nine; she is herself again when somebody has found her. */
    private Stance parts(int t) {
        if (t < 4) {
            fan(2, .6, .3);
            return stand().towards(crouch(), soft(t / 4.0));
        }
        if (t <= VixenFight.GATHERS - 4) return leaps(t, 4, VixenFight.GATHERS - 4, 3.6);
        fan(3, 1.15, -.1);
        return sits();
    }

    /** She sits in the middle, her tails open, and does not stir as long as one of her flames burns. */
    private Stance guards(int t) {
        if (t < 4) return stand().towards(crouch(), soft(t / 4.0));
        if (t < VixenFight.GUARDS - 8) return leaps(t, 4, VixenFight.GUARDS - 8, 3.6);
        int since = t - VixenFight.GUARDS + 8;
        fan(2.98 + .05 * wave(.05, 0), .86, -.1);
        // Whatever flame somebody has put out, that tail droops.
        for (int i = 0; i < fight.flames.size(); i++)
            if (!fight.flames.get(i).burns())
                tails[i].wants(.95 - .10 * Math.abs(tails[i].off), tails[i].off * .24, 0, -.2);
        double beat = beats(t);
        gapes = .15 + .8 * soft((t - VixenFight.TIME) / 20.0);
        Stance s = crouch().towards(sits(), soft(since / 8.0));
        s.shift("chest", 0, .5 * beat, 0).add("neck", -.12 * beat, 0, 0).add("head", -.06 * beat, 0, 0);
        double doom = soft((t - VixenFight.TIME) / 24.0) * (1 - soft((t - VixenFight.TIME - 34) / 5.0));
        if (doom > 0) s = s.towards(rears(3), (float) doom);
        heeds = 1 - doom;
        return breathes(s, 1.5);
    }

    /** Before every ring of fire she draws her breath: 0 to 1. */
    private double beats(int t) {
        double best = 0;
        for (VixenFight.Ring ring : fight.rings) {
            double off = fight.now() - ring.born;
            best = Math.max(best, soft((off + 14) / 12) * (1 - soft((off - 1) / 5)));
        }
        return best;
    }

    /** From one lantern to the next, on her hind legs whenever she comes down, and up on to her gate. */
    private Stance dances(int t) {
        if (t < 4) return stand().towards(crouch(), soft(t / 4.0));
        if (t < VixenFight.DESCENDS - 6) return leaps(t, 4, VixenFight.DESCENDS - 6, 3.2);
        fan(2.9, 1.1, -.05);
        int[] dance = fight.dance;
        int since = fight.since(), show = dance == null ? 0 : dance.length * VixenFight.NOTE;
        double k = (double) (t - fight.hop) / VixenFight.HOPS;
        if (fight.perched) return k < 1 ? mounts(t, k) : listens();
        if (k >= 0 && k <= 1) {
            folds = 1;
            flies(t, fight.hop, fight.hop + VixenFight.HOPS, BEAM, 0, 3);
            double off = soft(4 * k);
            pitch = mix(-.35, .75, soft(k)) * off;
            fan(mix(2.9, 1.7, off), mix(1.1, .7, off), .1);
            gapes = .6;
            return sits().towards(lands(stretched(), k), (float) off);
        }
        int landed = Math.max(VixenFight.DESCENDS - 6, fight.hop + VixenFight.HOPS);
        Stance rests = crouch().towards(sits(), soft((t - landed) / 7.0));
        if (dance == null || since < 0) return rests;
        if (since < show) {
            int into = since % VixenFight.NOTE;
            if (into <= VixenFight.LIGHTS) {
                Stance s = leaps(into, 0, VixenFight.LIGHTS, 1.5);
                fan(2.2, .9, .2);
                return s;
            }
            // She turns on one spot while the lantern above her rings.
            double rung = (double) (into - VixenFight.LIGHTS) / (VixenFight.NOTE - VixenFight.LIGHTS);
            heeds = 0;
            jolts = into == VixenFight.LIGHTS + 1 ? 1 : 0;
            fan(2.7, 1.1, .1);
            return crouch().towards(rears(0), (float) Math.sin(Math.PI * rung) * .7f);
        }
        return rests;
    }

    /** With one leap out of the ring on to her gate. */
    private Stance mounts(int t, double k) {
        folds = 1;
        flies(t, fight.hop, fight.hop + VixenFight.HOPS, 0, BEAM, 4);
        pitch = mix(-.7, .1, soft(k)) * soft(5 * k);
        fan(1.6, .6, .1);
        heeds = .3;
        return gathered().towards(stretched(), soft(3 * k)).towards(sits(), soft((k - .7) / .3));
    }

    /** She watches from above whether they have learnt it, and nods the time; if they have not, she tells them. */
    private Stance listens() {
        y = BEAM;
        fan(2.95 + .04 * wave(.06, 0), 1.06, -.12);
        double nod = Math.max(0, wave(.30, 0)), howl = soft((fight.at() - fight.impact() + VixenFight.POUNCES) / 5.0);
        gapes = .9 * howl;
        Stance s = sits();
        if (fight.asks()) s.add("head", .10 * nod, 0, .08 * wave(.15, 0)).add("neck", .05 * nod, 0, 0);
        s.add("neck", -.4 * howl, 0, 0).add("head", -.3 * howl + .06 * howl * wave(1.9, 0), 0, 0);
        return breathes(s, 1);
    }

    /** Her mask breaks, and what was behind it comes out. */
    private Stance rages(int t) {
        int burst = VixenFight.BURST;
        double shut = soft(t / 10.0) * (1 - soft((t - burst + 3) / 4.0)),
                shake = Math.min(1, t / 20.0) * (t < burst ? 1 : 0);
        double roar = soft((t - burst + 2) / 5.0) * (1 - soft((t - 58) / 8.0));
        fan(mix(mix(1.9, .7, shut), 3.0, roar), mix(.4, 1.25, roar), mix(.4, -.15, roar));
        for (Tail tail : tails) tail.lift += .05 * shake * wave(2.3, tail.off);
        heeds = 1 - Math.max(shut, .7 * roar);
        gapes = .1 + .95 * roar;
        jolts = t >= burst && t < burst + 6 ? 1 : 0;
        Stance s = stand().towards(crouch(), (float) shut);
        s.add("neck", .5 * shut + .05 * shake * wave(2.9, 0), 0, .06 * shake * wave(2.1, 1))
                .add("head", .4 * shut, .10 * shake * wave(2.5, 2), 0);
        if (roar <= 0) return s;
        Stance wild = stand().hips(0, .4, -1)
                .set("hips", -.20, 0, 0)
                .set("chest", -.16, 0, 0)
                .set("neck", -.32, .05 * wave(1.7, 0), 0)
                .set("head", -.30 + .04 * wave(2.2, 1), 0, 0)
                .both("ear", -.7, .2, -.2);
        return s.towards(wild, (float) roar);
    }

    /** She has fallen on her side; after a while she lifts her head, and then she gets up. */
    private Stance stunned(int t) {
        double falls = soft(t / 9.0), up = soft((t - fight.length() + 16) / 14.0);
        double dizzy = falls * (1 - up);
        fan(mix(1.9, 1.0, dizzy), .85, mix(.4, .12, dizzy));
        gapes = .45 * dizzy + .2 * dizzy * wave(.3, 0);
        heeds = 1 - dizzy;
        folds = falls * (1 - soft((t - fight.length() + 8) / 6.0));
        jolts = t < 3 ? 1 : 0;
        Stance s = stand().towards(lies(), (float) dizzy);
        return s.add("hips", 0, 0, .16 * dizzy)
                .add("neck", .06 * dizzy * wave(.13, 0), .20 * dizzy * wave(.10, 1), .12 * dizzy)
                .add("head", .05 * dizzy * wave(.13, 2), .24 * dizzy * wave(.10, .4), .10 * dizzy * wave(.10, 2));
    }

    // ---------------------------------------------------------------- her end

    /** The ticks after her death in which the flame of a tail leaves it. */
    static int leaves(int tail) {
        return FLAMES_LEAVE + EACH * Math.floorMod(tail * 4, TAILS);
    }

    @Override
    Stance falls(int t) {
        // She stands up once more and howls, then the light goes out of her, tail after tail.
        double howl = soft(t / 8.0) * (1 - soft((t - 22) / 10.0)),
                low = soft((t - 34) / 34.0),
                lain = soft((t - LIES + 16) / 16.0);
        heeds = 0;
        gapes = .9 * howl + .1 * (1 - lain);
        fan(mix(mix(1.9, 2.9, howl), 1.2, low), mix(1, .6, low), .1);
        for (int i = 0; i < TAILS; i++) {
            double out = soft((t - leaves(i)) / 14.0);
            tails[i].lift = mix(tails[i].lift, .75, out);
            tails[i].stiff = .7;
        }
        if (t == 0) size = 1;
        size = Math.min(1, size + .2);
        if (t >= FADES) size = Math.max(.02, 1 - .98 * soft((double) (t - FADES) / (GONE - FADES)));
        folds = lain > 0 ? lain : 0;
        Stance s = stand().add("neck", -.55 * howl, 0, 0)
                .add("head", -.75 * howl, 0, 0)
                .add("chest", -.12 * howl, 0, 0)
                .towards(crouch(), (float) (.8 * low))
                .towards(lies(), (float) lain);
        return breathes(s, 1.6 * (1 - lain));
    }

    // ---------------------------------------------------------------- what follows her

    @Override
    void shake(Stance s, float jolt) {
        rises = y - lastY;
        if (Math.abs(rises) > 3) rises = 0;
        // Out of a leap her fore paws come down first, and a moment later the rest of her does.
        leans = fight.hidden() ? 0 : leans + Math.clamp(pitch - leans, -LEANS, LEANS);
        pitch = leans;
        heed(s);
        s.add("hips", -.22 * jolt, 0, .3 * jolt)
                .add("neck", .5 * jolt, 0, -.3 * jolt)
                .add("head", -.3 * jolt, 0, .3 * jolt);
        feet(s);
        gape += (gapes - gape) * .4;
        s.add("jaw", .62 * Math.max(0, gape), 0, 0);
        double back = -.5 * Math.min(1, fast / 1.2) - .5 * Math.clamp(rises, -.6, .6) + 1.5 * jolt;
        s.add("ear_r", earR.pulled(back, .3, .7), 0, 0).add("ear_l", earL.pulled(back, .26, .72), 0, 0);
        s.add(
                "bell",
                bell.pulled(-.5 * fast + .7 * rises - s.angles("hips")[0] + jolt, .2, .84),
                0,
                swings.pulled(-2.2 * turning, .2, .86));
        tails(s);
    }

    /** They stand where they stand, however the rest of her is held; only what is folded goes with her. */
    private void feet(Stance s) {
        folded += (folds - folded) * (folds > folded ? .6 : .45);
        if (Math.abs(folds - folded) < .02) folded = folds;
        if (folded >= 1 || lost) legs.plant(x, z, yaw);
        else legs.walk(x, z, yaw);
        lost = fight.hidden();
        float k = (float) folded;
        s.feet(foot(0, s.right, HOCK, k), foot(1, s.left, HOCK, k));
        s.foreFeet(foot(2, s.foreRight, WRIST, k), foot(3, s.foreLeft, WRIST, k));
    }

    private Foot foot(int i, Foot held, float ankle, float k) {
        if (k >= 1) return held;
        // A stance may move a paw from where it stands at rest, and that is seen while she stands too.
        double[] rest = REST[i / 2];
        int side = i % 2 == 0 ? 1 : -1;
        Foot stands = legs.seen(i, x, y, z, yaw, y, ankle)
                .move((float) (held.x() - side * rest[0]), held.y() - ankle, (float) (held.z() - rest[1]))
                .pitched(held.pitch() + (float) (1.3 * legs.high(i)));
        return stands.towards(held, k);
    }

    /** Every link follows the one before it a little late, and all of them the way she goes. */
    private void tails(Stance s) {
        float[] hips = s.angles("hips");
        double runs = Math.min(1, fast / 1.1), back = hips[0];
        Quaternionf leans = new Quaternionf().rotateX((float) pitch);
        Quaternionf held =
                new Quaternionf(leans).rotateY(hips[1]).rotateX(hips[0]).rotateZ(hips[2]);
        Vector3f lifted = leans.transform(new Vector3f(HIPS).add(s.x, s.y, s.z));
        for (Tail tail : tails) {
            int i = tail.off + TAILS / 2;
            double soft = Math.min(1, tail.stiff), late = tail.off * .9, waves = tail.strikes ? 0 : 1;
            double lift = mix(tail.lift, 1.5, .55 * runs)
                    - back * Math.cos(tail.turn)
                    - .55 * Math.clamp(rises, -1, 1)
                    + .045 * waves * wave(.071, late);
            double aside = tail.aside * (1 - .35 * runs) - 1.7 * turning + .05 * waves * wave(.053, 1.7 * late);
            double keen = .30 * tail.stiff, drag = .66;
            double u1 = tail.pulled(tail.ups[0], lift, keen, drag), s1 = tail.pulled(tail.sides[0], aside, keen, drag);
            double u2 = tail.pulled(
                    tail.ups[1], u1 + .5 * tail.curl + .07 * waves * wave(.071, late - .9), .86 * keen, drag);
            double s2 =
                    tail.pulled(tail.sides[1], 1.16 * s1 + .06 * waves * wave(.053, 1.7 * late - .9), .86 * keen, drag);
            double u3 = tail.pulled(
                    tail.ups[2], u2 + .6 * tail.curl + .09 * waves * wave(.071, late - 1.8), .74 * keen, drag);
            double s3 = tail.pulled(
                    tail.sides[2], 1.08 * s2 + .08 * waves * wave(.053, 1.7 * late - 1.8), .74 * keen, drag);
            double turn = tail.pulled(tail.turns, tail.turn, keen, drag);
            double bend2 = u2 - u1, bend3 = u3 - u2, side2 = (s2 - s1) * soft, side3 = (s3 - s2) * soft;
            // What would go under the floor lies down on it, link after link.
            Vector3f grows = new Vector3f(TAIL).add(0, -.41f * Math.abs(tail.off), 0);
            double high = y * UNITS + held.transform(grows).y + lifted.y;
            Quaternionf link = new Quaternionf(held).rotateY((float) turn);
            u1 = lies(link, u1, s1, high, LINK);
            high -= LINK * bent(link, u1, s1);
            bend2 = lies(link, bend2, side2, high, LINK);
            high -= LINK * bent(link, bend2, side2);
            bend3 = lies(link, bend3, side3, high, LAST);
            String n = String.valueOf(i + 1);
            s.set("tail" + n, u1, turn, s1);
            s.set("mid" + n, bend2, 0, side2).set("tip" + n, bend3, 0, side3);
        }
    }

    /**
     * How a link of a tail is bent whose end must not go under the floor: the way it wants to be, or just as much more
     * as it takes to lie down.
     *
     * @param before how the link before it is turned
     * @param high how high its joint is, in units
     */
    private static double lies(Quaternionf before, double bend, double aside, double high, double length) {
        Vector3f up = before.transformInverse(new Vector3f(0, 1, 0));
        double steep = ((high - THICK) / length + up.x * Math.sin(aside)) / (Math.cos(aside) * Math.hypot(up.y, up.z));
        if (steep >= 1) return bend;
        double down = Math.atan2(up.z, up.y), flat = Math.acos(Math.max(-1, steep));
        return Math.abs(Math.IEEEremainder(bend - down, 2 * Math.PI)) >= flat ? bend : down + flat;
    }

    /** Bends the next link, and says how much of its length goes down. */
    private static double bent(Quaternionf link, double bend, double aside) {
        link.rotateX((float) bend).rotateZ((float) aside);
        return -link.transform(new Vector3f(0, -1, 0)).y;
    }

    /** The tip of a tail as a spot of its bone: where its flame burns. */
    static final Vector3f TIP = new Vector3f(0, -12, 0);
}
