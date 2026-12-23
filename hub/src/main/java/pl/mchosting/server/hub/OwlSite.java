package pl.mchosting.server.hub;

import java.util.ArrayList;
import java.util.List;

/**
 * The owl over the gate of the Przeklęty Las as a building site, while that game is closed. Seen
 * from the plaza its left half is done; the right half is only planned (blue glass on a wooden
 * frame, with scaffolding), a crane holds the missing eye and the tunnel ends in bare rock.
 *
 * <p>Axes as in {@link FestivalPlaza}: u to the visitor's right, h up from the floor, d into the
 * tunnel. Nothing here knows where in the world the gate stands.
 */
final class OwlSite {

    /** Puts a block at a place of the entrance; null leaves it empty. */
    interface Pen {
        void put(int u, int h, int d, String block);
    }

    /** A place of the entrance. */
    record Cell(int u, int h, int d) {}

    private static final String PLAN = "LIGHT_BLUE_STAINED_GLASS";
    private static final String PLAN_EDGE = "CYAN_STAINED_GLASS";
    private static final String BEAM = "stripped_oak_log";
    private static final String YELLOW = "YELLOW_CONCRETE";
    private static final String BLACK = "BLACK_CONCRETE";

    /** Where the crane stands and how high it reaches. */
    private static final int MAST_U = -8;

    private static final int MAST_D = 2;
    private static final int JIB_H = 24;
    /** The end of the crane's chain: the eye hangs under it. */
    static final Cell HOOK = new Cell(3, 22, 2);

    private final Pen pen;
    /** The world axis that u runs along, and the one that d runs along. */
    private final String across;

    private final String along;

    private OwlSite(Pen pen, boolean side) {
        this.pen = pen;
        this.across = side ? "z" : "x";
        this.along = side ? "x" : "z";
    }

    /** Turns the finished owl and its tunnel into the building site. {@code side}: the gate faces east. */
    static void build(Pen pen, boolean side) {
        OwlSite site = new OwlSite(pen, side);
        site.owl();
        site.scaffolding();
        site.crane();
        site.rock();
        site.ground();
    }

    /** Empties everything the site may have put up, before the finished gate is built there again. */
    static void clear(Pen pen) {
        build((u, h, d, block) -> pen.put(u, h, d, null), true);
    }

    private void box(int u1, int u2, int h1, int h2, int d1, int d2, String block) {
        for (int u = u1; u <= u2; u++) {
            for (int h = h1; h <= h2; h++) {
                for (int d = d1; d <= d2; d++) {
                    pen.put(u, h, d, block);
                }
            }
        }
    }

    /** Whether the wood of the body is already up here: the top right corner is not, with a ragged edge. */
    private static boolean missing(int u, int h, int d) {
        int ragged = Math.floorMod(u * 7 + h * 3 + d * 5, 3) == 0 ? 1 : 0;
        return u >= 1 && u + h >= 16 + ragged;
    }

    private void owl() {
        // The eye, the ear and the wing of the right half: plans in glass where the blocks will be.
        box(1, 3, 13, 15, -1, -1, PLAN);
        box(1, 3, 13, 15, 0, 0, BLACK);
        pen.put(2, 14, -1, null);
        pen.put(2, 14, -2, null);
        for (int u = 1; u <= 3; u++) {
            for (int h = 10; h <= 16; h++) {
                for (int d = 0; d <= 4; d++) {
                    boolean face = d == 0 && h >= 13 && h <= 15;
                    if (missing(u, h, d) && !face) {
                        boolean pane = Math.floorMod(u * 5 + h * 2 + d * 3, 4) == 0;
                        pen.put(u, h, d, pane ? PLAN : null);
                    }
                }
            }
        }
        box(3, 3, 16, 17, 0, 2, PLAN_EDGE);
        box(4, 4, 11, 15, 1, 3, PLAN);
        box(5, 5, 13, 16, 1, 2, PLAN_EDGE);
        // The frame that shows where the planks are missing.
        for (int d : new int[] {0, 4}) {
            for (int h = 13; h <= 16; h++) {
                pen.put(3, h, d, BEAM + "[axis=y]");
            }
            box(1, 2, 16, 16, d, d, BEAM + "[axis=" + across + "]");
        }
        box(3, 3, 16, 16, 1, 3, BEAM + "[axis=" + along + "]");
        // Warning stripes on the lintel, behind the name.
        for (int u = -4; u <= 4; u++) {
            pen.put(u, 9, -1, Math.floorMod(u, 2) == 0 ? YELLOW : BLACK);
        }
        // The leaves of the right pillar have not grown yet.
        box(5, 6, 8, 10, -2, -2, null);
    }

