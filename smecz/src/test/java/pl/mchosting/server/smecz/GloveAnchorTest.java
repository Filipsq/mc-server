package pl.mchosting.server.smecz;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class GloveAnchorTest {
    @Test
    void mirroredAndRotated() {
        var right = GloveAnchor.offset(0, true, false, false, 6, 0);
        var left = GloveAnchor.offset(0, false, false, false, 6, 0);
        assertEquals(-right.x(), left.x());
        assertEquals(right.x(), GloveAnchor.offset(90, true, false, false, 6, 0).z(), 1e-8);
        var hit = GloveAnchor.offset(0, true, false, false, 3, 0);
        assertTrue(hit.y() > right.y() && hit.z() > right.z());
        assertTrue(GloveAnchor.offset(0, true, true, false, 3, 0).y() < 0.5);
    }
}
