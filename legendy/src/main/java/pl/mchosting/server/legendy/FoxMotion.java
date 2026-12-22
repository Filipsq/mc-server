package pl.mchosting.server.legendy;

import java.util.List;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;
import pl.mchosting.server.legendy.rig.Stance.Foot;

/**
 * The Jade Kitsune: she sets one paw before the other without a sound, and her nine tails never stop. They strike
 * ahead over her back, whirl around her and open like a fan when she calls the foxfire.
 */
final class FoxMotion extends BossMotion {
    private static final int LASH = 0, POUNCE = 1, WHIRL = 2;

    private static final float ANKLE = 2.2f;
    private static final Foot HIND_R = new Foot(4.4f, ANKLE, -8.6f, 0, .12f),
            HIND_L = new Foot(-4.4f, ANKLE, -8.6f, 0, -.12f);
    private static final Foot FORE_R = new Foot(3.8f, ANKLE, 5.4f, 0, .06f),
            FORE_L = new Foot(-3.8f, ANKLE, 5.4f, 0, -.06f);
    private static final int TAILS = 9;
    private static final List<String> LATE = List.of("jaw", "ear_r", "ear_l");
    private static final float ROUND = (float) (2 * Math.PI);

    private final Sway drag = new Sway(), lift = new Sway();

    FoxMotion(Rig rig, int now, boolean entrance) {
        super(rig, now, entrance);
    }

    @Override
    int swing(int move) {
        return switch (move) {
            case LASH -> 4;
            case POUNCE -> 6;
            case WHIRL -> 8;
            default -> 3;
        };
    }

    @Override
    float stride() {
        return 13;
    }

    @Override
    float stands() {
        return .62f;
    }

    @Override
    int drop() {
        return 14;
    }

    @Override
    List<String> late() {
        return LATE;
    }

    @Override
    Point edge() {
        return move == LASH || move == WHIRL ? new Point("tip5", new Vector3f(0, 0, -12)) : null;
    }

    @Override
    Breath breath() {
        boolean calls = move == Hazard.SIGNATURE && now >= impact - 1 && now <= impact + 8;
        return calls ? new Breath("head", new Vector3f(0, 0, 8), new Vector3f(0, -.1f, 1), .9f) : null;
    }

    @Override
    List<Cue> cues() {
        List<Cue> out = super.cues();
        // Paws of silk: she is only heard when she lands.
        out.remove(Cue.STEP);
        return out;
    }

    private static Stance ready() {
        return tails(new Stance(HIND_R, HIND_L).foreFeet(FORE_R, FORE_L), .62, .62, .3)
                .hips(0, -1.6, 0)
                .set("neck", .12, 0, 0)
                .set("head", -.05, 0, 0)
                .both("ear", 0, .15, -.18);
    }

    /**
     * The nine tails as a fan.
     *
     * @param up how high they are carried: 0 straight behind her, 1.57 upright, more reaches over her back
     * @param wide how far the fan is open, 1 is a half circle
     * @param curl how far the tips bend up
     */
    private static Stance tails(Stance s, double up, double wide, double curl) {
        for (int i = 0; i < TAILS; i++) {
            int off = 4 - i;
            // The outer tails hang lower, so the open fan is round.
            s.set("tail" + (i + 1), up - Math.abs(off) * .13 * wide, off * .3 * wide, 0)
                    .set("tip" + (i + 1), curl, off * .04 * wide, 0);
        }
        return s;
    }

