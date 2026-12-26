package pl.mchosting.server.lowisko;

import org.bukkit.Color;
import org.bukkit.Particle;

/**
 * Flashes high over an event for those who are still far away. They reach farther than the models: those the server only
 * sends for 128 blocks around a player.
 */
final class Beacon implements Scenery {

    private static final int EVERY = 34;
    private static final int[] HEIGHTS = {14, 30, 46};

    private final Crowd crowd;
    private final Color colour;

    Beacon(Crowd crowd, Occasion occasion) {
        this.crowd = crowd;
        this.colour = Color.fromRGB(occasion.colour);
    }

    @Override
    public void tick(int age) {
        // While it is only announced one of them blinks, slowly.
        int step = Math.floorMod(age, age < 0 ? EVERY * 3 : EVERY);
        if (step % 5 == 0 && step / 5 < (age < 0 ? 1 : HEIGHTS.length)) {
            crowd.far(Particle.FLASH, Act.place(0, HEIGHTS[step / 5], 0), colour);
        }
    }
}
