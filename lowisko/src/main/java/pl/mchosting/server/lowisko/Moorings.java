package pl.mchosting.server.lowisko;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntPredicate;

/**
 * Who has which berth in the harbours of the settlements right now. Everybody with a house there finds the berth with the number of
 * the house free, unless the harbour was so full that a guest had to take it.
 */
final class Moorings {

    /** The berth of a boat. */
    record Place(int settlement, Berth berth) {}

    private final Map<UUID, Place> places = new HashMap<>();

    /**
     * Gives a boat its berth; the one it has in this settlement already stays.
     *
     * @param own the number of the captain's house in this settlement, or -1
     * @param wanted whether the house with a number belongs to somebody who may come: guests get such a berth last
     * @param x where the boat is, from the middle of the settlement
     * @return nothing if the harbour is full
     */
    Optional<Berth> take(UUID captain, int settlement, int own, IntPredicate wanted, double x, double z) {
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
        Optional<Berth> berth = Marina.BERTHS.stream()
                .filter(free -> !taken.contains(free.number()))
                .min(Comparator.<Berth>comparingInt(
                                free -> free.number() == own ? 0 : wanted.test(free.number()) ? 2 : 1)
                        .thenComparingDouble(free -> Math.hypot(free.laneX() - x, free.laneZ() - z)));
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
