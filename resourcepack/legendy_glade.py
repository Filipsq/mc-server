"""The Mother of Spores as big as she should be: a toadstool of twelve blocks that has taken root in the middle of its
glade (see Lair.GLADE). How giants are drawn is in legendy_giants.py.

She wears her cap like a hat, the torn veil of her youth like a skirt, and threads of mold like long white hair. The cap
is a middle and eight petals, so it folds like an umbrella and opens like a flower. Her arms are vines that end in
toadstools; the plugin lays their links along a curve (MatronMotion). As the Bloom of Plague she turns violet, her eyes
stay open, and all that was white on her shines.

    python3 legendy_glade.py        draws only her and what grows in her glade
"""

import json
import math
import os
import random

from PIL import Image, ImageDraw

import legendy_rigs
from legendy_camp import _walk
from legendy_crater import _spread, _wrap
from legendy_giants import FOOT, SIZE, Giant, blocks, noise, picture, skins
from legendy_rigs import PACK, _mix, _rgb

KEY = "matron"
SCALE = 4.0

# What the plague does to her.
FURY = {"gla_c": "gla_f", "gla_cd": "gla_fd", "gla_w": "gla_fw", "gla_s": "gla_fs", "gla_sd": "gla_fsd", "gla_p": "gla_fp",
        "gla_r": "gla_fr", "gla_g": "gla_fg", "sun": "spore", "gill": "gla_fd", "moss": "moss_d"}


# ---------------------------------------------------------------- skins


def _cap(base, dark, light, speck, glow=None):
    """The wet skin of a toadstool: fine streaks that run to the edge, clouds, and crumbs of the veil; glow: veins."""
    def paint(rng):
        cloud, fine, out = noise(rng, SIZE, 16), noise(rng, SIZE, 8), {}
        streaks = [rng.random() for _ in range(SIZE)]
        for y in range(SIZE):
            for x in range(SIZE):
                u = x + 2.2 * math.sin(y * math.pi / 16) + 3 * (fine(x, y) - .5)
                s = streaks[int(u) % SIZE]
                n = .7 * cloud(x, y) + .3 * fine(x, y)
                c = _mix(_rgb(base), _rgb(dark), max(0, min(.85, (n - .42) * 2)) + .16 * s)
                c = _mix(c, _rgb(light), max(0, min(.8, (.40 - n) * 2.6)) + .22 * (s > .86))
                out[x, y] = c
        for a, b, t in _spread(rng, 26):
            r = .8 + 1.1 * t * t
            for x in range(math.floor(a - r - 1), math.ceil(a + r + 2)):
                for y in range(math.floor(b - r - 1), math.ceil(b + r + 2)):
                    d, at = math.hypot(x - a, y - b), (x % SIZE, y % SIZE)
                    if d <= r:
                        out[at] = _mix(_rgb(speck), _rgb(base), .15 + .35 * d / r)
                    elif d <= r + 1 and y > b:
                        out[at] = _mix(out[at], _rgb(dark), .7)
        if glow:
            for _ in range(9):
                for x, y in _walk(rng, rng.randrange(16, 40), .45):
                    out[x, y] = _rgb(glow)
                    for near in ((x + 1) % SIZE, y), ((x - 1) % SIZE, y), (x, (y + 1) % SIZE), (x, (y - 1) % SIZE):
                        if out[near] != _rgb(glow):
                            out[near] = _mix(out[near], _rgb(glow), .30)
        return out
    return paint


def _crust(base, dark, light, glow=None):
    """What is left of the veil on the cap: a dry crust that has cracked; glow: blisters that shine."""
    def paint(rng):
        cloud, out = noise(rng, SIZE, 8), {}
        points = _spread(rng, 52)
        for y in range(SIZE):
            for x in range(SIZE):
                (d, t, a, b), (e, *_) = sorted((math.hypot(_wrap(x - a), _wrap(y - b)), t, a, b) for a, b, t in points)[:2]
                c = _mix(_rgb(light), _rgb(base), .25 + .75 * cloud(x, y))
                if e - d < 1.2:
                    c = _mix(c, _rgb(dark), .85 - .3 * cloud(x, y))
                elif e - d < 2.4 and y > b:
                    c = _mix(c, _rgb(dark), .35)
                elif d < 1.6 and y < b:
                    c = _mix(c, _rgb(light), .8)
                if glow and t > .3 and d < 2.2:
                    c = _mix(_rgb(glow), (255, 255, 255), max(0, .75 - .4 * d))
                out[x, y] = c
        return out
    return paint


def _stalk(base, dark, light, vein=None, scales=18):
    """A stalk: long fibres, and scales that stand off it where it has grown too fast."""
    def paint(rng):
        cloud, fine, out = noise(rng, SIZE, 16), noise(rng, SIZE, 4), {}
        fibres = [rng.random() for _ in range(SIZE)]
        for y in range(SIZE):
            for x in range(SIZE):
                f = fibres[int(x + 1.6 * math.sin((y + 9 * cloud(x, y)) * math.pi / 32)) % SIZE]
                k = 1 if scales else .45
                c = _mix(_rgb(base), _rgb(dark), k * (.42 * cloud(x, y) + .34 * (f < .22) + .08 * fine(x, y)))
                out[x, y] = _mix(c, _rgb(light), .55 * (f > .72) * (1 - cloud(x, y)))
        for a, b, t in _spread(rng, scales):
            wide, long = 2.2 + 2 * t, 2.6 + 3 * t
            for x in range(math.floor(a - wide), math.ceil(a + wide) + 1):
                for y in range(math.floor(b), math.ceil(b + long) + 2):
                    v, at = (y - b) / long, (x % SIZE, y % SIZE)
                    half = wide * math.sqrt(max(0, 1 - v * v)) if v <= 1 else 0
                    if abs(x - a) <= half:
                        out[at] = _mix(_rgb(light), _rgb(base), min(1, .2 + v))
                    elif abs(x - a) <= half + 1 and v > .2:
                        out[at] = _mix(out[at], _rgb(dark), .8)
        if vein:
            for _ in range(7):
                for x, y in _walk(rng, rng.randrange(14, 34), .5):
                    out[x, y] = _rgb(vein)
                    out[(x + 1) % SIZE, y] = _mix(out[(x + 1) % SIZE, y], _rgb(vein), .35)
        return out
    return paint


