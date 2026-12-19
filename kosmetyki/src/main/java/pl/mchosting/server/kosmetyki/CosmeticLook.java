package pl.mchosting.server.kosmetyki;

import java.util.List;
import java.util.Optional;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.EntityType;

/** How each cosmetic looks in the game: aura particles, menu icons, pet animals. */
final class CosmeticLook {

    private static final Color[] RAINBOW = {
        Color.fromRGB(0xff4d4d), Color.fromRGB(0xffa64d), Color.fromRGB(0xfff04d),
        Color.fromRGB(0x5cff5c), Color.fromRGB(0x4dc3ff), Color.fromRGB(0xb44dff)
    };

    private CosmeticLook() {}

    /**
     * Draws one moment of an aura around {@code feet} (whose yaw is the way the player looks);
     * called every other tick. Nothing goes above the waist, so the player's view stays clear.
     */
    static void aura(Cosmetic aura, World world, Location feet, long tick) {
        trail(aura, world, feet, tick);
        switch (aura) {
            case AURA_ZIELONA ->
                spawn(world, feet, AuraPattern.ring(tick, 5, 0.45, 0.1, 1), Particle.HAPPY_VILLAGER, null);
            case AURA_NIEBIESKA ->
                spawn(
                        world,
                        feet,
                        AuraPattern.ring(tick, 10, 0.7, 0.1, 3),
                        Particle.DUST,
                        new Particle.DustOptions(Color.fromRGB(0x3fa9ff), 1.0f));
            case AURA_OGNISTA -> {
                spawn(world, feet, AuraPattern.ring(tick, 8, 0.7, 0.05, 0), Particle.SMALL_FLAME, null);
                spawn(world, feet, AuraPattern.ring(tick, 0, 0.6, 0.1, 3), Particle.FLAME, null);
            }
            case AURA_CZARNA ->
                spawn(
                        world,
                        feet,
                        AuraPattern.ring(tick, 10, 0.7, 0.1, 3),
                        Particle.DUST,
                        new Particle.DustOptions(Color.fromRGB(0x111111), 1.3f));
            case AURA_SNIEZNA -> spawn(world, feet, AuraPattern.ring(tick, 8, 0.7, 0.1, 2), Particle.SNOWFLAKE, null);
            case AURA_TECZOWA -> {
                List<AuraPattern.Offset> points = AuraPattern.ring(tick, 12, 0.75, 0.1, 0);
                for (int i = 0; i < points.size(); i++) {
                    Color color = RAINBOW[(int) ((i + tick / 2) % RAINBOW.length)];
                    spawn(world, feet, List.of(points.get(i)), Particle.DUST, new Particle.DustOptions(color, 1.1f));
                }
            }
            default -> {}
        }
    }

    /** A few particles of the aura drifting behind the back. */
    private static void trail(Cosmetic aura, World world, Location feet, long tick) {
        if (tick % 4 != 0) {
            return;
        }
        List<AuraPattern.Offset> points = AuraPattern.trail(feet.getYaw(), tick, 2);
        switch (aura) {
            case AURA_ZIELONA -> spawn(world, feet, points, Particle.HAPPY_VILLAGER, null);
            case AURA_NIEBIESKA ->
                spawn(world, feet, points, Particle.DUST, new Particle.DustOptions(Color.fromRGB(0x3fa9ff), 0.8f));
            case AURA_OGNISTA -> spawn(world, feet, points, Particle.SMALL_FLAME, null);
            case AURA_CZARNA ->
                spawn(world, feet, points, Particle.DUST, new Particle.DustOptions(Color.fromRGB(0x111111), 1.0f));
            case AURA_SNIEZNA -> spawn(world, feet, points, Particle.SNOWFLAKE, null);
            case AURA_TECZOWA ->
                spawn(
                        world,
                        feet,
                        points,
                        Particle.DUST,
                        new Particle.DustOptions(RAINBOW[(int) (tick / 4 % RAINBOW.length)], 0.9f));
            default -> {}
        }
    }

