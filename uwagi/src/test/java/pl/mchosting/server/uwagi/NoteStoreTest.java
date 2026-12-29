package pl.mchosting.server.uwagi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class NoteStoreTest {

    private static final Instant NOW = Instant.parse("2026-12-29T18:00:00Z");
    private static final Logger LOGGER = Logger.getLogger("test");

    @TempDir
    Path folder;

    private static Note idea(Instant at, String text) {
        return new Note(at, Kind.IDEA, "Jan", "Lobby", text);
    }

    private List<Note> read(Instant from) {
        NoteStore store = new NoteStore(folder, LOGGER);
        List<Note> notes = new ArrayList<>();
        store.read(from, notes::addAll);
        store.close();
        return notes;
    }

    @Test
    void keepsNotesOverARestart() {
        Note yesterday = idea(NOW.minus(Duration.ofDays(1)), "więcej ryb");
        Note today = idea(NOW, "żółw znika");
        NoteStore store = new NoteStore(folder, LOGGER);
        store.add(yesterday);
        store.add(today);
        store.close();
        assertEquals(List.of(today), read(NOW));
        assertEquals(2, read(NOW.minus(Duration.ofDays(1))).size());
    }

    @Test
    void aLineCutInHalfCostsOnlyItself() throws Exception {
        NoteStore store = new NoteStore(folder, LOGGER);
        store.add(idea(NOW, "pierwszy"));
        store.close();
        Files.write(folder.resolve("2026-12-29.txt"), new byte[] {'1', '7', (byte) 0xC5}, StandardOpenOption.APPEND);
        store = new NoteStore(folder, LOGGER);
        store.add(idea(NOW, "drugi"));
        store.close();
        assertEquals(
                List.of("pierwszy", "drugi"), read(NOW).stream().map(Note::text).toList());
    }

    @Test
    void forgetsAfterAWeekButOnlyItsOwnFiles() throws Exception {
        for (String name : List.of("2026-12-21.txt", "2026-12-22.txt", "2026-12-29.txt", "notatki.txt")) {
            Files.writeString(folder.resolve(name), "", StandardCharsets.UTF_8);
        }
        NoteStore store = new NoteStore(folder, LOGGER);
        store.forgetOld(NOW);
        store.close();
        assertFalse(Files.exists(folder.resolve("2026-12-21.txt")));
        assertTrue(Files.exists(folder.resolve("2026-12-22.txt")));
        assertTrue(Files.exists(folder.resolve("2026-12-29.txt")));
        assertTrue(Files.exists(folder.resolve("notatki.txt")));
    }
}
