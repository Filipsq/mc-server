package pl.mchosting.server.lowisko;

import io.papermc.paper.event.packet.PlayerChunkLoadEvent;
import io.papermc.paper.math.Position;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Levelled;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.util.Vector;
import org.joml.Vector3f;

/**
 * The water of the {@link WhirlAct}: only the players near it are told that it goes down in the middle, with air and water
 * of every level, so nothing in the world changes. It also carries boats and floats around.
 */
final class WhirlShow implements Scenery, Listener {

    /** So many different depths the funnel has while it opens and closes. */
    private static final int STEPS = 26;

    /** Farther away nobody can look into it. */
    private static final double SEEN = 100;

    /** A push of this much a tick makes a boat drift by one block a tick, see {@link Hull#sail}. */
    private static final double DRIFT = 1 / 9.0;

    private static final int EVERY = 4;

    private final LowiskoPlugin game;
    private final World world;
    private final Crowd crowd;
    private final Almanac.Spot spot;
    private final int chunkX;
    private final int chunkZ;

    /** The depth of the funnel every player has been told of; without an entry they see the sea as it is. */
    private final Map<UUID, Integer> told = new HashMap<>();

    private final Map<Integer, Map<Position, BlockData>> funnels = new HashMap<>();

    WhirlShow(LowiskoPlugin game, World world, Crowd crowd, Almanac.Spot spot) {
        this.game = game;
        this.world = world;
        this.crowd = crowd;
        this.spot = spot;
        chunkX = spot.x() >> 4;
        chunkZ = spot.z() >> 4;
        game.getServer().getPluginManager().registerEvents(this, game);
    }

    @Override
    public void tick(int age) {
        double strength = WhirlAct.strength(age);
        if (age % EVERY == 0) {
            bend((int) Math.round(strength * STEPS));
        }
        carry(strength);
        spray(age, strength);
        sounds(age, strength);
    }

    // ---------------------------------------------------------------- the water

    private void bend(int step) {
        for (Player player : world.getPlayers()) {
            boolean near = crowd.away(player) < SEEN;
            Integer last = told.get(player.getUniqueId());
            if (near && (last == null || last != step)) {
                tell(player, last == null ? 0 : last, step);
                told.put(player.getUniqueId(), step);
            } else if (!near && last != null) {
                tell(player, last, 0);
                told.remove(player.getUniqueId());
            }
        }
        told.keySet().removeIf(id -> {
            Player player = game.getServer().getPlayer(id);
            return player == null || !player.getWorld().equals(world);
        });
    }

    /** Only what is different from what the player has seen so far. */
    private void tell(Player player, int from, int to) {
        Map<Position, BlockData> old = funnel(from);
        Map<Position, BlockData> now = funnel(to);
        Map<Position, BlockData> news = new HashMap<>();
        now.forEach((at, water) -> {
            if (!water.equals(old.get(at))) {
                news.put(at, water);
            }
        });
        BlockData still = Material.WATER.createBlockData();
        old.keySet().stream().filter(at -> !now.containsKey(at)).forEach(at -> news.put(at, still));
        if (!news.isEmpty()) {
            player.sendMultiBlockChange(news);
        }
    }

    /** All blocks that are not still water at a depth. Plants and what else is under water is left alone. */
    private Map<Position, BlockData> funnel(int step) {
        return funnels.computeIfAbsent(step, key -> {
            Map<Position, BlockData> all = new HashMap<>();
            int reach = (int) Math.ceil(Funnel.RIM);
            for (int x = -reach; x < reach; x++) {
                for (int z = -reach; z < reach; z++) {
                    column(all, x, z, Funnel.water(Math.hypot(x + 0.5, z + 0.5), step / (double) STEPS));
                }
            }
            return all;
        });
    }

    private void column(Map<Position, BlockData> all, int x, int z, Funnel.Water water) {
        if (water.still()) {
            return;
        }
        for (int down = 0; down <= water.empty(); down++) {
            Block block = world.getBlockAt(spot.x() + x, Sea.LEVEL - down, spot.z() + z);
            if (block.getType() != Material.WATER) {
                return;
            }
            Levelled level = (Levelled) Material.WATER.createBlockData();
            level.setLevel(water.level());
            all.put(Position.block(block.getLocation()), down < water.empty() ? Material.AIR.createBlockData() : level);
        }
    }

