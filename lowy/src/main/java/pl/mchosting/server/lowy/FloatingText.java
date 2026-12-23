package pl.mchosting.server.lowy;

import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

/** A short text that pops out of something, floats up and is gone: the coins of a catch, the range of a hit. */
final class FloatingText {

    private static final int GROW_TICKS = 3;

    private FloatingText() {}

    /** For everyone near. It floats up {@code rise} times as high as usual. */
    static void pop(Plugin plugin, Location start, Component text, float scale, double rise) {
        spawn(plugin, start, text, scale, rise, true);
    }

    /** Only for this player. */
    static void pop(Plugin plugin, Player viewer, Location start, Component text, float scale) {
        viewer.showEntity(plugin, spawn(plugin, start, text, scale, 1, false));
    }

    private static TextDisplay spawn(
            Plugin plugin, Location start, Component text, float scale, double rise, boolean everyone) {
        TextDisplay popup = start.getWorld().spawn(start, TextDisplay.class, display -> {
            display.setPersistent(false);
            display.setVisibleByDefault(everyone);
            display.text(text);
            display.setBillboard(Display.Billboard.CENTER);
            display.setShadowed(true);
            display.setSeeThrough(true);
            display.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            display.setTeleportDuration(1);
            display.setTransformation(sized(0.2f));
        });
        plugin.getServer()
                .getScheduler()
                .runTaskLater(
                        plugin,
                        () -> {
                            if (popup.isValid()) {
                                popup.setInterpolationDelay(0);
                                popup.setInterpolationDuration(GROW_TICKS);
                                popup.setTransformation(sized(scale));
                            }
                        },
                        1L);
        int[] age = {0};
        plugin.getServer()
                .getScheduler()
                .runTaskTimer(
                        plugin,
                        task -> {
                            age[0]++;
                            if (!popup.isValid() || age[0] >= ShotFeel.POPUP_TICKS) {
                                task.cancel();
                                popup.remove();
                                return;
                            }
                            popup.teleport(start.clone().add(0, rise * ShotFeel.popupRise(age[0]), 0));
                        },
                        1L,
                        1L);
        return popup;
    }

    private static Transformation sized(float scale) {
        return new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(scale), new AxisAngle4f());
    }
}
