"""Wielkie Łowisko: the big fish and their shadows (Java: lowisko/Giants.java).

Every big fish is built in one piece out of planks (lowisko_smooth.py), nose to the north (-z): its skin is made of rings
one behind the other, each with a dozen flat sides, and fins, teeth and horns are strips. Of a plank only the sides are drawn
that can be seen, mostly one. Every plank belongs to one of the parts that the game bends against each other: a chain from the
head to the tail, and wings. Where the parts are and how they swing goes into lowisko/src/main/resources/wielkie.json, which
GiantRig.java reads, so there is no second table that could differ.

All of them share one picture of 16 by 16 colours. Their shadow in the water is the same model with a second picture. That has
the colours of the glow at night; by day they are made dark, and only what glows still glows. The plugin does both and presses
it flat (Java: GiantBody.java, Shade.java).

Run it alone (python3 resourcepack/lowisko_giants.py) to make only these files again.
"""
import itertools
import math
import os
import sys

import lowisko_smooth as smooth

FOLDER = "lowisko"
RIG = os.path.join("..", "lowisko", "src", "main", "resources", "wielkie.json")
EYE, SHINE = "#0b0d16", "#ffffff"
# Colours that still shine in the shadow. What ends with "*15" also gives light, see lowisko.py.
LAVA, EMBER, GLOW, STAR = "#ff9a2e", "#ff5a1c", "#7dffe4", "#ffe27a"
SHINING = {LAVA, EMBER, GLOW, STAR}
DAY = 0x454962  # what the colours of a shadow are multiplied by as long as it is not night
LIT = "*13"

ALL = ("out", "in", "start", "end", "left", "right")
FIN = ("out", "in", "end", "left", "right")  # its start is in the body
STICK = ("out", "in", "left", "right")
PLATE = ("out", "start", "end", "left", "right")  # lies on the skin


def curve(points, t):
    """A line through (place, value) pairs that is round and never swings past them."""
    if t <= points[0][0]:
        return points[0][1]
    if t >= points[-1][0]:
        return points[-1][1]
    steep = [(d - b) / (c - a) for (a, b), (c, d) in zip(points, points[1:])]
    slopes = [steep[0]] + [0 if p * q <= 0 else 2 * p * q / (p + q) for p, q in zip(steep, steep[1:])] + [steep[-1]]
    i = max(k for k in range(len(points) - 1) if points[k][0] <= t)
    (a, va), (b, vb) = points[i:i + 2]
    long, u = b - a, (t - a) / (b - a)
    return ((1 + 2 * u) * (1 - u) ** 2 * va + u * (1 - u) ** 2 * long * slopes[i]
            + u * u * (3 - 2 * u) * vb + u * u * (u - 1) * long * slopes[i + 1])


def between(a, b, t):
    return tuple(p + (q - p) * t for p, q in zip(a, b))


def deep(p):
    """A place in the middle of the fish may be written (z, y)."""
    return (0, p[1], p[0]) if len(p) == 2 else tuple(p)


def flip(p):
    return -p[0], p[1], p[2]


def plank(a, b, wide, thick, normal, colour, faces=ALL):
    """A box from the middle of its start a to the middle of its end b, whose outer side looks along the normal. The colour
    may be different for every side: {"out": …, "": the others}."""
    way = smooth.one(smooth.less(b, a))
    out = smooth.one(tuple(n - w * smooth.dot(normal, way) for n, w in zip(normal, way)))
    # Every direction gets the axis of the box that it is nearest to: that way no box is longer than a model may be.
    k = max(range(3), key=lambda i: abs(way[i]))
    t = max((i for i in range(3) if i != k), key=lambda i: abs(out[i]))
    r = 3 - k - t
    ways, outs = 1 if way[k] >= 0 else -1, 1 if out[t] >= 0 else -1
    axes = [None] * 3
    axes[k], axes[t] = tuple(v * ways for v in way), tuple(v * outs for v in out)
    axes[r] = smooth.cross(axes[(r + 1) % 3], axes[(r + 2) % 3])
    half = [0] * 3
    half[k], half[t], half[r] = smooth.long(smooth.less(b, a)) / 2, thick / 2, wide / 2
    ends = (("west", "east"), ("down", "up"), ("north", "south"))
    side = {"start": ends[k][ways < 0], "end": ends[k][ways > 0], "in": ends[t][outs < 0], "out": ends[t][outs > 0],
            "left": ends[r][0], "right": ends[r][1]}
    tones = {side[name]: tone for name, tone in colour.items() if name} | {"": colour.get("")} if isinstance(colour, dict) else colour
    middle = between(a, b, .5)
    return smooth.Slat(smooth.less(middle, half), tuple(p + q for p, q in zip(middle, half)), tones, smooth.degrees(*axes),
                       [side[name] for name in faces])


