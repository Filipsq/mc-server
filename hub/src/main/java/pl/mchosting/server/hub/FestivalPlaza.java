package pl.mchosting.server.hub;

import java.util.List;
import pl.mchosting.server.api.UnderConstruction;

/** Local axes at each entrance: u runs to the visitor's right, depth runs into the game. */
final class FestivalPlaza {
    private static final int Y = IslandPlan.FLOOR_Y;
    private static final String LIGHT = "SEA_LANTERN";
    private static final String GOLD = "GOLD_BLOCK";
    private static final String WHITE = "WHITE_CONCRETE";
    /** The game whose gate has the owl. */
    private static final String OWL = "las";

    private static final String DARK = "BLACK_CONCRETE";
    private final IslandPlan map;
    private final List<IslandPlan.Label> labels;
    private final List<IslandPlan.Gate> gates;
    private final List<IslandPlan.Site> sites;

    FestivalPlaza(
            IslandPlan map, List<IslandPlan.Label> labels, List<IslandPlan.Gate> gates, List<IslandPlan.Site> sites) {
        this.map = map;
        this.labels = labels;
        this.gates = gates;
        this.sites = sites;
    }

    private record Entry(String id, String title, int x, int z, boolean side, String wall, String trim, String path) {
        int bx(int u, int d) {
            return x - (side ? d : u);
        }

        int bz(int u, int d) {
            return z + (side ? -u : d);
        }
    }

    private static final List<Entry> ENTRIES = List.of(
            new Entry(
                    "lowy",
                    "<gradient:#cdff45:#ffbf21><b>ŁOWCY OKAZÓW</b></gradient>",
                    16,
                    18,
                    false,
                    "DARK_OAK_LOG",
                    "MOSS_BLOCK",
                    "LIME_CONCRETE"),
            new Entry(
                    "smecz",
                    "<gradient:#ffffff:#ff8b23><b>SMECZ!</b></gradient>",
                    0,
                    18,
                    false,
                    "SMOOTH_QUARTZ",
                    "CYAN_CONCRETE",
                    "LIGHT_BLUE_CONCRETE"),
            new Entry(
                    "legendy",
                    "<gradient:#fff18a:#ff9725><b>LEGENDY</b></gradient>",
                    -16,
                    18,
                    false,
                    "POLISHED_BLACKSTONE_BRICKS",
                    "AMETHYST_BLOCK",
                    "PURPLE_CONCRETE"),
            new Entry(
                    "las",
                    "<gradient:#bdfc72:#ffbc5c><b>PRZEKLĘTY LAS</b></gradient>",
                    -22,
                    6,
                    true,
                    "DEEPSLATE_TILES",
                    "WARPED_PLANKS",
                    "GREEN_CONCRETE"));

    void build() {
        // First, so that nothing of the building site is left once the game opens.
        for (Entry e : ENTRIES) if (e.id.equals(OWL)) OwlSite.clear((u, h, d, block) -> put(e, u, h, d, block));
        // Replace the former fountain and floating prism without touching the castle.
        for (int x = -4; x <= 4; x++)
            for (int z = -4; z <= 4; z++)
                for (int y = 8; y <= 20; y++) if (x * x + z * z <= 16) map.remove(x, Y + y, z);
        for (int x = -28; x <= 28; x++)
            for (int z = -20; z <= 24; z++) {
                double r = Math.hypot(x, z);
                int a = Math.abs(x);
                if (r > 33 || z <= -9 && a < 14) continue;
                if (z < -8 && a > 26) continue;
                String floor = (x + z) % 4 == 0 ? "STONE_BRICKS" : "SMOOTH_STONE";
                if (r < 8) floor = r >= 7 ? GOLD : "QUARTZ_BRICKS";
                if (r < 6 && (Math.min(a, Math.abs(z)) == 0 || a + Math.abs(z) <= 3)) floor = GOLD;
                if (r >= 8 && r < 9 || a == 15 && z < 1) floor = "POLISHED_ANDESITE";
                if (r > 10 && r < 11) floor = "CALCITE";
                if (z >= 6 && z <= 18)
                    for (Entry e : ENTRIES) {
                        if (e.side) continue;
                        int dx = Math.abs(x - (int) Math.round(e.x * Math.min(1, (z - 4) / 12.0)));
                        if (dx <= 2) floor = dx == 2 ? "SMOOTH_QUARTZ" : e.path;
                        if (z == 14 - dx && dx <= 1) floor = LIGHT;
                    }
                if (x <= -14 && Math.abs(z - 6) <= 1) floor = "GREEN_CONCRETE";
                map.set(x, Y, z, floor);
                if (r < 7 || z >= 15 || a >= 19) map.remove(x, Y + 1, z);
                if (a <= 1 && z >= -7 && z <= -3 || r <= 3.5)
                    map.set(x, Y + 1, z, a == 0 || z == 0 ? "CUT_COPPER_SLAB" : "SMOOTH_QUARTZ_SLAB");
            }
        for (int side : new int[] {-1, 1}) {
            for (int z : new int[] {-16, -5, 6}) if (side > 0 || z != 6) garden(side * 23, z);
            for (int x : new int[] {8, 20}) lamp(side * x, 12);
            for (int z : new int[] {-11, 0}) lamp(side * 17, z);
        }
        for (Entry e : ENTRIES) tunnel(e);
    }

