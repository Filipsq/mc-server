package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * Lays the golden {@link Arrows} over the streets of a settlement or over the sea and keeps them right while the player goes there:
 * whoever takes another way gets a new one from where they are. The ways come from {@link Walkway} and {@link Fairway}, which are asked
 * beside the main thread.
 */
final class Wayfinder {

    /** So far beside the way a player may go before there is a new one, on foot and in a boat. */
    private static final double STRAY = 6;

    private static final double DRIFT = 15;

    /** Ticks between two questions. */
    private static final int REST = 30;

    /**
     * Where a way leads.
     *
     * @param goal a place on foot, counted from the middle of the settlement, or a {@link Fairway.Goal}
     * @param middle of the settlement; 0 on the sea
     * @param ways the corners from a place to the goal
     */
    private record Trip(Object goal, int middle, Function<Paths.Point, List<Paths.Point>> ways) {

        boolean same(Object other, int from) {
            return goal.equals(other) && middle == from;
        }

        boolean water() {
            return goal instanceof Fairway.Goal;
        }
    }

    private final LowiskoPlugin game;
    private final Player player;
    private final Arrows arrows;

    /** Null while nobody has to be led. */
    private Trip trip;

    private Paths.Point from;
    private List<Paths.Point> way = List.of();

    /** Counts the questions, so that an old answer does not lay a way that nobody wants any more. */
    private int asked;

    private boolean waits;
    private boolean laid;
    private int rest;

    Wayfinder(LowiskoPlugin game, Player player, Arrows arrows) {
        this.game = game;
        this.player = player;
        this.arrows = arrows;
    }

    /**
     * Leads on foot to a place in the settlement where the player is; call it every tick.
     *
     * @return the corners of a way that was laid just now, the place of the player first; empty at all other times
     */
    List<Vector> walk(Paths.Point to) {
        int middle = Lagoon.middle(Lagoon.number(player.getX()));
        if (trip == null || !trip.same(to, middle)) {
            forget();
            trip = new Trip(to, middle, start -> Walkway.way(start, to));
        }
        return lead(STRAY);
    }

    /** The same over the sea. */
    List<Vector> sail(Fairway.Goal to) {
        if (trip == null || !trip.same(to, 0)) {
            forget();
            trip = new Trip(to, 0, start -> Fairway.way(start, to));
        }
        return lead(DRIFT);
    }

    private List<Vector> lead(double stray) {
        if (rest > 0) {
            rest--;
        }
        if (laid) {
            laid = false;
            return corners();
        }
        if (!waits && rest == 0 && (from == null || Paths.aside(here(), from, way) > stray)) {
            ask();
        }
        return List.of();
    }

    private void ask() {
        waits = true;
        rest = REST;
        int question = ++asked;
        Trip now = trip;
        Paths.Point start = here();
        game.getServer().getScheduler().runTaskAsynchronously(game, () -> {
            List<Paths.Point> found = now.ways.apply(start);
            if (game.isEnabled()) {
                game.getServer().getScheduler().runTask(game, () -> take(question, start, found));
            }
        });
    }

    private void take(int question, Paths.Point start, List<Paths.Point> found) {
        if (question != asked) {
            return;
        }
        waits = false;
        from = start;
        way = found;
        // Without a way there is still the big arrow over the goal.
        if (!found.isEmpty()) {
            arrows.lay(corners(), trip.water() ? Lesson.ON_WATER : 1);
            laid = true;
        }
    }

    private List<Vector> corners() {
        List<Vector> corners = new ArrayList<>();
        corners.add(place(from));
        way.forEach(corner -> corners.add(place(corner)));
        return corners;
    }

    private Vector place(Paths.Point at) {
        return new Vector(trip.middle + at.x(), trip.water() ? Lesson.WATER : Harbour.DECK + 1, at.z());
    }

    private Paths.Point here() {
        Location at = player.getLocation();
        return new Paths.Point(at.getX() - trip.middle, at.getZ());
    }

    /** There is no way any more; the arrows are taken away by somebody else. */
    void forget() {
        trip = null;
        from = null;
        way = List.of();
        waits = false;
        laid = false;
        rest = 0;
        asked++;
    }
}
