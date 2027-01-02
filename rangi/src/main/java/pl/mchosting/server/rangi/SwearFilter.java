package pl.mchosting.server.rangi;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Stars over the letters of Polish swear words, also when they are written with digits, dots, spaces
 * between letters or a letter repeated. Words that only look similar ("podsłuchuj") stay as they are.
 */
final class SwearFilter {

    /** Between the letters of a word written as "k.u.r.w.a". No space: it would join two plain words. */
    private static final String GAP = "[.,_*+|'-]{0,2}";

    private static final String WORD = "[\\p{L}\\p{N}@$!]";

    /** Words with these anywhere inside. */
    private static final List<String> INSIDE =
            List.of("kurw", "pierdol", "pierdal", "pizd", "kutas", "skurwy", "jeba", "jebi", "jebn", "zjeb");

    /** Words that start with one of these, maybe after one of {@link #PREFIX}. */
    private static final List<String> START = List.of("chuj", "huj", "jeb", "cwel", "fuck", "nigger", "nigga", "dziwk");

    private static final String PREFIX = "(?:po|na|do|za|w|o|roz|wy|u|prze|od|s)?";

    /** Only the whole word. */
    private static final List<String> WHOLE =
            List.of("cipa", "cipo", "cipy", "cipe", "cipka", "cipki", "cipke", "pedal", "pedaly", "pedale", "pedalem");

    private static final Pattern SWEAR = pattern();

    /** Four or more single letters with spaces between them, as in "k u r w a". */
    private static final Pattern SPACED =
            Pattern.compile("(?<!" + WORD + ")" + WORD + "(?: {1,2}" + WORD + "){3,}(?!" + WORD + ")");

    private SwearFilter() {}

    /** The message with swear words starred, or the same one when there are none. */
    static String clean(String message) {
        StringBuilder result = new StringBuilder(message);
        Matcher swear = SWEAR.matcher(message);
        while (swear.find()) {
            cover(result, swear.start(), swear.end());
        }
        Matcher spaced = SPACED.matcher(message);
        while (spaced.find()) {
            String joined = spaced.group().replace(" ", "");
            if (SWEAR.matcher(joined).find()) {
                cover(result, spaced.start(), spaced.end());
            }
        }
        return result.toString();
    }

    /** The first letter stays, so it is clear why there are stars. */
    private static void cover(StringBuilder text, int start, int end) {
        for (int i = start + 1; i < end; i++) {
            if (text.charAt(i) != ' ') {
                text.setCharAt(i, '*');
            }
        }
    }

    private static Pattern pattern() {
        List<String> kinds = new ArrayList<>();
        kinds.add(WORD + "*(?:" + any(INSIDE) + ")" + WORD + "*");
        kinds.add("(?<!" + WORD + ")" + PREFIX + "(?:" + any(START) + ")" + WORD + "*");
        kinds.add("(?<!" + WORD + ")(?:" + any(WHOLE) + ")(?!" + WORD + ")");
        return Pattern.compile(String.join("|", kinds), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    }

    private static String any(List<String> words) {
        return String.join("|", words.stream().map(SwearFilter::spelled).toList());
    }

    /** Every letter of the word in all its spellings, each once or more. */
    private static String spelled(String word) {
        StringBuilder result = new StringBuilder();
        for (char letter : word.toCharArray()) {
            if (!result.isEmpty()) {
                result.append(GAP);
            }
            result.append(
                    switch (letter) {
                        case 'a' -> "[aą@4]+";
                        case 'c' -> "[cć]+";
                        case 'e' -> "[eę3]+";
                        case 'i' -> "[i1!]+";
                        case 'l' -> "[lł]+";
                        case 'o' -> "[oó0]+";
                        case 's' -> "[sś$5]+";
                        case 'u' -> "[uóv]+";
                        case 'z' -> "[zżź]+";
                        default -> letter + "+";
                    });
        }
        return result.toString();
    }
}
