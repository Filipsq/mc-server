"""The windows of the player's armour (area "team" of legendy_gui.py) and everything that is laid over them, the font
``mchosting:legendy_zbroja`` (Java: ArmorArt, ArmorSets, ArmorCard). They are laid out like the windows of the companions
and of the weapons.

Windows: 11 all sets, then one for every set (12..17), in the order of ArmorSet.java. The sets are painted by
legendy_armor_portraits.py. Names, numbers and sentences that change are written with the live letters (Letters).

Preview of the windows, as players see them, and of all sheets: python3 legendy_gui_armor.py <folder>
"""
import math
import os
import sys

from PIL import Image, ImageDraw

import legendy_armor_portraits as portraits
import legendy_gui as G
import legendy_gui_look as L
import legendy_gui_sheets as sheets
import legendy_gui_squad as Q

FONT, FIRST = "legendy_zbroja", 0xE000
ALL, CARD = 11, 12
SETS, s, ink, CX, Y0, ROW = portraits.SETS, Q.s, Q.ink, Q.CX, Q.Y0, Q.ROW
PARTS = ("head", "chest", "legs", "feet")
FRAGMENTS = 4                               # Wardrobe.FRAGMENTS
BRONZE = "#A5591E"                          # the title bar: the colour of the armour in the main menu, brighter


# ---- signs of the bonuses, in the order of ArmorStat.java -----------------------------------------------------------------


def _heart(d, u):
    points = []
    for i in range(80):
        t = i * math.pi / 40
        points.append((50 + 47 * math.sin(t) ** 3,
                       47 - 2.95 * (13 * math.cos(t) - 5 * math.cos(2 * t) - 2 * math.cos(3 * t) - math.cos(4 * t))))
    L.poly(d, u, points, "#FF5D6C")
    d.ellipse((20 * u, 20 * u, 40 * u, 37 * u), fill="#FFC2C8")


def _star(d, u, rays, inner, color, turn=0.):
    L.poly(d, u, [(50 + (50 if i % 2 == 0 else inner) * math.sin(turn + i * math.pi / rays),
                   50 - (50 if i % 2 == 0 else inner) * math.cos(turn + i * math.pi / rays)) for i in range(2 * rays)], color)


def _line(d, u, points, color, width):
    d.line([(x * u, y * u) for x, y in points], fill=color, width=round(width * u), joint="curve")


def _damage(d, u):
    L.poly(d, u, ((100, 0), (96, 24), (44, 74), (27, 57), (77, 5)), "#FF8B7B")
    L.poly(d, u, ((100, 0), (36, 66), (27, 57), (77, 5)), "#FFD0C6")
    _line(d, u, ((14, 50), (50, 86)), "#F6C453", 15)
    _line(d, u, ((31, 69), (8, 92)), "#C58B2A", 17)


def _power(d, u):
    _star(d, u, 4, 17, "#6FB4FF")
    _star(d, u, 4, 9, "#E6F6FF")


def _haste(d, u):
    d.ellipse((3 * u, 3 * u, 97 * u, 97 * u), fill="#5CE0F0")
    d.ellipse((16 * u, 16 * u, 84 * u, 84 * u), fill="#12304A")
    _line(d, u, ((50, 24), (50, 52), (70, 64)), L.WHITE, 11)


def _mend(d, u):
    L.poly(d, u, ((34, 4), (66, 4), (66, 34), (96, 34), (96, 66), (66, 66), (66, 96), (34, 96), (34, 66), (4, 66), (4, 34), (34, 34)),
           "#64E99B")
    d.rectangle((42 * u, 12 * u, 52 * u, 42 * u), fill="#D6FFE6")


def _speed(d, u):
    L.poly(d, u, ((66, 0), (14, 56), (44, 56), (30, 100), (86, 40), (54, 40)), "#FFD84A")
    L.poly(d, u, ((60, 10), (27, 49), (40, 49)), "#FFF6C8")


