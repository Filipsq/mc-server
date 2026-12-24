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
PACKS = ("pierwsze", "drugie", "trzecie", "czwarte", "piąte")
FOREVER = "działa zawsze, na stałe"
WARES = [
    Ware("Mikstura siły", "Siła", RED, "sword", ("Twoja broń bije mocniej", "+20% przez 3 wyprawy"), DAY, "potion"),
    Ware("Mikstura mocy", "Moc", VIOLET, "paw", ("Pomocnicy biją mocniej", "+20% przez 3 wyprawy"), DAY, "potion"),
    Ware("Mikstura szczęścia", "Szczęście", GREEN, "clover", ("Więcej rzadkich postaci", "+50% szansy, 10 jajek"), DAY, "potion"),
    Ware("Mikstura bogactwa", "Bogactwo", YELLOW, "gem", ("Więcej kryształów", "+50% przez 3 wyprawy"), DAY, "potion"),
    Ware("Talizman siły", "Siła", RED, "sword", ("Twoja broń bije mocniej", FOREVER), ("+5%", "+8%", "+11%", "+13%", "+15%"), "talisman"),
    Ware("Talizman mocy", "Moc", VIOLET, "paw", ("Pomocnicy biją mocniej", FOREVER), ("+5%", "+8%", "+11%", "+13%", "+15%"), "talisman"),
    Ware("Talizman szczęścia", "Szczęście", GREEN, "clover", ("Więcej rzadkich postaci i broni", FOREVER), ("+10%", "+16%", "+22%", "+26%", "+30%"),
         "talisman"),
    Ware("Talizman zbroi", "Zbroja", BLUE, "shield", ("Większe bonusy ze zbroi", FOREVER), ("+10%", "+18%", "+25%", "+30%", "+35%"), "talisman"),
    Ware("10 jajek", "10 jajek", CYAN, "egg", ("Otwierasz bez kryształów", "10 jajek, jakie wybierzesz"), PACKS, "eggs"),
]
TILES = [(9, 19), (11, 21), (13, 23), (15, 25), (27, 37), (29, 39), (31, 41), (33, 43), (46, 50)]     # AlchemistScreen.TILES
WHILE, ALWAYS, HISTORY = (17, 26), (35, 44), (51, 52)
STEP, STEPS_LEFT, STEPS_TOP, STEP_HEIGHT = 32, 8, 72.5, 34          # the five prices of a card (WareScreen)
COIN_SLOTS, GEM_SLOTS, WIDE_SLOTS = (46, 49), (50, 52), (46, 52)


def nest():
    """Three eggs side by side."""
    eggs = [L.model(name, 205) for name in ("egg20", "egg40", "egg18")]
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


def _balances(image, plus=True):
    """What the player has. The mcoins stand below, over the slots of row 0, because the bar has none higher up: a click on
    them leads to the shop with mcoins (TopUp), and the ``plus`` says so."""
    L.pills(image, [L.crystal(), L.coin()], left=104)
    if not plus:
        return
    x0, y0, x1, y1 = 157.2, 21.5, 167.8, 30.8
    L.panel(image, (x0, y0, x1, y1), "#27A864", "#157A45", "#8CF5AF", 2)
    d, x, y = ImageDraw.Draw(image), (x0 + x1) / 2, (y0 + y1) / 2
    for across, down in ((2.7, .75), (.75, 2.7)):
        d.rectangle([M.s(v) for v in (x - across, y - down, x + across, y + down)], fill=G.rgb(L.WHITE))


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


def _buy(image, box, kind, state, word=True):
    """A button with a price. off: it cannot be paid; on: it can; ask: it waits for the second click, with a ``word``
    before the number of what is left."""
    top, low, edge = {"off": ("#28324C", "#1A2238", "#4E5D80"), "on": ("#1F8A55", "#125238", "#7CF0A0"), "ask": ("#94611A", "#563808", "#FFD36B")}[state]
    x0, y0, x1, y1 = box
    L.panel(image, box, top, low, edge, 2.4, .75)
    mid = (y0 + y1) / 2
    if state == "ask":
        L.text(image, (x0 + 4, y0 + 5.2), "Na pewno? Kliknij jeszcze raz" if kind == "wide" else "Na pewno?", 5, "#FFF1C4", "lm")
        if word:
            L.text(image, (x0 + 4, y0 + 11.8), "zostanie Ci" if kind == "wide" else "zostanie", 4.8, "#FFF1C4", "lm")
        return
    pale = L.WHITE if state == "on" else L.SOFT
    if kind == "wide":
        L.text(image, (x0 + 6, mid + .3), "Kup za", 6.4, pale, "lm")
        x0 += 31
    L.put(image, L.crystal() if kind == "gem" else L.coin(), (x0 + 8, mid), 11, 10.5)


# ---- what Java lays over the windows ------------------------------------------------------------------


