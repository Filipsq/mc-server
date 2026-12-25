"""The Geode Guardian as large as he should be: a living fortress in the hollow of a geode (see Lair.CAVERN). How
giants are drawn is in legendy_giants.py.

Shut he is a boulder, a ball of four shells. The shells open like gates: outside they are rough stone, where they were
split one sees the bands of the agate, and inside they are full of amethyst. What he hides between them is a helm with
one eye, a heart of light, two bastions, two fists and six long crystals he shoots with. No limb of his touches another.
As the Prism of the Void his stone goes black, and all colours of the rainbow run through his crystals.

    python3 legendy_citadel.py        draws only him and what he plays with
"""

import math
import os
import random

from PIL import Image

import legendy_giants
import legendy_rigs
from legendy_camp import SKINS as CAMP
from legendy_crater import SKINS as CRATER
from legendy_crater import _spread, _wrap
from legendy_giants import FOOT, SIZE, noise, picture, plane, skins
from legendy_rigs import PACK, _mix, _rgb
from legendy_shrine import Fox, _tinted, _tints, borrow

KEY = "citadel"
SCALE = 2.5
WHERE = os.path.join(PACK, "textures", "item", "legendy")

# What becomes of him when he breaks open for the second time.
FURY = {"cit_r": "krag_o", "war_r": "krag_d", "cit_cut": "cit_vcut", "cit_a": "cit_va", "cit_l": "cit_vl", "cit_g": "cit_vg"}


# ---------------------------------------------------------------- skins


def _crust(base, dark, light, dust):
    """The outside of a geode: stone full of pits, with a pale crust where it has weathered."""
    def paint(rng):
        big, mid, fine, out = noise(rng, SIZE, 16), noise(rng, SIZE, 8), noise(rng, SIZE, 4), {}
        for y in range(SIZE):
            for x in range(SIZE):
                c = _mix(_rgb(base), _rgb(dark), max(0, min(.75, 1.3 * mid(x, y) - .35)))
                c = _mix(c, _rgb(light), max(0, min(.85, (big(x, y) - .52) * 3.2 + .5 * (fine(x, y) - .5))))
                out[x, y] = _mix(c, _rgb(dust), .22 * fine(y, x))
        for a, b, t in _spread(rng, 46):
            r = 1.1 + 2.1 * t * t
            for y in range(int(b - r - 2), int(b + r + 3)):
                for x in range(int(a - r - 2), int(a + r + 3)):
                    far, at = math.hypot(x - a, (y - b) * 1.15), (x % SIZE, y % SIZE)
                    if far < r:
                        out[at] = _mix(out[at], _rgb(dark), .85 if y - b < r * .3 else .55)
                    elif far < r + 1.1:
                        out[at] = _mix(out[at], _rgb(light if y > b else dark), .55 if y > b else .3)
        return out
    return paint


def _facets(base, dark, light, gleam, streaks=(), count=15):
    """Crystals grown side by side: long faces, each with a light of its own and a bright edge."""
    def paint(rng):
        points = [(a, b, t, rng.uniform(-.35, .35), rng.random()) for a, b, t in _spread(rng, count)]
        cloud, out = noise(rng, SIZE, 16), {}
        for y in range(SIZE):
            for x in range(SIZE):
                near = []
                for a, b, t, lean, tone in points:
                    dx, dy = _wrap(x - a), _wrap(y - b)
                    near.append((abs(dx + lean * dy) + .34 * abs(dy), dx + lean * dy, dy, t, tone))
                near.sort()
                first, second = near[0], near[1]
                # Lighter to one side, and lighter to its upper end.
                v = max(0, min(1, .5 + first[1] * .055 - first[2] * .016 + .5 * (first[3] - .5)))
                c = _mix(_rgb(dark), _rgb(base), min(1, v * 1.7))
                c = _mix(c, _rgb(light), max(0, v - .55) * 1.7)
                if streaks and first[4] < .8:
                    c = _mix(c, _rgb(streaks[int(first[4] / .8 * len(streaks))]), .38 + .3 * cloud(x, y))
                gap = second[0] - first[0]
                if gap < 1.1:
                    c = _mix(c, _rgb(gleam if first[1] < 0 else dark), .72 if first[1] < 0 else .5)
                out[x, y] = c
        for a, b, t in _spread(rng, 7):
            for i in range(-2, 3):
                for at in ((int(a + i) % SIZE, int(b) % SIZE), (int(a) % SIZE, int(b + i) % SIZE)):
                    out[at] = _mix(out[at], (255, 255, 255), .95 - .32 * abs(i))
        return out
    return paint


def _ember(rim, body, core):
    """Light that is caught in a crystal."""
    def paint(rng):
        big, small, out = noise(rng, SIZE, 16), noise(rng, SIZE, 8), {}
        for y in range(SIZE):
            for x in range(SIZE):
                n = .6 * big(x, y) + .4 * small(x, y)
                line = abs(math.sin((x * .5 + y + 14 * big(y, x)) * math.pi / 16))
                c = _mix(_rgb(body), _rgb(core), max(0, min(1, (n - .36) * 2.6)))
                out[x, y] = _mix(c, _rgb(rim), .6 * max(0, 1 - line / .22))
        return out
    return paint


# How far the shell reaches from the middle of the ball, in units, and where the hollow in it begins.
REACH, HOLLOW = 18.6, 10.5
# From the outside to the inside: (from how far out on, colour).
AGATE = ((18.0, "6f675f"), (17.1, "a39a8c"), (16.5, "4c4650"), (16.2, "f3ede4"), (15.4, "cfc3d6"), (15.0, "8d80a6"), (14.7, "f8f4fb"),
         (13.9, "b79ddc"), (13.6, "ffffff"), (13.2, "9a6fd4"), (12.2, "7a45c2"))
