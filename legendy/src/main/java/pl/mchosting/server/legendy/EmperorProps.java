package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.REEF;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.EmperorFight.Act;
import pl.mchosting.server.legendy.EmperorFight.Bubble;
import pl.mchosting.server.legendy.EmperorFight.Rock;
import pl.mchosting.server.legendy.EmperorFight.Vent;
import pl.mchosting.server.legendy.EmperorFight.Wave;
import pl.mchosting.server.legendy.EmperorFight.Wreck;

/**
 * What there is on the beach besides the crab himself: the geysers, the rocks of coral that grow out of the sand and hold
 * one wave each, the waves, the whirlpool and what floats in it, and his bubbles. The models are made by
 * {@code resourcepack/legendy_bay.py}.
 */
final class EmperorProps extends LooseProps {
    /** What the models are called after {@code bay_}. */
    static final List<String> MODELS =
            List.of("rock_tube", "rock_brain", "rock_bubble", "rock_horn", "barrel", "wreck", "tide", "wave");

    static final int SAND = 0xe8d9a8;
    private static final int PLAIN = 0xffffff, GOLD = RigBoss.OPEN, SAFE = 0x58ff7a, RED = 0xff3b30;

    private final EmperorFight fight;
    /** The spot over his head round which stars go when he is dazed. */
    Vector3f brow = new Vector3f();

    private final List<Spring> springs = new ArrayList<>();
    private final Map<Rock, Reef> reefs = new IdentityHashMap<>();
    private final Map<Wave, Surf> surfs = new IdentityHashMap<>();
    private final Map<Bubble, Orb> orbs = new IdentityHashMap<>();
    private final Map<Wreck, ItemDisplay> afloat = new IdentityHashMap<>();
    /** How many rocks have grown so far. */
    private int grown;
    /** The water that goes round and round. */
    private final List<ItemDisplay> pool = new ArrayList<>();
    /** The ring of sand over him when he is under it. */
    private ItemDisplay mound;
    /** The wave that comes for him in the end. */
    private Surf last;

    /** @param middle the middle of the arena, on the floor */
    EmperorProps(Location middle, EmperorFight fight) {
        super(middle, fight);
        this.fight = fight;
        for (Vent vent : fight.vents) springs.add(new Spring(vent));
        sweep();
    }

    @Override
    void follow() {
        springs.forEach(Spring::step);
        rings("fx/woda_zaslona", 1.1f, Particle.SPLASH);
        reefs();
        surfs();
        orbs();
        pool();
        wrecks();
        mound();
        stars(fight.act() == Act.STUN && fight.at() > 14 && fight.at() < fight.length() - 18, brow);
        flies();
    }

    private static Vector3f spot(double x, double y, double z) {
        return new Vector3f((float) x, (float) y, (float) z);
    }

    /** Whether somebody stands so near to a spot that whatever is there would be right before their eyes. */
    private boolean near(double x, double z, double far) {
        return fight.party.stream().anyMatch(prey -> Math.hypot(prey.x() - x, prey.z() - z) < far);
    }

    // ---------------------------------------------------------------- sand and water

    /** A cloud of sand that rises from the beach. */
    void dust(double x, double z, double size) {
        puff(at(x, size * .28, z), "bestia_kurz", SAND, size, size * .8, 4, 13, false);
        rubble(x, .3, z, Material.SAND, (int) (8 * size), size * .24);
    }

    /** Water that splashes up where something heavy falls into it, or breaks out of it. */
    void sprays(double x, double y, double z, double size) {
        puff(at(x, y - .1, z), "woda_plusk", PLAIN, size, size * .7, 3, 13, true);
        splash("woda_krag", x, z, size * 1.2, 5, 12, PLAIN);
        world.spawnParticle(Particle.SPLASH, at(x, y + .4, z), (int) (30 * size), size * .3, size * .12, size * .3, .2);
    }

    // ---------------------------------------------------------------- the geysers

    /** One of the geysers, and the golden light over the one that waits for him. */
    private final class Spring {
        private final Vent vent;
        private final List<ItemDisplay> light = new ArrayList<>();

