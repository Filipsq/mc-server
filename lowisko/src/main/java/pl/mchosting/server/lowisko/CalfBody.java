package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The baby Lewiatan as one player sees it: the body of the little one ({@link GiantBody}) with a head of its own, much too big for
 * it as with all babies, with round eyes that blink (resourcepack/lowisko_dzidzius.py). The head turns by itself.
 */
final class CalfBody {

    /** How many times as big its head is as it would be on a grown one. */
    private static final float HEAD = 1.55f;

    /** From the middle of the model of the head to its neck, in blocks of the model; the numbers are in wielkie.json. */
    private static final Vector3f NECK = new Vector3f(0, -3.36f / 16, (66 - 77.65f) / 16);

    /** Its eyes. */
    enum Eyes {
        OPEN(""),
        SHUT("_mruga"),
        HAPPY("_wesolo");

        private final String model;

        Eyes(String model) {
            this.model = "dzidzius_c0" + model;
        }
    }

    private static final GiantRig RIG = GiantRig.of(Giant.LEWIATAN);
    private static final double SIZE = CalfSwim.LONG / Giant.LEWIATAN.length;

    private final LowiskoPlugin game;
    private final World world;
    private final List<ItemDisplay> parts = new ArrayList<>();
    private Eyes eyes = Eyes.OPEN;

    CalfBody(LowiskoPlugin game, Player player, CalfSwim.Pose pose) {
        this.game = game;
        this.world = player.getWorld();
        List<Transformation> bent = bend(pose);
        for (int i = 0; i < bent.size(); i++) {
            ItemStack model = i == 0
                    ? item(eyes.model)
                    : item("maly_lewiatan_" + RIG.names().get(i));
            Transformation lies = bent.get(i);
            parts.add(world.spawn(place(pose), ItemDisplay.class, display -> {
                display.setPersistent(false);
                display.setVisibleByDefault(false);
                display.setItemStack(model);
                display.setBrightness(new Display.Brightness(15, 15));
                display.setViewRange(1.6f);
                display.setDisplayWidth((float) CalfSwim.LONG * 1.6f);
                display.setDisplayHeight((float) CalfSwim.LONG * 1.6f);
                display.setTransformation(lies);
            }));
        }
        // All of it rides its head: one thing to move instead of seven.
        parts.stream().skip(1).forEach(parts.getFirst()::addPassenger);
        parts.forEach(part -> player.showEntity(game, part));
    }

    private ItemStack item(String model) {
        ItemStack item = new ItemStack(Material.COD);
        if (game.getServer().isResourcePackRequired()) {
            item.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "lowisko/" + model)));
        }
        return item;
    }

    private Location place(CalfSwim.Pose pose) {
        GiantRig.Pose body = pose.body();
        return new Location(world, body.x(), body.y() - CalfSwim.LONG / 2, body.z());
    }

    private static List<Transformation> bend(CalfSwim.Pose pose) {
        List<Matrix4f> bent = RIG.bend(pose.body(), CalfSwim.LONG / 2, SIZE);
        List<Transformation> lies = new ArrayList<>();
        for (int i = 0; i < bent.size(); i++) {
            Matrix4f matrix = bent.get(i);
            float large = (float) (RIG.scale * SIZE);
            if (i == 0) {
                // It grows out of the neck and turns around it.
                matrix.translate(NECK)
                        .rotateY((float) pose.turn())
                        .rotateX((float) -pose.nod())
                        .rotateZ((float) pose.tilt())
                        .scale(HEAD)
                        .translate(new Vector3f(NECK).negate());
                large *= HEAD;
            }
            // As turns and not as a matrix: the game would have to guess them, and turns the wrong way in between.
            lies.add(new Transformation(
                    matrix.getTranslation(new Vector3f()),
                    matrix.getUnnormalizedRotation(new Quaternionf()),
                    new Vector3f(large),
                    new Quaternionf()));
        }
        return lies;
    }

    void look(Eyes now) {
        if (now != eyes) {
            eyes = now;
            parts.getFirst().setItemStack(item(now.model));
        }
    }

    /** Moves it; the game of the player draws everything between. */
    void pose(CalfSwim.Pose pose, int beat) {
        List<Transformation> bent = bend(pose);
        ItemDisplay head = parts.getFirst();
        head.setTeleportDuration(beat);
        head.teleport(place(pose));
        for (int i = 0; i < parts.size(); i++) {
            ItemDisplay part = parts.get(i);
            part.setInterpolationDuration(beat);
            part.setInterpolationDelay(0);
            part.setTransformation(bent.get(i));
        }
    }

    /** True when its piece of the world was put away and took a part along. */
    boolean broken() {
        return parts.stream().anyMatch(ItemDisplay::isDead);
    }

    void remove() {
        parts.forEach(ItemDisplay::remove);
        parts.clear();
    }
}
