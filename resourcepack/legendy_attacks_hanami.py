"""Shapes of the cherry blade (Hanami): petals, whole blossoms, a folding fan, a silk ribbon and the tree they all come
from. See `legendy_attacks.py`.

A petal is deep pink where it was fixed, almost white at its notched tip, and has a thin rim the colour of wine, so it
shows on grass and on stone. Everything that moves here is made of such petals; the only straight, white line is the cut
itself.
"""

import math

import numpy as np

from legendy_attack_kit import (UPRIGHT, bands, crossed, face, fbm, flat, over, paint, plane, sheet_of, shining, soft, standing, strip, swatches, swath, swept,
                                tilted, tone, box)

RIM = (150, 40, 92)
FOOT, MIDDLE, TIP = (222, 82, 142), (255, 158, 202), (255, 232, 243)
BACK = ((188, 62, 118), (236, 128, 178), (250, 178, 212))  # the side of a petal that is turned away from the light
SILK = ((0, 255, 120, 186, 0), (.18, 255, 122, 188, .3), (.5, 255, 158, 208, .54), (.8, 255, 208, 232, .76), (1, 255, 248, 252, .96))
STEEL = ((0, 255, 150, 200, 0), (.22, 255, 150, 200, .5), (.55, 255, 214, 234, .95), (.8, 255, 244, 249, 1), (1, 255, 255, 255, 1))
WIND = ((0, 255, 210, 230, 0), (.4, 255, 206, 228, .4), (1, 255, 250, 252, .9))
GOLD, BARK = (255, 206, 84), (96, 58, 50)


