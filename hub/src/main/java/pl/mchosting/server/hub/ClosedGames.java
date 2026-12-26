package pl.mchosting.server.hub;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;
import pl.mchosting.server.api.UnderConstruction;

/** What the hub tells players about games that are {@link UnderConstruction}. */
final class ClosedGames {

    private static final Sound REFUSED =
            Sound.sound(Key.key("block.beacon.deactivate"), Sound.Source.MASTER, .5f, 1.6f);

    private ClosedGames() {}

    /** True if the game is still being built and this player may not go in. */
    static boolean closedFor(Player player, String gameId) {
        return !UnderConstruction.mayEnter(gameId, player::hasPermission);
    }

    /** Tells the player why they cannot go into the game. */
    static void refuse(Player player, String gameId) {
        String name = HubDestination.byGameId(gameId)
                .map(game -> "Gra „" + game.displayName() + "”")
                .orElse("Ta gra");
        player.sendActionBar(HubText.text(
                "<yellow>⚠ <game> jest w budowie.</yellow> <gray>Na razie nie wpuszczamy graczy.",
                Placeholder.unparsed("game", name)));
        player.playSound(REFUSED);
    }
}
