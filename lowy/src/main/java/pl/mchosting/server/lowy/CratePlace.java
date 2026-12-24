package pl.mchosting.server.lowy;

import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** A place with a direction and a scale: things put on it move, turn and grow with it. Never changes. Pure. */
record CratePlace(Vector3fc at, Quaternionfc turn, float size) {

    static CratePlace at(float x, float y, float z) {
        return at(new Vector3f(x, y, z));
    }

    static CratePlace at(Vector3fc at) {
        return new CratePlace(new Vector3f(at), new Quaternionf(), 1);
    }

    /** The place this far away from here, as things here see it. */
    CratePlace moved(float x, float y, float z) {
        return new CratePlace(turn.transform(new Vector3f(x, y, z).mul(size)).add(at), turn, size);
    }

    CratePlace turned(Quaternionfc more) {
        return new CratePlace(at, turn.mul(more, new Quaternionf()), size);
    }

    /** Turned around itself, like a door. */
    CratePlace aside(float degrees) {
        return turned(new Quaternionf().rotationY((float) Math.toRadians(degrees)));
    }

    /** Turned like the hand of a clock, the other way round. */
    CratePlace rolled(float degrees) {
        return turned(new Quaternionf().rotationZ((float) Math.toRadians(degrees)));
    }

    /** Leaning, with the upper edge towards who looks. */
    CratePlace leaning(float degrees) {
        return turned(new Quaternionf().rotationX((float) Math.toRadians(degrees)));
    }

    CratePlace sized(float times) {
        return new CratePlace(at, turn, size * times);
    }

    CratePose pose() {
        return CratePose.of(new Vector3f(at), new Quaternionf(turn), new Vector3f(size));
    }

    /** For a flat picture. */
    CratePose flat() {
        return CratePose.flat(new Vector3f(at), new Quaternionf(turn), new Vector3f(size));
    }
}
