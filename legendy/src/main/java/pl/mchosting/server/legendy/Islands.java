package pl.mchosting.server.legendy;

import java.util.Random;
import org.bukkit.Material;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

final class Islands extends ChunkGenerator {
    static final Material[] FLOOR = {
        Material.MOSS_BLOCK,
        Material.SMOOTH_SANDSTONE,
        Material.SNOW_BLOCK,
        Material.PRISMARINE,
        Material.MYCELIUM,
        Material.POLISHED_BLACKSTONE,
        Material.BAMBOO_PLANKS,
        Material.CALCITE,
        Material.QUARTZ_BLOCK,
        Material.END_STONE_BRICKS
    };
    static final Material[] TRIM = {
        Material.OAK_LOG,
        Material.CUT_RED_SANDSTONE,
        Material.BLUE_ICE,
        Material.DARK_PRISMARINE,
        Material.RED_MUSHROOM_BLOCK,
        Material.MAGMA_BLOCK,
        Material.GREEN_TERRACOTTA,
        Material.AMETHYST_BLOCK,
        Material.WAXED_OXIDIZED_COPPER,
        Material.PURPUR_BLOCK
    };
    private static final Material[] BAND = {
        Material.EMERALD_BLOCK,
        Material.GOLD_BLOCK,
        Material.DIAMOND_BLOCK,
        Material.LAPIS_BLOCK,
        Material.REDSTONE_BLOCK,
        Material.COPPER_BLOCK,
        Material.HONEYCOMB_BLOCK,
        Material.AMETHYST_BLOCK,
        Material.IRON_BLOCK,
        Material.CRYING_OBSIDIAN
    };

    @Override
    public void generateNoise(WorldInfo info, Random random, int cx, int cz, ChunkData data) {
        if (cz <= -30) {
            for (int j = 0; j < 16; j++) {
                int z = cz * 16 + j, room = Route.index(z), mapped = Vault.level(z);
                for (int i = 0; i < 16; i++) {
                    int x = Colosseum.localX(cx * 16 + i);
                    Lobby.Column out = into(data, i, j);
                    if (mapped >= 0) Vault.column(mapped, x, z, out);
                    else if (room >= 0 && room < 500)
                        Wilds.room(room / 10, Wilds.Shape.ROUND, room % 3)
                                .column(x, z - Route.z(room / 10, room % 10 + 1), out);
                }
            }
            return;
        }
        int area = cz >= -8 && cz < 8 ? 0 : Math.floorDiv(cz + 4, 8) - 1;
        if (area < 0 || area > 50) return;
        for (int i = 0; i < 16; i++)
            for (int j = 0; j < 16; j++) {
                int x = Colosseum.localX(cx * 16 + i);
                int z = cz * 16 + j;
                if (area == 0) Lobby.column(x, z, into(data, i, j));
                else arena(data, i, j, x, z - (area + 1) * 128, area - 1);
            }
    }

    /** Block data by block-state string; generation threads share it. */
    private static final java.util.Map<String, org.bukkit.block.data.BlockData> STATES =
            new java.util.concurrent.ConcurrentHashMap<>();

    /** The block a state string means, like {@code oak_log[axis=y]}. */
    static org.bukkit.block.data.BlockData state(String block) {
        return STATES.computeIfAbsent(block, state -> org.bukkit.Bukkit.createBlockData("minecraft:" + state));
    }

    /** Puts block-state strings into one column of a chunk. */
    private static Lobby.Column into(ChunkData data, int i, int j) {
        return (y, block) -> data.setBlock(i, y, j, state(block));
    }

    private void arena(ChunkData data, int i, int j, int x, int z, int level) {
        int region = level / 5;
        int d = x * x + z * z;
        if (d > 144) {
            if (d <= 625) scenery(data, i, j, x, z, region, level);
            return;
        }
        Material trim = TRIM[region];
        data.setRegion(i, 60 + d / 40, j, i + 1, 64, j + 1, Material.STONE);
        boolean line = switch (level % 5) {
            case 0 -> Math.abs(x) == 5;
            case 1 -> Math.abs(z) == 5;
            case 2 -> Math.abs(x) == Math.abs(z);
            case 3 -> d >= 46 && d <= 58;
            default -> Math.abs(x) + Math.abs(z) == 8;
        };
        data.setBlock(i, 64, j, d > 110 || line ? trim : FLOOR[region]);
        if (d > 120) data.setBlock(i, 65, j, trim);
        int u = Math.abs(x), v = Math.abs(z);
        if ((u == 7 && v == 7) || (u == 9 && v == level % 5 + 1) || (level % 5 == 2 && u == 5 && v == 3)) {
            int top = 69 + level % 5;
            data.setRegion(i, 65, j, i + 1, top, j + 1, trim);
            data.setBlock(i, top, j, Material.SEA_LANTERN);
            data.setBlock(i, top + 1, j, BAND[region]);
        }
    }

