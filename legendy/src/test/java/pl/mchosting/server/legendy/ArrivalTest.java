package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import org.bukkit.Chunk;
import org.junit.jupiter.api.Test;

final class ArrivalTest {
    @Test
    void theWholeRoomHasToBeThere() {
        List<Long> keys = Arrival.chunks(0, -100_000, WildCanvas.HALF_X, WildCanvas.HALF_Z, 9);
        assertEquals(keys.size(), new HashSet<>(keys).size());
        for (int x : new int[] {-WildCanvas.HALF_X, 0, WildCanvas.HALF_X})
            for (int z : new int[] {-WildCanvas.HALF_Z, 0, WildCanvas.HALF_Z})
                assertTrue(keys.contains(Chunk.getChunkKey(x >> 4, -100_000 + z >> 4)));
    }

    @Test
    void nobodyWaitsForChunksBeyondTheirView() {
        assertEquals(25, Arrival.chunks(8, 8, 200, 200, 2).size());
    }

    @Test
    void theBarFillsUp() {
        assertEquals("<aqua><dark_gray>" + "▰".repeat(10), Arrival.bar(0));
        assertEquals("<aqua>" + "▰".repeat(9) + "<dark_gray>▰", Arrival.bar(.99));
        assertEquals("<aqua>" + "▰".repeat(10) + "<dark_gray>", Arrival.bar(1));
    }

    @Test
    void theSheetIsInTheResourcePackAndCoversAScreen() throws IOException {
        Path pack = Path.of("..", "resourcepack", "pack", "assets", "mchosting");
        assumeTrue(Files.isDirectory(pack), "resource pack not found next to the module");
        var sheet = JsonParser.parseString(Files.readString(pack.resolve("font/legendy_loading.json")))
                .getAsJsonObject()
                .getAsJsonArray("providers")
                .get(0)
                .getAsJsonObject();
        assertEquals(Arrival.SHEET, sheet.getAsJsonArray("chars").get(0).getAsString());
        assertTrue(sheet.get("ascent").getAsInt() <= sheet.get("height").getAsInt(), "the game refuses such a font");
        // Titles are four times larger: 2400 pixels of the interface, whatever its size.
        assertTrue(sheet.get("height").getAsInt() * 4 >= 2400);
        assertTrue(Files.isRegularFile(
                pack.resolve("textures").resolve(sheet.get("file").getAsString().substring("mchosting:".length()))));
    }

    @Test
    void theLessonTellsWhatWaits() {
        String all = Endgame.topics(5).toString();
        for (Challenge trial : Challenge.TRIALS) assertTrue(all.contains(trial.title), trial.title);
        assertTrue(all.contains("5 z 50"));
        assertTrue(Endgame.topics(50).toString().contains("Wszystkie lochy"));
    }
}
