package pl.mchosting.server.legendy;

import pl.mchosting.server.legendy.combat.Vec;

/**
 * Where companions stand and run around an enemy, so that the player who fights it always sees it (Fiq 2026-12-23).
 * Pure, no Bukkit; everything is flat.
 */
final class CompanionFlank {
    /** The gap between an enemy and a companion that waits beside it, and how much wider it is before a blow lands. */
    private static final double GAP = 1.2, YIELD = 1.5;

    /** From how near an enemy a companion with this post is no longer beside it but beside its player. */
    static final double NEAR = 5, STAYS = 4;

    /** How much room those that fight from afar want before an enemy, and how far they give way for it. */
    private static final double ROOM = 5, GIVES = 3;

    /** How far aside the way to an enemy leads at most, and as a share of its length. */
    private static final double BOW = 2.5, SHARE = .28;

    /** The place of a tank: beside the enemy as its player sees it, with nothing of its own in front of it. */
    static Vec beside(Vec owner, Vec enemy, double radius, double half, int side, boolean yielding) {
        Vec line = enemy.sub(owner).flat().unit();
        double off = radius + half + GAP + (yielding ? YIELD : 0);
        return enemy.add(line.turn(90).mul(side * off)).add(line.mul(.5));
    }

    /** The place of one that fights from afar, further away when an enemy is too close to it. */
    static Vec clear(Vec place, Vec enemy) {
        Vec way = place.sub(enemy).flat();
        double off = way.length();
        return off >= ROOM ? place : place.add(way.unit().mul(Math.min(GIVES, ROOM - off)));
    }

    /**
     * Degrees round the enemy, counted from its player towards {@code side}, at which a companion that comes from
     * {@code from} strikes: straight ahead when that is far enough round, else as far as {@code least}.
     */
    static double angle(Vec owner, Vec enemy, Vec from, int side, double least) {
        Vec seen = owner.sub(enemy).flat(), came = from.sub(enemy).flat();
        if (seen.length() < .3 || came.length() < .3) return least;
        // On the right of its player is on the left of whoever looks back from the enemy.
        double round = -side * Facing.delta(yaw(seen), yaw(came));
        // From the other side, but further round than from the front: it comes from behind and stays there.
        if (round < -90) round += 360;
        return Math.max(round, least);
    }

    /** The unit vector from the enemy to where it strikes from, for {@link #angle}. */
    static Vec direction(Vec owner, Vec enemy, int side, double angle) {
        return owner.sub(enemy).flat().unit().turn(-side * angle);
    }

    /** How far beside the straight way from {@code from} to {@code to} it runs after {@code way} of it: in a bow outwards. */
    static Vec bow(Vec from, Vec to, int side, double way) {
        Vec line = to.sub(from).flat();
        double w = Math.clamp(way, 0, 1), length = line.length();
        if (length < 1e-6) return new Vec(0, 0, 0);
        return line.unit().turn(90).mul(side * Math.min(BOW, SHARE * length) * 4 * w * (1 - w));
    }

    private static float yaw(Vec way) {
        return Facing.yaw(way.x(), way.z());
    }

    private CompanionFlank() {}
}
