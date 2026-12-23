package pl.mchosting.server.lowy;

import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * The Cosmic Sniper Rifle: a slug on a rail of light. It marks the animal, a satellite overhead aims at the mark with
 * thin beams, and its cannon fires a pillar of light from orbit.
 */
final class OrbitShot implements ShotShow {

    private static final int CYAN = 0x8ad8ff;
    private static final int VIOLET = 0xb45cff;
    private static final int WHITE = 0xffffff;
    private static final int AIMS = 4;
    private static final int MERGED = 7;
    private static final int STRIKE = 9;
    /** Ticks the great beam stands, and the ticks it needs to become thin. */
    private static final int STANDS = 5;

    private static final int THINS = 5;
    private static final int END = 26;
    private static final int HOOPS = 4;

    private final ShotKit.Dice dice;

    OrbitShot(ShotKit.Dice dice) {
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
        return new View(4.6, 1, 6.6);
    }

    @Override
    public void fly(ShotStage stage, Flight flight) {
        int age = flight.age();
        if (age == 0) {
            stage.sound("snajperka.strzal", 1, 1);
        }
        Quaternionf turn = ShotKit.facing(flight.ahead(), ShotKit.UP).rotateZ((float) (age * .8));
        stage.part("pocisk", "kosmos_pocisk", flight.at(), turn, 1.4);
        double length = Math.min(14, .5 + flight.from().distance(flight.at()));
        Vector3d end = new Vector3d(flight.at()).fma(-length, flight.ahead());
        ShotFx.beam(stage, "szyna", CYAN, flight.at(), end, 0, .55);
        ShotFx.beam(stage, "szyna2", VIOLET, flight.at(), end, .3, 1);
        for (int i = 0; i < HOOPS; i++) {
            double back = 1 + i * 1.7;
            if (back > length) {
                break;
            }
            Vector3d spot = new Vector3d(flight.at()).fma(-back, flight.ahead());
            Quaternionf hoop = ShotKit.standing(flight.ahead()).rotateY((float) (age * .4 + i));
            stage.part("obrecz" + i, "kosmos_pierscien", spot, hoop, .55 + i * .28);
        }
        ShotFx.tail(stage, dice, flight, .35, .3, CYAN, VIOLET, WHITE);
    }

    /** The cannon hangs behind the animal, high enough to stand in the sky and low enough to be seen. */
    private static Vector3d cannon(Hit hit) {
        double in = ShotKit.ease((hit.age() + 1) / 4.0);
        double out = ShotKit.between(hit.age(), END - 7, END);
        return hit.around(.12, hit.reach(1.2), hit.height() + 4.1 + 4 * (1 - in) + 5 * out * out);
    }

    @Override
    public void hit(ShotStage stage, Hit hit) {
        int age = hit.age();
        if (age == 0) {
            stage.sound("snajperka.namiar", 1, 1);
            ShotFx.sparks(stage, dice, hit.touch(), 26, 2.6, 7, CYAN, VIOLET, WHITE);
        }
        Vector3d cannon = cannon(hit);
        Vector3d mark = new Vector3d(hit.feet()).add(0, .1, 0);
        satellite(stage, hit, cannon, mark);
        if (age < STRIKE) {
            aim(stage, hit, cannon, mark);
        } else {
            strike(stage, hit, cannon, mark, age - STRIKE);
        }
    }

    private static void satellite(ShotStage stage, Hit hit, Vector3dc cannon, Vector3dc mark) {
        int age = hit.age();
        double left = ShotKit.ease((age + 1) / 3.0) * (1 - ShotKit.between(age, END - 3, END));
        if (left < .05) {
            return;
        }
        // The cannon is the lower end of the model, so its upper end looks away from the mark.
        Vector3d up = new Vector3d(cannon).sub(mark).normalize();
        double kick = age >= STRIKE && age < STRIKE + STANDS ? .12 * (age % 2 == 0 ? 1 : -1) : 0;
        Quaternionf turn = ShotKit.standing(up).rotateY((float) (.35 + age * .03 + kick * .3));
        Vector3d at = new Vector3d(cannon).fma(1 + kick, up);
        stage.part("satelita", "kosmos_satelita", at, turn, 1.35 * left);
    }

