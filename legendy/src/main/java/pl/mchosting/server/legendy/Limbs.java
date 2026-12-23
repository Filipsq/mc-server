package pl.mchosting.server.legendy;

import java.util.List;
import org.joml.Quaternionf;
import pl.mchosting.server.legendy.act.Track;
import pl.mchosting.server.legendy.act.Track.Channel;

/**
 * What an attack does to the limbs of a companion with a full skeleton ({@link Bones}), on top of the moves its bones
 * make by themselves. The {@link Track} of an attack speaks of a head, a tail and legs: here a neck and its head, the
 * links of a tail, a thigh and a shin share what it says. Pure maths, in the frame of {@link CompanionPose}.
 */
final class Limbs implements Bones.Strain {
    /** Ticks of one beat of the wings and one swing of the tail; such a big companion takes its time. */
    private static final double BEAT = 8, SWISH = 11;
    /** How far they go, in radians, and how far each next link is behind the one before. */
    private static final float WINGBEAT = .55f, FINBEAT = .35f, WAG = .5f, LAG = .9f;
    /** How a leg that is drawn in folds: the thigh and the shin, in degrees. */
    private static final float THIGH = 38, SHIN = 100;

    private final List<Bones.Bone> bones;
    private final Track track;
    private final boolean flies;
    /** For every bone which link of its limb it is, how many the limb has and what the whole limb is told by. */
    private final int[] link, links;

    private final float[] place;
    private final Channel[] head;
    /** True when the legs stand all around it, as those of an octopus. */
    private final boolean around;

    private double tick, stride;

    Limbs(Bones skeleton, Track track) {
        bones = skeleton.all();
        this.track = track;
        flies = skeleton.flies;
        int count = bones.size();
        link = new int[count];
        links = new int[count];
        place = new float[count];
        head = new Channel[count];
        for (int i = 0; i < count; i++) {
            int from = bones.get(i).parent();
            if (from >= 0 && limb(from) && limb(i) && sort(from) == sort(i)) link[i] = link[from] + 1;
            for (int up = i, at = link[i]; at >= 0; at--, up = bones.get(up).parent())
                links[up] = Math.max(links[up], link[i] + 1);
            float x = bones.get(root(i)).joint().x;
            head[i] = x < -.05f ? Channel.LEFT : x > .05f ? Channel.RIGHT : Channel.MIDDLE;
        }
        List<Integer> legs = java.util.stream.IntStream.range(0, count)
                .filter(i -> bones.get(i).kind() == CompanionGait.Part.LEG && link[i] == 0)
                .boxed()
                .toList();
        around = legs.size() > 4;
        float middle = 0;
        for (int leg : legs) middle += bones.get(leg).joint().z / legs.size();
        for (int leg : legs) {
            Bones.Bone bone = bones.get(leg);
            // Four legs stretch apart, two kick one after the other, and a frog pushes off with both.
            place[leg] = legs.size() > 2
                    ? bone.joint().z < middle ? 1 : -1
                    : bones.stream().anyMatch(b -> b.name().startsWith("foot")) ? -1 : bone.joint().x > 0 ? 1 : -.35f;
        }
        for (int i = 0; i < count; i++)
            if (link[i] > 0) place[i] = place[bones.get(i).parent()];
    }

    private boolean limb(int bone) {
        return bones.get(bone).kind() != CompanionGait.Part.BODY
                && bones.get(bone).parent() >= 0;
    }

    /** What a bone moves with: the fluke at the end of a tail is its last link, not a fin. */
    private CompanionGait.Part sort(int bone) {
        Bones.Bone b = bones.get(bone);
        return b.kind() == CompanionGait.Part.FIN && b.parent() > 0 && sort(b.parent()) == CompanionGait.Part.TAIL
                ? CompanionGait.Part.TAIL
                : b.kind();
    }

    /** The first bone of a limb, or of what hangs on it. */
    private int root(int bone) {
        int at = bone;
        while (bones.get(at).parent() > 0) at = bones.get(at).parent();
        return at;
    }

    /** @param stride how fast it goes along the ground, 0 to 1 */
    void at(double tick, double stride) {
        this.tick = tick;
        this.stride = stride;
    }

