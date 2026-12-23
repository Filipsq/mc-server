package pl.mchosting.server.lowy;

import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * The Soul Bow: the skull of a ghost with three spirits behind it. Four ghostly hands reach out of wells around the
 * animal and close over it, and the freed souls fly up with the laughing skull.
 */
final class SoulShot implements ShotShow {

    private static final int CYAN = 0x7ff6ff;
    private static final int PALE = 0xdcfdff;
    private static final int DEEP = 0x2fb3cf;
    private static final int HANDS = 4;
    private static final int SPIRITS = 3;
    private static final int GRAB = 10;
    private static final int BACK = 18;
    private static final int END = 28;
    /** The hand stands this high on its well at size 1, from the wrist to the root of the fingers. */
    private static final double PALM = 9 / 16.0;

    private final ShotKit.Dice dice;

    SoulShot(ShotKit.Dice dice) {
        this.dice = dice;
    }

    @Override
    public int hitTicks() {
        return END;
    }

    @Override
    public int blow() {
        return GRAB;
    }

    @Override
    public View view() {
        return new View(4.4, 1, 5.2);
    }

    /** Souls gather around the bow. */
    @Override
    public void draw(ShotStage stage, Vector3dc hand, Vector3dc ahead, int age, double drawn) {
        if (age == 0) {
            stage.sound("luk_dusz.naciag", 1, 1);
        }
        Vector3d right = ShotKit.right(ahead);
        for (int i = 0; i < 2; i++) {
            double angle = age * .4 + i * Math.PI;
            double wide = 1 - drawn * .55;
            Vector3d spot =
                    new Vector3d(hand).fma(Math.cos(angle) * wide, right).add(0, Math.sin(angle) * wide * .6, 0);
            stage.part("duch" + i, "dusza_duch", spot, ShotKit.facing(ahead, ShotKit.UP), .1 + drawn * .22);
        }
        if (age % 2 == 0) {
            Vector3d from = dice.anywhere().mul(1.2).add(hand);
            stage.spark(from, hand, CYAN, 6);
        }
    }

    @Override
    public void fly(ShotStage stage, Flight flight) {
        int age = flight.age();
        if (age == 0) {
            stage.sound("luk_dusz.strzal", 1, 1);
        }
        Quaternionf turn = ShotKit.facing(flight.ahead(), ShotKit.UP).rotateZ((float) (Math.sin(age * .8) * .25));
        skull(stage, flight.at(), turn, 1.5, .25 + .25 * Math.sin(age * 1.9), age);
        Vector3d right = ShotKit.right(flight.ahead());
        for (int i = 0; i < SPIRITS; i++) {
            double angle = age * .55 + i * 2 * Math.PI / SPIRITS;
            Vector3d spot = new Vector3d(flight.at())
                    .fma(-1.3 - .35 * i, flight.ahead())
                    .fma(Math.cos(angle) * .85, right)
                    .add(0, Math.sin(angle) * .85, 0);
            stage.part("duch" + i, "dusza_duch", spot, turn, .85 * ShotKit.ease((age + 1) / 3.0));
        }
        ShotFx.tail(stage, dice, flight, .55, .45, CYAN, DEEP, PALE);
    }

    /** The skull and its jaw, {@code open} radians apart. */
    private static void skull(ShotStage stage, Vector3dc at, Quaternionf turn, double size, double open, int age) {
        stage.part("czaszka", "dusza_czaszka", at, turn, size);
        Vector3d hinge = turn.transform(new Vector3d(0, -.16 * size, 0)).add(at);
        stage.part("zuchwa", "dusza_zuchwa", hinge, new Quaternionf(turn).rotateX((float) Math.max(0, open)), size);
        Vector3d back = turn.transform(new Vector3d(0, .1 * size, -.5 * size)).add(at);
        Quaternionf flame = new Quaternionf(turn).rotateX((float) (-Math.PI / 2));
        stage.part("grzywa", age / 2 % 2 == 0 ? "dusza_plomien_a" : "dusza_plomien_b", back, flame, size * 1.1);
    }

    @Override
    public void hit(ShotStage stage, Hit hit) {
        int age = hit.age();
        if (age == 0) {
            stage.sound("luk_dusz.dlonie", 1, 1);
            ShotFx.sparks(stage, dice, hit.touch(), 24, 2.4, 7, CYAN, PALE, DEEP);
        }
        double gone = ShotKit.between(age, BACK, END);
        ShotFx.light(stage, hit, DEEP, .2 + .8 * gone, 8);
        ShotFx.lying(
                stage,
                "wir",
                "swirl",
                CYAN,
                hit.floor(),
                age * .25,
                .2 + .8 * gone,
                hit.reach(1.5) * 2 * ShotKit.ease(age / 4.0));
        for (int i = 0; i < HANDS; i++) {
            hand(stage, hit, i);
        }
        if (age >= GRAB) {
            grabbed(stage, hit, age - GRAB);
        } else if (age % 2 == 0) {
            Vector3d from = hit.around(dice.roll() * 7, hit.reach(.8), .1);
            stage.puff(ShotStage.Puff.SOUL, from, new Vector3d(0, .06, 0));
        }
    }

