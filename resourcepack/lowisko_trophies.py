"""Wielkie Łowisko: the trophies that hang on a boat, one from every big fish (Java: lowisko/Trophy.java).

A trophy is one model on every boat. It looks to the north (-z), and z = 0 is the wall or the bow that it is nailed to. Most of
them hang on a round board, whose colours the game chooses: they show how good the trophy is. The heads are cut from the big fish
themselves (lowisko_giants.py), so that everybody knows at once whose they are; bones, tails and arms are made here with the same
tools. All of them share one picture of 16 by 16 colours.

Where they hang on each boat is in MOUNTS: a place and a direction for each, found on the finished models of the boats
(lowisko_boats.py), and goes into lowisko/src/main/resources/trofea.json.

Run it alone (python3 resourcepack/lowisko_trophies.py) to make only these files again.
"""
import json
import math
import os
import sys

import lowisko_boats as boats
import lowisko_boats_kit as kit
import lowisko_giants as giants
import lowisko_smooth as smooth
from lowisko_boats import coat, lit

FOLDER = "lowisko"
TABLE = os.path.join("..", "lowisko", "src", "main", "resources", "trofea.json")
RIM, BOARD = 0, 1  # what the game paints: the ring of the board and the board
LOOKS = {"zwykle": ("#a9793f", "#5b3a22"), "srebrne": ("#d5dee8", "#3f5674"), "zlote": ("#ffcb45", "#7a1f2b")}

# For every boat, the best place first: what it is called, where the nail is, which way the trophy looks (0 to the bow, 90 to the
# left side, 180 back; then up), and how big it is there. In blocks: x to the right of who looks ahead, y up from the water, the bow to -z.
MOUNTS = {
    "tratwa": [("Dziób", (0, .98, -1.69), 0, 0, .62)],
    "lodz": [("Dziób", (0, 1.02, -2.6), 0, 6, .62)],
    "ponton": [("Dziób", (0, .78, -2.2), 0, 8, .5)],
    "zaglowka": [("Dziób", (0, 1.08, -3.56), 0, 6, .62), ("Rufa", (-.62, 1.05, 3.56), 180, 0, .55)],
    "kuter": [("Dziób", (0, 1.5, -4.2), 0, 8, .85), ("Kabina", (.72, 3.2, 1.28), 0, 0, .68)],
    "skuter": [("Dziób", (0, .62, -1.5), 0, 14, .36)],
    "smocza": [("Pierś smoka", (0, 2.9, -5.02), 0, 0, .8), ("Rufa", (0, 2.3, 4.98), 180, 0, .8)],
    "motorowka": [("Dziób", (0, 1.12, -3.5), 0, 8, .6), ("Rufa", (.72, .82, 3.5), 180, 0, .5)],
    "parowiec": [("Dziób", (0, 1.5, -4.68), 0, 4, .85), ("Komin", (0, 4.1, 2.02), 0, 0, .85), ("Rufa", (.8, 1.2, 4.5), 180, 0, .7)],
    "trawler": [("Dziób", (0, 2.3, -5.16), 0, 14, .95), ("Kabina", (0, 4.75, -2.3), 0, 0, .85), ("Rama sieci", (0, 4.75, 4.6), 180, 0, .8)],
    "fregata": [("Dziób", (0, 1.75, -5.9), 0, 12, 1.15), ("Przedni maszt", (0, 3.05, -2.38), 0, 0, .95), ("Główny maszt", (0, 2.75, 1.67), 180, 0, .8), ("Rufa", (0, 2.2, 5.44), 180, 0, 1.25)],
    "podwodna": [("Wieża", (0, 2.2, -1.14), 0, 0, .6), ("Dziób", (0, 1.62, -3.7), 0, 20, .6), ("Rufa", (0, 1.55, 3.75), 180, 0, .6)],
    "scigacz": [("Dziób", (0, .92, -2.8), 0, 16, .5), ("Skrzydło", (0, 3.02, 3.3), 0, 0, .6)],
    "piracki": [("Przedni maszt", (0, 2.9, -2.37), 0, 0, 1), ("Główny maszt", (0, 2.72, .7), 180, 0, .8), ("Rufa", (0, 2.5, 5.0), 180, 0, 1.3),
                ("Lewa burta", (-2.0, 2.3, 3.72), 90, 0, .8), ("Prawa burta", (2.0, 2.3, 3.72), -90, 0, .8)],
    "widmo": [("Dziób", (0, 1.75, -5.9), 0, 12, 1.15), ("Przedni maszt", (0, 3.05, -2.38), 0, 0, .95), ("Główny maszt", (0, 2.75, 1.67), 180, 0, .8), ("Rufa", (0, 2.2, 5.44), 180, 0, 1.25)],
}

# Where the animals sit that sail along (lowisko_animals.py), the best place first: what it is called, where their paws are, which
# way they look (as above) and how big they are.
SPOTS = {
    "tratwa": [("Tratwa", (-.05, .63, -.6), 0, 1)],
    "lodz": [("Ławka", (-.2, .77, -.8), 0, .75)],
    "ponton": [("Dziób", (.65, .92, -1.3), 0, .72)],
    "zaglowka": [("Burta", (1.05, .99, 1.4), 0, 1.05)],
    "kuter": [("Pokład", (.8, .71, -1.8), 0, .74), ("Dach kabiny", (-1.0, 2.71, 2.98), 0, .72)],
    "skuter": [("Siodełko", (0, .82, 1.02), 0, .75)],
    "smocza": [("Pokład", (0, .82, 1.65), 0, 1)],
    "motorowka": [("Burta", (-.8, 1.3, -1.36), 0, .8)],
    "parowiec": [("Prawe koło", (2.0, 2.37, .3), 0, 1.15), ("Lewe koło", (-2.0, 2.37, .3), 0, 1.15)],
    "trawler": [("Dziób z prawej", (.97, 1.55, -2.9), 0, 1.15), ("Dziób z lewej", (-1.0, 1.55, -2.85), 0, 1.15)],
    "fregata": [("Rufa", (-.9, 2.15, 3.05), 0, 1), ("Dziób", (.1, 1.58, -4.2), 0, .9)],
    "podwodna": [("Wieżyczka", (0, 2.97, 1.64), 0, 1.05), ("Dziób", (.4, 1.53, -3.0), 0, .65)],
    "scigacz": [("Prawy pływak", (.9, 1.04, -1.8), 0, .9)],
    "piracki": [("Rufa", (-1.0, 1.98, 1.9), 0, 1), ("Pokład", (1.1, .72, -.9), 0, 1)],
    "widmo": [("Rufa", (-.9, 2.15, 3.05), 0, 1), ("Dziób", (.1, 1.58, -4.2), 0, .9)],
}

