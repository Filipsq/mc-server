package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Colosseum.*;
import static pl.mchosting.server.legendy.LobbyPalette.*;

/**
 * The ring wall: {@link Colosseum#BAYS} arcade bays of weathered stone, two storeys, seven blocks thick, with a walk
 * inside. Time has eaten its top: {@link #crest} says how much of it still stands at each angle. It is whole beside the
 * bastions and in the north, and never lower than the parapet of the upper walk on the outside. Ivy hangs on the face.
 */
final class LobbyWall {
    /** Length of one bay along the inner face. */
    static final double MODULE = 2 * Math.PI * WALL_INNER / BAYS;
    /** Half width of the lower and the upper arch openings, and their spring heights. */
    static final double LOW_HALF = 3.5, LOW_SPRING = 8, HIGH_HALF = 3, HIGH_SPRING = 19;
    /** Highest layer of the wall where it is whole; layers that stay standing on the inner and the outer face. */
    static final int TOP = 25, INNER_LEAST = 14, OUTER_LEAST = 17;

    static void build(LobbyCanvas c) {
        int s = WALL_RADIUS + 1;
        for (int x = -s; x <= s; x++)
            for (int z = -s; z <= s; z++) {
                double r = Math.hypot(x, z);
                if (r >= WALL_INNER && r < WALL_RADIUS && !gate(x, z)) body(c, x, z, r);
            }
        for (int k = 0; k < BAYS; k++) buttress(c, k);
        for (int k = 0; k < BAYS; k++) lanterns(c, k);
        ivy(c);
    }

    /** Angle of a block from north, positive towards east. */
    static double angle(double x, double z) {
        return Math.atan2(x, -z);
    }

    /** Distance along the inner face from the middle of the nearest arch, signed. */
    static double along(double x, double z) {
        double b = angle(x, z) / (2 * Math.PI) * BAYS;
        return (b - Math.rint(b)) * MODULE;
    }

    /** The south gate passes through the wall; its own builder shapes it. */
    static boolean gate(int x, int z) {
        return z > 0 && Math.abs(x) <= LobbyGate.HALF;
    }

    /** Highest standing layer of the wall at a block, {@code e} blocks behind the inner face. */
    static int crest(int x, int z, double e) {
        double a = angle(x, z), diagonal = Math.abs(Math.IEEEremainder(a - Math.PI / 4, Math.PI / 2));
        // 1 where the wall must be whole: beside the bastions and behind the great tree.
        double whole = Math.max(near(diagonal, 13, 6), near(Math.abs(a), 11, 6));
        double lost = Math.max(0, LobbyTexture.soft((int) (Math.sin(a) * 72), 0, (int) (Math.cos(a) * 72), 95, 15) - .3)
                * 30
                * (1 - whole);
        double ragged = lost > 1 ? LobbyGround.noise(x, z, 96) * 2.4 + (3.5 - Math.min(e, 3.5)) * .5 : 0;
        return Math.max(e >= 5 ? OUTER_LEAST : INNER_LEAST, (int) Math.round(TOP - lost - ragged));
    }

    /** 1 within {@code full} degrees of zero, falling to 0 over the next {@code fade} degrees. */
    private static double near(double angle, double full, double fade) {
        return Math.clamp(1 - (Math.toDegrees(angle) - full) / fade, 0.0, 1.0);
    }

    /**
     * Fills a column of an arch-shaped opening: air under the curve {@code spring + sqrt(half² - u²)}, a top slab where
     * the curve ends half way up a block; returns the layer of the first block above the opening.
     */
    static int arch(LobbyCanvas c, int x, int z, double u, double half, double spring, int from, String slab) {
        if (Math.abs(u) >= half) return from;
        double y = spring + Math.sqrt(half * half - u * u);
        double q = Math.rint(y * 2) / 2;
        int h = from;
        for (; h + 1 <= q; h++) c.set(x, h, z, LobbyCanvas.AIR);
        if (q - h == .5) {
            c.set(x, h, z, slab(slab, true));
            h++;
        }
        return h;
    }

