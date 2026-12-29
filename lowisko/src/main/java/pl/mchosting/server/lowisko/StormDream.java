package pl.mchosting.server.lowisko;

import io.papermc.paper.math.Position;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.title.TitlePart;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.WeatherType;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Light;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * The dream with which the {@link StormLesson} begins: night, a storm, a frigate, a golden rod and Lewiatan on the line. The player
 * answers the same signs as in a real fight ({@link Tussle}), but whatever they do, the line tears, the monster leaps over the ship
 * and a wave comes down on everything. Shift ends it.
 */
final class StormDream {

    private static final String SIGNS = "lowisko_hol";
    private static final String LETTERS = "lowisko_slowa/";
    private static final Key SHEET = Key.key("mchosting", "legendy_loading");

    /** The curtain of the dark, and the same sheet as a flash of lightning. */
    private static final int DARK = 0x061826;

    private static final int FLASH = 0xDCEBFF;

    /** Places in the storm with nothing but deep water around: the one farthest from any birds is taken. */
    private static final double[][] SEAS = {{-790, -372}, {-640, -392}, {-780, -60}};

    /** The hour of the dream: so dark that the lightning is seen, and not darker. */
    private static final long NIGHT = 13_800;

    private static final long NOON = 6000;

    /** Ticks that a bolt lights the whole sea. */
    private static final int LIT = 3;

    /** The monster stays so far west of the ship. */
    private static final double OFF = 13;

    /** Ticks in the dark at least and at most, until the sea is there. */
    private static final int LEAST = 22;

    private static final int MOST = 140;

    /** Blocks between two unseen lights on the water. */
    private static final int LIGHTS = 9;

    private static final int OPENING = 74;

    /** Ticks for the first swing of the mouse and for the others, those in which it is perfect, and those after it. */
    private static final int FIRST = 80;

    private static final int NEXT = 45;
    private static final int QUICK = 14;
    private static final int ANSWER = 11;

    /** After so many ticks there is no other sign any more: the dream does not last longer than its beauty. */
    private static final int LONG = 190;

    /** Degrees of the mouse that are a swing, and how soon it forgets what was before; as in {@link Tussle}. */
    private static final double FLICK = 10;

    private static final double FORGETS = 0.86;

    /** Ticks that the space bar has to be held until the line tears, and those until it tears by itself. */
    private static final int HOLDS = 24;

    private static final int HANGS = 50;

    private static final double TEARS = 0.68;

    private static final int SNAP = 15;

    /** The leap, and when the wave sets out after its beginning. */
    private static final int LEAP = 66;

    private static final int WAVES = 62;

    /** The ship alone in the flash, before it comes. */
    private static final int CALM = 14;

    /** The wave has reached the eyes. */
    private static final int DROWNS = 106;

    private static final int SLEEPS = 36;
    private static final int WAKES = 94;

    private static final Order[] ORDERS = {Order.RIGHT, Order.UP, Order.LEFT};

    /** From where the leap is seen, from the middle of the ship on. */
    private static final double[] WIDE = {-10, 64.5, -12.5};

    private enum Act {
        COMES,
        OPENS,
        ASKS,
        ANSWERS,
        PULLS,
        SNAPS,
        LEAPS,
        SLEEPS,
        WAKES,
        OVER
    }

    private final LowiskoPlugin game;
    private final Player player;
    private final World world;

    /** The middle of the ship. */
    private final double shipX;

    private final double shipZ;

    private Act act = Act.COMES;

    /** Ticks since this act began, and since the dream did. */
    private int clock;

    private int ticks;
    private boolean loaded;
    private boolean aboard;

    private Cinema cinema;
    private StormBeast beast;
    private Twin twin;
    private Footing footing;
    private Location stand;
    private StormWave wave;
    private final List<StormSplash> splashes = new ArrayList<>();
    private StormFisher fisher;
    private int lit;
    private boolean cuts;

    // the eyes
    private Vector eyes = new Vector();
    private float yaw;
    private float pitch;
    private double shakes;

    /** Degrees that the eyes look farther to the right than they would. */
    private float turned;

    // the hand
    private int asked;
    private double handX;
    private double handY;
    private float lastYaw;
    private float lastPitch;
    private double gauge;
    private boolean perfect;
    private boolean good;
    private double strength = 1;

    private Component shownSign = Component.empty();
    private TussleBar.Line words = TussleBar.Line.EMPTY;
    private TussleBar.Line shownWords = TussleBar.Line.EMPTY;

