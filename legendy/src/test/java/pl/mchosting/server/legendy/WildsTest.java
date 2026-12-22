package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.Wilds.Cave;
import pl.mchosting.server.legendy.Wilds.Shape;

/** The rooms of the dungeons: what a fight relies on has to hold in every region, whatever grows there. */
final class WildsTest {
    private static final Set<String> SOFT = Set.of(
            "air",
            "light",
            "short_grass",
            "fern",
            "dandelion",
            "cornflower",
            "oxeye_daisy",
            "azure_bluet",
            "pink_tulip",
            "dead_bush",
            "short_dry_grass",
            "tall_dry_grass",
            "red_mushroom",
            "brown_mushroom",
            "crimson_roots",
            "crimson_fungus");

    static boolean walkable(String state) {
        return SOFT.contains(LobbyCanvas.name(state));
    }

    private static boolean free(WildCanvas room, int x, int z) {
        return walkable(room.get(x, 1, z)) && walkable(room.get(x, 2, z)) && !room.air(x, 0, z);
    }

    @Test
    void theGroundIsOpenAndEveryCaveCanBeWalkedIntoFromTheMiddle() {
        for (int region = 0; region < 10; region++)
            for (Shape shape : Shape.values())
                for (int variant = 0; variant < (shape == Shape.HALL ? 3 : 1); variant++) {
                    WildCanvas room = WildBuilder.build(region * 5 + variant, shape, variant);
                    String name = region + " " + shape + " " + variant;
                    Set<Long> reached = flood(room);
                    for (int x = -23; x <= 23; x++)
                        for (int z = -18; z <= 18; z++) {
                            if (shape.edge(x, z) > -.5) continue;
                            if (shape == Shape.HALL && Vault.obstacle(variant, Math.abs(x), Math.abs(z))) continue;
                            assertTrue(reached.contains(key(x, z)), name + " blocked at " + x + "," + z);
                        }
                    for (Cave cave : shape.dens()) {
                        long chamber = key((int) cave.axisX(cave.length()), (int) cave.axisZ(cave.length()));
                        // The caves of the challenge rooms are shut for good.
                        assertEquals(shape != Shape.ROUND, reached.contains(chamber), name + " cave " + cave);
                    }
                }
    }

    /** One block the game does not know stops the whole server when the room is generated. */
    @Test
    void everyBlockOfEveryRoomExists() {
        Set<String> states = new HashSet<>();
        for (int level = 0; level < 50; level++)
            for (Shape shape : Shape.values())
                for (int variant = 0; variant < 3; variant++)
                    states.addAll(WildBuilder.build(level, shape, variant).states());
        assertTrue(states.size() > 100);
        states.forEach(ColosseumTest::assertPlaceable);
    }

    @Test
    void nobodyCanWalkOutOfARoom() {
        for (int region = 0; region < 10; region++)
            for (Shape shape : Shape.values()) {
                WildCanvas room = WildBuilder.build(region * 5 + 4, shape, 1);
                for (long spot : flood(room)) {
                    int x = (int) (spot >> 32), z = (int) spot;
                    boolean cave = shape.dens().stream().anyMatch(c -> c.covers(x, z, .5) || c.in(x, z) > 0);
                    assertTrue(shape.edge(x, z) <= 3 || cave, region + " " + shape + " leaks at " + x + "," + z);
                }
            }
    }

    private static Set<Long> flood(WildCanvas room) {
        Set<Long> reached = new HashSet<>(Set.of(key(0, 0)));
        ArrayDeque<int[]> queue = new ArrayDeque<>(List.of(new int[] {0, 0}));
        while (!queue.isEmpty()) {
            int[] at = queue.poll();
            for (int[] step : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = at[0] + step[0], z = at[1] + step[1];
                if (WildCanvas.inside(x, 0, z) && free(room, x, z) && reached.add(key(x, z)))
                    queue.add(new int[] {x, z});
            }
        }
        return reached;
    }

    private static long key(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }

    @Test
    void enemiesComeInOnTheOpenGroundInEveryWay() {
        Set<Entrance.Way> seen = new HashSet<>();
        for (int region = 0; region < 10; region++)
            for (int wave = 0; wave < 5; wave++) for (int i = 0; i < 12; i++) seen.add(Entrance.way(region, wave, i));
        assertEquals(Set.of(Entrance.Way.values()), seen);
        for (Shape shape : new Shape[] {Shape.HALL, Shape.ROUND}) {
            for (Cave cave : shape.dens())
                for (int order = 0; order < 3; order++) {
                    Entrance e = Entrance.cave(cave, order, 10);
                    assertTrue(cave.covers(e.x(10), e.z(10), 0), "starts inside the cave");
                    assertTrue(shape.edge(e.x(e.end), e.z(e.end)) < 0, "ends in the room");
                    assertTrue(e.end - e.start <= 10, "no longer than 2.5 s");
                }
            for (int k = 0; k <= 10; k++) {
                Entrance e = Entrance.leap(shape, Math.PI * k / 10, 0, 10);
                assertTrue(e.y(10) > 5 && Math.abs(e.y(e.end)) < .01, "falls to the ground");
                assertTrue(shape.edge(e.x(e.end), e.z(e.end)) < 0, "lands in the room");
            }
        }
        Entrance digger = Entrance.burrow(3, 4, 10);
        assertTrue(digger.hidden(10) && digger.trembles(10) && !digger.hidden(11) && digger.done(15));
    }

    @Test
    void theClimbStartsUnderTheFloorAndEndsOnIt() {
        Puppet puppet = new Puppet(1, 0, 3);
        puppet.burrow(10);
        assertTrue(puppet.start().y() < -1);
        assertTrue(puppet.step(8, 0, 0, 1.6, false).y() < -1, "waits below");
        float last = -2;
        for (int now = 10; now < 14; now++) {
            float y = puppet.step(now, 0, 0, 1.6, false).y();
            assertTrue(y > last, "rises every frame");
            last = y;
        }
        puppet.step(14, 0, 0, 1.6, false);
        assertTrue(Math.abs(puppet.step(15, 0, 0, 1.6, false).y()) < .1);
        assertNotEquals(Puppet.State.SPAWN, puppet.state());
    }

    @Test
    void everyWonRoomHidesACacheAndNoCaveHoldsTwoThings() {
        for (int seed = 0; seed < 200; seed++)
            for (Chart.Site site : Chart.Site.values()) {
                List<Finds.Find> finds = Finds.draw(site, 4, new Random(seed));
                assertEquals(site == Chart.Site.ELITE ? 3 : site == Chart.Site.FIGHT ? 2 : 1, finds.size());
                assertEquals(
                        finds.size(),
                        finds.stream().map(Finds.Find::cave).distinct().count());
                assertTrue(finds.stream().anyMatch(f -> f.kind() == Finds.Kind.CACHE));
                if (!site.combat()) assertTrue(finds.stream().noneMatch(f -> f.kind() == Finds.Kind.LAIR));
            }
    }
}
