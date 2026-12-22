package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.text;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import pl.mchosting.server.legendy.Chart.Site;

/**
 * A portal to the next room: a round gate built of the region's own stone that assembles itself out of the ground, with
 * a slowly turning disc of light inside. The colour of the disc and the mark in it say what kind of room waits behind
 * (see {@link Site#tint}). {@link Crossing} decides when a player has stepped in.
 */
final class Portal {
    /** Radius of the stone ring and height of its middle, in blocks. */
    private static final float RADIUS = 1.95f, MIDDLE = 2.15f;

    private static final int STONES = 14;

    private record Piece(Display model, Transformation shape) {}

    private final Location foot;
    private final Site site;
    private final List<Entity> parts = new ArrayList<>();
    private final List<Piece> stones = new ArrayList<>();
    private final List<BlockDisplay> disc = new ArrayList<>();
    private final Display mark;
    private final int born;

    Portal(Location foot, int region, Site site, int lane, int now) {
        this.foot = foot;
        this.site = site;
        born = now;
        WildTheme theme = WildTheme.of(region);
        BlockData stone = Bukkit.createBlockData("minecraft:" + theme.frame());
        BlockData lamp = Bukkit.createBlockData("minecraft:" + theme.lamp());
        for (int i = 0; i < STONES; i++) {
            float a = (float) (2 * Math.PI * i / STONES);
            boolean light = i % 7 == 2 || i % 7 == 5;
            float size = light ? .5f : .62f;
            float x = RADIUS * (float) Math.cos(a), y = MIDDLE + RADIUS * (float) Math.sin(a);
            Quaternionf turn = new Quaternionf().rotateZ(a);
            // Every stone starts as a crumb on the ground under its place.
            stones.add(new Piece(
                    block(light ? lamp : stone, Solid.at(x, .1f, 0, turn, .02f, .02f, .02f)),
                    Solid.at(x, y, 0, turn, size, .94f, size)));
        }
        for (int side : new int[] {-1, 1})
            stones.add(new Piece(
                    block(stone, Solid.at(side * 1.75f, 0, 0, new Quaternionf(), .02f, .02f, .02f)),
                    Solid.at(side * 1.75f, .35f, 0, new Quaternionf(), 1.1f, .7f, 1.1f)));
        BlockData glass = glass(site).createBlockData();
        for (int i = 0; i < 3; i++) disc.add(block(glass, disc(i, 0, .02f)));
        mark = mark();
        parts.add(mark);
        words(
                5.1f,
                site.color + "<bold>" + site.label + "</bold><newline><gray>" + site.hint + "<newline><yellow>"
                        + Crossing.direction(lane));
    }

    private static Material glass(Site site) {
        return switch (site) {
            case FIGHT -> Material.LIGHT_BLUE_STAINED_GLASS;
            case ELITE -> Material.RED_STAINED_GLASS;
            case TREASURE -> Material.YELLOW_STAINED_GLASS;
            case REST -> Material.LIME_STAINED_GLASS;
            case MERCHANT -> Material.CYAN_STAINED_GLASS;
            case MYSTERY -> Material.PURPLE_STAINED_GLASS;
            case GUARDIAN -> Material.ORANGE_STAINED_GLASS;
            case BOSS -> Material.BLACK_STAINED_GLASS;
        };
    }

    /** The item that stands for a kind of room, here and on the map. A mystery is a question mark instead. */
    static Material icon(Site site) {
        return switch (site) {
            case FIGHT -> Material.IRON_SWORD;
            case ELITE -> Material.WITHER_SKELETON_SKULL;
            case TREASURE -> Material.CHEST;
            case REST -> Material.CAMPFIRE;
            case MERCHANT -> Material.EMERALD;
            case GUARDIAN -> Material.IRON_AXE;
            case BOSS -> Material.DRAGON_HEAD;
            case MYSTERY -> Material.AIR;
        };
    }

    private Display mark() {
        Location at = foot.clone().add(0, MIDDLE, 0);
        if (site == Site.MYSTERY)
            return at.getWorld().spawn(at.add(0, 0, .3), TextDisplay.class, e -> {
                e.setPersistent(false);
                e.text(text("<yellow><bold>?"));
                e.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
                e.setBrightness(new Display.Brightness(15, 15));
                e.setTransformationMatrix(new Matrix4f().translate(0, -.75f, 0).scale(6));
            });
        // Item displays show their front to the north; the party comes from the south.
        at.setYaw(180);
        return at.getWorld().spawn(at, ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(new ItemStack(icon(site)));
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setInterpolationDuration(5);
            e.setTransformationMatrix(new Matrix4f().scale(1.5f));
        });
    }

    /** One square of the disc: three turned against each other look round. */
    private static Transformation disc(int i, int age, float size) {
        float turn = (float) (i * Math.PI / 6 + (i == 1 ? -1 : 1) * age * .09);
        return Solid.at(0, MIDDLE, (i - 1) * .06f, new Quaternionf().rotateZ(turn), size, size, .04f);
    }

    private BlockDisplay block(BlockData data, Transformation shape) {
        BlockDisplay part = foot.getWorld().spawn(foot, BlockDisplay.class, e -> {
            e.setPersistent(false);
            e.setBlock(data);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTransformation(shape);
        });
        parts.add(part);
        return part;
    }

    private void words(float height, String message) {
        parts.add(foot.getWorld().spawn(foot.clone().add(0, height, 0), TextDisplay.class, e -> {
            e.setPersistent(false);
            e.text(text(message));
            e.setBillboard(Display.Billboard.VERTICAL);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setShadowed(true);
            e.setTransformationMatrix(new Matrix4f().scale(1.5f));
        }));
    }

    /** One frame: first the stones fly together one after another, then the disc opens and keeps turning. */
    void step(int now) {
        int age = now - born;
        for (int i = 0; i < stones.size(); i++)
            if (age == 1 + i / 4) morph(stones.get(i).model, stones.get(i).shape, 7);
        if (age < 5) return;
        for (int i = 0; i < disc.size(); i++) morph(disc.get(i), disc(i, age, age == 5 ? .4f : 2.55f), 5);
        if (mark instanceof ItemDisplay) {
            mark.setInterpolationDelay(0);
            mark.setTransformationMatrix(new Matrix4f()
                    .translate(0, .12f * (float) Math.sin(age * .35), -.25f)
                    .scale(1.5f));
        }
        double a = age * .5;
        for (int i = 0; i < 3; i++) {
            double b = a + i * 2 * Math.PI / 3;
            foot.getWorld()
                    .spawnParticle(
                            Particle.DUST,
                            foot.clone().add(1.5 * Math.cos(b), MIDDLE + 1.5 * Math.sin(b), .15),
                            1,
                            0,
                            0,
                            0,
                            0,
                            new Particle.DustOptions(Color.fromRGB(site.tint()), 1.3f));
        }
    }

    private static void morph(Display display, Transformation shape, int ticks) {
        display.setInterpolationDelay(0);
        display.setInterpolationDuration(ticks);
        display.setTransformation(shape);
    }

    void remove() {
        parts.forEach(Entity::remove);
        parts.clear();
    }
}
