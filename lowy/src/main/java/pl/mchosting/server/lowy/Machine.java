package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;

/**
 * The machines in the side walls of the tunnel. Each stands in rooms cut into the walls of its
 * zones, at the height of the aiming camera: the player flies up to the opening and clicks. A
 * machine can be reached only by hunters whose range opens its zone.
 */
enum Machine {
    MIESZALNIK(
            "Mieszalnik",
            "#c070ff",
            "Wrzuć kilka zwierząt, wyjdzie jedno nowe",
            "DEEPSLATE_TILES",
            "PURPLE_CONCRETE",
            "MAGENTA_CONCRETE",
            "AMETHYST_BLOCK",
            new Spot(Zone.LAS, -1),
            new Spot(Zone.SZCZYTY, 1)),
    KUZNIA(
            "Kuźnia blasku",
            "#ffaa00",
            "Podnieś umaszczenie zwierzęcia o poziom",
            "POLISHED_BLACKSTONE_BRICKS",
            "BLACKSTONE",
            "GILDED_BLACKSTONE",
            "GOLD_BLOCK",
            new Spot(Zone.PUSTYNIA, 1),
            new Spot(Zone.GLEBINY, -1)),
    ZLOBEK(
            "Żłobek",
            "#6bff8f",
            "Zostaw zwierzę, a może urosnąć",
            "MOSSY_STONE_BRICKS",
            "MOSS_BLOCK",
            "MOSS_BLOCK",
            "OAK_LOG",
            new Spot(Zone.BAGNO, -1),
            new Spot(Zone.DOLINA_DUSZ, 1));

    /** Where a machine stands: the zone and the wall, -1 for the west one and 1 for the east one. */
    private record Spot(Zone zone, int side) {}

    /**
     * One room of a machine. The first of each machine is early in the tunnel and the second deep in
     * it, so hunters far away do not fly all the way back. Both rooms of a machine are the same
     * machine: the nursery keeps the same guests in both.
     *
     * @param side -1 for the west wall (on the right of a camera flying into the tunnel), 1 for the east
     */
    record Place(Machine machine, Zone zone, int side) {

        /** True if a hunter whose farthest zone is {@code farthest} can use the machine here. */
        boolean openFor(Zone farthest) {
            return farthest.compareTo(zone) >= 0;
        }

        /** The wall block column the room is cut into (map 0). */
        int wallX() {
            return side < 0 ? Layout.FIELD_MIN_X - 1 : Layout.FIELD_MAX_X + 1;
        }

        /** Middle of the opening along the tunnel. */
        int centerZ() {
            return Layout.zoneStartZ(zone) + Layout.ZONE_DEPTH / 2;
        }

        /** Block x this many blocks behind the wall (negative: into the tunnel). */
        int blockX(int depth) {
            return wallX() + side * depth;
        }

        /** A spot {@code depth} blocks behind the middle of the wall (negative: into the tunnel), map 0. */
        Point spot(double depth, double y, double alongZ) {
            return new Point(wallX() + 0.5 + side * depth, y, centerZ() + 0.5 + alongZ);
        }
    }

    /** Floor block of the rooms: one below the lowest height of the aiming camera. */
    static final int FLOOR_Y = Layout.STAND_Y - 1;
    /** Ceiling block of the rooms. */
    static final int CEILING_Y = FLOOR_Y + 9;
    /** Blocks of air from the wall to the back of a room. */
    static final int DEPTH = 7;
    /** The opening and the room reach this far to both sides of the middle (z). */
    static final int HALF_WIDTH = 4;
    /** How far from the wall the machine itself stands. */
    static final int MACHINE_DEPTH = 4;
    /** In front of the opening the tunnel is kept clear this far, so hills and huts do not hide it. */
    private static final int CLEARING = 9;
    /** The clear strip is wider and higher than the opening: the big sign over it needs the room too. */
    private static final int CLEARING_SIDE = 6;

    private static final int CLEARING_ABOVE = 8;

    private final String displayName;
    private final String color;
    private final String hint;
    private final String wall;
    private final String floor;
    private final String floorAlt;
    private final String frame;
    private final List<Place> places;

    Machine(
            String displayName,
            String color,
            String hint,
            String wall,
            String floor,
            String floorAlt,
            String frame,
            Spot... spots) {
        this.displayName = displayName;
        this.color = color;
        this.hint = hint;
        this.wall = wall;
        this.floor = floor;
        this.floorAlt = floorAlt;
        this.frame = frame;
        List<Place> rooms = new ArrayList<>();
        for (Spot spot : spots) {
            rooms.add(new Place(this, spot.zone(), spot.side()));
        }
        this.places = List.copyOf(rooms);
    }

    String displayName() {
        return displayName;
    }

    String color() {
        return color;
    }

    /** One line under the name on the sign. */
    String hint() {
        return hint;
    }

    /** The rooms of this machine, the nearest to the stand first. */
    List<Place> places() {
        return places;
    }

    /** Every room of every machine. */
    static List<Place> allPlaces() {
        List<Place> all = new ArrayList<>();
        for (Machine machine : values()) {
            all.addAll(machine.places);
        }
        return all;
    }

