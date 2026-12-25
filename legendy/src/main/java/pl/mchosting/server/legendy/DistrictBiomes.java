package pl.mchosting.server.legendy;

import java.util.List;
import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.WorldInfo;

final class DistrictBiomes extends BiomeProvider {
    private static final List<Biome> TYPES = List.of(
            Biome.MEADOW,
            Biome.FOREST,
            Biome.FLOWER_FOREST,
            Biome.BIRCH_FOREST,
            Biome.SUNFLOWER_PLAINS,
            Biome.DESERT,
            Biome.BADLANDS,
            Biome.ERODED_BADLANDS,
            Biome.WOODED_BADLANDS,
            Biome.SAVANNA,
            Biome.SNOWY_PLAINS,
            Biome.ICE_SPIKES,
            Biome.SNOWY_TAIGA,
            Biome.FROZEN_PEAKS,
            Biome.FROZEN_RIVER,
            Biome.WARM_OCEAN,
            Biome.LUKEWARM_OCEAN,
            Biome.DEEP_LUKEWARM_OCEAN,
            // The lagoon of the crowned crab is turquoise in all five dungeons of the reef.
            Biome.WARM_OCEAN,
            Biome.LUKEWARM_OCEAN,
            Biome.MUSHROOM_FIELDS,
            Biome.DARK_FOREST,
            Biome.SWAMP,
            Biome.MANGROVE_SWAMP,
            Biome.OLD_GROWTH_PINE_TAIGA,
            Biome.BASALT_DELTAS,
            Biome.CRIMSON_FOREST,
            Biome.WARPED_FOREST,
            Biome.SOUL_SAND_VALLEY,
            Biome.NETHER_WASTES,
            Biome.BAMBOO_JUNGLE,
            Biome.JUNGLE,
            Biome.SPARSE_JUNGLE,
            Biome.CHERRY_GROVE,
            Biome.OLD_GROWTH_BIRCH_FOREST,
            Biome.LUSH_CAVES,
            Biome.DRIPSTONE_CAVES,
            Biome.DEEP_DARK,
            Biome.STONY_PEAKS,
            Biome.JAGGED_PEAKS,
            Biome.WINDSWEPT_HILLS,
            Biome.WINDSWEPT_FOREST,
            Biome.WINDSWEPT_GRAVELLY_HILLS,
            Biome.WINDSWEPT_SAVANNA,
            Biome.GROVE,
            Biome.SMALL_END_ISLANDS,
            Biome.END_MIDLANDS,
            Biome.END_HIGHLANDS,
            Biome.END_BARRENS,
            Biome.THE_END);

    @Override
    public List<Biome> getBiomes(WorldInfo info) {
        return TYPES;
    }

    @Override
    public Biome getBiome(WorldInfo info, int x, int y, int z) {
        int room = Route.index(z);
        if (room >= 0 && room < 500) return TYPES.get(room / 10);
        int mapped = Vault.level(z);
        if (mapped >= 0) return TYPES.get(mapped);
        int area = Math.floorDiv(z + 64, 128) - 1;
        if (area > 0 && area <= 50) return TYPES.get(area - 1);
        return TYPES.getFirst(); // the Colosseum lobby: one calm meadow
    }
}
