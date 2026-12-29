package pl.mchosting.server.uwagi;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;
import java.util.logging.Logger;

/**
 * Logs the {@link EveningList}s. The server's log is private and can be read from outside; the notes'
 * own files can't, so the list goes there every evening.
 */
final class Lists {

    private final NoteStore store;
    private final Logger logger;
    private final Clock clock;
    /** The date being filled when the evening's lists were last logged; null right after a start. */
    private LocalDate filling;

    Lists(NoteStore store, Logger logger, Clock clock) {
        this.store = store;
        this.logger = logger;
        this.clock = clock;
    }

    /**
     * Called every half a minute on the main thread. Logs in the evening, and once more after a
     * restart later in the evening, because a restart begins a new log.
     */
    void tick() {
        Instant now = clock.instant();
        LocalDate current = EveningList.dateOf(now);
        if (current.equals(filling)) {
            return;
        }
        filling = current;
        store.forgetOld(now);
        LocalDate today = now.atZone(EveningList.ZONE).toLocalDate();
        if (current.isAfter(today)) {
            // Yesterday's again too, in case nobody could read it then.
            log(List.of(today.minusDays(1), today), now, list -> {});
        }
    }

    /** The list being filled right now, for whoever can't wait for the evening. */
    void logCurrent(Consumer<EveningList> logged) {
        Instant now = clock.instant();
        log(List.of(EveningList.dateOf(now)), now, logged);
    }

    private void log(List<LocalDate> dates, Instant now, Consumer<EveningList> logged) {
        store.read(EveningList.opens(dates.getFirst()), notes -> {
            for (LocalDate date : dates) {
                EveningList list = new EveningList(date, notes);
                list.lines(now).forEach(logger::info);
                logged.accept(list);
            }
        });
    }
}
