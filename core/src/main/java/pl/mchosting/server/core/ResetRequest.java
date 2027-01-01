package pl.mchosting.server.core;

import java.io.IOException;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import pl.mchosting.server.api.ResetPlan;

/**
 * What somebody wrote into {@code plugins/MchostingCore/reset.txt} before the server started: {@code
 * co=proba}, {@code co=reset} or {@code co=cofnij}, and {@code dzien=2027-01-31}, the day on which it
 * counts. A request for another day does nothing, so a forgotten file never wipes anything later.
 *
 * @param byOwner {@code zgoda=wlasciciel}: the owner asked for it in the game ({@link ResetCommand}) and
 *     agreed there to what is lost, so it may also be before the planned day
 */
record ResetRequest(Order order, LocalDate day, boolean byOwner) {

    private static final String OWNER = "wlasciciel";

    enum Order {
        /** Counts what the reset would do and changes nothing. */
        TRIAL("proba"),
        RESET("reset"),
        /** Brings back what the last reset took away. */
        UNDO("cofnij");

        private final String word;

        Order(String word) {
            this.word = word;
        }

        String word() {
            return word;
        }
    }

    /** The day Fiq chose for the full reset (29.12.2026). Before it only trials work, and what the owner asks for in the game. */
    static final LocalDate RESET_DAY = LocalDate.of(2027, 1, 31);

    /** @throws IllegalArgumentException with the Polish reason when the text is not a request */
    static ResetRequest read(byte[] file) {
        Map<String, String> values;
        try {
            values = ResetPlan.readProperties(file);
        } catch (IOException | IllegalArgumentException e) {
            throw new IllegalArgumentException("reset.txt nie da się odczytać", e);
        }
        String word = values.getOrDefault("co", "").trim();
        for (Order order : Order.values()) {
            if (order.word().equals(word)) {
                try {
                    return new ResetRequest(
                            order,
                            LocalDate.parse(values.getOrDefault("dzien", "").trim()),
                            OWNER.equals(values.getOrDefault("zgoda", "").trim()));
                } catch (DateTimeException e) {
                    throw new IllegalArgumentException("w reset.txt brakuje dnia, na przykład dzien=2027-01-31", e);
                }
            }
        }
        throw new IllegalArgumentException("w reset.txt ma być co=proba, co=reset albo co=cofnij");
    }

    /** The file that {@link #read} understands. */
    String write() {
        return "co=" + order.word() + "\ndzien=" + day + "\n" + (byOwner ? "zgoda=" + OWNER + "\n" : "");
    }

    /** Why the request may not be carried out on {@code today}, in Polish. */
    Optional<String> refusal(LocalDate today) {
        if (order == Order.TRIAL) {
            return Optional.empty();
        }
        if (!day.equals(today)) {
            return Optional.of("prośba jest na " + day + ", a dziś jest " + today);
        }
        if (!byOwner && today.isBefore(RESET_DAY)) {
            return Optional.of("pełny reset jest dopiero " + RESET_DAY + ", wcześniej działa tylko próba");
        }
        return Optional.empty();
    }
}
