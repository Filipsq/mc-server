package pl.mchosting.server.lowisko;

import com.google.gson.JsonObject;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Who may do what on the boat of a player. They fill in this little table themselves, see {@link RightsWindow}; it is a part of
 * their {@link Journal}. The owner may always do everything.
 */
final class Rights {

    /** What somebody does on the boat of somebody else. Players read these words. */
    enum Doing {
        WEJSC("Wejść na łódkę"),
        LOWIC("Łowić z pokładu"),
        STEROWAC("Trzymać ster");

        final String label;

        Doing(String label) {
            this.label = label;
        }

        String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** From the best to the worst. */
    enum Answer {
        TAK,
        /** The owner is asked. Only for {@link Doing#WEJSC}. */
        PYTA,
        NIE;

        String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private final Map<Doing, Map<Kin, Answer>> answers = new EnumMap<>(Doing.class);

    Rights() {
        reset();
    }

    /** What the table says before anybody has touched it. */
    static Answer first(Doing doing, Kin kin) {
        return switch (doing) {
            case WEJSC -> kin == Kin.OBCY ? Answer.PYTA : Answer.TAK;
            case LOWIC -> Answer.TAK;
            case STEROWAC -> Answer.NIE;
        };
    }

    /** Whether the owner decides about it: no stranger ever steers. */
    static boolean open(Doing doing, Kin kin) {
        return doing != Doing.STEROWAC || kin != Kin.OBCY;
    }

    Answer of(Doing doing, Kin kin) {
        return answers.get(doing).get(kin);
    }

    /** For somebody who is more than one of these the better answer counts. */
    Answer of(Doing doing, Set<Kin> kin) {
        return kin.stream().map(one -> of(doing, one)).min(Answer::compareTo).orElse(Answer.NIE);
    }

    boolean may(Doing doing, Set<Kin> kin) {
        return of(doing, kin) == Answer.TAK;
    }

    /** The next answer. False if nobody can change this one. */
    boolean turn(Doing doing, Kin kin) {
        if (!open(doing, kin)) {
            return false;
        }
        answers.get(doing)
                .put(
                        kin,
                        switch (of(doing, kin)) {
                            case TAK -> doing == Doing.WEJSC ? Answer.PYTA : Answer.NIE;
                            case PYTA -> Answer.NIE;
                            case NIE -> Answer.TAK;
                        });
        return true;
    }

    /** As it was at the beginning. */
    void reset() {
        for (Doing doing : Doing.values()) {
            Map<Kin, Answer> row = new EnumMap<>(Kin.class);
            for (Kin kin : Kin.values()) {
                row.put(kin, first(doing, kin));
            }
            answers.put(doing, row);
        }
    }

    JsonObject write() {
        JsonObject out = new JsonObject();
        answers.forEach((doing, row) -> {
            JsonObject line = new JsonObject();
            row.forEach((kin, answer) -> line.addProperty(kin.id(), answer.id()));
            out.add(doing.id(), line);
        });
        return out;
    }

    /** Never throws; what cannot be read is counted in {@code in} and stays as at the beginning. */
    static Rights read(Journal.Parts in) {
        Rights rights = new Rights();
        for (Doing doing : Doing.values()) {
            Journal.Parts line = new Journal.Parts(in.object(doing.id()));
            for (Kin kin : Kin.values()) {
                Optional<Answer> answer = line.one(kin.id(), Answer.class);
                answer.filter(one -> open(doing, kin) && (one != Answer.PYTA || doing == Doing.WEJSC))
                        .ifPresent(one -> rights.answers.get(doing).put(kin, one));
            }
            in.repaired += line.repaired;
        }
        return rights;
    }
}
