package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Colosseum.*;

/**
 * The two open stations of {@link Colosseum#STATIONS} and the fountain in the middle of the rose (Fiq 2026-12-21: the
 * small stands by the eggs stood in an odd place and the middle was dull). A station is a round plate in the paving
 * with a glowing ring, the tools in front and room at the back for the keeper's hologram ({@link Plaza}); the fountain
 * is a low stone basin with copper water bed, a column in the middle and four benches facing it. Nothing is walled
 * in: every part can be walked round.
 */
final class LobbyStands {
    static void build(LobbyCanvas c) {
        for (int i = 0; i < STATIONS.length; i++) station(c, i);
        fountain(c);
        rainbow(c);
    }

    /**
     * The altar of the rainbow egg: a slate plate inlaid in the road, ten lights under coloured glass, one for each
     * ultimate companion, and three low steps on every side of the block the egg comes down to.
     */
    private static void rainbow(LobbyCanvas c) {
        for (int dx = -RAINBOW_RADIUS; dx <= RAINBOW_RADIUS; dx++)
            for (int dz = -RAINBOW_RADIUS; dz <= RAINBOW_RADIUS; dz++) {
                double r = Math.hypot(dx, dz);
                if (r > RAINBOW_RADIUS + .5) continue;
                int x = RAINBOW.x() + dx, z = RAINBOW.z() + dz;
                for (int h = 1; h <= 8; h++) c.set(x, h, z, LobbyCanvas.AIR);
                c.set(x, 0, z, r > RAINBOW_RADIUS - .5 ? LobbyPalette.TRIM : LobbyPalette.SLATE);
            }
        for (int k = 0; k < LobbyPalette.RAINBOW.length; k++) {
            double a = 2 * Math.PI * k / LobbyPalette.RAINBOW.length;
            int x = RAINBOW.x() + (int) Math.round(3 * Math.sin(a)),
                    z = RAINBOW.z() - (int) Math.round(3 * Math.cos(a));
            c.set(x, -1, z, LobbyPalette.SEA_LANTERN);
            c.set(x, 0, z, LobbyPalette.RAINBOW[k] + "_stained_glass");
        }
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                c.set(
                        RAINBOW.x() + dx,
                        RAINBOW_TOP,
                        RAINBOW.z() + dz,
                        dx == 0 && dz == 0
                                ? "chiseled_deepslate"
                                : LobbyPalette.stairs(
                                        "polished_deepslate",
                                        dz != 0 ? dz > 0 ? "north" : "south" : dx > 0 ? "west" : "east",
                                        false));
    }

    private static void station(LobbyCanvas c, int index) {
        Point p = STATIONS[index];
        int reach = STATION_RADIUS + 2;
        // A round plate inlaid in the paving (flat, so it hides no egg from the spawn), with a copper ring and eight
        // lights; the tools stand on it.
        for (int dx = -reach; dx <= reach; dx++)
            for (int dz = -reach; dz <= reach; dz++) {
                double r = Math.hypot(dx, dz);
                if (r > STATION_RADIUS + 1.5) continue;
                int x = p.x() + dx, z = p.z() + dz;
                for (int h = 1; h <= 10; h++) c.set(x, h, z, LobbyCanvas.AIR);
                String floor;
                if (r > STATION_RADIUS + .5) floor = LobbyGround.paving(x, z);
                else if (r > STATION_RADIUS - .5) floor = LobbyPalette.SLATE;
                else if (r <= 1.5) floor = LobbyPalette.CARVED;
                else if (r > STATION_RADIUS - 1.5) {
                    double a = Math.atan2(dz, dx) / (Math.PI / 2);
                    floor = Math.abs(a - Math.rint(a)) * Math.PI / 2 * r < .5
                            ? LobbyPalette.SEA_LANTERN
                            : index == FORGE_STATION ? LobbyPalette.COPPER : "waxed_weathered_cut_copper";
                } else floor = index == FORGE_STATION ? "mud_bricks" : LobbyPalette.MOSS;
                c.set(x, 0, z, floor);
            }
        double[] f = stationFront(index);
        // Front: the tools, either side of the plate's axis; back: room for the keeper's hologram.
        int fx = (int) Math.round(f[0] * 2), fz = (int) Math.round(f[1] * 2);
        int sx = (int) Math.round(-f[1] * 1.5), sz = (int) Math.round(f[0] * 1.5);
        String across = LobbyPalette.facing(-f[1], f[0]);
        if (index == FORGE_STATION) {
            c.set(p.x() + fx + sx, 1, p.z() + fz + sz, "anvil[facing=" + across + "]");
            c.set(p.x() + fx - sx, 1, p.z() + fz - sz, "grindstone[face=floor,facing=" + across + "]");
        } else {
            c.set(p.x() + fx, 1, p.z() + fz, "enchanting_table");
            String back = LobbyPalette.facing(f[0], f[1]);
            int bx = (int) Math.round(f[0] * 2), bz = (int) Math.round(f[1] * 2);
            c.set(p.x() - bx + sx * 2, 1, p.z() - bz + sz * 2, "chiseled_bookshelf[facing=" + back + "]");
            c.set(p.x() - bx - sx * 2, 1, p.z() - bz - sz * 2, "chiseled_bookshelf[facing=" + back + "]");
        }
    }

