package pl.mchosting.server.legendy;

import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.TutorialStep.Door;

/**
 * Entry points of the menus of the area "menu" (main menu, compass, dungeon map, trials,
 * statistics, hatchery, weapons, stations, playing in two) and the few plugin actions they need. Made once by
 * {@link LegendyPlugin}.
 */
final class Menus {
    /** What the plugin lends the menus. */
    record Hooks(
            Function<UUID, Expedition> rooms,
            Consumer<Member> lobby,
            BiPredicate<Member, Integer> hatch,
            BiPredicate<Member, Integer> rainbow,
            Consumer<Expedition> started) {}

    /** Hotbar slot of the compass in the Colosseum (key 9). */
    static final int COMPASS_SLOT = 8;
    /** Hotbar slot of the Legends menu (key 7). */
    static final int MENU_SLOT = 6;
    /** Hotbar slot of the emerald that opens the mcoin shop in the Colosseum (key 8). */
    static final int SHOP_SLOT = 7;

    private final Plugin plugin;
    private final Hooks hooks;
    final Guilds guilds;
    final Duos duos;
    final Squad squad = new Squad(this);
    final Smith smith = new Smith(this);
    private final TeleportCooldown cooldown = new TeleportCooldown(TeleportCooldown.DEFAULT_MILLIS);

    Menus(Plugin plugin, Guilds guilds, Duos duos, Hooks hooks) {
        this.plugin = plugin;
        this.guilds = guilds;
        this.duos = duos;
        this.hooks = hooks;
    }

    Expedition room(Member member) {
        return room(member.player.getUniqueId());
    }

    /** The room of a player, or null when they are not in Legends. */
    Expedition room(UUID player) {
        return hooks.rooms().apply(player);
    }

    /** True while the member is in the Colosseum lobby (not in a fight, a trial, the test arena or at a tale). */
    boolean idle(Member member) {
        Expedition room = room(member);
        return room != null && room.battle == null && room.party.contains(member) && !room.theatre.staged(member);
    }

    void home(Member m) {
        new HomeScreen(this, m).open();
    }

    void compass(Member m) {
        new CompassScreen(this, m).open();
    }

    void map(Member m) {
        if (Tutorial.shut(m, Door.DUNGEONS)) return;
        new MapScreen(this, m, -1, false).open();
    }

    /** The dungeon map opened on the page of {@code region} (the egg window: "show the dungeon that unlocks it"). */
    void map(Member m, int region) {
        if (Tutorial.shut(m, Door.DUNGEONS)) return;
        new MapScreen(this, m, Math.clamp(region, 0, Atlas.REGIONS.length - 1), false).open();
    }

    void nightmare(Member m) {
        if (Tutorial.shut(m, Door.REST)) return;
        new MapScreen(this, m, -1, true).open();
    }

    void trials(Member m) {
        if (Tutorial.shut(m, Door.REST)) return;
        new TrialsScreen(this, m, 0).open();
    }

    void stats(Member m) {
        new StatsScreen(this, m).open();
    }

    void hatchery(Member m) {
        if (Tutorial.shut(m, Door.EGGS)) return;
        // The first egg is the one the tutorial is about.
        if (Tutorial.at(m, TutorialStep.HATCH)) {
            egg(m, 0, true);
            return;
        }
        new HatcheryScreen(this, m).open();
    }

    /** The egg window; {@code fromStand}: opened at the egg itself (no "back to the hatchery list"). */
    void egg(Member m, int egg, boolean fromStand) {
        if (Tutorial.shut(m, Door.EGGS)) return;
        new EggScreen(this, m, egg, fromStand).open();
    }

    /** The window of the rainbow egg of the ultimate companions. */
    void rainbow(Member m) {
        if (Tutorial.shut(m, Door.REST)) return;
        new RainbowScreen(this, m).open();
    }

    /** The card of the weapon in hand: its upgrade and, a click away, all other weapons. */
    void weapons(Member m) {
        if (Tutorial.shut(m, Door.FORGE)) return;
        var held = CombatData.armory().get(m.loadout.equipped());
        new WeaponCard(this, m, new PaintedScreen.Way("menu Legend", () -> home(m)), held).open();
    }

    /** The armour of the player: what they wear, have and can forge. */
    void armor(Member m) {
        if (Tutorial.shut(m, Door.REST)) return;
        new ArmorSets(this, m, new PaintedScreen.Way("menu Legend", () -> home(m))).open();
    }

    /** The alchemist's shop. */
    void alchemist(Member m) {
        if (Tutorial.shut(m, Door.REST)) return;
        new AlchemistScreen(this, m).open();
    }

