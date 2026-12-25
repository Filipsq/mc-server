package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.SHRINE;
import static pl.mchosting.server.legendy.Wilds.noise;
import static pl.mchosting.server.legendy.Wilds.random;

/**
 * Builds the lair of the jade kitsune: a courtyard of raked gravel with six sides and a great red gate in the middle of
 * each, on a clearing in a bamboo grove. Behind the northern gate, the tallest one, steps lead up to her shrine; the
 * party comes from the south, through a row of smaller gates.
 */
final class ShrineLair {
    /** Height of the invisible wall round the courtyard. */
    private static final int WALL = 9;
    /** How far from the middle the gates stand, how far their posts are apart, and how high their upper beams are. */
    static final double GATES = 21.2;

    private static final double POSTS = 4.6;
    private static final int HIGH = 9;
    /** The same for the northern one, on whose beam she waits. */
    static final int TALLEST = 13;
    /** The white wall between the gates: how far behind the edge its middle is, and how high it is under its tiles. */
    private static final double FENCE = 1.7;

    private static final int PLASTER = 3;
    /** Her shrine: the platform it stands on, where its steps begin, and the line of its ridge. */
    private static final int PLATFORM = 4, STEPS = -24, RIDGE = -36;

    private static final String RED = "red_concrete", BLACK = "black_concrete";
    private static final String TILE = "waxed_oxidized_cut_copper", OLD_TILE = "waxed_weathered_cut_copper";
    private static final String BAMBOO = "bamboo_block[axis=y]", LEAF = "jungle_leaves[persistent=true]";
    private static final String CHERRY = "cherry_leaves[persistent=true]", TRUNK = "cherry_wood[axis=y]";
    private static final String PAPER = "ochre_froglight[axis=y]", WHITE_LIGHT = "pearlescent_froglight[axis=y]";

    private final WildCanvas c = new WildCanvas();
    private final int seed;

    private ShrineLair(int level) {
        seed = level * 100 + 61;
    }

    static WildCanvas build(int level) {
        ShrineLair b = new ShrineLair(level);
        b.land();
        b.ponds();
        b.fence();
        b.shrine();
        b.grove();
        b.undergrowth();
        for (int i = 0; i < 6; i++) if (i % 3 != 0) b.path(i * Math.PI / 3);
        b.passage();
        b.clear();
        for (int i = 0; i < 6; i++) b.gate(i * Math.PI / 3, GATES, POSTS, i == 3 ? TALLEST : HIGH);
        for (int i = 0; i < 6; i++) b.lantern(i * Math.PI / 3 + Math.PI / 6);
        b.edge();
        b.light();
        return b.c;
    }

    // ---------------------------------------------------------------- the ground

    /** How high the land is: flat round the courtyard, and hills behind it, but none where the moon stands. */
    private int height(int x, int z) {
        double d = SHRINE.wall(x, z);
        if (d < 4) return 0;
        double hills = .6 * noise(x, z, 13, seed + 5) + .4 * noise(x, z, 6, seed + 6);
        double climb = Math.clamp((d - 4) / 15, 0, 1);
        double open = z < 0 ? Math.clamp((Math.abs(x) - 13) / 12.0, 0, 1) : 1;
        return Math.clamp((int) (climb * climb * (4 + 13 * hills) * (.25 + .75 * open)), 0, 20);
    }

    private void land() {
        for (int x = -WildCanvas.HALF_X; x < WildCanvas.HALF_X; x++)
            for (int z = -WildCanvas.HALF_Z; z < WildCanvas.HALF_Z; z++) {
                if (SHRINE.inside(x, z)) {
                    c.fill(WildBuilder.FLOOR, -1, x, z, "stone");
                    c.set(x, 0, z, floor(x, z));
                    continue;
                }
                int top = height(x, z);
                for (int h = WildBuilder.FLOOR; h < top; h++)
                    c.set(x, h, z, noise(x + .5 * h, z, 5, seed + 13) > .6 ? "mossy_cobblestone" : "stone");
                c.set(x, top, z, turf(x, z));
            }
    }

    private String turf(int x, int z) {
        double patch = noise(x, z, 6, seed + 12);
        return patch > .68 ? "podzol" : patch < .3 ? "grass_block" : "moss_block";
    }

