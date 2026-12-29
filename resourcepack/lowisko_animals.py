"""Wielkie Łowisko: the animals that sail along on a boat, and what they drift on (Java: lowisko/Animal.java, Stray.java).

An animal is made of soft boxes: boxes whose edges are cut off, so that they look round from every side, and every one is still
only a few faces. Everything is counted in the 16 parts of a block; an animal looks to the north (-z), its paws are at y = 0 and
its middle is at x = 0. Head and tail are models of their own, which the plugin turns around their joints; there is also the
whole animal as one model for the windows. All of them share one picture of 16 by 16 colours.

The joints go into lowisko/src/main/resources/zwierzaki.json. Where the animals sit on the boats is in lowisko_trophies.py.

Run it alone (python3 resourcepack/lowisko_animals.py) to make only these files again.
"""
import json
import math
import os
import sys

import lowisko_boats as boats
import lowisko_boats_kit as kit
import lowisko_smooth as smooth
from lowisko_boats import lit

FOLDER = "lowisko"
TABLE = os.path.join("..", "lowisko", "src", "main", "resources", "zwierzaki.json")

INK, WHITE = "#1a1420", "#ffffff"


def turned(turn, v):
    """v after a turn around x, then y, then z."""
    return tuple(smooth.dot(row, v) for row in smooth.matrix(turn))


def plus(*all_):
    return tuple(sum(v) for v in zip(*all_))


def far(v, k):
    return tuple(p * k for p in v)


class Solid:
    """A box, maybe with its edges cut off, to ask what is inside of it."""

    def __init__(self, middle, size, cut=0.0, turn=(0, 0, 0)):
        self.middle, self.size, self.cut, self.rows = middle, size, cut, smooth.matrix(turn)

    def mirrored(self):
        out = Solid((-self.middle[0], *self.middle[1:]), self.size, self.cut)
        out.rows = tuple(tuple(-v if (i == 0) != (k == 0) else v for k, v in enumerate(row)) for i, row in enumerate(self.rows))
        return out

    def holds(self, p, spare=.03):
        d = smooth.less(p, self.middle)
        q = [abs(sum(self.rows[i][k] * d[i] for i in range(3))) for k in range(3)]
        return (all(a <= s - spare for a, s in zip(q, self.size)) and sum(q) <= sum(self.size) - self.cut * 2.4 - spare
                and all(q[i] + q[j] <= self.size[i] + self.size[j] - self.cut - spare for i, j in ((0, 1), (0, 2), (1, 2))))


# The corners of every side of a box, and where the side looks to.
FACES = {"west": ((0, 0, 0), (0, 1, 0), (0, 1, 1), (0, 0, 1)), "east": ((1, 0, 0), (1, 1, 0), (1, 1, 1), (1, 0, 1)),
         "down": ((0, 0, 0), (1, 0, 0), (1, 0, 1), (0, 0, 1)), "up": ((0, 1, 0), (1, 1, 0), (1, 1, 1), (0, 1, 1)),
         "north": ((0, 0, 0), (1, 0, 0), (1, 1, 0), (0, 1, 0)), "south": ((0, 0, 1), (1, 0, 1), (1, 1, 1), (0, 1, 1))}


def spots(slat, side, many=5):
    """Places all over a side of a box."""
    spin = smooth.matrix(slat.turn)
    a, b, _, d = [tuple(slat.high[k] if v else slat.low[k] for k, v in enumerate(corner)) for corner in FACES[side]]
    steps = [(i + .15) / (many - .7) for i in range(many)]
    for u in steps:
        for v in steps:
            p = tuple(a[k] + (b[k] - a[k]) * u + (d[k] - a[k]) * v - slat.about[k] for k in range(3))
            yield tuple(smooth.dot(spin[k], p) + slat.about[k] for k in range(3))


class On:
    def __init__(self, beast, part):
        self.beast, self.part = beast, part

    def slat(self, low, high, colour, turn=(0, 0, 0), sides=smooth.SIDES, about=None, mirror=False):
        self.beast.box(self.part, low, high, colour, turn, sides, about, mirror)


