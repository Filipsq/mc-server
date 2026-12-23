package pl.mchosting.server.lowy;

import org.joml.Quaternionf;
import org.joml.Vector3d;

/**
 * The Star Cannon: it shoots a small sun with its planets. The sun swells over the animal, collapses into a black ball
 * and blows up; the planets are left circling around the animal in a coloured cloud.
 */
final class NovaShot implements ShotShow {

    private static final int GOLD = 0xffe26a;
    private static final int ORANGE = 0xffa53d;
    private static final int PINK = 0xff8de6;
    private static final int VIOLET = 0x8f6bff;
    private static final int TEAL = 0x5fe0d0;
    private static final int[] CLOUDS = {PINK, VIOLET, TEAL, PINK, ORANGE, VIOLET, TEAL, PINK, VIOLET, ORANGE};
    private static final String[] PLANETS = {"slonce_planeta_a", "slonce_planeta_b", "slonce_planeta_c"};
    private static final int COLLAPSES = 3;
    private static final int BLACK = 8;
    private static final int BLOW = 10;
    private static final int LEAVES = 25;
    private static final int END = 33;

    private final ShotKit.Dice dice;

    NovaShot(ShotKit.Dice dice) {
        this.dice = dice;
    }

    @Override
    public int hitTicks() {
        return END;
    }

    @Override
    public int blow() {
        return BLOW;
    }

    @Override
    public View view() {
        return new View(5.2, 1.2, 6);
    }

    @Override
    public void fly(ShotStage stage, Flight flight) {
        int age = flight.age();
        if (age == 0) {
            stage.sound("dzialo_gwiezdne.strzal", 1, 1);
            ShotFx.sparks(stage, dice, flight.at(), 30, 2.4, 4, GOLD, ORANGE, PINK, VIOLET);
        }
        double grown = ShotKit.ease((age + 1.5) / 3);
        Vector3d at = new Vector3d(flight.at());
        stage.part("slonce", "slonce_kula", at, ShotFx.tumbling(1, age * .6), 1.15 * grown);
        Quaternionf tilt =
                ShotKit.facing(flight.ahead(), ShotKit.UP).rotateZ(.35f).rotateX(.5f);
        ring(stage, "obrecz", at, tilt, 0, 2.9 * grown);
        Vector3d right = ShotKit.right(flight.ahead());
        for (int i = 0; i < 2; i++) {
            double angle = age * (.75 - i * .2) + i * 2.6;
            double wide = (1.25 + i * .4) * grown;
            Vector3d spot = new Vector3d(at)
                    .fma(Math.cos(angle) * wide, right)
                    .add(0, Math.sin(angle) * wide, 0)
                    .fma(-.2 - i * .3, flight.ahead());
            stage.part("planeta" + i, PLANETS[i], spot, ShotKit.turned(age * .5), .5 * grown);
        }
        ShotFx.tail(stage, dice, flight, .75, .75, GOLD, ORANGE, PINK, VIOLET);
    }

    /** A flat ring of light; it has fading looks like the pictures of the Legends. */
    private static void ring(ShotStage stage, String key, Vector3d at, Quaternionf turn, double gone, double size) {
        if (gone < 1 && size > .05) {
            String look = ShotKit.fading(ShotFx.OWN + "slonce_pierscien", gone);
            stage.model(key, look, ShotFx.WHITE, at, turn, ShotKit.flat(size));
        }
    }

    private static Vector3d over(Hit hit) {
        return new Vector3d(hit.feet()).add(0, hit.height() + 1.9, 0);
    }

    @Override
    public void hit(ShotStage stage, Hit hit) {
        int age = hit.age();
        if (age == 0) {
            stage.sound("dzialo_gwiezdne.zapadanie", 1, 1);
            ShotFx.sparks(stage, dice, hit.touch(), 24, 2.4, 7, GOLD, ORANGE, PINK);
        }
        if (age < BLACK) {
            sun(stage, hit);
        } else if (age < BLOW) {
            double fall = ShotKit.ease((age - BLACK + 1) / 2.0);
            Vector3d at = over(hit).lerp(hit.middle(), fall);
            stage.part("mrok", "slonce_mrok", at, new Quaternionf().rotationZ(.35f), 1.2);
            for (int i = 0; i < 12; i++) {
                Vector3d from = dice.anywhere().mul(4).add(at);
                stage.spark(from, at, i % 2 == 0 ? VIOLET : PINK, 3);
            }
        }
        if (age >= BLOW) {
            nova(stage, hit, age - BLOW);
        }
    }

