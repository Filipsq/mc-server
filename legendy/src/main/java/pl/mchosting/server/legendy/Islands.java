package pl.mchosting.server.legendy;

import java.util.Random;
import org.bukkit.Material;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

final class Islands extends ChunkGenerator {
    private static final Material[] FLOOR = {
        Material.POLISHED_BLACKSTONE_BRICKS, Material.MOSS_BLOCK, Material.SMOOTH_SANDSTONE, Material.SNOW_BLOCK
    };
    private static final Material[] TRIM = {
        Material.AMETHYST_BLOCK, Material.OAK_LOG, Material.CUT_SANDSTONE, Material.BLUE_ICE
    };

    @Override
    public void generateNoise(WorldInfo info, Random random, int cx, int cz, ChunkData data) {
        int biome = Math.floorMod(Math.floorDiv(cz + 4, 8), 4);
        for (int i = 0; i < 16; i++)
            for (int j = 0; j < 16; j++) {
                int x = Math.abs(Math.floorMod(cx * 16 + i + 64, 128) - 64);
                int z = Math.abs(Math.floorMod(cz * 16 + j + 64, 128) - 64);
                int d = x * x + z * z;
                if (biome != 0) {
                    landscape(data, i, j, biome, x, z, d);
                    continue;
                }
                if (d > 144) continue;
                Material trim = TRIM[biome];
                data.setRegion(i, 60 + d / 40, j, i + 1, 64, j + 1, Material.STONE);
                data.setBlock(i, 64, j, d > 110 || d >= 46 && d <= 53 ? trim : FLOOR[biome]);
                if (d > 120) data.setBlock(i, 65, j, trim);
                if (x == 7 && z == 7 || x == 3 && z == 9) {
                    data.setRegion(i, 65, j, i + 1, 70, j + 1, trim);
                    data.setBlock(i, 70, j, Material.SEA_LANTERN);
                    data.setBlock(i, 71, j, Material.AMETHYST_CLUSTER);
                }
                if (biome == 0 && cz * 16 + j == -5 && x <= 3) {
                    data.setRegion(
                            i,
                            65,
                            j,
                            i + 1,
                            71,
                            j + 1,
                            x == 3 ? Material.CRYING_OBSIDIAN : Material.PURPLE_STAINED_GLASS);
                    data.setBlock(i, 71, j, trim);
                }
            }
    }

    private static void landscape(ChunkData data, int i, int j, int biome, int x, int z, int d) {
        int edge = 28 + (int) Math.round(1.4 * Math.sin(x * .45) + Math.cos(z * .32));
        if (d > edge * edge) return;
        Material trim = TRIM[biome];
        Material path = switch (biome) {
            case 1 -> Material.OAK_PLANKS;
            case 2 -> Material.CHISELED_SANDSTONE;
            default -> Material.PACKED_ICE;
        };
        boolean road = x <= 1 || z <= 1 || (d >= 205 && d <= 252);
        data.setRegion(i, 54 + d / 100, j, i + 1, 64, j + 1, Material.STONE);
        data.setBlock(i, 64, j, road ? path : FLOOR[biome]);
        if (d > (edge - 1) * (edge - 1)) {
            data.setRegion(i, 65, j, i + 1, 67 + (x + z) % 3, j + 1, trim);
            return;
        }
        // Gateways on the two main paths, outside the central combat area.
        int along = Math.max(x, z), across = Math.min(x, z);
        if (along >= 17 && along <= 18 && across <= 5) {
            if (across == 4) data.setRegion(i, 65, j, i + 1, 72, j + 1, trim);
            data.setBlock(i, 72, j, path);
            data.setBlock(i, 73, j, trim);
            if (across == 0) data.setBlock(i, 71, j, Material.SEA_LANTERN);
            return;
        }
        int dx = Math.abs(x - 15), dz = Math.abs(z - 13);
        int radius = Math.max(dx, dz);
        if (radius <= 5) {
            if (biome == 1) {
                if (radius <= 3 && (dx == 3 || dz == 3) && !(dx <= 1 && z < 13)) {
                    data.setRegion(i, 65, j, i + 1, 69, j + 1, dx == 3 && dz == 3 ? trim : path);
                    if (dx + dz == 3) data.setBlock(i, 67, j, Material.HONEYCOMB_BLOCK);
                }
                if (radius <= 4) data.setBlock(i, 69 + 4 - radius, j, Material.DARK_OAK_PLANKS);
                if (radius == 0) data.setBlock(i, 68, j, Material.SHROOMLIGHT);
            } else if (biome == 2) {
                int top = 71 - radius;
                data.setRegion(i, 65, j, i + 1, top, j + 1, trim);
                data.setBlock(i, top, j, radius == 0 ? Material.GOLD_BLOCK : path);
            } else if (radius <= 4) {
                int height = 13 - 3 * radius;
                data.setRegion(i, 65, j, i + 1, 65 + height, j + 1, path);
                data.setBlock(i, 65 + height, j, radius == 0 ? Material.SEA_LANTERN : trim);
            }
        } else if (!road && d > 440) {
            int tree = Math.max(Math.abs(along - 23), Math.abs(across - 7));
            if (tree <= 2) {
                if (tree == 0) data.setRegion(i, 65, j, i + 1, 71, j + 1, trim);
                if (biome == 1) data.setRegion(i, 70, j, i + 1, 75 - tree, j + 1, Material.GREEN_WOOL);
                else if (tree == 0) data.setBlock(i, 71, j, Material.SEA_LANTERN);
            } else if ((x * 13 + z * 7) % 29 == 0) data.setBlock(i, 65, j, path);
        }
    }
}