class Bough:
    """A picture that is filled petal by petal, each on top of the ones before."""

    def __init__(self, w, h=None, seed=0):
        self.w, self.h, self.rng = w, h or w, np.random.default_rng(seed)
        self.pixels = np.zeros((self.h, self.w, 4))

    def around(self, x, y, reach):
        """The part of the picture near a point and the distances of its pixels from it."""
        x0, x1 = max(0, int(x - reach) - 1), min(self.w, int(x + reach) + 2)
        y0, y1 = max(0, int(y - reach) - 1), min(self.h, int(y + reach) + 2)
        if x0 >= x1 or y0 >= y1:
            return None
        dx, dy = np.meshgrid(np.arange(x0, x1) + .5 - x, np.arange(y0, y1) + .5 - y)
        return (slice(y0, y1), slice(x0, x1)), dx, dy

    def lay(self, part, colour, mask, alpha=1.0):
        layer = np.concatenate([colour / 255, (mask * alpha)[..., None]], -1)
        self.pixels[part] = over(layer, self.pixels[part])

    def petal(self, x, y, size, angle, wide=1.0, back=False, alpha=1.0, rim=True, blade=0.0):
        """One petal, `size` pixels long, its foot at x, y; `angle` is where its tip points, clockwise from the top. A
        petal that tumbles gets narrow (`wide`) and shows its `back`; `blade` gives it a white cutting edge."""
        near = self.around(x, y, size * 1.05)
        if near is None:
            return
        part, dx, dy = near
        s, c = math.sin(math.radians(angle)), math.cos(math.radians(angle))
        a, b = (dx * s - dy * c) / size, (dx * c + dy * s) / size
        round_ = np.sqrt(np.clip(1 - ((a - .62) / .38) ** 2, 0, 1))
        half = .43 * wide * np.where(a < .62, np.sin(np.clip(a / .62, 0, 1) * np.pi / 2) ** 1.05, round_)
        end = 1 - .16 * np.clip(1 - np.abs(b) / (.12 * wide), 0, 1)
        inside = (a > 0) & (a < end) & (np.abs(b) < half)
        inner = np.minimum(half - np.abs(b), end - a) * size
        foot, middle, tip = BACK if back else (FOOT, MIDDLE, TIP)
        t = bands(np.clip(a * 1.05 + .16 * np.sign(b) * min(1, size / 12), 0, 1), 5)[..., None]
        colour = np.where(t < .5, np.array(foot) + (np.array(middle, float) - foot) * t * 2, np.array(middle) + (np.array(tip, float) - middle) * (t * 2 - 1))
        if size > 22:  # veins that fan out from the foot
            vein = np.abs(np.sin(np.arctan2(b, a + .12) * 13)) < .22
            colour = np.where((vein & (a > .16) & (a < .72))[..., None], colour * .55 + np.array(foot) * .45, colour)
        if blade:
            colour = np.where((inner < blade)[..., None], 255, colour)
        if rim and size > 5:
            colour = np.where((inner < (1.0 if size < 40 else 1.5))[..., None], np.array(RIM, float) if not blade else 255, colour)
        self.lay(part, colour, inside.astype(float), alpha)

    def loose(self, x, y, size, turn, phase, alpha=1.0):
        """A petal in the air, `phase` 0..1 through one tumble, with its middle at x, y."""
        spin = math.cos(2 * math.pi * phase)
        angle = turn + 26 * math.sin(2 * math.pi * phase)
        s, c = math.sin(math.radians(angle)), math.cos(math.radians(angle))
        self.petal(x - s * size / 2, y + c * size / 2, size, angle, max(.24, abs(spin)), spin < 0, alpha)

    def blossom(self, x, y, size, turn=0.0, blade=0.0, rim=True):
        """Five petals around golden stamens; `size` is its radius."""
        for k in (0, 2, 4, 1, 3):
            self.petal(x, y, size * (1 if k % 2 else .97), turn + 72 * k, 1.02, blade=blade, rim=rim)
        near = self.around(x, y, size * .5)
        if near is None:
            return
        part, dx, dy = near
        r, a = np.hypot(dx, dy) / size, np.degrees(np.arctan2(dx, -dy)) - turn
        star = (np.abs((a + 180 / 11) % (360 / 11) - 180 / 11) < 60 / np.maximum(r * size, 1)) & (r < .34)
        dots = (np.hypot(r - .37, 0) < max(.045, .8 / size)) & (np.abs((a + 180 / 11) % (360 / 11) - 180 / 11) < 8)
        self.lay(part, np.full((*r.shape, 3), 255.) * (np.array([196, 48, 104]) / 255), (star & (r > .1)).astype(float), .8)
        self.lay(part, np.full((*r.shape, 3), 1.) * np.array(GOLD), (dots | (r < .13)).astype(float))
        self.lay(part, np.full((*r.shape, 3), 1.) * np.array([255, 244, 190]), (r < .06).astype(float))

    def line(self, points, wide, colour, alpha=1.0, thin=.3):
        """A soft stroke through points, thinning out to its end."""
        x, y = np.meshgrid(np.arange(self.w) + .5, np.arange(self.h) + .5)
        points = [np.array(p, float) for p in points]
        there = np.zeros((self.h, self.w))
        for k, (a, b) in enumerate(zip(points, points[1:])):
            way = b - a
            s = np.clip(((x - a[0]) * way[0] + (y - a[1]) * way[1]) / max(way @ way, 1e-9), 0, 1)
            half = wide * (1 - (1 - thin) * (k + s) / (len(points) - 1)) / 2
            there = np.maximum(there, np.clip(half + .5 - np.hypot(x - a[0] - s * way[0], y - a[1] - s * way[1]), 0, 1))
        self.pixels = over(tone(bands(there, 3), colour, alpha), self.pixels)


# ---------------------------------------------------------------- loose petals and blossoms

def sakura_platek(phase):
    """One petal that tumbles."""
    b = Bough(16)
    b.loose(8, 8, 13, 24, phase)
    return b.pixels


def sakura_platki(phase):
    """A handful of petals in the air, each in a tumble of its own; together they drift a little and come back."""
    b = Bough(48, seed=4)
    for k in range(13):
        a, r = 137.5 * k, 21 * math.sqrt((k + .4) / 13)
        x, y = 24 + r * math.sin(math.radians(a)), 24 - r * math.cos(math.radians(a)) + 1.6 * math.sin(2 * math.pi * (phase + k * .23))
        b.loose(x, y, (11, 8, 6)[k % 3], a * 1.7, phase + .37 * k)
    return b.pixels


