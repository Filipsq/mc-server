package pl.mchosting.server.lowisko;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.logging.Level;
import org.bukkit.plugin.Plugin;

/**
 * The journals of the players, kept in {@code plugins/MchostingLowisko/gracze/<uuid>.json}. Files are read and written off
 * the main thread, the journals themselves belong to it.
 */
final class JournalStore {

    private final Plugin plugin;
    private final Path folder;

    /** Texts waiting to be written, newest only; writes go one at a time, so the newest is written last. */
    private final Map<UUID, String> unsaved = new ConcurrentHashMap<>();

    private final Object files = new Object();

    JournalStore(Plugin plugin) {
        this.plugin = plugin;
        this.folder = plugin.getDataFolder().toPath().resolve("gracze");
    }

    /**
     * Reads the journal of a player in the background and hands it over on the main thread: a new one for a new player,
     * nothing when the disk failed. Then nobody may play, or an empty journal would be saved over the real one.
     */
    void read(UUID player, Consumer<Optional<Journal>> then) {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            Optional<Journal> journal = read(player);
            plugin.getServer().getScheduler().runTask(plugin, () -> then.accept(journal));
        });
    }

    private Optional<Journal> read(UUID player) {
        synchronized (files) {
            String waiting = unsaved.get(player);
            if (waiting != null) {
                return Optional.of(Journal.read(waiting).journal());
            }
            Path file = file(player);
            if (!Files.exists(file)) {
                return Optional.of(new Journal());
            }
            try {
                Journal.Read read = Journal.read(Files.readString(file));
                if (read.damaged()) {
                    Path aside = file.resolveSibling(player + ".uszkodzony-" + System.currentTimeMillis() + ".json");
                    Files.copy(file, aside, StandardCopyOption.REPLACE_EXISTING);
                    plugin.getLogger()
                            .warning("Dziennik gracza " + player + " był uszkodzony, kopia: " + aside.getFileName());
                    if (read.unreadable() && Files.exists(backup(player))) {
                        return Optional.of(
                                Journal.read(Files.readString(backup(player))).journal());
                    }
                }
                return Optional.of(read.journal());
            } catch (IOException | RuntimeException e) {
                // Whatever it was: without an answer the player could never come in again.
                plugin.getLogger().log(Level.SEVERE, "Nie udało się przeczytać " + file, e);
                return Optional.empty();
            }
        }
    }

    /** Saves the journal as it is now. */
    void save(UUID player, Journal journal) {
        unsaved.put(player, journal.write());
        // While the server stops no task may be started; then flush() writes everything that waits.
        if (plugin.isEnabled()) {
            plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> write(player));
        }
    }

    /** Saves two journals together: something has gone from one to the other, and it must not be in both or in none. */
    void save(UUID one, Journal ofOne, UUID other, Journal ofOther) {
        unsaved.put(one, ofOne.write());
        unsaved.put(other, ofOther.write());
        if (plugin.isEnabled()) {
            plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
                synchronized (files) {
                    write(one);
                    write(other);
                }
            });
        }
    }

    /** Writes everything that still waits, on this thread: the server stops. */
    void flush() {
        List.copyOf(unsaved.keySet()).forEach(this::write);
    }

    /** Writes the journals of these players on this thread, if they still wait. False if one of them is not on the disk now. */
    boolean write(Collection<UUID> players) {
        boolean all = true;
        for (UUID player : players) {
            all &= write(player);
        }
        return all;
    }

    /** False if it could not be written. */
    private boolean write(UUID player) {
        synchronized (files) {
            String newest = unsaved.get(player);
            if (newest == null) {
                return true; // an earlier task already wrote it
            }
            Path file = file(player);
            try {
                Files.createDirectories(folder);
                Path temp = file.resolveSibling(player + ".tmp");
                Files.writeString(temp, newest, StandardCharsets.UTF_8);
                if (Files.exists(file)) {
                    Files.copy(file, backup(player), StandardCopyOption.REPLACE_EXISTING);
                }
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                unsaved.remove(player, newest);
                return true;
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Nie udało się zapisać " + file, e);
                return false;
            }
        }
    }

    private Path file(UUID player) {
        return folder.resolve(player + ".json");
    }

    private Path backup(UUID player) {
        return folder.resolve(player + ".bak");
    }
}
