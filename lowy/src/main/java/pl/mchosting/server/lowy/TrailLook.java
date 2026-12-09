package pl.mchosting.server.lowy;

import org.bukkit.Material;
import org.bukkit.Particle;

/** Particles and shop icons of the {@link Trail}s. Every particle here needs no extra data. */
final class TrailLook {

    private TrailLook() {}

    static Particle particle(Trail trail) {
        return switch (trail) {
            case SERDUSZKA -> Particle.HEART;
            case NUTKI -> Particle.NOTE;
            case BANKI -> Particle.BUBBLE_POP;
            case KONFETTI -> Particle.TOTEM_OF_UNDYING;
            case DUSZE -> Particle.SCULK_SOUL;
            case MIOD -> Particle.FALLING_HONEY;
        };
    }

    static Material icon(Trail trail) {
        return switch (trail) {
            case SERDUSZKA -> Material.POPPY;
            case NUTKI -> Material.NOTE_BLOCK;
            case BANKI -> Material.PRISMARINE_CRYSTALS;
            case KONFETTI -> Material.TOTEM_OF_UNDYING;
            case DUSZE -> Material.SCULK;
            case MIOD -> Material.HONEY_BOTTLE;
        };
    }
}
