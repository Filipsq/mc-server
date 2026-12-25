package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.CAMP;
import static pl.mchosting.server.legendy.Wilds.noise;
import static pl.mchosting.server.legendy.Wilds.random;

/**
 * Builds the lair of the goblin king: the round yard of his war camp behind a palisade, with four old trunks left
 * standing in it. His throne of logs and bones is on a mound in the north, under a dead oak as tall as a tower. On the
 * ramparts round the yard stand the crowd and four catapults, and behind them the tents climb up to the woods.
 */
final class CampLair {
    /** Height of the invisible wall along the palisade: nobody climbs out, but he reaches over. */
    private static final int WALL = 9;
    /** The layer of the planks behind the palisade, where the crowd stands and sees over it. */
    static final int WALK = 6;

    /** The top of its logs. */
    private static final int STAKES = 5;
    /** From where to where the rampart reaches around the middle. */
    private static final double INNER = 22.4, OUTER = 25.6;
    /** The top layer of the mound with the throne, and of its seat. */
    static final int MOUND = 2, SEAT = 3;
    /** Half the width of the mound where it meets the yard, and of the gate in the south. */
    private static final int BROAD = 8, GATE = 3;
    /** The top of the platforms with the catapults, and where they stand. */
    static final int HIGH = 6;

    static final int[][] CATAPULTS = {{-23, -17}, {23, -17}, {-24, 15}, {24, 15}};
    /** How high the trunks still are, in the order of {@link Lair#TRUNKS}. */
    static final int[] TALL = {13, 11, 12, 14};
    /** This much of a trunk stays when he has felled it. */
    static final int STUMP = 2;

    private final WildCanvas c = new WildCanvas();
    private final int seed;

    private CampLair(int level) {
        seed = level * 100 + 7;
    }

    static WildCanvas build(int level) {
        CampLair b = new CampLair(level);
        b.land();
        b.tents();
        b.rampart();
        b.gate();
        b.throne();
        b.oak();
        b.platforms();
        b.towers();
        b.woods();
        b.clear();
        for (int i = 0; i < Lair.TRUNKS.length; i++) b.trunk(i);
        b.banners();
        b.edge();
        b.light();
        return b.c;
    }

    // ---------------------------------------------------------------- the ground

    /** How far a spot is from the way that leads from the gate to the throne. */
    private double way(double x, double z) {
        return Math.abs(x - 3 * (noise(0, z, 11, seed + 1) - .5));
    }

    /** The top of the hills round the camp. */
    private int hill(double x, double z) {
        double far = Math.hypot(x, z * .96), climb = Math.clamp((far - 33) / 9, 0, 1);
        double hills = .6 * noise(x, z, 12, seed + 2) + .4 * noise(x, z, 5, seed + 3);
        // Where he sits the land is higher, and the gate is in a gap.
        double north = Math.clamp((-z - 24) / 12, 0, 1), gap = Math.clamp(1 - Math.abs(x) / 7, 0, 1) * (z > 0 ? 1 : 0);
        return (int) Math.round((climb * (3 + 11 * hills) + 5 * north * Math.min(1, far / 36)) * (1 - gap));
    }

    private void land() {
        for (int x = -WildCanvas.HALF_X; x < WildCanvas.HALF_X; x++)
            for (int z = -WildCanvas.HALF_Z; z < WildCanvas.HALF_Z; z++) {
                int top = Math.hypot(x, z) < 31 ? 0 : hill(x, z);
                for (int h = WildBuilder.FLOOR; h < top; h++) {
                    double kind = noise(x + 2 * h, z - h, 5, seed + 4);
                    c.set(
                            x,
                            h,
                            z,
                            h > top - 3 ? "dirt" : kind < .6 ? "stone" : kind < .8 ? "andesite" : "mossy_cobblestone");
                }
                c.set(x, top, z, CAMP.inside(x, z) ? yard(x, z) : camp(x, z, top));
            }
    }

