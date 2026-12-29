package pl.mchosting.server.uwagi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ListsTest {

    @TempDir
    Path folder;

    private final List<String> logged = new CopyOnWriteArrayList<>();
    private Instant now;

    /** One run of the server: starts at the first time, looks at the clock at every one, stops. */
    private List<String> run(String... times) {
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        logger.addHandler(new Handler() {
            @Override
            public void publish(LogRecord line) {
                logged.add(line.getMessage());
            }

            @Override
            public void flush() {}

            @Override
            public void close() {}
        });
        logged.clear();
        NoteStore store = new NoteStore(folder, logger);
        Clock clock = new Clock() {
            @Override
            public Instant instant() {
                return now;
            }

            @Override
            public ZoneId getZone() {
                return EveningList.ZONE;
            }

            @Override
            public Clock withZone(ZoneId zone) {
                return this;
            }
        };
        Lists lists = new Lists(store, logger, clock);
        for (String time : times) {
            now = LocalDateTime.parse(time).atZone(EveningList.ZONE).toInstant();
            lists.tick();
            store.add(new Note(now, Kind.CHAT, "Ola", "Lobby", "teraz " + time));
        }
        store.close();
        return List.copyOf(logged);
    }

    @Test
    void logsOnceInTheEvening() {
        List<String> lines = run(
                "2026-12-29T12:00",
                "2026-12-29T20:29:59",
                "2026-12-29T20:30:29",
                "2026-12-29T20:31",
                "2026-12-30T00:10",
                "2026-12-30T12:00");
        assertEquals(2, lines.size());
        assertTrue(lines.get(0).startsWith("LISTA 2026-12-28 20:30 1/1"));
        assertTrue(lines.get(1).startsWith("LISTA 2026-12-29 20:30 1/1"));
        assertTrue(lines.get(1).contains("czat: 2,"));
        assertTrue(lines.get(1).contains("teraz 2026-12-29T20:29:59"));
    }

    @Test
    void everyEveningHasItsOwn() {
        List<String> lines = run("2026-12-29T20:30", "2026-12-30T20:30", "2026-12-31T20:30");
        assertEquals(6, lines.size());
        assertTrue(lines.get(3).startsWith("LISTA 2026-12-30 20:30")
                && lines.get(3).contains("czat: 1,"));
        assertTrue(lines.get(5).startsWith("LISTA 2026-12-31 20:30")
                && lines.get(5).contains("czat: 1,"));
    }

    @Test
    void aRestartTheSameEveningLogsItAgain() {
        run("2026-12-29T19:00", "2026-12-29T20:30");
        List<String> lines = run("2026-12-29T22:00", "2026-12-29T22:01");
        assertEquals(2, lines.size());
        assertTrue(lines.get(1).startsWith("LISTA 2026-12-29 22:00")
                && lines.get(1).contains("czat: 1,"));
        assertEquals(List.of(), run("2026-12-30T09:00"));
    }
}
