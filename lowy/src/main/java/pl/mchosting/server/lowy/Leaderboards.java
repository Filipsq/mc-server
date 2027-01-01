package pl.mchosting.server.lowy;

import com.destroystokyo.paper.profile.ProfileProperty;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

/**
 * The leaderboard square (see {@link PlazaDecor}): the best 25 by coins and the best 10 by range on
 * framed boards, and the top 3 by coins on the podium, as figures with the players' own skins.
 */
final class Leaderboards {

    /** Texts sit just in front of the boards and face north, towards the square. */
    private static final double TEXT_Z = PlazaDecor.BOARD_Z - 0.12;
    /** Facing north. */
    private static Location onArc(World world, int offset, double x, double y, double z) {
        double column = x - PlazaDecor.WING_CENTER - 0.5;
        int bay = column < -5 ? 0 : column > 5 ? 2 : 1;
        PlazaArc arc = PlazaArc.bay(bay);
        Point point = arc.at(1, column - (bay - 1) * PlazaDecor.WING_STEP, y, z - 3.5);
        return new Location(world, offset + point.x(), y, point.z(), arc.yaw(1), 0);
    }

    private static final int PODIUM_PLACES = Ranking.PODIUM_PLACES;
    /** A nick the game can look a skin up by. */
    private static final String VALID_NAME = "[A-Za-z0-9_]{1,16}";

    /** One place on the podium: its label and the figure standing there (none while empty). */
    private static final class Spot {
        final int place;
        final Location at;
        final TextDisplay label;
        Mannequin figure;
        ResolvableProfile shown;

        Spot(int place, Location at, TextDisplay label) {
            this.place = place;
            this.at = at;
            this.label = label;
        }
    }

    private final List<TextDisplay> moneyColumns = new ArrayList<>();
    private final List<TextDisplay> rangeBoards = new ArrayList<>();
    private final List<Spot> spots = new ArrayList<>();
    private List<Ranking.Entry> money = List.of();
    private List<Ranking.Entry> range = List.of();
    /** The saved skin of a player, for figures of players who are not online. */
    private final Function<UUID, Optional<HunterStore.Skin>> savedSkins;

    Leaderboards(Function<UUID, Optional<HunterStore.Skin>> savedSkins) {
        this.savedSkins = savedSkins;
    }

    /** Spawns the boards of one copy of the map; the caller removes them with the map. */
    List<Entity> spawn(World world, int offsetX) {
        List<Entity> spawned = new ArrayList<>();
        int y = Layout.STAND_Y;
        double moneyX = (PlazaDecor.MONEY_MIN_X + PlazaDecor.MONEY_MAX_X + 1) / 2.0;
        double rangeX = (PlazaDecor.RANGE_MIN_X + PlazaDecor.RANGE_MAX_X + 1) / 2.0;
        spawned.add(board(
                world,
                offsetX,
                moneyX,
                y + PlazaDecor.MONEY_TOP - 2.4,
                Text.text("<gold><b>TOP 25</b></gold>\n<gray>najwięcej monet ⛁"),
                1.3f,
                false));
        TextDisplay column = board(world, offsetX, moneyX, y + 2.1, Component.empty(), 0.8f, true);
        moneyColumns.add(column);
        spawned.add(column);
        spawned.add(board(
                world,
                offsetX,
                rangeX,
                y + PlazaDecor.RANGE_TOP - 2.4,
                Text.text("<aqua><b>TOP 10</b></aqua>\n<gray>największy zasięg"),
                1.2f,
                false));
        TextDisplay rangeBoard = board(world, offsetX, rangeX, y + 2.1, Component.empty(), 0.95f, true);
        rangeBoards.add(rangeBoard);
        spawned.add(rangeBoard);

        double archMiddle = PlazaDecor.PODIUM_MIN_X + 4.5;
        // On the crown, above the names of the winners, and clear of its blocks, which stand at an angle.
        TextDisplay title = boardAt(
                world,
                offsetX,
                archMiddle,
                y + 9.35,
                PlazaDecor.WALL_Z - 0.85,
                Text.text("<gold><b>NAJLEPSI ŁOWCY</b>"),
                1.6f,
                false);
        title.setBackgroundColor(Color.fromARGB(225, 38, 25, 16));
        spawned.add(title);
        for (int place = 0; place < PODIUM_PLACES; place++) {
            double x = PlazaDecor.stepX(place);
            double top = y + 1 + PlazaDecor.stepHeight(place);
            spawned.add(number(world, offsetX, x, y + 1 + PlazaDecor.stepHeight(place) / 2.0 - 0.4, place));
            TextDisplay label = floating(world, onArc(world, offsetX, x, top + 2.15, PlazaDecor.stepZ()));
            spawned.add(label);
            spots.add(new Spot(place, onArc(world, offsetX, x, top, PlazaDecor.stepZ()), label));
        }
        show();
        return spawned;
    }

