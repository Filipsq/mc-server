package pl.mchosting.server.hub;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Everything in the hub that is not a block: signs, floating models and the people players can
 * click. Coordinates are those of the world. Put up by {@link SceneStage}.
 */
final class Scene {

    /**
     * A floating text.
     *
     * @param text MiniMessage written by us, never with player text in it
     * @param yaw where it faces, or null to turn to every player
     * @param plate whether it has a dark plate behind it
     * @param topic whose numbers it shows ({@link #PLAYERS} and a game id, {@link #RECORDS}), or ""
     */
    record Label(double x, double y, double z, String text, float scale, Float yaw, boolean plate, String topic) {}

    /** A model of the resource pack; {@code turnTicks} is the time of one full turn, 0 to stand still. */
    record Model(String item, double x, double y, double z, float scale, float yaw, int turnTicks) {}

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
     * @param figure name for {@code Figures}, for example "legendy/herold"
     * @param without parts of the figure that are left out
     * @param height blocks from the feet to the top of the head
     */
    record Host(
            String name,
            String figure,
            Set<String> without,
            double x,
            double y,
            double z,
            float yaw,
            double height,
            Errand errand,
            String gameId) {}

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

    void model(String item, Vec at, double scale, double yaw, int turnTicks) {
        models.add(new Model(item, at.x() + .5, worldY(at.h()), at.z() + .5, (float) scale, (float) yaw, turnTicks));
    }

    /** Somebody on a low stand, with their name and one line over the head. */
    void host(
            Frame l,
            int u,
            int d,
            double turn,
            String stand,
            String figure,
            Set<String> without,
            double height,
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
                name, figure, without, feet.x() + .5, worldY(feet.h()), feet.z() + .5, yaw, height, errand, gameId));
        Vec over = l.at(u, 1.5 + height + .35, d);
        label(over.plus(0, .5, 0), "<" + colour + "><b>" + name + "</b>", 1.9, null, true);
        label(over, "<white>" + line, 1.15, null, true);
    }

    static String gradient(String text, String from, String to) {
        return "<gradient:" + from + ":" + to + "><b>" + text + "</b></gradient>";
    }

    /** What a {@link #players} label says. */
    static String playersText(boolean running, int players) {
        return running ? "<" + GREEN + ">Grają: <white>" + players : "<red>Gra jest teraz wyłączona";
    }
}
