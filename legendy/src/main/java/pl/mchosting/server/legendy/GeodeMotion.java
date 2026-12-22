package pl.mchosting.server.legendy;

import java.util.List;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;

/**
 * The Geode Guardian: nothing holds its stones together but the crystal in the middle, so it can throw its fists and
 * call them back, send its shards out in a ring and fall to pieces in the end. It hovers and leans to where it goes.
 */
final class GeodeMotion extends BossMotion {
    private static final int CLAP = 0, FISTS = 1, RESONANCE = 2;
    private static final int SHARDS = 6;

    private static final List<String> LATE = List.of("waist", "root", "head", "fore_r", "fore_l", "fist_r", "fist_l");

    private final Sway lean = new Sway(), tilt = new Sway();
    private float orbit, orbitSpeed = .03f, heart;

    GeodeMotion(Rig rig, int now, boolean entrance) {
        super(rig, now, entrance);
    }

    @Override
    int swing(int move) {
        return move == FISTS ? 3 : 4;
    }

    @Override
    float stride() {
        return 14;
    }

    @Override
    float stands() {
        return .6f;
    }

    @Override
    int drop() {
        return 16;
    }

    @Override
    List<String> late() {
        return LATE;
    }

    @Override
    Point edge() {
        return move == RESONANCE ? null : new Point("fist_r", new Vector3f(0, -4, 2));
    }

    @Override
    List<Cue> cues() {
        List<Cue> out = super.cues();
        out.remove(Cue.STEP);
        return out;
    }

    private static Stance ready() {
        return arms(Stance.floating().hips(0, 5, 0), -.15, .12, -.5).both("finger", .25, 0, 0);
    }

    private static Stance arms(Stance s, double pitch, double wide, double elbow) {
        return s.both("arm", pitch, 0, wide).both("fore", elbow, 0, -wide * .4).both("fist", -elbow * .4, 0, 0);
    }

    /** The ring of shards, moved outwards and up. */
    private static Stance shards(Stance s, double out, double up) {
        for (int i = 0; i < SHARDS; i++) {
            double a = i * Math.PI / 3;
            s.shift("shard" + (i + 1), out * Math.sin(a), up, out * Math.cos(a));
        }
        return s;
    }

    @Override
    Stance standing(int t) {
        Stance s = ready();
        float breath = (float) Math.sin(t * .07);
        s.y += 1.1f * breath;
        // Every stone floats by itself, so each of them rises a little later than the one before.
        s.add("head", 0, look * .8, 0)
                .add("hips", 0, look * .2, .02 * Math.sin(t * .035))
                .shift("head", 0, .5 * Math.sin(t * .07 - .8), 0)
                .shift("waist", 0, .5 * Math.sin(t * .07 - .7), 0)
                .shift("root", 0, .5 * Math.sin(t * .07 - 1.4), 0)
                .shift("arm_r", 0, .5 * Math.sin(t * .07 - .5), 0)
                .shift("arm_l", 0, .5 * Math.sin(t * .07 - .9), 0)
                .shift("fist_r", 0, .7 * Math.sin(t * .07 - 1.3), 0)
                .shift("fist_l", 0, .7 * Math.sin(t * .07 - 1.7), 0);
        return shards(s, 0, .8 * breath);
    }

    // ---------------------------------------------------------------- attacks

    @Override
    Stance gather() {
        Stance s = ready();
        return switch (move) {
            case CLAP -> arms(s, -1.3, .3, -.4).hips(0, 6, -1);
            case FISTS -> arms(s, .3, .4, -1.2).hips(0, 4.5, -1.5);
            case RESONANCE -> shards(arms(s, -.7, -.1, -1.3), -3, 0).hips(0, 4, 0);
            default -> shards(arms(s, -1.8, .4, -.3), -2, 5).hips(0, 8, 0);
        };
    }

