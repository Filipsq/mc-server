package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Colosseum.*;
import static pl.mchosting.server.legendy.LobbyPalette.*;

/**
 * The four buildings of the square, each with a silhouette of its own (Fiq 2026-12-21): the gunsmith's low forge with a
 * gabled porch, the companions' glasshouse, the guild's two-storey tavern with a turret and the tower of the
 * challenges. They share the room inside (u -7..7, v 2..10), a wide open front and two side doors, so the keepers,
 * signs and models of {@link Colosseum} fit all of them.
 *
 * <p>Local coordinates of a {@link Frame}: {@code u} to the right of a player looking at the front, {@code v} into the
 * hall (0 is the front layer), {@code h} above the paving.
 */
final class LobbyHall {
    /** Outer half width of a building, depth of its room and of the whole building. */
    static final int SIDE = 12, ROOM = 10, DEPTH = 12;
    /** Half width of the open front, height of the opening, layer of the room's ceiling. */
    static final int OPEN = 6, HIGH = 9, CEILING = 12;
    /** First column of the side mass (the room is u -7..7) and the middle of the side doors. */
    private static final int SIDE_ROOM = 7, DOOR_V = 4;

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

    /** Builds the shell of a hall and returns the local writer for the furnishings. */
    static Local shell(LobbyCanvas c, Frame f) {
        Local l = new Local(c, f);
        // Clear what the ring wall left in front of and inside the hall.
        for (int u = -SIDE - 2; u <= SIDE + 2; u++)
            for (int v = -8; v <= DEPTH + 1; v++) {
                if (l.radius(u, v) >= WALL_INNER) continue;
                for (int h = 1; h <= CEILING + 14; h++) l.set(u, v, h, LobbyCanvas.AIR);
            }
        if (f == ARMORY) forge(l);
        else if (f == COMPANIONS) glasshouse(l);
        else if (f == GUILD) tavern(l);
        else tower(l);
        return l;
    }

    /** The masses beside and behind the room, with a panelled wall towards it. */
    private static void mass(Local l, int top) {
        for (int u = -SIDE; u <= SIDE; u++)
            for (int v = 0; v <= DEPTH; v++) {
                if (l.radius(u, v) >= WALL_INNER) continue;
                boolean room = Math.abs(u) <= SIDE_ROOM && v <= ROOM;
                l.set(u, v, 0, COBBLE);
                if (room) continue;
                int k = Math.abs(u) > SIDE_ROOM ? v : u + SIDE_ROOM + 1;
                for (int h = 1; h <= top; h++)
                    l.set(u, v, h, h <= 2 ? OAK : k % 4 == 2 ? POST : h == 3 || h == 8 ? OAK : PLASTER);
            }
    }

    /** The open front: posts and a lintel with braces in the corners. */
    private static void front(Local l, int from) {
        for (int v = from; v <= 1; v++)
            for (int s : new int[] {-1, 1}) {
                l.fill(s * (OPEN + 1), v, 1, HIGH, v == from || v == 0 ? POST : PLASTER);
                l.set(s * (OPEN + 1), v, 1, COBBLE);
                l.set(s * OPEN, v, HIGH, l.stairs("dark_oak", s > 0 ? "right" : "left", true));
            }
        for (int v = 0; v <= 1; v++) for (int u = -OPEN - 1; u <= OPEN + 1; u++) l.set(u, v, HIGH + 1, OAK);
    }

    private static void lights(Local l) {
        for (int u : new int[] {-4, 4})
            for (int v : new int[] {3, 9}) {
                int h = CEILING + 6;
                while (h > 6 && !l.get(u, v, h).equals(LobbyCanvas.AIR)) h--;
                while (h < CEILING + 9 && l.get(u, v, h + 1).equals(LobbyCanvas.AIR)) h++;
                if (h > CEILING + 6) continue;
                for (; h > 10; h--) l.set(u, v, h, CHAIN);
                l.set(u, v, h, HANGING);
            }
        for (int u = -6; u <= 6; u += 4) if (l.get(u, 6, 8).equals(LobbyCanvas.AIR)) l.set(u, 6, 8, light(11));
    }

    // ------------------------------------------------------------------ the gunsmith

