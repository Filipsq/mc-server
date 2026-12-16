package pl.mchosting.server.las;

import java.util.Random;
import org.bukkit.Material;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

final class Forest extends ChunkGenerator {
    static final int SPACING = 512;
    static final int[] SIZES = {1, 2, 4, 6};
    static final Material[] PADS = {Material.LIME_WOOL, Material.BLUE_WOOL, Material.YELLOW_WOOL, Material.RED_WOOL};
    static final Material[] RUNES = {Material.EMERALD_BLOCK, Material.LAPIS_BLOCK, Material.GOLD_BLOCK};
    static final int[] DX = {-1, 0, 1};
    static final int[] DZ = {0, -1, 0};

    static int rotation(long seed, int slot) {
        return new Random(seed ^ (slot * 0x9e3779b97f4a7c15L)).nextInt(4);
    }

    @Override
    public void generateNoise(WorldInfo info, Random random, int cx, int cz, ChunkData data) {
        int slot = Math.floorDiv(cx + 16, 32);
        if (slot < 0 || Math.abs(cx - slot * 32) > 5 || Math.abs(cz) > 5) return;
        Random layout = new Random(info.getSeed() ^ (slot * 0x9e3779b97f4a7c15L));
        int rotation = layout.nextInt(4);
        int cabinX = 12 + layout.nextInt(19), cabinZ = 11 + layout.nextInt(20);
        int shiftX = layout.nextInt(5), shiftZ = layout.nextInt(5);
        for (int i = 0; i < 16; i++)
            for (int j = 0; j < 16; j++) {
                int x = cx * 16 + i - slot * SPACING, z = cz * 16 + j;
                if (slot == 0) {
                    lodge(data, i, j, x, z);
                    continue;
                }
                int edge = Math.max(Math.abs(x), Math.abs(z));
                if (edge > 72) continue;
                boolean road = Math.abs(z) <= 1 || Math.abs(x) <= 1;
                data.setBlock(i, 64, j, road ? Material.COARSE_DIRT : Material.MOSS_BLOCK);
                if (edge == 72) data.setRegion(i, 65, j, i + 1, 73, j + 1, Material.DARK_OAK_LOG);
                crypt(data, i, j, x, z);
                if (x == -2 && z == 2) data.setBlock(i, 65, j, Material.CAULDRON);
                if (x == 2 && z == 3) data.setBlock(i, 65, j, Material.LOOM);
                if (x == 3 && z == 3) data.setBlock(i, 65, j, Material.CRAFTING_TABLE);
                if (edge >= 43 && edge <= 53 && Math.min(Math.abs(x), Math.abs(z)) <= 5) {
                    int u = x, v = z;
                    for (int turn = 0; turn < rotation; turn++) {
                        int old = u;
                        u = -v;
                        v = old;
                    }
                    landmark(data, i, j, u, v);
                    continue;
                }
                int localX = Math.abs(x) - cabinX, localZ = z - cabinZ;
                if (Math.abs(localX) <= 3 && Math.abs(localZ) <= 3) {
                    cabin(data, i, j, localX, localZ);
                    continue;
                }
                if (z == 5 && Math.abs(x) <= 1)
                    data.setBlock(
                            i,
                            65,
                            j,
                            switch (x) {
                                case -1 -> Material.OAK_LOG;
                                case 0 -> Material.BRICKS;
                                default -> Material.AMETHYST_BLOCK;
                            });
                if (edge > 5 && edge < 71 && !road) {
                    int dx = Math.floorMod(x + shiftX + 2, 5) - 2, dz = Math.floorMod(z + shiftZ + 2, 5) - 2;
                    if (dx == 0 && dz == 0) {
                        data.setRegion(i, 65, j, i + 1, 71, j + 1, Material.SPRUCE_LOG);
                    } else if (dx == 1 && dz == 1 && (x + z) % 3 == 0) {
                        data.setBlock(i, 65, j, Material.RED_MUSHROOM_BLOCK);
                    }
                    if (Math.abs(dx) + Math.abs(dz) <= 3) {
                        data.setRegion(
                                i, 70, j, i + 1, 75 - Math.abs(dx) - Math.abs(dz), j + 1, Material.NETHER_WART_BLOCK);
                    }
                }
                if (edge == 0) data.setBlock(i, 65, j, Material.SOUL_CAMPFIRE);
                for (int lane = 0; lane < 3; lane++) {
                    if (x == DX[lane] * 2 && z == DZ[lane] * 2) data.setBlock(i, 65, j, RUNES[lane]);
                    if (x == DX[lane] * 18 && z == DZ[lane] * 18) data.setBlock(i, 64, j, Material.SEA_LANTERN);
                }
            }
    }

    private void lodge(ChunkData data, int i, int j, int x, int z) {
        int edge = Math.max(Math.abs(x), Math.abs(z));
        if (edge > 15) return;
        data.setBlock(i, 64, j, edge < 10 ? Material.SPRUCE_PLANKS : Material.MOSS_BLOCK);
        if (edge == 15) data.setRegion(i, 65, j, i + 1, 72, j + 1, Material.DARK_OAK_LOG);
        if (edge == 12 && (x + z) % 4 == 0) {
            data.setRegion(i, 65, j, i + 1, 72, j + 1, Material.SPRUCE_LOG);
            data.setBlock(i, 72, j, Material.SHROOMLIGHT);
        }
        if (edge == 0) data.setBlock(i, 65, j, Material.SOUL_CAMPFIRE);
        for (int n = 0; n < SIZES.length; n++) {
            int dx = Math.abs(x - 4 * n + 6);
            if (dx <= 1 && Math.abs(z + 5) <= 1) data.setBlock(i, 64, j, PADS[n]);
            if (dx == 0 && z == -6) data.setBlock(i, 65, j, PADS[n]);
        }
        if (x == -7 && z == 2) data.setBlock(i, 65, j, Material.CHEST);
        if (x == 7 && z == 2) data.setBlock(i, 65, j, Material.LECTERN);
        if (x == -2 && z == 8) data.setBlock(i, 65, j, Material.OAK_LOG);
        if (x == 0 && z == 8) data.setBlock(i, 65, j, Material.BRICKS);
        if (x == 2 && z == 8) data.setBlock(i, 65, j, Material.AMETHYST_BLOCK);
    }

