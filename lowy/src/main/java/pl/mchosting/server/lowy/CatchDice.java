package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;
import org.joml.Matrix4f;

/**
 * The two dice of a catch: thrown by the hunter, they bounce off the ground before the animal and stop
 * beside it ({@link DiceThrow}). Shown only to the hunter.
 */
final class CatchDice {
    private static final float SIZE = .82f;
    private static final Color GOLD = Color.fromRGB(255, 208, 55);

    private final List<DiceRoll.Pair> rounds;
    private final double pace;
    private final List<ItemDisplay> dice = new ArrayList<>(2);
    private final Point[] hands = new Point[2];
    private final boolean[] resting = new boolean[2];
    private final boolean[] bounced = new boolean[2];
    private Vector right = new Vector(1, 0, 0);
    private Vector near = new Vector(0, 0, -1);
    private ItemStack spinning;
    private boolean packed;
    private int round = -1;

    CatchDice(List<DiceRoll.Pair> rounds, double pace) {
        this.rounds = rounds;
        this.pace = pace;
    }

    void spawn(Plugin plugin, Player player, Entity target) {
        packed = player.hasResourcePack();
        spinning = new ItemStack(Material.QUARTZ_BLOCK);
        if (packed) spinning.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "lowy/kostka")));
        for (int i = 0; i < 2; i++) {
            ItemDisplay die = target.getWorld().spawn(target.getLocation(), ItemDisplay.class, d -> {
                d.setPersistent(false);
                d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                d.setVisibleByDefault(false);
                d.setItemStack(spinning);
                d.setBrightness(new Display.Brightness(15, 15));
                d.setTeleportDuration(1);
                d.setInterpolationDuration(1);
                d.setTransformationMatrix(new Matrix4f().scale(.001f));
            });
            dice.add(die);
            player.showEntity(plugin, die);
        }
    }

    /** How tense this tick is: one six lies and the other die still rolls ({@link DiceThrow#tension}). */
    double tension(int age, int step) {
        return step >= rounds.size() ? 0 : DiceThrow.of(rounds.get(step), step).tension(phase(age, step));
    }

    private double phase(int age, int step) {
        int start = RevealMotion.start(step, pace);
        return Math.clamp((age - start) / (double) (RevealMotion.cue(step, pace) - start), 0, 1);
    }

    /**
     * Every tick of the roll. The animal should be at {@code place} now, and {@code floor} is the height of the
     * ground the dice bounce off.
     */
    void frame(Player player, Entity target, Location place, int age, int step, Location eye, double floor) {
        if (step >= rounds.size()) {
            for (ItemDisplay die : dice) shrink(die);
            return;
        }
        int since = age - RevealMotion.start(step, pace);
        Location middle = place.clone().add(0, target.getHeight() * .5, 0);
        double radius = Math.max(1.05, Math.max(target.getWidth(), target.getHeight()) * .7);
        if (round != step) {
            // Back in the hand: tiny for a tick, so nobody sees the dice fly back.
            round = step;
            aim(eye, middle);
            for (int i = 0; i < 2; i++) {
                resting[i] = false;
                bounced[i] = false;
                ItemDisplay die = dice.get(i);
                die.setGlowing(false);
                shrink(die);
                Location hand = eye.clone()
                        .add(near.clone().multiply(-1.4))
                        .add(right.clone().multiply(side(i) * 1.5))
                        .add(0, -.9, 0);
                hands[i] = new Point(hand.getX(), hand.getY(), hand.getZ());
            }
            player.playSound(player, "entity.snowball.throw", SoundCategory.PLAYERS, .5f, .7f);
        }
        DiceThrow way = DiceThrow.of(rounds.get(step), step);
        double phase = phase(age, step);
        for (int i = 0; i < 2; i++) move(player, middle, eye, floor, radius, way, i, phase, since);
    }

    private void move(
            Player player,
            Location middle,
            Location eye,
            double floor,
            double radius,
            DiceThrow plan,
            int i,
            double phase,
            int since) {
        ItemDisplay die = dice.get(i);
        Location ground = middle.clone()
                .add(near.clone().multiply(radius + .7))
                .add(right.clone().multiply(side(i) * radius * .7));
        ground.setY(floor + SIZE / 2);
        Location place = middle.clone()
                .add(near.clone().multiply(.35))
                .add(right.clone().multiply(side(i) * (radius * .62 + 1)))
                .add(0, .15, 0);
        double way = plan.way(i, phase);
        Point at = DiceThrow.path(hands[i], point(ground), point(place), way);
        Location spot = new Location(die.getWorld(), at.x(), at.y(), at.z());
        die.teleport(spot);

        Matrix4f turn = new Matrix4f();
        Vector look = eye.toVector().subtract(spot.toVector());
        turn.rotateY((float) Math.atan2(look.getX(), look.getZ()))
                .rotateX((float) -Math.atan2(look.getY(), Math.hypot(look.getX(), look.getZ())));
        double spin = plan.turnsLeft(i, phase) * Math.PI * 2;
        turn.rotateXYZ((float) (spin * side(i) * .9), (float) (spin * .7), 0);

        double size = SIZE * Math.min(1, since / 3.0);
        if (way >= 1) {
            if (!resting[i]) land(player, die, spot, plan.face(i));
            double rested = (phase - plan.rest(i)) * RevealMotion.interval(round, pace);
            size *= 1 + .32 * Math.exp(-rested / 2) * Math.cos(rested * .9);
        } else {
            size *= 1 + .12 * plan.tension(phase);
            if (way >= DiceThrow.BOUNCE && !bounced[i]) bounce(player, ground, i);
        }
        die.setInterpolationDelay(0);
        die.setTransformationMatrix(turn.scale((float) Math.max(.001, size)));
    }

    private void bounce(Player player, Location ground, int i) {
        bounced[i] = true;
        player.spawnParticle(Particle.POOF, ground.clone().subtract(0, SIZE / 2, 0), 5, .12, .02, .12, .03, null, true);
        player.playSound(player, "block.wood.hit", SoundCategory.PLAYERS, .8f, i == 0 ? 1.5f : 1.7f);
    }

    /** The die stops: its face turns to the hunter, a six in gold. */
    private void land(Player player, ItemDisplay die, Location at, int face) {
        resting[die == dice.getFirst() ? 0 : 1] = true;
        if (packed) {
            ItemStack shown = spinning.clone();
            shown.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "lowy/face_" + face)));
            die.setItemStack(shown);
        }
        boolean six = face == 6;
        die.setGlowColorOverride(six ? GOLD : Color.WHITE);
        die.setGlowing(true);
        player.spawnParticle(Particle.END_ROD, at, six ? 9 : 3, .28, .28, .28, .04, null, true);
        player.playSound(
                player,
                six ? "block.amethyst_block.chime" : "block.note_block.hat",
                SoundCategory.PLAYERS,
                six ? .9f : .6f,
                six ? 1.5f : .8f);
    }

    private void aim(Location eye, Location middle) {
        Vector look = middle.toVector().subtract(eye.toVector()).setY(0);
        if (look.lengthSquared() < .001) return;
        near = look.clone().normalize().multiply(-1);
        right = new Vector(-look.getZ(), 0, look.getX()).normalize();
    }

    private void shrink(ItemDisplay die) {
        die.setItemStack(spinning);
        die.setInterpolationDelay(0);
        die.setTransformationMatrix(new Matrix4f().scale(.001f));
    }

    private static int side(int die) {
        return die == 0 ? -1 : 1;
    }

    private static Point point(Location at) {
        return new Point(at.getX(), at.getY(), at.getZ());
    }

    void remove() {
        dice.forEach(Entity::remove);
        dice.clear();
    }
}
