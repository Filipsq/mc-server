"""The pictures of the guild windows (legendy_gui_guild.py): the point of the guild, what stands on the tiles, the 21
upgrades of the tree, the signs of the chronicle, the medals of the ranking.

They are drawn in the way of legendy_gui_look.py: plain facets in three shades of a colour, big, and shrunk to size.

Preview of all of them: python3 legendy_gui_guild_art.py <picture.png>
"""
import math
import sys
from functools import cache

from PIL import Image, ImageDraw

import legendy_gui_look as L
import legendy_gui_squad as Q

FURY, BASTION = "#FF9A5A", "#7DB4FF"                                       # the light of two of the branches
GOLD, GOLD_LIGHT, GOLD_DARK = "#FFC846", "#FFE79A", "#D98A1E"


def _star(x, y, r, inner=.45, points=5, turn=-90):
    return [(x + (r if i % 2 == 0 else r * inner) * math.cos(math.radians(turn + i * 180 / points)),
             y + (r if i % 2 == 0 else r * inner) * math.sin(math.radians(turn + i * 180 / points))) for i in range(2 * points)]


def _line(d, u, points, color, width):
    """A line with round ends."""
    d.line([(x * u, y * u) for x, y in points], fill=color, width=round(width * u), joint="curve")
    for x, y in (points[0], points[-1]):
        d.ellipse(((x - width / 2) * u, (y - width / 2) * u, (x + width / 2) * u, (y + width / 2) * u), fill=color)


def _disc(d, u, x, y, r, color):
    d.ellipse(((x - r) * u, (y - r) * u, (x + r) * u, (y + r) * u), fill=color)


def _box(d, u, x0, y0, x1, y1, color, radius=0):
    d.rounded_rectangle((x0 * u, y0 * u, x1 * u, y1 * u), radius=radius * u, fill=color)


# ---- signs ---------------------------------------------------------------------------------------------------------------


@cache
def point():
    """The point of the guild: blue enamel with a star in a gold rim (an mcoin is all gold, a crystal has corners)."""
    def paint(d, u):
        _disc(d, u, 50, 53, 47, "#8A5312")
        _disc(d, u, 50, 48, 47.5, GOLD)
        d.chord((2.5 * u, .5 * u, 97.5 * u, 95.5 * u), 140, 320, fill="#FFE38A")
        _disc(d, u, 50, 48, 37, "#2452C4")
        d.chord((13 * u, 11 * u, 87 * u, 85 * u), 140, 320, fill="#4B8DFF")
        L.poly(d, u, _star(50, 50, 29), "#FFFFFF")
    return L._drawing(120, 120, paint)


@cache
def crown():
    return L.crown()


@cache
def star(color="#62D8FF", light="#D8F7FF"):
    def paint(d, u):
        outer = _star(50, 54, 50, .46)
        L.poly(d, u, outer, color)
        for i in range(0, 10, 2):
            L.poly(d, u, ((50, 54), outer[i], outer[i - 1]), light)
    return L._drawing(100, 100, paint)


@cache
def tick(color="#64E99B"):
    return L._drawing(110, 100, lambda d, u: _line(d, u, ((14, 54), (42, 82), (96, 20)), color, 20))


@cache
def swords():
    return L.crossed()


@cache
def lock(color="#C9D6F5", dark="#6E7FA8"):
    def paint(d, u):
        d.arc((24 * u, 4 * u, 76 * u, 70 * u), 180, 360, fill=dark, width=round(13 * u))
        for x in (24, 63):
            d.rectangle((x * u, 36 * u, (x + 13) * u, 52 * u), fill=dark)
        _box(d, u, 12, 46, 88, 97, color, 9)
        _disc(d, u, 50, 66, 8, "#26345C")
        L.poly(d, u, ((46, 68), (54, 68), (57, 86), (43, 86)), "#26345C")
    return L._drawing(100, 100, paint)


@cache
def flag(color="#FF6F7D", light="#FFB3BA", done=False):
    def paint(d, u):
        _box(d, u, 14, 4, 24, 98, "#8A5426", 4)
        _box(d, u, 14, 4, 18, 98, "#C98A4B", 2)
        L.poly(d, u, ((24, 8), (92, 14), (76, 34), (92, 56), (24, 58)), color)
        L.poly(d, u, ((24, 8), (92, 14), (84, 24), (24, 24)), light)
        _disc(d, u, 19, 5, 7, GOLD)
        if done:
            _line(d, u, ((36, 34), (47, 45), (68, 22)), "#FFFFFF", 9)
    return L._drawing(100, 100, paint)


# ---- pictures of the tiles -----------------------------------------------------------------------------------------------


