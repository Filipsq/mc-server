package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

final class TrophyTest {

    private static final Path PACK = Path.of("../resourcepack/pack/assets/mchosting");

    private static Journal with(Boat boat, Trophy... won) {
        Journal journal = new Journal();
        journal.boats.add(boat);
        journal.boat = boat;
        for (Trophy trophy : won) {
            journal.trophies.add(trophy);
        }
        return journal;
    }

    private static List<Trophy> hung(Journal journal) {
        return journal.trophies.hung(journal.boat).stream()
                .map(Trophies.Hung::trophy)
                .toList();
    }

    @Test
    void everyBigFishAndEveryIslandHasOne() {
        assertEquals(Giant.values().length + Island.values().length, Trophy.values().length);
        for (Giant giant : Giant.values()) {
            assertEquals(giant, Trophy.of(giant).giant);
        }
        for (Island island : Island.values()) {
            assertEquals(island, Trophy.of(island).island);
        }
    }

    @ParameterizedTest
    @EnumSource(Trophy.class)
    void everyOneHasAModelAndGetsBetter(Trophy trophy) {
        assertTrue(Files.exists(PACK.resolve("items/lowisko/trofeum_" + trophy.id() + ".json")), trophy.id());
        assertEquals(Optional.of(trophy), Trophy.named(trophy.id()));
        for (Trophy.Boon boon : trophy.boons) {
            int before = 0;
            for (Grade grade : Grade.values()) {
                int now = trophy.gives(boon.stat(), grade);
                assertTrue(now > before, trophy + " " + grade);
                before = now;
            }
        }
        assertTrue(Grade.ZWYKLE.needs(trophy) == 1);
        assertTrue(Grade.SREBRNE.needs(trophy) < Grade.ZLOTE.needs(trophy));
    }

    @Test
    void itGetsBetterWithEveryFewWins() {
        Trophies trophies = new Trophies();
        assertEquals(Optional.empty(), trophies.grade(Trophy.ORKA));
        Trophies.Rise first = trophies.add(Trophy.ORKA);
        assertTrue(first.first() && first.better());
        assertEquals(Grade.ZWYKLE, first.grade());
        assertEquals(4, first.left());
        for (int i = 2; i <= 4; i++) {
            assertFalse(trophies.add(Trophy.ORKA).better());
        }
        Trophies.Rise silver = trophies.add(Trophy.ORKA);
        assertTrue(silver.better() && !silver.first());
        assertEquals(Grade.SREBRNE, silver.grade());
        for (int i = 6; i <= 15; i++) {
            trophies.add(Trophy.ORKA);
        }
        assertEquals(Optional.of(Grade.ZLOTE), trophies.grade(Trophy.ORKA));
        assertEquals(0, trophies.add(Trophy.ORKA).left());
    }

    /** A bigger boat has more places, and whoever sails it sees more of their trophies without doing anything. */
    @Test
    void everyBoatShowsAsManyAsItHasPlacesFor() {
        Journal journal = with(Boat.TRATWA, Trophy.TUNCZYK, Trophy.MANTA, Trophy.ORKA);
        assertEquals(List.of(Trophy.TUNCZYK), hung(journal));
        journal.boat = Boat.ZAGLOWKA;
        assertEquals(List.of(Trophy.TUNCZYK, Trophy.MANTA), hung(journal));
        journal.boat = Boat.PIRACKI;
        assertEquals(List.of(Trophy.TUNCZYK, Trophy.MANTA, Trophy.ORKA), hung(journal));
        journal.trophies.order.put(Trophy.ORKA, 0);
        journal.boat = Boat.TRATWA;
        assertEquals(List.of(Trophy.ORKA), hung(journal));
        assertEquals(List.of(Trophy.ORKA, Trophy.MANTA, Trophy.TUNCZYK), journal.trophies.order.all());
        // Nothing happens at a place that does not exist or with one that nobody has won.
        journal.trophies.order.put(Trophy.ORKA, 7);
        journal.trophies.order.put(Trophy.LEWIATAN, 0);
        assertEquals(List.of(Trophy.ORKA, Trophy.MANTA, Trophy.TUNCZYK), journal.trophies.order.all());
    }

    @Test
    void theBoatWaitsForOneThatIsStillOnItsWay() {
        Journal journal = with(Boat.LODZ, Trophy.CZASZKA_PIRATA, Trophy.CZASZKA_KORALOWA);
        Dress hangs = Dress.of(journal, Boat.LODZ);
        assertEquals(Optional.empty(), hangs.coming());
        int gain = journal.trophies.value(Stat.SKRZYNIE, Boat.LODZ);
        journal.trophies.comes(Trophy.CZASZKA_PIRATA);
        // The boat looks different, though the same hangs on it and helps.
        Dress waits = Dress.of(journal, Boat.LODZ);
        assertEquals(Optional.of(Trophy.CZASZKA_PIRATA), waits.coming());
        assertEquals(hangs.trophies(), waits.trophies());
        assertNotEquals(hangs, waits);
        assertEquals(gain, journal.trophies.value(Stat.SKRZYNIE, Boat.LODZ));
        // Another one that arrives changes nothing.
        journal.trophies.arrived(Trophy.CZASZKA_KORALOWA);
        assertEquals(waits, Dress.of(journal, Boat.LODZ));
        journal.trophies.arrived(Trophy.CZASZKA_PIRATA);
        assertEquals(hangs, Dress.of(journal, Boat.LODZ));
    }

