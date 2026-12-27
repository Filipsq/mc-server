"""Wielkie Łowisko: the boats and what the shipwright fits to them (Java: lowisko/Boats.java).

Everything is sculpted out of small cubes like the fish in lowisko.py, and out of slats, which are boxes that stand at an angle
(lowisko_smooth.py): planks of a hull, windows, ropes. The boats of one file share one palette of 16 by 16 colours, because the
big picture of all items is almost full. A boat has its own size of cube, so that the big ones are really big.

The bow looks to -z, x grows to the right of who looks ahead, and y is 0 at the water. A boat is one model for everything
that stands still and one for every part that moves, whose middle is the point it turns around. What the shipwright fits
belongs to the still model: the item asks the numbers in custom_model_data how far each upgrade is.

A player can paint a boat (Java: Paint.java). What coat() colours is painted grey here, and the game lays the colour of the
player over it, or the one the boat has from the shipyard (Ship.coats): coat 0 is the hull, 1 its trim, 2 the sail or the roof.

The boats are in lowisko_boats_first.py, lowisko_boats_fast.py and lowisko_boats_ships.py.

Seats, sizes and joints go to lowisko/src/main/resources/lodki.json, from where the game reads them (BoatLook.java).

Run it alone (python3 resourcepack/lowisko_boats.py) to make only these files again.
"""
import importlib
import math
import os
import sys

import lowisko
import lowisko_boats_kit as kit
import lowisko_smooth as smooth
from lowisko import SIDES, boxes, noise

FOLDER = "lowisko"
HERE = os.path.dirname(os.path.abspath(__file__))
FLEETS = {"first": "paleta_lodki", "fast": "paleta_lodki_szybkie", "ships": "paleta_lodki_statki"}  # file: its picture
UPGRADES = ("naped", "ladownia", "latarnia", "echosonda", "wyciagarka")
GLOW = set()
cells = {}


def lit(colour):
    """This colour shines by itself, also at night."""
    GLOW.add(colour)
    return colour


def coat(slot, *by):
    """Tones of a colour that the player chooses, from 0 to 1 = the colour itself. One tone alone is not a list."""
    found = [f"@{slot}{round(k * 255):02x}" for k in by or (1,)]
    return found if len(found) > 1 else found[0]


def rgb(colour):
    return (int(colour[2:4], 16),) * 3 if colour[0] == "@" else lowisko.rgb(colour)


