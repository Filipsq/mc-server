package pl.mchosting.server.lowy;

import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * The Storm Trident: it flies inside rings of wind. Where it hits, a whirlwind stands up, lifts the animal and spins
 * it under a black cloud; two flashes of lightning run down the whirlwind and the third one strikes the animal.
 */
final class CycloneShot implements ShotShow {

    private static final int SKY = 0x9ed8ff;
    private static final int VIOLET = 0x6f68e0;
    private static final int GREY = 0xb8c4dc;
    private static final int RINGS = 8;
    private static final double STEP = .58;
    /** Ticks of the two warning flashes. */
    private static final int[] WARNS = {5, 8};

    private static final int STRIKE = 12;
    private static final int GRABBED = 2;
    private static final double HELD = 1.45;
    private static final int END = 27;

    private final ShotKit.Dice dice;

    CycloneShot(ShotKit.Dice dice) {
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
        return new View(5, 1.2, 6.8);
    }

    /** The whirlwind holds the animal up until the lightning throws it out. */
    @Override
    public double lift(int age) {
        int since = age - STRIKE;
        if (since < 0) {
            double up = ShotKit.between(age, GRABBED - 1, GRABBED + 4);
            return up * (HELD + .14 * Math.sin(age * .9));
        }
        return Math.max(0, HELD * (1 - ShotKit.ease((since - 1) / 5.0)) + ShotKit.hop(since, .8, 6));
    }

    @Override
    public double spin(int age) {
        return age >= GRABBED && age < STRIKE ? 44 : 0;
    }

    /** Wind runs around the trident and small sparks jump in it. */
    @Override
    public void draw(ShotStage stage, Vector3dc hand, Vector3dc ahead, int age, double drawn) {
        if (age == 0) {
            stage.sound("trojzab_sztormu.naciag", 1, 1);
        }
        for (int i = 0; i < 2; i++) {
            Quaternionf turn = ShotKit.standing(ahead).rotateY((float) (age * (i == 0 ? .7 : -.5)));
            double wide = (1.5 - i * .5) * (1.15 - .4 * drawn);
            Vector3d size = new Vector3d(wide, .5, wide);
            stage.model("wir" + i, gust(i), ShotFx.WHITE, hand, turn, size);
        }
        if (dice.roll() < .3 + drawn * .5) {
            Vector3d far = dice.anywhere().mul(1.1).add(hand);
            lightning(stage, "iskra", hand, far, 3, .12, .25);
        }
    }

    private static String gust(int index) {
        return ShotFx.OWN + (index % 2 == 0 ? "sztorm_wir_a" : "sztorm_wir_b");
    }

    @Override
    public void fly(ShotStage stage, Flight flight) {
        int age = flight.age();
        if (age == 0) {
            stage.sound("trojzab_sztormu.strzal", 1, 1);
            ShotFx.sparks(stage, dice, flight.at(), 18, 2, 4, SKY, VIOLET, ShotFx.WHITE);
        }
        Quaternionf turn = ShotKit.facing(flight.ahead(), ShotKit.UP).rotateZ((float) (age * .8));
        stage.part("trojzab", "sztorm_trojzab", new Vector3d(flight.at()).fma(.9, flight.ahead()), turn, 1.9);
        double grown = ShotKit.ease((age + .5) / 2.5);
        for (int i = 0; i < 4; i++) {
            Vector3d spot = new Vector3d(flight.at()).fma(.2 - i * .7 * grown, flight.ahead());
            Quaternionf whirls = ShotKit.standing(flight.ahead()).rotateY((float) (age * (1.1 - i * .15) + i));
            double wide = (.95 + i * .32) * grown;
            stage.model("wir" + i, gust(i), ShotFx.WHITE, spot, whirls, new Vector3d(wide, .9, wide));
        }
        // Electricity runs back along the wind; it has to keep up with the shot, so it glides.
        Vector3d right = ShotKit.right(flight.ahead());
        for (int i = 0; i < 2; i++) {
            double angle = age * 1.4 + i * Math.PI;
            Vector3d end = new Vector3d(flight.at())
                    .fma(-1.7, flight.ahead())
                    .fma(Math.cos(angle) * .7, right)
                    .add(0, Math.sin(angle) * .7, 0);
            var points = ShotKit.zigzag(new Vector3d(flight.at()).fma(.6, flight.ahead()), end, 4, .2, dice);
            ShotFx.rope(stage, "prad" + i + "_", "burza_piorun", points, .6);
        }
        ShotFx.tail(stage, dice, flight, .4, .6, SKY, VIOLET, GREY);
    }

