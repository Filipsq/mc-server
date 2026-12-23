"""The windows of the alchemist (area "menu", indices 33..42 of legendy_gui_menu.py; Java: AlchemistScreen, WareScreen).

The shop: a tile for every ware, the potions (for a while) over the talismans (for good), and ten eggs in the bottom row.
A click on a tile opens the card of the ware: what it does, the five prices in the open, and the buttons. Everything that
changes (prices, levels, balances, the state of the buttons) is written over the window by Java; the numbers here are
mirrored there and in MenuArt.

register(menu) adds the windows and their overlays to the menu module before it builds.
"""
from PIL import Image, ImageDraw

import legendy_gui as G
import legendy_gui_look as L

M = None  # legendy_gui_menu, set by register()

SHOP = 33                                   # MenuArt.ALCHEMIST
CARDS = 34                                  # MenuArt.WARE: the card of ware i is window CARDS + i
RED, VIOLET, GREEN, YELLOW, BLUE, CYAN = "#FF5E62", "#B474FF", "#5BE36B", "#FFC23D", "#4FA8FF", "#38DCE0"
TONE = {RED: ("#7A2A3C", "#FF8A8E"), VIOLET: ("#553088", "#C99BFF"), GREEN: ("#23683C", "#86F092"), YELLOW: ("#7A5620", "#FFD36B"),
        BLUE: ("#23508F", "#86C2FF"), CYAN: ("#16636E", "#6FF0F0")}


class Ware:
    """One ware as the windows show it. Ware.java has the same ones in the same order, with the same numbers."""

    def __init__(self, name, short, color, sign, lines, steps, kind):
        self.name, self.short, self.color, self.sign = name, short, color, sign
        self.lines, self.steps, self.kind = lines, steps, kind

    def picture(self):
        if self.kind == "potion":
            return L.flask(self.color, L.mix(self.color, "#FFFFFF", .55), self.sign)
        return L.medal(self.color, self.sign) if self.kind == "talisman" else nest()


DAY = ("pierwsza", "druga", "trzecia", "czwarta", "piąta")
FOREVER = "działa zawsze, na stałe"
WARES = [
    Ware("Mikstura siły", "Siła", RED, "sword", ("Twoja broń bije mocniej", "+20% przez 3 wyprawy"), DAY, "potion"),
    Ware("Mikstura mocy", "Moc", VIOLET, "paw", ("Pomocnicy biją mocniej", "+20% przez 3 wyprawy"), DAY, "potion"),
    Ware("Mikstura szczęścia", "Szczęście", GREEN, "clover", ("Rzadkie postacie z jajek", "+50% szansy, 10 jajek"), DAY, "potion"),
    Ware("Mikstura bogactwa", "Bogactwo", YELLOW, "gem", ("Kryształy za wygrane", "+50% przez 3 wyprawy"), DAY, "potion"),
    Ware("Talizman siły", "Siła", RED, "sword", ("Twoja broń bije mocniej", FOREVER), ("+5%", "+8%", "+11%", "+13%", "+15%"), "talisman"),
    Ware("Talizman mocy", "Moc", VIOLET, "paw", ("Pomocnicy biją mocniej", FOREVER), ("+5%", "+8%", "+11%", "+13%", "+15%"), "talisman"),
    Ware("Talizman szczęścia", "Szczęście", GREEN, "clover", ("Rzadkie postacie i bronie", FOREVER), ("+10%", "+16%", "+22%", "+26%", "+30%"),
         "talisman"),
    Ware("Talizman zbroi", "Zbroja", BLUE, "shield", ("Większe premie ze zbroi", FOREVER), ("+10%", "+18%", "+25%", "+30%", "+35%"), "talisman"),
    Ware("10 jajek", "10 jajek", CYAN, "egg", ("Otwierasz bez wyprawy", "10 jajek, jakie wybierzesz"), DAY, "eggs"),
]
TILES = [(9, 19), (11, 21), (13, 23), (15, 25), (27, 37), (29, 39), (31, 41), (33, 43), (46, 50)]     # AlchemistScreen.TILES
WHILE, ALWAYS, HISTORY = (17, 26), (35, 44), (51, 52)
STEP, STEPS_LEFT, STEPS_TOP, STEP_HEIGHT = 32, 8, 72.5, 34          # the five prices of a card (WareScreen)
COIN_SLOTS, GEM_SLOTS, WIDE_SLOTS = (46, 49), (50, 52), (46, 52)


