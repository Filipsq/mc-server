package pl.mchosting.server.lowisko;

import java.util.List;

/**
 * Zatopione Miasto: streets and lit windows deep under the keel, and above the waves the towers, the square on the roof
 * of the temple, a dome of glass with a garden and the king with his trident.
 */
final class Ruins implements Isle {

    static final int X = Island.MIASTO.x;
    static final int Z = Island.MIASTO.z;

    /** The streets of the city. */
    static final int STREET = Harbour.SEA - 20;

    private static final int SEA = Harbour.SEA;
    private static final int DECK = Harbour.DECK;

    /** How far the city reaches from its middle. */
    private static final int CITY = 74;

    /** Houses and streets repeat in squares of this size. */
    private static final int BLOCK = 17;

    @Override
    public int height(int x, int z) {
        int dx = x - X;
        int dz = z - Z;
        if (Math.abs(dx) > CITY + 14 || Math.abs(dz) > CITY + 14) {
            return NONE;
        }
        double away = Math.hypot(dx, dz) + (Harbour.noise(x, z, 8, 701) - 0.5) * 8;
        return away < CITY ? STREET : away < CITY + 8 ? STREET - 1 - (int) ((away - CITY) * 0.6) : NONE;
    }

    @Override
    public String ground(int x, int y, int z, int top) {
        if (y < top) {
            return "stone";
        }
        int dx = x - X;
        int dz = z - Z;
        boolean street = Math.floorMod(dx + 8, BLOCK) >= 12 || Math.floorMod(dz + 8, BLOCK) >= 12 || Math.abs(dz) < 7;
        double roll = Harbour.chance(x, z, 702);
        double sand = Harbour.noise(x, z, 7, 703);
        if (sand > 0.68 || top < STREET) {
            return roll < 0.7 ? "sand" : "gravel";
        }
        if (!street) {
            return roll < 0.5 ? "prismarine" : roll < 0.8 ? "stone_bricks" : "gravel";
        }
        boolean lamp = Math.floorMod(dx, 6) == 0 && Math.floorMod(dz, 6) == 0;
        return lamp ? "sea_lantern" : roll < 0.45 ? "prismarine_bricks" : roll < 0.75 ? "stone_bricks" : "prismarine";
    }

    @Override
    public void build(Plan plan) {
        Site site = new Site(plan, X, Z);
        houses(site);
        arches(site);
        plants(site);
        CityHeights.build(site);
        Statue.king(site.moved(48, -27));
        bubbles(site);
    }

    /** A double seam of houses under the water; none of them comes close to a keel. */
    private static void houses(Site site) {
        for (int row = -4; row <= 4; row++) {
            for (int column = -4; column <= 4; column++) {
                int cx = column * BLOCK - 2;
                int cz = row * BLOCK - 2;
                boolean temple = Math.abs(cx) < 24 && Math.abs(cz) < 21;
                if (temple || Math.hypot(cx, cz) > CITY - 9 || Math.abs(cz) < 12) {
                    continue;
                }
                int halfX = 4 + (int) (Harbour.chance(column, row, 711) * 2.4);
                int halfZ = 4 + (int) (Harbour.chance(column, row, 712) * 2.4);
                int tall = 5 + (int) (Harbour.chance(column, row, 713) * 8);
                house(site, cx, cz, halfX, halfZ, tall, Harbour.chance(column, row, 714));
            }
        }
    }

    private static void house(Site site, int cx, int cz, int halfX, int halfZ, int tall, double kind) {
        String wall = kind < 0.4 ? "prismarine_bricks" : kind < 0.75 ? "stone_bricks" : "dark_prismarine";
        String light = kind < 0.6 ? "ochre_froglight[axis=y]" : "sea_lantern";
        boolean broken = kind > 0.55;
        for (int dx = -halfX; dx <= halfX; dx++) {
            for (int dz = -halfZ; dz <= halfZ; dz++) {
                boolean edgeX = Math.abs(dx) == halfX;
                boolean edgeZ = Math.abs(dz) == halfZ;
                int x = X + cx + dx;
                int z = Z + cz + dz;
                int high = broken ? tall - (int) (Harbour.noise(x, z, 5, 721) * 6) : tall;
                if (!edgeX && !edgeZ) {
                    if (!broken) {
                        site.set(cx + dx, STREET + tall, cz + dz, "dark_prismarine");
                    }
                    continue;
                }
                boolean corner = edgeX && edgeZ;
                int run = edgeX ? dz : dx;
                boolean door = edgeZ && dz > 0 && Math.abs(dx) <= 1;
                for (int y = 1; y <= high; y++) {
                    if (door && y <= 3) {
                        continue;
                    }
                    boolean window = !corner && Math.floorMod(run, 3) == 1 && y % 5 >= 2 && y % 5 <= 3;
                    double worn = Harbour.chance(x + y, z - y, 722);
                    site.set(
                            cx + dx,
                            STREET + y,
                            cz + dz,
                            window && worn < 0.72
                                    ? light
                                    : corner || y == tall
                                            ? "dark_prismarine"
                                            : worn < 0.16 ? "mossy_stone_bricks" : worn < 0.3 ? "prismarine" : wall);
                }
            }
        }
        if (broken) {
            return;
        }
        // A roof with a ridge; it stays four blocks under the waves.
        for (int step = 0; step <= halfZ + 1 && STREET + tall + step < SEA - 4; step++) {
            for (int dx = -halfX - 1; dx <= halfX + 1; dx++) {
                for (int side : new int[] {-1, 1}) {
                    int dz = side * (halfZ + 1 - step);
                    site.set(
                            cx + dx,
                            STREET + tall + step,
                            cz + dz,
                            step % 2 == 0 ? "oxidized_cut_copper" : "oxidized_copper");
                }
                if (Math.abs(dx) == halfX) {
                    for (int dz = -(halfZ - step); dz <= halfZ - step; dz++) {
                        site.set(cx + dx, STREET + tall + step, cz + dz, dz == 0 ? light : wall);
                    }
                }
            }
        }
    }