    /** A low house under one big rust-red roof, open to its rafters, with a deep gabled porch in the middle. */
    private static void forge(Local l) {
        int eaves = 9;
        mass(l, eaves);
        LobbyCraft.walls(l, -SIDE, SIDE, 0, DEPTH, 1, 4, eaves);
        LobbyCraft.gable(l, -SIDE, SIDE, 0, DEPTH, eaves, RUST, true);
        // The room is open up to the roof, with tie beams across it.
        for (int u = -SIDE_ROOM; u <= SIDE_ROOM; u++)
            for (int v = 0; v <= ROOM; v++)
                for (int h = 1; h < eaves + Math.min(v + 1, DEPTH + 1 - v) - 1; h++) l.set(u, v, h, LobbyCanvas.AIR);
        for (int u = -SIDE_ROOM; u <= SIDE_ROOM; u++) l.set(u, 9, HIGH + 1, LobbyCraft.beam(l, true));
        porch(l, 7, -3, eaves, RUST);
        front(l, -2);
        // Glowing pipes run from the coil along the front: the science under the soot.
        for (int s : new int[] {-1, 1}) {
            l.fill(s * 10, -1, 1, 7, COPPER);
            for (int h = 3; h <= 6; h += 3) l.set(s * 10, -1, h, SEA_LANTERN);
        }
        lights(l);
    }

    /** A gabled porch in front of the opening, {@code half} blocks wide either side, from {@code from} into the roof. */
    private static void porch(Local l, int half, int from, int eaves, Roof roof) {
        LobbyCraft.gable(l, -half, half, from + 1, 4, eaves, roof, false);
        // Open under the roof from the porch into the room.
        for (int u = -half + 1; u < half; u++)
            for (int v = 0; v <= 5; v++)
                for (int h = 1; h < eaves + half + 1 - Math.abs(u) - 1; h++)
                    if (v >= 2 || h <= HIGH) l.set(u, v, h, LobbyCanvas.AIR);
    }

    // ------------------------------------------------------------------ the companions

    /** Half axes of the glasshouse across the front, into the building and upwards, and its middle (v). */
    static final double GLASS_U = 12.4, GLASS_V = 9.2, GLASS_H = 13, GLASS_MIDDLE = 4.5;

    private static final int GLASS_FOOT = 3;

    private static boolean glass(int u, int v, int h) {
        double q = sq(u / GLASS_U) + sq((v - GLASS_MIDDLE) / GLASS_V);
        return q + sq(Math.max(0, h - GLASS_FOOT) / GLASS_H) <= 1;
    }

    private static double sq(double v) {
        return v * v;
    }