    @Override
    public void turn(int index, Quaternionf turn) {
        Bones.Bone bone = bones.get(index);
        int nth = link[index], side = bone.side();
        // The links of a limb bend a little more together than the limb of one piece would.
        float share = links[index] < 2 ? 1 : 1.2f / links[index];
        switch (sort(index)) {
            case LEG -> leg(index, nth, turn);
            case ARM -> arm(index, nth, turn);
            case WING -> {
                double beat = Math.sin(2 * Math.PI * tick / BEAT - nth * LAG) * WINGBEAT * flaps() / (1 + nth);
                turn.rotateZ(-side * (rad(track.at(Channel.WINGS, tick)) * (nth == 0 ? .75f : .5f) + (float) beat));
            }
            case FIN -> {
                double beat = Math.sin(2 * Math.PI * tick / SWISH - nth * LAG) * FINBEAT * flaps();
                turn.rotateZ(-side * (rad(track.at(Channel.WINGS, tick)) * (nth == 0 ? .75f : .5f) + (float) beat));
            }
            case TAIL -> {
                double wag = Math.sin(2 * Math.PI * tick / SWISH - nth * LAG)
                        * WAG
                        * Math.max(track.at(Channel.WAG, tick), stride * .4);
                turn.rotateY((rad(track.at(Channel.TAIL, tick)) + (float) wag) * share)
                        .rotateX(-rad(track.at(Channel.CURL, tick)) * share);
            }
            case HEAD -> {
                double does = track.at(head[index], tick);
                int out = head[index] == Channel.LEFT ? 1 : head[index] == Channel.RIGHT ? -1 : 0;
                turn.rotateY((float) (-rad(track.at(Channel.TURN, tick)) * does
                                        + out * rad(track.at(Channel.OPEN, tick)))
                                * share)
                        .rotateX((float) (-rad(track.at(Channel.HEAD, tick)) * does) * share);
            }
            default -> {
                if (bone.name().startsWith("jaw")) turn.rotateX(-rad(jaw(index)));
            }
        }
    }

    private void leg(int index, int nth, Quaternionf turn) {
        double apart = track.at(Channel.LEGS, tick), drawn = track.at(Channel.TUCK, tick);
        if (around) {
            org.joml.Vector3f joint = bones.get(root(index)).joint();
            float far = (float) Math.hypot(joint.x, joint.z);
            if (far > 1e-3f)
                turn.rotateAxis(rad(apart * (nth == 0 ? 1 : .6) - drawn * THIGH), -joint.z / far, 0, joint.x / far);
            return;
        }
        if (nth == 0) turn.rotateX(rad(apart * place[index] + drawn * THIGH));
        else turn.rotateX(-rad(drawn * SHIN + (place[index] > 0 ? track.at(Channel.KNEE, tick) : 0)));
    }

    private void arm(int index, int nth, Quaternionf turn) {
        int first = index;
        while (link[first] > 0) first = bones.get(first).parent();
        // As with the other companions the arm with the weapon is the left one, seen from behind.
        float x = bones.get(first).joint().x;
        boolean weapon = true;
        for (int i = 0; i < bones.size(); i++)
            if (i != first && link[i] == 0 && bones.get(i).kind() == CompanionGait.Part.ARM)
                weapon &= x < bones.get(i).joint().x;
        double raised = track.at(weapon ? Channel.ARM : Channel.ARM2, tick);
        if (nth > 0) turn.rotateX(rad(raised * .25));
        else turn.rotateX(rad(raised)).rotateZ((x < 0 ? -1 : 1) * rad(track.at(Channel.OPEN, tick)));
    }

    @Override
    public float size(int index) {
        return bones.get(index).name().equals("throat") ? 1 + (float) jaw(index) / 100 : 1;
    }

    private double jaw(int index) {
        return track.at(Channel.JAW, tick) * track.at(head[index], tick);
    }

    /** One that flies beats its wings all the time, unless its attack says how. */
    private double flaps() {
        return track.moves(Channel.FLAP) ? track.at(Channel.FLAP, tick) : flies ? 1 : 0;
    }

    private static float rad(double degrees) {
        return (float) Math.toRadians(degrees);
    }
}
