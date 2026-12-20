package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

/**
 * The Colosseum showpieces of one lobby: Aurelion circling above the walls and the four guardians on the bastions.
 *
 * <p>They exist only while someone of the party is in the lobby within {@link #VIEW} blocks; a battle, an empty
 * party or nobody near removes them. Their own timer moves the dragon every {@link Aurelion#STEP} ticks and the
 * guardians every {@link Guardians#STEP}. Every display carries {@link #TAG}; displays with the tag that no lobby owns
 * (left by a reload) are removed when the plugin starts showing them and whenever their chunk loads, so models are
 * never doubled.
 */
final class Showpieces {
    static final NamespacedKey TAG = new NamespacedKey("mchosting", "legendy_showpiece");
    /** Displays owned by a running lobby in this plugin instance. */
    static final Set<UUID> LIVE = new HashSet<>();

    /** Party members further from the lobby centre than this do not see the showpieces. */
    static final double VIEW = 160;

    private static boolean swept;

    private final Skyline sky = Skyline.lobby();
    private final Aurelion dragon = new Aurelion(new AurelionFlight(sky));
    private final Guardians guardians = new Guardians(sky);
    private Expedition room;
    private BukkitTask task;

    /** Called by the lobby every room step: starts the showpieces when someone can see them. */
    void keep(Expedition room) {
        this.room = room;
        if (task != null || viewers().isEmpty()) return;
        JavaPlugin plugin = JavaPlugin.getPlugin(LegendyPlugin.class);
        sweep(plugin);
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::run, 1, 2);
    }

    /** Called when the lobby is cleared: a refresh keeps the showpieces, a battle or an empty party removes them. */
    void settle() {
        if (room != null && (room.battle != null || room.party.isEmpty())) stop();
    }

    void stop() {
        if (task != null) task.cancel();
        task = null;
        dragon.remove();
        guardians.remove();
    }

    /** Displays this lobby shows right now (for the admin overview and the performance check). */
    int displays() {
        return dragon.displays() + guardians.displays();
    }

    private List<Player> viewers() {
        List<Player> out = new ArrayList<>();
        if (room == null || room.battle != null) return out;
        Location centre = room.center();
        for (Expedition.Member m : room.party) {
            Player p = m.player;
            if (p.isOnline()
                    && p.getWorld().equals(room.world)
                    && p.getLocation().distanceSquared(centre) < VIEW * VIEW) out.add(p);
        }
        return out;
    }

    private void run() {
        List<Player> viewers = viewers();
        if (viewers.isEmpty()) {
            stop();
            return;
        }
        long tick = Bukkit.getCurrentTick();
        Location centre = room.center();
        if (tick % Aurelion.STEP < 2) dragon.update(centre, tick, viewers);
        if (tick % Guardians.STEP < 2) guardians.update(centre, tick, viewers);
    }

    private static boolean stray(Entity entity) {
        return entity instanceof ItemDisplay
                && entity.getPersistentDataContainer().has(TAG, PersistentDataType.BYTE)
                && !LIVE.contains(entity.getUniqueId());
    }

    /** Once per plugin start: removes leftover showpiece displays and keeps watching chunks that load. */
    private static void sweep(JavaPlugin plugin) {
        if (swept) return;
        swept = true;
        for (World world : Bukkit.getWorlds())
            for (ItemDisplay display : world.getEntitiesByClass(ItemDisplay.class))
                if (stray(display)) display.remove();
        Bukkit.getPluginManager()
                .registerEvents(
                        new Listener() {
                            @EventHandler
                            void load(EntitiesLoadEvent event) {
                                for (Entity entity : event.getEntities()) if (stray(entity)) entity.remove();
                            }
                        },
                        plugin);
    }
}
