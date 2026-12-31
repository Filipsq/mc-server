package pl.mchosting.server.lowisko;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.title.TitlePart;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Input;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.joml.Vector3f;

/**
 * A {@link Tussle} as its angler sees and plays it: their eyes fly behind their own double, which stands against the fish, and the
 * keys they walk with and the space bar go to the rod. Everybody else sees the angler sit with the rod and the shadow of the fish.
 */
final class TussleShow {

    /** Where the eyes are, seen from the double: blocks behind it, to its side and above its feet. */
    private static final double BEHIND = 3;

    private static final double BESIDE = 1.5;
    private static final double ABOVE = 2.4;

    /** The head of the double above its feet. */
    private static final double HEAD = 1.6;

    /**
     * On land something can be in the way there. The places behind the double, the best one first: times what theirs is behind and beside
     * it, and how much speaks against one, in blocks. The left shoulder is a little worse than the right one.
     */
    private static final double[][] PLACES = {{1, 1, 0}, {0.87, 1.45, 0.25}, {1.05, 0.65, 0.35}};

    private static final double LEFT = 0.3;

    /** What one should see of it, blocks to its right and above the ground: head, arms, hips and feet, and a little more because it moves. */
    private static final double[][] BODY = {
        {-0.3, HEAD},
        {0, HEAD},
        {0.3, HEAD},
        {-0.6, 1.2},
        {-0.25, 1.2},
        {0.25, 1.2},
        {0.6, 1.2},
        {-0.4, 0.8},
        {0, 0.8},
        {0.4, 0.8},
        {-0.25, 0.25},
        {0.25, 0.25}
    };

    /** The eyes would rather be so many blocks nearer than not see one of these. */
    private static final double SEES = 0.25;

    /**
     * The eyes look past the double a little: the fish swims beside it in the middle of the screen, and beside the fish there is room for
     * the tube, see {@link TussleBar}. They look so many degrees higher than to the fish: the keys are above it.
     */
    private static final float INWARD = 2;

    private static final float HIGH = 10;

    /** The least and the most that they look down. */
    private static final float DOWN = 10;

    private static final float STEEPLY = 27;

    /** Degrees that the eyes turn after the fish when it jerks: to the side, and down when it dives. */
    private static final float ASIDE = 6;

    private static final float DEEPER = 5;

    /** From beside, for the last pull: where the eyes are, counted from the double, and what they look at. */
    private static final double SIDE_BEHIND = 1.3;

    private static final double SIDE_BESIDE = 3.4;
    private static final double SIDE_ABOVE = 1.7;
    private static final double SIDE_AHEAD = 2.4;

    /** Blocks that they come nearer when it rushes up, and the ticks for all that. */
    private static final double NEARER = 0.9;

    private static final int FOLLOWS = 12;

    /** Ticks in which the eyes fly out of the head and back into it. */
    private static final int OUT = 16;

    private static final int BACK = 14;

    /**
     * How they see the double come running: first they fly farther back than their place, then on to it. The places for that, the best
     * one first: times what their place is behind and beside the double, and blocks higher. On boats lowisko_boats_stands.py has looked
     * for one with the same numbers.
     */
    private static final double[][] WIDER = {{1.55, 1.35, 0.5}, {1.4, 1.2, 0.4}, {1.25, 1.1, 0.3}};

    private static final int FARTHER = 12;
    private static final int CLOSER = 14;

    /** Ticks that they stay after a lost fight and see the fish swim away. */
    private static final int STAYS = 18;

    /** The double is there as soon as the eyes are so far out of its head, in blocks. */
    private static final double SEEN = 0.9;

    /** On their way back the eyes would fly through the double, which often stands where the head is; so far away it is gone. */
    private static final double GONE = 1.7;

    /**
     * On land it waits so many ticks at most until it comes running, and it needs at most so many for both: the first order is a little
     * later. On boats lowisko_boats_stands.py knows how long is best.
     */
    private static final int WAITS = 4;

    private static final int THERE = 23;

    /** The middle of somebody who runs above the ground. */
    private static final double CHEST = 1.15;

    /** How far above and below the ground one looks for the next piece of it, and half of what somebody who runs needs to both sides. */
    private static final double HEADROOM = 1.2;

    private static final double THIN = 0.25;

    /** On a boat a place that is a block farther away has to look so many degrees better to the float. */
    private static final double STEP = 7;

    /**
     * The picture after a fight that was won: the double from the front, over its open hand the fish and beside that the card. Blocks
     * from the fish to the eyes, how high they are above its feet and how far beside the fish.
     */
    private static final double FRONT = 2.95;

    private static final double FRONT_ABOVE = 1.35;
    private static final double FRONT_BESIDE = 0.15;

    /** A fish with its middle higher than this lifts the eyes, by a part of what is above. */
    private static final double LOW = 1.7;

    private static final double RISES = 0.6;

    /** Beside the end of the fish there is room for its card, and above the fish for a little sky. */
    private static final double CARD = 2.7;

    private static final double SKY = 0.15;

    /** What the eyes see at one block to a side and upwards, with a little left at the edge. */
    private static final double WIDE = 1.18;

    private static final double TALL = 0.66;

    /** How much of its thickness the highest part of a fish is nearer to the eyes than its middle. */
    private static final double NEAR = 0.7;

    /** How far the fish is ahead of the double, how high its card is and how high its lower side at least, above their feet. */
    private static final double FISH_AHEAD = 0.2;

    private static final double CARD_ABOVE = 1.15;
    private static final double FISH_ABOVE = 0.5;

    /** Half the length of a fish that is no weight at all for the double, and of one that is as heavy as it gets, in blocks. */
    private static final double LIGHT = 0.35;

    private static final double HEAVY = 1.5;

    /** The game of the player shows the double so many ticks later than the fish, which is moved ahead of its time. */
    private static final int LATE = 3;

