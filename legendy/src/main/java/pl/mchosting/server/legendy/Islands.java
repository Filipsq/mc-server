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
                if (d > 144) continue;
                Material trim = TRIM[biome];
                data.setRegion(i, 60 + d / 40, j, i + 1, 64, j + 1, Material.STONE);
                data.setBlock(i, 64, j, d > 110 || d >= 46 && d <= 53 ? trim : FLOOR[biome]);
                if (d > 120) data.setBlock(i, 65, j, trim);
                if (x == 7 && z == 7 || x == 3 && z == 9) {
                    data.setRegion(i, 65, j, i + 1, 70, j + 1, trim);
                    data.setBlock(i, 70, j, Material.SEA_LANTERN);
                    if (biome == 1)
                        data.setRegion(
                                Math.max(0, i - 2),
                                71,
                                Math.max(0, j - 2),
                                Math.min(16, i + 3),
                                74,
                                Math.min(16, j + 3),
                                Material.AZALEA_LEAVES);
                    else data.setBlock(i, 71, j, Material.AMETHYST_CLUSTER);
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
}
