package pl.mchosting.server.lowisko;

/** How far out a place of the sea is: the farther from the islands, the better the fish. Players read the words. */
enum Reach {
    /** Around an island and in a settlement: only small fish that are worth little. */
    BRZEG("Przy brzegu", "małe ryby", 0, 0),
    MORZE("Otwarte morze", "dobre ryby", 0, 0),
    GLEBIA("Głębina", "wielkie ryby", 20, 30);

    final String label;

    /** What swims there. */
    final String fish;

    /** On top of the luck of the player, in percent. */
    final int luck;

    /** How much likelier heavy fish are, see {@link Fish#of}. */
    final int heft;

    Reach(String label, String fish, int luck, int heft) {
        this.label = label;
        this.fish = fish;
        this.luck = luck;
        this.heft = heft;
    }
}
