package pl.mchosting.server.api;

import java.util.Objects;

/**
 * A player's rank as other plugins see it.
 *
 * @param id short id, for example {@code admin} or {@code gracz}
 * @param label the name in Polish, for example "Admin"
 * @param color a MiniMessage colour, for example {@code #ff6b6b}
 * @param badge MiniMessage for the picture of the rank from the resource pack, empty when not tagged
 * @param order 0 for the highest rank; the Tab list is sorted by it
 * @param tagged whether the rank shows a tag (every rank but the plain player)
 */
public record PlayerRank(String id, String label, String color, String badge, int order, boolean tagged) {

    public PlayerRank {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(color, "color");
        Objects.requireNonNull(badge, "badge");
    }
}
