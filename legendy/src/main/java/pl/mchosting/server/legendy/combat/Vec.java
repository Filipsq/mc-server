package pl.mchosting.server.legendy.combat;

/** A point or direction in the world, free of Bukkit so the combat rules can be tested alone. */
public record Vec(double x, double y, double z) {
    public Vec add(Vec o) {
        return new Vec(x + o.x, y + o.y, z + o.z);
    }

    public Vec sub(Vec o) {
        return new Vec(x - o.x, y - o.y, z - o.z);
    }

    public Vec mul(double f) {
        return new Vec(x * f, y * f, z * f);
    }

    public double dot(Vec o) {
        return x * o.x + y * o.y + z * o.z;
    }

    public double length() {
        return Math.sqrt(dot(this));
    }

    public Vec flat() {
        return new Vec(x, 0, z);
    }

    /** Unit vector; a zero vector points along +z. */
    public Vec unit() {
        double l = length();
        return l < 1e-9 ? new Vec(0, 0, 1) : mul(1 / l);
    }

    /** Horizontal direction of a Minecraft yaw in degrees. */
    public static Vec ofYaw(double yaw) {
        double r = Math.toRadians(yaw);
        return new Vec(-Math.sin(r), 0, Math.cos(r));
    }

    /** Turns a horizontal direction around the vertical axis; positive degrees turn right (clockwise from above). */
    public Vec turn(double degrees) {
        double r = Math.toRadians(degrees);
        return new Vec(x * Math.cos(r) - z * Math.sin(r), y, x * Math.sin(r) + z * Math.cos(r));
    }
}
