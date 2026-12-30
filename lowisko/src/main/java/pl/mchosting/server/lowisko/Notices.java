package pl.mchosting.server.lowisko;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import pl.mchosting.server.api.DailyReward;

/** What players read about an event, as MiniMessage. */
final class Notices {

    static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("H:mm").withZone(DailyReward.NETWORK_ZONE);

    /** How far a float flies at least. */
    private static final int CAST = 8;

    /** Whose float falls so near to the line around an event wanted to hit it. */
    private static final int MISSED = 20;

    private Notices() {}

    /**
     * What, when and where. It never takes more than two lines of the chat: the third one lies on the bar of a fight. What one gets
     * there is told to whoever casts there, see {@link #cast}.
     *
     * @param when "za 2 minuty"
     * @param x where the player is
     */
    static String call(Almanac.Entry entry, String when, double x, double z) {
        double wayX = entry.spot().x() - x;
        double wayZ = entry.spot().z() - z;
        long far = Math.round(Math.hypot(wayX, wayZ) / 10) * 10;
        String news = name(entry.occasion()) + " <white>" + when;
        String near = "koło " + entry.spot().near().of;
        if (Lagoon.here(x)) {
            return news + " " + near + "! Najpierw płyń <yellow>przez bramę</yellow>.";
        }
        return far <= Almanac.REACH
                ? news + ", i to właśnie tutaj!"
                : news + "! Płyń <yellow>" + Tide.way(wayX, wayZ) + "</yellow>, " + far + " kratek stąd, " + near + ".";
    }

    /**
     * The same for Lewiatan, also in two lines.
     *
     * @param when "za 3 minuty"
     * @param x how far it is to the east, and z to the south
     * @param might how strong the player is, see {@link Might}
     */
    static String lewiatan(String when, double x, double z, int might) {
        int needs = Giant.LEWIATAN.needs;
        return "<#5fe0c8>★ <b>Lewiatan</b> <white>" + when + "! Płyń <yellow>" + Tide.way(x, z) + "</yellow>, to "
                + (int) Math.hypot(x, z) / 10 * 10 + " kratek stąd. Ma siłę <yellow>" + needs + "</yellow>, a Ty "
                + Might.odds(needs, might).coloured(might) + ".";
    }

    /** When an event begins, or that it is on. */
    static String when(Almanac.Entry entry, long second) {
        return entry.on(second)
                ? "trwa jeszcze " + length(entry.ends() - second)
                : "za " + length(Math.max(1, entry.begins() - second));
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
                + " <gray>•</gray> <white>" + time + map + place(entry.occasion(), away);
    }

    /** How far it is, or where to cast; the stars show that themselves. */
    private static String place(Occasion occasion, double away) {
        if (away > Almanac.REACH + CAST) {
            return " <gray>•</gray> <#8fe9ff>" + blocks(away) + " stąd";
        }
        return occasion.floats() ? " <gray>•</gray> <#8fe9ff>zarzuć w krąg boi" : "";
    }

    private static String blocks(double away) {
        long far = Math.max(1, Math.round(away));
        return far + " " + Words.form(far, "kratka", "kratki", "kratek");
    }

    /**
     * What an angler reads whose float has just fallen into the water near an event, or nothing far away from it.
     *
     * @param away blocks from the float to the middle
     */
    static Optional<String> cast(Occasion occasion, double away) {
        String name = String.format("<#%06x>%s</#%06x>", occasion.colour, occasion.label, occasion.colour);
        if (away <= Almanac.REACH) {
            return Optional.of(name + "<white>: " + occasion.hint);
        }
        return away <= Almanac.REACH + MISSED && occasion.floats()
                ? Optional.of(
                        name + " <white>sięga tylko do boi. Spławik jest " + blocks(away - Almanac.REACH) + " za nimi.")
                : Optional.empty();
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
