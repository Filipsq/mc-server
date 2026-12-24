package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.WyrmFight.Fall;
import pl.mchosting.server.legendy.WyrmFight.Fire;
import pl.mchosting.server.legendy.WyrmFight.Heart;
import pl.mchosting.server.legendy.WyrmFight.Mark;
import pl.mchosting.server.legendy.WyrmFight.Rock;
import pl.mchosting.server.legendy.WyrmFight.Wave;

/**
 * Everything in the {@link Lair} that is not Skeld himself: the red marks, shards and rocks that come down, the hearts of
 * his armour, the fires, the wall of snow and his breath. After every tick it looks what the {@link WyrmFight} has there
 * now, so nothing is left behind when an act ends. The models are made by {@code resourcepack/legendy_lair.py}.
 */
final class WyrmProps {
    /** What the models are called after {@code lair_}. */
    static final List<String> MODELS = List.of(
            "rock", "rock_c", "shard", "snow_a", "snow_b", "snow_c", "heart", "heart_c", "fire", "flame", "tongue",
            "ring", "beam");

    /** Blocks to a side of a model that is one block large, for everything in the lair. */
    private static final float ROCK = 1.5f, SHARD = 1.5f, HEART = 1.3f, FIRE = 1.1f, SNOW = 2.6f;
    /** Ticks something falls, and from how high. */
    private static final int FLIGHT = 9;

    private static final float SKY = 24;
    /** The colours of his breath, from its heart outwards. */
    private static final int CORE = 0xf4fdff, BREATH = 0x9fe6ff, HALO = 0x4cb4f2;
    /** The outline of a fire that burns. */
    private static final int EMBER = 0xffa038;
    /** What flows from the hearts of his armour to him, in the colour of the hearts. */
    private static final int BLOOD = 0xf08cff;
    /** How many clouds of it are on their way at once. */
    private static final int PUFFS = 16, TONGUES = 7;

    private final World world;
    private final Location middle;
    private final WyrmFight fight;

    private final Map<Mark, Drawn> marks = new IdentityHashMap<>();
    private final Map<Fall, Falling> falls = new IdentityHashMap<>();
    private final Map<Rock, ItemDisplay> rocks = new IdentityHashMap<>();
    private final Map<Heart, ItemDisplay> hearts = new IdentityHashMap<>();
    private final Map<Fire, Hearth> fires = new IdentityHashMap<>();
    private final List<ItemDisplay> puffs = new ArrayList<>(), tongues = new ArrayList<>(), beams = new ArrayList<>();
    private final List<Splash> splashes = new ArrayList<>();
    /** The rocks and hearts whose cracks show already. */
    private final Set<Object> torn = Collections.newSetFromMap(new IdentityHashMap<>());

    private Snow snow;
    /** Ticks this has been here: shapes fade also when the fight is over. */
    private int clock;

    /** Marks on the floor and how many ticks they warn. */
    private record Drawn(DangerMarks signs, int born, int hit) {
        void step(int now) {
            signs.step(frames(hit - now), frames(hit - born));
        }

        /** Fills like the others, but does not flash at the end: what is coming still has a way to go. */
        void announce(int now) {
            signs.step(Math.max(2, frames(hit - now)), frames(hit - born));
        }

        private static int frames(int ticks) {
            return Math.max(0, (ticks + 4) / 5);
        }
    }

    /** A shard or a rock on its way, and the circle it comes down in. */
    private static final class Falling {
        final DangerMarks.Circle circle;
        ItemDisplay body;

        Falling(DangerMarks.Circle circle) {
            this.circle = circle;
        }
    }

    /** A bowl of embers, and what is to be seen of it while it burns. */
    private record Hearth(ItemDisplay bowl, List<ItemDisplay> blaze) {}

    /** How a sheet of snow leans: how far before the wall its foot is and how high, how steep it is and how long. */
    private record Lean(float out, float low, float steep, float tall) {}