    /** Gravel raked in lines round the middle, a band of stone along the edge, and steps of stone towards the gates. */
    private String floor(int x, int z) {
        double in = -SHRINE.wall(x, z), far = Math.hypot(x, z);
        if (in < 1.3) return random(x, z, seed + 7) < .2 ? "mossy_stone_bricks" : "stone_bricks";
        if (in < 2.3) return "polished_andesite";
        if (far < 3.4) return far > 2.4 ? TILE : far > 1.2 ? "polished_diorite" : "chiseled_quartz_block";
        for (int i = 0; i < 6; i++) {
            double way = i * Math.PI / 3, along = x * Math.sin(way) + z * Math.cos(way);
            double aside = x * Math.cos(way) - z * Math.sin(way);
            if (along < 0) continue;
            double stone = Math.IEEEremainder(along - 5.4, 3.2);
            if (Math.hypot(stone, aside) < 1.25) return "polished_andesite";
        }
        // The rake went round the middle first and then along the walls.
        double line = far < 12 ? far : in + 3;
        return Math.floorMod((int) Math.floor(line), 3) == 0 ? "light_gray_concrete_powder" : "white_concrete_powder";
    }

    /** Still water on both sides of the steps. */
    private void ponds() {
        for (int side = -1; side <= 1; side += 2)
            for (int x = 7; x <= 21; x++)
                for (int z = -34; z <= -23; z++) {
                    double far = Math.hypot((x - 13.5) / 6.4, (z + 28) / 4.6) + .25 * (noise(x, z, 3, seed + 9) - .5);
                    int px = side * x;
                    if (SHRINE.wall(px, z) < 3.4 || far > 1.2) continue;
                    for (int h = 1; h <= 6; h++) c.set(px, h, z, WildCanvas.AIR);
                    if (far > 1) {
                        c.set(px, 0, z, random(px, z, seed + 10) < .5 ? "mossy_cobblestone" : "stone");
                        continue;
                    }
                    c.set(px, -3, z, random(px, z, seed + 11) < .12 ? "sea_lantern" : "gravel");
                    c.fill(-2, 0, px, z, "water");
                    if (random(px, z, seed + 14) < .1) c.set(px, 1, z, "lily_pad");
                }
    }

    // ---------------------------------------------------------------- what stands round the courtyard

    /** A gate that looks at the middle of the courtyard, whichever way it stands. */
    private void gate(double way, double far, double posts, int high) {
        int reach = (int) Math.ceil(far + posts + 6);
        for (int x = -reach; x <= reach; x++)
            for (int z = -reach; z <= reach; z++) {
                double along = x * Math.sin(way) + z * Math.cos(way) - far,
                        aside = x * Math.cos(way) - z * Math.sin(way);
                double out = Math.abs(aside);
                if (Math.abs(along) > .87 || out > posts + 3.1) continue;
                if (Math.abs(out - posts) < .87) for (int h = 0; h < high; h++) c.set(x, h, z, h < 2 ? BLACK : RED);
                if (out < posts + 1.6) c.set(x, high - 3, z, RED);
                if (out < 1) c.fill(high - 2, high - 1, x, z, "gold_block");
                // The ends of the upper beam point up a little.
                int lift = out > posts + 1.9 ? 1 : 0;
                c.set(x, high + lift, z, RED);
                c.set(x, high + 1 + lift, z, BLACK);
            }
    }

