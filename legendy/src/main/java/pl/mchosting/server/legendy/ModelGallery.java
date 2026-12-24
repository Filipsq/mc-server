package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.text;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;
import org.joml.Matrix4f;

final class ModelGallery {
    static final String PERMISSION = "mchosting.legendy.galeria";
    private static final String WORLD_NAME = "legendy_galeria_admin";
    private static final int FOES = 1000, BOSSES = 1150;
    private static final int MAX_Z = BOSSES + 9 * 13 + 12;
    private final Map<Integer, List<Runnable>> rows = new HashMap<>();
    private World world;

    boolean contains(World candidate) {
        return candidate != null && WORLD_NAME.equals(candidate.getName());
    }

    int visit(Player player, int z) {
        if (world == null) {
            world = new WorldCreator(WORLD_NAME).generator(new Floor()).createWorld();
            if (world == null) {
                player.sendMessage(text("<red>Nie udało się załadować galerii modeli."));
                return 0;
            }
            world.setTime(6000);
        }
        if (!player.teleport(new Location(world, .5, 65, z - 1.5, 0, 0))) return 0;
        update();
        player.sendMessage(text("<gold>Galeria modeli <gray>• <white>/legendy galeria 1–" + Roster.NAMES.length
                + " <gray>• <white>wrogowie <gray>• <white>bossowie <gray>• <white>/legendy galeria powrot"));
        return 1;
    }

    int visitEnemies(Player player) {
        return visit(player, FOES);
    }

    int visitBosses(Player player) {
        return visit(player, BOSSES);
    }

    static int companionRow(int number) {
        return (number - 1) * 5;
    }

    void update() {
        if (world == null) return;
        var viewers = world.getPlayers().stream()
                .filter(p -> p.hasPermission(PERMISSION))
                .map(p -> p.getLocation().getBlockZ())
                .toList();
        rows.entrySet().removeIf(entry -> {
            if (near(viewers, entry.getKey())) return false;
            entry.getValue().forEach(Runnable::run);
            return true;
        });
        if (viewers.isEmpty()) return;
        for (int i = 0; i < Roster.NAMES.length; i++) {
            int id = i, z = companionRow(i + 1);
            if (near(viewers, z)) rows.computeIfAbsent(z, ignored -> companions(id, z));
        }
        for (int district = 0; district < 10; district++) {
            int id = district, foeZ = FOES + district * 8, bossZ = BOSSES + district * 13;
            if (near(viewers, foeZ)) rows.computeIfAbsent(foeZ, ignored -> enemies(id, foeZ));
            if (near(viewers, bossZ)) rows.computeIfAbsent(bossZ, ignored -> bosses(id, bossZ));
        }
    }

    void clear() {
        rows.values().forEach(row -> row.forEach(Runnable::run));
        rows.clear();
    }

    private boolean near(List<Integer> viewers, int z) {
        return viewers.stream().anyMatch(viewer -> Math.abs(viewer - z) <= 42);
    }

    private List<Runnable> companions(int id, int z) {
        var row = new ArrayList<Runnable>();
        label(row, 2, z, 2.5, "<gold>#" + (id + 1) + " <white>" + Roster.NAMES[id]);
        for (int tier = 0; tier < Roster.FORMS.length; tier++) {
            int x = 5 + tier * 4;
            model(row, x, z, "h" + id + (tier == 0 ? "" : "_s" + tier), 1.45f + .18f * tier);
            label(row, x, z, .45, "<aqua>" + Roster.FORMS[tier]);
        }
        return row;
    }

    private List<Runnable> enemies(int district, int z) {
        var row = new ArrayList<Runnable>();
        label(row, 2, z, 2.5, "<gold>" + Atlas.REGIONS[district]);
        for (int i = 0; i < Pack.NAMES.length; i++) {
            int x = 4 + i * 4;
            model(row, x, z, "foe" + (district * 10 + i), 1.65f);
            label(row, x, z, .45, "<white>" + Pack.name(district * 10 + i));
        }
        return row;
    }

    private List<Runnable> bosses(int district, int z) {
        var row = new ArrayList<Runnable>();
        label(row, 2, z, 3.4, "<gold>" + Battle.BOSSES[district]);
        for (int i = 0; i < 5; i++) {
            int x = 5 + i * 8;
            var boss = new BossModel(at(x, z, 0), district, i % 4, true);
            if (i == 4) boss.awaken(false);
            boss.pose(0, 0, 0);
            row.add(boss::remove);
            label(
                    row,
                    x,
                    z,
                    .45,
                    i == 0 ? "<aqua>Boss" : i == 4 ? "<light_purple>Przemiana" : "<white>" + Battle.MINIS[i - 1]);
        }
        return row;
    }

    private Location at(int x, int z, double height) {
        return new Location(world, x + .5, 65 + height, z + .5);
    }

    private void label(List<Runnable> row, int x, int z, double height, String caption) {
        var display = world.spawn(at(x, z - 1, height), TextDisplay.class, e -> {
            e.setPersistent(false);
            e.setBillboard(Display.Billboard.CENTER);
            e.text(text(caption));
        });
        row.add(display::remove);
    }

    private void model(List<Runnable> row, int x, int z, String key, float scale) {
        var display = world.spawn(at(x, z, 1.5), ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(Plaza.model(key, key));
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTransformationMatrix(new Matrix4f().rotateY((float) Math.PI).scale(scale));
        });
        row.add(display::remove);
    }

    private static final class Floor extends ChunkGenerator {
        @Override
        public void generateNoise(WorldInfo info, Random random, int cx, int cz, ChunkData data) {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    int worldX = cx * 16 + x, worldZ = cz * 16 + z;
                    if (worldX < -4 || worldX > 43 || worldZ < -8 || worldZ > MAX_Z) continue;
                    Material surface = worldX <= 1
                            ? Material.SMOOTH_QUARTZ
                            : worldZ % 5 == 0 ? Material.POLISHED_DEEPSLATE : Material.SMOOTH_STONE;
                    data.setBlock(x, 64, z, surface);
                    if (worldX == -4 || worldX == 43 || worldZ == -8 || worldZ == MAX_Z)
                        data.setBlock(x, 65, z, Material.TINTED_GLASS);
                }
            }
        }

        @Override
        public Location getFixedSpawnLocation(World world, Random random) {
            return new Location(world, .5, 65, -1.5);
        }
    }
}
