package pl.mchosting.server.lowisko;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import org.bukkit.Location;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The float at the end of a line: the same one that hangs from the rod, and under it the same bait (lowisko_rods.py). The float of the
 * game has an empty picture in the pack. This one rides on it, so it goes wherever the hook goes, and it hangs from the end of the
 * line, because that is where the game puts whoever rides on a hook.
 */
final class Bob {

    /** How much bigger than on the rod: about as big as the float of the game, and far out it still has to be seen. */
    static final float SIZE = 4;

    /** So far above the end of the line its top is, in blocks: half of it looks out of the water. */
    private static final float LIFT = 0.21f;

    private final LowiskoPlugin game;
    private final ItemDisplay shape;

    /** @param journal the one of the angler: the float is that of their rod, a golden one too, and the bait is what they fish with */
    Bob(LowiskoPlugin game, Player player, FishHook hook, Journal journal) {
        this.game = game;
        ItemStack item = Vessel.item(game, model(journal.rod, journal.mastery.shines(journal.rod)));
        bait(item, journal.lure);
        Location at = hook.getLocation();
        // The front of the bait looks at the angler.
        at.setYaw(player.getYaw());
        at.setPitch(0);
        shape = hook.getWorld().spawn(at, ItemDisplay.class, one -> {
            one.setPersistent(false);
            one.setItemStack(item);
            one.setTransformation(new Transformation(
                    new Vector3f(0, LIFT, 0), new Quaternionf(), new Vector3f(SIZE), new Quaternionf()));
        });
        hook.addPassenger(shape);
    }

    static String model(Rod rod, boolean gold) {
        return (gold ? "zlota_" : "") + "splawik_" + rod.id();
    }

    /** Tells the model of a rod or of a float what hangs below it. */
    static void bait(ItemStack item, Lure lure) {
        item.setData(
                DataComponentTypes.CUSTOM_MODEL_DATA,
                CustomModelData.customModelData().addString(lure.id()).build());
    }

    /** For the angler alone: whether they see it, or something else in its place like the {@link Pennant}. */
    void shows(Player player, boolean on) {
        if (on) {
            player.showEntity(game, shape);
        } else {
            player.hideEntity(game, shape);
        }
    }

    void remove() {
        shape.remove();
    }
}
