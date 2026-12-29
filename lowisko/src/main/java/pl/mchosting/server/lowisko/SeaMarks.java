package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;

/** Small silhouettes in the gaps. A skipper can follow them around the rim or cut back to a trading island. */
final class SeaMarks implements Isle {
    private enum Kind {
        NEEDLES(8, -3),
        RAFT(0, 0),
        CORAL(4, 0),
        BEACON(3.5, 0),
        BONES(6, 1),
        PORTAL(0, 0);

        /** The flat top of the shoal it stands on, from the middle to the edge. 0: it has none. */
        private final double wide;

        /** Blocks from the top layer of the water up to that top. */
        private final int top;

        Kind(double wide, int top) {
            this.wide = wide;
            this.top = top;
        }
    }

    private record Mark(int x, int z, Kind kind) {}

    private static final List<Mark> MARKS = route();

    /** North of here the needles are of ice. */
    private static final int NORTHERN = -350;

    /** The farthest a shoal reaches under the water. */
    private static final int SHOAL = 24;

    // One entry per chunk, so that a column of the sea asks for one mark at most.
    private static final int SIDE = (Sea.EAST - Sea.WEST) / 16;
    private static final Mark[] AROUND = new Mark[SIDE * SIDE];

    static {
        for (Mark mark : MARKS) {
            for (int x = mark.x - SHOAL; x <= mark.x + SHOAL; x += 8) {
                for (int z = mark.z - SHOAL; z <= mark.z + SHOAL; z += 8) {
                    if (mark.kind.wide > 0) {
                        AROUND[index(x, z)] = mark;
                    }
                }
            }
        }
    }

    private static int index(int x, int z) {
        return ((z - Sea.NORTH) >> 4) * SIDE + ((x - Sea.WEST) >> 4);
    }

    private static List<Mark> route() {
        List<Mark> marks = new ArrayList<>();
        List<Archipelago.Stop> stops = Archipelago.STOPS;
        for (int i = 0; i < stops.size(); i++) {
            Archipelago.Stop a = stops.get(i);
            Archipelago.Stop b = stops.get((i + 1) % stops.size());
            // Offset the silhouette from the direct line between the two jetties.
            int dx = b.x() - a.x();
            int dz = b.z() - a.z();
            double scale = 24 / Math.hypot(dx, dz);
            marks.add(new Mark(
                    (a.x() + b.x()) / 2 - (int) (dz * scale),
                    (a.z() + b.z()) / 2 + (int) (dx * scale),
                    Kind.values()[i % Kind.values().length]));
        }
        marks.addAll(List.of(
                new Mark(90, 145, Kind.RAFT),
                new Mark(23, 254, Kind.CORAL),
                new Mark(-125, 333, Kind.PORTAL),
                new Mark(-315, 327, Kind.BEACON),
                new Mark(-544, 305, Kind.BONES),
                new Mark(-759, 247, Kind.NEEDLES),
                new Mark(-754, 43, Kind.BEACON),
                new Mark(-647, -387, Kind.PORTAL),
                new Mark(-443, -395, Kind.NEEDLES),
                new Mark(-75, -268, Kind.BONES),
                new Mark(-58, -154, Kind.RAFT),
                new Mark(-253, -35, Kind.CORAL),
                new Mark(-382, -4, Kind.BEACON),
                new Mark(-484, 50, Kind.PORTAL),
                new Mark(-405, 72, Kind.BONES)));
        return List.copyOf(marks);
    }

    static boolean near(double x, double z, double distance) {
        for (Mark mark : MARKS) {
            if (Math.abs(x - mark.x) < distance + 14 && Math.abs(z - mark.z) < distance + 14) return true;
        }
        return false;
    }

    /** Whatever stands in the water stands on a shoal and not on a pole. */
    @Override
    public int height(int x, int z) {
        Mark mark = Sea.inside(x, z) ? AROUND[index(x, z)] : null;
        if (mark == null) return NONE;
        double away = Math.hypot(x - mark.x, z - mark.z) + Harbour.noise(x, z, 4, 58) * 3 - 1.5 - mark.kind.wide;
        return Sea.LEVEL + mark.kind.top - (int) Math.pow(Math.max(0, away), 1.4);
    }

    @Override
    public String ground(int x, int y, int z, int top) {
        Mark mark = AROUND[index(x, z)];
        double fleck = Harbour.chance(x, z, y);
        return switch (mark.kind) {
            case CORAL ->
                fleck < 0.3
                        ? "prismarine"
                        : fleck < 0.5
                                ? "brain_coral_block"
                                : fleck < 0.7
                                        ? "tube_coral_block"
                                        : fleck < 0.85 ? "fire_coral_block" : "horn_coral_block";
            case NEEDLES -> mark.z < NORTHERN ? "packed_ice" : fleck < 0.3 ? "tuff" : "smooth_basalt";
            case BONES -> y > top - 3 ? "sand" : "sandstone";
            default -> Plan.rock(x, z, y);
        };
    }

