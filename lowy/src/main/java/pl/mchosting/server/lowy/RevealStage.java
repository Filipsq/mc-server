package pl.mchosting.server.lowy;

import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;
import org.joml.Matrix4f;

/**
 * The view of a roll: the captions before the hunter's eyes and the camera, which comes closer while
 * the second die still rolls, is knocked by every lucky throw and moves in for the result.
 */
final class RevealStage {
    /** How far before the eyes the captions hang. */
    private static final double CAPTION_AHEAD = 3;

    /** Ticks the camera takes from where it watched the attack to where it watches the roll. */
    private static final double APPROACH_TICKS = 9;

    /** The rarity while it is rolled, then the details of the result. */
    private static final float ROLL_SCALE = .8f;

    private static final float DETAILS_SCALE = .55f;
    private static final int POP_TICKS = 5;
    /** Ticks the odds of a result count up, for common and for legendary catches. */
    private static final int COUNT_TICKS = 8;

    private static final int EPIC_COUNT_TICKS = 22;
    /** Other animals keep so many blocks off the line between the camera and the catch. */
    private static final double ROOM = 1.5;
    /** How far over the middle of the catch the camera watches the roll from. */
    private static final double LIFT = 1.05;
    /** So far to each side of the catch everything should be seen. */
    private static final double RING = 2.2;

    private final RevealShow show = new RevealShow();
    /** The size at which the animal is rolled, as a part of the one it had when it was hit. */
    private final double shrinks;

    private Plugin plugin;
    private Player player;
    private TextDisplay label;
    private TextDisplay name;
    private int tick;
    private int stepAt = -100;

    private Specimen result;
    private float nameScale;

    /** Blocks the camera stays higher than usual, to look over a ridge. */
    private double raised;

    private Vector axis;
    private double initial;
    private double near;
    private int epicSince = -1;

    RevealStage(double shrinks) {
        this.shrinks = shrinks;
    }

    /** The camera stands so many blocks higher than usual, and stays so. */
    void raise(double blocks) {
        raised = blocks;
    }

    /** Shows the rarity the roll reached; {@code first} is the start, before any throw. */
    void stage(Plugin owner, Player viewer, Entity mob, Rarity rarity, boolean first) {
        plugin = owner;
        player = viewer;
        show.change(owner, viewer, mob.getLocation().add(0, mob.getHeight() * .5, 0), rarity, tick);
        if (label == null) label = caption(mob.getLocation(), ROLL_SCALE);
        if (first) return;
        stepAt = tick;
        label.text(Text.text(Text.paint(rarity.color(), "<b>" + rarity.displayName() + "</b>") + "\n<white>1 na "
                + Text.number(rarity.minOdds())));
        pop(label, ROLL_SCALE);
    }

    private TextDisplay caption(Location at, float scale) {
        TextDisplay text = at.getWorld().spawn(at, TextDisplay.class, d -> {
            d.setPersistent(false);
            d.setVisibleByDefault(false);
            d.setBillboard(Display.Billboard.CENTER);
            d.setShadowed(true);
            d.setSeeThrough(true);
            d.setBackgroundColor(Color.fromARGB(0));
            d.setTeleportDuration(1);
            d.setLineWidth(600);
            d.setTransformationMatrix(new Matrix4f().scale(scale));
        });
        player.showEntity(plugin, text);
        return text;
    }

    /** The text jumps in big and settles to its size. */
    private void pop(TextDisplay text, float scale) {
        text.setInterpolationDuration(0);
        text.setTransformationMatrix(new Matrix4f().scale(scale * 1.55f));
        plugin.getServer()
                .getScheduler()
                .runTaskLater(
                        plugin,
                        () -> {
                            if (!text.isValid()) return;
                            text.setInterpolationDelay(0);
                            text.setInterpolationDuration(POP_TICKS);
                            text.setTransformationMatrix(new Matrix4f().scale(scale));
                        },
                        2L);
    }

