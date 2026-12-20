package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Colosseum.*;
import static pl.mchosting.server.legendy.LobbyPalette.*;

/**
 * The shell shared by the four halls (Fiq's sketch of the four stations): a deep room behind a wide arch in a
 * sandstone front. The arch has quartz jambs and a quartz ring, a stepped dark oak hood stands out over it, tuff-footed
 * piers carry long cyan banners, lanterns hang on chains inside the arch, and a cornice and balustrade close the
 * front at the height of the wall's gallery. The themed builders furnish the room.
 *
 * <p>Local coordinates of a {@link Frame}: {@code u} to the right of a player looking at the front, {@code v} into the
 * hall (0 is the front layer), {@code h} above the paving.
 */
final class LobbyHall {
    /** Half width of the opening (blocks either side of the middle), spring of its arch and how far the arch rises. */
    static final double OPEN = 6.5, SPRING = 6, RISE = 5;
    /** Outer half width of the front (the piers end here), depth of the room and of the whole hall, its roof. */
    static final int SIDE = 12, ROOM = 10, DEPTH = 12, ROOF = 15;

    /** Writes in a hall's local coordinates. */
    record Local(LobbyCanvas c, Frame f) {
        void set(int u, int v, int h, String state) {
            c.set(f.x(u, v), h, f.z(u, v), state);
        }

        void fill(int u, int v, int h0, int h1, String state) {
            for (int h = h0; h <= h1; h++) set(u, v, h, state);
        }

        void box(int u0, int v0, int h0, int u1, int v1, int h1, String state) {
            for (int u = Math.min(u0, u1); u <= Math.max(u0, u1); u++)
                for (int v = Math.min(v0, v1); v <= Math.max(v0, v1); v++) fill(u, v, h0, h1, state);
        }

        String get(int u, int v, int h) {
            return c.get(f.x(u, v), h, f.z(u, v));
        }

        /** World direction of "front", "back", "left" or "right". */
        String dir(String local) {
            return f.dir(local);
        }

        String stairs(String material, String local, boolean top) {
            return LobbyPalette.stairs(material, dir(local), top);
        }

        double radius(int u, int v) {
            return Math.hypot(f.x(u, v), f.z(u, v));
        }
    }

    /** Builds the shell of a hall: front, arch, hood, room and roof. Returns the local writer for the furnishings. */
    static Local shell(LobbyCanvas c, Frame f) {
        Local l = new Local(c, f);
        // Clear what the ring wall left in front of and inside the hall, up to its roof.
        for (int u = -SIDE - 1; u <= SIDE + 1; u++)
            for (int v = -3; v <= DEPTH + 20; v++) {
                if (v > DEPTH && l.radius(u, v) >= WALL_INNER - 3) continue;
                if (l.radius(u, v) >= WALL_INNER) continue;
                for (int h = 1; h <= ROOF + 3; h++) l.set(u, v, h, LobbyCanvas.AIR);
            }
        mass(l);
        front(l);
        room(l);
        return l;
    }

    /** The solid body: sandstone up to the roof, a tuff foot, blind arches on the sides. */
    private static void mass(Local l) {
        for (int u = -SIDE; u <= SIDE; u++)
            for (int v = 0; v <= DEPTH; v++) {
                boolean side = Math.abs(u) == SIDE;
                for (int h = 1; h < ROOF; h++) l.set(u, v, h, h <= 2 ? TUFF : h == 13 || h == 14 ? CUT : SMOOTH);
                l.set(u, v, ROOF, CUT);
                boolean edge = side || v == 0 || v == DEPTH;
                if (edge) l.set(u, v, ROOF + 1, (v == 0 || v == DEPTH) && Math.abs(u) % 5 == 0 ? CUT : SANDSTONE_WALL);
                if (side && v > 1 && v < DEPTH) {
                    // A blind arch with a lantern in each third of the side.
                    int bay = Math.floorMod(v - 2, 4);
                    if (bay > 0) {
                        int top = bay == 2 ? 9 : 8;
                        for (int h = 3; h <= top; h++) l.set(u, v, h, h == top ? QUARTZ : CHISELED_TUFF);
                    }
                    if (bay == 2) {
                        // A lantern hangs from a small bracket over the arch.
                        l.set(
                                u + Integer.signum(u),
                                v,
                                7,
                                l.stairs("smooth_sandstone", u > 0 ? "left" : "right", true));
                        l.set(u + Integer.signum(u), v, 6, HANGING);
                    }
                }
            }
        // Behind the hall the room under the ring wall stays solid.
        for (int u = -SIDE; u <= SIDE; u++)
            for (int v = DEPTH + 1; v <= DEPTH + 20; v++) {
                if (l.radius(u, v) >= WALL_INNER) break;
                for (int h = 1; h < ROOF; h++) l.set(u, v, h, SMOOTH);
                l.set(u, v, ROOF, SMOOTH);
            }
    }