BONE, IVORY, SHADE, OLD, DARK = "#efe6cc", "#fff8e2", "#d3c49c", "#b3a076", "#2a2018"


class Trophy(giants.Giant):
    """What hangs on the wall. long: only for a head made of a skin, from its nose to the wall; see giants.Giant."""

    def __init__(self, long=40):
        super().__init__(long)
        self.part("c0")
        self.wall = 0.0  # where the wall is while it is made
        self.whole = set()  # what is drawn as it is, because it is known what one sees of it

    def lay(self, slat, mirror=False):
        self.parts["c0"] += [slat, slat.mirrored()] if mirror else [slat]

    def slat(self, low, high, colour, turn=(0, 0, 0), sides=smooth.SIDES, about=None, mirror=False):
        self.lay(smooth.Slat(low, high, colour, turn, sides, about), mirror)

    def bar(self, a, b, wide, thick, colour, roll=0, sides=smooth.SIDES, over=0, mirror=False):
        self.lay(smooth.bar(a, b, wide, thick, colour, roll, sides, over), mirror)

    def board(self, radius, deep=1.6):
        """The round board behind it, with a ring and four nails."""
        z, before = self.wall, len(self.parts["c0"])
        kit.rod(self, 2, (0, 0), z - deep, z, radius, coat(BOARD, .86, 1), coat(BOARD), ends=("north", "south"))
        self.whole |= {id(slat) for slat in self.parts["c0"][before:]}
        kit.ring(self, 2, (0, 0), z - deep - .9, z, radius, 1.7, coat(RIM), sides=("north", "up", "down"))
        for k in range(4):
            a = math.radians(45 + 90 * k)
            x, y = math.cos(a) * radius, math.sin(a) * radius
            self.slat((x - .7, y - .7, z - deep - 1.5), (x + .7, y + .7, z - deep), coat(RIM, .7), (0, 0, 45), ("north", "up", "down", "east", "west"))


def cut(sculpt, until, size, radius, drop=(), change=None, below=None):
    """The head of a big fish, as far as the place until, made so many times bigger, on a board. drop: colours of planks that
    are left out; below: planks whose middle is further down are left out as well."""
    g, fish = Trophy(), sculpt()
    thick = [s for s in fish.parts["c0"] if id(s) not in fish.scales and min(q - p for p, q in zip(s.low, s.high)) > .85]
    giants.close(thick, fish.inside, lambda p: fish.inside(p, "c0"), fish.lying)
    for slat in fish.parts["c0"]:
        tone = slat.tone(slat.sides[0]) if slat.sides else None
        if slat.about[2] > until or tone in drop or (below is not None and below(slat)):
            continue
        slat.low, slat.high, slat.about = (tuple((v - (until if i == 2 else 0)) * size for i, v in enumerate(p)) for p in (slat.low, slat.high, slat.about))
        paint = lambda c: c and (change(c) if change else bright(c))
        slat.colour = {side: paint(c) for side, c in slat.colour.items()} if isinstance(slat.colour, dict) else paint(slat.colour)
        g.lay(slat)
        g.whole.add(id(slat))
    g.board(radius)
    return g


def bright(colour):
    """A colour of the big fish; those that give light there do it here as well."""
    base, _, light = colour.partition("*")
    return lit(base) if light else base


# ---------------------------------------------------------------- the twelve

def sum_olbrzym():
    """Its broad head with the long whiskers."""
    fins = lambda s: s.about[1] < -1 and abs(s.about[0]) > 11.6 and s.about[2] > -24 or "#2f3524" in str(s.colour)
    g = cut(giants.sum_olbrzym, -13, .62, 8.4, below=fins)
    for x, y, z, places in ((5.6, .6, -14.6, ((2.6, 1.6, -2), (6, 1, -2.4), (9, -2.4, -1), (10.4, -6.4, 1.6))),  # its whiskers, long ones and short ones
                            (2.2, -4.4, -13.4, ((.3, -1.8, -.3), (0, -3.6, .2)))):
        g.horn([(x, y, z), *((x + a, y + b, z + c) for a, b, c in places)], (1.4, 1.1, .9, .7), "#49532f", tip="#7d8258")
    return g


def tunczyk():
    """The tail of the fastest fish: a blue sickle, and the small yellow fins before it."""
    g = Trophy()
    night, deep, blue, light = "#122a5c", "#1f4a9c", "#2a5cb8", "#5f9fe6"
    front = [(0, -1.4), (5.6, 2), (10, 7), (12.8, 12.4), (13.6, 17)]  # the edge of the sickle that cuts the water
    behind = [(0, 3.4), (3.4, 6), (6.6, 9.6), (9.8, 13.4), (13, 17)]
    for i in range(4):
        a, b = (giants.between((*front[k], 0), (*behind[k], 0), .5) for k in (i, i + 1))
        wide = (math.dist(front[i], behind[i]) + math.dist(front[i + 1], behind[i + 1])) / 2
        g.add((a[0], a[1], -3.6 - i * .5), (b[0], b[1], -4.1 - i * .5), wide * .96, 2.6 - i * .4, (0, 0, -1), {"out": (light, blue, blue, deep)[i], "": night}, giants.ALL, both=True)
        p, q = front[i], front[i + 1]
        g.add((*p, -3.7 - i * .5), (*q, -4.2 - i * .5), 1.5, 3.2 - i * .4, (0, 0, -1), deep if i < 3 else night, giants.ALL, both=True)
    for i, ((y0, w0), (y1, w1)) in enumerate((((-11.6, 3.6), (-8, 3)), ((-8, 3), (-4.4, 2.5)), ((-4.4, 2.5), (1.6, 3)))):  # the root of the tail
        g.add((0, y0, -3.6), (0, y1, -3.6), w0 + w1, 5.4 - i * .5, (0, 0, -1), {"out": (blue, deep, blue)[i], "": night}, giants.ALL)
    for i, y in enumerate((-10.4, -7.6, -5)):
        g.add((2.6 - i * .3, y - .8, -4), (6.4 - i * .8, y + 1.8, -4.6), 2.3 - i * .25, 1.3, (0, 0, -1), {"out": "#ffd23c", "": "#e8a81e"}, giants.ALL, both=True)
    g.add((0, -11, -6.2), (0, 1.4, -6), 1.1, .9, (0, 0, -1), "#8fc0f2", giants.PLATE)
    g.board(8.4)
    return g


