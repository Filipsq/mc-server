package pl.mchosting.server.hub;

import java.util.function.IntConsumer;
import org.bukkit.Difficulty;
import org.bukkit.GameRules;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * The world of the hub: empty sky, always noon, no weather and no monsters, with the map of {@link
 * HubPlan} in it. The world remembers which map it has, so a new version of the plugin rebuilds it
 * once when the server starts, before anybody can join.
 */
final class HubWorld {

    /** A new name for a new hub: the islands of the old one stay on the disk in the world "wyspy". */
    static final String NAME = "hub_drzewo";

    private static final long NOON = 6000L;

    private final Plugin plugin;
    private final NamespacedKey mapKey;
    private World world;
    private boolean building;

    HubWorld(Plugin plugin) {
        this.plugin = plugin;
        this.mapKey = new NamespacedKey(plugin, "map");
    }

    /** Loads or creates the world and brings it in step with the plan. Main thread only, when the server starts. */
    World load(HubPlan plan) {
        world = plugin.getServer().getWorld(NAME);
        if (world == null) {
            world = new WorldCreator(NAME)
                    .generator(new EmptySky())
                    .generateStructures(false)
                    .createWorld();
        }
        if (world == null) {
            throw new IllegalStateException("Could not create the world " + NAME);
        }
        world.setDifficulty(Difficulty.PEACEFUL);
        world.setGameRule(GameRules.SPAWN_MOBS, false);
        world.setGameRule(GameRules.ADVANCE_TIME, false);
        world.setGameRule(GameRules.ADVANCE_WEATHER, false);
        // Nothing grows, spreads, melts or decays.
        world.setGameRule(GameRules.RANDOM_TICK_SPEED, 0);
        world.setTime(NOON);
        world.setStorm(false);
        world.setThundering(false);
        HubPlan.Spot spawn = HubPlan.SPAWN;
        world.setSpawnLocation((int) Math.floor(spawn.x()), (int) Math.floor(spawn.y()), (int) Math.floor(spawn.z()));

        long fingerprint = plan.map().fingerprint();
        Long present = world.getPersistentDataContainer().get(mapKey, PersistentDataType.LONG);
        if (present == null || present != fingerprint) {
            long start = System.nanoTime();
            MapSync sync = new MapSync(plugin, world, plan.map());
            while (sync.hasNext()) {
                sync.next();
            }
            remember(fingerprint);
            plugin.getLogger()
                    .info("Built the hub: " + sync.changed() + " blocks in " + (System.nanoTime() - start) / 1_000_000
                            + " ms");
        }
        return world;
    }

    /**
     * Puts every block of the plan back while the server runs, one chunk a tick. Players may stay.
     *
     * @param progress gets the share that is done, 0 to 100
     * @param done gets the number of blocks that had to be changed
     * @return false if it is already being done
     */
    boolean repair(IntConsumer progress, IntConsumer done) {
        if (building) {
            return false;
        }
        building = true;
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            BlockMap map = HubPlan.create().map();
            plugin.getServer().getScheduler().runTask(plugin, () -> repair(map, progress, done));
        });
        return true;
    }

    private void repair(BlockMap map, IntConsumer progress, IntConsumer done) {
        MapSync sync = new MapSync(plugin, world, map);
        plugin.getServer()
                .getScheduler()
                .runTaskTimer(
                        plugin,
                        task -> {
                            sync.next();
                            progress.accept(sync.percent());
                            if (!sync.hasNext()) {
                                task.cancel();
                                building = false;
                                remember(map.fingerprint());
                                done.accept(sync.changed());
                            }
                        },
                        1L,
                        1L);
    }

    private void remember(long fingerprint) {
        world.getPersistentDataContainer().set(mapKey, PersistentDataType.LONG, fingerprint);
    }
}
