package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class SkillTest {

    private static Journal at(int level) {
        Journal journal = new Journal();
        journal.practice = Practice.begins(level);
        return journal;
    }

    private static List<Skill> open(Journal journal) {
        return Arrays.stream(Skill.values())
                .filter(skill -> Skills.open(journal, skill) && !Skills.full(journal, skill))
                .toList();
    }

    /** Learns as somebody does who likes to click around. */
    private static Journal curious(int level, long seed) {
        Random random = new Random(seed);
        Journal journal = at(level);
        while (Skills.points(journal) > 0) {
            List<Skill> open = open(journal);
            assertFalse(open.isEmpty(), "a point is left and nothing to learn: " + journal.skills);
            assertEquals(Skills.Answer.DONE, Skills.learn(journal, open.get(random.nextInt(open.size()))));
        }
        return journal;
    }

    @Test
    void aBranchIsLearnedFromTheBottom() {
        for (Branch branch : Branch.values()) {
            Journal journal = at(30);
            List<Skill> skills = branch.skills();
            assertEquals(4, skills.size());
            assertEquals(Skills.Answer.CLOSED, Skills.learn(journal, skills.get(1)));
            assertEquals(Skills.Answer.DONE, Skills.learn(journal, skills.get(0)));
            assertEquals(Skills.Answer.DONE, Skills.learn(journal, skills.get(1)));
            assertEquals(Skills.Answer.DONE, Skills.learn(journal, skills.get(2)));
            // The top wants everything below it.
            assertEquals(Skills.Answer.CLOSED, Skills.learn(journal, skills.get(3)));
            assertFalse(Skills.missing(journal, skills.get(3)).isEmpty());
            for (Skill skill : skills.subList(0, 3)) {
                while (!Skills.full(journal, skill)) {
                    assertEquals(Skills.Answer.DONE, Skills.learn(journal, skill));
                }
                assertEquals(Skills.Answer.FULL, Skills.learn(journal, skill));
            }
            assertEquals(Skills.Answer.DONE, Skills.learn(journal, skills.get(3)));
            assertEquals(Skills.Answer.CLOSED, Skills.learn(journal, Skill.KORONA));
        }
    }

    @Test
    void everyLevelBringsOnePointAndTheWholeTreeCanBeLearned() {
        assertEquals(33, Skills.ALL);
        Journal poor = new Journal();
        assertEquals(1, Practice.level(poor.practice));
        assertEquals(Skills.Answer.POOR, Skills.learn(poor, Skill.CHWYT));
        for (int seed = 0; seed < 50; seed++) {
            Journal journal = curious(Skills.ALL + 1, seed);
            for (Skill skill : Skill.values()) assertTrue(Skills.full(journal, skill), skill.label);
            assertEquals(Skills.ALL, Skills.spent(journal));
        }
        Journal more = curious(Skills.ALL + 20, 1);
        assertEquals(0, Skills.points(more), "above the tree a level brings shells, not points");
    }

    @Test
    void aLevelIsNoticedOnceAndBringsPointsOrShells() {
        Journal journal = new Journal();
        int points = 0;
        long shells = 0;
        int level = 1;
        Random random = new Random(4);
        while (Practice.level(journal.practice) < Skills.ALL + 5) {
            Optional<Practice.Rise> rise = Practice.gain(journal, random.nextInt(1, 900));
            int now = Practice.level(journal.practice);
            assertEquals(now > level, rise.isPresent());
            level = now;
            if (rise.isPresent()) {
                assertEquals(now, rise.get().level());
                points += rise.get().points();
                shells += rise.get().shells();
            }
            assertEquals(points, Skills.points(journal));
        }
        assertEquals(Skills.ALL, points);
        assertTrue(shells > 0);
        assertEquals(shells, journal.purse.shells());
    }

    @Test
    void manyLevelsAtOnceLoseNothing() {
        Journal journal = new Journal();
        Practice.Rise rise =
                Practice.gain(journal, (int) Practice.begins(Skills.ALL + 4)).orElseThrow();
        assertEquals(Skills.ALL + 4, rise.level());
        assertEquals(Skills.ALL, rise.points());
        assertTrue(rise.shells() > 0);
    }

    @Test
    void levelsBeginWhereTheStepsEnd() {
        long sum = 0;
        for (int level = 1; level < 60; level++) {
            assertEquals(sum, Practice.begins(level));
            assertEquals(level, Practice.level(sum));
            assertEquals(0, Practice.share(sum));
            sum += Practice.step(level);
            assertEquals(level, Practice.level(sum - 1));
            assertTrue(Practice.share(sum - 1) < 1);
        }
        // The first point comes with the first few fish.
        assertTrue(Practice.begins(2) <= 5 * Practice.fish(Rarity.ZWYKLA, true, false));
        assertTrue(Practice.fish(Rarity.EPICKA, false, true) > Practice.fish(Rarity.EPICKA, false, false));
    }

    @Test
    void theSkillsDoWhatTheirWordsSay() {
        Journal plain = new Journal();
        Journal able = curious(Skills.ALL + 1, 3);
        double field = plain.grip(FightLevel.SREDNI).width();
        assertEquals(field * 1.15, able.grip(FightLevel.SREDNI).width(), 1e-9);
        assertEquals(0.64, able.grip(FightLevel.SREDNI).loss(), 1e-9);
        assertEquals(0.20, able.grip(FightLevel.SREDNI).yank(), 1e-9);
        assertEquals(new Grip(field, 1, 0), plain.grip(FightLevel.SREDNI));
        assertEquals(100, plain.wait(100));
        assertEquals(82, able.wait(100));
        assertEquals(plain.luck() + 15, able.luck());
        assertEquals(Shop.extra(plain) + 9, Shop.extra(able));
        Catch fish = new Catch("x", Island.MIASTO, Rarity.EPICKA, 900, 700, Optional.empty(), false, false);
        assertTrue(Shop.pays(able, fish) > Shop.pays(plain, fish));
    }

    /** What a level does is written with its number; without one the words of the skill say everything. */
    @Test
    void everyLevelSaysWhatItDoes() {
        for (Skill skill : Skill.values()) {
            for (int level = 1; level <= skill.most(); level++) {
                assertEquals(skill.most() == 1, skill.effect(level).isEmpty(), skill.label);
                assertTrue(
                        skill.most() == 1 || skill.effect(level).contains(String.valueOf(skill.value(level))),
                        skill.effect(level));
            }
            assertEquals(0, skill.value(0));
        }
    }

    @Test
    void everySkillHasItsOwnPlaceInTheWindow() {
        Set<Integer> slots = new HashSet<>();
        for (Skill skill : Skill.values()) {
            int slot = SkillWindow.slot(skill);
            assertTrue(slot >= 9 && slot < 45, skill.label + " in " + slot);
            assertTrue(slots.add(slot), skill.label + " shares slot " + slot);
        }
    }

    @Test
    void theWindowCanBePaintedForEveryPlayer() {
        for (int level = 1; level < Skills.ALL + 4; level++) {
            for (long seed = 0; seed < 4; seed++) {
                Journal journal = curious(level, seed);
                // Some have not used their points yet.
                journal.practice = Practice.begins(level + (int) seed) + 30 * seed;
                for (Skill skill : Skill.values()) {
                    SkillWindow.paint(new WindowArt(), journal, skill, seed % 2 == 0);
                }
                SkillWindow.corner(new WindowArt(), journal);
                assertFalse(SkillWindow.under(journal).isEmpty());
                Skill next = SkillWindow.next(journal);
                assertTrue(Skills.spent(journal) == Skills.ALL
                        || Skills.open(journal, next) && !Skills.full(journal, next));
            }
        }
    }

    // ---------------------------------------------------------------- the golden fish

    @Test
    void theGoldenFishComesWithEveryHundredthFish() {
        Journal journal = new Journal();
        for (int i = 0; i < 300; i++) assertFalse(Wish.comes(journal));
        assertEquals(0, journal.golden, "only for those who have learned it");
        journal.skills.put(Skill.RYBKA, 1);
        int came = 0;
        for (int i = 1; i <= 1000; i++) {
            boolean here = Wish.comes(journal);
            assertEquals(i % Wish.EVERY == 0, here);
            came += here ? 1 : 0;
        }
        assertEquals(came, journal.wishes);
    }

    @Test
    void theGoldenFishBringsWhatIsMissingAndTheCommonestFirst() {
        Journal journal = new Journal();
        Rarity last = Rarity.ZWYKLA;
        for (int i = 0; i < Island.SPECIES; i++) {
            assertTrue(Wish.RYBA.possible(journal, Island.FIORD));
            Species species = Wish.missing(journal, Island.FIORD).orElseThrow();
            assertEquals(Island.FIORD, species.island);
            assertTrue(species.rarity.compareTo(last) >= 0);
            last = species.rarity;
            assertTrue(journal.land(Island.FIORD, Fish.of(species, Optional.empty(), new Random(i)))
                    .fish()
                    .first());
        }
        assertFalse(Wish.RYBA.possible(journal, Island.FIORD));
        assertTrue(Wish.RYBA.possible(journal, Island.PORT));
        assertTrue(Wish.MUSZELKI.possible(journal, Island.FIORD));
    }

    @Test
    void wishesGrowWithThePlayer() {
        Journal journal = new Journal();
        long port = Wish.shells(journal);
        int first = Wish.practice(journal);
        journal.sights.add(Island.MIASTO.id());
        journal.practice = Practice.begins(20);
        assertEquals(port * Island.MIASTO.worth / 100, Wish.shells(journal));
        assertEquals(Practice.step(20) / 2, Wish.practice(journal));
        assertTrue(Wish.practice(journal) > first);
    }

    @Test
    void theWindowOfTheGoldenFishCanBePaintedEverywhere() {
        Journal full = new Journal();
        for (Species species : Species.values()) {
            full.land(Island.PORT, Fish.of(species, Optional.empty(), new Random(1)));
        }
        for (Journal journal : List.of(new Journal(), full)) {
            for (Island island : Island.values()) {
                for (Wish wish : Wish.values()) {
                    WishWindow.paint(new WindowArt(), journal, island, wish);
                }
            }
        }
    }

    // ---------------------------------------------------------------- for old journals

    @Test
    void whatWasDoneBeforeThereWereLevelsCounts() {
        Journal journal = new Journal();
        assertEquals(0, Practice.before(journal));
        journal.caught = 200;
        journal.sights.addAll(List.of("wrak_kutra", Island.ZATOKA.id()));
        journal.giants.putAll(Map.of(Giant.TUNCZYK, 300));
        assertEquals(200 * 15 + Practice.SIGHT + Practice.ISLAND + Practice.FIRST_GIANT, Practice.before(journal));
    }
}
