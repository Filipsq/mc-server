"""Jak złowić Lewiatana: what every fishing rod is built of (lowisko_rods.py), all out of slats (lowisko_smooth.py).

x runs along the rod from the end of the grip (0) to the tip (39), y is up from it, z to its sides; the crank is on +z. The middle
of the rod is y = z = 0. Numbers are cubes, half a pixel of an item each.

What decides about the look is the view of the player: they see the front half of the rod (from x = 15 on) from above and from its
-z side. So an ornament that is flat leans with its top to +z (`Rod.group(lean=...)`), and round ones look good from everywhere.

A tone is one colour or three: for what looks up, to the sides and down. Only what somebody can see gets a face.
"""
import contextlib
import math

import lowisko_smooth as smooth

TIP = 39
# Where the pieces of a bent rod begin (lowisko_twin.py, Stance.java). What is long ends there.
JOINTS = (0, 14, 20, 26, 32)
LINE = "#e8eef2"
# In the hand the wide sides stand in the shade, where a pale yellow turns into an olive: so all golds and flames here are warm.
GOLD = ("#ffd35c", "#ffb02e", "#b05f18")
STEEL = ("#f2f6f9", "#bcc8d1", "#75828e")
DARK = ("#4c5866", "#333d49", "#1f2630")
CORK = ("#e8c391", "#d2a56c", "#a1763f")
WHITE = ("#ffffff", "#e6ebf0", "#b5c0cc")
AXES = {"west": (-1, 0, 0), "east": (1, 0, 0), "down": (0, -1, 0), "up": (0, 1, 0), "north": (0, 0, -1), "south": (0, 0, 1)}


FULL = 1.16  # how much thicker than its numbers a rod is, so that it reads in a small slot


def tones(colour, up=.3, down=.34):
    """A colour with the light on it and the shadow under it: warmer and lighter up, cooler and darker down."""
    plain, star, glow = colour.partition("*")
    c = [int(plain[i:i + 2], 16) for i in (1, 3, 5)]
    write = lambda v: "#" + "".join(f"{max(0, min(255, round(p / 5) * 5)):02x}" for p in v) + star + glow
    return write([p + (q - p) * up for p, q in zip(c, (255, 250, 225))]), write(c), write([p + (q - p) * down for p, q in zip(c, (12, 12, 48))])


def add(a, b, k=1.):
    return tuple(p + q * k for p, q in zip(a, b))


def mix(a, b, t):
    return tuple(p + (q - p) * t for p, q in zip(a, b))


def turned(slat, spin, about, move=(0, 0, 0), size=1.):
    """The slat after one more turn (rows of a matrix) around a point, and as many times bigger."""
    own = smooth.matrix(slat.turn)
    middle = mix(slat.low, slat.high, .5)
    apply = lambda m, v: tuple(smooth.dot(row, v) for row in m)
    place = add(slat.about, apply(own, smooth.less(middle, slat.about)))
    place = add(add(about, apply(spin, smooth.less(place, about)), size), move)
    half = tuple((b - a) / 2 * size for a, b in zip(slat.low, slat.high))
    new = smooth.Slat(smooth.less(place, half), add(place, half), slat.colour, smooth.degrees(*zip(*smooth.times(spin, own))), slat.sides, place)
    new.at = slat.at
    return new


