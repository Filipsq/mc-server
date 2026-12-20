package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Colosseum.*;

/**
 * Blocks of the Colosseum lobby, one column at a time, as block-state strings ("smooth_sandstone",
 * "dark_oak_stairs[facing=north]"). Pure: {@link Islands} turns the strings into block data, tests and the preview
 * renderer read them directly. Everything stands on the geometry of {@link Colosseum}.
 */
final class Lobby {
    /** Receives the blocks of one column; {@code y} is the world height. Later blocks replace earlier ones. */
    interface Column {
        void set(int y, String block);
    }

    static final String AIR = "air";
    private static final String PAVING = "smooth_sandstone";
    private static final String ROAD = "calcite";
    private static final String EDGE = "polished_andesite";
    private static final String STONE = "smooth_sandstone";
    private static final String TRIM = "cut_sandstone";
    private static final String CHISELED = "chiseled_sandstone";
    private static final String QUARTZ = "smooth_quartz";
    private static final String BANNER = "cyan_wall_banner";
    private static final String LANTERN = "lantern[hanging=false]";
    private static final String HANGING = "lantern[hanging=true]";
    private static final String LEAVES = "oak_leaves[persistent=true]";
    private static final String AZALEA = "azalea_leaves[persistent=true]";
    private static final String BLOOM = "flowering_azalea_leaves[persistent=true]";
    /** Pedestal blocks of the five egg tiers (two terraces each). */
    static final String[] PEDESTALS = {"calcite", "waxed_oxidized_copper", "lapis_block", "amethyst_block", "gold_block"
    };

    /** Radius of the grass island around the walls. */
    static final int ISLAND = 92;

    private final int x, z;
    private final double r;
    private final Column out;

    private Lobby(int x, int z, Column out) {
        this.x = x;
        this.z = z;
        this.r = Math.hypot(x, z);
        this.out = out;
    }

    /** Writes the column at local {@code x, z} of one lobby instance. */
    static void column(int x, int z, Column out) {
        new Lobby(x, z, out).build();
    }

    private void set(int h, String block) {
        out.set(FLOOR + h, block);
    }

    private void fill(int from, int to, String block) {
        for (int h = from; h <= to; h++) set(h, block);
    }

    /** Deterministic noise in [0, 1) for this column and a salt. */
    private double noise(int salt) {
        long n = x * 73856093L ^ z * 19349663L ^ salt * 83492791L;
        n = (n ^ (n >>> 13)) * 0x5bd1e995L;
        return ((n ^ (n >>> 15)) & 0xFFFF) / 65536.0;
    }

    private void build() {
        if (r >= ISLAND) return;
        foundation();
        for (Bastion b : BASTIONS)
            if (Math.abs(x - b.x()) <= b.half() && Math.abs(z - b.z()) <= b.half()) {
                bastion(b);
                return;
            }
        if (gateTower()) return;
        if (r >= WALL_INNER && r < WALL_RADIUS + 1) {
            wall();
            return;
        }
        if (r >= WALL_RADIUS + 1) {
            outside();
            return;
        }
        paving();
        if (amphitheatre()) {
            banners();
            return;
        }
        compass();
        forge();
        trainingYard();
        fountain();
        grove();
        guildHall();
        dais();
        planters();
        lamps();
        wallBanner();
        banners();
    }

    private void banners() {
        if (gateBanner(x, z)) set(14, BANNER + "[facing=north]");
        if (hallBanner(x, z)) set(7, BANNER + "[facing=east]");
        if (daisBanner(x, z)) set(6, BANNER + "[facing=west]");
        if (backBanner(x, z)) {
            double angle = focusAngle(x, z);
            String facing = Math.abs(angle) < Math.PI / 4 ? "south" : angle > 0 ? "west" : "east";
            set(ROWS * RISE + 9, BANNER + "[facing=" + facing + "]");
        }
    }

    // ------------------------------------------------------------------ ground

