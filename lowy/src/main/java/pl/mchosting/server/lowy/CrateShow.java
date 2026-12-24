package pl.mchosting.server.lowy;

import com.destroystokyo.paper.event.player.PlayerStopSpectatingEntityEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.logging.Level;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.joml.Vector3f;

/**
 * Opening crates in the world: the hunter looks through a camera before the crate on the square and sees a {@link
 * CrateOpening}, which nobody else sees. Sneaking skips to what they won, and then to the end. The rewards were drawn
 * before; they are given when the cards show them, or at once when the show ends in any other way, so a crate is never
 * lost. Main thread only.
 */
final class CrateShow implements Listener {

    /** Ticks for the hunter's game to get the camera and the map around it; after that there is no show. */
    private static final int PATIENCE = 60;
    /** The camera flies to the crate from as far as this; for hunters farther away it is there at once. */
    private static final double FLIES = 24;
    /** Ticks in which it flies back to the hunter's eyes. */
    private static final int BACK = 10;
    /** The camera still carries the last sounds. */
    private static final long LAST_SOUNDS = 50;

    private static final int HINT_EVERY = 40;
    /** Things that others put between the camera and the crate are looked for every so many ticks. */
    private static final int TIDY_EVERY = 4;
    /** And in this box, as {@link CratePose} counts it. */
    private static final Vector3f LOW = new Vector3f(-11, -3, -2.6f);

    private static final Vector3f HIGH = new Vector3f(11, 11, 9.5f);

    private final Plugin plugin;
    private final HuntGame game;
    private final Map<UUID, Show> shows = new HashMap<>();

    CrateShow(Plugin plugin, HuntGame game) {
        this.plugin = plugin;
        this.game = game;
    }

    /** The things of the resource pack need it on every player. */
    static boolean available(Server server) {
        String url = server.getResourcePack();
        return url != null && !url.isBlank() && server.isResourcePackRequired();
    }

    boolean running(Player player) {
        return shows.containsKey(player.getUniqueId());
    }

    /**
     * Shows how crates are opened on their place on the square.
     *
     * @param crate which kind; it stands on the place for as long as the show lasts
     * @param won what was in them
     * @param others gives cards that run by without being won
     * @param reward gives the rewards to the hunter; runs once, whatever happens to the show
     */
    void start(
            Player player,
            CrateStands.Stand stand,
            String crate,
            List<CrateCard> won,
            Supplier<CrateCard> others,
            Runnable reward) {
        player.closeInventory();
        Location back = player.getLocation();
        Show show = new Show(player, stand.ground(), crate, CrateOpening.of(crate, won, others), reward, back);
        if (running(player) || !game.startWatching(player, show::finish)) {
            reward.run();
            return;
        }
        shows.put(player.getUniqueId(), show);
        show.start();
    }

    /** Server stopping: every running show gives its rewards. */
    void finishAll() {
        List.copyOf(shows.values()).forEach(Show::finish);
    }

