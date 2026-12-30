package pl.mchosting.server.lowisko;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.map.MapCanvas;
import org.bukkit.map.MapCursor;
import org.bukkit.map.MapCursorCollection;
import org.bukkit.map.MapRenderer;
import org.bukkit.map.MapView;
import org.bukkit.persistence.PersistentDataType;

/**
 * The map of the sea, which uncovers itself where a player has been. In the hand it is big, held with both hands; with
 * anything else in the hand it lies small in the other one. All players hold the same map of the game, but every one
 * sees their own {@link ChartSheet} on it. Boats and big fish are the marks of the game, with pictures of our own
 * (resourcepack/lowisko_map.py), so they move without the picture being sent again.
 */
final class Chart implements Part, Listener {

    /** Ticks between two looks at where a player is, and between two steps of clouds that move. */
    private static final int LOOK = 4;

    private static final int STEP = 2;

    /** The slot of the other hand in the inventory, and ticks until the next click on the map counts. */
    private static final int OTHER = 40;

    private static final int AGAIN = 6;

    /** How far the sonar shows big fish on the map, in blocks for every level. */
    private static final int SONAR = 130;

    /** One player with their map. */
    private static final class Page {
        private ChartSheet sheet;
        private MapCanvas canvas;
        private Location looked;

        /** Whether the small map lies in the other hand, and when that was clicked. */
        private boolean small;

        private int clicked;

        /** Islands where the player was told already that they are only a guest there. */
        private final Set<String> told = new HashSet<>();
    }

    private final LowiskoPlugin game;
    private final NamespacedKey key;
    private final List<Isle.Sight> sights = Sea.sights();
    private final Map<UUID, Page> pages = new HashMap<>();
    private MapView view;

    /** Drawn in the background after the start; until then the map stays empty. */
    private ChartArt art;

    private MapInk ink;

    Chart(LowiskoPlugin game) {
        this.game = game;
        this.key = new NamespacedKey("lowisko", "mapa");
    }

    @Override
    public void open(World world) {
        view = view(world, key);
        view.addRenderer(new Painter());
        game.getServer().getScheduler().runTaskAsynchronously(game, () -> {
            Sea sea = new Sea();
            ChartArt drawn = new ChartArt(sea);
            MapInk inks = new MapInk();
            later(() -> {
                art = drawn;
                ink = inks;
            });
            Map<Spot, byte[]> treasures = new HashMap<>();
            Spot.ALL.forEach(spot -> treasures.put(spot, TreasureArt.draw(sea, spot, inks)));
            later(() -> game.treasures().drawn(treasures));
        });
    }

    /** Back on the main thread, unless the server stops meanwhile. */
    private void later(Runnable work) {
        if (game.isEnabled()) {
            game.getServer().getScheduler().runTask(game, work);
        }
    }

    /** The game keeps every map for ever, so the same one is used again after a restart. */
    static MapView view(World world, NamespacedKey key) {
        Integer known = world.getPersistentDataContainer().get(key, PersistentDataType.INTEGER);
        MapView old = known == null ? null : map(known);
        MapView view = old != null ? old : Bukkit.createMap(world);
        world.getPersistentDataContainer().set(key, PersistentDataType.INTEGER, view.getId());
        List.copyOf(view.getRenderers()).forEach(view::removeRenderer);
        view.setTrackingPosition(false);
        view.setUnlimitedTracking(false);
        // Otherwise the game looks at the land around everybody who holds it, in every tick, for a picture nobody sees.
        view.setLocked(true);
        return view;
    }

    // Maps have no other name than their number.
    @SuppressWarnings("deprecation")
    private static MapView map(int number) {
        return Bukkit.getMap(number);
    }

    @Override
    public void join(Player player, Journal journal) {
        Page page = new Page();
        pages.put(player.getUniqueId(), page);
        player.getInventory().setItem(Hotbar.MAP, item(journal));
        hands(player, journal, page, player.getInventory().getHeldItemSlot());
    }

