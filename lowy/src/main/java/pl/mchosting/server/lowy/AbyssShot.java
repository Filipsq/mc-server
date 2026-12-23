package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * The Abyss Crossbow: a ball of darkness that drags its tentacles behind it. A rift opens under the animal, an eye
 * looks out of it, and six tentacles rise, slam down on the animal and pull it into the ground for a moment.
 */
final class AbyssShot implements ShotShow {

    private static final int VIOLET = 0x8a3dff;
    private static final int PALE = 0xd9b8ff;
    private static final int DEEP = 0x4b1490;
    private static final int TENTACLES = 6;
    private static final int PIECES = 5;
    private static final int LOOSE = 3;
    private static final int OPENS = 5;
    private static final int SLAM = 11;
    private static final int PULLED = 5;
    /** How deep the animal is pulled. Its eyes have to stay above the ground, or it turns black. */
    private static final double DEPTH = .4;

    private static final int LEAVES = 22;
    private static final int END = 32;

    private final ShotKit.Dice dice;

    AbyssShot(ShotKit.Dice dice) {
        this.dice = dice;
    }

    @Override
    public int hitTicks() {
        return END;
    }

    @Override
    public int blow() {
        return SLAM;
    }

    @Override
    public View view() {
        return new View(5, 1.1, 5.6);
    }

    @Override
    public double lift(int age) {
        int since = age - SLAM;
        if (since < 0) {
            return 0;
        }
        double down = DEPTH * ShotKit.ease((since + 1) / 2.0) * (1 - ShotKit.ease((since - PULLED + 1) / 2.0));
        return ShotKit.hop(since - PULLED, 1.1, THROWN) - down;
    }

    /** Darkness flows into the crossbow and small tentacles grow out of it. */
    @Override
    public void draw(ShotStage stage, Vector3dc hand, Vector3dc ahead, int age, double drawn) {
        if (age == 0) {
            stage.sound("kusza_otchlani.naciag", 1, 1);
        }
        Vector3d right = ShotKit.right(ahead);
        for (int i = 0; i < 4 && drawn > .1; i++) {
            double angle = Math.PI / 4 + i * Math.PI / 2 + .25 * Math.sin(age * .35 + i);
            Vector3d out = new Vector3d(right).mul(Math.cos(angle)).add(0, Math.sin(angle), 0);
            Vector3d way = new Vector3d(ahead)
                    .mul(.7 + .3 * Math.sin(age * .5 + i))
                    .add(out)
                    .normalize();
            Vector3d spot = new Vector3d(hand).fma(.3 * drawn, way);
            stage.part("macka" + i, "otchlan_koniec", spot, ShotKit.facing(way, out), .7 * drawn);
        }
        Vector3d from = dice.anywhere().mul(1.3).add(hand);
        stage.spark(from, hand, age % 3 == 0 ? PALE : VIOLET, 6);
    }

    @Override
    public void fly(ShotStage stage, Flight flight) {
        int age = flight.age();
        if (age == 0) {
            stage.sound("kusza_otchlani.strzal", 1, 1);
            ShotFx.sparks(stage, dice, flight.at(), 20, 2, 4, VIOLET, PALE, DEEP);
        }
        double grown = ShotKit.ease((age + 1.5) / 3);
        Quaternionf turn = ShotKit.facing(flight.ahead(), ShotKit.UP).rotateZ((float) (age * .4));
        stage.part("kula", "otchlan_kula", flight.at(), turn, 1.5 * grown);
        Vector3d right = ShotKit.right(flight.ahead());
        double trails = ShotKit.ease(age / 2.0); // at first they would hang before the hunter's eyes
        for (int i = 0; i < LOOSE && trails > 0; i++) {
            double angle = age * .4 + i * 2 * Math.PI / LOOSE;
            List<Vector3d> points = new ArrayList<>();
            for (int k = 0; k <= 4; k++) {
                double wide = .22 + .17 * k + .13 * k * Math.sin(age * 1.2 - k * 1.1 + i);
                double turned = angle - k * .3;
                points.add(new Vector3d(flight.at())
                        .fma(-.35 - k * .62 * trails, flight.ahead())
                        .fma(Math.cos(turned) * wide, right)
                        .add(0, Math.sin(turned) * wide, 0));
            }
            Vector3d side = new Vector3d(right).mul(-Math.sin(angle)).add(0, Math.cos(angle), 0);
            tentacle(stage, "ogon_macki" + i + "_", points, side, 1.05 * grown);
        }
        ShotFx.tail(stage, dice, flight, .45, .7, VIOLET, DEEP);
    }

