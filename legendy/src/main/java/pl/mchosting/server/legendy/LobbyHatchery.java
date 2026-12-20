package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Colosseum.*;
import static pl.mchosting.server.legendy.LobbyPalette.*;

/**
 * The hatchery: an amphitheatre of eight terraces in the north, each two blocks higher and five blocks further back,
 * curved around the rose's middle so every egg faces the square. Two straight flights of stairs with balustrades and
 * lanterns climb it; the top terrace runs into the upper gallery of the ring wall. Every egg stands on its own 3×3
 * pedestal (sandstone and quartz with a gold top) against the panelled riser of the next terrace, lit by hidden light.
 */
final class LobbyHatchery {
    /** Lanterns of the hatchery burn with the green-blue copper flame: the subtle magic light of the place. */
    static final String MAGIC = "waxed_oxidized_copper_lantern[hanging=false]";

    static void build(LobbyCanvas c) {
        for (int x = -WALL_INNER; x <= WALL_INNER; x++)
            for (int z = -WALL_INNER; z < 0; z++) {
                double d = focusDistance(x, z), a = Math.abs(focusAngle(x, z));
                if (d >= WALL_INNER) continue;
                if (d >= FIRST_ROW && a <= SECTOR) floor(c, x, z, d);
                else if (d >= FIRST_ROW - 1 && d < FIRST_ROW && a <= SECTOR + .02)
                    c.set(x, 1, z, slab(SMOOTH_SLAB, false));
                else if (d >= FIRST_ROW && a > SECTOR && (a - SECTOR) * d < 1.5) cheek(c, x, z, d, (a - SECTOR) * d);
            }
        for (int x = -WALL_INNER; x <= WALL_INNER; x++)
            for (int z = -WALL_INNER; z < 0; z++) if (flight(x, z)) stairs(c, x, z);
        for (int id = 0; id < 100; id++) pedestal(c, id);
    }

    private static void floor(LobbyCanvas c, int x, int z, double d) {
        int k = terrace(x, z), rise = rise(k);
        double depth = terraceDepth(x, z);
        c.fill(1, rise - 1, x, z, SANDSTONE);
        c.set(x, rise, z, SMOOTH);
        if (k == ROWS - 1 && d >= BACK) {
            // The walk behind the top row, level with the gallery: a band of cut sandstone along the wall.
            c.set(x, rise, z, d >= WALL_INNER - 1 ? CUT : SMOOTH);
            return;
        }
        if (depth < 1) {
            // The riser in front of this terrace: a coping of cut sandstone over panels of chiseled sandstone.
            c.set(x, rise, z, CUT);
            if (k > 0) {
                double panel = focusAngle(x, z) * d / 3.0;
                boolean chiseled = Math.abs(panel - Math.rint(panel)) * 3 < .5;
                c.set(x, rise - 1, z, chiseled ? CHISELED : SMOOTH);
            }
        }
    }

    /**
     * End of the terraces: each terrace steps down to the side like the front, its face dressed with a tuff foot, a
     * coping of cut sandstone and a chiseled panel; a balustrade with copper lanterns runs along the edge on top.
     */
    private static void cheek(LobbyCanvas c, int x, int z, double d, double past) {
        if (past >= 1.5) return;
        int k = Math.max(0, Math.min(ROWS - 1, (int) ((d - FIRST_ROW) / TERRACE_DEPTH)));
        int top = rise(k);
        double step = d - FIRST_ROW - k * TERRACE_DEPTH;
        for (int h = 1; h < top; h++) c.set(x, h, z, h == 1 ? TUFF : SMOOTH);
        if (top > 2 && Math.abs(step - 2.5) < 1) c.set(x, top - 1, z, CHISELED);
        c.set(x, top, z, CUT);
        boolean post = Math.abs(step - 2.5) < .5 || d >= WALL_INNER - 1;
        c.set(x, top + 1, z, post ? CUT : SANDSTONE_WALL);
        if (post) c.set(x, top + 2, z, MAGIC);
    }

    private static void stairs(LobbyCanvas c, int x, int z) {
        int floor = flightRise(z);
        int across = Math.abs(Math.abs(x) - FLIGHT_X);
        boolean step = flightStep(z);
        c.fill(1, floor - 1, x, z, SANDSTONE);
        if (across <= FLIGHT_HALF) {
            c.set(
                    x,
                    floor,
                    z,
                    step
                            ? LobbyPalette.stairs("smooth_sandstone", "north", false)
                            : across == FLIGHT_HALF ? CUT : SMOOTH);
            for (int h = floor + 1; h <= floor + 4; h++) c.set(x, h, z, LobbyCanvas.AIR);
            return;
        }
        // Balustrade: open where the terrace beside it is level with a landing.
        int side = x + (x > 0 ? (Math.abs(x) > FLIGHT_X ? 1 : -1) : (Math.abs(x) > FLIGHT_X ? -1 : 1));
        int beside = hatcheryRise(side, z);
        c.set(x, floor, z, CUT);
        for (int h = floor + 1; h <= floor + 4; h++) c.set(x, h, z, LobbyCanvas.AIR);
        boolean open = !step && beside == floor && !flightStep(z - 1) && !flightStep(z + 1);
        if (open) return;
        boolean post = Math.floorMod(z, 6) == 0;
        c.set(x, floor + 1, z, post ? CUT : SANDSTONE_WALL);
        if (post) c.set(x, floor + 2, z, MAGIC);
        // Below a landing the balustrade's foot shows as a plinth on the terrace beside it.
        for (int h = Math.max(1, beside + 1); h < floor; h++) c.set(x, h, z, h == floor - 1 ? CUT : SMOOTH);
    }

    /** A 3×3 pedestal: quartz frame, gold top under the egg, a hidden light in front for the walkway. */
    private static void pedestal(LobbyCanvas c, int id) {
        Point egg = egg(id);
        int k = eggRow(id), h = rise(k) + 1;
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                int x = egg.x() + dx, z = egg.z() + dz;
                if (terrace(x, z) != k || flight(x, z)) continue;
                boolean middle = dx == 0 && dz == 0, corner = dx != 0 && dz != 0;
                c.set(x, h, z, middle ? GOLD : corner ? CUT : QUARTZ);
            }
        Point landing = eggLanding(id);
        c.set(landing.x(), rise(k) + 1, landing.z(), light(12));
    }

    private LobbyHatchery() {}
}