class Giant:
    """long: cubes from the nose to the tail."""

    def __init__(self, long):
        self.long, self.parts, self.rig, self.cuts, self.flesh, self.scales, self.lying = long, {}, [], (), [], set(), set()

    def part(self, name, parent=None, pivot=(0, 0, 0), axis="y", swing=0.0, phase=0.0):
        self.parts[name] = []
        self.rig.append({"name": name, "parent": parent, "pivot": pivot, "axis": axis, "swing": swing, "phase": phase})

    def chain(self, cuts, axis="y", swing=(.05, .16, .3), lag=.9):
        """Parts one behind the other, cut at these places; each one swings later and wider than the one before."""
        self.cuts = cuts
        for i in range(len(cuts) + 1):
            self.part(f"c{i}", f"c{i - 1}" if i else None, (0, 0, cuts[i - 1] if i else 0), axis, swing[i], -lag * i)

    def link(self, z):
        return f"c{sum(z >= cut for cut in self.cuts)}"

    def add(self, a, b, wide, thick, normal, colour, faces=ALL, part=None, both=False):
        a, b = deep(a), deep(b)
        where = part or self.link((a[2] + b[2]) / 2)
        self.parts[where].append(plank(a, b, wide, thick, normal, colour, faces))
        if both:
            self.parts[where].append(plank(flip(a), flip(b), wide, thick, flip(normal), colour, faces))

    def skin(self, top, bottom, wide, zs, sides, tone, power=2.3, lap=0.0, lip=None, part=None, scale=None):
        """The body: rings at the places zs, each a polygon with corners at these angles (-90 is the belly, 90 the back; what
        is left open below the first and above the last is one side across the middle). tone(z, angle) is the colour of a side.
        lap: so much the end of a ring stands out over the next one, like plates of an armour, with the colour lip(z, angle).
        scale(z, angle, row): the colour of a pointed scale on this side, or None."""
        self.rings, self.power, self.sides = (top, bottom, wide), power, sides
        before = {name: len(slats) for name, slats in self.parts.items()}
        # Where the fish bends, each part reaches a little into the one before, so that there is flesh in the gap and not air. This
        # flesh lies deeper in the part before and comes up to the skin of its own part, which leaves no slit between the two.
        rows = [(z0, z1, part or self.link((z0 + z1) / 2), lap, 0) for z0, z1 in zip(zs, zs[1:])]
        if part is None:
            rows += [(cut - 6, cut + .2, f"c{i + 1}", -.08, -1) for i, cut in enumerate(self.cuts) if zs[0] < cut < zs[-1]]
        self.flesh += [(where, z0, z1, self.rings, power, grow) for z0, z1, where, _, grow in rows]
        x, y, z = self.at(zs[0], 0)
        high = curve(top, (z + self.long / 2) / self.long) - curve(bottom, (z + self.long / 2) / self.long)
        self.add((0, y, z - .05), (0, y, z + .8), x * 1.9, high * .94, (0, 1, 0), tone(z, 0), ("start",), part or self.link(z))  # the tip of the nose
        x, y, z = self.at(zs[-1], 0)
        if x < 4 and not self.inside((0, y, z + 1)):  # and the end of the tail
            high = curve(top, (z + self.long / 2) / self.long) - curve(bottom, (z + self.long / 2) / self.long)
            self.add((0, y, z - .8), (0, y, z + .05), x * 1.8, high * .9, (0, 1, 0), tone(z, 0), ("end",), part or self.link(z))
        for row, (z0, z1, where, over, grow) in enumerate(rows):
            near, far = [self.at(z0, a, grow) for a in sides], [self.at(z1, a, over) for a in sides]
            faces = ("out", "end") if over > 0 else ("out",)
            for i, a in enumerate((sides[0] - 90) / 2 if j < 0 else (sides[j] + (sides[j + 1] if j + 1 < len(sides) else 90)) / 2
                                  for j in range(-1, len(sides))):
                j = i - 1
                middle = j < 0 or j + 1 == len(sides)
                if middle and abs(sides[0 if j < 0 else -1]) == 90:
                    continue
                lone = -90 if j < 0 else 90 if middle else a
                corner = (flip(near[0]), near[0], flip(far[0]), far[0]) if j < 0 else (near[-1], flip(near[-1]), far[-1], flip(far[-1])) if middle \
                    else (near[j], near[j + 1], far[j], far[j + 1])
                colour = tone((z0 + z1) / 2, lone)
                if colour is None:
                    continue
                if over > 0:
                    colour = {"out": colour, "": lip((z0 + z1) / 2, lone)}
                start, end = between(corner[0], corner[1], .5), between(corner[2], corner[3], .5)
                across = tuple(q - p + s - r for p, q, r, s in zip(*corner))
                out = smooth.cross(across, smooth.less(end, start))
                broad = max(smooth.long(smooth.less(corner[1], corner[0])), smooth.long(smooth.less(corner[3], corner[2]))) + .2
                thick = over + .5 if over > 0 else .8
                sunk = tuple(-v * thick / 2 for v in smooth.one(out))
                start, end = (tuple(p + q for p, q in zip(v, sunk)) for v in (start, end))
                self.add(between(start, end, -.02), between(start, end, 1.02), broad, thick, out, colour, faces, where, not middle)
                pointed = scale and grow == 0 and scale((z0 + z1) / 2, lone, row)
                if pointed:
                    self.point(between(start, end, .56), smooth.less(end, start), out, min(broad, z1 - z0) * .56, thick / 2 + .22, pointed, where, not middle)
        self.scales |= {id(slat) for name, slats in self.parts.items() for slat in slats[before[name]:]}

    def point(self, middle, way, out, size, high, colour, part, both=False, faces=("out", "end", "right", "left")):
        """A square that stands on its corner: a pointed scale, half a tooth, a spot. size: from its middle to a corner."""
        way, out = smooth.one(way), smooth.one(out)
        side = smooth.cross(out, way)
        slope = tuple((p + q) / math.sqrt(2) * size / math.sqrt(2) for p, q in zip(way, side))
        middle = tuple(m + o * high / 2 for m, o in zip(middle, out))
        self.add(smooth.less(middle, slope), tuple(p + q for p, q in zip(middle, slope)), size * math.sqrt(2), high, out, colour, faces, part, both)

    def at(self, z, angle, grow=0.0):
        """A place on the skin."""
        t = (z + self.long / 2) / self.long
        up, low, w = (curve(points, t) for points in self.rings)
        a, h, w = math.radians(angle), max((up - low) / 2 + grow, .3), max(w + grow, .3)
        c, s = math.cos(a), math.sin(a)
        return w * abs(c) ** (2 / self.power), (up + low) / 2 + h * math.copysign(abs(s) ** (2 / self.power), s), z

    def inside(self, p, part=None):
        """Whether a place is in the body, or in the piece of it that belongs to one part."""
        for where, z0, z1, rings, power, grow in self.flesh:
            if z0 <= p[2] <= z1 and part in (None, where):
                up, low, w = (curve(points, (p[2] + self.long / 2) / self.long) for points in rings)
                if (abs(p[0]) / max(w + grow, .3)) ** power + (abs(p[1] - (up + low) / 2) / max((up - low) / 2 + grow, .3)) ** power < .9:
                    return True
        return False

    def on(self, z, angle, lift=0.0):
        """A place on the flat sides of the skin and the direction out of it there."""
        ends = [-180 - self.sides[0], *self.sides, 180 - self.sides[-1]]
        i = max(k for k in range(len(ends) - 1) if ends[k] <= angle or k == 0)
        a, b = ends[i], ends[i + 1]
        def corner(z, a):
            return flip(self.at(z, -180 - a)) if a < -90 else flip(self.at(z, 180 - a)) if a > 90 else self.at(z, a)
        spot = lambda z: between(corner(z, a), corner(z, b), (angle - a) / (b - a))
        out = smooth.one(smooth.cross(smooth.less(corner(z, b), corner(z, a)), smooth.less(spot(z + 1), spot(z - 1))))
        return tuple(p + q * lift for p, q in zip(spot(z), out)), out

    def angle(self, z, y):
        """The angle at which the skin is so high there."""
        return min(range(-89, 90), key=lambda a: abs(self.at(z, a)[1] - y))

    def line(self, places, wide, colour, high=.3, part=None, both=True, faces=("out", "left", "right")):
        """A stripe on the skin through places (z, angle): a mouth, a scar, a crack."""
        spots = [self.on(z, a) for z, a in places]
        for i, ((a, out), (b, more)) in enumerate(zip(spots, spots[1:])):
            step = smooth.one(smooth.less(b, a))
            self.add(tuple(p - q * wide * .2 for p, q in zip(a, step)), tuple(p + q * wide * .2 for p, q in zip(b, step)), wide, (high + i % 2 * .06) * 2,
                     tuple(p + q for p, q in zip(out, more)), colour, faces, part, both)

    def spots(self, places, colour, both=True, high=.14):
        """Spots on the skin: (z, angle, size)."""
        for z, a, size in places:
            middle, out = self.on(z, a)
            self.point(middle, (0, .2, 1), out, size, high, colour, self.link(z), both, ("out",))

    def eye(self, z, y, size, ring, colour=EYE, pupil=None, slit=False, part=None):
        """A square eye on both sides: a ring, the eye, a pupil and what shines in it."""
        middle, out = self.on(z, self.angle(z, y))
        up = smooth.one(smooth.less((0, 1, 0), tuple(v * out[1] for v in out)))
        front = smooth.cross(up, out)
        front = front if front[2] < 0 else tuple(-v for v in front)
        def square(right, high, wide, tall, lift, colour):
            c = tuple(m + f * right + u * high + o * (lift - .7) / 2 for m, f, u, o in zip(middle, front, up, out))
            half = tuple(u * tall for u in up)
            self.add(smooth.less(c, half), tuple(p + q for p, q in zip(c, half)), wide * 2, lift + .7, out, colour, PLATE, part, True)
            self.lying |= {id(s) for s in self.parts[part or self.link(c[2])][-2:]}
        square(0, 0, size * 1.32, size * 1.32, 1.1, ring)
        square(0, 0, size, size, 1.5, colour)
        if pupil:
            square(size * .1, 0, size * (.26 if slit else .55), size * (.94 if slit else .55), 1.8, pupil)
        square(size * .5, size * .5, size * .3, size * .3, 2.1, SHINE)

    def gums(self, back, front, many, size, colour, before, long=0.0):
        """The upper teeth, along the edge of the skin above a mouth: on both sides, and some in the middle in front."""
        a, b = (tuple(p + q for p, q in zip(self.at(z, self.sides[0]), (-.3, .3, 0))) for z in (back, front))
        self.teeth(a, b, many, size, (1, 0, 0), colour, True, long=long)
        self.teeth((-b[0], b[1], front - .2), (b[0], b[1], front - .2), before, size * .9, (0, 0, -1), colour, True, both=False, long=long)

    def fin(self, roots, tips, colour, thick=1.6, part=None, both=False, ray=None, rays=1.0, bow=None, pieces=1, grow=1.12):
        """A fin of strips from the line between the two roots to the tips. ray: the colour of a thin bone on each strip, rays
        its width; bow: moves every place, for a wing that is bent, which is then made of so many pieces."""
        roots, tips = [deep(p) for p in roots], [deep(p) for p in tips]
        n, bow = len(tips), bow or (lambda p: p)
        starts = [between(*roots, i / max(1, n - 1)) for i in range(n)]
        normal = smooth.cross(smooth.less(tips[0], starts[0]), smooth.less(roots[1], roots[0]))
        part = part or self.link((roots[0][2] + roots[1][2]) / 2)
        thinner = min(.12, (thick - .7) / n)  # no two strips are equally thick, or they would flicker where they cross
        for i, (a, b) in enumerate(zip(starts, tips)):
            way = smooth.one(smooth.less(b, a))
            side = smooth.one(smooth.cross(way, normal))
            gaps = [abs(smooth.dot(smooth.less(q[j], q[i]), side)) for q in (starts, tips) for j in (i - 1, i + 1) if 0 <= j < n]
            tone = colour(i) if callable(colour) else colour
            for k in range(pieces):
                p, q = bow(between(a, b, k / pieces)), bow(between(a, b, (k + 1) / pieces))
                wide = max(max(gaps) * grow, 1.2)
                faces = FIN if k == pieces - 1 else STICK
                self.add(between(p, q, -.07 if k else 0), q, wide, thick - i * thinner - k * .05, normal, tone, faces, part, both)
                if ray:
                    self.add(between(p, q, -.05 if k else 0), between(p, q, 1.06 if k == pieces - 1 else 1), rays, thick + .5 + i % 2 * .1, normal, ray, faces, part, both)

    def horn(self, places, wides, colour, part=None, both=True, tip=None):
        """A bent stick that gets thinner: a horn, a whisker, an arm."""
        for i, (a, b) in enumerate(zip(places, places[1:])):
            last = i == len(places) - 2
            step = smooth.less(b, a)
            across = smooth.cross(step, (0, 1, .01)) if abs(smooth.one(step)[1]) < .95 else (1, 0, 0)
            self.add(between(a, b, -.06), b, wides[i], wides[i], smooth.cross(across, step), tip if tip and last else colour(i) if callable(colour) else colour,
                     FIN if last or wides[i + 1] < wides[i] * .7 else STICK, part, both)

    def teeth(self, a, b, many, size, out, colour="#fff8e0", down=False, part="c0", both=True, long=0.0):
        """A row of pointed teeth from a to b; long: how much of them stands out besides the point."""
        up = -1 if down else 1
        for i in range(many):
            m = between(a, b, (i + .5) / many)
            if long:
                self.add(m, (m[0], m[1] + long * up, m[2]), size * 1.1, 1, out, colour, STICK, part, both)
            self.point((m[0], m[1] + long * up, m[2]), (0, up, 0), out, size, 1.04, colour, part, both, FIN)


def rows(start, end, step, cuts=(), head=0.0):
    """Places from start to end about a step apart, with all joints among them. For so many cubes at the head, where the
    skin gets wide quickly, the steps are half as long."""
    if head:
        return rows(start, start + head, step / 2)[:-1] + rows(start + head, end, step, cuts)
    marks = [start, *(c for c in cuts if start < c < end), end]
    found = [start]
    for a, b in zip(marks, marks[1:]):
        n = max(1, round((b - a) / step))
        found += [a + (b - a) * (i + 1) / n for i in range(n)]
    return found


