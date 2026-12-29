package pl.mchosting.server.lowisko;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.ToIntFunction;
import java.util.random.RandomGenerator;

/**
 * The collection of all fish in all versions, the longest goal of the game: which versions were found is in the
 * {@link Album}, this part of the {@link Journal} knows what was paid for them. What was paid is saved apart from what
 * was found, and only ever grows, so that a file that lost one of them never pays anything twice.
 */
final class Klaser {

    /** All fish in all versions; the oldest fish are only one of a kind. */
    static final int ALL = Page.KLASER.stream().mapToInt(page -> page.species).sum() * Version.values().length;

    /** What the whole collection gives, step by step. */
    enum Step {
        PIERWSZE(40, 100, 0, ""),
        SETKA(100, 300, 3, "Zbieracz Ryb"),
        DRUGIE(180, 600, 0, "Łowca Okazów"),
        TRZECIE(280, 1_500, 0, "Kolekcjoner"),
        CZWARTE(400, 4_000, 5, "Znawca Głębin"),
        PIATE(520, 8_000, 0, "Kustosz Morza"),
        CALY(ALL, 40_000, 0, "Mistrz Klasera");

        /** Versions at which it is given. */
        final int versions;

        /** Shells in the port; who knows better waters gets as many times more as their fish are worth. */
        private final long shells;

        /** Luck for good, see {@link Luck}. */
        final int luck;

        /** Empty if there is none. */
        final String title;

        Step(int versions, long shells, int luck, String title) {
            this.versions = versions;
            this.shells = shells;
            this.luck = luck;
            this.title = title;
        }

        long shells(Journal journal) {
            return shells * journal.farthest().worth / 100;
        }

        /** "1 000 muszelek, +3% szczęścia, tytuł: Zbieracz Ryb". */
        String gift(Journal journal) {
            return Words.shells(shells(journal))
                    + (luck > 0 ? ", +" + luck + "% szczęścia" : "")
                    + (title.isEmpty() ? "" : ", tytuł: " + title);
        }
    }

    /**
     * A version caught for the first time.
     *
     * @param species {@link Species#id()}
     * @param paid shells for it
     * @param count how many versions the player had with it
     */
    record Find(String species, Version version, long paid, int count) {}

    /** Shells in the port for a new ordinary fish, by rarity. */
    private static final int[] BASE = {1, 2, 4, 7, 12, 25, 100};

    /**
     * One in this many fish of a kind that is known already comes in a version that is missing, by rarity. Without it
     * nobody would ever see a golden mythic fish: one in fifty thousand is one in a hundred hours. And when so many were
     * landed without anything new, the next one brings it for sure, see {@link #left}.
     */
    private static final int[] HELP = {100, 60, 30, 18, 10, 5, 3};

    /** How many of {@link Step} were given. */
    int steps;

    /** The most versions that were ever paid for. */
    int paid;

    /** Fish landed since the last new version of their kind, by {@link Species#id()}. */
    private final Map<String, Integer> since = new TreeMap<>();

    /** Found since the last look; not saved, because it is paid already. */
    private final List<Find> news = new ArrayList<>();

    static long pays(Rarity rarity, Version version, Island farthest) {
        return (long) BASE[rarity.ordinal()] * version.worth() * farthest.worth / 100;
    }

    /** The fish that bites, now and then in the commonest version that is missing of its kind; see {@link #HELP}. */
    Fish helps(Fish fish, Album album, RandomGenerator random) {
        Set<Version> found = album.versions(fish.species());
        if (found.isEmpty()
                || fish.species().alone()
                || fish.mutation().isPresent()
                        && (left(fish.species()) > 1 || !found.contains(Version.of(fish.mutation())))
                || left(fish.species()) > 1
                        && random.nextInt(HELP[fish.species().rarity.ordinal()]) > 0) {
            return fish;
        }
        return Arrays.stream(Mutation.values())
                .filter(mutation -> !found.contains(Version.of(Optional.of(mutation))))
                .findFirst()
                .map(mutation -> new Fish(fish.species(), fish.kilograms(), Optional.of(mutation)))
                .orElse(fish);
    }

