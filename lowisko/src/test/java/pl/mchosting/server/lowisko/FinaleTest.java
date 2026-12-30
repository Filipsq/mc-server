package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleUnaryOperator;
import org.junit.jupiter.api.Test;

final class FinaleTest {

    /** When everything happens, with a press in every tick from a certain one on. */
    private static Map<Finale.Cue, Integer> plays(Finale finale, int pressed) {
        Map<Finale.Cue, Integer> cues = new EnumMap<>(Finale.Cue.class);
        List<Finale.Cue> order = new ArrayList<>();
        for (int tick = 1; !cues.containsKey(Finale.Cue.GOES); tick++) {
            assertTrue(tick < 1000, "it never ends: " + cues);
            Finale.Cue cue = finale.tick(tick >= pressed);
            if (cue != Finale.Cue.NOTHING) {
                assertNull(cues.put(cue, tick), cue + " twice");
                order.add(cue);
            }
            if (cues.containsKey(Finale.Cue.SPEAKS) && !finale.leaves()) {
                assertEquals(1, finale.raised(), 1e-9, "it speaks with its head out of the water");
            }
        }
        assertEquals(6, cues.size() + 1, "everything but nothing: " + cues);
        assertEquals(Finale.Cue.SPEAKS, order.getFirst());
        assertEquals(Finale.Cue.GOES, order.getLast());
        assertTrue(cues.get(Finale.Cue.GIVES) < cues.get(Finale.Cue.FLASHES), "first the trophy, then the card");
        assertTrue(cues.get(Finale.Cue.GIVES) < cues.get(Finale.Cue.FREES));
        assertEquals(0, finale.raised(), 1e-9);
        return cues;
    }

    @Test
    void everyFishSaysSomethingOnThreeShortLines() {
        for (Giant giant : Giant.values()) {
            for (boolean trophy : new boolean[] {true, false}) {
                String words = giant.says(trophy);
                assertTrue(words.length() <= 90, giant + ": " + words.length());
                assertTrue(words.endsWith(".") || words.endsWith("!"), words);
                // Nobody knows whether a girl or a boy holds the rod.
                assertFalse(words.matches(".*(łeś|łaś|łbyś|łabyś)\\b.*"), words);
                assertEquals(trophy, words.toLowerCase().contains("trofeum"), words);
                int wide = Speech.line(words);
                assertTrue(Speech.lines(words, wide) <= 3, words);
                for (String word : words.split(" ")) {
                    assertTrue(Texts.width(word, false) < wide, word);
                }
            }
        }
        assertEquals(
                Giant.values().length,
                java.util.Arrays.stream(Giant.values())
                        .map(giant -> giant.says(true))
                        .distinct()
                        .count(),
                "each its own words");
    }

    /** Whoever fights a fish behind the boat would look at a lantern, and at the mast in front of it. */
    @Test
    void itsMouthComesWhereNothingOfTheBoatIsBeforeIt() {
        for (Boat boat : Boat.values()) {
            BoatLook look = BoatLook.of(boat);
            for (int seat = 0; seat < look.seats().size(); seat++) {
                for (int turn = 0; turn < 360; turn += 5) {
                    int from = seat;
                    double to = Math.toRadians(turn);
                    DoubleUnaryOperator blocks = left -> look.blocks(from, to + left);
                    double aside = Finale.aside(blocks);
                    String where = boat + ", seat " + seat + ", " + turn + " degrees: " + aside;
                    assertTrue(aside >= Finale.FAR_RIGHT && aside <= Finale.FAR_LEFT, where);
                    double least = 1;
                    for (double left = Finale.FAR_RIGHT; left <= Finale.FAR_LEFT; left += 0.01) {
                        least = Math.min(least, blocks.applyAsDouble(left));
                    }
                    assertTrue(blocks.applyAsDouble(aside) <= least + 0.23, where + " with " + least);
                }
            }
        }
        assertEquals(Finale.LEFT, Finale.aside(left -> 0), 1e-9, "nothing in the way: it comes a little to the left");
        assertEquals(Finale.LEFT, Finale.aside(left -> 1), 1e-9, "everything in the way");
    }

    @Test
    void itsWordsAreOnTheScreenOfWhoeverLooksDownAtTheWater() {
        for (Giant giant : Giant.values()) {
            for (boolean trophy : new boolean[] {true, false}) {
                String words = giant.says(trophy);
                double before = 1;
                for (int pitch = -10; pitch <= 25; pitch++) {
                    double over = Speech.over(pitch, words);
                    assertTrue(over <= before, "the deeper one looks, the lower they hang");
                    before = over;
                    // The game shows 35 degrees over the middle of the screen, and less when somebody runs.
                    double top = Math.toDegrees(Math.atan(over + Speech.tall(words)));
                    assertTrue(top + pitch < 33, giant + " at " + pitch + ": " + top);
                }
                assertTrue(Speech.over(8, words) > 0.1, giant + " has its words before its mouth");
            }
        }
    }

    @Test
    void theFirstLineOfTheCardIsOnTheirScreenToo() {
        for (int rows = 5; rows <= 10; rows++) {
            for (int pitch = -20; pitch <= 25; pitch++) {
                double top = Math.toDegrees(Math.atan((Photo.tall(rows) - Photo.under(pitch, rows)) / Photo.AWAY));
                assertTrue(top + pitch < 33, rows + " lines at " + pitch + ": " + top);
            }
            assertEquals(Photo.under(-20, rows), Photo.under(0, rows), "it stays where it is as long as it can");
        }
    }

    @Test
    void theFirstTimeThereIsTimeToReadAndTheNextTimesAreShort() {
        for (Giant giant : Giant.values()) {
            Map<Finale.Cue, Integer> first =
                    plays(new Finale(40, giant.says(true).length(), true), Integer.MAX_VALUE);
            int reads = first.get(Finale.Cue.FLASHES) - first.get(Finale.Cue.SPEAKS);
            // A child of eight reads about twelve letters in a second.
            assertTrue(reads >= giant.says(true).length() * 20 / 12, giant + " is quiet after " + reads);
            assertTrue(first.get(Finale.Cue.FREES) <= 20 * 14, giant + " keeps them for " + first);
            Map<Finale.Cue, Integer> again =
                    plays(new Finale(22, giant.says(false).length(), false), Integer.MAX_VALUE);
            assertTrue(again.get(Finale.Cue.FREES) <= 20 * 9, giant + " again " + again);
        }
    }

    @Test
    void aPressGoesOnButTheTrophyAndTheCardAlwaysCome() {
        Map<Finale.Cue, Integer> waits = plays(new Finale(40, 80, true), Integer.MAX_VALUE);
        int speaks = waits.get(Finale.Cue.SPEAKS);
        Map<Finale.Cue, Integer> hasty = plays(new Finale(40, 80, true), 1);
        assertTrue(hasty.get(Finale.Cue.GIVES) - speaks >= 10, "not with the last click of the fight");
        assertTrue(hasty.get(Finale.Cue.GIVES) < waits.get(Finale.Cue.GIVES) - 40);
        assertTrue(hasty.get(Finale.Cue.FREES) - hasty.get(Finale.Cue.GIVES) <= 2);
        Map<Finale.Cue, Integer> later = plays(new Finale(40, 80, true), waits.get(Finale.Cue.GIVES) + 5);
        assertEquals(waits.get(Finale.Cue.FLASHES), later.get(Finale.Cue.FLASHES));
        assertTrue(later.get(Finale.Cue.FREES) < waits.get(Finale.Cue.FREES));
    }
}