@cache
def tree():
    """The tree of the upgrades with a fruit of each branch."""
    def paint(d, u):
        L.poly(d, u, ((52, 98), (58, 70), (54, 48), (72, 48), (69, 70), (76, 98)), "#8A5426")
        L.poly(d, u, ((52, 98), (58, 70), (54, 48), (62, 48), (63, 72), (62, 98)), "#C98A4B")
        L.poly(d, u, ((60, 66), (38, 52), (42, 46), (62, 56)), "#9C6230")
        L.poly(d, u, ((67, 62), (90, 48), (86, 42), (66, 52)), "#7A4A20")
        for x, y, r, c in ((34, 42, 24, "#1F8A4C"), (92, 42, 23, "#176E3D"), (64, 28, 28, "#1F8A4C"), (64, 46, 22, "#1B7C44"),
                           (32, 37, 19, "#38B866"), (90, 37, 17, "#2AA257"), (62, 22, 23, "#38B866"), (28, 31, 10, "#7CE88F"),
                           (55, 14, 11, "#7CE88F"), (85, 31, 7, "#5CD07C")):
            _disc(d, u, x, y, r, c)
        for x, y, color in ((35, 45, FURY), (64, 37, BASTION), (93, 46, "#FFE07A")):
            _disc(d, u, x, y, 10.5, "#0F3B26")
            _disc(d, u, x, y, 8.6, color)
            _disc(d, u, x - 2.6, y - 3, 3, "#FFFFFF")
    return L._drawing(180, 140, paint)


def _point(picture, x, y, size):
    """A point of the guild on a finished picture (middle and size in its pixels)."""
    one = point().resize((size, size), Image.LANCZOS)
    L._over(picture, one, (round(x - size / 2), round(y - size / 2)))


@cache
def vault():
    """The open chest of the guild, full of points."""
    def back(d, u):
        L.poly(d, u, ((10, 44), (22, 4), (108, 4), (120, 44)), "#7A4519")
        L.poly(d, u, ((18, 42), (28, 10), (102, 10), (112, 42)), "#A5652F")
        L.poly(d, u, ((24, 44), (33, 17), (97, 17), (106, 44)), "#3A1F0C")
        for x in (36, 84):
            L.poly(d, u, ((x, 4), (x + 10, 4), (x + (8 if x > 60 else 12), 44), (x - (-2 if x > 60 else 2), 44)), GOLD)
    picture = L._drawing(234, 180, back)
    for x, y, size in ((62, 70, 46), (172, 70, 46), (92, 56, 50), (142, 56, 50), (117, 72, 56), (48, 84, 40), (186, 84, 40)):
        _point(picture, x, y, size)

    def front(d, u):
        _box(d, u, 8, 46, 122, 98, "#8A5426", 5)
        _box(d, u, 8, 46, 122, 64, "#C47F3E", 5)
        _box(d, u, 8, 56, 122, 66, "#B0713A")
        d.line((8 * u, 82 * u, 122 * u, 82 * u), fill="#6E3F18", width=round(2.4 * u))
        for x in (12, 106):
            _box(d, u, x, 46, x + 12, 98, GOLD_DARK)
            _box(d, u, x, 46, x + 6, 98, GOLD)
        _box(d, u, 8, 46, 122, 51, GOLD, 2)
        _box(d, u, 52, 52, 78, 80, GOLD, 5)
        _box(d, u, 52, 52, 78, 62, GOLD_LIGHT, 5)
        _disc(d, u, 65, 65, 5.4, "#4A2A0E")
        L.poly(d, u, ((62.5, 66), (67.5, 66), (69, 76), (61, 76)), "#4A2A0E")
    picture.alpha_composite(L._drawing(234, 180, front))
    return picture


def _face(d, u, x, y, k, hair, light, skin, eyes, coat, coat_light):
    """Head and shoulders of somebody made of blocks; x, y: the middle of the head."""
    def box(x0, y0, x1, y1, color, radius=0):
        _box(d, u, x + x0 * k, y + y0 * k, x + x1 * k, y + y1 * k, color, radius * k)
    box(-27, 21, 27, 60, coat, 6)
    box(-27, 21, 27, 31, coat_light, 6)
    box(-9, 21, 9, 33, L.mix(skin, "#5A2A12", .25))
    box(-22, -22, 22, 24, skin, 3)
    box(-22, -22, 22, -7, hair, 3)
    box(-22, -22, 22, -17, light, 3)
    box(-22, -14, -15, 9, hair)
    box(15, -14, 22, 9, hair)
    for side in (-1, 1):
        box(side * 9 - 5, -1, side * 9 + 5, 6, "#FFFFFF")
        box(side * 9 - 1 + side - 2, -1, side * 9 + 3 + side - 2, 6, eyes)
    box(-6, 13, 6, 17, L.mix(skin, "#5A1E12", .55), 1)


