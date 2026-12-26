"""Painted icons of the board on the right (see sidebar_art.py): small ones in front of a line, big ones
beside two lines, and one little landscape for every zone of Łowcy and every region of Legendy.

Everything is drawn on a 100 x 100 board, much bigger than it shows, then averaged down. A shape gets a
gradient, a light upper and a dark lower rim, and one dark outline goes around the whole icon: the same
look as the medallions of the Legends combat HUD (legends_hud.py).

    python3 resourcepack/sidebar_icons.py out.png    # a sheet to look at
"""
import math
import os
import sys

from PIL import Image, ImageChops, ImageDraw, ImageFilter

S = 4  # texture pixels per GUI pixel
SS = 6  # extra detail while drawing, averaged away
OUTLINE = (34, 18, 30)
GOLD_LIGHT, GOLD, GOLD_DARK = "#fff0a8", "#f5b83c", "#b56a14"

# Same order as SidebarPanel.Icon.
SMALL = ["mcoin", "star", "online", "gift", "streak", "crystal", "guild", "range", "paw", "clover", "rebirth",
         "wedka", "lodka", "mapa", "siatka"]
# Same order as SidebarPanel.Picture.
BIG = ["coins", "crest", "muszla"]
# The zones of Łowcy (Zone.java), then the regions of Legendy (Atlas.REGIONS), then what Wielkie Łowisko adds;
# SidebarPanel.land counts them.
LANDS = ["laka", "las", "sawanna", "pustynia", "dzungla", "bagno", "grzyby", "tajga", "szczyty", "tundra",
         "jaskinie", "glebiny", "karmazynowy", "wypaczony", "dusze", "end",
         "dolina", "wydmy", "lod", "rafa", "grzybowy_las", "magma", "bambus", "groty", "burze", "ruiny",
         "latarnia", "zatopione", "morze"]


def rgb(value):
    return tuple(int(value[i:i + 2], 16) for i in (1, 3, 5)) if isinstance(value, str) else value


def mix(a, b, t):
    a, b = rgb(a), rgb(b)
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))


def polar(x, y, r, degrees):
    a = math.radians(degrees)
    return x + r * math.cos(a), y + r * math.sin(a)


def star_points(x, y, r, inner, points, turn=-90):
    return [polar(x, y, r if i % 2 == 0 else inner, turn + 180 * i / points) for i in range(points * 2)]


