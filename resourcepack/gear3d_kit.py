"""Tools for the things players wear as real 3D: hats, armour, gloves, boots, capes and pets (see gear3d.py).

Measures are pixels of the player's skin. The figure looks towards -z, its right hand is at +x and heights grow upwards.
A piece is worn in one of these places, each with its own zero:

    head    0,0,0 is the neck; the head itself is -4..4, 0..8, -4..4
    body    0,0,0 is the ground under the player; the trunk is -4..4, 12..24, -2..2
    arm     0,0,0 is the right shoulder joint; the arm is -1..3, -10..2, -2..2 and +x points away from the body
    leg     0,0,0 is the ground under the right leg; the leg is -2..2, 0..12, -2..2 and +x points away from the body

A box is painted in one of two ways: with a material (every side gets a picture of its own, with a bevel, a rim and the
wear of that material) or with a picture that its two broad sides show (a feather, a flame). Then every side that can be
seen gets the soft shade of its neighbours, and what is hidden for good is left out.

Since 1.21.11 a box of a model may turn around all three axes by any angle, around x first, then y, then z.
"""

import math
import random

import numpy as np
from PIL import Image

from legendy_armor_kit import CORNER, SIDES, along, angles, turned, unit
from wings3d_kit import mix, ramp, rgb, smooth

__all__ = ["CORNER", "along", "angles", "mix", "ramp", "rgb", "smooth", "turned", "unit"]

T = 4  # texture pixels for one pixel of the skin
SMALL = {"north": "n", "south": "s", "east": "e", "west": "w", "up": "u", "down": "d"}
FLIP = np.diag([-1.0, 1.0, 1.0])


# ---- parts -----------------------------------------------------------------------------------------------


class Skin:
    """A material or a picture (with its frames when it moves), and how it is laid on a box."""

    __slots__ = ("mat", "frames", "rect", "rim", "edge", "tone")

    def __init__(self, mat=None, frames=None, rect=None, rim=None, edge=1.0, tone=0.0):
        self.mat, self.frames, self.rect, self.rim, self.edge, self.tone = mat, frames, rect, rim, edge, tone


class Box:
    """twin: the box this one is the mirror image of; ghost: throws no shade and hides nothing (a light, a flame);
    card: what the boxes of one slice have in common, None for the others; part: the part of an animal that it moves with."""

    __slots__ = ("skin", "at", "half", "m", "sides", "light", "twin", "ghost", "whole", "card", "part")

    def __init__(self, skin, at, size, m, sides="nsewud", light=0, ghost=False, whole=False):
        self.skin, self.at, self.half, self.m = skin, np.array(at, float), np.array(size, float) / 2, m
        self.sides, self.light, self.ghost, self.whole, self.twin, self.card, self.part = sides, light, ghost, whole, None, None, ""

    def mirrored(self):
        sides = "".join({"e": "w", "w": "e"}.get(s, s) for s in self.sides)
        box = Box(self.skin, self.at * (-1, 1, 1), self.half * 2, FLIP @ self.m @ FLIP, sides, self.light, self.ghost, self.whole)
        box.twin = self
        box.part = self.part[:-1] + {"p": "l", "l": "p"}[self.part[-1]] if self.part[-2:] in ("_p", "_l") else self.part
        return box


def shape_of(turn):
    return turned(*turn) if isinstance(turn, tuple) else turn


