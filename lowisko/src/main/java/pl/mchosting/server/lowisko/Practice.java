package pl.mchosting.server.lowisko;

import java.util.Map;
import java.util.Optional;

/**
 * What an angler learns by playing. Every fish, every place and every big fish brings experience, and experience makes
 * levels; a level brings a point for the tree of {@link Skills}. Nothing else gives points, above all not mcoins.
 */
final class Practice {

    /** For a fish, by rarity. */
    private static final int[] FISH = {10, 14, 22, 32, 48, 110, 350, 900, 2_500};

    /** More for the first fish of a kind. */
    static final int NEW = 30;

    /** More for a fight without a slip, in percent. */
    static final int PERFECT = 50;

    /** A chest instead of a fish. */
    static final int CHEST = 20;

    static final int GIANT = 150;

    /** The first big fish of a kind. */
    static final int FIRST_GIANT = 400;

    static final int LEWIATAN = 1_000;

    static final int SIGHT = 60;

    static final int ISLAND = 150;

    /** A quarter of the map uncovered. */
    static final int QUARTER = 200;

    /** Nobody ever gets there. */
    static final long MOST = 1_000_000_000L;

    /** Shells for a level above the whole tree in the port, more for who has been farther. */
    private static final int GIFT = 600;

    /** The step from level 1 to 2, and how much longer every next step is. */
    private static final int STEP = 120;

    private static final int LONGER = 100;

    private Practice() {}

    static int fish(Rarity rarity, boolean first, boolean perfect) {
        int base = FISH[rarity.ordinal()];
        return base + (perfect ? base * PERFECT / 100 : 0) + (first ? NEW : 0);
    }

    /** What is needed from this level to the next one. */
    static int step(int level) {
        return STEP + LONGER * (level - 1);
    }

    /** The experience with which a level begins; everybody starts with level 1. */
    static long begins(int level) {
        long steps = level - 1;
        return STEP * steps + LONGER * steps * (steps - 1) / 2;
    }

    static int level(long practice) {
        int level = 1;
        while (practice >= begins(level + 1)) {
            level++;
        }
        return level;
    }

    /** How far it is from this level to the next one, from 0 to 1. */
    static double share(long practice) {
        int level = level(practice);
        return (double) (practice - begins(level)) / step(level);
    }

    /**
     * A new step of the angler.
     *
     * @param level the level they have now
     * @param points for the tree of skills
     * @param shells instead of points, for levels above the whole tree
     */
    record Rise(int level, int points, long shells) {}

    /** What a player learns when others would learn so much, see {@link Stat#DOSWIADCZENIE}. */
    static int learns(Journal journal, int amount) {
        return Math.toIntExact(Math.min(MOST, (long) amount * (100 + journal.value(Stat.DOSWIADCZENIE)) / 100));
    }

    /** The player has learned something; empty if it was not enough for a new level. What a level brings is given at once. */
    static Optional<Rise> gain(Journal journal, int amount) {
        int before = level(journal.practice);
        journal.practice = Math.min(MOST, journal.practice + amount);
        int now = level(journal.practice);
        if (now == before) {
            return Optional.empty();
        }
        // Level 1 brings nothing, so the last point comes with the level after as many as the tree has steps.
        int points = Math.clamp(Skills.ALL + 1 - before, 0, now - before);
        long shells = (long) (now - before - points) * GIFT * journal.farthest().worth / 100;
        journal.purse = journal.purse.plus(shells);
        return Optional.of(new Rise(now, points, shells));
    }

    /** What a player had done before there were levels. */
    static long before(Journal journal) {
        long practice = 15L * journal.caught + 1L * QUARTER * journal.charted + 1L * SIGHT * journal.sights.size();
        for (Island island : Island.values()) {
            practice += 1L * NEW * journal.album.species(island);
            practice += journal.sights.contains(island.id()) ? ISLAND - SIGHT : 0;
        }
        for (Map.Entry<Giant, Integer> giant : journal.giants.entrySet()) {
            practice += giant.getKey() == Giant.LEWIATAN ? LEWIATAN : FIRST_GIANT;
        }
        return practice;
    }
}
