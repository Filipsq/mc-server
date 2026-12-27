package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * What one racer sees of a race and nobody else does: the buoys of the next gate under two lights, those of the gate after it
 * without, and the ghost. Everything else of the track is not there yet or not there any more.
 */
final class RaceShow {

    static final String START = "wyscig_flaga";

    private static final String LEFT = "wyscig_boja_lewa";
    private static final String RIGHT = "wyscig_boja_prawa";
    private static final String BANNER = "wyscig_meta";
    private static final String LIGHT = "wyscig_slup";

    private static final int GOLD = 0xFFC93C;
    private static final int GREEN = 0x5CF08A;
    private static final int RED = 0xFF4A3A;

    /** Blocks the banner is wide in its file, and how much higher than there it hangs, so that a captain passes below. */
    private static final float WIDE = 46 / 16f;

    private static final float HIGH = 4.2f;

    /** Size of a buoy, and how far its middle floats above the water. */
    private static final float BUOY = 1.7f;

    private static final float FLOATS = 0.1f;

    /** The light is three blocks high in its file and stands around its middle. */
    private static final float SLIM = 1.5f;

    private static final float TALL = 9;

    /** How far everything is seen, in the 64 blocks the game counts in. */
    private static final float SIGHT = 3;

    /** Ticks between two poses of the buoys, and after which a gate that was passed is gone. */
    private static final int ROCK = 20;

    private static final int GONE = 12;

    /** Blocks before or behind the own boat, and beside it, within which the ghost would lie in it and hide the way. */
    private static final double AHEAD = 8;

    private static final double BESIDE = 2.7;

    /** So far away nobody sees the ghost. */
    private static final double FAR = 110;

    /** Ticks between two places of the ghost. */
    private static final int BEAT = 2;

    /** The colours of the ghost: as pale as the foam. */
    private static final List<Color> PALE = List.of(Color.fromRGB(0xE4F8FF), Color.fromRGB(0xA9E4FF), Color.WHITE);

    /** What stands of one gate. */
    private static final class Shown {
        private final List<ItemDisplay> buoys = new ArrayList<>();
        private final List<ItemDisplay> lights = new ArrayList<>();
        private int leaves = -1;

        private void remove() {
            buoys.forEach(Entity::remove);
            lights.forEach(Entity::remove);
        }
    }

    private final LowiskoPlugin game;
    private final World world;
    private final Player player;
    private final Hull boat;
    private final Track track;
    private final Map<Integer, Shown> gates = new HashMap<>();

    /** The number of the next gate; -1 is the start line. */
    private int next = -1;

    private boolean missed;
    private ItemDisplay ghost;
    private int ticks;

    /** @param boat the one the player sits in */
    RaceShow(LowiskoPlugin game, World world, Player player, Hull boat, Track track) {
        this.game = game;
        this.world = world;
        this.player = player;
        this.boat = boat;
        this.track = track;
    }

    /** The race begins, or a gate was passed: this one is the next. */
    void next(int number) {
        dim(gates.get(next));
        next = number;
        missed = false;
        gates.forEach((gate, shown) -> {
            if (gate < number && shown.leaves < 0) {
                shown.leaves = ticks + GONE;
            }
        });
    }

    /** The next gate was missed: its lights turn red until the boat is through. */
    void missed() {
        missed = true;
        Shown shown = gates.get(next);
        if (shown != null) {
            shown.lights.forEach(light -> light.setItemStack(light(RED)));
        }
    }

    /** @param pale where the ghost is now, if there is one */
    void tick(Optional<RaceGhost.Pose> pale) {
        ticks++;
        gates.values().removeIf(shown -> {
            boolean gone = shown.leaves >= 0 && ticks >= shown.leaves
                    || shown.buoys.stream().anyMatch(Entity::isDead);
            if (gone) {
                shown.remove();
            }
            return gone;
        });
        for (int number = next; number <= Math.min(Math.max(next + 1, 1), track.gates.size() - 1); number++) {
            Track.Gate gate = number < 0 ? track.start : track.gates.get(number);
            if (!gates.containsKey(number) && loaded(gate.x(), gate.z())) {
                gates.put(number, raise(gate, number));
            }
            Shown shown = gates.get(number);
            if (shown != null && number == Math.max(0, next) && shown.lights.isEmpty()) {
                shine(gate, shown, number == track.gates.size() - 1);
            }
        }
        if (ticks % ROCK == 0) {
            gates.values().forEach(shown -> {
                for (int i = 0; i < Math.min(2, shown.buoys.size()); i++) {
                    ItemDisplay buoy = shown.buoys.get(i);
                    buoy.setInterpolationDelay(0);
                    buoy.setTransformation(rocks(ticks + 37 * i, BUOY));
                }
            });
        }
        if (ticks % BEAT == 0) {
            haunt(pale);
        }
    }