@cache
def people():
    """Three of a guild, the one in front wears the crown."""
    def paint(d, u):
        _face(d, u, 30, 47, .84, "#6A3B1C", "#8F5530", "#F0BE94", "#2F6FE0", "#1F7A4C", "#35B06F")
        _face(d, u, 126, 47, .84, "#23222E", "#434156", "#C98F66", "#3A2A1C", "#6A3FA6", "#9A6BE0")
        _face(d, u, 78, 56, 1.02, "#C9822A", "#F0B24E", "#FFD2AC", "#1F9A6A", "#2458B8", "#4B8DFF")
        L.poly(d, u, ((56, 34), (52, 8), (66, 20), (78, 2), (90, 20), (104, 8), (100, 34)), GOLD)
        L.poly(d, u, ((56, 34), (52, 8), (66, 20), (78, 2), (78, 34)), GOLD_LIGHT)
        _box(d, u, 55, 29, 101, 37, GOLD_DARK, 2)
        L.poly(d, u, ((78, 18), (84, 25), (78, 32), (72, 25)), "#4FC8FF")
    return L._drawing(218, 140, paint)


@cache
def cup():
    def paint(d, u):
        for x0, x1, a, b in ((2, 46, 90, 300), (74, 118, 240, 90)):
            d.arc((x0 * u, 14 * u, x1 * u, 56 * u), a, b, fill=GOLD_DARK, width=round(8 * u))
        L.poly(d, u, ((24, 6), (96, 6), (92, 38), (78, 58), (66, 64), (54, 64), (42, 58), (28, 38)), GOLD)
        L.poly(d, u, ((24, 6), (50, 6), (48, 62), (42, 58), (28, 38)), GOLD_LIGHT)
        L.poly(d, u, ((84, 6), (96, 6), (92, 38), (78, 58), (70, 62)), "#EBA32C")
        _box(d, u, 21, 3, 99, 11, "#FFF3C4", 4)
        L.poly(d, u, ((54, 62), (66, 62), (69, 80), (51, 80)), GOLD_DARK)
        _box(d, u, 40, 78, 80, 87, GOLD, 3)
        _box(d, u, 32, 86, 88, 98, "#5A3A8E", 3)
        _box(d, u, 32, 86, 88, 90.5, "#8E66D0", 3)
        L.poly(d, u, _star(60, 33, 17), "#FFFFFF")
    return L._drawing(168, 140, paint)


@cache
def chronicle():
    """An open book with a quill."""
    def paint(d, u):
        L.poly(d, u, ((4, 30), (62, 40), (120, 30), (120, 88), (62, 98), (4, 88)), "#8E2F4E")
        for flip in (1, -1):
            def f(points):
                return [(62 + flip * (x - 62), y) for x, y in points]
            L.poly(d, u, f(((62, 36), (40, 24), (10, 24), (10, 82), (40, 82), (62, 92))), "#F6ECD2" if flip > 0 else "#E2D3AF")
            for i in range(4):
                y = 38 + 11 * i
                d.line([(a * u, b * u) for a, b in f(((18, y), (38, y), (54, y + 7)))], fill="#B49A6C", width=round(3.4 * u), joint="curve")
        d.line((62 * u, 36 * u, 62 * u, 92 * u), fill="#A98E5E", width=round(3 * u))
        L.poly(d, u, ((66, 74), (70, 60), (86, 28), (112, 2), (116, 12), (108, 34), (90, 56), (74, 68)), "#7FD8FF")
        L.poly(d, u, ((70, 60), (86, 28), (112, 2), (92, 34)), "#E4F8FF")
        d.line([(x * u, y * u) for x, y in ((64, 80), (88, 40), (112, 4))], fill="#2A6FD6", width=round(3 * u))
    return L._drawing(174, 140, paint)


@cache
def banner(cloth="#2F6FE0", light="#5F9BFF"):
    """The banner of a guild."""
    def paint(d, u):
        _box(d, u, 4, 6, 96, 14, "#8A5426", 4)
        _box(d, u, 4, 6, 96, 9.5, "#C98A4B", 3)
        L.poly(d, u, ((14, 12), (86, 12), (86, 78), (50, 98), (14, 78)), GOLD)
        L.poly(d, u, ((20, 12), (80, 12), (80, 75), (50, 91), (20, 75)), cloth)
        L.poly(d, u, ((20, 12), (50, 12), (50, 91), (20, 75)), light)
        L.poly(d, u, _star(50, 46, 24), "#FFFFFF")
        for x in (6, 94):
            _disc(d, u, x, 10, 7, GOLD)
    return L._drawing(140, 140, paint)


@cache
def handshake():
    """Somebody new: a letter with the shield of the guild."""
    def paint(d, u):
        _box(d, u, 4, 14, 132, 96, "#C9B48A", 7)
        _box(d, u, 4, 14, 132, 91, "#FFF3DA", 7)
        L.poly(d, u, ((8, 88), (56, 50), (80, 50), (128, 88)), "#EFDDB6")
        L.poly(d, u, ((8, 17), (128, 17), (68, 64)), "#FFFDF4")
        d.line([(x * u, y * u) for x, y in ((8, 18), (68, 64), (128, 18))], fill="#C9B48A", width=round(4 * u), joint="curve")
    picture = L._drawing(192, 140, paint)
    seal = L.shield().resize((74, 74), Image.LANCZOS)
    L._over(picture, seal, (58, 52))
    return picture


