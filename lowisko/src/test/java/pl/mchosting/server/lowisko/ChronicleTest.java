package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

class ChronicleTest {

    private static final long DAY = 24 * 3600;
    private static final UUID ME = new UUID(0, 1);
    private static final UUID KUBA = new UUID(0, 2);
    private static final UUID OLA = new UUID(0, 3);

    /** What fits on the planks of the board: seven blocks, with {@code 0.025 * 1.35} of a block for a pixel. */
    private static final int WIDE = 207;

    private static Chronicle.Entry moment(long at, UUID id, Chronicle.Kind kind, String what) {
        return new Chronicle.Entry(at, id, id.equals(KUBA) ? "Kuba" : id.equals(OLA) ? "Ola" : "Ja", kind, what);
    }

    @Test
    void whoWasAwayHearsOfTheOthersAndEverybodyOnceFirst() {
        Chronicle chronicle = new Chronicle();
        chronicle.add(moment(100, KUBA, Chronicle.Kind.SEKRETNA, "za dawno"));
        chronicle.add(moment(1000, KUBA, Chronicle.Kind.WYSPA, "a"));
        chronicle.add(moment(1100, KUBA, Chronicle.Kind.PRADAWNA, "b"));
        chronicle.add(moment(1200, ME, Chronicle.Kind.SEKRETNA, "moje"));
        chronicle.add(moment(1300, OLA, Chronicle.Kind.LEGENDARNA, "c"));
        List<String> told =
                chronicle.since(ME, 500, 3).stream().map(Chronicle.Entry::what).toList();
        assertEquals(List.of("b", "c", "a"), told);
    }

    @Test
    void onlyALongBreakCountsAndSomebodyNewHasMissedNothing() {
        Chronicle chronicle = new Chronicle();
        assertEquals(Optional.empty(), chronicle.away(ME, 5000));
        chronicle.sees(ME, 1000);
        assertEquals(Optional.empty(), chronicle.away(ME, 1000 + Chronicle.AWAY - 1));
        assertEquals(Optional.of(3 * DAY), chronicle.away(ME, 1000 + 3 * DAY));
        assertEquals("3 dni", Chronicle.length(3 * DAY + 50));
        assertEquals("1 dzień", Chronicle.length(DAY));
        assertEquals("22 godziny", Chronicle.length(DAY - 7200));
    }

    @Test
    void aHouseIsToldOnceAndOldMomentsAreForgotten() {
        Chronicle chronicle = new Chronicle();
        chronicle.add(moment(1000, KUBA, Chronicle.Kind.DOM, "chata"));
        chronicle.add(moment(1100, OLA, Chronicle.Kind.DOM, "szopa"));
        chronicle.add(moment(1200, KUBA, Chronicle.Kind.DOM, "domek"));
        assertEquals(2, chronicle.newest(9).size());
        chronicle.add(moment(1200 + Chronicle.KEEPS, KUBA, Chronicle.Kind.WYSPA, "x"));
        assertEquals(2, chronicle.newest(9).size());
        for (int i = 0; i < 500; i++) {
            chronicle.add(moment(2000 + Chronicle.KEEPS, OLA, Chronicle.Kind.MITYCZNA, "y"));
        }
        assertEquals(Chronicle.MOST, chronicle.newest(999).size());
    }

    @Test
    void itIsTheSameAfterARestart() {
        Chronicle chronicle = new Chronicle();
        chronicle.sees(ME, 77);
        chronicle.add(moment(1000, KUBA, Chronicle.Kind.WYSPA, "a"));
        String saved = chronicle.write().orElseThrow();
        assertEquals(Optional.empty(), chronicle.write());
        Chronicle again = new Chronicle();
        again.add(moment(2000, OLA, Chronicle.Kind.DOM, "b"));
        again.restore(saved);
        assertEquals(
                List.of("b", "a"),
                again.newest(9).stream().map(Chronicle.Entry::what).toList());
        assertTrue(again.away(ME, 77 + DAY).isPresent());
    }

    private static List<String> plain(Component board) {
        return PlainTextComponentSerializer.plainText().serialize(board).lines().toList();
    }

    /** The longest names there are still fit on the board, and names of players are never read as tags. */
    @Test
    void theBoardHasRoomForEveryLine() {
        for (Species species : Species.values()) {
            Catch fish = new Catch(
                    species.id(),
                    species.island == null ? Island.PORT : species.island,
                    species.rarity,
                    (int) (species.heaviest * 4000),
                    Weight.POTWOR.from,
                    Optional.empty(),
                    false,
                    false);
            Chronicle.Kind kind = Chronicle.of(fish).orElseThrow();
            fits(Gazette.fish(kind, fish));
        }
        for (Stage stage : Stage.values()) {
            fits("dom: " + stage.label);
        }
        for (Island island : Island.values()) {
            fits("nowa wyspa: " + island.label);
        }
        for (Track track : Track.values()) {
            fits("rekord trasy " + track.label);
        }
        Component board = Gazette.moments(List.of(
                new Chronicle.Entry(1, KUBA, "<red>MMMMMMMMMMM", Chronicle.Kind.WYSPA, "x"),
                moment(2, KUBA, Chronicle.Kind.WYSPA, "y"),
                moment(3, KUBA, Chronicle.Kind.WYSPA, "z")));
        assertEquals(7, plain(board).size());
        assertEquals("★ <red>MMMMMMMMMMM", plain(board).get(1));
    }

    private static void fits(String words) {
        int wide = words.chars()
                .map(letter -> "i.,:'l".indexOf(letter) >= 0 ? 3 : " tIłk".indexOf(letter) >= 0 ? 5 : 6)
                .sum();
        assertTrue(wide <= WIDE, words + " " + wide);
    }

    @Test
    void anOrdinaryFishIsNoNews() {
        Catch fish = new Catch("plotka", Island.PORT, Rarity.EPICKA, 100, 300, Optional.empty(), true, true);
        assertEquals(Optional.empty(), Chronicle.of(fish));
    }
}
