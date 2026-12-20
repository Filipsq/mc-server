package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.*;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Vector;
import pl.mchosting.server.legendy.Expedition.Member;

final class HatchAnimation {
    private static final int COLUMNS = 5;
    private static final int FIRST_CRACK = 8;
    private static final int READ_FRAMES = 22;

    /** Glow of each companion rank, like {@link Roster#COLORS}. */
    private static final org.bukkit.Color[] GLOW = {
        org.bukkit.Color.fromRGB(0xF1F5FF),
        org.bukkit.Color.fromRGB(0x64E99B),
        org.bukkit.Color.fromRGB(0x20D6C7),
        org.bukkit.Color.fromRGB(0xC060FF),
        org.bukkit.Color.fromRGB(0xF6C453),
        org.bukkit.Color.fromRGB(0xFF6464),
        org.bukkit.Color.fromRGB(0xFF67C9)
    };

    private record Pull(int heroId, Location at, ItemDisplay model) {}

    final int egg;
    private final Member opener;
    private final List<Pull> pulls = new ArrayList<>();
    private final List<TextDisplay> labels = new ArrayList<>();
    private int frame;

    HatchAnimation(Expedition room, Member opener, List<Integer> heroes) {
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
        for (int i = 0; i < heroes.size(); i++) {
            int row = i / COLUMNS;
            int width = Math.min(COLUMNS, heroes.size() - row * COLUMNS);
            Location at = origin.clone()
                    .add(right.clone().multiply((i % COLUMNS - (width - 1) / 2.0) * 1.15))
                    .add(0, ((rows - 1) / 2.0 - row) * 1.7, 0);
            ItemDisplay model = room.world.spawn(at, ItemDisplay.class, display -> {
                display.setPersistent(false);
                display.setBrightness(new Display.Brightness(15, 15));
                display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                display.setItemStack(shell(egg));
                display.setBillboard(Display.Billboard.VERTICAL);
                display.setTeleportDuration(4);
                var transform = display.getTransformation();
                transform.getScale().set(heroes.size() == 1 ? 1.45f : .9f);
                display.setTransformation(transform);
            });
            pulls.add(new Pull(heroes.get(i), at, model));
        }
    }

    boolean tick() {
        frame++;
        if (frame > FIRST_CRACK + pulls.size() + READ_FRAMES) return false;
        for (int i = 0; i < pulls.size(); i++) {
            Pull pull = pulls.get(i);
            int crack = FIRST_CRACK + i;
            int rank = Roster.rank(pull.heroId());
            var world = pull.at().getWorld();
            if (frame < crack) {
                // The egg rocks harder and harder, light grows around it, and its glow tells the rarity just
                // before it breaks.
                double build = Math.min(1, frame / (double) crack);
                pull.model().teleport(pull.at().clone().add(0, Math.sin(frame * 1.9 + i) * .11, 0));
                var rock = pull.model().getTransformation();
                rock.getLeftRotation().identity().rotateZ((float) (Math.sin(frame * 2.4 + i) * .32 * build));
                pull.model().setInterpolationDelay(0);
                pull.model().setInterpolationDuration(5);
                pull.model().setTransformation(rock);
                world.spawnParticle(Particle.END_ROD, pull.at(), 1 + (int) (5 * build), .18, .24, .18, .01);
                if (frame >= crack - 3) {
                    pull.model().setGlowColorOverride(GLOW[rank]);
                    pull.model().setGlowing(true);
                }
                if (frame == crack - 2) {
                    world.spawnParticle(
                            Particle.BLOCK, pull.at(), 10, .2, .3, .2, 0, Material.CALCITE.createBlockData());
                    opener.player.playSound(pull.at(), Sound.BLOCK_SNIFFER_EGG_CRACK, .7f, 1.1f);
                }
            } else if (frame == crack) {
                pull.model().teleport(pull.at());
                pull.model().setGlowing(false);
                var rest = pull.model().getTransformation();
                rest.getLeftRotation().identity();
                pull.model().setInterpolationDuration(0);
                pull.model().setTransformation(rest);
                world.spawnParticle(Particle.BLOCK, pull.at(), 26, .25, .3, .25, 0, Material.CALCITE.createBlockData());
                world.spawnParticle(Particle.FLASH, pull.at(), 1, 0, 0, 0, 0, GLOW[rank]);
                if (rank >= 3) {
                    world.spawnParticle(Particle.TOTEM_OF_UNDYING, pull.at(), 20 + rank * 10, .3, .4, .3, .35);
                    opener.player.playSound(pull.at(), Sound.ENTITY_PLAYER_LEVELUP, .7f, .9f + rank * .05f);
                }
                if (rank >= 4) {
                    world.spawnParticle(Particle.FIREWORK, pull.at(), 40, .2, .3, .2, .18);
                    opener.player.playSound(pull.at(), Sound.UI_TOAST_CHALLENGE_COMPLETE, .6f, 1.2f);
                }
                pull.model().setItemStack(hero(opener.roster, pull.heroId()));
                // Item displays use the opposite face of a vertical billboard for fixed item models.
                var facing = pull.model().getTransformation();
                facing.getLeftRotation().rotateY((float) Math.PI);
                pull.model().setTransformation(facing);
                world.spawnParticle(Particle.END_ROD, pull.at(), 18, .16, .22, .16, .06);
                opener.player.playSound(pull.at(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, .65f, .85f + rank * .12f);
                labels.add(world.spawn(pull.at().clone().add(0, -.62, 0), TextDisplay.class, label -> {
                    label.setPersistent(false);
                    label.setBillboard(Display.Billboard.CENTER);
                    label.setAlignment(TextDisplay.TextAlignment.CENTER);
                    label.setSeeThrough(true);
                    label.text(text("<" + Roster.COLORS[rank] + ">" + Roster.NAMES[pull.heroId()] + "<newline><white>"
                            + Roster.RANKS[rank]));
                    var transform = label.getTransformation();
                    transform.getScale().set(.55f);
                    label.setTransformation(transform);
                }));
            }
        }
        return true;
    }

    void remove() {
        for (Pull pull : pulls) pull.model().remove();
        labels.forEach(Display::remove);
    }
}
