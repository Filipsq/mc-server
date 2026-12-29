package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Water that bursts up as high as a house: white and blue cubes that fly up, hang for a moment and fall. The drops of the game are
 * too small and too dark for that at night. Only one player sees it.
 */
final class StormSplash {

    private static final BlockData[] WATER = {
        Material.SNOW_BLOCK.createBlockData(),
        Material.PACKED_ICE.createBlockData(),
        Material.LIGHT_BLUE_STAINED_GLASS.createBlockData(),
        Material.SNOW_BLOCK.createBlockData()
    };

    private static final int UP = 9;
    private static final int DOWN = 13;

    private record Drop(BlockDisplay display, Transformation top, Transformation end, int late) {}

    private final List<Drop> drops = new ArrayList<>();
    private int ticks;

    /**
     * @param wide blocks from the middle to where the cubes come up
     * @param high blocks that the highest one flies
     * @param light how bright it is, 0 to 15
     */
    StormSplash(Plugin plugin, Player player, Location at, double wide, double high, int many, int light) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Location from = at.clone();
        from.setYaw(0);
        from.setPitch(0);
        for (int i = 0; i < many; i++) {
            double angle = random.nextDouble(Math.PI * 2);
            double out = Math.sqrt(random.nextDouble());
            // In the middle they fly highest, at the rim they fly outwards.
            double up = high * (1 - 0.65 * out) * random.nextDouble(0.5, 1);
            double far = wide * out;
            Vector3f way = new Vector3f((float) Math.sin(angle), 0, (float) Math.cos(angle));
            Vector3f start = new Vector3f(way).mul((float) far).add(0, -1.5f, 0);
            Vector3f top = new Vector3f(way).mul((float) (far * 1.5 + 0.6)).add(0, (float) up, 0);
            Vector3f end = new Vector3f(way).mul((float) (far * 2 + 1.4)).add(0, -1.8f, 0);
            float size = (float) (random.nextDouble(0.22, 0.75) * (0.7 + high * 0.03));
            Quaternionf turn = new Quaternionf()
                    .rotateY((float) random.nextDouble(6))
                    .rotateX((float) random.nextDouble(-0.5, 0.5));
            BlockData water = WATER[i % WATER.length];
            BlockDisplay display = at.getWorld().spawn(from, BlockDisplay.class, one -> {
                one.setPersistent(false);
                one.setVisibleByDefault(false);
                one.setBlock(water);
                one.setBrightness(new Display.Brightness(light, 15));
                one.setViewRange(3);
                one.setTransformation(shape(start, size * 0.4f, size * 0.4f, turn));
            });
            player.showEntity(plugin, display);
            drops.add(new Drop(
                    display,
                    shape(top, size, size * 1.7f, turn),
                    shape(end, size * 0.4f, size * 0.4f, turn),
                    random.nextInt(4)));
        }
    }

    private static Transformation shape(Vector3f at, float wide, float tall, Quaternionf turn) {
        Vector3f corner = turn.transform(new Vector3f(-wide / 2, -tall / 2, -wide / 2));
        return new Transformation(
                corner.add(at), new Quaternionf(turn), new Vector3f(wide, tall, wide), new Quaternionf());
    }

    /** One tick; false when all of it has fallen. */
    boolean tick() {
        ticks++;
        for (Drop drop : drops) {
            int now = ticks - drop.late;
            if (now == 2) {
                go(drop.display, UP, drop.top);
            } else if (now == 2 + UP) {
                go(drop.display, DOWN, drop.end);
            }
        }
        if (ticks > UP + DOWN + 6) {
            remove();
            return false;
        }
        return true;
    }

    private static void go(BlockDisplay display, int length, Transformation shape) {
        display.setInterpolationDuration(length);
        display.setInterpolationDelay(0);
        display.setTransformation(shape);
    }

    void remove() {
        drops.forEach(drop -> drop.display.remove());
        drops.clear();
    }
}
