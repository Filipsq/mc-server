package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;

class AttackStagingTest {
    private static final int[] MOVES = {0, 1, 2, 3, 4, 5, Hazard.SIGNATURE};

    @Test
    void everyAttackHasAStagingAndMarksOnlyDangerousCells() {
        for (int zone = 0; zone < 10; zone++)
            for (int move : MOVES)
                for (boolean enraged : new boolean[] {false, true}) {
                    Hazard hazard = new Hazard(zone, 2, 3, enraged, move);
                    assertNotNull(Staging.kind(zone, move));
                    List<Staging.Cell> cells = Staging.cells(hazard);
                    assertFalse(cells.isEmpty(), "zone " + zone + " move " + move);
                    for (Staging.Cell cell : cells) assertTrue(hazard.hits(cell.x(), cell.z()));
                    assertTrue(Staging.thin(cells, Staging.MAX_TILES).size() <= 200);
                    List<Staging.Cell> marks = Staging.marks(cells, 6, hazard.x(), hazard.z());
                    assertEquals(Math.min(6, cells.size()), new HashSet<>(marks).size());
                    assertTrue(cells.containsAll(marks));
                }
    }

    @Test
    void theGoblinKingSwingsHisAxeAndTheShadowBossRaisesShadows() {
        assertEquals(Staging.Kind.CLEAVE, Staging.kind(0, 0));
        assertEquals(Staging.Kind.HURL, Staging.kind(0, 2));
        assertEquals(Staging.Kind.ERUPT, Staging.kind(9, Hazard.SIGNATURE));
    }

    @Test
    void marksStartNextToTheTargetAndSpreadOut() {
        List<Staging.Cell> line = new ArrayList<>();
        for (int x = -10; x <= 10; x++) line.add(new Staging.Cell(x, 0));
        List<Staging.Cell> marks = Staging.marks(line, 3, 4.2, 0);
        assertEquals(new Staging.Cell(4, 0), marks.get(0));
        assertEquals(new Staging.Cell(-10, 0), marks.get(1));
        assertEquals(new Staging.Cell(-3, 0), marks.get(2));
    }

    @Test
    void shadesAppearEveryThirdAttackUpToTheLimit() {
        assertEquals(0, Shades.wave(1, false, 0));
        assertEquals(2, Shades.wave(2, false, 0));
        assertEquals(3, Shades.wave(5, true, 0));
        assertEquals(1, Shades.wave(5, true, 3));
        assertEquals(0, Shades.wave(8, true, Shades.LIMIT));
    }

    @Test
    void shadesChaseBiteOnceAndExpire() {
        Shades shades = new Shades();
        shades.summon(1, 0);
        List<double[]> players = new ArrayList<>();
        players.add(null);
        players.add(new double[] {0, 0});
        int bites = 0;
        for (int now = 1; now < Shades.LIFE && !shades.alive().isEmpty(); now++) {
            List<Integer> bitten = shades.step(players, now);
            bites += bitten.size();
            for (int index : bitten) assertEquals(1, index);
        }
        assertEquals(1, bites);
        assertTrue(shades.alive().isEmpty());

        shades.summon(1, 100);
        players.set(1, null);
        shades.step(players, 101);
        assertEquals(1, shades.alive().size());
        shades.step(players, 100 + Shades.LIFE);
        assertTrue(shades.alive().isEmpty());
    }

    @Test
    void aPlayerCutsDownOnlyTheShadeTheyFace() {
        Shades shades = new Shades();
        shades.summon(1, 0);
        Shades.Shade shade = shades.alive().getFirst();
        assertNull(shades.strike(0, 0, -shade.x(), -shade.z(), 12));
        assertNull(shades.strike(0, 0, shade.x(), shade.z(), 4));
        assertNotNull(shades.strike(0, 0, shade.x(), shade.z(), 12));
        assertTrue(shades.alive().isEmpty());
    }
}