VOID = ((18.0, "17131f"), (17.1, "2a2338"), (16.5, "0b0911"), (16.2, "ff4fd8"), (15.7, "3a1f6e"), (15.0, "35e0ff"), (14.7, "1a1034"),
        (13.9, "7d3cff"), (13.6, "fff1a8"), (13.2, "3a1f8e"), (12.2, "2a1470"))


def _cut(name, seed, bands, crystals, glows=False):
    """A quarter of the face where the geode was split: to the right from its middle, and up from it. The layers lie
    round the hollow, and the innermost are crystals that point into it."""
    legendy_giants.SKINS[name] = (None, 0, glows)
    rng = random.Random(seed)
    wave, fine = noise(rng, SIZE, 16), noise(rng, SIZE, 4)
    teeth = [(rng.uniform(0, 1), rng.uniform(.6, 1.3)) for _ in range(24)]
    tile = Image.new("RGB", (SIZE, SIZE))
    for y in range(SIZE):
        for x in range(SIZE):
            u, v = (x + .5) / SIZE * REACH, (SIZE - y - .5) / SIZE * REACH
            angle = math.atan2(v, u) / (math.pi / 2)
            far = math.hypot(u, v) + 1.5 * (wave(x, y) - .5) + .35 * (fine(x, y) - .5)
            c = next((colour for start, colour in bands if far >= start), None)
            if c:
                c = _mix(_rgb(c), _rgb(bands[0][1]), .16 * fine(y, x))
            else:
                # Two rows of them; each is light on one side and dark on the other.
                at = angle * 12
                i, side = int(at) % 24, at % 1
                tip = bands[-1][0] - 2.7 * teeth[i][1] * (1 - abs(2 * side - 1))
                tones = crystals if far > tip else crystals[1:]
                c = _mix(_rgb(tones[0]), _rgb(tones[1]), side + .2 * (fine(x, y) - .5))
                if far > tip and (side < .12 or abs(far - tip) < .22):
                    c = _mix(c, (255, 255, 255), .55)
            tile.putpixel((x, y), tuple(int(t) for t in c))
    tile.save(os.path.join(WHERE, "r_" + name + ".png"))


# name -> (painter, shading from top to bottom, whether it glows)
SKINS = {
    "cit_r": (_crust("958c80", "4f4843", "d3cabb", "a99a86"), .22),
    "cit_a": (_facets("9150e0", "4a2196", "d3a2ff", "fbeaff", ("ff7be0", "7d6bff", "b04cff")), .16),
    "cit_l": (_facets("dcb8ff", "a06ae6", "fdf2ff", "ffffff", ("ffc6f4", "cfd6ff")), .12),
    "cit_g": (_ember("ff3fc8", "ff86e4", "fff2fc"), .04, True),
    # What takes any colour the plugin gives it.
    "cit_w": (_facets("cfcfd6", "7f7f8c", "ffffff", "ffffff"), .10),
    # The Prism of the Void.
    "cit_va": (_facets("4a2fc8", "1c0f5c", "8c6bff", "e9f4ff", ("ff3fc8", "24d2ff", "ffb340", "7dff9a", "7a3cff")), .10, True),
    "cit_vl": (_facets("a9a0ff", "5b3fe0", "f4f0ff", "ffffff", ("ff9ce8", "9cf0ff", "ffe6a0", "c9ffb8")), .08, True),
    "cit_vg": (_ember("7d5cff", "c9d8ff", "ffffff"), .04, True),
}


def _ray():
    """Across a beam: as good as nothing at its rim, and full light in its middle."""
    legendy_giants.SKINS["cit_ray"] = (None, 0, True)
    rng = random.Random(1722)
    threads, tile = [rng.uniform(.8, 1.15) for _ in range(16)], Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            off = abs(x - 7.5) / 8
            tile.putpixel((x, y), (255, 255, 255, int(max(0, min(235, 250 * (1 - off) ** 1.5 * threads[x])))))
    tile.save(os.path.join(WHERE, "r_cit_ray.png"))


def paint():
    skins(SKINS, 1700)
    _ray()
    _cut("cit_cut", 1720, AGATE, ("e2c4ff", "8a4fd8", "4f2399"))
    _cut("cit_vcut", 1721, VOID, ("b8c4ff", "5a35e0", "1a0f55"), True)


# ---------------------------------------------------------------- the shells

# The stone of a shell is laid in cells so many units large.
CELL = 3.4
STEPS = {"west": (-1, 0, 0), "east": (1, 0, 0), "down": (0, -1, 0), "up": (0, 1, 0), "north": (0, 0, -1), "south": (0, 0, 1)}


