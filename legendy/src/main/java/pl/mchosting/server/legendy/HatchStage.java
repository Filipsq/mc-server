package pl.mchosting.server.legendy;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.Expedition.Member;

/**
 * Plays a {@link StageScript} for one player, right where they stand (Fiq 2026-12-23: "wolałbym otwierać tak patrząc się
 * na jajko"). Meanwhile they look through a camera in the place of their own eyes, so nothing jumps: it only turns
 * straight and a little down. The stage is as large as there is room for ({@link StageFit}); nobody else sees any of it,
 * and what stands in front of the player is out of sight until the end.
 */
final class HatchStage {
    /**
     * Ticks the game of the player knows the camera before they look through it, so that it already looks where they do.
     * Usually it hears of it at once. If not even after the second, there is no show, only what was in the eggs.
     */
    private static final int KNOWN = 2, PATIENCE = 60;

    /** A display takes a little longer for a pose than until the next one comes, so a late one does not stop it. */
    private static final int GLIDE = StageScript.STEP + 1;

    /** How high the eyes of an armour stand are: at its size the camera sees from the height of the player's. */
    private static final double STAND_EYES = 1.7775;

    /** The camera turns this many degrees a tick at most, and the show begins this many ticks before it is there. */
    private static final float TURN = 9, EARLY = 4;

    /** Ticks between two looks around for things that came in front of the player, and how far those reach. */
    private static final int AROUND = 4;

    private static final double SIGHT = 40;

    /** How large an egg of the hatchery is, as a ball round its middle, and the rainbow egg over its altar. */
    private static final float EGG = .9f, GREAT_EGG = 1.4f;

    /** An egg nearer than this to the eyes would leave no room for a stage; it is out of sight meanwhile. */
    private static final double CLOSE = 1.9;

    /** Nearer than this to the eyes the game draws nothing; only the frame of the stage would come so near. */
    private static final float CLEAR = .06f;

    /** One display of the show and what the player's game knows of it. */
    private static final class Actor {
        final StageProp prop;
        final Display display;
        StagePose pose;
        StageProp.Look look;

        Actor(StageProp prop, Display display, StagePose pose, StageProp.Look look) {
            this.prop = prop;
            this.display = display;
            this.pose = pose;
            this.look = look;
        }
    }

    final Member m;
    private final Player player;
    private final Plugin plugin = JavaPlugin.getProvidingPlugin(HatchStage.class);
    private final StageScript script;
    /** Where the player stood, and the way they played. */
    private final Location home;

    private final GameMode mode;
    private final boolean wings;
    /** The eyes, turned as the displays are. */
    private final Location eyes;

    private final StageFit.Place place;
    private final ArmorStand camera;
    /** The look the player came with and the one straight at the stage, and the ticks from one to the other. */
    private final float yaw, pitch, yawTo, pitchTo;

    private final int turning;
    private final Deque<StageProp> waiting;
    private final List<Actor> actors = new ArrayList<>();
    private final Map<StageProp.Model, ItemStack> items = new HashMap<>();
    private final Set<Entity> away = new HashSet<>();
    /** Ticks since the eggs were bought; that the camera is known; that it is looked through; and of the show. */
    private int age, known, looking, t = -1;

    private boolean watching, released, over;

    /** @param balls middles of the eggs the lobby shows near the player; nothing else round is on the way */
    HatchStage(Member m, StageScript script, Location rainbow, List<Location> balls) {
        this.m = m;
        this.script = script;
        player = m.player;
        home = player.getLocation();
        mode = player.getGameMode();
        wings = player.getAllowFlight();
        double height = player.getEyeHeight(true);
        eyes = home.clone().add(0, height, 0);
        yaw = home.getYaw();
        pitch = home.getPitch();
        float straight = StageView.STEP * Math.round(yaw / StageView.STEP);
        place = StageFit.find(script.layout, ground(height), new Room(straight, rainbow, balls)::free);
        yawTo = straight + place.turn();
        pitchTo = script.layout.view().steps() * StageView.STEP;
        turning = Math.round(Math.max(Math.abs(yawTo - yaw), Math.abs(pitchTo - pitch)) / TURN);
        eyes.setYaw(yawTo + 180);
        eyes.setPitch(0);
        waiting = new ArrayDeque<>(script.props().stream()
                .sorted(Comparator.comparingInt(StageProp::from))
                .toList());
        camera = home.getWorld().spawn(home, ArmorStand.class, e -> {
            e.setPersistent(false);
            e.setVisibleByDefault(false);
            e.addScoreboardTag(Showcase.TAG);
            e.setInvisible(true);
            e.setInvulnerable(true);
            e.setGravity(false);
            e.setSilent(true);
            e.setBasePlate(false);
            var scale = e.getAttribute(Attribute.SCALE);
            if (scale != null) scale.setBaseValue(height / STAND_EYES);
            // Whoever plays with a camera behind their back (F5) sees the stage from its right place too.
            var behind = e.getAttribute(Attribute.CAMERA_DISTANCE);
            if (behind != null) behind.setBaseValue(0);
            e.setRotation(yaw, pitch);
        });
        player.showEntity(plugin, camera);
        player.leaveVehicle();
        player.setVelocity(new Vector());
        player.setGameMode(GameMode.SPECTATOR);
        player.sendActionBar(Component.empty());
        around();
    }

