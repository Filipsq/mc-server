"""Nox, the Shadow Jumper, as large as he should be: the shadow of the Wanderer that has run away from him. He hovers over
the Astral Ruins (see Lair.RUINS) on a trail of smoke, and nobody has ever seen legs on him. How giants are drawn is in
legendy_giants.py.

His hood is drawn to a point, in its dark hangs a mask that is half moon and half night, and a crescent of silver stands
behind it. As the Three Faces of the Night the moon behind him covers the sun, stars burn in his cloak, and two more
faces come out from under it: one laughs and one weeps.

    python3 legendy_eclipse.py        draws only him and what he plays with
"""

import math
import os
import random

from PIL import Image, ImageDraw

import legendy_rigs
from legendy_attack_kit import UPRIGHT, standing
from legendy_court import SKINS as COURT
from legendy_giants import FOOT, SIZE, noise, picture, plane, skins
from legendy_rigs import PACK, _mix, _rgb
from legendy_shrine import Fox, borrow

KEY = "eclipse"
SCALE = 1.9
WHERE = os.path.join(PACK, "textures", "item", "legendy")

# What the eclipse makes of him: his cloth is a window into the sky, and light runs through the smoke.
FURY = {"nox_c": "nox_cf", "nox_s": "nox_sf", "star": "glow_v"}


# ---------------------------------------------------------------- skins


def _night(base, dark, light, haze, star, line, bright):
    """Cloth cut out of the sky at night: heavy folds, a band of haze, stars, and constellations sewn on with thread."""
    def paint(rng):
        cloud, fine, out = noise(rng, SIZE, 16), noise(rng, SIZE, 8), {}
        for y in range(SIZE):
            for x in range(SIZE):
                fold = .5 + .5 * math.sin((x + 5 * cloud(x, y)) * math.pi / 8)
                c = _mix(_rgb(light), _rgb(base), min(1, .2 + 1.1 * fold))
                c = _mix(c, _rgb(dark), max(0, fold - .5) * 1.5)
                band = max(0, 1 - abs((x + y + 18 * fine(x, y)) % 64 - 36) / 11)
                c = _mix(c, _rgb(haze), bright * band * (.35 + .9 * fine(y, x)))
                if rng.random() < .008 + .05 * band:
                    c = _mix(c, _rgb(star), .4 + .6 * rng.random())
                out[x, y] = c
        for _ in range(8):
            x, y, a = rng.uniform(0, SIZE), rng.uniform(0, SIZE), rng.uniform(0, 7)
            for i in range(rng.randrange(3, 6)):
                at = int(x), int(y)
                for dx, dy, much in ((0, 0, 1), (1, 0, .5), (-1, 0, .5), (0, 1, .5), (0, -1, .5)):
                    spot = (at[0] + dx) % SIZE, (at[1] + dy) % SIZE
                    out[spot] = _mix(out[spot], _rgb(star), much)
                a += rng.uniform(-1.1, 1.1)
                long = rng.uniform(6, 11)
                for step in range(2, int(long) - 1):
                    spot = int(x + step * math.cos(a)) % SIZE, int(y + step * math.sin(a)) % SIZE
                    out[spot] = _mix(out[spot], _rgb(line), .5)
                x, y = x + long * math.cos(a), y + long * math.sin(a)
        return out
    return paint


def _silk(base, dark, light):
    """Silk in broad folds, with a sheen on the back of each."""
    def paint(rng):
        cloud, fine, out = noise(rng, SIZE, 16), noise(rng, SIZE, 4), {}
        for y in range(SIZE):
            for x in range(SIZE):
                v = ((x + 7 * cloud(x, y) + y * .12) % 13) / 13
                c = _mix(_rgb(base), _rgb(dark), max(0, 2.2 * v - 1.2) + .16 * fine(x, y))
                out[x, y] = _mix(c, _rgb(light), max(0, 1 - abs(v - .3) / .16) * (.45 + .5 * cloud(y, x)))
        return out
    return paint


def _smoke(base, dark, light, spark):
    """Smoke that hangs down in veils: a noise drawn out and bent by another one."""
    def paint(rng):
        big, veil, fine, out = noise(rng, SIZE, 16), noise(rng, SIZE, 8), noise(rng, SIZE, 4), {}
        for y in range(SIZE):
            for x in range(SIZE):
                bent = x + 13 * big(x, y * .6)
                n = .7 * veil(bent, y * .3) + .3 * fine(bent, y * .45)
                c = _mix(_rgb(dark), _rgb(base), min(1, 1.7 * n))
                c = _mix(c, _rgb(light), max(0, (n - .52) * 2.6))
                line = abs((bent * .5 + 5 * veil(x, y)) % 11 - 5.5) / 5.5
                out[x, y] = _mix(c, _rgb(spark), .8 * max(0, line - .86) / .14)
        return out
    return paint


# name -> (painter, shading from top to bottom, whether it glows)
SKINS = {
    "nox_c": (_night("2b2a68", "121130", "4d4da3", "5c4bb0", "dfe8ff", "7f8fe0", .45), .24),
    "nox_l": (_silk("5f2fa8", "2a1259", "9c63e6"), .22),
    "nox_s": (_smoke("251c45", "0f0b20", "47367c", "5a4796"), .16),
    # The Three Faces of the Night.
    "nox_cf": (_night("3a2a9c", "170f4a", "6a52e0", "e064e8", "ffffff", "9fdcff", .75), .10, True),
    "nox_sf": (_smoke("3a1f7a", "150a33", "7a3fd6", "f0a8ff"), .06, True),
}


def _save(name, tile):
    tile.save(os.path.join(WHERE, "r_" + name + ".png"))


def _small(big, size, least=70, whole=170):
    """A large drawing made small, with a hard edge except where it was drawn half transparent."""
    small, tile = big.resize(size, Image.LANCZOS), Image.new("RGBA", size)
    for y in range(size[1]):
        for x in range(size[0]):
            *c, a = small.getpixel((x, y))
            if a > least:
                tile.putpixel((x, y), tuple(c) + (255 if a > whole else a,))
    return tile


