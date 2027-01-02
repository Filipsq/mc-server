package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Chunk;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.joml.Matrix4f;

/**
 * The portals one walks through: from the pier of the port to the own house in a settlement, and on the market there back to the port
 * or home. They are displays and not blocks, because the old sea must not change, and they are there only while somebody can see them.
 * Whoever goes from one place to another at once sees nothing but the colour of the sea on the way.
 */
final class Portals implements Part {

    /** Where a portal leads, and how it looks: its arch is made in {@code resourcepack/lowisko_home.py}. */
    enum Way {
        SETTLEMENT("portal_osada", "<#ffd36b><b>Osada graczy"),
        HOME("portal_dom", "<#ffd36b><b>Mój dom"),
        PORT("portal_port", "<#8fe9ff><b>Do portu");

        private final String model;
        private final String words;

        Way(String model, String words) {
            this.model = model;
            this.words = words;
        }
    }

    /** One of them in the world. */
    record Portal(Way way, Doorway door) {}

    /** Half of the opening, in blocks. */
    private static final double HALF = 2;

    /** In the middle of the head of the pier: whoever comes along the pier walks straight into it. */
    static final Portal PIER = new Portal(Way.SETTLEMENT, new Doorway(-39, 0.5, -90, HALF));

    /** Where somebody comes out who goes back to the port: right before it, on the planks that lead to the sellers. */
    static final Paths.Point PLANKS = new Paths.Point(-32.5, 0.5);

    /** From the middle of a settlement to its two portals, between the fountain and whoever comes to the market. */
    private static final double SIDE = 9;

    private static final double ROW = -31.5;

    /** The middle of the one that leads to the port, counted from the middle of a settlement. */
    static final Paths.Point LEAVES = new Paths.Point(0.5 + SIDE, ROW);

    /** An arch is three of these wide and high; the veil in it is the one in the hub, seven wide and six high there. */
    private static final float SIZE = 2.1f;

    private static final float VEIL = 4.2f;

    /** From the back of the opening, which is dark and hides the water, to the veil on both sides. */
    private static final double BEFORE = 0.12;

    private static final double SIGHT = 100;

    /** The colour before the eyes on the way: the deep of the veil. */
    private static final int DEEP = 0x0A4A66;

    /** Ticks until everything is that colour, for which it stays if nobody lifts it, and until it has gone again. */
    private static final int FALLS = 3;

    private static final int STAYS = 100;

    private static final int LIFTS = 12;

    /** Ticks in which the land around comes up behind the colour once the player has it, and until there may be words. */
    private static final int THERE = 6;

    private static final int WORDS = 16;

    /** The land so many chunks around has to be there first, but nobody waits longer than so many ticks for it. */
    private static final int LAND = 2;

    private static final int SLOW = 50;

    /** Ticks after which somebody who has left a boat can walk through a portal: the boat may have put them into it. */
    private static final int REST = 10;

    /** What this part knows about a player. */
    private static final class Walk {
        private double x;
        private double z;

        /** When they can walk in again. */
        private int rest;

        /** Until when they stand still behind the colour of the sea; 0 while they see the world. */
        private int veiled;

        /** Since when they are at the other place; 0 if they are not, and what they read there and for how long. */
        private int since;

        private String words = "";
        private int ticks;
    }

    private final LowiskoPlugin game;
    private final NamespacedKey still;
    private final Map<Portal, List<Entity>> standing = new HashMap<>();
    private final Map<UUID, Walk> walks = new HashMap<>();
    private World world;
    private int now;

    Portals(LowiskoPlugin game) {
        this.game = game;
        this.still = new NamespacedKey(game, "portal_stoi");
    }

    @Override
    public void open(World opened) {
        world = opened;
    }

    /** All portals on the land where somebody is. */
    static List<Portal> near(double x) {
        if (!Lagoon.here(x)) {
            return List.of(PIER);
        }
        double middle = Lagoon.middle(Lagoon.number(x)) + 0.5;
        return List.of(
                new Portal(Way.HOME, new Doorway(middle - SIDE, ROW, 0, HALF)),
                new Portal(Way.PORT, new Doorway(middle + SIDE, ROW, 0, HALF)));
    }

