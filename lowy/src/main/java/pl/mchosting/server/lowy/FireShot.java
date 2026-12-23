package pl.mchosting.server.lowy;

import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * The Flame Bow: a ball of fire. A ring of flames lights up around the animal, rises into a whirl of fire and bursts.
 */
final class FireShot implements ShotShow {

    private static final int ORANGE = 0xff9a2e;
    private static final int YELLOW = 0xffd84a;
    private static final int RED = 0xe8420f;
    private static final int FLAMES = 15;
    private static final int RISES = 4;
    private static final int BURST = 11;
    private static final int END = 28;
    private static final int PUFFS = 10;
    private static final int COALS = 9;

    private final ShotKit.Dice dice;

    FireShot(ShotKit.Dice dice) {
        this.dice = dice;
    }

    @Override
    public int hitTicks() {
        return END;
    }

    @Override
    public int blow() {
        return BURST;
    }

    @Override
    public View view() {
        return new View(4.6, 1, 5.4);
    }

    /** Fire is drawn into the bow and grows into a ball. */
    @Override
    public void draw(ShotStage stage, Vector3dc hand, Vector3dc ahead, int age, double drawn) {
        if (age == 0) {
            stage.sound("luk_plomieni.naciag", 1, 1);
        }
        Quaternionf turn = ShotKit.facing(ahead, ShotKit.UP).rotateZ((float) (age * .5));
        stage.part("kula", "ogien_kula", hand, turn, .1 + drawn * .3);
        for (int i = 0; i < 1 + drawn * 2; i++) {
            Vector3d from = dice.anywhere().mul(1.2).add(hand);
            stage.spark(from, hand, i % 2 == 0 ? ORANGE : YELLOW, 5);
        }
    }

    @Override
    public void fly(ShotStage stage, Flight flight) {
        int age = flight.age();
        if (age == 0) {
            stage.sound("luk_plomieni.strzal", 1, 1);
        }
        Quaternionf turn = ShotKit.facing(flight.ahead(), ShotKit.UP).rotateZ((float) (age * .9));
        stage.part("kula", "ogien_kula", flight.at(), turn, 1.35 + .1 * Math.sin(age * 2));
        // Puffs that fall behind and burn out.
        for (int i = 1; i <= 5; i++) {
            Vector3d spot = new Vector3d(flight.at())
                    .fma(-.75 - i * .62, flight.ahead())
                    .add(ShotKit.noise(i + age, 1) * .4 - .2, ShotKit.noise(i + age, 2) * .4 - .1, 0);
            String look = i < 2 ? "ogien_kleb_1" : i < 4 ? "ogien_kleb_2" : "ogien_kleb_3";
            stage.part("dym" + i, look, spot, ShotFx.tumbling(i, age), .85 - i * .13);
        }
        ShotFx.tail(stage, dice, flight, .5, .4, YELLOW, ORANGE, RED);
    }

    @Override
    public void hit(ShotStage stage, Hit hit) {
        int age = hit.age();
        if (age == 0) {
            stage.sound("luk_plomieni.wir", 1, 1);
            ShotFx.sparks(stage, dice, hit.touch(), 26, 2.6, 7, YELLOW, ORANGE, RED);
        }
        double ground = ShotKit.between(age, BURST + 7, END);
        ShotFx.light(stage, hit, ORANGE, .2 + .8 * ground, 8 + 3 * ShotKit.ease(age / 8.0));
        ShotFx.lying(
                stage,
                "zar",
                age < BURST ? "swirl" : "lava",
                age < BURST ? YELLOW : ORANGE,
                hit.floor(),
                -age * (age < BURST ? .5 : 0),
                ground,
                hit.reach(1.2) * 2 * ShotKit.ease((age + 1) / 4.0));
        if (age < BURST) {
            whirl(stage, hit);
        } else {
            burst(stage, hit, age - BURST);
        }
    }

