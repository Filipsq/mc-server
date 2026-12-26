package pl.mchosting.server.lowisko;

/** How rare a fish is: how often it bites, how hard it fights and the colour it is shown in. */
enum Rarity {
    ZWYKLA("Zwykła", 0xE6EDF3, 550, new Fight(0.009, 24, 50, 0.15, 0.40, 1.0)),
    NIEZWYKLA("Niezwykła", 0x6BEB6B, 270, new Fight(0.011, 20, 44, 0.18, 0.48, 0.93)),
    RZADKA("Rzadka", 0x5CB8FF, 120, new Fight(0.013, 18, 38, 0.20, 0.56, 0.87)),
    EPICKA("Epicka", 0xC77DFF, 48, new Fight(0.015, 16, 32, 0.22, 0.64, 0.82)),
    LEGENDARNA("Legendarna", 0xFFC93C, 10, new Fight(0.017, 14, 28, 0.25, 0.72, 0.77)),
    MITYCZNA("Mityczna", 0xFF5C8A, 2, new Fight(0.019, 12, 24, 0.28, 0.80, 0.73));

    /** The weights of all rarities together. */
    static final int ALL = 1000;

    /**
     * How a fish swims while it is reeled in: it dashes to another place on the bar and rests there.
     *
     * @param speed the part of the bar it can swim in one tick
     * @param restMin fewest ticks it rests
     * @param restMax most ticks it rests
     * @param dashMin the shortest dash, as a part of the bar
     * @param dashMax the longest dash
     * @param gain how fast the player wins compared to the easiest fish
     */
    record Fight(double speed, int restMin, int restMax, double dashMin, double dashMax, double gain) {}

    final String label;
    final int colour;
    final int weight;
    final Fight fight;

    Rarity(String label, int colour, int weight, Fight fight) {
        this.label = label;
        this.colour = colour;
        this.weight = weight;
        this.fight = fight;
    }

    /** The rarity for a roll from 0 to {@link #ALL} - 1. */
    static Rarity of(int roll) {
        int left = roll;
        for (Rarity rarity : values()) {
            left -= rarity.weight;
            if (left < 0) {
                return rarity;
            }
        }
        throw new IllegalArgumentException("roll " + roll);
    }
}