    /** A piece of the world that is sent again comes with still water. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onChunk(PlayerChunkLoadEvent event) {
        if (event.getWorld().equals(world)
                && Math.abs(event.getChunk().getX() - chunkX) <= 1
                && Math.abs(event.getChunk().getZ() - chunkZ) <= 1) {
            told.remove(event.getPlayer().getUniqueId());
        }
    }

    // ---------------------------------------------------------------- the current

    private void carry(double strength) {
        for (Vessel vessel : game.boats().afloat()) {
            double x = vessel.hull.x() - spot.x();
            double z = vessel.hull.z() - spot.z();
            double away = Math.hypot(x, z);
            // Who fishes lies at anchor, but nobody hangs over the hole.
            boolean fishing =
                    away > Funnel.RIM && vessel.crew().stream().anyMatch(player -> player.getFishHook() != null);
            if (away > 0.1 && !fishing) {
                Vector push = current(x, z, away, strength);
                vessel.hull.nudge(push.getX() * DRIFT, push.getZ() * DRIFT);
            }
        }
        for (Player player : world.getPlayers()) {
            FishHook hook = player.getFishHook();
            if (hook == null
                    || hook.getState() != FishHook.HookState.BOBBING
                    || game.angler(player).map(Angler::busy).orElse(true)) {
                continue;
            }
            Location at = hook.getLocation();
            double x = at.getX() - spot.x();
            double z = at.getZ() - spot.z();
            double away = Math.hypot(x, z);
            if (away > 0.1 && away < Funnel.RIM + 3) {
                Vector way = current(x, z, away, strength).multiply(1.3);
                hook.setVelocity(way.setY(hook.getVelocity().getY()));
            }
        }
    }

    /** Where the water flows at a place, in blocks a tick; the same way round as the foam. */
    private static Vector current(double x, double z, double away, double strength) {
        double[] flows = Funnel.current(away, strength);
        return new Vector((x * flows[0] + z * flows[1]) / away, 0, (z * flows[0] - x * flows[1]) / away);
    }

    // ---------------------------------------------------------------- the air

    private void spray(int age, double strength) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        if (random.nextDouble() < strength + 0.1) {
            double angle = random.nextDouble(2 * Math.PI);
            double away = random.nextDouble(3, 10);
            Vector3f at = Act.place(Math.sin(angle) * away, 0.25 - Funnel.down(away, strength), Math.cos(angle) * away);
            Vector push = current(at.x, at.z, away, 1).multiply(2.4);
            crowd.near(Particle.CLOUD, at, Act.place(push.getX(), 0.06, push.getZ()));
            crowd.near(Particle.SPLASH, at, 5, 0.5, 0.1, 0.1);
        }
        if (age % 3 == 0 && random.nextDouble() < strength) {
            // Water that is torn up along the spout.
            double angle = age * 0.4;
            Vector3f at = Act.place(Math.sin(angle) * 1.6, random.nextDouble(-3, 6), Math.cos(angle) * 1.6);
            crowd.near(Particle.CLOUD, at, Act.place(Math.cos(angle) * 0.2, 0.24, -Math.sin(angle) * 0.2));
        }
        if (age % 6 == 0) {
            crowd.near(Particle.BUBBLE_POP, new Vector3f(0, 0.1f, 0), 6, 6, 0.05, 0.02);
        }
    }

    private void sounds(int age, double strength) {
        Vector3f middle = new Vector3f();
        if (age % 40 == 0) {
            crowd.sound(middle, Sound.BLOCK_BUBBLE_COLUMN_WHIRLPOOL_AMBIENT, 0.8 + 3 * strength, 0.5);
        }
        if (age % 52 == 0) {
            crowd.sound(middle, Sound.ENTITY_BREEZE_IDLE_AIR, 0.6 + 2.6 * strength, 0.5);
        }
        if (age % 90 == 0) {
            crowd.sound(middle, Sound.ENTITY_ELDER_GUARDIAN_AMBIENT, 0.5 + 2.5 * strength, 0.5);
        }
    }

    @Override
    public void remove() {
        HandlerList.unregisterAll(this);
        for (Player player : world.getPlayers()) {
            Integer last = told.remove(player.getUniqueId());
            if (last != null) {
                tell(player, last, 0);
            }
        }
    }
}
