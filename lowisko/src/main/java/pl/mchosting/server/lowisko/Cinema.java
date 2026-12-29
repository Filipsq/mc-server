package pl.mchosting.server.lowisko;

import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

/**
 * A short scene that a player watches with other eyes than their own: the hands, the board and the bars of the events are
 * gone meanwhile and the player stands still. Shift ends it. Without {@link Lens} there is no scene at all.
 */
final class Cinema {

    private final LowiskoPlugin game;
    private final Player player;
    private final NamespacedKey key;
    private final Lens lens;
    private final int slot;
    private ItemStack held;
    private ItemStack unseen;
    private boolean sneaks;
    private boolean skips;
    private boolean closed;

    /** Begins at once: the eyes are at {@code first} as soon as the game of the player can look through them. */
    Cinema(LowiskoPlugin game, Player player, Location first) {
        this.game = game;
        this.player = player;
        this.key = new NamespacedKey(game, "scena");
        this.lens = Lens.open(game, player);
        this.slot = player.getInventory().getHeldItemSlot();
        this.sneaks = player.getCurrentInput().isSneak();
        if (lens == null) {
            closed = true;
            return;
        }
        lens.look(first, 1);
        game.panel().show(player, false);
        still(true);
        held = player.getInventory().getItemInMainHand().clone();
        unseen = held.clone();
        if (game.getServer().isResourcePackRequired() && !unseen.isEmpty()) {
            unseen.editMeta(meta -> meta.setItemModel(Tackle.unseen(Rod.PATYK, false)));
        }
        player.getInventory().setItemInMainHand(unseen);
    }

    /** Eyes at a place that look at another one. */
    static Location eyes(Location from, Vector at) {
        return from.clone().setDirection(at.clone().subtract(from.toVector()));
    }

    /** The eyes go on to a place; 1 tick: they are there at once. */
    void look(Location eyes, int length) {
        if (!closed) {
            lens.look(eyes, length);
        }
    }

    /** The eyes are at another place at once, as in a film. */
    void cut(Location eyes) {
        if (!closed) {
            lens.cut(eyes);
        }
    }

    /**
     * One tick.
     *
     * @return false when it is over and the player looks through their own eyes again
     */
    boolean tick() {
        if (lens == null) {
            return false;
        }
        boolean now = player.getCurrentInput().isSneak();
        skips |= now && !sneaks;
        sneaks = now;
        lens.tick();
        if (lens.gone()) {
            restore();
            return false;
        }
        return true;
    }

    /** Whether the player has asked for the end. */
    boolean skips() {
        return skips;
    }

    /** The eyes glide back into the head within so many ticks. */
    void back(int length) {
        if (!closed) {
            closed = true;
            lens.back(length, player::getLocation);
        }
    }

    /** Ends it at once, for a cut or when the player leaves. */
    void remove() {
        closed = true;
        if (lens != null) {
            lens.remove();
        }
        restore();
    }

    private void restore() {
        if (held == null) {
            return;
        }
        // Whatever somebody else has put there meanwhile stays.
        if (unseen.equals(player.getInventory().getItem(slot))) {
            player.getInventory().setItem(slot, held);
        }
        held = null;
        still(false);
        game.panel().show(player, true);
    }

    private void still(boolean on) {
        for (Attribute one : new Attribute[] {Attribute.MOVEMENT_SPEED, Attribute.JUMP_STRENGTH}) {
            AttributeInstance value = player.getAttribute(one);
            if (value != null) {
                value.removeModifier(key);
                if (on) {
                    value.addTransientModifier(
                            new AttributeModifier(key, -1, AttributeModifier.Operation.MULTIPLY_SCALAR_1));
                }
            }
        }
    }
}
