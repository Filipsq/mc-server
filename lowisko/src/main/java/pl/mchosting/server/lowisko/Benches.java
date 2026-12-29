package pl.mchosting.server.lowisko;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.type.Stairs;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.util.Vector;

/** One can sit down on every bench of a settlement and on those of {@link Sea#BENCHES}. Shift gets up again. */
final class Benches implements Part, Listener {

    /** How far away a seat can be, in blocks. */
    private static final double REACH = 4;

    /** The seat of a pair of stairs; who sits there is as high as on a chair. */
    private static final double SEAT = 0.45;

    private record Seat(Block block, Entity chair) {}

    private final LowiskoPlugin game;
    private final Map<UUID, Seat> seats = new HashMap<>();
    private World world;

    Benches(LowiskoPlugin game) {
        this.game = game;
    }

    @Override
    public void open(World opened) {
        world = opened;
    }

    /** Before the rod gets the click. */
    @EventHandler(priority = EventPriority.LOW)
    void onSit(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        Block block = event.getClickedBlock();
        if (block == null
                || !event.getAction().isRightClick()
                || !block.getWorld().equals(world)
                || !Lagoon.here(block.getX())
                        && !Sea.BENCHES.contains(new Harbour.Spot(block.getX(), block.getY(), block.getZ()))
                || !game.isPlaying(player.getUniqueId())
                || player.isInsideVehicle()
                || game.angler(player).filter(Angler::busy).isPresent()
                || !free(block)
                || player.getLocation().distance(block.getLocation().add(0.5, 0.5, 0.5)) > REACH) {
            return;
        }
        event.setCancelled(true);
        sit(player, block);
    }

    private boolean free(Block block) {
        return block.getBlockData() instanceof Stairs stairs
                && stairs.getHalf() == Bisected.Half.BOTTOM
                && block.getRelative(0, 1, 0).isPassable()
                && block.getRelative(0, 2, 0).isPassable()
                && seats.values().stream().noneMatch(seat -> seat.block.equals(block));
    }

    private void sit(Player player, Block block) {
        // Away from the back: that is where one looks.
        Vector ahead =
                ((Stairs) block.getBlockData()).getFacing().getDirection().multiply(-1);
        Location at = block.getLocation().add(0.5, SEAT, 0.5);
        at.setDirection(ahead);
        Entity chair = world.spawn(at, BlockDisplay.class, one -> one.setPersistent(false));
        if (!chair.addPassenger(player)) {
            chair.remove();
            return;
        }
        player.setRotation(at.getYaw(), 5);
        seats.put(player.getUniqueId(), new Seat(block, chair));
        player.sendActionBar(Texts.text("<yellow>Shift<white>: wstajesz"));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void onRise(EntityDismountEvent event) {
        Seat seat = seats.get(event.getEntity().getUniqueId());
        if (seat == null || !seat.chair.equals(event.getDismounted())) {
            return;
        }
        seats.remove(event.getEntity().getUniqueId());
        Player player = (Player) event.getEntity();
        game.getServer().getScheduler().runTask(game, () -> {
            seat.chair.remove();
            // Not if they are somewhere else by now.
            if (player.isOnline()
                    && !player.isInsideVehicle()
                    && player.getWorld().equals(world)
                    && player.getLocation().distance(seat.chair.getLocation()) < REACH) {
                Location up = seat.block.getLocation().add(0.5, 0.5, 0.5);
                up.setYaw(player.getYaw());
                up.setPitch(player.getPitch());
                player.teleport(up);
            }
        });
    }

    @Override
    public void leave(Player player) {
        Seat seat = seats.remove(player.getUniqueId());
        if (seat != null) {
            seat.chair.remove();
        }
    }

    @Override
    public void close() {
        seats.values().forEach(seat -> seat.chair.remove());
        seats.clear();
    }
}
