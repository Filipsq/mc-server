package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;
import org.joml.Matrix4f;

/**
 * One hunter at their shooting range: the golden field on the board, and what the shots of the weapon,
 * which shoots by itself, look and sound like. The rules are in {@link TrainingDrill}.
 */
final class TrainingSession {

    /** Ticks a shot flies from the hand to the board. */
    private static final int FLIGHT_TICKS = 3;
    /** Ticks the golden field glides to its next place. */
    private static final int GLIDE_TICKS = 6;

    private static final int PULSE_TICKS = 10;
    /** Width of the golden field; its model is a block wide. */
    private static final float FIELD_SIZE = 1.15f;
    /** After a golden hit the field is this much bigger for a moment. */
    private static final float FIELD_POP = 1.35f;

    private static final int POP_TICKS = 4;
    private static final double TRAIL_STEP = 0.4;
    /** No trail this near to the hunter's eyes: with a shot every second it would hang before them. */
    private static final double TRAIL_FROM = 2.2;

    /** The golden hits of a streak ring higher and higher, up to this many. */
    private static final int HIGHEST_NOTE = 10;

    /** A shot on its way to the board. */
    private record Flying(TrainingDrill.Shot shot, Location from, Location to, Particle trail, long since) {}

    private final Plugin plugin;
    private final Player player;
    private final RandomGenerator random;
    private final TrainingDrill drill;
    /** Middle of the painted front of the board. */
    private final Location board;

    private final BossBar bar = BossBar.bossBar(Component.empty(), 0f, BossBar.Color.BLUE, BossBar.Overlay.NOTCHED_10);
    private final boolean packed;
    private final ItemDisplay field;
    private final List<Flying> flying = new ArrayList<>();
    private Weapon held;
    private TrainingPose pose;
    private long ticks;
    private long popUntil;
    private int away;

    TrainingSession(Plugin plugin, Player player, Location board, RandomGenerator random) {
        this.plugin = plugin;
        this.player = player;
        this.board = board;
        this.random = random;
        this.drill = new TrainingDrill(random);
        this.packed = CrateShow.available(plugin.getServer());
        this.field = board.getWorld().spawn(on(drill.field()), ItemDisplay.class, display -> {
            display.setPersistent(false);
            display.addScoreboardTag(Pens.TAG);
            display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            display.setItemStack(fieldItem());
            display.setBrightness(new Display.Brightness(15, 15));
            display.setTeleportDuration(GLIDE_TICKS);
            display.setTransformationMatrix(facing(FIELD_SIZE));
        });
    }

