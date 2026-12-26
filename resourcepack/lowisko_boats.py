"""Wielkie Łowisko: the boats and what the shipwright fits to them (Java: lowisko/Boats.java).

Everything is sculpted out of small cubes like the fish in lowisko.py and painted with one palette of 16 by 16 colours: the
big picture of all items is almost full. A boat has its own size of cube, so that the big ones are really big.

The bow looks to -z, x grows to the right of who looks ahead, and y is 0 at the water. A boat is one model for everything
that stands still and one for every part that moves, whose middle is the point it turns around. What the shipwright fits
belongs to the still model: the item asks the numbers in custom_model_data how far each upgrade is.

Seats, sizes and joints go to lowisko/src/main/resources/lodki.json, from where the game reads them (BoatLook.java).

Run it alone (python3 resourcepack/lowisko_boats.py) to make only these files again.
"""
import math
import os
import sys

from lowisko import SIDES, boxes, noise, rgb

FOLDER = "lowisko"
HERE = os.path.dirname(os.path.abspath(__file__))
UPGRADES = ("naped", "ladownia", "latarnia", "echosonda", "wyciagarka")
GLOW = set()
cells = {}


def lit(colour):
    """This colour shines by itself, also at night."""
    GLOW.add(colour)
    return colour


def shade(colour, by):
    r, g, b = rgb(colour)
    return "#%02x%02x%02x" % tuple(max(0, min(255, round(v * by))) for v in (r, g, b)) + colour[7:]


def tones(colour, *by):
    return [shade(colour, k) for k in by]


