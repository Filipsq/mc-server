package pl.mchosting.server.hub;

import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import pl.mchosting.server.api.FriendService;

/** Makes hotbar items do their job and stops players from moving them around. */
final class HubItemListener implements Listener {

    private final HubItems items;
    private final ModeMenu modeMenu;
    private final ProfileMenu profileMenu;
    private final PlayerVisibility visibility;
    private final HubSettings settings;
    private final ReturnListener returns;
    private final Plugin plugin;

    HubItemListener(
            Plugin plugin,
            HubItems items,
            ModeMenu modeMenu,
            ProfileMenu profileMenu,
            PlayerVisibility visibility,
            ReturnListener returns,
            HubSettings settings) {
        this.plugin = plugin;
        this.items = items;
        this.settings = settings;
        this.modeMenu = modeMenu;
        this.profileMenu = profileMenu;
        this.visibility = visibility;
        this.returns = returns;
    }

    @EventHandler(priority = EventPriority.LOW)
    void onUse(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || event.getAction() == Action.PHYSICAL) {
            return;
        }
        items.identify(event.getItem()).ifPresent(item -> {
            event.setUseItemInHand(Event.Result.DENY);
            event.setUseInteractedBlock(Event.Result.DENY);
            Player player = event.getPlayer();
            if (!settings.login.ready(player)) return;
            switch (item) {
                case MODE_SELECTOR -> modeMenu.open(player);
                case PROFILE -> profileMenu.open(player);
                case FRIENDS -> openFriends(player);
                case SHOP -> player.performCommand("kosmetyki");
                case PLAYER_SERVERS ->
                    player.sendMessage(HubText.text(
                            "<aqua>Menu serwerów graczy będzie wkrótce. Na razie zajrzyj do Alei serwerów (kompas)."));
                case HIDE_PLAYERS -> visibility.toggle(player);
                case RETURN -> ReturnAction.send(player, returns);
            }
        });
    }

    private static void openFriends(Player player) {
        FriendService friends = player.getServer().getServicesManager().load(FriendService.class);
        if (friends == null) {
            player.sendMessage(HubText.text("<yellow>Znajomi są chwilowo niedostępni."));
        } else {
            friends.openMenu(player.getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        // The hotbar items stay put for everyone, also for builders in creative (who could
        // otherwise throw them out or delete them in the creative inventory).
        if (!canEditInventory(player) || (settings.isHubWorld(player.getWorld()) && touchesHubItem(event))) {
            event.setCancelled(true);
            resync(player);
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    void onDrop(PlayerDropItemEvent event) {
        if (items.identify(event.getItemDrop().getItemStack()).isPresent()) {
            event.setCancelled(true);
            resync(event.getPlayer());
        }
    }

    private boolean touchesHubItem(InventoryClickEvent event) {
        if (isHubItem(event.getCurrentItem()) || isHubItem(event.getCursor())) {
            return true;
        }
        int button = event.getHotbarButton();
        return button >= 0 && isHubItem(event.getWhoClicked().getInventory().getItem(button));
    }

    private boolean isHubItem(ItemStack stack) {
        return items.identify(stack).isPresent();
    }

    /** A creative client already shows the item gone; send it the real inventory again. */
    private void resync(Player player) {
        player.getServer().getScheduler().runTask(plugin, player::updateInventory);
    }

    @EventHandler(priority = EventPriority.LOW)
    void onSwapHands(PlayerSwapHandItemsEvent event) {
        if (!canEditInventory(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    private boolean canEditInventory(Player player) {
        if (!settings.isHubWorld(player.getWorld())) {
            return true;
        }
        return player.hasPermission(HubPermissions.BUILD) && player.getGameMode() == GameMode.CREATIVE;
    }
}
