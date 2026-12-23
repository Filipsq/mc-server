package pl.mchosting.server.lowy;

import org.joml.Quaternionf;
import org.joml.Vector3d;

/**
 * The Sheriff's Revolver: a great cylinder turns over the animal and fires all six chambers around it, then the
 * sheriff's star falls from the sky and the animal is under arrest.
 */
final class SheriffShot implements ShotShow {

    private static final int GOLD = 0xffd467;
    private static final int COPPER = 0xd98a3d;
    private static final int DUST = 0xd8b98a;
    private static final int CHAMBERS = 6;
    private static final int FIRST = 3;
    private static final int STRIKE = 11;
    private static final int END = 28;
    private static final int LEAVES = 21;
    private static final double CYLINDER = 2.3;
    private static final double STAR = 2.7;

    private final ShotKit.Dice dice;

    SheriffShot(ShotKit.Dice dice) {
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
        return new View(4, .9, 5.4);
    }

    @Override
    public void fly(ShotStage stage, Flight flight) {
        int age = flight.age();
        if (age == 0) {
            stage.sound("rewolwer.strzal", 1, 1);
        }
        Quaternionf turn = ShotKit.facing(flight.ahead(), ShotKit.UP).rotateZ((float) (age * 1.4));
        stage.part("kula", "rewolwer_kula", flight.at(), turn, 1.3);
        Vector3d right = ShotKit.right(flight.ahead());
        // Two threads of smoke wind around the way it came.
        for (int i = 0; i < 12; i++) {
            double back = .8 + i * .32;
            double angle = age * 1.2 - back * 1.7 + (i % 2) * Math.PI;
            Vector3d spot = new Vector3d(flight.at())
                    .fma(-back, flight.ahead())
                    .fma(Math.cos(angle) * .3, right)
                    .add(0, Math.sin(angle) * .3, 0);
            stage.sign("smuga" + i, "legendy/fx/mote", i % 2 == 0 ? GOLD : COPPER, spot, .34 - i * .018);
        }
        stage.spark(flight.at(), new Vector3d(flight.at()).fma(-1.4, flight.ahead()), GOLD, 3);
    }

    @Override
    public void hit(ShotStage stage, Hit hit) {
        int age = hit.age();
        if (age == 0) {
            stage.sound("rewolwer.bebenek", 1, 1);
            ShotFx.sparks(stage, dice, hit.touch(), 20, 2, 6, GOLD, COPPER);
        }
        if (age == FIRST) {
            stage.sound("rewolwer.seria", 1, 1);
        }
        ShotFx.light(stage, hit, GOLD, .35 + .65 * ShotKit.between(age, LEAVES, END), 7);
        cylinder(stage, hit);
        for (int i = 0; i < CHAMBERS; i++) {
            shot(stage, hit, i);
        }
        star(stage, hit);
        if (age >= STRIKE) {
            struck(stage, hit, age - STRIKE);
        }
    }

    private static Vector3d over(Hit hit) {
        return hit.around(0, hit.reach(.9), hit.height() + 2);
    }

    /** The cylinder hangs over the animal; it clicks a chamber on with every shot. */
    private static void cylinder(ShotStage stage, Hit hit) {
        int age = hit.age();
        double seen = ShotKit.pop((age + 1) / 3.0) * (1 - ShotKit.between(age, STRIKE - 2, STRIKE + 1));
        if (seen < .05) {
            return;
        }
        int fired = Math.clamp(age - FIRST + 1, 0, CHAMBERS);
        double turned = Math.PI / 3 * fired + (age < FIRST ? age * .9 : 0);
        double kick = age >= FIRST && age < FIRST + CHAMBERS ? .16 : 0;
        Quaternionf turn =
                ShotKit.facing(towards(hit), ShotKit.UP).rotateX(.18f).rotateZ((float) turned);
        Vector3d at = over(hit).fma(kick, hit.ahead());
        stage.part("bebenek", "rewolwer_bebenek", at, turn, CYLINDER * seen);
    }

