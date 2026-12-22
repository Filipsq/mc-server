package pl.mchosting.server.lowy;

import java.util.List;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import pl.mchosting.server.lowy.ShotKit.Dice;
import pl.mchosting.server.lowy.ShotShow.Hit;

/** What many attacks have in common: a flash, light on the ground, rings that run out and things thrown around. */
final class ShotFx {

    static final int WHITE = 0xffffff;

    /** Where the models made for the attacks are in the pack. */
    static final String OWN = "lowy/strzal/";

    /** How fast thrown pieces fall: this many blocks times the square of the ticks. */
    private static final double FALL = .045;

    /** Ticks between two looks of a puff of fire. */
    private static final int PUFF_LOOK = 2;

    /** Lights in the tail of a flying shot. */
    private static final int TAIL = 8;

    private ShotFx() {}

    /** A burst of light that opens and fades in {@code ticks}. */
    static void flash(ShotStage stage, Vector3dc at, int colour, int since, int ticks, double size) {
        if (since < 0 || since >= ticks) {
            return;
        }
        double gone = (double) since / ticks;
        stage.sign("blysk", ShotKit.fading("legendy/fx/burst", gone), colour, at, size * (1 + gone * 1.7));
        stage.sign("rdzen", ShotKit.fading("legendy/fx/glow", gone), WHITE, at, size * (.8 + gone * .9));
    }

    /** Coloured light on the ground under the animal: full at {@code gone} 0, dark at 1. */
    static void light(ShotStage stage, Hit hit, int colour, double gone, double size) {
        if (gone >= 1) {
            return;
        }
        Vector3d low = new Vector3d(hit.feet()).add(0, .08, 0);
        stage.model(
                "swiatlo", ShotKit.fading(OWN + "swiatlo", gone), colour, low, new Quaternionf(), ShotKit.flat(size));
    }

    /** A ring on the ground that runs out to {@code size} blocks in {@code ticks}. */
    static void wave(
            ShotStage stage, String key, String picture, int colour, Vector3dc at, int since, int ticks, double size) {
        if (since < 0 || since >= ticks) {
            return;
        }
        double way = (double) since / ticks;
        stage.model(
                key,
                ShotKit.fading("legendy/fx/" + picture, way),
                colour,
                at,
                new Quaternionf().rotationY((float) (since * .3)),
                ShotKit.flat(1.6 + (size - 1.6) * Math.sqrt((since + 1.0) / ticks)));
    }

    /** A picture lying on the ground, turned by {@code turn} radians. */
    static void lying(
            ShotStage stage,
            String key,
            String picture,
            int colour,
            Vector3dc at,
            double turn,
            double gone,
            double size) {
        if (gone >= 1 || size <= 0) {
            return;
        }
        stage.model(
                key,
                ShotKit.fading("legendy/fx/" + picture, gone),
                colour,
                at,
                new Quaternionf().rotationY((float) turn),
                ShotKit.flat(size));
    }

    /** Coloured sparks that fly out of a place to all sides, a little more up than down. */
    static void sparks(ShotStage stage, Dice dice, Vector3dc from, int count, double reach, int ticks, int... colours) {
        for (int i = 0; i < count; i++) {
            Vector3d to = dice.anywhere().mul(reach * (.5 + dice.roll())).add(0, reach * .16, 0);
            stage.spark(from, to.add(from), colours[i % colours.length], ticks / 2 + (int) (dice.roll() * ticks));
        }
    }

    /** Minecraft's particles thrown out of a place to all sides. */
    static void spray(ShotStage stage, Dice dice, ShotStage.Puff puff, Vector3dc at, int count, double speed) {
        for (int i = 0; i < count; i++) {
            stage.puff(puff, at, dice.anywhere().mul(speed).add(0, speed * .15, 0));
        }
    }

    /** Minecraft's particles that run out along the ground in a ring. */
    static void skirt(ShotStage stage, Dice dice, ShotStage.Puff puff, Vector3dc at, int count, double speed) {
        for (int i = 0; i < count; i++) {
            double angle = i * 2 * Math.PI / count + dice.wobble() * .1;
            double fast = speed * (.6 + dice.roll() * .6);
            stage.puff(puff, at, new Vector3d(Math.cos(angle) * fast, .03, Math.sin(angle) * fast));
        }
    }

    /**
     * Where piece {@code index} thrown out of {@code from} is after {@code since} ticks: it flies out {@code out} blocks
     * a tick, up {@code up}, falls and stays on the ground at {@code floor}. A shot from below an animal may touch it
     * under its floor, and then the piece starts from there.
     */
    static Vector3d thrown(Vector3dc from, int index, double since, double out, double up, double floor) {
        double angle = index * 2.399963 + ShotKit.noise(index, 1);
        double wide = out * (.55 + .7 * ShotKit.noise(index, 2));
        double high = up * (.6 + .7 * ShotKit.noise(index, 3));
        double start = Math.max(from.y(), floor);
        double y = start + high * since - FALL * since * since;
        double landed = y >= floor ? since : (high + Math.sqrt(high * high + 4 * FALL * (start - floor))) / (2 * FALL);
        return new Vector3d(
                from.x() + Math.cos(angle) * wide * landed,
                Math.max(floor, y),
                from.z() + Math.sin(angle) * wide * landed);
    }

