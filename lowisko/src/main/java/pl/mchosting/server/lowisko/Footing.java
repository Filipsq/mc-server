package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.function.Supplier;
import org.bukkit.Location;
import org.bukkit.util.Vector;
import org.joml.Vector3f;

/**
 * Where the double of an angler stands in a {@link Tussle}: on land where they stand themselves, on a boat at a place near its side.
 *
 * @param feet between the feet at the beginning; it looks where the double looks
 * @param eyes where the eyes of the angler are, counted from the feet; null if they may find a place themselves
 * @param wide from where they see how the double comes running; null if there is no other place for them
 * @param run the way on which it comes, in blocks from the feet: to its left, up and ahead ({@link Runup}); empty if nobody knows one
 * @param side from which side one can see the double from beside: -1 from the left, 1 from the right, 0 from none
 * @param front whether nothing is in the way of somebody who looks at it from the front, as far as anybody knows
 * @param now between the feet at this moment, because a boat rocks
 */
record Footing(Location feet, Eyes eyes, Eyes wide, List<Vector3f> run, int side, boolean front, Supplier<Vector> now) {

    /** Blocks behind the double, to its right and above its feet. */
    record Eyes(double behind, double beside, double above) {}

    /** On something that stands still. */
    static Footing still(Location feet) {
        // A new one every time: whoever asks for it may count with it.
        return new Footing(feet, null, null, List.of(), 0, true, feet::toVector);
    }
}
