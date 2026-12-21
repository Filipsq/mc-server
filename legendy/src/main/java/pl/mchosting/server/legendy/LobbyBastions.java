package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Colosseum.*;
import static pl.mchosting.server.legendy.LobbyPalette.*;

/**
 * The four bastions on the diagonals (Fiq's plan): square towers grown out of the ring wall, a little higher than it,
 * with a flat roof for the guardians of the regions and open sky over them for the dragon. Cobbled plinth with a battered
 * foot, dressed corners, cornices at the wall's heights, blind arched windows with banners on the outer faces, a
 * balustrade round the roof and lanterns on the corners.
 */
final class LobbyBastions {
    static void build(LobbyCanvas c) {
        for (Bastion b : BASTIONS) bastion(c, b);
    }

    private static void bastion(LobbyCanvas c, Bastion b) {
        int s = b.half(), top = b.top();
        for (int dx = -s - 1; dx <= s + 1; dx++)
            for (int dz = -s - 1; dz <= s + 1; dz++) {
                int x = b.x() + dx, z = b.z() + dz;
                int ax = Math.abs(dx), az = Math.abs(dz);
                if (ax > s || az > s) {
                    foot(c, x, z, dx, dz, s);
                    continue;
                }
                // Foundation: the island under the tower turns to stone, no deeper than the island.
                // Inside the ring wall the wall's own storeys stay, so its passage runs on through the bastion.
                boolean walled = Math.hypot(x, z) < WALL_RADIUS;
                if (!walled)
                    for (int h = -15; h <= 0; h++) if (!c.air(x, h, z)) c.set(x, h, z, h < -3 ? "stone" : STONE);
                boolean edge = ax == s || az == s, corner = ax >= s - 1 && az >= s - 1;
                for (int h = walled ? LobbyWall.TOP : 1; h < top; h++) c.set(x, h, z, wall(h, edge, corner, top));
                c.set(x, top, z, roof(dx, dz, s));
                for (int h = top + 1; h <= top + 6; h++) c.set(x, h, z, LobbyCanvas.AIR);
                if (edge) c.set(x, top + 1, z, corner ? TRIM : STONE_WALL);
                if (ax == s && az == s) {
                    c.set(x, top + 2, z, CARVED);
                    c.set(x, top + 3, z, LANTERN);
                }
            }
        windows(c, b);
    }

    /** One block outside the tower: a battered foot and the cornices standing out. */
    private static void foot(LobbyCanvas c, int x, int z, int dx, int dz, int s) {
        if (Math.hypot(x, z) < WALL_RADIUS + 1) return; // inside the ring wall
        String out = LobbyPalette.facing(Math.abs(dx) > s ? dx : 0, Math.abs(dz) > s ? dz : 0);
        boolean corner = Math.abs(dx) > s && Math.abs(dz) > s;
        c.set(x, 0, z, COBBLE);
        c.set(x, 1, z, COBBLE);
        c.set(x, 2, z, corner ? COBBLE : stairs("cobblestone", out, false));
        if (!corner) {
            c.set(x, 14, z, slab(STONE_SLAB, true));
            c.set(x, 25, z, slab(STONE_SLAB, true));
        }
    }

    private static String wall(int h, boolean edge, boolean corner, int top) {
        if (h <= 3) return COBBLE;
        if (!edge) return STONE;
        if (corner) return h == 14 || h == 25 ? CARVED : TRIM;
        if (h == 14 || h == 15 || h == 25 || h >= top - 1) return TRIM;
        return STONE;
    }

    /** The roof the guardian stands on: masonry framed in dressed stone, a carved stone in the middle. */
    private static String roof(int dx, int dz, int s) {
        int m = Math.max(Math.abs(dx), Math.abs(dz));
        if (m == 0) return CARVED;
        if (m == s - 1 || m == 3) return TRIM;
        return STONE;
    }

    /**
     * Two blind arched windows, one over the other, on each face that looks out of the wall, with a banner hanging in the
     * lower one.
     */
    private static void windows(LobbyCanvas c, Bastion b) {
        int s = b.half();
        int[][] faces = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] f : faces) {
            int fx = b.x() + f[0] * s, fz = b.z() + f[1] * s;
            if (Math.hypot(fx, fz) < WALL_RADIUS + 2) continue; // faces inside the ring wall
            String out = LobbyPalette.facing(f[0], f[1]);
            for (int t = -2; t <= 2; t++) {
                int x = fx + (f[1] != 0 ? t : 0), z = fz + (f[0] != 0 ? t : 0);
                int at = Math.abs(t);
                for (int[] w : new int[][] {{5, 10}, {17, 22}}) {
                    if (at == 2) {
                        for (int h = w[0]; h <= w[1]; h++) c.set(x, h, z, TRIM);
                        continue;
                    }
                    for (int h = w[0]; h <= w[1] - (at == 1 ? 1 : 0); h++) c.set(x, h, z, LobbyCanvas.AIR);
                    int bx = x - f[0], bz = z - f[1];
                    for (int h = w[0]; h <= w[1]; h++)
                        c.set(bx, h, bz, at == 0 && h > w[0] + 1 && h < w[1] ? SHROOMLIGHT : SLATE);
                    c.set(x, w[0] - 1, z, at == 0 ? CARVED : TRIM);
                    if (at == 0) c.set(x, w[1] + 1, z, CARVED);
                }
                if (t == 0) {
                    c.set(x, 9, z, banner(out));
                    c.set(x, 7, z, banner(out));
                }
                c.set(x + f[0], 4, z + f[1], slab(STONE_SLAB, true));
                c.set(x + f[0], 16, z + f[1], slab(STONE_SLAB, true));
            }
        }
    }

    private LobbyBastions() {}
}
