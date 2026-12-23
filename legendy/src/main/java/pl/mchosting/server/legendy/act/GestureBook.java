package pl.mchosting.server.legendy.act;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What every companion does while it stands about, read from {@code pomocnicy/gesty.yml}: the gestures under {@code
 * gesty}, who has which under {@code klasy} (the fifteen kinds that come back in every region) and {@code postacie}
 * (the first fifteen and the ultimate ones, each with its own).
 */
public final class GestureBook {
    private final Map<String, Gesture> gestures = new LinkedHashMap<>();
    private final Map<Integer, List<Gesture>> classes, heroes;
    private final int group;

    /** @param group how many kinds there are: the companion after the last one is of the first kind again */
    public GestureBook(Map<String, Object> file, int group) {
        this.group = group;
        map(file.get("gesty")).forEach((name, raw) -> {
            try {
                gestures.put(name.toString(), gesture(name.toString(), map(raw)));
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Gesture " + name + ": " + e.getMessage(), e);
            }
        });
        classes = lists(file.get("klasy"));
        heroes = lists(file.get("postacie"));
    }

    /** The gestures of a companion, its own before those of its kind; never empty. */
    public List<Gesture> of(int hero) {
        List<Gesture> own = heroes.get(hero);
        return own != null ? own : classes.get(hero % group);
    }

    public Collection<Gesture> all() {
        return gestures.values();
    }

    /** The gesture of this name, or null. */
    public Gesture named(String name) {
        return gestures.get(name);
    }

    private Map<Integer, List<Gesture>> lists(Object raw) {
        Map<Integer, List<Gesture>> lists = new LinkedHashMap<>();
        map(raw).forEach((who, names) -> {
            List<Gesture> list = new ArrayList<>();
            for (Object name : (List<?>) names) {
                Gesture gesture = gestures.get(name.toString());
                if (gesture == null) throw new IllegalArgumentException(who + " has no gesture " + name);
                list.add(gesture);
            }
            if (list.isEmpty()) throw new IllegalArgumentException(who + " has no gestures");
            lists.put((Integer) who, List.copyOf(list));
        });
        return lists;
    }

    private static Gesture gesture(String name, Map<?, ?> raw) {
        Map<String, Object> one = plain(raw);
        int end = (int) Act.number(one, "end", 60);
        List<Track> pair = new ArrayList<>();
        if (one.containsKey("one") || one.containsKey("two"))
            for (String who : List.of("one", "two")) pair.add(Track.parse(members(one.get(who)), end));
        return new Gesture(
                name,
                end,
                Act.number(one, "pivot", .1),
                Track.parse(members(one.get("body")), end),
                List.copyOf(pair),
                members(one.get("puffs")).stream().map(Gesture::puff).toList(),
                members(one.get("sounds")).stream().map(Gesture::noise).toList(),
                Boolean.TRUE.equals(one.get("plain")));
    }

    private static List<Map<String, Object>> members(Object list) {
        if (list == null) return List.of();
        return ((List<?>) list).stream().map(member -> plain(map(member))).toList();
    }

    private static Map<String, Object> plain(Map<?, ?> raw) {
        Map<String, Object> plain = new LinkedHashMap<>();
        raw.forEach((key, value) -> plain.put(key.toString(), value));
        return plain;
    }

    private static Map<?, ?> map(Object value) {
        return value == null ? Map.of() : (Map<?, ?>) value;
    }
}
