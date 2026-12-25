package pl.mchosting.server.legendy;

import org.bukkit.Location;
import org.bukkit.entity.ItemDisplay;
import pl.mchosting.server.legendy.act.Size;

/**
 * The room a companion takes while it walks beside its player or stands there. Companions are behind their player most
 * of the time, and the player's game does not have to draw what is out of sight, if it knows how far that reaches
 * ({@link Plaza#inSight}). It counts from the place of a display upwards, so the displays of a companion do not stand in
 * its middle but at its feet, and draw it that much higher. Pure numbers but for the two ways between the places.
 *
 * @param low how far the displays stand below the middle of the companion, in blocks
 * @param around how far it reaches to every side
 * @param up how far it reaches up from its displays
 */
record CompanionRoom(float low, float around, float up) {
    /** One that nobody has measured: its displays stand in its middle and are always drawn. */
    static final CompanionRoom ANY = new CompanionRoom(0, 0, 0);

    /**
     * @param size as it is shown
     * @param lit whether it shines by itself. The others are as bright as the block their displays are in, so those stay
     *     over the ground.
     */
    static CompanionRoom of(Size size, boolean lit) {
        // Half of the way from one corner to the other: it may turn any way.
        double half = Math.hypot(size.width(), size.length()) / 2;
        double low = Math.max(0, -size.foot() - .1 + (lit ? .2 * half : 0));
        return new CompanionRoom((float) low, (float) (.9 * half + .4 * size.height()), (float)
                (low + size.foot() + size.height() + .4 * half + .3));
    }

    /** The middle of a companion, from where its displays are. */
    Location middle(ItemDisplay display) {
        return display.getLocation().add(0, low, 0);
    }

    /** Where the displays of a companion are, from its middle. */
    Location below(Location middle) {
        return middle.clone().subtract(0, low, 0);
    }

    /** From now on the player's game may leave the companion out when this room is out of sight. */
    void keep(ItemDisplay display) {
        Plaza.inSight(display, around, up);
    }

    /** From now on it is always drawn, wherever it goes. */
    static void leave(ItemDisplay display) {
        Plaza.inSight(display, 0, 0);
    }
}
