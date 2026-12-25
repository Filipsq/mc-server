package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.CAMP;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.DuelFight.Fall;
import pl.mchosting.server.legendy.WarlordFight.Act;
import pl.mchosting.server.legendy.WarlordFight.Boulder;
import pl.mchosting.server.legendy.WarlordFight.Drum;
import pl.mchosting.server.legendy.WarlordFight.Trunk;

/**
 * What there is in the war camp besides the king himself: the trunks that stop him and come down, his drums and those who
 * beat them, the catapults and what they throw, his bombs, the wall of shields before his throne and the goblins who watch
 * all of it. The models are made by {@code resourcepack/legendy_camp.py}.
 */
final class WarlordProps extends DuelProps {
    /** What the models are called after {@code camp_}. */
    static final List<String> MODELS = List.of(
            "drum",
            "wreck",
            "drummer_a",
            "drummer_b",
            "fan1_a",
            "fan1_b",
            "fan2_a",
            "fan2_b",
            "fan3_a",
            "fan3_b",
            "runt_a",
            "runt_b",
            "guard",
            "shield",
            "catapult",
            "arm",
            "rock",
            "bomb",
            "spark",
            "beam",
            "trunk0",
            "trunk1",
            "trunk2",
            "trunk3",
            "log",
            "wave");

    /** The dust of the yard. */
    static final int DUST = 0xd9bd90;

    private static final int PLAIN = 0xffffff, GOLD = RigBoss.OPEN, RED = 0xff3b30;
    /** Blocks to a side of a model that is one block large. */
    private static final float DRUM = 1.71f,
            GOBLIN = 1.5f,
            FAN = 1.55f,
            ENGINE = 1.7f,
            ROCK = 2.2f,
            GREAT = 4.4f,
            BOMB = 1.2f;
    /** The same for what is made of real blocks, for splinters and for what belongs to the king. */
    private static final float WOOD = 4, SPLINTER = 1.5f, CROWN = 2.35f;

    private final WarlordFight fight;
    /** Where his left hand is, from which the bombs fly, and the spot over his head round which stars go when he is dazed. */
    Vector3f hand = new Vector3f(), brow = new Vector3f();

    private final List<Timber> trunks = new ArrayList<>();
    private final List<Engine> engines = new ArrayList<>();
    private final List<Fan> crowd = new ArrayList<>();
    private final List<Guard> guards = new ArrayList<>();
    private final List<Flight> flights = new ArrayList<>();
    private final Map<Drum, Kettle> drums = new IdentityHashMap<>();
    private final Map<Fall, Bomb> bombs = new IdentityHashMap<>();
    /** Boulders that are in the air or have come down. */
    private final Set<Boulder> thrown = Collections.newSetFromMap(new IdentityHashMap<>());

    private final List<ItemDisplay> stars = new ArrayList<>(), fires = new ArrayList<>();
    /** What shrinks away, and the tick in which it begins to; what is as good as gone, and when it is taken away. */
    private final Map<ItemDisplay, Integer> lying = new IdentityHashMap<>(), leaving = new IdentityHashMap<>();
    /** The ring that goes with him while he whirls, and the dust in it. */
    private ItemDisplay reach, whirl;
    /** Until when the crowd is wild, and when it is heard again. */
    private int cheers, shouts;

    /** @param middle the middle of the arena, on the floor */
    WarlordProps(Location middle, WarlordFight fight) {
        super(middle, fight);
        this.fight = fight;
        for (int i = 0; i < Lair.TRUNKS.length; i++) trunks.add(new Timber(i));
        for (int[] at : CampLair.CATAPULTS) engines.add(new Engine(at[0], at[1]));
        double[][] spots = CampLair.crowd();
        for (int i = 0; i < spots.length; i++) crowd.add(new Fan(1 + i % 3, spots[i]));
        for (int i = -3; i <= 3; i++) guards.add(new Guard(i));
    }

    @Override
    void follow() {
        trunks.forEach(Timber::step);
        rings("camp_wave", 1.05f, Particle.DUST_PLUME);
        drums();
        boulders();
        bombs();
        whirls();
        stars();
        burns();
        boolean walled = walled();
        guards.forEach(guard -> guard.step(walled));
        lives();
    }

    /** What goes on also when he has fallen. */
    private void lives() {
        List<Flight> down = flights.stream().filter(Flight::over).toList();
        flights.removeAll(down);
        down.forEach(Flight::lands);
        engines.forEach(Engine::step);
        crowd.forEach(Fan::step);
        lying.entrySet().removeIf(entry -> {
            if (clock < entry.getValue()) return false;
            shrinks(entry.getKey());
            return true;
        });
        leaving.entrySet().removeIf(entry -> {
            if (clock < entry.getValue()) return false;
            entry.getKey().remove();
            return true;
        });
    }

    // ---------------------------------------------------------------- models that are held any way

    private static double some(double most) {
        return most * (2 * Math.random() - 1);
    }

    /** How a model is held; {@code turn} is the way it is turned seen from the way it was drawn. */
    private static Transformation held(Vector3f at, Quaternionf turn, float size) {
        // An item display draws its item turned half a circle.
        return new Transformation(
                at, new Quaternionf(turn).rotateY((float) Math.PI), new Vector3f(size), new Quaternionf());
    }

    private static Quaternionf facing(double yaw) {
        return new Quaternionf().rotateY((float) yaw);
    }

    private ItemDisplay model(String name, Transformation first) {
        return model(name, middle, first);
    }

