package pl.mchosting.server.kosmetyki;

import java.util.List;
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

    /** Draws one moment of an aura around {@code feet}; called every other tick. */
    static void aura(Cosmetic aura, World world, Location feet, long tick) {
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
            case SKRZYDLA_ANIOLA -> Material.FEATHER;
            case SKRZYDLA_LODOWE -> Material.PACKED_ICE;
            case SKRZYDLA_NIETOPERZA -> Material.PHANTOM_MEMBRANE;
            case SKRZYDLA_MOTYLA -> Material.PINK_PETALS;
            case SKRZYDLA_OGNISTE -> Material.FIRE_CHARGE;
            case KORONA_ZLOTA -> Material.GOLDEN_HELMET;
            case KORONA_DIAMENTOWA -> Material.DIAMOND_HELMET;
            case HELM_RYCERZA -> Material.IRON_HELMET;
            case HELM_WIKINGA -> Material.CHAINMAIL_HELMET;
            case AUREOLA -> Material.GOLD_NUGGET;
            case PET_KURCZAK -> Material.CHICKEN_SPAWN_EGG;
            case PET_KOTEK -> Material.CAT_SPAWN_EGG;
            case PET_LISEK -> Material.FOX_SPAWN_EGG;
            case PET_PSZCZOLKA -> Material.BEE_SPAWN_EGG;
            case PET_ZABKA -> Material.FROG_SPAWN_EGG;
            case PET_AKSOLOTL -> Material.AXOLOTL_SPAWN_EGG;
        };
    }

    /** Whether the resource pack has a model for this cosmetic (wings and headwear). */
    static boolean hasModel(Cosmetic cosmetic) {
        return cosmetic.slot() == Slot.SKRZYDLA || cosmetic.slot() == Slot.NAKRYCIE;
    }

    static EntityType pet(Cosmetic pet) {
        return switch (pet) {
            case PET_KURCZAK -> EntityType.CHICKEN;
            case PET_KOTEK -> EntityType.CAT;
            case PET_LISEK -> EntityType.FOX;
            case PET_PSZCZOLKA -> EntityType.BEE;
            case PET_ZABKA -> EntityType.FROG;
            case PET_AKSOLOTL -> EntityType.AXOLOTL;
            default -> throw new IllegalArgumentException(pet + " is not a pet");
        };
    }
}
