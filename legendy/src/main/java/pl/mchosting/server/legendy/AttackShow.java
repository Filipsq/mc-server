package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.joml.Matrix4f;
import pl.mchosting.server.legendy.Staging.Cell;
import pl.mchosting.server.legendy.Staging.Kind;

/**
 * Draws a boss attack in the arena: red marks on the floor during the windup ({@link DangerMarks}), then broken
 * ground, thrown blocks, erupting spikes or beams when the attack lands. Who is hit is decided by the
 * {@link DangerShape} that is drawn.
 * One step is five ticks, like the rest of the fight.
 */
final class AttackShow {
    private record Look(Material solid, Material scar, Material beam, Particle spark) {}

    private static final Look[] LOOKS = {
        new Look(Material.MOSSY_COBBLESTONE, Material.COARSE_DIRT, Material.REDSTONE_BLOCK, Particle.CRIT),
        new Look(Material.CUT_SANDSTONE, Material.RED_SANDSTONE, Material.OCHRE_FROGLIGHT, Particle.END_ROD),
        new Look(Material.PACKED_ICE, Material.BLUE_ICE, Material.SEA_LANTERN, Particle.SNOWFLAKE),
        new Look(Material.TUBE_CORAL_BLOCK, Material.DARK_PRISMARINE, Material.SEA_LANTERN, Particle.SPLASH),
        new Look(Material.RED_MUSHROOM_BLOCK, Material.PODZOL, Material.VERDANT_FROGLIGHT, Particle.SPORE_BLOSSOM_AIR),
        new Look(Material.MAGMA_BLOCK, Material.COAL_BLOCK, Material.SHROOMLIGHT, Particle.LAVA),
        new Look(Material.BAMBOO_BLOCK, Material.STRIPPED_BAMBOO_BLOCK, Material.SHROOMLIGHT, Particle.FLAME),
        new Look(Material.AMETHYST_BLOCK, Material.SMOOTH_BASALT, Material.PEARLESCENT_FROGLIGHT, Particle.WITCH),
        new Look(
                Material.LIGHT_BLUE_CONCRETE,
                Material.GRAY_CONCRETE_POWDER,
                Material.SEA_LANTERN,
                Particle.ELECTRIC_SPARK),
        new Look(Material.BLACK_CONCRETE, Material.SCULK, Material.CRYING_OBSIDIAN, Particle.SMOKE)
    };

    /** A display that collapses into {@code sink} shortly before it is removed at step {@code at}. */
    private record Fade(int at, Matrix4f sink) {}

    private final List<BlockDisplay> rocks = new ArrayList<>();
    private final List<BlockDisplay> pillars = new ArrayList<>();
    private final List<BlockDisplay> beams = new ArrayList<>();
    private final Map<Display, Fade> fading = new HashMap<>();
    private DangerMarks danger;
    private List<Cell> marks = List.of(), scars = List.of();
    private World world;
    private Location origin, boss;
    private Hazard hazard;
    private Kind kind;
    private Look look;
    /** Blocks left lying where an attack hit. */
    private static final int SCARS = 60;

    private int started, warn;

    final Shades shades = new Shades();
    private final Map<Integer, ItemDisplay> shadeModels = new HashMap<>();

