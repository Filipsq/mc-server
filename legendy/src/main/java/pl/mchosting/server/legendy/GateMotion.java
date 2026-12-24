package pl.mchosting.server.legendy;

import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;
import pl.mchosting.server.legendy.rig.Stance.Grip;

/** The gate guardian: he walks behind his shield, breaks the floor with a hammer or drops the whole gate on it. */
final class GateMotion extends MiniMotion {
    /** The shield stands upright, its face to the front. */
    private static final double UP = -Math.PI / 2;

    GateMotion(Rig rig, int now, boolean entrance) {
        super(rig, now, entrance, 5.6f, 15);
    }

    @Override
    float offTip() {
        return -11;
    }

    @Override
    float stride() {
        return 9;
    }

    /** With the shield before him, the hammer low at his side. */
    @Override
    Stance ready() {
        Stance s = new Stance(right, left)
                .hold(new Grip("main", 0), new Grip("off", 0))
                .hips(0, -1.4, 0)
                .set("hips", 0, -.18, 0)
                .set("chest", .12, -.1, 0)
                .set("head", -.08, .25, 0);
        held(s, "main", 13.5, -2.6, 3.4, .35, .12, 0);
        return held(s, "off", -6.6, .6, 11.6, UP + .06, .1, 0);
    }

    @Override
    Stance gather() {
        Stance s = ready();
        if (second()) {
            s.hips(0, -3.4, -1).set("hips", 0, 0, 0).set("chest", .24, 0, 0).set("head", -.2, 0, 0);
            held(s, "main", 13, -1, 2, .2, .5, 0);
            return held(s, "off", -4.6, -1.4, 11, UP + .1, 0, 0);
        }
        s.hips(1.4, -2.6, -2).set("hips", 0, -.35, 0).set("chest", .1, -.35, 0).set("head", 0, .6, 0);
        held(s, "main", 14, 1.4, -2.4, -.5, 1.2, 0);
        return held(s, "off", -4.6, .6, 12, UP + .04, .55, 0);
    }

    /** The hammer lies back over his shoulder; or the gate is heaved off the floor. */
    @Override
    Stance high(int t) {
        Stance s = ready();
        double shake = .02 * Math.sin(t * 2.3);
        if (second()) {
            s.hips(0, .4, -1.8)
                    .set("hips", 0, 0, 0)
                    .set("chest", -.2 + shake, 0, 0)
                    .set("head", .1, 0, 0);
            held(s, "main", 13.4, 1, 1, -.1, .9, 0);
            return held(s, "off", -4.6, 8.4, 12, UP - .12, 0, shake).feet(right.move(0, 0, -3.4f), left.move(0, 0, 3));
        }
        s.hips(1.8, -.8, -2.8)
                .set("hips", 0, -.45, 0)
                .set("chest", -.12 + shake, -.5, 0)
                .set("head", .05, .8, 0);
        held(s, "main", 13.4, 7.4, 1.4, -2.15, .35, 0);
        return held(s, "off", -4.4, 1.6, 12.4, UP, .8, 0).feet(right.move(.6f, 0, -4.4f), left.move(0, 0, 3.4f));
    }

    @Override
    Stance hit() {
        Stance s = ready();
        if (second()) {
            s.hips(0, -4.6, 3.4).set("hips", .1, 0, 0).set("chest", .42, 0, 0).set("head", -.4, 0, 0);
            held(s, "main", 13.4, -1, 3, .3, .7, 0);
            return held(s, "off", -4, -5, 12.6, UP - .3, 0, 0).feet(right.move(0, 0, -5), left.move(0, 0, 6));
        }
        s.hips(0, -4.4, 4.4).set("hips", .1, .25, 0).set("chest", .5, .35, 0).set("head", -.5, -.45, 0);
        held(s, "main", 6.4, -3.4, 12.6, .42, -.25, 0);
        return held(s, "off", -11, .4, 7.6, UP - .4, -.8, 0).feet(right.move(0, 0, -4.6f), left.move(0, 0, 7));
    }

    @Override
    Stance after() {
        Stance s = hit();
        return s.hips(s.x, s.y - 1, s.z + .6).add("chest", .08, 0, 0).add("head", -.05, 0, 0);
    }

    /** Leaning on the gate he has set down, panting. */
    @Override
    Stance open(int t) {
        double pant = Math.sin(t * .55);
        Stance s = ready().hips(0, -3.6 + .4 * pant, 0)
                .set("hips", .12, 0, 0)
                .set("chest", .42 + .05 * pant, .1, .05)
                .set("head", .1 - .07 * pant, -.1, .08)
                .feet(right.move(.6f, 0, -3), left.move(-.6f, 0, 3));
        held(s, "main", 12.6, -3.4, 5, .5, .15, 0);
        return held(s, "off", -4, -1.4, 13, UP - .5, .1, 0);
    }

    /** He beats the hammer against the shield. */
    @Override
    Stance salute(int t) {
        double beat = Math.max(0, Math.sin(t * 1.05));
        Stance s = ready().hips(0, -.6, -.6)
                .set("hips", 0, 0, 0)
                .set("chest", -.12, .1 - .2 * beat, 0)
                .set("head", -.16, -.1, 0);
        held(s, "main", 12.4 - beat, .6, 9.4, -.55, -.75 + .75 * beat, 0);
        return held(s, "off", -5, 1.6, 12.4, UP, .3, 0);
    }

    @Override
    Stance beaten() {
        Stance s = ready().hips(0, -7, 0)
                .set("hips", .2, 0, 0)
                .set("chest", .45, 0, 0)
                .set("head", .3, 0, 0)
                .feet(right.move(1, 0, -5).pitched(.5f), left.move(-1, 0, 3));
        held(s, "main", 12.6, -3.4, 4, .1, .3, 0);
        return held(s, "off", -4.6, 1.4, 12, UP - .5, .1, 0);
    }
}
