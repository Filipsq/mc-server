package pl.mchosting.server.core;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * The player's game puts the pictures of all items into one big picture, whose sides are powers of two: when it is full,
 * it doubles. Many graphics cards take no picture larger than 8192 by 8192: when ours does not fit, the game throws the whole pack
 * away and the player plays without any of our pictures (2 January 2027, the day of the start). So this test lays the
 * pictures out like the game does and fails before the players notice.
 */
final class ItemAtlasTest {
    private static final Path ASSETS = Path.of("..", "resourcepack", "pack", "assets");
    private static final int MOST = 8192;
    /**
     * The empty edge that the game puts around every picture, both sides together: 2 pixels, and 4 with the "Fabulous"
     * graphics, whose anisotropic filter needs a wider one.
     */
    private static final int EDGE = 4;
    /** About as many pictures of 16 by 16 as the game has of its own. */
    private static final int VANILLA = 1600;

    private record Size(int wide, int high) {}

    /** The free places of one strip of the big picture, in the order in which the game tries them. */
    private static final class Strip {
        private final List<Size> free = new ArrayList<>();

        Strip(int wide, int high) {
            free.add(new Size(wide, high));
        }

        boolean add(Size picture) {
            for (int i = 0; i < free.size(); i++) {
                Size place = free.get(i);
                int right = place.wide - picture.wide, below = place.high - picture.high;
                if (right < 0 || below < 0) continue;
                free.remove(i);
                // What is left of the place; the larger rest keeps its whole length.
                boolean tall = below == 0 || Math.max(place.high, right) >= Math.max(place.wide, below);
                Size under = new Size(tall ? picture.wide : place.wide, below);
                Size beside = new Size(right, tall ? place.high : picture.high);
                if (right > 0) free.add(i, beside);
                if (below > 0) free.add(tall || right == 0 ? i : i + 1, under);
                return true;
            }
            return false;
        }
    }

    private static int two(int size) {
        return size <= 1 ? 1 : Integer.highestOneBit(size - 1) << 1;
    }

    /** How large the big picture gets; null when it may not grow as much as it would have to. */
    private static Size layOut(List<Size> pictures) {
        List<Strip> strips = new ArrayList<>();
        int wide = 0, high = 0;
        for (Size picture : pictures) {
            if (strips.stream().anyMatch(strip -> strip.add(picture))) continue;
            int wider = two(wide + picture.wide), higher = two(high + picture.high);
            boolean canWide = wider <= MOST, canHigh = higher <= MOST;
            if (!canWide && !canHigh) return null;
            boolean doublesWidth = canWide && wider != two(wide), doublesHeight = canHigh && higher != two(high);
            Strip strip;
            if (doublesWidth != doublesHeight ? doublesWidth : canWide && two(wide) <= two(high)) {
                if (high == 0) high = higher;
                strip = new Strip(wider - wide, high);
                wide = wider;
            } else {
                strip = new Strip(wide, higher - high);
                high = higher;
            }
            assertTrue(strip.add(picture));
            strips.add(strip);
        }
        return new Size(wide, high);
    }

    /** One frame of a picture. */
    private static Size read(Path file) {
        try (DataInputStream in = new DataInputStream(Files.newInputStream(file))) {
            in.skipNBytes(16);
            int wide = in.readInt(), high = in.readInt();
            Path moving = file.resolveSibling(file.getFileName() + ".mcmeta");
            if (!Files.exists(moving)) return new Size(wide, high);
            JsonObject animation = JsonParser.parseString(Files.readString(moving))
                    .getAsJsonObject()
                    .getAsJsonObject("animation");
            if (animation == null) return new Size(wide, high);
            boolean said = animation.has("width") || animation.has("height");
            int side = Math.min(wide, high);
            return new Size(
                    animation.has("width") ? animation.get("width").getAsInt() : said ? wide : side,
                    animation.has("height") ? animation.get("height").getAsInt() : said ? high : side);
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    @Test
    void thePicturesOfAllItemsFitIntoOneThatDoesNotDouble() throws IOException {
        assumeTrue(Files.isDirectory(ASSETS), "resource pack not found next to the module");
        List<Size> pictures = new ArrayList<>();
        for (int i = 0; i < VANILLA; i++) pictures.add(new Size(16, 16));
        try (Stream<Path> spaces = Files.list(ASSETS)) {
            for (Path items : spaces.map(space -> space.resolve("textures").resolve("item"))
                    .filter(Files::isDirectory)
                    .toList())
                try (Stream<Path> files = Files.walk(items)) {
                    files.filter(file -> file.toString().endsWith(".png"))
                            .map(ItemAtlasTest::read)
                            .forEach(pictures::add);
                }
        }
        pictures.replaceAll(picture -> new Size(picture.wide + EDGE, picture.high + EDGE));
        pictures.sort(
                Comparator.comparingInt(Size::high).thenComparing(Size::wide).reversed());
        long area = pictures.stream()
                .mapToLong(picture -> (long) picture.wide * picture.high)
                .sum();
        assertNotNull(
                layOut(pictures),
                "the pictures of the items do not fit into " + MOST + " by " + MOST + ", they take "
                        + area * 100 / ((long) MOST * MOST)
                        + "% of it: cut empty margins off the new ones or make them smaller");
    }
}
