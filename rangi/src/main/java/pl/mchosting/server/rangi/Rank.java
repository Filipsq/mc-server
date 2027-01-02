package pl.mchosting.server.rangi;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.kyori.adventure.text.format.NamedTextColor;

/**
 * Ranks from the highest. The order matters: it sorts the Tab list and the staff list, and the
 * badges in the resource pack ({@code resourcepack/rank_badges.py}) are in the same order. Ranks only give looks and staff tools, never an advantage in a game.
 */
enum Rank {
    WLASCICIEL(
            "wlasciciel",
            "Właściciel",
            "#ffd23f",
            NamedTextColor.YELLOW,
            "Właściciel serwera.",
            with(
                    Permissions.ADMIN_TOOLS,
                    Permissions.ALL_RANKS,
                    Permissions.FLY,
                    Permissions.CHAT_STAFF,
                    Permissions.GIVE_RANKS,
                    Permissions.CORE_ADMIN,
                    Permissions.FULL_RESET,
                    Permissions.HUB_ADMIN,
                    Permissions.CLOSED_GAMES,
                    Permissions.HUB_BUILD,
                    Permissions.LOWY_ADMIN,
                    Permissions.LEGENDY_GALLERY,
                    Permissions.LEGENDY_ADMIN,
                    Permissions.MINIGRY_ADMIN,
                    Permissions.UWAGI_ADMIN)),
    ADMIN(
            "admin",
            "Admin",
            "#ff6b6b",
            NamedTextColor.RED,
            "Zarządza serwerem i nadaje rangi.",
            with(
                    Permissions.ADMIN_TOOLS,
                    Permissions.FLY,
                    Permissions.CHAT_STAFF,
                    Permissions.GIVE_RANKS,
                    Permissions.CORE_ADMIN,
                    Permissions.HUB_ADMIN,
                    Permissions.CLOSED_GAMES,
                    Permissions.HUB_BUILD,
                    Permissions.LOWY_ADMIN,
                    Permissions.LEGENDY_GALLERY,
                    Permissions.LEGENDY_ADMIN,
                    Permissions.MINIGRY_ADMIN,
                    Permissions.UWAGI_ADMIN)),
    MODERATOR(
            "moderator",
            "Moderator",
            "#7ea6ff",
            NamedTextColor.BLUE,
            "Pilnuje porządku i zasad na serwerze.",
            Set.of(Permissions.FLY, Permissions.CHAT_STAFF)),
    OPIEKUN(
            "opiekun",
            "Opiekun",
            "#6be08a",
            NamedTextColor.GREEN,
            "Pomaga graczom i odpowiada na pytania.",
            Set.of(Permissions.FLY)),
    ARCHITEKT(
            "architekt",
            "Architekt",
            "#ff9f4a",
            NamedTextColor.GOLD,
            "Buduje hub i mapy do gier.",
            with(
                    Permissions.BUILD_TOOLS,
                    Permissions.FLY,
                    Permissions.HUB_BUILD,
                    Permissions.LOWY_ADMIN,
                    Permissions.MINIGRY_ADMIN)),
    TWORCA("tworca", "Twórca", "#ff86d3", NamedTextColor.LIGHT_PURPLE, "Nagrywa filmy o serwerze.", Set.of()),
    OG("og", "OG", "#b78bff", NamedTextColor.LIGHT_PURPLE, "Gra z nami od samego początku.", Set.of()),
    PRZYJACIEL("przyjaciel", "Przyjaciel", "#7fdcff", NamedTextColor.AQUA, "Bardzo pomógł serwerowi.", Set.of()),
    GRACZ("gracz", "Gracz", "#aaaaaa", NamedTextColor.GRAY, "Zwykły gracz.", Set.of());

    /** Ids of ranks that were renamed: files written before 28.12.2026 still have them. */
    private static final Map<String, Rank> OLD_IDS =
            Map.of("pomocnik", OPIEKUN, "budowniczy", ARCHITEKT, "zasluzony", PRZYJACIEL);

    /** The first badge in the font {@code mchosting:tab}; the others follow in the order of the ranks. */
    private static final char FIRST_BADGE = '\uE720';

    private final String id;
    private final String label;
    private final String color;
    private final NamedTextColor teamColor;
    private final String description;
    private final Set<String> permissions;

    Rank(String id, String label, String color, NamedTextColor teamColor, String description, Set<String> permissions) {
        this.id = id;
        this.label = label;
        this.color = color;
        this.teamColor = teamColor;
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

    /** MiniMessage colour of the nick in chat and Tab, e.g. "#ffd23f". */
    String color() {
        return color;
    }

    /** The closest of the 16 game colours: the nick above the head can have no other. */
    NamedTextColor teamColor() {
        return teamColor;
    }

    /** MiniMessage for the badge from the resource pack, in white and without shadow; empty without a tag. */
    String badge() {
        return hasTag()
                ? "<font:mchosting:tab><white><!shadow>" + (char) (FIRST_BADGE + ordinal()) + "</white></font>"
                : "";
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

    /** The rank with this id, or with this id before it was renamed. */
    static Optional<Rank> byId(String id) {
        String wanted = id.toLowerCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(rank -> rank.id.equals(wanted))
                .findFirst()
                .or(() -> Optional.ofNullable(OLD_IDS.get(wanted)));
    }
}
