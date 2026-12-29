package pl.mchosting.server.lowisko;

import java.util.List;

/** Optional detours off the five trading routes. A stop has its own local frame: the fairway runs along z. */
final class Archipelago implements Isle {
    enum Shape {
        GATE,
        VILLAGE,
        LAGOON,
        FALLS,
        TEMPLE,
        WRECK,
        GORGE,
        FORGE,
        FORT,
        CAVE,
        BELLS,
        ICE,
        SKY,
        LIGHT,
        MILL
    }

    /** The middle of the crater behind the forge and how wide it is. */
    static final int CRATER_U = 22;

    static final int CRATER_V = -6;
    static final double CRATER = 3.6;

    /** The water so far around the middle of a stop is calm: it does not count as deep sea, see {@link Sea#reach}. */
    static final int CALM = 60;

    record Stop(Shape shape, String name, String hint, int x, int z, int turn) {
        int east(int u, int v) {
            return switch (turn) {
                case 1 -> -v;
                case 2 -> -u;
                case 3 -> v;
                default -> u;
            };
        }

        int wx(int u, int v) {
            return x + east(u, v);
        }

        int wz(int u, int v) {
            return z + east(v, -u);
        }

        int localX(int wx, int wz) {
            return east(wx - x, z - wz);
        }

        int localZ(int wx, int wz) {
            return east(wz - z, wx - x);
        }

        Dock dock() {
            return new Dock(
                    null,
                    wx(-11, 0) + 0.5,
                    Sea.LEVEL + 2,
                    wz(-11, 0) + 0.5,
                    90 * turn + 90,
                    x + 0.5,
                    z + 0.5,
                    90 * turn);
        }

        /** Rocks rise out of the generator itself instead of filling the plan with buried stone. */
        private int ridge(int u, int v) {
            return switch (shape) {
                case GATE -> Math.max(hill(Math.abs(u) - 21, v, 11, 11, 19), hill(u - 27, v + 9, 8, 7, 10));
                case ICE -> Math.max(hill(Math.abs(u) - 21, v, 10, 12, 19), hill(u + 27, v - 9, 7, 7, 23));
                case LAGOON ->
                    Math.max(
                            hill(Math.abs(u) - 28 + v * v / 50, v, 11, 27, 10),
                            hill(Math.abs(u) - 18, v + 21, 8, 9, u > 0 ? 16 : 12));
                case FALLS -> Math.max(hill(u + 29, v, 12, 18, 22), hill(u - 22, v + 12, 9, 12, 12));
                case GORGE ->
                    hill(
                            Math.abs(u - (int) Math.round(4 * Math.sin(v / 8.0))) - 22,
                            v,
                            10,
                            37,
                            23 + (int) (4 * Math.sin((u + v) / 4.0)));
                case CAVE -> Math.max(hill(Math.abs(u) - 22, v, 11, 21, 19), hill(u - 28, v - 8, 10, 14, 26));
                case LIGHT -> Math.max(hill(u + 24, v, 15, 16, 2), hill(u + 32, v - 9, 8, 9, 10));
                case SKY -> Math.max(hill(u + 24, v, 15, 16, 2), hill(u + 31, v + 11, 8, 9, 8));
                case MILL -> Math.max(hill(u + 24, v, 15, 16, 2), hill(u + 33, v + 2, 8, 12, 6));
                case FORT -> hill(u + 24, v, 15, 16, 2);
                case FORGE ->
                    Math.max(
                            hill(u + 24, v, 13, 14, 2),
                            Math.min(
                                    hill(u - 22, v + 6, 10, 11, 19),
                                    Math.hypot(u - CRATER_U, v - CRATER_V) < CRATER ? Sea.LEVEL + 12 : 999));
                case TEMPLE -> Math.max(hill(u + 52, v, 14, 21, 4), Math.min(Sea.LEVEL - 2, hill(u - 17, v, 7, 20, 1)));
                // The bow sits between the rocks, the rest of the hull on a bank under the water.
                case WRECK ->
                    Math.max(
                            Math.max(hill(u + 29, v + 18, 5, 6, 8), hill(u + 17, v + 20, 4, 5, 5)),
                            Math.max(
                                    hill(u + 23, v + 17, 7, 6, 1),
                                    Math.min(Sea.LEVEL - 4, hill(u + 23, v, 11, 19, 1))));
                case VILLAGE, BELLS -> NONE;
            };
        }

        /** In the four passages the rocks stand back from the landing, so that its ladder is under the open sky. */
        private boolean bay(int u, int v) {
            int rough = (int) (Harbour.noise(wx(u, v), wz(u, v), 4, 77) * 3);
            int end = shape == Shape.CAVE ? 14 : 6;
            return switch (shape) {
                case GATE, ICE, GORGE, CAVE -> u < 0 && u >= -19 - rough / 2 && v >= -6 - rough && v <= end + rough;
                default -> false;
            };
        }

        /** The highest block of the rocks. The whole length of the fairway stays open to ships. */
        int height(int u, int v) {
            int top = ridge(u, v);
            // The sloping bottom ends well below the keel.
            return Math.abs(u) <= 9
                    ? Math.min(top, Sea.LEVEL - 9)
                    : bay(u, v) ? Math.min(top, Sea.LEVEL - 4 - Math.floorMod(u * 7 + v * 3, 3)) : top;
        }

