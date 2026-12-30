package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;
import org.joml.Matrix4f;

/** The picture of a big fish for the album: the flash of a camera, and then a card that only the angler sees. */
final class Photo {

    private static final int FLASH = 9;
    private static final int STAYS = 110;

    /** After this long without the camera the card comes by itself. */
    private static final int LATE = 20 * 25;

    /** Whoever sails on leaves the card behind: after so many blocks it is gone. */
    private static final double FAR = 9;

    private static final float LETTERS = 0.8f;

    /** Blocks from the eyes to the card, and how far its lower edge is under them. */
    static final double AWAY = 3.2;

    private static final double UNDER = 0.35;

    /** The lowest it goes for somebody who looks down. */
    private static final double LOWEST = 1.8;

    /**
     * Blocks from the middle of the screen to its right edge. The board of the game is away then, see {@link Panel.Sight}, and a
     * window that is not wide still has all of it.
     */
    private static final double EDGE = 2.7;

    /** How much of a block one pixel of its letters takes, before they are made smaller. */
    private static final double PIXEL = .025;

    /** Pixels from one line to the next. */
    private static final int LINE = 10;

    /** Stands on the very first card of a player. */
    private static final List<String> EXPLAINS = List.of("Wielkich ryb się", "nie zabiera, dają", "za to trofeum!");

    private final Plugin plugin;
    private final Player player;
    private final Component words;
    private final double aside;
    private final int rows;
    private final boolean first;
    private TextDisplay card;
    private TextDisplay light;
    private int ticks;
    private boolean shown;

    Photo(
            Plugin plugin,
            Player player,
            Giant giant,
            int kilograms,
            boolean first,
            boolean record,
            boolean explains,
            long shells,
            int learned,
            String more) {
        this.plugin = plugin;
        this.player = player;
        this.first = first;
        TextComponent.Builder text = Component.text()
                .append(Component.text("ZDJĘCIE DO ALBUMU", TextColor.color(0x8FE9FF)))
                .appendNewline()
                .append(Component.text(giant.label, TextColor.color(0xFFFFFF), TextDecoration.BOLD))
                .appendNewline()
                .append(Component.text("Waga: ", TextColor.color(0xAEB9C7)))
                .append(Component.text(weight(kilograms), TextColor.color(0xFFFFFF)));
        if (first || record) {
            text.appendNewline()
                    .append(Component.text(
                            first ? "Pierwszy raz!" : "Nowy rekord wagi!",
                            TextColor.color(first ? 0x6BEB6B : 0xFFC93C)));
        }
        text.appendNewline().append(Component.text("+" + Texts.shells(shells), TextColor.color(0xFFC93C)));
        text.appendNewline().append(Component.text("+" + learned + " XP", TextColor.color(0x7BEB80)));
        if (!more.isEmpty()) {
            text.appendNewline().append(Component.text(more, TextColor.color(0x5FE0C8)));
        }
        for (String line : explains ? EXPLAINS : List.<String>of()) {
            text.appendNewline().append(Component.text(line, TextColor.color(0xAEB9C7)));
        }
        this.words = text.build();
        List<String> lines = new ArrayList<>(List.of("ZDJĘCIE DO ALBUMU", "Nowy rekord wagi!", more));
        lines.addAll(explains ? EXPLAINS : List.of());
        int wide = Math.max(
                Texts.width(giant.label, true),
                lines.stream().mapToInt(line -> Texts.width(line, false)).max().orElse(0));
        this.aside = EDGE - wide * PIXEL * LETTERS / 2;
        this.rows = 5 + (first || record ? 1 : 0) + (more.isEmpty() ? 0 : 1) + (explains ? EXPLAINS.size() : 0);
    }

    /**
     * How far under the eyes of somebody the card begins, so that they see its first line.
     *
     * @param pitch how far they look down, in degrees
     * @param rows how many lines there are on it
     */
    static double under(double pitch, int rows) {
        return Math.clamp(tall(rows) - Speech.sight(pitch) * AWAY, UNDER, LOWEST);
    }

    /** Blocks from the lower edge of a card with so many lines to its upper edge. */
    static double tall(int rows) {
        return (rows * LINE + 4) * PIXEL * LETTERS;
    }

    /** "420 kg" or "4,2 t". */
    static String weight(int kilograms) {
        return kilograms < 1000
                ? kilograms + " kg"
                : kilograms < 100_000
                        ? String.format(Locale.ROOT, "%.1f t", kilograms / 1000.0)
                                .replace('.', ',')
                        : Math.round(kilograms / 1000.0) + " t";
    }

    void show() {
        if (shown) {
            return;
        }
        shown = true;
        ticks = 0;
        Location eye = player.getEyeLocation();
        Vector ahead = eye.getDirection();
        // The flash: a white sheet right before the eyes that fades.
        light = board(
                eye.clone().add(ahead.clone().multiply(0.6)),
                Component.text(" "),
                0.6f * 40,
                Color.fromARGB(235, 255, 255, 255));
        light.setInterpolationDuration(FLASH - 1);
        double yaw = Math.toRadians(eye.getYaw());
        Vector right = new Vector(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vector flat = new Vector(-Math.sin(yaw), 0, Math.cos(yaw));
        card = board(
                eye.clone().add(flat.multiply(AWAY)).add(right.multiply(aside)).add(0, -under(eye.getPitch(), rows), 0),
                words,
                LETTERS,
                Color.fromARGB(225, 14, 18, 36));
        Sounds.photo(player, first);
    }

    private TextDisplay board(Location at, Component text, float size, Color ground) {
        at.setYaw(0);
        at.setPitch(0);
        TextDisplay board = at.getWorld().spawn(at, TextDisplay.class, display -> {
            display.setPersistent(false);
            display.setVisibleByDefault(false);
            display.text(text);
            display.setAlignment(TextDisplay.TextAlignment.LEFT);
            display.setBackgroundColor(ground);
            display.setBillboard(Display.Billboard.CENTER);
            // The mast or the winch of the boat may be in the way.
            display.setSeeThrough(true);
            display.setBrightness(new Display.Brightness(15, 15));
            display.setTransformationMatrix(new Matrix4f().scale(size).translate(0, size > 1 ? -0.125f : 0, 0));
        });
        player.showEntity(plugin, board);
        return board;
    }

    /** False when it is over. */
    boolean tick() {
        ticks++;
        if (!shown && ticks > LATE && player.isOnline()) {
            show();
        }
        if (!player.isOnline()
                || shown && ticks > STAYS
                || shown
                        && (player.getWorld() != card.getWorld()
                                || card.getLocation().distance(player.getEyeLocation()) > FAR)) {
            remove();
            return false;
        }
        if (shown && ticks == 2) {
            light.setInterpolationDelay(0);
            light.setBackgroundColor(Color.fromARGB(0, 255, 255, 255));
        }
        if (shown && ticks == FLASH + 2) {
            light.remove();
        }
        return true;
    }

    void remove() {
        if (card != null) {
            card.remove();
        }
        if (light != null) {
            light.remove();
        }
    }
}
