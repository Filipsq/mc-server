package pl.mchosting.server.legendy;

import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;
import pl.mchosting.server.legendy.rig.Stance.Grip;

/** The champion: a blade in each hand, light on his feet; he crosses both blades or leaps and drives them down. */
final class ChampionMotion extends MiniMotion {
    ChampionMotion(Rig rig, int now, boolean entrance) {
        super(rig, now, entrance, 4.6f, 15);
    }

    @Override
    float offTip() {
        return 15;
    }

    @Override
    float stride() {
        return 14;
    }

    /** Both blades with the same turn, as mirror images. */
    private static Stance blades(Stance s, double x, double y, double z, double pitch, double yaw, double roll) {
        held(s, "main", x, y, z, pitch, yaw, roll);
        return held(s, "off", -x, y, z, pitch, -yaw, -roll);
    }

    /** One foot ahead, the right blade low and the left one up in front of him. */
    @Override
    Stance ready() {
        Stance s = new Stance(right.move(0, 0, -2.4f), left.move(0, 0, 2.4f))
                .hold(new Grip("main", 0), new Grip("off", 0))
                .hips(0, -1.6, 0)
                .set("hips", 0, -.3, 0)
                .set("chest", .08, -.1, 0)
                .set("head", -.05, .4, 0);
        held(s, "main", 11.6, -2, 5, .2, .3, .1);
        return held(s, "off", -8.4, 1.4, 10.4, -.55, .35, 0);
    }

    @Override
    Stance gather() {
        Stance s = ready();
        if (second())
            return blades(
                    s.hips(0, -5, -.6)
                            .set("hips", .08, 0, 0)
                            .set("chest", .34, 0, 0)
                            .set("head", -.3, 0, 0)
                            .feet(right.move(0, 0, -2), left.move(0, 0, 2)),
                    11.4,
                    -2,
                    1.4,
                    .1,
                    .75,
                    0);
        // the arms crossed before the chest
        s.hips(0, -3, -1).set("hips", 0, 0, 0).set("chest", .24, 0, 0).set("head", -.15, 0, 0);
        held(s, "main", 2.4, 2.4, 10.4, -.45, -1, 0);
        return held(s, "off", -2.4, 4.4, 8.6, -.45, 1, 0);
    }

    /** The blades far out to the sides; or in the air, both points down. */
    @Override
    Stance high(int t) {
        Stance s = ready();
        double shake = .02 * Math.sin(t * 2.3);
        if (second()) {
            float up = hop(t);
            s.hips(0, 9 * up - 1, 0)
                    .set("hips", 0, 0, 0)
                    .set("chest", .1 + shake, 0, 0)
                    .set("head", .1, 0, 0);
            s.feet(
                    right.move(0, 9 * up, -4 * up).pitched(.6f * up),
                    left.move(0, 9 * up, up).pitched(.4f * up));
            return blades(s, 8.4, 4.4, 9, .75, -.1, 0);
        }
        s.hips(0, -.6, -1.8)
                .set("hips", 0, 0, 0)
                .set("chest", -.24 + shake, 0, 0)
                .set("head", .1, 0, 0)
                .feet(right.move(1, 0, -3.6f), left.move(-1, 0, 3));
        return blades(s, 14, 4.4, 1.4, -.35, 1.75, .3);
    }

    /** 0 on the floor to 1 at the top of the leap, in the last ticks before the blades land. */
    private float hop(int t) {
        float k = Math.clamp((t - (impact - 12)) / 8f, 0, 1);
        return k * (2 - k);
    }

    @Override
    Stance hit() {
        Stance s = ready();
        if (second()) {
            s.hips(0, -7.4, 1.6).set("hips", .1, 0, 0).set("chest", .5, 0, 0).set("head", -.45, 0, 0);
            return blades(s, 6.6, -2, 11, .62, .05, 0).feet(right.move(1, 0, -5).pitched(.4f), left.move(-1, 0, 4.4f));
        }
        s.hips(0, -4.6, 4.4)
                .set("hips", .08, 0, 0)
                .set("chest", .44, 0, 0)
                .set("head", -.42, 0, 0)
                .feet(right.move(0, 0, -5), left.move(0, 0, 6.4f));
        held(s, "main", 5, -.6, 12, .1, -.75, .9);
        return held(s, "off", -5, 1.6, 10.6, .1, .75, -.9);
    }

    @Override
    Stance after() {
        Stance s = hit();
        s.add("chest", .08, 0, 0);
        if (!second()) s.add("main", .1, -.25, 0).add("off", .1, .25, 0);
        return s.hips(0, s.y - .8, s.z + .4);
    }

    /** Down on one knee between his blades. */
    @Override
    Stance open(int t) {
        double pant = Math.sin(t * .55);
        Stance s = ready().hips(0, -7 + .4 * pant, 0)
                .set("hips", .1, 0, 0)
                .set("chest", .4 + .05 * pant, 0, .03)
                .set("head", .12 - .07 * pant, 0, .05)
                .feet(right.move(.6f, 0, -6).pitched(.6f), left.move(-.6f, 0, 4));
        return blades(s, 9, -.6, 9, .55, .15, 0);
    }

    /** The blades crossed before his face, then swept aside. */
    @Override
    Stance salute(int t) {
        double k = .5 + .5 * Math.sin((t - born) * .3 + 2.2);
        Stance s = ready().hips(0, -.4, -.6)
                .set("hips", 0, 0, 0)
                .set("chest", -.12, 0, 0)
                .set("head", -.08, 0, 0);
        held(s, "main", 5 + 6 * k, 3, 10.6 - 2 * k, -.9 + .3 * k, -.7 + 1.5 * k, 0);
        return held(s, "off", -5 - 6 * k, 3, 9.2 - .6 * k, -.9 + .3 * k, .7 - 1.5 * k, 0);
    }

    @Override
    Stance beaten() {
        Stance s = ready().hips(0, -8, 0)
                .set("hips", .2, 0, 0)
                .set("chest", .45, 0, 0)
                .set("head", .35, 0, 0)
                .feet(right.move(1, 0, -6).pitched(.6f), left.move(-1, 0, 4));
        return blades(s, 10, -1, 6, .2, .4, 0);
    }
}
