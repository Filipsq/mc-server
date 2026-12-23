package pl.mchosting.server.rangi;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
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
            with(
                    Permissions.ADMIN_TOOLS,
                    Permissions.ALL_RANKS,
                    Permissions.FLY,
                    Permissions.GIVE_RANKS,
                    Permissions.CORE_ADMIN,
                    Permissions.HUB_ADMIN,
                    Permissions.CLOSED_GAMES,
                    Permissions.HUB_BUILD,
                    Permissions.LOWY_ADMIN,
                    Permissions.LEGENDY_GALLERY,
                    Permissions.LEGENDY_ADMIN,
                    Permissions.MINIGRY_ADMIN)),
    ADMIN(
            "admin",
            "Admin",
            "red",
            "Zarządza serwerem i nadaje rangi.",
            with(
                    Permissions.ADMIN_TOOLS,
                    Permissions.FLY,
                    Permissions.GIVE_RANKS,
                    Permissions.CORE_ADMIN,
                    Permissions.HUB_ADMIN,
                    Permissions.CLOSED_GAMES,
                    Permissions.HUB_BUILD,
                    Permissions.LOWY_ADMIN,
                    Permissions.LEGENDY_GALLERY,
                    Permissions.LEGENDY_ADMIN,
                    Permissions.MINIGRY_ADMIN)),
    MODERATOR("moderator", "Moderator", "blue", "Pilnuje porządku na serwerze.", Set.of(Permissions.FLY)),
    POMOCNIK("pomocnik", "Pomocnik", "green", "Pomaga nowym graczom.", Set.of(Permissions.FLY)),
    BUDOWNICZY(
            "budowniczy",
            "Budowniczy",
            "gold",
            "Buduje mapy i hub.",
            with(
                    Permissions.BUILD_TOOLS,
                    Permissions.FLY,
                    Permissions.HUB_BUILD,
                    Permissions.LOWY_ADMIN,
                    Permissions.MINIGRY_ADMIN)),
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

    /** Whether the rank shows a tag before the nick. Plain players have none. */
    boolean hasTag() {
        return this != GRACZ;
    }

    /** Staff ranks only someone allowed to give every rank may give or take away. */
    boolean isTop() {
        return this == WLASCICIEL || this == ADMIN;
    }

    private static Set<String> with(List<String> base, String... more) {
        Set<String> all = new HashSet<>(base);
        all.addAll(List.of(more));
        return Set.copyOf(all);
    }

    static Optional<Rank> byId(String id) {
        String wanted = id.toLowerCase(Locale.ROOT);
        return Arrays.stream(values()).filter(rank -> rank.id.equals(wanted)).findFirst();
    }
}