    private void lamp(int x, int z) {
        map.set(x, Y + 1, z, "STONE_BRICKS");
        map.set(x, Y + 2, z, "DARK_OAK_FENCE");
        map.set(x, Y + 3, z, "OCHRE_FROGLIGHT");
        map.set(x, Y + 4, z, "DARK_OAK_SLAB");
    }

    private void garden(int x, int z) {
        for (int i = -4; i <= 4; i++)
            for (int j = -4; j <= 4; j++) {
                int r = i * i + j * j;
                if (r > 16) continue;
                map.set(x + i, Y, z + j, r > 11 ? "STRIPPED_SPRUCE_LOG" : "GRASS_BLOCK");
                map.set(
                        x + i,
                        Y + 1,
                        z + j,
                        r > 11 ? "FLOWERING_AZALEA_LEAVES" : r == 5 ? "PINK_TULIP" : "MOSS_CARPET");
            }
        for (int i = -2; i <= 2; i++)
            for (int j = -2; j <= 2; j++)
                for (int h = 3; h <= 6; h++)
                    if (i * i + j * j + (h - 4) * (h - 4) <= 6)
                        map.set(
                                x + i,
                                Y + h,
                                z + j,
                                (i + j + h) % 4 == 0 ? "CHERRY_LEAVES" : "FLOWERING_AZALEA_LEAVES");
        for (int h = 1; h <= 4; h++) map.set(x, Y + h, z, "OAK_LOG");
    }

    private void put(Entry e, int u, int h, int d, String m) {
        if (m == null) map.remove(e.bx(u, d), Y + h, e.bz(u, d));
        else map.set(e.bx(u, d), Y + h, e.bz(u, d), m);
    }

    private void tunnel(Entry e) {
        for (int d = 0; d <= 6; d++)
            for (int u = -6; u <= 6; u++) {
                int a = Math.abs(u);
                int ceiling = a <= 2 ? 7 : a == 3 ? 6 : a == 4 ? 5 : 1;
                put(e, u, 0, d, a <= 2 ? e.path : a == 3 ? LIGHT : e.wall);
                for (int h = 1; h <= 9; h++) {
                    String m = null;
                    if (h >= ceiling) {
                        m = h == ceiling || a == 5 || d % 3 == 0 && h < 8 ? e.trim : e.wall;
                        if (h == ceiling && (a == 0 || a == 3) && d % 3 == 0) m = LIGHT;
                        if (a == 5 && h >= 2 && h <= 4 && d == 0) m = "OCHRE_FROGLIGHT";
                        if (h == 9 && d == 0) m = e.path;
                    }
                    put(e, u, h, d, m);
                }
            }
        for (int side : new int[] {-1, 1}) {
            for (int i = 0; i < 3; i++) {
                put(e, side * (4 + i), 1, -1, e.trim);
                put(e, side * (4 + i), 9 + i % 2, 0, e.trim);
            }
            put(e, side * 5, 2, -1, "LANTERN");
            for (int h = 1; h <= 8; h++) put(e, side * 6, h, -1, h == 1 || h == 8 ? GOLD : e.wall);
            if (e.id.equals("lowy") || e.id.equals("las")) {
                for (int u = 4; u <= 6; u++)
                    for (int h = 6; h <= 10; h++)
                        if (h >= u + 1)
                            put(e, side * u, h, -2, e.side ? "WARPED_WART_BLOCK" : "FLOWERING_AZALEA_LEAVES");
            } else if (e.id.equals("legendy")) {
                for (int h = 9; h <= 13; h++) put(e, side * 6, h, 1, h == 13 ? LIGHT : e.trim);
            } else {
                for (int h = 9; h <= 14; h++) put(e, side * 6, h, 2, "IRON_BARS");
                for (int u = 5; u <= 6; u++) for (int h = 14; h <= 15; h++) put(e, side * u, h, 2, LIGHT);
            }
        }
        // A framed lintel behind the floating name, with inset lights along the inner arch.
        for (int u = -4; u <= 4; u++) {
            put(e, u, 8, -1, "POLISHED_BLACKSTONE_BRICKS");
            put(e, u, 9, -1, Math.abs(u) == 4 ? GOLD : e.trim);
            if (Math.abs(u) <= 2) put(e, u, 7, -1, Math.abs(u) == 2 ? LIGHT : e.trim);
        }
        for (int side : new int[] {-1, 1}) {
            for (int i = 1; i <= 5; i++) {
                put(e, side * 4, i + 1, -1, i == 5 ? LIGHT : e.wall);
                if (i == 2 || i == 4) put(e, side * 6, i, -2, e.trim);
            }
            if (e.id.equals("lowy")) {
                box(e, side * 5, side * 5, 1, 2, -3, -3, WHITE);
                box(e, side * 5 - 1, side * 5 + 1, 3, 3, -4, -2, "RED_MUSHROOM_BLOCK");
            }
        }
        // Three blocks of trigger depth so a sprint through either edge still registers.
        gates.add(new IslandPlan.Gate(e.id, e.bx(4, 4), Y + 1, e.bz(4, 2), e.bx(-4, 2), Y + 4, e.bz(-4, 4)));
        boolean closed = UnderConstruction.includes(e.id);
        if (closed) sites.add(new IslandPlan.Site(e.id, e.bx(0, 0) + .5, Y + 1, e.bz(0, 0) + .5, e.side ? -90f : 180f));
        else signs(e);
        switch (e.id) {
            case "lowy" -> fox(e);
            case "smecz" -> athlete(e);
            case "legendy" -> mage(e);
            default -> {
                owl(e);
                if (closed) OwlSite.build((u, h, d, block) -> put(e, u, h, d, block), e.side);
            }
        }
    }

