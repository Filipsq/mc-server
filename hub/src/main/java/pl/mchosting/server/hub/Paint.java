package pl.mchosting.server.hub;

import java.util.Set;

/**
 * The materials of the hub. A paint (a name that starts with {@code @}) is a mix of blocks, chosen
 * for every place at the end by {@link #finish}, so big walls and slopes are never one flat colour.
 * No paint uses blocks that fall.
 */
final class Paint {

    static final String STONE = "@stone";
    static final String DARK = "@dark";
    static final String BLACK = "@black";
    static final String COBBLE = "@cobble";
    static final String PATH = "@path";
    static final String TRAIL = "@trail";
    static final String GRASS = "@grass";
    static final String FOREST = "@forest";
    static final String DIRT = "@dirt";
    static final String ROCK = "@rock";
    static final String BARK = "@bark";
    static final String MURK = "@murk";
    static final String DEAD_BARK = "@deadbark";
    static final String OAK_LEAVES = "@oakleaves";
    static final String ELF_LEAVES = "@elfleaves";
    static final String FOX = "@fox";
    static final String FOX_DARK = "@foxdark";
    static final String CREAM = "@cream";
    static final String KNIGHT = "@knight";

    static final String PLASTER = "mushroom_stem[down=false,east=false,north=false,south=false,up=false,west=false]";
    static final String LANTERN = "lantern[hanging=false]";
    static final String HANGING_LANTERN = "lantern[hanging=true]";
    static final String CHAIN = "iron_chain[axis=y]";
    static final String GLOW = "shroomlight";
    static final String WINDOW = "yellow_stained_glass";

    private static final String BARREL = "barrel[facing=";

    /** Parts of block names that do not fill their whole block. */
    private static final Set<String> THIN = Set.of(
            "slab",
            "stairs",
            "carpet",
            "lantern",
            "fence",
            "_wall",
            "banner",
            "short_",
            "tall_",
            "fern",
            "chain",
            "door",
            "pot",
            "candle",
            "leaves",
            "bars",
            "azalea",
            "tulip",
            "daisy",
            "allium",
            "bluet",
            "lily",
            "cornflower",
            "glass",
            "bush",
            "rod",
            "cluster",
            "bud",
            "water",
            "scaffold",
            "mushroom",
            "vine",
            "petals",
            "wildflowers",
            "campfire",
            "anvil",
            "bell",
            "ladder",
            "amethyst_bud");

    private Paint() {}

    static String stairs(String material, Side facing, boolean upsideDown) {
        return material + "_stairs[facing=" + facing.id() + ",half=" + (upsideDown ? "top" : "bottom") + "]";
    }

    static String slab(String material) {
        return material + "_slab[type=bottom]";
    }

    static String log(String material, String axis) {
        return material + "[axis=" + axis + "]";
    }

    static String leaves(String tree) {
        return tree + "_leaves[persistent=true]";
    }

    static String barrel(String facing) {
        return BARREL + facing + ",open=false]";
    }

    static String banner(String colour, Side facing) {
        return colour + "_wall_banner[facing=" + facing.id() + "]";
    }

    /** True for blocks that fill their place, so things can lean on them. */
    static boolean solid(String block) {
        String name = BlockMap.name(block);
        if (name.equals(BlockMap.AIR)) {
            return false;
        }
        if (name.startsWith("@")
                || name.endsWith("mushroom_block")
                || name.equals("mushroom_stem")
                || name.equals("moss_block")) {
            return !name.endsWith("leaves");
        }
        return THIN.stream().noneMatch(name::contains);
    }

    /** Turns every paint into blocks. */
    static void finish(BlockMap map) {
        map.forEach((x, h, z, block) -> {
            if (block.startsWith("@")) {
                map.set(x, h, z, blend(block, x, h, z, map));
            }
        });
    }

    /** The first block whose limit is above {@code value}; the last one has no limit. */
    private static String pick(double value, Object... limitsAndBlocks) {
        for (int i = 0; i < limitsAndBlocks.length - 1; i += 2) {
            if (value < ((Number) limitsAndBlocks[i]).doubleValue()) {
                return (String) limitsAndBlocks[i + 1];
            }
        }
        return (String) limitsAndBlocks[limitsAndBlocks.length - 1];
    }

