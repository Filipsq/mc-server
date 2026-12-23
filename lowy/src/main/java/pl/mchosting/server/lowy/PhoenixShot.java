package pl.mchosting.server.lowy;

import java.util.List;
import java.util.function.DoubleFunction;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * The Phoenix Bow: a burning bird. It climbs over the animal, folds its wings and dives into it, burns to ash, and out
 * of the ash it rises again with its wings spread.
 */
final class PhoenixShot implements ShotShow {

    private static final int ORANGE = 0xff8a2b;
    private static final int GOLD = 0xffd84a;
    private static final int RED = 0xe8420f;
    private static final double SIZE = 1.35;
    private static final double TOP = 6;
    private static final int DIVE = 9;
    private static final int REBORN = 13;
    private static final int LEAVES = 24;
    private static final int END = 30;
    private static final int PUFFS = 9;
    /** Pixels from the shoulder to the joint of a wing. */
    private static final double ARM = 17 / 16.0;

    private static final double[] TAIL = {-.42, 0, .42};

    /** The body behind the head: model, blocks behind the head, size. */
    private static final List<Part> BODY = List.of(
            new Part("feniks_szyja", .32, .82), new Part("feniks_szyja", .66, .98), new Part("feniks_tulow", 1.22, 1));

    private final ShotKit.Dice dice;

    PhoenixShot(ShotKit.Dice dice) {
        this.dice = dice;
    }

    private record Part(String model, double behind, double size) {}

    @Override
    public int hitTicks() {
        return END;
    }

    @Override
    public int blow() {
        return DIVE;
    }

    @Override
    public View view() {
        return new View(6.4, 1.7, 6);
    }

    /** Fire runs into the bow and feathers burn up around it. */
    @Override
    public void draw(ShotStage stage, Vector3dc hand, Vector3dc ahead, int age, double drawn) {
        if (age == 0) {
            stage.sound("luk_feniksa.naciag", 1, 1);
        }
        Vector3d right = ShotKit.right(ahead);
        for (int side = -1; side <= 1; side += 2) {
            double beat = .5 + .35 * Math.sin(age * .7) - drawn * .3;
            Quaternionf wing = ShotKit.facing(ahead, ShotKit.UP).rotateZ((float) (-side * beat));
            Vector3d joint = new Vector3d(hand).fma(side * .06, right);
            String look = side > 0 ? "feniks_skrzydlo_p" : "feniks_skrzydlo_l";
            stage.part("skrzydlo" + side, look, joint, wing, .1 + drawn * .42);
        }
        Vector3d from = dice.anywhere().mul(1.2).add(hand);
        stage.spark(from, hand, dice.roll() < .5 ? ORANGE : GOLD, 5);
    }

    @Override
    public void fly(ShotStage stage, Flight flight) {
        int age = flight.age();
        if (age == 0) {
            stage.sound("luk_feniksa.strzal", 1, 1);
            ShotFx.sparks(stage, dice, flight.at(), 20, 2, 4, ORANGE, GOLD, RED);
        }
        double grown = SIZE * ShotKit.ease((age + 1.5) / 3);
        bird(
                stage,
                time -> new Vector3d(flight.at())
                        .fma(flight.speed() * time, flight.ahead())
                        .add(0, .12 * Math.sin((age + time) * 1.1), 0),
                0,
                grown,
                Math.sin(age * 1.05),
                0,
                age);
        ShotFx.tail(stage, dice, flight, .6, .7, GOLD, ORANGE, RED);
        Vector3d behind = new Vector3d(flight.at()).fma(-1.8, flight.ahead());
        stage.puff(
                ShotStage.Puff.FLAME,
                behind.add(dice.anywhere()),
                dice.anywhere().mul(.05));
    }

    @Override
    public void hit(ShotStage stage, Hit hit) {
        int age = hit.age();
        if (age == 0) {
            stage.sound("luk_feniksa.nurkowanie", 1, 1);
            ShotFx.sparks(stage, dice, hit.touch(), 30, 2.8, 7, ORANGE, GOLD, RED);
        }
        double dark = ShotKit.between(age, LEAVES, END);
        ShotFx.light(stage, hit, ORANGE, .2 + .8 * dark, 9);
        if (age <= DIVE) {
            climb(stage, hit);
        }
        if (age >= DIVE) {
            burst(stage, hit, age - DIVE);
        }
        if (age >= REBORN) {
            reborn(stage, hit, age - REBORN);
        }
    }

    private void climb(ShotStage stage, Hit hit) {
        int age = hit.age();
        double folded = ShotKit.between(age, TOP - 1, TOP + 1);
        double beat = age < TOP ? Math.sin(age * 1.25) : -.2;
        bird(stage, time -> path(hit, time), age, SIZE, beat, folded, age);
        double lit = ShotKit.ease(age / 5.0);
        ShotFx.lying(stage, "krag", "swirl", GOLD, hit.floor(), -age * .5, .1, hit.reach(1.1) * 2 * lit);
        for (int i = 0; i < 7; i++) {
            Vector3d spot = ShotKit.trailing(time -> path(hit, time), age, 1.4 + dice.roll() * 2.4);
            spot.add(dice.anywhere().mul(.5));
            stage.spark(spot, new Vector3d(spot).sub(0, .7, 0), i % 2 == 0 ? ORANGE : GOLD, 8);
        }
        ring(stage, hit, lit, age);
    }