    /** A tentacle through many points, thinner and thinner, with its suckers turned in. */
    private static void tentacle(ShotStage stage, String key, List<Vector3d> points, Vector3dc side, double thick) {
        int last = points.size() - 1;
        for (int i = 1; i <= last; i++) {
            Vector3d from = points.get(i - 1);
            Vector3d way = new Vector3d(points.get(i)).sub(from);
            double length = way.length();
            if (length < 1e-3) {
                continue;
            }
            Vector3d middle = new Vector3d(from).fma(.5, way);
            way.div(length);
            Vector3d back = new Vector3d(way).cross(side);
            double wide = thick * (1 - .5 * (i - 1) / last);
            Vector3d size = new Vector3d(wide, wide, i == last ? length * .95 : length);
            String look = ShotFx.OWN + (i == last ? "otchlan_koniec" : "otchlan_macka");
            stage.model(key + i, look, ShotFx.WHITE, middle, ShotKit.facing(way, back), size);
        }
    }

    @Override
    public void hit(ShotStage stage, Hit hit) {
        int age = hit.age();
        if (age == 0) {
            stage.sound("kusza_otchlani.macki", 1, 1);
            ShotFx.sparks(stage, dice, hit.touch(), 26, 2.6, 8, VIOLET, PALE, DEEP);
        }
        double gone = ShotKit.between(age, LEAVES + 2, END);
        ShotFx.light(stage, hit, VIOLET, .25 + .75 * gone, 9);
        double rift = hit.reach(1.75) * 2 * ShotKit.pop((age + 1) / 5.0) * (1 - ShotKit.between(age, LEAVES + 5, END));
        if (rift > .05) {
            Vector3d low = new Vector3d(hit.floor()).add(0, .02, 0);
            stage.part("dziura", "otchlan_dziura", low, ShotKit.turned(age * .05), rift);
        }
        eye(stage, hit);
        for (int i = 0; i < TENTACLES; i++) {
            arm(stage, hit, i);
        }
        if (age >= SLAM) {
            slammed(stage, hit, age - SLAM);
        } else if (age > 1) {
            Vector3d from = hit.around(dice.roll() * 7, hit.reach(1.4) * dice.roll(), .1);
            stage.spark(from, new Vector3d(from).add(0, 1.6, 0), age % 2 == 0 ? PALE : VIOLET, 9);
        }
    }

