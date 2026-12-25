package pl.mchosting.server.legendy;

import org.joml.Vector3f;

/**
 * The open ground where a boss with a fight of his own is met. Each belongs to one region and has the shape his way of
 * fighting asks for. Coordinates are local to the middle of the room, x east and z south. Pure math.
 */
enum Lair {
    /** Skeld's: a broad shelf that ends in the north at an abyss; he hangs on its edge and leans over it. */
    SHELF("smok", 2, 21.5, -10.5, 15.5, 10) {
        @Override
        double edge(double x, double z) {
            // The corners are rounder far from the abyss than beside it.
            double middle = (north + south) / 2, half = (south - north) / 2, corner = z > middle ? 8 : 3;
            double qx = Math.abs(x) - (side - corner), qz = Math.abs(z - middle) - (half - corner);
            return Math.hypot(Math.max(qx, 0), Math.max(qz, 0)) + Math.min(Math.max(qx, qz), 0) - corner;
        }
    },
    /** The goblin king's: the round yard of his war camp, in which four old trunks stand. */
    CAMP("krol", 0, 20.5, -20.5, 20.5, 12) {
        @Override
        double wall(double x, double z) {
            return Math.hypot(x, z) - side;
        }

        @Override
        double edge(double x, double z) {
            return around(x, z, TRUNKS, TRUNK);
        }
    },
    /** Avar's: the square court of a temple of the sun with an obelisk in every quarter; its corners are cut off. */
    COURT("avar", 1, 20.5, -20.5, 20.5, 12) {
        @Override
        double wall(double x, double z) {
            double far = Math.max(Math.abs(x), Math.abs(z)) - side;
            return Math.max(far, (Math.abs(x) + Math.abs(z) - 32) / Math.sqrt(2));
        }

        @Override
        double edge(double x, double z) {
            return around(x, z, OBELISKS, OBELISK);
        }
    },
    /** The crowned crab's: the beach of a lagoon, round but for the north, where the water begins. */
    REEF("krab", 3, 20.5, -14.5, 20.5, 12) {
        @Override
        double edge(double x, double z) {
            return Math.max(Math.hypot(x, z) - side, north - z);
        }
    },
    /** The mother of spores': a round glade with six toadstools as tall as parasols. She has taken root in its middle. */
    GLADE("matka", 4, 20.5, -20.5, 20.5, 12) {
        @Override
        double wall(double x, double z) {
            return Math.hypot(x, z) - side;
        }

        @Override
        double edge(double x, double z) {
            return around(x, z, PARASOLS, STEM);
        }
    },
    /** The jade kitsune's: the courtyard of a shrine with six sides and a gate in the middle of each. */
    SHRINE("kitsune", 6, 22.5, -19.5, 19.5, 12) {
        @Override
        double edge(double x, double z) {
            return Math.max(Math.abs(z), Math.sqrt(3) / 2 * Math.abs(x) + Math.abs(z) / 2) - south;
        }
    },
    /** The guardian of the geode's: the round floor of a cavern that is the inside of a giant geode. */
    CAVERN("straznik", 7, 20.5, -20.5, 20.5, 12) {
        @Override
        double edge(double x, double z) {
            return Math.hypot(x, z) - side;
        }
    },
    /** Nox's: the floor of a temple among the stars, a star with eight points itself; a brazier stands in three of them. */
    RUINS("nox", 9, 22.5, -22.5, 22.5, 13) {
        @Override
        double wall(double x, double z) {
            double square = Math.max(Math.abs(x), Math.abs(z)), turned = (Math.abs(x) + Math.abs(z)) / Math.sqrt(2);
            return Math.min(square, turned) - STAR;
        }

        @Override
        double edge(double x, double z) {
            return around(x, z, HEARTHS, HEARTH);
        }
    },
    /** Kragor's: a horseshoe of rock around a bay of lava, in which he stands up to his waist. */
    CRATER("kragor", 5, 21, -14, 19, 12) {
        @Override
        double edge(double x, double z) {
            double rock = Math.hypot(x, z - south + side) - side, bay = BAY - Math.hypot(x, z - north);
            return Math.max(Math.max(rock, bay), north - z);
        }
    },
    /** Veyra's: the flat summit of an island high over the clouds. She sits on any side of it, or on none. */
    SUMMIT("veyra", 8, 20.5, -20.5, 20.5, 12) {
        @Override
        double edge(double x, double z) {
            return Math.hypot(x, z) - side;
        }
    };

    /** How far the bay of the crater reaches around the one who stands in it. */
    static final double BAY = 9.5;
    /** The middles of the trunks in the camp of the goblins, and how far each reaches around its own. */
    static final double[][] TRUNKS = {{-10, -7}, {10, -7}, {-10, 8}, {10, 8}};

