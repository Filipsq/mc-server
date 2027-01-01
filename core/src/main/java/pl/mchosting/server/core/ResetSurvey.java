package pl.mchosting.server.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import pl.mchosting.server.api.ResetPlan;

/**
 * Goes through everything the plugins save and works out what the full reset would do with it. Reads
 * only, never writes. Anything it does not know or cannot read is a problem, and the reset does not
 * start while there are any.
 */
final class ResetSurvey {

    /** Our plugins and their folders are all called this way. */
    private static final String OURS = "Mchosting";
    /** Where the game keeps the saves of players, in the folder of the main world. */
    static final String PLAYERS = "players/data";

    /** The part of such a save that belongs to plugins. */
    static final String PLAYER_KEYS = "BukkitValues";

    private static final Pattern PLAYER_FILE = Pattern.compile("[0-9a-fA-F-]{36}\\.dat(_old)?");
    private static final String WORLD_FILE = "persistent_data_container.dat";

    /** How many files or keys one rule is about, and what happens to them. */
    private static final class Count {
        int kept;
        int wiped;
        int edited;
        int same;
    }

    private final ResetPlaces places;
    private final Collection<ResetPlan> plans;
    private final Map<String, Optional<byte[]>> changes = new TreeMap<>();
    private final Set<String> problems = new TreeSet<>();
    private final Set<String> details = new TreeSet<>();
    private final Set<String> losses = new TreeSet<>();
    private final Set<String> notes = new TreeSet<>();
    private final Map<String, Count> counts = new LinkedHashMap<>();
    private int players;

    private ResetSurvey(ResetPlaces places, Collection<ResetPlan> plans) {
        this.places = places;
        this.plans = plans;
    }

    /**
     * @param plugins the plugins of ours whose jars are on the server: each has to have a plan
     * @param ownerAgrees whether the owner agreed to the {@link ResetPlan#losses}; otherwise they are problems
     */
    static ResetSurvey of(ResetPlaces places, Collection<ResetPlan> plans, Set<String> plugins, boolean ownerAgrees)
            throws IOException {
        ResetSurvey survey = new ResetSurvey(places, plans);
        survey.plans(plugins);
        for (ResetPlan plan : plans) {
            for (String loss : plan.losses()) {
                (ownerAgrees ? survey.losses : survey.problems).add(plan.plugin() + ": " + loss);
            }
        }
        for (ResetPlan plan : plans) {
            survey.folder(plan);
        }
        survey.strangers();
        survey.players();
        survey.worlds();
        return survey;
    }

    /** New contents by {@link ResetPlaces} name; empty for files that go away. Files that stay are not here. */
    Map<String, Optional<byte[]>> changes() {
        return changes;
    }

    /** Why the reset cannot start, in Polish. */
    List<String> problems() {
        return List.copyOf(problems);
    }

    /** What the owner agreed to lose, in Polish. */
    List<String> losses() {
        return List.copyOf(losses);
    }

    /** More about the problems, for the report on the server only: it can hold what players wrote. */
    List<String> details() {
        return List.copyOf(details);
    }

    /** What it does, in Polish, a line for every rule that found something. */
    List<String> summary() {
        List<String> lines = new ArrayList<>();
        counts.forEach((what, count) -> {
            List<String> parts = new ArrayList<>();
            if (count.wiped > 0) {
                parts.add("kasuję " + count.wiped);
            }
            if (count.edited > 0) {
                parts.add("czyszczę " + count.edited);
            }
            if (count.same > 0) {
                parts.add("nic do czyszczenia " + count.same);
            }
            if (count.kept > 0) {
                parts.add("zostaje " + count.kept);
            }
            lines.add(what + ": " + String.join(", ", parts));
        });
        lines.add("Zapisy graczy w świecie: " + players);
        lines.addAll(notes);
        losses.forEach(loss -> lines.add("Za zgodą Właściciela: " + loss));
        return lines;
    }

