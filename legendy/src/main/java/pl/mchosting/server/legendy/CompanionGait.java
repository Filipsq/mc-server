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
 * How a companion that follows its owner moves its body (Fiq 2026-12-21: "postacie, które chodzą, nie używają nóg,
 * tylko się ślizgają"). The ultimate companions have a full skeleton ({@link Bones}); for the others the generator cuts the moving parts of every companion's skeleton (Codex,
 * resourcepack/v2/skeleton.py: legs, arms with what they hold, wings, fins, tails, the head) out as models of their
 * own and writes their joints to {@code pomocnicy/chod.txt}; here they turn around those joints: legs and arms swing
 * while the companion walks, wings beat, tails sway, the head nods. The round little spirits hop and bodies without
 * legs sway while they glide. Pure math.
 *
 * <p>An item display draws its item turned half a circle around y, so a joint at model (x, y, z) sits at (-x, y, -z)
 * of the display and turns around x and z go the other way, as in {@link Posture}.
 */
final class CompanionGait {
    enum Kind {
        WALK,
        HOP,
        GLIDE,
        FLY
    }

    enum Part {
        LEG,
        ARM,
        WING,
        FIN,
        TAIL,
        HEAD,
        /** Anything else of a full skeleton: a mill on a whale's back, a belt of planets. */
        BODY
    }

    /**
     * A companion's moving parts: what each is, its joint {x, y, z} in blocks at scale 1 and its side (1 or -1: which
     * beat a leg steps on, which way a wing or a tail turns). {@code bones} is the skeleton that moves them, or null
     * when every part hangs on the body and moves by its kind.
     */
    record Rig(Kind kind, Part[] parts, float[][] joints, int[] sides, Bones bones) {
        int size() {
            return parts.length;
        }
    }

    /** How far a leg swings at full walking speed (radians), how high a hop is and how far a glider leans. */
    static final float SWING = .62f, HOP = .28f, SWAY = .16f;

    /** How far arms swing, wings beat (in the air and folded on the ground), fins and tails sway, the head nods. */
    static final float ARM = .3f, BEAT = .5f, FOLDED = .14f, FIN = .3f, TAIL = .32f, NOD = .07f;

    private static final Map<Integer, Rig> RIGS = new HashMap<>();

    static {
        try (InputStream in = CompanionGait.class.getResourceAsStream("/pomocnicy/chod.txt")) {
            if (in != null) read(new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        for (Bones bones : Bones.read("/pomocnicy/kosci.txt")) RIGS.put(key(bones.id, bones.form), bones.rig());
    }

    private static void read(BufferedReader lines) throws IOException {
        for (String line = lines.readLine(); line != null; line = lines.readLine()) {
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] f = line.trim().split("\\s+");
            Kind kind = Kind.valueOf(f[2].toUpperCase(java.util.Locale.ROOT));
            int count = (f.length - 3) / 5;
            Part[] parts = new Part[count];
            float[][] joints = new float[count][3];
            int[] sides = new int[count];
            for (int i = 0; i < count; i++) {
                parts[i] = Part.valueOf(f[3 + 5 * i].toUpperCase(java.util.Locale.ROOT));
                for (int axis = 0; axis < 3; axis++) joints[i][axis] = Float.parseFloat(f[4 + 5 * i + axis]);
                sides[i] = Integer.parseInt(f[7 + 5 * i]);
            }
            RIGS.put(key(Integer.parseInt(f[0]), Integer.parseInt(f[1])), new Rig(kind, parts, joints, sides, null));
        }
    }

    private static int key(int hero, int stage) {
        return hero * 3 + stage;
    }

    /** The form of a companion with {@code stars} stars: 0, 1 or 2 (two stars each). */
    static int stage(int stars) {
        return Math.clamp(stars / 2, 0, 2);
    }

    /** The form whose models a companion walks in: an ultimate one hatches in the second, so it has no first. */
    private static int form(int hero, int stars) {
        return Math.max(hero >= Roster.ULTIMATE ? 1 : 0, stage(stars));
    }

    /** The companion's rig, or null when the pack's data is missing. */
    static Rig of(int hero, int stars) {
        return RIGS.get(key(hero, form(hero, stars)));
    }

    /** Item model of the body or of part {@code part} of a companion ({@code part} -1: the body). */
    static String model(int hero, int stars, int part) {
        int stage = form(hero, stars);
        return "legendy/split/h" + hero + (stage > 0 ? "_s" + 2 * stage : "") + (part < 0 ? "_body" : "_p" + part);
    }

    /** The size the cut models are made for: that of the form's first star. */
    static float size(int hero, int stars) {
        return 1.3f + 0.18f * 2 * form(hero, stars);
    }

    /**
     * The body's transformation on step {@code step} (steps alternate while the companion moves): {@code base} is its
     * usual one (size, or the puffed-up cast pose), {@code motion} 0 standing .. 1 walking.
     */
    static Matrix4f body(Rig rig, Matrix4f base, int step, float motion) {
        float beat = (step & 1) == 0 ? 1 : -1;
        return switch (rig.kind) {
            case WALK, FLY -> new Matrix4f(base);
            case HOP ->
                new Matrix4f()
                        .translate(0, beat > 0 ? HOP * motion : 0, 0)
                        .mul(base)
                        .scale(1 - .08f * motion * beat, 1 + .12f * motion * beat, 1 - .08f * motion * beat);
            case GLIDE -> new Matrix4f(base).rotateZ(SWAY * motion * beat).rotateX(-.1f * motion);
        };
    }

    /**
     * Part {@code part}'s transformation: the body's, then the part turned around its joint. Legs and arms swing
     * with the walk, wings keep beating in the air. Ground rigs rest when stopped.
     */
    static Matrix4f part(Rig rig, Matrix4f body, int part, int step, float motion) {
        // A step is a frame of the game: a quarter of a second, half a stride.
        if (rig.bones != null) return new Matrix4f(body).mul(rig.bones.pose(step * .25, step * .5, motion)[part]);
        // Return to the neutral skeleton in a single interpolation. Only airborne rigs animate at rest.
        if (motion == 0 && rig.kind != Kind.FLY) return new Matrix4f(body);
        float[] j = rig.joints[part];
        float beat = (step & 1) == 0 ? 1 : -1;
        int side = rig.sides[part];
        Matrix4f m = new Matrix4f(body).translate(-j[0], j[1], -j[2]);
        switch (rig.parts[part]) {
            case LEG -> m.rotateX(SWING * motion * beat * side);
            case ARM -> m.rotateX(ARM * motion * beat * side);
            case WING -> m.rotateZ((rig.kind == Kind.FLY ? BEAT : FOLDED * (.4f + motion)) * beat * side);
            case FIN -> m.rotateY(FIN * (.4f + .6f * motion) * beat * side);
            case TAIL -> m.rotateY(TAIL * (.35f + .65f * motion) * beat * side);
            case HEAD -> m.rotateX(NOD * motion * beat);
            case BODY -> {}
        }
        return m.translate(j[0], -j[1], j[2]);
    }

    private CompanionGait() {}
}