def bands(*tones):
    """The colour by the angle: (up to this angle, colour) from the belly to the back."""
    return lambda z, angle: next((colour for end, colour in tones if angle <= end), tones[-1][1])


ROUND = (-62, -34, -8, 18, 44, 70)


def sum_olbrzym():
    g = Giant(72)
    g.chain((-10, 14), swing=(.05, .2, .34))
    skin, light, dark = "#5d6640", "#7d8258", "#3a4028"
    tone = bands((-50, "#efe3bd"), (-22, "#cfc597"), (4, light), (30, skin), (56, "#4a5133"), (90, dark))
    g.skin([(0, 1.5), (.05, 4), (.14, 7), (.27, 8.4), (.45, 7.5), (.75, 5), (1, 3)], [(0, -4), (.06, -6.4), (.16, -7.8), (.3, -8), (.5, -6), (.75, -4), (1, -3)],
           [(0, 9.5), (.05, 11.4), (.16, 12), (.28, 11), (.45, 8), (.7, 4), (1, 1.4)], rows(-36, 36, 7.5, g.cuts, 8), ROUND, tone, 2.7)
    # A mouth as wide as the whole fish.
    g.add((0, -1.4, -36.4), (0, -1.4, -30), 19, 4.2, (0, 1, 0), "#2a2320", ("start", "left", "right"), "c0")
    g.add((0, .5, -37.6), (0, 1.2, -33), 20.4, 1.7, (0, 1, 0), "#c98a78", part="c0")
    g.add((0, -3.4, -37.4), (0, -3.8, -32), 19, 1.7, (0, 1, 0), "#e0a693", part="c0")
    for x, y, z, far, out, down in ((9.5, .5, -34.5, 24, 7, 9), (6, -6.4, -34, 11, 2, 5), (2.4, -7, -33, 9, 1, 5)):  # whiskers
        g.horn([(x + out * math.sin(u * 2), y - down * u * u, z + far * u) for u in (0, .3, .62, 1)], (1.8, 1.4, 1), "#2f3524", "c0")
    g.fin([(-10, 6), (-1, 6)], [(-5, 16), (-1.6, 15), (.6, 12)], lambda i: (dark, "#4a5133", skin)[i])
    g.fin([(2, -3), (25, -2)], [(8, -10), (13, -10.4), (18, -10), (24, -9), (29, -7.6)], lambda i: skin if i % 2 else "#4a5133")
    g.fin([(26, 2.6), (32, -2.6)], [(34, 9), (37, 5.4), (38, 1), (37.4, -3.6), (34, -8)], lambda i: skin if i % 2 else "#4a5133")
    g.fin([(9, -5, -20), (9, -5, -13)], [(17, -8, -12), (16, -8, -8.6), (12.5, -7, -8)], lambda i: ("#4a5133", skin, light)[i], both=True)
    g.spots([(-20, 32, 2.6), (-13, 6, 2.2), (-15, 56, 2.4), (-4, 31, 2.2), (4, 6, 1.8), (7, 57, 1.8), (13, 30, 1.8), (20, 6, 1.3), (26, 31, 1.5)], dark)
    g.eye(-27, 4.4, 1.7, "#e0b040")
    return g


def tunczyk():
    g = Giant(68)
    g.chain((-8, 16), swing=(.03, .14, .42))
    tone = bands((-60, "#ffffff"), (-34, "#eef5fb"), (-10, "#c9dae9"), (12, "#5f9fe6"), (36, "#2a5cb8"), (60, "#1f4a9c"), (90, "#122a5c"))
    g.skin([(0, 1), (.12, 6), (.36, 11), (.6, 8), (.85, 2.4), (1, 1.6)], [(0, -2), (.12, -6), (.36, -10), (.6, -7), (.85, -2.4), (1, -1.6)],
           [(0, 1.5), (.12, 5), (.36, 8), (.6, 6), (.85, 2), (1, 1.2)], rows(-34, 34, 6, g.cuts, 15), (-66, -44, -20, 2, 24, 48, 70), tone)
    yellow, gold, blue = "#ffd23c", "#e8a81e", "#1f4a9c"
    g.fin([(-13, 9.5), (1, 9.5)], [(-3, 19), (-1.5, 16.6), (1, 13.4), (3, 11.4)], lambda i: ("#16336e", blue, "#2a5cb8", "#2a5cb8")[i])
    for s in (1, -1):
        g.fin([(1, 7 * s), (8.5, 6 * s)], [(10.6, 20.5 * s), (10.4, 15.6 * s), (10.4, 10.8 * s)], lambda i: (gold, yellow, yellow)[i], 2)
        for i, z in enumerate((14, 18, 22, 26)):  # the little ones of a tuna
            y = 6 - i * 1.1
            g.point((0, y * s * .72, z), (0, s, .8), (1, 0, 0), 3.4 - i * .35, 1.1, yellow, g.link(z), faces=FIN)
        g.fin([(28.5, .6 * s), (33, .2 * s)], [(38.4, 20.8 * s), (37, 14.4 * s), (35.6, 8 * s), (35, 3.4 * s)],
              lambda i: ("#122a5c", "#16336e", blue, "#2a5cb8")[i])
    g.fin([(5.6, -1, -16), (6.4, -1.4, -9)], [(14.6, -3, -2.4), (12, -2.6, -3.6), (9, -2, -5.4)], lambda i: ("#16336e", blue, "#2a5cb8")[i], 1, both=True)
    g.add((1.6, 0, 24), (1.6, 0, 33), 1.4, 1.6, (1, 0, 0), "#8fc0f2", ("out", "start", "end", "left", "right"), both=True)
    g.line([(-33, -12), (-29.6, -22)], .9, "#26406e", part="c0")
    g.line([(-19.5, 30), (-18, 4), (-18.6, -26), (-21, -44)], .7, "#6f96bd", part="c0")
    g.eye(-26.6, 1.6, 1.9, "#f6fbff", part="c0")
    return g


def manta():
    g = Giant(84)
    g.part("c0")
    g.part("lewe", "c0", (-9, 0, -8), "z", -.34, 0)
    g.part("prawe", "c0", (9, 0, -8), "z", .34, 0)
    g.part("ogon", "c0", (0, 0, 14), "y", .3, -1)
    top, mid, edge, royal, white = "#1c1f4a", "#262a66", "#343a8c", "#8f6bff", "#f2f5ff"
    tone = bands((-34, white), (-4, "#c9d2f2"), (24, edge), (60, mid), (90, top))
    at = lambda z: (z + 42) / 84
    g.skin([(at(-34), 2), (at(-24), 4.6), (at(-6), 5), (at(6), 3.6), (at(16), 1.4)], [(at(-34), -2), (at(-24), -4.2), (at(-6), -4.4), (at(6), -3), (at(16), -1)],
           [(at(-34), 7), (at(-26), 10), (at(-8), 11), (at(6), 8), (at(16), 2)], rows(-34, 16, 7), (-50, -18, 10, 38), tone, 2.2, part="c0")
    g.add((0, 0, -34.8), (0, 0, -33), 13, 3, (0, 1, 0), "#0f1130", ("start", "left", "right", "out", "in"), "c0")
    # Two horns that lead the food into its mouth.
    g.horn([(6.6, .4, -33), (7.4, 0, -38), (6.4, -1, -42), (4.4, -2, -45)], (3, 2.7, 2.3), lambda i: (edge, edge, royal)[i], "c0")
    for z, a, size in ((-24, 52, 2.4), (-20.4, 52, 1.8), (-17.4, 52, 1.2)):  # white shoulders
        middle, out = g.on(z, a)
        g.point(middle, (0, 0, 1), out, size * 1.4, .16, white, "c0", True, ("out",))
    bow = lambda p: (p[0], (abs(p[0]) - 8) ** 2 / 190, p[2])
    tips = [(46, 0, -4.6), (45.6, 0, -.6), (38, 0, 2), (29, 0, 4.2), (20, 0, 7.6), (11, 0, 12)]
    for part, s in (("lewe", -1), ("prawe", 1)):
        side = lambda p: (p[0] * s, *p[1:])
        for i, tip in enumerate(tips):
            a = (7, 0, -25 + i * 7)
            n = 3 if tip[0] > 30 else 2 if tip[0] > 15 else 1
            for k in range(n):
                p, q = bow(between(a, tip, k / n)), bow(between(a, tip, (k + 1) / n))
                g.add(side(p), side(q), 8.6, 2.2 - k * .4 - i % 3 * .12, (0, 1, 0), {"out": (top, mid)[i % 2], "in": "#dfe5ff", "": royal},
                      ("out", "in", "end", "left", "right") if k == n - 1 else STICK, part)
            if i:  # a border of light violet
                end = bow(tip)
                g.add(side(bow(between(a, tip, .9))), side(end), 8.7, 1.9 - i % 3 * .1, (0, 1, 0), royal, FIN, part)
        front = [(7, 0, -28.6), (20, 0, -23), (33, 0, -14), (46.4, 0, -5)]
        for p, q in zip(front, front[1:]):
            g.add(side(bow(p)), side(bow(q)), 2.6, 2.5, (0, 1, 0), royal, ("out", "in", "left", "right", "end"), part)
        for x, z, size in ((15, -17, 1.2), (24, -11, 1), (21, -2, .8), (13, -6, .9), (30, -6, .8), (33, -9.6, .6), (17, 3, .7), (12, 5, .9), (27, -1, .6)):  # stars on its wings
            y = (x - 8) ** 2 / 190 + 1.35 - (x > 20) * .3
            g.point(side((x, y, z)), (0, 0, 1), (0, 1, 0), size, .3, STAR + LIT, part, faces=("out",))
    for i, z in enumerate(range(14, 42, 7)):
        g.add((0, .5, z), (0, .5, z + 6), 2 - i * .2, 2 - i * .2, (0, 1, 0), top if i % 2 else mid, STICK, "ogon")
        g.add((0, .5, z + 6), (0, .5, z + 7), 2.3 - i * .2, 2.3 - i * .2, (0, 1, 0), royal, ALL, "ogon")
    g.fin([(12, 1), (19, 1)], [(18, 7.6), (21, 6), (22, 3)], lambda i: (royal, "#a98bff", "#a98bff")[i], 1.2, "ogon")
    g.eye(-25.6, 1.4, 1.5, royal, part="c0")
    return g


