package pl.mchosting.server.legendy.vfx;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A whole effect: its layers on a shared clock. Effects are data, read from {@code walka/efekty.yml}. */
public record Timeline(String name, List<Layer> layers) {
    /** Ticks until the last layer is gone. */
    public int length() {
        int end = 0;
        for (Layer layer : layers) end = Math.max(end, layer.end());
        return end;
    }

    /** Models the effect puts in the world at its busiest for a viewer of the given quality. */
    public int displays(Quality quality) {
        int most = 0;
        for (int tick = 0; tick < length(); tick++) {
            int alive = 0;
            for (Layer layer : layers)
                if (!layer.isParticle() && quality.shows(layer.lod()) && tick >= layer.start() && tick < layer.end())
                    alive += layer.copies();
            most = Math.max(most, alive);
        }
        return most;
    }

    /** True when a layer rides on a projectile. */
    public boolean flies() {
        for (Layer layer : layers) if (layer.anchor() == Layer.Anchor.PATH) return true;
        return false;
    }

    /** Reads every effect of the parsed YAML document: effect name to its list of layers. */
    @SuppressWarnings("unchecked")
    public static Map<String, Timeline> parseAll(Map<String, Object> raw) {
        Map<String, Timeline> book = new LinkedHashMap<>();
        for (var entry : raw.entrySet()) {
            List<Layer> layers = new ArrayList<>();
            try {
                for (Object layer : (List<Object>) entry.getValue())
                    layers.add(Layer.parse((Map<String, Object>) layer));
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Effect " + entry.getKey() + ": " + e.getMessage(), e);
            }
            book.put(entry.getKey(), new Timeline(entry.getKey(), List.copyOf(layers)));
        }
        return book;
    }
}