def sakura_kwiat():
    """A blossom from the front."""
    b = Bough(48)
    b.blossom(24, 25, 22)
    return b.pixels


def sakura_wielki():
    """The great blossom whose petals cut: a white edge all around every one of them."""
    b = Bough(128)
    b.blossom(64, 64, 62, 36, blade=2.2)
    return b.pixels


def sakura_blysk():
    """The flash of a cut that went through: five white petals of light and thin rays between them."""
    n = 64
    u, v = plane(n, n)
    r, a = np.hypot(u, v), np.degrees(np.arctan2(u, -v)) % 72 - 36
    petal = .95 * np.clip(1 - np.abs(a) / 27, 0, 1) ** .42
    ray = np.abs(np.abs(a) - 36) * r < 1.6 * np.clip(1 - r / .8, 0, 1)
    heat = np.select([r < petal * .52, r < petal * .78, r < petal, ray & (r < .8)], [1, .8, .5, .62], 0)
    return paint(np.maximum(heat, np.where(r < .17, 1, 0)), STEEL, 12)


# ---------------------------------------------------------------- what the blade leaves

def sakura_smuga():
    """The way of the blade: a veil of silk that thins out behind it, and a row of petals along its edge."""
    n = 192
    u, v, r, t = swept(n, 122)
    age = np.where((t >= 0) & (t < 1), 1 - t, 0)
    folds = .5 + .5 * np.sin(r * 46 + 7 * t + 3 * fbm((n, n), (5, 5), 8))
    veil = np.where((r > .46) & (r < .95), age ** 1.15 * soft(r, .44, .92) * (.5 + .5 * folds), 0)
    line = np.where(np.abs(r - .94) < .014 * age ** .5 + .003, age ** .6, 0)
    b = Bough(n, seed=3)
    b.pixels = over(paint(line, STEEL, 8), paint(veil * .8, SILK, 7))
    for k in range(17):
        back = 116 * (k / 17) ** 1.12 + 2
        away = .9 + b.rng.uniform(-.09, .045) - .05 * (k % 3)
        x, y = n / 2 - math.sin(math.radians(back)) * away * n / 2, n / 2 - math.cos(math.radians(back)) * away * n / 2
        b.loose(x, y, (15, 11, 8.5)[k % 3] * (1 - .35 * k / 17), 90 - back + b.rng.uniform(-40, 40), b.rng.uniform(0, 1) if k % 3 else .04)
    return b.pixels


def sakura_linia():
    """The cut seen from the front: petals that lie one behind the other along a thin white line."""
    w, h = 128, 32
    u, v = plane(w, h)
    half = .1 * np.clip(1 - np.abs(u), 0, 1) ** .7
    b = Bough(w, h, 6)
    for k in range(13):
        x = 9 + k * 9.2
        size = 8 + 9 * math.sin(math.pi * (k + .5) / 13)
        b.loose(x, 16 + (1.8 if k % 2 else -1.8), size, 90 + (26 if k % 2 else -26), (.03, .1, .93)[k % 3])
    b.pixels = over(paint(np.select([np.abs(v) < half * .6, np.abs(v) < half, np.abs(v) < half * 1.6], [1, .75, .3], 0), STEEL, 12), b.pixels)
    return b.pixels


def sakura_ciecie():
    """The last cut of the storm: nothing but a white line."""
    u, v = plane(128, 16)
    half = .62 * np.clip(1 - np.abs(u), 0, 1) ** .75
    off = np.abs(v)
    return paint(np.select([off < half * .4, off < half * .7, off < half * 1.2], [1, .72, .26], 0), STEEL, 20)


