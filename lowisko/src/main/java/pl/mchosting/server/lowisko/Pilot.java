package pl.mchosting.server.lowisko;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * Leads the boats in the harbour of a settlement. Every captain has a berth there; whoever sails in is shown theirs and nobody
 * else's, and in front of it the boat goes in by itself. It also does the whole way alone if nobody steers, and so does a boat whose
 * captain has left it.
 */
final class Pilot {

    /** What a boat does in one tick. */
    sealed interface Order {

        /** It sails like everywhere else, at most so many blocks. */
        record Steer(Hull.Helm helm, double most) implements Order {}

        /** It is brought to a place. */
        record Lead(Glide.Pose pose) implements Order {}

        /** It lies at its berth. */
        record Rest() implements Order {}
    }

    /** So near to the way into the berth the boat goes on by itself. */
    private static final double TAKES_OVER = 9;

    /** Ticks without a key after which it sails without a captain. */
    private static final int IDLE = 70;

    /** Blocks a tick without a captain. */
    static final double CALM = 0.5;

    /** Ticks without coming nearer after which it is simply brought in. */
    private static final int STUCK = 100;

    /** What the pilot knows about one boat. */
    private static final class Call {
        private final int settlement;
        private final Berth berth;

        /** On the way to the berth; otherwise it lies there or sails wherever the captain likes. */
        private boolean bound;

        private int idle;
        private Glide glide;
        private Marks marks;
        private double least = Double.MAX_VALUE;
        private int longer;

        private Call(int settlement, Berth berth) {
            this.settlement = settlement;
            this.berth = berth;
        }

        private int middle() {
            return Lagoon.middle(settlement);
        }
    }

    private final LowiskoPlugin game;
    private final World world;
    private final Moorings moorings = new Moorings();
    private final Map<UUID, Call> calls = new HashMap<>();

    Pilot(LowiskoPlugin game, World world) {
        this.game = game;
        this.world = world;
    }

    /** The berth of a captain in the settlement where {@code x} is; nothing if the harbour is full. */
    Optional<Berth> berth(UUID captain, double x, double z) {
        return call(captain, x, z).map(call -> call.berth);
    }

    private Optional<Call> call(UUID captain, double x, double z) {
        int settlement = Lagoon.number(x);
        Call before = calls.get(captain);
        if (before != null && before.settlement == settlement) {
            return Optional.of(before);
        }
        forget(captain);
        int own = game.homes()
                .plot(captain)
                .filter(plot -> plot.settlement() == settlement)
                .map(plot -> plot.number() % Plot.PLACES)
                .orElse(-1);
        Optional<Call> call = moorings.take(
                        captain,
                        settlement,
                        own,
                        number ->
                                number < Plot.PLACES && game.homes().taken(new Plot(settlement * Plot.PLACES + number)),
                        x - Lagoon.middle(settlement),
                        z)
                .map(berth -> new Call(settlement, berth));
        call.ifPresent(made -> calls.put(captain, made));
        return call;
    }

    /** The boat is gone, or it left the settlement. */
    void forget(UUID captain) {
        Call call = calls.remove(captain);
        if (call != null) {
            unmark(call);
        }
        moorings.release(captain);
    }

    /** A boat came through the gate, or its captain wants to go back to the berth: gives that, if the harbour is not full. */
    Optional<Berth> bring(Vessel vessel, boolean atOnce) {
        return call(vessel.owner, vessel.hull.x(), vessel.hull.z()).map(call -> {
            call.bound = true;
            call.idle = atOnce ? IDLE : 0;
            call.least = Double.MAX_VALUE;
            call.longer = 0;
            return call.berth;
        });
    }

    /** Whether the lights lead a boat to its berth. */
    boolean leads(Vessel vessel) {
        Call call = calls.get(vessel.owner);
        return call != null && call.bound;
    }

    /** What the boat does now. */
    Order order(Vessel vessel, List<Player> crew, Hull.Helm helm) {
        Hull hull = vessel.hull;
        Call call = call(vessel.owner, hull.x(), hull.z()).orElse(null);
        if (call == null) {
            return new Order.Steer(helm, Double.MAX_VALUE);
        }
        if (vessel.moored()) {
            if (!helm.steers()) {
                return new Order.Rest();
            }
            vessel.castOff();
            call.bound = false;
            world.playSound(vessel.middle(), Sound.ENTITY_BOAT_PADDLE_WATER, SoundCategory.PLAYERS, 0.8f, 0.8f);
        }
        if (vessel.captain().isEmpty()) {
            call.bound = true;
            call.idle = IDLE;
        }
        if (!call.bound) {
            return new Order.Steer(helm, Double.MAX_VALUE);
        }
        if (call.glide == null && arrived(call, vessel)) {
            Glide.Pose now = new Glide.Pose(hull.x() - call.middle(), hull.z(), hull.yaw());
            call.glide = new Glide(
                    call.berth, vessel.look.length(), now, hull.aheadX() * hull.ahead(), hull.aheadZ() * hull.ahead());
        }
        if (call.glide != null) {
            Glide.Pose pose = call.glide.next();
            return new Order.Lead(new Glide.Pose(pose.x() + call.middle(), pose.z(), pose.yaw()));
        }
        call.idle = helm.steers() ? 0 : call.idle + 1;
        if (call.idle < IDLE) {
            return new Order.Steer(helm, Double.MAX_VALUE);
        }
        double[] next = way(call, hull).getFirst();
        double yaw = Math.toDegrees(Math.atan2(hull.x() - call.middle() - next[0], next[1] - hull.z()));
        return new Order.Steer(Hull.Helm.ahead(yaw), CALM);
    }

