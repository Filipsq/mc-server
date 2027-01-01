package pl.mchosting.server.api;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;
import java.util.TreeMap;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/**
 * What the full reset does with everything one plugin saves: which files stay, which go away and
 * which are rewritten. Every plugin registers its plan in Bukkit's services manager in {@code
 * onLoad}, and {@code MchostingCore} carries all of them out before any plugin reads its files.
 *
 * <p>The plan has to name everything the plugin saves. The reset refuses to start when it finds a
 * file or a key no rule knows, so a new kind of save can neither survive it nor get lost in it
 * unnoticed. The first rule that matches counts.
 *
 * <p>What was bought with mcoins stays (see {@code docs/pelny-reset.md}).
 */
public final class ResetPlan {

    /**
     * New contents of something that is saved; empty takes it away. It must give the same result when
     * it is given its own result, and throw when it cannot read what it gets: then nothing is reset.
     */
    @FunctionalInterface
    public interface Edit<T> {
        Optional<T> of(T old) throws Exception;
    }

    /**
     * What comes back when the reset is undone, made of what it took and what is there now: the old
     * progress, with everything that was bought with mcoins since.
     */
    @FunctionalInterface
    public interface Undo<T> {
        T of(T saved, T now) throws Exception;
    }

    /** What happens to the things a rule is about. */
    public enum Fate {
        KEEP,
        WIPE,
        EDIT
    }

    /**
     * A rule for files in the plugin's folder.
     *
     * @param path matches the path in the plugin's folder, with {@code /} between folders
     * @param what the files in Polish, for the report
     * @param edit only for {@link Fate#EDIT}, otherwise null
     * @param undo null when undoing brings the saved file back as it was
     */
    public record Files(Pattern path, String what, Fate fate, Edit<byte[]> edit, Undo<byte[]> undo) {}

    /**
     * A rule for keys in the {@code PersistentDataContainer} of players or worlds.
     *
     * @param space the part of the key before the colon, which tells whose it is
     * @param key matches the whole key, {@code space:name}
     * @param edit only for {@link Fate#EDIT}, which works on texts, otherwise null
     * @param undo null when undoing brings the saved text back as it was
     */
    public record Keys(String space, Pattern key, String what, Fate fate, Edit<String> edit, Undo<String> undo) {}

    private final String plugin;
    private final List<Files> files = new ArrayList<>();
    private final List<Keys> playerKeys = new ArrayList<>();
    private final List<Keys> worldKeys = new ArrayList<>();
    private final List<Supplier<Optional<String>>> obstacles = new ArrayList<>();
    private final List<Supplier<Optional<String>>> losses = new ArrayList<>();

    /** @param plugin the plugin's name, which is also the name of its folder */
    public ResetPlan(String plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
    }

    /** These files stay as they are. In {@code path}, {@code *} is a part of a name and {@code **} anything. */
    public ResetPlan keepFiles(String path, String what) {
        files.add(new Files(pattern(path), what, Fate.KEEP, null, null));
        return this;
    }

    public ResetPlan wipeFiles(String path, String what) {
        files.add(new Files(pattern(path), what, Fate.WIPE, null, null));
        return this;
    }

    public ResetPlan editFiles(String path, String what, Edit<byte[]> edit) {
        files.add(new Files(pattern(path), what, Fate.EDIT, Objects.requireNonNull(edit, "edit"), null));
        return this;
    }

    /** Like {@link #editFiles(String, String, Edit)}, for files that must not simply come back when it is undone. */
    public ResetPlan editFiles(String path, String what, Edit<byte[]> edit, Undo<byte[]> undo) {
        files.add(new Files(
                pattern(path),
                what,
                Fate.EDIT,
                Objects.requireNonNull(edit, "edit"),
                Objects.requireNonNull(undo, "undo")));
        return this;
    }

    /** These keys saved on players stay. In {@code key}, {@code *} is anything. */
    public ResetPlan keepOnPlayers(String key, String what) {
        playerKeys.add(keys(key, what, Fate.KEEP, null, null));
        return this;
    }

    public ResetPlan wipeOnPlayers(String key, String what) {
        playerKeys.add(keys(key, what, Fate.WIPE, null, null));
        return this;
    }

    public ResetPlan editOnPlayers(String key, String what, Edit<String> edit) {
        playerKeys.add(keys(key, what, Fate.EDIT, Objects.requireNonNull(edit, "edit"), null));
        return this;
    }

    /** Like {@link #editOnPlayers(String, String, Edit)}, for keys that hold things bought with mcoins. */
    public ResetPlan editOnPlayers(String key, String what, Edit<String> edit, Undo<String> undo) {
        playerKeys.add(
                keys(key, what, Fate.EDIT, Objects.requireNonNull(edit, "edit"), Objects.requireNonNull(undo, "undo")));
        return this;
    }

