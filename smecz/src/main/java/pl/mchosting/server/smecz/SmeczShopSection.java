package pl.mchosting.server.smecz;

import java.util.List;
import java.util.UUID;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import pl.mchosting.server.api.ShopSection;

/** The ball shop (everything around the ball) as a section of {@code /kosmetyki}, open only in the Smecz! lobby. */
final class SmeczShopSection implements ShopSection {

    private final Server server;
    private final SmeczGame game;
    private final SmeczShop shop;

    SmeczShopSection(Server server, SmeczGame game, SmeczShop shop) {
        this.server = server;
        this.game = game;
        this.shop = shop;
    }

    @Override
    public String key() {
        return "SMECZ";
    }

    @Override
    public String title() {
        return "Smecz! • efekty piłki";
    }

    @Override
    public List<String> description() {
        return List.of("Ślady piłki, efekty punktu i animacje.", "Kupisz je w lobby Smecz!.");
    }

    @Override
    public boolean available(UUID playerId) {
        return game.inLobby(playerId);
    }

    @Override
    public void open(UUID playerId) {
        Player player = server.getPlayer(playerId);
        if (player != null) {
            shop.open(player);
        }
    }
}
