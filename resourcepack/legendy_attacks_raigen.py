"""Shapes of the storm blade (Raigen): lightning that turns at sharp corners like the blade itself, storm clouds, and
the burnt branches it leaves on the floor. See `legendy_attacks.py`.

A flash is white in the middle, yellow around it and blue where it meets the air. Its pictures have three frames of the
same bolt, so it flickers while it stands.
"""

import math

import numpy as np

from legendy_attack_kit import (UPRIGHT, bands, blur, box, crossed, fbm, flat, grid, over, paint, plane, sheet_of, shining, soft, standing, strip, swatches,
                                swath, swept, tone)

STORM = ((0, 40, 46, 190, 0), (.1, 48, 58, 214, .36), (.22, 82, 106, 255, .66), (.3, 120, 150, 255, .8), (.31, 255, 186, 32, .96), (.5, 255, 220, 70, 1),
         (.7, 255, 243, 158, 1), (.86, 255, 255, 236, 1), (1, 255, 255, 255, 1))
HAZE = ((0, 60, 70, 220, 0), (.3, 74, 92, 240, .2), (.65, 150, 170, 255, .34), (1, 255, 244, 190, .5))
FRAMES = 3


class Current:
    """Lightning on a picture of `w` x `h` pixels. Every line lowers the distance of the pixels around it; `heat` turns
    that into a white core, a yellow rim and a blue glow."""

    def __init__(self, w, h, seed):
        self.w, self.h, self.rng = w, h, np.random.default_rng(seed)
        self.x, self.y = np.meshgrid(np.arange(w) + .5, np.arange(h) + .5)
        self.away = np.full((h, w), 99.0)

    def line(self, points, wide, thin=0.0, dim=0.0):
        """A line through points, `wide` pixels thick at its start and `thin` at its end; `dim` takes light away."""
        points = [np.array(p, float) for p in points]
        long = np.cumsum([0] + [np.hypot(*(b - a)) for a, b in zip(points, points[1:])])
        for k, (a, b) in enumerate(zip(points, points[1:])):
            way = b - a
            s = np.clip(((self.x - a[0]) * way[0] + (self.y - a[1]) * way[1]) / max(way @ way, 1e-9), 0, 1)
            half = (wide + (thin - wide) * (long[k] + s * (long[k + 1] - long[k])) / max(long[-1], 1e-9)) / 2
            self.away = np.minimum(self.away, np.hypot(self.x - a[0] - s * way[0], self.y - a[1] - s * way[1]) - half + dim)
        return points

    def zig(self, a, b, steps, swing, back=.3):
        """The corners of a flash from a to b: long slanting strokes, each followed by a short one back."""
        a, b = np.array(a, float), np.array(b, float)
        way = b - a
        side = np.array([-way[1], way[0]]) / max(np.hypot(*way), 1e-9) * swing * self.rng.choice([-1, 1])
        at = np.cumsum(self.rng.uniform(.75, 1.25, steps))
        at = np.concatenate([[0], at / at[-1]])
        points = [a]
        for t0, t1 in zip(at, at[1:]):
            points.append(a + way * (t1 - (t1 - t0) * back) + side * self.rng.uniform(.7, 1.15))
            points.append(a + way * t1 - side * self.rng.uniform(.45, 1))
        return points[:-1] + [b]

    def bolt(self, a, b, wide, steps, swing, branches=0, reach=.35, thin=None, dim=0.0, lean=(24, 52)):
        """A flash with side branches; they leave it at its corners and run the same way."""
        points = self.line(self.zig(a, b, steps, swing), wide, wide * .5 if thin is None else thin, dim)
        size = np.hypot(*(points[-1] - points[0]))
        spots = self.rng.permutation(np.arange(1, len(points) - 1))[:branches]
        for k in spots:
            way = points[-1] - points[0]
            out = math.radians(self.rng.uniform(*lean)) * (1 if (points[k] - points[k - 1]) @ np.array([-way[1], way[0]]) > 0 else -1)
            c, s = math.cos(out), math.sin(out)
            tall = reach * self.rng.uniform(.55, 1.1) * (1 - .4 * k / len(points))
            end = points[k] + np.array([c * way[0] - s * way[1], s * way[0] + c * way[1]]) * tall
            fork = self.line(self.zig(points[k], end, 2, swing * .55), max(1, wide * .45), .4, dim + .5)
            if self.rng.random() < .6 and size > 60:
                tip = fork[2] + (end - fork[2]) @ np.array([[c, s], [-s, c]]) * .6
                self.line(self.zig(fork[2], tip, 1, swing * .4), 1, .3, dim + 1)
        return points

    def heat(self, core=0.0, rim=1.6, glow=3.4, haze=6.5):
        d = self.away
        return np.select([d <= core, d <= rim * .5, d <= rim, d <= glow, d <= haze], [1, .72, .5, .22, .11], 0)