    /** Small flames around the animal while the bird is in the sky. */
    private static void ring(ShotStage stage, Hit hit, double size, int age) {
        for (int i = 0; i < 8 && size > .05; i++) {
            Vector3d spot = hit.around(i * Math.PI / 4 + age * .16, hit.reach(.95), 0);
            String look = "ogien_jezyk_" + (char) ('a' + (age / 2 + i) % 3);
            stage.part("jezyk" + i, look, spot, ShotKit.turned(i), .8 * size);
        }
    }

    /** Where the head is, in ticks from the hit; before it, back along the way it flew. */
    private static Vector3d path(Hit hit, double time) {
        if (time <= 0) {
            return new Vector3d(hit.touch()).fma(hit.speed() * time, hit.ahead());
        }
        Vector3d over = new Vector3d(hit.feet()).add(0, hit.height() + 4.1, 0).fma(-.4, hit.ahead());
        if (time <= TOP) {
            // Past the animal, up behind it and back over it: a curve through two far points.
            double u = ShotKit.mix(time / TOP, ShotKit.ease(time / TOP), .35);
            Vector3d beyond = new Vector3d(hit.touch()).fma(4.4, hit.ahead());
            Vector3d high = new Vector3d(over).fma(4.6, hit.ahead()).add(0, 1.6, 0);
            Vector3d a = new Vector3d(hit.touch()).lerp(beyond, u);
            Vector3d b = new Vector3d(beyond).lerp(high, u);
            Vector3d c = new Vector3d(high).lerp(over, u);
            a.lerp(b, u);
            b.lerp(c, u);
            return a.lerp(b, u);
        }
        double k = Math.min(1, (time - TOP) / (DIVE - TOP));
        Vector3d turn = new Vector3d(over).fma(-1.1, hit.ahead()).add(0, .2, 0);
        Vector3d a = new Vector3d(over).lerp(turn, k);
        return a.lerp(new Vector3d(turn).lerp(hit.middle(), k), k);
    }

    private void burst(ShotStage stage, Hit hit, int since) {
        Vector3d middle = hit.middle();
        Vector3d floor = hit.floor();
        if (since == 0) {
            stage.sound("luk_feniksa.wybuch", 1, 1);
            ShotFx.sparks(stage, dice, middle, 90, 6, 11, ORANGE, GOLD, RED, ShotFx.WHITE);
            ShotFx.skirt(stage, dice, ShotStage.Puff.FLAME, floor, 30, .36);
        }
        ShotFx.flash(stage, middle, GOLD, since, 4, 4.6);
        ShotFx.wave(stage, "fala0", "shock", RED, new Vector3d(floor).add(0, .12, 0), since, 7, 14);
        ShotFx.wave(stage, "fala1", "ring", GOLD, new Vector3d(floor).add(0, .34, 0), since - 2, 7, 14);
        ShotFx.lying(
                stage,
                "popiol",
                "lava",
                ORANGE,
                new Vector3d(floor).add(0, .02, 0),
                .5,
                ShotKit.between(since, 8, END - DIVE),
                hit.reach(1.2) * 2);
        for (int i = 0; i < PUFFS; i++) {
            ShotFx.puff(stage, hit, i, since);
        }
        if (since > 2) {
            Vector3d ash = hit.around(dice.roll() * 7, dice.roll() * 2.4, 2.6 + dice.roll());
            stage.puff(ShotStage.Puff.ASH, ash, new Vector3d(0, -.03, 0));
        }
    }

    /** The bird rises out of the ash behind the animal, spreads its wings over it and burns away in the sky. */
    private void reborn(ShotStage stage, Hit hit, int since) {
        int age = hit.age();
        if (since == 0) {
            stage.sound("luk_feniksa.odrodzenie", 1, 1);
        }
        double grown = ShotKit.ease((since + 1) / 5.0);
        double gone = ShotKit.between(age, LEAVES, END);
        double size = 1.75 * grown * (1 - gone);
        if (size < .05) {
            return;
        }
        double high = ShotKit.mix(.3, hit.height() + 1.7, ShotKit.ease(since / 8.0)) + 3 * gone * gone;
        Vector3d heart = hit.around(0, hit.reach(.75), high);
        Vector3d towards = new Vector3d(-hit.ahead().x(), 0, -hit.ahead().z()).normalize();
        // It hangs upright and looks at the hunter over its breast.
        DoubleFunction<Vector3d> upright = time -> new Vector3d(heart)
                .add(0, time * 1.1 + .45 * size, 0)
                .fma(.25 * size * ShotKit.ease(1 + time), towards);
        double beat = .75 - .95 * ShotKit.ease(since / 6.0) + .4 * Math.sin(Math.max(0, since - 6) * .75);
        standing(stage, upright, size, beat, towards, age);
        ShotFx.sign(stage, "aura", "burst", GOLD, heart, .45 + .5 * gone, 5.4 * grown);
        for (int i = 0; i < 4; i++) {
            Vector3d spot = new Vector3d(heart).add(dice.wobble() * 2.6, dice.wobble(), dice.wobble() * .6);
            stage.spark(spot, new Vector3d(spot).add(0, 1.8, 0), i % 2 == 0 ? GOLD : ORANGE, 12);
        }
    }