class Beast:
    """parts: name to the boxes that move together; joints: around which place each of them turns. low: what looks down and is not
    higher than this is never seen, because the animal stands on something."""

    def __init__(self, low=1.3):
        self.parts, self.joints, self.solids, self.low = {}, {}, {}, low

    def part(self, name, joint=(0, 0, 0)):
        self.parts[name], self.joints[name], self.solids[name] = [], joint, []
        return name

    def lay(self, part, slat, mirror=False, solid=False):
        self.parts[part] += [slat, slat.mirrored()] if mirror else [slat]
        if solid:
            middle = tuple((a + b) / 2 - o for a, b, o in zip(slat.low, slat.high, slat.about))
            self.full(part, Solid(plus(turned(slat.turn, middle), slat.about), tuple((b - a) / 2 for a, b in zip(slat.low, slat.high)), 0, slat.turn), mirror)

    def full(self, part, solid, mirror=False):
        self.solids[part] += [solid, solid.mirrored()] if mirror else [solid]

    def seen(self, slats, solids):
        """The same boxes without the sides that are inside of others, or under its paws."""
        out = []
        for slat in slats:
            sides, spin = [], smooth.matrix(slat.turn)
            for side in slat.sides:
                points = list(spots(slat, side))
                k = {"west": 0, "east": 0, "down": 1, "up": 1, "north": 2, "south": 2}[side]
                sign = 1 if side in ("east", "up", "south") else -1
                if spin[1][k] * sign < -.85 and max(p[1] for p in points) < self.low:
                    continue
                if not all(any(solid.holds(p) for solid in solids) for p in points):
                    sides.append(side)
            if sides:
                out.append(smooth.Slat(slat.low, slat.high, slat.colour, slat.turn, sides, slat.about))
        return out

    def face(self, part, middle, out, up, wide, high, colour, deep=.6, sides=("south",), mirror=False):
        """A flat piece whose middle is there, and which looks to out."""
        out = smooth.one(out)
        up = smooth.one(tuple(u - o * smooth.dot(up, out) for u, o in zip(up, out)))
        across = smooth.cross(up, out)
        self.lay(part, smooth.Slat((middle[0] - wide / 2, middle[1] - high / 2, middle[2] - deep), (middle[0] + wide / 2, middle[1] + high / 2, middle[2]),
                                   colour, smooth.degrees(across, up, out), sides, middle), mirror)

    def soft(self, part, middle, size, cut, tone, turn=(0, 0, 0), mirror=False, corners=True):
        """A box with its edges cut off. size: half of it to every side; cut: how much of the edges is away; tone: a colour, or
        tone(out, place): the colour of the side that looks there, both as in the box before it is turned."""
        paint = tone if callable(tone) else lambda out, place: tone
        self.full(part, Solid(middle, size, cut, turn), mirror)
        put = lambda v: plus(middle, turned(turn, v))
        way = lambda v: turned(turn, v)
        a = [s - cut for s in size]
        for k in range(3):  # the three boxes it is full of; each shows its two ends
            half = [size[i] if i == k else a[i] for i in range(3)]
            for sign in (1, -1):
                out = tuple(sign if i == k else 0 for i in range(3))
                i, j = (n for n in range(3) if n != k)
                up = tuple(1 if n == j else 0 for n in range(3))
                self.face(part, put(far(out, size[k])), way(out), way(up), half[i] * 2 + .02, half[j] * 2 + .02, paint(out, far(out, size[k])), min(1, size[k]), mirror=mirror)
        slope = cut * math.sqrt(2) + .06
        for k in range(3):  # the edges
            i, j = (n for n in range(3) if n != k)
            for p in (1, -1):
                for q in (1, -1):
                    out = tuple(p if n == i else q if n == j else 0 for n in range(3))
                    at = tuple(p * (size[n] - cut / 2) if n == i else q * (size[n] - cut / 2) if n == j else 0 for n in range(3))
                    up = tuple(1 if n == k else 0 for n in range(3))
                    self.face(part, put(at), way(out), way(up), slope, a[k] * 2 + .02, paint(smooth.one(out), at), .5, mirror=mirror)
        if corners:
            for p in (1, -1):
                for q in (1, -1):
                    for r in (1, -1):
                        # The three-sided end between three edges is laid out with strips, a little lower than the edges, so
                        # that what is too long about them is hidden.
                        signs = (p, q, r)
                        out, deep = smooth.one(signs), .16 if cut > .8 else .2
                        at = tuple(s * (v - cut * 2 / 3) - o * cut * deep for s, v, o in zip(signs, size, out))
                        up = smooth.one(tuple((n == 1) * q - o * q * out[1] for n, o in enumerate(out)))
                        tint = paint(out, at)
                        for low, high in ((-.41, -.1), (-.1, .3), (.3, .82)) if cut > .8 else ((-.41, .04), (.04, .82)):
                            half = (.86 - low) / math.sqrt(3)
                            self.face(part, put(plus(at, far(up, (low + high) / 2 * cut))), way(out), way(up), half * 2 * cut, (high - low) * cut + .02, tint, .4, mirror=mirror)

    def pad(self, part, middle, size, turn, wide, high, colour, mirror=False):
        """A flat piece on the front of a box."""
        self.face(part, plus(middle, turned(turn, (0, 0, -size[2] - .08))), turned(turn, (0, 0, -1)), turned(turn, (0, 1, 0)), wide, high, colour, .3, mirror=mirror)

    def round(self, part, a, b, radius, colour, ends=True):
        """A round stick from a to b."""
        axis = max(range(3), key=lambda k: abs(b[k] - a[k]))
        sides, caps = (("north", "south"), ("west", "east")) if axis == 0 else (("west", "east"), (("down", "up") if axis == 1 else ("north", "south")))
        for k in range(4):
            self.bar(part, a, b, radius * 2, radius * 2 * math.tan(math.pi / 8), colour, 45 * k, sides + (caps if ends else ()))

    def on(self, part):
        """The part as something that the helpers for boats can build on."""
        return On(self, part)

    def bar(self, part, a, b, wide, thick, colour, roll=0, sides=smooth.SIDES, over=0, mirror=False):
        self.lay(part, smooth.bar(a, b, wide, thick, colour, roll, sides, over), mirror, True)

    def box(self, part, low, high, colour, turn=(0, 0, 0), sides=smooth.SIDES, about=None, mirror=False):
        self.lay(part, smooth.Slat(low, high, colour, turn, sides, about), mirror, True)

    def eyes(self, part, at, out, wide, high, iris=None, up=(0, 1, 0), dark=INK):
        """Two big round eyes: dark, with some colour at the bottom and two lights."""
        out = smooth.one(out)
        up = smooth.one(tuple(u - o * smooth.dot(up, out) for u, o in zip(up, out)))
        across = smooth.cross(up, out)
        def put(x, y, w, h, colour, lift):
            sides = ("south", "up", "down", "east", "west") if colour == dark else ("south",)
            self.face(part, plus(at, far(across, x), far(up, y), far(out, lift)), out, up, w, h, colour, .6 + lift, sides, True)
        put(0, 0, wide, high * .72, dark, .12)
        put(0, 0, wide * .68, high, dark, .14)
        if iris:
            put(0, -high * .24, wide * .62, high * .3, iris, .18)
        put(-wide * .17, high * .2, wide * .36, high * .3, WHITE, .24)
        put(wide * .2, -high * .12, wide * .18, high * .15, WHITE, .24)


def by(base, belly=None, top=None, front=None, edge=.35):
    """The colour of a side by where it looks to."""
    def tone(out, place):
        if belly and out[1] < -edge:
            return belly
        if front and out[2] < -.8:
            return front
        if top and out[1] > .8:
            return top
        return base
    return tone


def coin(b, part, middle, z, radius):
    """A gold coin that shines; its front is at z."""
    kit.rod(b.on(part), 2, middle, z, z + .7, radius, "#e8a524", lit("#ffdf6e"), ("north",))
    kit.rod(b.on(part), 2, middle, z - .06, z + .3, radius * .68, "#e8a524", "#f2b234", ("north",))
    kit.rod(b.on(part), 2, middle, z - .12, z + .3, radius * .42, "#e8a524", lit("#ffdf6e"), ("north",))


# ---------------------------------------------------------------- the animals

