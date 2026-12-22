package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Wilds.random;

/** Trees, crystals, ruins and landmarks of the ten regions, written into a {@link WildCanvas}. */
final class WildFlora {
    private WildFlora() {}

    /** Grows something of the region on the cliffs, on top of the block at height {@code h}. */
    static void grow(WildCanvas c, int region, int x, int h, int z, double kind, int seed) {
        int size = (int) (random(x, z, seed) * 4);
        switch (region) {
            case 0 -> {
                if (kind < .55) tree(c, x, h, z, 5 + size, "oak_log", "oak_leaves[persistent=true]", seed);
                else if (kind < .8) pine(c, x, h, z, 9 + size, "spruce_leaves[persistent=true]");
                else boulder(c, x, h, z, 1.6 + size * .3, "mossy_cobblestone", "stone");
            }
            case 1 -> {
                if (kind < .4) cactus(c, x, h, z, 2 + size);
                else if (kind < .6) palm(c, x, h, z, 6 + size);
                else if (kind < .8) column(c, x, h, z, 3 + size, "cut_sandstone", "chiseled_sandstone");
                else boulder(c, x, h, z, 1.8 + size * .3, "red_sandstone", "sandstone");
            }
            case 2 -> {
                if (kind < .5) pine(c, x, h, z, 9 + size * 2, "spruce_leaves[persistent=true]");
                else if (kind < .85) spike(c, x, h, z, 6 + size * 3, 1.8 + size * .3, "packed_ice", "blue_ice", seed);
                else boulder(c, x, h, z, 1.8, "snow_block", "stone");
            }
            case 3 -> {
                if (kind < .35) fan(c, x, h, z, 4 + size, "pink_concrete", "magenta_concrete", seed);
                else if (kind < .65) fan(c, x, h, z, 4 + size, "orange_concrete", "yellow_concrete", seed);
                else if (kind < .85) boulder(c, x, h, z, 1.7 + size * .4, "purple_concrete", "magenta_concrete");
                else column(c, x, h, z, 4 + size, "prismarine_bricks", "sea_lantern");
            }
            case 4 -> {
                if (kind < .5) mushroom(c, x, h, z, 5 + size * 2, 2 + size / 2, "red_mushroom_block", true);
                else if (kind < .85) mushroom(c, x, h, z, 3 + size, 2 + size / 2, "brown_mushroom_block", false);
                else boulder(c, x, h, z, 1.8, "moss_block", "tuff");
            }
            case 5 -> {
                if (kind < .55) spike(c, x, h, z, 6 + size * 3, 1.8 + size * .35, "basalt", "magma_block", seed);
                else if (kind < .75) lava(c, x, h, z);
                else tree(c, x, h, z, 4 + size, "polished_basalt", null, seed);
            }
            case 6 -> {
                if (kind < .55) bamboo(c, x, h, z, 8 + size * 2, seed);
                else if (kind < .85) tree(c, x, h, z, 5 + size, "cherry_log", "cherry_leaves[persistent=true]", seed);
                else lantern(c, x, h, z);
            }
            case 7 -> {
                if (kind < .7) spike(c, x, h, z, 6 + size * 3, 1.6 + size * .4, "amethyst_block", crystal(size), seed);
                else boulder(c, x, h, z, 2.4, "calcite", "smooth_basalt");
            }
            case 8 -> {
                if (kind < .45) boulder(c, x, h + 1, z, 2.6 + size * .6, "white_wool", "snow_block");
                else if (kind < .8) column(c, x, h, z, 6 + size * 2, "quartz_pillar", "gold_block");
                else tree(c, x, h, z, 4 + size, "birch_log", "flowering_azalea_leaves[persistent=true]", seed);
            }
            default -> {
                if (kind < .5) spike(c, x, h, z, 7 + size * 3, 1.7 + size * .3, "obsidian", "crying_obsidian", seed);
                else if (kind < .75) tree(c, x, h, z, 5 + size, "purpur_pillar", "purple_stained_glass", seed);
                else boulder(c, x, h + 7 + size, z, 2.2, "end_stone", "obsidian");
            }
        }
    }

    private static String crystal(int size) {
        return size % 2 == 0 ? "purple_stained_glass" : "magenta_stained_glass";
    }

