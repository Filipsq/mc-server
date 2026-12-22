package pl.mchosting.server.lowy;

import java.util.List;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/** The particles and sounds of a {@link ZoneShow}, for the hunters who are near. */
final class EventFx {

    private static final Particle.DustOptions GOLD = new Particle.DustOptions(Color.fromRGB(0xffc83c), 1.6f);
    private static final int[] FEATHERS = {0xe8352e, 0x2f6fe0, 0x4fc43a, 0x35c8e8, 0xf2d23c};

    /** Hunters hear an event from the far end of its zone. */
    private static final float LOUD = 5;

    private final World world;
    private final ZoneEvent event;
    private List<Player> near = List.of();

    EventFx(World world, ZoneEvent event) {
        this.world = world;
        this.event = event;
    }

    void near(List<Player> hunters) {
        near = hunters;
    }

    /** A horn, as at the start of a hunt. */
    void start() {
        for (Player player : near) {
            player.playSound(player, "item.goat_horn.sound.0", SoundCategory.NEUTRAL, .8f, 1f);
        }
    }

    private void sound(String key, Location at, double volume, double pitch) {
        for (Player player : near) {
            player.playSound(at, key, SoundCategory.NEUTRAL, (float) volume * LOUD, (float) pitch);
        }
    }

    private void puff(Particle particle, Location at, int count, double wide, double high, double speed, Object data) {
        if (near.isEmpty()) return;
        world.spawnParticle(
                particle, near, null, at.getX(), at.getY(), at.getZ(), count, wide, high, wide, speed, data, true);
    }

    private void puff(Particle particle, Location at, int count, double wide, double speed) {
        puff(particle, at, count, wide, wide / 2, speed, null);
    }

    /** Crumbs of the ground under the feet. */
    private void crumbs(Location feet, int count, double wide) {
        Block ground = feet.clone().subtract(0, .4, 0).getBlock();
        if (ground.getType().isAir()) return;
        puff(Particle.BLOCK, feet.clone().add(0, .15, 0), count, wide, .1, .1, ground.getBlockData());
    }

    /** The golden sparks of the leader. */
    void sparks(Location feet, double width, double height, int age) {
        Location middle = feet.clone().add(0, height / 2, 0);
        if (age % 2 == 0) puff(Particle.DUST, middle, 2, width * .5, height * .35, 0, GOLD);
        if (age % 5 == 0) puff(Particle.WAX_ON, middle, 2, width * .6, height * .4, 1, null);
    }

    /** An animal comes. */
    void enter(Location feet, double width, double height) {
        Location middle = feet.clone().add(0, height / 2, 0);
        switch (event.move()) {
            case DROP -> puff(Particle.CLOUD, middle, 6, .4, .03);
            case PEEK -> {
                crumbs(feet.clone().add(0, height, 0), 14, width * .5);
                sound("block.snow.break", feet, .5, .8);
                sound("entity.rabbit.jump", feet, .4, .7);
            }
            case PORTAL -> {
                puff(Particle.PORTAL, middle, 30, width * .5, height * .3, .8, null);
                sound("entity.illusioner.mirror_move", feet, .3, .8);
            }
            case THREAD -> {
                puff(Particle.ITEM_COBWEB, middle, 8, .5, .05);
                sound("entity.spider.ambient", feet, .3, 1.1);
            }
            case RISE -> sound("entity.warden.emerge", feet, .8, 1);
            case SOULS -> {
                puff(Particle.SOUL, middle, 6, width * .5, .03);
                sound("particle.soul_escape", feet, .6, .8);
            }
            case BLINK -> {
                puff(Particle.PORTAL, middle, 50, width * .5, height * .3, 1, null);
                sound("entity.enderman.teleport", feet, .4, .8);
            }
            default -> puff(Particle.POOF, middle, 8, width * .5, .03);
        }
    }

    /** An animal that nobody caught is gone. */
    void leave(Location feet, double width, double height) {
        Location middle = feet.clone().add(0, height / 2, 0);
        switch (event.move()) {
            case PEEK -> crumbs(feet.clone().add(0, height, 0), 8, width * .5);
            case RISE -> {}
            case PORTAL -> puff(Particle.PORTAL, middle, 20, width * .5, height * .3, .8, null);
            case BLINK -> puff(Particle.REVERSE_PORTAL, middle, 30, width * .5, height * .3, .05, null);
            case SOULS -> puff(Particle.SOUL, middle, 5, width * .5, .05);
            default -> puff(Particle.POOF, middle, 10, width * .5, .03);
        }
    }

    /** It lifts off or lands. */
    void hop(Location feet, double width, boolean up) {
        switch (event.move()) {
            case BOUNCE -> {
                if (up) return;
                crumbs(feet, 14, width * .5);
                puff(Particle.DUST_PLUME, feet, 8, width * .5, .05);
                sound("entity.slime.jump", feet, .35, .8);
            }
            case LEAP -> {
                boolean frogs = event == ZoneEvent.BAGNO;
                crumbs(feet, 10, width * .5);
                puff(frogs ? Particle.SPLASH : Particle.CLOUD, feet.clone().add(0, .3, 0), 14, width * .6, .05);
                if (up) sound(frogs ? "entity.frog.long_jump" : "entity.goat.long_jump", feet, .5, .8);
                else sound(frogs ? "entity.frog.step" : "entity.goat.step", feet, .5, .7);
            }
            case DROP -> {
                if (!up) puff(Particle.CLOUD, feet, 8, width, .03);
            }
            default -> {}
        }
    }