class Board:
    """A picture of ``size`` GUI pixels, painted shape by shape."""

    def __init__(self, size):
        self.size = size
        self.px = size * S * SS
        self.k = self.px / 100
        self.unit = S * SS  # one GUI pixel
        self.image = Image.new("RGBA", (self.px, self.px))

    # Shapes are masks, so they can be joined, cut and shaded.
    def mask(self, draw):
        mask = Image.new("L", (self.px, self.px))
        draw(ImageDraw.Draw(mask))
        return mask

    def pts(self, points):
        return [(x * self.k, y * self.k) for x, y in points]

    def poly(self, *points):
        return self.mask(lambda d: d.polygon(self.pts(points), fill=255))

    def oval(self, x, y, rx, ry=None):
        ry = rx if ry is None else ry
        return self.mask(lambda d: d.ellipse(self.pts(((x - rx, y - ry), (x + rx, y + ry)))[0]
                                             + self.pts(((x - rx, y - ry), (x + rx, y + ry)))[1], fill=255))

    def box(self, x0, y0, x1, y1, r=0):
        a, b = self.pts(((x0, y0), (x1, y1)))
        return self.mask(lambda d: d.rounded_rectangle(a + b, radius=r * self.k, fill=255))

    def line(self, points, width):
        p, w = self.pts(points), width * self.k

        def draw(d):
            d.line(p, fill=255, width=max(1, round(w)), joint="curve")
            for x, y in p:
                d.ellipse((x - w / 2, y - w / 2, x + w / 2, y + w / 2), fill=255)
        return self.mask(draw)

    def curve(self, f, steps=40):
        """The area under y = f(x), for hills and water."""
        return self.poly((0, 101), *[(100 * i / steps, f(100 * i / steps)) for i in range(steps + 1)], (100, 101))

    def join(self, *masks):
        out = masks[0]
        for mask in masks[1:]:
            out = ImageChops.lighter(out, mask)
        return out

    def gradient(self, box, top, low):
        strip = Image.new("RGB", (1, self.px))
        for y in range(self.px):
            strip.putpixel((0, y), mix(top, low, min(1, max(0, (y - box[1]) / max(1, box[3] - box[1])))))
        return strip.resize((self.px, self.px))

    def paint(self, mask, top, low, rim=.45, edge=None, alpha=255):
        """Fills a shape with a gradient and rims; ``edge`` draws a thin dark line around it (GUI pixels)."""
        box = mask.getbbox()
        if box is None:
            return
        if edge:
            grown = mask.filter(ImageFilter.GaussianBlur(edge * self.unit * .75)).point(lambda v: 255 if v > 40 else 0)
            self.image.paste(OUTLINE + (255,), (0, 0), grown)
        color = self.gradient(box, top, low)
        if rim:
            step = max(1, round(self.unit * .55))
            up = ImageChops.subtract(mask, ImageChops.offset(mask, 0, step))
            down = ImageChops.subtract(mask, ImageChops.offset(mask, 0, -step))
            color.paste((255, 255, 255), (0, 0), up.point(lambda v: round(v * rim)))
            color.paste(mix(low, OUTLINE, .75), (0, 0), down.point(lambda v: round(v * rim * .9)))
        self.image.paste(color, (0, 0), mask.point(lambda v: v * alpha // 255) if alpha < 255 else mask)

    def shine(self, x, y, rx, ry, alpha=190, clip=None):
        mask = self.oval(x, y, rx, ry)
        if clip is not None:
            mask = ImageChops.multiply(mask, clip)
        self.image.paste((255, 255, 255, 255), (0, 0), mask.point(lambda v: v * alpha // 255))

    def finish(self, outline=.8):
        """One dark outline around everything, and a picture of the final size."""
        solid = self.image.getchannel("A").point(lambda v: 255 if v > 90 else 0)
        blur = outline * self.unit
        grown = solid.filter(ImageFilter.GaussianBlur(blur * .8)).point(lambda v: 255 if v > 36 else 0)
        out = Image.new("RGBA", self.image.size)
        out.paste(OUTLINE + (255,), (0, 0), grown)
        out.alpha_composite(self.image)
        return out.resize((self.size * S, self.size * S), Image.BOX)


# ---- small icons, 10 x 10 GUI pixels -------------------------------------------------------------

def coin(b, x, y, r, squash=1.0):
    """A gold coin with a raised rim."""
    b.paint(b.oval(x, y + r * .16, r, r * squash), GOLD_DARK, "#8a4a0c", 0, edge=.5)
    b.paint(b.oval(x, y, r, r * squash), GOLD_LIGHT, GOLD, .5)
    b.paint(b.oval(x, y, r * .74, r * .74 * squash), "#f2a92c", "#ffd766", 0)


def mcoin(b):
    coin(b, 50, 47, 40)
    letter = [(30, 66), (30, 28), (39, 28), (50, 45), (61, 28), (70, 28), (70, 66), (60, 66), (60, 45), (50, 59),
              (40, 45), (40, 66)]
    b.paint(b.poly(*[(x, y + 3) for x, y in letter]), "#fff0a8", "#fff0a8", 0)
    b.paint(b.poly(*letter), "#a8570c", "#86400a", 0)
    b.shine(32, 20, 10, 5, 230)


def star(b):
    outer = b.poly(*star_points(50, 53, 47, 23, 5))
    soft = outer.filter(ImageFilter.GaussianBlur(b.unit * .7)).point(lambda v: 255 if v > 62 else 0)
    b.paint(soft, "#fff3a0", "#f79a1e", .6)
    b.paint(b.poly(*star_points(50, 54, 25, 13, 5)), "#fffbe0", "#ffd44e", 0)


def person(b, x, y, k, top, low):
    b.paint(b.join(b.oval(x, y + 52 * k, 27 * k, 24 * k), b.box(x - 27 * k, y + 52 * k, x + 27 * k, y + 72 * k, 6 * k)),
            top, low, .5, edge=.55)
    b.paint(b.oval(x, y + 12 * k, 18 * k), "#ffe3c2", "#e8a878", .4, edge=.55)
    b.paint(ImageChops.multiply(b.oval(x, y + 10 * k, 19 * k), b.box(0, 0, 100, y + 7 * k)), mix(low, OUTLINE, .3),
            mix(low, OUTLINE, .5), 0)


def online(b):
    person(b, 69, 16, .92, "#8fd0ff", "#2f72d6")
    person(b, 34, 20, 1.03, "#a4f5a0", "#23a052")


def gift(b):
    b.paint(b.box(14, 46, 86, 94, 5), "#ff7f92", "#c9264e", .4, edge=.5)
    b.paint(b.box(42, 46, 58, 94), "#fff0a8", "#f0a52c", 0)
    b.paint(b.box(7, 31, 93, 51, 5), "#ffa3ae", "#e8405f", .5, edge=.5)
    b.paint(b.box(41, 31, 59, 51), "#fff6c4", "#ffc84a", 0)
    for side in (-1, 1):
        loop = b.poly((50, 31), (50 + side * 12, 8), (50 + side * 33, 6), (50 + side * 36, 22))
        loop = loop.filter(ImageFilter.GaussianBlur(b.unit * .6)).point(lambda v: 255 if v > 110 else 0)
        b.paint(loop, "#fff0a8", "#f0a52c", .4, edge=.45)
    b.paint(b.oval(50, 28, 9, 8), "#fff6c4", "#ffb930", .4, edge=.4)


def flame(b, x, y, k, colors):
    outer = [(0, -48), (17, -24), (27, -30), (34, 4), (30, 28), (15, 44), (-15, 44), (-30, 28), (-33, 4), (-20, -16),
             (-13, -6)]
    inner = [(2, -10), (15, 10), (14, 30), (6, 40), (-8, 40), (-15, 28), (-13, 14), (-5, 16)]
    for points, (top, low), rim in ((outer, colors[0], .45), (inner, colors[1], 0)):
        mask = b.poly(*[(x + px * k, y + py * k) for px, py in points])
        mask = mask.filter(ImageFilter.GaussianBlur(b.unit * .55 * k)).point(lambda v: 255 if v > 118 else 0)
        b.paint(mask, top, low, rim)


def streak(b):
    flame(b, 50, 52, 1.03, (("#ffb02e", "#ee3a1c"), ("#fffbd0", "#ffc736")))


def crystal(b):
    b.paint(b.poly((50, 3), (88, 32), (76, 76), (50, 97), (24, 76), (12, 32)), "#3fc6f2", "#1464c8", 0)
    b.paint(b.poly((50, 3), (88, 32), (66, 38), (50, 24)), "#c4f6ff", "#8be4ff", 0)
    b.paint(b.poly((50, 3), (12, 32), (34, 38), (50, 24)), "#ffffff", "#b8f3ff", 0)
    b.paint(b.poly((50, 24), (66, 38), (60, 74), (50, 97), (40, 74), (34, 38)), "#9beeff", "#35a2ee", 0)
    b.paint(b.poly((12, 32), (34, 38), (40, 74), (24, 76)), "#6cd9fa", "#2f8fe4", 0)
    b.shine(43, 42, 4, 11, 170)


def guild(b):
    b.paint(b.box(12, 4, 22, 97, 4), "#ffe9a0", "#a8651a", .3, edge=.5)
    flag = b.poly((22, 10), (92, 10), (74, 37), (92, 64), (22, 64))
    b.paint(flag, "#7ef0a4", "#189a58", .5, edge=.5)
    b.paint(b.poly(*star_points(48, 38, 18, 8, 5)), "#fffbe0", "#ffd44e", 0)
    b.paint(b.oval(17, 7, 9), "#fff6c4", "#f0a52c", .3, edge=.45)


def target_range(b):
    """A target with an arrow in it."""
    for r, top, low in ((42, "#ff8a7c", "#c9242e"), (31, "#ffffff", "#e2dccf"), (20, "#ff7466", "#c9242e"),
                        (9, "#fff3a0", "#f5b02c")):
        b.paint(b.oval(45, 55, r), top, low, .35 if r == 42 else 0)
    b.paint(b.line(((47, 53), (82, 18)), 8), "#f0c890", "#8a5426", 0, edge=.4)
    b.paint(b.poly((76, 10), (90, 0), (91, 9), (100, 10), (90, 24), (78, 22)), "#dff4ff", "#5aa8e6", .3, edge=.4)


def paw(b):
    top, low = "#ffd9a0", "#c9793a"
    pad = b.join(b.oval(50, 72, 27, 22), b.oval(34, 78, 14, 13), b.oval(66, 78, 14, 13))
    b.paint(pad, top, low, .5)
    for x, y, rx, ry in ((16, 46, 11, 14), (37, 22, 12, 16), (63, 22, 12, 16), (84, 46, 11, 14)):
        b.paint(b.oval(x, y, rx, ry), top, low, .5)


def clover(b):
    b.paint(b.line(((52, 52), (60, 78), (74, 95)), 9), "#3cae58", "#1c7a3c", 0)
    for angle in (45, 135, 225, 315):
        cx, cy = polar(50, 46, 26, angle)
        a, c = polar(cx, cy, 11, angle - 55), polar(cx, cy, 11, angle + 55)
        leaf = b.join(b.oval(*a, 15), b.oval(*c, 15), b.poly((50, 46), polar(*a, 14, angle - 80), polar(*c, 14, angle + 80)))
        b.paint(leaf, "#a2f58a", "#22994a", .5, edge=.35)
        b.paint(b.line(((50, 46), polar(50, 46, 26, angle)), 4), "#d8ffc0", "#d8ffc0", 0)


def rebirth(b):
    """Two arrows chasing each other around a spark."""
    for turn, top, low in ((0, "#ffd0ff", "#b04ae0"), (180, "#b8d8ff", "#4a62e8")):
        ring = b.join(*[b.oval(*polar(50, 50, 35, turn + a), 8) for a in range(20, 140, 4)])
        tip = [polar(50, 50, 35, turn + 168), polar(50, 50, 55, turn + 132), polar(50, 50, 15, turn + 132)]
        b.paint(b.join(ring, b.poly(*tip)), top, low, .4)
    b.paint(b.poly(*star_points(50, 50, 20, 7, 4)), "#ffffff", "#ffe27a", 0)


# ---- big icons, 18 x 18 GUI pixels ---------------------------------------------------------------

def wedka(b):
    """A fishing rod with a float."""
    b.paint(b.line(((10, 92), (80, 12)), 11), "#e89a4a", "#8a4a1c", .4, edge=.4)
    b.paint(b.line(((10, 92), (28, 71)), 17), "#5a6a80", "#2a3448", .4, edge=.4)
    b.paint(b.line(((80, 12), (84, 60)), 4), "#ffffff", "#d8ecfa", 0, edge=.3)
    b.paint(b.oval(84, 72, 13), "#ffffff", "#e0e8f0", .3, edge=.4)
    b.paint(b.poly((71, 70), (97, 70), (93, 60), (84, 57), (75, 60)), "#ff6a5a", "#d82a2a", 0)


def lodka(b):
    """A small boat with a sail on a wave."""
    b.paint(b.box(46, 6, 54, 70), "#d8a060", "#8a5424", .3, edge=.4)
    b.paint(b.poly((58, 10), (94, 60), (58, 60)), "#ffffff", "#c8dcf0", .4, edge=.45)
    b.paint(b.poly((42, 20), (42, 60), (14, 60)), "#ff8a6a", "#d83c3c", .4, edge=.45)
    b.paint(b.poly((6, 66), (96, 66), (80, 90), (22, 90)), "#e8a050", "#8a4c1c", .5, edge=.45)
    b.paint(b.line(((4, 93), (26, 88), (50, 94), (74, 88), (98, 93)), 9), "#8ff0ff", "#38b4f0", .3, edge=.3)


def mapa(b):
    """A folded map with a way and a cross."""
    b.paint(b.poly((4, 18), (34, 8), (34, 84), (4, 94)), "#fff0c4", "#e0b870", .4, edge=.45)
    b.paint(b.poly((34, 8), (66, 20), (66, 96), (34, 84)), "#f0d090", "#c89448", .4, edge=.45)
    b.paint(b.poly((66, 20), (97, 8), (97, 84), (66, 96)), "#fff0c4", "#e0b870", .4, edge=.45)
    for x, y in ((16, 74), (30, 60), (46, 58)):
        b.paint(b.oval(x, y, 5), "#2f8fe0", "#1a5cb0", 0)
    for line in (((64, 34), (86, 56)), ((86, 34), (64, 56))):
        b.paint(b.line(line, 10), "#ff5a4a", "#d02030", 0, edge=.25)


def siatka(b):
    """A fish in a landing net."""
    b.paint(b.line(((8, 94), (36, 64)), 11), "#e89a4a", "#8a4a1c", .4, edge=.4)
    b.paint(b.oval(60, 40, 38, 36), "#e8f4ff", "#8ab0d0", .5, edge=.45)
    b.paint(b.oval(60, 40, 29, 27), "#1f5f90", "#0e3558", 0)
    fish(b, 60, 41, 1.55, "#ffd75a", "#ff7a1e")


def coins(b):
    """A pile of coins with a big one in front."""
    for x, y, count in ((27, 84, 5), (73, 86, 3)):
        for i in range(count):
            b.paint(b.oval(x, y - i * 11, 23, 10), GOLD_DARK, "#8a4a0c", 0, edge=.35)
            b.paint(b.oval(x, y - 4 - i * 11, 23, 10), GOLD_LIGHT, GOLD, .4)
            b.paint(b.oval(x, y - 4 - i * 11, 15, 6), "#f2a92c", "#ffd766", 0)
    coin(b, 60, 52, 31)
    b.paint(b.poly(*star_points(60, 52, 18, 8, 5)), "#fff6c4", "#ffe07a", 0, edge=.25)
    b.shine(46, 30, 8, 4, 230)
    for x, y, r in ((14, 14, 11), (92, 12, 8)):
        b.paint(b.poly(*star_points(x, y, r, r * .28, 4)), "#ffffff", "#fff3b0", 0)


def muszla(b):
    """A big shell with a pearl."""
    b.paint(b.poly((34, 76), (66, 76), (74, 97), (26, 97)), "#ffb45a", "#d8702a", .4, edge=.4)
    b.paint(b.join(b.oval(50, 48, 45, 41)), "#fff0cc", "#ff9a4a", .5, edge=.45)
    for i, a in enumerate((-64, -39, -13, 13, 39, 64)):
        x, y = 50 + 40 * math.sin(math.radians(a)), 49 - 36 * math.cos(math.radians(a))
        b.paint(b.line(((50, 82), (x, y)), 7), "#ffffff" if i % 2 else "#ffe2a4", "#ffc47a", 0)
    b.paint(b.oval(50, 80, 13), "#ffffff", "#d4e4ff", .4, edge=.4)
    b.shine(45, 75, 4, 3, 255)
    for x, y, r in ((10, 14, 11), (92, 12, 8)):
        b.paint(b.poly(*star_points(x, y, r, r * .28, 4)), "#ffffff", "#fff3b0", 0)


def crest(b):
    """The account level: a winged shield with a star."""
    for side in (-1, 1):
        for i, (length, y) in enumerate(((44, 30), (40, 45), (33, 60))):
            feather = b.poly((50, y - 6), (50 + side * length, y - 18), (50 + side * (length + 4), y - 8),
                             (50 + side * (length - 8), y + 6), (50, y + 12))
            b.paint(feather, "#ffffff", "#a9c4ee", .3, edge=.35)
    shield = [(50, 6), (62, 13), (78, 15), (78, 52), (69, 76), (50, 95), (31, 76), (22, 52), (22, 15), (38, 13)]
    b.paint(b.poly(*shield), GOLD_LIGHT, GOLD_DARK, .5, edge=.6)
    b.paint(b.poly(*[(50 + (x - 50) * .77, 50 + (y - 50) * .79) for x, y in shield]), "#58c8f0", "#2a3fae", .3)
    b.paint(b.poly(*star_points(50, 48, 23, 10.5, 5)), "#fffbe0", "#ffbe34", 0, edge=.45)


# ---- landscapes, 18 x 18 GUI pixels in a gold frame ----------------------------------------------

def hill(b, base, height, wave, phase, top, low, rim=.35):
    b.paint(b.curve(lambda x: base - height * math.sin((x / 100 * wave + phase) * math.pi)), top, low, rim)


def sun(b, x, y, r, core="#fffbe0", low="#ffd44e", halo="#fff0a8"):
    b.paint(b.oval(x, y, r * 1.6), halo, halo, 0, alpha=90)
    b.paint(b.oval(x, y, r), core, low, 0)


def cloud(b, x, y, k, top="#ffffff", low="#d8ecfa"):
    b.paint(b.join(b.oval(x - 11 * k, y, 9 * k, 7 * k), b.oval(x, y - 4 * k, 11 * k, 10 * k),
                   b.oval(x + 12 * k, y, 9 * k, 7 * k), b.box(x - 14 * k, y, x + 16 * k, y + 7 * k, 3 * k)), top, low, 0)


def trunk(b, x, y0, y1, w, top="#a86e3c", low="#5e3518"):
    b.paint(b.poly((x - w * .4, y0), (x + w * .4, y0), (x + w * .7, y1), (x - w * .7, y1)), top, low, 0, edge=.3)


def tree(b, x, y, k, top="#8fe05c", low="#1f8038"):
    trunk(b, x, y - 22 * k, y, 9 * k)
    b.paint(b.join(b.oval(x - 12 * k, y - 32 * k, 14 * k), b.oval(x + 12 * k, y - 32 * k, 14 * k),
                   b.oval(x, y - 46 * k, 17 * k)), top, low, .4, edge=.4)


def pine(b, x, y, k, top="#5cc47c", low="#12513c", snow=False):
    trunk(b, x, y - 14 * k, y, 8 * k)
    for i in range(3):
        w, base = (24 - 6 * i) * k, y - (10 + 17 * i) * k
        b.paint(b.poly((x, base - 28 * k), (x + w, base), (x - w, base)), top, low, .3, edge=.35)
        if snow:
            b.paint(b.poly((x, base - 28 * k), (x + w * .5, base - 14 * k), (x, base - 11 * k), (x - w * .5, base - 14 * k)),
                    "#ffffff", "#d8efff", 0)


def palm(b, x, y, k, top="#8ef060", low="#14803a"):
    b.paint(b.line(((x, y), (x + 3 * k, y - 25 * k), (x + 10 * k, y - 48 * k)), 7 * k), "#c08a4c", "#6a4020", 0, edge=.3)
    hx, hy = x + 10 * k, y - 50 * k
    for angle in (-165, -125, -55, -15, 25, 155):
        tip, bend = polar(hx, hy, 32 * k, angle), polar(hx, hy - 8 * k, 20 * k, angle)
        b.paint(b.poly((hx, hy - 4 * k), bend, (tip[0], tip[1] + 9 * k), (bend[0], bend[1] + 9 * k), (hx, hy + 4 * k)),
                top, low, .25, edge=.25)


def mushroom(b, x, y, k, top="#ff7a6a", low="#c01f30", dots="#fff6e8", stem=("#fff4dc", "#d0b48c")):
    b.paint(b.poly((x - 7 * k, y - 28 * k), (x + 7 * k, y - 28 * k), (x + 9 * k, y), (x - 9 * k, y)), *stem, 0, edge=.35)
    cap = ImageChops.multiply(b.oval(x, y - 26 * k, 27 * k, 25 * k), b.box(0, 0, 100, y - 24 * k))
    b.paint(cap, top, low, .4, edge=.4)
    if dots:
        for dx, dy, r in ((-13, -34, 4.5), (2, -42, 5), (15, -32, 4)):
            b.paint(b.oval(x + dx * k, y + dy * k, r * k, r * .85 * k), dots, dots, 0)


def peak(b, x, y, w, h, top, low, snow=("#ffffff", "#d4e8fa"), share=.42):
    b.paint(b.poly((x, y - h), (x + w, y), (x - w, y)), top, low, 0, edge=.35)
    b.paint(b.poly((x, y - h), (x + w, y), (x + w * .2, y), (x - w * .06, y - h * .5)), mix(top, OUTLINE, .32),
            mix(low, OUTLINE, .32), 0)
    if snow:
        s = share
        b.paint(b.poly((x, y - h), (x + w * s, y - h * (1 - s)), (x + w * s * .5, y - h * (1 - s * .8)),
                       (x + w * .08, y - h * (1 - s * 1.2)), (x - w * s * .4, y - h * (1 - s * .8)),
                       (x - w * s, y - h * (1 - s))), *snow, 0)


def shard(b, x, y, w, h, lean, top, low):
    tip = (x + lean, y - h)
    b.paint(b.poly((x - w, y), (x - w + lean * .7, y - h * .72), tip, (x + w + lean * .7, y - h * .72), (x + w, y)),
            top, low, .3, edge=.35)
    b.paint(b.poly((x, y), (x + lean * .7, y - h * .68), tip, (x + w + lean * .7, y - h * .72), (x + w, y)),
            mix(top, low, .55), mix(low, OUTLINE, .3), 0)


def stars(b, points, color="#ffffff"):
    for x, y, r in points:
        b.paint(b.poly(*star_points(x, y, r, r * .3, 4)), color, color, 0)


def dunes(b, light="#ffe39a"):
    hill(b, 66, 9, 1.6, .1, light, "#e0a040")
    hill(b, 80, 9, 1.5, 1.0, "#ffd070", "#c67c28")


def cactus(b, x, y, k):
    body = b.join(b.line(((x, y), (x, y - 40 * k)), 13 * k), b.line(((x, y - 14 * k), (x + 17 * k, y - 16 * k),
                  (x + 17 * k, y - 30 * k)), 9 * k), b.line(((x, y - 20 * k), (x - 16 * k, y - 22 * k),
                                                            (x - 16 * k, y - 36 * k)), 9 * k))
    b.paint(body, "#8ae06a", "#1c7a44", .4, edge=.4)


def laka(b, sky):
    sky("#6cc4ff", "#d4f4ff")
    sun(b, 77, 27, 11)
    cloud(b, 32, 28, 1)
    hill(b, 64, 9, 1.4, .15, "#a6ee6a", "#4cb040")
    hill(b, 78, 6, 1.7, 1.1, "#86dc50", "#2c8a38")
    for x, y, color in ((27, 72, "#ff6f9c"), (50, 80, "#ffd23e"), (71, 71, "#ffffff")):
        b.paint(b.line(((x, y), (x, y + 13)), 3), "#2c8a38", "#1c6a2c", 0)
        b.paint(b.join(*[b.oval(*polar(x, y, 6, a), 4.6) for a in range(0, 360, 72)]), color, mix(color, "#c04070", .2), 0,
                edge=.25)
        b.paint(b.oval(x, y, 3.4), "#ffb02e", "#ff9a1e", 0)


def las(b, sky):
    sky("#8fd8ff", "#e4f8e0")
    hill(b, 66, 5, 1.5, .2, "#6cc060", "#2c7a40")
    tree(b, 24, 76, 1.0)
    tree(b, 78, 74, .95)
    hill(b, 82, 4, 1.2, 1.0, "#7ed058", "#2c8a38")
    tree(b, 51, 88, 1.25, "#b0f070", "#2a9440")


def sawanna(b, sky):
    sky("#ff8f4a", "#ffe08a")
    sun(b, 30, 47, 15, "#fff6c4", "#ffc43e", "#ffd87a")
    hill(b, 74, 4, 1.2, .2, "#f0c050", "#b87a28")
    trunk(b, 62, 42, 80, 7, "#8a5a30", "#4e2e18")
    b.paint(b.line(((62, 58), (46, 42)), 5), "#8a5a30", "#6a4020", 0)
    b.paint(b.join(b.oval(62, 34, 29, 9), b.oval(47, 40, 17, 6), b.oval(72, 27, 15, 7)), "#b4d850", "#52882c", .4,
            edge=.4)


def pustynia(b, sky):
    sky("#5cb8f4", "#ffedc0")
    sun(b, 25, 27, 11)
    dunes(b)
    cactus(b, 66, 82, 1.05)


def dzungla(b, sky):
    sky("#58cfc0", "#d8f8c8")
    hill(b, 58, 8, 1.6, .1, "#3aa460", "#1a6844")
    b.paint(b.box(43, 40, 57, 84), "#e0fbff", "#5cc4ee", 0)
    for x in (47, 52):
        b.paint(b.line(((x, 46), (x, 80)), 1.6), "#ffffff", "#ffffff", 0)
    hill(b, 84, 3, 2.0, 0, "#6cd050", "#1c7a3a")
    palm(b, 20, 90, 1.05)
    palm(b, 72, 92, .92, "#a4f060", "#209048")
    b.paint(b.join(b.oval(8, 10, 22, 9), b.oval(36, 7, 16, 7), b.oval(88, 9, 20, 9)), "#3cae50", "#125a34", .2, edge=.3)
    for x, y in ((14, 32), (90, 34)):
        b.paint(b.line(((x, 14), (x + 2, y)), 3), "#3cae50", "#1a7038", 0)


def bagno(b, sky):
    sky("#8aa67a", "#d4dca0")
    b.paint(b.oval(70, 28, 10), "#fbf6cc", "#e4dc9a", 0)
    hill(b, 58, 5, 1.6, .3, "#5e8458", "#38583c")
    b.paint(b.box(0, 66, 100, 101), "#6a9a7a", "#22503e", 0)
    trunk(b, 32, 30, 82, 11, "#6a5238", "#33261a")
    for points in (((32, 44), (16, 26)), ((32, 38), (48, 20)), ((16, 26), (10, 32)), ((48, 20), (60, 24))):
        b.paint(b.line(points, 5), "#6a5238", "#4a3826", 0)
    for x, y in ((14, 46), (47, 42), (58, 40)):
        b.paint(b.line(((x, 27), (x, y)), 5), "#8cb05a", "#4a7038", 0)
    for x, y, r in ((62, 78, 12), (84, 88, 11), (50, 90, 9)):
        b.paint(b.oval(x, y, r, r * .42), "#a0dc62", "#3c8a3a", .3, edge=.3)
    b.paint(b.oval(63, 74, 4.5, 4), "#ffc4e0", "#ee6aa4", 0)


def grzyby(b, sky):
    sky("#a47ce8", "#ffd4ee")
    b.paint(b.box(0, 76, 100, 101), "#6cc4ee", "#2a62b8", 0)
    b.paint(b.oval(50, 82, 44, 13), "#c8a4d8", "#745088", .4, edge=.35)
    mushroom(b, 74, 80, .82, "#e8b27a", "#9a5a32", None)
    mushroom(b, 38, 82, 1.35)


def tajga(b, sky):
    sky("#7cb4d8", "#e8f4f4")
    peak(b, 72, 66, 38, 40, "#9ab0c8", "#64809c")
    hill(b, 70, 4, 1.4, .3, "#6ca07c", "#2e6450")
    pine(b, 78, 82, .85)
    pine(b, 22, 82, .95)
    hill(b, 86, 3, 1.3, 1.0, "#7cb488", "#2e6450")
    pine(b, 50, 92, 1.2, "#74dc90", "#125a42")


def szczyty(b, sky):
    sky("#4a9cea", "#d4f0ff")
    cloud(b, 22, 26, .8)
    peak(b, 78, 90, 38, 52, "#a8bad0", "#5e748e")
    peak(b, 40, 92, 50, 74, "#c4d2e2", "#62789a")
    hill(b, 92, 3, 1.4, .2, "#8cc87c", "#3c8450")


def tundra(b, sky):
    sky("#182a68", "#4a8ac0")
    for x0, color in ((0, "#5cf5b4"), (12, "#8cc4ff")):
        band = b.poly(*[(x, 30 + x0 * .8 - 10 * math.sin(x / 15 + x0)) for x in range(-5, 110, 5)],
                      *[(x, 14 + x0 * .8 - 10 * math.sin(x / 15 + x0)) for x in range(105, -10, -5)])
        b.paint(band, color, color, 0, alpha=170)
    stars(b, ((16, 12, 4), (86, 16, 5), (60, 9, 3)))
    hill(b, 70, 6, 1.4, .2, "#e8f8ff", "#94c4e4")
    pine(b, 22, 82, .85, "#a4dcec", "#3c7494", True)
    igloo = ImageChops.multiply(b.oval(64, 84, 25, 26), b.box(0, 0, 100, 84))
    b.paint(igloo, "#ffffff", "#a4d0ee", .3, edge=.4)
    b.paint(b.join(b.oval(64, 77, 9, 10), b.box(55, 77, 73, 84)), "#2a4a80", "#182a58", 0, edge=.25)
    hill(b, 87, 3, 1.5, 1.1, "#ffffff", "#b4dcf2")


def jaskinie(b, sky):
    sky("#8a7464", "#4e3e38")
    b.paint(b.join(b.oval(50, 58, 38, 36), b.box(12, 58, 88, 101)), "#2c2030", "#140e1c", 0)
    for x, w, h in ((24, 9, 24), (42, 7, 16), (60, 9, 28), (78, 7, 18)):
        b.paint(b.poly((x - w, 16), (x + w, 16), (x, 24 + h)), "#a48c78", "#5e4c42", .2, edge=.3)
    hill(b, 86, 3, 2, .1, "#8a7464", "#4a3a34")
    shard(b, 30, 90, 7, 24, -5, "#ffd88a", "#e08a1c")
    shard(b, 68, 91, 9, 34, 5, "#8cf0ff", "#1c7ed0")
    shard(b, 82, 92, 6, 20, 8, "#8cf0ff", "#1c7ed0")


def bubble(b, x, y, r):
    b.paint(b.oval(x, y, r), "#d8f8ff", "#8adcf4", 0, alpha=200)


def fish(b, x, y, k, top, low):
    b.paint(b.join(b.oval(x, y, 15 * k, 10 * k), b.poly((x + 11 * k, y), (x + 25 * k, y - 10 * k), (x + 25 * k, y + 10 * k))),
            top, low, .4, edge=.4)
    b.paint(b.oval(x - 7 * k, y - 2 * k, 3.2 * k), OUTLINE, OUTLINE, 0)


def rays(b, color="#c4f6ff"):
    for x in (22, 50, 74):
        b.paint(b.poly((x, 0), (x + 12, 0), (x + 2, 80), (x - 16, 80)), color, color, 0, alpha=46)


def glebiny(b, sky):
    sky("#1c8ab0", "#082848")
    rays(b)
    hill(b, 84, 5, 1.7, .2, "#2a6a84", "#0e2c4a")
    for x, h in ((18, 44), (30, 30), (84, 38)):
        b.paint(b.line([(x + 4 * math.sin(i * 1.6), 92 - h * i / 5) for i in range(6)], 6), "#4ce0a4", "#127064", 0, edge=.3)
    # An anglerfish with its little lamp.
    b.paint(b.line(((44, 42), (36, 28), (24, 32)), 3), "#7a9cb8", "#5a7a98", 0)
    b.paint(b.oval(24, 35, 13), "#fff6a0", "#ffe05a", 0, alpha=80)
    b.paint(b.oval(24, 35, 6), "#ffffff", "#ffe05a", 0)
    fish(b, 54, 56, 1.45, "#8a7ce0", "#3a2a84")
    b.paint(b.poly((33, 58), (48, 60), (45, 68), (36, 65)), "#ffffff", "#d0d8f0", 0, edge=.2)
    bubble(b, 76, 26, 4)
    bubble(b, 84, 16, 3)


def fungus(b, x, y, k, top, low, glow, stem):
    trunk(b, x, y - 40 * k, y, 10 * k, *stem)
    b.paint(b.join(b.oval(x, y - 44 * k, 27 * k, 14 * k), b.box(x - 27 * k, y - 44 * k, x + 27 * k, y - 34 * k, 4 * k),
                   b.oval(x, y - 55 * k, 17 * k, 11 * k)), top, low, .4, edge=.4)
    for dx, dy in ((-15, -40), (3, -50), (16, -42)):
        b.paint(b.oval(x + dx * k, y + dy * k, 4 * k), glow, glow, 0)


def karmazynowy(b, sky):
    sky("#5a0e1c", "#e0502c")
    hill(b, 72, 5, 1.6, .2, "#a02430", "#5a1020")
    fungus(b, 80, 82, .75, "#e03c44", "#8a1424", "#ffc44e", ("#8a3a4a", "#4a1824"))
    hill(b, 84, 3, 1.4, 1.1, "#d03a3e", "#701424")
    fungus(b, 38, 91, 1.2, "#ff5a54", "#a01828", "#ffd86a", ("#a04858", "#5a1c2c"))
    for x, y in ((66, 22), (84, 34), (14, 20)):
        b.paint(b.oval(x, y, 2.6), "#ffc44e", "#ff8a2e", 0)


def wypaczony(b, sky):
    sky("#0e2a44", "#2a9a94")
    hill(b, 72, 5, 1.6, .2, "#1c7a78", "#0e3c4a")
    fungus(b, 80, 82, .75, "#22b0a0", "#0e6468", "#ffb04e", ("#6a4a84", "#362448"))
    hill(b, 84, 3, 1.4, 1.1, "#2ab4a4", "#0e5054")
    fungus(b, 38, 91, 1.2, "#4af0d4", "#12807c", "#ffc05a", ("#8458a0", "#442c5c"))
    for x, y in ((66, 22), (84, 34), (14, 20)):
        b.paint(b.oval(x, y, 2.6), "#a0ffe8", "#4ae0c8", 0)


def dusze(b, sky):
    sky("#122840", "#3a7a90")
    for x in (12, 30, 78):  # ribs of a giant
        b.paint(b.line(((x, 80), (x - 2, 52), (x + 6, 32), (x + 18, 24)), 6.5), "#f4ecd4", "#a49a80", 0, edge=.3)
    hill(b, 80, 4, 1.6, .2, "#8a6c58", "#3c2c2c")
    flame(b, 54, 63, .68, (("#a4fbff", "#1c8ee0"), ("#ffffff", "#a0f4ff")))


def end(b, sky):
    sky("#140a28", "#4c2c74")
    stars(b, ((18, 18, 5), (82, 14, 4), (60, 28, 3), (90, 42, 4), (12, 44, 3)), "#f0d8ff")
    b.paint(b.poly((8, 66), (92, 66), (76, 82), (60, 86), (52, 96), (40, 85), (22, 80)), "#f6f0b0", "#a89a5c", .4,
            edge=.4)
    b.paint(b.box(24, 30, 38, 67), "#5a4478", "#22163a", .3, edge=.35)
    b.paint(b.poly((31, 12), (38, 21), (31, 30), (24, 21)), "#ffd0ff", "#e05ae0", 0, edge=.35)
    b.paint(b.line(((66, 66), (66, 46), (76, 38)), 5), "#a87cc0", "#6a4488", 0, edge=.3)
    b.paint(b.line(((66, 54), (56, 46)), 5), "#a87cc0", "#6a4488", 0)
    for x, y in ((78, 35), (54, 43), (66, 43)):
        b.paint(b.oval(x, y, 6), "#f4d4ff", "#b46ad8", 0, edge=.3)


def dolina(b, sky):
    sky("#5cbcff", "#e0f8ff")
    sun(b, 50, 34, 12)
    peak(b, 14, 74, 32, 44, "#7cc08c", "#3c7a5c", None)
    peak(b, 88, 74, 34, 48, "#7cc08c", "#3c7a5c", None)
    hill(b, 70, 5, 1.0, 1.0, "#a4ec6c", "#3ca048")
    river = b.poly((49, 66), (54, 66), (50, 74), (66, 84), (58, 101), (26, 101), (42, 85), (44, 75))
    b.paint(river, "#c8f6ff", "#3a9ee6", 0, edge=.25)
    tree(b, 20, 88, .8)
    tree(b, 82, 90, .85, "#b0f070", "#2a9440")


def wydmy(b, sky):
    sky("#f09a4a", "#ffeeb0")
    sun(b, 76, 26, 10)
    pyramid = (42, 72)
    b.paint(b.poly((pyramid[0], 28), (80, 74), (4, 74)), "#ffdc84", "#d8963a", 0, edge=.4)
    b.paint(b.poly((pyramid[0], 28), (80, 74), (52, 74)), "#c8843a", "#96561e", 0)
    b.paint(b.poly((42, 28), (51, 39), (33, 39)), "#fffbe0", "#ffd44e", 0)
    hill(b, 76, 6, 1.5, 1.0, "#ffd878", "#c67c28")
    palm(b, 78, 90, .62)


def lod(b, sky):
    sky("#4a8ce0", "#d8f4ff")
    peak(b, 76, 76, 34, 48, "#a8d4f4", "#4a84c4")
    hill(b, 78, 4, 1.5, .2, "#f4fcff", "#98ccec")
    shard(b, 30, 88, 11, 54, -4, "#e8fcff", "#4aa4ea")
    shard(b, 50, 90, 9, 38, 5, "#d0f6ff", "#3a90e0")
    shard(b, 14, 90, 7, 28, -5, "#d0f6ff", "#3a90e0")
    stars(b, ((60, 22, 6), (20, 18, 5), (86, 60, 5)))


def coral(b, x, y, k, top, low):
    b.paint(b.join(b.line(((x, y), (x, y - 34 * k)), 8 * k),
                   b.line(((x, y - 12 * k), (x + 14 * k, y - 20 * k), (x + 15 * k, y - 34 * k)), 7 * k),
                   b.line(((x, y - 16 * k), (x - 13 * k, y - 24 * k), (x - 14 * k, y - 38 * k)), 7 * k)), top, low, .4,
            edge=.4)


def rafa(b, sky):
    sky("#5ce4f0", "#1a6cc4")
    rays(b, "#ffffff")
    hill(b, 86, 4, 1.6, .2, "#ffeab0", "#d0a060")
    coral(b, 24, 90, 1.15, "#ff9cb4", "#e0386c")
    coral(b, 78, 92, .95, "#ffc470", "#ee6c1e")
    b.paint(b.oval(52, 86, 13, 10), "#d8a4ff", "#7a3cc8", .4, edge=.35)
    fish(b, 54, 42, 1.25, "#ffd75a", "#ff7a1e")
    bubble(b, 28, 32, 4)
    bubble(b, 20, 20, 3)


def grzybowy_las(b, sky):
    sky("#2c4a7a", "#8ae0c0")
    hill(b, 70, 5, 1.6, .2, "#3c8a6c", "#1c4c4a")
    mushroom(b, 78, 80, .85, "#8cd8ff", "#2a62d0", "#e8fbff")
    hill(b, 84, 3, 1.5, 1.0, "#4cae70", "#1c5a48")
    mushroom(b, 40, 91, 1.45, "#ff8ad8", "#a02ca8", "#fff0ff")
    stars(b, ((80, 24, 5), (12, 26, 5), (90, 44, 3)), "#e8ffc0")


def magma(b, sky):
    sky("#2c1018", "#b03418")
    peak(b, 50, 88, 48, 58, "#6a4248", "#2c1a24", None)
    crater = b.poly((40, 42), (60, 42), (56, 52), (62, 66), (54, 88), (44, 88), (48, 68), (42, 54))
    b.paint(crater, "#fff0a0", "#ff5a1a", 0, edge=.25)
    b.paint(b.join(b.oval(50, 38, 11, 6), b.line(((50, 38), (40, 18)), 6), b.line(((50, 38), (56, 12)), 7),
                   b.line(((50, 38), (68, 24)), 5)), "#fff6b0", "#ff7a1e", 0, edge=.25)
    b.paint(b.box(0, 86, 100, 101), "#ffb02e", "#e03a14", .5)


def bambus(b, sky):
    sky("#a0ecd0", "#f4fcd8")
    b.paint(b.oval(66, 34, 15), "#ff9a8a", "#f0605a", 0)
    hill(b, 84, 4, 1.4, .2, "#7ed058", "#2c8a40")
    for x, y0, w in ((18, 4, 10), (40, 12, 11), (84, 2, 10)):
        b.paint(b.box(x - w / 2, y0, x + w / 2, 90, 2), "#b4ee6a", "#3c9a40", 0, edge=.4)
        b.paint(b.box(x - w / 2, y0, x - w / 6, 90), "#e0ffa0", "#8ad05c", 0)
        for y in range(y0 + 18, 88, 20):
            b.paint(b.line(((x - w * .55, y), (x + w * .55, y)), 3.4), "#2c7a38", "#2c7a38", 0)
    for x, y, side in ((40, 32, 1), (18, 44, 1), (84, 28, -1), (84, 60, -1), (40, 62, -1)):
        b.paint(b.poly((x, y), (x + side * 13, y - 9), (x + side * 25, y - 5), (x + side * 13, y + 2)), "#8ce05c", "#2a8a40",
                .2, edge=.25)


def groty(b, sky):
    sky("#2a1a50", "#7a3cb0")
    b.paint(b.oval(50, 58, 34), "#e08aff", "#a04ae0", 0, alpha=90)
    for x, w, h in ((14, 10, 22), (84, 11, 26), (60, 6, 12)):
        b.paint(b.poly((x - w, 0), (x + w, 0), (x, h + 8)), "#5a3c8a", "#34205a", .2, edge=.3)
    hill(b, 88, 3, 2, .1, "#5a3c8a", "#2a1a48")
    shard(b, 26, 92, 9, 36, -9, "#a0f4ff", "#2a84e0")
    shard(b, 74, 92, 10, 42, 9, "#ffb4f4", "#c03cc8")
    shard(b, 50, 94, 13, 64, 0, "#f0c8ff", "#8a3ce8")
    stars(b, ((36, 22, 5), (74, 34, 4)))


def burze(b, sky):
    sky("#28304e", "#7a90b4")
    b.paint(b.poly((10, 68), (90, 68), (72, 80), (56, 95), (44, 84), (24, 80)), "#8ad06a", "#5a4a50", .4, edge=.4)
    tree(b, 26, 70, .5)
    b.paint(b.join(b.oval(26, 24, 18, 14), b.oval(50, 18, 22, 17), b.oval(76, 25, 18, 13), b.box(18, 24, 84, 36, 6)),
            "#b4bcd4", "#4a5478", .4, edge=.4)
    b.paint(b.poly((56, 34), (72, 34), (63, 48), (74, 48), (50, 72), (56, 54), (46, 54)), "#fffbd0", "#ffc42e", 0, edge=.45)


def ruiny(b, sky):
    sky("#141a50", "#7a4ab4")
    b.paint(b.oval(66, 30, 16), "#fff4d0", "#e8b8f0", 0)
    b.paint(b.oval(73, 26, 14), "#3a2c78", "#4a3488", 0)
    stars(b, ((18, 16, 6), (40, 28, 4), (90, 14, 4), (90, 50, 4)))
    hill(b, 86, 3, 1.4, .2, "#7a68b0", "#34285e")
    for x, top in ((22, 44), (46, 44), (78, 62)):
        b.paint(b.box(x - 6, top, x + 6, 90), "#f0e8ff", "#8a7cb8", .3, edge=.35)
        b.paint(b.line(((x, top + 4), (x, 88)), 2), "#a898d0", "#6a5c98", 0)
        b.paint(b.box(x - 9, 84, x + 9, 92, 1), "#e0d4f8", "#8a7cb8", .3, edge=.3)
    b.paint(b.poly((10, 44), (14, 34), (52, 34), (58, 44)), "#fbf4ff", "#a494cc", .4, edge=.35)
    b.paint(b.box(69, 57, 87, 64, 1), "#fbf4ff", "#a494cc", .4, edge=.35)


def latarnia(b, sky):
    sky("#6cc8ff", "#d4f2ff")
    cloud(b, 24, 26, .8)
    b.paint(b.poly((56, 24), (101, 6), (101, 44), (56, 34)), "#fff6a0", "#ffe45a", 0, alpha=150)
    b.paint(b.curve(lambda x: 78 + 2.5 * math.sin(x / 7)), "#38b4f0", "#1668b8", .4)
    b.paint(b.oval(50, 88, 38, 15), "#8fe05c", "#2f8a3a", .4, edge=.35)
    b.paint(b.poly((40, 38), (60, 38), (66, 84), (34, 84)), "#ffffff", "#d0dcea", .3, edge=.4)
    for top, half in ((48, 11.4), (68, 14)):
        b.paint(b.poly((50 - half, top), (50 + half, top), (50 + half + 1.4, top + 10), (50 - half - 1.4, top + 10)),
                "#ff6a5a", "#d02a30", 0)
    b.paint(b.box(40, 24, 60, 38, 2), "#fff6a0", "#ffc93c", .3, edge=.4)
    b.paint(b.poly((35, 25), (50, 9), (65, 25)), "#ff6a5a", "#c0222c", .4, edge=.4)


def zatopione(b, sky):
    sky("#2ab8b4", "#0a3a58")
    rays(b)
    hill(b, 86, 4, 1.5, .2, "#3a8a8c", "#123e54")
    for x, top in ((20, 40), (42, 34), (64, 34), (86, 58)):
        b.paint(b.box(x - 6, top, x + 6, 90), "#d8fff0", "#5aa89c", .3, edge=.35)
        b.paint(b.line(((x, top + 4), (x, 88)), 2), "#8ad0c0", "#3a7c78", 0)
    b.paint(b.poly((30, 34), (53, 14), (76, 34)), "#ffe9a0", "#d89a30", .4, edge=.4)
    b.paint(b.oval(53, 27, 5), "#7cf0ff", "#2a9cd0", .3, edge=.3)
    for x, h in ((9, 34), (94, 26)):
        b.paint(b.line([(x + 4 * math.sin(i * 1.6), 94 - h * i / 5) for i in range(6)], 6), "#4ce0a4", "#127064", 0, edge=.3)
    bubble(b, 30, 20, 4)
    bubble(b, 84, 34, 3)


def morze(b, sky):
    sky("#5cc4ff", "#d8f4ff")
    sun(b, 80, 22, 11)
    cloud(b, 26, 22, .8)
    b.paint(b.curve(lambda x: 60 + 3 * math.sin(x / 8)), "#3cc0f4", "#1c78c8", .4)
    b.paint(b.box(47, 18, 52, 66), "#d8a060", "#8a5424", .3, edge=.3)
    b.paint(b.poly((55, 22), (80, 60), (55, 60)), "#ffffff", "#c8dcf0", .4, edge=.35)
    b.paint(b.poly((44, 28), (44, 60), (24, 60)), "#ff8a6a", "#d83c3c", .4, edge=.35)
    b.paint(b.poly((18, 64), (84, 64), (72, 82), (30, 82)), "#e8a050", "#8a4c1c", .5, edge=.35)
    b.paint(b.curve(lambda x: 80 + 3 * math.sin(x / 7 + 2)), "#2a9ce4", "#1258a8", .5)


def land(name, size=18):
    """A landscape with rounded corners in a thin gold frame."""
    b = Board(size)

    def sky(top, low):
        b.paint(b.box(0, 0, 100, 100), top, low, 0)

    globals()[name](b, sky)
    u = 100 / size  # one GUI pixel on the board
    inside = b.box(1.9 * u, 1.9 * u, 100 - 1.9 * u, 100 - 1.9 * u, 2.6 * u)
    # The scene is drawn on the full board and shrunk into the window, so nothing important is cut off.
    window = round(b.px * (size - 3.8) / size)
    scene = Image.new("RGBA", b.image.size)
    at = (b.px - window) // 2
    scene.paste(b.image.resize((window, window), Image.LANCZOS), (at, at))
    b.image = Image.new("RGBA", b.image.size)
    b.paint(b.box(0, 0, 100, 100, 4.2 * u), OUTLINE, OUTLINE, 0)
    b.paint(b.box(.6 * u, .6 * u, 100 - .6 * u, 100 - .6 * u, 3.7 * u), GOLD_LIGHT, "#c07a1c", .4)
    b.paint(b.box(1.5 * u, 1.5 * u, 100 - 1.5 * u, 100 - 1.5 * u, 2.9 * u), OUTLINE, OUTLINE, 0)
    b.image.paste(scene, (0, 0), ImageChops.multiply(inside, scene.getchannel("A")))
    return b.image.resize((size * S, size * S), Image.BOX)


def icon(name, size=10):
    b = Board(size)
    {"range": target_range}.get(name, globals().get(name))(b)
    # Leave room for the outline inside the picture.
    room = round(b.px * .9 / size)
    small = b.image.resize((b.px - 2 * room, b.px - 2 * room), Image.LANCZOS)
    b.image = Image.new("RGBA", b.image.size)
    b.image.paste(small, (room, room))
    return b.finish()


def preview(path):
    pictures = [icon(n) for n in SMALL] + [icon(n, 18) for n in BIG] + [land(n) for n in LANDS]
    out = Image.new("RGBA", (13 * 100, 4 * 100), (84, 100, 120, 255))
    for i, picture in enumerate(pictures):
        k = 88 // picture.width if picture.width < 60 else 1
        out.alpha_composite(picture.resize((picture.width * k, picture.height * k), Image.NEAREST),
                            (i % 13 * 100 + 6, i // 13 * 100 + 6))
    out.resize((out.width, out.height)).save(path)


if __name__ == "__main__":
    preview(sys.argv[1] if len(sys.argv) > 1 else os.path.join("build", "ikonki.png"))