    @Override
    Stance high(int t) {
        Stance s = ready();
        double shake = .02 * Math.sin(t * 2.4);
        return switch (move) {
            case CLAP ->
                arms(s, -2.7 + shake, .35, -.2)
                        .hips(0, 9, -3)
                        .set("hips", -.22, 0, 0)
                        .set("head", .2, 0, 0)
                        .shiftBoth("fist", 0, -2, 0)
                        .both("finger", -.3, 0, 0);
            // The fists are drawn far back and closed.
            case FISTS ->
                arms(s, .75 + shake, .35, -1.9)
                        .hips(0, 4.6, -4)
                        .set("hips", -.08, 0, 0)
                        .set("head", .1, 0, 0)
                        .shiftBoth("arm", 1, 0, -2)
                        .both("fist", -.4, 0, 0)
                        .both("finger", .5, 0, 0);
            case RESONANCE ->
                shards(arms(s, -.85, -.35, -1.6), -7 + 20 * shake, 0)
                        .hips(0, 4, 0)
                        .set("hips", .18, 0, 0)
                        .set("head", .3, 0, shake);
            default ->
                shards(arms(s, -2.85 + shake, .5, -.1), -6, 22)
                        .hips(0, 13, 0)
                        .set("hips", -.14, 0, 0)
                        .set("head", -.3, 0, 0)
                        .both("finger", -.4, 0, 0);
        };
    }

    @Override
    Stance hit() {
        Stance s = ready();
        return switch (move) {
            case CLAP ->
                arms(s, -1.0, -.12, -.1)
                        .hips(0, 2.5, 3)
                        .set("hips", .32, 0, 0)
                        .set("head", -.25, 0, 0)
                        .set("jaw", .5, 0, 0)
                        .shiftBoth("fist", -2, -2.5, 0)
                        .both("finger", .5, 0, 0);
            // They leave the arms and fly at the prey.
            case FISTS ->
                arms(s, -1.72, -.05, -.05)
                        .hips(0, 4, 3)
                        .set("hips", .16, 0, 0)
                        .set("head", -.15, 0, 0)
                        .both("fist", 0, 0, 0)
                        .shiftBoth("fore", 0, -4, 0)
                        .shiftBoth("fist", 0, -15, 0)
                        .both("finger", .6, 0, 0);
            case RESONANCE ->
                shards(arms(s, -.3, 1.2, -.3), 15, -3)
                        .hips(0, 5.5, 0)
                        .set("hips", -.16, 0, 0)
                        .set("head", -.25, 0, 0)
                        .set("jaw", .8, 0, 0)
                        .shiftBoth("arm", 2.5, 0, 0)
                        .shift("heart", 0, 0, 3)
                        .both("finger", -.6, 0, 0);
            default ->
                shards(arms(s, -.55, .55, -.1), 11, -14)
                        .hips(0, 2.4, 0)
                        .set("hips", .2, 0, 0)
                        .set("head", -.1, 0, 0)
                        .set("jaw", .6, 0, 0)
                        .shiftBoth("fist", 1, -2, 0)
                        .both("finger", .3, 0, 0);
        };
    }

    @Override
    Stance after() {
        Stance s = hit();
        return switch (move) {
            case FISTS -> s.shiftBoth("fist", 0, -17, 0);
            case RESONANCE -> shards(s, 18, -3);
            default -> s.hips(0, s.y - .4f, s.z).add("hips", .04, 0, 0);
        };
    }

    /** The heart flickers and the stones hang low: the moment to strike back. */
    @Override
    Stance open(int t) {
        float pant = (float) Math.sin(t * .38);
        return shards(arms(ready(), -.25, .25, -.1), -2, -9 + pant)
                .hips(0, 1.6 + .5 * pant, 0)
                .set("hips", .22, 0, .05 * pant)
                .set("head", .35, 0, .1)
                .shift("head", 0, -1, .6)
                .shift("waist", 0, 1.6, 0)
                .shift("root", 0, 2, 0)
                .shift("arm_r", 0, -1.6, 0)
                .shift("arm_l", 0, -1.2, 0);
    }

    // ---------------------------------------------------------------- entrance, rage, fall

    /** Rocks lie about, then rise one after the other and find their place. */
    @Override
    Stance entrance(int k, int t) {
        Stance heap = heap();
        Stance s = heap.towards(ready().hips(0, 6, 0), soft(k / (float) drop()));
        if (k < drop()) {
            // The stones farther out arrive later.
            for (String bone : List.of("fist_r", "fist_l", "head", "fore_r", "fore_l"))
                s.take(bone, heap.towards(ready(), soft((k - 5) / (drop() - 5f))));
            return s;
        }
        return film(
                k,
                key(drop() - 1, ready().hips(0, 6, 0)),
                key(drop() + 4, ready().hips(0, 3.4, 0)),
                key(drop() + 9, wake(t)),
                key(ENTRANCE - 7, wake(t)),
                key(ENTRANCE, standing(t)));
    }