    /** One tentacle of the ring: it rises waving, slams over the animal and slides back into the rift. */
    private void arm(ShotStage stage, Hit hit, int index) {
        int age = hit.age();
        double risen = ShotKit.pop((age - 1 - index * .4) / 6) * (1 - ShotKit.between(age, LEAVES + 1, END - 2));
        if (risen < .04) {
            return;
        }
        double angle = .52 + index * 2 * Math.PI / TENTACLES;
        double closed = ShotKit.between(age, SLAM - 2.2, SLAM) * (1 - ShotKit.between(age, LEAVES - 3, LEAVES + 1));
        double ring = hit.reach(1.05);
        double high = hit.height() + 2.1;
        // The two before the hunter are lower, so that they do not hide the animal.
        high *= 1 - .3 * Math.max(0, -Math.cos(angle));
        Vector3d side = hit.around(angle + Math.PI / 2, 1, 0).sub(hit.feet());
        List<Vector3d> points = new ArrayList<>();
        for (int k = 0; k <= PIECES; k++) {
            double u = (double) k / PIECES;
            double sway = Math.sin(age * .6 + index * 1.9 + u * 2.4) * .4 * u;
            Vector3d free =
                    hit.around(angle, ring + .65 * Math.sin(u * 2.7), high * u).fma(sway, side);
            double over = (hit.height() * .5 + 1.15) * Math.sin(u * 2.5);
            Vector3d down = hit.around(angle, ring * Math.max(.1, Math.cos(u * 1.55)), over);
            down.add(0, lift(age) * u, 0);
            Vector3d point = free.lerp(down, closed);
            point.y = hit.feet().y() - .4 + (point.y - hit.feet().y() + .4) * risen;
            points.add(point);
        }
        tentacle(stage, "macka" + index + "_", points, side, Math.min(2.1, 1.25 + .28 * hit.height()));
    }

    /** The eye comes up behind the animal, opens, looks around and closes again. */
    private static void eye(ShotStage stage, Hit hit) {
        int age = hit.age();
        double risen = ShotKit.pop((age - 1) / 5.0) * (1 - ShotKit.between(age, LEAVES + 1, END - 1));
        if (risen < .05) {
            return;
        }
        double open = ShotKit.between(age, OPENS, OPENS + 2.5)
                * (1 - ShotKit.hop(age - SLAM + 1, 1, 3))
                * (1 - ShotKit.between(age, LEAVES - 1, LEAVES + 2));
        double size = 1.7 + .35 * hit.height();
        double high = ShotKit.mix(-size, hit.height() * .8 + 1.25, risen) + .08 * Math.sin(age * .5);
        Vector3d at = hit.around(0, hit.reach(1.5), high);
        Vector3d towards = new Vector3d(-hit.ahead().x(), -.12, -hit.ahead().z()).normalize();
        Quaternionf turn = ShotKit.facing(towards, ShotKit.UP);
        Quaternionf looks = new Quaternionf(turn).rotateY((float) (.3 * Math.sin(age * .45)));
        stage.part("oko", "otchlan_oko", at, looks, size);
        float lids = (float) (.68 * (1 - open));
        stage.part("powieka_gora", "otchlan_powieka", at, new Quaternionf(turn).rotateX(lids), size);
        Quaternionf under = new Quaternionf(turn).rotateX(-lids).rotateZ((float) Math.PI);
        stage.part("powieka_dol", "otchlan_powieka", at, under, size);
        ShotFx.sign(stage, "aura", "glow", VIOLET, new Vector3d(at).fma(-.6, towards), .3, size * 2.2 * risen);
    }

    private void slammed(ShotStage stage, Hit hit, int since) {
        Vector3d middle = hit.middle();
        Vector3d floor = hit.floor();
        if (since == 0) {
            stage.sound("kusza_otchlani.zamkniecie", 1, 1);
            ShotFx.sparks(stage, dice, middle, 70, 5.4, 11, VIOLET, PALE, DEEP);
            ShotFx.skirt(stage, dice, ShotStage.Puff.SMOKE, floor, 30, .3);
            stage.crumbs(ShotStage.Crumb.COAL, middle, 26, 2.2);
        }
        ShotFx.flash(stage, middle, VIOLET, since, 4, 4.2);
        ShotFx.wave(stage, "fala0", "shock", VIOLET, new Vector3d(floor).add(0, .14, 0), since, 7, 13);
        ShotFx.wave(stage, "fala1", "ripple", PALE, new Vector3d(floor).add(0, .36, 0), since - 2, 8, 13);
        if (since < 12) {
            Vector3d from = hit.around(dice.roll() * 7, hit.reach(1.5) * dice.roll(), .1);
            stage.spark(from, new Vector3d(from).add(0, 2, 0), since % 2 == 0 ? PALE : VIOLET, 10);
        }
    }
}