    // -------------------------------------------------------------------------------------- the place

    /** How far below the eyes the ground is: further when the player is in the air. */
    private double ground(double height) {
        RayTraceResult hit = eyes.getWorld()
                .rayTraceBlocks(
                        eyes, new Vector(0, -1, 0), 3 * height, FluidCollisionMode.NEVER, true, HatchStage::there);
        return hit == null ? 3 * height : hit.getHitPosition().distance(eyes.toVector());
    }

    /** What is around the player: blocks and the eggs on show. */
    private final class Room {
        private final float yaw;
        private final Vector3f rainbow;
        private final List<Vector3f> eggs = new ArrayList<>();

        Room(float yaw, Location rainbow, List<Location> balls) {
            this.yaw = yaw;
            this.rainbow = rainbow == null ? null : from(rainbow);
            for (Location ball : balls) if (!close(ball)) eggs.add(from(ball));
        }

        private Vector3f from(Location at) {
            return at.toVector().subtract(eyes.toVector()).toVector3f();
        }

        double free(float turn, float x, float y) {
            StageLayout layout = script.layout;
            Vector3f way = layout.view().point(x, y, 1).rotateY((float) Math.toRadians(180 - yaw - turn));
            double most = layout.depth(x, y) * 1.1, length = way.length();
            RayTraceResult hit = eyes.getWorld()
                    .rayTraceBlocks(
                            eyes,
                            Vector.fromJOML(way),
                            most * length,
                            FluidCollisionMode.NEVER,
                            false,
                            HatchStage::there);
            if (hit != null) most = hit.getHitPosition().distance(eyes.toVector()) / length;
            for (Vector3f egg : eggs) most = Math.min(most, StageFit.meets(way, egg, EGG));
            return rainbow == null ? most : Math.min(most, StageFit.meets(way, rainbow, GREAT_EGG));
        }
    }

    private boolean close(Location at) {
        return at.distanceSquared(eyes) < CLOSE * CLOSE;
    }

    /** Whether the player sees the block. */
    private static boolean there(Block block) {
        Material type = block.getType();
        return type != Material.BARRIER && type != Material.LIGHT && type != Material.STRUCTURE_VOID;
    }

    /** Takes whoever and whatever is on the stage or in front of it out of the player's sight. */
    private void around() {
        double deep = script.layout.back() * place.share();
        Vector3f way = new Vector3f(0, 0, -1).rotateY((float) Math.toRadians(180 - yawTo)),
                right = new Vector3f(1, 0, 0).rotateY((float) Math.toRadians(180 - yawTo));
        // What only some may see is either not for this player or part of the show.
        for (Entity e : home.getWorld()
                .getNearbyEntities(
                        eyes, SIGHT, SIGHT, SIGHT, e -> e.isVisibleByDefault() && !(e instanceof Interaction))) {
            if (e == player || away.contains(e)) continue;
            Vector3f at = e.getLocation().toVector().subtract(eyes.toVector()).toVector3f();
            // Those who walk stand in front of the veil with half of themselves before their middle is there.
            double front = way.dot(at), side = Math.abs(right.dot(at)), wide = e instanceof Display ? 0 : .8;
            boolean before = front > -1 && front < deep + wide && side < 1.8 * Math.max(0, front) + 1.2;
            // An outline shines through everything, the stage too.
            if (!before && !e.isGlowing() && !(e instanceof Display && close(e.getLocation()))) continue;
            player.hideEntity(plugin, e);
            away.add(e);
        }
    }

    // --------------------------------------------------------------------------------------- the show

    /** What the player reads over the hotbar meanwhile: how to skip, for as long as nothing is written there. */
    String hint() {
        return t < script.burst - 6 ? "<gray>Shift • pomiń" : "";
    }