        Spring(Vent vent) {
            this.vent = vent;
        }

        void step() {
            int now = fight.now();
            shines(vent == fight.gold);
            if (vent.wakes(now)) simmers(vent.blows - now);
            if (vent.blows == now) spouts();
        }

        private void shines(boolean on) {
            if (on != light.isEmpty()) return;
            if (!on) {
                light.forEach(ItemDisplay::remove);
                light.clear();
                return;
            }
            double wide = 2 * EmperorFight.COVERS;
            light.add(paint("ring", GOLD, vent.x, .13, vent.z, sized(wide, 1, wide, 0)));
            light.add(paint("shock", GOLD, vent.x, .11, vent.z, sized(wide, 1, wide, 0)));
            ItemDisplay beam = paint("swiatlo_slup", PLAIN, vent.x, -.1, vent.z, sized(4.4, 12, 1, 0));
            beam.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            beam.setBillboard(Display.Billboard.VERTICAL);
            light.add(beam);
            world.playSound(at(vent.x, 1, vent.z), Sound.BLOCK_BEACON_ACTIVATE, 2, 1.5f);
            world.playSound(at(vent.x, 1, vent.z), Sound.BLOCK_BUBBLE_COLUMN_UPWARDS_INSIDE, 2, .8f);
        }

        /** Before it blows it boils: over the eyes of whoever stands there, too. */
        private void simmers(int left) {
            boolean plugged = vent.near(fight.x, fight.z, EmperorFight.COVERS);
            if (plugged) {
                // Under him the water gets out at the sides.
                for (int i = 0; i < 5; i++) {
                    double angle = 2 * Math.PI * Math.random(), x = Math.sin(angle), z = Math.cos(angle);
                    world.spawnParticle(Particle.CLOUD, at(vent.x + 3.4 * x, .4, vent.z + 3.4 * z), 0, x, .15, z, .5);
                    world.spawnParticle(Particle.SPLASH, at(vent.x + 4 * x, .3, vent.z + 4 * z), 14, .5, .2, .5, .1);
                }
            } else {
                world.spawnParticle(Particle.CLOUD, at(vent.x, .3, vent.z), 0, some(.2), 1, some(.2), .3);
                world.spawnParticle(Particle.SPLASH, at(vent.x, .4, vent.z), 8, .6, .2, .6, .1);
                if (left % 7 == 0 && left > 4)
                    puff(at(vent.x, 0, vent.z), "woda_plusk", PLAIN, 2.2, 1.2 + 12.0 / left, 3, 9, true);
            }
            if (left % 5 == 0)
                world.playSound(
                        at(vent.x, .5, vent.z),
                        Sound.BLOCK_BUBBLE_COLUMN_UPWARDS_AMBIENT,
                        plugged ? 3 : 1.4f,
                        1.5f - .03f * left);
        }

        private void spouts() {
            boolean under = vent.near(fight.x, fight.z, EmperorFight.COVERS + 1);
            double size = under ? 8 : 4.4;
            puff(at(vent.x, -.2, vent.z), "woda_slup", PLAIN, size, under ? 13 : 8.5, 3, under ? 26 : 20, true);
            splash("woda_krag", vent.x, vent.z, size * 1.7, 5, 12, PLAIN);
            splash("woda_mokro", vent.x, vent.z, size * 1.3, 4, 60, PLAIN);
            world.spawnParticle(Particle.SPLASH, at(vent.x, 1, vent.z), under ? 300 : 120, size * .3, 1, size * .3, .3);
            for (int i = 0; i < (under ? 40 : 14); i++)
                world.spawnParticle(Particle.CLOUD, at(vent.x, .5, vent.z), 0, some(.4), 1, some(.4), 1);
            Location at = at(vent.x, 1, vent.z);
            world.playSound(at, Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, under ? 4 : 1.6f, .6f);
            world.playSound(at, Sound.BLOCK_BUBBLE_COLUMN_UPWARDS_INSIDE, under ? 4 : 2, .6f);
            if (under) world.playSound(at, Sound.ENTITY_GENERIC_EXPLODE, 3, .7f);
        }
    }

