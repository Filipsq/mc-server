package pl.mchosting.server.lowy;

import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.random.RandomGenerator;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.entity.Bat;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Warden;
import org.bukkit.util.Vector;

/**
 * The wild animals on the fields. Nearby zones keep {@link #PER_ZONE} of them; a caught one comes
 * back a moment later. They are never saved with the world, so a restart starts fresh.
 */
final class Herd {

    static final String TAG = "lowy_dziki";
    static final int PER_ZONE = 18;
    /** New animals per zone per second while filling up. */
    private static final int SPAWNS_PER_SECOND = 2;

    private static final int EDGE = 2;
    /** New animals appear in the valley in the middle of a zone: so far from its middle line and no higher. */
    private static final double SPREAD = 13;

    private static final int VALLEY_MAX_Y = Layout.FIELD_Y + 5;
    /** So many places are looked at before an animal appears wherever it can. */
    private static final int PLACE_TRIES = 24;

    /** Flying animals are kept below this height, or a little over higher ground. */
    private static final double FLY_MAX_Y = Layout.FIELD_Y + 7;

    private static final double FLY_OVER_GROUND = 4;
    /** An animal turned back from the fence walks this far inside. */
    private static final double TURN_TO = 6;
    /** A gliding bat rises or sinks at most this much per tick. */
    private static final double BAT_CLIMB = 0.12;

    private final RandomGenerator random;
    /** East offset of this herd's map copy. */
    private final int offsetX;

    private final EnumSet<Zone> arrivals = EnumSet.noneOf(Zone.class);
    private final Map<UUID, Species> wild = new HashMap<>();
    private final Map<UUID, Entity> entities = new HashMap<>();
    /** The calm loops of the wild bats; their own AI is off. */
    private final Map<UUID, BatFlight> flights = new HashMap<>();
    /** Animals that somebody else moves and takes away: those of a {@link ZoneShow}. */
    private final Set<UUID> guests = new HashSet<>();

    private long tick;

    Herd(RandomGenerator random, int offsetX) {
        this.random = random;
        this.offsetX = offsetX;
    }

    Optional<Species> species(Entity entity) {
        return Optional.ofNullable(wild.get(entity.getUniqueId()));
    }

    /** All wild animals now on the fields. */
    Collection<Entity> entities() {
        return entities.values();
    }

    /** The animal stops being wild; the caller shows the catch and removes it. */
    void capture(Entity entity) {
        wild.remove(entity.getUniqueId());
        entities.remove(entity.getUniqueId());
        flights.remove(entity.getUniqueId());
        guests.remove(entity.getUniqueId());
    }

    /** An animal that can be caught here, but the herd does not count or move it, only the caller does. */
    void enlist(Entity entity, Species species) {
        wild.put(entity.getUniqueId(), species);
        entities.put(entity.getUniqueId(), entity);
        guests.add(entity.getUniqueId());
    }

    boolean isGuest(Entity entity) {
        return guests.contains(entity.getUniqueId());
    }

