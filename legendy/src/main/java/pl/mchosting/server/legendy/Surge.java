package pl.mchosting.server.legendy;

/** How the enemies of one hall are split into waves: the first stands in the room, the rest arrive from the nests. */
final class Surge {
    /** Frames a nest glows before its enemies step out (1.5 s). */
    static final int WARNING = 6;
    /** A wave left alone this long is joined by the next one anyway (15 s). */
    static final int PATIENCE = 60;

    private Surge() {}

    /**
     * Enemy counts per wave: three waves early on, four deeper in, five for an elite hall (Fiq 2026-12-21: "jest ich
     * bardzo mało, mogłoby być znacznie więcej"; a hall had 9 to 21 enemies, now 22 to 41).
     */
    static int[] sizes(Chart.Site site, int floor, int players) {
        int extra = (players - 1) * 3;
        if (site == Chart.Site.ELITE) return new int[] {9 + extra, 8 + extra, 9 + extra, 8 + extra, 7 + extra};
        return floor <= 1
                ? new int[] {7 + floor + extra, 8 + extra, 7 + extra}
                : new int[] {8 + extra, 9 + floor % 2 + extra, 9 + extra, 8 + extra};
    }

    /** Enemies a hall had alone before the crowds: the hall's whole health is still measured by them. */
    private static int few(Chart.Site site, int floor) {
        return site == Chart.Site.ELITE ? 21 : floor <= 1 ? 9 + floor : 16 + floor % 2;
    }

    /** Enemy kinds (0-9) of every wave; they differ between waves, floors and dungeons. */
    static int[][] roles(int level, Chart.Site site, int floor, int players) {
        int[] sizes = sizes(site, floor, players);
        int[][] roles = new int[sizes.length][];
        for (int wave = 0; wave < sizes.length; wave++) {
            roles[wave] = new int[sizes[wave]];
            for (int i = 0; i < sizes[wave]; i++) roles[wave][i] = Route.role(level, floor * 3 + wave + 1, i);
        }
        return roles;
    }

    /** The two small waves of the tutorial: enemies that come close, and among the second ones a single archer. */
    static int[][] lesson() {
        return new int[][] {{9, 9, 3, 9}, {9, 3, 9, 9, 1}};
    }

    /** The wave number a hall on this floor is as strong as in the old ten-room dungeons. */
    static int strength(int floor) {
        return switch (floor) {
            case 0 -> 1;
            case 1 -> 2;
            case 2 -> 4;
            case 4 -> 5;
            default -> 7;
        };
    }

    /** Health of one ordinary enemy, from the health a whole old room of that strength had. */
    static int health(int budget, boolean elite) {
        int health = Math.max(8, budget * 3 / 14);
        return elite ? health + health / 4 : health;
    }

    /**
     * Health of one enemy of a hall: the hall's enemies together have as much as the fewer, tougher ones had, so a
     * hall takes as long as before but there is far more to cut down.
     */
    static int health(int budget, Chart.Site site, int floor) {
        int crowd = 0;
        for (int size : sizes(site, floor, 1)) crowd += size;
        return Math.max(6, health(budget, site == Chart.Site.ELITE) * few(site, floor) / crowd);
    }

    /** Whether the next wave should start arriving. */
    static boolean due(int alive, int size, int elapsed) {
        return alive <= Math.max(1, size / 4) || elapsed >= PATIENCE;
    }

    /** Which nest the i-th enemy of a wave steps out of: each wave uses three neighbouring nests. */
    static int nest(int wave, int i, int nests) {
        return (wave + i % 3) % nests;
    }
}