    /** At the foot of the wall, at its crest, and the slope behind it. */
    private static final List<Lean> LEANS = List.of(
            new Lean(2.3f, -.1f, .8f, 3.5f), new Lean(.75f, 1.75f, 1, 3.5f), new Lean(-4.7f, -.1f, 1.03f, 4.5f));

    /** The wall of snow: its marks until it comes, then its yards. */
    private static final class Snow {
        final Wave wave;
        final Drawn marks;
        final List<ItemDisplay> yards = new ArrayList<>();
        /** Painted snow that leans against the wall: every {@link #LEANS} for each two yards. */
        final List<ItemDisplay> sheets = new ArrayList<>();

        Snow(Wave wave, Drawn marks) {
            this.wave = wave;
            this.marks = marks;
        }

        void remove() {
            marks.signs.remove();
            yards.forEach(ItemDisplay::remove);
            sheets.forEach(ItemDisplay::remove);
        }
    }

    /** A flat shape that spreads over the floor, stays for a while and fades away. */
    private record Splash(ItemDisplay display, String model, int color, int born, int stays) {}

    /** @param middle the middle of the arena, on the floor */
    WyrmProps(Location middle, WyrmFight fight) {
        this.middle = middle.clone();
        this.middle.setYaw(0);
        this.middle.setPitch(0);
        world = middle.getWorld();
        this.fight = fight;
    }

    Location at(double x, double y, double z) {
        return middle.clone().add(x, y, z);
    }

    // ---------------------------------------------------------------- every tick

    void tick() {
        clock++;
        marks();
        falls();
        rocks();
        hearts();
        fires();
        snow();
        splashes.removeIf(this::fades);
    }

    private void marks() {
        int now = fight.now();
        for (Mark mark : fight.marks) marks.computeIfAbsent(mark, m -> draw(m.ground(), m.order(), m.born(), m.hit()));
        marks.entrySet().removeIf(entry -> {
            boolean gone = !fight.marks.contains(entry.getKey());
            if (gone) entry.getValue().signs.remove();
            else entry.getValue().step(now);
            return gone;
        });
    }

    private Drawn draw(DangerShape.Ground ground, DangerShape.Order order, int born, int hit) {
        int waves = Math.max(1, Drawn.frames(hit - born) - 2);
        return new Drawn(new DangerMarks(middle, DangerShape.of(ground, order, Lair.SIDE, waves)), born, hit);
    }

    private void falls() {
        int now = fight.now();
        for (Fall fall : fight.falls)
            if (now < fall.hit() && !falls.containsKey(fall))
                falls.put(fall, new Falling(new DangerMarks.Circle(at(fall.x(), 0, fall.z()), fall.radius(), now)));
        for (Iterator<Map.Entry<Fall, Falling>> it = falls.entrySet().iterator(); it.hasNext(); ) {
            var entry = it.next();
            Fall fall = entry.getKey();
            Falling falling = entry.getValue();
            int left = fall.hit() - now;
            if (left % 5 == 0 && left > 0) falling.circle.grow(1 - (left - 5) / (float) (fall.hit() - fall.born()), 5);
            if (falling.body == null && left <= FLIGHT + 1)
                falling.body = fall.rock()
                        ? prop("lair_rock", fall.x(), SKY, fall.z(), turned(fall), ROCK)
                        : prop("lair_shard", fall.x(), SKY, fall.z(), turned(fall), SHARD);
            else if (left == FLIGHT) {
                float size = fall.rock() ? ROCK : SHARD;
                // The tip of a shard goes into the ice.
                move(falling.body, 0, fall.rock() ? 0 : -.35f, 0, turned(fall), size, FLIGHT - 1);
            }
            if (left > 0 && fight.falls.contains(fall)) continue;
            falling.circle.remove();
            it.remove();
            if (falling.body == null) continue;
            if (left > 0) {
                falling.body.remove();
                continue;
            }
            Rock stays = fight.rocks.stream()
                    .filter(rock -> rock.x == fall.x() && rock.z == fall.z())
                    .findFirst()
                    .orElse(null);
            if (stays == null) falling.body.remove();
            else rocks.put(stays, falling.body);
            landed(fall);
        }
    }

