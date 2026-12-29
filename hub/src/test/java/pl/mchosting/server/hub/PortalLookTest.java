package pl.mchosting.server.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PortalLookTest {

    private static final Path PACK = Path.of("..", "resourcepack", "pack", "assets", "mchosting");

    @Test
    void everyPortalHasItsOwnPictureInThePackAndItsOwnScreen() {
        Set<Integer> screens = new HashSet<>();
        for (PortalLook look : PortalLook.values()) {
            assertTrue(Files.exists(PACK.resolve("items").resolve(look.item() + ".json")), look.item());
            assertTrue(Files.exists(PACK.resolve("textures/item").resolve(look.item() + ".png.mcmeta")), look.item());
            assertTrue(screens.add(look.screen()), look + " has the screen of another game");
            assertTrue(look.title().contains("<gradient:"), look.title());
        }
    }

    @Test
    void theScreenFillsUpAsTheBlocksArrive() {
        List<Long> wanted = Departures.chunks(3, -2, 12);
        assertEquals(81, wanted.size());
        assertEquals(25, Departures.chunks(0, 0, 2).size(), "nobody waits for chunks beyond their view");
        assertEquals(0, Departures.share(wanted, Set.of()));
        assertEquals(1, Departures.share(wanted, new HashSet<>(wanted)));
        assertEquals("<white>▰▰▰▰▰<dark_gray>▰▰▰▰▰", Departures.bar(.5));
        assertEquals("<white>▰▰▰▰▰▰▰▰▰▰<dark_gray>", Departures.bar(1));
    }
}
