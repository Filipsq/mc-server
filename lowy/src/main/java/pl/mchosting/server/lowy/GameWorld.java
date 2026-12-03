package pl.mchosting.server.lowy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Level;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * The game's own world, {@code lowy}: empty apart from the map that {@code /lowyadmin generuj}
 * builds. A marker file remembers that the map was built, so the world loads on the next start.
 */
final class GameWorld {

    static final String NAME = "lowy";
    /** Noon, so the fields are always lit. */
    private static final long NOON = 6_000;

    private final JavaPlugin plugin;
    private final Path marker;
    private World world;
    private boolean built;

    GameWorld(JavaPlugin plugin) {
        this.plugin = plugin;
        this.marker = plugin.getDataPath().resolve("mapa-zbudowana");
    }

    /** Runs once in {@code onEnable}, before players can join. */
    void loadIfBuilt() {
        built = Files.exists(marker);
        if (built) {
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
        int[] chunks = Layout.chunkBounds();
        for (int x = chunks[0]; x <= chunks[2]; x++) {
            for (int z = chunks[1]; z <= chunks[3]; z++) {
                world.addPluginChunkTicket(x, z, plugin);
            }
        }
        return world;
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

    void markBuilt() {
        built = true;
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                Files.createDirectories(marker.getParent());
                Files.writeString(marker, "Mapa Łowców Okazów jest zbudowana.\n");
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

    Location spawn() {
        Location spawn = at(Layout.SPAWN);
        spawn.setYaw(0);
        return spawn;
    }

    void release() {
        if (world != null) {
            world.removePluginChunkTickets(plugin);
        }
    }
}