    private void cabin(ChunkData data, int i, int j, int x, int z) {
        data.setBlock(i, 64, j, Material.SPRUCE_PLANKS);
        if ((Math.abs(x) == 3 || Math.abs(z) == 3) && !(x == 0 && z == -3)) {
            data.setRegion(i, 65, j, i + 1, 69, j + 1, Material.DARK_OAK_PLANKS);
            if (Math.abs(x) == 3 && z == 0) data.setBlock(i, 66, j, Material.IRON_BARS);
        }
        data.setBlock(i, 69 - Math.abs(x) / 2, j, Material.DEEPSLATE_TILES);
        if (x == 0 && z == 2) data.setBlock(i, 65, j, Material.LODESTONE);
        if (x == 2 && z == 1) data.setBlock(i, 65, j, Material.BARREL);
        if (x == 0 && z == -2) data.setBlock(i, 68, j, Material.SHROOMLIGHT);
    }

    private void crypt(ChunkData data, int i, int j, int x, int z) {
        if (Math.abs(x) > 10 || Math.abs(z) > 10) return;
        data.setBlock(i, 50, j, Material.DEEPSLATE_TILES);
        data.setBlock(i, 55, j, Material.DEEPSLATE_BRICKS);
        boolean wall = Math.abs(x) == 10 || Math.abs(z) == 10 || z == 4 && x < 6 || z == -3 && x > -6;
        if (wall) data.setRegion(i, 51, j, i + 1, 55, j + 1, Material.DEEPSLATE_BRICKS);
        if (x == 0 && z == 9 || x == 8 && z == -8) data.setBlock(i, 51, j, Material.LODESTONE);
        if (x == 6 && z == -8) data.setBlock(i, 51, j, Material.CRYING_OBSIDIAN);
        if (Math.abs(x) == 7 && z % 7 == 0) data.setBlock(i, 50, j, Material.SEA_LANTERN);
    }

    private void landmark(ChunkData data, int i, int j, int x, int z) {
        int across = Math.abs(x) > Math.abs(z) ? z : x;
        int depth = Math.max(Math.abs(x), Math.abs(z)) - 48;
        int side = Math.abs(across);
        int end = Math.abs(depth);
        if (z < -40) {
            // A covered gallery with exposed seams and timber supports.
            if (side >= 4 || depth == 5) data.setRegion(i, 65, j, i + 1, 70, j + 1, Material.TUFF);
            if (side == 3 && depth % 3 == 0) data.setRegion(i, 65, j, i + 1, 69, j + 1, Material.DARK_OAK_LOG);
            data.setBlock(i, 69, j, depth % 3 == 0 ? Material.DARK_OAK_LOG : Material.STONE);
            if (side == 4 && end == 2) data.setBlock(i, 66, j, Material.COPPER_ORE);
        } else if (x < -40) {
            if (side == 4 && end == 4) data.setRegion(i, 65, j, i + 1, 70, j + 1, Material.DARK_OAK_LOG);
            if (side <= 4 && end <= 4) data.setBlock(i, 70, j, Material.SPRUCE_PLANKS);
            if (side == 3 && end < 4) data.setRegion(i, 65, j, i + 1, 67, j + 1, Material.SPRUCE_LOG);
            if (across == 1 && depth == 0) data.setBlock(i, 65, j, Material.STONECUTTER);
        } else if (x > 40) {
            data.setBlock(i, 64, j, Material.PODZOL);
            if (side % 2 == 0 && side > 0 && depth % 3 == 0) {
                data.setBlock(i, 65, j, Material.MOSSY_COBBLESTONE);
                data.setBlock(i, 66, j, Material.STONE_BRICK_WALL);
            }
            if (side == 5 || depth == 5) data.setBlock(i, 65, j, Material.IRON_BARS);
        } else {
            if (side == 3 && end == 3) data.setRegion(i, 65, j, i + 1, 74, j + 1, Material.DARK_OAK_LOG);
            if (side <= 3 && end <= 3) data.setBlock(i, 74, j, Material.SPRUCE_PLANKS);
            if (across == 0 && depth <= 4) data.setRegion(i, 65, j, i + 1, 71 + depth, j + 1, Material.SPRUCE_PLANKS);
            if (depth == 4 && side <= 2) data.setBlock(i, 74, j, Material.SPRUCE_PLANKS);
            if (across == 0 && depth <= 4) data.setBlock(i, 74, j, depth == 4 ? Material.SPRUCE_PLANKS : Material.AIR);
            if (side <= 4 && end <= 4) data.setBlock(i, 79, j, Material.DEEPSLATE_TILES);
        }
        int floor = z > 40 ? 75 : 65;
        if (across == -1 && depth == 2) data.setBlock(i, floor, j, Material.BARREL);
        if (across == -2 && depth == 1) data.setBlock(i, floor + 2, j, Material.SHROOMLIGHT);
    }
}
