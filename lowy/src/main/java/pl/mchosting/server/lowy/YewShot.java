package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * The Yew Bow: a living arrow. Roots break out of the ground around the animal and close over it, and a small yew
 * grows behind it.
 */
final class YewShot implements ShotShow {

    private static final int LEAF = 0x6f9c46;
    private static final int YOUNG = 0xb8dd6a;
    private static final int BARK = 0x7a5638;
    private static final int ROOTS = 6;
    private static final int PIECES = 5;
    private static final int CLENCH = 9;
    private static final int END = 28;
    private static final int LEAVES = 18;
    /** Ticks a root needs to grow, and the tick when all of them go back into the ground. */
    private static final double GROWING = 5;

    private static final int BACK = 21;

    private final ShotKit.Dice dice;

    YewShot(ShotKit.Dice dice) {
        this.dice = dice;
    }

    @Override
    public int hitTicks() {
        return END;
    }

    @Override
    public int blow() {
        return CLENCH;
    }

    @Override
    public double lift(int age) {
        return ShotKit.hop(age - CLENCH, .5, 7);
    }

    @Override
    public double spin(int age) {
        return 0;
    }

    /** Leaves gather around the bow. */
    @Override
    public void draw(ShotStage stage, Vector3dc hand, Vector3dc ahead, int age, double drawn) {
        if (age == 0) {
            stage.sound("luk_cisowy.naciag", 1, 1);
        }
        leaves(stage, hand, ahead, age, 4, 1 - drawn * .6, .3);
    }

    /** Leaves that whirl around a place. */
    private static void leaves(
            ShotStage stage, Vector3dc middle, Vector3dc ahead, int age, int count, double wide, double size) {
        Vector3d right = ShotKit.right(ahead);
        for (int i = 0; i < count; i++) {
            double angle = age * .5 + i * 2 * Math.PI / count;
            Vector3d spot = new Vector3d(middle)
                    .fma(Math.cos(angle) * wide, right)
                    .add(0, Math.sin(angle) * wide, 0)
                    .fma(-.35 * i, ahead);
            stage.model(
                    "lisc" + i,
                    "legendy/fx/leaf",
                    i % 2 == 0 ? LEAF : YOUNG,
                    spot,
                    ShotFx.tumbling(i, age),
                    ShotKit.cube(size));
        }
    }

    @Override
    public void fly(ShotStage stage, Flight flight) {
        int age = flight.age();
        if (age == 0) {
            stage.sound("luk_cisowy.strzal", 1, 1);
        }
        Quaternionf turn = ShotKit.facing(flight.ahead(), ShotKit.UP).rotateZ((float) (age * .6));
        stage.part("strzala", "cis_strzala", flight.at(), turn, 1.7);
        Vector3d behind = new Vector3d(flight.at()).fma(-.7, flight.ahead());
        leaves(stage, behind, flight.ahead(), age, 6, .55, .4);
        ShotFx.tail(stage, dice, flight, .4, .3, YOUNG, LEAF);
    }

    @Override
    public void hit(ShotStage stage, Hit hit) {
        int age = hit.age();
        Vector3d floor = hit.floor();
        if (age == 0) {
            stage.sound("luk_cisowy.korzenie", 1, 1);
            ShotFx.sparks(stage, dice, hit.touch(), 18, 2, 7, LEAF, YOUNG);
        }
        ShotFx.wave(stage, "fala0", "ripple", YOUNG, floor, age, 7, 8);
        double gone = ShotKit.between(age, BACK, END);
        ShotFx.light(stage, hit, YOUNG, .45 + .55 * gone, 7);
        ShotFx.lying(stage, "szczeliny", "cracks", BARK, floor, .7, gone, hit.reach(1.4) * 2 * ShotKit.ease(age / 4.0));
        for (int i = 0; i < ROOTS; i++) {
            root(stage, hit, i);
        }
        yew(stage, hit);
        if (age == CLENCH) {
            stage.sound("luk_cisowy.drzewo", 1, 1);
            stage.crumbs(ShotStage.Crumb.EARTH, hit.floor(), 30, hit.reach(1) * 2);
            ShotFx.sparks(stage, dice, hit.middle(), 40, 3.4, 9, LEAF, YOUNG, BARK);
        }
        ShotFx.wave(stage, "fala1", "shock", LEAF, new Vector3d(floor).add(0, .08, 0), age - CLENCH, 7, 9);
        falling(stage, hit, age - CLENCH);
    }

