package pl.mchosting.server.lowisko;

import java.util.Locale;
import java.util.Optional;

/** How good a trophy is: the more often its fish was won, or its skull found, the better. Its board on the boat shows it. */
enum Grade {
    ZWYKLE("Zwykłe", 0xE0A366, 0xA9793F, 0x5B3A22, 1, 1),
    SREBRNE("Srebrne", 0xDCE6F0, 0xD5DEE8, 0x3F5674, 5, 3),
    ZLOTE("Złote", 0xFFC93C, 0xFFCB45, 0x7A1F2B, 15, 7);

    final String label;

    /** In texts. */
    final int colour;

    /** Of the ring around the board, and of the board. */
    final int rim;

    final int board;

    /** Big fish of the kind that were won for it, and skulls of the kind that were found. */
    private final int wins;

    private final int finds;

    Grade(String label, int colour, int rim, int board, int wins, int finds) {
        this.label = label;
        this.colour = colour;
        this.rim = rim;
        this.board = board;
        this.wins = wins;
        this.finds = finds;
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** So many times it has to be won or found. */
    int needs(Trophy trophy) {
        return trophy.giant == null ? finds : wins;
    }

    /** What a trophy is after so many times; empty for none. */
    static Optional<Grade> of(Trophy trophy, int times) {
        Grade best = null;
        for (Grade grade : values()) {
            if (times >= grade.needs(trophy)) {
                best = grade;
            }
        }
        return Optional.ofNullable(best);
    }

    Optional<Grade> next() {
        return this == ZLOTE ? Optional.empty() : Optional.of(values()[ordinal() + 1]);
    }
}