    /**
     * Starts the windup of a new attack.
     *
     * @param floor the ground it will hit
     * @param impact the step it lands in
     */
    void begin(Hazard hazard, DangerShape floor, Location origin, Location boss, int now, int impact) {
        cancel();
        this.hazard = hazard;
        this.origin = origin.clone();
        this.boss = boss.clone();
        world = origin.getWorld();
        kind = Staging.kind(hazard.zone(), hazard.move());
        look = LOOKS[hazard.zone()];
        started = now;
        warn = impact - now;
        List<Cell> cells = Staging.cells(hazard);
        danger = new DangerMarks(origin, floor);
        scars = Staging.marks(cells, SCARS, hazard.x(), hazard.z());
        marks = Staging.marks(
                cells,
                switch (kind) {
                    case HURL -> 6;
                    case BEAM -> 10;
                    case CLEAVE -> 24;
                    case ERUPT -> 44;
                },
                hazard.x(),
                hazard.z());
        switch (kind) {
            // The boss swings a weapon of his own; the floor breaks open under it when it lands.
            case CLEAVE -> {}
            case HURL -> {
                for (int i = 0; i < marks.size(); i++) {
                    double angle = i * 2 * Math.PI / marks.size();
                    Location dig = boss.clone().add(2.6 * Math.cos(angle), -.6, 2.6 * Math.sin(angle));
                    rocks.add(block(dig, look.solid(), rock(0, .7f), 5));
                    world.spawnParticle(Particle.BLOCK, dig.clone().add(0, .9, 0), 18, .4, .2, .4, floor());
                }
                world.playSound(boss, Sound.BLOCK_GRAVEL_BREAK, 1.6f, .5f);
                world.playSound(boss, Sound.ENTITY_IRON_GOLEM_REPAIR, 1.1f, .5f);
            }
            case BEAM -> {
                for (Cell cell : marks) beams.add(block(at(cell, 0), look.beam(), beam(.08f), 0));
                world.playSound(origin, Sound.BLOCK_BEACON_POWER_SELECT, 1.3f, 1.5f);
            }
            case ERUPT -> world.playSound(origin, Sound.ENTITY_WARDEN_DIG, 1.2f, hazard.zone() == 9 ? .6f : 1.1f);
        }
    }

    /** Animates the windup. Called every step until the attack lands at {@code impact}. */
    void windup(int now, int impact) {
        if (hazard == null) return;
        int left = impact - now;
        float progress = Math.clamp((now - started) / (float) Math.max(1, impact - started), 0, 1);
        danger.step(left, warn);
        switch (kind) {
            case HURL -> {
                for (int i = 0; i < rocks.size(); i++) {
                    BlockDisplay rock = rocks.get(i);
                    Location goal = at(marks.get(i), .1);
                    double angle = i * 2 * Math.PI / rocks.size() + progress * 2.5;
                    Location hover = boss.clone()
                            .add(2.2 * Math.cos(angle), .5 + 5 * progress + i % 2 * .7, 2.2 * Math.sin(angle));
                    if (left > 2) rock.teleport(hover);
                    else if (left == 2)
                        rock.teleport(rock.getLocation().add(goal).multiply(.5).add(0, 2.5, 0));
                    else rock.teleport(goal);
                    morph(rock, rock(now * .9f + i, 1.25f), 5);
                }
                if (left == 2) world.playSound(boss, Sound.ENTITY_BREEZE_SHOOT, 1.2f, .6f);
            }
            case CLEAVE, ERUPT -> {
                if (left != 1 || !pillars.isEmpty()) return;
                for (Cell cell : marks) pillars.add(block(at(cell, 0), look.solid(), pillar(.03f), 0));
            }
            case BEAM -> {
                if (left > 2) return;
                for (BlockDisplay beam : beams)
                    world.spawnParticle(look.spark(), beam.getLocation().add(0, 5, 0), 3, .1, 3, .1, .01);
            }
        }
    }

