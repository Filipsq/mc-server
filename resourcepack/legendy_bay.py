"""The Crowned Crab as big as he should be: the last king of a drowned city, twelve blocks from foot to foot, who goes
sideways over the beach of his lagoon (see Lair.REEF). How giants are drawn is in legendy_giants.py.

A reef grows on his back with all that ever got stuck in it: an anchor, the harpoons of those who hunted him, fans of the
sea. His claws are not alike, the right one crushes and the left one cuts, and he wears a beard of weeds. As the Emperor
of the Deep he is as dark as the bottom of the sea, and whatever lives on him shines.

    python3 legendy_bay.py          draws only him and what grows and floats in his lagoon
"""

import math
import os
import random

from PIL import Image, ImageDraw

import legendy_attacks_nereus as nereus
import legendy_rigs
from legendy_camp import _bone, _timber, _walk, _weave
from legendy_crater import _spread, _wrap
from legendy_giants import SIZE, Giant, blocks, noise, picture, skins
from legendy_lair import _belly
from legendy_rigs import PACK, _mix, _rgb

KEY = "emperor"
SCALE = 3.2

# What the deep does to him: his armour turns blue and black, and his beads, his corals and his crown shine.
FURY = {"bay_c": "bay_f", "bay_cd": "bay_fd", "bay_k": "bay_kf", "bay_kb": "bay_kf", "bay_t": "bay_ft", "sun": "ruby",
        "bay_b": "bay_fd"}


# ---------------------------------------------------------------- skins


def _shell(base, dark, light, bead, glow=None, count=64):
    """The armour of a crab: mottled, with thin lines where it has grown, and beaded all over; glow: beads and lines that
    shine."""
    def paint(rng):
        cloud, fine, out = noise(rng, SIZE, 16), noise(rng, SIZE, 8), {}
        for y in range(SIZE):
            for x in range(SIZE):
                n = .62 * cloud(x, y) + .38 * fine(x, y)
                c = _mix(_rgb(base), _rgb(dark), max(0, min(.8, (n - .44) * 2.1)))
                c = _mix(c, _rgb(light), max(0, min(.7, (.38 - n) * 2.4)))
                v = (y + 4 * math.sin((x + 9 * cloud(x, y)) * math.pi / 32)) % 16
                if v < 1:
                    c = _mix(c, _rgb(dark), .62)
                elif v < 2:
                    c = _mix(c, _rgb(light), .30)
                out[x, y] = c
        for a, b, t in _spread(rng, count):
            r = .9 + 1.3 * t * t
            shines = glow and t > .55
            for x in range(math.floor(a - r - 2), math.ceil(a + r + 3)):
                for y in range(math.floor(b - r - 2), math.ceil(b + r + 3)):
                    d, at = math.hypot(x - a, y - b), (x % SIZE, y % SIZE)
                    if d <= r:
                        # A small dome with the light above it and to its left.
                        k = max(0, min(1, .55 - (x - a + 1.6 * (y - b)) / (3.2 * r)))
                        out[at] = _mix(_rgb(glow), (255, 255, 255), .55 * k) if shines else _mix(
                            _mix(_rgb(base), _rgb(dark), .35), _rgb(bead), .85 * k)
                    elif d <= r + 1 and x - a + y - b > 0 and not shines:
                        out[at] = _mix(out[at], _rgb(dark), .75)
                    elif shines and d <= r + 1.8:
                        out[at] = _mix(out[at], _rgb(glow), .35)
        if glow:
            for _ in range(7):
                for at in _walk(rng, rng.randrange(14, 34), .4):
                    out[at] = _rgb(glow)
                    beside = (at[0], (at[1] + 1) % SIZE)
                    out[beside] = _mix(out[beside], _rgb(glow), .35)
        return out
    return paint