    /** Ticks in which the eyes fly around, and those in which they enjoy the fish; longer for every step of rarity. */
    private static final int AROUND = 18;

    private static final int ENJOYS = 70;
    private static final int LONGER = 8;

    /** Ticks that a word stays below the keys. */
    private static final int WORD = 22;

    /** Degrees up or down from which on the look of the player is set straight again, or their mouse could not go any farther there. */
    private static final float STEEP = 45;

    /** Degrees in one tick from which on somebody moves the mouse, if only slowly. */
    private static final double STIRS = 0.4;

    /** The eyes go along with a move of the mouse a little, by so many degrees. */
    private static final float SWEEPS = 4;

    /** Turns of the crank in every tick in which the fish is in the field. */
    private static final double WINDS = 0.06;

    /** The signs are sent anew before they would fade. */
    private static final int AGAIN = 8;

    /** Ticks after somebody has sat down in which the line over the hotbar is wiped. */
    private static final int HUSH = 4;

    private final LowiskoPlugin game;
    private final Player player;
    private final World world;
    private final Tussle fight;
    private final FishHook hook;
    private final NamespacedKey hands;
    private final Rod rod;
    private final boolean gold;
    private final Schooling schooling;
    private final Quarry quarry;
    private final Fish fish;

    /** Null if this server cannot do it: then the fight is seen from the eyes of the player. */
    private final Lens lens;

    /** Where the player stood or sat, and looked. */
    private final Location home;

    private final Footing footing;

    /** Between the feet of the double, looking at the fish. */
    private final Location stand;

    /** Where the eyes are when nothing special happens. */
    private Location place;

    /** The same, seen from the double. */
    private Footing.Eyes usual;

    /** From where they see the double come running; null if they have been there or cannot be there. */
    private Location wide;

    private Twin twin;
    private Entity seat;
    private int sits;

    /** What the player has in both hands, while something unseen is there. */
    private ItemStack held;

    private ItemStack unseen;

    /** Where the rod is; the player may choose something else as soon as the fight is over. */
    private int slot;

    private ItemStack other;
    private boolean out;
    private boolean over;
    private int ticks;

    /** Ticks since the eyes are out of the head. */
    private int flies;

    /** How the double comes in, and for how many ticks it has waited with that. */
    private Footing.Entry entry;

    private int waits;

    /** Where its heels were while it braked: the game of the player shows the double a little later than it moves here. */
    private final Deque<Location> heels = new ArrayDeque<>();

    private final Keyboard keys = new Keyboard();
    private final Wrist wrist = new Wrist();

    /** Where the player looked in the last tick: their eyes are somewhere else, so this is only what their mouse does. */
    private float yaw;

    private float pitch;

    /** Ticks in which their game may not have heard yet that their look was set straight. */
    private int blind;

    private final ReelSounds sounds = new ReelSounds();

    /** The space bar is down. */
    private boolean lifts;

    /** The mouse moves. */
    private boolean steers;

    private boolean reeled;

    /** The game of the player shows our own signs. */
    private final boolean pictures;

    private Component shown = Component.empty();

    /** The smaller words of somebody without our pictures. */
    private String said = "";

    /** How something went, for a moment. */
    private TussleBar.Line word = TussleBar.Line.EMPTY;

    private int until;

    /** What somebody who learns to hold a fish has to do with the space bar, and since when; nothing for whoever knows it. */
    private Optional<Gestures.Kind> thumb = Optional.empty();

    private final Coach coach = new Coach();
    private int since;
    private Praise praise;
    private int stays;
    private boolean lost;

    /** After a fight that was won: the picture with the fish, the tick in which it is there and whether all keys were up. */
    private FishShow.Trophy trophy;

    private Cheer cheer;

    /** How high its hand holds the fish, in pixels. */
    private double palm;

    private int arrives;
    private int won;
    private boolean idle;

    /**
     * @param schooling what this player can do already
     */
    TussleShow(
            LowiskoPlugin game,
            Player player,
            Fish fish,
            Tussle fight,
            FishHook hook,
            Rod rod,
            boolean gold,
            Schooling schooling) {
        this.game = game;
        this.player = player;
        this.world = player.getWorld();
        this.fish = fish;
        this.fight = fight;
        this.hook = hook;
        this.hands = new NamespacedKey(game, "hol");
        this.rod = rod;
        this.gold = gold;
        this.schooling = schooling;
        this.pictures = player.hasResourcePack();
        this.home = player.getLocation();
        this.yaw = home.getYaw();
        this.pitch = home.getPitch();
        Location water = hook.getLocation();
        water.setY(Harbour.SEA + 0.95);
        this.footing = game.boats().footings(player).stream()
                .min(Comparator.comparingDouble(one -> costs(one, water)))
                .orElseGet(() -> ashore(water));
        this.stand = footing.feet();
        this.quarry = new Quarry(
                game, fish, stand, water, stand.getDirection().setY(0).normalize(), this::depth);
        // What is down already was meant for something else.
        listens(player.getCurrentInput());
        keys.taken();
        this.lens = Lens.open(game, player);
        if (lens != null) {
            player.hideEntity(game, hook);
            hook.getPassengers().forEach(bob -> player.hideEntity(game, bob));
            game.panel().away(player, Panel.Sight.FIGHT, true);
            game.occasions().quiet(player, true);
            Hands.off(player, hands);
            usual = footing.eyes() == null ? best() : footing.eyes();
            place = eyes(usual);
            wide = wide();
            lens.look(wide == null ? place : wide, wide == null ? OUT : FARTHER);
        } else {
            sit();
        }
        player.clearTitle();
        player.sendTitlePart(
                TitlePart.TIMES, Title.Times.times(Duration.ZERO, Duration.ofMillis(700), Duration.ofMillis(200)));
        Sounds.flies(player);
    }

