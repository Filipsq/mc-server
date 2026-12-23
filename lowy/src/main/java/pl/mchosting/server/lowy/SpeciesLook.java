package pl.mchosting.server.lowy;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Bat;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Fox;
import org.bukkit.entity.Hoglin;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.MushroomCow;
import org.bukkit.entity.PiglinAbstract;
import org.bukkit.entity.Rabbit;
import org.bukkit.entity.Slime;

/** The Minecraft mob and spawn egg of each {@link Species}, and how it is set up. */
final class SpeciesLook {

    private SpeciesLook() {}

    /**
     * Spawns the animal of a species without the riders vanilla sometimes adds (a strider with a
     * zombified piglin on its back, a chicken jockey): a rider is not an animal of the game, so
     * catching the pair would bring two mobs to the pen and pay for one.
     */
    static Entity spawn(Location at, Species species) {
        Entity entity = at.getWorld().spawnEntity(at, entity(species));
        if (entity instanceof Mob mob) {
            // Minecraft takes monsters away when no player is near, also out of the pen of a hunter who is far off.
            mob.setPersistenceRequired(true);
        }
        stripRiders(entity);
        return entity;
    }

    /** Removes everything riding the entity and anything it rides itself. */
    static void stripRiders(Entity entity) {
        for (Entity rider : entity.getPassengers()) {
            entity.removePassenger(rider);
            stripRiders(rider);
            rider.remove();
        }
        Entity vehicle = entity.getVehicle();
        if (vehicle != null) {
            entity.leaveVehicle();
            vehicle.remove();
        }
    }

