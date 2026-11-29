package pl.mchosting.server.link;

import java.security.SecureRandom;
import java.util.random.RandomGenerator;

/** Passwords for accounts the plugin makes: easy to read and type, no look-alike letters. */
final class Passwords {

    private static final String ALPHABET = "abcdefghjkmnpqrstuvwxyz23456789";

    private Passwords() {}

    static String make(RandomGenerator random) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            b.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return b.toString();
    }

    static String make() {
        return make(new SecureRandom());
    }
}
