package pl.mchosting.server.core;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import pl.mchosting.server.api.ResetPlan;

/**
 * The full reset of the whole server: everybody starts every game from the beginning and keeps what
 * was bought with mcoins. Runs once, while the server starts and before any plugin reads its saves,
 * when somebody left a {@link ResetRequest} in the plugin's folder. How to run it: {@code
 * docs/pelny-reset.md}.
 *
 * <p>Either the whole reset happens or none of it. First it works out every change in memory and
 * stops when anything is unknown or damaged. Then it copies the files it is going to change. When it
 * fails half way, or the server dies, the copy is put back, at the latest at the next start.
 *
 * <p>Works on plain files only, so it is tested without a server.
 */
final class FullReset {

    static final String REQUEST = "reset.txt";
    static final String COPIES = "kopie-resetu";
    /** Holds the name of the copy to put back; there only while files are being replaced. */
    static final String UNFINISHED = "w-toku.txt";
    /**
     * Ends the name of a copy until everything it was made for is done, and for good when that fails.
     * So a copy without it always belongs to a reset or an undo that did happen.
     */
    private static final String NOT_DONE = "_nieudane.zip";

    private static final String BEFORE_RESET = "_przed-resetem.zip";
    private static final String BEFORE_UNDO = "_przed-cofnieciem.zip";
    /** Later there would be more new progress to lose than old progress to bring back. */
    private static final int DAYS_TO_UNDO = 7;

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmmss");
    private static final int DAY = "2027-01-31".length();
    private static final Pattern UUID =
            Pattern.compile("([0-9a-fA-F]{4})[0-9a-fA-F]{4}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}");

    enum Result {
        OK("OK"),
        /** Nothing was touched. */
        REFUSED("ODMOWA"),
        /** Something broke, and everything is back the way it was. */
        FAILED("BŁĄD"),
        /** Something broke and the copy could not be put back: the server must not run like this. */
        BROKEN("STOP");

        private final String word;

        Result(String word) {
            this.word = word;
        }
    }

    /** @param lines what happened, in Polish, without anything that says who the players are */
    record Outcome(Result result, String headline, List<String> lines) {

        /** The line that tools look for in the console. */
        String verdict() {
            return "RESET-WYNIK: " + result.word + ". " + headline;
        }
    }

    /** The reset does not start; the message says why. */
    private static final class Refusal extends Exception {
        private static final long serialVersionUID = 1L;

        private final transient List<String> reasons;
        private final transient List<String> details;

        Refusal(String message) {
            this(message, List.of(), List.of());
        }

        Refusal(String message, List<String> reasons, List<String> details) {
            super(message);
            this.reasons = reasons;
            this.details = details;
        }
    }

    private final ResetPlaces places;
    private final Path folder;
    private final Path copies;
    private final Collection<ResetPlan> plans;
    private final Set<String> plugins;
    private final Set<Path> loadedWorlds;
    private final Clock clock;

    /**
     * @param folder the folder of this plugin, with the request and the copies
     * @param plugins the plugins of ours whose jars are on the server
     * @param loadedWorlds folders of the worlds that are in memory already: what is changed in their
     *     files would be lost at the next save
     */
    FullReset(
            ResetPlaces places,
            Path folder,
            Collection<ResetPlan> plans,
            Set<String> plugins,
            Set<Path> loadedWorlds,
            Clock clock) {
        this.places = places;
        this.folder = folder;
        this.copies = folder.resolve(COPIES);
        this.plans = plans;
        this.plugins = plugins;
        this.loadedWorlds = loadedWorlds;
        this.clock = clock;
    }

    /** Whether there is anything to do at this start. */
    static boolean wanted(Path folder) {
        return Files.exists(folder.resolve(REQUEST))
                || Files.exists(folder.resolve(COPIES).resolve(UNFINISHED));
    }