    // ---------------------------------------------------------------- the rocks

    /** What a rock is made of. The models {@code bay_rock_…} are the same blocks. */
    private enum Coral {
        TUBE(Material.TUBE_CORAL_BLOCK),
        BRAIN(Material.BRAIN_CORAL_BLOCK),
        BUBBLE(Material.BUBBLE_CORAL_BLOCK),
        HORN(Material.HORN_CORAL_BLOCK);

        private final Material block;

        Coral(Material block) {
            this.block = block;
        }

        /** No two rocks that are next to each other look alike. */
        static Coral of(int x, int z) {
            if (x == 0) return TUBE;
            if (Math.abs(x) > 8) return BRAIN;
            return x < 0 == z < 0 ? HORN : BUBBLE;
        }

        /** Another one that has settled on it. */
        private Coral guest() {
            return switch (this) {
                case TUBE -> BUBBLE;
                case BRAIN -> HORN;
                case BUBBLE -> TUBE;
                case HORN -> BRAIN;
            };
        }

        /** The block at a place seen from the middle of the rock on the ground, or null. */
        Material at(int dx, int h, int dz) {
            if (h >= Rock.high(dx, dz)) return null;
            double patch = Math.sin(1.9 * dx + 1.1 * h) * Math.cos(1.6 * dz - .8 * h);
            if (h == 0 && patch < -.5) return Material.PRISMARINE;
            return h < Rock.HIGH - 1 && patch > .42 ? guest().block : block;
        }

        String model() {
            return "bay_rock_" + name().toLowerCase(Locale.ROOT);
        }
    }

    /** How far the blocks of a rock reach from its middle. */
    private static final int REACH = 3;

    /** A rock: drawn while it grows and sinks, made of real blocks in between, so that one can climb on it. */
    private final class Reef {
        /** Its model has four units to a block, and its foot is so many blocks under the middle of the model. */
        private static final float SIZE = 4 * .996f, FOOT = 5.95f;

        private static final int SINKS = 12;

        private final Rock rock;
        private final Coral coral;
        /** It stays in the blocks: its outline says from afar whether it still holds a wave. */
        private final ItemDisplay body;

        private final ItemDisplay ring;
        /** The cracks in its blocks need numbers no real creature has. */
        private final int cracks = -100 * ++grown;

        private boolean built, warned;
        /** The tick in which it began to sink, or -1. */
        private int sinks = -1;

        Reef(Rock rock) {
            this.rock = rock;
            coral = Coral.of(rock.x, rock.z);
            body = model(coral.model(), how(-Rock.HIGH - .1));
            outline(SAFE);
            later(() -> glide(body, how(0), EmperorFight.GROWS - 1));
            ring = paint("ring", SAFE, rock.x, .13, rock.z, sized(.1, 1, .1, 0));
            later(() -> glide(ring, sized(8.4, 1, 8.4, 0), EmperorFight.GROWS));
            world.playSound(at(rock.x, 0, rock.z), Sound.ENTITY_WARDEN_DIG, 1.6f, .9f);
            world.playSound(at(rock.x, 0, rock.z), Sound.BLOCK_BEACON_ACTIVATE, 1.4f, 1.7f);
        }

        private Transformation how(double y) {
            return held(spot(rock.x, FOOT + y, rock.z), facing(0), SIZE);
        }

        private void outline(int color) {
            body.setGlowColorOverride(Color.fromRGB(color));
            body.setGlowing(true);
        }

        /** Whether nothing more is to be seen of it. */
        boolean step() {
            int now = fight.now(), age = now - rock.born;
            if (sinks >= 0) return clock >= sinks + SINKS;
            if (!fight.rocks.contains(rock)) {
                sinks();
                return false;
            }
            if (!built && age % 3 == 0) {
                rubble(rock.x, .3, rock.z, Material.SAND, 30, 1.8);
                rubble(rock.x, .3, rock.z, coral.block, 12, 1.6);
            }
            if (!built && rock.stands(now)) {
                built = true;
                build(true);
                lifts();
                world.playSound(at(rock.x, 1, rock.z), Sound.BLOCK_CORAL_BLOCK_PLACE, 2, .6f);
            }
            if (!rock.whole()) cracks(now - rock.cracked);
            return false;
        }

