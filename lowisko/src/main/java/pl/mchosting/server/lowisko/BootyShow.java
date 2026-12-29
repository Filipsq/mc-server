package pl.mchosting.server.lowisko;

import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The splashing and the sparks of a {@link BootyAct}, and above it the words that everybody can have the fish. */
final class BootyShow implements Scenery {

    /** Blocks above the water. */
    private static final double HIGH = 1.7;

    private static final float LETTERS = 1.25f;

    /** The words come when the ring is there. */
    private static final int OPENS = 8;

    /** With so few seconds left they can be heard. */
    private static final int LAST = 5;

    private final World world;
    private final Crowd crowd;
    private final BootyAct act;
    private TextDisplay words;
    private int shown = -1;

    BootyShow(World world, Crowd crowd, BootyAct act) {
        this.world = world;
        this.crowd = crowd;
        this.act = act;
    }

    /** What stands above it with so many seconds left. */
    static String words(int seconds) {
        return "<#ffe14a><b>Kto pierwszy?</b><br><white>" + seconds + " s";
    }

    @Override
    public void tick(int age) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Vector3f fish = act.pose(1, age).map(Act.Pose::at).orElseGet(Vector3f::new);
        if (age < Booty.FLIES) {
            crowd.near(Particle.FALLING_WATER, fish, 3, 0.25, 0.2, 0);
        } else if (age == Booty.FLIES) {
            crowd.near(Particle.SPLASH, new Vector3f(fish.x, 0.05f, fish.z), 60, 0.5, 0.1, 0.2);
            crowd.near(Particle.FISHING, new Vector3f(fish.x, 0.05f, fish.z), 20, 0.4, 0.02, 0.08);
            crowd.sound(fish, Sound.ENTITY_DOLPHIN_SPLASH, 1.2, 1.1);
        } else if (age < Booty.OVER) {
            splashes(age, new Vector3f(fish.x, 0.05f, fish.z), random);
        } else if (age == Booty.OVER) {
            crowd.near(Particle.SPLASH, new Vector3f(fish.x, 0.05f, fish.z), 30, 0.3, 0.05, 0.1);
            crowd.near(Particle.BUBBLE_POP, new Vector3f(fish.x, 0.05f, fish.z), 20, 0.4, 0.02, 0.02);
            crowd.sound(fish, Sound.ENTITY_DOLPHIN_SPLASH, 0.8, 0.8);
        }
        counts(age);
    }

    private void splashes(int age, Vector3f at, ThreadLocalRandom random) {
        if (age % 4 == 0) {
            crowd.near(Particle.SPLASH, at, 5, 0.4, 0.05, 0.05);
        }
        if (age % 6 == 0) {
            double angle = random.nextDouble() * 2 * Math.PI;
            crowd.near(
                    Particle.WAX_ON,
                    Act.place(Math.sin(angle) * Booty.RING, 0.2, Math.cos(angle) * Booty.RING),
                    2,
                    0.1,
                    0.1,
                    1);
        }
        if (age % 15 == 0) {
            crowd.sound(at, Sound.ENTITY_FISH_SWIM, 0.8, 1 + random.nextDouble() * 0.3);
        }
    }

    private void counts(int age) {
        int seconds = act.booty.seconds(act.booty.begins() + age);
        if (age < OPENS || age >= Booty.OVER) {
            hide();
        } else if (seconds != shown) {
            shown = seconds;
            if (words == null) {
                Location at = crowd.at(Act.place(0, HIGH, 0));
                words = world.spawn(at, TextDisplay.class, made -> {
                    made.setPersistent(false);
                    made.setBillboard(Display.Billboard.CENTER);
                    // The cabin of a boat may be in the way.
                    made.setSeeThrough(true);
                    made.setBrightness(new Display.Brightness(15, 15));
                    made.setBackgroundColor(Color.fromARGB(120, 14, 18, 36));
                    made.setTransformationMatrix(new Matrix4f().scale(LETTERS));
                    made.setViewRange(1);
                });
            }
            words.text(Texts.text(words(seconds)));
            if (seconds <= LAST) {
                crowd.sound(new Vector3f(), Sound.BLOCK_NOTE_BLOCK_HAT, 0.7, 1.6 - 0.1 * seconds);
            }
        }
    }

    private void hide() {
        if (words != null) {
            words.remove();
            words = null;
        }
    }

    @Override
    public void remove() {
        hide();
    }
}
