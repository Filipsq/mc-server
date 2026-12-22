package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.List;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;
import pl.mchosting.server.legendy.rig.Stance.Foot;

/**
 * Moves a boss with a skeleton, tick by tick. This class keeps the time: when he enters, walks, gathers for an
 * attack, strikes, is out of breath, rages and falls. A subclass for every body (such as {@link KingMotion} or
 * {@link DragonMotion}) says how he looks in each of these moments. Pure logic without Bukkit; {@link RigBoss} shows
 * the result.
 *
 * <p>An attack is told when it will land. The boss gathers himself over the whole warning, holds the highest point for
 * a moment and swings only in the last ticks, so the blow arrives in the very tick the damage is dealt.
 */
abstract class BossMotion {
    /** Ticks of the whole entrance. */
    static final int ENTRANCE = 38;
    /** Ticks of the fall, before the body sinks away. */
    static final int FALL = 22, DEATH = 30;
    /** Ticks from the first shudder of the rage to the roar, and its whole length. */
    static final int BURST = 20, RAGE = 40;

    /** Things that make a sound or raise dust, in the tick they happen. */
    enum Cue {
        STEP,
        LAND,
        ROAR,
        WINGS,
        FALL
    }

    /** What comes out of a mouth or a crater: from where on a bone, which way, and how far it spreads. */
    record Breath(String bone, Vector3f at, Vector3f way, float wide) {}

    /** One picture of a film: how he stands in tick {@code at}. */
    record Key(int at, Stance pose) {}

    /** Something that hangs or wobbles: it is pulled to where it wants to be and swings past it. */
    static final class Sway {
        private float at, speed;

        float pull(float goal, float pull, float keep) {
            speed = (speed + (goal - at) * pull) * keep;
            return at += speed;
        }
    }

    /** A point of a bone: the edge that leaves a trail in the blow. */
    record Point(String bone, Vector3f at) {}

    protected final Rig rig;
    protected final int born;
    protected int now;

    // Walking.
    protected double pace, stepping, phase, lastPhase;
    protected float turning;
    // The attack under way (a move of Hazard); -1 when there is none.
    protected int move = -1;
    protected int from, impact = Integer.MIN_VALUE / 2, openUntil;
    protected int raged = -1, died = -1;
    protected boolean awake;
    // Where the head looks, against the body.
    protected float look, wantLook;
    // How far a hit threw him back and to the side.
    protected float jolt, joltSpeed, twist, twistSpeed;

    BossMotion(Rig rig, int now, boolean entrance) {
        this.rig = rig;
        this.now = now;
        born = entrance ? now : now - ENTRANCE;
    }

    // ---------------------------------------------------------------- what a body has to say

    /** Ticks from the start of the entrance to the moment he touches the floor. */
    int drop() {
        return 8;
    }

    /** Ticks the blow of a move takes. */
    abstract int swing(int move);

    /** Units one foot travels on the floor, and the part of a step cycle it stands on it. */
    abstract float stride();

    abstract float stands();

    /** Bones that follow the body a moment later. */
    abstract List<String> late();

    /** Standing or walking, with breath and glances. */
    abstract Stance standing(int t);

    /** The first half of the warning. */
    abstract Stance gather();

    /** The moment before the blow. */
    abstract Stance high(int t);

    /** The tick the damage is dealt. */
    abstract Stance hit();

    /** Carried on by his own weight after the blow. */
    abstract Stance after();

    /** Out of breath: the moment to strike back. */
    abstract Stance open(int t);

    abstract Stance entrance(int k, int t);

    /** Between the phases, {@code k} ticks after the first shudder. */
    abstract Stance rage(int k, Stance rest);

    abstract Stance fall(int k);

    /** Moves whatever hangs loose, and jerks him when he was hit. Runs once a tick, last. */
    abstract void loose(Stance s);

    /** The edge that leaves a trail during the blow under way, or null. */
    Point edge() {
        return null;
    }

    /** What he breathes out at this moment, or null. */
    Breath breath() {
        return null;
    }

    /** How often a foot comes down in a step cycle. */
    int steps() {
        return 2;
    }