def manta():
    """The whole ray flat on the wall, its wings with their stars open."""
    g = Trophy()
    top, mid, edge, royal, pale = "#1c1f4a", "#262a66", "#343a8c", "#8f6bff", "#f2f5ff"
    bow = lambda x, y: (x, y, -3.6 - (x / 15) ** 2 * 3.4)
    tips = [(16.4, 4.4), (16.2, 2.6), (12.6, -.2), (9, -2.6), (5.4, -5.6)]
    for i, tip in enumerate(tips):
        root = (1.6, 7.2 - i * 2.9)
        n = 2 if tip[0] > 9 else 1
        for k in range(n):
            a, b = (bow(*(p + (q - p) * t for p, q in zip(root, tip))) for t in (k / n, (k + 1) / n))
            g.add(a, b, 3.7, 1.8 - i % 3 * .16 - k * .2, (0, 0, -1), {"out": (mid, top)[i % 2], "": royal}, giants.ALL, both=True)
    line = [(2, 9.6), (7, 9), (12, 7), (16.6, 4.6)]
    for a, b in zip(line, line[1:]):
        g.add(bow(*a), bow(*b), 1.5, 2.3, (0, 0, -1), royal, giants.ALL, both=True)
    for i, (y0, y1, w) in enumerate(((10, 5, 4.6), (5, -1, 5.6), (-1, -6, 4), (-6, -8.4, 2.2))):
        g.add((0, y0, -4.2), (0, y1, -4.2), w, 3.4 - i * .3, (0, 0, -1), {"out": (edge, mid, edge, mid)[i], "": top}, giants.ALL)
    g.horn([(2, 9.4, -4.4), (2.9, 12, -5), (2.2, 14, -5.6)], (1.8, 1.5), royal)
    for i in range(3):
        g.add((0, -8 - i * 2.6, -4), (0, -10.8 - i * 2.6, -4 - i * .2), 1.3 - i * .2, 1.3 - i * .2, (0, 0, -1), royal if i % 2 else top, giants.ALL)
    star = coat(RIM)  # its stars are bronze, silver or gold
    for x, y, size in ((5.4, 5.6, .95), (9.6, 5, .75), (12.8, 3.4, .55), (7.6, 1.6, .7), (4.4, .6, .55), (10.6, 1.8, .5)):
        g.point((x, y, bow(x, y)[2] - 1.3), (0, 1, 0), (0, 0, -1), size, .5, star, "c0", True, ("out",))
    g.eye_at((2.5, 7.6, -5.8), 1.1, pale)
    g.board(11)
    return g


def rekin_mlot():
    """The hammer, with an eye at each end."""
    return cut(giants.rekin_mlot, -21, .62, 7.6)


def narwal():
    """Its horn, in ice that never melts."""
    g = Trophy()
    ice, cold, frost = lit("#aef0ff"), "#6fcdf0", "#e9fbff"
    n = 11
    for i in range(n):
        t, a = i / n, i * math.radians(26)
        z, wide = -1.6 - i * 2.75, 4.2 - i * .33
        up = lambda z: .008 * (z + 1.6) ** 2
        g.add((0, up(z), z), (0, up(z - 2.9), z - 2.9), wide, wide, (math.sin(a), math.cos(a), 0), "#d9bc80" if i % 2 else "#fff4d6", giants.FIN)
    for k, (turn, far, high, wide) in enumerate(((20, 4.6, 7.4, 2.6), (75, 4.4, 5.2, 2.2), (128, 4.8, 8.2, 2.8), (190, 4.4, 5, 2.2), (244, 4.8, 7, 2.5), (305, 4.4, 5.6, 2.3))):
        a = math.radians(turn)
        root, tip = (math.cos(a) * 2.6, math.sin(a) * 2.6, -1), (math.cos(a) * far * 1.25, math.sin(a) * far * 1.25, -1 - high)
        middle = giants.between(root, tip, .72)
        out = (math.cos(a), math.sin(a), 0)
        g.add(root, middle, wide, wide, out, (cold, frost)[k % 2], giants.STICK)
        g.add(giants.between(root, tip, .68), tip, wide * .58, wide * .58, out, ice, giants.FIN)
    g.board(7.6)
    return g


def orka():
    """Its head, black and white."""
    return cut(giants.orka, -21, .58, 8.6, below=lambda s: abs(s.about[0]) > 11.4 and s.about[1] < -4.6)


def murena():
    """A head out of lava stone that still glows."""
    return cut(giants.murena, -44, .92, 8.4, below=lambda s: s.about[1] > 9.4 and s.about[2] > -47)


def rekin_zar():
    """The fin on its back: stone with a burning edge."""
    g = Trophy()
    stone, rock, low = "#3a2c30", "#4a3a3e", "#241b1e"
    fire, hot = lit("#ff5a1c"), lit("#ffd35c")
    strips = [((-7, -7), (3.4, 12.6), 4.4), ((-3.6, -7.4), (4.6, 9), 4.4), ((0, -7.6), (5.4, 4.8), 4.2), ((3.4, -7.6), (7, 0), 4)]
    for i, (a, b, wide) in enumerate(strips):
        g.add((*a, -4), (*b, -4), wide, 3 - i * .22, (0, 0, -1), {"out": (rock, stone)[i % 2], "": low}, giants.ALL)
    for a, b, wide in (((-9, -7), (-4.6, 3), 1.8), ((-4.8, 2.6), (.2, 9.6), 1.7), ((0, 9.2), (4.4, 13.4), 1.5)):  # the burning edge
        g.add((*a, -4.1), (*b, -4.1), wide, 3.6, (0, 0, -1), fire, giants.ALL)
    for path in (((-5, -5), (-2.2, -.6), (-2.8, 3), (.6, 6.4)), ((0, -5.8), (1.4, -2.4), (.4, .8), (2.8, 3.8)), ((4.4, -6), (4, -3.2), (5.2, -.8))):  # cracks
        for a, b in zip(path, path[1:]):
            g.add((*a, -5.5), (*b, -5.5), .85, .7, (0, 0, -1), hot, giants.PLATE)
    for x, y, size in ((-8, -7.6, 3.4), (-3.6, -8.6, 4), (1.6, -8.8, 3.8), (6.6, -8, 3.6)):  # it stands on rocks
        g.slat((x - size / 2, y - size / 2, -6.4 - size * .2), (x + size / 2, y + size / 2, -1), (rock, stone)[int(size * 10) % 2], (0, 0, x * 6), ("north", "up", "east", "west", "down"))
    g.slat((-1.2, -8.2, -7.4), (.2, -7, -6.6), fire, (0, 0, 30), ("north", "up", "east", "west", "down"))
    g.board(8.4)
    return g


