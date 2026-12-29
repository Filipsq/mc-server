package pl.mchosting.server.lowisko;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

/** Lewiatan of the {@link StormLesson}: only one player sees it, and it goes wherever the story wants it. */
final class StormBeast {

    /** It is bigger than the one in the sea: this is how one remembers it. */
    static final double SIZE = 1.9;

    /** Ticks from pose to pose. */
    private static final int BEAT = 2;

    private final Player player;
    private final World world;
    private final GiantRig rig = GiantRig.of(Giant.LEWIATAN);
    private final GiantBody body;
    private final double size;
    private final double length;

    private double x;
    private double y;
    private double z;
    private double heading;
    private double pitch;
    private double roll;
    private double arch;
    private double effort = 1;
    private double swim;
    private int ticks;

    StormBeast(Plugin plugin, Player player, double x, double y, double z, double heading, GiantBody.Look look) {
        this(plugin, player, x, y, z, heading, look, true, SIZE);
    }

    StormBeast(
            Plugin plugin,
            Player player,
            double x,
            double y,
            double z,
            double heading,
            GiantBody.Look look,
            boolean night,
            double size) {
        this.player = player;
        this.world = player.getWorld();
        this.size = size;
        this.length = Giant.LEWIATAN.length * size;
        put(x, y, z, heading, 0);
        body = new GiantBody(plugin, world, Giant.LEWIATAN, pose(), look, night, size);
        body.forAll(false);
        body.show(player, true);
    }

    private GiantRig.Pose pose() {
        return new GiantRig.Pose(x, y, z, heading, pitch, roll, arch, swim, effort);
    }

    /** It is there at once; nobody may be looking. */
    void put(double x, double y, double z, double heading, double pitch) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.heading = heading;
        this.pitch = pitch;
    }

    /** A part of the way to a place in this tick. */
    void go(double x, double y, double z, double part) {
        this.x += (x - this.x) * part;
        this.y += (y - this.y) * part;
        this.z += (z - this.z) * part;
    }

    /** The same for its head: the body follows where it can. */
    void lead(double headX, double middleY, double headZ, double part) {
        double far = rig.nose * size * 0.86 * Math.cos(pitch);
        go(headX - Math.sin(heading) * far, middleY, headZ - Math.cos(heading) * far, part);
    }

    /** A part of the way to another bearing in this tick. */
    void bend(double heading, double pitch, double roll, double arch, double part) {
        this.heading += Math.IEEEremainder(heading - this.heading, Math.PI * 2) * part;
        this.pitch += (pitch - this.pitch) * part;
        this.roll += (roll - this.roll) * part;
        this.arch += (arch - this.arch) * part;
    }

    void effort(double much) {
        effort = much;
    }

    void wears(GiantBody.Look look, boolean night) {
        body.wears(look, night);
    }

    void tick() {
        ticks++;
        swim += 0.55 / Math.sqrt(length) * (0.55 + 0.45 * effort);
        if (ticks % BEAT == 0) {
            body.pose(pose(), BEAT);
        }
    }

    void remove() {
        body.remove();
    }

    double x() {
        return x;
    }

    double y() {
        return y;
    }

    double z() {
        return z;
    }

    double heading() {
        return heading;
    }

    /** The highest fin over its middle. */
    double top() {
        return rig.top * size;
    }

    /** From its middle to the mouth, where the hook sits. */
    Location mouth() {
        // The bend of the body takes the head down with it.
        double up = pitch - arch * 0.75;
        double far = rig.nose * size * 0.86;
        return new Location(world, x, y, z)
                .add(new Vector(
                        Math.sin(heading) * Math.cos(up) * far,
                        Math.sin(up) * far - 0.6,
                        Math.cos(heading) * Math.cos(up) * far));
    }

    // ---------------------------------------------------------------- the water around it

    private Location at(double along, double height) {
        return new Location(world, x + Math.sin(heading) * along, height, z + Math.cos(heading) * along);
    }

    /** White water along its back. */
    void wake() {
        for (double part = -0.35; part < 0.45; part += 0.2) {
            Location at = at(length * part, Vessel.WATER + 0.1);
            player.spawnParticle(Particle.SPLASH, at, 14, 1.6, 0.05, 1.6, 0.1, null, true);
            player.spawnParticle(Particle.CLOUD, at, 1, 1.4, 0.05, 1.4, 0.02, null, true);
        }
    }

    /** Water bursts up where it breaks through. */
    void burst(double along, double power) {
        Location at = at(along, Vessel.WATER + 0.1);
        int much = (int) (60 * power);
        player.spawnParticle(Particle.SPLASH, at, much * 3, 2.2, 0.2, 2.2, 0.3, null, true);
        player.spawnParticle(Particle.CLOUD, at, much / 3, 1.8, 0.3, 1.8, 0.08, null, true);
        player.spawnParticle(
                Particle.DUST_PILLAR,
                at,
                much * 2,
                2.2,
                0.1,
                2.2,
                0.25,
                Material.WHITE_CONCRETE_POWDER.createBlockData(),
                true);
        player.spawnParticle(
                Particle.DUST_PILLAR,
                at,
                much * 2,
                2.8,
                0.1,
                2.8,
                0.2,
                Material.LIGHT_BLUE_CONCRETE_POWDER.createBlockData(),
                true);
    }

    /** Water runs off it while it is in the air. */
    void drips() {
        for (double part = -0.4; part < 0.45; part += 0.2) {
            double along = length * part;
            Location at = at(along * Math.cos(pitch), y + Math.sin(pitch) * along);
            player.spawnParticle(Particle.FALLING_WATER, at, 16, 1.3, 0.8, 1.3, 0, null, true);
            player.spawnParticle(Particle.CLOUD, at, 1, 1.3, 0.8, 1.3, 0.01, null, true);
        }
    }
}
