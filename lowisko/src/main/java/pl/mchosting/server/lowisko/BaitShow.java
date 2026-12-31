package pl.mchosting.server.lowisko;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;
import org.bukkit.Color;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** The crumbs, the bubbles and the sounds of a {@link BaitAct}. */
final class BaitShow implements Scenery {

    private final Crowd crowd;
    private final Patch patch;
    private final Leaps leaps;
    private final Particle.DustOptions crumbs;

    /** Ticks between two handfuls: a wide circle has more of them. */
    private final int every;

    BaitShow(Crowd crowd, BaitAct act, Predicate<Player> fights) {
        this.crowd = crowd;
        this.patch = act.patch;
        leaps = new Leaps(crowd, act.fry, fights);
        crumbs = new Particle.DustOptions(Color.fromRGB(patch.kind().colour), 1);
        every = patch.radius() > 10 ? 3 : 6;
    }

    @Override
    public void tick(int age) {
        leaps.tick(age);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        if (age % every == 0) {
            crowd.near(Particle.DUST, Act.around(random, patch.radius()), 3, 0.4, 0.05, 0, crumbs);
        }
        if (age % 12 == 0) {
            crowd.near(Particle.BUBBLE_POP, Act.around(random, patch.radius()), 4, 0.5, 0.02, 0.01);
            special(random);
        }
        if (age % 45 == 0) {
            crowd.sound(
                    Act.around(random, patch.radius()), Sound.ENTITY_FISH_SWIM, 0.6, 0.9 + random.nextDouble() * 0.4);
        }
    }

    /** Every kind has something of its own. */
    private void special(ThreadLocalRandom random) {
        double reach = patch.radius() - 0.5;
        switch (patch.kind()) {
            case OKRUSZKI -> {}
            case KONFETTI -> crowd.near(Particle.WAX_ON, Act.around(random, reach), 3, 0.8, 0.2, 1);
            case MGIELKA ->
                crowd.near(Particle.CHERRY_LEAVES, Act.around(random, reach).add(0, 1.2f, 0), 2, 0.8, 0.3, 0);
            case KULE ->
                crowd.near(Particle.BUBBLE_COLUMN_UP, Act.around(random, reach).sub(0, 1, 0), 6, 0.2, 0.3, 0.1);
            case HALIBUT -> crowd.near(Particle.GLOW, Act.around(random, reach), 3, 0.8, 0.3, 0.05);
            case MELISA ->
                crowd.near(
                        Particle.TINTED_LEAVES,
                        Act.around(random, reach).add(0, 1.4f, 0),
                        2,
                        0.8,
                        0.3,
                        0,
                        Color.fromRGB(patch.kind().colour));
        }
    }
}
