package pl.mchosting.server.lowy;

import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * The Star Bow: a star with a comet's tail. A constellation lights up over the animal, star by star, and its stars fall
 * down on it, the greatest one last.
 */
final class StarShot implements ShotShow {

    private static final int GOLD = 0xffe07a;
    private static final int PINK = 0xff8df2;
    private static final int BLUE = 0x9fd0ff;
    private static final int NIGHT = 0x5a3fd0;

    /** The constellation as the hunter sees it: blocks to the right and up. It is the Great Bear, turned to a bow. */
    private static final double[][] SKY = {
        {-3.1, .35}, {-2.1, 1.05}, {-1.05, .95}, {0, .45}, {.35, -.55}, {1.9, -.45}, {2.05, .75}
    };

    private static final int STARS = SKY.length;
    /** Ticks between two stars of the constellation, and between two that fall. */
    private static final double LIGHTS = .9;

    private static final double FALLS = .85;
    private static final double FALLING = 2;
    private static final int FALL_START = 6;
    private static final int STRIKE = 13;
    private static final int END = 30;
    private static final int SPLINTERS = 12;

    private final ShotKit.Dice dice;

    StarShot(ShotKit.Dice dice) {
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
        return new View(5, 1.1, 6);
    }

    /** Small stars run around the bow. */
    @Override
    public void draw(ShotStage stage, Vector3dc hand, Vector3dc ahead, int age, double drawn) {
        if (age == 0) {
            stage.sound("luk_gwiazd.naciag", 1, 1);
        }
        Vector3d right = ShotKit.right(ahead);
        for (int i = 0; i < 3; i++) {
            double angle = age * .45 + i * 2 * Math.PI / 3;
            double wide = 1 - drawn * .6;
            Vector3d spot =
                    new Vector3d(hand).fma(Math.cos(angle) * wide, right).add(0, Math.sin(angle) * wide, 0);
            String look = i == 0 ? "gwiazda_mala" : "gwiazda_iskra";
            stage.part("gwiazda" + i, look, spot, ShotFx.tumbling(i, age), .1 + drawn * .3);
        }
        if (age % 2 == 0) {
            stage.spark(dice.anywhere().mul(1.2).add(hand), hand, dice.roll() < .5 ? GOLD : PINK, 6);
        }
    }

    @Override
    public void fly(ShotStage stage, Flight flight) {
        int age = flight.age();
        if (age == 0) {
            stage.sound("luk_gwiazd.strzal", 1, 1);
        }
        Quaternionf turn = ShotKit.facing(flight.ahead(), ShotKit.UP).rotateZ((float) (age * .6));
        stage.part("gwiazda", "gwiazda_duza", flight.at(), turn, .95);
        Vector3d right = ShotKit.right(flight.ahead());
        int[] colours = {GOLD, PINK, BLUE};
        double length = Math.min(7, 1 + flight.from().distance(flight.at()));
        for (int i = 0; i < 3; i++) {
            double angle = age * .6 + i * 2 * Math.PI / 3;
            Vector3d root =
                    new Vector3d(flight.at()).fma(Math.cos(angle) * .32, right).add(0, Math.sin(angle) * .32, 0);
            Vector3d end = new Vector3d(flight.at())
                    .fma(-length, flight.ahead())
                    .fma(Math.cos(angle - 1.2) * .75, right)
                    .add(0, Math.sin(angle - 1.2) * .75, 0);
            ShotFx.ray(stage, "warkocz" + i, "streak", colours[i], root, end, 0, 1.5);
        }
        for (int i = 0; i < 2; i++) {
            double angle = age * 1.1 + i * Math.PI;
            Vector3d spot = new Vector3d(flight.at())
                    .fma(-.6, flight.ahead())
                    .fma(Math.cos(angle) * .95, right)
                    .add(0, Math.sin(angle) * .95, 0);
            stage.part("mala" + i, i == 0 ? "gwiazda_mala" : "gwiazda_iskra", spot, ShotFx.tumbling(i, age), .7);
        }
        ShotFx.tail(stage, dice, flight, .5, .45, GOLD, PINK, BLUE);
    }

    @Override
    public void hit(ShotStage stage, Hit hit) {
        int age = hit.age();
        if (age == 0) {
            stage.sound("luk_gwiazd.konstelacja", 1, 1);
            ShotFx.sparks(stage, dice, hit.touch(), 30, 2.8, 8, GOLD, PINK, BLUE);
        }
        ShotFx.light(stage, hit, NIGHT, .15 + .85 * ShotKit.between(age, STRIKE + 6, END), 9);
        ShotFx.lying(
                stage,
                "krag",
                "constel",
                BLUE,
                hit.floor(),
                age * .05,
                ShotKit.between(age, STRIKE + 1, STRIKE + 7),
                hit.reach(1.7) * 2 * ShotKit.ease((age + 1) / 5.0));
        constellation(stage, hit);
        for (int i = 0; i < STARS - 1; i++) {
            landed(stage, hit, i);
        }
        if (age >= STRIKE) {
            burst(stage, hit, age - STRIKE);
        }
    }

    /** When a star leaves the sky. The last one is the fourth, in the middle. */
    private static double leaves(int order) {
        return FALL_START + order * FALLS;
    }

