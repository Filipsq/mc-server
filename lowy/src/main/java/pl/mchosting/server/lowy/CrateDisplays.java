package pl.mchosting.server.lowy;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * A {@link CrateStage} in the world, around a crate of the square, for the eyes of one player. All displays stand in the
 * middle of the crate and only their shapes move. Main thread only.
 */
final class CrateDisplays implements CrateStage {

    private static final Display.Brightness LIT = new Display.Brightness(15, 15);
    private static final float VIEW_RANGE = 2;
    private static final int LINE_WIDTH = 2000;
    /** The game does not draw texts that are more transparent than this. */
    private static final float FAINTEST = .1f;
    /** A thing that turns more than this in one tick does not turn: it is a card that shows its other side now. */
    private static final double JUMP = Math.toRadians(95);

    private final Plugin plugin;
    private final Player player;
    private final Location ground;
    private final Map<String, Piece> pieces = new HashMap<>();
    /** Ticks in which things glide to their next place. */
    private int glide = 2;

    private int frame;

    CrateDisplays(Plugin plugin, Player player, Location ground) {
        this.plugin = plugin;
        this.player = player;
        this.ground = ground;
    }

    /** One thing on the stage as the player's game knows it, and the last frame it was drawn in. */
    private static final class Piece {
        private final Display display;
        private Object look;
        private CratePose pose;
        private int glide;
        private int drawn;

        Piece(Display display, Object look, CratePose pose) {
            this.display = display;
            this.look = look;
            this.pose = pose;
        }
    }

    private record Words(List<Line> lines, int opacity) {}

    /** Begins a new picture; things glide into it for {@code ticks}. */
    void begin(int ticks) {
        frame++;
        glide = ticks;
    }

    /** The picture is done: what was not drawn in it is gone. */
    void end() {
        pieces.values().removeIf(piece -> {
            if (piece.drawn == frame) {
                return false;
            }
            piece.display.remove();
            return true;
        });
        reveal();
    }

    /** After a far teleport the server forgets what it was told to show, so this is asked again and again. */
    void reveal() {
        for (Piece piece : pieces.values()) {
            if (!player.canSee(piece.display)) {
                player.showEntity(plugin, piece.display);
            }
        }
    }

    void clear() {
        pieces.values().forEach(piece -> piece.display.remove());
        pieces.clear();
    }

    boolean owns(Entity entity) {
        return pieces.values().stream().anyMatch(piece -> piece.display.equals(entity));
    }

    int size() {
        return pieces.size();
    }

    // ---- places ----

    /** A place in the world as {@link CratePose} counts it. */
    static Vector3f local(Location ground, Location at) {
        return at.toVector().subtract(ground.toVector()).toVector3f().rotateY((float) Math.toRadians(ground.getYaw()));
    }

    /** And back again; it looks the way the crate does. */
    static Location world(Location ground, Vector3fc at) {
        Vector3f turned = at.rotateY((float) -Math.toRadians(ground.getYaw()), new Vector3f());
        return ground.clone().add(turned.x, turned.y, turned.z);
    }

    // ---- the stage ----

    @Override
    public void model(String key, String model, int colour, CratePose pose) {
        show(key, ShotScreen.item(model, colour), pose);
    }

    @Override
    public void words(String key, List<Line> lines, float alpha, CratePose pose) {
        if (alpha > FAINTEST) {
            show(key, new Words(lines, Math.round(alpha * 255)), pose);
        }
    }

    private void show(String key, Object look, CratePose pose) {
        Piece piece = pieces.get(key);
        if (piece == null) {
            piece = new Piece(spawn(look, pose), look, pose);
            pieces.put(key, piece);
        } else {
            change(piece, look, pose);
        }
        piece.drawn = frame;
    }

    private Display spawn(Object look, CratePose pose) {
        Class<? extends Display> kind = look instanceof Words ? TextDisplay.class : ItemDisplay.class;
        return ground.getWorld().spawn(ground, kind, display -> {
            display.setPersistent(false);
            display.setVisibleByDefault(false);
            display.setBrightness(LIT);
            display.setViewRange(VIEW_RANGE);
            if (display instanceof ItemDisplay item) {
                item.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            } else if (display instanceof TextDisplay text) {
                text.setLineWidth(LINE_WIDTH);
                text.setBackgroundColor(Color.fromARGB(0));
            }
            dress(display, null, look);
            display.setTransformation(shape(pose));
        });
    }

    /** Tells the player's game only what is new. */
    private void change(Piece piece, Object look, CratePose pose) {
        // The items of the models are kept, so the same look is the same item.
        if (look != piece.look && !(look instanceof Words && look.equals(piece.look))) {
            dress(piece.display, piece.look, look);
            piece.look = look;
        }
        if (pose.same(piece.pose)) {
            return;
        }
        int ticks = angle(piece.pose, pose) > JUMP ? 0 : glide;
        if (piece.glide != ticks) {
            piece.glide = ticks;
            piece.display.setInterpolationDuration(ticks);
        }
        piece.pose = pose;
        piece.display.setInterpolationDelay(0);
        piece.display.setTransformation(shape(pose));
    }

    private static double angle(CratePose from, CratePose to) {
        double half = Math.abs(from.turn().dot(to.turn()));
        return 2 * Math.acos(Math.min(1, half));
    }

    private static void dress(Display display, Object old, Object look) {
        if (display instanceof TextDisplay text && look instanceof Words words) {
            if (!(old instanceof Words before) || !before.lines().equals(words.lines())) {
                text.text(text(words.lines()));
            }
            text.setTextOpacity((byte) words.opacity());
        } else if (display instanceof ItemDisplay item && look instanceof ItemStack stack) {
            item.setItemStack(stack);
        }
    }

    private static Component text(List<Line> lines) {
        TextComponent.Builder all = Component.text().shadowColor(ShadowColor.none());
        for (int i = 0; i < lines.size(); i++) {
            Line line = lines.get(i);
            if (i > 0) {
                all.append(Component.newline());
            }
            all.append(Component.text(line.text(), TextColor.color(line.colour()))
                    .font(Key.key("mchosting", line.font())));
        }
        return all.build();
    }

    private static Transformation shape(CratePose pose) {
        return new Transformation(pose.at(), pose.turn(), pose.size(), pose.before());
    }

    @Override
    public void bits(Bits bits, Vector3fc at, int count, Vector3fc spread, float speed) {
        Particle particle = switch (bits) {
            case SPARKS -> Particle.FIREWORK;
            case STARS -> Particle.WAX_ON;
            case SPLINTERS -> Particle.CRIT;
        };
        double turn = Math.toRadians(ground.getYaw());
        double cos = Math.abs(Math.cos(turn));
        double sin = Math.abs(Math.sin(turn));
        player.spawnParticle(
                particle,
                world(ground, at),
                count,
                cos * spread.x() + sin * spread.z(),
                spread.y(),
                sin * spread.x() + cos * spread.z(),
                speed);
    }

    @Override
    public void sound(String key, float volume, float pitch) {
        Ears.play(
                player, Sound.sound(Key.key("mchosting", "lowy.skrzynia." + key), Sound.Source.MASTER, volume, pitch));
    }
}
