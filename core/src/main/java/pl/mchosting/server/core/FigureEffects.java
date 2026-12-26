package pl.mchosting.server.core;

import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** What one sees and hears of the work of a figure: sparks, chips, a quiet blow. The names are those of the plans. */
final class FigureEffects {
    /** The sounds are only for players this close, in blocks, and quiet: the figures never stop. */
    private static final double HEARS = 9;

    static void play(String what, Location at, List<Player> near) {
        switch (what) {
            case "kucie" -> {
                show(at, Particle.CRIT, 10, .12, .25);
                show(at, Particle.LAVA, 1, .05, 0);
                sound(at, near, Sound.BLOCK_ANVIL_LAND, .13f, 1.5f);
            }
            case "stuk" -> sound(at, near, Sound.BLOCK_WOOD_HIT, .3f, .8f);
            case "szelest" -> sound(at, near, Sound.BLOCK_WOOL_STEP, .2f, 1.4f);
            case "dym" -> at.getWorld().spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, at, 0, 0, .035, 0, 1);
            case "magia" -> {
                show(at, Particle.HAPPY_VILLAGER, 5, .3, 0);
                show(at, Particle.GLOW, 4, .3, 0);
                sound(at, near, Sound.BLOCK_AMETHYST_BLOCK_CHIME, .3f, 1.2f);
            }
            case "tupniecie" -> {
                at.getWorld().spawnParticle(Particle.BLOCK, at, 10, .3, .05, .3, Material.STONE.createBlockData());
                sound(at, near, Sound.ENTITY_IRON_GOLEM_STEP, .25f, .7f);
            }
            case "runa" -> show(at.add(0, .6, 0), Particle.ENCHANT, 12, .5, .4);
            case "iskierki" -> show(at, Particle.ELECTRIC_SPARK, 3, .12, .02);
            case "ostrzenie" -> {
                show(at, Particle.CRIT, 3, .08, .1);
                sound(at, near, Sound.BLOCK_GRINDSTONE_USE, .06f, 1.7f);
            }
            case "blysk" -> show(at, Particle.WAX_OFF, 3, .15, .5);
            case "serduszko" -> show(at, Particle.HEART, 1, 0, 0);
            case "pisanie" -> sound(at, near, Sound.ITEM_BOOK_PAGE_TURN, .2f, 1.2f);
            case "pomysl" -> show(at, Particle.WAX_ON, 4, .15, .5);
            case "moneta" -> sound(at, near, Sound.BLOCK_CHAIN_HIT, .25f, 1.8f);
            case "brzek" -> sound(at, near, Sound.BLOCK_CHAIN_HIT, .2f, 1.4f);
            case "swist" -> sound(at, near, Sound.ENTITY_PLAYER_ATTACK_SWEEP, .1f, 1.3f);
            case "dzwonek" -> sound(at, near, Sound.BLOCK_BELL_USE, .1f, 1.7f);
            case "tik" -> sound(at, near, Sound.BLOCK_COMPARATOR_CLICK, .06f, 2);
            case "cien" -> show(at, Particle.PORTAL, 6, .3, .2);
            case "piana" -> show(at, Particle.ITEM_SNOWBALL, 3, .08, 0);
            case "farba" ->
                at.getWorld()
                        .spawnParticle(Particle.BLOCK, at, 4, .06, .03, .06, Material.RED_CONCRETE.createBlockData());
            case "gwozdz" -> {
                show(at, Particle.CRIT, 3, .05, .08);
                sound(at, near, Sound.BLOCK_COPPER_HIT, .3f, 1.5f);
            }
            case "rabanie" -> {
                at.getWorld()
                        .spawnParticle(
                                Particle.BLOCK, at, 14, .2, .15, .2, Material.STRIPPED_OAK_LOG.createBlockData());
                sound(at, near, Sound.BLOCK_WOOD_BREAK, .3f, .9f);
            }
            case "odbicie" -> sound(at, near, Sound.BLOCK_WOOL_HIT, .4f, 1.3f);
            case "plusk" -> {
                show(at, Particle.SPLASH, 8, .15, .1);
                sound(at, near, Sound.ENTITY_FISHING_BOBBER_SPLASH, .06f, 1.5f);
            }
            case "ziarno" ->
                at.getWorld().spawnParticle(Particle.ITEM, at, 7, .1, .05, .1, .06, ItemStack.of(Material.WHEAT_SEEDS));
            default -> {}
        }
    }

    /** Particles that need nothing but a place: how many, how far around it, how fast. */
    private static void show(Location at, Particle particle, int count, double around, double speed) {
        at.getWorld().spawnParticle(particle, at, count, around, around, around, speed);
    }

    private static void sound(Location at, List<Player> near, Sound sound, float volume, float pitch) {
        for (Player player : near)
            if (player.getWorld() == at.getWorld() && player.getLocation().distanceSquared(at) < HEARS * HEARS)
                player.playSound(at, sound, SoundCategory.NEUTRAL, volume, pitch);
    }

    private FigureEffects() {}
}
