package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.List;

/** Shadow servants summoned by the shadow boss. Coordinates are relative to the arena centre. */
final class Shades {
    static final int LIFE = 36, BITE = 8, LIMIT = 4;
    static final double SPEED = .55, TOUCH = 1.1, RING = 9;

    record Shade(int id, double x, double z, int born) {}

    private final List<Shade> alive = new ArrayList<>();
    private int next;

    /** How many servants appear together with the given attack of the fight. */
    static int wave(int sequence, boolean enraged, int alive) {
        if (sequence % 3 != 2) return 0;
        return Math.clamp(LIMIT - alive, 0, enraged ? 3 : 2);
    }

    List<Shade> alive() {
        return List.copyOf(alive);
    }

    void clear() {
        alive.clear();
    }

    void summon(int count, int now) {
        for (int i = 0; i < count; i++) {
            double angle = next * 2.4;
            alive.add(new Shade(next++, RING * Math.cos(angle), RING * Math.sin(angle), now));
        }
    }

    /**
     * Moves every servant towards the nearest player. A {@code null} entry is a player that cannot be chased.
     *
     * @return indexes of the players that were caught; a servant vanishes when it catches someone
     */
    List<Integer> step(List<double[]> players, int now) {
        List<Integer> bitten = new ArrayList<>();
        for (int i = alive.size() - 1; i >= 0; i--) {
            Shade shade = alive.get(i);
            if (now - shade.born() >= LIFE) {
                alive.remove(i);
                continue;
            }
            int prey = -1;
            double best = Double.MAX_VALUE;
            for (int p = 0; p < players.size(); p++) {
                if (players.get(p) == null) continue;
                double distance = Math.hypot(players.get(p)[0] - shade.x(), players.get(p)[1] - shade.z());
                if (distance < best) {
                    best = distance;
                    prey = p;
                }
            }
            if (prey < 0) continue;
            if (best <= TOUCH) {
                bitten.add(prey);
                alive.remove(i);
                continue;
            }
            double pace = Math.min(SPEED, best - TOUCH * .5) / best;
            alive.set(
                    i,
                    new Shade(
                            shade.id(),
                            shade.x() + (players.get(prey)[0] - shade.x()) * pace,
                            shade.z() + (players.get(prey)[1] - shade.z()) * pace,
                            shade.born()));
        }
        return bitten;
    }

    /** Destroys the nearest servant the player is aiming at. The direction does not have to be normalised. */
    Shade strike(double x, double z, double dirX, double dirZ, double reach) {
        double length = Math.hypot(dirX, dirZ);
        Shade found = null;
        double best = reach;
        for (Shade shade : alive) {
            double dx = shade.x() - x, dz = shade.z() - z;
            double distance = Math.hypot(dx, dz);
            boolean aimed = distance < 1.5 || length > 0 && (dx * dirX + dz * dirZ) / (distance * length) >= .8;
            if (aimed && distance <= best) {
                best = distance;
                found = shade;
            }
        }
        if (found != null) alive.remove(found);
        return found;
    }
}
