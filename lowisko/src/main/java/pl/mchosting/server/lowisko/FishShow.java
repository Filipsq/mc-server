package pl.mchosting.server.lowisko;

import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;
import org.joml.Matrix4f;

/**
 * A caught fish jumps out of the water, turns in front of the angler for a few seconds with its card beside it and
 * disappears. Everyone sees the fish, only the angler the card.
 */
final class FishShow {

    /** Ticks until a fish has jumped to its place; a very rare one flies higher and needs longer. */
    private static final int JUMP = 16;

    private static final int LONGER = 6;

    /** How high the jump goes above the straight way, and how much more for every step of {@link Fanfare}. */
    private static final double HIGH = 1.6;

    private static final double HIGHER = 0.45;

    private static final int SHOWN = 80;
    private static final int LEAVE = 8;

    /** How big the letters of the card are, and how many blocks one pixel of the font is then wide. */
    private static final float LETTERS = 0.72f;

    private static final double PIXEL = LETTERS / 40;

    /** Blocks from the middle of the fish to the edge of its card, so that the card never covers it: some are long. */
    private static final double GAP = 1.45;

    /** The model is moved this often; the player's game draws everything between. */
    private static final int BEAT = 2;

    private final Plugin plugin;
    private final Player player;
    private final Fish fish;
    private final Location from;
    private final Location stage;
    private final Component words;
    private final float size;
    private final int jump;
    private final int end;
    private final double high;
    private final Fanfare fanfare;
    private final ItemDisplay body;
    private final ItemDisplay tail;
    private TextDisplay card;
    private int ticks;

    FishShow(Plugin plugin, Player player, Fish fish, Location from, Component words) {
        this.plugin = plugin;
        this.player = player;
        this.fish = fish;
        this.words = words;
        this.size = (float) (0.75 + 0.4 * fish.share());
        this.from = from.clone();
        Vector ahead = flat(player.getEyeLocation());
        Vector left = new Vector(ahead.getZ(), 0, -ahead.getX());
        this.stage = player.getEyeLocation().add(ahead.clone().multiply(3.4)).add(left.multiply(0.95));
        // Both look the way the angler looks; the turning is part of the transformation.
        stage.setYaw(player.getYaw());
        stage.setPitch(0);
        this.from.setYaw(player.getYaw());
        this.from.setPitch(0);
        Rarity rarity = fish.species().rarity;
        int above = Fanfare.worth(rarity) ? rarity.ordinal() - Rarity.EPICKA.ordinal() + 1 : 0;
        this.jump = JUMP + LONGER * above;
        this.end = jump + SHOWN;
        this.high = HIGH + HIGHER * above;
        this.fanfare = above == 0
                ? null
                : new Fanfare(
                        rarity,
                        this.from,
                        stage,
                        player.getEyeLocation(),
                        jump,
                        end,
                        plugin.getServer().isResourcePackRequired());
        this.body = part("cialo");
        this.tail = part("ogon");
    }

    private static Vector flat(Location eye) {
        double yaw = Math.toRadians(eye.getYaw());
        return new Vector(-Math.sin(yaw), 0, Math.cos(yaw));
    }

    private ItemDisplay part(String name) {
        ItemStack item = new ItemStack(Material.COD);
        if (plugin.getServer().isResourcePackRequired()) {
            item.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", fish.model(name))));
        }
        return from.getWorld().spawn(from, ItemDisplay.class, display -> {
            display.setPersistent(false);
            display.setItemStack(item);
            display.setBrightness(new Display.Brightness(15, 15));
            display.setTeleportDuration(BEAT);
            display.setInterpolationDuration(BEAT);
            display.setTransformationMatrix(new Matrix4f().scale(0.05f));
        });
    }

