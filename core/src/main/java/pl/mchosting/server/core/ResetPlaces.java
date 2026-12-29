package pl.mchosting.server.core;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Optional;

/**
 * Where the full reset finds things, and one name for every file wherever the server stands: {@code
 * pluginy/MchostingLowy/gracze/…} and {@code swiat/players/data/…}. Copies are kept under these names.
 *
 * @param plugins the folder of the plugins
 * @param level the folder of the main world, which also holds the saves of the players
 */
record ResetPlaces(Path plugins, Path level) {

    static final String PLUGINS = "pluginy/";
    static final String LEVEL = "swiat/";

    String name(Path file) {
        if (file.startsWith(plugins)) {
            return PLUGINS + slashes(plugins.relativize(file));
        }
        if (file.startsWith(level)) {
            return LEVEL + slashes(level.relativize(file));
        }
        throw new IllegalArgumentException(file + " is neither in " + plugins + " nor in " + level);
    }

    /** @throws IllegalArgumentException when the name points outside, as only a tampered copy could */
    Path file(String name) {
        Path base = name.startsWith(PLUGINS) ? plugins : level;
        if (!name.startsWith(PLUGINS) && !name.startsWith(LEVEL)) {
            throw new IllegalArgumentException("unknown place " + name);
        }
        Path file = base.resolve(name.substring(name.indexOf('/') + 1)).normalize();
        if (!file.startsWith(base) || file.equals(base)) {
            throw new IllegalArgumentException("outside of the server's data: " + name);
        }
        return file;
    }

    Optional<byte[]> read(String name) throws IOException {
        Path file = file(name);
        return Files.exists(file) ? Optional.of(Files.readAllBytes(file)) : Optional.empty();
    }

    /** Puts the contents in place in one step, or takes the file away when there are none. */
    void put(String name, Optional<byte[]> contents) throws IOException {
        Path file = file(name);
        if (contents.isEmpty()) {
            Files.deleteIfExists(file);
            return;
        }
        write(file, contents.get());
    }

    /** Writes the whole file next to the old one, waits for the disk and then swaps them. */
    static void write(Path file, byte[] contents) throws IOException {
        Files.createDirectories(file.getParent());
        Path temporary = temporary(file);
        try (FileChannel channel = FileChannel.open(
                temporary, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
            ByteBuffer left = ByteBuffer.wrap(contents);
            while (left.hasRemaining()) {
                channel.write(left);
            }
            channel.force(true);
        } catch (IOException | UncheckedIOException e) {
            Files.deleteIfExists(temporary);
            throw e;
        }
        Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    /** Where a file is written before it takes its place. */
    static Path temporary(Path file) {
        return file.resolveSibling(file.getFileName() + ".reset-tmp");
    }

    private static String slashes(Path relative) {
        return relative.toString().replace('\\', '/');
    }
}
