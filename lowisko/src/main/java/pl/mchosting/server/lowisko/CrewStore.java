package pl.mchosting.server.lowisko;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;

/**
 * The crews, kept in {@code plugins/MchostingLowisko/zalogi/<id>.json}. They are read once when the server starts and live in the
 * memory from then on. Files are read and written off the main thread, the crews themselves belong to it.
 *
 * <p>Shells go from the journal of a player into a crew. The journal is always written first: a crew on the disk never knows
 * of shells that the journal there still has. What the crew does not know yet {@link Roster#settle} puts right.
 */
final class CrewStore {

    private static final String END = ".json";

    /**
     * What there was on the disk.
     *
     * @param over crews that have ended, and those whose files nobody can read: they may still be repaired by hand
     */
    record Found(List<Crew> crews, Set<UUID> over) {}

    private record Text(String json, Set<UUID> people) {}

    private final Path folder;
    private final Path ended;
    private final Predicate<Set<UUID>> journals;
    private final Logger logger;

    /** Texts waiting to be written, newest only. */
    private final Map<UUID, Text> unsaved = new ConcurrentHashMap<>();

    /** Those whose files go away after that. */
    private final Set<UUID> ending = ConcurrentHashMap.newKeySet();

    private final Object files = new Object();

    /** @param journals writes the journals of these players if they still wait; false if one of them could not be written */
    CrewStore(Path folder, Predicate<Set<UUID>> journals, Logger logger) {
        this.folder = folder;
        this.ended = folder.resolve("rozwiazane");
        this.journals = journals;
        this.logger = logger;
    }

    /** Everything there is; empty if the disk failed. Then there are no crews, or an old one could be founded twice. */
    Optional<Found> read() {
        synchronized (files) {
            List<Crew> crews = new ArrayList<>();
            try {
                Set<UUID> over = new HashSet<>(ids(ended));
                for (UUID id : ids(folder)) {
                    read(id).ifPresentOrElse(crews::add, () -> over.add(id));
                }
                return Optional.of(new Found(crews, over));
            } catch (IOException e) {
                logger.log(Level.SEVERE, "Nie udało się przeczytać załóg", e);
                return Optional.empty();
            }
        }
    }

    private static List<UUID> ids(Path folder) throws IOException {
        if (!Files.isDirectory(folder)) {
            return List.of();
        }
        try (Stream<Path> all = Files.list(folder)) {
            return all.map(file -> file.getFileName().toString())
                    .filter(name -> name.endsWith(END))
                    .map(name -> Journal.Parts.parse(name.substring(0, name.length() - END.length())))
                    .flatMap(Optional::stream)
                    .sorted()
                    .toList();
        }
    }

    private Optional<Crew> read(UUID id) {
        Path file = file(id);
        try {
            Optional<Crew.Read> read = Crew.read(id, Files.readString(file));
            if (read.isEmpty() || read.get().repaired() > 0) {
                Path aside = file.resolveSibling(id + ".uszkodzony-" + System.currentTimeMillis());
                Files.copy(file, aside, StandardCopyOption.REPLACE_EXISTING);
                logger.warning("Załoga " + id + " była uszkodzona, kopia: " + aside.getFileName());
            }
            if (read.isEmpty() && Files.exists(backup(id))) {
                read = Crew.read(id, Files.readString(backup(id)));
            }
            return read.map(Crew.Read::crew);
        } catch (IOException | RuntimeException e) {
            // Whatever it was: the other crews must not go with it.
            logger.log(Level.SEVERE, "Nie udało się przeczytać " + file, e);
            return Optional.empty();
        }
    }

    /** Remembers a crew as it is now; {@link #write} puts it on the disk. */
    void put(Crew crew) {
        unsaved.put(crew.id, new Text(crew.write(), crew.people()));
    }

    /** The same, and then its file goes to those that have ended. It can be brought back by hand from there. */
    void end(Crew crew) {
        ending.add(crew.id);
        put(crew);
    }

    /** Writes everything that waits. What cannot be written waits on. */
    void write() {
        List.copyOf(unsaved.keySet()).forEach(this::write);
    }

    private void write(UUID id) {
        synchronized (files) {
            Text newest = unsaved.get(id);
            if (newest == null || !journals.test(newest.people)) {
                return;
            }
            Path file = file(id);
            try {
                Files.createDirectories(folder);
                Path temp = file.resolveSibling(id + ".tmp");
                Files.writeString(temp, newest.json);
                if (Files.exists(file)) {
                    Files.copy(file, backup(id), StandardCopyOption.REPLACE_EXISTING);
                }
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                if (ending.contains(id)) {
                    Files.createDirectories(ended);
                    Files.move(file, ended.resolve(file.getFileName()), StandardCopyOption.REPLACE_EXISTING);
                    Files.deleteIfExists(backup(id));
                    ending.remove(id);
                }
                unsaved.remove(id, newest);
            } catch (IOException e) {
                logger.log(Level.SEVERE, "Nie udało się zapisać " + file, e);
            }
        }
    }

    private Path file(UUID id) {
        return folder.resolve(id + END);
    }

    private Path backup(UUID id) {
        return folder.resolve(id + ".bak");
    }
}
