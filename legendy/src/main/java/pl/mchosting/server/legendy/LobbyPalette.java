package pl.mchosting.server.legendy;

/**
 * Materials of the Colosseum (Fiq's palette, 2026-12): mostly sandstone, quartz for columns and arches, tuff and
 * stone for foundations, dark oak for roofs, beams and shop fronts, a little green, cyan cloth and gold. Builders use
 * these names instead of spelling blocks, so one place decides what every part is made of.
 */
final class LobbyPalette {
    // Sandstone: the body of everything (about 60 %).
    static final String SMOOTH = "smooth_sandstone";
    static final String SANDSTONE = "sandstone";
    static final String CUT = "cut_sandstone";
    static final String CHISELED = "chiseled_sandstone";
    static final String SMOOTH_SLAB = "smooth_sandstone_slab";
    static final String CUT_SLAB = "cut_sandstone_slab";
    static final String SANDSTONE_WALL = "sandstone_wall";

    // Quartz: columns, arches, keystones, trims (about 15 %).
    static final String PILLAR = "quartz_pillar[axis=y]";
    static final String QUARTZ = "smooth_quartz";
    static final String QUARTZ_BRICKS = "quartz_bricks";
    static final String CHISELED_QUARTZ = "chiseled_quartz_block";
    static final String QUARTZ_SLAB = "smooth_quartz_slab";

    // Stone: foundations and the dark plinth (about 10 %).
    static final String TUFF = "tuff_bricks";
    static final String POLISHED_TUFF = "polished_tuff";
    static final String CHISELED_TUFF = "chiseled_tuff_bricks";
    static final String STONE_BRICKS = "stone_bricks";
    static final String ANDESITE = "andesite";
    static final String POLISHED_ANDESITE = "polished_andesite";

    // Dark oak: roofs, beams, brackets, counters (about 8 %).
    static final String OAK = "dark_oak_planks";
    static final String LOG = "stripped_dark_oak_log";
    static final String BEAM_X = "stripped_dark_oak_log[axis=x]";
    static final String BEAM_Z = "stripped_dark_oak_log[axis=z]";
    static final String OAK_FENCE = "dark_oak_fence";

    // Green.
    static final String AZALEA = "azalea_leaves[persistent=true]";
    static final String BLOOM = "flowering_azalea_leaves[persistent=true]";
    static final String MOSS = "moss_block";
    static final String GRASS = "grass_block";

    // Cyan cloth, copper and gold accents.
    static final String CYAN = "cyan_wool";
    static final String CYAN_CARPET = "cyan_carpet";
    static final String COPPER = "waxed_oxidized_cut_copper";
    static final String GOLD = "gold_block";

    // Light.
    static final String LANTERN = "lantern[hanging=false]";
    static final String HANGING = "lantern[hanging=true]";
    static final String CHAIN = "iron_chain[axis=y]";
    static final String SHROOMLIGHT = "shroomlight";
    static final String SEA_LANTERN = "sea_lantern";

    static String light(int level) {
        return "light[level=" + level + "]";
    }

    /** Stairs of {@code material} ("quartz", "smooth_sandstone", "dark_oak"...), climbing towards {@code facing}. */
    static String stairs(String material, String facing, boolean top) {
        return material + "_stairs[facing=" + facing + ",half=" + (top ? "top" : "bottom") + "]";
    }

    static String slab(String slab, boolean top) {
        return slab + "[type=" + (top ? "top" : "bottom") + "]";
    }

    static String banner(String facing) {
        return "cyan_wall_banner[facing=" + facing + "]";
    }

    static String trapdoor(String facing, boolean top, boolean open) {
        return "dark_oak_trapdoor[facing=" + facing + ",half=" + (top ? "top" : "bottom") + ",open=" + open + "]";
    }

    /** The cardinal direction nearest to the vector (dx, dz): "north" is -z, "east" is +x. */
    static String facing(double dx, double dz) {
        if (Math.abs(dx) >= Math.abs(dz)) return dx >= 0 ? "east" : "west";
        return dz >= 0 ? "south" : "north";
    }

    static String opposite(String facing) {
        return switch (facing) {
            case "north" -> "south";
            case "south" -> "north";
            case "east" -> "west";
            default -> "east";
        };
    }

    /** Unit step of a cardinal direction: {x, z}. */
    static int[] step(String facing) {
        return switch (facing) {
            case "north" -> new int[] {0, -1};
            case "south" -> new int[] {0, 1};
            case "east" -> new int[] {1, 0};
            default -> new int[] {-1, 0};
        };
    }

    private LobbyPalette() {}
}
