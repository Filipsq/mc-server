"""The windows of playing in two (area "menu", indices 43..46 of legendy_gui_menu.py; Java: DuoScreen).

43 the lists: tabs in row 0, four people in rows 1..4, the buttons of the window in row 5
44 who may invite the player: a switch in rows 1..3
45 the two who play together and what they can do
46 how it all works

Everything that changes is written over the window by Java: names and places as text (GuildCanvas), the tabs, the button
at the end of a row and the switches as overlays of this file.

register(menu) adds the windows and their overlays to the menu module before it builds. The look (plates, colours,
sparkles) is that of legendy_gui_look.py.
"""
import math

from PIL import Image, ImageDraw

import legendy_gui_look as L

M = None  # legendy_gui_menu, set by register()

LIST, SETTINGS, PAIR, HELP = 43, 44, 45, 46                 # MenuArt.DUO_*
FIRST_CHAR = 0xE220                                         # MenuArt.DUO
ACCENT = L.DUO[1]
GREEN, AMBER, BLUE = ("#1F7A4C", "#64E99B"), ("#7A5A1C", "#F6C453"), ("#146A94", "#64D8FF")
GREY, RED = ("#28324C", "#4E5C7C"), ("#7A2636", "#FF7C86")
MUTED = "#A9B9DD"

# Rows 1..4: the plate of a button is 52 (small ones 16) x 16 in the last three slots (the slot before them).
BUTTON, SMALL, SWITCH = (52, 16), (16, 16), (34, 14)
BUTTON_X, SMALL_X, SWITCH_X = 116, 98, 134                  # MenuArt.DUO_*_X
# name: first slot of row 0, slots; the order of DuoScreen.Tab.
TABS = {"friends": (0, 2, "Znajomi"), "players": (2, 2, "Gracze"), "invites": (4, 3, "Zaproszenia"), "help": (7, 2, "Pomoc"),
        "pair": (0, 3, "Twój duet")}


def s(v):
    return L.s(v)


def row_y(row):
    return 17 + 18 * row


# ---- small pictures --------------------------------------------------------------------------------


def _person(d, u, x, y, k, color):
    """Head and shoulders, ``k`` times the size, standing at x, y (middle of the head)."""
    d.ellipse(((x - 15 * k) * u, (y - 15 * k) * u, (x + 15 * k) * u, (y + 15 * k) * u), fill=color)
    d.rounded_rectangle(((x - 25 * k) * u, (y + 19 * k) * u, (x + 25 * k) * u, (y + 62 * k) * u), radius=20 * k * u, fill=color)
    d.rectangle(((x - 26 * k) * u, (y + 44 * k) * u, (x + 26 * k) * u, (y + 64 * k) * u), fill=(0, 0, 0, 0))


def pic_person(color="#FFFFFF", sign=None):
    def paint(d, u):
        _person(d, u, 42 if sign else 50, 30, 1.25, color)
        if sign:
            d.rounded_rectangle((70 * u, 38 * u, 114 * u, 52 * u), radius=4 * u, fill=color)
            d.rounded_rectangle((85 * u, 23 * u, 99 * u, 67 * u), radius=4 * u, fill=color)
    return L._drawing(120 if sign else 100, 100, paint)


def pic_people(color="#FFFFFF", back="#B9C9F0"):
    def paint(d, u):
        _person(d, u, 86, 26, 1, back)
        _person(d, u, 44, 34, 1.15, color)
    return L._drawing(126, 100, paint)


def heart(color="#FF7FB0", light="#FFD0E2"):
    def paint(d, u):
        def shape(cx, cy, k):
            points = []
            for i in range(80):
                t = i * math.pi / 40
                points.append(((cx + k * 16 * math.sin(t) ** 3) * u,
                               (cy - k * (13 * math.cos(t) - 5 * math.cos(2 * t) - 2 * math.cos(3 * t) - math.cos(4 * t))) * u))
            return points
        d.polygon(shape(50, 47, 2.9), fill=color)
        d.ellipse((22 * u, 20 * u, 40 * u, 38 * u), fill=light)
    return L._drawing(100, 100, paint)


