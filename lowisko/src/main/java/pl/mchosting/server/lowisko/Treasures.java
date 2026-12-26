package pl.mchosting.server.lowisko;

import org.bukkit.entity.Player;

/** Maps, what is buried on the islands and what players dig up there; see {@link Hoard}. */
final class Treasures implements Part {

    private final LowiskoPlugin game;

    Treasures(LowiskoPlugin game) {
        this.game = game;
    }

    /** The player pulled a bottle with a map out of the water. */
    void bottle(Player player, Journal journal) {}

    /** Shows all treasures, found or not; the last tab of the album opens it too. */
    void collection(Player player, Journal journal) {}
}
