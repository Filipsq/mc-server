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
 * Shows a boss with a real skeleton: one item display per bone, moved every other tick to where its {@link BossMotion}
 * wants it, with the client blending in between. {@link BossModel} hands the bosses named in {@link #KEYS} over to this
 * class; the others still are its four stiff parts.
 *
 * <p>The fight runs in frames of five ticks and allows the model five ticks of movement each frame, so a frozen
 * boss (no frame, no ticks) stands still in the middle of his move and goes on from there.
 */
final class RigBoss {
    /** Name of the models and of the bone table of every region's boss; null while it has no skeleton yet. */
    private static final String[] KEYS = {"king", "avar", "skeld", null, null, null, null, null, null, null};

    /** Ticks between two poses, and how long the client blends into one: a little longer, which hides a late packet. */
    private static final int EVERY = 2, BLEND = 3;
    /** How far he turns in one tick, in radians: while he walks, and while he starts an attack. */
    private static final float TURN = .09f, SNAP = .22f;

    private final String key;
    private final Rig rig;
    private final BossMotion motion;
    private final Location base;
    private final List<ItemDisplay> bones = new ArrayList<>();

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
        motion = switch (key) {
            case "avar" -> new AvarMotion(rig, 0, !still);
            case "skeld" -> new DragonMotion(rig, 0, !still);
            default -> new KingMotion(rig, 0, !still);
        };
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
        motion.awaken();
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
        for (BossMotion.Cue cue : motion.cues()) play(cue);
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
        }
        if (motion.swinging() && motion.edge() != null) {
            Vector3f edge = place(placed, motion.edge(), body, scale);
            base.getWorld()
                    .spawnParticle(Particle.CRIT, base.clone().add(edge.x, edge.y, edge.z), 6, .25, .25, .25, .05);
        }
        if (motion.breath() != null) breathe(placed, motion.breath(), body, scale);
    }

    /** Where a point of a bone is in the world, seen from the boss's feet. */
    private Vector3f place(Rig.Placed[] placed, BossMotion.Point point, Quaternionf body, float scale) {
        Rig.Placed bone = placed[rig.index(point.bone())];
        Vector3f at = bone.turn().transform(new Vector3f(point.at())).add(bone.at());
        return body.transform(at).mul(scale / 16);
    }

    /** A cone of frost out of the open mouth. */
    private void breathe(Rig.Placed[] placed, BossMotion.Point mouth, Quaternionf body, float scale) {
        Vector3f at = place(placed, mouth, body, scale);
        Vector3f way = body.transform(placed[rig.index(mouth.bone())].turn().transform(new Vector3f(0, -.12f, 1)));
        Location from = base.clone().add(at.x, at.y, at.z);
        for (int i = 0; i < 14; i++) {
            double wide = .22, speed = .45 + Math.random() * .35;
            base.getWorld()
                    .spawnParticle(
                            i % 3 == 0 ? Particle.CLOUD : Particle.SNOWFLAKE,
                            from,
                            0,
                            way.x + (Math.random() - .5) * wide,
                            way.y + (Math.random() - .5) * wide,
                            way.z + (Math.random() - .5) * wide,
                            speed);
        }
    }

    /** The sounds of a boss: a step, landing, a roar, a beat of the wings, the last cry, and how deep they are. */
    private record Voice(Sound step, Sound land, Sound roar, Sound fall, float pitch) {
        static Voice of(String key) {
            return switch (key) {
                case "avar" ->
                    new Voice(
                            Sound.ENTITY_IRON_GOLEM_STEP,
                            Sound.ITEM_MACE_SMASH_GROUND,
                            Sound.BLOCK_BELL_RESONATE,
                            Sound.ENTITY_IRON_GOLEM_DEATH,
                            1.15f);
                case "skeld" ->
                    new Voice(
                            Sound.ENTITY_RAVAGER_STEP,
                            Sound.ITEM_MACE_SMASH_GROUND_HEAVY,
                            Sound.ENTITY_ENDER_DRAGON_GROWL,
                            Sound.ENTITY_RAVAGER_DEATH,
                            .6f);
                default ->
                    new Voice(
                            Sound.ENTITY_RAVAGER_STEP,
                            Sound.ITEM_MACE_SMASH_GROUND_HEAVY,
                            Sound.ENTITY_RAVAGER_ROAR,
                            Sound.ENTITY_RAVAGER_DEATH,
                            .7f);
            };
        }
    }

    private void play(BossMotion.Cue cue) {
        World world = base.getWorld();
        Voice voice = Voice.of(key);
        var floor = base.clone().subtract(0, 1, 0).getBlock().getBlockData();
        switch (cue) {
            case STEP -> {
                world.playSound(base, voice.step, .9f, voice.pitch);
                world.spawnParticle(Particle.BLOCK, base.clone().add(0, .1, 0), 8, .6, .05, .6, floor);
            }
            case LAND -> {
                world.playSound(base, voice.land, 1.4f, voice.pitch);
                world.spawnParticle(Particle.EXPLOSION, base.clone().add(0, .3, 0), 3, 1.2, .1, 1.2, 0);
                world.spawnParticle(Particle.BLOCK, base.clone().add(0, .2, 0), 90, 2, .2, 2, floor);
            }
            case ROAR -> world.playSound(base, voice.roar, 1.6f, voice.pitch);
            case WINGS -> {
                world.playSound(base, Sound.ENTITY_ENDER_DRAGON_FLAP, 1.1f, voice.pitch);
                world.spawnParticle(Particle.CLOUD, base.clone().add(0, .2, 0), 14, 2, .1, 2, .08);
            }
            case FALL -> {
                world.playSound(base, voice.fall, 1.4f, voice.pitch);
                world.playSound(base, Sound.ITEM_MACE_SMASH_GROUND, 1.2f, .6f);
                world.spawnParticle(Particle.BLOCK, base.clone().add(0, .2, 0), 60, 1.8, .2, 1.8, floor);
            }
        }
    }

    private static float wrap(float angle) {
        return (float) Math.IEEEremainder(angle, 2 * Math.PI);
    }
}
