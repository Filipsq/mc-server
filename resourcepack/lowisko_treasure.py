"""Jak złowić Lewiatana: what is buried on the islands (Java: Relic.java, DigShow.java, Crown.java, the windows of the pirate and
of the treasures): twenty relics, the chest with its lid, the hole, the shovel, the rolled-up map and the crown of the
richest player.

Everything is put together from cubes like the fish, with the tools of lowisko_fish_kit.py, and shares one small palette. A
relic stands on y = -8, the bottom of its block, and looks to +z, so it fits on a pedestal in a house as it is.

Run it alone (python3 resourcepack/lowisko_treasure.py) to make only its files again; the pictures for the windows
are asked for by lowisko_windows.py.
"""
import math
import os
import sys

from PIL import Image

from lowisko import Palette, model, noise, recolour
from lowisko_fish_kit import ball, drum, lathe, limb, poly, rod

PICTURE = "paleta_skarby"
LOW = -8
INK, WHITE = "#17131f", "#ffffff"


class Form:
    def __init__(self):
        self.body = {}

    def put(self, x1, y1, z1, x2, y2, z2, colour):
        for x in range(x1, x2 + 1):
            for y in range(y1, y2 + 1):
                for z in range(z1, z2 + 1):
                    self.body[x, y, z] = colour(x, y, z) if callable(colour) else colour

    def dots(self, colour, *places):
        for p in places:
            self.body[p] = colour

    def front(self, rows, left, top, tones):
        """Paint on whatever is in front: a picture of letters, row by row from the top."""
        for down, row in enumerate(rows):
            for i, letter in enumerate(row):
                x, y = left + i, top - down
                deep = [z for a, b, z in self.body if a == x and b == y]
                if letter in tones and deep:
                    self.body[x, y, max(deep)] = tones[letter]


def metal(light, main, low, dark, top=8, bottom=-8):
    """Metal that shines above and on its left side."""
    def rule(x, y, z):
        t = (y - bottom) / (top - bottom) + (.12 if x < 0 else -.1) + (.1 if (x + y + z) % 7 == 0 else 0)
        return light if t > .92 else main if t > .5 else low if t > .2 else dark
    return rule


def gold(top=8, bottom=-8):
    return metal("#fff0a0", "#ffcf3f", "#eda31c", "#b56c10", top, bottom)


def steel(top=8, bottom=-8):
    return metal("#f2f8ff", "#bccbdb", "#8496ab", "#56657c", top, bottom)