def _dodge(d, u):
    for x, color in ((6, "#7FA6D8"), (46, "#DCEBFF")):
        _line(d, u, ((x, 10), (x + 40, 50), (x, 90)), color, 17)


def _crit(d, u):
    d.ellipse((10 * u, 10 * u, 90 * u, 90 * u), outline="#D08CFF", width=round(13 * u))
    for a, b in (((50, 0), (50, 32)), ((50, 68), (50, 100)), ((0, 50), (32, 50)), ((68, 50), (100, 50))):
        _line(d, u, (a, b), "#D08CFF", 13)
    d.ellipse((41 * u, 41 * u, 59 * u, 59 * u), fill="#FFFFFF")


def _crit_damage(d, u):
    _star(d, u, 8, 28, "#B04CFF")
    _star(d, u, 8, 16, "#F3D6FF", math.pi / 8)


SIGNS = [L._drawing(100, 100, paint) for paint in (_damage, _power, _haste, _heart, _mend, _speed, _dodge, _crit, _crit_damage)]


# ---- small pictures -------------------------------------------------------------------------------------------------------


def hammer():
    def paint(d, u):
        _line(d, u, ((28, 96), (62, 40)), "#A6703C", 15)
        _line(d, u, ((25, 93), (58, 38)), "#D19A5E", 5)
        L.poly(d, u, ((30, 22), (44, 4), (96, 38), (84, 57)), "#C4D9F2")
        L.poly(d, u, ((30, 22), (44, 4), (96, 38), (91, 45)), "#F6FAFF")
        L.poly(d, u, ((30, 22), (36, 14), (89, 49), (84, 57)), "#8FA8CC")
    return L._drawing(100, 100, paint)


def lock(color="#C9D6F5"):
    def paint(d, u):
        d.arc((26 * u, 6 * u, 74 * u, 66 * u), 180, 360, fill=color, width=round(13 * u))
        d.rectangle((26 * u, 34 * u, 38.6 * u, 50 * u), fill=color)
        d.rectangle((61.4 * u, 34 * u, 74 * u, 50 * u), fill=color)
        d.rounded_rectangle((14 * u, 46 * u, 86 * u, 96 * u), radius=9 * u, fill=color)
        d.ellipse((42 * u, 60 * u, 58 * u, 76 * u), fill="#1B2A50")
        d.rectangle((46.5 * u, 70 * u, 53.5 * u, 86 * u), fill="#1B2A50")
    return L._drawing(100, 100, paint)


def bag():
    """A shopping bag with an emerald, the sign of the mcoin shop."""
    def paint(d, u):
        d.arc((29 * u, 3 * u, 71 * u, 56 * u), 180, 360, fill="#B9763A", width=round(8 * u))
        L.poly(d, u, ((13, 29), (87, 29), (95, 97), (5, 97)), "#F7E8C4")
        L.poly(d, u, ((70, 29), (87, 29), (95, 97), (74, 97)), "#D3BC8A")
        L.poly(d, u, ((42, 42), (58, 42), (70, 54), (70, 74), (58, 87), (42, 87), (30, 74), (30, 54)), "#0F7A3C")
        L.poly(d, u, ((44, 47), (56, 47), (65, 56), (65, 72), (56, 82), (44, 82), (35, 72), (35, 56)), "#2FD873")
        L.poly(d, u, ((44, 47), (56, 47), (50, 56), (35, 56)), "#B8FFD4")
    return L._drawing(100, 100, paint)


def shut_eye():
    """A crossed out eye: nobody sees this."""
    def paint(d, u):
        L.poly(d, u, ((2, 50), (24, 26), (50, 18), (76, 26), (98, 50), (76, 74), (50, 82), (24, 74)), "#E9DCFF")
        d.ellipse((32 * u, 32 * u, 68 * u, 68 * u), fill="#5A3C9A")
        _line(d, u, ((14, 90), (86, 10)), "#1A1030", 22)
        _line(d, u, ((14, 90), (86, 10)), "#FF7C86", 11)
    return L._drawing(100, 100, paint)


