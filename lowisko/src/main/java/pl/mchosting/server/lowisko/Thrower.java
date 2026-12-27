package pl.mchosting.server.lowisko;

import java.util.Locale;
import java.util.Optional;

/** What {@link Groundbait} is spread with, one bought after another. The name in lower case is saved for the players. */
enum Thrower {
    REKA("Ręka", "Garść i rzut. Tak zaczyna każdy.", 10, 4, 120, 1, 0),
    PROCA("Proca", "Kulka zanęty leci prosto do celu.", 18, 5.5, 150, 1, 700),
    RAKIETA("Rakieta", "Otwiera się sama, gdy uderzy w wodę. Bum i konfetti!", 28, 8, 180, 1, 7_000),
    LODKA("Łódka Zanętowa", "Sama wypływa, sypie zanętę szerokim kołem i wraca.", 36, 14, 420, 2, 45_000);

    final String label;
    final String words;

    /** How far it gets, in blocks. */
    final int reach;

    /** Half as wide as the circle on the water, in blocks. */
    final double radius;

    /** How long the groundbait works. */
    final int seconds;

    /** Portions for one circle. */
    final int portions;

    /** Shells for the step from the one before to this one. */
    final long price;

    Thrower(String label, String words, int reach, double radius, int seconds, int portions, long price) {
        this.label = label;
        this.words = words;
        this.reach = reach;
        this.radius = radius;
        this.seconds = seconds;
        this.portions = portions;
        this.price = price;
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The one that can be bought after this one. */
    Optional<Thrower> next() {
        return ordinal() + 1 < values().length ? Optional.of(values()[ordinal() + 1]) : Optional.empty();
    }
}