def kotek():
    """A ginger kitten that sits, with a red scarf."""
    b = Beast()
    fur, light, dark, cream, pink = "#f59a3c", "#ffb35c", "#d9731e", "#fff1dc", "#ff9aa8"
    body = b.part("cialo")
    b.soft(body, (0, 3.6, 1.6), (2.7, 3.3, 2.6), 1.3, lambda o, p: cream if o[2] < -.6 and abs(p[0]) < 2 else fur, (-16, 0, 0))
    b.soft(body, (0, 2.1, 2.6), (3.3, 2.1, 2.7), 1.2, fur)
    b.soft(body, (2.7, 1.1, .4), (1.05, 1.1, 1.9), .6, by(fur, front=cream), mirror=True)  # the hind paws
    b.soft(body, (1.25, 1.9, -1.3), (.85, 1.9, .95), .5, lambda o, p: cream if p[1] < -.6 else fur, mirror=True)  # and those in front
    for i, z in enumerate((2.2, 3.6)):  # stripes on its back
        b.bar(body, (-1.5, 5.6 - i * 1.7, z + .95), (1.5, 5.6 - i * 1.7, z + .95), .8, .5, dark, 40)
    head = b.part("glowa", (0, 6.6, .4))
    b.soft(head, (0, 9.7, -.4), (4.3, 3.5, 3.5), 1.5, lambda o, p: light if o[1] > .8 else fur)
    b.soft(head, (0, 8.2, -3.5), (1.9, 1.25, .9), .55, cream)
    b.face(head, (0, 9.05, -4.45), (0, 0, -1), (0, 1, 0), 1.0, .65, pink, .5, ("south", "up", "down", "east", "west"))
    b.eyes(head, (2.2, 9.75, -3.9), (.12, 0, -1), 1.75, 2.3, "#56b84a")
    b.face(head, (3.35, 8.2, -3.72), (.5, 0, -1), (0, 1, 0), 1.0, .6, "#ff9f86", mirror=True)
    for x in (-1.3, 0, 1.3):
        b.bar(head, (x, 12.75, -3.0), (x * .8, 13.3, -.6), .7, .5, dark, sides=("up", "north", "east", "west"))
    b.box(head, (1.3, 10.9, -1.4), (4.6, 14.2, .6), {"": fur, "north": fur}, (0, 0, 32), about=(2.95, 12.55, -.4), mirror=True)
    b.box(head, (1.95, 11.6, -1.6), (3.95, 13.6, -.6), pink, (0, 0, 32), ("north",), (2.95, 12.6, -1), True)
    b.soft(body, (0, 6.4, -.1), (2.8, .75, 2.6), .5, "#e8383f")
    b.box(body, (-.9, 4.6, -3.0), (.9, 6.2, -2.4), "#e8383f", (12, 0, 45), about=(0, 5.6, -2.7))
    tail = b.part("ogon", (0, 1.2, 4.6))
    line = [(0, 1.2, 4.4), (1.6, 1.3, 6.4), (3.8, 2.2, 6.6), (4.7, 4.3, 5.8), (4.3, 6.2, 5.2)]
    for i, (p, q) in enumerate(zip(line, line[1:])):
        b.bar(tail, p, q, 1.7, 1.7, (fur, fur, dark, cream)[i], over=.45)
    return b


def piesek():
    """A golden puppy with floppy ears and the cap of a captain."""
    b = Beast()
    fur, light, ear, cream = "#f2b64e", "#ffd078", "#c47a2c", "#fff4de"
    body = b.part("cialo")
    b.soft(body, (0, 4.0, 1.4), (3.0, 3.6, 2.8), 1.4, lambda o, p: cream if o[2] < -.6 else fur, (-14, 0, 0))
    b.soft(body, (0, 2.2, 2.6), (3.6, 2.2, 2.9), 1.2, fur)
    b.soft(body, (3.0, 1.2, .2), (1.15, 1.2, 2.1), .6, by(fur, front=cream), mirror=True)
    b.soft(body, (1.45, 2.1, -1.6), (1.0, 2.1, 1.05), .55, lambda o, p: cream if p[1] < -.8 else fur, mirror=True)
    b.soft(body, (0, 7.0, -.2), (3.0, .7, 2.8), .5, "#2f7fe0")
    b.face(body, (0, 6.2, -3.15), (0, -.1, -1), (0, 1, 0), 1.5, 1.5, "#ffd24a", .6, ("south", "up", "down", "east", "west"))
    head = b.part("glowa", (0, 7.2, .3))
    b.soft(head, (0, 10.7, -.3), (4.4, 3.7, 3.7), 1.6, lambda o, p: light if o[1] > .8 else fur)
    b.soft(head, (0, 9.2, -4.2), (2.2, 1.6, 1.5), .75, cream)
    b.soft(head, (0, 10.35, -5.5), (1.0, .7, .55), .3, INK)
    b.box(head, (-.7, 7.1, -5.5), (.7, 8.0, -5.1), "#ff7a8c", (-10, 0, 0))  # its tongue
    b.eyes(head, (2.45, 11.1, -4.0), (.1, 0, -1), 1.8, 2.3, "#8a5220")
    b.face(head, (3.5, 9.4, -3.9), (.5, 0, -1), (0, 1, 0), 1.0, .6, "#ff9f86", mirror=True)
    b.soft(head, (4.9, 9.9, .2), (.8, 3.0, 1.7), .5, ear, (0, 0, 10), True)
    b.soft(head, (0, 14.6, .3), (3.9, .8, 3.6), .5, "#1f3a6e")  # the cap
    b.soft(head, (0, 16.0, .4), (4.6, 1.1, 4.3), .7, WHITE, (-4, 0, 0))
    b.box(head, (-2.7, 13.7, -5.4), (2.7, 14.3, -3.0), INK, (14, 0, 0))
    b.face(head, (0, 15.2, -3.9), (0, 0, -1), (0, 1, 0), 1.7, 1.7, "#ffd24a", .7, ("south", "up", "down", "east", "west"))
    tail = b.part("ogon", (0, 2.0, 5.2))
    line = [(0, 2.0, 5.0), (0, 3.6, 6.6), (0, 5.8, 6.9), (0, 7.4, 6.0)]
    for i, (p, q) in enumerate(zip(line, line[1:])):
        b.bar(tail, p, q, 1.9 - i * .15, 1.9 - i * .15, (fur, fur, cream)[i], over=.45)
    return b


def kapibara():
    """It lies there, calm as ever, with a mandarin on its head."""
    b = Beast()
    fur, light, dark, nose = "#a9713c", "#c08a50", "#7d4f28", "#5e3a20"
    body = b.part("cialo")
    b.soft(body, (0, 4.3, 3.2), (4.4, 3.8, 5.6), 2.0, lambda o, p: light if o[1] > .8 else dark if o[1] < -.5 else fur)
    b.soft(body, (3.3, 1.2, -1.6), (1.3, 1.2, 1.9), .6, dark, mirror=True)
    b.soft(body, (3.7, 1.3, 6.4), (1.4, 1.3, 2.0), .6, dark, mirror=True)
    head = b.part("glowa", (0, 6.6, -1.4))
    b.soft(head, (0, 8.7, -3.6), (3.2, 2.9, 4.0), 1.4, lambda o, p: light if o[1] > .8 else fur, (4, 0, 0))
    b.soft(head, (0, 7.9, -7.2), (2.8, 2.35, 1.5), .9, lambda o, p: nose if o[2] < -.8 or o[1] > .4 and o[2] < 0 else fur)
    for x in (.95,):
        b.face(head, (x, 9.0, -8.75), (0, .2, -1), (0, 1, 0), .7, .6, INK, .4, mirror=True)
    b.face(head, (0, 7.2, -8.72), (0, 0, -1), (0, 1, 0), 1.9, .3, INK, .4)
    b.eyes(head, (3.0, 9.8, -4.6), (1, .1, -.6), 1.6, 1.6)
    b.bar(head, (2.75, 10.75, -5.7), (3.2, 10.95, -3.6), .6, .6, dark, mirror=True)  # sleepy lids
    b.soft(head, (2.6, 11.7, -1.0), (.8, .95, .55), .4, dark, (0, -20, -14), True)
    b.soft(head, (0, 13.3, -3.4), (1.9, 1.7, 1.9), .95, lambda o, p: "#ffab3c" if o[1] > .3 else "#ff8c1a")  # the mandarin
    b.box(head, (-.2, 14.8, -3.6), (.2, 15.6, -3.2), "#6b4a1e")
    b.box(head, (.1, 15.0, -4.0), (2.2, 15.25, -2.8), "#4fb848", (0, 25, 14), about=(.1, 15.1, -3.4))
    tail = b.part("ogon", (0, 3.4, 8.6))
    b.soft(tail, (0, 3.6, 9.0), (.8, .7, .6), .35, dark)
    return b