def sakura_wachlarz():
    """One fold of the fan, its rivet at the lower edge: a rib of dark wood, silk that gets lighter towards the rim, and a
    painted twig that goes on from fold to fold."""
    w, h = 64, 112
    x, y = np.meshgrid(np.arange(w) + .5 - w / 2, h - (np.arange(h) + .5))
    r, a = np.hypot(x, y) / h, np.degrees(np.arctan2(x, y))
    inside = np.abs(a) < 15.7
    scallop = .985 - .035 * np.abs(np.sin(np.radians(a * 11.5)))
    cloth = inside & (r > .34) & (r < scallop)
    fold = np.where(a < 0, 1, .82)
    heat = bands(soft(r, .3, 1.0), 6)
    colour = np.stack([244 + 11 * heat, 116 + 108 * heat, 172 + 66 * heat], -1) * fold[..., None]
    b = Bough(w, h, 2)
    b.lay((slice(0, h), slice(0, w)), np.clip(colour, 0, 255), cloth.astype(float), .93)
    rim = cloth & (r > scallop - .03)
    b.lay((slice(0, h), slice(0, w)), np.full((h, w, 3), 255.), rim.astype(float))
    b.line([(2, 52), (18, 47), (34, 49), (50, 43), (62, 44)], 3.4, BARK, .95, .8)
    b.line([(34, 49), (40, 36), (47, 30)], 2.2, BARK, .95, .5)
    b.pixels[..., 3] *= cloth | (r <= .34)
    for px, py, size, turn in ((18, 40, 8.5, 10), (47, 27, 9.5, 40), (31, 57, 7, 80)):
        b.blossom(px, py, size, turn)
    b.pixels[..., 3] *= inside
    rib = (np.abs(x) < 1.6) & (r > .02) & (r < .95) | (np.abs(np.abs(a) - 15) * r * h / 57.3 < 1.1) & (r > .02) & (r < .36)
    b.lay((slice(0, h), slice(0, w)), np.full((h, w, 3), 1.) * np.array(BARK) * np.where(x < 0, 1.25, .85)[..., None], (rib & (r < .36)).astype(float))
    b.lay((slice(0, h), slice(0, w)), np.full((h, w, 3), 1.) * np.array([176, 58, 104]), (rib & (r >= .36)).astype(float), .55)
    return b.pixels


def sakura_wstega(phase):
    """A silk ribbon laid in a ring, with petals on it that run around."""
    n = 128
    u, v = plane(n, n)
    r, a = np.hypot(u, v), np.degrees(np.arctan2(u, -v)) % 360
    wave = .035 * np.sin(np.radians(a * 5 + 360 * phase))
    middle = .86 + wave
    across = (r - middle) / .095
    there = np.abs(across) < 1
    shade = .55 + .45 * np.sin(np.radians(a * 5 + 360 * phase) + across * 1.1)
    heat = np.where(there, np.where(np.abs(across) > .8, 1, .4 + .5 * bands(shade, 4)), 0)
    b = Bough(n, seed=1)
    b.pixels = paint(heat, SILK, 10)
    for k in range(10):
        at = 36 * k + 36 * phase
        away = (.86 + .035 * math.sin(math.radians(at * 5 + 360 * phase)) + (.06 if k % 2 else -.05)) * n / 2
        b.loose(64 + math.sin(math.radians(at)) * away, 64 - math.cos(math.radians(at)) * away, (13, 9)[k % 2], at + 90, .1 * k + phase * (1 + k % 2))
    return b.pixels


# ---------------------------------------------------------------- wind

def curl(b, x, y, long, size, wide, up=1):
    """A stroke of wind the way old prints draw it: a long line that rolls up at its end."""
    points = [(x - long * (1 - t), y + up * 2.4 * math.sin(t * 5)) for t in np.linspace(0, 1, 9)]
    cx, cy = x, y + up * size + up * 2.4 * math.sin(5)
    for t in np.linspace(0, 1, 16)[1:]:
        a, r = 400 * t, size * (1 - .62 * t)
        points.append((cx + math.sin(math.radians(a)) * r, cy - up * math.cos(math.radians(a)) * r))
    b.line(points, wide, (255, 244, 249), .92, .55)


