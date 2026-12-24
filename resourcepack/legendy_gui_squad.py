"""The windows of the player's companions (area "team" of legendy_gui.py) and everything that is laid over them, the font
``mchosting:legendy_druzyna`` (Java: SquadArt and the screens it names). The look is that of legendy_gui_look.py.

Windows: 0 the team, 1 three cards (a proposed team, whom to replace), 2 one companion, 3 the collection, 4 the album,
5 two cards (a swap, a trade), 7 the bonuses. (6 are the settings, legendy_gui_companions.py.)

Names, numbers and buttons are pictures too: every sheet of SHEETS is one picture, a column of equally large cells. The
characters are given out from FIRST on, sheet after sheet; a sheet that is needed at more heights gets all its characters
again for each of them. SquadArt counts them in the same order (SquadFontTest compares the two).

Preview of the windows and of all sheets: python3 legendy_gui_squad.py <folder>
"""
import math
import os
import re
import sys

from PIL import Image, ImageDraw, ImageFilter

import legendy_gui as G
import legendy_gui_companions
import legendy_gui_duo as duo
import legendy_gui_look as L
import legendy_portraits

FONT, FIRST, PART = "legendy_druzyna", 0xE000, 64
TEAM, THREE, CARD, COLLECTION, ALBUM, TWO, BONUSES = 0, 1, 2, 3, 4, 5, 7
SOURCE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "legendy", "src", "main", "java", "pl", "mchosting",
                      "server", "legendy")

GREEN, GREY, RED, AMBER, TEAL = duo.GREEN, duo.GREY, duo.RED, duo.AMBER, L.TEAL
GAIN, LOSS, GOLD, MUTED, PALE, DIM = "#64E99B", "#FF8C94", "#FFD873", "#B9C8EE", "#A9B9DD", "#8C99B8"
PLATE, PLATE_EDGE = ("#24366A", "#121C38"), "#46609A"
STRIP, STRIP_NEW, STRIP_LOST = (("#1B2B50", "#121D38", "#34507F"), ("#1A4B38", "#12281F", GAIN), ("#4B1F2C", "#281420", LOSS))

ELEMENTS = ("fire", "wind", "water", "storm", "ice", "shadow")          # the order of Affinity
ELEMENT_NAMES = ("Ogień", "Wiatr", "Woda", "Piorun", "Lód", "Cień")
GLOW = ("#FF9A5A", "#7DF2D0", "#58C8FF", "#FFDE5A", "#A5E4FF", "#B898FF")
# The nine bonuses: six of three companions with one element, three of two elements (Affinity, Affinity.Pair).
# name, its elements, short words, a sentence
BONDS = (
    ("Pożoga", (0,), "podpala wrogów", "Trzej kompani z ogniem podpalają wrogów."),
    ("Podmuch", (1,), "energia do ULT", "Trzej kompani z wiatrem szybciej ładują ULT."),
    ("Fala", (2,), "leczy drużynę", "Trzej kompani z wodą leczą całą drużynę."),
    ("Napięcie", (3,), "podwójny cios", "Trzej kompani z piorunem trafiają podwójnie."),
    ("Szron", (4,), "dłuższy mróz", "Trzej kompani z lodem mrożą wrogów na dłużej."),
    ("Echo", (5,), "dodatkowy cios", "Trzej kompani z cieniem dają dodatkowy cios."),
    ("Ogniste tornado", (0, 1), "wielki wybuch", "Ogień i wiatr razem robią wielki wybuch."),
    ("Łańcuch burzy", (2, 3), "mocny cios", "Woda i piorun razem bardzo mocno biją."),
    ("Mroźna otchłań", (4, 5), "mróz i osłona", "Lód i cień razem mrożą i dają osłonę."),
)
SHORT_BOND = {"Ogniste tornado": "Tornado", "Łańcuch burzy": "Łańcuch", "Mroźna otchłań": "Otchłań"}


def s(v):
    return L.s(v)


def box_of(first, last):
    return L.box_of(first, last)


# ---- names (read from the plugin, so that there is one list of them) ----------------------------------------------------


def _strings(text):
    return re.findall(r'"([^"]*)"', text)


def _roster():
    """(first line, second line, short name) of every companion, and the lines of all skills."""
    with open(os.path.join(SOURCE, "Roster.java"), encoding="utf-8") as f:
        roster = f.read()
    with open(os.path.join(SOURCE, "Ultimate.java"), encoding="utf-8") as f:
        ultimate = re.findall(r'^    [A-Z_]+\(\s*"([^"]*)",\s*"([^"]*)",\s*"([^"]*)",\s*"([^"]*)"', f.read(), re.M)
    part = lambda start, end: _strings(roster[roster.index(start):roster.index(end)])
    original = part("ORIGINAL =", "static final String[] RANKS")
    classes, regions = part("String[] classes", "String[] titles"), part("String[] titles", "for (int id = GROUP")
    assert len(original) == len(classes) == 15 and len(regions) == 10 and len(ultimate) == 15
    base, bonus = part("BASE =", "static final int GROUP"), part("BONUS =", "static {")
    skills = [tuple(line.split(" • ")) for line in base + bonus]
    return original, classes, regions, ultimate, skills


ORIGINAL, CLASSES, REGIONS, ULTIMATE, SKILLS = _roster()
# What a small tile calls the first fifteen, whose names are not made of a kind and a region.
SHORT = ("Strażnik", "Druid", "Mag", "Iskra", "Łowca Burz", "Kruk", "Opiekunka", "Duch", "Córka Słońca", "Władca Gromu", "Feniks",
         "Cesarz", "Królowa", "Demon", "Bóg Czasu")
CAVE = {"Smok Wawelski i jego jaskinia": "Smok Wawelski"}


def _two(name):
    first, _, second = name.partition(" ")
    return first, second


def _ultimate_lines(name, title):
    # Two who fight as one: each on a line.
    first, both, second = name.partition(" i ")
    return (first, "i " + second) if both else (name, CAVE.get(title, title))