    /** Does what the request says, and first cleans up after a reset that did not finish. */
    Outcome run() {
        String stamp = STAMP.format(LocalDateTime.now(clock));
        List<String> details = new ArrayList<>();
        Outcome outcome;
        try {
            Path unfinished = copies.resolve(UNFINISHED);
            if (Files.exists(unfinished)) {
                outcome = finish(unfinished);
            } else {
                outcome = carryOut(request(), stamp);
            }
        } catch (Refusal e) {
            details.addAll(e.details);
            outcome = new Outcome(Result.REFUSED, "Nic nie zmieniłem: " + e.getMessage(), e.reasons);
        } catch (Broken e) {
            details.add(e.toString());
            outcome = new Outcome(
                    Result.BROKEN,
                    "Nie udało się przywrócić danych z kopii, zatrzymuję serwer. Przy następnym starcie spróbuję znowu",
                    List.of());
        } catch (IOException | RuntimeException | Error e) {
            // Also when the memory runs out: the server can go on, as nothing has changed.
            details.add(e.toString());
            outcome = new Outcome(
                    Result.FAILED,
                    "Coś się zepsuło (" + e.getClass().getSimpleName() + "), wszystko zostało tak, jak było",
                    List.of());
        }
        List<String> lines = new ArrayList<>(outcome.lines());
        report(stamp, outcome, details).ifPresent(lines::add);
        return new Outcome(
                outcome.result(),
                masked(outcome.headline()),
                lines.stream().map(FullReset::masked).toList());
    }

    /** A UUID is a player, and the console can end up where everybody reads it. */
    private static String masked(String line) {
        return UUID.matcher(line).replaceAll("$1…");
    }

    /** Takes the request away before doing anything, so that it never counts twice. */
    private ResetRequest request() throws IOException, Refusal {
        Path file = folder.resolve(REQUEST);
        byte[] request = Files.readAllBytes(file);
        Files.delete(file);
        try {
            return ResetRequest.read(request);
        } catch (IllegalArgumentException e) {
            throw new Refusal(e.getMessage());
        }
    }

    private Outcome carryOut(ResetRequest request, String stamp) throws IOException, Refusal {
        LocalDate today = LocalDate.now(clock);
        Optional<String> refusal = request.refusal(today);
        if (refusal.isPresent()) {
            throw new Refusal(refusal.get());
        }
        return switch (request.order()) {
            case TRIAL -> trial();
            case RESET -> reset(today, request.byOwner(), copies.resolve(stamp + BEFORE_RESET));
            case UNDO -> undo(today, copies.resolve(stamp + BEFORE_UNDO));
        };
    }

    private Outcome trial() throws IOException, Refusal {
        ResetSurvey survey = checked(false);
        return new Outcome(
                Result.OK,
                "Próba: niczego nie zmieniłem. Tyle plików zmieniłby reset: "
                        + survey.changes().size(),
                survey.summary());
    }

    private Outcome reset(LocalDate today, boolean byOwner, Path copy) throws IOException, Refusal {
        refuseSecond(today);
        ResetSurvey survey = checked(byOwner);
        replace(survey.changes(), copy, () -> {
            ResetSurvey after = ResetSurvey.of(places, plans, plugins, byOwner);
            if (!after.changes().isEmpty() || !after.problems().isEmpty()) {
                throw new IOException("after the reset there is still something to reset: "
                        + after.changes().keySet() + " " + after.problems());
            }
        });
        return new Outcome(
                Result.OK,
                "Pełny reset zrobiony. Zmienione pliki: " + survey.changes().size() + ", kopia: " + copy.getFileName(),
                survey.summary());
    }

    private void refuseSecond(LocalDate today) throws IOException, Refusal {
        Optional<Path> last = lastCopy();
        if (last.isPresent() && isReset(last.get()) && day(last.get()).equals(today)) {
            throw new Refusal("dziś reset już był, a drugi skasowałby to, co gracze zrobili od tamtej pory");
        }
    }

    /** What the reset would do right now, when nothing stands in its way. */
    private ResetSurvey checked(boolean byOwner) throws IOException, Refusal {
        ResetSurvey survey = ResetSurvey.of(places, plans, plugins, byOwner);
        List<String> problems = new ArrayList<>(survey.problems());
        problems.addAll(inMemory(survey.changes()));
        if (!problems.isEmpty()) {
            List<String> lines = new ArrayList<>(problems);
            lines.addAll(survey.summary());
            throw new Refusal("rzeczy do wyjaśnienia: " + problems.size(), lines, survey.details());
        }
        return survey;
    }

    private List<String> inMemory(Map<String, Optional<byte[]>> changes) {
        return changes.keySet().stream()
                .filter(name -> loadedWorlds.stream().anyMatch(places.file(name)::startsWith))
                .map(name -> name + ": ten świat jest już wczytany i nadpisałby zmiany")
                .toList();
    }

