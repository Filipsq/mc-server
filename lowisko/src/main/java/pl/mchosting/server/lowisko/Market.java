package pl.mchosting.server.lowisko;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.util.NumberConversions;
import pl.mchosting.server.api.Figures;
import pl.mchosting.server.api.SidebarPanel;

/**
 * The sellers in the harbours and their windows. The figures come and go by themselves; the
 * name and the box to click on are put there when a player is near, because the game forgets them with the land around.
 */
final class Market implements Part, Listener {

    private static final double NEAR = 64;

    /** Ticks between two looks at whether everybody is at their counter. */
    private static final int CHECK = 20;

    /** How tall the figures stand; see {@link Figures.Style#scale}. */
    private static final float TALL = 1;

    /** How wide the box around the cook is: over his bar, too, or nobody could reach him. */
    private static final float BAR = 3.4f;

    /** Where a name is, in blocks over the feet; higher over a figure that reaches up to it. */
    private static final double NAME = 2.75;

    /** How much of a block one pixel of its letters takes. */
    private static final double PIXEL = .025;

    /** Free room between the highest place a figure reaches and its name. */
    private static final double CLEAR = .2;

    /** One counter. */
    private static final class Stall {
        private final Isle.Stand stand;
        private Figures.Figure figure;
        private final List<Entity> things = new ArrayList<>();

        private Stall(Isle.Stand stand) {
            this.stand = stand;
        }
    }

    /**
     * The keepers of the settlements, who bring everybody home from there. In the port one stands beside the way every new player
     * takes, on the other islands at the pier, where the one who arrives looks.
     */
    static final List<Isle.Stand> HOSTS = List.of(
            host(Island.PORT, -26.5, 2.5, 180),
            host(Island.ZATOKA, -254.5, 151.5, -112),
            host(Island.FIORD, -352.5, -283.5, 0),
            host(Island.WULKAN, -651.5, 124.5, -96),
            host(Island.MIASTO, -685.5, -222.5, -66));

    /** Everybody who stands on an island. */
    private static final List<Isle.Stand> ISLANDERS =
            Stream.concat(Sea.stands().stream(), HOSTS.stream()).toList();

    /** Everybody on the islands. */
    private static final int SEA = -1;

    private final LowiskoPlugin game;

    /** Those of the sea, and those of every settlement where somebody is. */
    private final Map<Integer, List<Stall>> stalls = new HashMap<>();

    private World world;

    Market(LowiskoPlugin game) {
        this.game = game;
    }

    private static Isle.Stand host(Island island, double x, double z, float yaw) {
        return new Isle.Stand(Isle.Role.GOSPODARZ, island, x, Harbour.DECK + 1, z, yaw);
    }

    static List<Isle.Stand> islanders() {
        return ISLANDERS;
    }

    /** The keeper of the settlements on an island. */
    static Isle.Stand host(Island island) {
        return HOSTS.stream()
                .filter(host -> host.island() == island)
                .findFirst()
                .orElseThrow();
    }

    /** "12 500": big numbers are read faster in groups. */
    static String number(long value) {
        return SidebarPanel.number(value);
    }

    @Override
    public void open(World opened) {
        world = opened;
        stalls.put(SEA, islanders().stream().map(this::stall).toList());
    }

    private Stall stall(Isle.Stand stand) {
        Stall stall = new Stall(stand);
        Figures figures = game.getServer().getServicesManager().load(Figures.class);
        if (figures != null) {
            stall.figure = figures.place(
                            figure(stand.role()),
                            new Figures.Place(world.getUID(), stand.x(), stand.y(), stand.z(), stand.yaw()),
                            Figures.Style.of(TALL))
                    .orElse(null);
        }
        return stall;
    }

    /** The sellers of a settlement come with the first visitor and go with the last. */
    private void settlements(List<Player> players) {
        Set<Integer> visited = new HashSet<>();
        for (Player player : players) {
            if (Lagoon.here(player.getX())) {
                visited.add(Lagoon.number(player.getX()));
            }
        }
        for (int settlement : visited) {
            stalls.computeIfAbsent(
                    settlement,
                    key -> Lagoon.stands(key).stream().map(this::stall).toList());
        }
        stalls.entrySet().removeIf(entry -> {
            boolean empty = entry.getKey() != SEA && !visited.contains(entry.getKey());
            if (empty) {
                entry.getValue().forEach(Market::close);
            }
            return empty;
        });
    }

    static String figure(Isle.Role role) {
        return switch (role) {
            case RYBAK -> "lowisko/rybak";
            case WEDKARZ -> "lowisko/wedkarz";
            case SZKUTNIK -> "las/budowniczy";
            case KRONIKARZ -> "legendy/kronikarz";
            case PIRAT -> "lowisko/pirat";
            case GOSPODARZ -> "lowcy/hodowca";
            case KARCZMARZ -> "lowisko/karczmarz";
            case BOSMAN -> "hub/rybak";
        };
    }