def kalamarnica():
    """Five arms that reach out of the board."""
    g = Trophy()
    red, deep, pale, bright_ = "#b8323f", "#7f1f34", "#f7b3a0", "#d9525a"
    for k, (turn, curl, long) in enumerate(((52, 1, 1.0), (128, -1, 1.06), (196, 1, .9), (270, -1, .98), (344, 1, .94))):
        a, places, n = math.radians(turn), [], 6
        for i in range(n + 1):
            t = i / n
            far = 2.6 + 11.6 * long * math.sin(min(1, t * 1.15) * math.pi / 2)
            side = curl * 5.4 * t ** 2.6
            z = -1.6 - 8.6 * math.sin(math.pi * min(1, t * .9)) - 1.2 * t
            places.append((math.cos(a) * far - math.sin(a) * side, math.sin(a) * far + math.cos(a) * side, z))
        for i, (p, q) in enumerate(zip(places, places[1:])):
            wide = 3.9 - i * .47
            out = (math.cos(a) * .5, math.sin(a) * .5, -1)
            g.add(giants.between(p, q, -.07), giants.between(p, q, 1.04), wide, wide, out, {"in": pale, "": (red, deep)[i % 2] if k % 2 else (bright_, red)[i % 2]}, giants.ALL)
            if 0 < i < 5:  # what it holds on with
                m = giants.between(p, q, .5)
                way = smooth.one(smooth.less(q, p))
                normal = smooth.one(tuple(n_ - w * smooth.dot(out, way) for n_, w in zip(out, way)))
                g.point(tuple(v + o * (wide / 2 + .1) for v, o in zip(m, normal)), way, normal, wide * .42, .5, pale, "c0", False, ("out", "end", "left", "right"))
    for wide, high in ((8, 4), (6.4, 6.4), (4, 8)):
        g.slat((-wide / 2, -high / 2, -4.6 - (8 - wide) * .05), (wide / 2, high / 2, -1), deep, sides=("north", "up", "down", "east", "west"))
    g.eye_at((0, .4, -4.9), 2.1, "#ffd25e", False)
    g.board(7.2)
    return g


def megalodon():
    """Its jaws, wide open, with two rows of teeth."""
    g = Trophy()
    white, back_row = "#ffffff", "#e4dcc4"
    for sign, wide, high, many, deep in ((1, 12.6, 11.4, 6, -6.4), (-1, 11.2, 10.6, 6, -7.4)):
        line = []
        for i in range(many + 1):  # half of the arch, from the hinge to the middle
            t = i / many
            a = math.pi / 2 * t
            line.append((wide * math.cos(a) ** .82, sign * (1.2 + high * math.sin(a) ** 1.05), -2 + deep * math.sin(a) ** 1.4))
        for i, (p, q) in enumerate(zip(line, line[1:])):
            out = (0, sign * .3, -1)
            last = i == many - 1
            g.add(giants.between(p, q, -.12), giants.between(p, q, 1.12), 3.6 - .3 * math.sin(math.pi * i / many), 2.7, out,
                  {"out": (BONE, IVORY)[i % 2], "": SHADE}, giants.ALL, both=True)
            middle = giants.between(p, q, .5)
            way = smooth.one(smooth.less(q, p))
            inward = smooth.one((-middle[0], -middle[1] * .9, 0))
            size = 2.5 if last or i == many - 2 else 2.2 - .28 * max(0, 2 - i)
            for lift, far, tone, shrink in ((.35, 1.5, white, 1), (-1.3, 1.1, back_row, .78)):
                at = tuple(m + n * far + (-lift if j == 2 else 0) for j, (m, n) in enumerate(zip(middle, inward)))
                g.point(at, inward, (0, 0, -1), size * shrink, 1.1, tone, "c0", True, giants.ALL)
            gum = tuple(m + n * 1.1 for m, n in zip(middle, inward))
            half = tuple(w * .58 * math.dist(p, q) for w in way)
            g.add(smooth.less(gum, half), tuple(a_ + b_ for a_, b_ in zip(gum, half)), 1.5, 3, out, "#b8434d", giants.ALL, both=True)
    g.add((12.6, -3.4, -2.6), (12.6, 3.6, -2.6), 3.6, 3.4, (0, 0, -1), {"out": SHADE, "": OLD}, giants.ALL, both=True)  # the hinges
    g.board(9.4, 1.2)
    return g


def pletwal():
    """Two of its giant ribs and a bone of its back."""
    g = Trophy()
    for i in range(7):
        t0, t1 = i / 7, (i + 1) / 7
        def rib(t):
            a = t * 2.35
            return 2.2 + 11.4 * math.sin(a) ** .9 * (1 - .25 * t), -5.6 + 21 * t, -3 - 7.5 * math.sin(t * math.pi * .8)
        p, q = rib(t0), rib(t1)
        wide = 3.7 - 2.1 * t0 ** 1.6
        g.add(giants.between(p, q, -.06), giants.between(p, q, 1.04), wide, wide * .92, (.3, 0, -1), {"out": (IVORY, BONE)[i % 2], "": (SHADE, OLD)[i % 2]}, giants.ALL, both=True)
    for i, y in enumerate((-9.4, -5.6, -1.8)):  # the back: bones with a wing to each side
        w = 5.4 - i * .5
        kit.rod(g, 1, (0, -4.2), y - 1.5, y + 1.5, w / 2, (BONE, SHADE), IVORY)
        g.add((w * .4, y, -4), (w * .4 + 4 - i * .7, y + 1.4, -3.4), 2, 1.5, (0, 0, -1), {"out": IVORY, "": SHADE}, giants.ALL, both=True)
        g.point((0, y, -7 + i * .2), (0, 1, 0), (0, 0, -1), 1.7 - i * .1, 1.6, SHADE, "c0", False, giants.ALL)
    blue = "#4a80a6"
    for i, (y, w) in enumerate(((-7.5, 6.4), (-3.7, 6))):
        kit.rod(g, 1, (0, -4.2), y - .4, y + .4, w / 2 - .5, (blue, "#3a6d92"), "#6fa3c6")
    g.board(8.4)
    return g