        private void build(boolean stands) {
            Block foot = at(rock.x, 0, rock.z).getBlock();
            for (int dx = -REACH; dx <= REACH; dx++)
                for (int dz = -REACH; dz <= REACH; dz++)
                    for (int h = 0; h < Rock.HIGH; h++) {
                        Material block = coral.at(dx, h, dz);
                        // Nothing may tell it that there is no water round it, or it dies.
                        if (block != null)
                            foot.getRelative(dx, h, dz)
                                    .setBlockData((stands ? block : Material.AIR).createBlockData(), false);
                    }
        }

        /** Whoever has walked to where it grows stands on it afterwards. */
        private void lifts() {
            for (Player player : around()) {
                Location at = player.getLocation();
                double x = at.getX() - middle.getX(), z = at.getZ() - middle.getZ(), high = 0;
                for (int i = 0; i < 4; i++)
                    high = Math.max(high, rock.over(x + (i % 2 == 0 ? .3 : -.3), z + (i < 2 ? .3 : -.3)));
                double top = middle.getY() + high;
                if (high == 0 || at.getY() >= top - .02) continue;
                at.setY(top + .02);
                player.teleport(at);
            }
        }

        private List<Player> around() {
            return List.copyOf(world.getNearbyEntitiesByType(Player.class, at(rock.x, 1.5, rock.z), 5, 3, 5));
        }

        /** It has held its wave: from now on it is no place to stay. */
        private void cracks(int since) {
            if (!warned) {
                warned = true;
                outline(RED);
                ring.setItemStack(WeaponItems.shape("ring", RED));
                world.playSound(at(rock.x, 2, rock.z), Sound.BLOCK_CORAL_BLOCK_BREAK, 3, .5f);
                world.playSound(at(rock.x, 2, rock.z), Sound.BLOCK_DEEPSLATE_BREAK, 3, .6f);
            }
            if (since % 4 == 0) splits(Math.min(1, .25f + since / (float) EmperorFight.CRUMBLES));
            if (since % 6 == 0) {
                rubble(rock.x, 2.2, rock.z, coral.block, 20, 1.4);
                world.playSound(at(rock.x, 2, rock.z), Sound.BLOCK_CORAL_BLOCK_HIT, 2, .6f);
            }
        }

        /** Cracks in the blocks everybody stands on; 0 wipes them away. */
        private void splits(float far) {
            Location foot = at(rock.x, 0, rock.z);
            for (Player player : world.getNearbyEntitiesByType(Player.class, foot, 48))
                for (int dx = -REACH; dx <= REACH; dx++)
                    for (int dz = -REACH; dz <= REACH; dz++) {
                        int high = Rock.high(dx, dz);
                        if (high > 0)
                            player.sendBlockDamage(
                                    foot.clone().add(dx, high - 1, dz), far, cracks - (dx + REACH) * 7 - dz - REACH);
                    }
        }

        private void sinks() {
            sinks = clock;
            ring.remove();
            body.setGlowing(false);
            if (built) build(false);
            if (warned) splits(0);
            later(() -> glide(body, how(-Rock.HIGH - .3), SINKS - 1));
            for (int h = 0; h < Rock.HIGH; h++) {
                rubble(rock.x, h + .5, rock.z, coral.block, 26, 1.6 - .4 * h);
                rubble(rock.x, h + .5, rock.z, coral.guest().block, 26, 1.6 - .4 * h);
            }
            world.playSound(at(rock.x, 1, rock.z), Sound.BLOCK_CORAL_BLOCK_BREAK, 3, .6f);
            world.playSound(at(rock.x, 1, rock.z), Sound.BLOCK_DEEPSLATE_BREAK, 2, .5f);
        }