    @Test
    void bigBoatsHaveMorePlacesThanSmallOnes() {
        for (Boat boat : Boat.values()) {
            int places = Mount.of(boat).size();
            assertTrue(places >= 1 && places <= 5, boat + " " + places);
            assertTrue(Mount.animals(boat).size() >= 1, boat + "");
        }
        assertEquals(1, Mount.of(Boat.TRATWA).size());
        assertEquals(5, Mount.of(Boat.PIRACKI).size());
    }

    /** What is not hung up gives nothing. */
    @Test
    void trophiesHelpWhereTheyHang() {
        Journal plain = with(Boat.PIRACKI);
        plain.net.clear();
        for (Trophy trophy : Trophy.values()) {
            for (Trophy.Boon boon : trophy.boons) {
                assertEquals(boon.value(Grade.ZWYKLE), with(Boat.TRATWA, trophy).value(boon.stat()), trophy + "");
            }
        }
        assertEquals(
                plain.luck() + 5, with(Boat.PIRACKI, Trophy.CZASZKA_KRYSZTALOWA).luck());
        assertEquals(96, with(Boat.PIRACKI, Trophy.MURENA).wait(100));
        assertEquals(38, with(Boat.PIRACKI, Trophy.SUM_OLBRZYM).hold(Boat.PIRACKI)); // 34 and a tenth of it
        assertEquals(6, with(Boat.PIRACKI, Trophy.SUM_OLBRZYM).hold(Boat.PONTON)); // at least one fish more
        assertEquals(104, with(Boat.PIRACKI, Trophy.TUNCZYK).speed(Boat.PIRACKI), 1e-9);
        assertEquals(110, with(Boat.PIRACKI, Trophy.MANTA).turning(Boat.PIRACKI), 1e-9);
        assertEquals(Might.of(plain) + 2, Might.of(with(Boat.PIRACKI, Trophy.REKIN_MLOT)));
        assertEquals(4, Shop.extra(with(Boat.PIRACKI, Trophy.REKIN_ZAR)));
        assertEquals(108, Practice.learns(with(Boat.PIRACKI, Trophy.PLETWAL), 100));
        assertEquals(
                0.94,
                with(Boat.PIRACKI, Trophy.CZASZKA_WIKINGA)
                        .grip(FightLevel.SREDNI)
                        .loss(),
                1e-9);
        assertEquals(5, Knack.heft(Grounds.of(Reach.MORZE), with(Boat.PIRACKI, Trophy.MEGALODON)));
        Journal hidden = with(Boat.TRATWA, Trophy.MANTA, Trophy.TUNCZYK);
        assertEquals(100, hidden.speed(Boat.TRATWA), 1e-9);
        assertEquals(104, hidden.speed(Boat.ZAGLOWKA), 1e-9);
    }

    @Test
    void trophiesNeverMakeTheBestPlayerUnbeatable() {
        Map<Stat, Integer> most = new EnumMap<>(Stat.class);
        for (Stat stat : Stat.values()) {
            most.put(
                    stat,
                    Arrays.stream(Trophy.values())
                                    .mapToInt(trophy -> trophy.gives(stat, Grade.ZLOTE))
                                    .sum()
                            + Arrays.stream(Animal.values())
                                    .mapToInt(animal -> animal.gives(stat))
                                    .sum());
        }
        // Whatever somebody collects, a wait stays a wait and a loss a loss.
        assertTrue(most.get(Stat.BRANIE) < 50, "" + most);
        assertTrue(Skill.ZYLKA.value(3) + most.get(Stat.ZYLKA) < 80, "" + most);
        assertTrue(most.get(Stat.PARY) <= 25 && most.get(Stat.SKRZYNIE) <= 50, "" + most);
        assertTrue(most.get(Stat.PREDKOSC) <= 40 && most.get(Stat.CENA) <= 40, "" + most);
    }

    @Test
    void theyAreSavedAndDamageCostsOnlyWhatIsDamaged() {
        Journal journal = with(Boat.ZAGLOWKA, Trophy.TUNCZYK, Trophy.TUNCZYK, Trophy.CZASZKA_PIRATA, Trophy.LEWIATAN);
        journal.trophies.order.put(Trophy.LEWIATAN, 0);
        journal.trophies.since = 77;
        Journal.Read read = Journal.read(journal.write());
        assertFalse(read.damaged());
        Trophies back = read.journal().trophies;
        assertEquals(2, back.times(Trophy.TUNCZYK));
        assertEquals(3, back.kinds());
        assertEquals(77, back.since);
        assertEquals(journal.trophies.order.all(), back.order.all());
        // One that the game does not know, one that nobody has won and one that is missing in the order.
        var saved = JsonParser.parseString(journal.write()).getAsJsonObject();
        saved.getAsJsonObject("trophies")
                .add("order", JsonParser.parseString("[\"smok\", \"manta\", \"czaszka_pirata\"]"));
        Journal.Read damaged = Journal.read(saved.toString());
        assertTrue(damaged.damaged());
        assertEquals(
                List.of(Trophy.CZASZKA_PIRATA, Trophy.TUNCZYK, Trophy.LEWIATAN),
                damaged.journal().trophies.order.all());
    }