    /** Trodden earth: hard on the way through the middle, and the grass has only survived along the palisade. */
    private String yard(int x, int z) {
        double patch = noise(x, z, 6, seed + 5), grain = random(x, z, seed + 6), rim = -CAMP.edge(x, z);
        if (way(x, z) < 2.4 + patch) return grain < .62 ? "packed_mud" : grain < .97 ? "coarse_dirt" : "gravel";
        if (rim < 1.2 + 3 * patch && grain < .8) return patch > .5 ? "podzol" : "grass_block";
        return patch < .4
                ? grain < .8 ? "coarse_dirt" : "dirt"
                : grain < .7 ? "dirt" : patch > .75 ? "podzol" : "rooted_dirt";
    }

    private String camp(int x, int z, int top) {
        double patch = noise(x, z, 5, seed + 7), grain = random(x, z, seed + 8);
        if (top > 0) return patch < .7 ? "grass_block" : patch < .85 ? "podzol" : "moss_block";
        if (way(x, z) < 3 && z > 0) return grain < .6 ? "packed_mud" : "coarse_dirt";
        return patch < .35 ? "grass_block" : patch < .75 ? grain < .6 ? "coarse_dirt" : "dirt" : "podzol";
    }

    // ---------------------------------------------------------------- the ring round the yard

    private static boolean mound(double x, double z) {
        return z < -14 && Math.abs(x) <= BROAD && Math.hypot(x, z) > CAMP.side;
    }

    private static boolean gap(double x, double z) {
        return z > 0 && Math.abs(x) <= GATE;
    }

    /** Stakes side by side, and behind them a walk of planks on posts. */
    private void rampart() {
        for (int x = -27; x <= 27; x++)
            for (int z = -27; z <= 27; z++) {
                double r = Math.hypot(x, z);
                if (r <= CAMP.side || r > OUTER || mound(x, z) || gap(x, z)) continue;
                if (r < INNER - .6) {
                    int high = STAKES - (random(x, z, seed + 10) < .3 ? 1 : 0);
                    c.fill(
                            1,
                            high,
                            x,
                            z,
                            random(z, x, seed + 11) < .75 ? "spruce_log[axis=y]" : "dark_oak_log[axis=y]");
                    c.set(x, high + 1, z, "pointed_dripstone[thickness=tip,vertical_direction=up]");
                } else {
                    boolean post = Math.floorMod(x, 4) == 0 && Math.floorMod(z, 4) == 0
                            || r > OUTER - .8 && random(x, z, seed + 12) < .3;
                    if (post) c.fill(1, WALK - 1, x, z, "spruce_log[axis=y]");
                    // A beam under the edge of the walk, or one sees the sky through the gaps between the stakes.
                    else if (r < INNER + .5) c.set(x, WALK - 1, z, "dark_oak_planks");
                    c.set(x, WALK, z, random(x, z, seed + 13) < .8 ? "spruce_planks" : "oak_planks");
                }
            }
    }

    /** Two posts with a beam between them, hung with bones; a grate of logs shuts the way behind the party. */
    private void gate() {
        int south = (int) CAMP.south;
        for (int side = -1; side <= 1; side += 2)
            for (int dx = 0; dx < 2; dx++)
                for (int dz = 0; dz < 2; dz++) {
                    int x = side * (GATE + 1 + dx), z = south + 1 + dz;
                    c.fill(1, 9, x, z, "dark_oak_log[axis=y]");
                    c.set(x, 10, z, dx == 0 ? "bone_block[axis=y]" : "dark_oak_log[axis=y]");
                }
        for (int x = -GATE - 3; x <= GATE + 3; x++) c.set(x, 8, south + 1, "stripped_dark_oak_log[axis=x]");
        for (int x = -GATE; x <= GATE; x++) {
            c.fill(1, 7, x, south + 2, Math.floorMod(x, 2) == 0 ? "spruce_log[axis=y]" : WildCanvas.AIR);
            c.set(x, 3, south + 2, "spruce_log[axis=x]");
            c.set(x, 6, south + 2, "spruce_log[axis=x]");
        }
        skull(0, 9, south + 1, 1);
    }

