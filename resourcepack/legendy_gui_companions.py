"""The window "Ustawienia kompanów" (area "team", index 6 of legendy_gui_team.py; Java: CompanionSettingsScreen).

Row by row: how large the player's companions are, how the player sees them, those of others, their effects, four
switches, and the door, "Przywróć" and the cross. The window shows every choice as not made and every switch as off; what
is chosen is drawn over it by Java (OVERLAYS, one glyph per button, in the order of CompanionSettingsScreen).

Preview: python3 legendy_gui_companions.py <file.png>
"""
import sys

from PIL import Image, ImageDraw

INDEX = 6                   # CompanionSettingsScreen.WINDOW
CHOSEN = 0xE500             # + number of the button, counted through all rows
TOP, HIGH = 7, 10           # a button in its row, below the words

# (row, words on the left, words on the right, ((first column, columns, name), ...))
CHOICES = (
    (0, "ROZMIAR", "widzą go wszyscy", ((0, 3, "Małe"), (3, 3, "Standardowe"), (6, 3, "Duże"))),
    (1, "TWOI KOMPANI", "jak widzisz ich Ty", ((0, 2, "Dynamiczni"), (2, 2, "Zawsze pełni"),
                                               (4, 3, "Przy umiejętnościach"), (7, 2, "Ukryci"))),
    (2, "KOMPANI INNYCH GRACZY", "gdy gracie w duecie", ((0, 4, "Widoczni"), (5, 4, "Ukryci"))),
    (3, "EFEKTY KOMPANÓW", "broń zmienisz w Zbrojowni", ((0, 3, "Niskie"), (3, 3, "Średnie"), (6, 3, "Wysokie"))),
)
# (first column, words, off, on)
SWITCHES = ((0, "OBRYS SHINY", "Wyłączony", "Włączony"), (2, "ANIMACJE", "Wyłączone", "Włączone"),
            (5, "EFEKTY U BOSSA", "Pełne", "Mniejsze"), (7, "OCHRONA KAMERY", "Wyłączona", "Włączona"))
SWITCH_ROW = 4
RESET = (48, 3)


def _button(team, d, x, y, width, name, on, tone):
    """A button of the segmented rows with its left upper corner at (x, y)."""
    G = team.G
    fill, edge, color = (("#1E6B5E", G.TURQUOISE, G.TEXT) if tone == "choice" else ("#1D5A3A", G.SUCCESS, G.TEXT)) if on \
        else ("#13293F", "#2C4766", G.MUTED)
    team._rr(d, (x, y, x + width, y + HIGH), 2.5, fill=team._c(fill), outline=team._c(edge), width=G.SCALE)
    mark = 5 if on else 0
    size = 5
    while size > 3.4 and d.textlength(name, font=G.font(size)) > G.s(width - 5 - mark):
        size -= .1
    middle = x + width / 2 + mark / 2
    G.text(d, (middle, y + HIGH / 2 + .1), name, size, color, shadow=False)
    if on:
        left = middle - d.textlength(name, font=G.font(size)) / G.SCALE / 2 - 4.6
        points = [(left, y + 5.2), (left + 1.3, y + 6.6), (left + 3.6, y + 3.6)]
        d.line([(G.s(a), G.s(b)) for a, b in points], fill=team._c(G.SUCCESS), width=G.s(.9), joint="curve")


def _all():
    """Every button: (row, first column, columns, name when off, name when on, tone)."""
    for row, _, _, options in CHOICES:
        for column, columns, name in options:
            yield row, column, columns, name, name, "choice"
    for column, _, off, on in SWITCHES:
        yield SWITCH_ROW, column, 2, off, on, "switch"


def window(team):
    G = team.G
    image = G.canvas()
    team.header2(image, "USTAWIENIA KOMPANÓW")
    d = ImageDraw.Draw(image)
    for row in range(5):
        _, y = team.slot_xy(row * 9)
        team._rr(d, (4, y - .5, 172, y + 17.8), 3, fill=team._c("#0E2236"), outline=team._c("#22385A"), width=2)
    for row, title, note, _ in CHOICES:
        _, y = team.slot_xy(row * 9)
        G.text(d, (9, y + 3.7), title, 4.2, G.GOLD, anchor="lm", shadow=False)
        G.text(d, (167, y + 3.7), note, 3.8, G.MUTED, anchor="rm", shadow=False)
    for column, title, _, _ in SWITCHES:
        x, y = team.slot_xy(SWITCH_ROW * 9 + column)
        size = 4.2
        while d.textlength(title, font=G.font(size)) > G.s(35):
            size -= .1
        G.text(d, (x + 18, y + 3.7), title, size, G.GOLD, shadow=False)
    for row, column, columns, off, _, tone in _all():
        x, y = team.slot_xy(row * 9 + column)
        _button(team, d, x + 1, y + TOP, columns * 18 - 2, off, False, tone)
    for slot in (45, 53):
        G.well(d, *team.slot_xy(slot), fill=G.PANEL, outline="#2C4766")
    team.plate_text(d, RESET[0], RESET[1], "PRZYWRÓĆ", G.TEXT)
    return image


def overlays(team):
    """The chosen look of every button."""
    G = team.G
    for k, (row, column, columns, _, on, tone) in enumerate(_all()):
        image = Image.new("RGBA", (G.s(columns * 18 - 2), G.s(HIGH)), (0, 0, 0, 0))
        _button(team, ImageDraw.Draw(image), 0, 0, columns * 18 - 2, on, True, tone)
        top = team.slot_xy(row * 9)[1] + TOP
        G.glyph(team.AREA, CHOSEN + k, f"companions_{k}", team._mark(image), HIGH, 13 - top)


def gear(team):
    """The button that leads here: a gear."""
    import math
    G = team.G
    k, n = 4, 32 * 4
    image = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    for i in range(8):
        a = i * math.pi / 4
        c, s = math.cos(a), math.sin(a)
        points = [(r * c - side * s, r * s + side * c) for r, side in ((8, -3.2), (13.6, -2.3), (13.6, 2.3), (8, 3.2))]
        d.polygon([((16 + x) * k, (16 + y) * k) for x, y in points], fill=team._c(G.GOLD))
    d.ellipse((6 * k, 6 * k, 26 * k, 26 * k), fill=team._c(G.GOLD))
    d.ellipse((8.5 * k, 8.5 * k, 23.5 * k, 23.5 * k), fill=team._c("#D9A23A"))
    d.ellipse((11.5 * k, 11.5 * k, 20.5 * k, 20.5 * k), fill=team._c(G.BG_DEEP))
    return image.resize((32, 32), Image.LANCZOS)


def preview(path, chosen=(1, 3, 7, 10, 12, 13, 14, 15)):
    import legendy_gui
    import legendy_gui_team as team
    team.G = legendy_gui
    image = window(team)
    for k, (row, column, columns, _, on, tone) in enumerate(_all()):
        if k in chosen:
            x, y = team.slot_xy(row * 9 + column)
            _button(team, ImageDraw.Draw(image), x + 1, y + TOP, columns * 18 - 2, on, True, tone)
    for slot, icon in ((45, "back"), (53, "close")):
        x, y = team.slot_xy(slot)
        picture = legendy_gui.nav_icon(icon).resize((legendy_gui.s(16), legendy_gui.s(16)), Image.LANCZOS)
        image.alpha_composite(picture, (legendy_gui.s(x + 1), legendy_gui.s(y + 1)))
    image.save(path)


if __name__ == "__main__":
    preview(sys.argv[1])
