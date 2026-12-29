package pl.mchosting.server.hub;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import pl.mchosting.server.api.DailyReward;
import pl.mchosting.server.api.FishingGame;
import pl.mchosting.server.api.PlayableGame;
import pl.mchosting.server.api.PlayerProfile;
import pl.mchosting.server.api.ProfileService;
import pl.mchosting.server.api.Stats;

/** Profile menu: the player and a card for each open game, with their progress where the game reports it. */
final class ProfileMenu {

    private static final ZoneId POLAND = DailyReward.NETWORK_ZONE;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    // Six rows: with the resource pack, the window's header covers row 0.
    private static final int SIZE = 54;
    private static final int HEAD_SLOT = 13;
    // One row of game cards under the head, with a gap between them.
    private static final int LOWY_SLOT = 28;
    private static final int SMECZ_SLOT = 30;
    private static final int LEGENDY_SLOT = 32;
    private static final int LOWISKO_SLOT = 34;
    private static final int CLOSE_SLOT = 53;

    private static final String LEGENDY = "legendy";

    private final ProfileService profiles;
    private final HubGames games;
    private final Departures departures;

    ProfileMenu(ProfileService profiles, HubGames games, Departures departures) {
        this.profiles = profiles;
        this.games = games;
        this.departures = departures;
    }

    void open(Player player) {
        profiles.profile(player.getUniqueId())
                .ifPresent(profile -> build(player, profile).open(player));
    }

    private Menu build(Player player, PlayerProfile profile) {
        Component title = HubPack.active(player.getServer())
                ? Component.text(HubPack.window(HubPack.PROFILE_WINDOW), NamedTextColor.WHITE)
                        .font(HubPack.WINDOWS)
                : HubText.text("<dark_green>Twój profil");
        Menu menu = new Menu(SIZE, title);

        ItemStack head = ItemStack.of(Material.PLAYER_HEAD);
        head.editMeta(SkullMeta.class, meta -> {
            meta.setOwningPlayer(player);
            meta.customName(HubText.item("<yellow><name>", Placeholder.unparsed("name", player.getName())));
            meta.lore(List.of(HubText.item(
                    "<gray>Gra od: <white><date>",
                    Placeholder.unparsed("date", DATE.format(profile.firstJoin().atZone(POLAND))))));
        });
        menu.set(HEAD_SLOT, head);

        gameCard(
                menu,
                LOWY_SLOT,
                player,
                Stats.LOWY,
                Material.BOW,
                "<gold><b>Łowcy Okazów",
                List.of(
                        "<gray>Wejścia do gry: <white>" + profile.stat(Stats.gamesPlayed(Stats.LOWY)),
                        "<gray>Mcoiny: <aqua>" + profile.mcoins()));
        gameCard(menu, SMECZ_SLOT, player, Stats.SMECZ, Material.SNOWBALL, "<gold><b>Smecz!", List.of());
        gameCard(menu, LEGENDY_SLOT, player, LEGENDY, Material.NETHER_STAR, "<gold><b>Legendy", List.of());
        gameCard(
                menu,
                LOWISKO_SLOT,
                player,
                FishingGame.ID,
                Material.FISHING_ROD,
                "<gold><b>" + FishingGame.NAME,
                List.of());
        ItemStack close = item(Material.BARRIER, "<red>Zamknij", List.of());
        menu.set(
                CLOSE_SLOT,
                HubPack.active(player.getServer()) ? ModeMenu.withModel(close, "gui/close") : close,
                clicked -> clicked.closeInventory());
        return menu;
    }

    /** A game's card: its own profile lines, then {@code extra}, then how to play it. */
    private void gameCard(
            Menu menu, int slot, Player player, String gameId, Material icon, String name, List<String> extra) {
        Optional<PlayableGame> game = games.game(gameId);
        List<String> lore = new ArrayList<>();
        game.ifPresent(found -> lore.addAll(found.profileLines(player.getUniqueId())));
        lore.addAll(extra);
        if (!lore.isEmpty()) {
            lore.add("");
        }
        boolean closed = ClosedGames.closedFor(player, gameId);
        lore.add(
                game.isEmpty()
                        ? "<red>Gra jest teraz wyłączona"
                        : closed ? "<yellow>⚠ W budowie, jeszcze nie wpuszczamy" : "<yellow>Kliknij, aby zagrać");
        menu.set(slot, item(icon, name, lore), clicked -> {
            if (ClosedGames.closedFor(clicked, gameId)) {
                ClosedGames.refuse(clicked, gameId);
            } else if (games.isOpen(gameId, clicked)) {
                clicked.closeInventory();
                departures.go(clicked, gameId);
            }
        });
    }

    private static ItemStack item(Material material, String name, List<String> lore) {
        ItemStack stack = ItemStack.of(material);
        stack.editMeta(meta -> {
            meta.customName(HubText.item(name));
            meta.lore(lore.stream()
                    .map(line -> line.isEmpty() ? Component.empty() : HubText.item(line))
                    .toList());
        });
        return stack;
    }
}