    /** False when the show is over and everything is gone. */
    boolean tick() {
        if (ticks > end + LEAVE || !player.isOnline() || player.getWorld() != stage.getWorld()) {
            remove();
            return false;
        }
        if (ticks % BEAT == 0) {
            move();
        }
        if (fanfare != null) {
            fanfare.tick(ticks);
        }
        if (ticks == jump) {
            showCard();
        }
        if (ticks == end && card != null) {
            card.remove();
        }
        if (ticks >= jump && ticks < end) {
            sparkle();
        }
        ticks++;
        return true;
    }

    private void move() {
        // One beat ahead: the game needs that long to get there.
        int now = ticks + BEAT;
        double way = Math.min(1, now / (double) jump);
        // A very rare fish first rises in its light and comes to the angler then, so that nobody loses sight of it.
        double eased = fanfare == null ? 1 - (1 - way) * (1 - way) : way * way * (3 - 2 * way);
        Location at = from.clone();
        at.add(stage.clone().subtract(from).toVector().multiply(eased));
        at.add(0, Math.sin(Math.PI * way) * high + (way >= 1 ? Math.sin(now * 0.12) * 0.05 : 0), 0);
        body.teleport(at);
        tail.teleport(at);
        float grown = (float) Math.min(1, 0.3 + way * 0.7);
        if (now > end) {
            grown = Math.max(0.02f, 1 - (now - end) / (float) LEAVE);
        }
        // Seen from the side, it slowly swings to both sides; in the air it turns over once.
        float turn = (float) (Math.PI / 2 + Math.sin(now * 0.05) * 0.55 + (1 - way) * Math.PI * 2);
        // Tilted so that the angler sees its back.
        Matrix4f pose = new Matrix4f()
                .rotateX(fish.species().flat ? -0.75f : -0.12f)
                .rotateY(turn)
                .scale(size * grown);
        body.setInterpolationDelay(0);
        body.setTransformationMatrix(pose);
        // The game turns item models around, so what is behind the middle in the file is in front of it here.
        float joint = -fish.species().tail / 16f;
        float wag = fish.species().spins() ? now * 0.3f : (float) Math.sin(now * (way < 1 ? 0.9 : 0.45)) * 0.4f;
        tail.setInterpolationDelay(0);
        tail.setTransformationMatrix(
                new Matrix4f(pose).translate(0, 0, joint).rotateY(wag).translate(0, 0, -joint));
    }

    private void showCard() {
        Vector ahead = flat(stage);
        double away = GAP + Texts.cardWidth(fish) * PIXEL / 2;
        Location at = stage.clone().add(new Vector(-ahead.getZ(), 0, ahead.getX()).multiply(away));
        at.add(0, -0.45, 0);
        card = at.getWorld().spawn(at, TextDisplay.class, display -> {
            display.setPersistent(false);
            display.setVisibleByDefault(false);
            display.text(words);
            display.setAlignment(TextDisplay.TextAlignment.LEFT);
            display.setBackgroundColor(Color.fromARGB(215, 14, 18, 36));
            display.setBillboard(Display.Billboard.CENTER);
            display.setBrightness(new Display.Brightness(15, 15));
            display.setTransformationMatrix(new Matrix4f().scale(LETTERS));
        });
        player.showEntity(plugin, card);
    }

    private void sparkle() {
        int rare = fish.species().rarity.ordinal();
        if (rare < Rarity.EPICKA.ordinal() && fish.mutation().isEmpty()) {
            return;
        }
        if (ticks % 3 == 0) {
            int colour = fish.mutation().map(mutation -> mutation.colour).orElse(fish.species().rarity.colour);
            stage.getWorld()
                    .spawnParticle(
                            Particle.DUST,
                            stage,
                            1 + rare,
                            0.6,
                            0.45,
                            0.6,
                            0,
                            new Particle.DustOptions(Color.fromRGB(colour), 0.9f));
        }
    }

    void remove() {
        if (fanfare != null) {
            fanfare.remove();
        }
        List.<Entity>of(body, tail).forEach(Entity::remove);
        if (card != null) {
            card.remove();
        }
    }
}
