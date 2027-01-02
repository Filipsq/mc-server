package pl.mchosting.server.rangi;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.io.IOException;
import java.util.List;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import pl.mchosting.server.api.RankService;
import pl.mchosting.server.api.ResetPlan;

/**
 * Player ranks (Owner, Admin, Moderator...): the tag in chat, above the head and in Tab, the
 * permissions for staff commands of the other plugins, and {@code /ranga} to give them. Also keeps
 * spam and bots off the chat.
 */
public final class RangiPlugin extends JavaPlugin {

    private static final long SAVE_TICKS = 20L * 5;
    private static final long TEAM_SYNC_TICKS = 20L;
    private static final long FORGET_TICKS = 20L * 60;

    private RankStore store;
    private Ranks ranks;

    @Override
    public void onLoad() {
        ResetPlan plan = new ResetPlan(getName())
                .keepFiles("rangi.txt", "rangi")
                .wipeFiles("rangi.txt.tmp", "niedokończone zapisy");
        getServer().getServicesManager().register(ResetPlan.class, plan, this, ServicePriority.Normal);
    }

    @Override
    public void onEnable() {
        store = new RankStore(getDataPath(), getLogger());
        RankBook book;
        try {
            book = store.load();
        } catch (IOException e) {
            store = null;
            throw new IllegalStateException("Could not read the ranks, fix or move rangi.txt", e);
        }
        ranks = new Ranks(this, book);
        getServer()
                .getServicesManager()
                .register(RankService.class, new RankLookup(book), this, ServicePriority.Normal);
        getServer().getPluginManager().registerEvents(new RankListener(ranks), this);
        ChatGuard guard = new ChatGuard();
        ChatGuardListener guardListener = new ChatGuardListener(this, guard);
        getServer().getPluginManager().registerEvents(guardListener, this);
        getServer()
                .getScheduler()
                .runTaskTimer(this, () -> guard.forgetOld(ChatGuardListener.now()), FORGET_TICKS, FORGET_TICKS);
        // After a reload players are already online.
        getServer().getOnlinePlayers().forEach(guardListener::note);
        getServer().getOnlinePlayers().forEach(ranks::apply);
        getServer().getScheduler().runTaskTimer(this, () -> store.saveIfChanged(book), SAVE_TICKS, SAVE_TICKS);
        getServer().getScheduler().runTaskTimer(this, ranks::syncTeams, TEAM_SYNC_TICKS, TEAM_SYNC_TICKS);
        // Once the worlds (and with them the main scoreboard) are loaded.
        getServer().getScheduler().runTask(this, ranks::resetTeams);

        RankCommand command = new RankCommand(getServer(), ranks);
        getLifecycleManager()
                .registerEventHandler(
                        LifecycleEvents.COMMANDS,
                        event -> event.registrar()
                                .register(command.create(), "Rangi graczy: podgląd i nadawanie", List.of("rangi")));
        getLifecycleManager()
                .registerEventHandler(
                        LifecycleEvents.COMMANDS,
                        event -> event.registrar().register(FlyCommand.create(), "Latanie dla obsługi serwera"));
        ChatCommand chat = new ChatCommand(getServer(), guard);
        getLifecycleManager()
                .registerEventHandler(
                        LifecycleEvents.COMMANDS,
                        event -> event.registrar().register(chat.create(), "Pilnowanie czatu przez obsługę"));
    }

    @Override
    public void onDisable() {
        if (store != null && ranks != null) {
            // Server is stopping: the only moment we wait for the disk on the main thread.
            store.close(ranks.book());
        }
    }
}
