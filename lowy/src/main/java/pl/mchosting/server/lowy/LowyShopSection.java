package pl.mchosting.server.lowy;

import java.util.List;
import java.util.UUID;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import pl.mchosting.server.api.ShopSection;

/**
 * The crates and the shot trails of Łowcy Okazów as sections of the network's mcoin shop
 * ({@code /kosmetyki}), shown only while the player is in the game.
 */
final class LowyShopSection implements ShopSection {

    enum Kind {
        SKRZYNKI("Skrzynki Łowców", List.of("Koło losujące: mnożniki i pieniądze.", "Otwierasz kluczem.")),
        SLADY("Ślady strzałów", List.of("Sam wygląd Twoich strzałów."));

        private final String title;
        private final List<String> description;

        Kind(String title, List<String> description) {
            this.title = title;
            this.description = description;
        }
    }

    private final Server server;
    private final HuntGame game;
    private final McoinShop shop;
    private final Kind kind;

    LowyShopSection(Server server, HuntGame game, McoinShop shop, Kind kind) {
        this.server = server;
        this.game = game;
        this.shop = shop;
        this.kind = kind;
    }

    @Override
    public String key() {
        return kind.name();
    }

    @Override
    public String title() {
        return kind.title;
    }

    @Override
    public List<String> description() {
        return kind.description;
    }

    @Override
    public boolean available(UUID playerId) {
        return game.playing(playerId);
    }

    @Override
    public void open(UUID playerId) {
        Player player = server.getPlayer(playerId);
        if (player == null) {
            return;
        }
        game.hunter(player).ifPresent(hunter -> {
            switch (kind) {
                case SKRZYNKI -> shop.crates(player, hunter);
                case SLADY -> shop.trails(player, hunter);
            }
        });
    }
}