    /** All its stones on the floor around the chest. */
    private static Stance heap() {
        Stance s = shards(ready(), 4, -4)
                .hips(0, -11.6, 0)
                .set("hips", -.12, .2, .1)
                .shift("waist", 6, 2.6, -13)
                .set("waist", .3, .8, .2)
                .shift("root", 7, 7.5, 6)
                .set("root", 1.5, .4, 0)
                .shift("head", -4, -13.5, 12)
                .set("head", .3, .5, .3)
                .set("jaw", .3, 0, 0)
                .both("arm", .1, .2, .4)
                .shift("arm_r", 5, -7.8, -3)
                .shift("arm_l", -6, -8, 4)
                .both("fore", 1.4, .4, 0)
                .shift("fore_r", 5, 7.5, 9)
                .shift("fore_l", -4, 7, 8)
                .both("fist", -1.2, .3, 0)
                .shift("fist_r", -3, 4.4, 1)
                .shift("fist_l", 3, 4.6, -3);
        for (int i = 0; i < SHARDS; i++) s.set("shard" + (i + 1), 1.4, i, 0);
        return s;
    }

    /** Arms wide, everything apart by a hand, humming. */
    private static Stance wake(int t) {
        double shake = .03 * Math.sin(t * 2.1);
        return shards(arms(ready(), -.5, 1.0 + shake, -.7), 5, 2)
                .hips(0, 8, 0)
                .set("hips", -.14, 0, shake)
                .set("head", -.25, shake * 2, 0)
                .set("jaw", .8, 0, 0)
                .shift("head", 0, 2, 0)
                .shift("waist", 0, -1.4, 0)
                .shift("root", 0, -1.4, 0)
                .shiftBoth("arm", 2.4, 1, 0)
                .both("finger", -.5, 0, 0);
    }

    /** The void pulls every stone in until they grind, then lets go. */
    @Override
    Stance rage(int k, Stance rest) {
        double shake = .06 * Math.sin(k * 2.7) * Math.min(1, k / 8.0);
        Stance shut = shards(arms(ready(), -.7, -.3, -1.5), -8, 0)
                .hips(0, 3, 0)
                .set("hips", .2, shake, shake)
                .set("head", .4, -shake, shake)
                .shift("head", 0, -2, 0)
                .shift("waist", 0, 2, 0)
                .shift("root", 0, 2, 0)
                .shiftBoth("arm", -2, -1, 1);
        return film(
                k,
                key(0, rest),
                key(7, shut),
                key(BURST - 2, shut),
                key(BURST + 3, wake(k)),
                key(RAGE - 8, wake(k)),
                key(RAGE, rest));
    }

    /** The heart goes out and nothing holds the stones any more. */
    @Override
    Stance fall(int k) {
        Stance jerk = wake(0).set("head", -.5, .3, .2);
        if (k < 8) return film(k, key(0, ready()), key(4, jerk), key(8, jerk));
        float f = Math.min(1, (k - 8f) / (FALL - 8));
        return jerk.towards(heap(), f * f);
    }

    @Override
    void loose(Stance s) {
        stride(.1);
        spring();
        s.add("hips", -jolt * .8, twist * .7, 0).add("head", -jolt * .6, twist, 0);
        s.z -= jolt * 6;
        // The stones jump apart when it is hit.
        for (String side : new String[] {"_r", "_l"}) {
            float[] at = s.angles("arm" + side).clone();
            s.shift("arm" + side, at[3] + (side.equals("_r") ? 9 : -9) * Math.max(0, jolt), at[4], at[5]);
        }
        if (died < 0) {
            float ahead = lean.pull((float) (pace * 2.2), .08f, .84f), side = tilt.pull(-turning * 2, .1f, .84f);
            s.add("hips", ahead, 0, side)
                    .add("waist", ahead * .8, 0, side)
                    .add("root", ahead, 0, side)
                    .add("arm_r", ahead * .8, 0, 0)
                    .add("arm_l", ahead * .8, 0, 0);
        }
        float want = died >= 0 ? 0 : raging() || move >= 0 && now <= impact ? .2f : awake ? .07f : .035f;
        orbitSpeed += (want - orbitSpeed) * .1f;
        orbit += orbitSpeed;
        heart += died >= 0 ? 0 : .06f + orbitSpeed;
        s.add("orbit", 0, orbit, 0).add("heart", 0, heart, 0);
    }
}
