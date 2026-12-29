package pl.mchosting.server.lowy;

import java.io.IOException;
import java.io.Reader;
import java.io.StringWriter;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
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
    /** Key of the player's nick in a save; not part of the game state. */
    private static final String NAME_KEY = "name";
    /** Keys of the player's skin in a save, so the podium can show it after they left. */
    private static final String SKIN_KEY = "skin";

    private static final String SKIN_SIGNATURE_KEY = "skinSignature";

    /** A player's skin as the "textures" property of their profile; the signature may be missing. */
    record Skin(String value, String signature) {}

    private final Path folder;
    private final Logger logger;
    private final Map<UUID, Hunter> online = new ConcurrentHashMap<>();
    /** Nicks of players who joined since the start, written into their saves for the boards. */
    private final Map<UUID, String> names = new ConcurrentHashMap<>();
    /** Skins of the players who are online, as last seen on their profile or read from their save. */
    private final Map<UUID, Skin> skins = new ConcurrentHashMap<>();
    /** Skins from the saves of the best players by coins, read with the leaderboards. */
    private volatile Map<UUID, Skin> podiumSkins = Map.of();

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
    void load(UUID playerId, String name) throws IOException {
        names.put(playerId, name);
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

    /** Remembers the skin an online player wears now; it is written with their next save. */
    void rememberSkin(UUID playerId, String value, String signature) {
        if (online.containsKey(playerId) && value != null && !value.isBlank()) {
            skins.put(playerId, new Skin(value, signature == null || signature.isBlank() ? null : signature));
        }
    }

    /**
     * The skin to show for a player on the podium: the one they wear now, or for a player who left
     * the one from their save (only the best by coins are kept, see {@link #ranking}).
     */
    Optional<Skin> skin(UUID playerId) {
        Skin live = skins.get(playerId);
        return Optional.ofNullable(live != null ? live : podiumSkins.get(playerId));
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
        Map<String, String> values = new HashMap<>(HunterCodec.encode(hunter));
        String name = names.get(playerId);
        if (name != null) {
            values.put(NAME_KEY, name);
        }
        Skin skin = skins.get(playerId);
        if (skin != null) {
            values.put(SKIN_KEY, skin.value());
            if (skin.signature() != null) {
                values.put(SKIN_SIGNATURE_KEY, skin.signature());
            }
        }
        io.execute(() -> write(playerId, values));
    }

    /** Saves and forgets a player who left. */
    void unload(UUID playerId) {
        save(playerId);
        online.remove(playerId);
        skins.remove(playerId);
    }

    void saveAll() {
        for (UUID playerId : online.keySet()) {
            save(playerId);
        }
    }

    /** Main thread only: replace cached scores by UUID without reading any files. */
    void overlayOnline(Map<UUID, Ranking.Entry> current) {
        online.forEach((playerId, hunter) -> current.put(
                playerId,
                new Ranking.Entry(
                        playerId, names.getOrDefault(playerId, "?"), hunter.money(), hunter.range(), hunter.race())));
    }

    /**
     * Coins and range of every player who ever played, for the leaderboards. Reads the saves in
     * the background; online players count with their current numbers. Call on the main thread.
     */
    CompletableFuture<List<Ranking.Entry>> ranking() {
        Map<UUID, Ranking.Entry> current = new HashMap<>();
        overlayOnline(current);
        CompletableFuture<List<Ranking.Entry>> result = new CompletableFuture<>();
        try {
            io.execute(() -> {
                Map<UUID, Ranking.Entry> all = new HashMap<>();
                Map<UUID, Skin> saved = new HashMap<>();
                try (DirectoryStream<Path> files = Files.newDirectoryStream(folder, "*.properties")) {
                    for (Path file : files) {
                        readEntry(file, saved).ifPresent(entry -> all.put(entry.playerId(), entry));
                    }
                } catch (NoSuchFileException e) {
                    // Nobody has played yet.
                } catch (IOException e) {
                    // No numbers at all rather than only some: the winner of the contest comes from them.
                    logger.log(Level.WARNING, "Could not read the saves for the leaderboards", e);
                    result.completeExceptionally(e);
                    return;
                }
                all.putAll(current);
                // Only the skins of the podium stay in memory, not one for every save.
                Map<UUID, Skin> podium = new HashMap<>();
                for (Ranking.Entry entry : Ranking.podium(all.values())) {
                    Skin skin = saved.get(entry.playerId());
                    if (skin != null) {
                        podium.put(entry.playerId(), skin);
                    }
                }
                podiumSkins = Map.copyOf(podium);
                result.complete(new ArrayList<>(all.values()));
            });
        } catch (RejectedExecutionException e) {
            result.complete(new ArrayList<>(current.values()));
        }
        return result;
    }

    private Optional<Ranking.Entry> readEntry(Path file, Map<UUID, Skin> skinsFound) {
        String fileName = file.getFileName().toString();
        try {
            UUID playerId = UUID.fromString(fileName.substring(0, fileName.length() - ".properties".length()));
            Properties properties = new Properties();
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                properties.load(reader);
            }
            String name = properties.getProperty(NAME_KEY, "?");
            skinOf(properties.getProperty(SKIN_KEY), properties.getProperty(SKIN_SIGNATURE_KEY))
                    .ifPresent(skin -> skinsFound.put(playerId, skin));
            BigInteger money = HunterCodec.money(Map.of(
                    "money", properties.getProperty("money", "0"), "decor", properties.getProperty("decor", "")));
            long range = Long.parseLong(properties.getProperty("range", "0").trim());
            Map<String, String> race = new HashMap<>();
            for (String key : properties.stringPropertyNames()) {
                if (key.startsWith("race")) {
                    race.put(key, properties.getProperty(key));
                }
            }
            return Optional.of(new Ranking.Entry(playerId, name, money, range, HunterCodec.decodeRace(race)));
        } catch (IllegalArgumentException | IOException e) {
            logger.log(Level.WARNING, "Left out of the leaderboards, the save cannot be read: " + fileName, e);
            return Optional.empty();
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

    private static Optional<Skin> skinOf(String value, String signature) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(new Skin(value, signature == null || signature.isBlank() ? null : signature));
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
        // Kept until the player's profile shows a skin again, so a save never loses it.
        skinOf(values.get(SKIN_KEY), values.get(SKIN_SIGNATURE_KEY))
                .ifPresent(skin -> skins.putIfAbsent(playerId, skin));
        Hunter hunter = HunterCodec.decode(values);
        hunter.raceIn(RaceCalendar.season(Clock.systemUTC()));
        return hunter;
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
