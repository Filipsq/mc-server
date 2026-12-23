package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.random.RandomGenerator;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.plugin.Plugin;
import org.joml.Vector3f;

/**
 * A {@link ZoneEvent} in one copy of the map: its animals move along an {@link EventPath} until somebody catches them
 * or the event is over. They are in the {@link Herd} as its guests, so a shot catches them like any other wild
 * animal; {@link #caught} says what they bring more.
 */
final class ZoneShow {

    /** The scenery folds up so many ticks before the end. */
    private static final int LAST_TICKS = 14;

    /** The warden climbs out of the ground, roars and digs itself in: in ticks after it came and before it goes. */
    private static final int EMERGED = 134;

    private static final int ROARS = 165;
    private static final int ROARED = 249;
    private static final int DIGS = 100;

    /** One animal of the event, on its way or waiting for its next turn. */
    private static final class Actor {
        final int number;
        final Species species;
        Entity entity;
        EventPath.Pose pose;
        /** What flies or walks with it. */
        EventProp gear;
        /** Its burrow or portal. */
        EventProp home;
        /** Ticks since it came. */
        int age;

        boolean caught;

        Actor(int number, Species species) {
            this.number = number;
            this.species = species;
        }
    }

    private final World world;
    private final int offsetX;
    private final ZoneEvent event;
    private final Herd herd;
    private final GlowTeams glow;
    private final EventPath path;
    private final EventFx fx;
    private final List<Actor> actors = new ArrayList<>();
    /** Everything made of blocks, also what is folding up. */
    private final List<EventProp> props = new ArrayList<>();
    /** Hunters who have read what is going on. */
    private final Set<UUID> told = new HashSet<>();

    private final Map<UUID, Integer> catches = new HashMap<>();
    private int tick;

    ZoneShow(ZoneEvent event, World world, int offsetX, Herd herd, GlowTeams glow, RandomGenerator random) {
        this.event = event;
        this.world = world;
        this.offsetX = offsetX;
        this.herd = herd;
        this.glow = glow;
        this.fx = new EventFx(world, event);
        this.path = EventPath.clearest(
                event, random, (x, y, z) -> !world.getBlockAt(x + offsetX, y, z).isPassable());
        for (int i = 0; i < event.animals(); i++) actors.add(new Actor(i, event.species(i)));
    }

    ZoneEvent event() {
        return event;
    }

    int secondsLeft() {
        return (EventPath.TICKS - tick + 19) / 20;
    }

    /** True for the first time a hunter asks. */
    boolean tellsNow(Player player) {
        return told.add(player.getUniqueId());
    }

    int catchesOf(UUID playerId) {
        return catches.getOrDefault(playerId, 0);
    }

    /** Shows or hides everything made of blocks; the animals are the herd's. */
    void showProps(Plugin plugin, Player player, boolean visible) {
        props.forEach(prop -> prop.show(plugin, player, visible));
    }

    /** Hunters who caught something at this event. */
    Set<UUID> hunters() {
        return catches.keySet();
    }

    /** A tick of the event for the hunters near it. False once it is over. */
    boolean tick(List<Player> near) {
        fx.near(near);
        if (tick >= EventPath.TICKS) {
            clear();
            return false;
        }
        if (tick == 0) fx.start();
        Actor first = null;
        for (Actor actor : actors) {
            if (!actor.caught) move(actor);
            home(actor);
            if (first == null && actor.entity != null) first = actor;
        }
        if (first != null) fx.beat(first.entity.getLocation(), tick);
        props.removeIf(prop -> !prop.tick());
        tick++;
        return true;
    }

    private Location at(EventPath.Pose pose) {
        return new Location(world, pose.x() + offsetX, pose.y(), pose.z(), pose.yaw(), 0);
    }

    // ---- the animals ----

    private void move(Actor actor) {
        if (actor.entity != null && (!actor.entity.isValid() || !herd.isGuest(actor.entity))) {
            // Something else took it away, like the end of its chunk: it does not come again.
            herd.capture(actor.entity);
            glow.remove(actor.entity.getUniqueId().toString());
            forget(actor);
            actor.caught = true;
            return;
        }
        EventPath.Pose pose = path.at(actor.number, tick);
        if (pose == null) {
            if (actor.entity != null) leave(actor);
            return;
        }
        Location at = at(pose);
        boolean comes = actor.entity == null;
        double before = comes ? 0 : path.over(actor.pose);
        if (comes) {
            enter(actor, at);
        } else {
            OwnMoves.teleport(actor.entity, at);
            if (actor.entity instanceof LivingEntity living) living.setBodyYaw(at.getYaw());
            actor.age++;
        }
        actor.pose = pose;
        double over = path.over(pose);
        double width = actor.entity.getWidth();
        double height = actor.entity.getHeight();
        if (!comes && before < .1 != over < .1) {
            fx.hop(at, width, over >= .1);
            hop(actor, over >= .1);
        }
        if (event.move() == ZoneEvent.Move.RISE) rise(actor, at);
        gear(actor, at);
        fx.along(actor.number, at, width, height, actor.age);
        if (ZoneEvent.leads(actor.number)) fx.sparks(at, width, height, actor.age);
    }

