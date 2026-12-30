package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.joml.Vector3f;

/** The splashes of the fish of a {@link Fry} that leap. */
final class Leaps implements Scenery {

    /** Whoever fights so near to the place could take one of these fish for their own, in blocks. */
    private static final double FIGHTS = 32;

    private final Crowd crowd;
    private final Fry fry;

    /** Whether a player fights with a fish now. */
    private final Predicate<Player> fights;

    /** The leap with which every fish was out of the water one tick ago. */
    private final List<Optional<ShoalAct.Leap>> before = new ArrayList<>();

    Leaps(Crowd crowd, Fry fry, Predicate<Player> fights) {
        this.crowd = crowd;
        this.fry = fry;
        this.fights = fights;
        for (int fish = 0; fish < fry.fish(); fish++) {
            before.add(Optional.empty());
        }
    }

    @Override
    public void tick(int age) {
        if (age % (Fry.HUSH / 4) == 0 && crowd.anybody(FIGHTS, fights)) {
            fry.hush(age);
        }
        for (int fish = 0; fish < before.size(); fish++) {
            Optional<ShoalAct.Leap> now = fry.leap(fish, age).filter(leap -> leap.above(age));
            Optional<ShoalAct.Leap> last = before.set(fish, now);
            if (now.isPresent() && last.isEmpty()) {
                splash(now.get().touches(true), 1.5);
            } else if (now.isEmpty() && last.isPresent()) {
                splash(last.get().touches(false), 1.2);
            }
        }
    }

    private void splash(Vector3f at, double pitch) {
        crowd.near(Particle.SPLASH, at, 16, 0.25, 0.05, 0.05);
        crowd.near(Particle.FISHING, at, 4, 0.2, 0.02, 0.05);
        crowd.sound(at, Sound.ENTITY_DOLPHIN_SPLASH, 0.35, pitch);
    }
}
