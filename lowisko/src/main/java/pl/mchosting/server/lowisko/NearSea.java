package pl.mchosting.server.lowisko;

/** The places one passes on the first voyages, from the port to the bay and to the fjord. */
final class NearSea {

    static final OpenSea.Bank BONES = new OpenSea.Bank(-118, 96, 21, 10, 2.6, 0.5, "sand");
    static final OpenSea.Bank LIGHT = new OpenSea.Bank(-178, 66, 9, 9, 4, 0.9, "rock");
    static final OpenSea.Bank RING = new OpenSea.Bank(-150, -92, 15, 14, 3.6, 0.7, "grass");
    static final OpenSea.Bank ICE = new OpenSea.Bank(-232, -148, 15, 12, 2, 0.8, "ice");
    static final int SISTERS_X = -92;
    static final int SISTERS_Z = -98;

    private static final int SEA = Harbour.SEA;
    private static final String BONE = "bone_block[axis=y]";

    private NearSea() {}

    static void build(Plan plan) {
        bones(new Site(plan, BONES.x(), BONES.z()));
        light(new Site(plan, LIGHT.x(), LIGHT.z()));
        ring(new Site(plan, RING.x(), RING.z()));
        sisters(new Site(plan, SISTERS_X, SISTERS_Z));
        iceberg(new Site(plan, ICE.x(), ICE.z()));
    }

    /** What is left of a giant whale; one can walk through its ribs like through a church. */
    private static void bones(Site site) {
        for (int at = 0; at <= 34; at++) {
            // From the tail in the west to the neck in the east.
            int dx = at - 20;
            double part = at / 34.0;
            int y = SEA + 2 + (int) Math.round(8.5 * Math.sin(Math.min(1, part * 1.15) * Math.PI * 0.62));
            int dz = (int) Math.round(1.6 * Math.sin(part * 4));
            site.box(dx, y, dz, dx, y + 1, dz, "bone_block[axis=x]");
            if (at % 3 == 0) {
                site.set(dx, y + 2, dz, BONE);
            }
            if (at >= 9 && at <= 31 && at % 3 == 1) {
                double wide = 6.6 * Math.sin((at - 5) / 30.0 * Math.PI) + 0.6;
                for (int side : new int[] {-1, 1}) {
                    boolean broken = at == 16 && side == 1 || at == 25 && side == -1;
                    for (double turn = 0; turn <= (broken ? 0.8 : 1.75); turn += 0.1) {
                        int ribZ = dz + side * (int) Math.round(wide * Math.sin(turn));
                        int ribY = SEA + 1 + (int) Math.round((y - SEA - 1) * Math.cos(turn * 0.9));
                        site.set(dx, ribY, ribZ, BONE);
                    }
                }
            }
        }
        // The fin of the tail lies flat on the sand.
        for (int side : new int[] {-1, 1}) {
            site.beam(-20, SEA + 2, 0, -25, SEA + 1, side * 6, 0.5, Site.of("bone_block[axis=z]"));
            site.beam(-20, SEA + 2, 0, -23, SEA + 1, side * 6, 0.5, Site.of("bone_block[axis=z]"));
        }
        // The skull looks towards the port, its jaws half in the water.
        site.lump(18.5, SEA + 5.5, 0, 5, 3.6, 4.4, Site.of(BONE));
        for (int side : new int[] {-1, 1}) {
            site.beam(20, SEA + 5, side * 3, 31, SEA + 2.4, side, 1.1, Site.of("bone_block[axis=x]"));
            site.beam(18, SEA + 1.4, side * 4, 30, SEA + 0.6, side * 1.4, 0.9, Site.of("bone_block[axis=x]"));
            site.lump(19, SEA + 6, side * 4.2, 1.7, 1.5, 1.6, Site.of("air"));
            site.set(18, SEA + 6, side * 2, "soul_lantern[hanging=false,waterlogged=false]");
            site.set(18, SEA + 5, side * 2, BONE);
        }
        site.lump(17, SEA + 3, 0, 3, 2, 2, Site.of("air"));
        for (int[] bone : new int[][] {{-8, -8}, {2, 8}, {-14, 6}, {9, -9}}) {
            int top = site.floor(bone[0], bone[1]);
            if (top >= SEA) {
                site.box(bone[0], top + 1, bone[1], bone[0] + 2, top + 1, bone[1], "bone_block[axis=x]");
            }
        }
        barrelChest(site, -4, 0);
    }