def _root(base, dark, light, vein=None):
    """Roots that wind round each other like a rope, with threads on them; vein: what flows between them."""
    def paint(rng):
        cloud, fine, out = noise(rng, SIZE, 16), noise(rng, SIZE, 4), {}
        for y in range(SIZE):
            for x in range(SIZE):
                v = (x * .8 + y * .5 + 7 * cloud(x, y)) % 12.8 / 12.8
                ridge = math.sin(v * math.pi)
                c = _mix(_rgb(dark), _rgb(base), min(1, .15 + 1.1 * ridge))
                c = _mix(c, _rgb(light), max(0, ridge - .72) * 1.6 + .18 * (fine(x, y) > .66))
                c = _mix(c, _rgb(dark), .30 * (fine(x, y) < .34))
                if v < .06 or v > .95:
                    c = _rgb(vein) if vein and cloud(x, y) > .34 else _mix(c, (0, 0, 0), .35)
                elif vein and (v < .14 or v > .87):
                    c = _mix(c, _rgb(vein), .35)
                out[x, y] = c
        return out
    return paint


def _gills(base, dark, light):
    """Gills, bright at the edge."""
    def paint(rng):
        cloud, out = noise(rng, SIZE, 16), {}
        for y in range(SIZE):
            for x in range(SIZE):
                v = (x + 1.2 * math.sin(y * math.pi / 32)) % 6.4 / 6.4
                c = _mix(_rgb(base), _rgb(dark), max(0, 1 - 2.6 * min(v, 1 - v)) * .85 + .2 * cloud(x, y))
                out[x, y] = _mix(c, _rgb(light), .8 * (abs(v - .5) < .14))
        return out
    return paint


# name -> (painter, shading from top to bottom, whether it glows)
SKINS = {
    "gla_c": (_cap("e02832", "8e1022", "ff6f55", "fff1dc"), .30),
    "gla_cd": (_cap("a4162a", "5c0a1c", "d23a3c", "f0c8b4"), .30),
    "gla_w": (_crust("f4ead2", "a98e76", "fffdf2"), .24),
    "gla_s": (_stalk("f6ecd8", "b79f88", "fffcf0"), .26),
    "gla_sd": (_stalk("cdb79c", "86705c", "eadcc2"), .28),
    "gla_p": (_stalk("fbeeda", "c9a994", "fffaf0", scales=0), .20),
    "gla_r": (_root("8a6450", "4a3034", "c79c7c"), .26),
    "gla_g": (_gills("ffd9c6", "cf9088", "fff0e2"), .10),
    # The Bloom of Plague.
    "gla_f": (_cap("8a34c8", "46127c", "c47af0", "d8ff8a", "b4ff3c"), .20, True),
    "gla_fd": (_cap("5e1f94", "2e0a56", "8c44c4", "b0e860"), .24, True),
    "gla_fw": (_crust("d2ec8c", "5f8a2a", "f4ffc8", "c8ff3e"), .12, True),
    "gla_fs": (_stalk("cfc2e4", "7c68a4", "f0e8ff", "a8f03a"), .22, True),
    "gla_fsd": (_stalk("9484b8", "574a7c", "bcaede"), .26, True),
    "gla_fp": (_stalk("d8cdea", "8c79b0", "f4eeff", "a8f03a", scales=0), .18, True),
    "gla_fr": (_root("5c3e74", "281638", "8e6ca8", "a8f03a"), .22, True),
    "gla_fg": (_gills("c8ff62", "6fae22", "f6ffd0"), .06, True),
}


def pictures():
    """What is as thin as a leaf: the veil she wears, and the threads of mold she has for hair."""
    where, k = os.path.join(PACK, "textures", "item", "legendy"), 4

    # a flap of the veil: a rag with holes that grows wider towards its torn hem
    rng, tile = random.Random(1521), Image.new("RGBA", (SIZE, SIZE))
    cloud, fine = noise(rng, SIZE, 16), noise(rng, SIZE, 8)
    base, dark, light = _rgb("f2e6d2"), _rgb("a88f7e"), _rgb("fffdf4")
    hem = [47 + 9 * noise(rng, SIZE, 8)(x, 3) + 6 * abs(math.sin(x * .42)) for x in range(SIZE)]
    for y in range(SIZE):
        half = 17 + 14.5 * y / 60
        for x in range(SIZE):
            u = abs(x - 31.5)
            if u > half + 1.4 * math.sin(y * .7) or y > hem[x]:
                continue
            fold = .5 + .5 * math.sin((x - 31.5) * (1.15 - .006 * y) * 2 * math.pi / 13)
            hole = fine(x, y) + .35 * cloud(x, y)
            if y > 20 and hole > 1.02 - .004 * y:
                continue
            c = _mix(_mix(light, base, fold), dark, max(0, fold - .5) * .9 + .15 * cloud(x, y))
            if y > 18 and hole > .92 - .004 * y or y > hem[x] - 2:
                c = _mix(c, light, .75)
            if y < 4:
                c = _mix(c, light, .5)
            tile.putpixel((x, y), tuple(int(v) for v in c) + (255,))
    tile.save(os.path.join(where, "r_glade_veil.png"))

    # threads that hang down, with drops on them
    rng, big = random.Random(1522), Image.new("RGBA", (SIZE * k, SIZE * k))
    draw = ImageDraw.Draw(big)
    for i in range(23):
        x, long, turn = 1.8 + i * 2.72 + rng.uniform(-.7, .7), rng.uniform(34, 63), rng.uniform(0, 6)
        tone = _mix(_rgb("fffaf0"), _rgb("bfae9e"), rng.random() * .8)
        points = [((x + .9 * (y / 30) * math.sin(y * .13 + turn)) * k, y * k) for y in range(0, int(long) + 1)]
        draw.line(points, fill=tuple(int(v) for v in tone) + (255,), width=rng.choice((5, 6, 7)))
        for _ in range(rng.randrange(1, 4)):
            u, v = points[rng.randrange(10, len(points))]
            r = rng.uniform(1, 1.7) * k
            draw.ellipse((u - r, v - r, u + r, v + r), fill=(255, 255, 255, 255))
    small, tile = big.resize((SIZE, SIZE), Image.LANCZOS), Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        for x in range(SIZE):
            *c, a = small.getpixel((x, y))
            if a > 90:
                tile.putpixel((x, y), tuple(c) + (255,))
    tile.save(os.path.join(where, "r_glade_hair.png"))


