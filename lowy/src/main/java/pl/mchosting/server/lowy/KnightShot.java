package pl.mchosting.server.lowy;

import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * The Guardian's Crossbow: a lance of light with two shields at its side. Four knights' shields fall around the animal,
 * close in with a clang, and a great sword of light comes down from the sky.
 */
final class KnightShot implements ShotShow {

    private static final int BLUE = 0x6a7bff;
    private static final int PALE = 0xe0e4ff;
    private static final int BEAM = 0xaebcff;
    private static final int GOLD = 0xffd97a;
    private static final int SHIELDS = 4;
    /** Ticks a shield falls, and the tick when all of them close in. */
    private static final int FALL = 2;

    private static final int CLOSE = 8;
    private static final int STRIKE = 10;
    private static final int END = 26;
    private static final int GONE = 19;
    /** The sword is this long from its point to the end of its handle at size 1. */
    private static final double POINT = 24 / 16.0;

    private static final double SWORD = 2.3;

    private final ShotKit.Dice dice;

    KnightShot(ShotKit.Dice dice) {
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
        return new View(4.4, 1, 5.4);
    }

    /** Light runs into the crossbow. */
    @Override
    public void draw(ShotStage stage, Vector3dc hand, Vector3dc ahead, int age, double drawn) {
        if (age == 0) {
            stage.sound("kusza_straznika.naciag", 1, 1);
        }
        Vector3d right = ShotKit.right(ahead);
        for (int side = -1; side <= 1; side += 2) {
            Vector3d spot = new Vector3d(hand).fma(side * (1.1 - drawn * .55), right);
            stage.part("tarcza" + side, "straz_tarcza", spot, ShotKit.facing(ahead, ShotKit.UP), .1 + drawn * .2);
        }
        Vector3d from = dice.anywhere().mul(1.3).add(hand);
        stage.spark(from, hand, dice.roll() < .4 ? GOLD : PALE, 6);
    }

    @Override
    public void fly(ShotStage stage, Flight flight) {
        int age = flight.age();
        if (age == 0) {
            stage.sound("kusza_straznika.strzal", 1, 1);
        }
        Quaternionf turn = ShotKit.facing(flight.ahead(), ShotKit.UP).rotateZ((float) (age * .35));
        stage.part("lanca", "straz_lanca", flight.at(), turn, 1.7);
        for (int side = 0; side < 2; side++) {
            Vector3d out = turn.transform(new Vector3d(side == 0 ? -.95 : .95, 0, 0));
            Vector3d spot = new Vector3d(flight.at()).add(out).fma(-.5, flight.ahead());
            Quaternionf guard = ShotKit.facing(flight.ahead(), ShotKit.UP)
                    .rotateZ((float) (age * .35))
                    .rotateY(side == 0 ? -.5f : .5f);
            stage.part("tarcza" + side, "straz_tarcza", spot, guard, .55 * ShotKit.ease((age + 1) / 3.0));
        }
        ShotFx.tail(stage, dice, flight, .45, .25, PALE, BLUE, GOLD);
    }

    @Override
    public void hit(ShotStage stage, Hit hit) {
        int age = hit.age();
        if (age == 0) {
            ShotFx.sparks(stage, dice, hit.touch(), 20, 2.2, 6, PALE, GOLD);
        }
        for (int i = 0; i < SHIELDS; i++) {
            shield(stage, hit, i);
        }
        Vector3d floor = hit.floor();
        ShotFx.light(stage, hit, BLUE, .5 + .5 * ShotKit.between(age, GONE, END), 7);
        ShotFx.lying(
                stage,
                "krag",
                "circle",
                PALE,
                floor,
                -age * .06,
                ShotKit.between(age, STRIKE + 2, GONE),
                hit.reach(1.5) * 2 * ShotKit.ease((age - 3) / 5.0));
        sword(stage, hit);
        if (age >= STRIKE) {
            strike(stage, hit, age - STRIKE);
        }
    }

