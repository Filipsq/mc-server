package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.*;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.Expedition.Member;

/**
 * Hatching in front of the player, about four seconds for one egg (room frames of 5 ticks): the egg appears and rocks
 * harder and harder while its light grows and it cracks (sounds and shell splinters), then bursts with an effect that
 * grows with the rarity and shows the companion with its name, rarity, element and whether it is new. Several eggs
 * burst one after another. Sneaking (Shift) skips to the result.
 */
final class HatchAnimation {
    private static final int COLUMNS = 5;
    /** Frames of rocking before the first egg bursts. */
    private static final int ROCK = 6;
    /** Frames the result stays after the last burst. */
    private static final int READ = 9;

    private static final int[] RARITY = {0xFFFFFF, 0x55FF55, 0x55FFFF, 0xFF55FF, 0xFFAA00, 0xFF5555, 0xFF67C9};

    private record Pull(int heroId, boolean fresh, Location at, ItemDisplay model, float size) {}

    final int egg;
    private final Member opener;
    private final List<Pull> pulls = new ArrayList<>();
    private final List<TextDisplay> labels = new ArrayList<>();
    private int frame;
    /** Frame of the first burst; moves forward when the player skips. */
    private int burst = ROCK;

    private int end = -1;

    HatchAnimation(Expedition room, Member opener, List<Integer> heroes, List<Boolean> fresh) {
        this.opener = opener;
        egg = opener.egg;
        room.hideShell(egg);
        Location eye = opener.player.getEyeLocation();
        Vector forward = eye.getDirection().setY(0);
        if (forward.lengthSquared() < .001) forward = new Vector(0, 0, 1);
        forward.normalize();
        Vector right = forward.clone().crossProduct(new Vector(0, 1, 0));
        Location origin = eye.clone().add(forward.clone().multiply(4.4)).add(0, .35, 0);
        var obstruction = room.world.rayTraceBlocks(eye, forward, 4.4);
        if (obstruction != null) origin = eye.clone().add(forward.multiply(2.6)).add(0, .6, 0);

        int rows = (heroes.size() + COLUMNS - 1) / COLUMNS;
        float size = heroes.size() == 1 ? 1.45f : .9f;
        for (int i = 0; i < heroes.size(); i++) {
            int row = i / COLUMNS;
            int width = Math.min(COLUMNS, heroes.size() - row * COLUMNS);
            Location at = origin.clone()
                    .add(right.clone().multiply((i % COLUMNS - (width - 1) / 2.0) * 1.15))
                    .add(0, ((rows - 1) / 2.0 - row) * 1.7, 0);
            ItemDisplay model = room.world.spawn(at, ItemDisplay.class, display -> {
                display.setPersistent(false);
                display.setBrightness(new Display.Brightness(5, 5));
                display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                display.setItemStack(shell(egg));
                display.setBillboard(Display.Billboard.VERTICAL);
                display.setTransformation(pose(0, 0.05f, 0));
            });
            pulls.add(new Pull(heroes.get(i), i < fresh.size() && fresh.get(i), at, model, size));
        }
        opener.player.sendActionBar(text("<gray>Shift • pomiń animację"));
    }

    private static Transformation pose(float roll, float scale, float turn) {
        return new Transformation(
                new Vector3f(), new Quaternionf().rotateY(turn).rotateZ(roll), new Vector3f(scale), new Quaternionf());
    }

    private static void move(ItemDisplay model, Transformation pose, int ticks) {
        model.setInterpolationDelay(0);
        model.setInterpolationDuration(ticks);
        model.setTransformation(pose);
    }

    private int burstOf(int index) {
        return burst + index;
    }

    boolean tick() {
        frame++;
        if (end < 0 && frame < burst && frame > 1 && opener.player.isSneaking()) burst = frame;
        int last = burstOf(pulls.size() - 1);
        if (end < 0 && frame > last) end = frame + (burst < ROCK ? READ / 2 : READ);
        if (end >= 0 && frame > end) return false;
        var world = opener.player.getWorld();
        for (int i = 0; i < pulls.size(); i++) {
            Pull pull = pulls.get(i);
            int at = burstOf(i);
            if (frame < at) rock(pull, i, at);
            else if (frame == at) reveal(pull);
            else present(pull, frame - at);
        }
        if (frame < burst) {
            // The light grows around the eggs.
            for (Pull pull : pulls) world.spawnParticle(Particle.END_ROD, pull.at(), frame, .25, .3, .25, .004 * frame);
        }
        return true;
    }