    /** Before the game saves and forgets the player. */
    @EventHandler(priority = EventPriority.LOWEST)
    void onQuit(PlayerQuitEvent event) {
        Show show = shows.get(event.getPlayer().getUniqueId());
        if (show != null) {
            show.finish();
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onSneak(PlayerToggleSneakEvent event) {
        Show show = shows.get(event.getPlayer().getUniqueId());
        if (show != null && event.isSneaking()) {
            show.skip();
        }
    }

    /** Sneaking would leave the camera. A new game mode does too, and that ends the show. */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    void onLeaveCamera(PlayerStopSpectatingEntityEvent event) {
        Show show = shows.get(event.getPlayer().getUniqueId());
        if (show != null
                && event.getPlayer().getGameMode() == GameMode.SPECTATOR
                && show.camera.equals(event.getSpectatorTarget())) {
            event.setCancelled(true);
        }
    }

    private final class Show {

        private final Player player;
        private final Location ground;
        private final CrateOpening opening;
        private final Runnable reward;
        /** Where the hunter was, and comes back to. */
        private final Location back;

        private final boolean flies;
        private final CrateDisplays stage;
        private final CrateDraw draw;
        private final Location view;
        /** Entities that are out of the picture for as long as the show lasts. */
        private final List<Entity> away = new ArrayList<>();

        private ItemDisplay camera;
        private SteadyDisplay<ItemDisplay> flight;
        private BukkitTask task;
        /** Ticks spent waiting for the camera, and then the tick of the show. */
        private int waited;

        private int tick = -1;
        private boolean looking;
        private boolean given;
        private boolean done;

        Show(Player player, Location ground, String crate, CrateOpening opening, Runnable reward, Location back) {
            this.player = player;
            this.ground = ground;
            this.opening = opening;
            this.reward = reward;
            this.back = back;
            this.flies = back.getWorld().equals(ground.getWorld())
                    && back.distanceSquared(ground) < FLIES * FLIES
                    && !game.isAiming(player);
            this.stage = new CrateDisplays(plugin, player, ground);
            this.draw = new CrateDraw(stage, crate);
            this.view = CrateDisplays.world(ground, CrateOpening.CAMERA);
            view.setDirection(
                    CrateDisplays.world(ground, CrateOpening.LOOK).toVector().subtract(view.toVector()));
        }

        void start() {
            player.setGameMode(GameMode.SPECTATOR);
            if (!flies) {
                player.teleport(view);
            }
            Location from = flies ? player.getEyeLocation() : view;
            camera = from.getWorld().spawn(from, ItemDisplay.class, display -> {
                display.setPersistent(false);
                display.setVisibleByDefault(false);
            });
            player.showEntity(plugin, camera);
            flight = new SteadyDisplay<>(camera);
            task = plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 1L, 1L);
        }

        private void tick() {
            try {
                if (!player.getWorld().equals(ground.getWorld())
                        || player.getGameMode() != GameMode.SPECTATOR
                        || !camera.isValid()) {
                    finish();
                } else if (!looking) {
                    look();
                } else {
                    play();
                }
            } catch (RuntimeException failure) {
                // The hunter gets the reward and plays on.
                plugin.getLogger().log(Level.SEVERE, "The crate of " + player.getName() + " had to end", failure);
                finish();
            }
        }

        /** The hunter's game must have the camera before it can look through it. */
        private void look() {
            if (camera.isTrackedBy(player)) {
                player.setSpectatorTarget(camera);
                looking = true;
            } else if (!player.canSee(camera)) {
                player.showEntity(plugin, camera);
            }
            if (++waited > PATIENCE) {
                finish();
            }
        }

        private void play() {
            if (player.getSpectatorTarget() == null) {
                player.setSpectatorTarget(camera);
            }
            tick++;
            if (tick > opening.end()) {
                leave();
                return;
            }
            if (tick % TIDY_EVERY == 0) {
                tidy();
            }
            fly(tick, CrateOpening.ARRIVES, back.clone().add(0, eyes(), 0), view);
            stage.begin(2);
            opening.draw(draw, tick);
            stage.end();
            if (tick >= opening.known()) {
                give();
            } else if (tick % HINT_EVERY == 0) {
                player.sendActionBar(Text.text("<white>Shift</white> <gray>• pomiń"));
            }
        }

        private double eyes() {
            // A spectator's eyes are where they were; sneaking is over when the hunter comes back.
            return player.getEyeHeight(true);
        }

        private void fly(int at, int whole, Location from, Location to) {
            if (!flies) {
                return;
            }
            float way = CrateDraw.smooth(CrateDraw.way(at, 0, whole));
            Location now = from.clone().add(to.clone().subtract(from).multiply(way));
            now.setYaw((float) (from.getYaw() + Math.IEEEremainder(to.getYaw() - from.getYaw(), 360) * way));
            now.setPitch(from.getPitch() + (to.getPitch() - from.getPitch()) * way);
            flight.move(now);
        }

        /** The show is over: everything is as it was, and the camera goes back to the hunter's eyes. */
        private void leave() {
            int since = tick - opening.end();
            if (since == 1) {
                stage.clear();
                untidy();
            }
            fly(since, BACK, view, back.clone().add(0, eyes(), 0));
            if (!flies || since > BACK) {
                finish();
            }
        }

        void skip() {
            if (looking && tick <= opening.end()) {
                tick = Math.max(tick, opening.skip(tick));
            }
        }

        /** Takes everything out of the picture that stands before the crate. */
        private void tidy() {
            Location middle = CrateDisplays.world(ground, new Vector3f(0, 4, 3));
            for (Entity entity : middle.getNearbyEntities(HIGH.x + 1, HIGH.y, HIGH.x + 1)) {
                Vector3f at = CrateDisplays.local(ground, entity.getLocation());
                boolean before =
                        at.x > LOW.x && at.x < HIGH.x && at.y > LOW.y && at.y < HIGH.y && at.z > LOW.z && at.z < HIGH.z;
                if (before
                        && !entity.equals(player)
                        && !entity.equals(camera)
                        && !(entity instanceof Interaction)
                        && !stage.owns(entity)
                        && player.canSee(entity)) {
                    player.hideEntity(plugin, entity);
                    away.add(entity);
                }
            }
        }

        private void untidy() {
            for (Entity entity : away) {
                if (entity.isValid() && player.isOnline()) {
                    player.showEntity(plugin, entity);
                }
            }
            away.clear();
        }

        private void give() {
            if (given) {
                return;
            }
            given = true;
            player.sendActionBar(Component.empty());
            reward.run();
        }

        void finish() {
            if (done) {
                return;
            }
            done = true;
            shows.remove(player.getUniqueId());
            if (task != null) {
                task.cancel();
            }
            stage.clear();
            // Showing and waiting need a running plugin, and with the server stopping nobody looks any more.
            if (plugin.isEnabled()) {
                untidy();
                plugin.getServer().getScheduler().runTaskLater(plugin, camera::remove, LAST_SOUNDS);
            } else {
                camera.remove();
            }
            game.stopWatching(player, back);
            give();
        }
    }
}
