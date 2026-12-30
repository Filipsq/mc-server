package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Everything that comes from a table fits its place in the windows and can be written with the letters of the pack. */
final class WindowArtTest {

    /** From the picture of the thing to the right edge of the plate. */
    private static final double NAME = 97;

    /** The big plate at the bottom, and how many lines it has above the last one. */
    private static final double PLATE = 150;

    private static final int LINES = 3;

    /** Beside the last rods, to the right edge of the plate. */
    private static final double NOTE = 98;

    private static void fits(WindowArt.Size size, String words, double most) {
        words.codePoints()
                .filter(code -> code != ' ')
                .forEach(code -> assertTrue(
                        WindowArt.knows(size, code), "no letter " + Character.toString(code) + " in " + size));
        double width = WindowArt.width(size, words);
        assertTrue(width <= most, words + " is " + width + " pixels wide, the place has " + most);
    }

    private static void told(String words) {
        List<String> lines = WindowArt.lines(WindowArt.Size.S, words, PLATE);
        assertTrue(lines.size() <= LINES, words);
        lines.forEach(line -> fits(WindowArt.Size.S, line, PLATE));
    }

    @Test
    void namesAndDescriptionsOfAllThingsFit() {
        for (Boat boat : Boat.values()) {
            fits(WindowArt.Size.M, boat.label, NAME);
        }
        for (Upgrade upgrade : Upgrade.values()) {
            fits(WindowArt.Size.M, upgrade.label, NAME);
            told(upgrade.words);
        }
        for (Island island : Island.values()) {
            // The header ends where the shells begin.
            fits(WindowArt.Size.S, island.label, 95);
        }
    }

    /** The two lines under the plate of a rod, a bait or groundbait, with the golden words first. */
    private static void under(String golden, String words) {
        List<Shelf.Line> lines = Shelf.lines(golden, words, WindowArt.WHITE, TackleWindow.LINE);
        assertTrue(lines.size() <= 2, golden + " " + words + " needs " + lines.size() + " lines: " + lines);
        assertEquals(golden.length(), lines.getFirst().golden(), golden + " stands in one line");
        lines.forEach(line -> fits(WindowArt.Size.S, line.words(), TackleWindow.LINE));
    }

    /** The line over the rows of things. */
    private static void header(String left, String right) {
        fits(WindowArt.Size.S, left, PLATE);
        fits(WindowArt.Size.S, right, PLATE - WindowArt.width(WindowArt.Size.S, left) - 4);
    }

    /** Every rod in the hand, in the chest, in the shop and far away. */
    @Test
    void everythingAboutARodFits() {
        for (Rod rod : Rod.values()) {
            fits(WindowArt.Size.M, RodShelf.brief(rod), NAME);
            under(rod.power.label.isEmpty() ? "" : rod.power.label + ".", rod.power.words);
            Journal poor = new Journal();
            Journal rich = new Journal();
            rich.purse = new Purse(9_999_000_000L);
            Journal owner = new Journal();
            owner.rods.addAll(List.of(Rod.values()));
            Journal user = new Journal();
            user.rods.add(rod);
            user.rod = rod;
            for (Journal journal : List.of(poor, rich, owner, user)) {
                for (boolean far : new boolean[] {false, true}) {
                    if (far) for (Island island : Island.values()) journal.sights.add(island.id());
                    RodShelf.Note note = RodShelf.note(journal, rod);
                    fits(WindowArt.Size.S, note.first(), NOTE);
                    fits(WindowArt.Size.S, note.second(), NOTE);
                    header(RodWindow.count(journal), "W ręce: " + RodShelf.brief(journal.rod));
                }
            }
        }
        for (Island island : Island.values()) {
            // On the widest button.
            fits(WindowArt.Size.M, "Dopłyń: " + island.label, 144);
        }
    }

