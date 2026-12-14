package pl.mchosting.server.las;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class CampTest {
    @Test
    void unattendedCampFallsOnFirstNight() {
        Camp camp = new Camp();
        Camp.Result result = Camp.Result.PLAY;
        for (int i = 0; i < Camp.DAY + Camp.NIGHT && result != Camp.Result.LOST; i++) result = camp.tick(1);
        assertEquals(Camp.Result.LOST, result);
    }

    @Test
    void suppliesAndUpgradesAreShared() {
        Camp camp = new Camp();
        Supplies pack = new Supplies();
        for (int i = 0; i < 4; i++) assertTrue(pack.gather(camp, i, false, Camp.Role.BUILDER));
        assertFalse(pack.gather(camp, 1, false, Camp.Role.BUILDER));
        pack.unload(camp);
        assertTrue(camp.tend(true));
        assertEquals(1, camp.level);
        assertFalse(camp.tend(false));
        assertTrue(pack.gather(camp, 4, true, Camp.Role.BUILDER));
        pack.unload(camp);
        for (int i = 0; i < Camp.DAY; i++) camp.tick(1);
        assertEquals(65, camp.fire);
        assertFalse(pack.gather(camp, 5, false, Camp.Role.BUILDER));
    }

    @Test
    void defendAllNights() {
        for (int players : new int[] {1, 6}) {
            Camp camp = new Camp();
            Supplies pack = new Supplies();
            for (int day = 1; day <= 99; day++) {
                assertEquals(day, camp.round);
                for (int i = 0; i < 4 && camp.fire < 100; i++) {
                    assertTrue(pack.gather(camp, i, false, Camp.Role.BUILDER));
                    pack.unload(camp);
                    assertTrue(camp.tend(false));
                }
                for (int i = 0; i < Camp.DAY; i++) camp.tick(players);
                assertTrue(camp.night);
                Camp.Result result = Camp.Result.PLAY;
                for (int i = 0; i < Camp.NIGHT; i++) {
                    result = camp.tick(players);
                    if (i == 0 && (day % 10 == 0 || day == 99)) assertEquals(5, camp.spirits.getFirst().health);
                    for (int lane = 0; lane < 3; lane++) camp.repel(lane, Camp.Role.BUILDER);
                }
                assertEquals(day == 99 ? Camp.Result.WON : Camp.Result.DAWN, result);
            }
        }
    }

    @Test
    void classesAndBarricade() {
        Camp camp = new Camp();
        Supplies pack = new Supplies();
        assertTrue(pack.gather(camp, 1, false, Camp.Role.WOODCUTTER));
        pack.unload(camp);
        assertEquals(2, camp.wood);
        assertTrue(camp.build(0, Camp.Role.BUILDER));
        assertFalse(camp.build(0, Camp.Role.BUILDER));
        assertEquals(1, camp.wood);
        camp.night = true;
        camp.seconds = 4;
        var boss = new Camp.Spirit(0, 5);
        boss.distance = 8;
        camp.spirits.add(boss);
        camp.tick(1);
        assertFalse(camp.fences[0]);
        assertEquals(4, boss.health);
        assertTrue(camp.repel(0, Camp.Role.KEEPER));
        assertEquals(2, boss.health);
        assertTrue(camp.repel(0, Camp.Role.KEEPER));
        assertTrue(camp.spirits.isEmpty());
    }

    @Test
    void cachesReopenAtDawn() {
        Camp camp = new Camp();
        assertTrue(camp.loot("cabin", false));
        assertFalse(camp.loot("cabin", false));
        assertTrue(camp.loot("crypt", true));
        assertEquals(2, camp.wood);
        assertEquals(4, camp.food);
        camp.night = true;
        camp.seconds = 1;
        assertFalse(camp.loot("other", false));
        assertEquals(Camp.Result.DAWN, camp.tick(1));
        assertTrue(camp.loot("cabin", false));
    }
}
