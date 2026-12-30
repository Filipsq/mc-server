"""Wielkie Łowisko: what belongs to the houses with an aquarium (Java: lowisko/Homes.java) and is not made of blocks.

The glint on the big panes, the banner over the water behind a house that leads to the sea (lowisko/Lanes.java), the portals between
the port and the settlement (lowisko/Portals.java), the signs over the sellers (lowisko_signs.py), what the tourists carry
(lowisko_tourists.py), a small picture of every stage of the house for the windows, and the size of every fish, so that each one gets
the right scale for its tank. One picture of 16 by 16 colours.

Run it alone (python3 resourcepack/lowisko_home.py) to make only these files again; the fish have to be there already.
"""
import glob
import json
import math
import os
import sys

import lowisko_signs as signs
import lowisko_smooth as smooth
import lowisko_tourists as tourists

FOLDER = "lowisko"
PICTURE = "paleta_dom"
WOOD, DARK, BARK = "#8a5a32", "#5d3a1f", "#74492a"
ROPE, SAND = "#e6d3a0", "#f4e8c4"
GLOW, WATER, DEEP = "#ffe08a", "#58c8ee", "#2f8fc4"


def box(cubes, x1, y1, z1, x2, y2, z2, colour):
    for x in range(x1, x2 + 1):
        for y in range(y1, y2 + 1):
            for z in range(z1, z2 + 1):
                cubes[x, y, z] = colour(x, y, z) if callable(colour) else colour


def glint(palette):
    """Nothing but a few slanting strips of light: a whole pane would hide the water behind it. Three blocks wide and high."""
    strips = []
    for x, y, long, wide, light in ((-4.5, 21.5, 21, 2.2, 74), (4.6, 24, 15, .9, 58), (19, 1, 17, 1.6, 62), (23, .5, 9, .7, 50)):
        uv = palette.uv(f"#ffffff~{light}")
        strips.append({"from": [x, y - long / 2, 7.95], "to": [x + wide, y + long / 2, 8.05],
                       "rotation": {"origin": [x, y, 8], "axis": "z", "angle": -45},
                       "faces": {side: {"texture": "#p", "uv": uv} for side in ("north", "south")}})
    return strips


def pole():
    """One of the two beside the way to the sea: a mast with ropes, a lantern under its top and a ring of floats at the water."""
    c = {}
    box(c, -2, -24, -2, 1, 20, 1, lambda x, y, z: DARK if (y + x * 2 + z) % 9 == 0 else WOOD)
    for y in (-13, 3):
        box(c, -3, y, -3, 2, y + 1, 2, ROPE)
    box(c, -3, 14, -3, 2, 14, 2, DARK)
    box(c, -3, 20, -3, 2, 20, 2, DARK)
    box(c, -3, 15, -3, 2, 19, 2, lambda x, y, z: BARK if abs(x + .5) > 2 and abs(z + .5) > 2 else GLOW + "*15")
    box(c, -2, 21, -2, 1, 21, 1, "#c8402f")
    box(c, -1, 22, -1, 0, 23, 0, "#c8402f")
    for x in range(-6, 6):
        for z in range(-6, 6):
            away = math.hypot(x + .5, z + .5)
            if 3.4 < away < 6.1:
                box(c, x, -19, z, x, -17, z, "#e8412c" if (math.atan2(z + .5, x + .5) / math.pi * 4) % 2 < 1 else "#f7f3ea")
    return c


