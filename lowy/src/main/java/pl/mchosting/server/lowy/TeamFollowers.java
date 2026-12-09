package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

/**
 * The helper team walking behind each hunter: small copies of the chosen animals in a row behind
 * the player. They have no AI; every tick they are moved after the player, and the client glides
 * them between positions. On the stand and while aiming into the tunnel they are taken away.
 */
final class TeamFollowers {

    /** Scoreboard tag of the helpers, so a restart can clean them up. */
    static final String TAG = "lowy_pomocnik";
    /** Helpers are this much of the animal's size in the pen. */
    private static final double SCALE = 0.225;
    /** The biggest helper, so a large animal does not block the view. */
    private static final double MAX_SCALE = 0.6;

    private static final double BEHIND = 1.8;
    private static final double SPACING = 1.1;
    /** A helper farther than this jumps to its place instead of walking. */
    private static final double JUMP_DISTANCE = 12;
    /** Each tick a helper moves this part of the way to its place. */
    private static final double STEP = 0.35;

    /** What a player's helpers show: the animals, in team order. */
    private record Shown(List<Specimen> specimens, List<Entity> entities) {}

    private final Map<UUID, Shown> shown = new HashMap<>();
    private final GlowTeams teams;

    TeamFollowers(GlowTeams teams) {
        this.teams = teams;
    }

    /** Every tick: spawns helpers that are missing and moves them after their players. */
    void tick(Player player, Hunter hunter, boolean moving) {
        List<Specimen> wanted =
                hunter.team().stream().map(OwnedAnimal::specimen).toList();
        Shown current = shown.get(player.getUniqueId());
        if (current == null
                || !current.specimens().equals(wanted)
                || current.entities().stream()
                        .anyMatch(entity ->
                                !entity.isValid() || !entity.getWorld().equals(player.getWorld()))) {
            remove(player.getUniqueId());
            current = new Shown(wanted, spawn(player, wanted));
            shown.put(player.getUniqueId(), current);
        }
        if (!moving) {
            return;
        }
        Location at = player.getLocation();
        Vector back = at.getDirection().setY(0);
        if (back.lengthSquared() < 1.0e-4) {
            back = new Vector(0, 0, 1);
        }
        back.normalize().multiply(-1);
        Vector side = new Vector(-back.getZ(), 0, back.getX());
        List<Entity> entities = current.entities();
        for (int i = 0; i < entities.size(); i++) {
            Entity entity = entities.get(i);
            double offset = (i - (entities.size() - 1) / 2.0) * SPACING;
            Location place = at.clone()
                    .add(back.clone().multiply(BEHIND + Math.abs(offset) * 0.4))
                    .add(side.clone().multiply(offset));
            Location from = entity.getLocation();
            Location next = from.distanceSquared(place) > JUMP_DISTANCE * JUMP_DISTANCE
                    ? place
                    : from.clone()
                            .add(place.toVector().subtract(from.toVector()).multiply(STEP));
            if (next.distanceSquared(from) < 1.0e-4) {
                continue;
            }
            Vector look = at.toVector().subtract(next.toVector());
            next.setDirection(look.lengthSquared() < 1.0e-4 ? at.getDirection() : look);
            next.setPitch(0f);
            entity.teleport(next);
        }
    }

    private List<Entity> spawn(Player player, List<Specimen> specimens) {
        List<Entity> entities = new ArrayList<>();
        Location at = player.getLocation();
        for (Specimen specimen : specimens) {
            if (specimen.species() == Species.SHULKER) {
                // A shulker is solid like a block for everyone, whatever its team says: show a
                // shulker shell instead, which nobody can bump into.
                entities.add(
                        shell(at, Math.min(MAX_SCALE, SCALE * specimen.size().scale())));
                continue;
            }
            Entity entity = SpeciesLook.spawn(at, specimen.species());
            entity.addScoreboardTag(TAG);
            entity.setPersistent(false);
            entity.setSilent(true);
            entity.setInvulnerable(true);
            entity.setGravity(false);
            SpeciesLook.style(entity, specimen.species());
            entity.customName(Text.text(
                    Text.paint(specimen.finish().color(), "<name>"),
                    Placeholder.unparsed("name", specimen.displayName())));
            entity.setCustomNameVisible(false);
            if (entity instanceof LivingEntity living) {
                living.setAI(false);
                living.setCollidable(false);
                AttributeInstance scale = living.getAttribute(Attribute.SCALE);
                if (scale != null) {
                    scale.setBaseValue(
                            Math.min(MAX_SCALE, SCALE * specimen.size().scale()));
                }
            }
            teams.ghost(entity.getUniqueId().toString());
            entities.add(entity);
        }
        return entities;
    }

    private static Entity shell(Location at, double size) {
        float half = (float) size / 2f;
        return at.getWorld().spawn(at, BlockDisplay.class, display -> {
            display.setBlock(Material.SHULKER_BOX.createBlockData());
            display.setTransformation(new Transformation(
                    new Vector3f(-half, 0f, -half),
                    new AxisAngle4f(),
                    new Vector3f((float) size, (float) size, (float) size),
                    new AxisAngle4f()));
            display.setTeleportDuration(2);
            display.addScoreboardTag(TAG);
            display.setPersistent(false);
        });
    }

    void remove(UUID playerId) {
        Shown old = shown.remove(playerId);
        if (old != null) {
            old.entities().forEach(this::despawn);
        }
    }

    private void despawn(Entity entity) {
        teams.unghost(entity.getUniqueId().toString());
        entity.remove();
    }

    boolean isHelper(Entity entity) {
        return entity.getScoreboardTags().contains(TAG);
    }

    void clear() {
        shown.values().forEach(old -> old.entities().forEach(this::despawn));
        shown.clear();
    }
}
