package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * The Trident of the Depths: it flies in a spiral of water. A pool opens under the animal, a fin circles in it, and a
 * shark leaps out, grabs the animal in its jaws and falls back into the water without it.
 */
final class SharkShot implements ShotShow {

    private static final int AQUA = 0x3fd0e8;
    private static final int DEEP = 0x1481b5;
    private static final int FOAM = 0xe8fbff;
    private static final int CIRCLES = 6;
    private static final int LEAPS = 7;
    private static final int BITE = 9;
    /** The leap: the tick at its top, how high the jaws are then, and how fast the shark falls. */
    private static final double TOP_TICK = 12.6;

    private static final double TOP = 2.35;
    private static final double PULL = .15;
    private static final int OPENS = 14;
    private static final int SPLASH = 17;
    private static final int LEAVES = 21;
    private static final int END = 28;
    private static final int DROPS = 14;

    private final ShotKit.Dice dice;

    SharkShot(ShotKit.Dice dice) {
        this.dice = dice;
    }

    @Override
    public int hitTicks() {
        return END;
    }

    @Override
    public int blow() {
        return BITE;
    }

    @Override
    public View view() {
        return new View(4.8, 1.1, 5.8);
    }

    /** The shark's jaws above the ground, {@code age} ticks into the hit: it is thrown up and falls like a stone. */
    private static double jaws(int age) {
        double from = age - TOP_TICK;
        return TOP - PULL * from * from;
    }

    /** The animal rides up and down in the jaws. */
    @Override
    public double lift(int age) {
        return age < BITE ? 0 : Math.max(0, jaws(age) + .15);
    }

    /** Water gathers around the trident. */
    @Override
    public void draw(ShotStage stage, Vector3dc hand, Vector3dc ahead, int age, double drawn) {
        if (age == 0) {
            stage.sound("trojzab_glebin.naciag", 1, 1);
        }
        Vector3d right = ShotKit.right(ahead);
        for (int i = 0; i < 5; i++) {
            double angle = age * .55 + i * 2 * Math.PI / 5;
            double wide = 1.05 - drawn * .5;
            Vector3d spot =
                    new Vector3d(hand).fma(Math.cos(angle) * wide, right).add(0, Math.sin(angle) * wide, 0);
            stage.part("kropla" + i, "woda_kropla", spot, ShotFx.tumbling(i, age), .3 + .35 * drawn);
        }
        stage.puff(ShotStage.Puff.SPLASH, hand, dice.anywhere().mul(.2));
    }

    @Override
    public void fly(ShotStage stage, Flight flight) {
        int age = flight.age();
        if (age == 0) {
            stage.sound("trojzab_glebin.strzal", 1, 1);
            ShotFx.sparks(stage, dice, flight.at(), 18, 2, 4, AQUA, FOAM, DEEP);
        }
        Quaternionf turn = ShotKit.facing(flight.ahead(), ShotKit.UP).rotateZ((float) (age * .3));
        stage.part("trojzab", "glebiny_trojzab", new Vector3d(flight.at()).fma(.9, flight.ahead()), turn, 1.9);
        Vector3d right = ShotKit.right(flight.ahead());
        double grown = ShotKit.ease((age + .5) / 2.5);
        for (int side = 0; side < 2; side++) {
            List<Vector3d> points = new ArrayList<>();
            for (int k = 0; k <= 6; k++) {
                double angle = age * .95 - k * .8 + side * Math.PI;
                double wide = (.34 + .09 * k) * grown;
                points.add(new Vector3d(flight.at())
                        .fma(.5 - k * .6 * grown, flight.ahead())
                        .fma(Math.cos(angle) * wide, right)
                        .add(0, Math.sin(angle) * wide, 0));
            }
            ShotFx.rope(stage, "woda" + side + "_", "woda_wstega", points, 1.5);
        }
        ShotFx.tail(stage, dice, flight, .4, .6, AQUA, FOAM, DEEP);
        for (int i = 0; i < 3; i++) {
            Vector3d spot = new Vector3d(flight.at()).fma(-1.2 - dice.roll() * flight.speed(), flight.ahead());
            stage.puff(ShotStage.Puff.SPLASH, spot, dice.anywhere().mul(.2));
        }
    }