    /** The star of the constellation that falls as number {@code order}. */
    private static int star(int order) {
        return order == STARS - 1 ? STARS / 2 : order < STARS / 2 ? order : order + 1;
    }

    private void constellation(ShotStage stage, Hit hit) {
        int age = hit.age();
        for (int order = 0; order < STARS; order++) {
            int index = star(order);
            double lit = ShotKit.pop((age + 1 - index * LIGHTS) / 2.5);
            double time = (age - leaves(order)) / FALLING;
            if (lit < .05 || time > 1) {
                continue;
            }
            boolean great = order == STARS - 1;
            Vector3d sky = sky(hit, index);
            double way = Math.max(0, time);
            Vector3d spot = new Vector3d(sky).lerp(target(hit, order), way * way);
            double size = (great ? .95 : .6) * lit * (great ? 1 + .5 * way : 1);
            Quaternionf turn = ShotKit.facing(new Vector3d(hit.ahead()).negate(), ShotKit.UP)
                    .rotateZ((float) (age * (time > 0 ? 1.1 : .12) + index));
            stage.part("gwiazda" + index, "gwiazda_duza", spot, turn, size);
            ShotFx.sign(stage, "blask" + index, "flare", index % 2 == 0 ? GOLD : BLUE, spot, .25, 2 * lit);
            if (time > 0) {
                Vector3d behind = new Vector3d(sky).lerp(target(hit, order), way * way * .55);
                ShotFx.ray(stage, "smuga" + index, "streak", great ? PINK : GOLD, spot, behind, 0, 1.6);
            }
        }
        // Lines between the stars that still are in the sky.
        for (int i = 1; i < STARS; i++) {
            double drawn = ShotKit.between(age + 1, i * LIGHTS, i * LIGHTS + 1.6);
            boolean stays = age <= leaves(order(i)) && age <= leaves(order(i - 1));
            if (drawn > .05 && stays) {
                Vector3d from = sky(hit, i - 1);
                Vector3d to = new Vector3d(from).lerp(sky(hit, i), drawn);
                ShotFx.stretch(stage, "linia" + i, ShotFx.OWN + "gwiazda_nic", ShotFx.WHITE, from, to, 1);
            }
        }
    }

    private static int order(int index) {
        return index == STARS / 2 ? STARS - 1 : index < STARS / 2 ? index : index - 1;
    }

    private static Vector3d sky(Hit hit, int index) {
        Vector3d right = ShotKit.right(hit.ahead());
        return hit.around(0, hit.reach(1.1), hit.height() + 2.5 + SKY[index][1]).fma(SKY[index][0], right);
    }

    /** Where a star falls: around the animal, and the last one on it. */
    private static Vector3d target(Hit hit, int order) {
        return order == STARS - 1
                ? hit.middle()
                : hit.around(order * 2.399963 + .5, hit.reach(.35) + .3 * ShotKit.noise(order, 1), .15);
    }

    /** What a fallen star leaves for a few ticks. */
    private void landed(ShotStage stage, Hit hit, int order) {
        int since = hit.age() - (int) Math.ceil(leaves(order) + FALLING);
        if (since < 0 || since > 5) {
            return;
        }
        Vector3d spot = target(hit, order);
        if (since == 0) {
            stage.sound("luk_gwiazd.spadanie", .7, .85 + order * .09);
            ShotFx.sparks(stage, dice, spot, 12, 1.9, 7, GOLD, PINK, BLUE);
        }
        ShotFx.sign(stage, "upadek" + order, "burst", GOLD, new Vector3d(spot).add(0, .2, 0), since / 6.0, 1.3);
        ShotFx.wave(stage, "krazek" + order, "ring", order % 2 == 0 ? PINK : BLUE, spot, since, 6, 3);
    }

    private void burst(ShotStage stage, Hit hit, int since) {
        Vector3d middle = hit.middle();
        Vector3d floor = hit.floor();
        if (since == 0) {
            stage.sound("luk_gwiazd.final", 1, 1);
            ShotFx.sparks(stage, dice, middle, 90, 6.4, 12, GOLD, PINK, BLUE, ShotFx.WHITE);
        }
        ShotFx.flash(stage, middle, GOLD, since, 5, 5);
        ShotFx.wave(stage, "fala0", "shock", PINK, new Vector3d(floor).add(0, .12, 0), since, 8, 14);
        ShotFx.wave(stage, "fala1", "ring", GOLD, new Vector3d(floor).add(0, .32, 0), since - 1, 8, 14);
        ShotFx.wave(stage, "fala2", "ripple", BLUE, new Vector3d(floor).add(0, .5, 0), since - 3, 8, 13);
        for (int i = 0; i < SPLINTERS && since < 16; i++) {
            Vector3d spot =
                    ShotFx.thrown(middle, i, since * .8, .27, .48, hit.feet().y() + .12);
            double left = 1 - ShotKit.between(since, 9, 16);
            String look = i % 3 == 0 ? "gwiazda_duza" : i % 3 == 1 ? "gwiazda_mala" : "gwiazda_iskra";
            stage.part("odprysk" + i, look, spot, ShotFx.tumbling(i, since), (i % 3 == 0 ? .3 : .55) * left);
        }
    }
}
