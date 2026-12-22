package pl.mchosting.server.legendy.vfx;

import java.util.Map;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * How a weapon is held at one moment: where the end of its handle is, which way it points and how large it is, seen
 * by the player who holds it (+x right, +y up, -z ahead, in blocks from the eyes). Pure maths; a {@link Swing} leads
 * the weapon from grip to grip.
 *
 * <p>The model of a weapon in hand has the end of its handle on the origin, its head on +y and the side it strikes
 * with on +x.
 */
public record Grip(Vector3fc place, Quaternionfc turn, float size) {
    /** Lays a weapon that stands on its handle down, so that it points straight ahead and strikes downwards. */
    private static final Quaternionfc AHEAD =
            new Quaternionf().setFromNormalized(new Matrix3f(0, -1, 0, 0, 0, -1, 1, 0, 0));

    /**
     * @param yaw degrees the weapon points to the right
     * @param pitch degrees it points up; past 90 it leans back over the shoulder
     * @param roll which side it strikes with: 0 the one below, 90 the one on the left, -90 the one on the right
     */
    public static Grip of(double right, double up, double ahead, double yaw, double pitch, double roll, double size) {
        Quaternionf turn = new Quaternionf()
                .rotateY(-rad(yaw))
                .rotateX(rad(pitch))
                .rotateZ(-rad(roll))
                .mul(AHEAD);
        return new Grip(new Vector3f((float) right, (float) up, (float) -ahead), turn, (float) size);
    }

    /** Reads {@code hand: [right, up, ahead], aim: [yaw, pitch, roll], size: 1}. */
    static Grip parse(Map<String, Object> raw) {
        if (!raw.containsKey("hand") || !raw.containsKey("aim"))
            throw new IllegalArgumentException("a grip needs hand and aim: " + raw);
        double[] hand = Layer.list(raw.get("hand"), 3, 0), aim = Layer.list(raw.get("aim"), 3, 0);
        return of(hand[0], hand[1], hand[2], aim[0], aim[1], aim[2], Layer.number(raw, "size", 1));
    }

    /** The grip {@code t} of the way to the next one, as the client draws it: a straight move and the shortest turn. */
    public Grip toward(Grip next, float t) {
        return new Grip(
                new Vector3f(place).lerp(next.place, t),
                new Quaternionf(turn).slerp(next.turn, t),
                size + (next.size - size) * t);
    }

    /** The same grip after the whole view tipped up by {@code degrees} around the eyes. */
    public Grip tipped(double degrees) {
        Quaternionf by = new Quaternionf().rotateX(rad(degrees));
        return new Grip(by.transform(new Vector3f(place)), new Quaternionf(by).mul(turn), size);
    }

    public Grip moved(double right, double up, double ahead) {
        return new Grip(new Vector3f(place).add((float) right, (float) up, (float) -ahead), turn, size);
    }

    /**
     * The same hand, with the weapon grown and turned so that its head lands on a spot of the ground.
     *
     * @param spot in the frame of the grip
     * @param length from the end of the handle to the middle of the head, at size 1
     * @param girth from the middle of the head to the side it strikes with, at size 1
     */
    public Grip reaching(Vector3fc spot, double length, double girth, double smallest, double largest) {
        Vector3f way = new Vector3f(spot).sub(place);
        double grown = Math.clamp(Math.hypot(way.x, way.z) / length, smallest, largest);
        double pitch = Math.asin(Math.clamp((way.y + girth * grown) / (length * grown), -1, 1));
        return of(
                place.x(),
                place.y(),
                -place.z(),
                Math.toDegrees(Math.atan2(way.x, -way.z)),
                Math.toDegrees(pitch),
                0,
                grown);
    }

    /** The same grip in the other hand, seen in a mirror. The model itself is not mirrored: it shows its other side. */
    public Grip mirrored() {
        return new Grip(mirrored(place), new Quaternionf(turn.x(), -turn.y(), -turn.z(), turn.w()), size);
    }

    static Vector3f mirrored(Vector3fc point) {
        return new Vector3f(-point.x(), point.y(), point.z());
    }

    /** The point {@code up} blocks up the weapon from the end of its handle, at size 1. */
    public Vector3f along(double up) {
        return turn.transform(new Vector3f(0, (float) up * size, 0)).add(place);
    }

    public Matrix4f matrix() {
        return new Matrix4f().translation(place).rotate(turn).scale(size);
    }

    private static float rad(double degrees) {
        return (float) Math.toRadians(degrees);
    }
}
