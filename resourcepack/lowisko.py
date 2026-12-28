"""Wielkie Łowisko: the fish of all islands and the bar of a fight.

A fish is sculpted out of small cubes by a rule that says which colour is where, and cubes of one colour are joined into
bigger boxes. Its nose looks north (-z). It has two models, "cialo" and "ogon", so that the game can wag the tail. The
fish of one island share one picture of 16 by 16 pixels, every pixel is a colour: the big picture of all items is almost
full. A mutation is the same fish with other colours, so it only brings another such picture.

A colour is "#rrggbb". With "~120" behind it one can look through the cube (0 is nothing, 255 is solid), and with "*15"
behind that it shines in the dark (1 to 15).

The first eight fish of Port Latarnia are here and the other sixteen in lowisko_fish.py; every other island has its own
file, lowisko_fish_<island>.py, and so have the guests and the oldest fish. The joint of every fish is also written to lowisko_ryby.json, which FishTest compares
with Species.java.

Run it alone (python3 resourcepack/lowisko.py) to make only these files again.
"""
import colorsys
import importlib
import itertools
import math
import os
import sys

import lowisko_smooth as smooth

FOLDER = "lowisko"
ISLANDS = ("zatoka", "fiord", "wulkan", "miasto")  # besides the port; the same names as in Island.java
MUTATIONS = ("blyszczaca", "lodowa", "zlota", "widmowa")
EYE, SHINE = "#10131f", "#ffffff"


def noise(x, y, z, seed=0):
    n = (x * 73856093) ^ (y * 19349663) ^ (z * 83492791) ^ (seed * 2654435761)
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65536


def bump(t, peak, sharp=1.0):
    """0 at both ends of 0..1, 1 at the peak, round between."""
    if t <= 0 or t >= 1:
        return 0
    u = t / peak * .5 if t < peak else .5 + (t - peak) / (1 - peak) * .5
    return math.sin(math.pi * u) ** sharp