    // ---------------------------------------------------------------- what the fight tells him

    /** What happened in the last tick. */
    List<Cue> cues() {
        List<Cue> out = new ArrayList<>();
        int k = now - born;
        if (died >= 0) {
            if (now - died == FALL) out.add(Cue.FALL);
            return out;
        }
        if (k == drop()) out.add(Cue.LAND);
        if (k == drop() + 10 || raged >= 0 && now - raged == BURST) out.add(Cue.ROAR);
        if (stepping > .4 && Math.floor(phase * steps()) > Math.floor(lastPhase * steps())) out.add(Cue.STEP);
        return out;
    }

    /** He goes {@code blocks} far every tick from now on. */
    void walk(double blocks) {
        pace = blocks;
    }

    /** How fast he turns on the spot, in radians a tick: he has to step to turn. */
    void turn(float angle) {
        turning = angle;
    }

    /** Turns the head towards something {@code angle} radians to the side of where the body faces. */
    void look(float angle) {
        wantLook = Math.clamp(angle, -.9f, .9f);
    }

    /** He starts an attack that lands in tick {@code lands}. */
    void attack(int move, int lands) {
        this.move = move;
        from = now;
        impact = lands;
        openUntil = lands + 20;
    }

    /** The attack landed; he stays out of breath for so many ticks. */
    void tire(int ticks) {
        openUntil = Math.max(now, impact) + ticks;
    }

    /** The attack was broken off. */
    void calm() {
        if (now < impact) move = -1;
    }

    /** A blow lands on him: he jerks back, a little to one side. */
    void hurt(boolean fromRight) {
        joltSpeed = Math.min(joltSpeed + .10f, .16f);
        twistSpeed += fromRight ? .08f : -.08f;
    }

    void rage() {
        raged = now;
        move = -1;
    }

    /** He is in his second phase from now on. */
    void awaken() {
        awake = true;
    }

    void die() {
        if (died < 0) died = now;
    }

    boolean raging() {
        return raged >= 0 && now - raged < RAGE;
    }

    /** How much of him is left: he sinks away after the fall. */
    float fading() {
        return died < 0 ? 1 : Math.clamp((DEATH - (now - died)) / 5f, .02f, 1);
    }

    /** Whether he moves off the spot only by his own animation, so his body must not turn or slide. */
    boolean busy() {
        return move >= 0 && now < impact + 6;
    }

    /** The first part of an attack, while he still turns to where it will land. */
    boolean gathering() {
        return move >= 0 && now < from + (impact - from) * .4;
    }

    /** The few ticks the blow is on its way. */
    boolean swinging() {
        return move >= 0 && now >= impact - swing(move) - 1 && now <= impact + 2;
    }

    /** One tick further: returns how he stands now. */
    Stance tick() {
        now++;
        Stance s = body(now);
        // Hands, head and jaw follow the body a moment later, except in the blow itself, which has to be on time.
        if (move < 0 || now < impact - swing(move) || now > impact + 3) {
            Stance before = body(now - 2);
            for (String bone : late()) s.take(bone, before);
        }
        loose(s);
        return s;
    }

    /** Where the bones are for a stance. */
    Rig.Placed[] solve(Stance s) {
        return rig.solve(s);
    }

    // ---------------------------------------------------------------- the layers

    private Stance body(int t) {
        if (died >= 0) return fall(t - died);
        if (t - born < ENTRANCE) return entrance(t - born, t);
        Stance s = standing(t);
        if (raged >= 0 && t - raged < RAGE) return rage(t - raged, s);
        if (move >= 0 && t <= openUntil + 10) return attack(t, s);
        return s;
    }