def sakura_powiew():
    """A gust from the side, on its way to the right."""
    b = Bough(96, 48)
    curl(b, 66, 15, 62, 9, 2.6)
    curl(b, 78, 30, 50, 6.5, 2.0, -1)
    b.line([(8, 38), (40, 40), (70, 38)], 1.6, (255, 226, 240), .7, .4)
    for x, y, size, turn, phase in ((30, 24, 10, 70, .05), (52, 33, 8, 110, .3), (14, 16, 7, 60, .8)):
        b.loose(x, y, size, turn, phase)
    return b.pixels


def sakura_rzeka(phase):
    """A stretch of the river: petals and streaks of wind that run to the top of the picture and come in again below."""
    w, h = 48, 96
    x, y = np.meshgrid(np.arange(w) + .5, np.arange(h) + .5)
    b = Bough(w, h, 12)
    side = np.abs(x - w / 2) / (w / 2)
    flow = fbm((h, w), (3, 8), 21, phase)
    b.pixels = paint(np.clip((1 - side) * 1.5, 0, 1) * soft(flow, .28, .62) * .72, SILK, 6)
    for k in range(26):
        at = (b.rng.uniform(0, 1) - phase * (1 if k % 3 else 2)) % 1 * h
        px = w / 2 + (w / 2 - 6) * math.sin(k * 2.4) * (.35 + .65 * (k % 4) / 3)
        size = (13, 10, 8, 6.5)[k % 4]
        for copy in (at - h, at, at + h):  # the picture goes on above and below
            b.loose(px, copy, size, b_turn(k), k * .29 + phase, 1)
    return b.pixels


def b_turn(k):
    return 34 * math.sin(k * 1.9)


def sakura_wir(phase):
    """The storm seen from above: petals and wind on their way around."""
    n = 128
    u, v = plane(n, n)
    r, a = np.hypot(u, v), np.arctan2(u, -v)
    arms = .5 + .5 * np.sin(3 * a - 9 * r + 2 * fbm((n, n), (4, 4), 30))
    b = Bough(n, seed=9)
    b.pixels = paint(np.where((r > .3) & (r < .98), soft(arms, .55, 1) * soft(r, .28, .6) * soft(1 - r, .02, .2) * .8, 0), SILK, 6)
    for k in range(34):
        away, at = .36 + .58 * ((k * .618) % 1), b.rng.uniform(0, 360)
        b.loose(64 + math.sin(math.radians(at)) * away * 62, 64 - math.cos(math.radians(at)) * away * 62, (12, 9, 7)[k % 3], at + 78, k * .31 + phase)
    return b.pixels


# ---------------------------------------------------------------- on the floor

def sakura_slad():
    """Petals that have come down, close together in the middle."""
    b = Bough(96, seed=15)
    for k in range(64):
        a, away = 137.5 * k, 45 * ((k + .5) / 64) ** .62
        b.loose(48 + math.sin(math.radians(a)) * away, 48 - math.cos(math.radians(a)) * away, b.rng.uniform(6.5, 11), b.rng.uniform(0, 360), b.rng.choice([0, .06, .12, .44, .9]))
    return b.pixels


def wreath(n, count, blossom, petal, rings):
    """Two thin rings, `count` blossoms and petals by turns between them; the petals point the way round."""
    u, v = plane(n, n)
    r = np.hypot(u, v)
    heat = np.zeros((n, n))
    for at, half, bright in rings:
        heat = np.maximum(heat, np.where(np.abs(r - at) < half, bright, 0))
    b = Bough(n)
    b.pixels = paint(heat, STEEL, 12)
    middle = sum(at for at, _, _ in rings) / len(rings) * n / 2
    for k in range(count):
        way = 360 * k / count
        a = math.radians(way)
        x, y = n / 2 + math.sin(a) * middle, n / 2 - math.cos(a) * middle
        if k % 2:
            b.petal(x - math.cos(a) * petal / 2, y - math.sin(a) * petal / 2, petal, way + 90)
        else:
            b.blossom(x, y, blossom, way)
    return b.pixels


def sakura_krag():
    return wreath(160, 10, 11.5, 15, ((.97, .011, .85), (.76, .007, .6)))


def sakura_wieniec():
    """The same for the ultimate, whose wreath is twice as wide: finer lines and more, smaller blossoms."""
    return wreath(256, 24, 9.5, 12, ((.98, .005, .7), (.85, .004, .5)))