class Fort(Fox):
    """A giant made of rough stone and crystals."""

    def spike(self, bone, x, y, z, way, angle, long, wide, mat="cit_a", tip="cit_l"):
        """A crystal whose foot is at the point. It grows along way, one of "+x", "-x", "+y", "-y", "+z" and "-z",
        turned by angle: from the horizontal ones up or down (positive is up), from the upright ones to a side: to +x
        or -x for "+y" and "-y", to +z or -z for "+yz" and "-yz"."""
        axis, sign = way[1], (1 if way[0] == "+" else -1)
        turn = None
        if angle:
            if axis == "x":
                turn = ("z", angle * sign, (x, y, z))
            elif axis == "z":
                turn = ("x", -angle * sign, (x, y, z))
            elif len(way) > 2:
                turn = ("x", angle * sign, (x, y, z))
            else:
                turn = ("z", -angle * sign, (x, y, z))
        at = 0
        for part, (share, thick, skin) in enumerate(((.68, 1, mat), (.17, .72, mat), (.15, .4, tip))):
            deep, w = long * share, wide * thick
            a, b = at - (.4 if part else 0), at + deep
            lo, hi = (a, b) if sign > 0 else (-b, -a)
            box = {"x": (x + lo, y - w / 2, z - w / 2, hi - lo, w, w), "y": (x - w / 2, y + lo, z - w / 2, w, hi - lo, w),
                   "z": (x - w / 2, y - w / 2, z + lo, w, w, hi - lo)}[axis]
            self.b(bone, skin, *box, turn)
            at += deep

    def pick(self, bone, x, y, z, way, angle, long, wide, mat="cit_a", tip="cit_l"):
        """The crystal and its mirror image on the same bone."""
        self.spike(bone, x, y, z, way, angle, long, wide, mat, tip)
        other = {"x": ("-" if way[0] == "+" else "+") + "x"}.get(way[1], way)
        self.spike(bone, -x, y, z, other, angle if way[1] in "xz" or len(way) > 2 else -angle, long, wide, mat, tip)


def _cells(rng):
    """Which cells of a quarter of the ball are stone and which are crystal: x and z from the middle on, y both ways."""
    out, wave = {}, noise(rng, SIZE, 16)
    for i in range(6):
        for k in range(6):
            for j in range(-6, 6):
                far = CELL * math.sqrt((i + .5) ** 2 + (j + .5) ** 2 + (k + .5) ** 2)
                rough = 2.6 * (wave((i * 11 + 5 * j) % SIZE, (k * 11 + 7 * j) % SIZE) - .5)
                if HOLLOW <= far <= REACH - .9 + (rough if i and k else 0):
                    out[i, j, k] = "cit_a" if far < 13.6 else "cit_r"
    return out


def _slab(k, bone, cells, box, sx, sz):
    """One box of the shell, of the cells from .. to in three directions. Returns it with the sides that do not show."""
    (i0, i1), (j0, j1), (k0, k1) = box
    mat = cells[i0, j0, k0]
    x = (i0 * CELL, i1 * CELL) if sx > 0 else (-i1 * CELL, -i0 * CELL)
    z = (k0 * CELL, k1 * CELL) if sz > 0 else (-k1 * CELL, -k0 * CELL)
    k.b(bone, mat, x[0], j0 * CELL, z[0], x[1] - x[0], (j1 - j0) * CELL, z[1] - z[0])
    e, covered = k.boxes[bone][-1], []
    # Neighbours lie in one plane, so nothing may be lifted here.
    e["from"], e["to"] = ([round(v + 8, 3) for v in t] for t in ((x[0], j0 * CELL, z[0]), (x[1], j1 * CELL, z[1])))
    for side, (dx, dy, dz) in STEPS.items():
        dx, dz = dx * sx, dz * sz
        shows = False
        for i in range(i0, i1) if not dx else (i0 - 1,) if dx < 0 else (i1,):
            for j in range(j0, j1) if not dy else (j0 - 1,) if dy < 0 else (j1,):
                for m in range(k0, k1) if not dz else (k0 - 1,) if dz < 0 else (k1,):
                    shows |= (i, j, m) not in cells
        if not shows:
            covered.append(side)
        elif dx < 0 and i0 == 0 or dz < 0 and k0 == 0:
            # Here it was split: the picture of the bands, at the place where this box is.
            along = (k0, k1) if dx else (i0, i1)
            u = [16 * v * CELL / REACH for v in along]
            v = [16 * (1 - abs(t) * CELL / REACH) for t in (j1, j0)]
            # West and south show their first coordinate growing to the right.
            grows = (sz if dx else sx) * (1 if side in ("west", "south") else -1)
            u = u if grows > 0 else u[::-1]
            e["faces"][side] = {"uv": [round(max(0, min(16, t)), 3) for t in (u[0], v[0], u[1], v[1])], "texture": "#" + k.swap.get("cit_cut", "cit_cut")}
    return e, covered


def shell(k, bone, sx, sz, seed):
    """A quarter of the ball, from pole to pole. Its joint is the middle of the ball."""
    rng = random.Random(seed)
    cells = _cells(rng)
    left, slabs = dict(cells), []
    for at in sorted(cells, key=lambda c: (c[1], c[0], c[2])):
        if at not in left:
            continue
        i, j, m = at
        size = [1, 1, 1]
        for axis in (0, 2, 1):
            while size[axis] < 3:
                more = [(i + a, j + b, m + c) for a in range(size[0] + (axis == 0)) for b in range(size[1] + (axis == 1))
                        for c in range(size[2] + (axis == 2))]
                # The two halves of the picture meet at the equator.
                if any(left.get(c) != cells[at] or (c[1] < 0) != (j < 0) for c in more):
                    break
                size[axis] += 1
        for a in range(size[0]):
            for b in range(size[1]):
                for c in range(size[2]):
                    left.pop((i + a, j + b, m + c))
        slabs.append(_slab(k, bone, cells, ((i, i + size[0]), (j, j + size[1]), (m, m + size[2])), sx, sz))
    crust(k, bone, cells, sx, sz, rng)
    seams(k, bone, cells, sx, sz)
    druse(k, bone, sx, sz, rng)
    for e, covered in slabs:
        for side in covered:
            e["faces"].pop(side)
    k.boxes[bone] = [e for e in k.boxes[bone] if e["faces"]]


