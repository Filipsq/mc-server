"""Hats that belong to no set: caps, a winter hat, a top hat, hats of a cowboy and a pirate, headphones, sunglasses and the
hat of a wizard."""

import math

import numpy as np
from PIL import Image

import wings3d_kit
from gear3d_beasts import ear
from gear3d_form import around, evenly, rope, skin, solid, squircle
from gear3d_kit import GRAINS, MATERIALS, Piece, along, mix, ramp, rgb, turned, unit
from gear3d_parts import flower, fur, hoop, outlined, pelt, plume, snowflake, star


def _knit(v, w, h, rnd, side):
    """Knitted wool: columns of small loops."""
    y, x = np.mgrid[0:h, 0:w]
    k = x % 4
    loop = (y + np.where((k == 1) | (k == 2), 1, 0)) % 3
    return v + np.where(loop == 0, -0.2, 0.05) + np.where(k == 0, -0.08, np.where(k == 2, 0.06, 0))


def _silk(v, w, h, rnd, side):
    """Silk or polished felt: a soft vertical shine."""
    y, x = np.mgrid[0:h, 0:w]
    k = (x + 0.5) / w
    return v + 0.22 * np.exp(-(((k - 0.3) / 0.09) ** 2)) + 0.1 * np.exp(-(((k - 0.62) / 0.05) ** 2)) if side in "nsew" else v


GRAINS.update({"knit": _knit, "silk": _silk})
MATERIALS.update({
    "velvet": (("#160a38", "#24125a", "#381c86", "#5230b4", "#7450dc", "#a88cff"), "cloth", 0.24, 0.6),
    "cherry": (("#5c0814", "#8e0f20", "#c41c30", "#e8404c", "#ff7c7c", "#ffd8d0"), "cloth", 0.2, 0.6),
    "chalk": (("#8088a4", "#b0b8d0", "#d8deec", "#f2f5fc", "#ffffff", "#ffffff"), "cloth", 0.2, 0.7),
    "coal": (("#0a0a12", "#151520", "#232334", "#36364c", "#54546e", "#9898b8"), "cloth", 0.2, 0.7),
    "satin": (("#08080e", "#12121c", "#1f1f2e", "#30304a", "#50507a", "#a0a0d0"), "silk", 0.16, 0.7),
    "suede": (("#3a1e0c", "#5c3216", "#825028", "#a46e40", "#c49466", "#ecc89c"), "cloth", 0.2, 0.7),
    "wool": (("#0c2c70", "#1448a8", "#206cd8", "#3c96f8", "#7cc4ff", "#d4f0ff"), "knit", 0.18, 0.4),
    "snowwool": (("#90a0c4", "#bcc8e0", "#dfe7f6", "#f4f8ff", "#ffffff", "#ffffff"), "knit", 0.18, 0.4),
    "snowfur": (("#98a8d0", "#c4d2f0", "#e4ecfc", "#f6faff", "#ffffff", "#ffffff"), "fur", 0.18, 0.4),
    "neon": (("#00a0d8", "#00c8ff", "#38e0ff", "#80f0ff", "#d0fcff", "#ffffff"), "plain", 0.0, 0.3),
    "bone": (("#8c7c60", "#bcae90", "#e0d6bc", "#f8f2e0", "#ffffff", "#ffffff"), "plain", 0.24, 0.5),
    "dark": (("#06060a", "#0e0e14", "#181822", "#26263a", "#3c3c58", "#7c7ca0"), "plain", 0.2, 0.8),
})
DARK = "#0c0814"

CROWN = ("..x...x...x..", ".xhx.xhx.xhx.", "..x...x...x..", "..xo..x..ox..", "..xoo.x.oox..", ".xooo.x.ooox.", ".xhooxxxoohx.", ".xhoooooooox.", ".xooooooooox.", ".drrgdrgdrrd.",
         ".xooooooooox.", "..ddddddddd..")
BOLT = ("......xxxx.", ".....xhhx..", "....xhhx...", "...xhhx....", "..xhhxxxx..", ".xhhhhhx...", ".xxxxhx....", "...xhx.....", "..xhx......", ".xhx.......", ".xx........")
GEM = ("...xxxxxxx...", "..xhhxoxoox..", ".xhhxoooxoox.", "xhhxxxxxxxoox", ".xhoxoooxodx.", "..xhoxoxodx..", "...xhoxodx...", "....xhxdx....", ".....xdx.....", "......x......")
SKULL = ("....xxxxxxx....", "...xhhhhooox...", "..xhhhhooooox..", "..xhhhooooood..", "..xddhooodd.d..", "..x..hoo...od..", "..xddodoodood..", "...xoo.oooood..", "xx..xoooood..xx", "xhx.xoxoxod.xox",
         ".xhxxxxxxxxxox.", "...xhox.xoxx...", "...xoxx.xhox...", ".xhoxxxxxxxhox.", "xoox.......xoox", "xx...........xx")


