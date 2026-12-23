package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Colosseum.*;
import static pl.mchosting.server.legendy.LobbyPalette.*;

/**
 * The ground: the floating island under the Colosseum, the cobbled lanes and lawns of the square with one quiet star in
 * its middle, and the wooded hills outside the wall.
 */
final class LobbyGround {
    /** The lawns begin outside this circle; the ring lane in front of the halls and the eggs lies between the two. */
    static final double GREEN = 20.5, LANE_IN = 36.5, LANE_OUT = 46.5;

    static void build(LobbyCanvas c) {
        int s = Lobby.ISLAND;
        for (int x = -s; x <= s; x++)
            for (int z = -s; z <= s; z++) {
                double r = Math.hypot(x, z);
                if (r >= s) continue;
                island(c, x, z, r);
                if (r < WALL_INNER) square(c, x, z, r);
                else if (r >= WALL_RADIUS + 1) outside(c, x, z, r);
                else c.set(x, 0, z, COBBLE);
            }
        forest(c);
    }

    /** Deterministic noise in [0, 1) for a block and a salt. */
    static double noise(int x, int z, int salt) {
        long n = x * 73856093L ^ z * 19349663L ^ salt * 83492791L;
        n = (n ^ (n >>> 13)) * 0x5bd1e995L;
        return ((n ^ (n >>> 15)) & 0xFFFF) / 65536.0;
    }

    private static void island(LobbyCanvas c, int x, int z, double r) {
        boolean walled = r < WALL_RADIUS + 9;
        int depth = walled ? 15 : (int) Math.min(15, 4 + (Lobby.ISLAND - r) * .55 + noise(x, z, 5) * 2);
        for (int h = -depth; h <= -4; h++) c.set(x, h, z, noise(x, z, h) < .25 ? "andesite" : "stone");
        for (int h = -3; h <= -1; h++) c.set(x, h, z, walled ? "stone" : "dirt");
        c.set(x, 0, z, walled ? STONE : GRASS);
    }

    // ------------------------------------------------------------------ the square

    private static void square(LobbyCanvas c, int x, int z, double r) {
        if (r < ROSE + .5) {
            c.set(x, 0, z, rose(x, z, r));
            return;
        }
        if (!lawn(x, z)) {
            boolean kerb = lawn(x + 1, z) || lawn(x - 1, z) || lawn(x, z + 1) || lawn(x, z - 1);
            c.set(x, 0, z, kerb ? (noise(x, z, 30) < .25 ? "mossy_stone_bricks" : STONE) : paving(x, z));
            return;
        }
        c.set(x, -1, z, "dirt");
        c.set(x, 0, z, GRASS);
        meadow(c, x, z);
    }

    /** Grass and a few wild flowers in loose patches. */
    private static void meadow(LobbyCanvas c, int x, int z) {
        double n = noise(x, z, 3);
        if (n < .10) c.set(x, 1, z, "short_grass");
        else if (n < .16 && LobbyTexture.soft(x, 0, z, 81, 6) > .56)
            c.set(x, 1, z, n < .12 ? "oxeye_daisy" : n < .14 ? "cornflower" : "allium");
    }

    /** Whether a block of the square is lawn rather than a lane, a forecourt or the middle. */
    static boolean lawn(int x, int z) {
        double r = Math.hypot(x, z);
        if (r < GREEN || r > LANE_IN && r < LANE_OUT || r >= WALL_INNER - 1) return false;
        if (Math.abs(x) <= ROAD_MAIN && (z > 0 || r < LANE_OUT)) return false;
        if (Math.abs(z) <= ROAD && r < LANE_OUT + 14) return false;
        for (Frame hall : HALLS) {
            int u = hall.u(x, z), v = hall.v(x, z);
            if (Math.abs(u) <= LobbyHall.SIDE + 3 && v >= -5 && v <= LobbyHall.DEPTH) return false;
        }
        for (Frame hall : new Frame[] {GUILD, CHALLENGES}) {
            double tx = hall.x(), tz = hall.z() - 1, length = Math.hypot(tx, tz);
            double t = (x * tx + z * tz) / length, side = Math.abs(x * tz - z * tx) / length;
            if (t > 0 && t < length && side <= ROAD_DIAGONAL + .5) return false;
        }
        return true;
    }

