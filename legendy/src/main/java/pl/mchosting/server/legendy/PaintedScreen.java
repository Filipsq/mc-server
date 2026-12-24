package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import java.util.function.IntConsumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.Sound;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.MenuArt.Align;
import pl.mchosting.server.legendy.SquadArt.Canvas;
import pl.mchosting.server.legendy.SquadArt.Digits;

/**
 * Base of the windows whose names, numbers and buttons are pictures laid over the painted window ({@link Pictures}).
 * They share their last row: the door goes one step back, the arrows turn pages, the cross closes the window.
 */
abstract class PaintedScreen extends MenuScreen {
    /** Where the door leads and what it is called there. */
    record Way(String where, Runnable open) {}

    /** The strip under the cards or tiles, and the large button in the middle of the last row. */
    static final int[] STRIP = rect(36, 44), WIDE = rect(46, 52);

    final Way out;

    PaintedScreen(Menus menus, Member member, Way out) {
        super(menus, member);
        this.out = out;
    }

    /** What the window is called: for players without the resource pack, and at the doors that lead back to it. */
    abstract String name();

    /** The number of the painted window in the area "team" of legendy_gui.py. */
    abstract int window();

    /** Looks up what the window is about to show; the first thing whenever it opens. */
    void read() {}

    /** Draws names, numbers and lit buttons over the window. */
    abstract void draw(Canvas canvas);

    @Override
    final Component title() {
        read();
        Canvas canvas = new Canvas(window());
        draw(canvas);
        return canvas.build(player, name());
    }

    /** The way back to this window, as it was left. */
    final Way here() {
        return new Way(name(), this::open);
    }

    /** The door and the cross. */
    final void doors() {
        back(out.where(), out.open());
        close();
    }

    /** The slots of the tile in row {@code row} of the window. */
    static int[] tile(int row, int column) {
        int first = 9 * row + 3 * column;
        return rect(first, first + 2);
    }

    /** "3 / 12" between the arrows. */
    static void pages(Canvas canvas, int page, int pages) {
        canvas.number(Digits.PAGE, page + 1 + " / " + pages, 61, Align.CENTER, SquadArt.PALE);
    }

    /** The two arrows; pale where there is no further page. */
    final void pages(int page, int pages, IntConsumer turn) {
        arrow(46, "previous", "Poprzednia strona", page > 0 ? () -> turn.accept(page - 1) : null);
        arrow(49, "next", "Następna strona", page + 1 < pages ? () -> turn.accept(page + 1) : null);
    }

    private void arrow(int slot, String icon, String name, Runnable action) {
        if (action == null && !player.hasResourcePack()) return;
        put(
                slot,
                item(action != null ? Material.ARROW : Material.GRAY_DYE)
                        .name((action != null ? TURQUOISE : MUTED) + name)
                        .model(player, "common", action != null ? icon : icon + "_off")
                        .build(),
                action);
    }

    final void turned() {
        player.playSound(player, Sound.ITEM_BOOK_PAGE_TURN, .7f, 1);
        open();
    }

    /** What the large button does. */
    final void wide(Material material, String name, String line, Runnable action) {
        Builder b = item(material).name(name);
        if (line != null) b.line(line);
        if (action != null) b.action("Kliknij", "potwierdź");
        area(WIDE, b.hidden(player).build(), action);
    }
}
