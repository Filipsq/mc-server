package pl.mchosting.server.kosmetyki;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;

/**
 * A pet of the shop made of 3D parts: its trunk is a display that goes its way, and its head, legs, wings and tail ride
 * the trunk, so the players' games keep them together. {@link PetMotion} moves them.
 */
final class PetRig {

    /** How far away a pet is drawn (1 is 64 blocks). */
    private static final float RANGE = 0.6f;

    /** Degrees it has to turn before its parts are turned after it. */
    private static final float TURN = 1.5f;

    private final List<GearPart> parts;
    private final List<ItemDisplay> displays = new ArrayList<>();
    private final PetMotion motion;
    private float yaw;
    private float tilt;

    /** @param at where its zero is, and which way it looks */
    PetRig(Cosmetic pet, Location at) {
        parts = GearPart.of(pet);
        PetHabit habit = PetHabit.of(pet);
        yaw = at.getYaw();
        for (GearPart part : parts) {
            ItemStack model = Pack.withModel(ItemStack.of(Material.PAPER), part.model());
            ItemDisplay display = Wearers.display(at, model, part.size(), true);
            display.setViewRange(RANGE);
            displays.add(display);
        }
        motion = new PetMotion(habit, parts, trunk().getEntityId() * 37);
        for (int i = 0; i < displays.size(); i++) {
            displays.get(i).setTransformation(motion.pose(parts.get(i)));
            if (i > 0) {
                trunk().addPassenger(displays.get(i));
            }
        }
        trunk().setShadowRadius(0.3f);
    }

    /** All its parts. */
    List<ItemDisplay> displays() {
        return displays;
    }

    private ItemDisplay trunk() {
        return displays.getFirst();
    }

    /** Whether one of its parts is gone, or it stayed in another world. */
    boolean lost(Location near) {
        return displays.stream().anyMatch(part -> !Wearers.fits(part, near));
    }

    /**
     * One tick later.
     *
     * @param to where its zero is now, and which way it looks
     * @param moved how far it went sideways since the last tick, in blocks
     */
    void tick(Location to, double moved) {
        motion.tick(moved);
        Location at = to.clone().add(0, motion.lift(), 0);
        boolean turns =
                Math.abs(AuraPattern.turnBetween(yaw, to.getYaw())) > TURN || Math.abs(tilt - motion.tilt()) > TURN;
        if (turns) {
            yaw = to.getYaw();
            tilt = motion.tilt();
        }
        at.setYaw(yaw);
        at.setPitch(tilt);
        Location before = trunk().getLocation();
        if (turns || before.distanceSquared(at) > 0) {
            trunk().teleport(at);
        }
        for (int i = 0; i < parts.size(); i++) {
            ItemDisplay display = displays.get(i);
            if (turns && i > 0) {
                display.setRotation(yaw, tilt);
            }
            int ticks = motion.due(parts.get(i).hold());
            if (ticks > 0) {
                display.setInterpolationDelay(0);
                display.setInterpolationDuration(ticks);
                display.setTransformation(motion.pose(parts.get(i)));
            }
        }
    }

    void remove() {
        displays.forEach(ItemDisplay::remove);
    }
}