def papuga():
    """A macaw: red, with wings that become yellow and blue, and a long tail."""
    b = Beast()
    red, light, yellow, blue, bone, foot = "#e5323a", "#ff5a4e", "#ffc832", "#2468d8", "#fff3dc", "#4a4654"
    body = b.part("cialo")
    b.soft(body, (0, 5.9, .9), (2.7, 4.3, 2.6), 1.4, lambda o, p: light if o[2] < -.6 else red, (-12, 0, 0))
    b.soft(body, (0, 2.8, 2.4), (2.0, 2.0, 2.0), .9, red, (-20, 0, 0))
    b.soft(body, (2.75, 7.6, 1.3), (.9, 2.3, 2.2), .6, red, (-14, 0, 4), True)  # the wings in three colours
    b.box(body, (2.3, 4.4, -.2), (3.7, 6.4, 3.6), yellow, (-14, 0, 4), mirror=True)
    b.box(body, (2.2, 1.9, .7), (3.6, 4.9, 4.2), blue, (-14, 0, 4), mirror=True)
    b.box(body, (2.1, .9, 2.4), (3.3, 2.6, 4.9), "#1c4fae", (-14, 0, 4), mirror=True)
    b.soft(body, (1.25, .45, -1.0), (.85, .45, 1.3), .25, foot, mirror=True)
    b.bar(body, (1.25, .5, -.3), (1.25, 2.6, .8), .8, .8, foot, mirror=True)
    head = b.part("glowa", (0, 9.6, .4))
    b.soft(head, (0, 12.3, -.1), (3.6, 3.3, 3.4), 1.5, lambda o, p: light if o[1] > .8 else red)
    kit.rod(b.on(head), 2, (1.85, 12.2), -3.7, -3.2, 1.9, bone, bone, ("north",), mirror=True)  # white around the eyes
    b.eyes(head, (2.1, 12.4, -3.74), (0, 0, -1), 1.6, 2.1, "#e08a1e")
    b.soft(head, (0, 12.0, -4.4), (1.35, 1.35, 1.7), .6, "#ffe2a8")  # the beak
    b.soft(head, (0, 10.8, -5.7), (1.0, 1.5, .9), .45, "#ffe2a8", (-14, 0, 0))
    b.box(head, (-.5, 8.7, -6.1), (.5, 9.9, -5.2), INK, (-14, 0, 0))
    b.soft(head, (0, 10.1, -4.2), (1.0, .8, 1.1), .4, INK)
    for i, (x, z) in enumerate(((0, -.6), (.8, .6), (-.8, .6), (0, 1.6))):  # a crest
        b.bar(head, (x, 15.2, z), (x * 1.5, 17.1 - i * .15, z + 1.9), .75, .7, (light, red, red, yellow)[i], over=.2)
    tail = b.part("ogon", (0, 2.6, 3.6))
    b.bar(tail, (0, 2.9, 3.0), (0, 1.0, 8.6), 1.6, .8, red, over=.3)
    b.bar(tail, (.9, 2.7, 3.0), (1.5, .8, 7.4), 1.1, .6, blue, over=.3, mirror=True)
    b.bar(tail, (0, 1.05, 8.2), (0, .55, 10.6), 1.2, .7, yellow, over=.2)
    return b


def foka():
    """A white pup with big black eyes and a blue scarf."""
    b = Beast()
    fur, shade, spot, scarf = "#f6f9fd", "#d8e2ee", "#aebccd", "#2f86e8"
    body = b.part("cialo")
    b.soft(body, (0, 3.5, 2.0), (4.2, 3.4, 4.2), 1.9, by(fur, shade))
    b.soft(body, (0, 2.6, 6.4), (2.9, 2.4, 2.9), 1.4, by(fur, shade), (8, 0, 0))
    for x, y, z, out in ((1.9, 6.85, 1.2, (.1, 1, 0)), (-1.2, 6.96, 3.2, (0, 1, 0)), (.6, 6.86, 4.6, (0, 1, .1)), (3.4, 5.7, 3.8, (1, 1, 0)), (-3.5, 5.6, 1.4, (-1, 1, 0)), (.3, 4.95, 6.6, (0, 1, .1))):
        b.face(body, (x, y, z), out, (0, 0, -1), 1.15, 1.0, spot, .3)
    b.soft(body, (4.4, 1.0, -.3), (2.2, .55, 1.35), .4, shade, (0, 28, -14), True)
    b.soft(body, (0, 5.4, -1.5), (3.4, .85, 3.0), .6, scarf, (18, 0, 0))
    b.box(body, (1.3, 2.5, -4.9), (2.9, 5.6, -4.1), scarf, (10, 0, 8))
    b.box(body, (1.25, 2.4, -4.95), (2.95, 3.1, -4.05), WHITE, (10, 0, 8), about=(2.1, 4.05, -4.5))
    head = b.part("glowa", (0, 6.0, -1.2))
    b.soft(head, (0, 9.1, -2.4), (4.3, 3.6, 3.7), 1.8, by(fur, shade))
    b.soft(head, (1.0, 7.8, -6.0), (1.25, 1.05, .8), .5, WHITE, mirror=True)
    b.soft(head, (0, 8.75, -6.45), (.8, .6, .55), .3, INK)
    b.eyes(head, (2.35, 9.35, -6.15), (.12, 0, -1), 2.0, 2.5)
    for x, z in ((.9, -2.6), (-1.1, -1.0), (.5, .1)):
        b.face(head, (x, 12.74, z), (0, 1, 0), (0, 0, -1), 1.0, .85, spot, .3)
    b.face(head, (3.6, 7.7, -5.72), (.5, 0, -1), (0, 1, 0), 1.0, .6, "#ffb3ad", mirror=True)
    tail = b.part("ogon", (0, 2.2, 8.6))
    b.soft(tail, (1.5, 2.3, 10.2), (1.1, .5, 1.9), .35, shade, (-12, 26, 0), True)
    return b


