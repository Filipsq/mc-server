package pl.mchosting.server.smecz;

/** A point or a velocity in court coordinates (see {@link Court}). */
record Vec3(double x, double y, double z) {

    static final Vec3 ZERO = new Vec3(0, 0, 0);

    Vec3 plus(Vec3 other) {
        return new Vec3(x + other.x, y + other.y, z + other.z);
    }

    Vec3 minus(Vec3 other) {
        return new Vec3(x - other.x, y - other.y, z - other.z);
    }

    Vec3 times(double factor) {
        return new Vec3(x * factor, y * factor, z * factor);
    }

    double length() {
        return Math.sqrt(x * x + y * y + z * z);
    }

    double horizontalLength() {
        return Math.hypot(x, z);
    }

    double distance(Vec3 other) {
        return minus(other).length();
    }

    double horizontalDistance(Vec3 other) {
        return Math.hypot(x - other.x, z - other.z);
    }

    Vec3 withY(double newY) {
        return new Vec3(x, newY, z);
    }
}
