package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * The map of one dungeon run: rooms on a grid of floors and lanes, joined by paths that only lead forward. A new map
 * is drawn for every run, so the party picks a different way each time.
 */
final class Chart {
    enum Site {
        FIGHT("Walka", "Potwory nadchodzą falami", "<white>"),
        ELITE("Sala elity", "Trudniej • podwójne kryształy", "<red>"),
        TREASURE("Skarbiec", "Skrzynia kryształów… albo mimik", "<gold>"),
        REST("Ognisko", "Odzyskaj życie albo wzmocnij drużynę, 1 z 3", "<green>"),
        MERCHANT("Kupiec", "Wsparcie za kryształy", "<aqua>"),
        MYSTERY("Niewiadoma", "Może tu być wszystko", "<yellow>"),
        GUARDIAN("Mini-boss", "Strażnik połowy drogi", "<gold>"),
        BOSS("Boss", "Władca tej krainy", "<dark_red>");
        final String label, hint, color;

        Site(String label, String hint, String color) {
            this.label = label;
            this.hint = hint;
            this.color = color;
        }

        /** The colour of the room's portal and of its mark on the map (RGB). */
        int tint() {
            return switch (this) {
                case FIGHT -> 0x8fd0ff;
                case ELITE -> 0xff4a3d;
                case TREASURE -> 0xffc93c;
                case REST -> 0x6be86b;
                case MERCHANT -> 0x3fe0e8;
                case MYSTERY -> 0xb26bff;
                case GUARDIAN -> 0xff8a2b;
                case BOSS -> 0xb0122b;
            };
        }

        boolean combat() {
            return this == FIGHT || this == ELITE || this == GUARDIAN || this == BOSS;
        }
    }

    static final int FLOORS = 8, LANES = 3, MIDDLE = 1;
    static final int GUARDIAN_FLOOR = 3, REST_FLOOR = 6, BOSS_FLOOR = 7;
    /** The floor "before the first one": the entrance hall the party starts in. */
    static final int ENTRANCE = -1;

    private static final int WALKS = 4;
    private static final Set<Site> NO_REPEAT = EnumSet.of(Site.ELITE, Site.TREASURE, Site.REST, Site.MERCHANT);

    private final Site[][] sites = new Site[FLOORS][LANES];
    private final boolean[][][] links = new boolean[FLOORS - 1][LANES][LANES];

    /** Whether this is the short map of the tutorial. */
    final boolean lesson;

    private Chart(boolean lesson) {
        this.lesson = lesson;
    }

    /**
     * The map of the tutorial (Fiq 2026-12-23): one fight, a choice between two quiet rooms and the boss. It uses the
     * floors of an ordinary map and leaves out those between the choice and the boss, so the halls are the same.
     */
    static Chart lesson() {
        Chart chart = new Chart(true);
        int right = LANES - 1;
        chart.sites[0][MIDDLE] = Site.FIGHT;
        chart.sites[1][0] = Site.TREASURE;
        chart.sites[1][right] = Site.REST;
        chart.sites[BOSS_FLOOR][MIDDLE] = Site.BOSS;
        chart.links[0][MIDDLE][0] = chart.links[0][MIDDLE][right] = true;
        chart.links[1][0][MIDDLE] = chart.links[1][right][MIDDLE] = true;
        return chart;
    }

    /** The floor behind the portals of this one. */
    int after(int floor) {
        return lesson && floor == 1 ? BOSS_FLOOR : floor + 1;
    }

    /** How many rooms there are on the way to the boss, with his. */
    int length() {
        return lesson ? 3 : FLOORS;
    }

    /** Which room on the way this floor is, from 1; the entrance is 0. */
    int number(int floor) {
        return lesson && floor == BOSS_FLOOR ? length() : floor + 1;
    }

    /** Draws a map that has at least one elite room and one room that is not a fight to choose. */
    static Chart draw(long seed) {
        Chart chart = null;
        for (int attempt = 0; attempt < 40; attempt++) {
            chart = new Chart(false);
            chart.build(new Random(seed + attempt * 7919L));
            if (chart.count(Site.ELITE) > 0
                    && chart.count(Site.TREASURE) + chart.count(Site.MERCHANT) + chart.count(Site.MYSTERY) > 0
                    && chart.exits(ENTRANCE, MIDDLE).length > 1) break;
        }
        return chart;
    }

