package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The collection part of the companion menu without Bukkit: which companions a filter shows, in which order, how
 * they split into pages, and where an undiscovered one can be hatched.
 */
final class CompanionBook {
    private CompanionBook() {}

    /** Companions on one page of the collection (three rows of nine). */
    static final int PER_PAGE = 27;

    enum Filter {
        ALL("Wszyscy", null),
        MINE("Moje", null),
        FIRE("Ogień", Affinity.FIRE),
        WIND("Wiatr", Affinity.WIND),
        WATER("Woda", Affinity.WATER),
        STORM("Piorun", Affinity.STORM),
        ICE("Lód", Affinity.ICE),
        SHADOW("Cień", Affinity.SHADOW),
        ULTIMATE("Ultimate", null),
        MISSING("Nieodkryci", null);

        final String label;
        final Affinity element;

        Filter(String label, Affinity element) {
            this.label = label;
            this.element = element;
        }

        boolean shows(Roster r, int id) {
            return switch (this) {
                case ALL -> true;
                case MINE -> r.owns(id);
                case MISSING -> !r.owns(id);
                case ULTIMATE -> Ultimate.of(id) != null;
                default -> element.in(id);
            };
        }

        Filter step(int by) {
            Filter[] all = values();
            return all[Math.floorMod(ordinal() + by, all.length)];
        }
    }

    enum Sort {
        OWNED("Posiadani najpierw"),
        POWER("Największa siła"),
        RARITY("Najrzadsi"),
        NUMBER("Numer i kraina");

        final String label;

        Sort(String label) {
            this.label = label;
        }

        Sort step(int by) {
            Sort[] all = values();
            return all[Math.floorMod(ordinal() + by, all.length)];
        }
    }

    /** The companions a filter shows, sorted. Owned ones always come before undiscovered ones, except by number. */
    static List<Integer> list(Roster r, Filter filter, Sort sort) {
        List<Integer> ids = new ArrayList<>();
        for (int id = 0; id < Roster.NAMES.length; id++) if (filter.shows(r, id)) ids.add(id);
        Comparator<Integer> owned = Comparator.comparing(id -> !r.owns(id));
        Comparator<Integer> order = switch (sort) {
            case OWNED -> owned;
            case POWER ->
                owned.thenComparing(Comparator.comparingInt((Integer id) -> r.owns(id) ? r.power(id) : 0)
                        .reversed());
            case RARITY ->
                owned.thenComparing(
                        Comparator.comparingInt((Integer id) -> Roster.rank(id)).reversed());
            case NUMBER -> Comparator.comparingInt(id -> 0);
        };
        ids.sort(order.thenComparingInt(id -> id));
        return ids;
    }

    static int pages(int count) {
        return Math.max(1, (count + PER_PAGE - 1) / PER_PAGE);
    }

    /** The companions on {@code page} (clamped to the existing pages). */
    static List<Integer> page(List<Integer> ids, int page) {
        int p = Math.clamp(page, 0, pages(ids.size()) - 1);
        return ids.subList(p * PER_PAGE, Math.min(ids.size(), (p + 1) * PER_PAGE));
    }

    /** The page that shows {@code id}, or 0. */
    static int pageOf(List<Integer> ids, int id) {
        int index = ids.indexOf(id);
        return index < 0 ? 0 : index / PER_PAGE;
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
