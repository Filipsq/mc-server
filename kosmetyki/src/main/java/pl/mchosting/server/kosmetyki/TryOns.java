package pl.mchosting.server.kosmetyki;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import pl.mchosting.server.api.Cosmetics;

/**
 * The fitting room: a player wears a cosmetic they do not own for a short time, to see it on
 * themselves before buying. Nothing is saved; it only changes what {@link Wearers} shows. Plain
 * logic, no Bukkit; main thread only.
 */
final class TryOns {

    static final long MILLIS = 15_000;

    private record TryOn(Cosmetic cosmetic, long untilMillis) {}

    private final Map<UUID, TryOn> active = new HashMap<>();

    void start(UUID player, Cosmetic cosmetic, long nowMillis) {
        active.put(player, new TryOn(cosmetic, nowMillis + MILLIS));
    }

    Optional<Cosmetic> current(UUID player, long nowMillis) {
        TryOn tryOn = active.get(player);
        return tryOn == null || tryOn.untilMillis() <= nowMillis ? Optional.empty() : Optional.of(tryOn.cosmetic());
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
            if (entry.getValue().untilMillis() <= nowMillis) {
                ended.add(entry.getKey());
                entries.remove();
            }
        }
        return ended;
    }

    /** What the player shows while trying {@code tryOn} on: it replaces their own in its slot. */
    static Cosmetics apply(Cosmetics cosmetics, Optional<Cosmetic> tryOn) {
        return tryOn.map(c -> cosmetics.withOwned(c.id()).withWorn(c.slot().id(), Optional.of(c.id())))
                .orElse(cosmetics);
    }
}
