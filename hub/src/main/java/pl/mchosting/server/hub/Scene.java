package pl.mchosting.server.hub;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Everything in the hub that is not a block: signs, floating models and the people players can
 * click. Coordinates are those of the world. Put up by {@link SceneStage}.
 */
final class Scene {

    /** The range of what is seen from the other end of the island. */
    static final float FAR = 4;

    /**
     * A floating text.
     *
     * @param text MiniMessage written by us, never with player text in it
     * @param yaw where it faces, or null to turn to every player
     * @param plate whether it has a dark plate behind it
     * @param topic whose numbers it shows ({@link #PLAYERS} and a game id, {@link #RECORDS}), or ""
     * @param nearer blocks it floats from its place towards whoever reads it, only when it turns to every player; it then
     *     turns only left and right, so that looking up does not bring it down into what is under it
     */
    record Label(
            double x,
            double y,
            double z,
            String text,
            float scale,
            Float yaw,
            boolean plate,
            String topic,
            float nearer) {

        Label(double x, double y, double z, String text, float scale, Float yaw, boolean plate, String topic) {
            this(x, y, z, text, scale, yaw, plate, topic, 0);
        }
    }

    /**
     * How a model moves.
     *
     * @param turnTicks time of one full turn, negative to turn the other way, 0 to look where it looks
     * @param radius blocks it goes around its place while it turns, its north end first; 0 to turn on the spot
     * @param swell blocks it goes up and down, like a boat on the water
     */
    record Motion(int turnTicks, double radius, double swell) {

        static final Motion STILL = new Motion(0, 0, 0);

        static Motion turning(int ticks) {
            return new Motion(ticks, 0, 0);
        }
    }

    /** Where a model is at one moment and where its south side looks. */
    record Pose(double x, double y, double z, float yaw) {}

    /**
     * A model of the resource pack. Its place is the middle of what it does.
     *
     * @param range how far it is seen, 1 is 64 blocks
     */
    record Model(String item, double x, double y, double z, float scale, float yaw, Motion motion, float range) {

        /** The time of one wave under a boat. */
        private static final double WAVE_TICKS = 100;

        Pose after(long ticks) {
            int turn = motion.turnTicks();
            double now = turn == 0 ? yaw : yaw + 360.0 * Math.floorMod(ticks, Math.abs(turn)) / turn;
            // A quarter of the circle behind the way it looks, or a fish would not swim along the circle.
            double around = Math.toRadians(now + 90 * Integer.signum(turn));
            double up = motion.swell() * Math.sin(2 * Math.PI * ticks / WAVE_TICKS);
            return new Pose(
                    x - Math.sin(around) * motion.radius(), y + up, z + Math.cos(around) * motion.radius(), (float)
                            now);
        }
    }

    /** What somebody in the hub does for a player who clicks them. */
    enum Errand {
        /** Takes the player into {@link Host#gameId}, like its tunnel. */
        JOIN_GAME,
        GAME_MENU,
        SHOP,
        COURSES
    }

    /**
     * Somebody who stands in the hub.
     *
     * @param line what stands under the name
     * @param colour of the name, #RRGGBB
     * @param figure name for {@code Figures}, for example "legendy/herold"
     * @param without parts of the figure that are left out
     */
    record Host(
            String name,
            String line,
            String colour,
            String figure,
            Set<String> without,
            double x,
            double y,
            double z,
            float yaw,
            Errand errand,
            String gameId) {

        /** Free room between the highest place the figure reaches and its name, so that no hat hides it from below. */
        private static final double CLEAR = .35;

        /** The ball, the rod or the brim that a figure holds out is behind its name then, not before it. */
        private static final float NEARER = 1.1f;

        private static final double NAME_OVER_LINE = .5;

        /**
         * The name and the line under it, always over everything the figure does and before it.
         *
         * @param top how high the figure reaches over its feet, in blocks
         */
        List<Label> signs(double top) {
            double over = y + top + CLEAR;
            return List.of(
                    sign(over + NAME_OVER_LINE, "<" + colour + "><b>" + name + "</b>", 1.9f),
                    sign(over, "<white>" + line, 1.15f));
        }

        private Label sign(double over, String text, float scale) {
            return new Label(x, over, z, text, scale, null, true, "", NEARER);
        }
    }

    /** Topic of a label that shows how many players are in the game whose id follows. */
    static final String PLAYERS = "players:";

    /** Topic of the board with the best times of the climb. */
    static final String RECORDS = "records";

    static final float HOST_SCALE = 1.5f;

    private static final String GREEN = "#7dff7d";

    private final List<Label> labels = new ArrayList<>();
    private final List<Model> models = new ArrayList<>();
    private final List<Host> hosts = new ArrayList<>();

    List<Label> labels() {
        return List.copyOf(labels);
    }

    List<Model> models() {
        return List.copyOf(models);
    }

    List<Host> hosts() {
        return List.copyOf(hosts);
    }

    private static double worldY(double h) {
        return HubPlan.FLOOR_Y + h;
    }

    void label(Vec at, String text, double scale, Float yaw, boolean plate) {
        labels.add(new Label(at.x() + .5, worldY(at.h()), at.z() + .5, text, (float) scale, yaw, plate, ""));
    }

    /** The name of a game on its board, facing the visitor. */
    void title(Frame l, double h, double d, String text, double scale) {
        label(l.at(0, h, d), text, scale, l.front().yaw(), false);
    }

    /** The line under a game's name that says how many people play it. */
    void players(Frame l, double h, double d, String gameId) {
        Vec at = l.at(0, h, d);
        labels.add(new Label(
                at.x() + .5, worldY(at.h()), at.z() + .5, "", 2.5f, l.front().yaw(), true, PLAYERS + gameId));
    }

    void records(Vec at, double scale, Float yaw) {
        labels.add(new Label(at.x() + .5, worldY(at.h()), at.z() + .5, "", (float) scale, yaw, true, RECORDS));
    }

    /** A model whose south side looks to {@code yaw}, seen from the whole hub. */
    void model(String item, Vec at, double scale, double yaw, Motion motion) {
        model(item, at, scale, yaw, motion, FAR);
    }

    void model(String item, Vec at, double scale, double yaw, Motion motion, float range) {
        models.add(
                new Model(item, at.x() + .5, worldY(at.h()), at.z() + .5, (float) scale, (float) yaw, motion, range));
    }

    /** Somebody on a low stand, with their name and one line over them. */
    void host(
            Frame l,
            int u,
            int d,
            double turn,
            String stand,
            String figure,
            Set<String> without,
            Errand errand,
            String gameId,
            String name,
            String line,
            String colour) {
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                if (!Paint.solid(l.get(u + a, 0, d + b))) {
                    l.set(u + a, 0, d + b, Paint.STONE);
                }
                l.set(u + a, 1, d + b, Paint.slab(stand));
                for (int h = 2; h <= 5; h++) {
                    l.set(u + a, h, d + b, BlockMap.AIR);
                }
            }
        }
        Vec feet = l.at(u, 1.5, d);
        float yaw = (float) (l.front().yaw() + turn);
        hosts.add(new Host(
                name,
                line,
                colour,
                figure,
                without,
                feet.x() + .5,
                worldY(feet.h()),
                feet.z() + .5,
                yaw,
                errand,
                gameId));
    }

    static String gradient(String text, String from, String to) {
        return "<gradient:" + from + ":" + to + "><b>" + text + "</b></gradient>";
    }

    /** What a {@link #players} label says. */
    static String playersText(boolean running, int players) {
        return running ? "<" + GREEN + ">Grają: <white>" + players : "<red>Gra jest teraz wyłączona";
    }
}
