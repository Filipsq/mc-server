package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.bukkit.block.data.BlockData;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

/** Fills a world with the {@link Sea}. Chunks are made on several threads at once. */
final class SeaGenerator extends ChunkGenerator {

    /** Stone reaches down to here, below the deepest place of the sea. */
    private static final int BASE = 0;

    /** How many of the highest blocks of the ground are asked for one by one; below them is stone. */
    private static final int CRUST = 5;

    private record Placed(int x, int y, int z, BlockData block) {}

    private record Chunk(int x, int z) {}

    private final Map<String, BlockData> known = new ConcurrentHashMap<>();
    private Map<Chunk, List<Placed>> chunks;
    private Map<Chunk, List<Placed>> settlement;

    /** Only when the first chunk is made: a finished world never needs it. */
    private synchronized Map<Chunk, List<Placed>> chunks() {
        if (chunks == null) {
            chunks = sorted(new Sea()::each);
        }
        return chunks;
    }

    /** The chunks of the first {@link Lagoon}; all others are the same. At first nobody has a plot, see {@link Vacant}. */
    private synchronized Map<Chunk, List<Placed>> settlement() {
        if (settlement == null) {
            settlement = sorted(Lagoon.plan()::each);
            for (int place = 0; place < Plot.PLACES; place++) {
                Plot plot = new Plot(place);
                House.of(House.free(plot)).blocks().forEach((spot, name) -> {
                    int x = plot.x(spot.x(), spot.z());
                    int z = plot.z(spot.x(), spot.z());
                    if (spot.y() > Sea.floor(x, z)) {
                        BlockData block = block(name).clone();
                        block.rotate(Mason.TURNS[plot.turn()]);
                        settlement
                                .computeIfAbsent(new Chunk(x >> 4, z >> 4), chunk -> new ArrayList<>())
                                .add(new Placed(x & 15, spot.y(), z & 15, block));
                    }
                });
            }
        }
        return settlement;
    }

    private Map<Chunk, List<Placed>> sorted(Consumer<BiConsumer<Harbour.Spot, String>> blocks) {
        Map<Chunk, List<Placed>> all = new HashMap<>();
        blocks.accept((spot, name) -> all.computeIfAbsent(
                        new Chunk(spot.x() >> 4, spot.z() >> 4), chunk -> new ArrayList<>())
                .add(new Placed(spot.x() & 15, spot.y(), spot.z() & 15, block(name))));
        return all;
    }

    private BlockData block(String name) {
        return known.computeIfAbsent(name, Bukkit::createBlockData);
    }

    @Override
    public void generateNoise(WorldInfo world, Random random, int chunkX, int chunkZ, ChunkData data) {
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int worldX = chunkX * 16 + x;
                int worldZ = chunkZ * 16 + z;
                Sea.Ground ground = Sea.ground(worldX, worldZ);
                int top = ground.top();
                data.setRegion(x, BASE, z, x + 1, top - CRUST + 1, z + 1, Material.STONE);
                for (int y = top - CRUST + 1; y <= top; y++) {
                    data.setBlock(x, y, z, block(ground.at(worldX, y, worldZ)));
                }
                data.setRegion(x, top + 1, z, x + 1, Sea.LEVEL + 1, z + 1, Material.WATER);
            }
        }
        int west = chunkX * 16;
        List<Placed> here = Lagoon.here(west)
                ? settlement().get(new Chunk(chunkX - Lagoon.number(west) * Lagoon.STEP / 16, chunkZ))
                : chunks().get(new Chunk(chunkX, chunkZ));
        for (Placed placed : here == null ? List.<Placed>of() : here) {
            data.setBlock(placed.x, placed.y, placed.z, placed.block);
        }
    }

    @Override
    public BiomeProvider getDefaultBiomeProvider(WorldInfo world) {
        return new BiomeProvider() {
            @Override
            public Biome getBiome(WorldInfo info, int x, int y, int z) {
                return biome(Climate.of(x, z));
            }

            @Override
            public List<Biome> getBiomes(WorldInfo info) {
                return Arrays.stream(Climate.values()).map(SeaGenerator::biome).toList();
            }
        };
    }

    /** The biome gives the water and the air their colour: turquoise in the bay, dark blue between the ice. */
    private static Biome biome(Climate climate) {
        return switch (climate) {
            case WIECZOR -> Biome.LUKEWARM_OCEAN;
            case POLUDNIE -> Biome.WARM_OCEAN;
            case ZORZA -> Biome.FROZEN_OCEAN;
            case POZOGA -> Biome.BASALT_DELTAS;
            case SZTORM -> Biome.MANGROVE_SWAMP;
            case OTCHLAN, GWIAZDY -> Biome.DEEP_COLD_OCEAN;
        };
    }
}
