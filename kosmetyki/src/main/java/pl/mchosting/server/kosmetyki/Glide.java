package pl.mchosting.server.kosmetyki;

import org.bukkit.entity.Display;
import org.bukkit.util.Transformation;

/** Sends displays on their way: the players' games move them there evenly. */
final class Glide {

    private Glide() {}

    /**
     * Sends a display to a pose, on its way for this many ticks. Nothing happens to one that is there, or on its way there
     * already: the server tells the games only what changed, which would be the start of the move alone, and a game that
     * hears of a new start plays the last move again. The display would jump back and forth for as long as it rests.
     */
    static void to(Display display, Transformation pose, int ticks) {
        if (pose.equals(display.getTransformation())) {
            return;
        }
        display.setInterpolationDelay(0);
        display.setInterpolationDuration(ticks);
        display.setTransformation(pose);
    }
}
