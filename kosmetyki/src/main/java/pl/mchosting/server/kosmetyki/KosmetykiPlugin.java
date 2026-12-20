package pl.mchosting.server.kosmetyki;

import com.mojang.brigadier.Command;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import pl.mchosting.server.api.ProfileService;

/**
 * Cosmetics for mcoins on every server of the network: the shop ({@code /kosmetyki}) and showing
 * what players wear. What a player owns and wears is kept in their account (core), so it is the
 * same in the hub and in every mode.
 */
public final class KosmetykiPlugin extends JavaPlugin implements Listener {

    private Wearers wearers;
    private ShopMenu shop;
    private LookStore looks;
    private FavouriteStore favourites;

    @Override
    public void onEnable() {
        ProfileService profiles = getServer().getServicesManager().load(ProfileService.class);
        if (profiles == null) {
            throw new IllegalStateException("MchostingCore did not register ProfileService");
        }
        TryOns tryOns = new TryOns();
        looks = new LookStore(this);
        favourites = new FavouriteStore(this);
        wearers = new Wearers(this, profiles, tryOns, Riders.create(getServer(), getLogger()));
        wearers.removeLeftovers();
        shop = new ShopMenu(getServer(), profiles, tryOns, looks, favourites);
        getServer().getPluginManager().registerEvents(wearers, this);
        getServer().getPluginManager().registerEvents(new Menu.Clicks(), this);
        getServer().getPluginManager().registerEvents(this, this);
        getServer().getScheduler().runTaskTimer(this, wearers::tick, 1L, 1L);
        for (Player online : getServer().getOnlinePlayers()) {
            looks.load(online.getUniqueId());
            favourites.load(online.getUniqueId());
        }

        getLifecycleManager()
                .registerEventHandler(
                        LifecycleEvents.COMMANDS,
                        event -> event.registrar()
                                .register(
                                        Commands.literal("kosmetyki")
                                                .requires(source -> source.getExecutor() instanceof Player)
                                                .executes(context -> {
                                                    shop.open((Player)
                                                            context.getSource().getExecutor());
                                                    return Command.SINGLE_SUCCESS;
                                                })
                                                .build(),
                                        "Sklep za mcoiny: aury, peleryny, ozdoby, pety, czapki",
                                        List.of("sklep", "mcoin", "mcoiny")));
    }

    @Override
    public void onDisable() {
        // Without our click listener nothing would stop players taking the icons out of an open shop window.
        for (Player player : getServer().getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder(false) instanceof Menu) {
                player.closeInventory();
            }
        }
        if (wearers != null) {
            wearers.clearAll();
        }
    }

    @EventHandler
    void onJoin(PlayerJoinEvent event) {
        looks.load(event.getPlayer().getUniqueId());
        favourites.load(event.getPlayer().getUniqueId());
    }

    @EventHandler
    void onQuit(PlayerQuitEvent event) {
        shop.forget(event.getPlayer().getUniqueId());
        looks.forget(event.getPlayer().getUniqueId());
        favourites.forget(event.getPlayer().getUniqueId());
    }
}
