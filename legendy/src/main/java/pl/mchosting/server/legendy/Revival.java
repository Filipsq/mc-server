package pl.mchosting.server.legendy;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * The moment after a party has fallen in a dungeon (Fiq 2026-12-24: "odrodzenie za mcoiny"): the fight stands still while
 * the party decides whether somebody pays to bring everybody back. Nothing is bought by itself; when the time is up or
 * nobody wants to go on, the run ends as it always did. Counts in frames of the room, a quarter of a second each. Pure.
 */
final class Revival {
    /** Frames the party has to decide (20 s). */
    static final int FRAMES = 80;
    /** Frames in which the window hears no click yet: the last blows of the fight must not press its buttons (1.5 s). */
    static final int DEAF = 6;
    /** Seconds the enemies stay frozen after the party has risen, and nothing hurts it. */
    static final int CALM = 3;

    /** What the players read when the run ends after all. */
    final String end;

    private final Set<UUID> gone = new HashSet<>();
    private int age;

    Revival(String end) {
        this.end = end;
    }

    /**
     * Whether mcoins can bring a party back there: in ordinary dungeons only. The Masters' Trials are a contest, where the
     * potions of the alchemist do not work either, and nobody can lose in the tutorial.
     */
    static boolean sold(Challenge mode, boolean lesson) {
        return mode == Challenge.NORMAL && !lesson;
    }

    /** One frame; true when the time is up. */
    boolean step() {
        return ++age >= FRAMES;
    }

    /** Full seconds that are left, at least 1 until the end. */
    int seconds() {
        return Math.max(0, (FRAMES - age + 3) / 4);
    }

    /** Whether a new second has just begun. */
    boolean tick() {
        return age % 4 == 0;
    }

    /** Whether the window already hears clicks. */
    boolean hears() {
        return age >= DEAF;
    }

    /** A player does not want to go on; true when nobody of the party does. */
    boolean leave(UUID player, Collection<UUID> party) {
        gone.add(player);
        return gone.containsAll(party);
    }

    boolean left(UUID player) {
        return gone.contains(player);
    }
}
