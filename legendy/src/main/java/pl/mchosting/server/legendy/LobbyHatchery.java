package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Colosseum.*;
import static pl.mchosting.server.legendy.LobbyPalette.*;

import java.util.HashSet;
import java.util.Set;
import pl.mchosting.server.legendy.HatcheryLayout.Arc;

/**
 * The hatchery (2026-12, Fiq's second brief): one continuous low display along the northern arc of the square, where
 * {@link HatcheryLayout} puts the eggs. Seen from the rose outwards:
 *
 * <pre>
 *  40 - 46      the alley: plain paving of the square, nothing on it
 *  46.5 - 48.1  lower step, a quartz slab (top at 0.5): the front egg of every column
 *  48.1 - 50.2  upper step, two blocks (top at 2): the back egg of every column
 *  50.2 - 52    back wall, eight blocks: a frieze in the colour of the region under a quartz coping, a parapet
 *  52 - 54      a walk behind the parapet with one landmark of every region
 *  54 - 68      seven rows of seats rising to the wall's upper gallery, cushions in the colour of the region
 * </pre>
 *
 * Nothing stands between two regions and nothing is higher than the eggs in front of the back wall; what tells the
 * regions apart is behind and above the eggs. The banners, the names and the small plates under the eggs are display
 * entities ({@link HatcheryDecor}). Hidden light keeps the eggs bright at night.
 */
final class LobbyHatchery {
    /** Lanterns of the hatchery burn with the green-blue copper flame: the subtle magic light of the place. */
    static final String MAGIC = "waxed_oxidized_copper_lantern[hanging=false]";

    /** Distance from the rose's middle at which each part starts (measured to the middle of a block). */
    static final double LOWER = HatcheryLayout.FRONT + .5, UPPER = 48.1, BACK_WALL = 50.2, WALK = 52, SEATS = 54;
    /** Depth of a row of seats, and how many rows climb to the gallery. */
    static final double ROW = 2;

