package pl.mchosting.server.lowy;

import java.util.List;
import java.util.Locale;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.joml.Matrix4f;

/** The real animal drives movement. Its gem shell is purely cosmetic. */
final class GemPet {
    private final Entity animal;
    private final ItemDisplay shell;
    private final double lift;
    private Location last;

    private GemPet(Entity animal, Specimen specimen, boolean reveal) {
        this.animal = animal;
        float scale = (float) Math.clamp(animal.getHeight() * 1.08, 0.65, reveal ? 5.0 : 3.7);
        lift = scale / 2.0;
        last = position();
        var stack = new ItemStack(Material.PAPER);
        stack.editMeta(meta -> {
            String kind = SpeciesLook.entity(specimen.species()).name().toLowerCase(Locale.ROOT);
            meta.setItemModel(new NamespacedKey("mchosting", "lowy/okazy/" + kind));
            var data = meta.getCustomModelDataComponent();
            var coat = specimen.finish();
            boolean rainbow = Colors.RAINBOW.equals(coat.color());
            var base = Color.fromRGB(
                    rainbow ? 0xff4585 : Integer.parseInt(coat.color().substring(1), 16));
            data.setColors(List.of(
                    base,
                    rainbow ? Color.fromRGB(0x6750ff) : shade(base, 0.6),
                    rainbow ? Color.fromRGB(0xffcf40) : base.mixColors(Color.WHITE),
                    Color.fromRGB(0x1b1129),
                    Color.WHITE,
                    rainbow ? Color.AQUA : shade(base, 0.35)));
            meta.setCustomModelDataComponent(data);
        });
        shell = animal.getWorld().spawn(last, ItemDisplay.class, d -> {
            d.setPersistent(false);
            d.addScoreboardTag(Pens.TAG);
            d.setItemStack(stack);
            d.setBrightness(new Display.Brightness(15, 15));
            d.setTeleportDuration(2);
            d.setTransformationMatrix(new Matrix4f().scale(scale));
            if (!reveal) {
                d.customName(animal.customName());
                d.setCustomNameVisible(true);
                d.setDisplayHeight(scale * 1.35f);
            }
        });
        animal.setVisibleByDefault(false);
    }

    private static Color shade(Color c, double k) {
        return Color.fromRGB((int) (k * c.getRed()), (int) (k * c.getGreen()), (int) (k * c.getBlue()));
    }

    static GemPet create(Entity entity, Specimen specimen, boolean reveal) {
        if (specimen.finish() == Finish.ZWYKLY || !CrateShow.available(entity.getServer())) return null;
        return new GemPet(entity, specimen, reveal);
    }

    private Location position() {
        var pos = animal.getLocation().add(0, lift, 0);
        pos.setPitch(0f);
        return pos;
    }

    void sync() {
        if (!animal.isValid()) {
            remove();
            return;
        }
        var next = position();
        if (last.distanceSquared(next) > 0.0004 || Math.abs(next.getYaw() - last.getYaw()) > 2) {
            shell.teleport(next);
            last = next;
        }
    }

    void remove() {
        shell.remove();
    }
}
