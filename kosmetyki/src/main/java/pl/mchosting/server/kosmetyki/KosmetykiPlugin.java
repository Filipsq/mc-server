package pl.mchosting.server.kosmetyki;

import com.mojang.brigadier.Command;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.util.List;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import pl.mchosting.server.api.Outfits;
import pl.mchosting.server.api.ProfileService;
import pl.mchosting.server.api.RankService;
import pl.mchosting.server.api.ResetPlan;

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
    private final EffectSettings effects = new EffectSettings();
    private NamespacedKey hideOthersKey;

    @Override
    public void onLoad() {
        // What was bought is in the account. Here are only the choices made with it.
        ResetPlan plan = new ResetPlan(getName())
                .keepFiles("zestawy/*.txt", "zapisane stroje")
                .wipeFiles("zestawy/*.tmp", "niedokończone zapisy")
                .keepFiles("ulubione/*.txt", "ulubione kosmetyki")
                .wipeFiles("ulubione/*.tmp", "niedokończone zapisy")
                .keepOnPlayers("mchostingkosmetyki:ukryj_efekty_innych", "ustawienie „ukryj efekty innych”");
        getServer().getServicesManager().register(ResetPlan.class, plan, this, ServicePriority.Normal);
    }

    @Override
    public void onEnable() {
        ProfileService profiles = getServer().getServicesManager().load(ProfileService.class);
        if (profiles == null) {
            throw new IllegalStateException("MchostingCore did not register ProfileService");
        }
        Accounts accounts =
                new Accounts(profiles, () -> getServer().getServicesManager().load(RankService.class));
        TryOns tryOns = new TryOns();
        hideOthersKey = new NamespacedKey(this, "ukryj_efekty_innych");
        looks = new LookStore(this);
        favourites = new FavouriteStore(this);
        Suits suits = new Suits(this, accounts, tryOns);
        Hands hands = new Hands(getServer());
        wearers = new Wearers(this, tryOns, Riders.create(getServer(), getLogger()), suits, hands, effects);
        wearers.removeLeftovers();
        shop = new ShopMenu(getServer(), accounts, tryOns, looks, favourites, effects, this::saveEffects);
        getServer().getServicesManager().register(Outfits.class, suits, this, ServicePriority.Normal);
        getServer().getPluginManager().registerEvents(wearers, this);
        getServer().getPluginManager().registerEvents(hands, this);
        getServer().getPluginManager().registerEvents(new Menu.Clicks(), this);
        getServer().getPluginManager().registerEvents(this, this);
        getServer().getScheduler().runTaskTimer(this, wearers::tick, 1L, 1L);
        for (Player online : getServer().getOnlinePlayers()) {
            looks.load(online.getUniqueId());
            favourites.load(online.getUniqueId());
            loadEffects(online);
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
                                                .then(Commands.literal("efekty").executes(context -> {
                                                    shop.toggleEffects((Player)
                                                            context.getSource().getExecutor());
                                                    return Command.SINGLE_SUCCESS;
                                                }))
                                                .then(Commands.literal("garderoba")
                                                        .executes(context -> {
                                                            shop.wardrobe((Player) context.getSource()
                                                                    .getExecutor());
                                                            return Command.SINGLE_SUCCESS;
                                                        }))
                                                .build(),
                                        "Sklep za mcoiny: stroje, czapki, aury, ozdoby i pety",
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
        loadEffects(event.getPlayer());
    }

    /** The setting lives in the player's own data, which the server saves with the player. */
    private void loadEffects(Player player) {
        effects.set(
                player.getUniqueId(),
                player.getPersistentDataContainer().getOrDefault(hideOthersKey, PersistentDataType.BOOLEAN, false));
    }

    private void saveEffects(Player player) {
        player.getPersistentDataContainer()
                .set(hideOthersKey, PersistentDataType.BOOLEAN, effects.hidesOthers(player.getUniqueId()));
    }

    @EventHandler
    void onQuit(PlayerQuitEvent event) {
        shop.forget(event.getPlayer().getUniqueId());
        looks.forget(event.getPlayer().getUniqueId());
        favourites.forget(event.getPlayer().getUniqueId());
        effects.forget(event.getPlayer().getUniqueId());
    }
}
