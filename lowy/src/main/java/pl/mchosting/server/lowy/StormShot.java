package pl.mchosting.server.lowy;

import java.util.List;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * The Storm Crossbow: three bolts of lightning fly side by side with a net of electricity between them. The
 * outer two stick in the ground beside the animal, a storm cloud gathers above it and strikes.
 */
final class StormShot implements ShotShow {

    private static final int PLAIN = 0xffffff;
    private static final int LIGHT = 0x9ee7ff;
    private static final int BLUE = 0x3b6bff;

    /** Blocks between two bolts of the net. */
    private static final double APART = 1.5;

    private static final double BOLT = 1.6;
    private static final int LANDED = 2;
    private static final int STRIKE = 7;

    /** The two smaller flashes after the great one, each into one of the bolts in the ground. */
    private static final int[] AFTER = {11, 13};

    private static final double CLOUD = 4.4;

    private final ShotKit.Dice dice;

    StormShot(ShotKit.Dice dice) {
        this.dice = dice;
    }

    @Override
    public int hitTicks() {
        return 22;
    }

    @Override
    public int blow() {
        return STRIKE;
    }

    /** The charge crackles around the crossbow. */
    @Override
    public void draw(ShotStage stage, Vector3dc hand, Vector3dc ahead, int age, double drawn) {
        if (age == 0) {
            stage.sound("kusza_burzy.naciag", 1, 1);
        }
        for (int i = 0; i < 2 + drawn * 6; i++) {
            Vector3d from = dice.anywhere().mul(.9).add(hand);
            stage.puff(
                    ShotStage.Puff.ELECTRIC_SPARK,
                    from,
                    new Vector3d(hand).sub(from).mul(.2));
        }
        for (int i = 0; i < 2; i++) {
            if (dice.roll() < drawn) {
                Vector3d far = dice.anywhere().mul(.8).add(hand);
                flash(stage, "iskra" + i, hand, far, 4, .1, .22);
            }
        }
    }

    @Override
    public void fly(ShotStage stage, Flight flight) {
        int age = flight.age();
        Vector3d right = ShotKit.right(flight.ahead());
        if (age == 0) {
            stage.sound("kusza_burzy.strzal", 1, 1);
            for (int i = 0; i < 24; i++) {
                stage.puff(
                        ShotStage.Puff.ELECTRIC_SPARK,
                        flight.at(),
                        dice.anywhere().mul(.5).fma(.5, flight.ahead()));
            }
        }
        if (age == 1) {
            stage.sound("kusza_burzy.lot", 1, 1);
        }
        double open = APART * ShotKit.ease((age + 1.0) / 3);
        Vector3d[] bolts = new Vector3d[3];
        for (int i = -1; i <= 1; i++) {
            Vector3d at = new Vector3d(flight.at()).fma(i * open, right).fma(i == 0 ? .7 : 0, flight.ahead());
            bolts[i + 1] = at;
            Quaternionf turn = ShotKit.facing(flight.ahead(), ShotKit.UP).rotateZ((float) (age * .9 + i));
            stage.model("belt" + i, "lowy/strzal/burza_belt", PLAIN, at, turn, ShotKit.cube(BOLT));
            for (int k = 0; k < 7; k++) {
                Vector3d behind = new Vector3d(at).fma(-.8 - k * flight.speed() / 7, flight.ahead());
                stage.dust(behind.add(dice.anywhere().mul(.18)), k % 2 == 0 ? LIGHT : BLUE, i == 0 ? 1.1 : .8);
                if (k % 3 == 0) {
                    stage.puff(
                            ShotStage.Puff.ELECTRIC_SPARK,
                            behind,
                            dice.anywhere().mul(.12));
                }
            }
        }
        Vector3d over = new Vector3d(bolts[1]).add(0, .8, 0);
        for (int i = 0; i < 2; i++) {
            net(stage, "siec" + i, bolts[i], bolts[i + 1], 1);
            net(stage, "siec_tyl" + i, behind(bolts[i], flight), behind(bolts[i + 1], flight), .7);
            net(stage, "siec_luk" + i, bolts[2 * i], over, .6);
        }
    }

    /** Electricity between two flying bolts: it has to keep up with them, so it glides instead of jumping. */
    private void net(ShotStage stage, String key, Vector3dc from, Vector3dc to, double thick) {
        string(stage::model, key, ShotKit.zigzag(from, to, 4, .3, dice), thick);
    }

    private static Vector3d behind(Vector3dc bolt, Flight flight) {
        return new Vector3d(bolt).fma(-.7, flight.ahead());
    }

