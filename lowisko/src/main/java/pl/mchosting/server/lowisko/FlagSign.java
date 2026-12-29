package pl.mchosting.server.lowisko;

import java.util.Objects;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.joml.Matrix4f;

/**
 * What stands over the head of somebody with a black flag, see {@link Theft}: everybody but themselves reads it. On a boat it rides
 * on their seat, so that it keeps up with them however fast they sail.
 */
final class FlagSign {

    /** Blocks above the feet of somebody who stands, and above a seat. */
    private static final float STANDS = 2.75f;

    private static final float SITS = 2.2f;

    private static final float LETTERS = 0.9f;

    /** Ticks in which it follows somebody who walks. */
    private static final int GLIDE = 2;

    private final LowiskoPlugin game;
    private final Player thief;
    private TextDisplay sign;
    private long shown;

    FlagSign(LowiskoPlugin game, Player thief) {
        this.game = game;
        this.thief = thief;
    }

    /** @param left seconds that the flag still flies */
    static String words(long left) {
        return "<#ff5a4f><b>Czarna flaga</b><br><white>jeszcze " + Instruments.clock(left);
    }

    void tick(long left) {
        // In a fight a double stands there, and somebody else sits in the seat.
        if (game.angler(thief).filter(Angler::away).isPresent()) {
            remove();
            return;
        }
        Entity seat = thief.getVehicle() instanceof ItemDisplay ride ? ride : null;
        if (sign == null || sign.isDead() || !Objects.equals(sign.getVehicle(), seat)) {
            remove();
            hang(seat);
        }
        if (seat == null) {
            sign.teleport(feet());
        }
        if (left != shown) {
            shown = left;
            sign.text(Texts.text(words(left)));
        }
    }

    private Location feet() {
        Location at = thief.getLocation();
        at.setYaw(0);
        at.setPitch(0);
        return at;
    }

    private void hang(Entity seat) {
        shown = -1;
        sign = thief.getWorld().spawn(feet(), TextDisplay.class, made -> {
            made.setPersistent(false);
            // Not tilted with the eyes, or it would leave its place over the head.
            made.setBillboard(Display.Billboard.VERTICAL);
            made.setBrightness(new Display.Brightness(15, 15));
            made.setBackgroundColor(Color.fromARGB(130, 12, 10, 16));
            made.setTeleportDuration(GLIDE);
            made.setViewRange(2);
            made.setTransformationMatrix(
                    new Matrix4f().translate(0, seat == null ? STANDS : SITS, 0).scale(LETTERS));
        });
        thief.hideEntity(game, sign);
        if (seat != null) {
            seat.addPassenger(sign);
        }
    }

    void remove() {
        if (sign != null) {
            sign.remove();
            sign = null;
        }
    }
}