    @Override
    public void hit(ShotStage stage, Hit hit) {
        int age = hit.age();
        Vector3d floor = hit.floor();
        if (age == 0) {
            stage.sound("trojzab_glebin.pletwa", 1, 1);
            ShotFx.sparks(stage, dice, hit.touch(), 24, 2.4, 7, AQUA, FOAM, DEEP);
            ShotFx.spray(stage, dice, ShotStage.Puff.SPLASH, hit.touch(), 24, .5);
        }
        double dry = ShotKit.between(age, LEAVES, END);
        ShotFx.light(stage, hit, AQUA, .35 + .65 * dry, 9);
        double pool = hit.reach(1.8) * 2 * ShotKit.pop((age + 1) / 4.0) * (1 - dry);
        if (pool > .05) {
            Vector3d low = new Vector3d(floor).add(0, .02, 0);
            stage.part("tafla", "woda_tafla", low, ShotKit.turned(age * .05), pool);
        }
        ShotFx.wave(stage, "kolo0", "ripple", FOAM, new Vector3d(floor).add(0, .06, 0), age, 7, 9);
        ShotFx.wave(stage, "kolo1", "ripple", FOAM, new Vector3d(floor).add(0, .06, 0), age - LEAPS, 7, 12);
        ShotFx.wave(stage, "kolo2", "ripple", FOAM, new Vector3d(floor).add(0, .06, 0), age - SPLASH, 8, 13);
        if (age <= CIRCLES) {
            fin(stage, hit);
        }
        shark(stage, hit);
        crown(stage, "plusk0", hit, age - LEAPS, 1);
        crown(stage, "plusk1", hit, age - SPLASH, 1.15);
        if (age == LEAPS) {
            stage.sound("trojzab_glebin.rekin", 1, 1);
            ShotFx.spray(stage, dice, ShotStage.Puff.SPLASH, floor, 50, 1);
        }
        if (age == SPLASH) {
            stage.sound("trojzab_glebin.plusk", 1, 1);
            ShotFx.spray(stage, dice, ShotStage.Puff.SPLASH, floor, 60, 1.1);
            ShotFx.sparks(stage, dice, floor, 26, 3.4, 9, AQUA, FOAM);
        }
        drops(stage, hit, 0, age - LEAPS);
        drops(stage, hit, DROPS, age - SPLASH);
        if (age >= BITE) {
            bitten(stage, hit, age - BITE);
        }
    }

    /** The fin cuts a circle around the animal and dives. */
    private void fin(ShotStage stage, Hit hit) {
        int age = hit.age();
        double angle = -.9 + age * .92;
        double high = ShotKit.mix(-1.5, .1, ShotKit.ease((age + 1) / 2.0)) - 1.6 * ShotKit.ease(age - CIRCLES + 1.0);
        Vector3d at = hit.around(angle, hit.reach(1.05), high);
        Vector3d ahead = hit.around(angle + Math.PI / 2, 1, 0).sub(hit.feet());
        Quaternionf turn = ShotKit.facing(ahead, ShotKit.UP).rotateZ((float) (.22));
        stage.part("pletwa", "rekin_pletwa", at, turn, 1.35 + .15 * hit.height());
        Vector3d wake = hit.around(angle - .3, hit.reach(1.05), .15);
        for (int i = 0; i < 4; i++) {
            stage.puff(ShotStage.Puff.SPLASH, wake, dice.anywhere().mul(.4).add(0, .2, 0));
        }
        stage.spark(wake, new Vector3d(wake).fma(-1.2, ahead).add(0, .3, 0), FOAM, 6);
    }

