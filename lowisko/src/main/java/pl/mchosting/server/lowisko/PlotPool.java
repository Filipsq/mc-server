package pl.mchosting.server.lowisko;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;
import java.util.UUID;

/**
 * Who has which plot right now. Nobody owns one for good: whoever plays gets the first free one, and it goes to somebody else
 * some time after they left. So a thousand players need no more land than those who are in the game, and the first settlement
 * is always the fullest.
 */
final class PlotPool {

    private final Map<UUID, Plot> plots = new HashMap<>();
    private final Map<Integer, UUID> owners = new HashMap<>();

    /** Plots that were given back, below {@link #next}. */
    private final TreeSet<Integer> free = new TreeSet<>();

    private int next;

    /** The plot of a player; a new one if they have none. */
    Plot take(UUID player) {
        return plots.computeIfAbsent(player, id -> {
            Integer number = free.pollFirst();
            Plot plot = new Plot(number == null ? next++ : number);
            owners.put(plot.number(), id);
            return plot;
        });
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
            free.add(plot.number());
        }
    }
}
