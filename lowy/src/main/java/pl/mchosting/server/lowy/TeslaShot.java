package pl.mchosting.server.lowy;

import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * The Storm Shotgun: a cone of ball lightning. The balls jump onto coils that shoot up around the animal, a cage of
 * electricity closes, and all the charge gathers in one ball over it and falls in.
 */
final class TeslaShot implements ShotShow {

    private static final int LIGHT = 0x9fdcff;
    private static final int BLUE = 0x2a5bd7;
    private static final int COPPER = 0xf5a868;
    private static final int WHITE = 0xffffff;
    private static final int PELLETS = 7;
    private static final int COILS = 5;
    private static final int CAGED = 3;
    private static final int CHARGES = 5;
    private static final int STRIKE = 10;
    private static final int END = 26;
    private static final int SINKS = 17;
    /** How high the ball on a coil hangs at size 1. */
    private static final double TOP = 23 / 16.0;

    private static final double COIL = 1.2;

    private final ShotKit.Dice dice;

    TeslaShot(ShotKit.Dice dice) {
        this.dice = dice;
    }

    @Override
    public int hitTicks() {
        return END;
    }

    @Override
    public int blow() {
        return STRIKE;
    }

    @Override
    public View view() {
        return new View(4.6, 1.1, 5.6);
    }

    @Override
    public void fly(ShotStage stage, Flight flight) {
        int age = flight.age();
        if (age == 0) {
            stage.sound("strzelba_burzy.strzal", 1, 1);
            for (int i = 0; i < 26; i++) {
                stage.puff(
                        ShotStage.Puff.ELECTRIC_SPARK,
                        flight.at(),
                        dice.anywhere().mul(.8).fma(.5, flight.ahead()));
            }
        }
        double wide = Math.min(1.35, .35 + age * .3);
        Vector3d[] balls = new Vector3d[PELLETS];
        for (int i = 0; i < PELLETS; i++) {
            balls[i] = pellet(flight, i, wide);
            Quaternionf turn = ShotFx.tumbling(i, age);
            stage.part("kula" + i, "tesla_kula", balls[i], turn, .5 + (i == 0 ? .2 : 0));
        }
        for (int i = 1; i < PELLETS; i++) {
            arc(stage, "luk" + i, balls[i], balls[i % (PELLETS - 1) + 1], 3, .2, .6, true);
            if (i % 2 == age % 2) {
                arc(stage, "szprycha" + i, balls[0], balls[i], 3, .25, .45, true);
            }
        }
        ShotFx.tail(stage, dice, flight, .4, .6, LIGHT, BLUE);
    }

    private static Vector3d pellet(Flight flight, int index, double wide) {
        if (index == 0) {
            return new Vector3d(flight.at()).fma(.4, flight.ahead());
        }
        double angle = flight.age() * .4 + index * 2 * Math.PI / (PELLETS - 1);
        return new Vector3d(flight.at())
                .fma(Math.cos(angle) * wide, ShotKit.right(flight.ahead()))
                .add(0, Math.sin(angle) * wide, 0);
    }

    /** A flash between two places. While the shot flies it has to keep up with it, so it glides. */
    private void arc(
            ShotStage stage,
            String key,
            Vector3dc from,
            Vector3dc to,
            int pieces,
            double wild,
            double thick,
            boolean glides) {
        var points = ShotKit.zigzag(from, to, pieces, wild, dice);
        for (int i = 1; i < points.size(); i++) {
            Vector3d start = points.get(i - 1);
            Vector3d way = new Vector3d(points.get(i)).sub(start);
            double length = way.length();
            if (length < 1e-3) {
                continue;
            }
            Vector3d middle = new Vector3d(start).fma(.5, way);
            Quaternionf turn = ShotKit.facing(way.div(length), ShotKit.UP);
            Vector3d size = new Vector3d(thick, thick, length + .02);
            String piece = ShotFx.OWN + "burza_piorun";
            if (glides) {
                stage.model(key + "_" + i, piece, WHITE, middle, turn, size);
            } else {
                stage.flicker(key + "_" + i, piece, WHITE, middle, turn, size);
            }
        }
    }

    @Override
    public void hit(ShotStage stage, Hit hit) {
        int age = hit.age();
        if (age == 0) {
            stage.sound("strzelba_burzy.kule", 1, 1);
            ShotFx.spray(stage, dice, ShotStage.Puff.ELECTRIC_SPARK, hit.touch(), 30, .9);
        }
        double gone = ShotKit.between(age, SINKS, END);
        ShotFx.light(stage, hit, LIGHT, .25 + .75 * gone, 9);
        Vector3d[] tops = new Vector3d[COILS];
        for (int i = 0; i < COILS; i++) {
            tops[i] = coil(stage, hit, i);
        }
        if (age < STRIKE) {
            balls(stage, hit, tops);
        }
        if (age >= CAGED && age < STRIKE) {
            cage(stage, hit, tops);
        }
        if (age >= STRIKE) {
            burst(stage, hit, tops, age - STRIKE);
        }
    }