    @Test
    void everythingAboutBaitAndGroundbaitFits() {
        Journal journal = new Journal();
        for (Lure lure : Lure.values()) {
            fits(WindowArt.Size.M, lure.label, NAME);
            under("", lure.words);
            header("Na haczyku: " + lure.label, "");
            for (int bait : new int[] {0, 1, 22, 99}) {
                journal.bait = bait;
                LureWindow.notes(journal).forEach(note -> fits(WindowArt.Size.S, note, PLATE));
            }
        }
        Journal far = new Journal();
        for (Island island : Island.values()) far.sights.add(island.id());
        for (Groundbait kind : Groundbait.values()) {
            fits(WindowArt.Size.M, kind.label, NAME);
            for (Journal one : List.of(journal, far)) {
                under(GroundbaitWindow.best(one, kind) + ".", kind.words);
            }
            header("Rzucasz: " + kind.label, "");
            fits(WindowArt.Size.M, "Najpierw: " + kind.label, 144);
        }
        fits(WindowArt.Size.S, GroundbaitWindow.HELPS, PLATE);
        for (Thrower tool : Thrower.values()) {
            fits(WindowArt.Size.M, tool.label, NAME);
            under("", tool.words);
            fits(WindowArt.Size.S, GroundbaitWindow.flies(tool), PLATE);
            fits(WindowArt.Size.S, GroundbaitWindow.farther(journal.pantry), PLATE);
            fits(WindowArt.Size.M, "Najpierw: " + tool.label, 144);
            journal.pantry.throwers.add(tool);
        }
        for (TackleWindow.Tab tab : TackleWindow.Tab.values()) {
            fits(WindowArt.Size.M, tab.label, 51);
        }
        fits(WindowArt.Size.M, TackleWindow.ELSEWHERE, 90);
    }

    @Test
    void theWordsOfATradeFit() {
        PartnerWindow.WORDS.forEach(line -> fits(WindowArt.Size.S, line, PLATE));
        fits(WindowArt.Size.S, PartnerWindow.limit(Allowance.most(Island.MIASTO)), PLATE);
        for (String nick : List.of("WWWWWWWWWWWWWWWW", "Zosia_2012")) {
            for (BarterWindow.Hint hint : BarterWindow.Hint.values()) {
                fits(WindowArt.Size.S, hint.words(nick, Allowance.most(Island.MIASTO)), PLATE);
            }
        }
        // Beside the shell in front of it.
        fits(WindowArt.Size.M, Window.purse(9_999_000_000L), 48);
    }

    @Test
    void theStepsOfTheShellsGrowWithThePurse() {
        assertEquals(List.of("10", "100", "1 tys.", "10 tys."), steps(0));
        assertEquals(List.of("10", "100", "1 tys.", "10 tys."), steps(99_999));
        assertEquals(List.of("100", "1 tys.", "10 tys.", "100 tys."), steps(100_000));
        // More than this nobody can take in one day anyway.
        assertEquals(List.of("100", "1 tys.", "10 tys.", "100 tys."), steps(Purse.MOST));
    }

    private static List<String> steps(long purse) {
        return LongStream.of(BarterWindow.steps(purse))
                .mapToObj(BarterWindow::step)
                .toList();
    }

