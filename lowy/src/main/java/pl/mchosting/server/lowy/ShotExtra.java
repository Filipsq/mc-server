package pl.mchosting.server.lowy;

import java.util.List;
import java.util.Locale;

/**
 * What hunters buy for their shots with mcoins: something more to look at, never a better shot. The attack of a weapon
 * stays whole and free for everybody (Fiq 23.12: "nie chamski paywall"). Bought once, an extra works with every weapon.
 */
enum ShotExtra {
    ISKIERKI("Iskierki", 200, List.of("Krążą wokół broni w Twoich", "rękach. Widzą je wszyscy.")),
    WSTEGA("Wstęga", 100, List.of("Leci za strzałem i owija", "trafione zwierzę.")),
    FINAL("Finał", 150, List.of("Wielki pokaz za zwierzęciem", "na koniec ataku."));

    private final String displayName;
    private final long price;
    private final List<String> description;

    ShotExtra(String displayName, long price, List<String> description) {
        this.displayName = displayName;
        this.price = price;
        this.description = description;
    }

    String displayName() {
        return displayName;
    }

    /** Mcoins it costs unless the crate file says otherwise. */
    long price() {
        return price;
    }

    /** What it does, in short lines. */
    List<String> description() {
        return description;
    }

    /** Key in the crate file: "iskierki". */
    String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