    private ItemDisplay model(String name, Location foot, Transformation first) {
        return world.spawn(foot, ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(item(name));
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTransformation(first);
        });
    }

    private ItemDisplay paint(String shape, int color, double x, double y, double z, Transformation how) {
        return world.spawn(at(x, y, z), ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(WeaponItems.shape(shape, color));
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTransformation(how);
        });
    }

    /** It becomes smaller until nothing is left of it. */
    private void shrinks(ItemDisplay display) {
        Transformation was = display.getTransformation();
        glide(
                display,
                new Transformation(
                        was.getTranslation().sub(0, .4f, 0),
                        was.getLeftRotation(),
                        was.getScale().mul(.02f),
                        was.getRightRotation()),
                9);
        leaving.put(display, clock + 10);
    }

    /** Something that flies in an arc and lies there for a while. */
    private final class Flight {
        private static final int STEP = 2;

        private final String model;
        private final Vector3f from, to;
        private final int born = clock, ends;
        private final float size, arc;
        private final Vector3f axis = new Vector3f((float) some(1), .3f, (float) some(1)).normalize();
        /** How it is held when it comes down, and how far it turns in a tick on its way there. */
        private Quaternionf last = new Quaternionf();

        private float spin;
        private int stays;
        private Runnable then = () -> {};
        private ItemDisplay body;

        /** @param arc how high it flies over the straight line */
        Flight(String model, float size, Vector3f from, Vector3f to, int ticks, double arc) {
            this.model = model;
            this.size = size;
            this.from = from;
            this.to = to;
            this.arc = (float) arc;
            ends = clock + ticks;
        }

        Flight turned(Quaternionf last, double spin) {
            this.last = last;
            this.spin = (float) spin;
            return this;
        }

        /** It stays there for so many ticks before it shrinks away. */
        Flight stays(int ticks) {
            stays = ticks;
            return this;
        }

        Flight then(Runnable then) {
            this.then = then;
            return this;
        }

        void flies() {
            body = model(model, where(clock));
            flights.add(this);
        }

        private Transformation where(int now) {
            float k = Math.clamp((now - born) / (float) (ends - born), 0, 1);
            Vector3f at = new Vector3f(from).lerp(to, k).add(0, 4 * arc * k * (1 - k), 0);
            return held(
                    at, new Quaternionf().rotateAxis(spin * (now - ends), axis).mul(last), size);
        }

        boolean over() {
            if (clock < ends && (clock - born) % STEP == 1) glide(body, where(Math.min(ends, clock + STEP)), STEP);
            return clock >= ends;
        }

        void lands() {
            if (stays > 0) lying.put(body, clock + stays);
            else body.remove();
            then.run();
        }
    }

    // ---------------------------------------------------------------- dust and splinters

    /** Splinters of the ground, of wood or of rock. */
    void rubble(double x, double y, double z, Material what, int count, double wide) {
        world.spawnParticle(Particle.BLOCK, at(x, y, z), count, wide, wide * .35, wide, what.createBlockData());
    }

    /** A cloud of dust that rises from the yard. */
    void dust(double x, double z, double size) {
        puff(at(x, size * .28, z), "bestia_kurz", PLAIN, size, size * .8, 4, 13, false);
        rubble(x, .3, z, Material.COARSE_DIRT, (int) (9 * size), size * .24);
    }

    private void splinters(double x, double y, double z, int count, double wide) {
        for (int i = 0; i < count; i++) {
            double angle = 2 * Math.PI * (i + Math.random()) / count, far = wide * (.5 + .5 * Math.random());
            Vector3f to = new Vector3f((float) (x + far * Math.sin(angle)), .2f, (float) (z + far * Math.cos(angle)));
            new Flight("camp_beam", SPLINTER, new Vector3f((float) x, (float) y, (float) z), to, 11 + i % 4, 1.8)
                    .turned(facing(some(3)), some(.5))
                    .stays(18)
                    .flies();
        }
    }

    // ---------------------------------------------------------------- the trunks

    /** One of the old trunks: real blocks as long as it stands, because shots have to stop at it, then a model that falls. */
    private final class Timber {
        /** How far from its middle the edge is over which it falls, and how high over the stump the middle of its model is. */
        private static final float EDGE = 2.4f, MIDDLE = 6;
        /** How long it is, how high the palisade on which it comes to lie, and how far that is from the middle of the yard. */
        private static final double LONG = 12, FENCE = 5.4, RIM = 21;

        private final int which;
        private final Trunk trunk;
        private final List<ItemDisplay> lights = new ArrayList<>();
        private ItemDisplay body;
        private boolean felled;
        /** How far it falls. */
        private double over;

        Timber(int which) {
            this.which = which;
            trunk = fight.trunks.get(which);
            // A server that stopped in the middle of a fight has left it the way it was then.
            build(true);
        }

        private void build(boolean stands) {
            Block foot = at(trunk.x, 0, trunk.z).getBlock();
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++)
                    for (int h = 1; CampLair.round(dx, dz) && h <= CampLair.TALL[which]; h++) {
                        Block block = foot.getRelative(dx, h - 1, dz);
                        BlockData wood = Islands.state(CampLair.column(which, dx, h, dz, stands));
                        if (!block.getBlockData().equals(wood)) block.setBlockData(wood, false);
                    }
        }

        void step() {
            lights(trunk.stands() && fight.leads());
            if (trunk.stands()) return;
            int t = fight.now() - trunk.fell;
            if (!felled) cuts();
            if (body == null) return;
            if (t % 2 == 1) glide(body, leans(Math.min(WarlordFight.TOPPLES, t + 2)), 2);
            if (t >= WarlordFight.TOPPLES + 2) bursts();
        }

        /** A golden light over it and a ring round it: this is where he has to be led. */
        private void lights(boolean on) {
            if (on == !lights.isEmpty()) return;
            lights.forEach(ItemDisplay::remove);
            lights.clear();
            if (!on) return;
            double wide = 2 * Lair.TRUNK + 4.4;
            lights.add(paint("ring", GOLD, trunk.x, .13, trunk.z, sized(wide, 1, wide, 0)));
            lights.add(paint("shock", GOLD, trunk.x, .11, trunk.z, sized(wide, 1, wide, 0)));
            lights.add(paint("pillar", GOLD, trunk.x, CampLair.TALL[which] - 1, trunk.z, sized(2.2, 9, 2.2, .4)));
            world.playSound(at(trunk.x, 3, trunk.z), Sound.BLOCK_BEACON_ACTIVATE, 1.6f, 1.5f);
        }

        private void cuts() {
            felled = true;
            // It lies down flat, or on the palisade when that is in its way.
            double px = trunk.x + EDGE * trunk.wayX,
                    pz = trunk.z + EDGE * trunk.wayZ,
                    in = -(px * trunk.wayX + pz * trunk.wayZ);
            double far = in + Math.sqrt(Math.max(0, in * in + RIM * RIM - px * px - pz * pz));
            over = Math.PI / 2
                    + (far < LONG ? -Math.atan2(FENCE - CampLair.STUMP, far) : Math.asin(CampLair.STUMP / LONG));
            body = model("camp_trunk" + which, leans(0));
            build(false);
        }

        private Quaternionf turn(int t) {
            double k = Math.pow(t / (double) WarlordFight.TOPPLES, 2.3);
            return new Quaternionf().rotateAxis((float) (over * k), (float) trunk.wayZ, 0, (float) -trunk.wayX);
        }

        /** Where a spot of the line through its middle is that was so high over the stump. */
        private Vector3f spot(Quaternionf turn, double high) {
            return turn.transform(
                            new Vector3f((float) (-EDGE * trunk.wayX), (float) high, (float) (-EDGE * trunk.wayZ)))
                    .add((float) (trunk.x + EDGE * trunk.wayX), CampLair.STUMP, (float) (trunk.z + EDGE * trunk.wayZ));
        }

        private Transformation leans(int t) {
            Quaternionf turn = turn(t);
            return held(spot(turn, MIDDLE), turn, WOOD);
        }

        private void bursts() {
            body.remove();
            body = null;
            Quaternionf lies = turn(WarlordFight.TOPPLES);
            for (int i = 0; i < 4; i++) {
                Vector3f at = spot(lies, 1.6 + 2.9 * i);
                Vector3f to = new Vector3f(at.x + (float) some(2.2), 1.1f, at.z + (float) some(2.2));
                new Flight("camp_log", WOOD, at, to, 8 + 2 * i, 1.4)
                        .turned(facing(some(1.4)).mul(lies), some(.16))
                        .stays(20)
                        .flies();
                dust(at.x, at.z, 4.6);
                rubble(at.x, 1, at.z, Material.OAK_WOOD, 40, 1.4);
                splash("tytan_rysy", at.x, at.z, 5, 2, 44, PLAIN);
            }
            Vector3f middle = spot(lies, MIDDLE);
            splinters(middle.x, 1.5, middle.z, 7, 7);
            Location spot = at(middle.x, 1, middle.z);
            world.playSound(spot, Sound.ENTITY_ZOMBIE_BREAK_WOODEN_DOOR, 3, .5f);
            world.playSound(spot, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 3, .5f);
            world.playSound(spot, Sound.ENTITY_GENERIC_EXPLODE, 1.6f, .6f);
        }

        void remove() {
            lights(false);
            if (body != null) body.remove();
            body = null;
        }
    }

    // ---------------------------------------------------------------- the war drums

    /** From which catapult each drum comes, and ticks it is in the air. */
    private static final int[] SENDERS = {0, 1, 3};

    private static final int SAILS = 18;

    /** A drum and the goblin who beats it. */
    private final class Kettle {
        /** How far behind the middle of the drum its step is, and how high. */
        private static final double BEHIND = 1.9, STEP = 1.18;

        private final Drum drum;
        private final float yaw;
        private final ItemDisplay body;
        private ItemDisplay drummer;
        /** Until when it is red from a blow. */
        private int sore;

        Kettle(Drum drum) {
            this.drum = drum;
            yaw = (float) Math.atan2(-drum.x, -drum.z);
            body = prop("camp_drum", drum.x, 0, drum.z, yaw, DRUM);
            // Golden like everything that is open to a blow.
            body.setGlowColorOverride(Color.fromRGB(GOLD));
            body.setGlowing(true);
            shaped(1.12f, .78f, 0);
            later(() -> shaped(1, 1, 5));
            dust(drum.x, drum.z, 6);
            splash("tytan_rysy", drum.x, drum.z, 6, 2, 60, PLAIN);
            Location spot = at(drum.x, 1, drum.z);
            world.playSound(spot, Sound.ITEM_MACE_SMASH_GROUND, 2, .6f);
            world.playSound(spot, Sound.BLOCK_NOTE_BLOCK_BASEDRUM, 3, .5f);
            // Its drummer comes down from the rampart.
            double far = Math.hypot(drum.x, drum.z);
            Vector3f from =
                    new Vector3f((float) (drum.x / far * 23), CampLair.WALK + GOBLIN, (float) (drum.z / far * 23));
            new Flight("camp_drummer_a", GOBLIN, from, step(0), 11, 1.6)
                    .turned(facing(yaw), 0)
                    .then(() -> {
                        if (drum.whole()) drummer = model("camp_drummer_a", held(step(0), facing(yaw), GOBLIN));
                    })
                    .flies();
        }

        private Vector3f step(double up) {
            return new Vector3f((float) (drum.x - BEHIND * Math.sin(yaw)), (float) (STEP + GOBLIN + up), (float)
                    (drum.z - BEHIND * Math.cos(yaw)));
        }

        private void shaped(float wide, float high, int blend) {
            shape(body, 0, DRUM * high, 0, yaw, DRUM * wide, DRUM * high, DRUM * wide, blend);
        }

        void step() {
            if (sore == clock) body.setGlowColorOverride(Color.fromRGB(GOLD));
            int t = fight.at() - WarlordFight.BEGINS, beat = Math.floorMod(t, WarlordFight.PULSE);
            if (drummer == null || fight.at() > WarlordFight.TIME) return;
            if (beat == WarlordFight.PULSE - 7) glide(drummer, held(step(.7), facing(yaw), GOBLIN), 5);
            if (beat == WarlordFight.PULSE - 1) glide(drummer, held(step(0), facing(yaw), GOBLIN), 1);
            if (beat == 9) drummer.setItemStack(item("camp_drummer_a"));
            if (beat == 3) shaped(1, 1, 5);
            if (beat != 0 || t < 0) return;
            drummer.setItemStack(item("camp_drummer_b"));
            shaped(1.09f, .92f, 1);
            double x = drum.x + 1.4 * Math.sin(yaw), z = drum.z + 1.4 * Math.cos(yaw);
            splash("shock", x, z, 7, 5, 9, DUST);
            Location spot = at(drum.x, 2, drum.z);
            world.playSound(spot, Sound.BLOCK_NOTE_BLOCK_BASEDRUM, 4, .5f);
            world.playSound(spot, Sound.ENTITY_WARDEN_HEARTBEAT, 4, .7f);
            world.playSound(spot, Sound.ENTITY_GENERIC_EXPLODE, .5f, .5f);
        }

        /** Somebody has hit it. */
        void sore() {
            sore = clock + 4;
            body.setGlowColorOverride(Color.fromRGB(RED));
            shaped((float) (1 + some(.06)), .95f, 1);
            later(() -> later(() -> shaped(1, 1, 3)));
            rubble(drum.x, 1.8, drum.z, Material.DARK_OAK_PLANKS, 14, .7);
            Location spot = at(drum.x, 1.5, drum.z);
            world.playSound(spot, Sound.BLOCK_WOOD_BREAK, 1.4f, .7f);
            world.playSound(spot, Sound.BLOCK_NOTE_BLOCK_BASEDRUM, 1, 1.3f);
        }

        /** It bursts, and whoever stood behind it flies over the palisade. */
        void bursts() {
            body.remove();
            ItemDisplay wreck = prop("camp_wreck", drum.x, 0, drum.z, yaw, DRUM);
            lying.put(wreck, clock + 70);
            splinters(drum.x, 2, drum.z, 6, 5);
            dust(drum.x, drum.z, 5);
            puff(at(drum.x, 2, drum.z), "klasyka_wybuch", PLAIN, 6, 6, 2, 8, false);
            Location spot = at(drum.x, 1.5, drum.z);
            world.spawnParticle(Particle.FLASH, spot, 1, 0, 0, 0, 0, Color.fromRGB(GOLD));
            world.playSound(spot, Sound.ENTITY_ZOMBIE_BREAK_WOODEN_DOOR, 2.4f, .7f);
            world.playSound(spot, Sound.ENTITY_GENERIC_EXPLODE, 1.4f, 1.3f);
            if (drummer == null) return;
            drummer.remove();
            double far = Math.hypot(drum.x, drum.z);
            Vector3f to = new Vector3f((float) (drum.x / far * 29), 1, (float) (drum.z / far * 29));
            new Flight("camp_drummer_a", GOBLIN, step(0), to, 22, 5)
                    .turned(facing(yaw), .5)
                    .flies();
            world.playSound(spot, Sound.ENTITY_PILLAGER_DEATH, 2, 1.7f);
        }

        void remove() {
            body.remove();
            if (drummer != null) drummer.remove();
        }
    }

    private void drums() {
        int t = fight.at();
        if (fight.act() == Act.DRUMS)
            for (int i = 0; i < SENDERS.length; i++) {
                if (t != WarlordFight.LANDS + i * WarlordFight.NEXT - SAILS) continue;
                double x = WarlordFight.DRUMS[i][0], z = WarlordFight.DRUMS[i][1];
                engines.get(SENDERS[i]).shoots();
                new Flight(
                                "camp_drum",
                                DRUM,
                                engines.get(SENDERS[i]).mouth(),
                                new Vector3f((float) x, DRUM, (float) z),
                                SAILS,
                                7)
                        .turned(facing(Math.atan2(-x, -z)), .24)
                        .flies();
            }
        for (Drum drum : fight.drums) if (drum.whole()) drums.computeIfAbsent(drum, Kettle::new);
        drums.entrySet().removeIf(entry -> {
            Drum drum = entry.getKey();
            if (drum.whole() && fight.drums.contains(drum)) {
                entry.getValue().step();
                return false;
            }
            // Broken by the party, or by the king himself when nobody has done it in time.
            entry.getValue().bursts();
            return true;
        });
    }

    /** The drum as it is seen, for whatever looks at an entity. */
    ItemDisplay drum(Drum drum) {
        return drums.get(drum).body;
    }

    /** Somebody has hit a drum. */
    void sore(Drum drum) {
        Kettle kettle = drums.get(drum);
        if (kettle != null) kettle.sore();
    }

    // ---------------------------------------------------------------- the catapults

    /** Ticks a boulder is in the air before it comes down. */
    private static final int SOARS = 25;

    /** A catapult on the rampart. */
    private final class Engine {
        /** How high over its foot its arm turns, and how the arm is held before the shot and after it. */
        private static final float PIVOT = 2.45f, LOADED = -.8f, THROWN = 1.65f;

        private final double x, z, yaw;
        private final ItemDisplay frame, arm;
        private int shot = -100;

        Engine(double x, double z) {
            this.x = x;
            this.z = z;
            yaw = Math.atan2(-x, -z);
            frame = within(prop("camp_catapult", x, CampLair.HIGH, z, (float) yaw, ENGINE), 7, 10);
            arm = within(model("camp_arm", at(x, 0, z), arm(LOADED)), 7, 12);
        }

        private Transformation arm(float pitch) {
            return held(new Vector3f(0, CampLair.HIGH + PIVOT, 0), facing(yaw).rotateX(pitch), ENGINE);
        }

        /** Where whatever it throws leaves it. */
        Vector3f mouth() {
            return new Vector3f((float) (x + .6 * Math.sin(yaw)), CampLair.HIGH + 5, (float) (z + .6 * Math.cos(yaw)));
        }

        void shoots() {
            if (clock < shot + 10) return;
            shot = clock;
            glide(arm, arm(THROWN), 3);
            Location spot = at(x, CampLair.HIGH + 2, z);
            world.playSound(spot, Sound.ITEM_CROSSBOW_SHOOT, 4, .5f);
            world.playSound(spot, Sound.BLOCK_WOODEN_TRAPDOOR_CLOSE, 4, .5f);
            world.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, spot, 3, .6, .4, .6, .02);
        }

        void step() {
            if (clock == shot + 7) glide(arm, arm(LOADED), 18);
        }

        void remove() {
            frame.remove();
            arm.remove();
        }
    }

    private void boulders() {
        int now = fight.now();
        thrown.retainAll(fight.boulders);
        for (Boulder boulder : fight.boulders) {
            boolean great = boulder.from() == WarlordFight.CATAPULTS;
            int left = boulder.hit() - now;
            if (left < 2 || !great && left > SOARS || !thrown.add(boulder)) continue;
            // The greatest one comes over the whole yard, so that everybody sees where it goes.
            Engine engine = engines.get(great ? 3 : boulder.from());
            engine.shoots();
            if (great) {
                Vector3f to = new Vector3f((float) boulder.x(), 4.5f, (float) boulder.z() + 1);
                new Flight("camp_rock", GREAT, engine.mouth(), to, left, 17)
                        .turned(facing(some(3)), .13)
                        .then(this::shatters)
                        .flies();
                continue;
            }
            Vector3f to = new Vector3f((float) boulder.x(), 1, (float) boulder.z());
            new Flight("camp_rock", ROCK, engine.mouth(), to, left, 11 + some(2))
                    .turned(facing(some(3)), .22)
                    .then(() -> crashes(boulder))
                    .flies();
        }
    }

    private void crashes(Boulder boulder) {
        double x = boulder.x(), z = boulder.z();
        puff(at(x, 1.1, z), "tytan_pyl", PLAIN, 4.4, 4.4, 3, 12, false);
        // They stay as long as the ground there is the safe one.
        splash("tytan_rysy", x, z, 4.4, 2, WarlordFight.SALVO, PLAIN);
        rubble(x, .5, z, Material.COBBLESTONE, 26, .9);
        world.spawnParticle(Particle.LAVA, at(x, .5, z), 3, .6, .2, .6);
        if (Math.random() < .4)
            world.playSound(at(x, 0, z), Sound.ENTITY_GENERIC_EXPLODE, 1.4f, (float) (.6 + .4 * Math.random()));
    }

    /** The last boulder hits the throne. */
    private void shatters() {
        double z = WarlordFight.THRONE + 1;
        // Before him and before the shields, or he hides it.
        puff(at(0, 5.5, z + 4.4), "tytan_pyl", PLAIN, 20, 16, 4, 18, false);
        puff(at(-4, 3.5, z + 4.2), "bestia_kurz", PLAIN, 11, 9, 5, 22, false);
        puff(at(4, 3.5, z + 4.2), "bestia_kurz", PLAIN, 11, 9, 5, 22, false);
        puff(at(0, 5.5, z + 4.8), "klasyka_wybuch", PLAIN, 19, 19, 2, 9, false);
        rubble(0, 4, z, Material.COBBLESTONE, 160, 2.4);
        rubble(0, 4, z, Material.DARK_OAK_PLANKS, 90, 2.4);
        for (int i = 0; i < 6; i++) {
            Vector3f to = new Vector3f((float) some(8), .6f, (float) (-13 + some(3)));
            new Flight("camp_rock", 1.1f, new Vector3f((float) some(1.5), 5, (float) z), to, 16 + i, 4)
                    .turned(facing(some(3)), .4)
                    .stays(30)
                    .flies();
        }
        Location spot = at(0, 4, z);
        world.playSound(spot, Sound.ENTITY_GENERIC_EXPLODE, 4, .5f);
        world.playSound(spot, Sound.ENTITY_ZOMBIE_BREAK_WOODEN_DOOR, 4, .5f);
        world.playSound(spot, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 4, .5f);
    }

    // ---------------------------------------------------------------- the bombs

    /** One of his bombs: it flies out of his hand, hops once and lies there while its fuse burns down. */
    private final class Bomb {
        /** How high over its foot the middle of the ball is, and from there to the middle of the model, for each size. */
        private static final float BALL = 7 / 16f, MIDDLE = 9 / 16f;

        private final Fall fall;
        private final Vector3f from = new Vector3f(hand);
        private final double yaw = some(3);
        private final int born = clock;
        private final DangerMarks.Circle circle;
        private final ItemDisplay body, spark;

        Bomb(Fall fall) {
            this.fall = fall;
            circle = new DangerMarks.Circle(at(fall.x(), 0, fall.z()), fall.radius(), fight.now());
            body = model("camp_bomb", ball(0));
            spark = model("camp_spark", spark(0));
        }

        private Vector3f where(int age) {
            float k = Math.min(1, age / (float) WarlordFight.FLIES), hop = (age - WarlordFight.FLIES) / 8f;
            Vector3f at = new Vector3f(from).lerp(new Vector3f((float) fall.x(), BALL * BOMB, (float) fall.z()), k);
            return at.add(0, 9 * k * (1 - k) + (hop > 0 && hop < 1 ? 2.4f * hop * (1 - hop) : 0), 0);
        }

        private Quaternionf turn(int age) {
            return facing(yaw).rotateX(.6f * Math.min(0, age - WarlordFight.FLIES - 4));
        }

        /** It swells before it bursts. */
        private float size(int age) {
            int left = fall.hit() - fall.born() - age;
            return BOMB * (left > 14 ? 1 : 1.12f + .1f * (float) Math.sin(left * 1.3));
        }

        private Transformation ball(int age) {
            Quaternionf turn = turn(age);
            float size = size(age);
            Vector3f lifts = turn.transform(new Vector3f(0, MIDDLE * size, 0));
            return held(where(age).add(0, BALL * (size - BOMB), 0).add(lifts), turn, size);
        }

        /** The fire at the end of the fuse, which becomes shorter. */
        private Transformation spark(int age) {
            float k = Math.clamp(age / (float) (fall.hit() - fall.born()), 0, 1), size = size(age);
            Vector3f lifts = turn(age).transform(new Vector3f(.12f * size, (.78f - .26f * k) * size, 0));
            return held(where(age).add(lifts), facing(age * .9), .4f + .16f * (float) Math.sin(age * 1.7));
        }

        /** Whether nothing is left of it. */
        boolean step() {
            int age = clock - born, left = fall.hit() - fight.now();
            if (left <= 0 || !fight.falls.contains(fall)) {
                remove();
                if (left <= 0) bursts();
                return true;
            }
            if (age % 2 == 1) {
                glide(body, ball(age + 2), 2);
                glide(spark, spark(age + 2), 2);
            }
            if (left % 5 == 0) circle.grow(1 - (left - 5) / (float) (fall.hit() - fall.born()), 5);
            if (age % 4 == 0) world.spawnParticle(Particle.SMOKE, at(fall.x(), 1.7, fall.z()), 1, .05, .05, .05, .01);
            if (age == WarlordFight.FLIES)
                world.playSound(at(fall.x(), 0, fall.z()), Sound.BLOCK_ANVIL_LAND, .5f, 1.6f);
            return false;
        }

        private void bursts() {
            double x = fall.x(), z = fall.z();
            puff(at(x, 1.4, z), "feniks_wybuch", PLAIN, 6.4, 6.4, 3, 9, false);
            splash("tytan_rysy", x, z, 5, 2, 40, PLAIN);
            splash("shock", x, z, 2.3 * fall.radius(), 4, 8, DUST);
            rubble(x, .4, z, Material.COARSE_DIRT, 24, 1);
            world.spawnParticle(Particle.LARGE_SMOKE, at(x, 1, z), 8, .8, .5, .8, .03);
            world.playSound(at(x, 0, z), Sound.ENTITY_GENERIC_EXPLODE, 1.5f, 1.1f);
        }

        void remove() {
            body.remove();
            spark.remove();
            circle.remove();
        }
    }

    private void bombs() {
        int now = fight.now();
        for (Fall fall : fight.falls) if (now < fall.hit()) bombs.computeIfAbsent(fall, Bomb::new);
        bombs.values().removeIf(Bomb::step);
    }

    // ---------------------------------------------------------------- what is round him

    /** The ground his axe reaches while he whirls. */
    private void whirls() {
        if (!fight.whirling()) {
            if (reach == null) return;
            reach.remove();
            whirl.remove();
            reach = whirl = null;
            return;
        }
        double wide = 2 * WarlordFight.WHIRLS;
        if (reach == null) {
            reach = paint("ring", RED, 0, 0, 0, round(.14, wide, 0));
            whirl = paint("klasyka_lotne_piaski", PLAIN, 0, 0, 0, round(.1, wide * .9, 0));
        }
        if (clock % 2 != 0) return;
        glide(reach, round(.14, wide, 0), 2);
        glide(whirl, round(.1, wide * .9, -.55 * fight.at()), 2);
    }

    private Transformation round(double y, double wide, double yaw) {
        Transformation how = sized(wide, 1, wide, yaw);
        how.getTranslation().set((float) fight.x, (float) y, (float) fight.z);
        return how;
    }

    /** Stars go round his head as long as he does not know where he is. */
    private void stars() {
        boolean dazed =
                fight.act() == Act.STUN && fight.at() > 16 && fight.at() < fight.length() - 14 || fight.sticks();
        if (!dazed) {
            stars.forEach(ItemDisplay::remove);
            stars.clear();
            return;
        }
        if (stars.isEmpty())
            for (int i = 0; i < 5; i++) {
                ItemDisplay star = glow(star(i), "star", 0xffe45c);
                star.setTransformation(sized(.62, .62, .62, 0));
                star.setTeleportDuration(3);
                stars.add(star);
            }
        if (clock % 2 == 0) for (int i = 0; i < stars.size(); i++) stars.get(i).teleport(star(i));
    }

    private Location star(int i) {
        double angle = clock * .13 + i * 2 * Math.PI / 5;
        return at(
                brow.x + 1.7 * Math.sin(angle),
                brow.y + .22 * Math.sin(2 * angle + clock * .05),
                brow.z + 1.7 * Math.cos(angle));
    }

    // ---------------------------------------------------------------- the wall of shields

    /** Whether the way to his throne is shut. */
    private boolean walled() {
        int t = fight.at();
        return switch (fight.act()) {
            case ENTER -> t < WarlordFight.ALIGHTS - 8;
            case DRUMS -> t >= WarlordFight.SETS_OUT && t < WarlordFight.TIME;
            case SIEGE -> t >= WarlordFight.SETS_OUT;
            default -> false;
        };
    }

    /** One of the seven who hold it. */
    private final class Guard {
        /** Ticks he needs from behind the palisade to his place, and how often he hops on his way. */
        private static final int RUNS = 20, HOPS = 5;

        private final double x, z, far;
        private final int side;
        private ItemDisplay body;
        /** How much of the way he has gone. */
        private int gone;

        Guard(int i) {
            side = i < 0 ? -1 : 1;
            x = 2.1 * i;
            z = -21.6 + .12 * Math.abs(i);
            far = side * (10.6 + .4 * Math.abs(i));
            // Nobody has seen them come when the party arrives.
            if (fight.act() == Act.ENTER) gone = RUNS;
        }

        private Transformation where(int gone, boolean comes) {
            double k = gone / (double) RUNS, at = far + (x - far) * k;
            double up = Math.abs(Math.sin(Math.PI * HOPS * k)) * .45;
            double yaw = k == 1 ? .15 * x : (comes ? -1 : 1) * side * Math.PI / 2 * .8;
            return held(
                    new Vector3f((float) at, (float) (CampLair.MOUND + GOBLIN + up), (float) (z - 1.6 * (1 - k))),
                    facing(yaw),
                    GOBLIN);
        }

        void step(boolean walled) {
            if (walled && fight.act() != Act.ENTER || gone > 0 && walled) comes();
            else if (gone > 0) goes();
        }

        private void comes() {
            if (body == null) {
                body = model("camp_guard", where(gone, true));
                return;
            }
            if (gone == RUNS) return;
            gone++;
            if (gone % 2 == 0) glide(body, where(Math.min(RUNS, gone + 2), true), 2);
            if (gone == RUNS)
                world.playSound(at(x, 3, z), Sound.ITEM_SHIELD_BLOCK, 1.4f, (float) (.6 + .2 * Math.random()));
        }

        private void goes() {
            if (gone == RUNS && fight.act() == Act.STUN) {
                // Their king has just flown over their heads: they throw their shields away and run.
                body.setItemStack(item("camp_runt_a"));
                Vector3f to = new Vector3f((float) (1.4 * x + some(1)), .3f, (float) (-16.5 + some(1.5)));
                new Flight("camp_shield", GOBLIN, new Vector3f((float) x, 4, (float) z + .8f), to, 12, 2.4)
                        .turned(facing(some(3)).rotateX(1.57f), .35)
                        .stays(46)
                        .flies();
                world.playSound(at(x, 3, z), Sound.ENTITY_PILLAGER_HURT, 1, (float) (1.5 + .3 * Math.random()));
            }
            gone--;
            if (gone % 2 == 0) glide(body, where(Math.max(0, gone - 2), false), 2);
            if (gone > 0) return;
            remove();
        }

        void remove() {
            if (body != null) body.remove();
            body = null;
            gone = 0;
        }
    }

    // ---------------------------------------------------------------- those who watch

    /** One of the goblins on the rampart. */
    private final class Fan {
        /** With his arms up, and with his arms down. */
        private final ItemStack wild, calm;

        private final double yaw;
        private final ItemDisplay body;
        private boolean up;
        private int next;

        Fan(int kind, double[] spot) {
            wild = item("camp_fan" + kind + "_a");
            calm = item("camp_fan" + kind + "_b");
            yaw = spot[2];
            next = clock + (int) (40 * Math.random());
            body = within(model("camp_fan" + kind + "_b", at(spot[0], CampLair.WALK, spot[1]), stands(0)), 4, 4);
        }

        private Transformation stands(double high) {
            return held(new Vector3f(0, (float) (FAN + high), 0), facing(yaw), FAN);
        }

        void step() {
            if (clock < next) return;
            boolean cheering = clock < cheers;
            up = !up;
            body.setItemStack(up ? wild : calm);
            if (cheering || !up) glide(body, stands(up ? .55 : 0), 3);
            next = clock + (up || cheering ? 4 : 40) + (int) ((cheering ? 4 : 60) * Math.random());
        }

        /** He has seen enough. */
        void hides(int delay) {
            next = Integer.MAX_VALUE;
            body.setItemStack(wild);
            glide(body, stands(-4.4), 9);
            body.setInterpolationDelay(delay);
            leaving.put(body, clock + delay + 10);
        }
    }

    /** The crowd likes what it sees. */
    void cheer(int ticks) {
        cheers = Math.max(cheers, clock + ticks);
        for (Fan fan : crowd) fan.next = Math.min(fan.next, clock + (int) (8 * Math.random()));
        if (clock < shouts) return;
        shouts = clock + 26;
        shout(Sound.ENTITY_PILLAGER_CELEBRATE, 1.5);
        shout(Sound.ENTITY_PIGLIN_CELEBRATE, 1.5);
        shout(Sound.ENTITY_VINDICATOR_CELEBRATE, 1.6);
    }

    /** Or not at all. */
    void gasp() {
        cheers = clock;
        shouts = clock + 30;
        shout(Sound.ENTITY_PILLAGER_HURT, 1.5);
        shout(Sound.ENTITY_PIGLIN_RETREAT, 1.4);
        shout(Sound.ENTITY_WITCH_HURT, 1.4);
    }

    /** One voice out of the crowd. */
    private void shout(Sound sound, double pitch) {
        double[] at = CampLair.crowd()[(int) (crowd.size() * Math.random())];
        world.playSound(at(at[0], CampLair.WALK + 1, at[1]), sound, 2.2f, (float) (pitch + some(.12)));
    }

    // ---------------------------------------------------------------- the camp burns

    /** Where fire breaks out in the second phase: which way from the middle, how far, how high its foot is and its size. */
    private static final double[][] BLAZES = {
        {27, 22, 5.6, 3.4},
        {-27, 22.4, 5.6, 3},
        {47, 22, 5.6, 3.8},
        {-47, 22, 5.6, 3.2},
        {68, 22.4, 5.6, 3},
        {-68, 22, 5.6, 3.8},
        {84, 22, 5.6, 3.4},
        {-84, 22.4, 5.6, 3},
        {115, 22, 5.6, 3.2},
        {-115, 22, 5.6, 3.6},
        {137, 21.8, 5.6, 3.6},
        {-137, 21.8, 5.6, 3.4},
        {97, 31, 4.6, 8},
        {-96, 31, 4.6, 8},
        {38, 34, 4.6, 7},
        {-38, 34, 4.6, 7.4},
        {150, 34, 4.6, 7},
        {-150, 34, 4.6, 7.4}
    };

    /** How many of the fires have gone out again. */
    private int cold;

    /** The fire that has come out of the crown jumps over to his camp, from the throne to the gate. */
    private void burns() {
        if (fires.size() < BLAZES.length && fight.awakened() && clock % 2 == 0) {
            double[] blaze = BLAZES[BLAZES.length - 1 - fires.size()];
            double angle = Math.toRadians(blaze[0]), size = blaze[3];
            ItemDisplay fire = paint(
                    "feniks_plomien",
                    PLAIN,
                    blaze[1] * Math.sin(angle),
                    blaze[2],
                    blaze[1] * Math.cos(angle),
                    sized(.1, .1, 1, 0));
            fire.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            fire.setBillboard(Display.Billboard.VERTICAL);
            later(() -> glide(fire, sized(size, size * 1.15, 1, 0), 14));
            fires.add(fire);
            world.playSound(fire.getLocation(), Sound.ITEM_FIRECHARGE_USE, 1.4f, .6f);
        }
        if (fires.isEmpty() || clock % 4 != 0) return;
        ItemDisplay fire = fires.get((int) (fires.size() * Math.random()));
        world.spawnParticle(Particle.CAMPFIRE_SIGNAL_SMOKE, fire.getLocation().add(0, 3, 0), 0, 0, 1, 0, .07);
        if (clock % 40 == 0) world.playSound(fire.getLocation(), Sound.BLOCK_FIRE_AMBIENT, 2, .8f);
    }

    // ---------------------------------------------------------------- the end

    /** The smallest goblin of the valley, once the crown is off his head. */
    private ItemDisplay runt;

    private double runtX, runtZ;

    /** The crown leaves him and rolls away. */
    void uncrown(Vector3f from, boolean fury, double yaw) {
        Vector3f to =
                new Vector3f(from.x, .12f, from.z).add((float) (4 * Math.sin(yaw)), 0, (float) (4 * Math.cos(yaw)));
        double out = Math.hypot(to.x, to.z);
        if (out > CAMP.side - 2) to.mul((float) ((CAMP.side - 2) / out), 1, (float) ((CAMP.side - 2) / out));
        new Flight(fury ? "warlord_fury_crown" : "warlord_crown", CROWN, from, to, 14, 1.6)
                .turned(facing(some(3)), .45)
                .stays(400)
                .then(() -> world.playSound(at(to.x, 0, to.z), Sound.BLOCK_ANVIL_LAND, 1.4f, 1.8f))
                .flies();
    }

    /** He is as small as he used to be: he gets up and runs for the gate, and everybody else hides. */
    void runs(double x, double z) {
        runtX = x;
        runtZ = z;
        runt = model("camp_runt_a", flees(0));
        puff(at(x, 1, z), "cien_dym", PLAIN, 5, 5, 3, 14, false);
        for (Fan fan : crowd) fan.hides((int) (24 * Math.random()));
        crowd.clear();
    }

    /** Ticks he looks about before he runs, and until he is out of the gate. */
    private static final int LOOKS = 6, FLEES = 44;

    private int fled;

    private Transformation flees(int t) {
        double k = Math.clamp((t - LOOKS) / (double) (FLEES - LOOKS), 0, 1), z = runtZ + (27 - runtZ) * k;
        // First to the middle of the way, then straight on through the gate.
        double x = runtX * Math.max(0, 1 - 1.6 * k);
        double yaw = Math.atan2(k < .62 ? -runtX * 1.6 : 0, 27 - runtZ);
        return held(
                new Vector3f((float) x, (float) (GOBLIN * .72 + Math.abs(Math.sin(t * .5)) * .55), (float) z),
                facing(yaw + .25 * Math.sin(t * .5)),
                GOBLIN * .72f);
    }

    /** One tick after he has fallen. */
    void mourns() {
        lives();
        // With the Shadow the fires go out, one after another.
        if (cold < fires.size() && clock % 2 == 0) glide(fires.get(cold++), sized(.01, .01, 1, 0), 12);
        if (runt == null || ++fled > FLEES) return;
        if (fled % 2 == 0) glide(runt, flees(fled + 2), 2);
        if (fled % 6 == 0) runt.setItemStack(item(fled % 12 == 0 ? "camp_runt_a" : "camp_runt_b"));
        if (fled % 11 == 0)
            world.playSound(at(runtX * (1 - fled / (double) FLEES), 1, runtZ), Sound.ENTITY_PILLAGER_HURT, 1.4f, 1.9f);
        if (fled < FLEES) return;
        runt.remove();
        runt = null;
    }

    @Override
    void clear() {
        super.clear();
        drums.values().forEach(Kettle::remove);
        drums.clear();
        bombs.values().forEach(Bomb::remove);
        bombs.clear();
        thrown.clear();
        flights.forEach(flight -> flight.body.remove());
        flights.clear();
        trunks.forEach(Timber::remove);
        guards.forEach(Guard::remove);
        stars.forEach(ItemDisplay::remove);
        stars.clear();
        if (reach != null) {
            reach.remove();
            whirl.remove();
            reach = whirl = null;
        }
    }

    @Override
    void leave() {
        for (Timber timber : trunks) timber.build(true);
        engines.forEach(Engine::remove);
        crowd.forEach(fan -> fan.body.remove());
        fires.forEach(ItemDisplay::remove);
        lying.keySet().forEach(ItemDisplay::remove);
        leaving.keySet().forEach(ItemDisplay::remove);
        if (runt != null) runt.remove();
    }
}
