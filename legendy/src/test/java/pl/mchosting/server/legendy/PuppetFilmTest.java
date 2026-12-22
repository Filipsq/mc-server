package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.Breed.Act;
import pl.mchosting.server.legendy.Puppet.Pose;
import pl.mchosting.server.legendy.Puppet.State;
import pl.mchosting.server.legendy.rig.Limb;
import pl.mchosting.server.legendy.rig.Skeleton;

/**
 * Plays every family through all of its animations, the way {@link Pack.Unit} does, and checks the result. It also
 * writes the displays' transformations to {@code build/puppet-film.json}, which {@code
 * resourcepack/legendy_foes_preview.py film} turns into filmstrips, so the pictures show what the game sends.
 */
final class PuppetFilmTest {
    /** One model of every family, and of every attack of the default creatures. */
    static final int[] CAST = {
        0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 18, 19, 20, 21, 23, 25, 27, 28, 29, 30, 32, 33, 34, 35,
        38, 39, 40, 42, 44, 45, 47, 48, 49, 50, 52, 53, 55, 58, 59, 60, 62, 65, 67, 68, 70, 71, 72, 73, 75, 78, 80, 81,
        82, 84, 85, 87, 88, 90, 92, 93, 94, 95, 98, 99
    };

    private record Frame(String note, boolean hit, int blend, Matrix4f[] parts) {}

    private record Clip(int id, String name, List<Frame> frames) {}

    private static float size(int id) {
        int role = id % 10;
        return role == 0 || role == 5 ? 2.1f : 1.6f;
    }

    private static Frame frame(Puppet puppet, Pose pose, Skeleton skeleton, float size, boolean hit, int blend) {
        Matrix4f whole = Posture.whole(pose, size, .5f);
        Matrix4f[] parts = new Matrix4f[Limb.values().length];
        for (Limb limb : Limb.values())
            if (skeleton.has(limb))
                parts[limb.ordinal()] =
                        limb == Limb.BODY ? whole : Posture.limb(whole, skeleton, limb, puppet.limbs(), puppet.bends());
        return new Frame(puppet.state().name().toLowerCase(Locale.ROOT), hit, blend, parts);
    }

    private static List<Clip> film(int id) {
        Skeleton skeleton = Pack.rig(id);
        float size = size(id);
        List<Clip> clips = new ArrayList<>();
        int region = id / 10, role = id % 10;
        // Idle, walk and run.
        for (String name : new String[] {"idle", "walk", "run"}) {
            Puppet puppet = new Puppet(region, role, 3);
            puppet.step(10, 0, 0, size, false);
            puppet.step(11, 0, 0, size, false);
            double moved = name.equals("idle") ? 0 : name.equals("walk") ? .57 : 1.2;
            List<Frame> frames = new ArrayList<>();
            for (int now = 12; now < 20; now++) {
                Pose pose = puppet.step(now, moved, moved, size, false);
                frames.add(frame(puppet, pose, skeleton, size, false, puppet.blend()));
            }
            clips.add(new Clip(id, name, frames));
        }
        // Spotting the party.
        Puppet alert = new Puppet(region, role, 3);
        alert.step(10, 0, 0, size, false);
        alert.step(11, 0, 0, size, false);
        alert.alert(12);
        List<Frame> spotted = new ArrayList<>();
        for (int now = 12; now < 15; now++)
            spotted.add(frame(alert, alert.step(now, 0, 0, size, false), skeleton, size, false, alert.blend()));
        clips.add(new Clip(id, "alert", spotted));
        // An attack: five frames of windup, the blow (when the damage is dealt) and the recovery.
        Puppet fighter = new Puppet(region, role, 3);
        fighter.step(10, 0, 0, size, false);
        fighter.step(11, 0, 0, size, false);
        fighter.windup(12, 17);
        List<Frame> attack = new ArrayList<>();
        for (int now = 12; now < 21; now++) {
            if (now == 17) fighter.strike(now, 1.2f / size);
            Pose pose = fighter.step(now, 0, 0, size, false);
            attack.add(frame(fighter, pose, skeleton, size, now == 17, fighter.blend()));
        }
        clips.add(new Clip(id, "attack", attack));
        // A hit, a stun, something special and the death.
        Puppet victim = new Puppet(region, role, 3);
        victim.step(10, 0, 0, size, false);
        victim.step(11, 0, 0, size, false);
        List<Frame> hurt = new ArrayList<>();
        hurt.add(frame(victim, victim.step(12, 0, 0, size, false), skeleton, size, false, Puppet.FRAME));
        hurt.add(frame(victim, victim.hurt(), skeleton, size, false, 2));
        hurt.add(frame(victim, victim.step(13, 0, 0, size, false), skeleton, size, false, Puppet.FRAME));
        for (int now = 14; now < 17; now++)
            hurt.add(frame(victim, victim.step(now, 0, 0, size, true), skeleton, size, false, Puppet.FRAME));
        clips.add(new Clip(id, "hit+stun", hurt));
        Puppet special = new Puppet(region, role, 3);
        special.step(10, 0, 0, size, false);
        special.step(11, 0, 0, size, false);
        special.act(role == 2 ? Act.HEAL : Act.LEAP, 12);
        List<Frame> act = new ArrayList<>();
        for (int now = 12; now < 15; now++)
            act.add(frame(special, special.step(now, 0, 0, size, false), skeleton, size, false, special.blend()));
        clips.add(new Clip(id, role == 2 ? "heal" : "leap", act));
        Puppet dying = new Puppet(region, role, 3);
        dying.step(10, 0, 0, size, false);
        dying.step(11, 0, 0, size, false);
        List<Frame> death = new ArrayList<>();
        death.add(frame(dying, dying.die(), skeleton, size, false, 3));
        for (int now = 12; now < 11 + Puppet.DEATH_FRAMES; now++)
            death.add(frame(dying, dying.step(now, 0, 0, size, false), skeleton, size, false, Puppet.FRAME));
        clips.add(new Clip(id, "death", death));
        return clips;
    }

