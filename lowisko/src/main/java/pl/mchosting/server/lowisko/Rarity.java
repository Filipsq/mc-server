package pl.mchosting.server.lowisko;

/** How rare a fish is: how often it bites, how hard it fights and the colour it is shown in. */
enum Rarity {
    ZWYKLA("Zwykła", 0xE6EDF3, 5_200, new Fight(0.009, 24, 50, 0.15, 0.40, 1.0)),
    NIEZWYKLA("Niezwykła", 0x6BEB6B, 2_700, new Fight(0.011, 20, 44, 0.18, 0.48, 0.93)),
    RZADKA("Rzadka", 0x5CB8FF, 1_200, null),
    BARDZO_RZADKA("Bardzo rzadka", 0x4BE3D0, 550, null),
    EPICKA("Epicka", 0xC77DFF, 230, null),
    LEGENDARNA("Legendarna", 0xFFC93C, 90, null),
    MITYCZNA("Mityczna", 0xFF5C8A, 24, null),
    /** Older than every island: one kind in the waters of each, and none of them ever has a mutation. */
    PRADAWNA("Pradawna", 0xFF8A3C, 5, null),
    /** One fish in ten thousand, the same in all waters. */
    SEKRETNA("Sekretna", 0xF4F0FF, 1, null);

    /** The chances of all rarities together. */
    static final int ALL = 10_000;

    /**
     * How a fish swims while it is reeled in: it dashes to another place on the bar and rests there.
     *
     * @param speed the part of the bar it can swim in one tick
     * @param restMin fewest ticks it rests
     * @param restMax most ticks it rests
     * @param dashMin the shortest dash, as a part of the bar
     * @param dashMax the longest dash
     * @param gain how fast the player wins compared to the easiest fish
     * @param loss how fast they lose while it is outside of their field, compared to the easiest fish
     * @param leans how much farther it dashes to the end of the bar than back to its beginning, from -1 to 1
     */
    record Fight(
            double speed,
            int restMin,
            int restMax,
            double dashMin,
            double dashMax,
            double gain,
            double loss,
            double leans) {

        Fight(double speed, int restMin, int restMax, double dashMin, double dashMax, double gain) {
            this(speed, restMin, restMax, dashMin, dashMax, gain, 1, 0);
        }
    }

    final String label;
    final int colour;

    /** So many fish of {@link #ALL} are as rare as this, for a player without any {@link Luck}. */
    final int chance;

    /** Null for a fish that is fought in a {@link Tussle} instead. */
    final Fight fight;

    Rarity(String label, int colour, int chance, Fight fight) {
        this.label = label;
        this.colour = colour;
        this.chance = chance;
        this.fight = fight;
    }
}
