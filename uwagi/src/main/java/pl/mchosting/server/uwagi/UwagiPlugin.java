package pl.mchosting.server.uwagi;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.time.Clock;
import java.util.List;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import pl.mchosting.server.api.ResetPlan;

/**
 * Collects what players say about the server: ordinary chat and {@code /pomysl}. Kept for a week on
 * the server's disk; every evening the day's list goes to the server's log.
 */
public final class UwagiPlugin extends JavaPlugin {

    private static final long CHECK_TICKS = 20L * 30;

    private NoteStore store;

    /** What the full reset does with the files here; the core plugin asks for it when it is enabled. */
    @Override
    public void onLoad() {
        ResetPlan plan = new ResetPlan(getName()).keepFiles("zapisy/*", "uwagi graczy z ostatniego tygodnia");
        getServer().getServicesManager().register(ResetPlan.class, plan, this, ServicePriority.Normal);
    }

    @Override
    public void onEnable() {
        Clock clock = Clock.systemUTC();
        store = new NoteStore(getDataPath().resolve("zapisy"), getLogger());
        Whereabouts whereabouts = new Whereabouts(getServer());
        IdeaCommand ideas = new IdeaCommand(store, whereabouts, clock);
        Lists lists = new Lists(store, getLogger(), clock);
        ListCommand list = new ListCommand(lists);

        getServer().getPluginManager().registerEvents(new ChatListener(this, store, whereabouts, ideas, clock), this);
        // The first check half a minute after the start, so the list doesn't push the start's own lines away.
        getServer().getScheduler().runTaskTimer(this, lists::tick, CHECK_TICKS, CHECK_TICKS);
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            event.registrar().register(ideas.create(), "Zgłoś pomysł albo błąd", List.of("blad"));
            event.registrar().register(list.create(), "Lista uwag graczy do konsoli serwera");
        });
    }

    @Override
    public void onDisable() {
        if (store != null) {
            // Server is stopping: the only moment we wait for the disk on the main thread.
            store.close();
        }
    }
}
