package pl.mchosting.server.lowisko;

import java.util.List;
import org.bukkit.Location;
import org.bukkit.Particle;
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
 * Lewiatan with the boat of the captain on the head, keel up, like a cap. Only the player who is being taught sees it. The boat is the
 * hull of the rowing boat, so it needs no model of its own.
 */
final class CaptainBeast {

    /** So many times as long as the one in the Abyss. */
    static final double SIZE = 2.5;

    /** Where the boat sits on the head: up and to the nose, in blocks of the model of the head, and how much it is tipped. */
    private static final float UP = 1.05f;

    private static final float AHEAD = -0.15f;
    private static final float TIPPED = 0.16f;

    /** How big the boat is for a beast of the usual length; the hull of a rowing boat is 1.8 times its model. */
    private static final double CAP = 1.3;

    /** Its hull and its trim: nothing else out there is red. */
    private static final List<Integer> COLOURS = List.of(0xD8402F, 0xF6E7C8);

    private final Player player;
    private final World world;
    private final double size;
    private final double half;
    private final boolean across;
    private final GiantBody body;
    private final ItemDisplay cap;

    /** @param across whether the boat lies across the head like the hat of an admiral: from the front it would only be a cone */
    CaptainBeast(LowiskoPlugin game, Player player, GiantRig.Pose pose, double size, boolean across) {
        this.player = player;
        this.world = player.getWorld();
        this.size = size;
        this.across = across;
        this.half = Giant.LEWIATAN.length * size / 2;
        this.body = new GiantBody(game, world, Giant.LEWIATAN, pose, GiantBody.Look.BRIGHT, false, size);
        body.forAll(false);
        body.show(player, true);
        this.cap = world.spawn(place(pose), ItemDisplay.class, display -> {
            display.setPersistent(false);
            display.setVisibleByDefault(false);
            ItemStack boat = Vessel.item(game, "lodka_lodz_kadlub");
            Vessel.colour(boat, COLOURS);
            display.setItemStack(boat);
            display.setBrightness(new Display.Brightness(15, 15));
            display.setViewRange(2);
            display.setDisplayWidth((float) half * 2.6f);
            display.setDisplayHeight((float) half * 2);
            display.setTransformation(sits(pose));
        });
        player.showEntity(game, cap);
    }

    private Location place(GiantRig.Pose pose) {
        return new Location(world, pose.x(), pose.y() - half, pose.z());
    }

    private Transformation sits(GiantRig.Pose pose) {
        List<Matrix4f> bent = GiantRig.of(Giant.LEWIATAN).bend(pose, half, size);
        Matrix4f head = new Matrix4f(bent.getFirst())
                .translate(0, UP, AHEAD)
                .rotateZ((float) Math.PI + (across ? TIPPED : 0))
                .rotateY(across ? (float) Math.PI / 2 : 0);
        return new Transformation(
                head.getTranslation(new Vector3f()),
                head.getUnnormalizedRotation(new Quaternionf()),
                new Vector3f((float) (CAP * size)),
                new Quaternionf());
    }

    /** How a beast has to lie that holds its head over a place and looks along {@code heading}: like a snake that rises. */
    static GiantRig.Pose rears(double x, double y, double z, double heading, double roll, double swim, double size) {
        // The head is so far ahead of the middle and over it.
        double ahead = 6.8 * size;
        return new GiantRig.Pose(
                x - Math.sin(heading) * ahead,
                y - 0.3 * size,
                z - Math.cos(heading) * ahead,
                heading,
                1,
                roll,
                1,
                swim,
                0.7);
    }

    /** Where its head is. */
    Location head(GiantRig.Pose pose) {
        Vector3f at =
                GiantRig.of(Giant.LEWIATAN).bend(pose, half, size).getFirst().getTranslation(new Vector3f());
        return place(pose).add(at.x, at.y, at.z);
    }

    /** Moves it; the game of the player draws everything between. */
    void pose(GiantRig.Pose pose, int beat) {
        body.pose(pose, beat);
        cap.setTeleportDuration(beat);
        cap.teleport(place(pose));
        cap.setInterpolationDuration(beat);
        cap.setInterpolationDelay(0);
        cap.setTransformation(sits(pose));
    }

    /** Water runs down from it. */
    void drips(GiantRig.Pose pose, int much) {
        Location head = head(pose);
        player.spawnParticle(Particle.FALLING_WATER, head, much, size * 1.3, size * 0.8, size * 1.3, 0, null, true);
        player.spawnParticle(Particle.SPLASH, head, much / 2, size * 1.2, size * 0.8, size * 1.2, 0, null, true);
    }

    void remove() {
        body.remove();
        cap.remove();
    }
}
