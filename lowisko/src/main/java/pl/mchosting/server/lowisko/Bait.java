package pl.mchosting.server.lowisko;

/**
 * Fresh bait is the reason to come back tomorrow: every new day the fisherman puts aside bait for {@link #A_DAY}
 * casts with more luck. It waits for {@link #DAYS} days, so a player who comes every third day gets as much as one
 * who comes daily, and nothing is ever taken away for staying out.
 */
final class Bait {

    /** Casts with fresh bait for one day. */
    static final int A_DAY = 30;

    /** Days for which the bait is put aside. */
    static final int DAYS = 3;

    /** The most casts with fresh bait a player can have. */
    static final int MOST = A_DAY * DAYS;

    private Bait() {}

    /**
     * Call it when a player comes in and when the day changes while they play.
     *
     * @param day the day in Poland, counted like {@link java.time.LocalDate#toEpochDay()}
     * @return the casts that were added
     */
    static int refresh(Journal journal, long day) {
        long days = journal.baitDay < 0 ? 1 : Math.clamp(day - journal.baitDay, 0, DAYS);
        // The day never goes back, so a clock that is set back gives nothing.
        journal.baitDay = Math.max(journal.baitDay, day);
        int before = journal.bait;
        journal.bait = (int) Math.min(MOST, before + days * A_DAY);
        return journal.bait - before;
    }
}
