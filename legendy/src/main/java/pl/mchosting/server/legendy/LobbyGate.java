package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LobbyPalette.*;

/**
 * The south gate (Fiq's plan: the entrance behind the spawn): a gatehouse standing out of the ring wall on both sides,
 * three arches through it (a big one in the middle, smaller ones either side), two free-standing quartz columns in front
 * of the piers, long cyan banners on the outer piers, a stepped pediment over the middle and dark oak in the passage.
 * The outer ends are shut (a dark oak door, portcullises in the side arches): the Colosseum is entered by teleport. The
 * side passages open into the walk inside the ring wall.
 */
final class LobbyGate {
    /** Where the gatehouse's inner face stands and its depth through the wall. */
    static final int FACE = 63, DEPTH = 14, HALF = 15;
    /** Half width and spring of the middle arch, of the side arches, and the side arches' middle. */
    static final double MIDDLE = 4.5, MIDDLE_SPRING = 8, SIDE = 1.5, SIDE_SPRING = 5, SIDE_AT = 11;
    /** Top of the gatehouse's cornice, roof and pediment. */
    static final int CORNICE = 24, ROOF = 26;

    static void build(LobbyCanvas c) {
        LobbyHall.Local l = new LobbyHall.Local(c, new Colosseum.Frame(0, FACE, "north"));
        l.box(-HALF, -1, 1, HALF, DEPTH + 1, ROOF + 4, LobbyCanvas.AIR);
        mass(l);
        for (int v = 0; v <= DEPTH; v++)
            for (int u = -HALF; u <= HALF; u++) {
                boolean end = v == 0 || v == DEPTH;
                arch(l, u, v, u, MIDDLE, MIDDLE_SPRING, end);
                arch(l, u, v, Math.abs(u) - SIDE_AT, SIDE, SIDE_SPRING, end);
            }
        passage(l);
        doors(l);
        columns(l);
        dressing(l, 0, "front");
        dressing(l, DEPTH, "back");
        pediment(l);
    }

    /** The solid gatehouse: tuff plinth, porcelain, cornice bands at the wall's heights, roof and balustrade. */
    private static void mass(LobbyHall.Local l) {
        for (int u = -HALF; u <= HALF; u++)
            for (int v = 0; v <= DEPTH; v++) {
                boolean face = v == 0 || v == DEPTH || Math.abs(u) == HALF;
                l.set(u, v, 0, POLISHED_TUFF);
                for (int h = 1; h <= CORNICE; h++)
                    l.set(u, v, h, h <= 3 ? TUFF : face && (h == 14 || h == 15 || h == CORNICE) ? CUT : SMOOTH);
                l.set(u, v, CORNICE + 1, CUT);
                if (face) l.set(u, v, ROOF, (u + v) % 3 == 0 ? CUT : PRISMARINE_WALL);
            }
        for (int u : new int[] {-HALF, HALF})
            for (int v : new int[] {0, DEPTH}) {
                l.set(u, v, ROOF, CHISELED);
                l.set(u, v, ROOF + 1, LANTERN);
            }
        // Cornices stand out one block over both faces; dark oak brackets carry the top one.
        for (int u = -HALF - 1; u <= HALF + 1; u++)
            for (int v : new int[] {-1, DEPTH + 1}) {
                String in = v < 0 ? l.dir("back") : l.dir("front");
                l.set(u, v, 14, slab(SMOOTH_SLAB, true));
                l.set(u, v, CORNICE, CUT);
                if (Math.abs(u) % 3 == 1) l.set(u, v, CORNICE - 1, stairs("dark_oak", in, true));
            }
        // Doorways from the side passages into the walk inside the ring wall.
        for (int s : new int[] {-1, 1})
            for (int u = 13; u <= HALF; u++) l.box(s * u, 7, 1, s * u, 9, 3, LobbyCanvas.AIR);
    }

    /** Carves one arch-shaped opening through the gatehouse, with a quartz ring and keystone on the two faces. */
    private static void arch(LobbyHall.Local l, int u, int v, double across, double half, double spring, boolean end) {
        double a = Math.abs(across);
        if (a >= half + 1.2) return;
        int x = l.f().x(u, v), z = l.f().z(u, v);
        if (end) {
            double ring = spring + Math.sqrt(Math.max(0, Math.pow(half + 1.1, 2) - across * across));
            for (int h = (int) spring - 1; h < Math.rint(ring); h++) l.set(u, v, h, QUARTZ);
            if (a >= half) {
                l.set(u, v, (int) spring - 1, CHISELED_QUARTZ);
                for (int h = 1; h < spring - 1; h++) l.set(u, v, h, h <= 1 ? POLISHED_TUFF : PILLAR);
            }
        }
        int top = LobbyWall.arch(l.c(), x, z, across, half, spring, 1, end ? QUARTZ_SLAB : SMOOTH_SLAB);
        if (a < .55 && end) l.set(u, v, top, CHISELED_QUARTZ);
        if (a < half) {
            l.set(u, v, 0, half > 2 && a < half - 1 ? QUARTZ_BRICKS : CUT);
            if (!end && half > 2 && v % 4 == 2) l.set(u, v, top, BEAM_X);
        }
    }