def pixels(rows, colours):
    """A picture from rows of letters; a dot is clear."""
    image = Image.new("RGBA", (max(map(len, rows)), len(rows)), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != ".":
                image.putpixel((x, y), rgb(colours[c]) + (255,))
    return image


def crown(p, mat, rows, n=16, **more):
    """The crown of a hat: rows of (height, radius, how square it is: gear3d_form.squircle)."""
    rings = [around(y, r, k, n) for y, r, k in rows]
    skin(p, mat, rings, lids="z", **more)
    for (y, r, k), (y1, r1, k1) in zip(rows, rows[1:]):
        half = min(r * 0.5 ** (1 / k), r1 * 0.5 ** (1 / k1)) * 0.88
        solid(p, (0, (y + y1) / 2, 0), (2 * half, (y1 - y) * 0.96, 2 * half))
    return rings


def up_the(rows, g, off=0.0):
    """The places of a line that runs up a crown at g degrees."""
    out = []
    for y, r, k in rows:
        x, z = squircle(g, r + off, k)
        out.append((x, y, z))
    return out


def glints(p, spots, colour, size=1.8):
    light = wings3d_kit.sparkle("#ffffff", colour)
    for i, spot in enumerate(spots):
        p.picture(light[i * 3 % 8 :] + light[: i * 3 % 8], spot, (size, size, 0.0), (0, 40 * i, 0), sides="ns", light=15)


def cap(seed, cloth, seam, under, edge, sign, light, glow, chain=None):
    """A cap: a round crown of six parts, a bent peak with a bright edge, a sign of metal over it."""
    p = Piece(seed, DARK)
    rows = ((6.1, 4.95, 8), (8.3, 5.1, 7), (10.2, 4.85, 4.6), (11.6, 4.0, 3.4), (12.4, 2.6, 2.6), (12.75, 1.0, 2))
    crown(p, cloth, rows)
    for g in (36, 90, 144, 216, 270, 324):
        rope(p, seam, up_the(rows, g, 0.06), 0.42, 0.3, turned(0, -g, 0) @ (0, 0, -1), edge=0.3, light=glow and 11 or 0, ghost=True)
    p.round(seam, (0, 12.85, 0), 0.95, 0.6)
    rope(p, seam, around(6.3, 5.12, 8), 0.75, 0.35, (0, 1, 0), True)
    # the peak: a sheet that is bent over the brow
    lines = []
    for reach, up in ((0.0, 0.0), (0.5, 0.3), (1.0, 0.0)):
        lines.append([(4.75 * u * (1 + 0.1 * reach), 6.75 - 1.15 * u * u - 1.15 * reach + up, -4.7 + 0.5 * u * u - reach * 5.0 * math.sqrt(max(0.0, 1 - (u * 0.93) ** 2))) for u in np.linspace(-1, 1, 9)])
    skin(p, cloth, lines, False, span=(0.75, 0.6), thick=0.45)
    skin(p, under, [[(x, y - 0.3, z) for x, y, z in line] for line in lines[::-1]], False, span=(0.5, 0.4))
    rope(p, edge, lines[-1], 0.7, 0.55, edge=0.6, light=13 if glow else 0)
    if chain:  # a cord with two buttons where the peak begins
        cord = [(4.95 * math.sin(a), 6.5 - 0.5 * math.sin(a) ** 2, -5.35 + 0.9 * math.sin(a) ** 4) for a in np.linspace(-1.35, 1.35, 12)]
        for i, (a, b) in enumerate(zip(cord, cord[1:])):
            q = np.array(b) - a
            p.box(chain, (np.array(a) + b) / 2, (0.7, float(np.linalg.norm(q)) + 0.12, 0.55), along(q, (0, 0, 1), 24 * (-1) ** i), edge=0.8)
        p.gem((5.15, 6.2, -3.6), 1.7, (0, -68, 0), "ruby", light=9, pair=True)
    outlined(p, sign, (0, 9.35, -5.5), 5.0, turned(7, 0, 0), 0.8, light=light)
    # the strap at the back
    p.box(seam, (0, 6.5, 5.35), (4.8, 1.0, 0.5))
    p.box("gold", (0.9, 6.5, 5.65), (1.4, 1.4, 0.5))
    glints(p, ((3.4, 11.4, -6.4), (-3.6, 7.8, -7.2)), glow or "#ffd84a")
    return p


def red_cap():
    return cap(281, "cherry", "gold", "dark", "gold", pixels(CROWN, {"x": "#a8640c", "h": "#fff8c0", "o": "#ffc83c", "d": "#8a4a08", "r": "#e02840", "g": "#40c8ff"}), 7, None, "gold")


def black_cap():
    return cap(282, "coal", "neon", "satin", "neon", pixels(BOLT, {"x": "#00a8f0", "h": "#e8feff"}), 15, "#38d8ff")


def white_cap():
    return cap(284, "chalk", "cherry", "cherry", "gold", pixels(GEM, {"x": "#8c0c24", "h": "#ffc8c8", "o": "#ff4058", "d": "#b81434"}), 9, None, "silver")


def ball(p, mat, at, r, n=8, rows=4, **more):
    """A ball of plates."""
    at = np.array(at, float)
    rings = [[at + (r * math.cos(t) * math.sin(g), r * math.sin(t), -r * math.cos(t) * math.cos(g)) for g in np.linspace(0, 2 * math.pi, n, False)]
             for t in np.linspace(-math.pi / 2, math.pi / 2, rows + 1)]
    skin(p, mat, rings, **more)
    solid(p, at, (r * 1.1,) * 3)


def ball_of_fur(p, mat, at, r, width, tones, n=26):
    """A round tuft of fur: short locks in all directions on a soft heart."""
    at = np.array(at, float)
    ball(p, mat, at, r * 0.84, 10, 6, span=(0.95, 0.6))
    for i in range(n):
        y = 1 - 2 * (i + 0.5) / n
        a, d = i * 2.39996, math.sqrt(1 - y * y)
        out = np.array((math.cos(a) * d, y, math.sin(a) * d))
        p.box(mat, at + out * r * 0.8, (width, r * 0.5, width), along(out, (0.3, 0.2, 1)) @ turned(p.rnd.uniform(-16, 16), 45 * i, p.rnd.uniform(-16, 16)), sides="nsewu", edge=0.2, ghost=True, tone=0.12 * y)


def fur_roll(p, mat, ring, r, n, size, seed=5):
    """A roll of fur along a ring: soft tufts beside each other."""
    middle = np.mean(np.array(ring, float), 0)
    for row, (up, out_by, count) in enumerate(((0.55, 0.35, n), (-0.45, 0.45, n))):
        for at in evenly(ring, count, 0.5 * row):
            out = unit((at - middle) * (1, 0, 1))
            m = along((0, 1, 0), out) @ turned(p.rnd.uniform(-20, 20), p.rnd.uniform(-20, 20), p.rnd.uniform(-22, 22))
            p.box(mat, at + out * out_by * r + (0, up * r, 0), (size * p.rnd.uniform(0.9, 1.2), size * p.rnd.uniform(0.8, 1.0), size * 0.8), m, edge=0.25, ghost=True, tone=0.1 * up)


WHITE_FUR = ("#b8c8ec", "#eaf2ff", "#ffffff")


def norse(rows):
    """Knitted figures around a hat: a row of white firs and stars between two lines."""
    figure = ("....x....", "...xxx...", "..xxxxx..", "....x....", "...xxx...", "..xxxxx..", ".xxxxxxx.", "....x....")

    def paint(picture, spot):
        g = np.degrees(np.arctan2(spot[..., 0], -spot[..., 2])) % 360
        x = (g / 360 * 144).astype(int) % 18
        y = np.round((rows[1] - spot[..., 1]) * 4).astype(int)
        out = picture.copy()
        white = np.array(rgb("#f4f9ff"), float)
        for v in range(picture.shape[0]):
            for u in range(picture.shape[1]):
                a, b = x[v, u], y[v, u]
                hit = b in (-2, 9) or 0 <= b < 8 and (a < 9 and figure[b][a] == "x" or a >= 9 and (a - 13, b - 4) in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1), (2, 2), (-2, 2), (2, -2), (-2, -2)))
                if hit:
                    out[v, u] = picture[v, u] * 0.25 + white * 0.75
        return out

    return paint