    /** Where the player stands, looking at the float. */
    private Footing ashore(Location water) {
        Vector ahead = water.toVector().subtract(home.toVector()).setY(0);
        if (ahead.lengthSquared() < 1) {
            ahead = home.getDirection().setY(0);
        }
        Location feet = home.clone();
        feet.setDirection(ahead);
        return Footing.still(feet);
    }

    /** How much speaks against a place on a boat: it looks somewhere else than the float is, is far away, or has no water. */
    private double costs(Footing one, Location water) {
        Location feet = one.feet();
        Vector ahead = feet.getDirection();
        Location goal = feet.clone().setDirection(water.toVector().subtract(feet.toVector()));
        boolean wet = depth(feet.getX() + ahead.getX() * 4, feet.getZ() + ahead.getZ() * 4) >= 1
                && depth(feet.getX() + ahead.getX() * 7, feet.getZ() + ahead.getZ() * 7) >= 1;
        return Math.abs(Lens.turn(feet.getYaw(), goal.getYaw())) + STEP * feet.distance(home) + (wet ? 0 : 1000);
    }

    /** Free water at a place with nothing above it: 0, 1 or 2 blocks. */
    private double depth(double x, double z) {
        int blockX = (int) Math.floor(x);
        int blockZ = (int) Math.floor(z);
        if (!world.isChunkLoaded(blockX >> 4, blockZ >> 4)) {
            return 0;
        }
        for (int y = 1; y <= 3; y++) {
            if (!world.getBlockAt(blockX, Sea.LEVEL + y, blockZ).isPassable()) {
                return 0;
            }
        }
        for (int y = 0; y < 2; y++) {
            if (world.getBlockAt(blockX, Sea.LEVEL - y, blockZ).getType() != Material.WATER) {
                return y;
            }
        }
        return 2;
    }

    /** Behind a shoulder of the double, where the eyes have room and see all of it. */
    private Footing.Eyes best() {
        Footing.Eyes best = null;
        double most = Double.NEGATIVE_INFINITY;
        for (double[] times : PLACES) {
            for (int side = 1; side >= -1; side -= 2) {
                Footing.Eyes at = new Footing.Eyes(BEHIND * times[0], BESIDE * times[1] * side, ABOVE);
                Location eyes = eyes(at);
                double worth = room(eyes) - far(at) - SEES * hidden(eyes) - times[2] - (side > 0 ? 0 : LEFT);
                if (worth > most) {
                    most = worth;
                    best = at;
                }
            }
        }
        return best;
    }

    /** Blocks from the head of the double to the eyes: as far as they should be, and as far as they are. */
    private static double far(Footing.Eyes at) {
        return Math.hypot(Math.hypot(at.behind(), at.beside()), at.above() - HEAD);
    }

    private double room(Location eyes) {
        return eyes.toVector().distance(stand.toVector().add(new Vector(0, HEAD, 0)));
    }

    /** How many parts of the double cannot be seen from there, because a post or something else is in the way. */
    private int hidden(Location eyes) {
        Vector ahead = stand.getDirection();
        Vector right = new Vector(-ahead.getZ(), 0, ahead.getX());
        int hidden = 0;
        for (double[] part : BODY) {
            Vector way = stand.toVector()
                    .add(right.clone().multiply(part[0]))
                    .add(new Vector(0, part[1], 0))
                    .subtract(eyes.toVector());
            if (world.rayTraceBlocks(eyes, way, way.length(), FluidCollisionMode.NEVER, true) != null) {
                hidden++;
            }
        }
        return hidden;
    }

    /** Farther back than their place, with nothing between the two and the double; null if there is no such place. */
    private Location wide() {
        if (footing.eyes() != null) {
            Footing.Eyes wide = footing.entry().wide();
            return wide == null ? null : clear(wide);
        }
        for (double[] times : WIDER) {
            Location eyes = clear(
                    new Footing.Eyes(usual.behind() * times[0], usual.beside() * times[1], usual.above() + times[2]));
            if (eyes != null && hidden(eyes) <= hidden(place)) {
                return eyes;
            }
        }
        return null;
    }

    /** On which side of the double the eyes are: 1 on the right, -1 on the left. */
    private int side() {
        return usual.beside() >= 0 ? 1 : -1;
    }

    /** A place for the eyes from which they can go to their usual one; null if they cannot be there. */
    private Location clear(Footing.Eyes at) {
        Location eyes = eyes(at);
        Vector way = place.toVector().subtract(eyes.toVector());
        boolean free = room(eyes) > far(at) - 0.01
                && world.rayTraceBlocks(eyes, way, way.length(), FluidCollisionMode.NEVER, true) == null;
        return free ? eyes : null;
    }

    /** How the double comes in from somewhere on land. */
    private Footing.Entry ashore() {
        List<Vector3f> way = Runway.find(this::under, this::seen, side());
        return new Footing.Entry(null, way, way.size() < 2 ? 0 : Math.clamp(THERE - runup(way).lasts, 0, WAITS));
    }

    /** A way in blocks as the {@link Stance} of the double wants it, in pixels. */
    private static Runup runup(List<Vector3f> way) {
        return new Runup(
                way.stream().map(point -> new Vector3f(point).div(Stance.PIXEL)).toList());
    }

    /** Whether nothing hides the double from the eyes that see it come, somewhere on its way. */
    private boolean seen(Vector3f at) {
        Location eyes = wide == null ? place : wide;
        Vector way = around(at.x, at.z).add(new Vector(0, at.y + CHEST, 0)).subtract(eyes.toVector());
        return world.rayTraceBlocks(eyes, way, way.length(), FluidCollisionMode.NEVER, true) == null;
    }

