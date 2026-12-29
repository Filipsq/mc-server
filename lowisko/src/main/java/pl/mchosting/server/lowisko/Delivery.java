package pl.mchosting.server.lowisko;

/** How another boat gets to a player who has bought or taken it, and what they read about that: only what is true. */
enum Delivery {
    /** It comes up at the pier beside them. */
    PIER("Wypróbuj ją! Czeka przy pomoście."),
    /** It lies at their own place in the harbour of a settlement. */
    BERTH("Wypróbuj ją! Czeka na Twoim miejscu."),
    /** There is no pier with room for it, so they put it into the water themselves. */
    HAND("Wypróbuj ją! Kliknij nią przy wodzie."),
    /** They still sit in another boat. */
    ABOARD("Wysiądź i kliknij nią przy wodzie.");

    final String words;

    Delivery(String words) {
        this.words = words;
    }

    /**
     * @param aboard they sit in a boat
     * @param settlement they are in a settlement, where every boat has a place of its own
     * @param room there is a place for it now: a berth there, or free water at a pier near them
     */
    static Delivery of(boolean aboard, boolean settlement, boolean room) {
        if (aboard) {
            return ABOARD;
        }
        return !room ? HAND : settlement ? BERTH : PIER;
    }
}
