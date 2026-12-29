package pl.mchosting.server.lowisko;

import com.google.gson.JsonObject;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The big boats that lead to new waters are built part by part: every part is paid by itself and stays, and with the last one the
 * boat is ready. All other boats are bought at once.
 */
final class Keel {

    private final Map<Boat, Integer> built = new EnumMap<>(Boat.class);

    /** What the shipwright builds one after another; empty for a boat that is bought at once. */
    static List<String> parts(Boat boat) {
        return switch (boat) {
            case PAROWIEC -> List.of("Kadłub", "Kocioł", "Komin");
            case FREGATA -> List.of("Kadłub", "Pokład", "Maszty", "Żagle");
            default -> List.of();
        };
    }

    /** How many parts are paid; all of them for a boat the player has. */
    static int built(Journal journal, Boat boat) {
        return journal.boats.contains(boat) ? parts(boat).size() : journal.keel.built.getOrDefault(boat, 0);
    }

    /** The boat is begun and not ready. */
    static boolean begun(Journal journal, Boat boat) {
        return !journal.boats.contains(boat) && built(journal, boat) > 0;
    }

    /** The part that comes next, or empty. */
    static Optional<String> next(Journal journal, Boat boat) {
        int built = built(journal, boat);
        return built < parts(boat).size() ? Optional.of(parts(boat).get(built)) : Optional.empty();
    }

    /** What the next payment for a boat is: one part of it or all of it. The parts together are exactly its price. */
    static long price(Journal journal, Boat boat) {
        int parts = parts(boat).size();
        if (parts == 0) {
            return boat.price;
        }
        long one = boat.price / parts;
        return built(journal, boat) == parts - 1 ? boat.price - one * (parts - 1) : one;
    }

    /**
     * Pays the next part of a boat. The caller has made sure that it is for sale and missing.
     *
     * @return whether it is the last one and the boat is ready
     */
    static Optional<Boolean> build(Journal journal, Boat boat) {
        Optional<Purse> left = journal.purse.minus(price(journal, boat));
        if (left.isEmpty()) {
            return Optional.empty();
        }
        journal.purse = left.get();
        int now = built(journal, boat) + 1;
        if (now < parts(boat).size()) {
            journal.keel.built.put(boat, now);
            return Optional.of(false);
        }
        journal.keel.built.remove(boat);
        return Optional.of(true);
    }

    JsonObject write() {
        JsonObject out = new JsonObject();
        built.forEach((boat, parts) -> out.addProperty(boat.id(), parts));
        return out;
    }

    static Keel read(Journal journal, Journal.Parts parts) {
        Keel keel = new Keel();
        for (Boat boat : Boat.values()) {
            int all = parts(boat).size();
            if (all == 0 || !parts.in.has(boat.id())) {
                continue;
            }
            int built = (int) parts.whole(boat.id(), 0, all - 1, 0);
            if (built > 0 && !journal.boats.contains(boat)) {
                keel.built.put(boat, built);
            }
        }
        return keel;
    }
}