def _cut(box, paint):
    """What ``paint`` draws on an empty window, cut out along whole GUI pixels: a glyph that covers the same place."""
    image = Image.new("RGBA", (L.s(G.W), L.s(G.H)), (0, 0, 0, 0))
    paint(image)
    image = image.crop(tuple(L.s(v) for v in box))
    M._force_width(image)
    return image


def _badge(image, x0, y0, x1, y1):
    L.panel(image, (x0, y0, x1, y1), "#1F8A55", "#125238", "#7CF0A0", 2.2)


def _note(image, first, words, color):
    """In place of the price of a tile."""
    x0, _, x1, y1 = L.box_of(*first)
    L.text(image, ((x0 + x1) / 2, y1 - 5.4), words, 5.4, color)


def _step_done(image):
    box = (STEPS_LEFT + .75, STEPS_TOP, STEPS_LEFT + STEP - .75, STEPS_TOP + STEP_HEIGHT)
    L.panel(image, box, "#17583A", "#0E2F28", "#7CF0A0", 2.2)
    d = ImageDraw.Draw(image)
    # The label under it stays readable: the plate has a window over it.
    d.rounded_rectangle([L.s(v) for v in (box[0] + 1, box[1] + 1, box[2] - 1, box[1] + 16.5)], radius=L.s(1.4), fill=(0, 0, 0, 0))
    d.line([(L.s(STEPS_LEFT + a), L.s(STEPS_TOP + b)) for a, b in ((10.5, 24.5), (14.8, 29), (22, 19.5))], fill=G.rgb("#7CF0A0"),
           width=L.s(2.4), joint="curve")


def _step_next(image):
    ImageDraw.Draw(image).rounded_rectangle([L.s(v) for v in (STEPS_LEFT + .5, STEPS_TOP - .25, STEPS_LEFT + STEP - .5, STEPS_TOP + STEP_HEIGHT + .25)],
                                            radius=L.s(2.4), outline=G.rgb("#FFD36B"), width=L.s(1.4))


def _strip(words, color, top, edge):
    """Over the buttons of a card when there is nothing more to buy."""
    def paint(image):
        box = L.box_of(*WIDE_SLOTS)
        L.panel(image, box, top, L.TILE_LOW, edge, 2.4, .75)
        L.text(image, ((box[0] + box[2]) / 2, (box[1] + box[3]) / 2 + .3), words, 6, color)
    return paint


ROW5 = (107, 125)
# name: (character, box in whole GUI pixels, painter). MenuArt has the characters and the widths of the boxes.
PIECES = {
    "shop_coin0": (0xE1E8, (0, 61, 7, 69), lambda image: L.put(image, L.coin(), (3.5, 65), 6.4, 6.4, shadow=False)),
    "shop_coin1": (0xE1E9, (0, 97, 7, 105), lambda image: L.put(image, L.coin(), (3.5, 101), 6.4, 6.4, shadow=False)),
    "shop_coin2": (0xE1EA, (0, 112, 9, 121), lambda image: L.put(image, L.coin(), (4.5, 116.5), 8, 8, shadow=False)),
    "shop_badge0": (0xE1EB, (0, 42, 13, 51), lambda image: _badge(image, .5, 42.5, 12.5, 51)),
    "shop_badge1": (0xE1EC, (0, 78, 13, 87), lambda image: _badge(image, .5, 78.5, 12.5, 87)),
    "shop_sold0": (0xE1ED, (7, 60, 43, 70), lambda image: _note(image, TILES[0], "jutro", L.SOFT)),
    "shop_max1": (0xE1EE, (7, 96, 43, 106), lambda image: _note(image, TILES[4], "MAX", "#7CF0A0")),
    "shop_sold2": (0xE1EF, (81, 108, 113, 124), lambda image: L.text(image, (97, 116.3), "jutro", 5.6, L.SOFT)),
    "step_done": (0xE1F0, (STEPS_LEFT, 72, STEPS_LEFT + STEP, 107), _step_done),
    "step_next": (0xE1F1, (STEPS_LEFT, 72, STEPS_LEFT + STEP, 107), _step_next),
    **{f"buy_{kind}_{state}": (0xE1F2 + 2 * i + j, (first, ROW5[0], last, ROW5[1]),
                               lambda image, slots=slots, kind=kind, state=state: _buy(image, L.box_of(*slots), kind, state))
       for i, (kind, slots, first, last) in enumerate((("coin", COIN_SLOTS, 25, 97), ("gem", GEM_SLOTS, 97, 151), ("wide", WIDE_SLOTS, 25, 151)))
       for j, state in enumerate(("on", "ask"))},
    "card_max": (0xE1F8, (25, ROW5[0], 151, ROW5[1]), _strip("Masz najwyższy poziom", "#C9FFD8", "#17583A", "#7CF0A0")),
    "card_sold": (0xE1F9, (25, ROW5[0], 151, ROW5[1]), _strip("Na dziś to wszystko, wróć jutro", L.SOFT, "#28324C", "#4E5D80")),
    "buy_gem_long": (0xE1FB, (97, ROW5[0], 151, ROW5[1]), lambda image: _buy(image, L.box_of(*GEM_SLOTS), "gem", "ask", word=False)),
    "card_badge": (0xE1FA, (0, 60, 18, 69), lambda image: _badge(image, .5, 60.5, 17.5, 69)),
}