def shade(colour, by):
    if colour[0] == "@":
        return coat(int(colour[1]), min(1, int(colour[2:4], 16) / 255 * by))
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
        self.name, self.joint, self.motion, self.cubes, self.slats = name, joint, motion, {}, []

    def slat(self, low, high, colour, turn=(0, 0, 0), sides=smooth.SIDES, about=None, mirror=False):
        """One box with edges anywhere, turned by degrees around x, then y, then z. mirror: the same on the other side."""
        self.lay(smooth.Slat(low, high, colour, turn, sides, about), mirror)

    def bar(self, a, b, wide, thick, colour, roll=0, sides=smooth.SIDES, over=0, mirror=False):
        """A stick from the point a to the point b: a rail, a rope, a mast, an oar."""
        self.lay(smooth.bar(a, b, wide, thick, colour, roll, sides, over), mirror)

    def lay(self, slat, mirror=False):
        self.slats += [slat, slat.mirrored()] if mirror else [slat]

    def shell(self, ribs, colour, thick=.8, over=.25, inside=True, skip=()):
        """A smooth hull. ribs: from the bow to the stern, each is (z, [(x, y), …]), half of the outline there from the keel
        to the rail, the same number of points in every rib. Between two ribs and two points lies one plank, on both sides.
        colour(i, j) or one colour: i counts from the bow, j from the keel; inside: whether one sees it from the deck."""
        for i, ((z0, a), (z1, b)) in enumerate(zip(ribs, ribs[1:])):
            for j in range(len(a) - 1):
                if (i, j) in skip:
                    continue
                points = [(*a[j], z0), (*a[j + 1], z0), (*b[j], z1), (*b[j + 1], z1)]
                tone = colour(i, j) if callable(colour) else colour
                plank = smooth.board(*points, thick + (i % 2) * .05, tone, (1, 0, 0), over)
                if not inside:
                    plank.sides = tuple(s for s in plank.sides if s != "west")
                self.lay(plank, True)

    def rim(self, ribs, wide, thick, colour, point=-1, lift=0, over=.2):
        """A rail along one line of the ribs of a shell, by default the upper one."""
        line = [(p[point][0], p[point][1] + lift, z) for z, p in ribs]
        for a, b in zip(line, line[1:]):
            self.bar(a, b, wide, thick, colour, over=over, mirror=True)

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
                    faces[side] = face(colour)
            if not faces:  # a box without any face would make the game refuse the whole model
                continue
            start = [round(8 + v * k - joint[i], 3) for i, v in enumerate(low)]
            end = [round(8 + (v + 1) * k - joint[i], 3) for i, v in enumerate(high)]
            assert target or all(-16 <= v <= 32 for v in start + end), f"{self.name} is too big for a model: {start} {end}"
            box = {"from": start, "to": end, "faces": faces}
            if colour in GLOW:
                box["light_emission"] = 15
            out.append(box)
        for slat in self.slats:
            box = smooth.element(slat, face, k, [8 - v for v in joint])
            assert target or all(-16 <= v <= 32 for v in box["from"] + box["to"]), f"{self.name} is too big for a model: {box}"
            if any(slat.tone(side) in GLOW for side in slat.sides):
                box["light_emission"] = 15
            out.append(box)
        if target:
            out = [smooth.within(box) for box in out]
        return out