@cache
def gift(k):
    """What the four fixed sums look like: a point, a few, a stack, a heap."""
    picture = Image.new("RGBA", (190, 140), (0, 0, 0, 0))
    spots = (((95, 78, 96),), ((58, 88, 76), (130, 88, 76), (95, 54, 76)),
             ((52, 104, 58), (104, 108, 58), (150, 100, 58), (76, 74, 58), (124, 72, 58), (98, 40, 58)),
             ((34, 112, 50), (76, 116, 50), (118, 116, 50), (158, 110, 50), (54, 84, 50), (96, 86, 50), (138, 82, 50), (74, 54, 50),
              (116, 54, 50), (95, 26, 50)))[k]
    for x, y, size in spots:
        _point(picture, x, y, size)
    return picture


@cache
def sack():
    """All of it."""
    def paint(d, u):
        L.poly(d, u, Q._curve([(50, 34), (74, 40), (94, 70), (86, 95), (50, 99), (14, 95), (6, 70), (26, 40)]), "#A5652F")
        L.poly(d, u, Q._curve([(46, 36), (30, 48), (16, 72), (22, 92), (40, 92), (34, 66)]), "#D39A5C")
        L.poly(d, u, ((34, 8), (44, 16), (50, 6), (57, 16), (68, 8), (62, 32), (38, 32)), "#C47F3E")
        _box(d, u, 32, 29, 68, 39, GOLD, 4)
    picture = L._drawing(140, 140, paint)
    _point(picture, 70, 92, 60)
    return picture


@cache
def quill():
    """The player writes how much."""
    def paint(d, u):
        _box(d, u, 6, 40, 78, 96, "#FFF3DA", 6)
        for y, x in ((56, 62), (70, 54), (84, 36)):
            _line(d, u, ((18, y), (x, y)), "#C9B48A", 5)
        L.poly(d, u, ((46, 82), (52, 62), (74, 24), (100, 2), (102, 14), (92, 40), (72, 66), (56, 76)), "#4FB4FF")
        L.poly(d, u, ((52, 62), (74, 24), (100, 2), (78, 38)), "#D6F1FF")
        d.line([(x * u, y * u) for x, y in ((44, 88), (74, 44), (99, 5))], fill="#1D5FAE", width=round(4 * u))
    return L._drawing(140, 140, paint)


@cache
def place(n):
    """The medal of the first three places."""
    rim, face, light, ribbon = (("#C97F14", "#FFC83E", "#FFF0B4", "#E8465A"), ("#6E7C9C", "#C6D2E8", "#FFFFFF", "#3F7CF0"),
                                ("#7C4418", "#DB8A4A", "#FFCFA0", "#2FA870"))[n - 1]

    def paint(d, u):
        L.poly(d, u, ((18, 0), (42, 0), (56, 36), (38, 44)), L.mix(ribbon, "#0A1020", .25))
        L.poly(d, u, ((82, 0), (58, 0), (44, 36), (62, 44)), ribbon)
        _disc(d, u, 50, 66, 34, rim)
        _disc(d, u, 50, 63, 33.5, face)
        d.chord((16.5 * u, 29.5 * u, 83.5 * u, 96.5 * u), 140, 320, fill=light)
        _disc(d, u, 50, 63, 26, face)
    picture = L._drawing(140, 140, paint)
    from legendy_gui import font
    d = ImageDraw.Draw(picture)
    d.text((70, 89), str(n), font=font(14.6), anchor="mm", fill=L.mix(rim, "#1A0E04", .55))
    return picture


# ---- the upgrades --------------------------------------------------------------------------------------------------------


def _flame(outer, middle, core):
    def paint(d, u):
        L.poly(d, u, Q._curve([(52, 2), (64, 26), (84, 44), (86, 70), (68, 92), (46, 97), (24, 88), (13, 66), (22, 44), (34, 34),
                               (38, 18)]), outer)
        L.poly(d, u, Q._curve([(52, 34), (66, 56), (70, 74), (58, 91), (44, 94), (31, 84), (29, 68), (40, 56)]), middle)
        L.poly(d, u, Q._curve([(50, 60), (58, 76), (52, 90), (42, 89), (39, 76)]), core)
    return paint


def _turned(paint, angle):
    """A drawing around the middle, turned."""
    a = math.radians(angle)

    def at(points):
        return [(50 + (x - 50) * math.cos(a) - (y - 50) * math.sin(a), 50 + (x - 50) * math.sin(a) + (y - 50) * math.cos(a)) for x, y in points]
    return lambda d, u: paint(d, u, at)


def _dagger(d, u, at):
    for points, color in ((((40, 60), (40, 16), (50, -4), (50, 60)), "#F4FAFF"), (((60, 60), (60, 16), (50, -4), (50, 60)), "#8FC4F5"),
                          (((28, 59), (72, 59), (75, 69), (25, 69)), GOLD), (((28, 59), (50, 59), (50, 69), (25, 69)), GOLD_LIGHT),
                          (((45, 69), (55, 69), (55, 91), (45, 91)), "#9A5A2A"), (((41, 90), (59, 90), (57, 101), (43, 101)), GOLD)):
        L.poly(d, u, at(points), color)


