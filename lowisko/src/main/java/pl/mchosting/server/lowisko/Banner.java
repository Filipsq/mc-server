package pl.mchosting.server.lowisko;

import com.google.gson.JsonObject;
import java.util.List;
import java.util.random.RandomGenerator;

/** The flag of a {@link Crew}: a cloth, a band on both edges of it and a sign in the middle. */
record Banner(Dye cloth, Dye band, Emblem emblem) {

    /** A new crew has one like this, only its colours differ. */
    static Banner first(RandomGenerator random) {
        return any(Emblem.FIRST, random);
    }

    /** @param signs how many of the signs are open */
    static Banner any(int signs, RandomGenerator random) {
        Dye cloth = Dye.values()[random.nextInt(Dye.values().length)];
        Dye band = Dye.values()[(cloth.ordinal() + 1 + random.nextInt(Dye.values().length - 1)) % Dye.values().length];
        return new Banner(cloth, band, Emblem.values()[random.nextInt(signs)]);
    }

    /** Whether the band can be told from the cloth. */
    boolean clear() {
        return cloth != band;
    }

    /** What the model is coloured with: the cloth, the band and the sign. */
    List<Integer> colours() {
        return List.of(cloth.colour, band.colour, cloth.ink());
    }

    JsonObject write() {
        JsonObject out = new JsonObject();
        out.addProperty("cloth", cloth.id());
        out.addProperty("band", band.id());
        out.addProperty("emblem", emblem.id());
        return out;
    }

    /** Never throws; what cannot be read is counted in {@code in} and taken from the simplest flag. */
    static Banner read(Journal.Parts in) {
        return new Banner(
                in.one("cloth", Dye.class).orElse(Dye.NIEBIESKI),
                in.one("band", Dye.class).orElse(Dye.ZOLTY),
                in.one("emblem", Emblem.class).orElse(Emblem.RYBA));
    }
}
