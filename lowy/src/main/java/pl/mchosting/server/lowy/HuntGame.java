package pl.mchosting.server.lowy;

import com.destroystokyo.paper.profile.ProfileProperty;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.YearMonth;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.random.RandomGenerator;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.title.Title;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Input;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Snowball;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Trident;
import org.bukkit.entity.Villager;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;
import pl.mchosting.server.api.AccountXp;
import pl.mchosting.server.api.Figures;
import pl.mchosting.server.api.LobbyService;
import pl.mchosting.server.api.ProfileService;

/**
 * The running game: who is playing, their items, shots, catches, training and the income every
 * second. Connects Bukkit events with the plain game classes ({@link Hunter}, {@link CatchRoll}).
 * Main thread only.
 */
final class HuntGame {

    static final String SIGN_TAG = "lowy_napis";

    private static final String ITEM_WEAPON = "bron";
    private static final String ITEM_SPYGLASS = "luneta";
    private static final String ITEM_MENU = "menu";
    static final String ITEM_PENS = "zwierzeta";
    private static final String ITEM_LEAVE = "wyjscie";
    private static final String ITEM_TRAVEL = "podroz";
    private static final String ITEM_TELEPORT = "teleport";
    static final String ITEM_BOOK = "ksiega";
    private static final String ITEM_REBIRTH = "odrodzenie";
    /** The signal of a training shot into the golden field. */
    static final String GOLDEN_FIELD = "zlote-pole";

    private static final int WEAPON_SLOT = 0;
    private static final int SPYGLASS_SLOT = 1;
    private static final int REBIRTH_SLOT = 2;
    private static final int PENS_SLOT = 3;
    private static final int MENU_SLOT = 4;
    private static final int TRAVEL_SLOT = 5;
    private static final int BOOK_SLOT = 6;
    private static final int TELEPORT_SLOT = 7;
    private static final int LEAVE_SLOT = 8;
    /** Top right of the inventory, out of the way of the team panel ({@link TeamPages}). */
    private static final int ARROW_SLOT = TeamPages.AMMO_SLOT;

    private static final int ARROWS = 64;
    /** Arrows still flying after this many ticks are removed. */
    private static final long ARROW_LIFE_TICKS = 200;
    /**
     * Ticks after a throw before the next trident can be thrown. With the 10 ticks a trident must be held
     * (MC) a throw every 12 ticks, as fast as the guns before it (Fiq 20.12).
     */
    private static final int THROW_COOLDOWN_TICKS = 2;
    /** Speed of a shot through the spyglass, before the weapon's speed. */
    private static final double SNIPER_SPEED = 3.0;

    private static final int GUN_SCOPE_LEVEL = 3;
    /** Speed of a gun's bullet, before the weapon's speed. */
    private static final double BULLET_SPEED = 3.5;
    /** So far ahead the crosshair is taken to point at when there is no block before. */
    private static final double CROSSHAIR_FAR = 128;
    /** A shot is never turned towards something nearer than this, so it still flies straight. */
    private static final double CROSSHAIR_NEAR = 2;
    /** Camera speed in aiming mode, blocks per tick; faster with the sprint key. */
    private static final double AIM_SPEED = 1.0;

    private static final double AIM_SPRINT_SPEED = 2.5;
    /** The camera follows a shot at most this long. */
    private static final long FOLLOW_MAX_TICKS = 50;
    /** And stays a moment after the shot hit something. */
    private static final long FOLLOW_AFTER_HIT_TICKS = 12;
    /** The camera behind a shot without an attack of its own; it stands as far from the catch as the roll needs. */
    private static final ShotShow.View PLAIN_VIEW = new ShotShow.View(2.5, .3, 0);
    /** The camera behind a shot looks at a place this many blocks before it. */
    private static final double LOOK_PAST = 6;
    /** Ticks the camera glides from the shot to its view of the caught animal. */
    private static final int CAMERA_GLIDE_TICKS = 10;
    /** The same after a shot with an attack: the hunter has to be there before it strikes. */
    private static final int ATTACK_GLIDE_TICKS = 5;
    /** The view of a caught animal: so many blocks over it, or that much more where a ridge hides the ground. */
    private static final double VIEW_ABOVE = 1.5;

    private static final double VIEW_RAISED = 1.5;
    /** The camera goes back to the player this long after the caught animal burst. */
    private static final long CAMERA_BACK_TICKS = 6;
    /** Ticks the camera takes to glide from a caught animal back to the hunter. */
    private static final int CAMERA_RETURN_TICKS = 12;
    /** Longer than a sound goes on after the camera is back. */
    private static final long LAST_SOUNDS_TICKS = 100;
    /** From farther than this, in blocks, the client first has to load the land around the pen. */
    private static final double PEN_NEAR = 80;
    /** Ticks before the show at a pen starts: until its owner can look through the camera there. */
    private static final int PEN_LEAD_TICKS = 4;

    private static final int PEN_FAR_LEAD_TICKS = 24;

    private static final int WALL_EVERY_SECONDS = 4;
    /** The red wall is this many blocks thick, like the gates between the zones. */
    private static final int WALL_THICKNESS = 1;

    private static final float DEFAULT_FLY_SPEED = 0.1f;
    /** The spyglass must be held this long before releasing it shoots. */
    private static final int SNIPER_MIN_TICKS = 8;

    private static final int SNIPER_COOLDOWN_TICKS = 16;
    /** How often hidden and shown animals are recalculated, in ticks. */
    private static final int SIGHT_EVERY_TICKS = 4;
    /** The animals of an event are seen from one end of their zone to the other, also without a spyglass. */
    private static final double EVENT_SIGHT_SQUARED = 100 * 100;

    /** Effects of an event are for hunters this many blocks before or behind its zone, too. */
    private static final int EVENT_NEAR = 40;
    /** Hunters are told about the next event of their zone this many seconds before. */
    private static final int EVENT_SOON = 15;
    /** And nobody reads about one that is almost over. */
    private static final int EVENT_LATE = 6;

    /** How often animals that got out of their pen are put back, in ticks. */
    private static final int PEN_CHECK_TICKS = 5;
    /** Wild animals near the edge of their zone are turned back this often. */
    private static final int HERD_STEER_TICKS = 10;
    /** Glow colours a caught animal cycles through when its rarity is a rainbow. */
    private static final List<NamedTextColor> RAINBOW_GLOW = List.of(
            NamedTextColor.RED,
            NamedTextColor.GOLD,
            NamedTextColor.YELLOW,
            NamedTextColor.GREEN,
            NamedTextColor.AQUA,
            NamedTextColor.BLUE,
            NamedTextColor.LIGHT_PURPLE);
    /** A caught animal never grows bigger than this during its roll. */
    private static final double MAX_ROLL_SCALE = 4.0;
    /** Sparks sprayed at the muzzle and through a hit animal. */
    private static final int MUZZLE_SPARKS = 6;

    private static final int IMPACT_SPARKS = 18;
    /** How far a hit knocks the animal the way the shot flew, before the catch animation. */
    private static final double IMPACT_PUSH = 0.3;
    /** Ticks a hit animal glows white before the rarity colours. */
    private static final int IMPACT_FLASH_TICKS = 3;
    /** A giant of an event takes so long to shrink to its usual size. */
    private static final int SHRINK_TICKS = 10;
    /** Blocks between trail particles, so fast shots leave a solid line. */
    private static final double TRAIL_STEP = 0.5;

    /** Time of day at the safari with ghosts, and the darker one a legendary roll fades to. */
    private static final long TWILIGHT = 13_800;

    private static final long ROLL_NIGHT = 14_200;
    private static final int ROLL_NIGHT_TICKS = 12;

    private static final int SAVE_EVERY_SECONDS = 60;
    private static final int DAY_EVERY_SECONDS = 10;
    private static final int RANKING_EVERY_SECONDS = 60;

    private static final Component AIM_HINT = Text.text("<white>W/A/S/D</white> <gray>ruch tam, gdzie patrzysz •"
            + " <white>Sprint</white> <gray>szybciej •"
            + " <white>Shift</white> <gray>wyjście");

    private static final Sound CATCH_SOUND = sound("entity.player.levelup", 0.6f, 1.6f);
    private static final Sound ROLL_SOUND = sound("block.note_block.pling", 0.7f, 0.8f);
    private static final Sound DICE_SOUND = sound("block.amethyst_block.chime", 1.0f, 1.0f);
    private static final Sound RARE_SOUND = sound("ui.toast.challenge_complete", 0.8f, 1.0f);
    private static final Sound EPIC_SOUND = sound("item.totem.use", 0.7f, 1.0f);
    private static final Sound LEGEND_SOUND = sound("entity.lightning_bolt.thunder", 0.6f, 1.2f);
    private static final Sound UNLOCK_SOUND = sound("entity.player.levelup", 1.0f, 0.8f);
    private static final Sound LOCK_SOUND = sound("block.iron_trapdoor.close", 0.8f, 1.2f);
    private static final Sound BUY_SOUND = sound("entity.experience_orb.pickup", 0.8f, 1.0f);
    private static final Sound DENY_SOUND = sound("entity.villager.no", 0.8f, 1.0f);
    private static final Sound TELEPORT_SOUND = sound("entity.enderman.teleport", 0.6f, 1.3f);

    /**
     * A flying projectile. {@code attack} is what everybody sees instead of it, the same one for a whole volley and
     * drawn at the shot that {@code leads}; null when the hunters play without the resource pack.
     */
    record Shot(
            UUID shooter,
            Projectile projectile,
            double originX,
            double originZ,
            Zone farthest,
            Particle trail,
            boolean ownTrail,
            long firedTick,
            int offsetX,
            ShotAttack attack,
            boolean leads) {}

    /**
     * One copy of the map: its wild animals, bases and zone signs. Copy 0 is the first map; more
     * are built {@link Layout#ARENA_SPACING} blocks apart before every base is taken.
     */
    private final class Arena {

        final int index;
        final Herd herd;
        final Pens pens;
        final List<Entity> signs = new ArrayList<>();
        /** The keepers of the stalls. */
        final List<Figures.Figure> figures = new ArrayList<>();

        final Leaderboards leaderboards = new Leaderboards(store::skin);
        final CrateStands crateStands = new CrateStands();
        final MachineStands machineStands = new MachineStands();
        /** The events going on now in the zones of this copy. */
        final Map<Zone, ZoneShow> events = new EnumMap<>(Zone.class);
        /** Caught animals whose rolls go on; the last ones may be gone already. */
        final Set<Entity> rolled = new HashSet<>();

        int idleSeconds;
        TextDisplay clock;

        Arena(int index) {
            this.index = index;
            this.herd = new Herd(random, Layout.arenaOffset(index));
            this.pens = new Pens(glow, Layout.arenaOffset(index));
        }

        Location at(Point point) {
            return gameWorld.at(point, index);
        }

        int offset() {
            return Layout.arenaOffset(index);
        }

        void open(World world) {
            pens.build(world);
            clock = world.spawn(at(new Point(0.5, Layout.STAND_Y + 4, 7.5)), TextDisplay.class, display -> {
                display.setPersistent(false);
                display.addScoreboardTag(SIGN_TAG);
                display.setBillboard(Display.Billboard.VERTICAL);
                display.setShadowed(true);
                display.setLineWidth(310);
            });
            signs.add(clock);
            for (Zone zone : Zone.values()) {
                zoneSign(this, zone);
            }
            for (Shopkeeper shopkeeper : Shopkeeper.values()) {
                spawnShopkeeper(this, shopkeeper);
            }
            leaderboards.update(List.copyOf(ranking.values()));
            signs.addAll(leaderboards.spawn(world, offset()));
            signs.addAll(crateStands.spawn(world, offset(), SIGN_TAG, CrateShow.available(plugin.getServer())));
            signs.addAll(machineStands.spawn(world, offset(), SIGN_TAG));
        }

        boolean active() {
            return arenaOf.containsValue(this);
        }

        /** Starts the event of a zone, unless it is already going on. */
        boolean startEvent(Zone zone) {
            if (events.containsKey(zone)) {
                return false;
            }
            events.put(zone, new ZoneShow(ZoneEvent.of(zone), gameWorld.world(), offset(), herd, glow, random));
            return true;
        }

        void tickEvents() {
            if (events.isEmpty()) {
                return;
            }
            List<Player> hunters = hunters();
            for (Iterator<ZoneShow> iterator = events.values().iterator(); iterator.hasNext(); ) {
                ZoneShow show = iterator.next();
                Zone zone = show.event().zone();
                List<Player> near = hunters.stream()
                        .filter(player -> nearZone(player.getLocation().getZ(), zone) && !watchesRoll(player))
                        .toList();
                if (!goesOn(show, near)) {
                    iterator.remove();
                    tellCatches(show);
                }
            }
        }

        /** False once the event is over. One that cannot go on ends at once: it must never stop the game. */
        private boolean goesOn(ZoneShow show, List<Player> near) {
            try {
                return show.tick(near);
            } catch (RuntimeException failure) {
                plugin.getLogger().log(Level.SEVERE, show.event().title() + " had to end", failure);
                show.clear();
                return false;
            }
        }

        private List<Player> hunters() {
            List<Player> hunters = new ArrayList<>();
            arenaOf.forEach((id, copy) -> {
                Player player = copy == this ? plugin.getServer().getPlayer(id) : null;
                if (player != null && player.getWorld().equals(gameWorld.world())) {
                    hunters.add(player);
                }
            });
            return hunters;
        }

        private void clearEvents() {
            events.values().forEach(ZoneShow::clear);
            events.clear();
        }

        void clear() {
            signs.forEach(entity -> shopkeepers.remove(entity.getUniqueId()));
            clearEvents();
            herd.clear();
            pens.clear();
            signs.forEach(Entity::remove);
            signs.clear();
            figures.forEach(Figures.Figure::remove);
            figures.clear();
            leaderboards.forget();
            crateStands.clear();
            machineStands.clear();
            gameWorld.sleep(index);
        }
    }

    private final JavaPlugin plugin;
    private final HunterStore store;
    private final GameWorld gameWorld;
    private final RandomGenerator random;
    private final NamespacedKey itemKey;
    private final GlowTeams glow;
    private final LowySidebar sidebar;
    private final Map<UUID, Ranking.Entry> ranking = new HashMap<>();
    private final Set<UUID> players = new HashSet<>();
    private final List<Arena> arenas = new ArrayList<>();
    private final Map<UUID, Arena> arenaOf = new HashMap<>();
    /** Players waiting for a new copy of the map to be built. */
    private final Set<UUID> waiting = new java.util.LinkedHashSet<>();

    /** Hunters who have just come and do not see the map yet. */
    private final Map<UUID, LoadingScreen> loading = new HashMap<>();
    /** True while a copy is built or woken up, or an admin rebuilds all of them. */
    private boolean building;

    private final Map<UUID, Shot> shots = new HashMap<>();
    /** What each weapon's attack looks like. */
    private final ShotShows shows;
    /** Players standing at their own training spot. */
    private final Map<UUID, TrainingSession> training = new HashMap<>();
    /** Players in aiming mode: a camera that moves along the tunnel. */
    private final Set<UUID> aiming = new HashSet<>();
    /** The helper teams walking behind the players. */
    private final TeamFollowers helpers;
    /** Players whose camera follows their last shot. */
    private final Map<UUID, Follow> following = new HashMap<>();
    /** Players who look at a show that is not part of the hunt, like a crate that opens, and what ends it. */
    private final Map<UUID, Runnable> watching = new HashMap<>();
    /** Per player: how many catches of each species and rarity they made this visit. */
    private final Map<UUID, Map<String, Integer>> repeatCounts = new HashMap<>();
    /** The z of the red wall each player sees, at the end of their unlocked zones. */
    private final Map<UUID, Integer> walls = new HashMap<>();
    /** Runs after every catch, for example to drop a free crate key. */
    private BiConsumer<Player, Hunter> afterCatch = (player, hunter) -> {};
    /** Told when a player uses a hotbar item (its id) or clicks a trader ("handlarz:" and the kind). */
    private BiConsumer<Player, String> onSignal = (player, signal) -> {};

    private Consumer<List<Ranking.Entry>> onRanking = entries -> {};

    /**
     * A camera following a shot, and where it goes back to. The player spectates an invisible
     * display entity moved by the server every tick; the client glides displays between their
     * positions, so the camera flies smoothly (spectating the arrow itself jerked).
     */
    private static final class Follow {
        final ItemDisplay camera;
        /** Set when the camera flies slowly: over a pen or around a roll. */
        SteadyDisplay<ItemDisplay> steady;

        final Projectile projectile;
        final Location back;
        final long since;
        /** How the camera follows this shot: far behind a dragon, close to a plain arrow. */
        ShotShow.View view = PLAIN_VIEW;
        /** Where the camera watches the caught animal from, before it moves with the roll. */
        Location watch;
        /** Blocks this place is higher than usual, to look over a ridge. */
        double raised;
        /** The animal whose roll the camera shows; it is alone in the picture. */
        Entity caught;
        /** Catches of other hunters, out of this picture for as long as it lasts. */
        final List<Entity> away = new ArrayList<>();
        /** What Shift does during that roll. */
        Runnable skip = () -> {};

        long goneAt = -1;
        /** True once the player looks through the camera; false again if they left it with Shift. */
        boolean attached;
        /** Set when the shot caught an animal: the camera shows its roll and goes back at this tick. */
        long releaseAt = -1;
        /** Set when there is no shot: the camera flies over the player's new pen. */
        PenFlight flight;

        Follow(ItemDisplay camera, Projectile projectile, Location back, long since) {
            this.camera = camera;
            this.projectile = projectile;
            this.back = back;
            this.since = since;
        }

        /** Where the player looks from while the camera follows the shot, films the roll or flies over a pen. */
        Location eye() {
            return steady == null ? camera.getLocation() : steady.at();
        }
    }

    /** A camera over a pen that was just made bigger, from tick {@code start} on. */
    private record PenFlight(Plot plot, Arena arena, PenStyle style, int slots, int height, long start, boolean far) {
        Location at(double tick) {
            PenView.Shot shot = PenView.at(plot, height, tick);
            Location view = arena.at(shot.at());
            view.setYaw(shot.yaw());
            view.setPitch(shot.pitch());
            return view;
        }
    }

    private long ticks;
    private long seconds;
    /** The season of the last ranking, to see when the next one starts. */
    private YearMonth rankedSeason;

    private final Set<UUID> twilight = new HashSet<>();
    private static final int[] STREAMER = {0xff536c, 0xffaa43, 0xffec74, 0x66ee85, 0x5ddfff, 0xa184ff};
    private SafariEvent safari;
    private SafariEvent previousSafari;

    HuntGame(JavaPlugin plugin, HunterStore store, GameWorld gameWorld, RandomGenerator random) {
        this.plugin = plugin;
        this.store = store;
        this.gameWorld = gameWorld;
        this.random = random;
        this.itemKey = new NamespacedKey(plugin, "lowy_item");
        this.glow = new GlowTeams(plugin.getServer().getScoreboardManager().getMainScoreboard());
        this.helpers = new TeamFollowers(glow);
        this.shows = new ShotShows(plugin, random, this::crowd);
        this.sidebar = new LowySidebar(plugin.getServer(), glow);
    }

    private static Sound sound(String key, float volume, float pitch) {
        return Sound.sound(Key.key(key), Sound.Source.MASTER, volume, pitch);
    }

    void afterCatch(BiConsumer<Player, Hunter> action) {
        afterCatch = action;
    }

    void onSignal(BiConsumer<Player, String> action) {
        onSignal = action;
    }

    /** Gets every new reading of the saves (once a minute, main thread), for the contest. */
    void onRanking(Consumer<List<Ranking.Entry>> action) {
        onRanking = action;
    }

    GameWorld gameWorld() {
        return gameWorld;
    }

    HunterStore store() {
        return store;
    }

    boolean playing(Player player) {
        return players.contains(player.getUniqueId());
    }

    boolean playing(UUID playerId) {
        return players.contains(playerId);
    }

    int playerCount() {
        return players.size();
    }

    Optional<Hunter> hunter(Player player) {
        return store.get(player.getUniqueId());
    }

    private Optional<Arena> arena(Player player) {
        return Optional.ofNullable(arenaOf.get(player.getUniqueId()));
    }

    /**
     * For the admin command that rebuilds every copy: no copy is built or woken up until {@link #open}. False if one
     * is just now.
     */
    boolean startRebuild() {
        if (building) {
            return false;
        }
        building = true;
        return true;
    }

    /** True for entities the game spawned, so that leftovers after a crash can be told apart. */
    boolean isTracked(Entity entity) {
        for (Arena arena : arenas) {
            if (arena.herd.species(entity).isPresent() || arena.pens.owns(entity) || arena.signs.contains(entity)) {
                return true;
            }
        }
        return false;
    }

