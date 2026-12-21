package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Colosseum.*;
import static pl.mchosting.server.legendy.LobbyPalette.*;

import pl.mchosting.server.legendy.LobbyHall.Local;

/**
 * The four buildings of the square, each in its {@link LobbyHall} shell with its keeper behind a dark oak counter on the
 * right ({@link Colosseum#KEEPER_U}, {@link Colosseum#KEEPER_V}), and the small places next to them: the training yard,
 * the herb garden and the two market stalls by the main road.
 */
final class LobbyHalls {
    static void build(LobbyCanvas c) {
        Local armory = LobbyHall.shell(c, ARMORY);
        LobbyArmory.build(armory);
        Local companions = LobbyHall.shell(c, COMPANIONS);
        LobbyGarden.build(companions);
        Local guild = LobbyHall.shell(c, GUILD);
        LobbyGuild.build(guild);
        Local challenges = LobbyHall.shell(c, CHALLENGES);
        LobbyChallenges.build(challenges);
        LobbyArmory.yard(c);
        LobbyGarden.garden(c);
        for (Local hall : new Local[] {armory, companions, guild, challenges}) LobbyHall.doors(hall);
        stall(c, BOARD_WEST, "east", "red_wool");
        stall(c, BOARD_EAST, "west", "cyan_wool");
    }

    /** The keeper's counter: dark oak on the right of the room, a lantern at its end. */
    static void counter(Local l, String top) {
        for (int u = KEEPER_U - 2; u <= KEEPER_U + 3; u++) {
            boolean end = u == KEEPER_U - 2 || u == KEEPER_U + 3;
            l.set(u, KEEPER_V - 2, 1, end ? OAK : "stripped_dark_oak_log[axis=" + axis(l) + "]");
            l.set(u, KEEPER_V - 2, 2, end ? slab("dark_oak_slab", false) : slab("dark_oak_slab", false));
        }
        l.set(KEEPER_U + 3, KEEPER_V - 2, 2, LANTERN);
        if (top != null) l.set(KEEPER_U - 1, KEEPER_V - 2, 2, top);
        // A step of dark oak trapdoors on the floor behind it marks the keeper's place.
        l.set(KEEPER_U + 3, KEEPER_V - 1, 1, OAK);
        l.set(KEEPER_U + 3, KEEPER_V - 1, 2, slab("dark_oak_slab", false));
    }

    /** World axis of the hall's u direction (for logs lying along the front). */
    static String axis(Local l) {
        String right = l.dir("right");
        return right.equals("east") || right.equals("west") ? "x" : "z";
    }

    /** Floor of the room (u -7..7, v 0..10) from a pattern. */
    interface Pattern {
        String at(int u, int v);
    }

    static void floor(Local l, Pattern p) {
        for (int u = -SIDE_IN; u <= SIDE_IN; u++) for (int v = 0; v <= LobbyHall.ROOM; v++) l.set(u, v, 0, p.at(u, v));
    }

    static final int SIDE_IN = 7;

    /** A market stall with a striped awning over a notice board; the keeper stands in front, on the road's side. */
    private static void stall(LobbyCanvas c, Point at, String facing, String cloth) {
        int s = facing.equals("east") ? 1 : -1;
        for (int dz = -3; dz <= 3; dz++) {
            int z = at.z() + dz;
            for (int dx = -1; dx <= 1; dx++) c.set(at.x() + dx, 0, z, COBBLE);
            if (Math.abs(dz) == 3) for (int dx = -1; dx <= 1; dx += 2) c.fill(1, 4, at.x() + dx, z, OAK_FENCE);
            else {
                c.set(at.x() - s, 1, z, OAK);
                if (Math.abs(dz) < 2) c.fill(2, 3, at.x() - s, z, "bookshelf");
                else c.set(at.x() - s, 2, z, dz < 0 ? "potted_fern" : LANTERN);
            }
            String wool = dz % 2 == 0 ? cloth : "white_wool";
            c.set(at.x() - 1, 5, z, wool);
            c.set(at.x() + 1, 5, z, wool);
            c.set(at.x(), 6, z, wool);
        }
        c.set(at.x(), 5, at.z(), OAK);
        c.set(at.x(), 4, at.z(), HANGING);
    }

    private LobbyHalls() {}
}