    /** {@code away} is how many blocks from the nearest column that stands on the ground, at most 6. */
    private static String scaffold(int away, boolean overAir) {
        return "scaffolding[distance=" + away + ",bottom=" + overAir + "]";
    }

    private void scaffolding() {
        for (int d : new int[] {-1, 2}) {
            for (int h = 1; h <= 17; h++) {
                pen.put(7, h, d, scaffold(0, false));
            }
        }
        for (int h : new int[] {7, 12, 17}) {
            for (int d = 0; d <= 1; d++) {
                pen.put(7, h, d, scaffold(1, true));
            }
        }
        // The walkway under the missing eye, with the tools left on it.
        for (int u = 6; u >= 1; u--) {
            pen.put(u, 12, -1, scaffold(7 - u, true));
        }
        pen.put(6, 13, -1, "LANTERN");
        pen.put(4, 13, -1, "barrel[facing=up]");
    }

    private void crane() {
        for (int h = 1; h <= JIB_H + 2; h++) {
            pen.put(MAST_U, h, MAST_D, h % 4 == 0 ? BLACK : YELLOW);
        }
        box(MAST_U - 1, MAST_U + 1, 1, 1, MAST_D - 1, MAST_D + 1, "POLISHED_ANDESITE");
        pen.put(MAST_U, JIB_H + 3, MAST_D, "REDSTONE_BLOCK");
        // The arm over the owl, and the weight on the other end.
        for (int u = MAST_U - 4; u <= HOOK.u() + 1; u++) {
            if (u != MAST_U) {
                pen.put(u, JIB_H, MAST_D, Math.floorMod(u, 4) == 0 ? BLACK : YELLOW);
            }
        }
        box(MAST_U - 4, MAST_U - 3, JIB_H - 2, JIB_H - 1, MAST_D, MAST_D, "GRAY_CONCRETE");
        // The cabin.
        box(MAST_U + 1, MAST_U + 1, JIB_H - 2, JIB_H - 1, MAST_D, MAST_D, "LIGHT_BLUE_STAINED_GLASS");
        for (int h = HOOK.h(); h < JIB_H; h++) {
            pen.put(HOOK.u(), h, HOOK.d(), "iron_chain[axis=y]");
        }
    }

    /** The end of the tunnel, not dug through yet. */
    private void rock() {
        String[] rocks = {"COBBLED_DEEPSLATE", "DEEPSLATE", "TUFF", "COARSE_DIRT"};
        for (int u = -4; u <= 4; u++) {
            for (int h = 1; h <= 6; h++) {
                if (h >= (Math.abs(u) <= 2 ? 7 : Math.abs(u) == 3 ? 6 : 5)) {
                    continue;
                }
                String rock = rocks[Math.floorMod((u * 73 ^ h * 151) * 31 >> 2, rocks.length)];
                pen.put(u, h, 6, rock);
                if (h <= Math.abs(u) - 1 || Math.floorMod(u * 13 + h * 5, 4) == 0) {
                    pen.put(u, h, 5, rock);
                }
            }
        }
    }

    /** Road barriers beside the way in and building material by the crane. */
    private void ground() {
        for (int side : new int[] {-1, 1}) {
            for (int u = 4; u <= 6; u++) {
                pen.put(side * u, 1, -4, u == 5 ? BLACK : YELLOW);
            }
            pen.put(side * 5, 2, -4, "SHROOMLIGHT");
        }
        box(-10, -9, 1, 1, -1, 0, "WARPED_PLANKS");
        pen.put(-10, 2, 0, "WARPED_PLANKS");
        pen.put(-9, 2, 0, "WARPED_SLAB");
        pen.put(-8, 1, -1, "dark_oak_log[axis=" + along + "]");
        pen.put(-8, 1, 0, "dark_oak_log[axis=" + along + "]");
    }

    /** Free places around the unfinished corner where loose pixels of the plan flicker. */
    static List<Cell> pixels() {
        List<Cell> cells = new ArrayList<>();
        for (int u = 1; u <= 6; u++) {
            for (int h = 14; h <= 20; h++) {
                for (int d = -2; d <= 3; d++) {
                    boolean above = h >= 18 && u + h >= 20 && u + h <= 24;
                    boolean beside = u == 6 && h >= 14 && d >= 0;
                    boolean hook = Math.abs(u - HOOK.u()) <= 2 && h >= 19;
                    if ((above || beside) && !hook) {
                        cells.add(new Cell(u, h, d));
                    }
                }
            }
        }
        return cells;
    }
}
