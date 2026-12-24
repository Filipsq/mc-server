"""The bestiary: ten painted pages, one for every region (area "common" of legendy_gui.py, windows 0..9; Java:
StationScreen).

Until 2026-12-24 the enemies were bare item models in wells of one slot: whatever was larger than 16 pixels was cut off
and of the boss there was only one bone. Fiq: "postacie się nie mieszczą i nie widać bossa". Now everybody is part of the
picture, whole, and Java only writes the tooltips.

Preview: python3 legendy_gui_bestiary.py <folder>
"""
import os
import re
import sys

from PIL import Image, ImageDraw, ImageFilter

import legendy_figures as figures
import legendy_gui as G
import legendy_gui_look as L

SOURCE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "legendy", "src", "main", "java", "pl", "mchosting",
                      "server", "legendy")
# Every region: the colour at the top of the card of its boss, its light.
TONES = (("#2C6A3C", "#9BEA74"), ("#8A6222", "#FFD775"), ("#2A6892", "#A6E6FF"), ("#146E78", "#63E8DE"), ("#74304E", "#FF9DBB"),
         ("#7C321C", "#FF9E55"), ("#1F6A50", "#83F0B8"), ("#553A8E", "#DDA6FF"), ("#2B4C92", "#9CC2FF"), ("#402C7C", "#BFA4FF"))
BOSS_BOX = L.box_of(0, 30)                  # columns 0..3, rows 0..3
FOE_SLOTS = (4, 5, 6, 7, 8, 22, 23, 24, 25, 26)     # the upper slot of every enemy (StationScreen.FOES); he fills two
STRIP_BOX = L.box_of(36, 44)
PAGER_BOX = L.box_of(48, 50)


def s(v):
    return L.s(v)


def _list(file, name):
    """The texts of a String[] of the plugin."""
    with open(os.path.join(SOURCE, file), encoding="utf-8") as f:
        code = f.read()
    start = code.index(name + " = {")
    return re.findall(r'"([^"]*)"', code[start:code.index("}", start)])


# ---- what an enemy does: a sign for each of the ten roles (Plaza.ROLES) --------------------------------------------------


def _shield(d, u):
    L.poly(d, u, ((50, 2), (92, 16), (92, 54), (74, 80), (50, 98), (26, 80), (8, 54), (8, 16)), "#E8F0FF")
    L.poly(d, u, ((50, 16), (78, 26), (78, 53), (64, 71), (50, 82)), "#5A8CE0")
    L.poly(d, u, ((50, 16), (22, 26), (22, 53), (36, 71), (50, 82)), "#86B2FA")


def _bow(d, u):
    d.arc((-34 * u, 4 * u, 66 * u, 96 * u), -66, 66, fill="#E0964A", width=round(12 * u))
    d.line((36 * u, 8 * u, 36 * u, 92 * u), fill="#F1F5FF", width=round(5 * u))
    d.line((8 * u, 50 * u, 84 * u, 50 * u), fill="#F1F5FF", width=round(8 * u))
    L.poly(d, u, ((74, 32), (99, 50), (74, 68)), "#F1F5FF")


def _heal(d, u):
    d.rounded_rectangle((35 * u, 6 * u, 65 * u, 94 * u), radius=7 * u, fill="#64E99B")
    d.rounded_rectangle((6 * u, 35 * u, 94 * u, 65 * u), radius=7 * u, fill="#64E99B")
    d.rounded_rectangle((35 * u, 6 * u, 46 * u, 50 * u), radius=6 * u, fill="#C2FFD9")


def _daggers(d, u):
    for turn in (45, -45):
        L.blade(d, u * .84, turn, 58)


def _bomb(d, u):
    d.line([(60 * u, 28 * u), (70 * u, 12 * u), (86 * u, 14 * u)], fill="#C99A5B", width=round(8 * u), joint="curve")
    d.ellipse((8 * u, 24 * u, 82 * u, 98 * u), fill="#7384A8")
    d.ellipse((13 * u, 29 * u, 77 * u, 93 * u), fill="#465573")
    d.ellipse((24 * u, 38 * u, 42 * u, 54 * u), fill="#C9D6F5")
    L.poly(d, u, [(88 + r * c, 14 + r * v) for r, c, v in ((15, 0, -1), (5, .7, -.7), (15, 1, 0), (5, .7, .7), (15, 0, 1), (5, -.7, .7),
                                                              (15, -1, 0), (5, -.7, -.7))], "#FFC23D")


def _rage(d, u):
    # Two arrows that point up: he gets faster.
    for y, color in ((0, "#FFB454"), (40, "#FF7A4A")):
        L.poly(d, u, ((50, 6 + y), (94, 42 + y), (94, 60 + y), (50, 28 + y), (6, 60 + y), (6, 42 + y)), color)


