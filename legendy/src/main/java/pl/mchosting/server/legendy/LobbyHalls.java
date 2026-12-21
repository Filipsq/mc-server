package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Colosseum.*;
import static pl.mchosting.server.legendy.LobbyPalette.*;

import pl.mchosting.server.legendy.LobbyHall.Local;

/**
 * The four halls of the square in the spirit of Fiq's sketch, each in the {@link LobbyHall} shell with its keeper
 * behind a dark oak counter on the right ({@link Colosseum#KEEPER_U}, {@link Colosseum#KEEPER_V}), and the small
 * places next to them: the training yard by the armoury, the herb garden by the druid's hall and the two notice-board
 * kiosks by the main road.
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
        kiosk(c, BOARD_WEST, "east");
        kiosk(c, BOARD_EAST, "west");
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

    /** A notice board on two posts with a little patinated copper roof, its face turned towards {@code facing}. */
    private static void kiosk(LobbyCanvas c, Point at, String facing) {
        int s = facing.equals("east") ? 1 : -1;
        for (int dz = -3; dz <= 3; dz++) {
            int z = at.z() + dz;
            c.set(at.x(), 0, z, POLISHED_TUFF);
            c.set(at.x() + s, 0, z, POLISHED_TUFF);
            if (Math.abs(dz) == 2) c.fill(1, 4, at.x(), z, "stripped_dark_oak_log[axis=y]");
            else if (Math.abs(dz) < 2) {
                c.set(at.x(), 1, z, OAK);
                c.fill(2, 3, at.x(), z, BEAM_Z);
                c.set(at.x() + s, 2, z, "dark_oak_trapdoor[facing=" + facing + ",half=top,open=true]");
                c.set(at.x() + s, 3, z, "dark_oak_trapdoor[facing=" + facing + ",half=top,open=true]");
                c.set(at.x(), 4, z, OAK);
            }
            if (Math.abs(dz) <= 3) {
                c.set(at.x() - 1, 5, z, stairs("dark_prismarine", "east", false));
                c.set(at.x(), 5, z, dz == 0 ? SEA_LANTERN : COPPER);
                c.set(at.x() + 1, 5, z, stairs("dark_prismarine", "west", false));
                c.set(at.x(), 6, z, Math.abs(dz) == 3 ? GOLD : slab(CUT_SLAB, false));
            }
        }
        c.set(at.x() + s, 4, at.z(), HANGING);
        c.set(at.x() + s, 1, at.z() - 1, "barrel[facing=up,open=false]");
        c.set(at.x() + s, 1, at.z() + 1, "potted_fern");
    }

    private LobbyHalls() {}
}