    private void foundation() {
        int depth = r < WALL_RADIUS + 1 ? 14 : (int) (4 + (ISLAND - r) * .5);
        int bottom = -Math.min(depth, 14);
        fill(bottom, -4, noise(1) < .3 ? "andesite" : "stone");
        fill(-3, -1, r < WALL_RADIUS + 1 ? "sandstone" : "dirt");
        set(0, r < WALL_RADIUS + 1 ? PAVING : "grass_block");
    }

    private void outside() {
        bastionBanner();
        if (z > 0 && Math.abs(x) <= 3) {
            set(0, Math.abs(x) == 3 ? EDGE : ROAD);
            return;
        }
        if (r < WALL_RADIUS + 2.2) {
            set(0, "stone_bricks");
            return;
        }
        // A ring of cypresses, away from the bastions and the road to the gate.
        double angle = Math.atan2(x, -z), step = Math.PI / 14;
        double near = Math.rint(angle / step) * step;
        double cx = 81 * Math.sin(near), cz = -81 * Math.cos(near);
        double d = Math.hypot(x - cx, z - cz);
        boolean bastion = Math.abs(Math.abs(Math.sin(near)) - Math.abs(Math.cos(near))) < .3;
        if (!bastion && !(cz > 0 && Math.abs(cx) < 12) && d < 2.2) {
            int top = 9 + (int) (noise(9) * 3);
            if (d < .6) fill(1, 2, "dark_oak_log");
            for (int h = 2; h <= top; h++)
                if (d < 1.9 - (h - 2) * 1.4 / (top - 1)) set(h, "spruce_leaves[persistent=true]");
            if (d < .6) set(top + 1, "spruce_leaves[persistent=true]");
            return;
        }
        if (noise(3) < .08) set(1, "short_grass");
        else if (noise(3) < .1) set(1, "oxeye_daisy");
    }

    private void paving() {
        set(0, noise(2) < .07 ? "sandstone" : PAVING);
        int u = Math.abs(x), v = Math.abs(z);
        if (r >= 12.5 && r < 16) {
            set(0, r < 13.5 || r >= 15 ? EDGE : ROAD);
            return;
        }
        if (r < 12.5) return;
        double perp = -1, half = 3;
        if (u <= 3 && r < WALL_INNER) perp = u;
        else if (v <= 3 && u < 37) perp = v;
        else if (r < 31 && z > 0 && Math.abs(u - v) / Math.sqrt(2) < 2.6) {
            perp = Math.abs(u - v) / Math.sqrt(2);
            half = 2.6;
        }
        if (perp < 0) return;
        boolean inlay = perp < .5 && (u <= 3 ? Math.floorMod(z, 8) == 0 : v <= 3 && Math.floorMod(x, 8) == 0);
        set(0, perp > half - 1 ? EDGE : inlay ? "chiseled_quartz_block" : ROAD);
    }

    private void compass() {
        if (r >= 12.5) return;
        double theta = Math.atan2(x, -z);
        double quarter = Math.PI / 2, eighth = Math.PI / 4;
        String block;
        if (r < 9) block = "calcite";
        else if (r < 11) {
            double tick = theta / (Math.PI / 8);
            block = Math.abs(tick - Math.rint(tick)) * Math.PI / 8 * r < .6 ? TRIM : "waxed_oxidized_copper";
        } else
            block = Math.abs(theta / eighth - Math.rint(theta / eighth)) * eighth * r < .8
                    ? "gold_block"
                    : "quartz_bricks";
        // The eight-pointed star: long points to the sides of the world, short ones between them.
        double main = Math.rint(theta / quarter) * quarter, diagonal = Math.floor(theta / quarter) * quarter + eighth;
        double along = r * Math.cos(theta - main), side = r * Math.sin(theta - main);
        double along2 = r * Math.cos(theta - diagonal), side2 = r * Math.sin(theta - diagonal);
        if (Math.abs(side) <= 2.4 * (1 - along / 11.8) + .05 && along > 0)
            block = along > 8.6 && Math.abs(main) < .1
                    ? "gold_block"
                    : side > 0 ? "dark_oak_planks" : "stripped_dark_oak_wood";
        else if (Math.abs(side2) <= 1.6 * (1 - along2 / 7.6) + .05 && along2 > 0)
            block = side2 > 0 ? "polished_andesite" : "andesite";
        if (r < 1.5) block = x == 0 && z == 0 ? "lodestone" : "gold_block";
        set(0, block);
    }

