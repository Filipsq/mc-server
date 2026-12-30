package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

final class FeastTest {

    private static final Almanac.Entry HERE = Almanac.entry(1_000_000);

    private static final Grounds SEA = Grounds.of(Reach.MORZE);

    /** An event is worth two and a half to three times ordinary fishing, wherever a player has got to. */
    @Test
    void everyEventIsWorthTheVoyage() throws IOException {
        Files.createDirectories(Path.of("build/rozwoj"));
        Files.writeString(Path.of("build/rozwoj/eventy.txt"), FeastSim.table());
        for (Occasion occasion : Occasion.values()) {
            double sum = 0;
            for (Island island : Island.values()) {
                double times = FeastSim.times(island, occasion);
                assertTrue(times > 2.1 && times < 3.4, occasion + " for " + island + " brings " + times);
                sum += times;
            }
            double middle = sum / Island.values().length;
            assertTrue(middle >= 2.5 && middle <= 3, occasion + " brings " + middle);
        }
    }

    @Test
    void everyFourthBiteIsAGuestAndAllIsPaidLikeAtTheFarthestIsland() {
        for (Occasion occasion : Occasion.values()) {
            Journal journal = new Journal();
            journal.sights.add("wulkan");
            Knack knack = new Knack();
            Random random = new Random(1);
            Set<Species> guests = new HashSet<>();
            int count = 0;
            for (int i = 1; i <= 4000; i++) {
                Knack.Bite bite = Feast.bite(occasion, false, Island.PORT, SEA, journal, knack, random);
                assertEquals(Island.WULKAN, bite.market());
                Species species = bite.fish().species();
                if (species.occasion != null) {
                    assertEquals(occasion, species.occasion);
                    assertEquals(0, bite.chest());
                    guests.add(species);
                    count++;
                } else {
                    // The secret one lives in all waters.
                    assertTrue(species.island == Island.PORT || species.rarity == Rarity.SEKRETNA, species.label);
                }
            }
            assertEquals(3, guests.size());
            // A mythic fish now and then makes a guest wait for one more bite.
            assertTrue(count >= 985 && count <= 1000, "guests " + count);
        }
    }

    @Test
    void whatIsSpecialAtEveryEvent() {
        Journal journal = new Journal();
        Journal sailor = new Journal();
        Knack knack = new Knack();
        Random random = new Random(2);
        int golden = 0;
        int chests = 0;
        int skulls = 0;
        double[] heavy = new double[2];
        for (int i = 0; i < 8000; i++) {
            Optional<Mutation> mutation = Feast.bite(Occasion.LAWICA, false, Island.PORT, SEA, journal, knack, random)
                    .fish()
                    .mutation();
            golden += mutation.equals(Optional.of(Mutation.ZLOTA)) ? 1 : 0;
            Knack.Bite galleon = Feast.bite(Occasion.GALEON, false, Island.PORT, SEA, sailor, knack, random);
            skulls += galleon.skull().isPresent() ? 1 : 0;
            long chest = galleon.chest();
            if (chest > 0) {
                chests++;
                assertTrue(chest >= Feast.CHEST_LEAST && chest <= Feast.CHEST_MOST);
            }
            Knack.Bite star = Feast.bite(Occasion.GWIAZDY, true, Island.PORT, SEA, journal, knack, random);
            assertTrue(star.fish().species().rarity.compareTo(Rarity.EPICKA) >= 0);
            heavy[0] += Feast.bite(Occasion.WIR, false, Island.PORT, SEA, journal, knack, random)
                    .fish()
                    .share();
            heavy[1] += knack.bite(Island.PORT, journal, random).fish().share();
        }
        assertEquals(8000.0 / Feast.GOLDEN + 8000.0 / 200, golden, 90);
        // Every fourth bite, but for those that brought a skull.
        assertEquals((8000 - skulls) / 4.0, chests, 10);
        assertTrue(heavy[0] > heavy[1] * 1.3, "heavier fish at the whirlpool");
        assertEquals(15, Feast.wait(Occasion.LAWICA, false, 90));
        assertEquals(Feast.SOONEST, Feast.wait(Occasion.LAWICA, false, 30));
        assertEquals(5, Feast.wait(Occasion.LAWICA, false, 5));
        assertEquals(90, Feast.wait(Occasion.GWIAZDY, false, 90));
        assertEquals(Feast.STARLIGHT, Feast.wait(Occasion.GWIAZDY, true, 90));
        assertEquals(90, Feast.wait(Occasion.GALEON, false, 90));
    }

