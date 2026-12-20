package pl.mchosting.server.kosmetyki;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import org.bukkit.plugin.Plugin;

/**
 * The cosmetics online players marked with a star, kept in {@code
 * plugins/MchostingKosmetyki/ulubione/<uuid>.txt} (one id a line). Files are read and written off the main
 * thread; the cache is used on the main thread only.
 */
final class FavouriteStore {

    private final Plugin plugin;
    private final Path folder;
    private final Map<UUID, Set<String>> cache = new HashMap<>();

    /** Stars waiting to be written, newest only; writes go one at a time, so the newest is written last. */
    private final Map<UUID, List<String>> unsaved = new ConcurrentHashMap<>();

    private final Object writing = new Object();

    FavouriteStore(Plugin plugin) {
        this.plugin = plugin;
        this.folder = plugin.getDataFolder().toPath().resolve("ulubione");
    }

    boolean has(UUID player, Cosmetic cosmetic) {
        return cache.getOrDefault(player, Set.of()).contains(cosmetic.id());
    }

    /** Adds the star or takes it off; returns whether the cosmetic is a favourite now. */
    boolean toggle(UUID player, Cosmetic cosmetic) {
        Set<String> ids = new LinkedHashSet<>(cache.getOrDefault(player, Set.of()));
        boolean added = ids.add(cosmetic.id());
        if (!added) {
            ids.remove(cosmetic.id());
        }
        cache.put(player, ids);
        save(player, List.copyOf(ids));
        return added;
    }

    /** Reads the player's favourites in the background, then keeps them in the cache. */
    void load(UUID player) {
        Path file = file(player);
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            Set<String> ids = new LinkedHashSet<>();
            try {
                if (Files.exists(file)) {
                    for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                        if (!line.isBlank()) {
                            ids.add(line.strip());
                        }
                    }
                }
            } catch (IOException e) {
                plugin.getLogger().log(Level.WARNING, "Could not read " + file, e);
            }
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (plugin.getServer().getPlayer(player) != null) {
                    cache.putIfAbsent(player, ids);
                }
            });
        });
    }

    void forget(UUID player) {
        cache.remove(player);
    }

    private void save(UUID player, List<String> ids) {
        unsaved.put(player, ids);
        Path file = file(player);
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            synchronized (writing) {
                List<String> newest = unsaved.remove(player);
                if (newest == null) {
                    return; // an earlier task already wrote the newest stars
                }
                try {
                    Files.createDirectories(folder);
                    Path temp = file.resolveSibling(file.getFileName() + ".tmp");
                    Files.write(temp, newest, StandardCharsets.UTF_8);
                    Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (IOException e) {
                    plugin.getLogger().log(Level.WARNING, "Could not save " + file, e);
                }
            }
        });
    }

    private Path file(UUID player) {
        return folder.resolve(player + ".txt");
    }
}
