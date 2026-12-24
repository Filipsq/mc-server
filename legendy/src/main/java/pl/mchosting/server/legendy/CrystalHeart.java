package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.text;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The crystal of a guarded room as players see and hear it: a stone as tall as two of them floating over a base, with
 * smaller ones round it that break off as it is hurt (models: {@code resourcepack/legendy_heart.py}). It also keeps its
 * health, its bar and the arrows on the floor that show where a wave comes from. The rules are in {@link Siege}; a
 * frame is one step of an expedition.
 */
final class CrystalHeart {
    /** How big the models are drawn: the base, the great stone and the circle on the floor. */
    private static final float BASE = 2, CORE = 2.6f, CIRCLE = 7;
    /** How high over the floor the tip of the great stone floats. */
    private static final float FLOAT = 1.05f;
    /** Height of the label. */
    private static final double TOP = 5.9;
    /** The smaller stones: height in blocks and how far they lean out, in degrees. */
    private static final float[][] STONES = {{1.75f, 24}, {1.35f, 34}, {1.55f, 27}, {1.2f, 38}, {1.65f, 22}};
    /** Where they stand on the base: blocks from the middle and over the floor. */
    private static final float STONE_OUT = .84f, STONE_UP = .7f;
    /** Turn of the great stone in a frame, in radians. */
    private static final float SPIN = .1f;
    /** Frames a piece flies, and the frame it is gone. */
    private static final int FLIGHT = 4, GONE = 11;
    /** Frames of the farewell once the room is over. */
    private static final int FAREWELL = 9;
    /** Arrows of one side, one behind the other. */
    private static final int ARROWS = 3;

    /** The light of the stone in every region, as painted by the script. */
    private static final int[] LIGHT = {
        0x26CEBA, 0x22B2DC, 0xAC5CE8, 0xF468A0, 0x54D65A, 0x34AAF6, 0xF680BE, 0xF8B422, 0x847AFA, 0x1EDCC8
    };

    /** A stone that has broken off: it flies out, falls and lies a moment. */
    private record Piece(
            ItemDisplay model, Vector3f from, Quaternionf stand, float size, float x, float z, int since) {}

    private final Location center;
    private final World world;
    private final int region;
    private final ItemDisplay base, circle, core;
    private final ItemDisplay[] stones = new ItemDisplay[Siege.SHARDS];
    private final TextDisplay label;
    private final BossBar bar;
    private final List<Piece> pieces = new ArrayList<>();
    private final List<ItemDisplay> arrows = new ArrayList<>();
    /** What stood where the invisible blocks are now. */
    private final Map<Block, BlockData> covered = new HashMap<>();

    private int health = Siege.HEALTH;
    private float turn;
    /** Frame of the last blow and where it came from, for the shiver. */
    private int struck = Integer.MIN_VALUE / 2;

    private double struckX, struckZ;
    /** Frame the last wave sets out: until then the arrows run. */
    private int arrowsUntil;
    /** Frame the farewell began, or -1. */
    private int leaving = -1;

    private boolean glowing;

    CrystalHeart(Location center, int region) {
        this.center = center.clone();
        this.center.setYaw(0);
        this.center.setPitch(0);
        this.region = region;
        world = center.getWorld();
        circle = part("krag_" + region, .03, scaled(0, CIRCLE, new Quaternionf()));
        base = part("cokol_" + region, 0, scaled(BASE / 2, BASE, new Quaternionf()));
        core = part("rdzen_" + region + "_0", 0, floating(0));
        for (int i = 0; i < stones.length; i++) stones[i] = part("odlamek_" + region, 0, standing(i));
        label = world.spawn(this.center.clone().add(0, TOP, 0), TextDisplay.class, e -> {
            e.setPersistent(false);
            e.setBillboard(Display.Billboard.CENTER);
            e.setShadowed(true);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTransformation(new Transformation(
                    new Vector3f(), new Quaternionf(), new Vector3f(1.5f, 1.5f, 1.5f), new Quaternionf()));
        });
        bar = Bukkit.createBossBar("", BarColor.BLUE, BarStyle.SEGMENTED_10);
        write();
        for (Block block : body(this.center)) {
            // A wall left behind by a server that went down in the middle of a fight is no part of the room.
            BlockData was = block.getType() == Material.BARRIER ? Material.AIR.createBlockData() : block.getBlockData();
            if (!block.isPassable() && block.getType() != Material.BARRIER) continue;
            covered.put(block, was);
            block.setType(Material.BARRIER, false);
        }
    }