# ---------------------------------------------------------------- the mother


class Fungus(Giant):
    """A giant with sheets that may be turned, and with round parts."""

    def sheet(self, bone, texture, lo, hi, faces, turn=None):
        """A picture on a sheet without thickness; faces: side -> what it shows of the picture."""
        e = {"from": [round(v + 8, 3) for v in lo], "to": [round(v + 8, 3) for v in hi],
             "faces": {side: {"uv": list(uv), "texture": "#" + self.swap.get(texture, texture)} for side, uv in faces.items()}}
        assert min(e["from"]) >= -16 and max(e["to"]) <= 32, (bone, e)
        if turn:
            axis, angle, at = turn
            e["rotation"] = {"origin": [round(v + 8, 3) for v in at], "axis": axis, "angle": angle}
        self.painted.append((bone, e))

    def octa(self, bone, mat, r, y, high, x=0.0, z=0.0):
        """An eight-sided pillar."""
        s = r * .4142
        for turn in (None, ("y", 45, (x, y, z))):
            self.b(bone, mat, x - r, y, z - s, 2 * r, high, 2 * s, turn)
            self.b(bone, mat, x - s, y, z - r, 2 * s, high, 2 * r, turn)


# The petals of the cap: how far from the middle of the cap their joints are and how high over the joint of the cap.
PETALS, RIM, LIFT = 8, 9.0, 3.2
# One petal from the inside out: (length, slope, width at the end), then its rim that hangs down.
ARC = ((4.4, 0, 9.8), (4.2, 0, 13.2), (3.2, 22.5, 15.7), (3.2, 22.5, 18.1), (4, 45, 20.4))


def petal(k, i, fury):
    """One petal of the cap, from its joint outwards (+z)."""
    bone, rng = "petal%d" % (i + 1), random.Random(90 + i)
    # Neighbours lie over each other, so they must not be at the same height.
    y, z = (.34 if i % 2 else 0), -1.6
    spots = []
    for n, (long, slope, wide) in enumerate(ARC):
        a, turn = math.radians(slope), ("x", slope, (0, y, z)) if slope else None
        k.b(bone, "gla_c", -wide / 2, y - .3, z - .3, wide, 1.6, long + .5, turn)
        k.sheet(bone, "gla_g", (-wide / 2 + .2, y - .5, z - .2), (wide / 2 - .2, y - .5, z + long + .2),
                {"down": (0, (3 * n) % 13, 16, (3 * n) % 13 + 3)}, turn)
        # The blades of the gills: seen from below they catch the light that the cap keeps off.
        many = 3 + n // 2 * 2
        for j in range(many):
            x = (j - (many - 1) / 2) * wide / many
            deep = 1.5 + .7 * (j % 2 == 0)
            k.sheet(bone, "gla_g", (x, y - .5 - deep, z), (x, y - .5, z + long + (0 if n < 4 else -.4)),
                    {"east": (.7, 0, .9, 4), "west": (.7, 0, .9, 4)}, turn)
        spots.append((y, z, turn, long, wide))
        y, z = y - math.sin(a) * long, z + math.cos(a) * long
    # the rim: rolled in, and torn here and there
    wide = ARC[-1][2]
    k.b(bone, "gla_c", -wide / 2, y - 3.6, z - .7, wide, 4.4, 1.5)
    k.b(bone, "gla_cd", -wide / 2 + .3, y - 4.3, z - 1.2, wide - .6, 1.1, 1.7)
    for j in range(4):
        x, w = (j - 1.5) * wide / 4 + rng.uniform(-1.2, 1.2), rng.uniform(1.2, 2.6)
        k.b(bone, "gla_w", x - w / 2, y - 4.5 - rng.uniform(.2, 1.6), z - .9, w, 1.9, .8)
    # what is left of the veil: crusts all over it
    for n, across, along, w, high in ((0, -.22, .6, 2.6, 1.3), (1, .26, .5, 3.6, 1.8), (2, -.30, .6, 3.4, 1.7), (3, .10, .6, 4, 2),
                                      (4, -.18, .5, 3, 1.5), (4, .34, .6, 3.6, 1.7)):
        top, start, turn, long, wide = spots[n]
        if i % 2:
            across = -across
        w *= rng.uniform(.8, 1.15)
        x, u = across * wide, start + along * long
        k.b(bone, "gla_w", x - w / 2, top + 1.1, u - w / 2, w, high * .6, w, turn)
        k.b(bone, "gla_w", x - w * .32, top + 1.1 + high * .5, u - w * .32, w * .64, high * .55, w * .64, turn)
    for across, up, w in ((-.34 if i % 2 else .30, -1.6, 2.4), (.12 if i % 2 else -.16, -2.4, 3)):
        x = across * ARC[-1][2]
        k.b(bone, "gla_w", x - w / 2, y + up, z + .6, w, w * .8, .9)
        k.b(bone, "gla_w", x - w * .3, y + up + w * .16, z + 1.3, w * .6, w * .48, .7)