    private static void body(LobbyCanvas c, int x, int z, double r) {
        double e = r - WALL_INNER, u = along(x, z), au = Math.abs(u);
        int crest = crest(x, z, e);
        c.fill(1, TOP, x, z, STONE);
        c.fill(1, 2, x, z, COBBLE);
        c.set(x, 0, z, LobbyGround.paving(x, z));
        boolean pier = au > MODULE / 2 - 1.2;
        if (e < 2) {
            ring(c, x, z, u, LOW_HALF, LOW_SPRING);
            arch(c, x, z, u, LOW_HALF, LOW_SPRING, 1, STONE_SLAB);
            ring(c, x, z, u, HIGH_HALF, HIGH_SPRING);
            arch(c, x, z, u, HIGH_HALF, HIGH_SPRING, 16, STONE_SLAB);
            if (e < 1) {
                c.set(x, 14, z, TRIM);
                if (au < HIGH_HALF && !hatcheryGallery(x, z)) c.set(x, 16, z, STONE_WALL);
            }
        } else if (e < 5) {
            String beam = Math.abs(Math.sin(angle(x, z))) > .7 ? BEAM_X : BEAM_Z;
            c.fill(1, 12, x, z, LobbyCanvas.AIR);
            c.set(x, 13, z, pier ? beam : OAK);
            c.fill(16, 22, x, z, LobbyCanvas.AIR);
            c.set(x, 23, z, pier ? beam : OAK);
            if (au > MODULE / 2 - .6 && e >= 3 && e < 4) {
                c.set(x, 1, z, light(11));
                if (crest >= 23) c.set(x, 16, z, light(11));
            }
        } else {
            arch(c, x, z, u, 2.5, 7, 3, STONE_SLAB);
            arch(c, x, z, u, 2.5, 19.5, 18, STONE_SLAB);
            if (e >= 6) c.set(x, 15, z, TRIM);
        }
        if (crest >= TOP && (e < 1 || e >= 6) && Math.floorMod((int) Math.rint(angle(x, z) * WALL_INNER), 4) < 2)
            c.set(x, TOP + 1, z, STONE);
        for (int h = crest + 1; h <= TOP; h++) c.set(x, h, z, LobbyCanvas.AIR);
        // Rubble steps on the broken edge.
        if (crest < TOP && LobbyGround.noise(x, z, 97) < .3 && !c.air(x, crest, z) && solid(c, x, crest, z))
            c.set(x, crest + 1, z, slab(STONE_SLAB, false));
    }

    private static boolean solid(LobbyCanvas c, int x, int h, int z) {
        return LobbyConnect.solid(c.get(x, h, z));
    }

    /** Dressed stones around an arch. */
    private static void ring(LobbyCanvas c, int x, int z, double u, double half, double spring) {
        if (Math.abs(u) >= half + 1) return;
        double y = spring + Math.sqrt(Math.pow(half + 1, 2) - u * u);
        for (int h = (int) spring; h < Math.rint(y); h++) c.set(x, h, z, TRIM);
    }

    /** Whether the upper arches here open onto the slope behind the eggs instead of a balustrade. */
    static boolean hatcheryGallery(double x, double z) {
        return z < 0 && Math.abs(angle(x, z)) < SECTOR - Math.toRadians(4);
    }

    private static boolean display(double a) {
        return Math.abs(Math.IEEEremainder(a, 2 * Math.PI)) < SECTOR + Math.toRadians(2);
    }

    /** A sturdy buttress on the pier after bay {@code k}, with a banner on every fourth. */
    private static void buttress(LobbyCanvas c, int k) {
        double a = (k + .5) * 2 * Math.PI / BAYS;
        int cx = (int) Math.round((WALL_INNER - .3) * Math.sin(a)),
                cz = (int) Math.round(-(WALL_INNER - .3) * Math.cos(a));
        if (gate(cx, cz) || display(a)) return;
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                int x = cx + dx, z = cz + dz;
                if (Math.hypot(x, z) >= WALL_INNER) continue;
                c.fill(1, 2, x, z, COBBLE);
                c.fill(3, 11, x, z, STONE);
                c.set(x, 12, z, stairs("stone_brick", facing(x, z), false));
            }
        if (k % 4 != 0 && k % 4 != 3) return;
        String out = facing(-Math.sin(a), Math.cos(a));
        int[] o = step(out);
        int bx = cx + 2 * o[0], bz = cz + 2 * o[1];
        if (!solid(c, bx - o[0], 10, bz - o[1])) return;
        c.set(bx, 10, bz, banner(out));
    }

    /** A lantern on a chain in the lower arches and under the walk's ceiling. */
    private static void lanterns(LobbyCanvas c, int k) {
        double a = k * 2 * Math.PI / BAYS, sin = Math.sin(a), cos = Math.cos(a);
        if (display(a)) return;
        for (double deep : new double[] {1.5, 3.5}) {
            int x = (int) Math.floor(sin * (WALL_INNER + deep)), z = (int) Math.floor(-cos * (WALL_INNER + deep));
            if (gate(x, z)) continue;
            for (int h = 12; h >= 9; h--) {
                if (!c.air(x, h, z) || !solid(c, x, h + 1, z)) continue;
                c.set(x, h, z, CHAIN);
                c.set(x, h - 1, z, HANGING);
                break;
            }
        }
    }

    /** Ivy: soft patches of leaves on the inner face, never over an opening or on the ground. */
    private static void ivy(LobbyCanvas c) {
        int s = WALL_INNER;
        for (int x = -s; x <= s; x++)
            for (int z = -s; z <= s; z++) {
                double r = Math.hypot(x, z);
                if (r < WALL_INNER - 1 || r >= WALL_INNER) continue;
                int[] out = step(facing(x, z));
                for (int h = 4; h <= TOP; h++)
                    if (c.air(x, h, z)
                            && solid(c, x + out[0], h, z + out[1])
                            && LobbyTexture.soft(x, h / 2, z, 98, 5) > .6)
                        c.set(x, h, z, LobbyGround.noise(x + h, z, 99) < .2 ? AZALEA : LEAVES);
            }
    }

    private LobbyWall() {}
}
