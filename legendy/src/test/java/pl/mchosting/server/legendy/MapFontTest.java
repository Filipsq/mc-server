package pl.mchosting.server.legendy;

import java.io.IOException;
import org.junit.jupiter.api.Test;

/** The pictures over the map of the dungeons are in the resource pack where {@link MapArt} looks for them. */
final class MapFontTest {
    @Test
    void theFontHoldsTheSheets() throws IOException {
        new DrawnFont("legendy_mapa").holds(MapArt.Sheet.values());
    }
}