def winter_hat():
    """A knitted hat with a pattern of firs, a brim of white fur, a big pompom, ear flaps with braids and a snowflake."""
    p = Piece(283, "#1c2c5c")
    rows = ((6.6, 4.95, 7), (8.4, 5.1, 6), (10.4, 4.9, 4.6), (12.0, 4.1, 3.4), (13.1, 2.7, 2.6), (13.6, 1.2, 2))
    crown(p, "wool", rows, span=(0.72, 0.5), paint=norse((8.3, 10.6)))
    for i in range(8):  # cables
        rope(p, "snowwool", up_the(rows, 45 * i + 22.5, 0.1)[2:], 0.75, 0.55, turned(0, -45 * i - 22.5, 0) @ (0, 0, -1), edge=0.4, ghost=True)
    # the brim: a roll of fur
    skin(p, "snowfur", [around(5.6, 5.0, 7), around(5.9, 5.75, 6), around(7.0, 6.05, 5.5), around(8.1, 5.75, 6), around(8.5, 5.0, 7)], span=(0.95, 0.6))
    solid(p, (0, 7, 0), (10.6, 2, 10.6))
    fur_roll(p, "snowfur", around(7.0, 5.7, 5.5, 32), 1.3, 22, 1.55)
    # ear flaps and braids
    flap = [[(5.15 + 0.1 * math.sin(math.pi * t) + 0.12 * t, 6.2 - 4.4 * t, 0.2 + u * (2.5 - 1.5 * t * t)) for u in np.linspace(-1, 1, 5)] for t in (0, 0.35, 0.7, 1)]
    skin(p, "wool", flap, False, thick=0.8, pair=True, sides="ns", span=(0.5, 0.68))
    rope(p, "snowwool", [line[0] for line in flap] + flap[-1][1:-1] + [line[-1] for line in flap[::-1]], 0.6, 1.05, (1, 0, 0), pair=True)
    p.picture(snowflake(13), (5.85, 4.5, 0.2), (3.1, 3.1, 0.0), (0, -90, 0), True, "n", 8)
    for i in range(6):
        p.box("snowwool" if i % 2 else "wool", (5.35 + 0.14 * (-1) ** i, 1.3 - 0.9 * i, 0.2 - 0.12 * i), (0.95, 1.15, 0.95), (0, 0, 24 * (-1) ** i), True)
    for s in (-1, 1):
        ball_of_fur(p, "snowfur", (s * 5.35, -4.6, -0.6), 1.35, 0.9, WHITE_FUR, 12)
    # the pompom
    ball_of_fur(p, "snowfur", (0, 15.7, 0.2), 2.9, 1.35, WHITE_FUR, 40)
    outlined(p, snowflake(15), (0, 7.3, -7.0), 4.4, turned(4, 0, 0), 0.6, light=12)
    glints(p, ((4.4, 13.6, -3.8), (-5.6, 11.0, -4.4), (3.2, 18.2, 2.4)), "#8ad8ff")
    return p


def card(kind):
    """A playing card, 9 x 13 pixels."""
    red = kind == "heart"
    sign = ((".x.x.", "xxxxx", "xxxxx", ".xxx.", "..x..") if red else ("..x..", ".xxx.", "xxxxx", "xx.xx", "..x.."))
    image = Image.new("RGBA", (9, 13), rgb("#fbf6e8") + (255,))
    ink = rgb("#d81c34" if red else "#181828") + (255,)
    for x in range(9):
        for y in range(13):
            if x in (0, 8) or y in (0, 12):
                image.putpixel((x, y), rgb("#d8a83c") + (255,))
    for y, row in enumerate(sign):
        for x, c in enumerate(row):
            if c == "x":
                image.putpixel((2 + x, 4 + y), ink)
    image.putpixel((1, 1), ink)
    image.putpixel((7, 11), ink)
    return image


