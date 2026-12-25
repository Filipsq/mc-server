package pl.mchosting.server.legendy;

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
import pl.mchosting.server.legendy.AlchemistMotion.Arm;
import pl.mchosting.server.legendy.ArmourerMotion.Look;
import pl.mchosting.server.legendy.Colosseum.Spot;

/**
 * The alchemist by the road from the gate, opposite the armourer (Fiq 2026-12-23: "nowy NPC-tka alchemika trzeba dać"). A
 * click on him, his kettle or the stand with his wares opens his shop ({@link AlchemistScreen}). He stirs his kettle, pours
 * one potion after another into it and turns his head to whoever comes close. The models are made by legendy_alchemist.py:
 * the parts that move are drawn around their joints, so moving one is only a turn.
 */
final class Alchemist {
    /** How large he and his stand are: a pixel of a model is this many sixteenths of a block. */
    private static final float SCALE = 1.6f, STAND_SCALE = 1.6f;
    /** How far he and his kettle reach from his feet, to any side and up, in blocks. */
    static final float AROUND = 4, TALL = 5.6f;
    /** The height of his eyes over the ground, in blocks. */
    private static final double EYES = 32 * SCALE / 16;
    /** The middle of the stand's model over the ground, in its pixels (SHELF in legendy_alchemist.py). */
    private static final int STAND_MIDDLE = 13;

    private static final String LABEL = "<green><bold>ALCHEMIK</bold><newline><white>PPM • mikstury, talizmany i jajka";

    /** The colours of the potions, in the order of the shop. */
    private static final Color[] COLORS = {
        Color.fromRGB(0xF64A44), Color.fromRGB(0xAA66FF), Color.fromRGB(0x48E876), Color.fromRGB(0xFFCA30)
    };

    /**
     * A model of his and where its middle is on the figure, in its pixels: to his right hand, up, and to his back (PARTS in
     * legendy_alchemist.py).
     */
    enum Part {
        CIALO(0, 18, 0),
        GLOWA(0, 34, -.6f),
        PRAWA(6, 23.6f, 0),
        LEWA(-6, 23.6f, 0),
        KOLBA(-6, 23.6f, 0),
        KOCIOL(0, 8, -18),
        WYWAR(0, 8, -18);

        final Vector3f joint;

        Part(float x, float y, float z) {
            // An item display draws its model turned half around: the face, -z of the model, looks along the yaw.
            joint = new Vector3f(-x, y, -z).mul(SCALE / 16);
        }

        /** His own, not a thing that stands on the ground. */
        boolean his() {
            return this != KOCIOL && this != WYWAR;
        }

        /** The flask and the brew have a model for every potion. */
        String model(int frame) {
            String name = "alchemik/" + name().toLowerCase(Locale.ROOT);
            return switch (this) {
                case KOLBA -> name + "_" + AlchemistMotion.held(frame);
                case WYWAR -> name + "_" + AlchemistMotion.brew(frame);
                default -> name;
            };
        }
    }

    /** The head turns around the neck, which is this far under the middle of its model. */
    private static final float NECK = 8 * SCALE / 16;
    /** Where the potion runs out of the flask, from the joint of the left arm, in pixels (kolba in legendy_alchemist.py). */
    private static final Vector3f MOUTH = new Vector3f(4.2f, 8.4f, 9.4f).mul(SCALE / 16);

    private final Map<Part, Showcase.Piece> parts = new EnumMap<>(Part.class);
    private Look look = AlchemistMotion.WORK;

    /** Puts him, his kettle, the stand with his wares, their name and their click boxes on the square. */
    void build(Expedition room, Showcase showcase) {
        Spot spot = Colosseum.keeper(Colosseum.ALCHEMIST_STATION);
        Location feet = room.center().add(spot.x(), 0, spot.z());
        feet.setYaw(spot.yaw());
        for (Part part : Part.values()) {
            parts.put(part, showcase.add(feet, where -> {
                ItemDisplay shown = Plaza.display(room, where, item(part.model(room.frame)), SCALE);
                shown.setTransformation(pose(part, arm(part, room.frame), look));
                // An outline like the other keepers have, so that he is found from afar.
                shown.setGlowing(part.his());
                shown.setGlowColorOverride(Color.fromRGB(0x64E99B));
                Plaza.inSight(shown, AROUND, TALL);
                return shown;
            }));
        }
        showcase.add(
                feet.clone().add(0, 5.4, 0),
                where -> room.world.spawn(where, TextDisplay.class, e -> {
                    e.setPersistent(false);
                    e.setBillboard(Display.Billboard.CENTER);
                    e.setViewRange(.5f);
                    e.setShadowed(true);
                    e.setBackgroundColor(Color.fromARGB(0xB0, 0x10, 0x18, 0x2C));
                    e.text(LegendMenu.text(LABEL));
                }));
        Plaza.clickBox(showcase, feet, 2.2f, 4.4f, Colosseum.ALCHEMIST_STATION);
        Plaza.clickBox(
                showcase,
                at(room, new Vector3f(Part.KOCIOL.joint).setComponent(1, 0)),
                1.8f,
                1.2f,
                Colosseum.ALCHEMIST_STATION);

        Spot stand = Colosseum.wareStand();
        Location wares = room.center().add(stand.x(), 0, stand.z());
        wares.setYaw(stand.yaw());
        showcase.add(wares.clone().add(0, STAND_MIDDLE * STAND_SCALE / 16, 0), where -> {
            ItemDisplay shown = Plaza.display(room, where, item("alchemik/polka"), STAND_SCALE);
            shown.setGlowing(false);
            return shown;
        });
        Plaza.clickBox(showcase, wares, 2.2f, 2.8f, Colosseum.ALCHEMIST_STATION);
    }