def hems():
    """Four hems of sixteen texels each: cloth in tatters, wisps of smoke, both once they burn, and silk."""
    rng, k = random.Random(1801), 4
    big = Image.new("RGBA", (SIZE * k, SIZE * k))
    draw = ImageDraw.Draw(big, "RGBA")
    rows = ((("191740", "2b2a68", "4d4da3"), 5.4, 1), (("150f2c", "2d2255", "55428f"), 3.0, .75),
            (("2a1a80", "6a3fe0", "f3b4ff"), 4.2, 1), (("2a1259", "5f2fa8", "9c63e6"), 4.8, 1))
    for row, (tones, wide, solid) in enumerate(rows):
        top = row * 16
        for layer, tone in enumerate(tones):
            n = round(SIZE / (wide * (1, 1.15, 1.7)[layer]))
            for i in range(-1, n + 1):
                x, half = (i + .5 * (layer % 2) + rng.uniform(-.25, .25)) * SIZE / n, wide * (.85, .6, .28)[layer]
                deep, bend = rng.uniform(.5, 1) * (15.6, 13, 9)[layer], rng.uniform(-1, 1) * wide * .5
                tears = [(x - half, top), (x + half, top), (x + half * .9 + bend * .3, top + deep * .45),
                         (x + half * .35 + bend * .6, top + deep * .7), (x + bend, top + deep),
                         (x - half * .3 + bend * .5, top + deep * .62), (x - half * .9 + bend * .2, top + deep * .5)]
                draw.polygon([(a * k, min(top + 15.7, b) * k) for a, b in tears],
                             fill=tuple(int(v) for v in _rgb(tone)) + (int(255 * solid),))
    _save("nox_hem", _small(big, (SIZE, SIZE)))


# Half the width of a face at so many texels from its top, of 32.
FACE = ((1.5, 0), (2.4, 4.4), (4, 7.2), (7, 9.5), (11, 10.6), (15, 10.2), (19, 8.6), (23, 6.1), (27, 3.1), (30.5, 0))


def _face(at, k, grow=0.0):
    """The outline of a mask whose cell begins at the point."""
    right = [(at[0] + 16 + (w + grow if w else 0), at[1] + y + (grow if y > 20 else -grow) * (w == 0)) for y, w in FACE]
    left = [(2 * at[0] + 32 - x, y) for x, y in reversed(right)]
    return [(x * k, y * k) for x, y in right + left]


def masks():
    """His three faces and the sign on his cape, in one picture: the calm one, which is half moon and half night; one of
    gold that laughs; one of silver that weeps; the crescent with a star in its arms."""
    k, rng = 12, random.Random(1802)
    big = Image.new("RGBA", (SIZE * k, SIZE * k))
    draw = ImageDraw.Draw(big, "RGBA")
    col = lambda c, a=255: tuple(int(v) for v in _rgb(c)) + (a,)

    def shape(points, at, c, a=255):
        draw.polygon([((at[0] + x) * k, (at[1] + y) * k) for x, y in points], fill=col(c, a))

    def round_(at, x, y, r, c, a=255, flat=1.0):
        draw.ellipse(((at[0] + x - r) * k, (at[1] + y - r * flat) * k, (at[0] + x + r) * k, (at[1] + y + r * flat) * k), fill=col(c, a))

    def glow(at, tones):
        """The colours of a mask, brightest at the upper left, only where it is."""
        cell = Image.new("L", (32 * k, 32 * k))
        ImageDraw.Draw(cell).polygon(_face((0, 0), k), fill=255)
        ramp = Image.new("RGBA", (32, 32))
        for y in range(32):
            for x in range(32):
                v = max(0, min(1, .85 * math.hypot(x - 9, (y - 8) * .8) / 22 + rng.uniform(-.03, .03)))
                ramp.putpixel((x, y), tuple(int(c) for c in (_mix(_rgb(tones[0]), _rgb(tones[1]), 2 * v) if v < .5 else
                                                             _mix(_rgb(tones[1]), _rgb(tones[2]), 2 * v - 1))) + (255,))
        big.paste(ramp.resize((32 * k, 32 * k), Image.NEAREST), (at[0] * k, at[1] * k), cell)

    # the calm one: a crescent of moonlight, and the other half of the face lies in the dark
    at = (0, 0)
    glow(at, ("ffffff", "dfe3fa", "9aa2d8"))
    dark = Image.new("L", (32 * k, 32 * k))
    pen = ImageDraw.Draw(dark)
    pen.polygon(_face((0, 0), k, -.9), fill=255)
    lit = Image.new("L", (32 * k, 32 * k), 255)
    ImageDraw.Draw(lit).ellipse((13.4 * k, -3.6 * k, 45 * k, 34 * k), fill=0)
    dark.paste(0, (0, 0), lit)
    night = Image.new("RGBA", (32 * k, 32 * k), col("2a2168"))
    pen = ImageDraw.Draw(night)
    for _ in range(26):
        x, y = rng.uniform(13, 27) * k, rng.uniform(3, 27) * k
        pen.rectangle((x, y, x + k * .8, y + k * .8), fill=col(rng.choice(("8f9cf0", "5a55b8", "dfe8ff"))))
    big.paste(night, (0, 0), dark)
    for x, s, white, pupil in ((10.6, 1, "17123a", "58e8ff"), (21.2, -1, "58e8ff", "ffffff")):
        shape(((x - 3.6 * s, 12), (x - .4 * s, 12.9), (x + 3.3 * s, 15.2), (x + .4 * s, 15.9), (x - 2.4 * s, 14.6)), at, white)
        shape(((x - 2.0 * s, 13.1), (x + 1.7 * s, 14.9), (x - .2 * s, 14.9)), at, pupil)
    shape(((13.2, 23.1), (16, 22.5), (18.9, 23.1), (16, 23.9)), at, "4a3f8c")
    shape(((16, 3.2), (16.9, 5.9), (19, 6.9), (16.9, 7.9), (16, 10.6), (15.1, 7.9), (13, 6.9), (15.1, 5.9)), at, "ffe08a")
    draw.line([((at[0] + x) * k, (at[1] + y) * k) for x, y in ((9.4, 16.2), (9.8, 19.4), (11.2, 22.6))], fill=col("58e8ff"), width=int(.9 * k))

    # the one that laughs
    at = (32, 0)
    glow(at, ("fff3b8", "ffc93d", "b8701a"))
    for s in (-1, 1):
        x = 16 + 5 * s
        draw.arc(((at[0] + x - 3.6) * k, (at[1] + 10) * k, (at[0] + x + 3.6) * k, (at[1] + 18.5) * k), 190, 350, fill=col("3a1208"), width=int(1.9 * k))
        draw.arc(((at[0] + x - 2.6) * k, (at[1] + 11.6) * k, (at[0] + x + 2.6) * k, (at[1] + 18) * k), 205, 335, fill=col("ff5a2a"), width=int(.9 * k))
        round_(at, 16 + 8 * s, 18.6, 1.3, "ff8a3a", 170)
    shape(((7.4, 18.2), (10.4, 20.2), (16, 21.3), (21.6, 20.2), (24.6, 18.2), (22.6, 22.6), (19.6, 25.6), (16, 26.8), (12.4, 25.6), (9.4, 22.6)), at, "3a1208")
    for i in range(6):
        x = 10.2 + i * 2.05
        shape(((x, 20.3 + .35 * min(i, 5 - i)), (x + 1.6, 20.3 + .35 * min(i, 5 - i)), (x + 1.4, 22.4), (x + .2, 22.4)), at, "fff6da")
    for x in (12.2, 14.8, 17.4):
        shape(((x, 25.4), (x + 1.7, 25.4), (x + 1.4, 23.8), (x + .3, 23.8)), at, "fff6da")
    for i in range(-2, 3):
        shape(((16 + i * 2.6 - .7, 7.4), (16 + i * 2.6, 3.4 + abs(i) * .9), (16 + i * 2.6 + .7, 7.4)), at, "e0561a")

    # the one that weeps
    at = (0, 32)
    glow(at, ("f6f9ff", "b9c6ee", "6573b4"))
    for s in (-1, 1):
        x = 16 + 5 * s
        shape(((x - 3.6 * s, 11.4), (x + .6 * s, 11.9), (x + 3.9 * s, 15.4), (x + .6 * s, 15.6), (x - 2.6 * s, 14)), at, "141040")
        shape(((x - 1.6 * s, 12.8), (x + 2.2 * s, 14.8), (x - .2 * s, 14.4)), at, "58c8ff")
        for dx, y0, y1, w in ((0, 15.2, 25.4, 1.5), (2.5, 15.6, 20.6, .9)):
            shape(((x + dx * s - w / 2, y0), (x + dx * s + w / 2, y0), (x + dx * s * .7 + w / 2, y1), (x + dx * s * .7, y1 + 1.5), (x + dx * s * .7 - w / 2, y1)), at, "3fb4ff")
        draw.line([((at[0] + 16 + a * s) * k, (at[1] + b) * k) for a, b in ((1.8, 9.2), (5.5, 8.4), (8.6, 10.6))], fill=col("4a57a0"), width=int(.9 * k))
    draw.arc(((at[0] + 11.6) * k, (at[1] + 22) * k, (at[0] + 20.4) * k, (at[1] + 29) * k), 205, 335, fill=col("141040"), width=int(1.7 * k))
    round_(at, 16, 6, 1.5, "58c8ff")
    round_(at, 16, 6, .7, "ffffff")

    # the sign: a crescent, its back at the bottom like the one over the ruins, and a star
    at = (32, 32)
    round_(at, 16, 17, 12.6, "dfe6ff")
    hole = Image.new("L", big.size)
    ImageDraw.Draw(hole).ellipse(((at[0] + 16 - 10.6) * k, (at[1] + 11.4 - 10.6) * k, (at[0] + 16 + 10.6) * k, (at[1] + 11.4 + 10.6) * k), fill=255)
    big.paste((0, 0, 0, 0), (0, 0), hole)
    points = [(16 + (5.6 if i % 2 == 0 else 1.5) * math.sin(i * math.pi / 4), 13 - (5.6 if i % 2 == 0 else 1.5) * math.cos(i * math.pi / 4)) for i in range(8)]
    shape(points, at, "ffe08a")
    _save("nox_mask", _small(big, (SIZE, SIZE), 110, 111))