    /** The card of one of the alchemist's wares: its prices and the buttons to buy it. */
    void ware(Member m, Ware ware) {
        new WareScreen(this, m, ware).open();
    }

    void guild(Member m) {
        if (Tutorial.shut(m, Door.REST)) return;
        guilds.open(m);
    }

    /** How the player wants to see companions. */
    void companionSettings(Member m, PaintedScreen.Way out) {
        if (Tutorial.shut(m, Door.HELPERS)) return;
        new CompanionSettingsScreen(this, m, out).open();
    }

    /** Playing in two: whom to invite, the invitations, or the partner. */
    void duo(Member m) {
        if (Tutorial.shut(m, Door.REST)) return;
        new DuoScreen(this, m, duos).open();
    }

    /** The team, and from there the collection. The tutorial goes straight to the companion that is to join it. */
    void companions(Member m) {
        if (Tutorial.at(m, TutorialStep.TEAM)) companion(m, Tutorial.hero(m));
        else if (!Tutorial.shut(m, Door.HELPERS)) new TeamScreen(this, m).open();
    }

    /** The card of a companion the player has; its door leads to the team. */
    void companion(Member m, int hero) {
        if (Tutorial.shut(m, Door.HELPERS)) return;
        var team = new TeamScreen(this, m);
        if (m.roster.owns(hero)) new CompanionCard(this, m, team.here(), hero).open();
        else team.open();
    }

    /** Trading copies of companions with the partner of a duo. */
    void trade(Member m, PaintedScreen.Way out) {
        if (Tutorial.shut(m, Door.REST)) return;
        new TradeScreen(this, m, out).open();
    }

    void lobby(Member m) {
        hooks.lobby().accept(m);
    }

    /** Opens the window of Colosseum station {@code station} (index of {@link Plaza#NAMES}). */
    void station(Member m, int station) {
        switch (station) {
            case 0, 4 -> weapons(m);
            case 1 -> companions(m);
            case Colosseum.GILDIA -> guild(m);
            case Colosseum.PROBY -> trials(m);
            default -> {
                if (Tutorial.shut(m, Door.REST)) return;
                MenuScreen screen = station == BestiaryScreen.STATION
                        ? new BestiaryScreen(this, m)
                        : new StationScreen(this, m, station);
                screen.open();
            }
        }
    }

    boolean hatch(Member m, int count) {
        return !Tutorial.shut(m, Door.EGGS) && hooks.hatch().test(m, count);
    }

    /** Opens rainbow eggs for their shells; false when they did not open (the player is told why). */
    boolean openRainbow(Member m, int count) {
        return hooks.rainbow().test(m, count);
    }

    /** Starts dungeon {@code level} (or a trial) for the member's group; true when it started. */
    boolean start(Member m, Challenge mode, int level) {
        Expedition room = room(m);
        if (room == null || room.battle != null || Tutorial.shut(m, Door.DUNGEONS)) return false;
        // The tutorial has a short dungeon of its own, in the first region.
        if (Tutorial.active(m)) room.start(0);
        else if (mode == Challenge.NORMAL) room.start(level);
        else room.challenge(mode, level);
        if (room.battle == null) return false;
        hooks.started().accept(room);
        return true;
    }

    /** Tells somebody the tale of a region once more; their partner stays in the lobby. */
    void tale(Member m, int region) {
        if (Tutorial.shut(m, Door.DUNGEONS)) return;
        if (!idle(m)) m.tell(LegendStyle.WARNING + "Opowieści wędrowca posłuchasz tylko z Koloseum, poza walką.");
        else if (room(m).plaza.hatchery.busy(m)) m.tell(LegendStyle.WARNING + "Poczekaj na koniec wykluwania.");
        else room(m).theatre.visit(m, region);
    }

    /** The compass item of the hotbar. */
    static ItemStack compassItem(Player player) {
        return LegendStyle.item(Material.RECOVERY_COMPASS)
                .name(LegendStyle.GOLD + "Kompas Koloseum")
                .line("Szybka podróż do stanowisk Koloseum.")
                .action("PPM", "otwórz kompas")
                .model(player, "menu", "compass")
                .build();
    }

    /** The emerald of the hotbar, the same as in the hub and the other games. */
    static ItemStack shopItem() {
        return LegendStyle.item(Material.EMERALD)
                .name(LegendStyle.GOLD + "Sklep mcoin")
                .line("Peleryny, aury, ozdoby i pety.")
                .action("PPM", "otwórz sklep")
                .build();
    }