    private void lamps() {
        int u = Math.abs(x), v = Math.abs(z);
        boolean post = u == 5 && (z == 20 || z == 32 || z == 44 || z == 54) || v == 5 && (u == 20 || u == 29);
        if (!post) return;
        fill(1, 2, "stone_brick_wall");
        set(3, LANTERN);
    }

    private void planters() {
        int[][] spots = {{-21, -21}, {21, -21}, {-25, 11}, {25, 11}, {-11, 25}, {11, 25}};
        for (int[] spot : spots) {
            double d = Math.hypot(x - spot[0], z - spot[1]);
            for (int h = 5; h <= 9; h++) {
                double radius = 3.4 - Math.abs(h - 6.6) * .9;
                if (d < radius && (d >= .6 || h > 6)) set(h, noise(h) < .2 ? BLOOM : AZALEA);
            }
            if (d >= 4) continue;
            if (d >= 3.1) {
                set(1, "stone_bricks");
                return;
            }
            set(1, "grass_block");
            if (d < .6) {
                fill(2, 6, "dark_oak_log");
                return;
            }
            double n = noise(4);
            if (n < .3) set(2, n < .1 ? "oxeye_daisy" : n < .2 ? "azure_bluet" : "lily_of_the_valley");
            return;
        }
    }

    private void wallBanner() {
        if (r < WALL_INNER - 1 || r >= WALL_INNER || z > 0 && Math.abs(x) < 12) return;
        double bay = bay(), u = bayOffset(bay);
        if (Math.abs(u) < 2.6 || Math.floorMod((int) Math.floor(bay + .5), 4) != 0) return;
        String facing = Math.abs(x) > Math.abs(z) ? x > 0 ? "west" : "east" : z > 0 ? "north" : "south";
        set(15, BANNER + "[facing=" + facing + "]");
    }

    // ------------------------------------------------------------------ ring wall

    private static final int BAYS = 64;

    /** Bay coordinate: whole numbers at the middle of a pier. */
    private double bay() {
        return (Math.atan2(x, -z) / (2 * Math.PI) + 1) * BAYS;
    }

    /** Distance along the wall from the middle of the bay's opening, in blocks. */
    private double bayOffset(double bay) {
        return (bay - Math.floor(bay) - .5) * 2 * Math.PI * r / BAYS;
    }

    private void wall() {
        double e = r - WALL_INNER, bay = bay(), u = Math.abs(bayOffset(bay));
        boolean gate = z > 0 && Math.abs(x) <= GATE_HALF;
        boolean opening = u < 1.9;
        if (e >= 8) {
            set(0, gate ? ROAD : "stone_bricks");
            if (!gate) set(1, "stone_brick_slab[type=bottom]");
            return;
        }
        fill(1, WALL_HEIGHT - 1, "sandstone");
        set(0, gate ? ROAD : PAVING);
        if (e < 1 || e >= 7 && e < 8) {
            // Ground arcade: arches with a dark recess behind.
            for (int h = 1; h <= 8; h++) {
                boolean arch = opening && (h <= 6 || h == 7 && u < 1.1);
                set(h, arch ? AIR : h >= 7 && opening ? TRIM : h == 1 ? "stone_bricks" : u > 2.4 ? TRIM : STONE);
            }
            if (opening) set(8, u < .6 ? CHISELED : TRIM);
            fill(9, 9, QUARTZ);
            // Upper arcade, open into the gallery, with a balustrade.
            for (int h = 10; h <= 17; h++) {
                boolean arch = opening && h >= 11 && (h <= 15 || h == 16 && u < 1.1);
                set(h, arch ? h == 11 ? "sandstone_wall" : AIR : h == 17 ? QUARTZ : u > 2.4 ? TRIM : STONE);
            }
            // Attic with pilasters and panels.
            for (int h = 18; h <= WALL_HEIGHT - 1; h++)
                set(h, u > 2.3 ? TRIM : u < 1.1 && h >= 20 && h <= 22 ? CHISELED : STONE);
            set(WALL_HEIGHT, QUARTZ);
            if (e >= 7 && Math.floorMod((int) Math.floor(bay * 2), 2) == 0) set(WALL_HEIGHT + 1, STONE);
            if (e < 1) set(WALL_HEIGHT + 1, "sandstone_wall");
        } else if (e < 2 || e >= 6 && e < 7) {
            // Depth of the ground arches; a lantern at the foot of each inner one.
            if (opening) {
                fill(1, 5, AIR);
                set(6, "dark_oak_planks");
                if (e < 2 && u < .7) set(1, LANTERN);
            }
            if (e >= 6) fill(1, 6, opening ? "dark_oak_planks" : "sandstone");
            gallery(u);
        } else {
            if (opening && e < 3) fill(1, 6, "dark_oak_planks");
            gallery(u);
        }
        if (gate) gate(e);
    }

