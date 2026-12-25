package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.bukkit.entity.ItemDisplay;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;

/**
 * A fox in a few pieces, each of them an item display: a reflection of the kitsune, or the little fox that is left of
 * her in the end. The models and the tables of their bones are made by {@code resourcepack/legendy_shrine.py}.
 */
final class FoxShade {
    /** What it looks like: she sits before her open tails, she leaps, or she is as small as a fox should be. */
    enum Shape {
        SITS("sit"),
        LEAPS("leap"),
        KIT("kit");

        private final String word;
        private final Rig rig;

        Shape(String word) {
            this.word = word;
            rig = RigBoss.load(VixenStage.KEY + "_" + word);
        }

        /** The great ones burn in the second phase. */
        private String model(String bone, boolean fury) {
            return VixenStage.KEY + "_" + (fury && this != KIT ? "fury_" : "") + word + "_" + bone;
        }
    }

    /** How wide and how high one is who sits, with her tails. */
    private static final float WIDE = 12, HIGH = 10;
    /** The root of the tails at each side, seen from the joint of its piece, and how far they are turned up. */
    private static final double ROOT_X = 12, ROOT_Y = -8.5, OPEN = .65;

    private final LooseProps props;
    private final boolean fury;
    private final List<ItemDisplay> pieces = new ArrayList<>();
    private Shape shape;
    /** Where the pieces have been put into the world. */
    private double homeX, homeZ;

    FoxShade(LooseProps props, boolean fury) {
        this.props = props;
        this.fury = fury;
    }

    /** All models, for the check of the resource pack. */
    static List<String> models() {
        return Stream.of(Shape.values())
                .flatMap(shape -> shape.rig.bones().stream()
                        .flatMap(bone -> Stream.of(shape.model(bone.name(), false), shape.model(bone.name(), true))))
                .distinct()
                .map(name -> "legendy/" + name)
                .toList();
    }

    /**
     * Shows it.
     *
     * @param y how high over the floor the root of its table is
     * @param pitch how far its head points down
     * @param blend ticks in which the client gets there; somebody who changes the shape is there at once
     */
    void holds(
            Shape shape,
            Stance stance,
            double x,
            double y,
            double z,
            double yaw,
            double pitch,
            double size,
            int blend) {
        boolean changes = this.shape != shape;
        if (changes) {
            remove();
            this.shape = shape;
            homeX = x;
            homeZ = z;
        }
        Rig.Placed[] placed = shape.rig.solve(stance);
        Quaternionf body = new Quaternionf().rotateY((float) yaw).rotateX((float) pitch);
        float scale = shape.rig.scale() * (float) size;
        for (int i = 0; i < placed.length; i++) {
            Vector3f at = body.transform(new Vector3f(placed[i].at()))
                    .mul(scale / 16)
                    .add((float) (x - homeX), (float) y, (float) (z - homeZ));
            var how = LooseProps.held(at, new Quaternionf(body).mul(placed[i].turn()), scale);
            if (changes) {
                String model = shape.model(shape.rig.bones().get(i).name(), fury);
                pieces.add(props.model(model, props.at(homeX, 0, homeZ), how));
                // Whoever sits stays where she is, so nobody has to draw her who looks another way.
                if (shape == Shape.SITS) DuelProps.within(pieces.getLast(), WIDE, HIGH);
            } else DuelProps.glide(pieces.get(i), how, blend);
        }
    }

    /**
     * She sits, and only her head and her tails move a little.
     *
     * @param now a number that grows by one in a tick, for the slow waves
     */
    static Stance sits(double now) {
        Stance s = Stance.floating()
                .set("head", .05 * Math.sin(now * .061), .13 * Math.sin(now * .043), .05 * Math.sin(now * .037))
                .set("fan_m", .05 * Math.sin(now * .052), 0, .03 * Math.sin(now * .047));
        for (int side = -1; side <= 1; side += 2) {
            double turn = side * (OPEN + .05 * Math.sin(now * .052 + side)), sin = Math.sin(turn), cos = Math.cos(turn);
            // Turned about where they grow, and not about the joint, which is out among them.
            double x = -side * ROOT_X, y = ROOT_Y;
            String fan = side > 0 ? "fan_r" : "fan_l";
            s.set(fan, .05 * Math.sin(now * .052), 0, turn);
            s.shift(fan, x - (x * cos - y * sin), y - (x * sin + y * cos), 0);
        }
        return s;
    }

    /** She flies; {@code k} of the leap is over. */
    static Stance leaps(double k) {
        return Stance.floating().set("tails", -.35 + .7 * k, .12 * Math.sin(k * 9), 0);
    }

    /**
     * The little one goes, or stands.
     *
     * @param beat how far its legs are, a whole circle for two steps
     * @param fast 0 while it stands, 1 when it trots
     * @param bow how deep it bows, 0 to 1
     */
    static Stance trots(double beat, double fast, double bow, double now) {
        double swing = .62 * fast * Math.sin(beat);
        return Stance.floating()
                .move(0, .8 * fast * Math.abs(Math.sin(beat)) - 1.2 * bow, 0)
                .set("body", .30 * bow, 0, 0)
                .set("head", .55 * bow - .1 * fast, .12 * (1 - fast) * Math.sin(now * .13), 0)
                .set("tail", -.25 - .3 * fast + .35 * bow, .45 * Math.sin(now * (.22 + .3 * fast)), 0)
                .set("legs_a", swing - .30 * bow, 0, 0)
                .set("legs_b", -swing - .30 * bow, 0, 0);
    }

    /** Draws an outline round it, 0 for none. */
    void glows(int color) {
        for (ItemDisplay piece : pieces) GladeRain.outline(piece, color);
    }

    void remove() {
        pieces.forEach(ItemDisplay::remove);
        pieces.clear();
        shape = null;
    }
}
