package pl.mchosting.server.core;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import pl.mchosting.server.api.ResetPlan;

/**
 * Works out what every file is after the full reset is undone: as the reset found it, with what was
 * bought with mcoins since then, which only the {@link ResetPlan.Undo} of the plugin can tell. Reads
 * only, never writes.
 */
final class ResetUndo {

    private static final String PLAYER_SAVES = ResetPlaces.LEVEL + ResetSurvey.PLAYERS + "/";

    private final ResetPlaces places;
    private final Collection<ResetPlan> plans;
    private final Map<String, Optional<byte[]>> changes = new TreeMap<>();
    private final List<String> notes = new ArrayList<>();

    private ResetUndo(ResetPlaces places, Collection<ResetPlan> plans) {
        this.places = places;
        this.plans = plans;
    }

    /** @param saved the files of before the reset by {@link ResetPlaces} name */
    static ResetUndo of(ResetPlaces places, Collection<ResetPlan> plans, Map<String, Optional<byte[]>> saved)
            throws IOException {
        ResetUndo undo = new ResetUndo(places, plans);
        for (Map.Entry<String, Optional<byte[]>> file : saved.entrySet()) {
            undo.changes.put(file.getKey(), undo.back(file.getKey(), file.getValue()));
        }
        return undo;
    }

    /** New contents by {@link ResetPlaces} name; empty for files that go away. */
    Map<String, Optional<byte[]>> changes() {
        return changes;
    }

    /** In Polish, whose purchases could not be kept. */
    List<String> notes() {
        return List.copyOf(notes);
    }

    private Optional<byte[]> back(String name, Optional<byte[]> saved) throws IOException {
        Optional<byte[]> now = places.read(name);
        if (saved.isEmpty() || now.isEmpty()) {
            return saved;
        }
        try {
            return Optional.of(
                    name.startsWith(PLAYER_SAVES)
                            ? player(saved.get(), now.get())
                            : plugin(name, saved.get(), now.get()));
        } catch (Exception e) {
            // Whatever a plugin's own code throws at a damaged save. The old one is better than none.
            notes.add(name + ": wraca bez zakupów po resecie, bo nie da się odczytać obecnego ("
                    + e.getClass().getSimpleName() + ")");
            return saved;
        }
    }

    private byte[] plugin(String name, byte[] saved, byte[] now) throws Exception {
        for (ResetPlan plan : plans) {
            String start = ResetPlaces.PLUGINS + plan.plugin() + "/";
            Optional<ResetPlan.Files> rule =
                    name.startsWith(start) ? plan.file(name.substring(start.length())) : Optional.empty();
            if (rule.isPresent() && rule.get().undo() != null) {
                return rule.get().undo().of(saved, now);
            }
        }
        return saved;
    }

    /** The whole save of before the reset, except for the keys that hold something bought. */
    private byte[] player(byte[] saved, byte[] now) throws Exception {
        NbtFile old = NbtFile.read(saved);
        NbtFile.Tag current = NbtFile.read(now).root().get(ResetSurvey.PLAYER_KEYS);
        if (current == null) {
            return saved;
        }
        Map<String, NbtFile.Tag> values = old.root()
                .computeIfAbsent(
                        ResetSurvey.PLAYER_KEYS, key -> new NbtFile.Tag(NbtFile.COMPOUND, new LinkedHashMap<>()))
                .compound();
        boolean changed = false;
        for (Map.Entry<String, NbtFile.Tag> entry : current.compound().entrySet()) {
            String key = entry.getKey();
            Optional<ResetPlan.Keys> rule = rule(key);
            if (rule.isEmpty() || rule.get().undo() == null || entry.getValue().type() != NbtFile.TEXT) {
                continue;
            }
            String text = (String) entry.getValue().value();
            NbtFile.Tag before = values.get(key);
            // Who had nothing before the reset keeps what another reset would leave: what was bought.
            Optional<String> both = before == null
                    ? rule.get().edit().of(text)
                    : Optional.of(rule.get().undo().of((String) before.value(), text));
            if (both.isPresent() && (before == null || !both.get().equals(before.value()))) {
                values.put(key, NbtFile.Tag.text(both.get()));
                changed = true;
            }
        }
        return changed ? old.write() : saved;
    }

    /** The first rule that matches counts, as in the reset. */
    private Optional<ResetPlan.Keys> rule(String key) {
        return plans.stream()
                .flatMap(plan -> plan.playerKeys().stream())
                .filter(rule -> rule.key().matcher(key).matches())
                .findFirst();
    }
}
