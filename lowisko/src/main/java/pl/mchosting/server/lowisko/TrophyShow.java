package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;
import org.joml.Matrix4f;

/**
 * A trophy before the eyes of whoever has just got it: it comes up, turns to them with a few words below it and flies to its
 * place on the boat. Everybody sees the trophy, only its owner the words.
 */
final class TrophyShow {

    /** Ticks until it is before the eyes, how long it stays there, and how long it is on its way to the boat. */
    private static final int COMES = 16;

    private static final int STAYS = 100;
    private static final int LEAVES = 14;

    private static final int BEAT = 2;

    /** Blocks from the eyes. */
    private static final double AWAY = 3.2;

    /** Beside the picture with a big fish, which is as far on the other side. */
    private static final double ASIDE = -1.75;

    private static final float SIZE = 0.8f;
    private static final float LETTERS = 0.8f;

    private final Plugin plugin;
    private final Player player;
    private final Component words;
    private final Location from;
    private final Location stage;

    /** Where it hangs on the boat now; null if there is no room for it or the player is not aboard. */
    private final Supplier<Location> place;

    /** What happens when it is over, however it ends. */
    private final Runnable over;

    private final ItemDisplay model;
    private TextDisplay card;
    private int ticks;

    private TrophyShow(
            Plugin plugin,
            Player player,
            ItemStack item,
            Component words,
            Location from,
            double aside,
            Supplier<Location> place,
            Runnable over) {
        this.plugin = plugin;
        this.player = player;
        this.words = words;
        this.place = place;
        this.over = over;
        Location eye = player.getEyeLocation();
        double yaw = Math.toRadians(eye.getYaw());
        Vector ahead = new Vector(-Math.sin(yaw), 0, Math.cos(yaw));
        Vector right = new Vector(-Math.cos(yaw), 0, -Math.sin(yaw));
        this.stage =
                eye.clone().add(ahead.multiply(AWAY)).add(right.multiply(aside)).add(0, 0.25, 0);
        stage.setYaw(eye.getYaw() + 180);
        stage.setPitch(0);
        this.from = from == null ? stage.clone().add(0, -0.6, 0) : from.clone();
        this.from.setYaw(stage.getYaw());
        this.from.setPitch(0);
        this.model = this.from.getWorld().spawn(this.from, ItemDisplay.class, display -> {
            display.setPersistent(false);
            display.setItemStack(item);
            display.setBrightness(new Display.Brightness(15, 15));
            display.setTeleportDuration(BEAT);
            display.setInterpolationDuration(BEAT);
            display.setTransformationMatrix(new Matrix4f().scale(0.02f));
        });
    }

    /** One that was pulled out of the water instead of a fish. */
    static TrophyShow sunken(
            Plugin plugin,
            Player player,
            ItemStack item,
            Component words,
            Location water,
            Supplier<Location> place,
            Runnable over) {
        return new TrophyShow(plugin, player, item, words, water, 0, place, over);
    }

    /**
     * One for a won fight, beside the picture of it.
     *
     * @param mouth of the fish that brings it; null if there is none any more
     */
    static TrophyShow won(
            Plugin plugin,
            Player player,
            ItemStack item,
            Component words,
            Location mouth,
            Supplier<Location> place,
            Runnable over) {
        return new TrophyShow(plugin, player, item, words, mouth, ASIDE, place, over);
    }

    /**
     * What stands below it.
     *
     * @param above why it is there, in the colour of its grade
     * @param notes what it does and what is next
     */
    static Component words(Trophies.Rise rise, String above, List<String> notes) {
        TextComponent.Builder text = Component.text()
                .append(Component.text(above, TextColor.color(rise.grade().colour), TextDecoration.BOLD))
                .appendNewline()
                .append(Component.text(rise.trophy().label, TextColor.color(0xFFFFFF), TextDecoration.BOLD));
        for (String line : rise.trophy().lines(rise.grade())) {
            text.appendNewline().append(Component.text(line, TextColor.color(0x7BEB80)));
        }
        for (String note : notes) {
            text.appendNewline().append(Component.text(note, TextColor.color(0xAEB9C7)));
        }
        return text.build();
    }

    /** False when it is over and everything is gone. */
    boolean tick() {
        if (ticks > COMES + STAYS + LEAVES || !player.isOnline() || player.getWorld() != stage.getWorld()) {
            remove();
            return false;
        }
        if (ticks % BEAT == 0) {
            move();
        }
        if (ticks == COMES) {
            arrives();
        }
        if (ticks == COMES + STAYS && card != null) {
            card.remove();
        }
        ticks++;
        return true;
    }

    private void move() {
        int now = ticks + BEAT;
        double way = Math.min(1, now / (double) COMES);
        double eased = 1 - (1 - way) * (1 - way);
        Location at = from.clone();
        at.add(stage.clone().subtract(from).toVector().multiply(eased));
        at.add(0, Math.sin(Math.PI * way) * Math.min(1.8, from.distance(stage) * 0.4), 0);
        float size = (float) (SIZE * (0.25 + 0.75 * eased));
        double leaves = Math.max(0, now - COMES - STAYS) / (double) LEAVES;
        if (leaves > 0) {
            Location goal = place.get();
            if (goal != null && goal.getWorld() == at.getWorld()) {
                at.add(goal.clone().subtract(at).toVector().multiply(leaves * leaves));
            }
            size *= (float) Math.max(0.05, 1 - leaves);
        }
        at.setYaw(stage.getYaw());
        at.setPitch(0);
        model.teleport(at);
        // It turns around once on its way and then looks a little to both sides.
        float turn = (float) ((1 - way) * Math.PI * 2 + Math.sin(Math.max(0, now - COMES) * 0.06) * 0.6);
        model.setInterpolationDelay(0);
        model.setTransformationMatrix(new Matrix4f().rotateY(turn).scale(size));
    }

    private void arrives() {
        stage.getWorld().spawnParticle(Particle.FIREWORK, stage, 24, 0.1, 0.1, 0.1, 0.12);
        Sounds.treasure(player);
        card = stage.getWorld().spawn(stage.clone().add(0, -0.85, 0), TextDisplay.class, display -> {
            display.setPersistent(false);
            display.setVisibleByDefault(false);
            display.text(words);
            display.setBackgroundColor(Color.fromARGB(215, 14, 18, 36));
            display.setBillboard(Display.Billboard.CENTER);
            // The bow of the boat would hide a part of it.
            display.setSeeThrough(true);
            display.setBrightness(new Display.Brightness(15, 15));
            // It grows down from its place, so that it never covers the trophy, however many lines it has.
            display.setTransformationMatrix(new Matrix4f().scale(LETTERS).translate(0, -lines() * 0.25f, 0));
        });
        player.showEntity(plugin, card);
    }

    private int lines() {
        return 1
                + (int) words.children().stream()
                        .filter(Component.newline()::equals)
                        .count();
    }

    void remove() {
        over.run();
        model.remove();
        if (card != null) {
            card.remove();
        }
    }
}
