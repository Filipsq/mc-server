package pl.mchosting.server.lowy;

import org.joml.Quaternionf;
import org.joml.Vector3d;

/**
 * The Tracker's Rifle: footprints light up on the way to the animal, a scout drone scans it, a box of light locks on it
 * and three bullets hit one after another.
 */
final class TrackerShot implements ShotShow {

    private static final int GREEN = 0x4dff9a;
    private static final int PALE = 0xc9ffe0;
    private static final int STEPS = 6;
    private static final int LOCKED = 8;
    private static final int BULLETS = 3;
    private static final int STRIKE = 11;
    private static final int END = 24;

    private final ShotKit.Dice dice;

    TrackerShot(ShotKit.Dice dice) {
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
        return new View(4.2, 1, 5);
    }

    @Override
    public void fly(ShotStage stage, Flight flight) {
        int age = flight.age();
        if (age == 0) {
            stage.sound("karabin.strzal", 1, 1);
        }
        Vector3d right = ShotKit.right(flight.ahead());
        for (int i = 0; i < BULLETS; i++) {
            double angle = age * .5 + i * 2 * Math.PI / BULLETS;
            double wide = .34 * ShotKit.ease((age + 1) / 2.0);
            Vector3d at = new Vector3d(flight.at())
                    .fma(-i * .7, flight.ahead())
                    .fma(Math.cos(angle) * wide, right)
                    .add(0, Math.sin(angle) * wide, 0);
            stage.part("kula" + i, "karabin_kula", at, ShotKit.facing(flight.ahead(), ShotKit.UP), 1.15);
            Vector3d end = new Vector3d(at).fma(-Math.min(6, .5 + age * flight.speed()), flight.ahead());
            ShotFx.ray(stage, "smuga" + i, "streak", GREEN, at, end, 0, .8);
        }
        ShotFx.tail(stage, dice, flight, .3, .3, GREEN, PALE);
    }

    @Override
    public void hit(ShotStage stage, Hit hit) {
        int age = hit.age();
        if (age == 0) {
            stage.sound("karabin.trop", 1, 1);
            ShotFx.sparks(stage, dice, hit.touch(), 16, 2, 6, GREEN, PALE);
        }
        double gone = ShotKit.between(age, STRIKE + 3, END);
        ShotFx.light(stage, hit, GREEN, .45 + .55 * gone, 7);
        ShotFx.lying(
                stage,
                "radar",
                "ring",
                GREEN,
                hit.floor(),
                0,
                .2 + .8 * gone,
                hit.reach(1.3) * 2 * ShotKit.ease((age + 1) / 4.0));
        ShotFx.wave(stage, "echo", "ripple", GREEN, hit.floor(), age - 3, 6, 9);
        footprints(stage, hit);
        drone(stage, hit);
        scan(stage, hit);
        corners(stage, hit);
        for (int i = 0; i < BULLETS; i++) {
            bullet(stage, hit, i);
        }
        if (age >= STRIKE) {
            struck(stage, hit, age - STRIKE);
        }
    }

    /** Footprints light up one by one from the hunter's side to the animal. */
    private static void footprints(ShotStage stage, Hit hit) {
        int age = hit.age();
        Vector3d right = ShotKit.right(hit.ahead());
        double heading = Math.atan2(hit.ahead().x(), hit.ahead().z());
        for (int i = 0; i < STEPS; i++) {
            double lit = ShotKit.pop((age + 1 - i * .7) / 2);
            double gone = ShotKit.between(age, STRIKE - 1 + i * .5, STRIKE + 7 + i * .5);
            if (lit < .05 || gone >= 1) {
                continue;
            }
            Vector3d spot = hit.around(Math.PI, hit.reach(.5) + (STEPS - 1 - i) * .62, .13)
                    .fma(i % 2 == 0 ? .24 : -.24, right);
            String look = ShotKit.fading(ShotFx.OWN + "karabin_lapa", gone);
            stage.model("lapa" + i, look, ShotFx.WHITE, spot, ShotKit.turned(heading), ShotKit.flat(.62 * lit));
        }
    }

    /** The scout comes down beside the animal, hovers while it scans, and leaves after the hit. */
    private static void drone(ShotStage stage, Hit hit) {
        int age = hit.age();
        Vector3d at = scout(hit);
        double seen = ShotKit.ease((age + 1) / 2.0) * (1 - ShotKit.between(age, END - 4, END));
        if (seen < .05) {
            return;
        }
        Vector3d eye = hit.middle().sub(at).normalize();
        double lean = .16 * Math.sin(age * .6);
        Quaternionf turn = ShotKit.facing(new Vector3d(eye.x, eye.y * .45, eye.z).normalize(), ShotKit.UP)
                .rotateZ((float) lean);
        stage.part("dron", "karabin_dron", at, turn, 1.15 * seen);
        if (age >= 1 && age < STRIKE) {
            Vector3d end = new Vector3d(hit.feet()).add(0, line(hit), 0);
            ShotFx.beam(stage, "promien", GREEN, at, end, .35, .5);
        }
    }

