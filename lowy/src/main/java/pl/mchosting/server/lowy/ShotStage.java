package pl.mchosting.server.lowy;

import org.joml.Quaternionfc;
import org.joml.Vector3dc;

/**
 * Where an attack is drawn. An attack draws all it wants to be seen anew every tick: a model that was not drawn
 * in a tick is gone, and one drawn again under the same key glides from its old place to the new one.
 *
 * <p>Sizes are in blocks, colours are {@code 0xRRGGBB}, model names are those of the resource pack without the
 * {@code mchosting:}.
 */
interface ShotStage {

    /** Whose eyes a part of an attack is for. */
    enum Eyes {
        /** The hunter whose shot it is. */
        HUNTER,
        /** The other hunters near by. */
        OTHERS
    }

    /** The same stage, but only {@code eyes} see and hear what is drawn on it. */
    default ShotStage only(Eyes eyes) {
        return this;
    }

    /** The same stage for somebody else who draws on it: their models may have the same names as those drawn here. */
    default ShotStage apart(String painter) {
        return this;
    }

    /** A model with its middle at {@code at}, looking along the +z of {@code turn}. */
    void model(String key, String model, int colour, Vector3dc at, Quaternionfc turn, Vector3dc size);

    /** One of the models made for the attacks, as big as it was drawn times {@code size}. */
    default void part(String key, String model, Vector3dc at, Quaternionfc turn, double size) {
        model(key, ShotFx.OWN + model, ShotFx.WHITE, at, turn, ShotKit.cube(size));
    }

    /** The same, but it jumps to its new place instead of gliding there: for lightning. */
    void flicker(String key, String model, int colour, Vector3dc at, Quaternionfc turn, Vector3dc size);

    /** A flat picture that always looks at who sees it. */
    void sign(String key, String model, int colour, Vector3dc at, double size);

    /** A coloured puff that hangs in the air for a moment. */
    void dust(Vector3dc at, int colour, double size);

    /** A coloured spark that flies from one place to another in {@code ticks}. */
    void spark(Vector3dc from, Vector3dc to, int colour, int ticks);

    /** One of Minecraft's own particles, thrown with a speed in blocks a tick. */
    void puff(Puff puff, Vector3dc at, Vector3dc speed);

    /** Crumbs of a block that fly out of a place and fall, up to {@code wide} blocks around it. */
    void crumbs(Crumb crumb, Vector3dc at, int count, double wide);

    /** A sound of the resource pack ({@code mchosting:lowy.bron.<key>}). */
    void sound(String key, double volume, double pitch);

    /** Minecraft's own particles that attacks use. */
    enum Puff {
        DRAGON_BREATH,
        ELECTRIC_SPARK,
        SMOKE,
        CLOUD,
        FLAME,
        SOUL_FLAME,
        SOUL,
        LAVA,
        SNOWFLAKE,
        CRIT,
        PORTAL,
        SPLASH,
        ASH,
        PETAL,
        LEAF,
        STAR
    }

    /** What the crumbs are made of. */
    enum Crumb {
        EARTH,
        WOOD,
        STRAW,
        ICE,
        SNOW,
        IRON,
        GOLD,
        STONE,
        COAL
    }
}
