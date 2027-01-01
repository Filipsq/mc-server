package pl.mchosting.server.core;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.random.RandomGenerator;

/**
 * The second yes to a full reset: a code that only the one who asked can type back, for a short time
 * and once. A new question makes the old code useless.
 */
final class ResetConsent {

    static final Duration VALID = Duration.ofMinutes(2);

    private record Question(UUID who, ResetRequest.Order order, String code, Instant until) {}

    private final RandomGenerator random;
    private Question open;

    ResetConsent(RandomGenerator random) {
        this.random = random;
    }

    /** @return the code to type back */
    String ask(UUID who, ResetRequest.Order order, Instant now) {
        String code = String.valueOf(random.nextInt(1000, 10_000));
        open = new Question(who, order, code, now.plus(VALID));
        return code;
    }

    /** What the player agreed to; empty when the code is wrong, old, used or somebody else's. Any try uses it up. */
    Optional<ResetRequest.Order> answer(UUID who, String code, Instant now) {
        Question asked = open;
        if (asked == null || !asked.who().equals(who)) {
            return Optional.empty();
        }
        open = null;
        return asked.code().equals(code) && now.isBefore(asked.until()) ? Optional.of(asked.order()) : Optional.empty();
    }
}
