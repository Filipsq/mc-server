package pl.mchosting.server.lowisko;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** What a boat can do in numbers, always beside what the boat in use can do: so everybody sees what a new one brings. */
final class Specs {

    /**
     * One row of the plate.
     *
     * @param more by how much it differs from the boat in use; empty if it does not
     * @param colour of this difference: green for more, red for less
     */
    record Row(String label, String value, String more, int colour) {}

    private static final String PACE = "Prędkość";

    private Specs() {}

    static List<Row> rows(Journal journal, Boat boat) {
        Boat own = journal.boat;
        int knots = knots(journal, boat);
        double times = pace(journal, boat) / pace(journal, own);
        int fish = journal.hold(boat);
        return List.of(
                times < 2
                        ? row(PACE, knots(knots), (int) Math.round(100 * (times - 1)), "%")
                        : new Row(PACE, knots(knots), String.format(Texts.POLISH, "×%.1f", times), WindowArt.GREEN),
                row("Osoby", String.valueOf(boat.seats), boat.seats - own.seats, ""),
                row("Ładownia", Words.fish(fish), fish - journal.hold(own), ""),
                row("Wyspy", islands(boat) + " z " + Island.values().length, islands(boat) - islands(own), ""));
    }

    private static String knots(int count) {
        return count + " " + Instruments.knots(count);
    }

    private static Row row(String label, String value, int more, String unit) {
        return new Row(
                label,
                value,
                more == 0 ? "" : (more > 0 ? "+" : "–") + Math.abs(more) + unit,
                more > 0 ? WindowArt.GREEN : WindowArt.RED);
    }

    /** Blocks a second with everything this player has fitted, learned and hung on it. */
    private static double pace(Journal journal, Boat boat) {
        return boat.speed * journal.speed(boat) / 100;
    }

    /** The same number that a captain reads above the hotbar on open water. */
    static int knots(Journal journal, Boat boat) {
        return Instruments.speed(pace(journal, boat));
    }

    /** How many islands it gets to. */
    static int islands(Boat boat) {
        return (int) Arrays.stream(Island.values())
                .filter(island -> boat.sails(island.water))
                .count();
    }

    /** The first island that it does not get to, and the boat that does; empty for one that sails everywhere. */
    static Optional<String> farther(Boat boat) {
        return Arrays.stream(Island.values())
                .filter(island -> !boat.sails(island.water))
                .findFirst()
                .map(island -> "Do " + island.of + " dopłynie " + Edge.helps(island.water).label + ".");
    }

    /** What the next level of an upgrade brings to the boat in use, with a number; on the highest one what it does now. */
    static String next(Journal journal, Upgrade upgrade) {
        int level = journal.level(upgrade);
        if (level == upgrade.most()) {
            return now(journal, upgrade);
        }
        int next = level + 1;
        return switch (upgrade) {
            case NAPED -> "Twoja łódka: " + faster(journal) + ".";
            case LADOWNIA -> "Potem: " + upgrade.step(next) + ".";
            case LATARNIA ->
                "Odkryjesz " + squares(Voyage.sight(journal, next)) + " dookoła, nie " + Voyage.sight(journal, level)
                        + ".";
            case ECHOSONDA ->
                next == Instruments.NAMES
                        ? "Usłyszy na " + squares(Instruments.range(next)) + " i powie, jaka to ryba."
                        : "Usłyszy wielką rybę na " + squares(Instruments.range(next)) + ".";
            case WYCIAGARKA -> {
                int might = Might.of(journal);
                yield "Twoja Siła: z " + might + " na " + (might + Upgrade.STRONGER) + ".";
            }
        };
    }

    /** "z 14 na 15 węzłów"; a slow boat needs smaller steps to see the difference: "z 9,7 na 10,5 węzła". */
    private static String faster(Journal journal) {
        Boat boat = journal.boat;
        double now = Instruments.KNOTS * pace(journal, boat);
        double then = Instruments.KNOTS * boat.speed * (journal.speed(boat) + Upgrade.FASTER) / 100;
        return Math.round(now) == Math.round(then)
                ? String.format(Texts.POLISH, "z %.1f na %.1f węzła", now, then)
                : "z " + Math.round(now) + " na " + knots((int) Math.round(then));
    }

    /** What an upgrade does now for the boat in use, also told when it has just been bought. */
    static String now(Journal journal, Upgrade upgrade) {
        int level = journal.level(upgrade);
        return switch (upgrade) {
            case NAPED -> "Twoja łódka płynie " + knots(knots(journal, journal.boat)) + ".";
            case LADOWNIA -> "Twoja łódka mieści " + Words.fish(journal.hold(journal.boat)) + ".";
            case LATARNIA -> "Odkrywasz " + squares(Voyage.sight(journal, level)) + " dookoła.";
            case ECHOSONDA -> "Słyszy wielką rybę na " + squares(Instruments.range(level)) + ".";
            case WYCIAGARKA -> "Twoja Siła: " + Might.of(journal) + ".";
        };
    }

    private static String squares(int count) {
        return count + " " + Words.form(count, "kratkę", "kratki", "kratek");
    }
}
