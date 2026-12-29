package pl.mchosting.server.tab;

import java.math.BigInteger;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import pl.mchosting.server.api.PrizeRace;

/**
 * What the Tab list says, as MiniMessage. No Bukkit here. Text written by players (nicks) never
 * goes into the MiniMessage itself: it is left as placeholders like {@code <p0>}, and the values
 * come back in {@link Mini#values}, to be put in with {@code Placeholder.unparsed}.
 */
final class TabText {

    /** A thin line that fades out at both ends. */
    static final String SEPARATOR = "<gradient:#202020:#8c8c8c:#202020><st>" + " ".repeat(48) + "</st></gradient>";

    /** How many friends are listed by name. */
    static final int FRIENDS_SHOWN = 3;

    /** How many first days after a contest still show its winner, if the next one is running. */
    static final int WINNER_DAYS = 7;

    static final int TOP_SHOWN = 3;

    /** MiniMessage with the player text it needs. */
    record Mini(String text, Map<String, String> values) {}

    /** The contest as the footer shows it to one player; without a last day it is a break. */
    record RaceView(
            String game,
            String prize,
            String rule,
            Optional<LocalDate> lastDay,
            List<PrizeRace.Standing> top,
            Optional<PrizeRace.Standing> mine,
            Optional<PrizeRace.Winner> lastWinner,
            Function<BigInteger, String> format) {}

    /** An online friend and where they are ("Łowcy Okazów", "Lobby"). */
    record Friend(String name, String where) {}

    /**
     * Everything the footer needs for one player.
     *
     * @param friends empty if the friends plugin is missing; otherwise the online friends
     * @param friendCount all friends, online or not
     */
    record Footer(
            Optional<RaceView> race,
            Optional<List<Friend>> friends,
            int friendCount,
            int ping,
            LocalDate today,
            boolean pack) {}

    private TabText() {}

    /** The top of the list: the logo (picture or coloured text) and the players online. */
    static String header(int frame, boolean pack, int online) {
        String logo = pack
                ? " \n" + TabGlyphs.mini(TabGlyphs.logo(frame)) + "\n \n "
                : " \n<gradient:#3fd2ff:#7a7bff:#ff7ad9:#ffd36b:" + phase(frame, 30) + "><b>MCHOSTING</b></gradient>"
                        + "\n<gray>sieć gier";
        return logo + "\n<green>●</green> <white>" + online + "</white> <gray>"
                + Polish.plural(online, "gracz", "gracze", "graczy") + " online"
                + "</gray>\n ";
    }

    /** The shining title of the race; {@code frame} moves the shine. */
    static String raceTitle(int frame, String prize, boolean pack) {
        String cup = pack ? TabGlyphs.mini(TabGlyphs.CUP) : "<gold>✦</gold>";
        return cup + " <gradient:#ffb300:#fff3b0:#ffb300:" + phase(frame, 16) + "><b>KONKURS: "
                + escape(prize.toUpperCase(Locale.ROOT)) + "</b></gradient> " + cup;
    }

    /** The rest of the footer, under the title (which changes every frame, so it is separate). */
    static Mini footerBody(Footer footer) {
        List<String> lines = new ArrayList<>();
        Map<String, String> values = new LinkedHashMap<>();
        footer.race().ifPresent(race -> raceLines(race, footer, lines, values));
        footer.friends().ifPresent(online -> friendLines(online, footer.friendCount(), lines, values));
        lines.add(SEPARATOR);
        lines.add("<dark_gray>mchosting.pl · twój ping " + pingColor(footer.ping()) + footer.ping() + " ms");
        return new Mini(String.join("\n", lines), values);
    }

