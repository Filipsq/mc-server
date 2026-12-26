package pl.mchosting.server.lowisko;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import pl.mchosting.server.api.DailyReward;

/** What players read about an event, as MiniMessage. */
final class Notices {

    private static final DateTimeFormatter CLOCK =
            DateTimeFormatter.ofPattern("H:mm").withZone(DailyReward.NETWORK_ZONE);

    /** How far a float flies at least. */
    private static final int CAST = 8;

    private Notices() {}

    /**
     * Two lines in the chat: what, when and where, and what one gets there.
     *
     * @param when "za 2 minuty"
     * @param x where the player is
     */
    static String call(Almanac.Entry entry, String when, double x, double z) {
        double wayX = entry.spot().x() - x;
        double wayZ = entry.spot().z() - z;
        long far = Math.round(Math.hypot(wayX, wayZ) / 10) * 10;
        String way = Lagoon.here(x)
                ? "Najpierw przepłyń <yellow>przez bramę</yellow> do portu."
                : far <= Almanac.REACH
                        ? "To właśnie tutaj!"
                        : "Płyń <yellow>" + Tide.way(wayX, wayZ) + "</yellow>, to " + far + " kratek stąd.";
        return name(entry.occasion()) + " <white>" + when + "! Miejsce: "
                + entry.spot().where() + ". " + way + "\n<gray>" + entry.occasion().hint;
    }

    /**
     * The event is over.
     *
     * @param next the one that comes after it
     * @param ahead seconds the clock of the events is ahead of the one on the wall
     */
    static String over(Occasion gone, Almanac.Entry next, long ahead) {
        return name(gone) + " <white>to już koniec. O <yellow>"
                + CLOCK.format(Instant.ofEpochSecond(next.begins() - ahead)) + "</yellow> następny event: "
                + next.occasion().label + ".";
    }

    private static String name(Occasion occasion) {
        return String.format("<#%06x>★ <b>%s</b></#%06x>", occasion.colour, occasion.label, occasion.colour);
    }

    /**
     * The bar on top for players who are near.
     *
     * @param away blocks from the player to the middle; told until a float thrown from there takes part
     */
    static String bar(Almanac.Entry entry, long second, int points, double away) {
        String time = entry.on(second)
                ? "jeszcze " + clock(entry.ends() - second)
                : "zaczyna się za " + clock(entry.begins() - second);
        String map = points == 0
                ? ""
                : points < Feast.MAP
                        ? " <gray>•</gray> <yellow>do mapy " + points + "/" + Feast.MAP
                        : " <gray>•</gray> <green>mapa zdobyta";
        return String.format(
                        "<#%06x><b>%s</b></#%06x>",
                        entry.occasion().colour, entry.occasion().label, entry.occasion().colour)
                + " <gray>•</gray> <white>" + time + map
                + (away <= Almanac.REACH + CAST ? "" : " <gray>•</gray> <#8fe9ff>" + Math.round(away) + " kratek stąd");
    }

    /** How full the bar is: it fills until the event begins and then runs out. */
    static float part(Almanac.Entry entry, long second) {
        float part = entry.on(second)
                ? (entry.ends() - second) / (float) Almanac.STAYS
                : 1 - (entry.begins() - second) / (float) Almanac.CALL;
        return Math.clamp(part, 0, 1);
    }

    /** "5:07". */
    private static String clock(long seconds) {
        return seconds / 60 + ":" + "%02d".formatted(seconds % 60);
    }

    /** "2 minuty", "minutę", "40 sekund". */
    static String length(long seconds) {
        long minutes = Math.round(seconds / 60.0);
        if (seconds < 55) {
            return seconds + " " + Words.form(seconds, "sekundę", "sekundy", "sekund");
        }
        return minutes <= 1 ? "minutę" : minutes + " " + Words.form(minutes, "minutę", "minuty", "minut");
    }
}
