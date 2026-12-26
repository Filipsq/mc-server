package pl.mchosting.server.hub;

import java.util.List;
import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

/** Generates nothing: the hub is put into an empty world by {@link MapSync}. Grass has the light green of a cherry grove. */
final class EmptySky extends ChunkGenerator {

    static final Biome BIOME = Biome.CHERRY_GROVE;

    @Override
    public BiomeProvider getDefaultBiomeProvider(WorldInfo world) {
        return new BiomeProvider() {
            @Override
            public Biome getBiome(WorldInfo info, int x, int y, int z) {
                return BIOME;
            }

            @Override
            public List<Biome> getBiomes(WorldInfo info) {
                return List.of(BIOME);
            }
        };
    }
}