    /** The name of the game over the entrance and the number of its players. */
    private void signs(Entry e) {
        labels.add(new IslandPlan.Label(
                e.bx(0, -3) + .5, Y + 7.6, e.bz(0, -3) + .5, e.title, 3.4f, "", e.side ? -90f : 180f));
        labels.add(new IslandPlan.Label(
                e.bx(0, -3) + .5,
                Y + 5.9,
                e.bz(0, -3) + .5,
                "<green>Grają: 0",
                1.3f,
                IslandPlan.COUNT_TAG_PREFIX + e.id,
                e.side ? -90f : 180f));
    }

    private void box(Entry e, int x1, int x2, int y1, int y2, int z1, int z2, String m) {
        for (int x = x1; x <= x2; x++) for (int y = y1; y <= y2; y++) for (int z = z1; z <= z2; z++) put(e, x, y, z, m);
    }

    private void fox(Entry e) {
        String fur = "ORANGE_CONCRETE";
        box(e, -4, 4, 10, 14, 1, 5, fur);
        box(e, -3, 3, 11, 12, 0, 1, "GREEN_CONCRETE");
        box(e, -4, 4, 13, 18, 0, 5, fur);
        box(e, -3, 3, 13, 14, -1, 0, WHITE);
        box(e, -1, 1, 14, 15, -2, -1, WHITE);
        put(e, 0, 15, -3, DARK);
        put(e, 0, 13, -2, "PINK_CONCRETE");
        for (int s : new int[] {-1, 1}) {
            box(e, s * 3 - 1, s * 3 + 1, 19, 20, 1, 3, fur);
            box(e, s * 3 - 1, s * 3 + 1, 21, 21, 1, 3, DARK);
            put(e, s * 3, 19, 0, "PINK_CONCRETE");
            box(e, s * 3, s * 3, 15, 16, -1, -1, DARK);
            put(e, s * 2, 16, -1, DARK);
            put(e, s * 4, 14, -1, WHITE);
            box(e, s * 3 - 1, s * 3 + 1, 10, 11, -1, 1, "BROWN_CONCRETE");
            put(e, s * 3, 10, -2, "BLACK_TERRACOTTA");
        }
        box(e, -5, 5, 17, 17, -2, 5, "GREEN_CONCRETE");
        box(e, -2, 2, 18, 19, -1, 4, "MOSS_BLOCK");
        put(e, 0, 18, -2, GOLD);
        box(e, -6, -5, 11, 15, 3, 5, fur);
        box(e, -6, -5, 16, 17, 3, 5, WHITE);
    }

