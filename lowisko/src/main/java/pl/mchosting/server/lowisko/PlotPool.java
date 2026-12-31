package pl.mchosting.server.lowisko;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Who has which plot. Whoever plays has one: without a house it is only lent, a free one near the market or beside a friend, and it
 * goes to somebody else some time after they left. A plot with a house belongs to its owner, also while they are away, and any free
 * one can be chosen for it. Only the houses nobody has come back to for a month make room for others.
 */
final class PlotPool {

    /** Seconds after which the plot of an owner who does not come any more is free again. */
    static final long LAPSE = 30L * 24 * 3600;

    /** More settlements than anybody will ever need; a higher number in a file is damage. */
    private static final int MOST = 1000 * Plot.PLACES;

    /**
     * Where the first ones live in a settlement: near the market, and with the boat right at the house. The way to the boat counts
     * twice, because there is no portal that shortens it.
     */
    private static final List<Integer> ORDER = IntStream.range(0, Plot.PLACES)
            .boxed()
            .sorted(Comparator.<Integer>comparingInt(place -> new Plot(place).market() + 2 * new Plot(place).shore())
                    .thenComparingInt(place -> place))
            .toList();

    /**
     * A plot with a house on it.
     *
     * @param seen when its owner was in the game the last time, in seconds since 1970
     * @param face the picture of their head as the game writes it, or nothing
     */
    record Deed(int number, UUID owner, String name, long seen, String face) {}

    private final Map<UUID, Plot> plots = new HashMap<>();
    private final Map<Integer, UUID> owners = new HashMap<>();
    private final Map<UUID, Deed> deeds = new HashMap<>();
    private boolean changed;

    /** The plot of a player; a new one if they have none. */
    Plot take(UUID player, Collection<UUID> friends) {
        Plot before = plots.get(player);
        if (before != null) {
            return before;
        }
        Plot plot = near(friends).orElseGet(this::first);
        plots.put(player, plot);
        owners.put(plot.number(), player);
        return plot;
    }

    private Plot first() {
        for (int settlement = 0; ; settlement++) {
            for (int place : ORDER) {
                int number = settlement * Plot.PLACES + place;
                if (!owners.containsKey(number)) {
                    return new Plot(number);
                }
            }
        }
    }

    /** The free plot from which it is the shortest way to a friend, in the settlement where one lives. */
    private Optional<Plot> near(Collection<UUID> friends) {
        List<Plot> theirs =
                friends.stream().map(plots::get).filter(Objects::nonNull).toList();
        return theirs.stream()
                .map(Plot::settlement)
                .distinct()
                .flatMap(this::free)
                .min(Comparator.<Plot>comparingDouble(plot -> theirs.stream()
                                .mapToDouble(friend -> plot.away(friend.worldX(0.5, 0), friend.worldZ(0.5, 0)))
                                .min()
                                .orElseThrow())
                        .thenComparingInt(Plot::number));
    }

    /** All plots of a settlement that nobody has, those nearest to the market and the boat first. */
    Stream<Plot> free(int settlement) {
        return ORDER.stream()
                .map(place -> settlement * Plot.PLACES + place)
                .filter(number -> !owners.containsKey(number))
                .map(Plot::new);
    }

    Optional<Plot> of(UUID player) {
        return Optional.ofNullable(plots.get(player));
    }

    Optional<UUID> owner(int number) {
        return Optional.ofNullable(owners.get(number));
    }

    /** Whether the plot of a player stays theirs when they leave. */
    boolean owns(UUID player) {
        return deeds.containsKey(player);
    }

    Optional<Deed> deed(UUID player) {
        return Optional.ofNullable(deeds.get(player));
    }

    /** Everybody whose plot stays theirs. */
    List<Deed> deeds() {
        return List.copyOf(deeds.values());
    }

    /**
     * There is a house on the plot of a player, and they are here now: it stays theirs.
     *
     * @param now in seconds since 1970
     */
    void keep(UUID player, String name, long now, String face) {
        Plot plot = plots.get(player);
        if (plot != null) {
            deeds.put(player, new Deed(plot.number(), player, name, now, face));
            changed = true;
        }
    }

    /** There is no house any more: the plot is lent like that of everybody else without one. */
    void lend(UUID player) {
        changed |= deeds.remove(player) != null;
    }

    /**
     * A player chooses another plot; with a house on it, that one is theirs from now on.
     *
     * @return false if somebody else has it
     */
    boolean move(UUID player, int number) {
        UUID there = owners.get(number);
        if (there != null) {
            return there.equals(player);
        }
        Plot before = plots.put(player, new Plot(number));
        if (before != null) {
            owners.remove(before.number());
        }
        owners.put(number, player);
        Deed deed = deeds.get(player);
        if (deed != null) {
            deeds.put(player, new Deed(number, player, deed.name, deed.seen, deed.face));
            changed = true;
        }
        return true;
    }

    /** A plot that was only lent is free again; one with a house stays. */
    void release(UUID player) {
        if (!owns(player)) {
            leave(player);
        }
    }

    private void leave(UUID player) {
        Plot plot = plots.remove(player);
        if (plot != null) {
            owners.remove(plot.number());
        }
    }

    /**
     * The plots of those who did not come for too long are free again.
     *
     * @param here whether somebody is in the game right now
     * @return who has none any more
     */
    List<UUID> lapse(long now, Predicate<UUID> here) {
        List<UUID> gone = deeds.values().stream()
                .filter(deed -> now - deed.seen > LAPSE && !here.test(deed.owner))
                .map(Deed::owner)
                .toList();
        gone.forEach(player -> {
            lend(player);
            leave(player);
        });
        return gone;
    }

    /** The text to save, if something is different since the last time. */
    Optional<String> write() {
        if (!changed) {
            return Optional.empty();
        }
        changed = false;
        JsonArray list = new JsonArray();
        deeds.values().stream().sorted(Comparator.comparingInt(Deed::number)).forEach(deed -> {
            JsonObject one = new JsonObject();
            one.addProperty("number", deed.number);
            one.addProperty("id", deed.owner.toString());
            one.addProperty("name", deed.name);
            one.addProperty("seen", deed.seen);
            one.addProperty("face", deed.face);
            list.add(one);
        });
        JsonObject out = new JsonObject();
        out.add("plots", list);
        return Optional.of(out.toString());
    }

    /**
     * Adds what was saved before the last start. A house counts more than a plot that was lent meanwhile: whoever is on it has none
     * then.
     *
     * @throws RuntimeException if the text is damaged; what was read until there is kept
     */
    void restore(String json) {
        for (JsonElement element :
                JsonParser.parseString(json).getAsJsonObject().getAsJsonArray("plots")) {
            JsonObject one = element.getAsJsonObject();
            int number = one.get("number").getAsInt();
            UUID owner = UUID.fromString(one.get("id").getAsString());
            UUID there = owners.get(number);
            if (number < 0 || number >= MOST || owns(owner) || there != null && owns(there)) {
                continue;
            }
            if (there != null && !there.equals(owner)) {
                leave(there);
            }
            move(owner, number);
            deeds.put(
                    owner,
                    new Deed(
                            number,
                            owner,
                            one.get("name").getAsString(),
                            one.get("seen").getAsLong(),
                            one.has("face") ? one.get("face").getAsString() : ""));
        }
    }
}
