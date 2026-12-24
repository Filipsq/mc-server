package pl.mchosting.server.legendy;

import com.destroystokyo.paper.ParticleBuilder;
import java.util.List;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.joml.Vector3d;

/**
 * The four champions on the bastions of one lobby: item displays posed by {@link GuardianIdle}, each with its own
 * particles (falling petals, a fire bowl, snow, smoke and embers). The head turns to the nearest player.
 */
final class Guardians {
    /** Ticks between two pose updates: idle motion is slow, the client slides between updates. */
    static final int STEP = 8;

    /** The same during a gesture, which is quicker. */
    static final int QUICK = 4;

    /** How far the parts of a guardian ever get from where it stands, in blocks: to any side, up and down. */
    static final float AROUND = 15, TALL = 32, UNDER = 3;

    /** How far a guardian notices a player, in blocks. */
    static final double NOTICE = 70;

    private static final Particle.DustOptions EMERALD = new Particle.DustOptions(Color.fromRGB(0x2FE0A0), 1.4f);

    private final Skyline sky;
    private final ShowRig[] rigs = new ShowRig[GuardianIdle.Kind.values().length];
    private final GuardianIdle.Gaze[] gazes = new GuardianIdle.Gaze[rigs.length];
    private final long[] last = {-1, -1, -1, -1};

    Guardians(Skyline sky) {
        this.sky = sky;
        for (int i = 0; i < gazes.length; i++) gazes[i] = new GuardianIdle.Gaze();
    }

    /** Called every {@link #QUICK} ticks. */
    void update(Location centre, long tick, List<Player> viewers) {
        int count = Math.min(rigs.length, sky.bastions().size());
        for (int i = 0; i < count; i++) {
            GuardianIdle.Kind kind = GuardianIdle.Kind.values()[i];
            Skyline.Bastion base = sky.bastions().get(i);
            if (rigs[i] != null && !rigs[i].valid()) {
                rigs[i].remove();
                rigs[i] = null;
            }
            boolean quick = GuardianIdle.gesture(kind, tick) < GuardianIdle.GESTURE;
            if (rigs[i] != null && !quick && tick - last[i] < STEP) continue;
            gazes[i].follow(target(kind, base, centre, tick, viewers), last[i] < 0 ? 1000 : tick - last[i]);
            List<ShowPart> pose = GuardianIdle.pose(kind, base, tick, gazes[i].yaw);
            if (rigs[i] == null) {
                rigs[i] = new ShowRig(centre, base.x(), base.y() - UNDER, base.z(), pose, 2.5f, AROUND, UNDER + TALL);
            } else {
                rigs[i].apply(pose, (quick ? QUICK : STEP) + 1);
                Air air = new Air(kind, centre, pose, viewers);
                effects(kind, air, tick);
                if (GuardianIdle.struck(kind, last[i], tick)) blow(kind, air);
            }
            last[i] = tick;
        }
    }

    /** The head turn wanted now: towards the nearest player in front, otherwise a slow look along the wall. */
    private static double target(
            GuardianIdle.Kind kind, Skyline.Bastion base, Location centre, long tick, List<Player> viewers) {
        double best = NOTICE * NOTICE, want = Double.NaN;
        for (Player player : viewers) {
            Location p = player.getLocation();
            double dx = p.getX() - centre.getX() - base.x(), dz = p.getZ() - centre.getZ() - base.z();
            double d = dx * dx + dz * dz;
            if (d >= best) continue;
            double yaw = GuardianIdle.lookAt(base, dx, dz);
            if (Double.isNaN(yaw)) continue;
            best = d;
            want = yaw;
        }
        return Double.isNaN(want) ? GuardianIdle.scan(kind, tick) : want;
    }

    /** Sparks of one kind around a point of a bone. */
    private record Air(GuardianIdle.Kind kind, Location centre, List<ShowPart> pose, List<Player> viewers) {
        ParticleBuilder at(Particle particle, String bone, double x, double y, double z) {
            Vector3d p = GuardianIdle.point(kind, pose, bone, x, y, z);
            return particle.builder()
                    .location(centre.clone().add(p.x, p.y, p.z))
                    .force(true)
                    .receivers(viewers);
        }

