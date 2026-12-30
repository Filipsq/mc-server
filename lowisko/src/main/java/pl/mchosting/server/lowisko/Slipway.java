package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Looks for the water where a boat comes up: so near to its owner that they can step in, if there is room. Only numbers; angles are
 * those of the game.
 */
final class Slipway {

    /** So far from their feet, in blocks, somebody reaches a boat with their hands, whatever part of it they point at. */
    static final double REACH = 4;

    /** Between a boat and the pier, in blocks: it must not scrape along when it leaves. */
    private static final double GAP = 0.6;

    /** Between two boats, in blocks. */
    static final double BESIDE = 1;

    /** A boat comes to a pier that is at most this far from its owner, in blocks. */
    private static final double DOCK = 40;

    /** Where the water beside somebody is taken, theirs comes up at most this far from their feet before it goes to a pier. */
    private static final double WALK = 10;

    /** Blocks of open water a boat gets before its bow. */
    private static final double CLEAR = 45;

    /** Places beside somebody that are looked at closely: to look for the way out from each of them takes long. */
    private static final int TRIES = 6;

    private final BoatLook look;

    /** The boat, and the same one with some water around it that has to be free too. */
    private final Hull boat;

    private final Hull wide;
    private final Hull.Land land;
    private final Predicate<Hull> alone;

    /** @param alone whether no other boat lies in the way there */
    Slipway(Boat boat, Hull.Land land, Predicate<Hull> alone) {
        this.look = BoatLook.of(boat);
        this.boat = new Hull(look.length(), look.width(), land, 0, 0, 0);
        this.wide = new Hull(look.length() + 2 * GAP, look.width() + 2 * GAP, land, 0, 0, 0);
        this.land = land;
        this.alone = alone;
    }

    /** Water within reach: at the pier somebody stands on, else before them, else on any other side of them. */
    Optional<Hull> beside(double x, double z, double yaw, List<Isle.Dock> docks) {
        Optional<Hull> pier =
                near(x, z, docks).flatMap(dock -> at(dock).stream()).findFirst().filter(hull -> hull.over(x, z, REACH));
        if (pier.isPresent()) {
            return pier;
        }
        int tries = 0;
        for (int side = 0; side < 12; side++) {
            double turned = yaw + (side % 2 == 0 ? 1 : -1) * ((side + 1) / 2) * 30;
            double angle = Math.toRadians(turned);
            for (double far = look.width() / 2 + GAP; far <= look.length() / 2 + REACH; far += 0.8) {
                for (int across = 0; across <= 90; across += 90) {
                    Hull hull = hull(x - Math.sin(angle) * far, z + Math.cos(angle) * far, turned + across);
                    if (!hull.over(x, z, REACH) || !lies(hull)) {
                        continue;
                    }
                    hull.faceTheSea(CLEAR);
                    // A long boat that has turned may lie across somebody else's.
                    if (hull.over(x, z, REACH) && alone.test(hull)) {
                        return Optional.of(hull);
                    }
                    if (++tries == TRIES) {
                        return within(REACH, x, z, yaw);
                    }
                }
            }
        }
        return within(REACH, x, z, yaw);
    }

    /** In a crowd the water right before them is taken: any other place that is no farther away, the nearest first. */
    private Optional<Hull> within(double reach, double x, double z, double yaw) {
        Set<Double> bows = new LinkedHashSet<>();
        return near(reach, x, z, List.of(yaw, yaw + 45, yaw + 90, yaw + 135))
                .limit(TRIES)
                .peek(hull -> hull.faceTheSea(CLEAR))
                .peek(hull -> bows.add(hull.yaw()))
                .filter(hull -> hull.over(x, z, reach) && alone.test(hull) && leaves(hull))
                .findFirst()
                // Where the others lie there is only room for a boat that looks to the sea like them.
                .or(() -> near(reach, x, z, bows).filter(this::leaves).findFirst());
    }

    /** Free water around somebody for a boat that looks one of these ways, the nearest first. */
    private Stream<Hull> near(double reach, double x, double z, Collection<Double> bows) {
        double step = Math.max(1, look.length() / 8);
        int most = (int) Math.ceil((look.length() / 2 + reach) / step);
        List<Hull> places = new ArrayList<>();
        for (int dx = -most; dx <= most; dx++) {
            for (int dz = -most; dz <= most; dz++) {
                for (double bow : bows) {
                    Hull hull = hull(x + dx * step, z + dz * step, bow);
                    if (hull.over(x, z, reach)) {
                        places.add(hull);
                    }
                }
            }
        }
        return places.stream()
                .sorted(Comparator.comparingDouble(hull -> Math.hypot(hull.x() - x, hull.z() - z)))
                .filter(hull -> lies(hull)
                        && wide.elsewhere(hull.x(), hull.z(), hull.yaw()).afloat());
    }