def turned(maker, count=FRAMES):
    """The same bolt drawn `count` times from other seeds: the frames of its flicker."""
    return lambda phase=0.0: maker(int(round(phase * count)))


# ---------------------------------------------------------------- what the blade leaves

def smuga(k):
    """The way of the blade: a flash bent along the arc, a thinner one inside it, blue air between them."""
    n = 192
    u, v, r, t = swept(n, 122)
    c = Current(n, n, 100 + k)
    place = lambda a, away: ((1 - math.sin(math.radians(122 * a)) * away) * n / 2, (1 - math.cos(math.radians(122 * a)) * away) * n / 2)
    def way(steps, low, high, end):
        at, out = np.cumsum(c.rng.uniform(.8, 1.2, steps)), [(0.0, (low + high) / 2)]
        for a in at / at[-1] * end:
            out += [(a - .3 * end / steps, high * c.rng.uniform(.98, 1.01)), (a, low * c.rng.uniform(.97, 1.02))]
        return out
    outer, inner = way(7, .84, .95, .97), way(6, .66, .74, .72)
    c.line([place(*p) for p in outer], 5.5, .6)
    c.line([place(*p) for p in inner], 2.6, .4, .6)
    for i in range(1, 11, 2):  # sparks that cross from one to the other, and a few that jump out
        a, away = outer[i]
        c.line([place(a, away), place(a + .012, .9), place(a + .03, .8), place(a + .035, .72)], 1.6 - .1 * i, .4, .8 + .2 * i)
        if i % 4 == 1:
            c.line([place(a, away), place(a + .02, .975), place(a + .05, .97)], 1.2, .3, 1)
    age = np.where((t >= 0) & (t < 1), np.clip(1 - t, 0, 1), 0)
    air = np.where((r > .6) & (r < .93), age ** 1.3 * soft(r, .56, .9) * (.7 + .5 * fbm((n, n), (9, 9), 31 + k)), 0)
    return over(paint(c.heat(), STORM, 20), paint(np.clip(air, 0, 1), HAZE, 5))


def kreska(k):
    """The cut seen from the front: a flash from side to side."""
    c = Current(96, 48, 140 + k)
    points = c.zig((3, 25), (93, 23), 4, 9.5)
    c.line(points[:5], .6, 4.6)
    c.line(points[4:], 4.6, .6)
    for i in (2, 4, 5, 6):
        way = points[i] - points[i - 1]
        c.line([points[i], points[i] + way * .32 + (3, 0), points[i] + way * .55], 1.6, .3, .6)
    return paint(c.heat(), STORM, 20)


def piorun_ciecie():
    """The first instant of the cut: a white line that is there before any thunder."""
    u, v = plane(128, 16)
    half = .5 * np.clip(1 - np.abs(u), 0, 1) ** .8
    off = np.abs(v)
    return paint(np.select([off < half * .45, off < half * .8, off < half * 1.25], [1, .7, .22], 0), STORM, 20)


