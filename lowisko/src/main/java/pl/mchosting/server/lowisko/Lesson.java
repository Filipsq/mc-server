package pl.mchosting.server.lowisko;

import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * The first minutes of a new player, told in one way: see {@link Lessons} for the versions there are to choose from. A lesson
 * looks at the {@link Journal} and at the {@link Angler} to see what the player has done, so it needs no word from the rest
 * of the game.
 */
abstract class Lesson {

    final LowiskoPlugin game;
    final Player player;
    final Journal journal;

    /** The plate at the top of the screen. */
    final LessonBar bar;

    /** The golden arrows in the world. */
    final Arrows arrows;

    /** Ticks since it began. */
    int ticks;

    Lesson(LowiskoPlugin game, Player player, Journal journal) {
        this.game = game;
        this.player = player;
        this.journal = journal;
        this.bar = new LessonBar(player);
        this.arrows = new Arrows(game, player);
    }

    /** The player stands at the end of the pier with an empty journal. */
    void begin() {}

    /**
     * One tick.
     *
     * @return false when everything has been told
     */
    abstract boolean tick();

    /** Whether the player is somewhere else than where they seem to be: then the rod and the map of the sea rest. */
    boolean dreams() {
        return false;
    }

    /**
     * The player has pulled the rod to cast it.
     *
     * @return true if that meant something else in this lesson, and the line stays on the rod
     */
    boolean uses() {
        return false;
    }

    /** The fish that takes the hook next, empty for whatever swims there. Asked at every bite, so a missed one comes again. */
    Optional<Species> wants() {
        return Optional.empty();
    }

    /** Whether the board at the side of the screen may be there: two lists of tasks at once are one too many. */
    boolean board() {
        return false;
    }

    /** Only to try it out: goes on from a later step as if everything before it had been done. */
    void skip(int step) {}

    /** Takes away what is still there: it is over, or the player goes. */
    void end() {
        bar.hide();
        arrows.hide();
    }

    final Angler angler() {
        return game.angler(player).orElseThrow();
    }

    final double away(double x, double z) {
        return Math.hypot(player.getX() - x, player.getZ() - z);
    }

    final boolean aboard() {
        return game.boats().aboard(player);
    }

    /** Whether the player is on a boat and out where the good fish live. */
    final boolean offshore() {
        Location at = player.getLocation();
        return aboard() && game.reach(at.getX(), at.getZ()) != Reach.BRZEG;
    }
}
