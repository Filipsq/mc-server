package pl.mchosting.server.lowy;

import org.joml.Quaternionf;
import org.joml.Vector3d;

/** Sakura: a cherry blossom as big as a house opens behind the animal, shines, and falls apart into petals. */
final class BlossomFinale implements ShotFinale {

    private static final int PETALS = 5;
    private static final double SIZE = 3.35;
    private static final double TURN = 2 * Math.PI;
    private static final double OPEN = 15;
    private static final double FALLS = 32;

    private final ShotKit.Dice dice;
    private final LooseBits loose;

    BlossomFinale(ShotKit.Dice dice, LooseBits loose) {
        this.dice = dice;
        this.loose = loose;
    }

    @Override
    public void draw(ShotStage stage, Backdrop place, Beat beat) {
        ExtraLook look = ExtraLook.SAKURA;
        double now = beat.now();
        double grown = ShotKit.pop((now + 1) / 9);
        double spin = 2.4 * Math.exp(-now * .2) - now * .012;
        double gone = beat.between(FALLS, WHOLE);
        Vector3d back = place.at(0, 0, -.7);
        ShotFx.sign(stage, "poswiata", "glow", look.main(), back, .28 + .72 * gone, 8.4 * grown);
        for (int i = 0; i < PETALS; i++) {
            petal(stage, place, i, i * TURN / PETALS + spin, now, SIZE * grown);
        }
        double left = grown * (1 - gone) * ShotKit.ease((now - 3) / 8);
        if (left > .05) {
            Quaternionf turn = place.facing().rotateY((float) -spin);
            stage.model(
                    "preciki",
                    look.model("preciki"),
                    ShotFx.WHITE,
                    place.at(0, 0, .22),
                    turn,
                    ShotKit.cube(SIZE * .86 * left));
        }
        waves(stage, place, look, now);
        if (now >= 5 && now < 12) {
            double k = (now - 5) / 7;
            ShotFx.sign(stage, "blyskf", "burst", look.pale(), place.at(0, 0, .6), k, SIZE * (1.5 + 1.6 * k));
        }
        if (beat.passes(6)) {
            sparks(stage, place, look);
        }
        for (int i = 0; i < 4 && now >= 6 && now < 40; i++) {
            Vector3d spot = place.at(dice.wobble() * 3.4, dice.wobble() * 2.6, .6 + dice.wobble() * 1.6);
            stage.puff(look.puff(), spot, new Vector3d());
        }
        for (double moment = 8; moment < 20; moment += 4) {
            if (beat.passes(moment)) {
                loose.ring(place.middle(), place.axis(), 5, 1.6, .22, .18);
            }
        }
        for (int i = 0; i < 3 && now > 9 && gone < .6; i++) {
            shine(stage, place, i, beat.tick());
        }
    }

    /** One petal: closed like a bud at first, then open. In the end it lets go and sails away. */
    private static void petal(ShotStage stage, Backdrop place, int index, double angle, double now, double size) {
        double lost = Math.max(0, now - FALLS - index * .9);
        double gone = lost / 11;
        if (gone >= 1 || size < .05) {
            return;
        }
        double t = Math.clamp((now - 1) / (OPEN - 3), 0, 1);
        double lean = ShotKit.mix(1.02, .02, t <= 0 ? 0 : ShotKit.pop(t)) + Math.sin(now * .16 + index) * .03 * t;
        Vector3d out = place.out(angle);
        Vector3d along = new Vector3d(out).mul(Math.cos(lean)).fma(Math.sin(lean), place.axis());
        Vector3d over = new Vector3d(place.axis()).mul(Math.cos(lean)).fma(-Math.sin(lean), out);
        Vector3d spot = new Vector3d(place.middle())
                .fma(.08 * size + .17 * lost, out)
                .fma(.05 * lost, place.axis())
                .add(0, -.012 * lost * lost, 0);
        Quaternionf turn = ShotKit.facing(along, over)
                .rotateY((float) (Math.sin(index * 2.0) * .09 * lost))
                .rotateX((float) (.07 * lost));
        String model = ShotKit.fading(ExtraLook.SAKURA.model("duzy"), gone);
        stage.model("duzy" + index, model, ShotFx.WHITE, spot, turn, ShotKit.cube(size));
    }

    private static void waves(ShotStage stage, Backdrop place, ExtraLook look, double now) {
        Vector3d low = new Vector3d(place.floor()).add(0, .22, 0);
        ShotFx.wave(stage, "kwiatfala", "sakura_wieniec", ShotFx.WHITE, low, (int) now - 6, 13, 13);
        Vector3d high = new Vector3d(place.floor()).add(0, .3, 0);
        ShotFx.wave(stage, "kwiatfala2", "ring", look.main(), high, (int) now - 8, 9, 15);
    }

    private void sparks(ShotStage stage, Backdrop place, ExtraLook look) {
        for (int i = 0; i < 44; i++) {
            Vector3d out = place.out(dice.roll() * TURN);
            Vector3d from = new Vector3d(place.middle()).fma(.7, out);
            Vector3d to = new Vector3d(place.middle()).fma(3.2 + dice.roll() * 3.4, out);
            stage.spark(from, to, look.colour(i), 9 + (int) (dice.roll() * 8));
        }
    }

    /** A light that blinks somewhere on the blossom. */
    private static void shine(ShotStage stage, Backdrop place, int index, int tick) {
        int life = 9;
        int seed = Math.floorDiv(tick + index * 3, life) * 5 + index;
        double angle = ShotKit.noise(seed, 4) * TURN;
        double far = SIZE * (.4 + .7 * ShotKit.noise(seed, 5));
        double bright = Math.sin(Math.PI * Math.floorMod(tick + index * 3, life) / life);
        if (bright > .1) {
            Vector3d spot = place.at(Math.cos(angle) * far, Math.sin(angle) * far, .5);
            stage.sign("lsni" + index, "legendy/fx/flare", ShotFx.WHITE, spot, 1.5 * bright);
        }
    }
}
