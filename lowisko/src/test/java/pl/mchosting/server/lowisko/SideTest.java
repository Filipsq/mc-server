package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Things are drawn once, for the south, and turned to the other sides: every block of them has to turn, too. */
final class SideTest {

    @Test
    void whatHasADirectionTurnsWithIt() {
        assertEquals(
                "spruce_stairs[facing=east,half=bottom]", Side.turned("spruce_stairs[facing=south,half=bottom]", 1));
        assertEquals("spruce_stairs[facing=north,half=top]", Side.turned("spruce_stairs[facing=south,half=top]", 2));
        assertEquals("ladder[facing=north,waterlogged=true]", Side.turned("ladder[facing=west,waterlogged=true]", 3));
        assertEquals("oak_log[axis=z]", Side.turned("oak_log[axis=x]", 1));
        assertEquals("oak_log[axis=x]", Side.turned("oak_log[axis=x]", 2));
        assertEquals("oak_log[axis=y]", Side.turned("oak_log[axis=y]", 1));
        assertEquals("barrel[facing=up,open=false]", Side.turned("barrel[facing=up,open=false]", 1));
        assertEquals("oak_fence[east=true,north=false]", Side.turned("oak_fence[south=true,east=false]", 1));
        assertEquals("sand", Side.turned("sand", 3));
    }

    @Test
    void fourQuarterTurnsAreNone() {
        Side[] sides = new Side[4];
        for (int turn = 0; turn < 4; turn++) {
            sides[turn] = new Side(new Site(new Plan(), 0, 0), turn);
        }
        // What is far away from who looks out lies in the south, the east, the north and the west.
        assertEquals("0 9", sides[0].x(0, 9) + " " + sides[0].z(0, 9));
        assertEquals("9 0", sides[1].x(0, 9) + " " + sides[1].z(0, 9));
        assertEquals("0 -9", sides[2].x(0, 9) + " " + sides[2].z(0, 9));
        assertEquals("-9 0", sides[3].x(0, 9) + " " + sides[3].z(0, 9));
        String block = "spruce_trapdoor[facing=west,half=top,open=true]";
        String turned = block;
        for (int i = 0; i < 4; i++) {
            turned = Side.turned(turned, 1);
        }
        assertEquals(block, turned);
        assertEquals(Side.turned(Side.turned(block, 1), 2), Side.turned(block, 3));
    }
}
