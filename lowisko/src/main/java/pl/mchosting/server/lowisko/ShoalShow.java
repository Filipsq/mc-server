package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Color;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.joml.Vector3f;

/** The water, the glitter and the sounds of the {@link ShoalAct}. */
final class ShoalShow implements Scenery {

    private static final Particle.DustOptions GOLD = new Particle.DustOptions(Color.fromRGB(0xFFC93C), 1.1f);

    private final Crowd crowd;
    private final ShoalAct act;

    /** The leap every fish was in one tick ago. */
    private final List<Optional<ShoalAct.Leap>> before = new ArrayList<>();

    ShoalShow(Crowd crowd, ShoalAct act) {
        this.crowd = crowd;
        this.act = act;
        ShoalAct.LEAPERS.forEach(fish -> before.add(Optional.empty()));
    }

    @Override
    public void tick(int age) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int fish = 0; fish < before.size(); fish++) {
            Optional<ShoalAct.Leap> now = act.leap(fish, age);
            Optional<ShoalAct.Leap> last = before.set(fish, now);
            boolean mother = fish == ShoalAct.MOTHER;
            if (now.isPresent() && last.isEmpty()) {
                splash(now.get().touches(true), mother, 1.1);
            } else if (now.isEmpty() && last.isPresent()) {
                splash(last.get().touches(false), mother, 0.8);
            }
            if (now.isPresent() && age % 2 == 0) {
                Vector3f at = now.get().pose(age, false).orElseThrow().at();
                crowd.near(Particle.DUST, at, mother ? 6 : 2, mother ? 1.6 : 0.4, mother ? 1 : 0.3, 0, GOLD);
                crowd.near(Particle.FALLING_WATER, at, mother ? 8 : 2, mother ? 1.6 : 0.4, 0.2, 0);
            }
        }
        double here = ShoalAct.here(age);
        for (int i = 0; i < 3; i++) {
            if (random.nextDouble() < here) {
                crowd.near(Particle.WAX_ON, water(random, 23), 1, 0.3, 0, 0.5);
            }
        }
        if (age % 4 == 0) {
            crowd.near(Particle.BUBBLE_POP, water(random, 12), 3, 0.8, 0.02, 0.01);
        }
        if (age % 3 == 0 && random.nextDouble() < here) {
            // The backs of the little ones stir the water.
            crowd.near(Particle.SPLASH, water(random, 12), 5, 0.7, 0.05, 0);
        }
        if (age % 26 == 0) {
            crowd.sound(
                    water(random, 10), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.5 + here, 0.9 + random.nextDouble() * 0.6);
        }
        if (age % 37 == 0) {
            crowd.sound(water(random, 10), Sound.ENTITY_FISH_SWIM, 0.4 + here, 0.7 + random.nextDouble() * 0.4);
        }
        if (age % 110 == 0) {
            crowd.sound(
                    water(random, 12).add(0, 9, 0), Sound.ENTITY_PARROT_AMBIENT, 1.2, 1.7 + random.nextDouble() * 0.2);
        }
    }

    private static Vector3f water(ThreadLocalRandom random, double reach) {
        double angle = random.nextDouble(2 * Math.PI);
        double away = reach * Math.sqrt(random.nextDouble());
        return Act.place(Math.sin(angle) * away, 0.08, Math.cos(angle) * away);
    }

    private void splash(Vector3f at, boolean mother, double pitch) {
        if (mother) {
            crowd.everybody(Particle.SPLASH, at, 160, 2.2, 0.4, 0.3, null);
            crowd.everybody(Particle.FIREWORK, at, 40, 1.2, 0.3, 0.22, null);
            crowd.sound(at, Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 3.5, 0.6 * pitch);
            crowd.sound(at, Sound.BLOCK_BELL_RESONATE, 2, 1.3);
        } else {
            crowd.near(Particle.SPLASH, at, 34, 0.5, 0.1, 0.1);
            crowd.near(Particle.FISHING, at, 6, 0.4, 0.02, 0.08);
            crowd.sound(at, Sound.ENTITY_DOLPHIN_SPLASH, 0.9, pitch * 1.2);
        }
    }
}
