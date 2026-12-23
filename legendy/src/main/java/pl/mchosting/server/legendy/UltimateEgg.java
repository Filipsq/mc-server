package pl.mchosting.server.legendy;

import java.util.List;
import java.util.random.RandomGenerator;
import java.util.stream.IntStream;

/**
 * The rainbow egg of the end game (Fiq 2026-12-23): the only way to the {@link Ultimate} companions. It opens for those
 * who beat the last dungeon and costs no crystals, only shells, which the Masters' Trials give. Its odds are written
 * out in its window. Every thirtieth egg is sure to hold an ultimate companion, and as long as one is missing it is
 * always a missing one. Pure.
 */
final class UltimateEgg {
    static final String NAME = "Tęczowe jajko";
    /** Its number, after the hundred eggs of the hatchery: the models are named by it. */
    static final int ID = HatcheryInfo.EGGS;
    /** Shells one egg costs, and the dungeon that has to be beaten first. */
    static final int SHELLS = 10, DUNGEON = 50;
    /** This egg since the last ultimate companion is sure to hold one. */
    static final int PITY = 30;
    /** Eggs one rainbow clover works for, and its price in mcoins (Fiq 2026-12-23: "Tak, z małym luckiem za mcoiny"). */
    static final int LUCKY = 3, CLOVER = 30;
    /** Crystals in the commonest egg. */
    static final int GEMS = 5000;

    /** What the egg may hold, with the chance in thousandths of a percent, as in {@link Atlas#weights}. */
    enum Prize {
        GEMS("5 000 kryształów", -1, 55_000),
        LEGENDARY("Legendarny pomocnik", 4, 25_000),
        MYTHIC("Mityczny pomocnik", 5, 12_000),
        SECRET("Sekretny pomocnik", 6, 3_000),
        ULTIMATE("Postać Ultimate", 7, 5_000);

        final String label;
        /** Rank of the companion ({@link Roster#RANKS}), or -1 for crystals. */
        final int rank;

        private final int chance;

        Prize(String label, int rank, int chance) {
            this.label = label;
            this.rank = rank;
            this.chance = chance;
        }

        /** The clover takes from the crystals what it adds to the ultimate companions. */
        int chance(boolean lucky) {
            return !lucky ? chance : this == ULTIMATE ? chance + LUCK : this == GEMS ? chance - LUCK : chance;
        }
    }

    /** What a clover adds to the chance of an ultimate companion: 7,5% instead of 5%. */
    static final int LUCK = 2_500;

    /** An opened egg: {@code hero} is -1 for crystals, {@code sure} tells that the guarantee gave it. */
    record Drop(Prize prize, int hero, boolean fresh, boolean sure) {}

    /** Opens an egg for its shells, or returns null when there are too few. */
    static Drop open(Roster r, RandomGenerator dice) {
        if (r.shells < SHELLS) return null;
        r.shells -= SHELLS;
        boolean sure = ++r.rainbow >= PITY;
        // A clover is not spent on an egg that is sure anyway.
        boolean lucky = !sure && r.clover > 0;
        if (lucky) r.clover--;
        Prize prize = sure ? Prize.ULTIMATE : pick(dice.nextInt(100_000), lucky);
        if (prize == Prize.ULTIMATE) r.rainbow = 0;
        if (prize == Prize.GEMS) {
            r.gems += GEMS;
            return new Drop(prize, -1, false, sure);
        }
        List<Integer> pool = pool(r, prize);
        int hero = pool.get(dice.nextInt(pool.size()));
        boolean fresh = !r.owns(hero);
        r.receive(hero);
        return new Drop(prize, hero, fresh, sure);
    }

    static Prize pick(int roll, boolean lucky) {
        for (Prize prize : Prize.values()) if ((roll -= prize.chance(lucky)) < 0) return prize;
        return Prize.ULTIMATE;
    }

    /** The companions a prize is drawn from; of the ultimate ones those still missing, as long as there are any. */
    static List<Integer> pool(Roster r, Prize prize) {
        List<Integer> all = IntStream.range(0, Roster.NAMES.length)
                .filter(id -> Roster.rank(id) == prize.rank)
                .boxed()
                .toList();
        List<Integer> missing = all.stream().filter(id -> !r.owns(id)).toList();
        return prize == Prize.ULTIMATE && !missing.isEmpty() ? missing : all;
    }

    /**
     * Shells for boss number {@code floor} (from 1) of a trial in dungeon {@code level} (from 0). The tower pays for a
     * floor once a day and the raid for the first win of a day; {@link Shells} keeps that.
     */
    static int shells(Challenge mode, int level, int floor) {
        return switch (mode) {
            case NORMAL -> 0;
            case NIGHTMARE -> level >= 40 ? 3 : 0;
            case RUSH -> floor % 2 == 0 ? 1 : 0;
            case TOWER -> floor % 5 == 0 ? 2 : 0;
            case RAID -> 5;
        };
    }

    private UltimateEgg() {}
}