def brim(p, mat, under, edge, spots, thick=0.5, wide=0.85, span=(0.75, 0.55), light=0):
    """The brim of a hat: a sheet through rings of places, from the inner one to the outer one, with an edging."""
    skin(p, mat, spots[::-1], span=span, thick=thick)
    skin(p, under, [[(x, y - 0.32, z) for x, y, z in ring] for ring in spots], span=(0.42, 0.34))
    rope(p, edge, spots[-1], wide, 0.6, closed=True, edge=0.6, light=light)


def rose(p, at, out, size=1.0):
    """A rose: three rounds of petals that open more and more."""
    at, out = np.array(at, float), unit(out)
    for long, cup, y, n, tones in ((2.3, 14, 0.0, 6, ("#7c0a20", "#c41430", "#ff4458")), (1.8, 38, 0.3, 5, ("#8c0c24", "#d81c38", "#ff5c6c")), (1.2, 62, 0.5, 4, ("#a01028", "#e82c44", "#ff8088"))):
        flower(p, at + out * y * size, long * 2 * size, out, tones, ("#6c0818", "#6c0818"), n, cup, spin=y * 90, light=3)
    p.box("cherry", at + out * 1.0 * size, (0.8 * size,) * 3, (20, 30, 40), light=4)


def top_hat():
    """A magician's top hat of black silk: a red band with a golden buckle, two aces, a rose and a watch on a chain."""
    p = Piece(287, DARK)

    def lift(g, r):
        return 8.2 + 1.9 * abs(math.sin(math.radians(g))) ** 2.5 * r - 0.35 * r * abs(math.cos(math.radians(g)))

    brim(p, "satin", "dark", "gold", [around(lambda g, k=k: lift(g, k), r, 3.4 - k, 20) for r, k in ((4.7, 0), (6.8, 0.45), (8.6, 1.0))])
    rows = ((8.0, 4.95, 5), (11.0, 4.85, 4), (14.0, 4.85, 3.6), (16.6, 5.15, 3.2), (18.8, 5.7, 3))
    crown(p, "satin", rows, 20, span=(0.7, 0.5))
    rope(p, "gold", around(18.8, 5.7, 3, 20), 0.6, 0.6, closed=True)
    skin(p, "cherry", [around(8.5, 5.15, 4.6, 20), around(11.0, 5.1, 4.1, 20)], span=(0.7, 0.5))
    for y in (8.7, 11.0):
        rope(p, "gold", around(y, 5.15, 4.3, 20), 0.5, 0.45, closed=True)
    p.box("gold", (0, 9.9, -5.3), (3.6, 3.4, 0.7))
    p.box("cherry", (0, 9.9, -5.55), (2.2, 2.0, 0.5))
    p.gem((0, 9.9, -5.85), 2.0, (0, 0, 0), "ruby", light=12)
    # aces behind the band
    for x, z, y, turn, kind in ((3.7, -4.55, 12.9, (0, -38, -12), "spade"), (4.75, -3.5, 12.5, (0, -52, -32), "heart")):
        p.picture(card(kind), (x, y, z), (3.6, 5.2, 0.25), turn, sides="nsewu", ghost=False)
    rose(p, (-4.5, 10.5, -4.3), (-1, 0.3, -1.1))
    for way in ((-1.2, -0.7, 0.4), (0.2, -1, -1.1)):
        p.slice(plume(p.rnd, 3.0, 1.7, ("#1c7a30", "#30ac44", "#84d850"), "#0c3414", "#f4ffb8", slits=0, blunt=1.1), (-4.3, 10.0, -4.2), way, (-1, 0.3, -1), 0.3, sides="ns", lift=10)
    # the watch
    spots = p.path(((5.2, 10.6, 0.4), (7.0, 9.6, 1.0), (9.3, 11.6, 1.6), (9.3, 8.0, 2.4)), 9)
    for i, (a, b) in enumerate(zip(spots, spots[1:])):
        p.box("gold", (a + b) / 2, (0.4, float(np.linalg.norm(b - a)) + 0.1, 0.55), along(b - a, (1, 0, 0)) @ turned(0, 90 * (i % 2), 0), edge=0.4)
    foot = spots[-1] + (0.1, -2.0, 0)
    p.round("gold", foot, 1.65, 0.8, (0, 0, 90))
    for s in (-1, 1):
        p.picture(clock(13), foot + (0.46 * s, 0, 0), (2.8, 2.8, 0.0), (0, -90 * s, 0), sides="n", light=8)
    p.box("gold", foot + (0, 1.8, 0), (0.6, 0.7, 0.6))
    glints(p, ((5.2, 19.8, -4.4), (-6.2, 16.0, -3.4), (3.4, 15.4, -6.4)), "#ffd84a")
    return p


def clock(size, frames=16):
    """The face of a watch with a hand that runs around."""
    out, c = [], (size - 1) / 2
    for i in range(frames):
        image = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        for y in range(size):
            for x in range(size):
                r = math.hypot(x - c, y - c)
                if r <= c + 0.3:
                    a = math.degrees(math.atan2(x - c, c - y)) % 360
                    mark = r > c - 1.6 and min(a % 90, 90 - a % 90) < 9
                    image.putpixel((x, y), rgb("#8a5a10" if r > c - 0.5 else "#5c3a0c" if mark else "#fff8e0") + (255,))
        for turn, long, colour in ((i / frames, c - 1.6, "#d02030"), (0.17, c - 3, "#181828")):
            for k in range(int(long * 2)):
                a = turn * 2 * math.pi
                image.putpixel((round(c + math.sin(a) * k / 2), round(c - math.cos(a) * k / 2)), rgb(colour) + (255,))
        out.append(image)
    return out