    /** A place on the ground of the double: blocks to its left and ahead. */
    private Vector around(double left, double ahead) {
        Vector way = stand.getDirection();
        return stand.toVector()
                .add(new Vector(way.getZ(), 0, -way.getX()).multiply(left))
                .add(way.multiply(ahead));
    }

    /** See {@link Runway.Ground}. */
    private double under(double left, double ahead, double height) {
        Vector at = around(left, ahead);
        double top = stand.getY() + height + HEADROOM;
        if (!world.isChunkLoaded(at.getBlockX() >> 4, at.getBlockZ() >> 4)) {
            return Double.NaN;
        }
        RayTraceResult ground = world.rayTraceBlocks(
                at.clone().setY(top).toLocation(world),
                new Vector(0, -1, 0),
                2 * HEADROOM,
                FluidCollisionMode.ALWAYS,
                true);
        if (ground == null
                || ground.getHitBlock() == null
                || ground.getHitBlock().isLiquid()
                || ground.getHitPosition().getY() > top - 0.01) {
            return Double.NaN;
        }
        double feet = ground.getHitPosition().getY();
        BoundingBox body = new BoundingBox(
                at.getX() - THIN, feet + 0.1, at.getZ() - THIN, at.getX() + THIN, feet + 1.8, at.getZ() + THIN);
        return world.hasCollisionsIn(body) ? Double.NaN : feet - stand.getY();
    }

    /**
     * The eyes follow what happens: a little to the side where the fish runs, down with it and nearer when it comes up. While it is held
     * they are still, because the angler looks at the tube then, and they see the last pull from beside.
     */
    private void follow() {
        if (lens == null) {
            return;
        }
        Location eyes = place.clone();
        Order order = fight.order();
        if (fight.phase() == Tussle.Phase.JERKS) {
            // Whoever learns to move the mouse to the left does not see the world turn the other way.
            if (!fight.stands() || !order.swings()) {
                eyes.setYaw(eyes.getYaw() - ASIDE * order.x);
            }
            eyes.setPitch(eyes.getPitch() + (order.way() == Order.UP ? DEEPER : 0));
            if (order.way() == Order.DOWN) {
                nearer(eyes);
            }
        } else if (fight.phase() == Tussle.Phase.ANSWERS && order.swings() && fight.grade() != Tussle.Grade.MISSED) {
            eyes.setYaw(eyes.getYaw() + SWEEPS * order.x);
            eyes.setPitch(eyes.getPitch() - SWEEPS * order.y);
        } else if (fight.phase() == Tussle.Phase.LANDS) {
            Location beside = beside();
            if (beside == null) {
                nearer(eyes);
            } else {
                eyes = beside;
            }
        }
        lens.look(eyes, FOLLOWS);
    }

    private void nearer(Location eyes) {
        Vector way = quarry.place().toVector().subtract(eyes.toVector()).normalize();
        eyes.add(way.multiply(NEARER));
    }

    /** From beside the double and the fish; null if something is in the way there. */
    private Location beside() {
        int side = footing.eyes() == null ? side() : footing.side();
        if (side == 0) {
            return null;
        }
        Vector ahead = stand.getDirection();
        Vector right = new Vector(-ahead.getZ(), 0, ahead.getX());
        Vector eyes = stand.toVector()
                .add(ahead.clone().multiply(-SIDE_BEHIND))
                .add(right.multiply(SIDE_BESIDE * side))
                .add(new Vector(0, SIDE_ABOVE, 0));
        Vector middle = stand.toVector().add(ahead.multiply(SIDE_AHEAD)).add(new Vector(0, SIDE_ABOVE, 0));
        for (Vector seen : List.of(stand.toVector().add(new Vector(0, HEAD, 0)), middle)) {
            Vector way = eyes.clone().subtract(seen);
            if (world.rayTraceBlocks(seen.toLocation(world), way, way.length() + 0.4, FluidCollisionMode.NEVER, true)
                    != null) {
                return null;
            }
        }
        Location look = eyes.toLocation(world);
        look.setDirection(middle.subtract(eyes));
        look.setPitch(down(look));
        return look;
    }

    private Location eyes(Footing.Eyes at) {
        Vector ahead = stand.getDirection();
        Vector right = new Vector(-ahead.getZ(), 0, ahead.getX());
        Vector head = stand.toVector().add(new Vector(0, HEAD, 0));
        Vector way =
                ahead.multiply(-at.behind()).add(right.multiply(at.beside())).add(new Vector(0, at.above() - HEAD, 0));
        double free = way.length();
        RayTraceResult wall =
                world.rayTraceBlocks(head.toLocation(world), way, free + 0.4, FluidCollisionMode.NEVER, true);
        if (wall != null) {
            free = Math.max(0.8, wall.getHitPosition().distance(head) - 0.4);
        }
        Location eyes = head.add(way.normalize().multiply(free)).toLocation(world);
        eyes.setYaw(stand.getYaw() - INWARD * (float) Math.signum(at.beside()));
        eyes.setPitch(down(eyes));
        return eyes;
    }

    /** How far down the eyes have to look from there to see the fish and the double. */
    private float down(Location eyes) {
        Vector fish = stand.toVector().add(stand.getDirection().multiply(quarry.away()));
        double far = Math.hypot(fish.getX() - eyes.getX(), fish.getZ() - eyes.getZ());
        return Math.clamp((float) Math.toDegrees(Math.atan2(eyes.getY() - Harbour.SEA, far)) - HIGH, DOWN, STEEPLY);
    }

    /** The keys that are down have changed; even a tap shorter than a tick counts. */
    void listens(Input input) {
        keys.now(
                input.isLeft(),
                input.isRight(),
                input.isForward(),
                input.isBackward(),
                input.isJump() || input.isSneak());
    }

    /** The right button. */
    void reel() {
        reeled = true;
    }