    /** Now and then a particle at a cape, for the ones that have one. */
    static void capeParticle(Cosmetic cape, World world, Location at) {
        Particle particle = switch (cape) {
            case PELERYNA_OGNISTA -> Particle.FLAME;
            case PELERYNA_BALWANKA -> Particle.SNOWFLAKE;
            case PELERYNA_GWIEZDNA -> Particle.END_ROD;
            case PELERYNA_KRESU, PELERYNA_OTCHLANI -> Particle.PORTAL;
            case PELERYNA_FENIKSA -> Particle.FLAME;
            case PELERYNA_LODOWEGO_STRAZNIKA -> Particle.SNOWFLAKE;
            case PELERYNA_SAKURY -> Particle.CHERRY_LEAVES;
            case PELERYNA_GWIAZDY_AVALONU -> Particle.END_ROD;
            default -> null;
        };
        if (particle != null) {
            world.spawnParticle(particle, at.getX(), at.getY(), at.getZ(), 1, 0.2, 0.3, 0.2, 0, null, true);
        }
    }

    private static <T> void spawn(
            World world, Location feet, List<AuraPattern.Offset> points, Particle particle, T data) {
        for (AuraPattern.Offset point : points) {
            world.spawnParticle(
                    particle,
                    feet.getX() + point.x(),
                    feet.getY() + point.y(),
                    feet.getZ() + point.z(),
                    1,
                    0,
                    0,
                    0,
                    0,
                    data,
                    true);
        }
    }

