package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LobbyPalette.*;

/**
 * The south gate behind the spawn: two round towers with pointed turquoise roofs and an arched passage between them.
 * Its outer end is shut with a timber door, because the Colosseum is entered by teleport.
 */
final class LobbyGate {
    /** Where the gatehouse's inner face stands and its depth through the wall. */
    static final int FACE = 63, DEPTH = 14, HALF = 15;
    /** Half width and spring of the arch. */
    static final double MIDDLE = 4.5, MIDDLE_SPRING = 7;
    /** Middle of the towers (x), their radius, the top of their masonry and the height of their roofs. */
    static final double TOWER = 11.5, RADIUS = 6.6;

    static final int TOWER_TOP = 18, ROOF = 10;

    static void build(LobbyCanvas c) {
        LobbyHall.Local l = new LobbyHall.Local(c, new Colosseum.Frame(0, FACE, "north"));
        int middle = FACE + DEPTH / 2;
        for (int u = -7; u <= 7; u++)
            for (int v = 2; v < DEPTH; v++) {
                l.set(u, v, 0, LobbyGround.paving(u, FACE + v));
                for (int h = 1; h <= 15; h++) l.set(u, v, h, h <= 2 ? COBBLE : h == 14 ? TRIM : STONE);
                boolean face = v == 2 || v == DEPTH - 1;
                if (face && Math.floorMod(u, 4) < 2) l.set(u, v, 16, STONE);
                boolean open = Math.abs(u) < MIDDLE;
                if (face && !open) l.set(u, v, 7, TRIM);
                int top = LobbyWall.arch(c, u, FACE + v, u, MIDDLE, MIDDLE_SPRING, 1, STONE_SLAB);
                if (open && face) l.set(u, v, top, TRIM);
                if (open && !face && v % 4 == 2) l.set(u, v, top, BEAM_X);
            }
        for (int side : new int[] {-1, 1}) tower(c, l, side, middle);
        for (int u = -5; u <= 5; u++)
            for (int h = 1; h <= 13; h++)
                if (l.get(u, DEPTH - 1, h).equals(LobbyCanvas.AIR))
                    l.set(u, DEPTH - 1, h, h == 4 || h == 8 ? BEAM_X : Math.abs(u) == 3 ? POST : OAK);
        for (int v : new int[] {4, 9}) {
            int h = 11;
            while (h > 6 && !l.get(0, v, h).equals(LobbyCanvas.AIR)) h--;
            l.set(0, v, h, HANGING);
        }
        // The emblem of the Colosseum over the arch: a turquoise light in gold.
        l.set(0, 2, 14, SEA_LANTERN);
        for (int s : new int[] {-1, 1}) l.set(s, 2, 14, GOLD);
    }

    private static void tower(LobbyCanvas c, LobbyHall.Local l, int side, int middle) {
        double x = side * TOWER;
        LobbyCraft.drum(c, x, middle, RADIUS, 0, TOWER_TOP);
        // Narrow windows towards the square, a long banner between them.
        int bx = (int) Math.rint(x);
        for (int u : new int[] {bx - 3, bx + 3})
            for (int v = 0; v < 6; v++)
                if (!l.get(u, v, 8).equals(LobbyCanvas.AIR)) {
                    for (int h = 8; h <= 10; h++) {
                        l.set(u, v, h, WARM_GLASS);
                        l.set(u, v + 1, h, SHROOMLIGHT);
                    }
                    break;
                }
        for (int v = 0; v < 4; v++)
            if (!l.get(bx, v, 12).equals(LobbyCanvas.AIR)) {
                for (int h = 14; h >= 8; h -= 2) l.set(bx, v - 1, h, banner("north"));
                break;
            }
        LobbyCraft.cone(c, x, middle, RADIUS + 1.2, TOWER_TOP + 1, ROOF, TEAL, SEA_LANTERN);
    }

    private LobbyGate() {}
}
