"""Jak złowić Lewiatana: everything that is drawn on the open sea (Java: Scenery.java and the Acts), first of all the four events.

Złota Ławica: a crowd of little golden fish that swims as one, the gulls above it. Tonący Galeon: the frigate as an old ship
on fire, its flames and what floats around it. Deszcz Gwiazd: a star, its tail and the light on the water. Wielki Wir: foam
that lies on the slope of the funnel (Funnel.java has the same formula), the dark below it and the mist above.

Around an event lies a line of floats that shows how far it reaches. Between the events: the rings that show how far groundbait
works and where the birds are, and the small silver fish in them.

The game draws no water behind anything translucent that is over it: one looks down to the ground of the sea there. So
whatever lies on the water is solid, and a glow lies UNDER it, where the water is drawn over it.

All of them share one picture of 16 by 16 colours. Things that go somewhere point to -z here, which the game turns to +z.

Run it alone (python3 resourcepack/lowisko_events.py) to make only these files again.
"""
import math
import os
import sys

import lowisko
import lowisko_boats as boats
from lowisko import FOLDER, SIDES, noise
from lowisko_boats import DARK, OAK, PINE, Ship

PICTURE = "paleta_eventy"
MOST = 850  # faces of one model
FAINT = 26  # what is fainter than this the game does not draw at all
# The birds, and every Groundbait of the game: the colours are those of Groundbait.java.
RINGS = {"ptaki": ("#ffffff", "#8fdcff", 235), "okruszki": ("#fff0c8", "#e8c48a", 235), "konfetti": ("#fff3a0", "#ffd84a", 235),
         "mgielka": ("#ffd5dc", "#ff9aa8", 235), "kule": ("#ffc48a", "#e08a3c", 235), "halibut": ("#c8fff2", "#5fe0c8", 235),
         "melisa": ("#efffd0", "#9be05a", 235)}
# The line of floats around an event. The falling stars have none: their circles show where to cast.
FLOATS = {"lawica": ("#fff3c0", "#ffb71f"), "galeon": ("#ffd9a8", "#f0641e"), "wir": ("#f2fffb", "#35c4ae")}
COLOURS = {"lawica": ("#fff3c0", "#ffc93c"), "galeon": ("#ffe0b0", "#ff7a2c"), "gwiazdy": ("#f0e6ff", "#a47cff"), "wir": ("#dcfff6", "#3fd8c0")}

palette = lowisko.Palette()


def put(cubes, x1, y1, z1, x2, y2, z2, colour):
    for x in range(x1, x2 + 1):
        for y in range(y1, y2 + 1):
            for z in range(z1, z2 + 1):
                cubes[x, y, z] = colour(x, y, z) if callable(colour) else colour


def piece(low, high, colour, sides=tuple(SIDES), turn=None):
    """One box, counted in cubes from the middle of the model."""
    box = {"from": [round(8 + v, 3) for v in low], "to": [round(8 + v, 3) for v in high],
           "faces": {side: {"texture": "#p", "uv": palette.uv(colour)} for side in sides}}
    if "*" in colour:
        box["light_emission"] = int(colour.partition("*")[2])
    if turn:
        box["rotation"] = {"origin": [8 + v for v in turn[0]], "axis": turn[1], "angle": turn[2]}
    return box


def sheet(squares, thick=.25, sides=("up", "down")):
    """Squares that lie flat, each at its own height: {(x, z): (y, colour)}. Nobody sees their edges."""
    elements, left = [], dict(squares)
    for x, z in sorted(left):
        if (x, z) not in left:
            continue
        look, long, wide = left[x, z], 1, 1
        while left.get((x, z + long)) == look:
            long += 1
        while all(left.get((x + wide, z + i)) == look for i in range(long)):
            wide += 1
        for a in range(wide):
            for i in range(long):
                del left[x + a, z + i]
        elements.append(piece((x, look[0], z), (x + wide, look[0] + thick, z + long), look[1], sides))
    return elements


WALLS = ("north", "south", "east", "west")


def column(light, deep):
    """Light that hangs in the sky above the place, to be seen from the next island: three shells of glass, faint at the top. Down
    where one sees it in front of the sea it is one solid needle."""
    elements, steps, high = [], 16, 3
    elements.append(piece((-.22, -24, -.22), (.22, 2 * high - 24, .22), light + "*15", WALLS))
    for half, colour, solid in ((2, "#ffffff", 165), (4.5, light, 85), (8, deep, 50)):
        for step in range(2, steps):
            part = (step + .5) / steps
            wide = round(half * (.07 + .93 * min(1, part / .62) ** 1.6), 2)
            shine = round(solid * min(1, (1 - part) / .5) / 12) * 12
            if shine >= FAINT:
                low = step * high - 24
                elements.append(piece((-wide, low, -wide), (wide, low + high, wide), f"{colour}~{shine}*15", WALLS))
    return elements