    /** The flames light up one after another around the animal, then climb and turn faster and faster. */
    private void whirl(ShotStage stage, Hit hit) {
        int age = hit.age();
        double rise = ShotKit.between(age, RISES, BURST - 1);
        double angle = age * .3 + age * age * .045;
        double top = hit.height() + 2.4;
        for (int i = 0; i < FLAMES; i++) {
            double lit = ShotKit.pop((age + 1.5 - i * .2) / 2.5);
            if (lit < .05) {
                continue;
            }
            double level = (i * 7 % FLAMES) / (double) FLAMES;
            double high = level * top * rise;
            double out = hit.reach(.8) * (1 + .35 * rise * (level * 1.5 - .75));
            Vector3d spot = hit.around(angle + i * 2 * Math.PI / FLAMES + high * .55, out, high);
            String look = "ogien_jezyk_" + (char) ('a' + (age / 2 + i) % 3);
            double size = (1.05 + .35 * ShotKit.noise(i, 1)) * lit * (1 - .25 * rise * level);
            Quaternionf lean = ShotKit.turned(angle + i).rotateX((float) (.35 * rise));
            stage.part("jezyk" + i, look, spot, lean, size);
            if (i % 3 == 0) {
                stage.spark(spot, new Vector3d(spot).add(dice.wobble() * .5, 1.1, dice.wobble() * .5), ORANGE, 8);
            }
        }
        if (age > RISES) {
            stage.puff(ShotStage.Puff.SMOKE, hit.around(dice.roll() * 7, .8, top * rise), new Vector3d(0, .12, 0));
        }
    }

    private void burst(ShotStage stage, Hit hit, int since) {
        Vector3d middle = hit.middle();
        Vector3d floor = hit.floor();
        if (since == 0) {
            stage.sound("luk_plomieni.wybuch", 1, 1);
            ShotFx.sparks(stage, dice, middle, 80, 6, 11, YELLOW, ORANGE, RED);
            ShotFx.skirt(stage, dice, ShotStage.Puff.FLAME, floor, 28, .34);
            stage.crumbs(ShotStage.Crumb.COAL, floor, 20, hit.reach(.8) * 2);
        }
        ShotFx.flash(stage, middle, YELLOW, since, 4, 4.4);
        ShotFx.wave(stage, "fala0", "shock", ORANGE, new Vector3d(floor).add(0, .12, 0), since, 7, 13);
        ShotFx.wave(stage, "fala1", "ring", YELLOW, new Vector3d(floor).add(0, .34, 0), since - 2, 7, 13);
        for (int i = 0; i < PUFFS; i++) {
            ShotFx.puff(stage, hit, i, since);
        }
        coals(stage, hit, since);
        embers(stage, hit, since);
    }

    /** Glowing coals are thrown out and die on the ground. */
    private static void coals(ShotStage stage, Hit hit, int since) {
        for (int i = 0; i < COALS && since < END - BURST; i++) {
            double floor = hit.feet().y() + .14;
            Vector3d spot = ShotFx.thrown(hit.middle(), i, since * .85, .3, .42, floor);
            double left = 1 - ShotKit.between(since, 10, END - BURST);
            stage.part(
                    "wegiel" + i,
                    "ogien_wegiel",
                    spot,
                    ShotFx.tumbling(i, spot.y <= floor ? 9 : since),
                    (.5 + .4 * ShotKit.noise(i, 9)) * left);
        }
    }

    /** Small flames burn on for a while where the ring was. */
    private void embers(ShotStage stage, Hit hit, int since) {
        double left = 1 - ShotKit.between(since, 8, END - BURST);
        for (int i = 0; i < 6 && left > .05; i++) {
            Vector3d spot = hit.around(i * 1.1 + .4, hit.reach(.9) + ShotKit.noise(i, 5), 0);
            stage.part(
                    "ogien" + i,
                    (since / 2 + i) % 2 == 0 ? "ogien_jezyk_d" : "ogien_jezyk_a",
                    spot,
                    ShotKit.turned(i),
                    .75 * left);
        }
        if (since > 2 && since < 12) {
            Vector3d from = hit.around(dice.roll() * 7, dice.roll() * 1.6, .3);
            stage.spark(from, new Vector3d(from).add(dice.wobble(), 2.6, dice.wobble()), ORANGE, 14);
        }
    }
}