    /** A stone lantern in a corner of the courtyard. */
    private void lantern(double way) {
        double far = SHRINE.side + 1.6;
        int x = (int) Math.rint(far * Math.sin(way)), z = (int) Math.rint(far * Math.cos(way));
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                c.fill(1, 9, x + dx, z + dz, WildCanvas.AIR);
                c.fill(0, 1, x + dx, z + dz, "stone_bricks");
                c.set(x + dx, 6, z + dz, "stone_bricks");
                boolean corner = dx != 0 && dz != 0;
                if (!corner) c.set(x + dx, 7, z + dz, "stone_brick_slab[type=bottom]");
                c.set(x + dx, 5, z + dz, corner ? "stone_brick_wall[up=true]" : PAPER);
                c.set(x + dx, 4, z + dz, corner ? WildCanvas.AIR : "stone_brick_slab[type=top]");
            }
        c.fill(2, 4, x, z, "polished_andesite");
    }

    /** White plaster under tiles of jade from gate to gate. */
    private void fence() {
        for (int x = -32; x <= 32; x++)
            for (int z = -32; z <= 32; z++) {
                double off = SHRINE.wall(x, z) - FENCE;
                if (Math.abs(off) > 1.7 || Math.abs(aside(x, z)) < POSTS - .6) continue;
                if (Math.abs(off) < .75) {
                    c.set(x, 1, z, "stone_bricks");
                    c.fill(2, PLASTER, x, z, beam(x, z) ? "stripped_dark_oak_wood[axis=y]" : "white_terracotta");
                    c.set(x, PLASTER + 1, z, TILE);
                    c.set(x, PLASTER + 2, z, "waxed_oxidized_cut_copper_slab[type=bottom]");
                } else c.set(x, PLASTER + 1, z, "waxed_oxidized_cut_copper_slab[type=bottom]");
            }
    }

    /** Whether a post of the wall stands here: every few blocks along each side. */
    private static boolean beam(int x, int z) {
        return Math.abs(Math.IEEEremainder(aside(x, z), 4)) < .6;
    }

    /** How far this is to the side of the way through the nearest gate. */
    private static double aside(int x, int z) {
        double way = Math.rint(Math.atan2(x, z) / (Math.PI / 3)) * Math.PI / 3;
        return x * Math.cos(way) - z * Math.sin(way);
    }

    /** A way of old stones that leads from a gate into the dark between the stems. */
    private void path(double way) {
        for (int x = -34; x <= 34; x++)
            for (int z = -34; z <= 34; z++) {
                double along = x * Math.sin(way) + z * Math.cos(way);
                double aside = Math.abs(x * Math.cos(way) - z * Math.sin(way) + 1.6 * Math.sin((along - 20) * .3));
                if (along < 19 || along > 33 || aside > 3.6 || SHRINE.inside(x, z)) continue;
                c.fill(1, 8, x, z, WildCanvas.AIR);
                if (aside < 2.4) c.set(x, 0, z, random(x, z, seed + 36) < .35 ? "mossy_stone_bricks" : "stone_bricks");
            }
    }

    // ---------------------------------------------------------------- her shrine

    private void shrine() {
        // The platform and the steps up to it.
        for (int x = -15; x <= 15; x++)
            for (int z = -43; z <= STEPS - PLATFORM; z++) {
                boolean rim = Math.abs(x) == 15 || z == STEPS - PLATFORM || z == -43;
                for (int h = 0; h <= PLATFORM; h++)
                    c.set(
                            x,
                            h,
                            z,
                            h == PLATFORM
                                    ? rim ? "polished_andesite" : "dark_oak_planks"
                                    : random(x + 31 * h, z, seed + 15) < .25 ? "mossy_stone_bricks" : "stone_bricks");
                c.fill(PLATFORM + 1, 12, x, z, WildCanvas.AIR);
                if (rim && Math.abs(x) > 5 && (x + z) % 3 != 0) c.set(x, PLATFORM + 1, z, RED);
            }
        for (int x = -5; x <= 5; x++)
            for (int z = STEPS; z <= -20; z++)
                if (!SHRINE.inside(x, z))
                    c.set(x, 0, z, random(x, z, seed + 16) < .3 ? "mossy_stone_bricks" : "stone_bricks");
        for (int x = -5; x <= 5; x++)
            for (int step = 0; step < PLATFORM; step++) {
                int z = STEPS - step;
                c.fill(0, step, x, z, "stone_bricks");
                c.set(
                        x,
                        step + 1,
                        z,
                        Math.abs(x) == 5 ? "stone_bricks" : "stone_brick_stairs[facing=north,half=bottom]");
                if (Math.abs(x) == 5) c.set(x, step + 2, z, "stone_brick_slab[type=bottom]");
            }
        hall();
        roof(RIDGE, 11.5, 8.2, PLATFORM + 6, 5.4);
        for (int side = -1; side <= 1; side += 2) statue(side * 7, STEPS + 1);
    }

    /** Red posts, white walls, and doors of paper with the light behind them. */
    private void hall() {
        int front = RIDGE + 4, back = RIDGE - 5;
        for (int x = -9; x <= 9; x++)
            for (int z = back; z <= front; z++) {
                boolean wall = Math.abs(x) == 9 || z == back || z == front;
                if (!wall) {
                    c.set(x, PLATFORM + 6, z, "dark_oak_planks");
                    if (z == front - 1) c.fill(PLATFORM + 1, PLATFORM + 5, x, z, PAPER);
                    continue;
                }
                boolean post = Math.abs(x) % 3 == 0 && (z == front || z == back) || Math.abs(x) == 9 && z % 3 == 0;
                for (int h = PLATFORM + 1; h <= PLATFORM + 5; h++) {
                    boolean door = z == front && Math.abs(x) < 6 && h < PLATFORM + 5;
                    String paper = h == PLATFORM + 3 ? "stripped_dark_oak_wood[axis=x]" : "white_stained_glass";
                    c.set(x, h, z, post ? RED : door ? paper : h == PLATFORM + 5 ? RED : "white_terracotta");
                }
            }
        // The porch in front of it.
        for (int x : new int[] {-9, -4, 4, 9}) c.fill(PLATFORM + 1, PLATFORM + 5, x, front + 3, RED);
        for (int x = -9; x <= 9; x++) c.set(x, PLATFORM + 5, front + 3, RED);
        // Paper lanterns hang there.
        for (int x : new int[] {-7, -2, 2, 7}) {
            c.set(x, PLATFORM + 4, front + 3, WHITE_LIGHT);
            c.set(x, PLATFORM + 3, front + 3, "gold_block");
        }
    }

    /**
     * A roof with a ridge along x: steep above and flat at its eaves, whose corners point up.
     *
     * @param wide half its length along the ridge, {@code deep} from the ridge to the eaves
     */
    private void roof(int ridge, double wide, double deep, int eaves, double rises) {
        for (int x = -16; x <= 16; x++)
            for (int z = ridge - 10; z <= ridge + 10; z++) {
                double out = Math.abs(z - ridge) / deep, end = Math.max(0, Math.abs(x) - wide) / 3.2;
                double down = Math.max(out, end > 0 ? .55 + .45 * end : 0);
                if (down > 1.02 || end > 1) continue;
                double lift = 1.7 * Math.pow(Math.clamp(Math.abs(x) / (wide + 3.2), 0, 1), 4) * out * out;
                double high = eaves + rises * Math.pow(1 - Math.min(1, down), 1.45) + lift;
                int top = (int) Math.floor(high);
                boolean half = high - top < .5;
                for (int h = top - (down > .93 ? 0 : 1); h < top; h++) c.set(x, h, z, "dark_oak_planks");
                boolean rib = Math.floorMod(x, 3) == 0;
                c.set(x, top, z, rib ? OLD_TILE : TILE);
                if (!half) c.set(x, top + 1, z, "waxed_oxidized_cut_copper_slab[type=bottom]");
                // Red rafters under the eaves.
                if (down > .8 && rib) c.set(x, top - 1, z, RED);
            }
        int top = eaves + (int) Math.round(rises);
        for (int x = (int) -wide; x <= wide; x++) c.set(x, top + 1, ridge, BLACK);
        for (int side = -1; side <= 1; side += 2)
            for (int h = 1; h <= 3; h++)
                c.set(side * (int) (wide + (h > 1 ? 1 : 0)), top + h, ridge, h == 3 ? "gold_block" : BLACK);
    }

    /** One of the two foxes of stone that watch the steps. */
    private void statue(int x, int z) {
        for (int dx = -1; dx <= 1; dx++) for (int dz = -2; dz <= 2; dz++) c.fill(0, 1, x + dx, z + dz, "stone_bricks");
        String stone = "smooth_quartz";
        for (int dx = -1; dx <= 1; dx++) {
            c.fill(2, 3, x + dx, z - 1, stone);
            c.set(x + dx, 2, z, stone);
        }
        c.fill(2, 5, x, z, stone);
        c.fill(4, 5, x, z - 1, stone);
        for (int dx = -1; dx <= 1; dx += 2) c.set(x + dx, 2, z + 1, stone);
        for (int dx = -1; dx <= 1; dx++) {
            c.set(x + dx, 6, z, stone);
            c.set(x + dx, 7, z, dx == 0 ? stone : "quartz_slab[type=bottom]");
        }
        c.set(x, 6, z + 1, stone);
        c.set(x, 5, z + 1, "red_wool");
        c.fill(4, 7, x, z - 2, stone);
    }

    // ---------------------------------------------------------------- the grove

    private void grove() {
        for (int x = -39; x < 39; x++)
            for (int z = -43; z < 43; z++) {
                double d = SHRINE.wall(x, z), thick = noise(x, z, 7, seed + 21);
                if (d < 4 || Math.abs(x) < 5 && z > 0 || !ground(x, z)) continue;
                if (random(x, z, seed + 22) > .05 + .12 * thick) continue;
                // Low in the north, where the moon stands behind the shrine.
                int tall = 13 + (int) (9 * random(z, x, seed + 23));
                if (z < -20 && Math.abs(x) < 22) tall = 7 + (int) (4 * random(z, x, seed + 23));
                stem(x, z, tall);
            }
        cherry(-24, -23, 9, 5.2);
        cherry(25, -22, 10, 5.6);
        cherry(-29, 12, 11, 6);
        cherry(29, 13, 10, 5.6);
        cherry(-12, 27, 9, 5);
        cherry(13, 28, 10, 5.2);
        cherry(-31, -7, 8, 4.6);
        cherry(31, -6, 9, 4.8);
    }

    private boolean ground(int x, int z) {
        String soil = c.get(x, c.top(x, z), z);
        return soil.equals("moss_block") || soil.equals("podzol") || soil.equals("grass_block");
    }

    /** A stem of bamboo as thick as an arm; its top bends towards the courtyard. */
    private void stem(int x, int z, int tall) {
        int foot = c.top(x, z), top = Math.min(foot + tall, WildCanvas.HIGH - 3);
        c.fill(foot + 1, top, x, z, BAMBOO);
        double far = Math.hypot(x, z);
        int inX = (int) Math.rint(-x / far), inZ = (int) Math.rint(-z / far);
        c.add(x, top + 1, z, LEAF);
        c.add(x + inX, top + 1, z + inZ, LEAF);
        c.add(x + inX, top, z + inZ, LEAF);
        for (int k = 0; k < 7; k++) {
            int h = top - (int) (tall * .55 * random(k, x + z, seed + 24));
            int dx = (int) (3 * random(x, k, seed + 25)) - 1, dz = (int) (3 * random(k, z, seed + 26)) - 1;
            c.add(x + dx, h, z + dz, LEAF);
            if (k % 2 == 0) c.add(x + 2 * dx, h, z + 2 * dz, LEAF);
        }
    }

    /** A cherry in bloom, and its petals round it. */
    private void cherry(int x, int z, int tall, double wide) {
        int foot = c.top(x, z);
        while (foot > 0 && !ground(x, z)) {
            c.set(x, foot, z, WildCanvas.AIR);
            foot = c.top(x, z);
        }
        double inX = -x / Math.hypot(x, z), inZ = -z / Math.hypot(x, z);
        int topX = x, topZ = z;
        for (int h = 1; h <= tall; h++) {
            double lean = 3.4 * Math.pow(h / (double) tall, 2);
            topX = (int) Math.rint(x + lean * inX);
            topZ = (int) Math.rint(z + lean * inZ);
            c.set(topX, foot + h, topZ, TRUNK);
            if (h < tall * .6) c.set(topX + 1, foot + h, topZ, TRUNK);
        }
        for (int dx = -8; dx <= 8; dx++)
            for (int dy = -4; dy <= 4; dy++)
                for (int dz = -8; dz <= 8; dz++) {
                    double out = Math.hypot(dx, dz) / wide, up = dy / (wide * .52);
                    double rough = .5 * noise(topX + dx + 1.7 * dy, topZ + dz, 2.6, seed + 27);
                    if (out * out + up * up < 1.12 - rough) c.add(topX + dx, foot + tall + dy, topZ + dz, CHERRY);
                    else if (dy == -3 && out < 1 && random(topX + dx, topZ + dz, seed + 28) < .16)
                        for (int k = 0; k < 3; k++) c.add(topX + dx, foot + tall + dy - k + 1, topZ + dz, CHERRY);
                }
    }

    private void undergrowth() {
        for (int x = -WildCanvas.HALF_X; x < WildCanvas.HALF_X; x++)
            for (int z = -WildCanvas.HALF_Z; z < WildCanvas.HALF_Z; z++) {
                if (SHRINE.wall(x, z) < 3 || !ground(x, z)) continue;
                double kind = random(x, z, seed + 30), wild = noise(x, z, 4, seed + 31);
                int top = c.top(x, z);
                if (kind > .55 * wild) continue;
                c.add(
                        x,
                        top + 1,
                        z,
                        kind < .05
                                ? "pink_tulip"
                                : kind < .1
                                        ? "azalea"
                                        : kind < .22 ? "fern" : kind < .3 ? "moss_carpet" : "short_grass");
            }
        // Lanterns of paper on some of the stems.
        for (int i = 0; i < 260; i++) {
            int x = (int) (random(i, 1, seed + 32) * 76) - 38, z = (int) (random(i, 2, seed + 33) * 84) - 42;
            int h = c.top(x, z) + 1 + (int) (3 * random(i, 3, seed + 34));
            double d = SHRINE.wall(x, z);
            boolean stem = c.get(x + 1, h, z).equals(BAMBOO)
                    || c.get(x - 1, h, z).equals(BAMBOO)
                    || c.get(x, h, z + 1).equals(BAMBOO)
                    || c.get(x, h, z - 1).equals(BAMBOO);
            if (stem && d > 4 && d < 14 && h < 16) c.add(x, h, z, i % 3 == 0 ? WHITE_LIGHT : PAPER);
        }
    }

    // ---------------------------------------------------------------- what everybody needs

    /** The way the party has come: under a row of red gates. */
    private void passage() {
        for (int x = -4; x <= 4; x++)
            for (int z = 20; z <= 43; z++) {
                c.fill(1, 8, x, z, WildCanvas.AIR);
                c.set(
                        x,
                        0,
                        z,
                        Math.abs(x) < 2
                                ? "polished_andesite"
                                : random(x, z, seed + 35) < .3 ? "mossy_stone_bricks" : "stone_bricks");
            }
        for (int z = 25; z <= 43; z += 3) gate(0, z, 3, 6);
        for (int x = -4; x <= 4; x++) for (int h = 1; h <= 8; h++) c.set(x, h, 43, BLACK);
    }

    /** Nothing may stand on the ground people fight on. */
    private void clear() {
        for (int x = -24; x <= 24; x++)
            for (int z = -21; z <= 21; z++)
                if (SHRINE.wall(x, z) < .6) c.fill(1, WildCanvas.HIGH, x, z, WildCanvas.AIR);
    }

    private void edge() {
        for (int x = -25; x <= 25; x++)
            for (int z = -22; z <= 22; z++) {
                if (SHRINE.inside(x, z)) continue;
                boolean next = false;
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) next |= SHRINE.inside(x + dx, z + dz);
                if (next) for (int h = 1; h <= WALL; h++) c.add(x, h, z, "barrier");
            }
    }

    /** It is night here: enough light to see everything, and more of it round the lanterns. */
    private void light() {
        for (int x = -22; x <= 22; x += 4)
            for (int z = -20; z <= 20; z += 4) if (SHRINE.edge(x, z) < -.6) c.add(x, 3, z, "light[level=11]");
        for (int x = -36; x <= 36; x += 6)
            for (int z = -42; z <= 42; z += 6) {
                int top = c.top(x, z);
                if (SHRINE.wall(x, z) > 1 && top < 30) c.add(x, top + 2, z, "light[level=10]");
                if (SHRINE.wall(x, z) > 3)
                    c.add(x, c.get(x, 6, z).equals(WildCanvas.AIR) ? 6 : 9, z, "light[level=11]");
            }
    }
}
