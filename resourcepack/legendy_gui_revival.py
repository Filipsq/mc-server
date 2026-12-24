"""The window of a fallen party (area "menu", index 47 of legendy_gui_menu.py; Java: RevivalScreen).

Rise for mcoins or end the run (Fiq 2026-12-24). The five prices of the day stand in the open, like on the cards of the
alchemist, whose steps and balances this window shares; the clock with the seconds that are left is an item in the middle.

register(menu) adds the window and its overlays to the menu module before it builds; the alchemist goes first.
"""
import math

import legendy_gui as G
import legendy_gui_alchemist as A
import legendy_gui_look as L

M = None  # legendy_gui_menu, set by register()

WINDOW = 47                                 # MenuArt.REVIVAL
ABOUT, LEAVE, CLOCK, RISE = (9, 26), (45, 48), (49, 49), (50, 53)
BOX = (97, A.ROW5[0], 169, A.ROW5[1])       # RevivalScreen.RISE_X, MenuArt.RISE_WIDTH
ROSE, FLAME = "#FF6B7A", "#FFB14A"


def heart():
    """A heart on golden wings."""
    def feather(d, u, side, turn, long, wide, color):
        """A leaf from the shoulder of the wing outwards; ``turn`` in degrees over the horizon."""
        c, n = math.cos(math.radians(turn)), math.sin(math.radians(turn))
        edge = [(t / 10 * long, wide * math.sin(math.pi * (t / 10) ** .62)) for t in range(11)]
        points = edge + [(x, -y) for x, y in reversed(edge)]
        L.poly(d, u, [(100 + side * (16 + x * c - y * n), 62 - x * n - y * c) for x, y in points], color)

    def paint(d, u):
        for side in (-1, 1):
            for turn, long, color in ((44, 92, "#D9791F"), (28, 90, "#F0A030"), (12, 82, "#FFC23D"), (-5, 70, "#FFD36B"), (-23, 56, "#FFE79A")):
                feather(d, u, side, turn, long + 3, 11.5, "#8A4412")
                feather(d, u, side, turn, long, 9, color)

        def shape(cx, cy, r):
            out = []
            for i in range(72):
                a = i * math.pi / 36
                out.append((cx + r * math.sin(a) ** 3, cy - r * (13 * math.cos(a) - 5 * math.cos(2 * a) - 2 * math.cos(3 * a) - math.cos(4 * a)) / 16))
            return out
        L.poly(d, u, shape(100, 55, 45), "#7A1430")
        L.poly(d, u, shape(100, 54, 39), "#E8304F")
        L.poly(d, u, shape(98, 50, 30), "#FF6B7A")
        d.ellipse((76 * u, 28 * u, 92 * u, 42 * u), fill="#FFD6DC")
    return L._drawing(200, 108, paint)


def door():
    """The open door of every "back" button of the game."""
    return G.nav_icon("back")


def window_revival():
    image = L.window()
    L.head(image, "Odrodzenie", "DRUŻYNA PADŁA", heart(), "#FFB9C0", "#C22744", 7.6)
    A._balances(image, plus=False)
    x0, y0, x1, y1 = L.box_of(*ABOUT)
    L.panel(image, (x0, y0, x1, y1), "#4A1E38", L.TILE_LOW, "#C9566B", 2.6)
    L.put(image, heart(), (29, (y0 + y1) / 2), 38, 27, FLAME, inside=(x0 + .5, y0 + .5, x1 - .5, y1 - .5))
    for i, (line, color) in enumerate((("Cała drużyna wstaje", L.WHITE), ("z pełnym życiem i walczy dalej", "#FFD36B"))):
        L.text(image, (53, y0 + 11 + 13 * i), line, L.fitting(line, 112, 7.4), color, "lm")
    for i, step in enumerate(A.PACKS):
        A._step(image, A.STEPS_LEFT + A.STEP * i, step, A.WARES[-1])
    L.bar(image, LEAVE, "Zakończ", door(), ("#2B3C66", "#7F97C8"), 6.4, art=(14, 13))
    x0, y0, x1, y1 = L.box_of(*CLOCK)
    A._well(image, x0 - .25, y0, x1 + .25, y1)
    _rise(image, "off")
    return image


def _rise(image, state):
    """The button that pays. off: too few mcoins; on: enough; ask: it waits for the second click; sold: five times today."""
    x0, y0, x1, y1 = box = L.box_of(*RISE)
    if state == "ask":
        A._buy(image, box, "coin", "ask")
        return
    top, low, edge = ("#1F8A55", "#125238", "#7CF0A0") if state == "on" else ("#28324C", "#1A2238", "#4E5D80")
    L.panel(image, box, top, low, edge, 2.4, .75)
    mid = (y0 + y1) / 2
    if state == "sold":
        L.text(image, ((x0 + x1) / 2, mid + .3), "Wróć jutro", 6.4, L.SOFT)
        return
    L.text(image, (x0 + 4, mid + .3), "Wstań", 6.4, L.WHITE if state == "on" else L.SOFT, "lm")
    L.put(image, L.coin(), (x0 + 35, mid), 11, 10.5)


# name: (character, painter); all of them cover the button. MenuArt has the characters.
PIECES = {"rise_on": (0xE1FC, "on"), "rise_ask": (0xE1FD, "ask"), "rise_sold": (0xE1FE, "sold")}


# ---- previews: numbers as Java writes them ------------------------------------------------------------


def _fill(step, state, purse, seconds=17):
    def fill(image):
        for k in range(5):
            x = A.STEPS_LEFT + A.STEP * k
            if k < step:
                M.overlay(image, "step_done", x)
                continue
            if k == step:
                M.overlay(image, "step_next", x)
            M.draw_small(image, str(A.DAILY[k]), x + 16, 3, A.GOLD)
        if state != "off":
            M.overlay(image, "rise_" + state, BOX[0])
        if state == "ask":
            M.draw_small(image, str(purse - A.DAILY[step]), 164, 10, "#FFFFFF", "right")
        elif state != "sold":
            M.draw_digits(image, str(A.DAILY[step]), 140, 6, A.POOR if state == "off" else A.GOLD)
        M.draw_digits(image, "12345", 165, 0, A.ICE, "right")
        M.draw_digits(image, str(purse), 165, 1, "#F6C453", "right")
        M.item(image, CLOCK[0], L.clock().resize((L.s(12), L.s(12))))
        M.draw_small(image, str(seconds), 97, 10, "#FFFFFF", "right")
    return fill


SHOTS = [
    (WINDOW, "revival", _fill(0, "on", 650)),
    (WINDOW, "revival_ask", _fill(1, "ask", 630, 12)),
    (WINDOW, "revival_poor", _fill(2, "off", 95, 9)),
    (WINDOW, "revival_sold", _fill(5, "sold", 4000, 4)),
]


def register(menu):
    global M
    M = menu
    menu.WINDOWS[WINDOW] = window_revival
    for name, (char, state) in PIECES.items():
        menu.OVERLAY[name] = char
        menu.OVERLAYS[name] = (lambda state=state: A._cut(BOX, lambda image: _rise(image, state)), BOX[1])