    /** Hollow upper gallery between the two faces of the wall. */
    private void gallery(double u) {
        set(10, STONE);
        fill(11, 16, AIR);
        set(17, STONE);
        double e = r - WALL_INNER;
        if (u < .6 && e >= 3 && e < 4) set(16, HANGING);
        set(WALL_HEIGHT, STONE);
    }

    private void gate(double e) {
        int u = Math.abs(x);
        for (int h = 1; h <= 12; h++) {
            boolean open = h <= 9 || h - 9 <= GATE_HALF - u - 1 + (h == 10 ? 1 : 0);
            set(h, open ? AIR : h <= 13 && (e < 1 || e >= 7) ? TRIM : STONE);
        }
        if (e < 1 && u == 0) set(12, "gold_block");
        if (e >= 4 && e < 5)
            for (int h = 1; h <= 11; h++)
                if (h <= 9 || h - 9 <= GATE_HALF - u) set(h, "iron_bars[east=true,west=true]");
    }

    private boolean gateTower() {
        int u = Math.abs(x);
        if (z < 60 || z > 75 || u <= GATE_HALF || u > GATE_HALF + 5) return false;
        int top = WALL_HEIGHT + 4;
        boolean corner = (u == GATE_HALF + 1 || u == GATE_HALF + 5) && (z == 60 || z == 75);
        for (int h = 1; h < top; h++) set(h, corner || h % 8 == 0 ? TRIM : h == 1 ? "sandstone" : STONE);
        set(top, CHISELED);
        boolean edge = u == GATE_HALF + 1 || u == GATE_HALF + 5 || z == 60 || z == 75;
        if (edge && (u + z) % 2 == 0) set(top + 1, STONE);
        if (u == GATE_HALF + 3 && z == 67) {
            set(top + 1, "gold_block");
            set(top + 2, LANTERN);
        }
        return true;
    }

    /** Banners hang on the north faces of the gate towers. */
    static boolean gateBanner(int x, int z) {
        return z == 59 && Math.abs(x) == GATE_HALF + 3;
    }

    private void bastion(Bastion b) {
        int dx = Math.abs(x - b.x()), dz = Math.abs(z - b.z()), half = b.half();
        boolean edge = dx == half || dz == half, corner = dx == half && dz == half;
        int along = edge ? (dx == half ? dz : dx) : 0;
        fill(-14, 0, "stone_bricks");
        for (int h = 1; h < b.top(); h++) {
            String block = h <= 5
                    ? "stone_bricks"
                    : h == 6 ? "chiseled_stone_bricks" : corner ? TRIM : h % 9 == 0 ? QUARTZ : STONE;
            boolean window = edge
                    && !corner
                    && (along <= 1 && h >= 13 && h <= 16 || along == 0 && h == 17 || along <= 1 && h >= 22 && h <= 24);
            if (window) block = "dark_oak_planks";
            if (edge && !corner && along == 3 && h > 6) block = TRIM;
            set(h, block);
        }
        set(b.top(), edge ? QUARTZ : STONE);
        if (edge && (along % 2 == 0 || corner)) set(b.top() + 1, corner ? CHISELED : STONE);
        if (corner) set(b.top() + 2, LANTERN);
    }

