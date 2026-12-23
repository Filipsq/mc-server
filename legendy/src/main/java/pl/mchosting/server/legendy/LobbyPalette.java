package pl.mchosting.server.legendy;

/**
 * Materials of the town inside the old Colosseum (Fiq 2026-12-21: "średniowieczny, lekko science fiction", fewer
 * colours): weathered stone, dark timber with plaster, a lot of green, and one glowing colour, turquoise. Only the
 * challenges glow violet. {@link LobbyTexture} blends {@link #STONE}, {@link #COBBLE} and
 * {@link #GRASS} with their neighbours, so builders just say what a surface is made of.
 */
final class LobbyPalette {
    // Masonry.
    static final String STONE = "stone_bricks";
    static final String COBBLE = "cobblestone";
    static final String TRIM = "polished_andesite";
    static final String PALE = "smooth_stone";
    static final String PALE_SLAB = "smooth_stone_slab";
    static final String STONE_SLAB = "stone_brick_slab";
    static final String STONE_WALL = "stone_brick_wall";
    static final String CARVED = "chiseled_stone_bricks";
    static final String SLATE = "deepslate_tiles";

    // Timber frames.
    static final String PLASTER = "mushroom_stem";
    static final String OAK = "dark_oak_planks";
    static final String POST = "stripped_dark_oak_log[axis=y]";
    static final String BEAM_X = "stripped_dark_oak_log[axis=x]";
    static final String BEAM_Z = "stripped_dark_oak_log[axis=z]";
    static final String OAK_FENCE = "dark_oak_fence";
    static final String OAK_SLAB = "dark_oak_slab";

    // Green.
    static final String LEAVES = "oak_leaves[persistent=true]";
    static final String AZALEA = "azalea_leaves[persistent=true]";
    static final String BLOOM = "flowering_azalea_leaves[persistent=true]";
    static final String CHERRY = "cherry_leaves[persistent=true]";
    static final String MOSS = "moss_block";
    static final String GRASS = "grass_block";

    // Metal and accents.
    static final String COPPER = "waxed_cut_copper";
    static final String GOLD = "gold_block";
    static final String CYAN_CARPET = "cyan_carpet";

    // Light: warm in the houses, turquoise in the machines and street lamps.
    static final String LANTERN = "lantern[hanging=false]";
    static final String HANGING = "lantern[hanging=true]";
    static final String SPIRIT = "soul_lantern[hanging=false]";
    static final String CHAIN = "iron_chain[axis=y]";
    static final String SHROOMLIGHT = "shroomlight";
    static final String SEA_LANTERN = "sea_lantern";
    static final String WARM_GLASS = "yellow_stained_glass";
    static final String CYAN_GLASS = "cyan_stained_glass";
    static final String VIOLET_GLASS = "purple_stained_glass";
    /** Colours of the ten lights round the rainbow egg, one after another round the ring. */
    static final String[] RAINBOW = {
        "red", "orange", "yellow", "lime", "green", "cyan", "light_blue", "blue", "purple", "magenta"
    };

    /** Roof covering: two close materials, as stairs and as full blocks. */
    record Roof(String stairsA, String stairsB, String fullA, String fullB) {
        String stairs(int x, int h, int z, String facing) {
            return LobbyPalette.stairs(mixed(x, h, z) ? stairsB : stairsA, facing, false);
        }

        String full(int x, int h, int z) {
            return mixed(x, h, z) ? fullB : fullA;
        }

        private static boolean mixed(int x, int h, int z) {
            return LobbyTexture.soft(x, h, z, 61, 3) + LobbyGround.noise(x + h, z - h, 62) * .3 > .76;
        }
    }

    static final Roof RUST = new Roof("brick", "granite", "bricks", "granite"),
            TEAL = new Roof("warped", "dark_prismarine", "warped_planks", "dark_prismarine"),
            VERDIGRIS =
                    new Roof(
                            "waxed_weathered_cut_copper",
                            "waxed_oxidized_cut_copper",
                            "waxed_weathered_cut_copper",
                            "waxed_oxidized_cut_copper"),
            PLUM = new Roof("crimson", "crimson", "crimson_planks", "purple_terracotta"),
            THATCH = new Roof("bamboo_mosaic", "oak", "bamboo_mosaic", "oak_planks");

    static String light(int level) {
        return "light[level=" + level + "]";
    }

    /** Stairs of {@code material} ("stone_brick", "dark_oak"...), climbing towards {@code facing}. */
    static String stairs(String material, String facing, boolean top) {
        return material + "_stairs[facing=" + facing + ",half=" + (top ? "top" : "bottom") + "]";
    }

    static String slab(String slab, boolean top) {
        return slab + "[type=" + (top ? "top" : "bottom") + "]";
    }

    static String banner(String facing) {
        return "cyan_wall_banner[facing=" + facing + "]";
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
