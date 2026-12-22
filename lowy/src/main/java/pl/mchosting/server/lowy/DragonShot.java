package pl.mchosting.server.lowy;

import java.util.List;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * The Dragon Bow: the arrow turns into a small dragon of the End. It reaches the animal, coils around it in
 * purple fire, climbs above it and dives into it head first.
 */
final class DragonShot implements ShotShow {

    private static final int PINK = 0xff6bf0;
    private static final int VIOLET = 0x9b30ff;
    private static final int PALE = 0xffc4fb;
    private static final int PLAIN = 0xffffff;
    private static final int GROWING = 4;
    private static final double SIZE = 1.55;

    /** Ticks of the circle around the animal, and the tick when the dragon dives into it. */
    private static final double CIRCLE = 11;

    private static final int DIVE = 14;
    private static final double TURNS = 1.35;

    /** The body from the neck to the tail: model, blocks behind the head, size. */
    private static final List<Part> BODY = List.of(
            new Part("smok_szyja", .6, 1),
            new Part("smok_szyja", 1.12, 1.15),
            new Part("smok_tulow", 1.7, 1.05),
            new Part("smok_tulow", 2.3, 1.1),
            new Part("smok_biodra", 2.88, 1.15),
            new Part("smok_biodra", 3.42, .95),
            new Part("smok_szyja", 3.92, .82),
            new Part("smok_szyja", 4.36, .62),
            new Part("smok_ogon", 4.8, .9));

    private static final int WINGS_AT = 2;
    private static final double LONG = 5;

    private final ShotKit.Dice dice;

    DragonShot(ShotKit.Dice dice) {
        this.dice = dice;
    }

    private record Part(String model, double behind, double size) {}

    @Override
    public int hitTicks() {
        return 24;
    }

    @Override
    public int blow() {
        return DIVE;
    }

    /** Purple fire is drawn into the bow. */
    @Override
    public void draw(ShotStage stage, Vector3dc hand, Vector3dc ahead, int age, double drawn) {
        if (age == 0) {
            stage.sound("luk_smoka.naciag", 1, 1);
        }
        double wide = 1.2 - drawn * .85;
        for (int i = 0; i < 6; i++) {
            double angle = age * .55 + i * Math.PI / 3;
            Vector3d spot = ShotKit.right(ahead)
                    .mul(Math.cos(angle) * wide)
                    .add(0, Math.sin(angle) * wide, 0)
                    .add(hand);
            stage.dust(spot, i % 2 == 0 ? PINK : VIOLET, .8);
        }
        if (age % 2 == 0) {
            stage.puff(ShotStage.Puff.DRAGON_BREATH, hand, dice.anywhere().mul(.05));
        }
    }

    @Override
    public void fly(ShotStage stage, Flight flight) {
        int age = flight.age();
        Vector3d right = ShotKit.right(flight.ahead());
        if (age == 0) {
            stage.sound("luk_smoka.strzal", 1, 1);
            for (int i = 0; i < 28; i++) {
                double angle = i * Math.PI / 14;
                Vector3d out = new Vector3d(right)
                        .mul(Math.cos(angle) * 3)
                        .add(0, Math.sin(angle) * 3, 0)
                        .add(flight.at());
                stage.spark(flight.at(), out, i % 2 == 0 ? PINK : VIOLET, 7);
            }
        }
        if (age == 1) {
            stage.sound("luk_smoka.lot", 1, 1);
        }
        double grown = SIZE * ShotKit.ease((age + 1.5) / GROWING);
        dragon(
                stage,
                time -> new Vector3d(flight.at()).fma(flight.speed() * time, flight.ahead()),
                0,
                age,
                grown,
                0,
                (behind, spot) -> spot.fma(.1 * behind * Math.sin(age * .9 - behind * 1.3), right)
                        .add(0, .06 * behind * Math.cos(age * .7 - behind), 0));
        // Two ribbons of purple fire wind around the way it came.
        for (int i = 0; i < 16; i++) {
            double back = i * flight.speed() / 16;
            for (int side = 0; side < 2; side++) {
                double angle = age * 1.1 - back * .8 + side * Math.PI;
                Vector3d spot = new Vector3d(flight.at())
                        .fma(-back - 1.5, flight.ahead())
                        .fma(Math.cos(angle) * grown, right)
                        .add(0, Math.sin(angle) * grown, 0);
                stage.dust(spot, side == 0 ? PINK : VIOLET, 1.6);
                if (i % 3 == 0) {
                    stage.puff(
                            ShotStage.Puff.DRAGON_BREATH, spot, dice.anywhere().mul(.05));
                }
            }
        }
    }