def shades():
    """Two shadows on the floor, their feet at the lower end: his, which has eyes, and that of the Wanderer he ran away
    from, with his hat and his staff."""
    k = 8
    big = Image.new("RGBA", (SIZE * k, SIZE * k))
    draw = ImageDraw.Draw(big, "RGBA")
    tone, soft = (14, 9, 32, 232), (30, 18, 66, 120)

    def both(points, x0, mirror=True):
        """Drawn twice, so that a paler edge goes round it."""
        out = [points] + ([[(32 - x, y) for x, y in points]] if mirror else [])
        return [[((x0 + x) * k, y * k) for x, y in p] for p in out]

    nox = (((16, 2), (18.4, 6), (21.8, 10.4), (22.6, 16.4), (20.6, 20), (16, 21)),       # the hood
           ((16, 18), (24, 20.6), (28.4, 26), (27, 31), (22.4, 30), (24, 44), (20.4, 41), (20.6, 52), (17.8, 48), (16, 62)),
           ((26.4, 27), (29, 26), (31, 34), (29.4, 42), (26.6, 47.4), (28, 40.4), (27.6, 34)))     # an arm and its blade
    man = (((16, 1.4), (19.6, 3), (20.8, 8.2), (27.4, 10.4), (27, 12.2), (16, 12.6)),         # the hat
           ((16, 11), (19.6, 12), (19.8, 17.2), (16, 18.4)),
           ((16, 16.6), (22.4, 19), (24.6, 28), (23, 44), (25, 57), (19.6, 58.4), (18.8, 62.4), (16.6, 62.4), (16, 50)))
    staff = ((27.6, 6), (29.4, 5), (30.8, 8), (29.8, 10.6), (29.4, 62), (28, 62), (27.8, 11), (27, 8.6))
    arm = ((21.6, 20.4), (29.6, 26.6), (28.6, 29.4), (22, 26))
    for grow, c in ((1, soft), (0, tone)):
        for x0, parts in ((0, nox), (32, man)):
            for points in parts:
                for shape in both(points, x0):
                    draw.polygon(shape, fill=c)
                    if grow:
                        draw.line(shape + shape[:1], fill=c, width=int(1.6 * k), joint="curve")
        for points in (staff, arm):
            shape = both(points, 32, False)[0]
            draw.polygon(shape, fill=c)
            if grow:
                draw.line(shape + shape[:1], fill=c, width=int(1.6 * k), joint="curve")
    for s in (-1, 1):
        draw.polygon([((16 + s * x) * k, y * k) for x, y in ((1.1, 14.2), (4.6, 12), (4.4, 14.4), (2, 15.6))], fill=(120, 240, 255, 255))
    _save("nox_shade", _small(big, (SIZE, SIZE), 40, 225))


