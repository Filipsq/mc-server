"""Skeld as big as he should be: the dragon who climbs out of the abyss at the edge of his lair (see Wilds.LAIR).

He is five times the size of a man at the head alone, so he has skins of his own, 64 x 64 texels with two texels to a
unit; the 16 x 16 tiles of legendy_rigs.py would show as blocks on him. The party sees him from the front and from
below, and hits his head and his front paws, so the detail sits there. His hind half is plain: it hangs in the abyss
and shows only when he flies.

    python3 legendy_lair.py            draws only him and what stands in his lair
"""

import math
import os
import random

from PIL import Image

import legendy_rigs
from legendy_rigs import MATERIALS, PACK, Rig, _json, _mix, _rgb, shaded

KEY = "wyrm"
SIZE = 64
# Texels of a skin to one unit of the model.
FINE = 2

FURY = {"wyrm": "wyrm_f", "wyrm_d": "wyrm_fd", "wyrm_w": "wyrm_fw", "wyrm_i": "glow_i", "wyrm_b": "wyrm_fb",
        "wyrm_l": "wyrm_fl"}


def _noise(rng, size, step):
    """Soft clouds that go round the edges of the tile, 0 to 1."""
    n = size // step
    grid = [[rng.random() for _ in range(n)] for _ in range(n)]

    def at(x, y):
        u, v = x / step, y / step
        i, j = int(u), int(v)
        a, b = u - i, v - j
        a, b = a * a * (3 - 2 * a), b * b * (3 - 2 * b)
        g = lambda p, q: grid[q % n][p % n]
        return (g(i, j) * (1 - a) + g(i + 1, j) * a) * (1 - b) + (g(i, j + 1) * (1 - a) + g(i + 1, j + 1) * a) * b
    return at


