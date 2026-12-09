package pl.mchosting.server.hub;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.plugin.Plugin;

/** Keeps {@link GameRatings} in {@code ratings.txt}. Reading and writing happen off the main thread. */
final class RatingStore {

    private final Plugin plugin;
    private final Path file;
    private final Logger logger;
    private final GameRatings ratings = new GameRatings();
    private final ExecutorService io = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "MchostingHub-ratings");
        thread.setDaemon(true);
        return thread;
    });

    RatingStore(Plugin plugin) {
        this.plugin = plugin;
        this.file = plugin.getDataPath().resolve("ratings.txt");
        this.logger = plugin.getLogger();
    }

    /** Main thread only. Empty until {@link #load} finished. */
    GameRatings ratings() {
        return ratings;
    }

    void load() {
        io.execute(() -> {
            List<String> lines;
            try {
                lines = Files.exists(file) ? Files.readAllLines(file, StandardCharsets.UTF_8) : List.of();
            } catch (IOException e) {
                logger.log(Level.SEVERE, "Could not read " + file, e);
                return;
            }
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                // Votes cast before the file was read are kept on top of the saved ones.
                List<String> early = ratings.encode();
                int broken = ratings.load(lines);
                ratings.add(early);
                if (broken > 0) {
                    logger.warning("Skipped " + broken + " broken lines in " + file);
                }
            });
        });
    }

    /** Saves a snapshot taken now on the main thread. */
    void save() {
        List<String> snapshot = ratings.encode();
        io.execute(() -> write(snapshot));
    }

    /** Waits for pending writes, for plugin shutdown. */
    void close() {
        io.shutdown();
        try {
            if (!io.awaitTermination(5, TimeUnit.SECONDS)) {
                logger.warning("Ratings were still being saved at shutdown");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void write(List<String> lines) {
        try {
            Files.createDirectories(file.getParent());
            Path temp = file.resolveSibling("ratings.txt.tmp");
            Files.write(temp, lines, StandardCharsets.UTF_8);
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Could not save " + file, e);
        }
    }
}
