package pl.mchosting.server.legendy;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.act.Act;
import pl.mchosting.server.legendy.act.Gesture;
import pl.mchosting.server.legendy.act.Size;
import pl.mchosting.server.legendy.act.Track;
import pl.mchosting.server.legendy.act.Track.Channel;

/**
 * The body of a companion in the middle of its attack, as matrices for the displays it is made of: the body itself and
 * every moving part of its skeleton (see {@link CompanionGait}, and {@link Limbs} for a full one). What it does is written in the {@link Track} of the
 * attack; legs that run, wings that beat and a tail that wags add a beat of their own. Pure maths.
 *
 * <p>In the frame of these displays the companion looks along -z, +x is its right and +y up. A joint at model (x, y, z)
 * is at (-x, y, -z) there.
 */
final class CompanionPose {
    /** Ticks of one whole step, one beat of the wings and one swing of the tail. */
    private static final double STEP = 6, BEAT = 5, SWISH = 9;
    /** The same for the wings of one that only stands about: they beat as they do when it flies beside its player. */
    private static final double CALM = 10;
    /** Ticks of one stride of a companion with a full skeleton that runs. */
    private static final double STRIDES = 8;
    /** How far they go, in radians. */
    private static final float STRIDE = .85f, WINGBEAT = .62f, WAG = .45f, NOD = .1f;
    /** What is drawn in all the way is still there, only too small to be seen: the client cannot draw a size of 0. */
    static final float GONE = .002f;

    private final CompanionGait.Rig rig;
    private final Size size;
    private final float scale;
    private final Track track;
    private final double pivot, beat;
    /** What every part is to an attack; the generator calls the arms of the small forms legs. */
    private final CompanionGait.Part[] parts;
    /** For legs how far in front (1) or behind (-1) they stand, for tails their place in the fan. */
    private final float[] place;

    /**
     * What it sits down on.
     *
     * @param hip the middle of its hind hips, in the frame of the display at scale 1
     * @param fore how far in front of them the front ones are, or 0 for one that stands on two legs
     */
    record Haunch(Vector3f hip, float fore) {}

    /** How deep it sits, as a share of the length of its legs, on four legs and on two; and how steep it may get. */
    private static final double DEEP = .6, FLOOR = .8, STEEP = .62;

    /** How far its hind legs go forward then, seen from the side. */
    static final float AHEAD = rad(66), FLAT = rad(82);

    /** How much of that its head makes up for, so that it goes on looking ahead. */
    static final float LEVEL = .8f;

    /** How much of a bow one without two legs to stand on makes: it leans as a whole. */
    private static final double STIFF = .6;

    /** Null for one that never sits or bows in this, or has no legs to do it with. */
    private final Haunch haunch;

    /** How far it sits, and how far its body is turned up around its hips by now, in radians; a bow turns it down. */
    private double sits;

    private float raised;

    /** How much of that turn its head makes up for. */
    private float level;

    /** Turn of the body, without its size, at the tick of the last {@link #body}. */
    private final Quaternionf turned = new Quaternionf();

    private final Vector3f sized = new Vector3f(1);
    private Matrix4f body = new Matrix4f();
    private double tick, stride;

    /** For a full skeleton what the attack does to it, how it lives on meanwhile and where its parts are by now. */
    private final Limbs limbs;

    private Matrix4f[] bones;
    private double seconds, strides;
    private float walking;

    /**
     * @param rig the skeleton, or null for a companion made of one piece
     * @param scale the scale its models are shown in
     */
    CompanionPose(CompanionGait.Rig rig, Size size, float scale, Act act) {
        this(rig, size, scale, act.body(), act.pivot(), act.pair(), BEAT);
    }

    /** The body in the middle of a gesture. */
    CompanionPose(CompanionGait.Rig rig, Size size, float scale, Gesture gesture) {
        this(rig, size, scale, gesture.body(), gesture.pivot(), gesture.pair(), CALM);
    }

    private CompanionPose(
            CompanionGait.Rig rig,
            Size size,
            float scale,
            Track track,
            double pivot,
            java.util.List<Track> pair,
            double beat) {
        this.rig = rig;
        this.size = size;
        this.scale = scale;
        this.track = track;
        this.pivot = pivot;
        this.beat = beat;
        int count = rig == null ? 0 : rig.size();
        parts = count == 0 ? new CompanionGait.Part[0] : rig.parts().clone();
        place = new float[count];
        limbs = rig == null || rig.bones() == null
                ? null
                : new Limbs(rig.bones(), track, pair, (float) size.unit() / scale);
        if (count > 0 && limbs == null) sort();
        haunch = !track.moves(Channel.SIT) && !track.moves(Channel.BOW)
                ? null
                : limbs == null ? haunch() : limbs.haunch();
    }

