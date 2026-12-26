package pl.mchosting.server.lowisko;

import java.util.random.RandomGenerator;

/**
 * Luck is one number: by how many percent rare, epic, legendary and mythic fish bite more often. It is the sum of
 * the luck of the rod, of the {@link Lure}, of the pages of the album, of fresh bait and of {@link Skill#HACZYK}, and never more than
 * {@link #MOST}, which doubles those chances. What they gain is taken from the common fish; uncommon fish stay as they
 * are.
 */
final class Luck {

    /** The most luck there is: twice the chance. */
    static final int MOST = 100;

    /** Luck for a page of the album with all fish but one. */
    static final int PAGE = 5;

    /** Luck of a cast with fresh bait. */
    static final int BAIT = 20;

    /** The catch on one island by which a mythic fish has come for sure. */
    static final int PITY = 900;

    /** Chances are counted in parts of this. */
    static final int ALL = Rarity.ALL * 100;

    private Luck() {}

    /** @param skill what the player has learned, in percent */
    static int of(Rod rod, Lure lure, int pages, boolean bait, int skill) {
        return Math.clamp(rod.luck + lure.luck + (long) pages * PAGE + (bait ? BAIT : 0) + skill, 0, MOST);
    }

    /** The chance of a rarity with this much luck, in parts of {@link #ALL}. */
    static int chance(Rarity rarity, int luck) {
        if (rarity != Rarity.ZWYKLA) {
            return rarity.weight * (rarity == Rarity.NIEZWYKLA ? 100 : 100 + Math.clamp(luck, 0, MOST));
        }
        int others = 0;
        for (Rarity other : Rarity.values()) {
            if (other != Rarity.ZWYKLA) {
                others += chance(other, luck);
            }
        }
        return ALL - others;
    }

    /**
     * The rarity of the next fish.
     *
     * @param dry fish caught on this island since the last mythic one
     */
    static Rarity roll(RandomGenerator random, int luck, int dry) {
        if (dry >= PITY - 1) {
            return Rarity.MITYCZNA;
        }
        int left = random.nextInt(ALL);
        for (Rarity rarity : Rarity.values()) {
            left -= chance(rarity, luck);
            if (left < 0) {
                return rarity;
            }
        }
        throw new IllegalStateException("chances do not add up");
    }
}