    /**
     * Every tick: an animal that reached the invisible fence of its zone ({@link ZoneFence}) is held
     * there, so animals never walk through the gates or a player's red wall into other zones, and
     * none of them fights. With {@code steer}, animals close to the fence are also sent walking
     * back towards the middle, so they do not keep pushing against it.
     */
    void keepInZones(boolean steer) {
        tick++;
        for (Map.Entry<UUID, Entity> entry : entities.entrySet()) {
            Entity entity = entry.getValue();
            Species species = wild.get(entry.getKey());
            if (species == null || !entity.isValid() || guests.contains(entry.getKey())) {
                continue;
            }
            calm(entity);
            Location at = entity.getLocation();
            BatFlight flight = flights.get(entry.getKey());
            int ground = Lands.groundY(species.zone(), (int) Math.floor(at.getX()) - offsetX, at.getBlockZ());
            double ceiling = Math.max(FLY_MAX_Y, ground + 1 + FLY_OVER_GROUND);
            if (flight != null) {
                glide(at, flight, ceiling);
            }
            ZoneFence fence =
                    ZoneFence.of(species.zone(), entity.getBoundingBox().getWidthX() / 2);
            double localX = at.getX() - offsetX;
            double x = fence.clampX(localX);
            double z = fence.clampZ(at.getZ());
            // Flying ones stay low, where the hunters see and reach them.
            double y = SpeciesLook.flies(species) ? Math.min(at.getY(), ceiling) : at.getY();
            if (flight != null || z != at.getZ() || x != localX || y != at.getY()) {
                // Only the push outwards is stopped: the animal slides along the fence, it does not freeze.
                Vector velocity = entity.getVelocity();
                if (x != localX) velocity.setX(0);
                if (z != at.getZ()) velocity.setZ(0);
                if (y != at.getY()) velocity.setY(Math.min(0, velocity.getY()));
                at.setX(x + offsetX);
                at.setZ(z);
                at.setY(y);
                entity.setVelocity(velocity);
                OwnMoves.teleport(entity, at);
            }
            if (steer && entity instanceof Mob mob && mob.hasAI() && fence.nearEdge(x, z)) {
                double insideX = Math.clamp(x, fence.minX() + TURN_TO, fence.maxX() - TURN_TO);
                double insideZ = Math.clamp(z, fence.minZ() + TURN_TO, fence.maxZ() - TURN_TO);
                mob.getPathfinder().moveTo(new Location(at.getWorld(), insideX + offsetX, at.getY(), insideZ));
            }
        }
    }

    /** Moves the spot one tick along the bat's loop, rising gently over hills, huts and trees. */
    private void glide(Location at, BatFlight flight, double ceiling) {
        Point next = flight.at(tick);
        World world = at.getWorld();
        int blockX = (int) Math.floor(next.x() + offsetX);
        int blockZ = (int) Math.floor(next.z());
        double goal = next.y();
        while (goal < ceiling
                && !(world.getBlockAt(blockX, (int) Math.floor(goal), blockZ).isPassable()
                        && world.getBlockAt(blockX, (int) Math.floor(goal) + 1, blockZ)
                                .isPassable())) {
            goal++;
        }
        at.setX(next.x() + offsetX);
        at.setZ(next.z());
        at.setY(at.getY() + Math.clamp(goal - at.getY(), -BAT_CLIMB, BAT_CLIMB));
        at.setYaw(flight.yaw(tick));
        at.setPitch(0);
    }

    /**
     * Animals here never fight: monsters forget whom they chase, and wardens their anger (they
     * would otherwise go after the skeletons and others of their zone).
     */
    private static void calm(Entity entity) {
        if (entity instanceof Warden warden) {
            for (int i = 0; i < 4 && warden.getEntityAngryAt() != null; i++) {
                warden.clearAnger(warden.getEntityAngryAt());
            }
        }
        if (entity instanceof Mob mob && mob.getTarget() != null) {
            mob.setTarget(null);
        }
    }

