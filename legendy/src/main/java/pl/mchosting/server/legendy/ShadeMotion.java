package pl.mchosting.server.legendy;

import java.util.List;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;

/**
 * Nox, the Shadow Jumper: he drifts low over the floor, the smoke he stands on trailing behind, and is fast where the
 * others are strong. Two daggers cross in front of him, whirl around him or come down with him from above. In his
 * second phase the other two masks hang beside his own.
 *
 * <p>The daggers keep their aim ({@link Stance#free}): 0 points straight ahead, 1.5 down.
 */
final class ShadeMotion extends BossMotion {
    private static final int CROSS = 0, WHIRL = 1, DIVE = 2;

    private static final List<String> LATE = List.of("head", "fore_r", "fore_l");
    private static final float ROUND = (float) (2 * Math.PI);

    private final Sway cloak = new Sway(), hem = new Sway(), side = new Sway();
    /** How far the masks have come out from under the hood. */
    private float faces;

    ShadeMotion(Rig rig, int now, boolean entrance) {
        super(rig, now, entrance);
    }

    @Override
    int swing(int move) {
        return switch (move) {
            case CROSS -> 3;
            case WHIRL -> 8;
            default -> 4;
        };
    }

    @Override
    float stride() {
        return 16;
    }

    @Override
    float stands() {
        return .6f;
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
        return new Point("dagger_r", new Vector3f(0, 0, 12));
    }

    @Override
    List<Cue> cues() {
        List<Cue> out = super.cues();
        out.remove(Cue.STEP);
        return out;
    }

    private static Stance ready() {
        return arms(Stance.floating().free("dagger_r").free("dagger_l").hips(0, 4, 0), .25, .45, -1.25, .15, .35)
                .set("chest", .14, 0, 0)
                .set("head", -.08, 0, 0)
                .set("tail1", .2, 0, 0)
                .set("tail2", .25, 0, 0)
                .set("tail3", .3, 0, 0);
    }

    /**
     * Both arms and their daggers.
     *
     * @param aim how far the points hang down, {@code cross} how far they are turned inwards
     */
    private static Stance arms(Stance s, double pitch, double wide, double elbow, double aim, double cross) {
        return s.both("arm", pitch, 0, wide).both("fore", elbow, 0, -wide * .3).both("dagger", aim, -cross, 0);
    }

    @Override
    Stance standing(int t) {
        Stance s = ready();
        float breath = (float) Math.sin(t * .1), slow = (float) Math.sin(t * .043);
        s.y += .9f * breath;
        s.x += .8f * slow;
        s.add("chest", .02 * breath, 0, -.03 * slow)
                .add("head", 0, look * .9 + .12 * slow, .06 * slow)
                .add("arm_r", .05 * breath, 0, .03 * slow)
                .add("arm_l", .05 * Math.sin(t * .1 + .9), 0, .03 * slow)
                .add("dagger_r", .06 * Math.sin(t * .1 - 1), 0, 0)
                .add("dagger_l", .06 * Math.sin(t * .1 - .2), 0, 0);
        return s;
    }

    // ---------------------------------------------------------------- attacks

    @Override
    Stance gather() {
        Stance s = ready();
        return switch (move) {
            case CROSS -> arms(s, -.6, .7, -1.0, -.6, 0).hips(0, 3, -3).set("chest", .05, 0, 0);
            case WHIRL -> arms(s, -.3, .3, -1.2, 0, .9).hips(0, 3, 0).set("chest", .15, .4, 0);
            case DIVE -> arms(s, .1, .6, -.8, .4, 0).hips(0, 2, 0).set("chest", .3, 0, 0);
            default ->
                arms(s, -.8, .1, -1.5, -.8, .5)
                        .hips(0, 5, 0)
                        .set("chest", .2, 0, 0)
                        .set("head", .3, 0, 0);
        };
    }

