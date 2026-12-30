package pl.mchosting.server.lowisko;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.Style;
import org.bukkit.entity.Player;

/**
 * One sentence at the top of the screen that says what to do now, on the plate that the tutorial of the Legends has too
 * (font {@code mchosting:legendy_samouczek}, resourcepack/legendy_tutorial.py: the numbers must match).
 */
final class LessonBar {

    static final Key FONT = Key.key("mchosting", "legendy_samouczek");

    /** Steps on the row of lights. */
    static final int STEPS = 7;

    private static final int LEFT = 0xE001;
    private static final int RIGHT = 0xE002;
    private static final int PIECE = 0xE003;
    private static final int PIECES = 7;
    private static final int END = 9;
    private static final int LABEL = 0xE010;
    private static final int LIGHTS = 0xE020;
    private static final int LABEL_WIDTH = 64;
    private static final int GAP = 4;

    /** The game's own bar is 182 pixels wide; the plate has to cover it. */
    private static final int LEAST = 196;

    private static final int SLOT = 0xE030;
    private static final int SLOT_WIDTH = 24;

    private final Player player;
    private final BossBar bar = BossBar.bossBar(Component.empty(), 0, BossBar.Color.YELLOW, BossBar.Overlay.PROGRESS);
    private String shown = "";

    LessonBar(Player player) {
        this.player = player;
    }

    /** @param step from 1 to {@link #STEPS}, or one more when all is done */
    void say(int step, String words) {
        String now = step + words;
        if (now.equals(shown)) {
            return;
        }
        if (shown.isEmpty()) {
            player.showBossBar(bar);
        }
        shown = now;
        bar.name(player.hasResourcePack() ? painted(step, words) : Component.text(words, NamedTextColor.GOLD));
    }

    void hide() {
        if (!shown.isEmpty()) {
            player.hideBossBar(bar);
            shown = "";
        }
    }

    private static Component painted(int step, String words) {
        return Component.text(plate(Texts.width(words, false), step), NamedTextColor.WHITE)
                .font(FONT)
                .shadowColor(ShadowColor.none())
                .append(Component.text(words, NamedTextColor.WHITE)
                        .font(Style.DEFAULT_FONT)
                        .shadowColor(ShadowColor.shadowColor(0xFF10182C)));
    }

    /** What stands around the sentence, as letters that end where they began: the sentence comes after them. */
    private static String plate(int words, int step) {
        int width = Math.max(LEAST, words + 2 * END + 8);
        width += (width - words) % 2;
        int left = (words - width) / 2;
        StringBuilder line = new StringBuilder(move(left)).append((char) LEFT);
        int rest = width - 2 * END;
        for (int bit = PIECES - 1; bit >= 0; bit--) {
            for (; rest >= 1 << bit; rest -= 1 << bit) {
                line.append(move(-1)).append((char) (PIECE + bit));
            }
        }
        line.append(move(-1)).append((char) RIGHT);
        int second = 2 * LABEL_WIDTH + GAP;
        int from = left + (width - second) / 2;
        return line.append(move(from - (left + width + 1)))
                .append((char) (LABEL + step - 1))
                .append(move(GAP - 1))
                .append((char) (LIGHTS + step - 1))
                .append(move(-(from + second + 1)))
                .toString();
    }

    /** An arrow over a slot of the hotbar (0 to 8) for the line above it. */
    static Component slot(int slot, int now) {
        int x = (slot - 4) * 20 - SLOT_WIDTH / 2;
        return Component.text(move(x) + (char) (SLOT + now / 6 % 2) + move(-(x + SLOT_WIDTH + 1)), NamedTextColor.WHITE)
                .font(FONT)
                .shadowColor(ShadowColor.none());
    }

    /** Moves the pen so many pixels. */
    static String move(int pixels) {
        StringBuilder moves = new StringBuilder();
        int rest = Math.abs(pixels);
        for (int bit = 8; bit >= 0; bit--) {
            for (; rest >= 1 << bit; rest -= 1 << bit) {
                moves.append((char) ((pixels < 0 ? 0xF801 : 0xF811) + bit));
            }
        }
        return moves.toString();
    }
}
