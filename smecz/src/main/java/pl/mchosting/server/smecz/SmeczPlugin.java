package pl.mchosting.server.smecz;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.util.random.RandomGenerator;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import pl.mchosting.server.api.ActivitySource;
import pl.mchosting.server.api.PlayableGame;
import pl.mchosting.server.api.ResetPlan;
import pl.mchosting.server.api.ShopSection;

/**
 * Smecz!: arcade volleyball. Players queue from the hub (menu or island portal) for 1v1, 2v2 or
 * 3v3, or train against a bot, on courts in the world {@code smecz} on the hub server.
 */
public final class SmeczPlugin extends JavaPlugin {

    private Arenas arenas;
    private SmeczGame game;

    @Override
    public void onLoad() {
        // Gloves, trails, shows and the right to a jersey are cosmetics of the account; only its design is here.
        ResetPlan plan = new ResetPlan(getName())
                .wipeFiles("ranking.txt", "ranking Smecza")
                .wipeFiles("ranking.txt.bak", "ranking Smecza")
                .wipeFiles("ranking.txt.tmp", "ranking Smecza")
                .keepFiles("boiska-zbudowane", "znacznik zbudowanych boisk")
                .keepOnPlayers("mchosting:smecz_koszulka", "wygląd kupionych koszulek");
        getServer().getServicesManager().register(ResetPlan.class, plan, this, ServicePriority.Normal);
    }

    @Override
    public void onEnable() {
        arenas = new Arenas(this);
        arenas.loadIfBuilt();
        game = new SmeczGame(this, arenas, RandomGenerator.getDefault());
        game.loadRanking();
        getServer().getScheduler().runTask(this, () -> arenas.rebuildIfOutdated(game.lobby()::decorate));

        getServer().getPluginManager().registerEvents(new GameListener(game), this);
        getServer().getPluginManager().registerEvents(new Menu.Clicks(), this);
        getServer().getScheduler().runTaskTimer(this, game::tick, 1L, 1L);

        getServer()
                .getServicesManager()
                .register(PlayableGame.class, new SmeczGameEntry(getServer(), game), this, ServicePriority.Normal);
        getServer()
                .getServicesManager()
                .register(ActivitySource.class, new SmeczActivity(game, getServer()), this, ServicePriority.Normal);
        getServer()
                .getServicesManager()
                .register(
                        ShopSection.class,
                        new SmeczShopSection(getServer(), game, game.shop()),
                        this,
                        ServicePriority.Normal);
        getServer()
                .getServicesManager()
                .register(
                        ShopSection.class,
                        new SmeczOutfitSection(getServer(), game.shop()),
                        this,
                        ServicePriority.Normal);

        SmeczCommands commands = new SmeczCommands(game);
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            event.registrar().register(commands.play(), "Smecz!: siatkówka, wybór meczu");
            event.registrar().register(commands.admin(), "Smecz!: budowanie boisk (dla obsługi)");
        });
    }

    @Override
    public void onDisable() {
        if (game != null) {
            game.shutdown();
        }
        if (arenas != null) {
            arenas.release();
        }
    }
}
