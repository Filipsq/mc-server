package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class JournalTest {

    private static Journal played() {
        Journal journal = new Journal();
        Bait.refresh(journal, 20_812);
        for (int i = 0; i < 16; i++) {
            journal.land(Island.PORT, "ryba" + i, Rarity.ZWYKLA, 0.5 + i, 300, Optional.empty());
        }
        journal.land(Island.PORT, "ryba0", Rarity.ZWYKLA, 0.3, 100, Optional.empty());
        journal.land(Island.ZATOKA, "koralek", Rarity.EPICKA, 12.5, 870, Optional.of(Mutation.LODOWA));
        Shop.sellAll(journal);
        Tasks.settle(journal);
        journal.purse = journal.purse.plus(5000);
        Shop.buy(journal, Rod.PORTOWA);
        Shop.buy(journal, Boat.LODZ);
        Shop.buy(journal, Upgrade.NAPED);
        journal.chart.set(Sea.cell(0, 0));
        journal.chart.set(Sea.CELLS * Sea.CELLS - 1);
        journal.sights.add("wrak_kutra");
        journal.giants.put(Giant.TUNCZYK, 312);
        journal.scales = 2;
        return journal;
    }

    @Test
    void aJournalComesBackAsItWasSaved() {
        Journal journal = played();
        String saved = journal.write();
        Journal.Read read = Journal.read(saved);
        assertFalse(read.damaged());
        assertFalse(read.newer());
        Journal back = read.journal();
        assertEquals(saved, back.write());
        assertEquals(journal.purse, back.purse);
        assertEquals(Rod.PORTOWA, back.rod);
        assertEquals(Set.of(Rod.PATYK, Rod.BAMBUSOWA, Rod.PORTOWA), back.rods);
        assertEquals(Set.of(Boat.TRATWA, Boat.LODZ), back.boats);
        assertEquals(Boat.LODZ, back.boat);
        assertEquals(1, back.level(Upgrade.NAPED));
        assertEquals(journal.chart, back.chart);
        assertEquals(2, back.chart.cardinality());
        assertEquals(Set.of("wrak_kutra"), back.sights);
        assertEquals(Map.of(Giant.TUNCZYK, 312), back.giants);
        assertEquals(2, back.scales);
        assertEquals(journal.net, back.net);
        assertEquals(16, back.album.species(Island.PORT));
        assertEquals(12_500, back.album.page(Island.ZATOKA).get("koralek"));
        assertEquals(Set.of(Mutation.LODOWA), back.album.mutations());
        assertEquals(journal.dry, back.dry);
        assertEquals(journal.paid, back.paid);
        assertEquals(journal.bait, back.bait);
        // What was given stays given.
        assertTrue(Tasks.settle(back).isEmpty());
        assertEquals(0, Bait.refresh(back, 20_812));
    }

    @Test
    void aDamagedPartStartsAnewAndTheRestIsKept() {
        String saved = played().write();
        Journal.Read read = Journal.read(saved.replaceFirst("\"shells\":\\d+", "\"shells\":\"dużo\"")
                .replace("\"rod\":\"portowa\"", "\"rod\":\"zlota_wedka\"")
                .replace("\"caught\":18", "\"caught\":-4"));
        assertEquals(3, read.repaired());
        assertTrue(read.damaged());
        assertFalse(read.unreadable());
        Journal back = read.journal();
        assertEquals(0, back.purse.shells());
        assertEquals(Rod.PORTOWA, back.rod);
        assertEquals(0, back.caught);
        assertEquals(16, back.album.species(Island.PORT));
        assertEquals(Set.of(Boat.TRATWA, Boat.LODZ), back.boats);
        assertEquals(played().net, back.net);
    }

    @Test
    void aDamagedFileNeverPaysARewardTwice() {
        Journal journal = played();
        String saved = journal.write()
                .replace("\"tasks\":3", "\"tasks\":\"trzy\"")
                .replaceFirst("\"paid\":\\{[^}]*\\}", "\"paid\":7")
                .replaceFirst("\"oddities\":\\[[^\\]]*\\]", "\"oddities\":{}");
        Journal.Read read = Journal.read(saved);
        assertEquals(3, read.repaired());
        assertEquals(journal.purse, read.journal().purse);
        assertTrue(Tasks.settle(read.journal()).isEmpty());
        assertEquals(journal.purse, read.journal().purse);
        assertEquals(journal.rods, read.journal().rods);
    }

    @Test
    void aFishOfTheNetThatCannotBeReadDoesNotTakeTheOthersWithIt() {
        Journal journal = played();
        int fish = journal.net.size();
        String saved = journal.write().replaceFirst("\"rarity\":\"zwykla\"", "\"rarity\":\"dziwna\"");
        Journal.Read read = Journal.read(saved);
        assertEquals(fish - 1, read.journal().net.size());
        assertTrue(read.damaged());
    }

    @Test
    void aNetWithNothingButSpecialFishIsSavedWhole() {
        Journal journal = new Journal();
        for (int i = 0; i < Journal.MOST + 20; i++) {
            journal.land(Island.PORT, "plotka", Rarity.ZWYKLA, 0.5, 300, Optional.of(Mutation.LODOWA));
        }
        // Far more than fit, but the player has to decide about every one of them, until there are too many.
        assertEquals(Journal.MOST, journal.net.size());
        assertEquals(20, journal.sold);
        assertTrue(journal.purse.shells() > 0);
        Journal.Read read = Journal.read(journal.write());
        assertFalse(read.damaged());
        assertEquals(journal.net, read.journal().net);
        // An ordinary fish goes first.
        journal.land(Island.PORT, "plotka", Rarity.ZWYKLA, 0.4, 200, Optional.empty());
        assertEquals(Journal.MOST, journal.net.size());
        assertTrue(journal.net.stream().allMatch(Catch::kept));
    }

    @Test
    void anOlderFileWithFewerPartsIsRead() {
        Journal.Read read = Journal.read("{\"version\":1,\"shells\":120,\"rods\":[\"bambusowa\"]}");
        assertFalse(read.damaged());
        assertEquals(120, read.journal().purse.shells());
        assertEquals(Rod.BAMBUSOWA, read.journal().rod);
        assertEquals(Set.of(Boat.TRATWA), read.journal().boats);
        assertEquals(-1, read.journal().baitDay);
    }

    @Test
    void whatANewerGameWroteIsKeptAndWrittenBack() {
        String newer = played().write().replace("\"version\":1", "\"version\":3,\"foki\":{\"imie\":\"Bolek\"}");
        Journal.Read read = Journal.read(newer);
        assertTrue(read.newer());
        assertFalse(read.damaged());
        String again = read.journal().write();
        assertTrue(again.contains("\"foki\":{\"imie\":\"Bolek\"}"), again);
        assertTrue(again.contains("\"version\":3"), again);
    }

    @Test
    void aFileThatIsNotAJournalGivesANewOneAndSaysSo() {
        for (String broken : new String[] {"", "{{{", "[1,2]", "null", "{\"shells\":", "\u0000\u0000"}) {
            Journal.Read read = Journal.read(broken);
            assertTrue(read.unreadable(), broken);
            assertTrue(read.damaged(), broken);
            assertEquals(0, read.journal().purse.shells());
            assertEquals(Rod.PATYK, read.journal().rod);
        }
    }
}
