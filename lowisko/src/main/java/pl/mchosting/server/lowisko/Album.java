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
    private final Map<Island, Map<String, Integer>> pages = new EnumMap<>(Island.class);

    private final Set<Mutation> mutations = EnumSet.noneOf(Mutation.class);

    Note add(Island island, String species, int grams, Optional<Mutation> mutation) {
        Map<String, Integer> page = pages.computeIfAbsent(island, key -> new LinkedHashMap<>());
        Integer before = page.get(species);
        boolean best = before == null || grams > before;
        if (best) {
            page.put(species, grams);
        }
        return new Note(before == null, best, mutation.isPresent() && mutations.add(mutation.get()));
    }

    /** The species of an island with their records in grams. */
    Map<String, Integer> page(Island island) {
        return Collections.unmodifiableMap(pages.getOrDefault(island, Map.of()));
    }

    int species(Island island) {
        return page(island).size();
    }

    /** Pages that give luck: all fish but one. */
    int lucky() {
        int lucky = 0;
        for (Island island : Island.values()) {
            if (species(island) >= PageReward.SZCZESCIE.species) {
                lucky++;
            }
        }
        return lucky;
    }

    Set<Mutation> mutations() {
        return Collections.unmodifiableSet(mutations);
    }

    /** Puts back what was saved. */
    void restore(Island island, String species, int grams) {
        pages.computeIfAbsent(island, key -> new LinkedHashMap<>()).merge(species, Math.max(0, grams), Math::max);
    }

    void restore(Mutation mutation) {
        mutations.add(mutation);
    }
}