def cowboy_hat():
    """A sheriff's hat of suede: a brim rolled up at the sides, a crown with a dent, a braided band with silver, a star and
    feathers."""
    p = Piece(289, "#1c0c04")
    rnd = p.rnd

    def lift(g, k):
        s, c = abs(math.sin(math.radians(g))), math.cos(math.radians(g))
        return 8.1 + k * (4.6 * s**2.6 - (1.5 if c > 0 else 1.0) * abs(c) ** 2)

    brim(p, "suede", "leather", "leather", [around(lambda g, k=k: lift(g, k), r, 3.2 - 0.9 * k, 24, wide=w) for r, k, w in ((4.6, 0, 1), (7.0, 0.22, 1), (9.2, 0.62, 0.98), (10.3, 1.0, 0.9))], span=(0.72, 0.5))
    # the crown narrows to the front and has a dent along its top and one on each side
    rings = []
    for y, r, k, dent in ((8.0, 4.95, 5, 0), (10.6, 4.75, 4, 0), (12.6, 4.4, 3.4, 0.3), (14.2, 3.9, 2.8, 1.0), (14.6, 2.6, 2.4, 1.6), (13.4, 1.0, 2, 1)):
        ring = []
        for x, _, z in around(0, r, k, 20):
            front = max(0.0, -z / r)
            x *= 1 - 0.3 * front * dent * 0.8
            ring.append((x, y - 0.35 * dent * front + 0.25 * dent * max(0, z / r) - (0.9 * dent if y > 14 and abs(x) < 1.2 else 0), z * 1.04))
        rings.append(ring)
    skin(p, "suede", rings, lids="z", span=(0.72, 0.5), tone=lambda r, i: -0.12 * (r == 4))
    solid(p, (0, 10, 0), (8.4, 5, 8.4))
    # the band
    for i in range(24):
        g = 15 * i
        x, z = squircle(g, 5.1, 4.6)
        p.box("leather" if i % 2 else "cherry", (x, 9.25, z), (1.75, 1.0, 0.6), turned(0, -g, 0) @ turned(0, 0, 26 * (-1) ** i), edge=0.6)
    for x, z, y in ((5.4, -2.4, -90), (5.4, 2.0, -90), (2.6, 5.4, 180)):
        p.round("silver", (x, 9.3, z), 1.3, 0.5, turned(0, y, 0) @ turned(90, 0, 0), True)
        p.box("sapphire", np.array((x, 9.3, z)) + turned(0, y, 0) @ (0, 0, -0.3), (0.95, 0.95, 0.5), turned(0, y, 45), True, light=8)
    # the star of the sheriff
    m = turned(8, 0, 0)
    outlined(p, star(23, points=5), (0, 11.1, -5.55), 5.8, m, 0.8, light=6)
    p.round("gold", (0, 10.9, -6.05), 1.05, 0.5, m @ turned(90, 0, 0))
    # feathers behind the band
    for way, long, colours, tip in (((0.5, 1, 0.75), 10.0, ("#f0e8dc", "#ffffff", "#ffffff"), "#4a2410"), ((0.7, 0.8, 0.95), 8.0, ("#a83c14", "#d8601c", "#f49040"), "#2c1408"), ((0.3, 1, 1.0), 7.0, ("#0c7c8c", "#18b4c0", "#60e8e8"), "#083c48")):
        p.slice(plume(rnd, long, 2.4, colours, mix(tip, "#000000", 0.2), "#fff8e8", tip=tip, tip_at=0.74, slits=1, blunt=1.3, skew=0.4), (5.2, 9.4, 1.0), way, (1, -0.3, -0.5), 0.4, curve=-14, lift=8)
    p.round("gold", (5.6, 9.5, 0.7), 0.9, 0.6, (0, 0, 90))
    # cords under the chin with a silver bead
    p.horn("leather", ((4.6, 7.6, -1.6), (4.9, 3.0, -2.8), (3.2, -0.6, -4.6), (0.3, -1.4, -4.9)), 0.45, 0.4, 6, True, tip=False)
    p.round("silver", (0, -1.5, -5.0), 0.8, 1.1)
    return p