def eye():
    """The eye of the night: what is between its lids, and under it the iris, which moves."""
    k, rng = 10, random.Random(1803)
    big = Image.new("RGBA", (SIZE * k, SIZE * k))
    draw = ImageDraw.Draw(big, "RGBA")

    def lids(grow, c):
        up = [(32 + x, 17 - (13.4 + grow) * max(0, math.cos(x / (31 + grow) * math.pi / 2)) ** .82) for x in range(-31, 32)]
        low = [(32 + x, 17 + (11 + grow) * max(0, math.cos(x / (31 + grow) * math.pi / 2)) ** .9) for x in range(31, -32, -1)]
        draw.polygon([(a * k, b * k) for a, b in up + low], fill=c)

    for grow, c in ((1.8, "7a2bff"), (.9, "e9c4ff"), (-.4, "2a0f66"), (-1.6, "9a5cf0"), (-2.8, "d9b8ff"), (-4.6, "fbeeff")):
        lids(grow, tuple(int(v) for v in _rgb(c)) + (255,))
    for i in range(16):
        # veins that run from the corners towards the middle
        s = 1 if i % 2 else -1
        x, y, a = 32 + s * 28, 17 + rng.uniform(-1.6, 1.6), rng.uniform(-.34, .34)
        for _ in range(rng.randrange(8, 20)):
            draw.line((x * k, y * k, (x - s * math.cos(a)) * k, (y + math.sin(a)) * k), fill=(196, 44, 150, 255), width=int(.5 * k))
            x, y, a = x - s * math.cos(a), y + math.sin(a), a + rng.uniform(-.35, .35)
    x0, y0 = 14.5, 48
    for r, c in ((14.2, "3a0a44"), (13, "ff3f8a"), (10.6, "ff8a3a"), (7.8, "ffe27a")):
        draw.ellipse(((x0 - r) * k, (y0 - r) * k, (x0 + r) * k, (y0 + r) * k), fill=tuple(int(v) for v in _rgb(c)) + (255,))
    for i in range(30):
        a, long = i * math.pi / 15 + rng.uniform(-.05, .05), rng.uniform(4.5, 7.4)
        draw.line(((x0 + 12.6 * math.sin(a)) * k, (y0 - 12.6 * math.cos(a)) * k, (x0 + (12.6 - long) * math.sin(a)) * k, (y0 - (12.6 - long) * math.cos(a)) * k),
                  fill=(150, 16, 84, 255), width=int(.7 * k))
    draw.polygon([((x0 + x) * k, (y0 + y) * k) for x, y in ((0, -11.6), (2.6, -5), (3.2, 0), (2.6, 5), (0, 11.6), (-2.6, 5), (-3.2, 0), (-2.6, -5))], fill=(18, 6, 34, 255))
    draw.ellipse(((x0 - 7.4) * k, (y0 - 8.4) * k, (x0 - 3.4) * k, (y0 - 4.4) * k), fill=(255, 255, 255, 255))
    _save("nox_eye", _small(big, (SIZE, SIZE), 110, 111))


# ---------------------------------------------------------------- the shadow


class Shade(Fox):
    """A giant in torn cloth."""

    def hem(self, bone, row, x, y, z, w, h, axis="z", turn=None):
        """Tatters that hang down from y: across the body, or along it (axis x). Row: see hems."""
        row = 2 if row < 2 and "nox_c" in self.swap else row
        wide = min(16, w * .5)
        u = self.count * 5 % 11 * (16 - wide) / 10
        self.count += 1
        uv, back = [u, 4 * row, u + wide, 4 * row + 3.95], [u + wide, 4 * row, u, 4 * row + 3.95]
        at = turn + ((x + (w / 2 if axis == "z" else 0), y, z + (0 if axis == "z" else w / 2)),) if turn else None
        if axis == "z":
            self.sheet(bone, "nox_hem", (x, y - h, z), (x + w, y, z), {"north": back, "south": uv}, at)
        else:
            self.sheet(bone, "nox_hem", (x, y - h, z), (x, y, z + w), {"east": back, "west": uv}, at)

    def wisps(self, bone, y, wide, high, row=1):
        """Smoke that hangs down round a limb: two sheets crosswise."""
        for angle in (45, -45):
            self.hem(bone, row, -wide / 2, y, 0, wide, high, "z", ("y", angle))

    def sides(self, make):
        """What only one bone of a pair can do, done for both."""
        for side, s in (("_r", 1), ("_l", -1)):
            make(side, s)


# How wide the picture of a mask is, in units.
WIDE = 12.6


def mask(k, bone, back):
    """What is behind the picture of a mask, so that it is a mask and no painting. Its middle is at the joint."""
    for y, high, half in ((-5.2, 2, 1), (-3.8, 2.2, 2.2), (-2, 6, 3.5), (3.8, 1.3, 2.2)):
        k.b(bone, back, -half, y, -1.8, 2 * half, high, 1.7)


def shining(name, texture, cell, wide):
    """A picture that stands in full light whichever way it looks: the masks and the sun behind the moon.

    :param cell: its left and upper edge and its width in the texture, of 16
    :param wide: how large it is, in units
    """
    u, v, w = cell
    far = wide / 2
    picture(KEY + "_" + name, {"t": "mchosting:item/legendy/" + texture},
            standing("t", 8 - far, 8 + far, 8 - far, 8 + far, (u, v, u + w, v + w), (u + w, v, u, v + w)), UPRIGHT)


def hood(k, bone, trim, lining="nox_l"):
    """The hood without its point: a roof over the dark, open to the front. The joint is at the neck."""
    b, m = k.b, k.m
    b(bone, "black", -3.9, -.6, -3.4, 7.8, 10.6, 5.4)
    m(bone, "black", 0, 6.4, -3.2, 5.4, 4.2, 5, ("z", -45, (0, 11.8, 0)))
    b(bone, "nox_c", -4.6, -1.6, -5.6, 9.2, 10.8, 2.8)
    b(bone, "nox_c", -3.7, 8, -5.2, 7.4, 3, 2.6)
    m(bone, "nox_c", 3.8, -2.2, -3.6, 1.7, 10.2, 8.6)
    m(bone, "nox_c", 4.9, -2.8, -2.6, 1.3, 5.6, 6.4, ("z", 22.5, (5, 2.6, 0)))
    roof = ("z", -45, (0, 13.2, 0))
    m(bone, "nox_c", -.6, 11.4, -4.6, 8.4, 1.8, 9.6, roof)
    m(bone, lining, -.5, 11, 4.4, 8, 1.4, 1, roof)
    m(bone, trim, -.6, 12, 4.8, 8.2, .6, 1.1, roof)
    m(bone, "nox_c", -.6, 12.5, 4.6, 8.8, 1.3, 1.1, roof)
    m(bone, lining, 3.4, -1.8, 4.2, 1.4, 9.8, 1)
    m(bone, trim, 4.5, -2.2, 4.6, .6, 10, 1.1)
    m(bone, "nox_c", 5, -2.6, 4.2, 1.2, 10.6, 1.3)
    # the folds under the chin
    b(bone, "nox_c", -4.2, -3.8, 1.2, 8.4, 2.6, 3.6)
    m(bone, "nox_c", .2, -4.4, 3.2, 5, 2, 1.8, ("z", 22.5, (0, -3.6, 0)))
    m(bone, trim, .1, -4.7, 4, 5.2, .6, 1.3, ("z", 22.5, (0, -3.6, 0)))


