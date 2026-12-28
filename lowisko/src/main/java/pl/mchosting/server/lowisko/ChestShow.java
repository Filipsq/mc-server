package pl.mchosting.server.lowisko;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;
import org.joml.Matrix4f;

/** A chest on the hook of the magnetic rod: it flies out of the water, shakes in front of the angler and bursts into shells. */
final class ChestShow {

    private static final int JUMP = 16;
    private static final int OPEN = JUMP + 22;
    private static final int END = OPEN + 60;
    private static final int BEAT = 2;
    private static final float SIZE = 1.1f;

    private final Plugin plugin;
    private final Player player;
    private final long shells;
    private final Location from;
    private final Location stage;
    private final ItemDisplay chest;
    private TextDisplay card;
    private int ticks;

    ChestShow(Plugin plugin, Player player, Location water, long shells) {
        this.plugin = plugin;
        this.player = player;
        this.shells = shells;
        double yaw = Math.toRadians(player.getYaw());
        Vector ahead = new Vector(-Math.sin(yaw), 0, Math.cos(yaw));
        stage = player.getEyeLocation().add(ahead.multiply(3.2)).add(0, -0.2, 0);
        stage.setYaw(player.getYaw());
        stage.setPitch(0);
        from = water.clone();
        from.setYaw(player.getYaw());
        from.setPitch(0);
        chest = from.getWorld().spawn(from, ItemDisplay.class, display -> {
            display.setPersistent(false);
            display.setItemStack(new ItemStack(Material.CHEST));
            display.setBrightness(new Display.Brightness(15, 15));
            display.setTeleportDuration(BEAT);
            display.setInterpolationDuration(BEAT);
            display.setTransformationMatrix(new Matrix4f().scale(0.05f));
        });
    }

    /** False when it is over and everything is gone. */
    boolean tick() {
        if (ticks > END || !player.isOnline() || player.getWorld() != stage.getWorld()) {
            remove();
            return false;
        }
        if (ticks <= OPEN && ticks % BEAT == 0) {
            move();
        }
        if (ticks > JUMP && ticks < OPEN && ticks % 5 == 0) {
            Sounds.knock(player);
        }
        if (ticks == OPEN) {
            open();
        }
        ticks++;
        return true;
    }

    private void move() {
        double way = Math.min(1, (ticks + BEAT) / (double) JUMP);
        double eased = 1 - (1 - way) * (1 - way);
        Location at =
                from.clone().add(stage.toVector().subtract(from.toVector()).multiply(eased));
        chest.teleport(at.add(0, Math.sin(Math.PI * way) * 1.8, 0));
        // It shakes harder and harder until it opens.
        double shake = ticks < JUMP ? 0 : (ticks - JUMP) / (double) (OPEN - JUMP) * 0.22;
        chest.setInterpolationDelay(0);
        chest.setTransformationMatrix(new Matrix4f()
                .rotateY((float) ((1 - way) * Math.PI * 2))
                .rotateX(0.18f)
                .rotateZ((float) (Math.sin(ticks * 1.7) * shake))
                .scale((float) (SIZE * (0.3 + 0.7 * way) * (1 + shake))));
    }

    private void open() {
        chest.remove();
        stage.getWorld()
                .spawnParticle(Particle.ITEM, stage, 40, 0.25, 0.2, 0.25, 0.16, new ItemStack(Material.NAUTILUS_SHELL));
        stage.getWorld()
                .spawnParticle(Particle.ITEM, stage, 25, 0.25, 0.2, 0.25, 0.14, new ItemStack(Material.GOLD_NUGGET));
        stage.getWorld().spawnParticle(Particle.FIREWORK, stage, 24, 0.1, 0.1, 0.1, 0.12);
        Sounds.treasure(player);
        card = stage.getWorld().spawn(stage.clone().add(0, -0.3, 0), TextDisplay.class, display -> {
            display.setPersistent(false);
            display.setVisibleByDefault(false);
            display.text(Component.text()
                    .append(Component.text("SKRZYNIA Z DNA!", TextColor.color(0xFFC93C), TextDecoration.BOLD))
                    .appendNewline()
                    .append(Component.text("+" + Texts.shells(shells), TextColor.color(0xFFFFFF), TextDecoration.BOLD))
                    .build());
            display.setBackgroundColor(Color.fromARGB(215, 14, 18, 36));
            display.setBillboard(Display.Billboard.CENTER);
            // The bow of the boat would hide a part of it.
            display.setSeeThrough(true);
            display.setBrightness(new Display.Brightness(15, 15));
            display.setTransformationMatrix(new Matrix4f().scale(0.9f));
        });
        player.showEntity(plugin, card);
    }

    void remove() {
        chest.remove();
        if (card != null) {
            card.remove();
        }
    }
}