    @Test
    void theBlowSnapsInTheFrameOfTheDamageAndEverythingStaysOnTheFloor() throws IOException {
        StringBuilder json = new StringBuilder("{\"clips\":[");
        boolean first = true;
        for (int id : CAST) {
            Skeleton skeleton = Pack.rig(id);
            for (Clip clip : film(id)) {
                for (Frame frame : clip.frames) {
                    if (frame.hit) assertEquals(Puppet.SNAP, frame.blend, "the blow of " + id + " snaps in");
                    for (Matrix4f m : frame.parts) if (m != null) assertTrue(m.isFinite(), clip.name + " of " + id);
                    // The feet stay near the floor while standing and walking (floaters drift above it).
                    if (clip.name.equals("walk") && skeleton.has(Limb.LEG_R)) {
                        Vector3f foot = frame.parts[Limb.LEG_R.ordinal()].transformPosition(
                                -skeleton.joint(Limb.LEG_R)[0], -.5f, 0, new Vector3f());
                        float hover = Breed.of(id).gait.hover() * size(id);
                        assertTrue(foot.y > -.35 + hover && foot.y < .6 + hover, "foot of " + id + " at " + foot.y);
                    }
                }
                json.append(first ? "" : ",").append(write(clip));
                first = false;
            }
        }
        json.append("]}");
        Path out = Path.of("build", "puppet-film.json");
        Files.createDirectories(out.getParent());
        Files.writeString(out, json, StandardCharsets.UTF_8);
    }

    @Test
    void everyFamilyMovesItsLimbsWhenItAttacks() {
        for (int id : CAST) {
            if (id % 10 == 6) continue;
            Puppet puppet = new Puppet(id / 10, id % 10, 3);
            puppet.step(10, 0, 0, 1.6, false);
            puppet.step(11, 0, 0, 1.6, false);
            puppet.windup(12, 14);
            puppet.step(13, 0, 0, 1.6, false);
            Puppet.Limbs wound = puppet.limbs();
            puppet.strike(14, .5f);
            puppet.step(14, 0, 0, 1.6, false);
            assertEquals(State.ATTACK, puppet.state());
            assertNotEquals(wound, puppet.limbs(), "model " + id);
        }
    }

    private static String write(Clip clip) {
        StringBuilder out = new StringBuilder();
        out.append("{\"id\":")
                .append(clip.id)
                .append(",\"name\":\"")
                .append(clip.name)
                .append("\",\"frames\":[");
        for (int i = 0; i < clip.frames.size(); i++) {
            Frame frame = clip.frames.get(i);
            out.append(i == 0 ? "" : ",")
                    .append("{\"note\":\"")
                    .append(frame.note)
                    .append("\",\"hit\":");
            out.append(frame.hit).append(",\"parts\":{");
            boolean first = true;
            for (Limb limb : Limb.values()) {
                Matrix4f m = frame.parts[limb.ordinal()];
                if (m == null) continue;
                out.append(first ? "" : ",").append('"').append(limb.key()).append("\":[");
                for (int r = 0; r < 4; r++)
                    for (int c = 0; c < 4; c++)
                        out.append(r + c == 0 ? "" : ",")
                                .append(String.format(Locale.ROOT, "%.5f", m.getRowColumn(r, c)));
                out.append(']');
                first = false;
            }
            out.append("}}");
        }
        return out.append("]}").toString();
    }
}
