"""Wielkie Łowisko: the big fish and their shadows (Java: lowisko/Giants.java).

Every big fish is sculpted out of cubes in one piece, nose to the north (-z), and then cut into parts that the game bends
against each other: a chain from the head to the tail, fins and wings. Where the parts are and how they swing goes into
lowisko/src/main/resources/wielkie.json, which GiantRig.java reads, so there is no second table that could differ.

All of them share one picture of 16 by 16 colours. Their shadow under the water is the same model with a second picture:
dark and a little see-through, only what glows still glows.

Run it alone (python3 resourcepack/lowisko_giants.py) to make only these files again.
"""
import math
import os
import sys

FOLDER = "lowisko"
RIG = os.path.join("..", "lowisko", "src", "main", "resources", "wielkie.json")
EYE, SHINE = "#0b0d16", "#ffffff"
# Colours that still shine in the shadow.
LAVA, EMBER, GLOW, STAR = "#ff9a2e", "#ff5a1c", "#7dffe4", "#ffe27a"
SHINING = {LAVA, EMBER, GLOW, STAR}


def curve(points, t):
    """A soft line through (place, value) pairs."""
    if t <= points[0][0]:
        return points[0][1]
    for (a, va), (b, vb) in zip(points, points[1:]):
        if t <= b:
            u = (t - a) / (b - a)
            u = u * u * (3 - 2 * u) if len(points) > 2 else u
            return va + (vb - va) * u
    return points[-1][1]


