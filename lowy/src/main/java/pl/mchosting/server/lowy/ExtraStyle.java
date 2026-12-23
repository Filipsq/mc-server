package pl.mchosting.server.lowy;

import java.util.Locale;

/** The pattern of a hunter's {@link ShotExtra}s, the same for all of them. It is free to change at any time. */
enum ExtraStyle {
    /** The element of the weapon in the hand: embers, snow, souls... */
    ZYWIOL("Żywioł broni", "<gradient:#ffb84a:#7fd8ff>"),
    SAKURA("Sakura", "<gradient:#ffd6e7:#ff7fb4>"),
    GALAKTYKA("Galaktyka", "<gradient:#8a7bff:#ff8ad8>"),
    FENIKS("Feniks", "<gradient:#ffd84a:#ff5a1f>");

    private final String displayName;
    private final String colour;

    ExtraStyle(String displayName, String colour) {
        this.displayName = displayName;
        this.colour = colour;
    }

    String displayName() {
        return displayName;
    }

    /** The name in its colours, as MiniMessage. */
    String fancyName() {
        return colour + displayName + "</gradient>";
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