def face(colour):
    """What is written for one side of a box."""
    return {"texture": "#p", "uv": uv(colour)} | ({"tintindex": int(colour[1])} if colour[0] == "@" else {})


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
        self.coats = []  # the colours from the shipyard of what coat() paints
        self.blunt = 0  # how wide it is right at the front, 0 for a pointed bow (only for the white water)

    def part(self, name, joint=(0, 0, 0), motion="STILL"):
        part = Part(name, joint, motion)
        self.parts.append(part)
        return part

    def foam(self):
        """The white water, which the game stretches with the speed: a band along the hull, feathers of the bow wave that leave it,
        two arms that open behind the stern and the wash between them. Flat slats in three layers, so that nothing flickers."""
        unit = self.length * self.unit / 30  # the bow is at z = -15 and the stern at 15, whatever the size of the boat
        half = self.width * self.unit / unit / 2
        part = Part("piana")
        white, pale, blue = "#ffffff", "#dcf3fc", "#b5e2f2"

        def edge(z):
            """Half of the width of the hull at the water: pointed in front, a little narrower at the stern."""
            t = (z + 15) / 30
            return half * (max(self.blunt, math.sin(math.pi / 2 * min(1, max(0, t) / .5)) ** .85) if t < .5 else 1 - .16 * max(0, (t - .6) / .4) ** 2)

        def streak(x1, z1, x2, z2, wide, layer, colour, sides=("up",), mirror=True):
            """One flat slat; the layers lie three hundredths of a block above each other."""
            low, high = .015 / unit, (.05 + layer * .032) / unit
            part.bar((x1, (low + high) / 2, z1), (x2, (low + high) / 2, z2), wide, high - low, colour, sides=sides, mirror=mirror)

        def wave(z):
            """Where the bow wave runs: it leaves the hull slowly and opens behind the stern."""
            return edge(min(z, 15)) + max(2.2, half * .3) * (.05 + .62 * max(0, min(1, (z + 15) / 14)) ** .7 + (max(0, z - 4) / 13) ** 1.45)

        along = [-15.8, -11.8, -7, -1, 6, 12.6, 18.6, 24.4, 30]
        for i, (a, b) in enumerate(zip(along, along[1:])):
            if a < 12:  # pale water between the hull and the wave, a white line at the hull
                gap = (wave(a) + wave(b) - edge(a) - edge(b)) / 2
                streak((edge(a) + wave(a)) / 2, a, (edge(b) + wave(b)) / 2, b + .3, gap + 1.2, .5 if i < 3 else 0, pale if i < 3 else blue)
                streak(edge(a) - .1, a + .4, edge(b) - .1, b + .4, (1.3, 1.2, .9, .7, .8)[i], 1.4, white, ("up", "east"))
            streak(wave(a), a, wave(b), b + .25, (1.3, 1.5, 1.3, 1.1, 1.3, 1.7, 1.4, .9)[i], 1.7 if i == 7 else 2.1, pale if i == 7 else white, ("up", "east"))
        for z, far, wide, colour in ((-13, 4.6, .9, white), (-8.4, 5, .8, pale), (-2.6, 5.4, .75, white), (4.4, 5, .7, pale), (10.6, 5.4, .8, white), (17, 6, .9, pale)):
            to = z + far  # tongues that break out of the wave
            streak(wave(z) + .3, z, wave(to) + .95, to, wide, 1, colour, ("up", "east"))
        for z, to, wide, colour, layer in ((14.8, 21.4, 1.5, pale, .7), (20.6, 26.6, 1.1, blue, .4)):
            streak(wave(z) - 1.4, z, wave(to) - 1.7, to, wide, layer, colour)
        if self.blunt:
            streak(half * .3, -15.6, half * self.blunt, -15.3, 1.3, 1, white)
        x = edge(15)
        # the wash: long strips side by side, which open like a fan and end where they like
        count = 5
        for k in range(count):
            at = (k + .5) / count * x * .92
            ends = (28.6, 24.4, 27.2, 22.4, 25.2)[k]
            streak(at, 13.6, at * 1.34, ends, x / count * 1.12, .25 + k % 2 * .3, (pale, blue)[k % 2])
        for k, (at, z, to) in enumerate(((.16, 14, 21.6), (.5, 14.4, 19.4), (.8, 14, 22.6), (.34, 22.4, 26.4))):
            streak(x * at, z, x * at * (1.3 if to > 22 else 1.18), to, max(.55, x * .11), 1.6, white)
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
    """An outboard motor; the place is the top of the stern, it hangs behind it. A small one that is steered by hand, a strong
    red one, and one out of a dream, in dark blue and gold with light in it."""
    def draw(p):
        hood, stripe, metal = (("#98a3b0", "#e8b23a", IRON), ("#d8402f", "#fff8ea", IRON_LIGHT), ("#2d3f7a", GOLD, GOLD))[level]
        w, high, back = 1.9 + level, 3.6 + level * 1.2, 2.8 + level
        low, dark, bright = shade(hood, .72), shade(hood, .86), shade(hood, 1.14)
        p.slat((-1.6, -3.6, -1.4), (1.6, 1, -.2), IRON_DARK, sides=kit.AROUND)  # the clamp and the leg
        p.slat((-.8, -8.4, -.2), (.8, 1, 1.8), dark if level else IRON, sides=kit.AROUND)
        p.slat((-1.5 - level * .3, -5.6, -.4), (1.5 + level * .3, -5, 3), metal)
        kit.rod(p, 2, (0, -7.2), -.6, 2.6, .95, low, metal, ends=("north", "south"), edges=4)
        p.slat((-.35, -10, -.2), (.35, -8, 1.8), IRON, (-14, 0, 0), sides=kit.AROUND)
        blades = 3 if level else 2
        for k in range(blades):  # the propeller
            turn = k * 360 / blades + 20
            p.slat((-.75, -7.2, 2.5), (.75, -4.7 - level * .1, 2.9), GOLD if level else IRON_LIGHT, (0, 0, turn), sides=("north", "south", "east", "west"), about=(0, -7.2, 2.7))
        kit.rod(p, 2, (0, -7.2), 2.6, 3.5, .6, GOLD_DARK if level else IRON_DARK, GOLD if level else IRON, ends=("south",), edges=4)
        # the hood: a dark tray, the body with a stripe, a top that slopes to the front
        p.slat((-w, .8, -2.8), (w, 2, back), low, sides=kit.AROUND + ("down",))
        p.slat((-w + .15, 2, -2.6), (w - .15, high, back - .2), hood, sides=kit.AROUND)
        p.slat((-w + .02, 2.5, -2.72), (w - .02, 3.4, back - .06), stripe, sides=kit.AROUND)
        p.slat((-w + .7, high - .5, -2.3), (w - .7, high + 1.1, back - .6), bright, (-7, 0, 0), sides=kit.OPEN)
        for side in (-1, 1):  # its round edges
            p.slat((side * (w - .75) - .75, high - .72, -2.55), (side * (w - .75) + .75, high + .78, back - .25), dark, (0, 0, 45), sides=("up", "east" if side > 0 else "west", "north", "south"))
        if level == 0:
            p.bar((0, 3, -2.4), (0, 4.4, -7), .8, .8, IRON_DARK)
        else:
            p.slat((-w + 1.1, high + .9, 0), (w - 1.1, high + 1.4, back - 1), stripe, (-7, 0, 0), sides=("up", "south"))
        if level == 2:
            glow = lit("#6fe9ff")
            p.slat((-w - .1, 4.1, -1.6), (w + .1, 4.8, back - 1.2), glow, sides=("east", "west"))
            p.slat((-1.6, 3.9, back - .25), (1.6, 4.9, back), glow, sides=("south",))
            for x in (-1, 1):
                p.bar((x * 2.6, high + .6, back - 1.6), (x * 3, high + 2.6, back + .8), .5, 1.2, GOLD, sides=("up", "south", "east", "west"))
    return thing(draw)