# First and second line on a card: the kinds or names, then what follows them. NAME_ROWS in SquadArt.
FIRST_LINES = list(CLASSES) + [_two(n)[0] for n in ORIGINAL] + [_ultimate_lines(u[0], u[1])[0] for u in ULTIMATE]
SECOND_LINES = list(REGIONS) + [_two(n)[1] for n in ORIGINAL] + [_ultimate_lines(u[0], u[1])[1] for u in ULTIMATE]
SHORT_NAMES = list(CLASSES) + list(SHORT) + [_ultimate_lines(u[0], u[1])[0] for u in ULTIMATE]
FULL_NAMES = list(ORIGINAL) + [f"{c} {r}" for r in REGIONS for c in CLASSES] + [u[0] for u in ULTIMATE]
RANKS = ("Zwykły", "Niepospolity", "Rzadki", "Epicki", "Legendarny", "Mityczny", "Sekretny", "Ultimate")
AREAS = ("Zielona Dolina", "Złote Wydmy", "Kraina Lodu", "Koralowa Rafa", "Grzybowy Las", "Kuźnia Magmy", "Bambusowy Gaj",
         "Kryształowe Groty", "Wyspy Burz", "Astralne Ruiny")            # Atlas.REGIONS
TITLES = ("Kolekcja", "Kogo bierzesz?", "Którą kopię dajesz?", "Najlepszy skład", "Skład z bonusem", "Za kogo?", "Zamiana",
          "Wymiana w duecie", "Klasyczni kompani") + AREAS + ("Kompani Ultimate",)


# ---- small pictures -----------------------------------------------------------------------------------------------------


def _curve(points, steps=14):
    """A closed smooth outline through the points."""
    out, n = [], len(points)
    for i in range(n):
        a, b, c, d = (points[(i + k - 1) % n] for k in range(4))
        for j in range(steps):
            t = j / steps
            out.append(tuple(.5 * (2 * b[k] + (c[k] - a[k]) * t + (2 * a[k] - 5 * b[k] + 4 * c[k] - d[k]) * t * t
                                   + (3 * b[k] - a[k] - 3 * c[k] + d[k]) * t ** 3) for k in (0, 1)))
    return out


def _fire(d, u):
    L.poly(d, u, _curve([(52, 2), (64, 26), (84, 44), (86, 70), (68, 92), (46, 97), (24, 88), (13, 66), (22, 44), (34, 34),
                         (38, 18)]), "#FF7A2A")
    L.poly(d, u, _curve([(52, 34), (66, 56), (70, 74), (58, 91), (44, 94), (31, 84), (29, 68), (40, 56)]), "#FFC23D")
    L.poly(d, u, _curve([(50, 60), (58, 76), (52, 90), (42, 89), (39, 76)]), "#FFF1B0")


def _wind(d, u):
    color, wide = "#7DF2D0", round(9 * u)
    for y, end in ((30, 62), (52, 78), (74, 56)):
        d.line((8 * u, y * u, end * u, y * u), fill=color, width=wide)
        d.ellipse((4 * u, (y - 4.5) * u, 13 * u, (y + 4.5) * u), fill=color)
    d.arc((49 * u, 4 * u, 75 * u, 34.5 * u), 160, 450, fill=color, width=wide)
    d.arc((64 * u, 28 * u, 92 * u, 56.5 * u), 170, 450, fill=color, width=wide)
    d.arc((44 * u, 69.5 * u, 68 * u, 96 * u), -90, 180, fill=color, width=wide)


def _water(d, u):
    L.poly(d, u, _curve([(50, 2), (68, 34), (82, 58), (80, 80), (64, 95), (50, 98), (36, 95), (20, 80), (18, 58), (32, 34)]),
           "#38B6F2")
    L.poly(d, u, _curve([(50, 12), (42, 40), (30, 60), (31, 78), (40, 88), (36, 70), (44, 48)]), "#A9E8FF")


def _storm(d, u):
    L.poly(d, u, ((60, 2), (18, 56), (44, 56), (34, 98), (82, 38), (54, 38)), "#FFD83A")
    L.poly(d, u, ((60, 2), (18, 56), (32, 56), (56, 14)), "#FFF3A6")


def _ice(d, u):
    color = "#A5E4FF"
    for i in range(6):
        a = i * math.pi / 3 + math.pi / 6
        x, y = 50 + 46 * math.cos(a), 50 + 46 * math.sin(a)
        d.line((50 * u, 50 * u, x * u, y * u), fill=color, width=round(9 * u))
        bx, by = 50 + 26 * math.cos(a), 50 + 26 * math.sin(a)
        for turn in (.62, -.62):
            d.line((bx * u, by * u, (bx + 17 * math.cos(a + turn)) * u, (by + 17 * math.sin(a + turn)) * u), fill=color,
                   width=round(7.5 * u))
        d.ellipse(((x - 4.5) * u, (y - 4.5) * u, (x + 4.5) * u, (y + 4.5) * u), fill=color)
    d.ellipse((40 * u, 40 * u, 60 * u, 60 * u), fill="#E9FBFF")


def _shadow(d, u):
    d.ellipse((8 * u, 6 * u, 94 * u, 92 * u), fill="#9A6BFF")
    d.chord((8 * u, 6 * u, 94 * u, 92 * u), 110, 290, fill="#B898FF")
    d.ellipse((34 * u, -4 * u, 108 * u, 70 * u), fill=(0, 0, 0, 0))
    L.poly(d, u, [(70 + (15 if i % 2 == 0 else 4) * math.cos(i * math.pi / 4),
                   38 + (15 if i % 2 == 0 else 4) * math.sin(i * math.pi / 4)) for i in range(8)], "#E9DCFF")


def sign(element):
    """The sign of an element (its number)."""
    return L._drawing(100, 100, (_fire, _wind, _water, _storm, _ice, _shadow)[element])


def book():
    """The album of companions."""
    def paint(d, u):
        d.rounded_rectangle((6 * u, 8 * u, 94 * u, 92 * u), radius=8 * u, fill="#2A6FD6")
        d.rounded_rectangle((14 * u, 8 * u, 94 * u, 92 * u), radius=8 * u, fill="#4C9BFF")
        d.rectangle((14 * u, 8 * u, 22 * u, 92 * u), fill="#2A6FD6")
        d.rounded_rectangle((32 * u, 18 * u, 84 * u, 82 * u), radius=5 * u, fill="#EAF4FF")
    image = L._drawing(100, 100, paint)
    image.alpha_composite(L.emblem("paw", 46, "#2A6FD6"), (35, 27))
    return image


def up_arrow(color="#FFC846", light="#FFE79A"):
    def paint(d, u):
        L.poly(d, u, ((50, 4), (94, 52), (68, 52), (68, 96), (32, 96), (32, 52), (6, 52)), color)
        L.poly(d, u, ((50, 4), (50, 96), (32, 96), (32, 52), (6, 52)), light)
    return L._drawing(100, 100, paint)