def ridge(k, bone, mat, r, z, d, turn=None, y=0.0):
    """A piece of the hood behind its roof, with an edge on top like that; r: from its middle to its edges."""
    for angle in (45, -45):
        k.b(bone, mat, -r * .7071, y - r * .7071, z, r * 1.4142, r * 1.4142, d, ("z", angle, (0, y, z)))


def point(k, first, second, trim):
    """The point of the hood, which falls back over his neck in two pieces; a star hangs from it."""
    ridge(k, first, "nox_c", 4.4, -3.4, 5.4)
    ridge(k, first, "nox_c", 3.6, -6.4, 3.4)
    ridge(k, second, "nox_c", 2.8, -3.4, 4.6)
    ridge(k, second, trim, 2.9, -3.9, .8)
    ridge(k, second, "nox_c", 2.1, -6.6, 3.4)
    ridge(k, second, "nox_c", 1.3, -9.2, 2.8)
    ridge(k, second, trim, .7, -10.4, 1.4)
    k.b(second, trim, -.15, -3.6, -10, .3, 3.2, .3)
    k.b(second, "star", -.8, -4.9, -10.6, 1.6, 1.6, 1.6, ("z", 45))


def crescent(k, bone, mat, r, wide, z, deep, reach=5):
    """A crescent that lies on its back and looks along z: its pieces go so many sixteenths of a round to each side."""
    long = 2 * r * math.tan(math.pi / 16) + .1
    for i in range(-reach, reach + 1):
        w = wide * math.cos(i / (reach + .55) * math.pi / 2) ** .85
        if abs(i) <= 2:
            k.b(bone, mat, -long / 2, -r, z, long, w, deep, ("z", i * 22.5, (0, 0, 0)) if i else None)
        else:
            s, turn = (1, i - 4) if i > 0 else (-1, i + 4)
            k.b(bone, mat, r - w if s > 0 else -r, -long / 2, z, w, long, deep, ("z", turn * 22.5, (0, 0, 0)) if turn else None)


# The links of a blade: (angle, length, height); each begins where the last one ended.
BLADE = ((22.5, 4.6, 3.3), (0, 4.4, 3.2), (-22.5, 4.4, 2.8), (-45, 4, 2.2), (-45, 2.8, 1.2))


def dagger(k, bone, edge):
    """A curved dagger that points along z, its edge down; its handle goes through the joint."""
    b = k.b
    b(bone, "nox_l", -.75, -.75, -2.8, 1.5, 1.5, 5.6)
    b(bone, "sol_e", -1.1, -1.1, -3.6, 2.2, 2.2, 1.2)
    b(bone, edge, -.7, -.7, -4.6, 1.4, 1.4, 1.2)
    b(bone, "sol_e", -1.2, -2.8, 2.4, 2.4, 5.4, 1.2)
    b(bone, "sol_e", -.95, 1.9, 3.2, 1.9, 1.3, 1.5)
    b(bone, "sol_e", -.95, -3.3, 3.2, 1.9, 1.3, 1.5)
    b(bone, edge, -1.4, -.8, 2.3, 2.8, 1.6, 1.5)
    y, z = 0, 3.2
    for i, (angle, long, high) in enumerate(BLADE):
        a, turn, thick = math.radians(angle), ("x", angle, (0, y, z)) if angle else None, 1 - .13 * i
        b(bone, "sol_e", -thick / 2, y - high / 2, z - .3, thick, high, long + .7, turn)
        b(bone, edge, -thick / 2 - .06, y - high / 2 - .35, z - .3, thick + .12, .7, long + .7, turn)
        y, z = y - long * math.sin(a), z + long * math.cos(a)