def _gem(d, u):
    L.poly(d, u, ((24, 10), (76, 10), (98, 38), (50, 94), (2, 38)), "#23A6F0")
    L.poly(d, u, ((24, 10), (50, 38), (2, 38)), "#A8F0FF")
    L.poly(d, u, ((24, 10), (76, 10), (50, 38)), "#E8FCFF")
    L.poly(d, u, ((30, 38), (70, 38), (50, 94)), "#7FE3FF")


def _wand(d, u):
    d.line((10 * u, 92 * u, 58 * u, 44 * u), fill="#A6703C", width=round(14 * u))
    L.poly(d, u, [(66 + r * c, 34 + r * v) for r, c, v in ((34, 0, -1), (10, .7, -.7), (34, 1, 0), (10, .7, .7), (34, 0, 1), (10, -.7, .7),
                                                              (34, -1, 0), (10, -.7, -.7))], "#E0A6FF")
    d.ellipse((56 * u, 24 * u, 76 * u, 44 * u), fill="#FFFFFF")


def _paw(d, u):
    for x, y, r in ((15, 44, 13), (38, 20, 14), (62, 20, 14), (85, 44, 13)):
        d.ellipse(((x - r) * u, (y - r) * u, (x + r) * u, (y + r) * u), fill="#FFD873")
    L.poly(d, u, ((50, 42), (74, 60), (84, 82), (68, 95), (50, 89), (32, 95), (16, 82), (26, 60)), "#FFD873")


def _sword(d, u):
    def p(x, y):
        k = .7071
        return 50 + k * (x - y), 50 + k * (x + y)
    for part, color in ((((-10, 18), (-10, -50), (0, -64), (0, 18)), "#F4FAFF"), (((10, 18), (10, -50), (0, -64), (0, 18)), "#8FC4F5"),
                        (((-26, 16), (26, 16), (26, 29), (-26, 29)), "#FFC846"), (((-6, 29), (6, 29), (6, 60), (-6, 60)), "#C9831F")):
        L.poly(d, u, [p(x, y) for x, y in part], color)


ROLE_SIGNS = (_shield, _bow, _heal, _daggers, _bomb, _rage, _gem, _wand, _paw, _sword)


# ---- the pages ----------------------------------------------------------------------------------------------------------