    /** Whether nothing is right before the bow. */
    private boolean leaves(Hull hull) {
        return hull.open(hull.yaw(), look.length()) >= look.length();
    }

    /** Water that somebody has to walk to: some steps along the shore, else at the nearest pier, else before them. */
    Optional<Hull> away(double x, double z, double yaw, List<Isle.Dock> docks) {
        Optional<Hull> near = within(WALK, x, z, yaw).or(() -> pier(x, z, docks));
        if (near.isPresent()) {
            return near;
        }
        for (int far = 3; far <= 24; far++) {
            for (int side = 0; side <= 8; side++) {
                double turned = yaw + (side % 2 == 0 ? 1 : -1) * ((side + 1) / 2) * 20;
                double angle = Math.toRadians(turned);
                Hull hull = hull(x - Math.sin(angle) * far, z + Math.cos(angle) * far, turned);
                if (lies(hull)) {
                    hull.faceTheSea(CLEAR);
                    if (alone.test(hull)) {
                        return Optional.of(hull);
                    }
                }
            }
        }
        return Optional.empty();
    }

    /** Free water at the nearest pier, if there is one not far away. */
    Optional<Hull> pier(double x, double z, List<Isle.Dock> docks) {
        return near(x, z, docks).flatMap(dock -> at(dock).stream()).findFirst();
    }

    private static Stream<Isle.Dock> near(double x, double z, List<Isle.Dock> docks) {
        return docks.stream()
                .filter(dock -> Math.hypot(dock.x() - x, dock.z() - z) <= DOCK)
                .sorted(Comparator.comparingDouble(dock -> Math.hypot(dock.x() - x, dock.z() - z)));
    }

    /** At a pier with the bow to the sea: beside it, or around there if somebody else lies there. */
    private Optional<Hull> at(Isle.Dock dock) {
        return places(dock.boatX(), dock.boatZ(), dock.boatYaw())
                .map(hull -> {
                    boolean own = hull.x() == dock.boatX() && hull.z() == dock.boatZ();
                    hull.faceTheSea(CLEAR);
                    return own ? closer(dock, hull) : hull;
                })
                .filter(alone)
                .findFirst();
    }

    /** The place where boats lie at a pier, or the nearest free one around it. */
    Optional<Hull> around(Isle.Dock dock) {
        return around(dock.boatX(), dock.boatZ(), dock.boatYaw());
    }

    /** The same for any place, and for a boat that has been there before. */
    Optional<Hull> around(double x, double z, double yaw) {
        return places(x, z, yaw).findFirst();
    }

    /** Free water at a place and around it, the nearest first; each one is only looked at when it is asked for. */
    private Stream<Hull> places(double x, double z, double yaw) {
        return IntStream.rangeClosed(0, 8)
                .map(ring -> 2 * ring)
                .boxed()
                .flatMap(far -> IntStream.range(0, far == 0 ? 1 : 12).mapToObj(side -> {
                    double angle = side * Math.PI / 6;
                    return hull(x + Math.cos(angle) * far, z + Math.sin(angle) * far, yaw);
                }))
                .filter(this::lies);
    }

    /**
     * The largest ship needs all the room there is at a pier; a small boat lies nearer to it, so that one can step in. It comes as near
     * as it can without losing the way out.
     */
    private Hull closer(Isle.Dock dock, Hull first) {
        double wayX = dock.x() - dock.boatX();
        double wayZ = dock.z() - dock.boatZ();
        double far = Math.hypot(wayX, wayZ);
        double free = first.open(first.yaw(), CLEAR);
        Hull best = first;
        for (double by = 0.5; by < far; by += 0.5) {
            double x = dock.boatX() + wayX / far * by;
            double z = dock.boatZ() + wayZ / far * by;
            Hull next = hull(x, z, dock.boatYaw());
            next.faceTheSea(CLEAR);
            if (next.open(next.yaw(), CLEAR) < free
                    || !alone.test(next)
                    || !hull(x + wayX / far * GAP, z + wayZ / far * GAP, next.yaw())
                            .afloat()) {
                break;
            }
            best = next;
        }
        return best;
    }

    private boolean lies(Hull hull) {
        return hull.afloat() && !land.at((int) Math.floor(hull.x()), (int) Math.floor(hull.z())) && alone.test(hull);
    }

    private Hull hull(double x, double z, double yaw) {
        return boat.elsewhere(x, z, yaw);
    }
}