        void remove() {
            if (built && sinks < 0) build(false);
            if (warned && sinks < 0) splits(0);
            body.remove();
            ring.remove();
        }
    }

    private void reefs() {
        for (Rock rock : fight.rocks) reefs.computeIfAbsent(rock, Reef::new);
        reefs.values().removeIf(reef -> {
            boolean gone = reef.step();
            if (gone) reef.remove();
            return gone;
        });
    }

    /** Takes away what a server that stopped in the middle of a fight has left standing here. */
    private void sweep() {
        Block foot = middle.getBlock();
        for (int[] at : EmperorFight.CORALS)
            for (int dx = -REACH; dx <= REACH; dx++)
                for (int dz = -REACH; dz <= REACH; dz++)
                    for (int h = 0; h < Rock.HIGH; h++) {
                        Block block = foot.getRelative(at[0] + dx, h, at[1] + dz);
                        if (block.getType() == Coral.of(at[0], at[1]).at(dx, h, dz)) block.setType(Material.AIR, false);
                    }
    }

    // ---------------------------------------------------------------- the waves

    /** A wave from one side of the beach to the other. */
    private final class Surf {
        /** Pieces side by side, how wide each is, and ticks between two moves. */
        private static final int PIECES = 5, STEP = 4;

        private static final double WIDE = 8.8;

        /** How far behind it the beach is under water, and where the beach begins. */
        private static final double FLOODS = 20, SHORE = -17.5;
        /** Ticks in which that water runs back when the wave is over. */
        private static final int EBBS = 26;

        private final double high, deep;
        private final List<ItemDisplay> pieces = new ArrayList<>();
        private final ItemDisplay flood;
        /** How high the water behind it lies: that of two waves must not be at the same height. */
        private final double lies = .06 + .02 * (surfs.size() % 2);
        /** Where it was when somebody last looked. */
        private double before;

        private boolean gone;

        /** @param high how high it is, and {@code rises} in how many ticks */
        Surf(double along, double high, int rises) {
            before = along;
            this.high = high;
            deep = 1.1 + .45 * high;
            for (int i = 0; i < PIECES; i++) pieces.add(model("bay_wave", piece(i, along, .03)));
            flood = model("bay_tide", covers(SHORE, SHORE));
            later(() -> moves(along, 1, rises));
        }

        /** The water on the beach from one place to another one farther south. */
        private Transformation covers(double from, double to) {
            float wide = (float) (WIDE * PIECES), deep = (float) Math.max(.02, to - from);
            return held(spot(0, lies, (from + to) / 2), facing(0), new Vector3f(wide / 3, 1, deep / 3));
        }

        /** Where that water ends at its back when the wave is there. */
        private static double back(double along) {
            return Math.max(SHORE, along - FLOODS);
        }

        private Transformation piece(int i, double along, double risen) {
            Transformation how = sized(WIDE / 3 * 1.01, Math.max(.01, high * risen), deep, 0);
            how.getTranslation().set((float) ((i - (PIECES - 1) / 2.0) * WIDE), -.12f, (float) along);
            return how;
        }

        private void moves(double along, double risen, int ticks) {
            for (int i = 0; i < PIECES; i++) glide(pieces.get(i), piece(i, along, risen), ticks);
        }

        /**
         * One tick on its way.
         *
         * @param now where it is, and {@code then} where it will be when it moves the next time
         */
        void step(double now, double then) {
            if (gone) return;
            if (clock % STEP == 0) {
                moves(then, 1, STEP);
                glide(flood, covers(back(then), Math.max(SHORE, then)), STEP);
            }
            for (Rock rock : fight.rocks)
                if (before < rock.z - 3 && now >= rock.z - 3) sprays(rock.x, 0, rock.z - 3.4, 7);
            if (Math.floor(now / 3) > Math.floor(before / 3))
                world.playSound(at(some(9), 1, now), Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 1.6f, .5f);
            for (int i = 0; i < 6; i++) {
                double x = some(REEF.side);
                if (!near(x, now + 1, 3))
                    world.spawnParticle(Particle.SPLASH, at(x, high * .8, now + .8), 7, 1, .3, .3, .1);
            }
            before = now;
        }