def _axe(d, u, at):
    for points, color in ((((46, 8), (55, 8), (55, 104), (46, 104)), "#9A5A2A"), (((46, 8), (50, 8), (50, 104), (46, 104)), "#CF9558"),
                          (((54, 14), (72, 6), (94, 4), (98, 28), (92, 54), (72, 46), (54, 40)), "#C4D9F2"),
                          (((94, 4), (98, 28), (92, 54), (84, 50), (89, 28), (85, 5)), "#FFFFFF"),
                          (((54, 30), (74, 32), (92, 54), (72, 46), (54, 40)), "#8AA6CC"), (((46, 16), (34, 20), (34, 34), (46, 38)), "#8AA6CC"),
                          (((43, 12), (58, 12), (58, 18), (43, 18)), GOLD), (((43, 36), (58, 36), (58, 42), (43, 42)), GOLD)):
        L.poly(d, u, at(points), color)


def _burning(d, u):
    L.poly(d, u, Q._curve([(50, 0), (66, 18), (82, 14), (78, 36), (92, 52), (78, 74), (62, 80), (38, 80), (22, 74), (8, 52), (22, 36),
                           (18, 14), (34, 18)]), "#FF6A2A")
    L.poly(d, u, Q._curve([(50, 10), (62, 28), (74, 30), (70, 46), (78, 58), (66, 72), (34, 72), (22, 58), (30, 46), (26, 30), (38, 28)]), "#FFB43D")
    for points, color in ((((42, 74), (42, 18), (50, 4), (50, 74)), "#FFFFFF"), (((58, 74), (58, 18), (50, 4), (50, 74)), "#FFE4B0"),
                          (((30, 73), (70, 73), (73, 82), (27, 82)), GOLD_DARK), (((30, 73), (50, 73), (50, 82), (27, 82)), GOLD),
                          (((45, 82), (55, 82), (55, 96), (45, 96)), "#7A3F1A"), (((42, 95), (58, 95), (56, 102), (44, 102)), GOLD)):
        L.poly(d, u, points, color)


def _hammer(d, u, at):
    for points, color in ((((45, 30), (55, 30), (55, 104), (45, 104)), "#9A5A2A"), (((45, 30), (50, 30), (50, 104), (45, 104)), "#CF9558"),
                          (((14, 0), (86, 0), (86, 40), (14, 40)), "#8AA6CC"), (((14, 0), (86, 0), (86, 14), (14, 14)), "#EAF4FF"),
                          (((14, 14), (86, 14), (86, 27), (14, 27)), "#C4D9F2"), (((22, -3), (33, -3), (33, 43), (22, 43)), GOLD_DARK),
                          (((22, -3), (33, -3), (33, 12), (22, 12)), GOLD_LIGHT), (((67, -3), (78, -3), (78, 43), (67, 43)), GOLD_DARK),
                          (((67, -3), (78, -3), (78, 12), (67, 12)), GOLD_LIGHT), (((42, 96), (58, 96), (56, 106), (44, 106)), GOLD)):
        L.poly(d, u, at(points), color)


def _crown(main, light, dark, gem, gem_light, tip):
    """A crown in the colour of its branch; ``tip`` paints what stands on its points."""
    def paint(d, u):
        for x, y in ((7, 26), (50, 10), (93, 26)):
            tip(d, u, x, y)
        L.poly(d, u, ((8, 32), (29, 52), (50, 18), (71, 52), (92, 32), (84, 84), (16, 84)), main)
        L.poly(d, u, ((8, 32), (29, 52), (50, 18), (50, 84), (16, 84)), light)
        L.poly(d, u, ((71, 52), (92, 32), (84, 84), (64, 84)), dark)
        _box(d, u, 14, 78, 86, 94, dark, 3)
        _box(d, u, 14, 78, 86, 84, light, 3)
        L.poly(d, u, ((50, 42), (64, 58), (50, 76), (36, 58)), gem)
        L.poly(d, u, ((50, 42), (50, 60), (36, 58)), gem_light)
    return paint


def _tip_flame(d, u, x, y):
    L.poly(d, u, Q._curve([(x + 1, y - 16), (x + 7, y - 4), (x + 8, y + 5), (x, y + 11), (x - 8, y + 5), (x - 6, y - 4)]), "#FF7A2A")
    L.poly(d, u, Q._curve([(x + 1, y - 5), (x + 4, y + 3), (x, y + 8), (x - 4, y + 3)]), "#FFE27A")


def _tip_ball(d, u, x, y):
    _disc(d, u, x, y, 9, "#2F6FE0")
    _disc(d, u, x - 2, y - 2, 4.4, "#BFE0FF")


def _tip_leaf(d, u, x, y):
    for side in (-1, 1):
        L.poly(d, u, ((x, y + 9), (x + side * 12, y - 2), (x + side * 7, y - 14), (x, y - 4)), "#35B06F" if side > 0 else "#9BF07A")