    @Test
    void theShipwrightAndThePainterFit() {
        for (int tab = 0; tab <= Boat.Kind.values().length; tab++) {
            fits(WindowArt.Size.M, BoatWindow.shelf(tab), tab == 1 ? 51 : 33);
        }
        for (Boat boat : Boat.values()) {
            for (boolean missing : new boolean[] {true, false}) {
                List<Shelf.Line> told = BoatWindow.told(boat, missing);
                assertTrue(told.size() <= 3, boat.label + ": " + told);
                told.forEach(line -> fits(WindowArt.Size.S, line.words(), PLATE));
            }
            fits(WindowArt.Size.S, Specs.farther(boat).orElse(""), PLATE);
            fits(WindowArt.Size.S, BoatWindow.parts(Keel.parts(boat).size()), PLATE);
            header("Dokąd dopłynie?", "Twoja: " + boat.label);
            for (int coat = 0; coat < Paintwork.COATS; coat++) {
                fits(WindowArt.Size.M, Paintwork.name(boat, coat), 38);
            }
            fits(WindowArt.Size.S, PaintWindow.canvas(boat), PLATE);
        }
        for (Upgrade upgrade : Upgrade.values()) {
            for (int level = 0; level <= upgrade.most(); level++) {
                for (Boat boat : Boat.values()) {
                    // Both stand in one row of the card, and there is some space between them.
                    double words = WindowArt.width(
                            WindowArt.Size.S,
                            BoatWindow.gain(upgrade, boat, level).of());
                    double numbers = WindowArt.width(WindowArt.Size.S, BoatWindow.gains(upgrade, boat, level));
                    assertTrue(words + numbers <= 165 - 68 - 4, upgrade.label + " " + level + " on " + boat.label);
                }
            }
        }
        for (String word : List.of("Do zdobycia", "Pływasz nią", BoatWindow.ELSEWHERE)) {
            fits(WindowArt.Size.M, word, 86);
        }
        for (Island island : Island.values()) {
            fits(WindowArt.Size.S, BoatWindow.brief(island), 34);
        }
        fits(WindowArt.Size.M, "Ze stoczni", 50);
        fits(WindowArt.Size.L, "Malarz łódek", Window.NAME);
        Journal poor = new Journal();
        Journal rich = new Journal();
        rich.purse = new Purse(1_000_000);
        for (Journal journal : List.of(poor, rich)) {
            for (Paint paint : Paint.values()) {
                Optional<Paint> one = Optional.of(paint);
                fits(WindowArt.Size.M, PaintWindow.head(one), PLATE);
                List<String> notes = PaintWindow.notes(journal, one);
                assertTrue(notes.size() <= 2, notes.toString());
                notes.forEach(note -> fits(WindowArt.Size.S, note, PLATE));
            }
            assertTrue(PaintWindow.notes(journal, Optional.empty()).size() <= 2);
        }
        fits(WindowArt.Size.S, "Twoje kolory widzą wszyscy na morzu.", PLATE);
    }

    /** Every kind of help has its cell, and the words about what one still lacks fit the plates of the shops. */
    @Test
    void theStatisticsAreAllThere() {
        assertEquals(List.of(Stat.values()), StatWindow.ORDER.stream().sorted().toList());
        for (Animal animal : Animal.values()) {
            if (animal.island != null) {
                fits(WindowArt.Size.S, "Bywa na wyspie: " + animal.island.label + ".", PLATE);
                fits(WindowArt.Size.S, "Rzadki. Pływa koło " + animal.island.of + ".", PLATE);
            }
        }
        fits(WindowArt.Size.S, "Brakuje Ci " + Words.lacking(9_999_999) + ".", PLATE);
        assertEquals("1 muszelki", Words.lacking(1));
        assertEquals("2 muszelek", Words.lacking(2));
        fits(WindowArt.Size.S, "Zielone: lepsza. Czerwone: gorsza.", PLATE);
    }

    @Test
    void theRacesFitTheirWindow() {
        for (Track track : Track.values()) {
            fits(WindowArt.Size.M, track.label, NAME);
            for (RaceLock lock : RaceLock.values()) {
                if (lock != RaceLock.BEFORE || track != Track.PORT) {
                    fits(WindowArt.Size.S, lock.line(track), NAME);
                }
            }
        }
        Journal journal = new Journal();
        fits(WindowArt.Size.S, RaceWindow.golds(journal), PLATE);
        journal.boats.add(Boat.SCIGACZ);
        fits(WindowArt.Size.S, RaceWindow.golds(journal), PLATE);
        fits(WindowArt.Size.S, "Duch płynie", 50);
        fits(WindowArt.Size.S, RaceWindow.whole("W".repeat(16)), RaceWindow.NAME);
        assertEquals("NajdluzszyNick16", RaceWindow.whole("NajdluzszyNick16"));
    }

