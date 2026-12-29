package pl.mchosting.server.uwagi;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.entity.Player;

/** {@code /pomysl <tekst>}: a player reports a bug or an idea; the server adds where they stood. */
final class IdeaCommand {

    /** Between two ideas of one player, so holding a key down doesn't fill the list. */
    static final Duration REST = Duration.ofSeconds(20);

    private static final int MIN_LETTERS = 5;

    private static final String HOW =
            "<click:suggest_command:'/pomysl '><hover:show_text:'<gray>Kliknij i zacznij pisać.'>"
                    + "<yellow>Masz pomysł albo coś nie działa?</yellow> <gray>Napisz:</gray> <white>/pomysl</white> <gray>i jednym zdaniem, o co chodzi.";

    private final NoteStore store;
    private final Whereabouts whereabouts;
    private final Clock clock;
    private final Map<UUID, Instant> last = new HashMap<>();

    IdeaCommand(NoteStore store, Whereabouts whereabouts, Clock clock) {
        this.store = store;
        this.whereabouts = whereabouts;
        this.clock = clock;
    }

    LiteralCommandNode<CommandSourceStack> create() {
        return Commands.literal("pomysl")
                .executes(context -> {
                    context.getSource().getSender().sendMessage(Text.text(HOW));
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.argument("tekst", StringArgumentType.greedyString())
                        .executes(this::take))
                .build();
    }

    private int take(CommandContext<CommandSourceStack> context) {
        if (!(context.getSource().getExecutor() instanceof Player player)) {
            context.getSource().getSender().sendMessage(Text.text("<red>Tylko dla graczy."));
            return 0;
        }
        String typed = StringArgumentType.getString(context, "tekst");
        if (letters(typed) < MIN_LETTERS) {
            player.sendMessage(Text.text("<yellow>Napisz trochę więcej, żebyśmy wiedzieli, o co chodzi."));
            return 0;
        }
        Optional<String> text =
                Cleaner.clean(typed).filter(cleaned -> letters(cleaned.replace(Cleaner.HIDDEN, "")) >= MIN_LETTERS);
        if (text.isEmpty()) {
            player.sendMessage(
                    Text.text(
                            "<yellow>Nie zapisujemy niczego, co wygląda na logowanie albo hasło. Opisz to innymi słowami, bez komendy."));
            return 0;
        }
        Instant now = clock.instant();
        if (!rested(player.getUniqueId(), now)) {
            // The click gives the player their words back, so a long message isn't lost.
            player.sendMessage(Text.text(
                            "<yellow>Chwila przerwy między pomysłami. Wyślij to jeszcze raz za parę sekund (kliknij, żeby odzyskać tekst).")
                    .clickEvent(ClickEvent.suggestCommand("/pomysl " + typed)));
            return 0;
        }
        last.put(player.getUniqueId(), now);
        store.add(new Note(now, Kind.IDEA, player.getName(), whereabouts.spot(player), text.get()));
        player.sendMessage(Text.text(
                text.get().contains(Cleaner.HIDDEN)
                        ? "<green>Dzięki, zapisane!</green> <gray>Bez kawałka, który wyglądał na hasło, adres albo numer telefonu."
                        : "<green>Dzięki, zapisane!</green> <gray>Codziennie czytamy wszystkie pomysły i błędy."));
        return Command.SINGLE_SUCCESS;
    }

    private static long letters(String text) {
        return text.codePoints().filter(Character::isLetter).count();
    }

    /** When a player leaves; joining again must not be a way round the wait. */
    void forgetIfRested(UUID playerId) {
        if (rested(playerId, clock.instant())) {
            last.remove(playerId);
        }
    }

    private boolean rested(UUID playerId, Instant now) {
        Instant before = last.get(playerId);
        return before == null || !now.isBefore(before.plus(REST));
    }
}