    /** The shark shoots up out of the pool. The hunter sees it from the side, with the animal between its jaws. */
    private static void shark(ShotStage stage, Hit hit) {
        int age = hit.age();
        double high = jaws(age);
        double size = 1.35 + .5 * Math.max(hit.width(), hit.height());
        if (age < CIRCLES || high < -2.6 * size) {
            return;
        }
        // Its back is on the right and a little away from the hunter, so that the open mouth can be seen.
        Vector3d back = ShotKit.right(hit.ahead())
                .mul(Math.cos(.55))
                .add(new Vector3d(hit.ahead().x(), 0, hit.ahead().z())
                        .normalize()
                        .mul(Math.sin(.55)));
        double shut = ShotKit.between(age, BITE - 1.6, BITE);
        double open = ShotKit.mix(1.35, .72, shut)
                - .14 * ShotKit.hop(age - BITE - 1, 1, 4) * shut
                + .75 * ShotKit.between(age, OPENS, OPENS + 2);
        double lean = .1 * Math.sin(age * .5);
        Vector3d hinge = new Vector3d(hit.feet()).add(0, high, 0);
        Quaternionf snout = upright(back, lean + open / 2);
        stage.part("rekin_glowa", "rekin_glowa", hinge, snout, size);
        stage.part("rekin_szczeka", "rekin_szczeka", hinge, new Quaternionf(snout).rotateX((float) open), size);
        Quaternionf trunk = upright(back, lean);
        Vector3d body = trunk.transform(new Vector3d(0, 0, -.84 * size)).add(hinge);
        stage.part("rekin_tulow", "rekin_tulow", body, trunk, size);
        Quaternionf swings = new Quaternionf(trunk).rotateY((float) (.35 * Math.sin(age * 1.3)));
        Vector3d tail = swings.transform(new Vector3d(0, 0, -.5 * size))
                .add(trunk.transform(new Vector3d(0, 0, -.42 * size)))
                .add(body);
        stage.part("rekin_ogon", "rekin_ogon", tail, swings, size);
    }

    /** The turn of a model that looks up, with its back to one side, leaning that way by {@code lean} radians. */
    private static Quaternionf upright(Vector3dc back, double lean) {
        Vector3d ahead = new Vector3d(back).mul(Math.sin(lean)).add(0, Math.cos(lean), 0);
        Vector3d up = new Vector3d(back).mul(Math.cos(lean)).add(0, -Math.sin(lean), 0);
        return ShotKit.facing(ahead, up);
    }

    /** A crown of water that stands up and falls apart. */
    private static void crown(ShotStage stage, String key, Hit hit, int since, double high) {
        double up = ShotKit.hop(since + 1, high, 8);
        if (since < 0 || up <= .05) {
            return;
        }
        double wide = hit.reach(.7) * 2 * (.75 + since * .1);
        stage.model(
                key,
                ShotFx.OWN + "woda_plusk",
                ShotFx.WHITE,
                hit.floor(),
                ShotKit.turned(since * .08),
                new Vector3d(wide, up, wide));
    }

    private static void drops(ShotStage stage, Hit hit, int first, int since) {
        if (since < 0 || since > 10) {
            return;
        }
        for (int i = first; i < first + DROPS; i++) {
            Vector3d spot =
                    ShotFx.thrown(hit.floor(), i, since + .5, .3, .5, hit.feet().y() - .2);
            if (spot.y > hit.feet().y()) {
                stage.part("kropla" + i, "woda_kropla", spot, ShotFx.tumbling(i, since), .9 - since * .05);
            }
        }
    }

    private void bitten(ShotStage stage, Hit hit, int since) {
        Vector3d middle = hit.middle();
        if (since == 0) {
            ShotFx.sparks(stage, dice, middle, 60, 5, 10, AQUA, FOAM, DEEP);
            ShotFx.spray(stage, dice, ShotStage.Puff.CRIT, middle, 20, .8);
        }
        ShotFx.flash(stage, middle, AQUA, since, 4, 3.6);
        ShotFx.wave(stage, "fala0", "shock", AQUA, new Vector3d(hit.floor()).add(0, .14, 0), since, 7, 13);
        ShotFx.wave(stage, "fala1", "ring", FOAM, new Vector3d(hit.floor()).add(0, .36, 0), since - 2, 7, 13);
    }
}