def shark(long, tone, fin, cuts=(-14, 14), fat=1.0, chin=0.0, step=6.0, high=29, mouth=None):
    """What all sharks have in common. fin: four colours from its front edge to the back; chin: how much of the head below is
    left out for a mouth of its own; high: the top of the fin on its back;
    mouth: the place where it ends and the colour of its roof."""
    g = Giant(long)
    g.chain(cuts, swing=(.05, .17, .36))
    k = long / 84
    f = fat * k
    inner = lambda z, a: mouth[1] if mouth and a < -46 and z < mouth[0] else tone(z, a)
    g.skin([(0, 2 * f), (.06, 5.4 * f), (.14, 8.4 * f), (.36, 13 * f), (.62, 8 * f), (.86, 3 * f), (1, 2 * f)],
           [(0, (-1.4 + chin) * f), (.06, (-4.2 + chin * 1.6) * f), (.14, (-7 + chin * 1.6) * f), (.24, (-9 + chin * .5) * f), (.36, -10 * f), (.62, -7 * f), (.86, -2.6 * f), (1, -1.6 * f)],
           [(0, 3 * f), (.06, 6 * f), (.14, 8.2 * f), (.36, 11 * f), (.62, 7 * f), (.86, 2.6 * f), (1, 1.4 * f)], rows(-long / 2, long / 2, step * k, cuts, long * .22), ROUND, inner)
    s = lambda *points: [tuple(v * k for v in p) for p in points]
    g.fin(s((-13, 11), (3, 10)), s((-1, high), (1.4, high - 3), (2.4, 21), (3.4, 16), (5.6, 12)), fin, 2.2 * k)
    g.fin(s((21, 5), (27, 4)), s((27.6, 11.4), (28.6, 8), (29.4, 5.4)), fin, 1.6 * k)
    g.fin(s((21, -4), (27, -3)), s((28.4, -10.4), (29, -7.4), (29.4, -5)), fin, 1.6 * k)
    g.fin(s((34, 1), (42, 1)), s((49, 26.4), (48, 20), (46.6, 13.6), (46, 7.6), (46.4, 3)), fin, 2 * k)
    g.fin(s((36, 0), (42, 0)), s((46, -11.8), (46, -8), (45.8, -4)), fin, 1.8 * k)
    g.fin(s((8, -4, -19), (9, -4, -5)), s((29, -11, -3.4), (27.4, -10.4, .4), (21.4, -8.6, 1), (15.4, -6.6, .4)), fin, 1.7 * k, "c1", True)
    g.fin(s((4, -5, 14), (3.6, -5, 21)), s((11, -7.4, 23), (9, -7, 25), (6, -6, 25)), fin, 1.3 * k, "c2", True)
    return g


def gills(g, z, step, many, colour, low=-30, high=26, wide=.9):
    for i in range(many):
        g.line([(z + i * step, low + i * 3), (z + i * step + .9, (low + high) / 2), (z + i * step, high - i * 3)], wide, colour, .24)


def rekin_mlot():
    deep, back, side, light = "#2c5162", "#3d6f86", "#5f95a8", "#86b6c4"
    fins = lambda i: (deep, "#345f74", back, "#4c8299", side)[i]
    g = shark(78, bands((-46, "#f6faf8"), (-20, "#d9e6e6"), (6, light), (32, side), (58, back), (90, "#345f74")), fins)
    # The hammer: three planks on each side, bent back.
    for a, b, wide in (((0, 1.6, -38), (9, 1.6, -39.4), 11), ((8, 1.6, -39.4), (16, 1.6, -38.4), 9.4), ((15.6, 1.6, -38.6), (20.6, 1.6, -37), 8)):
        thick = 4.4 if a[0] < 10 else 3.6
        g.add(a, b, wide, thick, (0, 1, 0), {"out": back, "in": "#f6faf8", "": side}, FIN, "c0", True)
        g.add((a[0], 1.9, a[2] - wide / 2 + .4), (b[0], 1.9, b[2] - wide / 2 + .6), 1.6, 1.6, (0, 1, 0), light, FIN, "c0", True)
    for z, colour, size, out in ((-37.2, "#f0c14a", 3, .9), (-37.2, EYE, 2.1, 1.3)):
        g.add((20 + out, 1.6, z - size), (20 + out, 1.6, z + size), size * 1.7, 1.8, (1, 0, 0), colour, ALL, "c0", True)
    g.add((22.1, 2.4, -38.8), (22.1, 2.4, -37.6), 1.2, .8, (1, 0, 0), SHINE, ALL, "c0", True)
    g.add((0, -4.2, -33.6), (0, -5.4, -28), 9, 1.4, (0, 1, 0), "#26404c", part="c0")
    g.teeth((-4, -4.6, -34.2), (4, -4.6, -34.2), 5, 1, (0, 0, -1), down=True, both=False)
    gills(g, -21, 2.4, 4, deep)
    return g


def whale(long, top, bottom, wide, tone, cuts, step, swing=(.03, .1, .26), fluke=1.0, tail=None, sides=ROUND, power=2.4):
    g = Giant(long)
    g.chain(cuts, "x", swing)
    g.skin(top, bottom, wide, rows(-long / 2, long / 2, step, cuts, long * .14), sides, tone, power)
    e, f = long / 2, fluke
    g.fin([(0, .8, e - 9 * f), (0, .8, e - .6 * f)], [(20.6 * f, .8, e + 4.6 * f), (16.6 * f, .8, e + 4.4 * f), (11.4 * f, .8, e + 3.2 * f), (6 * f, .8, e + 1.6 * f)], tail, 2.2, both=True)
    return g


def narwal():
    dark, grey = "#5c7486", "#7f97a8"
    tone = bands((-46, "#ffffff"), (-20, "#eef4f6"), (6, "#c9d8e0"), (32, "#a4b8c5"), (58, grey), (90, dark))
    g = whale(72, [(0, 3), (.03, 6), (.08, 8.6), (.2, 10), (.45, 10), (.75, 5), (1, 1.6)], [(0, -3), (.04, -6), (.1, -8), (.35, -10), (.6, -7), (.8, -3), (1, -1)],
              [(0, 4.4), (.03, 6.6), (.09, 8.4), (.3, 10), (.55, 8), (.8, 3), (1, 1.4)], tone, (-12, 14), 6, fluke=.85, tail=lambda i: (dark, grey, dark, grey)[i])
    g.add((0, 0, -36.6), (0, 0, -35), 7.4, 5.2, (0, 1, 0), "#eef4f6", ("start", "out", "in", "left", "right"), "c0")
    # Its horn: every piece is turned a little further than the one before.
    for i in range(9):
        z, wide, a = -35 - i * 3.9, 3.8 - i * .33, i * math.radians(24)
        g.add((0, 2.4, z), (0, 2.4, z - 4.1), wide, wide, (math.sin(a), math.cos(a), 0), "#d9bc80" if i % 2 else "#fff4d6", FIN, "c0")
    g.fin([(8, -5, -20), (8, -5.4, -13)], [(16.4, -8.6, -11), (14.4, -8, -7.8), (11, -7, -8.4)], lambda i: (dark, grey, grey)[i], 2, both=True)
    g.add((-5, 9.6), (3, 10), 1.8, 2, (0, 1, 0), dark, ALL, "c1")
    g.add((2.6, 9.9), (11, 8.4), 1.8, 1.7, (0, 1, 0), dark, ALL, "c1")
    g.spots([(-26, 58, 2.1), (-20, 32, 2.5), (-14, 56, 1.8), (-15, 9, 1.7), (-7, 32, 2.4), (-2, 57, 2.2), (0, 8, 1.7), (6, 33, 2), (11, 8, 1.4), (12, 58, 1.7), (18, 32, 1.6), (23, 58, 1.2), (24, 8, 1)], dark)
    g.line([(-34.6, -26), (-31, -30), (-28.4, -16)], 1, "#4a6070", part="c0")
    g.spots([(-26.8, -14, 1.5)], "#ffb3bd")
    g.eye(-28.6, .8, 1.5, "#eef4f6")
    return g