    public ResetPlan keepOnWorlds(String key, String what) {
        worldKeys.add(keys(key, what, Fate.KEEP, null, null));
        return this;
    }

    public ResetPlan wipeOnWorlds(String key, String what) {
        worldKeys.add(keys(key, what, Fate.WIPE, null, null));
        return this;
    }

    /** Something that has to be true before the reset may start: gives the Polish reason why it may not yet. */
    public ResetPlan unless(Supplier<Optional<String>> obstacle) {
        obstacles.add(Objects.requireNonNull(obstacle, "obstacle"));
        return this;
    }

    /**
     * Like {@link #unless}, for something that is only lost and not broken: the owner may say in the
     * game that it does not matter, and then the reset goes on.
     */
    public ResetPlan unlessOwnerAgrees(Supplier<Optional<String>> loss) {
        losses.add(Objects.requireNonNull(loss, "loss"));
        return this;
    }

    public String plugin() {
        return plugin;
    }

    public List<Files> files() {
        return List.copyOf(files);
    }

    public List<Keys> playerKeys() {
        return List.copyOf(playerKeys);
    }

    public List<Keys> worldKeys() {
        return List.copyOf(worldKeys);
    }

    /** Why the reset may not start yet, in Polish; empty when nothing is in the way. */
    public List<String> obstacles() {
        return obstacles.stream().map(Supplier::get).flatMap(Optional::stream).toList();
    }

    /** What only the owner may decide to lose, in Polish; empty when there is nothing like that now. */
    public List<String> losses() {
        return losses.stream().map(Supplier::get).flatMap(Optional::stream).toList();
    }

    /** The rule for a file, or empty when the plan does not know it. */
    public Optional<Files> file(String path) {
        return files.stream()
                .filter(rule -> rule.path().matcher(path).matches())
                .findFirst();
    }

    /**
     * An edit of a {@code key=value} file in UTF-8, as {@link Properties} writes it. The edit gets all
     * the keys and gives those the file has afterwards; empty takes the file away.
     */
    public static Edit<byte[]> properties(Edit<Map<String, String>> edit) {
        return old -> {
            Map<String, String> before = readProperties(old);
            Optional<Map<String, String>> after = edit.of(Map.copyOf(before));
            if (after.isEmpty()) {
                return Optional.empty();
            }
            return Optional.of(after.get().equals(before) ? old : writeProperties(after.get()));
        };
    }

    /** An undo of such a file, given the keys of both. */
    public static Undo<byte[]> undoProperties(Undo<Map<String, String>> undo) {
        return (saved, now) -> writeProperties(undo.of(readProperties(saved), readProperties(now)));
    }

    /** @throws IOException when it is not UTF-8 */
    public static Map<String, String> readProperties(byte[] file) throws IOException {
        Properties properties = new Properties();
        // Unlike an InputStreamReader made with the charset, this one refuses broken bytes, as the plugins do.
        try (Reader reader =
                new InputStreamReader(new ByteArrayInputStream(file), StandardCharsets.UTF_8.newDecoder())) {
            properties.load(reader);
        }
        Map<String, String> values = new TreeMap<>();
        for (String key : properties.stringPropertyNames()) {
            values.put(key, properties.getProperty(key));
        }
        return values;
    }

    /** The same text for the same values: in the order of the keys and without the date. */
    public static byte[] writeProperties(Map<String, String> values) throws IOException {
        StringBuilder text = new StringBuilder();
        for (Map.Entry<String, String> entry : new TreeMap<>(values).entrySet()) {
            Properties one = new Properties();
            one.setProperty(entry.getKey(), entry.getValue());
            StringWriter line = new StringWriter();
            one.store(line, null);
            // The first line is a comment with the date.
            line.toString()
                    .lines()
                    .filter(written -> !written.startsWith("#"))
                    .forEach(written -> text.append(written).append('\n'));
        }
        return text.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static Keys keys(String key, String what, Fate fate, Edit<String> edit, Undo<String> undo) {
        int colon = key.indexOf(':');
        if (colon < 1 || key.substring(0, colon).contains("*")) {
            throw new IllegalArgumentException("a key needs its namespace: " + key);
        }
        return new Keys(key.substring(0, colon), pattern(key), what, fate, edit, undo);
    }

    private static Pattern pattern(String text) {
        StringBuilder regex = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) != '*') {
                regex.append(Pattern.quote(text.substring(i, i + 1)));
            } else if (text.startsWith("**", i)) {
                regex.append(".*");
                i++;
            } else {
                regex.append("[^/]*");
            }
        }
        return Pattern.compile(regex.toString(), Pattern.DOTALL);
    }
}