def crust(k, bone, cells, sx, sz, rng):
    """Flakes on the outside, so that it does not look like a stair."""
    spots = [c for c in cells if cells[c] == "cit_r"]
    rng.shuffle(spots)
    done = 0
    for i, j, m in spots:
        free = [d for d in ((1, 0, 0), (0, 1 if j >= 0 else -1, 0), (0, 0, 1)) if (i + d[0], j + d[1], m + d[2]) not in cells]
        if not free or done == 13:
            continue
        d = rng.choice(free)
        thick, long, high = rng.uniform(.5, 1.2), rng.uniform(3.4, 6.4), rng.uniform(3, 5.6)
        lo, hi = [], []
        for axis, (at, way) in enumerate(zip((i, j, m), d)):
            if way:
                a, b = ((at + 1) * CELL, (at + 1) * CELL + thick) if way > 0 else (at * CELL - thick, at * CELL)
            else:
                size = high if axis == 1 else long
                a = (at + .5) * CELL - size / 2
                if axis != 1:
                    a = max(.1, a)
                b = a + size
            lo.append(a)
            hi.append(b)
        x = (lo[0], hi[0]) if sx > 0 else (-hi[0], -lo[0])
        z = (lo[2], hi[2]) if sz > 0 else (-hi[2], -lo[2])
        k.b(bone, rng.choice(("cit_r", "cit_r", "war_r")), x[0], lo[1], z[0], x[1] - x[0], hi[1] - lo[1], z[1] - z[0])
        done += 1


def seams(k, bone, cells, sx, sz):
    """Where the shells meet, light comes out between them; so one sees how the ball turns."""
    for i, j, m in cells:
        for axis, at in ((0, i), (2, m)):
            if at:
                continue
            for d in ((0, 1, 0), (0, -1, 0), (0, 0, 1) if axis == 0 else (1, 0, 0)):
                if (i + d[0], j + d[1], m + d[2]) in cells or CELL * math.sqrt((i + .5) ** 2 + (j + .5) ** 2 + (m + .5) ** 2) < 14:
                    continue
                lo, hi = [i * CELL, j * CELL, m * CELL], [(i + 1) * CELL, (j + 1) * CELL, (m + 1) * CELL]
                side = 0 if d[0] else 1 if d[1] else 2
                if d[side] > 0:
                    lo[side], hi[side] = hi[side], hi[side] + .3
                else:
                    lo[side], hi[side] = lo[side] - .3, lo[side]
                hi[axis] = .55
                x = (lo[0], hi[0]) if sx > 0 else (-hi[0], -lo[0])
                z = (lo[2], hi[2]) if sz > 0 else (-hi[2], -lo[2])
                k.b(bone, "cit_g", x[0], lo[1], z[0], x[1] - x[0], hi[1] - lo[1], z[1] - z[0])


def druse(k, bone, sx, sz, rng):
    """The crystals inside a shell. They point to the middle of the ball."""
    far = HOLLOW + 2.4
    # so high over the equator, so far round from the x axis, how long and how thick
    for up, way, long, wide in ((0, 45, 8.4, 3.4), (22.5, 14, 7.2, 3), (22.5, 76, 7.6, 2.8), (-22.5, 14, 7.8, 2.8), (-22.5, 76, 6.8, 3.1),
                                (45, 20, 6.6, 2.7), (45, 70, 6, 2.6), (-45, 20, 6.2, 2.6), (-45, 70, 6.8, 2.7), (0, 12, 6, 2.4), (0, 78, 5.6, 2.5),
                                (45, 45, 5.4, 2.4), (-45, 45, 5.2, 2.3), (67.5, 45, 5.8, 2.6), (-67.5, 45, 5.6, 2.5)):
        a, b = math.radians(up), math.radians(way)
        x, y, z = far * math.cos(a) * math.cos(b), far * math.sin(a), far * math.cos(a) * math.sin(b)
        mat = "cit_a" if rng.random() < .72 else "cit_l"
        long *= rng.uniform(.85, 1.2)
        if abs(up) > 60:
            k.spike(bone, sx * x, y, sz * z, "-y" if up > 0 else "+y", 0, long, wide, mat)
        elif way == 45 and up == 0:
            # Straight to the middle: a box that is turned round its foot.
            for deep, thick, skin, start in ((.7, 1, mat, 0), (.17, .7, mat, .7), (.13, .4, "cit_l", .87)):
                w = wide * thick
                k.b(bone, skin, sx * x - w / 2, y - w / 2, sz * z if sz < 0 else sz * z - long * (start + deep), w, w, long * deep,
                    ("y", 45 if sx * sz > 0 else -45, (sx * x, y, sz * z)))
                if sz < 0:
                    e = k.boxes[bone][-1]
                    for t in ("from", "to"):
                        e[t][2] = round(e[t][2] + long * start, 3)
        elif way < 45 or way == 45 and up > 0:
            k.spike(bone, sx * x, y, sz * z, "-x" if sx > 0 else "+x", -up, long, wide, mat)
        else:
            k.spike(bone, sx * x, y, sz * z, "-z" if sz > 0 else "+z", -up, long, wide, mat)


# ---------------------------------------------------------------- what is inside


def heart(k):
    """A crystal of light with a point at both ends, held by eight claws of amethyst."""
    for r, y, high in ((1.4, -14.4, 2.4), (2.9, -12.4, 3), (4.4, -9.8, 4.2), (5.4, -6, 9.4), (4.4, 3.2, 3.6), (2.9, 6.6, 2.8), (1.4, 9.2, 2.2)):
        k.octa("heart", "cit_g", r, y, high)
    for i, (x, z) in enumerate(((1, 0), (0, 1), (-1, 0), (0, -1))):
        way = ("+x", "+z", "-x", "-z")[i]
        k.spike("heart", 4.6 * x, -1.4 + 1.4 * (i % 2), 4.6 * z, way, 22.5 if i % 2 else -22.5, 6.4, 2.2)
        k.spike("heart", 3.4 * x, -8.6 + 1.6 * (i % 2), 3.4 * z, way, -45, 5.4, 1.8)
        k.spike("heart", 3.2 * x, 4.8, 3.2 * z, way, 45, 5, 1.7)