def lewiatan():
    """The skull with its horns; far back in its eyes there is still light."""
    g = Trophy(34)
    glow = lit("#7dffe4")
    gold, amber = "#f0c24e", "#b98326"
    t = lambda *points: [((z + 17) / 34, v) for z, v in points]
    # The skull: a long snout, a brow and a broad back.
    tone = giants.bands((-30, OLD), (0, SHADE), (34, BONE), (90, IVORY))
    g.skin(t((-17, 2.4), (-12, 4.2), (-7.4, 5.2), (-4.4, 8.6), (0, 10.6), (6, 10.4), (10, 8)), t((-17, -.6), (-10, -1.4), (-4, -2), (3, -4.6), (10, -5)),
           t((-17, 3.2), (-13, 4.6), (-7.4, 5.4), (-4, 8.4), (1, 10.2), (6, 9.6), (10, 7.6)), [-17, -14, -10.6, -7.2, -4.2, -.6, 3.4, 7, 10], (-50, -18, 14, 44, 70), tone, 2.5)
    g.slat((-3, -.4, -17.5), (3, 2.2, -16), SHADE, sides=("north", "up", "down", "east", "west"))
    for z, y, x, size in ((-15.4, 2.6, 2, 1.25),):  # nostrils
        g.point((x, y + .7, z), (0, .35, 1), (.35, 1, -.3), size, 1.2, DARK, "c0", True, ("out", "end", "left", "right"))
    # The holes of the eyes, deep and dark, with a spark in them, under a heavy brow.
    middle, out = g.on(-2.2, 14)
    for size, lift, colour in ((4.3, .5, OLD), (3.4, .8, DARK), (1.35, 1.25, glow)):
        c = tuple(m + o * (lift - .7) / 2 for m, o in zip(middle, out))
        half = tuple(v * size for v in smooth.one(smooth.less((0, 1, 0), tuple(o * out[1] for o in out))))
        g.add(smooth.less(c, half), tuple(p + q for p, q in zip(c, half)), size * 2, lift + .7, out, colour, giants.PLATE, "c0", True)
    g.add((9.6, 8.6, 1.6), (5.2, 5, -7.4), 3, 2.2, (.6, 1, -.2), {"out": gold, "": amber}, giants.ALL, "c0", True)
    g.add((9.4, -.6, 1.4), (6.2, -.6, -7), 2.4, 2, (1, .1, 0), {"out": IVORY, "": SHADE}, giants.ALL, "c0", True)  # the bones of its cheeks
    for z, high in ((-9.6, 2.2), (-6.4, 3), (-2.6, 3.8), (1.8, 4.6)):
        top = giants.curve(g.rings[0], (z + 17) / 34)
        g.add((z, top - .8), (z + 2.4, top + high), 1.9, 1.7, (1, 0, 0), {"end": IVORY, "": gold}, giants.FIN, "c0")
    # Its jaw hangs open.
    g.skin(t((-15, -8.2), (-8, -7.6), (0, -5), (8, -2)), t((-15, -10.4), (-8, -10.8), (0, -9), (8, -6)), t((-15, 3), (-11, 4.8), (-4, 6.6), (4, 8), (8, 7.6)),
           [-15, -11.4, -7.4, -3, 2, 8], (-50, -10, 24), giants.bands((-34, OLD), (6, SHADE), (30, BONE), (90, None)), 2.8)
    for a, b in zip((-15.4, -11.4, -7.4, -3), (-11.4, -7.4, -3, 2)):
        (x, y, z), (x2, y2, z2) = g.at(a, 14), g.at(b, 14)
        g.add((0, y - .2, z), (0, y2 - .2, z2), x + x2 - .2, .6, (0, 1, 0), "#6b5a3c", ("out",), "c0")
    g.slat((-7.4, -7, 1.6), (7.4, 1, 3), DARK, sides=("north",))
    g.teeth((6.2, -1.6, -3.6), (3.4, -.6, -15.6), 6, 1.35, (1, 0, .2), IVORY, True, long=.5)
    g.teeth((-2.4, -.4, -17), (2.4, -.4, -17), 3, 1.1, (0, 0, -1), IVORY, True, both=False, long=.3)
    g.teeth((6.4, -6.6, -4), (3.6, -7.8, -14), 5, 1.25, (1, 0, .2), IVORY, long=.4)
    g.horn([(3.2, 0, -16), (3.6, -2.6, -16.6), (3.4, -4.8, -16.2)], (1.8, 1.2), IVORY)
    # Horns.
    g.horn([(6, 9, 1), (8.6, 14, 3), (11.6, 17.4, 4.6), (14, 21, 3.6), (14.6, 24, .8)], (4.2, 3.5, 2.7, 1.8), lambda i: gold if i % 2 == 0 else amber, tip=IVORY)
    g.horn([(9, 4, 3), (14, 5, 4.4), (18, 8, 4), (20, 11.6, 1.8)], (3.3, 2.6, 1.7), lambda i: gold if i % 2 == 0 else amber, tip=IVORY)
    g.horn([(8, -4.4, 3), (12, -7, 3.6), (14.6, -10.6, 2)], (2.4, 1.6), amber, tip=gold)
    g.wall = 9.4
    g.board(12.4)
    return g


# ---------------------------------------------------------------- the five skulls from the bottom of the sea

def skull(bone=(BONE, IVORY, SHADE, OLD), hole=DARK, spark=None, teeth=IVORY, gold=(), patch=False, jaw=1.0):
    """A big round skull that grins. bone: its colour, the light and the dark one and the edges; spark: what shines in its eyes;
    gold: which of its teeth are golden, from left to right; patch: no left eye, there will be something over it."""
    g = Trophy(34)
    tone, light, shade, old = bone
    t = lambda *points: [((z + 17) / 34, v) for z, v in points]
    # The dome, from the forehead back to the wall.
    g.skin(t((-12.4, 6.9), (-11.2, 8.7), (-8.6, 10.2), (-4.6, 10.8), (0, 10)), t((-12.4, 2.6), (-11.2, .6), (-8.6, -2.2), (-4.6, -3.4), (0, -3.4)),
           t((-12.4, 5.4), (-11.2, 7.2), (-8.6, 8.7), (-4.6, 9.3), (0, 8.4)), [-12.4, -11.2, -8.8, -5, 0], (-40, -8, 22, 48, 72),
           giants.bands((-60, old), (-24, shade), (8, tone), (60, tone), (90, light)), 2.4)
    # The face is a mask with holes, and it is dark behind it.
    front = ("north", "up", "down", "east", "west")
    g.slat((-6, -3, -10.6), (6, 4.6, -9), hole, sides=("north",))
    g.slat((-6.2, 3.4, -12.9), (6.2, 6.8, -10.4), {"up": light, "down": old, "": tone}, sides=front)  # the brow
    g.slat((-1.25, -.9, -13.1), (1.25, 4, -10.4), {"": tone, "east": old, "west": old}, sides=front)
    for side in (1, -1):
        g.slat((side * 6.1, -2.6, -12.2), (side * 8.1, 4.4, -9.4), {"down": old, "": tone}, (0, side * 24, 0), front)  # beside the eyes
        g.slat((side * 1.2, -3.6, -12.8), (side * 7, -1.5, -10), {"up": light, "down": old, "": tone}, (0, 0, side * 7), front)  # the bones of the cheeks
        for x, y, turn in ((1.4, 3.3, 45), (6, 3.3, 45), (1.4, -1.3, 45), (6, -1.3, 45)):  # round corners of the holes
            g.slat((side * x - .9, y - .9, -12.6), (side * x + .9, y + .9, -10.6), tone, (0, 0, turn), front)
        if spark and not (patch and side > 0):
            g.slat((side * 3.7 - 1.05, .15, -11.5), (side * 3.7 + 1.05, 2.25, -10.4), spark, (0, 0, 45), ("north", "up", "down", "east", "west"))
    g.add((0, -.4, -13), (0, -2.9, -13), 1.5, .7, (0, 0, -1), hole, giants.PLATE)  # the nose
    for side in (1, -1):
        g.add((side * .3, -1, -12.95), (side * 1.35, -2.9, -12.8), 1.1, .7, (0, 0, -1), hole, giants.PLATE)
    # The teeth, and a jaw that hangs open a little.
    g.slat((-5, -5.2, -12.6), (5, -3, -8), {"down": old, "": tone}, sides=front)
    g.slat((-4.5, -9.4, -11.2), (4.5, -4.8, -7.6), hole, sides=("north", "east", "west"))
    many = 6
    for i in range(many):
        x = -4.3 + 8.6 * (i + .5) / many
        colour = "#ffc93c" if i in gold else teeth
        g.slat((x - .62, -6.9 + abs(x) * .06, -12.9 + abs(x) * .12), (x + .62, -5, -11.4), {"down": old, "": colour}, sides=front)
    low = -7.6 - 1.2 * jaw
    for i in range(many - 1):
        x = -3.7 + 7.4 * (i + .5) / (many - 1)
        g.slat((x - .64, low - .6, -12.2 + abs(x) * .14), (x + .64, low + 1.3, -10.8), {"up": light, "": teeth}, sides=front)
    g.slat((-4.4, low - 2.8, -12.2), (4.4, low - .4, -7), {"up": light, "down": old, "": tone}, sides=front)
    for side in (1, -1):
        g.slat((side * 3.9, low - 2.5, -11.4), (side * 6.3, low + .8, -6.4), {"down": old, "": tone}, (0, side * 26, side * 12), front)
        g.add((side * 5.6, low - .8, -7.8), (side * 7.2, -2.2, -6.6), 1.7, 3.4, (0, 0, -1), {"out": shade, "": old}, giants.ALL)  # up to the ears
    g.board(11.6)
    return g


