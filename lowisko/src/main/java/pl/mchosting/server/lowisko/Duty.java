package pl.mchosting.server.lowisko;

import java.util.Locale;

/** What the captain of a {@link Crew} can leave to others. Players read these words. */
enum Duty {
    ZAPRASZAC("Zapraszać ludzi"),
    WYRZUCAC("Wyrzucać ludzi"),
    KUPOWAC("Kupować ulepszenia"),
    FLAGA("Zmieniać flagę");

    final String label;

    Duty(String label) {
        this.label = label;
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