    /** One coil shoots out of the ground; returns where its ball sits. */
    private static Vector3d coil(ShotStage stage, Hit hit, int index) {
        int age = hit.age();
        double grown = ShotKit.pop((age + 1 - index * .35) / 3) * (1 - ShotKit.between(age, SINKS, END - 2));
        double size = COIL + .12 * hit.height();
        double angle = index * 2 * Math.PI / COILS; // none of them right before the animal
        Vector3d foot = hit.around(angle, hit.reach(1.35), 0);
        double shake = age >= STRIKE && age < STRIKE + 4 ? .12 * (age % 2 == 0 ? 1 : -1) : 0;
        if (grown > .05) {
            Vector3d at = new Vector3d(foot).add(0, -.02 - 1.2 * (1 - Math.min(1, grown)), 0);
            stage.part(
                    "cewka" + index,
                    "tesla_cewka",
                    at,
                    ShotKit.turned(index).rotateZ((float) shake),
                    size * (.4 + .6 * grown));
        }
        return foot.add(0, TOP * size * Math.min(1.1, grown), 0);
    }

    /** The balls jump from the animal onto the coils; the charge that grows over the animal takes the last two. */
    private void balls(ShotStage stage, Hit hit, Vector3d[] tops) {
        int age = hit.age();
        double jump = ShotKit.ease((age + 1.0) / CAGED);
        for (int i = 0; i < COILS; i++) {
            Vector3d spot = new Vector3d(hit.touch()).lerp(tops[i], jump).add(0, 1.2 * Math.sin(Math.PI * jump), 0);
            double gone = ShotKit.between(age, STRIKE - 3, STRIKE - 1);
            if (gone > 0) {
                spot.lerp(charge(hit), gone);
            }
            stage.part(
                    "kula" + i, "tesla_kula", spot, ShotFx.tumbling(i, age * 1.6), .62 + .08 * Math.sin(age * 2 + i));
        }
        double grown = ShotKit.between(age, CHARGES, STRIKE - 1);
        if (grown > .03) {
            Vector3d at = charge(hit).add(dice.anywhere().mul(.08));
            stage.part("ladunek", "tesla_kula", at, ShotFx.tumbling(9, age * 2), .3 + 1.7 * grown);
            ShotFx.sign(stage, "blask", "burst", LIGHT, at, .3, 1 + 2.6 * grown);
        }
    }

    private static Vector3d charge(Hit hit) {
        double fall = ShotKit.between(hit.age(), STRIKE - 1.5, STRIKE);
        return new Vector3d(hit.feet()).add(0, ShotKit.mix(hit.height() + 1.5, hit.height() * .5, fall), 0);
    }

    /** Electricity from coil to coil, to the animal and up to the charge over it. */
    private void cage(ShotStage stage, Hit hit, Vector3d[] tops) {
        int age = hit.age();
        for (int i = 0; i < COILS; i++) {
            arc(stage, "klatka" + i, tops[i], tops[(i + 1) % COILS], 4, .32, 1.5, false);
            if ((i + age) % 2 == 0) {
                Vector3d body = hit.middle().add(0, dice.wobble() * hit.height() * .4, 0);
                arc(stage, "wiezy" + i, tops[i], body, 4, .4, 1.3, false);
            }
            if (age >= CHARGES) {
                arc(stage, "zbiera" + i, tops[i], charge(hit), 4, .4, 1.1, false);
            }
        }
        stage.puff(
                ShotStage.Puff.ELECTRIC_SPARK,
                tops[age % COILS],
                dice.anywhere().mul(.5));
    }

    private void burst(ShotStage stage, Hit hit, Vector3d[] tops, int since) {
        Vector3d middle = hit.middle();
        Vector3d floor = hit.floor();
        if (since == 0) {
            stage.sound("strzelba_burzy.implozja", 1, 1);
            ShotFx.spray(stage, dice, ShotStage.Puff.ELECTRIC_SPARK, middle, 70, 1.3);
            ShotFx.sparks(stage, dice, middle, 60, 5.6, 9, LIGHT, BLUE, WHITE, COPPER);
        }
        ShotFx.flash(stage, middle, LIGHT, since, 5, 5);
        ShotFx.wave(stage, "fala0", "shock", BLUE, new Vector3d(floor).add(0, .12, 0), since, 7, 13);
        ShotFx.wave(stage, "fala1", "crackle", WHITE, new Vector3d(floor).add(0, .34, 0), since - 1, 8, 13);
        ShotFx.lying(
                stage,
                "szczeliny",
                "cracks",
                LIGHT,
                new Vector3d(floor).add(0, .03, 0),
                .2,
                ShotKit.between(since, 4, 14),
                hit.reach(1.5) * 2);
        for (int i = 0; i < COILS && since < 5; i++) {
            arc(stage, "wybuch" + i, middle, tops[i], 5, .55, 2.2 - since * .4, false);
        }
        // What is left of the charge runs away along the ground.
        for (int i = 0; i < COILS && since < 8; i++) {
            double angle = i * 2 * Math.PI / COILS + since * .15;
            double out = .8 + since * .6;
            arc(
                    stage,
                    "po_ziemi" + i,
                    hit.around(angle, out, .14),
                    hit.around(angle + dice.wobble() * .3, out + 1.6, .14),
                    3,
                    .3,
                    1.1 - since * .1,
                    false);
        }
    }
}
