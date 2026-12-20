package pl.mchosting.server.legendy;

import java.util.List;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.joml.Vector3d;

/**
 * Aurelion, the guardian dragon of the Colosseum, in one lobby: {@link AurelionFlight#PARTS} item displays moved
 * to the poses of {@link AurelionFlight}, plus its light trail, rare magic breath and a roar about once a minute.
 */
final class Aurelion {
    /** Ticks between two pose updates; the client slides the parts between them. */
    static final int STEP = 4;

    private static final Particle.DustOptions TRAIL = new Particle.DustOptions(Color.fromRGB(0x20D6C7), 1.6f);
    private static final Particle.DustOptions SCALES = new Particle.DustOptions(Color.fromRGB(0x2FBF8F), 1.2f);
    private static final Particle.DustTransition BREATH =
            new Particle.DustTransition(Color.fromRGB(0x20D6C7), Color.fromRGB(0xF1F5FF), 2.2f);

    private final AurelionFlight flight;
    private ShowRig rig;
    private long last = -1;

    Aurelion(AurelionFlight flight) {
        this.flight = flight;
    }

    void update(Location centre, long tick, List<Player> viewers) {
        if (rig != null && !rig.valid()) remove();
        List<ShowPart> pose = flight.pose(tick);
        if (rig == null) {
            rig = new ShowRig(centre, 0, 2, 0, pose, 3f);
            last = tick;
            return;
        }
        rig.apply(pose, STEP);
        effects(centre, tick, pose, viewers);
        last = tick;
    }

    private static Location at(Location centre, Vector3d p) {
        return centre.clone().add(p.x, p.y, p.z);
    }

    private void effects(Location centre, long tick, List<ShowPart> pose, List<Player> viewers) {
        ShowPart tip = pose.get(AurelionFlight.FIRST_RING + AurelionFlight.SPINE.length - 1);
        Particle.DUST
                .builder()
                .location(at(centre, tip.position()))
                .count(2)
                .offset(.3, .3, .3)
                .data(TRAIL)
                .force(true)
                .receivers(viewers)
                .spawn();
        Particle.END_ROD
                .builder()
                .location(at(centre, tip.position()))
                .count(1)
                .offset(.2, .2, .2)
                .speed(.01)
                .force(true)
                .receivers(viewers)
                .spawn();
        int ring = AurelionFlight.FIRST_RING + (int) (tick / STEP % AurelionFlight.SPINE.length);
        Particle.DUST
                .builder()
                .location(at(centre, pose.get(ring).position()))
                .count(1)
                .offset(.6, .6, .6)
                .data(SCALES)
                .force(true)
                .receivers(viewers)
                .spawn();
        ShowPart head = pose.get(AurelionFlight.HEAD);
        Vector3d mouth =
                new Vector3d(head.position()).add(AurelionFlight.local(head.rotation(), head.scale(), 0, -3.5f, 24));
        if (AurelionFlight.breathes(tick)) {
            Vector3d way = AurelionFlight.local(head.rotation(), 1, 0, -2, 16).normalize();
            for (int i = 0; i < 3; i++) {
                double d = 1 + i * 2.2;
                Particle.DUST_COLOR_TRANSITION
                        .builder()
                        .location(at(centre, new Vector3d(way).mul(d).add(mouth)))
                        .count(3)
                        .offset(.25 * (i + 1), .25 * (i + 1), .25 * (i + 1))
                        .data(BREATH)
                        .force(true)
                        .receivers(viewers)
                        .spawn();
            }
            // count 0: the offset is the direction the sparks fly
            Particle.END_ROD
                    .builder()
                    .location(at(centre, mouth))
                    .count(0)
                    .offset(way.x, way.y, way.z)
                    .speed(.6)
                    .force(true)
                    .receivers(viewers)
                    .spawn();
        }
        if (AurelionFlight.roars(last, tick)) {
            Location from = at(centre, head.position());
            for (Player player : viewers) {
                // Heard from the dragon's side but never deafening: placed at most 14 blocks from the listener.
                Location ear = player.getLocation();
                Vector3d toward =
                        new Vector3d(from.getX() - ear.getX(), from.getY() - ear.getY(), from.getZ() - ear.getZ());
                double far = toward.length();
                if (far > 14) toward.mul(14 / far);
                player.playSound(
                        ear.clone().add(toward.x, toward.y, toward.z),
                        Sound.ENTITY_ENDER_DRAGON_GROWL,
                        SoundCategory.AMBIENT,
                        .55f,
                        .72f);
            }
        }
    }

    int displays() {
        return rig == null ? 0 : rig.size();
    }

    void remove() {
        if (rig != null) rig.remove();
        rig = null;
    }
}