    /** What some traveller left behind: a fire that has gone out, barrels and a lantern. */
    private static void barrelChest(Site site, int dx, int dz) {
        int top = site.floor(dx, dz);
        site.set(dx, top + 1, dz, "campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]");
        int beside = site.floor(dx + 2, dz + 1);
        site.set(dx + 2, beside + 1, dz + 1, "barrel[facing=up,open=false]");
        site.set(dx + 2, beside + 2, dz + 1, Plan.lantern(false));
    }

    /** A lighthouse that leans more every year; in the broken lamp room something still glows. */
    private static void light(Site site) {
        for (int h = 0; h <= 25; h++) {
            double cx = h * h * 0.0105;
            double radius = 4.6 - h * 0.055;
            for (int dx = -5; dx <= 13; dx++) {
                for (int dz = -5; dz <= 5; dz++) {
                    double away = Math.hypot(dx - cx, dz);
                    int x = site.x() + dx;
                    int z = site.z() + dz;
                    boolean gone = h > 17 && Harbour.noise(x + 3, z + 5, 3, 311) * 9 + 17 < h;
                    if (away > radius || away < radius - 1.3 || gone) {
                        continue;
                    }
                    boolean band = h / 5 % 2 == 1;
                    double worn = Harbour.chance(x + h, z - h, 312);
                    String wall = worn < 0.32
                            ? Site.mix(x, h, z, 313, "mossy_stone_bricks", "cracked_stone_bricks", "stone_bricks")
                            : band ? "red_terracotta" : worn < 0.8 ? "white_concrete" : "calcite";
                    boolean window = h % 7 == 4 && Math.abs(dz) <= 0 && dx < cx;
                    site.set(dx, SEA + 2 + h, dz, window ? "iron_bars" : wall);
                }
            }
            if (h == 18 || h == 6 || h == 12) {
                site.round((int) Math.round(cx), SEA + 2 + h, 0, 0, radius - 1.2, "spruce_planks");
            }
        }
        site.set(4, SEA + 21, 0, "soul_campfire[facing=north,lit=true,signal_fire=true,waterlogged=false]");
        // The dome that has slipped off lies in the shallows.
        site.shell(
                12,
                SEA - 1,
                6,
                4.4,
                3.6,
                4.2,
                0.72,
                (x, y, z) -> Harbour.chance(x + y, z, 314) < 0.12 ? null : "deepslate_tiles");
        site.beam(
                6,
                SEA + 1,
                -6,
                12,
                SEA - 1,
                -9,
                0.9,
                (x, y, z) -> Site.mix(x, y, z, 315, "white_concrete", "mossy_stone_bricks", "cracked_stone_bricks"));
        site.box(-5, SEA + 3, -1, -4, SEA + 5, 1, "air");
        int step = site.floor(-6, 0);
        site.set(-6, step + 1, 2, "cobblestone_wall");
        site.set(-6, step + 2, 2, Plan.lantern(false));
        for (int[] rock : new int[][] {{-9, 6, 3}, {5, 9, 2}, {-7, -8, 2}}) {
            site.plan()
                    .boulder(
                            site.x() + rock[0],
                            SEA - 1,
                            site.z() + rock[1],
                            rock[2],
                            rock[2] + 0.5,
                            site.floor(rock[0], rock[1]),
                            rock[2]);
        }
    }