def planks(shades, long=8, seed=0, along=2):
    """Rows of planks: every plank has one tone."""
    def paint(x, y, z):
        p = [x, y, z]
        run = p[along]
        p[along] = 0
        row = p[0] * 3 + p[1] * 7 + p[2] * 5
        return shades[int(noise(row, (run + row * 3) // long, 0, seed) * len(shades))]
    return paint


class Part:
    """Cubes that move together. Places are counted from the middle of the boat at the water, in its cubes."""

    def __init__(self, name, joint=(0, 0, 0), motion="STILL"):
        self.name, self.joint, self.motion, self.cubes = name, joint, motion, {}

    def put(self, x1, y1, z1, x2, y2, z2, colour):
        for x in range(x1, x2 + 1):
            for y in range(y1, y2 + 1):
                for z in range(z1, z2 + 1):
                    self.cubes[x, y, z] = colour(x, y, z) if callable(colour) else colour

    def both(self, x1, y1, z1, x2, y2, z2, colour):
        """The same on both sides."""
        self.put(x1, y1, z1, x2, y2, z2, colour)
        self.put(-1 - x2, y1, z1, -1 - x1, y2, z2, colour)

    def tube(self, axis, middle, low, high, radius, colour, hollow=0):
        """A round thing along an axis; the colour may ask for the angle and the place along it."""
        others = [i for i in range(3) if i != axis]
        reach = math.ceil(radius) + 1
        for a in range(-reach, reach + 1):
            for b in range(-reach, reach + 1):
                da, db = a + .5 - middle[0] % 1, b + .5 - middle[1] % 1
                away = math.hypot(da, db)
                if not hollow <= away <= radius:
                    continue
                for run in range(low, high + 1):
                    p = [0, 0, 0]
                    p[axis] = run
                    p[others[0]] = math.floor(middle[0]) + a
                    p[others[1]] = math.floor(middle[1]) + b
                    self.cubes[tuple(p)] = colour(math.atan2(db, da), away / radius, run) if callable(colour) else colour

    def cut(self, x1, y1, z1, x2, y2, z2):
        for p in [p for p in self.cubes if x1 <= p[0] <= x2 and y1 <= p[1] <= y2 and z1 <= p[2] <= z2]:
            del self.cubes[p]

    def hull(self, long, wide, keel, deck, rim, side, floor, bow=.42, stern=.8, rail=None, wall=1, full=.55):
        """The body of a boat from -long/2 to long/2.

        wide: half of its width; keel, rim: heights as functions of t, 0 at the bow and 1 at the stern; deck: height of the
        floor; side(x, y, z, t), floor(x, y, z): colours; bow: how far back the bow narrows; stern: width of the transom.
        """
        for z in range(-(long // 2), long - long // 2):
            t = (z + long / 2 + .5) / long
            shape = math.sin(math.pi / 2 * min(1, (t + .02) / bow)) ** .75
            if t > .7:
                shape *= 1 - (1 - stern) * ((t - .7) / .3) ** 2
            top, low = round(rim(t)), round(keel(t))
            for y in range(low, top + 1):
                up = (y - low + .5) / max(1, deck - low)
                half = wide * shape * min(1, full + (1 - full) * up ** .7)
                reach = math.ceil(half)
                for x in range(-reach, reach):
                    if abs(x + .5) > half:
                        continue
                    inner = abs(x + .5) <= half - wall and t > 1.6 * wall / long and t < 1 - 1.1 * wall / long
                    if y > deck and inner:
                        continue
                    if y == deck and inner:
                        self.cubes[x, y, z] = floor(x, y, z)
                    elif rail and y == top:
                        self.cubes[x, y, z] = rail
                    else:
                        self.cubes[x, y, z] = side(x, y, z, t)

    def elements(self, unit, target=None, joint=None):
        """The boxes of the model file; in the cubes of another boat (target) when it is an upgrade."""
        k = unit / (target or unit)
        joint = joint or self.joint
        out = []
        for low, high, colour in boxes(self.cubes):
            faces = {}
            for side, step in SIDES.items():
                axis = next(i for i in range(3) if step[i])
                flat = [range(low[i], high[i] + 1) for i in range(3)]
                flat[axis] = [(high if step[axis] > 0 else low)[axis] + step[axis]]
                if any((a, b, c) not in self.cubes for a in flat[0] for b in flat[1] for c in flat[2]):
                    faces[side] = {"texture": "#p", "uv": uv(colour)}
            if not faces:  # a box without any face would make the game refuse the whole model
                continue
            start = [round(8 + v * k - joint[i], 3) for i, v in enumerate(low)]
            end = [round(8 + (v + 1) * k - joint[i], 3) for i, v in enumerate(high)]
            assert target or all(-16 <= v <= 32 for v in start + end), f"{self.name} is too big for a model: {start} {end}"
            box = {"from": start, "to": end, "faces": faces}
            if colour in GLOW:
                box["light_emission"] = 15
            out.append(box)
        if target:
            for i in range(3):  # what stands out of the largest model is moved in, a cube or two
                low, high = min(b["from"][i] for b in out), max(b["to"][i] for b in out)
                move = min(0, 32 - high) + max(0, -16 - low)
                assert abs(move) < 4, f"{self.name} is {move} too far out"
                for b in out:
                    b["from"][i] = round(b["from"][i] + move, 3)
                    b["to"][i] = round(b["to"][i] + move, 3)
        return out


def uv(colour):
    i = cells.setdefault(colour, len(cells))
    assert i < 256, "too many colours for one picture"
    x, y = i % 16, i // 16
    return [x + .25, y + .25, x + .75, y + .75]


class Ship:
    """One boat: unit is the size of a cube in blocks, the rest is counted in cubes."""

    def __init__(self, name, unit, length, width):
        self.name, self.unit, self.length, self.width = name, unit, length, width
        self.parts, self.seats, self.places, self.fitted = [], [], {}, {}

    def part(self, name, joint=(0, 0, 0), motion="STILL"):
        part = Part(name, joint, motion)
        self.parts.append(part)
        return part

    def foam(self):
        """The white water around the bow and behind the stern, as flat pieces that grow with the speed."""
        unit = self.length * self.unit / 30
        half = self.width * self.unit / unit / 2
        part = Part("piana")
        for z in range(-16, 31):
            t = (z + 15) / 30  # 0 at the bow, 1 at the stern
            if t < 1:
                edge = half * math.sin(math.pi / 2 * min(1, max(0, t) / .45)) ** .75
                thick = 1.6 * (1 - t) + .5
            else:
                edge, thick = half * .7 + (t - 1) * 5.5, 1.7 - (t - 1) * 1.1
            for x in range(-24, 24):
                a = abs(x + .5)
                near = noise(x // 1, 0, z // 2, 21)
                if edge - .2 <= a <= edge + thick and near < 1.15 - max(0, t - .9) * .8:
                    part.cubes[x, 0, z] = "#ffffff" if near < .5 else "#d8f1fb"
                elif t >= 1 and a < edge and near < .34 - (t - 1) * .35:
                    part.cubes[x, 0, z] = "#d8f1fb"
        return part, unit


# ---------------------------------------------------------------- colours that many boats share

OAK = tones("#a9793f", .86, .94, 1, 1.07)
PINE = tones("#c89a5a", .88, .95, 1, 1.06)
DARK = tones("#5b3a22", .82, .92, 1, 1.12)
ROPE, ROPE_DARK = "#d9c08a", "#b3965c"
IRON, IRON_DARK, IRON_LIGHT = "#6d7682", "#454c57", "#98a3b0"
GOLD, GOLD_DARK, GOLD_LIGHT = "#e8b23a", "#b27d1e", "#ffdf7e"
WHITE, CREAM = "#f4f1e6", "#efe2c2"
WARM = lit("#ffd36b")


def barrel(part, axis, middle, low, high, radius, wood=OAK):
    """Staves with two hoops, in few big steps: a rounder one costs ten times as many faces."""
    others = [i for i in range(3) if i != axis]
    hoops = {low + max(1, (high - low) // 5), high - max(1, (high - low) // 5)}
    layers = ((1, .42), (.8, .74), (.42, 1))
    for wide, tall in layers:
        for a in range(-round(radius * wide), round(radius * wide)):
            for b in range(-round(radius * tall), round(radius * tall)):
                for run in range(low, high + 1):
                    p = [0, 0, 0]
                    p[axis], p[others[0]], p[others[1]] = run, math.floor(middle[0]) + a, math.floor(middle[1]) + b
                    part.cubes[tuple(p)] = IRON_DARK if run in hoops else wood[(b if axis == 2 else a) // 3 % len(wood)]


# ---------------------------------------------------------------- what the shipwright fits

THING = 1 / 12  # the size of a cube of these things, the same on every boat


def thing(draw):
    part = Part("rzecz")
    draw(part)
    return part


def engine(level):
    """An outboard motor; the place is the top of the stern, it hangs behind it."""
    def draw(p):
        hood, stripe = (("#8a939e", "#5a636e"), ("#d8402f", WHITE), ("#2d3a66", GOLD))[level]
        w = 2 + level
        p.put(-1, -8, 0, 0, 0, 1, IRON_DARK)
        p.put(-w, 1, -3, w - 1, 4 + level, 3 + level, hood)
        p.put(-w, 3, -3, w - 1, 3, 3 + level, stripe)
        p.put(-w + 1, 5 + level, -2, w - 2, 5 + level, 2 + level, shade(hood, 1.15))
        p.put(-1, -7, 2, 0, -6, 3, IRON)
        p.put(-3, -7, 3, 2, -6, 3, GOLD if level == 2 else IRON_LIGHT)
        p.put(-1, -9, 3, 0, -4, 3, GOLD if level == 2 else IRON_LIGHT)
        if level == 2:
            for x in (-w, w - 1):
                p.put(x, 1, 1, x, 2, 3, lit("#6fe9ff"))
            p.put(-1, 7, -1, 0, 8, 1, lit("#6fe9ff"))
    return thing(draw)


def hold(level):
    """A box for the catch: wood, then steel, then gold, with more and more fish on the ice."""
    def draw(p):
        w, l = 4 + level, 3 + level // 2
        wall, trim = ((OAK[1], DARK[2]), ("#dfe9f0", "#3f86c6"), ("#fff6dd", GOLD))[level]
        p.put(-w, 0, -l, w - 1, 4 + level, l - 1, wall)
        p.put(-w, 4 + level, -l, w - 1, 4 + level, l - 1, trim)
        p.put(-w, 0, -l, w - 1, 0, l - 1, trim)
        p.cut(-w + 1, 3 + level, -l + 1, w - 2, 4 + level, l - 2)
        p.put(-w + 1, 3 + level, -l + 1, w - 2, 3 + level, l - 2, lambda x, y, z: "#c9f3ff" if (x + z) % 3 else "#ffffff")
        fish = ("#5d8199", "#f56a8f", "#ffb52e", "#45c9f2")
        for i in range(1 + level * 2):
            x = -w + 2 + i * 2
            if x < w - 2:
                p.put(x, 4 + level, -1 + i % 2, x, 5 + level + i % 2, 0 + i % 2, fish[i % 4])
                p.put(x, 6 + level + i % 2, -1, x, 6 + level + i % 2, 1, shade(fish[i % 4], .8))
    return thing(draw)


def lamp(level):
    """A lantern on a post, at last a small lighthouse."""
    def draw(p):
        high = 9 + level * 4
        metal = (IRON_DARK, GOLD_DARK, WHITE)[level]
        p.put(-1, 0, -1, 0, high, 0, DARK[1] if level < 2 else lambda x, y, z: WHITE if y // 3 % 2 else "#d8402f")
        w = 2 + (level > 0)
        p.put(-w, high + 1, -w, w - 1, high + 1, w - 1, metal)
        p.put(-w + 1, high + 2, -w + 1, w - 2, high + 4 + level, w - 2, WARM if level < 2 else lit("#fff3b0"))
        for x in (-w, w - 1):
            for z in (-w, w - 1):
                p.put(x, high + 2, z, x, high + 4 + level, z, metal)
        p.put(-w, high + 5 + level, -w, w - 1, high + 5 + level, w - 1, metal if level < 2 else "#d8402f")
        p.put(-1, high + 6 + level, -1, 0, high + 6 + level, 0, GOLD)
    return thing(draw)


def sonar(level):
    """A low box with a green picture of the deep, later with a dish; the captain looks over it."""
    def draw(p):
        body = ("#46515e", "#38465c", "#2d3a66")[level]
        p.put(-1, 0, -1, 0, 1, 0, IRON_DARK)
        w = 3 + level
        p.put(-w, 2, -2, w - 1, 5 + level, 0, body)
        p.put(-w + 1, 3, 1, w - 2, 4 + level, 1, "#0d3b2e")
        green = lit("#59f7a1")
        for i in range(-w + 1, w - 1):
            p.put(i, 3 + (i * i) % (2 + level), 1, i, 3 + (i * i) % (2 + level), 1, green)
        if level:
            p.put(-1, 6 + level, -1, 0, 6 + level, 0, IRON)
            p.put(-2 - level, 7 + level, -1, 1 + level, 8 + level, -1, GOLD if level == 2 else WHITE)
            p.put(-1, 7 + level, 0, 0, 7 + level, 0, "#d8402f")
    return thing(draw)


def winch(level):
    """A drum with rope; then an arm with a hook."""
    def draw(p):
        frame = (DARK[2], IRON, GOLD_DARK)[level]
        w = 3 + level
        for x in (-w - 1, w):
            p.put(x, 0, -2, x, 5 + level, 1, frame)
        p.put(-w, 2, -2, w - 1, 4 + level, 1, lambda x, y, z: ROPE if x % 2 else ROPE_DARK)
        p.put(w + 1, 3, -1, w + 2, 3, 0, IRON_DARK)
        p.put(w + 2, 3, -1, w + 2, 6, 0, IRON_LIGHT)
        if level:
            high = 14 + level * 3
            p.put(-1, 5 + level, -3, 0, high, -2, frame)
            p.put(-1, high, -12 - level * 2, 0, high + 1, -2, frame)
            p.put(-1, high - 5, -12 - level * 2, -1, high - 1, -12 - level * 2, ROPE)
            p.put(-1, high - 7, -13 - level * 2, 0, high - 6, -12 - level * 2, IRON_LIGHT if level < 2 else GOLD_LIGHT)
    return thing(draw)


LEVELS = {"naped": (engine, (1, 3, 5)), "ladownia": (hold, (1, 3, 5)), "latarnia": (lamp, (1, 2, 3)),
          "echosonda": (sonar, (1, 2, 3)), "wyciagarka": (winch, (1, 3, 4))}


def outfit(ship, **places):
    for name, at in places.items():
        draw, levels = LEVELS[name]
        ship.fitted[name] = [(level, draw(i), THING, at) for i, level in enumerate(levels)]


# ---------------------------------------------------------------- the boats

def tratwa():
    """Barrels and planks tied together, with a sail out of an old blanket."""
    s = Ship("tratwa", 1 / 11, 44, 34)
    h = s.part("kadlub", (0, 9, 0))
    for side in (-1, 1):
        for k in (-1, 0, 1):
            barrel(h, 2, (side * 11, 0), k * 15 - 7, k * 15 + 6, 5, OAK if (k + side) % 2 else tones("#8e6236", .86, .94, 1))
    for i, x in enumerate(range(-17, 17, 4)):
        ends = (-22 + int(noise(i, 1, 1) * 4), 21 - int(noise(i, 2, 1) * 4))
        wood = (PINE, OAK, tones("#b58a5a", .9, .97, 1.04), tones("#8f6a44", .9, 1, 1.08))[int(noise(i, 5, 2) * 4)]
        cut = ends[0] + 12 + int(noise(i, 7, 7) * 18)
        h.put(x, 5, ends[0], x + 2, 6, cut, wood[0])
        h.put(x, 5, cut + 1, x + 2, 6, ends[1], wood[2])
        h.put(x + 3, 5, ends[0] + 1, x + 3, 5, ends[1] - 1, shade(wood[0], .72))
    for z in (-18, 15):  # beams across, tied with rope
        h.put(-18, 7, z, 17, 8, z + 1, DARK[2])
        for x in (-15, -7, 1, 9, 15):
            h.put(x, 6, z - 1, x, 9, z + 2, ROPE if x % 4 == 1 else ROPE_DARK)
    barrel(h, 1, (0, 8), 7, 12, 5)
    h.put(-4, 13, 4, 3, 13, 11, lambda x, y, z: "#b8463a" if x // 2 % 2 else "#d9695a")
    h.put(-16, 7, 3, -11, 8, 8, ROPE)
    h.cut(-14, 7, 5, -13, 8, 6)
    h.both(16, 9, 15, 17, 12, 16, DARK[1])
    m = s.part("zagiel", (-7, 29, -8), "SAIL")
    m.put(-8, 7, -9, -7, 47, -8, DARK[2])
    m.put(-19, 43, -11, 4, 44, -10, DARK[3])
    patch = {}
    for y in range(26, 43):
        belly = round(3 * math.sin(math.pi * (y - 25) / 18))
        for x in range(-18 + (y == 31), 3 - (y == 37)):
            c = CREAM if (x + 40) % 6 else "#dccda6"
            if 30 <= y <= 36 and -16 <= x <= -10:
                c = "#c8503a" if y not in (30, 36) and x not in (-16, -10) else "#8f3427"
            if 35 <= y <= 40 and -4 <= x <= 1:
                c = "#4a7fb5" if y not in (35, 40) and x not in (-4, 1) else "#31597f"
            if 27 <= y <= 30 and -5 <= x <= -1:
                c = "#e2b23e"
            patch[x, y, -11 - belly] = c
    m.cubes.update(patch)
    m.put(-18, 8, -12, -18, 26, -12, ROPE)
    m.put(2, 8, -12, 2, 26, -12, ROPE)
    m.put(-8, 48, -9, -7, 48, -8, GOLD)
    o = s.part("ster", (0, 13, 21), "RUDDER")
    o.put(-1, 12, 7, 0, 13, 35, PINE[1])
    o.put(-1, 9, 36, 0, 16, 44, OAK[2])
    s.seats = [(0, 14, 8)]
    outfit(s, naped=(11, 8, 19), ladownia=(12, 7, 3), latarnia=(14, 7, -19), echosonda=(7, 7, -12), wyciagarka=(-11, 7, 12))
    return s


def lodz():
    """A rowing boat, painted like those in every fishing village, with two oars that work."""
    s = Ship("lodz", 5.2 / 46, 46, 20)
    h = s.part("kadlub", (0, 9, 0))
    def side(x, y, z, t):
        if y <= 0: return "#b23a2e" if y > -3 else "#8f2d24"
        if y <= 2: return WHITE
        return ("#2f9c95", "#2a8d87", "#35a8a0")[int(noise(0, y, z // 9) * 3)]
    h.hull(46, 10.5, lambda t: -5 + 3 * max(0, .25 - t) * 4, 1, lambda t: 7 + 5 * max(0, .4 - t) ** 1.5 * 4 + max(0, t - .8) * 6,
           side, lambda x, y, z: PINE[x // 3 % 4], stern=.72, rail=DARK[2])
    for z in (-13, -5, 9, 19):  # ribs
        for y in range(2, 7):
            xs = [x for (x, yy, zz) in h.cubes if yy == y and zz == z]
            if xs and max(xs) - min(xs) > 4:
                h.cubes[min(xs) + 1, y, z] = h.cubes[max(xs) - 1, y, z] = DARK[2]
    for z, w in ((-11, 8), (2, 9), (14, 8)):  # benches
        h.put(-w, 5, z, w - 1, 6, z + 4, lambda x, y, zz, z=z: PINE[(zz - z) % 3])
    h.both(10, 8, -1, 11, 9, 0, IRON_DARK)
    h.put(-3, 2, -19, 2, 3, -15, ROPE)
    h.cut(-1, 3, -17, 0, 3, -17)
    h.put(-1, 11, -22, 0, 12, -21, GOLD)
    for name, k in (("wioslo_prawe", 1), ("wioslo_lewe", -1)):
        o = s.part(name, (11 * k, 9, 0), "OAR_RIGHT" if k > 0 else "OAR_LEFT")
        def bar(x1, y1, z1, x2, y2, z2, colour):
            o.put(x1, y1, z1, x2, y2, z2, colour) if k > 0 else o.put(-1 - x2, y1, z1, -1 - x1, y2, z2, colour)
        bar(4, 9, 0, 27, 9, 0, PINE[2])
        bar(4, 9, 0, 6, 9, 0, DARK[2])
        bar(26, 9, -1, 33, 9, 1, WHITE)
        bar(30, 9, -1, 31, 9, 1, "#d8402f")
    s.seats = [(0, 7, 4), (0, 7, 16)]
    outfit(s, naped=(0, 9, 20), ladownia=(0, 2, -6), latarnia=(0, 9, -20), echosonda=(5, 7, -9), wyciagarka=(-5, 7, 11))
    return s


def zaglowka():
    """A slim white yacht with one tall sail."""
    s = Ship("zaglowka", 7.2 / 46, 46, 17)
    h = s.part("kadlub", (0, 9, 0))
    def side(x, y, z, t):
        if y <= -1: return "#1f4f86"
        if y == 4: return "#1f6fb5"
        return WHITE if y != 0 else "#d8402f"
    teak = ("#c08a55", "#b57f4b")
    h.hull(46, 8.5, lambda t: -4 + 4 * max(0, .35 - t) * 2, 4, lambda t: 5 + 3 * max(0, .5 - t), side,
           lambda x, y, z: teak[x // 2 % 2], bow=.6, stern=.75, rail="#e9e4d4")
    h.put(-1, -9, -2, 0, -4, 8, "#1f4f86")
    h.put(-5, 5, -9, 4, 8, 3, WHITE)  # the cabin
    h.put(-6, 9, -10, 5, 9, 4, "#e9e4d4")
    h.both(4, 6, -7, 5, 7, 1, lambda x, y, z: "#2b4a66" if (z + 7) % 4 != 3 else WHITE)
    h.put(-4, 10, -5, 3, 10, 0, teak[0])
    h.cut(-6, 4, 7, 5, 9, 19)  # the cockpit with its benches
    h.put(-6, 3, 7, 5, 3, 19, teak[1])
    h.both(4, 4, 7, 6, 6, 19, WHITE)
    h.both(4, 6, 7, 5, 6, 19, "#1f6fb5")
    h.put(-3, 4, 12, 2, 7, 16, WHITE)
    h.put(-3, 7, 12, 2, 7, 16, "#1f6fb5")
    h.put(-1, 4, 7, 0, 7, 7, IRON)  # the wheel, low: the captain looks over it
    h.put(-3, 6, 8, 2, 6, 8, GOLD)
    h.put(-3, 10, 8, 2, 10, 8, GOLD)
    h.both(2, 6, 8, 2, 10, 8, GOLD)
    h.put(-1, 7, 8, 0, 9, 8, GOLD_DARK)
    h.both(6, 6, -14, 6, 8, -14, IRON_LIGHT)
    h.put(-1, 7, -22, 0, 9, -22, IRON_LIGHT)
    m = s.part("zagiel", (0, 33, -7), "SAIL")
    m.put(-1, 10, -8, 0, 55, -7, "#d9dde2")
    m.put(-1, 18, -6, 0, 19, 15, "#d9dde2")
    for y in range(20, 54, 2):
        long = round(20 * (1 - (y - 20) / 36) ** .85)
        for z in range(0, long):
            belly = round(2.6 * math.sin(math.pi * (z + 1) / (long + 2)) * math.sin(math.pi * min(1, (y - 17) / 30)))
            c = "#f7f4ea"
            if 28 <= y <= 31: c = "#ff8a3c"
            if 32 <= y <= 33: c = "#ffc93c"
            m.put(belly, y, z - 6, belly, y + 1, z - 6, c)
    m.put(-1, 56, -12, 0, 56, -8, "#d8402f")
    j = s.part("fok", (0, 25, -15))
    for y in range(10, 48, 2):
        t = (y - 10) / 38
        front, back = round(-22 + 14 * t), round(-10 + 2 * t)
        for z in range(front, back):
            j.put(-1, y, z, -1, y + 1, z, "#ffffff" if y % 12 else "#dfe9f0")
    s.seats = [(0, 8, 14), (0, 7, 20)]
    h.put(-4, 4, 18, 3, 6, 21, WHITE)
    h.put(-4, 6, 18, 3, 6, 21, "#1f6fb5")
    outfit(s, naped=(0, 7, 22), ladownia=(0, 5, -14), latarnia=(-5, 7, 19), echosonda=(4, 10, 2), wyciagarka=(0, 10, -3))
    return s


def kuter():
    """A red fishing cutter: the wheelhouse behind, a steel bow for the ice."""
    s = Ship("kuter", 8.2 / 46, 46, 20)
    h = s.part("kadlub", (0, 9, 0))
    def side(x, y, z, t):
        if t < .3 and y <= 3: return (IRON, IRON_LIGHT)[(z // 4 + y // 3) % 2]  # plates against the ice
        if y <= -1: return "#22262e"
        if y == 0: return WHITE
        return ("#c8372b", "#bd3227", "#d24033")[int(noise(0, y // 2, z // 11) * 3)]
    h.hull(46, 10, lambda t: -5 + 5 * max(0, .3 - t) * 3, 3, lambda t: 6 + 14 * max(0, .42 - t) ** 1.4 + max(0, t - .85) * 6,
           side, lambda x, y, z: PINE[x // 3 % 3], bow=.45, stern=.85, rail=WHITE)
    h.put(-6, 4, 8, 5, 13, 18, WHITE)  # the wheelhouse
    h.put(-7, 14, 6, 6, 14, 19, "#c8372b")
    h.put(-6, 15, 7, 5, 15, 18, "#a82c22")
    glass = "#8fd0ea"
    h.put(-5, 9, 7, -2, 12, 7, glass)
    h.put(1, 9, 7, 4, 12, 7, glass)
    h.both(6, 9, 10, 6, 12, 12, glass)
    h.both(6, 9, 14, 6, 12, 16, glass)
    h.put(-1, 4, 7, 0, 10, 7, DARK[2])
    h.both(6, 5, 11, 7, 8, 14, lambda x, y, z: "#ff7a3c" if (y + z) % 3 else WHITE)
    h.put(2, 16, 14, 4, 21, 16, "#22262e")  # the funnel
    h.put(2, 19, 14, 4, 20, 16, "#ffc93c")
    h.put(-4, 16, 12, -3, 26, 13, IRON_LIGHT)  # the mast with its boom over the deck
    h.put(-4, 23, -8, -3, 24, 11, "#ffc93c")
    h.put(-4, 18, -8, -4, 22, -8, ROPE)
    h.put(-6, 16, 0, -2, 22, 4, lambda x, y, z: "#3f7f6a" if (x + y + z) % 2 else "#57a088")
    h.put(-4, 24, 12, -3, 29, 13, IRON_LIGHT)
    h.put(-7, 27, 13, 0, 28, 13, WHITE)
    h.put(-3, 4, 2, 2, 5, 6, DARK[2])  # the captain's bench
    h.put(-3, 6, 2, 2, 6, 6, "#ffc93c")
    h.both(5, 4, -6, 8, 5, -3, OAK[1])
    h.both(5, 6, -6, 8, 6, -3, "#3f86c6")
    h.put(-2, 4, -15, 1, 6, -13, IRON)
    h.put(-3, 5, -15, 2, 5, -13, ROPE)
    h.both(7, 7, -12, 8, 9, -11, lit("#ff9a3c") if False else "#ff7a3c")
    h.put(-1, 12, -22, 0, 13, -21, "#ffc93c")
    s.seats = [(0, 7, 4), (7, 7, -5), (-7, 7, -5)]
    s.places["smoke"] = (3, 22, 15)
    outfit(s, naped=(0, 7, 20), ladownia=(0, 4, -8), latarnia=(0, 16, 9), echosonda=(5, 4, 4), wyciagarka=(-6, 4, 3))
    return s


def parowiec():
    """An iron steamer with two paddle wheels and a tall funnel."""
    s = Ship("parowiec", 9.2 / 46, 46, 26)
    h = s.part("kadlub", (0, 9, 0))
    def side(x, y, z, t):
        if y <= -1: return "#7d2b22"
        if y == 4: return GOLD
        return "#39424f" if (z % 6 or y % 2) else "#5b6777"
    h.hull(46, 8.6, lambda t: -4 + 3 * max(0, .3 - t) * 3, 3, lambda t: 6 + 6 * max(0, .4 - t) + max(0, t - .85) * 4,
           side, lambda x, y, z: OAK[x // 3 % 4], bow=.45, stern=.8, rail=GOLD_DARK)
    for k in (1, -1):  # the boxes over the wheels
        for z in range(-8, 9):
            for y in range(3, 14):
                away = math.hypot(z + .5, y - 3)
                if 8.2 <= away <= 9.6:
                    for x in range(9, 13):
                        h.cubes[x if k > 0 else -1 - x, y, z + 2] = "#c8372b" if x < 12 else GOLD
    h.put(-6, 4, -4, 5, 6, 4, "#e9e4d4")  # the bridge
    h.put(-7, 7, -5, 6, 7, 5, OAK[2])
    h.both(5, 5, -3, 6, 5, -2, WARM)
    h.both(5, 5, 1, 6, 5, 2, WARM)
    h.both(6, 8, -5, 6, 10, -5, GOLD_DARK)
    h.both(6, 8, 5, 6, 10, 5, GOLD_DARK)
    h.both(6, 10, -5, 6, 10, 5, GOLD)
    h.put(-2, 8, 1, 1, 9, 4, "#7d2b22")
    h.put(-1, 8, -4, 0, 10, -4, DARK[2])
    h.put(-2, 11, -4, 1, 11, -4, GOLD)
    h.put(-4, 4, 9, 3, 9, 16, lambda x, y, z: "#4a5563" if y % 3 else GOLD_DARK)  # the boiler
    h.tube(1, (0, 12.5), 10, 28, 2.6, lambda a, o, y: "#c8372b" if 22 <= y <= 24 else "#1d2129" if y < 27 else IRON)
    h.both(5, 4, -13, 7, 5, -10, "#7d2b22")
    h.put(-1, 8, -22, 0, 10, -21, GOLD)
    w = s.part("kola", (0, 3, 2), "WHEEL")
    for k in (1, -1):
        for x in (10,):
            for a in range(8):
                for r in range(1, 9):
                    y, z = round(math.sin(a * math.pi / 4) * r), round(math.cos(a * math.pi / 4) * r)
                    w.cubes[x if k > 0 else -1 - x, 3 + y, 2 + z] = "#e2b23e" if r < 7 else "#b5483a"
        for a in range(8):
            y, z = round(math.sin(a * math.pi / 4) * 7.4), round(math.cos(a * math.pi / 4) * 7.4)
            for x in range(9, 12):
                w.cubes[x if k > 0 else -1 - x, 3 + y, 2 + z] = "#d8654f"
    s.seats = [(0, 10, 3), (6, 6, -11), (-6, 6, -11)]
    s.places["smoke"] = (0, 30, 12)
    outfit(s, naped=(0, 7, 20), ladownia=(0, 4, -13), latarnia=(0, 9, -19), echosonda=(4, 8, -3), wyciagarka=(-4, 4, -8))
    return s


ANCHOR = ("....##....", "...#..#...", "....##....", "..######..", "#...##...#", "##..##..##", ".##.##.##.", "...####...")


def galleon(name, hull, trim, cloth, mark, light, ghost=False):
    """Two masts, a castle at the stern and a figure under the bowsprit."""
    s = Ship(name, 11 / 46, 46, 17)
    h = s.part("kadlub", (0, 9, 0))
    def side(x, y, z, t):
        if ghost and noise(x, y // 2, z // 2, 3) < .12: return light
        if y <= -1: return hull[0]
        if y in (3, 6): return trim
        return hull[1 + int(noise(0, y, z // 7) * 3)]
    h.hull(46, 8, lambda t: -4 + 4 * max(0, .3 - t) * 3, 3,
           lambda t: 5 + 9 * max(0, .4 - t) + (5 if t > .72 else 0), side,
           lambda x, y, z: hull[3] if ghost else PINE[x // 2 % 3], bow=.42, stern=.86, rail=trim)
    h.put(-6, 4, 10, 5, 7, 21, hull[2])  # the castle, its deck and its lit windows
    h.put(-6, 8, 10, 5, 8, 21, hull[3] if ghost else OAK[1])
    for x in (-5, -2, 1, 4):
        h.put(x, 5, 9, x, 6, 9, light)
    h.put(-1, 4, 9, 0, 7, 9, DARK[1])
    for x in (-5, -2, 1, 4):
        h.put(x, 4, 22, x, 6, 22, light)
    for z in (-10, -5, 0, 5):  # guns
        h.both(7, 4, z, 8, 4, z + 1, "#15181d")
    h.both(1, 9, 17, 5, 9, 20, "#7d2b22" if not ghost else hull[3])
    h.put(2, 9, 12, 3, 9, 12, DARK[2])  # the wheel, low: the captain looks over it
    h.put(1, 9, 13, 4, 9, 13, trim)
    h.put(1, 11, 13, 4, 11, 13, trim)
    h.put(1, 10, 13, 1, 10, 13, trim)
    h.put(4, 10, 13, 4, 10, 13, trim)
    h.both(3, 4, -14, 5, 4, -11, hull[2])
    b = s.part("dziob", (0, 12, -28))
    b.put(-1, 11, -34, 0, 12, -19, hull[3])
    b.put(-1, 6, -26, 0, 10, -22, trim)
    b.put(-1, 11, -26, 0, 13, -24, trim)
    b.put(0, 13, -34, 0, 16, -34, hull[3])
    b.put(0, 14, -33, 0, 16, -30, mark)
    for part, z, tall, wide in (("fok", -9, 36, 10), ("grot", 6, 40, 11)):
        m = s.part(part, (0, 24, z), "SAIL")
        m.put(-1, 4, z - 1, 0, tall, z, hull[3] if ghost else DARK[2])
        m.put(-1, tall + 1, z, -1, tall + 3, z + 4, mark)
        for low, high, half in ((16, 25, wide), (28, tall - 2, wide - 3)):
            m.put(-half - 1, high + 1, z - 2, half, high + 1, z - 2, hull[3] if ghost else DARK[3])
            for y in range(low, high + 1):
                belly = round(2.4 * math.sin(math.pi * (y - low + 1) / (high - low + 3)))
                for x in range(-half, half):
                    if ghost and (noise(x // 2, y // 2, z, 4) < .17 or y < low + 4 * noise(x // 2, 0, z, 5)):
                        continue
                    c = cloth[0] if x // 4 % 2 else cloth[1]
                    if low == 16 and 17 <= y <= 24 and -5 <= x < 5 and ANCHOR[24 - y][x + 5] == "#":
                        c = mark
                    m.cubes[x, y, z - 3 - belly] = c
    s.seats = [(3, 10, 18), (-4, 10, 18), (5, 5, -12), (-5, 5, -12)]
    outfit(s, naped=(0, 9, 21), ladownia=(0, 4, -4), latarnia=(-5, 11, 21), echosonda=(5, 9, 12), wyciagarka=(-4, 4, -1))
    return s


def fregata():
    return galleon("fregata", ["#1f2a3a", "#2c3a50", "#33435b", "#3b4d68"], GOLD, ("#f4efe0", "#e8e0c8"), "#c8372b", WARM)


def widmo():
    """The ghost ship: rotten planks with green light behind them and sails in rags."""
    glow = lit("#5dffb0")
    return galleon("widmo", ["#14201f", "#1b2c2b", "#233837", "#2c4644"], "#3f6f5f", (lit("#4fe3a4"), lit("#3cc78f")), lit("#c9ffe6"),
                   glow, True)


SHIPS = (tratwa, lodz, zaglowka, kuter, parowiec, fregata, widmo)


# ---------------------------------------------------------------- files

def build(g):
    from PIL import Image

    table = {}
    for sculpt in SHIPS:
        ship = sculpt()
        u = ship.unit
        row = table[ship.name] = {
            "length": round(ship.length * u, 3), "width": round(ship.width * u, 3),
            "seats": [[round(v * u, 3) for v in seat] for seat in ship.seats],
            "parts": [],
        }
        for name, place in ship.places.items():
            row[name] = [round(v * u, 3) for v in place]
        faces = 0
        whole = []
        for part in ship.parts:
            file = f"lodka_{ship.name}_{part.name}"
            shape = part.elements(u)
            whole += [(part, box) for box in shape]
            faces += sum(len(e["faces"]) for e in shape)
            g.write_json({"textures": {"p": f"mchosting:item/{FOLDER}/paleta_lodki"}, "elements": shape},
                         "models", "item", FOLDER, file + ".json", compact=True)
            still = {"type": "minecraft:model", "model": f"mchosting:item/{FOLDER}/{file}"}
            looks = ship.fitted if part is ship.parts[0] else {}
            if looks:
                still = {"type": "minecraft:composite", "models": [still] + [fit(g, ship, name, part) for name in looks]}
            g.write_json({"model": still}, "items", FOLDER, file + ".json", compact=True)
            if part is ship.parts[0]:
                row["fitted"] = [{"name": name, "level": level, "model": f"lodka_{ship.name}_{name}_{level}"}
                                 for name in ship.fitted for level, *_ in ship.fitted[name]]
            row["parts"].append({"model": file, "motion": part.motion, "scale": round(16 * u, 4),
                                 "joint": [round(v * u, 4) for v in part.joint]})
        icon(g, ship, whole)
        foam, size = ship.foam()
        foam.joint = (0, 0, 7)
        shape = foam.elements(size)
        for box in shape:
            box["from"][1], box["to"][1] = 8, round(8 + .12 / size, 3)
            box["faces"].pop("down", None)
        file = f"lodka_{ship.name}_piana"
        g.write_json({"textures": {"p": f"mchosting:item/{FOLDER}/paleta_lodki"}, "elements": shape},
                     "models", "item", FOLDER, file + ".json", compact=True)
        g.write_json({"model": {"type": "minecraft:model", "model": f"mchosting:item/{FOLDER}/{file}"}}, "items", FOLDER,
                     file + ".json", compact=True)
        faces += sum(len(e["faces"]) for e in shape)
        row["parts"].append({"model": file, "motion": "FOAM", "scale": round(16 * size, 4), "joint": [0, .02, round(7 * size, 4)]})
        print(f"{ship.name:10} {ship.length * u:5.1f} long  {faces:5} faces in {len(ship.parts)} parts")
    print(len(cells), "colours of 256")
    g.write_json(table, "lodki.json", base=os.path.join(HERE, "..", "lowisko", "src", "main", "resources"))
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    for colour, i in cells.items():
        image.putpixel((i % 16, i // 16), (*rgb(colour), int(colour[7:9], 16) if len(colour) > 7 else 255))
    g.save(image, "textures", "item", FOLDER, "paleta_lodki.png")


def fit(g, ship, name, hull):
    """The looks of one upgrade on this boat, each from a level on."""
    entries = []
    for level, thing, unit, at in ship.fitted[name]:
        file = f"lodka_{ship.name}_{name}_{level}"
        joint = [hull.joint[i] - at[i] for i in range(3)]
        shape = thing.elements(unit, ship.unit, joint)
        g.write_json({"textures": {"p": f"mchosting:item/{FOLDER}/paleta_lodki"}, "elements": shape},
                     "models", "item", FOLDER, file + ".json", compact=True)
        entries.append({"threshold": level, "model": {"type": "minecraft:model", "model": f"mchosting:item/{FOLDER}/{file}"}})
    return {"type": "minecraft:range_dispatch", "property": "minecraft:custom_model_data", "index": UPGRADES.index(name),
            "entries": entries, "fallback": {"type": "minecraft:empty"}}


def icon(g, ship, whole):
    """The boat small, for the hotbar and the shop: all its parts in one model."""
    spots = []
    for part, box in whole:
        move = [part.joint[i] for i in range(3)]
        spots.append(([box["from"][i] - 8 + move[i] for i in range(3)], [box["to"][i] - 8 + move[i] for i in range(3)], box))
    low = [min(s[0][i] for s in spots) for i in range(3)]
    high = [max(s[1][i] for s in spots) for i in range(3)]
    k = 16 / max(high[i] - low[i] for i in range(3))
    elements = []
    for start, end, box in spots:
        small = dict(box)
        small["from"] = [round(8 + (start[i] - (low[i] + high[i]) / 2) * k, 3) for i in range(3)]
        small["to"] = [round(8 + (end[i] - (low[i] + high[i]) / 2) * k, 3) for i in range(3)]
        elements.append(small)
    file = f"lodka_{ship.name}"
    display = {"gui": {"rotation": [20, 215, 0], "scale": [1.05, 1.05, 1.05]},
               "ground": {"translation": [0, 3, 0], "scale": [.5, .5, .5]},
               "fixed": {"rotation": [0, 90, 0]},
               "firstperson_righthand": {"rotation": [0, 125, 0], "translation": [1, 3, 0], "scale": [.5, .5, .5]},
               "thirdperson_righthand": {"rotation": [0, 90, 0], "translation": [0, 3, 1], "scale": [.4, .4, .4]}}
    g.write_json({"textures": {"p": f"mchosting:item/{FOLDER}/paleta_lodki"}, "display": display, "elements": elements},
                 "models", "item", FOLDER, file + ".json", compact=True)
    g.write_json({"model": {"type": "minecraft:model", "model": f"mchosting:item/{FOLDER}/{file}"}}, "items", FOLDER,
                 file + ".json", compact=True)


if __name__ == "__main__":
    sys.path.insert(0, HERE)
    import generator

    build(generator)
