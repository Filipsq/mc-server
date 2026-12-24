package pl.mchosting.server.legendy.combat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;

/** The weapon catalogue, read from {@code walka/bronie.yml}. */
public final class Armory {
    private final Map<String, WeaponSpec> weapons = new LinkedHashMap<>();

    /** @param raw the parsed YAML document: weapon id to its settings */
    @SuppressWarnings("unchecked")
    public Armory(Map<String, Object> raw) {
        for (var entry : raw.entrySet())
            weapons.put(entry.getKey(), WeaponSpec.parse(entry.getKey(), (Map<String, Object>) entry.getValue()));
        if (weapons.isEmpty()) throw new IllegalArgumentException("No weapons configured");
        // Measured now, so that nobody waits for it when a window opens.
        weapons.values().forEach(Sparring::damage);
    }

    public WeaponSpec get(String id) {
        return weapons.get(id);
    }

    public List<WeaponSpec> all() {
        return List.copyOf(weapons.values());
    }

    /** The weapon every new player owns: the first one in the file. */
    public WeaponSpec starter() {
        return weapons.values().iterator().next();
    }

    /**
     * Rolls a weapon drop: first the rarity, then one of the weapons of that rarity. A rarity without weapons
     * falls back to the nearest lower one that has some.
     */
    public WeaponSpec roll(RandomGenerator random, double luck) {
        Rarity rarity = Rarity.roll(random.nextInt(Rarity.TOTAL), luck);
        for (int tier = rarity.ordinal(); tier >= 0; tier--) {
            List<WeaponSpec> pool = new ArrayList<>();
            for (WeaponSpec w : weapons.values()) if (w.rarity().ordinal() == tier) pool.add(w);
            if (!pool.isEmpty()) return pool.get(random.nextInt(pool.size()));
        }
        return starter();
    }
}