def small(k, bone, x, y, z, size, turn=0):
    """A little toadstool that grows on something else."""
    at = ("y", turn, (x, y, z)) if turn else None
    k.b(bone, "gla_s", x - .5 * size, y - .6, z - .5 * size, size, 2.2 * size + .6, size, at)
    k.b(bone, "gla_c", x - 1.5 * size, y + 1.6 * size, z - 1.5 * size, 3 * size, .9 * size, 3 * size, at)
    k.b(bone, "gla_c", x - 1.1 * size, y + 2.4 * size, z - 1.1 * size, 2.2 * size, .6 * size, 2.2 * size, at)
    k.b(bone, "gla_w", x - .3 * size, y + 2.9 * size, z + .1 * size, .7 * size, .35 * size, .7 * size, at)
    k.b(bone, "gla_w", x + .7 * size, y + 2.3 * size, z - .9 * size, .6 * size, .35 * size, .6 * size, at)


def roots(k, bone, seed):
    """Four roots that leave her foot crosswise and go into the ground; the same bone is there twice, turned."""
    rng = random.Random(seed)
    for axis, s in (("x", 1), ("x", -1), ("z", 1), ("z", -1)):
        y, out, thick = 7.4, 5.4, 4.4
        for angle, long in ((45, 6.2), (22.5, 5.4), (0, 4.4), (22.5, 3.4)):
            a, aside = math.radians(angle), rng.uniform(-.5, .5)
            along, high = out + math.cos(a) * long / 2, y - math.sin(a) * long / 2
            if axis == "z":
                k.b(bone, "gla_r", aside - thick / 2, high - thick / 2, s * along - long / 2 - .7, thick, thick, long + 1.4,
                    ("x", s * angle) if angle else None)
            else:
                k.b(bone, "gla_r", s * along - long / 2 - .7, high - thick / 2, aside - thick / 2, long + 1.4, thick, thick,
                    ("z", -s * angle) if angle else None)
            y, out, thick = y - math.sin(a) * long, out + math.cos(a) * long, thick * .80


def face(k):
    """Sleepy, motherly, and quite wrong."""
    b, m, p = k.b, k.m, k.p
    b("trunk", "gla_p", -5.8, 1.6, 5.4, 11.6, 12.4, 2.8)
    b("trunk", "gla_p", -4.4, .4, 5.2, 8.8, 14.6, 2.6)
    # cheeks that are round and red
    m("trunk", "gla_p", 2.9, 2.6, 7, 4.4, 4.2, 2)
    m("trunk", "gill", 3.7, 3.6, 8.4, 2.8, 2.2, .9)
    b("trunk", "gla_p", -1.2, 5.6, 7.6, 2.4, 4.4, 1.4)
    b("trunk", "gla_p", -1.6, 5.2, 8, 3.2, 2, 1.9)
    # eyes
    m("trunk", "black", 1.2, 7.2, 7.8, 5, 4, .5)
    m("trunk", "sun", 1.7, 7.5, 7.9, 4, 3.4, .6)
    m("trunk", "black", 3.1, 7.4, 8.2, 1.2, 3.6, .45)
    m("trunk", "gla_sd", 1.3, 6.3, 7.8, 4.8, 1.1, 1.2)
    # her mouth: dark, with something that shines deep in it, and lips as red as her cap
    b("trunk", "black", -3.4, -1.8, 7.2, 6.8, 5, .9)
    b("trunk", "sun", -1.6, -.8, 7.8, 3.2, 1.6, .5)
    m("trunk", "gla_c", 0, 2.7, 7.6, 2.6, 1.2, 1.9)
    m("trunk", "gla_c", .4, 3.6, 7.6, 1.5, .7, 1.7)
    m("trunk", "gla_c", 2.2, 3, 7.5, 2, 1, 1.6, ("z", 22.5))
    m("trunk", "gla_c", 3.7, 3.6, 7.4, 1.5, .8, 1.4, ("z", 45))
    for i in range(3):
        m("trunk", "gla_w", .3 + 1 * i, 1.9 - .1 * i, 7.9, .7, 1.1, .6)
    b("jaw", "gla_p", -4.3, -5.6, -2.4, 8.6, 4.4, 2.8)
    b("jaw", "gla_p", -2.6, -6.4, -2, 5.2, 2, 2)
    b("jaw", "gla_c", -2.7, -1.5, -.4, 5.4, 1.1, 1.7)
    b("jaw", "gla_c", -1.7, -2, -.3, 3.4, 1, 1.5)
    m("jaw", "gla_c", 2.3, -1.2, -.4, 1.4, 1, 1.4, ("z", 22.5))
    for i in range(2):
        m("jaw", "gla_w", .6 + 1.2 * i, -.6, 0, .7, .9, .5)
    # heavy lids with long lashes, and brows of moss
    p("lid", "gla_sd", -2.9, -3.7, -1.4, 5.8, 4.1, 1.9)
    p("lid", "gla_cd", -2.9, -3.3, -1.1, 5.8, 1.3, 1.9)
    p("lid", "black", -3, -4.3, -1.2, 6, .8, 2)
    for x, long, out in ((-2.8, 1, 0), (-1.3, 1.3, 0), (.3, 1.6, 0), (1.9, 1.5, 0), (2.5, .6, .3)):
        p("lid", "black", x + out, -4.2 - long + out, .4, .6, long + .2, .5)
    p("brow", "gla_p", -3, -.9, -1, 6, 1.7, 2.2)
    p("brow", "moss", -3.2, .4, -.8, 6.4, 1.2, 2.4)
    for i, x in enumerate((-2.8, -1, .8, 2.2)):
        p("brow", "moss", x, 1.2, -.4 + .3 * (i % 2), 1, 1 + .5 * (i % 3), 1)


