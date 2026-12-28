package pl.mchosting.server.lowisko;

import java.util.random.RandomGenerator;

/**
 * Luck is one number: by how many percent rare fish and all better ones bite more often. It is the sum of
 * the luck of the rod, of the {@link Lure}, of the pages of the album, of fresh bait and of {@link Skill#HACZYK}, and never more than
 * {@link #MOST}, which doubles those chances. Only a good place comes on top of that, see {@link Grounds}. What they gain is taken
 * from the common fish, and when those get few, from the uncommon ones as well.
 */
final class Luck {

    /** The most luck a player has by themselves: twice the chance. */
    static final int MOST = 100;

    /** The most luck there is, at the best place of the sea: four times the chance. */
    static final int TOP = 300;

    /** Of a hundred fish that are not even rare never more than this many are uncommon. */
    private static final int UNCOMMON = 60;

    /** Near an island so many fish of a hundred are uncommon; the others are common, and there is nothing else. */
    static final int SMALL = 20;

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
        int more = 100 + Math.clamp(luck, 0, TOP);
        if (rarity.compareTo(Rarity.RZADKA) >= 0) {
            return rarity.chance * more;
        }
        int left = ALL;
        for (Rarity better : Rarity.values()) {
            left -= better.compareTo(Rarity.RZADKA) >= 0 ? better.chance * more : 0;
        }
        int uncommon = Math.min(Rarity.NIEZWYKLA.chance * 100, left / 100 * UNCOMMON);
        return rarity == Rarity.NIEZWYKLA ? uncommon : left - uncommon;
    }

    /** The rarity of the next fish near an island, for everybody the same. */
    static Rarity small(RandomGenerator random) {
        return random.nextInt(100) < SMALL ? Rarity.NIEZWYKLA : Rarity.ZWYKLA;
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
