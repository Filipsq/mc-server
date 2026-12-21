package pl.mchosting.server.legendy;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import org.joml.Matrix4f;

/**
 * How a companion that follows its owner on foot moves its body (Fiq 2026-12-21: "postacie, które chodzą, nie
 * używają nóg, tylko się ślizgają"). Companions with legs get them as separate models that swing around their hips,
 * the round little spirits hop and the rest (robed spirits, fish, insects) sway while they glide. Pure math: the
 * joints come from {@code pomocnicy/chod.txt}, written by the model generator (resourcepack/v2/build.py).
 *
 * <p>An item display draws its item turned half a circle around y, so a joint at model (x, y, z) sits at (-x, y, -z)
 * of the display, as in {@link Posture}.
 */
final class CompanionGait {
    enum Kind {
        LEGS,
        HOP,
        GLIDE
    }

    /** Joints {x, y, z} of the legs in blocks at scale 1 and the side (1 or -1) each leg steps on. */
    record Rig(Kind kind, float[][] joints, int[] sides) {
        int legs() {
            return joints.length;
        }
    }

    /** How far a leg swings at full walking speed (radians), how high a hop is and how far a glider leans. */
    static final float SWING = .62f, HOP = .28f, SWAY = .16f;

    private static final Map<Integer, Rig> RIGS = new HashMap<>();

    static {
        try (InputStream in = CompanionGait.class.getResourceAsStream("/pomocnicy/chod.txt")) {
            if (in != null) read(new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void read(BufferedReader lines) throws IOException {
        for (String line = lines.readLine(); line != null; line = lines.readLine()) {
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] f = line.trim().split("\\s+");
            Kind kind = Kind.valueOf(f[2].toUpperCase(java.util.Locale.ROOT));
            int legs = (f.length - 3) / 4;
            float[][] joints = new float[legs][3];
            int[] sides = new int[legs];
            for (int i = 0; i < legs; i++) {
                for (int axis = 0; axis < 3; axis++) joints[i][axis] = Float.parseFloat(f[3 + 4 * i + axis]);
                sides[i] = Integer.parseInt(f[6 + 4 * i]);
            }
            RIGS.put(key(Integer.parseInt(f[0]), Integer.parseInt(f[1])), new Rig(kind, joints, sides));
        }
    }

    private static int key(int hero, int stage) {
        return hero * 3 + stage;
    }

    /** The form of a companion with {@code stars} stars: 0, 1 or 2 (two stars each). */
    static int stage(int stars) {
        return Math.clamp(stars / 2, 0, 2);
    }

    /** The rig of a companion that walks, or null for flyers (and when the pack's data is missing). */
    static Rig of(int hero, int stars) {
        return RIGS.get(key(hero, stage(stars)));
    }

    /** Item model of the body or of leg {@code leg} of a companion with legs ({@code leg} -1: the body). */
    static String model(int hero, int stars, int leg) {
        int stage = stage(stars);
        return "legendy/split/h" + hero + (stage > 0 ? "_s" + 2 * stage : "") + (leg < 0 ? "_body" : "_leg" + leg);
    }

    /** The size the cut models are made for: that of the form's first star. */
    static float size(int stars) {
        return 1.3f + 0.18f * 2 * stage(stars);
    }

    /**
     * The body's transformation on step {@code step} (steps alternate while the companion moves): {@code base} is its
     * usual one (size, or the puffed-up cast pose), {@code motion} 0 standing .. 1 walking.
     */
    static Matrix4f body(Rig rig, Matrix4f base, int step, float motion) {
        float beat = (step & 1) == 0 ? 1 : -1;
        return switch (rig.kind) {
            case LEGS -> new Matrix4f(base);
            case HOP ->
                new Matrix4f()
                        .translate(0, beat > 0 ? HOP * motion : 0, 0)
                        .mul(base)
                        .scale(1 - .08f * motion * beat, 1 + .12f * motion * beat, 1 - .08f * motion * beat);
            case GLIDE -> new Matrix4f(base).rotateZ(SWAY * motion * beat).rotateX(-.1f * motion);
        };
    }

    /** Leg {@code leg}'s transformation: the body's, then the leg turned around its hip. */
    static Matrix4f leg(Rig rig, Matrix4f body, int leg, int step, float motion) {
        float[] j = rig.joints[leg];
        float beat = (step & 1) == 0 ? 1 : -1;
        return new Matrix4f(body)
                .translate(-j[0], j[1], -j[2])
                .rotateX(SWING * motion * beat * rig.sides[leg])
                .translate(j[0], -j[1], j[2]);
    }

    private CompanionGait() {}
}