class Rod:
    def __init__(self):
        self.slats, self.bobs = [], []
        self.long = 8.2  # of the line at rest

    # ---- shapes

    def slat(self, low, high, tone, turn=(0, 0, 0), sides=smooth.SIDES, about=None):
        slat = smooth.Slat(low, high, "", turn, sides, about)
        rows = smooth.matrix(slat.turn)
        if isinstance(tone, dict):
            slat.colour = tone
        else:
            light, middle, dark = (tone,) * 3 if isinstance(tone, str) else tone
            slat.colour = {}
            for side in slat.sides:
                y = smooth.dot(rows[1], AXES[side])
                slat.colour[side] = light if y > .45 else dark if y < -.45 else middle
        slat.at = None
        self.slats.append(slat)
        return slat

    def bar(self, a, b, wide, thick, tone, roll=0, ends="", over=0, only=None):
        """A stick between two points; ends: which of its ends are seen ("a", "b" or "ab"); only: a rule for the direction of a side."""
        slat = smooth.bar(a, b, wide, thick, "", roll, smooth.SIDES, over)
        rows, way = smooth.matrix(slat.turn), smooth.one(smooth.less(b, a))
        seen = []
        for side, step in AXES.items():
            out = tuple(smooth.dot(row, step) for row in rows)
            along = smooth.dot(out, way)
            if (along > .8 and "b" not in ends) or (along < -.8 and "a" not in ends) or (only and abs(along) < .8 and not only(out)):
                continue
            seen.append(side)
        return self.slat(slat.low, slat.high, tone, slat.turn, seen)

    def plank(self, p00, p01, p10, p11, tone, outside, over=.05):
        """One flat piece on four points, only its outer side; the light falls on it from above."""
        run = tuple((a + b - c - d) / 2 for a, b, c, d in zip(p10, p11, p00, p01))
        rise = tuple((a + b - c - d) / 2 for a, b, c, d in zip(p01, p11, p00, p10))
        way = smooth.one(run)
        up = smooth.one(add(rise, way, -smooth.dot(rise, way)))
        across = smooth.cross(up, way)
        side = "east" if smooth.dot(across, outside) >= 0 else "west"
        middle = tuple(sum(p) / 4 for p in zip(p00, p01, p10, p11))
        ends = sorted(smooth.long(smooth.less(q, p)) for p, q in ((p00, p01), (p10, p11)))
        wider = .55 if ends[0] > ends[1] * .8 else .8  # rather a little too wide than a hole
        size = (.12, (ends[0] * (1 - wider) + ends[1] * wider) / 2 + .015, smooth.long(run) / 2 + over)
        middle = add(middle, across, -.12 if side == "east" else .12)
        return self.slat(smooth.less(middle, size), add(middle, size), tone, smooth.degrees(across, up, way), (side,))

    def tube(self, points, radii, tone, n=8, ends="", roll=0., over=.05, flat=1.):
        """A round thing along a line of points that gets thicker and thinner. tone: one for all, or one for every part between two
        points; flat: how much of its size it has upwards."""
        points = [(p, 0, 0) if isinstance(p, (int, float)) else p for p in points]
        ways = [smooth.one(smooth.less(b, a)) for a, b in zip(points, points[1:])]
        rings, last = [], None
        for i, (p, r) in enumerate(zip(points, radii)):
            way = smooth.one(add(ways[max(0, i - 1)], ways[min(i, len(ways) - 1)]))
            start = last or ((0, 1, 0) if abs(way[1]) < .9 else (0, 0, -1))
            up = smooth.one(add(start, way, -smooth.dot(start, way)))
            last, side = up, smooth.cross(way, up)
            rings.append([[add(add(p, up, flat * r * (math.cos(a) - math.sin(a) * s * math.tan(math.pi / n))), side,
                               r * (math.sin(a) + math.cos(a) * s * math.tan(math.pi / n))) for s in (-1, 1)]
                          for a in (roll * math.pi / 180 + k * 2 * math.pi / n for k in range(n))])
        many = isinstance(tone, list)
        for i, (a, b) in enumerate(zip(rings, rings[1:])):
            paint = tone[i % len(tone)] if many else tone
            axis = mix(points[i], points[i + 1], .5)
            if n % 2 == 0 and flat == 1 and abs(radii[i] - radii[i + 1]) < .01 and (i == 0 or ways[i] == ways[i - 1]) and (i == len(ways) - 1 or ways[i] == ways[i + 1]):
                # Straight: a box for every two sides that look away from each other, which also closes the ends.
                r, half = radii[i], smooth.long(smooth.less(points[i + 1], points[i])) / 2 + over
                for k in range(n // 2):
                    out = smooth.one(smooth.less(mix(*a[k], .5), points[i]))
                    third = smooth.cross(ways[i], out)
                    size = (half + (k * .02 if ends else 0), r, r * math.tan(math.pi / n) + .015)
                    sides = ["up", "down"] + (["west"] if "a" in ends and i == 0 else []) + (["east"] if "b" in ends and i == len(ways) - 1 else [])
                    self.slat(smooth.less(axis, size), add(axis, size), paint, smooth.degrees(ways[i], out, third), sides)
                continue
            for k in range(n):
                p00, p01, p10, p11 = *a[k], *b[k]
                self.plank(p00, p01, p10, p11, paint, smooth.less(mix(mix(p00, p01, .5), mix(p10, p11, .5), .5), axis), over)
            for end, which in ((0, "a"), (-1, "b")):
                if which in ends and i == (0 if end == 0 else len(ways) - 1):
                    self.cap(points[end], ways[end], radii[end], paint, n, roll, -1 if end == 0 else 1)

    def cap(self, at, way, r, tone, n, roll, sign):
        start = (0, 1, 0) if abs(way[1]) < .9 else (0, 0, -1)
        up = smooth.one(add(start, way, -smooth.dot(start, way)))
        side = smooth.cross(way, up)
        for k in range(max(1, n // 2)):
            a = roll * math.pi / 180 + k * 2 * math.pi / n
            out = add(tuple(p * math.cos(a) for p in up), side, math.sin(a))
            size = (.1 + k * .02, r, r * math.tan(math.pi / n))
            middle = add(at, way, -.1 * sign + .02 * sign)
            self.slat(smooth.less(middle, size), add(middle, size), tone, smooth.degrees(way, out, smooth.cross(way, out)), ("east" if sign > 0 else "west",))

    def spike(self, a, b, r, tone, n=4, end=""):
        """A thorn: thinner and thinner, a big one in two steps."""
        if r > .42:
            self.tube([a, mix(a, b, .5), b], [r, r * .66, r * .2], tone, n, end)
        else:
            self.tube([a, b], [r, r * .34], tone, n, end)

    def strip(self, a, b, wide, thick, tone, normal=(0, 0, 1), tip=False, ends="", rims=True, edge=None):
        """A flat piece from a to b that looks towards normal; tip: it ends in a point (and gets longer by half of its width)."""
        way = smooth.one(smooth.less(b, a))
        out = smooth.one(add(normal, way, -smooth.dot(normal, way)))
        axes = way, out, smooth.cross(way, out)
        size = (smooth.long(smooth.less(b, a)) / 2, thick / 2, wide / 2)
        middle = mix(a, b, .5)
        sides = ["up", "down"] + (["north", "south"] if rims else []) + (["west"] if "a" in ends else []) + (["east"] if "b" in ends else [])
        self.slat(smooth.less(middle, size), add(middle, size), tone, smooth.degrees(*axes), sides)
        if tip:
            k = math.sqrt(.5)
            size = (wide * k / 2, thick / 2 - .02, wide * k / 2)
            axes = tuple(k * (p + q) for p, q in zip(way, axes[2])), out, tuple(k * (q - p) for p, q in zip(way, axes[2]))
            self.slat(smooth.less(b, size), add(b, size), edge or tone, smooth.degrees(*axes), ["up", "down"] + (["east", "south"] if rims else []))

    def crystal(self, a, b, r, tone, light=None):
        """A six-sided crystal: its point is the corner of a cube, which fits on it exactly. r: to its corners."""
        way = smooth.one(smooth.less(b, a))
        size = r / math.sqrt(2 / 3)
        self.tube([a, add(b, way, -1.1 * size)], [r * .87] * 2, tone, 6, over=0)
        self.corner(add(b, way, -size * math.sqrt(3) / 2), size, light or tone, way)

    def shard(self, a, b, wide, tone, light=None, normal=(0, 0, 1), deep=.62):
        """A splinter of ice or glass with a sharp edge at its end; the upper third is lighter."""
        way = smooth.one(smooth.less(b, a))
        turn = add(b, way, -wide / 2)
        cut = mix(a, turn, .68) if light else turn
        self.strip(a, cut, wide, wide * deep, tone, normal, tip=not light)
        if light:
            self.strip(cut, turn, wide * .98, wide * deep * .98, light, normal, tip=True)

    def corner(self, at, size, tone, way=(0, 1, 0)):
        """A cube that stands on its corner: a spark, or the point of a crystal."""
        start = (0, 1, 0) if abs(way[1]) < .9 else (0, 0, -1)
        way = smooth.one(way)
        up = smooth.one(add(start, way, -smooth.dot(start, way)))
        side = smooth.cross(way, up)
        axes = [tuple(w * math.sqrt(1 / 3) + math.sqrt(2 / 3) * (u * math.cos(t) + s * math.sin(t)) for w, u, s in zip(way, up, side))
                for t in (math.radians(30 + 120 * k) for k in range(3))]
        half = (size / 2,) * 3
        self.slat(smooth.less(at, half), add(at, half), tone, smooth.degrees(*axes))

    def ball(self, at, r, tone, turn=(0, 0, 0)):
        """A round thing: eighteen square sides out of nine boxes, and a cube that fills the corners between them."""
        k = math.tan(math.pi / 8) * 1.03
        with self.group(turn=turn, about=at):
            for size, sides in (((1, k, k), ("east", "west")), ((k, 1, k), ("up", "down")), ((k, k, 1), ("north", "south"))):
                self.slat(add(at, size, -r), add(at, size, r), tone, sides=sides)
            for spin in ((45, 0, 0), (0, 45, 0), (0, 0, 45)):
                size, sides = ((k, 1, 1), ("up", "down", "north", "south")) if spin[0] else ((1, k, 1), ("east", "west", "north", "south")) if spin[1] else ((1, 1, k), ("east", "west", "up", "down"))
                for side in ("a", "b"):
                    narrow = list(size)
                    axis = [i for i in range(3) if size[i] == 1][side == "b"]
                    narrow[axis] = k
                    seen = [("west", "east"), ("down", "up"), ("north", "south")][next(i for i in range(3) if narrow[i] == 1)]
                    self.slat(add(at, narrow, -r), add(at, narrow, r), tone, spin, seen)
            self.slat(add(at, (.74, .74, .74), -r), add(at, (.74, .74, .74), r), tone)

    def hoop(self, at, radius, wide, thick, tone, n=8, turn=0, sides=("north", "south", "up", "down"), part=(0, None)):
        """A flat ring that looks to the sides (z); tone: a list takes turns; part: the first and the last of its n bars."""
        half = (radius + wide / 2) * math.tan(math.pi / n)
        for k in range(part[0], part[1] if part[1] is not None else n):
            paint = tone[k % len(tone)] if isinstance(tone, list) else tone
            low = (at[0] - half, at[1] + radius - wide / 2, at[2] - thick / 2 - k % 2 * .02)
            self.slat(low, (at[0] + half, at[1] + radius + wide / 2, at[2] + thick / 2 + k % 2 * .02), paint, (0, 0, turn + k * 360 / n), sides, at)

    def disc(self, at, r, half, tone, n=8, ends=("south", "north"), rims=True):
        """A drum or a plate that looks to the sides (z); every flat side costs n / 2 faces."""
        for k in range(n // 2):
            size = (r * math.tan(math.pi / n), r, half + k * .015)
            self.slat(smooth.less(at, size), add(at, size), tone, (0, 0, k * 360 / n), (("up", "down") if rims else ()) + tuple(ends))

    @contextlib.contextmanager
    def group(self, lean=0, turn=(0, 0, 0), about=(0, 0, 0), move=(0, 0, 0), at=None, size=1.):
        """What is made inside is turned as a whole: lean brings its top to +z, to the eyes of the player. at: where along the rod it
        sits, so that it stays in one piece when the rod bends; inside of another
        group its own place counts."""
        first = len(self.slats)
        yield
        spin = smooth.matrix((turn[0] + lean, turn[1], turn[2]))
        for i in range(first, len(self.slats)):
            slat = turned(self.slats[i], spin, about, move, size)
            slat.at = slat.at if slat.at is not None else at
            self.slats[i] = slat

    # ---- parts of a rod

    def blank(self, tone, radii=(1., .86, .7, .54, .3), first=14, n=(6, 6, 6, 6), bands=1, end=38.6):
        """The rod itself, thinner from joint to joint. tone: one for all, or a list that takes turns; bands: how many of them lie
        between two joints."""
        paint, k = tone if isinstance(tone, list) else [tone], 0
        for i, (a, b) in enumerate(zip(JOINTS[1:], JOINTS[2:] + (end,))):
            a = first if i == 0 else a
            for j in range(bands):
                p, q = a + (b - a) * j / bands, a + (b - a) * (j + 1) / bands
                width = lambda x: FULL * (radii[i] + (radii[i + 1] - radii[i]) * (x - a) / (b - a))
                # It reaches a little into its neighbour, so that nothing opens when it bends.
                self.tube([p, q + (.12 if j == bands - 1 else 0)], [width(p), width(q)], paint[k % len(paint)], n[i], over=.0)
                k += 1

    def rings(self, tone, radii=(.86, .7, .54), at=JOINTS[2:], line=LINE, eye=.62, wide=.9, rise=.2, reel=(12.4, -2.7), end=.3):
        """At every joint a collar with an eye under it, and the line through them, from the reel to the tip."""
        spots = [(14, reel[1] + .55)]
        for x, r in zip(at, (FULL * r for r in radii)):
            self.tube([x - .2, x - .2 + wide], [r + rise] * 2, tone, 6, over=0)
            y = -r - rise - eye * .8
            for k in range(4):
                a = math.radians(45 + 90 * k)
                middle = (x + .25, y + math.cos(a) * eye * .8, math.sin(a) * eye * .8)
                self.slat(add(middle, (-.2 - k % 2 * .01, -.13, -eye * .8 - .13)), add(middle, (.2 + k % 2 * .01, .13, eye * .8 + .13)), tone,
                          (math.degrees(a), 0, 0), ("up", "east"))
            spots.append((x + .25, y))
        self.tube([38.1, 39], [end + .2] * 2, tone, 6, "b", over=0)
        spots.append((38.6, -end - .1))
        self.thread([reel] + spots, line)

    def thread(self, spots, colour=LINE, thick=.17):
        for a, b in zip(spots, spots[1:]):
            self.bar((*a, 0), (*b, 0), thick, thick, colour, only=lambda out: abs(out[2]) > .5)

    def grip(self, tone, end, collar=None, seat=DARK, fore=None, bands=None, radius=1.5):
        """What the hand holds: the end, the grip, the place of the reel and a short grip before it. bands: a list of tones that wind
        around it instead of one."""
        collar, fore = collar or end, fore or tone
        self.tube([0, 1.1], [radius * .98] * 2, end, 6, "a", over=0)
        if bands:
            n = len(bands)
            for i, paint in enumerate(bands):
                a, b = 1.1 + 7.2 * i / n, 1.1 + 7.2 * (i + 1) / n
                self.tube([a, b], [radius * (.9 + .18 * math.sin(j / n * math.pi)) for j in (i, i + 1)], paint, 6, over=.03)
        else:
            self.tube([1.1, 4.4, 8.3], [radius * .9, radius * 1.08, radius * .84], tone, 6)
        self.tube([8.2, 8.95], [radius * .98] * 2, collar, 6, "b", over=0)
        self.tube([8.8, 12.6], [1.04] * 2, seat, 6, over=0)
        self.tube([12.4, 14.15], [1.32] * 2, fore, 6, "b", over=0)

    def reel(self, side, spool, metal=STEEL, knob=None, r=2.6, hub=None, string=LINE):
        """A reel under the rod: a foot, two round sides, the spool with the line between them and a crank."""
        x, y = 11.5, -1.5 - r
        self.bar((9.4, -1.12, 0), (12.4, -1.12, 0), .9, .4, metal, ends="ab", only=lambda out: out[1] < .5)
        self.bar((11.1, -1.2, 0), (11.1, y + 1, 0), .8, 1., metal)
        k = r * .86
        for i in range(4):  # the spool; its back is the other side of the reel
            size = (k * math.tan(math.pi / 8), k, 1.15)
            face = {"up": string or spool[0], "down": string or spool[2], "north": side[1]}
            self.slat(add((x, y, -.15 - i * .015), size, -1), add((x, y, -.15 - i * .015), size), face, (0, 0, i * 45), ("up", "down", "north"))
        self.disc((x, y, 1.2), r, .3, side, ends=("south",))
        self.disc((x, y, 1.6), r * .5, .1, hub or metal, ends=("south",), rims=False)
        self.disc((x, y, -1.36), r * .5, .1, spool, 4, ends=("north",), rims=False)
        with self.group(turn=(0, 0, 35), about=(x, y, 0)):
            self.slat((x - .4, y - .32, 1.75), (x + 2.5, y + .32, 2.1), metal, sides=("up", "down", "south", "east", "west"))
            self.tube([(x + 2.05, y, 2.05), (x + 2.05, y, 3.6)], [.5, .58], knob or metal, 4, "b")

    # ---- the float at the end of the line; it hangs upright

    def float(self, top, bottom, kind="ball", rod=STEEL, long=None, line=LINE):
        """y = 0 is where it is tied to the line."""
        self.long = long or self.long
        self.slats, kept = [], self.slats
        if kind == "ball":
            self.tube([(0, -.6, 0), (0, -1.2, 0), (0, -1.95, 0)], [.85, 1.32, 1.45], top, 6, "a", over=.02)
            self.tube([(0, -1.95, 0), (0, -2.7, 0), (0, -3.3, 0)], [1.45, 1.32, .85], bottom, 6, "b", over=.02)
        elif kind == "slim":
            self.tube([(0, -.6, 0), (0, -1.7, 0)], [.8, 1.12], top, 6, "a")
            self.tube([(0, -1.7, 0), (0, -2.6, 0), (0, -4.1, 0)], [1.12, 1., .45], bottom, 6)
        elif kind == "drop":
            self.tube([(0, -.1, 0), (0, -1.1, 0), (0, -2.1, 0)], [.3, .72, 1.24], top, 6, "a")
            self.tube([(0, -2.1, 0), (0, -2.8, 0), (0, -3.4, 0)], [1.24, 1.14, .66], bottom, 6, "b")
        elif kind == "gem":
            self.crystal((0, -1.9, 0), (0, .1, 0), 1.25, top)
            self.crystal((0, -1.8, 0), (0, -4.1, 0), 1.27, bottom)
        if kind in ("ball", "slim"):
            self.slat((-.28, -.75, -.28), (.28, .35, .28), rod, (0, 45, 0), ("up", "north", "south", "east", "west"))
            if kind == "slim":
                self.slat((-.22, -4.8, -.22), (.22, -4., .22), rod, (0, 45, 0), ("north", "south", "east", "west", "down"))
        self.bobs, self.slats = self.slats, kept
        self.line_colour = line


def unseen(slats, dots=7, least=5):
    """Leaves out every side that nobody can see: hidden in another part, or only a sliver of it looks out. The rod is looked at from
    all around, ``dots`` pixels for a cube; a side needs ``least`` of them in one of these pictures."""
    import numpy as np

    faces = []
    for i, slat in enumerate(slats):
        rows, half = np.array(smooth.matrix(slat.turn)), (np.array(slat.high) - np.array(slat.low)) / 2
        middle = np.array(slat.about) + rows @ ((np.array(slat.low) + np.array(slat.high)) / 2 - np.array(slat.about))
        for side in slat.sides:
            step = np.array(AXES[side])
            p, q = (k for k in range(3) if not step[k])
            faces.append((i, side, middle + rows @ (step * half), rows @ step, rows[:, p], half[p], rows[:, q], half[q]))
    best = np.zeros(len(faces))
    ways = [(math.cos(a) * math.sin(b), math.cos(b), math.sin(a) * math.sin(b)) for b, n in ((.12, 1), (.7, 6), (1.2, 9), (1.75, 9), (2.4, 5), (3., 1))
            for a in (b + 2 * math.pi * k / n for k in range(n))]
    for way in ways:
        way = np.array(way)
        right = np.cross((0, 1, 0), way)
        right /= np.linalg.norm(right)
        up = np.cross(way, right)
        corners = np.array([[c @ right, c @ up] for _, _, c, _, u, a, v, b in faces for c in (c + u * a + v * b, c - u * a + v * b, c + u * a - v * b, c - u * a - v * b)])
        low = corners.min(0) - .2
        wide, high = (np.ceil((corners.max(0) - low + .2) * dots)).astype(int)
        depth, who = np.full((high, wide), -1e9), np.full((high, wide), -1)
        corners = ((corners - low) * dots).reshape(-1, 4, 2)
        for n, (_, _, c, out, u, a, v, b) in enumerate(faces):
            lean = out @ way
            if lean < .02:
                continue
            (x0, y0), (x1, y1) = np.floor(corners[n].min(0)).astype(int), np.ceil(corners[n].max(0)).astype(int)
            gx, gy = np.meshgrid((np.arange(x0, x1) + .5) / dots + low[0], (np.arange(y0, y1) + .5) / dots + low[1])
            along = (c @ out - gx * (right @ out) - gy * (up @ out)) / lean
            place = gx[..., None] * right + gy[..., None] * up + along[..., None] * way - c
            hit = (abs(place @ u) <= a) & (abs(place @ v) <= b) & (along > depth[y0:y1, x0:x1])
            depth[y0:y1, x0:x1][hit] = along[hit]
            who[y0:y1, x0:x1][hit] = n
        best = np.maximum(best, np.bincount(who[who >= 0], minlength=len(faces)))
    for i, slat in enumerate(slats):
        slat.sides = tuple(f[1] for f, seen in zip(faces, best) if f[0] == i and seen >= least)
    return [slat for slat in slats if slat.sides]


def fewer(counts, most):
    """Which colour stands for which, so that no more than ``most`` are left: the two that look most alike become the more common one.
    White stays white. counts: {"#rrggbb": how often}."""
    values = {c: tuple(int(c[i:i + 2], 16) for i in (1, 3, 5)) for c in counts}
    counts, stands = dict(counts), {c: c for c in counts}

    def far(a, b):
        (r, g, b1), (r2, g2, b2) = values[a], values[b]
        return 2 * (r - r2) ** 2 + 4 * (g - g2) ** 2 + 3 * (b1 - b2) ** 2
    while len(counts) > most:
        names = sorted(counts)
        _, a, b = min((far(a, b), a, b) for i, a in enumerate(names) for b in names[i + 1:])
        kept, gone = (a, b) if a == "#ffffff" or b != "#ffffff" and counts[a] >= counts[b] else (b, a)
        counts[kept] += counts.pop(gone)
        stands = {c: kept if s == gone else s for c, s in stands.items()}
    return stands
