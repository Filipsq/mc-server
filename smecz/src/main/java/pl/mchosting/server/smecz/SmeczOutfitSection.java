package pl.mchosting.server.smecz;

import java.util.List;
import java.util.UUID;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import pl.mchosting.server.api.ShopSection;

/** The gloves and the personal jersey for matches, as a section of the general mcoin shop, open everywhere. */
final class SmeczOutfitSection implements ShopSection {

    private final Server server;
    private final SmeczShop shop;

    SmeczOutfitSection(Server server, SmeczShop shop) {
        this.server = server;
        this.shop = shop;
    }

    @Override
    public String key() {
        return "SMECZ_STROJE";
    }

    @Override
    public String title() {
        return "Smecz! • koszulki i rękawice";
    }

    @Override
    public List<String> description() {
        return List.of("Rękawice i własna koszulka z numerem", "do meczów w Smecz!.");
    }

    @Override
    public boolean available(UUID playerId) {
        return true;
    }

    @Override
    public void open(UUID playerId) {
        Player player = server.getPlayer(playerId);
        if (player != null) {
            shop.outfits(player);
        }
    }
}