    @Override
    Stance standing(int t) {
        Stance s = ready();
        float breath = (float) Math.sin(t * .09), slow = (float) Math.sin(t * .041);
        s.y += .25f * breath;
        s.add("chest", .015 * breath, look * .15, 0)
                .add("neck", -.02 * breath, look * .4, 0)
                .add("head", .02 * breath, look * .5 + .15 * slow, .08 * slow);
        // Now and then an ear turns to a sound.
        if (t % 74 < 5) s.add("ear_r", 0, .5, -.1);
        if (t % 97 < 5) s.add("ear_l", 0, -.5, .1);
        if (stepping < .02) return s;

        float a = (float) stepping;
        double p = phase(t), w = p * 2 * Math.PI;
        s.feet(step(HIND_R.move(-1.6f * a, 0, 0), p, a, 3.4), step(HIND_L.move(1.6f * a, 0, 0), p + .5, a, 3.4));
        s.foreFeet(step(FORE_R.move(-1.6f * a, 0, 0), p + .7, a, 4), step(FORE_L.move(1.6f * a, 0, 0), p + .2, a, 4));
        float side = (float) Math.sin(w), dip = (float) Math.cos(2 * w);
        s.x += .5f * a * side;
        s.y += a * (-.4f - .35f * dip);
        s.add("hips", .02 * a * dip, .07 * a * Math.cos(w), -.05 * a * side)
                .add("chest", -.03 * a * dip, -.10 * a * Math.cos(w), .06 * a * side)
                .add("neck", .18 * a + .04 * a * dip, .03 * a * Math.cos(w), 0)
                .add("head", -.16 * a - .04 * a * dip, 0, 0);
        return s;
    }

    // ---------------------------------------------------------------- attacks

    @Override
    Stance gather() {
        Stance s = ready();
        return switch (move) {
            case LASH ->
                tails(s, 1.2, .8, .2).hips(0, -3, -1).set("neck", .3, 0, 0).set("head", -.2, 0, 0);
            case POUNCE ->
                tails(s, .3, .4, .2).hips(0, -4, -2).set("chest", .12, 0, 0).set("neck", .3, 0, 0);
            case WHIRL ->
                tails(s, .5, .3, .1).hips(0, -2.6, 0).set("chest", 0, .2, 0).set("neck", .2, .3, 0);
            default ->
                tails(s, .5, .3, .5).hips(0, -2.4, -1).set("neck", .4, 0, 0).set("head", .3, 0, 0);
        };
    }

    @Override
    Stance high(int t) {
        Stance s = ready();
        double shake = .015 * Math.sin(t * 2.2);
        return switch (move) {
            // Front low, hind high, all tails upright like blades.
            case LASH ->
                tails(s, 1.5 + shake, 1.1, -.25)
                        .hips(0, -1.8, -2)
                        .set("hips", .14, 0, 0)
                        .set("chest", .12, 0, 0)
                        .set("neck", .25, 0, 0)
                        .set("head", -.4, 0, 0)
                        .set("jaw", .3, 0, 0)
                        .both("ear", -.7, .2, -.2)
                        .foreFeet(FORE_R.move(1, 0, 2.5f), FORE_L.move(-1, 0, 2.5f));
            case POUNCE ->
                tails(s, .25 + shake, .7, .5)
                        .hips(0, -5.4, -4.5)
                        .set("hips", -.06, 0, 0)
                        .set("chest", .18, 0, 0)
                        .set("neck", .4, 0, 0)
                        .set("head", -.45, 0, 0)
                        .both("ear", -.8, .2, -.1);
            case WHIRL ->
                tails(s, .2, .9, .1)
                        .hips(0, -2.8, 0)
                        .spin(-.8)
                        .set("chest", .05, .35, 0)
                        .set("neck", .2, .5 + shake, 0);
            // Up on her hind legs, face to the moon.
            default ->
                tails(s, .9, 1.0 + shake, .1)
                        .hips(0, -4.6, -1)
                        .set("hips", -.75, 0, 0)
                        .set("chest", -.1, 0, 0)
                        .set("neck", .2, 0, 0)
                        .set("head", -.25 + shake, 0, 0)
                        .set("jaw", .5, 0, 0)
                        .foreFeet(
                                FORE_R.move(-1, 13, 0).pitched(.9f),
                                FORE_L.move(1, 11.5f, 0).pitched(.9f));
        };
    }

