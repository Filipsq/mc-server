package pl.mchosting.server.rangi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SwearFilterTest {

    @ParameterizedTest
    @ValueSource(
            strings = {
                "kurwa", "KURWAAA", "k.u.r.w.a", "kuurrwa", "k u r w a", "chuj", "huj", "chu.j", "wypierdalaj", "jebać",
                "zajebisty", "jebie", "pizda", "p1zda", "skurwysyn", "kutas", "kut@s", "pierdolę", "cwelu", "dochuja"
            })
    void starsSwearWords(String word) {
        String clean = SwearFilter.clean("ty " + word + " hej");
        assertFalse(clean.contains(word), clean);
        assertTrue(
                clean.startsWith("ty " + word.charAt(0) + "*") || clean.startsWith("ty " + word.charAt(0) + " *"),
                clean);
        assertTrue(clean.endsWith(" hej"), clean);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "podsłuchuj nas",
                "wybuchuj",
                "je babcia zupę",
                "gram a i o w z kolegą",
                "kurczak",
                "pizza",
                "cipher",
                "Jesteś super",
                "1 2 3 4 5",
                "dziwne",
                "dziwny kurs",
                "ruch uj",
                "jak złowić lewiatana?",
                "https://mchosting.pl",
                "mam 100 monet",
                "rower"
            })
    void leavesOrdinaryWords(String text) {
        assertEquals(text, SwearFilter.clean(text));
    }
}
