package pl.mchosting.server.lowy;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import java.time.Duration;
import java.util.List;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.title.Title;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import pl.mchosting.server.api.FollowResult;
import pl.mchosting.server.api.LobbyService;

/**
 * Joining a friend in the game. With a free seat the hunter goes right to them. If the friend's copy of the map is
 * full, a window asks the friend whether both should move to a copy with room (Fiq 2026-12-23); after a no the hunter
 * plays in another copy.
 */
final class FriendVisits {
    private static final int TEXT_WIDTH = 260;
    private static final int BUTTON_WIDTH = 150;
    private static final Sound KNOCK = Sound.sound(Key.key("block.note_block.bell"), Sound.Source.MASTER, 0.8f, 1.2f);

    private final Server server;
    private final HuntGame game;
    private final JoinRequests requests = new JoinRequests();
    private long seconds;

    FriendVisits(Server server, HuntGame game) {
        this.server = server;
        this.game = game;
    }

    FollowResult follow(Player joiner, Player friend) {
        if (game.hunter(joiner).isEmpty()) {
            joiner.sendMessage(Text.text("<red>Nie udało się wczytać Twojej gry. Wejdź ponownie na serwer."));
            return FollowResult.NOT_POSSIBLE;
        }
        boolean already = game.sameCopy(joiner, friend);
        if (already || game.hasRoomBy(friend)) {
            if (!game.joinFriend(joiner, friend)) {
                joiner.sendMessage(Text.text("<yellow>Nie udało się teraz dołączyć. Spróbuj za chwilę."));
                return FollowResult.NOT_POSSIBLE;
            }
            if (!already) {
                announce(friend, joiner);
            }
            return FollowResult.JOINED;
        }
        if (!requests.ask(joiner.getUniqueId(), friend.getUniqueId(), seconds)) {
            return FollowResult.FULL;
        }
        for (JoinRequests.Request request : requests.open()) {
            if (request.joiner.equals(joiner.getUniqueId())) {
                advance(request);
            }
        }
        return FollowResult.ASKED;
    }

    void tickSecond() {
        seconds++;
        requests.open().forEach(this::advance);
    }

    /** One step of a request: shows the question, moves both, or ends it. */
    private void advance(JoinRequests.Request request) {
        Player joiner = server.getPlayer(request.joiner);
        Player friend = server.getPlayer(request.friend);
        if (friend == null || !game.playing(friend)) {
            requests.close(request);
            tell(joiner, "<yellow>Znajomy wyszedł już z Łowców Okazów.");
            return;
        }
        if (joiner == null || !waits(joiner)) {
            withdraw(request, friend);
            tell(friend, "<gray>Znajomy już nie czeka, więc zostajesz na swojej wyspie.");
            return;
        }
        if (game.sameCopy(joiner, friend)) {
            withdraw(request, friend);
            return;
        }
        if (game.hasRoomBy(friend)) {
            // Somebody has left meanwhile: nobody has to move.
            withdraw(request, friend);
            if (game.joinFriend(joiner, friend)) {
                tell(joiner, "<green>Zwolniło się miejsce. Dołączasz do <white><name></white>.", name(friend));
                announce(friend, joiner);
            }
            return;
        }
        if (request.state() == JoinRequests.State.AGREED && game.moveTogether(joiner, friend)) {
            requests.close(request);
            tell(joiner, "<green>Gracie razem! <white><name></white> jest teraz na tej samej wyspie.", name(friend));
            tell(friend, "<green>Gracie razem! <white><name></white> jest teraz na tej samej wyspie.", name(joiner));
            return;
        }
        if (request.expired(seconds)) {
            if (request.state() == JoinRequests.State.AGREED) {
                requests.close(request);
                tell(friend, "<yellow>Nie ma teraz wolnej wyspy dla dwóch osób. Spróbujcie za chwilę.");
                tell(joiner, "<yellow>Nie ma teraz wolnej wyspy dla dwóch osób. Spróbujcie za chwilę.");
                return;
            }
            stay(request, joiner, friend);
            return;
        }
        if (request.state() == JoinRequests.State.QUEUED && !game.busy(friend)) {
            request.become(JoinRequests.State.ASKED, seconds);
            friend.playSound(KNOCK);
            friend.showDialog(question(request, joiner));
        }
    }