def dome(k, bone):
    """Half of the slopes of her cap; the same is there twice, one of them turned."""
    for at, slope, long, wide in ((12, 0, 1.4, 9.8), (10.8, 45, 2.9, 8.8), (8.8, 45, 2.9, 7.2), (6.7, 22.5, 2.6, 5.4), (4.3, 22.5, 2.6, 3.6)):
        a = math.radians(slope)
        # How high the slope is where this piece of it begins.
        y = {12: 4.4, 10.8: 4.9, 8.8: 6.9, 6.7: 8.9, 4.3: 9.9}[at]
        for s in (1, -1):
            k.b(bone, "gla_c", -wide / 2, y - 1.6, s * at - (long + .4 if s > 0 else 0), wide, 1.6, long + .4,
                ("x", s * slope, (0, y, s * at)) if slope else None)
            k.b(bone, "gla_c", s * at - (long + .4 if s > 0 else 0), y - 1.6, -wide / 2, long + .4, 1.6, wide,
                ("z", -s * slope, (s * at, y, 0)) if slope else None)


def draw(fury):
    k = Fungus(SCALE)
    b, m, p = k.b, k.m, k.p
    k.swap = FURY if fury else {}
    k.bone("foot", None, 0, 0, 0)
    k.bone("foot2", "foot", 0, 0, 0)
    k.bone("stem", "foot", 0, 6, 0)
    k.bone("skirt", "stem", 0, 12.6, 0)
    k.bone("skirt2", "stem", 0, 12.6, 0)
    k.bone("trunk", "stem", 0, 12, 0)
    k.bone("jaw", "trunk", 0, 3.2, 8)
    k.pair("lid", "trunk", 3.7, 11.2, 8.6)
    k.pair("brow", "trunk", 3.8, 12.2, 8.2)
    k.bone("cap", "trunk", 0, 16.6, 0)
    k.bone("cap2", "cap", 0, 0, 0)
    for i in range(PETALS):
        way = i * math.pi / 4
        k.bone("petal%d" % (i + 1), "cap", RIM * math.sin(way), LIFT, RIM * math.cos(way))
    k.pair("hair", "cap", 6.6, 1.6, -1.6)
    k.bone("tress", "cap", 0, 1.6, -6.8)

    # her foot, and what holds it in the ground
    k.octa("foot", "gla_r", 9.6, -1.4, 3)
    k.octa("foot", "gla_s", 8.4, .8, 3.6)
    k.octa("foot", "gla_s", 7.6, 4, 3.4)
    roots(k, "foot", 71)
    roots(k, "foot2", 72)
    for x, z, size, turn in ((9.4, 5.4, 1.5, 22.5), (10.8, 3.4, 1, 0), (-8.8, 6.6, 1.3, 45), (-6.4, -9.2, 1.6, 0), (7.4, -8.4, 1.2, 22.5)):
        small(k, "foot", x, .6, z, size, turn)
    for x, z, w in ((5, 8.4, 4.4), (-9.6, 2.6, 4), (-4, -8.8, 4.6), (9, -4.4, 3.8)):
        b("foot", "moss", x - w / 2, .4, z - w / 2, w, 1.3, w)

    # her stalk
    k.octa("stem", "gla_s", 7, -1, 5.6)
    k.octa("stem", "gla_s", 6.3, 4, 9.6)
    k.octa("stem", "gla_w", 7.2, 11.4, 1.6)
    for way, y, wide in ((90, 1.2, 3.4), (180, 2.2, 4.4), (270, .6, 3.6)):
        # brackets that grow out of it
        s, c = round(math.sin(math.radians(way))), round(math.cos(math.radians(way)))
        for n, (w, up) in enumerate(((wide, 0), (wide * .7, 1.8))):
            x, z = s * 7.4 + c * (1 - 2 * n), c * 7.4 - s * (1 - 2 * n)
            b("stem", "gla_cd", x - w / 2, y + up, z - w / 2, w, 1, w)
            b("stem", "gla_g", x - w * .42, y + up - .5, z - w * .42, w * .84, .5, w * .84)

    # the veil of her youth
    for bone in ("skirt", "skirt2"):
        for s in (1, -1):
            for angle, long, out in ((22.5, 12.4, 6.7), (45, 7, 6.9)):
                uv = (0, 0, 16, 16)
                k.sheet(bone, "glade_veil", (-6.8, -long, s * out), (6.8, .4, s * out), {"north": uv, "south": uv},
                        ("x", -s * angle, (0, 0, s * out)))
                k.sheet(bone, "glade_veil", (s * out, -long, -6.8), (s * out, .4, 6.8), {"east": uv, "west": uv},
                        ("z", s * angle, (s * out, 0, 0)))

    # her head
    k.octa("trunk", "gla_s", 6.5, -.8, 3.4)
    k.octa("trunk", "gla_s", 7.2, 2, 10.6)
    k.octa("trunk", "gla_s", 6.6, 12, 5.4)
    face(k)
    # drops that never fall, like a necklace
    for i, (x, z) in enumerate(((0, 8.4), (3.4, 7.8), (6, 6), (7.6, 3.4))):
        for side in ((1, -1) if x else (1,)):
            y = -2 + .5 * i
            b("trunk", "sun", side * x - .7, y - 1.5, z - .7, 1.4, 1.8, 1.4)
            b("trunk", "gla_w", side * x - .4, y + .2, z - .4, .8, 1, .8)

    # the middle of her cap
    k.octa("cap", "gla_g", 8.6, .4, 1.6)
    k.octa("cap", "gla_c", 11, 2.6, 2.4)
    k.octa("cap", "gla_c", 3.2, 9, 2)
    dome(k, "cap")
    dome(k, "cap2")
    for bone, seed in (("cap", 81), ("cap2", 82)):
        rng = random.Random(seed)
        for s, axis in ((1, "z"), (-1, "z"), (1, "x"), (-1, "x")):
            for at, y, slope in ((9.6, 6.1, 45), (5.2, 9.5, 22.5)):
                w, high, aside = rng.uniform(2.4, 4), rng.uniform(1.3, 2), rng.uniform(-1.6, 1.6) * at / 9
                for k_, up, tall in ((1, 0, .6), (.62, .5, .6)):
                    u = w * k_
                    if axis == "z":
                        b(bone, "gla_w", aside - u / 2, y + up * high, s * at - u / 2, u, high * tall, u, ("x", s * slope, (aside, y, s * at)))
                    else:
                        b(bone, "gla_w", s * at - u / 2, y + up * high, aside - u / 2, u, high * tall, u, ("z", -s * slope, (s * at, y, aside)))
    b("cap", "gla_w", -1.9, 10.8, -1.4, 3.6, 1.1, 3.4)
    small(k, "cap", 2.4, 10.4, -1.8, 1.5, 22.5)
    small(k, "cap", -2.2, 10.6, 1.8, 1.1)
    small(k, "cap", -2.6, 10.2, -1.6, 1.3, 45)
    for i in range(PETALS):
        petal(k, i, fury)

    # her hair
    uv = (0, 0, 16, 16)
    for side, s in (("_r", 1), ("_l", -1)):
        for x, z, wide, long in ((0, -7, 13, 21), (1.8, -4.6, 11, 17)):
            k.sheet("hair" + side, "glade_hair", (s * x, -long, z), (s * x, .4, z + wide), {"east": uv, "west": uv})
    for z, wide, long in ((0, 15, 23), (-1.8, 12, 19)):
        k.sheet("tress", "glade_hair", (-wide / 2, -long, z), (wide / 2, .4, z), {"north": uv, "south": uv})

    if fury:
        for i in (1, 3, 4, 6):
            # Eyes open where the crust was.
            top = "petal%d" % (i + 1)
            b(top, "gla_fd", -2.6, .8, 2.4, 5.2, 2, 5.2)
            b(top, "spore", -1.9, 2.2, 3.1, 3.8, 1.1, 3.8)
            b(top, "black", -.5, 3, 3.2, 1, .6, 3.6)
        k.painted = [(bone, {**e, "shade": False, "light_emission": 15}) for bone, e in k.painted]
    return k