    @Override
    public int crust(int x, int z, int top) {
        return 8;
    }

    @Override
    public void build(Plan p) {
        int y = Sea.LEVEL;
        for (Mark m : MARKS) {
            int x = m.x;
            int z = m.z;
            switch (m.kind) {
                case RAFT -> {
                    for (int i = -3; i <= 3; i++) p.box(x + i, y, z - 4, x + i, y, z + 4, "spruce_log[axis=z]");
                    p.box(x - 3, y + 1, z - 3, x + 3, y + 1, z + 3, "spruce_planks");
                    p.box(x, y + 2, z, x, y + 9, z, "dark_oak_log");
                    for (int i = 1; i <= 4; i++)
                        p.box(x + i, y + 4, z, x + i, y + 9 - i, z, i == 1 ? "red_wool" : "white_wool");
                    p.box(x - 3, y + 2, z - 3, x - 2, y + 2, z - 2, "barrel");
                    p.set(x - 3, y + 3, z - 3, Plan.lantern(false));
                    p.pile(x, z, y - 1, "iron_chain[axis=y,waterlogged=true]");
                }
                case BEACON -> {
                    p.box(x, y, z, x, y + 9, z, "stripped_dark_oak_log");
                    for (int i = 0; i < 4; i++) {
                        p.round(x, y + i, z, 0, 3.8 - i * 0.6, "cobblestone");
                        p.round(x, y + 6 + i, z, 0, 1.1, i % 2 == 0 ? "white_concrete" : "red_concrete");
                    }
                    p.round(x, y + 10, z, 0, 2, "cut_copper");
                    p.round(x, y + 11, z, 0, 1.2, "sea_lantern");
                    p.round(x, y + 12, z, 0, 1.5, "oxidized_copper");
                }
                case CORAL -> {
                    for (int i = -4; i <= 4; i += 4) {
                        String colour = i < 0 ? "pink_wool" : i > 0 ? "cyan_wool" : "orange_wool";
                        int h = y + 8 - Math.abs(i);
                        p.box(x + i, y + 1, z, x + i, h, z, colour);
                        for (int sign : new int[] {-1, 1}) {
                            p.box(x + i, h - 2, z, x + i, h - 2, z + sign * 2, colour);
                            p.set(x + i, h - 1, z + sign * 2, "pearlescent_froglight");
                        }
                    }
                }
                case BONES -> {
                    for (int i = -6; i <= 6; i += 3) {
                        int h = y + 7 - Math.abs(i) / 2;
                        for (int s : new int[] {-1, 1}) {
                            p.pile(x + s * 4, z + i, h - 2, "bone_block");
                            p.box(x + s * 4, h - 1, z + i, x + s * 3, h - 1, z + i, "bone_block");
                            p.box(x + s * 3, h, z + i, x + s * 2, h, z + i, "bone_block");
                        }
                    }
                    // It lies on its back: the spine in the sand, the skull at the southern end.
                    p.box(x, y + 1, z - 8, x, y + 1, z + 9, "bone_block[axis=z]");
                    p.box(x - 2, y - 5, z + 9, x + 2, y + 3, z + 12, "bone_block");
                    p.box(x - 1, y - 7, z + 13, x + 1, y + 1, z + 15, "bone_block");
                    for (int s : new int[] {-1, 1}) p.set(x + s * 2, y + 2, z + 10, "black_concrete");
                }
                case NEEDLES -> {
                    for (int i = -5; i <= 5; i += 5) {
                        int h = i == 0 ? 16 : i > 0 ? 10 : 7;
                        p.pile(x + i, z - i / 2, y, "basalt");
                        for (int j = -4; j <= h; j++)
                            p.round(
                                    x + i,
                                    y + j,
                                    z - i / 2,
                                    0,
                                    0.6 + 3.0 * (h - j) / h,
                                    m.z < NORTHERN ? "packed_ice" : j % 4 == 0 ? "tuff" : "smooth_basalt");
                    }
                }
                case PORTAL -> {
                    for (int s : new int[] {-1, 1}) {
                        p.pile(x + s * 7, z, y + 12, "prismarine_bricks");
                        for (int i = Sea.floor(x + s * 7, z) - y + 1; i <= 13; i++)
                            p.round(x + s * 7, y + i, z, 0, Math.floorMod(i, 5) == 0 ? 1.8 : 1.1, "dark_prismarine");
                        p.set(x + s * 7, y + 14, z, "sea_lantern");
                        for (int i = 1; i < 7; i++) p.set(x + s * (7 - i), y + 14 + i / 2, z, "oxidized_cut_copper");
                    }
                    p.set(x, y + 17, z, "gold_block");
                }
            }
        }
    }
}
