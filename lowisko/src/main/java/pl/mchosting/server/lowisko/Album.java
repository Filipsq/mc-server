package pl.mchosting.server.lowisko;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The fish a player has caught at least once, with the record of each, and the mutations seen. Selling a fish takes
 * nothing out of the album. Mutations are one small collection of their own, never counted for every species.
 */
final class Album {

    /** What a catch changed. */
    record Note(boolean first, boolean best, boolean mutation) {}

    /** The heaviest catch of every species in grams, by {@link Species#id()}. */
    private final Map<Page, Map<String, Integer>> pages = new EnumMap<>(Page.class);

    private final Set<Mutation> mutations = EnumSet.noneOf(Mutation.class);

    Note add(Page of, String species, int grams, Optional<Mutation> mutation) {
        Map<String, Integer> page = pages.computeIfAbsent(of, key -> new LinkedHashMap<>());
        Integer before = page.get(species);
        boolean best = before == null || grams > before;
        if (best) {
            page.put(species, grams);
        }
        return new Note(before == null, best, mutation.isPresent() && mutations.add(mutation.get()));
    }

    /** The species on a page with their records in grams. */
    Map<String, Integer> page(Page page) {
        return Collections.unmodifiableMap(pages.getOrDefault(page, Map.of()));
    }

    Map<String, Integer> page(Island island) {
        return page(Page.of(island));
    }

    int species(Page page) {
        return page(page).size();
    }

    int species(Island island) {
        return species(Page.of(island));
    }

    /** Pages that give luck: all fish but one. */
    int lucky() {
        int lucky = 0;
        for (Page page : Page.values()) {
            if (species(page) >= PageReward.SZCZESCIE.species(page)) {
                lucky++;
            }
        }
        return lucky;
    }

    Set<Mutation> mutations() {
        return Collections.unmodifiableSet(mutations);
    }

    /** Puts back what was saved. */
    void restore(Page page, String species, int grams) {
        pages.computeIfAbsent(page, key -> new LinkedHashMap<>()).merge(species, Math.max(0, grams), Math::max);
    }

    void restore(Mutation mutation) {
        mutations.add(mutation);
    }
}
