package pl.mchosting.server.lowisko;

import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Color;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.joml.Vector3f;

/** Fire, smoke, powder and the bell of the {@link WreckAct}. */
final class WreckShow implements Scenery {

    private static final Color FLASH = Color.fromRGB(0xFFB060);

    /** Ticks from one stroke of the ship's bell to the next; it falls silent when the ship goes down. */
    private static final int BELL = 96;

    private static final int GOES_DOWN = 8250;

    private final Crowd crowd;
    private final WreckAct act;
    private int burning;
    private int before = Integer.MIN_VALUE;

    WreckShow(Crowd crowd, WreckAct act) {
        this.crowd = crowd;
        this.act = act;
    }

    @Override
    public void tick(int age) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        fires(age, random);
        for (int blast : WreckAct.BLASTS) {
            if (passes(blast, age)) {
                explode(age, blast == WreckAct.MAIN || blast == WreckAct.FORE);
            }
        }
        if (passes(WreckAct.MAIN + 44, age) || passes(WreckAct.FORE + 44, age)) {
            Vector3f at = act.deck(age < WreckAct.FORE ? -20 : 18, 2, 0, age);
            at.y = 0.1f;
            crowd.near(Particle.SPLASH, at, 160, 2.5, 0.3, 0.2);
            crowd.sound(at, Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 2.5, 0.55);
        }
        if (age < GOES_DOWN && Math.floorMod(age, BELL) == 0) {
            crowd.sound(act.deck(0, 12, 12, age), Sound.BLOCK_BELL_USE, 4, 0.62);
        }
        if (Math.floorMod(age, 74) == 0 && age < WreckAct.GONE) {
            crowd.sound(act.deck(0, 5, 0, age), Sound.BLOCK_BARREL_OPEN, 1.6, 0.5);
        }
        if (age > GOES_DOWN && age < WreckAct.GONE + 160) {
            sink(age);
        }
        before = age;
    }

    /** Whether an age has come since the last tick; what was long before somebody came near is left out. */
    private boolean passes(int when, int age) {
        return before < when && when <= age && age - when < 20;
    }

    private void fires(int age, ThreadLocalRandom random) {
        int alive = 0;
        for (int fire = 0; fire < WreckAct.fires(); fire++) {
            var burns = act.fire(fire, age);
            if (burns.isEmpty()) {
                continue;
            }
            alive++;
            Vector3f at = burns.get();
            if ((age + fire * 3) % 9 == 0) {
                // The smoke of a campfire climbs for a long time: it is what one sees from the next island.
                Vector3f from = new Vector3f(at)
                        .add((float) random.nextDouble(-0.6, 0.6), 1.2f, (float) random.nextDouble(-0.6, 0.6));
                crowd.everybody(Particle.CAMPFIRE_SIGNAL_SMOKE, from, Act.place(0.025, 0.13, 0.01));
            }
            if ((age + fire) % 4 == 0) {
                crowd.near(Particle.FLAME, new Vector3f(at).add(0, 0.8f, 0), 2, 0.5, 0.5, 0.03);
            }
            if ((age + fire * 7) % 40 == 0) {
                crowd.near(Particle.LAVA, new Vector3f(at).add(0, 0.6f, 0), 1, 0.3, 0.2, 0);
            }
        }
        if (alive < burning) {
            // The water has reached one more of them.
            Vector3f at = act.deck(0, 5, 10, age);
            at.y = Math.max(0.3f, at.y);
            crowd.near(Particle.CLOUD, at, 30, 1.4, 0.4, 0.06);
            crowd.sound(at, Sound.BLOCK_FIRE_EXTINGUISH, 2, 0.6);
        }
        burning = alive;
        if (alive > 0 && age % 22 == 0) {
            crowd.sound(act.deck(0, 6, 4, age), Sound.BLOCK_FIRE_AMBIENT, 2.2, 0.7 + random.nextDouble() * 0.3);
        }
    }

    private void explode(int age, boolean mast) {
        Vector3f at = act.deck(0, 7, 4, age);
        at.y = Math.max(1, at.y);
        crowd.everybody(Particle.FLASH, at, 1, 0, 0, 0, FLASH);
        crowd.near(Particle.EXPLOSION, at, 9, 2.2, 1.4, 0);
        crowd.everybody(Particle.FLAME, at, 60, 0.6, 0.5, 0.32, null);
        crowd.near(Particle.LAVA, at, 26, 1, 0.6, 0);
        crowd.near(Particle.LARGE_SMOKE, at, 40, 1.4, 1, 0.08);
        crowd.near(Particle.SPLASH, new Vector3f(at.x, 0.1f, at.z), 120, 5, 0.2, 0.2);
        crowd.sound(at, Sound.ENTITY_GENERIC_EXPLODE, 5, 0.65);
        if (mast) {
            crowd.sound(at, Sound.ENTITY_ZOMBIE_BREAK_WOODEN_DOOR, 3, 0.5);
            crowd.sound(at, Sound.BLOCK_WOOD_BREAK, 3, 0.5);
        }
    }

    /** The sea closes over it. */
    private void sink(int age) {
        double wild = Act.rise(age, GOES_DOWN, 9000) * (1 - Act.rise(age, WreckAct.GONE, WreckAct.GONE + 160));
        int drops = (int) (22 * wild);
        if (age % 2 == 0 && drops > 0) {
            crowd.near(Particle.SPLASH, new Vector3f(0, 0.1f, 0), drops, 3.2, 0.1, 0.1);
            crowd.near(Particle.BUBBLE_POP, new Vector3f(0, 0.1f, 0), drops, 2.6, 0.05, 0.05);
        }
        if (age % 10 == 0 && drops > 0) {
            crowd.near(Particle.CLOUD, new Vector3f(0, 0.4f, 0), 6, 2, 0.2, 0.03);
        }
        if (age % 34 == 0) {
            crowd.sound(new Vector3f(), Sound.BLOCK_BUBBLE_COLUMN_WHIRLPOOL_INSIDE, 1.5 + 2 * wild, 0.6);
        }
        if (passes(WreckAct.GONE - 40, age)) {
            crowd.near(Particle.SPLASH, new Vector3f(0, 0.2f, 0), 240, 2, 0.4, 0.4);
            crowd.sound(new Vector3f(), Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 5, 0.5);
            crowd.sound(new Vector3f(), Sound.BLOCK_BELL_RESONATE, 4, 0.6);
        }
    }
}