    /** The fountain: stone rim (a slab to sit on), copper bed under the water, a column with a gold cap, four benches. */
    private static void fountain(LobbyCanvas c) {
        int reach = (int) FOUNTAIN + 1;
        for (int x = -reach; x <= reach; x++)
            for (int z = -reach; z <= reach; z++) {
                double r = Math.hypot(x, z);
                if (r > FOUNTAIN + .5) continue;
                if (r > FOUNTAIN - .5) {
                    c.set(x, 0, z, LobbyPalette.TRIM);
                    c.set(x, 1, z, LobbyPalette.slab(LobbyPalette.PALE_SLAB, false));
                } else if (r > 1.6) {
                    c.set(
                            x,
                            -1,
                            z,
                            (x == 0 || z == 0 || Math.abs(x) == Math.abs(z))
                                    ? LobbyPalette.SEA_LANTERN
                                    : r < 4 ? "prismarine" : LobbyPalette.COPPER);
                    c.set(x, 0, z, "water");
                } else {
                    c.set(x, 0, z, LobbyPalette.CARVED);
                    for (int h = 1; h < COLUMN; h++) c.set(x, h, z, r < .5 ? LobbyPalette.TRIM : "air");
                }
            }
        c.set(0, COLUMN, 0, LobbyPalette.GOLD);
        for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}})
            c.set(d[0], 1, d[1], LobbyPalette.stairs("stone_brick", LobbyPalette.facing(-d[0], -d[1]), false));
        // A crown of illuminated prismarine points below the sight line to the eggs.
        for (int[] d : new int[][] {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}}) {
            c.set(d[0], 1, d[1], LobbyPalette.SEA_LANTERN);
        }
        // A thin copper ring floats round the great crystal ({@link Plaza}), over the sight line to the eggs.
        for (int x = -6; x <= 6; x++)
            for (int z = -6; z <= 6; z++) {
                double r = Math.hypot(x, z);
                if (r >= 4.9 && r < 5.9)
                    c.set(
                            x,
                            10,
                            z,
                            x == 0 || z == 0 ? LobbyPalette.GOLD : LobbyPalette.slab("waxed_cut_copper_slab", false));
            }
        // Benches on the diagonals, facing the water, with a flowering azalea bush behind each.
        for (int[] d : new int[][] {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}}) {
            int bx = d[0] * 7, bz = d[1] * 7;
            c.set(bx + d[0], 1, bz, LobbyPalette.stairs("dark_oak", LobbyPalette.facing(d[0], 0), false));
            c.set(bx, 1, bz + d[1], LobbyPalette.stairs("dark_oak", LobbyPalette.facing(0, d[1]), false));
            c.set(bx + d[0], 1, bz + d[1], "flowering_azalea");
        }
    }

    private LobbyStands() {}
}
