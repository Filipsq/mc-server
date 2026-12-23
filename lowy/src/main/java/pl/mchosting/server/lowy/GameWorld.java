package pl.mchosting.server.lowy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Level;
import org.bukkit.Difficulty;
import org.bukkit.GameRules;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * The game's own world, {@code lowy}: empty apart from the map that {@code /lowyadmin generuj}
 * builds. A marker file remembers that the map was built, so the world loads on the next start.
 */
final class GameWorld {

    static final String NAME = "lowy";
    /** Noon, so the fields are always lit. */
    private static final long NOON = 6_000;
    /** Chunks sent around a player: the whole tunnel is visible from the stand. */
    private static final int VIEW_DISTANCE = 32;
    /** Blocks from which players see animals and signs; the spyglass hides the far ones itself. */
    static final int TRACKING_RANGE = 400;

    private static final List<String> TRACKED = List.of("players", "animals", "monsters", "misc", "display", "other");

    /** Chunks of a waking copy asked for in a tick, and how many may be on their way. */
    private static final int WAKE_PER_TICK = 24;

    private static final int WAKE_AT_ONCE = 96;

    private static final String ARENAS_KEY = "safari-v1-arenas=";

    private final JavaPlugin plugin;
    private final Path marker;
    private World world;
    private boolean built;
    /** Copies of the map that are built (see {@link Layout#arenaOffset}). */
    private int arenas;

    GameWorld(JavaPlugin plugin) {
        this.plugin = plugin;
        this.marker = plugin.getDataPath().resolve("mapa-zbudowana");
    }

    /** Runs once in {@code onEnable}, before players can join. */
    void loadIfBuilt() {
        built = Files.exists(marker);
        if (built) {
            arenas = 1;
            try {
                String saved = Files.readString(marker).trim();
                if (!saved.startsWith(ARENAS_KEY)) {
                    if (saved.startsWith("arenas=")) {
                        arenas =
                                Math.clamp(Integer.parseInt(saved.substring("arenas=".length())), 1, Layout.MAX_ARENAS);
                    }
                    built = false;
                    plugin.getLogger().warning("Stara mapa Łowców. Wykonaj kopię i użyj /lowyadmin generuj.");
                    return;
                } else {
                    arenas = Math.clamp(Integer.parseInt(saved.substring(ARENAS_KEY.length())), 1, Layout.MAX_ARENAS);
                }
            } catch (IOException | NumberFormatException e) {
                built = false;
                plugin.getLogger().log(Level.WARNING, "Could not read " + marker, e);
                return;
            }
            create();
        }
    }

    /** Loads or creates the world. Main thread only. */
    World create() {
        if (world == null) {
            world = plugin.getServer().getWorld(NAME);
        }
        if (world == null) {
            world = new WorldCreator(NAME).generator(new VoidGenerator()).createWorld();
        }
        if (world == null) {
            throw new IllegalStateException("Could not create the world " + NAME);
        }
        world.setSpawnLocation((int) Layout.SPAWN.x(), (int) Layout.SPAWN.y(), (int) Layout.SPAWN.z());
        world.setStorm(false);
        world.setThundering(false);
        world.setTime(NOON);
        // Monsters (zombies, piglins, the warden) need a difficulty to exist; they never attack.
        world.setDifficulty(Difficulty.EASY);
        // The lands are painted once: ice does not melt, vines do not grow and lava lights nothing.
        world.setGameRule(GameRules.RANDOM_TICK_SPEED, 0);
        world.setViewDistance(VIEW_DISTANCE);
        widenTracking();
        return world;
    }

    /**
     * Players normally see animals only up to 48 blocks away; the tunnel is over 300 long. The
     * range is a server setting in {@code spigot.yml}, so it is written there for this world and
     * works after the next restart.
     */
    private void widenTracking() {
        Path file = plugin.getServer().getWorldContainer().toPath().resolve("spigot.yml");
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                if (!Files.exists(file)) {
                    return;
                }
                YamlConfiguration config = YamlConfiguration.loadConfiguration(file.toFile());
                String prefix = "world-settings." + NAME + ".entity-tracking-range.";
                boolean changed = false;
                for (String kind : TRACKED) {
                    if (config.getInt(prefix + kind, 0) < TRACKING_RANGE) {
                        config.set(prefix + kind, TRACKING_RANGE);
                        changed = true;
                    }
                }
                if (changed) {
                    config.save(file.toFile());
                    plugin.getLogger()
                            .warning("Set entity-tracking-range " + TRACKING_RANGE + " for world " + NAME
                                    + " in spigot.yml; restart the server once so animals are visible far away.");
                }
            } catch (IOException | RuntimeException e) {
                plugin.getLogger().log(Level.WARNING, "Could not update " + file, e);
            }
        });
    }

    /**
     * Loads a copy in small batches and keeps it loaded. The chunks load off the server thread, because others play
     * meanwhile. Sleeping copies have no plugin tickets.
     */
    void wake(int index, Runnable ready) {
        int[] bounds = Layout.chunkBounds();
        int shift = Layout.arenaOffset(index) / 16;
        int depth = bounds[3] - bounds[1] + 1;
        int count = (bounds[2] - bounds[0] + 1) * depth;
        int[] asked = {0};
        int[] loaded = {0};
        plugin.getServer()
                .getScheduler()
                .runTaskTimer(
                        plugin,
                        task -> {
                            int end = Math.min(count, Math.min(asked[0] + WAKE_PER_TICK, loaded[0] + WAKE_AT_ONCE));
                            for (; asked[0] < end; asked[0]++) {
                                int x = bounds[0] + shift + asked[0] / depth;
                                int z = bounds[1] + asked[0] % depth;
                                world.getChunkAtAsync(x, z).whenComplete((chunk, failure) -> {
                                    loaded[0]++;
                                    if (plugin.isEnabled()) {
                                        world.addPluginChunkTicket(x, z, plugin);
                                    }
                                });
                            }
                            if (loaded[0] == count) {
                                task.cancel();
                                ready.run();
                            }
                        },
                        1L,
                        1L);
    }

    void sleep(int index) {
        int[] bounds = Layout.chunkBounds();
        int shift = Layout.arenaOffset(index) / 16;
        for (int x = bounds[0]; x <= bounds[2]; x++) {
            for (int z = bounds[1]; z <= bounds[3]; z++) {
                world.removePluginChunkTicket(x + shift, z, plugin);
            }
        }
    }

    int arenas() {
        return arenas;
    }

    /** True when the map is built and players can play. */
    boolean ready() {
        return built && world != null;
    }

    World world() {
        return world;
    }

    boolean contains(World other) {
        return world != null && world.equals(other);
    }

    /** Remembers that {@code count} copies of the map are built. */
    void markBuilt(int count) {
        built = true;
        arenas = count;
        String text = ARENAS_KEY + count + "\n";
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                Files.createDirectories(marker.getParent());
                Files.writeString(marker, text);
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not write " + marker, e);
            }
        });
    }

    /** Keeps the day and the sky clear; called every few seconds. */
    void keepDay() {
        if (world != null) {
            world.setTime(NOON);
        }
    }

    Location at(Point point) {
        return new Location(world, point.x(), point.y(), point.z());
    }

    Location at(Point point, int arena) {
        return new Location(world, point.x() + Layout.arenaOffset(arena), point.y(), point.z());
    }

    Location spawn(int arena) {
        Location spawn = at(Layout.SPAWN, arena);
        spawn.setYaw(0);
        return spawn;
    }

    void release() {
        if (world != null) {
            world.removePluginChunkTickets(plugin);
        }
    }
}
