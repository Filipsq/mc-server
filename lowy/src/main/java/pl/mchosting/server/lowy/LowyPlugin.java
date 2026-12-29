package pl.mchosting.server.lowy;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.time.Clock;
import java.util.random.RandomGenerator;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import pl.mchosting.server.api.ActivitySource;
import pl.mchosting.server.api.PlayableGame;
import pl.mchosting.server.api.PrizeRace;
import pl.mchosting.server.api.ResetPlan;
import pl.mchosting.server.api.ShopSection;

/**
 * Łowcy Okazów: shoot animals on the hunting fields, keep them in a pen, earn coins every second,
 * buy better weapons and training targets. Runs on the hub server in its own world.
 */
public final class LowyPlugin extends JavaPlugin {

    private static final long SECOND = 20L;

    private HunterStore store;
    private GameWorld gameWorld;
    private HuntGame game;
    private CrateWheel wheel;
    private CrateShow show;
    private CrateBoards boards;

    @Override
    public void onLoad() {
        getServer()
                .getServicesManager()
                .register(ResetPlan.class, LowyReset.plan(getDataPath()), this, ServicePriority.Normal);
    }

    @Override
    public void onEnable() {
        store = new HunterStore(getDataPath(), getLogger());
        gameWorld = new GameWorld(this);
        gameWorld.loadIfBuilt();
        RandomGenerator random = RandomGenerator.getDefault();
        game = new HuntGame(this, store, gameWorld, random);
        show = new CrateShow(this, game);
        wheel = new CrateWheel(this, random);
        McoinShop shop = new McoinShop(this, game, show, wheel, random);
        boards = new CrateBoards(this, game, shop);
        shop.reload();
        game.afterCatch(shop::afterCatch);
        Menus menus = new Menus(game, shop);
        for (LowyShopSection.Kind kind : LowyShopSection.Kind.values()) {
            getServer()
                    .getServicesManager()
                    .register(
                            ShopSection.class,
                            new LowyShopSection(getServer(), game, shop, kind),
                            this,
                            ServicePriority.Normal);
        }
        FriendVisits visits = new FriendVisits(getServer(), game);
        getServer().getScheduler().runTaskTimer(this, visits::tickSecond, SECOND, SECOND);
        getServer()
                .getServicesManager()
                .register(
                        ActivitySource.class,
                        new LowyActivity(game, getServer(), visits),
                        this,
                        ServicePriority.Normal);
        if (gameWorld.ready()) {
            game.open();
        }

        TeamPanel panel = new TeamPanel(this, game, menus);
        getServer()
                .getPluginManager()
                .registerEvents(
                        new GameListener(this, game, menus, panel, new MachineMenus(this, game, shop, random), boards),
                        this);
        getServer().getPluginManager().registerEvents(new Menu.Clicks(), this);
        getServer().getPluginManager().registerEvents(wheel, this);
        getServer().getPluginManager().registerEvents(show, this);
        getServer().getScheduler().runTaskTimer(this, game::tickSecond, SECOND, SECOND);
        getServer().getScheduler().runTaskTimer(this, game::tickFast, 1L, 1L);
        getServer().getScheduler().runTaskTimer(this, boards::tick, 1L, 1L);
        getServer().getScheduler().runTaskTimer(this, panel::tick, SECOND / 2, SECOND / 2);
        Tutorial tutorial = new Tutorial(this, game);
        game.onSignal(tutorial::signal);
        getServer().getScheduler().runTaskTimer(this, tutorial::tick, SECOND / 2, SECOND / 2);

        getServer()
                .getServicesManager()
                .register(PlayableGame.class, new LowyGameEntry(getServer(), game), this, ServicePriority.Normal);

        LowyRace race = new LowyRace(this, Clock.systemUTC());
        race.load();
        game.onRanking(race::update);
        getServer().getServicesManager().register(PrizeRace.class, race, this, ServicePriority.Normal);

        Trading trading = new Trading(this, game);
        LowyCommands commands = new LowyCommands(this, game, menus, shop, tutorial);
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            event.registrar().register(commands.play(), "Łowcy Okazów: wejście do gry i menu");
            event.registrar().register(commands.admin(), "Łowcy Okazów: mapa i testy (dla obsługi)");
            event.registrar().register(commands.trade(trading), "Łowcy Okazów: handel zwierzętami");
        });
    }

    @Override
    public void onDisable() {
        if (boards != null) {
            // Rewards of crates still opening go to the players before saving.
            show.finishAll();
            wheel.finishAll();
            boards.closeAll();
        }
        if (game != null) {
            game.shutdown();
        }
        if (gameWorld != null) {
            gameWorld.release();
        }
        if (store != null) {
            store.saveAll();
            store.close();
        }
    }
}
