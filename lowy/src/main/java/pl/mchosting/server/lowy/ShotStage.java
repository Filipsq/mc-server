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

    /** A model with its middle at {@code at}, looking along the +z of {@code turn}. */
    void model(String key, String model, int colour, Vector3dc at, Quaternionfc turn, Vector3dc size);

    /** The same, but it jumps to its new place instead of gliding there: for lightning. */
    void flicker(String key, String model, int colour, Vector3dc at, Quaternionfc turn, Vector3dc size);

    /** A flat picture that always looks at the hunter. */
    void sign(String key, String model, int colour, Vector3dc at, double size);

    /** A coloured puff that hangs in the air for a moment. */
    void dust(Vector3dc at, int colour, double size);

    /** A coloured spark that flies from one place to another in {@code ticks}. */
    void spark(Vector3dc from, Vector3dc to, int colour, int ticks);

    /** One of Minecraft's own particles, thrown with a speed in blocks a tick. */
    void puff(Puff puff, Vector3dc at, Vector3dc speed);

    /** A sound of the resource pack ({@code mchosting:lowy.bron.<key>}), heard by the hunter. */
    void sound(String key, double volume, double pitch);

    /** Minecraft's own particles that attacks use. */
    enum Puff {
        DRAGON_BREATH,
        ELECTRIC_SPARK,
        SMOKE,
        CLOUD
    }
}