def orka():
    black, dark, white = "#15181f", "#262c38", "#f7fafb"
    def tone(z, a):
        t = (z + 44) / 88
        if a < -48: return white if t < .84 else black
        if a < -20: return white if t < .4 or .52 < t < .72 else black
        if a < 6: return white if .6 < t < .74 else black
        if a > 58 and .4 < t < .56: return "#8b96a3"
        return black if a < 32 else dark if a < 58 else "#1d222c"
    g = whale(88, [(0, 2), (.03, 5.4), (.09, 8.6), (.24, 13), (.45, 13), (.72, 7), (1, 1.8)], [(0, -3), (.04, -6), (.1, -8.6), (.3, -12), (.55, -10), (.8, -4), (1, -1)],
              [(0, 4), (.03, 6.6), (.09, 9.4), (.3, 13), (.55, 11), (.8, 4), (1, 1.6)], tone, (-14, 16), 5.6, fluke=1.15, tail=lambda i: (dark, black, dark, black)[i])
    g.add((0, -.6, -44.6), (0, -.6, -43), 7, 4.4, (0, 1, 0), dark, ("start", "out", "in", "left", "right"), "c0")
    g.fin([(-11, 12), (6, 12)], [(1.6, 34), (3, 29), (3.6, 23), (4.4, 17.6)], lambda i: (dark, black, "#1d222c", black)[i], 2.6)
    g.fin([(11, -6, -26), (11, -6, -14)], [(26, -12, -14.4), (25, -11.8, -10), (19.4, -9.6, -8.6), (14.6, -8, -9.4)], lambda i: (dark, black, "#1d222c", black)[i], 2.2, "c0", True)
    for a, b, wide, high in (((-32.8, 14.6), (-18.6, 27), 2.6, .2), ((-31.2, 16), (-20.4, 25.4), 4.2, .28), ((-29.2, 17.8), (-22.6, 23.4), 5.4, .36)):  # the white patch behind its eye
        g.line([a, b], wide, white, high, faces=("out",), part="c0")
    g.line([(-42.6, -26), (-37, -24), (-31.4, -17)], 1.2, "#c8606e", part="c0")
    g.line([(-20, -20), (-14.4, -34)], 1, "#c9d2da", part="c0")
    g.eye(-35, 1.4, 1.4, "#8b96a3")
    return g


STONE = bands((-46, "#8a2f1a"), (-20, "#55211c"), (6, "#3a2c30"), (32, "#2f2428"), (58, "#3a2c30"), (90, "#4a3a3e"))


def cracks(g, places, both=True):
    """Glowing cracks that run down the sides; wide ones have a white-hot middle."""
    for z, lean in places:
        path = [(z, 78), (z + lean, 50), (z - lean * .4, 24), (z + lean * .9, -4), (z + lean * .2, -30)]
        g.line(path, 1.7, EMBER + LIT, .16, both=both, faces=("out",))
        g.line(path[1:4], .8, STAR + LIT, .3, both=both, faces=("out",))


def murena():
    g = Giant(120)
    g.chain((-38, -14, 10, 34), swing=(.1, .24, .3, .34, .38), lag=1.05)
    g.skin([(0, 2.4), (.03, 6), (.08, 9), (.14, 9.4), (.22, 8), (.6, 7), (1, 2)], [(0, -1), (.06, -2), (.1, -4), (.16, -8), (.24, -7.4), (.6, -6), (1, -2)],
           [(0, 2.6), (.03, 4.6), (.1, 6.4), (.5, 5.4), (.8, 3.4), (1, 1)], rows(-60, 60, 6.4, g.cuts, 12), ROUND, lambda z, a: "#7a1f14" if a < -46 and z < -46 else STONE(z, a))
    # Its mouth is always open: a moray has to breathe.
    for a, b, wide in (((0, -6.4, -46), (0, -6.6, -55), 9.6), ((0, -6.6, -54.6), (0, -5.8, -59), 6.6)):
        g.add(a, b, wide, 3.4, (0, 1, 0), {"out": LAVA + LIT, "in": "#8a2f1a", "": "#3a2c30"}, FIN, "c0")
    g.add((0, -4, -44), (0, -4, -52), 7, 5, (0, 1, 0), "#5a1410", ("end", "left", "right"), "c0")
    g.add((4.7, -2.6, -41.4), (4.6, -6.6, -48.4), 4.6, 1.3, (1, 0, 0), {"out": "#3a2c30", "": "#8a2f1a"}, FIN, "c0", True)  # what holds its jaw
    g.teeth((4, -5.2, -48), (3, -4.6, -58), 4, 1.5, (1, 0, 0), "#fff2d0", long=.6)
    g.gums(-48, -59.4, 5, 1.6, "#fff2d0", 2, .4)
    cracks(g, [(z, 3.4 if i % 2 else -3.4) for i, z in enumerate((-41, -30, -20, -8, 3, 16, 27, 40))])
    # The fin of a moray goes all along its back.
    for z in range(-46, 58, 8):
        t = (z + 46) / 104
        high = 14 - 9.6 * t * t if z > -40 else 11
        a, b, low = (z, 5.4 - 3 * t), (z + 8, 5.4 - 3 * t), high - 2.2
        middle = (z + 4 + 2, (low + a[1]) / 2)
        g.add((z + 1, (low + a[1]) / 2), (z + 9.4, (low + a[1]) / 2 - .4), low - a[1] + 1, 1.2, (1, 0, 0), "#a83a16", ("out", "in", "left", "right", "end"), g.link(z + 4))
        g.add((z + 1, a[1]), (z + 3, high), 1.6, 1.7, (1, 0, 0), LAVA + LIT, FIN, g.link(z + 4))
        g.add((z + 1, low + .6), (z + 9.4, low), 1.2, 1.5, (1, 0, 0), EMBER, FIN, g.link(z + 4))
        if z > 2:
            low = -5.6 + 3.6 * t
            g.add((z + 1, low - 1.4), (z + 9, low - .8), 3.6, 1.2, (1, 0, 0), "#a83a16", ("out", "in", "left", "right", "end"), g.link(z + 4))
    g.eye(-53, 4.8, 1.5, "#5a1410", LAVA + LIT, EYE, part="c0")
    return g


def rekin_zar():
    fins = lambda i: ("#55211c", "#2f2428", "#3a2c30", "#2f2428", "#3a2c30")[i]
    g = shark(84, STONE, fins, fat=1.05, chin=2.2, mouth=(-29, "#5a1410"))
    # A mouth full of lava.
    for a, b, wide in (((0, -8.6, -28), (0, -8.6, -36), 13), ((0, -8.6, -35.6), (0, -7.8, -41), 9.6)):
        g.add(a, b, wide, 3, (0, 1, 0), {"out": LAVA + LIT, "in": "#8a2f1a", "": "#3a2c30"}, FIN, "c0")
    g.add((0, -4.6, -30), (0, -4.6, -34), 11.4, 7, (0, 1, 0), EMBER + LIT, ("end",), "c0")
    g.add((6.5, -2.4, -24.6), (6.3, -8.7, -30.4), 5, 1.3, (1, 0, 0), {"out": "#3a2c30", "": "#8a2f1a"}, FIN, "c0", True)  # what holds its jaw
    g.teeth((6.2, -7.4, -31), (4.8, -6.8, -40.4), 4, 1.6, (1, 0, 0), "#fff2d0")
    g.teeth((-4, -6.6, -41), (4, -6.6, -41), 4, 1.5, (0, 0, -1), "#fff2d0", both=False)
    g.gums(-31, -41, 5, 1.8, "#fff2d0", 3)
    cracks(g, [(z, 3.6 if i % 2 else -3.6) for i, z in enumerate((-23, -10, 0, 10, 20, 29))])
    for z, y, high in ((-31, 9, 5), (-24, 12, 6), (10, 11, 5.6), (17, 8.4, 4.6)):  # little volcanoes on its back
        g.add((z, y - 2), (z + 1, y + high * .55), 5, 5, (1, 0, 0), "#4a3a3e", FIN, g.link(z))
        g.add((z + .8, y), (z + 1.4, y + high), 3, 3, (1, 0, 0), {"end": STAR + LIT, "": EMBER + LIT}, FIN, g.link(z))
    # Fins with glowing edges.
    for a, b in (((-8, 18), (-1, 29)), ((41, 14), (49, 27)), ((40, -6), (46, -12))):
        g.add(a, b, 1.5, 2.9, (1, 0, 0), EMBER + LIT, ALL, g.link(a[0]))
    g.add((16, -6.8, -13), (29.4, -11.4, -4.6), 1.5, 2.5, (0, 1, 0), EMBER + LIT, ALL, "c1", True)
    g.eye(-33, 3.6, 1.8, "#5a1410", STAR + LIT, EYE, True, "c0")
    return g


def kalamarnica():
    g = Giant(116)
    g.chain((2, 22, 48), swing=(.04, .1, .26, .4), lag=1.0)
    red, deep, bright, pale = "#b8323f", "#7f1f34", "#d9525a", "#f7b3a0"
    tone = bands((-46, pale), (-20, "#e88074"), (6, bright), (32, red), (58, "#9c2a3a"), (90, deep))
    g.skin([(0, .6), (.1, 6), (.25, 10), (.4, 10), (.46, 7.6), (.55, 8.4), (.62, 6)], [(0, -.6), (.1, -6), (.25, -10), (.4, -10), (.46, -7.6), (.55, -8), (.62, -6)],
           [(0, .6), (.1, 6), (.25, 10), (.4, 10), (.46, 7.6), (.55, 9), (.62, 7)], rows(-58, 14, 6.4, g.cuts, 20), ROUND, tone, 2.2)
    g.fin([(1, 1, -55), (8, 1, -28)], [(12, 1, -51), (20, 1, -45), (23.4, 1, -38), (20, 1, -31), (13, 1, -25)], lambda i: (deep, "#9c2a3a", red, "#9c2a3a", red)[i], 2, "c0", True)
    g.spots([(-44, 32, 1.8), (-37, 57, 2.2), (-31, 31, 2.8), (-26, 6, 2.2), (-22, 58, 2.6), (-17, 31, 2), (-12, 57, 1.8)], deep)
    joints = (12, 22, 31, 40, 48, 54, 58)
    def arm(x, y, wave, wide, end, colour, club=False):
        def place(z):
            u = (z - 12) / 46
            return x + 4.6 * math.sin(u * 2.6 + wave), y * (1 + u * .5) + 2 * math.sin(u * 5 + wave * 2), z
        for i, (a, b) in enumerate(zip(joints, joints[1:])):
            if a >= end:
                break
            thick = wide * (1 - .62 * (a - 12) / 46)
            p, q = place(a - .5), place(min(b, end))
            last = b >= end
            g.add(p, q, thick, thick, (0, 1, 0), {"in": pale, "": colour if i % 2 else (red if colour == deep else "#cc4450")}, FIN if last else STICK, both=True)
            if club and last:
                g.add(between(p, q, -.6), between(p, q, 1), 4.6, 2, (0, 1, 0), {"in": pale, "": bright}, ALL, "c3", True)
    for i, (x, y) in enumerate(((7, 4), (8.4, -1), (6, -5.6), (2.4, 6.4), (2.2, -7))):
        arm(x, y, i, 3.6, 58 if i % 2 == 0 else 54, deep if i % 2 else red)
    arm(10.4, 1, .4, 2.4, 58, bright, True)
    for wide, high in ((13, 6.6), (11, 9.4), (8, 11.4)):  # between its arms is a beak
        g.add((0, -high / 2 - .1, 13.4 - high * .02), (0, high / 2 - .1, 13.4 - high * .02), wide, 1, (0, 0, 1), deep, ("out",), "c1")
    g.point((0, 0, 13.6), (0, 1, 0), (0, 0, 1), 2.6, 1.6, "#2b1018", "c1", faces=FIN)
    g.eye(6.6, .6, 3.4, "#ffd25e", part="c1")
    return g


