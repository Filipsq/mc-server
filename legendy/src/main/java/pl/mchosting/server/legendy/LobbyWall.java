package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Colosseum.*;
import static pl.mchosting.server.legendy.LobbyPalette.*;

/**
 * The ring wall: {@link Colosseum#BAYS} equal arcade modules around the circle (Fiq's wall module, 2026-12), seven
 * blocks thick. Cross-section from the square outwards: quartz columns standing out of the face, the inner arcade (two
 * blocks deep), a walkable passage on two storeys, the outer wall with smaller openings. Heights above the paving:
 *
 * <pre>
 *  1-2   tuff plinth            14-15  cornice, the gallery floor (15)   24     top cornice on dark oak brackets
 *  3     column bases (stairs)  16     balustrade in the upper arches    25     roof of the wall
 *  4-12  lower columns          17-22  upper columns                     26     balustrade, posts over the columns
 *  9-13  lower arches           19-22  upper arches                      27     caps of the posts
 * </pre>
 *
 * Every block is computed from its angle and radius, so the modules meet without gaps on the curve: openings are cut
 * radially through the wall, arch curves step in half blocks (slabs), columns are square and stand on the module's
 * pier.
 */
final class LobbyWall {
    /** Length of one module along the inner face. */
    static final double MODULE = 2 * Math.PI * WALL_INNER / BAYS;
    /** Half width of the lower and the upper arch openings, and their spring heights. */
    static final double LOW_HALF = 3.5, LOW_SPRING = 9, HIGH_HALF = 3, HIGH_SPRING = 19;

    static final int TOP = 25;

    static void build(LobbyCanvas c) {
        int s = WALL_RADIUS + 2;
        for (int x = -s; x <= s; x++)
            for (int z = -s; z <= s; z++) {
                double r = Math.hypot(x, z);
                if (r >= WALL_INNER && r < WALL_RADIUS) body(c, x, z, r);
                else if (r >= WALL_RADIUS && r < WALL_RADIUS + 1) outerFace(c, x, z);
                else if (r >= WALL_INNER - 1 && r < WALL_INNER) ledges(c, x, z);
            }
        for (int k = 0; k < BAYS; k++) column(c, k);
        for (int k = 0; k < BAYS; k++) lanterns(c, k);
    }