        /** It breaks, and the water runs back to the sea. */
        void ends(double at) {
            if (gone) return;
            gone = true;
            moves(at, .01, 9);
            for (ItemDisplay piece : pieces) leaving.put(piece, clock + 10);
            glide(flood, covers(back(at), back(at)), EBBS);
            leaving.put(flood, clock + EBBS + 1);
        }

        void remove() {
            pieces.forEach(ItemDisplay::remove);
            flood.remove();
        }
    }

    private void surfs() {
        int now = fight.now();
        for (Wave wave : fight.waves)
            surfs.computeIfAbsent(wave, w -> new Surf(w.at(now), HIGH, EmperorFight.SEEN - 4));
        surfs.entrySet().removeIf(entry -> {
            Wave wave = entry.getKey();
            double at = wave.at(now);
            if (now > wave.leaves && at < REEF.south + 1) entry.getValue().step(at, wave.at(now + Surf.STEP));
            if (fight.waves.contains(wave) && at < REEF.south + 1) return false;
            entry.getValue().ends(Math.min(at, REEF.south + 2));
            return !fight.waves.contains(wave);
        });
    }

    /** How high his waves are: over everybody who stands on the sand, and under whoever is on a rock. */
    private static final double HIGH = 3.1;

    // ---------------------------------------------------------------- his bubbles

    /** A bubble that floats after somebody. */
    private final class Orb {
        private static final double SIZE = 2.1, HOVERS = 1.35;
        private final Bubble bubble;
        private final ItemDisplay body, ring;

        Orb(Bubble bubble) {
            this.bubble = bubble;
            body = glow(at(bubble.x, HOVERS, bubble.z), "glebiny_banka", PLAIN);
            body.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            body.setTransformation(sized(.4, .4, 1, 0));
            later(() -> glide(body, sized(SIZE, SIZE, 1, 0), 10));
            double wide = 2 * EmperorFight.TOUCH;
            ring = paint("ring", RED, bubble.x, .12, bubble.z, sized(wide, 1, wide, 0));
            body.setTeleportDuration(3);
            ring.setTeleportDuration(3);
            world.playSound(at(bubble.x, 1, bubble.z), Sound.BLOCK_BUBBLE_COLUMN_BUBBLE_POP, 2, .6f);
        }

        void step() {
            if (clock % 2 != 0) return;
            body.teleport(at(bubble.x, HOVERS + .16 * Math.sin(clock * .11 + bubble.born), bubble.z));
            ring.teleport(at(bubble.x, .12, bubble.z));
        }

        void bursts() {
            remove();
            Location spot = at(bubble.x, HOVERS, bubble.z);
            puff(spot, "woda_krople", PLAIN, 3.4, 3.4, 2, 8, false);
            world.spawnParticle(Particle.SPLASH, spot, 40, .7, .7, .7, .2);
            world.spawnParticle(Particle.BUBBLE_POP, spot, 16, .8, .8, .8, .05);
            world.playSound(spot, Sound.BLOCK_BUBBLE_COLUMN_BUBBLE_POP, 3, .8f);
            world.playSound(spot, Sound.ENTITY_PUFFER_FISH_BLOW_OUT, 1.4f, 1.2f);
        }

        void remove() {
            body.remove();
            ring.remove();
        }
    }

    private void orbs() {
        for (Bubble bubble : fight.bubbles) if (bubble.burst < 0) orbs.computeIfAbsent(bubble, Orb::new);
        orbs.entrySet().removeIf(entry -> {
            Bubble bubble = entry.getKey();
            if (bubble.burst < 0 && fight.bubbles.contains(bubble)) {
                entry.getValue().step();
                return false;
            }
            entry.getValue().bursts();
            return true;
        });
    }

    // ---------------------------------------------------------------- the whirlpool

    /** Ticks in which the water comes and goes, and ticks between two moves. */
    private static final int COMES = 26, TURNS = 4;
    /** How far from its middle the water still turns. */
    private static final double SWIRL = 18.4;

