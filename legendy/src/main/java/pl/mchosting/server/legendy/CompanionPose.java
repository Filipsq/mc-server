package pl.mchosting.server.legendy;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.act.Act;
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
    private final double pivot;
    /** What every part is to an attack; the generator calls the arms of the small forms legs. */
    private final CompanionGait.Part[] parts;
    /** For legs how far in front (1) or behind (-1) they stand, for tails their place in the fan. */
    private final float[] place;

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
        this.rig = rig;
        this.size = size;
        this.scale = scale;
        track = act.body();
        pivot = act.pivot();
        int count = rig == null ? 0 : rig.size();
        parts = count == 0 ? new CompanionGait.Part[0] : rig.parts().clone();
        place = new float[count];
        limbs = rig == null || rig.bones() == null
                ? null
                : new Limbs(rig.bones(), track, act.pair(), (float) size.unit() / scale);
        if (count > 0 && limbs == null) sort();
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
                .rotateX(-rad(track.at(Channel.LEAN, tick)))
                .rotateZ(-rad(track.at(Channel.ROLL, tick)) + (float) (sway * this.stride));
        sized.set((float) wide, (float) (grown * tall), (float) wide).mul(scale);
        body = new Matrix4f()
                .translate(
                        (float) (shake * tremble(tick, 1)),
                        middle + (float) (hop * this.stride + shake * .5 * tremble(tick, 2)),
                        (float) (shake * tremble(tick, 3)))
                .rotate(turned)
                .translate(0, foot - middle, 0)
                .scale(sized)
                .translate(0, -foot / scale, 0);
        if (limbs != null) live(passed);
        return new Matrix4f(body);
    }

    /** Moves the bones on by {@code passed} ticks. */
    private void live(double passed) {
        seconds += passed / 20 * track.at(Channel.PACE, tick);
        strides += passed / STRIDES * stride;
        walking += Math.clamp((float) stride - walking, -.15f, .15f);
        limbs.at(tick, stride);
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
                turn.rotateX((float) run + rad(track.at(Channel.LEGS, tick)) * place[index]);
                drawn = (float) track.at(Channel.TUCK, tick);
            }
            case ARM -> {
                Channel arm = weapon(index) ? Channel.ARM : Channel.ARM2;
                double raised = track.at(arm, tick);
                double swing = Math.sin(2 * Math.PI * tick / STEP) * CompanionGait.ARM * stride * side;
                turn.rotateX(rad(raised) + (float) (swing * Math.max(0, 1 - Math.abs(raised) / 40)))
                        .rotateZ(out * rad(track.at(Channel.OPEN, tick)));
            }
            case WING -> {
                double beat = Math.sin(2 * Math.PI * tick / BEAT) * WINGBEAT * flaps();
                turn.rotateZ(-side * (rad(track.at(Channel.WINGS, tick)) + (float) beat));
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
                        .rotateX(-rad(track.at(Channel.HEAD, tick)) + (float) nod);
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