    private static String blend(String paint, int x, int h, int z, BlockMap map) {
        double grain = Noise.at(x * 3 + h * 5, z * 5 - h * 3, 17);
        double patch = Noise.soft(x, h, z, 11, 5);
        double wide = Noise.soft(x, h, z, 13, 9);
        return switch (paint) {
            case STONE -> {
                double damp = Math.max(0, 1 - h / 9.0);
                if (patch + damp * .16 > .7) {
                    yield grain < .75 ? "mossy_stone_bricks" : "mossy_cobblestone";
                }
                if (patch < .36) {
                    yield pick(grain, .5, "tuff_bricks", .8, "andesite", "stone_bricks");
                }
                yield pick(
                        grain,
                        .07,
                        "cracked_stone_bricks",
                        .17,
                        "tuff_bricks",
                        .27,
                        "andesite",
                        .33,
                        "cobblestone",
                        "stone_bricks");
            }
            case DARK ->
                pick(
                        grain + (patch - .5) * .8,
                        .15,
                        "cobbled_deepslate",
                        .5,
                        "deepslate_bricks",
                        .72,
                        "deepslate_tiles",
                        .85,
                        "cracked_deepslate_bricks",
                        "polished_deepslate");
            case BLACK ->
                pick(
                        grain,
                        .5,
                        "polished_blackstone_bricks",
                        .7,
                        "blackstone",
                        .82,
                        "cracked_polished_blackstone_bricks",
                        "polished_blackstone");
            case COBBLE ->
                wide > .62
                        ? "mossy_cobblestone"
                        : pick(grain, .2, "andesite", .32, "tuff", .42, "stone_bricks", "cobblestone");
            case PATH ->
                pick(
                        grain + (wide - .5) * .6,
                        .18,
                        "packed_mud",
                        .4,
                        "mud_bricks",
                        .6,
                        "stone_bricks",
                        .72,
                        "andesite",
                        .85,
                        "coarse_dirt",
                        "mossy_cobblestone");
            case TRAIL ->
                pick(
                        grain + (wide - .5) * .6,
                        .5,
                        "coarse_dirt",
                        .72,
                        "packed_mud",
                        .82,
                        "andesite",
                        .92,
                        "rooted_dirt",
                        "moss_block");
            case GRASS -> covered(map, x, h, z) ? "dirt" : wide > .66 ? "moss_block" : "grass_block";
            case FOREST ->
                covered(map, x, h, z)
                        ? "dirt"
                        : pick(
                                grain * .5 + wide * .6,
                                .28,
                                "podzol",
                                .42,
                                "moss_block",
                                .62,
                                "grass_block",
                                .7,
                                "moss_block",
                                "podzol");
            case DIRT -> pick(grain, .55, "dirt", .8, "coarse_dirt", "rooted_dirt");
            case ROCK -> {
                if (-h / 30.0 + (patch - .5) * .9 > .75) {
                    yield pick(grain, .5, "deepslate", .8, "cobbled_deepslate", "tuff");
                }
                if (wide > .66) {
                    yield pick(grain, .6, "mossy_cobblestone", .8, "moss_block", "cobblestone");
                }
                yield pick(grain, .5, "stone", .7, "andesite", .85, "cobblestone", "tuff");
            }
            case BARK -> {
                if (h < 4 + patch * 9 && wide > .6) {
                    yield "moss_block";
                }
                double groove = Noise.soft(x * 1.1, h * .14, z * 1.1, 23, 1.7);
                yield pick(groove, .42, log("dark_oak_wood", "y"), .6, log("spruce_wood", "y"), log("oak_wood", "y"));
            }
            case MURK ->
                pick(
                        grain * .55 + wide * .5,
                        .3,
                        log("dark_oak_wood", "y"),
                        .42,
                        "mossy_cobblestone",
                        .56,
                        "moss_block",
                        .66,
                        "podzol",
                        .74,
                        "pale_moss_block",
                        "moss_block");
            case DEAD_BARK ->
                pick(patch, .5, log("dark_oak_wood", "y"), .62, log("pale_oak_wood", "y"), log("dark_oak_wood", "y"));
            case OAK_LEAVES ->
                pick(grain + (wide - .5) * .5, .2, leaves("azalea"), .3, leaves("flowering_azalea"), leaves("oak"));
            case ELF_LEAVES ->
                pick(
                        grain * .4 + patch * .6,
                        .2,
                        leaves("azalea"),
                        .27,
                        leaves("flowering_azalea"),
                        .72,
                        leaves("oak"),
                        leaves("jungle"));
            case FOX -> pick(grain, .5, "orange_wool", .72, "orange_concrete", "orange_terracotta");
            case FOX_DARK -> pick(grain, .6, "orange_terracotta", "terracotta");
            case CREAM -> pick(grain, .7, "white_wool", "white_concrete");
            case KNIGHT ->
                pick(grain + (patch - .5) * .5, .55, "polished_andesite", .75, "stone", .9, "andesite", "smooth_stone");
            default -> throw new IllegalStateException("No such paint: " + paint);
        };
    }

    private static boolean covered(BlockMap map, int x, int h, int z) {
        return solid(map.get(x, h + 1, z));
    }

    /** Joins fences, walls and panes to what stands next to them. */
    static void connect(BlockMap map) {
        map.forEach((x, h, z, block) -> {
            String name = BlockMap.name(block);
            boolean fence = name.endsWith("_fence");
            boolean wall = name.endsWith("_wall");
            boolean pane = name.endsWith("_pane");
            if (!fence && !wall && !pane) {
                return;
            }
            StringBuilder joined = new StringBuilder(name).append('[');
            boolean covered = !map.isAir(x, h + 1, z);
            boolean[] on = new boolean[4];
            for (Side side : Side.values()) {
                String next = map.get(x + side.dx, h, z + side.dz);
                String nextName = BlockMap.name(next);
                boolean same = fence && nextName.endsWith("_fence")
                        || wall && nextName.endsWith("_wall")
                        || pane && (nextName.endsWith("_pane") || nextName.contains("glass"));
                boolean joins = same || solid(next);
                on[side.ordinal()] = joins;
                String how = wall ? joins ? covered ? "tall" : "low" : "none" : String.valueOf(joins);
                joined.append(side.id()).append('=').append(how).append(',');
            }
            if (wall) {
                boolean line = on[0] && on[2] && !on[1] && !on[3] || on[1] && on[3] && !on[0] && !on[2];
                String above = BlockMap.name(map.get(x, h + 1, z));
                joined.append("up=").append(!line || above.contains("lantern") || above.endsWith("_wall"));
            } else {
                joined.setLength(joined.length() - 1);
            }
            map.set(x, h, z, joined.append(']').toString());
        });
    }
}