# ---------------------------------------------------------------- the tree

def sakura_drewno():
    """Bark and the shadow under the crown, as swatches."""
    return swatches([(104, 64, 56), (84, 50, 46), (124, 80, 68), (66, 38, 38), (196, 96, 140), (244, 150, 196)], .1, 5)


def sakura_listowie():
    """The crown from outside: pale blossoms on a deeper pink, with a few gaps one can look through."""
    n = 64
    b = Bough(n, seed=23)
    ground = .35 * fbm((n, n), (8, 8), 41) + .65 * b.rng.random((n, n))
    for least, colour in ((.2, (214, 100, 156)), (.34, (242, 142, 190)), (.48, (255, 178, 212)), (.66, (255, 212, 232)), (.84, (255, 238, 246))):
        b.pixels = over(tone((ground > least).astype(float), colour), b.pixels)
    for k in range(20):
        px, py, size = b.rng.uniform(0, n), b.rng.uniform(0, n), b.rng.uniform(3.6, 5.2)
        for sx in (-n, 0, n):
            for sy in (-n, 0, n):
                b.blossom(px + sx, py + sy, size, 40 * k, rim=False)
    return b.pixels


CELL = 4  # side of one clump of blossoms, in sixteenths of a block
CROWN = (9.5, 14.5, 13.0, 8.0)  # how far the clumps reach from the trunk, layer by layer from below


