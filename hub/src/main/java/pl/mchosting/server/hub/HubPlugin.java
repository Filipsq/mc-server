package pl.mchosting.server.hub;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.time.Clock;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import pl.mchosting.server.api.ActivitySource;
import pl.mchosting.server.api.LobbyService;
import pl.mchosting.server.api.ProfileService;

public final class HubPlugin extends JavaPlugin {

    private static final long SIDEBAR_REFRESH_TICKS = 20L;
    private static final long ISLAND_REFRESH_TICKS = 40L;
    private static final long GATE_CHECK_TICKS = 4L;

    private RatingStore ratings;
    private SiteSigns siteSigns;

    @Override
    public void onEnable() {
        ProfileService profiles = getServer().getServicesManager().load(ProfileService.class);
        if (profiles == null) {
            throw new IllegalStateException("MchostingCore did not register ProfileService");
        }
        HubGames games = new HubGames(getServer());
        // Loaded before config.yml, so the spawn saved in the island world can be read.
        IslandWorld islands = new IslandWorld(this, games);
        islands.load();
        ConfigRepair.ensureReadable(getDataPath().resolve("config.yml"), getLogger());
        saveDefaultConfig();

        HubSettings settings = new HubSettings(this);
        if (islands.built()) {
            // A game added since the map was built opens its portal here.
            IslandBuilder.refreshPortals(this, islands.load());
        }
        if (islands.built() && (settings.point(HubPoint.SPAWN).isEmpty() || settings.isHubWorld(islands.load()))) {
            // The island hub is up: keep its portal in step with the map, and the spawn too if it is lost.
            IslandBuilder.register(settings, islands.load(), IslandPlan.create());
        }
        HubItems items = new HubItems(this);
        HubSidebar sidebar = new HubSidebar(getServer(), profiles);
        PlayerVisibility visibility = new PlayerVisibility(this, items);
        ratings = new RatingStore(this);
        ratings.load();
        ModeMenu modeMenu = new ModeMenu(getServer(), settings, games, profiles, ratings);
        ProfileMenu profileMenu = new ProfileMenu(profiles, games);
        ReturnDirectory directory = new ReturnDirectory(
                settings.panelUrl(), new AllowedHosts(settings.returnDomains()), Clock.systemUTC(), getLogger());
        ReturnListener returns = new ReturnListener(this, directory, items, Clock.systemUTC());
        HubLobby lobby = new HubLobby(getServer(), settings, items, visibility, returns);

        getServer().getServicesManager().register(LobbyService.class, lobby, this, ServicePriority.Normal);
        // Lowest, so a mode that also runs in the hub world (a minigame queue) describes the player.
        getServer()
                .getServicesManager()
                .register(ActivitySource.class, new HubActivity(getServer(), lobby), this, ServicePriority.Lowest);

        PluginManager plugins = getServer().getPluginManager();
        plugins.registerEvents(new HubProtectionListener(settings), this);
        plugins.registerEvents(new HubJoinListener(this, profiles, settings, games, lobby, sidebar, visibility), this);
        plugins.registerEvents(
                new HubItemListener(this, items, modeMenu, profileMenu, visibility, returns, settings), this);
        plugins.registerEvents(returns, this);
        plugins.registerEvents(new MenuListener(this), this);
        GateListener gateListener = new GateListener(getServer(), settings, games);
        plugins.registerEvents(gateListener, this);
        getServer().getScheduler().runTaskTimer(this, gateListener::tick, GATE_CHECK_TICKS, GATE_CHECK_TICKS);

        getServer().getScheduler().runTaskTimer(this, sidebar::updateAll, SIDEBAR_REFRESH_TICKS, SIDEBAR_REFRESH_TICKS);
        getServer().getScheduler().runTaskTimer(this, islands::tick, ISLAND_REFRESH_TICKS, ISLAND_REFRESH_TICKS);
        siteSigns = new SiteSigns(this, islands);
        getServer().getScheduler().runTaskTimer(this, siteSigns::tick, SiteSigns.STEP_TICKS, SiteSigns.STEP_TICKS);

        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            event.registrar().register(HubCommands.spawn(settings), "Wraca na spawn huba");
            event.registrar().register(HubCommands.play(modeMenu), "Otwiera menu gier");
            event.registrar().register(HubCommands.dailyReward(profiles), "Odbiera codzienną nagrodę");
            event.registrar().register(HubCommands.admin(settings, islands, this), "Ustawienia huba (dla obsługi)");
            event.registrar().register(HubCommands.goBack(returns), "Powrót na poprzedni serwer z mchosting.pl");
        });
    }

    @Override
    public void onDisable() {
        BorrowedInventory.giveBackAll(getServer());
        if (siteSigns != null) {
            siteSigns.close();
        }
        if (ratings != null) {
            ratings.close();
        }
    }
}