def lisek():
    """A fox of the volcano: the tip of its tail glows."""
    b = Beast()
    fur, light, dark, cream = "#e55a24", "#ff7c3a", "#33202c", "#fff0dc"
    body = b.part("cialo")
    b.soft(body, (0, 3.9, 1.5), (2.6, 3.4, 2.5), 1.25, lambda o, p: cream if o[2] < -.6 else fur, (-16, 0, 0))
    b.soft(body, (0, 2.1, 2.6), (3.2, 2.1, 2.6), 1.15, fur)
    b.soft(body, (2.65, 1.1, .3), (1.0, 1.1, 1.9), .55, by(fur, front=dark), mirror=True)
    b.soft(body, (1.25, 2.0, -1.4), (.8, 2.0, .9), .45, lambda o, p: dark if p[1] < 1.6 and abs(o[1]) < .9 or o[1] < 0 else fur, mirror=True)
    b.soft(body, (0, 5.9, -1.3), (2.5, 1.5, 1.7), .8, cream, (-14, 0, 0))  # its fluffy chest
    head = b.part("glowa", (0, 6.8, .3))
    b.soft(head, (0, 9.8, -.2), (4.2, 3.2, 3.3), 1.5, lambda o, p: light if o[1] > .8 else fur)
    b.soft(head, (3.3, 8.1, -1.7), (1.5, 1.2, 1.35), .6, cream, (0, 24, 24), True)  # cheeks
    b.soft(head, (0, 8.3, -3.9), (1.5, 1.15, 1.9), .6, lambda o, p: light if o[1] > .3 else cream)
    b.soft(head, (0, 8.8, -5.9), (.7, .55, .45), .25, INK)
    b.eyes(head, (2.2, 9.9, -3.62), (.12, 0, -1), 1.6, 2.1, "#ffb020")
    b.box(head, (1.2, 10.9, -1.2), (4.5, 14.2, .7), fur, (0, 0, 28), about=(2.85, 12.55, -.3), mirror=True)
    b.box(head, (1.8, 11.5, -1.4), (3.9, 13.6, -.4), cream, (0, 0, 28), ("north",), (2.85, 12.55, -1), True)
    b.box(head, (3.2, 12.9, -1.3), (4.6, 14.3, .8), dark, (0, 0, 28), about=(2.85, 12.55, -.3), mirror=True)
    tail = b.part("ogon", (0, 1.8, 4.6))
    b.soft(tail, (1.0, 2.4, 6.4), (1.5, 1.5, 2.2), .8, fur, (0, 34, 0))
    b.soft(tail, (3.4, 4.2, 7.4), (2.1, 2.7, 2.1), 1.1, fur, (0, 20, -14))
    b.soft(tail, (4.3, 7.6, 7.0), (1.75, 2.2, 1.75), .95, lit("#ff9a2e"), (0, 20, -6))
    b.soft(tail, (4.5, 10.0, 6.8), (1.0, 1.5, 1.0), .6, lit("#ffe06a"), (0, 45, 4))
    return b


def kruk():
    """A raven that has found a gold coin."""
    b = Beast()
    coat, light, dark, beak = "#3a3154", "#51467a", "#262038", "#5d5872"
    body = b.part("cialo")
    b.soft(body, (0, 5.0, 1.0), (2.9, 3.9, 3.0), 1.5, lambda o, p: light if o[2] < -.6 else coat, (-14, 0, 0))
    b.soft(body, (0, 6.9, -1.0), (2.4, 1.7, 1.6), .9, light, (-10, 0, 0))
    b.soft(body, (2.9, 5.0, 2.0), (.8, 3.1, 2.7), .6, dark, (-26, 0, 6), True)
    b.box(body, (2.5, 1.4, 3.2), (3.5, 3.9, 6.2), dark, (-26, 0, 6), mirror=True)
    b.soft(body, (1.3, .45, -1.1), (.85, .45, 1.35), .25, beak, mirror=True)
    b.bar(body, (1.3, .5, -.3), (1.3, 2.4, .7), .8, .8, beak, mirror=True)
    head = b.part("glowa", (0, 8.2, .2))
    b.soft(head, (0, 11.0, -.3), (3.7, 3.3, 3.4), 1.6, lambda o, p: light if o[1] > .8 else coat)
    b.eyes(head, (2.25, 11.4, -3.75), (.14, 0, -1), 1.7, 2.1, "#b07cff", dark="#120d1c")
    b.soft(head, (0, 10.6, -4.6), (1.1, .85, 2.0), .45, beak, (8, 0, 0))
    b.soft(head, (0, 10.0, -6.4), (.75, .8, .8), .35, beak, (22, 0, 0))
    b.box(head, (-.8, 9.4, -5.8), (.8, 9.95, -3.4), dark)
    coin(b, head, (0, 8.3), -7.0, 1.85)
    for i, x in enumerate((0, .9, -.9)):  # its hair stands up
        b.bar(head, (x, 13.9, .3 + i * .1), (x * 1.6, 15.7 - i * .2, 2.3), .8, .7, coat, over=.2)
    tail = b.part("ogon", (0, 2.6, 4.0))
    b.bar(tail, (0, 2.9, 3.4), (0, 1.4, 8.2), 2.2, .8, coat, over=.3)
    b.bar(tail, (1.0, 2.7, 3.4), (2.0, 1.2, 7.4), 1.5, .6, dark, over=.3, mirror=True)
    return b


