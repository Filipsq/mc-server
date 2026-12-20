package pl.mchosting.server.znajomi;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * One text file with all friendships ({@link FriendCodec}). Read once when the plugin starts,
 * written in the background a few seconds after something changed. Good enough for one server;
 * moves to the database together with accounts.
 */
final class FriendStore {

    private final Path file;
    private final Logger logger;
    private final ExecutorService io = Executors.newSingleThreadExecutor(
            Thread.ofPlatform().name("mchosting-znajomi").daemon().factory());
    private long savedChanges;
    /** Set by the writer thread when a save failed: the next periodic save writes again. */
    private volatile boolean retry;

    FriendStore(Path folder, Logger logger) {
        this.file = folder.resolve("znajomi.txt");
        this.logger = logger;
    }

    /**
     * Reads the saved list. Runs on the main thread once, while the server starts and before
     * players can join, like the arena list of the minigames.
     *
     * @throws IOException if the file exists but cannot be read or is damaged; the plugin must not
     *     start then, or an empty list would overwrite the real one
     */
    FriendBook load() throws IOException {
        if (!Files.exists(file)) {
            return new FriendBook();
        }
        try {
            FriendBook book = FriendCodec.decode(Files.readString(file, StandardCharsets.UTF_8));
            savedChanges = book.changes();
            return book;
        } catch (IllegalArgumentException e) {
            throw new IOException("damaged friend list " + file, e);
        }
    }

    /** Writes the list in the background if it changed since the last save. Main thread. */
    void saveIfChanged(FriendBook book) {
        if (book.changes() == savedChanges && !retry) {
            return;
        }
        retry = false;
        savedChanges = book.changes();
        String text = FriendCodec.encode(book);
        io.execute(() -> write(text));
    }

    /** Saves what is left and waits for the disk; only when the server stops. */
    void close(FriendBook book) {
        saveIfChanged(book);
        io.shutdown();
        try {
            if (!io.awaitTermination(30, TimeUnit.SECONDS)) {
                logger.severe("Saving friends did not finish in 30 seconds");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void write(String text) {
        try {
            Files.createDirectories(file.getParent());
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(temp, text, StandardCharsets.UTF_8);
            // Replace in one step so a crash never leaves a half-written list behind.
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException | RuntimeException e) {
            logger.log(Level.SEVERE, "Could not save friends to " + file, e);
            // Try again at the next periodic save instead of waiting for the next change.
            retry = true;
        }
    }
}