    @Override
    public void hit(ShotStage stage, Hit hit) {
        int age = hit.age();
        Vector3d middle = hit.middle();
        Vector3d[] rods = rods(hit);
        Vector3d cloud = new Vector3d(hit.feet()).add(0, hit.height() + CLOUD, 0);
        if (age == 0) {
            stage.sound("kusza_burzy.trafienie", 1, 1);
            for (int i = 0; i < 26; i++) {
                stage.puff(
                        ShotStage.Puff.ELECTRIC_SPARK,
                        hit.touch(),
                        dice.anywhere().mul(.7));
            }
        }
        if (age < STRIKE) {
            bolts(stage, hit, rods, middle);
        }
        cloud(stage, cloud, age);
        if (age >= STRIKE) {
            aftermath(stage, hit, age - STRIKE);
        }
        if (age >= STRIKE && age < STRIKE + 3) {
            strike(stage, hit, cloud, age - STRIKE);
        }
        for (int i = 0; i < AFTER.length; i++) {
            int old = age - AFTER[i];
            if (old == 0 || old == 1) {
                flash(stage, "drugi" + i, below(cloud), rods[i], 7, .55, 2.2 - old);
                if (old == 0) {
                    stage.sound("kusza_burzy.iskra", .8, 1 + i * .15);
                    sparks(stage, rods[i], 16, .5);
                }
            }
        }
    }

    /** The outer bolts turn in and stick in the ground on both sides; electricity holds the animal between them. */
    private void bolts(ShotStage stage, Hit hit, Vector3d[] rods, Vector3dc middle) {
        int age = hit.age();
        Vector3d right = ShotKit.right(hit.ahead());
        for (int i = 0; i < 2; i++) {
            double side = i == 0 ? -1 : 1;
            Vector3d from = new Vector3d(hit.touch()).fma(side * APART, right);
            double k = ShotKit.ease((age + 1.0) / LANDED);
            Vector3d into = new Vector3d(right).mul(-side * .45).sub(0, 1, 0).normalize();
            Vector3d ahead = new Vector3d(hit.ahead()).lerp(into, k).normalize();
            Vector3d tip = new Vector3d(from).lerp(new Vector3d(rods[i]).fma(-.45, into), k);
            stage.model(
                    "belt" + (i == 0 ? -1 : 1),
                    "lowy/strzal/burza_belt",
                    PLAIN,
                    tip,
                    ShotKit.facing(ahead, hit.ahead()),
                    ShotKit.cube(BOLT));
            if (age >= LANDED - 1) {
                Vector3d body = new Vector3d(middle).add(0, dice.wobble() * hit.height() * .35, 0);
                flash(stage, "wiezy" + i, tip, body, 4, .35, 1.2);
                flash(stage, "ziemia" + i, rods[i], onFloor(hit, dice.roll() * 7, 1.5 + dice.roll()), 4, .3, .7);
            }
            if (age == LANDED) {
                sparks(stage, rods[i], 12, .4);
            }
        }
    }

    private void cloud(ShotStage stage, Vector3dc at, int age) {
        double grown = ShotKit.ease((age + 1.0) / 6) * (1 - ShotKit.ease((age - 15.0) / 6));
        if (grown < .03) {
            return;
        }
        boolean lit = age == 3 || age == 5 || age == STRIKE || age == STRIKE + 1 || age == AFTER[0] || age == AFTER[1];
        String look = lit ? "lowy/strzal/burza_chmura_blysk" : "lowy/strzal/burza_chmura";
        Quaternionf turn = new Quaternionf().rotationY((float) (age * .05));
        stage.model("chmura", look, PLAIN, at, turn, new Vector3d(3.1, 2.3, 3.1).mul(grown));
        Vector3d low = new Vector3d(at).add(.5, -.45, -.3);
        stage.model(
                "chmura2",
                look,
                PLAIN,
                low,
                new Quaternionf().rotationY((float) (1.9 - age * .07)),
                new Vector3d(2.2, 1.5, 2.2).mul(grown));
        for (int i = 0; i < 8 * grown; i++) {
            Vector3d drop = new Vector3d(at).add(dice.wobble() * 2.2, -1.1, dice.wobble() * 2.2);
            stage.spark(drop, new Vector3d(drop).sub(0, CLOUD, 0), i % 2 == 0 ? LIGHT : BLUE, 7);
        }
        if (age < 8) {
            for (int i = 0; i < 5; i++) {
                double angle = dice.roll() * 2 * Math.PI;
                Vector3d far = new Vector3d(at).add(Math.cos(angle) * 4, dice.wobble() * .8, Math.sin(angle) * 4);
                stage.spark(far, new Vector3d(at).add(dice.anywhere()), i % 2 == 0 ? 0x8f9ab8 : LIGHT, 6);
            }
        }
    }