    void clear() {
        parts.clear();
    }

    private static ItemStack item(String model) {
        return Plaza.model(model, "Alchemik");
    }

    /** One frame of the lobby, only with a player near: the spoon, the flask, the brew and a look at the nearest one. */
    void step(Expedition room, List<Location> viewers) {
        if (parts.isEmpty()) return;
        Location feet = parts.get(Part.CIALO).at;
        if (!Plaza.close(feet, viewers)) return;
        int frame = room.frame;
        move(Part.PRAWA, AlchemistMotion.stir(frame));
        Arm flask = AlchemistMotion.flask(frame);
        if (flask != null) {
            move(Part.LEWA, flask);
            move(Part.KOLBA, flask);
        }
        int now = Math.floorMod(frame, AlchemistMotion.ROUND);
        if (now == AlchemistMotion.NEXT) show(Part.KOLBA, frame);
        if (now == AlchemistMotion.TURNS) show(Part.WYWAR, frame);
        bubble(room, frame, now == AlchemistMotion.TURNS);

        Look wanted = Armourer.look(feet, EYES, viewers, AlchemistMotion.WORK);
        if (Math.abs(wanted.aside() - look.aside()) < 2 && Math.abs(wanted.down() - look.down()) < 2) return;
        look = wanted;
        move(Part.GLOWA, new Arm(0, 0, 0, 0, 6));
    }

    /** The brew bubbles; a potion runs into it, and when it takes the colour a puff goes up. */
    private static void bubble(Expedition room, int frame, boolean turns) {
        Location brew = at(room, brew());
        var dust = new Particle.DustOptions(COLORS[AlchemistMotion.brew(frame)], turns ? 1.2f : .9f);
        if (turns) room.world.spawnParticle(Particle.DUST, brew.clone().add(0, .4, 0), 14, .4, .3, .4, 0, dust);
        else if (frame % 2 == 0) room.world.spawnParticle(Particle.DUST, brew, 2, .3, .08, .3, 0, dust);
        if (frame % 6 == 0) room.world.spawnParticle(Particle.WHITE_SMOKE, brew, 1, .2, .05, .2, .01);
        if (!AlchemistMotion.flows(frame)) return;
        Location from = at(room, mouth());
        var drop = new Particle.DustOptions(COLORS[AlchemistMotion.held(frame)], .8f);
        for (double y = from.getY(); y > brew.getY(); y -= .22) {
            Location at = from.clone();
            at.setY(y);
            room.world.spawnParticle(Particle.DUST, at, 1, .02, .03, .02, 0, drop);
        }
    }

    /** The middle of the brew in the kettle, from his feet. */
    static Vector3f brew() {
        return new Vector3f(Part.WYWAR.joint).setComponent(1, 11.4f * SCALE / 16);
    }

    /** Where the potion leaves the flask when he pours, from his feet. */
    static Vector3f mouth() {
        Transformation flask = pose(Part.KOLBA, AlchemistMotion.POURS, AlchemistMotion.WORK);
        return flask.getLeftRotation().transform(new Vector3f(MOUTH)).add(flask.getTranslation());
    }

    /** A place on the square, given from his feet with his turn. */
    private static Location at(Expedition room, Vector3f from) {
        Spot spot = Colosseum.keeper(Colosseum.ALCHEMIST_STATION);
        Vector3f way = new Vector3f(from).rotateY((float) -Math.toRadians(spot.yaw()));
        return room.center().add(spot.x() + way.x, way.y, spot.z() + way.z);
    }

    private void show(Part part, int frame) {
        if (parts.get(part).entity instanceof ItemDisplay shown) shown.setItemStack(item(part.model(frame)));
    }

    private void move(Part part, Arm arm) {
        if (!(parts.get(part).entity instanceof ItemDisplay shown)) return;
        shown.setInterpolationDelay(0);
        shown.setInterpolationDuration(arm.ticks());
        shown.setTransformation(pose(part, arm, look));
    }

    /** What an arm does in this frame, for a figure that has just appeared. */
    static Arm arm(Part part, int frame) {
        return switch (part) {
            case PRAWA -> AlchemistMotion.stir(frame);
            case LEWA, KOLBA -> AlchemistMotion.pouring(frame) ? AlchemistMotion.POURS : AlchemistMotion.HOLDS;
            default -> AlchemistMotion.HOLDS;
        };
    }

    /** Where a part is when its arm is turned like this and he looks at {@code look}. */
    static Transformation pose(Part part, Arm arm, Look look) {
        Quaternionf turn = turn(part, arm, look);
        Vector3f middle = new Vector3f(part.joint).add(0, 0, arm.reach() * SCALE / 16);
        if (part == Part.GLOWA)
            middle.add(turn.transform(new Vector3f(0, NECK, 0))).sub(0, NECK, 0);
        return new Transformation(middle, turn, new Vector3f(SCALE), new Quaternionf());
    }

    private static Quaternionf turn(Part part, Arm arm, Look look) {
        Quaternionf turn = new Quaternionf();
        if (part == Part.GLOWA)
            return turn.rotateY((float) -Math.toRadians(look.aside())).rotateX((float) Math.toRadians(look.down()));
        return turn.rotateY((float) Math.toRadians(arm.aside()))
                .rotateX((float) -Math.toRadians(arm.up()))
                .rotateZ((float) Math.toRadians(arm.over()));
    }
}