def megalodon():
    fins = lambda i: ("#262f35", "#2f3940", "#39444c", "#445059", "#39444c")[i]
    tone = bands((-46, "#f1f4ee"), (-20, "#c9d1d0"), (6, "#7d8b92"), (32, "#5f6e76"), (58, "#47545c"), (90, "#39444c"))
    g = shark(104, tone, fins, cuts=(-18, 19.5), fat=1.16, chin=2.6, high=26.4, mouth=(-33, "#6d1f26"))
    # The open mouth with two rows of teeth.
    white, gum = "#ffffff", "#b8434d"
    for a, b, wide in (((0, -14, -30), (0, -14.2, -43), 22), ((0, -14.2, -42.4), (0, -13.2, -48), 16.4)):
        g.add(a, b, wide, 4.4, (0, 1, 0), {"out": gum, "in": "#f1f4ee", "": "#c9d1d0"}, FIN, "c0")
    g.add((11.4, -14, -29.4), (8.4, -13.2, -48.3), 4.6, 1.5, (1, 0, 0), "#c9d1d0", FIN, "c0", True)  # its lip
    g.add((0, -7.6, -33), (0, -7.6, -37), 21, 12, (0, 1, 0), "#3d1016", ("end",), "c0")
    g.add((11.9, -4.6, -28), (11.7, -13.6, -33), 6.6, 1.3, (1, 0, 0), {"out": "#c9d1d0", "": gum}, FIN, "c0", True)
    g.add((0, -11.6, -36), (0, -10.6, -45), 9, 1.8, (0, 1, 0), "#d9606a", FIN, "c0")
    g.teeth((11.8, -12.2, -33), (9, -11.6, -47), 5, 2.3, (1, 0, 0), white, long=.5)
    g.teeth((-8, -11.6, -48), (8, -11.6, -48), 5, 2.2, (0, 0, -1), white, both=False, long=.5)
    g.gums(-34.6, -47, 5, 2.5, white, 4, .5)
    g.teeth((9.4, -12.2, -34), (7, -11.6, -46), 4, 1.5, (1, 0, 0), "#e3e0d2")
    gills(g, -27, 3.2, 5, "#262f35", wide=1.3)
    for path in (((-10, 34), (-3, 12)), ((-6, 38), (1, 16)), ((-2, 40), (4, 24)), ((-38, 44), (-32, 24))):  # scars of old fights
        g.line(path, .9, "#c3ccce", .2, faces=("out",))
    g.eye(-40, 5.6, 2.1, "#262f35", EYE, "#e8483a", part="c0")
    return g


def pletwal():
    deep, blue = "#2f5b7c", "#3a6d92"
    tone = lambda z, a: ("#a9cbe0" if z < 6 else "#8fb4cb") if a < -48 else ("#86b0cc" if z < 6 else "#6b9dbd") if a < -20 else bands((6, "#5d93b6"), (32, "#4a80a6"), (58, blue), (90, deep))(z, a)
    g = whale(132, [(0, 2), (.02, 4), (.06, 6.4), (.2, 10), (.45, 12), (.75, 6), (1, 2)], [(0, -2.4), (.02, -6), (.06, -9.4), (.2, -14), (.45, -12), (.75, -5), (1, -1.4)],
              [(0, 5), (.02, 8), (.06, 10.6), (.2, 14), (.45, 13), (.75, 6), (1, 1.6)], tone, (-24, 6, 36), 7.4, (.02, .05, .12, .24), 1.45, lambda i: (deep, blue, deep, blue)[i],
              (-70, -46, -22, 6, 34, 62), 2.4)
    g.add((0, -1, -66.8), (0, -1, -65), 9, 3.4, (0, 1, 0), blue, ("start", "out", "in", "left", "right"), "c0")
    for a in (-84, -72, -60, -49, -38, -27):  # the folds of its throat
        g.line([(-62, a), (-54, a), (-44, a), (-34, a), (-24.4, a)], .8, "#4f7f9f", .1, faces=("out",))
        g.line([(-24, a), (-14, a), (-3 - abs(a + 60) / 4, a)], .7, "#4f7f9f", .1, faces=("out",))
    g.line([(-65.6, -8), (-58, -12), (-49, -13), (-42.6, -2)], 1.4, deep, .3, part="c0")
    g.fin([(12, -8, -31), (12, -8, -18)], [(26.4, -14, -13.4), (25, -13.4, -9), (20, -11.4, -8), (15.6, -10, -11)], lambda i: (deep, blue, deep, blue)[i], 2.2, "c1", True)
    g.fin([(29, 7), (39, 4)], [(38, 12.4), (40.6, 9.6), (42, 6)], deep, 1.8, "c2")
    g.add((0, 8.6, -44), (0, 9.7, -37), 5, 1.7, (0, 1, 0), blue, ALL, "c0")
    g.add((1.1, 9.75, -42), (1.1, 10.35, -38.4), .9, .4, (0, 1, 0), "#14293a", PLATE, "c0", True)
    g.spots([(-36, 20, 2.2), (-30, 48, 3), (-22, 20, 2.6), (-14, 48, 2.4), (-10, 20, 3.2), (-2, 48, 3), (2, 20, 1.8), (12, 48, 2.4), (15, 20, 2.6), (24, 20, 1.6), (28, 48, 2), (42, 20, 1.3)], "#6fa3c6")
    g.eye(-41, 1, 1.7, "#a9cbe0")
    return g


