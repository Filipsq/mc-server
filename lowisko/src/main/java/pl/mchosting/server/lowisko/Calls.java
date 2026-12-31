package pl.mchosting.server.lowisko;

/**
 * Which news of the sea a player hears, so that a calm evening stays calm: one call for every visit of {@link Tide Lewiatan}
 * and one for every {@link Almanac event}. More words are only for those who have set out for it or are taking part.
 */
enum Calls {
    /** Words in the chat and the horn over the sea. */
    LOUD,
    /** Only the words, and they wait: the player has a fish on the line or is in a race, see {@link Cheers#news}. */
    WORDS,
    NOTHING;

    /** Whoever is so close to the Abyss, in blocks, is on the way there or fishes beside it. */
    static final int NEAR = 260;

    /** @param away blocks from the player to the middle of the Abyss */
    static Calls lewiatan(Tide.Turn turn, double away, boolean busy) {
        return switch (turn) {
            case CALLS -> words(busy);
            case COMES -> away <= NEAR ? words(busy) : NOTHING;
            case SOON, GOES, NOTHING -> NOTHING;
        };
    }

    /**
     * @param called whether the player was told of this event before it began
     * @param points what they have caught at it
     */
    static Calls event(Herald.Word word, boolean called, int points) {
        return switch (word) {
            case CALLS -> LOUD;
            // The bar on top tells those who are there; the others know already.
            case BEGINS -> called ? NOTHING : LOUD;
            case ENDS -> points > 0 ? WORDS : NOTHING;
            case NOTHING -> NOTHING;
        };
    }

    private static Calls words(boolean busy) {
        return busy ? WORDS : LOUD;
    }
}