def draw(fury):
    k = Shade(SCALE)
    b, m, p = k.b, k.m, k.p
    k.swap = FURY if fury else {}
    k.bone("hips", None, 0, 22, 0)
    k.bone("tail1", "hips", 0, -2.2, 0)
    k.bone("tail2", "tail1", 0, -8, 0)
    k.bone("tail3", "tail2", 0, -7, 0)
    k.pair("front", "hips", 2.7, .8, 2.7)
    k.pair("side", "hips", 4.4, .8, -.4)
    k.bone("back", "hips", 0, .8, -3)
    k.bone("spine", "hips", 0, 2.4, 0)
    k.bone("chest", "spine", 0, 5.4, 0)
    k.bone("head", "chest", 0, 10.6, .8)
    k.bone("mask", "head", 0, 5, 3.9)
    k.bone("face", "mask", 0, 0, .1)
    k.bone("peak", "head", 0, 8.8, -3.6)
    k.bone("peak2", "peak", 0, 0, -5.8)
    k.bone("halo", "chest", 0, 15.4, -7.6)
    k.pair("upper", "chest", 7.8, 7.2, 0)
    k.pair("lower", "upper", .8, -9, 0)
    k.pair("paw", "lower", 0, -9, 0)
    k.pair("blade", "paw", 0, -2.2, 0)
    k.bone("cape", "chest", 0, 9.4, -4.8)
    k.bone("cape2", "cape", 0, -13.2, 0)
    k.pair("scarf", "chest", 3.4, 9.8, -5.2)
    k.pair("scarf2", "scarf", 0, -10.4, 0)

    # hips: a sash with a crescent for a buckle, knives at both sides
    b("hips", "nox_s", -3.4, -3, -2.4, 6.8, 6, 4.8)
    b("hips", "nox_l", -4.1, .2, -3.1, 8.2, 2.6, 6.2)
    b("hips", "sol_e", -4.3, -.2, -3.3, 8.6, .7, 6.6)
    b("hips", "sol_e", -4.3, 2.6, -3.3, 8.6, .6, 6.6)
    k.disc("hips", "sol_e", 1.4, 2.3, 2.9, .9)
    k.disc("hips", "nox_s", 2.1, 1.7, 3.2, .8)
    b("hips", "star", -.6, 1.6, 3.6, 1.2, 1.2, .6, ("z", 45))
    for i in range(3):
        m("hips", "nox_l", 4.1, -.6, -2.3 + i * 1.5, .9, 1.7, .9)
        m("hips", "sol_e", 4.2, -4.2, -2.2 + i * 1.5, .7, 3.6, .7)
    # a trail of smoke, which grows thinner
    b("tail1", "nox_s", -3.1, -8.6, -2.2, 6.2, 9.8, 4.4)
    m("tail1", "nox_s", 1.8, -8, -1.6, 2, 8.4, 3.2, ("z", 22.5, (2.8, 0, 0)))
    b("tail2", "nox_s", -2.3, -7.6, -1.7, 4.6, 8.4, 3.4)
    m("tail2", "nox_s", 1.2, -6, -1.2, 1.5, 6, 2.4, ("z", 22.5, (2, 0, 0)))
    b("tail3", "nox_s", -1.4, -5.8, -1.1, 2.8, 6.4, 2.2)
    b("tail3", "nox_s", -.7, -9, -.6, 1.4, 3.6, 1.2)
    for bone, y, wide, high in (("tail1", -1.5, 14, 11), ("tail2", -1.5, 11, 10), ("tail3", -.5, 8, 9.5)):
        k.wisps(bone, y, wide, high)

    # his robe: five strips round the smoke
    p("front", "nox_c", -2.5, -11.4, -.5, 4.9, 12.2, .9)
    p("front", "nox_l", -2.3, -11.2, -.7, 4.5, 11.2, .4)
    p("front", "sol_e", -2.8, -11.6, -.65, .7, 12.2, 1.2)
    p("side", "nox_c", -.4, -10.4, -2.8, .9, 11.2, 5.8)
    p("side", "nox_l", -.65, -10.2, -2.6, .4, 10.2, 5.4)
    b("back", "nox_c", -4.4, -12.6, -.5, 8.8, 13.4, .9)
    b("back", "nox_l", -4.2, -12.4, .2, 8.4, 12.2, .4)

    def ends(side_, s):
        k.hem("front" + side_, 0, -2.7 if s > 0 else -2.6, -11, 0, 5.3, 6.8)
        k.hem("side" + side_, 0, 0, -10, -3, 6.2, 6.6, "x")
        k.hem("upper" + side_, 0, -2.6 if s > 0 else -2.7, -5.8, 2.7, 5.3, 4)
        k.hem("upper" + side_, 0, -2.6 if s > 0 else -2.7, -5.8, -2.7, 5.3, 4)
        k.hem("upper" + side_, 0, 2.7 * s, -5.8, -2.7, 5.4, 4.6, "x")
        k.hem("chest", 0, 4.2 if s > 0 else -11.8, 6.6, 4.3, 7.6, 4.2, "z", ("z", -s * 22.5))
        k.hem("chest", 0, 4.2 if s > 0 else -11.8, 6.6, -4.3, 7.6, 4.2, "z", ("z", -s * 22.5))
        k.hem("scarf2" + side_, 3, -1.4, -8.6, -.1, 2.8, 5.4)
    k.sides(ends)
    k.hem("back", 0, -4.8, -12.2, 0, 9.6, 7.6)

    # a narrow waist, bound with silk, two belts with knives across it
    b("spine", "nox_s", -3.3, -1, -2.5, 6.6, 7.6, 5)
    for i, y in enumerate((.2, 1.9, 3.6)):
        b("spine", ("nox_c", "nox_l", "nox_c")[i], -3.7 - .3 * i, y, -2.8 - .1 * i, 7.4 + .6 * i, 1.3, 5.6 + .2 * i)
    m("chest", "nox_l", -.8, -1.6, 3.2, 1.6, 12, .9, ("z", -45, (0, 1.6, 0)))
    for i in range(3):
        m("chest", "sol_e", -.35, 2.8 + i * 2.2, 3.9, .7, 1.7, .6, ("z", -45, (0, 1.6, 0)))
    b("chest", "sol_e", -1.3, .3, 3.5, 2.6, 2.6, .8, ("z", 45))
    b("chest", "star", -.75, .85, 4, 1.5, 1.5, .6, ("z", 45))

    # chest: a tunic, over it a mantle in two layers and a high collar
    b("chest", "nox_s", -4.7, -1, -3, 9.4, 5.6, 6)
    b("chest", "nox_c", -6.6, 3, -3.6, 13.2, 6.4, 7.2)
    m("chest", "nox_c", 3.2, 8.2, -4.4, 9, 1.6, 8.8, ("z", -22.5, (3.2, 9, 0)))
    m("chest", "sol_e", 11.4, 7.9, -4.6, .9, 1.9, 9.2, ("z", -22.5, (3.2, 9, 0)))
    m("chest", "nox_l", 3, 9.4, -3.8, 6.4, 1.2, 7.6, ("z", -22.5, (3.2, 9, 0)))
    b("chest", "nox_c", -4.6, 8.4, -4, 9.2, 2, 8)
    b("chest", "nox_l", -5.6, 9.2, -5.6, 11.2, 5.6, 1.4)
    m("chest", "nox_l", 4.8, 8.6, -4.8, 1.4, 5, 5.6, ("z", -22.5, (5, 9, 0)))
    m("chest", "sol_e", 4.7, 13.2, -5, 1.6, .8, 5.8, ("z", -22.5, (5, 9, 0)))
    b("chest", "sol_e", -5.8, 14.6, -5.8, 11.6, .8, 1.8)
    # the clasp
    k.disc("chest", "sol_e", 6.8, 2.4, 3.6, 1.2)
    k.disc("chest", "nox_s", 7.6, 1.8, 4, 1)
    b("chest", "star", -.7, 6.9, 4.4, 1.4, 1.4, .8, ("z", 45))

    hood(k, "head", "sol_e")
    point(k, "peak", "peak2", "sol_e")
    mask(k, "mask", "sol_e")

    crescent(k, "halo", "sol_e", 17, 5.6, -.8, 1.6)
    crescent(k, "halo", "star", 17.4, .9, -.5, 1)

    # arms: wide sleeves over thin arms, silver at the shoulders and wrists
    p("upper", "nox_s", -1.6, -9, -1.7, 3.4, 9.8, 3.4)
    p("upper", "nox_c", -2.4, -6.2, -2.6, 5, 7.6, 5.2)
    p("upper", "sol_e", -2.6, -6.5, -2.8, 5.4, .8, 5.6)
    p("upper", "sol_e", 2.5, -3.4, -1.3, .8, 2.6, 2.6, ("x", 45))
    p("upper", "star", 3, -2.75, -.65, .6, 1.3, 1.3, ("x", 45))
    p("lower", "nox_s", -1.4, -9, -1.5, 2.8, 9.8, 3)
    p("lower", "nox_l", -1.7, -3.6, -1.8, 3.4, 3.2, 3.6)
    p("lower", "nox_c", -2, -8.4, -2.1, 4, 4.2, 4.2)
    p("lower", "sol_e", -2.2, -8.8, -2.3, 4.4, .8, 4.6)
    p("lower", "sol_e", -2.2, -4.6, -2.3, 4.4, .7, 4.6)
    p("lower", "sol_e", 1.8, -8, -1, .7, 3.4, 2)
    p("lower", "star", 2.2, -6.9, -.5, .6, 1.1, 1.1, ("x", 45))
    p("paw", "nox_s", -1.7, -3.3, -2, 3.5, 3.9, 4)
    p("paw", "sol_e", -1.95, -1, -2.2, 4, .8, 4.4)
    for i in range(3):
        p("paw", "nox_s", -1.9, -4.2, -2 + i * 1.35, 3.8, 2, 1.2)
        p("paw", "sol_e", 1.2, -3.9, -1.95 + i * 1.35, 1, 1.6, 1.05)
    for side_ in ("_r", "_l"):
        dagger(k, "blade" + side_, "star")

    # his cape, with the sign of the moon on it, and two scarves
    b("cape", "nox_c", -6.2, -13.4, -.8, 12.4, 13.8, .8)
    b("cape", "nox_l", -5.9, -13.2, -.1, 11.8, 13.2, .3)
    b("cape", "nox_c", -6.8, -.8, -1.4, 13.6, 2.4, 2)
    m("cape", "sol_e", 5.7, -13.4, -1, .8, 13.4, 1.4)
    b("cape2", "nox_c", -6.8, -8, -.8, 13.6, 8.4, .8)
    b("cape2", "nox_l", -6.5, -7.8, -.1, 13, 8, .3)
    m("cape2", "sol_e", 6.3, -8, -1, .8, 8.2, 1.4)
    k.sheet("cape2", "nox_mask", (-4.6, -8.8, -.95), (4.6, .4, -.95), {"north": (16, 8, 8, 16)})
    k.hem("cape2", 0, -7.4, -7.6, -.5, 14.8, 7.4)
    k.hem("cape2", 1, -7, -7.6, -.2, 14, 9.4)
    p("scarf", "nox_l", -1.1, -10.6, -.4, 2.2, 11.2, .7)
    p("scarf2", "nox_l", -1, -8.8, -.35, 2, 9.2, .6)
    return k