    /** One tick; false once the show is over. */
    boolean tick() {
        age++;
        if (age % AROUND == 0) around();
        // A game that does not know the camera would not look through it, and would never be told again.
        if (!watching && (!camera.isTrackedBy(player) || ++known < KNOWN)) return age < PATIENCE;
        watching = true;
        float way = RainbowTimeline.smooth(turning == 0 ? 1 : looking / (float) turning);
        if (looking <= turning) camera.setRotation(yaw + (yawTo - yaw) * way, pitch + (pitchTo - pitch) * way);
        // Whatever took the camera away, for example another plugin: back to it.
        if (camera.isValid() && player.getSpectatorTarget() != camera) player.setSpectatorTarget(camera);
        looking++;
        if (looking <= 1 + Math.max(0, turning - EARLY)) return true;
        t++;
        var input = player.getCurrentInput();
        boolean pressed = input.isSneak() || input.isJump();
        if (!pressed) released = true;
        else if (released && t > 4) {
            released = false;
            t = script.skip(t);
            if (t < script.end) HatcherySfx.skip(m);
        }
        if (t == 0) HatcherySfx.begin(m, script.ultimate());
        if (t == script.burst) HatcherySfx.burst(m, script.greatest());
        if (t >= script.end) return false;
        if (t % StageScript.STEP == 0) draw();
        return true;
    }

    private void draw() {
        for (Iterator<Actor> it = actors.iterator(); it.hasNext(); ) {
            Actor actor = it.next();
            if (t >= actor.prop.to()) {
                actor.display.remove();
                it.remove();
                continue;
            }
            StageProp.Look look = actor.prop.looks().at(t);
            if (!look.equals(actor.look)) dress(actor.display, look);
            actor.look = look;
            StagePose next = actor.prop.motion().at(t + StageScript.STEP);
            if (next.equals(actor.pose, 5e-4f)) continue;
            actor.pose = next;
            actor.display.setInterpolationDelay(0);
            actor.display.setInterpolationDuration(GLIDE);
            actor.display.setTransformation(transformation(next, look));
        }
        while (!waiting.isEmpty() && waiting.peek().from() <= t) {
            StageProp prop = waiting.poll();
            if (t < prop.to()) actors.add(enter(prop));
        }
    }

    private Actor enter(StageProp prop) {
        StageProp.Look look = prop.looks().at(t);
        StagePose pose = prop.motion().at(t);
        Class<? extends Display> kind = look instanceof StageProp.Model ? ItemDisplay.class : TextDisplay.class;
        World world = home.getWorld();
        Display display = world.spawn(eyes, kind, e -> {
            e.setPersistent(false);
            e.setVisibleByDefault(false);
            e.addScoreboardTag(Showcase.TAG);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setBillboard(Display.Billboard.FIXED);
            if (e instanceof ItemDisplay item) item.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            if (e instanceof TextDisplay text) {
                text.setLineWidth(Integer.MAX_VALUE);
                text.setAlignment(TextDisplay.TextAlignment.CENTER);
                text.setBackgroundColor(Color.fromARGB(0));
                text.setShadowed(false);
            }
            dress(e, look);
            e.setTransformation(transformation(pose, look));
        });
        player.showEntity(plugin, display);
        return new Actor(prop, display, pose, look);
    }

    private void dress(Display display, StageProp.Look look) {
        if (display instanceof ItemDisplay item && look instanceof StageProp.Model model)
            item.setItemStack(items.computeIfAbsent(
                    model, k -> k.color() < 0 ? Expedition.part(k.name()) : WeaponItems.dyed(k.name(), k.color())));
        if (display instanceof TextDisplay text && look instanceof StageProp.Words words)
            text.text(Component.text(words.text(), TextColor.color(words.color()))
                    .font(Key.key("mchosting", words.font())));
    }

    private Transformation transformation(StagePose pose, StageProp.Look look) {
        boolean frame = look instanceof StageProp.Model model && model.name().startsWith(StageScript.FRAME_NAME);
        StagePose near = pose.near(frame ? Math.max(place.share(), CLEAR / StageScript.FRAME) : place.share());
        boolean turned = look instanceof StageProp.Model model && model.front();
        return new Transformation(
                near.at(),
                near.turn(),
                near.size(),
                turned ? new Quaternionf(near.before()).rotateY((float) Math.PI) : near.before());
    }

    // ---------------------------------------------------------------------------------------- the end

    /** Whether the player looks through the camera of the show, which only its end may take away. */
    boolean holds() {
        return watching && !over;
    }

    /** Everything is as it was before: the player stands where they stood and looks where they look now. */
    void remove() {
        if (over) return;
        over = true;
        for (Actor actor : actors) actor.display.remove();
        actors.clear();
        for (Entity e : away) if (e.isValid()) player.showEntity(plugin, e);
        away.clear();
        if (t < script.end) HatcherySfx.silence(m);
        player.setSpectatorTarget(null);
        player.setGameMode(mode);
        player.setAllowFlight(wings);
        if (player.getWorld() == home.getWorld()) {
            Location back = home.clone();
            if (watching)
                back.setRotation(
                        camera.getLocation().getYaw(), camera.getLocation().getPitch());
            player.teleport(back);
        }
        camera.remove();
    }
}