    /** The plate has four lines below the name: the words, then what the skill gives, and in the last one also its branch. */
    @Test
    void theTreeOfSkillsFitsItsPlate() {
        for (Skill skill : Skill.values()) {
            fits(WindowArt.Size.M, skill.label, skill.most() > 1 ? 125 : PLATE);
            List<String> words = WindowArt.lines(WindowArt.Size.S, skill.words, PLATE);
            words.forEach(line -> fits(WindowArt.Size.S, line, PLATE));
            double branch = skill.branch
                    .map(each -> WindowArt.width(WindowArt.Size.S, each.label) + 4)
                    .orElse(0.0);
            for (int level = 0; level <= skill.most(); level++) {
                Journal journal = new Journal();
                // With and without points, closed and open.
                for (int points = 0; points < 2; points++) {
                    for (int below = 0; below < 2; below++) {
                        journal.skills.clear();
                        if (below > 0) for (Skill each : Skill.values()) journal.skills.put(each, each.most());
                        journal.skills.put(skill, level);
                        journal.practice = Practice.begins(Math.max(1, Skills.spent(journal)) + points);
                        if (level > 0 && !Skills.open(journal, skill)) {
                            continue; // nobody gets there
                        }
                        List<SkillWindow.Note> notes = SkillWindow.notes(journal, skill);
                        assertTrue(words.size() + notes.size() <= 4, skill.label + " has too much to say");
                        notes.forEach(note -> fits(WindowArt.Size.S, note.words(), PLATE));
                        if (!notes.isEmpty()) {
                            fits(WindowArt.Size.S, notes.getLast().words(), PLATE - branch);
                        }
                        fits(WindowArt.Size.M, SkillWindow.word(journal, skill), 66);
                    }
                }
            }
        }
        fits(WindowArt.Size.S, "Poziom 199", 46);
    }

    @Test
    void theWishesFitTheirRows() {
        Journal rich = new Journal();
        for (Island island : Island.values()) rich.sights.add(island.id());
        rich.practice = Practice.begins(99);
        for (Wish wish : Wish.values()) {
            double brings = Math.max(
                    WindowArt.width(WindowArt.Size.S, "+" + Market.number(Wish.shells(rich))),
                    WindowArt.width(WindowArt.Size.S, "+" + Market.number(Wish.practice(rich)) + " XP"));
            fits(WindowArt.Size.M, wish.label, 83 - (wish == Wish.RYBA ? 25 : brings));
            told(wish.words);
            for (Island island : Island.values()) {
                fits(WindowArt.Size.S, WishWindow.news(rich, wish, island), PLATE);
            }
        }
    }

    /** Every dish that can be ordered, with what it takes and pays, and all that the cook says. */
    @Test
    void theOrdersOfTheTavernFitTheirRows() {
        Journal rich = new Journal();
        rich.tasks = Tasks.First.values().length;
        for (Island island : Island.values()) rich.sights.add(island.id());
        List<Tavern.Order> orders = new ArrayList<>();
        for (Dish dish : Dish.values()) {
            switch (dish.want) {
                case WYSPA ->
                    Stream.of(Island.values())
                            .forEach(island -> orders.add(new Tavern.Order(dish, island, null, false)));
                case GATUNEK ->
                    Stream.of(Species.values())
                            .filter(species -> species.island != null)
                            .forEach(species -> orders.add(new Tavern.Order(dish, species.island, species, false)));
                default -> orders.add(new Tavern.Order(dish, null, null, false));
            }
        }
        for (Tavern.Order order : orders) {
            fits(WindowArt.Size.S, TavernWindow.title(order), TavernWindow.WIDE);
            fits(WindowArt.Size.S, TavernWindow.brief(order), TavernWindow.WIDE);
            assertTrue(TavernWindow.asks(order).size() <= 2);
        }
        fits(WindowArt.Size.S, "+" + Window.purse(9_999_999), TavernWindow.RIGHT - TavernWindow.WORDS - 98);
        fits(WindowArt.Size.M, "Oddaj ryby" + Market.number(9_999_999), 126 - 16);
        for (int stamps = 0; stamps <= Tavern.CARD; stamps++) {
            Journal journal = Journal.read("{\"tavern\": {\"stamps\": " + stamps + ", \"dishes\": 99999}}")
                    .journal();
            for (Tasks.First ignored : Tasks.First.values()) {
                assertTrue(TavernWindow.says(journal).size() <= 4);
                TavernWindow.says(journal).forEach(line -> fits(WindowArt.Size.S, line, PLATE));
                fits(WindowArt.Size.M, TavernWindow.mood(journal), PLATE);
                journal.tasks++;
            }
            Tavern.refresh(journal, 20_814);
            TavernWindow.says(journal).forEach(line -> fits(WindowArt.Size.S, line, PLATE));
            fits(WindowArt.Size.M, TavernWindow.mood(journal), PLATE);
        }
        for (Course.Step step : Course.Step.values()) {
            Journal learner = new Journal();
            Course.skip(learner, step);
            assertTrue(TavernWindow.says(learner).size() <= 4);
            TavernWindow.says(learner).forEach(line -> fits(WindowArt.Size.S, line, PLATE));
        }
        fits(WindowArt.Size.S, NetWindow.COOK, PLATE);
        fits(WindowArt.Size.S, TavernWindow.SOON, TavernWindow.RIGHT - TavernWindow.WORDS);
    }