    /** Icon in the shop when the resource pack is off, and for auras and pets always. */
    static Material icon(Cosmetic cosmetic) {
        return switch (cosmetic) {
            case AURA_ZIELONA -> Material.LIME_DYE;
            case AURA_NIEBIESKA -> Material.LIGHT_BLUE_DYE;
            case AURA_OGNISTA -> Material.BLAZE_POWDER;
            case AURA_CZARNA -> Material.INK_SAC;
            case AURA_SNIEZNA -> Material.SNOWBALL;
            case AURA_TECZOWA -> Material.PRISMARINE_CRYSTALS;
            case PELERYNA_BOHATERA -> Material.RED_BANNER;
            case PELERYNA_OGNISTA -> Material.ORANGE_BANNER;
            case PELERYNA_NIETOPERZA -> Material.BLACK_BANNER;
            case PELERYNA_BALWANKA -> Material.WHITE_BANNER;
            case PELERYNA_KROLEWSKA -> Material.PURPLE_BANNER;
            case PELERYNA_GWIEZDNA -> Material.BLUE_BANNER;
            case PELERYNA_KRESU -> Material.CYAN_BANNER;
            case PELERYNA_TECZOWA -> Material.MAGENTA_BANNER;
            case PELERYNA_ZORZY_POLARNEJ, PLASZCZ_ZORZY -> Material.LIGHT_BLUE_BANNER;
            case SKRZYDLA_FENIKSA,
                    SKRZYDLA_ZORZY,
                    SKRZYDLA_SMOKA,
                    SKRZYDLA_ANIOLA,
                    SKRZYDLA_UPADLEGO,
                    SKRZYDLA_MOTYLA,
                    SKRZYDLA_CYBER,
                    SKRZYDLA_NIETOPERZA,
                    SKRZYDLA_KRYSZTALOWE,
                    SKRZYDLA_GALAKTYKI -> Material.ELYTRA;
            case PELERYNA_GWIAZDY_AVALONU, PELERYNA_LODOWEGO_STRAZNIKA, PELERYNA_MCHOSTING -> Material.BLUE_BANNER;
            case PELERYNA_SPEKTRUM -> Material.WHITE_BANNER;
            case PELERYNA_NOCNYCH_SZCZYTOW, PELERYNA_OTCHLANI -> Material.PURPLE_BANNER;
            case PELERYNA_BURSZTYNOWA, PELERYNA_FENIKSA -> Material.ORANGE_BANNER;
            case PELERYNA_SAKURY -> Material.PINK_BANNER;
            case PELERYNA_SMOCZEJ_LUSKI -> Material.GREEN_BANNER;
            case PLECAK_LISEK -> Material.BUNDLE;
            case AUREOLA -> Material.GOLD_NUGGET;
            case KSIEGA -> Material.ENCHANTED_BOOK;
            case GWIAZDA -> Material.NETHER_STAR;
            case SERCE_OCEANU -> Material.HEART_OF_THE_SEA;
            case LATARENKA -> Material.SOUL_LANTERN;
            case KRYSZTAL -> Material.END_CRYSTAL;
            case PET_KURCZAK -> Material.CHICKEN_SPAWN_EGG;
            case PET_KOTEK -> Material.CAT_SPAWN_EGG;
            case PET_LISEK -> Material.FOX_SPAWN_EGG;
            case PET_ZABKA -> Material.FROG_SPAWN_EGG;
            case PET_AKSOLOTL -> Material.AXOLOTL_SPAWN_EGG;
            case PET_KROLIK -> Material.RABBIT_SPAWN_EGG;
            case PET_WILCZEK -> Material.WOLF_SPAWN_EGG;
            case PET_PANDA -> Material.PANDA_SPAWN_EGG;
            case PET_PANCERNIK -> Material.ARMADILLO_SPAWN_EGG;
            case LATAJACY_NIETOPERZ -> Material.BAT_SPAWN_EGG;
            case LATAJACY_PSZCZOLKA -> Material.BEE_SPAWN_EGG;
            case LATAJACY_PAPUGA -> Material.PARROT_SPAWN_EGG;
            case LATAJACY_ALLAY -> Material.ALLAY_SPAWN_EGG;
            case LATAJACY_AKWARIUM -> Material.TROPICAL_FISH_BUCKET;
            case LATAJACY_GHAST -> Material.HAPPY_GHAST_SPAWN_EGG;
            case LATAJACY_SMOK -> Material.DRAGON_HEAD;
            case GLOWA_CZAPKA -> Material.LEATHER_HELMET;
            case GLOWA_ZIMOWA -> Material.LIGHT_BLUE_WOOL;
            case GLOWA_CYLINDER -> Material.BLACK_WOOL;
            case GLOWA_CZARODZIEJ -> Material.PURPLE_WOOL;
            case GLOWA_IROKEZ -> Material.FEATHER;
            case GLOWA_AFRO -> Material.BROWN_WOOL;
            case GLOWA_KOCIE_USZY -> Material.STRING;
            case GLOWA_KROLICZE_USZY -> Material.RABBIT_FOOT;
            case GLOWA_OKULARY -> Material.TINTED_GLASS;
            case GLOWA_MASKA_LISA -> Material.ORANGE_WOOL;
            case GLOWA_KOTEK -> Material.CAT_SPAWN_EGG;
            case GLOWA_PIESEK -> Material.WOLF_SPAWN_EGG;
            case GLOWA_SWINKA -> Material.PIG_SPAWN_EGG;
            case GLOWA_PTASZEK -> Material.PARROT_SPAWN_EGG;
            case REKAWICE_OGNISTE,
                    REKAWICE_LODOWE,
                    REKAWICE_ZLOTE,
                    REKAWICE_OTCHLANI,
                    REKAWICE_ZORZY,
                    REKAWICE_SAKURY,
                    REKAWICE_GALAKTYKI,
                    REKAWICE_CYBER,
                    REKAWICE_NATURY,
                    REKAWICE_NIEBIOS -> Material.LEATHER_CHESTPLATE;
            case BUTY_OGNISTE,
                    BUTY_LODOWE,
                    BUTY_ZLOTE,
                    BUTY_OTCHLANI,
                    BUTY_ZORZY,
                    BUTY_SAKURY,
                    BUTY_GALAKTYKI,
                    BUTY_CYBER,
                    BUTY_NATURY,
                    BUTY_NIEBIOS -> Material.LEATHER_BOOTS;
        };
    }