    /** The attack lands: everything that was announced now happens at once. */
    void impact(int now) {
        if (hazard == null) return;
        danger.remove();
        for (Cell cell : scars)
            fading.put(block(at(cell, .04), look.scar(), flat(.96f), 0), new Fade(now + 7, flat(.05f)));
        for (Cell cell : marks) {
            Location point = at(cell, .3);
            switch (kind) {
                case CLEAVE -> world.spawnParticle(Particle.SWEEP_ATTACK, point.add(0, .5, 0), 1, .3, .1, .3, 0);
                case HURL -> {
                    world.spawnParticle(
                            Particle.BLOCK, point, 40, .7, .5, .7, look.solid().createBlockData());
                    world.spawnParticle(Particle.EXPLOSION, point.add(0, .6, 0), 1, 0, 0, 0, 0);
                }
                case ERUPT -> world.spawnParticle(look.spark(), point, 4, .25, .9, .25, .03);
                case BEAM -> world.spawnParticle(Particle.FLASH, point.add(0, 1, 0), 1, 0, 0, 0, 0, Color.WHITE);
            }
        }
        switch (kind) {
            case CLEAVE -> {
                for (int i = 0; i < pillars.size(); i++) {
                    morph(pillars.get(i), pillar(.5f + (i * 7 % 5) * .22f), 3);
                    fading.put(pillars.get(i), new Fade(now + 4 + i % 3, pillar(.02f)));
                }
                pillars.clear();
                world.playSound(origin, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 1.4f, .8f);
                world.playSound(origin, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 2, .5f);
                world.playSound(origin, Sound.BLOCK_ANVIL_LAND, .7f, .55f);
                world.playSound(origin, Sound.ENTITY_ZOMBIE_ATTACK_IRON_DOOR, .8f, .6f);
            }
            case HURL -> {
                for (BlockDisplay rock : rocks) {
                    morph(rock, rock(now, 1.5f).translate(0, -.25f, 0), 3);
                    fading.put(rock, new Fade(now + 6, rock(now, .05f)));
                }
                rocks.clear();
                world.playSound(origin, Sound.ENTITY_GENERIC_EXPLODE, 1.4f, .6f);
                world.playSound(origin, Sound.BLOCK_DEEPSLATE_BREAK, 2, .5f);
                world.playSound(origin, Sound.ENTITY_IRON_GOLEM_DAMAGE, 1.2f, .5f);
            }
            case ERUPT -> {
                for (int i = 0; i < pillars.size(); i++) {
                    BlockDisplay pillar = pillars.get(i);
                    morph(pillar, pillar(1.2f + (i * 7 % 5) * .45f), 3);
                    fading.put(pillar, new Fade(now + 5 + i % 3, pillar(.02f)));
                }
                pillars.clear();
                world.playSound(
                        origin, look.solid().createBlockData().getSoundGroup().getBreakSound(), 2, .6f);
                world.playSound(origin, Sound.ENTITY_WARDEN_ATTACK_IMPACT, 1.3f, .6f);
                world.playSound(origin, Sound.ENTITY_EVOKER_FANGS_ATTACK, 1.4f, .5f);
            }
            case BEAM -> {
                for (int i = 0; i < beams.size(); i++) {
                    BlockDisplay beam = beams.get(i);
                    morph(beam, beam(.75f), 2);
                    fading.put(beam, new Fade(now + 4, beam(.02f)));
                    if (hazard.zone() == 8 && i < 3) world.strikeLightningEffect(beam.getLocation());
                }
                beams.clear();
                world.playSound(origin, Sound.BLOCK_BEACON_DEACTIVATE, 1.6f, 1.4f);
                world.playSound(origin, Sound.ENTITY_LIGHTNING_BOLT_IMPACT, 1.1f, 1.2f);
                world.playSound(origin, Sound.ENTITY_FIREWORK_ROCKET_BLAST, 1.5f, .5f);
            }
        }
        hazard = null;
    }

    /** Keeps the afterimages moving and removes them in time. Called on every step of the expedition. */
    void fade(int now) {
        fading.entrySet().removeIf(entry -> {
            Fade fade = entry.getValue();
            if (now == fade.at() - 2) morph(entry.getKey(), fade.sink(), 10);
            if (now < fade.at()) return false;
            entry.getKey().remove();
            return true;
        });
    }

    /** Removes an announced attack that will not land, e.g. when the boss changes phase. */
    void cancel() {
        for (List<BlockDisplay> group : List.of(rocks, pillars, beams)) {
            group.forEach(BlockDisplay::remove);
            group.clear();
        }
        if (danger != null) danger.remove();
        hazard = null;
    }

    void clear() {
        cancel();
        fading.keySet().forEach(Display::remove);
        fading.clear();
        shades.clear();
        syncShades();
    }

    // Shadow servants

    void summon(int count, Location origin, int now) {
        if (count <= 0) return;
        this.origin = origin.clone();
        world = origin.getWorld();
        shades.summon(count, now);
        syncShades();
        world.playSound(origin, Sound.ENTITY_WARDEN_EMERGE, 1.2f, 1.5f);
    }

    /**
     * Moves the servants. {@code players} holds arena-relative x/z pairs, {@code null} for players they ignore.
     *
     * @return indexes of the players that were caught
     */
    List<Integer> prowl(List<double[]> players, int now) {
        if (shadeModels.isEmpty()) return List.of();
        List<Integer> bitten = shades.step(players, now);
        if (!bitten.isEmpty()) world.playSound(origin, Sound.ENTITY_PHANTOM_BITE, 1.4f, .6f);
        syncShades();
        return bitten;
    }

