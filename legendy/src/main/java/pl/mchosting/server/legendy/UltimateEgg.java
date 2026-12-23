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
    /** The colours of its shell, the main one first. */
    static final int[] COLOURS = {0xA98BFF, 0xFFD86B, 0x5DE3FF};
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
        boolean sure = sure(r), lucky = lucky(r);
        r.shells -= SHELLS;
        r.rainbow++;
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

    /** Opens several eggs one after another, each with its own luck; null when there are too few shells for all. */
    static List<Drop> open(Roster r, int count, RandomGenerator dice) {
        if (r.shells < SHELLS * count) return null;
        return IntStream.range(0, count).mapToObj(i -> open(r, dice)).toList();
    }

    /** The player's next egg is sure to hold an ultimate companion. */
    static boolean sure(Roster r) {
        return r.rainbow + 1 >= PITY;
    }

    /** A clover works for the player's next egg; it is not spent on one that is sure anyway. */
    static boolean lucky(Roster r) {
        return !sure(r) && r.clover > 0;
    }

    /** Chance of a prize in the player's next egg, in thousandths of a percent. */
    static int chance(Roster r, Prize prize) {
        if (sure(r)) return prize == Prize.ULTIMATE ? 100_000 : 0;
        return prize.chance(lucky(r));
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

    /** Dungeons (from 1) whose bosses give shells in the nightmare, and how many of them. */
    static final int NIGHTMARE_FROM = 41, NIGHTMARE = 3;
    /** The boss rush pays for every second boss, the tower for every fifth floor, the raid once a day. */
    static final int RUSH_EVERY = 2, RUSH = 1, TOWER_EVERY = 5, TOWER = 2, RAID = 5;

    /**
     * Shells for boss number {@code floor} (from 1) of a trial in dungeon {@code level} (from 0). {@code paid} is the
     * highest floor of the tower, or the raid (1), the player was already paid for today.
     */
    static int shells(Challenge mode, int level, int floor, int paid) {
        return switch (mode) {
            case NORMAL -> 0;
            case NIGHTMARE -> level + 1 >= NIGHTMARE_FROM ? NIGHTMARE : 0;
            case RUSH -> floor % RUSH_EVERY == 0 ? RUSH : 0;
            case TOWER -> floor % TOWER_EVERY == 0 && floor > paid ? TOWER : 0;
            case RAID -> paid == 0 ? RAID : 0;
        };
    }

    /** What a trial gives for the rainbow egg, for its card. */
    static List<String> rewards(Challenge mode) {
        return switch (mode) {
            case NORMAL -> List.of();
            case NIGHTMARE -> List.of("Lochy " + NIGHTMARE_FROM + "–50: " + NIGHTMARE + " tęczowe skorupki za bossa");
            case RUSH ->
                List.of(
                        "Co " + RUSH_EVERY + ". boss: " + RUSH + " tęczowa skorupka",
                        "Cała seria pierwszy raz w tygodniu: tęczowa koniczyna");
            case TOWER -> List.of("Co " + TOWER_EVERY + ". piętro: " + TOWER + " tęczowe skorupki (raz dziennie)");
            case RAID -> List.of("Pierwsze zwycięstwo dnia: " + RAID + " tęczowych skorupek");
        };
    }

    /** "7 jajek", "2 jajka", "1 jajko". */
    static String eggs(int count) {
        int ten = count % 10, hundred = count % 100;
        boolean few = ten >= 2 && ten <= 4 && (hundred < 12 || hundred > 14);
        return count + (count == 1 ? " jajko" : few ? " jajka" : " jajek");
    }

    /** What is missing for one egg: "Brakuje Ci 3 skorupek". */
    static String missing(int shells) {
        return missing(shells, 1);
    }

    /** What is missing for several eggs. */
    static String missing(int shells, int eggs) {
        int more = SHELLS * eggs - shells;
        return "Brakuje Ci " + more + (more == 1 ? " skorupki" : " skorupek");
    }

    private UltimateEgg() {}
}