def egg():
    def paint(d, u):
        d.ellipse((16 * u, 4 * u, 84 * u, 96 * u), fill="#2B7FA0")
        d.ellipse((20 * u, 8 * u, 80 * u, 92 * u), fill="#55C8E8")
        d.ellipse((30 * u, 16 * u, 52 * u, 46 * u), fill="#A9ECFF")
        for x, y, r in ((58, 36, 7), (38, 62, 8), (64, 66, 9), (50, 82, 5)):
            d.ellipse(((x - r) * u, (y - r) * u, (x + r) * u, (y + r) * u), fill="#2B7FA0")
    return L._drawing(100, 100, paint)


_emblem = None


def emblem():
    """Two companions, for the title bar."""
    global _emblem
    if _emblem is None:
        _emblem = L.pair(L.model("h20"), L.model("h36"))
    return _emblem


def tick(image, x, y, r=3):
    d = ImageDraw.Draw(image)
    d.ellipse((s(x - r), s(y - r), s(x + r), s(y + r)), fill=L.G.rgb("#1F7A4C"), outline=L.G.rgb("#A8FFC9"), width=2)
    d.line([(s(x + a * r), s(y + b * r)) for a, b in ((-.5, .02), (-.12, .42), (.52, -.38))], fill=L.G.rgb(L.WHITE), width=s(.75),
           joint="curve")


def ink(image, xy, value, size, color=L.WHITE, anchor="mm"):
    """Words on a picture without a ground: the colour stays clean at the soft edges of the letters."""
    font = G.font(size)
    for step, tone in ((G.SCALE, "#050A18"), (0, color)):
        mask = Image.new("L", image.size)
        ImageDraw.Draw(mask).text((s(xy[0]) + step, s(xy[1]) + step), value, font=font, anchor=anchor, fill=255)
        layer = Image.new("RGBA", image.size, G.rgb(tone))
        layer.putalpha(mask)
        image.alpha_composite(layer)


def button(image, box, words, tone, size=5.8, color=L.WHITE):
    x0, y0, x1, y1 = box
    L.panel(image, box, tone[0], L.mix(tone[0], L.TILE_LOW, .55), tone[1], 2.4)
    L.text(image, ((x0 + x1) / 2, (y0 + y1) / 2 + .3), words, L.fitting(words, x1 - x0 - 4, size), color)


# ---- windows ------------------------------------------------------------------------------------------------------------

CARD_BOX = box_of(0, 29)                    # the first of three cards: columns 0..2, rows 0..3
STEP = 54                                   # to the next one
CX = (CARD_BOX[0] + CARD_BOX[2]) / 2
Y0 = CARD_BOX[1]                            # upper edge of the cards
STRIP_BOX = box_of(36, 44)
TITLE_Y = 10.4


def base(title=None, picture=None):
    """The window with its title bar."""
    image = L.window()
    top, low, edge = (L.mix(c, L.HELPERS[0], t) for c, t in ((L.HEAD, .55), (L.HEAD_LOW, .3), (L.HEAD_EDGE, .6)))
    L.panel(image, (4, 3.5, G.W - 4, 16.5), top, low, edge, 2.8)
    if picture is not None:
        L.put(image, picture, (17, 10), 19, 12)
    if title:
        L.text(image, (29.5, TITLE_Y), title, 7.6, L.WHITE, "lm")
    return image


def _card(image, column, edge=PLATE_EDGE):
    x0, y0, x1, y1 = CARD_BOX
    L.panel(image, (x0 + column * STEP, y0, x1 + column * STEP, y1), *PLATE, edge, 3)


def _strip(image, tone=STRIP):
    L.panel(image, STRIP_BOX, *tone, 2.6)


def window_team():
    image = base("Twoja drużyna", emblem())
    for column in range(3):
        _card(image, column)
    _strip(image)
    duo.button(image, 46, 48, "Kolekcja", L.SLATE, book(), 5.6, (10, 10))
    duo.button(image, 49, 51, "Najlepsi", AMBER, L.crown(), 5.6, (11, 10))
    duo.button(image, 52, 52, "", L.SLATE)
    x0, y0, x1, y1 = box_of(52, 52)
    L.put(image, duo.gear(), ((x0 + x1) / 2, (y0 + y1) / 2), 10, 10)
    return image


def window_three():
    image = base(None, L.crown())
    for column in range(3):
        _card(image, column)
    _strip(image)
    return image


def window_two():
    image = base(None, emblem())
    _card(image, 0)
    _card(image, 2)
    _strip(image)
    return image


def window_card():
    image = base()
    for column, edge in ((0, "#3E568C"), (1, "#5D7FBF"), (2, "#3E568C")):
        x0, y0, x1, y1 = CARD_BOX
        L.panel(image, (x0 + column * STEP, y0, x1 + column * STEP, y1), "#22335F", "#121C38", edge, 3)
    L.text(image, (CX, Y0 + 5.4), "Ulepszenie", 5.4, "#C9D6F5")
    right = CX + 2 * STEP
    L.text(image, (right, Y0 + 5.4), "Żywioł", 5.4, "#C9D6F5")
    ImageDraw.Draw(image).line((s(right - 22), s(Y0 + 41), s(right + 22), s(Y0 + 41)), fill=G.rgb("#3E568C"), width=2)
    _strip(image)
    return image


def _tab(image, box, on):
    top, low, edge = ((L.mix(L.HELPERS[0], "#FFFFFF", .06), L.mix(L.HELPERS[0], L.TILE_LOW, .45), L.HELPERS[1]) if on
                      else ("#1B2A50", "#142040", "#304775"))
    L.panel(image, box, top, low, edge, 2.4)


def _tab_all(image, on):
    box = x0, y0, x1, y1 = box_of(0, 2)
    _tab(image, box, on)
    L.text(image, ((x0 + x1) / 2, (y0 + y1) / 2 + .3), "Wszyscy", 5.8, L.WHITE if on else PALE)


def _tab_element(image, element, on, column=None):
    slot = 3 + (element if column is None else column)
    box = x0, y0, x1, y1 = box_of(slot, slot)
    _tab(image, box, on)
    L.put(image, sign(element), ((x0 + x1) / 2, (y0 + y1) / 2), 10.5, 10.5)


def window_collection():
    image = base(None, book())
    _tab_all(image, False)
    for element in range(6):
        _tab_element(image, element, False)
    return image


def window_album():
    return base(None, book())


# The tiles of the bonuses: first slot of each, in the order of BONDS.
BOND_SLOTS = (9, 12, 15, 18, 21, 24, 36, 39, 42)