    /** Old cobbles: close greys in soft patches, a little moss, a warm stone here and there. No strong contrasts. */
    static String paving(int x, int z) {
        double tone = LobbyTexture.soft(x, 0, z, 23, 6), n = noise(x, z, 29);
        if (n < .06) return tone > .5 ? "mossy_cobblestone" : "dripstone_block";
        if (tone > .55) return n < .55 ? STONE : n < .85 ? "andesite" : COBBLE;
        return n < .45 ? "andesite" : n < .8 ? COBBLE : "tuff";
    }

    /** One eight-pointed star of slate in pale stone, a slate ring and sixteen small turquoise lights. */
    static String rose(int x, int z, double r) {
        double angle = Math.atan2(x, -z) / (Math.PI / 4), lateral = Math.abs(angle - Math.rint(angle));
        if (r >= ROSE - .6) return SLATE;
        if (r >= ROSE - 1.7) {
            double sixteenth = angle * 2, off = Math.abs(sixteenth - Math.rint(sixteenth)) * Math.PI / 8 * r;
            return off < .5 ? SEA_LANTERN : TRIM;
        }
        if (r >= ROSE - 3) return SLATE;
        if (r > 7.7 && lateral * 2.3 < (ROSE - 3 - r) / 6.5) return SLATE;
        return LobbyTexture.soft(x, 0, z, 25, 4) > .52 ? PALE : TRIM;
    }

    // ------------------------------------------------------------------ outside the wall

    /** Height of the hills around the Colosseum: they start behind the wall's path and fall to the island's edge. */
    static int hill(int x, int z) {
        double r = Math.hypot(x, z);
        if (z > 0 && Math.abs(x) < 9) return 0;
        double rise = Math.min(1, Math.max(0, r - WALL_RADIUS - 4) / 12) * Math.min(1, Math.max(0, 100.5 - r) / 6);
        double road = z > 0 ? Math.min(1, (Math.abs(x) - 8) / 8.0) : 1;
        return (int) Math.round(rise * road * (2 + LobbyTexture.soft(x, 0, z, 91, 22) * 13));
    }

    private static void outside(LobbyCanvas c, int x, int z, double r) {
        if (z > 0 && Math.abs(x) <= ROAD_MAIN) {
            c.set(x, 0, z, paving(x, z));
            return;
        }
        if (r < WALL_RADIUS + 3) {
            c.set(x, 0, z, noise(x, z, 41) < .5 ? COBBLE : "coarse_dirt");
            return;
        }
        int top = hill(x, z);
        for (int h = 0; h < top; h++) c.set(x, h, z, h < top - 3 ? "stone" : "dirt");
        c.set(x, top, z, GRASS);
        double n = noise(x, z, 3);
        if (n < .1) c.set(x, top + 1, z, "short_grass");
        else if (n < .13) c.set(x, top + 1, z, "fern");
    }

    /** Spruces on the hills, clear of the bastions and the road to the gate. */
    private static void forest(LobbyCanvas c) {
        for (int gx = -96; gx <= 96; gx += 6)
            for (int gz = -96; gz <= 96; gz += 6) {
                int x = gx + (int) (noise(gx, gz, 51) * 5), z = gz + (int) (noise(gx, gz, 52) * 5);
                double r = Math.hypot(x, z);
                if (r < WALL_RADIUS + 6 || r > Lobby.ISLAND - 3 || z > 0 && Math.abs(x) < 11) continue;
                if (noise(gx, gz, 53) < .22) continue;
                boolean bastion = false;
                for (Bastion b : BASTIONS) bastion |= Math.max(Math.abs(x - b.x()), Math.abs(z - b.z())) < b.half() + 5;
                if (!bastion) spruce(c, x, hill(x, z), z, 9 + (int) (noise(gx, gz, 54) * 7));
            }
    }

    private static void spruce(LobbyCanvas c, int x, int ground, int z, int height) {
        for (int h = 1; h < height; h++) c.set(x, ground + h, z, "spruce_log[axis=y]");
        for (int h = 2; h <= height + 1; h++) {
            double reach = (height + 1.5 - h) / height * 3.7 * (h % 2 == 1 ? 1 : .68) + .35;
            for (int dx = -4; dx <= 4; dx++)
                for (int dz = -4; dz <= 4; dz++)
                    if (Math.hypot(dx, dz) <= reach && c.air(x + dx, ground + h, z + dz))
                        c.set(x + dx, ground + h, z + dz, "spruce_leaves[persistent=true]");
        }
    }

    private LobbyGround() {}
}