# ---------------------------------------------------------------- what he plays with


def faces():
    """The other two faces of the night: a hood with a mask, and what is under it, of one piece each."""
    k = Shade(1)
    k.swap = FURY
    for name, trim in (("laugh", "sol_g"), ("weep", "sol_e")):
        k.bone(name, None, 0, 0, 0)
        k.off = (0, -4.6, -3.3)
        hood(k, name, trim)
        k.b(name, "nox_c", -2.8, 6.4, -9.4, 5.6, 4.4, 5, ("x", 22.5, (0, 8.6, -5)))
        k.b(name, "nox_c", -1.6, 7.6, -12.6, 3.2, 3, 5)
        k.b(name, trim, -1.9, 7.3, -9.4, 3.8, 3.6, .8)
        k.off = (0, 0, 0)
        mask(k, name, trim)
    k.bone("wisp", None, 0, 0, 0)
    b, m = k.b, k.m
    b("wisp", "nox_c", -5.4, -2.6, -3.4, 10.8, 3.6, 6.8)
    m("wisp", "nox_c", 3, -2.4, -3.2, 6, 1.6, 6.4, ("z", -45, (3, 0, 0)))
    b("wisp", "nox_l", -4, .4, -2.8, 8, 1.6, 5.6)
    b("wisp", "nox_s", -3.6, -8.4, -2.2, 7.2, 6.4, 4.4)
    b("wisp", "nox_s", -2.3, -13.2, -1.5, 4.6, 5.2, 3)
    for x, z, w, long in ((-5, 2.2, 3.4, 8), (1.8, 2.4, 3.2, 10), (-1.6, -3.2, 3.4, 11), (-5.2, -2.8, 3.4, 8.6), (2, -2.8, 3.4, 9.4)):
        b("wisp", "nox_c", x, -1.6 - long, z, w, long, .8)
        k.hem("wisp", 0, x - .2, -1.2 - long, z + .4, w + .4, 5)
    k.wisps("wisp", -7, 12, 9)

    # what one sees of him in the dark
    k.bone("eyes", None, 0, 0, 0)
    for mat, x, y, w, h, z in (("glow_v", 1.4, -1.1, 6.6, 2.2, -.4), ("star", 1.9, -.6, 5.4, 1.3, -.1)):
        m("eyes", mat, x, y, z, w, h, .8, ("z", 22.5, (1.6, 0, 0)))
    k.write(KEY, table=False)


