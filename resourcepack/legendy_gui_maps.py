"""Mapa lochów: a painted window for each of the ten regions (area "menu" of legendy_gui.py, windows 3..12) and what is laid
over it, the font ``mchosting:legendy_mapa`` (Java: MapScreen, MapArt). The landscapes are in legendy_maps.py.

Until 2026-12-24 the maps were flat drawings. Fiq: "mapki też do poprawy bo słabej jakości są".

On the window every dungeon has its name; the medal over it is an item that shows whether it is done, next or locked. The
button is grey and says what opens the region. Java lays over it: the chosen dungeon, and the button that starts it.

Preview: python3 legendy_gui_maps.py <folder> [regions]
"""
import math
import os
import sys

from PIL import Image, ImageDraw, ImageFilter

import cores
import legendy_gui as G
import legendy_gui_duo as duo
import legendy_gui_look as L
import legendy_gui_sheets as sheets
import legendy_gui_squad as Q
import legendy_maps as maps

FIRST = 3                                   # window of the first region (MenuArt.MAP_FIRST)
FONT = "legendy_mapa"
ROOMS = ("Brama", "Krypta", "Labirynt", "Skarbiec", "Cytadela")         # Atlas.ROOMS
NAMES = [f"{dungeon + 1} {ROOMS[dungeon % 5]}" for dungeon in range(50)]
SCENE_BOX = L.box_of(0, 44)
BUTTON = L.box_of(48, 50)
GOLD, GOLD_LOW, GOLD_EDGE, INK = "#FFD565", "#E99E2A", "#FFF3BE", "#3A1C06"
# A name under its dungeon: from the middle of the medal down to the plate, its height, the size of the letters.
LABEL_TOP, LABEL_HIGH, LABEL_SIZE = 9.6, 6.6, 4.9


def s(v):
    return L.s(v)