    @Override
    public void hit(ShotStage stage, Hit hit) {
        int age = hit.age();
        if (age == 0) {
            stage.sound("luk_smoka.krag", 1, 1);
            for (int i = 0; i < 24; i++) {
                stage.puff(
                        ShotStage.Puff.DRAGON_BREATH,
                        hit.touch(),
                        dice.anywhere().mul(.45));
            }
        }
        if (age <= DIVE + 3) {
            double folded = ShotKit.ease(age / 3.0) * (1 - ShotKit.ease((age - CIRCLE + 2) / 3));
            dragon(stage, time -> path(hit, time), age, age, SIZE * sinking(age), folded, (behind, spot) -> {});
        }
        if (age < DIVE) {
            circling(stage, hit);
        } else {
            blast(stage, hit, age - DIVE);
        }
    }

    /** A whirl opens under the animal, and fire stays in the air where the tail has been. */
    private void circling(ShotStage stage, Hit hit) {
        int age = hit.age();
        double grown = ShotKit.ease(age / 5.0);
        Vector3d floor = new Vector3d(hit.feet()).add(0, .12, 0);
        stage.model(
                "wir",
                ShotKit.fading("legendy/fx/vortex", .5 - grown / 2),
                VIOLET,
                floor,
                new Quaternionf().rotationY((float) (-age * .55)),
                ShotKit.flat(reach(hit) * 3.2 * grown + .3));
        light(stage, hit, .55 - grown * .3, 5 + grown * 3);
        for (int i = 0; i < 26; i++) {
            double behind = LONG * SIZE * (.6 + dice.roll() * .9);
            Vector3d spot = ShotKit.trailing(time -> path(hit, time), age, behind);
            stage.dust(spot.add(dice.anywhere().mul(.3)), i % 3 == 0 ? VIOLET : PINK, 1.3);
            if (i % 2 == 0) {
                stage.puff(
                        ShotStage.Puff.DRAGON_BREATH,
                        spot,
                        dice.anywhere().mul(.03).add(0, .05, 0));
            }
        }
    }