    private void strike(ShotStage stage, Hit hit, Vector3dc cloud, int since) {
        Vector3d down = new Vector3d(hit.feet()).add(0, .1, 0);
        List<Vector3d> way = ShotKit.zigzag(below(cloud), down, 10, .85, dice);
        double thick = since == 0 ? 3.4 : since == 1 ? 2.4 : 1.1;
        string(stage::flicker, "grom", way, thick);
        for (int i = 0; i < 5; i++) {
            Vector3d from = way.get(2 + i);
            Vector3d to = new Vector3d(from).add(dice.wobble() * 3, -.9 - dice.roll() * 1.3, dice.wobble() * 3);
            flash(stage, "galaz" + i, from, to, 4, .4, thick * .32);
        }
        if (since == 0) {
            stage.sound("kusza_burzy.piorun", 1, 1);
            sparks(stage, hit.middle(), 60, 1.1);
        }
    }

    private void aftermath(ShotStage stage, Hit hit, int since) {
        Vector3d floor = new Vector3d(hit.feet()).add(0, .12, 0);
        Vector3d middle = hit.middle();
        if (since < 4) {
            stage.sign("blysk", ShotKit.fading("legendy/fx/burst", since / 4.0), LIGHT, middle, 5 + since * 1.6);
            stage.sign("rdzen", ShotKit.fading("legendy/fx/glow", since / 4.0), PLAIN, middle, 4 + since * .8);
        }
        double gone = since / 13.0;
        stage.model(
                "swiatlo",
                ShotKit.fading("lowy/strzal/swiatlo", gone),
                LIGHT,
                new Vector3d(hit.feet()).add(0, .08, 0),
                new Quaternionf(),
                ShotKit.flat(13));
        Quaternionf still = new Quaternionf();
        stage.model(
                "szczeliny", ShotKit.fading("legendy/fx/cracks", gone * gone), LIGHT, floor, still, ShotKit.flat(5.6));
        for (int ring = 0; ring < 2; ring++) {
            int old = since - ring * 2;
            if (old >= 0 && old < 7) {
                stage.model(
                        "fala" + ring,
                        ShotKit.fading(ring == 0 ? "legendy/fx/shock" : "legendy/fx/crackle", old / 7.0),
                        ring == 0 ? BLUE : PLAIN,
                        new Vector3d(floor).add(0, .15 + ring * .2, 0),
                        new Quaternionf().rotationY(ring * since),
                        ShotKit.flat(1.5 + 11 * Math.sqrt(old / 7.0)));
            }
        }
        // What is left of the charge runs away along the ground.
        for (int i = 0; i < 6 && since < 9; i++) {
            double angle = i * Math.PI / 3 + since * .13;
            double out = .6 + since * .55;
            flash(
                    stage,
                    "po_ziemi" + i,
                    onFloor(hit, angle, out),
                    onFloor(hit, angle + dice.wobble() * .3, out + 1.7),
                    3,
                    .3,
                    1.1 - since * .08);
        }
    }

    private void sparks(ShotStage stage, Vector3dc at, int count, double wild) {
        for (int i = 0; i < count; i++) {
            stage.puff(
                    ShotStage.Puff.ELECTRIC_SPARK, at, dice.anywhere().mul(wild).add(0, wild * .25, 0));
        }
    }

    private void flash(
            ShotStage stage, String key, Vector3dc from, Vector3dc to, int pieces, double wild, double thick) {
        string(stage::flicker, key, ShotKit.zigzag(from, to, pieces, wild, dice), thick);
    }

    /** Lightning through all the points: a white core in a blue glow. */
    private static void string(Pen pen, String key, List<Vector3d> points, double thick) {
        for (int i = 1; i < points.size(); i++) {
            Vector3d from = points.get(i - 1);
            Vector3d way = new Vector3d(points.get(i)).sub(from);
            double length = way.length();
            if (length < 1e-3) {
                continue;
            }
            Vector3d middle = new Vector3d(from).fma(.5, way);
            Quaternionf turn = ShotKit.facing(way.normalize(), ShotKit.UP);
            Vector3d size = new Vector3d(thick, thick, length + .03 * thick);
            pen.draw(key + i, "lowy/strzal/burza_piorun", PLAIN, middle, turn, size);
        }
    }

    /** Draws one piece of lightning: {@link ShotStage#model} or {@link ShotStage#flicker}. */
    @FunctionalInterface
    private interface Pen {
        void draw(String key, String model, int colour, Vector3dc at, Quaternionfc turn, Vector3dc size);
    }

    /** Where the two outer bolts stick in the ground. */
    private static Vector3d[] rods(Hit hit) {
        double out = Math.max(1.9, hit.width() * .7 + 1.3);
        Vector3d right = ShotKit.right(hit.ahead());
        return new Vector3d[] {
            new Vector3d(hit.feet()).fma(-out, right).add(0, .05, 0),
            new Vector3d(hit.feet()).fma(out, right).add(0, .05, 0)
        };
    }

    private static Vector3d onFloor(Hit hit, double angle, double out) {
        return new Vector3d(hit.feet()).add(Math.cos(angle) * out, .14, Math.sin(angle) * out);
    }

    private static Vector3d below(Vector3dc cloud) {
        return new Vector3d(cloud).sub(0, .9, 0);
    }
}
