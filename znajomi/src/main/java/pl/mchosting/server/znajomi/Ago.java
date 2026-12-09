package pl.mchosting.server.znajomi;

import java.time.Duration;

/** "5 min temu", "3 godz. temu", "2 dni temu" for the last time a friend was online. */
final class Ago {

    private Ago() {}

    static String format(Duration elapsed) {
        long minutes = Math.max(0, elapsed.toMinutes());
        if (minutes < 1) {
            return "przed chwilą";
        }
        if (minutes < 60) {
            return minutes + " min temu";
        }
        long hours = minutes / 60;
        if (hours < 24) {
            return hours + " godz. temu";
        }
        long days = hours / 24;
        return days == 1 ? "1 dzień temu" : days + " dni temu";
    }
}