    /** Whether the player sits on the unseen seat of this fight. */
    boolean seats(Entity vehicle) {
        return seat != null && seat.equals(vehicle);
    }

    /** Where the fish leaves the water. */
    Location water() {
        Location at = quarry.place();
        at.setY(Harbour.SEA + 0.95);
        return at;
    }

    /** The eyes of the angler after the fight. */
    Location eyesAfter() {
        return home.clone().add(0, player.getEyeHeight(), 0);
    }

    /** One tick of the fight. */
    Tussle.State fight() {
        if (ticks++ == 0 && fight.stronger() && schooling.knows(Order.HOLD)) {
            say(TussleWords.STRONGER);
        }
        if (pictures && seat != null && sits < HUSH) {
            // The game has just written over the hotbar how one gets up again.
            sits++;
            player.sendActionBar(Component.empty());
        }
        Tussle.Phase before = fight.phase();
        int rung = fight.rung();
        Tussle.State state = fight.tick(hand());
        Tussle.Phase phase = fight.phase();
        if (phase != before) {
            switch (phase) {
                case JERKS -> jerks();
                case ANSWERS -> answered();
                case LANDS -> tired();
                case OPENS, HOLDS -> follow();
            }
        } else if (fight.hit() && phase == Tussle.Phase.JERKS) {
            next();
        }
        if (fight.stumbled() && phase == Tussle.Phase.JERKS) {
            Sounds.wrong(player);
        }
        if (fight.strayed() && phase == Tussle.Phase.JERKS) {
            say(TussleWords.MOUSE);
        }
        if (fight.astray()) {
            say(TussleWords.OTHER_WAY);
        }
        if (phase == Tussle.Phase.HOLDS && fight.reel().begun()) {
            holds(rung);
        }
        if (fight.pulled()) {
            Sounds.yank(player);
            splash(40);
            praise(TussleWords.PULLED, TussleWords.PULL);
            jolt(12, 0, 20, 30);
        }
        quarry.tick(fight);
        move();
        if (state == Tussle.State.FIGHTING) {
            draw();
        }
        return state;
    }

    private Tussle.Hand hand() {
        Input input = player.getCurrentInput();
        listens(input);
        int late = Math.min(6, player.getPing() / 50 + 1);
        List<Order> pressed = new ArrayList<>(keys.taken());
        lifts = input.isJump() || input.isSneak() || input.isForward() || pressed.contains(Order.LAND);
        // In a jerk these keys are answers, and the field stands still.
        swing(late).ifPresent(pressed::add);
        Tussle.Hand hand = new Tussle.Hand(lifts, input.isBackward(), pressed, reeled, late, steers);
        reeled = false;
        return hand;
    }

    /** What the mouse has done since the last tick. */
    private Optional<Order> swing(int late) {
        Location look = player.getLocation();
        double right = 0;
        double up = 0;
        if (blind > 0) {
            blind--;
        } else {
            right = Lens.turn(yaw, look.getYaw());
            up = pitch - look.getPitch();
        }
        yaw = look.getYaw();
        pitch = look.getPitch();
        steers = Math.hypot(right, up) > STIRS;
        // Not while the mouse is just on its way.
        boolean waits = fight.phase() == Tussle.Phase.JERKS && fight.order().swings() && !fight.stands();
        if (out && blind == 0 && !waits && Math.abs(pitch) > STEEP) {
            player.setRotation(yaw, 0);
            blind = late + 3;
        }
        return wrist.moves(right, up);
    }

    /** One tick in which the angler holds the fish. */
    private void holds(int rung) {
        Reel reel = fight.reel();
        for (ReelSounds.Event event : sounds.tick(player, reel, ticks)) {
            Location at = water();
            switch (event) {
                case WARNS -> {
                    if (rod.power == Power.SWIATLO) {
                        world.spawnParticle(Particle.END_ROD, at.add(0, 0.3, 0), 6, 0.2, 0.2, 0.2, 0.05);
                    }
                }
                case FREEZES -> world.spawnParticle(Particle.SNOWFLAKE, at.add(0, 0.2, 0), 30, 0.5, 0.2, 0.5, 0.05);
                case HOLDS -> say(TussleWords.SAVED);
            }
        }
        if (fight.rung() > rung) {
            Sounds.climbs(player, fight.rung());
        }
        if (twin != null) {
            twin.stance().reels(reel.inside());
            twin.stance().wind(reel.inside() ? WINDS : 0);
            twin.stance().trembles(reel.inside() ? reel.nervous() ? 0.3 : 0.12 : 0);
        }
    }

    private void jerks() {
        Sounds.jerks(player, fight.order(), fight.chest());
        splash(20);
        if (twin != null) {
            twin.stance().reels(false);
            twin.stance().trembles(0.45);
        }
        jolt(-9, -fight.order().x * 12, -fight.order().y * 12, 24);
        follow();
    }

    /** One key is done, and another one follows. */
    private void next() {
        Order done = fight.keys().get(fight.key() - 1);
        Sounds.key(player, fight.key());
        schooling.moved(done);
        splash(10);
        jolt(5, done.x * 12, done.y * 12, 14);
        follow();
    }

    /** The angler has answered a jerk, or has not. */
    private void answered() {
        if (twin != null) {
            twin.stance().trembles(0);
        }
        follow();
        if (fight.won()) {
            return;
        }
        if (fight.grade() != Tussle.Grade.MISSED) {
            schooling.moved(fight.order());
        }
        switch (fight.grade()) {
            case PERFECT -> {
                Sounds.perfect(player, fight.rung());
                praise(TussleWords.PERFECT, TussleBar.GOLD);
                splash(26);
                jolt(6, 0, 8, 16);
            }
            case GOOD -> {
                Sounds.good(player);
                say(TussleWords.GOOD);
            }
            case MISSED -> {
                Sounds.missed(player);
                say(
                        !fight.stumbled()
                                ? TussleWords.LATE
                                : fight.order().swings() ? TussleWords.WRONG_WAY : TussleWords.WRONG);
                jolt(-14, 0, -18, 26);
            }
        }
    }