    private static float turned(Fall fall) {
        return (float) (fall.x() * 1.7 + fall.z());
    }

    private void landed(Fall fall) {
        Location spot = at(fall.x(), .3, fall.z());
        crumbs(spot, fall.rock() ? 70 : 26, fall.rock() ? 1.2 : .5);
        world.spawnParticle(Particle.SNOWFLAKE, spot, fall.rock() ? 40 : 14, 1, .5, 1, .08);
        world.playSound(spot, Sound.BLOCK_GLASS_BREAK, 1.3f, fall.rock() ? .5f : 1.1f);
        if (fall.rock()) {
            splash("zima_pekniecia", fall.x(), fall.z(), 6, 3, 60, BREATH);
            world.playSound(spot, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 1.6f, .7f);
            world.spawnParticle(Particle.CLOUD, spot, 24, 1.4, .2, 1.4, .06);
        }
    }

    private void rocks() {
        rocks.entrySet().removeIf(entry -> {
            Rock rock = entry.getKey();
            ItemDisplay body = entry.getValue();
            if (!fight.rocks.contains(rock)) {
                Location spot = at(rock.x, 1.6, rock.z);
                crumbs(spot, 90, 1.1);
                world.spawnParticle(Particle.CLOUD, spot, 20, 1, 1, 1, .05);
                world.playSound(spot, Sound.BLOCK_GLASS_BREAK, 1.8f, .55f);
                world.playSound(spot, Sound.BLOCK_DEEPSLATE_BREAK, 1.6f, .6f);
                body.remove();
                return true;
            }
            if (rock.cracked && torn.add(rock)) {
                body.setItemStack(item("lair_rock_c"));
                crumbs(at(rock.x, 2.6, rock.z), 40, .9);
                world.playSound(at(rock.x, 1, rock.z), Sound.BLOCK_GLASS_BREAK, 1.4f, .8f);
            }
            return false;
        });
    }

    private void hearts() {
        int now = fight.now();
        for (Heart heart : fight.hearts)
            if (heart.whole() && !hearts.containsKey(heart)) {
                ItemDisplay body = prop("lair_heart", heart.x, -2.6f, heart.z, 0, HEART);
                // Golden like everything that is to be hit, and to be seen from everywhere.
                body.setGlowColorOverride(Color.fromRGB(RigBoss.OPEN));
                body.setGlowing(true);
                hearts.put(heart, body);
                crumbs(at(heart.x, .2, heart.z), 30, .6);
                world.playSound(at(heart.x, 0, heart.z), Sound.BLOCK_AMETHYST_CLUSTER_PLACE, 1.6f, .5f);
            }
        hearts.entrySet().removeIf(entry -> {
            Heart heart = entry.getKey();
            ItemDisplay body = entry.getValue();
            if (heart.whole() && fight.hearts.contains(heart)) {
                // It beats: a push every second and a slow turn in between.
                if (now % 5 == 0) {
                    float beat = now % 20 == 0 ? 1.16f : now % 20 == 5 ? .96f : 1;
                    move(body, 0, 0, 0, now * .05f, HEART * beat, 5);
                }
                return false;
            }
            Location spot = at(heart.x, 1.5, heart.z);
            crumbs(spot, 60, .6);
            world.spawnParticle(Particle.END_ROD, spot, 26, .3, .4, .3, .16);
            world.spawnParticle(Particle.FLASH, spot, 1, 0, 0, 0, 0, Color.fromRGB(BLOOD));
            world.playSound(spot, Sound.BLOCK_AMETHYST_CLUSTER_BREAK, 2, .6f);
            world.playSound(spot, Sound.BLOCK_GLASS_BREAK, 1.6f, .7f);
            body.remove();
            return true;
        });
    }