    private void pool() {
        int t = fight.at() - EmperorFight.SWIRLS + 6;
        if (fight.act() != Act.WHIRL || t < 0 || t >= EmperorFight.OVER - EmperorFight.SWIRLS + 14) {
            pool.forEach(ItemDisplay::remove);
            pool.clear();
            return;
        }
        if (pool.isEmpty()) {
            double eye = EmperorFight.EYE;
            pool.add(paint("woda_wir", PLAIN, 0, .10, eye, sized(.1, 1, .1, 0)));
            pool.add(paint("glebiny_ton", PLAIN, 0, .15, eye, sized(.1, 1, .1, 0)));
            pool.add(paint("glebiny_zolw_wir", PLAIN, 0, .19, eye, sized(.1, 1, .1, 0)));
            pool.add(paint("ring", RED, 0, .24, eye, sized(.1, 1, .1, 0)));
        }
        if (t % TURNS != 1) return;
        double k = soft((t + TURNS) / (double) COMES) * soft((EmperorFight.OVER + 12 - fight.at()) / 14.0);
        double turn = fight.spins * (t + TURNS), claws = 2 * EmperorFight.CLAWS * k;
        glide(pool.get(0), sized(2 * SWIRL * k + .1, 1, 2 * SWIRL * k + .1, .030 * turn), TURNS);
        glide(pool.get(1), sized(claws + .1, 1, claws + .1, .045 * turn), TURNS);
        glide(pool.get(2), sized(claws * .8 + .1, 1, claws * .8 + .1, .075 * turn), TURNS);
        glide(pool.get(3), sized(claws + .1, 1, claws + .1, 0), TURNS);
        for (int i = 0; i < 4; i++) {
            double way = 2 * Math.PI * Math.random(), far = (SWIRL - 1) * Math.sqrt(Math.random()) * k;
            double x = far * Math.sin(way), z = EmperorFight.EYE + far * Math.cos(way);
            if (!near(x, z, 2)) world.spawnParticle(Particle.SPLASH, at(x, .3, z), 10, .8, .1, .8, .1);
        }
    }

    private static double soft(double t) {
        double k = Math.clamp(t, 0, 1);
        return k * k * (3 - 2 * k);
    }

    /** What floats round: how large it is drawn, and how deep its middle is in the water. */
    private enum Junk {
        BARREL("bay_barrel", 2.8f, .7),
        WRECK("bay_wreck", 2.5f, 1.1),
        MINE("fx/glebiny_mina", 2.7f, .9);

        private final String model;
        private final float size;
        private final double floats;

        Junk(String model, float size, double floats) {
            this.model = model;
            this.size = size;
            this.floats = floats;
        }
    }

    private static Junk junk(Wreck wreck) {
        // They come no sooner than this one after another, so every kind has its turn.
        return Junk.values()[wreck.born / 24 % Junk.values().length];
    }

    private Transformation floats(Wreck wreck, double now) {
        Junk junk = junk(wreck);
        double up = soft((now - wreck.born) / EmperorFight.BOBS), way = wreck.way(now);
        Quaternionf turn = new Quaternionf()
                .rotateY((float) (way + .02 * now))
                .rotateX(.18f * (float) Math.sin(now * .13))
                .rotateZ(.22f * (float) Math.sin(now * .1 + 1));
        double y = junk.floats - 3 * (1 - up) + .12 * Math.sin(now * .16);
        return held(spot(wreck.x(now), y, wreck.z(now)), turn, junk.size);
    }

    private void wrecks() {
        int now = fight.now();
        for (Wreck wreck : fight.wrecks)
            if (wreck.broke < 0)
                afloat.computeIfAbsent(wreck, w -> {
                    sprays(w.x(now), 0, w.z(now), 3.4);
                    world.playSound(at(w.x(now), 0, w.z(now)), Sound.ENTITY_GENERIC_SPLASH, 2, .6f);
                    return model(junk(w).model, floats(w, now));
                });
        afloat.entrySet().removeIf(entry -> {
            Wreck wreck = entry.getKey();
            if (wreck.broke < 0 && fight.wrecks.contains(wreck)) {
                if (now % 2 == 0) glide(entry.getValue(), floats(wreck, now + 2), 2);
                return false;
            }
            if (fight.act() == Act.WHIRL && fight.at() < EmperorFight.OVER) {
                breaks(wreck);
                entry.getValue().remove();
            } else shrinks(entry.getValue());
            return true;
        });
    }