def _breastplate(d, u):
    L.poly(d, u, ((18, 10), (34, 6), (42, 20), (58, 20), (66, 6), (82, 10), (96, 30), (84, 44), (82, 92), (50, 99), (18, 92), (16, 44), (4, 30)), "#C4D9F2")
    L.poly(d, u, ((18, 10), (34, 6), (42, 20), (50, 20), (50, 99), (18, 92), (16, 44), (4, 30)), "#F4FAFF")
    L.poly(d, u, ((82, 10), (96, 30), (84, 44), (82, 92), (66, 96), (72, 40)), "#8AA6CC")
    L.poly(d, u, ((18, 76), (50, 84), (82, 76), (82, 86), (50, 94), (18, 86)), GOLD)
    L.poly(d, u, ((50, 30), (66, 46), (50, 68), (34, 46)), "#2F6FE0")
    L.poly(d, u, ((50, 30), (50, 48), (34, 46)), "#BFE0FF")


def _tower_shield(d, u):
    L.poly(d, u, ((14, 8), (50, 0), (86, 8), (86, 74), (50, 100), (14, 74)), GOLD)
    L.poly(d, u, ((22, 15), (50, 9), (78, 15), (78, 69), (50, 90), (22, 69)), "#2F6FE0")
    L.poly(d, u, ((22, 15), (50, 9), (50, 90), (22, 69)), "#5F9BFF")
    _box(d, u, 44, 12, 56, 84, "#F4FAFF")
    _box(d, u, 24, 36, 76, 48, "#F4FAFF")
    _disc(d, u, 50, 42, 11, GOLD_DARK)
    _disc(d, u, 50, 41, 8, GOLD_LIGHT)


def _tower(d, u):
    _box(d, u, 22, 30, 78, 98, "#8AA6CC")
    _box(d, u, 22, 30, 44, 98, "#C4D9F2")
    for x in (12, 36, 60):
        _box(d, u, x + 2, 6, x + 24 - 6, 24, "#C4D9F2" if x < 40 else "#8AA6CC")
    _box(d, u, 14, 20, 80 + 6, 34, "#C4D9F2")
    _box(d, u, 14, 29, 80 + 6, 34, "#6C86AE")
    for x, y in ((28, 44), (56, 52), (30, 66), (60, 76), (28, 86)):
        _box(d, u, x, y, x + 12, y + 5, "#6C86AE", 1)
    d.rounded_rectangle((42 * u, 70 * u, 60 * u, 110 * u), radius=9 * u, fill="#22325E")
    _box(d, u, 46, 40, 55, 58, "#FFE07A", 4)
    d.rectangle((0, 98.5 * u, 120 * u, 130 * u), fill=(0, 0, 0, 0))


def _gate(d, u):
    for x in (2, 74):
        _box(d, u, x, 14, x + 24, 98, "#8AA6CC")
        _box(d, u, x, 14, x + 11, 98, "#C4D9F2")
        for k in range(2):
            _box(d, u, x + 13 * k, 4, x + 13 * k + 10, 16, "#C4D9F2")
    _box(d, u, 24, 20, 76, 98, "#9DB2CC")
    _box(d, u, 24, 20, 76, 28, "#D5E4F5")
    d.rounded_rectangle((30 * u, 34 * u, 70 * u, 130 * u), radius=20 * u, fill="#1B2A52")
    for x in (38, 50, 62):
        _box(d, u, x - 2, 38, x + 2, 90, GOLD)
        L.poly(d, u, ((x - 3.4, 88), (x + 3.4, 88), (x, 97)), GOLD)
    for y in (54, 72):
        _box(d, u, 31, y, 69, y + 4, GOLD_DARK)
    d.rectangle((0, 98.5 * u, 120 * u, 140 * u), fill=(0, 0, 0, 0))


def _pawprint(d, u):
    for x, y, r in ((15, 44, 12.5), (37, 19, 14), (63, 19, 14), (85, 44, 12.5)):
        _disc(d, u, x, y, r, "#2FA870")
        _disc(d, u, x - 2, y - 3, r * .72, "#9BF0C0")
    L.poly(d, u, Q._curve([(50, 40), (68, 52), (82, 76), (74, 93), (50, 88), (26, 93), (18, 76), (32, 52)]), "#2FA870")
    L.poly(d, u, Q._curve([(48, 46), (60, 56), (68, 74), (50, 80), (31, 82), (27, 72), (36, 56)]), "#9BF0C0")


def _feather(d, u):
    L.poly(d, u, Q._curve([(92, 2), (96, 26), (84, 56), (58, 78), (32, 82), (28, 66), (44, 34), (68, 12)]), "#FF7A2A")
    L.poly(d, u, Q._curve([(92, 2), (76, 20), (52, 48), (34, 76), (28, 66), (44, 34), (68, 12)]), "#FFD75A")
    for a, b in (((54, 74), (68, 52)), ((72, 64), (82, 40)), ((34, 50), (52, 50)), ((50, 28), (64, 32))):
        d.line([(x * u, y * u) for x, y in (a, b)], fill="#C9421A", width=round(3 * u))
    d.line([(x * u, y * u) for x, y in ((8, 99), (36, 70), (66, 34), (90, 5))], fill="#FFF7DA", width=round(5 * u), joint="curve")