    /** A blow has cracked a heart. */
    void cracked(Heart heart) {
        ItemDisplay body = hearts.get(heart);
        if (body == null) return;
        Location spot = at(heart.x, 1.5, heart.z);
        crumbs(spot, 12, .4);
        world.playSound(spot, Sound.BLOCK_AMETHYST_BLOCK_HIT, 1.4f, .6f + (float) heart.health * .6f);
        if (heart.health < .55 && torn.add(heart)) body.setItemStack(item("lair_heart_c"));
    }

    ItemDisplay heart(Heart heart) {
        return hearts.get(heart);
    }

    /** What streams from the hearts to him. */
    void feed(Location chest) {
        for (Heart heart : hearts.keySet())
            world.spawnParticle(
                    Particle.TRAIL,
                    at(heart.x, 1.7, heart.z),
                    2,
                    .2,
                    .2,
                    .2,
                    new Particle.Trail(chest, Color.fromRGB(BLOOD), 16));
    }

    private void fires() {
        for (Fire fire : fight.fires)
            if (!fires.containsKey(fire)) {
                fires.put(fire, new Hearth(prop("lair_fire", fire.x, 0, fire.z, .4f, FIRE), new ArrayList<>()));
                world.spawnParticle(Particle.CLOUD, at(fire.x, .5, fire.z), 10, .4, .3, .4, .03);
            }
        fires.entrySet().removeIf(entry -> {
            Fire fire = entry.getKey();
            Hearth hearth = entry.getValue();
            boolean there = fight.fires.contains(fire), burns = !hearth.blaze.isEmpty();
            if (there && fire.lit) {
                if (!burns) light(fire, hearth);
                else if (fight.now() % 6 == 0) {
                    world.spawnParticle(Particle.FLAME, at(fire.x, 1.7, fire.z), 3, .3, .3, .3, .02);
                    world.spawnParticle(Particle.LAVA, at(fire.x, 1.5, fire.z), 1);
                }
            } else if (burns) {
                hearth.blaze.forEach(ItemDisplay::remove);
                hearth.blaze.clear();
                Location spot = at(fire.x, 1.4, fire.z);
                world.spawnParticle(Particle.LARGE_SMOKE, spot, 24, .3, .4, .3, .04);
                world.playSound(spot, Sound.BLOCK_FIRE_EXTINGUISH, 1.6f, .7f);
            }
            if (!there) hearth.bowl.remove();
            return !there;
        });
    }

    private void light(Fire fire, Hearth hearth) {
        ItemDisplay flame = prop("lair_flame", fire.x, 1.4f, fire.z, 0, 1);
        flame.setBillboard(Display.Billboard.VERTICAL);
        shape(flame, 0, 1.4f, 0, 0, 1.8f, 2, 1.8f, 0);
        // Darkness ends all sight fifteen blocks away, but not that of an outline: the next fire can be found.
        flame.setGlowColorOverride(Color.fromRGB(EMBER));
        flame.setGlowing(true);
        ItemDisplay ring = prop("lair_ring", fire.x, .06f, fire.z, 0, 1);
        // Its line lies 22 of 16 units from its middle.
        float wide = (float) Fire.WARM * 16 / 22;
        shape(ring, 0, .06f, 0, 0, wide, 1, wide, 0);
        hearth.blaze.addAll(List.of(flame, ring));
        world.playSound(at(fire.x, 1, fire.z), Sound.ITEM_FIRECHARGE_USE, 1.2f, .7f);
        world.spawnParticle(Particle.FLAME, at(fire.x, 1.6, fire.z), 24, .3, .4, .3, .05);
    }

    // ---------------------------------------------------------------- the avalanche

