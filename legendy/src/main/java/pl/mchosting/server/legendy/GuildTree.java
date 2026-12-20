package pl.mchosting.server.legendy;

/**
 * The guild upgrade tree (pure logic). Bit {@code i} of the saved mask ({@code tree.<guild>}) is
 * node {@code i % 7} of branch {@code i / 7}. Inside a branch: the Spark opens both paths, the Knot
 * needs either path, both pillars need the Knot and the Crown needs both pillars. Every bought node
 * (the Crown too) adds the branch bonus; the Crown also adds its special effect.
 */
final class GuildTree {
    static final int BRANCHES = 3, NODES = 7, SIZE = BRANCHES * NODES, CROWN = 6;
    static final int[] COST = {10000, 25000, 25000, 60000, 90000, 90000, 250000};
    /** Parents of each node inside its branch. */
    static final int[][] PARENTS = {{}, {0}, {0}, {1, 2}, {3}, {3}, {4, 5}};
    /** Edges (parent, child) of one branch, in drawing order. */
    static final int[][] EDGES = {{0, 1}, {0, 2}, {1, 3}, {2, 3}, {3, 4}, {3, 5}, {4, 6}, {5, 6}};

    static final String[] TITLES = {"Iskra", "Lewy szlak", "Prawy szlak", "Splot", "Lewy filar", "Prawy filar", "Korona"
    };
    static final String[] BRANCH_NAMES = {"Furia", "Bastion", "Więź"};
    static final String[] CROWN_NAMES = {"Rozpęd", "Aegis", "Rezonans"};
    static final String[] CROWN_EFFECTS = {
        "krytyk daje 10 energii", "perfekcyjny unik daje 12 osłony", "kombinacja odnawia moc broni"
    };
    /** Own name of every node (branch-major), shown with the generic title. */
    static final String[] NAMES = {
        "Iskra gniewu", "Ostrze zwiadowcy", "Topór łowcy", "Splot ostrzy", "Płonący miecz", "Młot wojenny",
                "Korona furii",
        "Iskra osłony", "Hełm strażnika", "Napierśnik", "Tarcza wieży", "Baszta", "Brama twierdzy", "Korona bastionu",
        "Iskra więzi", "Ślad łapy", "Pióro feniksa", "Splot dusz", "Totem przodków", "Kryształ więzi", "Korona więzi"
    };

    enum State {
        /** Bought (green frame, ✓). */
        OWNED,
        /** The Crown bought: branch maxed (special gold). */
        MAXED,
        /** Requirements met and the treasury can pay (gold frame, animated). */
        AVAILABLE,
        /** Requirements met, treasury short (orange, missing amount). */
        SHORT,
        /** Requirements not met (dimmed, lock). */
        LOCKED
    }

    private GuildTree() {}

    static int branch(int index) {
        return index / NODES;
    }

    static int node(int index) {
        return index % NODES;
    }

    static int index(int branch, int node) {
        return branch * NODES + node;
    }

    static long cost(int index) {
        return COST[node(index)];
    }

    static boolean owned(int mask, int index) {
        return index >= 0 && index < SIZE && (mask & (1 << index)) != 0;
    }

    /** Requirements met inside the branch (not bought yet). Same rule as the old {@code Guilds.available}. */
    static boolean available(int mask, int index) {
        if (index < 0 || index >= SIZE || owned(mask, index)) return false;
        int base = branch(index) * NODES;
        int[] parents = PARENTS[node(index)];
        if (parents.length == 0) return true;
        boolean all = node(index) == CROWN;
        for (int parent : parents) {
            boolean has = owned(mask, base + parent);
            if (all && !has) return false;
            if (!all && has) return true;
        }
        return all;
    }

    static State state(int mask, int index, long balance) {
        if (owned(mask, index)) return node(index) == CROWN ? State.MAXED : State.OWNED;
        if (!available(mask, index)) return State.LOCKED;
        return balance >= cost(index) ? State.AVAILABLE : State.SHORT;
    }

    /** Bought nodes of a branch (0..7), the Crown included: the size of the branch bonus. */
    static int rank(int mask, int branch) {
        return Integer.bitCount((mask >> (branch * NODES)) & 127);
    }

    static int bought(int mask) {
        return Integer.bitCount(mask & ((1 << SIZE) - 1));
    }

    /** PG spent on the bought nodes. */
    static long spent(int mask) {
        long sum = 0;
        for (int i = 0; i < SIZE; i++) if (owned(mask, i)) sum += cost(i);
        return sum;
    }

    /** The branch bonus with {@code rank} bought nodes, e.g. "+9% obrażeń broni". */
    static String bonus(int branch, int rank) {
        return switch (branch) {
            case 0 -> "+" + 3 * rank + "% obrażeń broni";
            case 1 -> "+" + 3 * rank + " osłony na start sali";
            default -> "+" + 5 * rank + "% mocy aktywnej pomocnika";
        };
    }

    /** What the node needs, in Polish (empty for the Spark). */
    static String requirement(int node) {
        return switch (node) {
            case 0 -> "";
            case 1, 2 -> "Wymaga: Iskra";
            case 3 -> "Wymaga: Lewy lub Prawy szlak";
            case 4, 5 -> "Wymaga: Splot";
            default -> "Wymaga: Lewy i Prawy filar";
        };
    }

    /** Names of the parents still missing (for the locked state). */
    static String missing(int mask, int index) {
        int base = branch(index) * NODES;
        StringBuilder out = new StringBuilder();
        for (int parent : PARENTS[node(index)])
            if (!owned(mask, base + parent)) {
                if (!out.isEmpty()) out.append(node(index) == CROWN ? " i " : " lub ");
                out.append(TITLES[parent]);
            }
        return out.toString();
    }

    /** Full display name, e.g. "Furia • Splot ostrzy". */
    static String label(int index) {
        return BRANCH_NAMES[branch(index)] + " • " + NAMES[index];
    }

    /** The text the old chronicle used for a purchase, e.g. "Furia / Iskra" (kept for parsing). */
    static String legacyLabel(int index) {
        return BRANCH_NAMES[branch(index)] + " / " + TITLES[node(index)];
    }

    /** Index of a node from its legacy label, or -1. */
    static int fromLegacy(String label) {
        for (int i = 0; i < SIZE; i++) if (legacyLabel(i).equals(label.trim())) return i;
        return -1;
    }

    /** The cheapest node the guild could buy next (available, any balance), or -1 when all is bought. */
    static int suggestion(int mask) {
        int best = -1;
        for (int i = 0; i < SIZE; i++) if (available(mask, i) && (best < 0 || cost(i) < cost(best))) best = i;
        return best;
    }
}
