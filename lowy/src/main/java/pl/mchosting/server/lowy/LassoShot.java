package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * The Hunter's Bow: the arrow pulls a rope behind it, runs twice around the animal and the rope pulls tight. Pegs hold
 * the animal until the rope falls off.
 */
final class LassoShot implements ShotShow {

    private static final int STRAW = 0xe2c78f;
    private static final int EARTH = 0x8a6a3d;
    private static final int TIGHT = 8;
    private static final int END = 22;
    private static final int LOOSE = 16;
    private static final double TURNS = 2;
    /** Pieces of rope on each turn around the animal. */
    private static final int ROUND = 9;

    private static final int LOOPS = 3;
    private static final double ARROW = 1.5;

    private final ShotKit.Dice dice;

    LassoShot(ShotKit.Dice dice) {
        this.dice = dice;
    }

    @Override
    public int hitTicks() {
        return END;
    }

    @Override
    public int blow() {
        return TIGHT;
    }

    /** The rope lifts the animal only a little. */
    @Override
    public double lift(int age) {
        return ShotKit.hop(age - TIGHT, .55, 6);
    }

    @Override
    public double spin(int age) {
        return 0;
    }

    /** A noose turns around the bow. */
    @Override
    public void draw(ShotStage stage, Vector3dc hand, Vector3dc ahead, int age, double drawn) {
        if (age == 0) {
            stage.sound("luk_mysliwego.naciag", 1, 1);
        }
        Quaternionf turn = ShotKit.standing(ahead).rotateY((float) (age * .5));
        stage.part("petla", "mysliwy_petla", hand, turn, 1.5 - drawn * 1.05);
    }

    @Override
    public void fly(ShotStage stage, Flight flight) {
        int age = flight.age();
        if (age == 0) {
            stage.sound("luk_mysliwego.strzal", 1, 1);
        }
        Quaternionf turn = ShotKit.facing(flight.ahead(), ShotKit.UP).rotateZ((float) (age * .8));
        stage.part("strzala", "mysliwy_strzala", flight.at(), turn, ARROW);
        Vector3d right = ShotKit.right(flight.ahead());
        double length = Math.min(9, flight.from().distance(flight.at()));
        List<Vector3d> rope = new ArrayList<>();
        for (int i = 0; i <= 8; i++) {
            double back = .8 + i * (length - .8) / 8;
            double loose = Math.min(1, back / 3);
            rope.add(new Vector3d(flight.at())
                    .fma(-back, flight.ahead())
                    .fma(Math.sin(age * 1.1 + back * 1.2) * .24 * loose, right)
                    .add(0, Math.cos(age * .9 + back * .9) * .16 * loose - back * .03, 0));
        }
        ShotFx.rope(stage, "lina", "mysliwy_lina", rope, .8);
        ShotFx.tail(stage, dice, flight, .3, .2, STRAW, EARTH);
    }

    @Override
    public void hit(ShotStage stage, Hit hit) {
        int age = hit.age();
        if (age == 0) {
            stage.sound("luk_mysliwego.lina", 1, 1);
            ShotFx.sparks(stage, dice, hit.touch(), 14, 1.6, 6, STRAW, EARTH);
        }
        pegs(stage, hit);
        if (age < TIGHT) {
            winding(stage, hit);
        } else {
            tied(stage, hit, age - TIGHT);
        }
    }

    /** The arrow runs around the animal and lays the rope along its way. */
    private void winding(ShotStage stage, Hit hit) {
        double now = hit.age() + 1;
        Vector3d head = path(hit, now);
        Vector3d ahead = new Vector3d(head).sub(path(hit, now - .5)).normalize();
        stage.part("strzala", "mysliwy_strzala", head, ShotKit.facing(ahead, ShotKit.UP), ARROW);
        List<Vector3d> rope = new ArrayList<>();
        int pieces = (int) (TURNS * ROUND);
        for (int i = 0; i <= pieces; i++) {
            double laid = (double) TIGHT * i / pieces;
            if (laid >= now - .3) {
                break;
            }
            // Where the arrow passed some ticks ago the rope is already closer to the body.
            Vector3d spot = path(hit, laid);
            double closer = 1 - .3 * ShotKit.ease((now - laid) / 4);
            rope.add(new Vector3d(
                    ShotKit.mix(hit.feet().x(), spot.x, closer),
                    spot.y,
                    ShotKit.mix(hit.feet().z(), spot.z, closer)));
        }
        rope.add(head);
        ShotFx.rope(stage, "lina", "mysliwy_lina", rope, .9);
        for (int i = 0; i < 4; i++) {
            Vector3d dust = hit.around(dice.roll() * 7, hit.reach(.5), .1);
            stage.spark(dust, new Vector3d(dust).add(dice.wobble() * .5, .4, dice.wobble() * .5), EARTH, 7);
        }
    }

