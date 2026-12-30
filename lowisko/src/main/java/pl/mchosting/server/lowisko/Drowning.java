package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.text.Component;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Waters that are too hard for a boat take it, see {@link Peril}: words and cracks on the way there, the shadow of something big that comes
 * nearer, its leap across the bow, the wave, the dark, and at last the pier of the nearest port, to which the fishermen have brought the boat.
 * Nobody loses it. {@link Sinking} and {@link Ambush} know the numbers.
 */
final class Drowning {

    /** Its shadow is there from this part of the way on, see {@link Peril#near}, and gone again when it is less than that. */
    private static final double SHOWS = 0.3;

    private static final double HIDES = 0.12;

    /** Ticks between two poses of the shadow and of the fish itself. */
    private static final int SLOW = 4;

    private static final int BEAT = 2;

    /** What everybody sees who has water over their eyes for too long. */
    private static final int DEEP = 0x06121F;

    private static final String BUBBLES = "<#8fe9ff>Bul, bul, bul...";

    static final String TURN = "<white>Zawróć, bo zatoniesz!";

    static final String PHEW = "<#8fe9ff><b>Uff, było blisko!";

    /** Ticks after which the scene is over, whether the land at the pier is there or not. */
    private static final int PATIENCE = 60;

    /** Blocks around the pier that have to be there before anybody comes. */
    private static final int AROUND = 48;

    /** Ticks on the pier until the dark goes, at the least and at the most, how long that takes, and how long they drip. */
    private static final int LEAST = 8;

    private static final int MOST = 80;
    private static final int LIFTS = 12;
    private static final int DRIPS = 70;

    /** Ticks in which big letters go away. */
    private static final int FADES = 8;

    /** Chunks around somebody that their game has to have by then. */
    private static final int SIGHT = 2;

    /** Pieces that the wave throws up. */
    private static final int DEBRIS = 10;

    /** One of them: where it floats, how high it flies and how it lies in the end. */
    private record Piece(BlockDisplay display, double x, double z, float high, Vector3f size, Quaternionf lies) {}

    /** What happens to one boat. */
    private static final class Act {
        private final Water water;
        private final int side;
        private final List<Piece> debris = new ArrayList<>();
        private Ambush ambush;
        private GiantBody shade;
        private GiantBody body;
        private double beat;
        private Island port;

        /** The land at the pier is loaded. */
        private boolean ready;

        /** The captain has steered there: for the first time in these waters, or the sea takes a part of their fish. */
        private boolean first;

        private boolean takes;

        private Act(Water water, int side) {
            this.water = water;
            this.side = side;
        }

        private void clear() {
            if (shade != null) {
                shade.remove();
                shade = null;
            }
            if (body != null) {
                body.remove();
                body = null;
            }
            debris.forEach(piece -> piece.display.remove());
            debris.clear();
        }
    }

    /** Somebody who has just come to a pier like that. */
    private static final class Rescue {
        private final Water water;
        private final boolean captain;

        /** Fish the sea has taken from them. */
        private final int lost;

        /** It was the first time in these waters, and it has not taken any. */
        private final boolean spared;

        private int clock;
        private int lifted;

        private Rescue(Water water, boolean captain, int lost, boolean spared) {
            this.water = water;
            this.captain = captain;
            this.lost = lost;
            this.spared = spared;
        }
    }

    private final LowiskoPlugin game;
    private final Boats boats;
    private final World world;
    private final Hull.Land land;

    /** By the owner of the boat. */
    private final Map<UUID, Act> acts = new HashMap<>();

    private final Map<UUID, Rescue> rescued = new HashMap<>();

    /** Who reads big letters about it, and for how many ticks yet. The board of the game would lie behind them. */
    private final Map<UUID, Integer> reads = new HashMap<>();

    Drowning(LowiskoPlugin game, Boats boats, World world, Hull.Land land) {
        this.game = game;
        this.boats = boats;
        this.world = world;
        this.land = land;
    }

    // ---------------------------------------------------------------- on the way there