        private int hill(int dx, int dz, int width, int length, int peak) {
            if (Math.abs(dx) > width + 8 || Math.abs(dz) > length + 8) return NONE;
            double radius = Math.hypot((double) dx / width, (double) dz / length);
            double distance = radius + (Harbour.noise(x + dx, z + dz, 5, 721) - 0.5) * 0.20;
            double h = distance > 1 ? (1 - distance) * 27 : peak * Math.sqrt(1 - distance * distance);
            return Sea.LEVEL + (int) Math.floor(h);
        }
    }

    static final List<Stop> STOPS = List.of(
            new Stop(Shape.GATE, "Brama Jaskółek", "Wejdź na łuk po drabinie przy pomoście.", 183, 22, 1),
            new Stop(Shape.VILLAGE, "Osada Żaglomistrzów", "Zajrzyj pod czerwony dach na palach.", 210, 198, 0),
            new Stop(Shape.LAGOON, "Laguna Pereł", "Szukaj światła na dnie między skałami.", 115, 365, 0),
            new Stop(Shape.FALLS, "Srebrna Kurtyna", "Przejdź za wodospadem.", -68, 463, 1),
            new Stop(Shape.TEMPLE, "Schody Pływów", "Skacz po filarach do złotego ołtarza.", -259, 409, 1),
            new Stop(Shape.WRECK, "Ostatni Rejs", "Z pokładu wdrap się na bocianie gniazdo.", -478, 478, 3),
            new Stop(Shape.GORGE, "Wąwóz Popiołu", "Płynąc środkiem, wypatruj mostu.", -695, 452, 2),
            new Stop(Shape.FORGE, "Kuźnia Kotwic", "Wejdź pod ramię dźwigu.", -852, 270, 0),
            new Stop(Shape.FORT, "Bastion Przypływu", "Z blanków widać drugi brzeg.", -874, 40, 0),
            new Stop(Shape.CAVE, "Grota Przemytników", "Zejdź na kładkę pod sklepieniem.", -881, -159, 2),
            new Stop(Shape.BELLS, "Zatopiona Dzwonnica", "Wejdź do wieży pośród kolumn.", -791, -421, 1),
            new Stop(Shape.ICE, "Kły Zimy", "Przepłyń pod lodowym grzbietem.", -557, -510, 1),
            new Stop(Shape.SKY, "Oko Północy", "Wejdź na taras pod miedzianą orbitą.", -315, -534, 3),
            new Stop(Shape.LIGHT, "Latarnia Mgielna", "Po drabinie dostaniesz się pod światło.", -110, -413, 2),
            new Stop(Shape.MILL, "Wiatrak na Klifie", "Zajrzyj na galerię za skrzydłami.", 82, -191, 3));

    // One entry per chunk, including the underwater shoulders. No scan of the route per terrain column.
    private static final int SIDE = (Sea.EAST - Sea.WEST) / 16;
    private static final Stop[] COAST = new Stop[SIDE * SIDE];

    static {
        for (Stop stop : STOPS) {
            for (int x = stop.x - 64; x <= stop.x + 64; x += 16) {
                for (int z = stop.z - 64; z <= stop.z + 64; z += 16) {
                    COAST[index(x, z)] = stop;
                }
            }
        }
    }

    /** The number of the chunk of a place on the map. */
    private static int index(int x, int z) {
        return ((z - Sea.NORTH) >> 4) * SIDE + ((x - Sea.WEST) >> 4);
    }

    @Override
    public int height(int x, int z) {
        if (!Sea.inside(x, z)) return NONE;
        Stop stop = COAST[index(x, z)];
        if (stop == null) return NONE;
        return stop.height(stop.localX(x, z), stop.localZ(x, z));
    }

    @Override
    public int crust(int x, int z, int top) {
        // The cliffs are steep, so it goes down to the lowest block that shows beside the column.
        int low = Math.min(
                Math.min(Sea.floor(x - 1, z), Sea.floor(x + 1, z)), Math.min(Sea.floor(x, z - 1), Sea.floor(x, z + 1)));
        return Math.max(CRUST, top - low);
    }

    @Override
    public String ground(int x, int y, int z, int top) {
        Stop stop = COAST[index(x, z)];
        double fleck = Harbour.chance(x, z, y);
        return switch (stop.shape) {
            case ICE, SKY -> top == y && top > Sea.LEVEL ? "snow_block" : fleck < 0.24 ? "blue_ice" : "packed_ice";
            case GORGE, FORGE -> fleck < 0.3 ? "blackstone" : y % 6 == 0 ? "basalt" : "smooth_basalt";
            case LAGOON -> top < Sea.LEVEL + 2 ? "sandstone" : top == y ? "moss_block" : "calcite";
            case TEMPLE -> top != y ? "sandstone" : top > Sea.LEVEL ? "moss_block" : "sand";
            case WRECK -> Plan.rock(x, z, y);
            default -> top == y && top > Sea.LEVEL && fleck < 0.72 ? "moss_block" : Plan.rock(x, z, y);
        };
    }

    /** Whether a place lies in the calm water around a stop. */
    static boolean calm(double x, double z) {
        return STOPS.stream().anyMatch(stop -> Math.hypot(x - stop.x, z - stop.z) <= CALM);
    }

    static boolean busy(double x, double z, double distance) {
        for (Stop stop : STOPS) {
            if (Math.abs(x - stop.x) < distance + 40 && Math.abs(z - stop.z) < distance + 40) return true;
        }
        return SeaMarks.near(x, z, distance);
    }

    @Override
    public void build(Plan plan) {
        for (Stop stop : STOPS) new Outpost(plan, stop).build();
    }
}