    /** The next missing version of a known fish comes at the latest with so many more of its kind. */
    int left(Species species) {
        return Math.max(1, HELP[species.rarity.ordinal()] - since.getOrDefault(species.id(), 0));
    }

    /** A fish was landed in a version that is known. */
    void again(String species) {
        since.merge(species, 1, Integer::sum);
    }

    /** A version that is new in the album: pays for it. Call it once, right after it was added. */
    void found(Journal journal, String species, Rarity rarity, Version version) {
        since.remove(species);
        int count = journal.album.count();
        long shells = count > paid ? pays(rarity, version, journal.farthest()) : 0;
        paid = Math.max(paid, count);
        journal.purse = journal.purse.plus(shells);
        news.add(new Find(species, version, shells, count));
    }

    /** What was found since this was asked the last time. */
    List<Find> news() {
        List<Find> all = List.copyOf(news);
        news.clear();
        return all;
    }

    /** The step that comes next, or empty when everything was given. */
    Optional<Step> next() {
        return steps < Step.values().length ? Optional.of(Step.values()[steps]) : Optional.empty();
    }

    /** Luck for good from the steps so far. */
    int luck() {
        return given(step -> step.luck);
    }

    private int given(ToIntFunction<Step> what) {
        return Arrays.stream(Step.values()).limit(steps).mapToInt(what).sum();
    }

    /** The best title so far, or empty. */
    Optional<String> title() {
        return Arrays.stream(Step.values())
                .limit(steps)
                .map(step -> step.title)
                .filter(title -> !title.isEmpty())
                .reduce((before, after) -> after);
    }

    JsonObject write() {
        JsonObject out = new JsonObject();
        out.addProperty("steps", steps);
        out.addProperty("paid", paid);
        return out;
    }

    /** What {@link #count} reads: fish since the last new version of their kind. */
    JsonObject counts() {
        JsonObject counts = new JsonObject();
        since.forEach(counts::addProperty);
        return counts;
    }

    /** Never throws; a number that is damaged starts anew. */
    void count(Journal.Parts counts) {
        for (String species : counts.in.keySet()) {
            int landed = (int) counts.whole(species, 0, Integer.MAX_VALUE, 0);
            if (landed > 0) {
                since.put(species, landed);
            }
        }
    }

    /** The versions in the album, page by page. */
    static JsonObject write(Album album) {
        JsonObject pages = new JsonObject();
        for (Page page : Page.values()) {
            JsonObject all = new JsonObject();
            album.versions(page).forEach((species, versions) -> {
                JsonArray found = new JsonArray();
                versions.forEach(version -> found.add(version.id()));
                all.add(species, found);
            });
            pages.add(page.id(), all);
        }
        return pages;
    }

    /**
     * Never throws. A journal from before the klaser has no versions: every fish of its album counts as an ordinary one,
     * and the fish that are still in the net show some more. Call it when the album, its mutations and the net are read.
     *
     * @param versions what {@link #write(Album)} wrote
     * @param given what {@link #write()} wrote
     */
    static Klaser read(Journal journal, Journal.Parts versions, Journal.Parts given) {
        for (Page page : Page.values()) {
            Journal.Parts all = new Journal.Parts(versions.object(page.id()));
            for (Map.Entry<String, JsonElement> fish : all.in.entrySet()) {
                all.all(fish.getKey(), Version.class)
                        .forEach(version -> journal.album.restore(page, fish.getKey(), version));
            }
            versions.repaired += all.repaired;
        }
        for (Catch fish : journal.net) {
            Page page = Arrays.stream(Species.values())
                    .filter(species -> species.id().equals(fish.species()))
                    .findFirst()
                    .map(Species::page)
                    .orElse(Page.of(fish.island()));
            if (journal.album.page(page).containsKey(fish.species())) {
                journal.album.restore(page, fish.species(), Version.of(fish.mutation()));
            }
        }
        journal.album.complete();
        Klaser klaser = new Klaser();
        klaser.steps = (int) given.whole("steps", 0, Step.values().length, 0);
        klaser.paid =
                Math.max(journal.album.count(), (int) given.whole("paid", 0, Integer.MAX_VALUE, journal.album.count()));
        return klaser;
    }
}