    private void enter(Actor actor, Location at) {
        Entity entity = SpeciesLook.spawn(at, actor.species);
        entity.addScoreboardTag(Herd.TAG);
        entity.setPersistent(false);
        entity.setSilent(true);
        entity.setGravity(false);
        SpeciesLook.style(entity, actor.species);
        boolean leads = ZoneEvent.leads(actor.number);
        if (entity instanceof LivingEntity living) {
            // Still collidable: Paper lets shots fly through living entities that are not.
            living.setAI(false);
            living.setBodyYaw(at.getYaw());
            AttributeInstance scale = living.getAttribute(Attribute.SCALE);
            if (scale != null) scale.setBaseValue(event.scale(actor.number));
        }
        if (leads) {
            entity.customName(Text.text("<gold><b>✦ Szczęście ×" + Math.round(ZoneEvent.LEADER.luck()) + "</b>"));
            entity.setCustomNameVisible(true);
        }
        NamedTextColor colour = leads ? NamedTextColor.GOLD : NamedTextColor.WHITE;
        switch (event.move()) {
            case RISE -> entity.setPose(Pose.EMERGING, true);
            case SOULS -> {
                // Only its outline is seen, with little flames around.
                entity.setInvisible(true);
                if (!leads) colour = NamedTextColor.AQUA;
                if (entity instanceof LivingEntity living && living.getEquipment() != null) {
                    living.getEquipment().clear();
                }
            }
            default -> {}
        }
        entity.setGlowing(true);
        glow.add(colour, entity.getUniqueId().toString());
        herd.enlist(entity, actor.species);
        actor.entity = entity;
        actor.age = 0;
        actor.gear = switch (event.move()) {
            case DROP -> prop(at, EventProp.parachute(actor.number, event.scale(actor.number)));
            case THREAD -> prop(at, EventProp.thread());
            case CARAVAN -> prop(at, EventProp.load(actor.number, event.scale(actor.number)));
            default -> null;
        };
        fx.enter(at, entity.getWidth(), entity.getHeight());
    }

    private EventProp prop(Location at, List<EventProp.Part> parts) {
        EventProp prop = new EventProp(at, parts);
        props.add(prop);
        return prop;
    }

    /** Nobody caught it this time; most of them come again. */
    private void leave(Actor actor) {
        Entity entity = actor.entity;
        fx.leave(entity.getLocation(), entity.getWidth(), entity.getHeight());
        forget(actor);
        herd.capture(entity);
        glow.remove(entity.getUniqueId().toString());
        entity.remove();
    }

    private static void forget(Actor actor) {
        actor.entity = null;
        if (actor.gear != null) actor.gear.fold();
        actor.gear = null;
    }

    private void hop(Actor actor, boolean up) {
        if (event.move() == ZoneEvent.Move.LEAP) {
            actor.entity.setPose(up ? Pose.LONG_JUMPING : Pose.STANDING, up);
        } else if (event.move() == ZoneEvent.Move.DROP && !up && actor.gear != null) {
            actor.gear.fold();
        }
    }

    /** The warden's own animations for climbing out of the ground, roaring and digging itself in again. */
    private void rise(Actor actor, Location at) {
        if (path.at(actor.number, tick + DIGS) == null && actor.entity.getPose() != Pose.DIGGING) {
            actor.entity.setPose(Pose.DIGGING, true);
            fx.dig(at);
        } else if (actor.age == EMERGED || actor.age == ROARED) {
            actor.entity.setPose(Pose.STANDING, true);
        } else if (actor.age == ROARS) {
            actor.entity.setPose(Pose.ROARING, true);
            fx.roar(at);
        }
    }

    private void gear(Actor actor, Location at) {
        if (actor.gear == null) return;
        if (event.move() == ZoneEvent.Move.THREAD) {
            Location anchor = at(path.thread(actor.number, tick));
            Vector3f roof =
                    new Vector3f((float) (anchor.getX() - at.getX()), (float) (anchor.getY() - at.getY()), (float)
                            (anchor.getZ() - at.getZ()));
            Vector3f back = new Vector3f(0, (float) (actor.entity.getHeight() * .8), 0);
            // The block looks along the map, not the way the spider does.
            at.setYaw(0);
            actor.gear.stretch(EventProp.line(back, roof, .07));
        }
        actor.gear.follow(at);
    }

    /** The burrow or the portal opens before its animal comes, and closes at the end. */
    private void home(Actor actor) {
        boolean portal = event.move() == ZoneEvent.Move.PORTAL;
        if (!portal && event.move() != ZoneEvent.Move.PEEK) return;
        double size = event.scale(actor.number);
        if (actor.home == null) {
            if (tick != path.opens(actor.number)) return;
            Location foot = at(path.home(actor.number));
            actor.home = prop(foot, portal ? EventProp.portal(1.35 * size) : EventProp.burrow(.7 * size));
            fx.open(foot);
        }
        if (tick == EventPath.TICKS - LAST_TICKS || portal && actor.caught) actor.home.fold();
        else if (portal) fx.portal(at(path.home(actor.number)), 1.35 * size, tick);
    }

    // ---- catches ----

    /**
     * A shot of the hunter hit this animal: from now on it is like any other that is being caught. Its prize, or
     * empty if it is not one of this event.
     */
    Optional<ZoneEvent.Prize> caught(Entity entity, UUID hunter) {
        for (Actor actor : actors) {
            if (!entity.equals(actor.entity)) continue;
            forget(actor);
            actor.caught = true;
            entity.setPose(Pose.STANDING, false);
            entity.setInvisible(false);
            entity.setCustomNameVisible(false);
            entity.customName(null);
            double deep = path.over(actor.pose);
            if (deep < 0) OwnMoves.teleport(entity, entity.getLocation().add(0, -deep, 0));
            catches.merge(hunter, 1, Integer::sum);
            return Optional.of(ZoneEvent.prize(actor.number));
        }
        return Optional.empty();
    }

    void clear() {
        for (Actor actor : actors) {
            if (actor.entity != null) leave(actor);
        }
        props.forEach(EventProp::remove);
        props.clear();
    }
}