def _bond_tile(image, bond, state):
    """``state``: 0 out of reach, 1 the player has the companions for it, 2 it works now."""
    name, elements, short, _ = BONDS[bond]
    slot = BOND_SLOTS[bond]
    x0, y0, x1, y1 = box_of(slot, slot + 2)
    tone = (("#141E3A", "#0E172E", "#26365C"), ("#22335F", "#121C38", "#4C6BAA"), ("#1F5A3E", "#122B2E", GAIN))[state]
    L.panel(image, (x0, y0, x1, y1), *tone, 2.4)
    words, under = (L.WHITE, MUTED) if state else ("#7F8DB0", "#66749A")
    if len(elements) == 1:
        L.put(image, sign(elements[0]), (x0 + 8.4, y0 + 8.3), 11, 11)
    else:
        L.put(image, sign(elements[0]), (x0 + 6, y0 + 6), 7.5, 7.5)
        L.put(image, sign(elements[1]), (x0 + 11.4, y0 + 10.8), 7.5, 7.5)
    left, name = x0 + (16 if len(elements) == 1 else 17.5), SHORT_BOND.get(name, name)
    L.text(image, (left, y0 + 5.4), name, L.fitting(name, 28 if state == 2 else 33, 5.4), words, "lm")
    L.text(image, (left, y0 + 11.9), short, L.fitting(short, x1 - left - 2, 4.2), under, "lm")
    if state == 2:
        tick(image, x1 - 4.4, y0 + 4.6, 2.8)


def window_bonuses():
    image = base("Bonusy drużyny", L.crown())
    L.text(image, (166, TITLE_Y), "kliknij, a ułożę", 5, "#BFE9DC", "rm")
    for row, words in ((0, "Trzech kompanów z jednym żywiołem"), (3, "Dwa pasujące żywioły")):
        x0, y0, x1, y1 = box_of(row * 9, row * 9 + 8)
        L.text(image, (x0 + 1, (y0 + y1) / 2 + 2.4), words, 5.4, "#C9D6F5", "lm")
        ImageDraw.Draw(image).line((s(x0 + L.width_of(words, 5.4) + 5), s((y0 + y1) / 2 + 2.8), s(x1), s((y0 + y1) / 2 + 2.8)),
                                   fill=G.rgb("#2C4270"), width=2)
    for bond in range(len(BONDS)):
        _bond_tile(image, bond, 0)
    return image


WINDOWS = {TEAM: window_team, THREE: window_three, CARD: window_card, COLLECTION: window_collection, ALBUM: window_album,
           TWO: window_two, BONUSES: window_bonuses}

# ---- what is laid over them ---------------------------------------------------------------------------------------------

DIGITS = "0123456789/+−"
BUTTON_Y = Y0 + 58.5
ROW = lambda row: 17.75 + 18 * row          # upper edge of a tile in this row


def _name(value, size, width, x, y, anchor="mm", least=3.6):
    return lambda image: ink(image, (x, y), value, L.fitting(value, width, size, least), anchor=anchor)


def _digits(size, x, y):
    """White digits, each at the left edge of its cell."""
    return [lambda image, c=c: ink(image, (x + .2, y), c, size, anchor="lm") for c in DIGITS]


def _put(picture, x, y, size, glow=None):
    return lambda image: L.put(image, picture() if callable(picture) else picture, (x, y), size, size, glow=glow)


