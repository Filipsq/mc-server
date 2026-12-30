package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The way of a new player through the game: every way leads to its end, and nothing is paid twice. */
final class CourseTest {

    private static final Course.Now PIER = new Course.Now(false, true, false, false);
    private static final Course.Now SEA = new Course.Now(false, false, true, true);
    private static final Course.Now SETTLEMENT = new Course.Now(true, false, false, false);
    private static final Course.Now CANAL = new Course.Now(true, false, true, false);

    private static final long PAID =
            Arrays.stream(Course.Step.values()).mapToLong(step -> step.shells).sum();

    private final Random random = new Random(11);

    private static void land(Journal journal, Species species) {
        journal.land(Island.PORT, Fish.of(species, Optional.empty(), 0.1));
        Tasks.settle(journal);
    }

    /** Does what a step asks for, as a player would who can do nothing else, and says where they are then. */
    private Course.Now does(Journal journal, Course.Step step) {
        return switch (step) {
            case POMOST -> {
                land(journal, Species.SLEDZ);
                yield PIER;
            }
            case SPRZEDAZ -> {
                if (Shop.worth(journal) == 0) {
                    land(journal, Species.PLOTKA);
                }
                Shop.sellAll(journal);
                yield PIER;
            }
            case LODKA -> SEA;
            case MYSZKA -> {
                journal.offshore++;
                journal.tussles++;
                land(journal, Species.REKIN);
                yield SEA;
            }
            case OSADA -> SETTLEMENT;
            case DOM -> {
                assertEquals(Shop.Answer.DONE, Aquarium.build(journal));
                yield SETTLEMENT;
            }
            case AKWARIUM -> {
                if (journal.net.isEmpty()) {
                    land(journal, Species.PLOTKA);
                }
                assertTrue(Aquarium.best(journal));
                yield SETTLEMENT;
            }
            case RYBAK, WEDKARZ, SZKUTNIK, KRONIKARZ, ZALOGA, KARCZMARZ -> {
                assertTrue(Course.meet(journal, step));
                yield SETTLEMENT;
            }
            case WYPRAWA -> SEA;
            case ZANETA -> {
                if (!journal.pantry.ready()) {
                    journal.pantry.add(Groundbait.OKRUSZKI, 1);
                }
                journal.pantry.take();
                yield SEA;
            }
            case POLOW -> {
                land(journal, Course.wants(journal, false).orElse(Species.CIERNIK));
                yield SEA;
            }
            case POWROT -> SETTLEMENT;
            case OBIAD -> {
                assertTrue(Tavern.give(journal, 0, random).isPresent());
                yield SETTLEMENT;
            }
            case DZWON -> PIER;
        };
    }

    private static Journal saved(Journal journal) {
        Journal.Read read = Journal.read(journal.write());
        assertFalse(read.damaged());
        return read.journal();
    }

    /** From here to the end; the journal is saved and read again after every step. */
    private List<Course.Step> goesOn(Journal start) {
        Journal journal = start;
        List<Course.Step> all = new ArrayList<>();
        for (int i = 0; i < 60; i++) {
            Optional<Course.Step> next = Course.next(journal);
            if (next.isEmpty()) {
                return all;
            }
            Course.Now now = does(journal, next.get());
            all.addAll(Course.advance(journal, now));
            journal = saved(journal);
        }
        throw new AssertionError("no end: " + Course.next(journal));
    }

    // ---- from the first cast to the bell

    @Test
    void itLeadsFromTheFirstCastToTheBell() {
        Journal journal = new Journal();
        assertEquals(Optional.of(Course.Step.POMOST), Course.next(journal));
        List<Course.Step> done = goesOn(journal);
        List<Course.Step> told = Arrays.stream(Course.Step.values())
                .filter(step -> !step.person())
                .toList();
        assertEquals(told, done, "those who are talked to are told at once");
    }

    @Test
    void theLightsOnlyGoForward() {
        int before = 1;
        for (Course.Step step : Course.Step.values()) {
            int now = step.chapter.number();
            assertTrue(now == before || now == before + 1, step + " jumps from " + before + " to " + now);
            before = now;
        }
        assertEquals(LessonBar.STEPS, before);
    }

    @Test
    void whoIsNewHasNothingAndInTheEndEverything() {
        Journal journal = new Journal();
        assertFalse(Course.homeward(journal));
        assertFalse(Course.bell(journal));
        assertTrue(Course.gift(journal));
        journal.schooling.course().finish();
        assertEquals(Optional.empty(), Course.next(journal));
        assertEquals(List.of(), Course.open(journal));
        assertTrue(Course.bell(journal));
        assertFalse(Course.gift(journal), "whoever knows the game pays for a house");
    }

