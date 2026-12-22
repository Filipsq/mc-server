package pl.mchosting.server.legendy;

/**
 * What the rooms of one region are made of. Every row lists the most common block first.
 *
 * @param floor the ground, in patches; the last one is rare
 * @param path the worn way from the entrance through the middle of the room
 * @param rock the cliffs, from the bottom layers up
 * @param crust what covers the cliffs
 * @param burrow the loose ground enemies dig themselves out of, middle and rim
 * @param frame the beams around the mouth of a cave
 * @param lamp the light in caves and on pillars
 * @param plants small plants of the ground and the cliff tops; players and enemies walk through them
 * @param steep height of the first step of the cliffs, @param tall height they climb to
 */
record WildTheme(
        String[] floor,
        String[] path,
        String[] rock,
        String[] crust,
        String[] burrow,
        String frame,
        String lamp,
        String[] plants,
        int steep,
        int tall) {
    private static String[] of(String... blocks) {
        return blocks;
    }

    static final WildTheme[] ALL = {
        // Zielona Dolina: forest clearing.
        new WildTheme(
                of("grass_block", "grass_block", "moss_block", "podzol"),
                of("coarse_dirt", "gravel", "packed_mud"),
                of("stone", "andesite", "mossy_cobblestone", "stone"),
                of("grass_block", "grass_block", "moss_block"),
                of("rooted_dirt", "coarse_dirt"),
                "oak_log",
                "shroomlight",
                of("short_grass", "short_grass", "fern", "dandelion", "cornflower", "oxeye_daisy"),
                4,
                13),
        // Pustynia: sandstone canyon.
        new WildTheme(
                of("sand", "sand", "smooth_sandstone", "red_sand"),
                of("cut_sandstone", "smooth_sandstone", "sandstone"),
                of("red_sandstone", "sandstone", "smooth_sandstone", "sandstone", "terracotta", "sandstone"),
                of("sand", "sand", "sandstone"),
                of("packed_mud", "red_sand"),
                "chiseled_sandstone",
                "ochre_froglight[axis=y]",
                of("dead_bush", "short_dry_grass", "short_dry_grass", "tall_dry_grass"),
                5,
                12),
        // Fiordy: snow and ice.
        new WildTheme(
                of("snow_block", "snow_block", "packed_ice", "calcite"),
                of("gravel", "stone", "andesite"),
                of("stone", "packed_ice", "snow_block", "packed_ice", "blue_ice"),
                of("snow_block"),
                of("blue_ice", "packed_ice"),
                "spruce_log",
                "sea_lantern",
                of(),
                4,
                16),
        // Rafa: the dry sea floor.
        new WildTheme(
                of("sand", "sand", "prismarine", "gravel"),
                of("prismarine_bricks", "dark_prismarine", "prismarine"),
                of("dark_prismarine", "prismarine", "cyan_terracotta", "prismarine"),
                of("prismarine", "sand", "moss_block"),
                of("wet_sponge", "sand"),
                "dark_prismarine",
                "sea_lantern",
                of(),
                4,
                12),
        // Grzybnia.
        new WildTheme(
                of("mycelium", "mycelium", "podzol", "moss_block"),
                of("packed_mud", "mud_bricks", "coarse_dirt"),
                of("tuff", "mud_bricks", "muddy_mangrove_roots", "tuff"),
                of("mycelium", "mycelium", "moss_block"),
                of("mud", "muddy_mangrove_roots"),
                "mushroom_stem",
                "shroomlight",
                of("red_mushroom", "brown_mushroom", "brown_mushroom", "fern"),
                3,
                11),
        // Kuźnia wulkanu.
        new WildTheme(
                of("smooth_basalt", "blackstone", "netherrack", "gravel"),
                of("polished_blackstone_bricks", "cracked_polished_blackstone_bricks", "polished_blackstone"),
                of("basalt", "blackstone", "smooth_basalt", "magma_block", "tuff", "basalt"),
                of("blackstone", "smooth_basalt", "netherrack"),
                of("netherrack", "smooth_basalt"),
                "polished_basalt",
                "shroomlight",
                of("crimson_roots", "crimson_fungus"),
                5,
                17),
        // Bambusowy gaj.
        new WildTheme(
                of("moss_block", "grass_block", "moss_block", "podzol"),
                of("stone_bricks", "mossy_stone_bricks", "polished_andesite"),
                of("stone", "mossy_cobblestone", "tuff", "stone"),
                of("moss_block", "grass_block"),
                of("coarse_dirt", "rooted_dirt"),
                "stripped_mangrove_log",
                "pearlescent_froglight[axis=y]",
                of("short_grass", "fern", "azure_bluet", "pink_tulip", "short_grass"),
                4,
                13),
        // Geody.
        new WildTheme(
                of("calcite", "calcite", "tuff", "smooth_basalt"),
                of("polished_deepslate", "deepslate_tiles", "polished_tuff"),
                of("deepslate[axis=y]", "smooth_basalt", "calcite", "amethyst_block", "deepslate[axis=y]"),
                of("smooth_basalt", "calcite", "tuff"),
                of("amethyst_block", "smooth_basalt"),
                "amethyst_block",
                "sea_lantern",
                of("amethyst_cluster[facing=up]", "large_amethyst_bud[facing=up]", "medium_amethyst_bud[facing=up]"),
                5,
                17),
        // Podniebna świątynia.
        new WildTheme(
                of("smooth_quartz", "white_concrete", "light_gray_concrete", "waxed_oxidized_cut_copper"),
                of("quartz_bricks", "waxed_oxidized_cut_copper", "chiseled_quartz_block"),
                of("white_wool", "light_gray_wool", "white_concrete", "white_wool"),
                of("white_wool", "snow_block"),
                of("light_blue_wool", "white_wool"),
                "quartz_pillar",
                "sea_lantern",
                of(),
                3,
                10),
        // Otchłań.
        new WildTheme(
                of("end_stone", "end_stone", "end_stone_bricks", "obsidian"),
                of("purpur_block", "purpur_pillar", "end_stone_bricks"),
                of("obsidian", "end_stone", "crying_obsidian", "end_stone", "black_concrete"),
                of("end_stone", "end_stone", "obsidian"),
                of("crying_obsidian", "obsidian"),
                "purpur_pillar",
                "crying_obsidian",
                of("end_rod[facing=up]"),
                4,
                15)
    };

    static WildTheme of(int region) {
        return ALL[region];
    }

    /** Picks one of the blocks: {@code share} from 0 to 1, the first block gets the largest part. */
    static String pick(String[] blocks, double share) {
        return blocks[Math.clamp((int) (share * share * blocks.length * .999 + share * .001), 0, blocks.length - 1)];
    }
}
