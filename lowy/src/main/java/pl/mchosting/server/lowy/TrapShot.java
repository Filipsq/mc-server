package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/** The Trapper's Crossbow: the bolt brings an iron trap on a chain. It lies open for a moment and snaps shut. */
final class TrapShot implements ShotShow {

    private static final int STEEL = 0xb9c0c8;
    private static final int HOT = 0xffc27a;
    private static final int LANDS = 2;
    private static final int SNAP = 7;
    private static final int END = 24;
    private static final int OPENS = 17;
    /** The bow of a jaw reaches this many blocks from the hinge at size 1. */
    private static final double JAW = 14 / 16.0;

    private static final double CLOSED = Math.toRadians(74);
    private static final double OPEN = Math.toRadians(6);
    private static final double BOLT = 1.5;
    private static final int LINKS = 6;

    private final ShotKit.Dice dice;

    TrapShot(ShotKit.Dice dice) {
        this.dice = dice;
    }

    @Override
    public int hitTicks() {
        return END;
    }

    @Override
    public int blow() {
        return SNAP;
    }

    /** The trap holds the animal, so it only jerks. */
    @Override
    public double lift(int age) {
        return ShotKit.hop(age - SNAP, .38, 4) + ShotKit.hop(age - SNAP - 4, .16, 3);
    }

    @Override
    public double spin(int age) {
        return 0;
    }

    /** The chain winds up around the crossbow. */
    @Override
    public void draw(ShotStage stage, Vector3dc hand, Vector3dc ahead, int age, double drawn) {
        if (age == 0) {
            stage.sound("kusza_traperska.naciag", 1, 1);
        }
        Vector3d right = ShotKit.right(ahead);
        List<Vector3d> points = new ArrayList<>();
        int pieces = 1 + (int) (drawn * 6);
        for (int i = 0; i <= pieces; i++) {
            double angle = i * .85 + age * .25;
            points.add(new Vector3d(hand)
                    .fma(Math.cos(angle) * .42, right)
                    .add(0, Math.sin(angle) * .42, 0)
                    .fma(.3 - i * .11, ahead));
        }
        ShotFx.rope(stage, "lancuch", "traper_lancuch", points, .42);
    }

    @Override
    public void fly(ShotStage stage, Flight flight) {
        int age = flight.age();
        if (age == 0) {
            stage.sound("kusza_traperska.strzal", 1, 1);
        }
        Quaternionf turn = ShotKit.facing(flight.ahead(), ShotKit.UP).rotateZ((float) (age * .5));
        stage.part("belt", "traper_belt", flight.at(), turn, BOLT);
        Vector3d right = ShotKit.right(flight.ahead());
        double length = Math.min(6, flight.from().distance(flight.at()));
        List<Vector3d> chain = new ArrayList<>();
        for (int i = 0; i <= LINKS; i++) {
            double back = .7 + i * (length - .7) / LINKS;
            chain.add(new Vector3d(flight.at())
                    .fma(-back, flight.ahead())
                    .fma(Math.sin(age * 1.4 + back * 1.5) * .12 * Math.min(1, back / 2), right)
                    .add(0, -back * back * .012, 0));
        }
        ShotFx.rope(stage, "lancuch", "traper_lancuch", chain, .85);
        ShotFx.tail(stage, dice, flight, .3, .15, HOT, STEEL);
    }

    @Override
    public void hit(ShotStage stage, Hit hit) {
        int age = hit.age();
        if (age == 0) {
            stage.sound("kusza_traperska.pulapka", 1, 1);
            ShotFx.sparks(stage, dice, hit.touch(), 16, 1.8, 6, STEEL, HOT);
        }
        trap(stage, hit);
        stake(stage, hit);
        int since = age - SNAP;
        if (since == 0) {
            stage.sound("kusza_traperska.zatrzask", 1, 1);
            ShotFx.spray(stage, dice, ShotStage.Puff.CRIT, hit.middle(), 26, .9);
            ShotFx.sparks(stage, dice, hit.middle(), 40, 3.6, 7, HOT, STEEL, ShotFx.WHITE);
            ShotFx.skirt(stage, dice, ShotStage.Puff.CLOUD, hit.floor(), 20, .28);
            stage.crumbs(ShotStage.Crumb.EARTH, hit.floor(), 24, hit.reach(.7) * 2);
        }
        ShotFx.flash(stage, hit.middle(), HOT, since, 3, 2.6);
        Vector3d floor = hit.floor();
        ShotFx.wave(stage, "fala0", "shock", STEEL, floor, since, 6, 9);
        ShotFx.wave(stage, "fala1", "ring", ShotFx.WHITE, new Vector3d(floor).add(0, .2, 0), since - 1, 6, 11);
        ShotFx.lying(
                stage,
                "szczeliny",
                "cracks",
                0x4c515a,
                floor,
                1.1,
                since < 0 ? 1 : ShotKit.between(age, OPENS, END),
                hit.reach(1.3) * 2);
    }

