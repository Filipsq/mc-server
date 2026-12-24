"""Kragor as big as he should be: the living volcano who stands up to his waist in the lava of his crater (see
Lair.CRATER) and strikes the rock around him with his fists.

The party stands in front of him and below. It hits his fists and, when he is down, his head: the detail sits there.
What lies under the lava shows only for a moment, when he climbs out and when he sinks. How giants are drawn is in
legendy_giants.py.

    python3 legendy_crater.py          draws only him and what falls and burns in his crater
"""

import math
import os
import random

from PIL import Image

import legendy_rigs
from legendy_giants import FOOT, SIZE, Giant, ice, noise, picture, plane, skins
from legendy_rigs import PACK, _mix, _rgb

KEY = "krag"
SCALE = 6.4

# The Open Core: his crust is black and torn, and fire shows in every seam.
FURY = {"krag": "krag_f", "krag_a": "krag_fa", "krag_p": "krag_f", "krag_d": "krag_fa"}


def _wrap(d):
    d = abs(d)
    return min(d, SIZE - d)


def _spread(rng, count):
    """Points that keep away from each other, over the edges of the tile too."""
    points = []
    while len(points) < count:
        some = [(rng.uniform(0, SIZE), rng.uniform(0, SIZE)) for _ in range(12)]
        points.append(max(some, key=lambda p: min((math.hypot(_wrap(p[0] - a), _wrap(p[1] - b)) for a, b, _ in points),
                                                  default=0)) + (rng.random(),))
    return points


def _slabs(base, dark, light, glow=None, share=0.0, count=22, wide=1.5):
    """Rock that broke into slabs: each has a tone of its own, a lit upper edge and a dark seam around it. In a share
    of the seams the fire shows."""
    def paint(rng):
        points = _spread(rng, count)
        cloud, grain = noise(rng, SIZE, 16), noise(rng, SIZE, 4)
        heat = noise(rng, SIZE, 16)
        # The hottest seams burn, whatever the numbers of this skin are.
        level = sorted(heat(x, y) for x in range(0, SIZE, 4) for y in range(0, SIZE, 4))
        burns = level[min(len(level) - 1, int(len(level) * (1 - share)))] if share else 2
        out = {}
        for y in range(SIZE):
            for x in range(SIZE):
                near = sorted((math.hypot(_wrap(x - a), _wrap(y - b) * 1.15), t, a, b) for a, b, t in points)[:2]
                (first, tone, a, b), (second, *_) = near
                border = second - first
                c = _mix(_rgb(base), _rgb(dark), .15 + .55 * cloud(x, y))
                c = _mix(c, _rgb(light if tone > .5 else dark), abs(tone - .5) * .75)
                c = _mix(c, _rgb(dark if grain(x, y) < .5 else light), abs(grain(x, y) - .5) * .35)
                if border < wide:
                    c = _mix(_rgb(dark), (0, 0, 0), .35)
                elif border < wide + 1.6:
                    # Light from above: the edge that looks up is bright, the one that looks down is dark.
                    up = (y - b + SIZE / 2) % SIZE - SIZE / 2 < 0
                    c = _mix(c, _rgb(light if up else dark), .55)
                if glow and heat(x, y) >= burns:
                    hot = min(1, (heat(x, y) - burns) * 14 + .35)
                    if border < wide:
                        c = _mix(_rgb(glow), _rgb("ffe9a0"), max(0, 1 - border / wide * 1.4) * hot)
                    elif border < wide + 2.4:
                        c = _mix(c, _rgb(glow), .5 * hot * (1 - (border - wide) / 2.4))
                out[x, y] = c
        return out
    return paint