def pirate_hat():
    """A captain's hat: black felt with golden braid, a skull with crossed bones, a red scarf under it and long plumes."""
    p = Piece(293, DARK)
    rnd = p.rnd
    # the scarf
    skin(p, "cherry", [around(5.7, 4.85, 7), around(8.2, 5.0, 6)], span=(0.7, 0.5))
    rope(p, "gold", around(5.8, 4.92, 7), 0.45, 0.4, closed=True)
    p.box("cherry", (5.4, 6.4, 3.4), (1.7, 1.7, 1.7), (20, 30, 20))
    for way, long in (((0.7, -1, 0.7), 5.6), ((0.2, -1, 0.95), 4.6)):
        foot = np.array((5.5, 6.0, 3.6))
        cloth = p.path((foot, foot + unit(way) * long * 0.5 + (0.8, 0.3, 0), foot + unit(way) * long), 4)
        for a, b, w in zip(cloth, cloth[1:], (1.5, 1.9, 2.2, 2.5)):
            p.box("cherry", (a + b) / 2, (w, float(np.linalg.norm(b - a)) + 0.2, 0.45), along(b - a, (1, 0, 0.6)), edge=0.3)
    # the crown
    crown(p, "coal", ((8.0, 4.9, 5), (10.4, 4.6, 4), (12.2, 3.6, 3), (12.9, 1.8, 2.4)))
    # the brim is turned up at three sides: high in front, lower at the sides, a corner in the middle behind
    steps = np.linspace(0, 360, 28, False)

    def high(g):
        a = abs((g + 180) % 360 - 180)
        return 7.6 - 2.6 * min(1, a / 62) ** 2 if a <= 62 else 5.0 + 1.0 * math.sin(math.pi * (a - 62) / 118) - 0.8 * (a - 62) / 118

    def far(g, k):
        a = abs((g + 180) % 360 - 180)
        corner = math.exp(-(((a - 66) / 20) ** 2)) * 2.3 + math.exp(-(((a - 180) / 30) ** 2)) * 2.0
        x, z = squircle(g, 5.3 + 0.35 * k * 4 * 0.5 + corner * (0.35 + 0.65 * k), 3.4)
        return x, z - 0.3 * k

    rings = [[(far(g, k)[0], 8.0 + high(g) * k, far(g, k)[1]) for g in steps] for k in (0.0, 0.5, 1.0)]
    skin(p, "coal", rings, span=(0.7, 0.5), thick=0.6, tone=lambda r, i: 0.0)
    skin(p, "satin", [[(x * 0.96, y, z * 0.96) for x, y, z in ring] for ring in rings[::-1]], span=(0.5, 0.62))
    rope(p, "gold", rings[-1], 0.85, 1.05, closed=True, edge=0.8)
    lace = [[(x * 1.045, y - 1.05, z * 1.045) for x, y, z in rings[-1]]]
    rope(p, "gold", lace[0], 0.32, 0.25, closed=True, edge=0.3)
    skin(p, "coal", [[(x * 0.8, 8.05, z * 0.8) for x, _, z in rings[0]], rings[0]], span=(0.4, 0.4), sides="ns", thick=0.3)
    m = turned(-4, 0, 0)
    outlined(p, pixels(SKULL, {"x": "#8c7c60", "h": "#ffffff", "o": "#ece2cc", "d": "#a89878"}), (0, 11.5, -6.9), 6.4, m, 0.9, light=5)
    for s in (-1, 1):
        p.box("ruby", np.array((s * 0.9, 12.35, -7.4)), (0.75, 0.75, 0.4), m, light=15)
    # plumes
    for i, (way, long, tones) in enumerate((((0.35, 1, 0.35), 12.0, ("#a81428", "#e42c40", "#ff7c80")), ((0.62, 0.8, 0.7), 11.6, ("#e4dcd0", "#ffffff", "#ffffff")), ((0.75, 0.45, 1.0), 10.2, ("#a81428", "#e42c40", "#ff7c80")), ((0.7, 0.1, 1.2), 8.4, ("#e4dcd0", "#ffffff", "#ffffff")))):
        p.slice(plume(rnd, long, 3.2, tones, "#4c0814" if i % 2 == 0 else "#8c7c70", "#fff4f0", slits=3, blunt=1.6, skew=0.25, barb=2, power=1.2), (6.9, 10.4, 1.6 + 0.3 * i), way, (1, -0.35, -0.45), 0.45, curve=-34, lift=16)
    p.gem((7.2, 10.6, 1.2), 2.6, turned(0, -80, 0), "ruby", light=12)
    p.round("gold", (-5.2, 3.2, -0.4), 1.15, 0.35, (0, 0, 90))
    p.round("coal", (-5.2, 3.2, -0.4), 0.6, 0.45, (0, 0, 90))
    glints(p, ((-4.6, 15.6, -7.6), (3.0, 10.4, -8.2), (9.6, 14.8, 5.0)), "#ffd84a")
    return p


def spectrum(w, h, frames=16, bars=False):
    """Light in all the colours that runs around a ring, or the dancing bars of an equaliser."""
    from gear3d_rainbow import tint

    out = []
    for i in range(frames):
        image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        t = i / frames
        for x in range(w):
            if bars:
                k = x // 2
                high = h * (0.42 + 0.3 * math.sin(2 * math.pi * (t + k * 0.37)) + 0.24 * math.sin(2 * math.pi * (2 * t + k * 0.21)))
            for y in range(h):
                if bars:
                    lit = h - y <= high and x % 2 == 0 if w > 8 else h - y <= high
                    c = tint(x / w * 0.9 - t) if lit else rgb("#10101c")
                    if lit and h - y > high - 1:
                        c = mix(c, "#ffffff", 0.6)
                else:
                    c = tint(x / w - t)
                    c = mix(c, "#ffffff", 0.45 if y == 0 else 0.1)
                image.putpixel((x, y), tuple(int(v) for v in c) + (255,))
        out.append(image)
    return out