    /** The dive: fire bursts out along the ground and the dragon's spirit spreads its wings over the animal. */
    private void blast(ShotStage stage, Hit hit, int since) {
        Vector3d middle = hit.middle();
        Vector3d floor = new Vector3d(hit.feet()).add(0, .12, 0);
        double gone = since / 10.0;
        if (since == 0) {
            stage.sound("luk_smoka.wybuch", 1, 1);
            for (int i = 0; i < 90; i++) {
                Vector3d to = dice.anywhere().mul(5 + dice.roll() * 5).add(0, 1.6, 0);
                int colour = i % 5 == 0 ? PLAIN : i % 2 == 0 ? PINK : VIOLET;
                stage.spark(middle, to.add(middle), colour, 8 + (int) (dice.roll() * 9));
            }
            for (int i = 0; i < 60; i++) {
                double angle = i * Math.PI / 30;
                Vector3d along = new Vector3d(Math.cos(angle), .06, Math.sin(angle)).mul(.35 + dice.roll() * .3);
                stage.puff(ShotStage.Puff.DRAGON_BREATH, floor, along);
            }
        }
        if (since < 5) {
            stage.sign("blysk", ShotKit.fading("legendy/fx/burst", since / 5.0), PINK, middle, 5 + since * 1.8);
            stage.sign("rdzen", ShotKit.fading("legendy/fx/glow", since / 5.0), PLAIN, middle, 4 + since);
        }
        light(stage, hit, gone, 13);
        stage.model(
                "szczeliny",
                ShotKit.fading("legendy/fx/lava_core", gone * gone),
                PINK,
                new Vector3d(floor).add(0, .02, 0),
                new Quaternionf(),
                ShotKit.flat(reach(hit) * 3));
        for (int ring = 0; ring < 2; ring++) {
            int old = since - ring * 2;
            if (old >= 0 && old < 7) {
                stage.model(
                        "fala" + ring,
                        ShotKit.fading(ring == 0 ? "legendy/fx/shock" : "legendy/fx/ring", old / 7.0),
                        ring == 0 ? PINK : PALE,
                        new Vector3d(floor).add(0, .15 + ring * .25, 0),
                        new Quaternionf(),
                        ShotKit.flat(2 + 13 * Math.sqrt(old / 7.0)));
            }
        }
        spirit(stage, hit, since);
        for (int i = 0; i < 9 - since; i++) {
            double angle = since * .8 + i * 2.4;
            double out = .3 + dice.roll() * reach(hit);
            Vector3d spot =
                    new Vector3d(hit.feet()).add(Math.cos(angle) * out, dice.roll() * 1.5, Math.sin(angle) * out);
            stage.puff(ShotStage.Puff.DRAGON_BREATH, spot, new Vector3d(0, .12 + dice.roll() * .1, 0));
            stage.spark(
                    spot,
                    new Vector3d(spot).add(dice.wobble() * .4, 2.5 + dice.roll() * 2, dice.wobble() * .4),
                    PINK,
                    16);
        }
    }

    /** Wings of light: they open wide, beat once and fade. */
    private static void spirit(ShotStage stage, Hit hit, int since) {
        if (since > 8) {
            return;
        }
        double open = ShotKit.ease((since + 1) / 4.0);
        double beat = 1.15 - 1.0 * open + .55 * ShotKit.ease((since - 4) / 4.0);
        Quaternionf upright = ShotKit.facing(hit.ahead(), ShotKit.UP);
        Vector3d from = new Vector3d(hit.feet()).add(0, hit.height() * .75, 0);
        for (int side = -1; side <= 1; side += 2) {
            Quaternionf wing =
                    new Quaternionf(upright).rotateZ((float) (-side * beat)).rotateX(-1.2f);
            stage.model(
                    side > 0 ? "duch_p" : "duch_l",
                    ShotKit.fading(side > 0 ? "lowy/strzal/smok_duch_p" : "lowy/strzal/smok_duch_l", (since - 2) / 6.5),
                    PLAIN,
                    from,
                    wing,
                    ShotKit.cube(.6 + 2.2 * open));
        }
    }

    private static void light(ShotStage stage, Hit hit, double gone, double size) {
        stage.model(
                "swiatlo",
                ShotKit.fading("lowy/strzal/swiatlo", gone),
                VIOLET,
                new Vector3d(hit.feet()).add(0, .08, 0),
                new Quaternionf(),
                ShotKit.flat(size));
    }

    /** How far from the middle of the animal the dragon circles. */
    private static double reach(Hit hit) {
        return Math.max(1.75, hit.width() * .75 + 1.15);
    }

    /** The dragon sinks into the animal at the end of its dive. */
    private static double sinking(int age) {
        return age <= DIVE ? 1 : 1 - (age - DIVE) / 4.0;
    }

