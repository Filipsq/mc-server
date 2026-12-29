package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.Locale;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The cloud over an animal with the fish it dreams of, for the one player who looks at it. The cloud is a picture of the font
 * {@code mchosting:lowisko_dymek} (resourcepack/lowisko_bubble.py, the numbers must match), the fish is its model, and the words
 * are written with the letters of the windows. It always looks as big as it has to be to be read.
 */
final class Bubble {

    /** One line below the fish. */
    record Line(WindowArt.Size size, String words, int colour, boolean clock) {}

    static final int INK = 0x22304F;
    static final int SOFT = 0x5B6B86;
    static final int GREEN = 0x1E9E4A;
    static final int RED = 0xD8402F;

    /** Pixels that words may be wide. */
    static final int WIDE = 88;

    static final String FONT = "lowisko_dymek";

    /** The four pictures of the cloud: the pen goes back a little after the left ones and to the beginning after the upper two. */
    static final String CLOUD = "\uE100\uE011\uE101\uE016\uE015\uE014\uE012\uE102\uE011\uE103";

    /** The clock and one pixel of air. */
    private static final String CLOCK = "\uE110\uE001";

    /** Blocks of a pixel of a text. */
    private static final float PIXEL = 1 / 40f;

    /** From the top of the head to the place of the cloud: its tail hangs below it. */
    private static final float TAIL = 46 * PIXEL;

    /** The lower edge of the words and the middle of the fish, from the place of the cloud. */
    private static final float WORDS = -21 * PIXEL;

    private static final float FISH = 24 * PIXEL;

    /** The lower edge of the name over it. */
    private static final float NAME = 48 * PIXEL;

    /** An icon lies this much of its slot above the middle of it (resourcepack/lowisko.py). */
    private static final float LIFT = 1.3f / 16;

    /** The room for the fish, in pixels. */
    private static final double FISH_WIDE = 78;

    private static final double FISH_HIGH = 29;

    /** The fish is nearly flat: nothing of it may reach out of the picture towards the player. */
    private static final float FLAT = 0.1f;

    /** At this distance it has its usual size; it never looks smaller or bigger from farther away. */
    private static final double USUAL = 5.5;

    private static final float SCALE = 0.78f;

    private static final int GLIDE = 3;

    /** Ticks in which it opens, a little too wide at first, and in which it closes. */
    private static final int OPENS = 5;

    private static final int CLOSES = 3;

    private final Player viewer;
    private final boolean pictures;
    private final TextDisplay cloud;
    private final TextDisplay words;
    private final ItemDisplay fish;

    /** Blocks that a slot with the fish would be wide. */
    private final float slot;

    private List<Line> said = List.of();
    private Location place;
    private float scale;
    private int age;

    /** Who speaks, over the cloud; null when everybody knows. */
    private TextDisplay name;

    /** How many times its usual size it is, how far the words stand higher than usual and how big the picture is then. */
    private float large = 1;

    private float lift;
    private float shows = 1;

    /** Ticks since it began to close; -1 as long as it is open. */
    private int closing = -1;

    /** @param head what it hangs over */
    Bubble(LowiskoPlugin game, Player viewer, Location head, Species wish) {
        this(game, viewer, head, Version.ZWYKLA.icon(wish, false), slot(FishSize.of(wish.id())));
    }

