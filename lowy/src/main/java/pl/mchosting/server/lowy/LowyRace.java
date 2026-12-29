package pl.mchosting.server.lowy;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.logging.Level;
import java.util.stream.Collectors;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.java.JavaPlugin;
import pl.mchosting.server.api.PrizeRace;
import pl.mchosting.server.api.RankService;

/**
 * The contest for Minecraft Premium (Fiq 15.12.2026), read from the saves once a minute; when it runs
 * and what counts is in {@link RaceCalendar}. When a contest is over, its result goes to {@code
 * zwyciezcy.txt} and to the console, so staff can hand out the prize. Main thread only.
 */
final class LowyRace implements PrizeRace {

    static final String FILE = "zwyciezcy.txt";

    /** Ranks that can give themselves test coins with {@code /lowyadmin monety}. */
    private static final Set<String> TESTER_RANKS = Set.of("wlasciciel", "admin", "architekt");

    private static final long RETRY_TICKS = 60 * 20L;

    private final JavaPlugin plugin;
    private final Path file;
    private final Clock clock;
    private final TreeMap<YearMonth, RaceWinners.Result> results = new TreeMap<>();
    /** Results are only written after the file was read, so a contest is never written twice. */
    private boolean loaded;

    private YearMonth season;
    private List<Ranking.Entry> standings = List.of();

    LowyRace(JavaPlugin plugin, Clock clock) {
        this.plugin = plugin;
        this.file = plugin.getDataPath().resolve(FILE);
        this.clock = clock;
        this.season = RaceCalendar.season(clock);
    }

    /** Reads the earlier results in the background. */
    void load() {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            List<String> lines;
            try {
                lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            } catch (NoSuchFileException e) {
                lines = List.of();
            } catch (IOException e) {
                plugin.getLogger().log(Level.WARNING, "Could not read " + FILE, e);
                return;
            }
            List<RaceWinners.Result> read = RaceWinners.decode(lines);
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                for (RaceWinners.Result result : read) {
                    if (RaceCalendar.isOver(result.season(), RaceCalendar.today(clock))) {
                        results.put(result.season(), result);
                    } else {
                        // Older versions of the game end the December contest on 1 January.
                        plugin.getLogger()
                                .warning(FILE + ": konkurs " + result.season() + " jeszcze trwa, pomijam: "
                                        + RaceWinners.encode(result));
                    }
                }
                loaded = true;
            });
        });
    }

    /** New numbers from the saves (see {@link HuntGame#onRanking}). */
    void update(List<Ranking.Entry> entries) {
        season = RaceCalendar.season(clock);
        standings = RaceCalendar.isContest(season) ? Ranking.race(racers(entries, season), season) : List.of();
        YearMonth finished = season.minusMonths(1);
        if (loaded && !results.containsKey(finished) && RaceCalendar.resultIsDue(finished, RaceCalendar.today(clock))) {
            RaceWinners.of(racers(entries, finished), finished).ifPresent(this::finish);
        }
    }

    /**
     * Who can win. The balance also holds test coins, so when it counts, staff who can give them to
     * themselves are left out.
     */
    private List<Ranking.Entry> racers(List<Ranking.Entry> entries, YearMonth contest) {
        if (!RaceCalendar.countsBalance(contest)) {
            return entries;
        }
        Set<UUID> operators = plugin.getServer().getOperators().stream()
                .map(OfflinePlayer::getUniqueId)
                .collect(Collectors.toSet());
        RankService ranks = plugin.getServer().getServicesManager().load(RankService.class);
        return entries.stream()
                .filter(entry -> !operators.contains(entry.playerId()))
                .filter(entry -> ranks == null
                        || !TESTER_RANKS.contains(ranks.rank(entry.playerId()).id()))
                .toList();
    }

    private void finish(RaceWinners.Result result) {
        results.put(result.season(), result);
        String line = RaceWinners.encode(result);
        plugin.getLogger()
                .info("Konkurs o Minecraft Premium " + result.season() + ": wygrał " + result.winner() + " ("
                        + result.winnerId() + "), " + Money.format(result.score()) + " monet. Drugi: "
                        + result.second() + ", trzeci: " + result.third() + ". Zapisane w " + FILE + ".");
        plugin.getServer()
                .broadcast(Text.text(
                        "<gold><b>Konkurs o Minecraft Premium</b></gold> <gray>zakończony! Wygrywa</gray>"
                                + " <yellow><b><nick></b></yellow><gray>. Gratulacje!"
                                + (RaceCalendar.isContest(season) ? " Nowy konkurs właśnie się zaczął." : ""),
                        Placeholder.unparsed("nick", result.winner())));
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> append(line));
    }

    /** Off the main thread. Tries until it works: the balances behind the result will not come back. */
    private void append(String line) {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(
                    file,
                    line + System.lineSeparator(),
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save the race result, trying again soon: " + line, e);
            plugin.getServer().getScheduler().runTaskLaterAsynchronously(plugin, () -> append(line), RETRY_TICKS);
        }
    }

    @Override
    public String game() {
        return "Łowcy Okazów";
    }

    @Override
    public String prize() {
        return "Minecraft Premium";
    }

    @Override
    public String rule() {
        return RaceCalendar.countsBalance(season)
                ? "Liczą się monety, które masz na koniec konkursu."
                : "Liczą się monety zarobione w tym miesiącu.";
    }

    @Override
    public Optional<LocalDate> lastDay() {
        return RaceCalendar.isContest(season) ? Optional.of(RaceCalendar.lastDay(season)) : Optional.empty();
    }

    @Override
    public List<Standing> top(int places) {
        List<Standing> top = new ArrayList<>();
        for (int i = 0; i < Math.min(places, standings.size()); i++) {
            top.add(standing(i));
        }
        return top;
    }

    @Override
    public Optional<Standing> standing(UUID playerId) {
        for (int i = 0; i < standings.size(); i++) {
            if (standings.get(i).playerId().equals(playerId)) {
                return Optional.of(standing(i));
            }
        }
        return Optional.empty();
    }

    @Override
    public String format(BigInteger score) {
        return Money.format(score) + " ⛁";
    }

    @Override
    public Optional<Winner> lastWinner() {
        return Optional.ofNullable(results.lastEntry())
                .map(last -> last.getValue())
                .map(result -> new Winner(
                        RaceCalendar.lastDay(result.season()),
                        new Standing(1, result.winnerId(), result.winner(), result.score())));
    }

    private Standing standing(int index) {
        Ranking.Entry entry = standings.get(index);
        return new Standing(index + 1, entry.playerId(), entry.name(), Ranking.raceScore(entry, season));
    }
}
