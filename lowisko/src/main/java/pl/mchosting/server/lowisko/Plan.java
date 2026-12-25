package pl.mchosting.server.lowisko;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;

/** The blocks of the map that differ from the plain sea and its floor, and the strokes the builders draw with. */
final class Plan {

    private final Map<Harbour.Spot, String> blocks = new HashMap<>(1 << 17);

    void set(int x, int y, int z, String block) {
        blocks.put(new Harbour.Spot(x, y, z), block);
    }

    /** Sets a block only where nothing was drawn before. */
    void soft(int x, int y, int z, String block) {
        blocks.putIfAbsent(new Harbour.Spot(x, y, z), block);
    }

    void box(int x1, int y1, int z1, int x2, int y2, int z2, String block) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                    set(x, y, z, block);
                }
            }
        }
    }

    /** A column that stands on the ground or the sea floor and ends at {@code top}. */
    void pile(int x, int z, int top, String block) {
        box(x, Harbour.floor(x, z) + 1, z, x, top, z, block);
    }

    /** A round plate, or a ring when {@code inner} is above zero. */
    void round(int middleX, int y, int middleZ, double inner, double outer, String block) {
        int reach = (int) Math.ceil(outer);
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                double away = Math.hypot(dx, dz);
                if (away <= outer && away >= inner) {
                    set(middleX + dx, y, middleZ + dz, block);
                }
            }
        }
    }

    /** A rough lump of stone; it is cut off at {@code low}. */
    void boulder(int middleX, int middleY, int middleZ, double wide, double tall, int low, int seed) {
        int reach = (int) Math.ceil(wide);
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                for (int dy = (int) -Math.ceil(tall); dy <= Math.ceil(tall); dy++) {
                    double away = Math.hypot(Math.hypot(dx, dz) / wide, dy / tall)
                            + Harbour.chance(middleX + dx, middleZ + dz, seed + dy) * 0.3;
                    if (away <= 1 && middleY + dy >= low) {
                        set(middleX + dx, middleY + dy, middleZ + dz, rock(middleX + dx, middleZ + dz, seed + dy));
                    }
                }
            }
        }
    }

    static String rock(int x, int z, int seed) {
        double kind = Harbour.chance(x, z, seed + 90);
        return kind < 0.45 ? "stone" : kind < 0.7 ? "andesite" : kind < 0.88 ? "cobblestone" : "mossy_cobblestone";
    }

    String drawn(int x, int y, int z) {
        return blocks.get(new Harbour.Spot(x, y, z));
    }

    /** What stands at a place: what was drawn there, or the sea and its floor. */
    String at(int x, int y, int z) {
        String block = drawn(x, y, z);
        if (block != null) {
            return block;
        }
        int floor = Harbour.floor(x, z);
        return y > floor ? y > Harbour.SEA ? "air" : "water" : y == floor ? "sand" : "stone";
    }

    void each(BiConsumer<Harbour.Spot, String> visitor) {
        blocks.forEach(visitor);
    }

    Map<Harbour.Spot, String> copy() {
        return new HashMap<>(blocks);
    }

    static String stairs(String kind, String facing, boolean upsideDown, boolean wet) {
        return kind + "_stairs[facing=" + facing + ",half=" + (upsideDown ? "top" : "bottom")
                + ",shape=straight,waterlogged=" + wet + "]";
    }

    static String slab(String kind, boolean upper) {
        return kind + "_slab[type=" + (upper ? "top" : "bottom") + ",waterlogged=false]";
    }

    static String lantern(boolean hanging) {
        return "lantern[hanging=" + hanging + ",waterlogged=false]";
    }

    static String trapdoor(String facing, boolean open, boolean upper) {
        return "spruce_trapdoor[facing=" + facing + ",half=" + (upper ? "top" : "bottom") + ",open=" + open
                + ",powered=false,waterlogged=false]";
    }

    static String ladder(String facing, boolean wet) {
        return "ladder[facing=" + facing + ",waterlogged=" + wet + "]";
    }
}