    static boolean isGameEntity(Entity entity) {
        Set<String> tags = entity.getScoreboardTags();
        return tags.contains(Herd.TAG)
                || tags.contains(Pens.TAG)
                || tags.contains(SIGN_TAG)
                || tags.contains(TeamFollowers.TAG)
                || tags.contains(RollBlocks.TAG);
    }

    /**
     * True for a mob with no tags at all: natural spawns are blocked in the game world, so such a
     * mob is a rider vanilla once put on one of our animals (it fell off when the animal was caught).
     */
    static boolean isLeftoverRider(Entity entity) {
        return entity instanceof Mob && entity.getScoreboardTags().isEmpty();
    }

    boolean isWild(Entity entity) {
        return wild(entity).isPresent();
    }

    private Optional<Arena> wild(Entity entity) {
        for (Arena arena : arenas) {
            if (arena.herd.species(entity).isPresent()) {
                return Optional.of(arena);
            }
        }
        return Optional.empty();
    }

    private Optional<Arena> signOwner(Entity entity) {
        for (Arena arena : arenas) {
            if (arena.pens.signClick(entity).isPresent()) {
                return Optional.of(arena);
            }
        }
        return Optional.empty();
    }

    /**
     * Opens the map for players. Call once the world is built. The first copy gets ready within a second, also when
     * nobody plays (see {@link #keepStock}).
     */
    void open() {
        World world = gameWorld.world();
        building = false;
        arenas.forEach(Arena::clear);
        arenas.clear();
        arenaOf.clear();

        // Leftovers from a crash: nothing of ours is saved with the world, but be sure.
        for (Entity entity : world.getEntities()) {
            if (isGameEntity(entity) || isLeftoverRider(entity)) {
                entity.remove();
            }
        }
        refreshRanking();
        for (UUID playerId : List.copyOf(players)) {
            Player player = plugin.getServer().getPlayer(playerId);
            if (player != null) {
                enter(player, true);
            }
        }
    }

    /** The keepers of the stalls behind the five plots: figures of the resource pack, without it villagers. */
    enum Shopkeeper {
        BRON("rusznikarz", "<gold><b>Rusznikarz</b>", "<gray>broń", Villager.Profession.WEAPONSMITH, Material.BOW),
        ULEPSZENIA(
                "optyk",
                "<aqua><b>Optyk</b>",
                "<gray>ulepszenia i mnożniki",
                Villager.Profession.CARTOGRAPHER,
                Material.CONDUIT),
        TARCZE(
                "platnerz",
                "<gold><b>Płatnerz</b>",
                "<gray>tarcze treningowe",
                Villager.Profession.FLETCHER,
                Material.TARGET),
        ZWIERZETA(
                "hodowca",
                "<green><b>Hodowca</b>",
                "<gray>zwierzęta i zagroda",
                Villager.Profession.SHEPHERD,
                Material.HAY_BLOCK),
        BANKIER(
                "bankier",
                "<gold><b>Bankier</b>",
                "<gray>sklep odrodzeń",
                Villager.Profession.LIBRARIAN,
                Material.GOLD_BLOCK),
        /** Not at a stall: in the {@link DarkCorner}. */
        KLASY(
                "paser",
                "<light_purple><b>Typek w kapturze</b>",
                "<gray>klasy łowców",
                Villager.Profession.NITWIT,
                Material.ENDER_EYE);

        /** The name of the figure in resourcepack/npc/lowcy.py. */
        final String figure;

        final String name;
        final String sells;
        final Villager.Profession profession;
        /** The big sign of the trade above the stall. */
        final Material sign;

        Shopkeeper(String figure, String name, String sells, Villager.Profession profession, Material sign) {
            this.figure = figure;
            this.name = name;
            this.sells = sells;
            this.profession = profession;
            this.sign = sign;
        }

        Point stands() {
            return this == KLASY ? DarkCorner.seller() : Stalls.keeper(ordinal());
        }

        Point nameAt() {
            return this == KLASY ? DarkCorner.name() : Stalls.name(ordinal());
        }
    }

    /** Scoreboard tag of the spinning signs above the stalls. */
    private static final String STALL_SIGN_TAG = "lowy_stragan";
    /** The signs above the stalls turn this much every second, gliding in between. */
    private static final float STALL_SIGN_TURN = 60f;

    private final Map<UUID, Shopkeeper> shopkeepers = new HashMap<>();
    private final Whispers whispers = new Whispers();
    /** How long the words of a whisper stay over the seller's head. */
    private static final long WHISPER_TICKS = 80;

    private void spawnShopkeeper(Arena arena, Shopkeeper kind) {
        // Behind the counter of their stall, facing the plaza and the spawn.
        Location at = arena.at(kind.stands());
        at.setYaw(0f);
        World world = gameWorld.world();
        Entity keeper = figure(arena, kind, at).orElseGet(() -> villager(kind, at));
        arena.signs.add(keeper);
        shopkeepers.put(keeper.getUniqueId(), kind);
        // The stall's name on the front of its awning, readable from the spawn.
        Component name = Text.text(kind.name + "\n" + kind.sells + "\n<yellow>Kliknij handlarza");
        arena.signs.add(world.spawn(arena.at(kind.nameAt()), TextDisplay.class, display -> {
            display.setBillboard(Display.Billboard.FIXED);
            display.setRotation(0f, 0f);
            display.setPersistent(false);
            display.addScoreboardTag(SIGN_TAG);
            display.text(name);
            display.setShadowed(true);
            display.setBackgroundColor(Color.fromARGB(120, 0, 0, 0));
            display.setTransformation(new Transformation(
                    new Vector3f(), new AxisAngle4f(), new Vector3f(1.1f, 1.1f, 1.1f), new AxisAngle4f()));
        }));
        if (kind == Shopkeeper.KLASY) {
            // Whoever works in the dark has no sign.
            return;
        }
        // A big sign of the trade spinning above the roof: a bow, a conduit (a lens), a target, hay.
        arena.signs.add(world.spawn(arena.at(Stalls.sign(kind.ordinal())), ItemDisplay.class, display -> {
            display.setPersistent(false);
            display.addScoreboardTag(SIGN_TAG);
            display.addScoreboardTag(STALL_SIGN_TAG);
            // A 3D model: the gunsmith shows a bow from the resource pack, the others blocks.
            display.setItemStack(
                    kind == Shopkeeper.BRON ? weaponItem(Weapon.LUK_SMOKA, Outfit.PLAIN) : ItemStack.of(kind.sign));
            display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            display.setTeleportDuration(20);
            display.setTransformation(new Transformation(
                    new Vector3f(), new AxisAngle4f(), new Vector3f(13f, 13f, 13f), new AxisAngle4f()));
        }));
    }

    /** How big the keepers are drawn: the goods they work with lie on the counter then. */
    private static final float KEEPER_SCALE = 1.5f;
    /** They stand a little further back than a villager, so that no arm goes into the counter. */
    private static final double KEEPER_BACK = .12;

    /** The figure of a keeper and the box around it that takes the clicks, over the counter too. */
    private Optional<Entity> figure(Arena arena, Shopkeeper kind, Location at) {
        Figures figures = plugin.getServer().getServicesManager().load(Figures.class);
        if (figures == null) return Optional.empty();
        var place = new Figures.Place(at.getWorld().getUID(), at.getX(), at.getY(), at.getZ() - KEEPER_BACK, 0);
        return figures.place("lowcy/" + kind.figure, place, Figures.Style.of(KEEPER_SCALE))
                .map(figure -> {
                    arena.figures.add(figure);
                    return at.getWorld().spawn(at.clone().add(0, 0, .3), Interaction.class, box -> {
                        box.setPersistent(false);
                        box.addScoreboardTag(SIGN_TAG);
                        box.setInteractionWidth(2.4f);
                        box.setInteractionHeight(3.6f);
                        box.setResponsive(true);
                    });
                });
    }

    private static Villager villager(Shopkeeper kind, Location at) {
        return at.getWorld().spawn(at, Villager.class, villager -> {
            villager.setPersistent(false);
            villager.addScoreboardTag(SIGN_TAG);
            villager.setAI(false);
            villager.setInvulnerable(true);
            villager.setSilent(true);
            villager.setProfession(kind.profession);
            villager.setVillagerLevel(5);
            villager.customName(Text.text(kind.name));
            villager.setCustomNameVisible(false);
        });
    }

    /** Every second: the seller in the hood calls hunters who come near his corner; only they see and hear it. */
    private void whisper(Arena arena) {
        Location corner = arena.at(DarkCorner.seller());
        for (Player player : arena.hunters()) {
            // Beginners have the tutorial to follow first.
            if (busy(player)
                    || hunter(player).isEmpty()
                    || TutorialStep.of(hunter(player).get().tutorial()).isPresent()) {
                continue;
            }
            whispers.hear(player.getUniqueId(), player.getLocation().distance(corner), seconds)
                    .ifPresent(line -> whisper(player, arena, line));
        }
    }

    private void whisper(Player player, Arena arena, Whispers.Line line) {
        Location corner = arena.at(DarkCorner.seller());
        player.playSound(
                Sound.sound(Key.key("mchosting", line.sound()), Sound.Source.NEUTRAL, 1.2f, 1f),
                corner.x(),
                corner.y() + 2.5,
                corner.z());
        TextDisplay bubble = corner.getWorld().spawn(arena.at(DarkCorner.whisper()), TextDisplay.class, display -> {
            display.setVisibleByDefault(false);
            display.setPersistent(false);
            display.addScoreboardTag(SIGN_TAG);
            display.setBillboard(Display.Billboard.CENTER);
            display.text(Text.text("<#2a1a3c><b>" + line.words()));
            display.setBackgroundColor(Color.fromARGB(235, 246, 240, 255));
            display.setBrightness(new Display.Brightness(15, 15));
            // As big as fits under the cloth.
            display.setTransformation(new Transformation(
                    new Vector3f(), new AxisAngle4f(), new Vector3f(1.2f, 1.2f, 1.2f), new AxisAngle4f()));
        });
        player.showEntity(plugin, bubble);
        plugin.getServer().getScheduler().runTaskLater(plugin, bubble::remove, WHISPER_TICKS);
    }

    /** Every second: the signs above the stalls turn a little; the client glides them round. */
    private void spinStallSigns(Arena arena) {
        for (Entity sign : arena.signs) {
            if (sign.isValid() && sign.getScoreboardTags().contains(STALL_SIGN_TAG)) {
                sign.setRotation(sign.getLocation().getYaw() + STALL_SIGN_TURN, 0f);
            }
        }
    }

    /** A click on a keeper of a stall opens their part of the shop. */
    boolean clickShopkeeper(Player player, Entity clicked, Menus menus) {
        Shopkeeper kind = shopkeepers.get(clicked.getUniqueId());
        if (kind == null || !playing(player)) {
            return false;
        }
        onSignal.accept(player, "handlarz:" + kind.name());
        hunter(player).ifPresent(hunter -> {
            switch (kind) {
                case BRON -> menus.weapons(player, hunter);
                case ULEPSZENIA -> menus.upgrades(player, hunter);
                case TARCZE -> menus.targets(player, hunter);
                case ZWIERZETA -> menus.pen(player, hunter);
                case BANKIER -> menus.bank(player, hunter);
                case KLASY -> menus.classes(player, hunter);
            }
        });
        return true;
    }

    /** The zone's name, big and high in the tunnel, readable from the stand. */
    private void zoneSign(Arena arena, Zone zone) {
        String color = zone.color();
        Component text = Text.text("<" + color + "><b>" + zone.displayName() + "</b></" + color
                + ">\n<gray>zasięg od <white>" + Text.number(zone.requiredRange()) + "\n<aqua>"
                + Species.countLabel(zone));
        float scale = 5f;
        Consumer<TextDisplay> setup = display -> {
            display.setBillboard(Display.Billboard.VERTICAL);
            display.setPersistent(false);
            display.addScoreboardTag(SIGN_TAG);
            display.text(text);
            display.setShadowed(true);
            display.setViewRange(8f);
            display.setBackgroundColor(Color.fromARGB(120, 0, 0, 0));
            display.setTransformation(new Transformation(
                    new Vector3f(), new AxisAngle4f(), new Vector3f(scale, scale, scale), new AxisAngle4f()));
        };
        arena.signs.add(gameWorld.world().spawn(arena.at(Layout.zoneLabel(zone)), TextDisplay.class, setup));
    }

    /**
     * A copy of the map for a new player: theirs if they have one, else the first with a free base.
     * Empty when every base is taken.
     */
    private Optional<Arena> pickArena(UUID playerId) {
        Arena current = arenaOf.get(playerId);
        if (current != null) {
            return Optional.of(current);
        }
        int index = TunnelPool.next(seats());
        for (Arena arena : arenas) {
            if (arena.index == index) {
                return Optional.of(arena);
            }
        }
        if (!building && index < Layout.MAX_ARENAS) {
            prepareArena(index);
        }
        return Optional.empty();
    }

    /** The copies that are awake and how many hunters have a seat in each. */
    private Map<Integer, Integer> seats() {
        Map<Integer, Integer> seats = new HashMap<>();
        for (Arena arena : arenas) {
            seats.put(
                    arena.index,
                    arena.pens.hasFreePlot()
                            ? java.util.Collections.frequency(arenaOf.values(), arena)
                            : Layout.PLOT_COUNT);
        }
        return seats;
    }

    /** Every second: gets the next copy ready before anybody needs it, so that nobody waits for one. */
    private void keepStock() {
        Map<Integer, Integer> seats = seats();
        int index = TunnelPool.asleep(seats);
        if (!building && index < Layout.MAX_ARENAS && TunnelPool.needsAnother(seats)) {
            prepareArena(index);
        }
    }

    /** Serialize construction and wake-up. Each completion drains the queue in arrival order. */
    private void prepareArena(int index) {
        building = true;
        World world = gameWorld.world();
        boolean fresh = index >= gameWorld.arenas();
        plugin.getLogger().info((fresh ? "Building" : "Waking") + " tunnel " + index);
        gameWorld.wake(index, () -> {
            Runnable finish = () -> {
                if (fresh) {
                    gameWorld.markBuilt(index + 1);
                }
                Arena arena = new Arena(index);
                arena.open(world);
                arenas.add(arena);
                building = false;
                for (UUID id : List.copyOf(waiting)) {
                    Player player = plugin.getServer().getPlayer(id);
                    if (player != null && player.isOnline()) {
                        enter(player, true);
                        if (building) {
                            break;
                        }
                    }
                    waiting.remove(id);
                }
            };
            if (fresh) {
                MapBuilder.build(plugin, world, Layout.arenaOffset(index), finish);
            } else {
                int offset = Layout.arenaOffset(index);
                MapBuilder.upgradeSquare(
                        plugin, world, offset, () -> MapBuilder.upgradeTunnel(plugin, world, offset, finish));
            }
        });
    }

    /** True if both hunt in the same copy of the map. */
    boolean sameCopy(Player one, Player other) {
        Arena arena = arenaOf.get(one.getUniqueId());
        return arena != null && arena == arenaOf.get(other.getUniqueId());
    }

    /** True if the friend's copy of the map has a seat for one more hunter. */
    boolean hasRoomBy(Player friend) {
        Arena arena = arenaOf.get(friend.getUniqueId());
        return arena != null && Layout.hasRoom(seats().get(arena.index));
    }

    /** True while a window would get in the way: a menu is open, or the player watches a roll or the loading screen. */
    boolean busy(Player player) {
        UUID id = player.getUniqueId();
        return cameraAway(id)
                || loading.containsKey(id)
                || player.getOpenInventory().getType() != InventoryType.CRAFTING;
    }

    /** A friend can only visit a tunnel with an available place, from the lobby or from another tunnel. */
    boolean joinFriend(Player player, Player friend) {
        Arena target = arenaOf.get(friend.getUniqueId());
        if (target == null || !gameWorld.contains(friend.getWorld())) {
            return false;
        }
        if (sameCopy(player, friend)) {
            stopTraining(player, false);
            endShow(player);
            stopFollowing(player);
            stopAiming(player, false);
            return player.teleport(beside(friend, target));
        }
        return hasRoomBy(friend) && hunter(player).isPresent() && seat(player, target, beside(friend, target));
    }

    /** Moves two hunters into a copy of the map with room for both. False if none is ready yet. */
    boolean moveTogether(Player joiner, Player friend) {
        Map<Integer, Integer> others = seats();
        for (Player player : List.of(joiner, friend)) {
            Arena left = arenaOf.get(player.getUniqueId());
            if (left != null) {
                others.merge(left.index, -1, Integer::sum);
            }
        }
        OptionalInt index = TunnelPool.together(others, 2);
        Optional<Arena> target = arenas.stream()
                .filter(arena -> index.isPresent() && arena.index == index.getAsInt())
                .findFirst();
        if (target.isEmpty() || hunter(joiner).isEmpty() || hunter(friend).isEmpty()) {
            return false;
        }
        for (Player player : List.of(friend, joiner)) {
            if (arenaOf.get(player.getUniqueId()) != target.get()) {
                seat(player, target.get(), gameWorld.spawn(target.get().index));
            }
        }
        return sameCopy(joiner, friend);
    }

    /** Next to a friend on the plaza; at the spawn if they stand where others cannot. */
    private Location beside(Player friend, Arena arena) {
        UUID id = friend.getUniqueId();
        boolean apart = aiming.contains(id) || training.containsKey(id) || cameraAway(id);
        return apart || outOfBounds(friend) ? gameWorld.spawn(arena.index) : friend.getLocation();
    }

    /** Puts a player into a copy with a free seat. A hunter from another copy brings their pen along. */
    private boolean seat(Player player, Arena target, Location at) {
        UUID id = player.getUniqueId();
        boolean hunting = playing(player);
        OptionalInt pen = OptionalInt.empty();
        if (hunting) {
            Arena before = arenaOf.get(id);
            pen = before == null ? pen : before.pens.plotOf(id);
            player.closeInventory();
            leaveCopy(player);
        }
        arenaOf.put(id, target);
        if (!bring(player, at)) {
            arenaOf.remove(id, target);
            if (hunting) {
                enter(player, true);
            }
            return false;
        }
        if (pen.isPresent()) {
            OptionalInt plot = target.pens.assign(id, pen.getAsInt());
            hunter(player)
                    .filter(hunter -> plot.isPresent())
                    .ifPresent(hunter -> target.pens.board(gameWorld.world(), plot.getAsInt(), hunter.target()));
        }
        if (hunting || !playing(player)) {
            enter(player, false);
        }
        return playing(player);
    }

    /** Teleports a hunter who comes to a copy of the map, behind the loading screen. */
    private boolean bring(Player player, Location to) {
        LoadingScreen screen = new LoadingScreen(player, to);
        screen.cover();
        if (!player.teleport(to)) {
            screen.drop();
            return false;
        }
        loading.put(player.getUniqueId(), screen);
        return true;
    }

    /** Puts the player into the game: items, a base and (if asked) the spawn. */
    void enter(Player player, boolean teleport) {
        if (!gameWorld.ready()) {
            player.sendMessage(Text.text("<red>Łowcy Okazów nie są jeszcze gotowi. Wróć niedługo!"));
            return;
        }
        Optional<Hunter> found = hunter(player);
        if (found.isEmpty()) {
            player.sendMessage(Text.text("<red>Nie udało się wczytać Twojej gry. Wejdź ponownie na serwer."));
            return;
        }
        Hunter hunter = found.get();
        UUID playerId = player.getUniqueId();
        Optional<Arena> picked = pickArena(playerId);
        if (picked.isEmpty()) {
            if (!building) {
                player.sendMessage(Text.text("<red>Brak miejsca w świecie Łowców."));
            } else if (waiting.add(playerId)) {
                player.sendMessage(Text.text("<yellow>Przygotowujemy tunel. Przeniesiemy Cię tam automatycznie."));
            }
            return;
        }
        waiting.remove(playerId);
        endShow(player);
        Arena arena = picked.get();
        arena.idleSeconds = 0;
        Arena before = arenaOf.put(playerId, arena);
        boolean first = players.add(playerId);
        equip(player, hunter);
        if (teleport || (before != null && before != arena)) {
            bring(player, gameWorld.spawn(arena.index));
        }
        sidebar.show(player, hunter);
        refreshSigns(arena);
        OptionalInt plot = arena.pens.plotOf(playerId);
        refreshPen(player, hunter);
        walls.remove(playerId);
        showWall(player, hunter, arena);
        if (!first) {
            return;
        }
        rememberSkin(player);
        LowyGameEntry.recordSession(plugin.getServer(), playerId);
        player.sendMessage(Text.text("<green><b>Łowcy Okazów</b> <gray>• strzelaj do zwierząt, a trafione trafią do"
                + " Twojej zagrody i będą zarabiać monety co sekundę."));
        if (hunter.caught() == 0) {
            player.sendMessage(Text.text("<gray>Celuj z podestu w zwierzęta w tunelu. Im dalszy strzał, tym większa"
                    + " szansa na rzadką odmianę."));
            player.sendMessage(Text.text("<gray>Wejdź na <gold>deskę na krawędzi podestu</gold>: tryb celownika."
                    + " <white>W/A/S/D</white> przesuwa Cię tam, gdzie patrzysz, <white>Shift</white> wychodzi."));
            player.sendMessage(Text.text("<gray>Przy Twojej zagrodzie jest <aqua>strzelnica</aqua>: stań na złotym"
                    + " bloku, a broń strzela sama. Złote pole na tarczy daje <gold>3 razy więcej zasięgu</gold>."
                    + " Zasięg otwiera dalsze strefy z lepszymi zwierzętami."));
        }
        player.sendMessage(
                Text.text("<light_purple>Kompanów do drużyny wybierasz w ekwipunku: naciśnij <white>E</white>."));
        if (hunter.extras().takeGift()) {
            player.sendMessage(extrasLink("<aqua>🎁 Masz ślad strzału, więc <white>Wstęga</white> jest Twoja za darmo!"
                    + " <white><u>Kliknij tutaj</u></white>, a wybierzesz jej wzór."));
        }
        if (plot.isPresent()) {
            player.sendMessage(Text.text("<gray>Twoja zagroda jest podpisana Twoim nickiem, za placem."));
        } else if (arena.pens.hasFreePlot()) {
            player.sendMessage(Text.text("<yellow>Wybierz zagrodę: za placem podejdź do jednej z <green>wolnych"
                    + " zagród</green>, a stanie się Twoja."));
        } else {
            player.sendMessage(Text.text(
                    "<yellow>Wszystkie zagrody są zajęte, więc Twoich zwierząt nie widać, ale i tak zarabiają."));
        }
    }

