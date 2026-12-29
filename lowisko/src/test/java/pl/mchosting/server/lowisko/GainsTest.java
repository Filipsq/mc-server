package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** What the window of the statistics tells is what the game counts with. */
final class GainsTest {

    private static <E> E any(List<E> all, Random random) {
        return all.get(random.nextInt(all.size()));
    }

    /** Somebody with anything one can have, more or less of it. */
    static Journal somebody(Random random) {
        Journal journal = new Journal();
        journal.boat = any(List.of(Boat.values()), random);
        journal.boats.add(journal.boat);
        journal.rod = any(List.of(Rod.values()), random);
        journal.rods.add(journal.rod);
        journal.lure = any(List.of(Lure.values()), random);
        journal.bait = random.nextInt(2) * 10;
        for (Upgrade upgrade : Upgrade.values()) {
            int level = random.nextInt(upgrade.most() + 1);
            if (level > 0) {
                journal.upgrades.put(upgrade, level);
            }
        }
        journal.practice = Practice.begins(random.nextInt(1, 34));
        while (Skills.points(journal) > 0) {
            List<Skill> open = Arrays.stream(Skill.values())
                    .filter(skill -> Skills.open(journal, skill) && !Skills.full(journal, skill))
                    .toList();
            Skills.learn(journal, any(open, random));
        }
        for (Trophy trophy : Trophy.values()) {
            for (int won = random.nextInt(20) - 6; won > 0; won--) {
                journal.trophies.add(trophy);
            }
        }
        for (Animal animal : Animal.values()) {
            if (random.nextBoolean()) {
                journal.companions.add(animal);
            }
        }
        journal.perks = crew(random);
        journal.mates = random.nextInt(7);
        return journal;
    }

    /** What some crew may have bought. */
    static Perks crew(Random random) {
        Map<Perk, Integer> levels = new EnumMap<>(Perk.class);
        for (Perk perk : Perk.values()) {
            levels.put(perk, random.nextInt(perk.most() + 1));
        }
        return new Perks(levels);
    }

    /** The perks of a crew that need company are told to who sails alone, and no longer once they work. */
    @Test
    void whatSleepsWithoutTheCrewIsTold() {
        Journal journal = new Journal();
        journal.perks = new Perks(Map.of(Perk.WIOSLA, 2, Perk.LADOWNIA, 1));
        assertEquals(0, total(journal, Stat.PREDKOSC));
        assertEquals(10, total(journal, Stat.MIEJSCE), "the hold needs nobody");
        assertEquals(
                "Zgrane wiosła (razem z załogą)",
                Gains.more(journal, Stat.PREDKOSC).getFirst());
        journal.mates = 2;
        assertEquals(12, total(journal, Stat.PREDKOSC));
        assertFalse(Gains.more(journal, Stat.PREDKOSC).getFirst().startsWith("Zgrane"));
    }

    private static int total(Journal journal, Stat stat) {
        return Gains.of(journal, stat).total();
    }

    @Test
    void theWindowTellsWhatTheGameCountsWith() {
        Random random = new Random(1);
        for (int i = 0; i < 2_000; i++) {
            Journal journal = somebody(random);
            assertEquals(journal.speed(journal.boat) - 100, total(journal, Stat.PREDKOSC));
            assertEquals(journal.turning(journal.boat) - 100, total(journal, Stat.ZWROTNOSC));
            assertEquals(
                    journal.hold(journal.boat),
                    Math.ceilDiv(journal.boat.hold * (100 + total(journal, Stat.MIEJSCE)), 100));
            assertEquals(journal.luck(), total(journal, Stat.SZCZESCIE));
            assertEquals(Shop.extra(journal), total(journal, Stat.CENA));
            assertEquals(Giant.strength(journal) - 100, total(journal, Stat.SILA));
            assertEquals(
                    1 - total(journal, Stat.ZYLKA) / 100.0,
                    journal.grip(FightLevel.SREDNI).loss(),
                    1e-9);
            assertEquals(Knack.heft(Grounds.of(Reach.MORZE), journal), total(journal, Stat.WAGA));
            assertEquals(Practice.learns(journal, 10_000), 100 * (100 + total(journal, Stat.DOSWIADCZENIE)));
            assertEquals(100 - journal.wait(10_000) / 100.0, total(journal, Stat.BRANIE), 0.51);
            assertEquals(journal.value(Stat.ZALOGA), total(journal, Stat.ZALOGA));
        }
    }

    /** Where nothing is said about it, all sources together are the total. */
    @Test
    void theSourcesMakeUpTheTotal() {
        Random random = new Random(2);
        for (int i = 0; i < 2_000; i++) {
            Journal journal = somebody(random);
            for (Stat stat : Stat.values()) {
                Gains gains = Gains.of(journal, stat);
                assertTrue(gains.sources().stream().allMatch(source -> source.value() > 0), stat + " " + gains);
                assertFalse(
                        gains.bent() && stat != Stat.BRANIE && stat != Stat.SZCZESCIE,
                        stat + " " + journal.boat + " " + gains);
                // What a player reads never promises less than there is.
                if (gains.bent()) {
                    int sum = gains.sources().stream()
                            .mapToInt(Gains.Source::value)
                            .sum();
                    assertTrue(gains.total() < sum, stat + " " + gains);
                }
            }
        }
    }

    /** Everything that is not aboard and would help is named, and everybody finds something for every statistic. */
    @ParameterizedTest
    @EnumSource(Stat.class)
    void thereIsAlwaysSomethingToLookFor(Stat stat) {
        Journal journal = new Journal();
        List<String> more = Gains.more(journal, stat);
        assertFalse(more.isEmpty());
        Arrays.stream(Trophy.values())
                .filter(trophy -> trophy.gives(stat, Grade.ZWYKLE) > 0)
                .findFirst()
                .ifPresent(trophy -> {
                    journal.trophies.add(trophy);
                    assertEquals(more.size() - 1, Gains.more(journal, stat).size());
                    assertEquals(
                            trophy.gives(stat, Grade.ZWYKLE),
                            Gains.of(journal, stat).sources().stream()
                                    .filter(source -> source.label().equals(trophy.label))
                                    .findFirst()
                                    .orElseThrow()
                                    .value());
                });
    }
}
