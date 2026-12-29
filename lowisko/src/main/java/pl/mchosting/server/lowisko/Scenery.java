package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * What players see and hear of something on the water: an event, birds, groundbait or a stolen fish. It is made when the first of them comes
 * near and taken away when nobody is there any more or it is over, so it has to be able to begin at any age.
 */
interface Scenery {

    /**
     * Every tick while somebody is near.
     *
     * @param age ticks since it began, below 0 while an event is only announced
     */
    void tick(int age);

    /** Takes everything out of the world again. */
    default void remove() {}

    /** An event, with the light that calls everybody to it. */
    static Scenery of(LowiskoPlugin game, World world, Almanac.Entry entry) {
        return of(game, world, entry.spot().x(), entry.spot().z(), Act.of(entry), Optional.of(entry.occasion()));
    }

    /** Anything else around a place. */
    static Scenery of(LowiskoPlugin game, World world, double x, double z, Act act) {
        return of(game, world, x, z, act, Optional.empty());
    }

    private static Scenery of(
            LowiskoPlugin game, World world, double x, double z, Act act, Optional<Occasion> occasion) {
        Crowd crowd = new Crowd(world, x, z);
        Predicate<Player> fights =
                player -> game.angler(player).filter(Angler::away).isPresent();
        List<Scenery> parts = new ArrayList<>();
        if (game.getServer().isResourcePackRequired()) {
            parts.add(new Cast(world, x, z, act));
        }
        parts.add(crowd);
        occasion.ifPresent(kind -> parts.add(new Beacon(crowd, kind)));
        parts.add(
                switch (act) {
                    case ShoalAct shoal -> new ShoalShow(crowd, shoal);
                    case WreckAct wreck -> new WreckShow(crowd, wreck);
                    case StarsAct stars -> new StarsShow(crowd, stars.entry);
                    case WhirlAct whirl -> new WhirlShow(game, world, crowd, whirl.spot);
                    case FlockAct flock -> new FlockShow(crowd, flock, fights);
                    case BaitAct bait -> new BaitShow(crowd, bait, fights);
                    case BootyAct booty -> new BootyShow(world, crowd, booty);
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
