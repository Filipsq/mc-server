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
        return displays(quality, length());
    }

    /** The same with a projectile that is in the air for {@code flown} ticks: after that it leaves nothing behind. */
    public int displays(Quality quality, int flown) {
        int most = 0;
        for (int tick = 0; tick < length(); tick++) {
            int alive = 0;
            for (Layer layer : layers) {
                if (layer.isParticle() || !quality.shows(layer.lod())) continue;
                if (layer.isLeft()) alive += layer.copies() * pieces(layer, flown);
                else if (tick >= layer.start() && tick < layer.end()) alive += layer.copies();
            }
            most = Math.max(most, alive);
        }
        return most;
    }

    /** Most pieces of a layer that lie on the way at a time; a line gets one more where its projectile ended. */
    private static int pieces(Layer layer, int flown) {
        int dropped = Math.ceilDiv(Math.max(0, flown - layer.start()), layer.every());
        if (layer.anchor() == Layer.Anchor.LINE) dropped++;
        return Math.min(dropped, Math.ceilDiv(layer.life(), layer.every()));
    }

    /**
     * The effect on the clock of a real attack: every layer moved to its beat (see {@link Layer#on(Beats)}).
     * Layers that ride on a projectile are left out; they start when the projectile does, see {@link #flight(int)}.
     */
    public Timeline planned(Beats plan) {
        List<Layer> timed = new ArrayList<>();
        boolean flies = flies();
        for (Layer layer : layers) {
            if (layer.rides() || flies && layer.isLeft()) continue;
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

    /**
     * Only the layers that ride on projectile number {@code lane} of a volley, counted from 0, and what it leaves behind
     * on its way.
     */
    public Timeline flight(int lane) {
        List<Layer> riding = new ArrayList<>();
        for (Layer layer : layers) if ((layer.rides() || layer.isLeft()) && layer.goesWith(lane)) riding.add(layer);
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
            Timeline effect = parse(entry.getKey(), (List<Map<String, Object>>) entry.getValue());
            for (Layer layer : effect.layers())
                if (layer.hit() != 0
                        && (layer.on() != Beat.CONTACT
                                || layer.anchor() != Layer.Anchor.ORIGIN && layer.anchor() != Layer.Anchor.HAND))
                    throw new IllegalArgumentException("Effect " + entry.getKey()
                            + ": Only contact layers at the attacker can belong to a later hit");
            book.put(entry.getKey(), effect);
        }
        return book;
    }

    /** Reads one effect: a list of layers, each with its {@code repeat} written out. */
    public static Timeline parse(String name, List<Map<String, Object>> raw) {
        List<Layer> layers = new ArrayList<>();
        try {
            for (Map<String, Object> layer : raw) for (var one : repeated(layer)) layers.add(Layer.parse(one));
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Effect " + name + ": " + e.getMessage(), e);
        }
        return new Timeline(name, List.copyOf(layers));
    }

    /**
     * A layer written once but drawn several times: {@code repeat: {times, step, turn, start, hit, scale, rot}} makes a
     * row of slabs, a fan of flames or hammers that fall one after another. Every next copy is moved by {@code step},
     * turned by {@code turn} degrees around the effect's middle (its {@code travel} turns too), begins {@code start}
     * ticks later, belongs to the {@code hit}-th hit after that of the last one, is {@code scale} times as big and tilted
     * by {@code rot} more.
     */
    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> repeated(Map<String, Object> raw) {
        if (!(raw.get("repeat") instanceof Map<?, ?> row)) return List.of(raw);
        int times = ((Number) row.get("times")).intValue();
        double[] step = Layer.list(row.get("step"), 3, 0), tilt = Layer.list(row.get("rot"), 3, 0);
        double[] pos = Layer.list(raw.get("pos"), 3, 0), rot = Layer.list(raw.get("rot"), 3, 0);
        Map<String, Object> settings = (Map<String, Object>) row;
        double turn = Layer.number(settings, "turn", 0), later = Layer.number(settings, "start", 0);
        double growth = Layer.number(settings, "scale", 1);
        List<Map<String, Object>> all = new ArrayList<>();
        for (int i = 0; i < times; i++) {
            double angle = Math.toRadians(turn * i), sin = Math.sin(angle), cos = Math.cos(angle);
            double side = pos[0] + step[0] * i, forward = pos[2] + step[2] * i;
            Map<String, Object> one = new LinkedHashMap<>(raw);
            one.remove("repeat");
            one.put("pos", List.of(side * cos + forward * sin, pos[1] + step[1] * i, forward * cos - side * sin));
            one.put("rot", List.of(rot[0] + tilt[0] * i + turn * i, rot[1] + tilt[1] * i, rot[2] + tilt[2] * i));
            one.put("start", (int) Math.round(Layer.number(raw, "start", 0) + later * i));
            one.put("heading", Layer.number(raw, "heading", 0) + turn * i);
            one.put("hit", (int) (Layer.number(raw, "hit", 0) + Layer.number(settings, "hit", 0) * i));
            if (growth != 1) one.put("scale", grown(raw.getOrDefault("scale", 1), Math.pow(growth, i)));
            all.add(one);
        }
        return all;
    }

    private static Object grown(Object scale, double factor) {
        if (scale instanceof Number n) return n.doubleValue() * factor;
        List<Object> parts = new ArrayList<>();
        for (Object part : (List<?>) scale) parts.add(grown(part, factor));
        return parts;
    }
}