    /** Whoever won against big fish before there were trophies finds them on their boat. */
    @Test
    void oldWinsBringTrophies() {
        Journal journal = with(Boat.PIRACKI);
        journal.giants.put(Giant.TUNCZYK, 300);
        journal.giants.put(Giant.LEWIATAN, 250_000);
        var saved = JsonParser.parseString(journal.write()).getAsJsonObject();
        saved.remove("trophies");
        saved.remove("animals");
        Journal.Read read = Journal.read(saved.toString());
        assertFalse(read.damaged());
        assertEquals(List.of(Trophy.LEWIATAN, Trophy.TUNCZYK), hung(read.journal()));
        assertEquals(0, read.journal().companions.kinds());
    }

    /** About one bite in 150 brings the first skull of a kind, and nobody waits for ever. */
    @Test
    void skullsComeUpNowAndThen() {
        Random random = new Random(5);
        Journal journal = with(Boat.LODZ);
        int found = 0;
        int longest = 0;
        for (int i = 0; i < 60_000; i++) {
            boolean skull = journal.trophies.bites(Island.PORT, random).isPresent();
            longest = Math.max(longest, journal.trophies.since + 1);
            journal.trophies.landed(skull);
            if (skull) {
                found++;
            }
        }
        assertEquals(1 / 125.0, found / 60_000.0, 1 / 700.0);
        assertTrue(longest <= Trophies.FIRST_SURE, "" + longest);
        journal.trophies.add(Trophy.CZASZKA_PIRATA);
        found = 0;
        for (int i = 0; i < 60_000; i++) {
            boolean skull = journal.trophies.bites(Island.PORT, random).isPresent();
            journal.trophies.landed(skull);
            found += skull ? 1 : 0;
        }
        assertEquals(1 / 240.0, found / 60_000.0, 1 / 1200.0);
        // Another island has another one.
        assertEquals(
                Optional.of(Trophy.CZASZKA_WIKINGA),
                Stream.generate(() -> journal.trophies.bites(Island.FIORD, random))
                        .filter(Optional::isPresent)
                        .findFirst()
                        .orElseThrow());
    }

    /** A chest or a skull is never a fight for which there are no numbers, however rare the fish would have been. */
    @Test
    void whateverComesFromTheBottomCanBePulledUp() {
        for (Rarity rarity : Rarity.values()) {
            Fish fish = Fish.roll(Island.PORT, rarity, new Random(1));
            Knack.Bite plain = Knack.Bite.of(fish, Island.PORT);
            Knack.Bite chest = new Knack.Bite(fish, Optional.empty(), 100, Optional.empty(), true, Island.PORT);
            Knack.Bite skull =
                    new Knack.Bite(fish, Optional.empty(), 0, Optional.of(Trophy.CZASZKA_PIRATA), true, Island.PORT);
            assertEquals(Tussle.fights(rarity), plain.better());
            assertEquals(plain.better(), plain.pulls() == null);
            assertFalse(chest.better() || skull.better());
            assertNotNull(chest.pulls());
            assertNotNull(skull.pulls());
        }
    }

    @Test
    void theStatisticsOfBitesAreAsOftenAsTheySay() {
        Random random = new Random(9);
        Journal gold = with(Boat.PIRACKI);
        for (int i = 0; i < 15; i++) {
            gold.trophies.add(Trophy.KALAMARNICA);
            gold.trophies.add(Trophy.NARWAL);
            gold.trophies.add(Trophy.CZASZKA_PIRATA);
        }
        Knack knack = new Knack();
        int pairs = 0;
        int chests = 0;
        int odd = 0;
        int bites = 60_000;
        for (int i = 0; i < bites; i++) {
            Knack.Bite bite = knack.bite(Island.PORT, gold, random);
            pairs += bite.second().isPresent() ? 1 : 0;
            chests += bite.chest() > 0 ? 1 : 0;
            odd += bite.fish().mutation().isPresent() ? 1 : 0;
        }
        assertEquals(0.10, pairs / (double) bites, 0.01);
        assertEquals(0.014, chests / (double) bites, 0.003);
        int usual = 0;
        for (int i = 0; i < bites; i++) {
            usual += knack.bite(Island.PORT, with(Boat.PIRACKI), random)
                            .fish()
                            .mutation()
                            .isPresent()
                    ? 1
                    : 0;
        }
        assertEquals(1.5, odd / (double) usual, 0.12);
    }
}