def lewiatan():
    g = Giant(200)
    g.chain((-66, -34, -2, 30, 64), swing=(.08, .16, .22, .26, .3, .34), lag=.85)
    night, deep, scale, light, pale = "#0b2c38", "#0f3a4a", "#176074", "#2b8f98", "#58bdb8"
    gold, amber, bone, cream = "#f0c24e", "#b98326", "#fff8e0", "#e9dba4"
    under = bands((-50, cream), (-24, "#c9b777"), (0, scale), (24, scale), (46, deep), (68, deep), (90, night))
    lip = bands((-50, "#a08c50"), (-24, "#8f7a40"), (90, "#082029"))
    def scales(z, a, row):
        if a < -24 or z > 88: return None
        if -12 < a < 12 and row % 3 == 1: return GLOW + LIT
        return "#46b3ae" if a < 12 else "#329ba2" if a < 34 else "#24838f" if a < 60 else "#1a6877" if a < 80 else gold if row % 2 else amber
    t = lambda *points: [((z + 100) / 200, v) for z, v in points]
    g.skin(t((-68, 12), (-58, 9), (-40, 11), (10, 11), (60, 7), (88, 3), (100, 2)), t((-68, -9), (-58, -9), (-40, -11), (10, -10), (60, -6), (88, -3), (100, -2)),
           t((-68, 11), (-58, 8.6), (-40, 11), (10, 10), (60, 6), (88, 2.6), (100, 1.4)), rows(-68, 98, 6.2, g.cuts), (-62, -34, -12, 12, 34, 56, 78), under, 2.4, 1.0, lip, scale=scales)
    # Its head: a skull with a long snout ...
    head = bands((-44, "#c9b777"), (-14, "#46b3ae"), (14, light), (40, "#217a88"), (62, scale), (90, "#14505f"))
    g.skin(t((-100, 5), (-96, 8), (-90, 9.4), (-85, 14), (-78, 18), (-70, 17), (-64, 11)), t((-100, 1.6), (-92, 0), (-82, -1.4), (-74, -5), (-64, -9)),
           t((-100, 4), (-96, 6.8), (-90, 8), (-84, 11.4), (-77, 13.4), (-70, 13), (-64, 9.6)), [-100, -96, -91, -86, -80, -74, -68, -64], (-60, -30, 0, 26, 52), head, 2.6, .5, lip, "c0")
    g.add((0, 3.4, -100.4), (0, 3.4, -98), 7, 3.2, (0, 1, 0), scale, ("start", "out", "in", "left", "right"), "c0")
    skull = g.rings
    g.eye(-84.6, 7.8, 2.7, night, GLOW + LIT, EYE, True, "c0")
    for a, b, wide in (((13.4, 14.6, -78), (9.6, 9.8, -91.6), 4), ((13.8, 5, -79), (10.6, 3.4, -89), 2)):  # it frowns
        g.add(a, b, wide, 2.6, (.7, 1, 0), {"out": gold, "": amber}, ALL, "c0", True)
    g.horn([(3.6, 7, -92), (4.6, 10.4, -95), (4.4, 12, -92.6)], (2.8, 1.8), amber, "c0")
    g.add((3.4, 5.4, -100.2), (4.4, 6.6, -97.4), 1.8, 1, (.6, 1, -.4), GLOW + LIT, PLATE, "c0", True)
    for z, high in ((-88, 3.4), (-83, 4.4), (-77.6, 5.4)):  # a comb between its eyes
        top = curve(skull[0], (z + 100) / 200)
        g.add((z, top - 1), (z + 3.4, top + high), 3, 2, (1, 0, 0), {"end": bone, "": gold}, FIN, "c0")
    # ... an open jaw ...
    g.skin(t((-97, -9), (-90, -9.6), (-78, -7), (-66, -3)), t((-97, -12), (-92, -14.4), (-80, -14.6), (-66, -10)), t((-97, 4), (-93, 6.4), (-84, 8.6), (-74, 11), (-66, 9.6)),
           [-97, -92, -86, -79, -72, -66], (-56, -20, 10), bands((-40, cream), (-10, light), (12, "#217a88"), (90, None)), 2.8, .5, lip, "c0")
    for a, b in zip((-97.6, -95, -92, -88.4, -84.4, -79, -74), (-94.9, -91.9, -88.3, -84.3, -78.9, -73.9, -68)):  # the floor of its mouth
        (x, y, z), (x2, y2, z2) = g.at(a, 10), g.at(b, 10)
        g.add((0, y - .4, z), (0, y2 - .4, z2), x + x2 - .2, .6, (0, 1, 0), "#8f2744", ("out",), "c0")
    g.add((0, -10.6, -97.8), (0, -10.6, -96), 7.6, 3, (0, 1, 0), "#c9b777", ("start", "out", "in", "left", "right"), "c0")
    g.add((0, -4.6, -70), (0, -4.6, -76), 19, 9, (0, 1, 0), "#3a0d22", ("end",), "c0")
    g.add((0, -4.8, -73), (0, -4.8, -76.6), 9, 4.6, (0, 1, 0), GLOW + LIT, ("end", "out"), "c0")
    for a, b, wide in (((0, -6.2, -75), (0, -7.4, -86), 7), ((0, -7.4, -85.6), (0, -5.8, -92), 5)):  # its tongue
        g.add(a, b, wide, 1.7, (0, 1, 0), "#d9486a", FIN, "c0")
    # ... with teeth like swords ...
    g.horn([(4, 2.4, -98), (4.7, -.8, -98.6), (4.6, -3.2, -98.2), (4.2, -5, -97.4)], (2.4, 1.8, 1.1), bone, "c0")
    g.horn([(5.6, -9.6, -92.6), (6.6, -6.6, -93.4), (6.7, -4.4, -93.2), (6.3, -2.8, -92.4)], (2.4, 1.8, 1.1), bone, "c0")
    g.teeth((9.6, -.4, -76), (6.2, .9, -95.4), 7, 1.9, (1, 0, .2), bone, True, long=1)
    g.teeth((10.2, -7, -75), (7.2, -9, -90.6), 6, 1.8, (1, 0, .2), bone, long=1)
    g.teeth((-2.6, 1.6, -100), (2.6, 1.6, -100), 2, 1.5, (0, 0, -1), bone, True, both=False, long=.4)
    g.teeth((-3, -8.8, -97), (3, -8.8, -97), 3, 1.4, (0, 0, -1), bone, both=False, long=.4)
    # ... horns, a beard and a mane of fins.
    g.horn([(7, 15, -78), (10.4, 20.6, -73), (13, 23.6, -66), (14, 24.4, -59), (13.4, 23, -54.4)], (5.2, 4.4, 3.4, 2.2), lambda i: gold if i % 2 == 0 else amber, "c0", tip=bone)
    g.horn([(12, 9, -74), (17, 10.6, -70), (20.4, 14, -65), (21.4, 17.6, -60)], (3.8, 3, 1.9), lambda i: gold if i % 2 == 0 else amber, "c0", tip=bone)
    for x, y, z in ((9, -9, -74), (7, -12, -82), (4.6, -12.6, -90)):
        g.horn([(x, y, z), (x + 2.4, y - 4, z + 2.6), (x + 2.8, y - 7.4, z + 7)], (2.4, 1.5), amber, "c0", tip=gold)
    g.horn([(4.6, 7, -96), (9, 11, -99), (14.4, 16.4, -97.4), (18.6, 20, -92), (20.4, 21, -86.6)], (1.5, 1.3, 1.1, .9), gold, "c0", tip=GLOW + LIT)  # whiskers
    mane = [(18.6, 13.4, -63), (21.8, 5, -61.6), (21.6, -4, -61.6), (17.6, -12, -62.4), (11, -17, -64)]
    for i, tip in enumerate(mane):
        root = between((11, 10, -73), (7, -8, -71), i / 4)
        if i:
            old, start = mane[i - 1], between((11, 10, -73), (7, -8, -71), (i - 1) / 4)
            g.add(between(start, root, .5), between(between(old, tip, .5), between(start, root, .5), .14), 6.6, .8 + i % 2 * .1, smooth.cross(smooth.less(tip, root), smooth.less(tip, old)),
                  (light, pale)[i % 2], FIN, "c0", True)
        g.add(root, tip, 1.5, 1.7, (1, .4, 0), gold, FIN, "c0", True)
    # The crest of golden spines.
    top = t((-68, 12), (-58, 9), (-40, 11), (10, 11), (60, 7), (88, 3), (100, 2))
    spines = [(z, curve(top, (z + 100) / 200) - 1, 5 + 10.4 * math.sin(math.pi * (z + 84) / 184) ** .8) for z in range(-62, 88, 11)]
    for i, (z, low, high) in enumerate(spines):
        part = g.link(z + 2)
        g.add((z, low), (z + 6, low + high), 2.4, 2.2, (1, 0, 0), {"end": bone, "": gold}, FIN, part)
        for k, (lift, tall) in enumerate(((.2, .36), (.52, .3))):  # skin between them
            y = low + high * lift
            g.add((z + 6 * lift, y), (z + 6 * lift + 10.6 - 3 * k, y - high * .1 * (k + 1)), high * tall, 1.1 - k * .15, (1, 0, 0), (light, pale)[k], FIN, part)
    # Fins like wings, a small pair behind them and the tail.
    membrane = lambda i: (scale, light, pale, light, pale)[i]
    g.fin([(8.6, 1, -57), (9.4, 1, -40)], [(39.4, 12, -42), (37.6, 11.4, -34), (32, 9.6, -29.4), (25, 7, -28), (17.4, 4.6, -29)], membrane, 1.2, "c1", True, gold, 1.5,
          lambda p: (p[0], p[1] + 4 * math.sin(math.pi * max(0, p[0] - 9) / 30), p[2]), 2)
    g.fin([(8, -5, 34), (7.4, -5, 45)], [(21, -11, 50), (17.6, -9.8, 54), (12.6, -7.8, 55)], membrane, 1, "c4", True, gold, 1.2)
    for s in (1, -1):
        g.fin([(82, 1.4 * s), (96, .4 * s)], [(100.6, 22.6 * s), (103.4, 17.4 * s), (103.6, 11.8 * s), (103, 5.6 * s)], membrane, 1.3, "c5", ray=gold, rays=1.5,
              bow=lambda p: (p[0], p[1], p[2] - 2 * math.sin(math.pi * min(1, abs(p[1]) / 23))), pieces=2)
    return g


GIANTS = {"sum_olbrzym": sum_olbrzym, "tunczyk": tunczyk, "manta": manta, "rekin_mlot": rekin_mlot, "narwal": narwal, "orka": orka,
          "murena": murena, "rekin_zar": rekin_zar, "kalamarnica": kalamarnica, "megalodon": megalodon, "pletwal": pletwal, "lewiatan": lewiatan}


LOOKS = {"west": (0, -1), "east": (0, 1), "down": (1, -1), "up": (1, 1), "north": (2, -1), "south": (2, 1)}
GRID = [(u, v) for u in (-.96, 0, .96) for v in (-.96, 0, .96)]


def close(slats, near, sure, lying=()):
    """Draws the sides of planks that one can see after all, and leaves out the ones that are inside of another plank or deep in
    the body. near(p) and sure(p): whether a place is in the body, as it lies still and however it bends. lying: the
    ids of planks that lie on the skin, so that nobody sees their backs."""
    turned = [(slat, smooth.matrix(slat.turn), smooth.long(smooth.less(slat.high, slat.low)) / 2) for slat in slats]
    seen = []
    for slat, rows, size in turned:
        others = [(s, r) for s, r, far in turned if s is not slat and math.dist(s.about, slat.about) < far + size]

        def covered(p):
            for other, r in others:
                off = smooth.less(p, other.about)
                if all(low <= sum(r[i][k] * off[i] for i in range(3)) + other.about[k] <= high for k, (low, high) in enumerate(zip(other.low, other.high))):
                    return True
            return False

        middle, half, sides = between(slat.low, slat.high, .5), [(b - a) / 2 for a, b in zip(slat.low, slat.high)], []
        for side, (axis, way) in LOOKS.items():
            flat = [i for i in range(3) if i != axis]

            def spots(far):
                for k in GRID:
                    local = list(middle)
                    local[axis] += way * (half[axis] + far)
                    for i, v in zip(flat, k):
                        local[i] += half[i] * v
                    off = smooth.less(local, slat.about)
                    yield tuple(sum(p * q for p, q in zip(row, off)) + m for row, m in zip(rows, slat.about))

            if side in slat.sides:
                if not all(covered(p) for p in spots(.03)) and not all(sure(p) for far in (0, .9) for p in spots(far)):
                    sides.append(side)
            elif id(slat) not in lying and not all(near(p) or covered(p) for p in spots(.03)):
                sides.append(side)
        seen.append(sides)
    for (slat, _, _), sides in zip(turned, seen):
        slat.sides = tuple(sides)


