package pl.mchosting.server.lowisko;

import java.util.Locale;

/** What somebody is in their {@link Crew}. Players read these words. */
enum Rank {
    KAPITAN("Kapitan"),
    BOSMAN("Bosman"),
    MARYNARZ("Marynarz");

    final String label;

    Rank(String label) {
        this.label = label;
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
