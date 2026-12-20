package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Colosseum.*;
import static pl.mchosting.server.legendy.LobbyPalette.*;

/**
 * The ground: the floating island under the Colosseum, the paving of the square with its compass rose and roads, and
 * the grass, path and cypresses outside the wall.
 */
final class LobbyGround {
    static void build(LobbyCanvas c) {
        int s = Lobby.ISLAND;
        for (int x = -s; x <= s; x++)
            for (int z = -s; z <= s; z++) {
                double r = Math.hypot(x, z);
                if (r >= s) continue;
                island(c, x, z, r);
                if (r < WALL_INNER) square(c, x, z, r);
                else if (r >= WALL_RADIUS + 1) outside(c, x, z, r);
                else c.set(x, 0, z, SMOOTH);
            }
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
        for (int h = -depth; h <= -4; h++) c.set(x, h, z, noise(x, z, h) < .25 ? ANDESITE : "stone");
        for (int h = -3; h <= -1; h++) c.set(x, h, z, walled ? SANDSTONE : "dirt");
        c.set(x, 0, z, walled ? STONE_BRICKS : GRASS);
    }

    // ------------------------------------------------------------------ the square

    private static void square(LobbyCanvas c, int x, int z, double r) {
        c.set(x, 0, z, paving(x, z, r));
    }

    /** Block of the square's paving at a position. */
    static String paving(int x, int z, double r) {
        if (r < ROSE + .5) return rose(x, z, r);
        String road = road(x, z, r);
        if (road != null) return road;
        // Large slabs of smooth sandstone, framed by thin lines of cut sandstone on a ring-and-ray pattern.
        double ring = (r - ROSE) / 8;
        if (Math.abs(ring - Math.rint(ring)) * 8 < .5 && r < WALL_INNER - 2) return CUT;
        double ray = focusAngle(x, z) / (2 * Math.PI) * 64;
        if (Math.abs(ray - Math.rint(ray)) * 2 * Math.PI * r / 64 < .5 && r > ROSE + 3 && r < WALL_INNER - 2)
            return CUT;
        return SMOOTH;
    }

    /**
     * The roads: north-south 9 blocks wide from the gate to the hatchery's alley, east-west 7 wide to the forge and the druid
     * garden, and 5 wide on the diagonals to the guild and the challenges. A lighter surface (quartz bricks) with a
     * border of cut sandstone and a chiseled stone every 8 blocks.
     */
    static String road(int x, int z, double r) {
        int u = Math.abs(x), v = Math.abs(z);
        double across = -1, half = 0;
        int along = 0;
        if (u <= ROAD_MAIN && (z > 0 || r < HatcheryLayout.FRONT - HatcheryLayout.ALLEY)) {
            across = u;
            half = ROAD_MAIN;
            along = z;
        } else if (v <= ROAD && u < ARMORY.x() * -1) {
            across = v;
            half = ROAD;
            along = x;
        } else {
            // Diagonal roads to the middle of the guild's and the challenges' fronts.
            for (Frame hall : new Frame[] {GUILD, CHALLENGES}) {
                double tx = hall.x(), tz = hall.z() - 1, length = Math.hypot(tx, tz);
                double t = (x * tx + z * tz) / length, side = Math.abs(x * tz - z * tx) / length;
                if (t > ROSE && t < length && side <= ROAD_DIAGONAL + .5) {
                    across = side;
                    half = ROAD_DIAGONAL + .5;
                    along = (int) Math.round(t);
                }
            }
        }
        if (across < 0) return null;
        if (across > half - 1) return Math.floorMod(along, 8) == 4 && across <= half ? CHISELED : CUT;
        return QUARTZ_BRICKS;
    }

    /**
     * The compass rose: an eight-pointed star of quartz and tuff on smooth sandstone, the north point the longest,
     * inside a ring of polished tuff and cut sandstone with small gold marks at the four quarters.
     */
    static String rose(int x, int z, double r) {
        double theta = focusAngle(x, z);
        if (r >= ROSE - 1) return POLISHED_TUFF;
        if (r >= ROSE - 2) {
            double q = theta / (Math.PI / 2);
            if (Math.abs(q - Math.rint(q)) * Math.PI / 2 * r < .55) return GOLD;
            double t = theta / (Math.PI / 16);
            return Math.abs(t - Math.rint(t)) * Math.PI / 16 * r < .5 ? CHISELED : CUT;
        }
        if (r >= ROSE - 2.8) return POLISHED_TUFF;
        if (Math.abs(r - 7) < .5) return CUT;
        String block = SMOOTH;
        double quarter = Math.PI / 2, eighth = Math.PI / 4;
        double main = Math.rint(theta / quarter) * quarter, diagonal = Math.floor(theta / quarter) * quarter + eighth;
        double along = r * Math.cos(theta - main), side = r * Math.sin(theta - main);
        double along2 = r * Math.cos(theta - diagonal), side2 = r * Math.sin(theta - diagonal);
        double length = Math.abs(main) < .1 ? ROSE - 1.2 : ROSE - 4;
        if (along > 0 && Math.abs(side) <= 2.5 * (1 - along / length) + .05)
            block = along > length - 3.2 && Math.abs(main) < .1 ? GOLD : side >= 0 ? QUARTZ : POLISHED_TUFF;
        else if (along2 > 0 && Math.abs(side2) <= 1.7 * (1 - along2 / 9.5) + .05)
            block = side2 >= 0 ? CUT : POLISHED_ANDESITE;
        if (r < .5) block = GOLD;
        return block;
    }

    // ------------------------------------------------------------------ outside the wall

    private static void outside(LobbyCanvas c, int x, int z, double r) {
        // The approach to the gate and a path of stone around the wall's foot.
        if (z > 0 && Math.abs(x) <= ROAD_MAIN + 1) {
            c.set(x, 0, z, Math.abs(x) == ROAD_MAIN + 1 ? CUT : QUARTZ_BRICKS);
            return;
        }
        if (r < WALL_RADIUS + 4) {
            c.set(x, 0, z, r < WALL_RADIUS + 3 ? POLISHED_ANDESITE : STONE_BRICKS);
            return;
        }
        // A ring of cypresses, away from the bastions and the road to the gate.
        double angle = Math.atan2(x, -z), step = Math.PI / 16;
        double near = Math.rint(angle / step) * step;
        double cx = 85 * Math.sin(near), cz = -85 * Math.cos(near);
        double d = Math.hypot(x - cx, z - cz);
        boolean bastion = Math.abs(Math.abs(Math.sin(near)) - Math.abs(Math.cos(near))) < .35;
        if (!bastion && !(cz > 0 && Math.abs(cx) < 14) && d < 2.2) {
            int top = 10 + (int) (noise((int) cx, (int) cz, 9) * 4);
            if (d < .6) c.fill(1, 2, x, z, "spruce_log[axis=y]");
            for (int h = 2; h <= top; h++)
                if (d < 1.9 - (h - 2) * 1.4 / (top - 1)) c.set(x, h, z, "spruce_leaves[persistent=true]");
            if (d < .6) c.set(x, top + 1, z, "spruce_leaves[persistent=true]");
            return;
        }
        double n = noise(x, z, 3);
        if (n < .08) c.set(x, 1, z, "short_grass");
        else if (n < .095) c.set(x, 1, z, "oxeye_daisy");
        else if (n < .105) c.set(x, 1, z, "cornflower");
    }

    private LobbyGround() {}
}
