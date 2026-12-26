package pl.mchosting.server.lowisko;

/**
 * A hollow in the rock. First everything that is dug out is marked, then it is written at once: water up to the level
 * of the sea, air above it, and a coat of paint on every block of rock that can be seen from inside.
 */
final class Hollow {

    private final Site site;
    private final int lowX;
    private final int lowY;
    private final int lowZ;
    private final boolean[][][] dug;

    Hollow(Site site, int x1, int y1, int z1, int x2, int y2, int z2) {
        this.site = site;
        lowX = x1;
        lowY = y1;
        lowZ = z1;
        dug = new boolean[x2 - x1 + 1][y2 - y1 + 1][z2 - z1 + 1];
    }

    boolean dug(int dx, int y, int dz) {
        int ax = dx - lowX;
        int ay = y - lowY;
        int az = dz - lowZ;
        return ax >= 0
                && ay >= 0
                && az >= 0
                && ax < dug.length
                && ay < dug[0].length
                && az < dug[0][0].length
                && dug[ax][ay][az];
    }

    void dig(int dx, int y1, int y2, int dz) {
        for (int y = y1; y <= y2; y++) {
            dug[dx - lowX][y - lowY][dz - lowZ] = true;
        }
    }

    void write(Site.Paint wall) {
        for (int ax = 0; ax < dug.length; ax++) {
            for (int ay = 0; ay < dug[0].length; ay++) {
                for (int az = 0; az < dug[0][0].length; az++) {
                    int dx = ax + lowX;
                    int y = ay + lowY;
                    int dz = az + lowZ;
                    if (dug[ax][ay][az]) {
                        // Under the open sky there is nothing to dig away.
                        if (y <= site.floor(dx, dz)) {
                            site.set(dx, y, dz, y <= Harbour.SEA ? "water" : "air");
                        }
                    } else if (y <= site.floor(dx, dz)
                            && (dug(dx - 1, y, dz)
                                    || dug(dx + 1, y, dz)
                                    || dug(dx, y, dz - 1)
                                    || dug(dx, y, dz + 1)
                                    || dug(dx, y - 1, dz)
                                    || dug(dx, y + 1, dz))) {
                        site.paint(dx, y, dz, wall);
                    }
                }
            }
        }
    }

    /** The first rock above a place in the hollow. */
    int roof(int dx, int y, int dz) {
        int at = y;
        while (dug(dx, at, dz)) {
            at++;
        }
        return at;
    }
}