    /** Lightning between two places: it jumps, so nothing glides. */
    private void lightning(
            ShotStage stage, String key, Vector3dc from, Vector3dc to, int pieces, double wild, double thick) {
        var points = ShotKit.zigzag(from, to, pieces, wild, dice);
        for (int i = 1; i < points.size(); i++) {
            Vector3d start = points.get(i - 1);
            Vector3d way = new Vector3d(points.get(i)).sub(start);
            double length = way.length();
            if (length < 1e-3) {
                continue;
            }
            Vector3d middle = new Vector3d(start).fma(.5, way);
            Quaternionf turn = ShotKit.facing(way.div(length), ShotKit.UP);
            Vector3d size = new Vector3d(thick, thick, length + .03 * thick);
            stage.flicker(key + "_" + i, ShotFx.OWN + "burza_piorun", ShotFx.WHITE, middle, turn, size);
        }
    }

    /** How much bigger the whirlwind is around a tall animal. */
    private static double big(Hit hit) {
        return Math.max(1, (hit.height() + 2.9) / (STEP * RINGS));
    }

    private static Vector3d top(Hit hit) {
        return new Vector3d(hit.feet()).add(0, STEP * RINGS * big(hit) + .3, 0);
    }

    @Override
    public void hit(ShotStage stage, Hit hit) {
        int age = hit.age();
        if (age == 0) {
            stage.sound("trojzab_sztormu.wir", 1, 1);
            ShotFx.sparks(stage, dice, hit.touch(), 22, 2.4, 7, SKY, VIOLET, ShotFx.WHITE);
            ShotFx.skirt(stage, dice, ShotStage.Puff.CLOUD, hit.floor(), 18, .25);
        }
        ShotFx.light(stage, hit, SKY, .4 + .6 * ShotKit.between(age, STRIKE + 5, END - 2), 9);
        for (int i = 0; i < RINGS; i++) {
            ring(stage, hit, i);
        }
        cloud(stage, hit);
        if (age < STRIKE) {
            sucked(stage, hit);
        }
        for (int i = 0; i < WARNS.length; i++) {
            int since = age - WARNS[i];
            if (since == 0 || since == 1) {
                Vector3d down = hit.around(2 + i * 2.4, hit.reach(1), .05);
                lightning(stage, "ostrzezenie" + i, below(hit), down, 8, .55, 1.7 - since * .8);
                if (since == 0) {
                    stage.sound("trojzab_sztormu.iskra", .8, 1 + i * .12);
                    ShotFx.spray(stage, dice, ShotStage.Puff.ELECTRIC_SPARK, down, 14, .5);
                }
            }
        }
        if (age >= STRIKE) {
            struck(stage, hit, age - STRIKE);
        }
    }

    private static Vector3d below(Hit hit) {
        return top(hit).sub(0, .3, 0);
    }

    /** One ring of the whirlwind: wider the higher it is, each turning on its own; after the blow they fly apart. */
    private static void ring(ShotStage stage, Hit hit, int index) {
        int age = hit.age();
        int since = age - STRIKE;
        double big = big(hit);
        double grown =
                ShotKit.pop((age + 1 - index * .4) / 3) * (1 - ShotKit.between(since, index * .3, 5 + index * .3));
        if (grown < .05) {
            return;
        }
        double apart = 1 + .12 * Math.max(0, since);
        double wide = (hit.width() * .8 + .75 + .5 * index * big) * apart * Math.min(1.1, .5 + .5 * grown);
        double sways = .1 * index;
        Vector3d at = new Vector3d(hit.feet())
                .add(
                        Math.sin(age * .55 + index * .6) * sways,
                        (.2 + STEP * index) * big,
                        Math.cos(age * .55 + index * .6) * sways);
        Quaternionf turn =
                ShotKit.turned(-age * (1.05 - index * .07) - index).rotateX((float) (.1 * Math.sin(age * .4 + index)));
        Vector3d size = new Vector3d(wide, 1.9 * big * grown, wide);
        stage.model("wir" + index, gust(index), ShotFx.WHITE, at, turn, size);
    }