    /** The bird with its head at {@code time} of a path and its body behind it on the same path. */
    private static void bird(
            ShotStage stage,
            DoubleFunction<Vector3d> path,
            double time,
            double size,
            double beat,
            double folded,
            int age) {
        Vector3d head = path.apply(time);
        Vector3d ahead =
                new Vector3d(head).sub(ShotKit.trailing(path, time, .5 * size)).normalize();
        stage.part("glowa", "feniks_glowa", head, ShotKit.facing(ahead, ShotKit.UP), size);
        Vector3d before = head;
        for (int i = 0; i < BODY.size(); i++) {
            Part part = BODY.get(i);
            Vector3d spot = ShotKit.trailing(path, time, part.behind() * size);
            Vector3d along = new Vector3d(before).sub(spot);
            if (along.lengthSquared() < 1e-6) {
                along.set(ahead);
            }
            Quaternionf bend = ShotKit.facing(along.normalize(), ShotKit.UP);
            stage.part("cialo" + i, part.model(), spot, bend, size * part.size());
            before = spot;
            if (i == BODY.size() - 1) {
                wings(stage, spot, bend, size, beat, folded);
                tail(stage, spot, bend, size, age);
            }
        }
    }

    /** The bird standing upright before the hunter: the same parts, but its breast looks at {@code towards}. */
    private static void standing(
            ShotStage stage, DoubleFunction<Vector3d> body, double size, double beat, Vector3dc towards, int age) {
        Vector3d heart = body.apply(-1);
        // Its back looks away from the hunter and its head up.
        Vector3d back = new Vector3d(towards).negate();
        Quaternionf trunk =
                ShotKit.facing(new Vector3d(ShotKit.UP).fma(.25, towards).normalize(), back);
        stage.part("cialo2", "feniks_tulow", heart, trunk, size);
        Vector3d neck = trunk.transform(new Vector3d(0, 0, .52 * size)).add(heart);
        stage.part("cialo1", "feniks_szyja", neck, trunk, size * .98);
        Quaternionf bowed = ShotKit.facing(new Vector3d(towards).add(0, .55, 0).normalize(), ShotKit.UP);
        Vector3d head = trunk.transform(new Vector3d(0, 0, .92 * size)).add(heart);
        stage.part("glowa", "feniks_glowa", head.fma(.12 * size, towards), bowed, size * 1.05);
        wings(stage, heart, trunk, size, beat, 0);
        tail(stage, heart, trunk, size, age);
    }

    private static void wings(
            ShotStage stage, Vector3dc spot, Quaternionf body, double size, double beat, double folded) {
        for (int side = -1; side <= 1; side += 2) {
            // Looking along +z the right hand is on -x, and the model's own right goes there too.
            double lift = (.15 + .62 * beat) * (1 - folded * .6);
            Quaternionf arm = new Quaternionf(body)
                    .rotateZ((float) (-side * lift))
                    .rotateY((float) (side * (-.12 - folded * .9)));
            Vector3d joint = body.transform(new Vector3d(-side * .2 * size, .16 * size, .12 * size));
            joint.add(spot);
            String arms = side > 0 ? "feniks_skrzydlo_p" : "feniks_skrzydlo_l";
            stage.part("skrzydlo" + side, arms, joint, arm, size);
            Vector3d wrist =
                    arm.transform(new Vector3d(-side * ARM * size, 0, 0)).add(joint);
            // The outer half follows a little later than the arm.
            Quaternionf hand = new Quaternionf(arm)
                    .rotateZ((float) (-side * (-.18 + .5 * beat) * (1 - folded)))
                    .rotateY((float) (side * (-.18 - folded * .7)));
            stage.part("lotka" + side, side > 0 ? "feniks_lotka_p" : "feniks_lotka_l", wrist, hand, size);
        }
    }

    private static void tail(ShotStage stage, Vector3dc spot, Quaternionf body, double size, int age) {
        Vector3d root = body.transform(new Vector3d(0, 0, -.42 * size)).add(spot);
        for (int i = 0; i < TAIL.length; i++) {
            Quaternionf feather = new Quaternionf(body)
                    .rotateY((float) (TAIL[i] + .1 * Math.sin(age * .7 + i)))
                    .rotateX((float) (.12 * Math.sin(age * .8 + i * 2)));
            stage.part("pioro" + i, "feniks_pioro", root, feather, size * (i == 1 ? 1.15 : .95));
        }
    }
}
