package pl.mchosting.server.lowisko;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** What a player has done in the races: the best time on every track with its ghost, and the medals that were paid. */
final class RaceLog {

    /** What the first race of a day brings, in percent of {@link Track#prize}: about as much as fishing in the same time. */
    private static final int DAILY = 30;

    /** The slowest time that is kept, in milliseconds. */
    private static final int SLOWEST = 60 * 60 * 1000;

    /** The best race on a track; {@code ghost} is a {@link RaceGhost} as text, or empty if it could not be read. */
    record Best(int time, List<Integer> splits, String ghost) {}

    /**
     * What a finished race brought. Everything in it was given already.
     *
     * @param medal what this time is worth, whether the player had it already or not
     * @param before the best time until now
     * @param fresh the medals the player did not have on this track
     * @param shells for the new medals
     * @param daily for the first race of the day, or 0
     * @param boat the last gold medal, and with it {@link Boat#SCIGACZ}
     */
    record Result(
            Track track,
            int time,
            Optional<RaceMedal> medal,
            Optional<Integer> before,
            List<RaceMedal> fresh,
            long shells,
            long daily,
            boolean boat) {

        boolean record() {
            return before.filter(best -> best <= time).isEmpty();
        }
    }

    private final Map<Track, Best> bests = new EnumMap<>(Track.class);
    private final Map<Track, RaceMedal> medals = new EnumMap<>(Track.class);
    private long day = -1;

    /** Whether the player wants to see their ghost. */
    boolean ghosts = true;

    Optional<Best> best(Track track) {
        return Optional.ofNullable(bests.get(track));
    }

    Optional<RaceMedal> medal(Track track) {
        return Optional.ofNullable(medals.get(track));
    }

    long golds() {
        return medals.values().stream()
                .filter(medal -> medal == RaceMedal.ZLOTO)
                .count();
    }

    /** What the player would get now for a race that is fast enough for a medal: those below it that they lack are paid as well. */
    long due(Track track, RaceMedal medal) {
        long shells = 0;
        for (Optional<RaceMedal> next = RaceMedal.after(medal(track));
                next.isPresent() && next.get().compareTo(medal) <= 0;
                next = RaceMedal.after(next)) {
            shells += next.get().shells(track);
        }
        return shells;
    }

    /** Whether today's first race is still to come; {@code today} as for {@link Bait#refresh}. */
    boolean daily(long today) {
        return today > day;
    }

    static long daily(Track track) {
        return track.prize * DAILY / 100;
    }

    /** A race is over: keeps the time and pays what is due for it. */
    static Result finish(Journal journal, Track track, List<Integer> splits, RaceGhost ghost, long today) {
        RaceLog log = journal.races;
        int time = splits.getLast();
        Optional<Integer> before = log.best(track).map(Best::time);
        if (before.filter(best -> best <= time).isEmpty()) {
            log.bests.put(track, new Best(time, List.copyOf(splits), ghost.write()));
        }
        Optional<RaceMedal> medal = RaceMedal.of(track, time);
        List<RaceMedal> fresh = new ArrayList<>();
        long shells = medal.map(one -> log.due(track, one)).orElse(0L);
        Optional<RaceMedal> next = RaceMedal.after(log.medal(track));
        while (next.isPresent() && medal.isPresent() && next.get().compareTo(medal.get()) <= 0) {
            log.medals.put(track, next.get());
            fresh.add(next.get());
            next = RaceMedal.after(next);
        }
        long daily = log.daily(today) ? daily(track) : 0;
        // The day never goes back, so a clock that is set back gives nothing.
        log.day = Math.max(log.day, today);
        journal.purse = journal.purse.plus(shells + daily);
        boolean boat = log.golds() == Track.values().length && journal.boats.add(Boat.SCIGACZ);
        return new Result(track, time, medal, before, fresh, shells, daily, boat);
    }

    JsonObject write() {
        JsonObject out = new JsonObject();
        for (Track track : Track.values()) {
            JsonObject one = new JsonObject();
            best(track).ifPresent(best -> {
                JsonArray splits = new JsonArray();
                best.splits().forEach(splits::add);
                one.add("splits", splits);
                one.addProperty("ghost", best.ghost());
            });
            medal(track).ifPresent(medal -> one.addProperty("medal", medal.id()));
            if (!one.isEmpty()) {
                out.add(track.id(), one);
            }
        }
        out.addProperty("day", day);
        out.addProperty("ghosts", ghosts);
        return out;
    }

    static RaceLog read(Journal.Parts parts) {
        RaceLog log = new RaceLog();
        for (Track track : Track.values()) {
            if (!parts.in.has(track.id())) {
                continue;
            }
            Journal.Parts one = new Journal.Parts(parts.object(track.id()));
            one.one("medal", RaceMedal.class).ifPresent(medal -> log.medals.put(track, medal));
            splits(one, track).ifPresent(splits -> {
                JsonElement ghost = one.in.get("ghost");
                boolean way = ghost != null
                        && ghost.isJsonPrimitive()
                        && RaceGhost.read(track, ghost.getAsString()).isPresent();
                log.bests.put(track, new Best(splits.getLast(), splits, way ? ghost.getAsString() : ""));
            });
            parts.repaired += one.repaired;
        }
        log.day = parts.whole("day", -1, Long.MAX_VALUE, -1);
        log.ghosts = !parts.in.has("ghosts") || parts.flag("ghosts");
        return log;
    }

    /** The times at the gates. If a track has another number of gates now, the old time on it says nothing any more. */
    private static Optional<List<Integer>> splits(Journal.Parts one, Track track) {
        List<Integer> splits = new ArrayList<>();
        int last = 1;
        for (JsonElement split : one.list("splits")) {
            last = (int) one.number(split, last, SLOWEST, last);
            splits.add(last);
        }
        return splits.size() == track.gates.size() ? Optional.of(List.copyOf(splits)) : Optional.empty();
    }
}