# ---------------------------------------------------------------- what grows in her glade


def cone(k, bone, mat, x, y, z, links, turn=None):
    """Boxes over each other, each smaller than the one below: (width, height)."""
    at = turn + ((x, y, z),) if turn else None
    for wide, high in links:
        k.b(bone, mat, x - wide / 2, y, z - wide / 2, wide, high + .2, wide, at)
        y += high


def props(fury):
    """The things around her. All of them that stand on the floor have their foot at FOOT (DuelProps.prop)."""
    k = Fungus(1)
    k.swap = FURY if fury else {}
    b, m, f = k.b, k.m, FOOT

    # the toadstool at the end of a vine: she strikes with the top of its cap, towards +z
    k.bone("fist", None, 0, 0, 0)
    for r, z, deep, mat in ((3.4, -13, 12.4, "gla_s"), (5.4, -7, 1.2, "gla_w"), (4.6, -5.8, 1.2, "gla_w"), (8.6, -1.6, 1.2, "gla_g"),
                            (10, -.6, 4.2, "gla_c"), (9, 3.4, 2.8, "gla_c"), (7, 6, 2.2, "gla_c"), (4.4, 8, 1.4, "gla_c")):
        k.disc("fist", mat, 0, r, z, deep)
    for x, y, z, w in ((0, 0, 9, 4.4), (5.2, 2.6, 7.6, 3.4), (-4.6, 3.8, 7.6, 3.2), (-3.4, -5, 7.6, 3.6), (4, -4.6, 7.6, 3), (-8, -1.4, 4.6, 2.8),
                       (1.4, 7.8, 4.8, 3), (8, -2.2, 4.8, 2.6), (.6, -8, 4.8, 2.8)):
        b("fist", "gla_w", x - w / 2, y - w / 2, z - .4, w, w, 1.4)
        b("fist", "gla_w", x - w * .3, y - w * .3, z + .8, w * .6, w * .6, 1)
    for x, y, w, h in ((9.4, -1.6, 1.4, 3), (-10.8, -1.4, 1.4, 3), (-1.6, 9.4, 3, 1.4), (-1.4, -10.8, 3, 1.4)):
        b("fist", "gla_w", x, y, .4, w, h, 2.4)

    # a link of a vine, along z
    k.bone("vine", None, 0, 0, 0)
    k.disc("vine", "gla_r", 0, 3, -8.6, 17.2)
    k.disc("vine", "gla_r", 0, 3.7, -4, 5)
    for x, y, z, w, h in ((3, -.8, -6, 2.4, 1.4), (-5.2, .2, -1, 2.4, 1.4), (3, -1, 4.6, 2, 1.4), (-4.8, -1.4, 6.4, 2, 1.2)):
        b("vine", "gla_w", x, y, z, w, h, 1.3)
    b("vine", "moss", -2.4, 2.4, -7, 4.6, 1.2, 4.6)
    b("vine", "moss", -1.6, 2.4, 3.6, 3.6, 1, 3)
    small(k, "vine", .6, 3.2, 1, .9)

    # one of her daughters
    k.bone("daughter", None, 0, 0, 0)
    k.octa("daughter", "gla_s", 3.6, f, 6.8)
    k.octa("daughter", "gla_s", 4.2, f - .4, 2)
    for s in (1, -1):
        b("daughter", "gla_r", s * 3 - 1.3, f - .5, .8, 2.6, 1.6, 3.6)
    m("daughter", "black", .8, f + 2.6, 3.2, 1.7, 2.5, .8)
    m("daughter", "sun", 1.1, f + 3.6, 3.7, .7, .9, .5)
    b("daughter", "black", -.8, f + 1.4, 3.2, 1.6, .7, .8)
    m("daughter", "gill", 2.3, f + 1.6, 2.7, 1.2, 1, .8)
    k.octa("daughter", "gla_g", 7.2, f + 5.6, .8)
    k.octa("daughter", "gla_c", 8.4, f + 6.2, 3)
    k.octa("daughter", "gla_c", 7, f + 9, 2.2)
    k.octa("daughter", "gla_c", 4.8, f + 11, 1.6)
    for x, y, z, w in ((0, 12.4, .6, 3.2), (4.6, 11, 2.6, 2.6), (-4.4, 11, 2.4, 2.2), (-3, 11, -4.2, 2.6), (3.6, 11, -4, 2)):
        b("daughter", "gla_w", x - w / 2, f + y, z - w / 2, w, 1, w)
    for x, z, w, d in ((-2.4, 8.2, 2.6, .7), (3.4, 8.2, 2, .7), (8.2, -1, .7, 2.6), (-8.9, .6, .7, 2.2), (-1, -8.9, 2.4, .7)):
        b("daughter", "gla_w", x, f + 6.8, z, w, 1.9, d)

    # a knot in one of her roots: what flows through it shines between its strands
    k.bone("knot", None, 0, 0, 0)
    k.octa("knot", "gla_r", 9.6, f - 2, 4.6)
    k.octa("knot", "sun", 8, f + 2, 8.6)
    k.octa("knot", "gla_r", 6.2, f + 10, 2.4)
    k.octa("knot", "gla_r", 3.6, f + 12, 2)
    for turn in (None, ("y", 45, (0, 0, 0))):
        for s in (1, -1):
            b("knot", "gla_r", -1.6, f + 1.4, s * 8 - 1.5, 3.2, 10, 3, turn)
            b("knot", "gla_r", s * 8 - 1.5, f + 1.4, -1.6, 3, 10, 3.2, turn)
    for x, z, turn in ((6.4, 6.4, ("z", -22.5)), (-6.4, 6.4, ("z", 22.5)), (6, -6.6, ("x", -22.5)), (-6, -6.6, ("z", 22.5))):
        cone(k, "knot", "gla_r", x, f + 6, z, ((2.6, 4), (1.7, 3), (.9, 2.4)), turn)

    # roots that burst out of the ground
    k.bone("thorn", None, 0, 0, 0)
    for x, z, high, wide, turn in ((0, 0, 34, 6.4, None), (6.8, 3.4, 23, 4.8, ("z", -22.5)), (-6.4, 4, 25, 5, ("z", 22.5)),
                                   (-1.4, -7.4, 21, 4.6, ("x", -22.5)), (2.4, 8, 17, 4, ("x", 22.5))):
        cone(k, "thorn", "gla_r", x, f - 3, z, ((wide, high * .4), (wide * .72, high * .28)), turn)
        cone(k, "thorn", "gla_w", x, f - 3 + high * .68, z, ((wide * .46, high * .2), (wide * .22, high * .14)),
             turn + ((x, f - 3, z),) if turn else None)

    # a puffball, full to bursting
    k.bone("puff", None, 0, 0, 0)
    for r, y, high in ((5.4, -.6, 2.4), (8.6, 1.4, 3), (10, 4, 6), (8.4, 9.6, 2.8), (5.4, 12, 1.8)):
        k.octa("puff", "gla_w", r, f + y, high)
    b("puff", "gla_cd", -1.9, f + 13.6, -1.9, 3.8, 1.2, 3.8)
    b("puff", "sun", -1.1, f + 14.4, -1.1, 2.2, .8, 2.2)

    # the spore on somebody who is ill: a bud that has rooted on their head
    k.bone("bud", None, 0, 0, 0)
    k.octa("bud", "gla_r", 3.4, f - .6, 1.8)
    k.octa("bud", "gla_s", 2, f + .8, 4)
    k.octa("bud", "sun", 4.6, f + 4.4, 4.6)
    k.octa("bud", "sun", 3, f + 8.6, 2)
    for turn in (None, ("y", 45, (0, 0, 0))):
        for s in (1, -1):
            b("bud", "gla_c", -1.2, f + 4, s * 4.4 - .9, 2.4, 4.2, 1.8, turn)
            b("bud", "gla_c", s * 4.4 - .9, f + 4, -1.2, 1.8, 4.2, 2.4, turn)

    # a ring of little toadstools, one display for all of them
    k.bone("ring", None, 0, 0, 0)
    for i in range(13):
        way = i * 2 * math.pi / 13
        small(k, "ring", 21 * math.sin(way), f, 21 * math.cos(way), 1.15 + .5 * (i * 7 % 5) / 4, (0, 22.5, 45, -22.5)[i % 4])
    k.write("glade" + "_fury" * fury, table=False)