    static EntityType entity(Species species) {
        return switch (species) {
            case KURCZAK -> EntityType.CHICKEN;
            case SWINIA -> EntityType.PIG;
            case OWCA -> EntityType.SHEEP;
            case KROWA -> EntityType.COW;
            case KROLIK -> EntityType.RABBIT;
            case LIS -> EntityType.FOX;
            case WILK -> EntityType.WOLF;
            case PSZCZOLA -> EntityType.BEE;
            case KON -> EntityType.HORSE;
            case OSIOL -> EntityType.DONKEY;
            case LAMA -> EntityType.LLAMA;
            case PANCERNIK -> EntityType.ARMADILLO;
            case MUL -> EntityType.MULE;
            case POSUCH -> EntityType.HUSK;
            case WIELBLAD -> EntityType.CAMEL;
            case WESZYCIEL -> EntityType.SNIFFER;
            case PAPUGA -> EntityType.PARROT;
            case OCELOT -> EntityType.OCELOT;
            case PANDA -> EntityType.PANDA;
            case ZABA -> EntityType.FROG;
            case SZLAM -> EntityType.SLIME;
            case WIEDZMA -> EntityType.WITCH;
            case MUUCHOMOR -> EntityType.MOOSHROOM;
            case ZOLW -> EntityType.TURTLE;
            case MUUCHOMOR_BRAZOWY -> EntityType.MOOSHROOM;
            case LIS_SNIEZNY -> EntityType.FOX;
            case KROLIK_SNIEZNY -> EntityType.RABBIT;
            case KOT -> EntityType.CAT;
            case KOZA -> EntityType.GOAT;
            case NIETOPERZ -> EntityType.BAT;
            case BRYZA -> EntityType.BREEZE;
            case NIEDZWIEDZ -> EntityType.POLAR_BEAR;
            case TULACZ -> EntityType.STRAY;
            case BALWAN -> EntityType.SNOW_GOLEM;
            case PAJAK -> EntityType.SPIDER;
            case SZKIELET -> EntityType.SKELETON;
            case CREEPER -> EntityType.CREEPER;
            case ZOMBIE -> EntityType.ZOMBIE;
            case BAGNIAK -> EntityType.BOGGED;
            case WARDEN -> EntityType.WARDEN;
            case HOGLIN -> EntityType.HOGLIN;
            case PIGLIN -> EntityType.PIGLIN;
            case PIGLIN_BRUTAL -> EntityType.PIGLIN_BRUTE;
            case STRIDER -> EntityType.STRIDER;
            case ZOMBIE_PIGLIN -> EntityType.ZOMBIFIED_PIGLIN;
            case ZOGLIN -> EntityType.ZOGLIN;
            case KOSTKA_MAGMY -> EntityType.MAGMA_CUBE;
            case SZKIELET_WITHERA -> EntityType.WITHER_SKELETON;
            case PLOMYK -> EntityType.BLAZE;
            case ENDERMIT -> EntityType.ENDERMITE;
            case ENDERMAN -> EntityType.ENDERMAN;
            case SAFARI_LAS -> EntityType.ALLAY;
            case SAFARI_SAWANNA -> EntityType.RAVAGER;
            case SAFARI_PUSTYNIA -> EntityType.SKELETON_HORSE;
            case SAFARI_DZUNGLA -> EntityType.IRON_GOLEM;
            case SAFARI_BAGNO -> EntityType.CAVE_SPIDER;
            case SAFARI_GRZYBY -> EntityType.SNIFFER;
            case SAFARI_TAJGA -> EntityType.ZOMBIE_HORSE;
            case SAFARI_SZCZYTY -> EntityType.PHANTOM;
            case SAFARI_TUNDRA -> EntityType.POLAR_BEAR;
            case SAFARI_JASKINIE -> EntityType.SILVERFISH;
            case SAFARI_GLEBINY -> EntityType.CREAKING;
            case SAFARI_KARMAZYNOWY -> EntityType.EVOKER;
            case SAFARI_WYPACZONY -> EntityType.ILLUSIONER;
            case SAFARI_DOLINA_DUSZ -> EntityType.VEX;
            case SAFARI_END -> EntityType.ENDERMAN;
            case SHULKER -> EntityType.SHULKER;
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
            case PSZCZOLA -> Material.BEE_SPAWN_EGG;
            case KON -> Material.HORSE_SPAWN_EGG;
            case OSIOL -> Material.DONKEY_SPAWN_EGG;
            case LAMA -> Material.LLAMA_SPAWN_EGG;
            case PANCERNIK -> Material.ARMADILLO_SPAWN_EGG;
            case MUL -> Material.MULE_SPAWN_EGG;
            case POSUCH -> Material.HUSK_SPAWN_EGG;
            case WIELBLAD -> Material.CAMEL_SPAWN_EGG;
            case WESZYCIEL -> Material.SNIFFER_SPAWN_EGG;
            case PAPUGA -> Material.PARROT_SPAWN_EGG;
            case OCELOT -> Material.OCELOT_SPAWN_EGG;
            case PANDA -> Material.PANDA_SPAWN_EGG;
            case ZABA -> Material.FROG_SPAWN_EGG;
            case SZLAM -> Material.SLIME_SPAWN_EGG;
            case WIEDZMA -> Material.WITCH_SPAWN_EGG;
            case MUUCHOMOR -> Material.MOOSHROOM_SPAWN_EGG;
            case ZOLW -> Material.TURTLE_SPAWN_EGG;
            case MUUCHOMOR_BRAZOWY -> Material.MOOSHROOM_SPAWN_EGG;
            case LIS_SNIEZNY -> Material.FOX_SPAWN_EGG;
            case KROLIK_SNIEZNY -> Material.RABBIT_SPAWN_EGG;
            case KOT -> Material.CAT_SPAWN_EGG;
            case KOZA -> Material.GOAT_SPAWN_EGG;
            case NIETOPERZ -> Material.BAT_SPAWN_EGG;
            case BRYZA -> Material.BREEZE_SPAWN_EGG;
            case NIEDZWIEDZ -> Material.POLAR_BEAR_SPAWN_EGG;
            case TULACZ -> Material.STRAY_SPAWN_EGG;
            case BALWAN -> Material.SNOW_GOLEM_SPAWN_EGG;
            case PAJAK -> Material.SPIDER_SPAWN_EGG;
            case SZKIELET -> Material.SKELETON_SPAWN_EGG;
            case CREEPER -> Material.CREEPER_SPAWN_EGG;
            case ZOMBIE -> Material.ZOMBIE_SPAWN_EGG;
            case BAGNIAK -> Material.BOGGED_SPAWN_EGG;
            case WARDEN -> Material.WARDEN_SPAWN_EGG;
            case HOGLIN -> Material.HOGLIN_SPAWN_EGG;
            case PIGLIN -> Material.PIGLIN_SPAWN_EGG;
            case PIGLIN_BRUTAL -> Material.PIGLIN_BRUTE_SPAWN_EGG;
            case STRIDER -> Material.STRIDER_SPAWN_EGG;
            case ZOMBIE_PIGLIN -> Material.ZOMBIFIED_PIGLIN_SPAWN_EGG;
            case ZOGLIN -> Material.ZOGLIN_SPAWN_EGG;
            case KOSTKA_MAGMY -> Material.MAGMA_CUBE_SPAWN_EGG;
            case SZKIELET_WITHERA -> Material.WITHER_SKELETON_SPAWN_EGG;
            case PLOMYK -> Material.BLAZE_SPAWN_EGG;
            case ENDERMIT -> Material.ENDERMITE_SPAWN_EGG;
            case ENDERMAN -> Material.ENDERMAN_SPAWN_EGG;
            case SAFARI_LAS -> Material.ALLAY_SPAWN_EGG;
            case SAFARI_SAWANNA -> Material.RAVAGER_SPAWN_EGG;
            case SAFARI_PUSTYNIA -> Material.SKELETON_HORSE_SPAWN_EGG;
            case SAFARI_DZUNGLA -> Material.VILLAGER_SPAWN_EGG;
            case SAFARI_BAGNO -> Material.CAVE_SPIDER_SPAWN_EGG;
            case SAFARI_GRZYBY -> Material.SNIFFER_SPAWN_EGG;
            case SAFARI_TAJGA -> Material.ZOMBIE_HORSE_SPAWN_EGG;
            case SAFARI_SZCZYTY -> Material.PHANTOM_SPAWN_EGG;
            case SAFARI_TUNDRA -> Material.POLAR_BEAR_SPAWN_EGG;
            case SAFARI_JASKINIE -> Material.SILVERFISH_SPAWN_EGG;
            case SAFARI_GLEBINY -> Material.CREAKING_SPAWN_EGG;
            case SAFARI_KARMAZYNOWY -> Material.EVOKER_SPAWN_EGG;
            case SAFARI_WYPACZONY -> Material.VINDICATOR_SPAWN_EGG;
            case SAFARI_DOLINA_DUSZ -> Material.VEX_SPAWN_EGG;
            case SAFARI_END -> Material.ENDERMAN_SPAWN_EGG;
            case SHULKER -> Material.SHULKER_SPAWN_EGG;
        };
    }