    /** Whether the resource pack has a model for this cosmetic (capes, floating ornaments, headwear). */
    static boolean hasModel(Cosmetic cosmetic) {
        return cosmetic.slot() == Slot.PELERYNA
                || cosmetic.slot() == Slot.NAKRYCIE
                || cosmetic.slot() == Slot.GLOWA
                || cosmetic.slot() == Slot.REKAWICE
                || cosmetic.slot() == Slot.BUTY
                || cosmetic == Cosmetic.LATAJACY_SMOK
                || cosmetic == Cosmetic.LATAJACY_AKWARIUM;
    }

    /** What flies off gloves at a hit and off boots at a step; null for other cosmetics. */
    static Particle spark(Cosmetic worn) {
        return switch (worn) {
            case REKAWICE_OGNISTE, BUTY_OGNISTE -> Particle.FLAME;
            case REKAWICE_LODOWE, BUTY_LODOWE -> Particle.SNOWFLAKE;
            case REKAWICE_ZLOTE, BUTY_ZLOTE -> Particle.WAX_ON;
            case REKAWICE_OTCHLANI, BUTY_OTCHLANI -> Particle.WITCH;
            case REKAWICE_ZORZY, BUTY_ZORZY -> Particle.GLOW;
            case REKAWICE_SAKURY, BUTY_SAKURY -> Particle.CHERRY_LEAVES;
            case REKAWICE_GALAKTYKI, BUTY_GALAKTYKI -> Particle.END_ROD;
            case REKAWICE_CYBER, BUTY_CYBER -> Particle.ELECTRIC_SPARK;
            case REKAWICE_NATURY, BUTY_NATURY -> Particle.HAPPY_VILLAGER;
            case REKAWICE_NIEBIOS, BUTY_NIEBIOS -> Particle.CLOUD;
            default -> null;
        };
    }

    /** Floating ornaments that hover over the head; the others circle around it. */
    static boolean hovers(Cosmetic cosmetic) {
        return cosmetic == Cosmetic.AUREOLA;
    }

    /** The Minecraft animal of a pet; empty for the ones drawn in our pack (dragon, fish bowl). */
    static Optional<EntityType> pet(Cosmetic pet) {
        return Optional.ofNullable(
                switch (pet) {
                    case PET_KURCZAK -> EntityType.CHICKEN;
                    case PET_KOTEK -> EntityType.CAT;
                    case PET_LISEK -> EntityType.FOX;
                    case PET_ZABKA -> EntityType.FROG;
                    case PET_AKSOLOTL -> EntityType.AXOLOTL;
                    case PET_KROLIK -> EntityType.RABBIT;
                    case PET_WILCZEK -> EntityType.WOLF;
                    case PET_PANDA -> EntityType.PANDA;
                    case PET_PANCERNIK -> EntityType.ARMADILLO;
                    case LATAJACY_NIETOPERZ -> EntityType.BAT;
                    case LATAJACY_PSZCZOLKA -> EntityType.BEE;
                    case LATAJACY_PAPUGA -> EntityType.PARROT;
                    case LATAJACY_ALLAY -> EntityType.ALLAY;
                    case LATAJACY_GHAST -> EntityType.HAPPY_GHAST;
                    default -> null;
                });
    }

    /** Size of a pet animal (1 = normal Minecraft size). */
    static double petScale(Cosmetic pet) {
        return switch (pet) {
            case LATAJACY_GHAST -> 0.45;
            case PET_PANDA -> 0.5;
            case LATAJACY_NIETOPERZ, LATAJACY_PSZCZOLKA, LATAJACY_ALLAY, LATAJACY_PAPUGA -> 0.8;
            default -> 0.6;
        };
    }
}
