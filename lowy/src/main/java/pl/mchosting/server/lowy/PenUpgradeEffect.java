package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.joml.Matrix4f;

/** A two-second swirl of miniature blocks, ending on the four corner pillars. */
final class PenUpgradeEffect {
    private static final int FRAMES = 20;
    private static final int PIECES = 12;
    private final List<BlockDisplay> pieces = new ArrayList<>(PIECES);
    private final Location center;
    private int frame;

    PenUpgradeEffect(World world, Plot plot, int offsetX, int slots) {
        PenStyle style = PenStyle.forSlots(slots);
        int height = PenUpgrade.upperFloor(slots) ? Plot.UPPER_FLOOR : 0;
        center =
                new Location(world, plot.aisleX() + offsetX + 0.5, Layout.STAND_Y + height + 1.5, plot.middleZ() + 0.5);
        for (int i = 0; i < PIECES; i++) {
            Material material = switch (i % 3) {
                case 0 -> style.accent;
                case 1 -> style.pillar;
                default -> style.floor;
            };
            pieces.add(world.spawn(position(i, 0), BlockDisplay.class, display -> {
                display.setPersistent(false);
                display.addScoreboardTag(Pens.TAG);
                display.setBlock(material.createBlockData());
                display.setBrightness(new Display.Brightness(15, 15));
                display.setTransformationMatrix(new Matrix4f().scale(0.55f).translate(-0.5f, -0.5f, -0.5f));
                display.setTeleportDuration(2);
            }));
        }
        world.playSound(center, Sound.BLOCK_BEACON_ACTIVATE, 0.6f, 1.6f);
    }

    private Location position(int i, double progress) {
        double arc = Math.sin(progress * Math.PI);
        double angle = Math.PI / 4 + i * Math.PI / 2 + (1 - progress) * (Math.PI * 2 + (i / 4) * Math.PI / 6);
        double x = Math.cos(angle);
        double z = Math.sin(angle);
        double radius = (2 + 5 * progress) / Math.max(Math.abs(x), Math.abs(z));
        double rise = 0.5 + arc * (2 + i / 4) + progress * (i / 4);
        return center.clone().add(radius * x, rise, radius * z);
    }

    /** Called every two ticks. Return true when the owner can discard this animation. */
    boolean advance() {
        frame++;
        if (frame > FRAMES) {
            clear();
            center.getWorld().playSound(center, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.2f, 1.2f);
            return true;
        }
        for (int i = 0; i < pieces.size(); i++) {
            Location at = position(i, (double) frame / FRAMES);
            pieces.get(i).teleport(at);
            if (frame == FRAMES) {
                at.getWorld().spawnParticle(Particle.FIREWORK, at, 6, 0.2, 0.3, 0.2, 0.06);
            } else {
                at.getWorld().spawnParticle(Particle.END_ROD, at, 1, 0, 0, 0, 0);
            }
        }
        return false;
    }

    void clear() {
        pieces.forEach(Entity::remove);
        pieces.clear();
    }
}
