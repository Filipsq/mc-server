package pl.mchosting.server.lowisko;

import java.util.EnumSet;
import java.util.Set;
import org.bukkit.entity.Player;

/** The fight in a green field can be heard: the reel, the fish leaving and coming back, and that it is about to dash. */
final class ReelSounds {

    /** What has just happened to the fish and is worth to be seen, too. */
    enum Event {
        WARNS,
        FREEZES,
        /** The line would have torn, but it is made of obsidian. */
        HOLDS
    }

    private boolean wasInside = true;
    private boolean wasNervous;
    private boolean wasFrozen;
    private boolean wasSaved;

    /** One tick of the fight, as soon as it has begun. */
    Set<Event> tick(Player player, Reel reel, int ticks) {
        Set<Event> events = EnumSet.noneOf(Event.class);
        boolean inside = reel.inside();
        if (inside != wasInside) {
            if (inside) {
                Sounds.back(player);
            } else {
                Sounds.away(player);
            }
        } else if (inside && ticks % 3 == 0) {
            Sounds.click(player, reel.progress());
        } else if (!inside && ticks % 6 == 0) {
            Sounds.slack(player);
        }
        if (reel.nervous() && !wasNervous) {
            Sounds.warn(player);
            events.add(Event.WARNS);
        }
        if (reel.frozen() && !wasFrozen) {
            Sounds.frost(player);
            events.add(Event.FREEZES);
        }
        if (reel.saved() && !wasSaved) {
            Sounds.holds(player);
            events.add(Event.HOLDS);
        }
        wasFrozen = reel.frozen();
        wasSaved = reel.saved();
        wasInside = inside;
        wasNervous = reel.nervous();
        return events;
    }
}
