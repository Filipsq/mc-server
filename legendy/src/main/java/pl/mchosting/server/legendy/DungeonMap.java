package pl.mchosting.server.legendy;

/**
 * Pure logic of the painted dungeon map: one page per region with five nodes on fixed slots
 * ({@code TEMPLATES} in legendy_maps.py), the state of every node and the default page
 * and selection.
 */
final class DungeonMap {
    static final int REGIONS = 10, PER_REGION = 5, DUNGEONS = REGIONS * PER_REGION;
    /** Node slots of each page layout; region r uses {@code TEMPLATES[r % 3]}. */
    static final int[][] TEMPLATES = {{28, 12, 31, 14, 34}, {10, 29, 13, 32, 25}, {28, 11, 31, 14, 34}};

    enum Node {
        /** Completed at least once (can be played again). */
        DONE,
        /** The next dungeon to beat: open, first clear gives the reward. */
        NEXT,
        /** Open for the player, but the duo partner has not unlocked it yet. */
        BLOCKED,
        /** Not unlocked yet. */
        LOCKED
    }

    private DungeonMap() {}

    static int[] slots(int region) {
        return TEMPLATES[Math.floorMod(region, TEMPLATES.length)];
    }

    /** The slot of {@code dungeon} on its own page. */
    static int slotOf(int dungeon) {
        return slots(dungeon / PER_REGION)[dungeon % PER_REGION];
    }

    /**
     * The slots that belong to {@code dungeon}: its own, the building over it and the name under it; the last one of a
     * region has its boss too, who stands on the right.
     */
    static int[] area(int dungeon) {
        int slot = slotOf(dungeon);
        return boss(dungeon)
                ? new int[] {slot, slot - 9, slot + 9, slot + 1, slot - 8}
                : new int[] {slot, slot - 9, slot + 9};
    }

    /** True for the last dungeon of a region (the Cytadela with the region's boss). */
    static boolean boss(int dungeon) {
        return dungeon % PER_REGION == PER_REGION - 1;
    }

    /**
     * State of {@code dungeon} for a player with {@code unlocked} (Roster.unlocked: highest open
     * dungeon) and {@code completed} dungeons; {@code partner} is the duo partner's unlocked value or
     * -1 when playing alone.
     */
    static Node state(int dungeon, int unlocked, int completed, int partner) {
        Node own = dungeon < completed ? Node.DONE : dungeon <= unlocked ? Node.NEXT : Node.LOCKED;
        if (own != Node.LOCKED && partner >= 0 && dungeon > partner) return Node.BLOCKED;
        return own;
    }

    /** True when the group may start {@code dungeon}. */
    static boolean startable(int dungeon, int unlocked, int partner) {
        return dungeon >= 0 && dungeon < DUNGEONS && dungeon <= unlocked && (partner < 0 || dungeon <= partner);
    }

    /** The page that shows the player's next goal. */
    static int defaultPage(int unlocked) {
        return Math.clamp(unlocked, 0, DUNGEONS - 1) / PER_REGION;
    }

    /** The node selected when page {@code region} opens: the next goal, else the page's last open one, else -1. */
    static int defaultSelection(int region, int unlocked) {
        int first = region * PER_REGION, last = first + PER_REGION - 1;
        if (unlocked < first) return -1;
        return Math.min(unlocked, last);
    }

    /** The page after a click on previous ({@code -1}) or next ({@code +1}), kept within the map. */
    static int turn(int region, int step) {
        return Math.clamp(region + step, 0, REGIONS - 1);
    }

    /** Dungeon {@code dungeon} (0-based) unlocks these two eggs on its first clear (0-based ids), or none after the last. */
    static int[] eggsUnlockedBy(int dungeon) {
        int next = dungeon + 1;
        return next >= DUNGEONS ? new int[0] : new int[] {next * 2, next * 2 + 1};
    }
}