    /** It breaks on somebody, or his claws break it. */
    private void breaks(Wreck wreck) {
        double x = wreck.x(fight.now()), z = wreck.z(fight.now());
        boolean wood = junk(wreck) != Junk.MINE;
        for (int i = 0; i < 6; i++) {
            double way = i * Math.PI / 3 + some(.4), far = 1.6 + 2 * Math.random();
            new Flight(
                            wood ? "fx/glebiny_deska" : "fx/glebiny_koral_a",
                            wood ? 1.5f : .5f,
                            spot(x, 1.2, z),
                            spot(x + far * Math.sin(way), .2, z + far * Math.cos(way)),
                            10 + i % 4,
                            1.4)
                    .turned(facing(some(3)), some(.5))
                    .stays(14)
                    .flies();
        }
        if (wood) rubble(x, 1.2, z, Material.SPRUCE_PLANKS, 60, .9);
        else puff(at(x, 1, z), "klasyka_wybuch", PLAIN, 5, 5, 2, 8, false);
        sprays(x, 0, z, 4);
        world.playSound(at(x, 1, z), Sound.ENTITY_ZOMBIE_BREAK_WOODEN_DOOR, wood ? 1.4f : .4f, .9f);
        world.playSound(at(x, 1, z), Sound.ENTITY_GENERIC_EXPLODE, wood ? .5f : 1.6f, 1.2f);
    }

    // ---------------------------------------------------------------- under the sand

    /** The sand over him moves, wherever he goes. */
    private void mound() {
        if (!fight.buried()) {
            if (mound != null) mound.remove();
            mound = null;
            return;
        }
        double wide = 6 + .4 * Math.sin(clock * .3);
        if (mound == null) mound = paint("wydmy_krag", PLAIN, 0, .1, 0, mounds(1));
        if (clock % 2 == 0) glide(mound, mounds(wide), 2);
        rubble(fight.x, .15, fight.z, Material.SAND, 9, 1.5);
        if (clock % 9 == 0) dust(fight.x - 1.6 * Math.sin(fight.faces), fight.z - 1.6 * Math.cos(fight.faces), 2.6);
        if (clock % 8 == 0) world.playSound(at(fight.x, 0, fight.z), Sound.BLOCK_SAND_BREAK, 2, .5f);
        if (clock % 24 == 0) world.playSound(at(fight.x, 0, fight.z), Sound.ENTITY_WARDEN_DIG, 1, .8f);
    }

    private Transformation mounds(double wide) {
        Transformation how = sized(wide, 1, wide, clock * .09);
        how.getTranslation().set((float) fight.x, 0, (float) fight.z);
        return how;
    }

    // ---------------------------------------------------------------- the end

    /** The last wave, so far south; it goes back with him from {@code turns} on. */
    void fetches(double along, double next, boolean first, boolean over) {
        if (first) last = new Surf(along, 5.4, 10);
        if (last == null) return;
        if (over) {
            last.ends(along);
            last = null;
        } else last.step(along, next);
    }

    /** One tick after he has fallen. */
    void mourns() {
        flies();
    }

    @Override
    void clear() {
        super.clear();
        springs.forEach(spring -> spring.shines(false));
        reefs.values().forEach(Reef::remove);
        reefs.clear();
        surfs.values().forEach(Surf::remove);
        surfs.clear();
        orbs.values().forEach(Orb::remove);
        orbs.clear();
        afloat.values().forEach(ItemDisplay::remove);
        afloat.clear();
        pool.forEach(ItemDisplay::remove);
        pool.clear();
        if (mound != null) mound.remove();
        mound = null;
        if (last != null) last.remove();
        last = null;
    }
}
