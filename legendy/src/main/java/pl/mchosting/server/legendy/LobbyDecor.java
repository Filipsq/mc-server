package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LobbyPalette.*;

import pl.mchosting.server.legendy.Colosseum.Frame;
import pl.mchosting.server.legendy.LobbyHall.Local;

/**
 * What stands between the buildings: street lamps with a turquoise flame, trees beside the sight lines from the spawn to
 * the eggs (never on them), two cottages by the gate, flower beds and the gunsmith's power coil.
 */
final class LobbyDecor {
    /** Lamp posts along the lanes; none between the spawn and the eggs. */
    static final int[][] LAMPS = {
        {-6, 36}, {6, 36}, {-6, 48}, {6, 48}, {-6, 58}, {6, 58}, {-24, 5}, {24, 5}, {-34, 5}, {34, 5}
    };

    /** Trees: x, z, height of the trunk, crown (tenths of a block), 1 for a cherry. */
    private static final int[][] TREES = {
        {-25, 11, 7, 36, 0},
        {25, 11, 7, 36, 0},
        {-34, -9, 8, 30, 1},
        {34, -9, 8, 30, 1},
        {-15, 41, 8, 30, 1},
        {15, 41, 8, 30, 1},
        {-60, 25, 6, 32, 0},
        {60, 25, 6, 32, 0},
        {-34, 55, 6, 34, 0},
        {34, 55, 6, 34, 0},
        {-56, 33, 5, 28, 1},
        {57, 33, 5, 28, 0}
    };

    static void build(LobbyCanvas c) {
        for (int[] t : TREES) {
            boolean cherry = t[4] == 1;
            clear(c, t[0], t[1]);
            LobbyCraft.tree(
                    c,
                    t[0],
                    0,
                    t[1],
                    t[2],
                    t[3] / 10.0,
                    cherry ? "cherry_log[axis=y]" : "oak_log[axis=y]",
                    cherry ? CHERRY : LEAVES);
        }
        for (int s : new int[] {-1, 1}) LobbyCraft.cottage(new Local(c, new Frame(s * 23, 50, "north")), 5, 8, THATCH);
        coil(c, -53, 21);
        for (int[] p : LAMPS) {
            int x = p[0], z = p[1];
            c.set(x, 0, z, COBBLE);
            c.set(x, 1, z, STONE_WALL);
            c.fill(2, 4, x, z, OAK_FENCE);
            c.set(x, 5, z, SPIRIT);
        }
        beds(c);
        // Hidden light over the open square, so the night keeps a glow without posts in the way of the eggs.
        for (int x = -60; x <= 60; x += 8)
            for (int z = -60; z <= 60; z += 8) {
                int lx = x + 4, lz = z + 4;
                double r = Math.hypot(lx, lz);
                if (r > Colosseum.WALL_INNER - 4 || Colosseum.hatchery(lx, lz)) continue;
                if (c.air(lx, 1, lz) && c.air(lx, 2, lz) && !c.air(lx, 0, lz)) c.set(lx, 1, lz, light(11));
            }
    }

    /** Grass under a trunk, nothing on it. */
    private static void clear(LobbyCanvas c, int x, int z) {
        c.set(x, -1, z, "dirt");
        c.set(x, 0, z, GRASS);
    }

    /** Low flower beds beside the north walk; everything in them is lower than the eggs behind. */
    private static void beds(LobbyCanvas c) {
        for (int side : new int[] {-1, 1})
            for (int z = -33; z <= -22; z++)
                for (int dx = -2; dx <= 2; dx++) {
                    int x = side * (9 + dx);
                    boolean edge = Math.abs(dx) == 2 || z == -33 || z == -22;
                    c.set(x, 0, z, edge ? "mud_bricks" : MOSS);
                    double n = LobbyGround.noise(x, z, 83);
                    String flower =
                            n < .3 ? "allium" : n < .6 ? "azure_bluet" : n < .8 ? "cornflower" : "flowering_azalea";
                    c.set(x, 1, z, edge ? slab("mud_brick_slab", false) : flower);
                }
    }

    /** The coil that feeds the forge: turquoise glass and light in rings of copper, on a slate foot. */
    private static void coil(LobbyCanvas c, int cx, int cz) {
        for (int dx = -3; dx <= 3; dx++)
            for (int dz = -3; dz <= 3; dz++) {
                double r = Math.hypot(dx, dz);
                if (r < 3.4) c.fill(0, 1, cx + dx, cz + dz, SLATE);
                if (r < 2.5) c.set(cx + dx, 2, cz + dz, r > 1.5 ? slab("deepslate_tile_slab", false) : SLATE);
                for (int h = 3; h <= 14; h++) {
                    boolean ring = h % 3 == 2;
                    if (ring && r < 2.5) c.set(cx + dx, h, cz + dz, COPPER);
                    else if (r < .5) c.set(cx, h, cz, SEA_LANTERN);
                    else if (r < 1.5) c.set(cx + dx, h, cz + dz, CYAN_GLASS);
                }
            }
        c.set(cx, 15, cz, GOLD);
        c.set(cx, 16, cz, "lightning_rod[facing=up]");
    }

    private LobbyDecor() {}
}
