package pl.mchosting.server.legendy;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;

/**
 * Text and overlay glyphs written into a painted guild window through the chest title. The pen starts
 * at the left edge of the window (x=0); every piece is placed at an absolute x, so the canvas keeps
 * track of the pen with the advances from {@code legendy_guild_font.txt} (written by {@code
 * resourcepack/legendy_gui_guild_text.py}). Text is plain text, never parsed: player data is safe.
 */
final class GuildCanvas {
    enum Size {
        S(7),
        M(9),
        L(11);

        /** Cell height in GUI pixels. */
        final int height;

        Size(int height) {
            this.height = height;
        }

        /** The smallest top y a font of this size exists for. */
        int minY() {
            return 13 - height;
        }

        int maxY() {
            return this == L ? 60 : 136;
        }
    }

    enum Align {
        LEFT,
        CENTER,
        RIGHT
    }

    private static final Key GUI = Key.key("mchosting", "legendy_gui");
    private static final Map<String, Integer> WIDTHS = load();

    private final List<Component> parts = new ArrayList<>();
    private int pen;

    private static Map<String, Integer> load() {
        Map<String, Integer> out = new HashMap<>();
        var stream = GuildCanvas.class.getClassLoader().getResourceAsStream("legendy_guild_font.txt");
        if (stream == null) return out;
        try (var in = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            for (String line; (line = in.readLine()) != null; ) {
                if (line.startsWith("#")) continue;
                String[] p = line.trim().split(" ");
                if (p.length == 3) out.put(p[0] + Integer.parseInt(p[1]), Integer.parseInt(p[2]));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out;
    }

    /** Advance of one character, or -1 when the font has no glyph for it. */
    static int advance(Size size, int codePoint) {
        return WIDTHS.getOrDefault(size.name().toLowerCase(java.util.Locale.ROOT) + codePoint, -1);
    }

    /** Replaces characters the font lacks with '?'. */
    static String printable(Size size, String text) {
        StringBuilder out = new StringBuilder();
        text.codePoints().forEach(c -> out.appendCodePoint(advance(size, c) < 0 ? '?' : c));
        return out.toString();
    }

    static int width(Size size, String text) {
        int sum = 0;
        for (int c : printable(size, text).codePoints().toArray()) sum += Math.max(0, advance(size, c));
        return sum;
    }

    /** {@code text} shortened with "…" to at most {@code max} pixels. */
    static String fit(Size size, String text, int max) {
        String value = printable(size, text);
        if (width(size, value) <= max) return value;
        int ellipsis = Math.max(0, advance(size, '…'));
        int[] cps = value.codePoints().toArray();
        int used = 0, end = 0;
        while (end < cps.length && used + advance(size, cps[end]) + ellipsis <= max) used += advance(size, cps[end++]);
        return new String(cps, 0, end).stripTrailing() + "…";
    }

    /** Characters of {@code mchosting:legendy_gui} moving the pen to {@code x}. */
    private void moveTo(int x) {
        if (x != pen) parts.add(Component.text(LegendStyle.move(x - pen)).font(GUI));
        pen = x;
    }

    /** The font that draws {@code size} with its cells' top at {@code top}. */
    static Key font(Size size, int top) {
        return Key.key("mchosting", "legendy_guild/" + size.name().toLowerCase(java.util.Locale.ROOT) + top);
    }

    /**
     * Writes {@code text} with its cells' top at {@code y}, aligned at {@code x}, at most {@code max}
     * pixels wide (0: no limit), in colour {@code hex} ("#F1F5FF").
     */
    GuildCanvas text(Size size, int x, int y, String text, String hex, Align align, int max) {
        int top = Math.clamp(y, size.minY(), size.maxY());
        String value = max > 0 ? fit(size, text, max) : printable(size, text);
        int w = width(size, value);
        int start = switch (align) {
            case LEFT -> x;
            case CENTER -> x - w / 2;
            case RIGHT -> x - w;
        };
        moveTo(start);
        parts.add(Component.text(value)
                .font(font(size, top))
                .color(Objects.requireNonNull(TextColor.fromHexString(hex))));
        pen = start + w;
        return this;
    }

    GuildCanvas text(Size size, int x, int y, String text, String hex) {
        return text(size, x, y, text, hex, Align.LEFT, 0);
    }

    /** An overlay glyph of {@code mchosting:legendy_gui} at {@code x}; {@code advance} as the pack measures it. */
    GuildCanvas glyph(int x, char glyph, int advance, String hex) {
        moveTo(x);
        parts.add(Component.text(String.valueOf(glyph))
                .font(GUI)
                .color(Objects.requireNonNull(TextColor.fromHexString(hex))));
        pen = x + advance;
        return this;
    }

    /** A painted overlay of {@code mchosting:legendy_gui}, {@code width} pixels wide, in its own colours. */
    GuildCanvas overlay(int x, char glyph, int width) {
        moveTo(x);
        parts.add(LegendStyle.glyphs(LegendStyle.wide(glyph, width)));
        pen = x + width + 1;
        return this;
    }

    /** The label for {@link LegendStyle#title(org.bukkit.entity.Player, int, Component, int)} with labelX -1. */
    Component build() {
        return Component.empty().children(parts);
    }

    boolean isEmpty() {
        return parts.isEmpty();
    }
}
