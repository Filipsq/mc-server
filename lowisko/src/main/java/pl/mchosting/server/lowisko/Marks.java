package pl.mchosting.server.lowisko;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.joml.Matrix4f;

/** A column of light over something that somebody looks for. */
final class Marks {

    private static final float WIDE = 0.9f;

    private static final float HIGH = 60;

    private Marks() {}

    /** One that nobody sees until it is shown to them. */
    static BlockDisplay column(Location at, Material glass) {
        return at.getWorld().spawn(at, BlockDisplay.class, thing -> {
            thing.setPersistent(false);
            thing.setVisibleByDefault(false);
            thing.setBrightness(new Display.Brightness(15, 15));
            thing.setViewRange(4);
            thing.setBlock(glass.createBlockData());
            thing.setTransformationMatrix(
                    new Matrix4f().translate(-WIDE / 2, 0, -WIDE / 2).scale(WIDE, HIGH, WIDE));
        });
    }
}