    private static void raceLines(RaceView race, Footer footer, List<String> lines, Map<String, String> values) {
        if (race.lastDay().isEmpty()) {
            // A break: only who won.
            race.lastWinner().ifPresent(winner -> {
                values.put("w", winner.standing().name());
                lines.add("<gray>Konkurs zakończony! Wygrywa <yellow><b><w></b></yellow>");
                lines.add(" ");
            });
            return;
        }
        LocalDate lastDay = race.lastDay().get();
        values.put("game", race.game());
        values.put("prize", race.prize());
        long days = Polish.daysLeft(footer.today(), lastDay);
        lines.add("<gray>Zajmij 1. miejsce w grze <white><game></white>");
        lines.add("<gray>i wygraj konto <gold><prize></gold>");
        lines.add("<gray>Trwa do <white>" + Polish.day(lastDay) + "</white> <dark_gray>·</dark_gray> "
                + (days <= 1 ? "<red>" : "<white>") + Polish.daysLeftText(days));
        lines.add("<dark_gray>" + escape(race.rule()));
        race.lastWinner()
                .filter(winner -> !footer.today().isAfter(winner.lastDay().plusDays(WINNER_DAYS)))
                .ifPresent(winner -> {
                    values.put("w", winner.standing().name());
                    lines.add("<gray>Poprzedni zwycięzca: <yellow><b><w></b></yellow>");
                });
        lines.add(" ");
        if (race.top().isEmpty()) {
            lines.add("<gray>Nikt jeszcze nie ma monet w tym konkursie.");
            lines.add("<gray>Zagraj i bądź pierwszy!");
        }
        for (PrizeRace.Standing standing : race.top()) {
            String key = "p" + (standing.place() - 1);
            values.put(key, standing.name());
            String line = placeColor(standing.place()) + standing.place() + ".</color> <white><" + key
                    + "></white> <gold>" + escape(race.format().apply(standing.score())) + "</gold>";
            if (standing.place() == 1) {
                String crown = footer.pack() ? TabGlyphs.mini(TabGlyphs.CROWN) + " " : "";
                line = crown + line + " <yellow>◀ nagroda";
            }
            lines.add(line);
        }
        lines.add(mineLine(race));
        lines.add(" ");
    }

    private static String mineLine(RaceView race) {
        if (race.mine().isEmpty()) {
            return "<aqua>➜</aqua> <gray>Zarabiaj monety w grze <white><game></white>, żeby wejść do konkursu!";
        }
        PrizeRace.Standing mine = race.mine().get();
        if (mine.place() == 1) {
            return "<aqua>➜</aqua> <gold><b>Prowadzisz!</b></gold> <gray>Utrzymaj 1. miejsce do końca konkursu.";
        }
        BigInteger leader =
                race.top().isEmpty() ? mine.score() : race.top().getFirst().score();
        return "<aqua>➜ Ty: " + mine.place()
                + ". miejsce</aqua> <dark_gray>·</dark_gray> <gray>do 1. miejsca brakuje</gray> <gold>"
                + escape(race.format().apply(leader.subtract(mine.score()).max(BigInteger.ONE)));
    }

    private static void friendLines(List<Friend> online, int all, List<String> lines, Map<String, String> values) {
        lines.add("<gray>ZNAJOMI ONLINE <dark_gray>·</dark_gray> <white>" + online.size());
        if (all == 0) {
            lines.add("<dark_gray>Zaproś kogoś: <gray>/znajomi");
        } else if (online.isEmpty()) {
            lines.add("<dark_gray>Żaden z Twoich znajomych teraz nie gra.");
        }
        for (int i = 0; i < Math.min(FRIENDS_SHOWN, online.size()); i++) {
            values.put("f" + i, online.get(i).name());
            values.put("g" + i, online.get(i).where());
            lines.add("<green>●</green> <white><f" + i + "></white> <dark_gray>·</dark_gray> <gray><g" + i + ">");
        }
        if (online.size() > FRIENDS_SHOWN) {
            lines.add("<dark_gray>i jeszcze " + (online.size() - FRIENDS_SHOWN) + "…");
        }
        lines.add(" ");
    }

    /** The colour of a place: gold, silver, bronze, then grey. */
    static String placeColor(int place) {
        return switch (place) {
            case 1 -> "<color:#ffd700>";
            case 2 -> "<color:#d8d8d8>";
            case 3 -> "<color:#cd7f32>";
            default -> "<color:#888888>";
        };
    }

    static String pingColor(int ping) {
        if (ping < 80) {
            return "<green>";
        }
        return ping < 150 ? "<yellow>" : "<red>";
    }

    /**
     * A gradient phase from -1 to 1 that goes round once every {@code period} frames, so the
     * colours move smoothly along the text.
     */
    static String phase(int frame, int period) {
        double phase = Math.floorMod(frame, period) * 2.0 / period - 1;
        return String.format(Locale.ROOT, "%.2f", phase);
    }

    /** Our own texts never have tags, but a stray "<" must not break the line. */
    private static String escape(String text) {
        return text.replace("<", "\\<");
    }
}
