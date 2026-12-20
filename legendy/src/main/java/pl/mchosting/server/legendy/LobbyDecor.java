package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LobbyPalette.*;

/** Lamp posts along the roads: warm light on the square at night without hiding anything from the spawn. */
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
    }

    private LobbyDecor() {}
}
