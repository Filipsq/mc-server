package pl.mchosting.server.hub;

import java.util.List;
import pl.mchosting.server.api.UnderConstruction;

/**
 * The whole hub, planned without a server: a valley on one floating island with a great tree in the
 * middle, the entrances of the games in a half circle around the meadow and a climb to the top of
 * the tree. Always the same map for the same code. {@link HubWorld} puts it into the world.
 */
final class HubPlan {

    /** Height in the world of the floor players walk on (h = 0 of {@link BlockMap}); they stand one block higher. */
    static final int FLOOR_Y = 100;

    /** Where a player appears, and the way they look. */
    record Spot(double x, double y, double z, float yaw, float pitch) {}

    /** The inside of an entrance: walking into it joins the game. */
    record Gate(String gameId, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {}

    /**
     * The entrance of a game that is still being built: the middle of its first row of blocks, at the
     * height players stand on, and the way it faces. Its signs are put up by {@link SiteSigns}.
     */
    record Site(String gameId, double x, double y, double z, float yaw) {}

    /** On the terrace, looking over the bridge at the entrances and the tree. */
    static final Spot SPAWN = new Spot(0.5, FLOOR_Y + 3, -22.5, 0f, -8f);

    private final BlockMap map;
    private final Scene scene;
    private final List<Gate> gates;
    private final List<Site> sites;

    private HubPlan(BlockMap map, Scene scene, List<Gate> gates, List<Site> sites) {
        this.map = map;
        this.scene = scene;
        this.gates = gates;
        this.sites = sites;
    }

    static HubPlan create() {
        BlockMap map = new BlockMap();
        Scene scene = new Scene();
        Frame hunters = entrance(map, Valley.HUNTERS, Side.SOUTH);
        Frame tournament = entrance(map, Valley.TOURNAMENT, Side.SOUTH);
        Frame legends = entrance(map, Valley.LEGENDS, Side.SOUTH);
        Frame forest = entrance(map, Valley.FOREST, Side.WEST);
        boolean forestClosed = UnderConstruction.includes("las");

        Valley valley = new Valley(map);
        valley.ground();
        HuntersGate.build(hunters, scene);
        TournamentGate.build(tournament, scene);
        LegendsGate.build(legends, scene);
        ForestGate.build(forest, scene, forestClosed);
        RuinGate.build(entrance(map, Valley.RUIN, Side.EAST), scene);
        WorldTree.build(map);
        valley.furnish(scene);
        Climb.build(map, scene);
        scene.label(new Vec(0, 38.5, 24), Scene.gradient("mchosting.pl", "#f4ffc0", "#8dffc0"), 11, 180f, false);
        Paint.finish(map);
        valley.plant();
        Paint.connect(map);

        List<Gate> gates = List.of(
                gate("lowy", hunters, 5),
                gate("smecz", tournament, 4),
                gate("legendy", legends, 5),
                gate("las", forest, 5));
        List<Site> sites = forestClosed ? List.of(site("las", forest)) : List.of();
        return new HubPlan(map, scene, gates, sites);
    }

    private static Frame entrance(BlockMap map, int[] at, Side into) {
        return new Frame(map, at[0], 0, at[1], into);
    }

    /** The part of a tunnel that takes players into the game: three blocks deep, from {@code d} on. */
    private static Gate gate(String gameId, Frame l, int d) {
        int half = GateParts.HALF;
        int x0 = l.x(-half, d);
        int x1 = l.x(half, d + 2);
        int z0 = l.z(-half, d);
        int z1 = l.z(half, d + 2);
        return new Gate(
                gameId,
                Math.min(x0, x1),
                FLOOR_Y + 1,
                Math.min(z0, z1),
                Math.max(x0, x1),
                FLOOR_Y + 3,
                Math.max(z0, z1));
    }

    private static Site site(String gameId, Frame l) {
        return new Site(gameId, l.x0() + .5, FLOOR_Y + 1, l.z0() + .5, l.front().yaw());
    }

    BlockMap map() {
        return map;
    }

    Scene scene() {
        return scene;
    }

    List<Gate> gates() {
        return gates;
    }

    List<Site> sites() {
        return sites;
    }
}
