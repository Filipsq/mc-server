package pl.mchosting.server.lowisko;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.plugin.Plugin;
import org.joml.Matrix4f;

/** A few signs that jump up from the water, for one player: what a fish in a fight is worth now. */
final class Praise {

    private static final int POPS = 3;
    private static final int STAYS = 13;
    private static final int LEAVES = 6;

    /** How big it is, how big it is for a moment, and how high it flies in blocks. */
    private static final float SIZE = 3;

    private static final float BIGGER = 4.2f;
    private static final float HIGH = 1.5f;

    private final TextDisplay sign;
    private int ticks;

    Praise(Plugin plugin, Player player, Location from, String words, int colour) {
        from.setYaw(0);
        from.setPitch(0);
        sign = from.getWorld().spawn(from, TextDisplay.class, one -> {
            one.setPersistent(false);
            one.setVisibleByDefault(false);
            one.text(Component.text(words, TextColor.color(colour), TextDecoration.BOLD));
            one.setBillboard(Display.Billboard.CENTER);
            one.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            one.setShadowed(true);
            one.setSeeThrough(true);
            one.setBrightness(new Display.Brightness(15, 15));
            one.setTransformationMatrix(new Matrix4f().scale(0.2f));
        });
        player.showEntity(plugin, sign);
    }

    /** False when it is gone. */
    boolean tick() {
        ticks++;
        // The first tick only brings it to the game of the player.
        if (ticks == 2) {
            go(POPS, BIGGER, 0.35f);
        } else if (ticks == 2 + POPS) {
            go(STAYS, SIZE, HIGH);
        } else if (ticks == 2 + POPS + STAYS) {
            go(LEAVES, 0.05f, HIGH + 0.3f);
        } else if (ticks > 2 + POPS + STAYS + LEAVES) {
            remove();
            return false;
        }
        return true;
    }

    private void go(int length, float size, float high) {
        sign.setInterpolationDuration(length);
        sign.setInterpolationDelay(0);
        sign.setTransformationMatrix(new Matrix4f().translation(0, high, 0).scale(size));
    }

    void remove() {
        sign.remove();
    }
}
