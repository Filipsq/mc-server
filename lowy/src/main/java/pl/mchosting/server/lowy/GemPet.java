package pl.mchosting.server.lowy;

import org.bukkit.Color;
import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Sheep;
import org.bukkit.entity.Shulker;
import org.bukkit.inventory.ItemStack;
import org.joml.Matrix4f;

/** Keep the vanilla animal, pose and movement. Only dye species that support it. */
final class GemPet {
    private GemPet() {}

    static DyeColor dye(Finish coat) {
        return switch (coat) {
            case ZWYKLY, NETHERYTOWY -> DyeColor.PURPLE;
            case SREBRNY -> DyeColor.LIGHT_GRAY;
            case MIEDZIANY -> DyeColor.ORANGE;
            case ZLOTY, GWIEZDNY -> DyeColor.YELLOW;
            case RUBINOWY -> DyeColor.RED;
            case SZMARAGDOWY -> DyeColor.LIME;
            case DIAMENTOWY -> DyeColor.LIGHT_BLUE;
            case SZAFIROWY -> DyeColor.BLUE;
            case TECZOWY -> DyeColor.PINK;
            case ZORZOWY -> DyeColor.CYAN;
            case GALAKTYCZNY, PUSTKOWY -> DyeColor.MAGENTA;
        };
    }

    static void tint(Entity animal, Finish coat) {
        if (coat == Finish.ZWYKLY) return;
        if (animal instanceof Sheep sheep) sheep.setColor(dye(coat));
        if (animal instanceof Shulker shulker) shulker.setColor(dye(coat));
    }

    static void shimmer(Entity animal, Finish coat) {
        double phase = animal.getTicksLived() * .045 + animal.getEntityId();
        int rgb = Colors.RAINBOW.equals(coat.color())
                ? java.awt.Color.HSBtoRGB((float) (phase % 1), .85f, 1f) & 0xffffff
                : Integer.parseInt(coat.color().substring(1), 16);
        double r = Math.max(.35, animal.getWidth() * .52);
        var point = animal.getLocation()
                .add(r * Math.cos(phase), Math.max(.4, animal.getHeight() * .6), r * Math.sin(phase));
        animal.getWorld()
                .spawnParticle(
                        Particle.DUST, point, 2, .08, .08, .08, 0, new Particle.DustOptions(Color.fromRGB(rgb), .65f));
    }

    /** The vanilla shulker shell is shown without a solid mob blocking the pen. */
    static ItemDisplay penShulker(Location at, Specimen specimen) {
        float size = (float) Math.min(3.7, specimen.size().scale() * 1.14);
        var item = new ItemStack(Material.valueOf(dye(specimen.finish()).name() + "_SHULKER_BOX"));
        return at.getWorld().spawn(at, ItemDisplay.class, d -> {
            d.setItemStack(item);
            d.setBrightness(new Display.Brightness(15, 15));
            d.setDisplayHeight(size * 1.25f);
            d.setTransformationMatrix(new Matrix4f().translate(0, size / 2, 0).scale(size));
        });
    }
}
