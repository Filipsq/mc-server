package pl.mchosting.server.lowy;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * The {@link HunterClass}es a hunter has bought and the one they wear. They change it for free, once a day: otherwise
 * everybody would earn as one class and pay as another, and have both bonuses at once. A rebirth takes nothing here.
 */
final class HunterClasses {

    enum Change {
        DONE,
        /** They wear this one already. */
        WORN,
        /** They changed the class today. */
        TOMORROW,
        /** Not bought yet. */
        MISSING
    }

    private final Map<HunterClass, Integer> levels = new EnumMap<>(HunterClass.class);
    private HunterClass worn;
    /** The day of the last change, null when the next one is free. */
    private LocalDate changed;

    /** Level of a class, 0 when it is not bought. */
    int level(HunterClass kind) {
        return levels.getOrDefault(kind, 0);
    }

    Optional<HunterClass> worn() {
        return Optional.ofNullable(worn);
    }

    /** The bonus of {@code kind} that works now, in percent: 0 unless they wear it. */
    int percent(HunterClass kind) {
        return kind == worn ? kind.percent(level(kind)) : 0;
    }

    boolean canChange(LocalDate today) {
        return changed == null || changed.isBefore(today);
    }

    Change wear(HunterClass kind, LocalDate today) {
        if (level(kind) == 0) {
            return Change.MISSING;
        }
        if (kind == worn) {
            return Change.WORN;
        }
        if (!canChange(today)) {
            return Change.TOMORROW;
        }
        worn = kind;
        changed = today;
        return Change.DONE;
    }

    /**
     * The next level of a class, just paid for. The first class is put on at once, and a new one next to it can be put
     * on right away too, whatever was changed today. False when there is no next level.
     */
    boolean raise(HunterClass kind) {
        int next = level(kind) + 1;
        if (next > HunterClass.MAX_LEVEL) {
            return false;
        }
        levels.put(kind, next);
        if (next == 1) {
            changed = null;
        }
        if (worn == null) {
            worn = kind;
        }
        return true;
    }

    /** "BOGACZ:2,KUPIEC:1". */
    String encodeLevels() {
        return levels.entrySet().stream()
                .map(entry -> entry.getKey().name() + ':' + entry.getValue())
                .collect(Collectors.joining(","));
    }

    /** The day of the last change, empty when the next one is free. */
    String encodeChanged() {
        return changed == null ? "" : changed.toString();
    }

    /** Reads what the other two wrote; what cannot be read counts as not there. */
    void restore(String savedLevels, HunterClass savedWorn, String savedChanged) {
        for (HunterClass kind : HunterClass.values()) {
            for (String entry : savedLevels.split(",")) {
                String[] parts = entry.trim().split(":");
                if (parts.length == 2 && parts[0].equals(kind.name()) && parts[1].matches("[1-9]")) {
                    levels.put(kind, Math.min(HunterClass.MAX_LEVEL, Integer.parseInt(parts[1])));
                }
            }
        }
        worn = savedWorn != null && level(savedWorn) > 0 ? savedWorn : null;
        try {
            changed = savedChanged.isBlank() ? null : LocalDate.parse(savedChanged.trim());
        } catch (DateTimeParseException e) {
            changed = null;
        }
    }
}
