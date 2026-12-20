package pl.mchosting.server.legendy;

/** How the enemies of one hall are split into waves: the first stands in the room, the rest arrive from the nests. */
final class Surge {
    /** Frames a nest glows before its enemies step out (1.5 s). */
    static final int WARNING = 6;
    /** A wave left alone this long is joined by the next one anyway (15 s). */
    static final int PATIENCE = 60;

    private Surge() {}

    /** Enemy counts per wave: two waves early on, three deeper in, four for an elite hall. */
    static int[] sizes(Chart.Site site, int floor, int players) {
        int extra = (players - 1) * 2;
        if (site == Chart.Site.ELITE) return new int[] {6 + extra, 5 + extra, 6 + extra, 4 + extra};
        return floor <= 1
                ? new int[] {4 + floor + extra, 5 + extra}
                : new int[] {5 + extra, 5 + floor % 2 + extra, 6 + extra};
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

    /** Whether the next wave should start arriving. */
    static boolean due(int alive, int size, int elapsed) {
        return alive <= Math.max(1, size / 4) || elapsed >= PATIENCE;
    }

    /** Which nest the i-th enemy of a wave steps out of: each wave uses three neighbouring nests. */
    static int nest(int wave, int i, int nests) {
        return (wave + i % 3) % nests;
    }
}
