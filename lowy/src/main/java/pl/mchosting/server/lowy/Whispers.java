package pl.mchosting.server.lowy;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * When the seller of the {@link DarkCorner} calls somebody. He whispers once to whoever comes near, and again only after
 * they were away and a while has passed, so he never nags people who shop at the stalls next to him.
 */
final class Whispers {

    /** What he says: the words over his head and the recording of them. */
    record Line(String words, String sound) {}

    /** From here he calls. */
    static final double NEAR = 9;
    /** From here on they are gone. */
    static final double AWAY = 15;

    static final int QUIET_SECONDS = 60;

    static final List<Line> LINES = List.of(
            new Line("Psst! Ej, ty!\nChodź no tu…", "lowy.paser.1"),
            new Line("Psst! Mam coś\ndla łowcy…", "lowy.paser.2"),
            new Line("Psst! Tylko nikomu\nani słowa…", "lowy.paser.3"));

    /** One hunter: when he called them last, how many times, and whether they went away since. */
    private record Heard(long second, int times, boolean left) {}

    private final Map<UUID, Heard> heard = new HashMap<>();

    /** Called every second for a hunter this far from him; gives what he whispers to them now, if anything. */
    Optional<Line> hear(UUID playerId, double distance, long second) {
        Heard last = heard.get(playerId);
        if (last != null && !last.left()) {
            if (distance > AWAY) {
                heard.put(playerId, new Heard(last.second(), last.times(), true));
            }
            return Optional.empty();
        }
        if (distance > NEAR || last != null && second - last.second() < QUIET_SECONDS) {
            return Optional.empty();
        }
        int times = last == null ? 0 : last.times();
        heard.put(playerId, new Heard(second, times + 1, false));
        return Optional.of(LINES.get(times % LINES.size()));
    }

    void forget(UUID playerId) {
        heard.remove(playerId);
    }
}
