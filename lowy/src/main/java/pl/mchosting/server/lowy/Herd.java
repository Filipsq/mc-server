package pl.mchosting.server.lowy;

import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.random.RandomGenerator;
import org.bukkit.Location;
import org.bukkit.World;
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
    /** Flying animals are kept below this height. */
    private static final double FLY_MAX_Y = Layout.FIELD_Y + 7;
    /** An animal turned back from the fence walks this far inside. */
    private static final double TURN_TO = 6;

    private final RandomGenerator random;
    /** East offset of this herd's map copy. */
    private final int offsetX;

    private final EnumSet<Zone> arrivals = EnumSet.noneOf(Zone.class);
    private final Map<UUID, Species> wild = new HashMap<>();
    private final Map<UUID, Entity> entities = new HashMap<>();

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
    }

    /**
     * Every tick: an animal that reached the invisible fence of its zone ({@link ZoneFence}) is held
     * there, so animals never walk through the gates or a player's red wall into other zones, and
     * none of them fights. With {@code steer}, animals close to the fence are also sent walking
     * back towards the middle, so they do not keep pushing against it.
     */
    void keepInZones(boolean steer) {
        for (Map.Entry<UUID, Entity> entry : entities.entrySet()) {
            Entity entity = entry.getValue();
            Species species = wild.get(entry.getKey());
            if (species == null || !entity.isValid()) {
                continue;
            }
            calm(entity);
            Location at = entity.getLocation();
            ZoneFence fence =
                    ZoneFence.of(species.zone(), entity.getBoundingBox().getWidthX() / 2);
            double localX = at.getX() - offsetX;
            double x = fence.clampX(localX);
            double z = fence.clampZ(at.getZ());
            // Flying ones stay low, where the hunters see and reach them.
            double y = SpeciesLook.flies(species) ? Math.min(at.getY(), FLY_MAX_Y) : at.getY();
            if (z != at.getZ() || x != localX || y != at.getY()) {
                // Only the push outwards is stopped: the animal slides along the fence, it does not freeze.
                Vector velocity = entity.getVelocity();
                if (x != localX) velocity.setX(0);
                if (z != at.getZ()) velocity.setZ(0);
                if (y != at.getY()) velocity.setY(Math.min(0, velocity.getY()));
                at.setX(x + offsetX);
                at.setZ(z);
                at.setY(y);
                entity.setVelocity(velocity);
                entity.teleport(at);
            }
            if (steer && entity instanceof Mob mob && mob.hasAI() && fence.nearEdge(x, z)) {
                double insideX = Math.clamp(x, fence.minX() + TURN_TO, fence.maxX() - TURN_TO);
                double insideZ = Math.clamp(z, fence.minZ() + TURN_TO, fence.maxZ() - TURN_TO);
                mob.getPathfinder().moveTo(new Location(at.getWorld(), insideX + offsetX, at.getY(), insideZ));
            }
        }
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
            Entity entity = entry.getValue();
            Species species = wild.get(entry.getKey());
            if (!entity.isValid()
                    || species == null
                    || counts.getOrDefault(species.zone(), 0)
                            >= targets[species.zone().ordinal()]) {
                wild.remove(entry.getKey());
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
                entity.teleport(randomSpot(world, species.zone()));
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
        wild.put(entity.getUniqueId(), species);
        entities.put(entity.getUniqueId(), entity);
    }

    private Location randomSpot(World world, Zone zone) {
        double x = offsetX + random.nextDouble(-13, 13);
        double z = Layout.zoneStartZ(zone)
                + Layout.GATE_DEPTH
                + EDGE
                + random.nextDouble() * (Layout.ZONE_DEPTH - Layout.GATE_DEPTH - 2 * EDGE);
        // On top of hills, rocks and huts standing there.
        int y = Layout.FIELD_Y + 1;
        while (y < Layout.ANIMAL_MAX_Y
                && !world.getBlockAt((int) Math.floor(x), y, (int) Math.floor(z))
                        .isPassable()) {
            y++;
        }
        return new Location(world, x, y, z, random.nextFloat() * 360f, 0f);
    }

    void clear() {
        entities.values().forEach(Entity::remove);
        entities.clear();
        wild.clear();
        arrivals.clear();
    }
}