    static String name(Isle.Stand stand) {
        boolean abroad = stand.role() == Isle.Role.GOSPODARZ && stand.island() != Island.PORT;
        return abroad ? "<#ffd36b><b>Gospodarz osady</b>\n<white>zabierze Cię do domu" : name(stand.role());
    }

    private static String name(Isle.Role role) {
        return switch (role) {
            case RYBAK -> "<#ffc93c><b>Rybak</b>\n<white>skupuje ryby";
            case WEDKARZ -> "<#8fe9ff><b>Wędkarz</b>\n<white>sprzedaje wędki";
            case SZKUTNIK -> "<#ffb35c><b>Szkutnik</b>\n<white>łódki, motorówki, statki";
            case KRONIKARZ -> "<#d9b8ff><b>Kronikarz</b>\n<white>album i nagrody";
            case PIRAT -> "<#ff8f5c><b>Pirat</b>\n<white>mapy skarbów";
            case GOSPODARZ -> "<#ffd36b><b>Gospodarz osady</b>\n<white>Twój dom z akwarium";
            case KARCZMARZ -> "<#ffb35c><b>Karczmarz</b>\n<white>zamówienia na dziś";
            case BOSMAN -> "<#8fe9ff><b>Bosman</b>\n<white>załogi i zaproszenia";
        };
    }

    @Override
    public void tick() {
        if (world == null || game.getServer().getCurrentTick() % CHECK != 0) {
            return;
        }
        List<Player> players = world.getPlayers();
        settlements(players);
        for (Stall stall : stalls.values().stream().flatMap(List::stream).toList()) {
            Location at = new Location(world, stall.stand.x(), stall.stand.y(), stall.stand.z(), stall.stand.yaw(), 0);
            boolean near =
                    players.stream().anyMatch(player -> player.getLocation().distanceSquared(at) < NEAR * NEAR);
            // Not isValid: that is false for a while although everything is there, and then all would stand there
            // twice.
            if (near && (stall.things.isEmpty() || stall.things.stream().anyMatch(Entity::isDead))) {
                clear(stall);
                set(stall, at);
            }
        }
    }

    private void set(Stall stall, Location at) {
        stall.things.add(world.spawn(at, Interaction.class, box -> {
            box.setPersistent(false);
            box.setInteractionWidth(stall.stand.role() == Isle.Role.KARCZMARZ ? BAR : 1.7f);
            box.setInteractionHeight(2.5f);
            box.setResponsive(true);
        }));
        String name = name(stall.stand);
        Nameplate plate = Nameplate.of(stall.stand, over(stall.figure), wide(name), this::solid);
        Location sign = new Location(world, plate.x(stall.stand), stall.stand.y() + plate.up(), plate.z(stall.stand));
        stall.things.add(world.spawn(sign, TextDisplay.class, label -> {
            label.setPersistent(false);
            label.text(Texts.text(name));
            label.setBillboard(Display.Billboard.VERTICAL);
            label.setBrightness(new Display.Brightness(15, 15));
            label.setBackgroundColor(Color.fromARGB(110, 7, 20, 34));
            label.setViewRange(0.5f);
        }));
        if (stall.figure == null) {
            stall.things.add(world.spawn(at, Villager.class, villager -> {
                villager.setPersistent(false);
                villager.setAI(false);
                villager.setInvulnerable(true);
                villager.setSilent(true);
                villager.setCollidable(false);
                villager.setProfession(Villager.Profession.FISHERMAN);
            }));
        }
    }

    /** How high over the feet the name of a figure begins: never in its hat, however high it lifts it. */
    private static double over(Figures.Figure figure) {
        return over(figure == null ? 0 : figure.top());
    }

    /** @param top how high the figure reaches, in blocks */
    static double over(double top) {
        return Math.max(NAME, top + CLEAR);
    }

    /** Blocks across the longer line of a name. */
    static double wide(String name) {
        return name.lines()
                        .mapToInt(line -> Texts.width(MiniMessage.miniMessage().stripTags(line), line.contains("<b>")))
                        .max()
                        .orElse(0)
                * PIXEL;
    }

    /** Whether there is something solid at a place now, whoever built it. */
    boolean solid(double x, double y, double z) {
        Block block =
                world.getBlockAt(NumberConversions.floor(x), NumberConversions.floor(y), NumberConversions.floor(z));
        return block.getCollisionShape().getBoundingBoxes().stream()
                .anyMatch(box -> box.contains(x - block.getX(), y - block.getY(), z - block.getZ()));
    }

