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
    private final Particle trail;
    private int frame;

    PenUpgradeEffect(World world, Plot plot, int offsetX, int slots) {
        PenStyle style = PenStyle.forSlots(slots);
        trail = switch (style) {
            case LAKA, LAS -> Particle.HAPPY_VILLAGER;
            case SAD -> Particle.CHERRY_LEAVES;
            case BURSZTYN -> Particle.WAX_ON;
            case MORZE -> Particle.GLOW;
            case LOD -> Particle.SNOWFLAKE;
            case OGIEN -> Particle.SMALL_FLAME;
            case KRYSZTAL -> Particle.END_ROD;
            case KOSMOS -> Particle.REVERSE_PORTAL;
            case AURORA -> Particle.TOTEM_OF_UNDYING;
        };
        int height = PenUpgrade.upperFloor(slots) ? Plot.UPPER_FLOOR : 0;
        center =
                new Location(world, plot.aisleX() + offsetX + 0.5, Layout.STAND_Y + height + 1.5, plot.middleZ() + 0.5);
        for (int i = 0; i < PIECES; i++) {
            Material material = switch (i % 3) {
                case 0 -> style.accent;
                case 1 -> style.pillar;
                default -> style.floor;
            };
            float scale = 0.78f - 0.16f * (i / 4);
            pieces.add(world.spawn(position(i, 0), BlockDisplay.class, display -> {
                display.setPersistent(false);
                display.addScoreboardTag(Pens.TAG);
                display.setBlock(material.createBlockData());
                display.setBrightness(new Display.Brightness(15, 15));
                display.setTransformationMatrix(new Matrix4f().scale(scale).translate(-0.5f, -0.5f, -0.5f));
                display.setTeleportDuration(2);
            }));
        }
        world.playSound(center, Sound.BLOCK_BEACON_ACTIVATE, 0.6f, 1.6f);
    }

    private Location position(int i, double progress) {
        // Three ribbons wind tightly upwards, then fan out and settle above the towers.
        int ribbon = i / 4;
        double remaining = 1 - progress;
        double spin = remaining * remaining * (Math.PI * 3 + ribbon * Math.PI / 6);
        double angle = Math.PI / 4 + i * Math.PI / 2 + spin;
        double spread = progress * progress * (3 - 2 * progress);
        double x = Math.cos(angle);
        double z = Math.sin(angle);
        double edge = (Plot.WIDTH / 2) / Math.max(Math.abs(x), Math.abs(z));
        double radius = 1.8 + (edge - 1.8) * spread;
        double rise = 0.4 + ribbon * 0.7 + 3.7 * progress + 2.8 * Math.sin(progress * Math.PI);
        Location at = center.clone().add(radius * x, rise, radius * z);
        at.setYaw((float) Math.toDegrees(-spin));
        at.setPitch((float) (75 * Math.sin(angle * 2)));
        return at;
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
                at.getWorld().spawnParticle(i % 3 == 0 ? Particle.END_ROD : trail, at, 1, 0, 0, 0, 0);
            }
        }
        return false;
    }

    void clear() {
        pieces.forEach(Entity::remove);
        pieces.clear();
    }
}