def _treasure(base, dark, light, green):
    """Gold that has lain in the sea for a hundred years: waves are engraved in it, and what lies deep is green."""
    def paint(rng):
        cloud, fine, out = noise(rng, SIZE, 16), noise(rng, SIZE, 4), {}
        for y in range(SIZE):
            for x in range(SIZE):
                row, v = divmod(y, 16)
                shine = max(0, 1 - abs((x * 1.1 + y * .6) % 46 - 17) / 10)
                c = _mix(_rgb(base), _rgb(dark), .42 * cloud(x, y) + .14 * fine(x, y))
                c = _mix(c, _rgb(light), .6 * shine)
                deep = 0
                if v == 0:
                    deep = .85
                elif v == 1:
                    c = _mix(c, _rgb(light), .75)
                elif row % 2 == 0:
                    # A row of breaking waves: each is a hook that rolls to the right.
                    u, w = (x + 8 * (row // 2)) % 16 - 7.5, v - 8.5
                    d, a = math.hypot(u, w * 1.15), math.atan2(w, u)
                    if abs(d - (2.2 + (a + math.pi) * .62)) < .7 and d < 6.4:
                        deep = .8
                    elif abs(d - 1.4 - (2.2 + (a + math.pi) * .62)) < .7 and d < 7:
                        c = _mix(c, _rgb(light), .4)
                elif v in (5, 12) and x % 4 < 2:
                    deep = .6
                c = _mix(c, _rgb(dark), deep)
                if deep and fine(x, y) > .42 or cloud(x, y) * .6 + fine(x, y) * .4 > .70:
                    c = _mix(c, _rgb(green), .62)
                out[x, y] = c
        return out
    return paint


def _polyps(base, dark, light, star):
    """Stone coral, with a small star in each of its cups."""
    def paint(rng):
        cloud, out = noise(rng, SIZE, 16), {}
        for y in range(SIZE):
            for x in range(SIZE):
                c = _mix(_rgb(base), _rgb(dark), .55 * cloud(x, y) + .08 * rng.random())
                out[x, y] = _mix(c, _rgb(light), max(0, .42 - cloud(x, y)) * .9)
        for a, b, t in _spread(rng, 96):
            for x in range(int(a) - 3, int(a) + 4):
                for y in range(int(b) - 3, int(b) + 4):
                    d, at = math.hypot(x - a, y - b), (x % SIZE, y % SIZE)
                    if d < .9:
                        out[at] = _rgb(star)
                    elif d < 1.9:
                        out[at] = _mix(out[at], _rgb(dark), .55)
                    elif d < 2.7 and y < b:
                        out[at] = _mix(out[at], _rgb(light), .55)
        return out
    return paint


def _maze(base, dark, light):
    """Brain coral: ridges that wind round each other."""
    def paint(rng):
        big, fine, out = noise(rng, SIZE, 16), noise(rng, SIZE, 8), {}
        for y in range(SIZE):
            for x in range(SIZE):
                v = math.sin(2 * math.pi * (3.1 * big(x, y) + 1.7 * fine(x, y)))
                c = _mix(_rgb(base), _rgb(light), max(0, v) * .8) if v > -.25 else _mix(_rgb(base), _rgb(dark), min(1, -v * 1.1))
                out[x, y] = _mix(c, _rgb(dark), .10 * rng.random())
        return out
    return paint


def _barnacles(base, dark, light):
    """A crust of barnacles, each a small crater."""
    def paint(rng):
        cloud, out = noise(rng, SIZE, 16), {}
        points = _spread(rng, 46)
        for y in range(SIZE):
            for x in range(SIZE):
                (d, t, a, b), (e, *_) = sorted((math.hypot(_wrap(x - a), _wrap(y - b)), t, a, b) for a, b, t in points)[:2]
                hole = 1.3 + 1.2 * t
                c = _mix(_rgb(base), _rgb(dark), .4 * cloud(x, y) + .1 * rng.random())
                if d < hole:
                    c = _mix(_rgb(dark), (0, 0, 0), .45)
                elif d < hole + 1.1:
                    c = _mix(c, _rgb(light), .85)
                elif e - d < 1.1:
                    c = _mix(c, _rgb(dark), .75)
                elif int(math.atan2(y - b, x - a) * 7 / math.pi) % 2:
                    c = _mix(c, _rgb(dark), .22)
                out[x, y] = c
        return out
    return paint


# name -> (painter, shading from top to bottom, whether it glows)
SKINS = {
    "bay_c": (_shell("d63a1e", "8a1c18", "f56a2c", "ff9a4a"), .34),
    "bay_cd": (_shell("962619", "541014", "b83f24", "d0602f", count=40), .34),
    "bay_b": (_belly("f0d3ac", "c08a5e", "fff0d2"), .26),
    "bay_t": (_bone("f3e6c8", "a88860", "fffaea"), .26),
    "bay_g": (_treasure("e9ae34", "8d5a12", "fff0a4", "3f9c86"), .28),
    "bay_k": (_polyps("f0668c", "a92f62", "ffb3bf", "fff0d8"), .26),
    "bay_kb": (_maze("38b8a0", "146a6c", "a4f2cf"), .28),
    "bay_n": (_barnacles("cfc6b4", "7d7468", "f6f0e2"), .28),
    "bay_v": (_weave("8c1f3e", "4c0f28", "c8466a"), .26),
    "bay_w": (_timber("7a5a3e", "3f2c1e", "a98560"), .28),
    "bay_i": (_barnacles("7e5a44", "3c2a24", "b98458"), .30),
    # The Emperor of the Deep.
    "bay_f": (_shell("1d3f86", "0b1740", "3f7fd0", "7fc4f4", "3ff0ff"), .22, True),
    "bay_fd": (_shell("122658", "070d28", "28509a", "4a86c8", "28b8e8", count=40), .24, True),
    "bay_kf": (_polyps("22c8d8", "0c5a9c", "a0fff2", "ffffff"), .10, True),
    "bay_ft": (_bone("a9dcea", "4a7ea8", "f0ffff"), .18, True),
}


def pictures():
    """What is as thin as a leaf: the weeds of his beard, and a fan of the sea."""
    where, k = os.path.join(PACK, "textures", "item", "legendy"), 4

    # weeds that hang down, each with a rib and crinkled edges
    rng, tile = random.Random(1421), Image.new("RGBA", (SIZE, SIZE))
    tones = (("2f6b3a", "17402a", "74b04e"), ("4d7d2f", "2a4c22", "a4c65a"), ("27593f", "123526", "5c9a5e"))
    for i, (mid, wide, long) in enumerate(((5, 4.6, 46), (15, 5.6, 61), (26, 4.8, 52), (37, 5.8, 63), (48, 4.8, 50), (58, 4.8, 57))):
        base, dark, light = (_rgb(c) for c in tones[i % 3])
        lean, turn = rng.uniform(-3, 3), rng.uniform(0, 6)
        for y in range(long):
            t = y / long
            bend = lean * t + 1.8 * t * math.sin(y * .16 + turn)
            half = wide * (.55 + .5 * t if t < .4 else .75 * (1 - ((t - .4) / .6) ** 2.6)) + .8 * math.sin(y * .9 + turn)
            for x in range(math.floor(mid + bend - half), math.ceil(mid + bend + half) + 1):
                u = x - mid - bend
                if abs(u) > half or not 0 <= x < SIZE:
                    continue
                c = _mix(base, dark, .55 * abs(u) / max(1, half) + .3 * t)
                if abs(u) < .7:
                    c = _mix(c, light, .75)
                elif (y + int(abs(u) * 1.4)) % 6 == 0:
                    c = _mix(c, light, .4)
                tile.putpixel((x, y), tuple(int(v) for v in c) + (255,))
    tile.save(os.path.join(where, "r_bay_weed.png"))

    # a fan: branches that part again and again, with a net between them
    rng, big = random.Random(1422), Image.new("L", (SIZE * k, SIZE * k))
    draw = ImageDraw.Draw(big)

    def grow(x, y, a, long, wide):
        if long < 3.2:
            return
        u, v = x + math.sin(a) * long * k, y - math.cos(a) * long * k
        draw.line((x, y, u, v), fill=255 if wide > 1.4 else 200, width=max(3, int(wide * k)))
        for s in (-1, 1):
            grow(u, v, a + s * rng.uniform(.26, .46), long * rng.uniform(.74, .90), wide * .72)

    for a in (-.62, -.22, .18, .6):
        grow(31.5 * k, 63 * k, a, 15, 2.6)
    draw.rectangle((30 * k, 54 * k, 33 * k, 64 * k), fill=255)
    small, tile, cloud = big.resize((SIZE, SIZE), Image.LANCZOS), Image.new("RGBA", (SIZE, SIZE)), noise(rng, SIZE, 16)
    for y in range(SIZE):
        for x in range(SIZE):
            v = small.getpixel((x, y))
            if v > 88:
                c = _mix(_rgb("b04fd0"), _rgb("5b2a92"), .7 * cloud(x, y))
                c = _mix(c, _rgb("ffb0f0"), max(0, (v - 150) / 105) * .5 + .25 * (1 - y / SIZE))
                tile.putpixel((x, y), tuple(int(q) for q in c) + (255,))
    tile.save(os.path.join(where, "r_bay_fan.png"))


# ---------------------------------------------------------------- the crab


def tendril(k, bone, mat, x, y, z, links):
    """A feeler on both sides, link after link: (angle from the ground, length, thickness, step ahead)."""
    for angle, long, thick, ahead in links:
        a = math.radians(angle)
        u, v, w = x + math.cos(a) * long / 2, y + math.sin(a) * long / 2, z + ahead / 2
        k.p(bone, mat, u - long / 2 - .25, v - thick / 2, w - thick / 2, long + .5, thick, thick, ("z", angle) if angle else None)
        x, y, z = x + math.cos(a) * long, y + math.sin(a) * long, z + ahead


def circlet(k, bone, mat, r, y, high, thick):
    """A band of eight pieces that lies on the ground like a ring."""
    long = 2 * (r + thick / 2) * math.tan(math.pi / 8)
    for turn in (None, ("y", 45, (0, 0, 0))):
        for s in (-1, 1):
            k.b(bone, mat, -long / 2, y, s * r - thick / 2, long, high, thick, turn)
            k.b(bone, mat, s * r - thick / 2, y, -long / 2, thick, high, long, turn)


def crown(k, fury):
    """The crown of the drowned city: one of its points is broken off, and the sea has begun to live in it."""
    b, c = k.b, "crown"
    circlet(k, c, "bay_g", 7.4, -.4, 3.6, 1.3)
    circlet(k, c, "bay_g", 7.7, -1, 1.1, 1.6)
    circlet(k, c, "bay_g", 7.7, 2.8, 1, 1.6)
    b(c, "bay_v", -5.8, -.2, -5.8, 11.6, 4.6, 11.6)
    b(c, "bay_v", -4.2, 4.2, -4.2, 8.4, 1.6, 8.4)
    for turn, high in ((None, 9.4), (("y", 45, (0, 0, 0)), 6.2)):
        for i, (x, z) in enumerate(((0, 1), (0, -1), (1, 0), (-1, 0))):
            broken = turn and i == 1
            tall = 2.2 if broken else high + (1.8 if not turn and i == 0 else 0)
            for wide, low, up in ((4.4, 3.6, .30), (3, 3.6 + tall * .30, .34), (1.7, 3.6 + tall * .64, .36)):
                if broken and wide < 4:
                    break
                w, d = (wide, 1.2) if x == 0 else (1.2, wide)
                b(c, "bay_g", x * 7.4 - w / 2, low, z * 7.4 - d / 2, w, tall * up + .2, d, turn)
            if not broken:
                r = 1.3 if not turn else 1
                b(c, "aqua" if not turn else "pearl", x * 7.4 - r, 3.4 + tall, z * 7.4 - r, 2 * r, 2 * r, 2 * r, turn)
            r = 1.5 if not turn else 1.1
            w, d = (r, .5) if x == 0 else (.5, r)
            b(c, "aqua" if not turn else "ruby", x * 8.1 - w, 1.4 - r * .8, z * 8.1 - d, 2 * w, 1.6 * r, 2 * d, turn)
    # what lives in it
    b(c, "bay_n", 4.4, 3.4, 3.4, 3, 1.6, 2.8)
    b(c, "bay_n", 5.4, 1, 4.6, 2.2, 2.6, 2.2, ("y", 45))
    b(c, "bay_kb", -7.4, 3.4, -4.2, 2.8, 2.2, 3)
    for x, z, h in ((-5.6, 4.6, 5), (-6.8, 3.4, 3.4), (-4.4, 5.4, 2.8)):
        b(c, "bay_k", x - .6, 3.2, z - .6, 1.2, h, 1.2)
        b(c, "bay_k", x - 1.4, 3.2 + h * .55, z - .4, 2.6, .9, .9)
    k.paint(c, "bay_weed", (-3.4, -7, -8.9), (4.6, 1.6, -8.9), ("north", "south"))
    k.paint(c, "bay_weed", (8.9, -5.4, -4), (8.9, 1.4, 3), ("east", "west"))
    if fury:
        # Out of every point a flame of cold light.
        for turn, tall in ((None, 6.4), (("y", 45, (0, 0, 0)), 4.4)):
            for x, z in ((0, 1), (0, -1), (1, 0), (-1, 0)):
                low = 14.8 if not turn else 10.4
                b(c, "aqua", x * 7.4 - .8, low, z * 7.4 - .8, 1.6, tall * .6, 1.6, turn)
                b(c, "aqua", x * 7.4 - .4, low + tall * .6, z * 7.4 - .4, .8, tall * .5, .8, turn)


def reef(k):
    """What grows on his back, from the joint in the middle of its rear half."""
    b = k.b
    # antlers of coral on the right
    for x, z, links in ((10.4, -5.4, ((67.5, 6, 2.4, -.6), (90, 5, 2, 0), (67.5, 4.6, 1.5, .3))),
                        (11.4, -5.6, ((22.5, 4.4, 2, .2), (67.5, 5.4, 1.7, .4), (90, 3.6, 1.3, 0))),
                        (11.6, -2.6, ((45, 4, 1.9, 1.2), (90, 5.4, 1.6, .4), (112.5, 3.4, 1.2, 0))),
                        (9.4, -6.4, ((112.5, 5, 2, -1.4), (90, 4.4, 1.6, -.4), (67.5, 3.4, 1.2, 0)))):
        k.bow("reef", "bay_k", x, 0, z, links, both=False)
    for x, y, z in ((14.8, 14.2, -5.6), (17.4, 9.6, -4.9), (13.5, 10.9, -1), (8.5, 10.8, -8.4)):
        b("reef", "bay_t", x - .9, y, z - .9, 1.8, 1, 1.8)
    # a table coral on the left, one storey over the other
    b("reef", "bay_kb", -14.6, -2, .4, 3, 6, 3)
    for x, y, z, r in ((-13.4, 4, 2, 5), (-15.4, 7, -.6, 3.4)):
        b("reef", "bay_kb", x - r, y, z - r * .5, 2 * r, 1.4, r)
        b("reef", "bay_kb", x - r * .5, y, z - r, r, 1.4, 2 * r)
        b("reef", "bay_kb", x - r * .76, y + .05, z - r * .76, r * 1.52, 1.5, r * 1.52)
        b("reef", "bay_t", x - r * .5, y + 1.2, z - r * .5, r, .5, r)
    b("reef", "bay_kb", -15.6, 4.6, -1.4, 2, 3, 2)
    # a dome of brain coral in the middle
    b("reef", "bay_kb", -7.4, .6, -7, 7.4, 4, 6.6)
    b("reef", "bay_kb", -6.4, 4, -6, 5.4, 1.8, 4.6)
    b("reef", "bay_kb", -8, 1.4, -5.6, 8.6, 2.4, 4)
    # sponges like the pipes of an organ
    for x, z, h in ((1.4, -7.4, 6.4), (3.8, -6.6, 8.6), (2.6, -9.2, 5), (5.4, -8.6, 6.2)):
        b("reef", "cap_v", x - 1.1, -1, z - 1.1, 2.2, h + 1, 2.2)
        b("reef", "black", x - .65, h - .05, z - .65, 1.3, .2, 1.3)
    # barnacles wherever there is room
    for x, y, z, w in ((6, 2.4, 0, 3.4), (15, -3, 3.4, 3.2), (-9.4, 1.6, 4.6, 3), (-3, 3.6, -1.4, 2.4), (-17.4, -4.6, 6, 2.6)):
        b("reef", "bay_n", x - w / 2, y, z - w / 2, w, 1.4, w)
        b("reef", "bay_n", x - w * .3, y + 1.2, z - w * .3, w * .6, .9, w * .6)
    # the anchor of a ship that wanted to hold him, and what is left of its chain
    at = ("z", 22.5, (-5, 0, -11))
    b("reef", "bay_i", -5.8, -4, -11.8, 1.6, 17, 1.6, at)
    b("reef", "bay_i", -9, 9.4, -11.7, 8, 1.2, 1.4, at)
    for x in (-9.6, -1.8):
        b("reef", "bay_i", x, 9, -11.9, 1.4, 2, 1.8, at)
    for x, y, w, h in ((-7, 13, 4, 1), (-7, 15.8, 4, 1), (-7, 13, 1, 3.8), (-4, 13, 1, 3.8)):
        b("reef", "bay_i", x, y, -11.5, w, h, 1, at)
    for i in range(5):
        b("reef", "bay_i", -13.4 - i * .3, 11.6 - 2.3 * i, -11.8 + (i % 2) * .4, 1.2 if i % 2 else .7, 2.7, .7 if i % 2 else 1.2)
    # two harpoons
    for x, z, a, s in ((-9.6, 6.4, 22.5, 1), (12.6, 5, -22.5, 1)):
        turn = ("z", a, (x, 0, z))
        b("reef", "bay_w", x - .5, -1, z - .5, 1, 13, 1, turn)
        b("reef", "bay_v", x - .8, 1.6, z - .8, 1.6, 1.4, 1.6, turn)
        b("reef", "bay_i", x - .75, 11.4, z - .75, 1.5, 1.8, 1.5, turn)


def draw(fury):
    k = Giant(SCALE)
    b, m, p = k.b, k.m, k.p
    k.swap = FURY if fury else {}
    k.bone("hips", None, 0, 14, 0)
    k.bone("reef", "hips", 0, 8, -3)
    k.pair("fan", "reef", 8.4, 1, 1.4)
    k.bone("crown", "hips", 0, 12.6, 1)
    k.pair("eye", "hips", 5.4, 5.6, 12.4)
    k.pair("jaw", "hips", 2.4, -1, 13.6)
    k.pair("feeler", "hips", 2.2, 3.6, 15.4)
    k.bone("beard", "hips", 0, -4.8, 13.4)
    k.pair("arm", "hips", 14, -.6, 10)
    k.pair("fore", "arm", 0, 0, 11)
    k.pair("claw", "fore", 0, 0, 10)
    k.pair("pincer", "claw", 0, 3.4, 6)
    for name, x, z in (("thigh", 15.5, -8), ("mid", 17, -1), ("upper", 16, 6)):
        k.pair(name, "hips", x, -2.6, z)
    for name, low, end in (("thigh", "shin", "foot"), ("mid", "midshin", "midfoot"), ("upper", "lower", "paw")):
        k.pair(low, name, 0, -14, 0)
        k.pair(end, low, 0, -20, 0)

    # his shield: broad, round at every edge, over a pale belly
    b("hips", "bay_cd", -16.5, -5, -11.5, 33, 5.2, 23.5)
    b("hips", "bay_c", -18.6, -.6, -8.6, 37.2, 4.6, 18)
    b("hips", "bay_c", -14.6, -.4, -12.8, 29.2, 4.4, 26.6)
    for z in (5.6, -12.4):
        m("hips", "bay_c", 11.6, -.5, z, 7.2, 4.5, 7.2, ("y", 45))
    b("hips", "bay_cd", -14, 3.6, -10, 28, 5, 20.6)
    b("hips", "bay_cd", -10.4, 8, -7.4, 20.8, 2.8, 15.4)
    m("hips", "bay_c", 10.85, 5, -8.4, 9.6, 2.4, 17.4, ("z", -45))
    m("hips", "bay_c", 4.6, 9, -7.6, 10.2, 2.4, 16, ("z", -22.5))
    b("hips", "bay_c", -6, 9.8, -7, 12, 2.6, 14.6)
    for s in (1, -1):
        b("hips", "bay_c", -11, 8.8, s * 8.6 - 4.2, 22, 2.4, 8.4, ("x", 22.5 * s))
        b("hips", "bay_c", -12.6, 5, s * 12.8 - 3.6, 25.2, 2.4, 7.2, ("x", 45 * s))
    # a groove round its middle, like a second shell under the first
    b("hips", "bay_cd", -17.4, 3.4, -7, 34.8, 1, 14.4)
    b("hips", "bay_t", -13, -1.2, -12.2, 26, 1, 24.8)

    # teeth on its rim, each with a tip of horn, and a long thorn on either side
    for x, z, s in ((11, 13.6, 3), (14.4, 11.9, 3.4), (17, 9, 3.6), (18.8, 5.2, 3.6)):
        m("hips", "bay_c", x - s / 2, .2, z - s / 2, s, 3, s, ("y", 45))
        a = math.atan2(x - 9, z - 1)
        u, v = x + math.sin(a) * 2, z + math.cos(a) * 2
        m("hips", "bay_t", u - .9, .8, v - .9, 1.8, 1.7, 1.8, ("y", 45))
    m("hips", "bay_c", 17.6, .1, -3.6, 4, 3.4, 4.6)
    m("hips", "bay_t", 21.2, .8, -2.6, 2.6, 2, 2.6)
    # knobs of horn on its slopes
    for x, y, z, r in ((4.4, 12, 5.4, 1.1), (4.6, 12, .6, .9), (9.4, 10.6, 3.6, 1.1), (13.6, 7.6, 7, 1.1), (15.6, 6.2, 2, 1),
                       (7, 10.4, 9, 1), (3.2, 9.4, 11.6, 1), (10.6, 6.4, 12.6, 1)):
        m("hips", "bay_t", x - r, y, z - r, 2 * r, 1.4, 2 * r)
        m("hips", "bay_cd", x - r - .4, y - .5, z - r - .4, 2 * r + .8, 1, 2 * r + .8)

    # the belly: what one gets to see when he lies on his back
    b("hips", "bay_b", -12.6, -7.4, -8.6, 25.2, 2.8, 19)
    for i, (w, z) in enumerate(((11, -9.6), (10, -6.6), (8.6, -3.6), (6.8, -.6), (4.6, 2.4), (2.6, 5.2))):
        b("hips", "bay_t", -w / 2, -8.4 - .1 * (i % 2), z, w, 1.4, 2.7)
    for z in (-7.4, -1, 5.4):
        m("hips", "bay_cd", 8.2, -8, z, 4.8, 1, 4.6)
    b("hips", "bay_cd", -9, -2.4, -14.6, 18, 4, 3.4)
    b("hips", "bay_c", -7, -1.6, -15.8, 14, 3, 1.8)

    # the face: a dark mouth behind its plates, under a brow full of thorns
    b("hips", "black", -6.6, -5.8, 11.4, 13.2, 6.6, 1.6)
    b("hips", "mouth", -3, -5, 12.7, 6, 4.4, .6)
    b("hips", "bay_c", -9.6, 1, 12.6, 19.2, 3, 3)
    b("hips", "bay_c", -4, 3.4, 13.2, 8, 1.8, 2.8)
    for i in range(4):
        m("hips", "bay_t", .5 + i * 2.4, -.4, 14.2, 1.5, 2, 1.7 - .2 * i)
    m("hips", "bay_c", 6.4, -6, 10, 5, 6.4, 4.4)
    m("hips", "bay_cd", 8.2, -6.6, 9.4, 3.6, 5, 3.4)
    b("hips", "bay_cd", -1.6, -1.4, 12.4, 3.2, 3, 2.8)
    b("hips", "bay_t", -.7, 3.4, 15.4, 1.4, 1.2, 2.6)

    # plates before the mouth, with a fang on each
    p("jaw", "bay_c", -2, -5.4, -.8, 4.6, 6.8, 1.8)
    p("jaw", "bay_t", -1.4, -4.6, .7, 3.4, 4.4, .7)
    p("jaw", "bay_cd", -2.3, -.6, -.4, 5.2, 1.8, 2)
    for i in range(3):
        p("jaw", "bay_t", -2.7, -4.6 + i * 1.5, .2, 1, 1, 1)
    p("jaw", "bay_t", -1.8, -7, .1, 1.3, 2.4, 1.2)

    # feelers like the moustache of an old king, and his beard
    tendril(k, "feeler", "bay_c", 0, 0, 0, ((22.5, 5, 1, 1.6), (0, 4.6, .9, 1), (-22.5, 4.4, .8, .4), (-45, 4, .65, -.2), (-22.5, 2.6, .5, 0)))
    for x, z, w, long in ((-6.4, .5, 12.8, 10), (-4.4, 1.3, 8.8, 8), (-7.6, -.6, 15.2, 8)):
        k.paint("beard", "bay_weed", (x, -long, z), (x + w, .6, z), ("north", "south"))

    # eyes that see everything: on stalks, under heavy lids
    p("eye", "bay_cd", -1.3, -2, -1.3, 2.6, 8, 2.6)
    p("eye", "bay_c", -1.8, .8, -1.8, 3.6, 1.6, 3.6)
    p("eye", "bay_c", -1.7, 3.4, -1.7, 3.4, 1.4, 3.4)
    p("eye", "pearl", -2.6, 5.4, -2.2, 5.2, 4.2, 4.8)
    p("eye", "pearl", -1.9, 4.8, -1.8, 3.8, 5.4, 4)
    p("eye", "sun", -1.6, 5.8, 2.2, 3.2, 3.4, .7)
    p("eye", "black", -.6, 5.9, 2.7, 1.2, 3.2, .4)
    p("eye", "bay_c", -3.1, 8.4, -2.6, 6.2, 2, 6.2, ("z", 22.5))
    p("eye", "bay_cd", -2.8, 7.4, -2.5, 5.6, 2, 3.6)
    p("eye", "bay_t", .8, 9.8, -.6, 1.2, 2.4, 1.2, ("z", -22.5))

    # arms: a knuckle, then a forearm with thorns
    p("arm", "bay_cd", -2.8, -2.8, -2, 5.6, 5.6, 13)
    p("arm", "bay_c", -3.6, -.4, 1.4, 7.2, 4, 8)
    p("arm", "bay_c", -2.2, -3.4, 2, 4.8, 2, 7)
    p("arm", "bay_t", -.8, 3.4, 5.6, 1.6, 1.8, 1.8)
    p("fore", "bay_cd", -3, -3, -1.6, 6, 6, 11.6)
    p("fore", "bay_c", -4.2, -1, .4, 8.4, 5, 8.2)
    p("fore", "bay_c", -3.2, -3.7, 1, 6.4, 3, 7)
    for i in range(3):
        p("fore", "bay_t", 3.8, .6, .9 + i * 2.7, 2.6 - .3 * i, 1.7, 1.7)
        p("fore", "bay_t", -.9, 3.6, 1.3 + i * 2.6, 1.6, 1.8, 1.6)
    p("fore", "bay_n", -3.6, 3.7, 5.2, 2.4, 1.2, 2.4)

    # the claw that crushes: as big as a cart
    b("claw_r", "bay_cd", -4.2, -4.4, -1.8, 8.4, 8, 4.6)
    b("claw_r", "bay_c", -6.4, -5, 1.6, 12.8, 9, 10.4)
    b("claw_r", "bay_c", -4.8, -6.6, 2.4, 9.6, 12, 8.8)
    b("claw_r", "bay_c", -5.5, -6, 2, 11, 11, 9.6, ("z", 45))
    b("claw_r", "bay_cd", -5, -6.6, 11, 10, 5, 6.4)
    b("claw_r", "bay_c", -5.6, -5.8, 11.4, 11.2, 3.4, 5)
    b("claw_r", "bay_c", -4.2, -6.2, 16.8, 8.4, 4.4, 3.4)
    b("claw_r", "bay_t", -3.2, -5.6, 19.6, 6.4, 4.2, 2.6)
    b("claw_r", "bay_t", -2, -4.4, 21.8, 4, 4.4, 2)
    for i, w in enumerate((6, 5.2, 4.2)):
        b("claw_r", "bay_t", -w / 2, -2, 12 + i * 2.7, w, 2 - .2 * i, 2.3)
    for x, y, z in ((5.8, .6, 4), (6.4, -2, 7), (5.8, .4, 9.6)):
        b("claw_r", "bay_t", x, y, z, 1.8, 1.8, 1.8)
    b("claw_r", "bay_n", -7, -2.6, 3.4, 1.4, 4, 4)
    b("claw_r", "bay_n", -5.6, 3.4, 1.8, 3.4, 1.4, 3)
    b("claw_r", "bay_k", -7.4, 1.2, 8, 1.4, 4.6, 1.4)
    b("claw_r", "bay_k", -8.4, 3, 8.2, 3, 1, 1)
    b("pincer_r", "bay_cd", -4.6, -2.8, -2.8, 9.2, 5.6, 4.6)
    b("pincer_r", "bay_c", -5.6, -1.6, 0, 11.2, 5.4, 8.4)
    b("pincer_r", "bay_c", -4, 2.6, 1, 8, 2.6, 6.8)
    b("pincer_r", "bay_c", -4.4, -1.8, 7.8, 8.8, 4.8, 4.8)
    b("pincer_r", "bay_t", -3.4, -2.4, 12, 6.8, 4.4, 2.8)
    b("pincer_r", "bay_t", -2.1, -4, 14.2, 4.2, 5, 2.2)
    for i, w in enumerate((6, 5, 4)):
        b("pincer_r", "bay_t", -w / 2, -3.2, 5.8 + i * 2.6, w, 2, 2.1)
    for i in range(3):
        b("pincer_r", "bay_t", -.9, 5, 1.6 + i * 2.2, 1.8, 2 - .4 * i, 1.6)

    # the claw that cuts: longer and slim, with two saws
    b("claw_l", "bay_cd", -3.4, -3.8, -1.8, 6.8, 7, 4.4)
    b("claw_l", "bay_c", -4.8, -4.2, 1.4, 9.6, 7.8, 9.2)
    b("claw_l", "bay_c", -3.6, -5.4, 2.2, 7.2, 10, 7.6)
    b("claw_l", "bay_c", -4.2, -4.6, 1.8, 8.4, 8.4, 8.4, ("z", 45))
    b("claw_l", "bay_cd", -3.4, -5, 10, 6.8, 4, 6)
    b("claw_l", "bay_c", -3.8, -4.4, 10.2, 7.6, 2.8, 4.6)
    b("claw_l", "bay_c", -2.8, -4.7, 15.6, 5.6, 3.4, 4)
    b("claw_l", "bay_t", -2, -4.2, 19.2, 4, 3.2, 2.6)
    b("claw_l", "bay_t", -1.2, -3.2, 21.6, 2.4, 3.4, 2.2)
    for i in range(8):
        b("claw_l", "bay_t", -.9, -1.5, 10.4 + i * 1.36, 1.8, 1.4 + .6 * (i % 2), 1)
    for x, y, z in ((-6, .2, 3.4), (-6.4, -1.8, 6), (-5.8, .2, 8.4)):
        b("claw_l", "bay_t", x, y, z, 1.6, 1.6, 1.6)
    b("claw_l", "bay_n", 4.4, -2, 4, 1.2, 3.4, 3.4)
    b("pincer_l", "bay_cd", -3.6, -2.2, -2.4, 7.2, 4.6, 4)
    b("pincer_l", "bay_c", -4.2, -1.4, -.2, 8.4, 4.4, 7.2)
    b("pincer_l", "bay_c", -2.8, 2, .8, 5.6, 2, 5.6)
    b("pincer_l", "bay_c", -3.2, -1.6, 6.6, 6.4, 3.6, 5)
    b("pincer_l", "bay_t", -2.2, -2, 11.2, 4.4, 3.2, 3)
    b("pincer_l", "bay_t", -1.3, -3.2, 13.8, 2.6, 3.6, 2)
    for i in range(7):
        b("pincer_l", "bay_t", -.9, -2.6 - .5 * (i % 2), 4.6 + i * 1.36, 1.8, 1.8, 1)
    for i in range(3):
        b("pincer_l", "bay_t", -.7, 3.6, 1.2 + i * 1.8, 1.4, 1.7 - .3 * i, 1.3)

    # legs like blades: seen from the side broad, from before thin, and each ends in a spike
    for upper, lower, foot, s in (("thigh", "shin", "foot", 1), ("mid", "midshin", "midfoot", 1.06), ("upper", "lower", "paw", .94)):
        p(upper, "bay_cd", -1.8 * s, -15, -2.8 * s, 3.6 * s, 16.4, 5.6 * s)
        p(upper, "bay_c", -2.4 * s, -13, -3.7 * s, 4.8 * s, 11.6, 4 * s)
        p(upper, "bay_b", -1.4 * s, -12, 2.4 * s, 2.8 * s, 9, .8)
        for i in range(3):
            p(upper, "bay_t", -.7, -12.4 + i * 3.2, -4.9 * s, 1.4, 1.5, 1.6)
        p(lower, "bay_c", -2.2 * s, -4.4, -2.9 * s, 4.4 * s, 6.4, 5.8 * s)
        p(lower, "bay_cd", -1.7 * s, -11.6, -2.3 * s, 3.4 * s, 8, 4.6 * s)
        p(lower, "bay_c", -2 * s, -11, .2, 4 * s, 6.6, 2.6 * s)
        p(lower, "bay_cd", -1.3, -17, -1.6, 2.6, 6, 3.2)
        p(lower, "bay_t", -.9, -20.4, -1.1, 1.8, 4, 2.2)
        p(lower, "bay_t", -.7, 1.2, -1.2, 1.4, 1.8, 1.6)
        p(foot, "bay_t", -.75, -1.6, -.9, 1.5, 3, 1.8)
        p(foot, "bay_t", -.45, -2.6, -.5, .9, 1.2, 1)
    p("thigh", "bay_n", 1.8, -9.6, -1.6, 1.2, 3.4, 3)

    reef(k)
    crown(k, fury)
    p("fan", "bay_t", -1, -1.4, -1, 2, 2, 2)
    k.paint("fan_r", "bay_fan", (-6.4, .2, 0), (7.6, 14.2, 0), ("north", "south"))
    k.paint("fan_l", "bay_fan", (-7.6, .2, 0), (6.4, 14.2, 0), ("north", "south"))
    if fury:
        k.painted = [(bone, {**e, "shade": False, "light_emission": 15}) for bone, e in k.painted]
        # Light in the joints of his shell and along the edges of his claws.
        b("hips", "aqua", -17.6, 3.7, -7.2, 35.2, .5, 14.8)
        b("hips", "aqua", -10, .7, 13, 20, .5, 2.8)
        b("claw_r", "aqua", -6.6, -1, 1.4, 13.2, .7, 8)
        b("claw_l", "aqua", -5, -.6, 1.2, 10, .6, 7.4)
        p("fore", "aqua", -4.4, 1, .2, 8.8, .6, 8.6)
    return k


# ---------------------------------------------------------------- what grows and floats in his lagoon


# How high a rock is, and how far its steps reach from its middle, the highest first; the same as in EmperorFight.Rock.
REACH = (1.9, 2.8, 3.7)


# What the rocks are made of: the coral of most of one, and another that has settled on it (EmperorProps.Coral).
CORALS = {"tube": "bubble", "brain": "horn", "bubble": "tube", "horn": "brain"}


def rock(main, dx, h, dz):
    """EmperorProps.Coral.at: the picture on a block of a rock that grows out of the sand, or None."""
    far = math.hypot(dx, dz)
    high = next((len(REACH) - i for i, r in enumerate(REACH) if far < r), 0)
    if h >= high:
        return None
    patch = math.sin(1.9 * dx + 1.1 * h) * math.cos(1.6 * dz - .8 * h)
    if h == 0 and patch < -.5:
        return "prismarine"
    return (CORALS[main] if h < len(REACH) - 1 and patch > .42 else main) + "_coral_block"


def water():
    """The sea that covers the beach behind a wave: a tile that goes on on every side, and the lace it ends in."""
    rng = random.Random(1423)
    big, fine = noise(rng, SIZE, 16), noise(rng, SIZE, 8)
    deep, light, foam = _rgb("1f78b4"), _rgb("5cc3e8"), _rgb("f2fcff")
    for name, ends in (("sea", False), ("lace", True)):
        tile = Image.new("RGBA", (SIZE, SIZE))
        for y in range(SIZE):
            for x in range(SIZE):
                v = .62 * big(x, y) + .38 * fine(x, y)
                near, left = abs(v - .5), 1 - 1.15 * y / (SIZE - 1) + .9 * (v - .5) if ends else 1
                if left < .2:
                    continue
                if left < .29 or near < .02:
                    c, a = foam, 240
                elif near < .05:
                    c, a = _mix(light, foam, .4), 205
                else:
                    c, a = _mix(deep, light, .7 * v), 150
                tile.putpixel((x, y), tuple(int(q) for q in c) + (a,))
        tile.save(os.path.join(PACK, "textures", "item", "legendy", f"r_bay_{name}.png"))
    # The front is where the wave is.
    rows, columns = 5, 11
    w, d = 48 / columns, 48 / rows
    picture("bay_tide", {n: "mchosting:item/legendy/r_bay_" + n for n in ("sea", "lace")}, [
        {"from": [round(w * i - 16, 4), 8, round(d * j - 16, 4)],
         "to": [round(w * (i + 1) - 16, 4), 8, round(d * (j + 1) - 16, 4)], "shade": False,
         "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#lace" if j == rows - 1 else "#sea"}}}
        for j in range(rows) for i in range(columns)])