    /** Gates over the great street, which runs from east to west through the middle of the city. */
    private static void arches(Site site) {
        for (int dx : new int[] {-62, -46, -30, 30, 46, 62}) {
            for (int side : new int[] {-1, 1}) {
                site.box(dx - 1, STREET + 1, side * 7, dx + 1, STREET + 9, side * 8, "prismarine_bricks");
                site.box(dx - 1, STREET + 10, side * 6, dx + 1, STREET + 10, side * 8, "dark_prismarine");
                site.box(dx - 1, STREET + 11, side * 4, dx + 1, STREET + 11, side * 6, "prismarine_bricks");
                site.set(dx, STREET + 6, side * 6, "sea_lantern");
            }
            site.box(dx - 1, STREET + 12, -4, dx + 1, STREET + 12, 4, "prismarine_bricks");
            site.box(dx, STREET + 13, -2, dx, STREET + 13, 2, "gold_block");
            site.set(dx, STREET + 11, 0, "sea_lantern");
        }
        for (int dx = -66; dx <= 66; dx += 8) {
            for (int side : new int[] {-5, 5}) {
                if (Math.abs(dx) > 22 && Math.floorMod(dx + 2, 16) != 0) {
                    site.box(dx, STREET + 1, side, dx, STREET + 3, side, "prismarine_wall");
                    site.set(dx, STREET + 4, side, "sea_lantern");
                }
            }
        }
    }

    private static void plants(Site site) {
        for (int dx = -CITY - 10; dx <= CITY + 10; dx++) {
            for (int dz = -CITY - 10; dz <= CITY + 10; dz++) {
                int x = X + dx;
                int z = Z + dz;
                int floor = site.floor(dx, dz);
                double roll = Harbour.chance(x, z, 731);
                if (floor > STREET || site.plan().drawn(x, floor + 1, z) != null || Math.abs(dz) < 6) {
                    continue;
                }
                if (roll < 0.05 && Harbour.noise(x, z, 9, 732) > 0.5) {
                    Shore.kelp(site.plan(), x, floor, z, STREET + 5 + (int) (roll * 220));
                } else if (roll > 0.94) {
                    site.set(dx, floor + 1, dz, "seagrass");
                } else if (roll > 0.925) {
                    site.set(dx, floor + 1, dz, "sea_pickle[pickles=4,waterlogged=true]");
                }
            }
        }
    }

    /** Air that still rises from the cellars. */
    private static void bubbles(Site site) {
        for (int[] spring : new int[][] {
            {-37, 24}, {-52, -14}, {36, 40}, {4, 55}, {-20, -38}, {38, -48}, {-60, 34}, {60, 18}, {-26, 58}
        }) {
            for (int[] place : new int[][] {{0, 0}, {1, 0}, {0, 1}}) {
                int dx = spring[0] + place[0];
                int dz = spring[1] + place[1];
                boolean free = true;
                for (int y = site.floor(dx, dz) + 1; y <= SEA; y++) {
                    String there = site.at(dx, y, dz);
                    free &= there.equals("water") || there.contains("kelp") || there.contains("sea");
                }
                if (free) {
                    site.set(dx, site.floor(dx, dz), dz, "magma_block");
                    site.box(dx, site.floor(dx, dz) + 1, dz, dx, SEA, dz, "bubble_column[drag=false]");
                }
            }
        }
    }

    @Override
    public List<Dock> docks() {
        return List.of(new Dock(Island.MIASTO, X + 23.5, DECK + 1, Z + 1.5, 0, X + 23.5, Z + 8.5, -90));
    }

    @Override
    public List<Stand> stands() {
        return List.of(
                new Stand(Role.RYBAK, Island.MIASTO, X - 8.5, DECK + 1, Z + 5.5, -90),
                new Stand(Role.WEDKARZ, Island.MIASTO, X - 8.5, DECK + 1, Z - 4.5, -90));
    }

    @Override
    public List<Harbour.Place> fishing() {
        return List.of(
                new Harbour.Place("end of the pier of the city", X + 27.5, DECK + 1, Z + 0.5, -90),
                new Harbour.Place("west steps of the temple", X - 13.5, DECK + 1, Z + 0.5, 90),
                new Harbour.Place("bridge between the towers", X + 6.5, SEA + 14, Z - 17.5, 180));
    }

    @Override
    public List<Sight> sights() {
        return List.of(
                new Sight(Island.MIASTO.id(), Island.MIASTO.label, Mark.WYSPA, X, Z, 105, 6000),
                new Sight("ogrod_kopula", "Ogród pod Kopułą", Mark.SKARB, X - 6, Z + 33, 10, 3000),
                new Sight("wieza_burz", "Wieża Burz", Mark.LATARNIA, X - 9, Z - 47, 8, 2500));
    }
}