    private Stance attack(int t, Stance rest) {
        int swing = impact - swing(move);
        Stance gathered = gather(), high = high(t), hit = hit(), after = after(), open = open(t);
        if (t < swing) {
            float k = (t - from) / (float) Math.max(1, swing - from);
            if (k < .4f) return rest.towards(gathered, soft(k / .4f));
            if (k < .8f) return gathered.towards(high, soft((k - .4f) / .4f));
            return high;
        }
        if (t <= impact) {
            float k = (t - swing) / (float) swing(move);
            return high.towards(hit, k * k * (.4f + .6f * k));
        }
        int gone = t - impact;
        if (gone <= 5) return hit.towards(after, soft(gone / 5f));
        if (gone <= 12) return after.towards(open, soft((gone - 5) / 7f));
        // The spin of a whirl ends where it began: a full turn is the same as none, so nobody sees the angle go back.
        open.spin(0);
        if (t <= openUntil) return open;
        return open.towards(rest, soft(Math.min(1, (t - openUntil) / 10f)));
    }

    // ---------------------------------------------------------------- tools for the bodies

    /** Where the step cycle was in tick {@code t}, a moment ago. */
    protected double phase(int t) {
        return phase - (now - t) * .02;
    }

    /** A foot at one point of the step cycle: it stands while the body passes over it, then swings to the front. */
    protected Foot step(Foot rest, double cycle, float amount, double height) {
        double c = cycle - Math.floor(cycle);
        float stands = stands(), stride = stride();
        if (c < stands) {
            double k = c / stands;
            // It lands on the heel and leaves on the toes.
            double pitch = k < .15 ? -.25 * (1 - k / .15) : k > .75 ? .5 * (k - .75) / .25 : 0;
            double heel = k > .75 ? 1.1 * (k - .75) / .25 : 0;
            return rest.move(0, (float) (heel * amount), (float) (stride * (.5 - k) * amount))
                    .pitched((float) pitch * amount);
        }
        double k = (c - stands) / (1 - stands);
        double glide = k * k * (3 - 2 * k);
        double lift = Math.sin(Math.PI * k) * height + 1.1 * (1 - k);
        double pitch = .5 * (1 - k) * (1 - k) - .25 * k;
        return rest.move(0, (float) (lift * amount), (float) (stride * (glide - .5) * amount))
                .pitched((float) pitch * amount);
    }

    /** Moves the step cycle on by one tick; the first thing {@link #loose} does. */
    protected void stride(double turnSteps) {
        boolean stands = move < 0 && died < 0 && (raged < 0 || now - raged > RAGE) && now - born >= ENTRANCE;
        double goal = stands || !busy() ? Math.min(1, pace / .05 + Math.abs(turning) * 9) : 0;
        if (died >= 0 || raging() || now - born < ENTRANCE) goal = 0;
        stepping += (goal - stepping) * .22;
        if (goal == 0 && stepping < .03) stepping = 0;
        double units = pace * 16 / rig.scale();
        lastPhase = phase;
        phase += Math.max(units * stands() / stride(), Math.abs(turning) * turnSteps);
        look += (wantLook - look) * .16f;
    }

    /** Lets the last hit swing out: a spring brings him home. */
    protected void spring() {
        joltSpeed = (joltSpeed - jolt * .24f) * .70f;
        jolt += joltSpeed;
        twistSpeed = (twistSpeed - twist * .24f) * .70f;
        twist += twistSpeed;
    }

    /** Whatever arm would push its hand through the floor gives way: it is lifted until the point is over the floor. */
    protected void lift(Stance s, String arm, Point hand) {
        int bone = rig.index(hand.bone);
        for (int i = 0; i < 24; i++) {
            Rig.Placed p = rig.solve(s)[bone];
            if (p.turn().transform(new Vector3f(hand.at)).y + p.at().y > -.5f) return;
            s.add(arm, -.06, 0, 0);
        }
    }

    protected static Key key(int at, Stance pose) {
        return new Key(at, pose);
    }

    /** Plays the pictures of a film in their order, each running softly into the next. */
    protected static Stance film(int k, Key... keys) {
        for (int i = 1; i < keys.length; i++) {
            Key a = keys[i - 1], b = keys[i];
            if (k < b.at) return a.pose.towards(b.pose, soft((k - a.at) / (float) (b.at - a.at)));
        }
        return keys[keys.length - 1].pose;
    }

    protected static float soft(float t) {
        float k = Math.clamp(t, 0, 1);
        return k * k * (3 - 2 * k);
    }
}
