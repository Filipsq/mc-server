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

    /**
     * The effect on the clock of a real attack: every layer moved to its beat (see {@link Layer#on(Beats)}).
     * Layers that ride on a projectile are left out; they start when the projectile does, see {@link #flight()}.
     */
    public Timeline planned(Beats plan) {
        List<Layer> timed = new ArrayList<>();
        for (Layer layer : layers) {
            if (layer.anchor() == Layer.Anchor.PATH) continue;
            Layer on = layer.on(plan);
            if (on != null) timed.add(on);
        }
        return new Timeline(name, List.copyOf(timed));
    }

    /** Several effects played as one; parts that are null are skipped. */
    public static Timeline join(String name, Timeline... parts) {
        List<Layer> all = new ArrayList<>();
        for (Timeline part : parts) if (part != null) all.addAll(part.layers());
        return new Timeline(name, List.copyOf(all));
    }

    /** Only the layers that ride on a projectile. */
    public Timeline flight() {
        List<Layer> riding = new ArrayList<>();
        for (Layer layer : layers) if (layer.anchor() == Layer.Anchor.PATH) riding.add(layer);
        return new Timeline(name, List.copyOf(riding));
    }

    /** Most particles the effect asks for over its whole life, before any limit. */
    public int particles() {
        int sum = 0;
        for (Layer layer : layers) if (layer.isParticle()) sum += layer.count() * ((layer.life() + 1) / 2);
        return sum;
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
            // Keys that start with an underscore are settings of the book, not effects (see Motifs).
            if (entry.getKey().startsWith("_")) continue;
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