def egg():
    """The veil she sleeps in, what shines through it before it bursts, and a piece of it."""
    k = Fungus(1)
    b, f = k.b, FOOT
    k.bone("egg", None, 0, 0, 0)
    y = f - 2
    for r, high in ((11.6, 4), (13.8, 6), (14.8, 9), (14, 6), (12, 4.6), (9.2, 3.4), (5.6, 2.2)):
        k.octa("egg", "gla_w", r, y, high)
        y += high - .2
    k.octa("egg", "gla_r", 14.6, f - 1.6, 2.6)
    # What breaks it from inside: cracks that zigzag down from the top, each with a branch.
    k.bone("cracks", None, 0, 0, 0)
    rng = random.Random(1526)
    for i in range(8):
        turn = ("y", (0, 45, -45, 22.5)[i % 4], (0, 0, 0))
        sign, x, up, branch = 1 if i < 4 else -1, rng.uniform(-3, 3), 29.5, rng.randrange(2, 5)
        for n in range(rng.randrange(6, 10)):
            z = sign * (15 if 10 < up < 18.6 else 14.2 if up < 24.4 else 12.3 if up < 28.4 else 9.5) - .4
            to, high = max(-5, min(5, x + rng.choice((-1, 1)) * rng.uniform(1, 2.6))), rng.uniform(1.6, 3)
            b("cracks", "sun", min(x, to) - .35, f + up, z, abs(to - x) + .7, .7, .8, turn)
            b("cracks", "sun", to - .35, f + up - high, z, .7, high, .8, turn)
            if n == branch:
                b("cracks", "sun", to - (3.2 if to > 0 else 0), f + up - high, z, 3.2, .7, .8, turn)
            x, up = to, up - high
    k.bone("shell", None, 0, 0, 0)
    b("shell", "gla_w", -7, -8, -1.4, 14, 13, 2.4)
    b("shell", "gla_w", -5, 4, -1.6, 9, 6.4, 2.4, ("x", -22.5))
    b("shell", "gla_w", 6, -6, -3.6, 2.4, 9, 5, ("y", 22.5))
    b("shell", "gla_c", -5.6, -6.4, -1.7, 11, 10, .5)
    k.write("glade", table=False)