def helm(k):
    """A keep for a head: battlements, one window with an eye in it, and a gate full of teeth."""
    b, m, h = k.b, k.m, "helm"
    b(h, "cit_r", -6.6, .2, -6.4, 13.2, 10.4, 11.6)
    m(h, "cit_r", 5.4, -2.6, -5.4, 3, 9.6, 9.8)
    m(h, "war_r", 7.4, -.8, -3.6, 1.8, 6, 6.4)
    b(h, "war_r", -5.4, -1.2, -7.4, 10.8, 9.4, 2)
    # the window, deep in the wall, with a rim of agate
    b(h, "black", -4.2, 1.4, 4.7, 8.4, 7.2, 1)
    b(h, "cit_r", -7.4, 8.2, 2.4, 14.8, 3, 5)
    m(h, "cit_r", 4, .6, 3.6, 3.2, 8.4, 3.4)
    m(h, "cit_l", 3.5, 1.4, 4.6, .8, 7, 2.7)
    b(h, "cit_l", -4, 7.8, 4.6, 8, .8, 3)
    b(h, "cit_l", -4, .7, 4.6, 8, .8, 2.7)
    # his brow leans over it
    m(h, "war_r", .2, 9.2, 4.6, 5.6, 2, 3.2, ("z", -22.5))
    # the gate
    b(h, "black", -3.7, -4, 2.4, 7.4, 4.6, 3.6)
    b(h, "cit_g", -3, -3.4, 3.2, 6, 3.4, 3)
    b(h, "cit_r", -5, -6.4, -4.4, 10, 2.8, 11)
    m(h, "cit_r", 3.6, -4.6, 1, 2.6, 5.4, 6)
    for x, high in ((-3, 2.6), (-1.1, 3.4), (.9, 3), (2.6, 2.4)):
        b(h, "cit_l", x - .1, .6 - high, 5.7, 1.1, high, 1.1)
    for x, high in ((-2.1, 2.2), (0, 2.8), (1.8, 2)):
        b(h, "cit_l", x - .1, -4, 5.6, 1.1, high, 1.1)
    # battlements all round
    for x in (-7.4, -2.6, 2.2):
        b(h, "war_r", x + .4, 11, 4.4, 4.4, 2.8, 2.8)
        b(h, "war_r", x + .4, 10.4, -7, 4.4, 2.8, 2.6)
    for z in (-2.6, 1):
        m(h, "war_r", 4.8, 10.4, z - .2, 2.6, 2.8, 2.6)
    # and what grows out of them: his crown
    k.spike(h, 0, 9, -1.6, "+y", 0, 11.4, 5.2)
    k.pick(h, 3.2, 9, -1.8, "+y", 22.5, 9.4, 3.8)
    k.pick(h, 4.4, 9, -2.4, "+y", 45, 7.8, 3)
    k.spike(h, 0, 9, -4, "+yz", -22.5, 8.8, 3.6)
    k.pick(h, 2.4, 9, -4.6, "+yz", -45, 7.8, 2.8)
    k.spike(h, 0, 4, -8, "-z", 22.5, 6, 3)
    k.pick(h, 3.4, 1.6, -8, "-z", -22.5, 4.8, 2.4)


def eye(k):
    """What looks out of the window."""
    k.disc("eye", "cit_g", 0, 3.1, -.4, 1)
    k.disc("eye", "cit_a", 0, 2.1, .3, .7)
    k.disc("eye", "cit_g", 0, 1.35, .7, .6)
    k.b("eye", "black", -.5, -1.5, 1.1, 1, 3, .45)


def tower(k, bone, s):
    """A bastion at his shoulder: a round tower that hangs in the air, with a spire of crystal."""
    k.octa(bone, "cit_r", 5.8, -5.4, 11)
    k.octa(bone, "war_r", 6.6, 4.6, 2.4)
    k.octa(bone, "war_r", 4.6, -7.6, 2.6)
    k.octa(bone, "cit_l", 6.1, 3.4, .9)
    k.octa(bone, "cit_l", 6.1, -5.8, .8)
    for i in range(4):
        x, z = ((1, 0), (0, 1), (-1, 0), (0, -1))[i]
        k.b(bone, "war_r", 5.4 * x - 1.4, 6.8, 5.4 * z - 1.4, 2.8, 2.6, 2.8)
        k.b(bone, "war_r", 5.4 * x - 1.4, 6.8, 5.4 * z - 1.4, 2.8, 2.6, 2.8, ("y", 45, (0, 6.8, 0)))
        # slits, behind which it is light
        wide, deep = (.4, 1.5) if x else (1.5, .4)
        k.b(bone, "black", 5.7 * x - (.5 if x else 1.3), -2.2, 5.7 * z - (.5 if z else 1.3), 1 if x else 2.6, 5, 1 if z else 2.6)
        k.b(bone, "cit_g", 6.1 * x - wide / 2, -1.6, 6.1 * z - deep / 2 if x else 6.1 * z - wide / 2, wide if x else deep, 3.8, deep if x else wide)
    k.spike(bone, 0, 6, 0, "+y", 0, 13, 5)
    k.spike(bone, s * 2.4, 6, 0, "+y", s * 22.5, 9, 3.4)
    k.spike(bone, -s * 2, 6, 1, "+y", -s * 22.5, 7, 2.8)
    k.spike(bone, 0, 6, -2, "+yz", -22.5, 8, 3)
    k.spike(bone, 0, -6.6, 0, "-y", 0, 8, 3.8)
    k.spike(bone, s * 2, -6, 0, "-y", s * 22.5, 5.4, 2.6)
    k.spike(bone, -s * 2, -6, 0, "-y", -s * 22.5, 4.8, 2.4)


