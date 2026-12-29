package pl.mchosting.server.uwagi;

import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Takes out of what players write everything nobody should keep: passwords typed into the chat by
 * mistake, e-mail and IP addresses, phone numbers. Runs before a message is saved anywhere.
 *
 * <p>A password alone, with no word about it, can't be told from any other word and stays. When in
 * doubt a message loses a piece rather than keeps a password.
 */
final class Cleaner {

    /** Longest message kept; the game's own limit for the chat. */
    static final int MAX_LENGTH = 256;

    /** Stands between the messages of a list, so no message may contain it. */
    static final char SEPARATOR = '¦';

    /** Stands where something was taken out. */
    static final String HIDDEN = "[ukryte]";

    /** AuthMe's commands that a password follows, and the Polish words for them. */
    private static final String LOGIN =
            "(?:login|log|l|register|reg|loguj|zaloguj|rejestruj|zarejestruj|unregister|unreg|changepassword|changepass|cp)";
    /** What follows them when somebody only talks about logging in: "login nie działa". */
    private static final String TALK =
            "(?:nie|mi|mnie|się|sie|jest|po|przez|jak|dalej|nadal|ciągle|ciagle|czasem|wywala"
                    + "|wyrzuca|działa|dziala|w|na|z|do|u|i|a|od|też|tez|czy)(?!\\p{L})";

    private static final String WORD_ENDS = "(?![\\p{L}\\p{N}])";
    private static final String SLASH = "/[/\\s]*(?:authme:)?";

    /** The whole message is a login without its slash: "login abc", "reg abc abc". */
    private static final Pattern LOGIN_WORDS =
            pattern("[^\\p{L}\\p{N}]*" + LOGIN + "\\s+(?!" + TALK + ")\\S+(?:\\s+\\S+)?\\s*");
    /** ".../login abc" from the very start: nothing worth keeping. */
    private static final Pattern STARTS_WITH_LOGIN =
            pattern("[^\\p{L}\\p{N}]*" + SLASH + "(?:" + LOGIN + "|email)\\s+(?!" + TALK + ").*");
    /** The command only talked about: it loses its slash and nothing else. /premium has no password. */
    private static final Pattern TALKED_ABOUT =
            pattern(SLASH + "(premium" + WORD_ENDS + "|(?:" + LOGIN + "|email)(?=\\s*$|[,.!?)]|\\s+" + TALK + "))");
    /** Whatever else follows a login command goes, to the end. */
    private static final Pattern LOGIN_COMMAND = pattern(SLASH + "(" + LOGIN + "|email)" + WORD_ENDS + ".*");
    /**
     * The panel reads "/login" in a log line as "a password follows" and cuts the line there, with other
     * players' messages. So no such command keeps its slash, not even one made by cutting a long word.
     */
    private static final Pattern ANY_SLASH =
            pattern("/(?=[/\\s]*(?:authme:)?(?:" + LOGIN + "|email|premium)" + WORD_ENDS + ")");

    /** "hasło: abc", "haslo do konta to abc", "hasło mam takie abc". */
    private static final Pattern NAMED_PASSWORD =
            pattern("(has[lł]\\p{L}*(?:\\s+\\p{L}+){0,3}?\\s*(?:[:=-]|\\bto\\b|\\bmam\\b))\\s*(?!(?:nie|za)\\b)\\S.*");
    /** "moje hasło abc". */
    private static final Pattern OWN_PASSWORD =
            pattern("(\\b(?:moje|mam|nowe|stare|jego|jej)\\s+has[lł]o\\s+)(?!" + TALK + ")\\S+");
    /** The same words in English; one word only, because "battle pass" is something else. */
    private static final Pattern PASS = pattern(
            "(\\b(?:password|pass|pin)\\s*(?:[:=-]|\\bto\\b|\\bmam\\b)[\\s:=-]*)(?!(?:nie|za)\\b)[^\\s:=-]\\S*");