# ---- previews: numbers as Java writes them ------------------------------------------------------------


GOLD, ICE, POOR = "#FFE38A", "#8DE9FF", "#FF6464"


def _purse(image, mcoins=650, gems=12345, plus=True):
    M.draw_digits(image, str(gems), 165, 0, ICE, "right")
    M.draw_digits(image, str(mcoins), 154 if plus else 165, 1, "#F6C453", "right")
    M.item(image, 45, G.nav_icon("back"))
    M.item(image, 53, G.nav_icon("close"))


def _shop_fill(image, prices=(20, 60, None, 20, 300, 100, 100, None), left=(0, 2, 7, 0, 1, 0, 0, 5), eggs=20):
    for i, (price, amount) in enumerate(zip(prices, left)):
        row, x0 = i // 4, 7 + i % 4 * 36
        if amount:
            M.overlay(image, f"shop_badge{row}", x0 + 22)
            M.draw_small(image, str(amount), x0 + 29, 6 if row else 4, "#FFFFFF")
        if price is None:
            M.overlay(image, "shop_max1" if row else "shop_sold0", x0)
            continue
        width = 5 * len(str(price)) - 1
        x = x0 + (36 - width - 8) // 2
        M.draw_small(image, str(price), x, 7 if row else 5, GOLD, "left")
        M.overlay(image, f"shop_coin{row}", x + width + 1)
    M.draw_digits(image, str(eggs), 100, 6, GOLD, "right")
    M.overlay(image, "shop_coin2", 102)
    _purse(image)


def _card_fill(ware, step, prices, gems=None, state="on", left=0, purse=650):
    def fill(image):
        for k in range(5):
            x = STEPS_LEFT + STEP * k
            if k < step:
                M.overlay(image, "step_done", x)
                continue
            if k == step:
                M.overlay(image, "step_next", x)
            M.draw_small(image, str(prices[k]), x + 16, 11 if gems else 3, GOLD)
            if gems:
                M.draw_small(image, str(gems[k]), x + 16, 7, ICE)
        if left:
            M.overlay(image, "card_badge", 9)
            M.draw_small(image, f"x{left}", 18, 5, "#FFFFFF")
        if step == 5:
            M.overlay(image, "card_max" if gems else "card_sold", 25)
        elif gems:
            coin = "off" if purse < prices[step] else state
            if coin != "off":
                M.overlay(image, f"buy_coin_{coin}", 25)
            if coin == "ask":
                M.draw_small(image, str(purse - prices[step]), 92, 10, "#FFFFFF", "right")
            else:
                M.draw_digits(image, str(prices[step]), 44, 6, POOR if coin == "off" else GOLD)
            M.overlay(image, "buy_gem_on", 97)
            M.draw_digits(image, str(gems[step]), 114, 6, "#BDF3FF")
        else:
            M.overlay(image, f"buy_wide_{state}", 25)
            if state == "ask":
                M.draw_small(image, str(purse - prices[step]), 146, 10, "#FFFFFF", "right")
            else:
                M.draw_digits(image, str(prices[step]), 74, 6, GOLD)
        _purse(image, purse)
    return fill


DAILY, LEVELS, CRYSTALS = (20, 60, 180, 540, 1600), (100, 300, 900, 2000, 4000), (3000, 12000, 35000, 65000, 99000)
SHOTS = [  # (window, name, fill)
    (SHOP, "alchemist", _shop_fill),
    (CARDS, "ware_strength", _card_fill(0, 0, DAILY)),
    (CARDS, "ware_strength_ask", _card_fill(0, 1, DAILY, state="ask", left=5)),
    (CARDS + 1, "ware_power_sold", _card_fill(1, 5, DAILY, left=15)),
    (CARDS + 4, "ware_talisman", _card_fill(4, 1, LEVELS, CRYSTALS)),
    (CARDS + 5, "ware_talisman_ask", _card_fill(5, 1, LEVELS, CRYSTALS, state="ask")),
    (CARDS + 6, "ware_talisman_poor", _card_fill(6, 2, LEVELS, CRYSTALS)),
    (CARDS + 7, "ware_talisman_max", _card_fill(7, 5, LEVELS, CRYSTALS)),
    (CARDS + 8, "ware_eggs", _card_fill(8, 0, DAILY, left=10)),
]


def register(menu):
    global M
    M = menu
    menu.WINDOWS[SHOP] = window_shop
    for i, ware in enumerate(WARES):
        menu.WINDOWS[CARDS + i] = window_card(ware)
    for name, (char, box, paint) in PIECES.items():
        menu.OVERLAY[name] = char
        menu.OVERLAYS[name] = (lambda box=box, paint=paint: _cut(box, paint), box[1])
