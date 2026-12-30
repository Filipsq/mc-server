package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.map.MapCanvas;
import org.bukkit.map.MapCursor;
import org.bukkit.map.MapCursorCollection;
import org.bukkit.map.MapRenderer;
import org.bukkit.map.MapView;

/**
 * The treasure maps as things in the hand. The game has three of its maps for them, one for every map a player can hold,
 * and on each of them everybody sees their own ({@link TreasureArt}), with a mark where they stand.
 */
final class TreasureMaps {

    /** The torn edge, in pixels: marks stay inside of it. */
    private static final int EDGE = 8;

    private final LowiskoPlugin game;
    private final List<MapView> views = new ArrayList<>();
    private Map<Spot, byte[]> pictures = Map.of();

    TreasureMaps(LowiskoPlugin game) {
        this.game = game;
    }

    void open(World world) {
        for (int i = 0; i < Hoard.MAPS; i++) {
            MapView view = Chart.view(world, new NamespacedKey("lowisko", "skarb_" + i));
            view.addRenderer(new Painter(i));
            views.add(view);
        }
    }

    void drawn(Map<Spot, byte[]> all) {
        pictures = all;
    }

    /** The maps of the game remember a picture for everybody who ever held them, until their painter changes. */
    void forget() {
        for (int i = 0; i < views.size(); i++) {
            MapView view = views.get(i);
            List.copyOf(view.getRenderers()).forEach(view::removeRenderer);
            view.addRenderer(new Painter(i));
        }
    }

    /** One of the maps of a player, counted from 0. */
    ItemStack item(Spot spot, int number, int all) {
        ItemStack item = ItemStack.of(Material.FILLED_MAP);
        item.editMeta(MapMeta.class, meta -> {
            meta.setMapView(views.get(number));
            meta.customName(Texts.item("<#ffb35c><b>Mapa skarbu " + (number + 1) + " z " + all));
            meta.lore(List.of(
                    Texts.item("<gray>Wyspa: <white>" + spot.island().label),
                    Texts.item("<gray>Kropki prowadzą od: <white>"
                            + Trail.start(spot).from()),
                    Texts.item("<gray>Stań na krzyżyku i <yellow>klikaj prawym</yellow>, żeby kopać."),
                    Texts.item("<gray>Gdzie indziej klik pokazuje następną mapę.")));
        });
        return Chart.plain(item);
    }

    private final class Painter extends MapRenderer {

        private final int number;

        /** What everybody saw last on this map. */
        private final Map<UUID, Shown> shown = new HashMap<>();

        private record Shown(Spot spot, MapCanvas canvas) {}

        private Painter(int number) {
            super(true);
            this.number = number;
        }

        @Override
        public void render(MapView map, MapCanvas canvas, Player player) {
            Optional<Spot> spot = game.journal(player)
                    .map(journal -> journal.hoard.maps)
                    .filter(maps -> maps.size() > number)
                    .map(maps -> maps.get(number));
            if (spot.isEmpty() || !pictures.containsKey(spot.get())) {
                return;
            }
            Shown now = new Shown(spot.get(), canvas);
            if (!now.equals(shown.put(player.getUniqueId(), now))) {
                copy(pictures.get(spot.get()), canvas);
            }
            MapCursorCollection marks = new MapCursorCollection();
            marks.addCursor(mark(spot.get(), player.getLocation()));
            canvas.setCursors(marks);
        }

        // A colour of a map is only a number for the game.
        @SuppressWarnings("deprecation")
        private static void copy(byte[] picture, MapCanvas canvas) {
            for (int place = 0; place < picture.length; place++) {
                canvas.setPixel(place % TreasureArt.SIDE, place / TreasureArt.SIDE, picture[place]);
            }
        }

        /** The player where they stand, or an arrow at the edge that shows the way to the X. */
        private static MapCursor mark(Spot spot, Location at) {
            double x = (at.getX() - spot.left()) * TreasureArt.ZOOM;
            double y = (at.getZ() - spot.top()) * TreasureArt.ZOOM;
            double nearX = Math.clamp(x, EDGE, TreasureArt.SIDE - EDGE);
            double nearY = Math.clamp(y, EDGE, TreasureArt.SIDE - EDGE);
            boolean here = x == nearX && y == nearY && Sea.zone(at.getX(), at.getZ()) == spot.island();
            double toX = (spot.x() + 0.5 - spot.left()) * TreasureArt.ZOOM - nearX;
            double toY = (spot.z() + 0.5 - spot.top()) * TreasureArt.ZOOM - nearY;
            double yaw = here ? at.getYaw() : Math.toDegrees(Math.atan2(-toX, toY));
            // The game counts places in half pixels from the middle, and sixteen ways to look.
            return new MapCursor(
                    (byte) Math.round(nearX * 2 - TreasureArt.SIDE),
                    (byte) Math.round(nearY * 2 - TreasureArt.SIDE),
                    (byte) Math.floorMod(Math.round(yaw * 16 / 360), 16),
                    here ? MapCursor.Type.BLUE_MARKER : MapCursor.Type.TARGET_X,
                    true);
        }
    }
}