    @Override
    public void leave(Player player) {
        pages.remove(player.getUniqueId());
        player.getInventory().setItemInOffHand(null);
        if (pages.isEmpty()) {
            // The map of the game remembers a picture for everybody who ever held it, until its painter changes.
            List.copyOf(view.getRenderers()).forEach(view::removeRenderer);
            view.addRenderer(new Painter());
        }
    }

    /** The map of the sea for a hand; {@link Treasures} puts the maps of treasures into its place and back. */
    ItemStack item(Journal journal) {
        ItemStack item = ItemStack.of(Material.FILLED_MAP);
        item.editMeta(MapMeta.class, meta -> {
            meta.setMapView(view);
            meta.customName(Texts.item("<#ffc93c><b>Mapa morza"));
            meta.lore(List.of(
                    Texts.item("<gray>Odkrywa się tam, gdzie pływasz."),
                    Texts.item("<gray>Szukaj miejsc ze znakiem <yellow>?</yellow>."),
                    hint(journal)));
        });
        return plain(item);
    }

    /** A map without the client's own line that it is locked. */
    static ItemStack plain(ItemStack map) {
        map.setData(
                DataComponentTypes.TOOLTIP_DISPLAY,
                TooltipDisplay.tooltipDisplay().addHiddenComponents(DataComponentTypes.MAP_ID));
        return map;
    }

    /** What a click on the map in the inventory does. */
    static Component hint(Journal journal) {
        return Texts.item("<yellow>Kliknij ją w ekwipunku</yellow><gray>: "
                + (journal.chartHidden ? "wróci mała mapa po lewej" : "schowasz małą mapę po lewej"));
    }

    /**
     * Whether the small map lies in the other hand.
     *
     * @param slot what the player holds: both hands hold the big map only when the other one is empty
     * @param hidden the player does not want it
     * @param looks there is something before the player that the map would lie over
     */
    static boolean small(int slot, boolean hidden, boolean looks) {
        return slot != Hotbar.MAP && !hidden && !looks;
    }

    /** The first minutes of a new player begin or are over, see {@link Lessons#teaches}: the small map goes or comes back. */
    void turn(Player player) {
        Page page = pages.get(player.getUniqueId());
        if (page != null) {
            game.journal(player)
                    .ifPresent(journal ->
                            hands(player, journal, page, player.getInventory().getHeldItemSlot()));
        }
    }

    /** Whether there is something to look at before the player: a big fish, or the first steps of somebody who is being taught. */
    private boolean looks(Player player) {
        return game.giants().shows(player) || game.lessons().teaches(player);
    }