def fist(k, bone, s):
    """A fist of stone, as large as a man, split off at the wrist. It looks to +z and its thumb is on the inner side."""
    def put(mat, x, y, z, w, h, d, r=None):
        k.b(bone, mat, x if s > 0 else -x - w, y, z, w, h, d, r if s > 0 else k._mirror(r))
    put("cit_r", -6, -5.4, -5.6, 12, 11, 9.8)
    put("cit_r", -6.8, -3.6, -4.6, 13.6, 7.4, 7.6)
    put("war_r", -5, 5, -4.6, 10, 1.4, 7.8)
    for i, x in enumerate((-6.4, -3.1, .2, 3.5)):
        high = (0, .6, .5, -.2)[i]
        put("war_r", x, .4 + high, 3.4, 3, 4.6, 4.4)
        put("cit_r", x + .1, -4.8 + high, 3.8, 2.8, 5.4, 3.6)
        k.spike(bone, s * (x + 1.5), 3.4 + high, 7, "+z", 22.5, 3.6, 2)
    # his thumb
    put("cit_r", -8, -4.6, 1, 3, 4, 6.2)
    put("war_r", -7.4, -5.8, 4.6, 5.4, 2.8, 3.8)
    put("war_r", -4.8, -4.2, -7.4, 9.6, 8.4, 2)
    # crystals over the back of the hand
    k.spike(bone, s * 1.6, 5, -1.6, "+y", s * 22.5, 9, 3.4)
    k.spike(bone, -s * 2, 5, -2.4, "+y", 0, 6.6, 2.8)
    k.spike(bone, s * 5, 2, -2, "+x" if s > 0 else "-x", 22.5, 6.4, 2.8)
    k.spike(bone, 0, 5, -3.6, "+yz", -22.5, 6, 2.6)
    # The bands where it was split. The picture begins at the middle of the wrist; seen from the north x grows to the left.
    near, far = .4, 15.6
    for x in (-4, 0):
        for y in (-3.6, 0):
            u, v = (near, far) if x < 0 else (far, near), (far, near) if y < 0 else (near, far)
            k.sheet(bone, "cit_cut", (x, y, -7.5), (x + 4, y + 3.6, -7.5), {"north": (u[0], v[0], u[1], v[1])})


def point(k):
    """Below he ends in a point, as long as a man."""
    k.octa("point", "cit_r", 6.4, -1.6, 4.4)
    k.octa("point", "war_r", 5, -3.4, 2.4)
    k.octa("point", "cit_l", 6.7, .2, .8)
    k.spike("point", 0, -2, 0, "-y", 0, 17.4, 6)
    for i, (x, z) in enumerate(((1, 0), (0, 1), (-1, 0), (0, -1))):
        if x:
            k.spike("point", 2.8 * x, -2.4, 0, "-y", 22.5 * x, 11.4, 3.6)
            k.spike("point", 4 * x, -.6, 0, "-y", 45 * x, 8, 2.8)
        else:
            k.spike("point", 0, -2.4, 2.8 * z, "-yz", 22.5 * z, 10.6, 3.4)
            k.spike("point", 0, -.6, 4 * z, "-yz", 45 * z, 7.4, 2.8)


def cannon(k, bone):
    """A long crystal in two rings of stone. It shoots along +y."""
    k.b(bone, "cit_a", -1.9, -7.6, -1.9, 3.8, 14, 3.8)
    k.b(bone, "cit_a", -1.35, 6, -1.35, 2.7, 2.6, 2.7)
    k.b(bone, "cit_g", -.75, 8.2, -.75, 1.5, 2, 1.5)
    k.b(bone, "cit_l", -1.2, -9.4, -1.2, 2.4, 2, 2.4)
    for y, r, high in ((-5.6, 2.7, 2.4), (.6, 2.8, 1.8)):
        k.b(bone, "cit_r", -r, y, -r, 2 * r, high, 2 * r)
        k.b(bone, "war_r", -r * .98, y + .2, -r * .98, 1.96 * r, high - .4, 1.96 * r, ("y", 45, (0, y, 0)))


CANNONS = 6
# How much larger his head is than the rest of him.
HEAD = 1.15


def draw(fury):
    k = Fort(SCALE)
    k.swap = FURY if fury else {}
    # The middle of the ball, about which he turns when he rolls, is so high over the floor when he lies on it.
    k.bone("core", None, 0, 0, 0)
    k.bone("heart", "core", 0, 0, 0)
    k.bone("helm", "core", 0, 13, 3)
    # His eye can leave its window.
    k.bone("eye", "core", 0, 13 + 5 * HEAD, 3 + 6.6 * HEAD)
    k.bone("point", "core", 0, -13, 0)
    for name, sx, sz in SHELLS:
        k.bone(name, "core", 0, 0, 0)
    k.pair("tower", "core", 19, 9, -2)
    k.pair("fist", "core", 21, -8, 10)
    for i in range(CANNONS):
        k.bone("cannon%d" % (i + 1), "core", 0, 0, 0)
    k.b("core", "cit_g", -1, -1, -1, 2, 2, 2)
    heart(k)
    k.zoom = HEAD
    helm(k)
    eye(k)
    k.zoom = 1
    point(k)
    for i, (name, sx, sz) in enumerate(SHELLS):
        shell(k, name, sx, sz, 1750 + i)
    for tag, s in (("_r", 1), ("_l", -1)):
        tower(k, "tower" + tag, s)
        fist(k, "fist" + tag, s)
    for i in range(CANNONS):
        cannon(k, "cannon%d" % (i + 1))
    return k


