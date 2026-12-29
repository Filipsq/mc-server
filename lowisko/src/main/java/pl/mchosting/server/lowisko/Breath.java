package pl.mchosting.server.lowisko;

import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * One small thing on every island that shows it is alive: the lighthouse of the port turns, leaves fall in the bay, one
 * sees one's own breath in the fjord, the volcano spits and the windows of the drowned city shine up through the water.
 * Particles go to the one player who is there, at most once a second, and never into a fight.
 */
final class Breath implements Part {

    /** Ticks between two breaths of a place. */
    private static final int BEAT = 20;

    private static final Color LEAF = Color.fromRGB(0x6FC04A);

    private final LowiskoPlugin game;
    private Beam beam;
    private int ticks;

    Breath(LowiskoPlugin game) {
        this.game = game;
    }

    @Override
    public void open(World world) {
        beam = new Beam(world);
    }

    @Override
    public void tick() {
        ticks++;
        if (beam != null) {
            beam.tick();
        }
    }

    @Override
    public void tick(Player player, Journal journal) {
        // Not everybody in the same tick.
        if (Math.floorMod(ticks + player.getEntityId(), BEAT) != 0
                || !game.isHere(player.getWorld())
                || game.angler(player).filter(Angler::busy).isPresent()) {
            return;
        }
        Location at = player.getLocation();
        if (Lagoon.here(at.getX())) {
            return;
        }
        Island island = Sea.zone(at.getX(), at.getZ());
        if (island.away(at.getX(), at.getZ()) > Sea.WATERS) {
            return;
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        switch (island) {
            case PORT -> {}
            case ZATOKA -> {
                if (Sea.floor(at.getBlockX(), at.getBlockZ()) > Harbour.SEA) {
                    player.spawnParticle(Particle.TINTED_LEAVES, at.add(0, 5, 0), 1, 5, 1, 5, 0, LEAF);
                }
            }
            case FIORD -> {
                // Every fourth second, below the eyes, so that it is never in the way.
                if (random.nextInt(4) == 0) {
                    Vector ahead = at.getDirection();
                    Location mouth = player.getEyeLocation()
                            .add(ahead.clone().multiply(0.45))
                            .subtract(0, 0.22, 0);
                    player.spawnParticle(
                            Particle.WHITE_SMOKE, mouth, 0, ahead.getX(), ahead.getY() + 0.1, ahead.getZ(), 0.05);
                }
            }
            case WULKAN -> spit(player, at, random);
            case MIASTO -> {
                double x = at.getX() + random.nextDouble(-12, 12);
                double z = at.getZ() + random.nextDouble(-12, 12);
                if (Sea.floor((int) Math.floor(x), (int) Math.floor(z)) < Harbour.SEA - 3) {
                    player.spawnParticle(Particle.GLOW, x, Harbour.SEA + 0.95, z, 2, 0.4, 0, 0.4, 0);
                }
            }
        }
    }

    /** Looks at a few places around the player; where there is hot rock under the open air, it spits. */
    private static void spit(Player player, Location at, ThreadLocalRandom random) {
        for (int i = 0; i < 6; i++) {
            Block block = at.getWorld()
                    .getBlockAt(
                            at.getBlockX() + random.nextInt(-12, 13),
                            at.getBlockY() + random.nextInt(-3, 6),
                            at.getBlockZ() + random.nextInt(-12, 13));
            Material kind = block.getType();
            if ((kind == Material.MAGMA_BLOCK || kind == Material.LAVA)
                    && block.getRelative(0, 1, 0).isEmpty()) {
                player.spawnParticle(Particle.LAVA, block.getLocation().add(0.5, 1.05, 0.5), 1);
                return;
            }
        }
    }

    @Override
    public void close() {
        if (beam != null) {
            beam.close();
        }
    }
}