    /** Three loops hold the animal. They jump tight, and in the end they fall to the ground. */
    private void tied(ShotStage stage, Hit hit, int since) {
        if (since == 0) {
            stage.sound("luk_mysliwego.zacisk", 1, 1);
            stage.crumbs(ShotStage.Crumb.STRAW, hit.middle(), 26, hit.width() * 1.6);
            ShotFx.skirt(stage, dice, ShotStage.Puff.CLOUD, hit.floor(), 18, .22);
            ShotFx.sparks(stage, dice, hit.middle(), 26, 2.6, 8, STRAW, ShotFx.WHITE);
        }
        ShotFx.wave(stage, "fala", "shock", STRAW, new Vector3d(hit.floor()).add(0, .05, 0), since, 6, 7);
        int age = hit.age();
        double fallen = ShotKit.between(age, LOOSE, LOOSE + 3);
        double gone = ShotKit.between(age, LOOSE + 3, END);
        double tight = 1.05 * hit.width() * (1 + .5 * Math.exp(-since * 1.1) * Math.cos(since * 2.4));
        Vector3d[] loops = new Vector3d[LOOPS];
        for (int i = 0; i < LOOPS; i++) {
            double high = hit.height() * (.22 + .26 * i) + lift(age);
            loops[i] = new Vector3d(hit.feet()).add(0, ShotKit.mix(high, .1 + i * .06, fallen), 0);
            Quaternionf turn = ShotKit.turned(i * 2.1).rotateX((float) (.12 * (i - 1)));
            double size = (tight + fallen * .5) * 1.42 * (1 - gone);
            stage.part("petla" + i, "mysliwy_petla", loops[i], turn, Math.max(.05, size));
        }
        if (fallen > .3) {
            return;
        }
        for (int i = 0; i < 3; i++) {
            Vector3d peg = peg(hit, i);
            Vector3d out = new Vector3d(peg).sub(loops[1]).setComponent(1, 0).normalize();
            Vector3d from = new Vector3d(loops[i]).fma(tight * .7, out);
            Vector3d sag = new Vector3d(from).lerp(peg, .5).sub(0, .1 + .2 * Math.exp(-since * .5), 0);
            ShotFx.rope(stage, "napiete" + i, "mysliwy_lina", List.of(from, sag, new Vector3d(peg).add(0, .25, 0)), .8);
        }
    }

    private static Vector3d peg(Hit hit, int i) {
        return hit.around(Math.PI / 3 + i * 2 * Math.PI / 3, hit.reach(1.7), .2);
    }

    /** Three pegs are hammered into the ground around the animal. */
    private void pegs(ShotStage stage, Hit hit) {
        int age = hit.age();
        for (int i = 0; i < 3; i++) {
            int start = 2 + i;
            if (age < start) {
                continue;
            }
            double in = ShotKit.ease((age - start + 1) / 2.0);
            double gone = ShotKit.between(age, LOOSE + 2, END);
            Vector3d spot = peg(hit, i).add(0, 1.2 * (1 - in), 0);
            stage.part("kolek" + i, "mysliwy_kolek", spot, ShotKit.turned(i).rotateX(.18f), 1.1 * (1 - gone));
            if (age == start + 1) {
                stage.crumbs(ShotStage.Crumb.EARTH, spot, 8, .5);
            }
        }
    }

    /** Where the arrow is while it runs around the animal, in ticks from the hit. */
    private static Vector3d path(Hit hit, double time) {
        if (time <= 0) {
            return new Vector3d(hit.touch()).fma(hit.speed() * time, hit.ahead());
        }
        double u = Math.min(1, time / TIGHT);
        double near = Math.hypot(
                hit.touch().x() - hit.feet().x(), hit.touch().z() - hit.feet().z());
        double out = ShotKit.mix(near, hit.reach(.75), ShotKit.ease(time / 1.6));
        double high = ShotKit.mix(hit.touch().y() - hit.feet().y(), hit.height() * (.85 - .65 * u), ShotKit.ease(time));
        return hit.around(Math.PI + TURNS * 2 * Math.PI * u, out, high);
    }
}
