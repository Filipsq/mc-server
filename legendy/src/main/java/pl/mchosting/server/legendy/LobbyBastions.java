package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Colosseum.*;
import static pl.mchosting.server.legendy.LobbyPalette.*;

/**
 * The four bastions on the diagonals (Fiq's plan): square towers grown out of the ring wall, a little higher than it,
 * with a flat roof for the guardians of the regions and open sky over them for the dragon. Tuff plinth with a battered
 * foot, quartz corners, cornices at the wall's heights, blind arched windows with banners on the outer faces, a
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
                // Foundation: the island under the tower turns to stone and porcelain, no deeper than the island.
                // Inside the ring wall the wall's own storeys stay, so its passage runs on through the bastion.
                boolean walled = Math.hypot(x, z) < WALL_RADIUS;
                if (!walled)
                    for (int h = -15; h <= 0; h++) if (!c.air(x, h, z)) c.set(x, h, z, h < -3 ? "stone" : CALCITE);
                boolean edge = ax == s || az == s, corner = ax >= s - 1 && az >= s - 1;
                for (int h = walled ? LobbyWall.TOP : 1; h < top; h++) c.set(x, h, z, wall(h, edge, corner, top));
                c.set(x, top, z, roof(dx, dz, s));
                for (int h = top + 1; h <= top + 6; h++) c.set(x, h, z, LobbyCanvas.AIR);
                if (edge) c.set(x, top + 1, z, corner ? CUT : PRISMARINE_WALL);
                if (ax == s && az == s) {
                    c.set(x, top + 2, z, CHISELED);
                    c.set(x, top + 3, z, LANTERN);
                }
            }
        windows(c, b);
    }

    /** One block outside the tower: a battered tuff foot and the cornices standing out. */
    private static void foot(LobbyCanvas c, int x, int z, int dx, int dz, int s) {
        if (Math.hypot(x, z) < WALL_RADIUS + 1) return; // inside the ring wall
        String out = LobbyPalette.facing(Math.abs(dx) > s ? dx : 0, Math.abs(dz) > s ? dz : 0);
        boolean corner = Math.abs(dx) > s && Math.abs(dz) > s;
        c.set(x, 0, z, POLISHED_TUFF);
        c.set(x, 1, z, TUFF);
        c.set(x, 2, z, corner ? TUFF : stairs("tuff_brick", out, false));
        if (!corner) {
            c.set(x, 14, z, slab(SMOOTH_SLAB, true));
            c.set(x, 25, z, slab(CUT_SLAB, true));
        }
    }

    private static String wall(int h, boolean edge, boolean corner, int top) {
        if (h <= 3) return TUFF;
        if (!edge) return CALCITE;
        if (corner) return h == 14 || h == 25 ? CHISELED_QUARTZ : PILLAR;
        if (h == 14 || h == 15 || h == 25 || h >= top - 1) return CUT;
        return SMOOTH;
    }

    /** The roof the guardian stands on: smooth porcelain framed in cut porcelain, a chiseled rose in the middle. */
    private static String roof(int dx, int dz, int s) {
        int m = Math.max(Math.abs(dx), Math.abs(dz));
        if (m == 0) return CHISELED;
        if (m == s - 1 || m == 3) return CUT;
        return SMOOTH;
    }

    /**
     * Two blind arched windows, one over the other, on each face that looks out of the wall, with a banner hanging in the
     * lower one.
     */
    private static void windows(LobbyCanvas c, Bastion b) {
        String jewel = b.x() < 0
                ? (b.z() < 0 ? "purple_concrete" : "lime_concrete")
                : (b.z() < 0 ? "light_blue_concrete" : "orange_concrete");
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
                        for (int h = w[0]; h <= w[1]; h++) c.set(x, h, z, CUT);
                        continue;
                    }
                    for (int h = w[0]; h <= w[1] - (at == 1 ? 1 : 0); h++) c.set(x, h, z, LobbyCanvas.AIR);
                    int bx = x - f[0], bz = z - f[1];
                    for (int h = w[0]; h <= w[1]; h++) c.set(bx, h, bz, at == 0 && h == w[1] ? SEA_LANTERN : jewel);
                    c.set(x, w[0] - 1, z, at == 0 ? CHISELED : CUT);
                    if (at == 0) c.set(x, w[1] + 1, z, CHISELED_QUARTZ);
                }
                if (t == 0) {
                    c.set(x, 9, z, banner(out));
                    c.set(x, 7, z, banner(out));
                }
                c.set(x + f[0], 4, z + f[1], slab(CUT_SLAB, true));
                c.set(x + f[0], 16, z + f[1], slab(CUT_SLAB, true));
            }
        }
    }

    private LobbyBastions() {}
}
