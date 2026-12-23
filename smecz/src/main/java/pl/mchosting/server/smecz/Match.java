package pl.mchosting.server.smecz;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.random.RandomGenerator;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.title.Title;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Input;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.EulerAngle;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * One match on one court: the players, the ball, the bot (in training), the score board and every
 * tick of play. The rules themselves are in {@link MatchRules}, the flight of the ball in {@link
 * BallPhysics} and the shots in {@link Shots}; this class connects them to the players in the game.
 */
final class Match {

    /** Stands for the bot wherever a player id is needed. */
    static final UUID BOT_ID = new UUID(0L, 0x5eL);

    static final double REACH = 4.5;
    /** Size of the ball model: big and easy to follow, like a beach volleyball. */
    private static final float BALL_SCALE = 2.2f;
    /** A dive reaches a ball at most this far away along the floor. */
    static final double DIVE_REACH = 2.0;

    private static final int COUNTDOWN_TICKS = 60;
    private static final int POINT_PAUSE = 50;
    /** A shorter pause when a replay of the point follows. */
    private static final int PAUSE_BEFORE_REPLAY = 30;
    /** The spectator camera is attached this many ticks after it appears (the client needs it first). */
    private static final int CAMERA_ATTACH = 2;

    private static final int END_PAUSE = 160;
    private static final int SERVE_TIMEOUT = 200;
    /** A click a little before the ball is in reach still counts. */
    private static final int SWING_BUFFER = 8;
    /** A right click waits this long for the ball to come into reach. */
    private static final int SET_BUFFER = 16;
    /** Pause between two balls of the practice machine. */
    private static final int PRACTICE_PAUSE = 30;
    /** Practice ends after three minutes without a click: an AFK player does not hold a court forever. */
    static final int PRACTICE_IDLE_TICKS = 3 * 60 * 20;

    private static final int HIT_COOLDOWN = 6;
    private static final int DIVE_TICKS = 16;
    /** A diving player lies on the floor this long. */
    private static final int LIE_TICKS = 24;

    private static final int DIVE_COOLDOWN = 30;
    /** The same player cannot play the ball twice within this many ticks (a click plus a dive). */
    private static final int SAME_PLAYER_TICKS = 15;

    private static final double DOUBLE_JUMP = 0.85;
    /** How far from a jumping player's raised hands a ball coming over the net is blocked. */
    private static final double BLOCK_REACH = 1.8;
    /** Feet closer to the middle of the net than this are inside the net's block. */
    private static final double NET_CLEARANCE = 0.82;
    /** A quick attack is possible this close to the net. */
    private static final double QUICK_ZONE = 4.0;

    private static final Sound BLOCK_SOUND = Sound.sound(Key.key("item.shield.block"), Sound.Source.PLAYER, 1f, 0.9f);
    private static final int SCOREBOARD_HEIGHT = 7;

    private static final Sound SET_SOUND = Sound.sound(Key.key("entity.slime.jump"), Sound.Source.PLAYER, 0.8f, 1.4f);
    private static final Sound WALL_SOUND = Sound.sound(Key.key("block.wood.hit"), Sound.Source.PLAYER, 1f, 0.8f);
    private static final Sound NET_SOUND = Sound.sound(Key.key("block.wool.hit"), Sound.Source.PLAYER, 1f, 0.7f);
    private static final Sound WHISTLE = Sound.sound(Key.key("block.note_block.flute"), Sound.Source.MASTER, 1f, 1.6f);
    private static final Sound WIN_POINT =
            Sound.sound(Key.key("entity.experience_orb.pickup"), Sound.Source.MASTER, 1f, 1f);
    private static final Sound LOSE_POINT =
            Sound.sound(Key.key("block.note_block.bass"), Sound.Source.MASTER, 1f, 0.6f);
    private static final Sound VICTORY =
            Sound.sound(Key.key("ui.toast.challenge_complete"), Sound.Source.MASTER, 1f, 1f);
    private static final Sound COUNT = Sound.sound(Key.key("block.note_block.hat"), Sound.Source.MASTER, 1f, 1f);
    /** Before a set point: a bell; before a match point: a heartbeat. */
    private static final Sound SET_POINT_SOUND =
            Sound.sound(Key.key("block.note_block.bell"), Sound.Source.MASTER, 1f, 0.8f);

    private static final Sound MATCH_POINT_SOUND =
            Sound.sound(Key.key("entity.warden.heartbeat"), Sound.Source.MASTER, 1f, 1f);
    private static final Sound DIVE_SOUND =
            Sound.sound(Key.key("entity.player.small_fall"), Sound.Source.PLAYER, 1f, 1f);

    enum Phase {
        COUNTDOWN,
        SERVE,
        RALLY,
        POINT,
        REPLAY,
        ENDED
    }

    private record Swing(boolean left, int expires) {}

    private final SmeczGame game;
    private final Server server;
    private final Arenas arenas;
    private final int court;
    private final Mode mode;
    private final List<List<UUID>> teams = List.of(new ArrayList<>(), new ArrayList<>());
    private final Map<UUID, Integer> teamOf = new HashMap<>();
    private final Map<UUID, String> names = new HashMap<>();
    private final Map<UUID, CourtShow> shows = new HashMap<>();
    /** Exit shows bought by the players: the last moment on the court, before the lobby. */
    private final Map<UUID, CourtShow> exits = new HashMap<>();

    private final Map<UUID, ItemStack> shirts = new HashMap<>();
    private final TeamPlay teamPlay = new TeamPlay();
    private final Map<UUID, PlayerStats> stats = new LinkedHashMap<>();
    private final int startedWith;
    /** Everybody who started, by team; players who leave stay here (ranked matches need them). */
    private final Map<UUID, Integer> lineup;

    private final MatchRules rules;
    private final RandomGenerator random;
    /** Practice: one player alone, a ball machine feeds balls, nothing is scored. */
    private final boolean practice;

    private int feeds;
    private int practiceGood;
    /** The last click or dive of a player (practice ends when nobody plays). */
    private int lastActivity;
    /** Points since the last replay; the first highlight of a match can be shown at once. */
    private int pointsSinceReplay = Replay.POINTS_BETWEEN;
    /** Speed of the last shot, for the caption of the replay. */
    private int lastShotKmh;
    /** What the replay shows, like „Smecz • 87 km/h”, and who scored (a player name: never a tag). */
    private String replayCaption = "";

    private String replayScorer = "";

    private final int[] rotation = {-1, -1};
    private final Map<UUID, Swing> swings = new HashMap<>();
    private final Map<UUID, Integer> cooldown = new HashMap<>();
    private final Map<UUID, Integer> diveUntil = new HashMap<>();
    private final Map<UUID, Integer> diveReady = new HashMap<>();
    /** Gloves each player bought and wears (only looks). */
    private final Map<UUID, Integer> gloveSwings = new HashMap<>();

    private final Map<UUID, BallEffect> gloves = new HashMap<>();

    private final BossBar bar;

    private final BotBrain bot;
    private ArmorStand botBody;
    private Vec3 botPos;
    private int botSwingUntil;
    private int botServeAt;

    private ItemDisplay ball;
    private TextDisplay scoreboard;
    private Vec3 ballPos = new Vec3(0, 3, 0);
    private Vec3 ballVel = Vec3.ZERO;
    private double ballGravity = BallPhysics.GRAVITY;
    private UUID lastToucher;
    private int lastTouchTick = -1000;
    /** Trail of the player who hit the ball last, bought in the lobby shop. */
    private BallEffect trail;

    private Vec3 landing;
    /** The tick the ball reaches the floor, or -1 when that is not known. */
    private int landAt = -1;
    /** After a point the ball bounces and rolls a little instead of stopping dead. */
    private Vec3 bounce = Vec3.ZERO;
    /** The ball stands still until this tick after a strong hit. */
    private int frozenUntil;

    private ShotKind lastKind;
    private final Map<UUID, Integer> lyingUntil = new HashMap<>();
    /** Height of each player's feet a tick ago and how fast it changes: the top of a jump is when it stops. */
    private final Map<UUID, Double> lastHeight = new HashMap<>();

    private final Map<UUID, Double> climb = new HashMap<>();
    /** Players who already saw the tip about the first touch (a lob) and the weak contact. */
    private final Map<UUID, Integer> tips = new HashMap<>();
    /** How often each player was told that a click did not reach the ball (at most three times). */
    private final Map<UUID, Integer> missTips = new HashMap<>();
    /** Where the ball fell for the last point, shown on the floor during the pause. */
    private Vec3 pointAt;

    private int pointWinner;
    private int pointSince;
    /** Point shows bought in the shop that are playing now. */
    private final List<PointFinale> finales = new ArrayList<>();
    /** Players who chose the aggressive serve with the right button; the others serve a lob. */
    private final Set<UUID> aggressiveServe = new HashSet<>();

    private int ballId;
    private int lastTouchTeam = -1;
    private float spin;

    private Phase phase = Phase.COUNTDOWN;
    private int timer = COUNTDOWN_TICKS;
    private int now;
    private int lastServeSwitch = -1;
    private UUID serverId;
    private int servingTeam = -1;
    private boolean walkover;

    private final Replay replay = new Replay();
    private boolean replayNext;
    private List<Replay.Frame> replayFrames = List.of();
    private int replayTick;
    private int replayLength;
    private ItemDisplay camera;
    private final Map<UUID, ArmorStand> ghosts = new HashMap<>();
    /** Where each player stood when the replay began; they come back there. */
    private final Map<UUID, Location> replayBack = new HashMap<>();
    /** Players looking through the replay camera right now. */
    private final Set<UUID> watching = new HashSet<>();

    Match(SmeczGame game, Arenas arenas, int court, MatchQueue.Teams lineup, RandomGenerator random) {
        this.game = game;
        this.server = game.server();
        this.arenas = arenas;
        this.court = court;
        this.mode = lineup.mode();
        addTeam(Court.BLUE, lineup.blue());
        addTeam(Court.RED, lineup.red());
        this.startedWith = teamOf.size();
        this.lineup = Map.copyOf(teamOf);
        if (mode == Mode.BOT) {
            bot = new BotBrain(Court.RED, random);
            teams.get(Court.RED).add(BOT_ID);
            names.put(BOT_ID, "Bot Odbijak");
            stats.put(BOT_ID, new PlayerStats());
        } else {
            bot = null;
        }
        this.practice = mode == Mode.PRACTICE;
        if (practice) {
            names.put(BOT_ID, "Wyrzutnia");
            stats.put(BOT_ID, new PlayerStats());
        }
        this.random = random;
        this.rules = new MatchRules(random.nextBoolean() ? Court.BLUE : Court.RED);
        this.bar = BossBar.bossBar(Component.empty(), 1f, BossBar.Color.WHITE, BossBar.Overlay.PROGRESS);
    }

    private void addTeam(int team, List<UUID> players) {
        for (UUID id : players) {
            teams.get(team).add(id);
            teamOf.put(id, team);
            stats.put(id, new PlayerStats());
            Player player = server.getPlayer(id);
            names.put(id, player != null ? player.getName() : "?");
        }
    }

    // ---- start and end ----------------------------------------------------

