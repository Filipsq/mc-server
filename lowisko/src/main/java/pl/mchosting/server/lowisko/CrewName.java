package pl.mchosting.server.lowisko;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * What a {@link Crew} may be called. The name is typed by a player: it goes into every text as it is and never as our own
 * words.
 */
final class CrewName {

    static final int LEAST = 3;
    static final int MOST = 16;

    /**
     * Parts of words nobody should have to read, without accents and in small letters. It cannot catch everything, and it must
     * not catch "Moby Dick", "Gwałtowne Fale" or "Sekstans": CrewNameTest knows more of those.
     */
    private static final List<String> RUDE = List.of(
            "kurw", "kurew", "huj", "pierd", "jeb", "pizd", "cipa", "cipk", "kutas", "fiut", "dupa", "dupe", "dupk",
            "dupsk", "cwel", "pedal", "ciota", "gown", "sral", "dziwk", "nigg", "fuck", "shit", "bitch", "cunt",
            "penis", "wagin", "vagin", "porno", "seksu", "sexy", "hitler", "nazist");

    private CrewName() {}

    /** Why a name cannot be used, in words for whoever has typed it; empty if it can. Whether another crew has it is not asked here. */
    static Optional<String> wrong(String name) {
        int length = name.codePointCount(0, name.length());
        if (length < LEAST || length > MOST) {
            return Optional.of("Nazwa ma mieć od " + LEAST + " do " + MOST + " znaków.");
        }
        if (!name.codePoints().allMatch(code -> code == ' ' || Character.isDigit(code) || polish(code))) {
            return Optional.of("W nazwie mogą być tylko litery, cyfry i spacje.");
        }
        if (name.startsWith(" ") || name.endsWith(" ") || name.contains("  ")) {
            return Optional.of("Między słowami wystarczy jedna spacja.");
        }
        if (name.codePoints().noneMatch(Character::isLetter)) {
            return Optional.of("W nazwie musi być choć jedna litera.");
        }
        String plain = letters(name);
        return RUDE.stream().anyMatch(plain::contains)
                ? Optional.of("Ta nazwa nie przejdzie. Wymyśl inną.")
                : Optional.empty();
    }

    private static boolean polish(int code) {
        return code >= 'a' && code <= 'z' || code >= 'A' && code <= 'Z' || "ąćęłńóśźżĄĆĘŁŃÓŚŹŻ".indexOf(code) >= 0;
    }

    /** What somebody has typed, without spaces around it and with single ones inside. */
    static String neat(String typed) {
        return typed.strip().replaceAll("\\s+", " ");
    }

    /** Two names with the same key are the same name: neither accents nor spaces nor capitals make a difference. */
    static String key(String name) {
        return Normalizer.normalize(name.replace('ł', 'l').replace('Ł', 'L'), Normalizer.Form.NFD)
                .replaceAll("[\\p{M} ]", "")
                .toLowerCase(Locale.ROOT);
    }

    /** The key with digits read as the letters they look like. */
    private static String letters(String name) {
        return key(name)
                .replace('0', 'o')
                .replace('1', 'i')
                .replace('3', 'e')
                .replace('4', 'a')
                .replace('5', 's');
    }
}