    /** The skull of something big, looking along z: north for -1. */
    private void skull(int x, int h, int z, int way) {
        for (int dx = -1; dx <= 1; dx++) for (int dh = 0; dh <= 2; dh++) c.set(x + dx, h + dh, z, "bone_block[axis=y]");
        c.set(x, h, z - way, "bone_block[axis=y]");
        c.set(x - 1, h + 1, z - way, "black_concrete");
        c.set(x + 1, h + 1, z - way, "black_concrete");
        for (int side = -1; side <= 1; side += 2) {
            c.set(x + 2 * side, h + 2, z, "bone_block[axis=x]");
            c.set(x + 3 * side, h + 3, z, "bone_block[axis=y]");
        }
    }

    /** Where the crowd stands: x, z and which way everybody looks. Between them are the throne, the gate and the catapults. */
    static double[][] crowd() {
        double[] groups = {19, 35, 77, 91, 105, 146};
        double[][] out = new double[4 * groups.length][];
        for (int i = 0; i < out.length; i++) {
            int side = i % 2 == 0 ? 1 : -1, group = i / 4;
            double angle = side * Math.toRadians(groups[group] + (i % 4 < 2 ? -2.4 : 2.4) + 1.6 * random(i, 1, 40));
            double far = 23.3 + 1.6 * random(i, 2, 40);
            out[i] = new double[] {far * Math.sin(angle), far * Math.cos(angle), angle + Math.PI};
        }
        return out;
    }

    // ---------------------------------------------------------------- the trunks

    /** Whether a block belongs to a trunk that stands at the middle. */
    static boolean round(int dx, int dz) {
        return Math.hypot(dx, dz) < 2.4;
    }

    /**
     * A block of a trunk, or null where there is none: old wood, split at the top, with the target the goblins throw
     * their axes at on the side of the yard.
     */
    static String wood(int trunk, int dx, int h, int dz) {
        double[] at = Lair.TRUNKS[trunk];
        int high = TALL[trunk] - (int) (5 * random(dx, dz, trunk + 60));
        if (!round(dx, dz) || h < 1 || h > high) return null;
        // The two sides that look at the middle of the yard.
        boolean face = dx * Math.signum(at[0]) == -2 || dz * Math.signum(at[1]) == -2;
        int across = dx * Math.signum(at[0]) == -2 ? dz : dx, up = h - 5;
        if (face && Math.abs(up) <= 1 && Math.abs(across) <= 1)
            return up == 0 && across == 0 ? "red_terracotta" : "white_terracotta";
        // The bark is gone where it broke, and in a few long strips.
        boolean bare = h >= high - 1 || noise(3 * (dx + 9 * dz), h * .45, 2, trunk + 61) > .8;
        return bare ? "stripped_oak_wood[axis=y]" : "oak_wood[axis=y]";
    }

    /** What is at a spot of a trunk: its wood and over it a wall, so that nobody stands on it; no more than a stump once it is felled. */
    static String column(int trunk, int dx, int h, int dz, boolean stands) {
        if (!stands && h >= STUMP) return h == STUMP ? "stripped_oak_log[axis=y]" : WildCanvas.AIR;
        String wood = wood(trunk, dx, h, dz);
        return wood != null ? wood : h <= WALL ? "barrier" : WildCanvas.AIR;
    }