    /** How far it goes from its place at the tick of the last {@link #body}: to its right, up and forward, in blocks. */
    Vector3f away() {
        return new Vector3f((float) track.at(Channel.SIDE, tick), (float) track.at(Channel.UP, tick), (float)
                        track.at(Channel.FWD, tick))
                .mul((float) size.unit());
    }

    /** The moves a full skeleton makes by itself go on from here: its life in seconds and the strides of its legs. */
    void alive(double seconds, double strides, float walking) {
        this.seconds = seconds;
        this.strides = strides;
        this.walking = walking;
    }

    double seconds() {
        return seconds;
    }

    double strides() {
        return strides;
    }

    float walking() {
        return walking;
    }

    /** Tells arms from legs, front legs from hind ones and the tails of a fan from each other. */
    private void sort() {
        float height = (float) size.height() / scale;
        var legs = new java.util.ArrayList<Integer>();
        var tails = new java.util.ArrayList<Integer>();
        for (int i = 0; i < parts.length; i++)
            if (parts[i] == CompanionGait.Part.LEG) legs.add(i);
            else if (parts[i] == CompanionGait.Part.TAIL) tails.add(i);
        legs.sort(java.util.Comparator.comparingDouble(i -> rig.joints()[i][1]));
        if (legs.size() == 4 && apart(legs, 2) < .06f * height) {
            // Four joints in one plane, two of them higher up: a small figure that stands on two legs.
            float gap = rig.joints()[legs.get(2)][1] - rig.joints()[legs.get(1)][1];
            if (gap > .09f * height) for (int arm : legs.subList(2, 4)) parts[arm] = CompanionGait.Part.ARM;
        }
        legs.removeIf(i -> parts[i] != CompanionGait.Part.LEG);
        float depth = apart(legs, 2);
        if (legs.size() > 2 && depth > 0) {
            float middle = 0;
            for (int leg : legs) middle += rig.joints()[leg][2] / legs.size();
            for (int leg : legs) place[leg] = Math.clamp(2 * (rig.joints()[leg][2] - middle) / depth, -1, 1);
        } else for (int leg : legs) place[leg] = rig.joints()[leg][0] < 0 ? 1 : -.35f;
        for (int i = 0; i < tails.size(); i++)
            place[tails.get(i)] = tails.size() < 2 ? 0 : 2f * i / (tails.size() - 1) - 1;
    }

    private Haunch haunch() {
        Vector3f hip = new Vector3f(), front = new Vector3f();
        int hind = 0, fore = 0, legs = 0;
        for (int i = 0; i < parts.length; i++) {
            if (parts[i] != CompanionGait.Part.LEG) continue;
            float[] joint = rig.joints()[i];
            legs++;
            if (place[i] < 0) hind++;
            else fore++;
            (place[i] < 0 ? hip : front).add(-joint[0], joint[1], -joint[2]);
        }
        if (legs == 2) return new Haunch(hip.add(front).div(2), 0);
        if (legs != 4 || hind != 2) return null;
        hip.div(hind);
        return new Haunch(hip, hip.z - front.z / fore);
    }

    /** The height of its hips over its feet, in blocks. */
    private double leg() {
        return Math.max(.05, haunch.hip.y * scale - size.foot());
    }

    /** True for one whose body bends at the hips, over legs that stay where they are. */
    private boolean bends() {
        return haunch != null && haunch.fore == 0;
    }

    /** How far its hips come down at this moment, in blocks, and the turn that keeps its front feet where they are. */
    private double sink() {
        sits = haunch == null ? 0 : track.at(Channel.SIT, tick);
        raised = bends() ? -rad(track.at(Channel.BOW, tick)) : 0;
        level = 0;
        if (sits == 0) return 0;
        if (haunch.fore == 0) return sits * FLOOR * leg();
        double far = haunch.fore * scale, down = sits * Math.min(DEEP * leg(), Math.sin(STEEP) * far);
        raised = (float) Math.asin(down / far);
        level = raised * LEVEL;
        return down;
    }

