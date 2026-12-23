"""Tools for armour made of real blocks (see legendy_armor_sets.py): boxes, horns, shards and rings that turn freely,
and a painter that gives every side of every box its own picture with worn edges and soft shade in the corners.

Measures are pixels of the player's skin. The figure looks towards -z and its right hand is at +x; heights grow upwards.
A piece is worn in one of these places, each with its own zero:

    head    0,0,0 is the neck; the head itself is -4..4, 0..8, -4..4
    body    0,0,0 is the ground under the player; the trunk is -4..4, 12..24, -2..2
    arm     0,0,0 is the right shoulder joint; the arm is -1..3, -10..2, -2..2 and +x points away from the body

Since 1.21.11 a box of a model may turn around all three axes by any angle ("rotation": {"x", "y", "z"}, around x first),
which is what makes round horns and slanted plates possible.
"""

import math
import random

import numpy as np
from PIL import Image

from legendy_rigs import MATERIALS

UNIT = 2      # texture pixels and model units for one pixel of the skin
SIDES = {     # normal, direction of u, direction of v (down the picture), as the game maps them
    "north": ((0, 0, -1), (-1, 0, 0), (0, -1, 0)), "south": ((0, 0, 1), (1, 0, 0), (0, -1, 0)),
    "east": ((1, 0, 0), (0, 0, -1), (0, -1, 0)), "west": ((-1, 0, 0), (0, 0, 1), (0, -1, 0)),
    "up": ((0, 1, 0), (1, 0, 0), (0, 0, 1)), "down": ((0, -1, 0), (1, 0, 0), (0, 0, -1))}


def _axis(axis, degrees):
    c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
    return np.array({"x": ((1, 0, 0), (0, c, -s), (0, s, c)), "y": ((c, 0, s), (0, 1, 0), (-s, 0, c)),
                     "z": ((c, -s, 0), (s, c, 0), (0, 0, 1))}[axis], float)


def turned(x=0, y=0, z=0):
    """The game's turn of a box: around x, then y, then z."""
    return _axis("z", z) @ _axis("y", y) @ _axis("x", x)


def angles(m):
    """The three angles of a turn, the opposite of turned()."""
    y = math.asin(max(-1., min(1., -m[2][0])))
    if abs(math.cos(y)) < 1e-6:
        return [math.degrees(math.atan2(-m[1][2], m[1][1])), math.degrees(y), 0.]
    return [math.degrees(v) for v in (math.atan2(m[2][1], m[2][2]), y, math.atan2(m[1][0], m[0][0]))]


def unit(v):
    v = np.array(v, float)
    return v / np.linalg.norm(v)


def along(way, side=(0, 0, 1), roll=0):
    """A turn that points the height of a box along `way`."""
    y = unit(way)
    x = np.cross(y, side)
    x = unit(x if np.linalg.norm(x) > 1e-3 else np.cross(y, (1, 0, 0)))
    m = np.stack([x, y, np.cross(x, y)], 1)
    return m @ _axis("y", roll)


class Box:
    __slots__ = ("mat", "at", "half", "m", "glow", "whole", "only", "soft")

    def __init__(self, mat, at, size, m, glow=False, whole=False, only=None, soft=False):
        self.mat, self.at, self.half, self.m = mat, np.array(at, float), np.array(size, float) / 2, m
        self.glow, self.whole, self.only, self.soft = glow, whole, only, soft

    def mirrored(self):
        flip = np.diag([-1., 1., 1.])
        only = self.only and tuple({"east": "west", "west": "east"}.get(s, s) for s in self.only)
        return Box(self.mat, self.at * (-1, 1, 1), self.half * 2, flip @ self.m @ flip, self.glow, self.whole, only, self.soft)


