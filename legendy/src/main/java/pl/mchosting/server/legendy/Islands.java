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
                if (mapped >= 0) {
                    for (int i = 0; i < 16; i++)
                        vault(data, i, j, Colosseum.localX(cx * 16 + i), Vault.row(mapped, z), mapped / 5);
                    continue;
                }
                if (room < 0 || room >= 500) continue;
                for (int i = 0; i < 16; i++) {
                    int x = Colosseum.localX(cx * 16 + i);
                    if (Math.abs(x) <= 23)
                        hall(data, i, j, x, z - Route.z(room / 10, room % 10 + 1), room / 10, room % 10 + 1);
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
                if (area == 0) lobby(data, i, j, x, z);
                else arena(data, i, j, x, z - (area + 1) * 128, area - 1);
            }
    }

    /** One column of a mapped dungeon: halls, arenas, galleries and their shut doors. */
    private void vault(ChunkData data, int i, int j, int x, int row, int region) {
        Vault.Cell cell = Vault.cell(x, row);
        if (cell == Vault.Cell.NONE) return;
        Material rock = region == 0 ? Material.MOSSY_STONE_BRICKS : TRIM[region];
        data.setRegion(i, 60, j, i + 1, 64, j + 1, Material.STONE);
        switch (cell) {
            case WALL -> {
                data.setRegion(i, 64, j, i + 1, 70, j + 1, rock);
                data.setBlock(i, 70, j, Math.floorMod(x + row, 6) == 0 ? Material.SEA_LANTERN : BAND[region]);
            }
            case DOOR -> {
                var bars = (org.bukkit.block.data.MultipleFacing) Material.IRON_BARS.createBlockData();
                bars.setFace(org.bukkit.block.BlockFace.EAST, true);
                bars.setFace(org.bukkit.block.BlockFace.WEST, true);
                data.setBlock(i, 64, j, BAND[region]);
                for (int y = 65; y <= 68; y++) data.setBlock(i, y, j, bars);
                data.setBlock(i, 69, j, rock);
                data.setBlock(i, 70, j, BAND[region]);
            }
            case PATH -> {
                boolean middle = (row - Vault.ENTRY) % Vault.PITCH == Vault.GALLERY / 2;
                data.setBlock(
                        i,
                        64,
                        j,
                        !middle
                                ? Material.POLISHED_ANDESITE
                                : Math.floorMod(x, 8) == 0 ? Material.SEA_LANTERN : Material.SMOOTH_QUARTZ);
            }
            case NEST -> data.setBlock(i, 64, j, Material.CRYING_OBSIDIAN);
            case RIM -> data.setBlock(i, 64, j, Material.OBSIDIAN);
            case PILLAR -> {
                data.setRegion(i, 64, j, i + 1, 69, j + 1, rock);
                data.setBlock(i, 69, j, Material.SEA_LANTERN);
            }
            default ->
                data.setBlock(
                        i,
                        64,
                        j,
                        Math.floorMod(x, 7) == 0 && Math.floorMod(row, 7) == 0
                                ? Material.SEA_LANTERN
                                : Math.floorMod(x + row, 9) == 0 ? TRIM[region] : FLOOR[region]);
        }
    }

    /** Block data by block-state string; generation threads share it. */
    private static final java.util.Map<String, org.bukkit.block.data.BlockData> STATES =
            new java.util.concurrent.ConcurrentHashMap<>();

    private void lobby(ChunkData data, int i, int j, int x, int z) {
        Lobby.column(
                x,
                z,
                (y, block) -> data.setBlock(
                        i,
                        y,
                        j,
                        STATES.computeIfAbsent(
                                block, state -> org.bukkit.Bukkit.createBlockData("minecraft:" + state))));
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

    private void hall(ChunkData data, int i, int j, int x, int z, int level, int wave) {
        int region = level / 5, u = Math.abs(x), v = Math.abs(z), r = x * x + z * z;
        Material trim = TRIM[region], rock = region == 0 ? Material.MOSSY_STONE_BRICKS : trim;
        if (r <= 144) {
            data.setRegion(i, 60, j, i + 1, 64, j + 1, Material.STONE);
            boolean stripe = switch (wave) {
                case 1, 7 -> u == 3;
                case 2, 8 -> (u + v) % 6 == 0;
                case 3, 6, 9 -> Math.max(u, v) == wave;
                case 4 -> u == v;
                case 5 -> r >= 22 && r <= 30;
                default -> r >= 60 && r <= 76 || u == 0 || v == 0;
            };
            data.setBlock(i, 64, j, u <= 1 && z < -6 ? BAND[region] : stripe ? trim : FLOOR[region]);
            if (r >= 121) data.setBlock(i, 65, j, rock);
            if (u == 3 && z == -9) {
                data.setRegion(i, 65, j, i + 1, 71, j + 1, rock);
                data.setBlock(i, 70, j, Material.SEA_LANTERN);
            }
            if (u <= 3 && z == -9) data.setBlock(i, 71, j, BAND[region]);
            if (r > 92 && r < 110 && u == v) data.setBlock(i, 64, j, Material.SEA_LANTERN);
            return;
        }
        if (r > 515) return;
        int h = 68 + Math.floorMod(x * 31 + z * 13 + level, 4);
        data.setRegion(i, 61, j, i + 1, 65, j + 1, rock);
        if (region == 0 && (wave == 1 || wave == 7 || wave == 2) && r > 185) {
            int d = Math.max(Math.abs(Math.floorMod(x + level, 7) - 3), Math.abs(Math.floorMod(z, 7) - 3));
            if (d == 0) data.setRegion(i, 65, j, i + 1, 73, j + 1, Material.OAK_LOG);
            if (d <= 2) data.setRegion(i, 72 + d, j, i + 1, 77, j + 1, Material.GREEN_WOOL);
        } else if (r < 196 || wave == 10 && v > 15) {
            boolean pier = u % 5 == 0 || v % 5 == 0;
            int top = pier ? 74 + wave / 2 : h;
            data.setRegion(i, 65, j, i + 1, top, j + 1, rock);
            data.setBlock(i, top, j, pier ? Material.SEA_LANTERN : trim);
            if (wave == 10 && z < -12 && u < 4) data.setBlock(i, top + 1, j, BAND[region]);
        } else if (Math.floorMod(x * 13 + z * 17, 23) == 0) data.setRegion(i, 65, j, i + 1, h, j + 1, trim);
    }
}
