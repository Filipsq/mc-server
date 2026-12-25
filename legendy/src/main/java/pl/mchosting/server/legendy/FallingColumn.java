package pl.mchosting.server.legendy;

import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A column in a {@link Lair} that can be brought down. As long as it stands it is made of real blocks, because shots have
 * to stop at it; then a model of them falls over the edge of its stump.
 */
final class FallingColumn {
    /** What a column is made of. */
    interface Blocks {
        /**
         * @param dx how far from its middle, like {@code dz}
         * @param h how high, 1 for the block that stands on the floor
         * @return null where nothing belongs to it, not even the air round it
         */
        String at(int dx, int h, int dz, boolean stands);
    }

    /**
     * How a kind of column falls.
     *
     * @param size how large the model is drawn
     * @param edge how far from the middle the edge is over which it falls
     * @param middle how high over the stump the middle of the model is
     * @param stump how high what stays of it is
     * @param ticks how long it falls
     */
    record Way(float size, double edge, double middle, int stump, int ticks) {}

    /** How far its blocks reach round the middle. */
    private static final int WIDE = 2;

    private final LooseProps props;
    private final Way how;
    private final String model;
    private final Blocks blocks;
    private final int high;
    private final double x, z, wayX, wayZ;

    private ItemDisplay body;
    /** How far it falls. */
    private double over;

    /**
     * @param model the model of all that is over its stump
     * @param high how many blocks high it is
     * @param wayX which way it falls
     */
    FallingColumn(
            LooseProps props,
            Way how,
            String model,
            Blocks blocks,
            int high,
            double x,
            double z,
            double wayX,
            double wayZ) {
        this.props = props;
        this.how = how;
        this.model = model;
        this.blocks = blocks;
        this.high = high;
        this.x = x;
        this.z = z;
        this.wayX = wayX;
        this.wayZ = wayZ;
        // A server that stopped in the middle of a fight has left it the way it was then.
        build(true);
    }

    /** Puts its blocks there, or only those of its stump. */
    void build(boolean stands) {
        Block foot = props.at(x, 0, z).getBlock();
        for (int dx = -WIDE; dx <= WIDE; dx++)
            for (int dz = -WIDE; dz <= WIDE; dz++)
                for (int h = 1; h <= high; h++) {
                    String name = blocks.at(dx, h, dz, stands);
                    if (name == null) continue;
                    Block block = foot.getRelative(dx, h - 1, dz);
                    BlockData data = Islands.state(name);
                    if (!block.getBlockData().equals(data)) block.setBlockData(data, false);
                }
    }

    /** Where the edge is over which it falls. */
    double edgeX() {
        return x + how.edge * wayX;
    }

    double edgeZ() {
        return z + how.edge * wayZ;
    }

    /** It is cut off its stump. */
    void falls(double over) {
        this.over = over;
        body = props.model(model, leans(0));
        build(false);
    }

    /**
     * Moves it on.
     *
     * @param t ticks since it was cut
     * @return whether it has just come down; nothing is left of it then
     */
    boolean step(int t) {
        if (body == null) return false;
        if (t % 2 == 1) DuelProps.glide(body, leans(Math.min(how.ticks, t + 2)), 2);
        if (t < how.ticks + 2) return false;
        remove();
        return true;
    }

    private Quaternionf turn(int t) {
        double k = Math.pow(t / (double) how.ticks, 2.3);
        return new Quaternionf().rotateAxis((float) (over * k), (float) wayZ, 0, (float) -wayX);
    }

    /** How it lies there. */
    Quaternionf lies() {
        return turn(how.ticks);
    }

    /** Where a spot of the line through its middle is that was so high over the stump. */
    Vector3f lies(double high) {
        return spot(lies(), high);
    }

    private Vector3f spot(Quaternionf turn, double high) {
        return turn.transform(new Vector3f((float) (-how.edge * wayX), (float) high, (float) (-how.edge * wayZ)))
                .add((float) edgeX(), how.stump, (float) edgeZ());
    }

    private Transformation leans(int t) {
        Quaternionf turn = turn(t);
        return LooseProps.held(spot(turn, how.middle), turn, how.size);
    }

    void remove() {
        if (body != null) body.remove();
        body = null;
    }
}