    /** Whether one of them stands over a block of a settlement, counted from its middle: no other way leads through there. */
    static boolean on(int dx, int dz) {
        return Math.abs(Math.abs(dx) - SIDE) <= SIZE * 1.5 + 0.5 && Math.abs(dz + 0.5 - ROW) < 2;
    }

    /** Where somebody comes back to an island from a settlement. */
    static Location back(World world, Island to) {
        if (to == Island.PORT) {
            return new Location(world, PLANKS.x(), Harbour.DECK + 1, PLANKS.z(), -90, 0);
        }
        Isle.Dock pier = Ports.pier(to);
        return new Location(world, pier.x(), pier.y(), pier.z(), Ports.welcome(to), 8);
    }

    // ---------------------------------------------------------------- what stands there

    @Override
    public void tick() {
        now++;
        if (world == null || now % 20 != 0) {
            return;
        }
        List<Portal> seen = new ArrayList<>();
        for (Player player : world.getPlayers()) {
            for (Portal portal : near(player.getX())) {
                Doorway door = portal.door;
                if (door.away(player.getX(), player.getZ()) < SIGHT
                        && world.isChunkLoaded((int) Math.floor(door.x()) >> 4, (int) Math.floor(door.z()) >> 4)
                        && !seen.contains(portal)) {
                    seen.add(portal);
                }
            }
        }
        standing.entrySet().removeIf(entry -> {
            boolean gone =
                    !seen.contains(entry.getKey()) || entry.getValue().stream().anyMatch(Entity::isDead);
            if (gone) {
                entry.getValue().forEach(Entity::remove);
            }
            return gone;
        });
        seen.forEach(portal -> standing.computeIfAbsent(portal, this::raise));
    }

