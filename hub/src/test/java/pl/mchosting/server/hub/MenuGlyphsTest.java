package pl.mchosting.server.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class MenuGlyphsTest {

    private static final Path FONT = Path.of("../resourcepack/pack/assets/mchosting/font/menu.json");

    private static List<MenuGlyphs.Tile> games(int count) {
        return IntStream.range(0, count)
                .mapToObj(i -> new MenuGlyphs.Tile(MenuGlyphs.TILE_KEYS.get(i % 6), i * 37, i == 2))
                .toList();
    }

    @Test
    void everyGameCanBeReachedWithTheArrows() {
        for (int count = 1; count <= 20; count++) {
            Set<Integer> seen = new HashSet<>();
            for (int scroll = 0; scroll <= MenuGlyphs.lastScroll(count); scroll++) {
                MenuGlyphs.places(count, scroll).forEach(place -> seen.add(place.game()));
            }
            seen.remove(-1);
            assertEquals(count, seen.size(), count + " games");
        }
    }

    @Test
    void postersCoverEverySlotUnderThemOnce() {
        for (int count = 0; count <= 9; count++) {
            List<MenuGlyphs.Slot> slots = new ArrayList<>();
            MenuGlyphs.places(count, 9).forEach(place -> slots.addAll(place.slots()));
            assertEquals(72, slots.size());
            assertEquals(72, new HashSet<>(slots).size());
            assertFalse(slots.contains(new MenuGlyphs.Slot(true, 8)), "the cross stays free");
            assertFalse(slots.contains(new MenuGlyphs.Slot(true, 53)), "the arrow stays free");
        }
    }

    @Test
    void sixGamesNeedNoArrows() {
        assertEquals(0, MenuGlyphs.lastScroll(6));
        assertEquals(1, MenuGlyphs.lastScroll(7));
        assertEquals(1, MenuGlyphs.clampScroll(5, 9));
    }

    @Test
    void thePackHasEveryCharacter() throws IOException {
        String font = Files.readString(FONT);
        for (int count : new int[] {0, 1, 5, 6, 8, 9, 14}) {
            for (int scroll = 0; scroll <= MenuGlyphs.lastScroll(count); scroll++) {
                for (List<Boolean> online : List.of(List.<Boolean>of(), List.of(true, false))) {
                    String title = MenuGlyphs.title(
                            count % 3,
                            games(count),
                            scroll,
                            1234567890,
                            new MenuGlyphs.Friends(online, count == 5, count % 3));
                    for (char c : title.toCharArray()) {
                        String escaped = String.format("\\u%04x", (int) c);
                        assertTrue(font.contains(String.valueOf(c)) || font.contains(escaped), escaped);
                    }
                }
            }
        }
    }
}
