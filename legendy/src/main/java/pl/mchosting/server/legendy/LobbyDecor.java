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
            c.fill(2, 3, x, z, PRISMARINE_WALL);
            c.set(x, 4, z, LANTERN);
        }
        for (int side : new int[] {-1, 1}) {
            // Low flowerbeds alongside the north walk. Keep the egg display visible above them.
            for (int z = -34; z <= -20; z++) {
                int dz = Math.abs(z + 27);
                int reach = dz == 7 ? 1 : dz >= 5 ? 2 : 3;
                for (int dx = -reach; dx <= reach; dx++) {
                    int x = side * (11 + dx);
                    if (Math.abs(dx) == reach || dz == 7) {
                        c.set(x, 0, z, COPPER);
                        c.set(x, 1, z, slab(QUARTZ_SLAB, false));
                    } else if (dx == 0 && dz <= 4) {
                        c.set(x, -1, z, SEA_LANTERN);
                        c.set(x, 0, z, "water");
                    } else {
                        c.set(x, 0, z, MOSS);
                        c.set(x, 1, z, dz % 3 == 0 ? "flowering_azalea" : side < 0 ? "cornflower" : "allium");
                    }
                }
            }
            terrace(c, side, PlazaMosaic.RING_X, PlazaMosaic.RING_Z);
            // Pocket gardens on the outer edge of the two guardian mosaics.
            terrace(c, side, 32, 14);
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

    /** The open side faces the centre. The canopy and seats stay out of the walking lanes. */
    private static void terrace(LobbyCanvas c, int side, int centre, int z) {
        int x = (centre + 10) * side;
        String wood = side < 0 ? "warped" : "cherry";
        String leaves = side < 0 ? BLOOM : "cherry_leaves[persistent=true]";
        for (int dz = -5; dz <= 5; dz++) {
            int bend = Math.abs(dz) > 3 ? -1 : 0;
            int edge = x + bend * side;
            int bed = edge + side;
            c.set(bed, 0, z + dz, MOSS);
            if (Math.abs(dz) == 5) {
                c.set(edge, 1, z + dz, CUT);
                c.set(edge, 2, z + dz, LANTERN);
                c.set(bed, 1, z + dz, AZALEA);
            } else if (Math.abs(dz) > 1) {
                c.set(edge, 1, z + dz, stairs(wood, facing(side, 0), false));
                c.set(bed, 1, z + dz, Math.abs(dz) == 3 ? BLOOM : AZALEA);
            } else {
                c.set(edge, 0, z + dz, QUARTZ_BRICKS);
                c.set(bed, 1, z + dz, "flowering_azalea");
            }
        }
        int trunk = x + 2 * side;
        c.set(trunk, 0, z, MOSS);
        c.fill(1, 5, trunk, z, side < 0 ? "stripped_spruce_log[axis=y]" : "cherry_log[axis=y]");
        for (int dx = -3; dx <= 3; dx++)
            for (int dz = -3; dz <= 3; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > 3.5) continue;
                int top = d < 1.6 ? 8 : d < 2.6 ? 7 : 6;
                for (int y = 5; y <= top; y++) {
                    if (y == 5 && (d < .5 || d > 2.8)) continue;
                    c.set(trunk + dx, y, z + dz, y == 5 && d < 2 ? AZALEA : leaves);
                }
            }
        for (int dz : new int[] {-2, 2}) {
            c.set(trunk, 5, z + dz, SHROOMLIGHT);
            c.set(trunk, 4, z + dz, HANGING);
        }
    }

    private LobbyDecor() {}
}
