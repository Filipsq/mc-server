package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Shells that turn over the golden arrows, for {@link ArrowLesson}: whoever runs or sails along the way picks them up, one
 * shell each, and hears a higher note every time. Only the player they are for sees them.
 */
final class ArrowShells {

    private static final int FRAME = 5;

    /** Ticks between two that come up one after the other. */
    private static final int WAVE = 2;

    /** Ticks that a picked one flies to the player. */
    private static final int FLIES = 4;

    private static final int NOTES = 7;

    private static final class Shell {
        private final Location place;
        private final int from;
        private ItemDisplay display;

        private Shell(Location place, int from) {
            this.place = place;
            this.from = from;
        }
    }

    private final LowiskoPlugin game;
    private final Player player;
    private final Journal journal;
    private final List<Shell> shells = new ArrayList<>();
    private final float size;
    private final double reach;
    private int picked;
    private int ticks;

    /**
     * @param way the corners of the way; the shells lie in order from its beginning
     * @param gap blocks between two of them
     * @param size how big they are and how far away they can be picked up; 1 on foot
     */
    ArrowShells(LowiskoPlugin game, Player player, Journal journal, List<Vector> way, double gap, float size) {
        this.game = game;
        this.player = player;
        this.journal = journal;
        this.size = size;
        this.reach = 1.7 * size;
        double left = gap;
        for (int i = 1; i < way.size(); i++) {
            Vector step = way.get(i).clone().subtract(way.get(i - 1));
            double length = step.length();
            for (; left <= length; left += gap) {
                Vector at = way.get(i - 1).clone().add(step.clone().multiply(left / length));
                shells.add(new Shell(at.toLocation(player.getWorld()).add(0, 0.95 * size, 0), WAVE * shells.size()));
            }
            left -= length;
        }
    }

    void tick() {
        for (Iterator<Shell> all = shells.iterator(); all.hasNext(); ) {
            Shell shell = all.next();
            if (ticks < shell.from) {
                break;
            }
            if (shell.display == null || shell.display.isDead()) {
                if (!shell.place.isChunkLoaded()) {
                    continue; // so far away nobody sees it yet
                }
                shell.display = make(shell);
            }
            double away = Math.hypot(shell.place.getX() - player.getX(), shell.place.getZ() - player.getZ());
            if (away < reach) {
                pick(shell.display);
                all.remove();
            } else if ((ticks - shell.from) % FRAME == 1) {
                turn(shell.display, ticks / FRAME, 1);
            }
        }
        ticks++;
    }

    private void pick(ItemDisplay shell) {
        picked++;
        journal.purse = journal.purse.plus(1);
        // Up the scale and down again.
        int note = (picked - 1) % (2 * NOTES - 2);
        Sounds.perfect(player, note < NOTES ? note : 2 * NOTES - 2 - note);
        player.sendActionBar(Texts.text("<#ffc93c><b>+" + Texts.shells(picked)));
        shell.setTeleportDuration(FLIES);
        shell.teleport(player.getLocation().add(0, 1.1, 0));
        shell.setInterpolationDelay(0);
        shell.setInterpolationDuration(FLIES);
        shell.setTransformation(turned(ticks / FRAME, 0.05f));
        game.getServer().getScheduler().runTaskLater(game, shell::remove, FLIES + 1);
    }

    private ItemDisplay make(Shell shell) {
        ItemStack item = ItemStack.of(Material.NAUTILUS_SHELL);
        ItemDisplay made = shell.place.getWorld().spawn(shell.place, ItemDisplay.class, display -> {
            display.setVisibleByDefault(false);
            display.setPersistent(false);
            display.setItemStack(item);
            display.setViewRange(3);
            display.setBrightness(new Display.Brightness(15, 15));
            display.setTransformation(turned(0, 0.05f));
        });
        player.showEntity(game, made);
        return made;
    }

    private void turn(ItemDisplay shell, int frame, float times) {
        shell.setInterpolationDelay(0);
        shell.setInterpolationDuration(FRAME);
        shell.setTransformation(turned(frame, times));
    }

    private Transformation turned(int frame, float times) {
        float scale = times * size;
        return new Transformation(
                new Vector3f(0, 0.12f * size * (float) Math.sin(frame * 0.8), 0),
                new Quaternionf().rotateY(frame * 0.5f),
                new Vector3f(scale, scale, scale),
                new Quaternionf());
    }

    void remove() {
        for (Shell shell : shells) {
            if (shell.display != null) {
                shell.display.remove();
            }
        }
        shells.clear();
    }
}
