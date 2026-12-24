package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import pl.mchosting.server.legendy.Letters.Size;

/**
 * Text and pictures that are written into a painted window through the chest title. The pen starts at the left edge of
 * the window (x = 0) and every piece is placed at an absolute x. Text is plain text, never parsed: player data is safe.
 */
final class GuildCanvas {
    enum Align {
        LEFT,
        CENTER,
        RIGHT
    }

    private static final Key GUI = Key.key("mchosting", "legendy_gui");

    private final List<Component> parts = new ArrayList<>();
    private int pen;

    // Where the upper edge of the letters is in a row of slots.

    /** The only line of row {@code row}. */
    static int only(Size size, int row) {
        return 17 + 18 * row + (size == Size.S ? 6 : 5);
    }

    /** The upper one of two lines. */
    static int upper(Size size, int row) {
        return 17 + 18 * row + (size == Size.S ? 3 : 2);
    }

    /** The lower one of two lines, in small letters. */
    static int lower(int row) {
        return 17 + 18 * row + 10;
    }

    /** The line in the bar at the top of the window. */
    static int title(Size size) {
        return switch (size) {
            case S -> 7;
            case M -> 6;
            case L -> 5;
        };
    }

    /** Characters of {@code mchosting:legendy_gui} moving the pen to {@code x}. */
    private void moveTo(int x) {
        if (x != pen) parts.add(Component.text(LegendStyle.move(x - pen)).font(GUI));
        pen = x;
    }

    /**
     * Writes {@code text} with the upper edge of its letters at {@code y}, aligned at {@code x}, at most {@code max}
     * pixels wide (0: no limit), in colour {@code hex} ("#F1F5FF").
     */
    GuildCanvas text(Size size, int x, int y, String text, String hex, Align align, int max) {
        String value = max > 0 ? Letters.fit(size, text, max) : text;
        int width = Letters.width(size, value);
        moveTo(
                switch (align) {
                    case LEFT -> x;
                    case CENTER -> x - width / 2;
                    case RIGHT -> x - width;
                });
        Key font = Letters.font(size, y);
        TextColor color = Objects.requireNonNull(TextColor.fromHexString(hex));
        for (Letters.Run run : Letters.runs(size, value))
            parts.add(Component.text(run.chars(), run.sign() ? NamedTextColor.WHITE : color)
                    .font(font));
        pen += width;
        return this;
    }

    GuildCanvas text(Size size, int x, int y, String text, String hex) {
        return text(size, x, y, text, hex, Align.LEFT, 0);
    }

    /** A painted overlay of {@code mchosting:legendy_gui}, {@code width} pixels wide, in its own colours. */
    GuildCanvas overlay(int x, char glyph, int width) {
        moveTo(x);
        parts.add(LegendStyle.glyphs(LegendStyle.wide(glyph, width)));
        pen = x + width + 1;
        return this;
    }

    /** A picture of a sheet at its own place in the window. */
    GuildCanvas draw(Pictures.Sheet sheet, int row) {
        return draw(sheet, row, 0, 0);
    }

    /** A picture of a sheet at another height, {@code right} pixels further to the right. */
    GuildCanvas draw(Pictures.Sheet sheet, int row, int height, int right) {
        return draw(sheet, row, height, right, NamedTextColor.WHITE);
    }

    /** Like {@link #draw(Pictures.Sheet, int, int, int)}, a white picture drawn in {@code color}. */
    GuildCanvas draw(Pictures.Sheet sheet, int row, int height, int right, TextColor color) {
        Pictures all = sheet.pictures();
        moveTo(all.left() + right);
        parts.add(Component.text(all.chars(row, height), color).font(all.font()));
        pen += all.width() + 1;
        return this;
    }

    /** The label for {@link LegendStyle#title(org.bukkit.entity.Player, int, Component, int)} with labelX -1. */
    Component build() {
        return Component.empty().children(parts);
    }
}
