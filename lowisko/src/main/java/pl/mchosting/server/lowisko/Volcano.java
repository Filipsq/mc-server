package pl.mchosting.server.lowisko;

import java.util.List;

/**
 * Wulkaniczna Grota: a dark mountain with a lake of fire on top. A tunnel leads from the sea in the east into the hall
 * under the crater, where the {@link ForgeVillage} lives around a hidden lagoon.
 */
final class Volcano implements Isle {

    static final int X = Island.WULKAN.x;
    static final int Z = Island.WULKAN.z;

    private static final int SEA = Harbour.SEA;
    private static final int DECK = Harbour.DECK;
    private static final int REACH = 100;

    /** Half the width of the mountain at the water, and its height without the crater. */
    private static final double FOOT = 70;

    private static final double PEAK = 64;
    private static final double CRATER = 8;

    /** The top of the lava in the crater. */
    static final int FIRE = SEA + 47;

    /** Half the width of the hall under the mountain and its height over the water. */
    static final double HALL = 30;

    private static final double HIGH = 24;

    /** Where the tunnel comes out of the rock. */
    private static final int MOUTH = 62;

    /** The ways of the fire down the slopes, as angles from the middle. */
    private static final double[] STREAMS = {-0.42, 0.62, 2.2, -1.9, 3.6};

    /** The middle of the tunnel, which bends a little: from outside one sees the glow but not the hall. */
    static double middle(int dx) {
        return 5 * Math.sin((Math.max(dx, 20) - 20) / 14.0);
    }

    @Override
    public int height(int x, int z) {
        int dx = x - X;
        int dz = z - Z;
        if (Math.abs(dx) > REACH || Math.abs(dz) > REACH) {
            return NONE;
        }
        double away = Math.hypot(dx, dz);
        if (away > REACH) {
            return NONE;
        }
        if (away < CRATER) {
            return FIRE - 1;
        }
        double angle = Math.atan2(dz, dx);
        double foot = FOOT + 5 * Math.sin(angle * 3 + 0.6) + 4 * Math.sin(angle * 7);
        double rough = Harbour.noise(x, z, 9, 601) - 0.5;
        double rise;
        if (away < foot) {
            // Ribs run down the slopes, deeper towards the foot.
            double rib = Math.sin(angle * 11 + Harbour.noise(x, z, 14, 602) * 4) * 2.6 * Math.min(1, away / 40);
            rise = PEAK * Math.pow(1 - away / foot, 1.5) + rib * (1 - away / foot) * 1.6 + rough * 5;
            rise = Math.max(rise, 0.4);
        } else {
            rise = (foot - away) * 0.62;
        }
        if (away < CRATER + 4) {
            rise = Math.max(rise, FIRE + 2 - SEA + rough * 5);
        }
        // The rock over the mouth of the tunnel.
        double beside = Math.abs(dz - middle(dx));
        double spur = 29
                * Site.smooth((MOUTH + 1.5 - dx + rough * 3) / 5)
                * Site.smooth((27 - beside + rough * 7) / 13)
                * (dx > 20 ? 1 : 0);
        if (spur > 1) {
            rise = Math.max(rise, spur);
        }
        return rise < -20 ? NONE : SEA + (int) Math.floor(rise);
    }

    @Override
    public String ground(int x, int y, int z, int top) {
        if (top <= SEA + 2 && y == top) {
            double kind = Harbour.noise(x, z, 4, 611);
            return top < SEA - 1
                    ? kind > 0.72 ? "magma_block" : kind < 0.4 ? "blackstone" : "smooth_basalt"
                    : kind < 0.62 ? "black_concrete_powder" : "gray_concrete_powder";
        }
        return rock(x, y, z);
    }

    @Override
    public void build(Plan plan) {
        Site site = new Site(plan, X, Z);
        site.faces(-REACH, -REACH, REACH, REACH, SEA - 10, Volcano::slope);
        streams(site);
        site.round(0, FIRE, 0, 0, CRATER - 0.01, "lava[level=0]");
        columns(site);
        life(site);
        Hollow hollow = hall(site);
        ForgeVillage.build(site, hollow);
        gate(site);
    }

    static String rock(int x, int y, int z) {
        int band = Math.floorMod(y + (int) (Harbour.noise(x, z, 9, 612) * 6), 11);
        double roll = Harbour.chance(x + y * 3, z - y, 613);
        if (band < 3) {
            return roll < 0.6 ? "smooth_basalt" : "basalt[axis=y]";
        }
        return band < 8 ? roll < 0.75 ? "blackstone" : "smooth_basalt" : roll < 0.6 ? "deepslate[axis=y]" : "tuff";
    }

