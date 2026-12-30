package pl.mchosting.server.lowisko;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** How much room words in MiniMessage take in the chat. A third line would lie on the bar of a fight and on the words above the hotbar. */
final class ChatLines {

    /** Pixels of one line, with the usual settings of the game. */
    private static final int WIDTH = 320;

    private static final Pattern PART = Pattern.compile("<([^>]+)>|(.)");

    private ChatLines() {}

    static int of(String words) {
        int lines = 1;
        int wide = 0;
        int word = 0;
        boolean bold = false;
        Matcher part = PART.matcher(words);
        while (part.find()) {
            String tag = part.group(1);
            if (tag != null) {
                bold = tag.equals("b") || bold && !tag.equals("/b");
                continue;
            }
            String letter = part.group(2);
            int more = letter.equals("★") ? 10 : Texts.width(letter, bold);
            word += more;
            if (letter.equals(" ")) {
                wide += word;
                word = 0;
            } else if (wide + word > WIDTH) {
                lines++;
                wide = 0;
            }
        }
        return lines;
    }
}