    /** A banner hangs on the outer faces of every bastion. */
    private void bastionBanner() {
        for (Bastion b : BASTIONS) {
            int dx = x - b.x(), dz = z - b.z(), half = b.half() + 1;
            String facing = null;
            if (Math.abs(dx) == half && Math.abs(dz) == 0) facing = dx > 0 ? "east" : "west";
            if (Math.abs(dz) == half && Math.abs(dx) == 0) facing = dz > 0 ? "south" : "north";
            // Only the faces turned away from the square.
            if (facing != null && Integer.signum(dx) * b.x() + Integer.signum(dz) * b.z() <= 0) facing = null;
            if (facing != null) set(20, BANNER + "[facing=" + facing + "]");
        }
    }

    // ------------------------------------------------------------------ hatchery amphitheatre

    private boolean amphitheatre() {
        double d = focusDistance(x, z), angle = Math.abs(focusAngle(x, z));
        if (z >= FOCUS_Z) return false;
        if (d < FIRST_ROW) {
            // Orchestra: a light floor with rings around the focus, where the view of every egg is best.
            if (r < 16) return false;
            set(0, d < 1 ? "chiseled_quartz_block" : Math.abs(d - 6) < .5 || Math.abs(d - 11.5) < .5 ? TRIM : ROAD);
            return true;
        }
        double past = d * Math.sin(angle - SECTOR);
        if (angle > SECTOR && past >= SIDE_WALL) return false;
        if (d >= BACK + 1) {
            if (r >= WALL_INNER) return false;
            back(d);
            return true;
        }
        if (angle > SECTOR) {
            int k = Math.min(ROWS, (int) ((d - FIRST_ROW) / TERRACE_DEPTH));
            int top = k * RISE + 3;
            fill(1, top - 1, STONE);
            set(top, TRIM);
            if (Math.floorMod((int) d, 6) == 0 && past < 1.2) set(top + 1, LANTERN);
            if (past >= SIDE_WALL - 1) sideFace(d, top);
            return true;
        }
        int k = terrace(x, z), row = terraceRow(x, z), rise = floorRise(x, z);
        fill(1, rise - 1, STONE);
        if (hatcheryStep(x, z)) set(rise, "smooth_sandstone_stairs[facing=north]");
        else if (rise > 0) set(rise, row == 0 ? TRIM : STONE);
        else set(0, row == 0 ? TRIM : PAVING);
        int egg = eggAt(x, z);
        if (egg >= 0) set(rise + 1, PEDESTALS[egg / 20]);
        if (landingAt(x, z) >= 0) set(rise + 1, "light[level=13]");
        return true;
    }

    /** Outer face of a side wall of the amphitheatre: pilasters, bands and arched niches with lanterns. */
    private void sideFace(double d, int top) {
        double u = Math.abs(d / 6 - Math.floor(d / 6) - .5) * 6;
        for (int h = 1; h < top; h++) {
            String block = u > 2.3 ? TRIM : h % 7 == 0 ? QUARTZ : STONE;
            if (h <= 1) block = "stone_bricks";
            if (u < 1.4 && h >= 2 && (h <= 5 || h == 6 && u < .7)) block = "dark_oak_planks";
            if (u < 1.4 && (h - 2) % 7 == 0 && h > 7 && h + 3 < top) block = "dark_oak_planks";
            set(h, block);
        }
        if (u < .5) set(2, LANTERN);
    }

