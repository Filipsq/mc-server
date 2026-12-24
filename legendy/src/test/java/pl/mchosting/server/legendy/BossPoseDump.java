package pl.mchosting.server.legendy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;

/**
 * Not a test: writes where the bones of every boss are in a few moments of his moves, for the pictures of the bosses in
 * the windows (resourcepack/legendy_figures.py). Run it with the test classpath after a change of a boss: {@code
 * BossPoseDump ../resourcepack/legendy_boss_poses.json}, then build the windows again.
 */
final class BossPoseDump {
    /** Moments of a move in ticks: he gathers strength, he is about to strike. */
    private static final int GATHER = 18, HIGH = 34;
    /** The bosses in the order of the regions, named as their models. */
    private static final List<String> KEYS =
            List.of("king", "avar", "skeld", "crab", "mother", "kragor", "kitsune", "geode", "veyra", "nox");

    private BossPoseDump() {}

    private static BossMotion motion(String key, Rig rig) {
        return switch (key) {
            case "avar" -> new AvarMotion(rig, 0, false);
            case "skeld", "veyra" -> new DragonMotion(rig, 0, false);
            case "crab" -> new CrabMotion(rig, 0, false);
            case "mother" -> new SporeMotion(rig, 0, false);
            case "kragor" -> new VolcanoMotion(rig, 0, false);
            case "kitsune" -> new FoxMotion(rig, 0, false);
            case "geode" -> new GeodeMotion(rig, 0, false);
            case "nox" -> new ShadeMotion(rig, 0, false);
            default -> new KingMotion(rig, 0, false);
        };
    }

    private static String pose(String name, Rig rig, Stance stance) {
        Rig.Placed[] placed = rig.solve(stance);
        List<String> bones = new ArrayList<>();
        for (int i = 0; i < placed.length; i++) {
            var p = placed[i];
            bones.add(String.format(
                    Locale.ROOT,
                    "\"%s\":[%.2f,%.2f,%.2f,%.4f,%.4f,%.4f,%.4f]",
                    rig.bones().get(i).name(),
                    p.at().x,
                    p.at().y,
                    p.at().z,
                    p.turn().x,
                    p.turn().y,
                    p.turn().z,
                    p.turn().w));
        }
        return "\"" + name + "\":{" + String.join(",", bones) + "}";
    }

    public static void main(String[] args) throws IOException {
        List<String> bosses = new ArrayList<>();
        for (String key : KEYS) {
            Rig rig = RigBoss.load(key);
            List<String> poses = new ArrayList<>();
            BossMotion still = motion(key, rig);
            for (int tick = 0; tick < 90; tick++) still.tick();
            poses.add(pose("stand", rig, still.tick()));
            for (int move = 0; move < 3; move++) {
                BossMotion fight = motion(key, rig);
                for (int tick = 0; tick < 60; tick++) fight.tick();
                fight.attack(move, 100);
                for (int tick = 0; tick <= HIGH; tick++) {
                    Stance stance = fight.tick();
                    if (tick == GATHER) poses.add(pose("gather" + move, rig, stance));
                    if (tick == HIGH) poses.add(pose("high" + move, rig, stance));
                }
            }
            bosses.add("\"" + key + "\":{" + String.join(",\n", poses) + "}");
        }
        Files.writeString(Path.of(args[0]), "{" + String.join(",\n", bosses) + "}\n");
    }
}
