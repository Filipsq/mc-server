package pl.mchosting.server.core;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.api.Figures;

/** What is in the world of a figure: an item display for every part, all of them at its feet. */
final class FigureBody {
    private final String name;
    private final FigurePlan plan;
    private final Figures.Place place;
    private final Figures.Style style;
    private final Map<FigurePlan.Part, ItemDisplay> parts = new LinkedHashMap<>();
    /** How many times as large as its style says it is drawn from the next move on. */
    float size = 1;

    FigureBody(String name, FigurePlan plan, Figures.Place place, Figures.Style style) {
        this.name = name;
        this.plan = plan;
        this.place = place;
        this.style = style;
    }

    /** Puts the figure into the world as it is at a tick. {@code also}: what else each display needs before it is seen. */
    void show(World world, int tick, Consumer<ItemDisplay> also) {
        Location feet = new Location(world, place.x(), place.y(), place.z(), place.yaw(), 0);
        for (FigurePlan.Part part : plan.parts) {
            if (style.without().contains(part.name())) continue;
            ItemStack item = ItemStack.of(Material.PAPER);
            item.editMeta(
                    meta -> meta.setItemModel(new NamespacedKey("mchosting", "postac/" + name + "/" + part.name())));
            FigurePlan.Pose pose = plan.pose(part, tick);
            parts.put(part, world.spawn(feet, ItemDisplay.class, e -> {
                e.setPersistent(false);
                e.setItemStack(item);
                e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                e.setBrightness(new Display.Brightness(style.light(), style.light()));
                e.setTransformation(transformation(pose));
                if (style.outline() != Figures.Style.NO_OUTLINE) {
                    e.setGlowing(true);
                    e.setGlowColorOverride(Color.fromRGB(style.outline()));
                }
                if (parts.isEmpty() && style.shadow()) {
                    e.setShadowRadius(.42f * style.scale());
                    e.setShadowStrength(.7f);
                }
                also.accept(e);
            }));
        }
    }

    void hide() {
        parts.values().forEach(ItemDisplay::remove);
        parts.clear();
    }

    boolean shown() {
        return !parts.isEmpty();
    }

    /** Whether the world has lost a part of it, for example with its chunk. */
    boolean broken() {
        return parts.values().stream().anyMatch(shown -> !shown.isValid());
    }

    Collection<ItemDisplay> displays() {
        return Collections.unmodifiableCollection(parts.values());
    }

    void each(BiConsumer<FigurePlan.Part, ItemDisplay> action) {
        parts.forEach(action);
    }

    /** How high it ever reaches over its feet, in blocks. */
    float top() {
        return plan.top * style.scale() * size / 16;
    }

    /** Tells a display where its part goes, and how long it takes. */
    void move(ItemDisplay shown, FigurePlan.Pose pose, int ticks) {
        shown.setInterpolationDelay(0);
        shown.setInterpolationDuration(ticks);
        shown.setTransformation(transformation(pose));
    }

    private Transformation transformation(FigurePlan.Pose pose) {
        float scale = style.scale() * size;
        return new Transformation(
                new Vector3f(pose.at()).mul(scale / 16),
                new Quaternionf(pose.turn()),
                new Vector3f(scale),
                new Quaternionf());
    }

    /** A point of the figure in the world. */
    Location at(Vector3f point) {
        Vector3f p = new Vector3f(point).mul(style.scale() * size / 16).rotateY((float) -Math.toRadians(place.yaw()));
        return new Location(
                parts.values().iterator().next().getWorld(), place.x() + p.x, place.y() + p.y, place.z() + p.z);
    }
}