    /** Opens the mcoin shop of the whole network, which another plugin draws. */
    void shop(Member m) {
        if (!m.player.performCommand("kosmetyki")) m.tell(LegendStyle.WARNING + "Sklep jest chwilowo niedostępny.");
    }

    // ------------------------------------------------------------------------------------- travel

    /**
     * Sends the member (only them) to {@code stand} of their Colosseum, facing it. Refused during a
     * fight, a hatching or right after the previous jump. Pomocnicy also open the collection.
     */
    void travel(Member m, Colosseum.Stand stand) {
        Player player = m.player;
        Expedition room = room(m);
        if (!mayTravel(m)) return;
        Location target = landing(room, stand);
        if (target == null) target = landing(room, Colosseum.Stand.CENTER);
        if (target == null) target = room.spawn();
        cooldown.use(player.getUniqueId(), System.currentTimeMillis());
        player.closeInventory();
        if (!player.teleport(target)) {
            m.tell(LegendStyle.ERROR + "Nie udało się przenieść. Spróbuj ponownie.");
            return;
        }
        player.getInventory().setHeldItemSlot(0);
        player.playSound(target, Sound.ENTITY_ENDERMAN_TELEPORT, .6f, 1.4f);
        player.playSound(target, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1, 1.3f);
        player.getWorld().spawnParticle(Particle.END_ROD, target.clone().add(0, 1, 0), 24, .4, .8, .4, .03);
        m.tell(LegendStyle.GOLD + "Kompas • " + LegendStyle.TEXT + CompassScreen.name(stand));
        if (stand == Colosseum.Stand.COMPANIONS)
            plugin.getServer()
                    .getScheduler()
                    .runTaskLater(
                            plugin,
                            () -> {
                                if (idle(m) && room(m) == room && player.isOnline()) companions(m);
                            },
                            3);
    }

    /**
     * Sends the member to a place of the hatchery (in front of an egg or a region), with the rules of {@link
     * #travel(Member, Colosseum.Stand)}: only in the lobby, not while hatching, not right after the last jump. True
     * when the player was moved. {@code egg} (or -1) is then marked for the player for a moment.
     */
    boolean travel(Member m, Colosseum.Spot spot, String name, int egg) {
        Player player = m.player;
        Expedition room = room(m);
        if (!mayTravel(m)) return false;
        Location target = room.at(spot);
        if (!target.getBlock().isPassable()
                || !target.clone().add(0, 1, 0).getBlock().isPassable()) {
            m.tell(LegendStyle.ERROR + "To miejsce jest zajęte. Spróbuj innego.");
            return false;
        }
        cooldown.use(player.getUniqueId(), System.currentTimeMillis());
        player.closeInventory();
        if (!player.teleport(target)) {
            m.tell(LegendStyle.ERROR + "Nie udało się przenieść. Spróbuj ponownie.");
            return false;
        }
        player.getInventory().setHeldItemSlot(0);
        player.playSound(target, Sound.ENTITY_ENDERMAN_TELEPORT, .6f, 1.4f);
        player.getWorld().spawnParticle(Particle.END_ROD, target.clone().add(0, 1, 0), 24, .4, .8, .4, .03);
        m.tell(LegendStyle.GOLD + "Kompas • " + LegendStyle.TEXT + name);
        room.plaza.hatchery.mark(room, m, egg);
        return true;
    }

    /** The rules of every jump: only in the lobby, not while hatching, not right after the last jump. */
    private boolean mayTravel(Member m) {
        if (!idle(m)) {
            m.tell(LegendStyle.WARNING + "Kompas działa tylko w Koloseum, poza walką.");
            return false;
        }
        if (room(m).plaza.hatchery.busy(m)) {
            m.tell(LegendStyle.WARNING + "Poczekaj na koniec wykluwania.");
            return false;
        }
        long wait = cooldown.remaining(m.player.getUniqueId(), System.currentTimeMillis());
        if (wait > 0) {
            m.tell(LegendStyle.WARNING + "Kompas jeszcze się ładuje • " + TeleportCooldown.seconds(wait) + " s");
            return false;
        }
        return true;
    }

    /** Where {@code stand} lands in the room, or null when its feet or head block is not free. */
    private static Location landing(Expedition room, Colosseum.Stand stand) {
        Colosseum.Spot spot = Colosseum.spot(stand);
        Location at = room.center().add(spot.x(), spot.y(), spot.z());
        at.setYaw(spot.yaw());
        at.setPitch(spot.pitch());
        boolean free =
                at.getBlock().isPassable() && at.clone().add(0, 1, 0).getBlock().isPassable();
        return free ? at : null;
    }

    void forget(UUID id) {
        cooldown.forget(id);
    }
}
