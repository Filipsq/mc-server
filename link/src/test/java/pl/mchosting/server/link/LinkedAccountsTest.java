package pl.mchosting.server.link;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;

class LinkedAccountsTest {

    @Test
    void linksArePerServerAndIgnoreCase() {
        var linked = new LinkedAccounts();
        assertEquals(Optional.of("a1 bob"), linked.add("a1", "Bob"));
        assertEquals(Optional.empty(), linked.add("a1", "BOB"));
        assertTrue(linked.contains("a1", "bOb"));
        assertFalse(linked.contains("b2", "Bob"));
    }

    @Test
    void loadsItsOwnLinesOnly() {
        var linked = new LinkedAccounts();
        linked.load(List.of("a1 bob", "", "junk", "b2 Alice extra", "c3 Eve"));
        assertEquals(List.of("a1 bob", "c3 eve"), linked.lines());
    }

    @Test
    void passwordsAreTenEasyCharacters() {
        String p = Passwords.make(RandomGenerator.of("L64X128MixRandom"));
        assertEquals(10, p.length());
        assertTrue(p.chars().allMatch(c -> "abcdefghjkmnpqrstuvwxyz23456789".indexOf(c) >= 0));
    }
}
