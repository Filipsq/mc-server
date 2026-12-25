"""Veyra as big as she should be: the storm dragon who flies round the summit of her island and alights on its rim (see
Lair.SUMMIT). She walks on her wings like the giants of old: what is an arm of her when she sits is a wing in the air.

The party sees her from the front and from below, hits her head and the hands of her wings, and sees all of her when she
flies over it. Her feathers are sheets with a picture on both sides. How giants are drawn is in legendy_giants.py.

    python3 legendy_summit.py          draws only her and what stands on her summit
"""

import math
import os
import random

from PIL import Image

import legendy_rigs
from legendy_giants import FOOT, SIZE, Giant, noise, skins
from legendy_lair import _belly, _horn, _scales
from legendy_rigs import PACK, _mix, _rgb

KEY = "tempest"
SCALE = 5.4

# The Crown of Thunder: her feathers go dark and the lightning runs over them. It is night by then, and before a black
# sky she has to be seen: nothing on her is darker than the clouds.
FURY = {"temp": "temp_f", "temp_d": "temp_fd", "temp_l": "temp_fl", "temp_w": "temp_fw", "temp_h": "temp_fh"}


def _down(base, dark, tip, wide=11, high=13):
    """Short feathers that lie over each other: each round, with a shaft and a tip of another colour."""
    def paint(rng):
        cloud = noise(rng, SIZE, 16)
        tone, out = {}, {}
        for y in range(SIZE):
            for x in range(SIZE):
                c = _mix(_rgb(base), _rgb(dark), .8)
                for row in range(y // high - 1, y // high + 1):
                    shift = wide // 2 * (row % 2)
                    col, u = (x + shift) // wide, (x + shift) % wide - (wide - 1) / 2
                    v = y - row * high
                    reach = high * 1.6 * math.sqrt(max(0, 1 - (u / (wide / 2 + .3)) ** 2))
                    if not 0 <= v <= reach:
                        continue
                    t = tone.setdefault((row % 5, col % 6), rng.random())
                    c = _mix(_rgb(base), _rgb(dark), .3 * t + .3 * cloud(x, y) + .16 * ((int(abs(u) * 1.4) + v) % 3 == 0))
                    c = _mix(c, _rgb(tip), max(0, min(1, (v - reach * .52) / (reach * .4))) * .85)
                    if reach - v < 1.2:
                        c = _mix(c, _rgb(dark), .8)
                    elif abs(u) < .6 and v < reach * .8:
                        c = _mix(c, _rgb(tip), .5)
                    break
                out[x, y] = c
        return out
    return paint


def _marble(base, dark, light, vein, count=11):
    """Old marble in large broken pieces: every facet has a tone of its own, dark cracks run between them."""
    def paint(rng):
        cloud, points = noise(rng, SIZE, 8), []
        for _ in range(count):
            points.append((rng.uniform(0, SIZE), rng.uniform(0, SIZE), rng.random()))
        out = {}
        for y in range(SIZE):
            for x in range(SIZE):
                near = sorted((math.hypot(min(abs(x - a), SIZE - abs(x - a)), min(abs(y - b), SIZE - abs(y - b))), t)
                              for a, b, t in points)
                c = _mix(_rgb(base), _rgb(light if near[0][1] > .5 else dark), abs(near[0][1] - .5) * 1.2)
                c = _mix(c, _rgb(dark), .3 * cloud(x, y))
                gap = near[1][0] - near[0][0]
                if gap < .9:
                    c = _mix(c, _rgb(vein), .7)
                elif gap < 2:
                    c = _mix(c, _rgb(light), .4)
                out[x, y] = c
        return out
    return paint


def _turf(base, dark, light):
    """Grass seen from above and from the side: short strokes."""
    def paint(rng):
        cloud, out = noise(rng, SIZE, 16), {}
        for x in range(SIZE):
            y = 0
            while y < SIZE:
                long, t = rng.randint(3, 8), rng.random()
                for i in range(min(long, SIZE - y)):
                    c = _mix(_rgb(base), _rgb(dark), .55 * t + .35 * cloud(x, y + i))
                    out[x, y + i] = _mix(c, _rgb(light), .5 if i == 0 and t < .5 else 0)
                y += long
        return out
    return paint


def _patina(base, dark, light, edge):
    """Copper that has gone green: plates with rivets, bright where the edges are worn."""
    def paint(rng):
        cloud, out = noise(rng, SIZE, 8), {}
        for y in range(SIZE):
            for x in range(SIZE):
                u, v = x % 16, y % 16
                c = _mix(_rgb(base), _rgb(dark), .55 * cloud(x, y))
                if u in (0, 15) or v in (0, 15):
                    c = _mix(c, _rgb(dark), .7)
                elif u in (1, 14) or v in (1, 14):
                    c = _mix(c, _rgb(light), .45)
                if u in (3, 4, 11, 12) and v in (3, 4, 11, 12):
                    c = _mix(c, _rgb(edge), .8)
                elif cloud(y, x) > .72:
                    c = _mix(c, _rgb(edge), .55)
                out[x, y] = c
        return out
    return paint


# name -> (painter, shading from top to bottom)
SKINS = {
    "temp": (_scales("3f82cf", "1c468f", "a6dbff"), .32),
    "temp_d": (_scales("25509f", "10265c", "6ca8ea"), .30),
    "temp_l": (_down("eef2f8", "a9bbd6", "ffffff"), .26),
    "temp_w": (_down("f3f6fb", "8fb0dc", "4f93dd"), .26),
    "temp_h": (_horn("e6b045", "93601c", "ffeaa6"), .30),
    "temp_f": (_scales("3f529c", "1d2858", "8aa8f4", "9ff6ff"), .24),
    "temp_fd": (_scales("2f3f82", "161f49", "6a88dc", "7feaff"), .22),
    "temp_fl": (_down("8394c8", "46568f", "d2f1ff"), .24),
    "temp_fw": (_down("4a5b9e", "202b5c", "a4f0ff"), .24),
    "temp_fh": (_horn("a9c6ea", "4a6aa4", "f0fdff"), .28),
    # What stands and falls on her summit.
    "temp_s": (_marble("cfccc4", "a3a3a3", "efece3", "85888b"), .34),
    "temp_g": (_turf("6f9b3c", "47702a", "9cc458"), .22),
    "temp_c": (_patina("4fa58c", "2c6f62", "8fd6bb", "d98a55"), .28),
}

# The feathers of a picture, sixteen texels each: a flight feather, one of the arm, one that covers the roots of the
# others from above and one from below, one of the crest and the tail. Colours: root, middle, band, tip, shaft, rim.
PRIMARY, SECONDARY, COVER, CREST = range(4)
PLUMES = {
    "plume": (("2f66bb", "4a90dd", "143070", "f4f8ff", "ffe9ad", "9fd6ff"),
              ("3a7ccc", "68abe8", "2c5fae", "eaf4ff", "ffe9ad", "bfe4ff"),
              ("1f4590", "3873c4", "17346f", "8fc8f6", "cfe8ff", "7fbef2"),
              ("ffffff", "e2ecf9", "efbf55", "3f86d6", "ffdf8e", "ffffff")),
    "plume_f": (("33428a", "4a5fb4", "1b2552", "8ceeff", "e2fcff", "7c9ef0"),
                ("3a4a92", "5569c0", "202b5e", "74d4fa", "d0f8ff", "6c8ae0"),
                ("2a3772", "40529f", "1a2450", "6394e4", "a2e4ff", "587ac8"),
                ("2b3768", "4b63a8", "8ff3ff", "f0ffff", "ffffff", "8ff3ff")),
}
# The light one that covers the roots from below stands in the second half of its row.
PALE = {"plume": ("dfe9f6", "f4f8ff", "b4c8e6", "ffffff", "ffffff", "ffffff"),
        "plume_f": ("5a6aa4", "7f92cc", "3a4880", "b4e8fb", "e2fcff", "98bcf0")}


def _feather(colours, long, rng):
    """One feather that lies along the row, its root at the left: colours of the texels that belong to it."""
    root, middle, band, tip, shaft, rim = map(_rgb, colours)
    slits = [(rng.uniform(.3, .92), rng.choice((-1, 1))) for _ in range(5)]
    out = {}
    for x in range(long):
        t = (x + .5) / long
        # Narrow at the quill, full in the middle, round at the tip.
        half = min(.55 + 3 * t, 1) if t < .84 else math.sqrt(max(0, 1 - ((t - .84) / .165) ** 2))
        for y in range(16):
            c = (y - 7.5) / 8
            if abs(c) > half * .97:
                continue
            # Where the vane has split, one looks through.
            if any(side * c > .35 and abs(t - s + .10 * abs(c)) < .011 for s, side in slits):
                continue
            col = _mix(root, middle, min(1, t * 1.7))
            if t > .70:
                col = _mix(col, band, min(1, (t - .70) / .05))
            if t > .80:
                col = _mix(col, tip, min(1, (t - .80) / .05))
            barb = int(x * 64 / long * .5 + abs(y - 7.5) * .9)
            col = _mix(col, (0, 0, 0), .13 if barb % 2 else 0)
            if half * .97 - abs(c) < .14:
                col = _mix(col, rim, .55)
            if abs(y - 7.5) < 1 and t < .93:
                col = _mix(col, shaft, .85)
            out[x, y] = tuple(max(0, min(255, int(v))) for v in col) + (255,)
    return out


def plumes():
    """The pictures of the feathers: lying, and the same upright with the tip on top."""
    for name, rows in PLUMES.items():
        rng = random.Random(77)
        tile = Image.new("RGBA", (SIZE, SIZE))
        for row, colours in enumerate(rows):
            halves = [(colours, 0, SIZE)] if row != COVER else [(colours, 0, 32), (PALE[name], 32, 32)]
            for some, at, long in halves:
                for (x, y), c in _feather(some, long, rng).items():
                    tile.putpixel((at + x, 16 * row + y), c)
        tile.save(os.path.join(PACK, "textures", "item", "legendy", "r_temp_" + name + ".png"))
        tile.transpose(Image.Transpose.ROTATE_90).save(
            os.path.join(PACK, "textures", "item", "legendy", "r_temp_" + name + "_v.png"))


class Bird(Giant):
    """A giant with feathers: sheets without thickness, so that each costs two faces and not six."""

    fury = False

    def sheet(self, bone, texture, lo, hi, faces, turn=None, glow=False):
        e = {"from": [round(v + 8, 3) for v in lo], "to": [round(v + 8, 3) for v in hi],
             "faces": {side: {"uv": [round(v, 3) for v in uv], "texture": "#" + texture} for side, uv in faces.items()}}
        assert min(e["from"]) >= -16 and max(e["to"]) <= 32, (bone, e)
        if turn:
            axis, angle, at = turn
            e["rotation"] = {"origin": [round(v + 8, 3) for v in at], "axis": axis, "angle": angle}
        if glow:
            e["light_emission"] = 15
        self.boxes[bone].append(e)

    def flight(self, bone, kind, x, y, z, wide, long, angle=0, pale=False):
        """A feather of a wing on both sides: its root at (x, y, z), it trails to -z and turns to -y by the angle."""
        # No model reaches farther from its joint.
        long = min(long, 24 + z)
        for side, s in (("_r", 1), ("_l", -1)):
            v = 4 * kind
            u0, u1 = (8, 16) if pale else (0, 8) if kind == COVER else (0, 16)
            self.sheet(bone + side, "temp_plume" + "_f" * self.fury,
                       (s * x, y - wide / 2, z - long), (s * x, y + wide / 2, z),
                       {"east": (u0, v, u1, v + 4), "west": (u1, v, u0, v + 4)},
                       ("x", -angle, (s * x, y, z)) if angle else None)
            if self.fury and kind == PRIMARY:
                # The shaft of a flight feather is lightning.
                self.sheet(bone + side, "glow_i", (s * x + .06 * s, y - .35, z - long * .92), (s * x + .06 * s, y + .35, z),
                           {"east": (0, 0, 16, 1), "west": (0, 0, 16, 1)},
                           ("x", -angle, (s * x, y, z)) if angle else None, True)

    def fan(self, bone, kind, x, y, z, wide, long, angle=0, up=True):
        """A feather that stands up from (x, y, z) and faces the front, or lies flat and trails to -z."""
        u = 4 * kind
        # Turned a quarter, the first row of the picture is the last column.
        turn = ("z" if up else "y", angle, (x, y, z)) if angle else None
        texture = "temp_plume" + "_f" * self.fury + "_v"
        if up:
            self.sheet(bone, texture, (x - wide / 2, y, z), (x + wide / 2, y + long, z),
                       {"south": (u, 0, u + 4, 16), "north": (u + 4, 0, u, 16)}, turn)
        else:
            self.sheet(bone, texture, (x - wide / 2, y, z - long), (x + wide / 2, y, z),
                       {"up": (u, 0, u + 4, 16), "down": (u, 16, u + 4, 0)}, turn)


def draw(fury):
    k = Bird(SCALE)
    k.fury = fury
    b, m, p = k.b, k.m, k.p
    if fury:
        k.swap = FURY
    eye = "glow_i" if fury else "fire"
    k.bone("hips", None, 0, 0, 0)
    k.bone("chest", "hips", 0, 2, 27)
    for i in range(6):
        k.bone("neck%d" % (i + 1), "neck%d" % i if i else "chest", 0, 0 if i else 6, 8.5 if i else 9)
    k.bone("head", "neck6", 0, 0, 8.5)
    k.bone("jaw", "head", 0, -2, 3)
    k.bone("crest", "head", 0, 7.6, -1)
    k.pair("antler", "head", 4, 7.4, .5)
    k.pair("upper", "chest", 8.5, 5, 0)
    k.pair("lower", "upper", 0, -21, 0)
    k.pair("paw", "lower", 0, -23, 0)
    k.pair("quill", "lower", 0, -23, 0)
    k.pair("tip", "quill", 0, -15, 0)
    k.bone("tail1", "hips", 0, 1, -12)
    k.bone("tail2", "tail1", 0, 0, -17)
    k.bone("tail3", "tail2", 0, 0, -17)
    k.bone("fan", "tail3", 0, 0, -15)
    k.pair("thigh", "hips", 7, -1, -4)
    k.pair("shin", "thigh", 1, -14, 0)
    k.pair("foot", "shin", 0, -14, 0)

    # hips: slender, a ridge of feathers along the spine
    b("hips", "temp", -7.5, -7, -13, 15, 14, 30)
    b("hips", "temp_d", -5.8, 6.2, -13, 11.6, 2.4, 30)
    b("hips", "temp_l", -5.4, -8.4, -11, 10.8, 2.6, 27)
    for i in range(5):
        b("hips", "temp_w", -2, 7.6, -12.6 + i * 5.6, 4, 5.2, 3.4, ("x", -45))

    # chest: deep like an eagle's, white in front, a ruff where the neck begins
    b("chest", "temp", -9.5, -9, -13, 19, 18, 23)
    b("chest", "temp_d", -7.4, 8.2, -13, 14.8, 2.8, 21)
    b("chest", "temp_l", -7.6, -11.6, -9, 15.2, 4, 17)
    b("chest", "temp_l", -8, -9.6, 7, 16, 13.6, 5)
    b("chest", "temp_l", -6, -11.4, 6, 12, 6, 6.8, ("x", 22.5))
    for i in range(4):
        b("chest", "temp_w", -2.2, 10, -12.4 + i * 5, 4.4, 5.6, 3.6, ("x", -45))
    m("chest", "temp", 7.6, 1, -8, 4.4, 8, 14, ("z", -22.5))
    for i, (x, y, a) in enumerate(((3.4, 7.4, -22.5), (6.6, 3.4, -45), (7.4, -1.6, -45))):
        m("chest", "temp_w", x, y, 7.4, 5, 7, 3, ("z", a))
    b("chest", "temp_w", -2.8, 8.2, 7.6, 5.6, 6.4, 3)
    b("chest", "gold", -3, -5.4, 11.4, 6, 6, 1.2, ("z", 45))
    b("chest", eye, -1.9, -4.3, 12, 3.8, 3.8, 1.4, ("z", 45))
    if fury:
        for i in range(4):
            m("chest", "glow_i", 9.45, -6 + i * 3.6, -10 + i * 5, .35, 1, 5.5, ("x", 22.5))
            m("hips", "glow_i", 7.45, -4 + i * 2.4, -10 + i * 6, .35, 1, 5.5, ("x", -22.5))

    # neck: long like a swan's, white below, tufts that stand off to both sides
    for i in range(6):
        n = "neck%d" % (i + 1)
        w, h = 13.4 - i * .95, 13 - i * .85
        b(n, "temp", -w / 2, -h / 2, -2.2, w, h, 12)
        b(n, "temp_d", -w / 2 + 1.5, h / 2 - .7, -2, w - 3, 1.9, 11.4)
        b(n, "temp_l", -w / 2 + 1.4, -h / 2 - 1.2, -1.8, w - 2.8, 2.6, 11)
        for j in range(2):
            b(n, "temp_w", -1.8, h / 2 - .2, .2 + j * 4.3, 3.6, 5 - i * .35, 2.8, ("x", -45))
            m(n, "temp_w", w / 2 - 1.9, -1.6 + j * 2.4, -1.6 + j * 3.8, 1.6, 4.8 - i * .2, 7.4, ("y", -22.5))
        if fury and i % 2 == 0:
            m(n, "glow_i", w / 2 - .1, -4, 1, .35, 1, 5, ("x", 22.5))

    # head: an eagle's as much as a dragon's: a hooked beak, white cheeks, a heavy brow over the eyes
    b("head", "temp", -6, -2.4, -5, 12, 10, 13.4)
    b("head", "temp_d", -5, 7, -4.8, 10, 2.2, 12)
    b("head", "temp", -4.4, -1.8, 8, 8.8, 7.4, 5)
    b("head", "temp_d", -3, 5.2, 7.6, 6, 1.7, 5)
    b("head", "temp_h", -3.7, -1.5, 12.6, 7.4, 6, 5.6)
    b("head", "temp_h", -2.9, -1.4, 18, 5.8, 5, 3.8)
    b("head", "temp_h", -2, -3.6, 21.2, 4, 6, 2.2)
    b("head", "temp_h", -1.3, -5.8, 22, 2.6, 3.4, 1.7)
    b("head", "temp_h", -1.1, 4.1, 12, 2.2, 1.6, 7.6)
    m("head", "black", 3.05, 1.6, 14, .9, 1.4, 2.4)
    m("head", "temp_l", 5.2, -3, -3.6, 1.7, 7, 11)
    m("head", "temp_l", 3.8, -2.6, 7, 1.3, 4, 5.6)
    for y, z, l, a in ((3.2, -9.6, 8.6, -22.5), (-.4, -11.4, 10, -22.5), (-3.6, -8.6, 8, -45)):
        m("head", "temp_w", 6, y, z, 1.6, 3.6, l, ("y", a))
    m("head", "black", 3.9, 1.9, 5, 3.1, 4, 4.4)
    m("head", eye, 4.4, 2.5, 6, 3, 2.8, 3.7)
    m("head", "black", 5.4, 2.4, 9.35, .8, 3, .5)
    m("head", "black", 7.05, 2.4, 7.6, .5, 3, .9)
    m("head", "temp_d", 2.2, 5.3, 1.4, 6.4, 2.6, 10, ("z", -22.5))
    m("head", "temp_h", 5.6, 6.6, 7.4, 2, 1.6, 5, ("x", -22.5))
    b("head", "mouth", -3.4, -2.2, 2, 6.8, .8, 16)
    for i in range(4):
        m("head", "temp_h", 2.9 - i * .15, -3.4, 9.4 + i * 2.7, .9, 1.8, 1.1)

    # the crest stands up behind the brow and faces whoever she looks at; it lies back when she is calm
    for x, l, a in ((0, 17, 0), (1.5, 16, -22.5), (-1.5, 16, 22.5), (2.8, 13, -45), (-2.8, 13, 45)):
        k.fan("crest", CREST, x, 0, -.3 * abs(x), 5.4, l, a)
    for x, a in ((.8, -22.5), (-.8, 22.5), (2.4, -45), (-2.4, 45), (0, 0)):
        k.fan("crest", SECONDARY, x, 0, .5 - .2 * abs(x), 4.4, 9, a)

    # antlers: they branch like lightning does
    horn = "glow_i" if fury else "temp_h"
    p("antler", horn, -1.4, -1, -1.4, 2.8, 8.4, 2.8)
    p("antler", horn, -1.15, 6.2, -1.15, 2.3, 8, 2.3, ("z", -45, (0, 7, 0)))
    p("antler", horn, 3.9, 11.4, -1, 2, 8.4, 2)
    p("antler", horn, 4, 18.6, -.8, 1.6, 4.6, 1.6, ("z", -22.5, (4.8, 19, 0)))
    p("antler", horn, -.9, 4.2, -.9, 1.8, 7, 1.8, ("x", 45, (0, 5, 0)))
    p("antler", horn, 4.1, 11.8, -.8, 1.6, 6, 1.6, ("z", -45, (4.9, 12.4, 0)))
    p("antler", horn, 4.2, 15, -.7, 1.4, 5, 1.4, ("x", 45, (4.9, 15.4, 0)))

    # jaw: the lower half of the beak and a beard of feathers
    b("jaw", "temp", -4.6, -3.4, -4, 9.2, 3.8, 11.4)
    b("jaw", "temp_h", -3.2, -2.6, 7, 6.4, 2.6, 7.6)
    b("jaw", "temp_h", -2.2, -2.2, 14.2, 4.4, 2.2, 4)
    b("jaw", "temp_l", -3.6, -4.6, -3, 7.2, 2, 9)
    b("jaw", "mouth", -3, -.1, 0, 6, .6, 15)
    b("jaw", "mouth", -1.5, .4, 2, 3, .9, 10)
    for i, (z, h) in enumerate(((6, 6), (3, 7.4), (0, 6.4))):
        b("jaw", "temp_w", -1.6, -3.6 - h, z - 1, 3.2, h, 2.6, ("x", -22.5))

    # wings, the arm along -y: long feathers trail behind (-z), short ones hide their roots, blue above and white below
    p("upper", "temp", -4.4, -20, -4.4, 8.8, 25, 9)
    p("upper", "temp_d", 2.6, -18, -3.8, 2.8, 21, 7.8)
    p("upper", "temp_l", -4.9, -16, -2.6, 1.4, 15, 6)
    p("lower", "temp", -3.4, -22, -3.2, 6.8, 25, 6.8)
    p("lower", "temp_d", 1.9, -20, -2.7, 2.3, 20, 5.6)
    p("lower", "temp_h", -1.6, -1.6, -6.6, 3.2, 4, 7, ("x", 22.5))
    p("quill", "temp", -2.4, -14.6, -2, 4.8, 17, 4.6)
    p("tip", "temp_d", -1.5, -12, -1.3, 3, 14, 3)
    for part, flights in (
            ("upper", ((SECONDARY, -1.5, 14, 0), (SECONDARY, -6.6, 17, 0), (SECONDARY, -11.6, 19.4, 0), (SECONDARY, -16.6, 21, 0))),
            ("lower", tuple((SECONDARY, 0 - i * 5, 21.6 + .5 * i, 0) for i in range(5))),
            ("quill", ((PRIMARY, -.6, 24, 0), (PRIMARY, -4.8, 24, 22.5), (PRIMARY, -9.4, 24, 22.5))),
            ("tip", ((PRIMARY, 1.4, 24, 22.5), (PRIMARY, -2.8, 24, 45), (PRIMARY, -7, 23, 45), (PRIMARY, -11.2, 20, 45)))):
        for i, (kind, y, long, angle) in enumerate(flights):
            x = -.4 + i % 3 * .3
            k.flight(part, kind, x, y, -.6, 6.4, long, angle)
            k.flight(part, COVER, x + 1.3, y, .6, 6.2, long * .52, angle)
            k.flight(part, COVER, x - 1.3, y, .6, 6.2, long * .46, angle, True)

    # the hands of the wings: she stands on their knuckles, three claws ahead and a thumb
    p("paw", "temp", -5, -4.6, -5, 10, 7.4, 10)
    p("paw", "temp_d", -3.8, 2, -4, 7.6, 2.4, 8)
    p("paw", "temp_w", -4.4, 1, -7.4, 8.8, 3.6, 5, ("x", 22.5))
    for i in range(3):
        x, z = -5 + i * 3.5, 3.8 + (i == 1) * 1.6
        p("paw", "temp_h", x, -4.8, z, 3, 4.4, 5.6)
        p("paw", "temp_h", x + .4, -4.9, z + 5, 2.2, 3.2, 4)
        p("paw", "black", x + .7, -5, z + 8.4, 1.6, 2.2, 3)
    p("paw", "temp_h", -7.6, -4.4, -2.4, 3.4, 3.2, 4.4, ("y", 22.5))
    p("paw", "black", -8.6, -4.6, 1, 1.8, 2, 4, ("y", 22.5))
    if fury:
        p("lower", "glow_i", 4.15, -14, -1, .35, 8, 1, ("x", 22.5))
        p("upper", "glow_i", 5.35, -12, -1, .35, 8, 1, ("x", -22.5))
        p("paw", "glow_i", -1, 4.35, -3, 2, .35, 6)

    # tail: it ends in a fan
    for i, (w, l) in enumerate(((11, 19), (7.6, 19), (5, 17))):
        n = "tail%d" % (i + 1)
        b(n, "temp", -w / 2, -w / 2, -l + 2, w, w, l)
        b(n, "temp_d", -w / 2 + 1, w / 2 - .7, -l + 2, w - 2, 1.8, l)
        b(n, "temp_l", -w / 2 + 1, -w / 2 - 1, -l + 2, w - 2, 1.8, l)
        for j in range(2):
            b(n, "temp_w", -1.6, w / 2, -l + 5 + j * 8, 3.2, 4.6 - i * .6, 2.8, ("x", -45))
    for i, (a, l) in enumerate(((0, 24), (22.5, 24), (-22.5, 24), (45, 22), (-45, 22))):
        k.fan("fan", CREST if i % 2 == 0 else PRIMARY, 0, .3 - .16 * i, 2, 7, l, a, up=False)
        k.fan("fan", SECONDARY, 0, .8 + .1 * i, 3, 5.4, l * .55, a, up=False)

    # hind legs: feathered like an eagle's, talons on the rim
    p("thigh", "temp", -4.4, -12, -5.4, 9, 16, 12)
    p("thigh", "temp_w", -3.6, -15, -4.4, 7.6, 6, 9.4)
    p("shin", "temp_h", -2.3, -13.4, -2.2, 4.6, 14, 4.8)
    p("shin", "temp_w", -3, -5, -3.4, 6, 6.6, 7.2)
    p("foot", "temp_h", -3, -4.2, -3, 6, 4.4, 6)
    for i in range(3):
        p("foot", "temp_h", -4.6 + i * 3.2, -4.4, 2.4, 2.6, 3, 6.4)
        p("foot", "black", -4.2 + i * 3.2, -5, 8, 1.8, 3, 3.4)
    p("foot", "temp_h", -1.4, -4.4, -7, 2.8, 2.8, 4.6)
    p("foot", "black", -1, -5, -10, 2, 2.6, 3.4)
    return k


def props():
    """What falls on the summit and rises out of it. The plugin gives each its size (VeyraProps)."""
    k = Bird(1)
    b = k.b
    for name in ("rock", "stone", "mast", "mast_on", "quill"):
        k.bone(name, None, 0, 0, 0)

    # Two rocks to hide behind, torn off other islands: grass on top, the marble of an old temple in them.
    y = FOOT
    for bone, boxes in (
            ("rock", ((-15, 0, -12, 30, 33, 25, None), (-18, 0, -11, 33, 22, 24, ("y", 22.5)),
                      (-13, 0, -16, 28, 27, 30, ("y", -22.5)), (-11, 25, -10, 23, 9, 20, ("z", 22.5)),
                      (-19, 0, -6, 12, 13, 17, ("y", 45)), (8, 0, -13, 12, 10, 15, ("y", 45)))),
            ("stone", ((-16, 0, -11, 31, 27, 23, None), (-14, 0, -15, 27, 31, 28, ("y", 22.5)),
                       (-19, 0, -10, 34, 18, 22, ("y", -22.5)), (-6, 22, -10, 18, 12, 19, ("z", -22.5)),
                       (6, 0, 0, 14, 12, 13, ("y", 45)), (-18, 0, -14, 13, 9, 13, ("y", 22.5))))):
        for x, up, z, w, h, d, turn in boxes:
            b(bone, "temp_s", x, y + up - 1, z, w, h, d, turn)
    b("rock", "temp_g", -12.4, y + 32, -11, 25, 3.4, 22, ("z", 22.5))
    b("rock", "temp_g", -16.4, y + 30.6, -13, 32, 3, 27)
    b("rock", "temp_g", -17, y + 20.4, -8, 9, 2.6, 19, ("y", 22.5))
    b("rock", "temp_g", -13.6, y + 25.6, -17, 16, 2.4, 14, ("y", -22.5))
    b("stone", "temp_g", -8, y + 32, -11, 20, 3.4, 21, ("z", -22.5))
    b("stone", "temp_g", -15, y + 28.6, -16, 28, 3, 30, ("y", 22.5))
    b("stone", "temp_g", -16.8, y + 25, -11.8, 17, 2.6, 24.6)
    b("stone", "temp_g", 5.4, y + 10.4, -.6, 15, 2, 14, ("y", 45))
    # A mast that is to catch the lightning: a pole of gold in rings of copper, claws on top round a ball of crystal.
    for bone, on in (("mast", False), ("mast_on", True)):
        for w, up, h, turn in ((20, 0, 3, None), (18, 0, 3.4, ("y", 45)), (14, 3, 2.6, None), (9, 5.6, 3, ("y", 45))):
            b(bone, "temp_c", -w / 2, y + up - .5, -w / 2, w, h, w, turn)
        b(bone, "bolt" if on else "temp_h", -1.5, y + 7, -1.5, 3, 22, 3)
        for i in range(4):
            w = 9.4 - i * 1.2
            for turn in (None, ("y", 45)):
                b(bone, "temp_c", -w / 2, y + 10 + i * 4.6, -w / 2, w, 1.9, w, turn)
            if on:
                b(bone, "glow_i", -w / 2 - .3, y + 10.6 + i * 4.6, -w / 2 - .3, w + .6, .7, w + .6)
        b(bone, "temp_h", -3.2, y + 28, -3.2, 6.4, 1.8, 6.4)
        b(bone, "glow_i" if on else "temp_d", -2.6, y + 31, -2.6, 5.2, 5.2, 5.2, ("y", 45))
        b(bone, "glow_i" if on else "temp_d", -2.5, y + 31.1, -2.5, 5, 5, 5, ("x", 45))
        for x, z, turn in ((3.4, -1, ("z", -22.5)), (-5.2, -1, ("z", 22.5)), (-1, 3.4, ("x", 22.5)), (-1, -5.2, ("x", -22.5))):
            b(bone, "temp_h", x, y + 29, z, 1.8, 9.6, 2, turn)

    # One of her feathers as it sticks in the floor: a shaft like a spear, its middle in the middle of the model.
    b("quill", "temp_h", -.8, -20, -.8, 1.6, 26, 1.6)
    b("quill", "temp_h", -1.5, -21, -1.5, 3, 4.6, 3, ("y", 45))
    b("quill", "black", -.9, -23.6, -.9, 1.8, 3.4, 1.8, ("y", 45))
    for i in range(2):
        side = {"south": (0, 0, 4, 16), "north": (4, 0, 0, 16)} if i == 0 else {"east": (0, 0, 4, 16), "west": (4, 0, 0, 16)}
        w, d = (4.6, 0) if i == 0 else (0, 4.6)
        k.sheet("quill", "temp_plume_v", (-w, -13, -d), (w, 23.6, d), side)
    k.write("summit", table=False)


def build():
    skins(SKINS, 1000)
    plumes()
    draw(True).write(KEY + "_fury")
    draw(False).write(KEY)
    os.remove(os.path.join(legendy_rigs.TABLES, KEY + "_fury.txt"))
    props()


if __name__ == "__main__":
    build()
