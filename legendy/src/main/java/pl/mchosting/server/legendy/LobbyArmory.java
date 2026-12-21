package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Colosseum.*;
import static pl.mchosting.server.legendy.LobbyPalette.*;

import pl.mchosting.server.legendy.LobbyHall.Local;

/**
 * The armoury in the west: a smithy with a stone hearth and its chimney through the roof, a safe fire behind a
 * grate, a blast furnace, the anvil in front of the hearth, weapon racks on the right wall, barrels by the door and
 * the smith behind the counter. North of it the fenced training yard with the dummy.
 */
final class LobbyArmory {
    static void build(Local l) {
        LobbyHalls.floor(l, (u, v) -> {
            int ring = Math.abs(u) + Math.abs(v - 4);
            if (ring == 3) return "orange_concrete";
            if (ring < 3) return ring == 0 ? SEA_LANTERN : "polished_blackstone_bricks";
            if (Math.abs(u) == 5 || v == 1) return CUT;
            return (u + v) % 2 == 0 ? POLISHED_ANDESITE : STONE_BRICKS;
        });
        hearth(l);
        l.set(-1, 5, 1, "anvil[facing=" + l.dir("right") + "]");
        l.set(-1, 10, 1, "blast_furnace[facing=" + l.dir("front") + ",lit=true]");
        l.set(-1, 10, 2, "blast_furnace[facing=" + l.dir("front") + ",lit=true]");
        l.set(-6, 6, 1, "grindstone[face=floor,facing=" + l.dir("front") + "]");
        // Barrels and a crate stack by the door, a rack of tools over them.
        l.set(-6, 2, 1, "barrel[facing=up,open=false]");
        l.set(-6, 2, 2, "barrel[facing=up,open=false]");
        l.set(-5, 2, 1, "barrel[facing=" + l.dir("right") + ",open=false]");
        l.set(-6, 3, 1, "barrel[facing=up,open=false]");
        // A band of iron on the back of the smith's booth leaves both arcades clear.
        for (int u = 2; u <= 6; u++) {
            l.set(u, 10, 5, "iron_block");
            l.set(u, 10, 6, (u % 2 == 0) ? "polished_blackstone_bricks" : "red_concrete");
        }
        LobbyHalls.counter(l, null);
        l.set(KEEPER_U + 2, 10, 1, "smithing_table");
        l.set(KEEPER_U + 3, 10, 1, "barrel[facing=up,open=false]");
        l.set(KEEPER_U + 3, 10, 2, "chain[axis=y]".replace("chain", "iron_chain"));
        l.set(KEEPER_U + 1, 10, 1, "barrel[facing=" + l.dir("front") + ",open=false]");
        // Warm glow around the hearth.
        l.set(-4, 7, 2, light(12));
    }

    /**
     * Stone hearth against the back wall (u -6..-2): an opening with a fire on magma, a mantel of stone stairs, and the
     * chimney rising through the ceiling and the roof with a campfire smoking on top.
     */
    private static void hearth(Local l) {
        for (int u = -6; u <= -2; u++)
            for (int v = 8; v <= 10; v++) {
                l.fill(u, v, 1, 4, STONE_BRICKS);
                if (u > -6 && u < -2 && v == 8) l.fill(u, v, 1, 2, LobbyCanvas.AIR);
                if (u > -6 && u < -2 && v == 9) l.fill(u, v, 1, 2, LobbyCanvas.AIR);
            }
        l.set(-5, 9, 0, "magma_block");
        l.set(-3, 9, 0, "magma_block");
        l.set(-4, 9, 0, "magma_block");
        l.set(-4, 9, 1, "campfire[facing=" + l.dir("front") + ",lit=true,signal_fire=false]");
        l.set(-5, 9, 1, "iron_bars");
        l.set(-3, 9, 1, "iron_bars");
        for (int u = -4; u <= -4; u++) l.set(u, 8, 1, LobbyCanvas.AIR);
        l.set(-5, 8, 1, "iron_bars");
        l.set(-3, 8, 1, "iron_bars");
        l.set(-4, 8, 1, LobbyCanvas.AIR);
        for (int u = -6; u <= -2; u++) {
            l.set(u, 7, 4, l.stairs("stone_brick", "back", true));
            l.set(u, 8, 3, u == -6 || u == -2 ? STONE_BRICKS : "chiseled_stone_bricks");
        }
        for (int u = -5; u <= -3; u++)
            for (int v = 9; v <= 10; v++)
                l.fill(u, v, 5, LobbyHall.ROOF + 3, u == -4 && v == 9 ? "polished_andesite" : STONE_BRICKS);
        l.set(-4, 9, LobbyHall.ROOF + 4, "campfire[facing=" + l.dir("front") + ",lit=true,signal_fire=true]");
        for (int u = -5; u <= -3; u++) l.set(u, 8, LobbyHall.ROOF + 3, slab("stone_brick_slab", false));
    }

    /** The training yard: a ring of inlaid targets fenced with dark oak, lanterns on the posts, open towards the square. */
    static void yard(LobbyCanvas c) {
        Point d = DUMMY;
        for (int x = d.x() - 8; x <= d.x() + 8; x++)
            for (int z = d.z() - 8; z <= d.z() + 8; z++) {
                double r = Math.hypot(x - d.x(), z - d.z());
                if (r >= YARD) continue;
                boolean open = opening(x - d.x(), z - d.z(), d);
                if (r < YARD - 1) {
                    int band = (int) Math.floor(r);
                    c.set(
                            x,
                            0,
                            z,
                            switch (band) {
                                case 0 -> GOLD;
                                case 1 -> "red_concrete";
                                case 2, 4 -> QUARTZ_BRICKS;
                                case 3 -> "blue_concrete";
                                default -> CUT;
                            });
                    continue;
                }
                c.set(x, 0, z, STONE_BRICKS);
                if (open) continue;
                double angle = Math.toDegrees(Math.atan2(z - d.z(), x - d.x()));
                boolean post = Math.abs(angle / 45 - Math.rint(angle / 45)) * 45 * r * Math.PI / 180 < .5;
                c.set(x, 1, z, post ? "stripped_dark_oak_log[axis=y]" : OAK_FENCE);
                if (post) c.set(x, 2, z, LANTERN);
            }
        // A rack of practice weapons and a bench by the fence.
        c.set(d.x() - 3, 1, d.z() + 3, "barrel[facing=up,open=false]");
        c.set(d.x() - 4, 1, d.z() + 2, "hay_block[axis=y]");
        c.set(d.x() - 4, 1, d.z() - 1, "target");
    }

    /** The side of a ring (yard or garden) that faces the middle of the square stays open. */
    static boolean opening(int dx, int dz, Point centre) {
        double ux = -centre.x(), uz = -centre.z(), l = Math.hypot(ux, uz);
        return (dx * ux + dz * uz) / (l * Math.hypot(dx, dz)) > Math.cos(Math.toRadians(42));
    }

    private LobbyArmory() {}
}