    private void rock(Pull pull, int index, int at) {
        ItemDisplay model = pull.model();
        if (frame == 1) {
            // Grows out of nothing.
            move(model, pose(0, pull.size(), 0), 5);
            return;
        }
        float amplitude = (float) Math.toRadians(5 + 3.2 * frame);
        float roll = (frame + index) % 2 == 0 ? amplitude : -amplitude;
        move(model, pose(roll, pull.size() * (1 + .015f * frame), 0), 5);
        int light = Math.min(15, 5 + frame * 2);
        model.setBrightness(new Display.Brightness(light, light));
        var world = pull.at().getWorld();
        if (frame == at - 3 || frame == at - 1) {
            // A crack: sound and splinters of the shell.
            opener.player.playSound(pull.at(), Sound.BLOCK_SNIFFER_EGG_CRACK, .8f, 1.1f + .1f * index);
            world.spawnParticle(Particle.ITEM, pull.at(), 8, .15, .2, .15, .05, shell(egg));
        }
        if (frame == at - 2) {
            // A hint of the rarity just before the burst.
            model.setGlowing(true);
            model.setGlowColorOverride(Color.fromRGB(RARITY[Roster.rank(pull.heroId())]));
            opener.player.playSound(pull.at(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, .6f, .8f + .15f * frame);
        }
    }

    private void reveal(Pull pull) {
        ItemDisplay model = pull.model();
        int rank = Roster.rank(pull.heroId());
        Color color = Color.fromRGB(RARITY[rank]);
        var world = pull.at().getWorld();
        model.setGlowing(rank >= 3);
        model.setGlowColorOverride(color);
        model.setBrightness(new Display.Brightness(15, 15));
        model.setItemStack(hero(opener.roster, pull.heroId()));
        // The model is drawn turned half a circle: its front looks at the player after a turn of PI.
        move(model, pose(0, pull.size() * .35f, (float) Math.PI), 0);
        world.spawnParticle(Particle.FLASH, pull.at(), 1, 0, 0, 0, 0, color);
        world.spawnParticle(Particle.ITEM, pull.at(), 16, .2, .25, .2, .12, shell(egg));
        world.spawnParticle(Particle.END_ROD, pull.at(), 14 + rank * 6, .1, .1, .1, .09 + rank * .02);
        opener.player.playSound(pull.at(), Sound.BLOCK_SNIFFER_EGG_HATCH, 1, 1);
        opener.player.playSound(pull.at(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, .8f, .85f + rank * .12f);
        if (rank >= 3) {
            Particle.DustOptions dust = new Particle.DustOptions(color, 1.4f);
            for (int k = 0; k < 24; k++) {
                double angle = k * Math.PI / 12;
                world.spawnParticle(
                        Particle.DUST,
                        pull.at().clone().add(Math.cos(angle) * .9, -.4, Math.sin(angle) * .9),
                        1,
                        0,
                        0,
                        0,
                        0,
                        dust);
            }
            opener.player.playSound(pull.at(), Sound.ENTITY_PLAYER_LEVELUP, .7f, 1.2f);
        }
        if (rank >= 4) {
            world.spawnParticle(Particle.TOTEM_OF_UNDYING, pull.at(), 40, .3, .4, .3, .35);
            opener.player.playSound(pull.at(), Sound.UI_TOAST_CHALLENGE_COMPLETE, .8f, 1.1f);
        }
        if (rank >= 5) {
            world.spawnParticle(Particle.FIREWORK, pull.at(), 50, .2, .2, .2, .25);
            for (int k = 0; k < 12; k++)
                world.spawnParticle(Particle.END_ROD, pull.at().clone().add(0, k * .35, 0), 2, .05, .05, .05, 0);
            opener.player.playSound(pull.at(), Sound.ENTITY_ENDER_DRAGON_GROWL, .35f, 1.6f);
        }
        labels.add(world.spawn(pull.at().clone().add(0, -.75, 0), TextDisplay.class, label -> {
            label.setPersistent(false);
            label.setBillboard(Display.Billboard.CENTER);
            label.setAlignment(TextDisplay.TextAlignment.CENTER);
            label.setSeeThrough(true);
            label.setBackgroundColor(Color.fromARGB(150, 10, 16, 32));
            Affinity element = Affinity.of(pull.heroId());
            label.text(text("<" + Roster.COLORS[rank] + "><bold>" + Roster.NAMES[pull.heroId()] + "</bold><newline>"
                    + "<" + Roster.COLORS[rank] + ">" + Roster.RANKS[rank] + " <gray>• "
                    + CompanionScreen.ELEMENT_COLORS[element.ordinal()] + element.label + "<newline>"
                    + (pull.fresh()
                            ? "<#64E99B>✦ NOWY POMOCNIK"
                            : "<#9AA8C4>Kopia • masz " + opener.roster.copies[pull.heroId()])));
            label.setTransformation(new Transformation(
                    new Vector3f(),
                    new Quaternionf(),
                    new Vector3f(pulls.size() == 1 ? .6f : .45f),
                    new Quaternionf()));
        }));
    }

    private void present(Pull pull, int since) {
        ItemDisplay model = pull.model();
        if (since <= 4) {
            // Pops to full size while turning once around (four quarter turns, each interpolated).
            float turn = (float) (Math.PI + since * Math.PI / 2);
            move(model, pose(0, pull.size() * (since == 1 ? 1.15f : 1f), turn), 5);
        } else {
            float bob = (float) Math.sin(since * .8) * .04f;
            move(model, poseAt(bob, pull.size()), 5);
        }
        int rank = Roster.rank(pull.heroId());
        if (rank >= 2 && since % 2 == 0)
            pull.at()
                    .getWorld()
                    .spawnParticle(
                            Particle.DUST,
                            pull.at().clone().add(Math.cos(since) * .6, .1, Math.sin(since) * .6),
                            2,
                            .05,
                            .05,
                            .05,
                            0,
                            new Particle.DustOptions(Color.fromRGB(RARITY[rank]), 1f));
    }

    private static Transformation poseAt(float lift, float size) {
        return new Transformation(
                new Vector3f(0, lift, 0),
                new Quaternionf().rotateY((float) Math.PI),
                new Vector3f(size),
                new Quaternionf());
    }

    Member opener() {
        return opener;
    }

    void remove() {
        for (Pull pull : pulls) pull.model().remove();
        labels.forEach(Display::remove);
    }
}