def czaszka_pirata():
    """A captain who still wears his scarf, a patch and a golden tooth, before two bones."""
    red, dark, dot = "#c8323a", "#8f1f2b", "#fff1dc"
    g = skull(spark=lit("#ffd35c"), gold=(1,), patch=True)
    front = ("north", "up", "down", "east", "west")
    t = lambda *points: [((z + 17) / 34, v) for z, v in points]
    g.skin(t((-12.8, 8.1), (-11.6, 9.9), (-8.8, 11.4), (-4.6, 12), (0, 11.2)), t((-12.8, 5.4), (0, 5.4)), t((-12.8, 6.2), (-11.6, 8), (-8.8, 9.5), (-4.6, 10.1), (0, 9.2)),
           [-12.8, -11.6, -9, -5, 0], (-2, 26, 50, 74), giants.bands((-60, None), (12, dark), (60, red), (90, "#dc4a4c")), 2.4)
    g.slat((-6.6, 5, -13.5), (6.6, 6.7, -11.5), {"up": red, "down": dark, "": "#dc4a4c"}, sides=front)  # its hem
    for side in (1, -1):
        g.add((side * 6.2, 5.85, -12.8), (side * 9.6, 5.85, -7), 1.7, 1.2, (side, 0, -.6), "#dc4a4c", giants.ALL)
        g.add((side * 9.5, 5.85, -7.4), (side * 9.7, 5.85, -.6), 1.7, 1.1, (side, 0, 0), red, giants.ALL)
    for x, y, z in ((-3.4, 8.6, -12.1), (.4, 9.6, -11.6), (4, 8.4, -12.2), (-1.4, 11.2, -8.8), (3, 11, -8.8)):
        g.point((x, y, z), (0, 1, 0), (0, .55, -1), .75, .5, dot, "c0", False, ("out",))
    g.slat((-10.8, 4.6, -6.6), (-8.8, 7, -4), dark, (0, 0, 20), front)  # the knot and its ends
    for a, b, wide in (((-10.2, 5.4, -5.2), (-13.4, 1.4, -5.6), 2.4), ((-10, 6, -4.6), (-14, 5, -4), 2)):
        g.add(a, b, wide, .7, (0, .2, -1), red, giants.ALL)
    # The patch over an eye, with its strap.
    g.slat((1.7, -1, -13.4), (5.9, 3.4, -12.4), "#231d22", (0, 0, 4), front)
    g.slat((2.3, -1.9, -13.4), (5.2, -.4, -12.5), "#231d22", (0, 0, 4), front)
    g.add((-6.4, 5.2, -13), (2.4, 2.6, -13.2), .8, .5, (0, 0, -1), "#231d22", giants.PLATE)
    g.add((5.4, 2.4, -13.2), (8.2, 3.4, -10.4), .8, .5, (.5, 0, -1), "#231d22", giants.PLATE)
    # Two bones behind it.
    for side in (1, -1):
        a, b = (side * -11.6, -11.4, -2.6), (side * 11.6, 10.4 if side > 0 else 10.4, -2.4)
        g.add(a, b, 2.5, 2, (0, 0, -1), {"out": BONE, "": SHADE}, giants.STICK)
        for x, y in ((side * -12.6, -10.4), (side * -10.8, -12.6), (side * 12.6, 9.4), (side * 10.8, 11.8)):
            g.slat((x - 1.5, y - 1.5, -4), (x + 1.5, y + 1.5, -1.2), {"down": SHADE, "": IVORY}, (0, 0, 45 * side), front)
    return g