def letter(color="#FFFFFF", line="#1D6A44"):
    def paint(d, u):
        d.rounded_rectangle((4 * u, 18 * u, 126 * u, 92 * u), radius=9 * u, fill=color)
        d.line([(x * u, y * u) for x, y in ((14, 30), (65, 64), (116, 30))], fill=line, width=round(8 * u), joint="curve")
    return L._drawing(130, 100, paint)


def cross(color="#FFFFFF"):
    def paint(d, u):
        for a, b in (((18, 18), (82, 82)), ((82, 18), (18, 82))):
            d.line((a[0] * u, a[1] * u, b[0] * u, b[1] * u), fill=color, width=round(20 * u))
    return L._drawing(100, 100, paint)


def arrow(color="#FFFFFF"):
    def paint(d, u):
        d.rounded_rectangle((4 * u, 40 * u, 60 * u, 62 * u), radius=6 * u, fill=color)
        L.poly(d, u, ((50, 14), (98, 51), (50, 88)), color)
    return L._drawing(100, 100, paint)


def gear(color="#DCE6FF"):
    def paint(d, u):
        for i in range(8):
            a = i * math.pi / 4
            points = [(50 + r * math.cos(a + t), 50 + r * math.sin(a + t)) for r, t in ((30, -.32), (48, -.2), (48, .2), (30, .32))]
            L.poly(d, u, points, color)
        d.ellipse((16 * u, 16 * u, 84 * u, 84 * u), fill=color)
        d.ellipse((35 * u, 35 * u, 65 * u, 65 * u), fill="#24345C")
    return L._drawing(100, 100, paint)


def globe():
    def paint(d, u):
        d.ellipse((4 * u, 4 * u, 96 * u, 96 * u), fill="#4FB4FF")
        L.poly(d, u, ((20, 26), (44, 12), (54, 24), (40, 40), (46, 52), (30, 62), (14, 46)), "#6BE08A")
        L.poly(d, u, ((60, 44), (84, 34), (92, 52), (80, 78), (64, 70), (54, 56)), "#6BE08A")
        d.arc((9 * u, 9 * u, 91 * u, 91 * u), 195, 275, fill="#E4F6FF", width=round(6 * u))
    return L._drawing(100, 100, paint)


def door():
    def paint(d, u):
        d.rounded_rectangle((14 * u, 4 * u, 86 * u, 97 * u), radius=5 * u, fill="#7C4B22")
        d.rectangle((24 * u, 13 * u, 76 * u, 97 * u), fill="#1B2A52")
        L.poly(d, u, ((24, 13), (60, 24), (60, 97), (24, 97)), "#E0964A")
        L.poly(d, u, ((24, 13), (60, 24), (60, 30), (24, 20)), "#FFC27A")
        d.ellipse((48 * u, 56 * u, 56 * u, 64 * u), fill="#FFE79A")
    return L._drawing(100, 100, paint)


def glass():
    """A magnifying glass."""
    def paint(d, u):
        d.line((58 * u, 58 * u, 92 * u, 92 * u), fill="#E0964A", width=round(17 * u))
        d.ellipse((5 * u, 5 * u, 71 * u, 71 * u), fill="#F1F5FF")
        d.ellipse((16 * u, 16 * u, 60 * u, 60 * u), fill="#4FA8E8")
        d.arc((21 * u, 21 * u, 55 * u, 55 * u), 180, 270, fill="#FFFFFF", width=round(6 * u))
    return L._drawing(100, 100, paint)


def trade_sign():
    def paint(d, u):
        for flip, color in ((1, "#64E99B"), (-1, "#64D8FF")):
            points = [(8, 20), (66, 20), (66, 6), (94, 30), (66, 54), (66, 40), (8, 40)]
            L.poly(d, u, [(x if flip > 0 else 100 - x, y if flip > 0 else 100 - y) for x, y in points], color)
    return L._drawing(100, 100, paint)


_emblem = None


def emblem():
    """The two companions of the tile in the main menu."""
    global _emblem
    if _emblem is None:
        _emblem = L.pair(L.model("h17"), L.model("h16"))
    return _emblem


