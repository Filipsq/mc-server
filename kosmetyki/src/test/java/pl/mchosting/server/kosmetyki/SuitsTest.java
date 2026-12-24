package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Random;
import org.bukkit.util.Transformation;
import org.joml.Matrix3f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.api.Outfit;

final class SuitsTest {
    /** A place on the player, x to the right hand and z to the back, as a display on top of them has it. */
    private static Vector3f seen(Vector3f skin) {
        return new Vector3f(-skin.x, skin.y, -skin.z).mul(GearPose.PIXEL).sub(0, Wearers.HEIGHT, 0);
    }

    @Test
    void everyPointOfAModelEndsUpWhereItsPoseSays() {
        Random random = new Random(5);
        for (int i = 0; i < 200; i++) {
            Vector3f at = new Vector3f(random.nextFloat(), random.nextFloat(), random.nextFloat()).mul(20);
            float x = random.nextFloat() * 3, y = random.nextFloat() * 3, z = random.nextFloat() * 3;
            float size = .5f + random.nextFloat();
            // One pixel of the skin is one unit here.
            Vector3f point = new Vector3f(random.nextFloat() - .5f, random.nextFloat() - .5f, random.nextFloat() - .5f);
            Vector3f onBody = new Matrix3f().rotateX(x).rotateY(y).rotateZ(z).transform(new Vector3f(point));
            onBody.mul(size).add(at);

            Transformation drawn =
                    Suits.transformation(new Outfit.Pose(at.x, at.y, at.z, x, y, z, size, 0), false, false);
            // The game turns an item half a circle before anything else.
            Vector3f inGame = new Vector3f(-point.x, point.y, -point.z)
                    .mul(GearPose.PIXEL)
                    .mul(drawn.getScale());
            drawn.getLeftRotation().transform(inGame).add(drawn.getTranslation());
            assertEquals(0, inGame.distance(seen(onBody)), 1e-4);
        }
    }

    @Test
    void aSneakingPlayerLeansWithTheirArmour() {
        Outfit.Pose back = new Outfit.Pose(0, 18, 4, 0, 0, 0, 1, 0);
        var standing = Suits.transformation(back, false, false).getTranslation();
        var sneaking = Suits.transformation(back, true, false).getTranslation();
        float feet = standing.y + Wearers.HEIGHT, low = sneaking.y + Wearers.SNEAKING_HEIGHT;
        assertTrue(low < feet, "lower over the ground");
        assertTrue(sneaking.z < standing.z, "the body goes back below the neck");
    }
}