def piorun_blysk():
    """The flash of a hit: rays with corners in them, long and short by turns, around a white heart."""
    n = 96
    c = Current(n, n, 5)
    for k in range(16):
        a, tall = math.radians(22.5 * k + c.rng.uniform(-6, 6)), (45, 20, 33, 17)[k % 4] * c.rng.uniform(.88, 1.03)
        way = np.array([math.cos(a), math.sin(a)]) * tall
        side = np.array([-way[1], way[0]]) * c.rng.choice([-1, 1])
        c.line([(48, 48), way * .5 + side * .1 + 48, way * .46 - side * .07 + 48, way + 48], (7, 4.6)[k % 2], .2, (0, .3)[k % 2])
    return paint(c.heat(), STORM, 20)


def piorun_iskra():
    """One spark on its way: a small bent flash."""
    c = Current(32, 32, 9)
    c.line([(6, 7), (18, 12), (12, 18), (26, 25)], 2.8, .6)
    c.line([(18, 12), (24, 10)], 1.2, .3, .6)
    return paint(c.heat(glow=2.8, haze=4.6), STORM, 20)


# ---------------------------------------------------------------- the floor

def crack():
    """The way of the current through the floor, ahead of the player; the light and the burn are drawn from it."""
    c = Current(64, 128, 21)
    c.bolt((32, 126), (34, 4), 5, 5, 9, 6, .3, 1.2)
    return c


def piorun_pek():
    return paint(crack().heat(.2, 1.7, 3.2, 5.4), STORM, 20)


