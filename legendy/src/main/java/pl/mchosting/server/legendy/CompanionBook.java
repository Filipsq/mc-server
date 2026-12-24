package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/**
 * The collection of companions without Bukkit: whom the player has and in which order, who could come onto the team and
 * what that changes, the album of all, and where an undiscovered one hatches.
 */
final class CompanionBook {
    private CompanionBook() {}

    /** Companions on one page of the collection (four rows of three) and of the album (five rows). */
    static final int PAGE = 12, ALBUM_PAGE = Roster.GROUP;

    /** Pages of the album: the first fifteen companions, the ten regions and the ultimate ones. */
    static final int ALBUM_PAGES = pages(Roster.NAMES.length, ALBUM_PAGE);

    /** The companions of the player that have an element ({@code null}: all of them), the strongest first. */
    static List<Integer> owned(Roster r, Affinity element) {
        return IntStream.range(0, Roster.NAMES.length)
                .boxed()
                .filter(id -> r.owns(id) && (element == null || element.in(id)))
                .sorted(Comparator.comparingInt(r::power).reversed().thenComparingInt(id -> id))
                .toList();
    }

    /** The collection as the player looks at it: the team in its order, then all others. */
    static List<Integer> mine(Roster r, Affinity element) {
        List<Integer> ids = new ArrayList<>(r.team);
        ids.removeIf(id -> element != null && !element.in(id));
        for (int id : owned(r, element)) if (!r.team.contains(id)) ids.add(id);
        return ids;
    }

    /** Those with a copy to give away. */
    static List<Integer> spare(Roster r, Affinity element) {
        return owned(r, element).stream().filter(id -> r.copies[id] > 0).toList();
    }

    /** Somebody who could come onto the team, and how much stronger that makes it. */
    record Choice(int hero, int gain) {}

    /**
     * Who could come onto the team in place of {@code out} (-1: onto a free place), the one who helps it most first.
     */
    static List<Choice> choices(Roster r, int out, Affinity element) {
        // Sorted by the change, and by the power where that is the same.
        return owned(r, element).stream()
                .filter(id -> !r.team.contains(id))
                .map(id -> new Choice(id, r.gain(id, out)))
                .sorted(Comparator.comparingInt(Choice::gain).reversed())
                .toList();
    }

    static int pages(int count, int each) {
        return Math.max(1, (count + each - 1) / each);
    }

    /** What stands on {@code page} (from 0) with {@code each} on every one. */
    static <T> List<T> page(List<T> all, int page, int each) {
        return all.subList(Math.min(page * each, all.size()), Math.min((page + 1) * each, all.size()));
    }

    /** The companions on a page of the album. */
    static List<Integer> album(int page) {
        return IntStream.range(page * ALBUM_PAGE, Math.min((page + 1) * ALBUM_PAGE, Roster.NAMES.length))
                .boxed()
                .toList();
    }

    /** How many of these companions the player has. */
    static int found(Roster r, Collection<Integer> ids) {
        return (int) ids.stream().filter(r::owns).count();
    }

    /** Where to hatch a companion: the first egg that can give it, and its chance there in thousandths of a percent. */
    record Source(int egg, int chance) {
        /** The dungeon whose first clear opens the egg (0 = open from the start). */
        int dungeon() {
            return egg / 2;
        }
    }

    /** The egg of the hatchery that gives the companion, or null for an ultimate one ({@link UltimateEgg}). */
    static Source source(int hero) {
        Source best = null;
        for (int egg = 0; egg < 100; egg++) {
            int[] pool = Atlas.pool(egg);
            for (int i = 0; i < pool.length; i++)
                if (pool[i] == hero) {
                    int chance = Atlas.weights(egg)[i];
                    if (best == null || egg / 2 < best.egg() / 2 || egg / 2 == best.egg() / 2 && chance > best.chance())
                        best = new Source(egg, chance);
                }
        }
        return best;
    }

    /** A chance in thousandths of a percent written for players, e.g. 14%, 0,9%, 0,001%. */
    static String percent(int chance) {
        if (chance % 1000 == 0) return chance / 1000 + "%";
        if (chance >= 100)
            return String.format(java.util.Locale.ROOT, "%.1f%%", chance / 1000.0)
                    .replace('.', ',');
        return String.format(java.util.Locale.ROOT, "%.3f%%", chance / 1000.0)
                .replaceAll("0+%$", "%")
                .replace('.', ',');
    }
}