    /** A hand comes out of its well, bends over the animal, closes at the blow and sinks again. */
    private void hand(ShotStage stage, Hit hit, int index) {
        int age = hit.age();
        double angle = Math.PI / 4 + index * Math.PI / 2;
        double out = hit.reach(.75);
        double size = 1.15 + hit.height() * .32;
        double well = ShotKit.pop((age + 1 - index * .5) / 3) * (1 - ShotKit.between(age, BACK + 5, END));
        Vector3d foot = hit.around(angle, out, 0);
        if (well > .05) {
            Vector3d low = new Vector3d(foot).add(0, .13, 0);
            stage.part("studnia" + index, "dusza_studnia", low, ShotKit.turned(index - age * .1), size * 1.15 * well);
        }
        double risen = ShotKit.ease((age - .8 - index * .6) / 5) * (1 - ShotKit.between(age, BACK, END - 2));
        if (risen < .04) {
            return;
        }
        double closed = ShotKit.between(age, GRAB - 2.4, GRAB) - .12 * ShotKit.hop(age - GRAB, 1, 4);
        double wave = age < GRAB - 2 ? Math.sin(age * .9 + index * 1.7) * .14 : 0;
        Vector3d in = hit.around(angle, 0, 0).sub(hit.around(angle, 1, 0)).normalize();
        // The palm looks at the animal and leans over it.
        Quaternionf turn = ShotKit.facing(in, ShotKit.UP).rotateX((float) (-.28 + wave + .85 * closed));
        Vector3d wrist = new Vector3d(foot).add(0, ShotKit.mix(-1.5, .55, risen) * size, 0);
        stage.part("dlon" + index, "dusza_dlon", wrist, turn, size);
        Vector3d knuckles = turn.transform(new Vector3d(0, PALM * size, 0)).add(wrist);
        Quaternionf fingers = new Quaternionf(turn).rotateX((float) (-.35 + wave + 1.45 * closed));
        stage.part("palce" + index, "dusza_palce", knuckles, fingers, size);
    }

    private void grabbed(ShotStage stage, Hit hit, int since) {
        Vector3d middle = hit.middle();
        Vector3d floor = hit.floor();
        if (since == 0) {
            stage.sound("luk_dusz.pochwycenie", 1, 1);
            ShotFx.sparks(stage, dice, middle, 60, 5, 11, CYAN, PALE, DEEP);
            ShotFx.spray(stage, dice, ShotStage.Puff.SOUL, middle, 16, .22);
            ShotFx.skirt(stage, dice, ShotStage.Puff.SOUL_FLAME, floor, 26, .3);
        }
        ShotFx.flash(stage, middle, CYAN, since, 4, 4);
        ShotFx.wave(stage, "fala0", "shock", DEEP, new Vector3d(floor).add(0, .12, 0), since, 7, 12);
        ShotFx.wave(stage, "fala1", "ripple", PALE, new Vector3d(floor).add(0, .34, 0), since - 2, 7, 12);
        // The skull rises behind the animal, laughs and is gone.
        double seen = ShotKit.pop((since + 1) / 4.0) * (1 - ShotKit.between(since, 11, 16));
        if (seen > .05) {
            Vector3d at = hit.around(0, hit.reach(.7), hit.height() + .9 + since * .1);
            Quaternionf turn = ShotKit.facing(new Vector3d(hit.ahead()).negate(), ShotKit.UP);
            skull(stage, at, turn, 2.5 * seen, .28 + .3 * Math.sin(since * 1.6), since);
        }
        for (int i = 0; i < SPIRITS; i++) {
            double time = since - i;
            double left = ShotKit.ease(time / 2) * (1 - ShotKit.between(since, 11, 17));
            if (left < .05) {
                continue;
            }
            Vector3d spot = soul(hit, i, time);
            Vector3d ahead = soul(hit, i, time + .5).sub(spot).normalize();
            stage.part("duch" + i, "dusza_duch", spot, ShotKit.facing(ahead, ShotKit.UP), left);
            stage.spark(spot, new Vector3d(spot).sub(0, .8, 0), CYAN, 10);
        }
    }

    /** Where one of the souls is as it winds up around the animal. */
    private static Vector3d soul(Hit hit, int index, double time) {
        double angle = index * 2 * Math.PI / SPIRITS + time * .5;
        return hit.around(angle, hit.reach(.35) + time * .06, .4 + time * .27);
    }
}