def blades():
    """His throwing knife, which flies along z, and the crescent that glides over the floor, its back ahead (+z)."""
    k = Shade(1)
    b, m = k.b, k.m
    k.bone("knife", None, 0, 0, 0)
    c = "knife"
    for z, long, high in ((-2, 6.6, 3.6), (4.4, 4.2, 2.7), (8.4, 3.4, 1.7), (11.6, 2.4, .8)):
        b(c, "sol_e", -.55, -high / 2, z, 1.1, high, long)
        for y in (-high / 2 - .3, high / 2 - .3):
            b(c, "glow_v", -.65, y, z, 1.3, .6, long)
    b(c, "sol_e", -1, -2.6, -3, 2, 5.2, 1.2)
    b(c, "nox_l", -.8, -.8, -8.4, 1.6, 1.6, 5.6)
    b(c, "sol_e", -1.1, -1.1, -9.6, 2.2, 2.2, 1.4)
    for a in (-22.5, 22.5):
        b(c, "nox_l", -.25, -.9, -15, .5, 1.8, 6, ("x", a, (0, 0, -9)))

    k.bone("sickle", None, 0, 0, 0)
    c, r = "sickle", 23.6
    for i in range(-4, 5):
        way = math.radians(i * 13.2)
        x, z, turn = r * math.sin(way), r * math.cos(way) - r, max(-45, min(45, 22.5 * round(i * 13.2 / 22.5)))
        deep, high = 6.4 * math.cos(i / 4.7 * math.pi / 2), 3.4 * math.cos(i / 5.4 * math.pi / 2)
        at = ("y", turn, (x, 0, z)) if turn else None
        b(c, "star", x - 3.1, -high / 2, z - deep, 6.2, high, deep, at)
        b(c, "glow_v", x - 3.2, -high / 2 - .5, z - deep + .5, 6.4, 1, deep, at)
        b(c, "sol_e", x - 3, -high / 2 - .2, z - deep - .2, 6, high + .4, deep * .5, at)
    k.write(KEY, table=False)


# A pillar of the ruins: how many blocks tall it is, how wide half of it is, and which stone it is made of.
TALL = 7
STONE = {"shaft": "quartz_pillar", "ring": "chiseled_quartz_block", "foot": "purpur_block", "end": "quartz_block_top", "hot": "magma"}


def stone(name, elements):
    used = {face["texture"][1:] for e in elements for face in e["faces"].values()}
    picture(name, {m: "minecraft:block/" + STONE[m] for m in sorted(used)}, elements)


def pillars():
    """A round pillar of real stone, four units to a block, and the same one when the ray has gone through it."""
    rng = random.Random(1804)
    for name, hot in (("eclipse_pillar", False), ("eclipse_pillar_hot", True)):
        elements = []
        for level in range(TALL):
            ring, foot = level in (1, TALL - 2), level in (0, TALL - 1)
            r = 4 * (1.8 if foot else 1.62 if ring else 1.45)
            s, y = r * .4142, FOOT + 4 * level
            for turned in (False, True):
                for wide in (False, True):
                    x, z = (r, s) if wide else (s, r)
                    seen = {}
                    for side in ("east", "west") if wide else ("north", "south"):
                        mat = "foot" if foot else "ring" if ring else "shaft"
                        seen[side] = {"uv": [0, 0, 16, 16], "texture": "#" + ("hot" if hot and rng.random() < .42 else mat)}
                    for side in ("up", "down"):
                        if foot or ring:
                            seen[side] = {"uv": [0, 0, 16, 16], "texture": "#foot" if foot else "#end"}
                    e = {"from": [round(8 - x, 3), y + 8, round(8 - z, 3)], "to": [round(8 + x, 3), y + 12, round(8 + z, 3)], "faces": seen}
                    if turned:
                        e["rotation"] = {"origin": [8, y + 8, 8], "axis": "y", "angle": 45}
                    elements.append(e)
        stone(name, elements)

    # what is left of one when it has burst: a piece of its shaft
    elements = []
    for x, y, z, w, h, d, mat, turn in (
            (-5, -5, -4, 10, 7, 8, "shaft", None), (-4, 2, -5, 6, 3, 9, "shaft", None), (1, 1, -3, 5, 2, 5, "hot", None),
            (-6, -4, -6, 9, 5, 10, "ring", ("y", 45)), (-2, -7, -3, 6, 3, 6, "hot", ("y", 22.5))):
        seen = {side: {"uv": [0, 0, min(16, 2 * w), min(16, 2 * h)], "texture": "#" + mat} for side in ("north", "south", "east", "west")}
        seen.update({side: {"uv": [0, 0, 16, 16], "texture": "#end"} for side in ("up", "down")})
        e = {"from": [8 + x, 8 + y, 8 + z], "to": [8 + x + w, 8 + y + h, 8 + z + d], "faces": seen}
        if turn:
            e["rotation"] = {"origin": [8, 8, 8], "axis": turn[0], "angle": turn[1]}
        elements.append(e)
    stone("eclipse_drum", elements)


def sheets():
    """What is as flat as a shadow or hangs in the sky."""
    skin = {"t": "mchosting:item/legendy/r_nox_shade"}

    def flat(name, left, sides=("up",), *more):
        e = plane("t", -8, 0, -16, 16, 0, 32)
        faces = {side: {"uv": [left, 16 * (side != "up"), left + 8, 16 * (side == "up")], "texture": "#t"} for side in sides}
        picture(KEY + "_" + name, skin, [{**e, "faces": faces}, *more])
    flat("shade", 0)
    # This one gets up from the floor, so it is seen from everywhere. From the side it has no staff.
    side = plane("t", 0, -5.25, -16, 0, 10.5, 32)
    side["faces"] = {"east": {"uv": [9.25, 0, 14.5, 16], "texture": "#t", "rotation": 90},
                     "west": {"uv": [14.5, 0, 9.25, 16], "texture": "#t", "rotation": 270}}
    flat("wanderer", 8, ("up", "down"), side)
    tex = {"t": "mchosting:item/legendy/r_nox_eye"}
    for name, cell in (("face", (0, 0)), ("fury_face", (0, 0)), ("laugh_face", (8, 0)), ("weep_face", (0, 8))):
        shining(name, "r_nox_mask", cell + (8,), WIDE)
    # the moon has covered the sun
    shining("fury_halo", "fx/kres_zacmienie", (0, 0, 16), 48)
    picture("eclipse_lids", tex, standing("t", -8, 24, -.5, 16.5, (0, 0, 16, 8.5), (16, 0, 0, 8.5)), UPRIGHT)
    picture("eclipse_iris", tex, standing("t", 0, 16, 0, 16, (.05, 8.4, 7.2, 15.6), (7.2, 8.4, .05, 15.6)), UPRIGHT)


def build():
    borrow(COURT, "sol_g", "sol_e")
    skins(SKINS, 1800)
    for name in ("nox_hem", "nox_mask", "nox_shade", "nox_eye"):
        legendy_rigs.MATERIALS.setdefault(name, (None, 0, False))
    hems()
    masks()
    shades()
    eye()
    draw(True).write(KEY + "_fury")
    os.remove(os.path.join(legendy_rigs.TABLES, KEY + "_fury.txt"))
    draw(False).write(KEY)
    faces()
    blades()
    pillars()
    sheets()


if __name__ == "__main__":
    build()
