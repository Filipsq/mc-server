package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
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
        Shop.star(journal, journal.net.getFirst());
        Shop.sellAll(journal);
        journal.offshore = 12;
        journal.tussles = 7;
        journal.chartHidden = true;
        journal.pantry.add(Groundbait.KONFETTI, 4);
        journal.pantry.chosen = Groundbait.KONFETTI;
        journal.pantry.take();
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
        journal.rights.turn(Rights.Doing.STEROWAC, Kin.ZALOGA);
        journal.dues.founds(new UUID(7, 9), Crew.PRICE);
        journal.dues.gives(new UUID(7, 9), 450);
        journal.dues.earns(30, 20_812);
        journal.dues.dinghy = 1_798_300_900L;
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
        assertEquals(List.of(true, true), back.net.stream().map(Catch::star).toList());
        assertEquals(3, back.pantry.left(Groundbait.KONFETTI));
        assertEquals(12, back.offshore);
        assertEquals(7, back.tussles);
        assertTrue(back.chartHidden);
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
        assertEquals(Rights.Answer.TAK, back.rights.of(Rights.Doing.STEROWAC, Kin.ZALOGA));
        assertEquals(Map.of(new UUID(7, 9), new Dues.Sum(450, 1_500, false)), back.dues.sums());
        assertEquals(1_798_300_900L, back.dues.dinghy);
        // What was given stays given.
        assertTrue(Tasks.settle(back).isEmpty());
        assertEquals(0, Bait.refresh(back, 20_812));
    }

    /** The heaviest, the rarest and the best fought fish there can be. */
    @Test
    void everyFishThatCanBeCaughtIsReadBack() {
        Journal journal = new Journal();
        journal.rod = Rod.LEWIATANA;
        for (Species species : Species.values()) {
            for (Weight weight : Weight.values()) {
                double share = weight.to() / (double) Weight.WHOLE;
                double kilograms = species.lightest + (species.heaviest - species.lightest) * share;
                Optional<Mutation> mutation = species.alone() ? Optional.empty() : Optional.of(Mutation.WIDMOWA);
                journal.net.clear();
                journal.land(Island.MIASTO, new Fish(species, kilograms, mutation), Tussle.TOP);
                Journal.Read read = Journal.read(journal.write());
                assertFalse(read.damaged(), species + " " + weight);
                assertEquals(journal.net, read.journal().net);
                assertEquals(
                        journal.album.page(species.page()), read.journal().album.page(species.page()));
                assertEquals(weight.to(), journal.net.getFirst().share(), 1, species + " " + weight);
            }
        }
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
                .replace("\"tasks\":" + Tasks.First.values().length, "\"tasks\":\"trzy\"")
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

    /** Before there were bags a net held hundreds of fish, without stars, and there were three first tasks. */
    @Test
    void fishFromBeforeTheBagsAreAllStillThere() {
        Journal journal = played();
        journal.net.clear();
        for (int i = 0; i < 300; i++) {
            boolean golden = i % 3 == 0;
            journal.net.add(new Catch(
                    "plotka",
                    Island.PORT,
                    Rarity.ZWYKLA,
                    500,
                    300,
                    golden ? Optional.of(Mutation.ZLOTA) : Optional.empty(),
                    false,
                    false));
        }
        journal.tasks = Tasks.BEFORE;
        String old = journal.write()
                .replace("\"version\":" + Journal.VERSION, "\"version\":1")
                .replaceAll(",\"star\":(true|false)", "")
                .replaceAll(",\"bag\":.*}$", "}");
        assertFalse(old.contains("groundbait") || old.contains("star\":") || old.contains("offshore"), old);
        Journal.Read read = Journal.read(old);
        assertFalse(read.damaged());
        assertEquals(journal.net, read.journal().net);
        assertFalse(read.journal().chartHidden, "everybody sees the small map until they put it away");
        assertEquals(Bag.TORBA, read.journal().bag);
        assertEquals(Optional.empty(), Tasks.next(read.journal()));
        assertEquals(Tasks.GIFT, read.journal().pantry.left(Groundbait.OKRUSZKI));
        // They can be sold, but a new one finds no room before that.
        Journal back = read.journal();
        assertTrue(back.full());
        int before = back.net.size();
        Journal.Haul haul = back.land(Island.PORT, "okon", Rarity.EPICKA, 5, 500, Optional.empty());
        assertTrue(haul.gone().isPresent() && !haul.lost());
        assertEquals(before, back.net.size());
        assertEquals(200, Shop.sellAll(back).sold());
        // The gift comes once.
        assertEquals(Tasks.GIFT, Journal.read(back.write()).journal().pantry.left(Groundbait.OKRUSZKI));
    }

    @Test
    void theBagTheGroundbaitAndTheEndOfAVoyageAreSaved() {
        Journal journal = new Journal();
        journal.bag = Bag.SKRZYNKA;
        journal.offshore = 41;
        journal.left = Optional.of(new Journal.Place(-512, 77));
        journal.pantry.add(Groundbait.KULE, 7);
        journal.pantry.add(Groundbait.OKRUSZKI, 200);
        journal.pantry.chosen = Groundbait.KULE;
        journal.pantry.throwers.addAll(List.of(Thrower.PROCA, Thrower.RAKIETA));
        journal.pantry.thrower = Thrower.PROCA;
        journal.pantry.take();
        Journal.Read read = Journal.read(journal.write());
        assertFalse(read.damaged());
        Journal back = read.journal();
        assertEquals(Bag.SKRZYNKA, back.bag);
        assertEquals(41, back.offshore);
        assertEquals(Optional.of(new Journal.Place(-512, 77)), back.left);
        assertEquals(6, back.pantry.left(Groundbait.KULE));
        assertEquals(Pantry.MOST, back.pantry.left(Groundbait.OKRUSZKI));
        assertEquals(Groundbait.KULE, back.pantry.chosen);
        assertEquals(Thrower.PROCA, back.pantry.thrower);
        assertEquals(Set.of(Thrower.REKA, Thrower.PROCA, Thrower.RAKIETA), back.pantry.throwers);
        assertEquals(1, back.pantry.thrown);
        journal.left = Optional.of(new Journal.Place(-512, 77, Optional.of(Boat.KUTER), -135));
        assertEquals(journal.left, Journal.read(journal.write()).journal().left);
        // What cannot be read starts anew and takes nothing else with it.
        for (String[] broken : new String[][] {
            {"\"skrzynka\"", "\"worek\""}, {"\"kule\":6", "\"kule\":-1"}, {"\"x\":-512", "\"x\":99999"}
        }) {
            Journal.Read half = Journal.read(journal.write().replace(broken[0], broken[1]));
            assertTrue(half.damaged(), broken[1]);
            assertEquals(41, half.journal().offshore);
            assertEquals(Pantry.MOST, half.journal().pantry.left(Groundbait.OKRUSZKI));
        }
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
        String newer = played().write()
                .replace("\"version\":" + Journal.VERSION, "\"version\":3,\"foki\":{\"imie\":\"Bolek\"}");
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