def wydra():
    """An otter that stands upright and holds a golden shell."""
    b = Beast()
    fur, light, dark, cream, gold = "#8d5c37", "#a87146", "#5f3b22", "#f3dcb8", "#ffcf4a"
    body = b.part("cialo")
    b.soft(body, (0, 4.9, 1.0), (3.0, 4.7, 2.6), 1.4, lambda o, p: cream if o[2] < -.6 else fur)
    b.soft(body, (0, 2.6, 1.3), (3.5, 2.6, 3.0), 1.4, lambda o, p: cream if o[2] < -.8 else fur)
    b.soft(body, (2.1, .7, -1.8), (1.2, .7, 1.7), .4, dark, (0, -14, 0), True)
    b.bar(body, (2.9, 7.7, -.2), (3.2, 5.7, -2.2), 1.7, 1.7, fur, over=.4, mirror=True)
    b.bar(body, (3.2, 5.7, -2.2), (1.3, 5.2, -3.7), 1.6, 1.6, light, over=.5, mirror=True)
    for i, roll in enumerate((-52, -26, 0, 26, 52)):  # the shell
        b.box(body, (-.62, 4.0, -4.7 - .06 * (i % 2)), (.62, 7.4, -3.7), "#ffe48c" if i % 2 else gold, (0, 0, roll), about=(0, 4.2, -4.2))
    b.box(body, (-1.0, 3.5, -4.6), (1.0, 4.5, -3.8), "#e0a02c")
    head = b.part("glowa", (0, 9.2, .8))
    b.soft(head, (0, 12.0, .2), (3.9, 3.0, 3.5), 1.5, lambda o, p: light if o[1] > .8 else fur)
    b.soft(head, (0, 10.9, -3.2), (2.4, 1.5, 1.2), .75, cream)
    b.soft(head, (0, 12.0, -4.3), (.95, .65, .55), .3, INK)
    b.eyes(head, (2.3, 12.5, -3.28), (.14, 0, -1), 1.6, 2.0, "#7a4a22")
    b.face(head, (3.3, 10.9, -3.1), (.5, 0, -1), (0, 1, 0), 1.0, .6, "#ff9f86", mirror=True)
    b.soft(head, (3.4, 14.1, 1.0), (1.05, 1.05, .75), .45, dark, mirror=True)
    for y in (10.6, 11.3):
        b.bar(head, (2.2, y, -3.7), (3.9, y + (y - 11) * .7, -3.4), .16, .16, cream, mirror=True)
    tail = b.part("ogon", (0, 1.2, 4.0))
    b.bar(tail, (0, 1.4, 3.6), (-.6, 1.0, 7.4), 2.3, 1.7, fur, over=.3)
    b.bar(tail, (-.6, 1.0, 7.2), (-2.0, .8, 10.4), 1.6, 1.2, dark, over=.3)
    return b


def mis():
    """A cub of a polar bear in a scarf."""
    b = Beast()
    fur, shade, pink, red = "#f7faff", "#d5e0ee", "#ffb0ba", "#e0323c"
    body = b.part("cialo")
    b.soft(body, (0, 4.4, 1.6), (3.9, 4.2, 3.2), 1.8, by(fur, shade))
    b.soft(body, (2.6, 1.5, -1.6), (1.5, 1.5, 2.2), .75, fur, (0, -14, 0), True)
    b.pad(body, (2.6, 1.4, -1.6), (1.5, 1.5, 2.2), (0, -14, 0), 1.4, 1.1, pink, True)  # the soles of its paws
    b.soft(body, (3.6, 4.6, -.9), (1.2, 2.3, 1.3), .7, fur, (28, 0, 14), True)
    b.soft(body, (0, 7.5, .2), (3.6, 1.0, 3.2), .65, red)
    for x in (-2.2, 0, 2.2):
        b.face(body, (x, 7.5, -3.06), (0, 0, -1), (0, 1, 0), .8, 1.9, WHITE, .3)
    b.box(body, (1.2, 3.6, -3.5), (3.0, 7.3, -2.7), red, (-6, 0, 10))
    b.box(body, (1.15, 4.3, -3.56), (3.05, 5.1, -2.64), WHITE, (-6, 0, 10), about=(2.1, 5.45, -3.1))
    head = b.part("glowa", (0, 8.2, .6))
    b.soft(head, (0, 11.8, .1), (4.8, 3.9, 4.0), 1.9, by(fur, shade))
    b.soft(head, (0, 10.4, -4.2), (2.2, 1.6, 1.2), .8, "#e6eef8")
    b.soft(head, (0, 11.4, -5.4), (1.05, .75, .5), .3, INK)
    b.face(head, (0, 9.75, -5.46), (0, 0, -1), (0, 1, 0), 1.5, .28, "#5d5872", .3)
    b.eyes(head, (2.6, 12.0, -3.92), (.1, 0, -1), 1.6, 2.1, "#3b78c8")
    b.face(head, (3.7, 10.3, -3.78), (.45, 0, -1), (0, 1, 0), 1.1, .65, pink, mirror=True)
    b.soft(head, (3.6, 15.3, .4), (1.5, 1.5, .95), .7, fur, (0, 0, -12), True)
    b.face(head, (3.6, 15.3, -.57), (0, 0, -1), (.2, 1, 0), 1.5, 1.5, pink, .3, mirror=True)
    tail = b.part("ogon", (0, 2.6, 4.6))
    b.soft(tail, (0, 2.8, 5.2), (1.1, 1.0, .9), .5, fur)
    return b


def szop():
    """A raccoon that has polished a coin."""
    b = Beast()
    fur, light, dark, cream = "#878ea0", "#a3aabc", "#2b2836", "#f4f3f0"
    body = b.part("cialo")
    b.soft(body, (0, 4.0, 1.5), (3.1, 3.7, 2.8), 1.5, lambda o, p: light if o[2] < -.6 else fur, (-10, 0, 0))
    b.soft(body, (0, 2.2, 2.5), (3.6, 2.2, 2.9), 1.25, fur)
    b.soft(body, (2.9, 1.1, .1), (1.1, 1.1, 2.1), .55, by(fur, front=dark), mirror=True)
    b.bar(body, (3.0, 6.6, -.6), (2.9, 5.0, -2.7), 1.7, 1.7, fur, over=.4, mirror=True)
    b.soft(body, (2.35, 4.8, -4.1), (.85, .95, 1.5), .4, dark, (0, 14, 0), True)
    coin(b, body, (0, 4.8), -4.9, 2.0)
    head = b.part("glowa", (0, 7.2, .3))
    b.soft(head, (0, 10.3, -.2), (4.5, 3.5, 3.6), 1.6, lambda o, p: light if o[1] > .8 else fur)
    b.soft(head, (0, 8.6, -3.8), (1.8, 1.3, 1.5), .65, cream)
    b.soft(head, (0, 9.6, -5.2), (.85, .6, .5), .3, INK)
    b.face(head, (2.45, 10.2, -3.92), (.1, 0, -1), (.2, 1, 0), 3.5, 2.6, dark, .4, ("south", "up", "down", "east", "west"), True)  # the mask
    b.face(head, (2.5, 12.0, -3.86), (.08, 0, -1), (.2, 1, 0), 3.2, .9, cream, .4, ("south", "up", "down", "east", "west"), True)
    b.soft(head, (3.6, 8.5, -1.9), (1.3, 1.2, 1.4), .6, cream, mirror=True)
    b.eyes(head, (2.3, 10.2, -4.0), (.1, 0, -1), 1.55, 2.0, "#6fb7e8", dark="#0d0b12")
    b.soft(head, (3.3, 14.1, .2), (1.35, 1.45, .8), .55, fur, (0, 0, -14), True)
    b.face(head, (3.3, 14.1, -.62), (0, 0, -1), (.24, 1, 0), 1.6, 1.7, dark, .3, mirror=True)
    tail = b.part("ogon", (0, 1.9, 4.8))
    line = [(0, 1.9, 4.6), (1.2, 2.1, 6.4), (2.9, 2.6, 7.2), (4.4, 3.7, 7.0), (5.2, 5.2, 6.4), (5.4, 6.9, 5.9)]
    for i, (p, q) in enumerate(zip(line, line[1:])):
        b.round(tail, p, plus(q, far(smooth.less(q, p), .12)), (1.3, 1.6, 1.75, 1.65, 1.3)[i], dark if i % 2 else light)
    b.soft(tail, (5.5, 7.6, 5.8), (.95, .9, .95), .5, dark)
    return b


