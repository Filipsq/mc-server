package pl.mchosting.server.legendy;

import java.util.List;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.joml.Vector3d;

/**
 * The four monumental guardians on the bastions of one lobby: item displays posed by {@link GuardianIdle}, each
 * with its own particles (emerald sparks, cold mist, rising embers). The head turns to the nearest player.
 */
final class Guardians {
    /** Ticks between two pose updates: idle motion is slow, the client slides between updates. */
    static final int STEP = 8;

    /** How far a guardian notices a player, in blocks. */
    static final double NOTICE = 70;

    private static final Particle.DustOptions EMERALD = new Particle.DustOptions(Color.fromRGB(0x2FE0A0), 1.4f);

    private final Skyline sky;
    private final ShowRig[] rigs = new ShowRig[GuardianIdle.Kind.values().length];
    private final GuardianIdle.Gaze[] gazes = new GuardianIdle.Gaze[rigs.length];
    private long last = -1;

    Guardians(Skyline sky) {
        this.sky = sky;
        for (int i = 0; i < gazes.length; i++) gazes[i] = new GuardianIdle.Gaze();
    }

    void update(Location centre, long tick, List<Player> viewers) {
        int count = Math.min(rigs.length, sky.bastions().size());
        for (int i = 0; i < count; i++) {
            GuardianIdle.Kind kind = GuardianIdle.Kind.values()[i];
            Skyline.Bastion base = sky.bastions().get(i);
            if (rigs[i] != null && !rigs[i].valid()) {
                rigs[i].remove();
                rigs[i] = null;
            }
            gazes[i].follow(target(kind, base, centre, tick, viewers), last < 0 ? 1000 : tick - last);
            List<ShowPart> pose = GuardianIdle.pose(kind, base, tick, gazes[i].yaw);
            if (rigs[i] == null) {
                rigs[i] = new ShowRig(centre, base.x(), base.y(), base.z(), pose, 2.5f);
                continue;
            }
            rigs[i].apply(pose, STEP + 1);
            effects(kind, centre, pose, tick, viewers);
        }
        last = tick;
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

    private static Location at(Location centre, Vector3d p, double dx, double dy, double dz) {
        return centre.clone().add(p.x + dx, p.y + dy, p.z + dz);
    }

    private static void effects(
            GuardianIdle.Kind kind, Location centre, List<ShowPart> pose, long tick, List<Player> viewers) {
        ShowPart torso = pose.get(1);
        Vector3d chest =
                new Vector3d(torso.position()).add(AurelionFlight.local(torso.rotation(), torso.scale(), 0, 11, 10));
        switch (kind) {
            case KOLOS ->
                Particle.DUST
                        .builder()
                        .location(at(centre, chest, 0, 0, 0))
                        .count(3)
                        .offset(1.6, 2.2, 1.6)
                        .data(EMERALD)
                        .force(true)
                        .receivers(viewers)
                        .spawn();
            case TROLL -> {
                if (tick % 120 < STEP) {
                    ShowPart head = pose.get(2);
                    Vector3d mouth = new Vector3d(head.position())
                            .add(AurelionFlight.local(head.rotation(), head.scale(), 0, -3, 14));
                    Particle.CLOUD
                            .builder()
                            .location(at(centre, mouth, 0, 0, 0))
                            .count(2)
                            .offset(.4, .2, .4)
                            .speed(.02)
                            .force(true)
                            .receivers(viewers)
                            .spawn();
                }
            }
            case TYTAN -> {
                Particle.SNOWFLAKE
                        .builder()
                        .location(at(centre, chest, 0, 3, 0))
                        .count(4)
                        .offset(4, 3, 3)
                        .speed(.01)
                        .force(true)
                        .receivers(viewers)
                        .spawn();
                ShowPart hammer = pose.get(pose.size() - 1);
                Vector3d ground = new Vector3d(hammer.position())
                        .add(AurelionFlight.local(hammer.rotation(), hammer.scale(), 0, -8, 0));
                Particle.CLOUD
                        .builder()
                        .location(at(centre, ground, 0, 0, 0))
                        .count(1)
                        .offset(1.4, .3, 1.4)
                        .speed(0)
                        .force(true)
                        .receivers(viewers)
                        .spawn();
            }
            case MAGMA -> {
                ShowPart sword = pose.get(pose.size() - 1);
                Vector3d blade = new Vector3d(sword.position())
                        .add(AurelionFlight.local(sword.rotation(), sword.scale(), 0, -5, 0));
                Particle.FLAME
                        .builder()
                        .location(at(centre, blade, 0, 0, 0))
                        .count(4)
                        .offset(.4, 2.4, .4)
                        .speed(.02)
                        .force(true)
                        .receivers(viewers)
                        .spawn();
                Particle.LAVA
                        .builder()
                        .location(at(centre, chest, 0, 0, 0))
                        .count(1)
                        .offset(2, 2, 1)
                        .force(true)
                        .receivers(viewers)
                        .spawn();
            }
        }
    }

    int displays() {
        int n = 0;
        for (ShowRig rig : rigs) if (rig != null) n += rig.size();
        return n;
    }

    void remove() {
        for (int i = 0; i < rigs.length; i++) {
            if (rigs[i] != null) rigs[i].remove();
            rigs[i] = null;
        }
        last = -1;
    }
}