def czaszka_koralowa():
    """It has lain in the warm lagoon for so long that a reef grows on it."""
    g = skull(("#f6d9d2", "#fff0ea", "#e2b5ae", "#b9837f"), "#3a2030", lit("#7dffe4"), "#fff6f0")
    pink, red, orange, purple = "#ff6f91", "#e8474f", "#ff9a4a", "#b277e8"
    def coral(root, tips, wide, tone, light):
        x, y, z = root
        for far in tips:
            last = root
            for i, (dx, dy, dz) in enumerate(far):
                to = (x + dx, y + dy, z + dz)
                end = i == len(far) - 1
                g.add(giants.between(last, to, -.08), to, wide * (1 - .2 * i), wide * (1 - .2 * i), (0, 0, -1), {"end": light, "": light if end else tone}, giants.ALL)
                last = to
    coral((3.6, 8.6, -7), (((1, 3.4, -.4), (.4, 6.6, -1)), ((1.4, 3, 0), (4, 5.4, -.6), (4.4, 8, -1)), ((1.4, 2.6, .2), (4.6, 3, .4), (7, 5, .2))), 2, red, pink)
    coral((-3.4, 9.2, -6.6), (((-.6, 3, 0), (.6, 6, -.4), (0, 8.4, -1)), ((-1, 2.6, 0), (-3.6, 4.6, 0), (-4, 7.4, -.6)), ((-1.2, 2.2, 0), (-5, 2.4, .4))), 1.9, "#f2783a", orange)
    coral((-8, 3.4, -4.4), (((-2.4, 1, 0), (-4.6, 3, -.4)), ((-2.6, .4, 0), (-5.4, -.6, -.2))), 1.5, "#8f55cc", purple)
    # A starfish on its forehead, and shells where nobody sweeps.
    for k in range(5):
        a = math.radians(90 + 72 * k + 12)
        c = (2.4, 6.6, -13.1)
        g.add(c, (c[0] + math.cos(a) * 2.5, c[1] + math.sin(a) * 2.5, c[2] + .5), 1.35, .8, (0, 0, -1), {"out": orange, "": "#d9652c"}, giants.ALL)
    g.point((2.4, 6.6, -13.4), (0, 1, 0), (0, 0, -1), .75, .5, "#ffd08a", "c0", False, ("out",))
    for x, y, z, size in ((-6.6, -1.8, -12.2, 1.3), (-5.2, -3, -12.6, .9), (6.7, 5.2, -11.6, 1.1), (4.4, -11, -12, 1)):
        kit.rod(g, 2, (x, y), z - 1, z + 1.4, size, ("#e9e2d2", "#c9bfa8"), "#6b5d50", ends=("north",))
    for places in (((-5.6, -9.4, -10.6), (-6.6, -12.4, -10.4), (-5.9, -15.2, -10.2)), ((4.6, -10.4, -11.4), (5.6, -13, -11), (5, -15.2, -10.8))):  # weed
        for i, (a, b) in enumerate(zip(places, places[1:])):
            g.add(giants.between(a, b, -.1), b, 1.7 - i * .4, .6, (0, 0, -1), ("#2f9468", "#4cc48c")[i], giants.ALL)
    return g


def czaszka_wikinga():
    """An old warrior of the fjord with his helmet and a beard in two braids."""
    g = skull(spark=lit("#8fe9ff"), jaw=.4)
    iron, steel, dark, gold, amber = "#8d9aa8", "#b9c5d0", "#566270", "#f0c24e", "#b98326"
    front = ("north", "up", "down", "east", "west")
    t = lambda *points: [((z + 17) / 34, v) for z, v in points]
    g.skin(t((-13.4, 8.6), (-12, 10.8), (-9, 12.6), (-4.8, 13.4), (0, 12.6)), t((-13.4, 5), (0, 5)), t((-13.4, 6.4), (-12, 8.4), (-9, 10), (-4.8, 10.6), (0, 9.8)),
           [-13.4, -12, -9, -5, 0], (-2, 26, 50, 74), giants.bands((-60, None), (12, iron), (60, steel), (90, iron)), 2.4)
    g.slat((-7, 4.4, -14.2), (7, 6.4, -11.6), {"down": amber, "": gold}, sides=front)  # its golden edge, and the bar over the nose
    for side in (1, -1):
        g.add((side * 6.6, 5.4, -13.4), (side * 10.3, 5.4, -7), 2, 1.4, (side, 0, -.6), {"in": amber, "": gold}, giants.ALL)
        g.add((side * 10.2, 5.4, -7.4), (side * 10.3, 5.4, -.6), 2, 1.2, (side, 0, 0), gold, giants.ALL)
        for x, z in ((3.4, -14.3),):
            g.point((side * x, 5.4, z), (0, 1, 0), (0, 0, -1), .8, .5, "#fff3b0", "c0", False, ("out",))
    g.slat((-1.15, -1.6, -14.2), (1.15, 5, -12.8), {"": gold, "east": amber, "west": amber}, sides=front)
    g.add((0, 6.2, -13.8), (0, 12.9, -9), 1.8, 1, (0, .6, -1), {"out": gold, "": amber}, giants.ALL)  # and over the top
    g.add((0, 12.7, -9.4), (0, 13.6, -.6), 1.8, 1, (0, 1, 0), {"out": gold, "": amber}, giants.ALL)
    g.horn([(9.2, 8.2, -5), (13.4, 9.4, -5.4), (16.6, 12.6, -6.4), (17.4, 16.8, -7.6), (15.8, 20.4, -8.4)], (4, 3.4, 2.7, 1.9), lambda i: ("#e9dcc0", "#d8c8a4")[i % 2], tip="#5b4a3a")
    g.horn([(8.6, 7.9, -4.9), (9.9, 8.4, -5.05)], (4.8,), gold)
    # The beard.
    hair, red = "#d9762e", "#b4561f"
    for i, (x, long) in enumerate(((-3.4, 5), (-1.7, 6), (0, 6.6), (1.7, 6), (3.4, 5))):
        g.add((x, -9.6, -11.8), (x * .8, -9.6 - long, -11.4), 2.1, 1.7, (0, 0, -1), (hair, red)[i % 2], giants.ALL)
    for side in (1, -1):
        for k in range(4):
            y = -9.4 - k * 2.6
            g.slat((side * (5.4 + k * .35) - 1.35, y - 2.4, -10.8), (side * (5.4 + k * .35) + 1.35, y + .3, -8.4), (hair, red)[k % 2], (0, 0, side * (14 if k % 2 else -10)), front)
        g.slat((side * 6.1 - 1.55, -17.2, -11), (side * 6.1 + 1.55, -16, -8.2), {"down": amber, "": gold}, sides=front)
        g.add((side * 6.1, -17, -9.6), (side * 6.3, -20, -9.6), 1.6, 1.5, (0, 0, -1), hair, giants.ALL)
    return g


def czaszka_plonaca():
    """Out of the fire under the volcano, and it still burns."""
    fire, hot, red = lit("#ff7a1c"), lit("#ffd35c"), lit("#ff4a1a")
    g = skull(("#40343a", "#54454b", "#2f262b", "#201a1e"), lit("#ff5a1c"), lit("#fff0a0"), "#e8d9c4")
    for path in (((-4.4, 9.2, -11.6), (-2.6, 7.6, -13.1), (-3.6, 5.4, -13.2)), ((5.2, 8.6, -11.6), (4, 6.4, -13.1)), ((-6, -9.4, -11.4), (-4, -10.8, -12.4), (-1.6, -9.9, -12.5))):
        for a, b in zip(path, path[1:]):  # cracks that glow
            g.add(a, b, .8, .6, (0, .1, -1), hot, giants.PLATE)
    flames = ((0, 10.4, -6.4, 9, 4.6), (-3.6, 10, -6.8, 6.6, 4), (3.8, 9.8, -6.6, 7.4, 4), (-7, 7.4, -5.4, 6, 3.4), (7.2, 7.2, -5.6, 5.4, 3.4), (-1.8, 9.8, -9.4, 5, 3), (2.2, 9.8, -9.2, 4.2, 2.8))
    for i, (x, y, z, high, wide) in enumerate(flames):
        lean = (-1) ** i * 1.4 + x * .16
        a, b, c = (x, y - 1, z), (x + lean, y + high * .52, z + .8), (x + lean * .2 + x * .1, y + high, z + 1.4)
        g.add(a, b, wide, wide * .7, (0, 0, -1), (red, fire)[i % 2], giants.ALL)
        g.add(giants.between(a, b, .82), c, wide * .62, wide * .46, (0, 0, -1), (fire, hot)[i % 2], giants.ALL)
        g.point(c, (0, 1, 0), (0, 0, -1), wide * .3, wide * .3, hot, "c0", False, giants.ALL)
    for side, y in ((1, 2.6), (-1, 3)):
        g.add((side * 9, y, -4.4), (side * 11.4, y + 3.4, -4.4), 2.6, 1.8, (0, 0, -1), fire, giants.ALL)
        g.point((side * 11.8, y + 4.2, -4.4), (0, 1, 0), (0, 0, -1), 1.3, 1.2, hot, "c0", False, giants.ALL)
    return g