    /** Lanterns and hidden light in the passages. */
    private static void passage(LobbyHall.Local l) {
        for (int v : new int[] {3, 8}) {
            l.set(0, v, 9, CHAIN);
            l.set(0, v, 8, HANGING);
            for (int s : new int[] {-1, 1}) l.set(s * (int) SIDE_AT, v, 5, light(12));
        }
    }

    /** The outer ends are shut: a dark oak door in the middle, iron portcullises in the side arches. */
    private static void doors(LobbyHall.Local l) {
        int v = DEPTH - 1;
        for (int u = -5; u <= 5; u++)
            for (int h = 1; h <= 13; h++) {
                if (!l.get(u, v, h).equals(LobbyCanvas.AIR)) continue;
                String door = Math.abs(u) == 3 || h == 4 || h == 9 ? (h == 4 || h == 9 ? BEAM_X : LOG) : OAK;
                l.set(u, v, h, door);
            }
        for (int s : new int[] {-1, 1})
            for (int u = 9; u <= 13; u++)
                for (int h = 1; h <= 7; h++)
                    if (l.get(s * u, v, h).equals(LobbyCanvas.AIR)) l.set(s * u, v, h, "iron_bars");
    }

    /** Two representative quartz columns in front of the piers between the arches. */
    private static void columns(LobbyHall.Local l) {
        for (int s : new int[] {-1, 1})
            for (int du = -2; du <= 2; du++)
                for (int dv = -2; dv <= 2; dv++) {
                    int u = s * 7 + du, v = -2 + dv;
                    boolean core = Math.abs(du) <= 1 && Math.abs(dv) <= 1;
                    if (v >= 0) continue;
                    if (!core) {
                        l.set(u, v, 1, POLISHED_TUFF);
                        continue;
                    }
                    l.fill(u, v, 1, 2, TUFF);
                    l.set(u, v, 3, QUARTZ);
                    l.fill(u, v, 4, 16, PILLAR);
                    l.set(u, v, 17, CHISELED_QUARTZ);
                    l.set(u, v, 18, CUT);
                    l.set(u, v, 19, du == 0 && dv == 0 ? CHISELED : slab(CUT_SLAB, false));
                    if (du == 0 && dv == 0) l.set(u, v, 20, LANTERN);
                }
        for (int s : new int[] {-1, 1}) {
            // Stairs round the columns' feet and capitals, their high side against the shaft.
            for (int d = -1; d <= 1; d++) {
                l.set(s * 7 + d, -4, 3, l.stairs("smooth_quartz", "back", false));
                l.set(s * 7 + d, -4, 17, l.stairs("quartz", "back", true));
                for (int side : new int[] {-1, 1}) {
                    String toward = side > 0 ? l.dir("left") : l.dir("right");
                    l.set(s * 7 + 2 * side, -2 + d, 3, LobbyPalette.stairs("smooth_quartz", toward, false));
                    l.set(s * 7 + 2 * side, -2 + d, 17, LobbyPalette.stairs("quartz", toward, true));
                }
            }
        }
    }

    /** Long banners on the outer piers, lanterns beside the side arches and a carved panel over the middle. */
    private static void dressing(LobbyHall.Local l, int face, String side) {
        int out = face == 0 ? -1 : DEPTH + 1;
        String dir = l.dir(side);
        for (int s : new int[] {-1, 1}) {
            for (int u = 13; u <= 14; u++) for (int h = 19; h >= 7; h -= 2) l.set(s * u, out, h, banner(dir));
            l.set(s * 13, out, 21, trapdoor(dir, true, false));
            l.set(s * 14, out, 21, trapdoor(dir, true, false));
            if (face != 0) {
                l.set(s * 7, out, 9, l.stairs("smooth_quartz", "front", true));
                l.set(s * 7, out, 8, HANGING);
            }
        }
        // The attic over the cornice: a quartz-framed panel of chiseled porcelain.
        for (int u = -8; u <= 8; u++)
            for (int h = 16; h <= 22; h++) {
                boolean frame = Math.abs(u) == 8 || h == 16 || h == 22;
                int star = Math.abs(u) + Math.abs(h - 19);
                String enamel = Math.abs(u) > 4 ? "blue_concrete" : "cyan_concrete";
                l.set(
                        u,
                        face,
                        h,
                        frame ? QUARTZ : star == 2 ? GOLD : Math.abs(h - 19) == 1 && Math.abs(u) > 3 ? COPPER : enamel);
            }
        l.set(0, face, 19, SEA_LANTERN);
    }

    /** A stepped pediment over the middle with a lantern on top. */
    private static void pediment(LobbyHall.Local l) {
        for (int v = 0; v <= DEPTH; v++)
            for (int step = 0; step < 3; step++) {
                int half = 9 - 3 * step, h = ROOF + step;
                for (int u = -half; u <= half; u++) {
                    boolean face = v == 0 || v == DEPTH;
                    l.set(u, v, h, Math.abs(u) == half || face ? CUT : SMOOTH);
                }
            }
        for (int v = 0; v <= DEPTH; v += DEPTH) {
            l.set(0, v, ROOF + 3, CHISELED_QUARTZ);
            l.set(0, v, ROOF + 4, LANTERN);
        }
    }

    private LobbyGate() {}
}
