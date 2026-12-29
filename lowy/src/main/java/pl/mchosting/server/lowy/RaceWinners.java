package pl.mchosting.server.lowy;

import java.math.BigInteger;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * The lines of {@code zwyciezcy.txt}: one finished contest per line, so staff know who
 * gets Minecraft Premium. {@code 2026-12;<uuid>;<nick>;<coins>;<2nd nick>;<3rd nick>}.
 */
final class RaceWinners {

    /** One finished contest: the winner and who came second and third (empty if nobody). */
    record Result(YearMonth season, UUID winnerId, String winner, BigInteger score, String second, String third) {}

    private RaceWinners() {}

    /** The result of the contest of {@code season}, or empty if nobody had any score in it. */
    static Optional<Result> of(List<Ranking.Entry> entries, YearMonth season) {
        List<Ranking.Entry> race = Ranking.race(entries, season);
        if (race.isEmpty()) {
            return Optional.empty();
        }
        Ranking.Entry first = race.getFirst();
        return Optional.of(new Result(
                season,
                first.playerId(),
                first.name(),
                Ranking.raceScore(first, season),
                race.size() > 1 ? race.get(1).name() : "",
                race.size() > 2 ? race.get(2).name() : ""));
    }

    static String encode(Result result) {
        return String.join(
                ";",
                result.season().toString(),
                result.winnerId().toString(),
                clean(result.winner()),
                result.score().toString(),
                clean(result.second()),
                clean(result.third()));
    }

    /** Reads the file's lines; broken lines are skipped. */
    static List<Result> decode(List<String> lines) {
        List<Result> results = new ArrayList<>();
        for (String line : lines) {
            String[] parts = line.split(";", -1);
            if (parts.length < 4) {
                continue;
            }
            try {
                results.add(new Result(
                        YearMonth.parse(parts[0].trim()),
                        UUID.fromString(parts[1].trim()),
                        parts[2].trim(),
                        new BigInteger(parts[3].trim()),
                        parts.length > 4 ? parts[4].trim() : "",
                        parts.length > 5 ? parts[5].trim() : ""));
            } catch (DateTimeParseException | IllegalArgumentException e) {
                // A hand-edited line we cannot read: leave it out.
            }
        }
        return results;
    }

    private static String clean(String nick) {
        return nick.replace(";", "").replace("\n", "");
    }
}
