package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class AnimalIncomeTest {

    @ParameterizedTest
    @CsvSource({
        "LAKA, 1",
        "LAS, 4",
        "SAWANNA, 16",
        "PUSTYNIA, 64",
        "DZUNGLA, 256",
        "BAGNO, 1024",
        "GRZYBY, 4096",
        "TAJGA, 16384",
        "SZCZYTY, 65536",
        "TUNDRA, 262144",
        "JASKINIE, 1048576",
        "GLEBINY, 4194304",
        "KARMAZYNOWY, 16777216",
        "WYPACZONY, 67108864",
        "DOLINA_DUSZ, 268435456",
        "END, 1073741824"
    })
    void zoneBaseIncomeIsFourToTheZoneNumber(Zone zone, long income) {
        assertEquals(income, zone.baseIncome());
    }

    @ParameterizedTest
    @CsvSource({
        "KURCZAK, 1",
        "SWINIA, 1",
        "OWCA, 2",
        "KROWA, 3",
        "KROLIK, 6",
        "LIS, 4",
        "WILK, 7",
        "PSZCZOLA, 20",
        "ENDERMIT, 1073741824",
        "ENDERMAN, 1932735283",
        "SHULKER, 5368709120"
    })
    void speciesIncomeIsZoneBaseTimesItsShare(Species species, long income) {
        assertEquals(income, species.income());
    }

    @ParameterizedTest
    @EnumSource(Species.class)
    void everySpeciesEarnsAtLeastOne(Species species) {
        assertTrue(species.income() >= 1);
    }

    @ParameterizedTest
    @EnumSource(Zone.class)
    void rareAnimalOfZoneEarnsMostAndAppearsLeast(Zone zone) {
        List<Species> species = Species.in(zone);
        Species rare = species.getLast();
        assertTrue(rare.isRareKind());
        assertEquals(1, species.stream().filter(Species::isRareKind).count());
        long best = species.stream().mapToLong(Species::income).max().orElseThrow();
        int least = species.stream().mapToInt(Species::weight).min().orElseThrow();
        assertEquals(best, rare.income());
        assertEquals(least, rare.weight());
    }

    @Test
    void nextZoneEarnsMoreThanTheOneBefore() {
        Zone[] zones = Zone.values();
        for (int i = 0; i + 1 < zones.length; i++) {
            long cheapest = cheapestIncome(zones[i]);
            long nextCheapest = cheapestIncome(zones[i + 1]);
            assertTrue(nextCheapest > cheapest, zones[i + 1] + " earns " + nextCheapest + " against " + cheapest);
        }
    }

    private static long cheapestIncome(Zone zone) {
        return Species.in(zone).stream().mapToLong(Species::income).min().orElseThrow();
    }

    @ParameterizedTest
    @CsvSource({"KURCZAK, 3", "SWINIA, 4", "OWCA, 6", "KROWA, 7", "KROLIK, 19", "LIS, 2", "WILK, 3", "PSZCZOLA, 9"})
    void spawnOddsAreOneInN(Species species, long odds) {
        assertEquals(odds, species.spawnOdds());
    }

    @ParameterizedTest
    @CsvSource({
        "ZWYKLY, 1, 1",
        "DUZY, 2, 5",
        "WIELKI, 4, 25",
        "OGROMNY, 10, 150",
        "OLBRZYMI, 30, 1000",
        "KOLOSALNY, 100, 10000",
        "TYTANICZNY, 300, 100000"
    })
    void sizeMultiplierAndOdds(Size size, long multiplier, long odds) {
        assertEquals(multiplier, size.multiplier());
        assertEquals(odds, size.odds());
    }

    @ParameterizedTest
    @CsvSource({
        "ZWYKLY, 1, 1",
        "SREBRNY, 2, 8",
        "ZLOTY, 5, 50",
        "SZMARAGDOWY, 15, 400",
        "DIAMENTOWY, 50, 3000",
        "NETHERYTOWY, 200, 25000",
        "TECZOWY, 1000, 200000",
        "GWIEZDNY, 4000, 1500000",
        "MIEDZIANY, 3, 22",
        "RUBINOWY, 9, 150",
        "SZAFIROWY, 100, 9000",
        "ZORZOWY, 10000, 4500000",
        "PUSTKOWY, 80000, 80000000",
        "GALAKTYCZNY, 25000, 10000000"
    })
    void finishMultiplierAndOdds(Finish finish, long multiplier, long odds) {
        assertEquals(multiplier, finish.multiplier());
        assertEquals(odds, finish.odds());
    }

    @Test
    void eachSizeAndFinishIsRarerAndWorthMoreThanTheOneBefore() {
        Size[] sizes = Size.values();
        for (int i = 1; i < sizes.length; i++) {
            assertTrue(sizes[i].multiplier() > sizes[i - 1].multiplier());
            assertTrue(sizes[i].odds() > sizes[i - 1].odds());
        }
        Finish[] finishes = Finish.values();
        for (int i = 1; i < finishes.length; i++) {
            assertTrue(finishes[i].multiplier() > finishes[i - 1].multiplier());
            assertTrue(finishes[i].odds() > finishes[i - 1].odds());
        }
    }

    @Test
    void specimenIncomeSellValueOddsAndRarity() {
        Specimen cow = new Specimen(Species.KROWA, Size.WIELKI, Finish.ZLOTY);
        assertEquals(60, cow.income().longValueExact());
        assertEquals(1800, cow.sellValue().longValueExact());
        assertEquals(1250, cow.odds());
        assertEquals(Rarity.EPICKI, cow.rarity());

        Specimen chicken = new Specimen(Species.KURCZAK, Size.ZWYKLY, Finish.ZWYKLY);
        assertEquals(1, chicken.income().longValueExact());
        assertEquals(30, chicken.sellValue().longValueExact());
        assertEquals(Rarity.POSPOLITY, chicken.rarity());

        Specimen shulker = new Specimen(Species.SHULKER, Size.TYTANICZNY, Finish.GALAKTYCZNY);
        assertEquals(40265318400000000L, shulker.income().longValueExact());
        assertEquals(1000000000000L, shulker.odds());
        assertEquals(Rarity.WIECZNY, shulker.rarity());
    }

    @Test
    void everySpecimenEarnsSomethingAndSellsForAtLeastItsIncome() {
        for (Species species : Species.values()) {
            for (Size size : Size.values()) {
                for (Finish finish : Finish.values()) {
                    Specimen specimen = new Specimen(species, size, finish);
                    assertTrue(specimen.income().longValueExact() > 0, specimen.displayName());
                    assertTrue(
                            specimen.sellValue().longValueExact()
                                    >= specimen.income().longValueExact(),
                            specimen.displayName());
                }
            }
        }
    }
}