        void dust(Particle.DustOptions dust, String bone, double x, double y, double z, int count, double wide) {
            at(Particle.DUST, bone, x, y, z)
                    .count(count)
                    .offset(wide, wide, wide)
                    .data(dust)
                    .spawn();
        }

        void puff(Particle particle, String bone, double x, double y, double z, int count, double wide, double speed) {
            at(particle, bone, x, y, z)
                    .count(count)
                    .offset(wide, wide * .6, wide)
                    .speed(speed)
                    .spawn();
        }
    }

    private static void effects(GuardianIdle.Kind kind, Air air, long tick) {
        boolean slow = tick % 24 < STEP;
        boolean high = GuardianIdle.power(kind, tick) > .3;
        switch (kind) {
            case KOLOS -> {
                if (slow) air.dust(EMERALD, "orbit", 0, 0, 0, 2, 3.5);
                if (slow) air.puff(Particle.CHERRY_LEAVES, "chest", 14, 22, -5, 1, 2, 0);
                if (high) air.dust(EMERALD, "orbit", 0, 0, 0, 6, 5);
            }
            case TROLL -> {
                if (slow) air.puff(Particle.CAMPFIRE_COSY_SMOKE, "blaze", 0, 6, 0, 1, .3, .01);
                air.puff(Particle.FLAME, "blaze", 0, 4, 0, high ? 5 : 1, 1, high ? .06 : .01);
                if (high) air.puff(Particle.CLOUD, "jaw", 0, 1, 8, 2, .5, .06);
            }
            case TYTAN -> {
                air.puff(Particle.SNOWFLAKE, "orb", 0, 0, 0, high ? 10 : 2, high ? 3 : 1.4, .02);
                if (slow) air.puff(Particle.SNOWFLAKE, "orbit", 0, 0, 0, 4, 5, .01);
                if (slow) air.puff(Particle.CLOUD, "weapon", 0, -20, 0, 1, 1.4, 0);
            }
            case MAGMA -> {
                air.puff(Particle.FLAME, "weapon", 0, -13, 0, 2, 1, .02);
                if (high)
                    for (String fire : new String[] {"blaze", "blaze_r", "blaze_l"})
                        air.puff(Particle.FLAME, fire, 0, 6, 0, 5, 1.4, .08);
                if (high) air.puff(Particle.FLAME, "paw_r", 0, -7, 0, 3, .8, .03);
                if (slow) air.puff(Particle.CAMPFIRE_COSY_SMOKE, "chest", 3.4, 21, -9, 1, .3, .02);
                if (slow) air.puff(Particle.CAMPFIRE_COSY_SMOKE, "chest", -3.4, 21, -9, 1, .3, .02);
                if (slow) air.puff(Particle.LAVA, "heart", 0, 0, 2, 1, .5, 0);
            }
        }
    }

    /** The weapon hits the roof of the bastion: a burst where it stands, seen from the whole plaza. */
    private static void blow(GuardianIdle.Kind kind, Air air) {
        switch (kind) {
            case KOLOS -> {
                air.dust(EMERALD, "weapon", 0, -21, 0, 40, 3);
                air.puff(Particle.CLOUD, "weapon", 0, -21, 0, 14, 1.6, .12);
            }
            case TROLL -> air.puff(Particle.CLOUD, "weapon", 0, -20, 0, 30, 2.2, .16);
            case TYTAN -> {
                air.puff(Particle.SNOWFLAKE, "weapon", 0, -18, 0, 50, 3, .2);
                air.puff(Particle.CLOUD, "weapon", 0, -18, 0, 10, 2, .08);
            }
            case MAGMA -> {
                air.puff(Particle.FLAME, "weapon", 0, -20, 0, 40, 2, .14);
                air.puff(Particle.LAVA, "weapon", 0, -18, 0, 10, 1.4, 0);
            }
        }
    }

    void remove() {
        for (int i = 0; i < rigs.length; i++) {
            if (rigs[i] != null) rigs[i].remove();
            rigs[i] = null;
            last[i] = -1;
        }
    }
}