    /** New numbers for all boards (called on the main thread). */
    void update(List<Ranking.Entry> entries) {
        updateTop(Ranking.byMoney(entries), Ranking.byRange(entries));
    }

    void updateTop(List<Ranking.Entry> coins, List<Ranking.Entry> ranges) {
        money = coins;
        range = ranges;
        show();
    }

    /** The map is going away: forget the boards and remove the figures. */
    void forget() {
        moneyColumns.clear();
        rangeBoards.clear();
        for (Spot spot : spots) {
            if (spot.figure != null) {
                spot.figure.remove();
            }
        }
        spots.clear();
    }

    private void show() {
        moneyColumns.removeIf(display -> !display.isValid());
        rangeBoards.removeIf(display -> !display.isValid());
        spots.removeIf(spot -> !spot.label.isValid());
        Component moneyText = Text.text(String.join("\n", Ranking.moneyColumn(money, 0)), names(money));
        moneyColumns.forEach(board -> board.text(moneyText));
        Component rangeText = Text.text(String.join("\n", Ranking.rangeLines(range)), names(range));
        rangeBoards.forEach(board -> board.text(rangeText));
        spots.forEach(this::showSpot);
    }

    private void showSpot(Spot spot) {
        if (spot.place >= money.size()) {
            if (spot.figure != null) {
                spot.figure.remove();
                spot.figure = null;
                spot.shown = null;
            }
            spot.label.text(Text.text(placeColor(spot.place) + "<b>#" + (spot.place + 1) + "</b>\n<dark_gray>wolne"));
            return;
        }
        Ranking.Entry entry = money.get(spot.place);
        spot.label.text(Text.text(
                placeColor(spot.place) + "<b>#" + (spot.place + 1) + "</b> <white><name></white>\n<gold>"
                        + Money.format(entry.money()),
                Placeholder.unparsed("name", entry.name())));
        if (spot.figure == null || !spot.figure.isValid()) {
            spot.figure = figure(spot.at);
            spot.shown = null;
        }
        // Offline-mode UUIDs cannot resolve Mojang skins. Prefer the live profile (including
        // server-applied skins), then the skin kept in the player's save (so the figure stays the
        // same after they log out), then let Paper resolve a Java account by its saved name.
        var online = org.bukkit.Bukkit.getPlayer(entry.playerId());
        var profile = online == null ? null : online.getPlayerProfile();
        Optional<HunterStore.Skin> saved = savedSkins.apply(entry.playerId());
        boolean named = entry.name() != null && entry.name().matches(VALID_NAME);
        ResolvableProfile skin;
        if (profile != null && profile.hasTextures()) {
            skin = ResolvableProfile.resolvableProfile(profile);
        } else if (saved.isPresent()) {
            ResolvableProfile.Builder builder = ResolvableProfile.resolvableProfile()
                    .uuid(entry.playerId())
                    .addProperty(new ProfileProperty(
                            "textures", saved.get().value(), saved.get().signature()));
            skin = (named ? builder.name(entry.name()) : builder).build();
        } else if (named) {
            skin = ResolvableProfile.resolvableProfile().name(entry.name()).build();
        } else {
            skin = ResolvableProfile.resolvableProfile().uuid(entry.playerId()).build();
        }
        if (!Objects.equals(spot.shown, skin)) {
            spot.figure.setProfile(skin);
            spot.shown = skin;
        }
    }

