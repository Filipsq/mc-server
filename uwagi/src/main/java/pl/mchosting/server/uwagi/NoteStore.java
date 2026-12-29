package pl.mchosting.server.uwagi;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The notes on the server's disk, one text file a day ({@link NoteCodec}), gone after
 * {@link #KEEP_DAYS}. All reading and writing happens on one thread of its own, in the order it was
 * asked for, so the server never waits for the disk.
 */
final class NoteStore {

    static final int KEEP_DAYS = 7;
    /** A day's file stops taking chat here: a spammer must not fill the disk. Ideas still go in. */
    static final long MAX_CHAT_FILE = 4L << 20;

    private static final String SUFFIX = ".txt";

    private final Path folder;
    private final Logger logger;
    private final ExecutorService io = Executors.newSingleThreadExecutor(
            Thread.ofPlatform().name("mchosting-uwagi").daemon().factory());
    /** The server may have died in the middle of a line; the first note after a start begins a new one. */
    private boolean newLine = true;

    NoteStore(Path folder, Logger logger) {
        this.folder = folder;
        this.logger = logger;
    }

    /** Any thread. */
    void add(Note note) {
        run(() -> write(note));
    }

    /** Reads what was said since then and hands it over on the store's own thread. Any thread. */
    void read(Instant from, Consumer<List<Note>> reader) {
        run(() -> reader.accept(load(day(from))));
    }

    /** Deletes the days older than {@link #KEEP_DAYS}. Any thread. */
    void forgetOld(Instant now) {
        run(() -> delete(day(now).minusDays(KEEP_DAYS)));
    }

    /** Waits for the last notes; only when the server stops. */
    void close() {
        io.shutdown();
        try {
            if (!io.awaitTermination(10, TimeUnit.SECONDS)) {
                logger.warning("Saving players' notes did not finish in 10 seconds");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void run(Runnable work) {
        try {
            io.execute(() -> {
                try {
                    work.run();
                } catch (RuntimeException e) {
                    logger.log(Level.SEVERE, "Players' notes failed", e);
                }
            });
        } catch (RejectedExecutionException e) {
            // A message sent while the server is stopping.
        }
    }

    private void write(Note note) {
        Path file = folder.resolve(day(note.at()) + SUFFIX);
        try {
            Files.createDirectories(folder);
            if (note.kind() == Kind.CHAT && Files.exists(file) && Files.size(file) > MAX_CHAT_FILE) {
                return;
            }
            Files.writeString(
                    file,
                    (newLine ? "\n" : "") + NoteCodec.encode(note) + "\n",
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
            newLine = false;
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Could not save a player's note to " + file, e);
        }
    }

    private List<Note> load(LocalDate from) {
        List<Note> notes = new ArrayList<>();
        for (Path file : days()) {
            if (dateOf(file).filter(date -> !date.isBefore(from)).isEmpty()) {
                continue;
            }
            try {
                // Not Files.readAllLines: it gives up on the whole file for one broken letter.
                new String(Files.readAllBytes(file), StandardCharsets.UTF_8)
                        .lines()
                        .map(NoteCodec::decode)
                        .flatMap(Optional::stream)
                        .forEach(notes::add);
            } catch (IOException e) {
                logger.log(Level.SEVERE, "Could not read players' notes from " + file, e);
            }
        }
        return notes;
    }

    private void delete(LocalDate before) {
        for (Path file : days()) {
            if (dateOf(file).filter(date -> date.isBefore(before)).isPresent()) {
                try {
                    Files.deleteIfExists(file);
                } catch (IOException e) {
                    logger.log(Level.WARNING, "Could not delete old notes " + file, e);
                }
            }
        }
    }

    private List<Path> days() {
        List<Path> files = new ArrayList<>();
        if (Files.isDirectory(folder)) {
            try (DirectoryStream<Path> found = Files.newDirectoryStream(folder, "*" + SUFFIX)) {
                found.forEach(files::add);
            } catch (IOException e) {
                logger.log(Level.SEVERE, "Could not list players' notes", e);
            }
        }
        return files;
    }

    /** The day a file is of, or empty for a file somebody else put there. */
    private static Optional<LocalDate> dateOf(Path file) {
        String name = file.getFileName().toString();
        try {
            return Optional.of(LocalDate.parse(name.substring(0, name.length() - SUFFIX.length())));
        } catch (DateTimeParseException e) {
            return Optional.empty();
        }
    }

    private static LocalDate day(Instant moment) {
        return moment.atZone(EveningList.ZONE).toLocalDate();
    }
}