    /**
     * One lantern on a chain in each arch of both storeys and one under the passage's ceiling behind it, and a keystone
     * standing out of the face over each lower arch.
     */
    private static void lanterns(LobbyCanvas c, int k) {
        double a = k * 2 * Math.PI / BAYS, sin = Math.sin(a), cos = Math.cos(a);
        int ax = (int) Math.floor(sin * (WALL_INNER + 1.5)), az = (int) Math.floor(-cos * (WALL_INNER + 1.5));
        int px = (int) Math.floor(sin * (WALL_INNER + 3.5)), pz = (int) Math.floor(-cos * (WALL_INNER + 3.5));
        int kx = (int) Math.floor(sin * (WALL_INNER - .5)), kz = (int) Math.floor(-cos * (WALL_INNER - .5));
        if (gate(ax, az)) return;
        boolean hatchery = cos > 0 && Math.abs(Math.atan2(sin, cos)) < SECTOR + Math.toRadians(2);
        if (!hatchery) {
            c.set(ax, 12, az, CHAIN);
            c.set(ax, 11, az, HANGING);
            c.set(kx, 13, kz, CHISELED_QUARTZ);
            c.set(px, 12, pz, HANGING);
        }
        c.set(ax, 22, az, CHAIN);
        c.set(ax, 21, az, HANGING);
        c.set(px, 22, pz, HANGING);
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

    /** Whether the upper arches here open onto the hatchery's top terrace instead of a balustrade. */
    static boolean hatcheryGallery(double x, double z) {
        return z < 0 && Math.abs(angle(x, z)) < SECTOR - Math.toRadians(4);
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
        boolean pier = au >= LOW_HALF;
        // Solid porcelain first; the layers below carve and dress it.
        c.fill(1, TOP, x, z, SMOOTH);
        c.set(x, 0, z, SMOOTH);
        if (e < 2) innerArcade(c, x, z, u, au, e, pier);
        else if (e < 5) passage(c, x, z, u, au, e);
        else outerWall(c, x, z, u, au, e);
        // Roof: a walk of smooth porcelain slabs between two balustrades.
        c.set(x, TOP, z, e < 1 || e >= 6 ? CUT : SMOOTH);
        if (e < 1 || e >= 6) c.set(x, TOP + 1, z, PRISMARINE_WALL);
    }

    /** Two colours per quadrant give each pair of bays a luminous crest. */
    private static String enamel(int x, int z) {
        if (Math.abs(x) > Math.abs(z)) return x < 0 ? "red_concrete" : "lime_concrete";
        if (z < 0) return "light_blue_concrete";
        return x < 0 ? "blue_concrete" : "magenta_concrete";
    }

    private static void innerArcade(LobbyCanvas c, int x, int z, double u, double au, double e, boolean pier) {
        boolean face = e < 1;
        // Lower storey: tuff plinth, porcelain piers with a quartz impost, the arch with its quartz ring.
        for (int h = 1; h <= 13; h++)
            c.set(x, h, z, h <= 2 ? TUFF : face && au > 5.4 ? CUT : au > 4.1 && h > 4 ? enamel(x, z) : SMOOTH);
        if (au < LOW_HALF + 1.1 && au >= LOW_HALF) c.set(x, (int) LOW_SPRING, z, QUARTZ);
        if (au < LOW_HALF + 1) {
            double ring = LOW_SPRING + Math.sqrt(Math.pow(LOW_HALF + 1, 2) - u * u);
            for (int h = (int) LOW_SPRING; h < Math.rint(ring); h++) c.set(x, h, z, QUARTZ);
        }
        arch(c, x, z, u, LOW_HALF, LOW_SPRING, 1, QUARTZ_SLAB);
        if (au < .55) {
            c.set(x, 13, z, CHISELED_QUARTZ);
        }
        // Cornice between the storeys: two bands of cut porcelain, the gallery's floor on top.
        c.set(x, 14, z, au < .68 ? GOLD : au < 3.4 ? enamel(x, z) : CUT);
        c.set(x, 15, z, face ? COPPER : SMOOTH);
        // Upper storey: the gallery's arches, a balustrade in front of the walk.
        for (int h = 16; h <= 24; h++) c.set(x, h, z, face && au > 5.4 ? CUT : au > 3.8 ? enamel(x, z) : SMOOTH);
        if (au < HIGH_HALF + 1) {
            double ring = HIGH_SPRING + Math.sqrt(Math.pow(HIGH_HALF + 1, 2) - u * u);
            for (int h = (int) HIGH_SPRING; h < Math.rint(ring); h++) c.set(x, h, z, QUARTZ);
        }
        if (au < HIGH_HALF + 1.1 && au >= HIGH_HALF) c.set(x, (int) HIGH_SPRING, z, QUARTZ);
        arch(c, x, z, u, HIGH_HALF, HIGH_SPRING, 16, QUARTZ_SLAB);
        if (au < HIGH_HALF && face && !hatcheryGallery(x, z)) c.set(x, 16, z, PRISMARINE_WALL);
        if (au < .55) {
            c.set(x, 23, z, CHISELED_QUARTZ);
        }
        c.set(x, 24, z, au < 1 ? SEA_LANTERN : CUT);
    }

    /** The walk inside the wall: ground arcade and upper gallery, dark oak ceilings with beams over the piers. */
    private static void passage(LobbyCanvas c, int x, int z, double u, double au, double e) {
        c.set(x, 0, z, SMOOTH);
        for (int h = 1; h <= 12; h++) c.set(x, h, z, LobbyCanvas.AIR);
        String beam = Math.abs(Math.sin(angle(x, z))) > .7 ? BEAM_X : BEAM_Z;
        c.set(x, 13, z, au > MODULE / 2 - 1.2 ? beam : OAK);
        c.set(x, 14, z, SMOOTH);
        c.set(x, 15, z, au > MODULE / 2 - 1.2 ? CUT : SMOOTH);
        for (int h = 16; h <= 22; h++) c.set(x, h, z, LobbyCanvas.AIR);
        c.set(x, 23, z, au > MODULE / 2 - 1.2 ? beam : OAK);
        // Light under the walk's floor keeps the passages bright without visible lamps.
        if (au > MODULE / 2 - .6 && e >= 3 && e < 4) {
            c.set(x, 1, z, light(11));
            c.set(x, 16, z, light(11));
        }
    }

    /** Outer wall: smaller arched windows with a parapet, so nobody steps out. */
    private static void outerWall(LobbyCanvas c, int x, int z, double u, double au, double e) {
        boolean face = e >= 6;
        for (int h = 1; h <= 24; h++)
            c.set(
                    x,
                    h,
                    z,
                    h <= 3 ? TUFF : face && (h == 14 || h == 15) ? CUT : au > 3 && au < 5 ? enamel(x, z) : SMOOTH);
        if (gate(x, z)) return;
        int top = arch(c, x, z, u * 1.05, 2.5, 7, 2, SMOOTH_SLAB);
        if (au < 2.5) {
            c.set(x, 1, z, face ? TUFF : SMOOTH);
            c.set(x, 2, z, face ? PRISMARINE_WALL : LobbyCanvas.AIR);
            if (au < .55 && face) c.set(x, top, z, CHISELED);
        }
        int high = arch(c, x, z, u * 1.05, 2.5, 19.5, 17, SMOOTH_SLAB);
        if (au < 2.5) {
            c.set(x, 16, z, face ? PRISMARINE_WALL : LobbyCanvas.AIR);
            if (au < .55 && face) c.set(x, high, z, CHISELED);
        }
    }

    /** The south gate passes through the wall; its own builder shapes it. */
    static boolean gate(int x, int z) {
        return z > 0 && Math.abs(x) <= LobbyGate.HALF;
    }

    /** Outer face: pilasters between the windows, a dark plinth and cornice ledges. */
    private static void outerFace(LobbyCanvas c, int x, int z) {
        double au = Math.abs(along(x, z));
        c.fill(1, 3, x, z, TUFF);
        c.set(x, 0, z, POLISHED_TUFF);
        if (au > MODULE / 2 - 1.6) {
            for (int h = 4; h <= 24; h++) c.set(x, h, z, h % 10 == 4 ? GOLD : au > MODULE / 2 - .65 ? COPPER : CUT);
            c.set(x, TOP, z, CUT);
        }
        c.set(x, 14, z, slab(CUT_SLAB, true));
        c.set(x, 24, z, slab(CUT_SLAB, true));
    }

    /** One block in front of the inner face: the cornices stand out over the square. */
    private static void ledges(LobbyCanvas c, int x, int z) {
        double au = Math.abs(along(x, z));
        String outward = facing(x, z);
        c.set(x, 14, z, slab(SMOOTH_SLAB, true));
        c.set(x, 24, z, CUT);
        // Dark oak brackets under the top cornice, two to each arch.
        if (Math.abs(au - 2.2) < .5 || Math.abs(au - 4.6) < .5) c.set(x, 23, z, stairs("dark_oak", outward, true));
        // Small brackets of porcelain under the lower cornice.
        if (Math.abs(au - 1.5) < .5 || Math.abs(au - 4.8) < .5) c.set(x, 13, z, stairs("smooth_quartz", outward, true));
    }

    /**
     * A quartz column on the pier after arch {@code k}: tuff plinth, porcelain base, quartz pillar and capital, the
     * cornice breaking forward round it, and again on the upper storey. Square in the world grid, it stands half out of
     * the wall's face.
     */
    private static void column(LobbyCanvas c, int k) {
        double a = (k + .5) * 2 * Math.PI / BAYS;
        int cx = (int) Math.round((WALL_INNER - .6) * Math.sin(a)),
                cz = (int) Math.round(-(WALL_INNER - .6) * Math.cos(a));
        if (gate(cx, cz)) return;
        boolean hatchery = cz < 0 && Math.abs(a > Math.PI ? a - 2 * Math.PI : a) < SECTOR + Math.toRadians(2);
        String out = facing(-Math.sin(a), Math.cos(a)); // towards the square
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) {
                int x = cx + dx, z = cz + dz;
                double r = Math.hypot(x, z);
                boolean core = Math.abs(dx) <= 1 && Math.abs(dz) <= 1;
                boolean front = r < WALL_INNER; // in front of the face, where the ring of mouldings shows
                String toward = facing(-dx, -dz);
                if (!core && !front) continue;
                if (!hatchery) {
                    c.fill(1, 2, x, z, core ? TUFF : POLISHED_TUFF);
                    c.set(x, 3, z, core ? QUARTZ : stairs("smooth_quartz", toward, false));
                    if (core) {
                        c.fill(4, 12, x, z, PILLAR);
                        c.set(x, 5, z, COPPER);
                        c.set(x, 11, z, GOLD);
                    }
                    c.set(x, 13, z, core ? CHISELED_QUARTZ : stairs("quartz", toward, true));
                    c.set(x, 14, z, core ? SMOOTH : slab(SMOOTH_SLAB, true));
                }
                c.set(x, 15, z, CUT);
                c.set(x, 16, z, core ? QUARTZ : stairs("smooth_quartz", toward, false));
                if (core) {
                    c.fill(17, 22, x, z, PILLAR);
                    c.set(x, 18, z, COPPER);
                    c.set(x, 22, z, GOLD);
                }
                c.set(x, 23, z, core ? CHISELED_QUARTZ : stairs("quartz", toward, true));
                c.set(x, 24, z, CUT);
                if (core) {
                    c.set(x, 25, z, CUT);
                    c.set(x, 26, z, dx == 0 && dz == 0 ? SEA_LANTERN : COPPER);
                    if (dx == 0 && dz == 0) c.set(x, 27, z, slab(SMOOTH_SLAB, false));
                } else if (front) c.set(x, 25, z, slab(CUT_SLAB, false));
            }
        // A pair of long cyan banners on every fourth column, under the upper capital.
        if (k % 4 == 1 || k % 4 == 2) return;
        int[] o = step(out);
        int bx = cx + 2 * o[0], bz = cz + 2 * o[1];
        if (hatchery && Math.hypot(bx, bz) < WALL_INNER) {
            c.set(bx, 21, bz, banner(out));
            c.set(bx, 19, bz, banner(out));
            return;
        }
        c.set(bx, 21, bz, banner(out));
        c.set(bx, 19, bz, banner(out));
        c.set(bx, 11, bz, banner(out));
        c.set(bx, 9, bz, banner(out));
    }

    /** Cardinal direction from the middle of the square out through a block. */
    static String facing(double x, double z) {
        return LobbyPalette.facing(x, z);
    }

    private LobbyWall() {}
}
