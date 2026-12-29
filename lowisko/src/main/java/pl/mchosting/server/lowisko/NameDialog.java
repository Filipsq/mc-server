package pl.mchosting.server.lowisko;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.action.DialogActionCallback;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiFunction;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.entity.Player;

/**
 * Asks a player what a {@link Crew} shall be called. When the name is no good, it asks once more, with the reason and with what they
 * have typed. Everything here could also be written as a command, see {@link Crews#commands}.
 */
final class NameDialog {

    private static final String NAME = "nazwa";
    private static final int WIDTH = 260;
    private static final int BUTTON = 125;

    /** So long one can think about it. */
    private static final Duration OPEN = Duration.ofMinutes(15);

    private final LowiskoPlugin game;
    private final Player player;
    private final String title;
    private final String words;
    private final String yes;

    /** What comes of a name; empty if it was good. */
    private final BiFunction<Journal, String, Optional<String>> then;

    private NameDialog(
            LowiskoPlugin game,
            Player player,
            String title,
            String words,
            String yes,
            BiFunction<Journal, String, Optional<String>> then) {
        this.game = game;
        this.player = player;
        this.title = title;
        this.words = words;
        this.yes = yes;
        this.then = then;
    }

    /** For a new crew. */
    static void found(LowiskoPlugin game, Player player) {
        new NameDialog(
                        game,
                        player,
                        "Załóż załogę",
                        "<gray>Założenie kosztuje " + Words.shells(Crew.PRICE)
                                + ".<newline>Flagę i nazwę można potem zmienić.",
                        "Zakładamy!",
                        (journal, name) -> game.crews().found(player, journal, name))
                .ask("", Optional.empty());
    }

    /** For one that has a name. */
    static void rename(LowiskoPlugin game, Player player, String before) {
        new NameDialog(
                        game,
                        player,
                        "Nowa nazwa załogi",
                        "<gray>Nazwę można zmienić raz na tydzień.",
                        "Zmień nazwę",
                        (journal, name) -> game.crews().rename(player, name))
                .ask(before, Optional.empty());
    }

    /** @param why the last name was no good, in our own words */
    private void ask(String typed, Optional<String> why) {
        List<DialogBody> body = new ArrayList<>();
        body.add(DialogBody.plainMessage(Texts.text(words), WIDTH));
        why.ifPresent(reason -> body.add(DialogBody.plainMessage(Texts.text("<#ff9a8a>" + reason), WIDTH)));
        DialogInput input = DialogInput.text(
                        NAME, Texts.text("Nazwa, od " + CrewName.LEAST + " do " + CrewName.MOST + " znaków"))
                .initial(typed)
                .maxLength(CrewName.MOST)
                .width(WIDTH)
                .build();
        player.closeInventory();
        player.showDialog(Dialog.create(factory -> factory.empty()
                .base(DialogBase.builder(Texts.text("<#ffc93c><b>" + title))
                        .body(body)
                        .inputs(List.of(input))
                        .build())
                .type(DialogType.confirmation(
                        button("<#8df07e>" + yes, (answer, who) -> main(() -> typed(answer.getText(NAME)))),
                        button("<white>Wróć", (answer, who) -> main(this::back))))));
    }

    private static ActionButton button(String label, DialogActionCallback then) {
        ClickCallback.Options once =
                ClickCallback.Options.builder().uses(1).lifetime(OPEN).build();
        return ActionButton.create(Texts.text(label), null, BUTTON, DialogAction.customClick(then, once));
    }

    /** Answers come from the network; the crews belong to the game. */
    private void main(Runnable then) {
        game.getServer().getScheduler().runTask(game, () -> {
            if (player.isOnline()) {
                then.run();
            }
        });
    }

    private void typed(String text) {
        String name = Objects.requireNonNullElse(text, "");
        game.journal(player)
                .flatMap(journal -> then.apply(journal, name))
                .ifPresent(why -> ask(name, Optional.of(why)));
    }

    private void back() {
        game.trophies().show(player, TabWindow.Tab.ZALOGA);
    }
}
