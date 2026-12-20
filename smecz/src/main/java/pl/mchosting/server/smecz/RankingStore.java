package pl.mchosting.server.smecz;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.logging.Level;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Reads and writes {@code ranking.txt} of the plugin, always off the main thread and one write
 * after another, so an older list never overwrites a newer one. A file that could not be read is
 * never overwritten, and the list as it was at start stays in {@code ranking.txt.bak}.
 */
final class RankingStore {

    private final JavaPlugin plugin;
    private final Path file;
    /** Touched only on the ranking thread: saving waits for a successful read. */
    private boolean loaded;

    private final ExecutorService io = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "smecz-ranking");
        thread.setDaemon(true);
        return thread;
    });

    RankingStore(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = plugin.getDataFolder().toPath().resolve("ranking.txt");
    }

    /** Reads the file in the background and hands the lines to the main thread. */
    void load(Consumer<List<String>> onLoaded) {
        io.execute(() -> {
            List<String> lines;
            try {
                lines = Files.exists(file) ? Files.readAllLines(file, StandardCharsets.UTF_8) : List.of();
            } catch (IOException e) {
                plugin.getLogger()
                        .log(
                                Level.SEVERE,
                                "Could not read the Smecz! ranking; it will not be saved until a restart",
                                e);
                return;
            }
            loaded = true;
            backUp();
            if (plugin.isEnabled()) {
                plugin.getServer().getScheduler().runTask(plugin, () -> onLoaded.accept(lines));
            }
        });
    }

    void save(List<String> lines) {
        io.execute(() -> {
            if (!loaded) {
                // The old list was not read: writing now would replace it with only today's matches.
                return;
            }
            try {
                Files.createDirectories(file.getParent());
                Path temp = file.resolveSibling("ranking.txt.tmp");
                Files.write(temp, lines, StandardCharsets.UTF_8);
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException e) {
                plugin.getLogger().log(Level.WARNING, "Could not save the Smecz! ranking", e);
            }
        });
    }

    /** The list as it was at start, kept next to it in case a later write goes wrong. */
    private void backUp() {
        if (!Files.exists(file)) {
            return;
        }
        try {
            Files.copy(file, file.resolveSibling("ranking.txt.bak"), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Could not back up the Smecz! ranking", e);
        }
    }

    /** Lets the last writes finish when the plugin stops. */
    void close() {
        io.shutdown();
        try {
            if (!io.awaitTermination(5, TimeUnit.SECONDS)) {
                plugin.getLogger().warning("The Smecz! ranking was still being saved at shutdown");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