class Piece:
    """shadow: what the deepest corners of the piece turn to; part: what is added now moves with this part of an animal, ""
    being its body. The mirror image of something in "wing_p" belongs to "wing_l"."""

    def __init__(self, seed=1, shadow="#1c0714"):
        self.boxes, self.rnd, self.shadow, self.part = [], random.Random(seed), shadow, ""

    def add(self, box, pair=False):
        box.part = self.part
        self.boxes.append(box)
        if pair:
            self.boxes.append(box.mirrored())
        return box

    def box(self, mat, at, size, turn=(0, 0, 0), pair=False, sides="nsewud", light=0, rim=None, edge=1.0, tone=0.0, ghost=False):
        """A box of a material: its middle, its size, its turn. rim: (material, edges) paints a border on the broad
        sides, edges being some of "udew" as seen on the picture; edge: how strong the bevel is; tone: lighter or darker."""
        return self.add(Box(Skin(mat, rim=rim, edge=edge, tone=tone), at, size, shape_of(turn), sides, light, ghost), pair)

    def shoulders(self, first):
        """The boxes from number `first` on are the pauldrons: they move with the arms (Gear.java), the right one with the right
        arm and the left one with the left."""
        for box in self.boxes[first:]:
            box.part = "bark_p" if box.at[0] > 0 else "bark_l"

    def skirt(self, first):
        """The boxes from number `first` on hang from the belt: they gather up over legs that walk, which would go through them
        (Gear.java)."""
        for box in self.boxes[first:]:
            box.part = "fartuch"

    def picture(self, frames, at, size, turn=(0, 0, 0), pair=False, sides="ns", light=0, rect=None, ghost=True, whole=False):
        """A box whose broad sides show a picture (or its live frames), the narrow ones its outer pixels."""
        return self.add(Box(Skin(None, frames, rect), at, size, shape_of(turn), sides, light, ghost, whole), pair)

    def slice(self, image, at, way, face=(0, 0, 1), thick=0.4, curve=0.0, lift=0.0, roll=0.0, scale=1.0, thin=0.4, pair=False,
              sides="nsewu", light=0, longest=10, m=None):
        """A shape with one run of pixels in every row (a feather, a blade, a petal), its picture drawn with the tip up. It
        starts at `at`, points along `way` and its broad side looks to `face`; `curve` bends it sideways by that many
        degrees up to the tip, `lift` bends the tip towards `face`. Its broad sides are whole pictures, one for every bend;
        with "e", "w" and "u" in `sides` it also gets the narrow sides along its exact outline, which is what makes it look
        thick and most of what it costs to draw. Returns the place and the turn of the tip."""
        alpha = np.asarray(image)[..., 3] > 0
        h, w = alpha.shape
        step = scale / T
        start = along(way, face, roll) if m is None else m
        spine, axis = [np.array(at, float)], []
        parts = max(1, round(h / longest)) if curve or lift else 1
        ends = [round(h * i / parts) for i in range(parts + 1)]  # rows counted from the root
        lap = 0.16 if parts > 1 else 0.0  # the parts overlap a little, so that no light falls through a bend
        for near, far in zip(ends, ends[1:]):
            t = ((near + far) / 2 / h) ** 1.4
            turn = start @ turned(0, 0, curve * t) @ turned(lift * t, 0, 0)
            for _ in range(near, far):
                axis.append(turn)
                spine.append(spine[-1] + turn @ (0, step, 0))
        rows = []
        for y in range(h):
            run = np.flatnonzero(alpha[y])
            rows.append((int(run[0]), int(run[-1]) + 1) if len(run) else None)
        broad, narrow = "".join(s for s in sides if s in "ns"), "".join(s for s in sides if s not in "ns")
        first = len(self.boxes)

        def part(near, far, x0, x1, faces, deep, ghost):
            """The rows near..far (from the root) and the columns x0..x1."""
            m1 = axis[near]
            middle = (spine[near] + spine[far]) / 2 + m1 @ (((x0 + x1) / 2 - w / 2) * step, 0, 0)
            self.picture(image, middle, ((x1 - x0) * step, (far - near) * step + lap, deep), m1, pair, faces, light, (x0, h - far, x1, h - near), ghost)

        for near, far in zip(ends, ends[1:]):
            used = [rows[h - 1 - d] for d in range(near, far) if rows[h - 1 - d]]
            if not used:
                continue
            deep = thick * (1 - thin * (near + far) / 2 / h)
            part(near, far, min(r[0] for r in used), max(r[1] for r in used), broad, deep, True)
            d = near
            while d < far:
                run, end = rows[h - 1 - d], d + 1
                while end < far and rows[h - 1 - end] == run:
                    end += 1
                if run:
                    above = rows[h - 1 - end] if end < h else None
                    wider = above is None or above[0] > run[0] or above[1] < run[1]
                    part(d, end, *run, narrow if wider else narrow.replace("u", ""), deep, False)
                d = end
        for box in self.boxes[first:]:
            box.card = first, box.twin is not None
        return spine[-1], axis[-1]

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

    def horn(self, mats, points, wide, thin, n=6, pair=False, flat=1.0, face=(0, 0, 1), roll=0, bulge=0.0, ribs=False, tip=True, light=0,
             edge=0.5):
        """A bent rod that gets thinner and ends in a point: a horn, a claw, a cord. mats: one material or a list spread
        along it; flat < 1 squeezes it to a blade; ribs: eight edges instead of four."""
        spots = self.path(points, n) if len(points) > 2 else [np.array(p, float) for p in points]
        n, mats = len(spots) - 1, [mats] if isinstance(mats, str) else mats
        for i, (a, b) in enumerate(zip(spots, spots[1:])):
            t = i / max(1, n - 1)
            w = wide + (thin - wide) * t + bulge * math.sin(math.pi * t)
            m = along(b - a, face, roll)
            long = float(np.linalg.norm(b - a))
            name = mats[min(len(mats) - 1, int(t * len(mats)))]
            for spin in (0, 45) if ribs else (0,):
                k = 0.92 if ribs else 1.0
                self.box(name, (a + b) / 2, (w * k, long + w * 0.24 - spin * 0.001, w * k * flat), m @ turned(0, spin, 0), pair, light=light,
                         edge=edge)
        if tip:
            m = along(spots[-1] - spots[-2], face, roll)
            if flat > 0.8:
                self.box(mats[-1], spots[-1], (thin * 0.74,) * 3, m @ CORNER, pair, light=light, edge=0)
            else:
                self.box(mats[-1], spots[-1], (thin * 0.7071, thin * 0.7071, thin * flat), m @ turned(0, 0, 45), pair, light=light, edge=0)
        return spots

    def round(self, mat, at, r, h, turn=(0, 0, 0), pair=False, edge=0.6, tone=0.0, light=0):
        """A slab with eight sides: four boxes across each other, each a hair lower, so that their tops do not fight."""
        m = shape_of(turn)
        d, long = r * 2 * 0.3827, r * 2 * 0.9239
        for k, size in enumerate(((long, h, d), (d, h - 0.05, long), (long, h - 0.1, d), (d, h - 0.15, long))):
            self.box(mat, at, size, m if k < 2 else m @ turned(0, 45, 0), pair, edge=edge, tone=tone, light=light)

    def gem(self, at, size, turn=(0, 0, 0), stone="ruby", frame="gold", deep=1.0, pair=False, light=9):
        """A cut stone standing on its corner in a frame of metal; it looks along -z of its turn."""
        m = shape_of(turn)
        at = np.array(at, float)
        r = size * 0.7071
        self.box(frame, at, (r * 1.36, r * 1.36, deep * 0.8), m @ turned(0, 0, 45), pair)
        self.box(stone, at - m @ (0, 0, deep * 0.32), (r, r, deep * 0.8), m @ turned(0, 0, 45), pair, light=light)
        self.box(stone, at - m @ (0, 0, deep * 0.62), (r * 0.56, r * 0.56, deep * 0.7), m @ turned(0, 0, 45), pair, light=light, tone=0.14)

    def moved(self, by=(0, 0, 0), m=None, about=(0, 0, 0)):
        """Turns the whole piece around `about`, then moves it."""
        m, about = np.eye(3) if m is None else m, np.array(about, float)
        for b in self.boxes:
            b.at, b.m = m @ (b.at - about) + about + by, m @ b.m
        return self

    def put(self, other, at=(0, 0, 0), m=None, pair=False, size=1.0):
        """Adds another piece: turned by m, its zero at `at`; pair: its mirror image on the other side too."""
        m, first = np.eye(3) if m is None else m, len(self.boxes)
        for b in other.boxes:
            self.add(Box(b.skin, m @ b.at * size + at, b.half * 2 * size, m @ b.m, b.sides, b.light, b.ghost, b.whole), pair)
            if b.card is not None:
                for box in self.boxes[-1 - pair :]:
                    box.card = first, box.twin is not None, b.card
        return self


