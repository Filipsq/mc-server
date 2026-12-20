package pl.mchosting.server.legendy;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.yaml.snakeyaml.Yaml;
import pl.mchosting.server.legendy.combat.Armory;
import pl.mchosting.server.legendy.vfx.Timeline;

/** The weapon catalogue and the effect book, read once from the plugin's own files when it starts. */
final class CombatData {
    private static Armory armory;
    private static Map<String, Timeline> effects = Map.of();

    private CombatData() {}

    /** Reads {@code walka/bronie.yml} and {@code walka/efekty.yml}; a mistake in them stops the plugin early. */
    static void load() {
        armory = new Armory(read("walka/bronie.yml"));
        effects = Timeline.parseAll(read("walka/efekty.yml"));
    }

    static Armory armory() {
        if (armory == null) load();
        return armory;
    }

    /** The effect of that name, or null when the book has none (the attack then plays without it). */
    static Timeline effect(String name) {
        if (armory == null) load();
        return effects.get(name);
    }

    private static Map<String, Object> read(String path) {
        try (InputStream in = CombatData.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("Missing " + path);
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                return new Yaml().load(reader);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