    @Override
    Stance hit() {
        Stance s = ready();
        return switch (move) {
            case LASH ->
                tails(s, 2.5, .75, .45)
                        .hips(0, -3.6, 1)
                        .set("hips", .2, 0, 0)
                        .set("chest", .1, 0, 0)
                        .set("neck", .5, 0, 0)
                        .set("head", -.5, 0, 0)
                        .set("jaw", .7, 0, 0)
                        .both("ear", -.9, .2, -.1)
                        .foreFeet(FORE_R.move(1.4f, 0, 3), FORE_L.move(-1.4f, 0, 3));
            case POUNCE ->
                tails(s, .9, .8, .3)
                        .hips(0, -4.4, 7)
                        .set("hips", .2, 0, 0)
                        .set("chest", .12, 0, 0)
                        .set("neck", .55, 0, 0)
                        .set("head", -.5, 0, 0)
                        .set("jaw", .8, 0, 0)
                        .feet(HIND_R.move(.6f, 0, 6), HIND_L.move(-.6f, 0, 6))
                        .foreFeet(FORE_R.move(1, 0, 10), FORE_L.move(-1, 0, 10));
            case WHIRL ->
                tails(s, .02, 1.25, 0)
                        .hips(0, -3.8, 0)
                        .spin(ROUND - .4)
                        .set("chest", .05, -.3, 0)
                        .set("neck", .3, -.4, 0)
                        .set("jaw", .4, 0, 0)
                        .feet(HIND_R.move(1.6f, 0, 0), HIND_L.move(-1.6f, 0, 0))
                        .foreFeet(FORE_R.move(1.6f, 0, 1), FORE_L.move(-1.6f, 0, 1));
            default ->
                tails(s, 1.25, 1.35, -.1)
                        .hips(0, -3.4, 2)
                        .set("hips", .06, 0, 0)
                        .set("neck", .45, 0, 0)
                        .set("head", -.35, 0, 0)
                        .set("jaw", 1, 0, 0)
                        .both("ear", -.8, .2, -.1)
                        .foreFeet(FORE_R.move(1.6f, 0, 2.4f), FORE_L.move(-1.6f, 0, 2.4f));
        };
    }

    @Override
    Stance after() {
        Stance s = hit();
        return switch (move) {
            case WHIRL -> s.spin(ROUND).hips(0, -3.4, 0);
            default -> s.hips(0, s.y - .7f, s.z + .5f);
        };
    }

    /** She lies down panting, the tails spread flat on the floor: the moment to strike back. */
    @Override
    Stance open(int t) {
        float pant = (float) Math.sin(t * .45);
        return tails(ready(), -.12, .8, .3)
                .spin(move == WHIRL ? ROUND : 0)
                .hips(0, -5.4 + .3 * pant, 0)
                .set("chest", .1 + .02 * pant, 0, 0)
                .set("neck", .55 + .05 * pant, .1, 0)
                .set("head", .05 - .06 * pant, .1, .1)
                .set("jaw", .4 + .15 * pant, 0, 0)
                .both("ear", -.2, .5, -.7);
    }

    // ---------------------------------------------------------------- entrance, rage, fall

    /** A long leap out of the green light, a landing on soft paws, and the fan opens. */
    @Override
    Stance entrance(int k, int t) {
        Stance landed = tails(ready(), 1.2, .5, .3)
                .hips(0, -5.6, 1)
                .set("neck", .4, 0, 0)
                .set("head", -.2, 0, 0);
        if (k < drop()) {
            float x = (k + 1f) / drop(), left = 1 - x, up = 46 * left * (1 + .6f * x), back = -60 * left;
            float air = Math.min(1, up / 10);
            Stance s = tails(ready(), .5 - .5 * x, .35, .1)
                    .hips(0, up - 1.6 - 3 * (1 - air), back)
                    .set("hips", .35 * air * (x - .3), 0, 0)
                    .set("neck", .35, 0, 0)
                    .set("head", -.25, 0, 0);
            return s.feet(
                            HIND_R.move(0, up + 3 * air, back - 5 * air).pitched(air),
                            HIND_L.move(0, up + 3 * air, back - 6 * air).pitched(air))
                    .foreFeet(
                            FORE_R.move(0, up + 2 * air, back + 6 * air), FORE_L.move(0, up + 3 * air, back + 5 * air));
        }
        return film(
                k,
                key(drop() - 1, landed),
                key(drop() + 4, landed),
                key(drop() + 10, cry(t)),
                key(ENTRANCE - 8, cry(t)),
                key(ENTRANCE, standing(t)));
    }

