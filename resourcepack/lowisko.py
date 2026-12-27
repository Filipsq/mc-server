"""Wielkie Łowisko: the fish of all islands and the bar of a fight.

A fish is sculpted out of small cubes by a rule that says which colour is where, and cubes of one colour are joined into
bigger boxes. Its nose looks north (-z). It has two models, "cialo" and "ogon", so that the game can wag the tail. The
fish of one island share one picture of 16 by 16 pixels, every pixel is a colour: the big picture of all items is almost
full. A mutation is the same fish with other colours, so it only brings another such picture.

A colour is "#rrggbb". With "~120" behind it one can look through the cube (0 is nothing, 255 is solid), and with "*15"
behind that it shines in the dark (1 to 15).

The first eight fish of Port Latarnia are here and the other sixteen in lowisko_fish.py; every other island has its own
file, lowisko_fish_<island>.py. The joint of every fish is also written to lowisko_ryby.json, which FishTest compares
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
    def c(t, up, side, x, y, z):
        if up > .55: return "#4f6f86" if (z + x) % 3 else "#5d8199"
        if up < -.55: return "#f1f5f2"
        return ("#c9d6dc", "#b7c8d0", "#dde7ea")[int(noise(0, y, z) * 3)]
    f.torso(18, 10, 5, .38, c, .7)
    red = lambda z, y: "#d9482f" if (z + y) % 2 else "#ec6a45"
    f.plate(lambda z, y: 3 <= y <= 7 - (z + 2) // 2 and -2 <= z <= 4, "#8a5a50")
    f.plate(lambda z, y: -7 <= y <= -3 and 2 <= z <= 6 and y >= -7 + (z - 2) // 2, red)
    f.plate(lambda z, y: -7 <= y <= -4 and -3 <= z <= 0, red)
    f.side_fins(-2, -3, 4, "#ec6a45", 2)
    f.fork(7, 5, red)
    f.eyes(1, -7, 2, "#ffb03a")
    return f


def okon():
    f = Fish(8)
    def c(t, up, side, x, y, z):
        stripe = z % 4 < 2 and up > -.35 and t > .25
        if up < -.55: return "#f3e6b8"
        if stripe: return "#2f4a2b"
        return ("#8fae3e", "#9dbb48", "#83a038")[int(noise(0, y, z, 2) * 3)] if up < .6 else "#5f7f30"
    f.torso(18, 12, 6, .36, c, .75)
    fin = lambda z, y: "#e2552b" if (z + y) % 2 else "#f2753a"
    f.plate(lambda z, y: 4 <= y <= (9 if z % 2 else 8) - max(0, z) // 2 and -4 <= z <= 1, "#56652f")
    f.plate(lambda z, y: 3 <= y <= 6 and 3 <= z <= 6, "#56652f")
    f.plate(lambda z, y: -8 <= y <= -3 and 2 <= z <= 5 and y >= -8 + (z - 2), fin)
    f.plate(lambda z, y: -8 <= y <= -4 and -4 <= z <= -2, fin)
    f.side_fins(-1, -3, 4, "#f2753a", 2)
    f.fork(6, 5, fin, .4)
    f.eyes(1, -7, 2, "#ffd25e")
    return f


def sledz():
    f = Fish(9)
    def c(t, up, side, x, y, z):
        if up > .45: return "#1f4e74" if noise(x, y, z, 3) < .5 else "#2a6190"
        if up > .15: return "#53b7c9"
        if up < -.6: return "#ffffff"
        return "#cfe0ea" if (y + z) % 3 else "#b4cbd9"
    f.torso(20, 8, 5, .42, c, .6)
    for p in f.body:  # the edge of its gill cover
        if p[2] == -5 and -2 <= p[1] <= 1:
            f.body[p] = "#7f9fb3"
    f.plate(lambda z, y: 2 <= y <= 6 - max(0, z) and -2 <= z <= 3, lambda z, y: "#2f5d80" if z % 2 else "#3c6d90")
    f.plate(lambda z, y: -5 <= y <= -2 and 4 <= z <= 6 and y >= -5 + (z - 4), "#a9bfcc")
    f.plate(lambda z, y: -5 <= y <= -3 and -1 <= z <= 0, "#a9bfcc")
    f.side_fins(-1, -4, 4, "#a9bfcc", 2)
    f.fork(7, 5, lambda z, y: "#3c6d90" if (z + y) % 2 else "#4a80a6", .75)
    f.eyes(0, -8, 2, "#ffe08a")
    return f


def pstrag():
    f = Fish(9)
    def c(t, up, side, x, y, z):
        if up > -.1 and t > .2 and noise(x // 1, y, z, 5) < .16: return "#2b3327"
        if up > .5: return "#6f9a4b"
        if up > .12: return "#a9c36a"
        if up > -.28: return ("#ff7d9c", "#ff97a8", "#f56a8f")[z % 3]
        return "#f6efe0" if up < -.6 else "#e6dcc0"
    f.torso(22, 9, 6, .4, c, .6)
    f.plate(lambda z, y: 3 <= y <= 7 - max(0, z) and -3 <= z <= 3, lambda z, y: "#3a4a2a" if (z * 2 + y) % 4 == 0 else "#86a552")
    f.plate(lambda z, y: 2 <= y <= 4 and 7 <= z <= 8, "#ff8a5c")
    f.plate(lambda z, y: -6 <= y <= -3 and 4 <= z <= 7 and y >= -6 + (z - 4), "#ff8a6e")
    f.plate(lambda z, y: -6 <= y <= -3 and -3 <= z <= 0, "#ff8a6e")
    f.side_fins(-2, -5, 4, "#ff8a6e", 2)
    f.fork(6, 5, lambda z, y: "#3a4a2a" if (z * 2 + y) % 5 == 0 else "#a5b85e", .35)
    f.eyes(1, -10, 2, "#ffe08a")
    return f


def najezka():
    f = Fish(6)
    def c(t, up, side, x, y, z):
        if up < -.25: return "#fff6df"
        if noise(x // 2, y // 2, z // 2, 8) < .22: return "#8a4b1c"
        return "#ffb52e" if up < .45 else "#e8922a"
    f.torso(14, 14, 13, .48, c, .5, .15)
    skin = dict(f.body)
    for (x, y, z) in skin:
        out = max(abs(x + .5) / 6.5, abs(y + .5) / 7, abs(z) / 7)
        if (x * 3 + y * 5 + z * 7) % 11 == 0 and z > -5:
            n = max(1e-6, math.sqrt((x + .5) ** 2 + (y + .5) ** 2 + z * z))
            p = (round(x + (x + .5) / n * 1.6), round(y + (y + .5) / n * 1.6), round(z + z / n * 1.6))
            if p not in skin and out > .5:
                f.body[p] = "#fff2c4"
    f.side_fins(-1, -1, 4, "#ff8a3c", 3)
    f.plate(lambda z, y: -2 <= y <= 1 and 6 <= z <= 10 and abs(y + .5) <= 1 + (z - 6) * .6, "#ff8a3c", f.tail)
    f.eyes(2, -6, 3)
    f.put(-2, -2, -8, 1, -1, -7, "#ff9e7a")
    return f


def miecznik():
    f = Fish(10)
    def c(t, up, side, x, y, z):
        if up > .35: return "#22356e" if noise(x, y, z, 9) < .6 else "#2c4386"
        if up > .05: return "#3f62b8"
        if z % 5 == 0 and up > -.4: return "#6f93dd"
        return "#dbe6f5" if up > -.6 else "#f7fbff"
    f.torso(22, 9, 6, .34, c, .55)
    f.put(-1, 0, -22, 0, 0, -11, lambda x, y, z: "#aab8d6" if z % 2 else "#8fa0c6")
    f.plate(lambda z, y: 3 <= y <= 12 - abs(z + 3) * 1.2 - (2 if z > 1 else 0) and -6 <= z <= 6, lambda z, y: "#5b7fe0" if (z + y) % 3 == 0 else "#33509f")
    f.plate(lambda z, y: -8 <= y <= -3 and 4 <= z <= 6 and y >= -8 + (z - 4) * 2, "#33509f")
    f.side_fins(-2, -5, 5, "#33509f", 4)
    f.fork(8, 9, lambda z, y: "#2c4386" if (z + y) % 2 else "#3a57a8", .9)
    f.eyes(0, -9, 2, "#f0c14a")
    return f


def karp():
    f = Fish(8)
    def c(t, up, side, x, y, z):
        if noise(x, y // 2, z // 2, 11) < .13: return "#eaffff"
        if up > .5: return "#7a5cf0" if (x + z) % 2 else "#8f7bff"
        if up < -.55: return "#c9fbff"
        return ("#2fb7e8", "#45c9f2", "#6ff0ff")[int(noise(0, y, z, 12) * 3)]
    f.torso(18, 13, 8, .4, c, .65)
    gem = lambda z, y: "#cdbcff" if (z + y) % 3 == 0 else "#8f7bff"
    f.plate(lambda z, y: 4 <= y <= 11 - abs(z) - (1 if z % 2 else 0) and -5 <= z <= 6, gem)
    f.plate(lambda z, y: -10 <= y <= -4 and 2 <= z <= 6 and y >= -10 + (z - 2), gem)
    f.side_fins(-2, -4, 6, "#b9a6ff", 4)
    for x, y, z, h in ((-3, 5, -3, 3), (2, 5, 1, 4), (-3, 4, 4, 3), (1, 6, -5, 2)):
        f.put(x, y, z, x, y + h, z, "#eaffff")
    f.fork(9, 8, gem, .6)
    f.eyes(1, -7, 2, "#ffffff")
    f.put(-4, -3, -8, -4, -3, -8, "#ffd2f4")
    f.put(3, -3, -8, 3, -3, -8, "#ffd2f4")
    return f


def plaszczka():
    f = Fish(9)
    stars = {(5, -3), (-6, 1), (9, 2), (-11, 3), (2, 5), (-3, -6), (12, 5), (-8, -2), (6, 6), (-1, 0)}
    for x in range(-18, 18):
        for z in range(-12, 11):
            a, b = abs(x + .5), z
            front = -11 + a * .62
            back = 9 - a * .28 - (2.4 if a > 12 else 0)
            if front <= b <= back and a <= 17:
                thick = 3 if a < 4 else 2 if a < 9 else 1
                bend = int((a / 7.5) ** 2 * .9)
                for y in range(-thick + 1 if a < 9 else 0, thick):
                    edge = b < front + 1.4 or b > back - 1.4
                    glow = (x, z) in stars or (x - 1, z) in stars
                    top = "#ffe9a8" if glow else "#ff7ad9" if edge else (
                        "#3a2a86" if noise(x // 2, 0, z // 2, 14) < .5 else "#4a35a6") if a > 4 else "#5b46c4"
                    f.body[x, y + bend, z] = top if y > 0 or a >= 9 else "#d9ccff"
    for z in range(9, 23):
        f.tail[-1, 0, z] = f.tail[0, 0, z] = "#ff7ad9" if z % 3 == 0 else "#5b46c4"
    f.plate(lambda z, y: 23 <= z + 3 <= 26 and abs(y) <= 26 - z - 3 + 1, "#ffe9a8", f.tail)
    for side in (-1, 1):
        x = -4 if side < 0 else 2
        f.put(x, 3, -7, x + 1, 4, -6, "#5b46c4")
        f.put(x - (side < 0), 3, -7, x + 1 + (side > 0), 3, -7, EYE)
        f.body[x, 4, -8] = f.body[x + 1, 4, -8] = "#ffe9a8"
        f.put(x, 0, -13, x + 1, 1, -11, "#ff7ad9")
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


def icons(g, species, large, picture):
    """The pictures of a fish for the windows, plain, in every mutation and as a dark shadow: ikona_ for a slot, and duza_
    for its own page of the klaser. The small one needs no models of its own, because how it is shown in a window is written
    in the models that swim; the large one inherits their shape."""
    parts, looks = ("cialo", "ogon"), {None: picture} | {m: f"{picture}_{m}" for m in MUTATIONS}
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
    item(f"cien_{species}", [f"cien_{species}_{part}" for part in parts])
    item(f"duzy_cien_{species}", [f"duzy_cien_{species}_{part}" for part in parts], oversized_in_gui=True)


def page(g, name, fish, table):
    """All fish of one island with the pictures that hold their colours."""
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
        # In a slot there is room for the gems of the klaser below the fish; the large one is lower than its slot.
        small, large = shown(sculptures.values(), 15.6, 13.2, 1.3), shown(sculptures.values(), 40, 27, -8.5)
        icons(g, species, large, picture)
        for part, sculpture in sculptures.items():
            sculpture["display"] = small
            file = f"{species}_{part}"
            table[species]["faces"] += sum(len(e["faces"]) for e in sculpture["elements"])
            g.write_json(sculpture, "models", "item", FOLDER, file + ".json", compact=True)
            for mutation in (None, *MUTATIONS):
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
    for mutation in (None, *MUTATIONS):
        image = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
        for colour, i in palette.cells.items():
            image.putpixel((i % 16, i // 16), recolour(colour, mutation))
        g.save(image, "textures", "item", FOLDER, picture + (f"_{mutation}" if mutation else "") + ".png")


# What a rare fish brings out of the water with it (Java: Fanfare.java): the light and the deep tone of every rarity.
LIGHTS = {"epicka": ("#e3c2ff", "#b45cff"), "legendarna": ("#fff0b0", "#ffb51f"), "mityczna": ("#ffc9da", "#ff4f86")}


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
    # FishTest compares the joints with Species.java.
    g.write_json(table, "lowisko_ryby.json", base=os.path.dirname(os.path.abspath(__file__)))
    shadow(g)
    lights(g)
    bar(g, Image, ImageDraw)


if __name__ == "__main__":
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import generator

    build(generator)