    /** The trap falls around the feet of the animal, trembles and snaps. */
    private void trap(ShotStage stage, Hit hit) {
        int age = hit.age();
        double size = hit.reach(.6) / JAW;
        double fall = Math.max(0, 1 - (double) age / LANDS);
        double gone = ShotKit.between(age, OPENS + 2, END);
        Vector3d at = new Vector3d(hit.feet()).add(0, .16 + 2.4 * fall * fall - .7 * gone, 0);
        if (age == LANDS) {
            stage.crumbs(ShotStage.Crumb.IRON, at, 14, size * 1.4);
            ShotFx.skirt(stage, dice, ShotStage.Puff.SMOKE, hit.floor(), 14, .1);
        }
        Quaternionf along =
                ShotKit.turned(Math.atan2(hit.ahead().x(), hit.ahead().z()) + .55 + fall * 2);
        stage.part("podstawa", "traper_podstawa", at, along, size * (1 - gone * .6));
        double tremble = age > LANDS && age < SNAP ? Math.sin(age * 2.6) * .07 * (age - LANDS) / 2 : 0;
        double open = OPEN
                + tremble
                + (CLOSED - OPEN)
                        * (age < SNAP ? 0 : 1 - ShotKit.between(age, OPENS, OPENS + 3))
                        * (1 - .14 * ShotKit.hop(age - SNAP, 1, 3));
        for (int side = 0; side < 2; side++) {
            Quaternionf jaw =
                    new Quaternionf(along).rotateY((float) (side * Math.PI)).rotateX((float) -open);
            Vector3d hinge = new Vector3d(at).add(0, .1 * size, 0);
            stage.part("szczeka" + side, "traper_szczeka", hinge, jaw, size * (1 - gone * .6));
        }
    }

    /** A stake is hammered in beside the animal and the chain between it and the trap pulls tight. */
    private void stake(ShotStage stage, Hit hit) {
        int age = hit.age();
        int start = 3;
        if (age < start) {
            return;
        }
        double in = ShotKit.ease((age - start + 1) / 2.0);
        double gone = ShotKit.between(age, OPENS + 2, END);
        Vector3d foot = hit.around(2.25, hit.reach(2.3), 0);
        Vector3d stake = new Vector3d(foot).add(0, .28 + 1.4 * (1 - in), 0);
        stage.part("kolek", "traper_kolek", stake, ShotKit.turned(.4).rotateZ(.16f), 1.15 * (1 - gone));
        if (age == start + 1) {
            stage.crumbs(ShotStage.Crumb.EARTH, foot, 12, .6);
        }
        if (gone > .5) {
            return;
        }
        double tight = ShotKit.between(age, SNAP - 1, SNAP);
        double shaking = age >= SNAP ? Math.cos(age * 2.7) * .1 * Math.exp((SNAP - age) * .35) : 0;
        Vector3d from = new Vector3d(foot).add(0, .42, 0);
        Vector3d to = hit.around(2.25, hit.reach(.6), .22);
        List<Vector3d> chain = new ArrayList<>();
        for (int i = 0; i <= 3; i++) {
            double k = i / 3.0;
            double sag = Math.sin(Math.PI * k) * (.24 * (1 - tight) - .02 - shaking);
            chain.add(new Vector3d(from).lerp(to, k).sub(0, Math.min(sag, .24), 0));
        }
        ShotFx.rope(stage, "lancuch", "traper_lancuch", chain, .8);
    }
}
