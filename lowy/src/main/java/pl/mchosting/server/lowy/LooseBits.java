package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/** Small pieces of a look in the air: blown off somewhere, they slow down, sink, rock from side to side and shrink. */
final class LooseBits {

    /** Each one is a model that the clients move every tick. */
    private static final int MOST = 18;

    private static final int LIFE = 22;
    private static final int SHRINKS = 14;

    private record Bit(int index, int born, Vector3d at, Vector3d push) {}

    private final ExtraLook look;
    private final List<Bit> bits = new ArrayList<>();
    private int clock;
    private int thrown;

    LooseBits(ExtraLook look) {
        this.look = look;
    }

    /** One more piece flies off from a place, {@code push} blocks in its first tick. */
    void add(Vector3dc at, Vector3dc push) {
        if (bits.size() < MOST) {
            bits.add(new Bit(thrown++, clock, new Vector3d(at), new Vector3d(push)));
        }
    }

    /** Pieces that fly off to all sides across {@code ahead}. */
    void ring(Vector3dc at, Vector3dc ahead, int count, double out, double speed, double forth) {
        Vector3d right = ShotKit.right(ahead);
        Vector3d up = new Vector3d(right).cross(ahead);
        for (int i = 0; i < count; i++) {
            double angle = (i + .6 * ShotKit.noise(thrown + i, 9)) * 2 * Math.PI / count;
            Vector3d way = new Vector3d(right).mul(Math.cos(angle)).fma(Math.sin(angle), up);
            double far = forth * (.5 + ShotKit.noise(thrown + i, 11));
            add(new Vector3d(at).fma(out, way), way.mul(speed).fma(far, ahead));
        }
    }

    /** Draws all of them and lets a tick pass. */
    void draw(ShotStage stage) {
        bits.removeIf(bit -> clock - bit.born >= LIFE);
        for (Bit bit : bits) {
            int age = clock - bit.born;
            // The air stops them: they get no farther than seven times their first tick.
            double way = (1 - Math.pow(.86, age)) / .14;
            Vector3d spot = new Vector3d(bit.at)
                    .fma(way, bit.push)
                    .add(
                            Math.sin(age * .3 + bit.index) * .16,
                            -.0035 * age * age,
                            Math.cos(age * .27 + bit.index * 2) * .16);
            double size = (.34 + .16 * ShotKit.noise(bit.index, 3)) * (1 - ShotKit.between(age, SHRINKS, LIFE));
            look.bit(stage, "luzny" + bit.index, spot, ShotFx.tumbling(bit.index, age * .8), size + .01);
        }
        clock++;
    }
}
