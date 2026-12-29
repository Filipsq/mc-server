package pl.mchosting.server.uwagi;

import java.time.Instant;
import java.util.Objects;

/**
 * One thing a player said.
 *
 * @param nick who said it
 * @param place the game the player was in, for an idea also the spot in the world
 * @param text what they said, already through {@link Cleaner}
 */
record Note(Instant at, Kind kind, String nick, String place, String text) {

    Note {
        Objects.requireNonNull(at, "at");
        Objects.requireNonNull(kind, "kind");
        nick = Cleaner.oneLine(nick);
        place = Cleaner.oneLine(place);
        text = Cleaner.oneLine(text);
    }
}