    /** A glass dome on a stone foot with copper ribs, trees inside, and a small green-roofed gatehouse in front. */
    private static void glasshouse(Local l) {
        for (int u = -13; u <= 13; u++)
            for (int v = -5; v <= 14; v++) {
                if (!glass(u, v, 0) || l.radius(u, v) >= WALL_INNER) continue;
                l.set(u, v, 0, GRASS);
                for (int h = 1; h <= GLASS_FOOT + GLASS_H; h++) {
                    if (!glass(u, v, h)) break;
                    boolean shell = !glass(u + 1, v, h)
                            || !glass(u - 1, v, h)
                            || !glass(u, v + 1, h)
                            || !glass(u, v - 1, h)
                            || !glass(u, v, h + 1);
                    if (!shell) {
                        l.set(u, v, h, LobbyCanvas.AIR);
                        continue;
                    }
                    double a = Math.atan2((v - GLASS_MIDDLE) / GLASS_V, u / GLASS_U) * 4 / Math.PI;
                    double wide = Math.hypot(u, v - GLASS_MIDDLE);
                    boolean rib = Math.abs(a - Math.rint(a)) * Math.PI / 4 * wide < .55 || h == 9;
                    l.set(u, v, h, h <= 2 ? STONE : h == GLASS_FOOT ? OAK : rib ? COPPER : "glass");
                }
            }
        // The lantern on top: a turquoise light in a copper cage.
        int middle = 4, top = GLASS_FOOT + (int) GLASS_H + 1;
        l.box(-1, middle - 1, top, 1, middle + 1, top, COPPER);
        l.box(-1, middle - 1, top + 1, 1, middle + 1, top + 1, CYAN_GLASS);
        l.set(0, middle, top + 1, SEA_LANTERN);
        l.box(-1, middle - 1, top + 2, 1, middle + 1, top + 2, COPPER);
        l.set(0, middle, top + 3, "lightning_rod[facing=up]");
        // The gatehouse.
        for (int v = -7; v <= -3; v++)
            for (int u = -7; u <= 7; u++) {
                l.set(u, v, 0, Math.abs(u) <= OPEN ? "mud_bricks" : COBBLE);
                boolean wall = Math.abs(u) == 7;
                l.fill(u, v, 1, 6, LobbyCanvas.AIR);
                if (wall) l.fill(u, v, 1, 6, v == -7 || v == -3 ? POST : STONE);
            }
        LobbyCraft.gable(l, -7, 7, -7, -3, 7, VERDIGRIS, false);
        for (int s : new int[] {-1, 1}) {
            l.set(s * OPEN, -7, 6, l.stairs("dark_oak", s > 0 ? "right" : "left", true));
            l.set(s * 5, -5, 6, HANGING);
            l.set(s * 5, -5, 7, OAK);
        }
        for (int u = -OPEN; u <= OPEN; u++) for (int v = -2; v <= 0; v++) l.fill(u, v, 1, 6, LobbyCanvas.AIR);
        for (int u = -8; u <= 8; u += 4) l.set(u, 6, 8, light(12));
        for (int u = -8; u <= 8; u += 8) l.set(u, 1, 7, light(12));
    }

    // ------------------------------------------------------------------ the guild

    /** A two-storey tavern: stone below, a jettied timber storey, a long teal roof with dormers and a round turret. */
    private static void tavern(Local l) {
        int eaves = 14;
        mass(l, eaves);
        LobbyCraft.walls(l, -SIDE, SIDE, 0, DEPTH, 1, 5, eaves);
        for (int u = -SIDE_ROOM; u <= SIDE_ROOM; u++)
            for (int v = 0; v <= ROOM; v++) {
                l.fill(u, v, 1, CEILING - 1, LobbyCanvas.AIR);
                l.set(u, v, CEILING, v % 4 == 2 ? LobbyCraft.beam(l, true) : OAK);
            }
        front(l, 0);
        // The upper storey stands one block out over the front.
        for (int u = -SIDE; u <= SIDE; u++) {
            l.set(u, -1, HIGH, l.stairs("dark_oak", "back", true));
            for (int h = HIGH + 1; h <= eaves; h++) {
                String block = LobbyCraft.timber(u + SIDE, 2 * SIDE, h - HIGH, eaves - HIGH, LobbyCraft.beam(l, true));
                l.set(u, -1, h, block);
                l.set(u, 0, h, block.equals(WARM_GLASS) ? SHROOMLIGHT : OAK);
            }
        }
        LobbyCraft.gable(l, -SIDE, SIDE, -1, DEPTH, eaves, TEAL, true);
        for (int s : new int[] {-1, 1}) {
            Local d = new Local(l.c(), new Frame(l.f().x(s * 7, 0), l.f().z(s * 7, 0), l.f().front()));
            for (int u = -2; u <= 2; u++)
                for (int h = eaves; h <= eaves + 3; h++) {
                    boolean window = Math.abs(u) <= 1 && h >= eaves + 1 && h <= eaves + 2;
                    d.set(u, 0, h, window ? WARM_GLASS : Math.abs(u) == 2 ? POST : OAK);
                    for (int v = 1; v <= 3; v++) d.set(u, v, h, window && v == 1 ? SHROOMLIGHT : PLASTER);
                }
            LobbyCraft.gable(d, -2, 2, 0, 4, eaves + 3, TEAL, false);
        }
        // The turret on the far corner.
        Frame f = l.f();
        double cx = f.x(10, 11), cz = f.z(10, 11);
        for (int x = (int) cx - 6; x <= cx + 6; x++)
            for (int z = (int) cz - 6; z <= cz + 6; z++) {
                if (Math.hypot(x - cx, z - cz) >= 4.6 || Math.hypot(x, z) >= WALL_INNER) continue;
                int u = f.u(x, z), v = f.v(x, z);
                boolean room = Math.abs(u) <= SIDE_ROOM && v <= ROOM;
                for (int h = room ? CEILING + 1 : 1; h <= 26; h++) {
                    boolean slit = (Math.rint(x - cx) == 0 || Math.rint(z - cz) == 0) && h >= 20 && h <= 22;
                    boolean face = Math.hypot(x - cx, z - cz) >= 3.6;
                    l.c().set(x, h, z, slit ? (face ? WARM_GLASS : SHROOMLIGHT) : h == 17 || h == 26 ? TRIM : STONE);
                }
            }
        LobbyCraft.cone(l.c(), cx, cz, 5.8, 27, 11, TEAL, SEA_LANTERN);
        chimney(l, -9, 9, eaves + 12);
        // Tables outside.
        for (int s : new int[] {-1, 1}) {
            l.set(s * 10, -4, 1, "dark_oak_fence");
            l.set(s * 10, -4, 2, slab(OAK_SLAB, false));
            l.set(s * 9, -4, 1, l.stairs("dark_oak", "left", false));
            l.set(s * 11, -4, 1, l.stairs("dark_oak", "right", false));
            l.set(s * 11, -2, 1, "barrel[facing=up,open=false]");
            l.set(s * 9, -2, 1, "barrel[facing=up,open=false]");
            l.set(s * 9, -2, 2, LANTERN);
        }
        lights(l);
    }

