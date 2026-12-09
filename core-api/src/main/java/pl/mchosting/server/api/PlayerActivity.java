package pl.mchosting.server.api;

import java.util.Objects;

/**
 * Where a player is right now, as friends see it: "Lobby", "W kolejce: Spleef", "Łowcy Okazów".
 *
 * @param modeId short id of the mode, for example {@code hub}, {@code minigry} or {@code lowy}
 * @param label what friends see, in Polish; never contains MiniMessage tags
 * @param joinable whether a friend can follow the player there ({@link ActivitySource#follow})
 */
public record PlayerActivity(String modeId, String label, boolean joinable) {

    public PlayerActivity {
        Objects.requireNonNull(modeId, "modeId");
        Objects.requireNonNull(label, "label");
        if (modeId.isBlank() || label.isBlank()) {
            throw new IllegalArgumentException("modeId and label must not be blank");
        }
    }
}
