package pl.mchosting.server.legendy;

import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;
import pl.mchosting.server.legendy.rig.Stance.Grip;

/** The headsman: tall and stooped, both hands on one long weapon that he swings from the shoulder. */
final class HeadsmanMotion extends MiniMotion {
    HeadsmanMotion(Rig rig, int now, boolean entrance) {
        super(rig, now, entrance, 4.4f, 19);
    }

    @Override
    float offTip() {
        return 0;
    }

    @Override
    float stride() {
        return 14;
    }

    /** The weapon across the body, its head low on his right side. */
    @Override
    Stance ready() {
        Stance s = new Stance(right, left)
                .hold(new Grip("main", 1), new Grip("main", -8))
                .hips(0, -1.4, 0)
                .set("hips", .04, -.12, 0)
                .set("chest", .24, -.1, 0)
                .set("head", -.18, .2, 0);
        return held(s, "main", 5.4, -1, 9, .42, 1.42, .25);
    }

    @Override
    Stance gather() {
        Stance s = ready();
        double side = second() ? -1 : 1;
        s.hips(1.4 * side, -3, -1.4)
                .set("hips", 0, -.35 * side, 0)
                .set("chest", .2, -.45 * side, 0)
                .set("head", -.15, .7 * side, 0);
        return second() ? held(s, "main", -1.4, -.4, 9.6, .1, -1.3, -.3) : held(s, "main", 7, .4, 6.4, -.2, 1.5, .3);
    }

    /** Wound up over the shoulder, the hands at the height of the chest and the head of the weapon behind him. */
    @Override
    Stance high(int t) {
        Stance s = gather();
        double shake = .02 * Math.sin(t * 2.3), side = second() ? -1 : 1;
        s.hips(1.8 * side, -1.4, -2.6)
                .set("hips", 0, -.5 * side, 0)
                .set("chest", .02 + shake, -.6 * side, 0)
                .set("head", -.05, .95 * side, 0)
                .feet(right.move(0, 0, -3.6f * (float) side), left.move(0, 0, 3.6f * (float) side));
        return second() ? held(s, "main", -4, 5, 8.4, -.7, -2.35, -.4) : held(s, "main", 8.6, 5, 7, -.7, 2.4, .4);
    }

    @Override
    Stance hit() {
        Stance s = ready();
        double side = second() ? -1 : 1;
        s.hips(-side, -4.8, 4)
                .set("hips", .12, .35 * side, 0)
                .set("chest", .5, .4 * side, 0)
                .set("head", -.5, -.55 * side, 0)
                .feet(right.move(0, 0, -5 * (float) side), left.move(0, 0, 5 * (float) side));
        return second() ? held(s, "main", 4.4, -3, 9.6, .3, .45, -.5) : held(s, "main", 1.4, -3, 11, .3, -.5, .5);
    }

    @Override
    Stance after() {
        Stance s = hit();
        double side = second() ? -1 : 1;
        s.add("chest", .06, .2 * side, 0).add("main", 0, -.35 * side, 0);
        return s.hips(s.x, s.y - .8, s.z + .4);
    }

    /** Bent over the weapon, which stands with its head on the floor. */
    @Override
    Stance open(int t) {
        double pant = Math.sin(t * .55);
        Stance s = ready().hips(0, -3.4 + .4 * pant, -.6)
                .set("hips", .12, 0, 0)
                .set("chest", .5 + .05 * pant, 0, .04)
                .set("head", .1 - .07 * pant, 0, .06)
                .feet(right.move(.8f, 0, -3.4f), left.move(-.8f, 0, 3));
        return held(s, "main", 2.4, -2.4, 12, .75, -.1, 0);
    }

    /** He sets the weapon down before him and looks from one player to the next. */
    @Override
    Stance salute(int t) {
        Stance s = ready().hips(0, -.4, 0)
                .set("hips", 0, 0, 0)
                .set("chest", 0, 0, 0)
                .set("head", -.05, .5 * Math.sin(t * .28), 0);
        return held(s, "main", .8, 1.4, 10.6, 1.5, 0, 0);
    }

    @Override
    Stance beaten() {
        Stance s = ready().hips(0, -8.4, 0)
                .set("hips", .2, 0, 0)
                .set("chest", .5, 0, 0)
                .set("head", .35, 0, 0)
                .feet(right.move(1, 0, -6).pitched(.6f), left.move(-1, 0, 4));
        return held(s, "main", 5, 2.4, 9, .2, .8, .2);
    }
}
