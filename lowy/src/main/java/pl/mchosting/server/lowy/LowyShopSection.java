package pl.mchosting.server.lowy;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import pl.mchosting.server.api.ShopSection;

/**
 * The crates, the extras for shots and the classes of Łowcy Okazów as sections of the network's mcoin
 * shop ({@code /kosmetyki}), shown only while the player is in the game.
 */
final class LowyShopSection implements ShopSection {

    enum Kind {
        SKRZYNKI("Skrzynki Łowców", List.of("Mnożniki i worki monet.", "Otwierasz po 1, 5 albo 10 naraz.")),
        DODATKI("Dodatki do strzału", List.of("Iskierki, Wstęga i Finał: sam wygląd,", "działa z każdą bronią.")),
        KLASY("Klasy łowców", List.of("Więcej monet, zasięgu lub szczęścia", "albo tańsza broń. Nosisz jedną naraz."));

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
                case SKRZYNKI -> shop.crates(player, hunter, Optional.of(back -> back.performCommand("kosmetyki")));
                case DODATKI -> shop.extras(player, hunter, back -> back.performCommand("kosmetyki"));
                case KLASY -> shop.classes(player, hunter, Optional.of(back -> back.performCommand("kosmetyki")));
            }
        });
    }
}