# ---- windows ---------------------------------------------------------------------------------------


def base(title, tabs=True):
    """The window with its slim bar; Java writes a line at the right end of the bar."""
    image = L.window()
    top, low, edge = (L.mix(c, L.DUO[0], t) for c, t in ((L.HEAD, .5), (L.HEAD_LOW, .25), (L.HEAD_EDGE, .6)))
    L.panel(image, (4, 3.5, L.G.W - 4, 16.5), top, low, edge, 2.8)
    L.put(image, emblem(), (17, 10), 19, 12)
    L.text(image, (29.5, 10.3), title, 7.6, L.WHITE, "lm")
    if tabs:
        L.panel(image, (6.5, 17.2, 169.5, 34.8), "#0C1630", "#0C1630", "#1E2E54", 2.6)
    return image


def button(image, first, last, words, tone, picture=None, size=5.6, art=(10, 10)):
    if picture is None:
        x0, y0, x1, y1 = L.box_of(first, last)
        L.panel(image, (x0, y0, x1, y1), tone[0], L.mix(tone[0], L.TILE_LOW, .55), tone[1], 2.4)
        L.text(image, ((x0 + x1) / 2, (y0 + y1) / 2 + .3), words, L.fitting(words, x1 - x0 - 4, size))
    else:
        L.bar(image, (first, last), words, picture, tone, size, art=art)


def settings_button(image):
    button(image, 49, 51, "Ustawienia", L.SLATE, gear(), 5.4, (9.5, 9.5))


def window_list():
    image = base("Duet")
    L.panel(image, (6.5, 35.6, 169.5, 106.6), "#17264A", "#101B36", "#34507F", 2.8)
    d = ImageDraw.Draw(image)
    for row in (2, 3, 4):
        y = row_y(row)
        d.line((s(10), s(y), s(166), s(y)), fill=L.G.rgb("#2C4270"), width=2)
    settings_button(image)
    button(image, 52, 52, "", L.SLATE)
    x0, y0, x1, y1 = L.box_of(52, 52)
    L.put(image, glass(), ((x0 + x1) / 2, (y0 + y1) / 2), 10.5, 10.5)
    return image


SWITCHES = ((heart, "Zaproszenia od znajomych", "osoby z Twojej listy znajomych"),
            (globe, "Zaproszenia od innych graczy", "wszyscy spoza listy znajomych"),
            (door, "Znajomi wchodzą bez pytania", "gdy stoisz sam w Koloseum"))


def window_settings():
    image = base("Kto może Cię zaprosić?", tabs=False)
    L.text(image, (88, 26.4), "Kliknij, aby włączyć albo wyłączyć", 5.2, MUTED)
    for i, (picture, title, under) in enumerate(SWITCHES):
        y = row_y(i + 1)
        L.panel(image, (6.75, y + .6, 169.25, y + 17.4), "#1D2D56", "#131F3D", "#3A5689", 2.6)
        L.put(image, picture(), (16.5, y + 9), 11.5, 11.5)
        L.text(image, (26, y + 6), title, L.fitting(title, 104, 6), L.WHITE, "lm")
        L.text(image, (26, y + 12.9), under, 4.6, MUTED, "lm")
    y = row_y(4)
    L.panel(image, (6.75, y + .6, 169.25, y + 17.4), "#142340", "#0F1A32", "#263A64", 2.6)
    L.text(image, (88, y + 6), "Działa wszędzie: w Legendach, w hubie i w innych grach.", 4.7, L.SOFT)
    L.text(image, (88, y + 12.7), "Wyłączone zaproszenia w ogóle do Ciebie nie dochodzą.", 4.7, L.SOFT)
    return image