    /** Lets a player cut down the servant they are aiming at. */
    boolean strike(Location eye, double reach) {
        if (shadeModels.isEmpty()) return false;
        Shades.Shade hit = shades.strike(
                eye.getX() - origin.getX(),
                eye.getZ() - origin.getZ(),
                eye.getDirection().getX(),
                eye.getDirection().getZ(),
                reach);
        if (hit == null) return false;
        Location at = origin.clone().add(hit.x(), 1, hit.z());
        world.spawnParticle(Particle.SQUID_INK, at, 30, .3, .6, .3, .05);
        world.spawnParticle(Particle.END_ROD, at, 12, .3, .6, .3, .06);
        world.playSound(at, Sound.ENTITY_VEX_DEATH, 1.3f, .7f);
        syncShades();
        return true;
    }

    private void syncShades() {
        List<Shades.Shade> alive = shades.alive();
        shadeModels.entrySet().removeIf(entry -> {
            if (alive.stream().anyMatch(shade -> shade.id() == entry.getKey())) return false;
            world.spawnParticle(Particle.LARGE_SMOKE, entry.getValue().getLocation(), 14, .3, .7, .3, .02);
            entry.getValue().remove();
            return true;
        });
        for (Shades.Shade shade : alive) {
            Location at = origin.clone().add(shade.x(), 0, shade.z());
            at.setDirection(origin.toVector().subtract(at.toVector()));
            ItemDisplay model = shadeModels.get(shade.id());
            if (model != null) {
                Location from = model.getLocation();
                if (from.distanceSquared(at) > .001)
                    at.setDirection(at.toVector().subtract(from.toVector()));
                model.teleport(at);
                world.spawnParticle(Particle.SMOKE, at.clone().add(0, .8, 0), 5, .25, .5, .25, .01);
                continue;
            }
            ItemStack item = new ItemStack(Material.CARVED_PUMPKIN);
            item.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "legendy/foe93")));
            shadeModels.put(shade.id(), world.spawn(at, ItemDisplay.class, e -> {
                e.setPersistent(false);
                e.setItemStack(item);
                e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                e.setTeleportDuration(5);
                e.setBrightness(new Display.Brightness(4, 4));
                e.setGlowing(true);
                e.setGlowColorOverride(Color.fromRGB(0xa04bff));
                e.setTransformationMatrix(new Matrix4f().translate(0, .9f, 0).scale(1.8f));
            }));
            world.spawnParticle(Particle.REVERSE_PORTAL, at.clone().add(0, 1, 0), 40, .3, .8, .3, .05);
        }
    }

    // Building blocks

    private Location at(Cell cell, double height) {
        return origin.clone().add(cell.x(), height, cell.z());
    }

    private org.bukkit.block.data.BlockData floor() {
        return Islands.FLOOR[hazard.zone()].createBlockData();
    }

    private BlockDisplay block(Location at, Material material, Matrix4f matrix, int glide) {
        return world.spawn(at, BlockDisplay.class, e -> {
            e.setPersistent(false);
            e.setBlock(material.createBlockData());
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTeleportDuration(glide);
            e.setTransformationMatrix(matrix);
        });
    }

    private static void morph(Display display, Matrix4f matrix, int ticks) {
        display.setInterpolationDelay(0);
        display.setInterpolationDuration(ticks);
        display.setTransformationMatrix(matrix);
    }

    private static Matrix4f flat(float size) {
        return new Matrix4f().translate(-size / 2, 0, -size / 2).scale(size, .05f, size);
    }

    private static Matrix4f pillar(float height) {
        return new Matrix4f().translate(-.35f, 0, -.35f).scale(.7f, height, .7f);
    }

    private static Matrix4f beam(float width) {
        return new Matrix4f().translate(-width / 2, 0, -width / 2).scale(width, 16, width);
    }

    private static Matrix4f rock(float turn, float size) {
        return new Matrix4f()
                .translate(0, size / 2, 0)
                .rotateY(turn)
                .rotateX(turn * .7f)
                .scale(size)
                .translate(-.5f, -.5f, -.5f);
    }
}