    /**
     * For every tick of a boat on the open sea.
     *
     * @param steers who steers it, its captain or one of the crew
     * @param helm where to; {@link Hull.Helm#NONE} while somebody fishes
     */
    void watch(Vessel vessel, List<Player> crew, Player steers, Hull.Helm helm) {
        Peril.Turn turn = vessel.peril.tick(vessel.hull, helm, vessel.boat);
        switch (turn) {
            case AHEAD -> warns(vessel, steers);
            case CRACKS -> cracks(vessel, crew, steers);
            case NOTHING, SINKS -> {}
        }
        double near = turn == Peril.Turn.SINKS ? 1 : vessel.peril.near();
        Act act = acts.get(vessel.owner);
        if (act == null && near >= SHOWS) {
            act = new Act(Sea.zone(vessel.hull.x(), vessel.hull.z()).water, side(vessel));
            acts.put(vessel.owner, act);
        }
        if (act == null) {
            return;
        }
        if (near < HIDES) {
            // The captain has thought better of it.
            acts.remove(vessel.owner);
            act.clear();
            return;
        }
        prowls(vessel, act, (near - HIDES) / (1 - HIDES));
        if (turn == Peril.Turn.SINKS) {
            begins(vessel, crew, act, steers);
        }
    }

    private void warns(Vessel vessel, Player steers) {
        Water water = water(vessel);
        boolean has = game.journal(steers)
                .filter(journal -> journal.boats.stream().anyMatch(boat -> boat.sails(water)))
                .isPresent();
        Sounds.beware(steers);
        writes(steers, water.says(water.hard + "!"), helps(water, has), 80);
    }

    private void writes(Player player, String above, String below, int ticks) {
        game.cheers().word(player, above, below, ticks);
        reads.put(player.getUniqueId(), ticks + FADES);
        game.panel().away(player, Panel.Sight.WAVES, true);
    }

    /** @param has whether they own a boat for these waters */
    static String helps(Water water, boolean has) {
        return "<yellow>Zawróć!</yellow> <white>"
                + (has ? "Weź mocniejszą łódkę" : "Tu da radę dopiero <#ffd36b>" + Edge.helps(water).label);
    }

    /** The waters a boat comes to if it sails on: those of the island it is nearest to. */
    private static Water water(Vessel vessel) {
        Hull hull = vessel.hull;
        for (int way = 0; way <= Peril.AHEAD * 2; way += 5) {
            Water water = Sea.zone(hull.x() + hull.aheadX() * way, hull.z() + hull.aheadZ() * way).water;
            if (!vessel.boat.sails(water)) {
                return water;
            }
        }
        return Sea.zone(hull.x(), hull.z()).water;
    }