def window_pair():
    image = base("Duet")
    L.panel(image, (6.5, 35.6, 169.5, 70.6), L.mix(L.DUO[0], "#17264A", .35), "#131D3A", ACCENT, 2.8)
    for x, y, r in ((12, 41, 1.4), (164, 42, 1.3), (30, 64, 1.1), (146, 65, 1.2), (72, 40, 1), (104, 64, 1)):
        L.spark(image, x, y, r, ACCENT, 210)
    L.put(image, heart(), (88, 45), 15, 15, glow="#FF7FB0")
    d = ImageDraw.Draw(image)
    for x0, x1 in ((64, 78), (98, 112)):
        d.line((s(x0), s(44.5), s(x1), s(44.5)), fill=L.G.rgb(ACCENT, 150), width=3)
    for x, edge in ((52, "#20D6C7"), (124, ACCENT)):        # the heads: DuoScreen.MY_HEAD, OTHER_HEAD
        L.panel(image, (x - 10, 37, x + 10, 54), "#0E1730", "#0A1024", edge, 2.4)
    button(image, 27, 29, "Mapa lochów", L.MAP, L.gate(), 5, (11, 11))
    button(image, 30, 32, "Wymiana", L.TEAL, trade_sign(), 5.4, (9, 9))
    x0, y0, x1, y1 = L.box_of(36, 44)
    L.panel(image, (x0, y0, x1, y1), RED[0], L.mix(RED[0], L.TILE_LOW, .55), RED[1], 2.4)
    L.text(image, (88, y0 + 6), "Zakończ duet", 6.4)
    L.text(image, (88, y0 + 12.4), "wracasz do swojego Koloseum, partner zostaje", 4.5, "#FFC9CE")
    settings_button(image)
    return image


STEPS = (("Kliknij „Zaproś”", "przy znajomym albo graczu z serwera."),
         ("Drugi gracz klika „Dołącz”", "na czacie albo w tym oknie. Ma 2 minuty."),
         ("Wybierzcie loch na mapie", "Oboje musicie go mieć. Wrogowie: +60% HP."),
         ("Nagrody dostaje każdy z Was", "Powalony? Partner kuca obok i ratuje."))


def window_help():
    image = base("Duet")
    for i, (title, under) in enumerate(STEPS):
        y = row_y(i + 1)
        L.panel(image, (6.75, y + .6, 169.25, y + 17.4), "#1D2D56", "#131F3D", "#3A5689", 2.6)
        d = ImageDraw.Draw(image)
        d.ellipse((s(10), s(y + 2.8), s(22.4), s(y + 15.2)), fill=L.G.rgb(L.DUO[0]), outline=L.G.rgb(ACCENT), width=3)
        L.text(image, (16.2, y + 9.3), str(i + 1), 7.4)
        L.text(image, (27, y + 6), title, 6, L.WHITE, "lm")
        L.text(image, (27, y + 12.9), under, 4.8, MUTED, "lm")
    settings_button(image)
    return image


# ---- overlays --------------------------------------------------------------------------------------


def _strip(size):
    return Image.new("RGBA", (s(size[0]), s(size[1])), (0, 0, 0, 0))


def overlay_button(words, tone, picture=None, color=L.WHITE, size=5.8):
    def paint():
        image = _strip(BUTTON)
        L.panel(image, (0, 0) + BUTTON, tone[0], L.mix(tone[0], L.TILE_LOW, .5), tone[1], 2.6)
        if picture is None:
            L.text(image, (BUTTON[0] / 2, 8.3), words, L.fitting(words, BUTTON[0] - 5, size), color)
        else:
            wide = L.width_of(words, size)
            left = (BUTTON[0] - wide - 11) / 2
            L.put(image, picture(), (left + 4.5, 8), 9, 8)
            L.text(image, (left + 11, 8.3), words, size, color, "lm")
        M._force_width(image)
        return image
    return paint


def overlay_small(tone, picture, size=9):
    def paint():
        image = _strip(SMALL)
        L.panel(image, (0, 0) + SMALL, tone[0], L.mix(tone[0], L.TILE_LOW, .5), tone[1], 2.6)
        L.put(image, picture(), (8, 8), size, size)
        M._force_width(image)
        return image
    return paint


def overlay_heart():
    """In place of the small button: the player is a friend."""
    image = _strip(SMALL)
    L.put(image, heart(), (8, 8.4), 8.5, 8.5)
    M._force_width(image)
    return image