    @Test
    void theAlbumAndTheKlaserFit() {
        Journal journal = new Journal();
        for (Island island : Island.values()) journal.sights.add(island.id());
        for (Species species : Species.values()) fits(WindowArt.Size.M, species.label, Window.NAME);
        // Nothing caught yet, then a fish of every class of weight, then all versions.
        for (int round = 0; round <= Weight.values().length; round++) {
            for (Page page : Page.KLASER) {
                for (Species species : Species.of(page)) {
                    SpeciesWindow.notes(journal, species).forEach(note -> fits(WindowArt.Size.S, note, PLATE));
                    double share = round == Weight.values().length ? 0 : Weight.values()[round].from / 1000.0 + 0.01;
                    double kilograms = species.lightest + (species.heaviest - species.lightest) * share;
                    journal.album.add(page, species.id(), (int) Math.round(kilograms * 1000), Optional.empty());
                    if (round > 0) {
                        Mutation mutation = Mutation.values()[round % Mutation.values().length];
                        journal.album.add(page, species.id(), 1, Optional.of(mutation));
                    }
                }
            }
        }
        for (Page page : Page.KLASER) {
            fits(WindowArt.Size.S, page.label, 95);
            fits(WindowArt.Size.S, "Cała strona pełna! Tytuł: " + page.title, PLATE);
        }
        for (Version version : Version.values()) {
            fits(WindowArt.Size.S, version.label, 43);
            fits(WindowArt.Size.S, SpeciesWindow.worth(version), 50);
        }
        for (Occasion occasion : Occasion.values()) {
            fits(WindowArt.Size.S, occasion.label, 66);
        }
        for (Klaser.Step step : Klaser.Step.values()) {
            List<String> gift = KlaserWindow.gift(step, journal);
            assertTrue(gift.size() <= LINES, step + " has too much to say");
            gift.forEach(line -> fits(WindowArt.Size.S, line, PLATE));
            fits(WindowArt.Size.S, step.title, 95);
        }
        double here = WindowArt.width(WindowArt.Size.S, "Wersje tutaj: 120 z 120");
        fits(WindowArt.Size.S, KlaserWindow.total(journal).replace("132", "660"), PLATE - here - 4);
    }

