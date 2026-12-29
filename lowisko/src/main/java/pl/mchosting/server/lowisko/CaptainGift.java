package pl.mchosting.server.lowisko;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import org.joml.Matrix4f;

/** The raft leaps out of the bucket, turns before the eyes of the player and slips into its slot. */
final class CaptainGift {

    private static final int FLIES = 20;
    private static final int TURNS = 24;
    private static final int SLIPS = 9;
    private static final int STEP = 2;

    private static final float BIG = 1.45f;

    private final Player player;
    private final Location from;
    private final ItemDisplay raft;
    private int now;

    CaptainGift(LowiskoPlugin game, Player player, Location bucket) {
        this.player = player;
        this.from = bucket.clone();
        this.from.setYaw(0);
        this.from.setPitch(0);
        ItemStack item = ItemStack.of(Material.BAMBOO_RAFT);
        if (player.hasResourcePack()) {
            item = Vessel.item(game, "lodka_tratwa");
        }
        ItemStack shown = item;
        this.raft = from.getWorld().spawn(from, ItemDisplay.class, display -> {
            display.setPersistent(false);
            display.setVisibleByDefault(false);
            display.setItemStack(shown);
            display.setBrightness(new Display.Brightness(15, 15));
            display.setTeleportDuration(STEP);
            display.setTransformationMatrix(new Matrix4f().scale(0.02f));
        });
        player.showEntity(game, raft);
        Captain.splash(player, from, 2);
        player.playSound(from, Sound.ENTITY_DOLPHIN_JUMP, SoundCategory.VOICE, 0.8f, 1.1f);
    }

    /** False when it is in the slot. */
    boolean tick() {
        now++;
        if (now % STEP == 0) {
            show(now + STEP);
        }
        if (now < FLIES + 4 && now % 2 == 0) {
            player.spawnParticle(Particle.SPLASH, raft.getLocation(), 8, 0.3, 0.1, 0.3, 0, null, true);
        }
        if (now == FLIES + 4) {
            player.spawnParticle(Particle.WAX_OFF, raft.getLocation(), 12, 0.5, 0.35, 0.5, 4, null, true);
        }
        if (now < FLIES + TURNS + SLIPS) {
            return true;
        }
        raft.remove();
        return false;
    }

    private void show(int at) {
        double flies = Math.clamp(at / (double) FLIES, 0, 1);
        double slips = Math.clamp((at - FLIES - TURNS) / (double) SLIPS, 0, 1);
        double eased = flies * flies * (3 - 2 * flies);
        Vector place = from.toVector()
                .multiply(1 - eased)
                .add(before(slips).multiply(eased))
                .add(new Vector(0, 1.5 * Math.sin(Math.PI * flies), 0));
        raft.teleport(new Location(from.getWorld(), place.getX(), place.getY(), place.getZ()));
        float size = (float) (BIG * Math.min(1, 0.25 + flies) * (1 - 0.9 * slips * slips));
        raft.setInterpolationDelay(0);
        raft.setInterpolationDuration(STEP);
        raft.setTransformationMatrix(new Matrix4f()
                .rotateY((float) Math.toRadians(-player.getYaw()) + 0.6f + at * 0.13f)
                .rotateX(0.35f)
                .scale(size));
    }

    /** The place before the eyes, and at last down where the third slot is on the screen. */
    private Vector before(double slips) {
        Location eyes = player.getEyeLocation();
        Vector ahead = eyes.getDirection();
        Vector right = new Vector(-ahead.getZ(), 0, ahead.getX()).normalize();
        Vector up = right.clone().crossProduct(ahead);
        return eyes.toVector()
                .add(ahead.multiply(2.4 - 0.9 * slips))
                .add(right.multiply(-0.12 * slips))
                .add(up.multiply(-0.35 - 0.75 * slips));
    }

    void remove() {
        raft.remove();
    }
}
