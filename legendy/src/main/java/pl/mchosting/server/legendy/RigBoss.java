package pl.mchosting.server.legendy;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;

/**
 * Shows a boss with a real skeleton: one item display per bone, moved every other tick to where its {@link BossMotion}
 * wants it, with the client blending in between. The mini bosses of a region are shown the same way.
 *
 * <p>The fight runs in frames of five ticks and allows the model five ticks of movement each frame, so a frozen
 * boss (no frame, no ticks) stands still in the middle of his move and goes on from there.
 */
final class RigBoss {
    /** Name of the models and of the bone table of every region's boss. */
    private static final String[] KEYS = {
        "king", "avar", "skeld", "crab", "mother", "kragor", "kitsune", "geode", "veyra", "nox"
    };

    /** Ticks between two poses, and how long the client blends into one: a little longer, which hides a late packet. */
    private static final int EVERY = 2, BLEND = 3;
    /** How far he turns in one tick, in radians: while he walks, and while he starts an attack. */
    private static final float TURN = .09f, SNAP = .22f;

    private final String key;
    private final Voice voice;
    /** How deep he sounds: a mini boss is smaller than the boss he serves. */
    private final float pitch;

    private final Rig rig;
    private final BossMotion motion;
    private final Location base;
    /** Who sees the dust he raises; null: everybody near, and they hear him too. */
    private final Supplier<List<Player>> audience;

    private final List<ItemDisplay> bones = new ArrayList<>();

    private int clock, allowed;
    private float aim, yaw;
    private double pace;
    private boolean flash, first = true;
    /** The colour of a boss that is open to a counter-attack. */
    static final int OPEN = 0xffc832;

    private boolean exposed;

    private static String key(int zone, int mini) {
        return mini == 0 ? KEYS[zone] : "mini" + mini + "_" + zone;
    }