def _scales(base, dark, edge, glow=None, wide=8, high=6):
    """Rows of overlapping scales, each with a tone of its own, a lit rim on top and a shadow under it."""
    def paint(rng):
        cloud = _noise(rng, SIZE, 16)
        tone = {}
        out = {}
        for y in range(SIZE):
            for x in range(SIZE):
                best = None
                # A scale of the row above lies over the one below it.
                for row in range(y // high - 1, y // high + 1):
                    shift = wide // 2 * (row % 2)
                    col = (x + shift) // wide
                    u = (x + shift) % wide - (wide - 1) / 2
                    v = y - row * high
                    reach = high * 1.55 * math.sqrt(max(0, 1 - (u / (wide / 2 + .2)) ** 2))
                    if 0 <= v <= reach:
                        best = (row % (SIZE // high + 1), col % (SIZE // wide), u, v, reach)
                        break
                c = _mix(_rgb(base), _rgb(dark), .55 * cloud(x, y))
                if best:
                    row, col, u, v, reach = best
                    t = tone.setdefault((row, col), rng.random())
                    c = _mix(c, _rgb(dark), .35 * t)
                    if reach - v < 1.1:
                        c = _mix(c, _rgb(dark), .75)
                    elif reach - v < 2.3:
                        c = _mix(c, _rgb(edge), .55 - .25 * t)
                    elif abs(u) < .6 and v > 2:
                        c = _mix(c, _rgb(edge), .18)
                    if glow and t > .8 and reach - v < 1.1:
                        c = _mix(c, _rgb(glow), .95)
                else:
                    c = _mix(c, _rgb(dark), .8)
                out[x, y] = c
        return out
    return paint


def _belly(base, dark, light):
    """Broad plates across the throat and the chest."""
    def paint(rng):
        cloud = _noise(rng, SIZE, 8)
        out = {}
        for y in range(SIZE):
            for x in range(SIZE):
                v = (y + 1.5 * math.sin(x * math.pi / 32)) % 10
                c = _mix(_rgb(base), _rgb(dark), .45 * cloud(x, y) + .1 * rng.random())
                if v < 1.2:
                    c = _mix(c, _rgb(dark), .8)
                elif v < 2.6:
                    c = _mix(c, _rgb(light), .6)
                elif (x * 7 + int(y / 10) * 13) % 23 == 0:
                    c = _mix(c, _rgb(dark), .3)
                out[x, y] = c
        return out
    return paint


def _web(base, dark, vein):
    """The skin of a wing: thin and torn at its edge, with branching veins."""
    def paint(rng):
        cloud = _noise(rng, SIZE, 16)
        fine = _noise(rng, SIZE, 4)
        out = {(x, y): _mix(_rgb(base), _rgb(dark), .8 * cloud(x, y) + .2 * fine(x, y))
               for y in range(SIZE) for x in range(SIZE)}
        for i in range(4):
            x, y = 6 + 16 * i, 0
            lean = rng.uniform(-.25, .25)
            branch = rng.randrange(18, 34)
            while y < SIZE:
                for dx, share in ((0, .75), (1, .3)):
                    p = (int(x + dx) % SIZE, y)
                    out[p] = _mix(out[p], _rgb(vein), share)
                if y > branch:
                    p = (int(x + (y - branch) * .6) % SIZE, y)
                    out[p] = _mix(out[p], _rgb(vein), .5)
                x += lean + rng.uniform(-.5, .5)
                y += 1
        return out
    return paint


def _horn(base, dark, light):
    """Horns and claws: rings that grew one after another."""
    def paint(rng):
        out = {}
        for y in range(SIZE):
            for x in range(SIZE):
                ring = (x + 2 * math.sin(y * .5)) % 9
                c = _mix(_rgb(base), _rgb(dark), .3 * rng.random() + .25 * ((x * 5 + y) % 7 == 0))
                if ring < 1.2:
                    c = _mix(c, _rgb(dark), .7)
                elif ring < 2.4:
                    c = _mix(c, _rgb(light), .5)
                out[x, y] = c
        return out
    return paint


def _ice(base, dark, light):
    """Old ice: broad facets, thin cracks and a few bright glints."""
    def paint(rng):
        points = [(rng.uniform(0, SIZE), rng.uniform(0, SIZE), rng.random()) for _ in range(26)]
        out = {}
        for y in range(SIZE):
            for x in range(SIZE):
                near = sorted((min(abs(x - a), SIZE - abs(x - a)) + min(abs(y - b), SIZE - abs(y - b)) * .7, t)
                              for a, b, t in points)
                c = _mix(_rgb(base), _rgb(light if near[0][1] > .5 else dark), abs(near[0][1] - .5) * 1.1)
                if near[1][0] - near[0][0] < 1:
                    c = _mix(c, _rgb(light), .7)
                out[x, y] = c
        return out
    return paint


def _drift(base, dark, light):
    """Heaped snow: round lumps, blue where they turn away from the light."""
    def paint(rng):
        big, small = _noise(rng, SIZE, 16), _noise(rng, SIZE, 8)
        lump = lambda x, y: .65 * big(x % SIZE, y % SIZE) + .35 * small(x % SIZE, y % SIZE)
        out = {}
        for y in range(SIZE):
            for x in range(SIZE):
                # Light from above: a lump is bright where it rises towards the top.
                slope = (lump(x, y + 2) - lump(x, y - 2)) * 2.6
                c = _mix(_rgb(base), _rgb(light if slope > 0 else dark), min(1, abs(round(slope * 4) / 4)))
                if rng.random() < .04:
                    c = _mix(c, _rgb(light), .8)
                out[x, y] = c
        return out
    return paint


# name -> (painter, shading from top to bottom)
SKINS = {
    "wyrm": (_scales("4683c8", "1e4078", "a4d6f8"), .34),
    "wyrm_d": (_scales("2c5594", "122750", "6ea6dc"), .30),
    "wyrm_l": (_scales("86bbe2", "5a92c6", "d6f0fc"), .30),
    "wyrm_b": (_belly("bcd6e6", "7296b2", "eefaff"), .30),
    "wyrm_w": (_web("5aa2cc", "2c6494", "c2ecfc"), .20),
    "wyrm_h": (_horn("ddd6c4", "8d8470", "fbf7ec"), .30),
    "wyrm_i": (_ice("93d6ee", "5fb0d8", "f2fdff"), .20),
    "wyrm_s": (_drift("dfeaf6", "9db9dc", "ffffff"), .24),
    # Wings of the Blizzard: a storm-grey hide with light between the scales.
    "wyrm_f": (_scales("33405f", "141b2e", "6f86b4", "7ff0ff"), .30),
    "wyrm_fd": (_scales("20293f", "0b101d", "485a80", "4fd0f4"), .28),
    "wyrm_fl": (_scales("5f7aa0", "35486c", "a8e4f8", "9ff6ff"), .28),
    "wyrm_fb": (_belly("7f9bb4", "3e556e", "c4f4ff"), .30),
    "wyrm_fw": (_web("3a5484", "1d2c50", "86ecff"), .20),
}


def skins():
    for index, (name, (paint, depth)) in enumerate(SKINS.items()):
        rng = random.Random(900 + index)
        colours = paint(rng)
        tile = Image.new("RGB", (SIZE, SIZE))
        for (x, y), c in colours.items():
            light = 1.12 - depth * (y / (SIZE - 1)) + (.10 if y < 2 else 0)
            tile.putpixel((x, y), tuple(max(0, min(255, int(v * light))) for v in c))
        tile.save(os.path.join(PACK, "textures", "item", "legendy", "r_" + name + ".png"))


class Giant(Rig):
    """A rig whose own skins are finer than one texel to a unit, and which leaves out faces nobody can see."""

    def b(self, bone, mat, x, y, z, w, h, d, r=None):
        mat = self.swap.get(mat, mat)
        if mat not in SKINS:
            super().b(bone, mat, x, y, z, w, h, d, r)
            return
        MATERIALS.setdefault(mat, (None, 0, False))
        super().b(bone, mat, x, y, z, w, h, d, r)
        k = FINE * 16 / SIZE
        faces = shaded(mat, w * k, h * k, d * k, self.count)
        self.boxes[bone][-1]["faces"] = faces

    def write(self, key, table=True):
        for boxes in self.boxes.values():
            hide(boxes)
        super().write(key, table)


SIDES = {"west": (0, 0), "east": (0, 1), "down": (1, 0), "up": (1, 1), "north": (2, 0), "south": (2, 1)}


def hide(boxes):
    """Leaves out faces that lie inside another box of the same bone."""
    for e in boxes:
        if "rotation" in e:
            continue
        for side, (axis, end) in SIDES.items():
            if len(e["faces"]) == 1:
                break
            at = e["to" if end else "from"][axis]
            for o in boxes:
                if o is e or "rotation" in o or not o["from"][axis] + .05 < at < o["to"][axis] - .05:
                    continue
                if all(o["from"][k] <= e["from"][k] and e["to"][k] <= o["to"][k] for k in range(3) if k != axis):
                    e["faces"].pop(side)
                    break


def draw(fury):
    k = Giant(5.4)
    b, m, p = k.b, k.m, k.p
    if fury:
        k.swap = FURY
    k.bone("hips", None, 0, -18, -52)
    k.bone("chest", "hips", 0, 2, 36)
    for i in range(5):
        k.bone("neck%d" % (i + 1), "neck%d" % i if i else "chest", 0, 0 if i else 5, 9 if i else 11)
    k.bone("head", "neck5", 0, 0, 9)
    k.bone("jaw", "head", 0, -2.4, 2)
    k.pair("horn", "head", 5, 8, -4)
    k.pair("horn2", "horn", 0, 0, 19)
    k.pair("wing", "chest", 9, 10, -4)
    k.pair("wing2", "wing", 23, 0, 0)
    k.pair("wing3", "wing2", 23, 0, 0)
    k.bone("tail1", "hips", 0, 1, -12)
    k.bone("tail2", "tail1", 0, 0, -20)
    k.bone("tail3", "tail2", 0, 0, -20)
    k.pair("thigh", "hips", 9, -2, -2)
    k.pair("shin", "thigh", 1, -15, 0)
    k.pair("foot", "shin", 0, -15, 0)
    k.pair("upper", "chest", 11, -3, 5)
    k.pair("lower", "upper", 1.5, -22, 0)
    k.pair("paw", "lower", 0, -22, 0)

    # hips: the long back half of the trunk, plain
    b("hips", "wyrm", -9, -9, -13, 18, 17, 34)
    b("hips", "wyrm_d", -6.5, 7, -13, 13, 3, 34)
    b("hips", "wyrm_b", -6.5, -10.6, -11, 13, 3, 31)
    for i in range(4):
        b("hips", "wyrm_h", -1.2, 9, -10 + i * 8, 2.4, 5.5, 4.4, ("x", -22.5))

    # chest: a barrel with a keel of pale plates, shoulders grown over with ice
    b("chest", "wyrm", -11, -11, -15, 22, 21, 26)
    b("chest", "wyrm", -9, -13, -11, 18, 4, 20)
    b("chest", "wyrm_d", -8.5, 9, -15, 17, 3, 25)
    b("chest", "wyrm", -8.5, -9, 10, 17, 17, 5)
    for i in range(5):
        w = 15 - abs(i - 1) * 1.6
        b("chest", "wyrm_b", -w / 2, 4.6 - i * 4.2, 13.8 - i * i * .55, w, 4, 3.4)
    b("chest", "wyrm_b", -6.4, -14.4, -10, 12.8, 3, 19)
    for i, h in enumerate((8, 9.5, 8.5)):
        b("chest", "wyrm_h", -1.4, 10.6, -13 + i * 8, 2.8, h, 5, ("x", -22.5))
    m("chest", "wyrm_d", 8, 4, -6, 5, 8, 14, ("z", -22.5))
    for x, y, z, w, h, a in ((8.4, 9, 2, 3.4, 9, -22.5), (11.4, 7, -3, 2.8, 7.5, -45), (6, 11, -4, 2.6, 6.5, -22.5),
                             (10.6, 8, 6.4, 2.2, 5, -45)):
        m("chest", "wyrm_i", x, y, z, w, h, w, ("z", a))
    if fury:
        for i in range(4):
            m("chest", "glow_i", 10.95, -7 + i * 4, -11 + i * 5, .35, 1, 5.5, ("x", 22.5))
        b("chest", "glow_i", -2.4, -4.4, 17, 4.8, 4.8, .8, ("z", 45))

    # neck: five links, each thinner than the last, spines along the top
    for i in range(5):
        n = "neck%d" % (i + 1)
        w, h = 15.4 - i * 1.3, 15 - i * 1.2
        b(n, "wyrm", -w / 2, -h / 2, -2.4, w, h, 13)
        b(n, "wyrm_d", -w / 2 + 1.6, h / 2 - .8, -2, w - 3.2, 2, 12)
        b(n, "wyrm_b", -w / 2 + 2, -h / 2 - 1.3, -1.6, w - 4, 2.6, 5.2)
        b(n, "wyrm_b", -w / 2 + 2.3, -h / 2 - 1, 4.2, w - 4.6, 2.4, 5)
        b(n, "wyrm_h", -1.1, h / 2 + .4, .6, 2.2, 6.4 - i * .5, 3.8, ("x", -22.5))
        m(n, "wyrm_h", w / 2 - 1.2, h / 2 - 3.6, 2.6, 4.2, 1.5, 1.8, ("y", 22.5))
        if i in (1, 3):
            m(n, "wyrm_i", w / 2 - 1.4, -1, 5, 3.4, 1.8, 2, ("y", 45))
        if fury:
            m(n, "glow_i", w / 2 - .1, -2.5, 1, .35, 1, 5, ("x", 22.5))

    # head: a long wedge under a heavy brow, narrow at the nose so that the eyes look ahead past it
    b("head", "wyrm", -7.4, -2.6, -5, 14.8, 10.6, 14)
    b("head", "wyrm", -4.4, -2.2, 8, 8.8, 7, 7.6)
    b("head", "wyrm", -3.8, -1.9, 15, 7.6, 5.9, 6.4)
    b("head", "wyrm_d", -3.3, -1.5, 20.6, 6.6, 5, 2.8)
    b("head", "wyrm_d", -6, 7.4, -4.4, 12, 2, 12)
    b("head", "wyrm_d", -3.4, 4.8, 7, 6.8, 1.8, 8.4)
    b("head", "wyrm_d", -2.5, 3.7, 14.6, 5, 1.5, 6.6)
    # pale lips
    m("head", "wyrm_l", 3.9, -2.7, 8.6, 1.2, 3, 6.6)
    m("head", "wyrm_l", 3.3, -2.5, 15, 1.2, 2.7, 6.4)
    b("head", "wyrm_l", -2.7, -2, 21.4, 5.4, 1.9, 2.4)
    m("head", "wyrm_l", 6.7, -2.8, -1, 1.5, 3.4, 9)
    # the crest runs from the nose to the crown
    b("head", "wyrm_h", -1.1, 4.2, 18.6, 2.2, 3.4, 2.8, ("x", -22.5))
    b("head", "wyrm_h", -1, 5.6, 13.6, 2, 3.4, 2.8, ("x", -22.5))
    b("head", "wyrm_h", -1.1, 7, 7.6, 2.2, 4.4, 3.2, ("x", -22.5))
    b("head", "wyrm_h", -1.3, 9, 1, 2.6, 6, 3.6, ("x", -45))
    # nostrils on top of the nose
    m("head", "wyrm", .8, 2.4, 19.8, 2.6, 1.9, 3.4, ("y", 22.5))
    m("head", "black", 2.2, 2.3, 22.3, 1.4, .8, .9)
    # eyes: they shine out of the corner between the skull and the snout, a slit in each
    m("head", "black", 4.2, 2.2, 6, 3.9, 4, 3.6)
    m("head", "glow_i", 4.7, 2.8, 6.8, 3.7, 2.8, 3.2)
    m("head", "black", 6, 2.7, 9.75, .9, 3, .5)
    m("head", "black", 8.15, 2.7, 7.8, .5, 3, .9)
    m("head", "wyrm_d", 2.6, 5.7, 1.4, 6.4, 2.8, 10.4, ("z", -22.5))
    m("head", "wyrm_d", 2.2, 5, 9.4, 4.4, 1.8, 3.6, ("z", -22.5))
    m("head", "wyrm_h", 6.6, 6, 8.6, 1.9, 1.9, 5, ("x", -22.5))
    # cheeks with a fan of spikes
    m("head", "wyrm", 6, -3.6, -5.6, 3, 7.6, 10)
    for y, z, l, a in ((3.4, -11.4, 9, -22.5), (.2, -13, 10.4, -22.5), (-3, -9.4, 7.6, -45)):
        m("head", "wyrm_h", 7.8, y, z, 1.8, 2, l, ("y", a))
    # what the horns grow from
    m("head", "wyrm_h", 3, 6.4, -6.6, 4.6, 4.4, 4.4, ("y", 45))
    # the mouth: dark, with teeth like swords and a light deep in the throat
    b("head", "mouth", -4, -2.9, 2, 8, 1, 19)
    b("head", "glow_i", -2.6, -3.2, -2.4, 5.2, 1.4, 3)
    for i in range(7):
        h = (2, 2.4, 2.8, 2.5, 3.2, 2.8, 4.6)[i]
        m("head", "wyrm_h", (3.8, 3.8, 3.8, 3.1, 3, 3, 2.7)[i], -2.2 - h, 7.4 + i * 2.2, 1.2, h, 1.3)
    m("head", "wyrm_h", .5, -4.4, 22, 1, 2.8, 1)

    # horns: each of two bones, so that they curl out and up over the crown
    p("horn", "wyrm_h", -2.3, -2.3, -2, 4.6, 4.6, 8)
    p("horn", "wyrm_h", -2, -2, 5.4, 4, 4, 8)
    p("horn", "wyrm_h", -1.7, -1.7, 13, 3.4, 3.4, 7.6)
    p("horn2", "wyrm_h", -1.5, -1.5, -1, 3, 3, 8)
    p("horn2", "wyrm_h", -1.1, -1.1, 6.6, 2.2, 2.2, 6.4)
    p("horn2", "wyrm_h", -.6, -.6, 12.6, 1.2, 1.2, 5)
    if fury:
        p("horn", "glow_i", -2.45, -.4, -1, 4.9, .8, 3)
        p("horn", "glow_i", -2.15, -.4, 7, 4.3, .8, 3)

    # jaw with a beard of icicles
    b("jaw", "wyrm", -5.4, -3.8, -3.6, 10.8, 4, 12.6)
    b("jaw", "wyrm", -4, -3.4, 8, 8, 3.4, 8)
    b("jaw", "wyrm_d", -3, -3.1, 15.4, 6, 3.3, 4)
    b("jaw", "wyrm_l", -4, -5, -2, 8, 2, 12)
    b("jaw", "wyrm_l", -3, -4.6, 9.4, 6, 1.8, 8)
    b("jaw", "mouth", -3.6, -.2, 0, 7.2, .7, 16)
    b("jaw", "mouth", -1.8, .3, 2, 3.6, 1, 12)
    for i in range(6):
        h = (2, 2.2, 2.6, 2.3, 2.6, 3.8)[i]
        m("jaw", "wyrm_h", (3.6, 3.6, 2.9, 2.8, 2.7, 2.2)[i], -.4, 6.4 + i * 2.2, 1.1, h, 1.1)
    m("jaw", "wyrm_h", .5, -.2, 18.2, 1, 2.4, 1)
    m("jaw", "wyrm_h", 4.6, -3.6, -8, 1.9, 2, 8, ("y", -22.5))
    for x, z, h in ((-2.6, 13, 4.4), (1.2, 14.4, 6), (-.8, 11, 7.4), (-2.8, 7.6, 5), (2, 8.4, 5.6), (.2, 4, 4.6)):
        b("jaw", "wyrm_i", x, -4.4 - h, z, 1.5, h, 1.5)

    # wings lie flat when they are spread: the arm runs along +x, the skin trails behind (-z)
    p("wing", "wyrm_d", -2, -2.6, -2.6, 25, 5, 5.2)
    p("wing", "wyrm", 0, 2, -1.8, 22, 1.6, 3.8)
    for i, d in enumerate((17, 19.4, 21)):
        p("wing", "wyrm_w", 1 + i * 7.4, -.4, -1.4 - d, 7.4, .8, d)
    p("wing", "wyrm_d", 21.4, -1.2, -23, 1.9, 2.2, 21.4)
    p("wing2", "wyrm_d", -1.6, -2, -2.2, 24.8, 4, 4.4)
    p("wing2", "wyrm_h", -1.6, 1, -.6, 2.6, 2.6, 9, ("x", -22.5))
    for i, d in enumerate((21.4, 20.8, 19.4)):
        p("wing2", "wyrm_w", .8 + i * 7.4, -.36, -1.2 - d, 7.4, .72, d)
    p("wing2", "wyrm_d", 10.6, -.9, -22.6, 1.5, 1.8, 21)
    p("wing2", "wyrm_d", 21.6, -.9, -20.8, 1.5, 1.8, 19)
    p("wing3", "wyrm_d", -1, -1.5, -1.6, 17, 3, 3.2)
    p("wing3", "wyrm_d", 15, -1, -1.1, 8.8, 2, 2.2)
    for i, d in enumerate((18.4, 14.6, 9)):
        p("wing3", "wyrm_w", .6 + i * 7.2, -.32, -.9 - d, 7.2, .64, d)
    p("wing3", "wyrm_d", 9.6, -.7, -14.4, 1.2, 1.4, 14)

    # tail
    for i, (w, l) in enumerate(((13, 22), (9, 22), (5.6, 21))):
        n = "tail%d" % (i + 1)
        b(n, "wyrm", -w / 2, -w / 2, -l + 2, w, w, l)
        b(n, "wyrm_d", -w / 2 + 1.2, w / 2 - .8, -l + 2, w - 2.4, 1.8, l)
        for j in range(2):
            b(n, "wyrm_h", -1, w / 2 + .4, -l + 5 + j * 10, 2, 5 - i, 3.6, ("x", -22.5))
    for a in (-45, 0, 45):
        b("tail3", "wyrm_i", -1.6, -.6, -23.6, 3.2, 1.6, 10, ("y", a, (0, 0, -18)))

    # hind legs
    p("thigh", "wyrm", -5, -14, -6, 10, 18, 13)
    p("shin", "wyrm_d", -3.6, -14, -4, 7.2, 17, 8)
    p("foot", "wyrm", -4.6, -4.4, -4, 9.2, 5, 11)
    for i in range(3):
        p("foot", "wyrm_h", -4 + i * 3.1, -4.4, 6.4, 1.9, 2.4, 5)

    # front legs: thick as trees, plates over the elbow and the wrist
    p("upper", "wyrm", -5.4, -21, -5.6, 11, 26, 12)
    p("upper", "wyrm_d", 3.6, -16, -4.6, 3.4, 19, 10)
    p("upper", "wyrm_b", -5.8, -17, -3, 1.6, 16, 6)
    p("upper", "wyrm_i", 5.4, -4, -2.4, 2.8, 3.2, 8, ("y", 45))
    p("upper", "wyrm_h", -1.2, -20, -11, 2.4, 2.8, 7, ("x", 22.5))
    p("lower", "wyrm", -4.4, -22, -4.6, 9, 25, 9.6)
    p("lower", "wyrm_d", -3.4, -19, 3.6, 7, 19, 2.6)
    p("lower", "wyrm_b", -2.8, -17, 5.2, 5.6, 4, 1.8)
    p("lower", "wyrm_b", -3, -12.2, 5.4, 6, 4.4, 1.8)
    p("lower", "wyrm_b", -3.2, -7, 5.6, 6.4, 4.4, 1.8)
    p("lower", "wyrm_i", 3.6, -8, -1.6, 2.6, 6.6, 3, ("z", -22.5))
    p("lower", "wyrm_h", -1, -3, -10, 2, 2.4, 6.6, ("x", 22.5))
    if fury:
        p("upper", "glow_i", 6.95, -10, -2, .35, 1, 6, ("x", 22.5))
        p("lower", "glow_i", 4.55, -12, -2, .35, 1, 5.4, ("x", -22.5))

    # paws: the ankle stands five units over the ice; four toes with claws like ploughs
    p("paw", "wyrm", -6.6, -5.4, -6, 13.2, 6.4, 12.4)
    p("paw", "wyrm_d", -5.2, .4, -4.6, 10.4, 2.2, 9.6)
    p("paw", "wyrm_b", -3.6, 1.4, 1.6, 7.2, 2, 4)
    for i in range(3):
        x = -6.9 + i * 4.7
        z = 5.6 + (i == 1) * 1.8
        p("paw", "wyrm", x, -5.4, z, 4.2, 5, 6)
        p("paw", "wyrm_d", x + .5, -1.6, z + 1, 3.2, 1.9, 4.4)
        p("paw", "wyrm_h", x + .7, -4.6, z + 5.4, 2.8, 3.2, 5)
        p("paw", "wyrm_h", x + 1.1, -5.6, z + 9.4, 2, 2.6, 3.6)
    p("paw", "wyrm", -9.4, -5.2, -3, 3.6, 4.2, 5.4, ("y", 22.5))
    p("paw", "wyrm_h", -10.8, -5.2, 1, 2.2, 2.6, 5.6, ("y", 22.5))
    p("paw", "wyrm_h", -1.4, -4.6, -10.4, 2.8, 3, 5)
    return k


def shell():
    """The armour of ice: clusters of crystals on the bones they are named after, in the measures of the dragon."""
    k = Giant(5.4)
    b, m = k.b, k.m
    for bone in ("chest", "neck2", "neck4", "head", "upper_r", "upper_l", "lower_r", "lower_l", "paw_r", "paw_l"):
        k.bone(bone, None, 0, 0, 0)

    def spike(bone, x, y, z, w, h, axis, angle):
        """A crystal that grows out of (x, y, z): thick below, with a smaller one on its shoulder."""
        b(bone, "wyrm_i", x - w / 2, y - 2, z - w / 2, w, h, w, (axis, angle, (x, y, z)))
        b(bone, "wyrm_i", x - w / 4, y + h - 3, z - w / 4, w / 2, h * .34, w / 2, (axis, angle, (x, y, z)))

    for x, y, z, w, h, a in ((8, 8, 0, 7, 13, -22.5), (12, 3, 7, 6, 11, -45), (11, 4, -9, 6, 12, -45),
                             (4, 10, 8, 5, 11, -22.5)):
        spike("chest", x, y, z, w, h, "z", a)
        spike("chest", -x, y, z, w, h, "z", -a)
    b("chest", "wyrm_i", -8, -8, 13, 16, 15, 6, ("z", 45))
    b("chest", "wyrm_i", -6, -7, 16, 12, 12, 5)
    m("chest", "wyrm_i", 5, -10, 11, 7, 9, 7, ("y", 45))
    for n, w in (("neck2", 14), ("neck4", 11.6)):
        for x, a in ((-w / 2, 45), (0, 0), (w / 2, -45)):
            spike(n, x, w / 2 - 2, 4, 4.6, 10 - abs(a) / 15, "z", a)
        b(n, "wyrm_i", -w / 2 - 1, -w / 2 - 1, 1, w + 2, w + 2, 5)
        b(n, "wyrm_i", -w * .36, -w * .36 - 1, .4, w * .72, w * .72, 6.4, ("z", 45))
    spike("head", 0, 8, -1, 6, 13, "x", -22.5)
    for x, a in ((5.5, -22.5), (-5.5, 22.5)):
        spike("head", x, 7, 2, 4.6, 9, "z", a)
    b("head", "wyrm_i", -8.4, 5.6, -3, 16.8, 3.6, 9)
    b("head", "wyrm_i", -4, 4, 10, 8, 3.4, 8, ("x", 22.5))
    for side, s in (("_r", 1), ("_l", -1)):
        spike("upper" + side, s * 5, -2, 0, 6.6, 13, "z", -45 * s)
        spike("upper" + side, s * 4, -11, 2, 5, 9, "z", -45 * s)
        b("upper" + side, "wyrm_i", -6.6, -13, -6.8, 13.4, 8, 14)
        spike("lower" + side, s * 3.6, -8, 1, 5, 10, "z", -45 * s)
        b("lower" + side, "wyrm_i", -5.4, -15, -5.4, 11, 9, 12)
        b("paw" + side, "wyrm_i", -8, -5.6, -6, 16, 8, 10)
        b("paw" + side, "wyrm_i", -6, -5.6, 1, 12, 7, 12, ("y", 22.5 * s))
        spike("paw" + side, s * 4, 1, -1, 5, 10, "z", -22.5 * s)
        spike("paw" + side, -s * 3, 1, 4, 4, 7, "x", 22.5)
    k.write(KEY + "_ice", table=False)


# How the props stand: their foot is sixteen units under the middle of the model, so that they may be 36 units tall.
FOOT = -16


def props():
    """What stands and falls in the lair. The plugin gives each its size (LairProps)."""
    k = Giant(1)
    b, m = k.b, k.m
    for bone in ("rock", "rock_c", "shard", "snow_a", "snow_b", "snow_c", "heart", "heart_c", "fire"):
        k.bone(bone, None, 0, 0, 0)
    y = FOOT

    def crystal(bone, x, z, w, h, r=None, tip=True, mat="wyrm_i"):
        """A pillar of ice with bevelled edges that ends in a point; r = (axis, angle) leans it over its foot."""
        turn = (*r, (x, y, z)) if r else None
        b(bone, mat, x - w / 2, y - 2, z - w * .34, w, h, w * .68, turn)
        b(bone, mat, x - w * .34, y - 2, z - w / 2, w * .68, h - 1.2, w, turn)
        if tip:
            b(bone, mat, x - w * .36, y + h - 3, z - w * .36, w * .72, 1 + w * .28, w * .72, turn)
            b(bone, mat, x - w * .2, y + h - 3, z - w * .2, w * .4, 1 + w * .62, w * .4, turn)

    # A block of old ice that broke out of the cliff, snow still on it: tall enough to hide a man, twice.
    for bone in ("rock", "rock_c"):
        whole = bone == "rock"
        # The tallest pillars of the whole one are snapped off in the cracked one, and light shows in the breaks.
        for x, z, w, h, r in ((0, 1, 19, 28 if whole else 19, None), (-8, 0, 15, 26 if whole else 16, ("z", 22.5)),
                              (8, -1, 15, 23, ("z", -22.5)), (3, 8, 13, 18, ("x", 22.5)),
                              (-3, -9, 13, 20 if whole else 13, ("x", -22.5)), (-13, 6, 8, 12, ("z", 22.5)),
                              (13, 7, 8, 11, ("z", -22.5)), (12, -9, 7, 9, ("z", -45)), (-13, -8, 7, 10, ("z", 45))):
            broken = not whole and w in (19, 15) and h < 20
            crystal(bone, x, z, w, h, r, tip=not broken)
            if broken:
                b(bone, "star", x - w * .3, y + h - 3, z - w * .3, w * .6, 1.6, w * .6, (*r, (x, y, z)) if r else None)
        if whole:
            b(bone, "wyrm_s", -7.6, y + 25, -6.6, 15.2, 2.6, 15.2)
            b(bone, "wyrm_s", -14, y + 22.6, -5, 13, 2.4, 10, ("z", 22.5, (-8, y, 0)))
        else:
            for x, h, l, a in ((-6, 3, 13, 45), (4, 6, 11, -22.5), (1, 1, 9, 22.5)):
                m(bone, "star", x, y + h, 13.4, 1.2, l, 1.4, ("z", a))
                m(bone, "star", x, y + h, -14.8, 1.2, l, 1.4, ("z", a))
        b(bone, "rock_d", -18, y - 1, -6, 10, 5, 10, ("y", 22.5))
        b(bone, "rock_d", 8, y - 1, 6, 11, 4, 9, ("y", -22.5))
        b(bone, "wyrm_s", -18, y - .8, -11, 36, 2.6, 22)
        b(bone, "wyrm_s", -12, y - .8, -17, 24, 2.2, 34)

    # An icicle as long as a man, its tip down.
    for i, (w, h) in enumerate(((13, 7), (10.4, 9), (7.4, 10), (4.6, 9), (2.2, 6))):
        top = 20 - sum((7, 9, 10, 9, 6)[:i])
        b("shard", "wyrm_i", -w / 2, top - h, -w / 2, w, h + .6, w, ("y", 45 if i % 2 else 0))
    b("shard", "wyrm_i", 3, 6, -2, 4, 14, 4, ("z", -22.5))
    b("shard", "wyrm_i", -7, 9, 0, 4, 11, 4, ("z", 22.5))
    b("shard", "wyrm_s", -6, 18.6, -6, 12, 3, 12)

    # A yard of the avalanche, rolling towards +z. It is as good as grey from the front, because the game lights an item
    # from above; so painted snow leans against it (WyrmProps), and only its lumps look out of that.
    for bone, seed in (("snow_a", 1), ("snow_b", 2), ("snow_c", 3)):
        rng = random.Random(seed)
        b(bone, "wyrm_s", -8.1, y - 1, -14, 16.2, 9, 16)
        b(bone, "wyrm_s", -8.1, y + 7, -13.4, 16.2, 9, 11)
        b(bone, "wyrm_s", -8.1, y + 15, -12.8, 16.2, 9, 5)
        for i in range(3):
            w = rng.uniform(3.4, 5.4)
            b(bone, "wyrm_s", rng.uniform(-8, 8 - w), y - 1, 8 + rng.uniform(0, 4), w, w, w,
              ("x", rng.choice((-22.5, 22.5))))
        for i in range(3):
            w = rng.uniform(4, 6.4)
            b(bone, "wyrm_s" if i else "wyrm_i", rng.uniform(-8.5, 8.5 - w), y + 21 + rng.uniform(0, 2),
              rng.uniform(-13, -10), w, w, w, ("x", 22.5))

    # A heart of the armour beats between four claws of ice. Cracked, two of the claws are gone and the heart is torn.
    for bone in ("heart", "heart_c"):
        whole = bone == "heart"
        b(bone, "wyrm_i", -9, y - 1, -9, 18, 4.4, 18, ("y", 22.5))
        b(bone, "wyrm_i", -7, y + 1, -7, 14, 4.4, 14, ("y", -22.5))
        for i, (x, z, a, axis) in enumerate(((9, 0, -22.5, "z"), (-9, 0, 22.5, "z"), (0, 8, 22.5, "x"),
                                             (0, -8, -22.5, "x"))):
            h = 15 if whole or i % 2 else 5
            b(bone, "wyrm_i", x - 2.4, y, z - 2.4, 4.8, h, 4.8, (axis, a, (x, y, z)))
            b(bone, "wyrm_i", x - 1.5, y + h - 1, z - 1.5, 3, h * .5, 3, (axis, a, (x, y, z)))
        lift = y + 8
        for x, h, w, t, d in ((-10, 15, 9.4, 5, 8), (.6, 15, 9.4, 5, 8), (-11.6, 9, 23.2, 7, 10), (-9.4, 6, 18.8, 4, 9),
                              (-6.6, 3, 13.2, 4, 7.4), (-3.6, 0, 7.2, 4, 5.4)):
            b(bone, "ame", x, lift + h, -d / 2, w, t, d)
        # The light inside shows through on both faces.
        m(bone, "glow_a", 1.8, lift + 13, -5.6, 6, 5, 11.2)
        b(bone, "glow_a", -7, lift + 8, -5.8, 14, 6, 11.6)
        b(bone, "glow_a", -4, lift + 4, -5.2, 8, 5, 10.4)
        if not whole:
            for x, h, l, a in ((-1, 12, 9, 22.5), (.4, 6, 8, -22.5), (-3.6, 9.6, 7, -45), (3, 8, 6, 45)):
                b(bone, "hail_d", x, lift + h, -6.2, 1.5, l, 12.4, ("z", a))

    # A bowl of iron on a stump of stone, heaped with embers.
    b("fire", "rock_d", -7, y - 1, -7, 14, 5, 14, ("y", 45))
    b("fire", "rock", -5, y + 3, -5, 10, 8, 10)
    b("fire", "iron_d", -8, y + 10, -8, 16, 4, 16)
    for x, z, w, d in ((-10, -10, 20, 3), (-10, 7, 20, 3), (-10, -7, 3, 14), (7, -7, 3, 14)):
        b("fire", "iron", x, y + 12, z, w, 5, d)
    b("fire", "magma", -7, y + 13, -7, 14, 2.6, 14)
    for a in (0, 45, -45):
        b("fire", "wood", -8, y + 15, -1.6, 16, 3.2, 3.2, ("y", a))
    for x in (-10.4, 8.4):
        for z in (-10.4, 8.4):
            b("fire", "iron_d", x, y + 11, z, 2, 9, 2)
    k.write("lair", table=False)


def _plane(texture, x, y, z, w, h, d, turn=None, uv=(0, 0, 16, 16)):
    """A sheet of light without thickness, seen from both sides; one of w, h, d is zero."""
    sides = ("east", "west") if w == 0 else ("up", "down") if h == 0 else ("north", "south")
    e = {"from": [round(v + 8, 3) for v in (x, y, z)], "to": [round(v + 8, 3) for v in (x + w, y + h, z + d)],
         "shade": False, "light_emission": 15,
         "faces": {side: {"uv": list(uv), "texture": "#" + texture} for side in sides}}
    if turn:
        e["rotation"] = {"origin": [8, 8, 8], "axis": turn[0], "angle": turn[1]}
    return e


def lights():
    """What glows: painted with the pictures of the attacks (legendy_attacks_*.py), which move by themselves."""
    def write(name, textures, elements):
        _json({"textures": textures, "elements": elements}, "models", "item", "legendy", "lair_" + name + ".json")
        _json({"model": {"type": "minecraft:model", "model": "mchosting:item/legendy/lair_" + name}},
              "items", "legendy", "lair_" + name + ".json")

    # These always turn to whoever looks: the flame of a fire, a tongue of frost on the floor.
    for name, picture, w, h in (("flame", "feniks_plomien", 16, 16), ("tongue", "klasyka_plomien", 16, 20)):
        write(name, {"t": "mchosting:item/legendy/fx/" + picture}, [_plane("t", -w / 2, 0, 0, w, h, 0)])
    # His breath: a stream that widens from his jaws on. Three sheets cross in its middle; a fourth, upright one would be
    # as good as black, because the game lights an item from above.
    beam = []
    for i in range(4):
        w, z = 4.6 + 2.2 * i, -24 + 12 * i
        for a in (-45, 0, 45):
            beam.append(_plane("t", -w / 2, 0, z, w, 0, 12, ("z", a)))
    write("beam", {"t": "mchosting:item/legendy/fx/zima_dech"}, beam)
    # The ring round a fire inside which nobody freezes: sixteen bars, a turn of 22.5 degrees from one to the next.
    ring, r = [], 22
    half = r * math.tan(math.pi / 16)
    for side in range(4):
        for a in (-45, -22.5, 0, 22.5):
            x, z, w, d = ((-half, r - 1, 2 * half, 1), (r - 1, -half, 1, 2 * half), (-half, -r, 2 * half, 1),
                          (-r, -half, 1, 2 * half))[side]
            e = _plane("t", x, 0, z, w, 0, d, ("y", a), (0, 0, 16, 2))
            ring.append(e)
    write("ring", {"t": "mchosting:item/legendy/r_fire"}, ring)


def build():
    skins()
    draw(True).write(KEY + "_fury")
    draw(False).write(KEY)
    os.remove(os.path.join(legendy_rigs.TABLES, KEY + "_fury.txt"))
    shell()
    props()
    lights()


if __name__ == "__main__":
    build()