    static final int ROWS = 7;
    /** Layers of the back wall: a band of dark prismarine, the frieze, the coping (also the walk's floor), the parapet. */
    static final int BAND = 6, FRIEZE = 7, COPING = 8, PARAPET = 9;
    /** The side walls at both ends are this thick. */
    static final double CHEEK = 1.5;
    /** Block of the frieze for each region: its colour on the back wall. */
    static final String[] ACCENT = {
        "emerald_block",
        "yellow_terracotta",
        "packed_ice",
        "pink_concrete",
        "red_mushroom_block",
        "magma_block",
        "lime_concrete",
        "amethyst_block",
        "light_blue_concrete",
        "purple_concrete"
    };
    /** Cushions on the seats of each region. */
    static final String[] CUSHION = {
        "green_carpet",
        "yellow_carpet",
        "white_carpet",
        "pink_carpet",
        "red_carpet",
        "orange_carpet",
        "lime_carpet",
        "magenta_carpet",
        "light_blue_carpet",
        "purple_carpet"
    };
    /** Two blocks standing on the parapet on both sides of a region's banner, bottom first. */
    static final String[][] FINIAL = {
        {AZALEA, BLOOM},
        {CHISELED, GOLD},
        {"packed_ice", "blue_ice"},
        {"prismarine_bricks", "pearlescent_froglight[axis=y]"},
        {"mushroom_stem", "red_mushroom_block"},
        {"polished_blackstone", "magma_block"},
        {"bamboo_block[axis=y]", "jungle_leaves[persistent=true]"},
        {"amethyst_block", "amethyst_cluster[facing=up]"},
        {COPPER, "lightning_rod[facing=up]"},
        {"purpur_pillar[axis=y]", "end_rod[facing=up]"}
    };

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
        for (int region = 0; region < arc.regions(); region++) {
            if (arc.columns(region) == 0) continue;
            double middle = arc.middle(region), width = arc.edge(region + 1) - arc.edge(region);
            int theme = region % FINIAL.length;
            for (int side = -1; side <= 1; side += 2) finial(c, middle + side * width * .36, FINIAL[theme]);
            double[] at = HatcheryLayout.point((WALK + SEATS) / 2 - .2, middle);
            landmark(c, theme, (int) Math.rint(at[0]), (int) Math.rint(at[1]), Math.abs(middle) > Math.PI / 4);
        }
    }

    /** Layer of the highest block of the display's body at a distance from the rose's middle. */
    static int top(double d) {
        if (d < LOWER) return 0;
        if (d < UPPER) return 1;
        if (d < BACK_WALL) return 2;
        if (d < SEATS) return COPING;
        return COPING + Math.min(ROWS, 1 + (int) ((d - SEATS) / ROW));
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
        return d < SEATS ? WALK_WAY : SEAT;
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
            c.set(x, 1, z, slab(QUARTZ_SLAB, false));
            if (lamp) c.set(x, 2, z, light(14));
        } else if (part == UPPER_STEP) {
            c.set(x, 1, z, CUT);
            c.set(x, 2, z, QUARTZ);
            if (lamp) c.set(x, 3, z, light(14));
            if (lamp) c.set(x, PARAPET - 2, z, light(13));
        } else if (part == WALL) {
            boolean face = face(x, z);
            int region = arc.regionAt(a);
            c.fill(1, BAND - 1, x, z, SMOOTH);
            c.set(x, BAND, z, face ? CUT : SMOOTH);
            c.set(x, FRIEZE, z, face && region >= 0 ? frieze(arc, region, a, d) : SMOOTH);
            c.set(x, COPING, z, QUARTZ);
            if (face) c.set(x, PARAPET, z, PRISMARINE_WALL);
        } else {
            int top = top(d);
            c.fill(1, top - 1, x, z, CALCITE);
            if (d < SEATS) {
                c.set(x, top, z, SMOOTH);
                if (lamp && Math.floorMod(x, 4) == 0) c.set(x, top + 2, z, light(12));
                return;
            }
            double depth = (d - SEATS) % ROW;
            int row = top - COPING, region = arc.regionAt(a);
            c.set(x, top, z, depth < 1 ? CUT : SMOOTH);
            if (depth >= 1 && row < ROWS && row % 3 == 2 && region >= 0 && inner(arc, region, a))
                c.set(x, top + 1, z, CUSHION[region % CUSHION.length]);
        }
    }

    /** The frieze: the region's block, with a small quartz stone where two regions meet. */
    private static String frieze(Arc arc, int region, double a, double d) {
        double west = (a - arc.edge(region)) * d, east = (arc.edge(region + 1) - a) * d;
        boolean first = region == 0, last = region == arc.regions() - 1;
        if (west < .5 && !first || east < .5 && !last) return CHISELED_QUARTZ;
        return ACCENT[region % ACCENT.length];
    }

    /** Away from the edges of a region, so the cushions of two regions do not touch. */
    private static boolean inner(Arc arc, int region, double a) {
        double width = arc.edge(region + 1) - arc.edge(region);
        return Math.abs(a - arc.middle(region)) < width * .4;
    }

    /**
     * The side wall at each end: a kerb closing the two steps, then a wall one block higher than the back wall,
     * the walk and the seats beside it, with a coping of dark prismarine.
     */
    private static void cheek(LobbyCanvas c, int x, int z, double d) {
        if (d < BACK_WALL) {
            // No higher than the step it closes, so the last eggs show from the whole square.
            int top = d < UPPER ? 1 : 2;
            c.fill(1, top - 1, x, z, SMOOTH);
            c.set(x, top, z, CUT);
            return;
        }
        int top = top(d) + 1;
        c.fill(1, top - 1, x, z, SMOOTH);
        c.set(x, top, z, CUT);
    }

    /** Replaces the parapet block nearest to an angle by two blocks of the region's theme. */
    private static void finial(LobbyCanvas c, double a, String[] blocks) {
        double[] at = HatcheryLayout.point(BACK_WALL + .4, a);
        int found = 0, fx = 0, fz = 0;
        double best = 9;
        for (int x = (int) Math.rint(at[0]) - 1; x <= Math.rint(at[0]) + 1; x++)
            for (int z = (int) Math.rint(at[1]) - 1; z <= Math.rint(at[1]) + 1; z++) {
                double distance = Math.hypot(x - at[0], z - at[1]);
                if (!c.get(x, PARAPET, z).equals(PRISMARINE_WALL) || distance >= best) continue;
                best = distance;
                found = 1;
                fx = x;
                fz = z;
            }
        if (found == 0) return;
        for (int i = 0; i < blocks.length; i++) c.set(fx, PARAPET + i, fz, blocks[i]);
    }

    // ------------------------------------------------------------------ landmarks

    /** Puts a block of a landmark where nothing stands yet; {@code h} counts from the walk's floor (1 = on it). */
    private static void put(LobbyCanvas c, int x, int h, int z, String block) {
        if (c.air(x, COPING + h, z) && !c.air(x, COPING + h - 1, z)) c.set(x, COPING + h, z, block);
    }

    /** A column of {@code height} blocks on the walk, its last block {@code cap}. */
    private static void spike(LobbyCanvas c, int x, int z, int height, String body, String cap) {
        for (int h = 1; h <= height; h++) put(c, x, h, z, h == height ? cap : body);
    }

    /**
     * One landmark of a region on the walk behind its banner, seen over the parapet from the square. {@code turned}
     * landmarks stand in the east and west ends, where the flat ones (coral fan, cloud, ring) run north-south.
     */
    private static void landmark(LobbyCanvas c, int theme, int x, int z, boolean turned) {
        int tx = turned ? 0 : 1, tz = turned ? 1 : 0;
        switch (theme) {
            case 0 -> {
                // Zielona Dolina: a small blooming tree over an emerald.
                put(c, x + tx, 1, z + tz, "emerald_block");
                for (int h = 1; h <= 4; h++) put(c, x, h, z, "oak_log[axis=y]");
                for (int dx = -2; dx <= 2; dx++)
                    for (int dz = -2; dz <= 2; dz++)
                        for (int dh = 0; dh <= 2; dh++) {
                            if (dx * dx + dz * dz + dh * dh * 2 > 5) continue;
                            boolean bloom = LobbyGround.noise(x + dx, z + dz, 40 + dh) < .3;
                            if (c.air(x + dx, COPING + 4 + dh, z + dz))
                                c.set(x + dx, COPING + 4 + dh, z + dz, bloom ? BLOOM : AZALEA);
                        }
            }
            case 1 -> {
                // Złote Wydmy: a stepped pyramid with a golden tip.
                for (int dx = -2; dx <= 2; dx++)
                    for (int dz = -2; dz <= 2; dz++) {
                        int ring = Math.max(Math.abs(dx), Math.abs(dz));
                        for (int h = 1; h <= 3 - ring; h++) put(c, x + dx, h, z + dz, h == 2 ? CHISELED : CUT);
                    }
                put(c, x, 4, z, GOLD);
            }
            case 2 -> {
                // Kraina Lodu: ice crystals on snow.
                int[][] spikes = {{0, 0, 5}, {1, 0, 3}, {-1, 0, 2}, {0, 1, 3}, {0, -1, 2}, {1, 1, 1}, {-1, -1, 2}};
                for (int[] s : spikes) spike(c, x + s[0], z + s[1], s[2], "packed_ice", "blue_ice");
                for (int dx = -2; dx <= 2; dx++)
                    for (int dz = -2; dz <= 2; dz++)
                        if (dx * dx + dz * dz <= 5) put(c, x + dx, 1, z + dz, "snow_block");
            }
            case 3 -> {
                // Koralowa Rafa: a fan of pink coral with pearls.
                int[] heights = {2, 4, 3, 5, 3};
                for (int t = -2; t <= 2; t++) {
                    String coral = t % 2 == 0 ? "pink_concrete" : "magenta_concrete";
                    String cap = t % 2 == 0 ? coral : "pearlescent_froglight[axis=y]";
                    spike(c, x + t * tx, z + t * tz, heights[t + 2], coral, cap);
                }
                put(c, x + tz, 1, z + tx, "prismarine_bricks");
                put(c, x - tz, 1, z - tx, "prismarine_bricks");
            }
            case 4 -> {
                // Grzybowy Las: a giant red mushroom.
                for (int h = 1; h <= 4; h++) put(c, x, h, z, "mushroom_stem");
                for (int dx = -2; dx <= 2; dx++)
                    for (int dz = -2; dz <= 2; dz++) {
                        boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                        if (!corner && c.air(x + dx, COPING + 5, z + dz))
                            c.set(x + dx, COPING + 5, z + dz, "red_mushroom_block");
                        if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1 && c.air(x + dx, COPING + 6, z + dz))
                            c.set(x + dx, COPING + 6, z + dz, "red_mushroom_block");
                    }
                put(c, x + tx, 1, z + tz, SHROOMLIGHT);
            }
            case 5 -> {
                // Kuźnia Magmy: an obsidian spire over glowing cracks.
                for (int h = 1; h <= 5; h++) put(c, x, h, z, h == 3 ? "crying_obsidian" : "obsidian");
                int[][] around = {{1, 0, 3}, {-1, 0, 2}, {0, 1, 2}, {0, -1, 3}};
                for (int[] s : around) spike(c, x + s[0], z + s[1], s[2], "blackstone", "magma_block");
                for (int dx = -1; dx <= 1; dx += 2)
                    for (int dz = -1; dz <= 1; dz += 2) put(c, x + dx, 1, z + dz, "magma_block");
            }
            case 6 -> {
                // Bambusowy Gaj: a clump of thick bamboo.
                int[][] canes = {{0, 0, 6}, {1, 0, 4}, {-1, 1, 5}, {0, -1, 3}, {1, 1, 3}};
                for (int[] s : canes)
                    spike(c, x + s[0], z + s[1], s[2], "bamboo_block[axis=y]", "jungle_leaves[persistent=true]");
            }
            case 7 -> {
                // Kryształowe Groty: amethyst crystals.
                int[][] spikes = {{0, 0, 5}, {1, 0, 3}, {-1, 0, 4}, {0, 1, 3}, {0, -1, 2}, {1, -1, 2}};
                for (int[] s : spikes)
                    spike(c, x + s[0], z + s[1], s[2], "amethyst_block", "amethyst_cluster[facing=up]");
            }
            case 8 -> {
                // Wyspy Burz: a cloud over a lightning rod.
                put(c, x, 1, z, COPPER);
                put(c, x, 2, z, "lightning_rod[facing=up]");
                c.set(x, COPING + 4, z, "yellow_stained_glass");
                c.set(x + tx, COPING + 5, z + tz, "yellow_stained_glass");
                for (int t = -2; t <= 2; t++)
                    for (int s = -1; s <= 1; s++) {
                        int cx = x + t * tx + s * tz, cz = z + t * tz + s * tx;
                        if (Math.abs(t) == 2 && s != 0) continue;
                        c.set(cx, COPING + 6, cz, Math.abs(t) == 2 || s != 0 ? "light_gray_wool" : "white_wool");
                        if (Math.abs(t) <= 1 && s == 0) c.set(cx, COPING + 7, cz, "white_wool");
                    }
            }
            default -> {
                // Astralne Ruiny: a golden ring with stars on a broken purpur column.
                put(c, x, 1, z, "purpur_pillar[axis=y]");
                for (int t = -2; t <= 2; t++)
                    for (int dh = -2; dh <= 2; dh++) {
                        if (Math.max(Math.abs(t), Math.abs(dh)) != 2 || Math.abs(t) == 2 && Math.abs(dh) == 2) continue;
                        c.set(x + t * tx, COPING + 4 + dh, z + t * tz, GOLD);
                    }
                c.set(x, COPING + 4, z, "end_rod[facing=up]");
                c.set(x + 3 * tx, COPING + 6, z + 3 * tz, "end_rod[facing=up]");
                c.set(x - 3 * tx, COPING + 3, z - 3 * tz, "end_rod[facing=up]");
            }
        }
    }

    private LobbyHatchery() {}
}
