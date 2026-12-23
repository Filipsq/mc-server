package pl.mchosting.server.legendy;

import java.util.List;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.act.Track;
import pl.mchosting.server.legendy.act.Track.Channel;

/**
 * What an attack does to the limbs of a companion with a full skeleton ({@link Bones}), on top of the moves its bones
 * make by themselves. The {@link Track} of an attack speaks of a head, a tail and legs: here a neck and its head, the
 * links of a tail, a thigh and a shin share what it says. Pure maths, in the frame of {@link CompanionPose}.
 *
 * <p>Of a pair each one has a track of its own, which moves its limbs and, by its first bone, the whole of it: it leans,
 * leaps and turns apart from the other. The track of the body is about both then, and about the bones they share.
 */
final class Limbs implements Bones.Strain {
    /** Ticks of one beat of the wings and one swing of the tail; such a big companion takes its time. */
    private static final double BEAT = 8, SWISH = 11;
    /** How far they go, in radians, and how far each next link is behind the one before. */
    private static final float WINGBEAT = .55f, FINBEAT = .35f, WAG = .5f, LAG = .9f;
    /** How a leg that is drawn in folds: the thigh and the shin, in degrees. */
    private static final float THIGH = 38, SHIN = 100;

    private final List<Bones.Bone> bones;
    /** The track every bone listens to. */
    private final Track[] tracks;
    /** The first bones of the two of a pair, which move the whole of each. */
    private final boolean[] whole;
    /** One unit of a track's lengths in blocks at scale 1. */
    private final float unit;

    private final boolean flies;
    /** For every bone which link of its limb it is, how many the limb has and what the whole limb is told by. */
    private final int[] link, links;

    private final float[] place;
    private final Channel[] head;
    /** True when the legs stand all around it, as those of an octopus. */
    private final boolean around;

    private double tick, stride;
    /** How far it sits, how far it is turned up around its hips and how much its head makes up for that. */
    private float sits, raised, level;

    /**
     * @param pair the tracks of the first and the second of a pair, empty when the attack has only one
     * @param unit one unit of a track's lengths in blocks at scale 1
     */
    Limbs(Bones skeleton, Track track, List<Track> pair, float unit) {
        bones = skeleton.all();
        this.unit = unit;
        flies = skeleton.flies;
        int count = bones.size();
        tracks = new Track[count];
        whole = new boolean[count];
        for (int i = 0; i < count; i++) {
            Bones.Bone bone = bones.get(i);
            boolean own = bone.who() > 0 && !pair.isEmpty();
            tracks[i] = own ? pair.get(bone.who() - 1) : track;
            whole[i] = own && bones.get(bone.parent()).who() != bone.who();
        }
        link = new int[count];
        links = new int[count];
        place = new float[count];
        head = new Channel[count];
        for (int i = 0; i < count; i++) {
            int from = bones.get(i).parent();
            if (from >= 0 && limb(from) && limb(i) && sort(from) == sort(i)) link[i] = link[from] + 1;
            for (int up = i, at = link[i]; at >= 0; at--, up = bones.get(up).parent())
                links[up] = Math.max(links[up], link[i] + 1);
            float x = bones.get(i).who() > 0 ? 0 : bones.get(root(i)).joint().x;
            head[i] = x < -.05f ? Channel.LEFT : x > .05f ? Channel.RIGHT : Channel.MIDDLE;
        }
        for (int who = 0; who <= 2; who++) stand(limbs(CompanionGait.Part.LEG, who));
        around = limbs(CompanionGait.Part.LEG, 0).size() > 4;
        for (int i = 0; i < count; i++)
            if (link[i] > 0) place[i] = place[bones.get(i).parent()];
    }

    /** The first links of the limbs of a kind that one of a pair, or both together (0), have. */
    private List<Integer> limbs(CompanionGait.Part kind, int who) {
        return java.util.stream.IntStream.range(0, bones.size())
                .filter(i -> link[i] == 0
                        && bones.get(i).kind() == kind
                        && bones.get(i).who() == who)
                .boxed()
                .toList();
    }