    private static void clear(Stall stall) {
        stall.things.forEach(Entity::remove);
        stall.things.clear();
    }

    @Override
    public void close() {
        stalls.values().forEach(all -> all.forEach(Market::close));
        stalls.clear();
    }

    private static void close(Stall stall) {
        clear(stall);
        if (stall.figure != null) {
            stall.figure.remove();
        }
    }

    @Override
    public void tick(Player player, Journal journal) {
        if ((game.getServer().getCurrentTick() + player.getEntityId()) % Refresh.LOOK == 0
                && player.getOpenInventory().getTopInventory().getHolder(false) instanceof Window window) {
            window.look();
        }
    }

    @Override
    public void leave(Player player) {
        if (player.getOpenInventory().getTopInventory().getHolder(false) instanceof Window) {
            player.closeInventory();
        }
    }

    /** A player came to a counter. */
    void visit(Player player, Isle.Stand stand) {
        Optional<Journal> journal = game.journal(player);
        // With a fish on the line there is no time to shop.
        if (journal.isEmpty() || fishing(player)) {
            return;
        }
        // The float may lie on the counter: whoever stands close and clicks a little too early throws it there.
        game.angler(player).ifPresent(Angler::reelIn);
        // Whoever is taught to take the boat still looks at the fisherman when they click with it.
        if (player.getInventory().getHeldItemSlot() == Hotbar.BOAT
                && game.lessons().teaches(player)) {
            game.boats().click(player, journal.get(), Hotbar.BOAT);
            return;
        }
        // The host stands right beside the way to the first fisherman.
        if (stand.role() == Isle.Role.GOSPODARZ && game.lessons().stays(player)) {
            return;
        }
        game.lessons().met(player, journal.get(), stand.role());
        if (stand.role() == Isle.Role.KARCZMARZ) {
            game.innkeeper().open(player, journal.get());
            return;
        }
        Window window = switch (stand.role()) {
            case RYBAK -> new NetWindow(game, player, journal.get(), Counter.SHOP, 0);
            case WEDKARZ -> new RodWindow(game, player, journal.get(), Counter.SHOP, null, false);
            case SZKUTNIK -> BoatWindow.boats(game, player, journal.get());
            case KRONIKARZ -> AlbumWindow.here(game, player, journal.get());
            case PIRAT -> new PirateWindow(game, player, journal.get());
            case GOSPODARZ -> new HomeWindow(game, player, journal.get());
            case BOSMAN -> CrewWindow.of(game, player, journal.get());
            case KARCZMARZ -> new TavernWindow(game, player, journal.get());
        };
        window.open();
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> commands() {
        return List.of(Commands.literal("maluj").executes(context -> {
            if (context.getSource().getExecutor() instanceof Player player) {
                game.journal(player)
                        .ifPresentOrElse(
                                journal -> paint(player, journal),
                                () -> player.sendMessage(
                                        Texts.text("<red>Najpierw wejdź na łowisko: <yellow>/lowisko")));
            }
            return 1;
        }));
    }

    private void paint(Player player, Journal journal) {
        if (fishing(player)) {
            player.sendMessage(Texts.text("<yellow>Najpierw wyciągnij rybę."));
        } else {
            PaintWindow.open(game, player, journal);
        }
    }

    private boolean fishing(Player player) {
        return game.angler(player).filter(Angler::busy).isPresent();
    }

    private Optional<Isle.Stand> stand(Entity clicked) {
        return stalls.values().stream()
                .flatMap(List::stream)
                .filter(stall -> stall.things.contains(clicked))
                .map(stall -> stall.stand)
                .findFirst();
    }

    @EventHandler(ignoreCancelled = true)
    void onUse(PlayerInteractEntityEvent event) {
        stand(event.getRightClicked()).ifPresent(stand -> {
            event.setCancelled(true);
            if (event.getHand() == EquipmentSlot.HAND) {
                visit(event.getPlayer(), stand);
            }
        });
    }

    @EventHandler
    void onHit(PrePlayerAttackEntityEvent event) {
        stand(event.getAttacked()).ifPresent(stand -> {
            event.setCancelled(true);
            visit(event.getPlayer(), stand);
        });
    }

    @EventHandler
    void onClick(InventoryClickEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof Window window) {
            event.setCancelled(true);
            boolean mouse = event.getClick().isLeftClick() || event.getClick().isRightClick();
            if (mouse && event.getRawSlot() < Window.SLOTS && game.isPlaying(window.player.getUniqueId())) {
                window.click(event.getRawSlot(), event.getClick().isRightClick());
            }
        }
    }

    @EventHandler
    void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof Window) {
            event.setCancelled(true);
        }
    }
}
