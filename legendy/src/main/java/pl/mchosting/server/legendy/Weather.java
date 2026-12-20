package pl.mchosting.server.legendy;

import org.bukkit.GameRules;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockFormEvent;
import org.bukkit.event.block.EntityBlockFormEvent;
import org.bukkit.event.weather.ThunderChangeEvent;
import org.bukkit.event.weather.WeatherChangeEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.event.world.WorldLoadEvent;

/**
 * Keeps the worlds of Legends dry and clear: no rain, snowfall or storms, no snow layers or ice that the weather or a
 * cold biome would add. Blocks placed by the world generator (the snow and ice of the frozen dungeons) stay, because
 * they do not form, they are generated. Also clears lobby entities left behind by a crash.
 */
final class Weather implements Listener {
    /** Every world of this mode starts with this name: the Colosseum and the admin model gallery. */
    static final String PREFIX = "legendy_";

    static boolean legends(String world) {
        return world.startsWith(PREFIX);
    }

    /**
     * Whether a block that forms by itself must be stopped: snow layers and ice from the weather or a cold biome. A
     * block formed by an entity (a snow golem's trail, frost walker) is not natural forming and stays allowed.
     */
    static boolean blocked(String formed, boolean byEntity) {
        if (byEntity) return false;
        return switch (formed) {
            case "SNOW", "ICE", "POWDER_SNOW" -> true;
            default -> false;
        };
    }

    /** Turns the weather off for good; called when a world of Legends is created or loaded. */
    static void calm(World world) {
        world.setGameRule(GameRules.ADVANCE_WEATHER, false);
        world.setGameRule(GameRules.MAX_SNOW_ACCUMULATION_HEIGHT, 0);
        world.setStorm(false);
        world.setThundering(false);
        world.setClearWeatherDuration(Integer.MAX_VALUE);
    }

    @EventHandler
    public void load(WorldLoadEvent event) {
        if (legends(event.getWorld().getName())) calm(event.getWorld());
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void rain(WeatherChangeEvent event) {
        if (event.toWeatherState() && legends(event.getWorld().getName())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void thunder(ThunderChangeEvent event) {
        if (event.toThunderState() && legends(event.getWorld().getName())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void form(BlockFormEvent event) {
        if (legends(event.getBlock().getWorld().getName())
                && blocked(event.getNewState().getType().name(), event instanceof EntityBlockFormEvent))
            event.setCancelled(true);
    }

    /** Lobby entities are never saved; one that comes back from disk was left by a crash. */
    @EventHandler
    public void leftovers(EntitiesLoadEvent event) {
        if (!legends(event.getWorld().getName())) return;
        for (Entity entity : event.getEntities())
            if (entity.getScoreboardTags().contains(Showcase.TAG)) entity.remove();
    }
}
