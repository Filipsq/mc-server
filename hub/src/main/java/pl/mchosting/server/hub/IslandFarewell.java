package pl.mchosting.server.hub;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * Takes the old islands out of config.yml. The spawn, the gates and other points were saved in the
 * world "wyspy", which is not loaded any more, and Bukkit cannot read a place in a missing world.
 */
final class IslandFarewell {

    static final String OLD_WORLD = "wyspy";

    private static final Pattern POINT = Pattern.compile("  [A-Za-z0-9_-]+:\\s*");
    private static final Pattern IN_OLD_WORLD =
            Pattern.compile("\\s+world(_key)?:\\s*['\"]?(minecraft:)?" + OLD_WORLD + "['\"]?\\s*");
    private static final Pattern OLD_GATE = Pattern.compile("\\s+[A-Za-z0-9_-]+:\\s*['\"]?" + OLD_WORLD + "\\s.*");

    private IslandFarewell() {}

    /** The file without the points and gates of the old world; everything else stays as it is. */
    static String without(String yaml) {
        List<String> kept = new ArrayList<>();
        List<String> point = new ArrayList<>();
        for (String line : yaml.split("\n", -1)) {
            boolean inside = !point.isEmpty() && line.startsWith("    ");
            if (!inside) {
                keep(point, kept);
            }
            if (inside || POINT.matcher(line).matches()) {
                point.add(line);
            } else if (!OLD_GATE.matcher(line).matches()) {
                kept.add(line);
            }
        }
        keep(point, kept);
        return String.join("\n", kept);
    }

    /** Moves the lines of a point over, unless it is in the old world. */
    private static void keep(List<String> point, List<String> kept) {
        if (point.stream().noneMatch(line -> IN_OLD_WORLD.matcher(line).matches())) {
            kept.addAll(point);
        }
        point.clear();
    }

    /** Cleans the file before it is read; does nothing the second time. */
    static void clean(Path config, Logger logger) {
        if (!Files.exists(config)) {
            return;
        }
        try {
            String text = Files.readString(config, StandardCharsets.UTF_8);
            String cleaned = without(text);
            if (!cleaned.equals(text)) {
                Files.writeString(config, cleaned, StandardCharsets.UTF_8);
                logger.info("Took the points and gates of the old island hub out of config.yml.");
            }
        } catch (IOException e) {
            logger.warning("Could not clean config.yml: " + e.getMessage());
        }
    }
}
