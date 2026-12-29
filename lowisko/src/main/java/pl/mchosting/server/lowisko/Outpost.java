package pl.mchosting.server.lowisko;

/** The local axes are across the channel, up from the water, and along the channel. */
final class Outpost {
    private static final String LOG = "stripped_spruce_log";
    private static final String DECK = "spruce_planks";
    private static final String BEAM = "dark_oak_log";
    private static final String BRICK = "stone_bricks";
    private static final String GOLD = "gold_block";
    private static final String LIGHT = "sea_lantern";
    private static final String COPPER = "oxidized_cut_copper";
    private static final String QUARTZ = "smooth_quartz";
    private static final String BARREL = "barrel[facing=up,open=false]";
    private static final String LAVA = "lava[level=0]";
    private static final String SMOKE = "campfire[facing=north,lit=true,signal_fire=true,waterlogged=false]";
    private static final String[] EAST = {"east", "south", "west", "north"};
    private final Plan plan;
    private final Archipelago.Stop stop;

    Outpost(Plan plan, Archipelago.Stop stop) {
        this.plan = plan;
        this.stop = stop;
    }

    private void set(int u, int h, int v, String block) {
        plan.set(stop.wx(u, v), Sea.LEVEL + h, stop.wz(u, v), block);
    }

    private void fill(int u, int h, int v, int x, int y, int z, String block) {
        plan.box(stop.wx(u, v), Sea.LEVEL + h, stop.wz(u, v), stop.wx(x, z), Sea.LEVEL + y, stop.wz(x, z), block);
    }

    private void disc(int u, int h, int v, double radius, String block) {
        plan.round(stop.wx(u, v), Sea.LEVEL + h, stop.wz(u, v), 0, radius, block);
    }

    private void post(int u, int v, int top, String block) {
        int bottom = Sea.floor(stop.wx(u, v), stop.wz(u, v)) - Sea.LEVEL + 1;
        if (bottom <= top) fill(u, bottom, v, u, top, v, block);
    }

    /** A square block of stone with a level top on ground that may be steep. */
    private void plinth(int u, int v, int reach, int top, String block) {
        for (int x = u - reach; x <= u + reach; x++)
            for (int z = v - reach; z <= v + reach; z++) post(x, z, top, block);
    }

