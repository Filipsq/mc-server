package pl.mchosting.server.core;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Files as they were before the full reset touched them, by their {@link ResetPlaces} names, in one
 * zip file. A name without contents was not there, so going back means taking the file away.
 */
final class ResetCopy {

    /** The entry with the names of the files that were not there, one in a line. */
    private static final String MISSING = "nie-bylo.txt";

    private ResetCopy() {}

    /**
     * Writes the copy and reads it back from the disk.
     *
     * @throws IOException also when what was read back is not what was meant to be written
     */
    static void write(Path zip, Map<String, Optional<byte[]>> files) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        StringBuilder missing = new StringBuilder();
        try (ZipOutputStream out = new ZipOutputStream(bytes, StandardCharsets.UTF_8)) {
            for (Map.Entry<String, Optional<byte[]>> file : new TreeMap<>(files).entrySet()) {
                if (file.getValue().isEmpty()) {
                    missing.append(file.getKey()).append('\n');
                    continue;
                }
                out.putNextEntry(new ZipEntry(file.getKey()));
                out.write(file.getValue().get());
                out.closeEntry();
            }
            out.putNextEntry(new ZipEntry(MISSING));
            out.write(missing.toString().getBytes(StandardCharsets.UTF_8));
            out.closeEntry();
        }
        ResetPlaces.write(zip, bytes.toByteArray());
        if (!same(read(zip), files)) {
            throw new IOException("the copy " + zip.getFileName() + " is not what it should be");
        }
    }

    static Map<String, Optional<byte[]>> read(Path zip) throws IOException {
        Map<String, Optional<byte[]>> files = new TreeMap<>();
        boolean whole = false;
        try (ZipInputStream in =
                new ZipInputStream(new ByteArrayInputStream(Files.readAllBytes(zip)), StandardCharsets.UTF_8)) {
            for (ZipEntry entry = in.getNextEntry(); entry != null; entry = in.getNextEntry()) {
                byte[] contents = in.readAllBytes();
                if (entry.getName().equals(MISSING)) {
                    whole = true;
                    new String(contents, StandardCharsets.UTF_8)
                            .lines()
                            .forEach(name -> files.put(name, Optional.empty()));
                } else {
                    files.put(entry.getName(), Optional.of(contents));
                }
            }
        }
        if (!whole) {
            throw new IOException("the copy " + zip.getFileName() + " is cut off");
        }
        return files;
    }

    static boolean same(Map<String, Optional<byte[]>> one, Map<String, Optional<byte[]>> other) {
        return one.keySet().equals(other.keySet())
                && one.entrySet().stream().allMatch(file -> same(file.getValue(), other.get(file.getKey())));
    }

    static boolean same(Optional<byte[]> one, Optional<byte[]> other) {
        return one.isPresent() == other.isPresent() && (one.isEmpty() || Arrays.equals(one.get(), other.get()));
    }
}
