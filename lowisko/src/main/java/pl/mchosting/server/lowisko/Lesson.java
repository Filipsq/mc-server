package pl.mchosting.server.lowisko;

import java.util.ArrayList;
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

    /** So high over a boat the big arrow hangs. */
    private static final double OVER = 1.6;

    /** The pier of the port, where the first boat comes up; so near to it nobody needs arrows any more. */
    static final Isle.Dock PIER = Sea.docks().stream()
            .filter(dock -> dock.island() == Island.PORT)
            .findFirst()
            .orElseThrow();

    static final double BERTH = 7;

    /** From the fisherman to the pier. */
    static final List<Vector> TO_PIER = List.of(
            new Vector(8.5, Harbour.DECK + 1, 0.5),
            new Vector(-12, Harbour.DECK + 1, 0.5),
            new Vector(PIER.x(), Harbour.DECK + 1, PIER.z() + 0.5));

    /** So far from the middle of the port reaches its land. */
    static final double PORT = 60;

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

    /** Leads to the own boat, which lies on the water or is just coming up there: the big arrow hangs over it. */
    final void toOwnBoat() {
        game.boats().top(player).ifPresent(top -> {
            boolean pier = Math.hypot(top.getX() - PIER.boatX(), top.getZ() - PIER.boatZ()) < BERTH;
            arrows.over(top.add(0, OVER, 0));
            arrows.lay(pier && now().port() && away(PIER.x(), PIER.z()) > BERTH ? TO_PIER : List.of(), 1);
        });
    }

    /**
     * Lays the way out of the harbour of the settlement where the player is, with the big arrow over the gate.
     *
     * @return its corners
     */
    final List<Vector> leadOut() {
        int middle = Lagoon.middle(Lagoon.number(player.getX()));
        List<Vector> way = new ArrayList<>();
        // From here on: else the arrows would cut the first corner, and there is a pier.
        way.add(new Vector(player.getX(), WATER, player.getZ()));
        Marina.out(player.getX() - middle, player.getZ())
                .forEach(corner -> way.add(new Vector(middle + corner[0], WATER, corner[1])));
        arrows.lay(way, ON_WATER);
        arrows.over(at(middle + 0.5, 80, Marina.GATE_Z));
        return way;
    }

    final Location at(double x, double y, double z) {
        return new Location(player.getWorld(), x, y, z);
    }
}
