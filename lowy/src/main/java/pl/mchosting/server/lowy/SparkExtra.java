package pl.mchosting.server.lowy;

import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * The sparks around a hunter's weapon ({@link ShotExtra#ISKIERKI}). While the weapon rests in the hand they are a part
 * of its model in the pack. Here the string is pulled: they gather around the arrow, a ring opens before it, and the
 * shot blows them away.
 */
final class SparkExtra {

    /** Ticks the ring needs to run out after the shot. */
    private static final int RUNS_OUT = 9;

    private static final double RING = 1.5;
    private static final int LIGHTS = 3;

    private final ExtraLook look;
    private final ShotKit.Dice dice;
    private final LooseBits loose;

    SparkExtra(ExtraLook look, ShotKit.Dice dice, LooseBits loose) {
        this.look = look;
        this.dice = dice;
        this.loose = loose;
    }

    /** What is heard while they gather. */
    static String sound(ExtraLook look) {
        return look.sound("zbiera");
    }

    /** The string is pulled: everything turns faster and closes in on the arrow. */
    void draw(ShotStage stage, Vector3dc hand, Vector3dc ahead, int age, double drawn) {
        if (age == 0) {
            stage.sound(sound(look), .6, 1);
        }
        double gathered = ShotKit.ease(drawn * 1.6);
        circles(stage, hand, ahead, age, age * .17 + age * age * .012, gathered);
        for (int i = 0; i < LIGHTS; i++) {
            light(stage, hand, i, age * 2);
        }
        if (age > 4) {
            stage.model(
                    "wieniec",
                    ShotKit.fading(look.model("krag"), .5 - .5 * drawn),
                    ShotFx.WHITE,
                    new Vector3d(hand).fma(.35, ahead),
                    ShotKit.standing(ahead).rotateY((float) (age * .07)),
                    ShotKit.flat(RING * ShotKit.pop((age - 4) / 9.0)));
        }
        for (int i = 0; i < 2; i++) {
            Vector3d far = dice.anywhere().normalize().mul(1.25).add(hand);
            stage.spark(far, hand, look.colour(i), 6);
        }
        if (age % 6 == 0) {
            stage.puff(look.puff(), dice.anywhere().mul(.8).add(hand), new Vector3d());
        }
    }

    /** Two rings of pieces, each led by a line of light; once {@code gathered} is 1 they are across the way. */
    private void circles(ShotStage stage, Vector3dc at, Vector3dc ahead, double age, double turn, double gathered) {
        Vector3d right = ShotKit.right(ahead);
        for (int ring = 0; ring < 2; ring++) {
            double side = ring == 0 ? 1 : -1;
            Vector3d axis = new Vector3d(right)
                    .add(0, ring == 0 ? .5 : -.62, 0)
                    .fma(ring == 0 ? .25 : -.35, ahead)
                    .normalize()
                    .mul(side);
            axis.lerp(new Vector3d(ahead).mul(side).fma(.12, right), gathered).normalize();
            Vector3d front = new Vector3d(ShotKit.UP).fma(-axis.y, axis);
            if (front.lengthSquared() < 1e-4) {
                front.set(right); // shot straight up or down
            }
            double out = (ring == 0 ? .56 : .45) * (1 - .22 * gathered);
            Quaternionf disc = ShotKit.facing(front.normalize(), axis)
                    .rotateY((float) (turn * (ring == 0 ? 1 : 1.3) + ring * 2.2));
            // The line of light runs around at .453 of the width of its picture.
            ExtraLook.lit(stage, "luk" + ring, look.model("luk"), ShotFx.WHITE, at, disc, out / .453);
            for (int i = 0; i < 3; i++) {
                double back = i * 1.2 - (i == 0 ? .16 : 0);
                double rock = Math.sin(age * .13 + i * 2 + ring) * .07;
                Vector3d spot = disc.transform(new Vector3d(-Math.cos(back) * out, rock, -Math.sin(back) * out))
                        .add(at);
                double size = i == 0 ? .34 : .27 - i * .03;
                look.bit(stage, "iskierka" + ring + "_" + i, spot, ShotFx.tumbling(ring * 7 + i, age * .5), size);
            }
        }
    }

    /** A small light that comes and goes near the weapon, every time somewhere else. */
    private void light(ShotStage stage, Vector3dc at, int index, int age) {
        int life = 11;
        int seed = Math.floorDiv(age + index * 4, life) * 3 + index;
        double bright = Math.sin(Math.PI * Math.floorMod(age + index * 4, life) / life);
        if (bright > .1) {
            Vector3d spot = new Vector3d(
                            ShotKit.noise(seed, 1) * 2 - 1,
                            ShotKit.noise(seed, 2) * 2 - 1,
                            ShotKit.noise(seed, 3) * 2 - 1)
                    .mul(.6)
                    .add(at);
            stage.sign("blask" + index, "legendy/fx/flare", look.pale(), spot, .52 * bright);
        }
    }

    /** The shot has left {@code from}, {@code since} ticks ago: the ring runs out and the pieces are blown away. */
    void fired(ShotStage stage, Vector3dc from, Vector3dc ahead, int since) {
        if (since >= RUNS_OUT) {
            return;
        }
        double gone = (double) since / RUNS_OUT;
        stage.model(
                "wieniec",
                ShotKit.fading(look.model("krag"), gone),
                ShotFx.WHITE,
                new Vector3d(from).fma(.35 + since * .22, ahead),
                ShotKit.standing(ahead).rotateY((float) (since * .12)),
                ShotKit.flat(RING + 3.4 * Math.sqrt(gone)));
        if (since == 0) {
            loose.ring(from, ahead, 10, .1, .3, .22);
        }
    }
}
