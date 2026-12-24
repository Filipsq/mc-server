package pl.mchosting.server.kosmetyki;

import java.util.List;
import java.util.Optional;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.EntityType;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** How each cosmetic looks in the game: aura particles, menu icons, pet animals. */
final class CosmeticLook {

    private static final Color[] RAINBOW = {
        Color.fromRGB(0xff4d4d), Color.fromRGB(0xffa64d), Color.fromRGB(0xfff04d),
        Color.fromRGB(0x5cff5c), Color.fromRGB(0x4dc3ff), Color.fromRGB(0xb44dff)
    };

    private static final Color[] AURORA = {
        Color.fromRGB(0x00e5d4), Color.fromRGB(0x58ffb0), Color.fromRGB(0x4dc3ff), Color.fromRGB(0xb44dff)
    };

    private CosmeticLook() {}

    private static Particle.DustOptions dust(int rgb, float size) {
        return new Particle.DustOptions(Color.fromRGB(rgb), size);
    }

    /**
     * What a trail leaves at the feet of a walking player; called every other tick while the player moves.
     */
    static void footprints(Cosmetic trail, Viewers world, Location feet, long tick) {
        double x = feet.getX();
        double y = feet.getY() + 0.15;
        double z = feet.getZ();
        switch (trail) {
            case SLAD_OGNISTY -> world.spawnParticle(Particle.FLAME, x, y, z, 2, 0.12, 0.03, 0.12, 0.005, null, true);
            case SLAD_LODOWY -> world.spawnParticle(Particle.SNOWFLAKE, x, y, z, 2, 0.15, 0.03, 0.15, 0, null, true);
            case SLAD_SERDUSZEK -> {
                if (tick % 6 == 0) {
                    world.spawnParticle(Particle.HEART, x, y + 0.2, z, 1, 0.15, 0.05, 0.15, 0, null, true);
                }
            }
            case SLAD_NUTEK -> {
                if (tick % 4 == 0) {
                    world.spawnParticle(Particle.NOTE, x, y + 0.2, z, 1, 0.15, 0.05, 0.15, 1, null, true);
                }
            }
            case SLAD_GWIEZDNY ->
                world.spawnParticle(Particle.END_ROD, x, y, z, 1, 0.15, 0.05, 0.15, 0.005, null, true);
            case SLAD_TECZOWY ->
                world.spawnParticle(
                        Particle.DUST,
                        x,
                        y,
                        z,
                        3,
                        0.15,
                        0.05,
                        0.15,
                        0,
                        new Particle.DustOptions(RAINBOW[(int) (tick / 2 % RAINBOW.length)], 1.2f),
                        true);
            case SLAD_SAKURY ->
                world.spawnParticle(Particle.CHERRY_LEAVES, x, y + 0.3, z, 2, 0.2, 0.1, 0.2, 0, null, true);
            case SLAD_CIENIA -> world.spawnParticle(Particle.SMOKE, x, y, z, 3, 0.12, 0.05, 0.12, 0.005, null, true);
            case SLAD_ISKIER ->
                world.spawnParticle(Particle.ELECTRIC_SPARK, x, y, z, 2, 0.15, 0.05, 0.15, 0.02, null, true);
            case SLAD_NATURY -> world.spawnParticle(Particle.HAPPY_VILLAGER, x, y, z, 2, 0.2, 0.05, 0.2, 0, null, true);
            default -> {}
        }
    }

