package pl.mchosting.server.lowy;

import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * The Frost Bow: an arrow of ice. Frost runs over the ground, spikes grow around the animal and it freezes in a block of
 * ice, which cracks twice and bursts.
 */
final class FrostShot implements ShotShow {

    private static final int ICE = 0x9be3ff;
    private static final int SNOW = 0xf4fdff;
    private static final int DEEP = 0x4fa9dc;
    private static final int SPIKES = 8;
    private static final int FREEZES = 3;
    private static final int CRACKS = 8;
    private static final int CRACKS_MORE = 10;
    private static final int BREAKS = 12;
    private static final int END = 28;
    private static final int SHARDS = 24;

    private final ShotKit.Dice dice;

    FrostShot(ShotKit.Dice dice) {
        this.dice = dice;
    }

    @Override
    public int hitTicks() {
        return END;
    }

    @Override
    public int blow() {
        return BREAKS;
    }

    /** Snow whirls into the bow. */
    @Override
    public void draw(ShotStage stage, Vector3dc hand, Vector3dc ahead, int age, double drawn) {
        if (age == 0) {
            stage.sound("luk_mrozu.naciag", 1, 1);
        }
        Quaternionf turn = ShotKit.standing(ahead).rotateY((float) (age * .2));
        stage.part("platek", "mroz_platek", hand, turn, .15 + drawn * .75);
        Vector3d from = dice.anywhere().mul(1.2).add(hand);
        stage.puff(
                ShotStage.Puff.SNOWFLAKE,
                from,
                new Vector3d(hand).sub(from).mul(.1).add(0, .03, 0));
    }

    @Override
    public void fly(ShotStage stage, Flight flight) {
        int age = flight.age();
        if (age == 0) {
            stage.sound("luk_mrozu.strzal", 1, 1);
        }
        Quaternionf turn = ShotKit.facing(flight.ahead(), ShotKit.UP).rotateZ((float) (age * .7));
        stage.part("strzala", "mroz_strzala", flight.at(), turn, 1.55);
        Vector3d right = ShotKit.right(flight.ahead());
        for (int i = 0; i < 4; i++) {
            double angle = age * .8 + i * Math.PI / 2;
            Vector3d spot = new Vector3d(flight.at())
                    .fma(-.7 - i * .55, flight.ahead())
                    .fma(Math.cos(angle) * .6, right)
                    .add(0, Math.sin(angle) * .6, 0);
            Quaternionf flake = ShotKit.standing(flight.ahead()).rotateY((float) (age * .4 + i));
            stage.part("platek" + i, "mroz_platek", spot, flake, .55 - i * .07);
        }
        ShotFx.tail(stage, dice, flight, .4, .35, SNOW, ICE);
        for (int i = 0; i < 3; i++) {
            Vector3d spot = new Vector3d(flight.at()).fma(-1 - dice.roll() * flight.speed(), flight.ahead());
            stage.puff(ShotStage.Puff.SNOWFLAKE, spot, dice.anywhere().mul(.06));
        }
    }

    @Override
    public void hit(ShotStage stage, Hit hit) {
        int age = hit.age();
        if (age == 0) {
            stage.sound("luk_mrozu.zamarza", 1, 1);
            ShotFx.sparks(stage, dice, hit.touch(), 22, 2.2, 7, SNOW, ICE);
            ShotFx.spray(stage, dice, ShotStage.Puff.SNOWFLAKE, hit.touch(), 14, .25);
        }
        double melts = ShotKit.between(age, END - 7, END);
        ShotFx.light(stage, hit, ICE, .15 + .85 * melts, 8);
        Vector3d floor = hit.floor();
        double wide = hit.reach(1.6) * 2 * ShotKit.pop((age + 1) / 5.0) * (1 - melts);
        if (wide > .05) {
            stage.part("szron", "mroz_platek", floor, ShotKit.turned(.35), wide);
            Vector3d low = new Vector3d(floor).add(0, -.02, 0);
            stage.part("szron2", "mroz_platek", low, ShotKit.turned(.35 + Math.PI / 4), wide * .72);
        }
        for (int i = 0; i < SPIKES; i++) {
            spike(stage, hit, i);
        }
        if (age >= FREEZES && age < BREAKS) {
            block(stage, hit);
        }
        if (age >= BREAKS) {
            shatter(stage, hit, age - BREAKS);
        }
    }