    /** The blocks nobody can walk through while the crystal stands. */
    private static List<Block> body(Location center) {
        Block foot = center.getBlock();
        List<Block> blocks = new ArrayList<>(
                List.of(foot, foot.getRelative(1, 0, 0), foot.getRelative(-1, 0, 0), foot.getRelative(0, 0, 1)));
        blocks.add(foot.getRelative(0, 0, -1));
        for (int y = 1; y <= 3; y++) blocks.add(foot.getRelative(0, y, 0));
        return blocks;
    }

    /** Takes away the invisible blocks a server that went down in the middle of a fight has left in a room. */
    static void sweep(Location center) {
        for (Block block : body(center)) if (block.getType() == Material.BARRIER) block.setType(Material.AIR, false);
    }

    private Color light() {
        return Color.fromRGB(LIGHT[region]);
    }

    private ItemDisplay part(String model, double height, Transformation shape) {
        return world.spawn(center.clone().add(0, height, 0), ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(item(model));
            e.setBrightness(new Display.Brightness(15, 15));
            e.setViewRange(1.5f);
            e.setInterpolationDuration(Puppet.FRAME);
            e.setTransformation(shape);
        });
    }

    private static ItemStack item(String model) {
        ItemStack item = new ItemStack(Material.AMETHYST_SHARD);
        item.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "legendy/krysztal/" + model)));
        return item;
    }

    private static Transformation scaled(float height, float size, Quaternionf turn) {
        return new Transformation(new Vector3f(0, height, 0), turn, new Vector3f(size, size, size), new Quaternionf());
    }

    /** The great stone this many frames after the last blow that shook it; it bobs slowly up and down. */
    private Transformation floating(int now) {
        float bob = .09f * (float) Math.sin(now * .28), shiver = now - struck < 2 ? now == struck ? 1 : -.5f : 0;
        // The model hangs from the middle of its lower half.
        return new Transformation(
                new Vector3f((float) struckX * .16f * shiver, FLOAT + CORE / 2 + bob, (float) struckZ * .16f * shiver),
                new Quaternionf()
                        .rotateZ(-.07f * (float) struckX * shiver)
                        .rotateX(.07f * (float) struckZ * shiver)
                        .rotateY(turn),
                new Vector3f(CORE, CORE, CORE),
                new Quaternionf());
    }

    private static float angle(int stone) {
        return (float) Math.toRadians(72 * stone + 20);
    }

    /** How the i-th small stone stands on the base. */
    private static Quaternionf lean(int stone) {
        return new Quaternionf().rotateY(-angle(stone)).rotateZ(-(float) Math.toRadians(STONES[stone][1]));
    }

    private static Transformation standing(int stone) {
        Quaternionf lean = lean(stone);
        float size = STONES[stone][0];
        return new Transformation(foot(stone, lean), lean, new Vector3f(size, size, size), new Quaternionf());
    }

    /** The middle of the i-th small stone. */
    private static Vector3f foot(int stone, Quaternionf lean) {
        return new Vector3f(0, STONES[stone][0] / 2, 0)
                .rotate(lean)
                .add(STONE_OUT * (float) Math.cos(angle(stone)), STONE_UP, STONE_OUT * (float) Math.sin(angle(stone)));
    }

    private static void morph(Display display, Transformation shape) {
        display.setInterpolationDelay(0);
        display.setTransformation(shape);
    }

    int health() {
        return health;
    }

    boolean whole() {
        return health > 0;
    }

    private void write() {
        String colour = health > 50 ? "<aqua>" : health > 25 ? "<yellow>" : "<red>";
        int full = Math.clamp((health + 9) / 10, 0, 10);
        label.text(text("<white><bold>Kryształ</bold>  " + colour + health + "%<newline>" + colour + "▰".repeat(full)
                + "<dark_gray>" + "▰".repeat(10 - full)));
        bar.setTitle("Kryształ • " + health + "%");
        bar.setProgress((double) health / Siege.HEALTH);
        bar.setColor(health > 50 ? BarColor.BLUE : health > 25 ? BarColor.YELLOW : BarColor.RED);
    }

    /** Shows for a while, with arrows on the floor from all four sides, that a wave sets out in frame {@code until}. */
    void call(double reach, int until) {
        arrowsUntil = until;
        arrows.forEach(ItemDisplay::remove);
        arrows.clear();
        for (int side = 0; side < 4; side++) {
            double x = Math.cos(Siege.angle(side)), z = -Math.sin(Siege.angle(side));
            for (int k = 0; k < ARROWS; k++) {
                double r = 4.4 + (reach - 4.4) * k / (ARROWS - 1);
                ItemDisplay arrow = part("strzalka", .05, arrow(x, z, 1.1f));
                arrow.teleport(center.clone().add(x * r, .05, z * r));
                arrows.add(arrow);
            }
        }
        world.playSound(center, Sound.BLOCK_BELL_RESONATE, .9f, .8f);
        world.playSound(center, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 1.4f, .7f);
    }

    /** An arrow that lies on side (x, z) and points to the middle: the model points to the south as it is drawn. */
    private static Transformation arrow(double x, double z, float size) {
        return scaled(0, size, new Quaternionf().rotateY((float) Math.atan2(-x, -z)));
    }

    /** A blow has reached the crystal. */
    void hit(int damage, Location from, List<Player> party, int now) {
        if (!whole()) return;
        int before = health;
        health = Math.max(0, health - damage);
        double x = center.getX() - from.getX(), z = center.getZ() - from.getZ(), far = Math.max(.01, Math.hypot(x, z));
        boolean first = struck != now;
        struck = now;
        struckX = x / far;
        struckZ = z / far;
        write();
        Location at = center.clone().add(-struckX * .9, 1.6 + Math.random() * 1.6, -struckZ * .9);
        world.spawnParticle(Particle.DUST, at, 10, .3, .4, .3, 0, new Particle.DustOptions(light(), 1.3f));
        world.spawnParticle(Particle.BLOCK, at, 12, .25, .3, .25, 0, Material.AMETHYST_BLOCK.createBlockData());
        if (!whole()) {
            shatter(now);
            return;
        }
        // One sound for all the blows of a frame.
        if (first) world.playSound(center, Sound.BLOCK_AMETHYST_BLOCK_HIT, 1.6f, .7f + .5f * health / Siege.HEALTH);
        glow(true);
        for (int i = Siege.shards(health); i < Siege.shards(before); i++) breakOff(i, now);
        int cracks = Siege.cracks(health);
        if (cracks == Siege.cracks(before)) return;
        core.setItemStack(item("rdzen_" + region + "_" + cracks));
        world.playSound(center, Sound.BLOCK_GLASS_BREAK, 1.2f, .6f);
        world.playSound(center, Sound.BLOCK_AMETHYST_CLUSTER_BREAK, 1.6f, .6f);
        if (cracks > 1)
            for (Player player : party)
                LegendsHud.whisper(
                        player, (cracks == 2 ? "<yellow>" : "<red>") + "Kryształ pęka • " + health + "%", 40);
    }

    private void glow(boolean on) {
        if (glowing == on) return;
        glowing = on;
        core.setGlowing(on);
        if (on) core.setGlowColorOverride(Color.WHITE);
    }

    /** The i-th small stone comes off and falls beside the base. */
    private void breakOff(int stone, int now) {
        ItemDisplay model = stones[stone];
        if (model == null) return;
        stones[stone] = null;
        Quaternionf lean = lean(stone);
        float far = 2.6f + (float) Math.random();
        pieces.add(new Piece(
                model,
                foot(stone, lean),
                lean,
                STONES[stone][0],
                far * (float) Math.cos(angle(stone)),
                far * (float) Math.sin(angle(stone)),
                now));
        world.playSound(center, Sound.BLOCK_AMETHYST_CLUSTER_BREAK, 1.4f, .9f);
    }

    /** The crystal is lost: it bursts into pieces, and only the base stays. */
    private void shatter(int now) {
        Location heart = center.clone().add(0, 3, 0);
        var random = ThreadLocalRandom.current();
        for (int i = 0; i < stones.length; i++) breakOff(i, now);
        for (int i = 0; i < 12; i++) {
            float size = .8f + random.nextFloat() * .9f, far = 2.6f + random.nextFloat() * 2.6f;
            double angle = (i + random.nextDouble()) * Math.PI / 6;
            Quaternionf stand =
                    new Quaternionf().rotateXYZ(random.nextFloat() * 6, random.nextFloat() * 6, random.nextFloat() * 6);
            Vector3f from = new Vector3f(
                    .4f * (float) Math.cos(angle), 1.6f + 3 * random.nextFloat(), .4f * (float) Math.sin(angle));
            ItemDisplay model = part(
                    "odlamek_" + region,
                    0,
                    new Transformation(from, stand, new Vector3f(size, size, size), new Quaternionf()));
            pieces.add(new Piece(
                    model, from, stand, size, far * (float) Math.cos(angle), far * (float) Math.sin(angle), now));
        }
        core.remove();
        circle.remove();
        label.remove();
        bar.removeAll();
        world.spawnParticle(Particle.FLASH, heart, 1, 0, 0, 0, 0, light());
        world.spawnParticle(Particle.DUST, heart, 120, 1, 1.4, 1, 0, new Particle.DustOptions(light(), 2));
        world.spawnParticle(Particle.BLOCK, heart, 90, .8, 1.3, .8, .1, Material.AMETHYST_BLOCK.createBlockData());
        world.playSound(center, Sound.BLOCK_GLASS_BREAK, 2, .5f);
        world.playSound(center, Sound.ENTITY_GENERIC_EXPLODE, .8f, 1.3f);
        world.playSound(center, Sound.BLOCK_BEACON_DEACTIVATE, 1.4f, .8f);
    }

    /** One frame while the room is being fought for. */
    void step(Collection<Player> party, int now) {
        pieces(now);
        if (now >= arrowsUntil) {
            arrows.forEach(ItemDisplay::remove);
            arrows.clear();
        }
        for (int i = 0; i < arrows.size(); i++) {
            // The light runs along the arrows, from the edge of the room to the crystal.
            boolean lit = (i % ARROWS + now) % ARROWS == 0;
            double angle = Siege.angle(i / ARROWS);
            morph(arrows.get(i), arrow(Math.cos(angle), -Math.sin(angle), lit ? 2 : 1.2f));
        }
        if (!whole()) return;
        for (Player player : List.copyOf(bar.getPlayers())) if (!party.contains(player)) bar.removePlayer(player);
        party.forEach(bar::addPlayer);
        if (now > struck) glow(false);
        turn += SPIN;
        morph(core, floating(now));
        if (now % 3 == 0)
            world.spawnParticle(
                    Particle.DUST,
                    center.clone().add(0, 2.8, 0),
                    2,
                    .7,
                    1.2,
                    .7,
                    0,
                    new Particle.DustOptions(light(), .8f));
        // A stone in danger beats like a heart.
        if (health <= 25 && now % 5 == 0) world.playSound(center, Sound.ENTITY_WARDEN_HEARTBEAT, 1.2f, 1.3f);
        else if (now % 18 == 0) world.playSound(center, Sound.BLOCK_AMETHYST_BLOCK_CHIME, .7f, .8f);
    }

    /** Moves what has broken off: up and out, down to the floor and at last into it. */
    private void pieces(int now) {
        pieces.removeIf(piece -> {
            int age = now - piece.since;
            if (age >= GONE || !piece.model.isValid()) {
                piece.model.remove();
                return true;
            }
            if (age < 1 || age > FLIGHT && age < GONE - 1) return false;
            float part = Math.min(1, (float) age / FLIGHT), rest = .2f * piece.size;
            Vector3f at = new Vector3f(
                    piece.from.x + (piece.x - piece.from.x) * part,
                    piece.from.y * (1 - part * part) + rest * part + 1.2f * (float) Math.sin(Math.PI * part),
                    piece.from.z + (piece.z - piece.from.z) * part);
            // It ends lying on its side, the tip away from the base.
            Quaternionf lying = new Quaternionf()
                    .rotateY(-(float) Math.atan2(piece.z, piece.x))
                    .rotateZ(-1.5f);
            float size = age == GONE - 1 ? .01f : piece.size;
            morph(
                    piece.model,
                    new Transformation(
                            at,
                            new Quaternionf(piece.stand).slerp(lying, part),
                            new Vector3f(size, size, size),
                            new Quaternionf()));
            return false;
        });
    }

    /** The room is over: the way through the middle is free again, and the crystal takes its leave. */
    void leave(int now) {
        leaving = now;
        arrows.forEach(ItemDisplay::remove);
        arrows.clear();
        bar.removeAll();
        uncover();
        if (!whole()) return;
        glow(false);
        label.remove();
        world.playSound(center, Sound.BLOCK_BEACON_ACTIVATE, 1, 1.5f);
        world.playSound(center, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 1.8f, 1.4f);
    }

    /** One frame of the farewell: a saved crystal spins up into the air and turns into light. False once it is over. */
    boolean fade(int now) {
        pieces(now);
        int age = now - leaving;
        if (age >= FAREWELL && pieces.isEmpty()) {
            remove();
            return false;
        }
        if (age > FAREWELL) return true;
        float part = (float) age / FAREWELL;
        if (whole()) {
            turn += .5f;
            boolean last = age >= FAREWELL - 2;
            float size = last ? .02f : CORE * (1 + .08f * part);
            morph(
                    core,
                    new Transformation(
                            new Vector3f(0, FLOAT + CORE / 2 + 1.6f * part * part, 0),
                            new Quaternionf().rotateY(turn),
                            new Vector3f(size, size, size),
                            new Quaternionf()));
            Location heart = center.clone().add(0, 3 + 1.6 * part, 0);
            world.spawnParticle(Particle.DUST, heart, 14, .6, 1.1, .6, 0, new Particle.DustOptions(light(), 1.2f));
            if (age == FAREWELL - 2) {
                world.spawnParticle(Particle.FLASH, heart, 1, 0, 0, 0, 0, light());
                world.spawnParticle(Particle.END_ROD, heart, 45, .3, .8, .3, .18);
                world.playSound(center, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 2, 1.4f);
            }
        }
        if (age < FAREWELL - 4) return true;
        // The base goes back into the ground it stands on, and what still grows on it goes with it.
        float down = -1.1f * (age - FAREWELL + 5) / 5f;
        morph(base, scaled(BASE / 2 + down, BASE, new Quaternionf()));
        morph(circle, scaled(0, Math.max(.01f, CIRCLE * (1 + down / 1.1f)), new Quaternionf()));
        for (int i = 0; i < stones.length; i++) {
            if (stones[i] == null) continue;
            Transformation stands = standing(i);
            stands.getTranslation().add(0, 2 * down, 0);
            morph(stones[i], stands);
        }
        return true;
    }

    private void uncover() {
        covered.forEach((block, was) -> {
            if (block.getType() == Material.BARRIER) block.setBlockData(was, false);
        });
        covered.clear();
    }

    void remove() {
        uncover();
        bar.removeAll();
        arrows.forEach(ItemDisplay::remove);
        arrows.clear();
        pieces.forEach(piece -> piece.model.remove());
        pieces.clear();
        for (ItemDisplay stone : stones) if (stone != null) stone.remove();
        base.remove();
        circle.remove();
        core.remove();
        label.remove();
    }
}