def fish(p, x, y, z, colour, lean, size=1):
    """A fish that stands on its head in the ice, so that one sees its tail."""
    at, dark = (x, y, z), shade(colour, .74)
    p.slat((x - size, y - 1, z - .55), (x + size, y + 2.6 * size, z + .55), {"": colour, "south": shade(colour, 1.12)}, (0, 0, lean), sides=kit.AROUND, about=at)
    for way in (-1, 1):
        p.slat((x - .55 + way * .5, y + 2.3 * size, z - .3 - way * .04), (x + .55 + way * .5, y + 4.2 * size, z + .3 + way * .04), dark,
               (0, 0, lean - way * 22), sides=("north", "south", "up", "east" if way > 0 else "west"), about=at)


def hold(level):
    """A box for the catch: wood, then a cool box, then gold, with more and more fish on the ice."""
    def draw(p):
        w, l, high = 3.9 + level, 2.9 + level // 2, 4.4 + level
        wall, low, trim = ((OAK[2], OAK[0], DARK[2]), ("#e6eef4", "#c9d6e0", "#3f86c6"), ("#fff6dd", "#e9d9ac", GOLD))[level]
        p.slat((-w, 0, -l), (w, high, l), {"": wall}, sides=kit.AROUND)
        p.slat((-w - .12, 0, -l - .12), (w + .12, 1.2, l + .12), low, sides=kit.AROUND)
        p.slat((-w - .1, high * .5, -l - .1), (w + .1, high * .5 + .8, l + .1), trim if level else OAK[0], sides=kit.AROUND)
        for x in (-w, w):  # corners and a rim
            for z in (-l, l):
                p.slat((x - .5, 0, z - .5), (x + .5, high + .1, z + .5), trim if level != 1 else low, sides=kit.AROUND)
        for z in (-l, l):
            p.slat((-w - .4, high, z - .55), (w + .4, high + .8, z + .55), trim, sides=("up", "east", "west", "south" if z > 0 else "north"))
        for x in (-w, w):
            p.slat((x - .55, high, -l), (x + .55, high + .8, l), trim, sides=("up", "east" if x > 0 else "west"))
        p.slat((-w, high - .6, -l), (w, high - .1, l), "#c9f3ff", sides=("up",))
        for k, (x, z, turn) in enumerate(((-.62, .3, 20), (.05, -.4, 50), (.6, .35, 10))):
            p.slat((x * w - .9, high - .5, z * l - .9), (x * w + .9, high + .45, z * l + .9), "#ffffff" if k % 2 else "#e4faff", (0, turn, 0), sides=("up", "north", "south"))
        some = (("#f56a8f", -14), ("#ffb52e", 12), ("#45c9f2", -4), ("#7fd06a", 16))[:(1, 3, 4)[level]]
        for k, (colour, lean) in enumerate(some):
            fish(p, (k + .5) / len(some) * (2 * w - 2.6) - w + 1.3, high, (.9 if k % 2 else -.7) * (len(some) > 1), colour, lean, .85 + .12 * (len(some) < 3))
        if level:
            p.slat((-1.1, high * .5 - .5, l + .1), (1.1, high * .5 + 1.4, l + .5), GOLD if level == 2 else IRON_LIGHT, sides=("south", "up", "east", "west", "down"))
    return thing(draw)


