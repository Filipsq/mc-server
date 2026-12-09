package pl.mchosting.server.api;

import java.util.List;
import java.util.UUID;

/**
 * An extra section of the mcoin shop ({@code /kosmetyki}) from a game mode, for example the crates
 * of Łowcy Okazów. A mode registers it in Bukkit's services manager; the cosmetics plugin shows
 * every section that is {@link #available} for the player next to its own ones.
 */
public interface ShopSection {

    /**
     * Key of the section's picture in the server resource pack ({@code SKRZYNKI}, {@code SLADY});
     * a section without a picture shows only its icon.
     */
    String key();

    /** Polish name for the menu. */
    String title();

    /** Short Polish description lines for the icon. */
    List<String> description();

    /** Whether the player can use the section now, for example only while playing the mode. */
    boolean available(UUID playerId);

    /** Opens the section for an online player. Called on the main thread. */
    void open(UUID playerId);
}