    private ItemStack fieldItem() {
        ItemStack stack = ItemStack.of(Material.GOLD_BLOCK);
        if (packed) {
            stack.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "lowy/trening/zlote_pole")));
        }
        return stack;
    }

    /** Turns a model of the pack to the hunter: item displays show the north side of a model to the south. */
    private Matrix4f facing(float size) {
        return new Matrix4f().rotateY((float) (-Math.PI / 2)).scale(size, size, packed ? size : 0.15f);
    }

    private Location on(TrainingDrill.Mark mark) {
        return board.clone().add(0, mark.up(), mark.right());
    }

    BossBar bar() {
        return bar;
    }

    /** One tick; returns the shots that hit the board in it. */
    List<TrainingDrill.Shot> tick(Hunter hunter) {
        ticks++;
        Location eye = player.getEyeLocation();
        Vector look = eye.getDirection();
        Optional<TrainingDrill.Mark> aim =
                TrainingDrill.aim(point(eye.toVector()), point(look), point(board.toVector()));
        away = aim.isPresent() ? 0 : away + 1;
        drill.tick(aim, eye.getYaw(), eye.getPitch()).ifPresent(shot -> fire(hunter, eye, look, shot));
        if (ticks % PULSE_TICKS == 0 && ticks > popUntil) {
            boolean big = ticks / PULSE_TICKS % 2 == 0;
            resize(big ? FIELD_SIZE * 1.06f : FIELD_SIZE, PULSE_TICKS);
        }
        return land();
    }

    private static Point point(Vector vector) {
        return new Point(vector.getX(), vector.getY(), vector.getZ());
    }

    private void fire(Hunter hunter, Location eye, Vector look, TrainingDrill.Shot shot) {
        Vector right = new Vector(-look.getZ(), 0, look.getX()).normalize();
        Location muzzle = eye.clone()
                .add(look.clone().multiply(0.9))
                .add(right.multiply(0.32))
                .add(0, -0.26, 0);
        Particle trail = hunter.trail().map(TrailLook::particle).orElseGet(() -> WeaponLook.trail(hunter.weapon()));
        flying.add(new Flying(shot, muzzle, on(shot.at()), trail, ticks));
        // One shot a second for minutes on end: quieter than out hunting, and the same plain sounds for every weapon.
        String key = switch (hunter.weapon().kind()) {
            case BOW -> "entity.arrow.shoot";
            case CROSSBOW -> "item.crossbow.shoot";
            case GUN -> "entity.firework_rocket.blast";
            case THROWN -> "item.trident.throw";
        };
        play(key, 0.35f, ShotFeel.vary(1.2f, random));
    }

    private List<TrainingDrill.Shot> land() {
        List<TrainingDrill.Shot> landed = new ArrayList<>();
        World world = board.getWorld();
        for (Iterator<Flying> iterator = flying.iterator(); iterator.hasNext(); ) {
            Flying shot = iterator.next();
            long age = ticks - shot.since();
            Location before = between(shot, (age - 1) / (double) FLIGHT_TICKS);
            Location now = between(shot, age / (double) FLIGHT_TICKS);
            for (Point dot : ShotFeel.between(point(before.toVector()), point(now.toVector()), TRAIL_STEP)) {
                if (dot.x() - shot.from().getX() > TRAIL_FROM) {
                    world.spawnParticle(shot.trail(), dot.x(), dot.y(), dot.z(), 1, 0.02, 0.02, 0.02, 0);
                }
            }
            if (age >= FLIGHT_TICKS) {
                iterator.remove();
                landed.add(shot.shot());
                // Also when the shot gives nothing, because it came too soon after the last one.
                if (shot.shot().fieldMoves()) {
                    field.teleport(on(drill.field()));
                }
            }
        }
        return landed;
    }

    private static Location between(Flying shot, double part) {
        double t = Math.clamp(part, 0, 1);
        return shot.from()
                .clone()
                .add(shot.to().toVector().subtract(shot.from().toVector()).multiply(t));
    }

    /** A shot hit the board and gave {@code gained} range. */
    void score(TrainingDrill.Shot shot, long gained, TargetTier target) {
        World world = board.getWorld();
        Location at = on(shot.at()).add(-0.12, 0, 0);
        if (shot.gold()) {
            world.spawnParticle(Particle.WAX_ON, at, 14, 0.12, 0.25, 0.25, 6);
            world.spawnParticle(Particle.CRIT, at, 8, 0.05, 0.15, 0.15, 0.25);
            float note = 0.9f + 0.1f * Math.min(HIGHEST_NOTE, shot.streak());
            play("entity.arrow.hit_player", 0.6f, note);
            play("block.amethyst_block.chime", 0.9f, note);
            popUntil = ticks + POP_TICKS;
            resize(FIELD_SIZE * FIELD_POP, 0);
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> resize(FIELD_SIZE, POP_TICKS), 1L);
        } else {
            world.spawnParticle(
                    Particle.BLOCK,
                    at,
                    8,
                    0.05,
                    0.12,
                    0.12,
                    0,
                    Pens.head(target).createBlockData());
            world.spawnParticle(Particle.CRIT, at, 5, 0.05, 0.1, 0.1, 0.15);
            play("entity.arrow.hit", 0.6f, ShotFeel.vary(1.0f, random));
        }
        String number = "+" + Text.compact(gained);
        FloatingText.pop(
                plugin,
                player,
                at.clone().add(-0.25, 0.35, 0),
                Text.text(shot.gold() ? "<#ffd23a><b>" + number + "</b>" : "<aqua>" + number),
                shot.gold() ? 1.5f : 0.9f);
    }

    private void resize(float size, int ticksLong) {
        if (field.isValid()) {
            field.setInterpolationDelay(0);
            field.setInterpolationDuration(ticksLong);
            field.setTransformationMatrix(facing(size));
        }
    }

    private void play(String key, float volume, float pitch) {
        player.playSound(Sound.sound(Key.key(key), Sound.Source.PLAYER, volume, pitch));
    }

    /** The pose the weapon in the hand changes to in this tick, if it does. */
    Optional<TrainingPose> newPose(Weapon weapon) {
        TrainingPose now = drill.resting() ? TrainingPose.REST : TrainingPose.at(drill.load());
        if (!packed || weapon == held && now == pose) {
            return Optional.empty();
        }
        held = weapon;
        pose = now;
        return Optional.of(now);
    }

    /** What to tell the hunter while no shots come, if they do not. */
    Optional<Component> hint() {
        if (drill.resting()) {
            return Optional.of(Text.text("<yellow>Broń odpoczywa, bo od 15 minut nie ruszasz myszką."
                    + " <white>Rusz nią</white>, a strzela dalej."));
        }
        // A quick look around needs no hint.
        return away < TrainingDrill.SHOT_TICKS
                ? Optional.empty()
                : Optional.of(Text.text("<yellow>Spójrz na tarczę, a broń strzeli sama <dark_gray>•"
                        + " <white>Shift</white> <gray>kończy trening"));
    }

    void end() {
        field.remove();
        flying.clear();
        player.hideBossBar(bar);
    }
}
