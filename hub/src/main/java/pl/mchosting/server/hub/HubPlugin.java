package pl.mchosting.server.hub;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.time.Clock;
import java.util.Map;
import java.util.stream.Collectors;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import pl.mchosting.server.api.ActivitySource;
import pl.mchosting.server.api.LobbyService;
import pl.mchosting.server.api.ParkourCourses;
import pl.mchosting.server.api.ProfileService;
import pl.mchosting.server.api.ResetPlan;

public final class HubPlugin extends JavaPlugin {

    private static final long SIDEBAR_REFRESH_TICKS = 20L;
    private static final long GATE_CHECK_TICKS = 1L;

    private RatingStore ratings;
    private SceneStage stage;

    @Override
    public void onLoad() {
        // Everything here is set by staff, and ratings of games are the players' opinions, not progress.
        ResetPlan plan = new ResetPlan(getName())
                .keepFiles("config.yml", "ustawienia huba")
                .keepFiles("config.yml.broken", "ustawienia huba")
                .keepFiles("ratings.txt", "oceny gier")
                .wipeFiles("ratings.txt.tmp", "niedokończone zapisy")
                .keepOnWorlds("mchostinghub:map", "znacznik zbudowanej mapy");
        getServer().getServicesManager().register(ResetPlan.class, plan, this, ServicePriority.Normal);
    }

    @Override
    public void onEnable() {
        ProfileService profiles = getServer().getServicesManager().load(ProfileService.class);
        if (profiles == null) {
            throw new IllegalStateException("MchostingCore did not register ProfileService");
        }
        HubGames games = new HubGames(getServer());
        // Loaded before config.yml, so the spawn saved in this world can be read.
        HubPlan plan = HubPlan.create();
        HubWorld hub = new HubWorld(this);
        World world = hub.load(plan);
        IslandFarewell.clean(getDataPath().resolve("config.yml"), getLogger());
        ConfigRepair.ensureReadable(getDataPath().resolve("config.yml"), getLogger());
        saveDefaultConfig();

        HubSettings settings = new HubSettings(this);
        // The spawn and the gates always follow the map.
        settings.moveHub(spawn(world), gates(world, plan));
        HubItems items = new HubItems(this);
        HubSidebar sidebar = new HubSidebar(getServer(), profiles);
        PlayerVisibility visibility = new PlayerVisibility(this, settings, items);
        ratings = new RatingStore(this);
        ratings.load();
        Departures departures = new Departures(this, games);
        ModeMenu modeMenu = new ModeMenu(getServer(), settings, games, departures, profiles, ratings);
        ProfileMenu profileMenu = new ProfileMenu(profiles, games, departures);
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
        plugins.registerEvents(new LeapListener(getServer(), settings), this);
        plugins.registerEvents(new MenuListener(this), this);
        GateListener gateListener = new GateListener(getServer(), settings, games, departures);
        plugins.registerEvents(gateListener, this);
        plugins.registerEvents(departures, this);
        getServer().getScheduler().runTaskTimer(this, departures::tick, 1L, 1L);
        getServer().getScheduler().runTaskTimer(this, gateListener::tick, GATE_CHECK_TICKS, GATE_CHECK_TICKS);

        getServer().getScheduler().runTaskTimer(this, sidebar::updateAll, SIDEBAR_REFRESH_TICKS, SIDEBAR_REFRESH_TICKS);
        stage = new SceneStage(this, world, plan.scene(), games);
        plugins.registerEvents(new HostListener(stage, settings, gateListener, modeMenu), this);
        getServer().getScheduler().runTaskTimer(this, stage::tick, SceneStage.STEP_TICKS, SceneStage.STEP_TICKS);
        // After the first tick, when the games and the parkour, which load after the hub, are there.
        getServer().getScheduler().runTask(this, () -> {
            stage.open();
            ParkourCourses courses = getServer().getServicesManager().load(ParkourCourses.class);
            if (courses != null) {
                courses.offer(Climb.course(world.getName()));
            }
        });

        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            event.registrar().register(HubCommands.spawn(settings), "Wraca na spawn huba");
            event.registrar().register(HubCommands.play(modeMenu), "Otwiera menu gier");
            event.registrar().register(HubCommands.dailyReward(profiles), "Odbiera codzienną nagrodę");
            event.registrar().register(HubCommands.admin(settings, hub, this), "Ustawienia huba (dla obsługi)");
            event.registrar().register(HubCommands.goBack(returns), "Powrót na poprzedni serwer z mchosting.pl");
        });
    }

    private static Location spawn(World world) {
        HubPlan.Spot spot = HubPlan.SPAWN;
        return new Location(world, spot.x(), spot.y(), spot.z(), spot.yaw(), spot.pitch());
    }

    private static Map<String, GateRegion> gates(World world, HubPlan plan) {
        return plan.gates().stream()
                .collect(Collectors.toMap(
                        HubPlan.Gate::gameId,
                        gate -> GateRegion.between(
                                world.getName(),
                                gate.minX(),
                                gate.minY(),
                                gate.minZ(),
                                gate.maxX(),
                                gate.maxY(),
                                gate.maxZ())));
    }

    @Override
    public void onDisable() {
        BorrowedInventory.giveBackAll(getServer());
        if (stage != null) {
            stage.close();
        }
        if (ratings != null) {
            ratings.close();
        }
    }
}