    StormDream(LowiskoPlugin game, Player player) {
        this.game = game;
        this.player = player;
        this.world = player.getWorld();
        double[] sea = SEAS[0];
        double most = -1;
        for (double[] one : SEAS) {
            double birds = game.birds()
                    .nearest(one[0], one[1], Boat.WIDMO)
                    .map(flock -> flock.away(one[0], one[1]))
                    .orElse(1000.0);
            // The first one is good enough if no bird can be seen there.
            if (Math.min(birds, 250) > most) {
                most = Math.min(birds, 250);
                sea = one;
            }
        }
        shipX = sea[0];
        shipZ = sea[1];
    }

    void begin() {
        game.panel().show(player, false);
        curtain("", 0, 2000, 0);
        // It needs some seconds to begin and to end.
        player.setPlayerWeather(WeatherType.DOWNFALL);
        thunder(0.6f, 0.7f);
        Sounds.deep(player, 0.2);
        int x = (int) shipX >> 4;
        int z = (int) shipZ >> 4;
        world.getChunksAtAsync(x - 5, z - 4, x + 4, z + 4, true, () -> loaded = true);
    }

    /** Whether the player is far away on the frigate, or lies on the pier with closed eyes. */
    boolean over() {
        return act == Act.OVER;
    }

    /** Who stands beside the angler when they wake up; somebody else has to take him away. */
    StormFisher fisher() {
        return fisher;
    }

    private void turn(Act next) {
        act = next;
        clock = 0;
    }

    /** One tick; false when the player stands on the pier and looks through their own eyes. */
    boolean tick() {
        ticks++;
        clock++;
        if (ticks % 10 == 1) {
            game.cheers().hush(player, 30);
        }
        switch (act) {
            case COMES -> comes();
            case OPENS -> opens();
            case ASKS -> asks();
            case ANSWERS -> answers();
            case PULLS -> pulls();
            case SNAPS -> snaps();
            case LEAPS -> leaps();
            case SLEEPS -> sleeps();
            case WAKES -> wakes();
            case OVER -> {}
        }
        if (act == Act.OVER) {
            return false;
        }
        if (beast != null) {
            beast.tick();
        }
        if (twin != null) {
            twin.tick(ticks, line(), footing.now().get().subtract(stand.toVector()), false);
        }
        splashes.removeIf(splash -> !splash.tick());
        if (fisher != null) {
            fisher.tick();
        }
        if (lit > 0 && --lit == 0 && aboard) {
            player.setPlayerTime(NIGHT, false);
        }
        if (cinema != null) {
            look();
            if (cinema.skips() && act != Act.SLEEPS && act != Act.WAKES) {
                falls();
            }
        }
        return true;
    }

    // ---------------------------------------------------------------- the dark

    private void comes() {
        if (clock % 10 == 0) {
            curtain("", 0, 1500, 0);
        }
        if (!loaded) {
            return;
        }
        if (!aboard) {
            aboard = true;
            clock = 0;
            game.boats()
                    .lend(player, Boat.FREGATA, new Glide.Pose(shipX, shipZ, 0))
                    .shines(15);
            return;
        }
        // The game wants to say how one leaves the ship, and what is known about the player.
        player.sendActionBar(Component.empty());
        if (clock == 4) {
            stage();
        }
        if (clock == 8) {
            Sounds.deep(player, 0.6);
            player.sendExperienceChange(0, 0);
        }
        if (clock >= 8) {
            player.setPlayerTime(NIGHT, false);
        }
        if (clock >= LEAST && (clock >= MOST || share() > 0.95)) {
            curtain("", 0, 50, 600);
            turn(Act.OPENS);
        }
    }

    /** Everything is put where it belongs while nobody sees it. */
    private void stage() {
        Location west = new Location(world, 0, 0, 0, 90, 0);
        footing = game.boats().footings(player).stream()
                .min(Comparator.comparingDouble(
                        one -> Math.abs(Lens.turn(one.feet().getYaw(), west.getYaw()))))
                .orElseThrow();
        stand = footing.feet();
        lastYaw = player.getYaw();
        lastPitch = player.getPitch();
        turned = 20;
        behind(1);
        cinema = new Cinema(game, player, location());
        twin = new Twin(game, player, game.skins().of(player), Rod.LEWIATANA, true, stand);
        twin.shines(14);
        beast = new StormBeast(
                game, player, shipX - 24, Vessel.WATER - 20, shipZ - 9, Math.PI / 2, GiantBody.Look.BRIGHT);
        beast.bend(Math.PI / 2 + 0.12, 1.15, 0, 0.4, 1);
    }