def headphones():
    """Big headphones for players: light runs around the cups, bars dance on them, two lit cat ears and a microphone."""
    p = Piece(295, DARK)
    # the bow over the head
    for i in range(11):
        a = math.radians(-80 + 16 * i)
        at = np.array((math.sin(a) * 6.0, 4.4 + math.cos(a) * 5.7, 0.2))
        k = turned(0, 0, -math.degrees(a))
        p.box("dark", at, (1.95, 1.0, 3.0), k, edge=0.5)
        p.box("neon", at + k @ (0, 0.5, 0), (1.9, 0.35, 1.1), k, light=14, sides="nsewu", edge=0.2)
        if 1 < i < 9:
            p.box("cherry", at - k @ (0, 0.75, 0), (1.85, 0.7, 2.5), k, edge=0.4)
    # the cups
    ring, bars = spectrum(64, 4), spectrum(12, 10, bars=True)
    side = turned(0, 0, 90)
    for r, thick, x, mat in ((3.5, 1.0, 5.0, "cherry"), (3.9, 1.4, 6.1, "dark"), (3.2, 0.8, 7.1, "satin")):
        p.round(mat, (x, 3.8, 0.2), r, thick, (0, 0, 90), True)
    for s in (-1, 1):
        hoop(p, (s * 6.95, 3.8, 0.2), 3.35, side, None, 0.8, 0.5, 16, ring, 15)
        p.picture(bars, (s * 7.56, 3.8, 0.2), (3.2, 2.7, 0.0), (0, -90 * s, 0), sides="n", light=15)
        p.box("dark", (s * 6.2, 7.9, 0.2), (1.5, 1.6, 2.2), (0, 0, s * -14))
    # cat ears of light
    ear(p, "dark", "neon", (3.75, 9.3, 0.1), (0.42, 1, 0), 3.4, 4.0, 1.0, (-0.08, 0, -1), 0.5, True, glow=15)
    # the microphone
    p.horn("dark", ((-6.8, 1.8, -1.6), (-7.4, -0.4, -3.6), (-5.4, -0.9, -5.8), (-2.6, -0.4, -6.2)), 0.7, 0.55, 7, tip=False)
    p.round("dark", (-2.3, -0.3, -6.2), 1.0, 1.5, (0, 0, 80))
    p.box("neon", (-1.6, -0.2, -6.25), (0.4, 0.8, 0.8), (0, 0, -10), light=15)
    # rings of sound
    for s in (-1, 1):
        p.picture(waves(), (s * 9.6, 3.8, 0.2), (3.6, 7.2, 0.0), (0, 0 if s > 0 else 180, 0), sides="ns", light=15)
    return p


def waves(w=14, h=28, frames=8):
    """Sound that runs away from its source to the right."""
    from gear3d_rainbow import tint

    out = []
    for i in range(frames):
        image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        for y in range(h):
            for x in range(w):
                r = math.hypot(x + 4, (y - h / 2 + 0.5) * 0.9)
                if abs(math.degrees(math.atan2(y - h / 2 + 0.5, x + 4))) < 42 and r < w + 3:
                    k = (r - i * 6 / frames) % 6
                    if k < 1.1 and (r < w - 1 or (x + y) % 2):
                        image.putpixel((x, y), tuple(int(v) for v in mix(tint(r / 18 - i / frames), "#ffffff", 0.25)) + (255,))
        out.append(image)
    return out


def lens(w, h, frames=16):
    """A dark glass with a gleam that sweeps over it."""
    out = []
    for i in range(frames):
        image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        for y in range(h):
            for x in range(w):
                if (x in (0, w - 1)) and y in (0, h - 1) or y == h - 1 and x in (1, w - 2) or y == h - 2 and x in (0, w - 1):
                    continue
                c = ramp(("#04040c", "#141030", "#3c1c6c", "#a03c78", "#ff8c4c"), 0.05 + 0.75 * (y / h) ** 1.6)
                k = x + y * 0.8 - (i * 3.2 - 6)
                if 0 <= k < 2 or 3 <= k < 3.9:
                    c = mix(c, "#ffffff", 0.75 if k < 2 else 0.5)
                elif y < 2 and x < 5:
                    c = mix(c, "#ffffff", 0.35)
                image.putpixel((x, y), tuple(int(v) for v in c) + (255,))
        out.append(image)
    return out


def sunglasses():
    """Sunglasses in a golden frame: a sunset in the glass and a gleam that runs over it."""
    p = Piece(297, DARK)
    glass = lens(17, 12)
    for s in (-1, 1):
        m = turned(0, -s * 6, 0)
        at = np.array((s * 2.4, 3.7, -4.95))
        p.box("dark", at, (4.1, 2.9, 0.4), m, sides="s")
        p.picture(glass, at - m @ (0, 0, 0.26), (4.2, 3.0, 0.0), m, sides="n", light=9)
        frame = [(-2.15, 1.55), (2.15, 1.55), (2.2, -0.6), (1.35, -1.6), (-1.35, -1.6), (-2.2, -0.6)]
        rope(p, "gold", [at + m @ (x, y, -0.05) for x, y in frame], 0.55, 0.85, m @ (0, 0, -1), True, edge=0.8, lap=0.35)
        # the arm
        p.box("gold", (s * 4.72, 4.75, -4.35), (0.55, 0.95, 1.5), (0, s * 10, 0))
        p.box("dark", (s * 4.78, 4.8, -0.6), (0.4, 0.62, 6.6))
        p.box("dark", (s * 4.78, 4.1, 3.1), (0.4, 0.66, 1.9), (-42, 0, 0))
        p.box("gold", (s * 4.86, 4.8, -2.2), (0.42, 0.7, 0.7), edge=0.8)
    p.box("gold", (0, 4.35, -5.1), (1.0, 0.5, 0.7))
    p.box("gold", (0, 5.2, -5.1), (2.6, 0.5, 0.7))
    glints(p, ((4.6, 5.9, -5.9), (-1.0, 2.6, -5.9)), "#ffd84a", 2.0)
    return p


STAR = ("....#....", "....#....", "...###...", "#########", ".#######.", "..#####..", "..#####..", ".###.###.", ".#.....#.")


