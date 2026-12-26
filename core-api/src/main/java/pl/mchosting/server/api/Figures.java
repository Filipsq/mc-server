package pl.mchosting.server.api;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * People and creatures of our own instead of villagers: sculpted figures of the resource pack that work at something and
 * look at whoever comes near. Only looks: what a click on them does is the game's business, which puts its own click box
 * around them. The figures are made in resourcepack/npc. Implemented by the core plugin. Main thread only.
 */
public interface Figures {

    /**
     * Where a figure stands: the middle of its feet, and where it faces, both as the game counts them.
     */
    record Place(UUID world, double x, double y, double z, float yaw) {}

    /**
     * How a figure is drawn.
     *
     * @param scale how many sixteenths of a block one of its pixels takes; most figures are 32 to 40 pixels high
     * @param outline the colour of a glowing outline, 0xRRGGBB, or {@link #NO_OUTLINE}
     * @param light how bright it is, 0 to 15, whatever the light around it
     * @param without parts that are left out, for example "lada", what lies on the counter of a stall
     * @param shadow whether there is a round shadow under it
     */
    record Style(float scale, int outline, int light, Set<String> without, boolean shadow) {
        public static final int NO_OUTLINE = -1;

        public Style {
            without = Set.copyOf(without);
        }

        /** As bright as in daylight, without an outline, with everything that belongs to it. */
        public static Style of(float scale) {
            return new Style(scale, NO_OUTLINE, 15, Set.of(), true);
        }

        public Style outlined(int colour) {
            return new Style(scale, colour, light, without, shadow);
        }

        public Style lit(int level) {
            return new Style(scale, outline, level, without, shadow);
        }

        public Style leaving(String... parts) {
            return new Style(scale, outline, light, Set.of(parts), shadow);
        }

        public Style shadowless() {
            return new Style(scale, outline, light, without, false);
        }
    }

    /** A figure that stands somewhere. */
    interface Figure {
        /**
         * How high it reaches over its feet, in blocks, whatever it does: a ball it throws and a hat it raises count too. What
         * floats over it, like its name, starts above that.
         */
        float top();

        /** Takes it away for good. */
        void remove();
    }

    /**
     * A figure in a scene: it waits in its first pose until it is told to play, plays its whole movement once and stays as it
     * is at the end.
     */
    interface Actor extends Figure {
        /** Starts its movement. */
        void play();

        /**
         * Makes it larger or smaller, evenly and around its feet, while it goes on moving.
         *
         * @param times as large as its style says; more than 0
         * @param ticks how long it takes; 0: at once
         */
        void grow(float times, int ticks);
    }

    /**
     * Puts a figure somewhere. It appears when a player comes near and its place is loaded, and moves only then.
     *
     * @param name its name in the resource pack, for example "legendy/kowal"
     * @return empty when there is no such figure or players of this server have no resource pack: then something
     *     from the game itself, a villager, should stand there
     */
    Optional<Figure> place(String name, Place place, Style style);

    /**
     * Puts a figure into a scene that only some players see, from wherever they look at it: for a cutscene. It neither looks at
     * anybody nor starts again.
     *
     * @param name one that is made to play once, for example "legendy/wedrowiec"
     * @param audience who sees it, asked in every tick
     * @return empty as for {@link #place}
     */
    Optional<Actor> act(String name, Place place, Style style, Supplier<Set<UUID>> audience);
}