    /** Whether (u, h) lies inside the half ellipse of half width {@code a} and rise {@code b} over the spring. */
    static boolean under(double u, double h, double a, double b) {
        if (Math.abs(u) >= a) return false;
        return h < SPRING + b * Math.sqrt(1 - (u / a) * (u / a));
    }

    /**
     * The block that best fills cell (u, h) of a shape given by its four quarters (top left, top right, bottom left,
     * bottom right in the u-h plane): a full block, a slab or a stair turned the right way, or null.
     */
    static String fit(
            Local l, boolean tl, boolean tr, boolean bl, boolean br, String full, String stairs, String slab) {
        int n = (tl ? 1 : 0) + (tr ? 1 : 0) + (bl ? 1 : 0) + (br ? 1 : 0);
        if (n == 4 || n == 2 && (tl && br || tr && bl)) return full;
        if (n == 0) return null;
        if (n == 3) {
            if (!bl) return l.stairs(stairs, "right", tl && tr);
            if (!br) return l.stairs(stairs, "left", tl && tr);
            if (!tl) return l.stairs(stairs, "right", false);
            return l.stairs(stairs, "left", false);
        }
        if (n == 2) {
            if (tl && tr) return slab(slab, true);
            if (bl && br) return slab(slab, false);
            return full;
        }
        return null;
    }

    private static void front(Local l) {
        int top = ROOF - 1;
        for (int u = -SIDE; u <= SIDE; u++)
            for (int h = 1; h <= top; h++) {
                int au = Math.abs(u);
                // Opening: the arch, cut through the two front layers.
                boolean[] open = new boolean[4], ring = new boolean[4], hood = new boolean[4];
                double[][] q = {{u - .25, h + .75}, {u + .25, h + .75}, {u - .25, h + .25}, {u + .25, h + .25}};
                for (int i = 0; i < 4; i++) {
                    double qu = q[i][0], qh = q[i][1];
                    open[i] = under(qu, qh, OPEN, RISE) || Math.abs(qu) < OPEN && qh < SPRING;
                    ring[i] = !open[i] && under(qu, qh, OPEN + 1.2, RISE + 1.1);
                    hood[i] = !open[i] && !ring[i] && under(qu, qh, OPEN + 2.7, RISE + 2.8) && qh >= SPRING - .5;
                }
                boolean anyOpen = open[0] || open[1] || open[2] || open[3];
                String wall = h <= 2 ? TUFF : au >= 8 && h == 3 ? CHISELED_TUFF : au == 8 || au == SIDE ? CUT : SMOOTH;
                if (au == 7 && h < SPRING) wall = h == SPRING - 1 ? CHISELED_QUARTZ : PILLAR;
                if (h == top) wall = CUT;
                for (int v = 0; v <= 1; v++) {
                    String block = wall;
                    if (anyOpen) {
                        String quartz = fit(
                                l,
                                !open[0],
                                !open[1],
                                !open[2],
                                !open[3],
                                v == 0 ? QUARTZ : SMOOTH,
                                v == 0 ? "smooth_quartz" : "smooth_sandstone",
                                v == 0 ? QUARTZ_SLAB : SMOOTH_SLAB);
                        block = quartz == null ? LobbyCanvas.AIR : quartz;
                    } else if (ring[0] || ring[1] || ring[2] || ring[3]) block = v == 0 ? QUARTZ : SMOOTH;
                    l.set(u, v, h, block);
                }
                // The hood: a stepped arch of dark oak standing one block out of the front.
                boolean anyHood = hood[0] || hood[1] || hood[2] || hood[3];
                if (anyHood) {
                    String wood = fit(l, hood[0], hood[1], hood[2], hood[3], OAK, "dark_oak", "dark_oak_slab");
                    if (wood != null) {
                        l.set(u, -1, h, wood);
                        if (wood.equals(OAK) || wood.contains("stairs")) l.set(u, 0, h, OAK);
                    }
                }
            }
        // Keystone over the arch, under the hood.
        l.set(0, 0, (int) (SPRING + RISE + 1), CHISELED_QUARTZ);
        // Cornice over the front and the balustrade of the roof.
        for (int u = -SIDE - 1; u <= SIDE + 1; u++) {
            l.set(u, -1, ROOF - 1, slab(SMOOTH_SLAB, true));
            l.set(u, -1, ROOF, CUT);
            if (Math.abs(u) % 2 == 1) l.set(u, -1, ROOF - 2, l.stairs("smooth_sandstone", "back", true));
        }
        // Piers: plinths standing out, banners, and the step in front.
        for (int s = -1; s <= 1; s += 2) {
            for (int u = 8; u <= SIDE; u++) {
                l.fill(s * u, -1, 1, 2, TUFF);
                if (u > 8) l.set(s * u, -1, 3, l.stairs("tuff_brick", "back", false));
            }
            l.set(s * 8, -1, 3, TUFF);
            for (int u = 10; u <= 11; u++) {
                l.set(s * u, -1, 9, banner(l.dir("front")));
                l.set(s * u, -1, 7, banner(l.dir("front")));
                l.set(s * u, -1, 10, trapdoor(l.dir("front"), true, false));
            }
            // Lanterns on chains inside the arch.
            int u = s * 4;
            double crown = SPRING + RISE * Math.sqrt(1 - (4 / OPEN) * (4 / OPEN));
            int chainTop = (int) Math.floor(crown - .01);
            for (int h = 9; h <= chainTop; h++) l.set(u, 1, h, CHAIN);
            l.set(u, 1, 8, HANGING);
            // Small lanterns on the plinths.
            l.set(s * 8, -1, 4, LANTERN);
        }
        for (int u = -SIDE; u <= SIDE; u++) {
            l.set(u, -2, 0, POLISHED_TUFF);
            l.set(u, -1, 0, POLISHED_TUFF);
        }
    }

