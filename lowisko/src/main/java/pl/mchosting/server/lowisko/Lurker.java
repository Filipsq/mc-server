package pl.mchosting.server.lowisko;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * The fish at the float of one angler, as its {@link Shade} and only for their eyes: it comes to the hook, pulls at it as long as the
 * simple bar is there, and swims away if nobody holds it.
 */
final class Lurker {

    /** How deep the hook hangs with a fish on it, and how much higher when the fish is almost out. */
    private static final double HOOK = 1.2;

    private static final double LIFTS = 0.6;

    /** How deep it is when it is first seen, and where it goes in the end. */
    private static final double FIRST = 2.7;

    private static final double LAST = 3.2;

    /** How far it turns away from the angler while it pulls: so one sees its side. */
    private static final double SIDEWAYS = 1.15;

    /** Ticks in which it swims away, and the blocks that it swims in the last of them. */
    private static final int LEAVES = 30;

    private static final double FAST = 0.3;

    private static final int BEAT = 2;
    private static final int SMOOTH = 3;

    private final Shade shade;
    private final Vector ahead;
    private final double reach;
    private final boolean spins;

    /** Where its mouth is. */
    private double x;

    private double z;
    private double deep = FIRST;
    private double heading;
    private double wild = 0.3;
    private double beat;
    private double way;
    private int ticks;
    private int leaves;

    /**
     * @param mouth where it is seen first
     * @param ahead the way from the angler to the float, one block long and flat
     * @param hook where it swims
     */
    Lurker(LowiskoPlugin game, Player player, Fish fish, Location mouth, Vector ahead, Location hook) {
        this.ahead = ahead;
        this.reach = Shade.reach(fish);
        this.spins = fish.species().spins();
        this.x = mouth.getX();
        this.z = mouth.getZ();
        this.heading = towards(hook.getX() - x, hook.getZ() - z);
        this.shade = new Shade(game, mouth.getWorld(), fish, x, z, ahead, SMOOTH);
        shade.onlyFor(game, player);
    }

    /** Blocks below the water where the hook is, when so much of the way is done. */
    static double hangs(double progress) {
        return HOOK - LIFTS * progress;
    }

    private static double towards(double x, double z) {
        return Math.atan2(-x, z);
    }

    /**
     * It comes nearer.
     *
     * @param near from 0 to 1, when it is there
     */
    void comes(Location mouth, Location hook, double near) {
        x = mouth.getX();
        z = mouth.getZ();
        deep = FIRST + (HOOK - FIRST) * near;
        look(towards(hook.getX() - x, hook.getZ() - z), 0.3);
        swim(0.45);
    }

    /** It has the hook in its mouth and wants to get away with it. */
    void pulls(Location hook, double progress) {
        double right = (hook.getX() - x) * -ahead.getZ() + (hook.getZ() - z) * ahead.getX();
        way += (Math.clamp(right * -9, -1, 1) - way) * 0.2;
        x = hook.getX();
        z = hook.getZ();
        deep += (hangs(progress) - deep) * 0.2;
        look(Math.atan2(ahead.getX(), -ahead.getZ()) + SIDEWAYS * (way < 0 ? way - 0.3 : way + 0.3) / 1.3, 0.2);
        swim(1);
    }

    /** From now on it swims away. */
    void leaves() {
        leaves = Math.max(leaves, 1);
    }

    /** One tick on its way back to the deep; false when it is gone. */
    boolean tick() {
        if (leaves == 0) {
            return true;
        }
        if (++leaves > LEAVES) {
            remove();
            return false;
        }
        double speed = FAST * Math.min(1, leaves / 10.0);
        x -= Math.sin(heading) * speed;
        z += Math.cos(heading) * speed;
        deep += (LAST - deep) * 0.09;
        look(Math.atan2(-ahead.getX(), ahead.getZ()), 0.12);
        swim(1);
        return true;
    }

    private void look(double where, double soft) {
        heading += Lens.turn((float) Math.toDegrees(heading), (float) Math.toDegrees(where)) * Math.PI / 180 * soft;
    }

    private void swim(double goal) {
        wild += (goal - wild) * 0.2;
        beat += 0.25 + wild * 0.75;
        if (ticks++ % BEAT == 0) {
            double wag = spins ? beat * 0.6 : Math.sin(beat) * (0.25 + 0.35 * wild);
            shade.pose(
                    x + Math.sin(heading) * reach,
                    z - Math.cos(heading) * reach,
                    deep,
                    heading,
                    0,
                    Math.sin(beat * 0.5) * 0.15 * wild,
                    wag);
        }
    }

    void remove() {
        shade.remove();
    }
}