    /** The fish has no strength any more. */
    private void tired() {
        Sounds.tired(player);
        schooling.moved(Order.HOLD);
        schooling.moved(Order.LAND);
        if (twin != null) {
            twin.stance().reels(false);
            twin.stance().trembles(0);
        }
        follow();
    }

    /** The angler has pulled up a chest instead of the fish. */
    void chest(long shells) {
        say(TussleWords.chest(shells));
        fly("+" + shells, TussleBar.GOLD);
        splash(30);
        jolt(6, 0, 10, 16);
    }

    /** Big words below the keys, and what the fish is worth now flies up from the water. */
    private void praise(TussleBar.Line line, int colour) {
        say(line);
        fly("×" + Texts.times(fight.pays()), colour);
    }

    private void fly(String line, int colour) {
        if (praise != null) {
            praise.remove();
        }
        praise = new Praise(game, player, quarry.place().add(0, 0.9, 0), line, colour);
    }

    private void jolt(double lean, double yaw, double pitch, double bend) {
        if (twin != null) {
            twin.stance().jolt(lean, yaw, pitch, bend);
        }
    }

    private void splash(int drops) {
        world.spawnParticle(Particle.SPLASH, water(), drops, 0.5, 0.1, 0.5, 0.1);
    }

    /** A line below the keys for a moment. */
    private void say(TussleBar.Line line) {
        word = line;
        until = ticks + WORD;
    }

    /** The eyes, the double and the line. */
    private void move() {
        if (praise != null && !praise.tick()) {
            praise = null;
        }
        if (lens == null) {
            return;
        }
        lens.tick();
        if (!out && lens.looks()) {
            out = true;
            sit();
            hideHands();
        }
        if (out && ++flies == FARTHER && wide != null) {
            lens.look(place, CLOSER);
            wide = null;
        }
        if (twin == null && lens.out() > SEEN) {
            comes();
        }
        if (twin != null) {
            Vector way = quarry.place().toVector().subtract(stand.toVector());
            double side = Lens.turn(stand.getYaw(), (float) Math.toDegrees(Math.atan2(-way.getX(), way.getZ())));
            boolean runs = twin.stance().runs();
            if (runs) {
                runs();
            } else if (!over) {
                twin.stance().take(Moves.of(fight, side));
            } else if (cheer != null) {
                cheer.tick(twin.stance());
            }
            twin.tick(
                    ticks,
                    quarry.mouth(),
                    footing.now().get().subtract(stand.toVector()),
                    runs || cheer != null && cheer.quick());
        }
        if (!hook.isDead()) {
            // For everybody else the float is where the fish is.
            Vector pull = quarry.mouth()
                    .toVector()
                    .subtract(hook.getLocation().toVector())
                    .multiply(0.3);
            hook.setVelocity(new Vector(
                    Math.clamp(pull.getX(), -0.6, 0.6),
                    Math.clamp(pull.getY(), -0.4, 0.4),
                    Math.clamp(pull.getZ(), -0.6, 0.6)));
        }
    }

    /** The double comes in, as soon as the eyes are far enough out to see that. */
    private void comes() {
        if (entry == null) {
            // Not before the eyes are out of the head: an animal leaps into the seat.
            game.boats().makeWay(player, stand);
            entry = footing.entry() == null ? ashore() : footing.entry();
        }
        if (waits++ < entry.after()) {
            return;
        }
        twin = new Twin(game, player, game.skins().of(player), rod, gold, stand);
        if (entry.way().size() > 1) {
            twin.stance().comes(runup(entry.way()), Moves.RUNS);
        }
    }

    /** The double is on its way: its steps can be heard, and at the end it digs in its heels. */
    private void runs() {
        Stance stance = twin.stance();
        stance.take(stance.brakes() ? Moves.BRAKES : Moves.RUNS);
        BlockData ground = footing.eyes() == null
                ? stand.clone().subtract(0, 0.2, 0).getBlock().getBlockData()
                : Material.OAK_PLANKS.createBlockData();
        if (stance.steps()) {
            Sounds.steps(player, ground, false);
        }
        if (stance.brakes()) {
            if (heels.isEmpty()) {
                Sounds.steps(player, ground, true);
            }
            heels.add(twin.feet());
            if (heels.size() > 1) {
                player.spawnParticle(Particle.BLOCK, heels.remove(), 3, 0.15, 0.03, 0.15, 0.05, ground);
            }
        }
    }

    /** Whoever sits does not walk away with the keys of the fight, and their game tells all of them while it looks through other eyes. */
    private void sit() {
        if (player.isInsideVehicle()) {
            return;
        }
        Entity chair = world.spawn(home, BlockDisplay.class, one -> one.setPersistent(false));
        if (chair.addPassenger(player)) {
            seat = chair;
        } else {
            chair.remove();
        }
    }

    /**
     * The game would draw the hands of the player with the rod and the map over everything. The server itself has the unseen things
     * then: the watchman against cheaters looks at one slot after the other and sends the whole inventory once more when the player
     * was told something else, and the hands would be there again for a moment, every few seconds.
     */
    private void hideHands() {
        PlayerInventory inventory = player.getInventory();
        slot = inventory.getHeldItemSlot();
        held = inventory.getItemInMainHand().clone();
        other = inventory.getItemInOffHand().clone();
        // Everybody else still sees the rod. It has the same name, too: the right button does nothing without one, and
        // the game writes a new name on
        // the screen.
        unseen = held.clone();
        if (game.getServer().isResourcePackRequired() && !unseen.isEmpty()) {
            unseen.editMeta(meta -> meta.setItemModel(Tackle.unseen(rod, gold)));
        }
        inventory.setItemInMainHand(unseen);
        inventory.setItemInOffHand(null);
    }

