package pl.mchosting.server.kosmetyki;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import pl.mchosting.server.api.Cosmetics;

/**
 * The fitting room: a player wears cosmetics they do not own for a short time, to see them on
 * themselves before buying: one thing or a whole collection. Nothing is saved; it only changes what
 * {@link Wearers} shows. Plain logic, no Bukkit; main thread only.
 */
final class TryOns {

    /** How long one thing is tried on. */
    static final long MILLIS = 15_000;

    /**
     * What a player tries on since when. Things for the same place take turns, each for {@link #MILLIS} (the cape of a
     * collection, then its wings), so the whole takes as long as the fullest place needs.
     */
    private record TryOn(Map<Slot, List<Cosmetic>> things, long sinceMillis) {

        static TryOn of(List<Cosmetic> cosmetics, long nowMillis) {
            Map<Slot, List<Cosmetic>> things = new EnumMap<>(Slot.class);
            for (Cosmetic cosmetic : cosmetics) {
                things.computeIfAbsent(cosmetic.slot(), slot -> new ArrayList<>())
                        .add(cosmetic);
            }
            return new TryOn(things, nowMillis);
        }

        long millis() {
            return MILLIS * things.values().stream().mapToInt(List::size).max().orElse(0);
        }

        boolean over(long nowMillis) {
            return nowMillis - sinceMillis >= millis();
        }

        List<Cosmetic> shown(long nowMillis) {
            int turn = (int) (Math.max(0, nowMillis - sinceMillis) / MILLIS);
            return things.values().stream()
                    .map(here -> here.get(Math.min(turn, here.size() - 1)))
                    .toList();
        }
    }

    private final Map<UUID, TryOn> active = new HashMap<>();

    /** Puts these on for a while, instead of anything tried on before; returns for how many milliseconds. */
    long start(UUID player, List<Cosmetic> cosmetics, long nowMillis) {
        TryOn tryOn = TryOn.of(cosmetics, nowMillis);
        active.put(player, tryOn);
        return tryOn.millis();
    }

    /** What the player shows now, at most one thing for a place; empty when they try nothing on. */
    List<Cosmetic> current(UUID player, long nowMillis) {
        TryOn tryOn = active.get(player);
        return tryOn == null || tryOn.over(nowMillis) ? List.of() : tryOn.shown(nowMillis);
    }

    /** Whether everything the player tries on is among {@code cosmetics} (and they do try something on). */
    boolean only(UUID player, List<Cosmetic> cosmetics) {
        TryOn tryOn = active.get(player);
        return tryOn != null && tryOn.things.values().stream().allMatch(cosmetics::containsAll);
    }

    void stop(UUID player) {
        active.remove(player);
    }

    /** Ends the try-ons whose time is up and returns their players. */
    List<UUID> expire(long nowMillis) {
        List<UUID> ended = new ArrayList<>();
        Iterator<Map.Entry<UUID, TryOn>> entries = active.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<UUID, TryOn> entry = entries.next();
            if (entry.getValue().over(nowMillis)) {
                ended.add(entry.getKey());
                entries.remove();
            }
        }
        return ended;
    }

    /** What the player shows while trying {@code tried} on: every thing replaces their own in its slot. */
    static Cosmetics apply(Cosmetics cosmetics, List<Cosmetic> tried) {
        Cosmetics shown = cosmetics;
        for (Cosmetic c : tried) {
            shown = shown.withOwned(c.id()).withWorn(c.slot().id(), Optional.of(c.id()));
        }
        return shown;
    }
}
