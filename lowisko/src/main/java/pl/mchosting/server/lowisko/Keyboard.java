package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Which keys somebody has pressed since the last time one asked, in their order: a key that stays down counts once, and one that goes
 * down and up again between two ticks counts, too. The game only tells which keys are down right now.
 */
final class Keyboard {

    private final Set<Order> down = EnumSet.noneOf(Order.class);
    private final List<Order> pressed = new ArrayList<>();

    /**
     * What is down from now on.
     *
     * @param space the space bar or Shift
     */
    void now(boolean left, boolean right, boolean up, boolean back, boolean space) {
        key(Order.LEFT, left);
        key(Order.RIGHT, right);
        key(Order.UP, up);
        key(Order.DOWN, back);
        key(Order.LAND, space);
    }

    private void key(Order order, boolean isDown) {
        if (!isDown) {
            down.remove(order);
        } else if (down.add(order)) {
            pressed.add(order);
        }
    }

    /** All that went down since the last time; whoever asks has seen them then. */
    List<Order> taken() {
        List<Order> all = List.copyOf(pressed);
        pressed.clear();
        return all;
    }
}
