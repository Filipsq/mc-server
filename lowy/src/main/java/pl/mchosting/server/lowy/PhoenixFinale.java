package pl.mchosting.server.lowy;

import org.joml.Quaternionf;
import org.joml.Vector3d;

/**
 * Feniks: a golden bird spreads a fan of burning feathers behind the animal. The feathers burn away one after another,
 * and the bird flies up.
 */
final class PhoenixFinale implements ShotFinale {

    private static final int LONG = 9;
    private static final int SHORT = 8;
    private static final double LONG_SIZE = 4.5;
    private static final double SHORT_SIZE = 3;
    private static final double OPEN = 14;
    private static final double BURNS = 31;
    private static final double LEAVES = 36;
    private static final double BIRD = 3.1;

    private final ShotKit.Dice dice;

    PhoenixFinale(ShotKit.Dice dice) {
        this.dice = dice;
    }

    @Override
    public void draw(ShotStage stage, Backdrop place, Beat beat) {
        ExtraLook look = ExtraLook.FENIKS;
        double now = beat.now();
        double grown = ShotKit.pop((now + 1) / 9);
        double gone = beat.between(LEAVES, WHOLE);
        ShotFx.sign(stage, "poswiata", "glow", look.main(), place.at(0, 1, -.8), .3 + .7 * gone, 9.5 * grown);
        for (int i = 0; i < LONG; i++) {
            feather(stage, place, "lotka" + i, fan(i, LONG), now, LONG_SIZE * grown, 0);
        }
        for (int i = 0; i < SHORT; i++) {
            feather(stage, place, "lotka_k" + i, fan(i, SHORT) * .94, now, SHORT_SIZE * grown, .28);
        }
        bird(stage, place, look, now, gone);
        Vector3d low = new Vector3d(place.floor()).add(0, .22, 0);
        ShotFx.wave(stage, "ognifala", "feniks_krag", ShotFx.WHITE, low, (int) now - 5, 13, 13);
        Vector3d high = new Vector3d(place.floor()).add(0, .3, 0);
        ShotFx.wave(stage, "ognifala2", "ring", look.main(), high, (int) now - 7, 9, 15);
        if (now >= 6 && now < 13) {
            double k = (now - 6) / 7;
            ShotFx.sign(stage, "blyskf", "burst", look.pale(), place.at(0, .6, .6), k, 4 + 5 * k);
        }
        if (beat.passes(7)) {
            for (int i = 0; i < 44; i++) {
                Vector3d out = place.out(Math.PI * dice.roll());
                Vector3d from = place.at(0, -.8, .3).fma(.8, out);
                stage.spark(
                        from,
                        new Vector3d(from).fma(3.5 + dice.roll() * 3, out),
                        look.colour(i),
                        9 + (int) (dice.roll() * 8));
            }
        }
        if (now > 5 && now < 46) {
            embers(stage, place, look);
        }
    }

    /** The angle of a feather from the middle of the fan, in radians. */
    private static double fan(int index, int count) {
        return ((double) index / (count - 1) - .5) * 2 * Math.toRadians(98);
    }

    /** One feather of the fan. At first they are all folded upright and lean to the hunter, then they spread. */
    private static void feather(
            ShotStage stage, Backdrop place, String key, double angle, double now, double size, double forth) {
        // The outer ones burn first.
        double lost = Math.max(0, now - BURNS - 7 * (1 - Math.abs(angle) / Math.toRadians(98)));
        double gone = lost / 10;
        if (gone >= 1 || size < .05) {
            return;
        }
        double t = Math.clamp((now - 1) / (OPEN - 2), 0, 1);
        double open = t <= 0 ? 0 : ShotKit.pop(t);
        double lean = ShotKit.mix(.95, .1, open) + Math.sin(now * .17 + angle * 2) * .035 * t;
        Vector3d out = place.out(Math.PI / 2 - angle * open);
        Vector3d along = new Vector3d(out).mul(Math.cos(lean)).fma(Math.sin(lean), place.axis());
        Vector3d over = new Vector3d(place.axis()).mul(Math.cos(lean)).fma(-Math.sin(lean), out);
        Vector3d spot = place.at(0, -1.1, forth).fma(.35 + .16 * lost, out).add(0, .02 * lost * lost, 0);
        // The outer feathers of a fan are shorter than the middle ones.
        double shorter = 1 - .2 * Math.abs(angle) / Math.toRadians(98);
        String model = ShotKit.fading(ExtraLook.FENIKS.model("lotka"), gone);
        stage.model(key, model, ShotFx.WHITE, spot, ShotKit.facing(along, over), ShotKit.cube(size * shorter));
    }

    private static void bird(ShotStage stage, Backdrop place, ExtraLook look, double now, double gone) {
        double size = BIRD * ShotKit.pop((now - 4) / 8) * (1 + .35 * gone);
        if (now <= 4 || gone >= 1 || size < .05) {
            return;
        }
        double up = -.35 + .08 * Math.sin(now * .3) + 5 * gone * gone;
        Vector3d spot = place.at(0, up, .75);
        // Upright and with its breast to the hunter.
        Quaternionf turn = ShotKit.facing(place.side(), place.top());
        stage.model(
                "ptak",
                ShotKit.fading(look.model("ptak"), gone),
                ShotFx.WHITE,
                spot,
                ExtraLook.unlean(turn),
                ShotKit.cube(size));
    }

    private void embers(ShotStage stage, Backdrop place, ExtraLook look) {
        for (int i = 0; i < 2; i++) {
            Vector3d spot = place.at(dice.wobble() * 3.6, dice.wobble() * 1.8, dice.roll());
            stage.spark(spot, new Vector3d(spot).add(dice.wobble() * .6, 2.2, 0), look.colour(i), 14);
        }
        Vector3d flame = place.at(dice.wobble() * 3.2, dice.wobble() * 2, .2);
        stage.puff(look.puff(), flame, new Vector3d(0, .04, 0));
    }
}