    /** Where the head is, in ticks from the hit; before it, back along the way it flew. */
    static Vector3d path(Hit hit, double time) {
        if (time <= 0) {
            return new Vector3d(hit.touch()).fma(hit.speed() * time, hit.ahead());
        }
        Vector3dc feet = hit.feet();
        if (time <= CIRCLE) {
            double u = time / CIRCLE;
            double back = Math.atan2(-hit.ahead().z(), -hit.ahead().x());
            double angle = back + TURNS * 2 * Math.PI * u;
            double near = Math.hypot(hit.touch().x() - feet.x(), hit.touch().z() - feet.z());
            double out = ShotKit.mix(near, reach(hit), ShotKit.ease(time / 3)) * (1 - .3 * ShotKit.ease((u - .7) / .3));
            double high = ShotKit.mix(hit.touch().y() - feet.y(), hit.height() + 1.5, Math.pow(u, 1.4));
            return new Vector3d(feet).add(Math.cos(angle) * out, high, Math.sin(angle) * out);
        }
        Vector3d from = path(hit, CIRCLE);
        Vector3d over = new Vector3d(feet).add(0, hit.height() + 5.2, 0);
        Vector3d into = hit.middle();
        double k = Math.min(1, (time - CIRCLE) / (DIVE - CIRCLE));
        Vector3d dive = new Vector3d(from).lerp(over, k).lerp(new Vector3d(over).lerp(into, k), k);
        return time <= DIVE ? dive : dive.add(0, -(time - DIVE) * .4, 0);
    }

    /** Draws the dragon with its head at {@code time} of a path and its body behind it on the same path. */
    private static void dragon(
            ShotStage stage,
            java.util.function.DoubleFunction<Vector3d> path,
            double time,
            int age,
            double size,
            double folded,
            Sway sway) {
        Vector3d head = path.apply(time);
        Vector3d neck = ShotKit.trailing(path, time, .8 * size);
        Vector3d ahead = new Vector3d(head).sub(neck).normalize();
        Vector3dc up = ShotKit.UP;
        Quaternionf turn = ShotKit.facing(ahead, up);
        stage.model("glowa", "lowy/strzal/smok_glowa", PLAIN, head, turn, ShotKit.cube(size));
        double open = .35 + .25 * Math.sin(age * .8);
        Vector3d jaw = turn.transform(new Vector3d(0, -.1 * size, .2 * size)).add(head);
        stage.model(
                "szczeka",
                "lowy/strzal/smok_szczeka",
                PLAIN,
                jaw,
                new Quaternionf(turn).rotateX((float) open),
                ShotKit.cube(size));
        Vector3d before = head;
        for (int i = 0; i < BODY.size(); i++) {
            Part part = BODY.get(i);
            Vector3d spot = ShotKit.trailing(path, time, part.behind() * size);
            sway.move(part.behind(), spot);
            Vector3d along = new Vector3d(before).sub(spot);
            if (along.lengthSquared() < 1e-6) {
                along.set(ahead);
            }
            Quaternionf bend = ShotKit.facing(along.normalize(), up);
            stage.model(
                    "cialo" + i, "lowy/strzal/" + part.model(), PLAIN, spot, bend, ShotKit.cube(size * part.size()));
            if (i == WINGS_AT) {
                wings(stage, spot, bend, age, size, folded);
            }
            before = spot;
        }
    }

    private static void wings(ShotStage stage, Vector3dc spot, Quaternionf body, int age, double size, double folded) {
        double beat = Math.sin(age * 1.05) * (1 - folded * .7);
        for (int side = -1; side <= 1; side += 2) {
            // Looking along +z the right hand is on -x, and the model's own right goes there too.
            Quaternionf wing = new Quaternionf(body)
                    .rotateZ((float) (-side * (.25 + .75 * beat)))
                    .rotateY((float) (side * (-.2 - folded * .75)));
            Vector3d joint = body.transform(new Vector3d(-side * .17 * size, .16 * size, 0));
            stage.model(
                    side > 0 ? "skrzydlo_p" : "skrzydlo_l",
                    side > 0 ? "lowy/strzal/smok_skrzydlo_p" : "lowy/strzal/smok_skrzydlo_l",
                    PLAIN,
                    joint.add(spot),
                    wing,
                    ShotKit.cube(size));
        }
    }

    /** Bends the body away from the path of the head; {@code behind} is how far from the head it is. */
    @FunctionalInterface
    private interface Sway {
        void move(double behind, Vector3d spot);
    }
}
