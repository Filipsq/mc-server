package pl.mchosting.server.legendy;

import java.util.function.IntUnaryOperator;

/** The player's numbers shown on the statistics screen, computed from saved data only. */
record LegendStats(
        int completed,
        int records,
        int owned,
        int eclipse,
        int gems,
        int weapons,
        int weaponsTotal,
        int tower,
        long guildPoints) {

    /**
     * {@code time} gives the stored best time (frames) of a dungeon or 0, like {@code Plaza.get(m,
     * "time_" + level)}.
     */
    static LegendStats of(
            Roster roster,
            int completed,
            IntUnaryOperator time,
            int weapons,
            int weaponsTotal,
            int tower,
            long points) {
        int records = 0;
        for (int level = 0; level < DungeonMap.DUNGEONS; level++) if (time.applyAsInt(level) > 0) records++;
        int owned = 0, eclipse = 0;
        for (int id = 0; id < Roster.NAMES.length; id++) {
            if (roster.xp[id] <= 0) continue;
            owned++;
            if (roster.stars[id] >= Roster.MAX_STARS) eclipse++;
        }
        return new LegendStats(completed, records, owned, eclipse, roster.gems, weapons, weaponsTotal, tower, points);
    }
}