    static final double TRUNK = 2.6;
    /** The middles of the obelisks in the court of the sun, and how far each reaches around its own. */
    static final double[][] OBELISKS = {{-8, -8}, {8, -8}, {-8, 8}, {8, 8}};

    static final double OBELISK = 2.4;
    /** The middles of the tall toadstools in the glade of the mother of spores, and how thick their stems are. */
    static final double[][] PARASOLS = {{6, -10}, {12, 0}, {6, 10}, {-6, 10}, {-12, 0}, {-6, -10}};

    static final double STEM = 1.5;

    /** How far the sides of the two squares are from the middle that make up the star of the ruins. */
    static final double STAR = 16;
    /** The middles of the braziers in the ruins, in the north, west and east, and how far each reaches around its own. */
    static final double[][] HEARTHS = {{0, -19}, {-19, 0}, {19, 0}};

    static final double HEARTH = 1.4;

    /** What the test command calls the fight here. */
    final String word;
    /** The region whose lord waits here. */
    final int region;
    /** How far the ground reaches to both sides, to the north and to the south. */
    final double side, north, south;
    /** Where the party stands when it comes in. */
    final double entry;

    Lair(String word, int region, double side, double north, double south, double entry) {
        this.word = word;
        this.region = region;
        this.side = side;
        this.north = north;
        this.south = south;
        this.entry = entry;
    }

    /** Distance from the edge of the open ground: negative on it, positive outside. */
    abstract double edge(double x, double z);

    boolean inside(double x, double z) {
        return edge(x, z) <= 0;
    }

    /** The same as {@link #edge}, whatever stands in the middle of the open ground. */
    double wall(double x, double z) {
        return edge(x, z);
    }

    /** The distance from the wall or from one of the things that stand before it, whichever is nearer. */
    final double around(double x, double z, double[][] middles, double radius) {
        double edge = wall(x, z);
        for (double[] at : middles) edge = Math.max(edge, radius - Math.hypot(x - at[0], z - at[1]));
        return edge;
    }

    /** The nearest spot to this one, or nearly, from which the wall is at least so far away. */
    final double[] within(double x, double z, double shy) {
        for (int i = 0; i < 8; i++) {
            double over = wall(x, z) + shy;
            if (over < 1e-6) break;
            double outX = wall(x + .01, z) - wall(x - .01, z), outZ = wall(x, z + .01) - wall(x, z - .01);
            double far = Math.max(1e-9, Math.hypot(outX, outZ));
            x -= outX / far * over;
            z -= outZ / far * over;
        }
        return new double[] {x, z};
    }

    /**
     * Where somebody goes who is pushed: the same way, but where that leads into the wall they go along it and a little
     * back, on the side that takes them away from whoever pushes them.
     */
    Vector3f along(double x, double z, Vector3f way, double fromX, double fromZ) {
        if (edge(x + way.x, z + way.z) < -.4) return way;
        Vector3f out = new Vector3f(
                (float) (edge(x + .1, z) - edge(x - .1, z)), 0, (float) (edge(x, z + .1) - edge(x, z - .1)));
        if (out.length() < 1e-3) return way;
        out.normalize();
        float far = way.length();
        Vector3f side = new Vector3f(out.z, 0, -out.x);
        double turn = side.dot(way);
        if (Math.abs(turn) < .3 * far) turn = side.x * (x - fromX) + side.z * (z - fromZ);
        if (turn < 0) side.negate();
        // In a corner the way along one wall leads into the next one: then the other way, or farther away from both.
        for (float back = .4f; back < 1; back += .4f)
            for (int i = 0; i < 2; i++, side.negate()) {
                Vector3f goes =
                        new Vector3f(side).sub(new Vector3f(out).mul(back)).normalize(far);
                if (edge(x + goes.x * .1 / far, z + goes.z * .1 / far) < edge(x, z)) return goes;
            }
        // In the middle of a nook every way leads to some wall: then the one that gets there last.
        Vector3f best = way;
        double least = Double.MAX_VALUE;
        for (int i = 0; i < 16; i++) {
            double turned = i * Math.PI / 8, after = edge(x + .1 * Math.sin(turned), z + .1 * Math.cos(turned));
            if (after >= least) continue;
            least = after;
            best = new Vector3f((float) (far * Math.sin(turned)), 0, (float) (far * Math.cos(turned)));
        }
        return best;
    }

    /** The lair of a region, or null when its lord is fought in the round arena. */
    static Lair of(int region) {
        for (Lair lair : values()) if (lair.region == region) return lair;
        return null;
    }
}
