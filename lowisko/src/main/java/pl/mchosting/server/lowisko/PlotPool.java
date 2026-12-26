package pl.mchosting.server.lowisko;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

/**
 * Who has which plot right now. Nobody owns one for good: whoever plays gets the first free one, and it goes to somebody else
 * some time after they left. So a thousand players need no more land than those who are in the game, and the first settlement
 * is always the fullest. Friends who are there already get a neighbour.
 */
final class PlotPool {

    private final Map<UUID, Plot> plots = new HashMap<>();
    private final Map<Integer, UUID> owners = new HashMap<>();

    /** The plot of a player; a new one if they have none. */
    Plot take(UUID player, Collection<UUID> friends) {
        return plots.computeIfAbsent(player, id -> {
            Plot plot = near(friends).orElseGet(this::first);
            owners.put(plot.number(), id);
            return plot;
        });
    }

    private Plot first() {
        int number = 0;
        while (owners.containsKey(number)) {
            number++;
        }
        return new Plot(number);
    }

    /** The free plot from which it is the shortest way to a friend, in the settlement where one lives. */
    private Optional<Plot> near(Collection<UUID> friends) {
        List<Plot> theirs =
                friends.stream().map(plots::get).filter(Objects::nonNull).toList();
        return theirs.stream()
                .map(Plot::settlement)
                .distinct()
                .flatMap(settlement -> IntStream.range(0, Plot.PLACES)
                        .map(place -> settlement * Plot.PLACES + place)
                        .filter(number -> !owners.containsKey(number))
                        .mapToObj(Plot::new))
                .min(Comparator.<Plot>comparingDouble(plot -> theirs.stream()
                                .mapToDouble(friend -> plot.away(friend.worldX(0.5, 0), friend.worldZ(0.5, 0)))
                                .min()
                                .orElseThrow())
                        .thenComparingInt(Plot::number));
    }

    Optional<Plot> of(UUID player) {
        return Optional.ofNullable(plots.get(player));
    }

    Optional<UUID> owner(int number) {
        return Optional.ofNullable(owners.get(number));
    }

    /** The plot is free again. */
    void release(UUID player) {
        Plot plot = plots.remove(player);
        if (plot != null) {
            owners.remove(plot.number());
        }
    }
}