    /**
     * With any picture instead of a fish, see {@link CalfFriend}.
     *
     * @param model of the item, without the name of the pack
     * @param slot blocks that a slot with it would be wide
     */
    Bubble(LowiskoPlugin game, Player viewer, Location head, String model, float slot) {
        this.viewer = viewer;
        this.pictures = viewer.hasResourcePack();
        this.place = head;
        this.scale = scale(head);
        this.slot = slot;
        this.cloud = text(head);
        this.words = text(head);
        this.fish = head.getWorld().spawn(head, ItemDisplay.class, display -> {
            dress(display);
            display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.GUI);
            ItemStack item = ItemStack.of(Material.COD);
            if (pictures) {
                item.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", model)));
            }
            display.setItemStack(item);
        });
        cloud.text(pictures ? sign(CLOUD, FONT, 0xFFFFFF) : Component.empty());
        size(0.02f, 0);
        List.of(cloud, words, fish).forEach(display -> viewer.showEntity(game, display));
    }

    private TextDisplay text(Location head) {
        return head.getWorld().spawn(head, TextDisplay.class, display -> {
            dress(display);
            display.setLineWidth(1000);
            display.setBackgroundColor(Color.fromARGB(pictures ? 0 : 150, 14, 18, 36));
        });
    }

    private static void dress(Display display) {
        display.setPersistent(false);
        display.setVisibleByDefault(false);
        display.setBillboard(Display.Billboard.CENTER);
        display.setBrightness(new Display.Brightness(15, 15));
        display.setTeleportDuration(GLIDE);
        display.setViewRange(2);
    }

    /** What stands below the fish; three lines at most. */
    void say(List<Line> lines) {
        if (lines.equals(said)) {
            return;
        }
        said = List.copyOf(lines);
        TextComponent.Builder all = Component.text();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) {
                all.appendNewline();
            }
            all.append(line(lines.get(i)));
        }
        words.text(all.build());
    }

    /** Bigger, and with room for two lines of big letters: for a lesson, which has to be read on the screen of a phone too. */
    void roomy(float times) {
        large = times;
        lift = 8 * PIXEL;
        shows = 0.74f;
        scale = scale(place);
    }

    /** Over the cloud stands who speaks: for somebody one meets for the first time. */
    void title(LowiskoPlugin game, String who) {
        name = text(place);
        name.setBackgroundColor(Color.fromARGB(200, 18, 26, 46));
        name.text(Texts.text("<#ffd36b><b> " + who + " "));
        name.setShadowed(true);
        size(0.02f, 0);
        viewer.showEntity(game, name);
    }

    private Component line(Line line) {
        if (!pictures) {
            return Component.text(line.words, TextColor.color(line.colour == INK ? 0xFFFFFF : line.colour));
        }
        Component own = sign(
                WindowArt.line(line.size, line.words),
                FONT + "/" + line.size.name().toLowerCase(Locale.ROOT),
                line.colour);
        return line.clock ? sign(CLOCK, FONT, line.colour).append(own) : own;
    }

    static Component sign(String signs, String font, int colour) {
        return Component.text(signs, TextColor.color(colour))
                .font(Key.key("mchosting", font))
                .shadowColor(ShadowColor.none());
    }

    /** The biggest letters in which some words fit. */
    static WindowArt.Size fits(String words) {
        return WindowArt.width(WindowArt.Size.L, words) <= WIDE
                ? WindowArt.Size.L
                : WindowArt.width(WindowArt.Size.M, words) <= WIDE ? WindowArt.Size.M : WindowArt.Size.S;
    }

    /** In a slot a fish is as wide or as high as there is room (resourcepack/lowisko.py, shown), and here too. */
    private static float slot(FishSize fish) {
        double tilt = Math.toRadians(fish.aside() > fish.up() * 1.6 ? 52 : 14);
        double wide = fish.ahead() * 0.88 + fish.aside() * 0.47;
        double high = fish.up() * Math.cos(tilt) + (fish.ahead() * 0.47 + fish.aside() * 0.88) * Math.sin(tilt);
        double fits = Math.min(15.6 / wide, 13.2 / high);
        return (float) (16 * PIXEL * Math.min(FISH_WIDE / (wide * fits), FISH_HIGH / (high * fits)));
    }

    private float scale(Location head) {
        double away = viewer.getEyeLocation().distance(head);
        return (float) (large * SCALE * Math.clamp(away / USUAL, 0.7, 6));
    }

    /**
     * One tick later.
     *
     * @return false when it is closed and gone
     */
    boolean tick(Location head) {
        if (closing >= 0) {
            if (++closing > CLOSES) {
                remove();
                return false;
            }
            return true;
        }
        age++;
        if (age == 2) {
            size(1.12f, OPENS);
        } else if (age == 2 + OPENS) {
            size(1, GLIDE);
        } else if (age > 2 + OPENS + GLIDE && age % GLIDE == 0) {
            float now = scale(head);
            if (Math.abs(now - scale) > 0.04 * scale) {
                scale = now;
                size(1, GLIDE);
            }
        }
        if (age % 2 == 0 && head.distanceSquared(place) > 1e-5) {
            place = head;
            List.of(cloud, words, fish).forEach(display -> display.teleport(head));
            if (name != null) {
                name.teleport(head);
            }
        }
        return true;
    }

    /** It closes. */
    void close() {
        if (closing < 0) {
            closing = 0;
            size(0.02f, CLOSES);
        }
    }

    boolean closes() {
        return closing >= 0;
    }

    /** All of it so many times its size, after so many ticks. */
    private void size(float times, int ticks) {
        float all = scale * times;
        pose(cloud, all, 0, 0, all, ticks);
        pose(words, all, WORDS + lift, 0.02f, all, ticks);
        pose(fish, all, FISH + lift * 0.45f - slot * shows * LIFT, 0.12f, all * slot * shows, ticks);
        if (name != null) {
            pose(name, all, NAME, 0.04f, all * 1.15f, ticks);
        }
    }

    private static void pose(Display display, float all, float up, float ahead, float size, int ticks) {
        display.setInterpolationDuration(ticks);
        display.setInterpolationDelay(0);
        display.setTransformation(new Transformation(
                new Vector3f(0, (TAIL + up) * all, ahead * all),
                new Quaternionf(),
                display instanceof ItemDisplay ? new Vector3f(size, size, size * FLAT) : new Vector3f(size),
                new Quaternionf()));
    }

    void remove() {
        List.of(cloud, words, fish).forEach(Display::remove);
        if (name != null) {
            name.remove();
        }
    }
}
