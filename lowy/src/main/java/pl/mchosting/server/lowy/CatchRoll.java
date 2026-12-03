package pl.mchosting.server.lowy;

import java.util.random.RandomGenerator;

/**
 * What a hit animal turns out to be. Luck comes from the weapon and grows with the distance of the
 * shot, so long shots are worth more. A size or finish with odds "1 in N" comes up with chance
 * {@code luck / N} (at most certain); the rarest one that comes up wins.
 */
final class CatchRoll {

    /** Each this many blocks of distance add the weapon's luck once more. */
    static final double DISTANCE_STEP = 60.0;

    private CatchRoll() {}

    static double luck(Weapon weapon, double distance) {
        return weapon.luck() * (1.0 + Math.max(0.0, distance) / DISTANCE_STEP);
    }

    static Specimen roll(Species species, double luck, RandomGenerator random) {
        return new Specimen(species, rollSize(luck, random), rollFinish(luck, random));
    }

    static Size rollSize(double luck, RandomGenerator random) {
        Size[] sizes = Size.values();
        for (int i = sizes.length - 1; i > 0; i--) {
            if (hits(luck, sizes[i].odds(), random)) {
                return sizes[i];
            }
        }
        return Size.ZWYKLY;
    }

    static Finish rollFinish(double luck, RandomGenerator random) {
        Finish[] finishes = Finish.values();
        for (int i = finishes.length - 1; i > 0; i--) {
            if (hits(luck, finishes[i].odds(), random)) {
                return finishes[i];
            }
        }
        return Finish.ZWYKLY;
    }

    /** Chance of one size or finish, for the shop's "1 na N" hints. */
    static double chance(double luck, long odds) {
        return Math.min(1.0, Math.max(0.0, luck) / odds);
    }

    private static boolean hits(double luck, long odds, RandomGenerator random) {
        return random.nextDouble() < chance(luck, odds);
    }
}
