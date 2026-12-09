package pl.mchosting.server.api;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Cosmetics a player bought with mcoins and which one they wear in each slot. Only how a player
 * looks, never an advantage in a game. Ids and slots are chosen by the cosmetics plugin, for
 * example {@code skrzydla.aniol} in slot {@code skrzydla}.
 *
 * @param owned ids of bought cosmetics
 * @param equipped slot to the id worn in it; only owned ids
 */
public record Cosmetics(Set<String> owned, Map<String, String> equipped) {

    public static final Cosmetics NONE = new Cosmetics(Set.of(), Map.of());

    private static final Pattern ID = Pattern.compile("[a-z0-9_]+(\\.[a-z0-9_]+)*");

    public Cosmetics {
        owned = Set.copyOf(owned);
        equipped = Map.copyOf(equipped);
        for (String id : owned) {
            if (!isValidId(id)) {
                throw new IllegalArgumentException("bad cosmetic id " + id);
            }
        }
        for (Map.Entry<String, String> worn : equipped.entrySet()) {
            if (!isValidId(worn.getKey()) || !owned.contains(worn.getValue())) {
                throw new IllegalArgumentException("cannot wear " + worn.getValue() + " in " + worn.getKey());
            }
        }
    }

    /** Lower-case letters, digits and {@code _}, parts joined with dots. */
    public static boolean isValidId(String id) {
        return id != null && ID.matcher(id).matches();
    }

    public boolean owns(String id) {
        return owned.contains(id);
    }

    public Optional<String> worn(String slot) {
        return Optional.ofNullable(equipped.get(slot));
    }

    public Cosmetics withOwned(String id) {
        Objects.requireNonNull(id, "id");
        Set<String> updated = new HashSet<>(owned);
        updated.add(id);
        return new Cosmetics(updated, equipped);
    }

    /**
     * Wears {@code id} in {@code slot}, or takes the slot off with empty.
     *
     * @throws IllegalArgumentException if the cosmetic is not owned
     */
    public Cosmetics withWorn(String slot, Optional<String> id) {
        Map<String, String> updated = new HashMap<>(equipped);
        id.ifPresentOrElse(value -> updated.put(slot, value), () -> updated.remove(slot));
        return new Cosmetics(owned, updated);
    }
}
