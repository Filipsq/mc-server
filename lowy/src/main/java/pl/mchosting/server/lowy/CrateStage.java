package pl.mchosting.server.lowy;

import java.util.List;
import org.joml.Vector3fc;

/**
 * Where the board over a crate and the show of opening one are drawn. Everything that is to be seen is drawn anew every
 * time: what was not drawn is gone, and what is drawn again under the same key glides from its old place to the new one.
 * Places are those of {@link CratePose}, colours are {@code 0xRRGGBB}.
 */
interface CrateStage {

    /** No dye: a model in its own colours. */
    int PLAIN = 0xFFFFFF;

    /** Small things that fly around by themselves. */
    enum Bits {
        /** White sparks of a firework. */
        SPARKS,
        /** Orange stars that hang in the air for a moment. */
        STARS,
        /** Splinters of a blow. */
        SPLINTERS
    }

    /** A model of the resource pack, without the {@code mchosting:}. */
    void model(String key, String model, int colour, CratePose pose);

    /**
     * Words in letters of the resource pack.
     *
     * @param lines every line with its own font (without the {@code mchosting:}) and colour
     * @param alpha how much one sees of them, from 0 to 1
     */
    void words(String key, List<Line> lines, float alpha, CratePose pose);

    record Line(String font, String text, int colour) {}

    void bits(Bits bits, Vector3fc at, int count, Vector3fc spread, float speed);

    /** A sound of the resource pack, {@code mchosting:lowy.skrzynia.<key>}. */
    void sound(String key, float volume, float pitch);
}
