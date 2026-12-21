package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LobbyPalette.*;

import pl.mchosting.server.legendy.LobbyHall.Local;

/** What every building of the town is made of: gable roofs, cones, timber-framed walls, round towers and trees. */
final class LobbyCraft {
    /**
     * A gable roof over u0..u1, v0..v1 with an overhang of one block. The eaves lie at height {@code eaves} and the roof
     * climbs one block per block; the triangles under both ends are timber and plaster with a small lit window.
     *
     * @param across true when the ridge runs along u (parallel to the front), false when it runs into the building
     */
    static void gable(Local l, int u0, int u1, int v0, int v1, int eaves, Roof roof, boolean across) {
        int a0 = (across ? v0 : u0) - 1, a1 = (across ? v1 : u1) + 1;
        int b0 = (across ? u0 : v0) - 1, b1 = (across ? u1 : v1) + 1;
        for (int a = a0; a <= a1; a++) {
            int rise = Math.min(a - a0, a1 - a), h = eaves + rise;
            boolean first = a - a0 < a1 - a, ridge = a - a0 == a1 - a;
            String up = l.dir(across ? (first ? "back" : "front") : (first ? "right" : "left"));
            for (int b = b0; b <= b1; b++) {
                int u = across ? b : a, v = across ? a : b;
                if (l.radius(u, v) >= Colosseum.WALL_INNER) continue;
                int x = l.f().x(u, v), z = l.f().z(u, v);
                boolean rim = b == b0 || b == b1;
                if (rise > 0) l.set(u, v, h - 1, rim ? OAK : roof.full(x, h - 1, z));
                l.set(u, v, h, ridge ? OAK : rim ? stairs("dark_oak", up, false) : roof.stairs(x, h, z, up));
                if (ridge) l.set(u, v, h + 1, slab(OAK_SLAB, false));
                if (b != b0 + 1 && b != b1 - 1) continue;
                // The triangle of the end wall.
                for (int y = eaves; y < h - 1; y++) {
                    int middle = Math.abs(2 * a - a0 - a1);
                    boolean window = middle <= 2 && (y == eaves + 2 || y == eaves + 3) && a1 - a0 >= 10;
                    boolean beam = y == eaves || middle == 6 || middle == 0 && y > eaves + 4;
                    l.set(u, v, y, window ? WARM_GLASS : beam ? (y == eaves ? OAK : POST) : PLASTER);
                    if (window) back(l, u, v, y, across, b == b0 + 1);
                }
            }
        }
    }

    /** A light right behind a window of a gable. */
    private static void back(Local l, int u, int v, int h, boolean across, boolean near) {
        int in = near ? 1 : -1;
        l.set(u + (across ? in : 0), v + (across ? 0 : in), h, SHROOMLIGHT);
    }

    /**
     * One block of a timber-framed wall: {@code k} along the wall of {@code length} blocks, {@code h} in the storey of
     * {@code height} layers from 1. Posts every four blocks, beams below and above, lit windows between them.
     */
    static String timber(int k, int length, int h, int height, String beam) {
        if (h == 1 || h == height) return beam;
        if (k == 0 || k == length || k % 4 == 0 && k < length - 1) return POST;
        if (k % 4 == 2 && h >= 3 && h <= Math.min(4, height - 1)) return WARM_GLASS;
        return PLASTER;
    }

    /** The outside of a rectangular house: stone up to {@code low}, timber frames above, lights behind the windows. */
    static void walls(Local l, int u0, int u1, int v0, int v1, int from, int low, int top) {
        for (int u = u0; u <= u1; u++)
            for (int v = v0; v <= v1; v++) {
                boolean side = u == u0 || u == u1, end = v == v0 || v == v1;
                if (!side && !end || l.radius(u, v) >= Colosseum.WALL_INNER) continue;
                int k = end ? u - u0 : v - v0, length = end ? u1 - u0 : v1 - v0;
                for (int h = from; h <= top; h++) {
                    String block;
                    if (h <= low) {
                        boolean corner = side && end;
                        block = h <= 1 ? COBBLE : corner && h % 2 == 0 ? TRIM : STONE;
                        if (!corner && k % 4 == 2 && h == 3 && low >= 5) block = WARM_GLASS;
                    } else block = timber(k, length, h - low, top - low, side && end ? POST : beam(l, end));
                    l.set(u, v, h, block);
                    if (block.equals(WARM_GLASS))
                        l.set(u + (side ? (u == u0 ? 1 : -1) : 0), v + (side ? 0 : v == v0 ? 1 : -1), h, SHROOMLIGHT);
                }
            }
    }

    /** A log lying along the front ({@code front}) or along the side of a building. */
    static String beam(Local l, boolean front) {
        String right = l.dir("right");
        boolean x = (right.equals("east") || right.equals("west")) == front;
        return x ? BEAM_X : BEAM_Z;
    }