    private void plans(Set<String> plugins) {
        Map<String, Long> known =
                plans.stream().collect(Collectors.groupingBy(ResetPlan::plugin, Collectors.counting()));
        known.forEach((plugin, count) -> {
            if (count > 1) {
                problems.add(plugin + ": ma " + count + " plany resetu zamiast jednego");
            }
        });
        for (String plugin : plugins) {
            if (!known.containsKey(plugin)) {
                problems.add(
                        plugin + ": plugin nie powiedział, co skasować (nie wczytał się albo nie ma planu resetu)");
            }
        }
        for (ResetPlan plan : plans) {
            plan.obstacles().forEach(obstacle -> problems.add(plan.plugin() + ": " + obstacle));
        }
    }

    private void folder(ResetPlan plan) throws IOException {
        Path folder = places.plugins().resolve(plan.plugin());
        if (!Files.isDirectory(folder)) {
            return;
        }
        for (Path file : files(folder)) {
            String path = folder.relativize(file).toString().replace('\\', '/');
            Optional<ResetPlan.Files> rule = plan.file(path);
            if (rule.isEmpty()) {
                problems.add(plan.plugin() + "/" + path + ": nieznany plik, plan resetu go nie wymienia");
                continue;
            }
            Count count = count(plan, rule.get().what());
            switch (rule.get().fate()) {
                case KEEP -> count.kept++;
                case WIPE -> {
                    count.wiped++;
                    changes.put(places.name(file), Optional.empty());
                }
                case EDIT -> {
                    byte[] before = Files.readAllBytes(file);
                    edit(plan.plugin() + "/" + path, count, before, rule.get().edit(), Arrays::equals)
                            .ifPresent(after -> changes.put(places.name(file), after));
                }
            }
        }
    }

    /**
     * What an edit makes of {@code before}; empty when nothing changes or when it failed, which is then
     * a problem.
     */
    private <T> Optional<Optional<T>> edit(
            String where, Count count, T before, ResetPlan.Edit<T> edit, BiPredicate<T, T> same) {
        try {
            Optional<T> after = edit.of(before);
            if (after.isEmpty()) {
                count.wiped++;
                return Optional.of(after);
            }
            Optional<T> again = edit.of(after.get());
            if (again.isEmpty() || !same.test(after.get(), again.get())) {
                problems.add(where + ": po czyszczeniu zostaje coś do czyszczenia");
                return Optional.empty();
            }
            if (same.test(before, after.get())) {
                count.same++;
                return Optional.empty();
            }
            count.edited++;
            return Optional.of(after);
        } catch (Exception e) {
            // Whatever a plugin's own code throws at a damaged save: nothing may be reset then.
            unreadable(where, e);
            return Optional.empty();
        }
    }

    /** The message of the exception can hold what the file says, so it only goes into the private report. */
    private void unreadable(String where, Exception e) {
        problems.add(where + ": nie da się odczytać (" + e.getClass().getSimpleName() + ")");
        details.add(where + ": " + e);
    }

    /** Folders of ours without a plan: left over from plugins that are not on the server any more. */
    private void strangers() throws IOException {
        Set<String> known = plans.stream().map(ResetPlan::plugin).collect(Collectors.toSet());
        try (Stream<Path> folders = Files.list(places.plugins())) {
            folders.filter(Files::isDirectory)
                    .map(folder -> folder.getFileName().toString())
                    .filter(name -> name.startsWith(OURS) && !known.contains(name))
                    .forEach(name -> notes.add(name + ": folder bez pluginu, nie ruszam"));
        }
    }

    private void players() throws IOException {
        Path folder = places.level().resolve(PLAYERS);
        if (!Files.isDirectory(folder)) {
            problems.add("nie ma folderu z zapisami graczy (" + PLAYERS + "), gra mogła go przenieść");
            return;
        }
        for (Path file : files(folder)) {
            String name = file.getFileName().toString();
            if (!PLAYER_FILE.matcher(name).matches()) {
                notes.add("Zapisy graczy w świecie: gra nie czyta pliku " + name + ", nie ruszam");
                continue;
            }
            if (name.endsWith(".dat")) {
                players++;
            }
            keys(file, PLAYER_KEYS, ResetPlan::playerKeys, "zapis gracza " + name);
        }
    }

