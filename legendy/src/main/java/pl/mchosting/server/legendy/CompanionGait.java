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
 * by the ground the companion covers, wings beat, tails sway, the head nods. The round little spirits hop and bodies without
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
     * Where a companion is in its walk.
     *
     * @param strides whole strides its legs have made: they go by the ground it covers, so its feet do not slide
     * @param beat beats of wings and tail, for those that move them all the time
     * @param motion 0 standing .. 1 walking
     * @param run how fast it goes, 0 to 1: the faster, the longer the strides
     * @param lean how far it leans into a turn, in radians to its right
     * @param glance degrees its head is turned to the right
     */
    record Moment(double strides, double beat, float motion, float run, float lean, float glance) {
        static final Moment REST = new Moment(0, 0, 0, 0, 0, 0);
    }

    /** How far the legs swing at a walk and how much further at a run (radians). */
    private static float swing(float run) {
        return SWING * (.75f + .75f * run);
    }

    /** How long its legs are in the game, in blocks; 0 for one without. {@code foot} is where its feet are. */
    static float legs(Rig rig, float size, float foot) {
        float hip = Float.MAX_VALUE;
        for (int i = 0; i < rig.parts.length; i++) if (rig.parts[i] == Part.LEG) hip = Math.min(hip, rig.joints[i][1]);
        return hip == Float.MAX_VALUE ? 0 : Math.max(.12f, hip * size - foot);
    }

    /** The ground it covers in one whole stride, in blocks. */
    static double stride(Rig rig, float legs, float height, float run) {
        return switch (rig.kind) {
            case WALK -> Math.max(.3, 4 * legs * Math.sin(swing(run)));
            case HOP -> 1.8 * Math.max(.5, height);
            case GLIDE, FLY -> 1.5 * Math.max(.8, height);
        };
    }

    /**
     * The body: {@code base} is its usual transformation (size, or the puffed-up cast pose), {@code legs} and
     * {@code foot} are those of {@link #legs}. It sinks as far as its spread legs get shorter, so its feet stay on the
     * ground, and leans over them.
     */
    static Matrix4f body(Rig rig, Matrix4f base, Moment at, float legs, float foot) {
        double turn = 2 * Math.PI * at.strides;
        float up = 0, sway = 0, squash = 0;
        switch (rig.kind) {
            case WALK -> up = -legs * (1 - (float) Math.cos(swing(at.run) * at.motion * Math.abs(Math.sin(turn))));
            case HOP -> {
                up = HOP * at.motion * (float) Math.abs(Math.sin(turn));
                squash = at.motion * (float) Math.cos(2 * turn);
            }
            case GLIDE -> sway = SWAY * at.motion * (float) Math.sin(turn);
            case FLY -> {}
        }
        Matrix4f body = new Matrix4f().translate(0, up, 0);
        if (at.lean != 0 || sway != 0 || at.motion > 0)
            body.translate(0, foot, 0)
                    .rotateZ(sway - at.lean)
                    .rotateX(-(rig.kind == Kind.GLIDE ? .1f : .08f * at.run) * at.motion)
                    .translate(0, -foot, 0);
        body.mul(base);
        return squash == 0 ? body : body.scale(1 + .08f * squash, 1 - .12f * squash, 1 + .08f * squash);
    }

    /**
     * Part {@code part}'s transformation: the body's, then the part turned around its joint. Legs and arms swing
     * with the walk, wings keep beating in the air. Ground rigs rest when stopped.
     */
    static Matrix4f part(Rig rig, Matrix4f body, int part, Moment at) {
        float glance = rig.parts[part] == Part.HEAD ? at.glance : 0, motion = at.motion;
        // Return to the neutral skeleton when it stands. Only airborne rigs animate at rest.
        if (motion == 0 && glance == 0 && rig.kind != Kind.FLY) return new Matrix4f(body);
        float[] j = rig.joints[part];
        float step = (float) Math.sin(2 * Math.PI * at.strides), beat = (float) Math.sin(2 * Math.PI * at.beat);
        int side = rig.sides[part];
        Matrix4f m = new Matrix4f(body).translate(-j[0], j[1], -j[2]);
        switch (rig.parts[part]) {
            case LEG -> m.rotateX(swing(at.run) * motion * step * side);
            case ARM -> m.rotateX(ARM * (1 + at.run) * motion * step * side);
            case WING -> m.rotateZ(rig.kind == Kind.FLY ? BEAT * beat * side : FOLDED * 1.4f * motion * step * side);
            case FIN -> m.rotateY(FIN * (rig.kind == Kind.FLY ? .4f + .6f * motion : motion) * beat * side);
            case TAIL -> m.rotateY(TAIL * (rig.kind == Kind.FLY ? .35f + .65f * motion : motion) * beat * side);
            case HEAD ->
                m.rotateY((float) Math.toRadians(-glance))
                        .rotateX(NOD * motion * (float) Math.sin(4 * Math.PI * at.strides));
            case BODY -> {}
        }
        return m.translate(j[0], -j[1], j[2]);
    }

    private CompanionGait() {}
}