    @Override
    Stance high(int t) {
        Stance s = ready();
        double shake = .015 * Math.sin(t * 2.5);
        switch (move) {
            // Leaned back, both blades behind the shoulders.
            case CROSS ->
                arms(s, -2.4 + shake, .75, -1.1, -2.2, -.3)
                        .hips(0, 4.4, -6)
                        .set("hips", -.12, 0, 0)
                        .set("chest", -.25, 0, 0)
                        .set("head", .3, 0, 0);
            case WHIRL ->
                arms(s, -.2, .8, -.9 + shake, 0, -1.1).hips(0, 2.4, 0).spin(-1).set("chest", .22, .5, 0);
            default -> {
                // Straight up out of reach, the points turned to the floor.
                float up = soft((t - (impact - 18)) / 10f);
                double wide = move == DIVE ? .5 : 1.5;
                arms(s, -2.5 + (move == DIVE ? 0 : .5), wide, -.5 + shake, 1.4, 0)
                        .hips(0, 4 + (move == DIVE ? 22 : 13) * up, 0)
                        .set("chest", -.1, 0, 0)
                        .set("head", .45, 0, 0)
                        .set("tail1", .1, 0, 0)
                        .set("tail2", .1, 0, 0)
                        .set("tail3", .1, 0, 0);
            }
        }
        return s;
    }

    @Override
    Stance hit() {
        Stance s = ready();
        return switch (move) {
            case CROSS ->
                arms(s, -1.0, -.45, -.25, .5, .75)
                        .hips(0, 1.4, 9)
                        .set("hips", .2, 0, 0)
                        .set("chest", .35, 0, 0)
                        .set("head", -.35, 0, 0)
                        .set("tail1", .4, 0, 0)
                        .set("tail2", .45, 0, 0);
            case WHIRL ->
                arms(s, -.15, 1.35, -.15, .05, -1.5)
                        .hips(0, 1.6, 0)
                        .spin(2 * ROUND - .5)
                        .set("chest", .2, -.3, 0);
            case DIVE ->
                arms(s, -1.35, .1, -.15, 1.45, 0)
                        .hips(0, -3.4, 1)
                        .set("hips", .45, 0, 0)
                        .set("chest", .5, 0, 0)
                        .set("head", -.5, 0, 0)
                        .set("tail1", .5, 0, 0)
                        .set("tail2", .4, 0, 0)
                        .set("tail3", .3, 0, 0);
            default ->
                arms(s, -.5, 1.3, -.2, .9, -.8)
                        .hips(0, 1, 0)
                        .set("chest", -.1, 0, 0)
                        .set("head", -.25, 0, 0)
                        .set("tail1", .5, 0, 0)
                        .set("tail2", .6, 0, 0)
                        .set("tail3", .3, 0, 0);
        };
    }

    @Override
    Stance after() {
        Stance s = hit();
        return switch (move) {
            case CROSS -> s.hips(0, 1.2, 11).both("arm", -.7, 0, .2);
            case WHIRL -> s.spin(2 * ROUND);
            default -> s.hips(0, s.y - .5f, s.z);
        };
    }

    /** He hangs bent over his blades, almost on the floor: the moment to strike back. */
    @Override
    Stance open(int t) {
        float pant = (float) Math.sin(t * .42);
        return arms(ready(), -.5, .2, -.35, 1.2, .1)
                .spin(move == WHIRL ? 2 * ROUND : 0)
                .hips(0, -.6 + .5 * pant, 0)
                .set("hips", .12, 0, 0)
                .set("chest", .42 + .05 * pant, 0, .06)
                .set("head", .3 - .06 * pant, .1, .12)
                .set("tail1", .5, 0, 0)
                .set("tail2", .6, 0, 0)
                .set("tail3", .4, 0, 0);
    }

    // ---------------------------------------------------------------- entrance, rage, fall

    /** He winds himself out of his own shadow. */
    @Override
    Stance entrance(int k, int t) {
        Stance below = arms(ready(), -.6, -.3, -1.8, -.9, .6).hips(0, -38, 0).set("head", .4, 0, 0);
        Stance over = arms(ready(), -.6, -.2, -1.8, -.9, .6).hips(0, 8, 0).set("head", .3, 0, 0);
        if (k < drop()) {
            float x = soft((k + 1f) / drop());
            return below.towards(over, x).spin(ROUND * 2 * (x - 1));
        }
        return film(
                k,
                key(drop() - 1, over),
                key(drop() + 4, ready().hips(0, 2.6, 0)),
                key(drop() + 9, dare(t)),
                key(ENTRANCE - 7, dare(t)),
                key(ENTRANCE, standing(t)));
    }