class Piece:
    """The boxes of one piece."""

    def __init__(self):
        self.boxes = []

    def add(self, box, pair=False):
        self.boxes.append(box)
        if pair:
            self.boxes.append(box.mirrored())
        return self

    def box(self, mat, at, size, turn=(0, 0, 0), pair=False, whole=False, only=None, soft=False):
        """A box: its middle, its size and its turn around the middle in degrees (or a matrix from along()).
        whole: a glowing side shows its whole picture; soft: no worn edges."""
        m = turned(*turn) if isinstance(turn, tuple) else turn
        return self.add(Box(mat, at, size, m, mat in GLOWING, whole, only, soft), pair)

    def path(self, points, n):
        """n + 1 places on a smooth curve through the given control points (a Bezier curve)."""
        pts = [np.array(p, float) for p in points]
        out = []
        for i in range(n + 1):
            t, row = i / n, pts
            while len(row) > 1:
                row = [a + (b - a) * t for a, b in zip(row, row[1:])]
            out.append(row[0])
        return out

    def horn(self, mats, points, wide, thin, n=8, pair=False, flat=1., side=(0, 0, 1), roll=0, bulge=0., rings=None):
        """A curved horn that gets thinner. mats: one material or a list spread along it; flat < 1 squeezes it to a blade."""
        spots = self.path(points, n)
        mats = [mats] if isinstance(mats, str) else mats
        for i, (a, b) in enumerate(zip(spots, spots[1:])):
            t = i / max(1, n - 1)
            w = wide + (thin - wide) * t + bulge * math.sin(math.pi * t)
            m = along(b - a, side, roll)
            long = float(np.linalg.norm(b - a))
            self.box(mats[min(len(mats) - 1, int(t * len(mats)))], (a + b) / 2, (w, long + w * .26, w * flat), m, pair, soft=True)
            if rings and i in rings:
                self.box(rings[i], a, (w * 1.22, w * .34, w * flat * 1.22), m, pair)
        return self

    def shard(self, mat, at, way, long, wide, tip=None, pair=False, roll=45, flat=1.):
        """A crystal: a prism standing on its edge with a pointed end."""
        way, at = unit(way), np.array(at, float)
        m = along(way, roll=roll)
        low = 0.
        for k, w, name in ((.6, 1, mat), (.16, .8, mat), (.13, .54, tip or mat), (.11, .28, tip or mat)):
            self.box(name, at + way * long * (low + k / 2), (wide * w, long * (k + .02), wide * w * flat), m, pair, soft=w < 1)
            low += k
        return self

    def round(self, mat, at, r, h, turn=(0, 0, 0), pair=False, inner=None):
        """A slab with eight sides: two boxes, one turned by 45 degrees (a shade lower, so their tops do not fight)."""
        m = turned(*turn) if isinstance(turn, tuple) else turn
        d = r * 2 * .3827 * 2 ** .5
        long = r * 2 * .9239
        for k, size in enumerate(((long, h, d * .98), (d * .98, h - .02, long), (long, h - .04, d * .98), (d * .98, h - .06, long))):
            self.box(mat, at, size, m if k < 2 else m @ _axis("y", 45), pair, soft=True)
        return self

    def flare(self, mat, at, top, low, h, thick=.6, pair=False, lining=None, hem=None, sides="nsew", turn=(0, 0, 0)):
        """A tube of cloth, open at both ends: `at` is the middle of its upper edge, top and low its width and depth."""
        m = turned(*turn) if isinstance(turn, tuple) else turn
        for s, way in (("n", (0, -1)), ("s", (0, 1)), ("e", (1, 0)), ("w", (-1, 0))):
            if s not in sides:
                continue
            i = 1 if way[1] else 0
            a, b = top[i] / 2, low[i] / 2
            wide = max(top[1 - i], low[1 - i])
            lean = math.degrees(math.atan2(b - a, h))
            long = math.hypot(b - a, h)
            t = turned(lean if way[1] < 0 else -lean, 0, 0) if way[1] else turned(0, 0, lean if way[0] > 0 else -lean)
            mid = np.array([way[0] * (a + b) / 2, -h / 2, way[1] * (a + b) / 2])
            size = (wide, long, thick) if way[1] else (thick, long, wide - .02)
            place = np.array(at, float) + m @ mid
            self.box(mat, place, size, m @ t, pair)
            if lining:
                back = mid - np.array([way[0], 0, way[1]]) * (thick * .5 + .06)
                self.box(lining, np.array(at, float) + m @ back, (size[0] - .1, long - .1, .1) if way[1] else (.1, long - .1, size[2] - .1), m @ t, pair)
            if hem:
                name, high = hem
                low_at = mid + t @ np.array([0, -long / 2 + high / 2, 0])
                grow = .14
                self.box(name, np.array(at, float) + m @ low_at, (size[0] + grow, high, size[2] + grow * 2) if way[1] else (size[0] + grow * 2, high, size[2] + grow), m @ t, pair)
        return self

    def band(self, mat, points, wide, thick, n=10, pair=False, side=(0, 0, 1), mats=None, narrow=None):
        """A ribbon along a curve; `side` is where its flat side looks."""
        spots = self.path(points, n)
        for i, (a, b) in enumerate(zip(spots, spots[1:])):
            t = i / max(1, n - 1)
            w = wide if narrow is None else wide + (narrow - wide) * t
            name = mats[min(len(mats) - 1, int(t * len(mats)))] if mats else mat
            self.box(name, (a + b) / 2, (w, float(np.linalg.norm(b - a)) + .5, thick), along(b - a, side(t) if callable(side) else side), pair, soft=True)
        return self

    def tufts(self, mat, spots, size, seed=1, pair=False, hang=0.):
        """Fur, moss or snow: loose tufts of slightly different sizes and leans."""
        rng = random.Random(seed)
        for x, y, z in spots:
            k = .8 + rng.random() * .45
            w, h, d = size
            self.box(mat, (x, y - hang * rng.random(), z), (w * k, h * (.8 + rng.random() * .5), d * k),
                     (rng.uniform(-9, 9), rng.uniform(-16, 16), rng.uniform(-9, 9)), pair)
        return self

    def moved(self, by=(0, 0, 0), m=None, about=(0, 0, 0)):
        """The same boxes somewhere else: turned around `about`, then moved."""
        m, about, out = np.eye(3) if m is None else m, np.array(about, float), Piece()
        for b in self.boxes:
            c = Box(b.mat, m @ (b.at - about) + about + by, b.half * 2, m @ b.m, b.glow, b.whole, b.only, b.soft)
            out.boxes.append(c)
        return out

    def extend(self, other, pair=False):
        for b in other.boxes:
            self.add(b, pair)
        return self