def _souls(d, u):
    """Two souls that chase each other."""
    for flip, color, light in ((1, "#2FC48F", "#C6FFE6"), (-1, "#8E6BFF", "#E4DAFF")):
        def f(points):
            return [(50 + flip * (x - 50), 50 + flip * (y - 50)) for x, y in points]
        L.poly(d, u, Q._curve(f([(50, 2), (78, 8), (97, 32), (96, 58), (84, 66), (68, 58), (58, 44), (38, 44), (24, 34), (28, 14)])), color)
        (x, y), = f(((34, 25),))
        _disc(d, u, x, y, 12, light)
        for dx in (-4.6, 4.6):
            _disc(d, u, x + dx, y, 2.8, "#1B2A52")


def _totem(d, u):
    for flip in (1, -1):
        L.poly(d, u, [(50 + flip * (x - 50), y) for x, y in ((74, 26), (100, 8), (96, 34), (76, 48))], "#35B06F" if flip > 0 else "#7CE8A6")
    _box(d, u, 24, 4, 76, 97, "#7A4A20", 8)
    _box(d, u, 24, 4, 50, 97, "#B0713A", 8)
    _box(d, u, 24, 46, 76, 54, GOLD_DARK)
    for x in (37, 63):
        _box(d, u, x - 9, 18, x + 9, 31, "#FFF3DA", 4)
        _box(d, u, x - 4, 20, x + 4, 31, "#1F7A4C", 2)
    _box(d, u, 36, 38, 64, 43, "#4A2A0E", 2)
    for x in (37, 63):
        L.poly(d, u, ((x - 9, 62), (x + 9, 62), (x, 74)), "#FFC23D")
    _box(d, u, 34, 80, 66, 90, "#4A2A0E", 3)
    for x in (39, 50, 61):
        _box(d, u, x - 3, 80, x + 3, 86, "#FFF3DA")


def _crystals(d, u):
    for points, light in (((( 6, 98), (2, 58), (18, 36), (32, 60), (30, 98)), (6, 58, 18, 36, 16, 98)),
                          (((70, 98), (68, 56), (84, 30), (99, 54), (94, 98)), (74, 58, 84, 30, 80, 98)),
                          (((28, 98), (26, 32), (50, 0), (74, 32), (72, 98)), (34, 34, 50, 0, 46, 98))):
        L.poly(d, u, points, "#23B27A")
        x, y, tx, ty, bx, by = light
        L.poly(d, u, ((points[1][0], points[1][1]), (tx, ty), (tx, by), (points[0][0], points[0][1])), "#6BF0B8")
        L.poly(d, u, ((tx, ty), (tx, ty + 26), (points[1][0] + 5, points[1][1] + 4)), "#D8FFEE")
    _box(d, u, 0, 90, 100, 98, "#17583F", 3)


HELM = "helm"
NODES = (
    _flame("#FF6A2A", "#FFC23D", "#FFF1B0"), _turned(_dagger, 45), _turned(_axe, 32), None, _burning, _turned(_hammer, 32),
    _crown("#F0552F", "#FF9A5A", "#B8321C", "#FFD83A", "#FFF7C4", _tip_flame),
    _flame("#2F7BF0", "#7FC4FF", "#EAF8FF"), HELM, _breastplate, _tower_shield, _tower, _gate,
    _crown("#6E95D8", "#D5E6FF", "#3F62A8", "#2F6FE0", "#BFE0FF", _tip_ball),
    _flame("#1F9A66", "#7CF0B0", "#F0FFF6"), _pawprint, _feather, _souls, _totem, _crystals,
    _crown("#2FA870", "#8EF0BC", "#1B7049", "#FFC846", "#FFF0B8", _tip_leaf),
)


@cache
def node(index):
    """The picture of an upgrade (GuildTree.NAMES)."""
    paint = NODES[index]
    if paint is None:
        return L.crossed()
    if paint == HELM:
        return L.helm()
    size, room, k = 140, 28, 6              # room at the edges for what is turned
    picture = Image.new("RGBA", ((size + 2 * room) * k,) * 2, (0, 0, 0, 0))
    paint(_Moved(ImageDraw.Draw(picture), room * k, room * k), size * k / 100)
    picture = picture.resize((size + 2 * room,) * 2, Image.LANCZOS)
    return picture.crop(picture.getbbox())


class _Moved:
    """A pen whose 0 lies somewhere inside the picture."""

    def __init__(self, d, x, y):
        self.d, self.x, self.y = d, x, y

    def _at(self, box):
        flat = [v for p in box for v in (p if isinstance(p, tuple) else (p,))]
        return [v + (self.y if i % 2 else self.x) for i, v in enumerate(flat)]

    def __getattr__(self, name):
        def call(box, *args, **kwargs):
            return getattr(self.d, name)(self._at(box), *args, **kwargs)
        return call


