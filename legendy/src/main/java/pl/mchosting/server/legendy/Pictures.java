package pl.mchosting.server.legendy;

import net.kyori.adventure.key.Key;

/**
 * A sheet of pictures that are laid over the painted windows, in a font of the resource pack ({@code
 * resourcepack/legendy_gui_sheets.py}): {@code rows} pictures of one size, each of them there for {@code heights}
 * heights of the window. The characters follow one another sheet after sheet, height after height, picture after
 * picture; a picture wider than {@link LegendStyle#PART} has one for each of its parts.
 *
 * @param first the character of the first picture
 * @param left where the first picture lies in the window
 */
record Pictures(Key font, int first, int left, int width, int rows, int heights) {
    /** A sheet by its name. */
    interface Sheet {
        Pictures pictures();
    }

    /** A font, whose sheets get their characters in the order in which they are asked for. */
    static final class Font {
        private final Key key;
        private int next = 0xE000;

        Font(String name) {
            key = Key.key("mchosting", name);
        }

        Pictures sheet(int left, int width, int rows, int heights) {
            var sheet = new Pictures(key, next, left, width, rows, heights);
            next += rows * heights * sheet.parts();
            return sheet;
        }
    }

    /** Characters side by side that make up one picture. */
    int parts() {
        return (width + LegendStyle.PART - 1) / LegendStyle.PART;
    }

    int code(int row, int height) {
        if (row < 0 || row >= rows || height < 0 || height >= heights)
            throw new IllegalArgumentException("No picture " + row + " at height " + height + " in " + this);
        return first + (height * rows + row) * parts();
    }

    /** The characters of one picture; the pen ends {@code width + 1} to the right. */
    String chars(int row, int height) {
        int code = code(row, height);
        StringBuilder chars = new StringBuilder().append((char) code);
        for (int part = 1; part < parts(); part++)
            chars.append(LegendStyle.move(-1)).append((char) (code + part));
        return chars.toString();
    }
}