    /** What tops a tall pillar on the fighting ground; everything stays above the heads of the fighters. */
    static void crown(WildCanvas c, int region, int x, int top, int z, int seed) {
        String leaves = switch (region) {
            case 0 -> "oak_leaves[persistent=true]";
            case 6 -> "cherry_leaves[persistent=true]";
            case 4 -> "red_mushroom_block";
            default -> null;
        };
        if (leaves == null) return;
        for (int dx = -2; dx <= 3; dx++)
            for (int dz = -2; dz <= 3; dz++)
                for (int h = 0; h <= 2; h++) {
                    double r = Math.hypot(dx - .5, dz - .5) + h * .8;
                    if (r < 3 + .5 * random(x + dx, z + dz + 7 * h, seed)) c.add(x + dx, top + h, z + dz, leaves);
                }
    }

    // ---------------------------------------------------------------- pieces

    private static String upright(String log) {
        return log.endsWith("log") || log.endsWith("pillar") || log.endsWith("stem") || log.endsWith("basalt")
                ? log + "[axis=y]"
                : log;
    }

    private static void tree(WildCanvas c, int x, int h, int z, int tall, String log, String leaves, int seed) {
        c.fill(h + 1, h + tall, x, z, upright(log));
        if (leaves == null) {
            // A burnt tree: bare branches.
            for (int k = 0; k < 4; k++) {
                int dx = k == 0 ? 1 : k == 1 ? -1 : 0, dz = k == 2 ? 1 : k == 3 ? -1 : 0, y = h + tall - k % 3;
                c.add(x + dx, y, z + dz, log + (dx != 0 ? "[axis=x]" : "[axis=z]"));
                c.add(x + 2 * dx, y + 1, z + 2 * dz, upright(log));
            }
            return;
        }
        double r = 2.3 + tall * .12;
        blob(c, x, h + tall, z, r, .8, leaves, seed);
        blob(
                c,
                x + (random(x, z, seed + 1) < .5 ? 2 : -2),
                h + tall - 1,
                z + (random(z, x, seed + 2) < .5 ? 1 : -1),
                r * .75,
                .8,
                leaves,
                seed);
    }

    /** A ball with a rough surface, flattened by {@code flat}. */
    private static void blob(WildCanvas c, int x, int h, int z, double r, double flat, String block, int seed) {
        int n = (int) Math.ceil(r);
        for (int dx = -n; dx <= n; dx++)
            for (int dz = -n; dz <= n; dz++)
                for (int dy = -n; dy <= n; dy++) {
                    double d = Math.sqrt(dx * dx + dz * dz + dy * dy / (flat * flat));
                    if (d <= r - .5 * random(x + dx + 13 * dy, z + dz, seed)) c.add(x + dx, h + dy, z + dz, block);
                }
    }

    private static void pine(WildCanvas c, int x, int h, int z, int tall, String leaves) {
        c.fill(h + 1, h + tall, x, z, "spruce_log[axis=y]");
        for (int y = 3; y <= tall + 1; y++) {
            double r = (tall + 2 - y) * .32 * (y % 2 == 0 ? 1 : .62) + .4;
            int n = (int) Math.ceil(r);
            for (int dx = -n; dx <= n; dx++)
                for (int dz = -n; dz <= n; dz++) if (Math.hypot(dx, dz) <= r) c.add(x + dx, h + y, z + dz, leaves);
        }
    }

    private static void boulder(WildCanvas c, int x, int h, int z, double r, String a, String b) {
        int n = (int) Math.ceil(r);
        for (int dx = -n; dx <= n; dx++)
            for (int dz = -n; dz <= n; dz++)
                for (int dy = -n; dy <= n; dy++)
                    if (Math.sqrt(dx * dx + dz * dz + 1.5 * dy * dy) <= r)
                        c.add(x + dx, h + dy + 1, z + dz, random(x + dx, z + dz + dy, 5) < .3 ? b : a);
    }