def wave():
    """The wave of the tide is that of Nereus without the sides of its sheets that look into the water. Nobody sees them, but
    the game sorts sheets this wide by their middles and would draw some of them over what hides them."""
    parts = nereus.wave()
    front = list(zip(nereus.FACE, nereus.FACE[1:]))
    for i, part in enumerate(parts):
        if i:  # The lip hangs free: one sees both sides of it.
            shows = "down" if i < len(front) and front[i][1][0] > front[i][0][0] else "up"
            part["faces"] = {shows: part["faces"][shows]}
        for face in part["faces"].values():
            face.pop("tintindex", None)
        for end in ("from", "to"):
            part[end] = [round(v, 4) for v in part[end]]
        part["rotation"]["origin"] = [round(v, 4) for v in part["rotation"]["origin"]]
    picture("bay_wave", {"t": "mchosting:item/legendy/fx/woda_tafla", "f": "mchosting:item/legendy/fx/woda_czolo"}, parts)


def props():
    """What the plugin lets float, each about three blocks wide. It gives them their size (EmperorProps)."""
    k = Giant(1)
    b, m = k.b, k.m

    # a barrel, bound with iron
    k.bone("barrel", None, 0, 0, 0)
    for turn in (None, ("y", 45)):
        b("barrel", "bay_w", -6.6, -9, -6.6, 13.2, 18, 13.2, turn)
        b("barrel", "bay_w", -7.6, -6, -7.6, 15.2, 12, 15.2, turn)
        for y in (-7.4, -3, 1.6, 6):
            r = 7.1 if abs(y) > 5 else 7.9
            b("barrel", "bay_i", -r, y, -r, 2 * r, 1.4, 2 * r, turn)
    b("barrel", "bay_n", 6.6, -4, -2, 1.8, 4.4, 4.2)
    b("barrel", "bay_n", -3, 8.6, 1, 4, 1.4, 3.6)

    # the bow of a boat: ribs and what is left of its planks
    k.bone("wreck", None, 0, 0, 0)
    b("wreck", "bay_w", -1.2, -5, -14, 2.4, 3, 28)
    b("wreck", "bay_w", -1, -4, 11, 2, 14, 2.4, ("x", 22.5))
    for i, z in enumerate((-11, -4, 3)):
        m("wreck", "bay_w", 1, -4.4, z, 9 - i, 1.8, 1.8, ("z", 22.5))
        m("wreck", "bay_w", 7.4 - i, -1.2, z, 1.8, 8 - i, 1.8, ("z", -22.5))
    for y, x, long in ((-2.2, 7.4, 20), (.8, 9.2, 24), (3.8, 9.4, 14)):
        m("wreck", "bay_w", x - 1, y, -12, 1, 2.6, long)
    b("wreck", "bay_n", -3, -2.4, -8, 5, 1.4, 5)
    b("wreck", "bay_k", 2, -2, 1, 1.4, 6, 1.4)
    b("wreck", "bay_k", .8, 1.4, 1.1, 4, 1.1, 1.1)
    k.write("bay", table=False)

    for coral in CORALS:
        blocks("bay_rock_" + coral, lambda dx, h, dz, main=coral: rock(main, dx, h, dz), 0, len(REACH) - 1, 3)
    water()
    wave()


def build():
    skins(SKINS, 1400)
    pictures()
    draw(True).write(KEY + "_fury")
    os.remove(os.path.join(legendy_rigs.TABLES, KEY + "_fury.txt"))
    draw(False).write(KEY)
    props()


if __name__ == "__main__":
    build()