    void cancelWaiting(Player player) {
        waiting.remove(player.getUniqueId());
    }

    /** Back to the hub. */
    void leave(Player player) {
        waiting.remove(player.getUniqueId());
        end(player);
        clearItems(player);
        LobbyService lobby = plugin.getServer().getServicesManager().load(LobbyService.class);
        if (lobby != null) {
            lobby.sendToLobby(player.getUniqueId());
        } else {
            player.teleport(plugin.getServer().getWorlds().getFirst().getSpawnLocation());
        }
    }

    /** The player went to another world some other way (a command, a portal). */
    void leftWorld(Player player) {
        if (players.contains(player.getUniqueId())) {
            end(player);
            clearItems(player);
        }
    }

    /** The player left the server. */
    void quit(Player player) {
        waiting.remove(player.getUniqueId());
        end(player);
    }

    private void end(Player player) {
        UUID playerId = player.getUniqueId();
        repeatCounts.remove(playerId);
        whispers.forget(playerId);
        if (!players.remove(playerId)) {
            uncover(playerId);
            return;
        }
        leaveCopy(player);
        sidebar.hide(player);
        RollMusic.leave(player);
        endTwilight(player);
        player.removePotionEffect(PotionEffectType.NIGHT_VISION);
        player.removePotionEffect(PotionEffectType.SPEED);
        player.sendActionBar(Component.empty());
        rememberSkin(player);
        store.save(playerId);
        if (Ranking.podium(ranking.values()).stream()
                .anyMatch(entry -> entry.playerId().equals(playerId))) {
            // Their figure on the podium keeps its skin: read it back from the save just written.
            refreshRanking();
        }
    }

    private void uncover(UUID playerId) {
        LoadingScreen screen = loading.remove(playerId);
        if (screen != null) {
            screen.drop();
        }
    }

    /** Ends what the hunter does in their copy of the map, and gives back their seat and pen. */
    private void leaveCopy(Player player) {
        UUID playerId = player.getUniqueId();
        uncover(playerId);
        stopTraining(player, false);
        endShow(player);
        stopFollowing(player);
        stopAiming(player, false);
        shows.letGo(player);
        helpers.remove(playerId);
        hideWall(player);
        Arena arena = arenaOf.remove(playerId);
        if (arena == null) {
            return;
        }
        for (Entity entity : arena.herd.entities()) {
            player.showEntity(plugin, entity);
        }
        arena.pens.showSigns(plugin, player, OptionalInt.empty());
        if (gameWorld.ready()) {
            arena.pens.release(gameWorld.world(), playerId);
        }
        refreshSigns(arena);
    }

    /** Keeps the skin the player wears now for their save, so the podium shows it after they leave. */
    private void rememberSkin(Player player) {
        for (ProfileProperty property : player.getPlayerProfile().getProperties()) {
            if ("textures".equals(property.getName())) {
                store.rememberSkin(player.getUniqueId(), property.getValue(), property.getSignature());
            }
        }
    }

    private void clearItems(Player player) {
        player.getInventory().clear();
    }

