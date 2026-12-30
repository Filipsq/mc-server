package pl.mchosting.server.lowisko;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Who has which berth in the settlements right now. Everybody with a house there has the one with the number of the house, and
 * nobody else ever gets it; guests get one of those for guests.
 */
final class Moorings {

    /** The berth of a boat. */
    record Place(int settlement, Berth berth) {}

    private final Map<UUID, Place> places = new HashMap<>();

    /**
     * Gives a boat its berth; the one it has in this settlement already stays.
     *
     * @param own the number of the captain's house in this settlement, or -1
     * @param x where the boat is, from the middle of the settlement
     * @return nothing if there are too many guests
     */
    Optional<Berth> take(UUID captain, int settlement, int own, double x, double z) {
        Place before = places.get(captain);
        if (before != null && before.settlement == settlement) {
            return Optional.of(before.berth);
        }
        places.remove(captain);
        Set<Integer> taken = new HashSet<>();
        for (Place place : places.values()) {
            if (place.settlement == settlement) {
                taken.add(place.berth.number());
            }
        }
        Optional<Berth> berth = own >= 0
                ? Optional.of(Marina.BERTHS.get(own))
                : Marina.BERTHS.stream()
                        .skip(Plot.PLACES)
                        .filter(free -> !taken.contains(free.number()))
                        .min(Comparator.comparingDouble(free -> Math.hypot(free.x() - x, free.z() - z)));
        berth.ifPresent(found -> places.put(captain, new Place(settlement, found)));
        return berth;
    }

    Optional<Place> of(UUID captain) {
        return Optional.ofNullable(places.get(captain));
    }

    void release(UUID captain) {
        places.remove(captain);
    }

    /** Berths that are taken in a settlement. */
    int taken(int settlement) {
        return (int) places.values().stream()
                .filter(place -> place.settlement == settlement)
                .count();
    }
}
