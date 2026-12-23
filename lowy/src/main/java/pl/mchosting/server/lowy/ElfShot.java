package pl.mchosting.server.lowy;

import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * The Elven Bow: three arrows of light braid around each other. They climb around the animal out of a circle of runes,
 * come down as a pillar of light, and flowers and butterflies stay behind.
 */
final class ElfShot implements ShotShow {

    private static final int GREEN = 0x6fe08a;
    private static final int LIGHT = 0xd2ffc0;
    private static final int GOLD = 0xffdf75;
    private static final int PINK = 0xffb3e2;
    private static final int ARROWS = 3;
    private static final int CLIMB = 8;
    private static final int STRIKE = 10;
    private static final int END = 30;
    private static final int RUNES = 6;
    private static final int FLOWERS = 9;
    private static final int PETALS = 18;
    private static final int BUTTERFLIES = 4;
    private static final int WILT = 25;

    private final ShotKit.Dice dice;

    ElfShot(ShotKit.Dice dice) {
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
        return new View(4.4, 1, 5);
    }

    /** Runes light up around the bow. */
    @Override
    public void draw(ShotStage stage, Vector3dc hand, Vector3dc ahead, int age, double drawn) {
        if (age == 0) {
            stage.sound("luk_elfi.naciag", 1, 1);
        }
        Quaternionf turn = ShotKit.standing(ahead).rotateY((float) (age * .12));
        stage.model(
                "krag",
                ShotKit.fading("legendy/fx/circle", .75 - drawn * .75),
                GREEN,
                hand,
                turn,
                ShotKit.flat(.5 + drawn * .5));
        if (dice.roll() < .3 + drawn) {
            Vector3d from = dice.anywhere().mul(1.1).add(hand);
            stage.spark(from, hand, dice.roll() < .5 ? GOLD : GREEN, 6);
        }
    }

    @Override
    public void fly(ShotStage stage, Flight flight) {
        int age = flight.age();
        if (age == 0) {
            stage.sound("luk_elfi.strzal", 1, 1);
        }
        for (int i = 0; i < ARROWS; i++) {
            double wide = .5 * ShotKit.ease((age + 1) / 3.0);
            Vector3d head = braid(flight, i, 0, wide);
            Vector3d ahead = new Vector3d(head).sub(braid(flight, i, .5, wide)).normalize();
            stage.part("strzala" + i, "elf_strzala", head, ShotKit.facing(ahead, ShotKit.UP), 1.25);
            Vector3d before = braid(flight, i, .7, wide);
            for (int k = 1; k <= 3; k++) {
                Vector3d next = braid(flight, i, .7 + k * .65, wide);
                ShotFx.stretch(
                        stage,
                        "wstega" + i + "_" + k,
                        ShotFx.OWN + "elf_wstega",
                        ShotFx.WHITE,
                        before,
                        next,
                        .9 - k * .22);
                before = next;
            }
        }
        ShotFx.tail(stage, dice, flight, .5, .35, GOLD, GREEN, LIGHT);
    }

    /** A place {@code back} blocks behind the head of one of the braided arrows. */
    private static Vector3d braid(Flight flight, int index, double back, double wide) {
        double angle = flight.age() * 1.1 - back * .9 + index * 2 * Math.PI / ARROWS;
        return new Vector3d(flight.at())
                .fma(-back, flight.ahead())
                .fma(Math.cos(angle) * wide, ShotKit.right(flight.ahead()))
                .add(0, Math.sin(angle) * wide, 0);
    }

    @Override
    public void hit(ShotStage stage, Hit hit) {
        int age = hit.age();
        if (age == 0) {
            stage.sound("luk_elfi.runy", 1, 1);
            ShotFx.sparks(stage, dice, hit.touch(), 18, 2, 7, GREEN, GOLD);
        }
        circle(stage, hit);
        if (age < STRIKE) {
            climb(stage, hit);
        } else {
            bloom(stage, hit, age - STRIKE);
        }
    }

    /** The circle of runes on the ground; the runes float up from its edge. */
    private static void circle(ShotStage stage, Hit hit) {
        int age = hit.age();
        double grown = ShotKit.pop((age + 1) / 4.0);
        double gone = ShotKit.between(age, STRIKE + 6, WILT);
        double wide = hit.reach(1.5);
        Vector3d floor = hit.floor();
        ShotFx.light(stage, hit, GREEN, .3 + .7 * gone, wide * 2.7 * grown);
        ShotFx.lying(stage, "krag", "circle", GREEN, floor, age * .09, gone, wide * 2 * grown);
        ShotFx.lying(
                stage,
                "krag2",
                "ring",
                GOLD,
                new Vector3d(floor).add(0, .04, 0),
                0,
                .25 + .75 * gone,
                wide * 2.25 * grown);
        for (int i = 0; i < RUNES && age >= 2; i++) {
            double up = ShotKit.ease((age - 2 - i * .4) / 7);
            Vector3d spot = hit.around(i * 2 * Math.PI / RUNES + age * .09, wide, .3 + up * 1.5);
            String rune = "rune_" + (char) ('a' + i % 4);
            ShotFx.sign(stage, "runa" + i, rune, i % 2 == 0 ? LIGHT : GOLD, spot, 1 - up + gone, .62);
        }
    }

