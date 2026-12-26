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
        journal.practice = 7_250;
        journal.skills.putAll(Map.of(Skill.ZANETA, 3, Skill.HACZYK, 1));
        journal.golden = 41;
        journal.wishes = 2;
        journal.horn = 1_798_300_000L;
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
        assertEquals(7_250, back.practice);
        assertEquals(Map.of(Skill.ZANETA, 3, Skill.HACZYK, 1), back.skills);
        assertEquals(18, back.value(Skill.ZANETA));
        assertEquals(41, back.golden);
        assertEquals(2, back.wishes);
        assertEquals(1_798_300_000L, back.horn);
        // What was given stays given.
        assertTrue(Tasks.settle(back).isEmpty());
        assertEquals(0, Bait.refresh(back, 20_812));
    }

    /** Journals from before the klaser: nothing that was caught is lost, and nothing is paid for it again. */
    @Test
    void anOldAlbumCountsAsOrdinaryFishAndTheNetShowsTheRest() {
        Journal journal = new Journal();
        journal.land(Island.PORT, "plotka", Rarity.ZWYKLA, 0.5, 300, Optional.empty());
        journal.land(Island.PORT, "okon", Rarity.ZWYKLA, 0.5, 300, Optional.of(Mutation.ZLOTA));
        journal.net.clear();
        journal.land(Island.PORT, "okon", Rarity.ZWYKLA, 0.4, 300, Optional.of(Mutation.WIDMOWA));
        journal.land(
                Island.FIORD,
                "sztabka",
                Rarity.RZADKA,
                4,
                300,
                Optional.of(Mutation.BLYSZCZACA)); // a guest: its page is its own
        Tasks.settle(journal);
        String old = journal.write()
                .replaceAll(",\"klaser\":.*?,\"klaserPaid\":\\{[^}]*}", "")
                .replace("\"fiord\":{\"sztabka\":4000}", "\"fiord\":{}")
                .replace("\"goscie\":{}", "\"goscie\":{\"sztabka\":4000}");
        assertFalse(old.contains("klaser"), old);
        Journal.Read read = Journal.read(old);
        assertFalse(read.damaged());
        Journal back = read.journal();
        assertEquals(Set.of(Version.ZWYKLA), back.album.versions(Species.PLOTKA));
        assertEquals(Set.of(Version.WIDMOWA), back.album.versions(Species.OKON));
        assertEquals(Set.of(Version.BLYSZCZACA), back.album.versions(Species.SZTABKA));
        assertEquals(3, back.album.count());
        assertEquals(3, back.klaser.paid);
        assertTrue(Tasks.settle(back).isEmpty());
        assertEquals(journal.purse, back.purse);
    }

    /** Versions and what was paid for them are apart: whichever of them is lost, nothing is paid twice. */
    @Test
    void aDamagedKlaserNeverPaysTwice() {
        Journal journal = new Journal();
        for (Species species : Species.of(Page.PORT)) {
            for (Version version : Version.values()) {
                journal.land(
                        Island.PORT, Fish.of(species, Optional.ofNullable(version.mutation), new java.util.Random(1)));
            }
        }
        Tasks.settle(journal);
        assertEquals(120, journal.album.count());
        assertEquals(2, journal.klaser.steps);
        for (String broken : new String[] {
            journal.write().replaceFirst("\"klaser\":\\{\"port\":\\{.*?}", "\"klaser\":{\"port\":7"),
            journal.write().replaceFirst("\"klaserPaid\":\\{[^}]*}", "\"klaserPaid\":[]"),
            journal.write().replaceFirst("\"steps\":2", "\"steps\":-3")
        }) {
            Journal.Read read = Journal.read(broken);
            assertTrue(read.damaged(), broken);
            Journal back = read.journal();
            assertEquals(journal.purse, back.purse);
            assertEquals(2, back.klaser.steps);
            assertTrue(back.album.count() >= Island.SPECIES);
            back.net.clear();
            for (Species species : Species.of(Page.PORT)) {
                back.land(Island.PORT, Fish.of(species, Optional.of(Mutation.ZLOTA), new java.util.Random(1)));
            }
            back.caught = journal.caught; // without the order of the fisherman
            Tasks.settle(back);
            assertEquals(journal.purse, back.purse);
        }
    }

    /** Journals from before the tree of skills: what the player had done is worth its levels. */
    @Test
    void anOldJournalGetsItsLevels() {
        Journal journal = played();
        String old = journal.write()
                .replaceAll(",\"practice\":\\d+", "")
                .replaceAll(",\"skills\":\\{[^}]*}", "")
                .replaceAll(",\"(golden|wishes|horn)\":\\d+", "");
        assertFalse(old.contains("practice") || old.contains("skills") || old.contains("horn"), old);
        Journal.Read read = Journal.read(old);
        assertFalse(read.damaged());
        Journal back = read.journal();
        assertEquals(Practice.before(journal), back.practice);
        assertTrue(Practice.level(back.practice) > 1);
        assertEquals(Map.of(), back.skills);
        assertEquals(Practice.level(back.practice) - 1, Skills.points(back));
    }

    /** More steps than levels cannot come from playing. */
    @Test
    void aDamagedTreeIsCutToWhatItCanBe() {
        String saved = played().write().replace("\"zaneta\":3", "\"zaneta\":99");
        Journal back = Journal.read(saved).journal();
        assertTrue(back.level(Skill.ZANETA) <= Skill.ZANETA.most());
        assertTrue(Skills.points(back) >= 0);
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