# ---- materials of our own ------------------------------------------------------------------------


def _hex(v):
    return tuple(bytes.fromhex(v))


def _blend(a, b, t):
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def _weave(base, dark, light, fold=7):
    """Silk: wide soft folds."""
    def paint(x, y, rng):
        wave = .5 + .5 * math.sin((x + .6 * math.sin(y * .35)) * 2 * math.pi / fold)
        c = _blend(_hex(dark), _hex(base), min(1, .35 + wave * .8))
        if wave > .9:
            c = _blend(c, _hex(light), .35)
        return _blend(c, _hex(dark), rng.random() * .1)
    return paint


def _forged(base, dark, light):
    """Hammered metal."""
    def paint(x, y, rng):
        c = _blend(_hex(base), _hex(dark), rng.random() * .22)
        if (x * 7 + y * 3 + (x // 3) * (y // 3)) % 13 == 0:
            c = _blend(c, _hex(light), .3)
        return c
    return paint


def _crust(base, dark, light, hot):
    """Black rock with a few thin burning cracks."""
    def paint(x, y, rng):
        c = _blend(_hex(base), _hex(dark), rng.random() * .45)
        if ((x // 2) * 5 + (y // 2) * 3) % 11 == 0:
            c = _blend(c, _hex(light), .28)
        if (x + (y // 3) * 2 + (y // 7) * 5) % 31 == 0 and y % 9 < 6:
            c = _hex(hot)
        return c
    return paint


KIT = {
    "rock_k": (_crust("423c46", "28232c", "655b6a", "f0701c"), .30),
    "rock_kd": (_crust("2f2a34", "1c1820", "4a4250", "b8420e"), .28),
    "steel": (_forged("5c5a68", "3c3a48", "9a98aa"), .30),
    "steel_d": (_forged("3a3844", "24222c", "6a6878"), .28),
    "brass": (_forged("d89a2c", "9a6414", "ffe08a"), .30),
    "horn_k": (_forged("40363c", "2a2228", "6e5e60"), .22),
    "horn_g": (_forged("6a5a44", "46392a", "a8946c"), .22),
    "cap_r": (_forged("c2302c", "9a2026", "ec6a52"), .26),
    "cap_o": (_forged("d9772c", "a9521c", "f8ae58"), .26),
    "bark_l": (_forged("7a5a3c", "553a24", "a8845a"), .26),
    "scrap": (_forged("6c7078", "484a54", "a4a8b0"), .30),
    "rust": (_forged("8a5234", "5e3420", "bc7c50"), .28),
    "fog": (_forged("4a3c78", "2e2350", "8a74c4"), .24),
    "silk_n": (_weave("3c5cb4", "233a80", "7ea2f0"), .22),
    "silk_d": (_weave("26346e", "161d42", "4a5cb4"), .22),
    "silk_s": (_weave("86b0f4", "5480cc", "cce2ff"), .20),
    "silk_w": (_weave("dbe8ff", "9dbbf4", "fbfdff"), .16),
    "silk_y": (_weave("ffc428", "dc9410", "ffec90"), .18),
    "fluff": (_forged("e4f0ff", "bcd4f4", "ffffff"), .22),
    "cryst": (_forged("58bcf8", "3494ea", "a4e2ff"), .10),
    "cryst_l": (_forged("90dcff", "62c2fa", "dcf7ff"), .06),
    "tooth": (_forged("f0e2bc", "cbb488", "fff8e0"), .16),
    "silver": (_forged("c6cfee", "98a4d0", "ffffff"), .22),
    "petal": (_weave("f0e0c4", "c8a888", "fff6e4", 5), .26),
}
SOFT = {"silk_n", "silk_d", "silk_w", "silk_y", "silk_s", "fluff", "petal", "void", "void_d", "cloth", "cloth_d", "leaf", "moss", "moss_d", "snow", "snow_d", "fur",
        "fur_l", "linen", "linen_d", "feather", "feather_d"}
GLOWING = {name for name, m in MATERIALS.items() if m[2]}
STILL = {**{k: (m[0], m[1]) for k, m in MATERIALS.items()}, **KIT}


# ---- moving pictures: name -> (frames, ticks for one frame) ----------------------------------------


def _noise(w, h, seed, cell):
    """Smooth noise that repeats at the edges."""
    rng = np.random.default_rng(seed)
    grid = rng.random((h // cell, w // cell))
    y, x = np.mgrid[0:h, 0:w] / cell
    y0, x0 = y.astype(int), x.astype(int)
    fy, fx = y - y0, x - x0
    fy, fx = fy * fy * (3 - 2 * fy), fx * fx * (3 - 2 * fx)
    gh, gw = grid.shape

    def at(a, b):
        return grid[a % gh, b % gw]
    top = at(y0, x0) * (1 - fx) + at(y0, x0 + 1) * fx
    low = at(y0 + 1, x0) * (1 - fx) + at(y0 + 1, x0 + 1) * fx
    return top * (1 - fy) + low * fy


def _palette(v, colors):
    """0..1 to colours, with hard steps between them like hand-made pixel art."""
    c = np.array([_hex(x) for x in colors], float)
    i = np.clip((v * len(colors)).astype(int), 0, len(colors) - 1)
    return np.dstack([c[i], np.full(v.shape, 255.)]).astype(np.uint8)


def lava(n=16, size=16):
    """Lava that runs down: two layers of noise at different speeds."""
    a, b = _noise(size, size, 5, 4), _noise(size, size, 9, 8)
    out = []
    for f in range(n):
        v = np.roll(a, f * size // n, 0) * .6 + np.roll(np.roll(b, 2 * f * size // n, 0), f * size // n, 1) * .55
        out.append(_palette(np.clip((v - .3) * 1.5, 0, .999), ("7a1c06", "b8330a", "e4500c", "ff6c12", "ff8a1e", "ffac34", "ffd85c")))
    return out


def ember(n=12, size=16):
    a = _noise(size, size, 3, 4)
    out = []
    for f in range(n):
        v = a * .4 + .42 + .2 * math.sin(2 * math.pi * f / n)
        out.append(_palette(np.clip(v, 0, .999), ("f05c0c", "ff7a14", "ff9a26", "ffb83c", "ffd860")))
    return out


def pulse(colors, beat, size=16):
    """A light that breathes with the given strengths."""
    a = _noise(size, size, 7, 4)
    return [_palette(np.clip(a * .35 + s * .75, 0, .999), colors) for s in beat]


def bolts(n=16, w=32, h=32, seed=1, reach=2, core="ffffff", mid="ffe640", rim=(255, 226, 90), rest=.3):
    """Lightning on glass: a new crooked line every frame or two, with some empty frames in between."""
    rng = random.Random(seed)
    out = []
    while len(out) < n:
        im = np.zeros((h, w, 4), np.uint8)
        if rng.random() > rest:
            for _ in range(rng.randint(1, reach)):
                x, y = rng.uniform(w * .2, w * .8), rng.uniform(0, h * .25)
                end, lean = rng.uniform(h * .6, h), rng.uniform(-.5, .5)
                line = []
                while y < end:
                    step = rng.uniform(2.5, 6)
                    nx = min(w - 3, max(2, x + rng.uniform(-5, 5) + lean * step))
                    for k in range(int(step * 2) + 1):
                        t = k / (step * 2)
                        line.append((x + (nx - x) * t, y + step * t))
                    if rng.random() < .3:        # a fork
                        bx, by, way = nx, y + step, rng.choice((-1, 1))
                        for k in range(rng.randint(5, 10)):
                            line.append((bx + way * k * .9, by + k * .55 + rng.uniform(-.4, .4)))
                    x, y = nx, y + step
                for r, color in ((2, (*rim, 70)), (1, (*_hex(mid), 230)), (0, (*_hex(core), 255))):
                    for px, py in line:
                        cx, cy = int(px), int(py)
                        for dy in range(-r, r + 1):
                            for dx in range(-r, r + 1):
                                if abs(dx) + abs(dy) <= r and 0 <= cx + dx < w and 0 <= cy + dy < h and im[cy + dy, cx + dx, 3] <= color[3]:
                                    im[cy + dy, cx + dx] = color
        out.append(im)
        if len(out) < n and im.any() and rng.random() < .45:
            faint = im.copy()
            faint[..., 3] = (faint[..., 3] * .45).astype(np.uint8)
            out.append(faint)
    return out


MOVING = {
    "lava": (lava(), 3), "ember": (ember(), 3),
    "heart": (pulse(("b81a34", "d8283e", "f0445a", "ff6a78", "ff98a0", "ffd0d0"),
                    (.18, .5, .8, .55, .3, .55, .72, .5, .34, .26, .22, .19, .17, .16, .16, .16)), 2),
    "volt": (pulse(("ffc414", "ffd428", "ffe444", "fff28a", "fffde0"), (.5, .3, .62, .44, .8, .5, .36, .7, .4, .56, .3, .74)), 2),
    "core": (pulse(("0c8cf4", "1cb0ff", "40d0ff", "84ecff", "d4fbff"),
                   [.42 + .3 * math.sin(i * math.pi / 8) for i in range(16)]), 3),
    "curse": (pulse(("8a2cf4", "a640ff", "c062ff", "dc98ff", "f8e0ff"),
                    [.42 + .3 * math.sin(i * math.pi / 8) for i in range(16)]), 3),
    "bolt1": (bolts(seed=4), 1), "bolt2": (bolts(seed=11), 1), "bolt3": (bolts(seed=23, reach=1), 1),
}
GLOWING |= set(MOVING)


# ---- the painter -----------------------------------------------------------------------------------


def _rays(n=26):
    """Directions of a half sphere around +y, closer to the middle more often."""
    out = []
    for i in range(n):
        r, a = math.sqrt((i + .5) / n), i * 2.39996
        out.append((r * math.cos(a), math.sqrt(1 - r * r), r * math.sin(a)))
    return np.array(out)


RAYS = _rays()


def shade(points, normal, tangent, boxes, reach=7.):
    """How open the sky is above points of a side: 1 in the open, less in corners and under other plates."""
    other = np.cross(normal, tangent)
    rays = RAYS @ np.stack([tangent, normal, other])
    start = points + normal * .12
    dark = np.zeros((len(points), len(rays)))
    for b in boxes:
        p = (start - b.at) @ b.m
        d = rays @ b.m
        if (np.abs(p) - b.half).max(1).min() > reach:
            continue
        with np.errstate(divide="ignore", invalid="ignore"):
            a = (-b.half - p[:, None]) / d[None]
            c = (b.half - p[:, None]) / d[None]
        near, far = np.minimum(a, c), np.maximum(a, c)
        near, far = np.nanmax(near, 2), np.nanmin(far, 2)
        hit = (far > np.maximum(near, 0)) & (near < reach)
        dark = np.maximum(dark, np.where(hit, 1 - np.clip(near, 0, reach) / reach * .75, 0))
    return 1 - dark.mean(1)


def inside(points, boxes):
    out = np.zeros(len(points), bool)
    for b in boxes:
        out |= (np.abs((points - b.at) @ b.m) < b.half - .02).all(1)
    return out


def lit(n):
    """How bright the game draws a side with this normal, on average over all the ways a player may turn."""
    out = 0
    for i in range(12):
        c, s = math.cos(i * math.pi / 6), math.sin(i * math.pi / 6)
        x, z = n[0] * c - n[2] * s, n[0] * s + n[2] * c
        light = sum(max(0, (lx * x + n[1] + lz * z) / 1.2369) for lx, lz in ((.2, -.7), (-.2, .7)))
        out += min(1, .4 + .6 * light) / 12
    return out


def paint(mat, w, h, side, seed, sky, lean=1., soft=False):
    """The picture of one side: the material, light on the upper edge, wear on the others, shade from the neighbours.
    lean: the game lights a slanted side as if it were straight, so the difference is painted."""
    draw, depth = STILL[mat]
    rng = random.Random(seed)
    ox, oy = rng.randrange(64), rng.randrange(4) * 4
    hard = mat not in SOFT and not soft
    if soft:
        depth *= .35
    out = np.zeros((h, w, 3))
    for y in range(h):
        for x in range(w):
            light = 1.08 if side == "up" else .9 if side == "down" else 1.12 - depth * y / max(h - 1, 7)
            edge = 0
            if hard and w > 2 and h > 2:
                if y == 0 and side != "down" or side == "up" and (x in (0, w - 1) or y == h - 1):
                    edge = .3
                elif y == h - 1:
                    light -= .16
                elif x in (0, w - 1):
                    edge = .1
            out[y, x] = [v * light * (1 + edge * .5) + edge * 58 for v in draw(x + ox, y + oy, rng)]
    gy, gx = np.linspace(0, sky.shape[0] - 1, h), np.linspace(0, sky.shape[1] - 1, w)
    y0, x0 = np.minimum(gy.astype(int), sky.shape[0] - 2), np.minimum(gx.astype(int), sky.shape[1] - 2)
    fy, fx = (gy - y0)[:, None], (gx - x0)[None]
    s = (sky[y0][:, x0] * (1 - fy) * (1 - fx) + sky[y0][:, x0 + 1] * (1 - fy) * fx
         + sky[y0 + 1][:, x0] * fy * (1 - fx) + sky[y0 + 1][:, x0 + 1] * fy * fx)
    return np.clip(out * ((.4 + .72 * s) * lean)[..., None], 0, 255).astype(np.uint8)


class Sheet:
    """One picture that holds the sides of all boxes of a piece."""

    def __init__(self, wide):
        self.wide, self.tiles, self.x, self.y, self.row = wide, [], 0, 0, 0

    def add(self, picture):
        h, w = picture.shape[:2]
        if self.x + w > self.wide:
            self.x, self.y, self.row = 0, self.y + self.row, 0
        spot = (self.x, self.y)
        self.tiles.append((spot, picture))
        self.x, self.row = self.x + w, max(self.row, h)
        return spot

    def image(self):
        high = 16
        while high < self.y + self.row:
            high *= 2
        side = max(self.wide, high)
        out = np.zeros((side, side, 4), np.uint8)
        for (x, y), p in self.tiles:
            out[y:y + p.shape[0], x:x + p.shape[1], :3] = p
            out[y:y + p.shape[0], x:x + p.shape[1], 3] = 255
        return Image.fromarray(out)


def bake(piece, solid=(), wide=128, name="piece"):
    """Quads and the picture of a piece. solid: boxes of the body, which hide sides and throw shade but are not drawn.
    A quad: 4 corners (pixels of the skin), 4 texture places (0..1), the normal, the picture (None = the sheet), glow."""
    sheet, quads = Sheet(wide), []
    walls = [b for b in piece.boxes if min(b.half) > .05 and b.mat not in ("bolt1", "bolt2", "bolt3")]
    everything = walls + list(solid)
    jobs = []
    for i, b in enumerate(piece.boxes):
        others = [o for o in everything if o is not b]
        for side, (n, u, v) in SIDES.items():
            if b.only and side not in b.only:
                continue
            n, u, v = (np.array(k, float) for k in (n, u, v))
            hu, hv, hn = abs(u) @ b.half, abs(v) @ b.half, abs(n) @ b.half
            if min(hu, hv) < .03:
                continue
            nu, nv = max(2, min(6, int(hu) + 2)), max(2, min(6, int(hv) + 2))
            gu, gv = np.linspace(-.94, .94, nu), np.linspace(-.94, .94, nv)
            local = np.array([n * hn + u * hu * a + v * hv * c for c in gv for a in gu])
            world = local @ b.m.T + b.at
            normal = b.m @ n
            straight = np.zeros(3)      # the game knows six directions only
            k = int(np.argmax(np.abs(normal)))
            straight[k] = math.copysign(1, normal[k])
            lean = 1 + (lit(normal) / lit(straight) - 1) * .85
            if not b.whole and inside(world + normal * .03, others).all():
                continue
            corners = [b.m @ (n * hn + u * hu * a + v * hv * c) + b.at for a, c in ((-1, -1), (-1, 1), (1, 1), (1, -1))]
            if b.mat in MOVING or b.glow:
                pw, ph = 16., 16.
                if not b.whole:
                    pw, ph = min(16., hu * 2 * UNIT), min(16., hv * 2 * UNIT)
                quads.append([corners, [(0, 0), (0, ph / 16), (pw / 16, ph / 16), (pw / 16, 0)], straight, b.mat, True])
                continue
            sky = shade(world, normal, b.m @ u, others).reshape(nv, nu)
            w, h = max(1, round(hu * 2 * UNIT)), max(1, round(hv * 2 * UNIT))
            jobs.append((h, w, b.mat, side, i * 7 + list(SIDES).index(side), sky, corners, straight, lean, b.soft))
    for h, w, mat, side, seed, sky, corners, straight, lean, soft in sorted(jobs, key=lambda j: (-j[0], -j[1])):
        x, y = sheet.add(paint(mat, w, h, side, seed, sky, lean, soft))
        quads.append([corners, (x, y, w, h), straight, None, False])
    image = sheet.image()
    size = image.width
    for q in quads:
        if q[3] is None:
            x, y, w, h = q[1]
            q[1] = [(x / size, y / size), (x / size, (y + h) / size), ((x + w) / size, (y + h) / size), ((x + w) / size, y / size)]
    return quads, image