def _podium(element):
    """A round light the companion on a card stands on."""
    def paint(image):
        color, w, y = GLOW[element], 40, Y0 + 31.6
        W, H = s(w), s(w * .34)
        soft = Image.new("RGBA", (W // 4, H // 2), G.rgb(color, 0))
        ImageDraw.Draw(soft).ellipse((W / 4 * .08, H / 2 * .22, W / 4 * .92, H / 2 * .78), fill=G.rgb(color, 120))
        soft = soft.filter(ImageFilter.GaussianBlur(W / 4 * .035)).resize((W, H * 2), Image.BILINEAR)
        L._over(image, soft, (round(CX * G.SCALE - W / 2), round(y * G.SCALE - H)))
        ring = Image.new("RGBA", (W * 2, H * 2), G.rgb(color, 0))
        ImageDraw.Draw(ring).ellipse((W * .36, H * .5, W * 1.64, H * 1.5), fill=G.rgb(L.mix(color, "#121C38", .62)),
                                     outline=G.rgb(color, 150), width=5)
        L._over(image, ring.resize((W, H), Image.LANCZOS), (round(CX * G.SCALE - W / 2), round(y * G.SCALE - H / 2)))
    return paint


def _level(stars):
    """▲ and the number of the upgrade, in the upper right corner of a card."""
    def paint(image):
        x, y, value, size = CARD_BOX[2] - 3, Y0 + 6.4, str(stars + 1), 6
        w = L.width_of(value, size)
        ImageDraw.Draw(image).polygon([(s(x - w - 5.4), s(y + 1.9)), (s(x - w - 3), s(y - 2.2)), (s(x - w - .6), s(y + 1.9))],
                                      fill=G.rgb("#FFC846"))
        ink(image, (x, y + .2), value, size, "#FFE08A", "rm")
    return paint


def _card_button(words, tone, color=L.WHITE, left=False):
    def paint(image):
        box = (CARD_BOX[0] + 2, BUTTON_Y, CARD_BOX[2] - 2, CARD_BOX[3] - 1.8)
        if not left:
            button(image, box, words, tone, 5.8, color)
            return
        # Room for a number on the right.
        L.panel(image, box, tone[0], L.mix(tone[0], L.TILE_LOW, .55), tone[1], 2.4)
        L.text(image, (box[0] + 4, (box[1] + box[3]) / 2 + .3), words, 5.4, color, "lm")
    return paint


def _card_word(words, color):
    return lambda image: ink(image, (CX, CARD_BOX[3] - 8.6), words, 5.8, color)


CARD_BUTTONS = [_card_button("Zmień", TEAL), _card_button("Zmień", GREY, DIM), _card_button("Dodaj", GREEN),
                _card_button("Zamień", TEAL, left=True), _card_button("Wybierz", GREEN),
                _card_word("Zostaje", PALE), _card_word("Nowy", "#8FF0B4"), _card_word("Schodzi", PALE),
                _card_word("Wchodzi", "#8FF0B4"), _card_word("Dajesz", PALE), _card_word("Dostajesz", "#8FF0B4")]


def _empty(kind):
    """The whole card of a place without a companion."""
    def paint(image):
        L.panel(image, CARD_BOX, "#18264A", "#0F1830", "#3A5080", 3)
        d = ImageDraw.Draw(image)
        if kind == "egg":
            L.put(image, egg(), (CX, Y0 + 25), 22, 26)
            L.text(image, (CX, Y0 + 47), "Wolne miejsce", 5.6, "#C9D6F5")
            L.text(image, (CX, Y0 + 55.5), "kompana", 4.6, "#9FB3DA")
            L.text(image, (CX, Y0 + 61.5), "wyklujesz z jajka", 4.6, "#9FB3DA")
            return
        color = "#55E6B4" if kind != "partner" else "#7F9BD6"
        for a in range(0, 360, 30):
            d.arc((s(CX - 13), s(Y0 + 13), s(CX + 13), s(Y0 + 39)), a, a + 17, fill=G.rgb(color), width=5)
        if kind == "partner":
            L.text(image, (CX, Y0 + 26.5), "?", 17, color)
            L.text(image, (CX, Y0 + 48), "Partner", 5.6, "#C9D6F5")
            L.text(image, (CX, Y0 + 55), "jeszcze wybiera", 4.8, "#9FB3DA")
            return
        d.rounded_rectangle((s(CX - 6), s(Y0 + 24.6), s(CX + 6), s(Y0 + 27.4)), radius=5, fill=G.rgb(color))
        d.rounded_rectangle((s(CX - 1.4), s(Y0 + 20), s(CX + 1.4), s(Y0 + 32)), radius=5, fill=G.rgb(color))
        L.text(image, (CX, Y0 + 48), "Wolne miejsce" if kind == "place" else "Twoja kopia", 5.6, "#C9D6F5")
    return paint


EMPTY = [_empty("place"), _empty("egg"), _empty("copy"), _empty("partner")]


def _frame(image):
    x0, y0, x1, y1 = CARD_BOX
    ImageDraw.Draw(image).rounded_rectangle((s(x0), s(y0), s(x1) - 1, s(y1) - 1), radius=s(3), outline=G.rgb(GAIN), width=3)


def _signs(image, elements, x, y):
    if len(elements) == 1:
        L.put(image, sign(elements[0]), (x + 9, y + 8.2), 11, 11)
    else:
        L.put(image, sign(elements[0]), (x + 6.5, y + 6), 7.5, 7.5)
        L.put(image, sign(elements[1]), (x + 11.8, y + 10.8), 7.5, 7.5)


def _bond_strip(bond, tone, head, color):
    def paint(image):
        name, elements, _, sentence = BONDS[bond]
        x0, y0, x1, y1 = STRIP_BOX
        _strip(image, tone)
        _signs(image, elements, x0, y0)
        L.text(image, (x0 + 18.5, y0 + 5.4), f"{head}: {name}", 5.6, color, "lm")
        L.text(image, (x0 + 18.5, y0 + 12.1), sentence, L.fitting(sentence, 116, 4.6), MUTED, "lm")
    return paint


def _words_strip(head, under, tone=STRIP, color=L.WHITE):
    def paint(image):
        x0, y0, x1, y1 = STRIP_BOX
        _strip(image, tone)
        L.text(image, (x0 + 5, y0 + 5.4), head, 5.6, color, "lm")
        L.text(image, (x0 + 5, y0 + 12.1), under, L.fitting(under, x1 - x0 - 9, 4.6), MUTED, "lm")
    return paint


def _whom_strip(image):
    x0, y0, x1, y1 = STRIP_BOX
    _strip(image)
    L.text(image, (x0 + 20, y0 + 4.6), "wchodzi do drużyny", 4.4, "#9FB3DA", "lm")


STRIPS = ([_bond_strip(b, STRIP, "Bonus", L.WHITE) for b in range(9)]
          + [_bond_strip(b, STRIP_NEW, "Nowy bonus", "#8FF0B4") for b in range(9)]
          + [_bond_strip(b, STRIP_LOST, "Stracisz bonus", "#FFB4BA") for b in range(9)]
          + [_words_strip("Bez bonusu drużyny", "Kliknij, a zobaczysz, jakie bonusy możesz mieć."),
             _words_strip("Trzech kompanów walczy razem z Tobą", "Nowych szukaj w jajkach. Kliknij, a zobaczysz album."),
             _words_strip("Bez bonusu drużyny", "Ani teraz, ani po zamianie. Liczy się sama siła."),
             _whom_strip,
             _words_strip("Wybierzcie po jednej kopii", "Kliknij lewą kartę i wybierz, co dajesz."),
             _words_strip("Czekamy, aż partner wybierze", "Jego kompana zobaczysz po prawej."),
             _words_strip("Pasuje Ci ta wymiana?", "Kliknij „Zgadzam się”. Ruszy, gdy zgodzicie się oboje.", STRIP_NEW, "#8FF0B4"),
             _words_strip("Zgoda dana, czekamy na partnera", "Wymiana ruszy, gdy partner też się zgodzi."),
             _words_strip("Partner już się zgodził", "Teraz Ty: kliknij „Zgadzam się”.", STRIP_NEW, "#8FF0B4"),
             _words_strip("Tak się nie da wymienić", "Kompana Ultimate oddasz tylko za innego Ultimate.", STRIP_LOST, "#FFB4BA"),
             _words_strip("Nie masz jeszcze zapasowej kopii", "Dostaniesz ją, gdy wykluje się ktoś, kogo już masz.")])


def _chip(bond, tone, sign_, color):
    """Half a strip, for a team with more than one bonus."""
    def paint(image):
        name, elements, _, _ = BONDS[bond]
        x0, y0, _, y1 = STRIP_BOX
        x1 = x0 + 62
        L.panel(image, (x0, y0, x1, y1), *tone, 2.6)
        for k, e in enumerate(elements):
            L.put(image, sign(e), (x0 + 7 + 6.5 * k, y0 + 8.2), 8.5 - len(elements), 8.5 - len(elements))
        left = x0 + (13.5 if len(elements) == 1 else 18.5)
        L.text(image, (left, y0 + 8.5), sign_ + name, L.fitting(sign_ + name, x1 - left - 2, 5.4), color, "lm")
    return paint


CHIPS = ([_chip(b, STRIP, "", L.WHITE) for b in range(9)] + [_chip(b, STRIP_NEW, "+ ", "#8FF0B4") for b in range(9)]
         + [_chip(b, STRIP_LOST, "− ", "#FFB4BA") for b in range(9)])


def _wide(words, tone, color=L.WHITE):
    def paint(image):
        button(image, box_of(46, 52), words, tone, 7.2, color)
    return paint


WIDE = [_wide("Weź do drużyny", GREEN), _wide("Zdejmij z drużyny", RED), _wide("To Twój jedyny kompan", GREY, DIM),
        _wide("Zamień", GREEN), _wide("Ustaw ten skład", GREEN), _wide("To już najlepszy skład", GREY, DIM),
        _wide("Ten skład już masz", GREY, DIM), _wide("Zgadzam się", GREEN), _wide("Zgadzam się", GREY, DIM),
        _wide("Cofnij zgodę", AMBER)]


def _plate(kind):
    """The tile of a companion in the first row and column: 0 the player's, 1 in the team, 2 not found yet."""
    def paint(image):
        box = x0, y0, x1, y1 = box_of(0, 2)
        if kind == 2:
            L.panel(image, box, "#141E3A", "#0E172E", "#26365C", 2.4)
            # A lighter place for the dark shape.
            L.panel(image, (x0 + 1.2, y0 + 1.2, x0 + 17, y1 - 1.2), "#40558C", "#2B3C6A", "#40558C", 1.8)
            return
        L.panel(image, box, "#22335F", "#121C38", GAIN if kind else "#3E568C", 2.4)
        if kind:
            tick(image, x1 - 4.6, y1 - 4.6, 3)
    return paint


def _pips(image, cx, y, n, of=6):
    d, w = ImageDraw.Draw(image), 4.6
    for i in range(of):
        x, on = cx + (i - (of - 1) / 2) * (w + 1.4), i < n
        d.rounded_rectangle((s(x - w / 2), s(y - 1.5), s(x + w / 2), s(y + 1.5)), radius=s(1),
                            fill=G.rgb("#FFC846" if on else "#0C1630"), outline=G.rgb("#FFE79A" if on else "#3E568C"), width=2)


def _upgrade(stars):
    """The arrow, the number and the row of lights in the left panel of a companion's card."""
    def paint(image):
        L.put(image, up_arrow(), (CX - 8, Y0 + 18), 13, 13)
        ink(image, (CX + 1, Y0 + 18.4), str(stars + 1), 13, "#FFE08A", "lm")
        _pips(image, CX, Y0 + 29, stars + 1)
    return paint


def _price(on):
    def paint(image):
        box = (CARD_BOX[0] + 2, Y0 + 40, CARD_BOX[2] - 2, Y0 + 53.6)
        tone = GREEN if on else GREY
        L.panel(image, box, tone[0], L.mix(tone[0], L.TILE_LOW, .55), tone[1], 2.4)
    return paint


def _copies(words, on):
    return lambda image: button(image, (CARD_BOX[0] + 2, Y0 + 55.2, CARD_BOX[2] - 2, CARD_BOX[3] - 1.8), words,
                                GREEN if on else GREY, 5.4, L.WHITE if on else PALE)


def _topmost(image):
    """In place of both prices."""
    L.panel(image, (CARD_BOX[0] + 2, Y0 + 40, CARD_BOX[2] - 2, CARD_BOX[3] - 1.8), "#3A2F16", "#1C1A20", "#A87A22", 2.4)
    L.put(image, L.crown(), (CX, Y0 + 48.5), 15, 11)
    L.text(image, (CX, Y0 + 61), "najwyższe", 5.4, "#FFE08A")


def _stage(element):
    """The light behind the turning companion."""
    def paint(image):
        x0, y0, x1, y1 = CARD_BOX
        color = GLOW[element]
        layer = Image.new("RGBA", image.size, (0, 0, 0, 0))
        W, H = s(46), s(26)
        soft = Image.new("RGBA", (W // 4, H // 4), G.rgb(color, 0))
        ImageDraw.Draw(soft).ellipse((W / 4 * .16, H / 4 * .2, W / 4 * .84, H / 4 * .8), fill=G.rgb(color, 105))
        soft = soft.filter(ImageFilter.GaussianBlur(W / 4 * .07)).resize((W, H), Image.BILINEAR)
        L._over(layer, soft, (round(CX * G.SCALE - W / 2), round((Y0 + 44.5) * G.SCALE - H / 2)))
        image.alpha_composite(layer)
    return paint


def _pause(playing):
    """A small sign in the corner of the portrait: it turns, a click stops it; it stands, a click turns it."""
    def paint(image):
        x, y, color = CARD_BOX[2] - 7, Y0 + 7, G.rgb("#C9D6F5")
        d = ImageDraw.Draw(image)
        d.ellipse((s(x - 4), s(y - 4), s(x + 4), s(y + 4)), fill=G.rgb("#0E1730", 200), outline=G.rgb("#5D7FBF"), width=2)
        if playing:
            for side in (-1.2, 1.2):
                d.rectangle((s(x + side - .6), s(y - 1.8), s(x + side + .6), s(y + 1.8)), fill=color)
        else:
            d.polygon([(s(x - 1.3), s(y - 2.2)), (s(x + 2.3), s(y)), (s(x - 1.3), s(y + 2.2))], fill=color)
    return paint


def _element(e):
    def paint(image):
        L.put(image, sign(e), (CX, Y0 + 20), 17, 17, glow=GLOW[e])
        ink(image, (CX, Y0 + 34), ELEMENT_NAMES[e], 7, GLOW[e])
    return paint


def _element_line(e):
    """One of several elements: its sign and its name."""
    def paint(image):
        L.put(image, sign(e), (CX - 14, Y0 + 15.5), 8.5, 8.5)
        ink(image, (CX - 7, Y0 + 15.7), ELEMENT_NAMES[e], 6, GLOW[e], "lm")
    return paint


def _trio(e):
    def paint(image):
        ink(image, (CX, Y0 + 47), "Bonus " + BONDS[e][0], 5)
        ink(image, (CX, Y0 + 54), BONDS[e][2], L.fitting(BONDS[e][2], 48, 4.4), PALE)
    return paint


def _count(e, n):
    """How many of the three the team has."""
    def paint(image):
        for i in range(3):
            x = CX + (i - 1) * 11
            L.panel(image, (x - 4.5, Y0 + 58.5, x + 4.5, Y0 + 67.5), "#0C1630", "#0C1630", GLOW[e] if i < n else "#3E568C", 2)
            if i < n:
                L.put(image, sign(e), (x, Y0 + 63), 6, 6)
    return paint


HEART = "❤"


def _skill(name, effect):
    """A line of the strip under a companion: what it is called and what it does, hearts in red."""
    def paint(image):
        x, y = STRIP_BOX[0] + 4, STRIP_BOX[1] + 5.4
        room = STRIP_BOX[2] - x - 3
        size = 5
        wide = lambda z: (L.width_of(name, z) + 3 if name else 0) + (L.width_of(effect, z * .96) if effect else 0)
        while size > 3.8 and wide(size) > room:
            size -= .1
        if name:
            ink(image, (x, y), name, size, GOLD, "lm")
            x += L.width_of(name, size) + 3
        for part in re.split(f"({HEART})", effect or ""):
            if part:
                ink(image, (x, y), part, size * .96, "#FF7C86" if part == HEART else L.WHITE, "lm")
                x += L.width_of(part, size * .96)
    return paint


# The 25 skills of the kinds and regions, then name and effect of the ultimate ones on two lines.
SKILL_LINES = [_skill(*skill) for skill in SKILLS] + [_skill(u[2], None) for u in ULTIMATE] + [_skill(None, u[3]) for u in ULTIMATE]


def _middle(trade):
    """Between the two cards."""
    def paint(image):
        x = CX + STEP
        if trade:
            L.put(image, duo.trade_sign(), (x, Y0 + 30), 26, 24)
        else:
            L.put(image, duo.arrow("#C9D6F5"), (x, Y0 + 22), 24, 20)
    return paint


def _go(words, picture):
    """The way between the collection and the album."""
    return lambda image: duo.button(image, 50, 52, words, L.SLATE, picture(), 5.8, (11, 10))


# name, (left, top, width, height) of a cell in GUI pixels, painters of its rows, further heights as moves down
ROWS4 = tuple(18 * r for r in range(1, 5))
SHEETS = (
    # The title bar. A whole name is also the second line of the strip that says who is coming.
    ("title", (29, 4, 120, 13), [_name(t, 7.6, 118, 29.5, TITLE_Y, "lm") for t in TITLES], ()),
    ("full_name", (9, 5, 120, 11), [_name(n, 7.2, 116, 10, 10.3, "lm") for n in FULL_NAMES], (90,)),
    ("rank", (127, 5, 40, 11), [_name(r, 5, 38, 166, 10.5, "rm") for r in RANKS], ()),
    ("title_digit", (0, 4, 7, 13), _digits(7.4, 0, TITLE_Y), ()),
    ("title_arrow", (0, 4, 9, 13), [_name("→", 7, 9, .2, TITLE_Y, "lm")], ()),
    ("title_word", (0, 4, 24, 13), [_name("Siła", 5.4, 30, .2, TITLE_Y + .2, "lm"), _name("zamiast:", 4.6, 30, .2, TITLE_Y + .2, "lm")], ()),
    # The cards.
    ("podium", (13, 38, 42, 23), [_podium(e) for e in range(6)], ()),
    ("card_sign", (9, 18, 10, 11), [_put(sign(e), CARD_BOX[0] + 6.6, Y0 + 6.6, 8) for e in range(6)], (9, 18)),
    ("level", (44, 19, 15, 11), [_level(n) for n in range(6)], ()),
    ("card_name", (9, 53, 51, 10), [_name(n, 6.2, 49, CX, Y0 + 40) for n in FIRST_LINES], ()),
    ("card_title", (9, 60, 51, 9), [_name(n, 4.8, 49, CX, Y0 + 46.2) for n in SECOND_LINES], ()),
    ("card_word", (0, 65, 14, 11), [_name("Siła", 5, 20, .2, Y0 + 53, "lm")], ()),
    ("card_digit", (0, 65, 7, 11), _digits(7, 0, Y0 + 52.8), ()),
    ("card_button", (9, 75, 50, 15), CARD_BUTTONS, ()),
    ("card_change", (0, 77, 6, 11), _digits(5.8, 0, (BUTTON_Y + CARD_BOX[3] - 1.8) / 2 + .3), ()),
    ("empty_top", (7, 17, 54, 36), EMPTY, ()),
    ("empty_low", (7, 53, 54, 36), EMPTY, ()),
    ("frame_top", (7, 17, 54, 36), [_frame], ()),
    ("frame_low", (7, 53, 54, 36), [_frame], ()),
    ("middle", (74, 26, 28, 36), [_middle(False), _middle(True)], ()),
    ("change", (0, 53, 11, 17), _digits(12.8, 0, Y0 + 43), ()),
    ("change_word", (64, 65, 48, 11), [lambda image: ink(image, (CX + STEP, Y0 + 54), "siły drużyny", 5, MUTED)], ()),
    # The strip and the last row.
    ("strip", (7, 89, 163, 18), STRIPS, ()),
    ("chip", (7, 89, 64, 18), CHIPS, ()),
    ("strip_digit", (0, 92, 7, 13), _digits(7.4, 0, STRIP_BOX[1] + 8.4), ()),
    ("wide", (25, 107, 126, 18), WIDE, ()),
    ("best_off", (79, 107, 54, 18), [lambda image: duo.button(image, 49, 51, "Najlepsi", GREY, _grey(L.crown()), 5.6, (11, 10))], ()),
    ("go", (97, 107, 54, 18), [_go("Album", book), _go("Moi", duo.pic_people)], ()),
    ("page_digit", (0, 110, 6, 11), _digits(6, 0, box_of(47, 48)[1] + 8.25), ()),
    # The tiles, the same in every row.
    ("tab_all", (7, 17, 54, 18), [lambda image: _tab_all(image, True)], ()),
    ("tab", (61, 17, 18, 18), [lambda image, e=e: _tab_element(image, e, True, 0) for e in range(6)], ()),
    ("plate", (7, 17, 54, 18), [_plate(k) for k in range(3)], ROWS4),
    ("tile_name", (25, 18, 35, 9), [_name(n, 5, 32.5, CARD_BOX[0] + 18.5, ROW(0) + 5.2, "lm") for n in SHORT_NAMES], (*ROWS4, -12)),
    ("tile_sign", (26, 26, 6, 8), [_put(sign(e), CARD_BOX[0] + 21, ROW(0) + 11.8, 5) for e in range(6)], ROWS4),
    ("tile_digit", (0, 25, 6, 9), _digits(5.8, 0, ROW(0) + 11.9), ROWS4),
    ("tile_change", (0, 25, 6, 9), _digits(5.2, 0, ROW(0) + 11.9), ROWS4),
    ("tile_word", (25, 25, 36, 9), [_name(w, 4.6, 32, CARD_BOX[0] + 18.5, ROW(0) + 11.9, "lm") for w in ("jajko", "kopie", "tęczowe jajko")], ROWS4),
    ("nobody", (28, 53, 120, 22), [lambda image: (ink(image, (88, 59), "Nie masz jeszcze takiego kompana", 6),
                                                  ink(image, (88, 68), "Zajrzyj do albumu, tam jest numer jajka", 4.8, MUTED))], ()),
    # One companion.
    ("upgrade", (9, 27, 51, 24), [_upgrade(n) for n in range(6)], ()),
    ("grows", (0, 48, 14, 10), [_name("Siła", 4.8, 20, .2, Y0 + 35.6, "lm")], ()),
    ("grows_digit", (0, 48, 6, 10), _digits(6, 0, Y0 + 35.4), ()),
    ("price", (9, 57, 50, 16), [_price(True), _price(False)], ()),
    ("price_digit", (0, 59, 6, 11), _digits(6.2, 0, Y0 + 47.1), ()),
    ("crystal", (0, 59, 9, 11), [_put(L.crystal(), 4, Y0 + 46.8, 7)], ()),
    ("copies", (9, 72, 50, 17), [_copies("kopie 0/2", False), _copies("kopie 1/2", False), _copies("za 2 kopie", True)], ()),
    ("topmost", (9, 57, 50, 32), [_topmost], ()),
    ("stage", (9, 40, 51, 36), [_stage(e) for e in range(6)], ()),
    ("pause", (48, 20, 11, 10), [_pause(True), _pause(False)], ()),
    ("power_word", (0, 70, 16, 10), [_name("Siła", 5.6, 20, .2, Y0 + 57.2, "lm")], ()),
    ("power_digit", (0, 68, 8, 14), _digits(8.8, 0, Y0 + 57), ()),
    ("rises", (9, 79, 51, 9), [_name(f"poziom {n} z 50", 4.4, 49, CX, Y0 + 65.6) for n in range(1, 51)], ()),
    ("element", (9, 27, 51, 32), [_element(e) for e in range(6)], ()),
    ("element_line", (14, 28, 46, 11), [_element_line(e) for e in range(6)], (-1, 8, 12, 17)),
    ("trio", (9, 60, 51, 16), [_trio(e) for e in range(6)], ()),
    ("count", (17, 75, 35, 12), [_count(e, n) for e in range(6) for n in range(4)], ()),
    ("skill", (7, 90, 163, 9), SKILL_LINES, (7, 3)),
    # The bonuses: the states 1 and 2 of all nine, for the three rows they are in.
    ("bond", (7, 35, 54, 18), None, (18, 54)),
)


def _grey(picture):
    grey = picture.convert("LA").convert("RGBA")
    grey.putalpha(picture.getchannel("A").point(lambda v: v * 130 // 255))
    return grey


def _cells():
    """(name, box, painters, tops) of every sheet, heights as whole GUI pixels."""
    for name, box, painters, further in SHEETS:
        if name == "bond":
            painters = [_bond_cell(b, state) for state in (1, 2) for b in range(9)]
        yield name, box, painters, (box[1], *(box[1] + move for move in further))


def _bond_cell(bond, state):
    """A tile of the bonuses, moved to the first place of its kind of window rows."""
    def paint(image):
        full = Image.new("RGBA", image.size, (0, 0, 0, 0))
        _bond_tile(full, bond, state)
        x, y = G.slot_xy(BOND_SLOTS[bond])
        part = full.crop((s(x), s(y), s(x + 54), s(y + 18)))
        image.alpha_composite(part, (s(7), s(35)))
    return paint


def cell(painter, box):
    """One cell of a sheet: what the painter draws on an empty window, cut out."""
    left, top, width, height = box
    image = Image.new("RGBA", (s(G.W), s(G.H)), (0, 0, 0, 0))
    painter(image)
    picture = image.crop((s(left), s(top), s(left + width), s(top + height)))
    # The game measures a character by its last column that is not empty, each part of a wide one by itself.
    for end in [*range(s(PART), picture.width, s(PART)), picture.width]:
        if picture.crop((end - 1, 0, end, picture.height)).getchannel("A").getextrema()[1] == 0:
            picture.putpixel((end - 1, 0), (0, 0, 0, 1))
    return picture


def parts(width):
    return -(-width // PART)


def font(save):
    """Draws every sheet with ``save(image, *path)``; returns the providers of the font."""
    code, providers = FIRST, []
    for name, box, painters, tops in _cells():
        _, _, width, height = box
        n = parts(width)
        sheet = Image.new("RGBA", (s(min(width, PART) if n == 1 else n * PART), s(height) * len(painters)), (0, 0, 0, 0))
        for row, painter in enumerate(painters):
            sheet.paste(cell(painter, box), (0, row * s(height)))
        save(sheet, "textures", "font", FONT, name + ".png")
        for top in tops:
            rows = ["".join(chr(code + row * n + k) for k in range(n)) for row in range(len(painters))]
            code += n * len(painters)
            providers.append({"type": "bitmap", "file": f"mchosting:font/{FONT}/{name}.png", "height": height,
                              "ascent": 13 - top, "chars": rows})
    assert code <= 0xF800, hex(code)
    advances = {}
    for bit in range(9):
        advances[chr(0xF801 + bit)] = -(1 << bit)
        advances[chr(0xF811 + bit)] = 1 << bit
    providers.append({"type": "space", "advances": advances})
    return providers


TICKS = 0xE600              # + row: the small green tick in the corner of a slot (MenuArt.Title.tick), in the shared font


def _slot_tick():
    image = Image.new("RGBA", (s(7), s(7)), (0, 0, 0, 0))
    tick(image, 3.5, 3.5, 3.2)
    image.putpixel((image.width - 1, 0), (0, 0, 0, 1))
    return image


def build(_=None):
    """The windows into the font of all windows, the rest into a font of its own, and the large portraits."""
    for index, painter in WINDOWS.items():
        G.window("team", index, painter())
    G.window("team", legendy_gui_companions.INDEX, legendy_gui_companions.window(base))
    legendy_gui_companions.overlays()
    for row in range(6):
        G.glyph("team", TICKS + row, f"tick_r{row}", _slot_tick(), 7, 13 - (17 + 18 * row + 11))
    G._json({"providers": font(G._save)}, "font", FONT + ".json")
    legendy_portraits.build(G)


def preview(folder):
    os.makedirs(folder, exist_ok=True)
    for index, painter in WINDOWS.items():
        painter().save(os.path.join(folder, f"window_{index}.png"))

    def save(image, *path):
        ground = Image.new("RGBA", image.size, G.rgb("#17264A"))
        ground.alpha_composite(image)
        ground.save(os.path.join(folder, path[-1]))
    font(save)


if __name__ == "__main__":
    preview(sys.argv[1])