def lamp(level):
    """A lantern on a post, a big one out of brass, at last a small lighthouse."""
    def draw(p):
        high = 9 + level * 4
        if level < 2:
            metal, light = (IRON_DARK, GOLD)[level], WARM
            w = 1.7 + level * .7
            p.slat((-.7, 0, -.7), (.7, high, .7), DARK[2 + level], sides=kit.AROUND)
            p.slat((-1.3, 0, -1.3), (1.3, 1, 1.3), DARK[1], sides=kit.OPEN)
            if level:
                for y in (1, high * .5):
                    p.slat((-.95, y, -.95), (.95, y + .8, .95), GOLD, sides=kit.OPEN)
                for turn in (45, 135):
                    p.slat((-.3, high - 2.4, -2.1), (.3, high - 1.8, 2.1), GOLD_DARK, (0, turn, 0))
        else:
            metal, light, w = "#f4f1e6", lit("#fff3b0"), 2.5
            kit.rod(p, 1, (0, 0), 0, 1.4, 2.6, "#8a939e", "#98a3b0")
            kit.rod(p, 1, (0, 0), 1.2, high, 1.75, ("#f8f4ea", "#dfdacb"))
            for y in (3.6, 9.6):
                kit.rod(p, 1, (0, 0), y, y + 3.2, 1.9, ("#d8402f", "#b8332a"))
        tall = 3 + level * .8
        p.slat((-w - .3, high, -w - .3), (w + .3, high + .8, w + .3), metal)
        p.slat((-w + .5, high + .8, -w + .5), (w - .5, high + .8 + tall, w - .5), light, sides=kit.AROUND)
        for x in (-w, w):
            for z in (-w, w):
                p.slat((x - .3, high + .8, z - .3), (x + .3, high + .8 + tall, z + .3), metal, sides=kit.AROUND)
        roof = metal if level < 2 else "#d8402f"
        top = high + .8 + tall
        p.slat((-w - .5, top, -w - .5), (w + .5, top + .8, w + .5), roof)
        p.slat((-w * .62, top + .8, -w * .62), (w * .62, top + 1.7, w * .62), shade(roof, 1.12), sides=kit.OPEN)
        p.slat((-.5, top + 1.7, -.5), (.5, top + 2.6, .5), GOLD, sides=kit.OPEN)
    return thing(draw)