    /** Four thin beams run together on the mark while a sight turns around it. */
    private void aim(ShotStage stage, Hit hit, Vector3dc cannon, Vector3dc mark) {
        int age = hit.age();
        double close = ShotKit.ease((age + 1.0) / MERGED);
        double wide = hit.reach(2.2) * (1 - close);
        for (int i = 0; i < AIMS; i++) {
            Vector3d spot = hit.around(i * Math.PI / 2 + age * .22, wide, .1);
            String nic = ShotFx.OWN + "kosmos_namiar";
            ShotFx.stretch(stage, "namiar" + i, nic, WHITE, cannon, spot, 1);
            ShotFx.sign(stage, "punkt" + i, "flare", VIOLET, new Vector3d(spot).add(0, .1, 0), .2, .9);
        }
        ShotFx.lying(
                stage, "krag", "circle", CYAN, hit.floor(), age * .25, .15, hit.reach(.9) * 2 * (1.9 - .9 * close));
        ShotFx.light(stage, hit, VIOLET, .7 - .5 * close, 5 + 3 * close);
        ShotFx.sign(stage, "ladunek", "burst", CYAN, cannon, .1, .5 + 2.6 * close * close);
        for (int i = 0; i < 4; i++) {
            Vector3d from = dice.anywhere().mul(3.4).add(cannon);
            stage.spark(from, cannon, i % 2 == 0 ? CYAN : VIOLET, 5);
        }
    }

    private void strike(ShotStage stage, Hit hit, Vector3dc cannon, Vector3dc mark, int since) {
        Vector3d floor = hit.floor();
        Vector3d middle = hit.middle();
        if (since == 0) {
            stage.sound("snajperka.orbita", 1, 1);
            ShotFx.sparks(stage, dice, middle, 90, 6.4, 11, CYAN, VIOLET, WHITE);
            ShotFx.skirt(stage, dice, ShotStage.Puff.CLOUD, floor, 26, .42);
            stage.crumbs(ShotStage.Crumb.EARTH, floor, 24, hit.reach(.8) * 2);
        }
        double thin = 1 - ShotKit.between(since, STANDS, STANDS + THINS);
        if (thin > .04) {
            double wide = (since % 2 == 0 ? 2.5 : 2.05) * thin;
            ShotFx.stretch(stage, "slup", ShotFx.OWN + "kosmos_promien", WHITE, cannon, mark, wide);
            for (int i = 0; i < HOOPS; i++) {
                double down = ((since * .34 + i / (double) HOOPS) % 1 + 1) % 1;
                Vector3d spot = new Vector3d(cannon).lerp(mark, down);
                Quaternionf hoop =
                        ShotKit.standing(new Vector3d(mark).sub(cannon).normalize());
                stage.part("obrecz" + i, "kosmos_pierscien", spot, hoop, (1.6 + down * .8) * thin);
            }
            ShotFx.sign(stage, "ladunek", "burst", CYAN, cannon, .1, 2.2 * thin);
        }
        ShotFx.flash(stage, middle, CYAN, since, 5, 5);
        double gone = ShotKit.between(since, STANDS, END - STRIKE);
        ShotFx.light(stage, hit, CYAN, gone, 12);
        ShotFx.lying(
                stage,
                "szczeliny",
                "lava_core",
                VIOLET,
                new Vector3d(floor).add(0, .03, 0),
                .3,
                gone,
                hit.reach(1.5) * 2);
        ShotFx.wave(stage, "fala0", "shock", CYAN, new Vector3d(floor).add(0, .12, 0), since, 7, 15);
        ShotFx.wave(stage, "fala1", "ring", VIOLET, new Vector3d(floor).add(0, .34, 0), since - 2, 7, 15);
        ShotFx.wave(stage, "fala2", "crackle", WHITE, new Vector3d(floor).add(0, .5, 0), since - 4, 7, 13);
        if (since < 12) {
            for (int i = 0; i < 3; i++) {
                Vector3d spot = hit.around(dice.roll() * 7, dice.roll() * 1.6, .2);
                stage.spark(spot, new Vector3d(spot).add(0, 3 + dice.roll() * 2, 0), i == 0 ? VIOLET : CYAN, 12);
            }
        }
    }
}
