package pl.mchosting.server.lowisko;

import com.google.gson.JsonObject;

/**
 * What a player has got from others today, in shells and in fish, on top of what they gave for it: nobody skips half of the game
 * because they have a rich friend. A part of the {@link Journal}, see {@link Barter}.
 */
final class Allowance {

    /** Shells for every percent that fish are worth on the farthest island of the player: about half an hour of fishing there. */
    static final int RATE = 50;

    /** Counted like {@link java.time.LocalDate#toEpochDay()}. */
    private long day = -1;

    private long got;

    /** What may come on that day, settled by the first gift: a boat from a friend must not open the way to a bigger one. */
    private long limit = -1;

    static long most(Island farthest) {
        return (long) RATE * farthest.worth;
    }

    /** What may still come today. A clock that is set back gives nothing. */
    long left(long today, Island farthest) {
        return today > day || limit < 0
                ? Math.max(0, most(farthest) - (today > day ? 0 : got))
                : Math.max(0, limit - got);
    }

    /** @param farthest what the player knew before anything changed hands */
    void add(long today, long shells, Island farthest) {
        if (shells <= 0) {
            return;
        }
        if (today > day) {
            day = today;
            got = 0;
            limit = most(farthest);
        }
        got += shells;
    }

    JsonObject write() {
        JsonObject out = new JsonObject();
        out.addProperty("day", day);
        out.addProperty("got", got);
        out.addProperty("limit", limit);
        return out;
    }

    /** Never throws; what cannot be read is counted in {@code in} and left out. */
    static Allowance read(Journal.Parts in) {
        Allowance allowance = new Allowance();
        allowance.day = in.whole("day", -1, Long.MAX_VALUE, -1);
        allowance.got = in.whole("got", 0, Long.MAX_VALUE / 2, 0);
        allowance.limit = in.whole("limit", -1, Long.MAX_VALUE / 2, -1);
        return allowance;
    }
}