    /** Back wall of the amphitheatre: arcade niches facing the focus, up to the height of the ring wall. */
    private void back(double d) {
        int floor = ROWS * RISE;
        fill(1, WALL_HEIGHT - 1, "sandstone");
        double step = 2 * Math.PI * (BACK + 1) / 6.5;
        double bay = focusAngle(x, z) / (2 * Math.PI) * step;
        double u = Math.abs((bay - Math.floor(bay) - .5) * 6.5);
        boolean face = d < BACK + 2, opening = u < 1.6;
        for (int h = floor + 1; h <= WALL_HEIGHT - 1; h++) {
            boolean niche = opening && (h <= floor + 4 || h == floor + 5 && u < .9);
            if (face) set(h, niche ? AIR : h == floor + 6 || h == WALL_HEIGHT - 1 ? TRIM : STONE);
            else if (d < BACK + 3 && niche) set(h, "dark_oak_planks");
        }
        if (face && opening && u < .6) set(floor + 1, LANTERN);
        set(WALL_HEIGHT, TRIM);
        if (face) set(WALL_HEIGHT + 1, "sandstone_wall");
    }

    /** Banners hang on the piers of the back wall, facing the focus. */
    static boolean backBanner(int x, int z) {
        double d = focusDistance(x, z);
        if (d < BACK || d >= BACK + 1 || z >= FOCUS_Z || Math.abs(focusAngle(x, z)) > SECTOR - .05) return false;
        double step = 2 * Math.PI * (BACK + 1) / 6.5;
        double bay = focusAngle(x, z) / (2 * Math.PI) * step;
        return Math.abs(bay - Math.rint(bay)) * 6.5 < .5 && Math.floorMod((int) Math.rint(bay), 2) == 0;
    }

    // ------------------------------------------------------------------ west: forge and armoury

