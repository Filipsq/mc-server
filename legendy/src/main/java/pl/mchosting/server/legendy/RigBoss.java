package pl.mchosting.server.legendy;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;

/**
 * Shows a boss with a real skeleton: one item display per bone, moved every other tick to where {@link KingMotion}
 * wants it, with the client blending in between. {@link BossModel} hands the goblin king over to this class; the other
 * bosses still are its four stiff parts.
 *
 * <p>The fight runs in frames of five ticks and allows the model five ticks of movement each frame, so a frozen
 * boss (no frame, no ticks) stands still in the middle of his move and goes on from there.
 */
final class RigBoss {
    /** Name of the models and of the bone table of every region's boss; null while it has no skeleton yet. */
    private static final String[] KEYS = {"king", null, null, null, null, null, null, null, null, null};

    /** Ticks between two poses, and how long the client blends into one: a little longer, which hides a late packet. */
    private static final int EVERY = 2, BLEND = 3;
    /** How far he turns in one tick, in radians: while he walks, and while he starts an attack. */
    private static final float TURN = .09f, SNAP = .22f;

    private final String key;
    private final Rig rig;
    private final KingMotion motion;
    private final Location base;
    private final List<ItemDisplay> bones = new ArrayList<>();
    private final int blade;

    private int clock, allowed;
    private float aim, yaw;
    private double pace;
    private boolean flash, first = true;

    static boolean has(int zone) {
        return KEYS[zone] != null;
    }

    /** Names of the models of every boss with a skeleton, both phases (checked against the resource pack). */
    static List<String> models() {
        List<String> out = new ArrayList<>();
        for (String key : KEYS)
            if (key != null)
                for (Rig.Bone bone : load(key).bones()) {
                    out.add("legendy/" + key + "_" + bone.name());
                    out.add("legendy/" + key + "_fury_" + bone.name());
                }
        return out;
    }