    static void chimney(Local l, int u, int v, int top) {
        l.box(u - 1, v - 1, CEILING + 1, u, v, top, STONE);
        l.box(u - 1, v - 1, top, u, v, top, TRIM);
        l.set(u, v, top + 1, "campfire[facing=north,lit=true,signal_fire=false]");
    }

    // ------------------------------------------------------------------ the challenges

    /** A stone hall with cut corners and battlements; out of its roof rises a round tower with a plum-coloured cone. */
    private static void tower(Local l) {
        int roof = CEILING + 1;
        mass(l, CEILING);
        for (int u = -SIDE; u <= SIDE; u++)
            for (int v = 0; v <= DEPTH; v++) {
                if (l.radius(u, v) >= WALL_INNER) continue;
                int cut = Math.max(0, Math.abs(u) - 9) + Math.max(0, Math.max(3 - v, v - DEPTH + 3));
                if (cut > 4) {
                    l.fill(u, v, 1, roof, LobbyCanvas.AIR);
                    continue;
                }
                boolean face = Math.abs(u) == SIDE || v == 0 || v == DEPTH || cut >= 3;
                if (face) l.fill(u, v, 1, 2, COBBLE);
                if (face) l.fill(u, v, 3, CEILING, STONE);
                l.set(u, v, roof, TRIM);
                if (face && Math.floorMod(u + v, 4) < 2) l.set(u, v, roof + 1, STONE);
            }
        for (int u = -SIDE_ROOM; u <= SIDE_ROOM; u++)
            for (int v = 0; v <= ROOM; v++) {
                l.fill(u, v, 1, CEILING - 1, LobbyCanvas.AIR);
                l.set(u, v, CEILING, v % 4 == 2 ? LobbyCraft.beam(l, true) : SLATE);
            }
        // The front arch, dressed in slate with violet lights.
        for (int v = 0; v <= 1; v++)
            for (int u = -8; u <= 8; u++)
                for (int h = 1; h <= CEILING; h++) {
                    boolean open = under(u, h + .5, OPEN + .6, 4.6), ring = under(u, h + .5, OPEN + 1.8, 5.8);
                    if (open) l.set(u, v, h, LobbyCanvas.AIR);
                    else if (ring) {
                        boolean lamp = v == 0 && (Math.abs(u) == 7 && (h == 3 || h == 7) || u == 0);
                        l.set(u, v, h, lamp ? "amethyst_block" : SLATE);
                    } else l.set(u, v, h, h <= 2 ? COBBLE : STONE);
                }
        Frame f = l.f();
        int cx = f.x(0, 7), cz = f.z(0, 7);
        LobbyCraft.drum(l.c(), cx, cz, 5.6, roof + 1, 26);
        for (int x = cx - 7; x <= cx + 7; x++)
            for (int z = cz - 7; z <= cz + 7; z++) {
                double r = Math.hypot(x - cx, z - cz);
                if (r >= 6.8) continue;
                int k = (int) Math.rint(Math.atan2(z - cz, x - cx) * 12 / Math.PI);
                for (int h = 27; h <= 33; h++) {
                    boolean post = k % 3 == 0 || h == 27 || h == 33;
                    boolean window = r >= 5.7 && h >= 29 && h <= 31 && (x == cx || z == cz);
                    l.c().set(x, h, z, window ? VIOLET_GLASS : post ? (h == 27 || h == 33 ? OAK : POST) : PLASTER);
                    if (r < 5.7 && r >= 4.6 && (x == cx || z == cz) && h >= 29 && h <= 31)
                        l.c().set(x, h, z, SEA_LANTERN);
                }
                if (r >= 4.5 && r < 5.6 && (x == cx || z == cz))
                    for (int h = 19; h <= 21; h++) l.c().set(x, h, z, VIOLET_GLASS);
                if (r >= 3.5 && r < 4.5 && (x == cx || z == cz))
                    for (int h = 19; h <= 21; h++) l.c().set(x, h, z, SEA_LANTERN);
            }
        LobbyCraft.cone(l.c(), cx, cz, 8, 34, 15, PLUM, "amethyst_block");
        // The portal on the back wall, over the cups.
        for (int u = -4; u <= 4; u++)
            for (int h = 3; h <= 11; h++) {
                double r = Math.hypot(u, h - 7);
                if (r >= 4.4) continue;
                boolean rim = r >= 3.3;
                l.set(u, ROOM + 1, h, rim ? ((u + h) % 3 == 0 ? "crying_obsidian" : SLATE) : VIOLET_GLASS);
                if (!rim) l.set(u, DEPTH, h, "pearlescent_froglight[axis=y]");
                l.set(u, DEPTH + 1, h, SLATE); // hides the light from outside
            }
        // Two pylons before the entrance.
        for (int s : new int[] {-1, 1}) {
            l.box(s * 10 - 1, -4, 1, s * 10 + 1, -2, 1, SLATE);
            for (int h = 2; h <= 7; h++) l.set(s * 10, -3, h, h % 3 == 1 ? "amethyst_block" : SLATE);
            l.set(s * 10, -3, 8, "end_rod[facing=up]");
        }
        lights(l);
    }

