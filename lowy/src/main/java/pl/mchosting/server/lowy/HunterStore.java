package pl.mchosting.server.lowy;

import java.io.IOException;
import java.io.Reader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Game saves, one properties file per player in {@code plugins/MchostingLowy/gracze/}. A save is
 * read before the player joins (off the main thread) and written in the background after they
 * leave and every minute. Reads and writes share one thread, so a player who rejoins quickly
 * always reads their newest save.
 */
final class HunterStore {

    private static final long LOAD_TIMEOUT_SECONDS = 10;

    private final Path folder;
    private final Logger logger;
    private final Map<UUID, Hunter> online = new ConcurrentHashMap<>();
    private final ExecutorService io = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "MchostingLowy-saves");
        thread.setDaemon(true);
        return thread;
    });

    HunterStore(Path dataFolder, Logger logger) {
        this.folder = dataFolder.resolve("gracze");
        this.logger = logger;
    }

    /**
     * Reads a player's save, or starts a new one. Blocks, so call it only from the async pre-login
     * event.
     *
     * @throws IOException if the save exists but cannot be read
     */
    void load(UUID playerId) throws IOException {
        if (online.containsKey(playerId)) {
            return;
        }
        try {
            Hunter hunter = io.submit(() -> read(playerId)).get(LOAD_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            online.putIfAbsent(playerId, hunter);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof IOException cause ? cause : new IOException(e.getCause());
        } catch (TimeoutException e) {
            throw new IOException("Reading the save took too long", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted", e);
        }
    }

    Optional<Hunter> get(UUID playerId) {
        return Optional.ofNullable(online.get(playerId));
    }

    /** Starts the player over (staff test command). */
    Hunter reset(UUID playerId) {
        Hunter fresh = Hunter.fresh();
        online.put(playerId, fresh);
        save(playerId);
        return fresh;
    }

    /** Writes the player's save in the background. Call on the main thread. */
    void save(UUID playerId) {
        Hunter hunter = online.get(playerId);
        if (hunter == null) {
            return;
        }
        Map<String, String> values = HunterCodec.encode(hunter);
        io.execute(() -> write(playerId, values));
    }

    /** Saves and forgets a player who left. */
    void unload(UUID playerId) {
        save(playerId);
        online.remove(playerId);
    }

    void saveAll() {
        for (UUID playerId : online.keySet()) {
            save(playerId);
        }
    }

    /** Waits for the last saves when the server stops. */
    void close() {
        io.shutdown();
        try {
            if (!io.awaitTermination(10, TimeUnit.SECONDS)) {
                logger.warning("Game saves were still being written when the server stopped");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private Path file(UUID playerId) {
        return folder.resolve(playerId + ".properties");
    }

    private Hunter read(UUID playerId) throws IOException {
        Path file = file(playerId);
        if (!Files.exists(file)) {
            return Hunter.fresh();
        }
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        Map<String, String> values = new HashMap<>();
        for (String key : properties.stringPropertyNames()) {
            values.put(key, properties.getProperty(key));
        }
        return HunterCodec.decode(values);
    }

    private void write(UUID playerId, Map<String, String> values) {
        Properties properties = new Properties();
        properties.putAll(values);
        try {
            Files.createDirectories(folder);
            StringWriter text = new StringWriter();
            properties.store(text, "Lowcy Okazow: save of " + playerId);
            Path file = file(playerId);
            Path temporary = file.resolveSibling(playerId + ".properties.tmp");
            Files.writeString(temporary, text.toString(), StandardCharsets.UTF_8);
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Could not save the game of " + playerId, e);
        }
    }
}