    /** Unseen lights over the water around the ship and beside the eyes: in a dark place the whole picture gets dark borders. */
    private void lamps(int up) {
        Light light = (Light) Material.LIGHT.createBlockData();
        light.setLevel(15);
        List<Location> places = new ArrayList<>();
        for (int x = -3 * LIGHTS; x <= 3 * LIGHTS; x += LIGHTS) {
            for (int z = -3 * LIGHTS; z <= 3 * LIGHTS; z += LIGHTS) {
                places.add(at(x, up, z));
                // For the wave, which is higher than these.
                places.add(at(x, up + 8, z));
            }
        }
        places.add(stand.clone().add(0, up - 1, 0));
        places.add(stand.clone().add(3, up, -1));
        places.add(stand.clone().add(1, up - 1, -3));
        places.add(at(WIDE[0], up, WIDE[2]));
        Map<Position, BlockData> news = new HashMap<>();
        for (Location place : places) {
            if (place.getBlock().isEmpty()) {
                news.put(Position.block(place.getBlockX(), place.getBlockY(), place.getBlockZ()), light);
            }
        }
        player.sendMultiBlockChange(news);
    }

    /** The share of the sea around the player that their game has got. */
    private double share() {
        Location at = player.getLocation();
        int all = 0;
        int sent = 0;
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                all++;
                if (player.isChunkSent(Chunk.getChunkKey((at.getBlockX() >> 4) + x, (at.getBlockZ() >> 4) + z))) {
                    sent++;
                }
            }
        }
        return sent / (double) all;
    }

    // ---------------------------------------------------------------- the fight

    /** Lightning, the boiling sea, and then its head comes up out of it, higher than the ship, and looks down at the angler. */
    private void opens() {
        twin.stance().take(new Stance.Pose(15, 0, 0, 2, 2, 9, 0, 50, 38, 0, 14));
        switch (clock) {
            case 1 -> {
                strike(-46, -14);
                light(6);
            }
            case 4 -> lamps(2);
            case 12 -> under("Noc. Sztorm. Środek morza.", 1050);
            case 24 -> {
                // The game of the player may have been too busy for the first ones: it had the whole sea to load.
                lamps(3);
                strike(-60, 18);
                light(4);
                Sounds.deep(player, 1);
            }
            case 36 -> {
                splash(-11, -7, 2.6, 4, 24, 15);
                Sounds.thrash(world, at(-11, 1, -7), 25);
                player.clearTitle();
                word(TussleBar.Line.big(new TussleBar.Word("LEWIATAN!", TussleBar.GOLD)), 700);
                shakes = 0.6;
            }
            case 45 -> {
                splash(-11.5, -7, 3.4, 9, 56, 15);
                shakes = 1.4;
            }
            case 52 -> {
                strike(-44, -20);
                light();
                Sounds.blow(world, at(-OFF, 6, -5), 25);
            }
            default -> {}
        }
        if (clock < 40) {
            // Something moves under the water already.
            beast.lead(shipX - 13, Vessel.WATER - 18, shipZ - 7, 0.3);
        } else {
            double part = Math.min(1, (clock - 40) / 18.0);
            double soft = 1 - (1 - part) * (1 - part);
            beast.lead(shipX - 14, Vessel.WATER - 18 + 20.5 * soft, shipZ - 7.5, 0.4);
            beast.bend(Math.PI / 2 + 0.12, 1.02 - 0.2 * soft, 0.05 * Math.sin(clock * 0.2), 0.35 + 0.4 * soft, 0.2);
            if (clock < 66 && clock % 2 == 0) {
                beast.drips();
            }
        }
        // They come to the angler from the open sea, so that the words stand beside him and not on him.
        turned = (float) (20 * Math.clamp(1 - (clock - 16) / 26.0, 0, 1));
        behind(0.12);
        // The eyes look up to it.
        pitch -= clock < 46 ? 0.3f : 1.3f;
        if (clock >= OPENING) {
            order();
        }
    }

    /** One word in the middle of the screen, without any sign over it. */
    private void word(TussleBar.Line line, int stays) {
        player.showTitle(Title.title(
                Component.empty(),
                player.hasResourcePack() ? painted(line.pieces(), LETTERS + line.font()) : Component.text(line.plain()),
                Title.Times.times(Duration.ofMillis(100), Duration.ofMillis(stays), Duration.ofMillis(250))));
    }

    private void order() {
        Order order = ORDERS[asked];
        handX = 0;
        handY = 0;
        good = false;
        say(TussleWords.order(order, false, false, true));
        Sounds.asks(player, order, false);
        Sounds.thrash(world, beast.mouth(), 25);
        turn(Act.ASKS);
    }

    private void hand() {
        Location look = player.getLocation();
        handX = handX * FORGETS + Lens.turn(lastYaw, look.getYaw());
        handY = handY * FORGETS + lastPitch - look.getPitch();
        lastYaw = look.getYaw();
        lastPitch = look.getPitch();
    }

    private void asks() {
        Order order = ORDERS[asked];
        hand();
        swims(order);
        double x = Math.clamp(handX / FLICK, -1.4, 1.4);
        double y = Math.clamp(handY / FLICK, -1.4, 1.4);
        twin.stance().take(asking(order, x, y));
        int most = asked == 0 ? FIRST : NEXT;
        double left = 1 - clock / (double) most;
        draw(TussleBar.sign(
                order,
                false,
                left,
                clock <= (asked == 0 ? 2 * QUICK : QUICK)
                        ? TussleBar.GOLD
                        : left < 0.35 ? TussleBar.RED : TussleBar.WHITE));
        good = clock > 3 && (handX * order.x + handY * order.y) > FLICK;
        if (!good && clock < most) {
            return;
        }
        perfect = good && clock <= (asked == 0 ? 2 * QUICK : QUICK);
        strength -= good ? 0.27 : 0.16;
        if (good) {
            if (perfect) {
                Sounds.perfect(player, 2 + asked * 2);
            } else {
                Sounds.good(player);
            }
            twin.stance().jolt(6, 0, 8, 16);
            say(perfect ? TussleWords.PERFECT : TussleWords.GOOD);
        } else {
            // Nobody hears in the first seconds of the game that they were wrong: the sign just goes.
            say(TussleBar.Line.EMPTY);
        }
        turn(Act.ANSWERS);
    }

    private void answers() {
        Order order = ORDERS[asked];
        swims(order);
        hand();
        twin.stance().take(good ? done(order) : asking(order, 0, 0));
        draw(good ? TussleBar.sign(order, false, 1, perfect ? TussleBar.GOLD : TussleBar.GREEN) : List.of());
        if (clock < ANSWER) {
            return;
        }
        if (++asked < ORDERS.length && ticks < LONG) {
            order();
            return;
        }
        say(TussleWords.order(Order.HOLD, false, true, true));
        Sounds.asks(player, Order.HOLD, true);
        gauge = 0;
        turn(Act.PULLS);
    }

    /** What the monster does while an order waits, and what the eyes do with it. */
    private void swims(Order order) {
        double way = order == Order.RIGHT ? 1 : -1;
        switch (order) {
            case RIGHT, LEFT -> {
                // It runs along the ship, the head and half of its back out of the water.
                beast.effort(2.2);
                double headZ = act == Act.ANSWERS && good
                        // The rod turns its head around.
                        ? -5.5
                        : order == Order.RIGHT ? Math.min(-3.5, -9 + clock * 0.12) : Math.max(-11, -7 - clock * 0.15);
                beast.lead(
                        shipX - OFF - (way > 0 ? 1.5 : 5), Vessel.WATER + (way > 0 ? -0.4 : 0.6), shipZ + headZ, 0.16);
                beast.bend(way > 0 ? 0.75 : Math.PI - 0.7, 0.42, way * 0.2, 0.2, 0.14);
                if (clock % 2 == 0) {
                    beast.wake();
                }
                if (clock % 9 == 1) {
                    splash(-OFF, headZ, 2, 3.5, 12, 15);
                }
            }
            default -> {
                // Head down, the tail strikes the water.
                beast.effort(2.6);
                beast.go(shipX - OFF - 7, Vessel.WATER - 6, shipZ - 8, 0.14);
                beast.bend(-Math.PI / 2 + 0.35, -0.8, 0, -0.35, 0.13);
                if (clock == 8 && act == Act.ASKS) {
                    splash(-OFF - 1, -8, 3, 7, 40, 15);
                    shakes = 0.9;
                }
                if (clock % 3 == 0) {
                    beast.drips();
                }
            }
        }
        if (clock == 5 && act == Act.ASKS) {
            strike(-44, order == Order.RIGHT ? 26 : order == Order.LEFT ? -24 : 4);
            shakes = Math.max(shakes, 0.5);
            if (order == Order.UP) {
                light();
            }
        }
        behind(0.12);
        // The eyes go after it a little.
        yaw -= (float) (0.9 * order.x);
        pitch += order == Order.UP ? 0.55f : 0;
    }

    private static Stance.Pose asking(Order order, double x, double y) {
        if (order == Order.UP) {
            return new Stance.Pose(-5 + y * 12, 0, 0, 3, 0, 10, x * 14, 16 + y * 34, 64, 1.5, -20);
        }
        int way = -order.x;
        return new Stance.Pose(13, way * 14 + x * 18, way * 4, 2.2, 2, 9, way * 30 + x * 42, 34 + y * 14, 46, 0, -8);
    }

    private Stance.Pose done(Order order) {
        double much = perfect ? 1 : 0.78;
        if (order == Order.UP) {
            return new Stance.Pose(28 * much, 0, 0, 1.8, 3.4, 11, 0, 60 + 20 * much, 58, 1, 2);
        }
        int way = order.x;
        return new Stance.Pose(20 * much, way * 36 * much, way * 9 * much, 3, 3, 11, way * 62 * much, 26, 58, 1, -6);
    }

    /** The last one: from beside, both pull at the line, and it is too strong. */
    private void pulls() {
        boolean holds = player.getCurrentInput().isJump();
        if (holds) {
            gauge += TEARS / HOLDS;
        }
        double much = Math.min(1, Math.max(gauge, clock / (double) HANGS * TEARS));
        beast.effort(3);
        beast.lead(shipX - 12.5, Vessel.WATER - 1.5, shipZ - 4.6, 0.14);
        beast.bend(Math.PI / 2 + 0.3, 0.55, 0.12 * Math.sin(clock * 0.5), 0.3, 0.14);
        if (clock % 2 == 0) {
            beast.wake();
        }
        if (clock % 8 == 2) {
            splash(-12.5, -4.6, 2.4, 4, 16, 15);
        }
        twin.stance()
                .take(new Stance.Pose(
                        14 + 20 * much,
                        0,
                        0,
                        1.8 + 2.6 * much,
                        1.5 + 3.5 * much,
                        9 + 3 * much,
                        0,
                        50 + 14 * much,
                        34 + 34 * much,
                        1,
                        -6));
        twin.stance().trembles(much * much * 1.4);
        shakes = Math.max(shakes, much * 0.35);
        if (much > 0 && clock % 3 == 0) {
            Sounds.stretches(player, much, much > 0.6);
        }
        strength = Math.max(0.04, strength - 0.006);
        beside(0.16);
        draw(TussleBar.sign(Order.HOLD, true, gauge, gauge > 0.4 ? TussleBar.GREEN : TussleBar.WHITE));
        if (gauge >= TEARS || clock >= HANGS) {
            twin.tears();
            twin.stance().trembles(0);
            twin.stance().jolt(26, 0, 30, -40);
            shakes = 1.4;
            light();
            strike(-40, -10);
            player.playSound(player, Sound.ENTITY_ITEM_BREAK, SoundCategory.PLAYERS, 1, 0.6f);
            player.playSound(player, Sound.ITEM_CROSSBOW_SHOOT, SoundCategory.PLAYERS, 1, 0.5f);
            say(TussleBar.Line.big(new TussleBar.Word("TRZASK!", TussleBar.RED)));
            player.sendActionBar(Component.empty());
            turn(Act.SNAPS);
        }
    }

    private void snaps() {
        twin.stance().take(new Stance.Pose(46, 14, 5, 5.5, 8, 11, 18, 82, 0, 1, 16));
        // It is gone at once, and only the sea is there.
        beast.go(shipX - OFF - 8, Vessel.WATER - 16, shipZ - 4, 0.14);
        beast.bend(Math.PI / 2 + 0.3, 0.2, 0, 0, 0.1);
        if (clock == 3) {
            splash(-12.5, -5, 3.2, 8, 46, 15);
        }
        beside(0.1);
        draw(List.of());
        if (clock >= SNAP) {
            player.clearTitle();
            flash();
            turn(Act.LEAPS);
        }
    }

    // ---------------------------------------------------------------- the leap

    /** The way of the leap: from the open sea in the south-west over the bow of the ship to the other side. */
    private static final double[] FROM = {-22, 10};

    private static final double[] TO = {20, 1};
    private static final double HIGHEST = 80.5;

    private void leaps() {
        if (clock == 1) {
            wave = new StormWave(game, player, (int) shipX - 17, (int) shipZ - 34, (int) shipZ + 28);
        }
        if (clock <= LEAP + CALM + 8) {
            fly((clock - CALM) / (double) LEAP);
        }
        if (clock == CALM - 1) {
            strike(-52, 50);
            light();
        }
        if (clock == CALM + LEAP / 2 - 3) {
            strike(24, 48);
            light(7);
            Sounds.blow(world, at(0, 14, 0), 25);
        }
        if (clock == CALM + LEAP - 6) {
            shakes = 1.8;
            strike(44, 20);
            light(5);
        }
        if (clock == WAVES) {
            player.setPlayerWeather(WeatherType.CLEAR);
        }
        if (clock >= WAVES) {
            double front = shipX + 24 - (clock - WAVES) * 1.05;
            wave.tick(front, Math.min(1, (clock - WAVES) / 18.0), clock);
            shakes = Math.max(shakes, 0.5);
            if (clock == WAVES + 6) {
                player.playSound(player, Sound.ENTITY_GENERIC_SPLASH, SoundCategory.PLAYERS, 1.4f, 0.5f);
            }
        }
        wide();
        if (clock >= DROWNS) {
            falls();
        }
    }

    private boolean out;

    /** @param time from 0 to 1; a little more to sink */
    private void fly(double time) {
        if (time < 0) {
            beast.put(shipX + FROM[0], Vessel.WATER - 16, shipZ + FROM[1], heading(), 0.9);
            return;
        }
        // Slower at the top: there everybody has to see it.
        double part = time < 1 ? time + 0.55 * Math.sin(Math.PI * 2 * time) / (Math.PI * 2) : time;
        double low = Vessel.WATER - beast.top() - 3;
        double wide = Math.hypot(TO[0] - FROM[0], TO[1] - FROM[1]);
        double high = HIGHEST - low;
        double y = low + high * 4 * part * (1 - part);
        double steep = Math.atan2(high * 4 * (1 - 2 * part), wide) * 0.75;
        double top = Math.sin(Math.PI * Math.min(1, part));
        beast.put(
                shipX + FROM[0] + (TO[0] - FROM[0]) * part,
                y,
                shipZ + FROM[1] + (TO[1] - FROM[1]) * part,
                heading(),
                steep);
        beast.bend(heading(), steep, top * 0.35, top * 0.6, 1);
        beast.effort(1.6);
        if (!out && y > Vessel.WATER - 6) {
            out = true;
            splash(FROM[0] + 5, FROM[1] - 1, 4.5, 13, 70, 15);
            beast.burst(6, 2.4);
            Sounds.leap(world, at(-14, 1, 6), 25);
        } else if (out && part > 0.5 && y < Vessel.WATER + 6) {
            out = false;
            splash(TO[0] - 3, TO[1], 5.5, 17, 110, 15);
            beast.burst(8, 4);
            Sounds.crash(world, at(16, 1, 0), 25);
        }
        if (y > Vessel.WATER && clock % 2 == 0) {
            beast.drips();
        }
    }

    private static double heading() {
        return Math.atan2(TO[0] - FROM[0], TO[1] - FROM[1]);
    }

    // ---------------------------------------------------------------- the end of it

    /** Black: whatever happens now, the player wakes up. */
    private void falls() {
        curtain("To był tylko sen…", 250, 3000, 0);
        player.sendActionBar(Component.empty());
        player.playSound(player, Sound.AMBIENT_UNDERWATER_ENTER, SoundCategory.PLAYERS, 1, 0.8f);
        player.playSound(player, Sound.ENTITY_GENERIC_SPLASH, SoundCategory.PLAYERS, 1, 0.4f);
        turn(Act.SLEEPS);
    }

    private void sleeps() {
        if (clock == 7) {
            strikes();
            player.teleport(pier());
            shakes = 0;
        }
        if (clock >= 8 && clock % 10 == 0) {
            curtain("To był tylko sen…", 0, 1500, 0);
        }
        if (clock == 12) {
            fisher = new StormFisher(game, player);
            eyes = new Vector(Harbour.START_X, Harbour.DECK + LIES, Harbour.START_Z);
            yaw = 84;
            pitch = -78;
            cinema = new Cinema(game, player, location());
        }
        if (clock >= SLEEPS && (clock >= SLEEPS + 80 || share() > 0.95)) {
            turn(Act.WAKES);
        }
    }

    /** Takes the whole dream out of the world. */
    private void strikes() {
        splashes.forEach(StormSplash::remove);
        splashes.clear();
        if (wave != null) {
            wave.remove();
            wave = null;
        }
        if (cinema != null) {
            cinema.remove();
            cinema = null;
        }
        if (twin != null) {
            twin.remove();
            twin = null;
        }
        if (beast != null) {
            beast.remove();
            beast = null;
        }
        if (aboard) {
            aboard = false;
            game.boats().takeBack(player);
        }
    }

    private Location pier() {
        return new Location(world, Harbour.START_X, Harbour.DECK + 1, Harbour.START_Z, STANDS_YAW, STANDS_PITCH);
    }

    /** The eyes over the planks of somebody who lies on them. */
    private static final double LIES = 1.35;

    /** How the angler looks when they stand again: at the sea, with the fisherman beside them. */
    private static final float STANDS_YAW = 94;

    private static final float STANDS_PITCH = 3;

    /** The eyes open to the sky and fall shut again, and when they open once more somebody bends over them. */
    private void wakes() {
        switch (clock) {
            case 1 -> curtain("", 0, 0, 300);
            case 9 -> curtain("", 150, 50, 350);
            case 18 -> fisher.shouts("Wstawaj! Śnił Ci się Lewiatan? Mnie też!");
            case 64 -> player.playSound(player, Sound.BLOCK_WOOD_STEP, SoundCategory.PLAYERS, 0.6f, 0.6f);
            case 74 -> player.playSound(player, Sound.BLOCK_WOOD_STEP, SoundCategory.PLAYERS, 0.6f, 0.75f);
            default -> {}
        }
        if (clock < 12) {
            pitch = (float) (-78 + 2 * Math.sin(clock * 0.25));
        } else if (clock < 60) {
            // Under the shut eyes the head turns to him.
            double part = clock < 14 ? 1 : 0.1;
            to(new Vector(Harbour.START_X, Harbour.DECK + LIES, Harbour.START_Z), 62, -33, part);
        } else {
            double part = Math.min(1, (clock - 60) / 28.0);
            double soft = part * part * (3 - 2 * part);
            eyes = new Vector(Harbour.START_X, Harbour.DECK + LIES + (2.62 - LIES) * soft, Harbour.START_Z);
            yaw = (float) (62 + (STANDS_YAW - 62) * soft);
            pitch = (float) (-33 + (STANDS_PITCH + 33) * soft);
        }
        if (clock >= WAKES) {
            player.sendExperienceChange(player.getExp(), player.getLevel());
            player.setRotation(STANDS_YAW, STANDS_PITCH);
            cinema.remove();
            cinema = null;
            turn(Act.OVER);
        }
    }

    /** Everything is as it was before, at once: the player leaves in the middle of it. */
    void remove() {
        boolean far = aboard;
        strikes();
        if (fisher != null) {
            fisher.remove();
        }
        if (player.isOnline()) {
            player.clearTitle();
            player.setPlayerWeather(WeatherType.CLEAR);
            player.sendExperienceChange(player.getExp(), player.getLevel());
            if (far) {
                player.teleport(pier());
            }
        }
        act = Act.OVER;
    }

    // ---------------------------------------------------------------- the eyes

    private void to(Vector place, float yaw, float pitch, double part) {
        eyes.add(place.clone().subtract(eyes).multiply(part));
        this.yaw += Lens.turn(this.yaw, yaw) * (float) part;
        this.pitch += (pitch - this.pitch) * (float) part;
    }

    /** Over the shoulder of the angler. */
    private void behind(double part) {
        Vector ahead = stand.getDirection();
        Vector right = new Vector(-ahead.getZ(), 0, ahead.getX());
        Vector place = stand.toVector()
                .add(ahead.multiply(-3.3))
                .add(right.multiply(1.5))
                .add(new Vector(0, 2.3, 0));
        to(place, stand.getYaw() - 6 + turned, 4, part);
    }

    /** From beside: the angler against the rail, the line and the monster at its end. */
    private void beside(double part) {
        Vector ahead = stand.getDirection();
        Vector right = new Vector(-ahead.getZ(), 0, ahead.getX());
        Vector place = stand.toVector()
                .add(ahead.clone().multiply(-2.6))
                .add(right.multiply(3.2))
                .add(new Vector(0, 1.6, 0));
        to(place, stand.getYaw() - 24, 0, part);
    }

    private void wide() {
        cuts = clock == 1;
        // It goes a little with the monster.
        double part = Math.clamp((clock - CALM) / (double) LEAP, 0, 1);
        eyes = new Vector(shipX + WIDE[0], WIDE[1], shipZ + WIDE[2]);
        yaw = (float) (-32 - 13 * part);
        pitch = (float) (-15 - 7 * Math.sin(Math.PI * part));
    }

    private Location location() {
        Location at = eyes.toLocation(world);
        at.setYaw(yaw);
        at.setPitch(pitch);
        return at;
    }

    private void look() {
        Location at = location();
        if (shakes > 0.02 && act != Act.WAKES) {
            at.add(0, 0.16 * shakes * Math.sin(ticks * 2.1), 0);
            at.setYaw(at.getYaw() + (float) (1.3 * shakes * Math.sin(ticks * 1.7)));
            at.setPitch(at.getPitch() + (float) (1.1 * shakes * Math.sin(ticks * 2.6 + 1)));
        }
        shakes *= 0.9;
        if (cuts) {
            cuts = false;
            cinema.cut(at);
        } else {
            cinema.look(at, 1);
        }
        cinema.tick();
    }

    // ---------------------------------------------------------------- the screen

    private void say(TussleBar.Line line) {
        words = line;
    }

    /** The sign, the words below it and the bar, only when they are new or would fade. */
    private void draw(List<ReelBar.Piece> sign) {
        boolean pictures = player.hasResourcePack();
        Component now = pictures ? painted(sign, SIGNS) : Component.empty();
        boolean other = !words.equals(shownWords);
        if (other || clock % 10 == 0) {
            shownWords = words;
            player.sendTitlePart(
                    TitlePart.SUBTITLE,
                    pictures ? painted(words.pieces(), LETTERS + words.font()) : Component.text(words.plain()));
        }
        if (other || !now.equals(shownSign) || clock % 8 == 0) {
            player.sendTitlePart(TitlePart.TITLE, now);
            shownSign = now;
        }
        if (pictures && act != Act.SNAPS) {
            player.sendActionBar(painted(TussleBar.bar(Math.clamp(strength, 0, 1)), SIGNS));
        }
    }

    private static Component painted(List<ReelBar.Piece> pieces, String font) {
        TextComponent.Builder line = Component.text();
        for (ReelBar.Piece piece : pieces) {
            line.append(Component.text(piece.glyphs(), TextColor.color(piece.colour())));
        }
        return line.font(Key.key("mchosting", font))
                .shadowColor(ShadowColor.none())
                .build();
    }

    private Component sheet(int colour) {
        return player.hasResourcePack()
                ? Component.text("\uE000", TextColor.color(colour)).font(SHEET).shadowColor(ShadowColor.none())
                : Component.empty();
    }

    private void curtain(String below, int falls, int stays, int opens) {
        player.showTitle(Title.title(
                sheet(DARK),
                Component.text(below, NamedTextColor.WHITE),
                Title.Times.times(Duration.ofMillis(falls), Duration.ofMillis(stays), Duration.ofMillis(opens))));
    }

    /** A flash so bright that nobody sees how the eyes get to another place. */
    private void flash() {
        player.showTitle(Title.title(
                sheet(FLASH),
                Component.empty(),
                Title.Times.times(Duration.ZERO, Duration.ofMillis(150), Duration.ofMillis(350))));
    }

    private void under(String below, int stays) {
        player.showTitle(Title.title(
                Component.empty(),
                Component.text(below, NamedTextColor.WHITE),
                Title.Times.times(Duration.ofMillis(200), Duration.ofMillis(stays), Duration.ofMillis(400))));
    }

    // ---------------------------------------------------------------- the storm

    private Location at(double x, double up, double z) {
        return new Location(world, shipX + x, Vessel.WATER + up, shipZ + z);
    }

    private void splash(double x, double z, double wide, double high, int many, int light) {
        splashes.add(new StormSplash(game, player, at(x, 0, z), wide, high, many, light));
    }

    /** A bolt that lights up the whole sea for a blink. */
    private void light() {
        light(LIT);
    }

    private void light(int stays) {
        lit = stays;
        player.setPlayerTime(NOON, false);
    }

    private Location line() {
        return beast.mouth();
    }

    private void strike(double x, double z) {
        world.strikeLightningEffect(at(x, 0, z));
    }

    private void thunder(float loud, float tone) {
        player.playSound(player, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.WEATHER, loud, tone);
    }
}
