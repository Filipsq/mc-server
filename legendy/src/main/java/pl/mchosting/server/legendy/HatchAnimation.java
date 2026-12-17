package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.*;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Vector;
import pl.mchosting.server.legendy.Expedition.Member;

final class HatchAnimation {
    private static final int COLUMNS = 5;
    private static final int FIRST_CRACK = 4;
    private static final int READ_FRAMES = 22;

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
            if (frame < crack) {
                pull.model().teleport(pull.at().clone().add(0, Math.sin(frame * 1.9 + i) * .11, 0));
            } else if (frame == crack) {
                pull.model().teleport(pull.at());
                pull.model().setItemStack(hero(opener.roster, pull.heroId()));
                // Item displays use the opposite face of a vertical billboard for fixed item models.
                var facing = pull.model().getTransformation();
                facing.getLeftRotation().rotateY((float) Math.PI);
                pull.model().setTransformation(facing);
                var world = pull.at().getWorld();
                int rank = Roster.rank(pull.heroId());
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