def wood(x, y, z):
    return ("#8a5629", "#7a4820", "#94602f")[int(noise(x // 3, y, z, 3) * 3)]


def foot(f, wide, colour=wood, high=2, deep=None):
    """A little stand."""
    deep = wide if deep is None else deep
    f.put(-wide, LOW, -deep, wide - 1, LOW, deep - 1, colour)
    if high > 1:
        f.put(-wide + 1, LOW + 1, -deep + 1, wide - 2, LOW + high - 1, deep - 2, colour)


def kompas():
    """It points to wherever it likes, and its nose gives it away."""
    f = Form()
    foot(f, 4, high=2, deep=3)
    drum(f, "z", 0, 1, 0, 7.4, 2, gold(8, -6))
    drum(f, "z", 0, 1, 1.6, 5.9, .9, "#fff4d6")
    drum(f, "z", 0, 1, -2, 5.4, .6, gold(6, -4))
    f.put(-1, 8, -1, 0, 9, 0, gold())
    drum(f, "z", 0, 11, -.5, 2.1, .6, gold(), hole=1)
    for x, y in ((0, 6), (-1, 6), (5, 0), (5, 1), (-6, 0), (-6, 1), (-1, -5), (0, -5)):
        f.body[x, y, 2] = "#8a5a14"
    f.front(["..kk..kk..", "..kw..kw..", "..........", "..........", ".k......k.", "..kkkkkk.."], -5, 4, {"k": INK, "w": WHITE})
    # The needle is its nose: long, because it lies.
    f.put(-1, 0, 2, 0, 1, 3, "#ff5a4a")
    for i in range(5):
        f.put(-1, 0 + i // 3, 4 + i, 0, (1 if i < 3 else 0) + i // 3, 4 + i, "#ff5a4a" if i < 3 else "#e8eef4")
    return f


def fajka():
    f = Form()
    foot(f, 5, high=1, deep=3)
    f.put(-3, LOW + 1, -1, -1, LOW + 1, 0, "#6a3d18")

    def bowl(x, y, z):
        return "#7a3a1c" if y < -3 else "#9c5228" if noise(x // 2, y, z // 2, 5) < .7 else "#b86a38"
    lathe(f, -3, 0, -6, 4, lambda t: 2.4 + 1.9 * math.sin(math.pi * min(1, t * .62 + .1)), bowl)
    lathe(f, -3, 0, 3, 5, lambda t: 3.4, gold(5, 1))
    lathe(f, -3, 0, 4, 5, lambda t: 2.4, "#2c1a14")
    lathe(f, -3, 0, 4, 4, lambda t: 2.2, "#ff7a2a*12")
    limb(f, [(-1, -5, 0), (3, -4, 0), (6, 0, 0), (9, 5, 0)], lambda s: "#ffcf3f" if .38 < s < .52 else "#2a2230" if s > .52 else "#9c5228")
    for x, y, z, r in ((-3, 8, 0, 1.7), (-1, 11, 0, 2.3), (-4, 13, -1, 1.5)):
        ball(f, x, y, z, r, r, r, "#e4ecf4~170")
    return f


def butelka():
    """A ship in full sail, and nobody knows how it got in."""
    f = Form()
    for x in (-5, 4):
        f.put(x - 1, LOW, -4, x, LOW + 1, 3, wood)
        f.put(x - 1, LOW + 2, -4, x, LOW + 3, -4, wood)
        f.put(x - 1, LOW + 2, 3, x, LOW + 3, 3, wood)
    # The ship.
    for x in range(-5, 5):
        half = 1 if abs(x + .5) > 3.5 else 2
        f.put(x, -3, -half, x, -2 if abs(x + .5) < 3 else -1, half - 1, "#a8622e" if x % 2 else "#8f4f22")
    f.put(-6, -3, -3, 5, -4, 2, lambda x, y, z: "#e8fbff" if noise(x, y, z, 2) < .25 else "#3fa9d8")
    for x, high in ((-3, 3), (1, 4)):
        f.put(x, -1, 0, x, high, 0, "#5a3416")
        f.put(x - 1, 0, 1, x + 1, high - 1, 1, lambda a, y, z: "#ffffff" if y % 3 else "#ff6a5a")
    f.dots("#ff4a4a", (1, 5, 0), (2, 5, 0))

    def glass(x, y, z):
        return "#ffffff~150" if y - z > 5 and x % 9 < 6 else "#bfeaf6~70"
    for x in range(-8, 8):
        r = 5.6 if x < 5 else 4.6
        for y in range(-6, 7):
            for z in range(-6, 6):
                d = math.hypot(y + .5 - .5, z + .5)
                if (r - 1 < d <= r or x in (-8, 7) and d <= r) and (x, y, z) not in f.body:
                    f.body[x, y, z] = glass(x, y, z)
    drum(f, "x", 9.5, 0, 0, 2.2, 1.6, "#bfeaf6~110", keep=True)
    drum(f, "x", 12, 0, 0, 1.8, 1.2, "#c8935a")
    return f


def papuga():
    f = Form()
    tone = gold(8, -7)
    foot(f, 4, "#5a2f6e", 1)
    f.put(-3, LOW + 1, -3, 2, LOW + 1, 2, "#7a4592")
    f.put(-6, -5, -1, 5, -4, 0, wood)
    f.put(-1, LOW + 2, -1, 0, -5, 0, wood)
    ball(f, 0, 0, 0, 3.6, 4.6, 3.2, tone)
    ball(f, 0, 6, .6, 3.1, 3, 3, tone)
    ball(f, 0, 0, 1.4, 2.6, 3.6, 2.5, lambda x, y, z: "#fff0a0" if (y + abs(x)) % 3 == 0 else "#ffdd6a")
    for side in (1,):
        poly(f, [(-3, 3), (1, 3), (1, -2), (-2, -7), (-4, -6)], "#eda31c", at=(3, 4), edge="#b56c10", mirror=True, keep=False)
    # Tail, crest, beak.
    f.put(-2, -8, -4, 1, -3, -3, lambda x, y, z: "#ffcf3f" if (x + y) % 3 else "#eda31c")
    for i in range(4):
        f.put(-1, 8 + i, -1 - i // 2, 0, 9 + i, -1 - i // 2, "#ff5a4a" if i % 2 else "#ffcf3f")
    f.put(-1, 5, 3, 0, 7, 4, "#3a2a34")
    f.put(-1, 4, 4, 0, 5, 5, "#3a2a34")
    for x in (-3, 2):
        f.put(x, 6, 2, x, 7, 3, "#fff6d8")
        f.body[x, 6, 3] = "#e0202e*8"
    f.put(-2, -4, 0, -2, -4, 1, "#b56c10")
    f.put(1, -4, 0, 1, -4, 1, "#b56c10")
    return f


def perla():
    f = Form()

    def ribs(x, y, z):
        a = math.atan2(z + .5 + 6, x + .5)
        return "#ff9fb4" if int(a * 9) % 2 else "#ffc4cf"
    for y, r in ((LOW, 5), (LOW + 1, 6.6), (LOW + 2, 7.6), (LOW + 3, 8)):
        for x in range(-9, 9):
            for z in range(-8, 8):
                d = math.hypot(x + .5, (z + .5) * 1.12)
                if d <= r and (y < LOW + 2 or d > r - 1.7):
                    f.body[x, y, z] = ribs(x, y, z)
                elif d <= r and y == LOW + 2:
                    f.body[x, y, z] = "#fff2ee"
    # The upper half stands open behind it.
    for y in range(LOW + 3, 8):
        for x in range(-9, 9):
            h = (y - LOW - 3) / 11
            wide = 8.4 * math.sqrt(max(0, 1 - (h * 1.02) ** 2.4))
            if abs(x + .5) <= wide:
                scallop = abs(math.sin((x + .5) * .75))
                if h > .86 - .1 * scallop and h > .9:
                    continue
                back = -7 - round(h * 2)
                f.body[x, y, back] = "#ff9fb4" if x % 3 == 0 else "#ffc4cf"
                f.body[x, y, back + 1] = "#fff2ee" if x % 3 else "#ffe0e2"

    def shine(x, y, z):
        t = y - x * .5 + z * .5
        return "#ffffff*4" if t > 2 else "#f4ecff*4" if t > -2 else "#dcd2f4*4" if t > -5 else "#bfb4e4*4"
    ball(f, 0, -1, 0, 5, 5, 5, shine)
    f.dots("#ffffff*9", (-2, 2, 3), (-3, 1, 3), (-2, 1, 3))
    return f


def muszla():
    """Hold it to the ear: it knows more than one song."""
    f = Form()
    foot(f, 4, "#e8cf96", 1)
    whorls = [(-7.5, 4.6, 1.1), (-6, 4, 1.7), (-4.4, 3.2, 2.4), (-2.4, 2.2, 3.3), (0, 1, 4.4), (3, -.6, 5.4)]
    for i, (x, y, r) in enumerate(whorls):
        def coat(a, b, c, i=i):
            return ("#ffb482", "#ffd9ae", "#f58f6a")[(int((a * .8 - b * .9) + 60) // 2) % 3] if i % 2 else ("#ffcfa0", "#fff0d6")[(a - b) // 2 % 2]
        ball(f, x, y, 0, r * .85, r, r, coat)
    for x, y in ((-4, 7), (-1, 7), (2, 6), (5, 5)):
        f.put(x, y - 2, -1, x + 1, y, 0, "#ffe9c8")
    # The mouth.
    for x in range(0, 9):
        for y in range(-6, 3):
            if ((x - 4) / 3.6) ** 2 + ((y + 1.4) / 4) ** 2 <= 1:
                deep = [z for a, b, z in f.body if a == x and b == y]
                if deep:
                    f.body[x, y, max(deep)] = "#ff6f91" if ((x - 4) / 2.6) ** 2 + ((y + 1.4) / 3) ** 2 <= 1 else "#ffe6ee"
    f.put(6, -6, 1, 9, -5, 3, "#ffe6ee")
    f.put(-3, LOW + 1, -2, 1, LOW + 2, 1, "#d8b878")
    # And a note.
    for x, y in ((9, 5), (8, 5), (12, 7), (11, 7)):
        f.put(x, y, 0, x, y + 1, 0, "#5fe0ff*10")
    f.put(9, 6, 0, 9, 11, 0, "#5fe0ff*10")
    f.put(12, 8, 0, 12, 12, 0, "#5fe0ff*10")
    f.put(9, 11, 0, 12, 12, 0, "#5fe0ff*10")
    return f


def maska():
    f = Form()
    foot(f, 3, high=1, deep=3)
    f.put(-1, LOW + 1, -2, 0, -3, -1, wood)
    for x in range(-7, 7):
        for y in range(-7, 8):
            e = ((x + .5) / 6.4) ** 2 + (abs(y - .5) / 7.6) ** 2.4
            if e <= 1:
                z = round(3.2 * math.sqrt(1 - e))
                stripe = "#1fa89a" if abs(x + .5) > 4 else "#27c4b0" if y < 4 else "#1a8d92"
                for c in range(max(0, z - 2), z + 1):
                    f.body[x, y, c] = stripe
    f.front(["....oooooo....", "...oyyyyyyo...", "..............", ".kkkkk..kkkkk.", ".kggkk..kkggk.", ".kkkk....kkkk.", "......yy......",
             "......yy......", ".....yyyy.....", "..............", "..kkkkkkkkkk..", "..kwkwkwkwwk..", "...kkkkkkkk..."],
            -7, 7, {"k": "#0f3340", "o": "#ff6a4a", "y": "#ffd24a", "g": "#fff07a*12", "w": WHITE})
    f.put(-1, 0, 4, 0, 1, 5, "#ffd24a")
    f.put(-2, -1, 4, 1, -1, 4, "#ffd24a")
    for branch, colour in (([(3, 6, 0), (5, 9, 0), (5, 13, 0)], "#ff6a8a"), ([(5, 9, 0), (8, 11, 0), (9, 14, 0)], "#ff8fa6"),
                           ([(1, 7, 0), (1, 11, 0), (2, 15, 0)], "#ffb03a")):
        rod(f, branch, .9, colour, mirror=True)
    for x in (7, 7):
        f.put(6, 1, 0, 7, 4, 1, "#ff8fa6")
        f.put(-8, 1, 0, -7, 4, 1, "#ff8fa6")
    return f


def ananas():
    f = Form()
    foot(f, 4, high=1)

    def amber(x, y, z):
        a = int((math.atan2(z + .5, x + .5) + math.pi) * 3.1)
        cell = (a + (y // 2) % 2) % 2
        return "#ffe48a*7" if cell and y % 2 else "#ffb52a*7" if cell else "#f08a12*6"
    lathe(f, 0, 0, LOW + 1, 4, lambda t: 5.2 * math.sin(math.pi * (.16 + t * .7)) ** .62, amber)
    green = ("#2f9a4a", "#4fc060", "#8ae07a")
    for i, (r, base, high) in enumerate(((4.4, 4, 3), (3, 5, 6), (1.2, 6, 9))):
        for k in range(8 if i < 2 else 3):
            a = k * math.pi / (4 if i < 2 else 1.5) + i * .4
            for h in range(high):
                out = r * (.35 + .75 * h / high)
                x, z = math.floor(math.cos(a) * out), math.floor(math.sin(a) * out)
                f.body[x, base + h - (1 if h == high - 1 and i == 0 else 0), z] = green[(i + h // 2) % 3]
    f.put(-1, 4, -1, 0, 8, 0, green[0])
    return f


def helm():
    f = Form()
    foot(f, 4, high=1)
    f.put(-2, LOW + 1, -2, 1, -4, 1, wood)
    for x in range(-7, 7):
        for z in range(-7, 7):
            for y in range(-4, 7):
                d = math.hypot(x + .5, z + .5)
                r = 6.2 if y < 0 else 6.2 * math.sqrt(max(0, 1 - (y / 7) ** 2))
                if d <= r and (d > r - 1.6 or y >= 5) or d <= r and y >= 0 and d > 6.2 * math.sqrt(max(0, 1 - ((y + 1.4) / 7) ** 2)):
                    if y < -1 and z > 2 and abs(x + .5) < 4:
                        continue
                    f.body[x, y, z] = "#f2f8ff" if y > 4 else "#bccbdb" if y > 1 and x < 3 else "#8496ab"
    lathe(f, 0, 0, -1, 0, lambda t: 6.8, gold(1, -3), keep=False)
    for p in [p for p in f.body if p[1] in (-1, 0) and math.hypot(p[0] + .5, p[2] + .5) < 5.2]:
        del f.body[p]
    f.put(-1, 0, -7, 0, 7, 6, lambda x, y, z: gold(8, -2)(x, y, z) if math.hypot(z + .5, y) > 5.6 else "#8496ab")
    f.put(-1, -4, 6, 0, 0, 7, gold(1, -5))
    for x in (-4, 3):
        f.dots("#fff0a0", (x, -1, 6), (x + (1 if x > 0 else -1), -1, 5))

    def bone(s):
        return "#fff8e6" if s < .55 else "#ecd9b4" if s < .85 else "#c4a477"
    rod(f, [(6.5, 1, 0), (10, 2, 0), (12, 6, 0), (11, 11, 0)], lambda s: 2.1 - 1.7 * s, lambda s, *p: bone(s), mirror=True)
    rod(f, [(6.4, 1, 0), (7.6, 1.2, 0)], 2.6, lambda s, *p: gold(4, -2)(*p), mirror=True, keep=False)
    return f


def rog():
    f = Form()
    for x in (-3, 4):
        f.put(x, LOW, -3, x + 1, LOW, 2, wood)
        f.put(x, LOW, -1, x + 1, -4 if x < 0 else -6, 0, wood)
    f.put(-3, LOW, -1, 5, LOW, 0, wood)

    def horn(s, x, y, z):
        return "#fff4dc" if s < .3 else "#e8cf9e" if s < .55 else "#a87848" if s < .8 else "#5a3a28"
    rod(f, [(-6, 6, 0), (-5, 0, 0), (0, -4, 0), (6, -3, 0), (10, 3, 0)], lambda s: 3.7 - 3 * s, horn)
    lathe(f, -6, 0, 5, 7, lambda t: 4.3, gold(8, 2))
    lathe(f, -6, 0, 7, 8, lambda t: 3.3, lambda x, y, z: "#ffffff" if noise(x, y, z, 4) < .75 else "#fff0c0")
    for x, y, z in ((-9, 9, 1), (-6, 9, 0), (-4, 9, -2), (-8, 9, -2)):
        f.put(x, y, z, x + 1, y, z + 1, "#ffffff")
    f.put(-10, 4, 1, -10, 6, 2, "#ffffff")
    for x, y in ((-4, -2), (4, -4)):
        for p in [p for p in f.body if abs(p[0] - x) <= (1 if x > 0 else 0) and abs(p[1] - y) < 6 and p[1] > -7 and f.body[p] not in ("#8a5629", "#7a4820", "#94602f")]:
            f.body[p] = gold(2, -8)(*p)
    return f


def serce():
    f = Form()
    for x, z, h in ((-4, -3, 3), (3, -3, 4), (-3, 2, 2), (2, 2, 3), (0, -4, 5), (-6, 0, 2), (5, 0, 2)):
        f.put(x - 1, LOW, z - 1, x + 1, LOW, z + 1, "#d8f4ff")
        f.put(x, LOW + 1, z, x, LOW + h, z, "#a4e0fa")
    f.put(-4, LOW, -3, 3, LOW + 1, 2, "#e6faff")

    def ice(x, y, z):
        t = y - x * .6 + z * .8
        if noise(x // 2, y // 2, 0, 9) < .16:
            return "#ffffff*10"
        return "#d4f6ff*7" if t > 5 else "#8fdcff*7" if t > 0 else "#4fb4f0*7" if t > -5 else "#2f7fd4*7"
    for x in range(-8, 8):
        for y in range(-8, 9):
            for z in range(-4, 4):
                a, b, c = (x + .5) / 6.4, (y - 1) / 6.4, (z + .5) / 4.6
                if (a * a + 1.1 * c * c + b * b - 1) ** 3 - a * a * b ** 3 - .1 * c * c * b ** 3 <= 0:
                    f.body[x, y + 2, z] = ice(x, y, z)
    return f


def kiel():
    f = Form()
    foot(f, 5, "#5f7186", 1, 4)
    f.put(-6, LOW + 1, -2, -2, LOW + 4, 1, lambda x, y, z: gold(LOW + 5, LOW)(x, y, z))

    def ivory(s, x, y, z):
        if z >= 1 and .2 < s < .82 and int(s * 26) % 3 == 0 and (x + y) % 3:
            return "#3f8fe0*8"
        return "#fffaf0" if y + x * .3 > 2 else "#f4e6c8" if s < .75 else "#e0c89a"
    rod(f, [(-4, -4, 0), (-6, 1, 0), (-4, 7, 0), (2, 10, 0), (8, 8, 0), (10, 4, 0)], lambda s: 2.7 - 2.1 * s, ivory)
    f.dots("#ff5a4a", (-5, LOW + 3, 2), (-4, LOW + 3, 2))
    return f


def jajo():
    f = Form()
    for i in range(12):
        a = i * math.pi / 6
        x, z = math.cos(a) * 5, math.sin(a) * 5
        ball(f, x, LOW + 1.4, z, 1.9, 1.5 + i % 3 * .4, 1.9, ("#3a3440", "#4c4452", "#2c2832")[i % 3])
    f.put(-4, LOW, -4, 3, LOW, 3, "#ff7a1e*12")

    def scale(x, y, z):
        a = int((math.atan2(z + .5, x + .5) + math.pi) * 2.55 + (y // 2 % 2) * .5)
        crack = noise(a, y // 2, 1, 6) < .17
        if crack:
            return "#ffb42a*13"
        return ("#c2282e", "#9c1c2a", "#e0453a")[int(noise(a, y // 2, 0, 8) * 3)] if y % 2 else "#7a1424"
    lathe(f, 0, 0, LOW + 1, 7, lambda t: 5.6 * math.sin(math.pi * min(1, .13 + t * .87) ** .82) ** .72, scale)
    return f


def rubin():
    f = Form()
    foot(f, 4, "#3a3440", 1)
    for x, z in ((-4, -4), (3, -4), (-4, 3), (3, 3)):
        f.put(x, LOW + 1, z, x, -3, z, gold(-2, -8))
        f.put(x + (1 if x < 0 else -1), -4, z + (1 if z < 0 else -1), x + (1 if x < 0 else -1), -3, z + (1 if z < 0 else -1), gold(-2, -8))
    for y in range(-6, 8):
        r = (y + 7) * .95 if y < 1 else 7 if y < 3 else 7 - (y - 2) * .8
        for x in range(-8, 8):
            for z in range(-8, 8):
                a, b = abs(x + .5), abs(z + .5)
                if max(a, b, (a + b) * .72) <= r:
                    # Facets: every side has its own light.
                    side = (0 if b >= a and z >= 0 else 1 if a > b and x < 0 else 2 if a > b else 3) + (4 if y >= 3 else 0 if y > 0 else 8)
                    tone = ("#ff4a56", "#ff7a72", "#c81838", "#a01030", "#ff8a80", "#ffc4b8", "#f03a4c", "#d02840", "#d81e3c", "#f0404c", "#9c0e2c", "#7a0a24")[side]
                    f.body[x, y, z] = ("#ffe4dc" if y == 7 else tone) + "*8"
    f.dots("#ffffff*12", (-4, 2, 6), (-4, 1, 6), (-3, 2, 6), (4, 4, 5))
    return f


def mlot():
    f = Form()
    foot(f, 6, "#4c4452", 1, 4)

    def rock(x, y, z):
        if noise(x // 2, y // 2, z // 2, 12) < .2:
            return "#ff8a1e*13" if (x + y + z) % 2 else "#ffd24a*13"
        return ("#3a3440", "#4a424f", "#2c2832")[int(noise(x // 2, y // 2, z // 2, 13) * 3)]
    f.put(-7, LOW + 1, -3, 6, LOW + 7, 2, rock)
    for x in (-8, 6):
        f.put(x, LOW + 2, -2, x + 1, LOW + 6, 1, steel(LOW + 7, LOW))
    f.put(-2, LOW + 1, -4, 1, LOW + 7, 3, gold(LOW + 8, LOW))
    f.put(-1, LOW + 8, -1, 0, 10, 0, lambda x, y, z: "#7a4820" if (y + x + z) % 4 else "#a0672f")
    f.put(-1, 1, -1, 0, 6, 0, lambda x, y, z: "#b8342a" if (y + x) % 2 else "#8a2420")
    f.put(-2, 10, -2, 1, 12, 1, gold(13, 8))
    f.dots("#ff5a4a*8", (-1, LOW + 4, 4), (0, LOW + 4, 4), (-1, LOW + 5, 4), (0, LOW + 5, 4))
    return f


def lampa():
    f = Form()
    tone = gold(4, -8)
    lathe(f, 0, 0, LOW, LOW + 3, lambda t: 4 - 2.4 * t if t < .6 else 2.2, tone)
    ball(f, 0, -2, 0, 6, 3.4, 4.6, tone)
    lathe(f, 0, 0, 1, 4, lambda t: 3.2 - 2.4 * t, "#ff8a5a")
    lathe(f, 0, 0, 1, 1, lambda t: 3.8, tone)
    f.put(-1, 4, -1, 0, 5, 0, "#fff0a0")
    limb(f, [(5, -3, 0), (8, -1, 0), (11, 3, 0)], "#ffcf3f")
    f.put(10, 3, -1, 13, 4, 0, "#fff0a0")
    rod(f, [(-5, 0, 0), (-9, 1, 0), (-10, -3, 0), (-6, -5, 0)], .8, "#eda31c")
    f.front(["..r..", ".rrr.", "..r.."], -3, -1, {"r": "#e0304a*6"})
    f.front(["b", "b"], 2, -1, {"b": "#3fb4f0*6"})
    # Somebody is at home.
    smoke = ("#c48aff~190", "#9a5cf0~200", "#e2c4ff~170")
    for i, (x, y, r) in enumerate(((12, 6, 1.2), (12, 8, 1.7), (10, 11, 2.3), (7, 13, 2))):
        ball(f, x, y, 0, r, r, r * .8, smoke[i % 3], keep=True)
    f.dots("#fff07a*13", (6, 9, 1), (13, 12, 1), (3, 14, 0))
    return f


def trojzab():
    f = Form()
    foot(f, 4, lambda x, y, z: "#4a8f8a" if noise(x, y, z, 5) < .6 else "#3a7472", 2)
    f.put(-1, LOW + 2, -1, 0, 5, 0, lambda x, y, z: "#1f7f86" if (y + x + z) % 4 else "#54c8c0")
    f.put(-2, 0, -2, 1, 1, 1, gold(3, -4))
    f.put(-5, 5, -1, 4, 6, 0, gold(8, 2))
    f.put(-2, 4, -2, 1, 7, 1, gold(8, 2))
    f.put(-1, 7, -1, 0, 14, 0, gold(14, 3))
    f.put(-2, 12, -1, 1, 12, 0, gold(14, 3))
    f.body[-1, 15, 0] = f.body[0, 15, 0] = "#fff0a0"
    for x in (-6, 4):
        f.put(x, 5, -1, x + 1, 11, 0, gold(13, 3))
        f.put(x - 1, 10, -1, x + 2, 10, 0, gold(13, 3))
        f.put(x, 12, -1, x + 1, 12, 0, "#fff0a0")
    f.front([".cc.", "cwcc", "cccc", ".cc."], -2, 7, {"c": "#2fe0d0*12", "w": "#e8fffb*13"})
    return f


def diadem():
    f = Form()

    def cushion(x, y, z):
        return "#7a3aa8" if y > LOW + 1 else "#5a2884"
    ball(f, 0, LOW + 2, 0, 7.6, 2.4, 6.6, cushion, power=3.4)
    for x, z in ((-7, -6), (6, -6), (-7, 5), (6, 5)):
        f.put(x, LOW + 1, z, x, LOW + 2, z, "#ffcf3f")
    for x in range(-7, 7):
        for z in range(-6, 6):
            d = math.hypot((x + .5) / 6.3, (z + .5) / 5.4)
            if .8 < d <= 1.02:
                part = (z + .5) / 5.4
                high = 1 + round(max(0, part + .35) * 3.6)
                high += {0: 5, 1: 4, 2: 1, 3: 3, 4: 1}.get(math.floor(abs(x + .5)), 0) if part > .55 else 0
                for y in range(high):
                    f.body[x, LOW + 4 + y, z] = "#d8fff6" if y == high - 1 and high > 3 else "#58d8c8" if (y + x) % 4 == 0 else "#aef0e4"
    f.front([".b.", "bwb", "bbb", ".b."], -2, 1, {"b": "#2f7ff0*10", "w": "#d8ecff*13"})
    f.front([".bb.", ".bw.", ".bb."], -2, 1, {"b": "#2f7ff0*10", "w": "#d8ecff*13"})
    for x in (-5, 4):
        f.put(x, LOW + 6, 4, x, LOW + 7, 4, "#ff7ab8*9")
    return f


def zegar():
    """A diver's helmet that counts the hours down there."""
    f = Form()
    brass = metal("#ffe2a0", "#e0a24a", "#b87430", "#7e4a20", 8, -8)
    lathe(f, 0, 0, LOW, LOW + 2, lambda t: 7.4 - t * 1.4, brass)
    ball(f, 0, 1, 0, 6.6, 6.8, 6.2, brass)
    drum(f, "z", 0, 1, 5.4, 5.3, 1.4, "#7e4a20")
    drum(f, "z", 0, 1, 5.6, 4.4, 1.5, "#e8fbf4*7")
    for k in range(12):
        a = k * math.pi / 6
        f.body[math.floor(math.sin(a) * 3.7), math.floor(1 + math.cos(a) * 3.7), 6] = "#1f6f86"
    f.put(-1, 0, 7, 0, 3, 7, "#12303f")
    f.put(-1, 0, 7, 2, 0, 7, "#12303f")
    f.body[-1, 0, 7] = "#ff5a4a"
    for k in range(6):
        a = k * math.pi / 3 + .5
        f.put(math.floor(math.sin(a) * 5), math.floor(1 + math.cos(a) * 5), 7, math.floor(math.sin(a) * 5), math.floor(1 + math.cos(a) * 5), 7, "#ffe2a0")
    for x in (-8, 6):
        drum(f, "x", x + 1, 1, 0, 2.6, 1, "#7e4a20")
        drum(f, "x", x + (.4 if x < 0 else 1.6), 1, 0, 1.7, 1.2, "#8fe9ff*6")
    f.put(-2, 7, -2, 1, 9, 1, brass)
    f.put(-1, 10, -1, 0, 10, 0, "#ffe2a0")
    for x, y in ((3, 11), (5, 13), (2, 14)):
        f.put(x, y, 0, x, y, 0, "#c4f6ff*6")
    for x, z in ((-6, 3), (5, 3), (-6, -4), (5, -4), (0, 6), (-1, 6)):
        f.body[x, LOW + 1, z] = "#ffe2a0"
    return f


def posag():
    f = Form()

    def stone(*place):
        x, y, z = place[-3:]
        return "#7fd8c0" if noise(x, y, z, 21) < .22 else "#a8f0dc" if x + z * .5 > 1 else "#5fbaa8"

    def rock(x, y, z):
        return ("#5a6f7c", "#6c8290", "#4a5c68")[int(noise(x // 2, y // 2, z // 2, 22) * 3)]
    ball(f, 0, LOW + 1.6, 0, 6.4, 2.6, 5.2, rock, power=3)
    ball(f, -1, LOW + 4, -1, 3.8, 2.4, 3.4, rock)
    # The tail comes round the rock to the front and turns up.
    rod(f, [(0, -2, 0), (4, -3, 2), (5, -5, 5), (1, -6, 6), (-3, -5, 6)], lambda s: 2.6 - 1.5 * s,
        lambda s, x, y, z: "#2f9a94" if (x + y + z) % 3 else "#54c8b8", keep=False)
    poly(f, [(-2, -5), (-8, -1), (-5, -5), (-9, -7), (-3, -7)], "#54c8b8", at=(5, 6), axis="z", edge="#2f9a94", keep=False)
    ball(f, -.4, 1, 0, 2.4, 3.6, 1.9, stone)
    f.put(-3, 1, 1, 2, 2, 2, "#ffcf3f")
    f.dots("#ff7ab8*8", (-2, 2, 2), (1, 2, 2))
    ball(f, 0, 7, .2, 2.6, 2.8, 2.5, stone)
    # Arms: one leans on the rock, one waves.
    rod(f, [(-3, 3, 0), (-5, 0, 0), (-5, -4, 0)], .9, stone)
    rod(f, [(2, 3, 0), (5, 4, 1), (6, 8, 1)], .9, stone)
    # Hair down the back.
    for x in range(-4, 4):
        for y in range(-1, 11):
            for z in range(-4, 2):
                near = ((x + .5) / 3.6) ** 2 + ((y - 7.4) / 3.4) ** 2 + ((z + .8) / 3) ** 2 <= 1
                falls = y < 8 and abs(x + .5) < 3.4 - (y < 1) and -4 <= z <= -2
                if (near or falls) and (x, y, z) not in f.body and not (z > 0 and y < 8):
                    f.body[x, y, z] = "#1f7f86" if (x + y // 3) % 3 else "#2f9a94"
    f.front(["k..k", "k..k", "....", ".oo."], -2, 8, {"k": "#12404a", "o": "#e87a8a"})
    f.put(-3, 10, 0, 2, 10, 1, "#ffcf3f")
    f.dots("#ffcf3f", (-2, 11, 1), (0, 11, 1), (-1, 11, 1), (1, 11, 1))
    f.dots("#ff5a6a*8", (-1, 11, 1), (0, 11, 1))
    return f


RELICS = {"kompas": kompas, "fajka": fajka, "butelka": butelka, "papuga": papuga, "perla": perla, "muszla": muszla, "maska": maska, "ananas": ananas,
          "helm": helm, "rog": rog, "serce": serce, "kiel": kiel, "jajo": jajo, "rubin": rubin, "mlot": mlot, "lampa": lampa,
          "trojzab": trojzab, "diadem": diadem, "zegar": zegar, "posag": posag}


# ---- the chest and what belongs to it ----------------------------------------------------------------------------------


def planks(x, y, z):
    return ("#8a5226", "#7a4520", "#985e2e")[((y + 20) // 3 + int(noise(0, y // 3, 0, 2) * 3)) % 3]


def skrzynia():
    """Without its lid, and full. The hinge is at y 1, z -5; DigShow.java knows it."""
    f = Form()
    f.put(-7, LOW, -5, 6, 0, 4, planks)
    f.put(-6, -4, -4, 5, 0, 3, lambda x, y, z: None)
    f.body = {p: c for p, c in f.body.items() if c}
    f.put(-6, -4, -4, 5, -2, 3, gold(0, -6))
    for x in range(-6, 6):
        for z in range(-4, 4):
            if noise(x, 0, z, 31) < .62 - .06 * abs(x + .5):
                f.body[x, -1, z] = ("#ffcf3f", "#fff0a0", "#eda31c")[int(noise(x, 1, z, 32) * 3)]
    f.dots("#ff4a5e*9", (-3, 0, 1), (-2, 0, 1), (-3, 0, 2)), f.dots("#4fc4ff*9", (3, 0, 0), (3, 0, 1)), f.dots("#7beb80*9", (0, 0, -2), (1, 0, -2))
    ball(f, 2.5, 0, -1.5, 1.3, 1.3, 1.3, "#f4ecff")
    iron = steel(2, -9)
    for x in (-8, 6):
        f.put(x, LOW, -6, x + 1, 0, -5, iron)
        f.put(x, LOW, 4, x + 1, 0, 5, iron)
        f.put(x, LOW, -5, x + 1, LOW, 4, iron)
    f.put(-7, LOW, 5, 6, LOW, 5, iron)
    f.put(-7, 0, 5, 6, 0, 5, "#8496ab")
    f.put(-2, -4, 5, 1, 0, 6, gold(1, -5))
    f.put(-1, -3, 7, 0, -2, 7, INK)
    return f


def wieko():
    f = Form()
    iron = steel(7, 0)
    for z in range(-5, 5):
        high = 1 + round(4.4 * math.sqrt(1 - ((z + .5) / 5.6) ** 2))
        for y in range(1, high + 1):
            if y >= high - 1 or z in (-5, 4) or y == 1 and False:
                f.put(-7, y, z, 6, y, z, planks)
            f.put(-7, y, z, -7, y, z, planks)
            f.put(6, y, z, 6, y, z, planks)
    for z in range(-6, 6):
        high = 1 + round(5 * math.sqrt(max(0, 1 - ((z + .5) / 6.3) ** 2)))
        for x in (-8, 6):
            f.put(x, max(1, high - 1), z, x + 1, high, z, iron)
        f.put(-1, max(1, high - 1), z, 0, high, z, iron)
    for x in (-8, 6):
        f.put(x, 1, -6, x + 1, 2, -5, iron)
        f.put(x, 1, 4, x + 1, 2, 5, iron)
    # A skull, so that everybody knows whose it was.
    f.put(-2, 2, 5, 1, 4, 6, "#f4ead0")
    f.put(-1, 1, 5, 0, 1, 6, "#f4ead0")
    f.dots(INK, (-2, 3, 6), (1, 3, 6), (-1, 2, 6))
    return f


def dol():
    """Round, dark and a little deeper in the middle."""
    f = Form()
    for x in range(-14, 14):
        for z in range(-14, 14):
            d = math.hypot(x + .5, z + .5) + noise(x // 3, 0, z // 3, 41) * 1.6
            if d < 13.4:
                f.body[x, LOW, z] = "#0c0806" if d < 9.5 else "#1c120c" if d < 11.8 else "#33221a"
    return f


def lopata():
    f = Form()
    f.put(-1, -2, -1, 0, 10, 0, wood)
    f.put(-3, 11, -1, 2, 12, 0, "#5a3416")
    for y in range(-11, -1):
        half = 3 if y > -9 else 2 if y > -11 else 1
        f.put(-half, y, 0, half - 1, y, 0, steel(-1, -12))
    f.put(-3, -2, -1, 2, -2, 0, "#56657c")
    return f


def korona():
    """The crown of the richest player: heavy, golden and with a skull that grins at everybody below."""
    f = Form()

    def ring(r1, r2, y1, y2, colour):
        for x in range(-10, 10):
            for z in range(-10, 10):
                if r1 < math.hypot(x + .5, z + .5) <= r2:
                    f.put(x, y1, z, x, y2, z, colour)
    ring(6.4, 8.7, -7, -6, "#c87d12")
    ring(6.9, 8.1, -5, -2, "#ffc93c")
    ring(6.4, 8.7, -1, -1, "#ffe88a")
    # Red velvet inside.
    ring(-1, 6.9, -3, -3, "#a01430")
    ring(-1, 5.4, -2, -1, "#c8203a")
    ring(-1, 3.4, 0, 0, "#d8304a")
    # The points: the ring grows up to a tip at every eighth of the way round, a high one after a low one.
    for x in range(-10, 10):
        for z in range(-10, 10):
            if 6.9 < math.hypot(x + .5, z + .5) <= 8.1:
                eighth = math.atan2(x + .5, z + .5) / (math.pi / 4)
                near = 1 - 2 * abs(eighth - round(eighth))
                high = round((8.5 if round(eighth) % 2 == 0 else 5) * near ** 1.15)
                if high > 0:
                    f.put(x, 0, z, x, high - 1, z, "#ffc93c" if high < 3 else "#ffd95a")
    for k in range(1, 8):
        a = k * math.pi / 4
        x, z = round(math.sin(a) * 7.4), round(math.cos(a) * 7.4)
        top = 7 if k % 2 == 0 else 4
        f.put(x - 1, top, z - 1, x, top + 1, z, "#ff3a52*9" if k % 2 == 0 else "#f4f0ff*7")
        gx, gz = math.floor(math.sin(a) * 8.6), math.floor(math.cos(a) * 8.6)
        f.put(gx, -5, gz, gx + 1, -3, gz + 1, ("#38c8ff*10", "#5cf07a*10")[k % 2])
    # The skull in front, with two bones behind it.
    for i in range(-6, 6):
        for y in (i // 2 - 1, -i // 2 - 2):
            f.put(i, y, 9, i, y + 1, 9, "#fff6e0" if abs(i + .5) > 5 else "#e8dcc0")
    ball(f, 0, 1.5, 8.6, 3.6, 3.4, 2.2, "#fffaf0", power=2.6)
    f.put(-2, -3, 8, 1, -2, 10, "#f4ead0")
    f.front(["kk..kk", "kr..rk", "......", "..kk.."], -3, 2, {"k": INK, "r": "#ff3a52*13"})
    f.front(["k.k.", ".k.k"], -2, -2, {"k": "#8a7a60"})
    return f


def mapa():
    """A rolled-up map, half open, with the red cross to be seen."""
    f = Form()

    def paper(x, y, z):
        return "#f0dba8" if noise(x // 2, y // 2, 0, 51) < .8 else "#dfc48a"
    f.put(-7, -5, 0, 6, 5, 0, paper)
    for y in (-6, 5):
        f.put(-8, y, 0, 7, y + 1, 2, lambda x, b, z: "#e4c88e" if x % 5 else "#cfae70")
        for x in (-8, 7):
            f.put(x, y, 1, x, y, 1, "#8a5a2c")
    f.front(["...gg.........", "..ggggb.......", "..gggggb..r.r.", "...gggb....r..", "....bb.d..r.r.", "........d.....", ".gg...d.......",
             "gggg.d........", ".gg.d........."], -7, 4, {"g": "#8fae5a", "b": "#5ca4b4", "r": "#d8281e", "d": "#a8382a"})
    f.dots("#d8281e", (3, 2, 1), (5, 2, 1), (4, 1, 1), (3, 0, 1), (5, 0, 1))
    return f


THINGS = {"skrzynia": skrzynia, "wieko": wieko, "dol": dol, "lopata": lopata, "korona": korona}
TILT, TURN = 16, -24


def shown(g, turned, name, file, extra, room, sculpture):
    """The model once more, as it lies in a slot or as the big picture of a window."""
    gui = turned([sculpture], TILT, TURN, room)
    g.write_json({"parent": f"mchosting:item/lowisko/{name}", "display": {"gui": gui}} | extra, "models", "item", "lowisko", file + ".json", compact=True)
    g.write_json({"model": {"type": "minecraft:model", "model": f"mchosting:item/lowisko/{file}"}} | ({"oversized_in_gui": True} if room > 16 else {}),
                 "items", "lowisko", file + ".json", compact=True)


# ---- the cabinet of the window (RelicWindow.java) and the marks of a treasure map (TreasureMaps.java) ------------------


def cabinet():
    """Five wooden columns with four shelves, a light behind every place and the sign of the island below."""
    import random

    from PIL import ImageDraw, ImageFilter

    from lowisko_windows import fade, plate, rgb, s, sheet, sign

    wide, high = 162, 92
    image = sheet(wide, high)
    plate(image, (0, 0, wide, high), "#8a5628", "#5c3414", "#d09a58", 4, .8)
    grain, chance = ImageDraw.Draw(image), random.Random(11)
    for _ in range(90):
        x, y, long = 3 + chance.random() * (wide - 6), 3 + chance.random() * (high - 6), 5 + chance.random() * 14
        grain.line((s(x), s(y), s(x), s(min(high - 3, y + long))), fill=rgb(chance.choice(("#7d4c22", "#a5703a", "#6a3e1a")), 170), width=2)
    # The names of the shelves would be too small: gold stars left and right of the cabinet instead.
    for side in (0, 126):
        for i in range(4):
            x, y = side + 18, 10.5 + i * 18
            grain.polygon([(s(x + a), s(y + b)) for a, b in ((0, -5), (1.3, -1.3), (5, 0), (1.3, 1.3), (0, 5), (-1.3, 1.3), (-5, 0), (-1.3, -1.3))],
                          fill=rgb("#ffc93c", 130))
    for column, name in enumerate(("latarnia", "koral", "snieg", "ogien", "burza")):
        x = 36 + column * 18
        plate(image, (x - .5, 0, x + 18, 74), "#0f3a57", "#071c2e", "#e8b45a", 2.4, .7)
        for shelf in range(4):
            y = 1 + shelf * 18
            light = Image.new("RGBA", image.size, (0, 0, 0, 0))
            ImageDraw.Draw(light).ellipse((s(x + 3), s(y + 2), s(x + 14.5), s(y + 15)), fill=rgb("#5fd0ff", 85))
            image.alpha_composite(light.filter(ImageFilter.GaussianBlur(9)))
            board = fade((s(16), s(1.6)), "#c98f4e", "#7d4c22")
            image.paste(board, (s(x + .75), s(y + 16.2)))
        image.alpha_composite(sign(14, name, True), (s(x + 1.75), s(75.5)))
    return image


def lit():
    """Behind a treasure that is there."""
    from lowisko_windows import simple

    return simple(17.5, 16.6, "#3f7fa8", "#17496a", "#ffe08a", 2, .6, .12)


def complete():
    """The tick on the sign of an island whose four are together."""
    from lowisko_windows import sheet, tick, s

    image = sheet(17.5, 18)
    image.alpha_composite(tick(8), (s(9.5), s(9)))
    return image


def pictures():
    """Name: (picture, the rows it is needed at), for lowisko_windows.py."""
    return {"gablota": (cabinet(), [34]), "wybrana_polka": (lit(), [35, 53, 71, 89]), "komplet": (complete(), [107])}


def walker():
    """Where the player is on the treasure map: a hat with a feather from above, its tip shows where they look."""
    from PIL import ImageDraw

    from lowisko_map import SHARP, SIZE, hexrgb

    image = Image.new("RGBA", (SIZE * SHARP, SIZE * SHARP), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    for grow, colour in ((2.2, "#fff6dc"), (0, "#1c2440")):
        d.polygon([((16 + x) * SHARP, y * SHARP) for x, y in
                   ((0, 2.4 - grow * 1.4), (9.6 + grow, 25.6 + grow), (0, 20.4 + grow * .6), (-9.6 - grow, 25.6 + grow))], fill=hexrgb(colour))
    d.polygon([((16 + x) * SHARP, y * SHARP) for x, y in ((0, 6), (5.6, 21), (0, 17.6), (-5.6, 21))], fill=hexrgb("#4f8fff"))
    return image.resize((SIZE, SIZE), Image.LANCZOS)


def towards():
    """At the rim of the treasure map: the X is over there."""
    from PIL import ImageDraw

    from lowisko_map import SHARP, SIZE, hexrgb

    image = Image.new("RGBA", (SIZE * SHARP, SIZE * SHARP), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    for grow, colour in ((2, "#fff6dc"), (0, "#d8281e")):
        d.polygon([((16 + x) * SHARP, y * SHARP) for x, y in
                   ((0, 3 - grow * 1.3), (11 + grow * 1.6, 16 + grow), (4.5 + grow, 16 + grow), (4.5 + grow, 28 + grow), (-4.5 - grow, 28 + grow),
                    (-4.5 - grow, 16 + grow), (-11 - grow * 1.6, 16 + grow))], fill=hexrgb(colour))
    return image.resize((SIZE, SIZE), Image.LANCZOS)


def build(g):

    from lowisko_map import turned

    palette = Palette()
    dark = {"textures": {"p": "mchosting:item/lowisko/paleta_cien"}}
    for name, sculpt in [("skarb_" + n, s) for n, s in (RELICS | THINGS).items()] + [("mapa_skarbu", mapa)]:
        cubes = sculpt().body
        assert all(-24 <= v <= 23 for cube in cubes for v in cube), f"{name} is too big for a model"
        sculpture = model(cubes, palette, PICTURE)
        faces = sum(len(e["faces"]) for e in sculpture["elements"])
        print(f"{name:16} {faces:4} faces")
        assert faces <= 850, f"{name} is too much to draw"
        g.write_json(sculpture, "models", "item", "lowisko", name + ".json", compact=True)
        g.write_json({"model": {"type": "minecraft:model", "model": f"mchosting:item/lowisko/{name}"}}, "items", "lowisko", name + ".json", compact=True)
        if name.removeprefix("skarb_") in RELICS:
            shown(g, turned, name, "ikona_" + name, {}, 15.5, sculpture)
            shown(g, turned, name, "cien_" + name, dark, 15.5, sculpture)
        elif name == "mapa_skarbu":
            shown(g, turned, name, "ikona_" + name, {}, 15.5, sculpture)
            shown(g, turned, name, "duza_" + name, {}, 44, sculpture)
    print(f"{PICTURE}: {len(palette.cells)} colours of 256")
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    for colour, i in palette.cells.items():
        image.putpixel((i % 16, i // 16), recolour(colour, None))
    g.save(image, "textures", "item", "lowisko", PICTURE + ".png")
    # Marks of the game that no other map here uses, with pictures of our own.
    marks = os.path.join(g.OUT, "assets", "minecraft", "textures", "map", "decorations")
    os.makedirs(marks, exist_ok=True)
    walker().save(os.path.join(marks, "blue_marker.png"))
    towards().save(os.path.join(marks, "target_x.png"))


if __name__ == "__main__":
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import generator

    build(generator)
