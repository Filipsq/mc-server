package pl.mchosting.server.hub;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.GameMode;
import org.bukkit.Particle;
import org.bukkit.Server;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInputEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.util.Vector;
import pl.mchosting.server.api.ParkourCourses;

/**
 * Double space in the hub throws the player ahead, where they look. It reads the jump key itself instead of borrowing
 * the permission to fly, so staff keep {@code /fly} and nobody carries that permission into a game.
 */
final class LeapListener implements Listener {

    /** Blocks a tick at the start of a leap: about 9 blocks ahead on flat ground. */
    private static final double AHEAD = 1.0;

    private static final double UP = 0.5;

    private final Server server;
    private final HubSettings settings;
    private final Map<UUID, AirJump> jumps = new HashMap<>();

    LeapListener(Server server, HubSettings settings) {
        this.server = server;
        this.settings = settings;
    }

    @EventHandler
    void onInput(PlayerInputEvent event) {
        Player player = event.getPlayer();
        // The event comes for every key, the current input is still the one from before it.
        boolean pressed = event.getInput().isJump() && !player.getCurrentInput().isJump();
        if (!pressed || !mayLeap(player)) {
            return;
        }
        AirJump jump = jumps.computeIfAbsent(player.getUniqueId(), id -> new AirJump());
        if (jump.press(server.getCurrentTick(), onGround(player))) {
            leap(player);
        }
    }

    @EventHandler(ignoreCancelled = true)
    void onMove(PlayerMoveEvent event) {
        AirJump jump = jumps.get(event.getPlayer().getUniqueId());
        if (jump != null && onGround(event.getPlayer())) {
            jump.landed();
        }
    }

    @EventHandler
    void onQuit(PlayerQuitEvent event) {
        jumps.remove(event.getPlayer().getUniqueId());
    }

    private boolean mayLeap(Player player) {
        return settings.isHubWorld(player.getWorld())
                && settings.login.ready(player)
                && player.getGameMode() != GameMode.SPECTATOR
                // Creative and /fly: double space is flying there.
                && !player.getAllowFlight()
                && !player.isInsideVehicle()
                && !player.isGliding()
                && !player.isInWater()
                && !player.isClimbing()
                && !onCourse(player);
    }

    /** On a parkour the leap would skip half of it. */
    private boolean onCourse(Player player) {
        ParkourCourses courses = server.getServicesManager().load(ParkourCourses.class);
        return courses != null && courses.isRunning(player.getUniqueId());
    }

    private static void leap(Player player) {
        double yaw = Math.toRadians(player.getYaw());
        player.setVelocity(new Vector(-Math.sin(yaw) * AHEAD, UP, Math.cos(yaw) * AHEAD));
        player.setFallDistance(0);
        // Only for those who see the player: hidden players leave no clouds behind.
        Particle.CLOUD
                .builder()
                .location(player.getLocation())
                .count(8)
                .offset(0.25, 0.05, 0.25)
                .speed(0.03)
                .source(player)
                .receivers(32, true)
                .spawn();
        player.playSound(player.getLocation(), Sound.ENTITY_BREEZE_JUMP, SoundCategory.PLAYERS, 0.5f, 1.2f);
    }

    /** What the player's game says; good enough here, a leap gives no advantage. */
    @SuppressWarnings("deprecation")
    private static boolean onGround(Player player) {
        return player.isOnGround();
    }
}
