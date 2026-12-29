package pl.mchosting.server.lowisko;

import java.util.Optional;
import java.util.UUID;

/**
 * A fish that has fallen out of somebody, see {@link Theft}: it flies into the water and swims there for whoever comes first. Times
 * are in ticks.
 *
 * @param begins when it was pulled out
 */
record Booty(UUID thief, UUID owner, Catch fish, double x, double z, int begins) {

    /** So long it flies. */
    static final int FLIES = 26;

    /** Then it swims there for so long. */
    static final int SWIMS = 15 * 20;

    /** The age at which nobody was fast enough. */
    static final int OVER = FLIES + SWIMS;

    /** The line of whoever has pulled is in a tangle for so long: its owner did not know that there would be a race. */
    static final int TANGLE = 50;

    /** A float that lies so near to it has it, in blocks. */
    static final double RING = 2.5;

    /** So far a line can be thrown from a boat, in blocks, with a little left; from the high deck of a ship it is more. */
    private static final double REACH = 11;

    static final double FAR = 13;

    /** Free water is looked for so far around the two it is about. */
    private static final int AROUND = 14;

    /** Its owner has the shorter way to it by so much: they did not know that there would be a race. */
    private static final double SOONER = 1.25;

    /** So much room, in blocks, is around the middle of the ring; if there is none between large ships, at least so much. */
    private static final double ROOM = RING + 0.6;

    private static final double LITTLE = 1.2;

    /** Whether water is free for so many blocks around a place. */
    interface Water {
        boolean free(double x, double z, double room);
    }

    /** Where a fish falls: into free water between two boats, or beside them, where both throw their lines easily. */
    static Optional<Aim.Spot> falls(double thiefX, double thiefZ, double ownerX, double ownerZ, Water water) {
        return falls(thiefX, thiefZ, ownerX, ownerZ, water, ROOM, REACH)
                .or(() -> falls(thiefX, thiefZ, ownerX, ownerZ, water, LITTLE, REACH))
                .or(() -> falls(thiefX, thiefZ, ownerX, ownerZ, water, LITTLE, FAR));
    }

    private static Optional<Aim.Spot> falls(
            double thiefX, double thiefZ, double ownerX, double ownerZ, Water water, double room, double reach) {
        Aim.Spot best = null;
        double least = reach;
        for (int i = -AROUND; i <= AROUND; i++) {
            for (int j = -AROUND; j <= AROUND; j++) {
                double x = (thiefX + ownerX) / 2 + i;
                double z = (thiefZ + ownerZ) / 2 + j;
                double way = Math.max(Math.hypot(x - thiefX, z - thiefZ), SOONER * Math.hypot(x - ownerX, z - ownerZ));
                if (way < least && water.free(x, z, room)) {
                    least = way;
                    best = new Aim.Spot(x, z);
                }
            }
        }
        return Optional.ofNullable(best);
    }

    /** Whether it is in the water. */
    boolean swims(int now) {
        return now >= begins + FLIES && !gone(now);
    }

    /** Nobody was fast enough. */
    boolean gone(int now) {
        return now >= begins + OVER;
    }

    /** What the sign over it counts down. */
    int seconds(int now) {
        return Math.clamp(Math.ceilDiv(begins + OVER - now, 20), 0, SWIMS / 20);
    }

    boolean near(double floatX, double floatZ) {
        return Math.hypot(floatX - x, floatZ - z) <= RING;
    }

    /** Whether it is about somebody: they have pulled it out, or it is theirs. */
    boolean about(UUID player) {
        return player.equals(thief) || player.equals(owner);
    }

    /** Whether somebody still sorts out their line. */
    boolean tangled(UUID player, int now) {
        return player.equals(thief) && now < begins + TANGLE;
    }
}