    /** A round pillar from the ground up, three blocks across. */
    private void pillar(int u, int v, int top) {
        for (int[] side : new int[][] {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            post(u + side[0], v + side[1], top, "prismarine_bricks");
        }
        for (int h = top - 2; h > surface(u, v); h -= 4) disc(u, h, v, 1.1, "dark_prismarine");
    }

    /** A column of a temple. A broken one has no head. */
    private void column(int u, int v, int from, int to, boolean broken) {
        set(u, from, v, "chiseled_quartz_block");
        fill(u, from + 1, v, u, to, v, "quartz_pillar");
        if (!broken) disc(u, to, v, 1.1, QUARTZ);
    }

    /** Which way a log or a pillar lies, seen from the boat. */
    private String lying(String block, boolean across) {
        return block + "[axis=" + (across == (stop.turn() % 2 == 0) ? "x" : "z") + "]";
    }

    /** Climb the east face, with room to step onto the cap. */
    private void climb(int u, int v, int from, int to) {
        fill(u, from + 1, v, u, to, v, BEAM);
        fill(u + 1, from + 1, v, u + 1, to, v, Plan.ladder(EAST[stop.turn()], false));
        fill(u, to + 1, v, u + 1, to + 2, v, "air");
    }

    private void pennant(int u, int h, int v, String colour) {
        fill(u, h, v, u, h + 6, v, "spruce_fence");
        for (int i = 1; i <= 5; i++) {
            int y = h + 5 - i / 3;
            fill(u - i, y, v, u - i, y + (i == 5 ? 0 : 1), v, i == 2 ? "white_wool" : colour);
        }
    }

    private int surface(int u, int v) {
        return Sea.floor(stop.wx(u, v), stop.wz(u, v)) - Sea.LEVEL;
    }

    private void pine(int u, int v, int height, boolean frost) {
        int base = surface(u, v);
        fill(u, base, v, u, base + height, v, LOG);
        for (int i = 1; i <= height / 2; i++) {
            double radius = 0.7 + i * 0.55;
            int y = base + height - 2 * i + 3;
            disc(u, y, v, radius, "spruce_leaves[persistent=true]");
            disc(u, y + 1, v, radius - 0.65, frost ? "snow_block" : "spruce_leaves[persistent=true]");
        }
    }

    private void palm(int u, int v, int height) {
        int y = surface(u, v);
        fill(u, y, v, u, y + height, v, "jungle_log");
        for (int i = -4; i <= 4; i++) {
            int h = y + height + 1 - Math.abs(i) / 2;
            fill(u + i, h, v, u + i, h + 1, v, "jungle_leaves[persistent=true]");
            fill(u, h, v + i, u, h + 1, v + i, "jungle_leaves[persistent=true]");
        }
    }

    private void blossom(int u, int v, int height) {
        int y = surface(u, v) + height;
        fill(u, y - height, v, u, y, v, "cherry_log");
        fill(u - 3, y - 1, v, u + 2, y - 1, v, "cherry_log");
        for (int s : new int[] {-1, 1}) {
            disc(u + s * 3, y, v, 3.2, "cherry_leaves[persistent=true]");
            disc(u + s * 3, y - 1, v, 2.4, "cherry_leaves[persistent=true]");
        }
        disc(u, y + 1, v, 4.2, "cherry_leaves[persistent=true]");
        disc(u, y + 2, v, 2.4, "cherry_leaves[persistent=true]");
    }

    void build() {
        // A low landing, always on the same side of the fairway. The two lights frame the exit from the boat.
        fill(-19, 1, -2, -10, 1, 2, DECK);
        fill(-15, 1, -5, -10, 1, 5, DECK);
        fill(-19, 2, -2, -10, 5, 2, "air");
        fill(-15, 2, -5, -10, 5, 5, "air");
        for (int v : new int[] {-5, 5}) {
            post(-10, v, 0, LOG);
            fill(-10, 1, v, -10, 3, v, LOG);
            set(-10, 4, v, Plan.lantern(false));
            post(-15, v, 0, LOG);
            fill(-15, 1, v, -15, 2, v, LOG);
        }
        post(-10, 3, 1, LOG);
        set(-9, 1, 3, Plan.ladder(EAST[stop.turn()], false));
        set(-9, 0, 3, Plan.ladder(EAST[stop.turn()], true));
        set(-14, 2, -4, BARREL);
        switch (stop.shape()) {
            case GATE, ICE, GORGE, CAVE -> crossing();
            case MILL, LIGHT, SKY, BELLS -> {
                tower();
                towerYard();
            }
            case VILLAGE -> village();
            case LAGOON -> pearl();
            case FALLS -> waterfall();
            case TEMPLE -> steps();
            case WRECK -> ship();
            case FORGE -> crane();
            case FORT -> fort();
        }
    }

    private void towerYard() {
        switch (stop.shape()) {
            case MILL -> {
                blossom(-33, 0, 6);
                for (int u = -29; u <= -17; u++)
                    for (int v = -11; v <= -7; v++) {
                        if (surface(u, v) < 1) continue;
                        set(u, 2, v, (u % 3 == 0) ? "coarse_dirt" : "hay_block");
                        if (u % 3 != 0 && Harbour.chance(u, v, 8) < 0.23) set(u, 3, v, "hay_block");
                    }
                for (int v : new int[] {8, 10}) fill(-25, 2, v, -21, 2, v, "hay_block");
            }
            case SKY -> {
                pine(-31, -11, 10, true);
                pine(-17, 9, 6, true);
                pine(-28, 10, 8, true);
                for (int i = 0; i < 8; i++) {
                    int u = -22 + (int) Math.round(Math.cos(i * Math.PI / 4) * 9);
                    int v = (int) Math.round(Math.sin(i * Math.PI / 4) * 9);
                    if (i == 0) continue;
                    post(u, v, 3, "deepslate_tiles");
                    set(u, 4, v, "pearlescent_froglight");
                }
            }
            case LIGHT -> {
                pine(-32, 9, 8, false);
                pine(-30, 4, 6, false);
                // Keeper's cottage and a light over the door.
                fill(-29, 2, -12, -20, 2, -6, DECK);
                fill(-28, 3, -11, -21, 6, -7, "white_concrete");
                fill(-27, 3, -10, -21, 5, -8, "air");
                for (int u : new int[] {-27, -24}) set(u, 4, -7, "glass");
                for (int i = 0; i < 4; i++) fill(-29, 7 + i, -12 + i, -20, 7 + i, -6 - i, "mangrove_planks");
                set(-21, 5, -8, Plan.lantern(true));
                fill(-27, 5, -10, -27, 12, -10, "bricks");
                String out = EAST[stop.turn()];
                String in = EAST[(stop.turn() + 2) % 4];
                set(-27, 4, -10, "furnace[facing=" + out + ",lit=true]");
                set(-27, 3, -10, "bricks");
                set(-27, 3, -8, "white_bed[facing=" + in + ",part=head]");
                set(-26, 3, -8, "white_bed[facing=" + in + ",part=foot]");
                set(-26, 3, -10, BARREL);
                set(-25, 3, -10, "cartography_table");
            }
            case BELLS -> {
                for (int i = 0; i < 7; i++) {
                    int x = -17 - i * 2;
                    int h = 6 - Math.abs(3 - i);
                    post(x, -10, h, "prismarine_bricks");
                    set(x, h + 1, -10, "sea_lantern");
                }
            }
            default -> throw new IllegalStateException(stop.name());
        }
    }

    /** Four different passages, all clear to the height of a mast. */
    private void crossing() {
        boolean ice = stop.shape() == Archipelago.Shape.ICE;
        boolean rope = stop.shape() == Archipelago.Shape.GORGE;
        boolean cave = stop.shape() == Archipelago.Shape.CAVE;
        int span = cave ? 14 : rope ? 1 : 4;
        for (int u = -21; u <= 21; u++) {
            int end = Math.abs(u);
            int depth = Math.max(0, end - 8);
            for (int v = -span; v <= span; v++) {
                int noise = (int) (Harbour.chance(u, v, 842) * 3);
                int low = rope ? 17 + end * end / 110 : 16 - depth * depth / 17 + noise;
                // From the footpath one looks over the edge.
                int high = rope ? low : cave ? 27 + noise - Math.abs(v) / 2 - Math.abs(u) / 6 : 20 + noise / 2;
                if (cave) high = Math.max(high, low + 1);
                String rock = ice ? "packed_ice" : cave ? "tuff" : Plan.rock(u, v, 41);
                fill(u, low, v, u, high, v, rope ? DECK : rock);
                if (!rope) {
                    set(u, high, v, ice ? "snow_block" : "moss_block");
                    if (ice && noise > 0) fill(u, low - 2, v, u, low, v, "blue_ice");
                    if (cave) glow(u, low, v);
                }
            }
            if (rope) {
                for (int sign : new int[] {-1, 1}) {
                    int y = 17 + end * end / 110;
                    set(u, y + 1, sign, "spruce_fence");
                    if (u % 6 == 0) {
                        fill(u, y, sign, u, y + 2, sign, BEAM);
                        set(u, y + 3, sign, Plan.lantern(false));
                    }
                }
            } else {
                // A level footpath through the broken upper face of the arch.
                int y = cave ? 23 : 20;
                fill(u, y, -1, u, y, 1, ice ? "blue_ice" : "mossy_stone_bricks");
                fill(u, y + 1, -1, u, y + 7, 1, "air");
                if (u % 5 == 0) set(u, y, 1, LIGHT);
            }
        }
        int landing = rope ? 18 : cave ? 23 : 20;
        if (rope) {
            for (int u = -21; u <= 21; u++) {
                int y = 17 + u * u / 110;
                fill(u, y + 1, 0, u, y + 4, 0, "air");
            }
            for (int v : new int[] {-28, -17, 13, 22, 29}) {
                int u = v < 0 ? -21 : 24;
                int y = surface(u, v);
                plinth(u, v, 1, y + 4, "polished_basalt");
                fill(u, y + 4, v, u, y + 8, v, "orange_stained_glass");
                set(u, y + 6, v, "shroomlight");
            }
        }
        climb(-14, 0, 1, landing);
        for (int h : new int[] {5, 10}) {
            for (int s : new int[] {-1, 1}) {
                set(-14, h + 1, s, "spruce_fence");
                set(-14, h, s, Plan.lantern(true));
            }
        }
        if (cave) {
            pine(28, 8, 10, false);
            pine(-24, -14, 8, false);
            for (int v = -17; v <= 17; v += 2) {
                for (int s : new int[] {-1, 1}) {
                    int u = s * 10;
                    while (Math.abs(u) < 24 && surface(u, v) < 4) u += s;
                    if (Math.abs(u) < 24) set(u, 1 + Math.floorMod(v, 3), v, "verdant_froglight");
                }
            }
            fill(-16, 1, 2, -12, 1, 13, DECK);
            for (int v : new int[] {6, 10, 13}) {
                post(-12, v, 2, LOG);
                fill(-16, 2, v, -15, 3, v, BARREL);
                fill(-12, 10, v, -12, 19, v, "iron_chain");
                set(-12, 9, v, Plan.lantern(true));
            }
            fill(-14, 2, 2, -13, 5, 13, "air");
            fill(-15, 2, 12, -13, 2, 13, "cut_copper");
            set(-14, 3, 13, GOLD);
        } else if (ice) {
            for (int u = -18; u <= 18; u += 6) {
                int h = 22 + Math.abs(u) / 3;
                fill(u - 1, 20, 3, u + 1, h, 4, "packed_ice");
                fill(u, h, 3, u, h + 3, 3, "blue_ice");
                set(u, h + 1, 3, LIGHT);
            }
        } else if (!rope) {
            blossom(26, -4, 5);
            blossom(-22, 6, 6);
            pennant(16, 21, 0, "red_wool");
            for (int u = -9; u <= 9; u += 6) {
                fill(u, 16, -3, u, 18, -3, "jungle_leaves[persistent=true]");
                set(u, 15, -3, "moss_block");
                set(u, 14, -3, "hanging_roots[waterlogged=false]");
            }
        }
    }

    /** The storm over the grotto is black, so its own plants and stones give the light. */
    private void glow(int u, int low, int v) {
        if (Math.floorMod(u, 6) == 3 && Math.floorMod(v, 7) == 0) set(u, low, v, "shroomlight");
        double fleck = Harbour.chance(u, v, 913);
        // Nothing hangs over the fairway, there are masts.
        if (Math.abs(u) < 10 || fleck > 0.16) return;
        int tip = low - 2 - (int) (fleck * 25);
        fill(u, tip + 1, v, u, low - 1, v, "cave_vines_plant[berries=true]");
        set(u, tip, v, "cave_vines[age=25,berries=true]");
    }

    private void tower() {
        boolean mill = stop.shape() == Archipelago.Shape.MILL;
        boolean sky = stop.shape() == Archipelago.Shape.SKY;
        boolean bells = stop.shape() == Archipelago.Shape.BELLS;
        int u = -22;
        int top = mill ? 9 : sky ? 12 : bells ? 14 : 21;
        if (bells) {
            for (int i = -2; i <= 2; i++) {
                int v = i * 7;
                post(17, v, i == 0 ? 10 : 4 + Math.abs(i), "prismarine_bricks");
                disc(17, i == 0 ? 11 : 5 + Math.abs(i), v, 1.5, COPPER);
            }
            for (int x : new int[] {-26, -18}) for (int z : new int[] {-4, 4}) post(x, z, 1, "prismarine");
        }
        disc(u, 1, 0, 7, bells ? "prismarine_bricks" : BRICK);
        fill(-17, 1, -1, -12, 1, 1, DECK);
        for (int y = 2; y < top; y++) {
            String wall = sky
                    ? "deepslate_tiles"
                    : bells ? "prismarine_bricks" : mill ? "birch_planks" : y % 8 < 3 ? "red_concrete" : QUARTZ;
            disc(u, y, 0, 4.2, wall);
            disc(u, y, 0, 2.7, "air");
            if (y % 5 == 0) {
                disc(u, y, 0, 4.5, sky ? COPPER : mill ? BEAM : bells ? "dark_prismarine" : "white_concrete");
                disc(u, y, 0, 2.7, "air");
                // It shines on both sides of the wall.
                for (int s : new int[] {-1, 1}) fill(u, y, s * 3, u, y, s * 4, LIGHT);
            }
        }
        disc(u, top, 0, 5.6, sky ? COPPER : DECK);
        fill(u + 1, 2, -1, u + 6, 5, 1, "air");
        climb(u - 3, -1, 1, top);
        for (int i = -3; i <= 3; i++) {
            for (int sign : new int[] {-1, 1}) {
                set(u + i, top + 1, sign * 4, "spruce_fence");
                set(u + sign * 4, top + 1, i, "spruce_fence");
            }
        }
        if (sky) {
            for (int y = -7; y <= 7; y++) {
                for (int x = -7; x <= 7; x++) {
                    if (Math.abs(Math.hypot(x, y) - 7) < 0.6)
                        set(u + x, top + 8 + y, 0, Math.abs(x) == 7 ? GOLD : "cut_copper");
                }
            }
            fill(
                    u - 7,
                    top + 8,
                    0,
                    u + 7,
                    top + 8,
                    0,
                    "iron_chain[axis=" + (stop.turn() % 2 == 0 ? "x" : "z") + ",waterlogged=false]");
            disc(u, top + 8, 0, 2, "light_blue_stained_glass");
            for (int dy : new int[] {-1, 1}) disc(u, top + 8 + dy, 0, 1.5, "cyan_stained_glass");
            set(u, top + 8, 0, LIGHT);
            return;
        }
        for (int x : new int[] {-2, 2})
            for (int z : new int[] {-2, 2}) fill(u + x, top + 1, z, u + x, top + 5, z, BEAM);
        if (bells) {
            fill(u, top + 4, 0, u, top + 5, 0, "iron_chain");
            disc(u, top + 3, 0, 1, GOLD);
            disc(u, top + 2, 0, 1.6, "cut_copper");
            set(u, top + 1, 0, "ochre_froglight");
        } else if (mill) {
            fill(u, top + 2, 0, u, top + 3, 6, LOG);
            for (int s : new int[] {-1, 1})
                for (int i = 1; i <= 9; i++) {
                    set(u, top + 3 + s * i, 6, BEAM);
                    set(u + s * i, top + 3, 6, BEAM);
                    if (i > 2) {
                        fill(u + s, top + 3 + s * i, 6, u + 2 * s, top + 3 + s * i, 6, "white_wool");
                        fill(u + s * i, top + 3 - s, 6, u + s * i, top + 3 - 2 * s, 6, "white_wool");
                    }
                }
            set(u, top + 3, 7, GOLD);
        } else {
            for (int h = top + 1; h <= top + 4; h++) {
                disc(u, h, 0, 2.1, "orange_stained_glass");
                disc(u, h, 0, 1.1, "ochre_froglight");
                set(u + 2, h, 0, LIGHT);
                set(u - 2, h, 0, LIGHT);
                set(u, h, 2, LIGHT);
                set(u, h, -2, LIGHT);
            }
        }
        for (int i = 0; i < 5; i++)
            disc(u, top + 5 + i, 0, 4.4 - i, bells ? COPPER : mill ? "mangrove_planks" : "deepslate_tiles");
        pennant(u, top + 10, 0, bells ? "cyan_wool" : "red_wool");
    }

    private void village() {
        fill(-22, 1, -17, -18, 1, 17, DECK);
        fill(-21, 1, -2, -15, 1, 2, DECK);
        for (int v : new int[] {-16, -8, 0, 8, 16}) {
            if (v != 0) {
                post(-18, v, 2, BEAM);
                set(-18, 3, v, Plan.lantern(false));
            }
        }
        // Open-front sail lofts, each with a bolt of cloth in the colour of its roof.
        for (int v : new int[] {-13, 0, 13}) {
            String cloth = v == 0 ? "red_wool" : v > 0 ? "cyan_wool" : "yellow_wool";
            fill(-31, 1, v - 5, -21, 1, v + 5, "jungle_planks");
            for (int x : new int[] {-30, -22}) for (int z : new int[] {v - 4, v + 4}) post(x, z, 6, BEAM);
            fill(-30, 2, v - 3, -30, 6, v + 3, "bamboo_planks");
            for (int s : new int[] {-1, 1}) {
                fill(-29, 2, v + s * 4, -23, 5, v + s * 4, "birch_planks");
                fill(-27, 3, v + s * 4, -25, 4, v + s * 4, "glass");
                for (int i = 0; i < 6; i++) {
                    int z = v + s * (5 - i);
                    fill(-31, 6 + i, z, -21, 6 + i, z, cloth);
                    set(-21, 6 + i, z, QUARTZ);
                    set(-31, 6 + i, z, QUARTZ);
                }
            }
            fill(-30, 6, v, -21, 6, v, LOG);
            set(-22, 5, v, Plan.lantern(true));
            fill(-29, 2, v - 2, -28, 3, v - 1, BARREL);
            fill(-29, 2, v + 2, -25, 2, v + 2, cloth);
            set(-29, 3, v, LIGHT);
        }
        pennant(-26, 12, 0, "red_wool");
    }

    private void pearl() {
        // A broken shell on the bottom with a luminous heart visible from the surface.
        for (int r = 0; r < 6; r++) {
            disc(0, -12 + r, -5, 2 + r, "pink_terracotta");
            if (r > 0) disc(0, -12 + r, -5, r + 0.6, "water");
        }
        post(0, -5, -12, "prismarine");
        for (int x = -5; x <= 5; x++) {
            int h = -8 + (int) Math.sqrt(25 - x * x);
            fill(x, -8, -10, x, h, -10, x % 2 == 0 ? QUARTZ : "pink_terracotta");
        }
        disc(0, -10, -5, 2.1, QUARTZ);
        disc(0, -9, -5, 2.4, LIGHT);
        disc(0, -8, -5, 1.5, QUARTZ);
        set(0, -7, -5, LIGHT);
        for (int s : new int[] {-1, 1}) palm(s * 24, 0, 6);
        disc(-20, 11, 0, 2.4, DECK);
        climb(-20, 0, 1, 11);
        fill(-19, 11, 1, -13, 11, 1, DECK);
        set(-13, 11, 0, LIGHT);
    }

    private void waterfall() {
        blossom(22, -12, 6);
        blossom(-31, 5, 5);
        pine(-28, -10, 7, false);
        // A raised lip feeds the falls. The path crosses behind the sheet and comes out on both sides.
        fill(-25, 1, -11, -19, 1, 11, "mossy_stone_bricks");
        fill(-25, 2, -11, -19, 5, 11, "air");
        fill(-20, 1, -11, -14, 1, -8, DECK);
        fill(-20, 1, 8, -14, 1, 11, DECK);
        fill(-15, 1, -10, -13, 1, 10, DECK);
        for (int s : new int[] {-1, 1}) {
            post(-14, s * 10, 2, BEAM);
            set(-14, 3, s * 10, Plan.lantern(false));
            fill(-20, 2, s * 9, -14, 5, s * 9, "air");
            set(-25, 3, s * 6, LIGHT);
        }
        fill(-18, 1, -4, -16, 17, 4, "air");
        fill(-15, 1, -4, -13, 1, 4, DECK);
        fill(-24, 17, -4, -17, 18, 4, "moss_block");
        fill(-18, 18, -4, -18, 18, 4, "mossy_cobblestone");
        for (int s : new int[] {-1, 1}) {
            fill(-17, 17, s * 4, -16, 18, s * 4, "moss_block");
            fill(-17, 6, s * 4, -17, 16, s * 4, "jungle_leaves[persistent=true]");
        }
        for (int z = -3; z <= 3; z++) {
            fill(-17, 1, z, -17, 16, z, "water[level=8]");
            set(-17, 17, z, "water[level=8]");
            set(-17, 18, z, "water[level=8]");
        }
        fill(-27, 2, -2, -24, 5, 2, "air");
        fill(-27, 1, -2, -24, 1, 2, "prismarine_bricks");
        set(-27, 2, 0, GOLD);
        set(-27, 3, 0, "emerald_block");
        set(-27, 4, 0, LIGHT);
    }

    /** A drowned temple. Its stairs are gone; only the pillars that carried them lead up to the altar. */
    private void steps() {
        int[] sway = {0, 2, 0, -2, 0};
        for (int i = 0; i < sway.length; i++) {
            int u = -22 - 4 * i;
            pillar(u, sway[i], i + 1);
            disc(u, i + 2, sway[i], 1.5, COPPER);
            set(u, i + 2, sway[i], LIGHT);
        }
        // Three steps, each too high to climb from the water.
        for (int i = 0; i < 3; i++) {
            plinthOfTemple(i, 2 * i + 1, "dark_prismarine");
            plinthOfTemple(i, 2 * i + 2, "prismarine_bricks");
        }
        for (int s : new int[] {-1, 1}) {
            for (int u : new int[] {-41, -59}) {
                column(u, s * 10, 5, 6, true);
                set(u, 7, s * 10, LIGHT);
            }
            for (int v : new int[] {4 * s, 8 * s}) for (int u : new int[] {-57, -43}) column(u, v, 7, 14, false);
            for (int u : new int[] {-53, -47}) column(u, 8 * s, 7, 14, false);
        }
        fill(-58, 15, -9, -42, 15, 9, QUARTZ);
        fill(-55, 15, -6, -45, 15, 6, "air");
        for (int r = 0; r < 5; r++) {
            fill(-59 + 2 * r, 16 + r, -10 + 2 * r, -41 - 2 * r, 16 + r, 10 - 2 * r, COPPER);
            if (r < 4) fill(-57 + 2 * r, 16 + r, -8 + 2 * r, -43 - 2 * r, 16 + r, 8 - 2 * r, "air");
        }
        for (int u : new int[] {-59, -41}) for (int v : new int[] {-10, 10}) set(u, 17, v, GOLD);
        fill(-50, 21, 0, -50, 22, 0, GOLD);
        set(-50, 23, 0, LIGHT);
        // The altar stands in a basin. Its water runs out to both sides of the entrance and down the steps.
        disc(-50, 6, 0, 4.4, "water");
        disc(-50, 6, 0, 2.5, QUARTZ);
        disc(-50, 7, 0, 1.5, QUARTZ);
        set(-50, 8, 0, GOLD);
        set(-50, 9, 0, LIGHT);
        for (int s : new int[] {-1, 1}) {
            fill(-50, 6, s * 4, -50, 6, s * 6, "water");
            fill(-50, 6, s * 6, -42, 6, s * 6, "water");
            for (int i = 0; i < 3; i++) {
                int top = 6 - 2 * i;
                fill(-41 + i, top - 1, s * 6, -41 + i, top, s * 6, "water[level=8]");
            }
            palm(-47, s * 15, 6);
            palm(-59, s * 14, 8);
            palm(-53, s * 17, 5);
        }
        // What is left of the colonnade on the other side of the fairway.
        int[] tall = {9, 9, 9, 4, 9, 2, 6};
        for (int i = 0; i < tall.length; i++) {
            int v = 5 * i - 15;
            post(16, v, 0, "prismarine_bricks");
            disc(16, 0, v, 1.1, "prismarine_bricks");
            column(16, v, 1, tall[i], tall[i] < 9);
        }
        fill(16, 10, -16, 16, 10, -4, QUARTZ);
        fill(16, 11, -16, 16, 11, -6, COPPER);
        fill(18, -1, 1, 24, -1, 1, lying("quartz_pillar", true));
        fill(14, -1, 10, 14, -1, 14, lying("quartz_pillar", false));
        for (int v : new int[] {-10, 5}) set(17, 0, v, LIGHT);
    }

    private void plinthOfTemple(int step, int h, String block) {
        fill(-60 + step, h, -11 + step, -40 - step, h, 11 - step, block);
    }

    private void ship() {
        // Bow up on a reef, stern underwater. A broken rail opens directly onto the pier.
        for (int v = -16; v <= 15; v++) {
            int beam = 6 - v * v / 51;
            int lift = v < -8 ? (-8 - v) / 2 : v > 7 ? (7 - v) / 2 : 0;
            for (int u = -23 - beam; u <= -23 + beam; u++) {
                int rim = Math.abs(u + 23);
                int y = 1 + lift;
                fill(u, y - 5 + rim / 2, v, u, y, v, rim == beam ? "dark_oak_planks" : DECK);
                if (rim == beam && Math.abs(v) > 2) set(u, y + 1, v, LOG);
                if (v % 4 == 0) set(u, y, v, BEAM);
            }
        }
        for (int v = -16; v <= -12; v++) post(-23, v, 0, "tuff");
        fill(-26, 2, 4, -20, 5, 7, BEAM);
        fill(-25, 2, 4, -21, 4, 6, "air");
        fill(-27, 6, 3, -19, 6, 8, "dark_oak_planks");
        set(-23, 4, 6, Plan.lantern(true));
        disc(-23, 17, -3, 2.4, "dark_oak_planks");
        climb(-23, -3, 1, 17);
        pennant(-24, 18, -3, "black_wool");
        for (int x = -29; x <= -17; x++) {
            set(x, 14, -4, LOG);
            int length = 3 + Math.floorMod(x * 11, 5);
            if (x != -21 && x != -26) fill(x, 14 - length, -4, x, 13, -4, x % 4 == 0 ? "gray_wool" : "white_wool");
        }
        set(-23, 14, -3, LOG);
        set(-26, 2, 2, BARREL);
        set(-26, 2, 1, BARREL);
    }

    private void crane() {
        volcano();
        disc(-23, 2, 0, 10, "polished_blackstone_bricks");
        // The furnace with its fire, and a stack that smokes.
        fill(-31, 3, -8, -26, 6, -3, "deepslate_bricks");
        fill(-31, 7, -8, -26, 7, -3, "polished_blackstone");
        fill(-30, 8, -7, -27, 9, -4, "deepslate_tiles");
        fill(-27, 3, -6, -27, 4, -5, "shroomlight");
        fill(-26, 3, -6, -26, 4, -5, "orange_stained_glass");
        fill(-30, 10, -7, -28, 16, -5, "bricks");
        fill(-30, 16, -7, -28, 16, -5, "polished_blackstone");
        fill(-29, 15, -6, -29, 16, -6, "air");
        set(-29, 14, -6, SMOKE);
        for (int v : new int[] {4, 6}) {
            fill(-24, 3, v, -24, 16, v, BEAM);
            fill(-28, 15, v, -11, 15, v, LOG);
            for (int i = 0; i < 8; i++) set(-24 + i, 7 + i, v, "cut_copper");
        }
        fill(-28, 13, 4, -26, 16, 6, "polished_basalt");
        fill(-12, 15, 4, -12, 15, 6, "cut_copper");
        fill(-12, 10, 5, -12, 14, 5, "iron_chain");
        fill(-12, 5, 5, -12, 9, 5, "blackstone");
        fill(-12, 8, 4, -12, 8, 6, "blackstone");
        fill(-12, 5, 3, -12, 5, 7, "blackstone");
        for (int v : new int[] {3, 7}) set(-12, 6, v, GOLD);
        climb(-24, 4, 2, 16);
        set(-17, 3, -4, BARREL);
        set(-18, 3, -3, "anvil[facing=north]");
        // Another anchor, leaning on nothing but its own arms.
        fill(-22, 3, -1, -22, 8, -1, "blackstone");
        fill(-22, 3, -4, -22, 3, 2, "blackstone");
        for (int v : new int[] {-4, 2}) set(-22, 4, v, "cut_copper");
        fill(-22, 7, -2, -22, 7, 0, "blackstone");
    }

    /** A crater full of lava on the other side of the fairway, with a stream down to the water. */
    private void volcano() {
        int level = 16;
        int u = Archipelago.CRATER_U;
        int v = Archipelago.CRATER_V;
        for (int h = 12; h <= level; h++) {
            for (int x = -4; x <= 4; x++) {
                for (int z = -4; z <= 4; z++) {
                    if (Math.hypot(x, z) < Archipelago.CRATER && surface(u + x, v + z) < h) set(u + x, h, v + z, LAVA);
                }
            }
        }
        set(u, level, v, "magma_block");
        set(u, level + 1, v, SMOKE);
        for (int z = v - 1; z <= v + 1; z++) {
            int from = level;
            for (int x = u - 4; x > 9 && from > 1; x--) {
                int to = Math.clamp(surface(x, z), 1, from);
                fill(x, to, z, x, from, z, LAVA);
                fill(x, from + 1, z, x, level + 4, z, "air");
                from = to;
            }
        }
    }

    private void fort() {
        blossom(-36, 0, 7);
        fill(-33, 2, -9, -16, 2, 9, "mossy_stone_bricks");
        for (int v : new int[] {-9, 9}) {
            for (int u = -33; u <= -16; u++) {
                int height = 6 + Math.floorMod(v * u, 4);
                fill(u, 3, v, u, height, v, Plan.rock(u, v, 0));
                fill(u, 9, v - 1, u, 9, v + 1, BRICK);
                if (u % 2 == 0) set(u, 10, v, BRICK);
            }
        }
        for (int u : new int[] {-32, -17})
            for (int v : new int[] {-8, 8}) {
                int top = u == -32 && v == 8 ? 16 : v == -8 ? 11 : 7;
                for (int h = 3; h <= top; h++) disc(u, h, v, 3, h % 4 == 0 ? "cracked_stone_bricks" : BRICK);
                disc(u, top + 1, v, 3.8, BRICK);
                for (int i = -2; i <= 2; i += 2) for (int s : new int[] {-1, 1}) set(u + i, top + 2, v + s * 3, BRICK);
                climb(u, v > 0 ? v - 3 : v + 3, 2, top + 1);
                if (top == 16) pennant(u, top + 2, v, "cyan_wool");
            }
        fill(-32, 3, -7, -31, 10, 7, "mossy_stone_bricks");
        fill(-32, 3, -2, -31, 7, 2, "air");
        fill(-32, 8, -1, -31, 8, 1, "air");
        fill(-31, 10, -8, -30, 10, 8, BRICK);
        set(-31, 8, 0, Plan.lantern(true));
        for (int i = 0; i < 8; i++) fill(-22 - i, 3 + i, 2, -22 - i, 3 + i, 3, BRICK);
    }
}
