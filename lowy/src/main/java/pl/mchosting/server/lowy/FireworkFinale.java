package pl.mchosting.server.lowy;

import org.joml.Vector3d;
import org.joml.Vector3dc;

/** Żywioł broni: three fireworks climb behind the animal and burst into embers, snow, leaves or whatever its weapon is. */
final class FireworkFinale implements ShotFinale {

    /** One rocket: where it bursts across and over the middle of the picture, when it starts and how big it is. */
    private record Rocket(double aside, double up, double start, double size) {}

    private static final Rocket[] ROCKETS = {
        new Rocket(-2.7, .5, 0, 1), new Rocket(2.8, 1, 5, 1), new Rocket(.1, 2.2, 11, 1.45)
    };

    private static final double CLIMBS = 6;
    private static final double LIFE = 27;
    private static final double FADES = 15;

    /** How far its pieces fly, and how far they are from the middle of the model. */
    private static final double WIDE = 3.1;

    private static final double MODEL_WIDE = 21 / 16.0;

    private final ExtraLook look;
    private final ShotKit.Dice dice;
    private final LooseBits loose;

    FireworkFinale(ExtraLook look, ShotKit.Dice dice, LooseBits loose) {
        this.look = look;
        this.dice = dice;
        this.loose = loose;
    }

    @Override
    public void draw(ShotStage stage, Backdrop place, Beat beat) {
        for (int i = 0; i < ROCKETS.length; i++) {
            Rocket rocket = ROCKETS[i];
            double since = beat.now() - rocket.start();
            Vector3d top = place.at(rocket.aside(), rocket.up(), 0);
            if (since >= 0 && since < CLIMBS) {
                climb(stage, i, place, top, since, beat.now() - beat.before());
            } else if (since >= CLIMBS) {
                boolean first = beat.passes(rocket.start() + CLIMBS);
                burst(stage, i, place, top, since - CLIMBS, rocket.size(), first);
            }
        }
        Vector3d low = new Vector3d(place.floor()).add(0, .22, 0);
        ShotFx.wave(stage, "fala_f", "ring", look.main(), low, (int) beat.now() - 6, 12, 12);
        ShotFx.wave(stage, "fala_f2", "ring", look.pale(), low, (int) beat.now() - 17, 12, 16);
    }

    private void climb(ShotStage stage, int index, Backdrop place, Vector3dc top, double since, double step) {
        Vector3d foot = new Vector3d(top.x(), place.floor().y(), top.z());
        double way = (since + 1) / CLIMBS;
        Vector3d here = new Vector3d(foot).lerp(top, Math.min(1, way));
        Vector3d before = new Vector3d(foot).lerp(top, Math.max(0, way - step / CLIMBS));
        stage.sign("rakieta" + index, "legendy/fx/flare", look.pale(), here, 1.3);
        for (int i = 0; i < 5; i++) {
            Vector3d from = new Vector3d(before).lerp(here, dice.roll());
            Vector3d to = new Vector3d(from).add(dice.wobble() * .5, -.9, dice.wobble() * .5);
            stage.spark(from, to, look.colour(i), 8);
        }
    }

    private void burst(
            ShotStage stage, int index, Backdrop place, Vector3dc at, double since, double size, boolean first) {
        if (first) {
            for (int i = 0; i < 30; i++) {
                Vector3d out = ball(i, 30).mul(size * (2.6 + 1.2 * dice.roll()));
                stage.spark(at, out.add(at), look.colour(i), 9 + (int) (dice.roll() * 8));
            }
            for (int i = 0; i < 6; i++) {
                stage.puff(look.puff(), at, dice.anywhere().mul(.4));
            }
            loose.ring(at, place.axis(), 6, size, .24 * size, .1);
        }
        double flash = since / 7;
        ShotFx.sign(stage, "wybuch" + index, "burst", look.pale(), at, flash, size * (2.6 + 3 * flash));
        ShotFx.sign(stage, "luna" + index, "glow", look.main(), at, .15 + since / 14, size * 5);
        double ring = since / 11;
        if (ring < 1) {
            stage.model(
                    "obrecz" + index,
                    ShotKit.fading("legendy/fx/ring", ring),
                    look.main(),
                    at,
                    place.facing(),
                    ShotKit.flat(size * (1 + 6 * Math.sqrt(ring))));
        }
        if (since < LIFE) {
            // They fly out fast, are stopped by the air and sink as they go out.
            double way = 1 - Math.exp(-(since + .6) * .24);
            Vector3d spot = new Vector3d(at).sub(0, .004 * since * since, 0);
            stage.model(
                    "kula" + index,
                    ShotKit.fading(look.model("kula"), (since - FADES) / (LIFE - FADES)),
                    ShotFx.WHITE,
                    spot,
                    ShotKit.turned(index * 1.3 + since * .015),
                    ShotKit.cube(size * WIDE * way / MODEL_WIDE));
        }
    }

    /** Direction {@code index} of so many that go to all sides evenly. */
    private static Vector3d ball(int index, int count) {
        double y = 1 - (index + .5) * 2 / count;
        double round = Math.sqrt(1 - y * y);
        double angle = index * 2.399963;
        return new Vector3d(Math.cos(angle) * round, y, Math.sin(angle) * round);
    }
}
