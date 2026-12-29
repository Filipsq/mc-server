package pl.mchosting.server.uwagi;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Guesses whether a chat message is about the server ("nie działa", "dodajcie", "za drogie") or just
 * talk. Only used when a day has more messages than fit on the list; then these go first.
 */
final class Remarks {

    private static final Pattern ABOUT_THE_SERVER = Pattern.compile(
            "\\b(?:bug|bag\\b|blad|bled|glitch|lag|crash|scina|zacina|wywal|zepsu|psuje|popsu|napraw|popraw|usun|zmienc|zmieni"
                    + "|dodaj|dodac|dodal|zrobcie|zrobic|mogl[aio]|moglby|mozecie|przydal|powin|brak|szkoda|fajnie|fajne|super\\b"
                    + "|slab|nudn|trudn|latw|drog|tani|malo|duzo|wolno|szybk|dlugo|zniknel|znikn|stracil|zabral|ukrad"
                    + "|nie (?:dzial|moge|moze|da sie|wida|widze|wiem|chce|ma\\b|idzie|liczy|daje|dostal|laduje)"
                    + "|czemu|dlaczego|jak (?:sie|mam|to|dostac|zrobic|wejsc|wyjsc|zdobyc|kupic)|gdzie|co robi|admin|serwer|serw\\b)");

    private Remarks() {}

    static boolean soundsLikeOne(String message) {
        return ABOUT_THE_SERVER.matcher(plain(message)).find();
    }

    /** Small letters without Polish marks, as half of the players write anyway. */
    private static String plain(String message) {
        return Normalizer.normalize(message, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replace('ł', 'l');
    }
}