    private float apart(java.util.List<Integer> of, int axis) {
        float low = Float.MAX_VALUE, high = -Float.MAX_VALUE;
        for (int part : of) {
            low = Math.min(low, rig.joints()[part][axis]);
            high = Math.max(high, rig.joints()[part][axis]);
        }
        return Math.max(0, high - low);
    }

    /**
     * The body at a tick of the attack.
     *
     * @param stride how fast it goes along the ground, 0 to 1: its legs run by themselves
     */
    Matrix4f body(double tick, double stride) {
        double passed = Math.max(0, tick - this.tick);
        this.tick = tick;
        this.stride = Math.max(stride, track.at(Channel.RUN, tick));
        float foot = (float) size.foot(), middle = foot + (float) (pivot * size.height());
        double tall = Math.max(.05, track.at(Channel.TALL, tick)), grown = Math.max(GONE, track.at(Channel.SIZE, tick));
        double wide = grown / Math.sqrt(tall);
        double shake = track.at(Channel.SHAKE, tick) * .05 * size.height();
        double hop = 0, sway = 0;
        if (rig != null && this.stride > 0)
            switch (rig.kind()) {
                case HOP -> hop = Math.abs(Math.sin(Math.PI * tick / STEP)) * CompanionGait.HOP * 1.4;
                case WALK ->
                    hop = Math.abs(Math.sin(limbs == null ? Math.PI * tick / (STEP / 2) : 2 * Math.PI * strides))
                            * .05
                            * size.height();
                case GLIDE -> sway = Math.sin(2 * Math.PI * tick / SWISH) * CompanionGait.SWAY;
                default -> {}
            }
        turned.rotationY(-rad(track.at(Channel.YAW, tick)))
                .rotateX(-rad(track.at(Channel.LEAN, tick) + (bends() ? 0 : STIFF * track.at(Channel.BOW, tick))))
                .rotateZ(-rad(track.at(Channel.ROLL, tick)) + (float) (sway * this.stride));
        sized.set((float) wide, (float) (grown * tall), (float) wide).mul(scale);
        Vector3f at = new Vector3f(
                (float) (shake * tremble(tick, 1)),
                middle + (float) (hop * this.stride + shake * .5 * tremble(tick, 2)),
                (float) (shake * tremble(tick, 3)));
        body = placed(at, foot - middle, foot);
        double down = sink();
        if (sits > 0 || raised != 0) {
            // Its hips go straight down, and the rest of it turns around them.
            Vector3f hips = body.transformPosition(new Vector3f(haunch.hip)).sub(0, (float) down, 0);
            turned.rotateX(raised);
            at.add(hips.sub(placed(at, foot - middle, foot).transformPosition(new Vector3f(haunch.hip))));
            body = placed(at, foot - middle, foot);
        }
        if (limbs != null) live(passed);
        return new Matrix4f(body);
    }

    private Matrix4f placed(Vector3f at, float down, float foot) {
        return new Matrix4f()
                .translate(at)
                .rotate(turned)
                .translate(0, down, 0)
                .scale(sized)
                .translate(0, -foot / scale, 0);
    }

    /** Moves the bones on by {@code passed} ticks. */
    private void live(double passed) {
        seconds += passed / 20 * track.at(Channel.PACE, tick);
        strides += passed / STRIDES * stride;
        walking += Math.clamp((float) stride - walking, -.15f, .15f);
        limbs.at(tick, stride, (float) sits, raised, level);
        bones = rig.bones().pose(seconds, strides, walking, body, turned, sized, limbs);
    }

