package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.ArmourerMotion.Look;
import pl.mchosting.server.legendy.ArmourerMotion.Swing;
import pl.mchosting.server.legendy.Colosseum.Spot;
import pl.mchosting.server.legendy.combat.ArmorSet;

/**
 * The armourer by the road from the gate (Fiq 2026-12-23: "odzielnie zbrojowego npc"). A click on him opens the armour
 * window ({@link ArmorSets}). He hammers a breastplate on a stump and turns his head to whoever comes close; the dummy
 * next to him wears the armour sets one after another. The models are made by legendy_armorer.py: the parts that move are
 * drawn around their joints, so moving one is only a turn.
 */
final class Armourer {
    /** How large he and his dummy are: a pixel of a model is this many sixteenths of a block. */
    static final float SCALE = 1.8f, DUMMY_SCALE = 1.4f;
    /** How far he, his stump and his arm reach from his feet, to any side and up, in blocks; the same for his dummy. */
    static final float AROUND = 4, TALL = 5, DUMMY_AROUND = 2, DUMMY_TALL = 4;
    /** Where his name begins, in blocks: his hammer goes up to 4.72. */
    private static final double NAME = 4.95;
    /** The height of his eyes over the ground, in blocks. */
    private static final double EYES = 29 * SCALE / 16;
    /** The right arm swings in a plane turned towards the stump, in degrees (INWARDS in legendy_armorer.py). */
    private static final float INWARDS = 13;
    /** The plates over the shoulder follow the arm only part of the way. */
    private static final float FOLLOWS = .45f;
    /** Seconds the dummy wears one set. */
    private static final int SHOWN = 5;

    private static final String LABEL = "<aqua><bold>ZBROJMISTRZ</bold><newline><white>PPM • zbroja i rzeczy ze sklepu";

    /**
     * A model of his and where its middle is on the figure, in its pixels: to his right hand, up, and to his back (PARTS in
     * legendy_armorer.py).
     */
    enum Part {
        CIALO(0, 16, 0),
        GLOWA(0, 23.4f, -.8f),
        BARK(8.2f, 19.6f, 0),
        RAMIE(8.2f, 19.6f, 0),
        STOL(4.6f, 8, -19.5f);

        final Vector3f joint;

        Part(float x, float y, float z) {
            // An item display draws its model turned half around: the face, -z of the model, looks along the yaw.
            joint = new Vector3f(-x, y, -z).mul(SCALE / 16);
        }
    }

    private final Map<Part, Showcase.Piece> parts = new EnumMap<>(Part.class);
    private Look look = ArmourerMotion.WORK;
    private float lift = ArmourerMotion.DOWN;

    /** Puts him, his dummy, their name and their click boxes on the square. */
    void build(Expedition room, Showcase showcase) {
        Spot spot = Colosseum.keeper(Colosseum.ARMOR_STATION);
        Location feet = room.center().add(spot.x(), 0, spot.z());
        feet.setYaw(spot.yaw());
        for (Part part : Part.values()) {
            ItemStack item = Plaza.model("zbrojmistrz/" + part.name().toLowerCase(Locale.ROOT), "Zbrojmistrz");
            parts.put(part, showcase.add(feet, where -> {
                ItemDisplay shown = Plaza.display(room, where, item, SCALE);
                shown.setTransformation(pose(part, lift, look));
                // An outline like the smith and the druid have, so that he is found from afar.
                shown.setGlowing(part != Part.STOL);
                shown.setGlowColorOverride(Color.fromRGB(0x5FE6E0));
                Plaza.inSight(shown, AROUND, TALL);
                return shown;
            }));
        }
        showcase.add(
                feet.clone().add(0, NAME, 0),
                where -> room.world.spawn(where, TextDisplay.class, e -> {
                    e.setPersistent(false);
                    e.setBillboard(Display.Billboard.CENTER);
                    e.setViewRange(.5f);
                    e.setShadowed(true);
                    e.setBackgroundColor(Color.fromARGB(0xB0, 0x10, 0x18, 0x2C));
                    e.text(LegendMenu.text(LABEL));
                }));
        Location work = work(room);
        Plaza.clickBox(showcase, feet, 2.4f, 4.2f, Colosseum.ARMOR_STATION);
        Plaza.clickBox(showcase, work.clone().add(0, -work.getY() + feet.getY(), 0), 1.3f, 1, Colosseum.ARMOR_STATION);

        Spot stand = Colosseum.armorStand();
        Location dummy = room.center().add(stand.x(), 0, stand.z());
        dummy.setYaw(stand.yaw());
        List<ItemStack> sets = new ArrayList<>();
        for (ArmorSet set : ArmorSet.values())
            sets.addAll(Collections.nCopies(SHOWN, Plaza.model("zbrojmistrz/stojak_" + set.id(), set.title)));
        showcase.add(
                        dummy,
                        where -> {
                            ItemDisplay shown = Plaza.display(room, where, sets.getFirst(), DUMMY_SCALE);
                            Plaza.inSight(shown, DUMMY_AROUND, DUMMY_TALL);
                            return shown;
                        },
                        new Hover(0, 0, 24, 0),
                        DUMMY_SCALE,
                        -1,
                        false)
                .pages = sets;
        Plaza.clickBox(showcase, dummy, 1.8f, 3.2f, Colosseum.ARMOR_STATION);
    }

