package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Colosseum.*;
import static pl.mchosting.server.legendy.LobbyPalette.*;

import java.util.HashSet;
import java.util.Set;
import pl.mchosting.server.legendy.HatcheryLayout.Arc;

/**
 * The hatchery: one continuous low display along the northern arc of the square, where {@link HatcheryLayout} puts the
 * eggs, cut into a green slope under a great old tree. Seen from the rose outwards:
 *
 * <pre>
 *  40 - 46      the alley: the ring lane of the square, nothing on it
 *  46.5 - 48.1  lower step, a slab (top at 0.5): the front egg of every column
 *  48.1 - 50.2  upper step, two blocks (top at 2): the back egg of every column
 *  50.2 - 52    back wall of old masonry, eight blocks, with a timber beam and a fence on top
 *  52 - 68      a grassy slope with trees, rising to the wall's upper gallery
 * </pre>
 *
 * Nothing stands between two regions and nothing is higher than the eggs in front of the back wall. The banners, the
 * names and the small plates under the eggs are display entities ({@link HatcheryDecor}). Hidden light keeps the eggs
 * bright at night.
 */
final class LobbyHatchery {
    /** Lanterns of the hatchery burn turquoise, like the lamps of the square. */
    static final String MAGIC = SPIRIT;

    /** Distance from the rose's middle at which each part starts (measured to the middle of a block). */
    static final double LOWER = HatcheryLayout.FRONT + .5, UPPER = 48.1, BACK_WALL = 50.2, WALK = 52, SLOPE = 54;
    /** Depth of a terrace of the slope, and how many climb to the gallery. */
    static final double ROW = 2;

    static final int ROWS = 7;
    /** Layers of the back wall: the masonry, a timber beam, the coping (level with the foot of the slope), the fence. */
    static final int BAND = 6, FRIEZE = 7, COPING = 8, PARAPET = 9;
    /** The side walls at both ends are this thick. */
    static final double CHEEK = 1.5;

    static void build(LobbyCanvas c) {
        Arc arc = HatcheryLayout.arc();
        for (int x = -WALL_INNER; x <= WALL_INNER; x++)
            for (int z = -WALL_INNER; z < 0; z++) {
                double d = Math.hypot(x, z);
                if (d < HatcheryLayout.FRONT || d >= WALL_INNER) continue;
                double a = focusAngle(x, z), past = (Math.abs(a) - SECTOR) * d;
                if (d < LOWER && part(x, z) == NONE) continue;
                if (past <= 0) cell(c, arc, x, z, d, a);
                else if (past < CHEEK && d >= LOWER) cheek(c, x, z, d);
            }
        for (int side = -1; side <= 1; side += 2) {
            // A copper lantern on the block that closes the steps at each end.
            double[] at = HatcheryLayout.point(LOWER + .7, side * (SECTOR + .8 / LOWER));
            int x = (int) Math.rint(at[0]), z = (int) Math.rint(at[1]);
            if (!c.air(x, 1, z) && c.air(x, 2, z)) c.set(x, 2, z, MAGIC);
        }
        for (int i = 0; i < TREES.length; i++) {
            double[] at = HatcheryLayout.point(TREES[i][1], Math.toRadians(TREES[i][0]));
            int x = (int) Math.rint(at[0]), z = (int) Math.rint(at[1]);
            boolean cherry = i % 4 == 1;
            LobbyCraft.tree(
                    c,
                    x,
                    top(Math.hypot(x, z)),
                    z,
                    5 + i % 3,
                    3 + i % 2 * .6,
                    cherry ? "cherry_log[axis=y]" : "oak_log[axis=y]",
                    cherry ? CHERRY : LEAVES);
        }
    }

    /** Trees on the slope: degrees from north and distance; the middle stays free for the floating egg. */
    private static final int[][] TREES = {
        {-54, 61}, {-46, 58}, {-38, 63}, {-30, 59}, {-21, 62}, {-13, 59}, {14, 59}, {21, 63}, {29, 58}, {37, 62},
        {45, 59}, {53, 62}
    };

    /** The great tree behind the eggs grows through the wall itself. Built after the wall. */
    static void greatTree(LobbyCanvas c) {
        int cz = -70;
        for (int h = 1; h <= 34; h++) {
            double radius = 3.4 - h * .035 + Math.max(0, 19 - h) * .12;
            for (int x = -7; x <= 7; x++)
                for (int z = cz - 7; z <= cz + 7; z++) {
                    double a = Math.atan2(z - cz, x);
                    double wide = radius + .5 * Math.sin(a * 5 + h * .12) * Math.max(.3, 1 - h / 26.0);
                    if (Math.hypot(x, z - cz) < wide) c.set(x, h, z, "oak_wood[axis=y]");
                }
        }
        // A hollow that glows turquoise.
        for (int x = -2; x <= 2; x++)
            for (int h = 20; h <= 25; h++) {
                double r = Math.hypot(x, (h - 22.5) * .8);
                if (r > 2.4) continue;
                int z = cz + 5;
                while (c.air(x, h, z) && z > cz) z--;
                c.set(x, h, z, r > 1.4 ? COPPER : CYAN_GLASS);
                if (r <= 1.4) c.set(x, h, z - 1, SEA_LANTERN);
            }
        double[][] crown = {
            {0, 44, 0, 11},
            {11, 40, 3, 8},
            {-11, 41, 2, 8},
            {1, 40, -8, 7},
            {-3, 39, 9, 7},
            {7, 48, -3, 8},
            {-7, 49, -2, 8}
        };
        for (double[] b : crown) LobbyCraft.ball(c, b[0], b[1], cz + b[2], b[3], LEAVES);
        for (int s : new int[] {-1, 1})
            for (int i = 0; i < 9; i++) c.fill(30 + i, 31 + i, s * (1 + i), cz + i / 3, "oak_wood[axis=y]");
    }

