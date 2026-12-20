package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LobbyPalette.*;

/** Lamp posts along the roads and hidden light over the square: warm light at night, nothing in front of the eggs. */
final class LobbyDecor {
    /** Lamp posts: beside the north-south road behind the spawn and on the south side of the east-west road. */
    static final int[][] LAMPS = {{-6, 48}, {6, 48}, {-6, 58}, {6, 58}, {-24, 5}, {24, 5}, {-38, 5}, {38, 5}};

    static void build(LobbyCanvas c) {
        for (int[] p : LAMPS) {
            int x = p[0], z = p[1];
            c.set(x, 1, z, CHISELED_TUFF);
            c.fill(2, 3, x, z, SANDSTONE_WALL);
            c.set(x, 4, z, LANTERN);
        }
        // Hidden light over the open square, so the night keeps a warm glow without posts in the way of the eggs.
        for (int x = -60; x <= 60; x += 8)
            for (int z = -60; z <= 60; z += 8) {
                int lx = x + 4, lz = z + 4;
                double r = Math.hypot(lx, lz);
                if (r > Colosseum.WALL_INNER - 4 || Colosseum.hatchery(lx, lz)) continue;
                if (c.air(lx, 1, lz) && c.air(lx, 2, lz) && !c.air(lx, 0, lz)) c.set(lx, 1, lz, light(12));
            }
    }

    private LobbyDecor() {}
}