    private static List<double[]> way(Call call, Hull hull) {
        return Marina.ahead(hull.x() - call.middle(), hull.z(), call.berth);
    }

    /** Whether the boat is near enough to its berth to go in, or does not get there any other way. */
    private boolean arrived(Call call, Vessel vessel) {
        double x = vessel.hull.x() - call.middle();
        double z = vessel.hull.z();
        if (near(call.berth, x, z)) {
            return true;
        }
        if (call.idle < IDLE) {
            call.longer = 0;
        } else if (left(call, vessel.hull) < call.least - 0.5) {
            call.least = left(call, vessel.hull);
            call.longer = 0;
        } else {
            call.longer++;
        }
        return call.longer > STUCK;
    }

    /** Whether a boat goes on into the berth by itself from here. */
    static boolean near(Berth berth, double x, double z) {
        double away =
                Math.hypot(berth.x() + berth.outX() * Glide.MOUTH - x, berth.z() + berth.outZ() * Glide.MOUTH - z);
        return away < TAKES_OVER && Marina.way(x, z, berth).size() == 1;
    }

    /** Blocks that are left to the berth. */
    private static double left(Call call, Hull hull) {
        double x = hull.x() - call.middle();
        double z = hull.z();
        double sum = 0;
        for (double[] corner : way(call, hull)) {
            sum += Math.hypot(corner[0] - x, corner[1] - z);
            x = corner[0];
            z = corner[1];
        }
        return sum;
    }

    /** Whether the boat has just come to rest at its berth; it is moored from now on. */
    boolean landed(Vessel vessel) {
        Call call = calls.get(vessel.owner);
        if (call == null || call.glide == null || !call.glide.done()) {
            return false;
        }
        call.glide = null;
        call.bound = false;
        unmark(call);
        vessel.moor();
        world.playSound(vessel.middle(), Sound.BLOCK_WOOD_PLACE, SoundCategory.PLAYERS, 1, 0.7f);
        world.playSound(vessel.middle(), Sound.ITEM_LEAD_TIED, SoundCategory.PLAYERS, 1, 0.9f);
        return true;
    }

    /** Lights the way for those aboard, until the boat is in. */
    void show(Vessel vessel, List<Player> crew, int now) {
        Call call = calls.get(vessel.owner);
        if (call == null) {
            return;
        }
        if (!call.bound || crew.isEmpty()) {
            unmark(call);
            return;
        }
        if (call.marks == null) {
            call.marks = new Marks(game, world, call.middle(), call.berth);
        }
        call.marks.tick(now, crew, vessel.middle(), call.glide == null ? way(call, vessel.hull) : List.of());
    }

    private static void unmark(Call call) {
        if (call.marks != null) {
            call.marks.remove();
            call.marks = null;
        }
    }

    /** Where the crew wants to go: to the berth, or out of the harbour. */
    Instruments.Fish goal(Vessel vessel) {
        Call call = calls.get(vessel.owner);
        return call != null && call.bound
                ? Instruments.berth(vessel.hull.x(), call.berth)
                : Instruments.gate(vessel.hull.x());
    }

    /** What the crew reads instead of the instruments. */
    Optional<String> words(Vessel vessel, boolean captain) {
        Call call = calls.get(vessel.owner);
        if (call == null) {
            return Optional.empty();
        }
        String berth = "<white><b>" + call.berth.label() + "</b></white>";
        if (vessel.moored()) {
            return Optional.of(
                    captain
                            ? "<yellow>W<white>: odpływasz   <yellow>Shift<white>: wysiadasz"
                            : "<white>Czekacie na kapitana   <yellow>Shift<white>: wysiadasz");
        }
        if (call.glide != null) {
            return Optional.of("<#6beb6b>Cumowanie na miejscu " + berth);
        }
        if (call.bound && call.idle >= IDLE) {
            return Optional.of("<#8fe9ff>Łódka sama płynie na miejsce " + berth
                    + (captain ? "   <yellow>W<white>: sterujesz" : ""));
        }
        return Optional.empty();
    }

    void close() {
        calls.values().forEach(Pilot::unmark);
        calls.clear();
    }
}
