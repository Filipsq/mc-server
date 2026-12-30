package pl.mchosting.server.lowisko;

/** Keeps a big fish out of the boats: its back comes out of the water, and it leaps and poses, only where none lies over it. */
final class Clearance {

    /** What floats on the water. */
    interface Floating {

        /** Whether a place is below something, or nearer to it than so many blocks. */
        boolean above(double x, double z, double room);
    }

    /** A place around an angler: in which direction, in radians, and how far away. */
    record Place(double towards, double far) {}

    /** The most blocks it stays further away because of a boat. */
    static final double MOST = 10;

    private final GiantRig rig;
    private final Floating boats;

    /** Blocks from the middle line of its back to where a boat may be. */
    private final double room;

    Clearance(Giant giant, Floating boats) {
        this.rig = GiantRig.of(giant);
        this.boats = boats;
        this.room = 0.6 + giant.length * 0.06;
    }

    /**
     * Whether a boat lies over it.
     *
     * @param further also over so many blocks of the way ahead
     */
    boolean covered(double x, double z, double heading, double further) {
        for (double part = -rig.tail; part <= rig.nose + further; part++) {
            if (boats.above(x + Math.sin(heading) * part, z + Math.cos(heading) * part, room)) {
                return true;
            }
        }
        return false;
    }

    /**
     * How far from an angler it has to be so that no boat lies over it.
     *
     * @param towards the direction from the angler
     * @param near how far it would be without the boat
     * @param heading where its nose points
     */
    double off(double fromX, double fromZ, double towards, double near, double heading) {
        double far = near;
        while (far < near + MOST
                && covered(fromX + Math.sin(towards) * far, fromZ + Math.cos(towards) * far, heading, 0)) {
            far += 0.5;
        }
        return far;
    }

    /**
     * Where its middle belongs so that its nose is right in some direction from an angler, as near as the boats allow.
     *
     * @param towards the direction from the angler to its nose
     * @param near how far from the angler its nose is without the boat
     * @param nose blocks from its middle to its nose, seen from above
     * @param heading where its nose points
     */
    Place before(double fromX, double fromZ, double towards, double near, double nose, double heading) {
        double far = near;
        while (true) {
            double x = Math.sin(towards) * far - Math.sin(heading) * nose;
            double z = Math.cos(towards) * far - Math.cos(heading) * nose;
            if (far >= near + MOST || !covered(fromX + x, fromZ + z, heading, 0)) {
                return new Place(Math.atan2(x, z), Math.hypot(x, z));
            }
            far += 0.5;
        }
    }
}
