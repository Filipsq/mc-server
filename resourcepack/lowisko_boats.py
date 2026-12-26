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
            assert all(-16 <= v <= 32 for v in start + end), f"{self.name} is too big for a model: {start} {end}"
            box = {"from": start, "to": end, "faces": faces}
            if colour in GLOW:
                box["light_emission"] = 15
            out.append(box)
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


# ---------------------------------------------------------------- the boats

def tratwa():
    """Barrels and planks tied together, with a sail out of an old blanket."""
    s = Ship("tratwa", 1 / 12, 48, 36)
    h = s.part("kadlub", (0, 9, 0))
    for side in (-1, 1):
        for k in (-1, 0, 1):
            tint = OAK if (k + side) % 2 else tones("#8e6236", .86, .94, 1, 1.07)
            barrel(h, 2, (side * 11.5, -.5), k * 16 - 7, k * 16 + 6, 5.4, tint)
    for i, x in enumerate(range(-18, 18, 4)):
        ends = (-24 + int(noise(i, 1, 1) * 4), 23 - int(noise(i, 2, 1) * 4))
        wood = (PINE, OAK, tones("#b58a5a", .9, .97, 1.04), tones("#8f6a44", .9, 1, 1.08))[int(noise(i, 5, 2) * 4)]
        tone = planks(wood, 17, i)
        h.put(x, 5, ends[0], x + 3, 6, ends[1], lambda a, b, c, tone=tone, x=x: shade(tone(x, 0, c), .8) if a == x + 3 else tone(x, 0, c))
    for z in (-19, 17):  # beams across, tied with rope
        h.put(-19, 7, z, 18, 8, z + 1, planks(DARK, 12, 3, 0))
        for x in (-16, -8, 0, 8, 15):
            h.put(x, 5, z - 1, x, 9, z + 2, ROPE if x % 2 else ROPE_DARK)
    barrel(h, 1, (0, 9), 7, 13, 5.2)  # the seat
    h.put(-4, 14, 5, 3, 14, 12, lambda x, y, z: "#b8463a" if (x + z) % 2 else "#c9574a")
    h.put(10, 7, 6, 15, 11, 12, planks(PINE, 9, 4))  # a crate and a coil of rope
    h.put(11, 11, 7, 14, 11, 11, "#3d2c1c")
    h.put(12, 11, 8, 12, 12, 10, "#7fb4c9")
    h.put(13, 11, 9, 13, 11, 10, "#9cc7d6")
    h.tube(1, (-12.5, 10.5), 7, 8, 3.8, lambda a, o, y: ROPE if y == 8 else ROPE_DARK, 1.6)
    h.both(16, 9, 17, 17, 12, 18, DARK[1])

    m = s.part("zagiel", (-7, 30, -8), "SAIL")
    m.put(-8, 7, -9, -7, 48, -8, planks(DARK, 11, 5, 1))
    m.put(-19, 44, -11, 4, 45, -10, planks(DARK, 9, 6, 0))
    cloth = {}
    for y in range(26, 44):
        belly = round(3.2 * math.sin(math.pi * (y - 25) / 19))
        hem = -18 + (y % 5 == 0), 3 - (y % 7 == 3)
        for x in range(hem[0], hem[1] + 1):
            c = CREAM if (x + 40) % 6 else "#dccda6"
            if 30 <= y <= 36 and -16 <= x <= -10:
                c = "#c8503a" if y not in (30, 36) and x not in (-16, -10) else "#8f3427"
            if 36 <= y <= 41 and -4 <= x <= 1:
                c = "#4a7fb5" if y not in (36, 41) and x not in (-4, 1) else "#31597f"
            if 27 <= y <= 30 and -5 <= x <= -1:
                c = "#e2b23e"
            cloth[x, y, -11 - belly] = c
            if belly and (x, y, -10 - belly) not in cloth:
                cloth[x, y, -10 - belly] = shade(c, .9)
    m.cubes.update(cloth)
    m.put(-18, 8, -12, -18, 26, -12, ROPE)
    m.put(3, 8, -12, 3, 26, -12, ROPE)
    m.put(-8, 49, -9, -7, 49, -8, GOLD)

    o = s.part("ster", (0, 14, 24), "RUDDER")
    o.put(-1, 13, 8, 0, 14, 38, planks(PINE, 14, 7))
    o.put(-1, 10, 39, 0, 17, 47, planks(OAK, 9, 8))
    s.seats = [(0, 15, 9)]
    return s


SHIPS = (tratwa,)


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
            row["parts"].append({"model": file, "motion": part.motion, "scale": round(16 * u, 4),
                                 "joint": [round(v * u, 4) for v in part.joint]})
        icon(g, ship, whole)
        print(f"{ship.name:10} {ship.length * u:5.1f} long  {faces:5} faces in {len(ship.parts)} parts")
    print(len(cells), "colours of 256")
    for name in ("lodz", "zaglowka", "kuter", "parowiec", "fregata", "widmo"):
        table.setdefault(name, table["tratwa"])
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