def cloth(rows, ink, field, deep):
    """The cloth between the two poles with a picture on both sides, and little flags at its ends."""
    c = {}
    for x in range(-23, 23):
        sag = round(2.4 * (1 - ((x + .5) / 23) ** 2))
        c[x, 9 - sag, 0] = ROPE
        if abs(x + .5) < 16:
            for y in range(-9 - sag, 9 - sag):
                rim = abs(x + .5) > 14.6 or y in (-9 - sag, 8 - sag)
                c[x, y, 0] = "#ffd36b" if rim else field if y > -5 - sag else deep
        elif (x + 24) % 4 != 3:
            long = 4 - 2 * abs((x + 24) % 4 - 1)
            for y in range(9 - sag - long, 9 - sag):
                c[x, y, 0] = ("#ff7a5c", "#ffd36b", "#6bdc8a", "#8fe9ff")[(x + 24) // 4 % 4]
    emblem(c, rows, ink, 4, 1, 14)
    return c


def board(rows, ink, field):
    """What hangs from each pole, away from the way: under the sails of a big ship one sees nothing of the cloth."""
    c = {}
    box(c, -19, 8, -1, 18, 9, 0, DARK)
    for x in (-13, -12, 11, 12):
        box(c, x, 6, -1, x, 7, 0, ROPE)
    box(c, -17, -6, -1, 16, 5, 0, lambda x, y, z: "#ffd36b" if x in (-17, 16) or y in (-6, 5) else field)
    wide = max(map(len, rows))
    for j, row in enumerate(rows):
        for i, sign in enumerate(row):
            if sign in ink:
                c[i - wide // 2, 3 - j, 1] = c[wide - 1 - i - wide // 2, 3 - j, -2] = ink[sign]
    return c


def emblem(cubes, rows, ink, top, front, half):
    """A small picture on both sides of something, the right way round on each; `front` is how far it stands out of the middle."""
    wide = max(map(len, rows))
    for j, row in enumerate(rows):
        for i, sign in enumerate(row):
            if sign in ink and abs(i + .5 - wide / 2) < half:
                for z in (-front, front):
                    x = wide - 1 - i - wide // 2 if z < 0 else i - wide // 2
                    cubes[x, top - 2 - j, z] = ink[sign]


# What boats sail under from the settlement to the sea.
SEA = ("#...#..##..###..####.####",
       "##.##.#..#.#..#....#.#...",
       "#.#.#.#..#.###....#..###.",
       "#...#.#..#.#.#...#...#...",
       "#...#..##..#..#.####.####",
       ".........................",
       "ww...www...www...www...ww",
       "..www...www...www...www..")

# Over the portals: where they lead.
HOUSES = ("........#........",
          ".......###.......",
          "..o...#####...o..",
          ".ooo.#######.ooo.",
          "oooooww.y.wwooooo",
          ".www.ww.y.ww.www.",
          ".w.w.wwyyyww.w.w.")
HOME = ("....#....",
        "...###...",
        "..#####..",
        ".#######.",
        "#########",
        ".www.www.",
        ".wyy.yyw.",
        ".wyy.yyw.")
LIGHT = ("...rrr...",
         "y..yyy..y",
         ".yyyyyyy.",
         "y..yyy..y",
         "...www...",
         "...rrr...",
         "...www...",
         "..rrrrr..",
         "..wwwww..")
INK = {"#": "#ff7a5c", "o": "#ffb347", "w": "#fff6dc", "y": "#ffe08a*12", "r": "#e8412c"}
STONE = ("#8f949c", "#7d828b", "#a3a8b0")


def portal(rows):
    """An arch of drift wood on two stones with lanterns, and something dark in its opening: before that hangs the veil of the portal in the
    hub ("hub/portal_lowisko"), which would else tear a hole into the water behind it."""
    c = {}
    for x in range(-16, 16):
        box(c, x, -24, 0, x, 3 if abs(x + .5) < 13 else -5, 0, "#0a4a66")
    for left in (-22, 16):
        box(c, left - 1, -24, -4, left + 6, -20, 3, lambda x, y, z: STONE[(x - left + 1) // 4 + (y < -22)])
        box(c, left, -19, -3, left + 5, 9, 2, lambda x, y, z: BARK if x - left in (1, 4) else WOOD)
        for y in (-10, 5):
            box(c, left - 1, y, -4, left + 6, y + 1, 3, ROPE)
        box(c, left + 1, 10, -2, left + 4, 14, 1, lambda x, y, z: DARK if x in (left + 1, left + 4) and z in (-2, 1) else GLOW + "*15")
        box(c, left, 15, -3, left + 5, 15, 2, DARK)
        box(c, left + 2, 16, -1, left + 3, 16, 0, DARK)
    # The corners of the opening and the beam over it.
    for sign in (-1, 1):
        for x in range(12, 16):
            box(c, x if sign > 0 else -x - 1, -5, -2, x if sign > 0 else -x - 1, 3, 1, DARK if x == 12 else WOOD)
    box(c, -23, 4, -3, 22, 8, 2, lambda x, y, z: DARK if y == 4 else BARK if y == 7 else WOOD)
    # A board with the picture, tied to the beam.
    half = max(map(len, rows)) // 2 + 2
    box(c, -half, 6, -4, half, 9 + len(rows), 3, lambda x, y, z: "#ffd36b" if abs(x) == half or y in (6, 9 + len(rows)) else "#1f6fa8")
    emblem(c, rows, INK, 10 + len(rows), 5, 99)
    return {p: colour for p, colour in c.items() if all(-24 <= v <= 23 for v in p)}


# Of every stage: half the width, floors, wall, roof, the glass (wide, high), towers, what the wood is.
LOOKS = [
    (4, 1, "#9a6b3f", "#d9b36c", (4, 3), 0, DARK),
    (5, 1, "#b98552", "#c8744a", (5, 4), 0, DARK),
    (6, 1, "#efe2c0", "#c8744a", (6, 5), 0, WOOD),
    (6, 2, "#efe2c0", "#3f8f9a", (7, 6), 0, WOOD),
    (7, 2, "#f7f3ea", "#3f8f9a", (10, 7), 0, WOOD),
    (7, 2, "#f7f3ea", "#3568b8", (10, 8), 1, WOOD),
    (8, 2, "#f7f3ea", "#3568b8", (12, 10), 1, "#d8b26a"),
    (8, 2, "#fff8ec", "#4fc0a8", (8, 11), 2, "#d8b26a"),
    (9, 2, "#fff8ec", "#8a6fd6", (9, 12), 2, "#ffd36b"),
    (10, 2, "#fff8ec", "#ffc93c", (11, 13), 4, "#ffd36b"),
]


def house(half, floors, wall, roof, glass, towers, trim):
    """A stage of the house for a slot of a window: on its piles, with the tank in front."""
    c = {}
    low, deep = -7, 5
    box(c, -half - 2, low - 3, -deep - 5, half + 1, low - 3, deep + 1, lambda x, y, z: WATER if (x * 3 + z) % 7 else DEEP)
    box(c, -half - 1, low - 1, -deep - 4, half, low - 1, deep, lambda x, y, z: WOOD if x % 2 else BARK)
    for x in (-half - 1, half):
        for z in (-deep - 4, deep):
            c[x, low - 2, z] = DARK
    top = low + 4 * floors
    if towers == 4 or half >= 8:
        # A palace: the round tank in the middle under its roof.
        radius, high = glass[0] / 2, glass[1]
        for x in range(-half - 1, half + 1):
            for z in range(-deep - 1, deep + 1):
                away = math.hypot(x + .5, z + .5)
                if away <= radius:
                    box(c, x, low, z, x, low + high - 1, z, WATER)
                    for h in range(3):
                        if away <= radius + .6 - h * 1.5:
                            c[x, low + high + h, z] = roof
                elif abs(z + .5) > deep - 1 and abs(x + .5) > 2:
                    box(c, x, low, z, x, low + 3, z, wall)
        box(c, -1, low + high + 3, -1, 0, low + high + 3, 0, trim)
    else:
        box(c, -half, low, -deep, half - 1, top - 1, deep - 1, wall)
        box(c, -half, top, -deep, half - 1, top, deep - 1, trim)
        for h in range(half + 1):
            if half - h >= 0:
                box(c, -half - 1 + h, top + h // 1 if half < 5 else top + (h + 1) // 2, -deep - 1, half - h, top + (h if half < 5 else (h + 1) // 2), deep, roof)
        wide = glass[0] // 2
        box(c, -wide - 1, low, -deep - 2, wide, low + min(glass[1], 4 * floors) - 1, -deep - 1, trim)
        box(c, -wide, low + 1, -deep - 3, wide - 1, low + min(glass[1], 4 * floors) - 2, -deep - 3, WATER)
    # A few fish in the water.
    for i, colour in enumerate(("#ff7a3c", "#ffd84a", "#ff7fa8")[: 1 + (half > 5) + (half > 7)]):
        z = -deep - 4 if half < 8 else -round(glass[0] / 2) - 1
        x, y = (-2, 1, -1)[i], low + 2 + i * 3
        if half >= 8 or y < low + min(glass[1], 4 * floors) - 1:
            box(c, x, y, z, x + 1, y, z, colour)
            c[x + 2, y, z] = colour
    for i in range(towers):
        x = (-half - 1, half - 2)[i % 2]
        z = -deep - 2 if i < 2 and towers > 1 else deep - 2
        high = top + (6 if i < 2 else 9)
        box(c, x, low, z, x + 2, high, z + 2, wall)
        box(c, x, high + 1, z, x + 2, high + 1, z + 2, roof)
        box(c, x + 1, high + 2, z + 1, x + 1, high + 4, z + 1, roof)
    return {p: colour for p, colour in c.items() if all(-24 <= v <= 23 for v in p)}


def sizes(pack):
    """Half the length, height and width of every fish around the middle of its model, in pixels, from both of its parts; and its grip."""
    found = {}
    for file in sorted(glob.glob(os.path.join(pack, "models", "item", FOLDER, "*_cialo.json"))):
        name = os.path.basename(file)[: -len("_cialo.json")]
        if name.startswith(("ikona_", "wielka_")):
            continue
        low, high = [99] * 3, [-99] * 3
        boxes = []
        for part in (file, file.replace("_cialo", "_ogon")):
            with open(part, encoding="utf-8") as model:
                boxes += [[[v - 8 for v in p] for p in smooth.corners(element)] for element in json.load(model).get("elements", [])]
        if not boxes:
            continue  # a shadow: it has the shape of another model
        for corner in (p for box in boxes for p in box):
            for i in range(3):
                low[i] = min(low[i], corner[i])
                high[i] = max(high[i], corner[i])
        found[name] = [max(-low[2], high[2]), max(-low[1], high[1]), max(-low[0], high[0]), *grip(boxes, high[2])]
    return found


def grip(boxes, end):
    """Where an angler holds a fish at the end of its tail: how far behind the middle of the model and how high, in pixels."""
    lowest = 99
    steps = [i / 8 for i in range(9)]
    for a, b, c, _, d, *_ in boxes:
        if max(a[2], b[2], c[2], d[2], b[2] + c[2] + d[2] - 2 * a[2]) < end - 5:
            continue
        sides = [[q - p for p, q in zip(a, far)] for far in (b, c, d)]
        for i in steps:
            for j in steps:
                for k in steps:
                    y, z = (a[n] + i * sides[0][n] + j * sides[1][n] + k * sides[2][n] for n in (1, 2))
                    if end - 4.5 <= z <= end - 1:
                        lowest = min(lowest, y)
    return end - 2.5, lowest


def build(g):
    from PIL import Image

    import lowisko
    from lowisko_map import turned

    palette = lowisko.Palette()
    where = f"mchosting:item/{FOLDER}/{PICTURE}"
    things = {"dom_szyba": {"textures": {"p": where}, "elements": glint(palette)},
              "dom_slup": lowisko.model(pole(), palette, PICTURE),
              "dom_baner": lowisko.model(cloth(SEA, {"#": "#fff6dc", "w": "#8fe9ff"}, "#1f6fa8", "#2b86c2"), palette, PICTURE),
              "dom_tablica": lowisko.model(board(SEA, {"#": "#fff6dc", "w": "#8fe9ff"}, "#1f6fa8"), palette, PICTURE),
              "portal_osada": lowisko.model(portal(HOUSES), palette, PICTURE),
              "portal_dom": lowisko.model(portal(HOME), palette, PICTURE),
              "portal_port": lowisko.model(portal(LIGHT), palette, PICTURE)}
    things |= {name: lowisko.model(cubes, palette, PICTURE) for name, cubes in signs.shapes().items()}
    things |= {name: lowisko.model(cubes, palette, PICTURE) | {"display": display} for name, (cubes, display) in tourists.shapes().items()}
    for stage, look in enumerate(LOOKS, 1):
        cubes = house(*look)
        shape = lowisko.model(cubes, palette, PICTURE)
        things[f"dom_{stage}"] = shape | {"display": {"gui": turned([shape], 24, 215, 16)}}
    for name, shape in things.items():
        faces = sum(len(e["faces"]) for e in shape["elements"])
        assert faces <= 850, f"{name}: {faces} faces"
        # The game refuses a model that reaches further.
        assert all(-16 <= v <= 32 for e in shape["elements"] for v in e["from"] + e["to"]), name
        g.write_json(shape, "models", "item", FOLDER, name + ".json", compact=True)
        g.write_json({"model": {"type": "minecraft:model", "model": f"mchosting:item/{FOLDER}/{name}"}},
                     "items", FOLDER, name + ".json", compact=True)
        print(f"{name:10} {faces:4} faces")
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    for colour, i in palette.cells.items():
        image.putpixel((i % 16, i // 16), lowisko.recolour(colour, None))
    g.save(image, "textures", "item", FOLDER, PICTURE + ".png")
    here = os.path.dirname(os.path.abspath(__file__))
    found = sizes(g.NS)
    with open(os.path.join(here, "..", "lowisko", "src", "main", "resources", "lowisko_rozmiary.txt"), "w", encoding="utf-8") as out:
        out.write("# fish, half its length, height and width in pixels, and how far behind and above its middle a hand holds its tail "
                  "(resourcepack/lowisko_home.py)\n")
        out.writelines(f"{name} {' '.join(str(round(v, 1)) for v in size)}\n" for name, size in found.items())
    print(len(palette.cells), "colours,", len(found), "fish measured")


if __name__ == "__main__":
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import generator

    build(generator)