    private void worlds() throws IOException {
        Path folder = places.level().resolve("dimensions");
        if (!Files.isDirectory(folder)) {
            problems.add("nie ma folderu światów (dimensions), gra mogła go przenieść");
            return;
        }
        for (Path file : files(folder)) {
            if (!file.getFileName().toString().equals(WORLD_FILE)) {
                continue;
            }
            String world = folder.relativize(file).getName(1).toString();
            keys(file, "data", ResetPlan::worldKeys, "świat " + world);
        }
    }

    /** Goes through the keys plugins keep in one file of the game. */
    private void keys(Path file, String compound, Function<ResetPlan, List<ResetPlan.Keys>> rules, String where)
            throws IOException {
        NbtFile data;
        Map<String, NbtFile.Tag> values;
        try {
            data = NbtFile.read(Files.readAllBytes(file));
            NbtFile.Tag tag = data.root().get(compound);
            if (tag == null) {
                return;
            }
            values = tag.compound();
        } catch (IOException | IllegalStateException e) {
            unreadable(where, e);
            return;
        }
        boolean changed = false;
        for (String key : List.copyOf(values.keySet())) {
            changed |= key(values, key, rules, where);
        }
        if (changed) {
            changes.put(places.name(file), Optional.of(data.write()));
        }
    }

    private boolean key(
            Map<String, NbtFile.Tag> values,
            String key,
            Function<ResetPlan, List<ResetPlan.Keys>> rules,
            String where) {
        for (ResetPlan plan : plans) {
            for (ResetPlan.Keys rule : rules.apply(plan)) {
                if (!rule.key().matcher(key).matches()) {
                    continue;
                }
                Count count = count(plan, rule.what());
                if (rule.fate() == ResetPlan.Fate.KEEP) {
                    count.kept++;
                    return false;
                }
                if (rule.fate() == ResetPlan.Fate.WIPE) {
                    count.wiped++;
                    values.remove(key);
                    return true;
                }
                if (values.get(key).type() != NbtFile.TEXT) {
                    problems.add(where + ": " + key + " nie jest tekstem");
                    return false;
                }
                Optional<Optional<String>> after =
                        edit(where + ", " + key, count, (String) values.get(key).value(), rule.edit(), String::equals);
                if (after.isEmpty()) {
                    return false;
                }
                after.get().ifPresentOrElse(text -> values.put(key, NbtFile.Tag.text(text)), () -> values.remove(key));
                return true;
            }
        }
        String space = key.substring(0, Math.max(0, key.indexOf(':')));
        if (ours(space)) {
            // Said once, however many players have it.
            problems.add("nieznany klucz " + key + ", żaden plan resetu go nie wymienia");
            details.add(where + ": nieznany klucz " + key);
        } else {
            notes.add("Obcy klucz " + key + " (nie nasz plugin), nie ruszam");
        }
        return false;
    }

    /** Whether one of our plugins writes keys that start this way. */
    private boolean ours(String space) {
        return space.toLowerCase(Locale.ROOT).startsWith(OURS.toLowerCase(Locale.ROOT))
                || plans.stream()
                        .flatMap(plan -> Stream.concat(plan.playerKeys().stream(), plan.worldKeys().stream()))
                        .anyMatch(rule -> rule.space().equals(space));
    }

    private Count count(ResetPlan plan, String what) {
        return counts.computeIfAbsent(plan.plugin() + " • " + what, name -> new Count());
    }

    private static List<Path> files(Path folder) throws IOException {
        try (Stream<Path> all = Files.walk(folder)) {
            return all.filter(Files::isRegularFile).sorted().toList();
        }
    }
}