    private static String slope(int x, int y, int z) {
        int top = Sea.floor(x, z);
        return top <= SEA + 2 && y == top ? null : rock(x, y, z);
    }

    /** Cracks full of fire from the rim down to the sea. */
    private static void streams(Site site) {
        for (double stream : STREAMS) {
            for (double away = CRATER + 1; away < 66; away += 0.4) {
                double angle = stream + Math.sin(away * 0.16 + stream * 5) * 0.12 + Math.sin(away * 0.43) * 0.03;
                int dx = (int) Math.round(Math.cos(angle) * away);
                int dz = (int) Math.round(Math.sin(angle) * away);
                if (dx > 30 && Math.abs(dz - middle(dx)) < 26) {
                    break;
                }
                for (int side = 0; side <= (away < 34 ? 1 : 0); side++) {
                    int px = dx + (Math.abs(Math.sin(angle)) > 0.7 ? side : 0);
                    int pz = dz + (Math.abs(Math.sin(angle)) > 0.7 ? 0 : side);
                    int top = site.floor(px, pz);
                    int low = Math.min(
                            Math.min(site.floor(px + 1, pz), site.floor(px - 1, pz)),
                            Math.min(site.floor(px, pz + 1), site.floor(px, pz - 1)));
                    for (int y = Math.max(low, top - 12); y <= top; y++) {
                        site.set(px, y, pz, Harbour.chance(px + y, pz, 621) < 0.2 ? "shroomlight" : "magma_block");
                    }
                }
            }
        }
    }

    /** Pillars of basalt on both sides of the mouth, like the pipes of an organ. */
    private static void columns(Site site) {
        for (int dx = 48; dx <= 82; dx++) {
            for (int dz = -36; dz <= 40; dz++) {
                double beside = Math.abs(dz - middle(dx));
                if (beside < 13 || beside > 33) {
                    continue;
                }
                int cellX = Math.floorDiv(dx + Math.floorMod(Math.floorDiv(dz, 3), 2), 3);
                int cellZ = Math.floorDiv(dz, 3);
                double tall = 17
                        - Math.abs(beside - 17) * 0.8
                        - Math.max(0, dx - 60) * 0.95
                        + (Harbour.chance(cellX, cellZ, 631) - 0.5) * 9;
                int top = SEA + (int) tall;
                if (tall < -2 || top <= site.floor(dx, dz) || Harbour.chance(cellX, cellZ, 632) < 0.12) {
                    continue;
                }
                for (int y = Math.max(site.floor(dx, dz) + 1, SEA - 9); y <= top; y++) {
                    site.set(dx, y, dz, y == top ? "smooth_basalt" : "basalt[axis=y]");
                }
                for (int y = site.floor(dx, dz) + 1; y < SEA - 9; y++) {
                    site.set(dx, y, dz, "blackstone");
                }
            }
        }
    }

    /** Burnt trees and glowing stones on the beaches. */
    private static void life(Site site) {
        for (int dx = -80; dx <= 80; dx++) {
            for (int dz = -80; dz <= 80; dz++) {
                int top = site.floor(dx, dz);
                double roll = Harbour.chance(X + dx, Z + dz, 641);
                if (top > SEA && top <= SEA + 9 && roll < 0.007 && !(dx > 30 && Math.abs(dz - middle(dx)) < 34)) {
                    int tall = 3 + (int) (roll * 700);
                    site.box(dx, top + 1, dz, dx, top + tall, dz, "stripped_dark_oak_log[axis=y]");
                    int way = roll < 0.0035 ? 1 : -1;
                    site.set(dx + way, top + tall - 1, dz, "stripped_dark_oak_log[axis=x]");
                    site.set(dx + 2 * way, top + tall, dz, "stripped_dark_oak_log[axis=y]");
                    site.set(dx, top + tall - 2, dz + way, "stripped_dark_oak_log[axis=z]");
                } else if (top < SEA - 2 && top > SEA - 14 && roll > 0.985 && Math.abs(dz) > 30) {
                    site.set(dx, top + 1, dz, "sea_pickle[pickles=3,waterlogged=true]");
                }
            }
        }
    }