    private void cracks(Vessel vessel, List<Player> crew, Player steers) {
        Water water = Sea.zone(vessel.hull.x(), vessel.hull.z()).water;
        double near = vessel.peril.near();
        vessel.jolt();
        Location bow = vessel.at(0, 0, vessel.look.length() / 2);
        bow.setY(Vessel.WATER + 0.15);
        double wide = vessel.look.width() / 2;
        switch (water) {
            case ICE -> {
                world.playSound(bow, Sound.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 1.3f, (float) (0.8 - near * 0.4));
                world.playSound(bow, Sound.ENTITY_PLAYER_HURT_FREEZE, SoundCategory.PLAYERS, 0.5f, 0.6f);
                world.spawnParticle(
                        Particle.BLOCK, bow, 50, wide, 0.15, wide, 0.1, Material.PACKED_ICE.createBlockData(), true);
            }
            case HOT -> {
                world.playSound(bow, Sound.BLOCK_LAVA_POP, SoundCategory.PLAYERS, 1.3f, 0.6f);
                world.playSound(bow, Sound.BLOCK_FIRE_EXTINGUISH, SoundCategory.PLAYERS, 0.5f, 0.6f);
                world.spawnParticle(Particle.LAVA, bow, 10, wide, 0.1, wide, 0, null, true);
                world.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, bow, 8, wide, 0.1, wide, 0.02, null, true);
            }
            case STORM, CALM -> {
                world.playSound(bow, Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, SoundCategory.PLAYERS, 1, 0.6f);
                world.playSound(bow, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.PLAYERS, 0.5f, 1.2f);
                world.spawnParticle(Particle.CLOUD, bow, 20, wide, 0.2, wide, 0.12, null, true);
            }
        }
        world.spawnParticle(Particle.SPLASH, bow, 80, wide, 0.2, wide, 0.2, null, true);
        for (Player rider : crew) {
            Sounds.deep(rider, near);
            if (near < 0.1) {
                writes(rider, water.says(water.cracks), rider.equals(steers) ? TURN : "", Peril.DARING);
            }
        }
    }

    /** From which side it comes: there has to be free water where it leaps. */
    private int side(Vessel vessel) {
        Water water = Sea.zone(vessel.hull.x(), vessel.hull.z()).water;
        int first = ThreadLocalRandom.current().nextBoolean() ? 1 : -1;
        return blocked(vessel, water, first) <= blocked(vessel, water, -first) ? first : -first;
    }

    private int blocked(Vessel vessel, Water water, int side) {
        Ambush ambush = Ambush.of(vessel.hull, vessel.look.length(), water, side);
        int count = 0;
        for (int part = 0; part <= 10; part++) {
            GiantRig.Pose comes = ambush.comes(part / 10.0, 0);
            GiantRig.Pose leaps = ambush.leaps(Ambush.LEAP * part / 10, 0);
            count += land(comes) + land(leaps) * 3;
        }
        return count;
    }

    private int land(GiantRig.Pose pose) {
        return land.at((int) Math.floor(pose.x()), (int) Math.floor(pose.z())) ? 1 : 0;
    }

    /** @param part of its way to where it leaps, from 0 to 1 */
    private void prowls(Vessel vessel, Act act, double part) {
        act.ambush = Ambush.of(vessel.hull, vessel.look.length(), act.water, act.side);
        act.beat += 0.25;
        if (act.shade == null) {
            act.shade = new GiantBody(
                    game,
                    world,
                    act.ambush.giant(),
                    act.ambush.comes(part, act.beat),
                    GiantBody.Look.SHADOW,
                    game.night(vessel.hull.x(), vessel.hull.z()));
        } else if (vessel.age() % SLOW == 0) {
            act.shade.pose(act.ambush.comes(part, act.beat), SLOW);
        }
    }

    // ---------------------------------------------------------------- the scene

    private void begins(Vessel vessel, List<Player> crew, Act act, Player steers) {
        Player captain = vessel.captain().orElseThrow();
        Journal journal = game.journal(captain).orElseThrow();
        vessel.sinks(Sinking.of(vessel.look, act.side > 0));
        // Somebody of the crew who steers there must not cost the captain any fish.
        act.first = steers.equals(captain) && journal.told.add(Hint.sunk(act.water));
        act.takes = steers.equals(captain) && !act.first;
        act.port = Ports.harbour(journal, vessel.boat, vessel.hull.x(), vessel.hull.z());
        Isle.Dock pier = Ports.pier(act.port);
        game.kept().around(pier.x(), pier.z(), AROUND, () -> act.ready = true);
        for (Player rider : crew) {
            rider.closeInventory();
            // Nothing is written before their eyes now.
            rider.clearTitle();
            rider.sendActionBar(Component.empty());
            reads.remove(rider.getUniqueId());
            game.panel().away(rider, Panel.Sight.WAVES, true);
            game.cheers().hush(rider, Sinking.GONE + PATIENCE + MOST);
        }
    }

    /** For every tick of a boat that goes down, after it has moved. */
    void tick(Vessel vessel, List<Player> crew) {
        Act act = acts.get(vessel.owner);
        int age = vessel.sinking.age();
        act.beat += 0.3;
        leaps(act, age);
        if (age == Sinking.CRASH) {
            wave(vessel, act, crew);
        }
        if (age > Sinking.CRASH) {
            goesDown(vessel, act, crew, age);
        }
        if (age == Sinking.DARK) {
            crew.forEach(rider -> Texts.curtain(rider, DEEP, BUBBLES, Sinking.GONE - Sinking.DARK - 2, 100, 10));
        }
        if (age >= Sinking.GONE && (act.ready || age >= Sinking.GONE + PATIENCE)) {
            ends(vessel, act, crew);
        }
    }

    private void leaps(Act act, int age) {
        if (age > Ambush.END) {
            return;
        }
        GiantRig.Pose pose = act.ambush.leaps(age, act.beat);
        Location at = new Location(world, pose.x(), Beast.SURFACE, pose.z());
        double length = act.ambush.giant().length;
        if (act.body == null) {
            act.body = new GiantBody(
                    game, world, act.ambush.giant(), pose, GiantBody.Look.BRIGHT, game.night(pose.x(), pose.z()));
            Sounds.roars(world, at, length);
        } else if (age % BEAT == 0) {
            act.body.pose(pose, BEAT);
        }
        if (act.shade != null && age % SLOW == 0) {
            act.shade.pose(pose, SLOW);
        }
        if (age == BEAT) {
            Beast.foam(world, at, length, 2);
            Sounds.leap(world, at, length);
        } else if (age < Sinking.CRASH && age % 2 == 0) {
            // Water runs off it.
            at.setY(pose.y());
            world.spawnParticle(
                    Particle.FALLING_WATER,
                    at,
                    (int) (6 + length * 2),
                    length * 0.25,
                    0.4,
                    length * 0.25,
                    0,
                    null,
                    true);
        }
        if (age == Ambush.END) {
            act.body.remove();
            act.body = null;
            act.shade.remove();
            act.shade = null;
        }
    }

    /** It falls into the water beside the bow, and everything there flies through the air. */
    private void wave(Vessel vessel, Act act, List<Player> crew) {
        double[] to = act.ambush.to();
        Location at = new Location(world, to[0], Beast.SURFACE, to[1]);
        double length = act.ambush.giant().length;
        Beast.splash(world, at, length);
        Sounds.crash(world, at, length);
        Location middle = vessel.middle();
        world.playSound(middle, Sound.ENTITY_ZOMBIE_BREAK_WOODEN_DOOR, SoundCategory.PLAYERS, 0.6f, 0.7f);
        world.spawnParticle(Particle.CLOUD, middle.clone().add(0, 0.6, 0), 60, 1.6, 0.5, 1.6, 0.15, null, true);
        crew.forEach(rider -> rider.sendHurtAnimation(act.side * 90));
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Material[] kinds = debris(act.water);
        for (int i = 0; i < DEBRIS; i++) {
            // Around the boat, and most of it where the captain looks.
            double angle = (random.nextDouble() - 0.5) * Math.PI * 1.3;
            double far = vessel.look.length() / 2 + random.nextDouble(1, 4.5);
            Hull hull = vessel.hull;
            double x = hull.x() + (hull.aheadX() * Math.cos(angle) + hull.rightX() * Math.sin(angle)) * far;
            double z = hull.z() + (hull.aheadZ() * Math.cos(angle) + hull.rightZ() * Math.sin(angle)) * far;
            float wide = random.nextFloat(0.6f, 1.5f);
            Vector3f size =
                    new Vector3f(wide, wide * random.nextFloat(0.25f, 0.55f), wide * random.nextFloat(0.6f, 1.1f));
            Quaternionf lies = new Quaternionf()
                    .rotateY(random.nextFloat() * 6)
                    .rotateX(random.nextFloat(-0.35f, 0.35f))
                    .rotateZ(random.nextFloat(-0.35f, 0.35f));
            Material kind = kinds[random.nextInt(kinds.length)];
            BlockDisplay display = world.spawn(new Location(world, x, Vessel.WATER, z), BlockDisplay.class, thing -> {
                thing.setPersistent(false);
                thing.setBlock(kind.createBlockData());
                thing.setTransformation(lies(size, lies, -1.6f));
            });
            act.debris.add(new Piece(display, x, z, random.nextFloat(1, 3.4f), size, lies));
        }
    }

    private static Material[] debris(Water water) {
        return switch (water) {
            case ICE -> new Material[] {Material.PACKED_ICE, Material.BLUE_ICE, Material.SNOW_BLOCK};
            case HOT -> new Material[] {Material.MAGMA_BLOCK, Material.BLACKSTONE, Material.BASALT};
            case STORM, CALM -> new Material[] {Material.SPRUCE_PLANKS, Material.DARK_OAK_PLANKS, Material.BARREL};
        };
    }

    /** Around the middle of the piece, so high over the water. */
    private static Transformation lies(Vector3f size, Quaternionf turned, float up) {
        Vector3f corner = turned.transform(new Vector3f(size).mul(-0.5f)).add(0, up, 0);
        return new Transformation(corner, new Quaternionf(turned), new Vector3f(size), new Quaternionf());
    }

    private void goesDown(Vessel vessel, Act act, List<Player> crew, int age) {
        int since = age - Sinking.CRASH;
        for (Piece piece : act.debris) {
            // Up in one go, and then down until it floats.
            if (since == 1 || since == 9) {
                piece.display.setInterpolationDelay(0);
                piece.display.setInterpolationDuration(since == 1 ? 8 : 11);
                piece.display.setTransformation(
                        since == 1
                                ? lies(
                                        piece.size,
                                        new Quaternionf(piece.lies).rotateX(2).rotateZ(1),
                                        piece.high)
                                : lies(piece.size, piece.lies, 0));
            }
        }
        if (since % 2 == 0) {
            double half = vessel.look.length() / 2;
            double wide = vessel.look.width() / 2;
            ThreadLocalRandom random = ThreadLocalRandom.current();
            Location foam = vessel.at(random.nextDouble(-wide, wide), 0, random.nextDouble(-half, half));
            foam.setY(Vessel.WATER + 0.1);
            world.spawnParticle(Particle.SPLASH, foam, 24, 0.8, 0.1, 0.8, 0.2, null, true);
            world.spawnParticle(Particle.CLOUD, foam, 3, 0.8, 0.05, 0.8, 0.04, null, true);
            foam.setY(Vessel.WATER - 1);
            world.spawnParticle(Particle.BUBBLE_COLUMN_UP, foam, 12, 1, 0.8, 1, 0.1, null, true);
        }
        if (since % 12 == 6) {
            world.playSound(
                    vessel.middle(),
                    Sound.BLOCK_BUBBLE_COLUMN_WHIRLPOOL_INSIDE,
                    SoundCategory.PLAYERS,
                    0.9f,
                    0.9f - since * 0.006f);
        }
        double left = 1 - since / (double) (Sinking.GONE - Sinking.CRASH);
        for (Player rider : crew) {
            if (rider.isUnderWater()) {
                rider.setRemainingAir((int) Math.max(1, rider.getMaximumAir() * left));
            }
            if (since == 22) {
                rider.playSound(rider, Sound.AMBIENT_UNDERWATER_ENTER, SoundCategory.PLAYERS, 1, 0.8f);
            }
        }
    }

    private void ends(Vessel vessel, Act act, List<Player> crew) {
        acts.remove(vessel.owner);
        act.clear();
        Player captain = vessel.captain().orElse(null);
        int lost = captain != null && act.takes ? boats.washes(captain) : 0;
        boats.salvage(vessel, act.port);
        for (Player rider : crew) {
            rider.setRemainingAir(rider.getMaximumAir());
            boolean owner = rider.equals(captain);
            rescued.put(rider.getUniqueId(), new Rescue(act.water, owner, owner ? lost : 0, owner && act.first));
        }
    }

    // ---------------------------------------------------------------- on the pier

    /** For every tick of everybody. */
    void tick(Player player, Journal journal) {
        Integer left = reads.computeIfPresent(player.getUniqueId(), (id, ticks) -> ticks - 1);
        if (left != null && left <= 0) {
            reads.remove(player.getUniqueId());
            game.panel().away(player, Panel.Sight.WAVES, false);
        }
        Rescue rescue = rescued.get(player.getUniqueId());
        if (rescue == null) {
            return;
        }
        rescue.clock++;
        if (rescue.lifted == 0) {
            if (rescue.clock >= LEAST && sees(player) || rescue.clock >= MOST) {
                rescue.lifted = rescue.clock;
                Texts.curtain(player, DEEP, "", 0, 0, LIFTS);
                player.playSound(player, Sound.AMBIENT_UNDERWATER_EXIT, SoundCategory.PLAYERS, 1, 0.9f);
                player.playSound(player, Sound.ENTITY_PLAYER_SPLASH, SoundCategory.PLAYERS, 0.7f, 0.8f);
            } else if (rescue.clock % 20 == 1) {
                Texts.curtain(player, DEEP, BUBBLES, 0, 60, 10);
            }
            return;
        }
        int since = rescue.clock - rescue.lifted;
        if (since % 2 == 0) {
            // From below the eyes: a drop right before them is a blue square as big as a hand.
            Location body = player.getLocation().add(0, 0.6, 0);
            world.spawnParticle(Particle.FALLING_WATER, body, 5, 0.22, 0.18, 0.22, 0);
        }
        if (since == LIFTS) {
            speaks(player, journal, rescue);
        }
        if (since >= DRIPS) {
            rescued.remove(player.getUniqueId());
        }
    }

    /** Whether the game of a player has the land around them. */
    private static boolean sees(Player player) {
        Location at = player.getLocation();
        for (int x = -SIGHT; x <= SIGHT; x++) {
            for (int z = -SIGHT; z <= SIGHT; z++) {
                if (!player.getSentChunkKeys()
                        .contains(Chunk.getChunkKey((at.getBlockX() >> 4) + x, (at.getBlockZ() >> 4) + z))) {
                    return false;
                }
            }
        }
        return true;
    }

    private void speaks(Player player, Journal journal, Rescue rescue) {
        writes(
                player,
                PHEW,
                rescue.captain ? "<white>Rybacy wyłowili Twoją łódkę" : "<white>Rybacy wyłowili całą załogę",
                80);
        if (!rescue.captain) {
            return;
        }
        Water water = rescue.water;
        Boat own = journal.boats.stream()
                .filter(boat -> boat.sails(water))
                .findFirst()
                .orElse(null);
        Boat helps = own != null ? own : Edge.helps(water);
        player.sendMessage(Texts.text("<#8fe9ff>⚓ <white>Na " + water.label + " "
                + (own != null
                        ? "weź mocniejszą łódkę: <#ffd36b>" + helps.label
                                + "</#ffd36b>. Zmienisz ją w ekwipunku (klawisz E)."
                        : "potrzebujesz mocniejszej łódki: <#ffd36b>" + helps.label + "</#ffd36b> u szkutnika, "
                                + Words.shells(helps.price) + ".")));
        if (rescue.lost > 0) {
            player.sendMessage(Texts.text("<#8fe9ff>⚓ <white>Fale zabrały " + rescue.lost + " "
                    + Words.form(rescue.lost, "rybę", "ryby", "ryb") + ", "
                    + (rescue.lost == 1 ? "najtańszą" : "te najtańsze") + ". Resztę sprzedasz rybakowi."));
        } else if (rescue.spared && !journal.net.isEmpty()) {
            player.sendMessage(Texts.text(
                    "<#8fe9ff>⚓ <white>Tym razem wszystkie ryby zostały z Tobą. Następnym razem fale zabiorą część."));
        }
    }

    // ---------------------------------------------------------------- when somebody goes

    /** A boat is taken out of the world. */
    void forget(Vessel vessel) {
        Act act = acts.remove(vessel.owner);
        if (act == null) {
            return;
        }
        act.clear();
        if (vessel.sinking.on()) {
            for (Player rider : vessel.crew()) {
                rider.clearTitle();
                rider.setRemainingAir(rider.getMaximumAir());
                game.panel().away(rider, Panel.Sight.WAVES, false);
            }
        }
    }

    void leave(Player player) {
        rescued.remove(player.getUniqueId());
        reads.remove(player.getUniqueId());
    }

    void close() {
        acts.values().forEach(Act::clear);
        acts.clear();
    }
}
