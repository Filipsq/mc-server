package pl.mchosting.server.znajomi;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.io.IOException;
import java.time.Clock;
import java.util.List;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import pl.mchosting.server.api.FriendService;
import pl.mchosting.server.api.ResetPlan;

/**
 * Friends for the whole server: inviting, the list with where each friend plays, and joining
 * them. Every mode tells where its players are through {@code ActivitySource}; this plugin only
 * asks them.
 */
public final class ZnajomiPlugin extends JavaPlugin {

    private static final long SAVE_TICKS = 20L * 10;
    private static final long CLEANUP_TICKS = 20L * 60;

    private FriendStore store;
    private Friends friends;

    @Override
    public void onLoad() {
        ResetPlan plan = new ResetPlan(getName())
                .keepFiles("znajomi.txt", "znajomi")
                .wipeFiles("znajomi.txt.tmp", "niedokończone zapisy");
        getServer().getServicesManager().register(ResetPlan.class, plan, this, ServicePriority.Normal);
    }

    @Override
    public void onEnable() {
        store = new FriendStore(getDataPath(), getLogger());
        FriendBook book;
        try {
            book = store.load();
        } catch (IOException e) {
            store = null;
            throw new IllegalStateException("Could not read the friend list, fix or move znajomi.txt", e);
        }
        friends = new Friends(getServer(), book, Clock.systemUTC());
        getServer().getServicesManager().register(FriendService.class, friends, this, ServicePriority.Normal);
        getServer().getPluginManager().registerEvents(new FriendListener(friends), this);
        getServer().getPluginManager().registerEvents(new Menu.Clicks(), this);
        getServer().getScheduler().runTaskTimer(this, () -> store.saveIfChanged(book), SAVE_TICKS, SAVE_TICKS);
        getServer()
                .getScheduler()
                .runTaskTimer(this, () -> book.forgetExpired(friends.now()), CLEANUP_TICKS, CLEANUP_TICKS);

        FriendCommands commands = new FriendCommands(friends);
        getLifecycleManager()
                .registerEventHandler(
                        LifecycleEvents.COMMANDS,
                        event -> event.registrar()
                                .register(
                                        commands.create(),
                                        "Znajomi: lista, zaproszenia i dołączanie",
                                        List.of("przyjaciele", "friends", "friend")));
    }

    @Override
    public void onDisable() {
        if (store != null && friends != null) {
            // Server is stopping: the only moment we wait for the disk on the main thread.
            store.close(friends.book());
        }
    }
}
