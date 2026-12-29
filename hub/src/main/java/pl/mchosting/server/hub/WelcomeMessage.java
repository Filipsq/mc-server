package pl.mchosting.server.hub;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The chat message a player gets after logging in: what the server is, how to pick a game, the
 * running contest, friends, the shop and the daily reward. Every line does something when clicked.
 * MiniMessage only, no Bukkit; the player's nick comes in as {@code <nick>}.
 */
final class WelcomeMessage {

    private static final String LINE = "<gradient:#3fd2ff:#7a7bff:#ff7ad9:#ffd36b><st>" + " ".repeat(76) + "</st>";

    /** Months as in "do 15 stycznia". */
    private static final String[] MONTHS = {
        "stycznia",
        "lutego",
        "marca",
        "kwietnia",
        "maja",
        "czerwca",
        "lipca",
        "sierpnia",
        "września",
        "października",
        "listopada",
        "grudnia"
    };

    /** A running contest: the prize for first place in a game, what decides it, and its last day. */
    record Contest(String game, String prize, String rule, LocalDate lastDay) {}

    private WelcomeMessage() {}

    /**
     * @param games names of the games open right now, in the order of the menu
     */
    static List<String> lines(List<String> games, Optional<Contest> contest, LocalDate today) {
        List<String> lines = new ArrayList<>();
        lines.add(LINE);
        lines.add(" <gradient:#3fd2ff:#7a7bff:#ff7ad9><b>Witaj na MC Hosting, <nick>!</b></gradient>");
        lines.add(" <gray>Wpadnij na nasze tryby, jest w co grać:");
        lines.add("");
        lines.add(row(
                "green",
                "Graj",
                games.isEmpty() ? "wybierz grę kompasem" : String.join(", ", games),
                "/graj",
                "Otwórz menu gier. To samo robi kompas na pasku."));
        lines.add(row(
                "light_purple",
                "Znajomi",
                "dodaj ekipę i dołączaj do jej gier",
                "/znajomi",
                "Otwórz listę znajomych. To samo robi plakietka na pasku."));
        lines.add(row(
                "aqua",
                "Sklep",
                "skrzydła, aury, korony i inne dodatki",
                "/kosmetyki",
                "Otwórz sklep. To samo robi szmaragd na pasku."));
        lines.add(
                row("yellow", "Nagroda", "odbierz ją za darmo, codziennie", "/nagroda", "Odbierz dzisiejszą nagrodę."));
        lines.add(idea());
        contest.ifPresent(found -> {
            lines.add("");
            lines.add(" <gold><b>★ KONKURS:</b> wygraj " + escape(found.prize()) + "!");
            lines.add(" <gray>Zajmij 1. miejsce w grze <white>" + escape(found.game()) + "</white>.");
            lines.add(" <gray>" + escape(found.rule()));
            lines.add(" <gray>Trwa do <white>" + day(found.lastDay()) + "</white>, " + left(today, found.lastDay())
                    + ". Wyniki: klawisz <white>TAB</white>.");
        });
        lines.add(" <dark_gray>Czat zapisujemy, żeby wiedzieć, co poprawić na serwerze.");
        lines.add(LINE);
        return List.copyOf(lines);
    }

    /** "15 stycznia". */
    static String day(LocalDate day) {
        return day.getDayOfMonth() + " " + MONTHS[day.getMonthValue() - 1];
    }

    /** "zostało 9 dni", today included. */
    static String left(LocalDate today, LocalDate lastDay) {
        long days = ChronoUnit.DAYS.between(today, lastDay) + 1;
        if (days <= 1) {
            return "<red>ostatni dzień</red>";
        }
        long units = days % 10;
        boolean few = units >= 2 && units <= 4 && (days < 12 || days > 14);
        return (few ? "zostały " : "zostało ") + days + " dni";
    }

    private static String row(String color, String name, String text, String command, String hint) {
        return row(color, name, text, "run_command", command, hint);
    }

    private static String row(String color, String name, String text, String click, String command, String hint) {
        return " <click:" + click + ":'" + command + "'><hover:show_text:'<gray>" + escape(hint) + "'><" + color
                + ">▸ <b>" + name + "</b></" + color + "> <dark_gray>-</dark_gray> <white>" + escape(text);
    }

    /** Not a command to run but one to finish: the click opens the chat with "/pomysl " already there. */
    private static String idea() {
        return row(
                "gold",
                "Pomysł",
                "wpisz /pomysl i napisz, co dodać albo poprawić",
                "suggest_command",
                "/pomysl ",
                "Kliknij i napisz jednym zdaniem, o co chodzi.");
    }

    /** Our own texts never have tags, but a stray "<" must not break the line. */
    private static String escape(String text) {
        return text.replace("<", "\\<");
    }
}