def pelikan():
    """A pelican with somebody's tail sticking out of its beak."""
    b = Beast()
    fur, shade, wing, beak, pouch, foot = "#fbfbf7", "#dfe3e6", "#5b6478", "#ff9a2e", "#ffc04d", "#f08020"
    body = b.part("cialo")
    b.soft(body, (0, 4.9, 2.0), (3.5, 3.7, 4.2), 1.9, by(fur, shade), (-8, 0, 0))
    b.soft(body, (3.5, 5.6, 2.4), (.85, 2.5, 3.5), .65, fur, (-16, 0, 6), True)
    b.box(body, (2.9, 2.7, 4.2), (4.0, 5.3, 8.0), wing, (-16, 0, 6), mirror=True)
    b.soft(body, (1.6, .45, -.6), (1.3, .45, 1.7), .25, foot, (0, -12, 0), True)
    b.bar(body, (1.6, .6, .6), (1.6, 2.2, 1.0), .8, .8, foot, mirror=True)
    b.soft(body, (0, 8.6, -1.2), (1.9, 2.6, 1.8), .9, fur, (-16, 0, 0))
    head = b.part("glowa", (0, 10.4, -1.4))
    b.soft(head, (0, 12.9, -1.6), (3.1, 2.8, 2.9), 1.35, by(fur, shade))
    b.eyes(head, (2.05, 13.3, -4.38), (.16, 0, -1), 1.45, 1.85, "#4a90d0")
    b.soft(head, (0, 12.1, -7.2), (1.7, .55, 4.3), .35, beak, (9, 0, 0))
    b.box(head, (-.6, 10.6, -12.2), (.6, 11.8, -11.0), "#e0641c", (9, 0, 0))
    b.soft(head, (0, 10.6, -6.6), (1.55, 1.6, 3.4), .9, pouch, (12, 0, 0))
    b.box(head, (-3.0, 10.7, -7.9), (-1.3, 11.6, -6.7), "#4aa8e0", (0, -10, 10))  # the tail of a fish
    b.box(head, (-4.6, 10.9, -7.55), (-2.8, 12.5, -7.05), "#2f86c8", (0, -10, 38))
    b.box(head, (-4.4, 9.5, -7.55), (-2.8, 11.1, -7.05), "#2f86c8", (0, -10, -28))
    for i, x in enumerate((0, .8, -.8)):
        b.bar(head, (x, 15.2, -.4 + i * .1), (x * 1.6, 16.5 - i * .15, 1.6), .7, .6, shade, over=.2)
    tail = b.part("ogon", (0, 4.6, 5.8))
    b.bar(tail, (0, 4.8, 5.4), (0, 4.0, 8.4), 2.8, .9, fur, over=.2)
    b.bar(tail, (0, 4.1, 8.2), (0, 3.6, 9.6), 2.0, .7, wing, over=.1)
    return b


ANIMALS = {"kotek": kotek, "papuga": papuga, "foka": foka, "lisek": lisek, "kruk": kruk, "wydra": wydra, "kapibara": kapibara, "mis": mis, "szop": szop,
           "pelikan": pelikan, "piesek": piesek}


# ---------------------------------------------------------------- what they drift on; the water is at y = 0

WOOD, PLANK, HOOP = ("#a8703c", "#94602f", "#b57b45", "#9c6733"), "#c08a52", "#5b6070"


def beczka():
    """A barrel that lies on the water."""
    b = Beast(low=-9)
    p = b.on(b.part("c"))
    for low, high, radius in ((-9.6, -5.4, 5.7), (-5.6, 5.6, 6.6), (5.4, 9.6, 5.7)):
        kit.rod(p, 2, (0, 1.6), low, high, radius, WOOD, "#8a5a2c", ("north",) if low < -6 else ("south",) if low > 0 else ("north", "south"))
    for z in (-8.4, -4.6, 3.6, 7.4):
        kit.rod(p, 2, (0, 1.6), z, z + 1, 6.05 if abs(z + .5) > 6 else 6.95, HOOP, HOOP, ("north", "south"))
    b.box("c", (-1.0, 3.4, -9.9), (1.0, 5.4, -9.4), "#5c3a1c", sides=("north", "up", "down", "east", "west"))
    return b, 8.1


def balia():
    """A tub full of warm water."""
    b = Beast(low=-9)
    p = b.on(b.part("c"))
    kit.rod(p, 1, (0, 0), -4, 1.6, 9.9, WOOD, lit("#7fdcf2"), ("up",))
    kit.ring(p, 1, (0, 0), -4, 5.2, 10.4, 1.5, PLANK, ("up", "north", "south"))
    kit.ring(p, 1, (0, 0), 2.4, 3.5, 11.0, .7, HOOP, ("up", "down", "south"))
    for x, z in ((6.4, -5.2), (-6.8, 3.4), (5.6, 5.8)):  # foam
        b.soft("c", (x, 1.9, z), (1.2, .7, 1.2), .5, WHITE)
    b.box("c", (-11.8, 3.6, -1.6), (-9.9, 7.2, 1.6), "#8a5a2c")  # a handle
    b.box("c", (9.9, 3.6, -1.6), (11.8, 7.2, 1.6), "#8a5a2c")
    return b, .2


def kra():
    """A floe of ice."""
    b = Beast(low=-9)
    b.part("c")
    ice, snow, deep = "#bfe6f7", "#f4fbff", "#7fc4e6"
    shade = {"": ice, "up": snow, "down": deep}
    for x, z, a, d, turn, high in ((0, 0, 9.4, 7.0, 0, 2.4), (-2, 1.0, 7.0, 9.6, 24, 2.1), (3.4, -1.6, 7.0, 7.2, -31, 1.9), (-5.2, -3.2, 5.0, 4.4, 45, 1.5)):
        b.box("c", (x - a, -3.4, z - d), (x + a, high, z + d), shade, (0, turn, 0))
    b.soft("c", (7.0, 3.3, 4.2), (2.4, 2.0, 2.0), 1.0, snow, (0, 20, 0))
    b.box("c", (-9.6, 1.0, 3.4), (-7.0, 6.2, 5.6), ice, (12, 30, 14))
    return b, 2.4