def _light(image, x, y, w, h, color, alpha):
    """A soft light; made small, it is blurred anyway."""
    k = 8
    small = Image.new("L", (s(w) // k + 1, s(h) // k + 1), 0)
    ImageDraw.Draw(small).ellipse((small.width * .2, small.height * .2, small.width * .8, small.height * .8), fill=alpha)
    small = small.filter(ImageFilter.GaussianBlur(min(small.size) / 9)).resize((s(w), s(h)), Image.BICUBIC)
    layer = Image.new("RGBA", small.size, G.rgb(color))
    layer.putalpha(small)
    L._over(image, layer, (s(x - w / 2), s(y - h / 2)))


def _inside(image, box, paint):
    """Paints on a part of the picture only."""
    x0, y0, x1, y1 = (s(v) for v in box)
    part = image.crop((x0, y0, x1, y1))
    paint(part, x0 / G.SCALE, y0 / G.SCALE)
    image.paste(part, (x0, y0))


def _stand(image, picture, x, feet):
    """A figure on its feet, not enlarged or shrunk."""
    L._over(image, picture, (round(x * G.SCALE - picture.width / 2), round(feet * G.SCALE) - picture.height))


def _boss(image, zone, name):
    x0, y0, x1, y1 = box = BOSS_BOX
    top, light = TONES[zone]
    mid, feet = (x0 + x1) / 2, y1 - 15
    L.panel(image, box, L.mix(top, "#FFFFFF", .04), L.TILE_LOW, light, 3)

    def paint(part, left, upper):
        _light(part, mid - left, y0 + 30 - upper, 84, 74, light, 120)
        _light(part, mid - left, feet - 1 - upper, 70, 13, "#040814", 235)
        _stand(part, figures.figure(figures.boss(zone, figures.PORTRAIT[zone]), s(66), s(52)), mid - left, feet + .6 - upper)
    _inside(image, (x0 + .6, y0 + .6, x1 - .6, y1 - .6), paint)
    L.text(image, (mid, y1 - 9.6), name, L.fitting(name, x1 - x0 - 5, 6.2), "#FFE08A")
    L.text(image, (mid, y1 - 3.6), "Boss krainy", 4.4, "#C9D6F5")


def _foe(image, zone, i):
    slot = FOE_SLOTS[i]
    x0, y0, x1, y1 = box = L.box_of(slot, slot + 9)
    top, light = TONES[zone]
    mid, feet = (x0 + x1) / 2, y0 + 25.6
    L.panel(image, box, L.mix("#2A3C6C", top, .35), "#121C38", L.mix("#46609A", light, .25), 2.2)

    def paint(part, left, upper):
        _light(part, mid - left, y0 + 13 - upper, 26, 26, light, 80)
        _light(part, mid - left, feet - .4 - upper, 17, 4.4, "#040814", 235)
        _stand(part, figures.figure(figures.foe(10 * zone + i), s(16.8), s(23.6)), mid - left, feet + .4 - upper)
    _inside(image, (x0 + .5, y0 + .5, x1 - .5, y1 - .5), paint)
    L.put(image, L._drawing(100, 100, ROLE_SIGNS[i]), (mid, y1 - 4.6), 6.6, 6.6)


def page(zone):
    names, region = _list("Battle.java", "BOSSES"), _list("Atlas.java", "REGIONS")[zone]
    attack, advice = _list("Hazard.java", "CALLS")[zone].split(" • ")
    top, light = TONES[zone]
    image = L.window()
    L.panel(image, (4, 3.5, G.W - 4, 16.5), L.mix(L.HEAD, top, .6), L.mix(L.HEAD_LOW, top, .3), L.mix(L.HEAD_EDGE, light, .4), 2.8)
    L.put(image, book(), (14, 10), 11, 10.5)
    L.text(image, (24.5, 10.4), region, 7.6, L.WHITE, "lm")
    L.text(image, (167, 10.5), "Bestiariusz", 5.4, L.mix(light, "#FFFFFF", .3), "rm")
    _boss(image, zone, names[zone])
    for i in range(10):
        _foe(image, zone, i)
    x0, y0, x1, y1 = STRIP_BOX
    L.panel(image, STRIP_BOX, "#1B2B50", "#121D38", "#34507F", 2.6)
    L.put(image, warning(), (x0 + 9.5, y0 + 8.2), 11.5, 11)
    L.text(image, (x0 + 18.5, y0 + 5.4), f"Najgroźniejszy atak: {attack}", 5.6, "#FFD873", "lm")
    how = advice[0].upper() + advice[1:]
    L.text(image, (x0 + 18.5, y0 + 12.1), how, L.fitting(how, x1 - x0 - 22, 4.9), "#C9D6F5", "lm")
    L.text(image, ((PAGER_BOX[0] + PAGER_BOX[2]) / 2, (PAGER_BOX[1] + PAGER_BOX[3]) / 2 + .3), f"kraina {zone + 1} z 10", 5.4, "#C9D6F5")
    return image


def book():
    """The bestiary itself: a red book with a skull."""
    def paint(d, u):
        d.rounded_rectangle((8 * u, 4 * u, 92 * u, 96 * u), radius=8 * u, fill="#7E2433")
        d.rounded_rectangle((16 * u, 4 * u, 92 * u, 96 * u), radius=8 * u, fill="#C23B4E")
        d.rectangle((16 * u, 4 * u, 24 * u, 96 * u), fill="#7E2433")
        d.ellipse((33 * u, 20 * u, 81 * u, 64 * u), fill="#FFF3DA")
        d.rounded_rectangle((44 * u, 52 * u, 70 * u, 78 * u), radius=4 * u, fill="#FFF3DA")
        for x in (47, 67):
            d.ellipse(((x - 7) * u, 36 * u, (x + 7) * u, 51 * u), fill="#5A1826")
        for x in (52, 60):
            d.rectangle((x * u, 66 * u, (x + 3) * u, 78 * u), fill="#5A1826")
    return L._drawing(100, 100, paint)


def warning():
    def paint(d, u):
        d.line([(x * u, y * u) for x, y in ((50, 12), (91, 85), (9, 85), (50, 12))], fill="#FFB02E", width=round(14 * u), joint="curve")
        L.poly(d, u, ((50, 12), (91, 85), (9, 85)), "#FFC846")
        d.rounded_rectangle((45 * u, 34 * u, 55 * u, 63 * u), radius=4 * u, fill="#33230A")
        d.ellipse((44 * u, 68 * u, 56 * u, 80 * u), fill="#33230A")
    return L._drawing(100, 100, paint)


def build(g):
    for zone in range(10):
        G.window("common", zone, page(zone))


if __name__ == "__main__":
    folder = sys.argv[1]
    os.makedirs(folder, exist_ok=True)
    for zone in range(10) if len(sys.argv) < 3 else map(int, sys.argv[2].split(",")):
        page(zone).save(os.path.join(folder, f"bestiary{zone}.png"))