    /** Every tick of an animal on its way. */
    void along(int animal, Location feet, double width, double height, int age) {
        Location middle = feet.clone().add(0, height / 2, 0);
        switch (event.move()) {
            case HERD, RUN, CHARGE -> {
                if (age % 3 == 0) crumbs(feet, 3, width * .5);
                if (event == ZoneEvent.TUNDRA && age % 2 == 0) {
                    puff(Particle.SNOWFLAKE, feet.clone().add(0, .4, 0), 3, width * .6, .04);
                }
                if (event == ZoneEvent.KARMAZYNOWY && age % 3 == 0) puff(Particle.FLAME, feet, 2, width * .4, .02);
            }
            case CARAVAN -> {
                if (age % 8 == 0) crumbs(feet, 3, width * .4);
            }
            case FLOCK -> {
                if (age % 3 == 0) {
                    var dust = new Particle.DustOptions(Color.fromRGB(FEATHERS[animal % FEATHERS.length]), 1.3f);
                    puff(Particle.DUST, middle, 1, .1, .1, 0, dust);
                }
            }
            case LEAP -> {
                if (event == ZoneEvent.SZCZYTY && age % 3 == 0) puff(Particle.SNOWFLAKE, middle, 1, .3, .02);
                if (event == ZoneEvent.BAGNO && age % 3 == 0) puff(Particle.FALLING_WATER, middle, 1, .4, 0);
            }
            case RISE -> {
                if (age % 4 == 0) puff(Particle.SCULK_SOUL, feet, 1, width, .04);
                if (age % 6 == 0) puff(Particle.SCULK_CHARGE_POP, feet.clone().add(0, .2, 0), 4, width, .03);
            }
            case SOULS -> {
                if (age % 2 == 0) puff(Particle.SOUL_FIRE_FLAME, feet, 1, width * .4, .01);
                if (age % 7 == 0) puff(Particle.SOUL, middle, 1, width * .5, .03);
            }
            case BLINK -> {
                if (age % 2 == 0) puff(Particle.PORTAL, middle, 2, width * .6, height * .4, .6, null);
            }
            default -> {}
        }
    }

    /** What is heard again and again while the animals are there; {@code from} is the first of them. */
    void beat(Location from, int tick) {
        switch (event) {
            case LAKA -> every(30, tick, "entity.chicken.ambient", from, .4, .9);
            case LAS -> {
                every(35, tick, "entity.wolf.pant", from, .5, .8);
                every(100, tick, "entity.wolf_big.growl", from, .7, .8);
            }
            case SAWANNA -> every(6, tick, "entity.horse.gallop", from, .4, .9);
            case PUSTYNIA -> {
                every(14, tick, "block.note_block.cow_bell", from, .16, .8);
                every(120, tick, "entity.camel.ambient", from, .5, 1);
            }
            case DZUNGLA -> {
                every(35, tick, "entity.parrot.ambient", from, .5, .9);
                every(9, tick, "entity.parrot.fly", from, .3, .7);
            }
            case TUNDRA -> {
                every(9, tick, "entity.polar_bear.step", from, .5, .6);
                every(110, tick, "entity.polar_bear.warning", from, .5, .8);
            }
            case JASKINIE -> every(12, tick, "entity.spider.step", from, .2, .8);
            case GLEBINY -> every(26, tick, "entity.warden.heartbeat", from, .6, 1);
            case KARMAZYNOWY -> {
                every(5, tick, "entity.hoglin.step", from, .4, .8);
                every(60, tick, "entity.hoglin.angry", from, .4, .9);
            }
            case DOLINA_DUSZ -> every(16, tick, "particle.soul_escape", from, .4, 1);
            default -> {}
        }
    }

    private void every(int ticks, int tick, String key, Location from, double volume, double pitch) {
        if (tick % ticks == 0) sound(key, from, volume, pitch);
    }

    void roar(Location feet) {
        sound("entity.warden.roar", feet, .6, 1);
    }

    void dig(Location feet) {
        sound("entity.warden.dig", feet, .7, 1);
    }

    /** The light in an open portal {@code wide} blocks wide. */
    void portal(Location foot, double wide, int tick) {
        Location middle = foot.clone().add(0, wide, 0);
        if (tick % 4 == 0) puff(Particle.PORTAL, middle, 3, wide * .4, wide * .5, .5, null);
        if (tick % 70 == 0) sound("block.portal.ambient", foot, .12, 1);
    }

    void open(Location at) {
        if (event.move() == ZoneEvent.Move.PORTAL) sound("block.end_portal_frame.fill", at, .4, .7);
    }
}