def blotch(x, y, z, size, seed=0):
    """Patches of about this size, 0 to 1; whole patches of one colour keep the number of boxes small."""
    n = ((x // size) * 73856093) ^ ((y // size) * 19349663) ^ ((z // size) * 83492791) ^ (seed * 2654435761)
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65536


def inside(shape, a, b):
    """Whether a point lies in a polygon."""
    hit = False
    for (a1, b1), (a2, b2) in zip(shape, shape[1:] + shape[:1]):
        if (b1 > b) != (b2 > b) and a < (a2 - a1) * (b - b1) / (b2 - b1) + a1:
            hit = not hit
    return hit


class Giant:
    """long: cubes from the nose to the tail."""

    def __init__(self, long):
        self.long, self.parts, self.rig = long, {}, []

    def part(self, name, parent=None, pivot=(0, 0, 0), axis="y", swing=0.0, phase=0.0):
        self.parts[name] = {}
        self.rig.append({"name": name, "parent": parent, "pivot": pivot, "axis": axis, "swing": swing, "phase": phase})
        return self.parts[name]

    def chain(self, cuts, axis="y", swing=(.05, .16, .3), lag=.9):
        """Parts one behind the other, cut at these places; each one swings later and wider than the one before."""
        self.cuts = cuts
        for i in range(len(cuts) + 1):
            self.part(f"c{i}", f"c{i - 1}" if i else None, (0, 0, cuts[i - 1] if i else 0), axis, swing[i], -lag * i)

    def link(self, z):
        return self.parts[f"c{sum(z >= cut for cut in self.cuts)}"]

    def hull(self, top, bottom, wide, colour, power=2.3, grain=2, start=0.0, end=1.0):
        half = self.long // 2
        for z in range(-half, half):
            t = ((z + half) // grain * grain + grain / 2) / self.long
            if not start <= t <= end:
                continue
            up, low, w = curve(top, t), curve(bottom, t), curve(wide, t)
            mid, h = (up + low) / 2, max((up - low) / 2, .6)
            for y in range(math.floor(low) - 1, math.ceil(up) + 1):
                for x in range(-math.ceil(w) - 1, math.ceil(w) + 1):
                    v, s = (y + .5 - mid) / h, abs(x + .5) / max(w, .6)
                    if abs(v) ** power + s ** power <= 1:
                        self.link(z)[x, y, z] = colour(t, v, s, x, y, z)

    def upright(self, shape, colour, xs=(-1, 0), part=None):
        """A fin in the middle: a polygon of (z, y)."""
        for z in range(math.floor(min(p[0] for p in shape)), math.ceil(max(p[0] for p in shape))):
            for y in range(math.floor(min(p[1] for p in shape)), math.ceil(max(p[1] for p in shape))):
                if inside(shape, z + .5, y + .5):
                    for x in xs:
                        (self.parts[part] if part else self.link(z)).setdefault((x, y, z), colour(z, y) if callable(colour) else colour)

    def flat(self, shape, colour, y=lambda out: 0, thick=1, part=None):
        """A pair of fins that lie: a polygon of (out, z), y says how high they are that far out. part: names of both."""
        for out in range(0, math.ceil(max(p[0] for p in shape))):
            for z in range(math.floor(min(p[1] for p in shape)), math.ceil(max(p[1] for p in shape))):
                if inside(shape, out + .5, z + .5):
                    for side, x in ((1, out), (0, -out - 1)):
                        where = self.parts[part[side]] if part else self.link(z)
                        for up in range(thick if isinstance(thick, int) else thick(out)):
                            where.setdefault((x, round(y(out)) + up, z), colour(out, z) if callable(colour) else colour)

    def put(self, x1, y1, z1, x2, y2, z2, colour, both=False, part=None):
        for x in range(x1, x2 + 1):
            for y in range(y1, y2 + 1):
                for z in range(z1, z2 + 1):
                    c = colour(x, y, z) if callable(colour) else colour
                    (self.parts[part] if part else self.link(z))[x, y, z] = c
                    if both:
                        (self.parts[part] if part else self.link(z))[-x - 1, y, z] = c

    def eyes(self, y, z, big=2, ring=None, colour=EYE):
        """On both sides, one cube out of the skin."""
        where = self.link(z)
        xs = [x for (x, yy, zz) in where if yy == y and zz == z and x >= 0]
        x = max(xs) if xs else 0
        if ring:
            self.put(x, y - 1, z - 1, x, y + big, z + big, ring, True)
        self.put(x + 1, y, z, x + 1, y + big - 1, z + big - 1, colour, True)
        self.put(x + 1, y + big - 1, z, x + 1, y + big - 1, z, SHINE, True)


def sum_olbrzym():
    g = Giant(72)
    g.chain((-10, 14), swing=(.05, .2, .34))
    def c(t, v, s, x, y, z):
        if v < -.45: return "#e9dcb4" if t < .45 else "#c9bd92"
        if v > .62: return "#2f3524"
        return "#4a5133" if blotch(x, y, z, 7, 1) < .4 else "#5d6640" if v > -.1 else "#7d8258"
    g.hull([(0, 2), (.08, 6), (.25, 9), (.45, 8), (.75, 5), (1, 3)], [(0, -4), (.1, -7), (.3, -8), (.5, -6), (.75, -4), (1, -3)],
           [(0, 9), (.06, 12), (.2, 12), (.4, 9), (.7, 4), (1, 1.4)], c, 2.6)
    g.put(-10, -2, -36, 9, -2, -34, "#1c1a16")
    g.put(-9, -3, -37, 8, -3, -35, "#d98f86")
    for x, y, z, long, down in ((11, -1, -34, 20, 7), (6, -7, -34, 9, 5), (2, -8, -33, 8, 5)):
        for i in range(long):
            u = i / long
            g.put(x + round(5 * math.sin(u * 2.2)) if x > 8 else x + i // 4, y - round(down * u * u), z + i, x + (round(5 * math.sin(u * 2.2)) if x > 8 else i // 4), y - round(down * u * u), z + i, "#23281a", True, "c0")
    g.upright([(-9, 7), (-6, 16), (-2, 14), (0, 7)], "#3a4028")
    g.upright([(2, -3), (6, -10), (28, -8), (35, -3)], lambda z, y: "#4a5133" if z % 4 < 2 else "#3a4028")
    g.upright([(24, 0), (30, 8), (36, 9), (38, 3), (38, -3), (35, -8), (28, -6)], lambda z, y: "#3a4028" if (z + y) % 5 < 3 else "#5d6640")
    g.flat([(9, -20), (17, -12), (16, -8), (9, -12)], "#4a5133", lambda out: -5 - (out - 9) * .3)
    g.eyes(4, -29, 2, "#c9a23c")
    return g


def tunczyk():
    g = Giant(68)
    g.chain((-8, 16), swing=(.03, .14, .42))
    def c(t, v, s, x, y, z):
        if v > .5: return "#122a5c"
        if v > .22: return "#1f4a9c"
        if v > .08: return "#4b8fe0"
        if v < -.6: return "#ffffff"
        return "#dfeaf4" if (z // 3) % 2 else "#c6d6e6"
    g.hull([(0, 1), (.12, 6), (.36, 11), (.6, 8), (.85, 2.4), (1, 1.6)], [(0, -2), (.12, -6), (.36, -10), (.6, -7), (.85, -2.4), (1, -1.6)],
           [(0, 1.5), (.12, 5), (.36, 8), (.6, 6), (.85, 2), (1, 1.2)], c)
    yellow = "#ffd23c"
    g.upright([(-12, 9), (-4, 19), (-3, 13), (2, 10), (2, 7)], "#1f4a9c")
    g.upright([(2, 7), (9, 20), (10, 13), (8, 6)], yellow)
    g.upright([(2, -6), (9, -19), (10, -12), (8, -5)], yellow)
    for z in (13, 17, 21, 25):
        g.upright([(z, 1), (z + 1, 8 - (z - 13) // 3), (z + 3, 1)], yellow)
        g.upright([(z, -1), (z + 1, -8 + (z - 13) // 3), (z + 3, -1)], yellow)
    g.upright([(29, 0), (34, 16), (39, 21), (37, 9), (35, 0), (37, -9), (39, -21), (34, -16)], lambda z, y: "#16336e" if abs(y) < 14 else "#1f4a9c")
    g.flat([(5, -16), (14, -4), (13, -2), (5, -10)], "#1f4a9c", lambda out: -1 - (out - 5) * .25)
    g.put(-2, -3, -34, 1, -3, -29, "#26406e")
    g.eyes(1, -27, 3, "#e8f2fb")
    return g


def manta():
    g = Giant(84)
    g.part("c0")
    g.part("lewe", "c0", (-9, 0, -8), "z", -.34, 0)
    g.part("prawe", "c0", (9, 0, -8), "z", .34, 0)
    g.part("ogon", "c0", (0, 0, 14), "y", .3, -1)
    g.cuts = ()
    top, edge, royal = "#1c1f4a", "#2b2f73", "#8f6bff"
    def c(t, v, s, x, y, z):
        if v < 0: return "#f2f5ff" if s < .8 else "#c9d2f2"
        if -30 < z < -20 and 3 < abs(x + .5) < 9: return "#f2f5ff"
        return top if blotch(x, 0, z, 4, 3) < .6 else edge
    half = 42
    for z in range(-34, 16):
        t = (z + 34) / 50
        w = curve([(0, 7), (.2, 11), (.6, 10), (1, 2)], t)
        h = curve([(0, 2), (.3, 5), (.7, 4), (1, 1.5)], t)
        for x in range(-13, 13):
            for y in range(-6, 6):
                v, s = (y + .5) / h, abs(x + .5) / w
                if abs(v) ** 2 + s ** 2.4 <= 1:
                    g.parts["c0"][x, y, z] = c(t, v, s, x, y, z)
    def wing(out, z):
        rim = not inside([(8, -25), (40, -5), (30, 0), (8, 9)], out + .5, z + .5)
        if (out * 3 + z * 5) % 37 == 0 and not rim: return STAR
        return royal if rim else top if blotch(out, 0, z, 5, 3) < .6 else edge
    for name, side in (("lewe", 0), ("prawe", 1)):
        pass
    g.flat([(8, -28), (22, -22), (46, -4), (44, 1), (30, 3), (8, 13)], wing, lambda out: (out - 8) ** 2 / 190, lambda out: 3 if out < 18 else 2 if out < 32 else 1, ("lewe", "prawe"))
    for name in ("lewe", "prawe"):
        low = {(x, z): y for (x, y, z) in sorted(g.parts[name], key=lambda p: -p[1])}
        for (x, z), y in low.items():
            if abs(x) < 32:
                g.parts[name][x, y, z] = "#dfe5ff"
    for i in range(12):
        g.put(5 - i // 5, -1 - i // 4, -34 - i, 7 - i // 5, 1 - i // 4, -34 - i, edge if i < 9 else royal, True, "c0")
    g.put(-5, -1, -35, 4, 0, -34, "#0f1130", part="c0")
    for z in range(14, 42):
        g.put(-1, 0, z, 0, 0, z, royal if z % 7 == 0 else top, part="ogon")
    g.upright([(12, 2), (18, 7), (20, 2)], royal, part="ogon")
    for side in (8, -10):
        g.put(side, 1, -26, side + 1, 2, -24, EYE, part="c0")
        g.put(side, 2, -26, side + 1, 2, -26, SHINE, part="c0")
    return g


def shark(long, back, side, belly, fin, head=None, cuts=(-14, 14), fat=1.0, teeth=False, skin=None):
    g = Giant(long)
    g.chain(cuts, swing=(.05, .17, .36))
    k = long / 84
    def c(t, v, s, x, y, z):
        if skin:
            own = skin(t, v, s, x, y, z)
            if own: return own
        if v < -.32: return belly
        return back if v > .35 else side
    f = fat * k
    g.hull([(0, 2 * f), (.14, 8 * f), (.36, 13 * f), (.62, 8 * f), (.86, 3 * f), (1, 2 * f)],
           [(0, -1 * f), (.14, -7 * f), (.36, -10 * f), (.62, -7 * f), (.86, -2.6 * f), (1, -1.6 * f)],
           [(0, 3 * f), (.14, 8 * f), (.36, 11 * f), (.62, 7 * f), (.86, 2.6 * f), (1, 1.4 * f)], c, grain=3)
    s = lambda *points: [(a * k, b * k) for a, b in points]
    g.upright(s((-12, 10), (-2, 29), (2, 28), (1, 18), (5, 9)), fin)
    g.upright(s((22, 4), (27, 11), (28, 4)), fin)
    g.upright(s((22, -4), (28, -10), (28, -3)), fin)
    g.upright(s((34, 0), (40, 12), (48, 26), (50, 25), (46, 8), (43, 1), (47, -10), (45, -12), (38, -5)), fin)
    g.flat(s((8, -18), (29, -3), (27, 2), (14, -3), (8, -4)), fin, lambda out: -4 * k - (out - 8 * k) * .34, 2 if k > 1 else 1)
    g.flat(s((4, 14), (11, 22), (10, 24), (4, 20)), fin, lambda out: -5 * k - (out - 4 * k) * .3)
    return g


def rekin_mlot():
    g = shark(78, "#3d6f86", "#5f95a8", "#f1f6f4", "#345f74")
    wide = lambda out, z: "#3d6f86" if z < -36 else "#5f95a8"
    g.flat([(0, -44), (10, -45), (19, -41), (20, -35), (12, -34), (0, -30)], wide, lambda out: 1, 3)
    g.flat([(0, -43), (10, -44), (18, -40), (18, -36), (12, -35), (0, -30)], "#f1f6f4", lambda out: 0, 1)
    g.put(20, 1, -40, 21, 3, -37, EYE, True, "c0")
    g.put(21, 3, -40, 21, 3, -40, SHINE, True, "c0")
    g.put(-4, -4, -33, 3, -4, -28, "#26404c", part="c0")
    for x in range(-4, 4, 2):
        g.put(x, -5, -33, x, -5, -32, "#ffffff", part="c0")
    for z in (-19, -17, -15):
        g.put(8, -3, z, 9, 3, z, "#2c5162", True)
    return g


def whale(long, top, bottom, wide, colour, cuts, swing=(.03, .1, .26), fluke=1.0, tint="#000000"):
    g = Giant(long)
    g.chain(cuts, "x", swing)
    g.hull(top, bottom, wide, colour, 2.4, 3)
    e = long / 2
    f = fluke
    g.flat([(0, e - 8 * f), (6 * f, e - 6 * f), (20 * f, e + 2 * f), (21 * f, e + 5 * f), (10 * f, e + 3 * f), (0, e)], tint, lambda out: 0, 2)
    return g


def narwal():
    def c(t, v, s, x, y, z):
        if v < -.4: return "#f4f7f6"
        spot = blotch(x, y, z, 6, 5)
        if v > .2: return "#5c7486" if spot < .45 else "#7f97a8"
        return "#a9bcc8" if spot < .4 else "#d3dfe5"
    g = whale(72, [(0, 3), (.07, 8), (.2, 10), (.45, 10), (.75, 5), (1, 1.6)], [(0, -4), (.1, -8), (.35, -10), (.6, -7), (.8, -3), (1, -1)],
              [(0, 4), (.08, 8), (.3, 10), (.55, 8), (.8, 3), (1, 1.4)], c, (-12, 14), fluke=.85, tint="#5c7486")
    for i in range(34):
        z, a = -37 - i, i * .55
        r = 1.6 - i * .03
        for x in range(-2, 2):
            for y in range(-2, 2):
                if (x + .5) ** 2 + (y + .5) ** 2 <= r * r + .6:
                    twist = math.sin(math.atan2(y + .5, x + .5) - a) > .3
                    g.put(x, y + 1, z, x, y + 1, z, "#cbb27c" if twist else "#fff4d6", part="c0")
    g.long = 72 + 34
    g.flat([(8, -20), (16, -12), (15, -8), (8, -12)], "#5c7486", lambda out: -5 - (out - 8) * .4, 2)
    g.upright([(-2, 9), (6, 12), (14, 8)], "#5c7486")
    g.put(-4, -3, -37, 3, -3, -34, "#3c4d5a", part="c0")
    g.eyes(0, -29, 2)
    return g


def orka():
    black, white = "#15181f", "#f7fafb"
    def c(t, v, s, x, y, z):
        if t < .5 and v < -.42: return white
        if .5 <= t < .72 and v < .05 - (t - .5) * 3.2 and s > .35: return white
        if t >= .5 and v < -.7: return white if t < .8 else black
        if .11 < t < .21 and .1 < v < .5: return white
        if .4 < t < .5 and v > .8: return "#8b96a3"
        return black if v > -.2 or blotch(x, y, z, 6, 7) < .8 else "#232833"
    g = whale(88, [(0, 2), (.08, 8), (.24, 13), (.45, 13), (.72, 7), (1, 1.8)], [(0, -3), (.08, -8), (.3, -12), (.55, -10), (.8, -4), (1, -1)],
              [(0, 4), (.08, 9), (.3, 13), (.55, 11), (.8, 4), (1, 1.6)], c, (-14, 16), fluke=1.15, tint=black)
    g.upright([(-10, 11), (-2, 34), (2, 34), (3, 20), (7, 11)], black)
    g.flat([(11, -26), (24, -20), (27, -12), (22, -8), (11, -14)], black, lambda out: -6 - (out - 11) * .35, 2)
    g.put(-8, -4, -43, 7, -4, -34, "#6b2b35")
    for x in range(-7, 7, 2):
        g.put(x, -4, -44, x, -4, -43, white)
    g.eyes(1, -36, 2)
    return g


def lava(t, v, s, x, y, z):
    """Black stone with glowing cracks: along the borders of big patches."""
    # In steps of two cubes: single glowing cubes would cost many faces and look like dust from afar.
    crack = (z // 2 + (y // 2 if y > 0 else -(y // 2))) % 7 == 0 and blotch(x, y, z, 8, 9) < .8
    if crack: return LAVA if v < .4 else EMBER
    if v < -.45: return "#7a2a18"
    return "#2a2024" if blotch(x, y, z, 9, 10) < .5 else "#3a2c30"


def murena():
    g = Giant(120)
    g.chain((-38, -14, 10, 34), swing=(.1, .24, .3, .34, .38), lag=1.05)
    g.hull([(0, 4), (.05, 8), (.12, 9), (.2, 8), (.6, 7), (1, 2)], [(0, -3), (.05, -7), (.14, -9), (.22, -7), (.6, -6), (1, -2)],
           [(0, 3), (.05, 5), (.12, 6), (.5, 5), (.8, 3.4), (1, 1)], lava)
    g.upright([(-44, 7), (-36, 14), (0, 14), (40, 11), (60, 3), (60, -3), (40, -9), (10, -6), (10, 4)], lambda z, y: EMBER if (z + y) % 6 < 2 else "#8a2f14")
    g.put(-3, -2, -60, 2, 1, -50, "#5a1410", part="c0")
    for z in range(-60, -50, 3):
        g.put(3, 0, z, 3, 1, z, "#fff2d0", True, "c0")
        g.put(3, -2, z + 1, 3, -1, z + 1, "#fff2d0", True, "c0")
    g.eyes(4, -53, 2, "#5a1410", LAVA)
    return g


def rekin_zar():
    g = shark(84, "#2a2024", "#3a2c30", "#7a2a18", lambda a, b: "#3a2c30" if (a + b) % 9 else EMBER, skin=lava, fat=1.05)
    g.put(-6, -6, -40, 5, -5, -32, LAVA, part="c0")
    for x in range(-6, 6, 2):
        g.put(x, -5, -41, x, -4, -41, "#fff2d0", part="c0")
        g.put(x, -7, -40, x, -7, -39, "#fff2d0", part="c0")
    for z, y in ((-30, 12), (-24, 14), (10, 11), (16, 9)):
        g.put(-2, y - 3, z, 1, y, z + 1, EMBER)
    g.eyes(3, -34, 2, "#5a1410", STAR)
    return g


def kalamarnica():
    g = Giant(116)
    g.chain((2, 22, 48), swing=(.04, .1, .26, .4), lag=1.0)
    red, dark, pale = "#b8323f", "#7f1f34", "#f0a08f"
    def c(t, v, s, x, y, z):
        if v < -.5: return pale
        return dark if v > .55 or blotch(x, y, z, 7, 13) < .35 else red
    g.hull([(0, 1), (.1, 6), (.25, 10), (.42, 10), (.47, 8), (.6, 9)], [(0, -1), (.1, -6), (.25, -10), (.42, -10), (.47, -8), (.6, -8)],
           [(0, 1), (.1, 6), (.25, 10), (.42, 10), (.47, 8), (.6, 9)], c, 2.2, end=.62)
    g.flat([(2, -58), (22, -40), (19, -32), (8, -24)], lambda out, z: dark if out > 15 else red, lambda out: 0, 2)
    for i, (x, y) in enumerate(((7, 4), (8, -1), (6, -6), (2, 7), (2, -8))):
        for z in range(12, 58 - (i % 2) * 8):
            u = (z - 12) / 46
            wide = 2 if u < .55 else 1
            px, py = round(x + 5 * math.sin(u * 2.6 + i)), round(y * (1 + u * .4) + 2 * math.sin(u * 5 + i * 2))
            g.put(px, py, z, px + wide, py + wide, z, pale if z % 5 == 0 else red if i % 2 else dark, True)
    for z in range(12, 58):
        u = (z - 12) / 46
        px = round(10 + 3 * math.sin(u * 4))
        g.put(px, 0, z, px + (3 if u > .85 else 0), 1, z, pale if u > .85 else dark, True)
    g.put(9, -2, 4, 10, 4, 10, "#ffd25e", True)
    g.put(11, -1, 5, 11, 3, 9, EYE, True)
    g.put(11, 3, 5, 11, 3, 6, SHINE, True)
    return g


def megalodon():
    scars = lambda t, v, s, x, y, z: "#a9b4b8" if .25 < t < .45 and 0 < v < .5 and (z + y) % 9 == 0 and blotch(x, y, z, 7, 21) < .5 else None
    g = shark(104, "#39444c", "#55636c", "#e4e8e4", "#2f3940", cuts=(-18, 16), fat=1.2, skin=scars)
    # The open mouth with two rows of teeth.
    g.put(-10, -9, -50, 9, -5, -36, lambda x, y, z: "#6d1f26" if z < -38 else "#3d1016", part="c0")
    for z in range(-48, -26):
        low = -12 + max(0, (z + 38) // 4)
        g.put(-11, low, z, 10, -10, z, "#d5dad6", part="c0")
        g.put(-12, -11, z, 11, -9 if z < -36 else -6, z, "#c3cac8", part="c0") if z > -46 else None
    g.put(-9, -9, -47, 8, -9, -38, "#a83a42", part="c0")
    for x in range(-10, 10, 3):
        g.put(x, -6, -51, x + 1, -4, -51, "#ffffff", part="c0")
        g.put(x, -9, -48, x + 1, -7, -48, "#ffffff", part="c0")
    for z in range(-47, -36, 4):
        g.put(10, -6, z, 10, -5, z + 1, "#ffffff", True, "c0")
        g.put(10, -9, z + 1, 10, -8, z + 2, "#ffffff", True, "c0")
    for z in (-24, -21, -18, -15):
        g.put(14, -4, z, 15, 5, z, "#262f35", True)
    g.eyes(5, -41, 3, "#262f35")
    return g


def pletwal():
    def c(t, v, s, x, y, z):
        if t < .55 and v < -.3: return "#9fc1d6" if abs(x) % 3 else "#5d86a3"
        if v < -.5: return "#8fb4cb"
        spot = blotch(x, y, z, 9, 17)
        return "#3a6d92" if spot < .5 else "#4a80a6" if spot < .85 else "#6b9dbd"
    g = whale(132, [(0, 2), (.06, 6), (.2, 10), (.45, 12), (.75, 6), (1, 2)], [(0, -3), (.05, -9), (.2, -14), (.45, -12), (.75, -5), (1, -1.4)],
              [(0, 5), (.05, 10), (.2, 14), (.45, 13), (.75, 6), (1, 1.6)], c, (-24, 6, 36), (.02, .05, .12, .24), 1.45, "#2f5b7c")
    g.flat([(12, -32), (26, -14), (25, -9), (12, -22)], "#3a6d92", lambda out: -7 - (out - 12) * .45, 2)
    g.upright([(30, 6), (38, 12), (41, 5)], "#2f5b7c")
    g.put(-11, -3, -66, 10, -3, -40, "#2f5b7c", part="c0")
    g.put(-3, 9, -44, 2, 10, -38, "#2f5b7c", part="c0")
    g.eyes(-1, -42, 2, "#2f5b7c")
    return g


def lewiatan():
    g = Giant(200)
    g.chain((-66, -34, -2, 30, 64), swing=(.08, .16, .22, .26, .3, .34), lag=.85)
    deep, scale, light, gold = "#0f3a4a", "#176074", "#2b8f98", "#e6b64a"
    def c(t, v, s, x, y, z):
        if v < -.45: return "#d8c98e" if (z // 4) % 2 else "#bfae74"
        if z % 16 < 4 and .2 < v < .5: return GLOW
        return deep if v > .55 else scale if (z // 8 + (y + 40) // 6) % 2 else light if v < .1 else deep
    g.hull([(0, 7), (.04, 12), (.1, 17), (.17, 10), (.3, 12), (.55, 11), (.8, 7), (1, 2)], [(0, 1), (.04, -2), (.1, -9), (.17, -8), (.3, -12), (.55, -10), (.8, -6), (1, -2)],
           [(0, 8), (.04, 12), (.1, 15), (.17, 8), (.3, 11), (.55, 10), (.8, 6), (1, 1.6)], c, 2.5, 4)
    # Its head: a jaw, teeth, horns, eyes that glow.
    for z in range(-98, -74):
        wide = 7 + min(4, (z + 98) // 3)
        g.put(-wide, -9, z, wide - 1, -5, z, lambda x, y, z: scale if y > -9 else "#d8c98e", part="c0")
        g.put(-wide + 1, -4, z, wide - 2, -3, z, "#7a1f3a", part="c0")
        if z % 4 == 0 and z < -80:
            g.put(wide - 1, -4, z, wide - 1, -1, z + 1, "#fff8e0", True, "c0")
            g.put(wide + 1, -1, z + 2, wide + 1, 1, z + 3, "#fff8e0", True, "c0")
    for i in range(30):
        x, y = 8 + i // 4, 15 + round(9 * math.sin(i / 17))
        g.put(x, y, -84 + i, x + (2 if i < 20 else 1), y + (2 if i < 20 else 1), -84 + i, gold if i % 6 < 4 else "#b98326", True, "c0")
    side = max(x for (x, y, z) in g.parts["c0"] if y == 8 and z == -86)
    g.put(side, 5, -89, side + 1, 10, -83, "#0f3a4a", True, "c0")
    g.put(side + 1, 6, -88, side + 2, 9, -84, GLOW, True, "c0")
    g.put(side + 2, 6, -87, side + 3, 9, -86, EYE, True, "c0")
    g.put(-3, 9, -97, 2, 10, -92, "#0b2c38", part="c0")
    # The crest of golden spines and the fins at its neck.
    for z in range(-74, 92, 12):
        high = 11 * math.sin(math.pi * (z + 90) / 200) + 5
        g.upright([(z, 6), (z + 6, 10 + high), (z + 9, 9 + high), (z + 10, 6)], lambda a, b: gold if (a + b) % 5 else "#b98326", part=None)
    g.flat([(3, -62), (36, -44), (42, -30), (31, -31), (24, -20), (3, -38)], lambda out, z: gold if (out + z) % 8 == 0 else light, lambda out: 1 + out * .3, 2)
    g.upright([(78, 0), (92, 22), (104, 26), (98, 10), (101, 0), (98, -10), (104, -26), (92, -22)], lambda z, y: gold if abs(y) % 7 == 0 else light)
    return g


GIANTS = {"sum_olbrzym": sum_olbrzym, "tunczyk": tunczyk, "manta": manta, "rekin_mlot": rekin_mlot, "narwal": narwal, "orka": orka,
          "murena": murena, "rekin_zar": rekin_zar, "kalamarnica": kalamarnica, "megalodon": megalodon, "pletwal": pletwal, "lewiatan": lewiatan}


def plugs(giant):
    """When the body bends, a gap opens at the outside of every joint. Each part of the chain reaches a little into the one
    before it, one cube under the skin, so that there is flesh in the gap and not air."""
    for i, cut in enumerate(getattr(giant, "cuts", ())):
        front, back = giant.parts[f"c{i}"], giant.parts[f"c{i + 1}"]
        for z in range(cut - 6, cut):
            slab = {(x, y): colour for (x, y, zz), colour in front.items() if zz == z}
            for (x, y), colour in slab.items():
                if all((x + a, y + b) in slab for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                    # Only its shell: nobody ever sees the inside.
                    deep = all((x + a, y + b) in slab for a, b in ((3, 0), (-3, 0), (0, 3), (0, -3)))
                    if not deep or z == cut - 6:
                        back.setdefault((x, y, z), colour)


def split(giant):
    """A model holds 48 cubes in a row: a longer part becomes two that move as one."""
    for entry in giant.rig:
        cubes = giant.parts[entry["name"]]
        for i in range(3):
            low, high = min(p[i] for p in cubes), max(p[i] for p in cubes)
            if high - low >= 48:
                cut, more = (low + high) // 2, entry["name"] + "b"
                giant.rig.append({"name": more, "parent": entry["name"], "pivot": (0, 0, 0), "axis": "y", "swing": 0, "phase": 0})
                giant.parts[more] = {p: colour for p, colour in cubes.items() if p[i] > cut}
                giant.parts[entry["name"]] = cubes = {p: colour for p, colour in cubes.items() if p[i] <= cut}


def shadow(colour, rgb):
    r, g, b = rgb(colour)
    if colour in SHINING:
        return round(r * .75), round(g * .75), round(b * .75), 220
    light = (.3 * r + .59 * g + .11 * b) / 255
    return round(6 + 10 * light), round(20 + 18 * light), round(40 + 24 * light), 190


def build(g):
    from PIL import Image

    import lowisko

    palette = lowisko.Palette()
    table = {}
    for name, sculpt in GIANTS.items():
        giant = sculpt()
        plugs(giant)
        split(giant)
        parts, faces = [], 0
        names = [entry["name"] for entry in giant.rig]
        every = [p for cubes in giant.parts.values() for p in cubes]
        for entry in giant.rig:
            cubes = giant.parts[entry["name"]]
            at = [round((min(p[i] for p in cubes) + max(p[i] for p in cubes) + 1) / 2) for i in range(3)]
            moved = {tuple(p[i] - at[i] for i in range(3)): colour for p, colour in cubes.items()}
            assert all(-24 <= v <= 23 for p in moved for v in p), f"{name} {entry['name']} is too big for a model"
            shape = lowisko.model(moved, palette)
            shape["textures"]["p"] = f"mchosting:item/{FOLDER}/paleta_wielkie"
            faces += sum(len(e["faces"]) for e in shape["elements"])
            file = f"wielka_{name}_{entry['name']}"
            g.write_json(shape, "models", "item", FOLDER, file + ".json", compact=True)
            g.write_json({"parent": f"mchosting:item/{FOLDER}/{file}", "textures": {"p": f"mchosting:item/{FOLDER}/paleta_wielkie_cien"}},
                         "models", "item", FOLDER, file + "_cien.json", compact=True)
            for own in (file, file + "_cien"):
                g.write_json({"model": {"type": "minecraft:model", "model": f"mchosting:item/{FOLDER}/{own}"}}, "items", FOLDER, own + ".json", compact=True)
            parts.append({"name": entry["name"], "parent": names.index(entry["parent"]) if entry["parent"] else -1, "at": at,
                          "pivot": list(entry["pivot"]), "axis": entry["axis"], "swing": entry["swing"], "phase": round(entry["phase"], 3)})
        low, high = min(p[2] for p in every), max(p[2] for p in every) + 1
        table[name] = {"nose": low, "tail": high, "bottom": min(p[1] for p in every), "top": max(p[1] for p in every) + 1, "parts": parts}
        print(f"{name:12} {high - low:3} long  {len(parts)} parts  {faces:5} faces")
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