def czaszka_krysztalowa():
    """Cut out of one stone by those who lived in the city under the storm."""
    g = skull((lit("#a99bff"), lit("#d9d2ff"), lit("#8272e8"), lit("#5f4fc4")), "#2a1f66", lit("#ffffff"), lit("#f1edff"))
    clear, ice, deep = lit("#e6fbff"), lit("#8fdcff"), lit("#6f7cf0")
    for turn, far, high, wide in ((20, 9.4, 7, 2.8), (58, 10, 9.4, 3.2), (122, 10, 8.6, 3), (160, 9.4, 7.4, 2.8), (208, 9.2, 6, 2.4), (332, 9.2, 6.4, 2.6)):  # stones that grow around it
        a = math.radians(turn)
        out = (math.cos(a), math.sin(a), 0)
        root, tip = (out[0] * (far - 2), out[1] * (far - 2), -1.4), (out[0] * (far + high * .8), out[1] * (far + high * .8), -1.4 - high * .55)
        middle = giants.between(root, tip, .68)
        g.add(root, middle, wide, wide, (0, 0, -1), (ice, deep)[turn % 4 // 2], giants.STICK)
        g.add(giants.between(root, tip, .62), tip, wide * .62, wide * .62, (0, 0, -1), clear, giants.FIN)
    g.point((0, 7.4, -13), (0, 1, 0), (0, 0, -1), 1.9, 1.2, lit("#ffffff"), "c0", False, giants.ALL)  # a star on its forehead
    g.point((0, 7.4, -13), (1, 0, 0), (0, 0, -1), 1.2, 1.5, ice, "c0", False, giants.ALL)
    return g


def eye_at(self, middle, size, ring, both=True):
    """An eye that looks to the front."""
    x, y, z = middle
    for grow, lift, colour in ((1.35, 0, ring), (1, .3, giants.EYE)):
        self.slat((x - size * grow, y - size * grow, z - lift - .4), (x + size * grow, y + size * grow, z + 1), colour, sides=("north", "up", "down", "east", "west"), mirror=both)
    self.slat((x - size * .7, y + size * .1, z - 1), (x - size * .1, y + size * .7, z), giants.SHINE, sides=("north",), mirror=both)


Trophy.eye_at = eye_at

TROPHIES = {"sum_olbrzym": sum_olbrzym, "tunczyk": tunczyk, "manta": manta, "rekin_mlot": rekin_mlot, "narwal": narwal, "orka": orka, "murena": murena,
            "rekin_zar": rekin_zar, "kalamarnica": kalamarnica, "megalodon": megalodon, "pletwal": pletwal, "lewiatan": lewiatan,
            "czaszka_pirata": czaszka_pirata, "czaszka_koralowa": czaszka_koralowa, "czaszka_wikinga": czaszka_wikinga,
            "czaszka_plonaca": czaszka_plonaca, "czaszka_krysztalowa": czaszka_krysztalowa}


def shape(name):
    """The boxes of a trophy, with the wall at 8 in the file; only the sides that one can see."""
    g = TROPHIES[name]()
    slats = g.parts["c0"]
    for slat in slats:
        slat.low, slat.high, slat.about = (tuple(v - (g.wall if i == 2 else 0) for i, v in enumerate(p)) for p in (slat.low, slat.high, slat.about))
    thick = [s for s in slats if id(s) not in g.scales and id(s) not in g.whole]
    giants.close(thick, lambda p: False, lambda p: False, g.lying)
    slats = [s for s in slats if s.sides]
    giants.apart(slats)
    out = []
    for slat in slats:
        box = smooth.element(slat, boats.face)
        if any(slat.tone(side) in boats.GLOW for side in slat.sides):
            box["light_emission"] = 15
        out.append(smooth.within(box))
    return out


def build(g):
    from PIL import Image

    boats.cells.clear()
    picture = f"mchosting:item/{FOLDER}/trofea"
    paint = [{"type": "minecraft:custom_model_data", "index": i, "default": int(colour[1:], 16)} for i, colour in enumerate(LOOKS["zwykle"])]
    for name in TROPHIES:
        boxes = shape(name)
        g.write_json({"textures": {"p": picture, "particle": picture}, "elements": boxes}, "models", "item", FOLDER, f"trofeum_{name}.json", compact=True)
        g.write_json({"model": {"type": "minecraft:model", "model": f"mchosting:item/{FOLDER}/trofeum_{name}", "tints": paint}}, "items", FOLDER, f"trofeum_{name}.json", compact=True)
        print(f"{name:12} {len(boxes):4} boxes {sum(len(b['faces']) for b in boxes):5} faces")
    print(len(boats.cells), "colours of 256")
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    for colour, i in boats.cells.items():
        image.putpixel((i % 16, i // 16), (*boats.rgb(colour), 255))
    g.save(image, "textures", "item", FOLDER, "trofea.png")
    place = lambda name, at, yaw, pitch, scale: {"name": name, "at": list(at), "yaw": yaw, "pitch": pitch, "scale": scale}
    table = {"trophies": {boat: [place(*one) for one in places] for boat, places in MOUNTS.items()},
             "animals": {boat: [place(name, at, yaw, 0, scale) for name, at, yaw, scale in places] for boat, places in SPOTS.items()}}
    with open(os.path.join(os.path.dirname(os.path.abspath(__file__)), TABLE), "w", encoding="utf-8") as file:
        rows = lambda places: ",\n".join(f'    "{boat}": {json.dumps(row, ensure_ascii=False)}' for boat, row in places.items())
        file.write("{\n" + ",\n".join(f'  "{kind}": {{\n{rows(places)}\n  }}' for kind, places in table.items()) + "\n}\n")


if __name__ == "__main__":
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import generator

    build(generator)
