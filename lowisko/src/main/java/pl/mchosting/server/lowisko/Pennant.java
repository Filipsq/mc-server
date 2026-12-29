package pl.mchosting.server.lowisko;

import java.util.EnumSet;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A float with a tall little flag, only for the eyes of its angler. From a ship with high sides nobody sees the water beside it, and so
 * neither a float nor a bite: the flag stands above the side, and it ducks when something pulls at the hook.
 */
final class Pennant {

    /** From their helm the side hides the place where a float lands, in more than half of all directions. */
    private static final Set<Boat> HIGH = EnumSet.of(
            Boat.KUTER, Boat.SMOCZA, Boat.PAROWIEC, Boat.TRAWLER, Boat.FREGATA, Boat.SCIGACZ, Boat.PIRACKI, Boat.WIDMO);

    private static final float SIZE = 1.7f;

    /** The model floats with its 13th cube below the middle in the water: so high is its middle, in blocks. */
    private static final float MIDDLE = 13 * SIZE / 16;

    /** How far it goes under with a fish on the hook, in blocks, and how far it is thrown from side to side, in radians. */
    private static final double DUCKS = 0.6;

    private static final double SHAKES = 0.34;

    private static final int BEAT = 2;
    private static final int SMOOTH = 3;

    private final ItemDisplay pole;
    private double pull;
    private int ticks;

    Pennant(LowiskoPlugin game, Player player, Location hook) {
        pole = hook.getWorld().spawn(flat(hook), ItemDisplay.class, one -> {
            one.setPersistent(false);
            one.setVisibleByDefault(false);
            one.setItemStack(Vessel.item(game, "splawik_flaga"));
            // Its broad side is always turned to the angler.
            one.setBillboard(Display.Billboard.VERTICAL);
            one.setBrightness(new Display.Brightness(15, 15));
            one.setTeleportDuration(SMOOTH);
            one.setInterpolationDuration(SMOOTH);
            one.setTransformation(pose());
        });
        player.showEntity(game, pole);
    }

    static boolean needed(Boat boat) {
        return HIGH.contains(boat);
    }

    private static Location flat(Location hook) {
        return new Location(hook.getWorld(), hook.getX(), hook.getY(), hook.getZ());
    }

    /**
     * One tick on the water.
     *
     * @param pulled whether something has the hook in its mouth
     */
    void tick(Location hook, boolean pulled) {
        ticks++;
        pull += ((pulled ? 1 : 0) - pull) * 0.35;
        if (ticks % BEAT == 0) {
            pole.teleport(flat(hook));
            pole.setInterpolationDelay(0);
            pole.setTransformation(pose());
        }
    }

    private Transformation pose() {
        double side = 0.07 * Math.sin(ticks * 0.09) + 0.04 * Math.sin(ticks * 0.17 + 1);
        double ahead = 0.05 * Math.sin(ticks * 0.07 + 2);
        // The wind turns the cloth a little to and fro.
        double wind = 0.3 * Math.sin(ticks * 0.11);
        return new Transformation(
                new Vector3f(0, (float) (MIDDLE - DUCKS * pull * (1 + 0.35 * Math.sin(ticks * 0.8))), 0),
                new Quaternionf()
                        .rotateZ((float) (side + SHAKES * pull * Math.sin(ticks * 0.7)))
                        .rotateX((float) ahead)
                        .rotateY((float) wind),
                new Vector3f(SIZE),
                new Quaternionf());
    }

    void remove() {
        pole.remove();
    }
}