def face(slat, side):
    """One side of a plank: the direction it looks in and its four corners."""
    (axis, way), rows = LOOKS[side], smooth.matrix(slat.turn)
    u, v = (i for i in range(3) if i != axis)
    corners = []
    for p, q in ((0, 0), (1, 0), (1, 1), (0, 1)):
        local = [0, 0, 0]
        local[axis], local[u], local[v] = (slat.low, slat.high)[way > 0][axis], (slat.low, slat.high)[p][u], (slat.low, slat.high)[q][v]
        off = smooth.less(local, slat.about)
        corners.append(tuple(sum(m * o for m, o in zip(row, off)) + a for row, a in zip(rows, slat.about)))
    return tuple(way * row[axis] for row in rows), corners


def common(one, other, normal):
    """The piece that two flat shapes with four corners share."""
    turn = smooth.dot(smooth.cross(smooth.less(other[1], other[0]), smooth.less(other[2], other[1])), normal)
    for a, b in zip(other, other[1:] + other[:1]):
        inward = smooth.cross(normal, smooth.less(b, a))
        found, side = [], [math.copysign(1, turn) * smooth.dot(smooth.less(p, a), inward) for p in one]
        for i, p in enumerate(one):
            q, s, t = one[(i + 1) % len(one)], side[i], side[(i + 1) % len(one)]
            if s >= 0:
                found.append(p)
            if (s >= 0) != (t >= 0):
                found.append(between(p, q, s / (s - t)))
        one = found
        if len(one) < 3:
            return []
    return one


def size(shape):
    return sum(smooth.long(smooth.cross(smooth.less(b, shape[0]), smooth.less(c, shape[0]))) for b, c in zip(shape[1:], shape[2:])) / 2


def apart(slats):
    """Where two sides of different colours lie in one plane, one over the other, the game does not know which of them to draw
    and they flicker. The smaller one comes out a little."""
    for i in range(6):
        faces = []
        for slat in slats:
            for side in slat.sides:
                normal, corners = face(slat, side)
                middle = between(corners[0], corners[2], .5)
                faces.append((middle, math.dist(middle, corners[0]), normal, corners, slat, side, slat.tone(side), size(corners)))
        faces.sort(key=lambda f: f[0][0])
        widest, moves = max(f[1] for f in faces), {}
        for k, (middle, far, normal, corners, slat, side, tone, big) in enumerate(faces):
            for other in itertools.islice(faces, k + 1, None):
                if other[0][0] - middle[0] > far + widest:
                    break
                if tone == other[6] or smooth.dot(normal, other[2]) < .9995 or slat is other[4] or abs(smooth.dot(smooth.less(other[0], middle), normal)) > .3:
                    continue
                shared = common(corners, other[3], normal)
                if size(shared) < .08 if shared else True:
                    continue
                spot = tuple(sum(p[n] for p in shared) / len(shared) for n in range(3))
                if abs(smooth.dot(smooth.less(spot, other[0]), other[2])) < .035:
                    small = (slat, side) if big < other[7] else other[4:6]
                    moves[id(small[0]), small[1]] = small
        if not moves:
            return
        for slat, side in moves.values():
            axis, way = LOOKS[side]
            grown = list((slat.low, slat.high)[way > 0])
            grown[axis] += way * (.07 + i * .011)
            slat.low, slat.high = (slat.low, tuple(grown)) if way > 0 else (tuple(grown), slat.high)


def room(slats):
    """How much room the boxes take before they are turned, which is what counts for a model."""
    return [min(s.low[i] for s in slats) for i in range(3)], [max(s.high[i] for s in slats) for i in range(3)]


def split(giant):
    """A model holds 48 cubes in a row: what sticks out of a longer part becomes a second one that moves with it. The first one
    keeps the front, the belly and the side that players see in a window, where it stands for the whole fish."""
    for entry in list(giant.rig):
        for i in range(3):
            slats = giant.parts[entry["name"]]
            low, high = room(slats)
            if high[i] - low[i] <= 48:
                continue
            more = entry["name"] + "b"
            assert more not in giant.parts, f"{entry['name']} is too big in two directions"
            stays = [s.low[i] >= high[i] - 48 if i == 0 else s.high[i] <= low[i] + 48 for s in slats]
            giant.rig.append({"name": more, "parent": entry["name"], "pivot": (0, 0, 0), "axis": "y", "swing": 0, "phase": 0})
            giant.parts[more] = [s for s, stay in zip(slats, stays) if not stay]
            giant.parts[entry["name"]] = [s for s, stay in zip(slats, stays) if stay]


HEADS = ("murena", "lewiatan")  # so long and thin that a window shows only their head; of the others there is a small model of the whole fish


def shadow(colour, rgb):
    r, g, b = rgb(colour)
    if colour in SHINING:
        return round(r * .75), round(g * .75), round(b * .75), 255
    light = (.3 * r + .59 * g + .11 * b) / 255
    return round(28 + 24 * light), round(78 + 44 * light), round(106 + 54 * light), 255


def write(g, file, shape):
    """A model, the same one as a shadow, and an item for each of them."""
    picture = f"mchosting:item/{FOLDER}/paleta_wielkie"
    g.write_json({"textures": {"p": picture}, "elements": shape}, "models", "item", FOLDER, file + ".json", compact=True)
    g.write_json({"parent": f"mchosting:item/{FOLDER}/{file}", "textures": {"p": picture + "_cien"}}, "models", "item", FOLDER, file + "_cien.json", compact=True)
    for own, tints in ((file, {}), (file + "_cien", {"tints": [{"type": "minecraft:custom_model_data", "index": 0, "default": DAY}]})):
        g.write_json({"model": {"type": "minecraft:model", "model": f"mchosting:item/{FOLDER}/{own}", **tints}}, "items", FOLDER, own + ".json", compact=True)


def build(g):
    from PIL import Image

    import lowisko

    palette = lowisko.Palette()

    def boxes(slats, k, move):
        for slat in slats:
            shine = max(int((slat.tone(side) or "").partition("*")[2] or 0) for side in slat.sides)
            yield smooth.element(slat, lambda c: {"texture": "#p", "uv": palette.uv(c)} | ({} if c.partition("*")[0] in SHINING else {"tintindex": 0}),
                                 k, move) | ({"light_emission": shine} if shine else {})

    table = {}
    for name, sculpt in GIANTS.items():
        giant = sculpt()
        for part, slats in giant.parts.items():
            thick = [s for s in slats if id(s) not in giant.scales and min(q - p for p, q in zip(s.low, s.high)) > .85]
            close(thick, giant.inside, lambda p: giant.inside(p, part), giant.lying)
            giant.parts[part] = [s for s in slats if s.sides]
            apart(giant.parts[part])
        split(giant)
        parts, faces = [], 0
        names = [entry["name"] for entry in giant.rig]
        every = [p for slats in giant.parts.values() for s in slats for p in smooth.corners(smooth.element(s, str, move=(0, 0, 0)))]
        for entry in giant.rig:
            slats = giant.parts[entry["name"]]
            low, high = room(slats)
            at = [round((p + q) / 2, 2) for p, q in zip(low, high)]
            assert all(q - p <= 48 for p, q in zip(low, high)), f"{name} {entry['name']} is too big for a model: {low} {high}"
            shape = list(boxes(slats, 1, [8 - v for v in at]))
            faces += sum(len(e["faces"]) for e in shape)
            write(g, f"wielka_{name}_{entry['name']}", shape)
            parts.append({"name": entry["name"], "parent": names.index(entry["parent"]) if entry["parent"] else -1, "at": at,
                          "pivot": list(entry["pivot"]), "axis": entry["axis"], "swing": entry["swing"], "phase": round(entry["phase"], 3)})
        if name not in HEADS:
            slats = [slat for part in giant.parts.values() for slat in part]
            low, high = room(slats)
            k = 46 / max(q - p for p, q in zip(low, high))
            write(g, f"wielka_{name}_cala", list(boxes(slats, k, [8 - (p + q) / 2 * k for p, q in zip(low, high)])))
        low, high = [round(min(p[i] for p in every)) for i in range(3)], [round(max(p[i] for p in every)) for i in range(3)]
        table[name] = {"nose": low[2], "tail": high[2], "bottom": low[1], "top": high[1], "parts": parts}
        print(f"{name:12} {low[2]:4} to {high[2]:3} long  {low[1]:3} to {high[1]:2} high  {len(parts)} parts  {faces:5} faces")
    print(len(palette.cells), "colours of 256")
    g.write_json(table, RIG, base=os.path.dirname(os.path.abspath(__file__)))
    for name, paint in (("", lambda colour: (*lowisko.rgb(colour), 255)), ("_cien", lambda colour: shadow(colour, lowisko.rgb))):
        image = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
        for colour, i in palette.cells.items():
            image.putpixel((i % 16, i // 16), paint(colour))
        g.save(image, "textures", "item", FOLDER, f"paleta_wielkie{name}.png")


if __name__ == "__main__":
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import generator

    build(generator)