    /** A closed cottage without a room: stone below, one timber storey, a gable to the front and a chimney. */
    static void cottage(Local l, int half, int depth, Roof roof) {
        for (int u = -half; u <= half; u++) for (int v = 0; v <= depth; v++) l.fill(u, v, 0, 1, COBBLE);
        walls(l, -half, half, 0, depth, 1, 1, 6);
        for (int h = 1; h <= 3; h++) l.set(0, 0, h, OAK);
        for (int s : new int[] {-1, 1}) l.fill(s, 0, 1, 4, POST);
        l.set(0, 0, 4, beam(l, true));
        gable(l, -half, half, 0, depth, 6, roof, false);
        l.fill(half - 1, depth - 2, 7, 6 + half + 3, STONE);
        l.set(half - 1, depth - 2, 6 + half + 4, "campfire[facing=north,lit=true,signal_fire=false]");
        for (int s : new int[] {-1, 1}) {
            l.set(s * 2, -1, 1, "barrel[facing=up,open=false]");
            l.set(s * 3, -1, 1, "flowering_azalea");
        }
    }

    /** A round wall of masonry from h0 to h1 with a string course on top. */
    static void drum(LobbyCanvas c, double cx, double cz, double radius, int h0, int h1) {
        int reach = (int) Math.ceil(radius) + 1;
        for (int x = (int) cx - reach; x <= cx + reach; x++)
            for (int z = (int) cz - reach; z <= cz + reach; z++) {
                double r = Math.hypot(x - cx, z - cz);
                if (r >= radius) continue;
                for (int h = h0; h <= h1; h++) c.set(x, h, z, h == h1 ? TRIM : h <= 2 ? COBBLE : STONE);
            }
    }

    /** A pointed round roof: stairs climbing to a tip, {@code height} layers from h0, and a glowing knob. */
    static void cone(LobbyCanvas c, double cx, double cz, double radius, int h0, int height, Roof roof, String knob) {
        int reach = (int) Math.ceil(radius) + 1;
        for (int i = 0; i < height; i++) {
            double now = radius * (1 - (double) i / height), next = radius * (1 - (double) (i + 1) / height);
            for (int x = (int) cx - reach; x <= cx + reach; x++)
                for (int z = (int) cz - reach; z <= cz + reach; z++) {
                    double r = Math.hypot(x - cx, z - cz);
                    if (r >= Math.max(now, .6)) continue;
                    boolean step = r >= next && now > 1.6;
                    c.set(
                            x,
                            h0 + i,
                            z,
                            step ? roof.stairs(x, h0 + i, z, facing(cx - x, cz - z)) : roof.full(x, h0 + i, z));
                }
        }
        int x = (int) Math.rint(cx), z = (int) Math.rint(cz);
        c.set(x, h0 + height, z, GOLD);
        c.set(x, h0 + height + 1, z, knob);
    }

    /** A round tree standing on layer {@code ground}: trunk of {@code height}, crown of overlapping balls. */
    static void tree(LobbyCanvas c, int x, int ground, int z, int height, double crown, String log, String leaves) {
        for (int h = 1; h <= height; h++) c.set(x, ground + h, z, log);
        double[][] balls = {
            {0, crown * .3, 0, crown},
            {crown * .6, -crown * .1, crown * .3, crown * .7},
            {-crown * .6, 0, -crown * .3, crown * .72},
            {crown * .1, -crown * .05, -crown * .7, crown * .65},
            {-crown * .3, -crown * .1, crown * .65, crown * .65}
        };
        for (double[] b : balls) ball(c, x + b[0], ground + height + b[1], z + b[2], b[3], leaves);
    }

    /** A ball of leaves with a rough edge; it never replaces other blocks. */
    static void ball(LobbyCanvas c, double cx, double ch, double cz, double radius, String leaves) {
        int reach = (int) Math.ceil(radius) + 1;
        for (int x = (int) Math.floor(cx) - reach; x <= cx + reach; x++)
            for (int z = (int) Math.floor(cz) - reach; z <= cz + reach; z++)
                for (int h = (int) Math.floor(ch) - reach; h <= ch + reach; h++) {
                    double d = Math.sqrt(sq(x - cx) + sq((h - ch) * 1.25) + sq(z - cz));
                    double noise = LobbyGround.noise(x + h * 31, z - h * 17, 71);
                    if (d > radius + noise * .6 - .35 || !c.air(x, h, z)) continue;
                    boolean other = LobbyGround.noise(x - h * 13, z + h * 7, 72) < .22;
                    c.set(x, h, z, other && leaves.equals(LEAVES) ? AZALEA : leaves);
                }
    }

    private static double sq(double v) {
        return v * v;
    }

    private LobbyCraft() {}
}