    private void forge() {
        int lx = x + 42;
        double rr = lx <= 0 ? Math.hypot(lx, z) : Math.abs(z);
        if (lx > 6 || rr >= 10.5) return;
        boolean inside = rr < 9;
        if (!inside) {
            for (int h = 1; h <= 8; h++)
                set(
                        h,
                        h == 1
                                ? "polished_andesite"
                                : h == 4
                                        ? "chiseled_stone_bricks"
                                        : noise(h + 30) < .2 ? "cracked_stone_bricks" : "stone_bricks");
            if (lx >= 5) fill(1, 9, "quartz_pillar");
        } else {
            set(
                    0,
                    rr >= 8
                            ? "stone_bricks"
                            : (Math.floorMod(lx, 3) == 0 || Math.floorMod(z, 3) == 0)
                                    ? "polished_andesite"
                                    : "andesite");
            // Dark oak beams under the ceiling and a lintel over the open front.
            if (Math.floorMod(lx, 4) == 0 || lx == 6) set(8, "dark_oak_log[axis=z]");
            if (rr >= 8.5
                    && (lx <= 0
                            ? Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(z, -lx))), 30) < 6
                            : Math.floorMod(lx, 4) == 2)) set(5, BANNER + "[facing=" + inward(lx, z) + "]");
        }
        int dome = 9 + (int) Math.round(Math.sqrt(Math.max(0, 10.5 * 10.5 - rr * rr)) * .5);
        set(9, "dark_oak_planks");
        fill(10, dome, "waxed_oxidized_cut_copper");
        if (rr >= 9.5) set(10, "dark_oak_slab[type=bottom]");
        if (!inside) return;
        // Hearth with a chimney through the dome, blast furnaces, anvil and tools.
        if (lx >= -9 && lx <= -7 && Math.abs(z) <= 2) {
            fill(1, 3, "stone_bricks");
            if (lx == -7 && Math.abs(z) <= 1) set(0, "magma_block");
            if (lx == -7 && z == 0) set(1, "campfire[lit=true,facing=east]");
            if (lx == -7 && Math.abs(z) == 2) set(1, "blast_furnace[facing=east,lit=true]");
        }
        if (lx >= -9 && lx <= -8 && Math.abs(z) <= 1) {
            fill(4, dome + 3, "stone_bricks");
            if (lx == -8 && z == 0) set(dome + 4, "campfire[lit=true]");
        }
        if (lx == -3 && z == -4) set(1, "anvil[facing=north]");
        if (lx == -3 && z == 4) set(1, "smithing_table");
        if (lx == -5 && z == -6) set(1, "grindstone[face=floor,facing=east]");
        if (lx == -5 && z == 6) set(1, "barrel[facing=up]");
        if (lx == -6 && z == 5) set(1, "barrel[facing=up]");
        if ((lx == -2 && Math.abs(z) == 5) || (lx == 3 && z == 0)) set(8, HANGING);
    }

    /** Direction from the forge wall towards the forge's middle, for wall banners inside it. */
    private static String inward(int lx, int z) {
        if (lx > 0 || Math.abs(z) > Math.abs(lx)) return z > 0 ? "north" : "south";
        return "east";
    }

    /** A round fountain in the north-east, balancing the training yard in the north-west. */
    private void fountain() {
        double d = Math.hypot(x + DUMMY.x(), z - DUMMY.z());
        if (d >= 4.6) return;
        set(0, "smooth_quartz");
        if (d >= 3.5) set(1, "smooth_quartz_slab[type=bottom]");
        else if (d < 1) {
            fill(1, 2, "chiseled_quartz_block");
            set(3, "waxed_oxidized_copper");
            set(4, LANTERN);
        } else set(1, "water");
    }

    private void trainingYard() {
        double d = Math.hypot(x - DUMMY.x(), z - DUMMY.z());
        if (d >= 6.5) return;
        if (d < 5.5) {
            set(0, d < 1.2 ? "stone_bricks" : "coarse_dirt");
            return;
        }
        set(0, "stone_bricks");
        double angle = Math.toDegrees(Math.atan2(z - DUMMY.z(), x - DUMMY.x()));
        double post = angle / 30;
        if (Math.abs(post - Math.rint(post)) * 30 * d * Math.PI / 180 < .5 && Math.abs(angle) > 40) {
            set(1, "dark_oak_fence");
            if (Math.floorMod((int) Math.rint(post), 3) == 0) set(2, LANTERN);
        }
    }

    // ------------------------------------------------------------------ east: companions grove

    private void grove() {
        int lx = x - 42;
        double rr = lx >= 0 ? Math.hypot(lx, z) : Math.abs(z);
        if (lx < -6 || rr >= 10.5) {
            canopy(lx);
            return;
        }
        if (rr >= 9) {
            set(1, "mossy_stone_bricks");
            if (lx > -6) for (int h = 2; h <= 4; h++) set(h, noise(h + 20) < .25 ? BLOOM : AZALEA);
            else fill(2, 3, "mossy_stone_bricks");
            if (lx == -6) set(4, LANTERN);
            return;
        }
        double pond = Math.hypot(lx - 1, z + 6);
        boolean path = Math.abs(z) <= 1 || lx < -2;
        if (pond < 2.6) {
            set(0, "water");
            set(-1, "mossy_stone_bricks");
            if (noise(7) < .2) set(1, "lily_pad");
        } else if (pond < 3.5) set(0, "mossy_stone_bricks");
        else if (path) set(0, lx < -2 ? PAVING : "mossy_stone_bricks");
        else {
            set(0, "moss_block");
            double n = noise(8);
            if (n < .32)
                set(1, n < .1 ? "azure_bluet" : n < .18 ? "oxeye_daisy" : n < .25 ? "allium" : "lily_of_the_valley");
        }
        double trunk = Math.hypot(lx - 6.5, z - .5);
        if (trunk < 1.3) fill(1, 12, "oak_log");
        if (lx == 3 && z == 3) set(1, "lectern[facing=west,has_book=true]");
        canopy(lx);
    }

    private void canopy(int lx) {
        for (int h = 8; h <= 16; h++) {
            double a = (lx - 7) / 7.0, b = z / 7.5, c = (h - 12.5) / 4.0;
            if (a * a + b * b + c * c < 1 && noise(h + 40) > .06) set(h, noise(h + 60) < .15 ? BLOOM : LEAVES);
        }
    }

    // ------------------------------------------------------------------ south-west: guild hall

    static final int HALL_WEST = -45, HALL_EAST = -29, HALL_NORTH = 26, HALL_SOUTH = 42, HALL_Z = 34;

    private void guildHall() {
        if (x == HALL_EAST + 1 && z > HALL_NORTH && z < HALL_SOUTH) {
            set(1, "stone_brick_stairs[facing=west]");
            return;
        }
        if (x < HALL_WEST || x > HALL_EAST || z < HALL_NORTH || z > HALL_SOUTH) return;
        set(
                1,
                x == HALL_EAST || z == HALL_NORTH || z == HALL_SOUTH || x == HALL_WEST
                        ? "stone_bricks"
                        : "dark_oak_planks");
        boolean side = z == HALL_NORTH || z == HALL_SOUTH, back = x == HALL_WEST;
        boolean front = x == HALL_EAST && (side || z == 30 || z == 38);
        if (front) fill(2, 9, "quartz_pillar");
        else if (side || back) {
            for (int h = 2; h <= 9; h++) set(h, h == 2 ? "stone_bricks" : side && back ? TRIM : STONE);
            if (side && Math.floorMod(x - HALL_WEST, 4) == 2 && x < HALL_EAST - 1) {
                set(4, "sandstone_slab[type=bottom]");
                fill(5, 7, AIR);
            }
        }
        set(10, x == HALL_EAST || x == HALL_WEST || side ? TRIM : "dark_oak_planks");
        int dz = Math.abs(z - HALL_Z), roof = 11 + (8 - dz);
        String stair = "dark_oak_stairs[facing=" + (z < HALL_Z ? "south" : "north") + "]";
        boolean gable = x == HALL_EAST || x == HALL_WEST;
        for (int h = 11; h < roof; h++) set(h, gable ? STONE : "dark_oak_planks");
        set(roof, dz == 0 ? "dark_oak_planks" : stair);
        if (gable && dz == 0) set(roof + 1, "gold_block");
        // Inside: bookshelves and banners on the back wall, lecterns of the chronicle, lanterns.
        if (x == HALL_WEST + 1 && !side) {
            fill(2, 4, "bookshelf");
            if (z == 30 || z == 34 || z == 38) {
                fill(2, 4, "chiseled_bookshelf[facing=east]");
            }
        }
        if (x == HALL_WEST + 4 && (z == 31 || z == 37)) set(2, "lectern[facing=east,has_book=true]");
        if (x == HALL_WEST + 8 && (z == 30 || z == 38)) set(9, HANGING);
    }

    /** Banners hang inside the guild hall on the back wall, facing the door. */
    static boolean hallBanner(int x, int z) {
        return x == HALL_WEST + 1 && (z == 30 || z == 34 || z == 38);
    }

    // ------------------------------------------------------------------ south-east: challenges and ranking

    static final int DAIS_X = 38, DAIS_Z = 34;

    private void dais() {
        int dx = x - DAIS_X, dz = z - DAIS_Z, c = Math.max(Math.abs(dx), Math.abs(dz));
        if (dx >= 8 && dx <= 9 && Math.abs(dz) <= 7) {
            for (int h = 1; h <= 7; h++) set(h, h == 7 ? TRIM : STONE);
            set(8, dx == 8 ? "sandstone_wall" : TRIM);
            return;
        }
        if (c > 8) return;
        if (c == 8) {
            set(1, "smooth_quartz_slab[type=bottom]");
            return;
        }
        set(1, c == 7 ? "quartz_bricks" : "smooth_quartz");
        if (c == 5) set(2, "smooth_quartz_slab[type=bottom]");
        if (c <= 4) set(2, c == 4 ? "quartz_bricks" : "smooth_quartz");
        if (c <= 1) {
            fill(3, 4, "chiseled_quartz_block");
            if (c == 0) set(5, "gold_block");
        }
        if (Math.abs(dx) == 6 && Math.abs(dz) == 6) {
            fill(2, 9, "quartz_pillar");
            set(10, "chiseled_quartz_block");
            set(11, LANTERN);
        }
    }

    /** Banners hang on the back screen of the dais, facing the square. */
    static boolean daisBanner(int x, int z) {
        return x == DAIS_X + 7 && (z == DAIS_Z - 4 || z == DAIS_Z || z == DAIS_Z + 4);
    }
}
