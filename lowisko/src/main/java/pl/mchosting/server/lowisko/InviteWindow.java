package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import pl.mchosting.server.api.FriendService;

/** Everybody who plays and has no {@link Crew} yet, friends first. A click asks them into the own one. */
final class InviteWindow extends Window {

    /**
     * Somebody who could come.
     *
     * @param asked they were invited and have not answered yet
     */
    record Free(UUID id, String nick, boolean friend, boolean asked) {}

    private static final int FIRST = 9;
    private static final int SHOWN = 36;

    static final List<String> WORDS =
            List.of("Zaproszenie jest ważne 5 minut.", "Kto wejdzie, może wsiąść na Wasze łódki.");

    private final Crew crew;
    private final List<Free> people;

    InviteWindow(LowiskoPlugin game, Player player, Journal journal, Crew crew, List<Free> people) {
        super(game, player, journal);
        this.crew = crew;
        this.people = people.stream().limit(SHOWN).toList();
    }

    static InviteWindow of(LowiskoPlugin game, Player player, Journal journal, Crew crew) {
        FriendService service = game.getServer().getServicesManager().load(FriendService.class);
        Set<UUID> friends = service == null ? Set.of() : service.friends(player.getUniqueId());
        return new InviteWindow(
                game,
                player,
                journal,
                crew,
                game.crews().free(player).stream()
                        .map(one -> new Free(
                                one.getUniqueId(),
                                one.getName(),
                                friends.contains(one.getUniqueId()),
                                game.crews().invited(crew, one)))
                        .toList());
    }

    @Override
    Window back() {
        return CrewWindow.of(game, player, journal);
    }

    @Override
    String name() {
        return "Zaproś";
    }

    @Override
    String under() {
        return people.isEmpty() ? "Nikogo tu teraz nie ma" : "Kogo do załogi?";
    }

    @Override
    void paint(WindowArt art) {
        for (int i = 0; i < SHOWN; i++) {
            String card = i >= people.size()
                    ? "pusta"
                    : people.get(i).asked ? "wybrana" : people.get(i).friend ? "karta_legendarna" : "karta";
            art.picture(card, 35 + i / 9 * 18, 7.25 + i % 9 * 18);
        }
        art.picture("notatka", 128, 7);
        art.text(
                WindowArt.Size.M,
                133,
                13,
                people.isEmpty() ? "Każdy ma już załogę" : "Kliknij głowę gracza",
                WindowArt.GOLD);
        for (int i = 0; i < WORDS.size(); i++) {
            art.text(WindowArt.Size.S, 146 + i * 10, 13, WORDS.get(i), WindowArt.WHITE);
        }
        art.text(WindowArt.Size.S, 166, 13, "Znajomi mają złotą ramkę.", WindowArt.SOFT);
        art.text(
                WindowArt.Size.S,
                176,
                13,
                "Wolne koje: " + Math.max(0, crew.places() - crew.members().size()) + ".",
                WindowArt.SOFT);
    }

    @Override
    void fill() {
        for (int i = 0; i < people.size(); i++) {
            Free one = people.get(i);
            Player other = game.getServer().getPlayer(one.id);
            if (other == null) {
                continue;
            }
            List<Component> lore = new ArrayList<>();
            if (one.friend) {
                lore.add(Texts.item("<#ffc93c>★ Znajomy"));
            }
            lore.add(Texts.item(
                    one.asked ? "<#ffc93c>Zaproszenie wysłane, czekasz" : "<#6beb6b>Kliknij, żeby zaprosić"));
            put(FIRST + i, head(other.getPlayerProfile(), one.nick, lore), () -> {
                sound(Sound.UI_BUTTON_CLICK, 1);
                game.crews().invite(player, other);
                of(game, player, journal, crew).follow(this);
            });
        }
    }
}