def sonar(level):
    """A low screen with a green picture of the deep and a fish on it, later with a dish; the captain looks over it."""
    def draw(p):
        body = ("#56626f", "#3f5674", "#2d3f7a")[level]
        trim, w, high = (IRON_LIGHT, WHITE, GOLD)[level], 2.9 + level, 5.8 + level * .8
        lean, about = (-14, 0, 0), (0, 2, 0)
        p.slat((-1.6, 0, -1.6), (1.6, .7, 1), IRON_DARK, sides=kit.OPEN)
        p.slat((-.7, .7, -.9), (.7, 2.6, .3), IRON, sides=kit.AROUND)
        p.slat((-w, 2, -1.9), (w, high, 0), body, lean, about=about)
        p.slat((-w - .1, high - .5, -2), (w + .1, high + .1, .25), trim, lean, about=about)
        p.slat((-w - .1, 1.9, -2), (w + .1, 2.4, .25), trim, lean, about=about)
        p.slat((-w + .5, 2.6, 0), (w - .5, high - .7, .12), "#0d3b2e", lean, sides=("south",), about=about)
        green, deep = lit("#59f7a1"), lit("#1f9d6a")
        far = w - .6
        for k, (a, b, y) in enumerate(((-1, -.4, .3), (-.4, .2, .75), (.2, .66, .45), (.66, 1, .95))):  # the ground
            p.slat((a * far, 2.6, 0), (b * far, 2.8 + y, .2), deep, lean, sides=("south",), about=about)
        y = 2.6 + (high - 3.3) * .66
        p.slat((-1.7, y - .62, 0), (.6, y + .62, .3), green, lean, sides=("south",), about=about)
        p.slat((-1.3, y + .1, 0), (-.95, y + .42, .36), "#0d3b2e", lean, sides=("south",), about=about)
        p.slat((.5, y - .3, 0), (1, y + .3, .27), green, lean, sides=("south",), about=about)
        p.slat((.9, y - .85, 0), (1.55, y + .85, .24), green, lean, sides=("south",), about=about)
        if level:
            p.slat((-.35, high - .3, -1.4), (.35, high + 1.2, -.8), IRON, sides=kit.AROUND)
            dish = GOLD if level == 2 else "#f8f4ea"
            p.slat((-1.1, high + .9, -1.7), (1.1, high + 2.4, -1.3), dish, (18, 0, 0))
            for way in (-1, 1):
                p.slat((way * 1.8 - .8, high + 1, -1.95), (way * 1.8 + .8, high + 2.3, -1.55), dish, (18, way * 24, 0))
            p.slat((-.3, high + 1.4, -3), (.3, high + 1.9, -1.6), "#ff5a46")
    return thing(draw)


def winch(level):
    """A drum with rope; then an arm with a hook, at last a golden crane."""
    def draw(p):
        frame, side = ((DARK[3], DARK[1]), ("#4f86b8", "#3a688f"), (GOLD, GOLD_DARK))[level]
        w, r = 2.9 + level, 2 + level * .35
        y = r + .9
        p.slat((-w - 1, 0, -2.2), (w + 1, .7, 2.2), side, sides=kit.OPEN)
        for x in (-w - .5, w + .5):  # two stands, like an A
            for way in (-1, 1):
                p.bar((x, .5, way * 1.7), (x, y + .5, way * .3), .7, .8, frame, sides=("east", "west", "south" if way > 0 else "north"))
        kit.rod(p, 0, (y, 0), -w, w, r * .86, [ROPE, ROPE_DARK])
        for x in (-w * .5, w * .4):
            kit.rod(p, 0, (y, 0), x - .5, x + .5, r * .98, shade(ROPE, 1.05))
        for x in (-w, w):  # two round cheeks
            for turn in (0, 45, 90, 135):
                p.slat((x - .15, y - r * 1.25, -r * .52), (x + .15, y + r * 1.25, r * .52), side, (turn, 0, 0), sides=("east", "west"))
        p.bar((w + 1, y, 0), (w + 1.7, y, 0), .6, .6, IRON_DARK, sides=("up", "north", "south", "down"))
        p.bar((w + 1.6, y - .3, 0), (w + 1.6, y + 2.6, 0), .6, .6, IRON_LIGHT)
        p.slat((w + 1.2, y + 2.2, -.4), (w + 2.8, y + 3, .4), "#d8402f")
        if level:
            high, far = 13 + level * 3, -10 - level * 2
            p.bar((0, .6, -1.9), (0, high - 1, -3), 1.3, 1.3, frame, sides=kit.AROUND)
            p.bar((0, high - 1.6, -2.6), (0, high + .4, far), 1.2, 1.2, frame)
            p.bar((0, high * .5, -2.4), (0, high - .8, far * .62), .6, .6, side, sides=("east", "west", "north", "south"))
            kit.rod(p, 0, (high - .4, far + .3), -.8, .8, 1, IRON, IRON_LIGHT, ends=("east", "west"), edges=4)
            p.bar((0, high - 6, far - .5), (0, high - .6, far - .5), .35, .35, ROPE, sides=kit.AROUND)
            hook = IRON_LIGHT if level < 2 else GOLD_LIGHT
            p.slat((-.7, high - 7, far - 1.2), (.7, high - 5.8, far + .2), "#d8402f" if level > 1 else IRON_DARK)
            p.slat((-.3, high - 8.6, far - .8), (.3, high - 7, far - .2), hook, sides=kit.AROUND + ("down",))
            p.slat((-.3, high - 9.1, far - .8), (.3, high - 8.5, far + 1.2), hook)
            p.slat((-.3, high - 8.6, far + .7), (.3, high - 7.7, far + 1.2), hook, sides=kit.OPEN)
    return thing(draw)