    private static void cactus(WildCanvas c, int x, int h, int z, int tall) {
        // Real cactus would break next to other blocks, so this one is made of green terracotta and wool.
        c.fill(h + 1, h + tall + 2, x, z, "green_terracotta");
        c.add(x + 1, h + tall, z, "green_terracotta");
        c.add(x + 2, h + tall, z, "green_terracotta");
        c.add(x + 2, h + tall + 1, z, "green_terracotta");
        c.add(x - 1, h + 2, z, "green_terracotta");
        c.add(x - 1, h + 3, z, "green_terracotta");
        c.add(x, h + tall + 3, z, "pink_terracotta");
    }

    private static void palm(WildCanvas c, int x, int h, int z, int tall) {
        int bend = 0;
        for (int y = 1; y <= tall; y++) {
            if (y == tall / 2 || y == tall - 1) bend++;
            c.set(x + bend, h + y, z, "jungle_log[axis=y]");
        }
        for (int[] way : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, 1}, {1, -1}, {-1, -1}})
            for (int k = 1; k <= 3; k++)
                c.add(
                        x + bend + k * way[0],
                        h + tall + (k < 3 ? 1 : 0),
                        z + k * way[1],
                        "jungle_leaves[persistent=true]");
        c.add(x + bend, h + tall + 1, z, "jungle_leaves[persistent=true]");
    }

    /** A ruined column: thicker foot, cap only when it still stands whole. */
    private static void column(WildCanvas c, int x, int h, int z, int tall, String block, String cap) {
        for (int dx = 0; dx <= 1; dx++)
            for (int dz = 0; dz <= 1; dz++) {
                int broken = tall > 6 ? 0 : (int) (random(x + dx, z + dz, 3) * 3);
                c.fill(h, h + tall - broken, x + dx, z + dz, upright(block));
                if (broken == 0) c.set(x + dx, h + tall, z + dz, cap);
            }
    }

    /** A crystal or a rock needle that leans a little. */
    private static void spike(
            WildCanvas c, int x, int h, int z, int tall, double r, String block, String vein, int seed) {
        double lx = (random(x, z, seed + 3) - .5) * .5, lz = (random(z, x, seed + 4) - .5) * .5;
        for (int y = -1; y <= tall; y++) {
            double now = r * (1 - Math.pow(Math.max(0, y) / (tall + 1.0), 1.4));
            double cx = x + lx * y, cz = z + lz * y;
            int n = (int) Math.ceil(r);
            for (int dx = -n; dx <= n; dx++)
                for (int dz = -n; dz <= n; dz++) {
                    int px = (int) Math.round(cx) + dx, pz = (int) Math.round(cz) + dz;
                    if (Math.abs(px - cx) + Math.abs(pz - cz) <= now + .35)
                        c.set(px, h + y, pz, upright(random(px + y, pz, seed + 5) < .22 ? vein : block));
                }
        }
    }

    /** Coral: a flat fan of branches. */
    private static void fan(WildCanvas c, int x, int h, int z, int tall, String block, String tips, int seed) {
        boolean along = random(x, z, seed + 6) < .5;
        for (int branch = -2; branch <= 2; branch++)
            for (int y = 1; y <= tall - Math.abs(branch); y++) {
                int off = (int) Math.round(branch * Math.min(1, y / 2.5) + branch * y * .12);
                String state = y >= tall - Math.abs(branch) - 1 ? tips : block;
                c.add(x + (along ? off : 0), h + y, z + (along ? 0 : off), state);
            }
    }

    private static void mushroom(WildCanvas c, int x, int h, int z, int tall, int r, String cap, boolean dome) {
        c.fill(h + 1, h + tall, x, z, "mushroom_stem");
        for (int dx = -r - 1; dx <= r + 1; dx++)
            for (int dz = -r - 1; dz <= r + 1; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > r + .6) continue;
                int drop = dome ? (int) (d * d / (r + 1.5)) : 0;
                c.set(x + dx, h + tall + 1 - drop, z + dz, spots(cap, x + dx, z + dz));
                if (dome && d > r - .6) c.set(x + dx, h + tall - drop, z + dz, cap);
            }
        c.add(x + 1, h + tall - 1, z, "shroomlight");
    }

    private static String spots(String cap, int x, int z) {
        return cap.startsWith("red") && random(x, z, 9) < .18 ? "white_concrete" : cap;
    }

    private static void bamboo(WildCanvas c, int x, int h, int z, int tall, int seed) {
        for (int k = 0; k < 7; k++) {
            int px = x + (int) (random(k, x, seed) * 5) - 2, pz = z + (int) (random(k, z, seed + 1) * 5) - 2;
            int foot = c.top(px, pz);
            if (foot < 1 || foot > h + 3) continue;
            int top = foot + tall - (int) (random(z, k, seed + 2) * 5);
            c.fill(foot + 1, top, px, pz, "bamboo_block[axis=y]");
            c.add(px, top + 1, pz, "jungle_leaves[persistent=true]");
            c.add(px + 1, top, pz, "jungle_leaves[persistent=true]");
            c.add(px - 1, top - 1, pz, "jungle_leaves[persistent=true]");
            c.add(px, top - 1, pz + 1, "jungle_leaves[persistent=true]");
        }
    }

    /** A stone garden lantern. */
    private static void lantern(WildCanvas c, int x, int h, int z) {
        c.fill(h + 1, h + 2, x, z, "polished_andesite");
        c.set(x, h + 3, z, "pearlescent_froglight[axis=y]");
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) c.add(x + dx, h + 4, z + dz, "stone_brick_slab[type=bottom]");
    }

    /** A pool of lava that has eaten a gully into the edge of the cliff. */
    private static void lava(WildCanvas c, int x, int h, int z) {
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) {
                double r = Math.hypot(dx, dz);
                int top = c.top(x + dx, z + dz);
                if (r > 2.3 || top < 2) continue;
                c.fill(Math.min(top, h), h, x + dx, z + dz, "blackstone");
                if (r < 1.6) {
                    c.fill(h, Math.max(top, h), x + dx, z + dz, WildCanvas.AIR);
                    c.set(x + dx, h - 1, z + dz, "blackstone");
                    c.set(x + dx, h, z + dz, "lava");
                } else c.set(x + dx, h + 1, z + dz, "magma_block");
            }
    }

    // ---------------------------------------------------------------- landmarks

    /** The big thing behind the north side of the room, seen from the entrance: one for every region. */
    static void landmark(WildCanvas c, int region, int z, int h, int seed) {
        switch (region) {
            case 0 -> greatOak(c, z, h, seed);
            case 1 -> pyramid(c, z, h);
            case 2 -> {
                spike(c, 0, h, z, 25, 4.2, "packed_ice", "blue_ice", seed);
                spike(c, -6, h, z + 1, 16, 3, "blue_ice", "packed_ice", seed + 1);
                spike(c, 6, h, z - 1, 13, 2.8, "packed_ice", "light_blue_stained_glass", seed + 2);
            }
            case 3 -> ribs(c, z, h);
            case 4 -> {
                mushroom(c, 0, h, z, 17, 7, "red_mushroom_block", true);
                for (int dx = -1; dx <= 1; dx++)
                    for (int dz = -1; dz <= 1; dz++) c.fill(h, h + 15, dx, z + dz, "mushroom_stem");
                mushroom(c, -7, h, z + 2, 9, 3, "brown_mushroom_block", false);
                mushroom(c, 7, h, z + 1, 11, 4, "red_mushroom_block", true);
            }
            case 5 -> volcano(c, z, h, seed);
            case 6 -> torii(c, z, h);
            case 7 -> {
                spike(c, 0, h, z, 23, 4.4, "amethyst_block", "magenta_stained_glass", seed);
                spike(c, -5, h, z + 1, 14, 3, "purple_stained_glass", "amethyst_block", seed + 5);
                spike(c, 6, h, z, 17, 3, "amethyst_block", "pink_stained_glass", seed + 9);
                boulder(c, 0, h, z, 5.4, "smooth_basalt", "calcite");
            }
            case 8 -> temple(c, z, h);
            default -> ring(c, z, h, seed);
        }
    }

    private static void greatOak(WildCanvas c, int z, int h, int seed) {
        for (int y = -2; y <= 15; y++) {
            double r = y < 2 ? 3.6 - y * .5 : 2.3;
            for (int dx = -4; dx <= 4; dx++)
                for (int dz = -4; dz <= 4; dz++)
                    if (Math.hypot(dx, dz) <= r) c.set(dx, h + y, z + dz, "oak_wood[axis=y]");
        }
        int[][] crowns = {{0, 17, 0, 6}, {-6, 14, 1, 4}, {6, 15, -1, 5}, {2, 20, 1, 5}, {-3, 19, -2, 5}, {0, 13, 4, 3}};
        for (int[] k : crowns) blob(c, k[0], h + k[1], z + k[2], k[3], .7, "oak_leaves[persistent=true]", seed);
        // Lanterns of the goblins hang under the crown.
        for (int x : new int[] {-6, -3, 4, 7}) {
            int y = h + 14;
            while (y > h + 8 && c.air(x, y, z + 3)) y--;
            for (int k = 1; k <= 2 && !c.air(x, y, z + 3); k++) y--;
            c.add(x, y, z + 3, "shroomlight");
        }
    }

    private static void pyramid(WildCanvas c, int z, int h) {
        for (int y = 0; y <= 11; y++) {
            int n = 11 - y;
            for (int dx = -n; dx <= n; dx++)
                for (int dz = -Math.min(n, 9); dz <= n; dz++)
                    if (z + dz < -20 || y > 3)
                        c.set(dx, h + y, z + dz, y == 11 ? "gold_block" : y % 4 == 3 ? "cut_sandstone" : "sandstone");
        }
        // A sun disk over the dark gate.
        for (int dx = -1; dx <= 1; dx++) for (int y = 1; y <= 3; y++) c.set(dx, h + y, z + 11 - y, "black_concrete");
        for (int x : new int[] {-11, 11}) {
            for (int y = 0; y <= 13; y++) c.set(x, h + y, z + 3, y % 5 == 4 ? "gold_block" : "chiseled_sandstone");
            c.set(x, h + 14, z + 3, "ochre_froglight[axis=y]");
        }
    }

    /** The ribs and the spine of something huge. */
    private static void ribs(WildCanvas c, int z, int h) {
        for (int rib = -2; rib <= 2; rib++) {
            int x = rib * 4;
            int r = 9 - Math.abs(rib);
            for (int k = 0; k <= 40; k++) {
                double a = Math.PI * k / 40;
                int y = h + (int) Math.round(r * 1.5 * Math.sin(a)), dz = (int) Math.round(r * .75 * Math.cos(a));
                c.set(x, y, z + dz, "bone_block[axis=y]");
                c.set(x + 1, y, z + dz, "bone_block[axis=y]");
            }
        }
        for (int x = -11; x <= 13; x++) c.set(x, h + 13 - Math.abs(x - 1) / 3, z, "bone_block[axis=x]");
    }

    private static void volcano(WildCanvas c, int z, int h, int seed) {
        for (int dx = -13; dx <= 13; dx++)
            for (int dz = -12; dz <= 9; dz++) {
                double r = Math.hypot(dx, dz);
                int top = (int) (19 - r * 1.55 + 2 * random(dx, dz, seed));
                if (top < 1) continue;
                boolean stream = Math.abs(dx + Math.round(1.2 * Math.sin(dz * .8))) <= 1 && dz > 0;
                if (r < 3) top = 14;
                int from = Math.max(1, c.top(dx, z + dz));
                for (int y = Math.min(from, h); y <= h + top; y++)
                    c.set(dx, y, z + dz, random(dx + y, dz, seed + 1) < .1 ? "magma_block" : "blackstone");
                c.set(dx, h + top, z + dz, r < 3 ? "lava" : stream ? "shroomlight" : "basalt[axis=y]");
                if (stream && r >= 3) c.set(dx, h + top - 1, z + dz, "magma_block");
            }
    }

    private static void torii(WildCanvas c, int z, int h) {
        String red = "red_concrete";
        for (int x : new int[] {-6, 6})
            for (int dx = 0; dx <= 1; dx++)
                for (int dz = 0; dz <= 1; dz++) {
                    c.fill(h, h + 13, x + (x > 0 ? -dx : dx), z + 4 + dz, red);
                    c.fill(h, h + 1, x + (x > 0 ? -dx : dx), z + 4 + dz, "black_concrete");
                }
        for (int x = -9; x <= 9; x++)
            for (int dz = 0; dz <= 1; dz++) {
                int lift = Math.abs(x) > 7 ? 1 : 0;
                if (Math.abs(x) <= 7) c.set(x, h + 10, z + 4 + dz, red);
                c.set(x, h + 13 + lift, z + 4 + dz, red);
                c.set(x, h + 14 + lift, z + 4 + dz, "black_concrete");
            }
        c.set(0, h + 11, z + 5, "gold_block");
        c.set(0, h + 12, z + 5, "gold_block");
        // A pagoda behind the gate.
        for (int floor = 0; floor < 4; floor++) {
            int n = 5 - floor, y = h + floor * 5;
            for (int dx = -n; dx <= n; dx++)
                for (int dz = -n; dz <= n; dz++) {
                    boolean wall = Math.max(Math.abs(dx), Math.abs(dz)) == n - 1;
                    if (wall)
                        for (int k = 1; k <= 3; k++)
                            c.set(
                                    dx,
                                    y + k,
                                    z - 4 + dz,
                                    (dx + dz) % 2 == 0 && k == 2
                                            ? "pearlescent_froglight[axis=y]"
                                            : "white_terracotta");
                }
            for (int dx = -n - 1; dx <= n + 1; dx++)
                for (int dz = -n - 1; dz <= n + 1; dz++) {
                    int out = Math.max(Math.abs(dx), Math.abs(dz));
                    c.set(dx, y + (out > n ? 4 : 5), z - 4 + dz, out > n ? "dark_prismarine" : "dark_oak_planks");
                }
        }
        c.fill(h + 21, h + 24, 0, z - 4, "gold_block");
    }

    private static void temple(WildCanvas c, int z, int h) {
        for (int dx = -9; dx <= 9; dx++)
            for (int dz = -5; dz <= 5; dz++) {
                c.set(dx, h + 1, z + dz, "smooth_quartz");
                c.set(dx, h + 12, z + dz, "smooth_quartz");
            }
        for (int dx = -8; dx <= 8; dx += 4)
            for (int dz : new int[] {-4, 4}) c.fill(h + 2, h + 11, dx, z + dz, "quartz_pillar[axis=y]");
        for (int k = 0; k <= 9; k++)
            for (int dx = -9 + k; dx <= 9 - k; dx++)
                for (int dz : new int[] {-5, 5})
                    if (k / 2 * 2 == k)
                        c.fill(h + 13 + k / 2, h + 13 + k / 2, dx, z + dz, k == 0 ? "gold_block" : "quartz_bricks");
        for (int k = 0; k <= 9; k++)
            for (int side : new int[] {-1, 1})
                for (int dz = -5; dz <= 5; dz++)
                    c.set(side * (9 - k), h + 13 + k / 2, z + dz, "waxed_oxidized_cut_copper");
        // The storm caught in a sphere.
        blob(c, 0, h + 6, z, 2.6, 1, "light_blue_stained_glass", 3);
        c.set(0, h + 6, z, "sea_lantern");
    }

    private static void ring(WildCanvas c, int z, int h, int seed) {
        for (int k = 0; k < 160; k++) {
            double a = k * Math.PI / 80;
            // Two gaps: the ring is broken, and its shards float beside it.
            boolean gap = k > 18 && k < 30 || k > 96 && k < 104;
            for (double r = 8.4; r <= 10.4; r += .7) {
                double out = gap ? r + 3 : r;
                int x = (int) Math.round(out * Math.cos(a)), y = h + 12 + (int) Math.round(out * Math.sin(a));
                if (gap && k % 4 != 0) continue;
                for (int dz = 0; dz <= 1; dz++)
                    c.set(x, y, z + dz, random(x, y, seed) < .3 ? "crying_obsidian" : "obsidian");
            }
        }
        for (int dx = -8; dx <= 8; dx++)
            for (int dy = -8; dy <= 8; dy++)
                if (Math.hypot(dx, dy) < 8.2)
                    c.set(
                            dx,
                            h + 12 + dy,
                            z,
                            Math.hypot(dx, dy) + 1.4 * random(dx, dy, seed) < 4
                                    ? "magenta_stained_glass"
                                    : "purple_stained_glass");
    }
}