UNDER = -3  # a glow is so many cubes under the water, as models on the water are never drawn higher or lower than they are


def disc(light, deep, solid, reach=24):
    """Light under the water: brightest in the middle."""
    squares = {}
    for x in range(-reach, reach):
        for z in range(-reach, reach):
            r = math.hypot(x + .5, z + .5) / reach
            if r > 1:
                continue
            part = (1 - r) ** 1.2 * (1 if noise(x // 2, 0, z // 2, 6) < .75 else .7)
            shine = round(part * 6) / 6 * solid
            if shine >= FAINT:
                squares[x, z] = (0, f"{light if r < .35 else deep}~{round(shine)}*15")
    return sheet(squares)


def aura(light, deep, solid, reach=24):
    """A glow in the water that gets stronger to its rim, with soft waves in it."""
    squares = {}
    for x in range(-reach, reach):
        for z in range(-reach, reach):
            r = math.hypot(x + .5, z + .5) / reach
            if r > 1:
                continue
            swell = .5 + .5 * math.sin(r * 21)
            shine = round(min(1, .2 + .68 * r ** 2.6 + .16 * swell * r) * 6) / 6 * solid
            squares[x, z] = (UNDER, f"{light if r > .86 else deep}~{round(shine)}*15")
    return sheet(squares, sides=("up",))


def dashes(many, radius, long, wide, high, colours):
    """A dashed line around the middle. Every second dash has the next colour."""
    elements = []
    half = many // 2
    for i in range(half):
        # A dash and the one across from it: the game turns nothing by more than a quarter.
        for across, out in enumerate((radius, -radius)):
            colour = colours[(i + across * half) % len(colours)]
            elements.append(piece((-long / 2, 0, out - wide / 2), (long / 2, high, out + wide / 2), colour, ("up", *WALLS),
                                  ((0, 0, 0), "y", round(i * 180 / half - 90, 3))))
    return elements


def ring(light, deep, solid):
    """How far something works: foam on the line, which can be seen from a boat, and a glow in the water inside."""
    return aura(light, deep, solid) + dashes(26, 23.4, 3.4, 1.1, 3, (light + "*15", deep + "*15"))


def herbs(seed, leaves=22, flowers=9):
    """What floats inside the ring of the groundbait that calms: leaves of lemon balm and their small white flowers."""
    elements = []
    for i in range(leaves + flowers):
        angle, away = i * 2.399963 + noise(i, 1, 0, seed), 3.5 + 16 * math.sqrt((i + .5) / (leaves + flowers))
        x, z, high = away * math.cos(angle), away * math.sin(angle), .3 + .05 * (i % 4)
        lies = ((x, 0, z), "y", (-45, -22.5, 0, 22.5, 45)[int(noise(i, 2, 0, seed) * 5)])
        if i % 3 == 1 and i // 3 < flowers:
            shapes = ((.9, .3, "#ffffff*15"), (.3, .9, "#ffffff*15"), (.32, .32, "#ffd84a*15"))
        else:
            leaf = ("#5fb83e*15", "#9be05a*15", "#4a9c33*15")[i % 3]
            shapes = ((1.9, .45, leaf), (1.15, .95, leaf), (1.6, .1, "#efffd0*15"))
            if noise(i, 3, 0, seed) < .5:
                shapes = tuple((b, a, colour) for a, b, colour in shapes)
        for step, (wide, long, colour) in enumerate(shapes):
            elements.append(piece((x - wide, 0, z - long), (x + wide, high + step * .06, z + long), colour, ("up",), lies))
    return elements


# The line of floats: a quarter of it is as big as a model may be. Act.java counts with both numbers.
RIM_RADIUS, RIM_MIDDLE = 44.5, 21.4


def floats(light, deep):
    """A quarter of the line around an event, with its middle near the corner of the model. Every float has a stripe."""
    elements, many = [], 8
    for i in range(many):
        for low, high, wide, long, colour in ((0, 4, 1.7, 5.2, deep), (.6, 4.6, 1.1, 3.4, light)):
            elements.append(piece((RIM_RADIUS - RIM_MIDDLE - wide / 2, low, -RIM_MIDDLE - long / 2), (RIM_RADIUS - RIM_MIDDLE + wide / 2, high, -RIM_MIDDLE + long / 2),
                                  colour + "*15", ("up", *WALLS), ((-RIM_MIDDLE, 0, -RIM_MIDDLE), "y", round(-(i + .5) * 90 / many, 3))))
    return elements


# ---------------------------------------------------------------- Złota Ławica

GOLD = ("#ffc62e*15", "#ff9f12*15", "#ffdc5c*15")
# Three colours for the bodies, one for the belly and the nose, one for the tail.
GOLDEN = (*GOLD, "#fff6c8*15", "#ff9a1c*15")
SILVER = ("#b9d2e6", "#9fbdd6", "#d6e8f5", "#ffffff", "#6f94b5")


def crowd(seed, many=15, tones=GOLDEN):
    """Many little fish that swim the same way."""
    cubes, spots, n = {}, [], 0
    while len(spots) < many:
        n += 1
        x, y, z = (round((noise(n, axis, 0, seed) - .5) * reach) for axis, reach in ((1, 40), (2, 24), (3, 38)))
        if any(abs(x - a) < 5 and abs(y - b) < 5 and abs(z - c) < 9 for a, b, c in spots):
            continue
        spots.append((x, y, z))
        put(cubes, x, y - 1, z - 2, x + 1, y + 1, z + 2, tones[n % 3])
        put(cubes, x, y, z - 4, x + 1, y, z - 3, tones[3])
        put(cubes, x, y - 1, z - 1, x + 1, y - 1, z + 1, tones[3])
        put(cubes, x, y - 1, z + 4, x, y + 1, z + 4, tones[4])
        put(cubes, x, y, z + 3, x, y, z + 3, tones[4])
    return lowisko.model(cubes, palette, PICTURE)["elements"]


def gull(side):
    """Half a gull with its wing: both halves roll against each other, and it flies."""
    white, low, wing, tip = "#ffffff", "#d3dee7", "#9fb3c4", "#26323f"
    a, b = (0, 1) if side > 0 else (-2, -1)
    cubes = {}
    put(cubes, a, 0, -5, b, 2, 5, lambda x, y, z: low if y == 0 else white)
    put(cubes, a, 1, -8, b, 3, -6, white)
    put(cubes, a if side < 0 else a + 1, 2, -8, b if side > 0 else b - 1, 2, -8, tip)
    inner = 0 if side > 0 else -1
    put(cubes, inner, 1, -10, inner, 1, -9, "#ffb02e")
    put(cubes, a, 1, 6, b, 1, 8, white)
    for out in range(2, 19):
        x = out if side > 0 else -1 - out
        start = -4 + (out > 9) * (out - 9) // 2
        for z in range(start, start + (6 if out < 8 else 5 if out < 13 else 3)):
            cubes[x, 2 + (out > 5) + (out > 10), z] = tip if out > 15 else wing if z < start + 3 else white
    return lowisko.model(cubes, palette, PICTURE)["elements"]


# ---------------------------------------------------------------- Tonący Galeon

CHAR = ("#17110f", "#221814", "#2e201a")
EMBER = ("#ff7a1c*15", "#ffb03a*15", "#e0441a*15")
BROWN = ["#2a1a12", "#4a2f1d", "#57391f", "#644325"]


def shining(colour):
    return colour + "*15" if colour in boats.GLOW else colour


def burnt(name, cubes):
    """What years at sea and an hour of fire leave: rags, holes with glowing rims and black wood."""
    sail = name in ("fok", "grot")
    cloth = {"#cdbb92", "#b7a47a"}
    gone = set()
    for x, y, z in cubes:
        if sail and cubes[x, y, z] in cloth:
            rag = noise(x // 2, y // 2, 0, 41) * .5 + noise(x // 4, y // 4, 0, 42) * .5
            hem = min((y - 16) % 12, 9) / 9
            if rag < .3 + .16 * (1 - hem) + (.14 if name == "grot" and x > 2 else 0):
                gone.add((x, y, z))
    out = {}
    for (x, y, z), colour in cubes.items():
        if (x, y, z) in gone:
            continue
        if sail and colour in cloth:
            rim = any((x + a, y + b, c) in gone for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)) for c in range(z - 1, z + 2))
            wide = any((x + a, y + b, c) in gone for a in range(-2, 3) for b in range(-2, 3) for c in range(z - 1, z + 2))
            colour = EMBER[int(noise(x, y, 0, 43) * 3)] if rim and noise(x // 3, y // 3, 0, 44) < .55 else CHAR[2] if rim else "#7d6a4c" if wide else colour
        elif not colour.endswith("*15"):
            hot = noise(x // 3, y // 3, z // 4, 45)
            # The fire sits in the middle of the ship and at its stern.
            if hot < (.42 if -6 < z < 14 else .2):
                colour = CHAR[int(noise(0, y // 2, z // 4, 46) * 3)] if noise(x, y, z // 2, 47) > .025 else EMBER[int(noise(x, y, z, 48) * 3)]
        out[x, y, z] = colour
    return out


ANCHOR = ("....##....", "...#..#...", "....##....", "..######..", "#...##...#", "##..##..##", ".##.##.##.", "...####...")


def galleon():
    """Two masts, a castle at the stern and a figure under the bowsprit, all out of cubes: a fire can eat them one by one."""
    hull, trim, cloth, mark, light = BROWN, "#a8792c", ("#cdbb92", "#b7a47a"), "#15131a", boats.WARM
    s = Ship("galeon", 11 / 46, 46, 17)
    h = s.part("kadlub", (0, 9, 0))
    def side(x, y, z, t):
        if y <= -1: return hull[0]
        if y in (3, 6): return trim
        return hull[1 + int(noise(0, y, z // 7) * 3)]
    h.hull(46, 8, lambda t: -4 + 4 * max(0, .3 - t) * 3, 3,
           lambda t: 5 + 9 * max(0, .4 - t) + (5 if t > .72 else 0), side,
           lambda x, y, z: PINE[x // 2 % 3], bow=.42, stern=.86, rail=trim)
    h.put(-6, 4, 10, 5, 7, 21, hull[2])  # the castle, its deck and its lit windows
    h.put(-6, 8, 10, 5, 8, 21, OAK[1])
    for x in (-5, -2, 1, 4):
        h.put(x, 5, 9, x, 6, 9, light)
    h.put(-1, 4, 9, 0, 7, 9, DARK[1])
    for x in (-5, -2, 1, 4):
        h.put(x, 4, 22, x, 6, 22, light)
    for z in (-10, -5, 0, 5):  # guns
        h.both(7, 4, z, 8, 4, z + 1, "#15181d")
    h.both(1, 9, 17, 5, 9, 20, "#7d2b22")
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
        m.put(-1, 4, z - 1, 0, tall, z, DARK[2])
        m.put(-1, tall + 1, z, -1, tall + 3, z + 4, mark)
        for low, high, half in ((16, 25, wide), (28, tall - 2, wide - 3)):
            m.put(-half - 1, high + 1, z - 2, half, high + 1, z - 2, DARK[3])
            for y in range(low, high + 1):
                belly = round(2.4 * math.sin(math.pi * (y - low + 1) / (high - low + 3)))
                for x in range(-half, half):
                    c = cloth[0] if x // 4 % 2 else cloth[1]
                    if low == 16 and 17 <= y <= 24 and -5 <= x < 5 and ANCHOR[24 - y][x + 5] == "#":
                        c = mark
                    m.cubes[x, y, z - 3 - belly] = c
    return s


def wreck():
    """The galleon after the fire; the joints are those of WreckAct.java, in cubes of the ship."""
    ship = galleon()
    models = {}
    for part in ship.parts:
        cubes = {p: shining(colour) for p, colour in part.cubes.items()}
        cubes = burnt(part.name, cubes)
        if part.name == "kadlub":
            # Two shots went through its side, and a piece of the rail is gone.
            for x, y, z in [p for p in cubes]:
                if abs(x + .5) > 5 and (math.hypot(y - 2, z + 1) < 3.2 or math.hypot(y - 5, z - 15) < 2.6) or y > 5 and x > 0 and -4 < z < 3:
                    del cubes[x, y, z]
            put(cubes, -6, 3, -3, 5, 3, 2, lambda x, y, z: EMBER[int(noise(x, z, 0, 49) * 3)] if noise(x, z, 1, 50) < .3 else CHAR[1])
        if part.name == "grot":  # the black flag
            put(cubes, 0, 39, 7, 0, 46, 17, "#1c1922")
            put(cubes, 0, 38, 6, 0, 47, 6, BROWN[0])
            for y, row in enumerate((".#...#.", "..#.#..", "...#...", "..###..", ".#####.", ".#.#.#.", ".#####.", "..###..")):
                for z, mark in enumerate(row):
                    if mark == "#":
                        cubes[0, 39 + y, 8 + z] = "#f1ead8"
        cubes = {tuple(p[i] - part.joint[i] for i in range(3)): colour for p, colour in cubes.items()}
        # The hull has too many faces for one model: its front and its back are two that move as one.
        halves = {"kadlub": lambda z: z < 0, "rufa": lambda z: z >= 0} if part.name == "kadlub" else {part.name: lambda z: True}
        for name, mine in halves.items():
            models[f"event_galeon_{name}"] = lowisko.model({p: c for p, c in cubes.items() if mine(p[2])}, palette, PICTURE)["elements"]
    return models


def flame(seed):
    cubes = {}
    for x in range(-6, 6):
        for z in range(-6, 6):
            r = math.hypot(x + .5, z + .5)
            high = 21 * max(0, 1 - r / 6.2) ** .8 * (.55 + .75 * noise(x // 2, 0, z // 2, seed))
            for y in range(int(high)):
                up = y / 21
                hot = r / 6 + up * .9
                cubes[x, y, z] = "#fff3b0~235*15" if hot < .42 else "#ffc83c~215*15" if hot < .72 else "#ff8a1e~190*15" if hot < 1.02 else "#e8431a~150*15"
    return lowisko.model(cubes, palette, PICTURE)["elements"]


def cask():
    cubes = {}
    for z in range(-7, 7):
        fat = 5.2 - .028 * z * z
        for x in range(-6, 6):
            for y in range(-6, 6):
                if math.hypot(x + .5, y + .5) <= fat:
                    iron = z in (-5, 4) or z in (-2, 1)
                    lid = z in (-7, 6)
                    cubes[x, y, z] = "#4b535f" if iron else "#a67a44" if lid else ("#7a4d28", "#8a5a30", "#6d4422")[int(noise(x // 2, y // 2, 0, 51) * 3)]
    return lowisko.model(cubes, palette, PICTURE)["elements"]


def crate():
    cubes = {}
    def wood(x, y, z):
        edge = sum(v in (-6, 5) for v in (x, y, z))
        return "#5f3d20" if edge >= 2 else ("#a97b45", "#b98a50", "#9c6f3c")[(y + 6) // 4]
    put(cubes, -6, -6, -6, 5, 5, 5, wood)
    return lowisko.model(cubes, palette, PICTURE)["elements"]


def coffer():
    """A chest with an open lid and gold that shines."""
    cubes = {}
    def side(x, y, z):
        return "#e8b23a" if abs(x + .5) > 6 or y in (-5, 0) or abs(z + .5) > 4 and abs(x + .5) < 1.6 else "#6b3a1e" if (y + z) % 3 else "#7c4624"
    put(cubes, -8, -5, -5, 7, 0, 4, side)
    put(cubes, -7, 0, -4, 6, 0, 3, lambda x, y, z: GOLD[int(noise(x, z, 0, 52) * 3)])
    put(cubes, -5, 1, -3, 4, 1, 2, lambda x, y, z: GOLD[int(noise(x, z, 1, 52) * 3)])
    put(cubes, -2, 2, -2, 2, 2, 1, "#fff6c8*15")
    put(cubes, -8, 1, 4, 7, 7, 6, lambda x, y, z: "#e8b23a" if abs(x + .5) > 6 or y in (1, 7) else "#6b3a1e")
    return lowisko.model(cubes, palette, PICTURE)["elements"]


def planks():
    elements = []
    for x, long, tone, angle in ((-6, 17, "#7c5430", 3), (-1.6, 21, "#8f6338", -4), (3, 14, "#6a4526", 7)):
        elements.append(piece((x, -1, -long), (x + 4, .6, long - 4), tone, turn=((x, 0, 0), "y", angle)))
    elements.append(piece((-7, .6, -6), (8, 1.8, -3), "#54361d"))
    elements.append(piece((-2, .6, 2), (0, 5, 3.4), CHAR[1], turn=((-1, 0, 2), "z", 15)))
    return elements


def spar():
    """A broken mast with a rag of its sail."""
    elements = [piece((-1.6, -1.6, -23), (1.6, 1.6, 20), "#5b3a22"), piece((-.8, -1, 20), (1, .6, 23.5), "#a67a44"), piece((-14, -.8, -12), (13, .8, -10.4), "#4a2f1d")]
    for x, long in ((-11, 14), (-7, 19), (-3, 11), (4, 17), (8, 9)):
        elements.append(piece((x, -.5, -10.4), (x + 4, 0, -10.4 + long), "#cdbb92" if long % 2 else "#b7a47a"))
    return elements


# ---------------------------------------------------------------- Deszcz Gwiazd

def star():
    """A star with six long rays: white in the middle, violet at the tips."""
    cubes = {}
    for x in range(-15, 15):
        for y in range(-15, 15):
            for z in range(-15, 15):
                far = sum(abs(v + .5) ** .62 for v in (x, y, z))
                if far < 14.5 ** .62 + 1.0:
                    r = math.hypot(x + .5, y + .5, z + .5)
                    cubes[x, y, z] = "#ffffff*15" if r < 5.5 else "#fff2c4*15" if r < 9.5 else "#c9a8ff*15"
    return lowisko.model(cubes, palette, PICTURE)["elements"]


def galaxy():
    """A quarter of the wheel of stars that turns high above the rain, only seen from below: a bright heart and an arm that
    fades to its end. Four of them, turned against each other, are the whole of it."""
    squares = {}
    for x in range(48):
        for z in range(48):
            r = math.hypot(x + .5, z + .5) / 48
            if r > .99:
                continue
            angle = math.atan2(z + .5, x + .5) + 2.3 * math.log(max(.08, r))
            arm = abs(math.cos(angle * 2))
            spark, cloud = noise(x, 1, z, 95), noise(x // 3, 0, z // 3, 96) * .6 + noise(x // 6, 1, z // 6, 97) * .4
            thin = 1 - r * .28
            if r < .11:
                colour = "#ffffff~250"
            elif r < .17 + .04 * cloud:
                colour = "#fff2c4~225"
            elif spark > .982:
                colour = "#ffffff~235"
            elif arm > 1.0 - .1 * thin * (.4 + cloud):
                colour = "#efe4ff~210" if r < .5 else "#c4a8ff~175" if r < .78 else "#8f6cff~120"
            elif arm > 1.06 - .42 * thin * (.35 + cloud):
                colour = "#a47cff~120" if r < .55 else "#6a50e0~85" if r < .85 else "#4a3cc0~50"
            elif r < .3:
                colour = "#6a50e0~85"
            else:
                continue
            squares[x - 24, z - 24] = (0, colour + "*15")
    return sheet(squares, 1.2, ("down",))


def tail():
    """The light behind a falling star. The star is at its front end (-z), 24 cubes before the middle."""
    elements = []
    for half, colour, solid in ((1.5, "#ffffff", 235), (3.2, "#e6d4ff", 130), (5.6, "#9a78ff", 70)):
        for step in range(12):
            left = 1 - step / 12
            shine = round(solid * left ** 1.4)
            if shine < FAINT:
                continue
            r = half * (.25 + .75 * left)
            elements.append(piece((-r, -r, -24 + step * 4), (r, r, -20 + step * 4), f"{colour}~{shine}*15", ("up", "down", "east", "west") + (("north",) if step == 0 else ())))
    return elements


def circle():
    """Where a star has fallen: 'cast here'. The outer rim is 23.5 cubes from the middle, which is Stars.WIDE."""
    lines, glow = {}, {}
    for x in range(-24, 24):
        for z in range(-24, 24):
            r, angle = math.hypot(x + .5, z + .5), math.atan2(z + .5, x + .5)
            ray = abs(math.sin(angle * 4))
            if 21 <= r <= 23.6:
                lines[x, z] = (0, "#ffffff*15" if r < 22.4 else "#c4a8ff*15")
            elif 16.4 <= r <= 17.6 and int((angle + math.pi) / math.pi * 12) % 2:
                lines[x, z] = (0, "#fff2c4*15")
            elif r < 15.5 - 9 * ray ** .55:
                lines[x, z] = (0, "#fff2c4*15" if r < 5 else "#e6d4ff*15")
            elif r < 21:
                glow[x, z] = (UNDER, f"#8f6cff~{round(125 + 15 * (r // 7))}*15")
    return sheet(lines) + sheet(glow, sides=("up",))


def shaft():
    """Rays of light that stand on the circle of a star, thinner and darker to their tips. They are solid, as there is water behind them."""
    elements, many = [], 9
    for i in range(many):
        # A ray and the one across from it: the game turns nothing by more than a quarter.
        for across, out in enumerate((23.1, -23.1)):
            low, tall = 0, 24 * (.35 + .65 * noise(i, across, 0, 91))
            for part, half, colour in ((.34, .45, "#ffffff"), (.36, .32, "#dcc8ff"), (.3, .18, "#a47cff")):
                elements.append(piece((-half, low, out - half), (half, low + part * tall, out + half), colour + "*15", ("up", *WALLS),
                                      ((0, 0, 0), "y", round(i * 180 / many - 90, 3))))
                low += part * tall
    return elements


def dust(seed, colours, many=26):
    """Little lights in the air."""
    elements = []
    for i in range(many):
        x, y, z = ((noise(i, axis, 0, seed) - .5) * 46 for axis in (1, 2, 3))
        half = .28 + .3 * noise(i, 4, 0, seed)
        elements.append(piece((x - half, y - half, z - half), (x + half, y + half, z + half), colours[i % len(colours)] + "*15"))
    return elements


def wave(light, deep):
    """A ring that runs over the water: a crest, and behind it a glow in the water."""
    crest, glow = {}, {}
    for x in range(-24, 24):
        for z in range(-24, 24):
            r = math.hypot(x + .5, z + .5)
            if 22.4 < r <= 23.6:
                crest[x, z] = (0, f"{light}*15")
            elif 19 <= r <= 22.4:
                glow[x, z] = (UNDER - 1, f"{deep}~{150 if r > 20.8 else 90}*15")
    return sheet(crest) + sheet(glow, sides=("up",))


# ---------------------------------------------------------------- Wielki Wir

RIM, DEEP, POWER = 8.0, 6.5, 1.9  # the funnel, in blocks: the same numbers as in Funnel.java


def slope(r):
    return -DEEP * max(0, 1 - r / RIM) ** POWER


def foam(inner, outer, middle, arms, wind, thick, seed):
    """Arms of foam that lie on the slope of the funnel. The model is for a scale of outer / 1.5
    and has its middle so many blocks under the still water."""
    k = outer / 24  # blocks in one cube
    squares = {}
    for x in range(-24, 24):
        for z in range(-24, 24):
            r = math.hypot(x + .5, z + .5) * k
            if not inner <= r <= outer:
                continue
            part = (r - inner) / (outer - inner)
            angle = math.atan2(z + .5, x + .5) + wind * math.log(max(.3, r) / outer)
            place = (angle / (2 * math.pi) * arms) % 1
            wide = thick * (1 - abs(part * 2 - 1) ** 3 * .75)
            speck = noise(x, 0, z, seed)
            if place < wide * .45 and speck < .93:
                colour = "#ffffff~245*10"
            elif place < wide and speck < .72:
                colour = "#e2fbf7~215*8"
            elif place < wide * 1.7 and speck < .34:
                colour = "#a9efe4~170*6"
            else:
                continue
            squares[x, z] = (round((slope(r) + middle + .16) / k * 2) / 2, colour)
    return sheet(squares, .5, ("up",))


def throat():
    """The dark under the funnel, which one sees through its water: rings that go down and get blacker."""
    k, elements = RIM / 24, []
    for ring, (r, colour) in enumerate(((7.2, "#0a5a66~95"), (5.6, "#07454f~130"), (4.2, "#053640~165"), (3.0, "#03262e~205"), (2.0, "#011419~240"), (1.2, "#00080b"))):
        y = (slope(r) - .55) / k
        squares = {}
        for x in range(-24, 24):
            for z in range(-24, 24):
                if (r - 1.7) * (ring < 5) <= math.hypot(x + .5, z + .5) * k <= r:
                    squares[x, z] = (round(y * 2) / 2, colour)
        elements += sheet(squares, sides=("up",))
    return elements


def mist(seed):
    """Two bands of mist that wind upwards, wider at the top: the height of the model is one storey of the spout."""
    elements = []
    for step in range(32):
        part = step / 32
        r = 10 + 10 * part
        for arm in range(2):
            angle = part * 300 + arm * 180
            thin = math.sin(math.pi * min(1, (part + .04) * 1.0)) ** .5
            shine = round((95 if arm else 70) * (.35 + .65 * thin) / 12) * 12
            y = -24 + part * 41
            a = math.radians(angle)
            # The band looks outwards, and a box may only turn around one axis, so the turn is the angle itself.
            elements.append(piece((r * math.cos(a) - 2.6, y, r * math.sin(a) - .3), (r * math.cos(a) + 2.6, y + 5 + 3 * thin, r * math.sin(a) + .3),
                                  f"{'#f2fffc' if noise(step, arm, 0, seed) < .5 else '#b8f3e8'}~{max(FAINT, shine)}*8", ("north", "south"),
                                  ((r * math.cos(a), y, r * math.sin(a)), "y", round((90 - angle) % 180 - 90, 2))))
    return elements


def loot():
    """Where a fish swims for whoever comes first: golden pieces in a ring, on a thin line. The ring is 1.5 blocks wide to each side."""
    squares = {}
    for x in range(-24, 24):
        for z in range(-24, 24):
            if 21.4 <= math.hypot(x + .5, z + .5) <= 22.8:
                squares[x, z] = (.1, "#ffd65a*15")
    elements = sheet(squares, sides=("up",))
    for i in range(10):
        # A box and the one across from it: the game turns nothing by more than a quarter.
        gold = "#fff0a8*15" if i % 2 else "#ffbe2e*15"
        for out in (-1, 1):
            elements.append(piece((-1.9, 0, out * 22 - 1.3), (1.9, 1.1, out * 22 + 1.3), gold, ("up", *WALLS), ((0, 0, 0), "y", i * 18 - 90)))
    return elements


def sculptures():
    models = {f"event_slup_{name}": column(*pair) for name, pair in COLOURS.items()}
    models |= {f"event_fala_{name}": wave(*pair) for name, pair in COLOURS.items() if name in ("galeon", "gwiazdy")}
    models |= {f"event_brzeg_{name}": floats(*look) for name, look in FLOATS.items()}
    models |= {"event_blask_lawica": disc("#ffd65a", "#ff9f12", 120), "event_blask_galeon": disc("#ffc070", "#ff6a1c", 130)}
    models |= {f"event_lawica_{i}": crowd(60 + i) for i in (1, 2)}
    models |= {"event_mewa_lewa": gull(1), "event_mewa_prawa": gull(-1)}
    models |= wreck()
    models |= {f"event_ogien_{i}": flame(70 + i) for i in (1, 2)}
    models |= {"event_beczka": cask(), "event_skrzynka": crate(), "event_kufer": coffer(), "event_deski": planks(), "event_maszt": spar()}
    models |= {"event_gwiazda": star(), "event_ogon": tail(), "event_krag": circle(), "event_galaktyka": galaxy(), "event_zaslona": shaft()}
    models |= {"event_pyl_gwiazdy": dust(80, ("#ffffff", "#d9c2ff", "#fff2c4", "#a47cff")), "event_pyl_lawica": dust(81, ("#fff6c8", "#ffd65a", "#ffb21f"))}
    models |= {"event_wir_1": foam(5.2, 11.5, 0, 5, 2.2, .3, 90), "event_wir_2": foam(2.6, 6.4, 2, 4, 2.6, .34, 91), "event_wir_3": foam(.6, 3.2, 4, 3, 2.4, .42, 92),
               "event_gardziel": throat(), "event_mgla": mist(93)}
    models |= {f"krag_{name}": ring(*look) for name, look in RINGS.items()}
    models["krag_melisa"] += herbs(37)
    models |= {f"ryby_srebrne_{i}": crowd(100 + i, 13, SILVER) for i in (1, 2)}
    models["krag_lup"] = loot()
    return models


def build(g):
    from PIL import Image

    palette.cells.clear()
    for name, elements in sculptures().items():
        faces = sum(len(e["faces"]) for e in elements)
        print(f"{name:22} {faces:4} faces")
        assert faces <= MOST, f"{name} has {faces} faces"
        assert all(-16 <= v <= 32 for e in elements for v in e["from"] + e["to"]), f"{name} is too big for a model"
        elements.sort(key=lambda e: any("~" in c for c, i in palette.cells.items() if [i % 16 + .25, i // 16 + .25] == next(iter(e["faces"].values()))["uv"][:2]))
        g.write_json({"textures": {"p": f"mchosting:item/{FOLDER}/{PICTURE}"}, "elements": elements}, "models", "item", FOLDER, name + ".json", compact=True)
        g.write_json({"model": {"type": "minecraft:model", "model": f"mchosting:item/{FOLDER}/{name}"}}, "items", FOLDER, name + ".json", compact=True)
    print(len(palette.cells), "colours of 256")
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    for colour, i in palette.cells.items():
        image.putpixel((i % 16, i // 16), lowisko.recolour(colour, None))
    g.save(image, "textures", "item", FOLDER, PICTURE + ".png")


if __name__ == "__main__":
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import generator

    build(generator)
