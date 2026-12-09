package pl.mchosting.server.lowy;

import java.util.Locale;
import java.util.Optional;

/**
 * Shot trails from the mcoin shop: only how a shot looks, never how it flies or what it catches.
 * The particles are in {@link TrailLook}.
 */
enum Trail {
    SERDUSZKA("Serduszka", "<red>"),
    NUTKI("Nutki", "<green>"),
    BANKI("Bańki", "<aqua>"),
    KONFETTI("Konfetti", "<yellow>"),
    DUSZE("Dusze", "<dark_aqua>"),
    MIOD("Krople miodu", "<gold>");

    private final String displayName;
    private final String color;

    Trail(String displayName, String color) {
        this.displayName = displayName;
        this.color = color;
    }

    String displayName() {
        return displayName;
    }

    /** Name in its colour, as MiniMessage. */
    String fancyName() {
        return color + displayName;
    }

    /** Key in the crate file: "serduszka". */
    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    static Optional<Trail> byId(String id) {
        try {
            return Optional.of(valueOf(id.trim().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