    /**
     * Everything the last reset took comes back, and what was made since then goes away, because the
     * two cannot be mixed. Things bought since then are up to the {@link ResetPlan.Undo} of the plans.
     */
    private Outcome undo(LocalDate today, Path copy) throws IOException, Refusal {
        Path last = copyToUndo(today);
        Map<String, Optional<byte[]>> saved = ResetCopy.read(last);
        // Unlike before a reset, a file nobody knows is no reason to stop: it just stays.
        ResetSurvey survey = ResetSurvey.of(places, plans, plugins, true);
        ResetUndo back = ResetUndo.of(places, plans, saved);
        Map<String, Optional<byte[]>> changes = new TreeMap<>(survey.changes());
        changes.putAll(back.changes());
        List<String> problems = inMemory(changes);
        if (!problems.isEmpty()) {
            throw new Refusal("nie da się teraz cofnąć", problems, List.of());
        }
        replace(changes, copy, () -> {});
        List<String> lines = new ArrayList<>(back.notes());
        lines.addAll(survey.problems());
        return new Outcome(
                Result.OK,
                "Reset cofnięty. Przywrócone pliki: " + saved.size() + ", z kopii " + last.getFileName(),
                lines);
    }

    private Path copyToUndo(LocalDate today) throws IOException, Refusal {
        Path last = lastCopy()
                .filter(FullReset::isReset)
                .orElseThrow(() -> new Refusal("nie ma resetu, który można by cofnąć"));
        if (day(last).isBefore(today.minusDays(DAYS_TO_UNDO))) {
            throw new Refusal("reset był " + day(last) + ", czyli ponad " + DAYS_TO_UNDO + " dni temu");
        }
        return last;
    }

    /** What the owner has to know before agreeing in the game; not ok when it would be refused anyway. */
    record Preview(boolean ok, String headline, List<String> lines) {}

    /**
     * Looks while the server runs whether the owner's request would be refused, and what it would do.
     * Reads only. The worlds are in memory now, but not any more when the request is carried out.
     */
    Preview preview(ResetRequest.Order order) {
        LocalDate today = LocalDate.now(clock);
        try {
            if (order == ResetRequest.Order.UNDO) {
                return new Preview(true, "Wróci wszystko sprzed resetu z " + day(copyToUndo(today)), List.of());
            }
            refuseSecond(today);
            ResetSurvey survey = ResetSurvey.of(places, plans, plugins, true);
            if (!survey.problems().isEmpty()) {
                return new Preview(
                        false,
                        "Nie da się teraz zrobić resetu",
                        survey.problems().stream().map(FullReset::masked).toList());
            }
            return new Preview(
                    true,
                    "Pliki do wyczyszczenia: " + survey.changes().size(),
                    survey.losses().stream().map(FullReset::masked).toList());
        } catch (Refusal e) {
            return new Preview(false, "Nie da się teraz: " + e.getMessage(), List.of());
        } catch (IOException | RuntimeException e) {
            return new Preview(
                    false, "Nie udało się sprawdzić zapisów (" + e.getClass().getSimpleName() + ")", List.of());
        }
    }

    /** Leaves the request for the next start of the server. */
    static void ask(Path folder, ResetRequest request) throws IOException {
        ResetPlaces.write(folder.resolve(REQUEST), request.write().getBytes(StandardCharsets.UTF_8));
    }

    @FunctionalInterface
    private interface Check {
        void run() throws IOException;
    }

    /** Neither the change nor the way back worked. The mark stays, so the next start tries again. */
    private static final class Broken extends IOException {
        private static final long serialVersionUID = 1L;

        Broken(Throwable cause) {
            super(cause);
        }
    }