    /** The room behind the arch: plain sandstone walls with a tuff foot and pilasters, a beamed dark oak ceiling. */
    private static void room(Local l) {
        int half = (int) OPEN + 1;
        for (int u = -half; u <= half; u++)
            for (int v = 2; v <= ROOM; v++) {
                for (int h = 1; h <= 11; h++) l.set(u, v, h, LobbyCanvas.AIR);
                boolean beam = v % 3 == 1;
                l.set(
                        u,
                        v,
                        12,
                        beam
                                ? (l.dir("right").equals("east")
                                                || l.dir("right").equals("west")
                                        ? BEAM_X
                                        : BEAM_Z)
                                : OAK);
            }
        // Pilasters on the back wall and hidden light in the ceiling.
        for (int u : new int[] {-half, 0, half}) l.fill(u, ROOM + 1, 1, 11, CUT);
        for (int u = -4; u <= 4; u += 8) for (int v = 3; v <= 9; v += 6) l.set(u, v, 11, HANGING);
        for (int u = -6; u <= 6; u += 4) l.set(u, 6, 10, light(10));
    }

    /**
     * Side doors (Fiq 2026-12-20: "wejścia z obu stron, żeby gracz nie musiał obiegać"): a passage through each side
     * of the hall, where the first blind arch was, so a player coming along the square walks straight in. Called after
     * the furnishings, so nothing blocks it.
     */
    static void doors(Local l) {
        for (int s = -1; s <= 1; s += 2) {
            for (int au = SIDE_ROOM; au <= SIDE + 2; au++)
                for (int v = DOOR_V - 1; v <= DOOR_V + 1; v++) {
                    int u = s * au;
                    if (l.radius(u, v) >= WALL_INNER - 1) continue;
                    if (au <= SIDE + 1) l.set(u, v, 0, POLISHED_TUFF);
                    for (int h = 1; h <= 3; h++) l.set(u, v, h, LobbyCanvas.AIR);
                    if (v == DOOR_V && au <= SIDE) l.set(u, v, 4, LobbyCanvas.AIR);
                }
            // A quartz frame on the outside: jambs, shoulders and a keystone.
            int u = s * SIDE;
            for (int h = 1; h <= 3; h++) {
                l.set(u, DOOR_V - 2, h, h == 3 ? CHISELED_QUARTZ : PILLAR);
                l.set(u, DOOR_V + 2, h, h == 3 ? CHISELED_QUARTZ : PILLAR);
            }
            l.set(u, DOOR_V - 1, 4, QUARTZ);
            l.set(u, DOOR_V + 1, 4, QUARTZ);
            l.set(u, DOOR_V, 5, CHISELED_QUARTZ);
        }
    }

    /** First column of the side mass (the room is u -7..7) and the middle of the side doors. */
    private static final int SIDE_ROOM = 7, DOOR_V = 4;

    private LobbyHall() {}
}
