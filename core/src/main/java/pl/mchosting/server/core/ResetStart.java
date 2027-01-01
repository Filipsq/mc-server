package pl.mchosting.server.core;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;
import pl.mchosting.server.api.ResetPlan;

/** Gives {@link FullReset} what it needs to know about the running server and shows what it did. */
final class ResetStart {

    /** The day of the reset is a day in Poland, wherever the server stands. */
    private static final ZoneId WARSAW = ZoneId.of("Europe/Warsaw");
    /**
     * {@code -Dmchosting.reset.dzis=2027-01-31} makes a server believe it is that day. Only for trial
     * servers, where the whole reset is rehearsed before its day comes.
     */
    private static final String PRETENDED_DAY = "mchosting.reset.dzis";

    private static final String OUR_CODE = "pl.mchosting.";
    /** Long enough for the server to have said that it is ready, which is where the console is read from. */
    private static final long REPEAT_TICKS = 60;
    /** The panel gives only the last 200 lines of the console, and all of this has to be among them. */
    private static final int MOST_LINES = 100;

    /** Only touched on the main thread. */
    private static FullReset.Outcome last;

    private ResetStart() {}

    /**
     * Resets the server when somebody asked for it. Call it before anything reads what plugins save:
     * the core plugin is enabled first, when no player and none of the plugins' own worlds is loaded.
     *
     * <p>Reads and writes on the main thread on purpose: nothing may go on until it is done.
     *
     * @return false when the server must not run on what is on the disk now; it is already stopping
     */
    static boolean run(JavaPlugin plugin) {
        Path folder = plugin.getDataPath();
        if (!FullReset.wanted(folder)) {
            return true;
        }
        plugin.getLogger().warning("[Reset] Zaczynam, start serwera chwilę poczeka");
        FullReset.Outcome outcome = reset(plugin).get().run();
        last = outcome;
        plugin.getLogger().warning("[Reset] " + outcome.headline());
        if (outcome.result() == FullReset.Result.BROKEN) {
            show(plugin, outcome);
            plugin.getServer().shutdown();
            return false;
        }
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> show(plugin, outcome), REPEAT_TICKS);
        return true;
    }

    /** What this start of the server did, when somebody had asked for something. */
    static Optional<FullReset.Outcome> last() {
        return Optional.ofNullable(last);
    }

    /** Asks the server on the main thread; the disk is only read by what comes back, on any thread. */
    static Supplier<FullReset> reset(JavaPlugin plugin) {
        Path folder = plugin.getDataPath();
        Path plugins =
                plugin.getServer().getPluginsFolder().toPath().toAbsolutePath().normalize();
        ResetPlaces places = new ResetPlaces(
                plugins, plugin.getServer().getLevelDirectory().toAbsolutePath().normalize());
        List<ResetPlan> plans = plugin.getServer().getServicesManager().getRegistrations(ResetPlan.class).stream()
                .map(RegisteredServiceProvider::getProvider)
                .toList();
        Set<Path> loaded = plugin.getServer().getWorlds().stream()
                .map(World::getWorldPath)
                .map(path -> path.toAbsolutePath().normalize())
                .collect(Collectors.toSet());
        return () ->
                new FullReset(places, folder.toAbsolutePath().normalize(), plans, ourPlugins(plugins), loaded, clock());
    }

    private static void show(JavaPlugin plugin, FullReset.Outcome outcome) {
        List<String> lines = outcome.lines();
        for (String line : lines.subList(0, Math.min(lines.size(), MOST_LINES))) {
            plugin.getLogger().warning("[Reset] " + line);
        }
        if (lines.size() > MOST_LINES) {
            plugin.getLogger()
                    .warning("[Reset] i jeszcze " + (lines.size() - MOST_LINES) + ", wszystko jest w raporcie w "
                            + FullReset.COPIES);
        }
        plugin.getLogger().warning("[Reset] " + outcome.verdict());
    }

    /**
     * The names of our plugins whose jars are in the folder, also of those that failed to load: a
     * plugin that is missing today would find its old saves the next time it works.
     */
    private static Set<String> ourPlugins(Path plugins) {
        Set<String> names = new TreeSet<>();
        try (Stream<Path> files = Files.list(plugins)) {
            files.filter(file -> file.toString().endsWith(".jar")).forEach(jar -> {
                try {
                    ourPlugin(jar).ifPresent(names::add);
                } catch (IOException e) {
                    // A name without a plan stops the reset and says why.
                    names.add(jar.getFileName() + " (uszkodzony)");
                }
            });
        } catch (IOException | UncheckedIOException e) {
            names.add("Folder pluginów (nie da się odczytać)");
        }
        return names;
    }

    private static Optional<String> ourPlugin(Path jar) throws IOException {
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            ZipEntry about = zip.getEntry("paper-plugin.yml");
            if (about == null) {
                return Optional.empty();
            }
            try (Reader reader = new InputStreamReader(zip.getInputStream(about), StandardCharsets.UTF_8)) {
                YamlConfiguration description = YamlConfiguration.loadConfiguration(reader);
                return description.getString("main", "").startsWith(OUR_CODE)
                        ? Optional.of(
                                description.getString("name", jar.getFileName().toString()))
                        : Optional.empty();
            }
        }
    }

    static Clock clock() {
        Clock real = Clock.system(WARSAW);
        String pretended = System.getProperty(PRETENDED_DAY);
        if (pretended == null) {
            return real;
        }
        return Clock.offset(
                real,
                Duration.between(
                        LocalDate.now(real).atTime(LocalTime.MIN),
                        LocalDate.parse(pretended).atTime(LocalTime.MIN)));
    }
}