def overlay_tab(name, active):
    first, slots, words = TABS[name]
    width = 18 * slots - 2

    def paint():
        image = _strip((width, 16))
        if active:
            L.panel(image, (0, 0, width, 16), L.mix(L.DUO[0], "#FFFFFF", .06), L.mix(L.DUO[0], L.TILE_LOW, .45), ACCENT, 2.4)
        else:
            L.panel(image, (0, 0, width, 16), "#1B2A50", "#142040", "#304775", 2.4)
        L.text(image, (width / 2, 8.3), words, L.fitting(words, width - 4, 5.4), L.WHITE if active else MUTED)
        M._force_width(image)
        return image
    return paint


def overlay_switch(on):
    def paint():
        image = _strip(SWITCH)
        w, h = SWITCH
        tone = GREEN if on else ("#3A2A3C", "#8A6A80")
        L.panel(image, (0, 0, w, h), tone[0], tone[0], tone[1], h / 2)
        d = ImageDraw.Draw(image)
        x = w - h / 2 if on else h / 2
        d.ellipse((s(x - 5), s(h / 2 - 5), s(x + 5), s(h / 2 + 5)), fill=L.G.rgb("#F1F5FF" if on else "#C9BCC8"))
        L.text(image, (13 if on else w - 12.6, h / 2 + .3), "TAK" if on else "NIE", 5.4, L.WHITE if on else "#E3D3DF")
        M._force_width(image)
        return image
    return paint


def overlay_badge():
    """The red circle behind the number of invitations on the tab."""
    image = _strip((8, 8))
    ImageDraw.Draw(image).ellipse((0, 0, s(8) - 1, s(8) - 1), fill=L.G.rgb("#E8364C"), outline=L.G.rgb("#FFC2C8"), width=2)
    return image


def overlay_befriend():
    return overlay_button("Do znajomych", GREEN, size=5.6)()


def overlay_befriended():
    return overlay_button("Znajomi", L.DUO, heart)()


STATES = {                                                  # the order of DuoState
    "invite": overlay_button("Zaproś", GREEN, letter),
    "sent": overlay_button("Wysłane", AMBER, L.clock),
    "join": overlay_button("Dołącz", BLUE, arrow),
    "fighting": overlay_button("Na wyprawie", GREY, color=MUTED, size=5.2),
    "taken": overlay_button("Ma duet", GREY, color=MUTED, size=5.2),
    "closed": overlay_button("Nie przyjmuje", GREY, color=MUTED, size=5.2),
    "offline": overlay_button("Offline", ("#1A2440", "#33415F"), color="#7F8DB0", size=5.2),
}


def register(menu):
    """Characters from FIRST_CHAR on, in the order MenuArt counts them."""
    global M
    M = menu
    menu.WINDOWS.update({LIST: window_list, SETTINGS: window_settings, PAIR: window_pair, HELP: window_help})
    char = FIRST_CHAR

    def add(name, painter, top):
        nonlocal char
        menu.OVERLAY["duo_" + name] = char
        menu.OVERLAYS["duo_" + name] = (painter, top)
        char += 1
    for state, painter in STATES.items():
        for row in range(1, 5):
            add(f"{state}_{row}", painter, row_y(row) + 1)
    for name, painter in (("add", overlay_small(GREEN, lambda: pic_person(sign=True), 10)), ("refuse", overlay_small(RED, cross, 7)),
                          ("friend", overlay_heart)):
        for row in range(1, 5):
            add(f"{name}_{row}", painter, row_y(row) + 1)
    for on in (False, True):
        for row in range(1, 4):
            add(f"switch_{'on' if on else 'off'}_{row}", overlay_switch(on), row_y(row) + 2)
    for name in TABS:
        for active in (False, True):
            add(f"tab_{name}" + ("_on" if active else ""), overlay_tab(name, active), 18)
    add("badge", overlay_badge, 16)
    add("befriend", overlay_befriend, row_y(3) + 1)
    add("befriended", overlay_befriended, row_y(3) + 1)
    assert char <= FIRST_CHAR + 0x40, hex(char)