    /** Names of the models of every boss in both phases and of every mini boss (checked against the pack). */
    static List<String> models() {
        List<String> out = new ArrayList<>();
        for (int zone = 0; zone < KEYS.length; zone++)
            for (int mini = 0; mini <= 3; mini++) {
                String key = key(zone, mini);
                for (Rig.Bone bone : load(key).bones()) {
                    out.add("legendy/" + key + "_" + bone.name());
                    if (mini == 0) out.add("legendy/" + key + "_fury_" + bone.name());
                }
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

    /**
     * @param mini 0 for the boss of the region, 1 to 3 for one of its mini bosses
     * @param still a figure for the gallery: it stands ready at once and never moves
     */
    RigBoss(Location at, int zone, int mini, boolean still) {
        this(at, zone, mini, still, null);
    }

    /** The boss of a {@link Tale}: nobody sees his bones until they are shown to them, and the tale has his voice. */
    RigBoss(Location at, int zone, Supplier<List<Player>> audience) {
        this(at, zone, 0, false, audience);
    }

    private RigBoss(Location at, int zone, int mini, boolean still, Supplier<List<Player>> audience) {
        this.audience = audience;
        key = key(zone, mini);
        voice = Voice.of(KEYS[zone]);
        pitch = voice.pitch * (mini == 0 ? 1 : 1.25f);
        rig = load(key);
        motion = mini > 0
                ? MiniMotion.of(mini, rig, 0, !still)
                : switch (key) {
                    case "avar" -> new AvarMotion(rig, 0, !still);
                    case "skeld", "veyra" -> new DragonMotion(rig, 0, !still);
                    case "crab" -> new CrabMotion(rig, 0, !still);
                    case "mother" -> new SporeMotion(rig, 0, !still);
                    case "kragor" -> new VolcanoMotion(rig, 0, !still);
                    case "kitsune" -> new FoxMotion(rig, 0, !still);
                    case "geode" -> new GeodeMotion(rig, 0, !still);
                    case "nox" -> new ShadeMotion(rig, 0, !still);
                    default -> new KingMotion(rig, 0, !still);
                };
        base = at.clone();
        base.setYaw(0);
        base.setPitch(0);
        for (Rig.Bone bone : rig.bones())
            bones.add(base.getWorld().spawn(base, ItemDisplay.class, e -> {
                e.setPersistent(false);
                e.setVisibleByDefault(audience == null);
                e.setItemStack(item(bone.name(), false));
                e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                e.setBrightness(new Display.Brightness(15, 15));
                e.setTeleportDuration(5);
                e.setTransformation(new Transformation(
                        new Vector3f(), new Quaternionf(), new Vector3f(still ? 1 : .01f), new Quaternionf()));
            }));
        if (still) show(motion.tick(), 0);
    }

    /** Ticks from his first move to the moment he touches the ground. */
    int drop() {
        return motion.drop();
    }

    List<ItemDisplay> bones() {
        return List.copyOf(bones);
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

    void expose(boolean open) {
        if (exposed == open) return;
        exposed = open;
        if (!flash) glow();
    }

    private void glow() {
        for (ItemDisplay bone : bones) {
            bone.setGlowColorOverride(Color.fromRGB(OPEN));
            bone.setGlowing(exposed);
        }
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
            flash = false;
            glow();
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

    /** A frozen copy of him as he is now, for the three shadows of Nox. The caller removes it. */
    List<ItemDisplay> shadow(Location at) {
        Location foot = at.clone();
        foot.setYaw(0);
        foot.setPitch(0);
        float turn = (float) -Math.toRadians(at.getYaw());
        Rig.Placed[] placed = rig.solve(motion.standing(clock));
        List<ItemDisplay> out = new ArrayList<>();
        for (int i = 0; i < placed.length; i++) {
            Transformation t = transformation(placed[i], new Quaternionf().rotateY(turn), rig.scale());
            ItemStack item = bones.get(i).getItemStack();
            out.add(foot.getWorld().spawn(foot, ItemDisplay.class, e -> {
                e.setPersistent(false);
                e.setItemStack(item);
                e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                e.setTransformation(t);
                e.setGlowing(true);
            }));
        }
        return out;
    }

    private static Transformation transformation(Rig.Placed bone, Quaternionf body, float scale) {
        // An item display draws its item turned half a circle.
        return new Transformation(
                body.transform(new Vector3f(bone.at())).mul(scale / 16),
                new Quaternionf(body).mul(bone.turn()).rotateY((float) Math.PI),
                new Vector3f(scale),
                new Quaternionf());
    }

    private void show(Stance stance, int blend) {
        Rig.Placed[] placed = rig.solve(stance);
        Quaternionf body = new Quaternionf().rotateY(yaw + stance.spin);
        float scale = rig.scale() * motion.fading();
        for (int i = 0; i < placed.length; i++) {
            ItemDisplay bone = bones.get(i);
            bone.setInterpolationDuration(blend);
            bone.setInterpolationDelay(0);
            bone.setTransformation(transformation(placed[i], body, scale));
        }
        if (motion.swinging() && motion.edge() != null) {
            Vector3f edge = place(placed, motion.edge(), body, scale);
            dust(Particle.CRIT, base.clone().add(edge.x, edge.y, edge.z), 6, .25, .25, .05, null);
        }
        if (motion.breath() != null) breathe(placed, motion.breath(), body, scale);
    }

    /** Where a point of a bone is in the world, seen from the boss's feet. */
    private Vector3f place(Rig.Placed[] placed, BossMotion.Point point, Quaternionf body, float scale) {
        Rig.Placed bone = placed[rig.index(point.bone())];
        Vector3f at = bone.turn().transform(new Vector3f(point.at())).add(bone.at());
        return body.transform(at).mul(scale / 16);
    }

    /** Frost, lightning, spores or embers, whatever he breathes out. */
    private void breathe(Rig.Placed[] placed, BossMotion.Breath mouth, Quaternionf body, float scale) {
        Vector3f at = place(placed, new BossMotion.Point(mouth.bone(), mouth.at()), body, scale);
        Vector3f way = body.transform(placed[rig.index(mouth.bone())].turn().transform(new Vector3f(mouth.way())));
        Location from = base.clone().add(at.x, at.y, at.z);
        Particle main = Particle.SNOWFLAKE, other = Particle.CLOUD;
        switch (key) {
            case "veyra" -> {
                main = Particle.ELECTRIC_SPARK;
                other = Particle.END_ROD;
            }
            case "mother" -> {
                main = Particle.HAPPY_VILLAGER;
                other = Particle.CLOUD;
            }
            case "kragor" -> {
                main = Particle.FLAME;
                other = Particle.LAVA;
            }
            case "kitsune" -> {
                main = Particle.SOUL_FIRE_FLAME;
                other = Particle.FLAME;
            }
            default -> {}
        }
        for (int i = 0; i < 14; i++) {
            double wide = mouth.wide(), speed = .45 + Math.random() * .35;
            base.getWorld()
                    .spawnParticle(
                            i % 3 == 0 ? other : main,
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
                case "crab" ->
                    new Voice(
                            Sound.BLOCK_CORAL_BLOCK_STEP,
                            Sound.ITEM_MACE_SMASH_GROUND_HEAVY,
                            Sound.ENTITY_ELDER_GUARDIAN_CURSE,
                            Sound.ENTITY_ELDER_GUARDIAN_DEATH,
                            .8f);
                case "mother" ->
                    new Voice(
                            Sound.BLOCK_ROOTS_STEP,
                            Sound.ITEM_MACE_SMASH_GROUND,
                            Sound.ENTITY_WARDEN_ROAR,
                            Sound.ENTITY_WARDEN_DEATH,
                            1.4f);
                case "kragor" ->
                    new Voice(
                            Sound.ENTITY_IRON_GOLEM_STEP,
                            Sound.ITEM_MACE_SMASH_GROUND_HEAVY,
                            Sound.ENTITY_WARDEN_ROAR,
                            Sound.ENTITY_WARDEN_DEATH,
                            .55f);
                case "kitsune" ->
                    new Voice(
                            Sound.ENTITY_FOX_SNIFF,
                            Sound.ITEM_MACE_SMASH_GROUND,
                            Sound.ENTITY_FOX_SCREECH,
                            Sound.ENTITY_FOX_DEATH,
                            .6f);
                case "geode" ->
                    new Voice(
                            Sound.BLOCK_AMETHYST_BLOCK_STEP,
                            Sound.ITEM_MACE_SMASH_GROUND_HEAVY,
                            Sound.BLOCK_AMETHYST_BLOCK_RESONATE,
                            Sound.ENTITY_IRON_GOLEM_DEATH,
                            .55f);
                case "veyra" ->
                    new Voice(
                            Sound.ENTITY_RAVAGER_STEP,
                            Sound.ITEM_MACE_SMASH_GROUND_HEAVY,
                            Sound.ENTITY_ENDER_DRAGON_GROWL,
                            Sound.ENTITY_ENDER_DRAGON_HURT,
                            .8f);
                case "nox" ->
                    new Voice(
                            Sound.ENTITY_PHANTOM_FLAP,
                            Sound.ITEM_MACE_SMASH_GROUND,
                            Sound.ENTITY_VEX_CHARGE,
                            Sound.ENTITY_ENDERMAN_DEATH,
                            .5f);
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
        var floor = base.clone().subtract(0, 1, 0).getBlock().getBlockData();
        switch (cue) {
            case STEP -> {
                sound(voice.step, .9f, pitch);
                dust(Particle.BLOCK, base.clone().add(0, .1, 0), 8, .6, .05, 1, floor);
            }
            case LAND -> {
                sound(voice.land, 1.4f, pitch);
                dust(Particle.EXPLOSION, base.clone().add(0, .3, 0), 3, 1.2, .1, 0, null);
                dust(Particle.BLOCK, base.clone().add(0, .2, 0), 90, 2, .2, 1, floor);
            }
            case ROAR -> sound(voice.roar, 1.6f, pitch);
            case WINGS -> {
                sound(Sound.ENTITY_ENDER_DRAGON_FLAP, 1.1f, pitch);
                dust(Particle.CLOUD, base.clone().add(0, .2, 0), 14, 2, .1, .08, null);
            }
            case FALL -> {
                sound(voice.fall, 1.4f, pitch);
                sound(Sound.ITEM_MACE_SMASH_GROUND, 1.2f, .6f);
                dust(Particle.BLOCK, base.clone().add(0, .2, 0), 60, 1.8, .2, 1, floor);
            }
        }
    }

    private void sound(Sound sound, float volume, float pitch) {
        if (audience == null) base.getWorld().playSound(base, sound, volume, pitch);
    }

    /** @param wide how far around the place it spreads, and {@code high} up and down */
    private void dust(
            Particle particle, Location at, int count, double wide, double high, double speed, BlockData data) {
        List<Player> who = audience == null ? null : audience.get();
        base.getWorld()
                .spawnParticle(
                        particle, who, null, at.getX(), at.getY(), at.getZ(), count, wide, high, wide, speed, data,
                        false);
    }

    private static float wrap(float angle) {
        return (float) Math.IEEEremainder(angle, 2 * Math.PI);
    }
}
