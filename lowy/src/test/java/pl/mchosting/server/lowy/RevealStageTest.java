package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

class RevealStageTest {

    private final Vector camera = new Vector(0, 64, 0);
    private final Vector caught = new Vector(0, 62, 10);

    @Test
    void nobodyWalksBeforeTheCamera() {
        assertTrue(RevealStage.inTheWay(camera, caught, new Vector(.5, 63, 5), 1), "between the two");
        assertTrue(RevealStage.inTheWay(camera, caught, new Vector(1, 64, -1), 1), "right behind the camera");
        assertTrue(RevealStage.inTheWay(camera, caught, new Vector(3, 63, 5), 4), "a big one next to the line");
    }

    @Test
    void othersStayInTheBackground() {
        assertFalse(RevealStage.inTheWay(camera, caught, new Vector(3, 63, 5), 1), "beside the line");
        assertFalse(RevealStage.inTheWay(camera, caught, new Vector(0, 62, 14), 1), "behind the catch");
        assertFalse(RevealStage.inTheWay(camera, caught, new Vector(0, 70, 5), 1), "over it");
    }
}