# ---- the chronicle -------------------------------------------------------------------------------------------------------


def _person(color="#FFFFFF", sign=None, tone="#FFFFFF"):
    """Somebody who comes (+), goes or is sent away (x)."""
    def paint(d, u):
        _disc(d, u, 38, 30, 21, color)
        d.rounded_rectangle((4 * u, 56 * u, 72 * u, 130 * u), radius=24 * u, fill=color)
        d.rectangle((0, 96 * u, 80 * u, 140 * u), fill=(0, 0, 0, 0))
        if sign == "+":
            _box(d, u, 68, 34, 112, 47, tone, 4)
            _box(d, u, 83.5, 19, 96.5, 62, tone, 4)
        elif sign == "x":
            for a, b in (((76, 24), (106, 54)), ((106, 24), (76, 54))):
                _line(d, u, (a, b), tone, 12)
        elif sign == ">":
            _line(d, u, ((74, 40), (92, 40)), tone, 11)
            L.poly(d, u, ((88, 20), (114, 40), (88, 60)), tone)
    return L._drawing(116, 100, paint)


def _demoted():
    picture = Image.new("RGBA", (140, 140), (0, 0, 0, 0))
    picture.alpha_composite(star("#8AA6CC", "#D5E4F5").resize((104, 104), Image.LANCZOS), (0, 0))
    down = Q.up_arrow("#FF7C86", "#FFC2C8").transpose(Image.FLIP_TOP_BOTTOM).resize((66, 66), Image.LANCZOS)
    picture.alpha_composite(down, (74, 72))
    return picture


def _skull():
    def paint(d, u):
        for flip in (1, -1):
            L.poly(d, u, [(50 + flip * (x - 50), y) for x, y in ((72, 26), (96, 2), (99, 30), (80, 46))], "#C98A4B")
        d.ellipse((16 * u, 12 * u, 84 * u, 74 * u), fill="#F4F0E4")
        _box(d, u, 32, 58, 68, 92, "#F4F0E4", 6)
        _box(d, u, 32, 82, 68, 92, "#CFC6B0", 5)
        for x in (35, 65):
            _disc(d, u, x, 46, 10.5, "#2A1420")
            _disc(d, u, x, 46, 4.6, "#FF5A5A")
        L.poly(d, u, ((50, 56), (56, 66), (44, 66)), "#2A1420")
        for x in (41, 50, 59):
            d.line((x * u, 74 * u, x * u, 92 * u), fill="#2A1420", width=round(3 * u))
    return L._drawing(100, 100, paint)


def _scroll():
    def paint(d, u):
        _box(d, u, 16, 10, 84, 90, "#F6ECD2", 4)
        for y in (30, 45, 60):
            _line(d, u, ((30, y), (70 if y < 60 else 56, y)), "#B49A6C", 5)
        for y in (4, 82):
            _box(d, u, 8, y, 92, y + 14, "#D9BE86", 7)
    return L._drawing(100, 100, paint)


# The order of Chronicle.Type: a picture and the colour of its plate.
EVENTS = (
    (banner, "#2458B8"), (point, "#7A5A1C"), (lambda: _person("#EAF6FF", "+", "#8FF0B4"), "#1F7A4C"),
    (lambda: _person("#EAF6FF", ">", "#FFC98A"), "#6A4A2A"), (lambda: _person("#EAF6FF", "x", "#FF9AA2"), "#7A2636"),
    (crown, "#6A4A16"), (star, "#1D5C86"), (_demoted, "#6A3A2A"), (tree, "#23603A"), (_skull, "#7A2636"), (flag, "#4A3A80"),
    (lambda: flag("#35B877", "#A5F7C4", True), "#1F6A4A"), (_scroll, "#3A4A72"),
)


def preview(path):
    pictures = [point(), crown(), star(), tick(), swords(), lock(), flag(), flag("#35B877", "#A5F7C4", True), tree(), vault(), people(), cup(),
                chronicle(), banner(), handshake(), *(gift(k) for k in range(4)), sack(), quill(), *(place(n) for n in (1, 2, 3)),
                *(node(i) for i in range(21)), *(p() for p, _ in EVENTS)]
    image = Image.new("RGBA", (12 * 130, -(-len(pictures) // 12) * 130), "#22335F")
    for i, picture in enumerate(pictures):
        picture = picture.crop(picture.getbbox())
        f = min(114 / picture.width, 114 / picture.height)
        picture = picture.resize((round(picture.width * f), round(picture.height * f)), Image.LANCZOS)
        image.alpha_composite(picture, (i % 12 * 130 + 65 - picture.width // 2, i // 12 * 130 + 65 - picture.height // 2))
    image.save(path)


if __name__ == "__main__":
    preview(sys.argv[1])
