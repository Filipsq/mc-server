package pl.mchosting.server.lowisko;

import java.util.Locale;

/** How hard the fights are. In the trial everyone picks their own, to find out which one is fun. */
enum FightLevel {
    LATWY("łatwy", 0.38, 0.85, 0.7),
    SREDNI("średni", 0.32, 1, 1),
    TRUDNY("trudny", 0.29, 1.08, 1.2);

    final String label;

    /** The width of the player's field, as a part of the bar. */
    final double field;

    /** How many times faster the fish swims. */
    final double speed;

    /** How many times more is lost while the fish is outside. */
    final double loss;

    FightLevel(String label, double field, double speed, double loss) {
        this.label = label;
        this.field = field;
        this.speed = speed;
        this.loss = loss;
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