    /** One spike of the ring: it shoots out of the ground, leaning away from the animal, and breaks with the block. */
    private void spike(ShotStage stage, Hit hit, int index) {
        int age = hit.age();
        double grown = ShotKit.pop((age + 1 - index * .4) / 3) * (1 - ShotKit.between(age, BREAKS - 1, BREAKS + 3));
        if (grown < .05) {
            return;
        }
        double angle = index * 2 * Math.PI / SPIKES + ShotKit.noise(index, 1) * .3;
        // The spikes between the hunter and the animal are lower.
        double front = 1 - .4 * Math.max(0, -Math.cos(angle));
        double size = (.72 + .45 * ShotKit.noise(index, 2)) * Math.min(1.5, .7 + hit.height() * .32) * front;
        Vector3d spot = hit.around(angle, hit.reach(.85) + .3 * ShotKit.noise(index, 3), 0);
        Vector3d out = hit.around(angle, 1, 0).sub(hit.around(angle, 0, 0)).normalize();
        Quaternionf turn = ShotKit.facing(out, ShotKit.UP).rotateX((float) (.28 + .2 * ShotKit.noise(index, 4)));
        stage.part("kolec" + index, index % 2 == 0 ? "mroz_kolec_a" : "mroz_kolec_b", spot, turn, size * grown);
        if (age == (int) (index * .4) + 1) {
            stage.crumbs(ShotStage.Crumb.SNOW, spot, 6, .5);
        }
    }

    /** The animal inside a block of ice; the block trembles before it breaks. */
    private void block(ShotStage stage, Hit hit) {
        int age = hit.age();
        if (age == CRACKS || age == CRACKS_MORE) {
            stage.sound("luk_mrozu.pekniecie", age == CRACKS ? .6 : .9, age == CRACKS ? 1.2 : 1);
            stage.crumbs(ShotStage.Crumb.ICE, hit.middle(), 14, hit.width() * 1.4);
        }
        String look = age < CRACKS ? "mroz_bryla" : age < CRACKS_MORE ? "mroz_bryla_1" : "mroz_bryla_2";
        double grown = ShotKit.pop((age - FREEZES + 1) / 3.0);
        double tremble = age >= CRACKS ? .05 : 0;
        double wide = hit.width() * 1.05 + .5;
        double high = (hit.height() + .45) * grown;
        Vector3d at = new Vector3d(hit.feet()).add(dice.wobble() * tremble, high / 2, dice.wobble() * tremble);
        Quaternionf turn =
                ShotKit.turned(Math.atan2(hit.ahead().x(), hit.ahead().z()) + .35);
        stage.model("bryla", ShotFx.OWN + look, ShotFx.WHITE, at, turn, new Vector3d(wide, high, wide));
        Vector3d mist = hit.around(dice.roll() * 7, wide * .8, dice.roll() * high);
        stage.puff(ShotStage.Puff.SNOWFLAKE, mist, new Vector3d(0, -.02, 0));
    }

    private void shatter(ShotStage stage, Hit hit, int since) {
        Vector3d middle = hit.middle();
        Vector3d floor = hit.floor();
        if (since == 0) {
            stage.sound("luk_mrozu.rozbicie", 1, 1);
            ShotFx.sparks(stage, dice, middle, 64, 5.4, 10, SNOW, ICE, DEEP);
            ShotFx.spray(stage, dice, ShotStage.Puff.SNOWFLAKE, middle, 40, .5);
            ShotFx.skirt(stage, dice, ShotStage.Puff.CLOUD, floor, 24, .36);
            stage.crumbs(ShotStage.Crumb.ICE, middle, 46, hit.width() * 2);
        }
        ShotFx.flash(stage, middle, ICE, since, 4, 3.6);
        ShotFx.wave(stage, "fala0", "shock", ICE, new Vector3d(floor).add(0, .12, 0), since, 7, 12);
        ShotFx.wave(stage, "fala1", "ring", SNOW, new Vector3d(floor).add(0, .34, 0), since - 2, 7, 12);
        for (int i = 0; i < SHARDS && since < 16; i++) {
            Vector3d from = new Vector3d(middle).add(0, (ShotKit.noise(i, 11) - .4) * hit.height(), 0);
            double ground = hit.feet().y() + .1;
            Vector3d spot = ShotFx.thrown(from, i, since * .85 + .6, .27, .34, ground);
            double left = 1 - ShotKit.between(since, 9, 16);
            String look = i % 2 == 0 ? "mroz_odlamek_a" : "mroz_odlamek_b";
            Quaternionf turn = ShotFx.tumbling(i, spot.y <= ground ? 8 : since * 1.2);
            stage.part("odlamek" + i, look, spot, turn, (.55 + .65 * ShotKit.noise(i, 12)) * left);
        }
        if (since < 13) {
            Vector3d flake = hit.around(dice.roll() * 7, dice.roll() * 2.6, 2.4 + dice.roll());
            stage.puff(ShotStage.Puff.SNOWFLAKE, flake, new Vector3d(dice.wobble() * .03, -.02, dice.wobble() * .03));
        }
    }
}
