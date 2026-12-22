package pl.mchosting.server.lowy;

import java.util.EnumMap;
import java.util.Map;

/** Which {@link Land} each zone of the tunnel is. */
final class Lands {

    /** The ground before the room of a machine is a terrace this high, one step under the room's floor. */
    static final int TERRACE = Machine.FLOOR_Y - Layout.FIELD_Y - 1;

    /** Middle of a machine's opening, from the zone's start. */
    static final int MACHINE_Z = Layout.ZONE_DEPTH / 2;

    private static final Map<Zone, Land> LANDS = new EnumMap<>(Zone.class);
    private static final Map<Zone, Integer> MACHINES = new EnumMap<>(Zone.class);
    /** Heights of the ground, worked out for a whole zone when somebody first asks. */
    private static final int[][] HEIGHTS = new int[Zone.values().length][];

    static {
        for (Zone zone : Zone.values()) LANDS.put(zone, land(zone));
        for (Machine.Place place : Machine.allPlaces()) MACHINES.put(place.zone(), place.side());
    }

    private Lands() {}

    static Land of(Zone zone) {
        return LANDS.get(zone);
    }

    private static Land land(Zone zone) {
        return switch (zone) {
            case LAKA -> new LandMeadow();
            case LAS -> new LandForest();
            case SAWANNA -> new LandSavanna();
            case PUSTYNIA -> new LandDesert();
            case DZUNGLA -> new LandJungle();
            case BAGNO -> new LandSwamp();
            case GRZYBY -> new LandMushrooms();
            case TAJGA -> new LandTaiga();
            case SZCZYTY -> new LandPeaks();
            case TUNDRA -> new LandTundra();
            case JASKINIE -> new LandCaves();
            case GLEBINY -> new LandDeep();
            case KARMAZYNOWY -> new LandCrimson();
            case WYPACZONY -> new LandWarped();
            case DOLINA_DUSZ -> new LandSouls();
            case END -> new LandEnd();
        };
    }

    /** The finished blocks of a zone. */
    static LandCanvas draw(Zone zone) {
        LandCanvas canvas = new LandCanvas(MapPlan.SEED * 31 + zone.ordinal(), machine(zone));
        of(zone).draw(canvas);
        return canvas;
    }

    /** The wall with the room of a machine: -1 west, 1 east, 0 if the zone has none. */
    static int machine(Zone zone) {
        return MACHINES.getOrDefault(zone, 0);
    }

    /** Height of the block one stands on at a place of the map, over nothing the bottom of the abyss. */
    static int groundY(Zone zone, int x, int z) {
        int side = Math.clamp(x, -LandCanvas.SIDE, LandCanvas.SIDE);
        int in = Math.clamp(z - Layout.zoneStartZ(zone), 0, LandCanvas.DEPTH - 1);
        int[] heights = HEIGHTS[zone.ordinal()];
        if (heights == null) {
            heights = new int[(2 * LandCanvas.SIDE + 1) * LandCanvas.DEPTH];
            for (int i = 0; i < heights.length; i++) {
                int at = i / LandCanvas.DEPTH - LandCanvas.SIDE;
                heights[i] = height(of(zone), machine(zone), at, i % LandCanvas.DEPTH);
            }
            HEIGHTS[zone.ordinal()] = heights;
        }
        return Layout.FIELD_Y + heights[(side + LandCanvas.SIDE) * LandCanvas.DEPTH + in];
    }

    /** Height of a land's ground, level before the room of a machine. */
    static int height(Land land, int machine, int x, int z) {
        int height = land.height(x, z);
        if (machine == 0) return height;
        double far = Math.hypot(
                Math.max(0, LandCanvas.OPEN_SIDE + 1 - x * machine), Math.max(0, Math.abs(z - MACHINE_Z) - 7));
        return (int) Math.round(Noise.mix(Math.min(height, TERRACE), height, Noise.rise(far, 0, 7)));
    }
}