    // Build scenery outside the playable circle, using absolute arena offsets across chunk seams.
    private void scenery(ChunkData data, int i, int j, int x, int z, int region, int level) {
        int u = Math.abs(x), v = Math.abs(z);
        int dx = Math.abs(u - 14), dz = Math.abs(v - 11);
        int radius = Math.max(dx, dz);
        int top = 73 + level % 5 + (x < 0 ? 2 : 0) + (z > 0 ? 1 : 0);
        if (radius <= 4) {
            data.setRegion(i, 56 + radius, j, i + 1, 63, j + 1, TRIM[region]);
            data.setBlock(i, 63, j, FLOOR[region]);
            switch (region) {
                case 0, 4 -> {
                    if (radius <= 1)
                        data.setRegion(
                                i, 64, j, i + 1, top, j + 1, region == 0 ? Material.OAK_LOG : Material.MUSHROOM_STEM);
                    Material crown = region == 0 ? Material.MOSS_BLOCK : Material.RED_MUSHROOM_BLOCK;
                    data.setRegion(i, top - 1, j, i + 1, top + 1 + (4 - radius) / (region == 0 ? 1 : 3), j + 1, crown);
                    if (radius == 3 && (u + v) % 2 == 0) data.setBlock(i, top - 2, j, Material.SHROOMLIGHT);
                }
                case 1 -> {
                    data.setRegion(i, 64, j, i + 1, top - 2 * radius, j + 1, Material.CUT_SANDSTONE);
                    if (radius == 0) data.setBlock(i, top, j, Material.GOLD_BLOCK);
                }
                case 2, 7 -> {
                    int height = top - 2 * radius;
                    data.setRegion(
                            i,
                            64,
                            j,
                            i + 1,
                            height,
                            j + 1,
                            region == 2 ? Material.PACKED_ICE : Material.AMETHYST_BLOCK);
                    data.setBlock(
                            i,
                            height,
                            j,
                            radius == 0 ? Material.SEA_LANTERN : region == 2 ? Material.BLUE_ICE : Material.CALCITE);
                }
                case 3 -> {
                    if (radius == 0 || dx == 3 && dz == 0 || dz == 3 && dx == 0) {
                        data.setRegion(i, 64, j, i + 1, top - radius, j + 1, Material.PRISMARINE);
                        data.setBlock(i, top - radius, j, Material.SEA_LANTERN);
                    }
                    if (radius <= 3 && (dx == 0 || dz == 0)) data.setBlock(i, 67, j, Material.DARK_PRISMARINE);
                }
                case 5 -> {
                    int height = top - 2 * radius;
                    data.setRegion(i, 64, j, i + 1, height, j + 1, Material.BASALT);
                    data.setBlock(i, height, j, radius <= 1 || dx == 0 ? Material.MAGMA_BLOCK : Material.BLACKSTONE);
                }
                case 6 -> {
                    if (dx % 2 == 0 && dz % 2 == 0) {
                        int height = top - (u + v) % 5;
                        data.setRegion(i, 64, j, i + 1, height, j + 1, Material.BAMBOO_BLOCK);
                        data.setBlock(i, height, j, Material.MOSS_BLOCK);
                    }
                }
                case 8 -> {
                    data.setRegion(i, top - radius / 3, j, i + 1, top + 2 - radius / 2, j + 1, Material.WHITE_WOOL);
                    if (radius == 0) data.setRegion(i, 65, j, i + 1, top, j + 1, Material.SEA_LANTERN);
                }
                case 9 -> {
                    if (radius <= 1) data.setRegion(i, 64, j, i + 1, top, j + 1, Material.OBSIDIAN);
                    if (radius == 0) data.setBlock(i, top + 2, j, Material.SEA_LANTERN);
                    if (radius == 3) data.setBlock(i, top + 1, j, Material.PURPUR_BLOCK);
                }
                default -> throw new IllegalArgumentException("Invalid region");
            }
        }
    }
}
