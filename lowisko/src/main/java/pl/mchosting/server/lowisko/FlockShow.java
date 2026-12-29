package pl.mchosting.server.lowisko;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.joml.Vector3f;

/** What is heard of the {@link FlockAct}, and the water the birds and the fish stir. */
final class FlockShow implements Scenery {

    private final Crowd crowd;
    private final FlockAct act;
    private final Leaps leaps;

    FlockShow(Crowd crowd, FlockAct act, Predicate<Player> fights) {
        this.crowd = crowd;
        this.act = act;
        leaps = new Leaps(crowd, act.fry, fights);
    }

    @Override
    public void tick(int age) {
        leaps.tick(age);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int gull = 0; gull < FlockAct.GULLS; gull++) {
            double now = FlockAct.dive(gull, age);
            if (now >= 0.5 && FlockAct.dive(gull, age - 1) < 0.5) {
                Vector3f at = act.glides(gull, age);
                at.y = 0.05f;
                crowd.near(Particle.SPLASH, at, 26, 0.3, 0.1, 0.1);
                crowd.sound(at, Sound.ENTITY_GENERIC_SPLASH, 0.5, 1.6);
            }
        }
        if (age % 52 == 0) {
            // A bird calls from where it is, so that one hears the side to sail to.
            Vector3f at = act.glides(random.nextInt(FlockAct.GULLS), age);
            crowd.sound(at, Sound.ENTITY_PARROT_AMBIENT, 3.2, 1.75 + random.nextDouble() * 0.2);
        }
        if (age % 9 == 0) {
            crowd.near(Particle.BUBBLE_POP, Act.around(random, Flock.REACH - 2), 3, 0.6, 0.02, 0.01);
        }
    }
}