    /** How far from an animal its roll is watched: it grows, so farther from bigger ones. */
    static double distance(double height) {
        return 4 + height * 2.5;
    }

    /** Where the camera watches the roll of an animal from, {@code height} tall, when it stands {@code away} from it. */
    static Location place(Location feet, double height, Vector away, double raised) {
        return feet.clone().add(away.clone().multiply(distance(height))).add(0, height * .5 + LIFT + raised, 0);
    }

    /**
     * True for an animal that walks or flies between the camera and the catch, or right next to the camera.
     * {@code middle} is its middle, {@code size} its height or width, whichever is more.
     */
    static boolean inTheWay(Vector camera, Vector caught, Vector middle, double size) {
        Vector way = caught.clone().subtract(camera);
        double along = middle.clone().subtract(camera).dot(way) / Math.max(1e-6, way.lengthSquared());
        if (along > .85) return false;
        Vector nearest = camera.clone().add(way.multiply(Math.max(0, along)));
        return nearest.distance(middle) < ROOM + size / 2;
    }

    /** The end of the roll: the name of the catch in big letters, its odds and its income. */
    void result(Component fancyName, Specimen specimen) {
        if (label == null) return;
        result = specimen;
        nameScale = nameScale(specimen.displayName().length());
        name = caption(label.getLocation(), nameScale);
        name.text(fancyName);
        pop(name, nameScale);
        label.setInterpolationDuration(0);
        label.setTransformationMatrix(new Matrix4f().scale(DETAILS_SCALE));
        details(0);
    }

    /** As big as fits before the eyes: a bold letter is about 7 pixels wide, 40 pixels are a block. */
    static float nameScale(int letters) {
        double width = Math.max(1, letters) * 7 / 40.0;
        return (float) Math.clamp(4.1 / width, .55, 1.35);
    }

    private void details(int since) {
        Rarity rarity = result.rarity();
        int ticks = rarity.compareTo(Rarity.LEGENDARNY) >= 0 ? EPIC_COUNT_TICKS : COUNT_TICKS;
        if (since > ticks) return;
        boolean rolled = result.odds() > 1;
        String odds = rolled
                ? " <dark_gray>•</dark_gray> <white>1 na "
                        + Text.number(RevealMotion.countUp(result.odds(), since, ticks)) + "</white>"
                : "";
        // The coins pop out above the animal first; the line stays empty until the odds are counted.
        String income = rolled && since < ticks ? " " : "<gold>+" + Money.format(result.income()) + " ⛁/s";
        label.text(Text.text("<b>" + Text.paint(rarity.color(), rarity.displayName()) + "</b>" + odds + "\n" + income));
        if (rolled && since > 0 && since % 2 == 0) {
            player.playSound(player, "block.note_block.hat", SoundCategory.PLAYERS, .35f, 1f + since / (float) ticks);
        }
    }

    /**
     * Every tick of the roll. The animal should be at {@code place} now. {@code tension} runs from 0 to 1 while one
     * six lies, {@code charge} while a legendary or rarer throw is decided.
     */
    void frame(
            Player viewer,
            Entity mob,
            Location place,
            ItemDisplay camera,
            int age,
            int end,
            Particle.DustOptions dust,
            double charge,
            double tension) {
        tick = age;
        if (near == 0) near = distance(mob.getHeight() * shrinks);
        Location middle = place.clone().add(0, mob.getHeight() * .5, 0);
        Location eye = camera != null && camera.isValid() ? camera.getLocation() : viewer.getEyeLocation();
        double radius = Math.max(1.05, Math.max(mob.getWidth(), mob.getHeight()) * .7);
        if (result != null) details(age - end);
        if (age >= 10 && camera != null && camera.isValid()) {
            eye = film(camera, middle, radius, age, end, tension, eye);
        }
        captions(eye);
        show.frame(middle, radius, age, end, dust, charge);
    }