    private static Mannequin figure(Location at) {
        return at.getWorld().spawn(at, Mannequin.class, mannequin -> {
            mannequin.setPersistent(false);
            mannequin.addScoreboardTag(HuntGame.SIGN_TAG);
            mannequin.setInvulnerable(true);
            mannequin.setGravity(false);
            mannequin.setImmovable(true);
            mannequin.setCollidable(false);
            mannequin.setSilent(true);
            mannequin.setDescription(null);
            mannequin.setRotation(at.getYaw(), 0f);
        });
    }

    private static String placeColor(int place) {
        return switch (place) {
            case 0 -> "<color:#ffd700>";
            case 1 -> "<color:#d8d8d8>";
            default -> "<color:#cd7f32>";
        };
    }

    private static TagResolver names(List<Ranking.Entry> top) {
        TagResolver.Builder resolver = TagResolver.builder();
        for (int place = 0; place < top.size(); place++) {
            resolver.resolver(Placeholder.unparsed("p" + place, top.get(place).name()));
        }
        return resolver.build();
    }

    /** A text stuck to a board, facing the square. */
    private static TextDisplay board(
            World world, int offset, double x, double y, Component text, float scale, boolean left) {
        return boardAt(world, offset, x, y, TEXT_Z, text, scale, left);
    }

    private static TextDisplay boardAt(
            World world, int offset, double x, double y, double z, Component text, float scale, boolean left) {
        Location at = onArc(world, offset, x, y, z);
        Consumer<TextDisplay> setup = display -> {
            display.setBillboard(Display.Billboard.FIXED);
            display.setRotation(at.getYaw(), 0f);
            display.setPersistent(false);
            display.addScoreboardTag(HuntGame.SIGN_TAG);
            display.text(text);
            display.setShadowed(true);
            display.setLineWidth(400);
            display.setAlignment(left ? TextDisplay.TextAlignment.LEFT : TextDisplay.TextAlignment.CENTER);
            display.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            display.setTransformation(new Transformation(
                    new Vector3f(), new AxisAngle4f(), new Vector3f(scale, scale, scale), new AxisAngle4f()));
        };
        return world.spawn(at, TextDisplay.class, setup);
    }

    /** The big place number on the front of a podium step. */
    private static TextDisplay number(World world, int offset, double x, double y, int place) {
        Location at = onArc(world, offset, x, y, PlazaDecor.PODIUM_MIN_Z - 0.45);
        Consumer<TextDisplay> setup = display -> {
            display.setBillboard(Display.Billboard.FIXED);
            display.setRotation(at.getYaw(), 0f);
            display.setPersistent(false);
            display.addScoreboardTag(HuntGame.SIGN_TAG);
            display.text(Text.text(placeColor(place) + "<b>" + (place + 1)));
            display.setShadowed(true);
            display.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            display.setTransformation(
                    new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(3f, 3f, 3f), new AxisAngle4f()));
        };
        return world.spawn(at, TextDisplay.class, setup);
    }

    /** The name over a figure, turning to every player. */
    private static TextDisplay floating(World world, Location at) {
        return world.spawn(at, TextDisplay.class, display -> {
            display.setBillboard(Display.Billboard.VERTICAL);
            display.setPersistent(false);
            display.addScoreboardTag(HuntGame.SIGN_TAG);
            display.setShadowed(true);
            display.setAlignment(TextDisplay.TextAlignment.CENTER);
            display.setBackgroundColor(Color.fromARGB(110, 0, 0, 0));
        });
    }
}