    /** The room, its opening, the cleared strip before it and the machine, for every machine. */
    static List<MapPlan.Placement> blocks() {
        List<MapPlan.Placement> out = new ArrayList<>();
        for (Place place : allPlaces()) {
            place.machine().room(place, out);
            place.machine().furnish(place, out);
        }
        return List.copyOf(out);
    }

    private void room(Place place, List<MapPlan.Placement> out) {
        int z0 = place.centerZ();
        for (int depth = -CLEARING; depth < 0; depth++) {
            for (int z = z0 - HALF_WIDTH - CLEARING_SIDE; z <= z0 + HALF_WIDTH + CLEARING_SIDE; z++) {
                for (int y = Layout.FIELD_Y + 1; y <= CEILING_Y + CLEARING_ABOVE; y++) {
                    out.add(new MapPlan.Placement(place.blockX(depth), y, z, "AIR"));
                }
            }
        }
        for (int depth = 0; depth <= DEPTH + 1; depth++) {
            for (int z = z0 - HALF_WIDTH - 1; z <= z0 + HALF_WIDTH + 1; z++) {
                for (int y = FLOOR_Y; y <= CEILING_Y; y++) {
                    boolean edge = Math.abs(z - z0) > HALF_WIDTH || y == FLOOR_Y || y == CEILING_Y;
                    String block;
                    if (depth == 0) {
                        block = edge ? frame : "AIR";
                    } else if (y == FLOOR_Y && !(Math.abs(z - z0) > HALF_WIDTH) && depth <= DEPTH) {
                        block = (depth + z) % 2 == 0 ? floor : floorAlt;
                    } else if (y == CEILING_Y && depth % 3 == 1 && Math.abs(z - z0) == 2) {
                        block = "SEA_LANTERN";
                    } else {
                        block = edge || depth == DEPTH + 1 ? wall : "AIR";
                    }
                    out.add(new MapPlan.Placement(place.blockX(depth), y, z, block));
                }
            }
        }
    }

    private void furnish(Place place, List<MapPlan.Placement> out) {
        int y = FLOOR_Y + 1;
        switch (this) {
            case MIESZALNIK -> {
                for (int d = -1; d <= 1; d++) {
                    for (int z = -1; z <= 1; z++) {
                        boolean middle = d == 0 && z == 0;
                        put(place, out, d, y, z, "POLISHED_DEEPSLATE");
                        put(place, out, d, y + 1, z, middle ? "CRYING_OBSIDIAN" : "PURPLE_STAINED_GLASS");
                        put(place, out, d, y + 2, z, middle ? "AMETHYST_BLOCK" : "MAGENTA_STAINED_GLASS");
                        put(place, out, d, y + 3, z, "POLISHED_DEEPSLATE");
                        if (middle) {
                            put(place, out, d, y + 4, z, "HOPPER");
                        } else if (d != 0 && z != 0) {
                            put(place, out, d, y + 4, z, "END_ROD");
                        }
                    }
                }
            }
            case KUZNIA -> {
                for (int d = -1; d <= 1; d++) {
                    for (int z = -1; z <= 1; z++) {
                        put(place, out, d, y, z, d == 0 && z == 0 ? "MAGMA_BLOCK" : "POLISHED_BLACKSTONE");
                    }
                }
                put(place, out, 0, y + 1, 0, "GOLD_BLOCK");
                put(place, out, 0, y + 2, 0, "ANVIL");
                put(place, out, 0, y + 1, -1, "BLAST_FURNACE");
                put(place, out, 0, y + 1, 1, "BLAST_FURNACE");
                put(place, out, 1, y + 1, 0, "SMITHING_TABLE");
                for (int z = -3; z <= 3; z += 6) {
                    put(place, out, 2, y, z, "MAGMA_BLOCK");
                    put(place, out, 2, y + 1, z, "SHROOMLIGHT");
                    put(place, out, -2, y, z, "GILDED_BLACKSTONE");
                    put(place, out, -2, y + 1, z, "LANTERN");
                }
            }
            case ZLOBEK -> {
                put(place, out, 0, y, 0, "HAY_BLOCK");
                put(place, out, 0, y + 1, 0, "SNIFFER_EGG");
                put(place, out, 1, y, -1, "HAY_BLOCK");
                put(place, out, 1, y + 1, -1, "LANTERN");
                put(place, out, -1, y, 1, "HAY_BLOCK");
                put(place, out, 1, y, 1, "MOSS_CARPET");
                put(place, out, -1, y, -1, "MOSS_CARPET");
                put(place, out, 0, y, 2, "TURTLE_EGG");
                for (int z = -3; z <= 3; z += 6) {
                    put(place, out, 2, y, z, "FLOWERING_AZALEA");
                    put(place, out, -2, y, z, "HAY_BLOCK");
                    put(place, out, -2, y + 1, z, "LANTERN");
                }
            }
        }
    }

    /** A block of the machine, {@code d} blocks deeper than its middle and {@code z} along the tunnel. */
    private static void put(Place place, List<MapPlan.Placement> out, int d, int y, int z, String block) {
        out.add(new MapPlan.Placement(place.blockX(MACHINE_DEPTH + d), y, place.centerZ() + z, block));
    }
}