    static Rig load(String key) {
        try (var in = new BufferedReader(new InputStreamReader(
                Objects.requireNonNull(RigBoss.class.getResourceAsStream("/bossowie/" + key + ".txt")),
                StandardCharsets.UTF_8))) {
            return Rig.parse(in.lines().toList());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** @param still a figure for the gallery: it stands ready at once and never moves */
    RigBoss(Location at, int zone, boolean still) {
        key = KEYS[zone];
        rig = load(key);
        blade = rig.index("axe");
        motion = new KingMotion(rig, 0, !still);
        base = at.clone();
        base.setYaw(0);
        base.setPitch(0);
        for (Rig.Bone bone : rig.bones())
            bones.add(base.getWorld().spawn(base, ItemDisplay.class, e -> {
                e.setPersistent(false);
                e.setItemStack(item(bone.name(), false));
                e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                e.setBrightness(new Display.Brightness(15, 15));
                e.setTeleportDuration(5);
                e.setTransformation(new Transformation(
                        new Vector3f(), new Quaternionf(), new Vector3f(still ? 1 : .01f), new Quaternionf()));
            }));
        if (still) show(motion.tick(), 0);
    }

    private ItemStack item(String bone, boolean fury) {
        ItemStack item = new ItemStack(Material.CARVED_PUMPKIN);
        String path = "legendy/" + key + (fury ? "_fury_" : "_") + bone;
        item.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", path)));
        return item;
    }

    void awaken() {
        for (int i = 0; i < bones.size(); i++)
            bones.get(i).setItemStack(item(rig.bones().get(i).name(), true));
    }

    void rage() {
        motion.rage();
    }

    /** The attack that was just announced lands in {@code ticks}. */
    void attack(int move, int ticks) {
        // The client needs a moment to blend into a pose, so the blade starts down that much earlier.
        motion.attack(move, clock + ticks - EVERY);
    }

    void tire(int ticks) {
        motion.tire(ticks);
    }

    void calm() {
        motion.calm();
    }

    void hit() {
        motion.hurt(Math.random() < .5);
        for (ItemDisplay bone : bones) {
            bone.setGlowColorOverride(Color.RED);
            bone.setGlowing(true);
        }
        flash = true;
    }

    void moveTo(Location to, double distance) {
        pace = distance / 5;
        base.set(to.getX(), to.getY(), to.getZ());
        for (ItemDisplay bone : bones) bone.teleport(base);
    }

    void remove() {
        bones.forEach(ItemDisplay::remove);
        bones.clear();
    }

    /** The fight went on by one frame: the model may move for five more ticks, facing {@code aim}. */
    void frame(float aim, boolean dying) {
        if (flash) {
            for (ItemDisplay bone : bones) bone.setGlowing(false);
            flash = false;
        }
        if (dying) motion.die();
        this.aim = aim;
        if (first) yaw = aim;
        first = false;
        motion.walk(pace);
        pace = 0;
        allowed = Math.min(allowed + 5, 10);
    }

    /** Runs every server tick. */
    void tick() {
        if (allowed == 0 || bones.isEmpty()) return;
        allowed--;
        clock++;
        float off = wrap(aim - yaw);
        float most = motion.busy() ? motion.gathering() ? SNAP : 0 : motion.raging() ? 0 : TURN;
        float turn = Math.clamp(off, -most, most);
        yaw += turn;
        motion.turn(motion.busy() ? 0 : turn);
        motion.look(motion.busy() ? 0 : off);
        Stance stance = motion.tick();
        for (KingMotion.Cue cue : motion.cues()) play(cue);
        if (clock % EVERY == 0 || motion.swinging()) show(stance, motion.swinging() ? EVERY : BLEND);
    }

    private void show(Stance stance, int blend) {
        Rig.Placed[] placed = rig.solve(stance);
        Quaternionf body = new Quaternionf().rotateY(yaw + stance.spin);
        float scale = rig.scale() * motion.fading();
        for (int i = 0; i < placed.length; i++) {
            Vector3f at = body.transform(new Vector3f(placed[i].at())).mul(scale / 16);
            // An item display draws its item turned half a circle.
            Quaternionf turn = new Quaternionf(body).mul(placed[i].turn()).rotateY((float) Math.PI);
            ItemDisplay bone = bones.get(i);
            bone.setInterpolationDuration(blend);
            bone.setInterpolationDelay(0);
            bone.setTransformation(new Transformation(at, turn, new Vector3f(scale), new Quaternionf()));
            if (i == blade && motion.swinging()) {
                Vector3f edge =
                        placed[i].turn().transform(new Vector3f(0, -9, 16)).add(placed[i].at());
                body.transform(edge).mul(scale / 16);
                base.getWorld()
                        .spawnParticle(Particle.CRIT, base.clone().add(edge.x, edge.y, edge.z), 6, .25, .25, .25, .05);
            }
        }
    }

    private void play(KingMotion.Cue cue) {
        World world = base.getWorld();
        var floor = base.clone().subtract(0, 1, 0).getBlock().getBlockData();
        switch (cue) {
            case STEP -> {
                world.playSound(base, Sound.ENTITY_RAVAGER_STEP, .9f, .7f);
                world.spawnParticle(Particle.BLOCK, base.clone().add(0, .1, 0), 8, .6, .05, .6, floor);
            }
            case LAND -> {
                world.playSound(base, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 1.4f, .7f);
                world.spawnParticle(Particle.EXPLOSION, base.clone().add(0, .3, 0), 3, 1.2, .1, 1.2, 0);
                world.spawnParticle(Particle.BLOCK, base.clone().add(0, .2, 0), 90, 2, .2, 2, floor);
            }
            case ROAR -> world.playSound(base, Sound.ENTITY_RAVAGER_ROAR, 1.6f, .7f);
            case FALL -> {
                world.playSound(base, Sound.ENTITY_RAVAGER_DEATH, 1.4f, .7f);
                world.playSound(base, Sound.ITEM_MACE_SMASH_GROUND, 1.2f, .6f);
                world.spawnParticle(Particle.BLOCK, base.clone().add(0, .2, 0), 60, 1.8, .2, 1.8, floor);
            }
        }
    }

    private static float wrap(float angle) {
        return (float) Math.IEEEremainder(angle, 2 * Math.PI);
    }
}
