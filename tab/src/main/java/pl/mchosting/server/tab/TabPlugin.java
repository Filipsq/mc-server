package pl.mchosting.server.tab;

import java.time.Clock;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import pl.mchosting.server.api.ResetPlan;

/**
 * The Tab list of the whole server: the MC Hosting logo and players online at the top, the
 * monthly race for Minecraft Premium, friends online and the ping at the bottom, and rank badges
 * with game icons next to the nicks.
 */
public final class TabPlugin extends JavaPlugin implements Listener {

    /** Ticks between frames: five a second, smooth enough for the shine and cheap to send. */
    static final long FRAME_TICKS = 4L;

    private TabUpdater updater;

    @Override
    public void onLoad() {
        // Saves nothing, which the full reset has to hear from every plugin.
        ResetPlan plan = new ResetPlan(getName());
        getServer().getServicesManager().register(ResetPlan.class, plan, this, ServicePriority.Normal);
    }

    @Override
    public void onEnable() {
        updater = new TabUpdater(getServer(), Clock.systemUTC());
        getServer().getPluginManager().registerEvents(this, this);
        getServer().getScheduler().runTaskTimer(this, updater::frame, 1L, FRAME_TICKS);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        updater.forget(event.getPlayer().getUniqueId());
    }
}
