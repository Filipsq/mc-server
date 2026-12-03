package pl.mchosting.server.lowy;

import org.bukkit.Material;
import org.bukkit.entity.EntityType;

/** The Minecraft mob and spawn egg of each {@link Species}. */
final class SpeciesLook {

    private SpeciesLook() {}

    static EntityType entity(Species species) {
        return switch (species) {
            case KURCZAK -> EntityType.CHICKEN;
            case SWINIA -> EntityType.PIG;
            case OWCA -> EntityType.SHEEP;
            case KROWA -> EntityType.COW;
            case KROLIK -> EntityType.RABBIT;
            case LIS -> EntityType.FOX;
            case WILK -> EntityType.WOLF;
            case OCELOT -> EntityType.OCELOT;
            case KON -> EntityType.HORSE;
            case LAMA -> EntityType.LLAMA;
            case PANCERNIK -> EntityType.ARMADILLO;
            case MUL -> EntityType.MULE;
            case WIELBLAD -> EntityType.CAMEL;
            case WESZYCIEL -> EntityType.SNIFFER;
            case KOZA -> EntityType.GOAT;
            case NIEDZWIEDZ -> EntityType.POLAR_BEAR;
            case BALWAN -> EntityType.SNOW_GOLEM;
            case ZABA -> EntityType.FROG;
            case ZOLW -> EntityType.TURTLE;
            case PANDA -> EntityType.PANDA;
        };
    }

    static Material egg(Species species) {
        return switch (species) {
            case KURCZAK -> Material.CHICKEN_SPAWN_EGG;
            case SWINIA -> Material.PIG_SPAWN_EGG;
            case OWCA -> Material.SHEEP_SPAWN_EGG;
            case KROWA -> Material.COW_SPAWN_EGG;
            case KROLIK -> Material.RABBIT_SPAWN_EGG;
            case LIS -> Material.FOX_SPAWN_EGG;
            case WILK -> Material.WOLF_SPAWN_EGG;
            case OCELOT -> Material.OCELOT_SPAWN_EGG;
            case KON -> Material.HORSE_SPAWN_EGG;
            case LAMA -> Material.LLAMA_SPAWN_EGG;
            case PANCERNIK -> Material.ARMADILLO_SPAWN_EGG;
            case MUL -> Material.MULE_SPAWN_EGG;
            case WIELBLAD -> Material.CAMEL_SPAWN_EGG;
            case WESZYCIEL -> Material.SNIFFER_SPAWN_EGG;
            case KOZA -> Material.GOAT_SPAWN_EGG;
            case NIEDZWIEDZ -> Material.POLAR_BEAR_SPAWN_EGG;
            case BALWAN -> Material.SNOW_GOLEM_SPAWN_EGG;
            case ZABA -> Material.FROG_SPAWN_EGG;
            case ZOLW -> Material.TURTLE_SPAWN_EGG;
            case PANDA -> Material.PANDA_SPAWN_EGG;
        };
    }
}
