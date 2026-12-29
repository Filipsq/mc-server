package pl.mchosting.server.uwagi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class EveningListTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 29);

    private static Instant at(String local) {
        return LocalDateTime.parse(local).atZone(EveningList.ZONE).toInstant();
    }

    private static Note chat(String local, String nick, String text) {
        return new Note(at(local), Kind.CHAT, nick, "Lobby", text);
    }

    @Test
    void everyMomentBelongsToExactlyOneList() {
        assertEquals(DAY, EveningList.dateOf(at("2026-12-28T20:30")));
        assertEquals(DAY, EveningList.dateOf(at("2026-12-29T20:29:59")));
        assertEquals(DAY.plusDays(1), EveningList.dateOf(at("2026-12-29T20:30")));
        // The nights the clocks change are no exception.
        for (Instant moment = at("2027-03-27T00:00");
                moment.isBefore(at("2027-03-29T00:00"));
                moment = moment.plusSeconds(600)) {
            LocalDate date = EveningList.dateOf(moment);
            assertTrue(
                    !moment.isBefore(EveningList.opens(date)) && moment.isBefore(EveningList.opens(date.plusDays(1))));
        }
    }

    @Test
    void takesOnlyItsDayAndPutsIdeasFirst() {
        EveningList list = new EveningList(
                DAY,
                List.of(
                        chat("2026-12-29T20:30", "Ola", "jutrzejsze"),
                        chat("2026-12-29T18:00", "Ola", "czemu tak laguje"),
                        new Note(at("2026-12-29T19:00"), Kind.IDEA, "Jan", "Smecz!, smecz 1 2 3", "więcej map"),
                        chat("2026-12-28T20:29", "Ola", "wczorajsze")));
        assertEquals(
                List.of("LISTA 2026-12-29 20:31 1/1 ¦ od 28.12 20:30, pomysły: 1, czat: 1, osoby: 2, pominięte: 0"
                        + " ¦ pomysł 19:00 Jan (Smecz!, smecz 1 2 3): więcej map"
                        + " ¦ czat 18:00 Ola (Lobby): czemu tak laguje"),
                list.lines(at("2026-12-29T20:31")));
    }

    @Test
    void saysSoWhenNobodySaidAnything() {
        List<String> lines = new EveningList(DAY, List.of()).lines(at("2026-12-29T20:30"));
        assertEquals(1, lines.size());
        assertTrue(lines.getFirst().contains("pomysły: 0, czat: 0"));
    }

    @Test
    void aLongDayFitsInLinesThePanelDoesNotCut() {
        List<Note> notes = new ArrayList<>();
        for (int i = 0; i < 500; i++) {
            notes.add(chat("2026-12-29T12:00", "Gracz" + i, "żółć ".repeat(i % 50) + "nr" + i + "."));
        }
        List<String> lines = new EveningList(DAY, notes).lines(at("2026-12-29T20:30"));
        for (int i = 0; i < lines.size(); i++) {
            assertTrue(lines.get(i).startsWith("LISTA 2026-12-29 20:30 " + (i + 1) + "/" + lines.size() + " ¦ "));
            assertTrue(lines.get(i).getBytes(StandardCharsets.UTF_8).length <= EveningList.MAX_LINE_BYTES);
        }
        String all = String.join("\n", lines);
        for (int i = 0; i < 500; i++) {
            assertTrue(all.contains("nr" + i + "."));
        }
    }

    @Test
    void onATalkativeDayRemarksStay() {
        List<Note> notes = new ArrayList<>();
        notes.add(chat("2026-12-29T08:00", "Ola", "naprawcie sklep, nie działa"));
        for (int i = 0; i < EveningList.MAX_CHAT + 100; i++) {
            notes.add(chat("2026-12-29T12:00", "Jan", "xd " + i));
        }
        String all = String.join("\n", new EveningList(DAY, notes).lines(at("2026-12-29T20:30")));
        assertTrue(all.contains("naprawcie sklep"));
        assertTrue(all.contains("czat: 901, osoby: 2, pominięte: 101"));
    }
}
