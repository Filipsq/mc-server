package pl.mchosting.server.legendy.vfx;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * The visual identity of every weapon: which motif (nature, sand, ice, water, spore, magma, wind, crystal, storm,
 * astral) dresses its attacks. A motif is three effects of the book: {@code prep_<motif>} while the weapon is
 * drawn back, {@code trail_<motif>} with the swing and {@code hit_<motif>} on the enemy that was hit.
 */
public final class Motifs {
    /** Key of the effect book that maps weapon ids to motifs. */
    public static final String KEY = "_motywy";

    private final Map<String, String> byWeapon = new LinkedHashMap<>();

    private Motifs() {}

    /** Reads the weapon to motif table from the parsed effect book. */
    public static Motifs parse(Map<String, Object> book) {
        Motifs motifs = new Motifs();
        if (book.get(KEY) instanceof Map<?, ?> table)
            for (var entry : table.entrySet())
                motifs.byWeapon.put(entry.getKey().toString(), entry.getValue().toString());
        return motifs;
    }

    /** The motif of a weapon, or null when the book names none (the attack then plays without the dressing). */
    public String of(String weapon) {
        return byWeapon.get(weapon);
    }

    public Set<String> all() {
        return new LinkedHashSet<>(byWeapon.values());
    }

    /** Name of the wind-up effect of a motif. */
    public static String prepare(String motif) {
        return "prep_" + motif;
    }

    /** Name of the effect that follows the swing. */
    public static String trail(String motif) {
        return "trail_" + motif;
    }

    /** Name of the effect on an enemy that was hit. */
    public static String hit(String motif) {
        return "hit_" + motif;
    }
}
