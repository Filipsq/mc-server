package pl.mchosting.server.lowisko;

/** What a page of the album pays, step by step. The mythic fish is only needed for the last step. */
enum PageReward {
    PIETNASCIE(15, 4, 150, 0),
    DZIEWIETNASCIE(19, 8, 300, 0),
    SZCZESCIE(Island.SPECIES - 1, 11, 0, Luck.PAGE),
    KOMPLET(Island.SPECIES, 12, 0, 0);

    /** Species of the island in the album at which it is given. */
    final int species;

    /** The same for the small page of the guests. */
    private final int guests;

    /** Shells in the port; other islands pay more, like for their fish. */
    private final long shells;

    /** Luck for good, see {@link Luck}. */
    final int luck;

    PageReward(int species, int guests, long shells, int luck) {
        this.species = species;
        this.guests = guests;
        this.shells = shells;
        this.luck = luck;
    }

    /** Species on a page at which it is given. */
    int species(Page page) {
        return page.island == null ? guests : species;
    }

    /** The guests are paid like the fish of the farthest waters the player knows. */
    long shells(Page page, Journal journal) {
        return shells(page.island == null ? journal.farthest() : page.island);
    }

    long shells(Island island) {
        return shells * island.worth / 100;
    }

    /** The full page gives {@link Page#title}. */
    boolean title() {
        return this == KOMPLET;
    }
}