    /** One root: it bends out of the ground, over the animal, and at the blow it closes around it. */
    private void root(ShotStage stage, Hit hit, int index) {
        int age = hit.age();
        double start = index * .45;
        double grown = ShotKit.ease((age + 1 - start) / GROWING) * (1 - ShotKit.between(age, BACK, END));
        if (grown < .04) {
            return;
        }
        if (age == (int) Math.ceil(start)) {
            stage.crumbs(ShotStage.Crumb.EARTH, bend(hit, index, 0, 0), 9, .7);
        }
        double closed = ShotKit.between(age, CLENCH - 2, CLENCH) + .12 * ShotKit.hop(age - CLENCH, 1, 4);
        double sway = age < CLENCH - 2 ? Math.sin(age * 1.3 + index * 2) * .05 : 0;
        List<Vector3d> points = new ArrayList<>();
        for (int i = 0; i <= PIECES; i++) {
            points.add(bend(hit, index, grown * i / PIECES, closed + sway).add(0, lift(age) * i / PIECES, 0));
        }
        double thick = .62 + .16 * Math.min(1.6, hit.height());
        for (int i = 1; i <= PIECES; i++) {
            ShotFx.stretch(
                    stage,
                    "korzen" + index + "_" + i,
                    ShotFx.OWN + (i == PIECES ? "cis_czubek" : "cis_korzen"),
                    ShotFx.WHITE,
                    points.get(i - 1),
                    points.get(i),
                    thick * (1.15 - .13 * i) * (.4 + .6 * grown));
        }
    }

    /** A place on a root: {@code along} is 0 in the ground and 1 at its tip. */
    private static Vector3d bend(Hit hit, int index, double along, double closed) {
        double wide = hit.reach(.85) + .25 * ShotKit.noise(index, 1);
        double body = hit.width() * .5;
        double top = hit.height() * (1.02 + .3 * ShotKit.noise(index, 2)) + .45;
        double inward = Math.pow(along, 1.5);
        double out = ShotKit.mix(wide, ShotKit.mix(body * .9 + .35, body * .62, closed), inward);
        double belly = Math.sin(Math.PI * along) * .5 * (1 - closed);
        double high = top * Math.sin(Math.min(1, along * 1.12) * Math.PI / 2) * (1 - .16 * closed);
        double angle = .5 + index * 2 * Math.PI / ROOTS + along * (.35 + 1.1 * closed);
        return hit.around(angle, out + belly, high - .15);
    }

    private static void yew(ShotStage stage, Hit hit) {
        int age = hit.age();
        double trunk = ShotKit.pop((age - 4) / 7.0) * (1 - ShotKit.between(age, BACK + 1, END));
        double crown = ShotKit.pop((age - 7) / 7.0) * (1 - ShotKit.between(age, BACK, END - 1));
        if (age < 5) {
            return;
        }
        Vector3d foot = hit.around(-.45, hit.reach(2.1), 0);
        double size = 1.45;
        Quaternionf turn = ShotKit.turned(.6);
        if (trunk > .04) {
            stage.part("pien", "cis_pien", new Vector3d(foot).add(0, .5 * size * trunk, 0), turn, size * trunk);
        }
        if (crown > .04) {
            Vector3d top = new Vector3d(foot).add(0, 1.4 * size * trunk + .5 * crown, 0);
            stage.part("korona", "cis_korona", top, ShotKit.turned(.2), size * 1.05 * crown);
        }
    }

    /** Leaves shaken off by the blow. */
    private static void falling(ShotStage stage, Hit hit, int since) {
        if (since < 0 || since > 14) {
            return;
        }
        for (int i = 0; i < LEAVES; i++) {
            Vector3d from = i % 3 == 0 ? hit.around(-.45, hit.reach(2.1), 2.4) : hit.middle();
            double floor = hit.feet().y() + .08;
            Vector3d spot = ShotFx.thrown(from, i, since * .8, .2, .34, floor);
            double size = .42 * (1 - ShotKit.between(since, 9, 14.5));
            stage.model(
                    "opada" + i,
                    "legendy/fx/leaf",
                    i % 2 == 0 ? LEAF : YOUNG,
                    spot,
                    ShotFx.tumbling(i, spot.y <= floor ? 7 : since),
                    ShotKit.cube(size));
        }
    }
}
