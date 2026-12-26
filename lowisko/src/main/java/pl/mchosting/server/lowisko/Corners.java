package pl.mchosting.server.lowisko;

/**
 * The four green islands between the streets of a {@link Lagoon}, each something to find on a walk: a lighthouse to climb, a garden, a
 * wreck and a beach. Wooden ways lead there from all sides, which makes them the shortest way around the corners, too.
 */
final class Corners {

    private static final int DECK = Harbour.DECK;
    private static final int SEA = Harbour.SEA;
    private static final int FAR = Lagoon.CORNER;

    private static final String LOG = "spruce_log[axis=y]";
    private static final String POST = "spruce_fence";

    private Corners() {}

    static void build(Site site) {
        for (int x : new int[] {-1, 1}) {
            for (int z : new int[] {-1, 1}) {
                ways(site, x, z);
            }
        }
        lighthouse(site.moved(-FAR, -FAR));
        garden(site.moved(FAR, -FAR));
        wreck(site.moved(-FAR, FAR));
        beach(site.moved(FAR, FAR));
    }

    /** From the four streets around an island to its shore. */
    private static void ways(Site site, int sideX, int sideZ) {
        Site middle = site.moved(sideX * FAR, sideZ * FAR);
        int inner = FAR - Lagoon.STREET - Lagoon.HALF_STREET - 1;
        int outer = Lagoon.OUTER - Lagoon.HALF_STREET - 1 - FAR;
        for (int turn = 0; turn < 4; turn++) {
            Side side = new Side(middle, turn);
            boolean out = turn == 0 && sideZ > 0
                    || turn == 2 && sideZ < 0
                    || turn == 1 && sideX > 0
                    || turn == 3 && sideX < 0;
            for (int z = out ? outer : inner; z >= 4; z--) {
                int floor = middle.floor(side.x(0, z), side.z(0, z));
                for (int x = -1; x <= 1; x++) {
                    if (floor >= DECK) {
                        // A path of trodden earth over the island.
                        int top = middle.floor(side.x(x, z), side.z(x, z));
                        if (top >= DECK) {
                            side.set(x, top, z, Harbour.chance(x + turn, z, 1331) < 0.75 ? "dirt_path" : "coarse_dirt");
                            side.set(x, top + 1, z, "air");
                        }
                        continue;
                    }
                    side.set(x, DECK, z, Streets.plank(side.x(x, z), side.z(x, z)));
                    if (x != 0 && z % 5 == 0) {
                        side.pile(x, z, DECK - 1, LOG);
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- the lighthouse

    /** A round tower with stairs inside and a gallery from which one sees the whole settlement. */
    private static void lighthouse(Site site) {
        int ground = site.floor(0, 0);
        int gallery = ground + 25;
        for (int y = ground - 2; y < gallery; y++) {
            int h = y - ground;
            // Above the foot the wall is four blocks from the middle on every side, so windows never stick out of it.
            double outer = h <= 2 ? 5.4 : 4.6;
            double inner = h <= 2 ? 4.25 : 3.7;
            for (int dx = -6; dx <= 6; dx++) {
                for (int dz = -6; dz <= 6; dz++) {
                    double away = Math.hypot(dx, dz);
                    if (away > outer) {
                        continue;
                    }
                    if (away > inner) {
                        boolean band = h >= 8 && h <= 12 || h >= 18 && h <= 22;
                        site.set(
                                dx,
                                y,
                                dz,
                                h <= 2
                                        ? Site.mix(
                                                dx, y, dz, 1333, "stone_bricks", "stone_bricks", "mossy_stone_bricks")
                                        : band ? "light_blue_concrete" : "white_concrete");
                    } else {
                        site.set(dx, y, dz, h <= 0 ? "spruce_planks" : "air");
                    }
                }
            }
        }
        // The stairs wind around a pillar with lamps in it.
        for (int y = ground + 1; y < gallery; y++) {
            site.set(0, y, 0, Math.floorMod(y - ground, 6) == 4 ? "sea_lantern" : "stripped_spruce_log[axis=y]");
        }
        int steps = (gallery - ground) * 2;
        for (int i = 0; i < steps; i++) {
            // Half a block up, about twelve degrees around.
            double angle = Math.toRadians(90 + i * 15);
            int y = ground + 1 + i / 2;
            for (double out = 1; out <= 3.9; out += 0.45) {
                int dx = (int) Math.round(Math.cos(angle) * out);
                int dz = (int) Math.round(Math.sin(angle) * out);
                if (dx == 0 && dz == 0 || Math.hypot(dx, dz) > 3.7) {
                    continue;
                }
                if (y >= gallery) {
                    continue;
                }
                site.set(dx, y, dz, Plan.slab("spruce", i % 2 != 0));
            }
        }
        // The door to the south, and windows that look around on the way up.
        for (int h = 1; h <= 3; h++) {
            for (int dz = 4; dz <= 6; dz++) {
                for (int dx = -1; dx <= 1; dx++) {
                    if (h < 3 || dx == 0) {
                        site.set(dx, ground + h, dz, "air");
                    }
                }
            }
        }
        for (int dx = -1; dx <= 1; dx++) {
            site.set(dx, ground, 5, "spruce_planks");
        }
        for (int[] window : new int[][] {{4, 0, 6}, {-4, 0, 10}, {0, -4, 14}, {4, 0, 18}, {0, 4, 12}, {-4, 0, 21}}) {
            for (int i = 0; i <= 1; i++) {
                site.set(window[0], ground + window[2] + i, window[1], "light_blue_stained_glass");
            }
        }
        site.round(0, gallery - 1, 0, 4.2, 6.2, "polished_andesite");
        site.round(0, gallery, 0, 5.6, 6.6, "iron_bars");
        site.round(0, gallery, 0, 5.1, 5.5, "air");
        for (int h = 0; h <= 4; h++) {
            for (int i = 0; i < 8; i++) {
                double angle = Math.toRadians(22.5 + i * 45);
                site.set(
                        (int) Math.round(Math.cos(angle) * 3.4),
                        gallery + h,
                        (int) Math.round(Math.sin(angle) * 3.4),
                        "stripped_dark_oak_log[axis=y]");
            }
        }
        site.box(0, gallery, 0, 0, gallery + 3, 0, "sea_lantern");
        for (int h = 0; h <= 4; h++) {
            site.round(0, gallery + 5 + h, 0, 0, 4.6 - h * 1.05, "dark_prismarine");
        }
        site.set(0, gallery + 10, 0, "lightning_rod[facing=up,powered=false,waterlogged=false]");
        for (int side : new int[] {-1, 1}) {
            int top = site.floor(side * 3, 7);
            site.box(side * 3, top + 1, 7, side * 3, top + 2, 7, POST);
            site.set(side * 3, top + 3, 7, Plan.lantern(false));
        }
    }

    // ---------------------------------------------------------------- the garden

    /** Cherry trees around a white gazebo with a pond before it. */
    private static void garden(Site site) {
        int ground = site.floor(0, 0);
        site.round(0, ground, 0, 0, 4.4, "smooth_quartz");
        site.round(0, ground, 0, 3.4, 4.4, "cut_sandstone");
        for (int i = 0; i < 8; i++) {
            double angle = Math.toRadians(22.5 + i * 45);
            int dx = (int) Math.round(Math.cos(angle) * 3.9);
            int dz = (int) Math.round(Math.sin(angle) * 3.9);
            site.box(dx, ground + 1, dz, dx, ground + 4, dz, "quartz_pillar[axis=y]");
        }
        for (int h = 0; h <= 3; h++) {
            site.round(0, ground + 5 + h, 0, h == 0 ? 3.2 : 0, 5 - h * 1.4, h == 3 ? "gold_block" : "cherry_planks");
        }
        site.set(0, ground + 7, 0, "cherry_planks");
        site.set(0, ground + 5, 0, Plan.lantern(true));
        site.set(0, ground + 6, 0, "cherry_planks");
        for (int side : new int[] {-1, 1}) {
            for (int dz = -1; dz <= 1; dz++) {
                site.set(side * 2, ground + 1, dz, Plan.stairs("cherry", side < 0 ? "west" : "east", false, false));
            }
        }
        for (int[] at : new int[][] {{-7, -5, 5}, {7, -6, 6}, {-6, 6, 5}, {7, 5, 5}}) {
            tree(site, at[0], at[1], at[2]);
        }
        for (int dx = -11; dx <= 11; dx++) {
            for (int dz = -11; dz <= 11; dz++) {
                int top = site.floor(dx, dz);
                double kind = Harbour.chance(dx, dz, 1335);
                if (Math.hypot(dx, dz) > 4.9
                        && Math.min(Math.abs(dx), Math.abs(dz)) > 1
                        && top > SEA + 1
                        && kind < 0.42) {
                    site.soft(
                            dx,
                            top + 1,
                            dz,
                            kind < 0.12
                                    ? "pink_petals[facing=north,flower_amount=4]"
                                    : kind < 0.2
                                            ? "allium"
                                            : kind < 0.28
                                                    ? "lily_of_the_valley"
                                                    : kind < 0.34 ? "azure_bluet" : "short_grass");
                }
            }
        }
    }

    private static void tree(Site site, int x, int z, int trunk) {
        int up = site.floor(x, z) - DECK;
        Greens.cherry(new Side(site, 0), x, z, trunk, up);
    }

    // ---------------------------------------------------------------- the wreck

    /** An old fishing boat that the sea laid on the shore, overgrown, with a chest that has long been empty. */
    private static void wreck(Site site) {
        int ground = site.floor(0, 0);
        for (int i = -8; i <= 8; i++) {
            // Broad in the middle, pointed at the bow; it leans to one side.
            double part = (i + 8) / 16.0;
            double half = part < 0.7 ? 2.9 : 2.9 * Math.sqrt(Math.max(0, 1 - Math.pow((part - 0.7) / 0.32, 2)));
            int keel = ground - 1 + (part > 0.85 ? 1 : 0);
            for (int side : new int[] {-1, 1}) {
                for (int h = 0; h <= 3; h++) {
                    double lean = side > 0 ? 0.55 * h : 0.2 * h;
                    int across = (int) Math.round(side * (half * (0.55 + h * 0.15)) + lean);
                    if (h == 3 && Harbour.chance(i, side, 1337) < 0.4 || h == 2 && i > -4 && i < 0 && side > 0) {
                        continue;
                    }
                    site.set(i, keel + h, across, h == 3 ? "stripped_spruce_log[axis=x]" : worn(i, h));
                }
            }
            for (int across = (int) Math.round(-half * 0.5); across <= Math.round(half * 0.55); across++) {
                site.set(i, keel, across, worn(i, across));
            }
            if (i % 4 == 0) {
                site.set(i, keel + 1, 0, "stripped_dark_oak_log[axis=z]");
            }
        }
        // The mast broke long ago.
        site.box(1, ground, 0, 1, ground + 5, 0, "stripped_spruce_log[axis=y]");
        site.beam(1, ground + 6, 0, 6, ground + 4, 5, 0.5, Site.of("stripped_spruce_log[axis=x]"));
        site.box(3, ground + 1, 3, 4, ground + 3, 3, "white_wool");
        site.set(-6, ground + 1, 0, "chest[facing=east,type=single,waterlogged=false]");
        site.set(-5, ground + 1, 1, "barrel[facing=up,open=false]");
        site.set(-3, ground, 5, "barrel[facing=east,open=false]");
        for (int i = 0; i < 40; i++) {
            int dx = (int) (Harbour.chance(i, 1, 1339) * 18 - 9);
            int dz = (int) (Harbour.chance(i, 2, 1339) * 10 - 5);
            int top = highest(site, dx, dz, ground);
            if (top > ground - 2) {
                site.set(dx, top + 1, dz, "moss_carpet");
            }
        }
        site.palm(-8, -7, 9, -3, -2);
        site.palm(7, -8, 8, 3, -2);
        site.palm(8, 7, 10, 2, 3);
    }

    private static int highest(Site site, int dx, int dz, int ground) {
        for (int y = ground + 4; y > ground - 2; y--) {
            String block = site.at(dx, y, dz);
            if (Joins.solid(block)) {
                return y;
            }
        }
        return ground - 2;
    }

    private static String worn(int x, int y) {
        return Site.mix(
                x, y, 0, 1341, "spruce_planks", "spruce_planks", "dark_oak_planks", "mossy_cobblestone", "oak_planks");
    }

    // ---------------------------------------------------------------- the beach

    /** White sand with sunshades and towels, and a small jetty to jump from. */
    private static void beach(Site site) {
        for (int dx = -14; dx <= 14; dx++) {
            for (int dz = -14; dz <= 14; dz++) {
                int top = site.floor(dx, dz);
                if (top >= SEA - 2) {
                    site.set(dx, top, dz, "sand");
                    site.set(dx, top + 1, dz, top + 1 <= SEA ? "water" : "air");
                }
            }
        }
        String[] colours = {"orange", "cyan", "pink", "yellow"};
        int[][] places = {{-5, -5}, {5, -4}, {-4, 5}, {5, 6}};
        for (int i = 0; i < places.length; i++) {
            int x = places[i][0];
            int z = places[i][1];
            int top = site.floor(x, z);
            site.box(x, top + 1, z, x, top + 3, z, POST);
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) <= 3) {
                        site.set(
                                x + dx,
                                top + 4,
                                z + dz,
                                Math.floorMod(dx, 2) == 0 ? colours[i] + "_wool" : "white_wool");
                    }
                }
            }
            for (int side : new int[] {-1, 1}) {
                for (int dz = 0; dz <= 1; dz++) {
                    int towel = site.floor(x + side, z + dz);
                    site.set(x + side, towel + 1, z + dz, colours[(i + (side > 0 ? 1 : 0)) % 4] + "_carpet");
                }
            }
        }
        site.palm(-9, 2, 9, -3, 1);
        site.palm(2, -9, 8, 1, -3);
        site.palm(9, 1, 10, 3, 1);
        site.palm(1, 9, 9, -1, 3);
        // A round bench around a fire in the middle.
        int ground = site.floor(0, 0);
        site.set(0, ground + 1, 0, "campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]");
        for (int[] way : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            for (int i = -1; i <= 1; i++) {
                int dx = way[0] * 3 + (way[0] == 0 ? i : 0);
                int dz = way[1] * 3 + (way[1] == 0 ? i : 0);
                if (i != 0) {
                    site.set(
                            dx,
                            site.floor(dx, dz) + 1,
                            dz,
                            "stripped_spruce_log[axis=" + (way[0] == 0 ? "x" : "z") + "]");
                }
            }
        }
    }
}
