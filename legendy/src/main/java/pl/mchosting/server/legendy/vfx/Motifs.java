package pl.mchosting.server.legendy.vfx;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The visual identity of every weapon: which motif (nature, sand, ice, water, spore, magma, wind, crystal, storm,
 * astral) dresses its attacks. A motif is three effects of the book: {@code prep_<motif>} while the weapon is
 * drawn back, {@code trail_<motif>} with the swing and {@code hit_<motif>} on the enemy that was hit.
 *
 * <p>Weapons on the {@link #OWN} list have attacks drawn for them alone, down to the hit and the explosion: they
 * wear a motif nobody else has, whose explosion is {@code burst_<motif>}, whose mark on further enemies is {@code
 * glance_<motif>} and whose projectiles bounce or turn back with {@code turn_<motif>}, stick in a wall with {@code
 * stuck_<motif>} and go out in the air with {@code spent_<motif>}. Nothing generic is laid over them.
 */
public final class Motifs {
    /** Key of the effect book that maps weapon ids to motifs. */
    public static final String KEY = "_motywy";
    /** Key of the effect book that lists the weapons with attacks of their own. */
    public static final String OWN = "_wlasne";

    /** Added to the name of an attack: what it leaves on every enemy it strikes, on top of the weapon's hit. */
    public static final String ON_ENEMY = "_na_wrogu";
    /** Added to the name of an attack that leaps from enemy to enemy: what is stretched between two of them. */
    public static final String LEAP = "_skok";

    private final Map<String, String> byWeapon = new LinkedHashMap<>();
    private final Set<String> own = new LinkedHashSet<>();

    private Motifs() {}

    /** Reads the weapon to motif table from the parsed effect book. */
    public static Motifs parse(Map<String, Object> book) {
        Motifs motifs = new Motifs();
        if (book.get(KEY) instanceof Map<?, ?> table)
            for (var entry : table.entrySet())
                motifs.byWeapon.put(entry.getKey().toString(), entry.getValue().toString());
        if (book.get(OWN) instanceof List<?> list) for (Object weapon : list) motifs.own.add(weapon.toString());
        return motifs;
    }

    /** The motif of a weapon, or null when the book names none (the attack then plays without the dressing). */
    public String of(String weapon) {
        return byWeapon.get(weapon);
    }

    public Set<String> all() {
        return new LinkedHashSet<>(byWeapon.values());
    }

    /** True for a weapon whose attacks are drawn for it alone. */
    public boolean own(String weapon) {
        return own.contains(weapon);
    }

    /** The weapons whose attacks are drawn for them alone. */
    public Set<String> owners() {
        return Set.copyOf(own);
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

    /** Name of the smaller mark on every further enemy of the same attack, and on one that is hit again at once. */
    public static String glance(String motif) {
        return "glance_" + motif;
    }

    /** Name of the explosion of a projectile. */
    public static String burst(String motif) {
        return "burst_" + motif;
    }

    /** Name of the effect where a projectile changes its way: it bounces off a wall or turns back to the hand. */
    public static String turn(String motif) {
        return "turn_" + motif;
    }

    /** Name of the effect where a projectile that does not burst runs into a wall or the floor. */
    public static String stuck(String motif) {
        return "stuck_" + motif;
    }

    /** Name of the effect where such a projectile has flown as far as it can and is still in the air. */
    public static String spent(String motif) {
        return "spent_" + motif;
    }
}
