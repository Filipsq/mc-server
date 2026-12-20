package pl.mchosting.server.kosmetyki;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import org.bukkit.plugin.Plugin;

/**
 * Saved looks of online players, kept in {@code plugins/MchostingKosmetyki/zestawy/<uuid>.txt}.
 * Files are read and written off the main thread; the cache is used on the main thread only.
 */
final class LookStore {

    private final Plugin plugin;
    private final Path folder;
    private final Map<UUID, LookSets> cache = new HashMap<>();

    /** Looks waiting to be written, newest only; writes go one at a time, so the newest is written last. */
    private final Map<UUID, LookSets> unsaved = new ConcurrentHashMap<>();

    private final Object writing = new Object();

    LookStore(Plugin plugin) {
        this.plugin = plugin;
        this.folder = plugin.getDataFolder().toPath().resolve("zestawy");
    }

    LookSets get(UUID player) {
        return cache.getOrDefault(player, LookSets.EMPTY);
    }

    /** Reads the player's looks in the background, then keeps them in the cache. */
    void load(UUID player) {
        Path file = file(player);
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            LookSets sets;
            try {
                sets = Files.exists(file)
                        ? LookSets.decode(Files.readAllLines(file, StandardCharsets.UTF_8))
                        : LookSets.EMPTY;
            } catch (IOException e) {
                plugin.getLogger().log(Level.WARNING, "Could not read " + file, e);
                sets = LookSets.EMPTY;
            }
            LookSets loaded = sets;
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (plugin.getServer().getPlayer(player) != null) {
                    cache.putIfAbsent(player, loaded);
                }
            });
        });
    }

    void save(UUID player, LookSets sets) {
        cache.put(player, sets);
        unsaved.put(player, sets);
        Path file = file(player);
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            synchronized (writing) {
                LookSets newest = unsaved.remove(player);
                if (newest == null) {
                    return; // an earlier task already wrote the newest looks
                }
                try {
                    Files.createDirectories(folder);
                    Path temp = file.resolveSibling(file.getFileName() + ".tmp");
                    Files.write(temp, newest.encode(), StandardCharsets.UTF_8);
                    Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (IOException e) {
                    plugin.getLogger().log(Level.WARNING, "Could not save " + file, e);
                }
            }
        });
    }

    void forget(UUID player) {
        cache.remove(player);
    }

    private Path file(UUID player) {
        return folder.resolve(player + ".txt");
    }
}