LEVELS = {"naped": (engine, (1, 3, 5)), "ladownia": (hold, (1, 3, 5)), "latarnia": (lamp, (1, 2, 3)),
          "echosonda": (sonar, (1, 2, 3)), "wyciagarka": (winch, (1, 3, 4))}


def outfit(ship, **places):
    for name, at in places.items():
        draw, levels = LEVELS[name]
        ship.fitted[name] = [(level, draw(i), THING, at) for i, level in enumerate(levels)]


# ---------------------------------------------------------------- files

def build(g):
    from PIL import Image

    table = {}
    for fleet, picture in FLEETS.items():
        cells.clear()
        for sculpt in importlib.import_module(f"lowisko_boats_{fleet}").SHIPS:
            write(g, sculpt(), picture, table)
        print(f"{picture}: {len(cells)} colours of 256")
        image = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
        for colour, i in cells.items():
            see = colour[7:9] if colour[0] == "#" else ""
            image.putpixel((i % 16, i // 16), (*rgb(colour), int(see or "ff", 16)))
        g.save(image, "textures", "item", FOLDER, picture + ".png")
    g.write_json(table, "lodki.json", base=os.path.join(HERE, "..", "lowisko", "src", "main", "resources"))


def write(g, ship, picture, table):
    """All files of one boat, and its row in the table of the game."""
    u = ship.unit
    row = table[ship.name] = {
        "length": round(ship.length * u, 3), "width": round(ship.width * u, 3),
        "seats": [[round(v * u, 3) for v in seat] for seat in ship.seats],
        "parts": [],
    }
    for name, place in ship.places.items():
        row[name] = [round(v * u, 3) for v in place]
    if ship.coats:
        row["coats"] = ship.coats
    colours = {"p": f"mchosting:item/{FOLDER}/{picture}"}
    faces, whole = 0, []
    for part in ship.parts:
        file = f"lodka_{ship.name}_{part.name}"
        shape = part.elements(u)
        whole += [(part, box) for box in shape]
        faces += sum(len(e["faces"]) for e in shape)
        g.write_json({"textures": colours, "elements": shape}, "models", "item", FOLDER, file + ".json", compact=True)
        still = shown(ship, file)
        looks = ship.fitted if part is ship.parts[0] else {}
        if looks:
            still = {"type": "minecraft:composite", "models": [still] + [fit(g, ship, name, part, colours) for name in looks]}
        g.write_json({"model": still}, "items", FOLDER, file + ".json", compact=True)
        if part is ship.parts[0]:
            row["fitted"] = [{"name": name, "level": level, "model": f"lodka_{ship.name}_{name}_{level}"}
                             for name in ship.fitted for level, *_ in ship.fitted[name]]
        row["parts"].append({"model": file, "motion": part.motion, "scale": round(16 * u, 4), "joint": [round(v * u, 4) for v in part.joint]})
    icon(g, ship, whole, colours)
    foam, size = ship.foam()
    foam.joint = (0, 0, 7)
    shape = foam.elements(size)
    file = f"lodka_{ship.name}_piana"
    g.write_json({"textures": colours, "elements": shape}, "models", "item", FOLDER, file + ".json", compact=True)
    g.write_json({"model": shown(ship, file)}, "items", FOLDER, file + ".json", compact=True)
    row["parts"].append({"model": file, "motion": "FOAM", "scale": round(16 * size, 4), "joint": [0, .02, round(7 * size, 4)]})
    print(f"{ship.name:10} {ship.length * u:5.1f} long  {faces:5} faces in {len(ship.parts)} parts and {sum(len(e['faces']) for e in shape)} of foam")


def shown(ship, file):
    """A model as the game shows it: with the colours of the player, or those of the shipyard."""
    paint = [{"type": "minecraft:custom_model_data", "index": i, "default": int(colour[1:], 16)} for i, colour in enumerate(ship.coats)]
    return {"type": "minecraft:model", "model": f"mchosting:item/{FOLDER}/{file}"} | ({"tints": paint} if paint else {})


def fit(g, ship, name, hull, colours):
    """The looks of one upgrade on this boat, each from a level on."""
    entries = []
    for level, thing, unit, at in ship.fitted[name]:
        file = f"lodka_{ship.name}_{name}_{level}"
        joint = [hull.joint[i] - at[i] for i in range(3)]
        shape = thing.elements(unit, ship.unit, joint)
        g.write_json({"textures": colours, "elements": shape}, "models", "item", FOLDER, file + ".json", compact=True)
        entries.append({"threshold": level, "model": shown(ship, file)})
    return {"type": "minecraft:range_dispatch", "property": "minecraft:custom_model_data", "index": UPGRADES.index(name),
            "entries": entries, "fallback": {"type": "minecraft:empty"}}


def icon(g, ship, whole, colours):
    """The boat small, for the hotbar and the shop: all its parts in one model."""
    moved = []
    for part, box in whole:
        at = dict(box)
        for key in ("from", "to"):
            at[key] = [v - 8 + part.joint[i] for i, v in enumerate(box[key])]
        if "rotation" in box:
            at["rotation"] = box["rotation"] | {"origin": [v - 8 + part.joint[i] for i, v in enumerate(box["rotation"]["origin"])]}
        moved.append(at)
    points = [corner for box in moved for corner in smooth.corners(box)]
    low, high = ([pick(p[i] for p in points) for i in range(3)] for pick in (min, max))
    k = 16 / max(b - a for a, b in zip(low, high))
    for box in moved:
        for at, key in [(box, "from"), (box, "to")] + ([(box["rotation"], "origin")] if "rotation" in box else []):
            at[key] = [round(8 + (v - (low[i] + high[i]) / 2) * k, 3) for i, v in enumerate(at[key])]
    file = f"lodka_{ship.name}"
    display = {"gui": {"rotation": [20, 215, 0], "scale": [1.05, 1.05, 1.05]},
               "ground": {"translation": [0, 3, 0], "scale": [.5, .5, .5]},
               "fixed": {"rotation": [0, 90, 0]},
               "firstperson_righthand": {"rotation": [0, 125, 0], "translation": [1, 3, 0], "scale": [.5, .5, .5]},
               "thirdperson_righthand": {"rotation": [0, 90, 0], "translation": [0, 3, 1], "scale": [.4, .4, .4]}}
    g.write_json({"textures": colours, "display": display, "elements": moved}, "models", "item", FOLDER, file + ".json", compact=True)
    g.write_json({"model": shown(ship, file)}, "items", FOLDER, file + ".json", compact=True)


if __name__ == "__main__":
    sys.path.insert(0, HERE)
    import generator
    import lowisko_boats  # not this copy of it: the files of the boats write their colours into that one

    lowisko_boats.build(generator)
