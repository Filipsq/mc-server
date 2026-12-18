package pl.mchosting.server.lowy;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Clock;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import java.util.logging.Level;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.plugin.java.JavaPlugin;
import pl.mchosting.server.api.PrizeRace;

/**
 * The monthly race for Minecraft Premium (Fiq 15.12.2026): coins earned in Łowcy in a month, read
 * from the saves once a minute. When a month is over, its result goes to {@code zwyciezcy.txt}
 * and to the console, so staff can hand out the prize. Main thread only.
 */
final class LowyRace implements PrizeRace {

    static final String FILE = "zwyciezcy.txt";

    private final JavaPlugin plugin;
    private final Path file;
    private final Clock clock;
    private final TreeMap<YearMonth, RaceWinners.Result> results = new TreeMap<>();
    /** Results are only written after the file was read, so a month is never written twice. */
    private boolean loaded;

    private YearMonth month;
    private List<Ranking.Entry> standings = List.of();

    LowyRace(JavaPlugin plugin, Clock clock) {
        this.plugin = plugin;
        this.file = plugin.getDataPath().resolve(FILE);
        this.clock = clock;
        this.month = RaceScore.currentMonth(clock);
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
                read.forEach(result -> results.put(result.month(), result));
                loaded = true;
            });
        });
    }

    /** New numbers from the saves (see {@link HuntGame#onRanking}). */
    void update(List<Ranking.Entry> entries) {
        month = RaceScore.currentMonth(clock);
        standings = Ranking.race(entries, month);
        YearMonth finished = month.minusMonths(1);
        if (loaded && !results.containsKey(finished)) {
            RaceWinners.of(entries, finished).ifPresent(this::finish);
        }
    }

    private void finish(RaceWinners.Result result) {
        results.put(result.month(), result);
        String line = RaceWinners.encode(result);
        plugin.getLogger()
                .info("Wyścig o Minecraft Premium " + result.month() + ": wygrał " + result.winner() + " ("
                        + result.winnerId() + "), " + Money.format(result.earned()) + " monet. Drugi: "
                        + result.second() + ", trzeci: " + result.third() + ". Zapisane w " + FILE + ".");
        plugin.getServer()
                .broadcast(Text.text(
                        "<gold><b>Wyścig o Minecraft Premium</b></gold> <gray>zakończony! Wygrywa</gray>"
                                + " <yellow><b><nick></b></yellow><gray>. Gratulacje! Nowy wyścig właśnie się zaczął.",
                        Placeholder.unparsed("nick", result.winner())));
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                Files.createDirectories(file.getParent());
                Files.writeString(
                        file,
                        line + System.lineSeparator(),
                        StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE,
                        StandardOpenOption.APPEND);
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not save the race result: " + line, e);
            }
        });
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
    public String scoreName() {
        return "zarobione monety";
    }

    @Override
    public YearMonth season() {
        return month;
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
                        result.month(), new Standing(1, result.winnerId(), result.winner(), result.earned())));
    }

    private Standing standing(int index) {
        Ranking.Entry entry = standings.get(index);
        return new Standing(
                index + 1, entry.playerId(), entry.name(), entry.race().earnedIn(month));
    }
}