    private void build(Random random) {
        walks(random, 0, GUARDIAN_FLOOR - 1);
        walks(random, GUARDIAN_FLOOR + 1, REST_FLOOR);
        sites[GUARDIAN_FLOOR][MIDDLE] = Site.GUARDIAN;
        sites[BOSS_FLOOR][MIDDLE] = Site.BOSS;
        for (int lane = 0; lane < LANES; lane++) {
            if (sites[GUARDIAN_FLOOR - 1][lane] != null) links[GUARDIAN_FLOOR - 1][lane][MIDDLE] = true;
            if (sites[GUARDIAN_FLOOR + 1][lane] != null) links[GUARDIAN_FLOOR][MIDDLE][lane] = true;
            if (sites[REST_FLOOR][lane] != null) links[REST_FLOOR][lane][MIDDLE] = true;
        }
        for (int floor = 0; floor < FLOORS; floor++)
            for (int lane = 0; lane < LANES; lane++)
                if (sites[floor][lane] == Site.FIGHT) sites[floor][lane] = roll(random, floor, lane);
    }

    /** Lays a few wandering paths over the floors; where two of them meet, they share the room. */
    private void walks(Random random, int first, int last) {
        int opening = random.nextInt(LANES);
        for (int walk = 0; walk < WALKS; walk++) {
            // The first two paths start in different lanes, so the first door is always a choice.
            int lane = walk == 0 ? opening : walk == 1 ? (opening + 1 + random.nextInt(LANES - 1)) % LANES : -1;
            if (lane < 0) lane = random.nextInt(LANES);
            sites[first][lane] = Site.FIGHT;
            for (int floor = first; floor < last; floor++) {
                int next = Math.clamp(lane + random.nextInt(3) - 1, 0, LANES - 1);
                // Two paths never cross each other between floors.
                if (next != lane && links[floor][next][lane]) next = lane;
                links[floor][lane][next] = true;
                sites[floor + 1][next] = Site.FIGHT;
                lane = next;
            }
        }
    }

    private Site roll(Random random, int floor, int lane) {
        if (floor == 0) return Site.FIGHT;
        if (floor == REST_FLOOR) return Site.REST;
        Set<Site> avoid = EnumSet.noneOf(Site.class);
        Set<Site> taken = EnumSet.noneOf(Site.class);
        for (int from = 0; from < LANES; from++) {
            if (!links[floor - 1][from][lane]) continue;
            Site parent = sites[floor - 1][from];
            if (NO_REPEAT.contains(parent)) avoid.add(parent);
            // Doors that open from the same room should lead to different things.
            for (int sibling = 0; sibling < lane; sibling++)
                if (links[floor - 1][from][sibling]) taken.add(sites[floor][sibling]);
        }
        if (floor == 1) avoid.add(Site.ELITE);
        if (floor == REST_FLOOR - 1) avoid.add(Site.REST);
        Site pick = Site.FIGHT;
        for (int attempt = 0; attempt < 12; attempt++) {
            int roll = random.nextInt(100);
            pick = roll < 38
                    ? Site.FIGHT
                    : roll < 60
                            ? Site.MYSTERY
                            : roll < 76
                                    ? Site.ELITE
                                    : roll < 86 ? Site.TREASURE : roll < 94 ? Site.MERCHANT : Site.REST;
            if (!avoid.contains(pick) && !taken.contains(pick)) return pick;
        }
        return avoid.contains(pick) ? Site.FIGHT : pick;
    }

    /** What a mystery room turns out to be once the party walks in. */
    static Site reveal(int roll) {
        return roll < 45 ? Site.FIGHT : roll < 70 ? Site.TREASURE : roll < 85 ? Site.MERCHANT : Site.REST;
    }

    Site site(int floor, int lane) {
        return sites[floor][lane];
    }

    /** Whether a path leads from a room of this floor to a room of the one {@link #after} it. */
    boolean linked(int floor, int from, int to) {
        return links[floor][from][to];
    }

    /** Lanes of the rooms on the floor {@link #after} this one that the party may walk to from this room. */
    int[] exits(int floor, int lane) {
        List<Integer> found = new ArrayList<>();
        for (int to = 0; to < LANES; to++)
            if (floor == ENTRANCE ? sites[0][to] != null : floor < FLOORS - 1 && links[floor][lane][to]) found.add(to);
        return found.stream().mapToInt(Integer::intValue).toArray();
    }

    int count(Site site) {
        int count = 0;
        for (Site[] floor : sites) for (Site room : floor) if (room == site) count++;
        return count;
    }
}
