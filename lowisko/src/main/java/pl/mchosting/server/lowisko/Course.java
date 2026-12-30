package pl.mchosting.server.lowisko;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * The way of a new player through the whole game, one thing after another (Fiq 2026-12-29: "wszystko trzeba będzie zrobić,
 * przynajmniej właśnie obgadać z każdym"). What counts is what the {@link Journal} says and where the player is, never a click,
 * so everything can also be done in another way or before its time. Pure: it knows no Bukkit. {@link ArrowLesson} shows the first
 * four steps and {@link TourLesson} all others.
 */
final class Course {

    /** The seven lights at the top of the screen. */
    enum Chapter {
        LOWIENIE,
        MORZE,
        DOM,
        RYNEK,
        WYPRAWA,
        TAWERNA,
        DZWON;

        /** Which light it is, from 1. */
        int number() {
            return ordinal() + 1;
        }
    }

    /** One thing to do. The name in lower case is saved, so it stays. */
    enum Step {
        /** Three fish from the pier. */
        POMOST(Chapter.LOWIENIE, 0),
        /** The fisherman has them. */
        SPRZEDAZ(Chapter.LOWIENIE, 0),
        /** Out on the sea in the own boat. */
        LODKA(Chapter.MORZE, 0),
        /** The first fight. The name is from the time when the mouse decided it. */
        MYSZKA(Chapter.MORZE, 50),
        /** In the settlement, where the own plot is. */
        OSADA(Chapter.DOM, 0),
        /** The first house, which is a present. */
        DOM(Chapter.DOM, 0),
        /** A fish in the aquarium. */
        AKWARIUM(Chapter.DOM, 0),
        RYBAK(Chapter.RYNEK, 30),
        WEDKARZ(Chapter.RYNEK, 30),
        SZKUTNIK(Chapter.RYNEK, 30),
        KRONIKARZ(Chapter.RYNEK, 30),
        /** How one gets a crew; nobody has to found one. */
        ZALOGA(Chapter.RYNEK, 30),
        /** The first order of the cook, which is the reason to sail out again. */
        KARCZMARZ(Chapter.WYPRAWA, 0),
        /** Out of the settlement. */
        WYPRAWA(Chapter.WYPRAWA, 0),
        ZANETA(Chapter.WYPRAWA, 0),
        /** The fish for the cook, every one of a new kind. */
        POLOW(Chapter.WYPRAWA, 0),
        /** Home again from the middle of the sea. */
        POWROT(Chapter.TAWERNA, 0),
        /** The dish is served. */
        OBIAD(Chapter.TAWERNA, 0),
        /** Back at the port, where all began. */
        DZWON(Chapter.DZWON, 200);

        final Chapter chapter;

        /** What it brings; much is paid already by {@link Tasks}. */
        final long shells;

        Step(Chapter chapter, long shells) {
            this.chapter = chapter;
            this.shells = shells;
        }

        String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** Somebody one has to talk to: they say so themselves, see {@link Course#meet}. */
        boolean person() {
            return chapter == Chapter.RYNEK || this == KARCZMARZ;
        }

        private boolean done(Journal journal, Now now) {
            return switch (this) {
                case POMOST -> journal.caught >= FISH || journal.sold > 0;
                case SPRZEDAZ -> journal.sold > 0;
                case LODKA -> journal.offshore > 0 || now.offshore;
                // The float may lie a little nearer to the shore than the boat does.
                case MYSZKA -> journal.tussles > 0 && (journal.offshore > 0 || now.offshore);
                case OSADA -> now.settlement || journal.home.stage > 0;
                case DOM -> journal.home.stage > 0;
                case AKWARIUM -> !journal.home.fish.isEmpty();
                case RYBAK, WEDKARZ, SZKUTNIK, KRONIKARZ, ZALOGA, KARCZMARZ -> false;
                case WYPRAWA -> now.aboard && !now.settlement;
                case ZANETA -> journal.pantry.thrown > 0;
                case POLOW ->
                    journal.tavern.dishes() > 0
                            || Tavern.ready(journal) && journal.album.species(Island.PORT) >= SPECIES;
                case POWROT -> now.settlement;
                case OBIAD -> journal.tavern.dishes() > 0;
                case DZWON -> now.port;
            };
        }
    }

    /**
     * Where the player is.
     *
     * @param settlement in one of the settlements
     * @param port on land in the port
     * @param aboard in a boat
     * @param offshore in a boat, and out where the good fish are
     */
    record Now(boolean settlement, boolean port, boolean aboard, boolean offshore) {}

    /** Fish from the pier; the first of {@link Tasks} wants as many. */
    static final int FISH = 3;

    /** Fish that a new player can carry. */
    private static final int FIRST_ROOM = Bag.TORBA.fish + Boat.TRATWA.holds(0);

    /** Kinds of fish of the port with which the last of {@link Tasks} is done, and the first real rod is there. */
    static final int SPECIES = 7;

    /**
     * What bites for the first dish of the cook: something new every time. The third one fights, so that nobody forgets what the
     * keys are for.
     */
    private static final List<Species> SOUP = List.of(
            Species.OKON,
            Species.MAKRELA,
            Species.KONIK,
            Species.FLADRA,
            Species.DORSZ,
            Species.LESZCZ,
            Species.PLOTKA,
            Species.CIERNIK);

    private Course() {}

    /** The first thing that is not done yet, or empty for somebody who has nothing more to learn. */
    static Optional<Step> next(Journal journal) {
        Progress progress = journal.schooling.course();
        return progress.over
                ? Optional.empty()
                : Arrays.stream(Step.values())
                        .filter(step -> !progress.done.contains(step))
                        .findFirst();
    }

    /** Everything that can be done next: at the market everybody who was not visited yet. */
    static List<Step> open(Journal journal) {
        Step next = next(journal).orElse(null);
        return next == null
                ? List.of()
                : next.chapter != Chapter.RYNEK
                        ? List.of(next)
                        : Arrays.stream(Step.values())
                                .filter(step -> step.chapter == Chapter.RYNEK
                                        && !journal.schooling.course().done.contains(step))
                                .toList();
    }

    /** The step that is done by talking to somebody, if there is one. */
    static Optional<Step> with(Isle.Role role) {
        return switch (role) {
            case RYBAK -> Optional.of(Step.RYBAK);
            case WEDKARZ -> Optional.of(Step.WEDKARZ);
            case SZKUTNIK -> Optional.of(Step.SZKUTNIK);
            case KRONIKARZ -> Optional.of(Step.KRONIKARZ);
            case BOSMAN -> Optional.of(Step.ZALOGA);
            case KARCZMARZ -> Optional.of(Step.KARCZMARZ);
            case GOSPODARZ, PIRAT -> Optional.empty();
        };
    }

    /** Whether a new player is not further than this. */
    static boolean before(Journal journal, Step step) {
        return next(journal).filter(next -> next.compareTo(step) < 0).isPresent();
    }

    /** Marks everything that is done by now and pays for it: call it often, it gives nothing twice. */
    static List<Step> advance(Journal journal, Now now) {
        List<Step> news = new ArrayList<>();
        for (Optional<Step> next = next(journal);
                next.filter(step -> step.done(journal, now)).isPresent();
                next = next(journal)) {
            finish(journal, next.get());
            news.add(next.get());
        }
        return news;
    }

    /**
     * The player talks to somebody.
     *
     * @return true for the first time while they still learn
     */
    static boolean meet(Journal journal, Step person) {
        Progress progress = journal.schooling.course();
        if (progress.over || !person.person() || progress.done.contains(person)) {
            return false;
        }
        if (person == Step.KARCZMARZ) {
            Tavern.first(journal);
        }
        finish(journal, person);
        return true;
    }

    private static void finish(Journal journal, Step step) {
        Progress progress = journal.schooling.course();
        progress.done.add(step);
        journal.purse = journal.purse.plus(step.shells);
        if (step == Step.MYSZKA) {
            keep(journal);
        }
        if (progress.done.size() == Step.values().length) {
            progress.over = true;
        }
    }

    /** The best fish on board gets a star: it is for the aquarium, and neither the tug nor the fisherman may have it. */
    private static void keep(Journal journal) {
        IntStream.range(0, journal.net.size())
                .boxed()
                .max(Comparator.comparingLong(place -> journal.net.get(place).value()))
                .ifPresent(
                        place -> journal.net.set(place, journal.net.get(place).star(true)));
    }

    /** Brings an empty journal to a step as if everything before it had been done: to try the lessons from there. */
    static void skip(Journal journal, Step wanted) {
        for (Step step : Step.values()) {
            if (step == wanted) {
                return;
            }
            switch (step) {
                case POMOST ->
                    List.of(Species.SLEDZ, Species.KRAB, Species.PSTRAG).forEach(fish -> land(journal, fish));
                case SPRZEDAZ -> Shop.sellAll(journal);
                case MYSZKA -> {
                    journal.offshore++;
                    journal.tussles++;
                    land(journal, Species.REKIN);
                }
                case DOM -> Aquarium.build(journal);
                case AKWARIUM -> Aquarium.best(journal);
                case KARCZMARZ -> Tavern.first(journal);
                case ZANETA -> journal.pantry.take();
                case POLOW -> SOUP.stream().limit(Dish.ZUPA.want.count).forEach(fish -> land(journal, fish));
                case OBIAD -> Tavern.give(journal, 0, new Random());
                default -> {}
            }
            finish(journal, step);
            Tasks.settle(journal);
        }
    }

    private static void land(Journal journal, Species species) {
        journal.land(Island.PORT, Fish.of(species, Optional.empty(), 0.1));
    }

    /** What the next stage of the house costs: the first one is a present for whoever still learns. */
    static long price(Journal journal, Stage stage) {
        return gift(journal) ? 0 : stage.price;
    }

    /** Whether the first house waits as a present. */
    static boolean gift(Journal journal) {
        return journal.home.stage == 0 && !journal.schooling.course().over;
    }

    /** Whether the player can go home from everywhere. */
    static boolean homeward(Journal journal) {
        return journal.home.stage > 0;
    }

    /**
     * Whether the way back over the sea costs none of the fish on board: the first dish of the cook is made of them. That holds for
     * as much as fits into the bag and the raft everybody begins with.
     */
    static boolean goesFree(Journal journal) {
        return !journal.schooling.course().over() && journal.tavern.dishes() == 0 && journal.net.size() <= FIRST_ROOM;
    }

    /** Whether a step begins in the settlement: whoever only wants to try it stands there. */
    static boolean athome(Step step) {
        return step.compareTo(Step.DOM) >= 0 && step.compareTo(Step.WYPRAWA) <= 0 || step.compareTo(Step.OBIAD) >= 0;
    }

    /** Whether the player has the bell that brings them back to the port. */
    static boolean bell(Journal journal) {
        return !before(journal, Step.DZWON);
    }

    /** What the cook still waits for: fish on board that go into his first dish, and how many he needs. */
    static int fish(Journal journal) {
        return Tavern.plan(journal).stream().mapToInt(List::size).max().orElse(0);
    }

    /**
     * What takes the hook next while the player fishes for the cook.
     *
     * @param tired whether the one that fights has got away too often: then it comes last
     */
    static Optional<Species> wants(Journal journal, boolean tired) {
        return SOUP.stream()
                .filter(species -> !journal.album.page(Island.PORT).containsKey(species.id()))
                .min(Comparator.comparingInt(
                        species -> tired && species.rarity == Rarity.RZADKA ? SOUP.size() : SOUP.indexOf(species)));
    }

    /** How far somebody is: a part of {@link Schooling}. */
    static final class Progress {

        private final Set<Step> done = EnumSet.noneOf(Step.class);
        private boolean over;

        /** Whether there is nothing more to learn. */
        boolean over() {
            return over;
        }

        boolean has(Step step) {
            return done.contains(step);
        }

        /** Nothing more is told and nothing more is paid. */
        void finish() {
            over = true;
        }

        JsonObject write() {
            JsonObject out = new JsonObject();
            JsonArray names = new JsonArray();
            done.forEach(step -> names.add(step.id()));
            out.add("done", names);
            out.addProperty("over", over);
            return out;
        }

        /**
         * Never throws. Steps that the game does not know any more are left out without a word: they do no harm. Whoever's file
         * does not say whether they still learn does not.
         */
        static Progress read(Journal.Parts in) {
            Progress progress = new Progress();
            for (JsonElement name : in.list("done")) {
                Arrays.stream(Step.values())
                        .filter(step -> name.isJsonPrimitive() && step.id().equals(name.getAsString()))
                        .forEach(progress.done::add);
            }
            progress.over = !in.in.has("over") || in.flag("over");
            return progress;
        }
    }
}