    /** One shield: it falls, stands guard, slams against the animal and is thrown off by the sword. */
    private void shield(ShotStage stage, Hit hit, int index) {
        int age = hit.age();
        double angle = Math.PI / 4 + index * Math.PI / 2;
        double size = Math.max(1.05, hit.height() * .75);
        double stands = size * 10.5 / 16;
        double far = hit.reach(1.25);
        double near = hit.reach(.12);
        int start = index;
        if (age < start) {
            return;
        }
        if (age < STRIKE) {
            double fall = Math.max(0, 1 - (age - start + 1.0) / FALL);
            double in = Math.pow(ShotKit.ease((age - CLOSE + 2) / 2.0), 2);
            double back = ShotKit.hop(age - CLOSE + 3, .3, 2);
            Vector3d spot = hit.around(angle, ShotKit.mix(far, near, in) + back, stands + fall * fall * 5);
            Vector3d out = hit.around(angle, 1, 0).sub(hit.around(angle, 0, 0)).normalize();
            stage.part("tarcza" + index, "straz_tarcza", spot, ShotKit.facing(out, ShotKit.UP), size);
            if (age == start + FALL - 1) {
                stage.sound("kusza_straznika.tarcza", .8, .92 + index * .06);
                ShotFx.skirt(stage, dice, ShotStage.Puff.CLOUD, hit.around(angle, far, .1), 8, .12);
                stage.crumbs(ShotStage.Crumb.STONE, hit.around(angle, far, .15), 6, .7);
            }
            if (age == CLOSE) {
                ShotFx.sparks(stage, dice, spot, 9, 1.4, 5, GOLD, ShotFx.WHITE);
            }
            return;
        }
        int since = age - STRIKE;
        double left = 1 - ShotKit.between(since, 5, 11);
        if (left <= .03) {
            return;
        }
        double flown = since * .8;
        double high = Math.max(size * .2, stands + .34 * flown - .035 * flown * flown);
        Vector3d spot = hit.around(angle + .05 * since, near + .33 * flown, high);
        Quaternionf turn = ShotKit.turned(angle + since * .5).rotateX((float) (-since * .45));
        stage.part("tarcza" + index, "straz_tarcza", spot, turn, size * left);
    }

    /** The great sword: it lights up above the animal, falls behind it and stays in the ground for a while. */
    private void sword(ShotStage stage, Hit hit) {
        int age = hit.age();
        int start = 5;
        if (age < start) {
            return;
        }
        Vector3d foot = hit.around(0, hit.reach(.25), 0);
        double above = hit.height() + 2.6;
        double down = Math.pow(ShotKit.ease((age - STRIKE + 2) / 2.0), 2);
        double shake = age > STRIKE ? Math.sin(age * 2.9) * .05 * Math.exp((STRIKE - age) * .5) : 0;
        Vector3d ahead = new Vector3d(shake, -1, 0).normalize();
        double grown = ShotKit.pop((age - start + 1) / 4.0);
        double gone = ShotKit.between(age, GONE, END);
        // The point goes a little into the ground.
        double high = ShotKit.mix(above, -.45, down) + POINT * SWORD;
        Vector3d at = new Vector3d(foot).add(0, high, 0);
        Quaternionf turn = ShotKit.facing(ahead, hit.ahead());
        Vector3d size = new Vector3d(1 - gone, 1 - gone, 1 + gone * .6).mul(SWORD * grown);
        if (gone < .97) {
            stage.model("miecz", ShotFx.OWN + "straz_miecz", ShotFx.WHITE, at, turn, size);
        }
        ShotFx.sign(stage, "aura", "glow", BLUE, at, .3 + .7 * gone, 3.4 * grown);
        if (age < STRIKE - 1) {
            for (int i = 0; i < 4; i++) {
                Vector3d from = dice.anywhere().mul(4).add(at);
                stage.spark(from, at, i % 2 == 0 ? PALE : GOLD, 6);
            }
        }
    }

    private void strike(ShotStage stage, Hit hit, int since) {
        Vector3d floor = hit.floor();
        if (since == 0) {
            stage.sound("kusza_straznika.miecz", 1, 1);
            ShotFx.sparks(stage, dice, hit.middle(), 70, 5.4, 10, PALE, GOLD, BLUE, ShotFx.WHITE);
            ShotFx.skirt(stage, dice, ShotStage.Puff.CLOUD, floor, 26, .4);
            stage.crumbs(ShotStage.Crumb.STONE, floor, 26, hit.reach(.8) * 2);
        }
        ShotFx.flash(stage, hit.middle(), PALE, since, 4, 4);
        Vector3d sky = new Vector3d(hit.around(0, hit.reach(.25), 9));
        ShotFx.beam(stage, "slup", BEAM, new Vector3d(sky).sub(0, 9, 0), sky, since / 7.0, 3 - since * .3);
        ShotFx.wave(stage, "fala0", "shock", BLUE, new Vector3d(floor).add(0, .12, 0), since, 7, 13);
        ShotFx.wave(stage, "fala1", "ring", GOLD, new Vector3d(floor).add(0, .34, 0), since - 2, 7, 13);
        ShotFx.lying(
                stage,
                "szczeliny",
                "cracks",
                PALE,
                new Vector3d(floor).add(0, .03, 0),
                .4,
                ShotKit.between(since, 5, 14),
                hit.reach(1.6) * 2);
        if (since > 9) {
            Vector3d foot = hit.around(0, hit.reach(.25), dice.roll() * 3);
            stage.spark(foot, new Vector3d(foot).add(0, 2, 0), since % 2 == 0 ? PALE : GOLD, 10);
        }
    }
}