    /** What stretching does to each of the legs somebody stands on. */
    private void stand(List<Integer> legs) {
        float ahead = 0, across = 0;
        for (int leg : legs) {
            ahead += bones.get(leg).joint().z / legs.size();
            across += bones.get(leg).joint().x / legs.size();
        }
        for (int leg : legs) {
            Bones.Bone bone = bones.get(leg);
            // Four legs stretch apart, two kick one after the other, and a frog pushes off with both.
            place[leg] = legs.size() > 2
                    ? bone.joint().z < ahead ? 1 : -1
                    : bones.stream().anyMatch(b -> b.name().startsWith("foot"))
                            ? -1
                            : bone.joint().x > across ? 1 : -.35f;
        }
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
    void at(double tick, double stride, float sits, float raised, float level) {
        this.tick = tick;
        this.stride = stride;
        this.sits = sits;
        this.raised = raised;
        this.level = level;
    }

    /** What it sits down on, or null when it cannot. */
    CompanionPose.Haunch haunch() {
        List<Integer> legs = limbs(CompanionGait.Part.LEG, 0);
        Vector3f hip = new Vector3f(), front = new Vector3f();
        int hind = 0;
        for (int leg : legs) {
            boolean behind = place[leg] < 0;
            if (behind) hind++;
            (behind ? hip : front).add(bones.get(leg).joint());
        }
        if (legs.size() == 2) return new CompanionPose.Haunch(hip.add(front).div(2), 0);
        if (legs.size() != 4 || hind != 2) return null;
        hip.div(2);
        return new CompanionPose.Haunch(hip, hip.z - front.z / 2);
    }

    @Override
    public void turn(int index, Quaternionf turn) {
        Bones.Bone bone = bones.get(index);
        Track track = tracks[index];
        int nth = link[index], side = bone.side();
        // The links of a limb bend a little more together than the limb of one piece would.
        float share = links[index] < 2 ? 1 : 1.2f / links[index];
        switch (sort(index)) {
            case LEG -> leg(index, nth, turn);
            case ARM -> arm(index, nth, turn);
            case WING -> {
                double beat = Math.sin(2 * Math.PI * tick / BEAT - nth * LAG) * WINGBEAT * flaps(track) / (1 + nth);
                turn.rotateZ(-side * (rad(track.at(Channel.WINGS, tick)) * (nth == 0 ? .75f : .5f) + (float) beat));
            }
            case FIN -> {
                double beat = Math.sin(2 * Math.PI * tick / SWISH - nth * LAG) * FINBEAT * flaps(track);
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
                        .rotateX(((float) (-rad(track.at(Channel.HEAD, tick)) * does) - level) * share)
                        .rotateZ((float) (-rad(track.at(Channel.TILT, tick)) * does) * share);
            }
            default -> {
                // Below a mouth is a jaw; the mouth of a den opens upwards, by its lid.
                if (bone.name().startsWith("jaw")) turn.rotateX(-rad(jaw(index)));
                else if (bone.name().startsWith("lid")) turn.rotateX(rad(jaw(index)));
            }
        }
        if (whole[index])
            turn.premul(new Quaternionf()
                    .rotationY(-rad(track.at(Channel.YAW, tick)))
                    .rotateX(-rad(track.at(Channel.LEAN, tick)))
                    .rotateZ(-rad(track.at(Channel.ROLL, tick))));
    }

    private void leg(int index, int nth, Quaternionf turn) {
        Track track = tracks[index];
        double apart = track.at(Channel.LEGS, tick), drawn = track.at(Channel.TUCK, tick);
        if (around) {
            Vector3f joint = bones.get(root(index)).joint();
            float far = (float) Math.hypot(joint.x, joint.z);
            if (far > 1e-3f)
                turn.rotateAxis(rad(apart * (nth == 0 ? 1 : .6) - drawn * THIGH), -joint.z / far, 0, joint.x / far);
            return;
        }
        if (sits > 0 || raised != 0) {
            boolean two = limbs(CompanionGait.Part.LEG, 0).size() == 2, hind = two || place[index] < 0;
            // The thighs of one with knees go up and its shins back down to the floor.
            if (nth == 0) turn.rotateX(sits * (hind ? two ? CompanionPose.FLAT : CompanionPose.AHEAD : 0) - raised);
            else if (nth == 1 && hind && !two) turn.rotateX(-2 * sits * CompanionPose.AHEAD);
        }
        if (nth == 0) turn.rotateX(rad(apart * place[index] + drawn * THIGH));
        else turn.rotateX(-rad(drawn * SHIN + (place[index] > 0 ? track.at(Channel.KNEE, tick) : 0)));
    }

    private void arm(int index, int nth, Quaternionf turn) {
        int first = index;
        while (link[first] > 0) first = bones.get(first).parent();
        // As with the other companions the arm with the weapon is the left one, seen from behind.
        int who = bones.get(first).who();
        float x = bones.get(first).joint().x, middle = 0;
        boolean weapon = true;
        List<Integer> arms = limbs(CompanionGait.Part.ARM, who);
        for (int arm : arms) {
            weapon &= arm == first || x < bones.get(arm).joint().x;
            // Those of a pair do not stand in the middle.
            if (who > 0) middle += bones.get(arm).joint().x / arms.size();
        }
        Track track = tracks[index];
        double raised = track.at(weapon ? Channel.ARM : Channel.ARM2, tick);
        if (nth > 0) turn.rotateX(rad(raised * .25));
        else {
            int out = x < middle ? -1 : 1;
            turn.rotateX(rad(raised))
                    .rotateZ(out * rad(track.at(Channel.OPEN, tick)))
                    .rotateY(out * rad(track.at(weapon ? Channel.CROSS : Channel.CROSS2, tick)));
        }
    }

    @Override
    public float size(int index) {
        String name = bones.get(index).name();
        double size = whole[index] ? tracks[index].at(Channel.SIZE, tick) : 1;
        if (name.equals("throat")) size *= 1 + jaw(index) / 100;
        else if (name.startsWith("load")) size *= tracks[index].at(Channel.LOAD, tick);
        return Math.max(CompanionPose.GONE, (float) size);
    }

    @Override
    public Vector3f shift(int index) {
        if (!whole[index]) return new Vector3f();
        Track track = tracks[index];
        return new Vector3f((float) track.at(Channel.SIDE, tick), (float) track.at(Channel.UP, tick), (float)
                        -track.at(Channel.FWD, tick))
                .mul(unit);
    }

    private double jaw(int index) {
        return tracks[index].at(Channel.JAW, tick) * tracks[index].at(head[index], tick);
    }

    /** One that flies beats its wings all the time, unless its attack says how. */
    private double flaps(Track track) {
        return track.moves(Channel.FLAP) ? track.at(Channel.FLAP, tick) : flies ? 1 : 0;
    }

    private static float rad(double degrees) {
        return (float) Math.toRadians(degrees);
    }
}
