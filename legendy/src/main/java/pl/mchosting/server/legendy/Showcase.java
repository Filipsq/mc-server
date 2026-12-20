package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Entities of one lobby instance: hosts, signs, floating models and eggs. Each piece exists only while a player of the
 * instance is near it, so far chunks may unload freely and nothing is drawn for nobody. Floating pieces share one
 * cheap animation: once per second their display transformation gets the next {@link Hover} sample and the client
 * interpolates the second in between.
 *
 * <p>All entities are non-persistent and carry {@link #TAG}, so a leftover from a crash is recognised and removed.
 */
final class Showcase {
    static final String TAG = "legendy_lobby";
    /** Pieces appear when a player comes this close. */
    static final double VIEW = 76;
    /** Floating pieces only move while a player is this close (far ones keep their last pose). */
    static final double ANIMATE = 32;
    /** At most this many pieces appear per sample, so a fresh lobby does not spawn ~250 entities in one tick. */
    static final int SPAWNS_PER_SAMPLE = 48;
    /** Ticks between two animation samples (the main loop runs every 5 ticks, a frame). */
    private static final int FRAMES_PER_SAMPLE = 4;

    static final class Piece {
        final Location at;
        final Function<Location, ? extends Entity> spawner;
        final Hover hover;
        final float scale;
        /** Station of a host, egg id of an egg, otherwise -1. */
        final int key;

        final boolean egg;
        /** Items shown one per animation sample in turn (a book leafing through itself), or null. */
        List<ItemStack> pages;

        Entity entity;
        float turn;

        Piece(
                Location at,
                Function<Location, ? extends Entity> spawner,
                Hover hover,
                float scale,
                int key,
                boolean egg) {
            this.at = at;
            this.spawner = spawner;
            this.hover = hover;
            this.scale = scale;
            this.key = key;
            this.egg = egg;
        }
    }

    private final List<Piece> pieces = new ArrayList<>();

    Piece add(Location at, Function<Location, ? extends Entity> spawner) {
        return add(at, spawner, null, 1, -1, false);
    }

    Piece add(
            Location at, Function<Location, ? extends Entity> spawner, Hover hover, float scale, int key, boolean egg) {
        Piece piece = new Piece(at, spawner, hover, scale, key, egg);
        pieces.add(piece);
        return piece;
    }

    /** The host station of a clicked entity, or -1. */
    int station(Entity entity) {
        for (Piece piece : pieces)
            if (piece.entity != null
                    && !piece.egg
                    && piece.key >= 0
                    && piece.entity.getUniqueId().equals(entity.getUniqueId())) return piece.key;
        return -1;
    }

    /**
     * Spawns pieces near the viewers, removes the far ones and moves the floating ones. {@code hiddenEgg} is an egg
     * that is not shown (it is hatching in front of a player), or -1.
     */
    void tick(Collection<Location> viewers, int frame, int hiddenEgg) {
        if (frame % FRAMES_PER_SAMPLE != 0) return;
        int second = frame / FRAMES_PER_SAMPLE;
        int spawns = 0;
        for (Piece piece : pieces) {
            boolean wanted = !(piece.egg && piece.key == hiddenEgg) && near(piece.at, viewers);
            if (piece.entity != null && (!wanted || !piece.entity.isValid())) {
                piece.entity.remove();
                piece.entity = null;
            }
            if (!wanted) continue;
            if (piece.entity == null) {
                if (!piece.at.isChunkLoaded() || spawns >= SPAWNS_PER_SAMPLE) continue;
                spawns++;
                piece.entity = piece.spawner.apply(piece.at.clone());
                piece.entity.setPersistent(false);
                piece.entity.addScoreboardTag(TAG);
                if (piece.hover != null && piece.entity instanceof Display display) {
                    piece.turn = piece.hover.turn(second);
                    display.setTransformation(transform(piece, second));
                }
            } else if (piece.hover != null
                    && piece.entity instanceof Display display
                    && near(piece.at, viewers, ANIMATE)) {
                piece.turn = piece.hover.turnAfter(piece.turn, second + 1);
                display.setInterpolationDelay(0);
                display.setInterpolationDuration(FRAMES_PER_SAMPLE * 5);
                display.setTransformation(transform(piece, second + 1));
            }
            if (piece.pages != null && piece.entity instanceof ItemDisplay shown) {
                ItemStack page = piece.pages.get(Math.floorMod(second, piece.pages.size()));
                if (!page.equals(shown.getItemStack())) shown.setItemStack(page);
            }
        }
    }

    private static Transformation transform(Piece piece, int second) {
        return new Transformation(
                new Vector3f(0, piece.hover.lift(second), 0),
                new Quaternionf().rotateY(piece.turn),
                new Vector3f(piece.scale),
                new Quaternionf());
    }

    private static boolean near(Location at, Collection<Location> viewers) {
        return near(at, viewers, VIEW);
    }

    private static boolean near(Location at, Collection<Location> viewers, double distance) {
        for (Location viewer : viewers)
            if (viewer.getWorld() == at.getWorld() && viewer.distanceSquared(at) < distance * distance) return true;
        return false;
    }

    /** Removes the shown entity of an egg at once (the next tick keeps it away while it stays hidden). */
    void remove(int egg) {
        for (Piece piece : pieces)
            if (piece.egg && piece.key == egg && piece.entity != null) {
                piece.entity.remove();
                piece.entity = null;
            }
    }

    void clear() {
        for (Piece piece : pieces) if (piece.entity != null) piece.entity.remove();
        pieces.clear();
    }

    boolean isEmpty() {
        return pieces.isEmpty();
    }
}