def rain():
    """Spores that fall like rain: eight pictures of it, one after another, that go on on every side."""
    rng, frames = random.Random(1523), 8
    drops = [(rng.randrange(SIZE), rng.uniform(0, SIZE), rng.uniform(6, 19), rng.random()) for _ in range(30)]
    tile = Image.new("RGBA", (SIZE, SIZE * frames))
    for frame in range(frames):
        for x, y, long, t in drops:
            head = y + frame * SIZE / frames
            for i in range(int(long)):
                k = 1 - i / long
                v = int(head - i) % SIZE
                tile.putpixel((x, frame * SIZE + v), (255, 255, 255, int(40 + 190 * k * k)))
            if t > .35:
                for dx, dy in ((1, 0), (0, 1), (1, 1)):
                    tile.putpixel(((x + dx) % SIZE, frame * SIZE + int(head + dy) % SIZE), (255, 255, 255, 235))
    name = os.path.join(PACK, "textures", "item", "legendy", "r_glade_rain.png")
    tile.save(name)
    with open(name + ".mcmeta", "w", encoding="utf-8") as f:
        json.dump({"animation": {"frametime": 1, "width": SIZE, "height": SIZE}}, f)
    # It lies almost flat and is pressed upright: that way the game lights it as if it looked at the sky. A sheet is much
    # higher than it is wide, so the picture is on it three times, one above the other.
    third = 16 / 3
    sheets = [{"from": [0, 8, round(i * third, 4)], "to": [16, 8, round((i + 1) * third, 4)], "shade": False,
               "light_emission": 15, "faces": {"up": {"uv": uv, "texture": "#t", "tintindex": 0}},
               "rotation": {"axis": "x", "angle": angle, "origin": [8, 8, 8]}}
              for uv, angle in (([0, 0, 16, 16], 40), ([16, 16, 0, 0], -40)) for i in range(3)]
    picture("glade_rain", {"t": "mchosting:item/legendy/r_glade_rain"}, sheets, {"fixed": {"scale": [1, 1.5557, .001]}})
    path = os.path.join(PACK, "items", "legendy", "glade_rain.json")
    with open(path, encoding="utf-8") as f:
        item = json.load(f)
    item["model"]["tints"] = [{"type": "minecraft:dye", "default": -1}]
    with open(path, "w", encoding="utf-8") as f:
        json.dump(item, f, separators=(",", ":"))


# How far a layer of the caps in the glade reaches, from the lowest one up, and how far they are hollow: as in GladeLair.
REACH, HOLLOW = (3.7, 3.7, 3.2, 2.3), 2.9


def cap_block(dx, h, dz):
    """GladeLair.cap: the picture on a block of the cap of a tall toadstool, or None."""
    far = math.hypot(dx, dz)
    if far > REACH[h] or h == 0 and far < HOLLOW:
        return None
    if h == 1 and far < HOLLOW:
        return "verdant_froglight_top" if dx == 0 or dz == 0 or abs(dx) == abs(dz) else "mushroom_stem"
    return "verdant_froglight_side" if (dx * 5 + dz * 3 + h * 4) % 13 == 0 else "warped_wart_block"


def build():
    skins(SKINS, 1500)
    pictures()
    draw(True).write(KEY + "_fury")
    os.remove(os.path.join(legendy_rigs.TABLES, KEY + "_fury.txt"))
    draw(False).write(KEY)
    props(True)
    props(False)
    egg()
    rain()
    blocks("glade_cap", cap_block, 0, len(REACH) - 1, 3)


if __name__ == "__main__":
    build()