    /** Old stones in a ring on a green hill; at night their signs glow. */
    private static void ring(Site site) {
        for (int dx = -14; dx <= 14; dx++) {
            for (int dz = -13; dz <= 13; dz++) {
                int top = site.floor(dx, dz);
                double roll = Harbour.chance(site.x() + dx, site.z() + dz, 321);
                if (top <= SEA) {
                    continue;
                }
                double away = Math.hypot(dx, dz);
                if (away < 3.6 || Math.abs(away - 6) < 0.8 && roll < 0.7) {
                    site.set(dx, top, dz, roll < 0.5 ? "mossy_cobblestone" : "cobblestone");
                } else if (roll < 0.3) {
                    site.set(dx, top + 1, dz, roll < 0.22 ? "short_grass" : roll < 0.27 ? "fern" : "cornflower");
                }
            }
        }
        for (int at = 0; at < 10; at++) {
            double angle = at * Math.PI / 5;
            int dx = (int) Math.round(Math.cos(angle) * 8.4);
            int dz = (int) Math.round(Math.sin(angle) * 8.4);
            int tall = 6 + at * 7 % 4;
            boolean fallen = at == 3;
            int ground = site.floor(dx, dz);
            if (fallen) {
                site.box(dx - 3, ground + 1, dz, dx + 2, ground + 2, dz + 1, "stone");
                continue;
            }
            for (int side = 0; side <= 1; side++) {
                int px = dx + (Math.abs(Math.sin(angle)) > 0.7 ? side : 0);
                int pz = dz + (Math.abs(Math.sin(angle)) > 0.7 ? 0 : side);
                for (int y = site.floor(px, pz) + 1; y <= ground + tall - side * (at % 2); y++) {
                    boolean sign = y == ground + 3 && side == 0 || y == ground + 5 && side == 1 && at % 2 == 0;
                    site.set(
                            px,
                            y,
                            pz,
                            sign
                                    ? "verdant_froglight[axis=y]"
                                    : Site.mix(px, y, pz, 322, "stone", "andesite", "mossy_cobblestone", "stone"));
                }
            }
            if (at % 5 == 0) {
                // Two of them still carry a stone across.
                double next = (at + 1) * Math.PI / 5;
                int nextX = (int) Math.round(Math.cos(next) * 8.4);
                int nextZ = (int) Math.round(Math.sin(next) * 8.4);
                site.beam(dx, ground + tall + 1, dz, nextX, ground + tall + 1, nextZ, 0.5, Site.of("andesite"));
                site.box(nextX, site.floor(nextX, nextZ) + 1, nextZ, nextX, ground + tall, nextZ, "stone");
            }
        }
        int middle = site.floor(0, 0);
        site.round(0, middle + 1, 0, 0, 1.6, "stone_bricks");
        site.set(0, middle + 1, 0, "chiseled_stone_bricks");
        site.set(0, middle + 2, 0, "verdant_froglight[axis=y]");
    }

    /** Three towers of rock; a rope bridge joins two of them and something big has built its nest on the third. */
    private static void sisters(Site site) {
        stack(site, 0, 0, 6.4, 31);
        stack(site, -9, 22, 5.2, 23);
        stack(site, 12, -19, 4.6, 17);
        for (int step = 0; step <= 40; step++) {
            double part = step / 40.0;
            int dx = (int) Math.round(-2 - 5 * part);
            int dz = (int) Math.round(4 + 15 * part);
            int y = SEA + 20 - (int) Math.round(2.2 * Math.sin(part * Math.PI)) + (int) Math.round(part * 2);
            site.box(dx, y, dz, dx + 1, y, dz, Plan.slab("spruce", false));
        }
        int nest = SEA + 18;
        site.shell(
                12,
                nest,
                -19,
                4.2,
                2.2,
                4.2,
                0.66,
                (x, y, z) -> y > nest + 1
                        ? null
                        : Site.mix(
                                x,
                                y,
                                z,
                                332,
                                "stripped_spruce_log[axis=x]",
                                "hay_block[axis=x]",
                                "stripped_dark_oak_log[axis=z]"));
        site.box(12, nest, -19, 12, nest + 1, -19, "calcite");
        site.box(13, nest, -18, 13, nest + 1, -18, "white_concrete");
        site.set(11, nest, -18, "calcite");
    }

