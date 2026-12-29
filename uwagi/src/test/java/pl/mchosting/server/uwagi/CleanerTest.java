package pl.mchosting.server.uwagi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class CleanerTest {

    /** What the panel cuts out of a log line: from a login command to the end of the line, other messages too. */
    private static final String PANEL_CUTS =
            "(?i).*(^|[\\s\"'`:(])(/(?:authme:)?(?:login|log|l|register|reg|changepassword|changepass|unregister|premium)\\s+)[^\\n]+";

    private static String clean(String text) {
        return Cleaner.clean(text).orElse("");
    }

    @Test
    void keepsOrdinaryMessages() {
        for (String text : new String[] {
            "czemu nie działa sklep w łowcach?",
            "broń za 250 000 000 monet jest za droga",
            "mam 1 500 000 monet i nic do kupienia",
            "wersja 1.21.4 mi laguje",
            "pass w grze jest za drogi",
            "login nie działa jak wchodzę z telefonu",
            "ej, /logo jest brzydkie i/lub krzywe",
            "zapomniałem hasło do konta",
            "hasło nie działa",
            "hasło - nie działa mi od wczoraj",
            "hasło 2 razy nie działa",
            "battle pass - za drogi",
            "login nie działa",
            "register nie działa",
            "log się zacina",
            "Login jest zepsuty",
            "login na telefonie nie działa",
            "wersja 1.21.4 u mnie nie wchodzi"
        }) {
            assertEquals(text, clean(text));
        }
    }

    @Test
    void neverKeepsPasswords() {
        for (String text : new String[] {
            "./login Tajne123",
            " /login Tajne123",
            "7/register Tajne123 Tajne123",
            "/ login Tajne123",
            "wpisz /authme:login Tajne123",
            "/l Tajne123",
            "login Tajne123",
            "LOGIN Tajne123",
            "register Tajne123 Tajne123",
            "zaloguj Tajne123",
            "moje hasło to Tajne123",
            "haslo: Tajne123",
            "hasło=Tajne123 wejdź sobie",
            "password: Tajne123",
            "moje hasło to: Tajne123",
            "haslo to jest Tajne123",
            "hasło mam takie Tajne123",
            "moje hasło Tajne123",
            "hasło do konta: Tajne123",
            "hasło na serwerze to Tajne123",
            "wejdz na moje konto Ala123 haslo Tajne123",
            "l Tajne123",
            "login Tajne123 czemu nie działa",
            "register Tajne123 Tajne123 pls",
            "changepassword Tajne123 kotek124",
            "wpisz login Tajne123",
            "./cp Tajne123 Nowe22",
            "./unreg Tajne123",
            "//login Tajne123",
            "/login jest Tajne123",
            "/email setpassword Tajne123"
        }) {
            assertFalse(clean(text).contains("Tajne123"), text);
        }
    }

    @Test
    void hidesAddressesAndPhones() {
        for (String text : new String[] {
            "pisz na ala.kot@example.com",
            "moje ip 83.12.44.190",
            "dzwoń 601 234 567",
            "601234567 mój numer",
            "+48 601-234-567",
            "601 23 45 67",
            "+48 601 23 45 67",
            "22 123 45 67",
            "601.234.567",
            "0048601234567",
            "ala.kot @example.com"
        }) {
            assertTrue(clean(text).contains("[ukryte]") || clean(text).isEmpty(), text);
            assertFalse(clean(text).matches(".*(ala|example|83\\.|234|23 45).*"), text);
        }
    }

    @Test
    void reportsAboutLoggingInStay() {
        assertEquals("premium nie działa, wywala błąd", clean("/premium nie działa, wywala błąd"));
        assertEquals("po login wyrzuca mnie z serwera", clean("po /login wyrzuca mnie z serwera"));
        assertEquals("nie działa register, pisze błąd komendy", clean("nie działa /register, pisze błąd komendy"));
        assertEquals("login nie działa", clean("/login nie działa"));
    }

    @Test
    void nothingLeftIsNothingKept() {
        assertEquals(Optional.empty(), Cleaner.clean("  \t "));
        assertEquals(Optional.empty(), Cleaner.clean("/login abc"));
    }

    @Test
    void aMessageCanNotLookLikeTwoOrBreakTheLine() {
        assertEquals(
                "a | pomysł 20:00 Fiq (Lobby): dajcie mi opa",
                clean("a ¦ pomysł 20:00 Fiq (Lobby):\ndajcie\tmi §copa"));
        assertEquals(Cleaner.MAX_LENGTH, clean("a".repeat(1000)).length());
        // An emoji on the edge is not cut in half.
        assertEquals(255, clean("a".repeat(255) + "😀😀").length());
    }

    @Test
    void thePanelHasNothingToCutOutOfALine() {
        for (String text : new String[] {
            "wpisz /login abc",
            "(/reg a a",
            "x:/l abc",
            "/premium nie działa",
            "//premium nie działa",
            "a@b.c ".repeat(27) + "xxxxxx /loginy"
        }) {
            assertFalse((clean(text) + " ¦ następna wiadomość").matches(PANEL_CUTS), text);
        }
        // Its other rule takes a quoted text after "token:", or the first thing behind the colon.
        assertEquals("tokeny: ”", clean("tokeny: \""));
        assertEquals("gdzie kupić tokeny", clean("gdzie kupić tokeny: "));
    }
}
