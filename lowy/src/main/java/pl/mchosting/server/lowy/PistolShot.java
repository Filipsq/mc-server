package pl.mchosting.server.lowy;

import org.joml.Quaternionf;
import org.joml.Vector3d;

/**
 * The Hunter's Pistol: time slows down. The bullet drills towards the animal through rings of air, the sight tightens
 * and turns red, and the bullet hits. Its case rings on the ground.
 */
final class PistolShot implements ShotShow {

    private static final int WHITE = 0xffffff;
    private static final int RED = 0xff3b30;
    private static final int HOT = 0xffc24d;
    private static final int SMOKE = 0xb8bcc4;
    private static final int LOCKED = 5;
    private static final int STRIKE = 7;
    private static final int END = 20;
    private static final int RINGS = 4;
    private static final int CASES = 3;
    private static final int CLOUDS = 6;
    /** The case falls on the ground this many ticks after the hit. */
    private static final int RINGS_OUT = 6;

    private final ShotKit.Dice dice;

    PistolShot(ShotKit.Dice dice) {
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
    public void fly(ShotStage stage, Flight flight) {
        int age = flight.age();
        if (age == 0) {
            stage.sound("pistolet.strzal", 1, 1);
        }
        Quaternionf turn = ShotKit.facing(flight.ahead(), ShotKit.UP).rotateZ((float) (age * 1.3));
        stage.part("kula", "pistolet_kula", flight.at(), turn, 1.1);
        for (int i = 0; i < 3; i++) {
            Vector3d spot = new Vector3d(flight.at()).fma(-.7 - i * .7, flight.ahead());
            Quaternionf ring = ShotKit.standing(flight.ahead());
            String look = ShotKit.fading("legendy/fx/ring", .2 + i * .25);
            stage.model("powietrze" + i, look, WHITE, spot, ring, ShotKit.flat(.4 + i * .2));
        }
        ShotFx.tail(stage, dice, flight, .28, .12, HOT, SMOKE);
    }

    @Override
    public void hit(ShotStage stage, Hit hit) {
        int age = hit.age();
        if (age == 0) {
            stage.sound("pistolet.cel", 1, 1);
        }
        sight(stage, hit);
        if (age < STRIKE) {
            slow(stage, hit);
        } else {
            struck(stage, hit, age - STRIKE);
        }
    }

    /** The bullet drills through the last blocks, slower and slower, with rings of air behind it. */
    private void slow(ShotStage stage, Hit hit) {
        int age = hit.age();
        Vector3d at = drilled(hit, age);
        Quaternionf turn = ShotKit.facing(hit.ahead(), ShotKit.UP).rotateZ((float) (age * .7));
        stage.part("kula", "pistolet_kula", at, turn, 1.5);
        for (int i = 0; i < RINGS; i++) {
            double old = age - i * 1.4 - .4;
            if (old < 0 || old > 5) {
                continue;
            }
            Vector3d spot = drilled(hit, i * 1.4).fma(-.45, hit.ahead());
            String look = ShotKit.fading("legendy/fx/ring", old / 5.2);
            Quaternionf ring = ShotKit.standing(hit.ahead());
            stage.model("powietrze" + i, look, WHITE, spot, ring, ShotKit.flat(.35 + old * .34));
        }
        Vector3d behind = new Vector3d(at).fma(-.5, hit.ahead());
        stage.spark(
                behind,
                new Vector3d(behind).fma(-.7, hit.ahead()).add(dice.anywhere().mul(.3)),
                HOT,
                5);
    }

    private static Vector3d drilled(Hit hit, double time) {
        double left = 2.6 * Math.pow(1 - Math.clamp(time / STRIKE, 0, 1), 1.3);
        return new Vector3d(hit.touch()).fma(-left - .2, hit.ahead());
    }

    /** The sight closes on the animal, locks with a jump, and flies open when the bullet hits. */
    private static void sight(ShotStage stage, Hit hit) {
        int age = hit.age();
        if (age > STRIKE + 3) {
            return;
        }
        double wide = Math.max(hit.height(), hit.width()) * 1.15 + .3;
        double close = ShotKit.ease(age / (double) LOCKED);
        double open = Math.max(0, age - STRIKE) * .5;
        double jump = .16 * ShotKit.hop(age - LOCKED + 1, 1, 2);
        double size = wide * (2.4 - 1.4 * close + open + jump);
        Vector3d at = hit.middle().fma(-hit.width() * .5 - .35, hit.ahead());
        Quaternionf turn =
                ShotKit.facing(new Vector3d(hit.ahead()).negate(), ShotKit.UP).rotateZ((float) ((1 - close) * 1.6));
        int colour = age >= LOCKED ? RED : WHITE;
        stage.model("celownik", ShotFx.OWN + "celownik", colour, at, turn, new Vector3d(size, size, 1));
    }

    private void struck(ShotStage stage, Hit hit, int since) {
        Vector3d touch = new Vector3d(hit.touch());
        Vector3d floor = hit.floor();
        if (since == 0) {
            stage.sound("pistolet.trafienie", 1, 1);
            ShotFx.sparks(stage, dice, touch, 46, 4, 8, HOT, WHITE, RED);
            ShotFx.spray(stage, dice, ShotStage.Puff.SMOKE, touch, 16, .2);
            ShotFx.skirt(stage, dice, ShotStage.Puff.CLOUD, floor, 14, .2);
        }
        if (since == RINGS_OUT) {
            stage.sound("pistolet.luska", .9, 1);
        }
        Vector3d before = new Vector3d(touch).fma(-.4, hit.ahead());
        ShotFx.flash(stage, before, HOT, since, 4, 2.8);
        ShotFx.wave(stage, "fala", "shock", SMOKE, floor, since, 6, 8);
        for (int i = 0; i < CLOUDS; i++) {
            double left = 1 - ShotKit.ease(since / 9.0);
            if (left < .05) {
                break;
            }
            double angle = i * 2 * Math.PI / CLOUDS;
            double out = .5 + 1.3 * (1 - Math.exp(-since * .4));
            Vector3d spot = hit.around(angle, out, .35 + since * .07 + .3 * ShotKit.noise(i, 1));
            stage.part("dym" + i, "pistolet_dym", spot, ShotFx.tumbling(i, since * .2), .75 * left);
        }
        for (int i = 0; i < CASES; i++) {
            Vector3d from = new Vector3d(hit.touch()).fma(-1.4, hit.ahead()).add(0, .5, 0);
            double ground = hit.feet().y() + .12;
            Vector3d spot = ShotFx.thrown(from, i + 2, since * .9, .16, .42, ground);
            double left = 1 - ShotKit.between(since, END - STRIKE - 3, END - STRIKE);
            stage.part("luska" + i, "pistolet_luska", spot, ShotFx.tumbling(i, Math.min(since, 9)), .8 * left);
        }
    }
}
