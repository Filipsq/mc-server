package pl.mchosting.server.lowisko;

/** What a page of the album pays, step by step. The mythic fish is only needed for the last step. */
enum PageReward {
    PIETNASCIE(15, 150, 0),
    DZIEWIETNASCIE(19, 300, 0),
    SZCZESCIE(Island.SPECIES - 1, 0, Luck.PAGE),
    KOMPLET(Island.SPECIES, 0, 0);

    /** Species of the island in the album at which it is given. */
    final int species;

    /** Shells in the port; other islands pay more, like for their fish. */
    private final long shells;

    /** Luck for good, see {@link Luck}. */
    final int luck;

    PageReward(int species, long shells, int luck) {
        this.species = species;
        this.shells = shells;
        this.luck = luck;
    }

    long shells(Island island) {
        return shells * island.worth / 100;
    }

    /** The full page gives a title and something to wear: {@link Island#title} and {@link Island#wear}. */
    boolean title() {
        return this == KOMPLET;
    }
}