    private void snow() {
        Wave wave = fight.wave;
        if (snow != null && snow.wave != wave) {
            snow.remove();
            snow = null;
        }
        if (wave == null) return;
        int now = fight.now();
        if (snow == null) {
            snow = new Snow(
                    wave,
                    draw((x, z) -> Lair.inside(x, z) && wave.hits(z), (x, z) -> wave.way * x, wave.born, wave.start));
            Location cliff = at(-wave.way * Lair.SIDE, 6, 2);
            world.playSound(cliff, Sound.BLOCK_POWDER_SNOW_BREAK, 4, .5f);
            world.playSound(cliff, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, .5f, .6f);
        }
        if (now < wave.start) {
            snow.marks.announce(now);
            // Snow that comes loose up there says from where it comes.
            for (int i = 0; i < 6; i++) {
                Location cliff = at(-wave.way * (Lair.SIDE + 1), 7, Lair.NORTH + 26 * Math.random());
                world.spawnParticle(Particle.CLOUD, cliff, 0, wave.way * .2, -.5, 0, .5);
            }
            return;
        }
        if (snow.yards.isEmpty())
            for (int side = -1; side <= 1; side += 2) {
                for (double z = wave.gap + side * (Wave.GAP + SNOW / 2);
                        z > Lair.NORTH - 1 && z < Lair.SOUTH + 1;
                        z += side * SNOW) {
                    String model = "lair_snow_" + "abc".charAt(Math.floorMod((int) Math.round(z), 3));
                    snow.yards.add(prop(model, 0, 0, z, 0, SNOW));
                }
                for (double z = wave.gap + side * (Wave.GAP + SNOW);
                        z > Lair.NORTH - SNOW && z < Lair.SOUTH + SNOW;
                        z += side * 2 * SNOW) for (int i = 0; i < LEANS.size(); i++) snow.sheets.add(sheet(z));
            }
        int step = now - wave.start;
        if (step % 5 == 0 || step == 1) {
            // Where it will be when the client is there: a wall that jerks does not frighten anybody.
            double x = wave.x(step == 0 ? now : now + 5);
            for (int i = 0; i < snow.yards.size(); i++) {
                float high = SNOW * (1 + .12f * (float) Math.sin(step * .9 + i * 2));
                float yaw = (float) (wave.way * Math.PI / 2);
                shape(snow.yards.get(i), (float) x, high, 0, yaw, SNOW, high, SNOW, step == 0 ? 0 : 5);
            }
            for (int i = 0; i < snow.sheets.size(); i++)
                lean(
                        snow.sheets.get(i),
                        LEANS.get(i % LEANS.size()),
                        (float) x,
                        wave.way,
                        step * .9 + i * 1.7,
                        step == 0 ? 0 : 5);
        }
        double x = wave.x(now);
        snow.marks.signs.wipe((px, pz) -> px * wave.way < x * wave.way);
        for (ItemDisplay yard : snow.yards) {
            double z = yard.getZ() - middle.getZ();
            if (Math.random() < .5)
                world.spawnParticle(Particle.CLOUD, at(x + wave.way, .4 + 3 * Math.random(), z), 1, .4, .3, 1.1, .05);
            if (Math.random() < .3)
                world.spawnParticle(
                        Particle.BLOCK, at(x + wave.way, .4, z), 5, .3, .2, 1, Material.SNOW_BLOCK.createBlockData());
        }
        if (step % 6 == 0) {
            world.playSound(at(x, 1, 2), Sound.BLOCK_SNOW_BREAK, 3, .5f);
            world.playSound(at(x, 1, 2), Sound.ENTITY_RAVAGER_STEP, 2, .5f);
        }
    }