def skrzynia():
    """A crate that has fallen from a ship."""
    b = Beast(low=-9)
    b.part("c")
    b.box("c", (-7.2, -6, -7.2), (7.2, 6.4, 7.2), {"": "#a8703c", "up": "#b98049"}, sides=("up", "north", "south", "east", "west"))
    for x in (-6.9, 6.9):
        for z in (-6.9, 6.9):
            b.box("c", (x - 1.1, -6, z - 1.1), (x + 1.1, 7.0, z + 1.1), PLANK, sides=("up", "north", "south", "east", "west"))
    for sign in (1, -1):
        b.box("c", (-8.0, 5.0, sign * 6.9 - 1.0), (8.0, 7.0, sign * 6.9 + 1.0), PLANK)
        b.box("c", (sign * 6.9 - 1.0, 5.0, -8.0), (sign * 6.9 + 1.0, 7.0, 8.0), PLANK)
        b.bar("c", (-6.2, -5, sign * 7.3), (6.2, 5.2, sign * 7.3), .7, 1.8, "#8a5a2c")
        b.bar("c", (sign * 7.3, -5, -6.2), (sign * 7.3, 5.2, 6.2), .7, 1.8, "#8a5a2c")
    b.box("c", (-6.2, 5.2, -6.2), (6.2, 7.0, 6.2), "#b98049", sides=("up",))
    return b, 7.0


def boja():
    """A buoy, red and white, with a lamp."""
    b = Beast(low=-9)
    p = b.on(b.part("c"))
    red, white = "#e8433a", "#f5f5f2"
    kit.rod(p, 1, (0, 0), -4, 2.4, 8.4, (red, white), red)
    kit.rod(p, 1, (0, 0), 2.4, 4.0, 7.0, red, "#c93329")
    kit.rod(p, 1, (0, 0), 4.0, 7.4, 5.4, white, "#e2e2de")
    kit.ring(p, 1, (0, 0), 1.0, 2.0, 8.7, .9, "#5b6070", ("up", "down", "south"))
    b.bar("c", (0, 7, 5.2), (0, 13.5, 6.6), .9, .9, "#5b6070")
    b.soft("c", (0, 14.6, 6.8), (1.2, 1.4, 1.2), .5, lit("#ffe06a"))
    return b, 7.4


def kolo():
    """A life belt."""
    b = Beast(low=-9)
    p = b.on(b.part("c"))
    red, white = "#e8433a", "#f8f8f5"
    for low, high, radius, wide in ((-2.0, 2.4, 7.6, 2.6), (-1.2, 1.6, 7.6, 4.4)):
        around(p, low, high, radius, wide, (red, white))
    return b, -1.0


def around(part, low, high, radius, wide, colours):
    """A ring that lies on the water, in two colours by turns."""
    half = (radius + wide / 2) * math.tan(math.pi / 8)
    for k in range(8):
        lift = .1 * (k % 2)  # so that the colours do not lie in one plane
        part.slat((-half, low, radius - wide / 2 - lift), (half, high + lift, radius + wide / 2 + lift), colours[k % 2], (0, 45 * k, 0), ("up", "north", "south"), (0, 0, 0))


FLOATS = {"beczka": beczka, "balia": balia, "kra": kra, "skrzynia": skrzynia, "boja": boja, "kolo": kolo}

# What the animals of the sea sit on.
DRIFTS = {"piesek": "beczka", "kapibara": "balia", "mis": "kra", "szop": "skrzynia", "pelikan": "boja", "wydra": "kolo"}


def look(name):
    """From where one sees it in the windows."""
    return {"kapibara": (14, 128), "foka": (16, 134), "pelikan": (12, 130)}.get(name, (13, 150))


def boxes(slats, joint):
    """What is written into a file; the joint is in the middle of it."""
    out = []
    for slat in slats:
        box = smooth.element(slat, boats.face, 1, tuple(8 - v for v in joint))
        if any(slat.tone(side) in boats.GLOW for side in slat.sides):
            box["light_emission"] = 15
        out.append(smooth.within(box))
    return out


def build(g):
    from PIL import Image

    boats.cells.clear()
    picture = f"mchosting:item/{FOLDER}/zwierzaki"

    def write(name, elements):
        g.write_json({"textures": {"p": picture, "particle": picture}, "elements": elements}, "models", "item", FOLDER, name + ".json", compact=True)
        g.write_json({"model": {"type": "minecraft:model", "model": f"mchosting:item/{FOLDER}/{name}"}}, "items", FOLDER, name + ".json", compact=True)

    table = {}
    for name, make in ANIMALS.items():
        beast = make()
        moving = 0
        for part, slats in beast.parts.items():
            slats = beast.seen(slats, beast.solids[part])
            moving += sum(len(slat.sides) for slat in slats)
            write(f"zwierz_{name}_{part}", boxes(slats, beast.joints[part]))
        # As one model it stands on the lower edge of its file.
        everything = beast.seen([slat for slats in beast.parts.values() for slat in slats], [solid for solids in beast.solids.values() for solid in solids])
        whole = boxes(everything, (0, 8, 0))
        write(f"zwierz_{name}", whole)
        table[name] = {part: list(joint) for part, joint in beast.joints.items()} | {"czubek": round(max(box["to"][1] for box in whole), 1)}
        print(f"{name:12} {moving:5} faces in {len(beast.parts)} parts, {sum(len(slat.sides) for slat in everything):4} as one")
    seats = {}
    for name, make in FLOATS.items():
        thing, seats[name] = make()
        slats = thing.seen(thing.parts["c"], thing.solids["c"])
        write(f"plywak_{name}", boxes(slats, (0, 0, 0)))
        print(f"{name:12} {sum(len(slat.sides) for slat in slats):5} faces")
    for name, floats in DRIFTS.items():
        table[name] |= {"plywa": floats, "siedzi": seats[floats]}
    print(len(boats.cells), "colours of 256")
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    for colour, i in boats.cells.items():
        image.putpixel((i % 16, i // 16), (*boats.rgb(colour), 255))
    g.save(image, "textures", "item", FOLDER, "zwierzaki.png")
    with open(os.path.join(os.path.dirname(os.path.abspath(__file__)), TABLE), "w", encoding="utf-8") as file:
        file.write("{\n" + ",\n".join(f'  "{name}": {json.dumps(row)}' for name, row in table.items()) + "\n}\n")


if __name__ == "__main__":
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import generator

    build(generator)