    private void trunk(int i) {
        int x = (int) Lair.TRUNKS[i][0], z = (int) Lair.TRUNKS[i][1];
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) {
                if (!round(dx, dz)) continue;
                for (int h = 1; h <= TALL[i]; h++) c.set(x + dx, h, z + dz, column(i, dx, h, dz, true));
                c.set(x + dx, 0, z + dz, "rooted_dirt");
            }
    }

    // ---------------------------------------------------------------- the throne

    private void throne() {
        for (int x = -BROAD - 2; x <= BROAD + 2; x++)
            for (int z = -33; z <= -14; z++) {
                if (Math.hypot(x, z) <= CAMP.side || Math.abs(x) > BROAD + 2 - random(x, z, seed + 20)) continue;
                boolean steps = Math.hypot(x, z) < CAMP.side + 1.3;
                int top = Math.max(steps ? MOUND - 1 : MOUND, c.top(x, z));
                if (top > MOUND + 1 && z > -31) top = MOUND;
                for (int h = 1; h <= 9; h++) if (h > top) c.set(x, h, z, WildCanvas.AIR);
                for (int h = 1; h < top; h++) c.set(x, h, z, "dirt");
                boolean planks = Math.abs(x) <= 5 && z > -31;
                c.set(
                        x,
                        top,
                        z,
                        planks
                                ? Math.floorMod(x, 3) == 0 ? "stripped_dark_oak_log[axis=z]" : "dark_oak_planks"
                                : "coarse_dirt");
            }
        // A seat broad enough for him, between two arms of logs, before a back of ribs.
        for (int x = -3; x <= 3; x++) {
            boolean arm = Math.abs(x) == 3;
            for (int z = -28; z <= -25; z++)
                c.fill(MOUND + 1, arm ? SEAT + 1 : SEAT, x, z, arm ? "dark_oak_log[axis=z]" : "spruce_planks");
            if (!arm) c.set(x, SEAT, -25, "red_wool");
            c.fill(MOUND + 1, 11 - Math.abs(x), x, -29, "dark_oak_log[axis=y]");
            if (Math.abs(x) % 2 == 1) c.fill(SEAT + 1, 13 - Math.abs(x), x, -28, "bone_block[axis=y]");
        }
        for (int side = -1; side <= 1; side += 2) {
            c.set(side * 3, SEAT + 1, -25, "bone_block[axis=y]");
            // Tusks grow out of the mound on both sides of it, and fires burn before them.
            tusk(side * 6, -27, side);
            c.set(side * 6, MOUND + 1, -23, "campfire[facing=south,lit=true,signal_fire=false,waterlogged=false]");
        }
        skull(0, 12, -29, -1);
    }

    private void tusk(int x, int z, int side) {
        int[] out = {0, 0, 1, 1, 1, 0, 0, -1, -2};
        for (int k = 0; k < out.length; k++) {
            c.set(x + side * out[k], MOUND + 1 + k, z, "bone_block[axis=y]");
            if (k < 3) c.set(x + side * out[k], MOUND + 1 + k, z - 1, "bone_block[axis=y]");
        }
    }

    /** A dead oak as tall as a tower: it was here long before the goblins, and they have hung their lamps on it. */
    private void oak() {
        for (int h = 0; h <= 30; h++) {
            double r = h < 5 ? 6.2 - .5 * h : 3.8 - .07 * h, x = 1.6 * Math.sin(h * .16), z = -38 + .06 * h;
            log(x, h, z, r);
        }
        // Every bough: from which height, which way, how steep and how long.
        double[][] boughs = {
            {15, 1.9, .5, 17},
            {17, -1.7, .55, 18},
            {21, 1.2, .8, 15},
            {22, -1.1, .75, 14},
            {26, 2.3, .9, 10},
            {28, -2.2, 1, 9},
            {29, .1, .7, 8}
        };
        for (double[] bough : boughs) {
            double x = 1.6 * Math.sin(bough[0] * .16), z = -38 + .06 * bough[0], h = bough[0];
            for (int k = 0; k < bough[3]; k++) {
                double t = k / bough[3];
                log(x, (int) h, z, 1.9 * (1 - t) + .5);
                x += Math.sin(bough[1] + .5 * Math.sin(3 * t)) * .95;
                z += Math.cos(bough[1]) * .5;
                h += bough[2] * (1 - .9 * t);
                if (k > 5 && k % 4 == 2) hang((int) Math.round(x), (int) h - 1, (int) Math.round(z));
            }
        }
    }

    private void log(double mx, int h, double mz, double r) {
        for (int x = (int) (mx - r - 1); x <= mx + r + 1; x++)
            for (int z = (int) (mz - r - 1); z <= mz + r + 1; z++)
                if (Math.hypot(x - mx, z - mz) <= r)
                    c.set(
                            x,
                            h,
                            z,
                            random(x + h, z, seed + 25) < .86
                                    ? "dark_oak_wood[axis=y]"
                                    : "stripped_dark_oak_wood[axis=y]");
    }

    private void hang(int x, int h, int z) {
        for (int k = 0; k < 2; k++) if (c.air(x, h - k, z)) c.set(x, h - k, z, "iron_chain[axis=y]");
        if (c.air(x, h - 2, z)) c.set(x, h - 2, z, "shroomlight");
    }

    // ---------------------------------------------------------------- the camp

    /** Platforms of logs behind the rampart, one for every catapult. */
    private void platforms() {
        for (int[] at : CATAPULTS)
            for (int dx = -3; dx <= 3; dx++)
                for (int dz = -3; dz <= 3; dz++) {
                    int x = at[0] + dx, z = at[1] + dz;
                    if (Math.hypot(x, z) < INNER) continue;
                    boolean corner = Math.abs(dx) == 3 && Math.abs(dz) == 3,
                            side = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                    if (corner) c.fill(1, HIGH + 2, x, z, "dark_oak_log[axis=y]");
                    else {
                        c.fill(
                                1,
                                HIGH - 1,
                                x,
                                z,
                                side ? (dx + dz) % 2 == 0 ? "spruce_log[axis=y]" : "spruce_planks" : WildCanvas.AIR);
                        c.set(x, HIGH, z, "spruce_planks");
                    }
                    if (corner) c.set(x, HIGH + 3, z, "shroomlight");
                }
    }

    private void towers() {
        for (int side = -1; side <= 1; side += 2)
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++) {
                    int x = side * 11 + dx, z = 28 + dz;
                    boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2,
                            rim = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                    if (corner) c.fill(1, 16, x, z, "spruce_log[axis=y]");
                    c.set(x, 11, z, "spruce_planks");
                    if (rim && !corner) c.set(x, 12, z, "spruce_planks");
                    int roof = 17 + 2 - Math.max(Math.abs(dx), Math.abs(dz));
                    c.fill(17, roof, x, z, "brown_wool");
                    if (rim && !corner && (dx + dz) % 2 != 0) c.fill(1, 10, x, z, WildCanvas.AIR);
                    if (dx == 0 && dz == 0) c.set(x, 15, z, "shroomlight");
                }
    }

    /** Tents of hides: where, and which way their mouth looks. */
    private void tents() {
        int[][] at = {
            {-31, -4}, {31, -3}, {-30, 8}, {30, 6}, {-20, 27}, {20, 28}, {-31, 23}, {32, 24}, {-17, -30}, {17, -30}
        };
        String[] hides = {"brown_wool", "red_wool", "light_gray_wool", "orange_terracotta"};
        for (int i = 0; i < at.length; i++) {
            String hide = hides[(int) (random(i, seed, 3) * hides.length)];
            boolean along = Math.abs(at[i][0]) > Math.abs(at[i][1]);
            int foot = Math.max(0, c.top(at[i][0], at[i][1]));
            for (int u = -3; u <= 3; u++)
                for (int v = -3; v <= 3; v++) {
                    int x = at[i][0] + (along ? u : v), z = at[i][1] + (along ? v : u), top = foot + 5 - Math.abs(v);
                    if (Math.abs(v) == 3) c.fill(foot, foot + 1, x, z, hide);
                    c.fill(foot + 1, top, x, z, WildCanvas.AIR);
                    if (c.top(x, z) < foot) c.fill(c.top(x, z), foot, x, z, "dirt");
                    c.set(x, top, z, Math.floorMod(u, 3) == 0 ? "stripped_spruce_wood[axis=y]" : hide);
                    c.set(x, Math.max(foot + 1, top - 1), z, hide);
                }
            int fx = at[i][0] - (along ? 5 * Integer.signum(at[i][0]) : 0),
                    fz = at[i][1] - (along ? 0 : 5 * Integer.signum(at[i][1]));
            if (Math.hypot(fx, fz) > OUTER + .5)
                c.set(fx, c.top(fx, fz) + 1, fz, "campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]");
        }
    }

    private void woods() {
        for (int x = -WildCanvas.HALF_X + 2; x < WildCanvas.HALF_X - 2; x += 1)
            for (int z = -WildCanvas.HALF_Z + 2; z < WildCanvas.HALF_Z - 2; z += 1) {
                double far = Math.hypot(x, z);
                if (far < 34 || Math.abs(x) < 6 && z > 0 || Math.abs(x) < 13 && z < -25) continue;
                if (random(x, z, seed + 30) > .035 * Math.min(1, (far - 32) / 6)) continue;
                int top = c.top(x, z);
                String ground = c.get(x, top, z);
                if (ground.equals("grass_block") || ground.equals("podzol") || ground.equals("moss_block"))
                    WildFlora.grow(c, 0, x, top, z, .35 + .6 * random(z, x, seed + 31), seed);
            }
        for (int x = -WildCanvas.HALF_X; x < WildCanvas.HALF_X; x++)
            for (int z = -WildCanvas.HALF_Z; z < WildCanvas.HALF_Z; z++) {
                if (Math.hypot(x, z) < OUTER || random(x, z, seed + 32) > .3) continue;
                int top = c.top(x, z);
                if (c.get(x, top, z).equals("grass_block"))
                    c.add(x, top + 1, z, random(z, x, seed + 33) < .7 ? "short_grass" : "fern");
            }
    }

    /** Rags of the clan on the palisade, all round the yard. */
    private void banners() {
        String[] ways = {"south", "east", "north", "west"};
        for (int i = 0; i < 12; i++) {
            double angle = 2 * Math.PI * (i + .5) / 12;
            int x = (int) Math.round(CAMP.side * Math.sin(angle)), z = (int) Math.round(CAMP.side * Math.cos(angle));
            while (Math.hypot(x, z) > CAMP.side) {
                if (Math.abs(x) > Math.abs(z)) x -= Integer.signum(x);
                else z -= Integer.signum(z);
            }
            // It hangs on the log behind it and looks the other way.
            for (int k = 0; k < 4; k++) {
                int dx = k == 1 ? 1 : k == 3 ? -1 : 0, dz = k == 0 ? 1 : k == 2 ? -1 : 0;
                if (x * dx + z * dz >= 0 || !c.get(x - dx, 4, z - dz).contains("_log")) continue;
                c.set(x, 4, z, (i % 3 == 1 ? "black" : "red") + "_wall_banner[facing=" + ways[k] + "]");
                break;
            }
        }
    }

    // ---------------------------------------------------------------- what everybody needs

    /** Nothing may stand on the ground people fight on. */
    private void clear() {
        for (int x = -21; x <= 21; x++)
            for (int z = -21; z <= 21; z++) if (Math.hypot(x, z) <= CAMP.side) c.fill(1, 16, x, z, WildCanvas.AIR);
    }

    private void edge() {
        for (int x = -22; x <= 22; x++)
            for (int z = -22; z <= 22; z++) {
                if (Math.hypot(x, z) <= CAMP.side) continue;
                boolean next = false;
                for (int dx = -1; dx <= 1; dx++)
                    for (int dz = -1; dz <= 1; dz++) next |= Math.hypot(x + dx, z + dz) <= CAMP.side;
                if (next) for (int h = 1; h <= WALL; h++) c.add(x, h, z, "barrier");
            }
    }

    private void light() {
        for (int x = -20; x <= 20; x += 4)
            for (int z = -20; z <= 20; z += 4) if (CAMP.edge(x, z) < -.6) c.add(x, 3, z, "light[level=15]");
        for (int x = -36; x <= 36; x += 6)
            for (int z = -40; z <= 40; z += 6)
                if (Math.hypot(x, z) > CAMP.side + 1) c.add(x, c.top(x, z) + 2, z, "light[level=12]");
    }
}