class Fish:
    def __init__(self, pivot):
        self.pivot = pivot  # z of the joint of the tail, counted from the middle; the same number is in Species.java
        self.body, self.tail = {}, {}
        self.slats = {"cialo": [], "ogon": []}  # turned boxes, see lowisko_smooth.py

    def ray(self, a, b, wide, colour, thick=.8, tail=False, mirror=False, roll=0, sides=smooth.SIDES, over=0):
        """A smooth stick or a strip of a fin between two points, (z, y) in the middle of the fish or (x, y, z) anywhere:
        wide is its size in the plane of a middle fin, thick the other one. Give strips that lie over each other a
        slightly different thick, or their colours flicker."""
        a, b = ((0, p[1], p[0]) if len(p) == 2 else p for p in (a, b))
        slat = smooth.bar(a, b, thick, wide, colour, roll, sides, over)
        self.slats["ogon" if tail else "cialo"] += [slat, slat.mirrored()] if mirror else [slat]

    def fan(self, roots, tips, wide, colour, edge=None, thick=.8, tail=False, mirror=False):
        """A fin of rays: each goes from its place between the two roots to one of the tips; edge colours the last bit."""
        for i, tip in enumerate(tips):
            t = i / max(1, len(tips) - 1)
            root = tuple(p + (q - p) * t for p, q in zip(*roots))
            flat = thick + i % 3 * .04
            self.ray(root, tip, wide, colour(i) if callable(colour) else colour, flat, tail, mirror)
            if edge:
                near = tuple(p + (q - p) * .82 for p, q in zip(root, tip))
                self.ray(near, tuple(p + (q - p) * 1.04 for p, q in zip(root, tip)), wide * 1.02, edge, flat + .06, tail, mirror)

    def hull(self, blocks, end, colour, back=None, belly=None, part=None, soft=1):
        """A clean body: blocks one behind the other, each (z, bottom, top, half of its width), counted as edges, up to the
        z of the next one and the last one up to end. colour: bands from the top, [(from y, colour), ...], or a rule (x, y, z).
        back and belly colour the highest and the lowest row of every block. soft is how many rows are cut at its edges."""
        part = self.body if part is None else part
        for i, ((z1, low, high, half), z2) in enumerate(zip(blocks, [b[0] for b in blocks[1:]] + [end])):
            for y in range(low, high):
                rim = min(y - low, high - 1 - y)
                w = max(1, half - max(0, soft - rim)) if high - low > 2 else half
                nose = high - low < 4 or i < 1 or i < 2 and w < min(3, half - 1)  # a dark spot in the middle of a face looks odd
                tone = back if back and y == high - 1 and not nose else belly if belly and y == low else None
                for z in range(z1, z2):
                    for x in range(-w, w):
                        part[x, y, z] = tone or (colour(x, y, z) if callable(colour) else next(c for at, c in colour if y >= at))

    def side(self, y1, z1, y2, z2, part=None):
        """How far the skin reaches to the side between these places (an edge)."""
        part = self.body if part is None else part
        return max((x + 1 for x, y, z in part if y1 <= y + .5 <= y2 and z1 <= z + .5 <= z2), default=0)

    def card(self, low, high, colour, sides=("east", "up", "down", "north", "south"), tail=False, mirror=True, turn=0):
        """A box that need not fit to the cubes, without the side towards the body; also on the left if it is on the right."""
        slat = smooth.Slat(low, high, colour, (turn, 0, 0), sides)
        self.slats["ogon" if tail else "cialo"] += [slat, slat.mirrored()] if mirror else [slat]

    def mark(self, y1, z1, y2, z2, colour, turn=0, out=.1, tail=False):
        """Paint on both sides, one face each: it costs less than cubes of another colour, which cut the bands of the skin."""
        x = self.side(y1, z1, y2, z2, self.tail if tail else None) + out
        self.card((x - .1, y1, z1), (x, y2, z2), colour, ("east",), tail, turn=turn)

    def eye(self, y, z, big=3, ring="#ffffff", x=None, tail=False, soft=.55, gaze=0, pupil=EYE):
        """Big glossy eyes on both sides: a round ring, the pupil and two lights in it. y, z: its lower front corner; gaze
        moves the pupil to the front."""
        x = self.side(y, z, y + big, z + big, self.tail if tail else None) if x is None else x
        y, z, edge = y + .03, z - .07, big * .17  # a little off the cubes, so that no two faces lie in one plane
        self.card((x - 1, y + soft, z), (x + .5, y + big - soft, z + big), ring, tail=tail)
        self.card((x - 1, y, z + soft), (x + .5, y + big, z + big - soft), ring, tail=tail)
        front = z + edge - gaze
        self.card((x, y + edge, front), (x + .7, y + big - edge, front + big - 2 * edge), pupil, tail=tail)
        self.card((x, y + big * .5, front + .1 * big), (x + .8, y + big * .8, front + .4 * big), SHINE, ("east",), tail)
        self.card((x, y + big * .27, front + .4 * big), (x + .8, y + big * .27 + .12 * big, front + .52 * big), "#9fc4e8", ("east",), tail)

    def web(self, roots, tips, wide, colour, edge=None, tail=False, mirror=False, thick=.8, tip=.18, roll=0):
        """A smooth fin of rays, lighter than fan: only the outer rays have a rim, because the others hide each other's.
        roots: its two ends, or a root for every tip. edge colours the last part (tip) of every ray. colour, edge and wide may
        be lists: the rays take turns."""
        points = lambda row: [(0, p[1], p[0]) if len(p) == 2 else tuple(p) for p in row]
        tips, roots, n = points(tips), points(roots), len(tips)
        if len(roots) != n:
            a, b = roots
            roots = [tuple(p + (q - p) * i / max(1, n - 1) for p, q in zip(a, b)) for i in range(n)]
        middles = [tuple((p + q) / 2 for p, q in zip(a, b)) for a, b in zip(roots, tips)]
        for i, (a, b) in enumerate(zip(roots, tips)):
            pick = lambda what: what[i % len(what)] if isinstance(what, (list, tuple)) else what
            way, w = smooth.one(smooth.less(b, a)), pick(wide)
            near = [smooth.one(smooth.less(middles[k], middles[i])) for k in (i - 1, i + 1) if 0 <= k < n]
            turn = tuple(p + (q - p) * (1 - tip) for p, q in zip(a, b))
            parts = [(a, turn, colour, 0, False), (turn, b, edge, .08, True)] if edge else [(a, b, colour, 0, True)]
            for p, q, tone, more, last in parts:
                slat = smooth.bar(p, q, thick + i % 6 * .16 + more, w * (1.02 if more else 1), pick(tone), roll)
                rows, seen = smooth.matrix(slat.turn), []
                for side, step in SIDES.items():
                    out = tuple(smooth.dot(row, step) for row in rows)
                    along = smooth.dot(out, way)
                    flat = max(range(3), key=lambda k: abs(step[k])) == min(range(3), key=lambda k: slat.high[k] - slat.low[k])
                    if along < -.7 or along > .7 and not last or not flat and abs(along) < .7 and any(smooth.dot(out, v) > .3 for v in near):
                        continue
                    seen.append(side)
                slat.sides = tuple(seen)
                self.slats["ogon" if tail else "cialo"] += [slat, slat.mirrored()] if mirror else [slat]

    def paddles(self, y, z, long, wide, colour, edge=None, out=.55, drop=.3, rays=2, x=None, tail=False):
        """The two fins on its sides, spread out: from (y, z) on the skin backwards; out and drop are parts of their length."""
        x = self.side(y - 1, z, y + 1, z + 1) - .3 if x is None else x
        spread = [(i - (rays - 1) / 2) * wide * .8 for i in range(rays)]
        self.web([(x, y - s * .35, z) for s in spread],
                 [(x + long * out, y - long * drop - s, z + long * (.8 - .12 * abs(i - rays / 2 + .2))) for i, s in enumerate(spread)],
                 wide, colour, edge, tail, True, .6)

    def disc(self, x, y, z, radius, half, colour, axis="y", ends=2, tail=False, mirror=False, squash=1.0, turn=0, rims=True):
        """An eight-cornered plate or drum out of four crossed bars, round and light: half is half of its thickness along its
        axis. ends: how many of its flat sides are seen (1 is the upper, front or outer one, -1 the other). colour may be a list
        that the bars take turns with. squash makes it longer in x. Without rims it is
        only paint."""
        low, high = {"y": ("down", "up"), "x": ("west", "east"), "z": ("south", "north")}[axis]
        k = radius * math.tan(math.pi / 8)
        for i in range(4):
            tone = colour[i % len(colour)] if isinstance(colour, (list, tuple)) else colour
            if axis == "y":
                size, spin, edges = (k, half + i * .02, radius), (turn, i * 45, 0), ("north", "south")
            elif axis == "x":
                size, spin, edges = (half + i * .02, k, radius), (i * 45 + turn, 0, 0), ("north", "south")
            else:
                size, spin, edges = (k, radius, half + i * .02), (0, 0, i * 45 + turn), ("up", "down")
            if axis == "y" and squash != 1:  # an oval has no turned bars: three boxes with steps
                if i == 3:
                    break
                a, b = ((1, .5), (.5, 1), (.8, .8))[i]
                size, spin, edges = (radius * squash * a, half + i * .02, radius * b), (turn, 0, 0), ("north", "south", "east", "west")
            sides = (edges if rims else ()) + {2: (high, low), 1: (high,), 0: (), -1: (low,)}[ends]
            slat = smooth.Slat(tuple(p - q for p, q in zip((x, y, z), size)), tuple(p + q for p, q in zip((x, y, z), size)), tone, spin, sides)
            self.slats["ogon" if tail else "cialo"] += [slat, slat.mirrored()] if mirror else [slat]

    def cone(self, middle, rings, colour, axis="y", tail=False):
        """A round wall of smooth plates, eight from ring to ring: rings are (way along the axis, radius). Only the outside is
        drawn, so it suits glass, where every face behind another one can be seen."""
        place = {"y": lambda c, s, at: (c, at, s), "z": lambda c, s, at: (c, s, at)}[axis]
        for (a, r1), (b, r2) in zip(rings, rings[1:]):
            half = (r1 + r2) / 2 * math.tan(math.pi / 8)
            for i in range(8):
                c, s = math.cos(i * math.pi / 4), math.sin(i * math.pi / 4)
                points = [tuple(m + v for m, v in zip(middle, place(c * r - s * h, s * r + c * h, at)))
                          for at, r in ((a, r1), (b, r2)) for h in (-half, half)]
                out = place(c, s, 0)
                slat = smooth.board(*points, .1, colour, out)
                rows = smooth.matrix(slat.turn)
                slat.sides = (max(SIDES, key=lambda side: smooth.dot(tuple(smooth.dot(row, SIDES[side]) for row in rows), out)),)
                self.slats["ogon" if tail else "cialo"].append(slat)

    def snake(self, line, colour, belly=None, crest=None, tail=None, x=0, mirror=False, first=True, share=.34):
        """A smooth bent body or arm through points (z, y, height, width) or (x, z, y, height, width): one bar from point to point, belly
        a pale strip under it, crest a fin on its back (colour, height). What begins behind the joint, or everything if tail
        says so, is what the game wags."""
        line = [(x, *p) if len(p) == 4 else p for p in line]
        dots = [(p[0], p[2], p[1]) for p in line]
        ways = [smooth.one(smooth.less(b, a)) for a, b in zip(dots, dots[1:])]
        for i, (a, b) in enumerate(zip(dots, dots[1:])):
            high, wide = (line[i][3] + line[i + 1][3]) / 2, (line[i][4] + line[i + 1][4]) / 2
            bend = max((math.tan(math.acos(max(-1, min(1, smooth.dot(ways[k], ways[k + 1])))) / 2) for k in (i - 1, i) if 0 <= k < len(ways) - 1), default=0)
            over, wag = min(bend, .9) * high / 2 + .12, tail if tail is not None else line[i][1] >= self.pivot
            way = ways[i]
            up = smooth.one(smooth.less((0, 1, 0), tuple(v * way[1] for v in way))) if abs(way[1]) < .95 else (0, 0, 1)
            if way[2] < 0 and abs(way[2]) > .01:  # over the back when the body turns round
                up = tuple(-v for v in up)
            tone = colour[i % len(colour)] if isinstance(colour, (list, tuple)) else colour
            ends = [w for w, seen in ((-1, i == 0 and first), (1, i == len(ways) - 1)) if seen]
            wide += i % 3 * .11
            strips = [(0, high, wide, tone, over)]
            if belly:
                strips.append((-high * (.5 - share / 2) - .06, high * share, wide + .2, belly, over * .8))
            if crest:
                strips.append((high / 2 + crest[1] / 2 - .1, crest[1], .8 + i % 2 * .1, crest[0], over * 1.2))
            for off, h, w, c, o in strips:
                p, q = (tuple(m + u * off for m, u in zip(v, up)) for v in (a, b))
                slat = smooth.bar(p, q, w, h, c, 0, SIDES, o)
                rows = smooth.matrix(slat.turn)
                along = {side: smooth.dot(tuple(smooth.dot(row, step) for row in rows), way) for side, step in SIDES.items()}
                slat.sides = tuple(side for side, t in along.items() if abs(t) < .7 or round(t) in ends)
                self.slats["ogon" if wag else "cialo"] += [slat, slat.mirrored()] if mirror else [slat]

    def bulb(self, x, y, z, size, white="#ffffff", tail=False, mirror=True, colour=EYE):
        """An eye like a ball, on a stalk or on top of a head: it looks to the front and to its side."""
        s = size
        self.card((x, y, z), (x + s, y + s, z + s), white, SIDES, tail, mirror)
        self.card((x + .3 * s, y + .2 * s, z - .15), (x + s + .15, y + .8 * s, z + .6 * s), colour, ("north", "east", "up"), tail, mirror)
        self.card((x + s + .1, y + .5 * s, z + .05 * s), (x + s + .22, y + .75 * s, z + .3 * s), SHINE, ("east",), tail, mirror)
        self.card((x + .7 * s, y + .5 * s, z - .22), (x + .95 * s, y + .75 * s, z), SHINE, ("north",), tail, mirror)

    def torso(self, length, high, wide, peak, colour, nose=.5, thin=.22):
        """The body from the nose (-length/2) to the joint; both sides are the same."""
        for z in range(-length // 2, length // 2):
            t = (z + length / 2 + .5) / length
            size = max(bump(t, peak, nose), thin if t > peak else 0)
            h, w = high / 2 * size, max(wide / 2 * size, .9)
            for y in range(-high, high):
                for x in range(-wide, wide):
                    up, side = (y + .5) / max(h, .6), (x + .5) / w
                    if abs(up) ** 2.3 + abs(side) ** 2.3 <= 1:
                        self.body[x, y, z] = colour(t, up, abs(side), x, y, z)

    def put(self, x1, y1, z1, x2, y2, z2, colour, part=None):
        part = self.body if part is None else part
        for x in range(x1, x2 + 1):
            for y in range(y1, y2 + 1):
                for z in range(z1, z2 + 1):
                    part[x, y, z] = colour(x, y, z) if callable(colour) else colour

    def plate(self, shape, colour, part=None, xs=(-1, 0)):
        """A thin fin in the middle: shape(z, y) says where it is."""
        part = self.body if part is None else part
        for y in range(-16, 17):
            for z in range(-20, 21):
                if shape(z, y):
                    for x in xs:
                        part.setdefault((x, y, z), colour(z, y) if callable(colour) else colour)

    def eyes(self, y, z, big=2, ring=None):
        for side in (-1, 1):
            xs = [x for (x, yy, zz) in self.body if yy == y and zz == z and (x >= 0) == (side > 0)]
            x = (max(xs) if side > 0 else min(xs)) if xs else 0
            if ring:
                self.put(x, y - 1, z - 1, x, y + big, z + big, ring)
            for dy in range(big):
                for dz in range(big):
                    self.body[x + side, y + dy, z + dz] = EYE
            self.body[x + side, y + big - 1, z] = SHINE

    def fork(self, long, high, colour, hollow=.55):
        """The tail fin, forked."""
        def shape(z, y):
            t = (z - self.pivot + .5) / long
            return 0 <= t <= 1 and abs(y + .5) <= 1 + high * t and abs(y + .5) >= (t - 1 + hollow) * high * 1.1
        self.plate(shape, colour, self.tail)

    def side_fins(self, y, z, long, colour, out=3):
        for side in (-1, 1):
            xs = [x for (x, yy, zz) in self.body if yy == y and zz == z and (x >= 0) == (side > 0)]
            x = (max(xs) if side > 0 else min(xs)) if xs else 0
            for i in range(1, out + 1):
                for dz in range(i - 1, long):
                    self.body.setdefault((x + side * i, y - i // 2, z + dz), colour)


def plotka():
    f = Fish(8)
    f.hull([(-10, -2, 1, 2), (-9, -3, 3, 3), (-7, -4, 4, 4), (-4, -5, 5, 5), (2, -4, 4, 4), (5, -3, 3, 3), (7, -2, 2, 2)], 9,
           [(2, "#5fb4e8"), (0, "#eefaff"), (-2, "#bfe4f8"), (-9, "#ffffff")], "#2f74b8", "#ffffff", soft=2)
    red, gold = ("#ff6b3d", "#ff7f4a"), "#ffc45a"
    f.web([(-3, 4), (4, 3)], [(0, 9.5), (3, 9), (5.5, 7.5), (7, 5.5)], 2.6, red, gold)
    f.web([(2, -3.5), (5, -2.5)], [(4, -8), (7, -6.5)], 2.8, red, gold)
    f.web([(-4, -4.5), (-3, -4.5)], [(-2, -8.5), (0, -7.5)], 2.4, red, gold)
    f.web([(8, 1), (8, .3), (8, -.3), (8, -1)], [(16, 7), (14, 3.4), (14, -3.4), (16, -7)], 2.8, red, gold, True)
    f.paddles(-1.5, -2, 6, 2, "#ff8a4a", gold)
    for y, z in ((.4, 0), (.4, 3), (-1.4, 1.5)):  # shining scales
        f.mark(y, z, y + 1, z + 1.6, "#ffffff")
    f.eye(-.5, -8, 4, "#ffd257")
    f.put(-1, -2, -11, 0, -2, -11, "#ff9e8a")
    return f


def okon():
    f = Fish(8)
    f.hull([(-10, -2, 1, 2), (-9, -4, 3, 3), (-7, -5, 5, 4), (-4, -6, 6, 5), (2, -5, 5, 4), (5, -4, 3, 3), (7, -2, 2, 2)], 9,
           [(3, "#8fcf3a"), (-3, "#c3ee5a"), (-9, "#fff3c4")], "#4f8f2a", "#fff3c4", soft=2)
    for z, low, high in ((-3, -2.5, 4), (0, -3, 4), (3, -2.5, 3), (5.6, -2, 2.4)):  # the stripes of a perch
        f.mark(low, z, high, z + 1.3, "#2f6b2a")
    red, tip = ("#ff6a2f", "#ff8038"), "#ffc04a"
    f.web([(-4, 5), (2, 4.6)], [(-4.5, 11.5), (-1.5, 12), (1, 11), (3.5, 9)], 2.6, ("#5a9f2f", "#6db53a"), "#d9f27a")
    f.web([(3, 4), (6, 3)], [(6, 8.5), (8.5, 6.5)], 2.6, "#8fcf3a", "#d9f27a")
    f.web([(2, -4.5), (5, -3.5)], [(4, -9), (7, -7.5)], 2.8, red, tip)
    f.web([(-4, -5.5), (-3, -5.5)], [(-2, -9.5), (0, -8.5)], 2.4, red, tip)
    f.web([(8, 1), (8, 0), (8, -1)], [(15.5, 6), (14, 0), (15.5, -6)], [3.4, 5.4, 3.4], red, tip, True)
    f.paddles(-1.5, -2, 6, 2, red, tip)
    f.eye(0, -8, 4, "#ffd84f")
    f.put(-1, -2, -11, 0, -2, -11, "#ffb08a")
    return f


def sledz():
    f = Fish(9)
    f.hull([(-11, -1, 1, 2), (-10, -2, 2, 3), (-7, -4, 3, 4), (-1, -3, 3, 4), (4, -2, 2, 3), (7, -1, 1, 2)], 10,
           [(1, "#3f8fe0"), (0, "#7ff0f0"), (-1, "#d5f0ff"), (-9, "#ffffff")], "#1f4f9f", "#ffffff")
    f.web([(-3, 2.6), (2, 2.6)], [(-.5, 7.5), (2, 6.5), (4, 4.5)], 2.6, ("#2f74d0", "#4488e4"), "#8fd4ff")
    f.web([(3, -2), (5, -1.5)], [(6, -5), (8, -4)], 2, "#8fb8dc", "#d5f0ff")
    f.web([(9, .6), (9, 0), (9, 0), (9, -.6)], [(17, 6), (13.5, 2.2), (13.5, -2.2), (17, -6)], 2.4, ("#2f74d0", "#4488e4"), "#8fd4ff", True)
    f.paddles(-1.5, -4, 5, 1.8, "#8fc4ee", "#d5f0ff")
    f.mark(-2.6, -5.4, 1, -4.7, "#8fb8dc")  # the edge of its gill cover
    for z in (-2, 1, 4):
        f.mark(-1.2, z, -.3, z + 1.6, "#ffffff")
    f.eye(-1.6, -9.6, 3.4, "#ffe07a")
    return f


def pstrag():
    f = Fish(9)
    f.hull([(-12, -2, 1, 2), (-11, -3, 2, 3), (-9, -4, 4, 4), (-5, -5, 4, 5), (2, -4, 4, 4), (6, -3, 2, 3), (8, -2, 2, 2)], 10,
           [(1, "#9fd84f"), (-1, "#ff6f9f"), (-3, "#ffd3c0"), (-9, "#fff6e4")], "#4f8f3a", "#fff6e4", soft=2)
    for y, z in ((2, -3.6), (1.6, -1), (2.2, 1.6), (1.6, 4), (.8, 6.4)):
        f.mark(y, z, y + 1, z + 1, "#2f5a2a")
    fin, tip = "#ff8a5c", "#ffd08a"
    f.web([(-4, 3.6), (2, 3.6)], [(-2, 9), (1, 8.6), (4, 6.5)], 3, ("#7fbf45", "#93d352"), "#e4f78a")
    f.web([(6, 2)], [(8.5, 5)], 2, fin)
    f.web([(3, -3.5), (6, -2.6)], [(5, -7.5), (8, -6)], 2.7, fin, tip)
    f.web([(-3, -4.5), (-2, -4.5)], [(-1, -8), (1, -7)], 2.3, fin, tip)
    f.web([(9, 1), (9, 0), (9, -1)], [(16, 5.6), (14.5, 0), (16, -5.6)], [3.2, 5, 3.2], "#8fcf45", "#ff8a5c", True)
    f.paddles(-2, -4, 6, 2, fin, tip)
    f.eye(-.6, -10, 3.6, "#ffe07a")
    f.put(-1, -2, -13, 0, -2, -13, "#ffb0a0")
    return f


def najezka():
    f = Fish(6)
    f.hull([(-8, -4, 3, 4), (-7, -6, 5, 6), (-5, -7, 6, 7), (4, -6, 5, 6), (6, -4, 3, 4)], 7,
           [(3, "#ffb02e"), (-2, "#ffd24a"), (-9, "#fff8e4")], "#f08a1f", "#ffffff", soft=2)
    for y, z in ((2, -1), (.4, 1.6), (3, 3)):
        f.mark(y, z, y + 1.7, z + 1.7, "#e07a1a")
    thorn = "#fff6d0"
    for x, y, z in ((3, 5, -4), (3, 6, 0), (3, 5, 4), (6, 3, 2), (6, -3.5, -2), (6, -4, 3), (3, -6, -3), (3, -6.5, 2), (6.4, -1, 5)):
        size = math.sqrt(x * x + y * y + z * z)
        a, b = (tuple(p * (k / size) for p in (x, y, z)) for k in (6, 10.4))
        slat = smooth.bar(a, b, .9, .9, thorn)
        f.slats["cialo"] += [slat, slat.mirrored()]
    f.web([(-2, 6), (3, 6)], [(-1, 9.6), (2.5, 9.6), (6, 8)], 2.6, "#ff8a3c", "#ffd08a")
    f.web([(6, 1), (6, 0), (6, -1)], [(12, 3.6), (12.6, 0), (12, -3.6)], 3, "#ff8a3c", "#ffd08a", True)
    f.paddles(-1.5, -1, 5.5, 2.4, "#ff8a3c", "#ffd08a", out=.9)
    f.eye(-.4, -7.6, 4.6, "#ffffff", x=6)
    f.put(-2, -3, -9, 1, -2, -9, "#ff8f8a")  # it blows itself up
    f.card((-.8, -2.4, -9.1), (.8, -1.6, -9), "#a83a3a", ("north",), mirror=False)
    f.card((6, -2.4, -6), (6.1, -1.2, -4.2), "#ff9e8a", ("east",))
    return f


def miecznik():
    f = Fish(10)
    f.hull([(-12, -1, 1, 1), (-11, -2, 2, 3), (-8, -4, 3, 4), (-2, -3, 3, 4), (4, -2, 2, 3), (8, -1, 1, 2)], 11,
           [(1, "#3f6fe8"), (0, "#6fd8ff"), (-1, "#dcecff"), (-9, "#ffffff")], "#23409f", "#ffffff")
    for low, high, tone, thick in ((-22.5, -17, "#ffffff", .9), (-17.2, -11, "#b9cdf0", 1.5)):  # its sword
        f.card((-thick / 2, -thick / 2, low), (thick / 2, thick / 2, high), tone, smooth.SIDES[:5], mirror=False)
    f.web([(-5, 2.6), (3, 2.4)], [(-1.5, 12.5), (1.4, 10.5), (3.6, 7.6), (5.4, 5)], 3.2, ("#3f6fe8", "#5583f4"), "#8fe4ff")
    f.web([(4, -1.5)], [(7, -6)], 2.2, "#3f6fe8", "#8fd4ff")
    f.web([(10, .6), (10, 0), (10, 0), (10, -.6)], [(18, 9.5), (14.4, 4), (14.4, -4), (18, -9.5)], 2.6, ("#3f6fe8", "#5583f4"), "#8fe4ff", True)
    f.paddles(-1.6, -4, 8, 2, "#3f6fe8", "#8fd4ff", drop=.45)
    for z in (-3, 0, 3):
        f.mark(-2, z, -.2, z + .9, "#8fb4f4")
    f.eye(-1.4, -10, 3.4, "#ffd24a")
    return f


def karp():
    f = Fish(8)
    f.hull([(-10, -3, 1, 2), (-9, -4, 4, 4), (-7, -6, 6, 5), (-4, -7, 7, 6), (2, -6, 6, 5), (5, -4, 4, 4), (7, -2, 3, 2)], 9,
           [(3, "#7f7bff"), (-1, "#5fd8ff"), (-4, "#9ff4ff"), (-9, "#e4ffff")], "#5f4fe0", "#e4ffff", soft=2)
    for y, z, tone in ((3.4, -2, "#cfc4ff"), (1, .4, "#ffffff"), (3, 2.6, "#cfc4ff"), (-1.6, 2.4, "#ffffff"), (.6, 5, "#cfc4ff")):
        f.mark(y, z, y + 1.7, z + 1.7, tone, 45)  # facets that glitter
    fin, tip = ("#8f7bff", "#a994ff"), "#e9ccff"
    f.web([(-5, 6), (3, 5)], [(-4, 11.5), (-1, 14), (2.4, 11), (6, 9.6)], [2.6, 3.4, 3, 2.8], fin, tip, thick=1)
    f.web([(1, -5.5), (5, -3.5)], [(3, -11), (7, -8.5)], 2.8, fin, tip)
    f.web([(8, 1.4), (8, .4), (8, -.4), (8, -1.4)], [(18, 9.5), (15, 4), (15, -4), (18, -9.5)], 3.4, fin, tip, True)
    f.paddles(-2, -2, 8, 2.4, "#b9a6ff", tip)
    for a, b in (((2, 6, -3), (3.4, 11.6, -3.6)), ((3, 5, 1.6), (4.6, 9.6, 2.4))):  # crystals that grow on its back
        slat = smooth.bar(a, b, 1.6, 1.6, "#d8ffff*8", 45)
        f.slats["cialo"] += [slat, slat.mirrored()]
    f.eye(-.4, -8, 4.2, "#ffffff")
    f.ray((3, -2.5, -9), (4.4, -5, -10.4), .9, "#ffb0ea", mirror=True)
    f.put(-1, -3, -11, 0, -2, -11, "#ffb0ea")
    return f


def plaszczka():
    f = Fish(9)
    back, edge, light = "#5a3fd8", "#ff7ad9", "#e4d9ff"
    for z1, z2, half, high in ((-11, -8, 3, 2), (-8, -4, 7, 2), (-4, 3, 8, 3), (3, 6, 6, 2), (6, 10, 3, 1)):
        f.put(-half, 0, z1, half - 1, high - 1, z2 - 1, lambda x, y, z: light if y == 0 and z < 6 else back)
    # Two wings of smooth feathers, one step lower each, with a shining rim.
    f.web([(3, 1.2, -9), (5, 1.3, -6), (6, 1.4, -2), (6, 1.3, 2), (4, 1, 6)],
          [(10, 1.7, -7.5), (14.6, 2.6, -4), (17.6, 3.6, .4), (14.4, 2.5, 4.2), (9.4, 1.5, 8)], 5.4,
          ("#7a55f0", "#6a48e4"), edge, mirror=True, roll=90, tip=.2)
    for x, z in ((3, -2), (5.4, 1), (10, -1), (13, .6), (9, 2.6), (2, 3)):  # stars on its back
        y = 3.05 if x < 8 and -4 <= z < 3 else 2.05 if x < 6 else 1.95 + (x - 6) * .2
        f.card((x, y, z), (x + 1.2, y + .2, z + 1.2), "#fff0a0*12", ("up", "east", "west", "south", "north"))
    f.web([(9, .5)], [(19.5, 1.4)], 1.4, "#7a55f0", tail=True, thick=1.6)
    f.web([(19, 1.4), (19, 1.4), (19, 1.4)], [(22.6, 4), (23.2, 1.5), (22.6, -1.2)], 1.8, "#fff0a0", tail=True)
    f.card((1, 2, -10), (4, 4.4, -7), back, smooth.SIDES)
    f.eye(2, -9.8, 2.6, "#fff0a0", x=4)
    f.card((1, 0, -13), (3, 1.4, -11), edge, smooth.SIDES)
    return f


SPECIES = {"plotka": plotka, "okon": okon, "sledz": sledz, "pstrag": pstrag, "najezka": najezka,
           "miecznik": miecznik, "karp": karp, "plaszczka": plaszczka}


class Palette:
    def __init__(self):
        self.cells = {}

    def uv(self, colour):
        i = self.cells.setdefault(colour.partition("*")[0], len(self.cells))
        assert i < 256, "too many colours for one picture"
        x, y = i % 16, i // 16
        return [x + .25, y + .25, x + .75, y + .75]


SIDES = {"west": (-1, 0, 0), "east": (1, 0, 0), "down": (0, -1, 0), "up": (0, 1, 0), "north": (0, 0, -1), "south": (0, 0, 1)}


def boxes(cubes, inner=frozenset(), axes=(2, 1, 0)):
    """Joins cubes of one colour into boxes, first along the first axis. The inner ones fit to every colour."""
    left = {p: colour for p, colour in cubes.items() if p not in inner}
    for start in sorted(left, key=lambda p: (p[1], p[0], p[2])):
        if start not in left:
            continue
        colour, low, high = left[start], list(start), list(start)
        for axis in axes:
            while True:
                flat = [range(low[i], high[i] + 1) for i in range(3)]
                flat[axis] = (high[axis] + 1,)
                layer = [(a, b, c) for a in flat[0] for b in flat[1] for c in flat[2]]
                if all(p in inner for p in layer) or any(p not in inner and left.get(p) != colour for p in layer):
                    break
                high[axis] += 1
        for p in [(a, b, c) for a in range(low[0], high[0] + 1) for b in range(low[1], high[1] + 1)
                  for c in range(low[2], high[2] + 1)]:
            left.pop(p, None)
        yield tuple(low), tuple(high), colour


def shape(cubes, solid, inner, axes):
    """The boxes of a model with the sides that can be seen: (low, high, colour, sides)."""
    found = []
    for low, high, colour in boxes(cubes, inner, axes):
        hides, seen = cubes if "~" in colour else solid, []
        for side, step in SIDES.items():
            axis = next(i for i in range(3) if step[i])
            flat = [range(low[i], high[i] + 1) for i in range(3)]
            flat[axis] = [(high if step[axis] > 0 else low)[axis] + step[axis]]
            if any((a, b, c) not in hides for a in flat[0] for b in flat[1] for c in flat[2]):
                seen.append(side)
        if seen:  # a box without any face would make the game refuse the whole model
            found.append((low, high, colour, seen))
    return found


def model(cubes, palette, picture="paleta", slats=()):
    solid = {p for p, colour in cubes.items() if "~" not in colour}
    unseen = {p for p in solid if all((p[0] + a, p[1] + b, p[2] + c) in solid for a, b, c in SIDES.values())}
    best = min((shape(cubes, solid, inner, axes) for axes in itertools.permutations(range(3)) for inner in (unseen, set())),
               key=lambda found: sum(len(box[3]) for box in found))
    elements = []
    for low, high, colour, seen in best:
        box = {"from": [v + 8 for v in low], "to": [v + 9 for v in high],
               "faces": {side: {"texture": "#p", "uv": palette.uv(colour)} for side in seen}}
        elements.append((colour, box))
    for slat in slats:
        elements.append((slat.tone(slat.sides[0]), smooth.element(slat, lambda c: {"texture": "#p", "uv": palette.uv(c)})))
    # Glass comes last: the game draws a model in this order, and what is behind the glass has to be there first.
    elements.sort(key=lambda found: "~" in found[0])
    elements = [box | ({"light_emission": int(colour.partition("*")[2])} if "*" in colour else {}) for colour, box in elements]
    return {"textures": {"p": f"mchosting:item/{FOLDER}/{picture}"}, "elements": elements}


def rgb(colour):
    return tuple(int(colour[i:i + 2], 16) for i in (1, 3, 5))


def ramp(light, stops):
    place = light * (len(stops) - 1)
    i = min(int(place), len(stops) - 2)
    a, b = rgb(stops[i]), rgb(stops[i + 1])
    return tuple(round(a[k] + (b[k] - a[k]) * (place - i)) for k in range(3))


def recolour(colour, mutation):
    r, g, b = rgb(colour)
    solid = int(colour.partition("~")[2] or 255)
    if colour == EYE or mutation is None:
        return r, g, b, solid
    h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
    light = (.3 * r + .59 * g + .11 * b) / 255
    if mutation == "lodowa":
        return *ramp(light, ("#1c5fb0", "#4fb4ec", "#a5ecff", "#ffffff")), solid
    if mutation == "zlota":
        return *ramp(light, ("#8a4a08", "#e08a12", "#ffc93c", "#fff6b8")), solid
    if mutation == "widmowa":
        return *ramp(light, ("#0f5a63", "#25b39a", "#7dffd9", "#f0fffb")), min(150, solid)
    r, g, b = colorsys.hsv_to_rgb(h, min(1, s * 1.35 + (.05 if s > .1 else 0)), min(1, v * .75 + .35))
    return round(r * 255), round(g * 255), round(b * 255), solid


# The bar of a fight. The numbers are the same as in ReelBar.java.
FRAME, HIGH, TRACK, TRACK_LEFT, ASCENT = 180, 26, 164, 8, 18
FIELD_TOP, FIELD_HIGH, DONE_TOP, DONE_HIGH = 4, 11, 19, 3
FISH_ICON = ("..........###.",
             "#...#######..",
             "##.#########.",
             "#############",
             "#############",
             "#############",
             "##.#########.",
             "#...#######..",
             "......###....")


def bar(g, Image, ImageDraw):
    folder = ("textures", "font", FOLDER)
    clear = (0, 0, 0, 0)
    frame = Image.new("RGBA", (FRAME, HIGH), clear)
    d = ImageDraw.Draw(frame)
    d.rounded_rectangle((0, 0, FRAME - 1, HIGH - 1), 3, (24, 17, 20, 255))
    d.rounded_rectangle((1, 1, FRAME - 2, HIGH - 2), 2, (122, 78, 44, 255))
    d.line((3, 1, FRAME - 4, 1), (176, 118, 66, 255))
    d.line((3, HIGH - 2, FRAME - 4, HIGH - 2), (78, 48, 30, 255))
    for x in (3, FRAME - 5):
        for y in (3, HIGH - 5):
            d.rectangle((x, y, x + 1, y + 1), (232, 196, 110, 255))
    left, right = TRACK_LEFT, TRACK_LEFT + TRACK - 1
    d.rectangle((left - 1, FIELD_TOP - 1, right + 1, FIELD_TOP + FIELD_HIGH), (24, 17, 20, 255))
    for y in range(FIELD_HIGH):
        t = y / (FIELD_HIGH - 1)
        d.line((left, FIELD_TOP + y, right, FIELD_TOP + y), (round(36 - 18 * t), round(112 - 58 * t), round(158 - 60 * t), 255))
    for i in range(0, TRACK - 6, 9):
        y = FIELD_TOP + 2 + (i * 7 // 9) % 8
        d.line((left + i, y, left + i + 3, y), (74, 160, 200, 255))
    d.rectangle((left - 1, DONE_TOP - 1, right + 1, DONE_TOP + DONE_HIGH), (24, 17, 20, 255))
    d.rectangle((left, DONE_TOP, right, DONE_TOP + DONE_HIGH - 1), (52, 38, 40, 255))
    g.save(frame, *folder, "rama.png")
    providers = []

    def glyph(name, char):
        providers.append({"type": "bitmap", "file": f"mchosting:font/{FOLDER}/{name}.png", "height": HIGH, "ascent": ASCENT,
                          "chars": [chr(char)]})

    glyph("rama", 0xE000)
    for name, char, flip in (("ryba_prawo", 0xE001, False), ("ryba_lewo", 0xE002, True)):
        icon = Image.new("RGBA", (13, HIGH), clear)
        rows = [row[:13] for row in FISH_ICON]
        for y, row in enumerate(rows):
            for x, mark in enumerate(row):
                if mark == "#":
                    edge = any(not (0 <= x + a < 13 and 0 <= y + b < 9) or rows[y + b][x + a] != "#"
                               for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                    light = 60 if edge else 255 if y < 4 else 215
                    icon.putpixel((x, FIELD_TOP + 1 + y), (light, light, light, 255))
        for y in (3, 4):
            icon.putpixel((10, FIELD_TOP + 1 + y - 1), (20, 20, 28, 255))
        g.save(icon.transpose(Image.Transpose.FLIP_LEFT_RIGHT) if flip else icon, *folder, name + ".png")
        glyph(name, char)
    for bit in range(8):
        wide = 1 << bit
        for name, char, top, high, alpha in ((f"pole_{bit}", 0xE010 + bit, FIELD_TOP, FIELD_HIGH, 205),
                                             (f"postep_{bit}", 0xE020 + bit, DONE_TOP, DONE_HIGH, 255)):
            strip = Image.new("RGBA", (wide, HIGH), clear)
            for y in range(high):
                light = 255 if y == 0 else 175 if y == high - 1 else 222
                for x in range(wide):
                    strip.putpixel((x, top + y), (light, light, light, alpha))
            g.save(strip, *folder, name + ".png")
            glyph(name, char)
    steps = {chr(0xE030 + bit): 1 << bit for bit in range(9)} | {chr(0xE040 + bit): -(1 << bit) for bit in range(9)}
    providers.append({"type": "space", "advances": steps})
    g.write_json({"providers": providers}, "font", FOLDER + ".json")


def shown(sculptures, wide, high, lift):
    """How the game turns, moves and scales a fish for a window, so that its picture fills wide by high pixels; lift moves it
    up from the middle of its slot. The body and the tail are shown the same way, so together they are the whole fish."""
    corners = [[v - 8 for v in corner] for sculpture in sculptures for box in sculpture["elements"]
               for corner in smooth.corners(box)]
    size = [max(c[i] for c in corners) - min(c[i] for c in corners) for i in range(3)]
    tilt, turn = (52 if size[0] > size[1] * 1.6 else 14), -62  # flat fish and crabs are shown more from above
    a, t = math.radians(turn), math.radians(tilt)
    across = [x * math.cos(a) + z * math.sin(a) for x, _, z in corners]
    up = [y * math.cos(t) - (z * math.cos(a) - x * math.sin(a)) * math.sin(t) for x, y, z in corners]
    scale = min(wide / (max(across) - min(across)), high / (max(up) - min(up)), 4)
    return {"gui": {"rotation": [tilt, turn, 0], "scale": [round(scale, 3)] * 3,
                    "translation": [round(-(max(across) + min(across)) / 2 * scale, 2), round(lift - (max(up) + min(up)) / 2 * scale, 2), 0]}}


def icons(g, species, large, picture, mutations):
    """The pictures of a fish for the windows, plain, in every mutation and as a dark shadow: ikona_ for a slot, and duza_
    for its own page of the klaser. The small one needs no models of its own, because how it is shown in a window is written
    in the models that swim; the large one inherits their shape. In the water the dark one swims in two parts, and the plugin
    makes it darker the nearer it comes to the top (Java: Shade.java)."""
    parts, looks = ("cialo", "ogon"), {None: picture} | {m: f"{picture}_{m}" for m in mutations}
    path = f"mchosting:item/{FOLDER}/"

    def item(name, models, **more):
        g.write_json({"model": {"type": "minecraft:composite", "models": [{"type": "minecraft:model", "model": path + m} for m in models]}} | more,
                     "items", FOLDER, name + ".json", compact=True)

    def child(name, parent, colours, **more):
        g.write_json({"parent": path + parent, "textures": {"p": path + colours}} | more, "models", "item", FOLDER, name + ".json", compact=True)

    for mutation, colours in looks.items():
        end = f"_{mutation}" if mutation else ""
        item(f"ikona_{species}{end}", [f"{species}_{part}{end}" for part in parts])
        for part in parts:
            child(f"duza_{species}_{part}{end}", f"duza_{species}_{part}" if mutation else f"{species}_{part}", colours,
                  **({} if mutation else {"display": large}))
        item(f"duza_{species}{end}", [f"duza_{species}_{part}{end}" for part in parts], oversized_in_gui=True)
    for part in parts:
        child(f"cien_{species}_{part}", f"{species}_{part}", "paleta_cien")
        child(f"duzy_cien_{species}_{part}", f"duza_{species}_{part}", "paleta_cien")
        g.write_json({"model": {"type": "minecraft:model", "model": path + f"cien_{species}_{part}",
                                "tints": [{"type": "minecraft:custom_model_data", "index": 0, "default": 0xFFFFFF}]}},
                     "items", FOLDER, f"cien_{species}_{part}.json", compact=True)
    item(f"cien_{species}", [f"cien_{species}_{part}" for part in parts])
    item(f"duzy_cien_{species}", [f"duzy_cien_{species}_{part}" for part in parts], oversized_in_gui=True)


def page(g, name, fish, table, mutations=MUTATIONS):
    """All fish of one page of the album with the pictures that hold their colours."""
    from PIL import Image

    palette, picture = Palette(), "paleta" + (f"_{name}" if name else "")
    for species, sculpt in fish.items():
        assert species not in table, f"two fish are called {species}"
        animal = sculpt()
        table[species] = {"pivot": animal.pivot, "faces": 0}
        sculptures = {}
        for part, cubes in (("cialo", animal.body), ("ogon", animal.tail)):
            slats = animal.slats[part]
            assert cubes or slats, f"{species} has no {part}"
            assert all(-24 <= v <= 23 for cube in cubes for v in cube), f"{species} is too big for a model"
            sculptures[part] = model(cubes, palette, picture, slats)
            assert all(-16 <= v <= 32 for box in sculptures[part]["elements"] for v in box["from"] + box["to"]), f"{species} is too big"
            for box in sculptures[part]["elements"]:
                for face in box["faces"].values():
                    face["tintindex"] = 0  # only the shadow in the water has a tint, see icons
        # In a slot there is room for the gems of the klaser below the fish; the large one is lower than its slot.
        small, large = shown(sculptures.values(), 15.6, 13.2, 1.3), shown(sculptures.values(), 40, 27, -8.5)
        icons(g, species, large, picture, mutations)
        for part, sculpture in sculptures.items():
            sculpture["display"] = small
            file = f"{species}_{part}"
            table[species]["faces"] += sum(len(e["faces"]) for e in sculpture["elements"])
            g.write_json(sculpture, "models", "item", FOLDER, file + ".json", compact=True)
            for mutation in (None, *mutations):
                own = file + (f"_{mutation}" if mutation else "")
                if mutation:
                    g.write_json({"parent": f"mchosting:item/{FOLDER}/{file}",
                                  "textures": {"p": f"mchosting:item/{FOLDER}/{picture}_{mutation}"}},
                                 "models", "item", FOLDER, own + ".json", compact=True)
                g.write_json({"model": {"type": "minecraft:model", "model": f"mchosting:item/{FOLDER}/{own}"}},
                             "items", FOLDER, own + ".json", compact=True)
        row = table[species]
        print(f"{species:14} joint {row['pivot']:3}  {row['faces']:4} faces")
    print(f"{picture}: {len(palette.cells)} colours of 256")
    for mutation in (None, *mutations):
        image = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
        for colour, i in palette.cells.items():
            image.putpixel((i % 16, i // 16), recolour(colour, mutation))
        g.save(image, "textures", "item", FOLDER, picture + (f"_{mutation}" if mutation else "") + ".png")


# What a rare fish brings out of the water with it (Java: Fanfare.java): the light and the deep tone of every rarity.
LIGHTS = {"epicka": ("#e3c2ff", "#b45cff"), "legendarna": ("#fff0b0", "#ffb51f"), "mityczna": ("#ffc9da", "#ff4f86"),
          "pradawna": ("#ffd9a8", "#ff6a1f"), "sekretna": ("#ffffff", "#8fd8ff")}


def beam(palette, light, deep):
    """A column of light: two shells of glass and a bright core, fading to the top. Only its sides are drawn."""
    elements = []
    for half, colour, solid in ((3, "#ffffff", 210), (7, light, 120), (12, deep, 70)):
        for step in range(8):
            shine = round(solid * (1 - step / 8) ** 1.3)
            if shine < 8:
                continue
            uv = palette.uv(f"{colour}~{shine}")
            elements.append({"from": [8 - half, -16 + step * 6, 8 - half], "to": [8 + half, -10 + step * 6, 8 + half], "light_emission": 15,
                             "faces": {side: {"texture": "#p", "uv": uv} for side in ("north", "south", "east", "west")}})
    return elements


def ripple(light, deep):
    """A ring that lies on the water."""
    cubes = {}
    for x in range(-24, 24):
        for z in range(-24, 24):
            r = math.hypot(x + .5, z + .5)
            if 20 <= r <= 23.4:
                cubes[x, 0, z] = f"{light}~200*15" if r < 22 else f"{deep}~150*15"
    return cubes


def halo(palette, light, deep):
    """A wheel that turns behind the fish: a ring, twelve rays that fade to their ends, and a bead before every other."""
    elements = []

    def bar(angle, low, high, half, thick, colour):
        elements.append({"from": [8 - half, 8 + low, 8 - thick], "to": [8 + half, 8 + high, 8 + thick], "light_emission": 15,
                         "rotation": {"origin": [8, 8, 8], "axis": "z", "angle": angle},
                         "faces": {side: {"texture": "#p", "uv": palette.uv(colour)} for side in ("north", "south", "east", "west", "up", "down")}})

    for i in range(12):
        long = i % 2 == 0
        for step, solid in enumerate((200, 170, 130, 80) if long else (170, 130, 80)):
            start = 5 + step * 4.75
            bar(i * 30, start, start + 4.75, 1.2 + step * .35, .35, f"{light if long else deep}~{solid}")
        if long:
            bar(i * 30 + 15, 13.4, 16.6, 1.6, 1.3, light)
    for i in range(24):
        bar(i * 15, 14.4, 15.6, 2.06, .7, deep)
    return elements


def lights(g):
    from PIL import Image

    palette, picture = Palette(), "paleta_blask"
    for rarity, (light, deep) in LIGHTS.items():
        picked = {"p": f"mchosting:item/{FOLDER}/{picture}"}
        for name, sculpture in (("blask", {"textures": picked, "elements": beam(palette, light, deep)}),
                                ("krag", model(ripple(light, deep), palette, picture)),
                                ("aureola", {"textures": picked, "elements": halo(palette, light, deep)})):
            file = f"{name}_{rarity}"
            g.write_json(sculpture, "models", "item", FOLDER, file + ".json", compact=True)
            g.write_json({"model": {"type": "minecraft:model", "model": f"mchosting:item/{FOLDER}/{file}"}},
                         "items", FOLDER, file + ".json", compact=True)
            print(f"{file:20} {sum(len(e['faces']) for e in sculpture['elements']):4} faces")
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    for colour, i in palette.cells.items():
        image.putpixel((i % 16, i // 16), recolour(colour, None))
    g.save(image, "textures", "item", FOLDER, picture + ".png")


def shadow(g):
    """The colours of a fish that was not caught yet."""
    from PIL import Image

    image = Image.new("RGBA", (16, 16))
    for i in range(256):
        image.putpixel((i % 16, i // 16), (*rgb(("#275a7a", "#2d6588", "#337096")[i % 3]), 255))
    g.save(image, "textures", "item", FOLDER, "paleta_cien.png")


def build(g):
    from PIL import Image, ImageDraw

    from lowisko_fish import MORE

    table = {}
    page(g, "", SPECIES | MORE, table)
    for island in ISLANDS:
        page(g, island, importlib.import_module(f"lowisko_fish_{island}").FISH, table)
    page(g, "goscie", importlib.import_module("lowisko_fish_goscie").FISH, table)
    page(g, "pradawne", importlib.import_module("lowisko_fish_pradawne").FISH, table, ())
    # FishTest compares the joints with Species.java.
    g.write_json(table, "lowisko_ryby.json", base=os.path.dirname(os.path.abspath(__file__)))
    shadow(g)
    lights(g)
    bar(g, Image, ImageDraw)


if __name__ == "__main__":
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import generator

    build(generator)