    private boolean loaded(double x, double z) {
        return world.isChunkLoaded((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4);
    }

    private Shown raise(Track.Gate gate, int number) {
        Shown shown = new Shown();
        shown.buoys.add(buoy(gate, -1, LEFT));
        shown.buoys.add(buoy(gate, 1, RIGHT));
        if (number < 0 || number == track.gates.size() - 1) {
            shown.buoys.add(own(gate.x(), gate.z(), Vessel.item(game, BANNER), display -> {
                display.setBrightness(new Display.Brightness(15, 15));
                display.setTransformation(new Transformation(
                        new Vector3f(0, HIGH * 0.8f, 0),
                        new Quaternionf().rotateY((float) Math.atan2(-gate.aheadX(), -gate.aheadZ())),
                        new Vector3f((float) (2 * gate.half() / WIDE), HIGH, HIGH),
                        new Quaternionf()));
            }));
        }
        return shown;
    }

    private ItemDisplay buoy(Track.Gate gate, int side, String model) {
        return own(gate.buoyX(side), gate.buoyZ(side), Vessel.item(game, model), display -> {
            display.setBrightness(new Display.Brightness(9, 15));
            display.setInterpolationDuration(ROCK);
            display.setTransformation(rocks(ticks, BUOY));
        });
    }

    /** Something that floats leans a little to all sides, one after the other. */
    static Transformation rocks(int age, float size) {
        return new Transformation(
                new Vector3f(0, FLOATS + 0.1f * size + 0.07f * (float) Math.sin(age * 0.09), 0),
                new Quaternionf()
                        .rotateX(0.09f * (float) Math.sin(age * 0.062))
                        .rotateZ(0.09f * (float) Math.sin(age * 0.047 + 1)),
                new Vector3f(size),
                new Quaternionf());
    }

    private void shine(Track.Gate gate, Shown shown, boolean finish) {
        int colour = missed ? RED : finish ? GREEN : GOLD;
        for (int i = 0; i < 2; i++) {
            ItemDisplay buoy = shown.buoys.get(i);
            buoy.setBrightness(new Display.Brightness(15, 15));
            buoy.setGlowColorOverride(Color.fromRGB(i == 0 ? RED : GREEN));
            buoy.setGlowing(true);
            shown.lights.add(own(gate.buoyX(2 * i - 1), gate.buoyZ(2 * i - 1), light(colour), display -> {
                display.setBrightness(new Display.Brightness(15, 15));
                display.setTransformation(new Transformation(
                        new Vector3f(0, 1.5f * TALL + 2.4f, 0),
                        new Quaternionf(),
                        new Vector3f(SLIM, TALL, SLIM),
                        new Quaternionf()));
            }));
        }
    }

    private static void dim(Shown shown) {
        if (shown != null) {
            shown.lights.forEach(Entity::remove);
            shown.buoys.forEach(buoy -> buoy.setGlowing(false));
        }
    }

    private ItemStack light(int colour) {
        return coloured(LIGHT, List.of(Color.fromRGB(colour)));
    }

    private ItemStack coloured(String model, List<Color> colours) {
        ItemStack item = Vessel.item(game, model);
        item.editMeta(meta -> {
            var data = meta.getCustomModelDataComponent();
            data.setColors(colours);
            meta.setCustomModelDataComponent(data);
        });
        return item;
    }

    /** A display on the water that only the racer sees. */
    private ItemDisplay own(double x, double z, ItemStack item, Consumer<ItemDisplay> look) {
        ItemDisplay made = world.spawn(new Location(world, x, Vessel.WATER, z), ItemDisplay.class, display -> {
            display.setVisibleByDefault(false);
            display.setPersistent(false);
            display.setItemStack(item);
            display.setViewRange(SIGHT);
            look.accept(display);
        });
        player.showEntity(game, made);
        return made;
    }

    // ---------------------------------------------------------------- the ghost

    private void haunt(Optional<RaceGhost.Pose> pale) {
        RaceGhost.Pose pose = pale.filter(place -> clear(boat.yaw(), place.x() - boat.x(), place.z() - boat.z()))
                .filter(place -> loaded(place.x(), place.z()))
                .orElse(null);
        if (pose == null || ghost != null && ghost.isDead()) {
            exorcise();
            return;
        }
        if (ghost == null) {
            BoatLook.Piece hull = BoatLook.of(Races.BOAT).pieces().getFirst();
            ghost = own(pose.x(), pose.z(), coloured(hull.model(), PALE), display -> {
                display.setBrightness(new Display.Brightness(15, 15));
                display.setGlowColorOverride(PALE.get(1));
                display.setGlowing(true);
                display.setTeleportDuration(BEAT + 1);
                display.setInterpolationDuration(BEAT + 1);
                display.setTransformation(sails(pose.yaw()));
            });
            return;
        }
        ghost.teleport(new Location(world, pose.x(), Vessel.WATER, pose.z()));
        ghost.setInterpolationDelay(0);
        ghost.setTransformation(sails(pose.yaw()));
    }

    /** Whether a ghost so far to the east and to the south is in sight and not in the own boat: side by side is fine. */
    static boolean clear(double bow, double east, double south) {
        double yaw = Math.toRadians(bow);
        double ahead = Math.abs(south * Math.cos(yaw) - east * Math.sin(yaw));
        double beside = Math.abs(east * Math.cos(yaw) + south * Math.sin(yaw));
        return Math.hypot(east, south) < FAR && (ahead > AHEAD || beside > BESIDE);
    }

    private static Transformation sails(double yaw) {
        BoatLook.Piece hull = BoatLook.of(Races.BOAT).pieces().getFirst();
        Quaternionf turned = new Quaternionf().rotateY((float) -Math.toRadians(yaw));
        return new Transformation(
                turned.transform(new Vector3f(hull.joint())), turned, new Vector3f(hull.scale()), new Quaternionf());
    }

    private void exorcise() {
        if (ghost != null) {
            ghost.remove();
            ghost = null;
        }
    }

    void remove() {
        gates.values().forEach(Shown::remove);
        gates.clear();
        exorcise();
    }
}
