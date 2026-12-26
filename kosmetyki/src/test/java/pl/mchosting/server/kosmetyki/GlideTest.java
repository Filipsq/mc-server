package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class GlideTest {

    private static Transformation at(float x) {
        return new Transformation(new Vector3f(x, 0, 0), new Quaternionf(), new Vector3f(1), new Quaternionf());
    }

    @Test
    void aDisplayThatIsThereStaysThere() {
        DrawnDisplay drawn = new DrawnDisplay();
        Glide.to(drawn.display(), at(1), 3);
        float last = 0;
        for (int tick = 0; tick < 20; tick++) {
            drawn.tick();
            float x = drawn.frame(0.5f).getTranslation().x;
            assertTrue(x > last || x == 1, "it goes on, it does not jump back: " + last + " " + x);
            last = x;
            Glide.to(drawn.display(), at(1), 3);
        }
        assertEquals(1, last);
        assertEquals(1, drawn.sent(), "one that rests costs nothing");
    }

    @Test
    void aNewPoseIsReachedFromWhereItIsNow() {
        DrawnDisplay drawn = new DrawnDisplay();
        Glide.to(drawn.display(), at(1), 4);
        drawn.tick();
        drawn.tick();
        float before = drawn.frame(1).getTranslation().x;
        assertEquals(0.5f, before, 1e-6);
        Glide.to(drawn.display(), at(0), 2);
        drawn.tick();
        assertEquals(before, drawn.frame(0).getTranslation().x, 1e-6);
        drawn.tick();
        drawn.tick();
        assertEquals(0, drawn.frame(0).getTranslation().x);
    }
}