def center(slot):
    return 16 + 18 * (slot % 9), 26 + 18 * (slot // 9)


def scroll():
    """A map: a sheet with a way to a red cross."""
    def paint(d, u):
        L.poly(d, u, ((6, 20), (38, 8), (72, 22), (112, 8), (112, 82), (72, 96), (38, 82), (6, 94)), "#7A4A1E")
        L.poly(d, u, ((10, 23), (38, 13), (38, 78), (10, 88)), "#F2D9A0")
        L.poly(d, u, ((38, 13), (72, 27), (72, 91), (38, 78)), "#DDBB78")
        L.poly(d, u, ((72, 27), (108, 14), (108, 78), (72, 91)), "#F7E4B4")
        L.poly(d, u, ((10, 62), (24, 50), (38, 60), (38, 78), (10, 88)), "#8CC76A")
        L.poly(d, u, ((86, 21), (108, 14), (108, 36), (94, 40)), "#6FB7E8")
        for x, y in ((21, 41), (33, 36), (46, 42), (56, 54), (68, 60)):
            d.ellipse(((x - 4) * u, (y - 4) * u, (x + 4) * u, (y + 4) * u), fill="#6B3A14")
        for a, b in (((80, 48), (98, 66)), ((98, 48), (80, 66))):
            d.line([(x * u, y * u) for x, y in (a, b)], fill="#D8262E", width=round(8 * u))
    return L._drawing(168, 140, paint)


def _plate(image, cx, top, words, tone, color, shadow=True):
    half = L.width_of(words, LABEL_SIZE) / 2 + 2.9
    L.panel(image, (cx - half, top, cx + half, top + LABEL_HIGH), *tone, 1.9)
    if shadow:
        L.text(image, (cx, top + LABEL_HIGH / 2 + .1), words, LABEL_SIZE, color)
    else:
        font = G.font(LABEL_SIZE)
        y = G.steady(s(top + LABEL_HIGH / 2 + .1), words, font, "mm")
        ImageDraw.Draw(image).text((s(cx), y), words, font=font, anchor="mm", fill=G.rgb(color))


def _name(image, region, room):
    """The dark plate with the name of a dungeon; that of the citadel is red and gold."""
    cx, cy = center(maps.TEMPLATES[region % 3][room])
    tone, color = (("#5A1B28", "#2E1020", "#F2BC5A"), "#FFE3A0") if room == 4 else (("#1C2C55", "#0E1830", "#6A8CD0"), L.WHITE)
    _plate(image, cx, cy + LABEL_TOP, NAMES[5 * region + room], tone, color)


def _disc(image, cx, cy):
    """What a medal lies on: a dark disc with a soft shadow, so that it stands out from every ground."""
    layer = Image.new("RGBA", image.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    d.ellipse((s(cx - 9.6), s(cy - 8.4), s(cx + 9.6), s(cy + 10.6)), fill=(4, 8, 22, 190))
    layer = layer.filter(ImageFilter.GaussianBlur(5))
    ImageDraw.Draw(layer).ellipse((s(cx - 8.4), s(cy - 8.4), s(cx + 8.4), s(cy + 8.4)), fill=G.rgb("#0B1430"), outline=G.rgb("#8FA9E0"), width=2)
    image.alpha_composite(layer)


def _button(image, tone, first, second, colors=(L.WHITE, "#C9D6F5"), picture=None):
    x0, y0, x1, y1 = BUTTON
    L.panel(image, BUTTON, tone[0], L.mix(tone[0], L.TILE_LOW, .5), tone[1], 2.4)
    if picture is not None:
        L.put(image, picture, (x0 + 7.4, (y0 + y1) / 2), 11.5, 11.5)
    left, right = x0 + (14.6 if picture is not None else 3), x1 - 2
    if second is None:
        L.text(image, (left, y0 + 5.3), first, 6, colors[0], "lm")
        return
    for y, words, size, color in ((5.3, first, 5.8, colors[0]), (11.9, second, 4.8, colors[1])):
        L.text(image, ((left + right) / 2 if picture is None else left, y0 + y), words, L.fitting(words, right - left, size), color,
               "mm" if picture is None else "lm")


def window(region):
    image = L.window()
    L.panel(image, (4, 3.5, G.W - 4, 16.5), L.mix(L.HEAD, L.MAP[0], .6), L.mix(L.HEAD_LOW, L.MAP[0], .3), L.mix(L.HEAD_EDGE, L.MAP[1], .4), 2.8)
    L.put(image, scroll(), (15.5, 10), 17, 12)
    name = Q.AREAS[region]
    L.text(image, (27, 10.4), name, L.fitting(name, 69, 7.6), L.WHITE, "lm")
    L.text(image, (133.4, 10.8), f"kraina {region + 1}/10", 4.8, "#A9DDF5", "rm")
    Q.tick(image, 138.6, 10, 2.9)                                           # before the number of dungeons that are done
    x0, y0, x1, y1 = (s(v) for v in SCENE_BOX)
    picture = maps.scene(region).crop((0, 0, x1 - x0, y1 - y0))
    mask = Image.new("L", picture.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, picture.width - 1, picture.height - 1), radius=s(3), fill=255)
    image.paste(picture, (x0, y0), mask)
    ImageDraw.Draw(image).rounded_rectangle((x0, y0, x1 - 1, y1 - 1), radius=s(3), outline=G.rgb("#F2BC5A"), width=3)
    for slot in maps.TEMPLATES[region % 3]:
        _disc(image, *center(slot))
    for room in range(5):
        _name(image, region, room)
    # Nobody sees the grey button of the first region: it is always open.
    _button(image, duo.GREY, "Zamknięte", f"ukończ loch {max(1, 5 * region)}", ("#C9D2E8", "#A9B6D4"))
    return image


# ---- what is laid over it -----------------------------------------------------------------------------------------------


def _ring(image):
    """The golden ring round a medal in row 1 with its middle at x = 22."""
    cx, cy = 22, center(9)[1]
    light = Image.new("RGBA", image.size, G.rgb("#FFC63C", 0))
    ImageDraw.Draw(light).ellipse((s(cx - 11.2), s(cy - 11.2), s(cx + 11.2), s(cy + 11.2)), outline=G.rgb("#FFC63C"), width=s(1.6))
    light = light.filter(ImageFilter.GaussianBlur(5))
    for _ in range(2):
        image.alpha_composite(light)
    big = Image.new("RGBA", (s(24) * 4, s(24) * 4), (0, 0, 0, 0))
    d, m, k = ImageDraw.Draw(big), s(12) * 4, s(1) * 4
    for r, width, color in ((11.4, 3.2, "#6B3A08"), (10.9, 2.3, GOLD_LOW), (10.9, 1.3, GOLD), (10.6, .5, GOLD_EDGE)):
        d.ellipse((m - r * k, m - r * k, m + r * k - 1, m + r * k - 1), outline=G.rgb(color), width=round(width * k))
    for turn in range(4):                                                   # four points on the ring
        a = math.pi / 4 + turn * math.pi / 2
        for tip, foot, half, color in ((13.2, 9.8, 3, "#6B3A08"), (12.4, 10.2, 2, GOLD_EDGE)):
            d.polygon([(m + k * (r * math.cos(a) - w * math.sin(a)), m + k * (r * math.sin(a) + w * math.cos(a)))
                       for r, w in ((tip, 0), (foot, half), (foot, -half))], fill=G.rgb(color))
    big = big.resize((s(24), s(24)), Image.LANCZOS)
    image.alpha_composite(big, (s(cx - 12), s(cy - 12)))


def _chosen(dungeon):
    """The golden plate over the name under that medal."""
    return lambda image: _plate(image, 22, center(9)[1] + LABEL_TOP, NAMES[dungeon], (GOLD, GOLD_LOW, GOLD_EDGE), INK, shadow=False)


def skull():
    def paint(d, u):
        d.ellipse((10 * u, 2 * u, 90 * u, 74 * u), fill="#F4EDDC")
        d.rounded_rectangle((28 * u, 56 * u, 72 * u, 96 * u), radius=7 * u, fill="#F4EDDC")
        for x in (32, 68):
            d.ellipse(((x - 13) * u, 28 * u, (x + 13) * u, 55 * u), fill="#4A0D18")
            d.ellipse(((x - 5) * u, 37 * u, (x + 5) * u, 47 * u), fill="#FF5A4A")
        L.poly(d, u, ((50, 52), (57, 66), (43, 66)), "#4A0D18")
        for x in (38, 50, 62):
            d.rectangle(((x - 1.8) * u, 76 * u, (x + 1.8) * u, 97 * u), fill="#4A0D18")
    return L._drawing(120, 120, paint)


def _enter(tone, first, second, picture, colors=(L.WHITE, "#C9D6F5")):
    return lambda image: _button(image, tone, first, second, colors, picture)


def _place(dungeon):
    """The dungeon on the button, under "Wejdź"."""
    x0, y0, x1, _ = BUTTON
    return lambda image: Q.ink(image, (x0 + 14.6, y0 + 11.9), NAMES[dungeon], L.fitting(NAMES[dungeon], x1 - x0 - 16.4, 4.8), "#E4F6EA", "lm")


def _night(image):
    """The right half of the title bar while one picks the dungeon of a nightmare."""
    L.panel(image, (98.4, 4.8, 170.4, 15.2), "#8E2438", "#4A1024", "#FF8A7A", 2.2)
    L.put(image, skull(), (106, 10), 8, 8)
    L.text(image, (112.6, 10.4), "Koszmar", 6, "#FFE0D8", "lm")
    L.text(image, (167.4, 10.6), "2× życia", 4.8, "#FFB9AE", "rm")


# (name, box, painters, further heights) in the order of MapArt.Sheet.
SHEETS = (
    ("ring", (7, 30, 30, 28), [_ring], (18, 36)),
    ("chosen", (0, 53, 44, 8), [_chosen(dungeon) for dungeon in range(50)], (18, 36)),
    ("enter", (61, 107, 54, 18), [_enter(duo.GREEN, "Wejdź", None, L.crossed()), _enter(duo.RED, "Koszmar", None, skull()),
                                  _enter(duo.GREY, "Nie teraz", "partner jest niżej", None, ("#C9D2E8", "#FFC98A"))], ()),
    ("place", (75, 115, 40, 9), [_place(dungeon) for dungeon in range(50)], ()),
    ("night", (98, 4, 73, 12), [_night], ()),
)


def _sheets():
    for name, box, painters, further in SHEETS:
        yield name, box, painters, (box[1], *(box[1] + move for move in further))


def build(g):
    for region, image in enumerate(cores.each(window, range(10))):
        G.window("menu", FIRST + region, image)
    G._json({"providers": sheets.font(FONT, 0xE000, _sheets(), G._save)}, "font", FONT + ".json")


# ---- preview ------------------------------------------------------------------------------------------------------------


def shot(region, done, chosen=None, night=False, partner=False):
    """The window as a player with ``done`` dungeons sees it."""
    import legendy_gui_menu as menu
    menu.G = G
    image = window(region)
    slots = maps.TEMPLATES[region % 3]
    chosen = min(done, 5 * region + 4) if chosen is None else chosen
    if done >= 5 * region:
        layer = Image.new("RGBA", image.size, (0, 0, 0, 0))
        _ring(layer)
        _chosen(chosen)(layer)
        slot = slots[chosen % 5]
        L._over(image, layer, (s(center(slot)[0] - 22), s(18 * (slot // 9 - 1))))
        SHEETS[2][2][1 if night else 2 if partner else 0](image)
        if not partner:
            SHEETS[3][2][chosen](image)
    for i, slot in enumerate(slots):
        dungeon = 5 * region + i
        medal = menu.icon_node("done" if dungeon < done else "locked" if dungeon > done else "blocked" if partner else "next")
        x, y = center(slot)
        image.alpha_composite(medal, (s(x - 8), s(y - 8)))
    if night:
        _night(image)
    else:
        L.text(image, (166, 10.4), f"{done}/50", 7.4, "#FFD873", "rm")
    icons = [(45, "back"), (53, "close")] + [(47, "previous")] * (region > 0) + [(51, "next")] * (region < 9)
    for slot, kind in icons:
        x, y = center(slot)
        image.alpha_composite(G.nav_icon(kind).resize((s(16), s(16)), Image.NEAREST), (s(x - 8), s(y - 8)))
    return image


if __name__ == "__main__":
    folder = sys.argv[1]
    os.makedirs(folder, exist_ok=True)
    for region in [int(v) for v in sys.argv[2:]] or range(10):
        shot(region, min(50, 5 * region + 2)).save(os.path.join(folder, f"map_window{region}.png"))
