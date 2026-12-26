package pl.mchosting.server.lowisko;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The fish a player has caught at least once: the record of each and every {@link Version} of it that was seen, which
 * is the collection of the {@link Klaser}. Selling a fish takes nothing out of the album. A fish that is known always
 * has at least one version.
 */
final class Album {

    /** What a catch changed. */
    record Note(boolean first, boolean best, boolean mutation, boolean version) {}

    /** The heaviest catch of every species in grams, by {@link Species#id()}. */
    private final Map<Page, Map<String, Integer>> pages = new EnumMap<>(Page.class);

    private final Map<Page, Map<String, Set<Version>>> versions = new EnumMap<>(Page.class);

    /** Mutations of which any fish was ever caught. */
    private final Set<Mutation> mutations = EnumSet.noneOf(Mutation.class);

    Note add(Page of, String species, int grams, Optional<Mutation> mutation) {
        Map<String, Integer> page = pages.computeIfAbsent(of, key -> new LinkedHashMap<>());
        Integer before = page.get(species);
        boolean best = before == null || grams > before;
        if (best) {
            page.put(species, grams);
        }
        return new Note(
                before == null,
                best,
                mutation.isPresent() && mutations.add(mutation.get()),
                found(of, species).add(Version.of(mutation)));
    }

    private Set<Version> found(Page page, String species) {
        return versions.computeIfAbsent(page, key -> new LinkedHashMap<>())
                .computeIfAbsent(species, key -> EnumSet.noneOf(Version.class));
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

    /** The versions of the fish of a page. */
    Map<String, Set<Version>> versions(Page page) {
        return Collections.unmodifiableMap(versions.getOrDefault(page, Map.of()));
    }

    /** The versions of one fish, none if it was never caught. */
    Set<Version> versions(Species species) {
        return Collections.unmodifiableSet(versions(species.page()).getOrDefault(species.id(), Set.of()));
    }

    /** How many fish of a page were caught in this version. */
    int count(Page page, Version version) {
        return (int) versions(page).values().stream()
                .filter(found -> found.contains(version))
                .count();
    }

    /** All versions on a page together. */
    int count(Page page) {
        return versions(page).values().stream().mapToInt(Set::size).sum();
    }

    /** All versions of all fish. */
    int count() {
        int count = 0;
        for (Page page : Page.values()) {
            count += count(page);
        }
        return count;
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

    /** Puts back a version; a fish whose record was lost is known again with the lightest one there is. */
    void restore(Page page, String species, Version version) {
        found(page, species).add(version);
        pages.computeIfAbsent(page, key -> new LinkedHashMap<>()).putIfAbsent(species, 1);
    }

    void restore(Mutation mutation) {
        mutations.add(mutation);
    }

    /** What was caught before versions were counted, or lost them, counts as the ordinary one. */
    void complete() {
        pages.forEach((page, all) -> all.keySet().forEach(species -> {
            if (found(page, species).isEmpty()) {
                found(page, species).add(Version.ZWYKLA);
            }
        }));
    }
}