    /** The burst where a player with a teleport effect vanishes or shows up. */
    static void teleport(Cosmetic effect, Viewers world, Location feet) {
        Particle particle = switch (effect) {
            case TELEPORT_BLYSK -> Particle.FIREWORK;
            case TELEPORT_PORTAL -> Particle.PORTAL;
            case TELEPORT_FENIKSA -> Particle.FLAME;
            case TELEPORT_MROZU -> Particle.SNOWFLAKE;
            case TELEPORT_SAKURY -> Particle.CHERRY_LEAVES;
            case TELEPORT_BURZY -> Particle.ELECTRIC_SPARK;
            case TELEPORT_GWIAZD -> Particle.END_ROD;
            case TELEPORT_CHMURKA -> Particle.CLOUD;
            default -> null;
        };
        if (particle == null) {
            return;
        }
        double speed = effect == Cosmetic.TELEPORT_PORTAL ? 0.6 : 0.06;
        world.spawnParticle(
                particle, feet.getX(), feet.getY() + 1, feet.getZ(), 60, 0.35, 0.7, 0.35, speed, null, true);
        for (AuraPattern.Offset point : AuraPattern.ring(0, 16, 0.9, 0.1, 0)) {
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
                    null,
                    true);
        }
    }

    /** Half of the span of a pair of 3D wings in blocks: how wide one wing is. */
    static float wingScale(Cosmetic wings) {
        return switch (wings) {
            case SKRZYDLA_NIETOPERZA -> 1.4f;
            case SKRZYDLA_SMOKA -> 1.35f;
            case SKRZYDLA_ANIOLA, SKRZYDLA_UPADLEGO -> 1.3f;
            case SKRZYDLA_TECZY -> 1.25f;
            case SKRZYDLA_CYBER -> 1.15f;
            case SKRZYDLA_ZORZY, SKRZYDLA_GALAKTYKI -> 1.1f;
            case SKRZYDLA_KRYSZTALOWE -> 1.05f;
            case SKRZYDLA_DRZEWA_ZYCIA -> 1.0f;
            case SKRZYDLA_MOTYLA -> 0.95f;
            default -> 1.2f;
        };
    }

    /** Flying pets of three models: a body and two wings that the plugin flaps. */
    static boolean winged(Cosmetic flyer) {
        return flyer == Cosmetic.LATAJACY_SMOK
                || flyer == Cosmetic.LATAJACY_LODOWY_SMOK
                || flyer == Cosmetic.LATAJACY_FENIKS;
    }

    /** The dragons were drawn before {@code czesci3d.txt}: how big they are, and where a wing joins the body. */
    private static final float DRAGON_SCALE = 0.8f;

    private static final Vector3fc DRAGON_JOINT = new Vector3f(3, 2.7f, 0).mul(DRAGON_SCALE / 16 / GearPose.PIXEL);

    /** The body, the left and the right wing of a {@link #winged} pet. */
    static List<GearPart> wingedParts(Cosmetic flyer) {
        List<GearPart> parts = GearPart.of(flyer);
        return parts.isEmpty()
                ? List.of(
                        dragon(flyer, "", GearPart.Hold.PET),
                        dragon(flyer, "_skrzydlo_l", GearPart.Hold.WING_L),
                        dragon(flyer, "_skrzydlo_p", GearPart.Hold.WING_P))
                : parts;
    }

    private static GearPart dragon(Cosmetic flyer, String part, GearPart.Hold hold) {
        Vector3f joint = hold == GearPart.Hold.PET ? new Vector3f() : new Vector3f(DRAGON_JOINT).mul(hold.side(), 1, 1);
        // A dragon and its wings are drawn in one space, so the middle of a wing's model is the middle of the body.
        return new GearPart(flyer.model() + part, hold, new Vector3f(joint).negate(), DRAGON_SCALE, joint, false);
    }

    /** What falls off a flying pet of ours now and then; null for none. */
    static Particle petParticle(Cosmetic flyer) {
        return switch (flyer) {
            case LATAJACY_SMOK -> Particle.PORTAL;
            case LATAJACY_LODOWY_SMOK -> Particle.SNOWFLAKE;
            case LATAJACY_FENIKS -> Particle.FLAME;
            case LATAJACY_DUSZEK -> Particle.END_ROD;
            case LATAJACY_WIELORYB -> Particle.BUBBLE_POP;
            default -> null;
        };
    }

    /**
     * Draws one moment of an aura around {@code feet} (whose yaw is the way the player looks);
     * called every other tick. Nothing goes above the waist, so the player's view stays clear.
     */
    static void aura(Cosmetic aura, Viewers world, Location feet, long tick) {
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
            case AURA_SAKURY -> {
                spawn(world, feet, AuraPattern.ring(tick, 6, 0.7, 0.1, 2), Particle.CHERRY_LEAVES, null);
                spawn(world, feet, AuraPattern.ring(tick, 6, 0.55, 0.05, 0), Particle.DUST, dust(0xffb7d5, 0.9f));
            }
            case AURA_GALAKTYKI -> {
                spawn(world, feet, AuraPattern.ring(tick, 10, 0.75, 0.1, 2), Particle.DUST, dust(0x7a4dff, 1.1f));
                spawn(world, feet, AuraPattern.ring(-tick, 3, 0.5, 0.3, 0), Particle.END_ROD, null);
            }
            case AURA_FENIKSA -> {
                spawn(world, feet, AuraPattern.ring(tick, 8, 0.7, 0.05, 3), Particle.FLAME, null);
                spawn(world, feet, AuraPattern.ring(-tick, 6, 0.5, 0.2, 0), Particle.DUST, dust(0xffcb45, 1.0f));
            }
            case AURA_ZORZY -> {
                List<AuraPattern.Offset> points = AuraPattern.ring(tick, 12, 0.75, 0.1, 3);
                for (int i = 0; i < points.size(); i++) {
                    Color color = AURORA[(int) ((i + tick / 3) % AURORA.length)];
                    spawn(world, feet, List.of(points.get(i)), Particle.DUST, new Particle.DustOptions(color, 1.1f));
                }
            }
            case AURA_BURZOWA -> {
                spawn(world, feet, AuraPattern.ring(tick, 8, 0.7, 0.1, 0), Particle.DUST, dust(0x5a6a8a, 1.3f));
                spawn(world, feet, AuraPattern.ring(tick * 3, 3, 0.7, 0.2, 2), Particle.ELECTRIC_SPARK, null);
            }
            case AURA_OTCHLANI -> {
                spawn(world, feet, AuraPattern.ring(tick, 10, 0.7, 0.1, 2), Particle.DUST, dust(0x3a1466, 1.3f));
                spawn(world, feet, AuraPattern.ring(-tick, 3, 0.5, 0.3, 0), Particle.WITCH, null);
            }
            default -> {}
        }
    }

    /** A few particles of the aura drifting behind the back. */
    private static void trail(Cosmetic aura, Viewers world, Location feet, long tick) {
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
    static void capeParticle(Cosmetic cape, Viewers world, Location at) {
        Particle particle = switch (cape) {
            case PELERYNA_OGNISTA -> Particle.FLAME;
            case PELERYNA_BALWANKA -> Particle.SNOWFLAKE;
            case PELERYNA_GWIEZDNA -> Particle.END_ROD;
            case PELERYNA_KRESU, PELERYNA_OTCHLANI -> Particle.PORTAL;
            case PELERYNA_FENIKSA, SKRZYDLA_FENIKSA -> Particle.FLAME;
            case PELERYNA_LODOWEGO_STRAZNIKA, SKRZYDLA_KRYSZTALOWE -> Particle.SNOWFLAKE;
            case PELERYNA_SAKURY, SKRZYDLA_MOTYLA -> Particle.CHERRY_LEAVES;
            case SKRZYDLA_GALAKTYKI, SKRZYDLA_ZORZY -> Particle.END_ROD;
            case SKRZYDLA_CYBER, PELERYNA_BURZY -> Particle.ELECTRIC_SPARK;
            case PELERYNA_NOCNEGO_NIETOPERZA, SKRZYDLA_NIETOPERZA -> Particle.WITCH;
            case PELERYNA_GALAKTYKI -> Particle.END_ROD;
            case PELERYNA_NIEBIOS, SKRZYDLA_ANIOLA -> Particle.WAX_OFF;
            case SKRZYDLA_DRZEWA_ZYCIA, PELERYNA_DRZEWA_ZYCIA -> Particle.COMPOSTER;
            case PELERYNA_GWIAZDY_AVALONU -> Particle.END_ROD;
            default -> null;
        };
        if (particle != null) {
            world.spawnParticle(particle, at.getX(), at.getY(), at.getZ(), 1, 0.2, 0.3, 0.2, 0, null, true);
        }
    }

    private static <T> void spawn(
            Viewers world, Location feet, List<AuraPattern.Offset> points, Particle particle, T data) {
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
            case AURA_SAKURY -> Material.PINK_DYE;
            case AURA_GALAKTYKI -> Material.PURPLE_DYE;
            case AURA_FENIKSA -> Material.FIRE_CHARGE;
            case AURA_ZORZY -> Material.CYAN_DYE;
            case AURA_BURZOWA -> Material.LIGHTNING_ROD;
            case AURA_OTCHLANI -> Material.ENDER_EYE;
            case SLAD_OGNISTY -> Material.BLAZE_POWDER;
            case SLAD_LODOWY -> Material.SNOWBALL;
            case SLAD_SERDUSZEK -> Material.RED_DYE;
            case SLAD_NUTEK -> Material.NOTE_BLOCK;
            case SLAD_GWIEZDNY -> Material.NETHER_STAR;
            case SLAD_TECZOWY -> Material.PRISMARINE_CRYSTALS;
            case SLAD_SAKURY -> Material.PINK_PETALS;
            case SLAD_CIENIA -> Material.INK_SAC;
            case SLAD_ISKIER -> Material.GLOWSTONE_DUST;
            case SLAD_NATURY -> Material.OAK_SAPLING;
            case TELEPORT_BLYSK -> Material.FIREWORK_ROCKET;
            case TELEPORT_PORTAL -> Material.ENDER_PEARL;
            case TELEPORT_FENIKSA -> Material.FIRE_CHARGE;
            case TELEPORT_MROZU -> Material.PACKED_ICE;
            case TELEPORT_SAKURY -> Material.CHERRY_SAPLING;
            case TELEPORT_BURZY -> Material.LIGHTNING_ROD;
            case TELEPORT_GWIAZD -> Material.NETHER_STAR;
            case TELEPORT_CHMURKA -> Material.WHITE_WOOL;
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
                    SKRZYDLA_GALAKTYKI,
                    SKRZYDLA_TECZY,
                    SKRZYDLA_DRZEWA_ZYCIA -> Material.ELYTRA;
            case PELERYNA_GWIAZDY_AVALONU, PELERYNA_LODOWEGO_STRAZNIKA, PELERYNA_MCHOSTING -> Material.BLUE_BANNER;
            case PELERYNA_SPEKTRUM, PELERYNA_NIEBIOS -> Material.WHITE_BANNER;
            case PELERYNA_NOCNEGO_NIETOPERZA, PELERYNA_GALAKTYKI -> Material.PURPLE_BANNER;
            case PELERYNA_BURZY -> Material.BLUE_BANNER;
            case PELERYNA_TECZY -> Material.MAGENTA_BANNER;
            case PELERYNA_DRZEWA_ZYCIA -> Material.GREEN_BANNER;
            case PELERYNA_NOCNYCH_SZCZYTOW, PELERYNA_OTCHLANI -> Material.PURPLE_BANNER;
            case PELERYNA_BURSZTYNOWA, PELERYNA_FENIKSA -> Material.ORANGE_BANNER;
            case PELERYNA_SAKURY -> Material.PINK_BANNER;
            case PELERYNA_SMOCZEJ_LUSKI -> Material.GREEN_BANNER;
            case PLECAK_LISEK,
                    PLECAK_PANDA,
                    PLECAK_CZARNY_KOTEK,
                    PLECAK_MALY_SMOK,
                    PLECAK_AKSOLOTL,
                    PLECAK_ZABKA,
                    PLECAK_KROLIK,
                    PLECAK_DUSZEK -> Material.BUNDLE;
            case AUREOLA -> Material.GOLD_NUGGET;
            case KSIEGA -> Material.ENCHANTED_BOOK;
            case GWIAZDA -> Material.NETHER_STAR;
            case SERCE_OCEANU -> Material.HEART_OF_THE_SEA;
            case LATARENKA -> Material.SOUL_LANTERN;
            case KRYSZTAL -> Material.END_CRYSTAL;
            case KORONA -> Material.GOLDEN_HELMET;
            case PLANETA -> Material.MAGMA_CREAM;
            case PET_DINOZAUR -> Material.TURTLE_EGG;
            case LATAJACY_DUSZEK -> Material.WHITE_WOOL;
            case LATAJACY_FENIKS -> Material.BLAZE_ROD;
            case LATAJACY_WIELORYB -> Material.HEART_OF_THE_SEA;
            case LATAJACY_LODOWY_SMOK -> Material.BLUE_ICE;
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
            case GLOWA_CZAPKA_CZARNA, GLOWA_CZAPKA_BIALA -> Material.LEATHER_HELMET;
            case GLOWA_KAPTUR_KOTKA -> Material.GRAY_WOOL;
            case GLOWA_KAPTUR_PANDY -> Material.WHITE_WOOL;
            case GLOWA_KAPTUR_SMOKA -> Material.GREEN_WOOL;
            case GLOWA_KOWBOJ -> Material.BROWN_WOOL;
            case GLOWA_PIRAT -> Material.BLACK_WOOL;
            case GLOWA_SLUCHAWKI -> Material.JUKEBOX;
            case REKAWICE_OGNISTE,
                    REKAWICE_LODOWE,
                    REKAWICE_ZLOTE,
                    REKAWICE_OTCHLANI,
                    REKAWICE_ZORZY,
                    REKAWICE_SAKURY,
                    REKAWICE_GALAKTYKI,
                    REKAWICE_CYBER,
                    REKAWICE_NATURY,
                    REKAWICE_NIEBIOS,
                    REKAWICE_TECZOWE -> Material.LEATHER_CHESTPLATE;
            case BUTY_OGNISTE,
                    BUTY_LODOWE,
                    BUTY_ZLOTE,
                    BUTY_OTCHLANI,
                    BUTY_ZORZY,
                    BUTY_SAKURY,
                    BUTY_GALAKTYKI,
                    BUTY_CYBER,
                    BUTY_NATURY,
                    BUTY_NIEBIOS,
                    BUTY_TECZOWE -> Material.LEATHER_BOOTS;
            case GLOWA_HELM_FENIKSA, GLOWA_HELM_BURZY -> Material.GOLDEN_HELMET;
            case ZBROJA_FENIKSA, ZBROJA_BURZY -> Material.GOLDEN_CHESTPLATE;
            case GLOWA_HELM_LODOWCA, GLOWA_HELM_ZORZY, GLOWA_HELM_TECZY -> Material.DIAMOND_HELMET;
            case ZBROJA_LODOWCA, ZBROJA_ZORZY, ZBROJA_TECZY -> Material.DIAMOND_CHESTPLATE;
            case GLOWA_HELM_NIETOPERZA, GLOWA_HELM_GALAKTYKI -> Material.NETHERITE_HELMET;
            case ZBROJA_NIETOPERZA, ZBROJA_GALAKTYKI -> Material.NETHERITE_CHESTPLATE;
            case GLOWA_HELM_NIEBIOS, GLOWA_HELM_SAKURY -> Material.IRON_HELMET;
            case ZBROJA_NIEBIOS, ZBROJA_SAKURY -> Material.IRON_CHESTPLATE;
            case GLOWA_HELM_DRZEWA_ZYCIA -> Material.CHAINMAIL_HELMET;
            case ZBROJA_DRZEWA_ZYCIA -> Material.CHAINMAIL_CHESTPLATE;
        };
    }

    /** Whether the resource pack has a model for this cosmetic (capes, floating ornaments, headwear, armour). */
    static boolean hasModel(Cosmetic cosmetic) {
        return cosmetic.slot() == Slot.PELERYNA
                || cosmetic.slot() == Slot.NAKRYCIE
                || cosmetic.slot() == Slot.GLOWA
                || cosmetic.slot() == Slot.REKAWICE
                || cosmetic.slot() == Slot.BUTY
                || cosmetic.slot() == Slot.ZBROJA
                || cosmetic == Cosmetic.PET_DINOZAUR
                || (cosmetic.slot() == Slot.LATAJACY && pet(cosmetic).isEmpty());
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
            case REKAWICE_TECZOWE, BUTY_TECZOWE -> Particle.NOTE;
            default -> null;
        };
    }

    /** Made on first use: block data needs a running server, which the tests of this class do not have. */
    private static final class Earth {
        static final BlockData DATA = Material.COARSE_DIRT.createBlockData();
    }

    /**
     * The living effect of gloves or boots, drawn every tick at each of the two hands or feet
     * ({@code points}, offsets from {@code feet}): flames lick up, ice spikes grow, a rainbow
     * circles. {@code first} numbers the limbs, so that no two of them move in step.
     */
    static void limbs(
            Cosmetic worn, Viewers world, Location feet, List<AuraPattern.Offset> points, long tick, int first) {
        for (int i = 0; i < points.size(); i++) {
            AuraPattern.Offset point = points.get(i);
            limb(
                    worn,
                    world,
                    feet.getX() + point.x(),
                    feet.getY() + point.y(),
                    feet.getZ() + point.z(),
                    tick,
                    first + i);
        }
    }

    private static void limb(Cosmetic worn, Viewers world, double x, double y, double z, long tick, int limb) {
        long time = tick + limb * 3L;
        AuraPattern.Offset around = LimbFx.orbit(tick, 24, 0.2, limb * 0.25);
        double ax = x + around.x();
        double az = z + around.z();
        switch (worn) {
            case REKAWICE_OGNISTE, BUTY_OGNISTE -> {
                if (time % 3 == 0) { // a flame that climbs
                    world.spawnParticle(Particle.SMALL_FLAME, x, y, z, 0, 0, 1, 0, 0.035, null, false);
                }
                if (time % 14 == 0) {
                    world.spawnParticle(Particle.FLAME, x, y, z, 1, 0.08, 0.05, 0.08, 0.01, null, false);
                }
            }
            case REKAWICE_LODOWE, BUTY_LODOWE -> {
                for (AuraPattern.Offset shard : LimbFx.spike(tick, limb)) { // an ice spike grows out
                    world.spawnParticle(
                            Particle.DUST,
                            x + shard.x(),
                            y + shard.y(),
                            z + shard.z(),
                            1,
                            0,
                            0,
                            0,
                            0,
                            dust(shard.y() > 0.3 ? 0xffffff : 0xa8e4ff, 0.6f),
                            false);
                }
                if (time % 9 == 0) {
                    world.spawnParticle(Particle.SNOWFLAKE, x, y, z, 1, 0.1, 0.08, 0.1, 0, null, false);
                }
            }
            case REKAWICE_ZLOTE, BUTY_ZLOTE -> {
                if (time % 5 == 0) {
                    world.spawnParticle(Particle.WAX_ON, ax, y, az, 1, 0.03, 0.06, 0.03, 0, null, false);
                }
            }
            case REKAWICE_OTCHLANI, BUTY_OTCHLANI -> {
                if (time % 3 == 0) { // the abyss pulls violet sparks in
                    world.spawnParticle(Particle.PORTAL, x, y - 0.1, z, 2, 0.1, 0.1, 0.1, 0.25, null, false);
                }
                if (time % 6 == 0) {
                    world.spawnParticle(Particle.DUST, ax, y, az, 1, 0, 0, 0, 0, dust(0x9a4af0, 0.7f), false);
                }
            }
            case REKAWICE_ZORZY, BUTY_ZORZY -> {
                if (time % 2 == 0) { // a ribbon of the aurora that changes colour as it fades
                    Color from = AURORA[(int) (tick / 10 % AURORA.length)];
                    Color to = AURORA[(int) ((tick / 10 + 1) % AURORA.length)];
                    world.spawnParticle(
                            Particle.DUST_COLOR_TRANSITION,
                            ax,
                            y + Math.sin(tick * 0.2 + limb) * 0.08,
                            az,
                            1,
                            0,
                            0,
                            0,
                            0,
                            new Particle.DustTransition(from, to, 0.8f),
                            false);
                }
            }
            case REKAWICE_SAKURY, BUTY_SAKURY -> {
                if (time % 7 == 0) {
                    world.spawnParticle(Particle.CHERRY_LEAVES, x, y + 0.1, z, 1, 0.12, 0.05, 0.12, 0, null, false);
                }
                if (time % 4 == 0) {
                    world.spawnParticle(Particle.DUST, ax, y, az, 1, 0, 0, 0, 0, dust(0xffb0d0, 0.6f), false);
                }
            }
            case REKAWICE_GALAKTYKI, BUTY_GALAKTYKI -> {
                if (time % 2 == 0) { // two small planets circle the limb
                    world.spawnParticle(Particle.DUST, ax, y, az, 1, 0, 0, 0, 0, dust(0xa070ff, 0.6f), false);
                    world.spawnParticle(
                            Particle.DUST,
                            2 * x - ax,
                            y + 0.06,
                            2 * z - az,
                            1,
                            0,
                            0,
                            0,
                            0,
                            dust(0xff8ad8, 0.5f),
                            false);
                }
                if (time % 12 == 0) {
                    world.spawnParticle(Particle.END_ROD, x, y, z, 1, 0.12, 0.1, 0.12, 0.004, null, false);
                }
            }
            case REKAWICE_CYBER, BUTY_CYBER -> {
                if (time % 5 == 0) {
                    world.spawnParticle(Particle.ELECTRIC_SPARK, x, y, z, 1, 0.08, 0.08, 0.08, 0.04, null, false);
                }
                if (time % 34 == 0) { // now and then a crackle
                    world.spawnParticle(Particle.ELECTRIC_SPARK, x, y, z, 6, 0.1, 0.12, 0.1, 0.25, null, false);
                }
            }
            case REKAWICE_NATURY, BUTY_NATURY -> {
                if (time % 8 == 0) { // leaves fall off, crumbs of earth drop
                    world.spawnParticle(
                            Particle.TINTED_LEAVES,
                            x,
                            y + 0.1,
                            z,
                            1,
                            0.1,
                            0.05,
                            0.1,
                            0,
                            Color.fromRGB(0x4cc040),
                            false);
                }
                if (time % 11 == 0) {
                    world.spawnParticle(Particle.BLOCK, x, y, z, 2, 0.06, 0.03, 0.06, 0, Earth.DATA, false);
                }
                if (time % 30 == 0) {
                    world.spawnParticle(Particle.COMPOSTER, x, y, z, 2, 0.1, 0.1, 0.1, 0, null, false);
                }
            }
            case REKAWICE_NIEBIOS, BUTY_NIEBIOS -> {
                if (time % 4 == 0) { // light rises like a feather
                    world.spawnParticle(
                            Particle.DUST, ax, y + (time % 24) * 0.012, az, 1, 0, 0, 0, 0, dust(0xfff6d8, 0.6f), false);
                }
                if (time % 10 == 0) {
                    world.spawnParticle(Particle.WAX_OFF, x, y, z, 1, 0.1, 0.1, 0.1, 0, null, false);
                }
            }
            case REKAWICE_TECZOWE, BUTY_TECZOWE -> {
                if (time % 2 == 0) { // a rainbow that circles and changes colour
                    world.spawnParticle(
                            Particle.DUST,
                            ax,
                            y + Math.sin(tick * 0.25 + limb) * 0.06,
                            az,
                            1,
                            0,
                            0,
                            0,
                            0,
                            new Particle.DustOptions(RAINBOW[(int) ((tick / 3 + limb) % RAINBOW.length)], 0.7f),
                            false);
                }
            }
            default -> {}
        }
    }

    /** Floating ornaments that hover over the head; the others circle around it. */
    static boolean hovers(Cosmetic cosmetic) {
        return cosmetic == Cosmetic.AUREOLA || cosmetic == Cosmetic.KORONA;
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
