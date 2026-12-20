package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LobbyCanvas.name;

/**
 * Last pass over the finished lobby: a chunk generator places blocks without updating their neighbours, so walls,
 * fences and bars would stand as lonely posts and stairs would never turn their corners. This pass gives them the
 * connections and shapes the game itself would give them.
 */
final class LobbyConnect {
    private static final String[] SIDES = {"north", "east", "south", "west"};
    private static final int[][] STEP = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};

    static void build(LobbyCanvas c) {
        int s = LobbyCanvas.SIZE;
        for (int x = -s; x <= s; x++)
            for (int z = -s; z <= s; z++)
                for (int h = LobbyCanvas.LOW; h <= LobbyCanvas.HIGH; h++) {
                    String state = c.get(x, h, z);
                    if (state.equals(LobbyCanvas.AIR)) continue;
                    String n = name(state);
                    if (wall(n)) c.set(x, h, z, wall(c, x, h, z, n, state));
                    else if (fence(n) || bars(n)) c.set(x, h, z, pane(c, x, h, z, n, state));
                    else if (n.endsWith("_stairs")) c.set(x, h, z, stairs(c, x, h, z, state));
                }
    }

    static boolean wall(String n) {
        return n.endsWith("_wall") && !n.endsWith("_wall_banner");
    }

    static boolean fence(String n) {
        return n.endsWith("_fence");
    }

    static boolean bars(String n) {
        return n.endsWith("_bars") || n.endsWith("_pane");
    }

    /** A full, solid cube that walls, fences and bars lean on. */
    static boolean solid(String state) {
        return full(name(state));
    }

    private static final String[] PARTIAL = {
        "stairs",
        "slab",
        "_wall",
        "fence",
        "bars",
        "pane",
        "lantern",
        "chain",
        "banner",
        "carpet",
        "trapdoor",
        "door",
        "torch",
        "candle",
        "flower",
        "potted",
        "campfire",
        "lectern",
        "anvil",
        "grindstone",
        "water",
        "grass",
        "fern",
        "bush",
        "lily",
        "rose",
        "tulip",
        "daisy",
        "bluet",
        "allium",
        "orchid",
        "lilac",
        "peony",
        "dandelion",
        "poppy",
        "cornflower",
        "sapling",
        "head",
        "skull",
        "end_rod",
        "cauldron",
        "bell",
        "chest",
        "shelf",
        "pot",
        "button",
        "pressure_plate",
        "sign",
        "rail",
        "ladder",
        "vine",
        "air",
        "cake",
        "bed",
        "brewing",
        "enchanting",
        "stonecutter",
        "pickle",
        "dripleaf",
        "azalea[",
        "leaf_litter",
        "petals",
        "hanging_roots",
        "glow_lichen",
        "moss_carpet",
        "snow"
    };

    private static final java.util.Set<String> CUBES =
            java.util.Set.of("grass_block", "sea_lantern", "jack_o_lantern", "bedrock", "moss_block", "snow_block");

    static boolean full(String n) {
        if (CUBES.contains(n)) return true;
        if (n.equals("azalea") || n.equals("flowering_azalea") || n.equals("light")) return false;
        if (n.endsWith("_leaves")) return true;
        for (String part : PARTIAL) if (n.contains(part)) return false;
        return true;
    }

    private static String wall(LobbyCanvas c, int x, int h, int z, String n, String state) {
        String above = c.get(x, h + 1, z);
        boolean[] link = new boolean[4];
        StringBuilder out = new StringBuilder(n).append('[');
        int count = 0;
        for (int i = 0; i < 4; i++) {
            String next = c.get(x + STEP[i][0], h, z + STEP[i][1]);
            String m = name(next);
            link[i] = wall(m) || bars(m) || m.endsWith("_fence_gate") || solid(next);
            if (link[i]) count++;
        }
        boolean straight = count == 2 && (link[0] && link[2] || link[1] && link[3]);
        boolean post = !straight || !name(above).equals("air") && !wall(name(above));
        if (wall(name(above))) post = post || !straight;
        for (int i = 0; i < 4; i++) {
            String side = !link[i] ? "none" : solid(above) || wall(name(above)) ? "tall" : "low";
            out.append(SIDES[i]).append('=').append(side).append(',');
        }
        out.append("up=").append(post).append(",waterlogged=false]");
        return out.toString();
    }

    private static String pane(LobbyCanvas c, int x, int h, int z, String n, String state) {
        StringBuilder out = new StringBuilder(n).append('[');
        for (int i = 0; i < 4; i++) {
            String next = c.get(x + STEP[i][0], h, z + STEP[i][1]);
            String m = name(next);
            boolean link = fence(n)
                    ? fence(m) && !m.startsWith("nether_brick") || m.endsWith("_fence_gate") || solid(next)
                    : bars(m) || wall(m) || solid(next);
            out.append(SIDES[i]).append('=').append(link).append(',');
        }
        out.append("waterlogged=false]");
        return out.toString();
    }

    /** Vanilla stair shapes: a stair turns an outer corner towards a crossing stair in front, an inner one behind. */
    private static String stairs(LobbyCanvas c, int x, int h, int z, String state) {
        String facing = property(state, "facing"), half = property(state, "half");
        if (facing == null) return state;
        if (half == null) half = "bottom";
        String shape = "straight";
        int[] f = LobbyPalette.step(facing);
        String front = c.get(x + f[0], h, z + f[1]);
        String back = c.get(x - f[0], h, z - f[1]);
        String ff = stairFacing(front, half), bf = stairFacing(back, half);
        if (ff != null && perpendicular(ff, facing) && canTake(c, x, h, z, facing, half, LobbyPalette.opposite(ff)))
            shape = ff.equals(counterClockwise(facing)) ? "outer_left" : "outer_right";
        else if (bf != null && perpendicular(bf, facing) && canTake(c, x, h, z, facing, half, bf))
            shape = bf.equals(counterClockwise(facing)) ? "inner_left" : "inner_right";
        return name(state) + "[facing=" + facing + ",half=" + half + ",shape=" + shape + ",waterlogged=false]";
    }

    private static boolean canTake(LobbyCanvas c, int x, int h, int z, String facing, String half, String dir) {
        int[] d = LobbyPalette.step(dir);
        String next = c.get(x + d[0], h, z + d[1]);
        String nf = stairFacing(next, half);
        return nf == null || !nf.equals(facing);
    }

    private static String stairFacing(String state, String half) {
        if (!name(state).endsWith("_stairs")) return null;
        String h = property(state, "half");
        return (h == null ? "bottom" : h).equals(half) ? property(state, "facing") : null;
    }

    private static boolean perpendicular(String a, String b) {
        boolean ax = a.equals("east") || a.equals("west"), bx = b.equals("east") || b.equals("west");
        return ax != bx;
    }

    static String counterClockwise(String facing) {
        return switch (facing) {
            case "north" -> "west";
            case "west" -> "south";
            case "south" -> "east";
            default -> "north";
        };
    }

    /** Value of a block-state property, or null. */
    static String property(String state, String key) {
        int at = state.indexOf("[");
        if (at < 0) return null;
        for (String pair : state.substring(at + 1, state.length() - 1).split(",")) {
            int eq = pair.indexOf('=');
            if (eq > 0 && pair.substring(0, eq).equals(key)) return pair.substring(eq + 1);
        }
        return null;
    }

    private LobbyConnect() {}
}
