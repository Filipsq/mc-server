package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.bukkit.block.data.BlockData;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

/** Fills a world with the sea and the {@link Harbour}. Chunks are made on several threads at once. */
final class SeaGenerator extends ChunkGenerator {

    /** Stone reaches down to here, so that no cliff shows a hollow island. */
    private static final int BASE = 40;

    private record Placed(int x, int y, int z, BlockData block) {}

    private record Chunk(int x, int z) {}

    private final Map<Chunk, List<Placed>> chunks = new HashMap<>();

    SeaGenerator() {
        Map<String, BlockData> known = new HashMap<>();
        new Harbour().each((spot, name) -> {
            BlockData block = known.computeIfAbsent(name, Bukkit::createBlockData);
            chunks.computeIfAbsent(new Chunk(spot.x() >> 4, spot.z() >> 4), chunk -> new ArrayList<>())
                    .add(new Placed(spot.x() & 15, spot.y(), spot.z() & 15, block));
        });
    }

    @Override
    public void generateNoise(WorldInfo world, Random random, int chunkX, int chunkZ, ChunkData data) {
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int floor = Harbour.floor(chunkX * 16 + x, chunkZ * 16 + z);
                data.setRegion(x, BASE, z, x + 1, floor, z + 1, Material.STONE);
                data.setBlock(x, floor, z, Material.SAND);
                data.setRegion(x, floor + 1, z, x + 1, Harbour.SEA + 1, z + 1, Material.WATER);
            }
        }
        for (Placed placed : chunks.getOrDefault(new Chunk(chunkX, chunkZ), List.of())) {
            data.setBlock(placed.x, placed.y, placed.z, placed.block);
        }
    }

    @Override
    public BiomeProvider getDefaultBiomeProvider(WorldInfo world) {
        return new BiomeProvider() {
            @Override
            public Biome getBiome(WorldInfo info, int x, int y, int z) {
                return Biome.WARM_OCEAN;
            }

            @Override
            public List<Biome> getBiomes(WorldInfo info) {
                return List.of(Biome.WARM_OCEAN);
            }
        };
    }
}