    void clear() {
        parts.clear();
    }

    /** One frame of the lobby, only with a player near: the next blow of the hammer and a look at the nearest one. */
    void step(Expedition room, List<Location> viewers) {
        if (parts.isEmpty()) return;
        Location feet = parts.get(Part.CIALO).at;
        if (!Plaza.close(feet, viewers)) return;
        Swing next = ArmourerMotion.swing(room.frame);
        if (next != null) {
            lift = next.lift();
            move(Part.RAMIE, next.ticks());
            move(Part.BARK, next.ticks());
        }
        int now = Math.floorMod(room.frame, ArmourerMotion.ROUND);
        if (now == ArmourerMotion.BLOW || now == ArmourerMotion.TAP) {
            Location work = work(room);
            int sparks = now == ArmourerMotion.BLOW ? 9 : 4;
            room.world.spawnParticle(Particle.CRIT, work, sparks, .12, .05, .12, .25);
            if (now == ArmourerMotion.BLOW) room.world.spawnParticle(Particle.LAVA, work, 1, .1, 0, .1, 0);
        }
        Look wanted = look(feet, EYES, viewers, ArmourerMotion.WORK);
        if (Math.abs(wanted.aside() - look.aside()) < 2 && Math.abs(wanted.down() - look.down()) < 2) return;
        look = wanted;
        move(Part.GLOWA, 6);
    }

    /** The top of the breastplate he works at. */
    private static Location work(Expedition room) {
        Spot spot = Colosseum.keeper(Colosseum.ARMOR_STATION);
        Vector3f at = new Vector3f(Part.STOL.joint).rotateY((float) -Math.toRadians(spot.yaw()));
        return room.center().add(spot.x() + at.x, .95, spot.z() + at.z);
    }

    /** Where somebody who stands at {@code feet} looks: at the nearest player, or at his work. */
    static Look look(Location feet, double eyes, List<Location> viewers, Look work) {
        Location nearest = null;
        for (Location viewer : viewers)
            if (viewer.getWorld() == feet.getWorld()
                    && (nearest == null || viewer.distanceSquared(feet) < nearest.distanceSquared(feet)))
                nearest = viewer;
        if (nearest == null) return work;
        return ArmourerMotion.at(
                work,
                feet.getYaw(),
                nearest.getX() - feet.getX(),
                nearest.getY() + 1.62 - feet.getY() - eyes,
                nearest.getZ() - feet.getZ());
    }

    private void move(Part part, int ticks) {
        if (!(parts.get(part).entity instanceof ItemDisplay shown)) return;
        shown.setInterpolationDelay(0);
        shown.setInterpolationDuration(ticks);
        shown.setTransformation(pose(part, lift, look));
    }

    /** Where a part is when the arm is {@code lift} degrees high and he looks at {@code look}. */
    static Transformation pose(Part part, float lift, Look look) {
        Quaternionf turn = new Quaternionf();
        switch (part) {
            case GLOWA ->
                turn.rotateY((float) -Math.toRadians(look.aside())).rotateX((float) Math.toRadians(look.down()));
            case RAMIE -> swung(turn, lift);
            case BARK -> swung(turn, lift * FOLLOWS);
            default -> {}
        }
        return new Transformation(new Vector3f(part.joint), turn, new Vector3f(SCALE), new Quaternionf());
    }

    private static void swung(Quaternionf turn, float lift) {
        turn.rotateY((float) Math.toRadians(INWARDS)).rotateX((float) -Math.toRadians(lift));
    }
}