    private static Vector3d scout(Hit hit) {
        double in = ShotKit.ease((hit.age() + 1) / 5.0);
        double out = ShotKit.between(hit.age(), STRIKE + 3, END);
        double high = hit.height() + 1.5 + 3 * (1 - in) + 5 * out * out + .1 * Math.sin(hit.age() * .8);
        return hit.around(1.1 + .3 * out, hit.reach(1.5), high);
    }

    /** How high the scanning net is now: it runs down and up the animal. */
    private static double line(Hit hit) {
        return hit.height() * (.5 + .55 * Math.cos(hit.age() * .8));
    }

    private static void scan(ShotStage stage, Hit hit) {
        int age = hit.age();
        if (age < 1 || age > LOCKED + 1) {
            return;
        }
        Vector3d at = new Vector3d(hit.feet()).add(0, Math.max(.05, line(hit)), 0);
        double heading = Math.atan2(hit.ahead().x(), hit.ahead().z());
        stage.part("skan", "karabin_skan", at, ShotKit.turned(heading), hit.width() * 1.2 + .5);
    }

    /** Eight corners of a box of light: they close around the animal and lock. */
    private void corners(ShotStage stage, Hit hit) {
        int age = hit.age();
        if (age < 3 || age > STRIKE + 4) {
            return;
        }
        if (age == LOCKED) {
            stage.sound("karabin.namierzony", 1, 1);
        }
        double close = ShotKit.between(age, 3, LOCKED);
        double jump = .12 * ShotKit.hop(age - LOCKED + 1, 1, 2);
        double open = Math.max(0, age - STRIKE) * .42;
        double wide = (hit.width() * .5 + .28) * (2.2 - 1.2 * close + jump) + open;
        double high = (hit.height() * .5 + .22) * (1.9 - .9 * close + jump) + open;
        double size = (.85 + .3 * hit.height()) * (1 - ShotKit.between(age, STRIKE + 1, STRIKE + 5));
        if (size < .04) {
            return;
        }
        double heading = Math.atan2(hit.ahead().x(), hit.ahead().z());
        for (int i = 0; i < 8; i++) {
            boolean top = i >= 4;
            Quaternionf turn = ShotKit.turned(heading + i % 4 * Math.PI / 2);
            // The arms of the corner go to its right, up and ahead; upper corners stand on their head.
            Vector3d out = turn.transform(new Vector3d(wide, 0, -wide));
            if (top) {
                turn.rotateZ((float) Math.PI).rotateY((float) (Math.PI / 2));
            }
            Vector3d at = hit.middle().add(out.x, top ? high : -high, out.z);
            stage.part("rog" + i, "karabin_naroznik", at, turn, size);
        }
    }

    private void bullet(ShotStage stage, Hit hit, int index) {
        int since = hit.age() - (STRIKE - BULLETS + 1 + index);
        if (since < 0 || since > 3) {
            return;
        }
        Vector3d right = ShotKit.right(hit.ahead());
        Vector3d into =
                hit.middle().add(0, (index - 1) * hit.height() * .22, 0).fma((index - 1) * hit.width() * .25, right);
        Vector3d from = new Vector3d(into).fma(-4.6, hit.ahead()).add(0, .5, 0).fma((index - 1) * 1.3, right);
        ShotFx.beam(stage, "strzal" + index, PALE, from, into, since / 4.0, .45 - since * .08);
        ShotFx.sign(stage, "blysk" + index, "burst", GREEN, new Vector3d(into).fma(-.6, hit.ahead()), since / 3.0, 1.5);
        if (since == 0) {
            if (index < BULLETS - 1) {
                stage.sound("karabin.kula", .8, 1 + index * .06);
            }
            ShotFx.sparks(stage, dice, into, 14, 2.4, 6, GREEN, PALE);
        }
    }

    private void struck(ShotStage stage, Hit hit, int since) {
        Vector3d floor = hit.floor();
        if (since == 0) {
            stage.sound("karabin.trafienie", 1, 1);
            ShotFx.sparks(stage, dice, hit.middle(), 56, 5, 10, GREEN, PALE, ShotFx.WHITE);
            ShotFx.spray(stage, dice, ShotStage.Puff.ELECTRIC_SPARK, hit.middle(), 24, .6);
        }
        ShotFx.flash(stage, hit.middle(), GREEN, since, 4, 3.8);
        ShotFx.wave(stage, "fala0", "shock", GREEN, new Vector3d(floor).add(0, .12, 0), since, 7, 12);
        ShotFx.wave(stage, "fala1", "ring", PALE, new Vector3d(floor).add(0, .34, 0), since - 2, 7, 12);
    }
}
