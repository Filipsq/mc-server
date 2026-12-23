package pl.mchosting.server.lowy;

import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The {@link ShotExtra}s a hunter has, which of them are switched on, and the pattern they all have. Before buying they
 * can try all of them for free: until one shot hits.
 */
final class ShotWardrobe {

    /** The free trial of the chosen pattern: possible, going on, done a moment ago, or not needed any more. */
    enum Trial {
        READY,
        RUNNING,
        LATER,
        COMPLETE
    }

    /** The same pattern can be tried again after this time. */
    static final Duration TRIED_FOR = Duration.ofMinutes(10);

    /** Every extra the hunter has; true for those switched on. */
    private final Map<ShotExtra, Boolean> extras = new EnumMap<>(ShotExtra.class);

    private ExtraStyle style = ExtraStyle.ZYWIOL;
    /** They got the ribbon as a gift and do not know it yet. */
    private boolean gift;

    /** When a trial of each pattern ended. */
    private final Map<ExtraStyle, Instant> tried = new EnumMap<>(ExtraStyle.class);

    private boolean trying;

    boolean owns(ShotExtra extra) {
        return extras.containsKey(extra);
    }

    /** Gives the hunter an extra and switches it on. */
    void add(ShotExtra extra) {
        extras.put(extra, true);
    }

    /** Switches an extra the hunter has on or off. False if they do not have it. */
    boolean toggle(ShotExtra extra) {
        return extras.computeIfPresent(extra, (owned, on) -> !on) != null;
    }

    boolean wears(ShotExtra extra) {
        return extras.getOrDefault(extra, false);
    }

    ExtraStyle style() {
        return style;
    }

    /** Another pattern ends a trial, which was of the one before. */
    void choose(ExtraStyle chosen) {
        if (chosen != style) {
            trying = false;
        }
        style = chosen;
    }

    Trial trial(Instant now) {
        if (extras.size() == ShotExtra.values().length) {
            return Trial.COMPLETE;
        }
        if (trying) {
            return Trial.RUNNING;
        }
        return trialIn(now).isZero() ? Trial.READY : Trial.LATER;
    }

    /** How long until the chosen pattern can be tried (again). */
    Duration trialIn(Instant now) {
        Instant last = tried.get(style);
        Duration left = last == null ? Duration.ZERO : Duration.between(now, last.plus(TRIED_FOR));
        return left.isNegative() ? Duration.ZERO : left;
    }

    /** From now on all extras are on, until {@link #endTrial}. False when there is no trial now. */
    boolean startTrial(Instant now) {
        if (trial(now) != Trial.READY) {
            return false;
        }
        trying = true;
        return true;
    }

    /** A shot hit, so a trial is over. True if there was one. */
    boolean endTrial(Instant now) {
        boolean was = trying;
        if (was) {
            tried.put(style, now);
        }
        trying = false;
        return was;
    }

    /** What the shots wear now. */
    Outfit outfit() {
        if (trying) {
            return new Outfit(Set.of(ShotExtra.values()), style);
        }
        Set<ShotExtra> worn = EnumSet.noneOf(ShotExtra.class);
        extras.forEach((extra, on) -> {
            if (on) worn.add(extra);
        });
        return new Outfit(Set.copyOf(worn), style);
    }

    /** Whoever bought one of the old shot trails has the ribbon, which took their place in the shop, for free. */
    void giveRibbonForTrails() {
        if (!owns(ShotExtra.WSTEGA)) {
            add(ShotExtra.WSTEGA);
            gift = true;
        }
    }

    /** True once, when the hunter should hear about their gift. */
    boolean takeGift() {
        boolean news = gift;
        gift = false;
        return news;
    }

    /** "ISKIERKI:1,WSTEGA:0": the extras the hunter has, 1 for those switched on. */
    String encode() {
        return extras.entrySet().stream()
                .map(entry -> entry.getKey().name() + ':' + (entry.getValue() ? 1 : 0))
                .collect(Collectors.joining(","));
    }

    /** Reads what {@link #encode} wrote; extras that are not in the game any more are skipped. */
    void decode(String saved) {
        for (ShotExtra extra : ShotExtra.values()) {
            for (String entry : saved.split(",")) {
                String[] parts = entry.trim().split(":");
                if (parts.length == 2 && parts[0].equals(extra.name())) {
                    extras.put(extra, parts[1].equals("1"));
                }
            }
        }
    }
}