    private ItemDisplay sheet(double z) {
        return world.spawn(at(0, 0, z), ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(WeaponItems.shape("zima_lawina", 0xffffff));
            e.setBrightness(new Display.Brightness(15, 15));
        });
    }

    /** @param x where the wall is, with the snow in front of it on the side of {@code way} */
    private static void lean(ItemDisplay sheet, Lean lean, float x, int way, double phase, int blend) {
        float tall = lean.tall + .35f * (float) Math.sin(phase), side = way * Math.signum(lean.out);
        // The picture lies flat with its lower edge towards +z and is two blocks wide and one deep.
        Quaternionf turn = new Quaternionf().rotateY(side * (float) Math.PI / 2).rotateX(lean.steep);
        Vector3f foot = new Vector3f(0, 0, tall / 2);
        turn.transform(foot);
        sheet.setInterpolationDelay(0);
        sheet.setInterpolationDuration(blend);
        sheet.setTransformation(new Transformation(
                new Vector3f(x + way * lean.out, lean.low, 0).sub(foot),
                turn,
                new Vector3f(SNOW * 1.04f, 1, tall),
                // An item display draws its item turned half a circle.
                new Quaternionf().rotateY((float) Math.PI)));
    }

    // ---------------------------------------------------------------- his breath

    /**
     * Draws the breath from the mouth along the floor, up to the first rock in its way.
     *
     * @param mouth in blocks from the middle of the arena, or null when he does not breathe
     */
    void breathe(Vector3f mouth) {
        if (mouth == null) {
            puffs.forEach(ItemDisplay::remove);
            puffs.clear();
            tongues.forEach(ItemDisplay::remove);
            tongues.clear();
            beams.forEach(ItemDisplay::remove);
            beams.clear();
            return;
        }
        double sin = Math.sin(fight.breath), cos = Math.cos(fight.breath);
        double far = fight.reach(fight.breath);
        double fromX = mouth.x, fromZ = mouth.z;
        double endX = WyrmFight.MOUTH_X + far * sin, endZ = WyrmFight.MOUTH_Z + far * cos;
        boolean first = puffs.isEmpty();
        // It drops from his jaws to the floor in the first third and then runs along it.
        Vector3f lands =
                new Vector3f((float) (fromX + (endX - fromX) * LANDS), .5f, (float) (fromZ + (endZ - fromZ) * LANDS));
        Vector3f end = new Vector3f((float) endX, .5f, (float) endZ);
        beam(0, mouth, lands, 1.5f, 1.5f);
        beam(1, mouth, lands, 2.6f, 2.6f);
        beam(2, lands, end, 2.7f, 1.7f);
        beam(3, lands, end, 4.4f, 2.6f);
        for (int i = 0; i < PUFFS; i++) {
            double k = (i + Math.random() * .8) / PUFFS, drop = Math.min(1, k / LANDS);
            float size = (float) (1.5 + 2.9 * k + .6 * Math.random());
            Location spot = at(
                    fromX + (endX - fromX) * k + (Math.random() - .5) * .5,
                    mouth.y + (size * .3 - mouth.y) * drop * (2 - drop) + (Math.random() - .5) * .3,
                    fromZ + (endZ - fromZ) * k + (Math.random() - .5) * .5);
            if (first) {
                int color = i % 4 == 0 ? CORE : i % 2 == 0 ? BREATH : HALO;
                ItemDisplay puff = glow(spot, i % 5 == 4 ? "cloud" : "glow", color);
                puff.setTeleportDuration(2);
                puffs.add(puff);
            }
            ItemDisplay puff = puffs.get(i);
            if (!first) puff.teleport(spot);
            shape(puff, 0, 0, 0, 0, size, size, size, first ? 0 : 2);
        }
        for (int i = 0; i < TONGUES; i++) {
            double k = .34 + .66 * (i + Math.random() * .5) / TONGUES;
            Location spot = at(
                    fromX + (endX - fromX) * k + (Math.random() - .5) * .8,
                    0,
                    fromZ + (endZ - fromZ) * k + (Math.random() - .5) * .8);
            if (first) {
                ItemDisplay tongue = prop("lair_tongue", 0, 0, 0, 0, 1);
                tongue.setBillboard(Display.Billboard.VERTICAL);
                tongue.setTeleportDuration(2);
                tongues.add(tongue);
            }
            float size = (float) (1.7 + .8 * Math.random());
            tongues.get(i).teleport(spot);
            shape(tongues.get(i), 0, 0, 0, 0, size, size * 1.15f, size, first ? 0 : 2);
        }
        Location spray = at(endX, .6, endZ);
        world.spawnParticle(Particle.SNOWFLAKE, spray, 8, .8, .6, .8, .12);
        world.spawnParticle(Particle.CLOUD, spray, 3, .7, .4, .7, .06);
        Rock rock = fight.stopping(fight.breath);
        if (rock != null)
            // It parts on the rock and rushes past whoever hides behind it.
            for (int side = -1; side <= 1; side += 2) {
                double wide = side * (Rock.RADIUS + .5);
                for (int i = 0; i < 4; i++)
                    world.spawnParticle(
                            i == 0 ? Particle.CLOUD : Particle.SNOWFLAKE,
                            at(rock.x + cos * wide, .3 + 2.6 * Math.random(), rock.z - sin * wide),
                            0,
                            sin + side * cos * .12,
                            .02,
                            cos - side * sin * .12,
                            .9 + .4 * Math.random());
            }
        // Where it has been, the floor wears flowers of frost for a while.
        if (++trail % 2 == 0)
            for (double k = LANDS + .3 * Math.random(); k < 1; k += .33)
                splash(
                        "lod_szron",
                        fromX + (endX - fromX) * k,
                        fromZ + (endZ - fromZ) * k,
                        2.6 + 1.6 * Math.random(),
                        3,
                        34,
                        0xffffff);
        for (int i = 0; i < 5; i++) {
            double speed = .7 + .5 * Math.random();
            world.spawnParticle(
                    Particle.SNOWFLAKE,
                    at(fromX, mouth.y, fromZ),
                    0,
                    sin + (Math.random() - .5) * .2,
                    -mouth.y / 9 + (Math.random() - .5) * .2,
                    cos + (Math.random() - .5) * .2,
                    speed);
        }
    }

    /** The share of its way after which the breath is down on the floor. */
    private static final float LANDS = .36f;

    private int trail;

    /** One stretch of the breath, turned about its own middle at random, so that it never stands still. */
    private void beam(int index, Vector3f from, Vector3f to, float wide, float high) {
        boolean first = beams.size() <= index;
        if (first) beams.add(prop("lair_beam", 0, 0, 0, 0, 1));
        ItemDisplay display = beams.get(index);
        Vector3f way = new Vector3f(to).sub(from);
        float far = way.length(), swell = .85f + .3f * (float) Math.random();
        Quaternionf turn = new Quaternionf().rotationTo(new Vector3f(0, 0, 1), way.normalize());
        if (wide == high) turn.rotateZ((float) (Math.random() * Math.PI / 4));
        display.setInterpolationDelay(0);
        display.setInterpolationDuration(first ? 0 : 2);
        display.setTransformation(new Transformation(
                new Vector3f(from).lerp(to, .5f),
                turn.rotateY((float) Math.PI),
                // The model is three blocks long.
                new Vector3f(wide * swell, high * swell, far / 3),
                new Quaternionf()));
    }

    // ---------------------------------------------------------------- shapes

    /** Cracks, a shock or a ring on the floor, spreading over {@code grows} ticks to {@code size} blocks. */
    void splash(String shape, double x, double z, double size, int grows, int stays, int color) {
        Location spot = at(x, .07 + .03 * Math.random(), z);
        ItemDisplay display = world.spawn(spot, ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(WeaponItems.shape(shape, color));
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTransformation(sized((float) size * .2f, 0));
        });
        splashes.add(new Splash(display, shape, color, clock, stays));
        later(display, sized((float) size, 0), grows);
    }

    private static Transformation sized(float size, float yaw) {
        return new Transformation(
                new Vector3f(), new Quaternionf().rotateY(yaw), new Vector3f(size, 1, size), new Quaternionf());
    }

    /** Something the server moves right after it has put it into the world: the client needs a tick in between. */
    private final List<Runnable> soon = new ArrayList<>();

    private void later(ItemDisplay display, Transformation to, int ticks) {
        soon.add(() -> {
            display.setInterpolationDelay(0);
            display.setInterpolationDuration(ticks);
            display.setTransformation(to);
        });
    }

    /** Moves on what was spawned in the last tick. */
    void settle() {
        List<Runnable> due = List.copyOf(soon);
        soon.clear();
        due.forEach(Runnable::run);
    }

    private boolean fades(Splash splash) {
        int left = splash.born + splash.stays - clock;
        if (left <= 0) {
            splash.display.remove();
            return true;
        }
        // Every shape has three paler pictures of itself.
        if (left % 3 == 0 && left <= 9)
            splash.display.setItemStack(WeaponItems.shape(splash.model + "_" + (4 - left / 3), splash.color));
        return false;
    }

    /** Pieces of ice fly about. */
    void crumbs(Location spot, int count, double wide) {
        world.spawnParticle(Particle.BLOCK, spot, count, wide, wide * .6, wide, Material.PACKED_ICE.createBlockData());
        world.spawnParticle(
                Particle.BLOCK, spot, count / 3, wide, wide * .6, wide, Material.SNOW_BLOCK.createBlockData());
    }

    private static ItemStack item(String model) {
        ItemStack item = new ItemStack(Material.CARVED_PUMPKIN);
        item.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "legendy/" + model)));
        return item;
    }

    private ItemDisplay glow(Location spot, String shape, int color) {
        return world.spawn(spot, ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(WeaponItems.shape(shape, color));
            e.setBillboard(Display.Billboard.CENTER);
            e.setBrightness(new Display.Brightness(15, 15));
        });
    }

    /** One of the models of the lair, its foot {@code y} blocks over a spot of the floor. */
    private ItemDisplay prop(String model, double x, double y, double z, float yaw, float size) {
        return world.spawn(at(x, 0, z), ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(item(model));
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setBrightness(new Display.Brightness(15, 15));
            shape(e, 0, (float) y + size, 0, yaw, size, size, size, 0);
        });
    }

    /** The same for one that is there already; {@code x} and {@code z} from where it stands. */
    private static void move(ItemDisplay display, float x, float y, float z, float yaw, float size, int blend) {
        shape(display, x, y + size, z, yaw, size, size, size, blend);
    }

    private static void shape(
            ItemDisplay display, float x, float y, float z, float yaw, float wide, float high, float deep, int blend) {
        display.setInterpolationDelay(0);
        display.setInterpolationDuration(blend);
        display.setTransformation(new Transformation(
                new Vector3f(x, y, z),
                // An item display draws its item turned half a circle.
                new Quaternionf().rotateY(yaw + (float) Math.PI),
                new Vector3f(wide, high, deep),
                new Quaternionf()));
    }

    /** The fight is over: only what lies on the floor fades away on its own. */
    void clear() {
        breathe(null);
        marks.values().forEach(drawn -> drawn.signs.remove());
        marks.clear();
        falls.values().forEach(falling -> {
            falling.circle.remove();
            if (falling.body != null) falling.body.remove();
        });
        falls.clear();
        rocks.values().forEach(ItemDisplay::remove);
        rocks.clear();
        hearts.values().forEach(ItemDisplay::remove);
        hearts.clear();
        fires.values().forEach(hearth -> {
            hearth.bowl.remove();
            hearth.blaze.forEach(ItemDisplay::remove);
        });
        fires.clear();
        if (snow != null) snow.remove();
        snow = null;
        torn.clear();
    }

    /** One tick after the end of the fight. */
    void fade() {
        clock++;
        splashes.removeIf(this::fades);
    }

    void remove() {
        clear();
        splashes.forEach(splash -> splash.display.remove());
        splashes.clear();
        soon.clear();
    }
}