def crown():
    """A round crown of clumps, bulging and ragged, with only the faces that can be seen."""
    rng = np.random.default_rng(12)
    bulge = rng.uniform(-2.2, 2.2, (4, 8))
    there = set()
    for layer, reach in enumerate(CROWN):
        for i in range(-5, 5):
            for k in range(-5, 5):
                x, z = (i + .5) * CELL, (k + .5) * CELL
                side = int(math.degrees(math.atan2(x, z)) % 360 // 45)
                hollow = layer == 0 and math.hypot(x, z) < 5  # the branches go in here
                if math.hypot(x, z) < reach + bulge[layer][side] and not hollow:
                    there.add((i, layer, k))
    sides = {"north": (0, 0, -1), "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0), "down": (0, -1, 0), "up": (0, 1, 0)}
    out = []
    for i, layer, k in sorted(there):
        faces = {}
        for name, (dx, dy, dz) in sides.items():
            if (i + dx, layer + dy, k + dz) not in there:
                u, v = (int(c) for c in rng.integers(0, 12, 2))  # any part of the picture, as large as a face of the game's own leaves
                faces[name] = face("k", (u, v, u + 4, v + 4))
        frm = (8 + i * CELL, 16 + layer * CELL, 8 + k * CELL)
        if faces:
            out.append({"from": list(frm), "to": [c + CELL for c in frm], "faces": faces, "light_emission": 15})
    return out


def trunk():
    """A leaning trunk that forks, its roots on the floor (8 is the origin): the stump, and everything above the cut."""
    stump = [box([5.6, 8, 6], [10.4, 13, 10.6], 0)]
    for x0, z0, x1, z1 in ((2.6, 7, 6, 9.4), (10, 6.6, 13.6, 9), (7, 2.8, 9.4, 6.4), (6.6, 10, 9, 13.4)):  # roots
        stump.append(box([x0, 8, z0], [x1, 9.8, z1], 3))
    above = [
        box([6, 12.4, 6.2], [10, 18, 10], 2, ("z", 9), origin=(8, 12.4, 8)), box([5.4, 17, 6.4], [9, 25, 9.8], 0, ("z", -7), origin=(7, 17, 8)),
        box([8.4, 16, 6.8], [11, 25, 9.4], 1, ("z", -32), origin=(9, 16, 8)), box([3.6, 17, 6.8], [6, 25, 9.2], 1, ("z", 36), origin=(6, 17, 8)),
        box([6.4, 17, 8.6], [8.6, 25, 10.8], 2, ("x", 30), origin=(7, 17, 9)), box([6.2, 17, 5.4], [8.4, 25, 7.6], 1, ("x", -32), origin=(7, 17, 7)),
    ]
    return stump, above


# ---------------------------------------------------------------- the blade in blossom

def looks():
    """The blade in full bloom: blossoms that opened on both sides of the steel."""
    around = []
    for k, (y, side) in enumerate(((13, 1), (17, -1), (21, 1), (25, -1), (29, 1))):
        size = 3.4 - .3 * k
        x = 8 + side * 2.2 - .5 * k
        for z in (6.6, 9.4):
            around.append(sheet_of("o", "z", x - size, x + size, y - size, min(32, y + size), at=z))
        around.append(sheet_of("o", "x", 8 - size, 8 + size, y - size, min(32, y + size), at=x + side * 1.2))
    return {"reka_hanami_kwitnie": ({"o": "sakura_kwiat"}, around)}


def models():
    made = {name: ({"t": name}, flat("t")) for name in ("sakura_slad", "sakura_krag", "sakura_wieniec")}
    for name in ("sakura_platek", "sakura_platki", "sakura_kwiat", "sakura_blysk"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    # A double blossom: a smaller one lies in the large one, turned by an eighth.
    made["sakura_wielki"] = ({"t": "sakura_wielki"}, flat("t") + [sheet_of("t", "y", 3, 13, 3, 13, at=8.4, turn=("y", 45))])
    made["sakura_smuga"] = ({"t": "sakura_smuga"}, swath("t"))
    made["sakura_linia"] = ({"t": "sakura_linia"}, strip("t", 1, .25), UPRIGHT)
    made["sakura_ciecie"] = ({"t": "sakura_ciecie"}, strip("t", 1, .125), UPRIGHT)
    made["sakura_powiew"] = ({"t": "sakura_powiew"}, strip("t", 1, .5), UPRIGHT)
    # One block from the rivet (the origin) to the rim, lying flat.
    made["sakura_wachlarz"] = ({"t": "sakura_wachlarz"}, [sheet_of("t", "y", 8 - 32 / 7, 8 + 32 / 7, -8, 8)])
    made["sakura_wstega"] = ({"t": "sakura_wstega"}, swath("t"))
    # The river is as wide as it reaches: a flat sheet, and two that lean to the sides for whoever looks along the
    # floor. Their lower sides, which would be dark, are left out.
    banks = crossed("t", .5)
    for sheet in banks:
        del sheet["faces"]["down"]
    made["sakura_rzeka"] = ({"t": "sakura_rzeka"}, flat("t") + banks)
    made["sakura_wir"] = ({"t": "sakura_wir"}, tilted("t"))
    stump, above = trunk()
    made["sakura_pien"] = ({"s": "sakura_drewno"}, stump + above)
    made["sakura_pniak"], made["sakura_konary"] = ({"s": "sakura_drewno"}, stump), ({"s": "sakura_drewno"}, above)
    made["sakura_korona"] = ({"k": "sakura_listowie"}, crown())
    return made


PICTURES = {
    "sakura_platek": (sakura_platek, 6, 2), "sakura_platki": (sakura_platki, 6, 2), "sakura_kwiat": (sakura_kwiat, 1, 1), "sakura_wielki": (sakura_wielki, 1, 1),
    "sakura_blysk": (sakura_blysk, 1, 1), "sakura_smuga": (sakura_smuga, 1, 1), "sakura_linia": (sakura_linia, 1, 1), "sakura_ciecie": (sakura_ciecie, 1, 1),
    "sakura_wachlarz": (sakura_wachlarz, 1, 1), "sakura_wstega": (sakura_wstega, 4, 1), "sakura_powiew": (sakura_powiew, 1, 1), "sakura_rzeka": (sakura_rzeka, 6, 1),
    "sakura_wir": (sakura_wir, 4, 2), "sakura_slad": (sakura_slad, 1, 1), "sakura_krag": (sakura_krag, 1, 1), "sakura_wieniec": (sakura_wieniec, 1, 1),
    "sakura_drewno": (sakura_drewno, 1, 1), "sakura_listowie": (sakura_listowie, 1, 1),
}
