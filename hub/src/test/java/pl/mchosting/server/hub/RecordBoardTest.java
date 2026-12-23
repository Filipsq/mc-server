package pl.mchosting.server.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.api.ParkourCourses;

class RecordBoardTest {

    private static String plain(List<ParkourCourses.Best> best) {
        return PlainTextComponentSerializer.plainText().serialize(RecordBoard.text(best));
    }

    @Test
    void timesLookLikeInTheParkourGame() {
        assertEquals("1:02.345", RecordBoard.time(62_345));
        assertEquals("0:09.007", RecordBoard.time(9_007));
    }

    @Test
    void theBestFiveAreOnTheBoard() {
        List<ParkourCourses.Best> best = java.util.stream.IntStream.rangeClosed(1, 7)
                .mapToObj(i -> new ParkourCourses.Best("Gracz" + i, 60_000L + i))
                .toList();
        String text = plain(best);
        assertTrue(text.contains("1. Gracz1 1:00.001"), text);
        assertTrue(text.contains("5. Gracz5"), text);
        assertFalse(text.contains("Gracz6"), text);
    }

    @Test
    void anEmptyBoardInvites() {
        assertTrue(plain(List.of()).contains("Bądź pierwszy!"));
    }
}