# The four shells: two gates in front, and two behind that become his cloak.
SHELLS = (("gate_r", 1, 1), ("gate_l", -1, 1), ("wall_r", 1, -1), ("wall_l", -1, -1))


# ---------------------------------------------------------------- what he plays with


def prism(k, c, light=None):
    """One of the crystals at the edge of the table that throw his light on, dark or with the light in it."""
    k.bone(c, None, 0, 0, 0)
    k.swap = {"cit_a": light, "cit_l": light} if light else {}
    k.octa(c, "cit_r", 6.4, FOOT, 2.6)
    k.octa(c, "war_r", 4.8, FOOT + 2.2, 2)
    k.octa(c, "cit_a", 3.7, FOOT + 3, 20)
    k.octa(c, "cit_a", 2.7, FOOT + 22.6, 3)
    k.octa(c, "cit_l", 1.4, FOOT + 25.4, 2.6)
    for x, way, angle, long, wide in ((2.6, "+y", 22.5, 12, 3.2), (-2.4, "+y", -22.5, 9, 3), (4, "+y", 45, 7, 2.4), (-3.8, "+y", -45, 8, 2.6)):
        k.spike(c, x, FOOT + 2, 0, way, angle, long, wide)
    k.spike(c, 0, FOOT + 2, 2.4, "+yz", 22.5, 10, 3)
    k.spike(c, 0, FOOT + 2, -2.4, "+yz", -22.5, 8, 2.8)
    k.swap = {}


def singer(k, voice):
    """A crystal that sings, in any colour. The deeper its voice, the larger it is: three of them, from deep to high."""
    c = "singer%d" % voice
    k.bone(c, None, 0, 0, 0)
    r, high = ((7.4, 13), (4.6, 18), (2.5, 22))[voice]
    k.octa(c, "cit_r", (10, 7.4, 5.6)[voice], FOOT, 2.8)
    first = len(k.boxes[c])
    k.octa(c, "cit_w", r, FOOT + 2.4, high)
    k.octa(c, "cit_w", r * .7, FOOT + 2.2 + high, 2.6)
    k.octa(c, "cit_w", r * .36, FOOT + 4.6 + high, 2.4)
    if voice == 0:
        around = ((5.4, 22.5, 11, 6), (6.4, 45, 9, 4.6))
    elif voice == 1:
        around = ((3.4, 22.5, 13, 4), (4, 45, 8, 3))
    else:
        around = ((2.2, 0, 17, 2.4), (3, 22.5, 14, 2.2), (3.4, 45, 9, 2))
    for x, angle, long, wide in around:
        for s in (1, -1):
            k.spike(c, s * x, FOOT + 2, 0, "+y", s * angle, long * (1 if s > 0 else .82), wide, "cit_w", "cit_w")
            k.spike(c, 0, FOOT + 2, s * x, "+yz", s * angle, long * (.72 if s > 0 else .92), wide, "cit_w", "cit_w")
    _tints(k.boxes[c][first:])


def stalactite(k):
    """What comes down from the vault and stays where it falls: as thick as three men, and it ends in a point, which is
    24 units under the middle of the model."""
    c = "spike"
    k.bone(c, None, 0, 0, 0)
    for mat, r, y, high in (("cit_l", 1.8, -24, 3), ("cit_a", 3.6, -21.4, 4.4), ("cit_a", 5.4, -17.4, 5), ("cit_a", 7, -12.8, 6.4), ("cit_r", 8.4, -7, 9),
                            ("war_r", 9.2, 1.4, 7), ("cit_r", 8.6, 8, 7), ("cit_r", 10, 14, 6), ("war_r", 9.4, 19, 2.6)):
        k.octa(c, mat, r, y, high)
    for i, (x, z) in enumerate(((1, 0), (0, 1), (-1, 0), (0, -1))):
        way = ("+x", "+z", "-x", "-z")[i]
        k.spike(c, 4 * x, -7 + 2 * (i % 2), 4 * z, way, -45, 11, 3.8)
        k.spike(c, 6.6 * x, 6 + 4 * (i % 2), 6.6 * z, way, -45 if i % 2 else 45, 7.4, 3)
    # where it broke off one sees its bands
    near, far = .4, 13
    for x in (-9, 0):
        for z in (-9, 0):
            u, v = (far, near) if x < 0 else (near, far), (near, far) if z < 0 else (far, near)
            k.sheet(c, "cit_cut", (x, 21.7, z), (x + 9, 21.7, z + 9), {"up": (u[0], v[0], u[1], v[1])})


def thorn(k, c):
    """Crystals that break out of the floor."""
    k.bone(c, None, 0, 0, 0)
    k.spike(c, 0, FOOT - .01, 0, "+y", 0, 15, 5)
    for x, z, way, angle, long, wide in ((3.4, 1, "+y", 22.5, 11.4, 3.6), (-3.2, -1, "+y", -22.5, 12.4, 3.8), (4.6, -1.4, "+y", 45, 7.4, 2.8), (-4.8, 1.2, "+y", -45, 8, 2.8),
                                         (.6, 3.2, "+yz", 22.5, 9.6, 3.2), (-.6, -3.2, "+yz", -22.5, 10.4, 3.4)):
        k.spike(c, x, FOOT, z, way, angle, long, wide)