    /** Layer of the highest block of the display's body at a distance from the rose's middle. */
    static int top(double d) {
        if (d < LOWER) return 0;
        if (d < UPPER) return 1;
        if (d < BACK_WALL) return 2;
        if (d < SLOPE) return COPING;
        return COPING + Math.min(ROWS, (int) ((d - SLOPE) / ROW) + 1);
    }

    static final int NONE = 0, LOWER_STEP = 1, UPPER_STEP = 2, WALL = 3, WALK_WAY = 4, SEAT = 5;

    /** Blocks under the foot of a front egg and of a back egg: they belong to that egg's step whatever the curve says. */
    private static final Set<Long> FRONT_FEET = feet(0), BACK_FEET = feet(1);

    /** An egg's foot must stand on its step within this radius. */
    static final double FOOT = .3;

    private static long key(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }

    private static Set<Long> feet(int tier) {
        Set<Long> cells = new HashSet<>();
        Arc arc = HatcheryLayout.arc();
        for (int egg = 0; egg < arc.eggs(); egg++) {
            HatcheryLayout.Slot slot = arc.slot(egg);
            if (slot.tier() != tier) continue;
            for (int ring = 0; ring <= 3; ring++)
                for (int i = 0; i < 24; i++) {
                    double r = FOOT * ring / 3, t = i * Math.PI / 12;
                    cells.add(key((int) Math.floor(slot.x() + r * Math.cos(t) + .5), (int)
                            Math.floor(slot.z() + r * Math.sin(t) + .5)));
                }
        }
        return cells;
    }

    /**
     * Which part of the display a block column belongs to. The parts are rings around the rose's middle; a block under
     * an egg's foot always belongs to that egg's step, so no egg hangs over the edge of a curved step.
     */
    static int part(int x, int z) {
        double d = Math.hypot(x, z);
        if (z >= 0 || d < HatcheryLayout.FRONT || d >= WALL_INNER) return NONE;
        long key = key(x, z);
        if (BACK_FEET.contains(key)) return UPPER_STEP;
        if (d < LOWER) return FRONT_FEET.contains(key) ? LOWER_STEP : NONE;
        if (d < UPPER) return LOWER_STEP;
        if (d < BACK_WALL) return UPPER_STEP;
        if (d < WALK) return WALL;
        return d < SLOPE ? WALK_WAY : SEAT;
    }

    /** A block of the back wall whose face shows towards the square. */
    private static boolean face(int x, int z) {
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                int beside = part(x + dx, z + dz);
                if (beside != WALL && beside != WALK_WAY && beside != SEAT) return true;
            }
        return false;
    }

    private static void cell(LobbyCanvas c, Arc arc, int x, int z, double d, double a) {
        boolean lamp = Math.floorMod(x + z, 2) == 0;
        int part = part(x, z);
        if (part == LOWER_STEP) {
            c.set(x, 0, z, STONE);
            c.set(x, 1, z, slab(PALE_SLAB, false));
            if (lamp) c.set(x, 2, z, light(14));
        } else if (part == UPPER_STEP) {
            c.set(x, 1, z, STONE);
            c.set(x, 2, z, PALE);
            if (lamp) c.set(x, 3, z, light(14));
            if (lamp) c.set(x, PARAPET - 2, z, light(13));
        } else if (part == WALL) {
            boolean face = face(x, z);
            c.fill(1, BAND, x, z, STONE);
            c.set(x, FRIEZE, z, face ? post(arc, a, d) ? POST : OAK : STONE);
            c.set(x, COPING, z, face ? STONE : GRASS);
            if (face && post(arc, a, d)) for (int h = 1; h < FRIEZE; h++) c.set(x, h, z, POST);
            if (face) c.set(x, PARAPET, z, OAK_FENCE);
        } else {
            int top = top(d);
            c.fill(1, top - 1, x, z, "dirt");
            c.set(x, top, z, GRASS);
            double n = LobbyGround.noise(x, z, 3);
            if (n < .12) c.set(x, top + 1, z, "short_grass");
            else if (n < .15) c.set(x, top + 1, z, "oxeye_daisy");
            else if (lamp && Math.floorMod(x, 6) == 0) c.set(x, top + 2, z, light(12));
        }
    }

    /** A timber post in the wall where two regions meet. */
    private static boolean post(Arc arc, double a, double d) {
        for (int region = 1; region < arc.regions(); region++)
            if (Math.abs(a - arc.edge(region)) * d < .55) return true;
        return false;
    }

    /**
     * The side wall at each end: a kerb closing the two steps, then a wall one block higher than the back wall,
     * the walk and the seats beside it, with a coping of dressed stone.
     */
    private static void cheek(LobbyCanvas c, int x, int z, double d) {
        if (d < BACK_WALL) {
            // No higher than the step it closes, so the last eggs show from the whole square.
            int top = d < UPPER ? 1 : 2;
            c.fill(1, top - 1, x, z, STONE);
            c.set(x, top, z, TRIM);
            return;
        }
        int top = top(d) + 1;
        c.fill(1, top - 1, x, z, STONE);
        c.set(x, top, z, TRIM);
    }

    private LobbyHatchery() {}
}