    private void hands(Player player, Journal journal, Page page, int slot) {
        page.small = small(slot, journal.chartHidden, looks(player));
        player.getInventory().setItemInOffHand(page.small ? item(journal) : null);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void onHeld(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();
        Page page = pages.get(player.getUniqueId());
        if (page != null) {
            game.journal(player).ifPresent(journal -> hands(player, journal, page, event.getNewSlot()));
        }
    }

    /** A click on the map in the inventory puts the small one away, and the next one brings it back. */
    @EventHandler
    void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)
                || !player.getInventory().equals(event.getClickedInventory())
                || event.getSlot() != Hotbar.MAP && event.getSlot() != OTHER) {
            return;
        }
        Page page = pages.get(player.getUniqueId());
        int now = game.getServer().getCurrentTick();
        // A fight has put the map away by itself and brings it back, see TussleShow.
        boolean fights = game.angler(player)
                .filter(angler -> angler.busy() || angler.away())
                .isPresent();
        if (page == null || fights || game.lessons().teaches(player) || now - page.clicked < AGAIN) {
            return;
        }
        page.clicked = now;
        // The click has to be over first.
        game.getServer()
                .getScheduler()
                .runTask(
                        game,
                        () -> game.journal(player).ifPresent(journal -> {
                            journal.chartHidden = !journal.chartHidden;
                            hands(player, journal, page, player.getInventory().getHeldItemSlot());
                            game.treasures().again(player, journal);
                            Sounds.page(player);
                            game.boats()
                                    .tell(
                                            player,
                                            journal.chartHidden
                                                    ? "<white>Mała mapa schowana. <gray>Kliknij mapę jeszcze raz, a wróci"
                                                    : "<white>Mała mapa znów jest po lewej");
                        }));
    }

    @Override
    public void tick(Player player, Journal journal) {
        Page page = pages.get(player.getUniqueId());
        if (page == null || art == null) {
            return;
        }
        int held = player.getInventory().getHeldItemSlot();
        if (page.small != small(held, journal.chartHidden, looks(player))) {
            hands(player, journal, page, held);
        }
        Location at = player.getLocation();
        if (page.sheet == null) {
            page.sheet = new ChartSheet(art, ink, journal, sights);
        }
        int now = game.getServer().getCurrentTick() + player.getEntityId();
        // Nobody finds an island in a borrowed boat, and in a lesson something else is told.
        boolean finds = !game.races().racing(player) && !game.lessons().teaches(player);
        if (finds && now % LOOK == 0 && (page.looked == null || page.looked.distanceSquared(at) > 4)) {
            page.looked = at;
            look(player, journal, page, at);
        }
        if (now % (page.sheet.moving() ? STEP : LOOK * 2) == 0) {
            page.sheet.step(at.getX(), at.getZ()).ifPresent(box -> copy(page, box));
        }
    }

    private void look(Player player, Journal journal, Page page, Location at) {
        ChartSheet sheet = page.sheet;
        Voyage.News news = Voyage.look(journal, sights, at.getX(), at.getZ());
        // A short sailing hint on arrival, separate from the album and its one-time rewards.
        for (Archipelago.Stop stop : Archipelago.STOPS) {
            if (Math.hypot(at.getX() - stop.x(), at.getZ() - stop.z()) < 40 && page.told.add(stop.name())) {
                game.cheers().say(player, "<#7dffd9><b>" + stop.name(), "<white>" + stop.hint(), 68, Cheers.Size.BIG);
            }
        }
        if (!news.squares().isEmpty()) {
            sheet.uncover(at.getX(), at.getZ());
        }
        for (Isle.Sight sight : news.found()) {
            sheet.found(sight);
            boolean island = sight.mark() == Isle.Mark.WYSPA;
            game.practise(player, island ? Practice.ISLAND : Practice.SIGHT);
            int colour = island ? Sea.zone(sight.x(), sight.z()).colour : 0xFFE04A;
            game.cheers()
                    .say(
                            player,
                            String.format("<#%06x><b>%s", colour, sight.label()),
                            (island ? "<white>Nowa wyspa! " : "<white>Odkryte miejsce! ") + "<#ffc93c>+"
                                    + Market.number(sight.shells()) + " muszelek",
                            island ? 90 : 56,
                            island ? Cheers.Size.HUGE : Cheers.Size.BIG);
        }
        for (Isle.Sight sight : news.strange()) {
            if (sight.mark() == Isle.Mark.WYSPA && page.told.add(sight.id())) {
                player.sendMessage(
                        Texts.text("<#8fe9ff>" + sight.label() + ": <white>jesteś tu na cudzej łódce. Tę wyspę "
                                + "odkryjesz, gdy przypłyniesz własną. Na razie biorą Ci tu ryby z <#ffd36b>"
                                + journal.farthest().of + "</#ffd36b>."));
            }
        }
        for (Voyage.Quarter quarter : news.quarters()) {
            game.practise(player, Practice.QUARTER);
            game.cheers()
                    .say(
                            player,
                            "<#8fe9ff><b>" + (quarter.percent == 100 ? "Całe morze!" : quarter.percent + "% morza!"),
                            (quarter.percent == 100 ? "<white>Cała mapa odkryta" : "<white>Mapa coraz pełniejsza")
                                    + " <#ffc93c>+" + Market.number(quarter.shells) + " muszelek",
                            70,
                            quarter.percent == 100 ? Cheers.Size.HUGE : Cheers.Size.BIG);
        }
        if (news.ship()) {
            game.cheers()
                    .say(
                            player,
                            "<#7dffd9><b>" + Boat.WIDMO.label,
                            "<white>Wszystkie miejsca odkryte: okręt jest Twój!",
                            100,
                            Cheers.Size.HUGE);
        }
        if (!news.found().isEmpty() || !news.quarters().isEmpty()) {
            game.save(player);
        }
    }

    // A colour of a map is only a number for the game.
    @SuppressWarnings("deprecation")
    private static void copy(Page page, Clouds.Box box) {
        if (page.canvas == null) {
            return;
        }
        for (int y = box.top(); y <= box.low(); y++) {
            for (int x = box.left(); x <= box.right(); x++) {
                page.canvas.setPixel(x, y, page.sheet.ink(x, y));
            }
        }
    }

    /** Shows everybody their own sheet. The game asks for it four times a second and after every change. */
    private final class Painter extends MapRenderer {

        private Painter() {
            super(true);
        }

        @Override
        public void render(MapView map, MapCanvas canvas, Player player) {
            Page page = pages.get(player.getUniqueId());
            if (page == null || page.sheet == null) {
                return;
            }
            if (page.canvas != canvas) {
                page.canvas = canvas;
                copy(page, Clouds.Box.ALL);
            }
            MapCursorCollection marks = new MapCursorCollection();
            game.journal(player).ifPresent(journal -> {
                int range = SONAR * journal.level(Upgrade.ECHOSONDA);
                if (range > 0) {
                    Location at = player.getLocation();
                    for (Shoal.Shadow fish : game.shoal().near(at.getX(), at.getZ(), range)) {
                        marks.addCursor(cursor(fish.x(), fish.z(), 180, MapCursor.Type.RED_MARKER));
                    }
                }
            });
            for (Player other : player.getWorld().getPlayers()) {
                if (other != player && pages.containsKey(other.getUniqueId()) && !Lagoon.here(other.getX())) {
                    Location at = other.getLocation();
                    marks.addCursor(
                            game.thieves().flag(other) > 0
                                    ? cursor(at.getX(), at.getZ(), 180, MapCursor.Type.BANNER_BLACK)
                                    : cursor(at, MapCursor.Type.FRAME));
                }
            }
            for (Stray stray : game.strays().known(player)) {
                marks.addCursor(cursor(stray.x, stray.z, 180, MapCursor.Type.RED_X));
            }
            marks.addCursor(own(player));
            game.occasions()
                    .told()
                    .ifPresent(event -> marks.addCursor(
                            cursor(event.spot().x(), event.spot().z(), 180, MapCursor.Type.TARGET_POINT)));
            canvas.setCursors(marks);
        }

        /** Where the player is. The settlements lie far away from this sea, so there it is a flag at their gate. */
        private static MapCursor own(Player player) {
            if (!Lagoon.here(player.getX())) {
                return cursor(player.getLocation(), MapCursor.Type.PLAYER);
            }
            MapCursor gate = cursor(Gates.PORT_X, Gates.PORT_Z, 180, MapCursor.Type.BANNER_LIME);
            gate.caption(Texts.text("<white>Jesteś w osadzie"));
            return gate;
        }

        private static MapCursor cursor(Location at, MapCursor.Type type) {
            return cursor(at.getX(), at.getZ(), at.getYaw(), type);
        }

        /** The game counts the places of marks in half pixels from the middle, and sixteen ways to look. */
        private static MapCursor cursor(double x, double z, float yaw, MapCursor.Type type) {
            double halves = 2.0 / ChartArt.BLOCKS;
            long across = Math.round((x - Sea.WEST) * halves) - ChartArt.SIDE;
            long down = Math.round((z - Sea.NORTH) * halves) - ChartArt.SIDE;
            return new MapCursor(
                    (byte) Math.clamp(across, -120, 119),
                    (byte) Math.clamp(down, -120, 119),
                    (byte) Math.floorMod(Math.round(yaw * 16 / 360), 16),
                    type,
                    true);
        }
    }
}