    /**
     * True for animals that stand still with their AI off: the warden would dig into the ground,
     * and the shulker teleports itself around all the time.
     */
    static boolean standsStill(Species species) {
        return species == Species.SAFARI_GLEBINY
                || species == Species.SAFARI_KARMAZYNOWY
                || species == Species.SAFARI_WYPACZONY
                || species == Species.WARDEN
                || species == Species.SHULKER;
    }

    /** Endermen in pens must not start a teleport when watched or exposed to rain. */
    static boolean walksInPen(Species species) {
        return species != Species.ENDERMAN && !standsStill(species) && !flies(species);
    }

    /** True for animals that fly: they are kept low, or they leave the place they belong to. */
    static boolean flies(Species species) {
        return switch (species) {
            case PSZCZOLA, PAPUGA, NIETOPERZ, BRYZA, SAFARI_LAS, SAFARI_SZCZYTY, SAFARI_DOLINA_DUSZ -> true;
            default -> false;
        };
    }

    /** So far over the floor of a pen an animal hangs in the air. */
    static double hover(Species species) {
        return species == Species.NIETOPERZ ? .5 : 0;
    }

    /** Colour variants and the rules every animal of the game needs (adult, no turning into zombies). */
    static void style(Entity entity, Species species) {
        if (entity instanceof LivingEntity living && standsStill(species)) {
            living.setAI(false);
        }
        if (entity instanceof Ageable ageable) {
            ageable.setAdult();
        }
        if (entity instanceof Fox fox) {
            fox.setFoxType(species == Species.LIS_SNIEZNY ? Fox.Type.SNOW : Fox.Type.RED);
        }
        if (entity instanceof Rabbit rabbit && species == Species.KROLIK_SNIEZNY) {
            rabbit.setRabbitType(Rabbit.Type.WHITE);
        }
        if (entity instanceof MushroomCow cow) {
            cow.setVariant(species == Species.MUUCHOMOR_BRAZOWY ? MushroomCow.Variant.BROWN : MushroomCow.Variant.RED);
        }
        if (entity instanceof Slime slime) {
            slime.setSize(2);
        }
        if (entity instanceof Bat bat) {
            // A sleeping bat hangs itself under the block above every tick; a big one sinks into the ground that way.
            bat.setAwake(true);
        }
        // The game world is an overworld: Nether animals would turn into zombies there.
        if (entity instanceof PiglinAbstract piglin) {
            piglin.setImmuneToZombification(true);
        }
        if (entity instanceof Hoglin hoglin) {
            hoglin.setImmuneToZombification(true);
        }
    }
}
