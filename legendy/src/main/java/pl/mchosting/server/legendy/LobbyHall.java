package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Colosseum.*;
import static pl.mchosting.server.legendy.LobbyPalette.*;

/**
 * Four vaulted shops with colour-coded glazed roofs, illuminated medallions and a pair of side arcades.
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
        roof(l, glaze(l));
        return l;
    }

    /** Colour is repeated on the eaves, floor runners, side arches and stained glass. */
    private record Glaze(String dark, String bright, String glass) {}

    private static Glaze glaze(Local l) {
        if (l.f() == ARMORY) return new Glaze("red_concrete", "orange_concrete", "orange_stained_glass");
        if (l.f() == COMPANIONS) return new Glaze("green_concrete", "lime_concrete", "lime_stained_glass");
        if (l.f() == GUILD) return new Glaze("blue_concrete", "light_blue_concrete", "light_blue_stained_glass");
        return new Glaze("purple_concrete", "magenta_concrete", "magenta_stained_glass");
    }

    private static void mass(Local l) {
        Glaze g = glaze(l);
        for (int u = -SIDE; u <= SIDE; u++)
            for (int v = 0; v <= DEPTH; v++) {
                l.fill(u, v, 1, 2, TUFF);
                l.fill(u, v, 3, 11, SMOOTH);
                l.set(u, v, 12, CUT);
                l.set(u, v, 13, g.dark());
                l.set(u, v, 14, g.bright());
                l.set(u, v, ROOF, CUT);
            }
        // Keep the backs of the free-standing shops accessible. Stained glass between the buttresses
        // is lit from inside the double wall and can be seen from both sides of the counter.
        for (int u = -SIDE; u <= SIDE; u++) {
            int a = Math.abs(u), panel = (a + 2) % 5 - 2;
            boolean post = a == SIDE || panel == -2;
            for (int h = 1; h <= 11; h++) {
                int diamond = Math.abs(panel) + Math.abs(h - 7);
                String tile = post
                        ? (h == 3 || h == 10 ? GOLD : PILLAR)
                        : h <= 2
                                ? CUT
                                : h == 3 || h == 11
                                        ? QUARTZ_BRICKS
                                        : diamond == 0
                                                ? SEA_LANTERN
                                                : diamond == 1 ? GOLD : diamond == 2 ? g.bright() : g.glass();
                l.set(u, ROOM + 1, h, tile);
                l.set(u, DEPTH, h, tile);
            }
        }
        // Tall side windows with flower boxes flank the walk-through arches.
        for (int sign : new int[] {-1, 1}) {
            int u = SIDE * sign;
            for (int v = 0; v < DEPTH; v++) {
                int d = Math.abs(v - 9);
                for (int h = 2; h <= 11; h++) {
                    if (d >= 2) {
                        l.set(u, v, h, v == 0 || v == 11 ? PILLAR : h <= 3 || h >= 10 ? CUT : g.dark());
                        continue;
                    }
                    String tile = h == 3 || h == 10 - d ? GOLD : h < 3 || h > 10 - d ? QUARTZ_BRICKS : g.glass();
                    l.set(u, v, h, tile);
                    l.set(u - sign, v, h, h == 5 || h == 8 ? SEA_LANTERN : g.bright());
                }
                if (d < 2) {
                    l.set(u + sign, v, 2, slab(CUT_SLAB, true));
                    l.set(u + sign, v, 3, d == 0 ? BLOOM : AZALEA);
                }
            }
        }
    }

    /** A hipped, ribbed glass roof. The lower rectangle above the centre is cut open to the clerestory. */
    private static void roof(Local l, Glaze g) {
        for (int u = -SIDE - 1; u <= SIDE + 1; u++)
            for (int v = -1; v <= DEPTH; v++) {
                int a = Math.abs(u), b = Math.abs(v - 6);
                int depth = Math.min(SIDE + 1 - a, Math.min(v + 1, DEPTH - v));
                int height = ROOF + Math.min(4, depth);
                boolean ridge = a == 0 || a == 6 || a == SIDE - 1;
                if (depth == 0) {
                    l.set(u, v, ROOF, ridge ? GOLD : CUT);
                    continue;
                }
                boolean sky = a <= 5 && b <= 2;
                if (sky) l.fill(u, v, 12, height - 1, LobbyCanvas.AIR);
                else l.fill(u, v, ROOF, height - 1, g.dark());
                String tile = ridge
                        ? (depth == 1 || depth == 4 ? GOLD : QUARTZ)
                        : sky ? g.glass() : depth == 1 || depth == 3 ? g.bright() : g.dark();
                l.set(u, v, height, tile);
                if (depth == 1 && a >= SIDE - 1 && b >= 4) l.set(u, v, height + 1, BLOOM);
            }
        // A lit crossbeam over the shop counters, spanning the rear edge of the skylight.
        for (int u = -6; u <= 6; u++) {
            l.set(u, KEEPER_V, ROOF - 1, Math.abs(u) == KEEPER_U ? SEA_LANTERN : Math.abs(u) % 3 == 1 ? GOLD : CUT);
            if (Math.abs(u) == 5) {
                l.set(u, KEEPER_V - 1, ROOF - 1, SEA_LANTERN);
                l.set(u, KEEPER_V - 1, ROOF - 2, HANGING);
            }
        }
        for (int u = -6; u <= 6; u++) {
            l.set(u, 6, ROOF + 5, Math.abs(u) == 6 ? GOLD : COPPER);
            if (Math.abs(u) == 6) {
                l.set(u, 6, ROOF + 6, SEA_LANTERN);
                l.set(u, 6, ROOF + 7, slab(CUT_SLAB, false));
            }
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
        Glaze g = glaze(l);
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
                String wall = h <= 2
                        ? TUFF
                        : au >= 8 && h == 3 ? CHISELED_TUFF : au == 8 || au == SIDE ? QUARTZ_BRICKS : g.dark();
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
                                "smooth_quartz",
                                v == 0 ? QUARTZ_SLAB : SMOOTH_SLAB);
                        block = quartz == null ? LobbyCanvas.AIR : quartz;
                    } else if (ring[0] || ring[1] || ring[2] || ring[3]) block = v == 0 ? QUARTZ : SMOOTH;
                    l.set(u, v, h, block);
                }
                // The hood: a stepped arch of copper standing one block out of the front.
                boolean anyHood = hood[0] || hood[1] || hood[2] || hood[3];
                if (anyHood) {
                    String trim = fit(l, hood[0], hood[1], hood[2], hood[3], COPPER, "dark_prismarine", CUT_SLAB);
                    if (trim != null) {
                        l.set(u, -1, h, trim);
                        l.set(u, 0, h, g.bright());
                    }
                }
            }
        // Keystone over the arch, under the hood.
        l.set(0, -1, (int) (SPRING + RISE + 1), GOLD);
        // Cornice over the front and the balustrade of the roof.
        for (int u = -SIDE - 1; u <= SIDE + 1; u++) {
            l.set(u, -1, ROOF - 1, slab(SMOOTH_SLAB, true));
            l.set(u, -1, ROOF, CUT);
            if (Math.abs(u) % 2 == 1) l.set(u, -1, ROOF - 2, l.stairs("smooth_quartz", "back", true));
        }
        // Piers: raised enamel diamonds, flowering planters and a gilded crown.
        for (int s = -1; s <= 1; s += 2) {
            for (int u = 8; u <= SIDE; u++) {
                l.fill(s * u, -1, 1, 2, TUFF);
                if (u > 8) l.set(s * u, -1, 3, l.stairs("tuff_brick", "back", false));
            }
            l.set(s * 8, -1, 3, TUFF);
            for (int u = 9; u <= SIDE; u++) {
                l.set(s * u, -1, 4, u % 2 == 0 ? BLOOM : AZALEA);
                if (u == SIDE) l.fill(s * u, -1, 5, 12, PILLAR);
                else
                    for (int h = 5; h <= 12; h++) {
                        int diamond = Math.abs(u - 10) + Math.abs(h - 8);
                        l.set(
                                s * u,
                                -1,
                                h,
                                diamond == 0
                                        ? SEA_LANTERN
                                        : diamond == 1 ? GOLD : diamond == 2 ? g.bright() : g.dark());
                    }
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
            l.set(u, -2, 0, Math.abs(u) == 6 ? GOLD : Math.abs(u) < 6 ? QUARTZ_BRICKS : CUT);
            l.set(u, -1, 0, Math.abs(u) == 6 ? SEA_LANTERN : Math.abs(u) < 6 ? g.bright() : CUT);
        }
    }

    /** The roof opens over the middle aisle, contrasting with the coffered ceiling over the counters. */
    private static void room(Local l) {
        Glaze g = glaze(l);
        int half = (int) OPEN + 1;
        for (int u = -half; u <= half; u++)
            for (int v = 2; v <= ROOM; v++) {
                l.fill(u, v, 1, 11, LobbyCanvas.AIR);
                boolean rim = Math.abs(u) == 6 || v == 3 || v == 9;
                l.set(u, v, 12, rim ? COPPER : v % 2 == 0 ? g.dark() : g.bright());
            }
        for (int u : new int[] {-half - 1, half + 1})
            for (int v = 2; v <= ROOM; v++) {
                l.fill(u, v, 1, 2, CUT);
                l.fill(u, v, 3, 11, v % 4 == 2 ? PILLAR : v % 2 == 1 ? g.dark() : g.bright());
                l.set(u, v, 10, v % 4 == 2 ? GOLD : QUARTZ_BRICKS);
                if (v == 8) l.set(u, v, 7, SEA_LANTERN);
            }
        for (int u = -4; u <= 4; u += 8) for (int v = 3; v <= 9; v += 6) l.set(u, v, 11, HANGING);
        for (int u = -6; u <= 6; u += 4) l.set(u, 6, 10, light(10));
    }

    /** Matching arches on both flanks, open for their full five-block width. */
    static void doors(Local l) {
        Glaze g = glaze(l);
        for (int s : new int[] {-1, 1}) {
            for (int au = SIDE_ROOM; au <= SIDE + 2; au++)
                for (int dv = -2; dv <= 2; dv++) {
                    int u = s * au, v = DOOR_V + dv, d = Math.abs(dv);
                    if (l.radius(u, v) >= WALL_INNER - 1) continue;
                    int clear = d == 0 ? 7 : d == 1 ? 6 : 5;
                    if (au <= SIDE + 1) l.set(u, v, 0, d == 2 ? CUT : d == 1 ? QUARTZ_BRICKS : g.bright());
                    l.fill(u, v, 1, clear, LobbyCanvas.AIR);
                    if (au >= SIDE_ROOM + 1 && au <= SIDE) {
                        l.set(
                                u,
                                v,
                                clear + 1,
                                au == SIDE || au == SIDE_ROOM + 1 ? QUARTZ : d == 0 ? SEA_LANTERN : g.dark());
                        if (au == SIDE) l.set(u, v, clear + 2, d == 0 ? GOLD : g.bright());
                    }
                }
            for (int side : new int[] {-1, 1}) {
                int v = DOOR_V + side * 3;
                for (int au = SIDE_ROOM + 1; au <= SIDE; au++) {
                    l.fill(s * au, v, 1, 5, au == SIDE || au == SIDE_ROOM + 1 ? PILLAR : QUARTZ_BRICKS);
                    l.set(s * au, v, 5, au == SIDE ? GOLD : g.dark());
                }
                l.set(s * (SIDE + 1), v, 6, slab(CUT_SLAB, true));
                l.set(s * (SIDE + 1), v, 5, HANGING);
            }
        }
    }

    /** First column of the side mass (the room is u -7..7) and the middle of the side doors. */
    private static final int SIDE_ROOM = 7, DOOR_V = 4;

    private LobbyHall() {}
}