    /** The turn of a thrown piece: each spins its own way. */
    static Quaternionf tumbling(int index, double since) {
        return new Quaternionf()
                .rotationXYZ(
                        (float) (ShotKit.noise(index, 4) * 6 + since * (.3 + .5 * ShotKit.noise(index, 5))),
                        (float) (ShotKit.noise(index, 6) * 6 + since * .35),
                        (float) (ShotKit.noise(index, 7) * 6 + since * (.2 + .4 * ShotKit.noise(index, 8))));
    }

    /** Puff {@code index} of a burst of fire: it flies out, cools from white to red and is smoke in the end. */
    static void puff(ShotStage stage, ShotShow.Hit hit, int index, int since) {
        int look = since / PUFF_LOOK;
        // Only every other puff turns to smoke, or the animal would be behind a wall of it.
        if (look > (index % 2 == 0 ? 4 : 3)) {
            return;
        }
        double way = 1 - Math.exp(-(since + 1) * .42);
        double angle = index * 2.399963;
        double up = -.1 + 1.15 * ShotKit.noise(index, 1);
        double far = (hit.width() * .5 + 1.8 + .7 * ShotKit.noise(index, 2)) * way;
        Vector3d spot = hit.middle()
                .add(
                        Math.cos(angle) * far * Math.cos(up),
                        Math.sin(up) * far + (look == 4 ? (since - 8) * .16 : 0),
                        Math.sin(angle) * far * Math.cos(up));
        double size = (.85 + .45 * ShotKit.noise(index, 3)) * (since < 4 ? .6 + since * .16 : 1.24 - (since - 4) * .17);
        if (size > .05) {
            String model = look == 0 ? "ogien_kleb" : "ogien_kleb_" + look;
            stage.part("kleb" + index, model, spot, tumbling(index, since * .4), size);
        }
    }

    /** A model one block long, stretched from one place to another and {@code thick} times as thick. */
    static void stretch(
            ShotStage stage, String key, String model, int colour, Vector3dc from, Vector3dc to, double thick) {
        Vector3d way = new Vector3d(to).sub(from);
        double length = way.length();
        if (length < 1e-3) {
            return;
        }
        Vector3d middle = new Vector3d(from).fma(.5, way);
        stage.model(
                key,
                model,
                colour,
                middle,
                ShotKit.facing(way.div(length), ShotKit.UP),
                new Vector3d(thick, thick, length));
    }

    /** The same through many points, one after another. */
    static void line(ShotStage stage, String key, String model, int colour, List<Vector3d> points, double thick) {
        for (int i = 1; i < points.size(); i++) {
            stretch(stage, key + i, model, colour, points.get(i - 1), points.get(i), thick);
        }
    }

    /** One of the attack's own models, a block long, stretched through many points: a rope, a root, a tentacle. */
    static void rope(ShotStage stage, String key, String model, List<Vector3d> points, double thick) {
        line(stage, key, OWN + model, WHITE, points, thick);
    }

    /** A picture of the Legends turned to the hunter, fading from {@code gone} 0 to 1. */
    static void sign(ShotStage stage, String key, String picture, int colour, Vector3dc at, double gone, double size) {
        if (gone < 1 && size > 0) {
            stage.sign(key, ShotKit.fading("legendy/fx/" + picture, gone), colour, at, size);
        }
    }

    /** A beam of coloured light from one place to another, fading from {@code gone} 0 to 1. */
    static void beam(ShotStage stage, String key, int colour, Vector3dc from, Vector3dc to, double gone, double thick) {
        ray(stage, key, "beam", colour, from, to, gone, thick);
    }

    /** The same with a picture of the Legends that starts in the middle of its model and reaches a block ahead. */
    static void ray(
            ShotStage stage,
            String key,
            String picture,
            int colour,
            Vector3dc from,
            Vector3dc to,
            double gone,
            double thick) {
        Vector3d way = new Vector3d(to).sub(from);
        double length = way.length();
        if (gone >= 1 || thick <= 0 || length < 1e-3) {
            return;
        }
        Quaternionf turn = ShotKit.facing(way.div(length), ShotKit.UP);
        String model = ShotKit.fading("legendy/fx/" + picture, gone);
        stage.model(key, model, colour, from, turn, new Vector3d(thick, thick, length));
    }

    /**
     * The glowing tail of a flying shot. It is made of models, so that nothing of it hangs before the hunter's eyes
     * once the shot has hit; a few sparks fall out of it.
     */
    static void tail(ShotStage stage, Dice dice, ShotShow.Flight flight, double size, double loose, int... colours) {
        if (flight.age() == 0) {
            return; // it would reach into the hunter's eyes
        }
        Vector3d right = ShotKit.right(flight.ahead());
        for (int i = 0; i < TAIL; i++) {
            double back = .8 + i * .5;
            double wide = loose * (.4 + i * .2);
            Vector3d spot = new Vector3d(flight.at())
                    .fma(-back, flight.ahead())
                    .fma(dice.wobble() * wide, right)
                    .add(0, dice.wobble() * wide, 0);
            stage.sign("ogon" + i, "legendy/fx/mote", colours[i % colours.length], spot, size * (1 - .7 * i / TAIL));
        }
        for (int i = 0; i < 2; i++) {
            Vector3d spot = new Vector3d(flight.at()).fma(-dice.roll(), flight.ahead());
            Vector3d to = new Vector3d(spot).add(dice.anywhere().mul(loose * 3 + .6));
            stage.spark(spot, to, colours[i % colours.length], 3);
        }
    }
}
