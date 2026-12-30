package pl.mchosting.server.lowisko;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;

/**
 * Looks after the boats of a settlement. Every captain has a berth there, behind their house or in the harbour, and from there it is
 * a few boat lengths to the sea. Whoever does not want to go there after all is brought back to the berth, and so is a boat whose
 * captain has left it.
 */
final class Pilot {

    /** What a boat does in one tick. */
    sealed interface Order {

        /** It sails like everywhere else. */
        record Steer(Hull.Helm helm) implements Order {}

        /** It is brought to a place. */
        record Lead(Glide.Pose pose) implements Order {}

        /** It lies at its berth. */
        record Rest() implements Order {}
    }

    /** What the pilot knows about one boat. */
    private static final class Call {
        private final int settlement;
        private final Berth berth;

        /** On the way back to the berth. */
        private Glide glide;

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
    private final Hull.Land land;
    private final Moorings moorings = new Moorings();
    private final Map<UUID, Call> calls = new HashMap<>();

    Pilot(LowiskoPlugin game, World world, Hull.Land land) {
        this.game = game;
        this.world = world;
        this.land = land;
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
                .house(captain)
                .filter(plot -> plot.settlement() == settlement)
                .map(plot -> plot.number() % Plot.PLACES)
                .orElse(-1);
        Optional<Call> call = moorings.take(captain, settlement, own, x - Lagoon.middle(settlement), z)
                .map(berth -> new Call(settlement, berth));
        call.ifPresent(made -> calls.put(captain, made));
        return call;
    }

    /** The boat is gone, or it gets another berth. */
    void forget(UUID captain) {
        calls.remove(captain);
        moorings.release(captain);
    }

    /** What the boat does now. */
    Order order(Vessel vessel, Hull.Helm helm) {
        Hull hull = vessel.hull;
        Call call = call(vessel.owner, hull.x(), hull.z()).orElse(null);
        if (call == null) {
            return new Order.Steer(helm);
        }
        if (vessel.moored()) {
            if (!helm.steers()) {
                return new Order.Rest();
            }
            vessel.castOff();
            world.playSound(vessel.middle(), Sound.ENTITY_BOAT_PADDLE_WATER, SoundCategory.PLAYERS, 0.8f, 0.8f);
        }
        if (call.glide != null) {
            Glide.Pose pose = call.glide.next();
            return new Order.Lead(new Glide.Pose(pose.x() + call.middle(), pose.z(), pose.yaw()));
        }
        return new Order.Steer(helm);
    }

    /** The boat goes back to its berth by itself; false for one that would have to go over the quays for that. */
    boolean back(Vessel vessel) {
        Hull hull = vessel.hull;
        Call call = call(vessel.owner, hull.x(), hull.z()).orElse(null);
        if (call == null) {
            return false;
        }
        if (call.glide == null) {
            Hull shadow = new Hull(vessel.look.length(), vessel.look.width(), land, hull.x(), hull.z(), hull.yaw());
            if (!glide(vessel, call).clear(shadow, call.middle())) {
                return false;
            }
            call.glide = glide(vessel, call);
        }
        return true;
    }

    private static Glide glide(Vessel vessel, Call call) {
        Hull hull = vessel.hull;
        return new Glide(
                call.berth,
                vessel.look.length(),
                new Glide.Pose(hull.x() - call.middle(), hull.z(), hull.yaw()),
                hull.aheadX() * hull.ahead(),
                hull.aheadZ() * hull.ahead());
    }

    /** Whether a boat goes back to its berth right now. */
    boolean leads(Vessel vessel) {
        Call call = calls.get(vessel.owner);
        return call != null && call.glide != null;
    }

    /** Whether a boat is far enough from its berth to be on the sea. */
    boolean left(Vessel vessel) {
        Call call = calls.get(vessel.owner);
        return call != null
                && call.glide == null
                && !vessel.moored()
                && call.berth.left(vessel.hull.x() - call.middle(), vessel.hull.z());
    }

    /** Whether the boat has just come to rest at its berth; it is moored from now on. */
    boolean landed(Vessel vessel) {
        Call call = calls.get(vessel.owner);
        if (call == null || call.glide == null || !call.glide.done()) {
            return false;
        }
        call.glide = null;
        vessel.moor();
        world.playSound(vessel.middle(), Sound.BLOCK_WOOD_PLACE, SoundCategory.PLAYERS, 1, 0.7f);
        world.playSound(vessel.middle(), Sound.ITEM_LEAD_TIED, SoundCategory.PLAYERS, 1, 0.9f);
        return true;
    }

    /** What the crew reads instead of the instruments. */
    Optional<String> words(Vessel vessel, boolean captain) {
        if (vessel.moored()) {
            return Optional.of(
                    captain
                            ? "<yellow>W<white>: na morze   <yellow>Shift<white>: wysiadasz"
                            : "<white>Czekacie na kapitana   <yellow>Shift<white>: wysiadasz");
        }
        if (leads(vessel)) {
            return Optional.of("<#6beb6b>Łódka wraca na swoje miejsce");
        }
        return captain
                ? Optional.of(
                        "<yellow>W<white>: prosto za linię <#8fe9ff><b>MORZE</b>   <yellow>Shift<white>: wysiadasz")
                : Optional.empty();
    }
}