    private static void cloud(ShotStage stage, Hit hit) {
        int age = hit.age();
        double grown = ShotKit.ease((age + 1) / 5.0) * (1 - ShotKit.between(age, STRIKE + 7, END));
        if (grown < .04) {
            return;
        }
        boolean lit = age == WARNS[0] || age == WARNS[1] || age == STRIKE || age == STRIKE + 1;
        String look = lit ? "burza_chmura_blysk" : "burza_chmura";
        double big = big(hit);
        for (int i = 0; i < 3; i++) {
            double angle = i * 2.1 - age * .22;
            Vector3d at = top(hit).add(Math.cos(angle) * 1.15 * big, .15 * (i - 1), Math.sin(angle) * 1.15 * big);
            Vector3d size = new Vector3d(2.5, 1.7, 2.5).mul(grown * big * (1 - i * .1));
            stage.model("chmura" + i, ShotFx.OWN + look, ShotFx.WHITE, at, ShotKit.turned(i - age * .15), size);
        }
    }

    /** Grass, earth and dust are pulled in along the ground. */
    private void sucked(ShotStage stage, Hit hit) {
        for (int i = 0; i < 5; i++) {
            double angle = dice.roll() * 7;
            Vector3d from = hit.around(angle, hit.reach(2.6), .1 + dice.roll() * .5);
            Vector3d to = hit.around(angle - 1.1, hit.reach(.5), .6 + dice.roll() * 1.6);
            stage.spark(from, to, i % 2 == 0 ? GREY : SKY, 6);
        }
        if (hit.age() % 2 == 0) {
            stage.crumbs(ShotStage.Crumb.EARTH, hit.around(dice.roll() * 7, hit.reach(.6), .2), 5, .4);
        }
    }

    private void struck(ShotStage stage, Hit hit, int since) {
        Vector3d middle = hit.middle();
        Vector3d floor = hit.floor();
        if (since == 0) {
            stage.sound("trojzab_sztormu.piorun", 1, 1);
            ShotFx.sparks(stage, dice, middle, 70, 6, 11, SKY, VIOLET, ShotFx.WHITE);
            ShotFx.spray(stage, dice, ShotStage.Puff.ELECTRIC_SPARK, middle, 50, 1.1);
            ShotFx.skirt(stage, dice, ShotStage.Puff.CLOUD, floor, 28, .42);
        }
        if (since < 3) {
            double thick = since == 0 ? 3.2 : since == 1 ? 2.2 : 1;
            lightning(stage, "grom", below(hit), new Vector3d(hit.feet()).add(0, .1, 0), 9, .7, thick);
            for (int i = 0; i < 4; i++) {
                Vector3d from = new Vector3d(below(hit)).lerp(floor, .3 + i * .17);
                Vector3d to = new Vector3d(from).add(dice.wobble() * 2.8, -.8 - dice.roll(), dice.wobble() * 2.8);
                lightning(stage, "galaz" + i, from, to, 4, .35, thick * .34);
            }
        }
        ShotFx.flash(stage, middle, SKY, since, 4, 4.6);
        ShotFx.wave(stage, "fala0", "shock", VIOLET, new Vector3d(floor).add(0, .12, 0), since, 7, 14);
        ShotFx.wave(stage, "fala1", "crackle", ShotFx.WHITE, new Vector3d(floor).add(0, .34, 0), since - 1, 8, 14);
        ShotFx.lying(
                stage, "zawieje", "swirl", SKY, floor, -since * .5, .15 + since / 12.0, hit.reach(2) * 2 + since * .4);
        for (int i = 0; i < 5 && since < 7; i++) {
            double angle = i * 2 * Math.PI / 5 - since * .3;
            double out = 1 + since * .6;
            lightning(
                    stage,
                    "po_ziemi" + i,
                    hit.around(angle, out, .14),
                    hit.around(angle - .5, out + 1.3, .14),
                    3,
                    .3,
                    1.1 - since * .12);
        }
    }
}