    @Test
    void theMapComesOnceInEveryEventAndTheCountSurvivesARestart() {
        Journal journal = new Journal();
        for (int fish = 1; fish < Feast.MAP - Feast.GIANT; fish++) assertFalse(journal.feast.count(HERE, 1));
        Journal again = Journal.read(journal.write()).journal();
        assertEquals(Feast.MAP - Feast.GIANT - 1, again.feast.points(HERE));
        assertFalse(again.feast.count(HERE, Feast.GIANT));
        assertTrue(again.feast.count(HERE, Feast.CHEST));
        again = Journal.read(again.write()).journal();
        assertFalse(again.feast.count(HERE, 1));
        Almanac.Entry next = Almanac.entry(HERE.number() + 1);
        assertEquals(0, again.feast.points(next));
        assertTrue(again.feast.count(next, Feast.MAP));
    }

    @Test
    void theBigFishSuitThePlayersWhoAreThere() {
        assertEquals(List.of(Giant.SUM_OLBRZYM, Giant.TUNCZYK, Giant.MANTA), Feast.around(List.of(Island.PORT)));
        assertEquals(
                List.of(Giant.REKIN_ZAR, Giant.KALAMARNICA, Giant.MEGALODON), Feast.around(List.of(Island.MIASTO)));
        for (Island low : Island.values()) {
            for (Island high : Island.values()) {
                assertEquals(3, new HashSet<>(Feast.around(List.of(high, low))).size());
            }
        }
        List<Giant> mixed = Feast.around(List.of(Island.MIASTO, Island.PORT));
        assertEquals(Giant.SUM_OLBRZYM, mixed.getFirst());
        assertEquals(Giant.MEGALODON, mixed.getLast());
        assertEquals(3, Feast.around(List.of()).size());
    }

    @Test
    void aBigFishOfStrangeWatersPaysABeginnerLikeTheirOwn() {
        Journal journal = new Journal();
        assertEquals(Feast.PRIZE * 16, Feast.pays(Giant.MEGALODON, journal));
        journal.sights.add("miasto");
        assertEquals(Giant.MEGALODON.pays(journal), Feast.pays(Giant.MEGALODON, journal));
        journal.giants.put(Giant.MEGALODON, 30_000);
        assertEquals(Feast.PRIZE * 16 * 40, Feast.pays(Giant.MEGALODON, journal));
    }

    @Test
    void theyCircleAroundTheWhirlpool() {
        for (Almanac.Spot spot : Almanac.SPOTS) {
            Swim swim = Swim.around(Giant.MEGALODON, spot, 1, new Random(1));
            for (int tick = 0; tick < 6000; tick++) {
                swim.glide(0.115);
                double away = Math.hypot(swim.x - spot.x(), swim.z - spot.z());
                assertTrue(away > 13.5 && away < 20.5, "at " + away);
                assertTrue(swim.free(swim.x, swim.z));
            }
        }
    }

    /** The rule behind {@link Voyage#waters}: a raft beside the drowned city must not make a beginner rich. */
    @Test
    void theFishOfAnIslandBiteOnlyForWhoHasBeenThere() {
        Journal journal = new Journal();
        assertEquals(Island.PORT, Voyage.waters(journal, Island.MIASTO.x + 140, Island.MIASTO.z));
        journal.sights.add("zatoka");
        assertEquals(Island.ZATOKA, Voyage.waters(journal, Island.MIASTO.x + 140, Island.MIASTO.z));
        assertEquals(Island.PORT, Voyage.waters(journal, 0, 60));
        journal.sights.add("miasto");
        assertEquals(Island.MIASTO, Voyage.waters(journal, Island.MIASTO.x + 140, Island.MIASTO.z));
        assertEquals(Island.MIASTO, Voyage.waters(journal, Island.FIORD.x, Island.FIORD.z));
    }

    @Test
    void everybodyHearsOfEveryEventOnce() {
        Herald herald = new Herald();
        List<Herald.Word> said = new ArrayList<>();
        Almanac.Entry entry = HERE;
        for (long second = entry.begins() - 600; second < entry.ends() + 600; second++) {
            Herald.Word word = herald.turn(Almanac.next(second), second);
            if (word != Herald.Word.NOTHING) {
                said.add(word);
                assertEquals(entry, herald.entry());
            }
        }
        assertEquals(List.of(Herald.Word.CALLS, Herald.Word.BEGINS, Herald.Word.ENDS), said);
        // The server stood still for five minutes: the beginning is told late, and only once.
        Herald slow = new Herald();
        assertEquals(Herald.Word.CALLS, slow.turn(entry, entry.begins() - 100));
        assertEquals(Herald.Word.BEGINS, slow.turn(entry, entry.begins() + 200));
        assertEquals(Herald.Word.NOTHING, slow.turn(entry, entry.begins() + 199));
        // Who comes in the middle hears that it is on.
        assertEquals(Herald.Word.BEGINS, new Herald().turn(entry, entry.begins() + 300));
        assertEquals(Herald.Word.NOTHING, new Herald().turn(entry, entry.begins() - 300));
    }