    /** Brings the players to the court and starts the countdown. */
    void start() {
        World world = arenas.at(court, Vec3.ZERO).getWorld();
        for (int team = 0; team < 2; team++) {
            List<UUID> roster = teams.get(team);
            for (int i = 0; i < roster.size(); i++) {
                Player player = server.getPlayer(roster.get(i));
                if (player != null) {
                    player.teleport(facingNet(Court.startSpot(team, i, roster.size()), team));
                    game.shop()
                            .show(player, CourtShow.Stage.ENTRY)
                            .ifPresent(show -> shows.put(player.getUniqueId(), show));
                    game.shop()
                            .show(player, CourtShow.Stage.EXIT)
                            .ifPresent(show -> exits.put(player.getUniqueId(), show));
                    game.shop().shirt(player).ifPresent(shirt -> shirts.put(player.getUniqueId(), shirt));
                    equip(player, team);
                    player.showBossBar(bar);
                }
            }
        }
        if (bot != null) {
            botPos = bot.home();
            botBody = world.spawn(arenas.at(court, botPos), ArmorStand.class, this::dressBot);
        }
        ball = world.spawn(arenas.at(court, ballPos), ItemDisplay.class, display -> {
            display.setItemStack(ballItem());
            display.setTeleportDuration(1);
            display.setInterpolationDuration(1);
            display.setTransformation(ballTransform(0));
            display.setBrightness(new Display.Brightness(15, 15));
            display.setGlowing(true);
            display.setGlowColorOverride(Color.WHITE);
            display.setPersistent(false);
        });
        scoreboard = world.spawn(arenas.at(court, new Vec3(0, SCOREBOARD_HEIGHT, 0)), TextDisplay.class, display -> {
            display.setBillboard(Display.Billboard.CENTER);
            display.setAlignment(TextDisplay.TextAlignment.CENTER);
            display.setTransformation(
                    new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(2.5f), new Quaternionf()));
            display.setDefaultBackground(false);
            display.setBackgroundColor(Color.fromARGB(0x80000000));
            display.setPersistent(false);
        });
        updateBoard();
        if (practice) {
            broadcast("<gold><b>Smecz!</b> <gray>Trening sam: wyrzutnia na zmianę zagrywa i wystawia Ci piłkę pod"
                    + " siatkę. Nic się nie liczy, ćwicz spokojnie. Wyjdziesz barierą na pasku.");
        } else {
            broadcast("<gold><b>Smecz!</b> <gray>" + mode.displayName() + ". Gramy do " + MatchRules.SETS_TO_WIN
                    + " wygranych setów. Set do " + MatchRules.POINTS_TO_WIN
                    + " punktów (2 punkty przewagi), trzeci do "
                    + MatchRules.LAST_SET_POINTS + ".");
        }
        broadcast(
                "<gray>LPM <white>atak</white> (w skoku <white>smecz</white>) • PPM <white>natychmiastowa wystawa</white>"
                        + " (celuj wzrokiem i W/A/S/D) • Shift <white>szczupak</white> • Spacja 2× <white>podwójny"
                        + " skok</white>");
    }

    private void dressBot(ArmorStand stand) {
        stand.setArms(true);
        stand.setBasePlate(false);
        stand.setGravity(false);
        stand.setInvulnerable(true);
        stand.setPersistent(false);
        stand.customName(Text.text("<color:" + Text.RED + "><b>Bot Odbijak"));
        stand.setCustomNameVisible(true);
        EntityEquipment equipment = stand.getEquipment();
        if (equipment != null) {
            equipment.setChestplate(dyed(Material.LEATHER_CHESTPLATE, Court.RED));
            equipment.setLeggings(dyed(Material.LEATHER_LEGGINGS, Court.RED));
            equipment.setBoots(dyed(Material.LEATHER_BOOTS, Court.RED));
            equipment.setHelmet(new ItemStack(Material.CARVED_PUMPKIN));
        }
    }

    private Location facingNet(Vec3 spot, int team) {
        Location at = arenas.at(court, spot);
        at.setYaw(team == Court.BLUE ? 0f : 180f);
        at.setPitch(0f);
        return at;
    }

    private void equip(Player player, int team) {
        player.closeInventory();
        player.getInventory().clear();
        player.setGameMode(GameMode.ADVENTURE);
        // Flying over the net would be too easy.
        player.setFlying(false);
        player.setAllowFlight(false);
        player.setFoodLevel(20);
        player.setFallDistance(0);
        // A nonempty offhand sends use-in-air packets even with the skin hand empty.
        Optional<BallEffect> worn = game.shop().worn(player.getUniqueId(), BallEffect.Kind.GLOVES);
        worn.ifPresentOrElse(
                glove -> gloves.put(player.getUniqueId(), glove), () -> gloves.remove(player.getUniqueId()));
        // The glove sits only in the offhand slot: its icon shows in the inventory, the hand itself
        // stays the skin, and a worn glove draws its aura around the main hand in first person.
        String model = worn.map(BallEffect::auraModel).orElse("smecz/rekawice/zwykle");
        player.getInventory().setItemInOffHand(ShopWindow.withModel(server, SmeczItems.gloves(), model));
        player.getInventory().setItem(4, SmeczItems.teamWool(team));
        player.getInventory().setItem(8, SmeczItems.leave(player.getServer()));
        player.getInventory().setHeldItemSlot(0);
        player.getInventory()
                .setChestplate(shirts.getOrDefault(player.getUniqueId(), dyed(Material.LEATHER_CHESTPLATE, team)));
        player.getInventory().setBoots(dyed(Material.LEATHER_BOOTS, team));
        player.addPotionEffect(
                new PotionEffect(PotionEffectType.JUMP_BOOST, PotionEffect.INFINITE_DURATION, 2, false, false, false));
        player.addPotionEffect(
                new PotionEffect(PotionEffectType.SPEED, PotionEffect.INFINITE_DURATION, 0, false, false, false));
    }

    private static ItemStack dyed(Material material, int team) {
        ItemStack item = new ItemStack(material);
        item.editMeta(
                LeatherArmorMeta.class,
                meta -> meta.setColor(
                        Color.fromRGB(Integer.parseInt(Text.teamColor(team).substring(1), 16))));
        return item;
    }

    /** Takes the game's items and effects away from a player who leaves the court. */
    static void strip(Player player) {
        player.setPose(Pose.STANDING, false);
        if (player.getGameMode() == GameMode.SPECTATOR) {
            player.setSpectatorTarget(null);
            player.setGameMode(GameMode.ADVENTURE);
        }
        player.getInventory().clear();
        player.setFlying(false);
        player.setAllowFlight(false);
        player.removePotionEffect(PotionEffectType.JUMP_BOOST);
        player.removePotionEffect(PotionEffectType.SPEED);
    }

    /** Removes everything this match put in the world. Players are handled by {@link SmeczGame}. */
    void cleanup() {
        endReplay();
        for (PointFinale finale : finales) {
            finale.stop();
        }
        finales.clear();
        if (ball != null) {
            ball.remove();
        }
        if (botBody != null) {
            botBody.remove();
        }
        if (scoreboard != null) {
            scoreboard.remove();
        }
        for (UUID id : teamOf.keySet()) {
            Player player = server.getPlayer(id);
            if (player != null) {
                player.hideBossBar(bar);
            }
        }
    }

    int court() {
        return court;
    }

    Mode mode() {
        return mode;
    }

    /** Players (not the bot) still in this match. */
    List<UUID> players() {
        return List.copyOf(teamOf.keySet());
    }

    boolean has(UUID player) {
        return teamOf.containsKey(player);
    }

    Phase phase() {
        return phase;
    }

    /** A player left the match (command, quit or another world). */
    void remove(UUID id) {
        Integer team = teamOf.remove(id);
        if (team == null) {
            return;
        }
        teams.get(team).remove(id);
        CourtShow exit = exits.remove(id);
        forget(id);
        Player player = server.getPlayer(id);
        if (player != null && exit != null && phase != Phase.ENDED && arenas.contains(player.getWorld())) {
            // Leaving in the middle of the match: the others see the closing burst of the exit show.
            exit.finale(player.getLocation(), online());
        }
        if (player != null) {
            player.hideBossBar(bar);
            if (replayBack.containsKey(id)) {
                if (arenas.contains(player.getWorld())) {
                    leaveReplay(player);
                } else {
                    // Already in another world (/hub, a friend's teleport): never pulled back.
                    replayBack.remove(id);
                    watching.remove(id);
                }
            }
        }
        replayBack.remove(id);
        watching.remove(id);
        if (phase == Phase.ENDED) {
            return;
        }
        if (!practice && rules.finished()) {
            // The last point is already played: the result stands, whoever leaves during its
            // pause or replay (no walkover against the real winner, no rewards taken away).
            finish(rules.winner());
            if (teamOf.isEmpty()) {
                timer = 0;
            }
            return;
        }
        if (teamOf.isEmpty()) {
            // Nobody is left to see the end.
            phase = Phase.ENDED;
            timer = 0;
            return;
        }
        if (teams.get(team).isEmpty()) {
            walkover = true;
            rules.walkover(team);
            broadcast("<gray>" + Text.teamName(team) + " <gray>nie mają już graczy.");
            finish(Court.opponent(team));
            return;
        }
        if (phase == Phase.SERVE && id.equals(serverId)) {
            // The server left with the ball in their hands: the next player of the team serves.
            beginServe();
        }
    }

    /** Drops everything remembered about a player who is no longer in the match. */
    private void forget(UUID id) {
        swings.remove(id);
        cooldown.remove(id);
        diveUntil.remove(id);
        diveReady.remove(id);
        lyingUntil.remove(id);
        gloves.remove(id);
        gloveSwings.remove(id);
        shows.remove(id);
        aggressiveServe.remove(id);
        lastHeight.remove(id);
        climb.remove(id);
        missTips.remove(id);
    }

    // ---- input ------------------------------------------------------------

    /** A left or right click of a player in this match. */
    void swing(Player player, boolean left) {
        UUID id = player.getUniqueId();
        if (!teamOf.containsKey(id)) {
            return;
        }
        lastActivity = now;
        if (left && gloves.containsKey(id)) gloveSwings.put(id, now);
        if (phase == Phase.SERVE && id.equals(serverId)) {
            if (left) {
                boolean fast = aggressiveServe.contains(id);
                serve(fast ? ShotKind.FAST_SERVE : ShotKind.SERVE, serveAim(player));
            } else {
                // Block interaction and offhand use can arrive together for the same click.
                if (lastServeSwitch == now) {
                    return;
                }
                lastServeSwitch = now;
                if (!aggressiveServe.remove(id)) {
                    aggressiveServe.add(id);
                }
                player.sendActionBar(Text.text(
                        aggressiveServe.contains(id)
                                ? "<red><b>Mocna zagrywka</b> <gray>• nisko i szybko • PPM zmienia"
                                : "<aqua><b>Lob</b> <gray>• wysoko i wolno • PPM zmienia"));
                player.playSound(COUNT);
            }
            return;
        }
        if (phase != Phase.RALLY) {
            return;
        }
        if (!tryHit(player, left, false)) {
            // A set waits a little longer for the ball: in first person it is easy to click early.
            swings.put(id, new Swing(left, now + (left ? SWING_BUFFER : SET_BUFFER)));
        }
    }

    /** Shift: a dive forward that saves low balls on its own. */
    void dive(Player player) {
        UUID id = player.getUniqueId();
        if (!teamOf.containsKey(id) || phase == Phase.ENDED || phase == Phase.COUNTDOWN || phase == Phase.REPLAY) {
            return;
        }
        if (diveReady.getOrDefault(id, 0) > now || localFeet(player).y() > 0.2) {
            return;
        }
        Vector look = player.getLocation().getDirection().setY(0);
        if (look.lengthSquared() < 1e-6) {
            return;
        }
        look.normalize();
        // W/A/S/D choose the direction (a dash back is possible); no key = where the player looks.
        Vector left = new Vector(look.getZ(), 0, -look.getX());
        Input input = player.getCurrentInput();
        Vector direction = look.clone()
                .multiply((input.isForward() ? 1 : 0) - (input.isBackward() ? 1 : 0))
                .add(left.multiply((input.isLeft() ? 1 : 0) - (input.isRight() ? 1 : 0)));
        if (direction.lengthSquared() < 1e-6) {
            direction = look;
        }
        player.setVelocity(direction.normalize().multiply(1.1).setY(0.25));
        player.playSound(DIVE_SOUND);
        lastActivity = now;
        diveUntil.put(id, now + DIVE_TICKS);
        // Thrown on the floor: the player lies flat for a moment.
        player.setPose(Pose.SWIMMING, true);
        lyingUntil.put(id, now + LIE_TICKS);
        diveReady.put(id, now + DIVE_COOLDOWN);
    }

    /**
     * Space twice: a second jump in the air. Flight is allowed only to catch the double tap; it is
     * taken away again until the player lands.
     */
    void doubleJump(Player player) {
        UUID id = player.getUniqueId();
        if (phase == Phase.REPLAY || player.getGameMode() == GameMode.SPECTATOR) {
            return;
        }
        player.setFlying(false);
        player.setAllowFlight(false);
        if (!teamOf.containsKey(id) || phase == Phase.ENDED) {
            return;
        }
        Vector look = player.getLocation().getDirection().setY(0);
        Vector push =
                look.lengthSquared() < 1e-6 ? new Vector() : look.normalize().multiply(0.25);
        player.setVelocity(push.setY(DOUBLE_JUMP));
        player.playSound(SET_SOUND);
        player.spawnParticle(Particle.CLOUD, player.getLocation(), 8, 0.2, 0, 0.2, 0.02);
    }

    /** Particles at the main hand of every player wearing bought gloves. */
    private void drawGloves() {
        if (gloves.isEmpty()) {
            return;
        }
        List<Player> viewers = online();
        for (Player player : viewers) {
            BallEffect glove = gloves.get(player.getUniqueId());
            if (glove == null || player.getGameMode() == GameMode.SPECTATOR) {
                continue;
            }
            Location feet = player.getLocation();
            Vec3 offset = GloveAnchor.offset(
                    player.getBodyYaw(),
                    player.getMainHand() == org.bukkit.inventory.MainHand.RIGHT,
                    lyingUntil.containsKey(player.getUniqueId()),
                    player.isSneaking(),
                    now - gloveSwings.getOrDefault(player.getUniqueId(), now - 6),
                    now);
            Location hand = feet.add(offset.x(), offset.y(), offset.z());
            for (Player viewer : viewers) {
                if (viewer != player) BallEffectLook.hand(viewer, glove, hand);
            }
        }
    }

    /** Dust and bits of the floor behind a player in the first moments of a dive. */
    private void drawSlides() {
        for (Map.Entry<UUID, Integer> entry : lyingUntil.entrySet()) {
            if (entry.getValue() - now < LIE_TICKS - 10) {
                continue;
            }
            Player player = server.getPlayer(entry.getKey());
            if (player != null) {
                Location feet = player.getLocation();
                HitFeedback.slide(
                        online(),
                        feet,
                        feet.clone().subtract(0, 0.5, 0).getBlock().getBlockData());
            }
        }
    }

    private static Color color(int team) {
        return Color.fromRGB(Integer.parseInt(Text.teamColor(team).substring(1), 16));
    }

    /** Divers get up again when their moment on the floor is over. */
    private void standUp() {
        for (Map.Entry<UUID, Integer> entry : List.copyOf(lyingUntil.entrySet())) {
            if (entry.getValue() <= now) {
                lyingUntil.remove(entry.getKey());
                Player player = server.getPlayer(entry.getKey());
                if (player != null) {
                    player.setPose(Pose.STANDING, false);
                }
            }
        }
    }

    /** While the ball stands still after a strong hit: sparks around it. */
    private void hitStopEffect() {
        Location at = arenas.at(court, ballPos);
        for (Player player : online()) {
            player.spawnParticle(
                    lastKind == ShotKind.SPIKE ? Particle.CRIT : Particle.ELECTRIC_SPARK, at, 6, 0.4, 0.4, 0.4, 0.1);
        }
    }

    private Vec3 setAim(Player player, int team) {
        Vec3 look = lookOf(player);
        Vec3 spot = Shots.aimOwn(localEye(player), look, team);
        Input input = player.getCurrentInput();
        Vec3 moved = Shots.nudge(spot, look, input.isForward(), input.isBackward(), input.isLeft(), input.isRight());
        // Moved by the keys, the set still stays on the own side.
        return Shots.aimOwn(new Vec3(moved.x(), 1, moved.z()), new Vec3(0, -1, 0), team);
    }

    /** Players standing on the floor get their double jump back. */
    private void refreshDoubleJumps() {
        for (Player player : online()) {
            if (!player.getAllowFlight() && localFeet(player).y() < 0.05) {
                player.setAllowFlight(true);
            }
        }
    }

    private Vec3 localFeet(Player player) {
        return Arenas.local(court, player.getLocation());
    }

    private Vec3 localEye(Player player) {
        return Arenas.local(court, player.getEyeLocation());
    }

    private static Vec3 lookOf(Player player) {
        Vector direction = player.getLocation().getDirection();
        return new Vec3(direction.getX(), direction.getY(), direction.getZ());
    }

    private boolean tryHit(Player player, boolean left, boolean diving) {
        UUID id = player.getUniqueId();
        Integer side = teamOf.get(id);
        if (side == null) {
            return false;
        }
        int team = side;
        if (cooldown.getOrDefault(id, 0) > now) {
            return false;
        }
        if (id.equals(lastToucher) && now - lastTouchTick < SAME_PLAYER_TICKS) {
            return false;
        }
        if (team == lastTouchTeam
                && (now < frozenUntil
                        || (lastKind != null && lastKind.crossesTheNet() && now - lastTouchTick < SAME_PLAYER_TICKS))) {
            // A teammate's spike or serve stands: a second click next to them never turns it into a weak hit.
            return false;
        }
        // The ball is played on the own side, or right above the net (a block).
        if (Court.sideOf(ballPos.z()) != team && Math.abs(ballPos.z()) > 1.5) {
            return false;
        }
        Vec3 eye = localEye(player);
        Vec3 feet = localFeet(player);
        if (diving) {
            // Strict on purpose: the dive saves only a ball coming down right at the player.
            if (feet.horizontalDistance(ballPos) > DIVE_REACH || ballPos.y() - feet.y() > 2.6) {
                return false;
            }
        }
        if (!diving && !inReach(player)) {
            return false;
        }
        if (!diving && canBlock(player, team)) {
            block(player, team);
            return true;
        }
        // The ball came from the other side: this is the team's first touch.
        boolean firstTouch = rules.touchTeam() != team;
        cooldown.put(id, now + HIT_COOLDOWN);
        swings.remove(id);
        diveUntil.remove(id);
        if (!diving && !left) {
            play(id, team, Shots.set(ballPos, setAim(player, team)));
            return true;
        }
        Vec3 look = lookOf(player);
        Vec3 target = Shots.aimAcross(eye, look, team);
        // The longer the rally, the faster the attacks.
        boolean jumping = feet.y() > 0.3;
        double speed = RallyPace.speed(rules.rally());
        Contact.Quality contact = Contact.of(eye, look, ballPos);
        // Perfect: a clean attack at the top of the jump, close to the ball.
        boolean perfect = !diving
                && !firstTouch
                && jumping
                && contact == Contact.Quality.CLEAN
                && TeamPlay.perfect(climb.getOrDefault(id, 1.0), feet.horizontalDistance(ballPos));
        double smashSpeed = perfect ? speed * 1.12 : speed;
        Shots.Shot shot;
        if (diving) {
            shot = Shots.dig(ballPos, team);
        } else if (firstTouch) {
            // Straight back over with the first touch is only a slow lob: set first, then attack.
            shot = Shots.lob(ballPos, target);
            tip(
                    player,
                    "<gray>Pierwsze odbicie leci <white>lobem</white> • najpierw <aqua>PPM wystawa</aqua>, potem"
                            + " atak");
        } else if (contact == Contact.Quality.WEAK) {
            shot = Shots.weak(ballPos, target);
            tip(player, "<gray>Słabe odbicie • piłka była za daleko z boku albo za plecami");
        } else if (jumping && quickChance(feet, team)) {
            shot = Shots.quick(ballPos, target, smashSpeed);
        } else if (jumping && ballPos.y() > Court.NET_TOP + 0.4) {
            shot = Shots.spike(ballPos, target, smashSpeed);
        } else {
            shot = Shots.hit(ballPos, target, speed);
        }
        play(id, team, shot);
        if (perfect && phase == Phase.RALLY && (shot.kind() == ShotKind.SPIKE || shot.kind() == ShotKind.QUICK)) {
            stats.get(id).perfect();
            player.sendActionBar(Text.text("<gold><b>✦ PERFECT SMASH ✦"));
            HitFeedback.perfect(online(), arenas.at(court, ballPos));
        }
        return true;
    }

    /**
     * A click that never reached the ball on the own side: the player learns what the green ring
     * under the feet means. Three times a match at most, so it never nags.
     */
    private void missTip(Player player) {
        UUID id = player.getUniqueId();
        int team = teamOf.getOrDefault(id, -1);
        if (team < 0 || Court.sideOf(ballPos.z()) != team || inReach(player)) {
            return;
        }
        if (localFeet(player).horizontalDistance(ballPos) > REACH + 4) {
            return;
        }
        if (missTips.merge(id, 1, Integer::sum) <= 3) {
            player.sendActionBar(
                    Text.text("<gray>Za daleko od piłki • odbijesz, gdy pod stopami świeci <green>zielone kółko"));
        }
    }

    /** A short hint on the action bar, at most three times a match for each player. */
    private void tip(Player player, String miniMessage) {
        int shown = tips.merge(player.getUniqueId(), 1, Integer::sum);
        if (shown <= 3) {
            player.sendActionBar(Text.text(miniMessage));
        }
    }

    /** Every tick: how fast each player's feet go up or down, for the perfect smash at the top of a jump. */
    private void trackHeights() {
        for (Player player : online()) {
            UUID id = player.getUniqueId();
            double y = localFeet(player).y();
            Double before = lastHeight.put(id, y);
            climb.put(id, before == null ? 0 : y - before);
        }
    }

    /**
     * A quick attack: a jump at the net while the teammate's set is still going up, before it gets
     * high. It is flat and fast and comes before the other team's block.
     */
    private boolean quickChance(Vec3 feet, int team) {
        return lastKind == ShotKind.SET
                && lastTouchTeam == team
                && ballVel.y() > 0
                && Math.abs(feet.z()) < QUICK_ZONE
                && ballPos.y() > Court.NET_TOP - 0.3;
    }

    /**
     * Whether the ball is close enough for a click. Generous on purpose: standing near the ring is
     * enough, the exact spot is not needed.
     */
    private boolean inReach(Player player) {
        Vec3 eye = localEye(player);
        Vec3 feet = localFeet(player);
        double above = ballPos.y() - feet.y();
        return eye.distance(ballPos) <= REACH
                || (feet.horizontalDistance(ballPos) <= REACH * 0.85 && above > -0.5 && above < REACH + 1.5);
    }

    /**
     * A block is possible when the other team just played the ball over the net and the player is
     * in the air at the net with the ball right above their hands.
     */
    private boolean canBlock(Player player, int team) {
        if (lastTouchTeam == team || lastTouchTeam < 0 || Math.abs(ballPos.z()) > 1.8 || ballPos.y() < Court.NET_TOP) {
            return false;
        }
        if (ballVel.z() * Court.direction(team) <= 0) {
            return false; // not coming towards this team
        }
        Vec3 feet = localFeet(player);
        if (feet.y() < 0.3 || Math.abs(feet.z()) > 2.5 || Court.sideOf(feet.z()) != team) {
            return false;
        }
        return feet.plus(new Vec3(0, 2.2, 0)).distance(ballPos) <= BLOCK_REACH;
    }

    private void block(Player player, int team) {
        UUID id = player.getUniqueId();
        ballPos = Shots.blockStart(ballPos, team);
        Shots.Shot shot = Shots.block(ballPos, team);
        rules.blocked(id, team);
        cooldown.put(id, now + HIT_COOLDOWN);
        swings.remove(id);
        applyShot(id, team, shot);
        Location at = arenas.at(court, ballPos);
        for (Player viewer : online()) {
            viewer.playSound(BLOCK_SOUND, at.getX(), at.getY(), at.getZ());
        }
        HitFeedback.block(online(), arenas.at(court, new Vec3(ballPos.x(), Court.NET_TOP + 0.6, 0)), color(team));
        actionBarAll(
                "<color:" + Text.teamColor(team) + "><b>BLOK!</b> <name>",
                Placeholder.unparsed("name", names.getOrDefault(id, "?")));
    }

    /** Players jumping at the net block a ball coming over by themselves, without a click. */
    private boolean autoBlock() {
        if (lastTouchTeam < 0 || Math.abs(ballPos.z()) > 1.8) {
            return false;
        }
        for (Player player : online()) {
            int team = teamOf.get(player.getUniqueId());
            if (cooldown.getOrDefault(player.getUniqueId(), 0) <= now && canBlock(player, team)) {
                block(player, team);
                return true;
            }
        }
        return false;
    }

    // ---- serve ------------------------------------------------------------

    private void beginServe() {
        if (practice) {
            feed();
            return;
        }
        int team = rules.serving();
        List<UUID> roster = teams.get(team);
        if (roster.isEmpty()) {
            return;
        }
        if (team != servingTeam) {
            // The serve passes to the next player whenever a team wins it back.
            rotation[team]++;
            servingTeam = team;
        }
        serverId = roster.get(Math.floorMod(rotation[team], roster.size()));
        phase = Phase.SERVE;
        pointAt = null;
        timer = SERVE_TIMEOUT;
        ballVel = Vec3.ZERO;
        ballGravity = BallPhysics.GRAVITY;
        landing = null;
        landAt = -1;
        bounce = Vec3.ZERO;
        lastTouchTeam = -1;
        lastToucher = null;
        swings.clear();
        replay.clear();
        if (serverId.equals(BOT_ID)) {
            botPos = Court.serveSpot(team);
            botServeAt = now + BotBrain.SERVE_DELAY;
        } else {
            Player player = server.getPlayer(serverId);
            if (player != null) {
                player.teleport(facingNet(Court.serveSpot(team), team));
                player.showTitle(Title.title(
                        Text.text("<yellow>Twoja zagrywka!"),
                        Text.text(
                                "<gray>LPM <white>zagrywka</white> • PPM <white>lob / mocna</white> • wyżej wzrok = dalej"),
                        Title.Times.times(Duration.ZERO, Duration.ofMillis(1500), Duration.ofMillis(300))));
            }
        }
        broadcast(
                "<gray>Zagrywa: <color:" + Text.teamColor(team) + "><name>",
                Placeholder.unparsed("name", names.getOrDefault(serverId, "?")));
        announcePointCall();
        updateBoard();
    }

    /**
     * Practice: the ball machine on the red side sends the next ball, a serve and a high set at the
     * net in turn.
     */
    private void feed() {
        feeds++;
        boolean set = feeds % 2 == 0;
        ballVel = Vec3.ZERO;
        landing = null;
        landAt = -1;
        bounce = Vec3.ZERO;
        swings.clear();
        replay.clear();
        serverId = null;
        double x = (random.nextDouble() * 2 - 1) * (Court.HALF_WIDTH - 2);
        Shots.Shot shot;
        if (set) {
            ballPos = new Vec3(x * 0.5, 2.5, Court.direction(Court.RED) * 3);
            Vec3 spot = new Vec3(x * 0.5, Court.BALL_RADIUS, Court.direction(Court.BLUE) * 2.5);
            shot = new Shots.Shot(
                    ShotKind.SET,
                    Shots.arcOverNet(ballPos, spot, 60, BallPhysics.SET_GRAVITY),
                    spot,
                    BallPhysics.SET_GRAVITY);
        } else {
            ballPos = new Vec3(0, 2.6, Court.direction(Court.RED) * (Court.HALF_LENGTH - 1));
            double depth = 4 + random.nextDouble() * (Court.HALF_LENGTH - 7);
            shot = Shots.serve(ballPos, new Vec3(x, Court.BALL_RADIUS, Court.direction(Court.BLUE) * depth), false);
        }
        phase = Phase.RALLY;
        rules.fed(Court.RED);
        if (set) {
            // The machine sets like a teammate: the player's attack is the team's second touch.
            rules.touched(BOT_ID, Court.BLUE, ShotKind.SET);
            applyShot(BOT_ID, Court.BLUE, shot);
        } else {
            applyShot(BOT_ID, Court.RED, shot);
        }
        actionBarAll(
                set
                        ? "<aqua><b>Wystawa pod siatkę</b> <gray>• skocz i zaatakuj (LPM)"
                        : "<white><b>Zagrywka</b> <gray>• przyjmij ją (PPM wystawa, LPM odbicie)");
        updateBar();
    }

    /** Practice: the ball landed. Over the net and in = a good one; the next ball comes soon. */
    private void practiceLanded(Vec3 at) {
        phase = Phase.POINT;
        replayNext = false;
        timer = PRACTICE_PAUSE;
        ballVel = Vec3.ZERO;
        bounce = Vec3.ZERO;
        landing = null;
        landAt = -1;
        swings.clear();
        boolean good =
                lastTouchTeam == Court.BLUE && Court.sideOf(at.z()) == Court.RED && Court.inBounds(at.x(), at.z());
        if (good) {
            practiceGood++;
        }
        for (Player player : online()) {
            player.playSound(good ? WIN_POINT : LOSE_POINT);
            player.sendActionBar(Text.text(
                    good
                            ? "<green><b>Dobrze!</b> <gray>piłka w boisku po drugiej stronie • udane: <white>"
                                    + practiceGood
                            : "<yellow>Piłka spadła <gray>• następna za chwilę"));
        }
        updateBoard();
    }

    private void serve(ShotKind kind, Vec3 target) {
        Shots.Shot shot = Shots.serve(ballPos, target, kind == ShotKind.FAST_SERVE);
        rules.served(serverId, kind);
        phase = Phase.RALLY;
        applyShot(serverId, servingTeam, shot);
    }

    private void holdBall() {
        if (serverId == null) {
            return;
        }
        if (serverId.equals(BOT_ID)) {
            double bob = Math.sin(now * 0.25) * 0.15;
            ballPos = botPos.plus(new Vec3(0, 2.4 + bob, -Court.direction(servingTeam) * 0.4));
            return;
        }
        Player player = server.getPlayer(serverId);
        if (player == null) {
            return;
        }
        Vec3 look = lookOf(player);
        Vec3 flat = new Vec3(look.x(), 0, look.z());
        double length = Math.max(flat.horizontalLength(), 1e-6);
        Vec3 ahead = flat.times(1 / length);
        // Low and to the right, so the ball does not hide the spot the player aims at.
        Vec3 right = new Vec3(-ahead.z(), 0, ahead.x());
        ballPos =
                localEye(player).plus(ahead.times(1.0)).plus(right.times(0.65)).plus(new Vec3(0, -0.65, 0));
    }

    // ---- playing the ball -------------------------------------------------

    private void play(UUID id, int team, Shots.Shot shot) {
        Optional<MatchRules.Point> fault = rules.touched(id, team, shot.kind());
        applyShot(id, team, shot);
        fault.ifPresent(point -> scored(point, ballPos));
    }

    private void applyShot(UUID id, int team, Shots.Shot shot) {
        teamPlay.touch(id, team, shot.kind());
        frozenUntil = now + Shots.hitStop(shot.kind());
        lastKind = shot.kind();
        ballVel = shot.velocity();
        ballGravity = shot.gravity();
        ballId++;
        lastTouchTeam = team;
        lastToucher = id;
        lastTouchTick = now;
        BallEffect glove = gloves.get(id);
        if (glove != null) {
            BallEffectLook.touch(online(), glove, arenas.at(court, ballPos));
        }
        trail = id.equals(BOT_ID)
                ? null
                : game.shop().worn(id, BallEffect.Kind.TRAIL).orElse(null);
        predictLanding();
        int kmh = BallPhysics.kmh(ballVel);
        lastShotKmh = kmh;
        stats.get(id).hit(shot.kind(), kmh);
        if (ball != null) {
            ball.setGlowColorOverride(
                    Color.fromRGB(Integer.parseInt(Text.teamColor(team).substring(1), 16)));
        }
        HitFeedback.shot(online(), shot.kind(), arenas.at(court, ballPos));
        if (shot.kind() == ShotKind.SPIKE
                || shot.kind() == ShotKind.QUICK
                || shot.kind().isServe()) {
            actionBarAll(
                    "<color:" + Text.teamColor(team) + "><name></color> <gray>"
                            + shot.kind().displayName() + " <white>" + kmh + " km/h",
                    Placeholder.unparsed("name", names.getOrDefault(id, "?")));
        }
    }

    // ---- the tick ---------------------------------------------------------

    void tick() {
        now++;
        if (practice && now - lastActivity > PRACTICE_IDLE_TICKS) {
            endPractice("<gray>Trening zakończony: przez 3 minuty nie było odbicia. Wracasz do lobby.");
        }
        trackHeights();
        standUp();
        finales.removeIf(finale -> !finale.tick());
        if (!shows.isEmpty() && (phase == Phase.COUNTDOWN || phase == Phase.ENDED)) {
            int elapsed = (phase == Phase.COUNTDOWN ? COUNTDOWN_TICKS : END_PAUSE) - timer;
            List<Player> viewers = online();
            for (Player performer : viewers) {
                CourtShow show = shows.get(performer.getUniqueId());
                if (show != null) show.frame(performer.getLocation(), viewers, elapsed);
            }
        }
        if (!exits.isEmpty() && phase == Phase.ENDED && timer <= CourtShow.Stage.EXIT.duration) {
            List<Player> viewers = online();
            int elapsed = CourtShow.Stage.EXIT.duration - timer;
            for (Player performer : viewers) {
                CourtShow exit = exits.get(performer.getUniqueId());
                if (exit != null) exit.frame(performer.getLocation(), viewers, elapsed);
            }
        }
        Phase before = phase;
        switch (phase) {
            case COUNTDOWN -> countdown();
            case SERVE -> serveTick();
            case RALLY -> rallyTick();
            case POINT -> {
                bounceTick();
                if (--timer <= 0) {
                    if (replayNext) {
                        startReplay();
                    } else {
                        afterPoint();
                    }
                }
            }
            case REPLAY -> replayTick();
            case ENDED -> {
                if (--timer <= 0) {
                    game.closeMatch(this);
                    return;
                }
            }
        }
        if (before == Phase.SERVE || before == Phase.RALLY) {
            recordFrame();
        }
        if (phase != Phase.ENDED && phase != Phase.REPLAY) {
            if (now % 2 == 0) {
                drawGloves();
            }
            drawSlides();
            if (phase == Phase.POINT && pointAt != null && now % 2 == 0) {
                HitFeedback.pointMark(online(), arenas.at(court, pointAt), color(pointWinner), now - pointSince);
            }
            moveBot();
            keepOnCourt();
            refreshDoubleJumps();
        }
        drawBall();
    }

    boolean over() {
        return phase == Phase.ENDED && timer <= 0;
    }

    /** Ticks since the last click or dive of a player in this match. */
    int idleTicks() {
        return now - lastActivity;
    }

    /** Ends a practice session at once: the player goes back to the lobby and reads {@code why}. */
    void endPractice(String why) {
        if (!practice || phase == Phase.ENDED) {
            return;
        }
        broadcast(why);
        endReplay();
        replayNext = false;
        phase = Phase.ENDED;
        timer = 1;
        ballVel = Vec3.ZERO;
        landing = null;
    }

    private void countdown() {
        timer--;
        if (timer % 20 == 0 && timer > 0) {
            int seconds = timer / 20;
            for (Player player : online()) {
                player.showTitle(Title.title(
                        Text.text("<gold><b>" + seconds),
                        Text.text("<gray>Przygotuj się!"),
                        Title.Times.times(Duration.ZERO, Duration.ofMillis(900), Duration.ZERO)));
                player.playSound(COUNT);
            }
        }
        if (timer <= 0) {
            for (Player player : online()) {
                player.playSound(WHISTLE);
            }
            beginServe();
        }
    }

    private void serveTick() {
        holdBall();
        if (serverId != null && serverId.equals(BOT_ID)) {
            if (now >= botServeAt && bot != null) {
                botSwingUntil = now + 5;
                serve(ShotKind.SERVE, bot.serveTarget());
            }
            return;
        }
        if (--timer <= 0) {
            // Nobody served in time: the ball goes over by itself.
            Vec3 middle = new Vec3(0, Court.BALL_RADIUS, -Court.direction(servingTeam) * 4);
            serve(ShotKind.SERVE, middle);
            return;
        }
        Player player = server.getPlayer(serverId);
        if (player == null) {
            return;
        }
        keepBehindTheLine(player);
        if (timer % 20 == 0) {
            player.sendActionBar(Text.text("<yellow>Twoja zagrywka! <gray>LPM zagraj • PPM "
                    + (aggressiveServe.contains(player.getUniqueId()) ? "<red>mocna" : "<aqua>lob")
                    + " <gray>• zostało <white>" + timer / 20 + " s"));
        }
        if (now % 2 == 0) {
            drawServePath(player);
        }
    }

    /** Like in real volleyball the serve comes from behind the end line, not from the net. */
    private void keepBehindTheLine(Player player) {
        Vec3 feet = localFeet(player);
        double own = Court.direction(servingTeam);
        if (feet.z() * own >= Court.HALF_LENGTH + 0.4) {
            return;
        }
        Location at = player.getLocation();
        at.setZ(arenas.at(court, new Vec3(feet.x(), feet.y(), own * (Court.HALF_LENGTH + 0.6)))
                .getZ());
        player.teleport(at);
    }

    private Vec3 serveAim(Player player) {
        return Shots.aimServe(localEye(player), lookOf(player), servingTeam);
    }

    /** Only for the server: a dashed line where the chosen serve would fly, and a ring where it lands. */
    private void drawServePath(Player player) {
        boolean fast = aggressiveServe.contains(player.getUniqueId());
        Shots.Shot shot = Shots.serve(ballPos, serveAim(player), fast);
        drawPath(player, ballPos, shot, fast ? Color.fromRGB(0xff6b6b) : Color.WHITE);
    }

    /** A dashed line along the flight of {@code shot} and a ring where it lands, for one player. */
    private void drawPath(Player player, Vec3 from, Shots.Shot shot, Color color) {
        Particle.DustOptions dash = new Particle.DustOptions(color, 0.7f);
        Vec3 p = from;
        Vec3 v = shot.velocity();
        for (int i = 0; i < 160; i++) {
            BallPhysics.Step step = BallPhysics.step(p, v, shot.gravity());
            p = step.position();
            v = step.velocity();
            // Two points drawn, two skipped: a dashed line.
            if (i % 4 < 2 && i > 2) {
                player.spawnParticle(Particle.DUST, arenas.at(court, p), 1, 0, 0, 0, 0, dash);
            }
            if (step.event() == BallPhysics.Event.LANDED) {
                break;
            }
        }
        Particle.DustOptions ring = new Particle.DustOptions(Color.fromRGB(0xffe14d), 1.2f);
        for (int i = 0; i < 12; i++) {
            double angle = Math.PI * 2 * i / 12;
            player.spawnParticle(
                    Particle.DUST,
                    arenas.at(court, new Vec3(p.x() + Math.cos(angle) * 1.0, 0.08, p.z() + Math.sin(angle) * 1.0)),
                    1,
                    0,
                    0,
                    0,
                    0,
                    ring);
        }
    }

    /** Where and when the ball lands now; a hit stop delays the landing. */
    private void predictLanding() {
        landing = BallPhysics.landing(ballPos, ballVel, ballGravity).orElse(null);
        int ticks = BallPhysics.ticksToLand(ballPos, ballVel, ballGravity);
        landAt = ticks < 0 ? -1 : now + ticks + Math.max(0, frozenUntil - now);
    }

    private void flash(Vec3 point) {
        Location spot = arenas.at(court, point);
        for (Player viewer : online()) viewer.spawnParticle(Particle.END_ROD, spot, 18, .3, .3, .3, .12);
    }

    private void previewSet() {
        for (Player player : online()) {
            UUID id = player.getUniqueId();
            int team = teamOf.get(id);
            if (Court.sideOf(ballPos.z()) != team
                    || cooldown.getOrDefault(id, 0) > now
                    || (id.equals(lastToucher) && now - lastTouchTick < SAME_PLAYER_TICKS)
                    || !inReach(player)
                    || canBlock(player, team)) continue;
            Vec3 target = Shots.set(ballPos, setAim(player, team)).target();
            Particle.DustOptions dust = new Particle.DustOptions(Color.fromRGB(0x49ffde), 1.1f);
            for (int i = 0; i < 8; i++) {
                double angle = i * Math.PI / 4;
                Vec3 dot = new Vec3(target.x() + .42 * Math.cos(angle), .12, target.z() + .42 * Math.sin(angle));
                player.spawnParticle(Particle.DUST, arenas.at(court, dot), 1, 0, 0, 0, 0, dust);
            }
        }
    }

    private void rallyTick() {
        if (now < frozenUntil) {
            hitStopEffect();
            drawMarker();
            return;
        }
        if (now % 3 == 0) previewSet();
        // Clicks a moment early, then dives.
        for (Map.Entry<UUID, Swing> entry : new ArrayList<>(swings.entrySet())) {
            Swing swing = entry.getValue();
            Player player = server.getPlayer(entry.getKey());
            if (swing.expires() < now || player == null) {
                swings.remove(entry.getKey());
                if (player != null) {
                    missTip(player);
                }
            } else if (tryHit(player, swing.left(), false)) {
                if (phase != Phase.RALLY) {
                    return;
                }
            }
        }
        for (Map.Entry<UUID, Integer> entry : new ArrayList<>(diveUntil.entrySet())) {
            Player player = server.getPlayer(entry.getKey());
            if (entry.getValue() < now || player == null) {
                diveUntil.remove(entry.getKey());
            } else if (ballPos.y() < 2.8 && tryHit(player, false, true)) {
                diveUntil.remove(entry.getKey());
                if (phase != Phase.RALLY) {
                    return;
                }
            }
        }
        if (bot != null && botBody != null) {
            int own = rules.touchTeam() == bot.team() ? rules.touches() : 0;
            BotBrain.Decision decision = bot.think(botPos, ballPos, landing, ballId, own);
            botPos = BotBrain.walk(botPos, decision.moveTo());
            if (decision.shot() != null && cooldown.getOrDefault(BOT_ID, 0) <= now) {
                cooldown.put(BOT_ID, now + HIT_COOLDOWN);
                botSwingUntil = now + 5;
                play(BOT_ID, bot.team(), decision.shot());
                if (phase != Phase.RALLY) {
                    return;
                }
            }
        }

        if (now < frozenUntil) {
            return; // the bot just hit: the ball stands still for a moment
        }
        autoBlock();
        if (now < frozenUntil) {
            return;
        }
        int sideBefore = Court.sideOf(ballPos.z());
        Vec3 incoming = ballVel;
        BallPhysics.Step step = BallPhysics.step(ballPos, ballVel, ballGravity);
        ballPos = step.position();
        ballVel = step.velocity();
        switch (step.event()) {
            case LANDED -> {
                scored(rules.landed(ballPos.x(), ballPos.z()), ballPos);
                bounce = new Vec3(incoming.x() * 0.5, Math.abs(incoming.y()) * 0.45, incoming.z() * 0.5);
                return;
            }
            case NET -> {
                Location at = arenas.at(court, ballPos);
                for (Player player : online()) {
                    player.playSound(NET_SOUND, at.getX(), at.getY(), at.getZ());
                }
                predictLanding();
            }
            case WALL -> {
                Location at = arenas.at(court, ballPos);
                for (Player player : online()) {
                    player.playSound(WALL_SOUND, at.getX(), at.getY(), at.getZ());
                }
                predictLanding();
                int sideNow = Court.sideOf(ballPos.z());
                if (sideNow != sideBefore) {
                    rules.crossed(sideNow);
                    cheer();
                }
            }
            case NONE -> {
                int sideNow = Court.sideOf(ballPos.z());
                if (sideNow != sideBefore) {
                    rules.crossed(sideNow);
                    cheer();
                }
            }
        }
        rules.tick(Court.sideOf(ballPos.z())).ifPresent(point -> scored(point, ballPos));
        if (phase == Phase.RALLY) {
            drawMarker();
            drawReach();
            warnClock();
            if (now % 5 == 0) {
                updateBar();
            }
        }
    }

    /**
     * The last three seconds the ball may stay on one side: the team that has it hears a tick
     * that climbs higher and reads how long is left, so a „Koniec czasu!” point is no surprise.
     */
    private void warnClock() {
        int second = rules.clockWarning();
        if (second == 0) {
            return;
        }
        int side = Court.sideOf(ballPos.z());
        Sound tick = Sound.sound(Key.key("block.note_block.hat"), Sound.Source.MASTER, 1f, 1f + (3 - second) * 0.3f);
        Component text = Text.text(
                "<gold>Czas na stronie: <red><b>" + second + " s</b></red> <gray>• przebij piłkę na drugą stronę");
        for (Player player : online()) {
            if (teamOf.get(player.getUniqueId()) == side) {
                player.playSound(tick);
                player.sendActionBar(text);
            }
        }
        updateBar();
    }

    private void scored(MatchRules.Point point, Vec3 at) {
        if (practice) {
            practiceLanded(at);
            return;
        }
        phase = Phase.POINT;
        bounce = Vec3.ZERO;
        landAt = -1;
        pointAt = at.y() <= Court.BALL_RADIUS + 0.01 ? new Vec3(at.x(), 0, at.z()) : null;
        pointWinner = point.winner();
        pointSince = now;
        // The tick of the point is not recorded yet: it counts as one more frame.
        replayNext = Replay.worthShowing(
                point.lastShot(),
                point.ace(),
                rules.rally(),
                replay.size() + 1,
                point.setWon() && point.scorer() != null,
                pointsSinceReplay);
        pointsSinceReplay = replayNext ? 0 : pointsSinceReplay + 1;
        timer = replayNext ? PAUSE_BEFORE_REPLAY : POINT_PAUSE;
        ballVel = Vec3.ZERO;
        landing = null;
        swings.clear();
        String detail = "";
        if (point.scorer() != null) {
            PlayerStats scorer = stats.get(point.scorer());
            if (scorer != null) {
                scorer.scored(point.ace());
            }
            TeamPlay.Credit credit = teamPlay.credit(point.scorer(), point.winner());
            if (credit.assistant() != null) {
                stats.get(credit.assistant()).assist();
                broadcast(
                        "<aqua>Asysta • <white><setter>",
                        Placeholder.unparsed("setter", names.getOrDefault(credit.assistant(), "?")));
                if (!credit.combo().isEmpty()) {
                    for (UUID member : credit.combo()) stats.get(member).combo();
                    broadcast("<gold>✦ COMBO <white>Przyjęcie → wystawa → smecz!");
                    flash(at);
                }
            }
            String how = point.ace()
                    ? "As serwisowy"
                    : point.lastShot() == ShotKind.SPIKE
                            ? "Smecz"
                            : point.lastShot() == ShotKind.QUICK
                                    ? "Szybki atak"
                                    : point.lastShot() == ShotKind.BLOCK ? "Blok" : "Punkt";
            detail = " <gray>• " + how + ": <white><name>";
            replayCaption =
                    point.ace() || point.lastShot() == ShotKind.BLOCK ? how : how + " • " + lastShotKmh + " km/h";
            replayScorer = names.getOrDefault(point.scorer(), "?");
        } else {
            replayCaption = "Punkt";
            replayScorer = "";
        }
        boolean setOver = point.setWon() && !rules.finished();
        Component title = setOver
                ? Text.text("<gold><b>Set dla " + Text.teamNameOf(point.winner()) + "!</b>")
                : Text.text("<b>Punkt dla " + Text.teamNameOf(point.winner()) + "!</b>");
        Component subtitle = Text.text(
                "<yellow>" + point.reason().text() + detail,
                Placeholder.unparsed("name", point.scorer() == null ? "" : names.getOrDefault(point.scorer(), "?")));
        if (point.setWon()) {
            int[] last = rules.setScores().getLast();
            broadcast("<gold><b>Koniec seta " + rules.setScores().size() + "!</b> <white>" + last[Court.BLUE] + " : "
                    + last[Court.RED] + " <gray>• sety <white>" + rules.sets(Court.BLUE) + " : "
                    + rules.sets(Court.RED));
            if (setOver) {
                subtitle = Text.text("<white>Sety " + rules.sets(Court.BLUE) + " : " + rules.sets(Court.RED)
                        + (rules.decidingSet() ? " <gold>• decydujący set do " + MatchRules.LAST_SET_POINTS : ""));
            }
        }
        Location where = arenas.at(court, at);
        startFinale(point, at, where);
        celebrate(point);
        for (Player player : online()) {
            player.showTitle(Title.title(
                    title,
                    subtitle,
                    Title.Times.times(Duration.ofMillis(100), Duration.ofMillis(1600), Duration.ofMillis(400))));
            player.playSound(teamOf.get(player.getUniqueId()) == point.winner() ? WIN_POINT : LOSE_POINT);
            player.spawnParticle(Particle.FIREWORK, where, 30, 0.3, 0.3, 0.3, 0.15);
        }
        updateBoard();
    }

    /**
     * The point effect of the scorer, if they bought one, when the ball hit the floor of the other
     * team: an explosion, a lightning strike, fireworks or confetti right where it landed.
     */
    private void startFinale(MatchRules.Point point, Vec3 at, Location where) {
        UUID scorer = point.scorer();
        boolean onTheFloor = at.y() <= Court.BALL_RADIUS + 0.01;
        if (scorer == null || scorer.equals(BOT_ID) || !onTheFloor) {
            return;
        }
        if (teamOf.getOrDefault(scorer, -1) != point.winner()) {
            return;
        }
        game.shop()
                .worn(scorer, BallEffect.Kind.SPIKE)
                .ifPresent(effect -> finales.add(new PointFinale(effect, where, this::online)));
    }

    /** The team that won the point jumps for joy, the scorer in a burst of notes. */
    private void celebrate(MatchRules.Point point) {
        List<Player> viewers = online();
        for (UUID id : teams.get(point.winner())) {
            Player player = server.getPlayer(id);
            if (player == null || player.getGameMode() == GameMode.SPECTATOR) {
                continue;
            }
            if (localFeet(player).y() < 0.1 && !lyingUntil.containsKey(id)) {
                player.setVelocity(new Vector(0, 0.42, 0));
            }
            Location at = player.getLocation().add(0, 1.2, 0);
            for (Player viewer : viewers) {
                viewer.spawnParticle(Particle.HAPPY_VILLAGER, at, 10, 0.4, 0.6, 0.4, 0);
                if (id.equals(point.scorer())) {
                    viewer.spawnParticle(Particle.NOTE, at.clone().add(0, 1, 0), 6, 0.5, 0.3, 0.5, 1);
                }
            }
        }
    }

    /** After a point the ball bounces a few times and rolls out, like a real ball. */
    private void bounceTick() {
        if (bounce.length() < 0.02 && ballPos.y() <= Court.BALL_RADIUS + 0.01) {
            return;
        }
        Vec3 v = new Vec3(bounce.x(), bounce.y() - BallPhysics.GRAVITY, bounce.z());
        Vec3 p = ballPos.plus(v);
        if (p.y() <= Court.BALL_RADIUS) {
            p = new Vec3(p.x(), Court.BALL_RADIUS, p.z());
            v = new Vec3(v.x() * 0.7, -v.y() * 0.45, v.z() * 0.7);
            if (v.y() < 0.05) {
                v = new Vec3(v.x() * 0.8, 0, v.z() * 0.8);
            }
        }
        if (ballPos.z() != 0 && Math.signum(p.z()) != Math.signum(ballPos.z())) {
            // Never rolls under the net.
            p = new Vec3(p.x(), p.y(), ballPos.z());
            v = new Vec3(v.x(), v.y(), 0);
        }
        ballPos = new Vec3(
                Math.clamp(p.x(), -BallPhysics.WALL_X, BallPhysics.WALL_X),
                p.y(),
                Math.clamp(p.z(), -BallPhysics.WALL_Z, BallPhysics.WALL_Z));
        bounce = v;
    }

    /** A sound that climbs higher with every crossing of a long rally, and a counter. */
    private void cheer() {
        int crossings = rules.rally();
        if (crossings < RallyPace.CHEER_FROM) {
            return;
        }
        Sound sound = Sound.sound(
                Key.key("block.note_block.pling"), Sound.Source.MASTER, 0.8f, RallyPace.cheerPitch(crossings));
        String line = crossings >= 10
                ? "<gold><b>Wymiana x" + crossings + "</b> • Niesamowita wymiana!"
                : crossings >= 6
                        ? "<yellow><b>Wymiana x" + crossings + "</b> <gray>• piłka przyspiesza!"
                        : "<white><b>Wymiana x" + crossings + "</b>";
        Component text = Text.text(line);
        for (Player player : online()) {
            player.playSound(sound);
            player.sendActionBar(text);
        }
    }

    /** A small green ring under the feet of every player who can play the ball right now. */
    private void drawReach() {
        if (now % 2 != 0) {
            return;
        }
        Particle.DustOptions dust = new Particle.DustOptions(Color.fromRGB(0x5cff7a), 0.8f);
        for (Player player : online()) {
            UUID id = player.getUniqueId();
            int team = teamOf.get(id);
            if (Court.sideOf(ballPos.z()) != team && Math.abs(ballPos.z()) > 1.5) {
                continue;
            }
            if (id.equals(lastToucher) && now - lastTouchTick < SAME_PLAYER_TICKS) {
                continue;
            }
            if (player.getGameMode() == GameMode.SPECTATOR || !inReach(player)) {
                continue;
            }
            // Around the ball too: in first person the feet are out of sight.
            player.spawnParticle(Particle.HAPPY_VILLAGER, arenas.at(court, ballPos), 3, 0.45, 0.45, 0.45, 0);
            Vec3 feet = localFeet(player);
            for (int i = 0; i < 10; i++) {
                double angle = Math.PI * 2 * i / 10 + now * 0.1;
                Vec3 point =
                        new Vec3(feet.x() + Math.cos(angle) * 0.7, feet.y() + 0.1, feet.z() + Math.sin(angle) * 0.7);
                player.spawnParticle(Particle.DUST, arenas.at(court, point), 1, 0, 0, 0, 0, dust);
            }
        }
    }

    private void afterPoint() {
        if (practice) {
            beginServe();
        } else if (rules.finished()) {
            finish(rules.winner());
        } else {
            beginServe();
        }
    }

    private void finish(int winner) {
        endReplay();
        replayNext = false;
        phase = Phase.ENDED;
        shows.clear();
        timer = END_PAUSE;
        ballVel = Vec3.ZERO;
        landing = null;
        int total = rules.totalPoints();
        Optional<UUID> mvp = PlayerStats.mvp(stats);
        for (Player player : online()) {
            boolean won = teamOf.get(player.getUniqueId()) == winner;
            player.showTitle(Title.title(
                    Text.text(won ? "<gold><b>ZWYCIĘSTWO!" : "<red><b>Przegrana"),
                    Text.text("<b>" + Text.teamName(winner) + " <white>wygrywają " + rules.sets(winner) + " : "
                            + rules.sets(Court.opponent(winner)) + " w setach"),
                    Title.Times.times(Duration.ofMillis(200), Duration.ofMillis(3500), Duration.ofMillis(800))));
            if (won) {
                game.shop()
                        .show(player, CourtShow.Stage.VICTORY)
                        .ifPresent(show -> shows.put(player.getUniqueId(), show));
            }
            player.playSound(won ? VICTORY : LOSE_POINT);
        }
        StringBuilder sets = new StringBuilder();
        for (int[] set : rules.setScores()) {
            sets.append(sets.isEmpty() ? "" : ", ")
                    .append(set[Court.BLUE])
                    .append(":")
                    .append(set[Court.RED]);
        }
        broadcast("<dark_gray>━━━━━━━━━━━━━━━━━━━━━━━━");
        broadcast("<b>" + Text.teamName(Court.BLUE) + " " + rules.sets(Court.BLUE) + " <white>:</white> "
                + rules.sets(Court.RED) + " " + Text.teamName(Court.RED) + " <gray>(" + sets + ")");
        mvp.ifPresent(id -> broadcast(
                "<gold>★ MVP <white><name></white> <gray>• " + stats.get(id).points() + " pkt, "
                        + stats.get(id).spikes() + " smeczy, " + stats.get(id).assists() + " asyst",
                Placeholder.unparsed("name", names.getOrDefault(id, "?"))));
        // Everybody gets only their own numbers: one line instead of a wall of text.
        for (Player player : online()) {
            PlayerStats s = stats.get(player.getUniqueId());
            if (s != null) {
                player.sendMessage(Text.text("<gray>Ty: <white>" + s.points() + "</white> pkt • <white>" + s.spikes()
                        + "</white> smeczy (" + s.perfects() + " PERFECT) • <white>" + s.blocks()
                        + "</white> bloków • <white>" + s.assists() + "</white> asyst • <white>" + s.aces()
                        + "</white> asów • najszybciej <white>" + s.bestKmh() + " km/h"));
            }
        }
        game.reward(this, winner, total, walkover);
        updateBoard();
        showSummary(winner, sets.toString(), mvp);
    }

    /**
     * The end screen over the net: the winners, the score, the MVP and the numbers of the match,
     * readable from the whole court while the victory shows play.
     */
    private void showSummary(int winner, String sets, Optional<UUID> mvp) {
        if (scoreboard == null || !scoreboard.isValid() || practice) {
            return;
        }
        int spikes = 0;
        int blocks = 0;
        int assists = 0;
        int fastest = 0;
        UUID fastestBy = null;
        for (Map.Entry<UUID, PlayerStats> entry : stats.entrySet()) {
            PlayerStats s = entry.getValue();
            spikes += s.spikes();
            blocks += s.blocks();
            assists += s.assists();
            if (s.bestKmh() > fastest) {
                fastest = s.bestKmh();
                fastestBy = entry.getKey();
            }
        }
        String line = "<color:" + Text.teamColor(winner) + "><b>ZWYCIĘSTWO • "
                + (winner == Court.BLUE ? "NIEBIESCY" : "CZERWONI")
                + "</b></color>\n<white><b>" + rules.sets(Court.BLUE) + " : " + rules.sets(Court.RED)
                + "</b> <gray>(" + sets + ")";
        if (mvp.isPresent()) {
            line += "\n<gold>★ MVP <white><mvp></white> <gray>• "
                    + stats.get(mvp.get()).points() + " pkt";
        }
        line += "\n<gray>Smecze <white>" + spikes + "</white> • bloki <white>" + blocks + "</white> • asysty <white>"
                + assists + "</white>";
        if (fastestBy != null) {
            line += "\n<gray>Najszybsza piłka <aqua>" + fastest + " km/h</aqua> <white><fast>";
        }
        scoreboard.setTransformation(
                new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(1.6f), new Quaternionf()));
        scoreboard.text(Text.text(
                line,
                Placeholder.unparsed(
                        "mvp", mvp.map(id -> names.getOrDefault(id, "?")).orElse("")),
                Placeholder.unparsed("fast", fastestBy == null ? "" : names.getOrDefault(fastestBy, "?"))));
    }

    /** Player ids by team, for the rewards. */
    int teamOf(UUID player) {
        return teamOf.getOrDefault(player, -1);
    }

    /** Players who started the match and their teams, including those who left. */
    Map<UUID, Integer> lineup() {
        return lineup;
    }

    String nameOf(UUID player) {
        return names.getOrDefault(player, "?");
    }

    int startedWith() {
        return startedWith;
    }

    PlayerStats stats(UUID player) {
        return stats.get(player);
    }

    // ---- replay of the point ----------------------------------------------

    /** Every tick of play: where the ball and everybody are, for a replay of the point. */
    private void recordFrame() {
        Map<UUID, Replay.Pose> people = new HashMap<>();
        for (Player player : online()) {
            UUID id = player.getUniqueId();
            Location at = player.getLocation();
            boolean armsUp = id.equals(lastToucher) && now - lastTouchTick < 5;
            people.put(id, new Replay.Pose(localFeet(player), at.getYaw(), at.getPitch(), armsUp));
        }
        if (botPos != null) {
            float yaw = (float) Math.toDegrees(Math.atan2(-(ballPos.x() - botPos.x()), ballPos.z() - botPos.z()));
            people.put(BOT_ID, new Replay.Pose(botPos, yaw, 0f, botSwingUntil > now));
        }
        replay.record(new Replay.Frame(ballPos, people));
    }

    /**
     * The last seconds of the rally once more, slowly: everybody looks through a camera beside the
     * court while figures in the team colours play the point again.
     */
    private void startReplay() {
        replayNext = false;
        replayFrames = replay.frames();
        replay.clear();
        if (replayFrames.isEmpty() || ball == null) {
            afterPoint();
            return;
        }
        phase = Phase.REPLAY;
        replayTick = 0;
        replayLength = Replay.duration(replayFrames.size());
        World world = ball.getWorld();
        Replay.Frame first = replayFrames.getFirst();
        for (Replay.Frame frame : replayFrames) {
            for (Map.Entry<UUID, Replay.Pose> entry : frame.people().entrySet()) {
                if (!entry.getKey().equals(BOT_ID) && !ghosts.containsKey(entry.getKey())) {
                    ghosts.put(entry.getKey(), spawnGhost(world, entry.getKey(), entry.getValue()));
                }
            }
        }
        Location view = cameraView(first.ball());
        camera = world.spawn(view, ItemDisplay.class, display -> {
            display.setPersistent(false);
            display.setTeleportDuration(2);
        });
        for (Player player : online()) {
            replayBack.put(player.getUniqueId(), player.getLocation());
            player.setGameMode(GameMode.SPECTATOR);
            player.teleport(view);
        }
        showReplay(first);
    }

    private void replayTick() {
        replayTick++;
        Replay.Frame frame = Replay.at(replayFrames, Replay.timeAt(replayTick, replayFrames.size()));
        showReplay(frame);
        if (replayTick == CAMERA_ATTACH) {
            for (Player player : online()) {
                if (replayBack.containsKey(player.getUniqueId()) && camera != null && camera.isValid()) {
                    player.setSpectatorTarget(camera);
                    watching.add(player.getUniqueId());
                }
            }
        } else if (replayTick > CAMERA_ATTACH) {
            // Shift in spectator mode leaves the camera: that player skips the replay.
            for (Player player : online()) {
                if (watching.contains(player.getUniqueId()) && player.getSpectatorTarget() == null) {
                    leaveReplay(player);
                }
            }
        }
        if (replayTick % 20 == 1) {
            // Who and how: a replay worth recording says what it shows.
            actionBarAll(
                    "<gold><b>▶ POWTÓRKA</b> <white>" + replayCaption + "</white> <aqua><scorer></aqua>"
                            + " <gray>• Shift <white>pomiń",
                    Placeholder.unparsed("scorer", replayScorer));
        }
        boolean nobodyWatches = replayTick > CAMERA_ATTACH && watching.isEmpty();
        if (replayTick >= replayLength || nobodyWatches) {
            endReplay();
            afterPoint();
        }
    }

    private void showReplay(Replay.Frame frame) {
        ballPos = frame.ball();
        for (Map.Entry<UUID, ArmorStand> entry : ghosts.entrySet()) {
            Replay.Pose pose = frame.people().get(entry.getKey());
            if (pose != null) {
                pose(entry.getValue(), pose);
            }
        }
        Replay.Pose botPose = frame.people().get(BOT_ID);
        if (botBody != null && botPose != null) {
            pose(botBody, botPose);
        }
        if (camera != null && camera.isValid()) {
            camera.teleport(cameraView(frame.ball()));
        }
    }

    private void pose(ArmorStand stand, Replay.Pose pose) {
        Location at = arenas.at(court, pose.feet());
        at.setYaw(pose.yaw());
        stand.teleport(at);
        stand.setHeadPose(new EulerAngle(Math.toRadians(pose.pitch()), 0, 0));
        EulerAngle up = new EulerAngle(Math.toRadians(-150), 0, 0);
        stand.setRightArmPose(pose.armsUp() ? up : new EulerAngle(Math.toRadians(-20), 0, Math.toRadians(10)));
        stand.setLeftArmPose(pose.armsUp() ? up : new EulerAngle(Math.toRadians(-20), 0, Math.toRadians(-10)));
    }

    private Location cameraView(Vec3 ballAt) {
        Location view = arenas.at(court, Replay.cameraFor(ballAt));
        Location target = arenas.at(court, ballAt);
        view.setDirection(target.toVector().subtract(view.toVector()));
        return view;
    }

    /** A figure standing for a player in the replay: their head and the team colours. */
    private ArmorStand spawnGhost(World world, UUID id, Replay.Pose pose) {
        int team = teamOf.getOrDefault(id, Court.sideOf(pose.feet().z()));
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        Player player = server.getPlayer(id);
        if (player != null) {
            head.editMeta(SkullMeta.class, meta -> meta.setPlayerProfile(player.getPlayerProfile()));
        }
        return world.spawn(arenas.at(court, pose.feet()), ArmorStand.class, stand -> {
            stand.setArms(true);
            stand.setBasePlate(false);
            stand.setGravity(false);
            stand.setInvulnerable(true);
            stand.setPersistent(false);
            stand.customName(Text.text(
                    "<color:" + Text.teamColor(team) + "><name>",
                    Placeholder.unparsed("name", names.getOrDefault(id, "?"))));
            stand.setCustomNameVisible(true);
            EntityEquipment equipment = stand.getEquipment();
            if (equipment != null) {
                equipment.setHelmet(head);
                equipment.setChestplate(shirts.getOrDefault(id, dyed(Material.LEATHER_CHESTPLATE, team)));
                equipment.setLeggings(dyed(Material.LEATHER_LEGGINGS, team));
                equipment.setBoots(dyed(Material.LEATHER_BOOTS, team));
            }
        });
    }

    /** Back from the replay camera to where the player stood. */
    private void leaveReplay(Player player) {
        UUID id = player.getUniqueId();
        watching.remove(id);
        Location back = replayBack.remove(id);
        if (player.getGameMode() == GameMode.SPECTATOR) {
            player.setSpectatorTarget(null);
            player.setGameMode(GameMode.ADVENTURE);
        }
        if (back != null) {
            player.teleport(back);
        }
    }

    private void endReplay() {
        for (UUID id : List.copyOf(replayBack.keySet())) {
            Player player = server.getPlayer(id);
            if (player != null) {
                leaveReplay(player);
            }
        }
        replayBack.clear();
        watching.clear();
        for (ArmorStand ghost : ghosts.values()) {
            ghost.remove();
        }
        ghosts.clear();
        if (camera != null) {
            camera.remove();
            camera = null;
        }
        replayFrames = List.of();
    }

    // ---- bot, ball and board --------------------------------------------

    private void moveBot() {
        if (botBody == null || botPos == null) {
            return;
        }
        if (phase != Phase.RALLY && phase != Phase.SERVE && bot != null) {
            botPos = BotBrain.walk(botPos, bot.home());
        }
        Location at = arenas.at(court, botPos);
        double dx = ballPos.x() - botPos.x();
        double dz = ballPos.z() - botPos.z();
        at.setYaw((float) Math.toDegrees(Math.atan2(-dx, dz)));
        botBody.teleport(at);
        botBody.setRightArmPose(
                botSwingUntil > now
                        ? new EulerAngle(Math.toRadians(-150), 0, 0)
                        : new EulerAngle(Math.toRadians(-20), 0, Math.toRadians(10)));
        botBody.setLeftArmPose(
                botSwingUntil > now
                        ? new EulerAngle(Math.toRadians(-150), 0, 0)
                        : new EulerAngle(Math.toRadians(-20), 0, Math.toRadians(-10)));
    }

    /** Players who fall or squeeze out of the court come back. */
    private void keepOnCourt() {
        keepOutOfTheNet();
        if (now % 10 != 0) {
            return;
        }
        for (Player player : online()) {
            Vec3 feet = localFeet(player);
            if (feet.y() < -3
                    || Math.abs(feet.x()) > CourtPlan.WALL_X + 2
                    || Math.abs(feet.z()) > CourtPlan.WALL_Z + 2) {
                int team = teamOf.get(player.getUniqueId());
                player.teleport(facingNet(Court.startSpot(team, 0, 1), team));
            }
        }
    }

    /**
     * The net is a thin glass pane, but the invisible wall above it fills the whole block: a player
     * squeezed next to the pane stood under that wall and could not jump. Such a player is moved a
     * step back, out of the net's block.
     */
    private void keepOutOfTheNet() {
        for (Player player : online()) {
            Vec3 feet = localFeet(player);
            if (Math.abs(feet.z()) >= NET_CLEARANCE || feet.y() > Court.NET_TOP) {
                continue;
            }
            double side = feet.z() != 0 ? Math.signum(feet.z()) : Court.direction(teamOf.get(player.getUniqueId()));
            Location at = player.getLocation();
            at.setZ(arenas.at(court, new Vec3(feet.x(), feet.y(), side * NET_CLEARANCE))
                    .getZ());
            player.teleport(at);
        }
    }

    private void drawBall() {
        if (ball == null) {
            return;
        }
        if (phase == Phase.RALLY || (phase == Phase.POINT && bounce.length() > 0.02)) {
            spin += (float) Math.min(0.8, (phase == Phase.POINT ? bounce : ballVel).length() * 0.6);
        } else if (phase == Phase.REPLAY) {
            spin += 0.25f;
        }
        ball.teleport(arenas.at(court, ballPos));
        ball.setInterpolationDelay(0);
        ball.setTransformation(ballTransform(spin));
        if (phase == Phase.RALLY && trail != null) {
            BallEffectLook.trail(online(), trail, arenas.at(court, ballPos));
        }
        boolean fast = lastKind == ShotKind.SPIKE || lastKind == ShotKind.QUICK || lastKind == ShotKind.FAST_SERVE;
        if (phase == Phase.RALLY && fast && now >= frozenUntil && now - frozenUntil < 14 && lastTouchTeam >= 0) {
            HitFeedback.streak(online(), arenas.at(court, ballPos), color(lastTouchTeam));
        }
        if (phase == Phase.RALLY && now % 2 == 0) {
            // A small shadow right under the ball helps judging its height.
            Location shadow = arenas.at(court, new Vec3(ballPos.x(), 0.05, ballPos.z()));
            for (Player player : online()) {
                player.spawnParticle(
                        Particle.DUST,
                        shadow,
                        2,
                        0.05,
                        0,
                        0.05,
                        0,
                        new Particle.DustOptions(Color.fromRGB(0x303030), 1.0f));
            }
        }
    }

    /**
     * The ball: our volleyball model when players have the server resource pack, white wool
     * without it.
     */
    private ItemStack ballItem() {
        return ShopWindow.withModel(server, new ItemStack(Material.WHITE_WOOL), "smecz/pilka");
    }

    private static Transformation ballTransform(float angle) {
        return new Transformation(
                new Vector3f(),
                new Quaternionf().rotationXYZ(angle, angle * 0.6f, 0),
                new Vector3f(BALL_SCALE),
                new Quaternionf());
    }

    /** A ring on the floor where the ball will land, so players know where to run. */
    private void drawMarker() {
        boolean attack = lastKind == ShotKind.SPIKE || lastKind == ShotKind.QUICK || lastKind == ShotKind.FAST_SERVE;
        // Fast balls get a bigger red zone every tick, so there is time to run to it.
        if (landing == null || (!attack && now % 2 != 0)) {
            return;
        }
        boolean in = Court.inBounds(landing.x(), landing.z());
        Color color = !in ? Color.fromRGB(0x9a9a9a) : attack ? Color.fromRGB(0xff3030) : Color.fromRGB(0xff8a2b);
        Particle.DustOptions dust = new Particle.DustOptions(color, 1.3f);
        List<Location> ring = new ArrayList<>();
        // The ring shrinks while the ball comes down: the smaller it is, the sooner the ball lands.
        double radius0 = landAt < 0 ? RallyPace.MAX_RING : RallyPace.ringRadius(landAt - now);
        double[] radii = attack ? new double[] {radius0 * 0.3, radius0 * 0.6, radius0} : new double[] {radius0};
        for (double radius : radii) {
            int points = (int) Math.round(radius * 12);
            for (int i = 0; i < points; i++) {
                double angle = Math.PI * 2 * i / points + now * 0.05;
                ring.add(arenas.at(
                        court,
                        new Vec3(
                                landing.x() + Math.cos(angle) * radius, 0.08, landing.z() + Math.sin(angle) * radius)));
            }
        }
        for (Player player : online()) {
            for (Location at : ring) {
                player.spawnParticle(Particle.DUST, at, 1, 0, 0, 0, 0, dust);
            }
        }
    }

    private void updateBar() {
        if (practice) {
            bar.progress(1f);
            bar.color(BossBar.Color.GREEN);
            bar.name(Text.text("<gold><b>Trening</b> <gray>• udane <white>" + practiceGood + " <gray>• odbicia <white>"
                    + (rules.touchTeam() == Court.BLUE ? rules.touches() : 0) + "/" + MatchRules.MAX_TOUCHES));
            return;
        }
        int side = Court.sideOf(ballPos.z());
        float progress = Math.clamp(rules.clock() / (float) MatchRules.SHOT_CLOCK, 0f, 1f);
        bar.progress(progress);
        // Yellow in the last three seconds: the side that has the ball must send it over.
        bar.color(
                rules.clockRunningOut()
                        ? BossBar.Color.YELLOW
                        : side == Court.BLUE ? BossBar.Color.BLUE : BossBar.Color.RED);
        String call = pointCall();
        bar.name(Text.text(scoreLine() + "  <gray>• Wymiana <white>" + rules.rally() + " <gray>• Odbicia <white>"
                + rules.touches() + "/" + MatchRules.MAX_TOUCHES + (call.isEmpty() ? "" : " <gold><b>• " + call)));
    }

    /** „PIŁKA MECZOWA” or „PIŁKA SETOWA” while one more point ends a set, otherwise empty. */
    private String pointCall() {
        if (practice) {
            return "";
        }
        if (rules.matchPoint(Court.BLUE) || rules.matchPoint(Court.RED)) {
            return "PIŁKA MECZOWA";
        }
        return rules.setPoint(Court.BLUE) || rules.setPoint(Court.RED) ? "PIŁKA SETOWA" : "";
    }

    /**
     * Before the serve of a set or match point: a title for everybody but the server (who reads
     * their own serve title) and a bell or a heartbeat for all, so the moment feels big.
     */
    private void announcePointCall() {
        String call = pointCall();
        if (call.isEmpty()) {
            return;
        }
        boolean match = call.equals("PIŁKA MECZOWA");
        Title title = Title.title(
                Text.text("<gold><b>" + call),
                Text.text("<gray>Następny punkt kończy " + (match ? "mecz" : "seta")),
                Title.Times.times(Duration.ofMillis(100), Duration.ofMillis(1200), Duration.ofMillis(300)));
        for (Player player : online()) {
            if (!player.getUniqueId().equals(serverId)) {
                player.showTitle(title);
            }
            player.playSound(match ? MATCH_POINT_SOUND : SET_POINT_SOUND);
        }
    }

    private String scoreLine() {
        return "<color:" + Text.BLUE + "><b>NIEBIESCY</b> <gray>[" + rules.sets(Court.BLUE) + "]</gray> "
                + rules.score(Court.BLUE) + "</color> <white>:</white> <color:" + Text.RED + ">"
                + rules.score(Court.RED) + " <gray>[" + rules.sets(Court.RED) + "]</gray> <b>CZERWONI</b></color>";
    }

    private void updateBoard() {
        if (practice) {
            updateBar();
            if (scoreboard != null) {
                scoreboard.text(Text.text("<gold><b>Trening</b>\n<gray>udane <white>" + practiceGood));
            }
            return;
        }
        bar.progress(1f);
        bar.color(BossBar.Color.WHITE);
        String call = pointCall();
        bar.name(Text.text(scoreLine() + (call.isEmpty() ? "" : "  <gold><b>" + call)));
        if (scoreboard != null) {
            scoreboard.text(Text.text("<color:" + Text.BLUE + "><b>" + rules.score(Court.BLUE)
                    + "</b></color> <gray>:</gray> <color:" + Text.RED + "><b>" + rules.score(Court.RED)
                    + "</b></color>\n<gray>Set "
                    + (rules.finished() ? rules.setScores().size() : rules.set()) + " • sety <white>"
                    + rules.sets(Court.BLUE) + " : " + rules.sets(Court.RED)));
        }
    }

    // ---- messages ---------------------------------------------------------

    private List<Player> online() {
        List<Player> list = new ArrayList<>();
        for (UUID id : teamOf.keySet()) {
            Player player = server.getPlayer(id);
            if (player != null) {
                list.add(player);
            }
        }
        return list;
    }

    private void broadcast(String miniMessage, TagResolver... resolvers) {
        Component message = Text.text(miniMessage, resolvers);
        for (Player player : online()) {
            player.sendMessage(message);
        }
    }

    private void actionBarAll(String miniMessage, TagResolver... resolvers) {
        Component message = Text.text(miniMessage, resolvers);
        for (Player player : online()) {
            player.sendActionBar(message);
        }
    }
}