def wave(k, c):
    """A piece of a ring of crystals that runs over the floor. It is a block wide and stands on its middle."""
    k.bone(c, None, 0, 0, 0)
    for x, way, angle, long, thick in ((-6.6, "+y", -22.5, 10, 3), (-3.6, "+yz", 22.5, 14, 3.4), (-.4, "+y", 0, 11, 3), (2.7, "+yz", 22.5, 15.4, 3.6), (6.2, "+y", 22.5, 11, 3.2)):
        k.spike(c, x, 0, 0, way, angle, long, thick)


def chip(k, c):
    """What flies about when a crystal breaks."""
    k.bone(c, None, 0, 0, 0)
    k.spike(c, 0, -3, 0, "+y", 0, 7.6, 2.6)
    k.spike(c, 0, 2, 0, "-y", 0, 6, 2.1)


def stone(k):
    """The same when a rock does."""
    k.bone("stone", None, 0, 0, 0)
    k.b("stone", "cit_r", -3, -2.4, -2.6, 6, 5, 5)
    k.b("stone", "war_r", -2, -3, -3.4, 4.6, 4.4, 6)
    k.b("stone", "cit_a", -1.6, 1.4, -1.4, 3, 2, 3)


def tree(k):
    """What grows out of his heart in the end: a trunk with its boughs. Its crowns and its blossoms are models of
    their own."""
    c = "tree"
    k.bone(c, None, 0, 0, 0)
    for r, y, high in ((4.4, 0, 2.6), (3.2, 2, 6), (2.6, 7.4, 6), (2, 12.8, 6), (1.4, 18.4, 6)):
        k.octa(c, "cit_a", r, FOOT + y, high)
    for i, (x, z) in enumerate(((1, 0), (0, 1), (-1, 0), (0, -1))):
        way = ("+x", "+z", "-x", "-z")[i]
        k.spike(c, 2.4 * x, FOOT + 1.6, 2.4 * z, way, -22.5, 7, 3.2, "cit_a", "cit_a")
        k.spike(c, 1.4 * x, FOOT + 8.6 + 2.6 * (i % 2), 1.4 * z, way, 45, 13, 2.5, "cit_a", "cit_a")
    c = "crown"
    k.bone(c, None, 0, 0, 0)
    for i, way in enumerate(("+x", "+z", "-x", "-z")):
        for angle, long, wide in ((-22.5, 9, 3), (0, 12, 3.6), (22.5, 13.4, 3.4), (45, 12.6, 3.6)):
            k.spike(c, 0, 0, 0, way, angle, long * (1 if (i + angle // 22) % 2 else .86), wide, "cit_w", "cit_w")
    for way, angle in (("+y", 22.5), ("+y", -22.5), ("+yz", 22.5), ("+yz", -22.5), ("+y", 0)):
        k.spike(c, 0, 0, 0, way, angle, 13.8 if angle else 15.4, 3.4, "cit_w", "cit_w")
    _tints(k.boxes[c])
    c = "bloom"
    k.bone(c, None, 0, 0, 0)
    k.octa(c, "cit_g", 2.9, -2.9, 5.8)
    for i, way in enumerate(("+x", "+z", "-x", "-z")):
        for angle, long in ((0, 8.4), (45, 7), (-45, 6)):
            k.spike(c, 0, 0, 0, way, angle, long * (1 if i % 2 else .86), 2.6, "cit_l", "cit_g")
    for way, long in (("+y", 8.6), ("-y", 5.4)):
        k.spike(c, 0, 0, 0, way, 0, long, 2.8, "cit_l", "cit_g")


def light():
    """A beam, one block long, in two pieces of any colour: a glow that is lit from above, so what looks down is left
    out, and the thread in its middle. The middle of the beam is the middle of the model."""
    glow = []
    for turn in (None, ("z", 45), ("z", -45)):
        e = plane("ray", -8, 0, -8, 16, 0, 16, turn)
        glow.append({**e, "faces": {"up": e["faces"]["up"]}})
    e = plane("ray", 0, -8, -8, 0, 16, 16)
    glow.append({**e, "faces": {side: {**face, "rotation": 90} for side, face in e["faces"].items()}})
    picture("cavern_glow", {"ray": "mchosting:item/legendy/r_cit_ray"}, _tints(glow))
    faces = {side: {"uv": [2, 0, 5, 16], "texture": "#core"} for side in ("up", "down", "east", "west")}
    for side in ("east", "west"):
        faces[side]["rotation"] = 90
    thread = {"from": [7, 7, 0], "to": [9, 9, 16], "light_emission": 15, "faces": faces}
    picture("cavern_thread", {"core": "mchosting:item/legendy/r_cit_vg"}, _tints([thread]))
    for name in ("glow", "thread", "singer0", "singer1", "singer2", "crown"):
        _tinted("cavern_" + name)


def things():
    k = Fort(1)
    prism(k, "prism")
    prism(k, "prism_lit", "cit_g")
    prism(k, "fury_prism_lit", "cit_vg")
    for voice in range(3):
        singer(k, voice)
    stalactite(k)
    for draw_one in (thorn, wave, chip):
        draw_one(k, draw_one.__name__)
        k.swap = FURY
        draw_one(k, "fury_" + draw_one.__name__)
        k.swap = {}
    stone(k)
    tree(k)
    k.write("cavern", table=False)
    light()


def build():
    borrow(CAMP, "war_r")
    borrow(CRATER, "krag_o", "krag_d")
    paint()
    draw(True).write(KEY + "_fury")
    os.remove(os.path.join(legendy_rigs.TABLES, KEY + "_fury.txt"))
    draw(False).write(KEY)
    things()


if __name__ == "__main__":
    build()