    /** The way to the hunter. */
    private static Vector3d towards(Hit hit) {
        return new Vector3d(-hit.ahead().x(), 0, -hit.ahead().z()).normalize();
    }

    /** One of the six shots: fire at the upper chamber, a streak, and dust where it hits the ground. */
    private void shot(ShotStage stage, Hit hit, int index) {
        int since = hit.age() - FIRST - index;
        if (since < 0 || since > 4) {
            return;
        }
        Vector3d muzzle = over(hit).add(0, .3 * CYLINDER, 0).fma(.35 * CYLINDER, towards(hit));
        Vector3d ground = hit.around(index * Math.PI / 3 + .5, hit.reach(.45), .1);
        ShotFx.beam(stage, "smuga" + index, GOLD, muzzle, ground, since / 3.0, .6);
        ShotFx.sign(stage, "ogien" + index, "burst", GOLD, muzzle, since / 3.0, 1.2);
        ShotFx.wave(stage, "krazek" + index, "ring", DUST, ground, since, 5, 2.4);
        if (since == 0) {
            stage.crumbs(ShotStage.Crumb.EARTH, ground, 9, .5);
            stage.puff(ShotStage.Puff.CLOUD, ground, new Vector3d(0, .1, 0));
            stage.puff(ShotStage.Puff.SMOKE, muzzle, new Vector3d(0, .08, 0));
            ShotFx.sparks(stage, dice, ground, 6, 1.2, 6, GOLD, DUST);
        }
    }

    /** The star falls behind the animal, turning, and stands there like a badge. */
    private static void star(ShotStage stage, Hit hit) {
        int age = hit.age();
        int start = STRIKE - 3;
        double left = 1 - ShotKit.between(age, LEAVES, END);
        if (age < start || left < .04) {
            return;
        }
        double fall = Math.max(0, (STRIKE - age) / 3.0);
        double high = STAR * .66 + hit.height() * .3 + 5.5 * fall;
        double shake = age > STRIKE ? Math.sin(age * 2.6) * .12 * Math.exp((STRIKE - age) * .4) : 0;
        double turned = fall * 5 + (age > LEAVES ? (age - LEAVES) * .5 : 0);
        Vector3d at = hit.around(0, hit.reach(.5), high);
        Quaternionf turn = ShotKit.facing(towards(hit), ShotKit.UP)
                .rotateY((float) turned)
                .rotateX(.2f)
                .rotateZ((float) shake);
        stage.part("gwiazda", "rewolwer_gwiazda", at, turn, STAR * left);
        ShotFx.sign(stage, "blask", "flare", GOLD, at, .45 + .5 * (1 - left), 4.2 * left);
    }

    private void struck(ShotStage stage, Hit hit, int since) {
        Vector3d middle = hit.middle();
        Vector3d floor = hit.floor();
        if (since == 0) {
            stage.sound("rewolwer.gwiazda", 1, 1);
            ShotFx.sparks(stage, dice, middle, 70, 5.4, 11, GOLD, COPPER, ShotFx.WHITE);
            ShotFx.skirt(stage, dice, ShotStage.Puff.CLOUD, floor, 26, .36);
            stage.crumbs(ShotStage.Crumb.GOLD, middle, 24, 2);
        }
        ShotFx.flash(stage, middle, GOLD, since, 4, 4);
        ShotFx.wave(stage, "fala0", "shock", GOLD, new Vector3d(floor).add(0, .12, 0), since, 7, 13);
        ShotFx.wave(stage, "fala1", "ring", ShotFx.WHITE, new Vector3d(floor).add(0, .34, 0), since - 2, 7, 12);
        ShotFx.lying(
                stage,
                "szczeliny",
                "cracks",
                COPPER,
                new Vector3d(floor).add(0, .03, 0),
                .8,
                ShotKit.between(since, 6, 15),
                hit.reach(1.5) * 2);
        if (since < 14 && since % 2 == 0) {
            Vector3d spot = hit.around(dice.roll() * 7, 1.6, .4 + dice.roll() * 2.4);
            stage.spark(spot, new Vector3d(spot).add(0, .4, 0), GOLD, 7);
        }
    }
}