    /** Whether (u, h) lies in an opening of half width {@code a}: straight up to 7, then an arch rising {@code b}. */
    private static boolean under(double u, double h, double a, double b) {
        return Math.abs(u) < a && h < 7 + b * Math.sqrt(1 - sq(u / a));
    }

    // ------------------------------------------------------------------ side doors

    /** A door five blocks wide in each flank, framed in timber (in the glasshouse only a frame in the glass). */
    static void doors(Local l) {
        for (int s : new int[] {-1, 1})
            for (int au = SIDE_ROOM; au <= SIDE + 2; au++)
                for (int dv = -3; dv <= 3; dv++) {
                    int u = s * au, v = DOOR_V + dv, d = Math.abs(dv);
                    if (l.radius(u, v) >= WALL_INNER - 1) continue;
                    boolean wall = au > SIDE_ROOM && au <= SIDE && (l.f() != COMPANIONS || au >= SIDE - 1);
                    if (d == 3) {
                        if (wall) l.fill(u, v, 1, 5, au == SIDE || au == SIDE_ROOM + 1 ? POST : STONE);
                        continue;
                    }
                    if (l.f() != COMPANIONS || au >= SIDE - 1) l.set(u, v, 0, "mud_bricks");
                    if (au > SIDE_ROOM || !l.get(u, v, 1).contains("bookshelf")) l.fill(u, v, 1, 5, LobbyCanvas.AIR);
                    if (!wall) continue;
                    l.set(u, v, 6, d == 0 && au % 2 == 0 ? SHROOMLIGHT : OAK);
                }
    }

    private LobbyHall() {}
}