def _pipes(base, dark, light, wide=8):
    """Columns of basalt side by side, each broken into drums."""
    def paint(rng):
        grain = noise(rng, SIZE, 4)
        out = {}
        for i in range(SIZE // wide):
            tone, joints = rng.random(), sorted(rng.sample(range(4, SIZE, 7), 3))
            for u in range(wide):
                x = i * wide + u
                for y in range(SIZE):
                    k = u / (wide - 1)
                    c = _mix(_rgb(base), _rgb(dark if tone < .5 else light), abs(tone - .5) * .7)
                    c = _mix(c, _rgb(light if k < .45 else dark), abs(k - .45) * .9)
                    c = _mix(c, _rgb(dark if grain(x, y) < .5 else light), abs(grain(x, y) - .5) * .4)
                    if u == 0 or u == wide - 1:
                        c = _mix(_rgb(dark), (0, 0, 0), .3)
                    elif y in joints:
                        c = _mix(c, _rgb(dark), .8)
                    elif y - 1 in joints:
                        c = _mix(c, _rgb(light), .5)
                    out[x, y] = c
        return out
    return paint


def _melt(low, mid, high, crust, cold=.25):
    """Molten rock: bright streams between islands of crust."""
    def paint(rng):
        big, small = noise(rng, SIZE, 16), noise(rng, SIZE, 8)
        value = {(x, y): .6 * big(x, y) + .4 * small(x, y) for y in range(SIZE) for x in range(SIZE)}
        order = {p: i / (SIZE * SIZE) for i, p in enumerate(sorted(value, key=value.get))}
        out = {}
        for p, v in order.items():
            v = round(v * 11) / 11
            if v < cold:
                c = _mix(_rgb(crust), _rgb(low), .5 * v / cold)
            elif v < .62:
                c = _mix(_rgb(low), _rgb(mid), (v - cold) / (.62 - cold))
            else:
                c = _mix(_rgb(mid), _rgb(high), ((v - .62) / .38) ** 1.4)
            out[p] = c
        return out
    return paint


# name -> (painter, shading from top to bottom); a third entry makes the skin glow
SKINS = {
    "krag": (_slabs("57505a", "2a262e", "8d8590", "ff7a22", .26), .34),
    "krag_a": (_slabs("8a828c", "544c57", "c3bbc4", count=14), .32),
    "krag_d": (_slabs("37323b", "1a171d", "5a535f", count=26), .30),
    "krag_p": (_pipes("5e5863", "2b272f", "9a93a0"), .30),
    "krag_o": (ice("2b2236", "120d19", "8a74b0"), .26),
    "krag_m": (_melt("d63c0c", "ff8a1e", "ffe88a", "4a1610"), .06, True),
    # The Open Core.
    "krag_f": (_slabs("3a3238", "171216", "6a5a60", "ff8420", .82, count=20, wide=2.3), .30),
    "krag_fa": (_slabs("51464c", "241d22", "8a7a80", "ff8420", .5, count=16, wide=1.8), .30),
    # Gone cold: the shell he hides in.
    "krag_s": (_slabs("a7a4ab", "6c6872", "e2e0e6", count=12, wide=1.2), .30),
    "krag_sp": (_pipes("9a97a0", "5d5964", "dad7e0", wide=16), .28),
}


def draw(fury):
    k = Giant(SCALE)
    b, m, p = k.b, k.m, k.p
    if fury:
        k.swap = FURY
    k.bone("hips", None, 0, -4, -1)
    k.bone("belly", "hips", 0, 6, 0)
    k.bone("chest", "belly", 0, 12, 1)
    k.bone("head", "chest", 0, 14, 12)
    k.bone("jaw", "head", 0, -1, 1)
    k.bone("cone", "chest", 0, 13, -13)
    k.bone("peak", "cone", 0, 20, 0)
    k.bone("fire", "peak", 0, 15, 0)
    k.pair("upper", "chest", 19, 8, 2)
    k.pair("lower", "upper", 0, -22, 0)
    k.pair("paw", "lower", 0, -23, 0)

    # hips: lava runs off them when he rises
    b("hips", "krag_d", -15, -16, -10, 30, 22, 20)
    m("hips", "krag", 3, -12, 7, 10.6, 16, 5)
    b("hips", "krag_m", -2.4, -13, 9.6, 4.8, 17, 1)

    # belly: three rows of slabs that do not meet, and the furnace behind them
    b("belly", "krag_m", -12.8, -4, -8, 25.6, 18, 16)
    for i, (w, h) in enumerate(((12.6, 5), (13, 5.2), (13.4, 5.2))):
        y = -3.4 + i * 5.9
        m("belly", "krag" if i != 1 else "krag_d", .7, y, 4.4, w - .7, h, 5.4 + i * .8)
        m("belly", "krag_d", w - 3.2, y + .3, -6, 4.4, h - .4, 12.4)
    b("belly", "krag_d", -11, -4, -9.6, 22, 18, 5)

    # chest: a barrel of rock around the fire, two slabs like shields in front
    b("chest", "krag_m", -13.6, -2, -9, 27.2, 17, 18)
    m("chest", "krag", 1.3, 3.4, 5.4, 14.4, 11, 7.4, ("y", 22.5))
    m("chest", "krag_a", 2.4, 5.6, 9.4, 9.4, 7.2, 3.4, ("y", 22.5))
    m("chest", "krag", 9, -2.4, -9.8, 7.6, 15.6, 18.6)
    m("chest", "krag_d", 1.7, -2, 5.6, 12, 4.6, 5.6)
    m("chest", "krag_d", 2.6, .6, 7.2, 9, 1.8, 5)
    b("chest", "krag_d", -13, -2, -11, 26, 16, 6)
    # the yoke that carries his shoulders and the mountain
    b("chest", "krag", -14, 12.6, -10, 28, 5, 18)
    m("chest", "krag", 7, 11.6, -8.6, 13, 7.6, 15, ("z", -22.5))
    m("chest", "krag_p", 9, 14.6, -5.6, 5, 7.6, 5, ("z", -22.5))
    m("chest", "krag_p", 13.4, 13.6, -8, 4.6, 5.4, 4.6, ("z", -22.5))
    m("chest", "krag_p", 13.4, 13, .4, 4, 4.6, 4, ("z", -22.5))
    # neck
    b("chest", "krag_d", -7, 9, 5, 14, 9.6, 8)
    b("chest", "krag_m", -5.4, 8.4, 12.2, 10.8, 4.4, 1.4)
    if fury:
        # The slabs in front of the furnace are gone: ribs, and the heart of the mountain between them.
        b("chest", "krag_m", -4.6, -1, 8.6, 9.2, 13, 5.4)
        b("chest", "bright", -2.6, 2, 13.2, 5.2, 6.6, 1.2, ("z", 45))
        for i in range(3):
            m("chest", "krag_o", 3.4, .4 + i * 4.2, 12.4, 9.4, 1.9, 2.2, ("z", 22.5))

    # head: all brow and jaw, the eyes deep under the ledge, a crown of columns that grew out of the skull
    b("head", "krag", -7.4, -1, -6, 14.8, 11.6, 13)
    b("head", "krag_a", -8.4, 6.6, .6, 16.8, 4.4, 8.2)
    m("head", "krag_a", .2, 5.6, 6.2, 9, 3.6, 4.2, ("z", 22.5))
    b("head", "krag", -6.6, 10, -5.4, 13.2, 3, 11.4)
    # eyes
    m("head", "black", 1.6, 1.8, 5.4, 6, 5, 2)
    m("head", "fire", 2.2, 2.6, 5.9, 4.6, 3, 1.9)
    m("head", "bright", 3.2, 3.2, 7.2, 2.2, 1.7, .8)
    # a broad broken nose, cheeks like boulders
    b("head", "krag_a", -1.9, 1, 5.6, 3.8, 6.6, 4.4, ("x", -22.5))
    b("head", "krag", -2.6, .2, 6.4, 5.2, 2.6, 4)
    m("head", "krag", 4.6, -1.6, 2.6, 4.6, 5, 6, ("y", 22.5))
    m("head", "krag_a", 7, -1.4, -3.6, 2.4, 8, 7.4)
    b("head", "krag_d", -5.4, -2, 1.6, 10.8, 2.6, 6.4)
    for x, h in ((-4.6, 2.6), (-1.9, 2), (.6, 2.2), (3, 2.8)):
        b("head", "krag_o", x, -2 - h, 6, 1.7, h + .6, 1.7)
    for x, z, w, h, a in ((0, -1, 4.6, 8, 0), (4, -1.6, 4, 6.6, -22.5), (-4, -1.6, 4, 7.4, 22.5), (2, -5, 4, 5, 0),
                          (-2.4, -5, 4, 6, 0), (7, -2, 3.4, 4.6, -45), (-7, -2, 3.4, 4, 45)):
        b("head", "krag_p", x - w / 2, 10.6 - abs(a) / 15, z - w / 2, w, h, w, ("z", a) if a else None)
    if fury:
        b("head", "krag_m", -.6, 6.6, 8.6, 1.2, 6, .8)

    # jaw: an anvil with tusks, and the beard he wears is basalt
    b("jaw", "krag", -7.4, -6.4, -3.4, 14.8, 5.4, 10.6)
    b("jaw", "krag_a", -6, -5.6, 6, 12, 4.2, 3)
    b("jaw", "krag_m", -5.4, -1.6, -1.6, 10.8, 1, 8.4)
    m("jaw", "krag_o", 4.4, -2, 5.6, 2.2, 5.6, 2.2)
    m("jaw", "krag_o", 1.3, -1.8, 6.4, 1.7, 2.8, 1.7)
    beard = ((-6.6, 3, 5), (-3.9, 3.2, 8.6), (-1.6, 3.4, 11.6), (1.4, 3, 9.6), (4, 2.8, 6))
    if fury:
        beard = ((-6.6, 3, 5), (-3.9, 3.2, 2.4), (-1.6, 3.4, 1), (1.4, 3, 3), (4, 2.8, 5))
    for i, (x, w, h) in enumerate(beard):
        b("jaw", "krag_p", x, -5.8 - h, 3.4 + (i % 2) * .9, w, h + 1.4, 3.4)
    for x, w, h in ((-5.2, 2.8, 6), (-2, 3, 8), (1, 3, 7), (3.6, 2.6, 4)):
        if not fury:
            b("jaw", "krag_p", x, -5.8 - h, .6, w, h + 1, 3)

    # the mountain on his back: eight-sided rings of rock, lava between them and over them
    rings = ((17.5, -10, 9.4), (15.6, -1.6, 7.4), (13.6, 5, 6.8), (11.8, 11, 6), (10.2, 16.2, 5.4))
    upper = ((8.8, 0, 5.8), (7.6, 5, 5.6), (6.5, 9.8, 4.6))
    for bone, tiers in (("cone", rings), ("peak", upper)):
        for i, (r, y, h) in enumerate(tiers):
            mat = ("krag", "krag_d")[(i + (bone == "peak")) % 2]
            b(bone, mat, -r, y, -r, r * 2, h, r * 2)
            b(bone, mat, -r + .3, y + .1, -r + .3, r * 2 - .6, h - .2, r * 2 - .6, ("y", 45))
            b(bone, "krag_m", -r + 1, y + h - .5, -r + 1, r * 2 - 2, .9, r * 2 - 2)
            for a, x in ((0, -.2), (45, .1), (-45, -.05), (0, .24)):
                # A broken column on the step, in front and on both sides.
                if (i + int(a / 45) + (x > .2)) % 2 and bone == "cone" and i < 4:
                    w = 3.4 - i * .2
                    b(bone, "krag_p", x * r - w / 2, y + h - 1.6, r - w - .2, w, 4.6 - (x > 0), w,
                      ("y", a, (0, y, 0)) if a else None)
    for a, x, first in ((0, .02, 0), (0, -.3, 2), (45, .1, 1), (-45, -.12, 0), (-45, .2, 3)):
        # Streams find their way down, tier by tier.
        for i, (r, y, h) in enumerate(rings):
            if i >= first:
                b("cone", "krag_m", x * r - 1.3, y - .3, r - .3, 2.7 - i * .1, h + .8, 1, ("y", a, (0, y, 0)) if a else None)
        for i, (r, y, h) in enumerate(upper):
            b("peak", "krag_m", x * r - 1, y - .3, r - .3, 2.2 - i * .1, h + .8, .9, ("y", a, (0, y, 0)) if a else None)
    b("peak", "krag_m", -5.2, 13.4, -5.2, 10.4, 1.2, 10.4)
    for i in range(8):
        # the torn rim of the crater
        a = (0, 45, -45)[i % 3]
        x, z = 6 * math.cos(i * math.pi / 4), 6 * math.sin(i * math.pi / 4)
        b("peak", "krag_o" if i % 2 else "krag_p", x - 1.9, 11.6, z - 1.9, 3.8, 5 + (i * 5) % 4, 3.8, ("y", a) if a else None)

    # what burns in the crater: a glow, and in the Open Core flames as tall as a tower
    b("fire", "krag_m", -3.4, -1, -3.4, 6.8, 1.8, 6.8, ("y", 45))
    if fury:
        for x, z, w, h, a in ((-2.6, -2.4, 5, 13, 0), (-5.4, -2.6, 4, 9, 22.5), (1.6, -2.8, 4, 10.4, -22.5),
                              (-1.6, 1.6, 3.4, 8, 0), (-1, -5.4, 3.2, 8.6, 0)):
            turn = ("z", a, (x + w / 2, 0, 0)) if a else None
            b("fire", "krag_m", x, 0, z, w, h, w, turn)
            b("fire", "krag_m", x + w * .2, h - .4, z + w * .2, w * .6, h * .4, w * .6, turn)
            b("fire", "fire", x + w * .34, h * 1.4 - .6, z + w * .34, w * .32, h * .28, w * .32, turn)

    # arms: a shoulder like a hill with columns on it, the elbow glows, the forearm is thicker than his head
    p("upper", "krag", -8, -7, -8.4, 16.6, 15.4, 16.8)
    p("upper", "krag_a", -6.4, 5.6, -6.6, 14, 4.6, 13.2)
    p("upper", "krag_d", 7, -5, -6, 3, 11, 12)
    for x, y, z, w, h, a in ((4, 7, -5, 4.6, 9, -22.5), (0, 8, 1, 4.4, 7, 0), (7, 4, 2, 4.4, 8, -45),
                             (6, 5, -1.6, 4, 6, -45), (-3, 8, -4, 4, 5, 0)):
        p("upper", "krag_p", x - w / 2, y - 1, z - w / 2, w, h, w, ("z", a) if a else None)
    p("upper", "krag_m", -5, -20.6, -5, 10, 15, 10)
    p("upper", "krag", -6.2, -17.6, -6.2, 12.4, 9.4, 12.4)
    p("upper", "krag_d", -4.4, -23, -4.4, 8.8, 4.6, 8.8)
    p("lower", "krag_m", -5.4, -23.9, -5.4, 10.8, 25, 10.8)
    p("lower", "krag", -6.8, -8, -6.8, 13.6, 10.4, 13.6)
    p("lower", "krag_p", -2.4, -3, -10.4, 4.8, 9.6, 5, ("x", -22.5))
    p("lower", "krag", -8, -19.4, -8, 16, 10.2, 16)
    p("lower", "krag_a", -6.6, -18, 7, 13.2, 7.4, 2.2)
    for x, h in ((-7, 9), (-2, 11.4), (3, 9.6)):
        # A bracer of columns stands on the back of the forearm.
        p("lower", "krag_p", x, -18, -10.6, 4.2, h, 4)
    p("lower", "krag_p", 6.6, -17.6, -5, 4, 10, 4.4)
    p("lower", "krag_p", 6.6, -17.6, .4, 4, 8, 4.4)

    # fists: always closed; four fingers in front, the thumb laid over them, black glass on the knuckles
    p("paw", "krag_m", -6.4, -11.4, -5.6, 12.8, 11.8, 12)
    p("paw", "krag", -7.6, -9.8, -7, 15.2, 10.8, 9.4)
    p("paw", "krag_a", -7, -3.4, 1, 14, 4.8, 5.6)
    for i in range(4):
        x = -7.7 + i * 3.95
        p("paw", "krag" if i % 2 else "krag_d", x, -12.4, 3.4, 3.5, 8.6, 5.6)
        p("paw", "krag_a", x + .2, -5.4, 2.4, 3.1, 4, 5.4, ("x", 22.5))
        p("paw", "krag_o", x + .8, -3.6, 6.4, 1.9, 3, 1.9, ("x", 45))
        p("paw", "krag_d", x + .1, -12.5, -3.4, 3.3, 3.4, 7.6)
    p("paw", "krag", -9.8, -8.4, -2.6, 4, 4.4, 9.4, ("y", 22.5))
    p("paw", "krag_o", 6.4, -7.4, -4, 2.6, 4, 4, ("x", 45))
    return k


def shell():
    """What he hides in: his crust gone cold, pale and thick, in three pieces (see KragorStage): one round each arm and
    one over his chest, his head and the mouth of the volcano. Bones have the names of his own."""
    k = Giant(SCALE)
    b, m, p = k.b, k.m, k.p
    for bone in ("chest", "head", "jaw", "cone", "peak"):
        k.bone(bone, None, 0, 0, 0)
    for bone in ("upper", "lower", "paw"):
        k.bone(bone + "_r", None, 0, 0, 0)
        k.bone(bone + "_l", None, 0, 0, 0)

    m("chest", "krag_s", .6, 2.4, 8.6, 15.4, 13.4, 6, ("y", 22.5))
    m("chest", "krag_s", 1.4, -4.6, 6.6, 13, 7, 6.6)
    m("chest", "krag_sp", 3, 13.6, 6.4, 5.4, 7, 5, ("x", -22.5))
    m("chest", "krag_sp", 10, 12, 4, 5, 6, 5, ("z", -22.5))
    m("chest", "krag_s", 10.6, -4, -10.6, 7, 18, 20)
    b("chest", "krag_s", -14.6, 13.4, -10.8, 29.2, 5, 15)

    # a helmet with a slit: only his eyes still burn in it
    b("head", "krag_s", -8.8, 7.4, -6.8, 17.6, 7, 16.8)
    b("head", "krag_s", -8, 13, -5.6, 16, 3, 12)
    m("head", "krag_s", 6.6, -2.4, -4.6, 3.2, 11, 13)
    b("head", "krag_s", -3, -2, 8, 6, 8.6, 4)
    m("head", "krag_s", 2, -3, 7.4, 6.4, 5, 4, ("y", 22.5))
    for x, w, h, a in ((0, 5, 9, 0), (5, 4.6, 7.4, -22.5), (-5, 4.6, 8, 22.5), (8.4, 3.8, 5.6, -45), (-8.4, 3.8, 5, 45)):
        b("head", "krag_sp", x - w / 2, 13, -2 - w / 2, w, h, w, ("z", a) if a else None)
    b("jaw", "krag_s", -8.2, -7.4, -3, 16.4, 7.4, 13.4)
    for i, (x, h) in enumerate(((-6.8, 7), (-3.2, 10), (.4, 12), (3.8, 8))):
        b("jaw", "krag_sp", x, -7 - h, 4.4 + (i % 2), 3.4, h + 1.6, 4.4)

    # lids over the lava on his back
    for r, y, h in ((18.2, -8, 6), (16.2, 0, 5), (14.2, 6.4, 4.6)):
        b("cone", "krag_s", -r, y, -r, r * 2, h, r * 2)
        b("cone", "krag_s", -r + .4, y + .2, -r + .4, r * 2 - .8, h - .4, r * 2 - .8, ("y", 45))
    for r, y, h in ((8.4, 5.6, 5), (7.4, 11.4, 8.6)):
        b("peak", "krag_s", -r, y, -r, r * 2, h, r * 2)
        b("peak", "krag_s", -r + .4, y + .2, -r + .4, r * 2 - .8, h - .4, r * 2 - .8, ("y", 45))
    b("peak", "krag_sp", -3.4, 19, -3.4, 6.8, 4.6, 6.8, ("y", 22.5))

    p("upper", "krag_s", -9, -8, -9.4, 18.8, 17.4, 18.8)
    for x, y, z, w, h, a in ((4, 8, -5, 5.6, 10, -22.5), (-1, 9, 2, 5.4, 8, 0), (8, 4, 3, 5.4, 9, -45),
                             (8, 4, -4, 5, 8, -45)):
        p("upper", "krag_sp", x - w / 2, y - 1, z - w / 2, w, h, w, ("z", a) if a else None)
    p("upper", "krag_s", -7, -19, -7, 14, 11, 14)
    p("lower", "krag_s", -7.8, -9, -7.8, 15.6, 11.6, 15.6)
    p("lower", "krag_s", -9, -20.4, -9, 18, 12, 18)
    for x, h in ((-8, 11), (-2.4, 14), (3.2, 12)):
        p("lower", "krag_sp", x, -19.4, -12.4, 5, h, 4.6)
    p("lower", "krag_sp", 8, -19, -5.6, 4.4, 12, 5)
    p("lower", "krag_sp", 8, -19, .8, 4.4, 10, 5)
    p("paw", "krag_s", -8.6, -12.8, -8, 17.2, 14.4, 11.4)
    p("paw", "krag_s", -8.2, -12.9, 2.6, 16.4, 11, 8)
    p("paw", "krag_s", -7.4, -4, 1.4, 14.8, 5.6, 7)
    for i in range(4):
        p("paw", "krag_sp", -7.4 + i * 3.9, -3.4, 7.4, 3, 4.4, 3, ("x", 45))
    k.write(KEY + "_shell", table=False)


def props():
    """What falls on the crater and comes out of its floor. The plugin gives each its size (KragorProps)."""
    k = Giant(1)
    b = k.b
    k.bone("bomb", None, 0, 0, 0)
    k.bone("crack", None, 0, 0, 0)

    # A bomb: a clot of lava whose crust has set in flight and torn again. Its middle is the middle of the model.
    b("bomb", "krag_m", -7, -7, -7, 14, 14, 14)
    b("bomb", "krag_m", -6.4, -6.4, -6.4, 12.8, 12.8, 12.8, ("y", 45))
    for i, (x, y, z, w, h, d, turn) in enumerate((
            (-6.4, 5, -5, 9, 4.4, 10.6, ("z", 22.5)), (-1, 5.4, -6.6, 8, 3.8, 8.4, ("z", -22.5)),
            (-9, -4.6, -5.6, 4.4, 8.4, 10, ("y", 22.5)), (5, -5.6, -4, 4.4, 10, 9.6, ("y", 22.5)),
            (-5.6, -4, 5, 10.4, 9, 4.2, ("x", 22.5)), (-6, -6, -9.2, 9, 10.4, 4.2, ("x", 22.5)),
            (-6.8, -9, -5.4, 12.6, 3.8, 9.8, ("x", 22.5)), (2.4, 1.4, 3, 6, 6.6, 6, ("y", -45)),
            (-8.8, -8, 1.4, 6.4, 6, 6.4, ("y", 45)), (2.6, -8.6, -8.4, 5.8, 6, 5.6, ("z", 45)))):
        b("bomb", ("krag", "krag_d", "krag_f")[i % 3], x, y, z, w, h, d, turn)

    # A crack in the floor: lava has bulged out of it like a blister, gold like everything that is open, and pressed the
    # slabs around it aside.
    y = FOOT
    for w, h, a in ((19, 3.4, 0), (18.4, 3.2, 45), (15, 6.2, 22.5), (14.4, 6, -22.5), (9.6, 8.4, 0), (9, 8.2, 45)):
        b("crack", "bolt" if h > 6 else "sun", -w / 2, y - 1, -w / 2, w, h, w, ("y", a) if a else None)
    for x, z, w, d, turn in ((0, 14.4, 11, 8.6, ("x", -22.5)), (1, -14.4, 12, 8.6, ("x", 22.5)),
                             (14.4, -1, 8.6, 11, ("z", 22.5)), (-14.4, 0, 8.6, 12, ("z", -22.5))):
        b("crack", "krag", x - w / 2, y - 1.8, z - d / 2, w, 3.4, d, turn)
    for x, z, w, h in ((10.6, 10.6, 7.4, 3), (-10.6, 10.6, 6.8, 3.6), (10.6, -10.6, 7, 3.4), (-10.6, -10.6, 7.6, 2.8)):
        b("crack", "krag_d", x - w / 2, y - 1, z - w / 2, w, h, w, ("y", 45))
    k.write("crater", table=False)

    # A column as it rises and sinks; between that the plugin puts real blocks there, so that everybody can stand on it.
    column = []
    for i in range(3):
        for j in range(3):
            x, z = -16 + 16 * i, -16 + 16 * j
            faces = {"up": "top"}
            faces.update({side: "side" for side, edge in (("west", i == 0), ("east", i == 2), ("north", j == 0),
                                                          ("south", j == 2)) if edge})
            column.append({"from": [x, 0, z], "to": [x + 16, 16, z + 16],
                           "faces": {side: {"uv": [0, 0, 16, 16], "texture": "#" + t} for side, t in faces.items()}})
    picture("crater_column", {"side": "minecraft:block/polished_basalt_side", "top": "minecraft:block/polished_basalt_top"},
            column)
    # The lava that floods the crater: twelve by twelve blocks of it, four times as large as the model.
    lava = [{"from": [-16 + 4 * i, 8, -16 + 4 * j], "to": [-12 + 4 * i, 8, -12 + 4 * j], "shade": False,
             "light_emission": 15, "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#t"}}}
            for i in range(12) for j in range(12)]
    picture("crater_lava", {"t": "minecraft:block/lava_still"}, lava)
    # A fence of red light round the column he strikes next: tongues that fade upwards.
    rng = random.Random(26)
    light = Image.new("RGBA", (16, 16))
    for x in range(16):
        high = rng.uniform(11, 17)
        for y in range(16):
            k = min(1, y / high)
            light.putpixel((x, 15 - y), (*map(int, _mix(_rgb("ff7040"), _rgb("ff2418"), k)), int(235 * (1 - k) ** .6)))
    light.save(os.path.join(PACK, "textures", "item", "legendy", "crater_alarm.png"))
    fence = []
    for i in range(3):
        fence += [plane("t", -24 + 16 * i, FOOT, z, 16, 16, 0) for z in (-24, 24)]
        fence += [plane("t", x, FOOT, -24 + 16 * i, 0, 16, 16) for x in (-24, 24)]
    picture("crater_alarm", {"t": "mchosting:item/legendy/crater_alarm"}, fence)


def build():
    skins(SKINS, 960)
    draw(True).write(KEY + "_fury")
    draw(False).write(KEY)
    os.remove(os.path.join(legendy_rigs.TABLES, KEY + "_fury.txt"))
    shell()
    props()


if __name__ == "__main__":
    build()