    /** With one of these in a message, everything in it that looks like a password goes. */
    private static final Pattern ABOUT_PASSWORDS = pattern("\\b(?:has[lł]\\p{L}{1,3}|password|login|register|reg|loguj"
            + "|zaloguj|rejestruj|zarejestruj|unregister|unreg|changepassword|changepass)\\b");
    /** Letters together with digits, or four digits and more. */
    private static final Pattern LIKE_A_PASSWORD =
            pattern("(?<!\\S)(?=\\S*\\d)(?=\\S*\\p{L})\\S{4,}|(?<!\\S)\\d{4,}(?!\\S)");

    private static final Pattern EMAIL = pattern("[\\w.%+-]+ ?@ ?[\\w-]+(?:\\.[\\w-]+)+");
    private static final Pattern IP = pattern("(?<![\\d.])\\d{1,3}(?:\\.\\d{1,3}){3}(?![\\d.]*\\d)");
    /** Nine digits as people write them. Round ones ("250 000 000") are prices, not phone numbers. */
    private static final Pattern PHONE = pattern("(?<![\\d.])(?:(?:\\+|00)?48[ -]?)?"
            + "(?:\\d{3}[ .-]?\\d{3}[ .-]?(?!000)\\d{3}|\\d{3}[ -]\\d{2}[ -]\\d{2}[ -]\\d{2}|\\d{2}[ -]\\d{3}[ -]\\d{2}[ -]\\d{2})"
            + "(?!\\d|[ .-]?\\d{3}(?!\\d))");

    private Cleaner() {}

    /** The message as it may be kept, or empty if nothing is left of it. */
    static Optional<String> clean(String raw) {
        String text = oneLine(raw);
        if (LOGIN_WORDS.matcher(text).matches()
                || STARTS_WITH_LOGIN.matcher(text).matches()) {
            return Optional.empty();
        }
        text = TALKED_ABOUT.matcher(text).replaceAll("$1");
        text = LOGIN_COMMAND.matcher(text).replaceAll("$1 " + HIDDEN);
        text = NAMED_PASSWORD.matcher(text).replaceAll("$1 " + HIDDEN);
        text = OWN_PASSWORD.matcher(text).replaceAll("$1" + HIDDEN);
        text = PASS.matcher(text).replaceAll("$1" + HIDDEN);
        if (ABOUT_PASSWORDS.matcher(text).find()) {
            text = LIKE_A_PASSWORD.matcher(text).replaceAll(HIDDEN);
        }
        text = EMAIL.matcher(text).replaceAll(HIDDEN);
        text = IP.matcher(text).replaceAll(HIDDEN);
        text = PHONE.matcher(text).replaceAll(HIDDEN);
        if (text.length() > MAX_LENGTH) {
            text = text.substring(
                    0, Character.isHighSurrogate(text.charAt(MAX_LENGTH - 1)) ? MAX_LENGTH - 1 : MAX_LENGTH);
        }
        text = oneLine(ANY_SLASH.matcher(text).replaceAll(""));
        return text.replace(HIDDEN, "").isBlank() ? Optional.empty() : Optional.of(text);
    }

    /**
     * One line without control characters, colour codes and the list's separator. Straight quotes and a
     * colon at the end go too: after "token:" the panel would take them, and what stands behind them in
     * the list, for a secret.
     */
    static String oneLine(String text) {
        return text.replaceAll("§.", "")
                .replaceAll("[\\p{Cntrl}\\p{Cf}\\p{Co}\\p{Zl}\\p{Zp}]+", " ")
                .replace(SEPARATOR, '|')
                .replace('"', '”')
                .replace('\'', '’')
                .replaceAll("\\s+", " ")
                .replaceAll("[\\s:=]+$", "")
                .strip();
    }

    private static Pattern pattern(String regex) {
        // The last flag makes \b and \w know Polish letters.
        return Pattern.compile(
                regex,
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.DOTALL | Pattern.UNICODE_CHARACTER_CLASS);
    }
}