    /** Arms and cloak wide, blades out. */
    private static Stance dare(int t) {
        double shake = .03 * Math.sin(t * 1.9);
        return arms(ready(), -.2, 1.35 + shake, -.5, -.3, -.7)
                .hips(0, 6, 0)
                .set("chest", -.2, 0, 0)
                .set("head", -.3 + shake, shake, 0);
    }

    /** Hands before his face, he shudders; when they come away there are three of him in one. */
    @Override
    Stance rage(int k, Stance rest) {
        double shake = .05 * Math.sin(k * 2.8) * Math.min(1, k / 8.0);
        Stance hides = arms(ready(), -1.1, -.2, -1.9, -1.2, .4)
                .hips(0, 1.4, 0)
                .set("chest", .45, shake, 0)
                .set("head", .5, -shake * 2, shake)
                .set("tail1", .5, 0, 0)
                .set("tail2", .6, 0, 0);
        return film(
                k,
                key(0, rest),
                key(7, hides),
                key(BURST - 2, hides),
                key(BURST + 3, dare(k)),
                key(RAGE - 8, dare(k)),
                key(RAGE, rest));
    }

    /** The smoke gives way under him; the coat settles on the floor over nothing. */
    @Override
    Stance fall(int k) {
        Stance reel = arms(dare(0), .3, 1.2, -.3, .5, -.5)
                .hips(0, 4, -3)
                .set("chest", -.4, .3, .1)
                .set("head", -.4, .3, .2);
        Stance sinks = arms(ready(), -.2, .3, -.3, 1.3, 0)
                .hips(0, -5, 0)
                .set("chest", .4, 0, .1)
                .set("head", .5, 0, .15)
                .shift("tail1", 0, 3, 0)
                .shift("tail2", 0, 4, 0)
                .shift("tail3", 0, 4, 0);
        Stance flat = arms(ready(), -2.4, .5, -.2, .1, -.2)
                .hips(0, -11.4, -5)
                .set("hips", 1.25, 0, .05)
                .set("chest", .15, 0, 0)
                .set("head", -.2, .5, .1)
                .shift("tail1", 0, 3, 0)
                .shift("tail2", 0, 4, 0)
                .shift("tail3", 0, 4, 0);
        return film(k, key(0, ready()), key(4, reel), key(12, sinks), key(14, sinks), key(FALL, flat));
    }

    @Override
    void loose(Stance s) {
        stride(.1);
        spring();
        s.add("chest", -jolt * 1.3, twist, 0).add("head", -jolt, twist * .6, 0);
        s.z -= jolt * 7;

        faces += ((awake && died < 0 ? 1 : 0) - faces) * .12f;
        double drift = .7 * Math.sin(now * .08);
        s.both("mask", 0, .55 * faces, 0).shiftBoth("mask", 5.4 * faces, (1.6 + drift) * faces, 1.5 * faces);

        // Everything loose trails behind the way he goes, the lower the more.
        float ahead = (float) pace;
        s.add("hips", ahead * 2, 0, 0);
        float bow = s.angles("chest")[0] + s.angles("hips")[0];
        float back = cloak.pull(ahead * 7 - Math.clamp(bow, -.3f, 1.2f) * .7f + .12f, .1f, .82f);
        float low = hem.pull(back * .5f + ahead * 3, .12f, .82f), roll = side.pull(-turning * 5, .1f, .85f);
        back = died >= 0 ? Math.max(back * .3f, 0) : Math.clamp(back, -.1f - Math.max(0, bow), .75f);
        double flutter = Math.sin(now * .15);
        s.set("cape", back, 0, roll)
                .set("cape2", low + .08 * flutter, 0, roll)
                .both("cloak", back * .8 + .03 * flutter, 0, .3)
                .set("tatter_r", low + .1 * Math.sin(now * .15 - 1), 0, .1 + roll)
                .set("tatter_l", low + .1 * Math.sin(now * .15 - 2), 0, -.1 + roll)
                .add("tail1", ahead * 3, 0, .06 * Math.sin(now * .11) + roll)
                .add("tail2", ahead * 3, 0, .12 * Math.sin(now * .11 - .9) + roll)
                .add("tail3", ahead * 3, 0, .18 * Math.sin(now * .11 - 1.8) + roll);
    }
}
