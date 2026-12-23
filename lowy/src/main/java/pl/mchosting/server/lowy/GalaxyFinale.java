package pl.mchosting.server.lowy;

import org.joml.Quaternionf;
import org.joml.Vector3d;

/**
 * Galaktyka: a galaxy spins up behind the animal with planets going round it. Then it falls into its own middle, and
 * shooting stars fly out of the flash.
 */
final class GalaxyFinale implements ShotFinale {

    private static final double SIZE = 7.8;
    /** The galaxy lies back like a plate, so that one sees it is round and flat. */
    private static final double TILT = .5;

    private static final double FALLS_IN = 33;
    private static final double FLASH = 41;
    private static final int STARS = 9;

    /** The planets of the Star Cannon: how far out they go round, how big and how fast. */
    private static final double[][] PLANETS = {{4.3, 1.15, .085}, {5.1, .85, .06}, {3.5, .6, .12}};

    private final ShotKit.Dice dice;

    GalaxyFinale(ShotKit.Dice dice) {
        this.dice = dice;
    }

    @Override
    public void draw(ShotStage stage, Backdrop place, Beat beat) {
        ExtraLook look = ExtraLook.GALAKTYKA;
        double now = beat.now();
        double fallen = beat.between(FALLS_IN, FLASH);
        double size = ShotKit.pop((now + 1) / 12) * (1 - fallen);
        if (now < FLASH && size > .03) {
            galaxy(stage, place, look, now, size, fallen);
        }
        if (now < 9) {
            // Dust streams in from all around and makes the first arms.
            for (int i = 0; i < 6; i++) {
                double angle = dice.roll() * 2 * Math.PI;
                Vector3d from = place.at(Math.cos(angle) * 5, Math.sin(angle) * 3.6, 0);
                Vector3d to = place.at(Math.cos(angle + .9) * 1.2, Math.sin(angle + .9) * .9, 0);
                stage.spark(from, to, look.colour(i), 7);
            }
        } else if (now < FALLS_IN) {
            Vector3d spot = place.at(dice.wobble() * 4, dice.wobble() * 2.6, dice.wobble() * 1.4);
            stage.puff(look.puff(), spot, new Vector3d());
        }
        if (now >= FLASH) {
            burst(stage, place, look, now - FLASH, beat.passes(FLASH));
        }
        Vector3d low = new Vector3d(place.floor()).add(0, .22, 0);
        ShotFx.wave(stage, "galafala", "gala_krag", ShotFx.WHITE, low, (int) now - 5, 14, 13);
        ShotFx.wave(stage, "galafala2", "gala_krag", ShotFx.WHITE, low, (int) (now - FLASH), 8, 16);
    }

    private static void galaxy(
            ShotStage stage, Backdrop place, ExtraLook look, double now, double size, double fallen) {
        // It spins up fast, slows down, and spins faster again as it falls in.
        double spin = 5.5 * (1 - Math.exp(-now * .13)) + now * .05 + 7 * fallen * fallen;
        Quaternionf plate = place.facing().rotateX((float) TILT);
        Quaternionf arms = new Quaternionf(plate).rotateY((float) spin);
        double wide = SIZE * size;
        ExtraLook.lit(stage, "dysk", look.model("dysk"), ShotFx.WHITE, place.middle(), arms, wide);
        Quaternionf slower = new Quaternionf(plate).rotateY((float) (spin * .72));
        Vector3d above = plate.transform(new Vector3d(0, .35 * size, 0)).add(place.middle());
        ExtraLook.lit(stage, "gwiazdy", look.model("gwiazdy"), ShotFx.WHITE, above, slower, wide * 1.12);
        double beats = 1 + .06 * Math.sin(now * .5);
        ShotFx.sign(stage, "poswiata", "glow", look.main(), place.at(0, 0, -1), .3 + .5 * fallen, 10 * size);
        stage.sign("jadro", "legendy/fx/glow", look.pale(), above, 2.5 * size * beats + 1.4 * fallen);
        for (int i = 0; i < PLANETS.length; i++) {
            double[] planet = PLANETS[i];
            double far = planet[0] * size;
            double angle = now * planet[2] + i * 2.2 + 4 * fallen;
            Vector3d spot = plate.transform(new Vector3d(Math.cos(angle) * far, .1, Math.sin(angle) * far))
                    .add(place.middle());
            String model = "slonce_planeta_" + (char) ('a' + i);
            stage.part("glob" + i, model, spot, ShotKit.turned(now * .12 + i), planet[1] * size);
        }
    }

    /** The flash, and the stars that fly out of it and fall around the animal. */
    private void burst(ShotStage stage, Backdrop place, ExtraLook look, double since, boolean first) {
        double gone = since / (WHOLE - FLASH);
        ShotFx.sign(stage, "blyskf", "burst", look.pale(), place.middle(), gone, 5 + 5 * gone);
        ShotFx.sign(stage, "poswiata", "glow", look.main(), place.middle(), gone, 9);
        if (gone < 1) {
            stage.model(
                    "nowa",
                    ShotKit.fading("legendy/fx/gala_krag", gone),
                    ShotFx.WHITE,
                    place.middle(),
                    place.facing(),
                    ShotKit.flat(2 + 9 * Math.sqrt(gone)));
        }
        if (first) {
            for (int i = 0; i < 40; i++) {
                Vector3d out = place.out(dice.roll() * 2 * Math.PI).mul(3 + dice.roll() * 4);
                stage.spark(place.middle(), out.add(place.middle()), look.colour(i), 7 + (int) (dice.roll() * 8));
            }
        }
        for (int i = 0; i < STARS; i++) {
            Vector3d here = star(place, i, since);
            Vector3d before = star(place, i, Math.max(0, since - 1.6));
            double size = .8 * (1 - ShotKit.between(gone, .6, 1.05));
            look.bit(stage, "spada" + i, here, ShotFx.tumbling(i, since * .5), size);
            ShotFx.beam(stage, "ogonek" + i, look.colour(i), here, before, .35 + .6 * gone, .28 * size);
        }
    }

    private static Vector3d star(Backdrop place, int index, double since) {
        double angle = (index + .5) * Math.PI / STARS + .25 * (ShotKit.noise(index, 21) - .5);
        double fast = .62 + .3 * ShotKit.noise(index, 22);
        return place.at(Math.cos(angle) * fast * since, Math.sin(angle) * fast * .8 * since, .16 * since)
                .sub(0, .035 * since * since, 0);
    }
}
