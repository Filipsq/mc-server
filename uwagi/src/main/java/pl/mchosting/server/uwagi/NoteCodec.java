package pl.mchosting.server.uwagi;

import java.time.DateTimeException;
import java.time.Instant;
import java.util.Optional;

/** A note as one line of a day's file: time, kind, nick, place and text with tabs between them. */
final class NoteCodec {

    private static final int FIELDS = 5;

    private NoteCodec() {}

    static String encode(Note note) {
        // No field has a tab or a line break: Note takes them out.
        return String.join(
                "\t",
                Long.toString(note.at().toEpochMilli()),
                note.kind().name(),
                note.nick(),
                note.place(),
                note.text());
    }

    /** Empty for a line cut in half by a crash: the rest of the file still counts. */
    static Optional<Note> decode(String line) {
        String[] fields = line.split("\t", -1);
        if (fields.length != FIELDS) {
            return Optional.empty();
        }
        try {
            return Optional.of(new Note(
                    Instant.ofEpochMilli(Long.parseLong(fields[0])),
                    Kind.valueOf(fields[1]),
                    fields[2],
                    fields[3],
                    fields[4]));
        } catch (IllegalArgumentException | DateTimeException e) {
            return Optional.empty();
        }
    }
}