    private void showHands() {
        if (held == null) {
            return;
        }
        PlayerInventory inventory = player.getInventory();
        // Whatever somebody else has put there meanwhile stays.
        if (unseen.equals(inventory.getItem(slot))) {
            inventory.setItem(slot, held);
        }
        // Whoever has chosen something else has the right thing in the other hand already, see Chart.
        if (inventory.getHeldItemSlot() == slot && inventory.getItemInOffHand().isEmpty()) {
            inventory.setItemInOffHand(other);
        }
        held = null;
    }

    private void draw() {
        if (ticks >= until) {
            word = TussleBar.Line.EMPTY;
        }
        learns();
        if (!pictures) {
            plain();
            return;
        }
        int side = lens == null ? 1 : side();
        Component now = Texts.painted(List.of(
                TussleBar.pictures(fight, side, fish.species().rarity.colour, thumb, ticks - since, ticks),
                (word.words().isEmpty() ? names() : word).layer(side),
                advice().layer()));
        if (!now.equals(shown)) {
            shown = now;
            player.sendTitlePart(TitlePart.SUBTITLE, now);
        }
        if (ticks % AGAIN == 1) {
            // Nothing stands there, but it keeps the line below it on the screen.
            player.sendTitlePart(TitlePart.TITLE, Component.empty());
        }
    }

    /** Whoever learns to hold a fish sees when the space bar has to be down. */
    private void learns() {
        boolean learns = fight.phase() == Tussle.Phase.HOLDS && (!schooling.knows(Order.HOLD) || fight.stands());
        if (!learns) {
            coach.rests();
        }
        Optional<Gestures.Kind> next =
                learns ? Optional.of(coach.says(fight.reel(), waits(), lifts, ticks)) : Optional.empty();
        if (!next.equals(thumb)) {
            thumb = next;
            since = ticks;
        }
    }

    /** Nothing moves before the space bar goes down. */
    private boolean waits() {
        return fight.stands() || fight.sleeps() || !fight.reel().begun();
    }

    /** The picture shows what the hand has to do, and whoever is new to that reads it, too. */
    private TussleBar.Line names() {
        if (thumb.isPresent()) {
            return TussleWords.thumb(thumb.get());
        }
        return fight.phase() == Tussle.Phase.JERKS && fight.order().swings() && isNew(fight.order())
                ? TussleWords.way(fight.order())
                : TussleBar.Line.EMPTY;
    }

    private boolean isNew(Order order) {
        return fight.stands() || !schooling.knows(order);
    }

    /** What to do now, for somebody to whom it is new. */
    private TussleBar.Line advice() {
        return switch (fight.phase()) {
            case OPENS, ANSWERS -> TussleBar.Line.EMPTY;
            case HOLDS ->
                thumb.map(kind -> waits() ? TussleWords.PRESS : TussleWords.holds(kind, fight.reel()))
                        .orElse(TussleBar.Line.EMPTY);
            case JERKS -> {
                Order order = fight.order();
                yield fight.chest()
                        ? TussleWords.chest(order.opposite())
                        : isNew(order) ? TussleWords.jerk(order, fight.keys().size() == 1) : TussleBar.Line.EMPTY;
            }
            case LANDS -> isNew(Order.LAND) ? TussleWords.LAND : TussleBar.Line.EMPTY;
        };
    }

    /** The same for somebody without our pictures: the bar of the easy fish, and the key that waits. */
    private void plain() {
        Texts.bar(player, fight.reel(), fish.species().rarity.colour);
        boolean asks = fight.phase() == Tussle.Phase.JERKS || fight.phase() == Tussle.Phase.LANDS;
        Component now = asks || fight.stands() || fight.sleeps()
                ? Component.text(fight.order().label, TextColor.color(TussleBar.YELLOW), TextDecoration.BOLD)
                : Component.empty();
        // Their bar lies flat, so for them the fish is neither above the field nor below it.
        TussleBar.Line line = thumb.map(TussleWords::thumb).orElseGet(this::advice);
        String below = (word.words().isEmpty() ? line : word).plain();
        if (!now.equals(shown) || !below.equals(said) || ticks % AGAIN == 1) {
            shown = now;
            said = below;
            player.sendTitlePart(TitlePart.SUBTITLE, Component.text(below));
            player.sendTitlePart(TitlePart.TITLE, now);
        }
    }

    /** The fight is over: the eyes fly back into the head. */
    void ends(boolean caught) {
        over = true;
        player.clearTitle();
        player.sendActionBar(Component.empty());
        if (caught) {
            quarry.remove();
        }
        if (twin != null) {
            twin.stance().trembles(0);
            twin.stance().reels(false);
            twin.stance().take(caught ? Moves.WINS : Moves.LOSES);
            twin.tears();
            if (!caught) {
                jolt(20, 0, 24, -40);
            }
        }
        if (lens == null) {
            remove();
            return;
        }
        if (!caught) {
            lost = true;
            stays = STAYS;
            escapes();
            return;
        }
        trophy = trophy();
        if (trophy != null) {
            return;
        }
        goesBack();
        if (lens.gone()) {
            remove();
        }
    }