    /** Whether a place under the mountain is part of the lagoon. */
    static boolean lagoon(int dx, int dz) {
        return dx > -11 && Math.hypot(dx - 2, dz) < 22.5;
    }

    private static Hollow hall(Site site) {
        Hollow hollow = new Hollow(site, -40, SEA - 9, -40, 92, SEA + 32, 40);
        for (int dx = -31; dx <= 31; dx++) {
            for (int dz = -31; dz <= 31; dz++) {
                double away = Math.hypot(dx, dz) + (Harbour.noise(X + dx, Z + dz, 5, 651) - 0.5) * 3;
                if (away >= HALL) {
                    continue;
                }
                int roof = SEA + (int) Math.max(HIGH * Math.sqrt(1 - Math.pow(away / HALL, 2)), 6);
                hollow.dig(
                        dx,
                        lagoon(dx, dz) ? SEA - 6 - (int) (Harbour.noise(X + dx, Z + dz, 6, 652) * 2) : DECK + 1,
                        roof,
                        dz);
            }
        }
        for (int dx = 18; dx <= 90; dx++) {
            for (int side = -12; side <= 12; side++) {
                int dz = (int) Math.round(middle(dx)) + side;
                double wide = 12.3 + Math.max(0, dx - 54) * 0.12;
                double arch = 1 - Math.pow(side / wide, 2);
                if (arch <= 0) {
                    continue;
                }
                int roof = SEA + (int) (16.5 * Math.sqrt(arch) + Harbour.noise(X + dx, Z + dz, 5, 653));
                boolean path = side < -8 && dx <= MOUTH + 3;
                if (path) {
                    hollow.dig(dx, DECK + 1, Math.max(roof, DECK + 4), dz);
                } else if (dx <= MOUTH || roof > SEA) {
                    hollow.dig(dx, SEA - 6, Math.max(roof, SEA + 1), dz);
                }
            }
        }
        hollow.write((x, y, z) -> {
            double crack = Math.abs(Harbour.noise(x + y, z - y, 7, 654) - 0.5);
            if (crack < 0.022 && y > SEA - 3) {
                return "magma_block";
            }
            return y < SEA && Harbour.noise(x, z, 4, 655) > 0.7 ? "magma_block" : rock(x, y, z);
        });
        return hollow;
    }

    /** Two bowls of fire on pillars show the way in. */
    private static void gate(Site site) {
        for (int side : new int[] {-1, 1}) {
            int dx = MOUTH + 6;
            int dz = (int) Math.round(middle(dx)) + side * 14;
            Site post = site.moved(dx, dz);
            for (int y = post.floor(0, 0) + 1; y <= SEA + 9; y++) {
                boolean band = y == SEA + 2 || y == SEA + 8;
                post.round(
                        0, y, 0, 0, band ? 2.3 : 1.5, band ? "polished_blackstone_bricks" : "polished_basalt[axis=y]");
            }
            post.round(0, SEA + 10, 0, 0, 3.2, "polished_blackstone_bricks");
            post.round(0, SEA + 11, 0, 2.3, 3.2, "polished_blackstone_bricks");
            post.round(0, SEA + 11, 0, 0, 2.2, "shroomlight");
            for (int[] fire : new int[][] {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                post.set(
                        fire[0],
                        SEA + 12,
                        fire[1],
                        "campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]");
            }
        }
    }

    @Override
    public List<Dock> docks() {
        return List.of(new Dock(Island.WULKAN, X - 2.5, DECK + 1, Z - 6.5, 0, X - 2.5, Z + 0.5, -90));
    }

    @Override
    public List<Stand> stands() {
        return ForgeVillage.stands();
    }

    @Override
    public List<Harbour.Place> fishing() {
        return List.of(
                new Harbour.Place("end of the iron pier", X + 4.5, DECK + 1, Z - 7.5, -70),
                new Harbour.Place("south shore of the lagoon", X - 11.5, DECK + 1, Z + 12.5, -60),
                new Harbour.Place("path in the tunnel", X + 45.5, DECK + 1, Z - 4.5, -20));
    }

    @Override
    public List<Sight> sights() {
        return List.of(
                new Sight(Island.WULKAN.id(), Island.WULKAN.label, Mark.WYSPA, X, Z, 105, 2000),
                new Sight("kamienna_twarz", "Twarz Kowala", Mark.RUINY, X - 20, Z, 13, 900),
                new Sight("serce_wulkanu", "Serce Wulkanu", Mark.SKARB, X, Z + 38, 9, 1200));
    }
}