def shard(on):
    """A fragment of armour, white (Java gives it the colour of the set), or the empty place for one."""
    def paint(d, u):
        whole = ((30, 4), (78, 10), (97, 44), (70, 97), (34, 84), (4, 46))
        if not on:
            L.poly(d, u, whole, "#40558C")
            L.poly(d, u, [(50 + .74 * (x - 50), 50 + .74 * (y - 50)) for x, y in whole], "#111C38")
            return
        L.poly(d, u, whole, "#5A6480")
        inner = [(50 + .82 * (x - 50), 50 + .82 * (y - 50)) for x, y in whole]
        middle = (46, 44)
        for k, color in enumerate(("#FFFFFF", "#E4E9F6", "#B4BDD6", "#98A2C0", "#C8D0E6", "#F2F5FF")):
            L.poly(d, u, (inner[k], inner[(k + 1) % 6], middle), color)
    return L._drawing(100, 100, paint)


def _greyed(picture):
    """For a button that does not work."""
    grey = picture.convert("LA").convert("RGBA")
    grey.putalpha(picture.getchannel("A").point(lambda v: v * 55 // 100))
    return grey


# ---- the window of all sets -----------------------------------------------------------------------------------------------

TILE = 36                                   # from one tile to the next, in both directions


def tile_box(k):
    slot = 9 * (k // 3 * 2) + 3 + 2 * (k % 3)
    return L.box_of(slot, slot + 10)


def _paste(image, picture, box, edge, radius=2.6):
    """A picture of exactly this size in a thin frame."""
    x0, y0, x1, y1 = (s(v) for v in box)
    assert picture.size == (x1 - x0, y1 - y0), (picture.size, box)
    mask = Image.new("L", picture.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, picture.width - 1, picture.height - 1), radius=s(radius), fill=255)
    image.paste(picture, (x0, y0), mask)
    ImageDraw.Draw(image).rounded_rectangle((x0, y0, x1 - 1, y1 - 1), radius=s(radius), outline=G.rgb(edge), width=2)


def _pair(image, x, y, picture, words, size, color, gap=1.4):
    """A small picture and words behind it, together in the middle of ``x``."""
    wide = L.width_of(words, size)
    left = x - (size + gap + wide) / 2
    L.put(image, picture, (left + size / 2, y - .2), size, size)
    L.text(image, (left + size + gap, y), words, size, color, "lm")


def _tile(image, k, picture):
    armor = SETS[k]
    box = x0, y0, x1, y1 = tile_box(k)
    _paste(image, picture, box, L.mix("#46609A", armor.color, .35))
    x = (x0 + x1) / 2
    L.text(image, (x, y1 - 10), NAMES[k], 5.9)
    L.text(image, (x, y1 - 4), armor.style, L.fitting(armor.style, x1 - x0 - 2.6, 4.7), L.mix(armor.color, "#FFFFFF", .3))


# The sets as their tiles call them: by the lord they come from.
NAMES = ("Goblin", "Skeld", "Zarodnik", "Kragor", "Veyra", "Nox")

# The two buttons that take the armour, or the things from the shop, off and put them on again.
ARMOR, SHOP, HELP = (46, 48), (50, 52), 49
ON, OFF, NOTHING = range(3)                 # worn and seen, taken off, nothing to take off (ArmorSets.Worn)


def _look(image, slots, state):
    """Two lines beside a picture: what a click does, and to what."""
    x0, y0, x1, y1 = L.box_of(*slots)
    armor, verb = slots == ARMOR, "Załóż" if state == OFF else "Zdejmij"
    tone = (L.SLATE, Q.GREEN, Q.GREY)[state]
    L.panel(image, (x0, y0, x1, y1), tone[0], L.mix(tone[0], L.TILE_LOW, .55), tone[1], 2.4)
    picture = L.helm() if armor else bag()
    L.put(image, _greyed(picture) if state == NOTHING else picture, (x0 + 7.8, (y0 + y1) / 2), 11.5, 11)
    color, left = Q.DIM if state == NOTHING else L.WHITE, x0 + 14.8
    for words, y in ((verb if armor else verb + " rzeczy", 5.5), ("zbroję" if armor else "ze sklepu", 12.1)):
        L.text(image, (left, y0 + y), words, L.fitting(words, x1 - left - 1.6, 5.2), color, "lm")


def _question(image):
    box = x0, y0, x1, y1 = L.box_of(HELP, HELP)
    L.panel(image, box, L.SLATE[0], L.mix(L.SLATE[0], L.TILE_LOW, .55), L.SLATE[1], 2.4)
    L.text(image, ((x0 + x1) / 2, (y0 + y1) / 2 + .3), "?", 9.4, "#BFE4FF")


def window_all(busts):
    image = Q.base("Zbroja", L.helm(), BRONZE)
    L.put(image, L.crystal(), (162.4, 10), 8, 8)

    def light(plate):
        portraits.glow(plate, plate.width / 2, plate.height * .5, plate.width * .72, "#FFC070", 120)
        portraits.glow(plate, plate.width / 2, plate.height * .915, plate.width * .46, "#04060E", 255, .34)
    L.panel(image, Q.CARD_BOX, "#3A3350", "#121C38", "#A98452", 3, picture=light)
    for k, picture in enumerate(busts):
        _tile(image, k, picture)
    Q._strip(image)
    _look(image, ARMOR, ON)
    _look(image, SHOP, ON)
    _question(image)
    return image


# ---- the window of one set ------------------------------------------------------------------------------------------------

BUTTON = (134.6, 168)                       # the right end of a row, where one puts a part on or forges it


def row_box(row):
    return L.box_of(9 * row + 3, 9 * row + 8)


def icon(armor, part):
    """The picture of a part that is its item too, 16 pixels wide."""
    path = os.path.join(G._ns(), "textures", "item", "legendy", "zbroja", "ikona", f"{armor.id}_{part}.png")
    return Image.open(path).convert("RGBA")


def _lines(name, size, width):
    """The words on one line, or on two as evenly as they go."""
    if L.width_of(name, size) <= width:
        return (name,)
    words = name.split(" ")
    ways = [(" ".join(words[:i]), " ".join(words[i:])) for i in range(1, len(words))]
    return min(ways, key=lambda way: max(L.width_of(w, size) for w in way))


def _row(image, armor, row):
    box = x0, y0, x1, y1 = row_box(row)
    L.panel(image, box, "#22335F", "#121C38", "#3E568C", 2.4)
    L.panel(image, (x0 + .75, y0 + .75, x0 + 17.25, y1 - .75), L.mix("#24366A", armor.color, .42), L.mix("#16223F", armor.color, .18),
            L.mix("#3E568C", armor.color, .4), 2)
    image.alpha_composite(icon(armor, PARTS[row]), (s(x0 + 1), s(y0 + .75)))
    left, room = x0 + 19.6, BUTTON[0] - x0 - 21
    lines = _lines(armor.parts[row], 5.2, room)
    for words, y in zip(lines, ((y1 - y0) / 2 + .1,) if len(lines) == 1 else (5.6, 12)):
        L.text(image, (left, y0 + y), words, L.fitting(words, room, 5.2), L.WHITE, "lm")


def window_set(k, picture):
    armor = SETS[k]
    image = Q.base(tone=L.mix(portraits.TONES[armor.zone][0], armor.color, .12))
    L.text(image, (10, Q.TITLE_Y), armor.title, L.fitting(armor.title, 93, 7.6), L.mix(armor.color, "#FFFFFF", .55), "lm")
    L.put(image, L.crystal(), (162.4, 10), 8, 8)
    _paste(image, picture, Q.CARD_BOX, L.mix("#46609A", armor.color, .5), 3)
    for row in range(len(PARTS)):
        _row(image, armor, row)
    Q._strip(image)
    return image


# ---- what is laid over them -----------------------------------------------------------------------------------------------


def _tile_frame(color):
    def paint(image):
        x0, y0, x1, y1 = tile_box(0)
        ImageDraw.Draw(image).rounded_rectangle((s(x0), s(y0), s(x1) - 1, s(y1) - 1), radius=s(2.6), outline=G.rgb(color), width=4)
    return paint


def _veil(image):
    """A set the player has nothing of stands in the dark; its name does not."""
    x0, y0, x1, y1 = tile_box(0)
    w, h = s(x1) - s(x0) - 4, s(y1) - s(y0) - 4
    veil = Image.new("L", (1, h))
    for y in range(h):
        veil.putpixel((0, y), round(150 * min(1, max(0, (.74 - y / h) / .2))))
    shape = Image.new("L", (w, h), 0)
    ImageDraw.Draw(shape).rounded_rectangle((0, 0, w - 1, h - 1), radius=s(2.2), fill=255)
    dark = Image.new("RGBA", (w, h), G.rgb("#0B1226"))
    dark.putalpha(Image.composite(veil.resize((w, h)), Image.new("L", (w, h), 0), shape))
    image.alpha_composite(dark, (s(x0) + 2, s(y0) + 2))


def _badge(words, tone, color=L.WHITE, picture=None):
    """A small plate in the upper right corner of a tile."""
    def paint(image):
        x0, y0, x1, y1 = tile_box(0)
        size = 4.7
        wide = L.width_of(words, size) + 4.4 + (6 if picture else 0)
        box = (x1 - 1.5 - wide, y0 + 1.5, x1 - 1.5, y0 + 9)
        L.panel(image, box, *tone, 2)
        if picture:
            L.put(image, picture() if callable(picture) else picture, (box[0] + 4.6, y0 + 5.2), 5.4, 5.4)
        L.text(image, (box[2] - 2, y0 + 5.4), words, size, color, "rm")
    return paint


DARK, LIT, FORGE = ("#22315A", "#131D38", "#5C76B4"), ("#1F7A4C", "#144A34", "#64E99B"), ("#9A6A16", "#5E3B0C", "#FFD565")


def _small_tick():
    def paint(d, u):
        _line(d, u, ((10, 54), (38, 82), (90, 20)), "#FFFFFF", 22)
    return L._drawing(100, 100, paint)


# How many parts the player has of a set of which nothing is worn, how many they wear of another one, that a part can be
# forged, and the dungeon from which on a set can be found (ArmorArt.badge).
BADGES = ([_badge(f"{n}/4", DARK) for n in range(5)] + [_badge(f"{n}/4", LIT, picture=_small_tick) for n in range(1, 5)]
          + [_badge("wykuj", FORGE, "#FFF3D0", hammer)]
          + [_badge(f"loch {5 * armor.zone + 1}", DARK, "#C9D6F5", lock) for armor in SETS])


def _note(words, picture=None):
    """On the card of the dummy, over its head."""
    def paint(image):
        size = 5
        wide = L.width_of(words, size) + 5 + (8 if picture else 0)
        box = (CX - wide / 2, Y0 + 2.6, CX + wide / 2, Y0 + 11.4)
        L.panel(image, box, "#2E2450", "#1B1536", "#B79BFF", 2.2)
        if picture:
            L.put(image, picture(), (box[0] + 6, Y0 + 7), 7, 7)
        L.text(image, (box[2] - 2.4, Y0 + 7.2), words, size, "#E9DCFF", "rm")
    return paint


def _sign(k):
    y0, y1 = Q.STRIP_BOX[1], Q.STRIP_BOX[3]
    return lambda image: L.put(image, SIGNS[k], (4.6, (y0 + y1) / 2), 8.6, 8.6)


def _row_frame(image):
    x0, y0, x1, y1 = row_box(0)
    ImageDraw.Draw(image).rounded_rectangle((s(x0), s(y0), s(x1) - 1, s(y1) - 1), radius=s(2.4), outline=G.rgb("#4FC486"), width=3)


def _icon_veil(image):
    """A part the player does not have."""
    x0, y0, _, y1 = row_box(0)
    d = ImageDraw.Draw(image)
    d.rounded_rectangle((s(x0 + .75), s(y0 + .75), s(x0 + 17.25) - 1, s(y1 - .75) - 1), radius=s(2), fill=G.rgb("#0B1226", 118))


def _button_box():
    x0, y0, x1, y1 = row_box(0)
    return BUTTON[0], y0 + 1.1, BUTTON[1], y1 - .9


def _forge(on):
    """Java writes the price before the crystal."""
    def paint(image):
        box = x0, y0, x1, y1 = _button_box()
        tone = Q.GREEN if on else Q.GREY
        L.panel(image, box, tone[0], L.mix(tone[0], L.TILE_LOW, .55), tone[1], 2.4)
        L.text(image, ((x0 + x1) / 2, y0 + 4.3), "Wykuj", 5, L.WHITE if on else "#C9D2E8")
        L.put(image, L.crystal(), (160.4, y0 + 10.8), 5.4, 5.4)
    return paint


def _state_worn(image):
    x0, y0, x1, y1 = _button_box()
    w = 6.2 + L.width_of("na sobie", 4.9)
    x, y = (x0 + x1) / 2 - w / 2, (y0 + y1) / 2
    Q.tick(image, x + 2.4, y, 2.5)
    ink(image, (x + 6.2, y + .2), "na sobie", 4.9, "#8FF0B4", "lm")


def _state_gift(image):
    x0, y0, x1, y1 = _button_box()
    for words, y in (("dostaniesz", 4), ("za loch 1", 10.6)):
        ink(image, ((x0 + x1) / 2, y0 + y), words, 4.6, Q.PALE)


# What the right end of a row says: worn, a button that puts the part on, the forge open and shut, a gift (ArmorBook.State).
STATES = [_state_worn, lambda image: Q.button(image, _button_box(), "Załóż", Q.GREEN, 5.6), _forge(True), _forge(False), _state_gift]


def _shards(count):
    def paint(image):
        for k in range(count or FRAGMENTS):
            L.put(image, shard(count > 0), (CX + 9.2 * (k - (FRAGMENTS - 1) / 2), Y0 + 57.2), 7.8, 7.8, shadow=count > 0)
    return paint


def _complete(image):
    Q.tick(image, CX, Y0 + 57.2, 4)


def _wide(head, under, tone, picture=None, colors=(L.WHITE, "#C9E6F8")):
    """The large button in the last row."""
    def paint(image):
        box = x0, y0, x1, y1 = L.box_of(46, 52)
        L.panel(image, box, tone[0], L.mix(tone[0], L.TILE_LOW, .55), tone[1], 2.4)
        mid = (x0 + x1) / 2
        if under is None:
            if picture is None:
                L.text(image, (mid, (y0 + y1) / 2 + .3), head, L.fitting(head, x1 - x0 - 6, 7.2), colors[0])
            else:
                _pair(image, mid, (y0 + y1) / 2 + .3, picture(), head, 6.2, colors[0], 3)
            return
        wide = max(L.width_of(head, 6), L.width_of(under, 4.8))
        left = mid - wide / 2 + (7 if picture else 0)
        if picture:
            L.put(image, picture(), (left - 10, (y0 + y1) / 2), 13, 12)
        L.text(image, (left + wide / 2, y0 + 5.7), head, 6, colors[0])
        L.text(image, (left + wide / 2, y0 + 12.5), under, 4.8, colors[1])
    return paint


def _map():
    import legendy_gui_maps
    return legendy_gui_maps.scroll()


def _from(armor):
    return 5 * armor.zone + 1


FOUND = [armor for armor in SETS if armor.id != "goblin"]       # those made of fragments
# The large button: puts on the whole set or the parts there are; the set is whole and worn; there are fragments enough;
# where the first set comes from; where fragments come from, for each set, then the same while that region is shut (ArmorArt.wide).
WIDE = ([_wide(words, None, Q.GREEN) for words in ("Załóż komplet", "Załóż część", "Załóż 2 części", "Załóż 3 części")]
        + [_wide("Masz na sobie cały komplet", None, ("#1B4A3A", "#3E9A70"), _small_tick, ("#A9F5C8", None)),
           _wide("Masz dość fragmentów na resztę", None, L.SLATE, None, ("#C9D6F5", None)),
           _wide("Wygraj loch 1", "dostaniesz cały komplet", L.TEAL, _map)]
        + [_wide("Zdobądź fragmenty", f"lochy {_from(a)}–{_from(a) + 4}", L.TEAL, _map) for a in FOUND]
        + [_wide("Zdobądź fragmenty", f"od lochu {_from(a)}", Q.GREY, lock, ("#C9D2E8", "#A9B6D4")) for a in FOUND])

ROWS = tuple(17 + 18 * row for row in range(4))
WORDS = [Q._words_strip("Nie masz jeszcze zbroi", "Wygraj pierwszy loch, a dostaniesz cały komplet."),
         Q._words_strip("Nie masz na sobie zbroi", "Kliknij zestaw prawym przyciskiem, a go założysz.")]


def _sheets():
    """(name, box, painters, tops), the order of ArmorArt.Sheet."""
    return (
        # The tiles, the first one's in every one of these; the second height is the second row of tiles.
        ("veil", (61, 17, 36, 36), [_veil], (17, 53)),
        ("frame", (61, 17, 36, 36), [_tile_frame("#64E99B"), _tile_frame("#FFD565")], (17, 53)),
        ("badge", (61, 18, 36, 9), BADGES, (18, 54)),
        ("note", (7, 19, 54, 11), [_note("zdjęta", shut_eye), _note("brak zbroi")], (19,)),
        # What the armour gives.
        ("sign", (0, 90, 10, 17), [_sign(k) for k in range(len(SIGNS))], (90,)),
        ("words", (7, 89, 163, 18), WORDS, (89,)),
        ("armor", (25, 107, 54, 18), [lambda image, k=k: _look(image, ARMOR, k) for k in (OFF, NOTHING)], (107,)),
        ("shop", (97, 107, 54, 18), [lambda image, k=k: _look(image, SHOP, k) for k in (OFF, NOTHING)], (107,)),
        # One set: its four parts, the fragments, the large button.
        ("row", (61, 17, 109, 18), [_row_frame], ROWS),
        ("icon_veil", (61, 17, 19, 18), [_icon_veil], ROWS),
        ("state", (133, 17, 36, 18), STATES, ROWS),
        ("shards", (15, 69, 39, 11), [_shards(n) for n in range(FRAGMENTS + 1)] + [_complete], (69,)),
        ("wide", (25, 107, 126, 18), WIDE, (107,)),
    )


def windows():
    """number -> picture"""
    pictures = portraits.pictures()
    out = {ALL: window_all([bust for bust, _ in pictures])}
    for k, (_, whole) in enumerate(pictures):
        out[CARD + k] = window_set(k, whole)
    return out


def build(_=None):
    for index, image in windows().items():
        G.window("team", index, image)
    G._json({"providers": sheets.font(FONT, FIRST, _sheets(), G._save)}, "font", FONT + ".json")


def preview(folder):
    os.makedirs(folder, exist_ok=True)
    for index, image in windows().items():
        image.save(os.path.join(folder, f"window_{index}.png"))

    def save(image, *path):
        ground = Image.new("RGBA", image.size, G.rgb("#17264A"))
        ground.alpha_composite(image)
        ground.save(os.path.join(folder, path[-1]))
    sheets.font(FONT, FIRST, _sheets(), save)


if __name__ == "__main__":
    preview(sys.argv[1])
