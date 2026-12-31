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

    /** So many degrees to both sides are on the screen for sure. */
    private static final double SIGHT = 45;

    /** Ticks for which the way may be out of sight: whoever is just turning around need not be told to. */
    private static final int TURNS = 12;

    /** Ticks for a new sentence before the player is told to turn around: it says what comes now. */
    private static final int READ = 45;

    /** After the first step into a boat the head turns to this part of the way, in blocks from there. */
    private static final double AHEAD = 9;

    /** The pier of the port, where the first boat comes up; so near to it nobody needs arrows any more. */
    static final Isle.Dock PIER = Sea.docks().stream()
            .filter(dock -> dock.island() == Island.PORT)
            .findFirst()
            .orElseThrow();

    static final double BERTH = 7;

    /** The arrows in a settlement end so far behind the line where the sea begins, and the big one hangs so high over it. */
    private static final double OUT = 6;

    private static final double LINE = 73;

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

    /** Whether a right click belongs to the thing in the hand now, whomever the player looks at. */
    boolean uses;

    /** Ticks for which the player has not seen where to go. */
    private int astray;

    /** The last sentence that led somewhere, and for how long it is there. */
    private String said = "";

    private int read;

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

    /** Something else needs the whole screen for a while, a race for example. */
    void pause() {
        bar.hide();
        finder.forget();
        arrows.hide();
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
        game.boats().mark(player).ifPresent(mark -> {
            boolean pier = Math.hypot(mark.getX() - PIER.boatX(), mark.getZ() - PIER.boatZ()) < BERTH;
            arrows.over(mark);
            arrows.lay(
                    pier && now().port() && away(PIER.x(), PIER.z()) > BERTH
                            ? TO_PIER
                            : List.of(new Vector(mark.getX(), Harbour.DECK + 1, mark.getZ())),
                    1);
        });
    }

    /**
     * What to do next, or to turn around for whoever does not see where to go.
     *
     * @param goal where the arrows lead
     * @param thing what stands there once the player is right beside it; empty as long as they have to follow the arrows
     */
    final String orTurn(String words, Tour.Goal goal, Optional<Location> thing) {
        boolean seen =
                thing.map(at -> Math.abs(off(at.getX(), at.getZ())) < SIGHT).orElseGet(() -> !arrows.behind());
        astray = seen ? 0 : astray + 1;
        read = words.equals(said) ? read + 1 : 0;
        said = words;
        return astray > TURNS && read > READ ? Tour.turn(goal, thing.isPresent()) : words;
    }

    /** Degrees from where the player looks to a place. */
    private double off(double x, double z) {
        return Instruments.off(player.getX(), player.getZ(), player.getYaw(), x, z);
    }

    /** Whoever has just stepped into the boat looks to where the arrows lead, so that one key is enough. */
    final void face(List<Vector> way) {
        Vector ahead = Arrows.along(way, AHEAD);
        double off = off(ahead.getX(), ahead.getZ());
        if (Math.abs(off) > SIGHT / 2) {
            player.setRotation((float) (player.getYaw() + off), 8);
        }
    }

    /**
     * Lays the way from the berth of the boat in a settlement to the sea, with the big arrow over the line where that begins.
     *
     * @return its corners
     */
    final List<Vector> leadOut() {
        Location here = player.getLocation();
        // Without a berth the boat goes nowhere, but then nobody sits in one there.
        Location line = game.boats().line(player).orElse(here);
        Vector beyond = line.getDirection().multiply(OUT);
        List<Vector> way = List.of(
                new Vector(here.getX(), WATER, here.getZ()),
                new Vector(line.getX() + beyond.getX(), WATER, line.getZ() + beyond.getZ()));
        arrows.lay(way, ON_WATER);
        arrows.over(at(line.getX(), LINE, line.getZ()));
        return way;
    }

    final Location at(double x, double y, double z) {
        return new Location(player.getWorld(), x, y, z);
    }
}