    /** The picture with the fish, or null if there is no room for it in front of the double. */
    private FishShow.Trophy trophy() {
        if (!lens.looks() || twin == null || !footing.front()) {
            return null;
        }
        // On the side where the eyes already are, or they would fly through the double.
        int side = side();
        FishSize size = FishSize.of(fish.species().id());
        double scale = fish.size();
        double heavy = Math.clamp((size.ahead() * scale - LIGHT) / (HEAVY - LIGHT), 0, 1);
        double up = scale
                * (fish.species().flat
                        ? size.up() * Math.cos(FishShow.FLAT) + size.aside() * Math.sin(FishShow.FLAT)
                        : size.up());
        // The hand holds the end of its tail, but a tall one would lie on the deck then.
        double beside = Cheer.PALM * Stance.PIXEL + size.back() * scale;
        double middle = Math.max(FISH_ABOVE + up, Cheer.lifted(heavy) * Stance.PIXEL - size.under() * scale);
        palm = Math.min(Cheer.HIGHEST, (middle + size.under() * scale) / Stance.PIXEL);
        // A large fish needs more room to both sides and above; the eyes go back and up until they see all of it.
        double above = FRONT_ABOVE + Math.max(0, middle - LOW) * RISES;
        double wide = (size.ahead() * scale + CARD) / WIDE;
        // What is nearer than the middle of a thick fish looks higher.
        double tall = (middle + up + SKY - above) / TALL + size.aside() * scale * NEAR;
        double front = FISH_AHEAD + Math.max(FRONT, Math.max(wide, tall));
        Location eyes = before(front, side * (beside + FRONT_BESIDE), above);
        Location stage = before(FISH_AHEAD, side * beside, middle);
        Location card = before(FISH_AHEAD, side * beside * 2.2, CARD_ABOVE);
        for (Location seen : List.of(before(0, 0, HEAD), stage, card)) {
            Vector way = seen.toVector().subtract(eyes.toVector());
            if (world.rayTraceBlocks(eyes, way, way.length(), FluidCollisionMode.ALWAYS, true) != null) {
                return null;
            }
        }
        eyes.setYaw(stand.getYaw() + 180);
        eyes.setPitch(0);
        return new FishShow.Trophy(eyes, stage, -side, ENJOYS + LONGER * fight.tough(), false, heavy);
    }

    /** A place in front of the double: blocks ahead, to its right and up. */
    private Location before(double ahead, double beside, double above) {
        Vector way = stand.getDirection();
        Vector right = new Vector(-way.getZ(), 0, way.getX());
        return footing.now()
                .get()
                .add(way.multiply(ahead))
                .add(right.multiply(beside))
                .add(new Vector(0, above, 0))
                .toLocation(world);
    }

    /** Where the fish has to be shown so that the eyes of the angler see it; null: in front of their head. */
    FishShow.Trophy shows() {
        return trophy;
    }

    /**
     * The fish is on its way to the double.
     *
     * @param ticks until it is there
     */
    void celebrates(int ticks) {
        won = 0;
        arrives = ticks;
        cheer = new Cheer(-trophy.side(), trophy.heavy(), palm, ticks - LATE);
    }

    /** One tick of the picture with the fish; false when it is over or the player wants to go on. */
    private boolean poses() {
        won++;
        if (won == Math.max(1, arrives - AROUND)) {
            lens.look(trophy.eyes(), AROUND);
        }
        Input input = player.getCurrentInput();
        boolean busy = input.isJump()
                || input.isSneak()
                || input.isForward()
                || input.isBackward()
                || input.isLeft()
                || input.isRight();
        idle |= !busy;
        return won < arrives + trophy.shown() && !(idle && busy);
    }

    /** What one reads when the fish is gone. */
    private void escapes() {
        TussleBar.Line line = fight.stronger() ? TussleWords.TOO_STRONG : TussleWords.GONE;
        player.sendTitlePart(
                TitlePart.TIMES,
                Title.Times.times(Duration.ZERO, Duration.ofMillis(STAYS * 50 + 400), Duration.ofMillis(300)));
        player.sendTitlePart(
                TitlePart.SUBTITLE, pictures ? Texts.painted(List.of(line.layer())) : Component.text(line.plain()));
        player.sendTitlePart(TitlePart.TITLE, Component.empty());
    }

    /** After the fight; false when everything is as it was. */
    boolean tick() {
        ticks++;
        if (lens == null || lens.gone()) {
            remove();
            return false;
        }
        if (stays > 0 && --stays == 0) {
            goesBack();
        }
        if (lost) {
            quarry.flees();
        }
        if (trophy != null && !poses()) {
            // A cut: nobody likes to be turned around that fast.
            remove();
            return false;
        }
        move();
        if (twin != null && trophy == null && stays == 0 && lens.out() < GONE) {
            twin.remove();
            twin = null;
        }
        return true;
    }

    /** The eyes fly back into the head, and whoever sits there makes room. */
    private void goesBack() {
        lens.back(BACK, this::head);
        game.boats().settleDown(player, false);
    }

    /** Where their head is as soon as everything is over, see {@link #remove}: the picture must not jump then. */
    private Location head() {
        Location head = seat == null ? player.getLocation() : home.clone();
        head.setYaw(home.getYaw());
        head.setPitch(home.getPitch());
        return head;
    }

    /** Everything is as it was before, at once. */
    void remove() {
        quarry.remove();
        game.boats().settleDown(player, true);
        showHands();
        if (twin != null) {
            twin.remove();
            twin = null;
        }
        if (praise != null) {
            praise.remove();
            praise = null;
        }
        if (seat != null) {
            Entity chair = seat;
            seat = null;
            chair.eject();
            chair.remove();
            if (player.isOnline() && player.getWorld().equals(world)) {
                player.teleport(home);
            }
        } else if (out && player.isOnline()) {
            player.setRotation(home.getYaw(), home.getPitch());
        }
        if (lens == null) {
            return;
        }
        lens.remove();
        if (out && player.isOnline()) {
            player.updateInventory();
        }
        out = false;
        Hands.on(player, hands);
        game.panel().away(player, Panel.Sight.FIGHT, false);
        game.occasions().quiet(player, false);
        if (!hook.isDead()) {
            player.showEntity(game, hook);
            hook.getPassengers().forEach(bob -> player.showEntity(game, bob));
        }
    }
}