    /** The lessons are tried from any step: everything before it has been done then, as if somebody had played. */
    @Test
    void aTrialBeginsAtTheStepThatWasAskedFor() {
        for (Course.Step step : Course.Step.values()) {
            Journal journal = new Journal();
            Course.skip(journal, step);
            assertEquals(Optional.of(step), Course.next(journal));
            assertFalse(goesOn(saved(journal)).isEmpty() && !step.person());
        }
    }

    // ---- shells

    /** Everything happens in any order and again and again: the way to the end is open, and nobody is paid twice. */
    @Test
    void whateverHappensNothingIsPaidTwice() {
        for (int player = 0; player < 300; player++) {
            Journal journal = new Journal();
            Set<Course.Step> done = EnumSet.noneOf(Course.Step.class);
            for (int i = 0; i < 40; i++) {
                Course.Step any = Course.Step.values()[random.nextInt(Course.Step.values().length)];
                Course.Now now = switch (any) {
                    case SPRZEDAZ, AKWARIUM, OBIAD, DOM -> SETTLEMENT;
                    case RYBAK, WEDKARZ, SZKUTNIK, KRONIKARZ, ZALOGA, KARCZMARZ -> {
                        long before = journal.purse.shells();
                        boolean first = Course.meet(journal, any);
                        assertEquals(!first, done.contains(any), "met twice: " + any);
                        assertEquals(first ? any.shells : 0, journal.purse.shells() - before);
                        done.add(any);
                        yield CANAL;
                    }
                    default -> does(journal, any);
                };
                if (any == Course.Step.SPRZEDAZ && random.nextBoolean()) {
                    Shop.sellAll(journal);
                }
                for (int again = 0; again < 2; again++) {
                    long before = journal.purse.shells();
                    List<Course.Step> news = Course.advance(journal, now);
                    long due = news.stream().mapToLong(step -> step.shells).sum();
                    assertEquals(due, journal.purse.shells() - before);
                    for (Course.Step step : news) {
                        assertTrue(done.add(step), step + " was done before");
                    }
                }
                if (random.nextInt(4) == 0) {
                    journal = saved(journal);
                }
            }
            goesOn(journal);
        }
    }

    @Test
    void aWholeCourseBringsWhatItSays() {
        Journal journal = new Journal();
        long paid = 0;
        while (Course.next(journal).isPresent()) {
            Course.Step step = Course.next(journal).get();
            long before = journal.purse.shells();
            if (step.person()) {
                Course.meet(journal, step);
                paid += journal.purse.shells() - before;
            } else {
                Course.Now now = does(journal, step);
                before = journal.purse.shells();
                Course.advance(journal, now);
                paid += journal.purse.shells() - before;
            }
        }
        assertEquals(PAID, paid);
        // Enough to look forward to the next boat, and the next one is not given.
        long has = journal.purse.shells();
        assertTrue(has > Boat.LODZ.price / 2, "only " + has);
        assertTrue(has < 3 * Boat.LODZ.price, "too much: " + has);
        assertTrue(journal.rods.contains(Tasks.FIRST_ROD), "all of the first tasks are done on the way");
        assertEquals(Optional.empty(), Tasks.next(journal));
    }

    // ---- the house

    @Test
    void onlyTheFirstHouseIsAPresent() {
        Journal journal = new Journal();
        assertEquals(0, Course.price(journal, Stage.SZOPA));
        assertEquals(Shop.Answer.DONE, Aquarium.build(journal));
        assertEquals(1, journal.home.stage);
        assertTrue(Course.homeward(journal));
        assertEquals(Stage.CHATA.price, Course.price(journal, Stage.CHATA));
        assertEquals(Shop.Answer.POOR, Aquarium.build(journal));

        Journal old = new Journal();
        old.schooling.course().finish();
        assertEquals(Stage.SZOPA.price, Course.price(old, Stage.SZOPA));
        assertEquals(Shop.Answer.POOR, Aquarium.build(old));
    }

    /** The tug sells fish and so does the fisherman: the one from the first fight waits for the aquarium. */
    @Test
    void theFishOfTheFirstFightStaysForTheAquarium() {
        Journal journal = new Journal();
        land(journal, Species.SLEDZ);
        does(journal, Course.Step.SPRZEDAZ);
        does(journal, Course.Step.MYSZKA);
        land(journal, Species.PLOTKA);
        Course.advance(journal, SEA);
        assertEquals(Optional.of(Course.Step.OSADA), Course.next(journal));
        Shop.sellAll(journal);
        assertEquals(1, journal.net.size());
        assertEquals(Species.REKIN.id(), journal.net.getFirst().species());
    }

    // ---- the market and the tavern