    /** The arrows climb around the animal, meet above it and turn to the ground. */
    private void climb(ShotStage stage, Hit hit) {
        int age = hit.age();
        for (int i = 0; i < ARROWS; i++) {
            Vector3d head = spiral(hit, i, age + 1);
            Vector3d way = head.sub(spiral(hit, i, age + .4), new Vector3d());
            Vector3d ahead = way.lengthSquared() < 1e-6 ? new Vector3d(0, -1, 0) : way.normalize();
            stage.part("strzala" + i, "elf_strzala", head, ShotKit.facing(ahead, hit.ahead()), 1.35);
            Vector3d before = head;
            for (int k = 1; k <= 4; k++) {
                Vector3d next = spiral(hit, i, age + 1 - k * .75);
                ShotFx.stretch(
                        stage,
                        "wstega" + i + "_" + k,
                        ShotFx.OWN + "elf_wstega",
                        ShotFx.WHITE,
                        before,
                        next,
                        1.1 - k * .22);
                before = next;
            }
            stage.spark(head, new Vector3d(head).sub(0, .9, 0), i % 2 == 0 ? GOLD : GREEN, 9);
        }
    }

    private static Vector3d spiral(Hit hit, int index, double time) {
        double top = hit.height() + 2.8;
        double u = Math.clamp(time / CLIMB, 0, 1);
        double start = Math.PI + index * 2 * Math.PI / ARROWS;
        double out = hit.reach(.75) * (1 - u * u);
        double high = ShotKit.mix(hit.height() * .5, top, Math.pow(u, 1.25));
        Vector3d spot = hit.around(start + u * 7.5, out, high);
        if (time > CLIMB) {
            double down = Math.min(1, (time - CLIMB) / (STRIKE - CLIMB));
            spot.y = ShotKit.mix(hit.feet().y() + top, hit.feet().y() + hit.height() * .5, down * down);
        }
        return spot;
    }

    private void bloom(ShotStage stage, Hit hit, int since) {
        Vector3d floor = hit.floor();
        Vector3d middle = hit.middle();
        if (since == 0) {
            stage.sound("luk_elfi.rozkwit", 1, 1);
            ShotFx.sparks(stage, dice, middle, 60, 5, 11, GREEN, GOLD, LIGHT, PINK);
        }
        Vector3d sky = new Vector3d(floor).add(0, 9, 0);
        double gone = since / 8.0;
        ShotFx.beam(stage, "slup", LIGHT, floor, sky, gone, 3.4 - since * .3);
        ShotFx.beam(stage, "slup2", ShotFx.WHITE, floor, sky, gone + .1, 1.5 - since * .15);
        ShotFx.flash(stage, middle, LIGHT, since, 4, 3);
        ShotFx.wave(stage, "fala0", "ripple", GREEN, new Vector3d(floor).add(0, .1, 0), since, 8, 13);
        ShotFx.wave(stage, "fala1", "ring", GOLD, new Vector3d(floor).add(0, .3, 0), since - 2, 8, 13);
        flowers(stage, hit, since);
        for (int i = 0; i < PETALS && since < 16; i++) {
            Vector3d spot =
                    ShotFx.thrown(middle, i, since * .72, .19, .36, hit.feet().y() + .06);
            double size = .36 * (1 - ShotKit.between(since, 10, 16));
            stage.model(
                    "platek" + i,
                    "legendy/fx/petal",
                    i % 3 == 0 ? ShotFx.WHITE : PINK,
                    spot,
                    ShotFx.tumbling(i, since),
                    ShotKit.cube(size));
        }
        butterflies(stage, hit, since);
    }

    private static void flowers(ShotStage stage, Hit hit, int since) {
        double wilt = 1 - ShotKit.between(since + STRIKE, WILT, END);
        for (int i = 0; i < FLOWERS; i++) {
            double grown = ShotKit.pop((since - i * .5) / 5) * wilt;
            if (grown < .04) {
                continue;
            }
            double angle = i * 2 * Math.PI / FLOWERS + ShotKit.noise(i, 1) * .4;
            double out = hit.reach(.55) + ShotKit.noise(i, 2) * 1.1;
            Quaternionf turn = ShotKit.turned(i * 1.3).rotateX((float) (.12 * Math.sin(since * .5 + i)));
            stage.part(
                    "kwiat" + i,
                    i % 2 == 0 ? "elf_kwiat_a" : "elf_kwiat_b",
                    hit.around(angle, out, 0),
                    turn,
                    grown * (.95 + .5 * ShotKit.noise(i, 3)));
        }
    }

    private static void butterflies(ShotStage stage, Hit hit, int since) {
        for (int i = 0; i < BUTTERFLIES; i++) {
            double time = since - 1 - i * .8;
            double size = Math.min(ShotKit.ease(time / 3), 1 - ShotKit.between(since, 15, 20)) * .62;
            if (size < .04) {
                continue;
            }
            double angle = i * 1.7 + time * .22;
            double out = hit.reach(.5) + .5 + time * .05;
            Vector3d spot = hit.around(angle, out, .8 + time * .14 + .25 * Math.sin(time * .8 + i));
            Vector3d ahead =
                    hit.around(angle + .2, out, .9 + time * .15).sub(spot).normalize();
            Quaternionf body = ShotKit.facing(ahead, ShotKit.UP);
            double flap = .15 + 1.05 * Math.abs(Math.sin(time * 1.3 + i));
            stage.part("motyl_l" + i, "elf_motyl_l", spot, new Quaternionf(body).rotateZ((float) flap), size);
            stage.part("motyl_p" + i, "elf_motyl_p", spot, new Quaternionf(body).rotateZ((float) -flap), size);
        }
    }
}