    @Test
    void theWordsAreGoodPolish() {
        assertEquals(
                "110 kratek na południe od Portu Latarnia",
                Almanac.SPOTS.getFirst().where());
        for (Almanac.Spot spot : Almanac.SPOTS) assertTrue(spot.where().contains(" kratek na "), spot.where());
        assertEquals("2 minuty", Notices.length(120));
        assertEquals("minutę", Notices.length(61));
        assertEquals("40 sekund", Notices.length(40));
        assertEquals("8 minut", Notices.length(480));
        Texts.text(Notices.call(HERE, "za 2 minuty", 0, 0));
        assertTrue(Notices.call(HERE, "za 2 minuty", 0, 0).contains("Płyń"));
        // In a settlement no direction leads there: first out to the sea.
        assertTrue(Notices.call(HERE, "za 2 minuty", Lagoon.middle(1), 50).contains("na morze"));
        Texts.text(Notices.over(HERE.occasion(), HERE, 0));
        assertTrue(Notices.bar(HERE, HERE.begins() + 1, 9, 10).contains("jeszcze 7:59"));
        assertTrue(Notices.bar(HERE, HERE.begins() + 1, 9, 10).contains("do mapy 9/15"));
        assertTrue(Notices.bar(HERE, HERE.begins() - 65, 0, 10).contains("za 1:05"));
        assertTrue(Notices.bar(HERE, HERE.begins(), 0, 90).contains("90 kratek stąd"));
        assertTrue(Notices.bar(HERE, HERE.begins(), 0, 122).contains("122 kratki stąd"));
        assertFalse(Notices.bar(HERE, HERE.begins(), 0, 30).contains("stąd"));
        assertEquals(1, Notices.part(HERE, HERE.begins()));
        assertEquals(0, Notices.part(HERE, HERE.begins() - Almanac.CALL));
    }

    /** The chat lies over the bar of a fight from the third line on. */
    @Test
    void theNewsTakeTwoLinesOfTheChat() {
        // With less than Almanac.WORTH left nobody is told any more, see Almanac.Entry.inTime.
        List<String> when = new ArrayList<>(List.of("trwa jeszcze 8 minut", "trwa jeszcze minutę"));
        for (int second = 1; second <= Almanac.CALL; second++) {
            when.add("za " + Notices.length(second));
        }
        for (Almanac.Spot spot : Almanac.SPOTS) {
            for (Occasion occasion : Occasion.values()) {
                Almanac.Entry entry = new Almanac.Entry(1, occasion, spot);
                Almanac.Entry next = Almanac.entry(1);
                assertTrue(ChatLines.of(Notices.over(occasion, next, 0)) <= 2);
                for (String then : when) {
                    for (int way = 0; way < 8; way++) {
                        double x = spot.x() + 1_288 * Math.sin(way * Math.PI / 4);
                        double z = spot.z() + 1_288 * Math.cos(way * Math.PI / 4);
                        for (String words : List.of(
                                Notices.call(entry, then, x, z),
                                Notices.call(entry, then, spot.x(), spot.z()),
                                Notices.call(entry, then, Lagoon.middle(1), 50),
                                Notices.lewiatan(then, x - spot.x(), z - spot.z(), 107),
                                Notices.lewiatan("właśnie się wynurzył", x - spot.x(), z - spot.z(), 107))) {
                            assertTrue(ChatLines.of(words) <= 2, words);
                        }
                    }
                }
            }
        }
    }

    /** Nobody knew how far the golden shoal reaches: whoever casts beside it is told, and whoever is in it once what it does. */
    @Test
    void anAnglerReadsHowFarAnEventReaches() {
        for (Occasion occasion : Occasion.values()) {
            String inside = Notices.cast(occasion, Almanac.REACH - 1).orElseThrow();
            assertTrue(inside.contains(occasion.hint));
            Texts.text(inside);
            Optional<String> beside = Notices.cast(occasion, Almanac.REACH + 3.2);
            assertEquals(occasion.floats(), beside.isPresent());
            beside.ifPresent(words -> assertTrue(words.contains("3 kratki za nimi"), words));
            assertTrue(Notices.cast(occasion, Almanac.REACH + 60).isEmpty());
            Almanac.Entry entry = LongStream.range(1, 9)
                    .mapToObj(Almanac::entry)
                    .filter(each -> each.occasion() == occasion)
                    .findFirst()
                    .orElseThrow();
            assertEquals(
                    occasion.floats(), Notices.bar(entry, entry.begins(), 0, 12).contains("krąg boi"));
        }
    }
}
