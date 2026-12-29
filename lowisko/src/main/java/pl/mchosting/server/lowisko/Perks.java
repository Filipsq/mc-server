package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * What the crew of a player has bought, as the {@link Journal} counts with it. It is not saved there: it comes from the
 * {@link Crew} whenever something of it changes.
 */
record Perks(Map<Perk, Integer> levels) {

    /** Somebody without a crew. */
    static final Perks NONE = new Perks(Map.of());

    /** So many of the crew have to sail in one boat. */
    static final int TOGETHER = 2;

    Perks {
        levels = Map.copyOf(levels);
    }

    int level(Perk perk) {
        return levels.getOrDefault(perk, 0);
    }

    /** What a level of it gives, whether it works right now or not. */
    int amount(Perk perk) {
        return perk.amount(level(perk));
    }

    /** @param mates how many of the crew sail together with the player, themselves included; 0 on land */
    boolean works(Perk perk, int mates) {
        return level(perk) > 0 && (!perk.together || mates >= TOGETHER);
    }

    /** Whether the flag of the crew has a golden edge. */
    boolean golden() {
        return level(Perk.BANDERA) == Perk.BANDERA.most();
    }

    /** By how much it makes something better right now. */
    int gives(Stat stat, int mates) {
        return Arrays.stream(Perk.values())
                .filter(perk -> perk.stat == stat && works(perk, mates))
                .mapToInt(this::amount)
                .sum();
    }

    /** The same one by one, for the window that tells where everything comes from. */
    List<Gains.Source> sources(Stat stat, int mates) {
        List<Gains.Source> sources = new ArrayList<>();
        for (Perk perk : Perk.values()) {
            if (perk.stat == stat && works(perk, mates)) {
                sources.add(new Gains.Source("Załoga: " + perk.brief, amount(perk)));
            }
        }
        return sources;
    }

    /** What the crew has and what does not work right now, because too few of it are aboard. */
    List<String> sleeping(Stat stat, int mates) {
        return Arrays.stream(Perk.values())
                .filter(perk -> perk.stat == stat && level(perk) > 0 && !works(perk, mates))
                .map(perk -> perk.brief + " (razem z załogą)")
                .toList();
    }
}