    /** Changes all these files or none. */
    private void replace(Map<String, Optional<byte[]>> after, Path copy, Check check) throws IOException {
        Map<String, Optional<byte[]>> before = new TreeMap<>();
        for (String name : after.keySet()) {
            before.put(name, places.read(name));
        }
        Path notDone = notDone(copy);
        ResetCopy.write(notDone, before);
        Path unfinished = copies.resolve(UNFINISHED);
        try {
            ResetPlaces.write(unfinished, notDone.getFileName().toString().getBytes(StandardCharsets.UTF_8));
            put(after);
            check.run();
            Files.move(notDone, copy, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException | RuntimeException | Error e) {
            try {
                putBack(before);
            } catch (IOException | RuntimeException | Error failed) {
                failed.addSuppressed(e);
                throw new Broken(failed);
            }
            throw e;
        }
        try {
            Files.delete(unfinished);
        } catch (IOException e) {
            // Everything is done. The next start sees that by the name of the copy and tries this again.
        }
    }

    private static Path notDone(Path copy) {
        return copy.resolveSibling(copy.getFileName().toString().replace(".zip", NOT_DONE));
    }

    private void put(Map<String, Optional<byte[]>> files) throws IOException {
        for (Map.Entry<String, Optional<byte[]>> file : files.entrySet()) {
            places.put(file.getKey(), file.getValue());
        }
        for (Map.Entry<String, Optional<byte[]>> file : files.entrySet()) {
            if (!ResetCopy.same(places.read(file.getKey()), file.getValue())) {
                throw new IOException(file.getKey() + " is not on the disk as written");
            }
        }
    }

    /**
     * Writes only what is not as it was: a file that could not be changed cannot be written now
     * either, and does not have to be.
     */
    private void putBack(Map<String, Optional<byte[]>> before) throws IOException {
        Map<String, Optional<byte[]>> changed = new TreeMap<>();
        for (Map.Entry<String, Optional<byte[]>> file : before.entrySet()) {
            // What a write that never finished may have left behind.
            Files.deleteIfExists(ResetPlaces.temporary(places.file(file.getKey())));
            if (!ResetCopy.same(places.read(file.getKey()), file.getValue())) {
                changed.put(file.getKey(), file.getValue());
            }
        }
        put(changed);
        Files.deleteIfExists(copies.resolve(UNFINISHED));
    }

    /** The server died while files were being replaced, or right after. */
    private Outcome finish(Path unfinished) throws Broken {
        try {
            Files.deleteIfExists(folder.resolve(REQUEST));
            Path notDone = copies.resolve(
                    Path.of(Files.readString(unfinished).trim()).getFileName().toString());
            if (Files.exists(notDone)) {
                putBack(ResetCopy.read(notDone));
                return new Outcome(
                        Result.FAILED,
                        "Poprzednim razem serwer przerwał w połowie, więc przywróciłem wszystko z kopii. Wyślij prośbę jeszcze raz",
                        List.of());
            }
            Path done = copies.resolve(notDone.getFileName().toString().replace(NOT_DONE, ".zip"));
            if (!Files.exists(done)) {
                throw new IOException("the copy " + notDone.getFileName() + " is gone");
            }
            Files.delete(unfinished);
            return new Outcome(
                    Result.OK,
                    "Poprzednim razem wszystko się udało, serwer przerwał dopiero na samym końcu. Kopia: "
                            + done.getFileName(),
                    List.of());
        } catch (IOException | RuntimeException e) {
            throw new Broken(e);
        }
    }

    /** The newest copy of something that did happen. Its name starts with the time, so names sort by time. */
    private Optional<Path> lastCopy() throws IOException {
        if (!Files.isDirectory(copies)) {
            return Optional.empty();
        }
        try (Stream<Path> files = Files.list(copies)) {
            return files.filter(file -> isReset(file) || file.toString().endsWith(BEFORE_UNDO))
                    .max(Path::compareTo);
        }
    }

    private static boolean isReset(Path copy) {
        return copy.toString().endsWith(BEFORE_RESET);
    }

    private static LocalDate day(Path copy) {
        return LocalDate.parse(copy.getFileName().toString().substring(0, DAY));
    }

    /**
     * The whole story, with full names of files, stays on the server next to the copy.
     *
     * @return what to say when it cannot be written; the reset itself does not fail over that
     */
    private Optional<String> report(String stamp, Outcome outcome, List<String> details) {
        List<String> lines = new ArrayList<>();
        lines.add(outcome.verdict());
        lines.addAll(outcome.lines());
        lines.addAll(details);
        try {
            ResetPlaces.write(
                    copies.resolve(stamp + "_raport.txt"),
                    (String.join("\n", lines) + "\n").getBytes(StandardCharsets.UTF_8));
            return Optional.empty();
        } catch (IOException e) {
            return Optional.of("Nie udało się zapisać raportu w " + COPIES);
        }
    }
}
