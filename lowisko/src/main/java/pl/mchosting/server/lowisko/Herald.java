package pl.mchosting.server.lowisko;

/**
 * Knows what one player has been told about the events. It looks at what is true now and not for a certain second, so
 * nothing is missed when the server stands still for a while, nothing is said twice, and who comes in the middle of an
 * event hears of it too.
 */
final class Herald {

    enum Word {
        /** The event is announced. */
        CALLS,
        /** It is on. */
        BEGINS,
        ENDS,
        NOTHING
    }

    private Almanac.Entry entry;

    /** It has been told and is not over yet. */
    private boolean hears;

    private boolean began;

    /** What the last word was about. */
    Almanac.Entry entry() {
        return entry;
    }

    /**
     * What to say now; ask it again and again.
     *
     * @param next what the {@link Almanac} names for this second
     */
    Word turn(Almanac.Entry next, long second) {
        if (hears && !entry.equals(next)) {
            hears = false;
            return Word.ENDS;
        }
        if (!hears) {
            if (!next.told(second)) {
                return Word.NOTHING;
            }
            hears = true;
            entry = next;
            began = next.on(second);
            return began ? Word.BEGINS : Word.CALLS;
        }
        if (!began && next.on(second)) {
            began = true;
            return Word.BEGINS;
        }
        return Word.NOTHING;
    }
}
