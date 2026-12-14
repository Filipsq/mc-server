package pl.mchosting.server.hub;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.random.RandomGenerator;
import java.util.random.RandomGeneratorFactory;

/**
 * The island hub: a central island with the main castle, the spawn and a ring of game portals, and
 * six themed islands around it, each with its own small castle, joined by bridges. Every block is a
 * Minecraft material name. Built with a fixed seed, so building it again gives the same map.
 *
 * <p>Portals of games that exist (Łowcy Okazów, Smecz!) are open, the other portals and islands
 * say "coming soon".
 */
final class IslandPlan {

    static final long SEED = 20261206L;
    /** Top of the island floors; players stand one block higher. */
    static final int FLOOR_Y = 100;

    static final int CENTER_RADIUS = 34;
    static final int ISLAND_RADIUS = 20;
    static final int ISLAND_DISTANCE = 80;

    record Placement(int x, int y, int z, String block) {}

    /** A floating text. {@code text} is MiniMessage written by us, never with player text in it. */
    record Label(double x, double y, double z, String text, float scale, String tag) {}

    /** The inside of an open portal: walking into it joins the game. */
    record Gate(String gameId, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {}

    /** Where a player appears, looking at {@code yaw} (0 = south). */
    record Spot(double x, double y, double z, float yaw) {}

    /** Tag of labels whose text the hub keeps up to date with the players in a game. */
    static final String COUNT_TAG_PREFIX = "mchub_count_";
    /** Tag of every label of this map, so a rebuild can remove the old ones. */
    static final String LABEL_TAG = "mchub_label";

    static final Spot SPAWN = new Spot(0.5, FLOOR_Y + 1.5, 0.5, 0f);

    /** Colors of a themed island and its castle. */
    private record Theme(
            String name,
            String top,
            String topAccent,
            String soil,
            String rock,
            String wall,
            String trim,
            String roof,
            String glass,
            String bridge,
            String color) {}

    private static final List<Theme> THEMES = List.of(
            new Theme(
                    "Wiśniowy Taras",
                    "GRASS_BLOCK",
                    "PINK_PETALS",
                    "DIRT",
                    "PINK_TERRACOTTA",
                    "PINK_TERRACOTTA",
                    "STRIPPED_CHERRY_LOG",
                    "PINK_CONCRETE",
                    "PINK_STAINED_GLASS",
                    "CHERRY_PLANKS",
                    "#ff8fc8"),
            new Theme(
                    "Kryształowe Szczyty",
                    "SNOW_BLOCK",
                    "PACKED_ICE",
                    "PACKED_ICE",
                    "CALCITE",
                    "PACKED_ICE",
                    "AMETHYST_BLOCK",
                    "LIGHT_BLUE_CONCRETE",
                    "LIGHT_BLUE_STAINED_GLASS",
                    "BLUE_ICE",
                    "#7fd9ff"),
            new Theme(
                    "Wydmy Zachodu",
                    "SAND",
                    "SMOOTH_SANDSTONE",
                    "SANDSTONE",
                    "ORANGE_TERRACOTTA",
                    "SMOOTH_SANDSTONE",
                    "CUT_RED_SANDSTONE",
                    "ORANGE_CONCRETE",
                    "ORANGE_STAINED_GLASS",
                    "SMOOTH_SANDSTONE",
                    "#ffa040"),
            new Theme(
                    "Grzybowa Laguna",
                    "MYCELIUM",
                    "MOSS_BLOCK",
                    "DIRT",
                    "PURPLE_TERRACOTTA",
                    "MUSHROOM_STEM",
                    "RED_MUSHROOM_BLOCK",
                    "RED_CONCRETE",
                    "MAGENTA_STAINED_GLASS",
                    "PURPUR_BLOCK",
                    "#d070ff"),
            new Theme(
                    "Ruiny Dżungli",
                    "MOSS_BLOCK",
                    "GRASS_BLOCK",
                    "DIRT",
                    "MOSSY_COBBLESTONE",
                    "MOSSY_STONE_BRICKS",
                    "CHISELED_STONE_BRICKS",
                    "GREEN_CONCRETE",
                    "LIME_STAINED_GLASS",
                    "JUNGLE_PLANKS",
                    "#5ed35e"),
            new Theme(
                    "Neonowa Kuźnia",
                    "GRAY_CONCRETE",
                    "YELLOW_CONCRETE",
                    "BLACKSTONE",
                    "RED_TERRACOTTA",
                    "BLACK_CONCRETE",
                    "WAXED_CUT_COPPER",
                    "RED_CONCRETE",
                    "RED_STAINED_GLASS",
                    "WAXED_COPPER_BLOCK",
                    "#ff5040"));

    private final Map<Long, String> blocks = new HashMap<>();
    private final List<Label> labels = new ArrayList<>();
    private final List<Gate> gates = new ArrayList<>();
    /** Positions emptied on purpose (portal openings), for {@link #removed}. */
    private final Set<Long> cleared = new HashSet<>();

    private final RandomGenerator random;

    private IslandPlan(long seed) {
        this.random = RandomGeneratorFactory.of("L64X128MixRandom").create(seed);
    }

    /** The whole map, built once. */
    static IslandPlan create() {
        IslandPlan plan = new IslandPlan(SEED);
        plan.build();
        return plan;
    }

    /** Every block, lowest first, so supports go in before what stands on them. */
    List<Placement> blocks() {
        List<Placement> list = new ArrayList<>(blocks.size());
        for (Map.Entry<Long, String> entry : blocks.entrySet()) {
            long key = entry.getKey();
            list.add(new Placement(unpackX(key), unpackY(key), unpackZ(key), entry.getValue()));
        }
        list.sort(Comparator.comparingInt(Placement::y)
                .thenComparingInt(Placement::x)
                .thenComparingInt(Placement::z));
        return list;
    }

    /** Positions this plan empties and leaves empty, as placements of air. */
    List<Placement> removed() {
        List<Placement> list = new ArrayList<>();
        for (long key : cleared) {
            if (!blocks.containsKey(key)) {
                list.add(new Placement(unpackX(key), unpackY(key), unpackZ(key), "AIR"));
            }
        }
        return list;
    }

    List<Label> labels() {
        return List.copyOf(labels);
    }

    List<Gate> gates() {
        return List.copyOf(gates);
    }

    /** Block at a position, or null for air (for tests). */
    String blockAt(int x, int y, int z) {
        return blocks.get(pack(x, y, z));
    }

    /** Smallest box holding every block: {minX, minY, minZ, maxX, maxY, maxZ}. */
    int[] bounds() {
        int[] b = {
            Integer.MAX_VALUE,
            Integer.MAX_VALUE,
            Integer.MAX_VALUE,
            Integer.MIN_VALUE,
            Integer.MIN_VALUE,
            Integer.MIN_VALUE
        };
        for (long key : blocks.keySet()) {
            int x = unpackX(key);
            int y = unpackY(key);
            int z = unpackZ(key);
            b[0] = Math.min(b[0], x);
            b[1] = Math.min(b[1], y);
            b[2] = Math.min(b[2], z);
            b[3] = Math.max(b[3], x);
            b[4] = Math.max(b[4], y);
            b[5] = Math.max(b[5], z);
        }
        return b;
    }

    // ---- layout ---------------------------------------------------------

    private void build() {
        centralIsland();
        mainCastle();
        spawnFountain();
        prismCore();
        for (int i = 0; i < THEMES.size(); i++) {
            double angle = islandAngle(i);
            int cx = (int) Math.round(Math.cos(angle) * ISLAND_DISTANCE);
            int cz = (int) Math.round(Math.sin(angle) * ISLAND_DISTANCE);
            Theme theme = THEMES.get(i);
            bridge(angle, theme);
            themedIsland(cx, cz, theme, i);
        }
        portals();
        labels.add(new Label(
                0.5, FLOOR_Y + 40, -20.5, "<gradient:#ffd84a:#ff7ad9><b>mchosting.pl</b></gradient>", 4f, ""));
    }

    /** Island directions, measured from east towards south. North stays free for the castle. */
    static double islandAngle(int index) {
        return Math.toRadians(60.0 * index);
    }

    // ---- central island -------------------------------------------------

    private static final String[] PASTELS = {
        "PINK_CONCRETE", "LIGHT_BLUE_CONCRETE", "LIME_CONCRETE", "YELLOW_CONCRETE", "MAGENTA_CONCRETE", "CYAN_CONCRETE"
    };

    private void centralIsland() {
        int r = CENTER_RADIUS;
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                double d = Math.hypot(x, z);
                if (d > r + 0.5) {
                    continue;
                }
                String top;
                if (d > r - 6) {
                    top = "GRASS_BLOCK";
                } else if (d <= 7.5) {
                    top = d > 6.5 ? "GOLD_BLOCK" : "SMOOTH_QUARTZ";
                } else if (Math.abs(x) <= 1 || Math.abs(z) <= 1) {
                    top = "QUARTZ_BRICKS";
                } else if ((int) d % 6 == 0) {
                    top = "WHITE_CONCRETE";
                } else {
                    int sector = (int) Math.floor((Math.atan2(z, x) + Math.PI) / (Math.PI / 3)) % PASTELS.length;
                    boolean checker = ((x >> 1) + (z >> 1)) % 2 == 0;
                    top = checker ? PASTELS[sector] : "WHITE_CONCRETE";
                }
                set(x, FLOOR_Y, z, top);
                underside(x, z, d, r, "DIRT", "STONE", "WHITE_TERRACOTTA");
                if (top.equals("GRASS_BLOCK")) {
                    decorateGrass(x, z, d > r - 1.5);
                }
            }
        }
    }

    /** The rock below a floor column, longer near the middle so the island ends in a point. */
    private void underside(int x, int z, double d, int radius, String soil, String rock, String stripe) {
        double edge = 1.0 - d / (radius + 1.0);
        int depth = 2 + (int) Math.round(edge * radius * 0.75 + random.nextDouble() * 2.5);
        for (int k = 1; k <= depth; k++) {
            String block;
            if (k <= 2) {
                block = soil;
            } else if (k % 5 == 0) {
                block = stripe;
            } else {
                block = rock;
            }
            set(x, FLOOR_Y - k, z, block);
        }
    }

    private static final String[] FLOWERS = {
        "POPPY", "DANDELION", "BLUE_ORCHID", "ALLIUM", "AZURE_BLUET", "PINK_TULIP", "CORNFLOWER", "OXEYE_DAISY"
    };

    private void decorateGrass(int x, int z, boolean rim) {
        if (rim) {
            // A low hedge at the very edge, so nobody walks off by accident.
            set(x, FLOOR_Y + 1, z, "FLOWERING_AZALEA_LEAVES");
            return;
        }
        double roll = random.nextDouble();
        if (roll < 0.12) {
            set(x, FLOOR_Y + 1, z, FLOWERS[random.nextInt(FLOWERS.length)]);
        } else if (roll < 0.30) {
            set(x, FLOOR_Y + 1, z, "SHORT_GRASS");
        }
    }

    // ---- spawn ----------------------------------------------------------

    private void spawnFountain() {
        // A round basin of water around the spawn with four ways out.
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                double d = Math.hypot(x, z);
                boolean path = Math.abs(x) <= 1 || Math.abs(z) <= 1;
                if (d > 3.5 && d <= 5.5 && !path) {
                    set(x, FLOOR_Y, z, "WATER");
                    set(x, FLOOR_Y - 1, z, "LIGHT_BLUE_CONCRETE");
                } else if (d > 5.5 && d <= 6.5 && !path) {
                    set(x, FLOOR_Y + 1, z, "QUARTZ_SLAB");
                }
            }
        }
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                if (Math.hypot(x, z) <= 3.5) {
                    set(x, FLOOR_Y + 1, z, "SMOOTH_QUARTZ_SLAB");
                }
            }
        }
    }

    /** The crystal over the spawn: an amethyst heart in a rainbow glass shell. */
    private void prismCore() {
        int cy = FLOOR_Y + 14;
        String[] shell = {
            "RED_STAINED_GLASS",
            "ORANGE_STAINED_GLASS",
            "YELLOW_STAINED_GLASS",
            "LIME_STAINED_GLASS",
            "LIGHT_BLUE_STAINED_GLASS",
            "MAGENTA_STAINED_GLASS"
        };
        for (int x = -4; x <= 4; x++) {
            for (int y = -6; y <= 6; y++) {
                for (int z = -4; z <= 4; z++) {
                    double m = Math.abs(x) / 4.0 + Math.abs(y) / 6.0 + Math.abs(z) / 4.0;
                    if (m > 1.0) {
                        continue;
                    }
                    String block;
                    if (m <= 0.45) {
                        block = "AMETHYST_BLOCK";
                    } else {
                        block = shell[Math.floorMod(y + 6, 12) / 2];
                    }
                    set(x, cy + y, z, block);
                }
            }
        }
        labels.add(new Label(0.5, FLOOR_Y + 3.2, 0.5, "<white>Witaj w hubie <gold><b>mchosting.pl</b>", 1.2f, ""));
        labels.add(new Label(
                0.5,
                FLOOR_Y + 2.8,
                0.5,
                "<gray>Wejdź w portal przed sobą albo użyj <yellow>kompasu<gray>, aby zagrać",
                0.8f,
                ""));
    }

    // ---- main castle ----------------------------------------------------

    private void mainCastle() {
        castle(
                0,
                -20,
                10,
                8,
                0,
                1,
                "QUARTZ_BRICKS",
                "GOLD_BLOCK",
                new String[] {"PINK_CONCRETE", "LIGHT_BLUE_CONCRETE", "YELLOW_CONCRETE", "LIME_CONCRETE"},
                "PURPLE_CONCRETE",
                "WHITE_STAINED_GLASS",
                "SMOOTH_QUARTZ");
    }

    /**
     * A square castle around ({@code cx}, {@code cz}): walls with battlements, a round tower in each
     * corner, a tall keep in the middle and a gate facing ({@code fx}, {@code fz}).
     */
    private void castle(
            int cx,
            int cz,
            int half,
            int wallHeight,
            int fx,
            int fz,
            String wall,
            String trim,
            String[] towerRoofs,
            String keepRoof,
            String glass,
            String floor) {
        int base = FLOOR_Y + 1;
        int towerRadius = Math.max(2, half / 4);
        int towerHeight = wallHeight + 5;
        // Courtyard floor.
        for (int x = cx - half; x <= cx + half; x++) {
            for (int z = cz - half; z <= cz + half; z++) {
                set(x, FLOOR_Y, z, floor);
                for (int y = base; y < base + wallHeight + 2; y++) {
                    remove(x, y, z);
                }
            }
        }
        // Walls.
        for (int i = -half; i <= half; i++) {
            for (int y = base; y < base + wallHeight; y++) {
                String block = y == base + wallHeight - 1 ? trim : wall;
                if (y == base + 3 && Math.floorMod(i, 4) == 2) {
                    block = glass;
                }
                set(cx + i, y, cz - half, block);
                set(cx + i, y, cz + half, block);
                set(cx - half, y, cz + i, block);
                set(cx + half, y, cz + i, block);
            }
            if (Math.floorMod(i, 2) == 0) {
                int top = base + wallHeight;
                set(cx + i, top, cz - half, wall);
                set(cx + i, top, cz + half, wall);
                set(cx - half, top, cz + i, wall);
                set(cx + half, top, cz + i, wall);
            }
        }
        // Gate towards the facing side, 3 wide and 5 tall, with a gold arch.
        int gateWidth = 1;
        for (int i = -gateWidth; i <= gateWidth; i++) {
            for (int y = base; y < base + 5; y++) {
                int[] at = sidePoint(cx, cz, half, fx, fz, i);
                remove(at[0], y, at[1]);
            }
            int[] top = sidePoint(cx, cz, half, fx, fz, i);
            set(top[0], base + 5, top[1], trim);
        }
        for (int i : new int[] {-gateWidth - 1, gateWidth + 1}) {
            for (int y = base; y < base + 6; y++) {
                int[] at = sidePoint(cx, cz, half, fx, fz, i);
                set(at[0], y, at[1], trim);
            }
        }
        // Corner towers with pointed roofs.
        int[][] corners = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        for (int c = 0; c < corners.length; c++) {
            int tx = cx + corners[c][0] * half;
            int tz = cz + corners[c][1] * half;
            tower(tx, tz, towerRadius, base, towerHeight, wall, trim, glass, towerRoofs[c % towerRoofs.length]);
        }
        // The keep in the middle, taller than everything else.
        int keepRadius = Math.max(2, half / 3);
        tower(cx, cz, keepRadius, base, towerHeight + 6, wall, trim, glass, keepRoof);
    }

    /** A point on the castle side that faces ({@code fx}, {@code fz}), {@code offset} along it. */
    private static int[] sidePoint(int cx, int cz, int half, int fx, int fz, int offset) {
        if (Math.abs(fx) >= Math.abs(fz)) {
            return new int[] {cx + Integer.signum(fx) * half, cz + offset};
        }
        return new int[] {cx + offset, cz + Integer.signum(fz) * half};
    }

    private void tower(
            int tx, int tz, int radius, int base, int height, String wall, String trim, String glass, String roof) {
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                double d = Math.hypot(x, z);
                if (d > radius + 0.5) {
                    continue;
                }
                boolean shell = d > radius - 0.5;
                for (int y = base; y < base + height; y++) {
                    if (shell) {
                        boolean window = (y - base) % 5 == 3 && (x == 0 || z == 0);
                        set(tx + x, y, tz + z, window ? glass : wall);
                    } else {
                        remove(tx + x, y, tz + z);
                    }
                }
                set(tx + x, base + height, tz + z, trim);
            }
        }
        // Cone roof, a little wider than the tower.
        int roofRadius = radius + 1;
        int roofHeight = roofRadius * 2 + 2;
        for (int k = 0; k <= roofHeight; k++) {
            double layer = roofRadius * (1.0 - (double) k / roofHeight) + 0.3;
            for (int x = -roofRadius; x <= roofRadius; x++) {
                for (int z = -roofRadius; z <= roofRadius; z++) {
                    if (Math.hypot(x, z) <= layer) {
                        set(tx + x, base + height + 1 + k, tz + z, roof);
                    }
                }
            }
        }
        set(tx, base + height + roofHeight + 2, tz, "GOLD_BLOCK");
    }

    // ---- portals --------------------------------------------------------

    /** Where the portals stand: {x, z, facing x, facing z}. The first one is in front of the spawn. */
    static final int[][] PORTALS = {
        {0, 18, 0, -1},
        {-9, 17, 0, -1},
        {9, 17, 0, -1},
        {-17, 8, 1, 0},
        {17, 8, -1, 0},
        {-17, -3, 1, 0},
        {17, -3, -1, 0}
    };

    /** A portal that leads into a game: its title and the coloured step in front of it. */
    record OpenPortal(String gameId, String title, String pad) {}

    /** Open portals by their index in {@link #PORTALS}; the others say "coming soon". */
    static final Map<Integer, OpenPortal> OPEN_PORTALS = Map.of(
            0, new OpenPortal("lowy", "<gold><b>ŁOWCY OKAZÓW</b>", "LIME_CONCRETE"),
            1, new OpenPortal("smecz", "<gradient:#ffb02e:#ff5a3c><b>SMECZ!</b></gradient>", "ORANGE_CONCRETE"),
            2, new OpenPortal("legendy", "<gradient:#c084fc:#67e8f9><b>LEGENDY</b></gradient>", "PURPLE_CONCRETE"),
            3, new OpenPortal("las", "<gradient:#84cc16:#ffb347><b>PRZEKLĘTY LAS</b></gradient>", "GREEN_CONCRETE"));

    private void portals() {
        for (int i = 0; i < PORTALS.length; i++) {
            int[] p = PORTALS[i];
            OpenPortal open = OPEN_PORTALS.get(i);
            if (open != null) {
                portal(p[0], p[1], p[2], p[3], open.pad(), null);
                gates.add(gateOf(open.gameId(), p[0], p[1]));
                labels.add(new Label(p[0] + 0.5, FLOOR_Y + 8.4, p[1] + 0.5, open.title(), 1.8f, ""));
                labels.add(new Label(
                        p[0] + 0.5,
                        FLOOR_Y + 7.6,
                        p[1] + 0.5,
                        "<green>Grają: 0",
                        1.0f,
                        COUNT_TAG_PREFIX + open.gameId()));
            } else {
                Theme theme = THEMES.get(i - 1);
                portal(p[0], p[1], p[2], p[3], null, theme.glass());
                labels.add(new Label(
                        p[0] + 0.5, FLOOR_Y + 3.5, p[1] + 0.5, "<color:" + theme.color() + "><b>?</b>", 4f, ""));
                labels.add(new Label(p[0] + 0.5, FLOOR_Y + 8.0, p[1] + 0.5, "<gray>Wkrótce nowa gra", 1.0f, ""));
            }
        }
    }

    /**
     * Only the portals with their labels and gates, for refreshing them on a map that is already
     * built (a new game opens a portal without rebuilding the islands).
     */
    static IslandPlan portalsOnly() {
        IslandPlan plan = new IslandPlan(SEED);
        plan.portals();
        return plan;
    }

    /** The 3×4 opening of the portal at ({@code x}, {@code z}): a box one block deep. */
    private static Gate gateOf(String gameId, int x, int z) {
        return new Gate(gameId, x - 1, FLOOR_Y + 1, z - 1, x + 1, FLOOR_Y + 4, z + 1);
    }

    /**
     * A portal frame: the same quartz and gold frame for every game, 5 wide and 6 tall. Open
     * portals ({@code pad} set) have an empty opening over a colored step; closed ones are glass.
     */
    private void portal(int x, int z, int fx, int fz, String pad, String glass) {
        boolean alongX = fx == 0; // the frame runs along x when it faces north or south
        for (int i = -2; i <= 2; i++) {
            for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 6; y++) {
                int bx = alongX ? x + i : x;
                int bz = alongX ? z : z + i;
                boolean edge = Math.abs(i) == 2 || y == FLOOR_Y + 6 || y == FLOOR_Y + 5;
                String block;
                if (edge) {
                    boolean corner = Math.abs(i) == 2 && (y == FLOOR_Y + 1 || y == FLOOR_Y + 6);
                    block = corner ? "CHISELED_QUARTZ_BLOCK" : y >= FLOOR_Y + 5 ? "GOLD_BLOCK" : "QUARTZ_PILLAR";
                } else if (glass != null) {
                    block = glass;
                } else {
                    block = null;
                }
                if (block == null) {
                    remove(bx, y, bz);
                } else {
                    set(bx, y, bz, block);
                }
            }
        }
        // A colored strip on the floor in front of and behind the portal.
        for (int i = -1; i <= 1; i++) {
            for (int d = -1; d <= 1; d++) {
                int bx = alongX ? x + i : x + d;
                int bz = alongX ? z + d : z + i;
                set(bx, FLOOR_Y, bz, pad != null ? pad : "QUARTZ_BRICKS");
            }
        }
    }

    // ---- bridges --------------------------------------------------------

    private void bridge(double angle, Theme theme) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        double start = CENTER_RADIUS - 3;
        double end = ISLAND_DISTANCE - ISLAND_RADIUS + 3;
        for (double t = start; t <= end; t += 0.25) {
            double px = cos * t;
            double pz = sin * t;
            for (double w = -2.5; w <= 2.5; w += 0.25) {
                int bx = (int) Math.round(px - sin * w);
                int bz = (int) Math.round(pz + cos * w);
                boolean rail = Math.abs(w) > 1.75;
                set(bx, FLOOR_Y, bz, rail ? theme.trim() : theme.bridge());
                if (rail) {
                    set(bx, FLOOR_Y + 1, bz, "WHITE_STAINED_GLASS_PANE");
                    set(bx, FLOOR_Y - 1, bz, theme.trim());
                } else {
                    // Clear the hedge where the bridge meets an island.
                    remove(bx, FLOOR_Y + 1, bz);
                    set(bx, FLOOR_Y - 1, bz, theme.rock());
                }
            }
        }
    }

    // ---- themed islands -------------------------------------------------

    private void themedIsland(int cx, int cz, Theme theme, int index) {
        int r = ISLAND_RADIUS;
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                double d = Math.hypot(x, z);
                if (d > r + 0.5) {
                    continue;
                }
                String top = random.nextDouble() < 0.2 ? accentFloor(theme) : theme.top();
                set(cx + x, FLOOR_Y, cz + z, top);
                underside(cx + x, cz + z, d, r, theme.soil(), theme.rock(), theme.trim());
            }
        }
        // Castle in the middle, gate towards the central island.
        castle(
                cx,
                cz,
                8,
                6,
                -cx,
                -cz,
                theme.wall(),
                theme.trim(),
                new String[] {theme.roof()},
                theme.roof(),
                theme.glass(),
                theme.top().equals("SAND") ? "SMOOTH_SANDSTONE" : theme.wall());
        decorate(cx, cz, index);
        labels.add(new Label(
                cx + 0.5, FLOOR_Y + 23, cz + 0.5, "<color:" + theme.color() + "><b>" + theme.name(), 2.5f, ""));
        double toCenter = Math.atan2(-cz, -cx);
        double lx = cx + Math.cos(toCenter) * 12;
        double lz = cz + Math.sin(toCenter) * 12;
        labels.add(new Label(lx + 0.5, FLOOR_Y + 3.5, lz + 0.5, "<color:" + theme.color() + "><b>?</b>", 3f, ""));
        labels.add(new Label(lx + 0.5, FLOOR_Y + 2.6, lz + 0.5, "<white>Wkrótce nowa gra", 1f, ""));
    }

    /** Floor accents that are full blocks, so nothing floats or replaces the floor with a plant. */
    private static String accentFloor(Theme theme) {
        return theme.topAccent().equals("PINK_PETALS") ? "MOSS_BLOCK" : theme.topAccent();
    }

    private void decorate(int cx, int cz, int index) {
        for (int n = 0; n < 9; n++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double dist = 12 + random.nextDouble() * 5;
            int x = cx + (int) Math.round(Math.cos(angle) * dist);
            int z = cz + (int) Math.round(Math.sin(angle) * dist);
            // Keep the path from the bridge to the castle gate free.
            double toCenter = Math.atan2(-cz, -cx);
            double diff = Math.abs(Math.IEEEremainder(angle - toCenter, Math.PI * 2));
            if (diff < 0.5) {
                continue;
            }
            switch (index) {
                case 0 -> tree(x, z, "CHERRY_LOG", "CHERRY_LEAVES", 5);
                case 1 -> iceSpike(x, z);
                case 2 -> cactus(x, z);
                case 3 -> mushroom(x, z, n % 2 == 0);
                case 4 -> tree(x, z, "JUNGLE_LOG", "JUNGLE_LEAVES", 7);
                default -> pillar(x, z);
            }
        }
    }

    private void tree(int x, int z, String log, String leaves, int height) {
        int top = FLOOR_Y + height;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    if (Math.abs(dx) + Math.abs(dz) + Math.abs(dy) <= 3) {
                        set(x + dx, top + dy, z + dz, leaves);
                    }
                }
            }
        }
        set(x, top + 2, z, leaves);
        for (int y = FLOOR_Y + 1; y <= top; y++) {
            set(x, y, z, log);
        }
    }

    private void iceSpike(int x, int z) {
        int height = 6 + random.nextInt(5);
        for (int y = 0; y < height; y++) {
            int radius = y < height / 3 ? 1 : 0;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) <= radius) {
                        set(x + dx, FLOOR_Y + 1 + y, z + dz, y % 3 == 2 ? "BLUE_ICE" : "PACKED_ICE");
                    }
                }
            }
        }
    }

    private void cactus(int x, int z) {
        set(x, FLOOR_Y, z, "SAND");
        int height = 2 + random.nextInt(2);
        for (int y = 1; y <= height; y++) {
            set(x, FLOOR_Y + y, z, "CACTUS");
        }
    }

    private void mushroom(int x, int z, boolean red) {
        int height = 4 + random.nextInt(3);
        for (int y = 1; y <= height; y++) {
            set(x, FLOOR_Y + y, z, "MUSHROOM_STEM");
        }
        String cap = red ? "RED_MUSHROOM_BLOCK" : "BROWN_MUSHROOM_BLOCK";
        int radius = red ? 2 : 3;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (Math.hypot(dx, dz) <= radius + 0.3) {
                    set(x + dx, FLOOR_Y + height + 1, z + dz, cap);
                }
            }
        }
        set(x, FLOOR_Y + height + 2, z, cap);
    }

    private void pillar(int x, int z) {
        int height = 4 + random.nextInt(4);
        for (int y = 1; y <= height; y++) {
            set(x, FLOOR_Y + y, z, y % 2 == 0 ? "YELLOW_CONCRETE" : "WAXED_COPPER_BLOCK");
        }
        set(x, FLOOR_Y + height + 1, z, "WAXED_CUT_COPPER");
    }

    // ---- storage --------------------------------------------------------

    private void set(int x, int y, int z, String block) {
        blocks.put(pack(x, y, z), block);
    }

    private void remove(int x, int y, int z) {
        blocks.remove(pack(x, y, z));
        cleared.add(pack(x, y, z));
    }

    private static long pack(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF);
    }

    private static int unpackX(long key) {
        return (int) (key >> 38);
    }

    private static int unpackY(long key) {
        return (int) (key << 52 >> 52);
    }

    private static int unpackZ(long key) {
        return (int) (key << 26 >> 38);
    }
}
