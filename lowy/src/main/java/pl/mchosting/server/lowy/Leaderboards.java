package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

/**
 * The two leaderboards on the stand, left of the tunnel's mouth when looking at it (east): the
 * best 100 by coins in four columns and the best 10 by range.
 */
final class Leaderboards {

    /** Where the boards stand: on the stand, against the wall around the tunnel's mouth. */
    private static final double BOARD_Z = Layout.PLATFORM_MAX_Z - 1.5;

    private static final double[] MONEY_COLUMNS_X = {25.5, 31.5, 37.5, 43.5};
    private static final double RANGE_X = 52.5;

    private final List<TextDisplay> moneyColumns = new ArrayList<>();
    private final List<TextDisplay> rangeBoards = new ArrayList<>();
    private List<Ranking.Entry> money = List.of();
    private List<Ranking.Entry> range = List.of();

    /** Spawns the boards of one copy of the map; the caller removes them with the map. */
    List<Entity> spawn(World world, int offsetX) {
        List<Entity> spawned = new ArrayList<>();
        double moneyMiddle = (MONEY_COLUMNS_X[0] + MONEY_COLUMNS_X[MONEY_COLUMNS_X.length - 1]) / 2;
        spawned.add(text(
                world,
                offsetX + moneyMiddle,
                Layout.STAND_Y + 8.2,
                Text.text("<gold><b>TOP 100</b></gold> <gray>• najwięcej monet ⛁"),
                2.2f,
                false));
        for (double x : MONEY_COLUMNS_X) {
            TextDisplay column = text(world, offsetX + x, Layout.STAND_Y + 1.2, Component.empty(), 0.85f, true);
            moneyColumns.add(column);
            spawned.add(column);
        }
        spawned.add(text(
                world,
                offsetX + RANGE_X,
                Layout.STAND_Y + 5.4,
                Text.text("<aqua><b>TOP 10</b></aqua>\n<gray>największy zasięg"),
                1.6f,
                false));
        TextDisplay rangeBoard = text(world, offsetX + RANGE_X, Layout.STAND_Y + 1.2, Component.empty(), 1f, true);
        rangeBoards.add(rangeBoard);
        spawned.add(rangeBoard);
        show();
        return spawned;
    }

    /** New numbers for all boards (called on the main thread). */
    void update(List<Ranking.Entry> entries) {
        money = Ranking.byMoney(entries);
        range = Ranking.byRange(entries);
        show();
    }

    void forget() {
        moneyColumns.clear();
        rangeBoards.clear();
    }

    private void show() {
        moneyColumns.removeIf(display -> !display.isValid());
        rangeBoards.removeIf(display -> !display.isValid());
        for (int i = 0; i < moneyColumns.size(); i++) {
            int column = i % MONEY_COLUMNS_X.length;
            List<String> lines = Ranking.moneyColumn(money, column * Ranking.PER_COLUMN);
            moneyColumns.get(i).text(Text.text(String.join("\n", lines), names(money)));
        }
        Component rangeText = Text.text(String.join("\n", Ranking.rangeLines(range)), names(range));
        rangeBoards.forEach(board -> board.text(rangeText));
    }

    private static TagResolver names(List<Ranking.Entry> top) {
        TagResolver.Builder resolver = TagResolver.builder();
        for (int place = 0; place < top.size(); place++) {
            resolver.resolver(Placeholder.unparsed("p" + place, top.get(place).name()));
        }
        return resolver.build();
    }

    private static TextDisplay text(World world, double x, double y, Component text, float scale, boolean left) {
        Consumer<TextDisplay> setup = display -> {
            display.setBillboard(Display.Billboard.VERTICAL);
            display.setPersistent(false);
            display.addScoreboardTag(HuntGame.SIGN_TAG);
            display.text(text);
            display.setShadowed(true);
            display.setLineWidth(400);
            display.setAlignment(left ? TextDisplay.TextAlignment.LEFT : TextDisplay.TextAlignment.CENTER);
            display.setBackgroundColor(Color.fromARGB(150, 0, 0, 0));
            display.setTransformation(new Transformation(
                    new Vector3f(), new AxisAngle4f(), new Vector3f(scale, scale, scale), new AxisAngle4f()));
        };
        return world.spawn(new Location(world, x, y, BOARD_Z), TextDisplay.class, setup);
    }
}
