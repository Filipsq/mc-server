package pl.mchosting.server.lowisko;

import java.util.Arrays;

/**
 * What lies around a {@link Spot}, column by column, as somebody would note it who draws a map of it: from the sky, or,
 * where there is a roof over the spot, from just under that roof. It asks for thousands of blocks, so not on the main
 * thread.
 */
final class Survey {

    /** Blocks of one side of the square a treasure map shows. */
    static final int SIDE = 64;

    /** So far over the feet of whoever digs the picture is cut where there is a roof. */
    private static final int CUT = 5;

    /** Nothing on the islands is taller, counted from the water. */
    private static final int SKY = 75;

    enum Land {
        WATER,
        LAVA,
        SAND,
        GRASS,
        SNOW,
        ICE,
        ROCK,
        DARK,
        RUIN,
        CORAL,
        DECK,
        ROOF,
        /** Rock that was cut through: the side of a cave. */
        WALL
    }

    enum Tree {
        ROUND,
        FIR,
        PALM
    }

    /** The north-west corner of the square. */
    final int left;

    final int top;

    private final Sea sea;
    private final Land[] lands = new Land[SIDE * SIDE];
    private final int[] heights = new int[SIDE * SIDE];
    private final Tree[] trees = new Tree[SIDE * SIDE];

    Survey(Sea sea, Spot spot) {
        this.sea = sea;
        this.left = spot.left();
        this.top = spot.top();
        boolean roof = roofed(sea, spot);
        for (int row = 0; row < SIDE; row++) {
            for (int column = 0; column < SIDE; column++) {
                look(row * SIDE + column, left + column, top + row, roof ? spot.y() + CUT : Sea.LEVEL + SKY, roof);
            }
        }
    }

    /** Whether something is over the head of whoever stands there. */
    static boolean roofed(Sea sea, Spot spot) {
        for (int y = spot.y() + CUT; y < Sea.LEVEL + SKY; y++) {
            String block = sea.at(spot.x(), y, spot.z());
            if (!open(block) && !leaves(block)) {
                return true;
            }
        }
        return false;
    }

    private void look(int place, int x, int z, int from, boolean cut) {
        Sea.Ground ground = Sea.ground(x, z);
        if (cut && shape(block(ground, x, from, z)) != null) {
            lands[place] = Land.WALL;
            heights[place] = from;
            return;
        }
        for (int y = from; ; y--) {
            String block = block(ground, x, y, z);
            if (leaves(block)) {
                trees[place] = block.contains("spruce") ? Tree.FIR : block.contains("jungle") ? Tree.PALM : Tree.ROUND;
                continue;
            }
            // The stem of a tree belongs to the tree.
            Land land = trees[place] != null && block.contains("_log") ? null : shape(block);
            if (land != null) {
                boolean hangs = land == Land.DECK && y > Sea.LEVEL + 4 && open(block(ground, x, y - 2, z));
                lands[place] = hangs ? Land.ROOF : land;
                heights[place] = Math.max(y, Sea.LEVEL);
                return;
            }
        }
    }

    private String block(Sea.Ground ground, int x, int y, int z) {
        String drawn = sea.drawn(x, y, z);
        if (drawn != null) {
            return drawn;
        }
        return y > ground.top() ? y > Sea.LEVEL ? "air" : "water" : ground.at(x, y, z);
    }

    private static boolean leaves(String block) {
        return block.contains("leaves") || block.contains("bamboo_block");
    }

    /** Air, or something so thin that nobody would draw it. */
    private static boolean open(String block) {
        return shape(block) == null && !leaves(block);
    }

    /** What a block is on a map; null for what is not drawn. */
    private static Land shape(String block) {
        String name = Joins.id(block);
        if (has(
                name,
                "air",
                "lantern",
                "torch",
                "chain",
                "fence",
                "ladder",
                "flower",
                "tulip",
                "daisy",
                "poppy",
                "allium",
                "short_grass",
                "fern",
                "bush",
                "roots",
                "leaves",
                "cobweb",
                "carpet",
                "_bars",
                "_pane",
                "rod")) {
            return null;
        }
        if (has(name, "water", "kelp", "seagrass", "bubble_column", "pickle", "coral")) {
            return name.endsWith("coral_block") ? Land.CORAL : Land.WATER;
        }
        if (has(name, "lava", "magma")) {
            return Land.LAVA;
        }
        if (has(name, "snow", "calcite")) {
            return Land.SNOW;
        }
        if (name.endsWith("ice")) {
            return Land.ICE;
        }
        if (has(name, "prismarine", "copper", "sculk", "gold", "mossy_stone_bricks", "quartz")) {
            return Land.RUIN;
        }
        if (has(name, "basalt", "blackstone", "deepslate", "obsidian", "tuff", "black_concrete", "gray_concrete")) {
            return Land.DARK;
        }
        if (name.equals("grass_block") || has(name, "moss_block", "dirt", "podzol")) {
            return Land.GRASS;
        }
        if (has(name, "sand", "gravel", "bone")) {
            return Land.SAND;
        }
        if (has(name, "stone", "andesite", "diorite", "granite")) {
            return Land.ROCK;
        }
        return Land.DECK;
    }

    private static boolean has(String name, String... parts) {
        return Arrays.stream(parts).anyMatch(name::contains);
    }

    private static int place(int column, int row) {
        return Math.clamp(row, 0, SIDE - 1) * SIDE + Math.clamp(column, 0, SIDE - 1);
    }

    /** What is there; beyond the edge it goes on like at the edge. */
    Land land(int column, int row) {
        return lands[place(column, row)];
    }

    int height(int column, int row) {
        return heights[place(column, row)];
    }

    /** The crown over a place, or null. */
    Tree tree(int column, int row) {
        return trees[place(column, row)];
    }
}