    /** True while the hunter still wants to come: in the game or in the lobby, not in another mode. */
    private boolean waits(Player joiner) {
        LobbyService lobby = server.getServicesManager().load(LobbyService.class);
        return game.playing(joiner) || lobby == null || lobby.isInLobby(joiner.getUniqueId());
    }

    private void withdraw(JoinRequests.Request request, Player friend) {
        requests.close(request);
        if (request.state() == JoinRequests.State.ASKED) {
            friend.closeDialog();
        }
    }

    private void answered(JoinRequests.Request request, boolean yes) {
        Player joiner = server.getPlayer(request.joiner);
        Player friend = server.getPlayer(request.friend);
        if (friend == null) {
            return;
        }
        if (!requests.isOpen(request) || joiner == null) {
            tell(friend, "<gray>To pytanie jest już nieaktualne.");
        } else if (yes) {
            request.become(JoinRequests.State.AGREED, seconds);
            advance(request);
            if (requests.isOpen(request)) {
                tell(friend, "<yellow>Szykujemy wolną wyspę. Za chwilę przeniesiemy Was razem.");
                tell(joiner, "<yellow>Szykujemy wolną wyspę. Za chwilę przeniesiemy Was razem.");
            }
        } else {
            stay(request, joiner, friend);
        }
    }

    /** The friend does not move: the hunter plays in another copy. */
    private void stay(JoinRequests.Request request, Player joiner, Player friend) {
        withdraw(request, friend);
        requests.refuse(request, seconds);
        if (game.playing(joiner)) {
            tell(joiner, "<yellow><name></yellow> <gray>zostaje na swojej wyspie. Grasz dalej na tej.", name(friend));
        } else {
            tell(joiner, "<yellow><name></yellow> <gray>zostaje na swojej wyspie. Zagrasz na innej.", name(friend));
            game.enter(joiner, true);
        }
    }

    /** Tells the friend that somebody comes; not over the picture of a roll. */
    private void announce(Player friend, Player joiner) {
        Component text = Text.text("<green>Dołącza do Ciebie <white><name></white>!", name(joiner));
        friend.sendMessage(text);
        friend.playSound(KNOCK);
        if (!game.busy(friend)) {
            friend.showTitle(Title.title(
                    Component.empty(),
                    text,
                    Title.Times.times(Duration.ofMillis(150), Duration.ofMillis(1800), Duration.ofMillis(400))));
        }
    }

    private Dialog question(JoinRequests.Request request, Player joiner) {
        List<DialogBody> body = List.of(DialogBody.plainMessage(
                Text.text(
                        "<white><name></white><gray> chce z Tobą zagrać, ale na Twojej wyspie nie ma już miejsca."
                                + "<newline><newline><white>Przenieść Was razem na wolną wyspę?<newline><newline>"
                                + "<gray>Zwierzęta, monety i zagroda przejdą z Tobą.",
                        name(joiner)),
                TEXT_WIDTH));
        return Dialog.create(factory -> factory.empty()
                .base(DialogBase.builder(Text.text("<gold><b>Znajomy chce dołączyć"))
                        .body(body)
                        .build())
                .type(DialogType.confirmation(
                        button(request, "<green>Tak, przenosimy się", true),
                        button(request, "<white>Nie, zostaję tutaj", false))));
    }

    private ActionButton button(JoinRequests.Request request, String label, boolean yes) {
        ClickCallback.Options once = ClickCallback.Options.builder()
                .uses(1)
                .lifetime(Duration.ofSeconds(2 * JoinRequests.WAIT_SECONDS))
                .build();
        return ActionButton.create(
                Text.text(label),
                null,
                BUTTON_WIDTH,
                DialogAction.customClick((answer, audience) -> answered(request, yes), once));
    }

    private static TagResolver name(Player player) {
        return Placeholder.unparsed("name", player.getName());
    }

    private static void tell(Player player, String message, TagResolver... resolvers) {
        if (player != null) {
            player.sendMessage(Text.text(message, resolvers));
        }
    }
}
