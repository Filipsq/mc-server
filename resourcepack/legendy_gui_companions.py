"""The window "Ustawienia kompanów" (area "team", window 6; Java: CompanionSettingsScreen).

Row by row: how large the player's companions are, how the player sees them, whom of the others, their effects, four
switches, and the door, "Przywróć" and the cross. The window shows every choice as not made and every switch as off; what
is chosen is drawn over it by Java (one glyph per button, in the order of CompanionChoice).

Preview: python3 legendy_gui_companions.py <file.png>
"""
import sys

from PIL import Image, ImageDraw

import legendy_gui as G
import legendy_gui_duo as duo
import legendy_gui_look as L

INDEX = 6                   # CompanionSettingsScreen.WINDOW
CHOSEN = 0xE500             # + number of the button, counted through all rows
TOP, HIGH = 7, 10           # a button in its row, below the words

# (row, words on the left, words on the right, ((first column, columns, name), ...))
CHOICES = (
    (0, "Rozmiar", "widzą go wszyscy", ((0, 3, "Małe"), (3, 3, "Standardowe"), (6, 3, "Duże"))),
    (1, "Twoi kompani", "jak widzisz ich Ty", ((0, 2, "Dynamiczni"), (2, 2, "Zawsze pełni"),
                                               (4, 3, "Przy umiejętnościach"), (7, 2, "Ukryci"))),
    (2, "Inni gracze", "w duecie; też na pasku, slot 6", ((0, 3, "Z kompanami"), (3, 3, "Sami gracze"), (6, 3, "Ukryci"))),
    (3, "Efekty kompanów", "efekty broni: okno Broń", ((0, 3, "Niskie"), (3, 3, "Średnie"), (6, 3, "Wysokie"))),
)
# (first column, words, off, on)
SWITCHES = ((0, "Obrys Shiny", "Wyłączony", "Włączony"), (2, "Animacje", "Wyłączone", "Włączone"),
            (5, "Efekty u bossa", "Pełne", "Mniejsze"), (7, "Ochrona kamery", "Wyłączona", "Włączona"))
SWITCH_ROW = 4
RESET = (48, 50)


def _button(image, x, y, width, name, on, tone):
    """A button of the segmented rows with its left upper corner at (x, y)."""
    look = ((L.mix(L.HELPERS[0], "#FFFFFF", .06), L.mix(L.HELPERS[0], L.TILE_LOW, .45), L.HELPERS[1]) if tone == "choice"
            else ("#1F7A4C", "#17423A", "#64E99B")) if on else ("#1B2A50", "#142040", "#304775")
    L.panel(image, (x, y, x + width, y + HIGH), *look, 2.2)
    mark = 5 if on else 0
    size = L.fitting(name, width - 5 - mark, 5.2, 3.4)
    middle = x + width / 2 + mark / 2
    L.text(image, (middle, y + HIGH / 2 + .2), name, size, L.WHITE if on else "#A9B9DD")
    if on:
        left = middle - L.width_of(name, size) / 2 - 4.8
        points = [(left, y + 5.2), (left + 1.3, y + 6.6), (left + 3.6, y + 3.6)]
        ImageDraw.Draw(image).line([(L.s(a), L.s(b)) for a, b in points], fill=G.rgb("#A8FFC9"), width=L.s(.9), joint="curve")


def _all():
    """Every button: (row, first column, columns, name when off, name when on, tone)."""
    for row, _, _, options in CHOICES:
        for column, columns, name in options:
            yield row, column, columns, name, name, "choice"
    for column, _, off, on in SWITCHES:
        yield SWITCH_ROW, column, 2, off, on, "switch"


def window(base):
    """``base``: the window of the companions with its title bar (legendy_gui_squad.base)."""
    image = base("Ustawienia kompanów", duo.gear())
    for row in range(5):
        _, y = G.slot_xy(row * 9)
        L.panel(image, (5, y + .2, 171, y + 17.6), "#111D3B", "#0D1730", "#22345F", 2.6)
    for row, title, note, _ in CHOICES:
        _, y = G.slot_xy(row * 9)
        L.text(image, (9, y + 3.9), title, 4.6, "#FFD873", "lm")
        L.text(image, (167, y + 3.9), note, 4, "#9FB3DA", "rm")
    for column, title, _, _ in SWITCHES:
        x, y = G.slot_xy(SWITCH_ROW * 9 + column)
        L.text(image, (x + 18, y + 3.9), title, L.fitting(title, 35, 4.6), "#FFD873")
    for row, column, columns, off, _, tone in _all():
        x, y = G.slot_xy(row * 9 + column)
        _button(image, x + 1, y + TOP, columns * 18 - 2, off, False, tone)
    duo.button(image, *RESET, "Przywróć", L.SLATE, None, 5.8)
    return image


def overlays():
    """The chosen look of every button."""
    for k, (row, column, columns, _, on, tone) in enumerate(_all()):
        image = Image.new("RGBA", (L.s(columns * 18 - 2), L.s(HIGH)), (0, 0, 0, 0))
        _button(image, 0, 0, columns * 18 - 2, on, True, tone)
        image.putpixel((image.width - 1, 0), (0, 0, 0, 1))
        G.glyph("team", CHOSEN + k, f"companions_{k}", image, HIGH, 13 - (G.slot_xy(row * 9)[1] + TOP))


def preview(path, chosen=(1, 3, 7, 11, 13, 14, 15, 16)):
    import legendy_gui_squad
    image = window(legendy_gui_squad.base)
    for k, (row, column, columns, _, on, tone) in enumerate(_all()):
        if k in chosen:
            x, y = G.slot_xy(row * 9 + column)
            _button(image, x + 1, y + TOP, columns * 18 - 2, on, True, tone)
    for slot, icon in ((45, "back"), (53, "close")):
        x, y = G.slot_xy(slot)
        picture = G.nav_icon(icon).resize((G.s(16), G.s(16)), Image.LANCZOS)
        image.alpha_composite(picture, (G.s(x + 1), G.s(y + 1)))
    image.save(path)


if __name__ == "__main__":
    preview(sys.argv[1])