    private Location film(
            ItemDisplay camera, Location middle, double radius, int age, int end, double tension, Location eye) {
        if (axis == null) {
            axis = camera.getLocation().toVector().subtract(middle.toVector()).setY(0);
            initial = Math.max(4, axis.length());
            if (axis.lengthSquared() < .01) axis = new Vector(0, 0, -1);
            axis.normalize();
            camera.setTeleportDuration(2);
        }
        double start = initial + (near - initial) * RevealMotion.ease((age - 10) / APPROACH_TICKS);
        double t = RevealMotion.ease((age - 10.0) / Math.max(1, end - 10));
        Vector outward = axis.clone().rotateAroundY(.2 * Math.sin(age * .05));
        double distance = Math.max(start * (1 + .2 * t), radius * 3.2);
        double lift = LIFT + .35 * t + raised;
        if (show.epic()) {
            // From legendary on, the camera slowly swings around the animal.
            if (epicSince < 0) epicSince = age;
            int epic = age - epicSince;
            double weight = RevealMotion.ease(epic / 20.0);
            outward.rotateAroundY(weight * RevealMotion.swing(epic));
            lift += weight * .6 * Math.sin(epic * .03);
        }
        distance *= 1 - .17 * tension;
        distance -= .6 * RevealMotion.kick(age - stepAt);
        if (age >= end) {
            double closer = RevealMotion.ease((age - end) / 14.0);
            distance *= 1 - .14 * closer;
            lift -= .3 * closer;
        }
        Location view = middle.clone().add(outward.multiply(distance)).add(0, lift, 0);
        // The result: the animal moves a little down, so the name has room above it.
        Location look = middle.clone().add(0, age >= end ? .45 * radius * RevealMotion.ease((age - end) / 8.0) : 0, 0);
        view.setDirection(look.toVector().subtract(view.toVector()));
        return clear(middle, view) && camera.teleport(view) ? view : eye;
    }

    /** True if nothing solid stands between the animal and the camera. */
    static boolean clear(Location middle, Location view) {
        Vector way = view.toVector().subtract(middle.toVector());
        double length = way.length();
        return view.getBlock().isPassable()
                && (length < .1
                        || middle.getWorld()
                                        .rayTraceBlocks(middle, way.normalize(), length, FluidCollisionMode.NEVER, true)
                                == null);
    }

    /**
     * How much of the picture walls, ridges and trees would cover: the ground around the catch, where the dice
     * land and the little animals stand, and the edges of the picture right before the camera. 0 for a free view.
     */
    static int hidden(Location feet, Location view) {
        Vector ahead = feet.toVector().subtract(view.toVector()).setY(0).normalize();
        Vector side = new Vector(-ahead.getZ(), 0, ahead.getX());
        int hidden = 0;
        for (int hand = -1; hand <= 1; hand++) {
            Location floor =
                    feet.clone().add(side.clone().multiply(hand * RING)).add(0, .4, 0);
            if (!floor.getBlock().isPassable()) floor.add(0, 1, 0);
            if (!clear(floor, view)) hidden += 2;
        }
        for (int near = 1; near <= 3; near++) {
            Location before = view.clone().add(ahead.clone().multiply(near));
            for (int hand = -1; hand <= 1; hand += 2) {
                if (!passable(before, side, hand * near * .5)) hidden += 2;
                if (!passable(before, side, hand * near)) hidden++;
            }
        }
        return hidden;
    }

    private static boolean passable(Location at, Vector side, double aside) {
        return at.clone().add(side.clone().multiply(aside)).getBlock().isPassable();
    }

    private void captions(Location eye) {
        if (label == null) return;
        place(label, eye, result == null ? .6 : .68);
        if (name != null) place(name, eye, .98);
    }

    private static void place(TextDisplay text, Location eye, double above) {
        Location up = eye.clone();
        up.setPitch(eye.getPitch() - 90);
        text.teleport(eye.clone()
                .add(eye.getDirection().multiply(CAPTION_AHEAD))
                .add(up.getDirection().multiply(above)));
    }

    void clear() {
        show.clear();
        if (label != null) label.remove();
        if (name != null) name.remove();
        label = null;
        name = null;
    }
}