    private List<Entity> raise(Portal portal) {
        double floor = Harbour.DECK + 1;
        List<Entity> things = new ArrayList<>();
        things.add(piece(portal, 0, floor + SIZE * 1.5, Vessel.item(game, portal.way.model), SIZE));
        ItemStack veil = ItemStack.of(Material.LIGHT_BLUE_STAINED_GLASS_PANE);
        veil.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "hub/portal_lowisko")));
        for (double side : new double[] {-BEFORE, BEFORE}) {
            things.add(piece(portal, side, floor + VEIL / 2, veil, VEIL));
        }
        Location over = new Location(world, portal.door.x(), floor + SIZE * 3 + 0.4, portal.door.z());
        things.add(world.spawn(over, TextDisplay.class, sign -> {
            sign.setPersistent(false);
            sign.text(Texts.text(portal.way.words));
            sign.setBillboard(Display.Billboard.VERTICAL);
            sign.setBrightness(new Display.Brightness(15, 15));
            sign.setBackgroundColor(Color.fromARGB(120, 7, 20, 34));
            sign.setViewRange(1.6f);
            sign.setTransformationMatrix(new Matrix4f().scale(3));
        }));
        return things;
    }

    private ItemDisplay piece(Portal portal, double before, double y, ItemStack item, float size) {
        double[] at = portal.door.front(before);
        return world.spawn(new Location(world, at[0], y, at[1]), ItemDisplay.class, piece -> {
            piece.setPersistent(false);
            piece.setItemStack(item);
            piece.setBrightness(new Display.Brightness(13, 15));
            piece.setViewRange(2);
            piece.setDisplayWidth(8);
            piece.setDisplayHeight(8);
            piece.setTransformationMatrix(new Matrix4f()
                    .rotateY((float) Math.toRadians(-portal.door.yaw()))
                    .scale(size));
        });
    }

    // ---------------------------------------------------------------- who walks in

    @Override
    public void tick(Player player, Journal journal) {
        Location at = player.getLocation();
        Walk walk = walks.computeIfAbsent(player.getUniqueId(), id -> new Walk());
        double fromX = walk.x;
        double fromZ = walk.z;
        walk.x = at.getX();
        walk.z = at.getZ();
        if (walk.since > 0 && now > walk.since && (now - walk.since > SLOW || landed(player))) {
            show(player, walk);
        } else if (walk.veiled > 0 && now >= walk.veiled) {
            free(player);
        }
        if (game.boats().aboard(player)) {
            walk.rest = now + REST;
        }
        if (now < walk.rest || walk.veiled > 0 || Math.abs(at.getY() - Harbour.DECK - 1) > 2) {
            return;
        }
        near(at.getX()).stream()
                .filter(portal -> portal.door.entered(fromX, fromZ, at.getX(), at.getZ()))
                .findFirst()
                .ifPresent(portal -> enter(player, portal.way));
    }

    private void enter(Player player, Way way) {
        veil(player);
        boolean goes =
                way == Way.PORT ? game.homes().away(player) : game.homes().enter(player);
        if (goes) {
            player.playSound(player, Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, SoundCategory.PLAYERS, 0.35f, 0.7f);
            player.playSound(player, Sound.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1, 0.8f);
        } else {
            lift(player);
        }
    }

    // ---------------------------------------------------------------- on the way

    /** Everything is the colour of the sea until the player is {@link #through}, and they stand still so long. */
    void veil(Player player) {
        game.angler(player).ifPresent(angler -> angler.yields(FALLS + STAYS + LIFTS));
        Texts.curtain(player, DEEP, "", FALLS, STAYS, LIFTS);
        stop(player);
    }

    private Walk stop(Player player) {
        Walk walk = walks.computeIfAbsent(player.getUniqueId(), id -> new Walk());
        walk.veiled = now + STAYS;
        walk.since = 0;
        speed(player)
                .filter(speed -> speed.getModifier(still) == null)
                .ifPresent(speed -> speed.addTransientModifier(
                        new AttributeModifier(still, -1, AttributeModifier.Operation.MULTIPLY_SCALAR_1)));
        return walk;
    }

    /** Nothing has come of the way: the player sees where they still are. */
    void lift(Player player) {
        Walk walk = walks.get(player.getUniqueId());
        if (walk != null && walk.veiled > 0) {
            free(player);
            Texts.curtain(player, DEEP, "", 0, 0, LIFTS);
            game.angler(player).ifPresent(angler -> angler.lifts(LIFTS));
        }
    }

    /**
     * The player is at another place now: it comes up out of the colour of the sea as soon as their game has the land there.
     *
     * @param words what they read then, or nothing
     * @param ticks for how long
     */
    void through(Player player, String words, int ticks) {
        Texts.curtain(player, DEEP, "", 0, STAYS, LIFTS);
        Walk walk = stop(player);
        walk.since = now;
        walk.words = words;
        walk.ticks = ticks;
        game.cheers().hush(player, SLOW);
    }

    private static boolean landed(Player player) {
        int x = player.getLocation().getBlockX() >> 4;
        int z = player.getLocation().getBlockZ() >> 4;
        for (int dx = -LAND; dx <= LAND; dx++) {
            for (int dz = -LAND; dz <= LAND; dz++) {
                if (!player.isChunkSent(Chunk.getChunkKey(x + dx, z + dz))) {
                    return false;
                }
            }
        }
        return true;
    }

    private void show(Player player, Walk walk) {
        String words = walk.words;
        int ticks = walk.ticks;
        free(player);
        Texts.curtain(player, DEEP, "", 0, THERE, LIFTS);
        game.cheers().hush(player, WORDS + ticks);
        if (!words.isEmpty()) {
            UUID id = player.getUniqueId();
            game.getServer()
                    .getScheduler()
                    .runTaskLater(
                            game,
                            () -> Optional.ofNullable(game.getServer().getPlayer(id))
                                    .filter(there -> game.isPlaying(id))
                                    .ifPresent(there -> game.cheers().word(there, "", words, ticks)),
                            WORDS);
        }
    }

    private void free(Player player) {
        Walk walk = walks.get(player.getUniqueId());
        if (walk != null) {
            walk.veiled = 0;
            walk.since = 0;
        }
        speed(player).ifPresent(speed -> speed.removeModifier(still));
    }

    private static Optional<AttributeInstance> speed(Player player) {
        return Optional.ofNullable(player.getAttribute(Attribute.MOVEMENT_SPEED));
    }

    @Override
    public void leave(Player player) {
        free(player);
        walks.remove(player.getUniqueId());
    }

    @Override
    public void close() {
        standing.values().forEach(things -> things.forEach(Entity::remove));
        standing.clear();
    }
}
