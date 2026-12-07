package pl.mchosting.server.kosmetyki;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import pl.mchosting.server.api.Cosmetics;

/**
 * A player's saved looks: up to {@link #COUNT} sets of what is worn in each slot, switched with
 * one click. Saved as text lines {@code <set>.<slot>=<cosmetic id>}. Plain logic, no Bukkit.
 */
record LookSets(List<Map<String, String>> sets) {

    static final int COUNT = 3;

    static final LookSets EMPTY = new LookSets(empty());

    LookSets {
        if (sets.size() != COUNT) {
            throw new IllegalArgumentException("need " + COUNT + " sets, got " + sets.size());
        }
        sets = sets.stream()
                .map(set -> Collections.unmodifiableMap(new LinkedHashMap<>(set)))
                .toList();
    }

    private static List<Map<String, String>> empty() {
        List<Map<String, String>> sets = new ArrayList<>();
        for (int i = 0; i < COUNT; i++) {
            sets.add(Map.of());
        }
        return sets;
    }

    Map<String, String> set(int index) {
        return sets.get(index);
    }

    /** These sets with set {@code index} replaced by what {@code cosmetics} wears now. */
    LookSets withSaved(int index, Cosmetics cosmetics) {
        List<Map<String, String>> updated = new ArrayList<>(sets);
        updated.set(index, cosmetics.equipped());
        return new LookSets(updated);
    }

    /** What set {@code index} puts in {@code slot}: a cosmetic the player owns, or nothing. */
    Optional<String> wornIn(int index, String slot, Cosmetics cosmetics) {
        return Optional.ofNullable(sets.get(index).get(slot)).filter(cosmetics::owns);
    }

    List<String> encode() {
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < COUNT; i++) {
            for (Map.Entry<String, String> entry : sets.get(i).entrySet()) {
                lines.add((i + 1) + "." + entry.getKey() + "=" + entry.getValue());
            }
        }
        return lines;
    }

    /** Reads lines written by {@link #encode}; broken lines are skipped. */
    static LookSets decode(List<String> lines) {
        List<Map<String, String>> sets = new ArrayList<>();
        for (int i = 0; i < COUNT; i++) {
            sets.add(new LinkedHashMap<>());
        }
        for (String line : lines) {
            int eq = line.indexOf('=');
            int dot = line.indexOf('.');
            if (eq < 0 || dot < 0 || dot > eq) {
                continue;
            }
            int index;
            try {
                index = Integer.parseInt(line.substring(0, dot).trim()) - 1;
            } catch (NumberFormatException e) {
                continue;
            }
            String slot = line.substring(dot + 1, eq).trim();
            String id = line.substring(eq + 1).trim();
            if (index >= 0 && index < COUNT && Cosmetics.isValidId(slot) && Cosmetics.isValidId(id)) {
                sets.get(index).put(slot, id);
            }
        }
        return new LookSets(sets);
    }
}