    private void equip(Player player, Hunter hunter) {
        PlayerInventory inventory = player.getInventory();
        inventory.clear();
        player.setGameMode(GameMode.ADVENTURE);
        player.setAllowFlight(false);
        player.setFlying(false);
        player.setFireTicks(0);
        player.setFoodLevel(20);
        player.setSaturation(5f);
        player.clearActivePotionEffects();
        player.addPotionEffect(
                new PotionEffect(PotionEffectType.SPEED, PotionEffect.INFINITE_DURATION, 0, true, false, false));
        // The far zones of the tunnel are dark, so players see as in daylight while they play.
        player.addPotionEffect(
                new PotionEffect(PotionEffectType.NIGHT_VISION, PotionEffect.INFINITE_DURATION, 0, true, false, false));
        AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth != null) {
            player.setHealth(maxHealth.getValue());
        }
        inventory.setItem(WEAPON_SLOT, weaponItem(hunter));
        giveSpyglass(player, hunter);
        inventory.setItem(
                PENS_SLOT,
                tagged(
                        Material.LEAD,
                        "<green>Twoje zwierzęta <gray>(kliknij)",
                        List.of("<gray>Wstaw, zabierz lub sprzedaj zwierzęta", "<gray>w swojej zagrodzie."),
                        ITEM_PENS));
        inventory.setItem(
                MENU_SLOT,
                tagged(
                        Material.EMERALD,
                        "<aqua>Sklep za mcoiny <gray>(kliknij)",
                        List.of(
                                "<gray>Skrzynki, klucze i dodatki do strzału.",
                                "<gray>Broń i ulepszenia kupisz u handlarzy",
                                "<gray>na targu za działkami."),
                        ITEM_MENU));
        inventory.setItem(
                TRAVEL_SLOT,
                tagged(
                        Material.RECOVERY_COMPASS,
                        "<light_purple>Podróż do krain <gray>(kliknij)",
                        List.of("<gray>Przenosi Cię do wybranej krainy", "<gray>w trybie celownika."),
                        ITEM_TRAVEL));
        giveRebirthItem(player, hunter);
        giveTeleportCompass(player, hunter);
        inventory.setItem(
                BOOK_SLOT,
                tagged(
                        Material.WRITABLE_BOOK,
                        "<aqua>Księga okazów <gray>(kliknij)",
                        List.of("<gray>Złapane gatunki każdej krainy", "<gray>i nagrody za pełne strony."),
                        ITEM_BOOK));
        inventory.setItem(
                LEAVE_SLOT,
                BookGlyphs.door(
                        player.getServer(), tagged(Material.OAK_DOOR, "<red>Wróć do huba", List.of(), ITEM_LEAVE)));
        inventory.setItem(ARROW_SLOT, ItemStack.of(Material.ARROW, ARROWS));
        inventory.setHeldItemSlot(WEAPON_SLOT);
    }

    /** The star of rebirths; it glows once a rebirth is open. */
    void giveRebirthItem(Player player, Hunter hunter) {
        ItemStack stack = tagged(
                Material.NETHER_STAR,
                "<light_purple>Odrodzenie <gray>(kliknij)",
                List.of("<gray>Droga przez krainy i co da", "<gray>następne odrodzenie."),
                ITEM_REBIRTH);
        stack.editMeta(meta -> meta.setEnchantmentGlintOverride(hunter.canRebirth()));
        player.getInventory().setItem(REBIRTH_SLOT, stack);
    }

    /** The teleport compass, once the player has bought it in the rebirth shop. */
    void giveTeleportCompass(Player player, Hunter hunter) {
        if (hunter.level(RebirthPerk.KOMPAS) == 0) {
            player.getInventory().setItem(TELEPORT_SLOT, null);
            return;
        }
        player.getInventory()
                .setItem(
                        TELEPORT_SLOT,
                        tagged(
                                Material.COMPASS,
                                "<aqua>Kompas teleportacji <gray>(kliknij)",
                                List.of(
                                        "<gray>Przenosi Cię od razu do handlarza,",
                                        "<gray>Twojej zagrody, topek albo skrzyń."),
                                ITEM_TELEPORT));
    }

    /** Gives the player their newest weapon after buying one. */
    void giveWeapon(Player player, Weapon weapon) {
        player.playSound(shows.voice(weapon));
        hunter(player).ifPresent(hunter -> {
            player.getInventory().setItem(WEAPON_SLOT, weaponItem(hunter));
            giveSpyglass(player, hunter);
        });
    }

    /** The extras of the hunter's shots changed: their weapon looks different now. */
    void updateWeapon(Player player) {
        if (!isTraining(player)) {
            hunter(player).ifPresent(hunter -> player.getInventory().setItem(WEAPON_SLOT, weaponItem(hunter)));
        }
    }

    /** The spyglass, once the player has bought its first level. */
    void giveSpyglass(Player player, Hunter hunter) {
        int level = hunter.level(Upgrade.LUNETA);
        if (level == 0) {
            player.getInventory().setItem(SPYGLASS_SLOT, null);
            return;
        }
        ItemStack stack = tagged(
                Material.SPYGLASS,
                "<aqua>Luneta snajpera <gray>(poziom " + level + ")",
                List.of(
                        "<gray>Przytrzymaj prawy przycisk: przybliżenie",
                        "<gray>i widzisz zwierzęta do <white>" + Upgrade.sight(level, true) + " m</white>.",
                        "<yellow>Puść, aby strzelić tam, gdzie celujesz.",
                        "",
                        "<gray>Strzela Twoją bronią: <white>" + hunter.weapon().displayName(),
                        "<gray>Ma <white>to samo szczęście i szybkość strzału</white>",
                        "<gray>co Twoja broń (plus premia za odległość)."),
                ITEM_SPYGLASS);
        stack.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
        player.getInventory().setItem(SPYGLASS_SLOT, stack);
    }

    /** The weapon a hunter uses, with the sparks around it if they wear them. */
    private ItemStack weaponItem(Hunter hunter) {
        return weaponItem(hunter.weapon(), hunter.extras().outfit());
    }

    private ItemStack weaponItem(Weapon weapon, Outfit outfit) {
        return weaponItem(WeaponLook.material(weapon), weapon, outfit);
    }

    private ItemStack weaponItem(Material material, Weapon weapon, Outfit outfit) {
        ItemStack stack = tagged(material, weapon.fancyName(), Menus.weaponLore(weapon), ITEM_WEAPON);
        WeaponLook.applyModel(stack, weapon, outfit, plugin.getServer());
        stack.editMeta(meta -> {
            meta.setUnbreakable(true);
            for (Map.Entry<Enchantment, Integer> enchant :
                    WeaponLook.enchantments(weapon).entrySet()) {
                meta.addEnchant(enchant.getKey(), enchant.getValue(), true);
            }
        });
        return stack;
    }

    private ItemStack tagged(Material material, String name, List<String> lore, String id) {
        ItemStack stack = Menus.icon(material, name, lore);
        stack.editMeta(meta -> meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, id));
        return stack;
    }

    private Optional<String> itemId(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) {
            return Optional.empty();
        }
        return Optional.ofNullable(
                stack.getItemMeta().getPersistentDataContainer().get(itemKey, PersistentDataType.STRING));
    }

    /** One of the game's own hotbar items (weapon, spyglass, book...), which must stay put. */
    boolean isGameItem(ItemStack stack) {
        return itemId(stack).isPresent();
    }

    /** Runs the action of a game item in hand. True if it was one of ours. */
    boolean useItem(Player player, ItemStack stack, Menus menus) {
        if (!playing(player)) {
            return false;
        }
        Optional<String> id = itemId(stack);
        id.ifPresent(found -> onSignal.accept(player, found));
        if (id.filter(ITEM_MENU::equals).isPresent()) {
            hunter(player).ifPresent(hunter -> menus.mcoinShop(player, hunter));
            return true;
        }
        if (id.filter(ITEM_PENS::equals).isPresent()) {
            hunter(player).ifPresent(hunter -> menus.pen(player, hunter));
            return true;
        }
        if (id.filter(ITEM_LEAVE::equals).isPresent()) {
            leave(player);
            return true;
        }
        if (id.filter(ITEM_REBIRTH::equals).isPresent()) {
            hunter(player).ifPresent(hunter -> menus.rebirthMenu(player, hunter));
            return true;
        }
        if (id.filter(ITEM_BOOK::equals).isPresent()) {
            hunter(player).ifPresent(hunter -> menus.book(player, hunter));
            return true;
        }
        if (id.filter(ITEM_TRAVEL::equals).isPresent()) {
            hunter(player).ifPresent(hunter -> menus.travel(player, hunter));
            return true;
        }
        if (id.filter(ITEM_TELEPORT::equals).isPresent()) {
            menus.teleports(player);
            return true;
        }
        if (id.filter(ITEM_WEAPON::equals).isPresent()) {
            if (isTraining(player)) {
                // At the range the weapon shoots by itself.
                return true;
            }
            Optional<Hunter> hunter = hunter(player);
            if (hunter.isPresent() && hunter.get().weapon().gun()) {
                gunShot(player, hunter.get());
                return true;
            }
        }
        return false;
    }

    /** After the player's placed animals or upgrades changed. */
    void refreshPen(Player player, Hunter hunter) {
        if (!gameWorld.ready()) {
            return;
        }
        arena(player).ifPresent(arena -> {
            arena.pens
                    .plotOf(player.getUniqueId())
                    .ifPresent(plot -> arena.pens.rebuild(gameWorld.world(), plot, hunter.penLook()));
            arena.pens.refresh(gameWorld.world(), player.getUniqueId(), hunter.placedAnimals());
            arena.pens.plotOf(player.getUniqueId()).ifPresent(plot -> {
                arena.pens.update(plot, player.getName(), hunter);
            });
        });
    }

    /**
     * After a bigger pen was bought: rebuilds it with the wave and shows it to its owner from above,
     * wherever they bought it. Call before {@link #refreshPen}.
     */
    void celebratePen(Player player, Hunter hunter) {
        Optional<Arena> found = arena(player);
        UUID playerId = player.getUniqueId();
        if (!gameWorld.ready() || found.isEmpty()) {
            return;
        }
        Arena arena = found.get();
        arena.pens.plotOf(playerId).ifPresent(plot -> {
            // The camera is taken while a shot is followed or a roll is watched.
            Follow view = following.containsKey(playerId) ? null : watchPen(player, hunter, arena, Layout.plot(plot));
            // The show waits until its owner can see it; its steps have two ticks.
            int wait = view == null ? 0 : (int) (view.flight.start() - ticks) / 2;
            var viewer = view == null ? null : new PenUpgradeEffect.Viewer(player, view.camera);
            arena.pens.celebrate(gameWorld.world(), playerId, hunter.penLook(), wait, viewer);
        });
    }

    /**
     * Gives the player's pen the building of a level they bought, with the wave but without the
     * camera. False if the last change still runs.
     */
    boolean changePenLook(Player player, Hunter hunter, PenStyle look) {
        UUID playerId = player.getUniqueId();
        Optional<Arena> found = arena(player);
        if (found.isPresent() && found.get().pens.changing(playerId)) {
            return false;
        }
        if (hunter.usePenLook(look) && gameWorld.ready()) {
            found.ifPresent(arena -> arena.pens.celebrate(gameWorld.world(), playerId, look, 0, null));
            refreshPen(player, hunter);
        }
        return true;
    }

    /** Sends the player's view on a short flight over their pen and back. */
    private Follow watchPen(Player player, Hunter hunter, Arena arena, Plot plot) {
        int height = Pens.height(hunter.penLook());
        Location from = player.getLocation();
        double distance = from.distance(arena.at(plot.label(0)));
        boolean far = distance > PEN_NEAR;
        int lead = far ? PEN_FAR_LEAD_TICKS : PEN_LEAD_TICKS;
        PenFlight flight = new PenFlight(plot, arena, hunter.penLook(), hunter.slots(), height, ticks + lead, far);
        Follow follow = new Follow(camera(flight.at(0)), null, from, ticks);
        follow.flight = flight;
        follow.steady = new SteadyDisplay<>(follow.camera);
        follow.releaseAt = flight.start() + PenView.TICKS;
        following.put(player.getUniqueId(), follow);
        player.setGameMode(GameMode.SPECTATOR);
        if (far) {
            // The client needs the land around the pen before it can look through a camera there.
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (following.get(player.getUniqueId()) == follow && player.isOnline()) {
                    player.teleport(flight.at(0));
                }
            });
        }
        lookThrough(player, follow, lead - 2L);
        return follow;
    }

    /** Every tick of a flight over a pen: moves the camera, writes the name, and turns back at the end. */
    private void flyOverPen(Player player, Follow follow) {
        PenFlight flight = follow.flight;
        long tick = ticks - flight.start();
        if (tick < 0 || tick > PenView.TICKS) {
            return;
        }
        follow.steady.move(flight.at(tick));
        if (tick == PenView.TITLE_TICK) {
            player.showTitle(Title.title(
                    Text.text(flight.style().heading()),
                    Text.text("<gray>Zagroda • poziom <white>" + flight.style().level() + "</white> • <green>"
                            + PenUpgrade.places(flight.slots())),
                    Title.Times.times(Duration.ofMillis(150), Duration.ofMillis(1900), Duration.ofMillis(400))));
        }
        Location eye = follow.back.clone().add(0, player.getEyeHeight(), 0);
        if (tick == PenView.TICKS && !flight.far() && RevealStage.clear(follow.eye(), eye)) {
            returnCamera(player, follow);
        }
    }

    /** After a new training target: the board changes with it. */
    void refreshBoard(Player player, Hunter hunter) {
        if (!gameWorld.ready()) {
            return;
        }
        arena(player)
                .ifPresent(arena -> arena.pens.plotOf(player.getUniqueId()).ifPresent(plot -> {
                    arena.pens.board(gameWorld.world(), plot, hunter.target());
                    arena.pens.update(plot, player.getName(), hunter);
                }));
        updateBar(player, hunter);
    }

    /** Saves the player at once, after something bought with mcoins (paid for already). */
    void saveNow(Player player) {
        store.save(player.getUniqueId());
    }

    // ---- the tutorial's path ----

    /** True if the player has a pen, or none is free in their map copy (the step is skipped then). */
    boolean penSettled(Player player) {
        Arena arena = arenaOf.get(player.getUniqueId());
        return arena == null || arena.pens.plotOf(player.getUniqueId()).isPresent() || !arena.pens.hasFreePlot();
    }

    boolean hasPen(Player player) {
        Arena arena = arenaOf.get(player.getUniqueId());
        return arena != null && arena.pens.plotOf(player.getUniqueId()).isPresent();
    }

    /** Where the tutorial's glowing path leads the player now, if anywhere. */
    Optional<Location> guideTarget(Player player, TutorialStep.Guide guide) {
        Arena arena = arenaOf.get(player.getUniqueId());
        if (arena == null || !gameWorld.ready()) {
            return Optional.empty();
        }
        OptionalInt own = arena.pens.plotOf(player.getUniqueId());
        return switch (guide) {
            case NONE -> Optional.empty();
            case PEN -> own.isPresent() ? Optional.empty() : nearestFreePen(player, arena);
            case BOARD -> Optional.of(arena.at(new Point(0.5, Layout.STAND_Y + 1, Layout.AIM_START_Z)));
            case TRAINING ->
                own.isPresent()
                        ? Optional.of(arena.at(Layout.plot(own.getAsInt()).spot()))
                        : Optional.empty();
            case GUNSMITH -> Optional.of(arena.at(Stalls.keeper(Shopkeeper.BRON.ordinal())));
            case BANKER -> Optional.of(arena.at(Stalls.keeper(Shopkeeper.BANKIER.ordinal())));
        };
    }

    private Optional<Location> nearestFreePen(Player player, Arena arena) {
        Location best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int plot = 0; plot < Layout.PLOT_COUNT; plot++) {
            if (arena.pens.owner(plot).isPresent()) {
                continue;
            }
            Point label = Layout.plot(plot).label(0);
            Location at = arena.at(new Point(label.x(), Layout.STAND_Y + 1, label.z()));
            double distance = at.distanceSquared(player.getLocation());
            if (distance < bestDistance) {
                best = at;
                bestDistance = distance;
            }
        }
        return Optional.ofNullable(best);
    }

    void bought(Player player) {
        // It goes with them: a bigger pen bought far away takes the player there at once.
        Ears.play(player, BUY_SOUND);
    }

    void denied(Player player) {
        player.playSound(DENY_SOUND);
    }

    // ---- the base: training spot and signs ----

    /**
     * Where the player may move. Returns the location to keep them at instead, or {@code null} to
     * let the move happen. Players cannot walk past the front of the stand (arrows still fly
     * there), are held on the training spot while training, and step onto only their own spot.
     */
    Location move(Player player, Location from, Location to) {
        Arena arena = arenaOf.get(player.getUniqueId());
        if (!playing(player) || arena == null) {
            return null;
        }
        UUID playerId = player.getUniqueId();
        OptionalInt own = arena.pens.plotOf(playerId);
        // Layout works in the coordinates of map 0.
        double localX = to.getX() - arena.offset();
        if (cameraAway(playerId)) {
            // Once the shot is gone the spectator camera could fly through walls: it waits in place.
            if (player.getSpectatorTarget() == null) {
                Location stay = from.clone();
                stay.setYaw(to.getYaw());
                stay.setPitch(to.getPitch());
                return stay;
            }
            return null;
        }
        if (aiming.contains(playerId)) {
            return keepCamera(player, arena, to);
        }
        if (Layout.onBoard(localX, to.getZ()) && to.getY() < Layout.STAND_Y + 2.5) {
            hunter(player).ifPresent(hunter -> startAiming(player, arena, Layout.AIM_START_Z));
            return null;
        }
        if (training.containsKey(playerId)) {
            if (own.isEmpty()) {
                stopTraining(player, false);
                return null;
            }
            Location spot = arena.at(Layout.plot(own.getAsInt()).spot());
            if (Math.abs(to.getX() - spot.getX()) > 0.05 || Math.abs(to.getZ() - spot.getZ()) > 0.05) {
                spot.setYaw(to.getYaw());
                spot.setPitch(to.getPitch());
                return spot;
            }
            return null;
        }
        if (Layout.overFields(localX, to.getZ()) && Layout.beyondStand(to.getZ())) {
            Location back = from.clone();
            back.setYaw(to.getYaw());
            back.setPitch(to.getPitch());
            if (Layout.beyondStand(back.getZ())) {
                back.setZ(Layout.STAND_EDGE_Z - 0.3);
            }
            return back;
        }
        if (to.getBlockX() == from.getBlockX() && to.getBlockZ() == from.getBlockZ()) {
            return null;
        }
        if (own.isEmpty() && to.getY() < Layout.STAND_Y + 2.5) {
            int free = Layout.plotAt(localX, to.getZ());
            if (free >= 0 && arena.pens.owner(free).isEmpty()) {
                claimPlot(player, arena, free);
                return null;
            }
        }
        int spotOf = Layout.spotPlot(to.getBlockX() - arena.offset(), to.getBlockZ());
        if (spotOf < 0 || to.getY() > Layout.STAND_Y + 2.5) {
            return null;
        }
        if (own.isPresent() && own.getAsInt() == spotOf) {
            hunter(player).ifPresent(hunter -> startTraining(player, hunter, arena, spotOf));
            return null;
        }
        String owner = arena.pens
                .owner(spotOf)
                .map(id -> plugin.getServer().getPlayer(id))
                .map(Player::getName)
                .orElse("innego gracza");
        player.sendActionBar(Text.text(
                "<red>To strzelnica gracza <white><owner></white>. Twoja jest przy Twojej zagrodzie.",
                Placeholder.unparsed("owner", owner)));
        denied(player);
        Location back = from.clone();
        back.setYaw(to.getYaw());
        back.setPitch(to.getPitch());
        return back;
    }

    /** After a base was taken or freed: which pen signs each player of the map copy sees. */
    private void refreshSigns(Arena arena) {
        arenaOf.forEach((playerId, playing) -> {
            Player player = plugin.getServer().getPlayer(playerId);
            if (playing == arena && player != null) {
                arena.pens.showSigns(plugin, player, arena.pens.plotOf(playerId));
            }
        });
    }

    /** A player without a base walked into a free one: it becomes theirs. */
    private void claimPlot(Player player, Arena arena, int plot) {
        Optional<Hunter> found = hunter(player);
        if (found.isEmpty() || !arena.pens.claim(player.getUniqueId(), plot)) {
            return;
        }
        Hunter hunter = found.get();
        refreshSigns(arena);
        arena.pens.board(gameWorld.world(), plot, hunter.target());
        refreshPen(player, hunter);
        arena.pens.update(plot, player.getName(), hunter);
        player.playSound(UNLOCK_SOUND);
        player.spawnParticle(Particle.END_ROD, player.getLocation().add(0, 1, 0), 55, .8, 1, .8, .08);
        player.showTitle(Title.title(
                Text.text("<green>Twoja zagroda!"),
                Text.text("<gray>Tu zamieszkają złapane zwierzęta"),
                Title.Times.times(Duration.ofMillis(100), Duration.ofMillis(1800), Duration.ofMillis(400))));
    }

    private void startTraining(Player player, Hunter hunter, Arena arena, int plot) {
        Location spot = arena.at(Layout.plot(plot).spot());
        // Straight at the middle of the board (east).
        spot.setYaw(-90f);
        spot.setPitch(-6f);
        player.teleport(spot);
        TrainingSession session =
                new TrainingSession(plugin, player, arena.at(Layout.plot(plot).board()), random);
        training.put(player.getUniqueId(), session);
        arena.pens.trains(plugin, player, true);
        updateBar(player, hunter);
        player.showBossBar(session.bar());
        player.playSound(LOCK_SOUND);
        player.getInventory().setHeldItemSlot(WEAPON_SLOT);
        player.showTitle(Title.title(
                Text.text("<aqua>Strzelnica"),
                Text.text("<gray>Celuj w <gold>złote pole</gold>: <gold>×" + TrainingDrill.GOLD_FACTOR
                        + "</gold> zasięgu"),
                Title.Times.times(Duration.ofMillis(100), Duration.ofMillis(2600), Duration.ofMillis(300))));
    }

    /** Every tick: the weapons of the players at their ranges shoot by themselves. */
    private void tickTraining() {
        for (UUID playerId : List.copyOf(training.keySet())) {
            Player player = plugin.getServer().getPlayer(playerId);
            Optional<Hunter> found = store.get(playerId);
            if (player == null || found.isEmpty() || cameraAway(playerId)) {
                continue;
            }
            try {
                tickTraining(player, found.get(), training.get(playerId));
            } catch (RuntimeException failure) {
                // The others play on, and this one can come back to the range.
                plugin.getLogger().log(Level.SEVERE, "The training of " + player.getName() + " had to end", failure);
                stopTraining(player, true);
            }
        }
    }

    private void tickTraining(Player player, Hunter hunter, TrainingSession session) {
        for (TrainingDrill.Shot shot : session.tick(hunter)) {
            train(player, hunter, session, shot);
        }
        if (player.getInventory().getHeldItemSlot() == WEAPON_SLOT) {
            session.newPose(hunter.weapon()).ifPresent(pose -> {
                Weapon weapon = hunter.weapon();
                Material material = WeaponLook.poseMaterial(weapon, bedrock(player));
                ItemStack stack = weaponItem(material, weapon, hunter.extras().outfit());
                WeaponLook.applyPose(stack, weapon, pose);
                player.getInventory().setItem(WEAPON_SLOT, stack);
            });
        }
    }

    /** Whether somebody plays the Bedrock edition, which has none of our models. Floodgate's ids begin with zeros. */
    private static boolean bedrock(Player player) {
        return player.getUniqueId().getMostSignificantBits() == 0;
    }

    // ---- aiming mode ----

    /**
     * Travel from the compass of the hotbar: aiming mode, with the camera in a zone. For free one zone
     * before the chosen one; {@code fast} lands right in it for hunter coins ({@link Travel}).
     */
    void travel(Player player, Zone zone, boolean fast) {
        Optional<Arena> arena = arena(player);
        Optional<Hunter> found = hunter(player);
        if (arena.isEmpty() || found.isEmpty() || cameraAway(player.getUniqueId())) {
            return;
        }
        Hunter hunter = found.get();
        if (!zone.isUnlocked(hunter.range())) {
            denied(player);
            return;
        }
        if (fast) {
            var price = Travel.jumpPrice(hunter.incomePerSecond());
            if (hunter.buyJump(price) != Hunter.Purchase.BOUGHT) {
                denied(player);
                player.sendActionBar(Text.text("<red>Szybki skok kosztuje " + Text.coins(price)));
                return;
            }
            bought(player);
        }
        Optional<Zone> landing = fast ? Optional.of(zone) : Travel.freeLanding(zone);
        double z = Math.min(Travel.landingZ(landing), Layout.aimMaxZ(hunter.farthestZone()));
        boolean wasAiming = aiming.contains(player.getUniqueId());
        startAiming(player, arena.get(), z);
        if (wasAiming) {
            Location camera = player.getLocation();
            camera.setZ(z);
            player.teleport(camera);
        }
        Zone shown = landing.orElse(Zone.LAKA);
        player.showTitle(Title.title(
                Text.text("<" + shown.color() + "><b>" + shown.displayName()),
                Text.text(
                        fast || landing.isEmpty()
                                ? "<gray>Miłego polowania!"
                                : "<gray>Leć klawiszem <white>W</white> do krainy <" + zone.color() + ">"
                                        + zone.displayName()),
                Title.Times.times(Duration.ofMillis(100), Duration.ofMillis(1800), Duration.ofMillis(300))));
    }

    /** The teleport compass of the rebirth shop: right to a shopkeeper, the own base, the boards or the crates. */
    void teleport(Player player, Teleports.Spot spot) {
        Optional<Arena> arena = arena(player);
        Optional<Hunter> found = hunter(player);
        if (arena.isEmpty() || found.isEmpty() || cameraAway(player.getUniqueId())) {
            return;
        }
        if (found.get().level(RebirthPerk.KOMPAS) == 0) {
            denied(player);
            return;
        }
        Optional<Teleports.Landing> landing =
                Teleports.landing(spot, arena.get().pens.plotOf(player.getUniqueId()));
        if (landing.isEmpty()) {
            denied(player);
            player.sendActionBar(Text.text("<red>Nie masz jeszcze zagrody. Wejdź do wolnej, aby ją zająć."));
            return;
        }
        stopAiming(player, false);
        stopTraining(player, false);
        Location at = arena.get().at(landing.get().at());
        at.setYaw(landing.get().yaw());
        at.setPitch(0f);
        player.teleport(at);
        player.playSound(TELEPORT_SOUND);
        player.spawnParticle(Particle.PORTAL, at.clone().add(0, 1, 0), 40, .3, .6, .3, .4);
        player.sendActionBar(Text.text("<aqua>" + spot.displayName()));
    }

    /**
     * Aiming mode: the player becomes an invisible camera over the tunnel. W and S move it deeper
     * in or back (faster with sprint), up to the red wall; Shift leaves. Shots still count their
     * distance from the stand.
     */
    private void startAiming(Player player, Arena arena, double z) {
        if (!aiming.add(player.getUniqueId())) {
            return;
        }
        stopTraining(player, false);
        Location camera = player.getLocation();
        if (!Layout.onBoard(camera.getX() - arena.offset(), Layout.STAND_EDGE_Z - 1)) {
            // From the plaza (by the compass): to the middle of the tunnel.
            camera.setX(arena.offset() + 0.5);
        }
        camera.setZ(z);
        camera.setY(Layout.AIM_Y);
        camera.setYaw(0f);
        player.teleport(camera);
        flyAsCamera(player);
        player.setInvisible(true);
        player.playSound(LOCK_SOUND);
        player.getInventory().setHeldItemSlot(WEAPON_SLOT);
        player.showTitle(Title.title(
                Text.text("<gold>Tryb celownika"),
                Text.text("<white>W/A/S/D</white> <gray>ruch • <white>Shift</white> <gray>wyjście"),
                Title.Times.times(Duration.ofMillis(100), Duration.ofMillis(1800), Duration.ofMillis(300))));
    }

    private static void flyAsCamera(Player player) {
        player.setAllowFlight(true);
        player.setFlying(true);
        // Keys do not move the player; the game does, from the movement keys.
        player.setFlySpeed(0f);
    }

    /** Leaves aiming mode and goes back onto the stand. */
    void stopAiming(Player player, boolean stepBack) {
        if (!aiming.remove(player.getUniqueId())) {
            return;
        }
        player.setFlySpeed(DEFAULT_FLY_SPEED);
        player.setFlying(false);
        player.setAllowFlight(false);
        player.setInvisible(false);
        if (stepBack) {
            Location stand = player.getLocation();
            stand.setZ(Layout.STAND_EDGE_Z - 2.5);
            stand.setY(Layout.STAND_Y + 1);
            player.teleport(stand);
            player.playSound(LOCK_SOUND);
        }
    }

    boolean isFollowing(Player player) {
        return following.containsKey(player.getUniqueId());
    }

    boolean watchingRoll(Player player, Entity camera) {
        Follow f = following.get(player.getUniqueId());
        return f != null && f.flight == null && f.camera.equals(camera) && f.releaseAt > ticks && f.camera.isValid();
    }

    /** Shift while the camera shows a roll: the result at once, and then the end of the show. */
    void skipRoll(Player player) {
        Follow follow = following.get(player.getUniqueId());
        if (follow != null) {
            follow.skip.run();
        }
    }

    boolean isAiming(Player player) {
        return aiming.contains(player.getUniqueId());
    }

    /** The camera stays over the tunnel, between the stand and the red wall. */
    private Location keepCamera(Player player, Arena arena, Location to) {
        Optional<Hunter> hunter = hunter(player);
        double maxZ = hunter.map(found -> Layout.aimMaxZ(found.farthestZone())).orElse(Layout.AIM_START_Z);
        double minX = Layout.FIELD_MIN_X + 0.5 + arena.offset();
        double maxX = Layout.FIELD_MAX_X + 0.5 + arena.offset();
        double x = Math.clamp(to.getX(), minX, maxX);
        double z = Math.clamp(to.getZ(), Layout.AIM_START_Z, maxZ);
        double y = Math.clamp(to.getY(), Layout.AIM_Y - 0.5, Layout.AIM_Y + 6);
        if (x == to.getX() && y == to.getY() && z == to.getZ()) {
            return null;
        }
        return new Location(to.getWorld(), x, y, z, to.getYaw(), to.getPitch());
    }

    /** Every tick: moves the cameras of aiming players by their movement keys. */
    private void driveCameras() {
        for (UUID playerId : aiming) {
            Player player = plugin.getServer().getPlayer(playerId);
            if (player == null || cameraAway(playerId)) {
                continue;
            }
            Input input = player.getCurrentInput();
            double speed = input.isSprint() ? AIM_SPRINT_SPEED : AIM_SPEED;
            // Like walking: forward is where the player looks, not always down the tunnel.
            AimDrive.Push push = AimDrive.push(
                    player.getLocation().getYaw(),
                    AimDrive.axis(input.isForward(), input.isBackward()),
                    AimDrive.axis(input.isLeft(), input.isRight()),
                    speed);
            player.setVelocity(new Vector(push.x(), 0, push.z()));
        }
    }

    // ---- the camera following a shot ----

    private void startFollowing(Player player, Projectile projectile, ShotAttack attack) {
        UUID playerId = player.getUniqueId();
        if (cameraAway(playerId)) {
            return;
        }
        Follow follow = new Follow(camera(player.getEyeLocation()), projectile, player.getLocation(), ticks);
        if (attack != null) {
            follow.view = attack.show().view();
            attack.followed(follow.camera);
        }
        following.put(playerId, follow);
        player.setGameMode(GameMode.SPECTATOR);
        lookThrough(player, follow, 2L);
    }

    private static ItemDisplay camera(Location at) {
        return at.getWorld().spawn(at, ItemDisplay.class, display -> {
            display.setPersistent(false);
            display.setTeleportDuration(1);
        });
    }

    /** The client must know the camera entity before it can look through it, so this takes a moment. */
    private void lookThrough(Player player, Follow follow, long delay) {
        // The camera flies by itself: the hint about the keys is wrong now.
        player.sendActionBar(Component.empty());
        plugin.getServer()
                .getScheduler()
                .runTaskLater(
                        plugin,
                        () -> {
                            if (following.get(player.getUniqueId()) == follow
                                    && follow.camera.isValid()
                                    && player.isOnline()) {
                                player.setSpectatorTarget(follow.camera);
                                follow.attached = true;
                            }
                        },
                        delay);
    }

    /** Puts the camera behind the flying shot, looking where it flies; never behind where the hunter stands. */
    private static void flyBehind(Follow follow) {
        Location at = follow.projectile.getLocation();
        Vector velocity = follow.projectile.getVelocity();
        Vector direction = velocity.lengthSquared() > 1.0e-4 ? velocity.normalize() : at.getDirection();
        double flown = at.distance(follow.back);
        double behind = Math.min(follow.view.behind(), flown);
        double above = follow.view.above() * behind / follow.view.behind();
        Location view = at.clone().subtract(direction.clone().multiply(behind)).add(0, above, 0);
        // It looks past the shot, so that one flying lower stays in the picture.
        view.setDirection(at.toVector().add(direction.multiply(LOOK_PAST)).subtract(view.toVector()));
        follow.camera.teleport(view);
    }

    /**
     * The shot caught an animal: the camera glides to a view of it and stays for the whole roll,
     * {@code rollTicks} long, then goes back to the player. It gets there in {@code glide} ticks. The animal is
     * {@code rolledHeight} tall while the dice roll.
     */
    private void watchCatch(Player player, Entity target, double rolledHeight, long rollTicks, int glide) {
        Follow follow = following.get(player.getUniqueId());
        if (follow == null) {
            return;
        }
        follow.releaseAt = ticks + rollTicks + CAMERA_BACK_TICKS;
        Location center = target.getLocation().add(0, target.getHeight() * 0.8, 0);
        Vector away = follow.camera
                .getLocation()
                .toVector()
                .subtract(center.toVector())
                .setY(0);
        if (away.lengthSquared() < 1.0e-4) {
            away = new Vector(0, 0, -1);
        }
        // The animal grows during the roll, so the camera stands farther from bigger ones.
        double distance = follow.view.room() > 0
                ? follow.view.room() + target.getHeight()
                : RevealStage.distance(target.getHeight());
        Location view = clearView(target.getLocation(), center, away.normalize(), distance, rolledHeight);
        follow.raised = view.getY() - center.getY() - VIEW_ABOVE;
        view.setDirection(center.toVector().subtract(view.toVector()));
        follow.watch = view;
        follow.caught = target;
        updateSight(player);
        follow.camera.setTeleportDuration(glide);
        // A tick later, so the client already has the longer glide when the move comes.
        plugin.getServer()
                .getScheduler()
                .runTaskLater(
                        plugin,
                        () -> {
                            if (follow.camera.isValid()) {
                                follow.camera.teleport(view);
                            }
                        },
                        1L);
    }

    /**
     * The place to watch the attack from: as near to the hunter's side as possible, with nothing in the way and,
     * where there is such a place, with nothing over a part of the picture, now and while the dice roll. A higher
     * one looks over a ridge. {@code height} is the one the animal has during the roll.
     */
    private static Location clearView(Location feet, Location center, Vector away, double distance, double height) {
        Location best = null;
        double least = Double.MAX_VALUE;
        for (double raised : new double[] {0, VIEW_RAISED}) {
            for (int degrees : new int[] {0, 25, -25, 50, -50, 80, -80, 115, -115, 150, -150}) {
                double cost = Math.abs(degrees) / 40.0 + raised;
                if (cost >= least) continue;
                Vector way = away.clone().rotateAroundY(Math.toRadians(degrees));
                Location view =
                        center.clone().add(way.clone().multiply(distance)).add(0, VIEW_ABOVE + raised, 0);
                if (!RevealStage.clear(center, view)) continue;
                Location roll = RevealStage.place(feet, height, way, raised);
                cost += 1.5 * (RevealStage.hidden(feet, view) + RevealStage.hidden(feet, roll));
                if (cost < least) {
                    least = cost;
                    best = view;
                }
            }
        }
        return best != null
                ? best
                : center.clone().add(away.clone().multiply(distance)).add(0, VIEW_ABOVE, 0);
    }

    /**
     * After a catch the camera glides back to the hunter's own eyes before it lets go, so the view
     * never jumps from the animal straight back to the stand.
     */
    private void returnCamera(Player player, Follow follow) {
        if (!follow.camera.isValid()) {
            return;
        }
        Location eye = follow.back.clone().add(0, player.getEyeHeight(), 0);
        rollOver(player, follow);
        follow.releaseAt = ticks + CAMERA_RETURN_TICKS + 1;
        follow.steady = null;
        follow.camera.setTeleportDuration(CAMERA_RETURN_TICKS);
        // A tick later, so the client already has the longer glide when the move comes.
        plugin.getServer()
                .getScheduler()
                .runTaskLater(
                        plugin,
                        () -> {
                            if (follow.camera.isValid()) {
                                follow.camera.teleport(eye);
                            }
                        },
                        1L);
    }

    /** Everything that was out of the picture of a roll is back. */
    private void rollOver(Player player, Follow follow) {
        if (follow.caught == null) {
            return;
        }
        follow.caught = null;
        for (Entity other : follow.away) {
            if (other.isValid()) player.showEntity(plugin, other);
        }
        follow.away.clear();
        // Hiding needs a running plugin, and with the server stopping nobody looks any more.
        if (plugin.isEnabled()) {
            updateSight(player);
        }
    }

    /** True while the player's camera shows the roll of an animal they caught. */
    private boolean watchesRoll(Player player) {
        Follow follow = following.get(player.getUniqueId());
        return follow != null && follow.caught != null;
    }

    private void stopFollowing(Player player) {
        Follow follow = following.remove(player.getUniqueId());
        if (follow == null) {
            return;
        }
        rollOver(player, follow);
        player.setSpectatorTarget(null);
        if (plugin.isEnabled()) {
            // It still carries the last sounds of a catch, from the hunter's eyes where it is now.
            plugin.getServer().getScheduler().runTaskLater(plugin, follow.camera::remove, LAST_SOUNDS_TICKS);
        } else {
            follow.camera.remove();
        }
        player.setGameMode(GameMode.ADVENTURE);
        // A command can take the player to another world in the middle of a roll; then they must not come back.
        if (player.getWorld().equals(follow.back.getWorld())) {
            player.teleport(follow.back);
        }
        if (aiming.contains(player.getUniqueId())) {
            flyAsCamera(player);
        }
    }

    /** Every tick: the camera goes back after the shot hit something or flew long enough. */
    private void updateFollowing() {
        for (UUID playerId : List.copyOf(following.keySet())) {
            Player player = plugin.getServer().getPlayer(playerId);
            Follow follow = following.get(playerId);
            if (player == null) {
                following.remove(playerId);
                follow.camera.remove();
                continue;
            }
            if (follow.flight != null) {
                flyOverPen(player, follow);
            }
            boolean flying = follow.projectile != null
                    && follow.projectile.isValid()
                    && !(follow.projectile instanceof AbstractArrow arrow && arrow.isInBlock());
            // While it watches a catch, the camera already glides to the animal.
            if (follow.releaseAt < 0 && flying) {
                flyBehind(follow);
            } else if (follow.releaseAt < 0 && follow.goneAt < 0) {
                follow.goneAt = ticks;
            }
            // Shift in spectator mode leaves the camera, but not in the middle of a roll.
            boolean left = follow.attached && player.getSpectatorTarget() == null;
            if (left
                    && follow.flight == null
                    && follow.releaseAt > ticks
                    && follow.camera.isValid()
                    && player.getGameMode() == GameMode.SPECTATOR) {
                player.setSpectatorTarget(follow.camera);
                continue;
            }
            boolean done = !follow.camera.isValid()
                    || left
                    || (follow.releaseAt >= 0
                            ? ticks >= follow.releaseAt
                            : ticks - follow.since > FOLLOW_MAX_TICKS
                                    || (follow.goneAt >= 0 && ticks - follow.goneAt > FOLLOW_AFTER_HIT_TICKS));
            if (done) {
                stopFollowing(player);
            }
        }
    }

    // ---- shows that are not part of the hunt ----

    /** True while the player looks through a camera, whatever it shows. */
    private boolean cameraAway(UUID playerId) {
        return following.containsKey(playerId) || watching.containsKey(playerId);
    }

    /** True while the player watches a show that is not part of the hunt. */
    boolean watching(Player player) {
        return watching.containsKey(player.getUniqueId());
    }

    /**
     * Leaves the player's camera to a show; until {@link #stopWatching} the game does not touch it. False if they are
     * not playing or their camera is busy.
     *
     * @param stop ends the show; it runs when the player leaves this place or the server
     */
    boolean startWatching(Player player, Runnable stop) {
        UUID playerId = player.getUniqueId();
        if (!playing(player) || cameraAway(playerId) || loading.containsKey(playerId)) {
            return false;
        }
        stopTraining(player, false);
        shows.letGo(player);
        watching.put(playerId, stop);
        return true;
    }

    /** The show is over: the player is back in the hunt, at {@code back} if they are still in its world. */
    void stopWatching(Player player, Location back) {
        if (watching.remove(player.getUniqueId()) == null) {
            return;
        }
        if (player.getGameMode() == GameMode.SPECTATOR) {
            player.setSpectatorTarget(null);
        }
        player.setGameMode(GameMode.ADVENTURE);
        if (player.getWorld().equals(back.getWorld())) {
            player.teleport(back);
        }
        if (aiming.contains(player.getUniqueId())) {
            flyAsCamera(player);
        }
    }

    private void endShow(Player player) {
        Runnable stop = watching.get(player.getUniqueId());
        if (stop != null) {
            stop.run();
        }
    }

    /** The crates of the player's copy of the map. */
    Optional<CrateStands> crateStands(Player player) {
        return arena(player).map(arena -> arena.crateStands);
    }

    /** The hunters who are playing now. */
    List<Player> hunters() {
        return players.stream()
                .map(plugin.getServer()::getPlayer)
                .filter(Objects::nonNull)
                .toList();
    }

    // ---- the red wall ----

    /**
     * Each player sees a red glass wall right after their farthest unlocked zone, only for them.
     * Fake blocks: arrows and the other players are not stopped by it.
     */
    private void showWall(Player player, Hunter hunter, Arena arena) {
        // The wall moves when a zone opens: the rebirth star glows once the last one is open.
        giveRebirthItem(player, hunter);
        Zone farthest = hunter.farthestZone();
        int z = farthest.next().isPresent() ? Layout.zoneEndZ(farthest) + 1 : Integer.MIN_VALUE;
        List<BlockState> changes = new ArrayList<>();
        Integer old = walls.get(player.getUniqueId());
        if (old != null && old != z && old != Integer.MIN_VALUE) {
            for (int depth = 0; depth < WALL_THICKNESS; depth++) {
                wallBlocks(arena, old + depth, block -> changes.add(block.getState()));
            }
        }
        if (z != Integer.MIN_VALUE) {
            for (int depth = 0; depth < WALL_THICKNESS; depth++) {
                wallBlocks(arena, z + depth, block -> {
                    BlockState state = block.getState();
                    int stripe = Math.abs(block.getX() - arena.offset()) + block.getY();
                    state.setType(
                            stripe % 9 == 0
                                    ? Material.PURPLE_STAINED_GLASS
                                    : stripe % 9 == 1
                                            ? Material.CYAN_STAINED_GLASS
                                            : Material.LIGHT_BLUE_STAINED_GLASS);
                    changes.add(state);
                });
            }
        }
        walls.put(player.getUniqueId(), z);
        if (!changes.isEmpty()) {
            player.sendBlockChanges(changes);
        }
    }

    private void hideWall(Player player) {
        Integer old = walls.remove(player.getUniqueId());
        Arena arena = arenaOf.get(player.getUniqueId());
        if (old == null || old == Integer.MIN_VALUE || arena == null || !gameWorld.ready()) {
            return;
        }
        List<BlockState> changes = new ArrayList<>();
        for (int depth = 0; depth < WALL_THICKNESS; depth++) {
            wallBlocks(arena, old + depth, block -> changes.add(block.getState()));
        }
        player.sendBlockChanges(changes);
    }

    private void wallBlocks(Arena arena, int z, Consumer<Block> action) {
        World world = gameWorld.world();
        for (int x = Layout.FIELD_MIN_X; x <= Layout.FIELD_MAX_X; x++) {
            for (int y = Layout.FIELD_Y + 1; y < Layout.TUNNEL_TOP_Y; y++) {
                action.accept(world.getBlockAt(x + arena.offset(), y, z));
            }
        }
    }

    /** Leaves the training spot (sneaking, leaving the game). */
    void stopTraining(Player player, boolean stepOff) {
        TrainingSession session = training.remove(player.getUniqueId());
        if (session == null) {
            return;
        }
        session.end();
        arena(player).ifPresent(arena -> arena.pens.trains(plugin, player, false));
        hunter(player).ifPresent(hunter -> player.getInventory().setItem(WEAPON_SLOT, weaponItem(hunter)));
        if (stepOff) {
            arena(player)
                    .ifPresent(arena -> arena.pens.plotOf(player.getUniqueId()).ifPresent(plot -> {
                        Plot base = Layout.plot(plot);
                        Location off = arena.at(base.spot());
                        off.setZ(base.opensNorth() ? off.getZ() - 2 : off.getZ() + 2);
                        off.setYaw(player.getLocation().getYaw());
                        off.setPitch(player.getLocation().getPitch());
                        player.teleport(off);
                    }));
            player.playSound(LOCK_SOUND);
        }
    }

    boolean isTraining(Player player) {
        return training.containsKey(player.getUniqueId());
    }

    private void updateBar(Player player, Hunter hunter) {
        TrainingSession session = training.get(player.getUniqueId());
        if (session == null) {
            return;
        }
        BossBar bar = session.bar();
        Zone zone = hunter.farthestZone();
        Optional<Zone> next = zone.next();
        if (next.isEmpty()) {
            bar.name(Text.text("<aqua>Zasięg <white>" + Text.number(hunter.range())
                    + "</white> • <green>Wszystkie strefy odblokowane!"));
            bar.progress(1f);
            return;
        }
        long from = zone.requiredRange();
        long to = next.get().requiredRange();
        float progress = (float) Math.clamp((double) (hunter.range() - from) / (to - from), 0.0, 1.0);
        bar.progress(progress);
        String color = next.get().color();
        // Short enough for a screen 480 pixels wide, also with big numbers.
        bar.name(Text.text("<aqua>Zasięg <white>" + Text.compact(hunter.range()) + "/" + Text.compact(to)
                + "</white> <dark_gray>•</dark_gray> <gray>następna: <" + color + ">"
                + next.get().displayName()
                + "</" + color + "> <dark_gray>•</dark_gray> <aqua>+" + Text.compact(hunter.rangePerHit())
                + "</aqua><gray>, <gold>złote pole +"
                + Text.compact(Money.times(hunter.rangePerHit(), TrainingDrill.GOLD_FACTOR))));
    }

    /** The floating crate on the square this click box belongs to. */
    Optional<CrateStands.Stand> crateStand(Entity clicked) {
        return arenas.stream()
                .flatMap(a -> a.crateStands.stand(clicked).stream())
                .findFirst();
    }

    /** The machine in the tunnel's wall this click box belongs to. */
    Optional<Machine.Place> machine(Entity clicked) {
        return arenas.stream()
                .flatMap(a -> a.machineStands.place(clicked).stream())
                .findFirst();
    }

    /** Middle of the machine's room nearest to the player in their copy of the map, on its floor. */
    Optional<Location> machineCenter(Player player, Machine machine) {
        return arena(player).flatMap(arena -> arena.machineStands.center(machine, player.getLocation()));
    }

    /** A message for everyone in the game. */
    void announce(Component message) {
        for (Player other : gameWorld.world().getPlayers()) {
            other.sendMessage(message);
        }
    }

    /** A click on one of the clickable signs in a yard. Only the base's owner can buy there. */
    boolean clickSign(Player player, Entity clicked, Menus menus) {
        Optional<Arena> signArena = signOwner(clicked);
        if (signArena.isEmpty()) {
            return false;
        }
        Pens.SignClick click = signArena.get().pens.signClick(clicked).orElseThrow();
        OptionalInt own = signArena.get().pens.plotOf(player.getUniqueId());
        if (!playing(player) || own.isEmpty() || own.getAsInt() != click.plot()) {
            player.sendActionBar(Text.text("<red>To nie Twoja zagroda. Kupujesz przy swojej."));
            denied(player);
            return true;
        }
        hunter(player).ifPresent(hunter -> {
            switch (click.kind()) {
                case TARGET -> menus.buyTarget(player, hunter);
                case PEN -> menus.penSign(player, hunter);
            }
        });
        return true;
    }

    // ---- shooting ----

    /** The other hunters in the same copy of the map, but for those whose camera shows the roll of their own catch. */
    private List<Player> crowd(Player hunter) {
        return arena(hunter)
                .map(arena -> arena.hunters().stream()
                        .filter(other -> !other.equals(hunter) && !watchesRoll(other))
                        .toList())
                .orElse(List.of());
    }

    /** A player in the game shot an arrow: straight, faster for better weapons, followed by a trail. */
    void shoot(Player player, Entity projectile) {
        if (!(projectile instanceof AbstractArrow arrow)) {
            return;
        }
        hunter(player).ifPresent(hunter -> {
            double speed = arrow.getVelocity().length() * hunter.arrowSpeed();
            if (volley(player).isEmpty()) {
                aim(player, arrow, speed);
            } else {
                // A side arrow of a crossbow with Multishot keeps its own way, beside the first one.
                arrow.setVelocity(arrow.getVelocity().normalize().multiply(speed));
            }
            kick(player, hunter.weapon(), track(player, hunter, arrow));
        });
    }

    /**
     * Sends a new shot to exactly what the crosshair points at. Minecraft starts every shot a little under the eye,
     * where the edge of a block can stop it, sends arrows and tridents up to a degree off at random, and adds the
     * shooter's own movement. Far away each of these is enough to miss a small animal.
     */
    private static void aim(Player player, Projectile shot, double speed) {
        Location eye = player.getEyeLocation();
        Vector look = eye.getDirection();
        RayTraceResult block =
                player.getWorld().rayTraceBlocks(eye, look, CROSSHAIR_FAR, FluidCollisionMode.NEVER, true);
        double distance = block == null ? CROSSHAIR_FAR : block.getHitPosition().distance(eye.toVector());
        Vector target = eye.toVector().add(look.multiply(Math.max(distance, CROSSHAIR_NEAR)));
        shot.setVelocity(
                target.subtract(shot.getLocation().toVector()).normalize().multiply(speed));
    }

    /** What this player already shot in this tick: three arrows at once are one attack. */
    private Optional<Shot> volley(Player player) {
        return shots.values().stream()
                .filter(shot -> shot.shooter().equals(player.getUniqueId()) && shot.firedTick() == ticks)
                .findAny();
    }

    /** A player threw their trident: it flies straight like an arrow and a new one is back in the hand. */
    void thrown(Player player, Trident trident) {
        Optional<Hunter> found = hunter(player);
        if (found.isEmpty() || !found.get().weapon().thrown()) {
            trident.remove();
            return;
        }
        Hunter hunter = found.get();
        Weapon weapon = hunter.weapon();
        aim(player, trident, trident.getVelocity().length() * hunter.arrowSpeed());
        kick(player, weapon, track(player, hunter, trident));
        player.setCooldown(Material.TRIDENT, THROW_COOLDOWN_TICKS);
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (playing(player)) {
                player.getInventory().setItem(WEAPON_SLOT, weaponItem(hunter));
            }
        });
    }

    /** Follows a new shot; returns whether the hunters see the weapon's own attack. */
    private boolean track(Player player, Hunter hunter, Projectile projectile) {
        projectile.setGravity(false);
        if (projectile instanceof AbstractArrow arrow) {
            arrow.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);
        }
        // The first arrow of a volley shows the attack, the others fly beside it as arrows.
        Optional<Shot> volley = volley(player);
        ShotAttack attack = volley.map(Shot::attack)
                .or(() -> shows.fired(player, hunter.weapon(), hunter.extras().outfit()))
                .orElse(null);
        if (attack != null && volley.isEmpty()) {
            projectile.setVisibleByDefault(false);
        }
        Location from = player.getLocation();
        boolean camera = aiming.contains(player.getUniqueId());
        if (camera) {
            // The distance of a shot counts from the stand, not from the moving camera.
            from.setZ(Layout.AIM_START_Z);
            startFollowing(player, projectile, attack);
        }
        shots.put(
                projectile.getUniqueId(),
                new Shot(
                        player.getUniqueId(),
                        projectile,
                        from.getX(),
                        from.getZ(),
                        hunter.farthestZone(),
                        hunter.trail().map(TrailLook::particle).orElseGet(() -> WeaponLook.trail(hunter.weapon())),
                        hunter.trail().isPresent(),
                        ticks,
                        arena(player).map(Arena::offset).orElse(0),
                        attack,
                        volley.isEmpty()));
        return attack != null;
    }

    /** A gun shoots at once on a click: a fast bullet, no arrows needed. */
    private void gunShot(Player player, Hunter hunter) {
        Weapon weapon = hunter.weapon();
        Material material = WeaponLook.material(weapon);
        if (player.hasCooldown(material) || following.containsKey(player.getUniqueId())) {
            return;
        }
        double speed = BULLET_SPEED * hunter.arrowSpeed();
        Snowball bullet = player.launchProjectile(
                Snowball.class, player.getEyeLocation().getDirection().multiply(speed));
        aim(player, bullet, speed);
        bullet.setItem(ItemStack.of(Material.IRON_NUGGET));
        player.setCooldown(material, WeaponLook.gunCooldown(weapon));
        boolean shown = track(player, hunter, bullet);
        if (!shown) {
            Location muzzle =
                    player.getEyeLocation().add(player.getEyeLocation().getDirection());
            muzzle.getWorld().spawnParticle(Particle.SMOKE, muzzle, 8, 0.05, 0.05, 0.05, 0.02);
        }
        kick(player, weapon, shown);
    }

    /** The player let go of the spyglass: a sniper shot where they were looking. */
    void sniperShot(Player player, ItemStack stack, int heldTicks) {
        if (!playing(player)
                || isTraining(player)
                || itemId(stack).filter(ITEM_SPYGLASS::equals).isEmpty()
                || heldTicks < SNIPER_MIN_TICKS
                || player.hasCooldown(Material.SPYGLASS)) {
            return;
        }
        hunter(player).ifPresent(hunter -> {
            double speed = SNIPER_SPEED * hunter.arrowSpeed();
            Arrow arrow = player.launchProjectile(
                    Arrow.class, player.getEyeLocation().getDirection().multiply(speed));
            aim(player, arrow, speed);
            player.setCooldown(Material.SPYGLASS, SNIPER_COOLDOWN_TICKS);
            kick(player, hunter.weapon(), track(player, hunter, arrow));
        });
    }

    /**
     * What every shot does to the shooter: the weapon's sound with a whoosh on top (never quite the
     * same pitch), sparks at the muzzle (no flash: players found it annoying), and a small push back.
     * The weapon's own attack, when it is {@code shown}, has its own sounds and sparks.
     */
    private void kick(Player player, Weapon weapon, boolean shown) {
        if (!shown) {
            plainShot(player, weapon);
        }
        UUID playerId = player.getUniqueId();
        if (aiming.contains(playerId) || cameraAway(playerId) || training.containsKey(playerId)) {
            // A camera has no body to push, and the training spot holds the player still.
            return;
        }
        Vector back = player.getEyeLocation().getDirection().setY(0);
        if (back.lengthSquared() > 1e-6) {
            back.normalize().multiply(-ShotFeel.recoil(weapon));
            player.setVelocity(player.getVelocity().add(back));
        }
    }

    private void plainShot(Player player, Weapon weapon) {
        Sound shot = WeaponLook.shotSound(weapon);
        player.playSound(Sound.sound(shot.name(), shot.source(), shot.volume(), ShotFeel.vary(shot.pitch(), random)));
        player.playSound(Sound.sound(
                Key.key("entity.wind_charge.throw"), Sound.Source.PLAYER, 0.5f, ShotFeel.vary(1.4f, random)));
        if (weapon.gun() || weapon.thrown()) {
            player.playSound(Sound.sound(
                    Key.key("entity.firework_rocket.blast"), Sound.Source.PLAYER, 0.4f, ShotFeel.vary(0.7f, random)));
        }
        Location eye = player.getEyeLocation();
        Vector look = eye.getDirection();
        Location muzzle = eye.clone().add(look.clone().multiply(1.2)).add(0, -0.25, 0);
        World world = player.getWorld();
        for (Point spark : ShotFeel.spray(point(look), MUZZLE_SPARKS, 0.35, 0.35, random)) {
            world.spawnParticle(Particle.CRIT, muzzle, 0, spark.x(), spark.y(), spark.z(), 1.0);
        }
    }

    private static Point point(Vector vector) {
        return new Point(vector.getX(), vector.getY(), vector.getZ());
    }

    private void endTwilight(Player player) {
        if (twilight.remove(player.getUniqueId())) player.resetPlayerTime();
    }

    /** Local effects only, outside the crosshair. Do not change the world clock or the reward RNG. */
    private void safariEffect(Player player) {
        if (safari != SafariEvent.GHOST || player.getWorld() != gameWorld.world()) endTwilight(player);
        if (safari == null || player.getWorld() != gameWorld.world()) return;
        if (safari == SafariEvent.GHOST && twilight.add(player.getUniqueId())) player.setPlayerTime(TWILIGHT, false);
        if (safari != SafariEvent.RAINBOW && ticks % 12 != 0) return;
        Location at = player.getLocation();
        double yaw = Math.toRadians(at.getYaw());
        double t = ticks * 0.09;
        for (int side : new int[] {-1, 1}) {
            double across = side * (3.4 + 0.45 * Math.sin(t));
            Location point = at.clone()
                    .add(
                            across * Math.cos(yaw) - 5 * Math.sin(yaw),
                            2.6 + Math.cos(t + side),
                            across * Math.sin(yaw) + 5 * Math.cos(yaw));
            if (safari == SafariEvent.RAINBOW) {
                for (int i = 0; i < STREAMER.length; i++) {
                    var dust = new Particle.DustOptions(Color.fromRGB(STREAMER[i]), 0.8f);
                    player.spawnParticle(
                            Particle.DUST,
                            point.clone().add(0.27 * Math.cos(t + i), i * 0.18, 0.27 * Math.sin(t + i)),
                            1,
                            0,
                            0,
                            0,
                            0,
                            dust);
                }
            } else {
                Particle particle = switch (safari) {
                    case GHOST -> Particle.SOUL;
                    case COSMOS -> Particle.END_ROD;
                    case HERD -> Particle.CLOUD;
                    case LEGEND -> Particle.ENCHANT;
                    case GOLD -> Particle.WAX_ON;
                    case RAINBOW -> throw new IllegalStateException();
                };
                if (safari == SafariEvent.HERD) point.setY(at.getY() + 0.2);
                player.spawnParticle(particle, point, 3, 0.35, 0.17, 0.35, 0.02);
            }
        }
    }

    /** Every tick: trails, arrows over locked zones vanish, and who sees which animals. */
    void tickFast() {
        ticks++;
        if (ticks % 4 == 0 && (safari != null || !twilight.isEmpty())) {
            for (UUID id : players) {
                Player viewer = plugin.getServer().getPlayer(id);
                if (viewer != null) safariEffect(viewer);
            }
        }
        if (ticks % LoadingScreen.FRAME_TICKS == 0) {
            loading.values().removeIf(LoadingScreen::step);
        }
        if (ticks % 2 == 0) {
            for (Arena arena : arenas) {
                arena.pens.tickEffects();
            }
        }
        if (ticks % PEN_CHECK_TICKS == 0) {
            // Often, so pen animals never get far before they are put back.
            for (Arena arena : arenas) {
                arena.pens.keepInside();
            }
        }
        EventStart starting = eventStarts.poll();
        if (starting != null && starting.arena().active()) {
            starting.arena().startEvent(starting.zone());
        }
        // Every tick: a wild animal is held at its zone's fence before it can be seen past it.
        for (Arena arena : arenas) {
            arena.herd.keepInZones(ticks % HERD_STEER_TICKS == 0);
            arena.tickEvents();
        }
        Iterator<Shot> iterator = shots.values().iterator();
        while (iterator.hasNext()) {
            Shot shot = iterator.next();
            Projectile arrow = shot.projectile();
            if (!arrow.isValid() || (arrow instanceof AbstractArrow stuck && stuck.isInBlock())) {
                missed(shot);
                iterator.remove();
                continue;
            }
            Location at = arrow.getLocation();
            trail(shot, at);
            boolean tooFar = Layout.overFields(at.getX() - shot.offsetX(), at.getZ())
                    && at.getZ() > Layout.arrowLimitZ(shot.farthest());
            if (tooFar) {
                at.getWorld().spawnParticle(Particle.SMOKE, at, 8, 0.1, 0.1, 0.1, 0.01);
                Player player = plugin.getServer().getPlayer(shot.shooter());
                if (player != null) {
                    shot.farthest()
                            .next()
                            .ifPresent(next -> player.sendActionBar(Text.text("<red>Za mały zasięg! <" + next.color()
                                    + ">" + next.displayName() + "</" + next.color()
                                    + "> <red>wymaga <white>" + Text.number(next.requiredRange())
                                    + "</white>. Trenuj na swojej strzelnicy.")));
                }
                missed(shot);
                arrow.remove();
                iterator.remove();
            } else if (ticks - shot.firedTick() > ARROW_LIFE_TICKS) {
                missed(shot);
                arrow.remove();
                iterator.remove();
            }
        }
        pullStrings();
        tickTraining();
        driveCameras();
        updateFollowing();
        moveHelpers();
        if (gameWorld.ready()) {
            updateSight(ticks % SIGHT_EVERY_TICKS == 0);
        }
    }

    /**
     * A tick of a flying shot: the hunters see the weapon's attack, and only without the resource pack a solid trail
     * from where the shot was a tick ago. The attack stands for the whole volley. A trail that the hunter bought in
     * the old shop flies with it.
     */
    private void trail(Shot shot, Location at) {
        Vector moved = shot.projectile().getVelocity();
        boolean shown = shot.attack() != null;
        if (shown && shot.leads()) {
            if (plugin.getServer().getPlayer(shot.shooter()) == null) {
                shot.attack().clear(); // its hunter is gone, and nobody else draws it
            } else {
                shot.attack().fly(at, moved);
            }
        }
        if (shown && !shot.ownTrail()) {
            return;
        }
        World world = at.getWorld();
        if (!shown) {
            world.spawnParticle(Particle.END_ROD, at, 1, 0, 0, 0, 0, null, true);
        }
        Point head = new Point(at.getX(), at.getY(), at.getZ());
        Point back = new Point(at.getX() - moved.getX(), at.getY() - moved.getY(), at.getZ() - moved.getZ());
        for (Point along : ShotFeel.between(back, head, TRAIL_STEP)) {
            world.spawnParticle(shot.trail(), along.x(), along.y(), along.z(), 1, 0.02, 0.02, 0.02, 0.0, null, true);
        }
    }

    /** The shot is over without a catch: nothing of its attack stays in the air. */
    private static void missed(Shot shot) {
        if (shot.attack() != null && shot.leads()) {
            shot.attack().clear();
        }
    }

    /** Every tick: the effects around the weapons whose strings are being pulled. */
    private void pullStrings() {
        for (UUID playerId : players) {
            Player player = plugin.getServer().getPlayer(playerId);
            Optional<Hunter> hunter = store.get(playerId);
            if (player == null || hunter.isEmpty()) {
                continue;
            }
            Weapon weapon = hunter.get().weapon();
            if (player.isHandRaised()
                    && !isTraining(player)
                    && player.getActiveItem().getType() == WeaponLook.material(weapon)) {
                shows.pull(player, weapon, hunter.get().extras().outfit(), player.getActiveItemUsedTime());
            } else {
                shows.letGo(player);
            }
        }
    }

    /** Everybody now and then, and every tick those who watch a roll: nobody may walk into their picture. */
    private void updateSight(boolean everybody) {
        for (UUID playerId : players) {
            Player player = plugin.getServer().getPlayer(playerId);
            if (player != null && (everybody || watchesRoll(player))) {
                updateSight(player);
            }
        }
    }

    /**
     * Far animals are hidden from a player; aiming through a better spyglass shows them farther
     * away. So zooming in really shows new animals. While the camera shows a roll all of them are
     * hidden, and the things of an event too: only the catch is in the picture (Fiq 23.12).
     */
    private void updateSight(Player player) {
        UUID playerId = player.getUniqueId();
        Optional<Hunter> found = store.get(playerId);
        Arena arena = arenaOf.get(playerId);
        if (found.isEmpty() || arena == null || !player.getWorld().equals(gameWorld.world())) {
            return;
        }
        Hunter hunter = found.get();
        boolean spyglass = player.isHandRaised() && player.getActiveItem().getType() == Material.SPYGLASS;
        // Guns have a scope built in: like a spyglass of level 3 all the time.
        int level = hunter.weapon().gun()
                ? Math.max(GUN_SCOPE_LEVEL, hunter.level(Upgrade.LUNETA))
                : hunter.level(Upgrade.LUNETA);
        // While their shot flies nothing is hidden from them: a hidden animal cannot be hit
        // (the server lets a player's arrows through entities the player does not see), and
        // the spyglass is down once the shot is fired.
        Follow follow = following.get(playerId);
        boolean shotFlying = follow != null
                || shots.values().stream().anyMatch(shot -> shot.shooter().equals(playerId));
        double sight =
                Upgrade.sight(level, spyglass || shotFlying || hunter.weapon().gun());
        double sightSquared = sight * sight;
        Location eye = player.getLocation();
        Location camera = follow == null ? eye : follow.back;
        Location flying = follow == null ? eye : follow.eye();
        boolean rolling = follow != null && follow.caught != null;
        for (Entity entity : arena.herd.entities()) {
            // Animals behind the red wall stay hidden until their zone is unlocked.
            boolean unlocked = arena.herd
                    .species(entity)
                    .map(species -> species.zone().isUnlocked(hunter.range()))
                    .orElse(false);
            Location at = entity.getLocation();
            double limit = arena.herd.isGuest(entity) ? Math.max(sightSquared, EVENT_SIGHT_SQUARED) : sightSquared;
            boolean visible = unlocked
                    && !rolling
                    && (at.distanceSquared(camera) <= limit || at.distanceSquared(flying) <= limit);
            if (visible && !player.canSee(entity)) {
                player.showEntity(plugin, entity);
            } else if (!visible && (rolling || !shotFlying) && player.canSee(entity)) {
                player.hideEntity(plugin, entity);
            }
        }
        arena.events.values().forEach(show -> show.showProps(plugin, player, !rolling));
        if (!rolling) {
            return;
        }
        for (Entity other : arena.rolled) {
            if (!other.equals(follow.caught) && other.isValid() && player.canSee(other)) {
                player.hideEntity(plugin, other);
                follow.away.add(other);
            }
        }
    }

    /**
     * An arrow hit an entity in the game world. Arrows never hurt anything here; a hit on a wild
     * animal is a catch.
     */
    void hitEntity(Projectile projectile, Entity target) {
        Optional<Arena> arena = wild(target);
        if (arena.isEmpty()) {
            // Through players and the animals in the pens, as if they were not there.
            return;
        }
        Shot shot = shots.remove(projectile.getUniqueId());
        Vector direction = projectile.getVelocity();
        Location touch = projectile.getLocation();
        projectile.remove();
        if (shot == null) {
            return;
        }
        Optional<Species> species = arena.flatMap(found -> found.herd.species(target));
        Player player = plugin.getServer().getPlayer(shot.shooter());
        Optional<Hunter> hunter = player == null ? Optional.empty() : hunter(player);
        if (species.isEmpty() || hunter.isEmpty() || !playing(player)) {
            missed(shot);
            return;
        }
        Zone zone = species.get().zone();
        if (!zone.isUnlocked(hunter.get().range())) {
            missed(shot);
            player.sendActionBar(
                    Text.text("<red>Ta strefa wymaga zasięgu <white>" + Text.number(zone.requiredRange())));
            return;
        }
        endVolley(shot);
        Location at = target.getLocation();
        double distance = Math.hypot(at.getX() - shot.originX(), at.getZ() - shot.originZ());
        if (shot.attack() != null && !shot.leads()) {
            // Another arrow of the volley led the attack: it starts anew where this one hit.
            shot.attack().clear();
        }
        Impact impact = new Impact(touch, direction, shot.attack());
        capture(player, hunter.get(), arena.get(), target, species.get(), distance, impact);
    }

    /**
     * How a shot hit an animal: where, which way it flew, and its attack that goes on around the animal (null when
     * the hunters play without the resource pack).
     */
    private record Impact(Location touch, Vector direction, ShotAttack attack) {}

    /** One shot catches one animal: the other arrows of a crossbow with Multishot are gone after the first hit. */
    private void endVolley(Shot hit) {
        shots.values().removeIf(shot -> {
            boolean same = shot.shooter().equals(hit.shooter()) && shot.firedTick() == hit.firedTick();
            if (same) shot.projectile().remove();
            return same;
        });
    }

    private void capture(
            Player player, Hunter hunter, Arena arena, Entity target, Species species, double distance, Impact impact) {
        ZoneEvent.Prize prize = prize(arena, target, player);
        arena.herd.capture(target);
        arena.rolled.removeIf(rolled -> !rolled.isValid());
        arena.rolled.add(target);
        // No longer one of the wild animals that the sight hides: the hunter sees their catch.
        player.showEntity(plugin, target);
        double luck = hunter.luck(distance) * (safari == SafariEvent.COSMOS ? 2 : 1) * prize.luck();
        DiceRoll roll = DiceRoll.roll(species, luck, safari, prize, random);
        Specimen specimen = roll.specimen();
        Optional<Specimen> madeRoom = hunter.givesWayTo(specimen).map(OwnedAnimal::specimen);
        SpecimenBook book = hunter.book();
        Zone zone = species.zone();
        boolean pageBefore = book.pageDone(zone);
        boolean goldBefore = book.goldPageDone(zone);
        boolean newSpecies = !book.caught(species);
        // Saved at once; the animation only shows it.
        Hunter.CatchOutcome outcome = hunter.addCatch(specimen);
        bookNews(
                player,
                specimen,
                newSpecies,
                !pageBefore && book.pageDone(zone),
                !goldBefore && book.goldPageDone(zone));
        afterCatch.accept(player, hunter);
        boolean tried = hunter.extras().endTrial(Instant.now());
        if (tried) {
            updateWeapon(player);
        }
        // The same rarity on the same animal again and again: the show gets shorter after the 10th.
        double pace = RevealMotion.pace(repeats(player, species, specimen.rarity()));
        Catch caught = new Catch(specimen, outcome, madeRoom, distance, tried);
        Reveal reveal =
                new Reveal(player, hunter, roll, caught, luck, target, impact, pace, prize != ZoneEvent.NOTHING);
        ShotAttack attack = impact.attack();
        watchCatch(
                player,
                target,
                reveal.height(),
                reveal.length(),
                attack == null ? CAMERA_GLIDE_TICKS : ATTACK_GLIDE_TICKS);
        reveal.start();
    }

    /** What a caught animal brings because it is one of an event; nothing more for all the others. */
    private static ZoneEvent.Prize prize(Arena arena, Entity target, Player hunter) {
        for (ZoneShow show : arena.events.values()) {
            Optional<ZoneEvent.Prize> prize = show.caught(target, hunter.getUniqueId());
            if (prize.isPresent()) {
                return prize.get();
            }
        }
        return ZoneEvent.NOTHING;
    }

    /**
     * One caught animal: where it went, who made room for it, how far the shot was, and whether it had extras on a free
     * trial.
     */
    private record Catch(
            Specimen specimen,
            Hunter.CatchOutcome outcome,
            Optional<Specimen> madeRoom,
            double distance,
            boolean tried) {}

    /** The news of a catch: the pen shows it, the hunter reads where it went, and rare ones everyone hears about. */
    private void tellCatch(Player player, Hunter hunter, Catch caught) {
        Specimen specimen = caught.specimen();
        Component name = fancyName(specimen);
        switch (caught.outcome()) {
            case PLACED -> refreshPen(player, hunter);
            case STORED ->
                player.sendMessage(Text.text(
                        "<gray>Zagroda jest pełna, więc <animal> czeka w schowku:"
                                + " <white>smycz w pasku → Wstaw najlepsze</white>.",
                        Placeholder.component("animal", name)));
            case SOLD ->
                player.sendMessage(Text.text(
                        "<gray>Masz już " + Hunter.MAX_ANIMALS + " lepszych zwierząt, więc <animal> od razu idzie"
                                + " na sprzedaż: <gold>+" + Money.format(specimen.sellValue()) + " ⛁",
                        Placeholder.component("animal", name)));
        }
        caught.madeRoom()
                .ifPresent(sold -> player.sendMessage(Text.text(
                        "<gray>Miałeś(-aś) " + Hunter.MAX_ANIMALS + " zwierząt, więc najsłabsze, <animal>, poszło na"
                                + " sprzedaż: <gold>+" + Money.format(sold.sellValue()) + " ⛁",
                        Placeholder.component("animal", fancyName(sold)))));
        if (specimen.rarity().isAnnounced()) {
            announce(Text.text(
                    "<light_purple>★</light_purple> <white><player></white> <gray>złapał(a)</gray> <animal>"
                            + odds(specimen) + " <gray>z " + Math.round(caught.distance()) + " m!",
                    Placeholder.unparsed("player", player.getName()),
                    Placeholder.component("animal", name)));
        }
        if (caught.tried()) {
            player.sendMessage(extrasLink("<light_purple>✦ To był strzał na próbę. Podoba Ci się?"
                    + " <white><u>Kliknij tutaj</u></white>, a zobaczysz dodatki w sklepie."));
        }
    }

    /** A message that opens the shop of the extras for shots when it is clicked. */
    private static Component extrasLink(String message) {
        return Text.text(message)
                .clickEvent(ClickEvent.runCommand("/lowy " + LowyCommands.EXTRAS))
                .hoverEvent(HoverEvent.showText(Text.text("<gray>Otwórz dodatki do strzału")));
    }

    private static Component fancyName(Specimen specimen) {
        return Text.text(
                Text.paint(specimen.finish().color(), "<b><name></b>"),
                Placeholder.unparsed("name", specimen.displayName()));
    }

    private static String odds(Specimen specimen) {
        return specimen.odds() > 1
                ? " <dark_gray>[</dark_gray>"
                        + Text.paint(specimen.rarity().color(), "1 na " + Text.number(specimen.odds()))
                        + "<dark_gray>]</dark_gray>"
                : "";
    }

    /**
     * How many times this hunter already caught this species in this rarity before the catch
     * being shown now, and counts the new one. Only kept while they play, nothing is saved.
     */
    private int repeats(Player player, Species species, Rarity rarity) {
        Map<String, Integer> counts = repeatCounts.computeIfAbsent(player.getUniqueId(), id -> new HashMap<>());
        return counts.merge(species.name() + ":" + rarity.name(), 1, Integer::sum) - 1;
    }

    /** Every tick: the helper teams follow their players, and wait while they aim. */
    private void moveHelpers() {
        if (!gameWorld.ready()) {
            return;
        }
        World world = gameWorld.world();
        for (UUID playerId : players) {
            Player player = plugin.getServer().getPlayer(playerId);
            Optional<Hunter> found = store.get(playerId);
            if (player == null || found.isEmpty() || !player.getWorld().equals(world)) {
                helpers.remove(playerId);
                continue;
            }
            // Helpers stay on the square: they go away while the player aims into the tunnel (or
            // stands on the shooting stand before it) and come back when they walk off.
            boolean hidden = aiming.contains(playerId)
                    || cameraAway(playerId)
                    || player.getLocation().getZ() > Layout.STAND_MIN_Z;
            if (hidden) {
                helpers.remove(playerId);
            } else {
                helpers.tick(player, found.get(), true);
            }
        }
    }

    /** Tells the hunter what their catch added to the book of catches. */
    private void bookNews(Player player, Specimen specimen, boolean newSpecies, boolean page, boolean goldPage) {
        Zone zone = specimen.species().zone();
        if (newSpecies) {
            player.sendMessage(Text.text(
                    "<aqua>📖 Nowy gatunek w księdze: <white><name></white> <gray>(" + zone.displayName() + " "
                            + hunter(player)
                                    .map(found -> found.book().caughtIn(zone))
                                    .orElse(0) + "/"
                            + Species.in(zone).size() + ")",
                    Placeholder.unparsed("name", specimen.species().displayName())));
        }
        if (page) {
            player.playSound(UNLOCK_SOUND);
            player.spawnParticle(Particle.END_ROD, player.getLocation().add(0, 1, 0), 55, .8, 1, .8, .08);
            player.sendMessage(Text.text("<gold>📖 Strona <" + zone.color() + ">" + zone.displayName() + "</"
                    + zone.color() + "> ukończona! <green>+" + SpecimenBook.PAGE_COINS_PERCENT
                    + "% monet z zagrody na zawsze."));
        }
        if (goldPage) {
            player.playSound(UNLOCK_SOUND);
            player.spawnParticle(Particle.END_ROD, player.getLocation().add(0, 1, 0), 55, .8, 1, .8, .08);
            player.sendMessage(Text.text("<gold>📖 Złota strona <" + zone.color() + ">" + zone.displayName() + "</"
                    + zone.color() + "> ukończona! <yellow>+" + SpecimenBook.GOLD_PAGE_LUCK_PERCENT
                    + "% szczęścia na zawsze."));
        }
    }

    /**
     * Starts the hunter over ({@link Hunter#rebirth()}): new items, the wall at the first zone,
     * and a show for everyone in the game.
     */
    void rebirth(Player player) {
        Optional<Hunter> found = hunter(player);
        if (found.isEmpty() || !found.get().rebirth()) {
            denied(player);
            return;
        }
        Hunter hunter = found.get();
        stopAiming(player, false);
        stopTraining(player, false);
        equip(player, hunter);
        refreshPen(player, hunter);
        arena(player).ifPresent(arena -> showWall(player, hunter, arena));
        sidebar.show(player, hunter);
        store.save(player.getUniqueId());
        accountXp(player, AccountXp.LOWY_REBIRTH);
        String title = Text.paint(Rebirth.color(hunter.rebirths()), "<b>" + Rebirth.title(hunter.rebirths()) + "</b>");
        player.showTitle(Title.title(
                Text.text(title),
                Text.text("<gray>Monety <gold>+" + hunter.rebirths() * Rebirth.COINS_PERCENT
                        + "%</gold>, szczęście <yellow>+"
                        + hunter.rebirths() * Rebirth.LUCK_PERCENT + "%</yellow>, drużyna do <white>"
                        + hunter.teamSize()),
                Title.Times.times(Duration.ofMillis(200), Duration.ofMillis(3000), Duration.ofMillis(600))));
        player.playSound(LEGEND_SOUND);
        player.getWorld()
                .spawnParticle(Particle.TOTEM_OF_UNDYING, player.getLocation().add(0, 1, 0), 120, 0.6, 1, 0.6, 0.5);
        Component announcement = Text.text(
                "<light_purple>✦</light_purple> <white><player></white> <gray>odrodził(a) się i jest teraz </gray>"
                        + title + "<gray>!",
                Placeholder.unparsed("player", player.getName()));
        for (Player other : gameWorld.world().getPlayers()) {
            other.sendMessage(announcement);
        }
    }

    /**
     * The catch animation, shown on the caught animal: it stops and rises, then climbs "1 na 10",
     * "1 na 100"... up to the catch's rarity, growing and glowing in the colour of each step.
     * Rarer catches climb longer. Then the animal shows its final look, bursts and flies to the
     * hunter as sparks.
     */
    private final class Reveal {

        private final Player player;
        private final Hunter hunter;
        private final Specimen specimen;
        private final Catch caught;
        /** False until the news of the catch is out ({@link #tellCatch}). */
        private boolean told;

        private final double luck;
        private final Entity target;
        /** The hit: the sparks and the push go on the way the shot flew. */
        private final Impact impact;
        /** Ticks since the hit, for the attack of the weapon. */
        private int struck;

        private final Location where;
        private final String glowEntry;
        private final double baseScale;
        /** At the hit: the animals of an event are giants, and shrink to their usual size when the dice start. */
        private final double wildScale;

        private final RevealStage stage;
        /** 1 for a new look, smaller when the same rarity was caught on this animal many times. */
        private final double pace;

        private final RollMusic music = new RollMusic();
        private Follow shotView;
        private final CatchDice dice;
        private final RollBlocks blocks;
        private final Clearing clearing;
        private final List<Rarity> steps = new ArrayList<>();
        private int step;
        /** Ticks since the dice started to roll; below 0 while the attack goes on alone. */
        private int age;
        /** Where the animal stands: it jumps up from here and lands here again. */
        private Location ground;
        /** The height of the floor before the animal, for the dice. */
        private double floor;
        /** The tick when night began for the hunter (from legendary on), or -1. */
        private int nightSince = -1;

        private long nightFrom;
        /** The hunter does not want to watch the dice. */
        private boolean skipped;
        /** The colour the animal glows in now: a hex colour or the rainbow. */
        private String color = "#ffffff";

        Reveal(
                Player player,
                Hunter hunter,
                DiceRoll roll,
                Catch caught,
                double luck,
                Entity target,
                Impact impact,
                double pace,
                boolean giant) {
            this.pace = pace;
            this.player = player;
            this.hunter = hunter;
            this.specimen = roll.specimen();
            this.dice = new CatchDice(roll.rounds(), pace);
            this.caught = caught;
            this.blocks = new RollBlocks(plugin, player, specimen.species().zone());
            this.clearing = new Clearing(player);
            this.luck = luck;
            this.target = target;
            this.impact = impact;
            this.age = -RevealMotion.lead(
                    impact.attack() == null ? 0 : impact.attack().show().blow());
            this.where = target.getLocation().add(0, 0.6, 0);
            this.glowEntry = target.getUniqueId().toString();
            AttributeInstance scale =
                    target instanceof LivingEntity living ? living.getAttribute(Attribute.SCALE) : null;
            this.wildScale = scale == null ? 1.0 : scale.getBaseValue();
            this.baseScale = giant ? 1.0 : wildScale;
            this.stage = new RevealStage(baseScale / wildScale);
            for (Rarity rarity : Rarity.values()) {
                if (rarity != Rarity.POSPOLITY && rarity.compareTo(specimen.rarity()) <= 0) {
                    steps.add(rarity);
                }
            }
        }

        /** Ticks of the whole animation, from the hit to the burst; ask before it starts. */
        long length() {
            return end() - age;
        }

        /** The {@link #age} when the animal bursts. */
        private int end() {
            return finishAt() + RevealMotion.hold(specimen.rarity(), pace);
        }

        private int finishAt() {
            return RevealMotion.cue(steps.size(), pace);
        }

        void start() {
            target.setInvulnerable(true);
            target.setGravity(false);
            target.setVelocity(new Vector());
            if (target instanceof LivingEntity living) {
                living.setAI(false);
            }
            shotView = following.get(player.getUniqueId());
            if (shotView != null && shotView.watch != null) {
                shotView.skip = this::skip;
                stage.raise(shotView.raised);
                clearing.open(target.getLocation(), shotView.watch, RollBlocks.radius(width(), height()) + 1.5);
            }
            if (impact.attack() == null) {
                knock();
                impact();
            } else {
                impact.attack().strike(target, impact.touch(), impact.direction(), (int) length());
            }
            ground = target.getLocation();
            animate();
            if (age == 0) open();
        }

        /** The dice start to roll, and the blocks jump out of the ground. */
        private void open() {
            target.setGlowing(true);
            target.getWorld().playSound(target.getLocation(), "block.amethyst_block.hit", 1f, 0.6f);
            Ears.play(player, DICE_SOUND);
            dice.spawn(plugin, player, target);
            music.start(player);
            floor = RollBlocks.ground(ground, ground.getY());
            stage.stage(plugin, player, target, eye(), Rarity.POSPOLITY, true);
            blocks.open(ground, width(), height(), eye());
            showLuck(0);
        }

        /** The size of the animal while the dice roll; before that an animal of an event is a giant. */
        private double width() {
            return target.getWidth() * baseScale / wildScale;
        }

        private double height() {
            return target.getHeight() * baseScale / wildScale;
        }

        private void skip() {
            if (age < finishAt()) {
                skipped = true;
            } else {
                age = Math.max(age, end() - 1);
            }
        }

        /** Straight to the result: the lucky throws that were not shown yet all count at once. */
        private void jump() {
            age = finishAt();
            if (step == steps.size()) return;
            Rarity rarity = steps.getLast();
            step = steps.size();
            reached(rarity);
            showLuck(0);
        }

        /** The light, the caption and the blocks show the rarity the roll reached. */
        private void reached(Rarity rarity) {
            glow(rarity.color());
            stage.stage(plugin, player, target, eye(), rarity, false);
            blocks.step(step, age, rarity);
            if (shotView != null && rarity.compareTo(Rarity.LEGENDARNY) >= 0) {
                // From now on the camera goes around the animal.
                clearing.openAround(ground, eye());
            }
        }

        /** Where the hunter looks from now: the camera of the shot, or their own eyes. */
        private Location eye() {
            return shotView != null && shotView.camera.isValid() ? shotView.eye() : player.getEyeLocation();
        }

        private void showLuck(double tension) {
            player.sendActionBar(Text.text(
                    tension > 0
                            ? (age % 6 < 3 ? "<gold>" : "<yellow>") + "<b>Jeszcze jedna szóstka...</b>"
                            : "<gold><b>Szczęście ×" + Menus.decimal(luck) + "</b> <dark_gray>• <white>"
                                    + Math.round(caught.distance()) + " m"
                                    + (shotView == null || skipped ? "" : " <dark_gray>• <gray>Shift pomija")));
        }

        /** Dusk falls for the hunter alone when a roll reaches legendary, so the lights stand out. */
        private void night() {
            if (nightSince < 0) {
                if (step < Rarity.LEGENDARNY.ordinal()) return;
                nightSince = age;
                nightFrom = Math.min(ROLL_NIGHT, player.getPlayerTime() % 24_000);
            }
            int since = age - nightSince;
            if (since <= ROLL_NIGHT_TICKS) {
                player.setPlayerTime(nightFrom + (ROLL_NIGHT - nightFrom) * since / ROLL_NIGHT_TICKS, false);
            }
        }

        /** Takes the whole show away. Safe to call twice. */
        private void clearShow() {
            if (impact.attack() != null) impact.attack().clear();
            stage.clear();
            dice.remove();
            blocks.close();
            clearing.close();
            music.end(player);
            glow.remove(glowEntry);
            if (nightSince >= 0) {
                nightSince = -1;
                step = 0;
                if (twilight.contains(player.getUniqueId())) player.setPlayerTime(TWILIGHT, false);
                else player.resetPlayerTime();
            }
        }

        /** Once, with the result or when the show ends early: a catch is never lost without a word. */
        private void tell() {
            if (told || !playing(player)) return;
            told = true;
            tellCatch(player, hunter, caught);
        }

        private void animate() {
            plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 1L, 1L);
        }

        private void tick(BukkitTask task) {
            try {
                advanceReveal(task);
            } catch (RuntimeException failure) {
                task.cancel();
                plugin.getLogger()
                        .log(
                                Level.SEVERE,
                                "Catch reveal failed at tick " + age + ", step " + step + ", rarity "
                                        + specimen.rarity(),
                                failure);
                // The catch was already recorded. Never replay rewards or leave a locked camera.
                try {
                    clearShow();
                    tell();
                    target.remove();
                } finally {
                    if (shotView != null && following.get(player.getUniqueId()) == shotView && player.isOnline()) {
                        stopFollowing(player);
                    }
                }
            }
        }

        private void advanceReveal(BukkitTask task) {
            if (!target.isValid()) {
                task.cancel();
                clearShow();
                tell();
                return;
            }
            if (!player.isOnline()
                    || !players.contains(player.getUniqueId())
                    || !player.getWorld().equals(target.getWorld())) {
                task.cancel();
                burst();
                return;
            }
            age++;
            struck++;
            if (shotView != null && following.get(player.getUniqueId()) != shotView) {
                task.cancel();
                burst();
                return;
            }
            attack();
            if (age < 0) {
                return;
            }
            if (age == 0) {
                open();
            }
            if (skipped && age < finishAt()) {
                jump();
            }
            int remaining = finishAt() - age;
            int sinceStep = step == 0 ? -1 : age - RevealMotion.cue(step - 1, pace);
            Location at = target.getLocation();
            float yaw = at.getYaw();
            at.setX(ground.getX());
            at.setZ(ground.getZ());
            double hop = remaining > 0
                    ? RevealMotion.hop(sinceStep, .8, 9)
                    : RevealMotion.hop(-remaining, specimen.rarity().compareTo(Rarity.UNIKATOWY) >= 0 ? 1.5 : .8, 11);
            if (remaining > 14) at.setYaw(yaw + 4f + 6f * age / finishAt());
            else if (remaining >= 0) {
                at.setDirection(eye().toVector().subtract(at.toVector()).setY(0));
                at.setYaw(RevealMotion.turn(yaw, at.getYaw(), remaining));
            }
            move(at, hop);
            if (impact.attack() == null && age < ShotFeel.SQUASH_TICKS) {
                setScale(scaleNow() * ShotFeel.squash(age));
            } else if (wildScale != baseScale && age <= SHRINK_TICKS && step == 0) {
                setScale(scaleNow());
            }
            if (impact.attack() == null && age == IMPACT_FLASH_TICKS) {
                glow(Rarity.POSPOLITY.color());
            }
            if (Colors.RAINBOW.equals(color) && age % 2 == 0) {
                glow.add(RAINBOW_GLOW.get((age / 2) % RAINBOW_GLOW.size()), glowEntry);
            }
            if (step < steps.size() && age == RevealMotion.cue(step, pace)) nextStep();
            if (step > 0 && remaining > 0) {
                int since = age - RevealMotion.cue(step - 1, pace);
                if (since <= 6)
                    setScale(baseScale * (RevealMotion.growth(step - 1) + .155 * RevealMotion.ease(since / 6.0)));
            }
            if (remaining <= 0 && remaining >= -9) {
                double from = RevealMotion.growth(step);
                double to = Math.min(
                        MAX_ROLL_SCALE / baseScale,
                        RevealMotion.growth(step + 1) * specimen.size().scale());
                setScale(baseScale * (from + (to - from) * RevealMotion.ease(-remaining / 9.0)));
            }
            night();
            double tension = remaining > 0 ? dice.tension(age, step) : 0;
            stage.frame(
                    target,
                    at,
                    eye(),
                    shotView == null ? null : shotView.steady,
                    age,
                    finishAt(),
                    dust(),
                    remaining > 0 ? RevealMotion.charging(step, age, pace) : 0,
                    tension);
            if (shotView != null && shotView.steady == null && age >= RevealStage.FILM_FROM - 1) {
                shotView.steady = new SteadyDisplay<>(shotView.camera);
            }
            sparkle(at);
            if (remaining > 0) {
                dice.frame(player, target, at, age, step, eye(), floor);
                if (tension > 0 && age % 6 == 0) {
                    Ears.play(player, "entity.warden.heartbeat", SoundCategory.PLAYERS, .9f, 1.5f);
                }
                if (age % 3 == 0) showLuck(tension);
            }
            if (remaining == 0) {
                dice.remove();
                music.drop(player);
                finish();
            }
            blocks.frame(age, tension, -remaining, specimen.rarity(), end() - age);
            if (age >= end()) {
                task.cancel();
                burst();
            }
        }

        /**
         * A tick of the weapon's attack: it holds the animal, strikes it, throws it up and fades while the dice
         * already roll.
         */
        private void attack() {
            if (impact.attack() == null) {
                return;
            }
            ShotShow show = impact.attack().show();
            impact.attack().frame(struck);
            int since = struck - show.blow();
            if (since == 0) {
                impact();
            } else if (since > 0 && since < ShotFeel.SQUASH_TICKS) {
                setScale(scaleNow() * ShotFeel.squash(since));
            }
            if (since == IMPACT_FLASH_TICKS) {
                glow((step == 0 ? Rarity.POSPOLITY : steps.get(step - 1)).color());
            }
            if (since >= 0
                    && since <= ShotFeel.SHAKE_TICKS
                    && shotView != null
                    && shotView.watch != null
                    && shotView.steady == null) {
                Point shake = ShotFeel.shake(since, random);
                shotView.camera.setTeleportDuration(1);
                shotView.camera.teleport(shotView.watch.clone().add(shake.x(), shake.y(), shake.z()));
            }
            if (age < 0) {
                Location at = ground.clone();
                at.setYaw(target.getLocation().getYaw() + (float) show.spin(struck));
                move(at, 0);
            }
        }

        /**
         * Puts the animal in its place of this tick: {@code hop} above the ground, or where the attack holds it. The
         * players see it there a little later, so it goes where the attack will hold it by then.
         */
        private void move(Location at, double hop) {
            at.setY(height(hop, 0));
            Location ahead = at.clone();
            ahead.setY(height(hop, OwnMoves.LATE));
            OwnMoves.show(target, ahead, struck);
        }

        /** The height of the animal when the attack is {@code later} ticks further. */
        private double height(double hop, int later) {
            double held = impact.attack() == null ? 0 : impact.attack().show().lift(struck + later);
            // Below zero the attack pulls the animal into the ground.
            return ground.getY() + (held < 0 ? held : Math.max(hop, held));
        }

        /** The animal is knocked a little the way the shot flew. */
        private void knock() {
            Vector push = impact.direction().clone().setY(0);
            if (push.lengthSquared() > 1e-6) {
                target.teleport(target.getLocation().add(push.normalize().multiply(IMPACT_PUSH)));
            }
        }

        /**
         * The blow: the animal flinches, glows white and puffs up, and sparks spray on through it with a crack and
         * a thud. The hunter sees and hears the weapon's own attack instead of those.
         */
        private void impact() {
            if (target instanceof LivingEntity living) {
                living.playHurtAnimation(0f);
            }
            target.setGlowing(true);
            glow("#ffffff");
            setScale(scaleNow() * ShotFeel.squash(0));
            if (impact.attack() != null) {
                return;
            }
            Vector direction = impact.direction();
            Location center = target.getLocation().add(0, target.getHeight() / 2, 0);
            World world = center.getWorld();
            for (Point spark : ShotFeel.spray(point(direction), IMPACT_SPARKS, 0.6, 0.6, random)) {
                world.spawnParticle(Particle.CRIT, center, 0, spark.x(), spark.y(), spark.z(), 1.0, null, true);
            }
            for (Point spark : ShotFeel.spray(point(direction), IMPACT_SPARKS / 3, 0.9, 0.4, random)) {
                world.spawnParticle(
                        Particle.ELECTRIC_SPARK, center, 0, spark.x(), spark.y(), spark.z(), 1.0, null, true);
            }
            world.spawnParticle(Particle.POOF, center, 6, 0.15, 0.15, 0.15, 0.03, null, true);
            Ears.play(
                    player,
                    Sound.sound(
                            Key.key("entity.player.attack.crit"),
                            Sound.Source.PLAYER,
                            1f,
                            ShotFeel.vary(1.1f, random)));
            Ears.play(
                    player,
                    Sound.sound(
                            Key.key("entity.player.attack.strong"),
                            Sound.Source.PLAYER,
                            1f,
                            ShotFeel.vary(0.7f, random)));
        }

        /** One step up the rarities: bigger, a new colour, a higher note. */
        private void nextStep() {
            Rarity rarity = steps.get(step);
            step++;

            Location center = target.getLocation().add(0, target.getHeight() / 2, 0);
            target.getWorld().spawnParticle(Particle.END_ROD, center, 5, 0.2, 0.2, 0.2, 0.09, null, true);
            ring(center, 1.2 + target.getWidth(), 12);
            Ears.play(
                    player,
                    Sound.sound(
                            Key.key("block.note_block.pling"), Sound.Source.MASTER, 0.7f, RevealMotion.pitch(step)));
            reached(rarity);
        }

        private void glow(String hexOrRainbow) {
            color = hexOrRainbow;
            glow.add(
                    Colors.RAINBOW.equals(hexOrRainbow)
                            ? RAINBOW_GLOW.getFirst()
                            : NamedTextColor.nearestTo(TextColor.fromHexString(hexOrRainbow)),
                    glowEntry);
        }

        /** Its size before the first lucky throw. */
        private double scaleNow() {
            return wildScale + (baseScale - wildScale) * RevealMotion.ease(age / (double) SHRINK_TICKS);
        }

        private void setScale(double scale) {
            if (target instanceof LivingEntity living) {
                AttributeInstance attribute = living.getAttribute(Attribute.SCALE);
                if (attribute != null) {
                    attribute.setBaseValue(Math.min(scale, MAX_ROLL_SCALE));
                }
            }
        }

        /** Sparks circling the animal in its current colour. */
        private void sparkle(Location at) {
            double radius = 0.8 + target.getWidth();
            double angle = age * 0.5;
            Location spark = at.clone()
                    .add(
                            Math.cos(angle) * radius,
                            target.getHeight() * 0.5 + Math.sin(age * 0.2) * 0.4,
                            Math.sin(angle) * radius);
            at.getWorld().spawnParticle(Particle.DUST, spark, 2, 0.05, 0.05, 0.05, 0, dust(), true);
        }

        private void ring(Location center, double radius, int points) {
            for (int i = 0; i < points; i++) {
                double angle = Math.PI * 2 * i / points;
                center.getWorld()
                        .spawnParticle(
                                Particle.DUST,
                                center.clone().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius),
                                1,
                                0,
                                0,
                                0,
                                0,
                                dust(),
                                true);
            }
        }

        private Particle.DustOptions dust() {
            Color rgb = Colors.RAINBOW.equals(color)
                    ? Color.fromRGB(java.awt.Color.HSBtoRGB((age % 40) / 40f, 1f, 1f) & 0xFFFFFF)
                    : Color.fromRGB(Integer.parseInt(color.substring(1), 16));
            return new Particle.DustOptions(rgb, 1.6f);
        }

        /** The animal bursts and flies to the hunter as sparks. */
        private void burst() {
            clearShow();
            tell();
            Location at = target.getLocation();
            World world = at.getWorld();
            Location burst = at.clone().add(0, target.getHeight() / 2, 0);
            world.spawnParticle(Particle.POOF, burst, 30, 0.4, 0.4, 0.4, 0.05, null, true);
            world.spawnParticle(Particle.TOTEM_OF_UNDYING, burst, 40, 0.4, 0.4, 0.4, 0.4, null, true);
            world.playSound(burst, "entity.item.pickup", 1f, 0.7f);
            target.remove();
            if (shotView != null && following.get(player.getUniqueId()) == shotView && player.isOnline()) {
                returnCamera(player, shotView);
            }
            if (player.isOnline() && player.getWorld().equals(world) && !following.containsKey(player.getUniqueId())) {
                Vector toPlayer = player.getEyeLocation().toVector().subtract(burst.toVector());
                double length = Math.min(toPlayer.length(), 60);
                Vector direction = toPlayer.normalize();
                for (double d = 0; d < length; d += 1.5) {
                    world.spawnParticle(
                            Particle.WAX_OFF,
                            burst.clone().add(direction.clone().multiply(d)),
                            1,
                            0,
                            0,
                            0,
                            0,
                            null,
                            true);
                }
            }
        }

        private void finish() {
            Rarity rarity = specimen.rarity();
            if (specimen.finish() != Finish.ZWYKLY) {
                color = Colors.RAINBOW.equals(rarity.color()) ? Colors.RAINBOW : rarity.color();
                glow.add(GlowTeams.color(specimen.finish()), glowEntry);
            }
            GemPet.tint(target, specimen.finish());
            color = specimen.finish() == Finish.ZWYKLY
                    ? rarity.color()
                    : specimen.finish().color();
            Ears.play(player, "block.amethyst_block.chime", SoundCategory.MASTER, .95f, 1.4f);
            stage.result(fancyName(specimen), specimen);
            effects(rarity);
            if (caught.outcome() == Hunter.CatchOutcome.SOLD) {
                popup("+" + Money.format(specimen.sellValue()) + " ⛁");
            } else if (specimen.odds() > 1) {
                // A plain catch has its coins right under its name.
                popup("+" + Money.format(specimen.income()) + " ⛁/s");
            }
            tell();
        }

        private void effects(Rarity rarity) {
            // While the camera shows the animal, the effects burst around it.
            Location at = following.containsKey(player.getUniqueId())
                    ? target.getLocation().add(0, target.getHeight() / 2, 0)
                    : player.getLocation().add(0, 1, 0);
            World world = player.getWorld();
            switch (rarity) {
                case POSPOLITY -> Ears.play(player, CATCH_SOUND);
                case RZADKI -> {
                    Ears.play(player, CATCH_SOUND);
                    world.spawnParticle(Particle.HAPPY_VILLAGER, at, 25, 0.6, 0.8, 0.6, 0.0, null, true);
                }
                case SUPER_RZADKI -> {
                    Ears.play(player, RARE_SOUND);
                    world.spawnParticle(Particle.WITCH, at, 40, 0.6, 0.8, 0.6, 0.1, null, true);
                }
                case UNIKATOWY, EPICKI, MAGICZNY -> {
                    Ears.play(player, EPIC_SOUND);
                    world.spawnParticle(Particle.TOTEM_OF_UNDYING, at, 80, 0.6, 0.8, 0.6, 0.4, null, true);
                }
                case LEGENDARNY, RELIKTOWY -> {
                    Ears.play(player, EPIC_SOUND);
                    Ears.play(player, LEGEND_SOUND);
                    world.strikeLightningEffect(where);
                    world.spawnParticle(Particle.TOTEM_OF_UNDYING, at, 150, 0.8, 1.0, 0.8, 0.5, null, true);
                }
                case MITYCZNY, NIEBIANSKI, BOSKI, ASTRALNY, KOSMICZNY, WYMIAROWY, WIECZNY, NIESKONCZONY, PIERWOTNY -> {
                    Ears.play(player, EPIC_SOUND);
                    Ears.play(player, LEGEND_SOUND);
                    world.strikeLightningEffect(where);
                    world.spawnParticle(Particle.TOTEM_OF_UNDYING, at, 250, 1.0, 1.2, 1.0, 0.6, null, true);
                    world.spawnParticle(Particle.END_ROD, at, 120, 1.5, 1.5, 1.5, 0.15, null, true);
                    int bursts = rarity == Rarity.MITYCZNY ? 1 : rarity.compareTo(Rarity.WIECZNY) >= 0 ? 6 : 3;
                    for (int i = 0; i < bursts; i++) {
                        firework(eye().add(0, 2 + i, 0), rarity);
                    }
                }
            }
        }

        /**
         * The coins of the catch pop out above the animal; rarer catches pop bigger, like a critical hit. Before
         * the camera they come from under its feet, because above it are its name and its odds.
         */
        private void popup(String coins) {
            String color = Colors.RAINBOW.equals(specimen.rarity().color()) ? "#ffd700" : "#ffcc33";
            Location from = target.getLocation().add(0, target.getHeight() + 0.4, 0);
            double rise = 1;
            if (shotView != null) {
                Vector toCamera =
                        eye().toVector().subtract(ground.toVector()).setY(0).normalize();
                from = ground.clone()
                        .add(toCamera.multiply(target.getWidth() * .5 + .5))
                        .subtract(0, .5, 0);
                rise = .4;
            }
            FloatingText.pop(
                    plugin,
                    from,
                    Text.text(Text.paint(color, "<b>" + coins + "</b>")),
                    ShotFeel.popupScale(specimen.rarity()),
                    rise);
        }

        private void firework(Location at, Rarity rarity) {
            Consumer<Firework> setup = firework -> {
                firework.setPersistent(false);
                FireworkMeta meta = firework.getFireworkMeta();
                meta.addEffect(FireworkEffect.builder()
                        .with(rarity == Rarity.MITYCZNY ? FireworkEffect.Type.BALL_LARGE : FireworkEffect.Type.STAR)
                        .withColor(Color.RED, Color.ORANGE, Color.YELLOW, Color.LIME, Color.AQUA, Color.FUCHSIA)
                        .withFade(Color.WHITE)
                        .trail(true)
                        .flicker(true)
                        .build());
                meta.setPower(0);
                firework.setFireworkMeta(meta);
            };
            Firework firework = at.getWorld().spawn(at, Firework.class, setup);
            plugin.getServer().getScheduler().runTaskLater(plugin, firework::detonate, 2L);
        }
    }

    /** An arrow hit a block. The boards give range only at the range, where the weapon shoots by itself. */
    void hitBlock(Projectile projectile, Block block) {
        Shot shot = shots.remove(projectile.getUniqueId());
        plugin.getServer().getScheduler().runTask(plugin, () -> projectile.remove());
        if (shot == null) {
            return;
        }
        missed(shot);
        int boardOf = Layout.boardOwnerPlot(block.getX() - shot.offsetX(), block.getY(), block.getZ());
        if (boardOf < 0) {
            return;
        }
        Player player = plugin.getServer().getPlayer(shot.shooter());
        if (player == null || !playing(player)) {
            return;
        }
        OptionalInt own = arena(player)
                .map(arena -> arena.pens.plotOf(player.getUniqueId()))
                .orElse(OptionalInt.empty());
        player.sendActionBar(Text.text(
                own.isPresent() && own.getAsInt() == boardOf
                        ? "<yellow>Stań na złotym bloku przy tarczy: tam broń strzela sama i zbiera zasięg."
                        : "<red>To nie Twoja tarcza. Trenuj przy swojej zagrodzie."));
    }

    /** A shot of the range hit the board. */
    private void train(Player player, Hunter hunter, TrainingSession session, TrainingDrill.Shot shot) {
        Zone before = hunter.farthestZone();
        long gained = hunter.train(System.currentTimeMillis(), shot.factor());
        if (gained == 0) {
            return;
        }
        session.score(shot, gained, hunter.target());
        if (shot.gold()) {
            onSignal.accept(player, GOLDEN_FIELD);
        }
        String streak = shot.streak() > 1 ? " <yellow>seria " + shot.streak() : "";
        player.sendActionBar(Text.text(
                shot.gold()
                        ? "<gold><b>+" + Text.compact(gained) + " zasięgu ×" + shot.factor() + "</b>" + streak
                        : "<aqua>+" + Text.compact(gained) + " zasięgu <dark_gray>• <gold>złote pole: ×"
                                + TrainingDrill.GOLD_FACTOR
                                + " <dark_gray>• <white>Shift</white> <gray>kończy"));
        updateBar(player, hunter);
        Zone after = hunter.farthestZone();
        if (after != before) {
            player.playSound(UNLOCK_SOUND);
            player.spawnParticle(Particle.END_ROD, player.getLocation().add(0, 1, 0), 55, .8, 1, .8, .08);
            player.showTitle(Title.title(
                    Text.text("<" + after.color() + "><b>" + after.displayName()),
                    Text.text("<gray>Nowa strefa odblokowana!")));
            arena(player).ifPresent(arena -> showWall(player, hunter, arena));
            accountXp(player, AccountXp.LOWY_NEW_ZONE);
        }
    }

    /** Account XP (the level on the board) for progress in Łowcy, shared with every game. */
    private void accountXp(Player player, long xp) {
        ProfileService profiles = plugin.getServer().getServicesManager().load(ProfileService.class);
        if (profiles != null && profiles.profile(player.getUniqueId()).isPresent()) {
            profiles.addXp(player.getUniqueId(), xp);
            player.sendMessage(Text.text("<aqua>+" + xp + " XP <gray>do poziomu konta"));
        }
    }

    private int[] population(Arena arena) {
        Zone[] zones = Zone.values();
        int[] targets = new int[zones.length];
        arenaOf.forEach((id, copy) -> {
            if (copy != arena) return;
            Player player = plugin.getServer().getPlayer(id);
            if (player == null) return;
            Follow follow = following.get(id);
            double origin = follow == null ? player.getLocation().getZ() : follow.back.getZ();
            double camera = follow == null ? origin : follow.eye().getZ();
            int last = store.get(id).map(h -> h.farthestZone().ordinal()).orElse(0);
            int extra = safari == SafariEvent.HERD ? 8 : safari == SafariEvent.LEGEND ? 1 : 0;
            HerdPopulation.include(targets, last, origin, camera, extra);
        });
        return targets;
    }

    // ---- the events of the zones ----

    private record EventStart(Arena arena, Zone zone) {}

    /** One event starts in a tick, not all at once: finding ways for its animals takes a few milliseconds. */
    private final Deque<EventStart> eventStarts = new ArrayDeque<>();

    private static boolean nearZone(double z, Zone zone) {
        return z >= Layout.zoneStartZ(zone) - EVENT_NEAR && z <= Layout.zoneEndZ(zone) + EVENT_NEAR;
    }

    /** The zone a hunter aims at: the one under their camera, or the first one for those who stand before it. */
    private Optional<Zone> huntedZone(Player player) {
        Follow follow = following.get(player.getUniqueId());
        double z = (follow == null ? player.getLocation() : follow.back).getZ();
        return z < Layout.STAND_MIN_Z ? Optional.empty() : Layout.zoneAt(0, Math.max(z, Layout.FIRST_ZONE_Z));
    }

    /** For staff: starts the event of the zone they aim at now. Empty if they do not hunt or it is going on. */
    Optional<ZoneEvent> startEvent(Player player) {
        return arena(player)
                .flatMap(arena -> huntedZone(player).filter(arena::startEvent).map(ZoneEvent::of));
    }

    /** A hunter who aims at a zone with an event reads what it is; then the time left. True if there is one. */
    private boolean tellEvent(Player player, Arena arena, long phase) {
        Optional<Zone> zone = huntedZone(player);
        if (zone.isEmpty() || following.containsKey(player.getUniqueId())) {
            return false;
        }
        ZoneShow show = arena.events.get(zone.get());
        if (show == null) {
            int left = ZoneEvent.startsIn(phase);
            if (left > EVENT_SOON || safari != null) {
                return false;
            }
            player.sendActionBar(Text.text(Text.paint(
                            zone.get().color(), "<b>" + ZoneEvent.of(zone.get()).title() + "</b>")
                    + " <white>za " + left + " s"));
            return true;
        }
        ZoneEvent event = show.event();
        int left = show.secondsLeft();
        if (left >= EVENT_LATE && show.tellsNow(player)) {
            player.showTitle(Title.title(
                    Text.text(Text.paint(event.zone().color(), "<b>" + event.title() + "</b>")),
                    Text.text("<white>" + event.hint()),
                    Title.Times.times(Duration.ofMillis(200), Duration.ofMillis(2600), Duration.ofMillis(500))));
        }
        player.sendActionBar(
                Text.text("<gold><b>" + event.title() + "</b> <white>• " + left + " s <gray>• <gold>złote iskry</gold>:"
                        + " szczęście ×" + Math.round(ZoneEvent.LEADER.luck()) + ", reszta ×"
                        + Math.round(ZoneEvent.FOLLOWER.luck())));
        return true;
    }

    private void tellCatches(ZoneShow show) {
        for (UUID id : show.hunters()) {
            Player player = plugin.getServer().getPlayer(id);
            if (player != null) {
                player.sendMessage(Text.text("<gold>✦ " + show.event().title() + "</gold> <gray>• koniec, Twoje okazy:"
                        + " <white>" + show.catchesOf(id)));
            }
        }
    }

    // ---- every second ----

    void tickSecond() {
        if (!gameWorld.ready()) {
            return;
        }
        seconds++;
        long phase = seconds % SafariEvent.CYCLE;
        if (phase == 0) {
            safari = SafariEvent.next(previousSafari, random);
            previousSafari = safari;
        } else if (phase == SafariEvent.DURATION) {
            safari = null;
        }
        Component countdown = Text.text(
                safari == null
                        ? "<yellow>Safari za " + (SafariEvent.CYCLE - phase) + " s"
                        : safari.label + " <white>• " + (SafariEvent.DURATION - phase) + " s");
        Component soon = countdown.append(
                Text.text("<newline><aqua>Wydarzenia w krainach za " + ZoneEvent.startsIn(phase) + " s"));
        Component now = countdown.append(Text.text("<newline><aqua><b>Trwają wydarzenia w krainach!"));
        World world = gameWorld.world();
        OptionalInt spare = TunnelPool.spare(seats());
        for (Iterator<Arena> iterator = arenas.iterator(); iterator.hasNext(); ) {
            Arena arena = iterator.next();
            if (arena.active()) {
                arena.clock.text(arena.events.isEmpty() ? soon : now);
                arena.herd.tickSecond(world, population(arena), safari);
                arena.pens.sparkle();
                spinStallSigns(arena);
                whisper(arena);
                arena.crateStands.tickSecond(seconds);
                arena.machineStands.tickSecond(seconds);
                if (ZoneEvent.startsAt(phase)) {
                    arena.hunters().stream()
                            .flatMap(player -> huntedZone(player).stream())
                            .distinct()
                            .forEach(zone -> eventStarts.add(new EventStart(arena, zone)));
                }
            } else {
                arena.clearEvents();
                if (!arena.herd.entities().isEmpty()) {
                    arena.herd.clear();
                }
                boolean inStock = spare.isPresent() && spare.getAsInt() == arena.index;
                if (++arena.idleSeconds >= TunnelPool.IDLE_SECONDS && !inStock) {
                    plugin.getLogger().info("Tunnel " + arena.index + " goes to sleep");
                    arena.clear();
                    iterator.remove();
                }
            }
        }
        keepStock();
        if (seconds % DAY_EVERY_SECONDS == 0) {
            gameWorld.keepDay();
        }
        YearMonth season = RaceCalendar.season(Clock.systemUTC());
        // Also in the second a contest ends: its result counts the coins of that moment.
        if (seconds % RANKING_EVERY_SECONDS == 1 || !season.equals(rankedSeason)) {
            rankedSeason = season;
            refreshRanking();
        }
        if (seconds % SAVE_EVERY_SECONDS == 0) {
            for (UUID playerId : players) {
                Player player = plugin.getServer().getPlayer(playerId);
                if (player != null) {
                    // A skin plugin may set the skin a moment after the player joined.
                    rememberSkin(player);
                }
                store.save(playerId);
            }
        }
        for (UUID playerId : players) {
            Player player = plugin.getServer().getPlayer(playerId);
            Optional<Hunter> found = store.get(playerId);
            if (player == null || found.isEmpty()) {
                continue;
            }
            Hunter hunter = found.get();
            RollMusic.background(player);
            hunter.raceIn(season);
            hunter.earnSecond();
            if (safari != null && phase == 0) player.sendMessage(countdown);
            ItemStack arrows = player.getInventory().getItem(ARROW_SLOT);
            if (arrows == null || arrows.getType() != Material.ARROW || arrows.getAmount() < ARROWS / 2) {
                player.getInventory().setItem(ARROW_SLOT, ItemStack.of(Material.ARROW, ARROWS));
            }
            if (seconds % WALL_EVERY_SECONDS == 0) {
                // Again and again: a chunk sent anew forgets fake blocks.
                arena(player).ifPresent(arena -> showWall(player, hunter, arena));
            }
            if (!cameraAway(playerId) && outOfBounds(player)) {
                player.teleport(
                        gameWorld.spawn(arena(player).map(arena -> arena.index).orElse(0)));
                player.sendMessage(Text.text("<gray>Strzelaj z podestu, na pola nie da się zejść."));
            }
            sidebar.update(player, hunter);
            boolean event =
                    arena(player).map(arena -> tellEvent(player, arena, phase)).orElse(false);
            if (!event && aiming.contains(playerId) && !cameraAway(playerId)) {
                Zone farthest = hunter.farthestZone();
                if (farthest.next().isPresent() && player.getLocation().getZ() >= Layout.zoneEndZ(farthest) - 18) {
                    Zone next = farthest.next().orElseThrow();
                    player.sendActionBar(Text.text("<aqua>✦ " + next.displayName() + " <white>• brakuje "
                            + Text.number(next.requiredRange() - hunter.range()) + " zasięgu <gold>• "
                            + Species.countLabel(next)));
                } else player.sendActionBar(safari == null || phase % 5 >= 2 ? AIM_HINT : countdown);
            } else if (training.containsKey(playerId)) {
                training.get(playerId).hint().ifPresent(player::sendActionBar);
            }
            arena(player)
                    .ifPresent(arena -> arena.pens
                            .plotOf(playerId)
                            .ifPresent(plot -> arena.pens.update(plot, player.getName(), hunter)));
        }
        if (seconds % 2 == 0 && !players.isEmpty()) updateBoards();
    }

    private void updateBoards() {
        store.overlayOnline(ranking);
        var coins = Ranking.byMoney(ranking.values());
        var ranges = Ranking.byRange(ranking.values());
        arenas.forEach(arena -> arena.leaderboards.updateTop(coins, ranges));
    }

    /** Reads all saves in the background and puts the new numbers on the leaderboards. */
    private void refreshRanking() {
        store.ranking()
                .thenAccept(entries -> plugin.getServer().getScheduler().runTask(plugin, () -> {
                    ranking.clear();
                    for (var entry : entries) ranking.put(entry.playerId(), entry);
                    updateBoards();
                    onRanking.accept(entries);
                }));
    }

    /**
     * True if the player is somewhere they cannot get to by playing: under the stand, in the
     * tunnel (except as the aiming camera) or off their copy of the map.
     */
    private boolean outOfBounds(Player player) {
        Location at = player.getLocation();
        if (at.getY() < Layout.FALL_Y) {
            return true;
        }
        Arena arena = arenaOf.get(player.getUniqueId());
        if (arena == null) {
            return false;
        }
        double x = at.getX() - arena.offset();
        boolean offMap =
                x < Layout.PLATFORM_MIN_X - 3 || x > Layout.PLATFORM_MAX_X + 3 || at.getZ() < Layout.PLATFORM_MIN_Z - 3;
        boolean inTunnel = at.getZ() > Layout.STAND_EDGE_Z + 1.5 && !aiming.contains(player.getUniqueId());
        return offMap || inTunnel;
    }

    void shutdown() {
        for (UUID playerId : players) {
            Player player = plugin.getServer().getPlayer(playerId);
            if (player != null) {
                // First: a crate that is opening gives its rewards now.
                endShow(player);
            }
            store.save(playerId);
            if (player != null) {
                stopTraining(player, false);
                stopFollowing(player);
                stopAiming(player, false);
                sidebar.hide(player);
            }
        }
        players.clear();
        helpers.clear();
        aiming.clear();
        following.clear();
        watching.clear();
        walls.clear();
        training.clear();
        shots.values().forEach(shot -> shot.projectile().remove());
        shots.clear();
        arenas.forEach(Arena::clear);
        arenas.clear();
        arenaOf.clear();
        waiting.clear();
        loading.clear();
    }
}
