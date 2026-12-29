package pl.mchosting.server.lowisko;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * What a player has given to every {@link Crew} they were ever of, as their {@link Journal} keeps it. Who is of which crew only
 * the files of the crews say. But shells go from one file into another, and two files are never written in the same moment: so
 * both keep the sum of everything that was ever given, and what one of them has missed is put right when the player comes
 * back, see {@link Roster#settle}. A sum is kept even after somebody has left, because the crew may not be written yet.
 */
final class Dues {

    /** So many points of a player count twice every day. */
    static final int DOUBLED = 100;

    /**
     * Everything the player has given to one crew.
     *
     * @param founding what they have paid to found it
     * @param known the crew was on the disk once: if it is not there any more, it has ended
     */
    record Sum(long given, long founding, boolean known) {

        static final Sum NOTHING = new Sum(0, 0, false);
    }

    private final Map<UUID, Sum> sums = new LinkedHashMap<>();

    private long day = -1;

    /** The points of this day that have counted twice. */
    private int doubled;

    /** When the dinghy is ready again, in seconds since 1970; see {@link Perk#SZALUPA}. */
    long dinghy;

    Map<UUID, Sum> sums() {
        return Map.copyOf(sums);
    }

    Sum sum(UUID crew) {
        return sums.getOrDefault(crew, Sum.NOTHING);
    }

    void founds(UUID crew, long price) {
        sums.put(crew, new Sum(0, price, false));
    }

    void gives(UUID crew, long shells) {
        Sum before = sum(crew);
        sums.put(crew, new Sum(before.given + shells, before.founding, before.known));
    }

    /** The crew is on the disk, and it knows how much it was. */
    void agrees(UUID crew, long given, boolean known) {
        Sum before = sum(crew);
        sums.put(crew, new Sum(given, before.founding, before.known || known));
    }

    /** There is no such crew any more. */
    void forget(UUID crew) {
        sums.remove(crew);
    }

    /** What a crew gets for a catch: the first points of a day count twice. */
    int earns(int points, long today) {
        if (day != today) {
            day = today;
            doubled = 0;
        }
        int twice = Math.clamp(DOUBLED - doubled, 0, points);
        doubled += twice;
        return points + twice;
    }

    JsonObject write() {
        JsonObject out = new JsonObject();
        JsonObject all = new JsonObject();
        sums.forEach((crew, sum) -> {
            JsonObject one = new JsonObject();
            one.addProperty("given", sum.given);
            one.addProperty("founding", sum.founding);
            one.addProperty("known", sum.known);
            all.add(crew.toString(), one);
        });
        out.add("crews", all);
        out.addProperty("day", day);
        out.addProperty("doubled", doubled);
        out.addProperty("dinghy", dinghy);
        return out;
    }

    /** Never throws; what cannot be read is counted in {@code in} and starts anew. */
    static Dues read(Journal.Parts in) {
        Dues dues = new Dues();
        for (Map.Entry<String, JsonElement> entry : in.object("crews").entrySet()) {
            Optional<UUID> crew = Journal.Parts.parse(entry.getKey());
            if (crew.isEmpty() || !entry.getValue().isJsonObject()) {
                in.repaired++;
                continue;
            }
            Journal.Parts one = new Journal.Parts(entry.getValue().getAsJsonObject());
            Sum sum = new Sum(
                    one.whole("given", 0, Purse.MOST, 0), one.whole("founding", 0, Purse.MOST, 0), one.flag("known"));
            in.repaired += one.repaired;
            dues.sums.put(crew.get(), sum);
        }
        dues.day = in.whole("day", -1, Long.MAX_VALUE, -1);
        dues.doubled = (int) in.whole("doubled", 0, DOUBLED, 0);
        dues.dinghy = in.whole("dinghy", 0, Long.MAX_VALUE, 0);
        return dues;
    }
}
