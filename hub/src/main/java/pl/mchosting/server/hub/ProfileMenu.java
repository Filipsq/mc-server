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
import pl.mchosting.server.api.PlayableGame;
import pl.mchosting.server.api.PlayerProfile;
import pl.mchosting.server.api.ProfileService;
import pl.mchosting.server.api.Stats;

/** Profile menu: the player and their progress in each game (Łowcy Okazów, Smecz!). */
final class ProfileMenu {

    private static final ZoneId POLAND = DailyReward.NETWORK_ZONE;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    // Six rows: with the resource pack, the window's header covers row 0.
    private static final int SIZE = 54;
    private static final int HEAD_SLOT = 13;
    private static final int LOWY_SLOT = 29;
    private static final int SMECZ_SLOT = 33;

    private final ProfileService profiles;
    private final HubGames games;

    ProfileMenu(ProfileService profiles, HubGames games) {
        this.profiles = profiles;
        this.games = games;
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

        Optional<PlayableGame> lowy = games.game(Stats.LOWY);
        List<String> lore = new ArrayList<>();
        lowy.ifPresent(game -> lore.addAll(game.profileLines(player.getUniqueId())));
        lore.add("<gray>Wejścia do gry: <white>" + profile.stat(Stats.gamesPlayed(Stats.LOWY)));
        lore.add("<gray>Mcoiny: <aqua>" + profile.mcoins());
        lore.add("");
        lore.add(lowy.isPresent() ? "<yellow>Kliknij, aby zagrać" : "<red>Gra jest teraz wyłączona");
        menu.set(LOWY_SLOT, item(Material.BOW, "<gold><b>Łowcy Okazów", lore), clicked -> {
            if (games.isOpen(Stats.LOWY)) {
                clicked.closeInventory();
                games.join(clicked.getUniqueId(), Stats.LOWY);
            }
        });

        Optional<PlayableGame> smecz = games.game(Stats.SMECZ);
        List<String> smeczLore = new ArrayList<>();
        smecz.ifPresent(game -> smeczLore.addAll(game.profileLines(player.getUniqueId())));
        smeczLore.add("");
        smeczLore.add(smecz.isPresent() ? "<yellow>Kliknij, aby zagrać" : "<red>Gra jest teraz wyłączona");
        menu.set(SMECZ_SLOT, item(Material.SNOWBALL, "<gold><b>Smecz!", smeczLore), clicked -> {
            if (games.isOpen(Stats.SMECZ)) {
                clicked.closeInventory();
                games.join(clicked.getUniqueId(), Stats.SMECZ);
            }
        });
        return menu;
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
