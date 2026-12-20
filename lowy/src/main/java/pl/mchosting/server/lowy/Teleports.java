package pl.mchosting.server.lowy;

import java.util.Optional;
import java.util.OptionalInt;

/**
 * The teleport compass of the rebirth shop ({@link RebirthPerk#KOMPAS}): one click puts the player
 * right in front of a shopkeeper, in their own base, before the leaderboards or before the crates.
 * Only where the player lands; all coordinates are of map 0.
 */
final class Teleports {

    /** Where the player stands and which way they look. */
    record Landing(Point at, float yaw) {}

    enum Spot {
        RUSZNIKARZ("Rusznikarz", "broń"),
        OPTYK("Optyk", "ulepszenia i mnożniki"),
        PLATNERZ("Płatnerz", "tarcze treningowe"),
        HODOWCA("Hodowca", "zwierzęta i zagroda"),
        BANKIER("Bankier", "sklep odrodzeń"),
        ZAGRODA("Twoja zagroda", "brama zagrody i Twoja strzelnica"),
        TOPKI("Topki", "najlepsi łowcy i podium"),
        SKRZYNIE("Skrzynie", "skrzynie z nagrodami");

        private final String displayName;
        private final String description;

        Spot(String displayName, String description) {
            this.displayName = displayName;
            this.description = description;
        }

        String displayName() {
            return displayName;
        }

        String description() {
            return description;
        }

        /** The stall of this shopkeeper (as in {@link Stalls}), or -1 for the other places. */
        int stall() {
            return ordinal() < Stalls.COUNT ? ordinal() : -1;
        }
    }

    /** The player stands this far from the rear wall of a bay of the plaza's wings. */
    private static final double WING_DEPTH = -5.5;

    private Teleports() {}

    /**
     * Where {@code spot} lands a player whose base is {@code ownPlot}; empty for the base of a
     * player who has none yet.
     */
    static Optional<Landing> landing(Spot spot, OptionalInt ownPlot) {
        double feet = Layout.STAND_Y + 1;
        return switch (spot) {
            case RUSZNIKARZ, OPTYK, PLATNERZ, HODOWCA, BANKIER -> {
                Point keeper = Stalls.keeper(spot.stall());
                // On the block before the counter, looking north at the shopkeeper.
                yield Optional.of(new Landing(new Point(keeper.x(), feet, Stalls.COUNTER_Z + 1.5), 180f));
            }
            case ZAGRODA -> {
                if (ownPlot.isEmpty()) {
                    yield Optional.empty();
                }
                Plot plot = Layout.plot(ownPlot.getAsInt());
                // In the yard, on the aisle, looking at the gate of the pen.
                yield Optional.of(new Landing(
                        new Point(plot.aisleX() + 0.5, feet, plot.trainingZ() + 0.5), plot.opensNorth() ? 180f : 0f));
            }
            case TOPKI -> Optional.of(wing(1));
            case SKRZYNIE -> Optional.of(wing(-1));
        };
    }

    /** Before the middle bay of the east (podium) or west (crates) wing, looking at it. */
    private static Landing wing(int side) {
        PlazaArc bay = PlazaArc.MIDDLE;
        return new Landing(bay.at(side, 0, Layout.STAND_Y + 1, WING_DEPTH), bay.yaw(side) - 180f);
    }
}
