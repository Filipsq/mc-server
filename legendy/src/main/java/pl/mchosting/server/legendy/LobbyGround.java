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
        for (int h = -3; h <= -1; h++) c.set(x, h, z, walled ? CALCITE : "dirt");
        c.set(x, 0, z, walled ? STONE_BRICKS : GRASS);
    }

    // ------------------------------------------------------------------ the square

    private static void square(LobbyCanvas c, int x, int z, double r) {
        c.set(x, 0, z, paving(x, z, r));
    }

    /** Block of the square's paving at a position. */
    static String paving(int x, int z, double r) {
        if (r < ROSE + .5) return rose(x, z, r);
        String emblem = PlazaMosaic.emblem(x, z);
        if (emblem != null) return emblem;
        String road = road(x, z, r);
        if (road != null) return road;
        // White terraces broken up by inlaid turquoise and copper borders.
        double ring = (r - ROSE) / 12;
        double ray = focusAngle(x, z) * 12 / Math.PI;
        boolean spoke = Math.abs(ray - Math.rint(ray)) * Math.PI * r / 12 < .46;
        double seam = Math.abs(ring - Math.rint(ring)) * 12;
        if (seam < .55) return spoke ? SEA_LANTERN : COPPER;
        if (seam < 1.4) return "prismarine_bricks";
        if (spoke) return CHISELED;
        return (int) Math.floor(ring) % 2 == 0 ? SMOOTH : QUARTZ;
    }

    /**
     * The roads: north-south 9 blocks wide from the gate to the hatchery's alley, east-west 7 wide to the forge and the druid
     * garden, and 5 wide on the diagonals to the guild and the challenges. A lighter surface (quartz bricks) with a
     * border in the colour of the destination and lamps at regular intervals.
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
        String trim = half == ROAD_MAIN
                ? "cyan_concrete"
                : half == ROAD
                        ? (x < 0 ? "orange_concrete" : "lime_concrete")
                        : (x < 0 ? "light_blue_concrete" : "magenta_concrete");
        if (across > half - 1) return Math.floorMod(along, 8) == 4 ? SEA_LANTERN : CUT;
        if (across > half - 2) return Math.floorMod(along, 8) == 4 ? GOLD : trim;
        if (across < .6 && Math.floorMod(along, 6) == 0) return CHISELED;
        return QUARTZ_BRICKS;
    }

    /** Eight two-tone petals, a luminous border and golden compass points. */
    static String rose(int x, int z, double r) {
        double angle = Math.atan2(x, -z) / (Math.PI / 4);
        int petal = Math.floorMod((int) Math.round(angle), 8);
        double lateral = Math.abs(angle - Math.rint(angle));
        if (r >= ROSE - 1) return lateral < .07 ? SEA_LANTERN : PlazaMosaic.INK;
        if (r >= ROSE - 2) return lateral < .1 ? GOLD : COPPER;
        if (r < 7.7) return CUT;
        double edge = Math.abs(r - 10.25) / 4.5 + lateral * 2.35;
        if (edge < .26) return SEA_LANTERN;
        if (edge < .82) return PlazaMosaic.PETALS[petal];
        if (edge < 1.12) return PlazaMosaic.INK;
        if (lateral > .43 && r < 13.5) return GOLD;
        return QUARTZ;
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
