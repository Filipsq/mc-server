package pl.mchosting.server.lowy;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntConsumer;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.title.Title;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Server;
import org.bukkit.block.Block;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;
import org.joml.Matrix4f;

/**
 * A crate opened in the world: a 3D chest from the server resource pack drops in front of the
 * player and opens with the steps of {@link CrateAnimation}. Only that player sees it. Sneaking
 * skips to the end; leaving the server or walking far away gives the reward at once, so a crate
 * is never lost. Without the resource pack the crate spins on the {@link CrateWheel} instead.
 * Main thread only.
 */
final class CrateShow implements Listener {

    /** Crates with their own look in the pack; others look like the wooden one. */
    private static final Set<String> LOOKS = Set.of("drewniana", "zlota", "diamentowa");

    /** The chest is this many times bigger than one block of the model. */
    private static final float SIZE = 1.6f;
    /** The lid hinge in the display's space before scaling: top back edge of the body. */
    private static final float HINGE_Y = 9 / 16f - 0.5f;

    private static final float HINGE_Z = -(14 / 16f - 0.5f);
    /** Top of the body above the ground, before scaling. */
    private static final float BODY_TOP = 9 / 16f;

    private static final double MAX_DISTANCE = 24;
    private static final Display.Brightness FULL = new Display.Brightness(15, 15);

    private static final Sound LAND = sound("block.chest.close", 0.6f, 0.9f);
    private static final Sound KNOCK = sound("block.wood.hit", 1f, 1f);
    private static final Sound HAT = sound("block.note_block.hat", 0.7f, 1f);
    private static final Sound SPRING = sound("entity.slime.jump", 0.8f, 1.4f);
    private static final Sound SLAM_OPEN = sound("block.chest.open", 1f, 0.7f);
    private static final Sound SLAM_BOOM = sound("entity.generic.explode", 0.45f, 1.6f);
    private static final Sound SLAM_BLAST = sound("entity.firework_rocket.blast", 1f, 1f);
    private static final Sound SHIMMER = sound("block.amethyst_block.chime", 1f, 1f);
    private static final Sound POP = sound("block.bubble_column.bubble_pop", 1f, 1.4f);
    private static final Sound EPIC = sound("entity.firework_rocket.twinkle", 1f, 1f);

    private final Plugin plugin;
    private final Map<UUID, Show> shows = new HashMap<>();

    CrateShow(Plugin plugin) {
        this.plugin = plugin;
    }

    /** The 3D chest needs the resource pack on every player; without it the wheel spins. */
    static boolean available(Server server) {
        String url = server.getResourcePack();
        return url != null && !url.isBlank() && server.isResourcePackRequired();
    }

    boolean running(Player player) {
        return shows.containsKey(player.getUniqueId());
    }

    /** Opens {@code crate} in front of the player; the reward is drawn and paid for already. */
    void start(Player player, Hunter hunter, Crate crate, Crate.Entry won) {
        start(player, hunter, crate, won, place(player), null, () -> {});
    }

    /**
     * Opens {@code crate} on {@code ground} (a crate on the square), facing the player; {@code
     * after} runs when the show ends in any way.
     */
    void start(
            Player player,
            Hunter hunter,
            Crate crate,
            Crate.Entry won,
            Location ground,
            IntConsumer strip,
            Runnable after) {
        player.closeInventory();
        Show show = new Show(player, hunter, crate, won, ground, strip, after);
        shows.put(player.getUniqueId(), show);
        show.start();
    }

    /** Ends the player's show now and gives the reward if it was not given yet. */
    void finish(Player player) {
        Show show = shows.get(player.getUniqueId());
        if (show != null) {
            show.finish();
        }
    }

    /** Server stopping: every running show gives its reward. */
    void finishAll() {
        List.copyOf(shows.values()).forEach(Show::finish);
    }