# ---- materials -------------------------------------------------------------------------------------------


def _cells(w, h, size, rnd):
    """Irregular cells: for every pixel the number of its cell, and whether it is on the cell's upper or lower edge."""
    ox, oy = rnd.randrange(size), rnd.randrange(size)
    y, x = np.mgrid[0:h, 0:w]
    row = (y + oy) // size
    shift = np.array([rnd.randrange(size) for _ in range(row.max() + 2)])
    col = (x + ox + shift[row]) // size
    tones = np.array([[rnd.uniform(-1, 1) for _ in range(col.max() + 2)] for _ in range(row.max() + 2)])
    return tones[row, col], (y + oy) % size == 0, (y + oy) % size == size - 1


def _noise(w, h, rnd, k=2):
    grid = np.array([[rnd.uniform(-1, 1) for _ in range(w // k + 2)] for _ in range(h // k + 2)])
    y, x = np.mgrid[0:h, 0:w]
    return grid[y // k, x // k]


def _stone(v, w, h, rnd, side):
    tone, top, low = _cells(w, h, 4, rnd)
    return v + tone * 0.13 + np.where(top & (tone > 0.2), 0.1, 0) - np.where(low & (tone < 0), 0.08, 0)


def _lacquer(v, w, h, rnd, side):
    y, x = np.mgrid[0:h, 0:w]
    v = v + _noise(w, h, rnd, 3) * 0.045
    if min(w, h) >= 7 and side in "nsew":
        k = x + y * 0.7
        start = rnd.uniform(0.18, 0.42) * (w + h * 0.7)
        v = v + np.where(abs(k - start) < 1.3, 0.16, 0) + np.where(abs(k - start - 3.4) < 0.7, 0.09, 0)
    return v


def _metal(v, w, h, rnd, side):
    y, x = np.mgrid[0:h, 0:w]
    long, wide = (x, w) if w >= h else (y, h)
    beat, phase = rnd.uniform(7, 11), rnd.uniform(0, 6)
    v = v + 0.13 * np.sin(long * 2 * math.pi / beat + phase) + _noise(w, h, rnd, 2) * 0.03
    if min(w, h) >= 9:  # a line engraved along the edge
        d = np.minimum(np.minimum(x, w - 1 - x), np.minimum(y, h - 1 - y))
        v = v - np.where(d == 2, 0.2, 0) + np.where(d == 3, 0.1, 0)
    return v


def _cloth(v, w, h, rnd, side):
    y, x = np.mgrid[0:h, 0:w]
    return v + 0.11 * np.sin(x * 2 * math.pi / rnd.uniform(6, 9) + rnd.uniform(0, 6)) + _noise(w, h, rnd, 2) * 0.03


def _plain(v, w, h, rnd, side):
    return v + _noise(w, h, rnd, 2) * 0.05


def _cut(v, w, h, rnd, side):
    """A cut stone: a bright facet in its upper left corner with a small glint in it, a dark one across from it."""
    y, x = np.mgrid[0:h, 0:w]
    k = (x / max(1, w - 1) + y / max(1, h - 1)) / 2
    v = v + np.where(k < 0.3, 0.14, np.where(k > 0.72, -0.2, 0)) + _noise(w, h, rnd, 2) * 0.04
    glint = (x + y >= 1) & (x + y <= max(1, min(w, h) // 4)) if min(w, h) >= 4 else np.zeros((h, w), bool)
    return np.where(glint, 1.0, v)


def _facet(v, w, h, rnd, side):
    """Ice or glass cut along its length: two bright faces and a dark one that meet in a shining line, a crack inside."""
    y, x = np.mgrid[0:h, 0:w]
    long, wide, across, down = (h, w, x, y) if h >= w or side not in "nsew" else (w, h, y, x)
    ridge = wide * rnd.uniform(0.38, 0.62) + (down - long / 2) * rnd.uniform(-0.12, 0.12)
    v = v + np.where(across < ridge, 0.1, -0.1) + _noise(w, h, rnd, 2) * 0.03
    if wide >= 4:
        v = v + np.where(np.abs(across - ridge) < 0.6, 0.3, 0)
        k = down + across * rnd.choice((-0.8, 0.8))
        for at in (rnd.uniform(0.15, 0.4), rnd.uniform(0.6, 0.9)):
            v = v + np.where(np.abs(k - at * long) < 0.6, 0.16, 0) - np.where(np.abs(k - at * long - 1.4) < 0.6, 0.08, 0)
    return v


def _frosted(v, w, h, rnd, side):
    """Steel in the cold: white frost creeps over it from its upper edge."""
    y, _ = np.mgrid[0:h, 0:w]
    v = _metal(v, w, h, rnd, side)
    if side not in "nsew" or min(w, h) < 5:
        return v
    reach = 1.2 + 0.22 * h * (0.5 + 0.5 * _noise(w, 1, rnd, 2)[0])
    return np.where(y < reach, 0.93 + 0.05 * _noise(w, h, rnd, 1), np.where(y < reach + 1, v - 0.12, v))


def _fur(v, w, h, rnd, side):
    """Thick fur: every column is a hair after the other, dark at its root and bright at its tip."""
    out = np.zeros((h, w))
    for x in range(w):
        y, tone = -rnd.randrange(7), rnd.uniform(-0.05, 0.05)
        while y < h:
            long = rnd.randrange(5, 10)
            for i in range(max(0, -y), min(long, h - y)):
                out[y + i, x] = tone + (i / long - 0.5) * 0.3 - (0.1 if i == 0 else 0)
            y += long
    return v + out


def _scales(v, w, h, rnd, side):
    """Small round scales in rows that lie over each other."""
    y, x = np.mgrid[0:h, 0:w]
    row, line = y // 3, y % 3
    k = (x + 2 * (row % 2) + rnd.randrange(4)) % 4
    round_ = np.where(line == 0, 0.02, np.where(line == 1, np.where(k == 1, 0.2, np.where(k == 3, -0.12, 0.06)), np.where((k == 1) | (k == 2), 0.04, -0.26)))
    return v + round_ + _noise(w, h, rnd, 3) * 0.05


def _laced(v, w, h, rnd, side):
    """Lacquered strips side by side, each held by a row of stitches, like the armour of a samurai."""
    y, x = np.mgrid[0:h, 0:w]
    k = x % 4
    v = v + np.where(k == 0, -0.24, np.where(k == 1, 0.1, 0))
    return np.where((k == 2) & (y % 3 != 2), 0.98, np.where((k == 3) & (y % 3 != 2), v - 0.12, v)) + _noise(w, h, rnd, 2) * 0.03


def _wood(v, w, h, rnd, side):
    """Bark: grooves along it that split and close, a knot here and there."""
    y, x = np.mgrid[0:h, 0:w]
    long, wide, across, down = (h, w, x, y) if h >= w or side not in "nsew" else (w, h, y, x)
    bend = rnd.uniform(0.5, 1.4) * np.sin(down * 2 * math.pi / rnd.uniform(11, 19) + rnd.uniform(0, 6))
    k = np.round(across + bend + rnd.randrange(4)).astype(int) % 4
    v = v + np.where(k == 0, -0.26, np.where(k == 1, 0.12, 0)) + _noise(w, h, rnd, 2) * 0.09
    if wide >= 9 and long >= 9:
        cx, cy = rnd.uniform(0.3, 0.7) * w, rnd.uniform(0.3, 0.7) * h
        r = np.hypot(x - cx, (y - cy) * 0.7)
        v = np.where(r < 1.1, 0.12, np.where(r < 2.1, 0.66, np.where(r < 2.9, 0.26, v)))
    return v


def _leafy(v, w, h, rnd, side):
    """Moss or leaves: small clumps, light above and dark below."""
    tone, top, low = _cells(w, h, 3, rnd)
    return v + tone * 0.18 + np.where(top, 0.12, 0) - np.where(low, 0.16, 0) + _noise(w, h, rnd, 1) * 0.06


def _enamel(v, w, h, rnd, side):
    """White enamel or marble: smooth, with a pale vein and a soft shine."""
    y, x = np.mgrid[0:h, 0:w]
    v = v + _noise(w, h, rnd, 4) * 0.03
    if min(w, h) >= 7 and side in "nsew":
        k = x * rnd.uniform(0.4, 0.9) + y + 1.3 * np.sin(x * 0.7 + rnd.uniform(0, 6))
        v = v - np.where(np.abs(k - rnd.uniform(0.35, 0.8) * (w + h) * 0.8) < 0.6, 0.12, 0)
        k = x + y * 0.8
        v = v + np.where(np.abs(k - rnd.uniform(0.2, 0.4) * (w + h * 0.8)) < 1.2, 0.09, 0)
    return v


def _sky(v, w, h, rnd, side):
    """The night sky: clouds of light drift over it, single stars shine in it."""
    v = v * 0.4 + 0.12 + _noise(w, h, rnd, 5) * 0.16 + _noise(w, h, rnd, 3) * 0.1 + _noise(w, h, rnd, 1) * 0.03
    grid = np.array([[rnd.random() for _ in range(w)] for _ in range(h)])
    return np.where(grid > 0.982, 1.0, np.where(grid > 0.955, v + 0.24, v))


def _skin(v, w, h, rnd, side):
    """The skin of a bat's wing: folds along it and fine veins."""
    y, x = np.mgrid[0:h, 0:w]
    v = v + 0.09 * np.sin(x * 2 * math.pi / rnd.uniform(5, 8) + y * 0.15 + rnd.uniform(0, 6)) + _noise(w, h, rnd, 2) * 0.05
    k = (x * rnd.uniform(0.5, 0.8) + y + rnd.randrange(7)) % 9
    return v - np.where(k < 1, 0.14, 0) + np.where((k >= 1) & (k < 2), 0.06, 0)


GRAINS = {"stone": _stone, "lacquer": _lacquer, "metal": _metal, "cloth": _cloth, "plain": _plain, "cut": _cut, "facet": _facet,
          "frosted": _frosted, "fur": _fur, "scales": _scales, "laced": _laced, "wood": _wood, "leafy": _leafy, "enamel": _enamel,
          "sky": _sky, "skin": _skin}


class Names(dict):
    """What drawings call their materials. Two of them must not mean different things by one name: the later one would repaint
    the earlier one."""

    def __setitem__(self, name, look):
        assert self.get(name, look) == look, f"there is another material called {name}"
        super().__setitem__(name, look)

    def update(self, more):
        for name, look in more.items():
            self[name] = look


# name -> tones from dark to light, its grain, how much darker its lower end is, how strong its bevel is. A set adds its own.
MATERIALS = Names({
    "obsidian": (("#0c0910", "#17121c", "#251e2b", "#382e3e", "#514355", "#78687a"), "stone", 0.24, 0.9),
    "gold": (("#5a2807", "#93500f", "#cb841a", "#f1b22e", "#ffd960", "#fff6bc"), "metal", 0.26, 1.0),
    "silver": (("#26303f", "#4a5a72", "#7a8da8", "#afc0d6", "#dce8f4", "#ffffff"), "metal", 0.26, 1.0),
    "ruby": (("#6a0410", "#a80a1a", "#dc1a28", "#ff3034", "#ff5a4c", "#ffc8b0"), "cut", 0.2, 0.2),
    "sapphire": (("#062a78", "#0c4cb8", "#1a7cf0", "#38a0ff", "#68c4ff", "#e0f8ff"), "cut", 0.2, 0.25),
    "leather": (("#24100a", "#3e1e10", "#5e3018", "#824826", "#a86a3c", "#d09a62"), "lacquer", 0.2, 0.7),
    "bloom": (("#a85c10", "#e09018", "#ffc030", "#ffdc58", "#fff08c", "#ffffff"), "plain", 0.1, 0.4),
    "black": (("#050408", "#0a080d", "#110e15", "#19151e", "#231e29", "#2e2835"), "plain", 0.2, 0.3),
})


def dress(mat, w, h, side, rnd, edge=1.0, tone=0.0, span=None):
    """The picture of one side of a box, before the shade of its neighbours. span: how light it is at its upper and at its
    lower end, for a side that is only a part of something bigger."""
    tones, grain, fall, bevel = MATERIALS[mat]
    y, x = np.mgrid[0:h, 0:w]
    down = (y + 0.5) / h
    if span:
        v = span[0] + (span[1] - span[0]) * down
    elif side in "nsew":
        v = 0.6 - fall * down * min(1.0, 0.45 + h / 24)
    else:
        v = np.full((h, w), 0.66 if side == "u" else 0.24)
    v = GRAINS[grain](v, w, h, rnd, side) + tone
    b = bevel * edge
    if b and side != "d":
        if h >= 3:
            v = v + np.where(y == 0, 0.26 * b, 0) - np.where(y == h - 1, 0.2 * b if side != "u" else -0.12 * b, 0)
        if w >= 3:
            v = v + np.where(x == 0, 0.13 * b, 0) + np.where(x == w - 1, (-0.12 if side != "u" else 0.1) * b, 0)
        if w >= 6 and h >= 6:  # the inner line that makes the edge look bent
            v = v - np.where((y == 1) & (x > 0) & (x < w - 1), 0.05 * b, 0)
    pal = np.array([rgb(c) for c in tones], float)
    k = np.clip(v, 0, 1) * (len(tones) - 1)
    low = np.floor(k).astype(int)
    part = np.round((k - low) * 2) / 2  # half steps between the tones: clear like pixel art, yet soft
    high = np.minimum(low + 1, len(tones) - 1)
    return pal[low] * (1 - part[..., None]) + pal[high] * part[..., None]


def border(picture, rim, side, rnd):
    """A painted rim of another material along some edges of a broad side, with its shade on the plate."""
    mat, edges = rim[0], rim[1]
    thick = rim[2] if len(rim) > 2 else 1
    h, w = picture.shape[:2]
    if side not in "nsew" or min(w, h) < 3 * thick + 2:
        return picture
    trim = dress(mat, w, h, side, rnd, 0.6, 0.06)
    y, x = np.mgrid[0:h, 0:w]
    far = np.full((h, w), 99)
    for name, d in (("u", y), ("d", h - 1 - y), ("w", x), ("e", w - 1 - x)):
        if name in edges:
            far = np.minimum(far, d)
    out = np.where((far < thick)[..., None], trim, picture)
    return np.where((far == thick)[..., None], out * 0.62, out)


# ---- light -----------------------------------------------------------------------------------------------


def _rays(n=30):
    out = []
    for i in range(n):
        r, a = math.sqrt((i + 0.5) / n), i * 2.39996
        out.append((r * math.cos(a), math.sqrt(1 - r * r), r * math.sin(a)))
    return np.array(out)


RAYS = _rays()
REACH = 6.0


class Walls:
    """The boxes that hide and shade, ready for quick questions."""

    def __init__(self, boxes):
        self.at = np.array([b.at for b in boxes]).reshape(-1, 3)
        self.half = np.array([b.half for b in boxes]).reshape(-1, 3)
        self.m = np.array([b.m for b in boxes]).reshape(-1, 3, 3)
        self.r = np.linalg.norm(self.half, axis=1)
        self.part = np.array([b.part for b in boxes], dtype=object)

    def near(self, middle, r, skip):
        k = np.linalg.norm(self.at - middle, axis=1) < self.r + r
        if skip is not None:
            k[skip] = False
        return np.flatnonzero(k)

    def inside(self, points, k):
        if not len(k):
            return np.zeros(len(points), bool)
        local = np.einsum("nki,kij->nkj", points[:, None] - self.at[k], self.m[k])
        return (np.abs(local) < self.half[k] - 0.015).all(2).any(1)

    def _look(self, points, normal, tangent, k, off):
        """Rays from points of a side in all the directions it can be seen from: whether they hit a box, and how near."""
        rays = RAYS @ np.stack([tangent, normal, np.cross(normal, tangent)])
        start = points + normal * off
        p = np.einsum("nki,kij->nkj", start[:, None] - self.at[k], self.m[k])  # n k 3
        d = np.einsum("ri,kij->rkj", rays, self.m[k])  # r k 3
        d = np.where(np.abs(d) < 1e-9, 1e-9, d)
        a = (-self.half[k] - p[:, None]) / d[None]
        c = (self.half[k] - p[:, None]) / d[None]
        near, far = np.minimum(a, c).max(3), np.maximum(a, c).min(3)
        return (far > np.maximum(near, 0)) & (near < REACH), near

    def open(self, points, normal, tangent, k):
        """How open the sky is above points of a side: 1 in the open, less in corners and under other parts."""
        if not len(k):
            return np.ones(len(points))
        hit, near = self._look(points, normal, tangent, k, 0.08)
        return 1 - np.where(hit, 1 - np.clip(near, 0, REACH) / REACH, 0).max(2).mean(1)

    def hidden(self, points, normal, tangent, k):
        """Whether nobody can look at these points of a side: hardly any ray gets away from any of them."""
        return len(k) > 0 and self._look(points, normal, tangent, k, 0.03)[0].any(2).mean(1).min() > 0.93


def brightness(n):
    """How bright the game draws a side with this normal, on average over all the ways a player may turn."""
    out = 0
    for i in range(12):
        c, s = math.cos(i * math.pi / 6), math.sin(i * math.pi / 6)
        x, z = n[0] * c - n[2] * s, n[0] * s + n[2] * c
        light = sum(max(0, (lx * x + n[1] + lz * z) / 1.2369) for lx, lz in ((0.2, -0.7), (-0.2, 0.7)))
        out += min(1, 0.4 + 0.6 * light) / 12
    return out


def straight(normal):
    """The game knows six directions only: it lights a slanted side like the nearest straight one."""
    out = np.zeros(3)
    k = int(np.argmax(np.abs(np.round(normal, 4))))
    out[k] = math.copysign(1, normal[k])
    return out


def lean(normal):
    """How much brighter a slanted side has to be painted, so that it looks lit by its own direction."""
    return 1 + (brightness(normal) / brightness(straight(normal)) - 1) * 0.9


# ---- baking ----------------------------------------------------------------------------------------------


class Face:
    __slots__ = ("box", "side", "picture", "live", "spot", "flip")

    def __init__(self, box, side, picture, live, flip=False):
        self.box, self.side, self.picture, self.live, self.flip, self.spot = box, side, picture, live, flip, None


def _cut_out(frame, rect, side, deep):
    """What a side of a box with a picture shows. The picture's left column is at -x of the box."""
    x0, y0, x1, y1 = rect
    p = frame[y0:y1, x0:x1]
    if side == "s":
        return p
    if side == "n":
        return p[:, ::-1]
    if side in "ew":
        return np.repeat(p[:, -1:] if side == "e" else p[:, :1], deep, 1)
    return np.repeat(p[:1] if side == "u" else p[-1:], deep, 0)


def untie(boxes, near=0.02):
    """Two sides of different boxes that lie in one plane would flicker against each other: the smaller one moves out a
    hair, again and again until every side has a plane of its own."""
    for step in (0.045, 0.05, 0.057, 0.066, 0.045, 0.053, 0.071, 0.048, 0.061, 0.043, 0.055, 0.069, 0.047, 0.059, 0.073):
        n = len(boxes)
        m = np.array([b.m for b in boxes])
        at, half = np.array([b.at for b in boxes]), np.array([b.half for b in boxes])
        card = [b.card for b in boxes]
        moved = False
        ways = np.concatenate([np.concatenate([m[:, :, a], -m[:, :, a]]) for a in range(3)])  # 6 n sides: axis, sign, box
        box = np.tile(np.arange(n), 6)
        axis = np.repeat(np.arange(3), 2 * n)
        far = np.einsum("ij,ij->i", ways, at[box]) + half[box, axis]
        for a, b in np.argwhere(np.triu((ways @ ways.T > 0.9999) & (np.abs(far[:, None] - far) < near), 1)):
            p, q = box[a], box[b]
            if p == q or card[p] is not None and card[p] == card[q] or not _meet(at, half, m, p, q, axis[a], axis[b]):
                continue
            k, e = (p, a) if np.prod(np.delete(half[p], axis[a])) <= np.prod(np.delete(half[q], axis[b])) else (q, b)
            boxes[k].half = boxes[k].half.copy()
            boxes[k].half[axis[e]] += step / 2
            boxes[k].at = boxes[k].at + ways[e] * step / 2
            moved = True
        if not moved:
            break


def _meet(at, half, m, p, q, a, b):
    """Whether two rectangles in one plane overlap: side a of box p and side b of box q."""
    u = [m[p][:, i] for i in range(3) if i != a]
    v = [m[q][:, i] for i in range(3) if i != b]
    hu, hv = [half[p][i] for i in range(3) if i != a], [half[q][i] for i in range(3) if i != b]
    gap = at[q] - at[p]
    for w in u + v:
        reach = sum(h * abs(k @ w) for h, k in zip(hu, u)) + sum(h * abs(k @ w) for h, k in zip(hv, v))
        if abs(gap @ w) > reach - 0.05:
            return False
    return True


class Baked:
    """A finished piece: its faces with their places on the still sheet and on the live one."""

    def __init__(self, piece, under=()):
        untie(piece.boxes)
        self.boxes, self.faces, self.shadow = piece.boxes, [], np.array(rgb(piece.shadow), float)
        solid = [b for b in piece.boxes if not b.ghost]
        number = {id(b): i for i, b in enumerate(solid)}
        walls = Walls(solid + list(under))
        done = {}
        for n, b in enumerate(piece.boxes):
            skip = number.get(id(b))
            for name in SIDES:
                side = SMALL[name]
                if side not in b.sides:
                    continue
                normal, u, v = (np.array(k, float) for k in SIDES[name])
                hu, hv, hn = abs(u) @ b.half, abs(v) @ b.half, abs(normal) @ b.half
                if min(hu, hv) < 0.02:
                    continue
                out, across, over = b.m @ normal, b.m @ u, b.m @ v
                middle = b.at + out * hn
                r = math.hypot(hu, hv)
                close = walls.near(middle, r + 0.05, skip)
                close = close[walls.part[close] == b.part]  # a part that moves away hides nothing
                if not b.whole and len(close):
                    a, c = (np.linspace(-0.93, 0.93, int(min(12, 4 + 3 * k))) for k in (hu, hv))
                    spots = middle + out * 0.03 + np.outer(np.repeat(c * hv, len(a)), over) + np.outer(np.tile(a * hu, len(c)), across)
                    if walls.inside(spots, close).all():
                        continue
                    a, c = np.meshgrid((-0.9, 0, 0.9), (-0.9, 0, 0.9))
                    spots = middle + np.outer(c.ravel() * hv, over) + np.outer(a.ravel() * hu, across)
                    far = walls.near(middle, r + REACH, skip)
                    if walls.hidden(spots, out, across, far[walls.part[far] == b.part]):
                        continue
                if b.twin is not None:  # the mirror image shows the picture of its twin the other way round
                    other = {"e": "w", "w": "e"}.get(side, side)
                    twin = done.get((id(b.twin), other))
                    if twin is not None:
                        self.faces.append(Face(n, name, twin, None, True))
                        continue
                face = self._paint(b, side, n, hu, hv, hn, middle, out, across, over, walls, skip, r)
                done[id(b), side] = face
                face.box, face.side = n, name
                self.faces.append(face)
        self._pack()

    def _paint(self, b, side, n, hu, hv, hn, middle, out, across, over, walls, skip, r):
        skin = b.skin
        w, h = max(1, round(hu * 2 * T)), max(1, round(hv * 2 * T))
        rnd = random.Random(n * 7 + "nsewud".index(side))
        if skin.mat is None:
            frames = skin.frames if isinstance(skin.frames, list) else [skin.frames]
            rect = skin.rect or (0, 0, frames[0].width, frames[0].height)
            pictures = [_cut_out(np.asarray(f), rect, side, h if side in "ud" else w) for f in frames]
            if len(pictures) > 1:
                return Face(n, side, None, pictures)
            picture = pictures[0].astype(float)
            alpha = picture[..., 3:]
            picture = picture[..., :3]
            if side in "ew":
                picture = picture * (0.86 if side == "e" else 1.04)
        else:
            picture, alpha = dress(skin.mat, w, h, side, rnd, skin.edge, skin.tone), None
            if skin.rim:
                picture = border(picture, skin.rim, side, rnd)
        h, w = picture.shape[:2]
        close = walls.near(middle, r + REACH, skip)
        nu, nv = min(8, max(2, round(hu * 2) + 1)), min(8, max(2, round(hv * 2) + 1))
        for reach in (0.9, 0.35):  # of a narrow band between two edgings only the middle can be seen
            a, c = np.linspace(-reach, reach, nu), np.linspace(-reach, reach, nv)
            spots = middle + np.outer(np.repeat(c * hv, nu), over) + np.outer(np.tile(a * hu, nv), across)
            lost = walls.inside(spots + out * 0.03, close).reshape(nv, nu)
            if not lost.all():
                break
        sky = walls.open(spots, out, across, close).reshape(nv, nu)
        if lost.any() and not lost.all():  # a spot inside another box is seen by nobody: it takes the shade of those beside it
            row, column = np.indices((nv, nu)).reshape(2, -1)
            near = 1 / ((row[:, None] - row) ** 2 + (column[:, None] - column) ** 2 + 0.01) ** 2 * ~lost.ravel()
            even = walls.inside(spots + out * 0.03, close[np.abs(out @ walls.m[close]).max(1) > 0.97]).reshape(nv, nu)
            sky = np.where(lost, (near @ sky.ravel() / near.sum(1)).reshape(nv, nu) * np.where(even, 1, 0.55), sky)  # darker in a crease
        image = np.asarray(Image.fromarray(sky.astype(np.float32), "F").resize((w, h), Image.BILINEAR))
        s = np.clip(0.22 + 0.86 * image, 0, 1.04)[..., None]
        s = np.maximum(s, 1 - (1 - s) * (1 - max(0, b.light - 8) / 7))  # what glows lies in no shade
        s = np.round(s * 14) / 14  # shade in steps, like the rest of the drawing
        picture = (picture * s + self.shadow * (1 - np.minimum(s, 1)) * 0.6) * lean(out)
        picture /= np.maximum(1, picture.max(2, keepdims=True) / 255)
        if alpha is None:
            alpha = np.full((h, w, 1), 255.0)
        return Face(n, side, np.clip(np.concatenate([picture, alpha], 2), 0, 255).astype(np.uint8), None)

    def _pack(self):
        """Puts every picture once on a sheet whose sides are powers of two."""
        self.still = self.live = None
        for live in (False, True):
            tiles = {}
            for face in self.faces:
                f = face
                while isinstance(f.picture, Face):
                    f = f.picture
                if (f.live is not None) != live:
                    continue
                data = f.live if live else [f.picture]
                key = (data[0].shape, b"".join(p.tobytes() for p in data))
                face.spot = tiles.setdefault(key, [data, None])
            if not tiles:
                continue
            pad = 1 if live or any((p[0][..., 3] < 255).any() for p, _ in tiles.values()) else 0
            order = sorted(tiles.values(), key=lambda t: (-t[0][0].shape[0], -t[0][0].shape[1]))
            best = None
            for wide in (16, 32, 64, 128, 256, 512, 1024):
                x = y = tall = 0
                spots, fits = [], True
                for data, _ in order:
                    h, w = data[0].shape[0] + 2 * pad, data[0].shape[1] + 2 * pad
                    if w > wide:
                        fits = False
                        break
                    if x + w > wide:
                        x, y, tall = 0, y + tall, 0
                    spots.append((x + pad, y + pad))
                    x, tall = x + w, max(tall, h)
                if not fits:
                    continue
                high = 16
                while high < y + tall:
                    high *= 2
                if live:
                    high = wide = max(high, wide)  # frames of a live sheet are square
                elif high > wide:
                    continue  # the game would take a tall picture for a live one
                if best is None or wide * high < best[0] * best[1]:
                    best = wide, high, spots
            wide, high, spots = best
            frames = max(len(d) for d, _ in order)
            assert all(frames % len(d) == 0 for d, _ in order), "a live picture would jump at the end of its loop"
            sheets = []
            for i in range(frames):
                sheet = np.zeros((high, wide, 4), np.uint8)
                for (data, _), (x, y) in zip(order, spots):
                    p = data[i % len(data)]
                    h, w = p.shape[:2]
                    if pad:  # the outer pixels once more around it, so no clear line shows where the game rounds a corner
                        for dx, dy in ((-1, 0), (1, 0), (0, -1), (0, 1)):
                            q = sheet[y + dy : y + dy + h, x + dx : x + dx + w]
                            np.copyto(q, p, where=p[..., 3:] > 0)
                    sheet[y : y + h, x : x + w] = p
                sheets.append(Image.fromarray(sheet))
            for tile, spot in zip(order, spots):
                tile[1] = (*spot, tile[0][0].shape[1], tile[0][0].shape[0], wide, high)
            if live:
                self.live = sheets
            else:
                self.still = sheets[0]

    def place(self, face):
        """The middle of a face and the way it looks."""
        b, way = self.boxes[face.box], np.array(SIDES[face.side][0], float)
        normal = b.m @ way
        return b.at + normal * (np.abs(way) @ b.half), normal

    def extent(self):
        low, high = np.full(3, 1e9), np.full(3, -1e9)
        for b in self.boxes:
            low, high = np.minimum(low, b.at - b.half), np.maximum(high, b.at + b.half)
        return low, high

    def fit(self, most=2.0):
        """The middle of the piece and the model's units for one pixel of the skin, so that every box stays in -16..32."""
        low, high = self.extent()
        return (low + high) / 2, min(most, 23.9 / float(np.max(high - low) / 2 + 0.01))

    def model(self, still, live=None, at=None, wanted=None, flat=()):
        """A Minecraft model without display settings. at: its middle and the units for one pixel; wanted: the faces to
        draw, all of them if it is left out; flat: the numbers of boxes to draw without any thickness."""
        middle, size = at or self.fit()
        names = {}
        if self.still:
            names["a"] = still
        if self.live:
            names["b"] = live
        names["particle"] = still if self.still else live
        out = {}
        for face in self.faces if wanted is None else wanted:
            f, flips = face, False
            while isinstance(f.picture, Face):
                f, flips = f.picture, not flips
            x, y, w, h, wide, high = face.spot[1]
            left, right = (x + w, x) if flips else (x, x + w)
            uv = [left * 16 / wide, y * 16 / high, right * 16 / wide, (y + h) * 16 / high]
            out.setdefault(face.box, {})[face.side] = {"uv": rounded(uv, 4), "texture": "#b" if f.live else "#a"}
        elements = []
        for i, faces in sorted(out.items()):
            b = self.boxes[i]
            place = 8 + (b.at - middle) * size
            half = b.half * (size, size, 0.02 if i in flat else size)
            e = {"from": rounded(place - half), "to": rounded(place + half)}
            turn = rounded(angles(b.m), 2)
            if any(turn):
                e["rotation"] = {"origin": rounded(place), **dict(zip("xyz", turn))}
            if b.light:
                e["light_emission"] = b.light
            elements.append({**e, "faces": faces})
        return {"textures": names, "elements": elements}


def rounded(values, digits=3):
    return [int(v) if v == int(v) else v for v in (round(float(v), digits) + 0.0 for v in values)]
