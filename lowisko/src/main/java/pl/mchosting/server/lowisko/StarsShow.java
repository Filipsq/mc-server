package pl.mchosting.server.lowisko;

import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Color;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.joml.Vector3f;

/** Sparks and bells of the {@link StarsAct}: every star whistles down and plays three notes when it lands. */
final class StarsShow implements Scenery {

    private static final Color LIGHT = Color.fromRGB(0xD9C2FF);

    /** Notes of the key all our sounds are in, D major, as the pitch of a note block, and what a star plays of them. */
    private static final double[] SCALE = {0.794, 0.891, 1, 1.189, 1.335, 1.587, 1.782, 2};

    private static final int[][] TUNES = {{5, 4, 2}, {6, 5, 3}, {7, 5, 4}, {4, 3, 0}, {7, 6, 5}};

    /** Ticks between two of its notes. */
    private static final int NOTE = 4;

    private final Crowd crowd;
    private final Almanac.Entry entry;
    private int before = Integer.MIN_VALUE;

    StarsShow(Crowd crowd, Almanac.Entry entry) {
        this.crowd = crowd;
        this.entry = entry;
    }

    @Override
    public void tick(int age) {
        for (Stars.Star star : Stars.seen(entry, age / 20.0)) {
            Vector3f at = Act.place(
                    star.x() - entry.spot().x(), 0.1, star.z() - entry.spot().z());
            int lands = (int) Math.round(star.lands() * 20);
            if (passes(lands - 22, age)) {
                crowd.sound(new Vector3f(at).add(0, 14, 0), Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 2.5, 0.55);
            }
            if (passes(lands, age)) {
                lands(at);
            }
            int[] tune = TUNES[(int) (star.number() % TUNES.length)];
            for (int note = 0; note < tune.length; note++) {
                if (passes(lands + note * NOTE, age)) {
                    crowd.sound(at, Sound.BLOCK_NOTE_BLOCK_CHIME, 3, SCALE[tune[note]]);
                    crowd.sound(at, Sound.BLOCK_NOTE_BLOCK_BELL, 2, SCALE[tune[note]]);
                }
            }
            double light = star.light(age / 20.0);
            if (light > 0 && (age + star.number() * 3) % 5 == 0) {
                shimmer(at, light);
            }
        }
        if (age % 100 == 0) {
            crowd.sound(Act.place(0, 12, 0), Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 2.5, 0.63);
        }
        before = age;
    }

    private boolean passes(int when, int age) {
        return before < when && when <= age && age - when < 10;
    }

    private void lands(Vector3f at) {
        crowd.everybody(Particle.FLASH, new Vector3f(at).add(0, 1, 0), 1, 0, 0, 0, LIGHT);
        crowd.near(Particle.SPLASH, at, 90, 1.3, 0.2, 0.2);
        crowd.near(Particle.END_ROD, new Vector3f(at).add(0, 0.6f, 0), 46, 0.3, 0.2, 0.16);
        crowd.near(Particle.FIREWORK, at, 30, 0.5, 0.2, 0.14);
        crowd.sound(at, Sound.ENTITY_GENERIC_SPLASH, 1.4, 0.8);
        crowd.sound(at, Sound.BLOCK_AMETHYST_CLUSTER_BREAK, 2, 0.7);
    }

    /** Light climbs from its rim. */
    private void shimmer(Vector3f at, double light) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double angle = random.nextDouble(2 * Math.PI);
        Vector3f rim = Act.place(Math.sin(angle) * Stars.WIDE, 0.1, Math.cos(angle) * Stars.WIDE)
                .add(at);
        crowd.near(Particle.END_ROD, rim, Act.place(0, 0.03 + 0.06 * light, 0));
    }
}
