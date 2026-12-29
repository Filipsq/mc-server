package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * One part of the way of a new player through the game, see {@link Lessons}. A lesson looks at the {@link Journal}, at the
 * {@link Angler} and at where the player is, so it needs hardly a word from the rest of the game.
 */
abstract class Lesson {

    /** How big the arrows on the water are, and how high they lie. */
    static final float ON_WATER = 2.6f;

    static final double WATER = Vessel.WATER + 0.15;

    /** So far from the middle of the port reaches its land. */
    private static final double PORT = 60;

    final LowiskoPlugin game;
    final Player player;
    final Journal journal;

    /** Whether the player has never been here: only then there are shells to pick up on the way. */
    final boolean fresh;

    /** The plate at the top of the screen. */
    final LessonBar bar;

    /** The golden arrows in the world. */
    final Arrows arrows;

    /** Looks for ways and lays the arrows there. */
    final Wayfinder finder;

    /** Ticks since it began. */
    int ticks;

    Lesson(LowiskoPlugin game, Player player, Journal journal, boolean fresh) {
        this.game = game;
        this.player = player;
        this.journal = journal;
        this.fresh = fresh;
        this.bar = new LessonBar(player);
        this.arrows = new Arrows(game, player);
        this.finder = new Wayfinder(game, player, arrows);
    }

    /** The player is in the game now, or the lesson before this one is over. */
    void begin() {}

    /**
     * One tick.
     *
     * @return false when everything has been told
     */
    abstract boolean tick();

    /** The fish that takes the hook next, empty for whatever swims there. Asked at every bite, so a missed one comes again. */
    Optional<Species> wants() {
        return Optional.empty();
    }

    /** Whether the board at the side of the screen may be there: two lists of tasks at once are one too many. */
    boolean board() {
        return false;
    }

    /** The player talks for the first time to somebody whom they have to meet. */
    void met(Course.Step step) {}

    /** Whether the line above the hotbar is needed: an arrow over a slot stands there. */
    boolean points() {
        return false;
    }

    /** Takes away what is still there: it is over, or the player goes. */
    void end() {
        bar.hide();
        finder.forget();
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

    /** Where the player is, for {@link Course}. */
    final Course.Now now() {
        Location at = player.getLocation();
        boolean settlement = Lagoon.here(at.getX());
        boolean aboard = aboard();
        boolean port = !settlement && !aboard && Island.PORT.away(at.getX(), at.getZ()) < PORT;
        return new Course.Now(settlement, port, aboard, offshore());
    }

    /**
     * Lays the way out of the harbour of the settlement where the player is, with the big arrow over the gate.
     *
     * @return its corners
     */
    final List<Vector> leadOut() {
        int middle = Lagoon.middle(Lagoon.number(player.getX()));
        List<Vector> way = Marina.out(player.getX() - middle, player.getZ()).stream()
                .map(corner -> new Vector(middle + corner[0], WATER, corner[1]))
                .toList();
        arrows.lay(way, ON_WATER);
        arrows.over(at(middle + 0.5, 80, Marina.GATE_Z));
        return way;
    }

    final Location at(double x, double y, double z) {
        return new Location(player.getWorld(), x, y, z);
    }
}
