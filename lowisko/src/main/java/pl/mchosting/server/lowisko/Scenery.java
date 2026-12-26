package pl.mchosting.server.lowisko;

import org.bukkit.World;

/**
 * What players see and hear of one event. {@link Occasions} makes it when the first of them comes near and takes it away
 * when nobody is there any more or the event is over, so it has to be able to begin at any age.
 */
interface Scenery {

    /**
     * Every tick while somebody is near.
     *
     * @param age ticks since the event began, below 0 while it is only announced
     */
    void tick(int age);

    /** Takes everything out of the world again. */
    void remove();

    static Scenery of(LowiskoPlugin game, World world, Almanac.Entry entry) {
        return new Scenery() {
            @Override
            public void tick(int age) {}

            @Override
            public void remove() {}
        };
    }
}