    /** The sun swells for a moment, then falls into itself and pulls light in from all around. */
    private void sun(ShotStage stage, Hit hit) {
        int age = hit.age();
        double in = ShotKit.ease((age + 1.0) / COLLAPSES);
        double fallen = ShotKit.between(age, COLLAPSES, BLACK);
        double size = ShotKit.mix(ShotKit.mix(1.15, 2.6, in), .5, fallen) * (1 + .06 * Math.sin(age * 2.4));
        Vector3d at = new Vector3d(hit.touch()).lerp(over(hit), in);
        String look = age >= BLACK - 2 ? "slonce_biel" : "slonce_kula";
        stage.part("slonce", look, at, ShotFx.tumbling(1, age * .8), size);
        ShotFx.sign(stage, "blask", "burst", GOLD, at, .4, size * 2.6);
        Quaternionf tilt = ShotKit.facing(hit.ahead(), ShotKit.UP).rotateZ(.35f).rotateX(.35f);
        ring(stage, "obrecz", at, tilt, 0, size * 2.3);
        ShotFx.light(stage, hit, ORANGE, .2 + .7 * fallen, 9);
        for (int i = 0; i < 2; i++) {
            double angle = age * (.75 + age * .05) + i * 2.6;
            double wide = size * (1.2 + i * .35);
            Vector3d spot = new Vector3d(Math.cos(angle) * wide, 0, Math.sin(angle) * wide);
            tilt.transform(spot).add(at);
            stage.part("planeta" + i, PLANETS[i], spot, ShotKit.turned(age * .5), .55);
        }
        for (int i = 0; i < 8 && age >= COLLAPSES; i++) {
            Vector3d from = dice.anywhere().normalize(3.2 + dice.roll()).add(at);
            stage.spark(from, at, CLOUDS[i], 5);
        }
    }

    private void nova(ShotStage stage, Hit hit, int since) {
        Vector3d middle = hit.middle();
        Vector3d floor = hit.floor();
        int age = since + BLOW;
        if (since == 0) {
            stage.sound("dzialo_gwiezdne.supernowa", 1, 1);
            ShotFx.sparks(stage, dice, middle, 110, 7, 13, GOLD, PINK, VIOLET, TEAL, ShotFx.WHITE);
            ShotFx.skirt(stage, dice, ShotStage.Puff.CLOUD, floor, 28, .4);
        }
        double dark = ShotKit.between(age, LEAVES, END);
        ShotFx.light(stage, hit, since < 5 ? GOLD : VIOLET, since < 5 ? since * .05 : .2 + .8 * dark, 13);
        ShotFx.flash(stage, middle, GOLD, since, 5, 6);
        if (since < 2) {
            stage.part("wybuch", "slonce_biel", middle, ShotFx.tumbling(3, since), 1.7 + 1.5 * since);
        }
        // Rings of light run out, each tilted another way.
        for (int i = 0; i < 3; i++) {
            double way = (since - i) / 9.0;
            if (way >= 0) {
                Quaternionf turn = ShotKit.facing(hit.ahead(), ShotKit.UP)
                        .rotateZ((float) ((i - 1) * .42))
                        .rotateX((float) (.1 + i * .06));
                ring(stage, "obrecz" + i, middle, turn, way, 2.4 + 11 * Math.sqrt(way));
            }
        }
        ShotFx.wave(stage, "fala0", "shock", VIOLET, new Vector3d(floor).add(0, .12, 0), since, 8, 15);
        ShotFx.wave(stage, "fala1", "ring", GOLD, new Vector3d(floor).add(0, .34, 0), since - 2, 8, 15);
        clouds(stage, hit, since, dark);
        planets(stage, hit, since, dark);
        if (since > 3 && age < LEAVES) {
            Vector3d dust = hit.around(dice.roll() * 7, 1 + dice.roll() * 2.4, dice.roll() * 3.4);
            stage.spark(dust, new Vector3d(dust).add(0, -.5, 0), CLOUDS[since % CLOUDS.length], 12);
        }
    }

    /** The coloured cloud that is left of the star, behind the animal and at its sides. */
    private static void clouds(ShotStage stage, Hit hit, int since, double dark) {
        double open = 1 - Math.exp(-(since + 1) * .35);
        for (int i = 0; i < CLOUDS.length; i++) {
            double angle = -1.75 + 3.5 * i / (CLOUDS.length - 1) + since * .012 * (i % 2 == 0 ? 1 : -1);
            double out = hit.reach(.9 + 1.4 * ShotKit.noise(i, 1)) * open;
            double high = hit.height() * .5 + (.5 + 2 * ShotKit.noise(i, 2)) * open;
            double gone = .1 + .3 * ShotKit.noise(i, 3) + .7 * dark;
            Vector3d spot = hit.around(angle, out, high);
            double size = (2.6 + 1.6 * ShotKit.noise(i, 4)) * open;
            ShotFx.sign(stage, "mglawica" + i, i % 3 == 0 ? "glow" : "cloud", CLOUDS[i], spot, gone, size);
        }
    }

    /** The planets stay on their ways around the animal, as if it was their sun now. */
    private static void planets(ShotStage stage, Hit hit, int since, double dark) {
        double open = ShotKit.pop((since - 1) / 6.0) * (1 - dark);
        if (open < .05) {
            return;
        }
        Quaternionf tilt = ShotKit.facing(hit.ahead(), ShotKit.UP).rotateZ(.3f).rotateX(.2f);
        Vector3d sun = hit.middle().add(0, .55, 0);
        for (int i = 0; i < PLANETS.length; i++) {
            double angle = i * 2.1 + since * (.3 - i * .06);
            double wide = hit.reach(.9 + i * .55) * Math.min(1.1, open);
            Vector3d spot = tilt.transform(new Vector3d(Math.cos(angle) * wide, 0, Math.sin(angle) * wide));
            stage.part(
                    "planeta" + i,
                    PLANETS[i],
                    spot.add(sun),
                    ShotKit.turned(since * .3),
                    (1.05 + .12 * hit.height()) * Math.min(1, open));
        }
    }
}