    @Test
    void everybodyAtTheMarketCanBeVisitedInAnyOrder() {
        Journal journal = new Journal();
        for (Course.Step step = Course.next(journal).orElseThrow();
                step.chapter != Course.Chapter.RYNEK;
                step = Course.next(journal).orElseThrow()) {
            Course.advance(journal, does(journal, step));
        }
        assertEquals(5, Course.open(journal).size());
        assertTrue(Course.meet(journal, Course.Step.KRONIKARZ));
        assertFalse(Course.meet(journal, Course.Step.KRONIKARZ));
        assertTrue(Course.meet(journal, Course.Step.ZALOGA));
        assertEquals(List.of(Course.Step.RYBAK, Course.Step.WEDKARZ, Course.Step.SZKUTNIK), Course.open(journal));
    }

    @Test
    void theFishForTheCookAreAllDifferentAndThreeTasksEndWithThem() {
        Journal journal = new Journal();
        while (Course.before(journal, Course.Step.POLOW)) {
            Course.Step step = Course.next(journal).orElseThrow();
            Course.advance(journal, does(journal, step));
        }
        Set<Species> all = EnumSet.noneOf(Species.class);
        boolean fights = false;
        while (Course.next(journal).equals(Optional.of(Course.Step.POLOW))) {
            Species species = Course.wants(journal, false).orElseThrow();
            assertTrue(all.add(species), "twice: " + species);
            fights |= Tussle.fights(species.rarity);
            land(journal, species);
            assertEquals(Math.min(all.size(), 5), Course.fish(journal));
            Course.advance(journal, SEA);
        }
        assertEquals(5, all.size());
        assertTrue(fights, "the mouse has to be used again");
        assertTrue(Tavern.ready(journal));
    }

    @Test
    void whoLosesTheFishThatFightsGetsAnotherOne() {
        Journal journal = new Journal();
        land(journal, Species.OKON);
        land(journal, Species.MAKRELA);
        assertEquals(Optional.of(Species.KONIK), Course.wants(journal, false));
        assertEquals(Optional.of(Species.FLADRA), Course.wants(journal, true));
    }

    /** The first dish comes home for nothing, but nobody brings whole holds to the market like that. */
    @Test
    void theWayBackIsFreeForTheFirstDishOnly() {
        Journal journal = new Journal();
        assertTrue(Course.goesFree(journal));
        while (!journal.full()) {
            land(journal, Species.SLEDZ);
        }
        assertTrue(Course.goesFree(journal), "as much as a new player can carry");
        journal.bag = Bag.WIADRO;
        land(journal, Species.SLEDZ);
        assertFalse(Course.goesFree(journal));

        Journal served = new Journal();
        Course.skip(served, Course.Step.DZWON);
        assertFalse(Course.goesFree(served), "the cook has his fish");
        Journal over = new Journal();
        over.schooling.course().finish();
        assertFalse(Course.goesFree(over));
    }

    /** Whoever tries a step stands where it begins: the bell of the port would be done at once in the port. */
    @Test
    void whatHappensInTheSettlementIsTriedThere() {
        for (Course.Step step : Course.Step.values()) {
            boolean there = switch (step) {
                case POMOST, SPRZEDAZ, LODKA, MYSZKA, OSADA, ZANETA, POLOW, POWROT -> false;
                default -> true;
            };
            assertEquals(there, Course.athome(step), step.toString());
        }
    }

    // ---- the file

    @Test
    void aStepTheGameDoesNotKnowAnyMoreDoesNoHarm() {
        Journal journal = new Journal();
        Course.meet(journal, Course.Step.RYBAK);
        String text = journal.write().replace("\"rybak\"", "\"rybak\",\"dawny_krok\",7");
        Journal.Read read = Journal.read(text);
        assertFalse(read.damaged());
        assertTrue(read.journal().schooling.course().has(Course.Step.RYBAK));
        assertEquals(Optional.of(Course.Step.POMOST), Course.next(read.journal()));
    }

    @Test
    void whoeverPlayedBeforeThereWasACourseIsNotTaught() {
        Journal played = new Journal();
        land(played, Species.SLEDZ);
        assertTrue(without(played, "schooling").schooling.course().over());
        assertFalse(without(new Journal(), "schooling").schooling.course().over(), "only looked in once");
    }

    @Test
    void aDamagedFileSendsNobodyBackToSchool() {
        Journal journal = new Journal();
        land(journal, Species.SLEDZ);
        String text = journal.write().replace("\"bites\":0", "\"bites\":\"x\"");
        Journal.Read read = Journal.read(text);
        assertTrue(read.damaged());
        assertTrue(read.journal().schooling.course().over());
    }

    private static Journal without(Journal journal, String part) {
        var json = JsonParser.parseString(journal.write()).getAsJsonObject();
        json.remove(part);
        return Journal.read(json.toString()).journal();
    }
}
