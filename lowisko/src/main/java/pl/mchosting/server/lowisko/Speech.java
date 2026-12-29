package pl.mchosting.server.lowisko;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** What somebody says, letter by letter on a dark plate over their head. Only the player it is for sees it. */
final class Speech {

    /** Letters that come in a tick. */
    private static final double PACE = 1.4;

    /** Pixels in a line: two or three short lines are read faster than a long one. */
    private static final int LINE = 150;

    private final Plugin plugin;
    private final Player player;
    private final float size;
    private final float pitch;
    private TextDisplay plate;
    private String words = "";
    private double letters;

    /**
     * @param size how large the letters are, 1 is right from about six blocks away
     * @param pitch of the voice: low for an old man, high for a little animal
     */
    Speech(Plugin plugin, Player player, float size, float pitch) {
        this.plugin = plugin;
        this.player = player;
        this.size = size;
        this.pitch = pitch;
    }

    /** Says something new; {@code at} is the lower edge of the plate, over the head of whoever speaks. */
    void say(Location at, String plain) {
        words = plain;
        letters = 0;
        if (plate == null || plate.isDead()) {
            plate = at.getWorld().spawn(at, TextDisplay.class, display -> {
                display.setPersistent(false);
                display.setVisibleByDefault(false);
                display.setBillboard(Display.Billboard.CENTER);
                display.setBrightness(new Display.Brightness(15, 15));
                display.setBackgroundColor(Color.fromARGB(0xD8, 0x0E, 0x16, 0x2A));
                display.setLineWidth(LINE);
                display.setViewRange(1.5f);
                display.setTeleportDuration(2);
                display.setTransformation(new Transformation(
                        new Vector3f(), new Quaternionf(), new Vector3f(size, size, size), new Quaternionf()));
            });
            player.showEntity(plugin, plate);
        } else {
            plate.teleport(at);
        }
        write();
    }

    /** Goes with whoever speaks. */
    void move(Location at) {
        if (plate != null) {
            plate.teleport(at);
        }
    }

    /** Whether all of it can be read. */
    boolean said() {
        return letters >= words.length();
    }

    void tick() {
        if (plate == null || said()) {
            return;
        }
        int before = (int) letters;
        letters = Math.min(words.length(), letters + PACE);
        write();
        if (before / 4 != (int) letters / 4) {
            player.playSound(plate.getLocation(), Sound.BLOCK_NOTE_BLOCK_XYLOPHONE, SoundCategory.VOICE, 0.35f, pitch);
        }
    }

    /** The letters to come are there already, in the colour of the plate, so that the plate keeps its size. */
    private void write() {
        int now = (int) letters;
        plate.text(Component.text()
                .append(Component.text(words.substring(0, now), NamedTextColor.WHITE))
                .append(Component.text(words.substring(now), TextColor.color(0x0E162A))
                        .shadowColor(ShadowColor.none()))
                .build());
    }

    void hush() {
        if (plate != null) {
            plate.remove();
            plate = null;
        }
        words = "";
    }
}