def burn(c, seed):
    """What stays when the light is gone: black where it ran, brown around it, and a little of it still alive."""
    h, w = c.away.shape
    grain = fbm((h, w), (h // 8, w // 8), seed)
    soot = np.select([c.away < 1.2, c.away < 3.2 + 2.4 * grain], [.86, .52], 0) * (grain > .24)
    ember = (c.away < .4) & (fbm((h, w), (h // 8, w // 8), seed + 5) > .58)
    return over(tone(ember, (112, 138, 255), .9), over(tone(np.where(c.away < 1.2, soot, 0), (18, 15, 24)), tone(soot, (48, 38, 40))))


def piorun_osmalenie():
    return burn(crack(), 23)


def figure():
    """The branches a strike burns into the ground: a cross of four long ones with four shorter ones between them,
    each splitting twice on its way out."""
    c = Current(160, 160, 33)

    def grow(at, angle, tall, wide, left):
        end = np.array([at[0] + math.cos(angle) * tall, at[1] + math.sin(angle) * tall])
        points = c.line(c.zig(at, end, 2, tall * .13), wide, wide * .55, .5 * (3 - left))
        if left:
            for turn in (-1, 1):
                grow(points[-1], angle + turn * c.rng.uniform(.3, .62), tall * c.rng.uniform(.52, .74), wide * .55, left - 1)
            grow(points[2], angle + c.rng.choice([-1, 1]) * c.rng.uniform(.6, 1), tall * .45, wide * .4, left - 1)
    for k in range(8):
        grow((80, 80), 2 * math.pi * (k + c.rng.uniform(-.08, .08)) / 8, (36, 21)[k % 2] * c.rng.uniform(.94, 1.06), (5, 3.4)[k % 2], 2)
    return c


def piorun_figura():
    c = figure()
    u, v = grid(160)
    r = np.hypot(u, v)
    return over(paint(np.maximum(c.heat(.1, 1.5, 3, 5), np.where(r < .07, 1, 0)), STORM, 20), paint(np.clip(.7 - r, 0, 1), HAZE, 5))


def piorun_figura_slad():
    return burn(figure(), 41)


def piorun_krag():
    """A ring of current that runs outwards over the floor."""
    n = 160
    c = Current(n, n, 51)
    for away, wide, dim, steps in ((.9, 4, 0, 34), (.76, 1.8, .8, 26)):
        ring = []
        for i in range(steps):
            a = 2 * math.pi * i / steps
            r = away + (.055 if i % 2 else -.06) * c.rng.uniform(.6, 1.2)
            ring.append((80 + math.cos(a) * r * 80, 80 + math.sin(a) * r * 80))
        c.line(ring + ring[:1], wide, wide, dim)
        for i in range(0, steps, 4):
            (x, y), pull = ring[i], .8
            c.line(c.zig((x, y), (80 + (x - 80) * pull, 80 + (y - 80) * pull), 2, 3), 1.6, .3, dim + .8)
    return paint(c.heat(), STORM, 20)


def piorun_cien():
    """The shadow of the storm: the floor turns dark, a thin blue line runs along the edge and flashes in a few places."""
    n = 160
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    c = Current(n, n, 57)
    ring = []
    for i in range(44):
        turn = 2 * math.pi * i / 44
        away = .93 + (.025 if i % 2 else -.03) * c.rng.uniform(.6, 1.3)
        ring.append((80 + math.cos(turn) * away * 80, 80 + math.sin(turn) * away * 80))
    c.line(ring + ring[:1], .9, .9)
    edge = np.clip(c.heat(0, .8, 1.6, 2.8), 0, .29)
    live = Current(n, n, 58)
    for i in range(0, 44, 7):
        (x, y), pull = ring[i], live.rng.uniform(.8, .9)
        live.line(ring[i:i + 3], 1.2, .3)
        live.line(live.zig((x, y), (80 + (x - 80) * pull, 80 + (y - 80) * pull), 2, 2), 1.1, .3, .4)
    patches = fbm((n, n), (6, 6), 61) - .5
    dark = np.where(r < .92 + .012 * np.sin(a * 22), bands(np.clip(.62 + patches * .7 + .3 * r, .3, 1), 4), 0)
    return over(paint(np.maximum(edge, live.heat(0, 1, 2, 3.4)), STORM, 20), tone(dark, (14, 16, 44), .62))


def piorun_blask():
    """Light on the floor around a strike."""
    u, v = grid(64)
    r = np.hypot(u, v)
    return paint(np.clip(1.05 - r, 0, 1) ** 1.2, HAZE, 7)


# ---------------------------------------------------------------- bolts that stand and bolts that reach

def lacze(k):
    """A piece of a bolt that begins and ends in the middle, so it joins the hand to an enemy and that one to the next."""
    c = Current(48, 96, 160 + k)
    c.bolt((24, 97), (24, -1), 4.4, 4, 9, 4, .3, 4)
    return paint(c.heat(), STORM, 20)


def slup(k):
    """The bolt of a strike, from the cloud to the floor, with branches that end in the air."""
    c = Current(64, 192, 180 + k)
    c.bolt((32 + (-7, 5, 1)[k], -2), (32, 190), 6.5, 5, 8.5, 7, .34, 4.2)
    return paint(c.heat(.2, 2, 4, 7), STORM, 20)


def miecz(k):
    """A strike in the shape of the blade itself: point down, a bolt inside it and current jumping off its edges."""
    w, h = 80, 224
    c = Current(w, h, 220 + k)
    mid, guard, tip = w / 2, 50, h - 3
    half = lambda y: 9.5 * min(1, (tip - y) / 34) ** .8
    left, right = [], []
    for i in range(7):  # the edge steps to the side every few blocks, like the steel one
        y0, y1, off = guard + i * (tip - guard) / 7, guard + (i + 1) * (tip - guard) / 7, (-3, 3)[i % 2]
        for y in (y0, y1 - 2):
            left.append((mid + off - half(y), y))
            right.append((mid + off + half(y), y))
    c.line(left + [(mid, tip)], 2.4, 2.4)
    c.line(right + [(mid, tip)], 2.4, 2.4)
    inside = np.zeros((h, w))
    for (x0, y0), (x1, _), (_, y1) in zip(left, right, left[1:] + [(mid, tip)]):
        inside = np.where((c.y >= y0) & (c.y < y1) & (c.x > x0) & (c.x < x1), 1, inside)
    c.line([(mid - 30, guard - 11), (mid - 17, guard - 3), (mid - 14, guard - 8), (mid + 15, guard + 3), (mid + 18, guard - 3), (mid + 31, guard + 5)], 6, 6)
    c.line([(mid, guard - 4), (mid, 6)], 6.5, 6.5)
    c.line([(mid - 6, 5), (mid + 6, 5)], 5, 5)
    c.line(c.zig((mid, guard), (mid, tip), 5, 4), 3.4, 2)
    for i in range(6):  # off the edges
        y = guard + 16 + i * 24 + c.rng.uniform(-6, 6)
        side = (-1, 1)[(i + k) % 2]
        x = mid + side * half(y)
        c.line(c.zig((x, y), (x + side * c.rng.uniform(14, 24), y + c.rng.uniform(8, 26)), 2, 3.4), 2, .3, .5)
    return over(paint(c.heat(.2, 1.8, 3.6, 6.4), STORM, 20), over(tone(inside, (255, 236, 130), .8), tone(blur(inside, 5) > .16, (74, 92, 240), .3)))


def oplot(k):
    """Current that keeps running around an enemy it struck: two bent rings, one around the chest, one around the legs."""
    c = Current(64, 64, 240 + k)
    for y0, high, tilt, wide in ((21, 7, -.24, 2.8), (43, 6, .2, 2.2)):
        a0, points = c.rng.uniform(0, 6.28), []
        for i in range(12):
            a, r = a0 + i * .4, 1 + (.13 if i % 2 else -.1) * c.rng.uniform(.5, 1.1)
            x, y = math.cos(a) * 27 * r, math.sin(a) * high * r + (1.8 if i % 2 else -1.8)
            points.append((32 + x * math.cos(tilt) - y * math.sin(tilt), y0 + x * math.sin(tilt) + y * math.cos(tilt)))
        c.line(points, wide, .4)
    return paint(c.heat(glow=2.8, haze=4.6), STORM, 20)


def zjawa(k):
    """The swordsman who was here a moment ago: only the current that ran in him is left, on its way to the right."""
    c = Current(64, 96, 260 + k)
    body = np.zeros((96, 64))

    def limb(x, y, wide, tall, lean):  # a box of the player's body, hung up at the middle of its upper edge
        nonlocal body
        s, t = math.sin(math.radians(lean)), math.cos(math.radians(lean))
        place = lambda a, b: (x + a * t + b * s, y - a * s + b * t)
        shake = lambda q: (q[0] + c.rng.uniform(-.8, .8), q[1] + c.rng.uniform(-.8, .8))
        corners = [shake(place(*q)) for q in ((-wide / 2, 0), (wide / 2, 0), (wide / 2, tall), (-wide / 2, tall))]
        c.line(corners + corners[:1], 1.5, 1.5)
        a, b = (c.x - x) * t - (c.y - y) * s, (c.x - x) * s + (c.y - y) * t
        body = np.where((np.abs(a) < wide / 2) & (b > 0) & (b < tall), 1, body)
    limb(43, 7, 16, 16, -8)
    limb(40, 23, 12, 26, -20)
    limb(31, 47, 8, 28, 44)
    limb(31, 47, 8, 28, -34)
    limb(38, 26, 7, 25, 62)
    limb(41, 26, 7, 25, -58)
    c.line([(24, 40), (6, 46), (3, 44)], 2.6, .5)
    for _ in range(5):
        y = c.rng.uniform(18, 72)
        c.line(c.zig((24, y), (24 - c.rng.uniform(10, 22), y + c.rng.uniform(-5, 5)), 2, 2.4), 1.4, .3, .8)
    return over(paint(c.heat(glow=2.6, haze=4.4), STORM, 20), tone(body, (92, 112, 255), .4))


def piorun_deszcz(phase):
    """Rain that the wind drives: thin slanting strokes that fall a quarter of the picture with every frame."""
    rng = np.random.default_rng(71)
    x, y = np.meshgrid(np.arange(64) + .5, np.arange(96) + .5)
    out = np.zeros((96, 64))
    for _ in range(30):
        at, top, tall, bright = rng.uniform(0, 64), rng.uniform(0, 96), rng.uniform(9, 24), rng.uniform(.5, 1)
        fallen = (y - top - 96 * phase) % 96
        off = (x - at + (top + 96 * phase - y) % 96 * .16 + 32) % 64 - 32
        out = np.where((fallen < tall) & (np.abs(off) < .55), bright, out)
    return tone(bands(out, 4), (172, 196, 255), .62)


# ---------------------------------------------------------------- what runs along the steel, and the clouds

def iskry(k):
    """Current that winds around the blade from the guard to the point."""
    c = Current(48, 96, 300 + k)
    points, side = [(24, 94)], c.rng.choice([-1, 1])
    for i in range(9):
        side = -side
        points.append((24 + side * c.rng.uniform(5, 13), 86 - i * 9.6 + c.rng.uniform(-2, 2)))
    c.line(points, 2.6, .6)
    for i in (2, 5, 7):
        x, y = points[i]
        c.line([(x, y), (x + (7 if x > 24 else -7), y - 5), (x + (6 if x > 24 else -6), y - 11)], 1.4, .3, .5)
    return paint(c.heat(glow=2.8, haze=4.4), STORM, 20)


CLOUD = ((0, 20, 20, 40, 1), (.18, 32, 33, 60, 1), (.36, 48, 51, 86, 1), (.54, 68, 73, 114, 1), (.74, 96, 103, 148, 1), (1, 136, 146, 192, 1))
LUMPS = ((15, 30, 10), (81, 29, 11), (29, 23, 14), (66, 21, 15), (47, 17, 16.5), (24, 32, 10), (39, 30, 13), (57, 31, 13), (73, 33, 9))


def cloud():
    """A storm cloud from the side: 0..1 light on heaped lumps, and where the cloud is."""
    x, y = np.meshgrid(np.arange(96) + .5, np.arange(48) + .5)
    light, there = np.zeros((48, 96)), np.zeros((48, 96), bool)
    for cx, cy, size in LUMPS:  # from the back to the front
        away = np.hypot(x - cx, (y - cy) * 1.08) / size
        lit = .2 + .72 * np.clip(.5 - .5 * ((y - cy) * .9 + (x - cx) * .32) / size, 0, 1) ** 1.25
        light = np.where(away < 1, np.where(away > 1 - 1.7 / size, lit * .66, lit), light)
        there |= away < 1
    belly = 38.5 + 2.4 * np.sin(x / 5.3) + 1.6 * np.sin(x / 2.1 + 1)
    light = light + (fbm((48, 96), (6, 12), 77) - .5) * .16 - .3 * np.clip((y - 27) / 12, 0, 1)
    return np.clip(light, 0, 1), there & (y < belly)


def piorun_chmura():
    light, there = cloud()
    out = paint(light, CLOUD, 7)
    out[..., 3] = np.where(there, 1, 0)
    return out


def chmura_blask(k):
    """The same cloud with a flash inside: its belly glows and current runs between the lumps."""
    light, there = cloud()
    x, y = np.meshgrid(np.arange(96) + .5, np.arange(48) + .5)
    middle = (40, 56, 48)[k]
    flash = bands(np.clip(1.25 - np.hypot((x - middle) / 34, (y - 37) / 21), 0, 1), 6)
    c = Current(96, 48, 270 + k)
    for a, b in (((middle, 38), (18, 27)), ((middle, 38), (77, 25)), ((middle, 38), (middle + 5, 9))):
        c.bolt(a, b, 2.6, 3, 4, 2, .4, .8)
    glow = np.stack([.3 + .7 * flash, .34 + .6 * flash, .72 - .06 * flash], -1)
    body = paint(np.clip(light + .2, 0, 1), CLOUD, 7)
    share = np.clip(flash * 1.15, 0, .92)[..., None]
    out = np.concatenate([body[..., :3] * (1 - share) + glow * share, np.ones((48, 96, 1))], -1)
    out = over(paint(c.heat(0, 1.4, 2.6, 4), STORM, 20), out)
    out[..., 3] = np.where(there, 1, 0)
    return out


def looks():
    """The blade with current on it: two sheets that cross in the steel."""
    live = [sheet_of("o", "z", -2, 18, 6, 32, at=8), sheet_of("o", "x", -2, 18, 6, 32, at=8)]
    return {"reka_raigen_iskry": ({"o": "piorun_iskry"}, live)}


def models():
    made = {name: ({"t": name}, flat("t")) for name in ("piorun_pek", "piorun_osmalenie", "piorun_figura", "piorun_figura_slad", "piorun_krag", "piorun_cien", "piorun_blask")}
    for name in ("piorun_blysk", "piorun_iskra", "piorun_oplot"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    upright = lambda half, foot, top: (standing("t", 8 - half, 8 + half, foot, top, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["piorun_smuga"] = ({"t": "piorun_smuga"}, swath("t"))
    made["piorun_kreska"] = ({"t": "piorun_kreska"}, strip("t", 1, .5), UPRIGHT)
    made["piorun_ciecie"] = ({"t": "piorun_ciecie"}, strip("t", 1, .125), UPRIGHT)
    # One block wide for three (or almost three) blocks of height, feet on the ground.
    made["piorun_slup"] = ({"t": "piorun_slup"}, *upright(8 / 3, 8, 24))
    made["piorun_miecz"] = ({"t": "piorun_miecz"}, *upright(80 / 224 * 8, 8, 24))
    made["piorun_zjawa"] = ({"t": "piorun_zjawa"}, *upright(16 / 3, 8, 24))
    made["piorun_deszcz"] = ({"t": "piorun_deszcz"}, *upright(16 / 3, 8, 24))
    made["piorun_lacze"] = ({"t": "piorun_lacze"}, crossed("t", .5))
    # The first bolt leaves the hand along the view, where crossed sheets would show as a wide X.
    made["piorun_rzut"] = ({"t": "piorun_lacze"}, [sheet_of("t", "y", 4, 12, 0, 16, turn=("z", a)) for a in (14, -14)])
    for name in ("piorun_chmura", "piorun_chmura_blask"):  # one block wide, half a block high
        made[name] = ({"t": name}, strip("t", 1, .5), UPRIGHT)
    return made


PICTURES = {
    "piorun_smuga": (turned(smuga), FRAMES, 1), "piorun_kreska": (turned(kreska), FRAMES, 1), "piorun_ciecie": (piorun_ciecie, 1, 1),
    "piorun_blysk": (piorun_blysk, 1, 1), "piorun_iskra": (piorun_iskra, 1, 1),
    "piorun_pek": (piorun_pek, 1, 1), "piorun_osmalenie": (piorun_osmalenie, 1, 1), "piorun_figura": (piorun_figura, 1, 1), "piorun_figura_slad": (piorun_figura_slad, 1, 1),
    "piorun_krag": (piorun_krag, 1, 1), "piorun_blask": (piorun_blask, 1, 1),
    "piorun_lacze": (turned(lacze), FRAMES, 2), "piorun_slup": (turned(slup), FRAMES, 2), "piorun_miecz": (turned(miecz), FRAMES, 2),
    "piorun_oplot": (turned(oplot), FRAMES, 2), "piorun_zjawa": (turned(zjawa), FRAMES, 2), "piorun_deszcz": (piorun_deszcz, 4, 1),
    "piorun_iskry": (turned(iskry), FRAMES, 2),
    "piorun_cien": (piorun_cien, 1, 1), "piorun_chmura": (piorun_chmura, 1, 1), "piorun_chmura_blask": (turned(chmura_blask), FRAMES, 1),
}
