package pl.mchosting.server.lowisko;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Level;

/**
 * Keeps the plots that belong to somebody ({@link PlotPool}) in {@code dzialki.json}. The file is read and written beside the main
 * thread, the pool itself belongs to it.
 */
final class PlotBook {

    private final LowiskoPlugin game;
    private final PlotPool pool;
    private final Path file;
    private final Object disk = new Object();

    /** What waits to be written, only the newest. */
    private final AtomicReference<String> unsaved = new AtomicReference<>();

    /** Before the file was read nothing may be saved over it. */
    private boolean ready;

    PlotBook(LowiskoPlugin game, PlotPool pool) {
        this.game = game;
        this.pool = pool;
        this.file = game.getDataFolder().toPath().resolve("dzialki.json");
    }

    /** @param then runs as soon as the pool knows whose houses there are; until then somebody may have been lent one of their plots */
    void open(Runnable then) {
        game.getServer().getScheduler().runTaskAsynchronously(game, () -> {
            String text = read();
            if (game.isEnabled()) {
                game.getServer().getScheduler().runTask(game, () -> {
                    restore(text);
                    ready = true;
                    then.run();
                });
            }
        });
    }

    /** Whether everybody's plot is known. */
    boolean ready() {
        return ready;
    }

    private String read() {
        synchronized (disk) {
            try {
                return Files.exists(file) ? Files.readString(file) : null;
            } catch (IOException e) {
                game.getLogger().log(Level.SEVERE, "Nie udało się przeczytać " + file, e);
                return null;
            }
        }
    }

    private void restore(String text) {
        if (text == null) {
            return;
        }
        try {
            pool.restore(text);
        } catch (RuntimeException e) {
            // Nobody loses a house: it is in their own journal and gets a plot as soon as they come.
            game.getLogger().log(Level.SEVERE, "Spis działek był uszkodzony, kopia: dzialki.uszkodzone.json", e);
            game.getServer().getScheduler().runTaskAsynchronously(game, () -> write("dzialki.uszkodzone.json", text));
        }
    }

    /** Writes it if anything has changed since the last time. */
    void save() {
        if (ready) {
            pool.write().ifPresent(text -> {
                unsaved.set(text);
                game.getServer().getScheduler().runTaskAsynchronously(game, this::flush);
            });
        }
    }

    /** The server stops: nobody waits for this thread any more. */
    void close() {
        if (ready) {
            pool.write().ifPresent(unsaved::set);
            flush();
        }
    }

    private void flush() {
        synchronized (disk) {
            String text = unsaved.getAndSet(null);
            if (text != null) {
                write("dzialki.json", text);
            }
        }
    }

    private void write(String name, String text) {
        synchronized (disk) {
            try {
                Files.createDirectories(file.getParent());
                Path temp = file.resolveSibling("dzialki.tmp");
                Files.writeString(temp, text);
                Files.move(
                        temp,
                        file.resolveSibling(name),
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException e) {
                game.getLogger().log(Level.SEVERE, "Nie udało się zapisać " + name, e);
            }
        }
    }
}