    private static void stack(Site site, int cx, int cz, double wide, int tall) {
        int reach = (int) Math.ceil(wide) + 2;
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                int x = site.x() + cx + dx;
                int z = site.z() + cz + dz;
                int floor = site.floor(cx + dx, cz + dz);
                int highest = SEA;
                for (int y = floor + 1; y <= SEA + tall; y++) {
                    double part = (y - SEA) / (double) tall;
                    // Washed out at the water, wide in the shoulders, narrower again at the top.
                    double here = wide
                            * (part < 0
                                    ? 0.8 - part * 1.2
                                    : 0.7 + 0.42 * Math.sin(Math.min(1, part * 1.25) * Math.PI * 0.8))
                            * (part > 0.86 ? 0.9 : 1);
                    double rough = (Harbour.noise(x + y / 2, z - y / 3, 4, 331) - 0.5) * 2.6;
                    if (Math.hypot(dx, dz) + rough > here) {
                        continue;
                    }
                    highest = y;
                    boolean band = Math.floorMod(y + (int) (Harbour.noise(x, z, 6, 333) * 3), 7) < 2;
                    site.set(
                            cx + dx,
                            y,
                            cz + dz,
                            band
                                    ? Site.mix(x, y, z, 334, "andesite", "tuff", "andesite")
                                    : Site.mix(x, y, z, 335, "stone", "stone", "cobblestone", "mossy_cobblestone"));
                }
                if (highest >= SEA + tall - 1) {
                    site.set(cx + dx, highest, cz + dz, "grass_block[snowy=false]");
                    double roll = Harbour.chance(x, z, 336);
                    if (roll < 0.4) {
                        site.set(cx + dx, highest + 1, cz + dz, roll < 0.3 ? "short_grass" : "fern");
                    }
                }
            }
        }
        if (tall > 20) {
            Shore.spruce(site.plan(), site.x() + cx - 1, SEA + tall - 1, site.z() + cz - 1, 7);
            Shore.spruce(site.plan(), site.x() + cx + 2, SEA + tall - 1, site.z() + cz + 2, 5);
        }
    }

    /** An iceberg that has caught a ship: only its bow and two masts still look out. */
    private static void iceberg(Site site) {
        Site.Paint ice = (x, y, z) -> {
            double kind = Harbour.noise(x + y, z - y, 4, 341);
            return y > SEA + 11 || kind > 0.66 ? "snow_block" : kind < 0.36 ? "blue_ice" : "packed_ice";
        };
        site.beam(-7, SEA - 6, 0, -5, SEA + 16, 1, 4.2, ice);
        site.beam(-9, SEA - 6, 3, -10, SEA + 9, 4, 4.8, ice);
        site.beam(-3, SEA - 6, -5, -2, SEA + 11, -5, 3.4, ice);
        site.beam(3, SEA - 6, 5, 5, SEA + 6, 6, 3.6, ice);
        site.beam(-6, SEA + 17, 1, -8, SEA + 21, 1, 1.8, ice);
        site.beam(8, SEA - 6, 5, 12, SEA + 10, 1, 1.7, ice);
        site.beam(12, SEA + 10, 1, 3, SEA + 13, -4, 1.6, ice);
        for (int along = -4; along <= 14; along++) {
            // The bow in the east rises out of the ice.
            int dx = along;
            double part = (along + 4) / 18.0;
            int half = (int) Math.round(3.3 * Math.sqrt(Math.max(0, 1 - Math.pow(part, 3))));
            int lift = (int) Math.round(part * part * 6);
            for (int dz = -half; dz <= half; dz++) {
                boolean edge = Math.abs(dz) == half;
                site.set(dx, SEA + 1 + lift, dz - 1, "dark_oak_planks");
                if (edge) {
                    for (int h = -1; h <= 3; h++) {
                        site.set(
                                dx,
                                SEA + 1 + lift + h,
                                dz - 1,
                                h == 3
                                        ? "stripped_dark_oak_log[axis=x]"
                                        : h % 2 == 0 ? "dark_oak_planks" : "spruce_planks");
                    }
                }
            }
        }
        site.beam(14, SEA + 9, -1, 20, SEA + 12, -1, 0.5, Site.of("stripped_spruce_log[axis=x]"));
        mast(site, 1, -1, 17);
        mast(site, 8, -1, 14);
        for (int[] floe : new int[][] {{18, 9, 3}, {-18, -8, 3}, {13, -14, 2}, {-14, 14, 3}, {24, -5, 2}}) {
            site.round(floe[0], SEA, floe[1], 0, floe[2] + 0.4, "packed_ice");
            site.round(floe[0], SEA + 1, floe[1], 0, floe[2] - 0.8, "snow_block");
        }
    }

    /** A bare mast with two yards and rags of a frozen sail. */
    private static void mast(Site site, int dx, int dz, int tall) {
        site.box(dx, SEA + 2, dz, dx, SEA + tall, dz, "stripped_spruce_log[axis=y]");
        for (int yard : new int[] {tall - 2, tall - 7}) {
            int half = yard == tall - 2 ? 3 : 5;
            site.box(dx, SEA + yard, dz - half, dx, SEA + yard, dz + half, "stripped_spruce_log[axis=z]");
            for (int side = -half; side <= half; side++) {
                int rags = (int) (Harbour.chance(dx + side, yard, 345) * 4);
                if (side != 0 && rags > 0) {
                    site.box(dx, SEA + yard - rags, dz + side, dx, SEA + yard - 1, dz + side, "white_wool");
                }
            }
        }
        site.set(dx, SEA + tall + 1, dz, "soul_lantern[hanging=false,waterlogged=false]");
    }
}
