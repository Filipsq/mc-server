package pl.mchosting.server.api;

import java.util.List;
import java.util.UUID;

/**
 * Parkour courses that are part of another plugin's world, like the climb on the great tree of the hub. The other
 * plugin owns the blocks; the clock, checkpoints, rewards and records are those of every other course. A player who
 * steps on the start platform is running, without a menu or a teleport; one who falls before the first checkpoint, or
 * finishes, is simply back in the lobby where they are. Implemented by the minigames plugin. Main thread only.
 */
public interface ParkourCourses {

    /**
     * A platform of the course, up to 3 by 3 full blocks.
     *
     * @param y where a player stands: the top of the block in the middle
     * @param yaw where they look when they come back here
     * @param fallY a player lower than this fell off after reaching this platform
     */
    record Point(double x, double y, double z, float yaw, double fallY) {}

    /**
     * A course from start to finish.
     *
     * @param id short name of small letters, digits and _, part of the record stats, so it must never change
     * @param difficulty 1 (easiest) to 10 (hardest)
     * @param world name of the world it is in
     */
    record Course(
            String id, String name, int difficulty, String world, Point start, List<Point> checkpoints, Point finish) {
        public Course {
            checkpoints = List.copyOf(checkpoints);
        }
    }

    /** A time on the record board. */
    record Best(String playerName, long millis) {}

    /** Adds the course to the others until the server stops; the same id again replaces it. */
    void offer(Course course);

    /** The record board of a course, the best time first; empty when nobody finished it. */
    List<Best> best(String courseId);

    /** True while the player is on a run, on any course. */
    boolean isRunning(UUID playerId);
}
