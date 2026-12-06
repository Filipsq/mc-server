package pl.mchosting.server.hub;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.logging.Logger;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * Fixes a config.yml that cannot be read. Older versions wrote long comments back into the file
 * with their second half cut loose, which is not valid YAML, so the whole config was ignored.
 */
final class ConfigRepair {

    private ConfigRepair() {}

    /**
     * Drops the lines that are neither a comment, a key, a list item nor empty (the loose halves of
     * wrapped comments). Everything else stays as it is.
     */
    static String withoutLooseLines(String yaml) {
        return String.join(
                "\n",
                Arrays.stream(yaml.split("\n", -1))
                        .filter(line -> {
                            String trimmed = line.strip();
                            return trimmed.isEmpty()
                                    || trimmed.startsWith("#")
                                    || trimmed.startsWith("-")
                                    || trimmed.contains(":");
                        })
                        .toList());
    }

    /**
     * Makes sure {@code file} can be read: fixes it if possible, otherwise moves it aside to
     * {@code config.yml.broken} so the plugin starts with the defaults.
     */
    static void ensureReadable(Path file, Logger logger) {
        if (!Files.exists(file)) {
            return;
        }
        try {
            String text = Files.readString(file, StandardCharsets.UTF_8);
            if (parses(text)) {
                return;
            }
            String fixed = withoutLooseLines(text);
            if (parses(fixed)) {
                Files.writeString(file, fixed, StandardCharsets.UTF_8);
                logger.warning("config.yml was broken (loose comment lines); repaired it.");
                return;
            }
            Files.move(file, file.resolveSibling("config.yml.broken"), StandardCopyOption.REPLACE_EXISTING);
            logger.warning("config.yml was broken; moved to config.yml.broken and started with defaults.");
        } catch (IOException e) {
            logger.warning("Could not check config.yml: " + e.getMessage());
        }
    }

    private static boolean parses(String text) {
        try {
            new YamlConfiguration().loadFromString(text);
            return true;
        } catch (InvalidConfigurationException e) {
            return false;
        }
    }
}
