package pl.mchosting.server.lowy;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The hunter's book of catches: which species they have caught, and which in gold or a rarer
 * coat. A zone's page is done when every species of the zone was caught; its gold page when every
 * one was caught in gold or better. Each done page gives a lasting bonus. Not thread-safe.
 */
final class SpecimenBook {

    /** A done page adds this much to the coins of the pen, in percent. */
    static final int PAGE_COINS_PERCENT = 5;
    /** A done gold page adds this much luck, in percent. */
    static final int GOLD_PAGE_LUCK_PERCENT = 5;

    private static final int CAUGHT = 1;
    private static final int GOLD = 2;

    /** What a new catch added to the book. */
    enum News {
        NOTHING,
        NEW_SPECIES,
        NEW_GOLD
    }

    private final Map<Species, Integer> entries = new EnumMap<>(Species.class);

    static boolean isGold(Finish finish) {
        return finish.compareTo(Finish.ZLOTY) >= 0;
    }

    News record(Specimen specimen) {
        int before = entries.getOrDefault(specimen.species(), 0);
        int after = before | CAUGHT | (isGold(specimen.finish()) ? GOLD : 0);
        if (after == before) {
            return News.NOTHING;
        }
        entries.put(specimen.species(), after);
        if ((before & CAUGHT) == 0) {
            return News.NEW_SPECIES;
        }
        return News.NEW_GOLD;
    }

    boolean caught(Species species) {
        return (entries.getOrDefault(species, 0) & CAUGHT) != 0;
    }

    boolean gold(Species species) {
        return (entries.getOrDefault(species, 0) & GOLD) != 0;
    }

    int caughtIn(Zone zone) {
        return (int) Species.in(zone).stream().filter(this::caught).count();
    }

    int goldIn(Zone zone) {
        return (int) Species.in(zone).stream().filter(this::gold).count();
    }

    boolean pageDone(Zone zone) {
        List<Species> species = Species.in(zone);
        return !species.isEmpty()
                && species.stream().filter(animal -> !animal.safari()).allMatch(this::caught);
    }

    boolean goldPageDone(Zone zone) {
        List<Species> species = Species.in(zone);
        return !species.isEmpty()
                && species.stream().filter(animal -> !animal.safari()).allMatch(this::gold);
    }

    int pagesDone() {
        int done = 0;
        for (Zone zone : Zone.values()) {
            done += pageDone(zone) ? 1 : 0;
        }
        return done;
    }

    int goldPagesDone() {
        int done = 0;
        for (Zone zone : Zone.values()) {
            done += goldPageDone(zone) ? 1 : 0;
        }
        return done;
    }

    /** "KURCZAK:3,LIS:1" for saving: 1 caught, 3 caught in gold too. */
    String encode() {
        StringBuilder out = new StringBuilder();
        entries.forEach((species, bits) -> {
            if (!out.isEmpty()) {
                out.append(',');
            }
            out.append(species.name()).append(':').append(bits);
        });
        return out.toString();
    }

    /** Reads {@link #encode()}; unknown species and broken entries are skipped. */
    void decode(String text) {
        for (String entry : text.split(",")) {
            String[] parts = entry.split(":");
            if (parts.length != 2) {
                continue;
            }
            try {
                Species species = Species.valueOf(parts[0].trim());
                int bits = Integer.parseInt(parts[1].trim()) & (CAUGHT | GOLD);
                if (bits != 0) {
                    entries.merge(species, bits | CAUGHT, (a, b) -> a | b);
                }
            } catch (IllegalArgumentException e) {
                // Skipped.
            }
        }
    }
}
