package pl.mchosting.server.legendy;

final class Atlas {
    static final String[] REGIONS = {
        "Zielona Dolina",
        "Złote Wydmy",
        "Kraina Lodu",
        "Koralowa Rafa",
        "Grzybowy Las",
        "Kuźnia Magmy",
        "Bambusowy Gaj",
        "Kryształowe Groty",
        "Wyspy Burz",
        "Astralne Ruiny"
    };
    static final String[] RULES = {
        "Pierwsze trafienie bronią w każdej fali zadaje podwójne obrażenia.",
        "Co trzecie trafienie bronią leczy drużynę o 4 ❤.",
        "Trafienie po zmianie broni daje 50% premii.",
        "Zwycięstwo daje 50% więcej kryształów za bossa.",
        "Boss wchodzi w drugą fazę przy 70% zdrowia."
    };
    static final String[] ROOMS = {"Brama", "Krypta", "Labirynt", "Skarbiec", "Cytadela"};
    static final String[] SIGILS = {"Echa", "Mgły", "Tajemnic", "Run", "Zaćmienia"};

    static String dungeon(int level) {
        return (level + 1) + " • " + ROOMS[level % 5] + " • " + REGIONS[level / 5];
    }

    /** Eggs of a region: one for every dungeon in it. */
    static final int PER_REGION = SIGILS.length;
    /** Eggs in all: egg {@code id} opens with dungeon {@code id} (from 0), the first one is open from the start. */
    static final int EGGS = REGIONS.length * PER_REGION;
    /** Companions in an egg; the last one of {@link #pool} is its star. */
    static final int RESULTS = 7;

    static String egg(int id) {
        return (id + 1) + " • Jajo " + SIGILS[id % PER_REGION] + " • " + REGIONS[id / PER_REGION];
    }

    /**
     * The number of the egg's model and colours in the resource pack. It still has the hundred eggs of 2026-12, two for
     * every dungeon; each egg of today looks like the second, richer one of its pair.
     */
    static int look(int id) {
        return 2 * id + 1;
    }

    /** About seven eggs of the newest dungeon for one run through it, in every region. */
    static int cost(int id) {
        return 50 + id * 30;
    }

    /** Crystals for a player who has all companions of an egg, once per egg: ten more of it. */
    static int prize(int id) {
        return 10 * cost(id);
    }

    /** The places in a region's group of fifteen that hatch from one egg only: epic, two legendary, mythic, secret. */
    private static final int[] STARS = {10, 11, 12, 13, 14};

    private static final int[][] POOLS = new int[EGGS][];

    static {
        for (int id = 0; id < EGGS; id++) {
            int local = id % PER_REGION, region = (id / PER_REGION + 1) * Roster.GROUP;
            // Two common ones, two uncommon ones, a rare, an epic one and the star.
            int[] slots = {
                local % 3, (local + 1) % 3, 3 + local % 3, 3 + (local + 1) % 3, 6 + local % 3, 9, STARS[local]
            };
            for (int i = 0; i < slots.length; i++) slots[i] += region;
            // One of the fifteen classic companions takes a place that another egg of the region has as well.
            int classic = id % Roster.GROUP;
            slots[Roster.rank(classic) == 1 ? 3 : 1] = classic;
            POOLS[id] = java.util.stream.IntStream.of(slots)
                    .boxed()
                    .sorted(java.util.Comparator.<Integer>comparingInt(Roster::rank)
                            .thenComparing(hero -> hero == region + STARS[local]))
                    .mapToInt(Integer::intValue)
                    .toArray();
        }
    }

    /** The companions of an egg, the commonest first and its star last. */
    static int[] pool(int id) {
        return POOLS[id].clone();
    }

    /** The companion that no other egg holds. */
    static int star(int id) {
        return POOLS[id][RESULTS - 1];
    }

    /** Rolls of an egg, so many that luck also counts for the rarest result. */
    static final int ROLLS = 100 * 100_000;

    /**
     * How many of the {@link #ROLLS} give each result of {@link #pool}. The chance belongs to a rank and grows from egg to
     * egg; companions of the same rank share it, and the common ones get what is left.
     */
    static int[] weights(int id) {
        int[] ranks = {
            0,
            3_000_000,
            1_000_000 + id * 20_000,
            300_000 + id * 10_000,
            90_000 + id * 2_000,
            10_000 + id * 400,
            100 + id * 20
        };
        int[] pool = POOLS[id], weights = new int[pool.length], same = new int[ranks.length];
        for (int hero : pool) same[Roster.rank(hero)]++;
        int left = ROLLS;
        for (int i = 0; i < pool.length; i++) {
            int rank = Roster.rank(pool[i]);
            left -= weights[i] = ranks[rank] / same[rank];
        }
        for (int i = 0; i < same[0]; i++) weights[i] = left / same[0];
        weights[0] += left % same[0];
        return weights;
    }

    /** From this rank on (epic) luck makes a companion likelier. */
    static final int LUCKY = 3;

    /**
     * {@link #weights} for a player with {@code luck}: it is added to the chances of the epic companions and all rarer
     * ones (.5 is half as much again) and taken from the common ones.
     */
    static int[] odds(int id, double luck) {
        int[] odds = weights(id);
        int taken = 0, common = 0;
        for (int i = 0; i < odds.length; i++) {
            int rank = Roster.rank(POOLS[id][i]);
            if (rank == 0) common++;
            if (rank < LUCKY) continue;
            int more = (int) Math.round(odds[i] * luck);
            odds[i] += more;
            taken += more;
        }
        for (int i = 0; i < common; i++) odds[i] -= taken / common;
        odds[0] -= taken % common;
        return odds;
    }

    static int pick(int egg, int roll, double luck) {
        int[] odds = odds(egg, luck);
        for (int i = 0; i < odds.length - 1; i++) if ((roll -= odds[i]) < 0) return i;
        return odds.length - 1;
    }

    private Atlas() {}
}
