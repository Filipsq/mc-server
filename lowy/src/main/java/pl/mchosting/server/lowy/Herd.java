package pl.mchosting.server.lowy;

import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.random.RandomGenerator;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;

/**
 * The wild animals on the fields. Every zone keeps {@link #PER_ZONE} of them; a caught one comes
 * back a moment later. They are never saved with the world, so a restart starts fresh.
 */
final class Herd {

    static final String TAG = "lowy_dziki";
    static final int PER_ZONE = 12;
    /** New animals per zone per second while filling up. */
    private static final int SPAWNS_PER_SECOND = 2;

    private static final int EDGE = 2;

    private final RandomGenerator random;
    /** East offset of this herd's map copy. */
    private final int offsetX;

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

    /** Fills the zones and brings back animals that wandered off their zone or flew too high. */
    void tickSecond(World world) {
        Map<Zone, Integer> counts = new EnumMap<>(Zone.class);
        Iterator<Map.Entry<UUID, Entity>> iterator = entities.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Entity> entry = iterator.next();
            Entity entity = entry.getValue();
            Species species = wild.get(entry.getKey());
            if (!entity.isValid() || species == null) {
                wild.remove(entry.getKey());
                iterator.remove();
                entity.remove();
                continue;
            }
            counts.merge(species.zone(), 1, Integer::sum);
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
            int missing = PER_ZONE - counts.getOrDefault(zone, 0);
            for (int i = 0; i < Math.min(missing, SPAWNS_PER_SECOND); i++) {
                spawn(world, zone);
            }
        }
    }

    private void spawn(World world, Zone zone) {
        Species species = Species.pick(zone, random);
        Entity entity = world.spawnEntity(randomSpot(world, zone), SpeciesLook.entity(species));
        entity.addScoreboardTag(TAG);
        entity.setPersistent(false);
        entity.setSilent(true);
        SpeciesLook.style(entity, species);
        wild.put(entity.getUniqueId(), species);
        entities.put(entity.getUniqueId(), entity);
    }

    private Location randomSpot(World world, Zone zone) {
        double x = offsetX
                + Layout.FIELD_MIN_X
                + EDGE
                + random.nextDouble() * (Layout.FIELD_MAX_X - Layout.FIELD_MIN_X - 2 * EDGE);
        double z = Layout.zoneStartZ(zone) + EDGE + random.nextDouble() * (Layout.ZONE_DEPTH - 2 * EDGE);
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
    }
}
