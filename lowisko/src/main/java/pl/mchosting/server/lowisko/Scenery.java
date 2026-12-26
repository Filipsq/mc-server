package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.World;

/**
 * What players see and hear of one event. {@link Occasions} makes it when the first of them comes near and takes it away
 * when nobody is there any more or the event is over, so it has to be able to begin at any age.
 */
interface Scenery {

    /**
     * Every tick while somebody is near.
     *
     * @param age ticks since the event began, below 0 while it is only announced
     */
    void tick(int age);

    /** Takes everything out of the world again. */
    default void remove() {}

    static Scenery of(LowiskoPlugin game, World world, Almanac.Entry entry) {
        Act act = Act.of(entry);
        Crowd crowd = new Crowd(world, entry.spot());
        List<Scenery> parts = new ArrayList<>();
        if (game.getServer().isResourcePackRequired()) {
            parts.add(new Cast(world, entry.spot(), act));
        }
        parts.add(crowd);
        parts.add(new Beacon(crowd, entry.occasion()));
        parts.add(
                switch (act) {
                    case ShoalAct shoal -> new ShoalShow(crowd, shoal);
                    case WreckAct wreck -> new WreckShow(crowd, wreck);
                    case StarsAct stars -> new StarsShow(crowd, entry);
                    case WhirlAct whirl -> new WhirlShow(game, world, crowd, entry.spot());
                });
        return new Scenery() {
            @Override
            public void tick(int age) {
                parts.forEach(part -> part.tick(age));
            }

            @Override
            public void remove() {
                parts.forEach(Scenery::remove);
            }
        };
    }
}