    /** Neck stretched, nine tails in a full fan behind the head. */
    private static Stance cry(int t) {
        double shake = .03 * Math.sin(t * 1.9);
        return tails(ready(), 1.2 + shake, 1.3, 0)
                .hips(0, -1.4, -1)
                .set("chest", -.12, 0, 0)
                .set("neck", -.12, 0, 0)
                .set("head", -.5 + shake, shake, 0)
                .set("jaw", .95, 0, 0)
                .both("ear", -.5, .2, -.2);
    }

    /** She rolls herself up under her tails until they catch fire. */
    @Override
    Stance rage(int k, Stance rest) {
        double shake = .04 * Math.sin(k * 2.6) * Math.min(1, k / 8.0);
        Stance curled = tails(ready(), 2.0 + shake, .9, .9)
                .hips(0, -6.4, 0)
                .set("chest", .15, shake, 0)
                .set("neck", .9, .3, 0)
                .set("head", .5, .3 + shake, 0)
                .both("ear", -.9, .3, -.2);
        return film(
                k,
                key(0, rest),
                key(7, curled),
                key(BURST - 2, curled),
                key(BURST + 3, cry(k)),
                key(RAGE - 8, cry(k)),
                key(RAGE, rest));
    }

    /** One tail after the other sinks; she lies down on her side as if she fell asleep. */
    @Override
    Stance fall(int k) {
        Stance reel = cry(0).set("head", -.7, .2, .2).add("hips", 0, 0, .1);
        Stance kneels = tails(ready(), .5, .9, .2)
                .hips(0, -4, 0)
                .set("hips", .24, 0, .08)
                .set("neck", .5, 0, 0)
                .set("head", .2, .1, .15)
                .foreFeet(
                        FORE_R.move(0, 1, -5).pitched(1.1f),
                        FORE_L.move(0, 1, -5).pitched(1.1f));
        Stance flat = tails(ready(), -.1, 1, .1)
                .hips(2, -13, 0)
                .set("hips", 0, .1, 1.25)
                .set("chest", 0, .1, .1)
                .set("neck", .5, .3, 0)
                .set("head", .2, 0, .3)
                .both("ear", -.3, .4, -.7)
                .feet(new Foot(16, 5, -10, .4f, .8f), new Foot(15, 3, -4, .4f, .8f))
                .foreFeet(new Foot(16, 5, 6, .4f, .8f), new Foot(15, 3, 11, .4f, .8f));
        for (int i = 0; i < TAILS; i++)
            flat.set("tail" + (i + 1), (4 - i) * .16, .12 * (i - 4), 0).set("tip" + (i + 1), .1, 0, 0);
        return film(k, key(0, ready()), key(4, reel), key(11, kneels), key(14, kneels), key(FALL, flat));
    }

    @Override
    void loose(Stance s) {
        stride(.12);
        spring();
        s.add("neck", -jolt * 1.2, twist * .6, 0)
                .add("head", -jolt, twist, twist * .4)
                .add("ear_r", -jolt * 3, 0, 0)
                .add("ear_l", -jolt * 3, 0, 0);
        s.z -= jolt * 4.5f;
        if (died >= 0) return;
        float side = drag.pull(turning * 6, .12f, .85f);
        float down = lift.pull((float) (-pace * 2.4) - jolt * 2, .12f, .85f);
        boolean striking = move >= 0 && now > impact - 6 && now < impact + 6;
        double wave = striking ? .25 : 1;
        for (int i = 0; i < TAILS; i++) {
            double beat = now * .085 - i * .62;
            s.add("tail" + (i + 1), down + .07 * wave * Math.sin(beat), side + .05 * wave * Math.cos(beat * .7), 0)
                    .add(
                            "tip" + (i + 1),
                            .16 * wave * Math.sin(beat - 1),
                            side * .7 + .10 * wave * Math.cos(beat * .7 - 1),
                            0);
        }
    }
}