def sewn_star(light="#fff6c0", colour="#ffd84a", dark="#e09a1c"):
    """A five-pointed star of gold thread, 9 x 9 pixels."""
    image = Image.new("RGBA", (9, 9), (0, 0, 0, 0))
    for y, row in enumerate(STAR):
        for x, c in enumerate(row):
            if c == "#":
                image.putpixel((x, y), rgb(light if (x, y) in ((4, 1), (3, 3), (4, 3), (4, 4), (4, 2)) else dark if y > 5 or x > 6 else colour) + (255,))
    return image


def wizard_hat():
    """A wizard's hat: a wide brim that waves, a tall soft cone that bends over, stars sewn on it, a band with a buckle and a
    little moon that hangs from the tip."""
    p = Piece(71)
    rnd = p.rnd
    # the brim: twelve flaps around the head, each at its own angle
    flaps = 12
    for i in range(flaps):
        g = 360 / flaps * i
        wave = math.sin(math.radians(g * 2 + 30)) * 9 + (6 if 60 < g < 120 else 0)
        m = turned(0, -g, 0)
        for near, far, drop in ((3.6, 7.0, wave * 0.5), (6.6, 9.6, wave)):
            r = (near + far) / 2
            wide = 2 * far * math.tan(math.pi / flaps) * 0.99
            y = 8.0 + math.sin(math.radians(drop)) * (r - 4.4) * (1.0 if near < 5 else 1.0)
            p.box("velvet", m @ (0, 0, -r) + (0, y, 0), (wide, 0.75, far - near), m @ turned(-drop, 0, 0), edge=0.4)
            if near > 5:
                p.box("gold", m @ (0, 0, -far) + (0, 8.0 + math.sin(math.radians(drop)) * (far - 4.4), 0), (wide + 0.1, 0.95, 0.5), m @ turned(-drop, 0, 0), edge=0.6)
    # the cone: rings that get narrower along a bent line
    line = p.path(((0, 8.2, 0), (0, 14.5, -0.6), (0.6, 19.5, 1.0), (4.0, 20.5, 6.4), (5.4, 16.6, 8.6)), 11)

    def radius(t):
        return 4.95 * (1 - t) ** 0.86 + 0.55

    for i, (a, b) in enumerate(zip(line, line[1:])):
        r = radius(i / 10)
        p.round("velvet", (a + b) / 2, r, float(np.linalg.norm(b - a)) + r * 0.16, along(b - a, (0, 0, 1)), tone=0.05 * (-1) ** i, edge=0.7)
    # the band, its buckle
    p.round("gold", (0, 8.75, -0.05), 5.95, 0.5)
    p.round("leather", (0, 9.7, -0.05), 5.8, 1.7)
    p.round("gold", (0, 10.65, -0.1), 5.75, 0.45)
    p.box("gold", (0, 9.7, -5.75), (3.1, 3.0, 0.7))
    p.box("leather", (0, 9.7, -6.05), (1.9, 1.8, 0.4))
    p.gem((0, 9.7, -6.3), 1.8, (0, 0, 0), "sapphire", light=12)
    sewn = sewn_star()
    # stars sewn on the cloth: t is how far up the cone, g the way around it
    for t, g, size in ((0.26, 48, 2.6), (0.4, -30, 2.0), (0.3, 140, 2.4), (0.42, -118, 2.2), (0.54, 26, 1.8), (0.24, -80, 1.8), (0.58, 100, 1.7), (0.7, -20, 1.4)):
        i = min(int(t * 11), 10)
        m = along(line[i + 1] - line[i], (0, 0, 1)) @ turned(0, g, 0)
        slope = 4.95 * 0.86 / 13.5 * (1 - t) ** -0.14
        spot = line[i] + (line[i + 1] - line[i]) * (t * 11 - i) - m @ (0, 0, radius(t) * 0.97 + 0.4)
        p.picture(sewn, spot, (size, size, 0.0), m @ turned(math.degrees(slope), 0, 0), sides="n", light=12)
    # a moon on a thread
    tip = line[-1]
    p.box("gold", tip + (0.05, -0.9, 0.2), (0.25, 1.8, 0.25))
    p.picture(moon(), tip + (0.05, -3.0, 0.2), (2.9, 2.9, 0.6), (0, 30, 0), sides="nsewud", light=15, ghost=False)
    # small lights that circle the tip
    light = wings3d_kit.sparkle("#ffffff", "#8ad4ff")
    for i, spot in enumerate(((7.4, 21.0, 2.0), (-3.6, 18.6, 3.6), (2.4, 23.0, 7.4), (-5.2, 13.8, -2.4))):
        p.picture(light[i * 2 % 8 :] + light[: i * 2 % 8], spot, (1.9, 1.9, 0.0), (0, 40 * i, 0), sides="ns", light=15)
    return p


def moon(size=12):
    image = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    c = (size - 1) / 2
    for y in range(size):
        for x in range(size):
            d, e = math.hypot(x - c, y - c), math.hypot(x - c - 2.6, y - c + 1.4)
            if d <= c + 0.2 and e > c * 0.74:
                image.putpixel((x, y), rgb("#fffbe0" if x + y < c * 1.5 else "#ffe27a" if d < c * 0.92 else "#e8a020") + (255,))
    return image


PIECES = {
    "glowa_czapka": (red_cap, "head"),
    "glowa_czapka_czarna": (black_cap, "head"),
    "glowa_czapka_biala": (white_cap, "head"),
    "glowa_zimowa": (winter_hat, "head"),
    "glowa_cylinder": (top_hat, "head"),
    "glowa_kowboj": (cowboy_hat, "head"),
    "glowa_pirat": (pirate_hat, "head"),
    "glowa_sluchawki": (headphones, "head"),
    "glowa_okulary": (sunglasses, "head"),
    "glowa_czarodziej": (wizard_hat, "head"),
}