    private void athlete(Entry e) {
        String blue = "BLUE_CONCRETE", skin = "ORANGE_TERRACOTTA";
        box(e, -3, 0, 12, 15, 1, 4, blue);
        box(e, -3, 0, 12, 12, 0, 0, "LIGHT_BLUE_CONCRETE");
        box(e, -5, -4, 13, 13, -1, 0, WHITE);
        box(e, 2, 3, 16, 16, 0, 0, WHITE);
        box(e, -3, 0, 11, 11, 1, 4, "BLACK_CONCRETE");
        box(e, -3, -2, 10, 10, 0, 3, WHITE);
        box(e, 0, 1, 10, 10, 2, 4, WHITE);
        box(e, -2, -1, 14, 14, 0, 0, WHITE);
        put(e, -1, 13, 0, WHITE);
        box(e, -3, 1, 16, 20, 0, 4, skin);
        box(e, -3, 1, 20, 21, 0, 4, "BROWN_CONCRETE");
        box(e, -3, 1, 19, 19, -1, 4, WHITE);
        put(e, -1, 19, -1, blue);
        for (int s : new int[] {-1, 1}) {
            put(e, -1 + s, 18, -1, DARK);
            put(e, -1 + s, 17, -1, WHITE);
            put(e, -1 + s * 2, 20, -1, "DARK_OAK_PLANKS");
        }
        put(e, -1, 16, -1, "RED_TERRACOTTA");
        box(e, -3, -3, 16, 18, 0, 0, "BROWN_CONCRETE");
        box(e, 1, 1, 17, 18, 0, 0, "BROWN_CONCRETE");
        box(e, -5, -4, 14, 15, 1, 3, blue);
        box(e, -6, -5, 12, 13, 0, 2, skin);
        box(e, 1, 2, 15, 16, 1, 3, blue);
        box(e, 2, 3, 16, 18, 1, 2, skin);
        box(e, 3, 4, 18, 19, 0, 2, skin);
        for (int x = -2; x <= 2; x++)
            for (int y = -2; y <= 2; y++)
                for (int z = -2; z <= 2; z++)
                    if (x * x + y * y + z * z <= 6)
                        put(e, 5 + x, 22 + y, 1 + z, y == x || x == 0 ? WHITE : x + y < 0 ? "YELLOW_CONCRETE" : blue);
    }

    private void mage(Entry e) {
        String purple = "PURPLE_CONCRETE", violet = "PURPUR_BLOCK";
        for (int h = 10; h <= 14; h++) {
            int r = h < 12 ? 4 : 3;
            box(e, -r, r, h, h, 0, 5, purple);
            for (int s : new int[] {-1, 1}) put(e, s * r, h, -1, violet);
            put(e, 0, h, -1, h == 13 ? LIGHT : GOLD);
        }
        box(e, -4, 3, 15, 20, 0, 5, purple);
        box(e, -3, 2, 15, 18, -1, 0, "WHITE_TERRACOTTA");
        box(e, -3, 2, 19, 19, -1, 0, "QUARTZ_BRICKS");
        for (int x : new int[] {-2, 1}) {
            put(e, x, 17, -2, DARK);
            put(e, x, 16, -2, "MAGENTA_CONCRETE");
            box(e, x * 2, x * 2, 13, 16, -1, 0, "SMOOTH_QUARTZ");
        }
        box(e, -3, 2, 21, 21, 0, 5, violet);
        box(e, -2, 1, 22, 22, 1, 4, purple);
        put(e, 0, 20, -1, GOLD);
        box(e, 3, 5, 13, 14, 1, 2, purple);
        box(e, 5, 5, 11, 17, 0, 0, GOLD);
        for (int i = -2; i <= 2; i++) {
            put(e, 5 + i, 19, 0, i == 0 ? LIGHT : "DIAMOND_BLOCK");
            put(e, 5, 19 + i, 0, LIGHT);
        }
    }

    private void owl(Entry e) {
        box(e, -3, 3, 10, 16, 0, 4, "DARK_OAK_WOOD");
        for (int s : new int[] {-1, 1}) {
            box(e, 2 * s - 1, 2 * s + 1, 13, 15, -1, 0, "YELLOW_CONCRETE");
            put(e, 2 * s, 14, -2, DARK);
            box(e, 3 * s, 3 * s, 16, 17, 0, 2, "WARPED_PLANKS");
            box(e, 4 * s, 4 * s, 11, 15, 1, 3, "WARPED_PLANKS");
            box(e, 5 * s, 5 * s, 13, 16, 1, 2, "DARK_PRISMARINE");
            put(e, s, 10, -1, GOLD);
        }
        put(e, 0, 13, -2, "ORANGE_CONCRETE");
    }
}