    /** Before the game saves and forgets the player. */
    @EventHandler(priority = EventPriority.LOWEST)
    void onQuit(PlayerQuitEvent event) {
        finish(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void onSneak(PlayerToggleSneakEvent event) {
        if (event.isSneaking()) {
            finish(event.getPlayer());
        }
    }

    private final class Show {

        private final Player player;
        private final Hunter hunter;
        private final Crate crate;
        private final Crate.Entry won;
        private final CrateAnimation.Tier tier;
        private final IntConsumer strip;
        private final float chestSize;
        private final Runnable after;
        private final List<Entity> spawned = new ArrayList<>();
        private final List<ItemDisplay> stars = new ArrayList<>();
        private final Location ground;
        private ItemDisplay body;
        private ItemDisplay lid;
        private ItemDisplay rays;
        private ItemDisplay ring;
        private ItemDisplay reward;
        private TextDisplay label;
        private BukkitTask task;
        private int tick;
        private boolean given;
        private boolean done;

        Show(
                Player player,
                Hunter hunter,
                Crate crate,
                Crate.Entry won,
                Location ground,
                IntConsumer strip,
                Runnable after) {
            this.player = player;
            this.hunter = hunter;
            this.crate = crate;
            this.won = won;
            this.tier = CrateAnimation.Tier.of(crate.chance(won));
            this.ground = ground;
            this.strip = strip;
            this.chestSize = strip == null ? SIZE : CrateStands.SIZE;
            this.after = after;
        }

        private final RollMusic music = new RollMusic();

        void start() {
            music.start(player);
            String look = LOOKS.contains(crate.id()) ? crate.id() : "drewniana";
            body = display(model(look + "_korpus"), false);
            lid = display(model(look + "_wieko"), false);
            pose(0);
            task = plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 1L, 1L);
        }

        private void tick() {
            if (done) {
                return;
            }
            tick++;
            if (strip != null && tick <= CrateAnimation.REVEAL) strip.accept(tick);
            if (!player.isOnline()
                    || !player.getWorld().equals(ground.getWorld())
                    || player.getLocation().distanceSquared(ground) > MAX_DISTANCE * MAX_DISTANCE) {
                finish();
                return;
            }
            events();
            pose(tick);
            if (tick >= CrateAnimation.END) {
                finish();
            }
        }

        /** Sounds, particles and new displays at their moments. */
        private void events() {
            if (tick < CrateAnimation.REVEAL && tick % 20 == 1) {
                player.sendActionBar(Text.text("<gray>Kucnij (<white>Shift</white>), żeby od razu odebrać"));
            }
            if (tick == CrateAnimation.LAND) {
                player.playSound(LAND, ground.getX(), ground.getY(), ground.getZ());
                player.spawnParticle(Particle.CLOUD, ground.clone().add(0, 0.1, 0), 10, 0.6, 0.05, 0.6, 0.02);
            }
            if (CrateAnimation.knock(tick)) {
                player.playSound(KNOCK, ground.getX(), ground.getY(), ground.getZ());
                player.playSound(Sound.sound(HAT.name(), HAT.source(), HAT.volume(), CrateAnimation.knockPitch(tick)));
            }
            if (tick == CrateAnimation.JUMP) {
                player.playSound(SPRING, ground.getX(), ground.getY(), ground.getZ());
            }
            if (tick == CrateAnimation.SLAM) {
                music.drop(player);
                slam();
            }
            if (tick == CrateAnimation.UNFREEZE) {
                rays = display(model("promienie_" + tierName()), true);
            }
            if (ring != null && tick > CrateAnimation.SLAM && CrateAnimation.ring(tick) == 0) {
                ring.remove();
                ring = null;
            }
            if (tick == CrateAnimation.STARS) {
                for (int i = 0; i < tier.stars(); i++) {
                    stars.add(display(model("gwiazdka"), true));
                }
                player.playSound(SHIMMER, ground.getX(), ground.getY(), ground.getZ());
            }
            for (int i = 0; i < stars.size(); i++) {
                if (tick == CrateAnimation.popTick(i)) {
                    CrateAnimation.Star star = CrateAnimation.star(i, stars.size(), tick);
                    Location at = topOfChest().add(star.x(), star.y(), star.z());
                    player.spawnParticle(Particle.FIREWORK, at, 6, 0.05, 0.05, 0.05, 0.08);
                    player.playSound(Sound.sound(POP.name(), POP.source(), POP.volume(), 1.2f + 0.08f * i));
                }
            }
            if (tick == CrateAnimation.REVEAL) {
                reveal();
            }
            if (CrateAnimation.dust(tick)) {
                ThreadLocalRandom random = ThreadLocalRandom.current();
                Location at = topOfChest().add(random.nextDouble(-0.5, 0.5), 0.1, random.nextDouble(-0.4, 0.4));
                player.spawnParticle(Particle.END_ROD, at, 0, 0, 1, 0, 0.04);
                player.spawnParticle(
                        tier == CrateAnimation.Tier.EPICKA ? Particle.WITCH : Particle.WAX_OFF, at, 1, 0.3, 0.3, 0.3);
            }
        }

        private void slam() {
            player.playSound(SLAM_OPEN, ground.getX(), ground.getY(), ground.getZ());
            player.playSound(SLAM_BOOM, ground.getX(), ground.getY(), ground.getZ());
            player.playSound(SLAM_BLAST, ground.getX(), ground.getY(), ground.getZ());
            if (tier == CrateAnimation.Tier.EPICKA) {
                player.playSound(EPIC, ground.getX(), ground.getY(), ground.getZ());
            }
            // No camera shake in Minecraft: a short white flash instead.
            player.showTitle(Title.title(
                    Component.text("", NamedTextColor.WHITE)
                            .font(Key.key("mchosting", "blysk"))
                            .shadowColor(ShadowColor.none()),
                    Component.empty(),
                    Title.Times.times(Duration.ZERO, Duration.ofMillis(50), Duration.ofMillis(300))));
            body.setBrightness(FULL);
            lid.setBrightness(FULL);
            ring = display(model("fala_" + tierName()), true);
            Location top = topOfChest();
            player.spawnParticle(Particle.END_ROD, top, 30, 0.2, 0.2, 0.2, 0.25);
            player.spawnParticle(Particle.FIREWORK, top, 20, 0.3, 0.3, 0.3, 0.15);
            player.spawnParticle(Particle.ELECTRIC_SPARK, top, 20, 0.6, 0.4, 0.6, 0.3);
        }

        private void reveal() {
            give();
            reward = display(new ItemStack(CrateLook.rewardIcon(won.reward())), true);
            label = ground.getWorld()
                    .spawn(ground.clone().add(0, BODY_TOP * chestSize + 2.15, 0), TextDisplay.class, text -> {
                        setUp(text);
                        text.setBillboard(Display.Billboard.CENTER);
                        text.text(Text.text(
                                won.reward().displayName() + "\n<gray>szansa " + CrateLook.percent(crate.chance(won))));
                        text.setBrightness(FULL);
                    });
            spawned.add(label);
        }

        private void give() {
            if (given) {
                return;
            }
            given = true;
            hunter.receive(won.reward());
            if (player.isOnline()) {
                CrateWheel.announce(player, crate, won);
            }
        }

        void finish() {
            if (done) {
                return;
            }
            done = true;
            music.end(player);
            shows.remove(player.getUniqueId());
            if (task != null) {
                task.cancel();
            }
            give();
            spawned.forEach(Entity::remove);
            after.run();
        }

        /** Moves every display to its place for this tick. */
        private void pose(int at) {
            CrateAnimation.Body pose = CrateAnimation.body(strip == null ? at : Math.max(at, CrateAnimation.SHAKE));
            float size = chestSize * pose.size();
            Matrix4f chest = new Matrix4f()
                    .translate(0, pose.lift(), 0)
                    .rotateZ((float) Math.toRadians(pose.tilt()))
                    .scale(size * pose.scaleX(), size * pose.scaleY(), size * pose.scaleX())
                    .translate(0, 0.5f, 0);
            move(body, new Matrix4f(chest));
            move(
                    lid,
                    chest.translate(0, HINGE_Y, HINGE_Z)
                            .rotateX((float) Math.toRadians(-pose.lid()))
                            .translate(0, -HINGE_Y, -HINGE_Z));
            float top = BODY_TOP * chestSize * pose.scaleY() * pose.size();
            if (rays != null) {
                float scale = 0.8f * SIZE * CrateAnimation.rays(at);
                move(
                        rays,
                        new Matrix4f()
                                .translate(0, top - 0.1f, 0)
                                .rotateY((float) Math.toRadians(CrateAnimation.raysSpin(at)))
                                .scale(scale)
                                .translate(0, 0.5f, 0));
            }
            if (ring != null) {
                float radius = CrateAnimation.ring(at);
                move(
                        ring,
                        new Matrix4f()
                                .translate(0, 0.05f, 0)
                                .scale(radius, CrateAnimation.ringThickness(at), radius)
                                .translate(0, 0.5f, 0));
            }
            for (int i = 0; i < stars.size(); i++) {
                CrateAnimation.Star star = CrateAnimation.star(i, stars.size(), at);
                move(
                        stars.get(i),
                        new Matrix4f()
                                .translate(star.x(), top + star.y(), star.z())
                                .rotateY((float) Math.toRadians(at * 12 + i * 30))
                                .scale(star.size() * pose.size()));
            }
            if (reward != null) {
                CrateAnimation.Reward up = CrateAnimation.reward(at);
                move(
                        reward,
                        new Matrix4f()
                                .translate(0, top + up.lift(), 0)
                                .rotateY((float) Math.toRadians(up.spin()))
                                .scale(0.9f * up.size()));
            }
            if (label != null && at >= CrateAnimation.FADE) {
                label.remove();
            }
        }

        private Location topOfChest() {
            return ground.clone().add(0, BODY_TOP * chestSize, 0);
        }

        private String tierName() {
            return tier.name().toLowerCase(Locale.ROOT);
        }

        private ItemDisplay display(ItemStack stack, boolean glowing) {
            ItemDisplay display = ground.getWorld().spawn(ground, ItemDisplay.class, item -> {
                setUp(item);
                item.setItemStack(stack);
                item.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                item.setTransformationMatrix(new Matrix4f().scale(0));
                if (glowing) {
                    item.setBrightness(FULL);
                }
            });
            spawned.add(display);
            return display;
        }

        /** Seen only by this player, gone after a restart. */
        private void setUp(Display display) {
            display.setPersistent(false);
            display.setVisibleByDefault(false);
            display.setViewRange(2f);
            display.setInterpolationDuration(2);
            player.showEntity(plugin, display);
        }
    }

    private static void move(ItemDisplay display, Matrix4f matrix) {
        display.setInterpolationDelay(0);
        display.setTransformationMatrix(matrix);
    }

    /**
     * Where the chest stands: a little in front of the player on their feet's level, turned to
     * face them, closer if a wall is in the way.
     */
    private static Location place(Player player) {
        Location feet = player.getLocation();
        Vector ahead = feet.getDirection().setY(0);
        if (ahead.lengthSquared() < 1e-6) {
            ahead = new Vector(0, 0, 1);
        }
        ahead.normalize();
        Location spot = feet.clone();
        for (double distance : new double[] {3, 2.5, 2, 1.5}) {
            spot = feet.clone().add(ahead.clone().multiply(distance));
            Block block = spot.getBlock();
            if (block.isPassable() && block.getRelative(0, 1, 0).isPassable()) {
                break;
            }
        }
        // Facing the player: the lock is on the side the display faces.
        spot.setDirection(ahead.multiply(-1));
        spot.setPitch(0);
        return spot;
    }

    private static ItemStack model(String name) {
        ItemStack stack = new ItemStack(Material.PAPER);
        stack.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "lowy/skrzynia/" + name)));
        return stack;
    }

    private static Sound sound(String key, float volume, float pitch) {
        return Sound.sound(Key.key(key), Sound.Source.MASTER, volume, pitch);
    }
}
