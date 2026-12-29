package pl.mchosting.server.kosmetyki;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * A 3D part of something a player wears, the way {@code resourcepack/gear3d_pack.py} writes them down in {@code
 * czesci3d.txt}. Places are pixels of the player's skin: x to the right hand, y up, z to the back.
 *
 * @param model its item model, without the namespace of the pack
 * @param hold what it hangs on
 * @param middle where the middle of the model belongs: from the joint, or from the zero of the hold without one
 * @param size of its display
 * @param joint the place it turns around, from the zero of the hold
 * @param own whether the wearer sees a copy of their own, without the sides that look at their eyes
 */
record GearPart(String model, Hold hold, Vector3fc middle, float size, Vector3fc joint, boolean own) {

    /** What a part hangs on, and where its zero is. */
    enum Hold {
        /** The trunk; zero is on the ground between the feet. */
        BODY,
        /** What hangs from the belt over the legs; its zero is that of the trunk. */
        SKIRT,
        /** An arm; zero is the shoulder joint. */
        ARM_P,
        ARM_L,
        /** A pauldron of an armour, which goes with the arm; zero is the shoulder joint too. */
        SHOULDER_P,
        SHOULDER_L,
        /** A leg; zero is on the ground under it. */
        LEG_P,
        LEG_L,
        /** The shoulders behind the neck: the boards of a cape, and a high collar on them. */
        CAPE,
        COLLAR,
        /** A backpack; its zero is that of the trunk. What moves on it: an animal's head, a tail or a scarf, small wings. */
        PACK,
        FRIEND,
        WAG,
        FLUTTER_P,
        FLUTTER_L,
        /** The trunk of a pet; zero is on the ground between its feet, or in its middle if it flies. Its other parts: */
        PET,
        HEAD,
        TAIL,
        TAIL_P,
        TAIL_L,
        /** The tail of a whale, which goes up and down. */
        FLUKE,
        FRONT_P,
        FRONT_L,
        BACK_P,
        BACK_L,
        WING_P,
        WING_L,
        /** What circles a pet. */
        ORBIT,
        /** What hangs down from it. */
        SWING;

        boolean arm() {
            return this == ARM_P || this == ARM_L;
        }

        boolean shoulder() {
            return this == SHOULDER_P || this == SHOULDER_L;
        }

        boolean leg() {
            return this == LEG_P || this == LEG_L;
        }

        boolean cape() {
            return this == CAPE || this == COLLAR;
        }

        /** Armour on the trunk and the shoulders. */
        boolean armour() {
            return this == BODY || this == SKIRT || shoulder();
        }

        /** A part of a backpack. */
        boolean pack() {
            return this == PACK || this == FRIEND || this == WAG || this == FLUTTER_P || this == FLUTTER_L;
        }

        /** 1 at the right side, -1 at the left one. */
        int side() {
            return name().endsWith("_L") ? -1 : 1;
        }
    }

    private static final Map<Cosmetic, List<GearPart>> ALL = load();

    /** The 3D parts of a cosmetic, none for one that is worn another way. */
    static List<GearPart> of(Cosmetic cosmetic) {
        return cosmetic == null ? List.of() : ALL.getOrDefault(cosmetic, List.of());
    }

    private static Map<Cosmetic, List<GearPart>> load() {
        try (var in = new BufferedReader(new InputStreamReader(
                Objects.requireNonNull(GearPart.class.getResourceAsStream("/czesci3d.txt")), StandardCharsets.UTF_8))) {
            return parse(in.lines().toList());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Lines of "cosmetic model hold x y z size [joint x y z] [own]"; the ones with # are comments. */
    static Map<Cosmetic, List<GearPart>> parse(List<String> lines) {
        Map<Cosmetic, List<GearPart>> parts = new EnumMap<>(Cosmetic.class);
        for (String line : lines) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] words = line.trim().split("\\s+");
            boolean own = words[words.length - 1].equals("own");
            int numbers = words.length - (own ? 1 : 0);
            if (numbers != 7 && numbers != 10) {
                throw new IllegalArgumentException("not a part: " + line);
            }
            parts.computeIfAbsent(Cosmetic.valueOf(words[0].toUpperCase(Locale.ROOT)), name -> new ArrayList<>())
                    .add(new GearPart(
                            "kosmetyki/" + words[1],
                            Hold.valueOf(words[2].toUpperCase(Locale.ROOT)),
                            vector(words, 3),
                            Float.parseFloat(words[6]),
                            numbers == 10 ? vector(words, 7) : new Vector3f(),
                            own));
        }
        parts.replaceAll((cosmetic, list) -> List.copyOf(list));
        return parts;
    }

    private static Vector3fc vector(String[] words, int first) {
        return new Vector3f(
                Float.parseFloat(words[first]), Float.parseFloat(words[first + 1]), Float.parseFloat(words[first + 2]));
    }
}