def nest():
    """Three eggs side by side."""
    eggs = [L.model(name, 205) for name in ("egg12", "egg0", "egg47")]
    h = 300
    eggs = [e.resize((round(e.width * h * f / e.height), round(h * f)), Image.LANCZOS) for e, f in zip(eggs, (.8, 1, .8))]
    step = round(h * .5)
    out = Image.new("RGBA", (step * 2 + max(e.width for e in eggs) + 20, h), (0, 0, 0, 0))
    for i in (0, 2, 1):
        out.alpha_composite(eggs[i], (step * i + (out.width - 2 * step - eggs[i].width) // 2, h - eggs[i].height))
    return out


# ---- the shop --------------------------------------------------------------------------------------


def _well(image, x0, y0, x1, y1):
    ImageDraw.Draw(image).rounded_rectangle((L.s(x0), L.s(y0), L.s(x1) - 1, L.s(y1) - 1), radius=L.s(2), fill=G.rgb(L.PILL))


def _tile(image, slots, ware):
    """The picture, the name and a dark strip for the price."""
    x0, y0, x1, y1 = L.box_of(*slots)
    tone = TONE[ware.color]
    L.panel(image, (x0, y0, x1, y1), tone[0], L.TILE_LOW, tone[1], 2.6)
    mid = (x0 + x1) / 2
    L.put(image, ware.picture(), (mid, y0 + 9.4), 19, 16.4, tone[1], inside=(x0 + .5, y0 + .5, x1 - .5, y1 - .5))
    L.text(image, (mid, y0 + 21), ware.short, L.fitting(ware.short, x1 - x0 - 2.5, 5.6))
    _well(image, x0 + 1.8, y0 + 25.2, x1 - 1.8, y1 - 1.6)


def _side(image, slots, sign, words, color):
    """The slim plate at the end of a row: how long its wares work."""
    x0, y0, x1, y1 = L.box_of(*slots)
    L.panel(image, (x0, y0, x1, y1), "#1E2F57", L.TILE_LOW, L.HEAD_EDGE, 2.6)
    mid = (x0 + x1) / 2
    L.put(image, sign, (mid, y0 + 9.5), 11, 10)
    for i, word in enumerate(words):
        L.text(image, (mid, y0 + 20.5 + 6.2 * i), word, L.fitting(word, x1 - x0 - 2.6, 4.8), color)


def window_shop():
    image = L.window()
    L.head(image, "Alchemik", "MIKSTURY", L.flask("#5BE36B", "#C9FF9A"), "#A8F59A", "#3E9A5A")
    _balances(image)
    for slots, ware in zip(TILES[:8], WARES):
        _tile(image, slots, ware)
    _side(image, WHILE, L.clock(), ("na", "chwilę"), "#CFE0FF")
    _side(image, ALWAYS, L.forever(), ("na", "stałe"), "#FFD36B")
    L.bar(image, TILES[8], "10 jajek", nest(), TONE[CYAN], 6.2, art=(17, 13.5))
    x1, y0 = L.box_of(*TILES[8])[2], L.box_of(*TILES[8])[1]
    _well(image, x1 - 32, y0 + 2.6, x1 - 2.2, y0 + 14.4)
    L.bar(image, HISTORY, "Zakupy", M.pic_book("#7a4a22"), L.SLATE, 5.2, art=(9.5, 10))
    return image


def _balances(image):
    L.pills(image, [L.coin(), L.crystal()], left=104)


# ---- the card of a ware ----------------------------------------------------------------------------


def window_card(ware):
    def paint():
        image = L.window()
        tone = TONE[ware.color]
        L.head(image, ware.name, {"potion": "NA CHWILĘ", "talisman": "NA STAŁE", "eggs": "OD RAZU"}[ware.kind], ware.picture(), tone[1], ware.color, 7.6)
        _balances(image)
        x0, y0, x1, y1 = L.box_of(9, 26)
        L.panel(image, (x0, y0, x1, y1), "#1E2F57", L.TILE_LOW, L.HEAD_EDGE, 2.6)
        L.put(image, ware.picture(), (26, (y0 + y1) / 2), 32, 29, tone[1], inside=(x0 + .5, y0 + .5, x1 - .5, y1 - .5))
        for i, (line, color) in enumerate(zip(ware.lines, (L.WHITE, tone[1]))):
            L.text(image, (47, y0 + 11 + 13 * i), line, L.fitting(line, 118, 7.4), color, "lm")
        for i, step in enumerate(ware.steps):
            _step(image, STEPS_LEFT + STEP * i, step, ware)
        if ware.kind == "talisman":
            _buy(image, L.box_of(*COIN_SLOTS), "coin", "off")
            _buy(image, L.box_of(*GEM_SLOTS), "gem", "off")
        else:
            _buy(image, L.box_of(*WIDE_SLOTS), "wide", "off")
        return image
    return paint


def _step(image, x, label, ware):
    """One of the five prices: what it buys; Java writes the price under it."""
    box = (x + .75, STEPS_TOP, x + STEP - .75, STEPS_TOP + STEP_HEIGHT)
    L.panel(image, box, "#16244A", "#0E1830", "#34507F", 2.2)
    mid = x + STEP / 2
    if ware.kind == "talisman":
        L.text(image, (mid, STEPS_TOP + 7), label, 7, "#7CF0A0")
    else:
        L.text(image, (mid, STEPS_TOP + 7.2), label, 5)
        L.text(image, (mid, STEPS_TOP + 14), "dziś", 4.6, L.SOFT)


def _buy(image, box, kind, state):
    """A button with a price. off: it cannot be paid; on: it can; ask: it waits for the second click."""
    top, low, edge = {"off": ("#28324C", "#1A2238", "#4E5D80"), "on": ("#1F8A55", "#125238", "#7CF0A0"), "ask": ("#94611A", "#563808", "#FFD36B")}[state]
    x0, y0, x1, y1 = box
    L.panel(image, box, top, low, edge, 2.4, .75)
    mid = (y0 + y1) / 2
    if state == "ask":
        L.text(image, (x0 + 4, y0 + 5.2), "Na pewno? Kliknij jeszcze raz" if kind == "wide" else "Na pewno?", 5, "#FFF1C4", "lm")
        L.text(image, (x0 + 4, y0 + 11.8), "zostanie Ci" if kind == "wide" else "zostanie", 4.8, "#FFF1C4", "lm")
        return
    pale = L.WHITE if state == "on" else L.SOFT
    if kind == "wide":
        L.text(image, (x0 + 6, mid + .3), "Kup za", 6.4, pale, "lm")
        x0 += 31
    L.put(image, L.crystal() if kind == "gem" else L.coin(), (x0 + 8, mid), 11, 10.5)


def register(menu):
    global M
    M = menu
    menu.WINDOWS[SHOP] = window_shop
    for i, ware in enumerate(WARES):
        menu.WINDOWS[CARDS + i] = window_card(ware)