    /** Part {@code index} of the skeleton, on the body of the last {@link #body}. */
    Matrix4f part(int index) {
        if (bones != null) return bones[index];
        float[] joint = rig.joints()[index];
        int side = rig.sides()[index];
        // The weapon is in the left hand of all of them, seen from behind: that is the side of a joint at model +x.
        int out = joint[0] > 0 ? -1 : 1;
        Quaternionf turn = new Quaternionf();
        float drawn = 0;
        switch (parts[index]) {
            case LEG -> {
                double run = Math.sin(2 * Math.PI * tick / STEP) * STRIDE * stride * side;
                turn.rotateX((float) run + rad(track.at(Channel.LEGS, tick)) * place[index] + folded(index));
                drawn = (float) track.at(Channel.TUCK, tick);
            }
            case ARM -> {
                boolean weapon = weapon(index);
                double raised = track.at(weapon ? Channel.ARM : Channel.ARM2, tick);
                double swing = Math.sin(2 * Math.PI * tick / STEP) * CompanionGait.ARM * stride * side;
                turn.rotateX(rad(raised) + (float) (swing * Math.max(0, 1 - Math.abs(raised) / 40)))
                        .rotateZ(out * rad(track.at(Channel.OPEN, tick)))
                        .rotateY(out * rad(track.at(weapon ? Channel.CROSS : Channel.CROSS2, tick)));
            }
            case WING -> {
                double flap = Math.sin(2 * Math.PI * tick / beat) * WINGBEAT * flaps();
                turn.rotateZ(-side * (rad(track.at(Channel.WINGS, tick)) + (float) flap));
            }
            case FIN -> {
                double beat = Math.sin(2 * Math.PI * tick / SWISH)
                        * CompanionGait.FIN
                        * Math.max(stride, Math.max(track.at(Channel.WAG, tick), track.at(Channel.FLAP, tick)));
                turn.rotateY((float) beat * side).rotateZ(-side * rad(track.at(Channel.WINGS, tick)));
            }
            case TAIL -> {
                double wag =
                        Math.sin(2 * Math.PI * tick / SWISH) * WAG * Math.max(track.at(Channel.WAG, tick), stride * .5);
                turn.rotateY(rad(track.at(Channel.TAIL, tick) + place[index] * track.at(Channel.OPEN, tick))
                                + (float) wag)
                        .rotateX(-rad(track.at(Channel.CURL, tick)));
                drawn = (float) track.at(Channel.TUCK, tick);
            }
            case HEAD -> {
                double nod = Math.sin(2 * Math.PI * tick / STEP) * NOD * stride;
                turn.rotateY(-rad(track.at(Channel.TURN, tick)))
                        .rotateX(-rad(track.at(Channel.HEAD, tick)) + (float) nod - level)
                        .rotateZ(-rad(track.at(Channel.TILT, tick)));
                drawn = (float) track.at(Channel.TUCK, tick);
            }
            case BODY -> {}
        }
        Vector3f at = body.transformPosition(new Vector3f(-joint[0], joint[1], -joint[2]));
        // A size that differs between the axes has to stay the first thing done to the model: the client cannot take
        // apart a pose in which a turn comes between two of them, and would blend it wrongly.
        return new Matrix4f()
                .translate(at)
                .rotate(turned)
                .rotate(turn)
                .scale(sized)
                .scale(Math.max(GONE, 1 - drawn))
                .translate(joint[0], -joint[1], joint[2]);
    }

    /** The place, turn and size a share of the way from one to the other. */
    static Matrix4f between(Matrix4f from, Matrix4f to, float share) {
        if (share >= 1) return to;
        Quaternionf turn = from.getUnnormalizedRotation(new Quaternionf())
                .slerp(to.getUnnormalizedRotation(new Quaternionf()), share);
        return new Matrix4f()
                .translationRotateScale(
                        from.getTranslation(new Vector3f()).lerp(to.getTranslation(new Vector3f()), share),
                        turn,
                        from.getScale(new Vector3f()).lerp(to.getScale(new Vector3f()), share));
    }

    /** What sitting and bowing do to a leg: some stay upright, others go forward under the body. */
    private float folded(int index) {
        if (haunch == null) return 0;
        if (haunch.fore == 0) return (float) sits * FLAT - raised;
        return (place[index] < 0 ? (float) sits * AHEAD : 0) - raised;
    }

    /** True for the arm that holds the weapon: of the two the one further to the companion's left. */
    private boolean weapon(int index) {
        for (int other = 0; other < parts.length; other++)
            if (other != index && parts[other] == CompanionGait.Part.ARM)
                return rig.joints()[index][0] > rig.joints()[other][0];
        return true;
    }

    /** Companions that fly beat their wings all the time, unless their attack says how. */
    private double flaps() {
        return track.moves(Channel.FLAP) ? track.at(Channel.FLAP, tick) : rig.kind() == CompanionGait.Kind.FLY ? 1 : 0;
    }

    /** A small different push every tick, -1 to 1. */
    private static double tremble(double tick, int trait) {
        return Math.sin(tick * (11.3 + 7.1 * trait) + trait * 2.4);
    }

    private static float rad(double degrees) {
        return (float) Math.toRadians(degrees);
    }
}
