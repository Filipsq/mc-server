package pl.mchosting.server.rangi;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Ranks from the highest. The order matters: it sorts the Tab list and the staff list. Colours are
 * MiniMessage colour names. Ranks only give looks and staff tools, never an advantage in a game.
 */
enum Rank {
    WLASCICIEL(
            "wlasciciel",
            "Właściciel",
            "dark_red",
            "Właściciel serwera.",
            Set.of(
                    Permissions.ALL_RANKS,
                    Permissions.GIVE_RANKS,
                    Permissions.CORE_ADMIN,
                    Permissions.HUB_ADMIN,
                    Permissions.HUB_BUILD,
                    Permissions.LOWY_ADMIN,
                    Permissions.MINIGRY_ADMIN,
                    Permissions.GAMEMODE)),
    ADMIN(
            "admin",
            "Admin",
            "red",
            "Zarządza serwerem i nadaje rangi.",
            Set.of(
                    Permissions.GIVE_RANKS,
                    Permissions.CORE_ADMIN,
                    Permissions.HUB_ADMIN,
                    Permissions.HUB_BUILD,
                    Permissions.LOWY_ADMIN,
                    Permissions.MINIGRY_ADMIN)),
    MODERATOR("moderator", "Moderator", "blue", "Pilnuje porządku na serwerze.", Set.of()),
    POMOCNIK("pomocnik", "Pomocnik", "green", "Pomaga nowym graczom.", Set.of()),
    BUDOWNICZY(
            "budowniczy",
            "Budowniczy",
            "gold",
            "Buduje mapy i hub.",
            Set.of(Permissions.HUB_BUILD, Permissions.LOWY_ADMIN, Permissions.MINIGRY_ADMIN)),
    TWORCA("tworca", "Twórca", "light_purple", "Nagrywa filmy o serwerze.", Set.of()),
    ZASLUZONY("zasluzony", "Zasłużony", "aqua", "Przyjaciel serwera, który dużo pomógł.", Set.of()),
    GRACZ("gracz", "Gracz", "gray", "Zwykły gracz.", Set.of());

    private final String id;
    private final String label;
    private final String color;
    private final String description;
    private final Set<String> permissions;

    Rank(String id, String label, String color, String description, Set<String> permissions) {
        this.id = id;
        this.label = label;
        this.color = color;
        this.description = description;
        this.permissions = permissions;
    }

    /** Typed in commands and saved in the file, without Polish letters. */
    String id() {
        return id;
    }

    /** Shown to players, e.g. "Właściciel". */
    String label() {
        return label;
    }

    /** MiniMessage colour name, e.g. "dark_red". */
    String color() {
        return color;
    }

    String description() {
        return description;
    }

    /** Permissions the rank gives on top of what everyone has. */
    Set<String> permissions() {
        return permissions;
    }

    /**
     * Permissions the rank takes away, even from a server operator. Only the Owner may change the
     * game mode.
     */
    Set<String> denied() {
        return this == ADMIN ? Set.of(Permissions.GAMEMODE) : Set.of();
    }

    /** Whether the rank shows a tag before the nick. Plain players have none. */
    boolean hasTag() {
        return this != GRACZ;
    }

    /** Staff ranks only someone allowed to give every rank may give or take away. */
    boolean isTop() {
        return this == WLASCICIEL || this == ADMIN;
    }

    static Optional<Rank> byId(String id) {
        String wanted = id.toLowerCase(Locale.ROOT);
        return Arrays.stream(values()).filter(rank -> rank.id.equals(wanted)).findFirst();
    }
}
