package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import org.bukkit.Chunk;
import org.junit.jupiter.api.Test;

class LoadingScreenTest {
    @Test
    void theWholePlazaAndTheFirstLandHaveToBeThere() {
        List<Long> keys =
                LoadingScreen.chunks((int) Layout.SPAWN.x() >> 4, (int) Math.floor(Layout.SPAWN.z()) >> 4, 12);
        for (int x : new int[] {Layout.PLATFORM_MIN_X, Layout.PLATFORM_MAX_X}) {
            for (int z : new int[] {Layout.PLATFORM_MIN_Z, Layout.FIRST_ZONE_Z + Layout.ZONE_DEPTH / 2}) {
                assertTrue(keys.contains(Chunk.getChunkKey(x >> 4, z >> 4)), x + " " + z);
            }
        }
        assertEquals(25, LoadingScreen.chunks(0, 0, 2).size(), "nobody waits for chunks beyond their view");
        assertEquals(1, LoadingScreen.share(keys, new HashSet<>(keys)));
    }

    @Test
    void theSheetIsInTheResourcePack() throws IOException {
        Path font = Path.of("..", "resourcepack", "pack", "assets", "mchosting", "font", "legendy_loading.json");
        assumeTrue(Files.isRegularFile(font), "resource pack not found next to the module");
        String json = Files.readString(font);
        assertTrue(json.contains(LoadingScreen.SHEET) || json.contains("\\ue000"));
    }
}