    @Test
    void theHouseFitsItsPlates() {
        // A word on the left and a number on the right of the small plate, with some room between them.
        double plate = 68 - 4;
        for (Stage stage : Stage.values()) {
            fits(WindowArt.Size.S, "Ryby" + stage.fish + " z " + stage.fish, plate);
            fits(WindowArt.Size.S, "Bez Ciebie" + stage.minutes + " min", plate);
            fits(WindowArt.Size.M, stage.label, PLATE);
            fits(WindowArt.Size.S, "Zarabiają też do " + HomeWindow.hours(stage.minutes) + " bez Ciebie", PLATE);
            fits(WindowArt.Size.S, "Brakuje " + Words.lacking(stage.price) + ".", PLATE);
        }
        // Thirty of the best fish there are.
        fits(WindowArt.Size.S, "Zarobek" + Aquarium.shown(30 * 2_304) + " na s", plate);
    }

    @Test
    void everyPlotIsOnTheMapAndItsWordsFit() {
        for (int number = 0; number < 2 * Plot.PLACES; number++) {
            Plot plot = new Plot(number);
            fits(WindowArt.Size.S, PlotWindow.boat(plot), PLATE);
            fits(WindowArt.Size.S, PlotWindow.market(plot), PLATE);
            int count = PlotWindow.neighbours(plot).size();
            assertTrue(count == 1 || count == 2, "plot " + plot.label() + " has " + count + " neighbours");
            // A picture the pack does not have at the height of a row would throw.
            for (PlotMap.Look look : PlotMap.Look.values()) {
                PlotMap.paint(new WindowArt(), plot.settlement(), number, other -> look);
                look.explain(new WindowArt(), 13);
            }
        }
        for (String words : List.of("Kup dom", "Przenieś", "dom tutaj", "za darmo", "za 10 min")) {
            fits(WindowArt.Size.L, words, 68);
        }
        fits(WindowArt.Size.S, "Inne wolne", 48);
        fits(WindowArt.Size.S, "Obok mieszka:", 62);
        fits(WindowArt.Size.S, "nikogo nie ma", 62);
        fits(WindowArt.Size.M, "Zamieszkaj właśnie tutaj", PLATE);
        fits(WindowArt.Size.M, "Przeprowadzka jest za darmo", PLATE);
        for (String words : List.of(
                "Ryby i skarby pojadą razem z domem",
                "Dom stoi tu na stałe, nawet bez Ciebie",
                "Budowniczowie jeszcze odpoczywają.")) {
            fits(WindowArt.Size.S, words, PLATE);
        }
    }

    @Test
    void anyPurseFitsTheCorner() {
        assertEquals("999 999", Window.purse(999_999).replace('\u00a0', ' '));
        assertEquals("2,2 mln", Window.purse(2_289_999));
        for (long shells : new long[] {999_999, 88_888_888, 100_000_000, 9_999_999_999L}) {
            fits(WindowArt.Size.M, Window.purse(shells), 42);
        }
    }

    @Test
    void everyFishHasItsOwnCard() {
        for (Page page : Page.values()) {
            assertEquals(
                    page.species,
                    IntStream.range(0, page.species)
                            .map(fish -> PageWindow.place(page, fish))
                            .filter(place -> place >= 0 && place < 24)
                            .distinct()
                            .count());
        }
    }

    @Test
    void theLongestPricesFitTheirButton() {
        long most = 0;
        for (Rod rod : Rod.values()) most = Math.max(most, rod.price);
        for (Boat boat : Boat.values()) most = Math.max(most, boat.price);
        for (Upgrade upgrade : Upgrade.values()) most = Math.max(most, upgrade.price(upgrade.most()));
        assertTrue(most >= 100_000);
        fits(WindowArt.Size.M, "Kup" + Market.number(9_999_999), 80);
        fits(WindowArt.Size.L, "+" + Market.number(999_999_999), 145);
    }

    @Test
    void polishNumbersOfThings() {
        assertEquals("1 muszelka", Words.shells(1));
        assertEquals("3 muszelki", Words.shells(3));
        assertEquals("12 muszelek", Words.shells(12));
        assertEquals("22 muszelki", Words.shells(22));
        assertEquals("25 muszelek", Words.shells(25));
        assertEquals("1 ryba", Words.fish(1));
        assertEquals("4 ryby", Words.fish(4));
        assertEquals("112 ryb", Words.fish(112));
    }
}