    /** Fills the zones and brings back animals that wandered off their zone or flew too high. */
    void tickSecond(World world, int[] targets, SafariEvent event) {
        if (event != SafariEvent.LEGEND) arrivals.clear();
        Map<Zone, Integer> counts = new EnumMap<>(Zone.class);
        Iterator<Map.Entry<UUID, Entity>> iterator = entities.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Entity> entry = iterator.next();
            if (guests.contains(entry.getKey())) continue;
            Entity entity = entry.getValue();
            Species species = wild.get(entry.getKey());
            if (!entity.isValid()
                    || species == null
                    || counts.getOrDefault(species.zone(), 0)
                            >= targets[species.zone().ordinal()]) {
                wild.remove(entry.getKey());
                flights.remove(entry.getKey());
                iterator.remove();
                entity.remove();
                continue;
            }
            counts.merge(species.zone(), 1, Integer::sum);
            boolean glow = species.safari() || event == SafariEvent.GHOST;
            if (entity.isGlowing() != glow) entity.setGlowing(glow);
            if (!entity.getPassengers().isEmpty() || entity.getVehicle() != null) {
                SpeciesLook.stripRiders(entity);
            }
            Location at = entity.getLocation();
            boolean inZone = Layout.zoneAt(at.getX() - offsetX, at.getZ())
                    .filter(zone -> zone == species.zone())
                    .isPresent();
            // Animals stay in their own zone: no running over to the next one.
            // And inside the tunnel: tall ones must not stick through the ceiling.
            boolean tooHigh = at.getY() > Layout.ANIMAL_MAX_Y || at.getY() + entity.getHeight() > Layout.TUNNEL_TOP_Y;
            if (!inZone || at.getY() < Layout.FIELD_Y - 1 || tooHigh) {
                OwnMoves.teleport(entity, randomSpot(world, species.zone()));
            }
        }
        for (Zone zone : Zone.values()) {
            int missing = targets[zone.ordinal()] - counts.getOrDefault(zone, 0);
            for (int i = 0; i < Math.min(missing, SPAWNS_PER_SECOND); i++) {
                boolean legend =
                        event == SafariEvent.LEGEND && targets[zone.ordinal()] > PER_ZONE && arrivals.add(zone);
                spawn(world, legend ? Species.in(zone).getLast() : Species.pick(zone, random), event);
            }
        }
    }

    private void spawn(World world, Species species, SafariEvent event) {
        Zone zone = species.zone();
        Entity entity = SpeciesLook.spawn(randomSpot(world, zone), species);
        entity.addScoreboardTag(TAG);
        entity.setPersistent(false);
        entity.setSilent(true);
        entity.setGlowing(species.safari() || event == SafariEvent.GHOST);
        if (species.safari()) {
            entity.customName(Text.text("<gold>✦ " + species.displayName()));
            entity.setCustomNameVisible(true);
        }
        SpeciesLook.style(entity, species);
        if (entity instanceof Bat bat) {
            calmBat(bat, zone);
        }
        wild.put(entity.getUniqueId(), species);
        entities.put(entity.getUniqueId(), entity);
    }

    /** A wild bat is bigger and glides on a slow loop instead of darting about: see {@link BatFlight}. */
    private void calmBat(Bat bat, Zone zone) {
        AttributeInstance scale = bat.getAttribute(Attribute.SCALE);
        if (scale != null) {
            scale.setBaseValue(BatFlight.SCALE);
        }
        bat.setAI(false);
        bat.setAwake(true);
        // The whole loop fits inside the zone's fence.
        ZoneFence room = ZoneFence.of(zone, BatFlight.MAX_RADIUS + 1);
        Location at = bat.getLocation();
        flights.put(
                bat.getUniqueId(), BatFlight.around(room.clampX(at.getX() - offsetX), room.clampZ(at.getZ()), random));
    }

    /** A place on the ground of the zone's valley, not in water or lava and not inside something. */
    private Location randomSpot(World world, Zone zone) {
        for (int tries = 1; ; tries++) {
            double x = random.nextDouble(-SPREAD, SPREAD);
            double z = Layout.zoneStartZ(zone)
                    + Layout.GATE_DEPTH
                    + EDGE
                    + random.nextDouble() * (Layout.ZONE_DEPTH - Layout.GATE_DEPTH - 2 * EDGE);
            int blockX = (int) Math.floor(x);
            int blockZ = (int) Math.floor(z);
            int y = Lands.groundY(zone, blockX, blockZ);
            boolean valley = y >= Layout.FIELD_Y && y <= VALLEY_MAX_Y;
            if (tries >= PLACE_TRIES || valley && canStand(world, blockX + offsetX, y, blockZ)) {
                return new Location(
                        world, x + offsetX, Math.max(y, Layout.FIELD_Y) + 1, z, random.nextFloat() * 360f, 0f);
            }
        }
    }

    private static boolean canStand(World world, int x, int groundY, int z) {
        Block ground = world.getBlockAt(x, groundY, z);
        return !ground.isPassable() && free(ground.getRelative(0, 1, 0)) && free(ground.getRelative(0, 2, 0));
    }

    private static boolean free(Block block) {
        return block.isPassable() && !block.isLiquid();
    }

    void clear() {
        entities.values().forEach(Entity::remove);
        entities.clear();
        wild.clear();
        flights.clear();
        guests.clear();
        arrivals.clear();
    }
}
