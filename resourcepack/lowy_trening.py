"""The shooting range in Łowcy: the round boards of the 18 training targets, the golden field that moves
over them, and the poses of the 22 weapons, which shoot there by themselves.

    python3 resourcepack/lowy_trening.py      writes mchosting:lowy/trening/<name>, lowy/cwiczenie/<weapon>

The boards look to -z (north) with their painted front on the middle of the model, so the plugin places
them by that front. They are 48 pixels wide, three blocks: the plugin scales them to the size of the
board (`TrainingDrill.BOARD_RADIUS`). The poses are those of `TrainingPose`, in the same order.
"""

import json
import math
import os
import random
import sys

from PIL import Image

from lowy_shots_kit import box, rgba

SIZE = 48
OUTER = SIZE / 2
RIM = 3
FACE = OUTER - RIM

# What each target is made of: the pattern and the colours of its rim (usual, light, dark), two colours of
# the rings from the outside in, the colour of the middle, and how it glows. Names as in TargetTier, lower case.
#
# The rims are pictures of our own, not blocks of the game: a model with pictures from both textures/item and
# textures/block cannot be loaded (since 1.21.11), and the whole board is a purple and black cube then.
BOARDS = {
    "sloma": (("straw", "#d9b53c", "#f3dc74", "#a97f22"), "#c4453a", "#efe0bd", "#c4453a", 0),
    "drewno": (("bark", "#6f5431", "#8d6e43", "#4a3720"), "#a83a2d", "#e6d1a5", "#a83a2d", 0),
    "kamien": (("rock", "#828282", "#9b9b9b", "#686868"), "#8d3630", "#c9c8c4", "#8d3630", 0),
    "miedz": (("metal", "#c36d4d", "#e79471", "#9b4f35"), "#3f917e", "#f1cdb2", "#d5623f", 0),
    "zelazo": (("metal", "#d6d6d6", "#f7f7f7", "#a4a4a8"), "#b13c35", "#f1f1ef", "#b13c35", 0),
    "zloto": (("metal", "#f3ca37", "#fff3a0", "#cf9420"), "#84421a", "#f7e7b8", "#84421a", 0),
    "lapis": (("rock", "#2a51b4", "#4c7be0", "#1b3a8a"), "#2748ad", "#dbe4ff", "#f0c23c", 0),
    "szmaragd": (("gem", "#2dc75f", "#95f7b3", "#158a44"), "#16803f", "#daffe5", "#16803f", 0),
    "diament": (("gem", "#62e3dc", "#cbfffc", "#2ba7a6"), "#168f97", "#dcfffb", "#ffffff", 0),
    "ametyst": (("gem", "#8b61cd", "#cdaaff", "#5d3a9a"), "#7341ae", "#eddfff", "#ffb3f4", 0),
    "netheryt": (("metal", "#463f42", "#64595d", "#2c2729"), "#372d30", "#8f8187", "#ef5a2f", 0),
    "obsydian": (("tears", "#21133c", "#9a4bff", "#130a26"), "#1f1238", "#8457db", "#e6c8ff", 4),
    "purpur": (("bricks", "#a97dab", "#c9a1c9", "#835a86"), "#88498a", "#f1dbf1", "#ffe08a", 0),
    "gwiezdna": (("stars", "#2f8fd0", "#ffffff", "#2273b4"), "#111c49", "#2d54b4", "#ffffff", 7),
    "krysztal": (("bricks", "#64ab9c", "#9be3d1", "#3b7568"), "#26776c", "#bdf5ea", "#ffffff", 5),
    "zorza": (("gem", "#f0dfe9", "#ffffff", "#cda8d2"), "#12263a", "#59e0b0", "#ffffff", 9),
    "pustka": (("stars", "#0d0b14", "#6a35a0", "#07060b"), "#0b0812", "#33184d", "#c05cff", 6),
    "kosmiczna": (("bricks", "#dcdea6", "#f3f5c6", "#adaf79"), "#170d38", "#5b2fa8", "#ffe9a0", 9),
}
STARRY = {"gwiezdna": 70, "kosmiczna": 90, "pustka": 26}
WOODEN = ("sloma", "drewno", "kamien", "miedz", "zelazo", "zloto")
AURORA = ("#59e0b0", "#6fd0ff", "#b98cff", "#ff96d6", "#ffd98a")


def mixed(a, b, part):
    return tuple(round(x + (y - x) * part) for x, y in zip(a[:3], b[:3])) + (255,)


def shaded(colour, light):
    return tuple(max(0, min(255, round(c * light))) for c in colour[:3]) + (255,)


def distance(x, y):
    """Of the middle of a pixel from the middle of the board."""
    return math.hypot(x + .5 - OUTER, y + .5 - OUTER)


def painting(name):
    """The painted front: five rings, a little worn, on planks for the simple targets."""
    _, outer, inner, middle, _ = BOARDS[name]
    rnd = random.Random(name)
    ring = FACE / 5
    image = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    for y in range(SIZE):
        for x in range(SIZE):
            d = distance(x, y)
            if d > FACE + .6:
                continue
            index = min(4, int((FACE - min(d, FACE)) / ring))
            colour = rgba(middle if index == 4 else outer if index % 2 == 0 else inner)
            if name == "zorza" and index % 2 == 1:
                turn = (math.atan2(y + .5 - OUTER, x + .5 - OUTER) / (2 * math.pi) + 1) % 1 * len(AURORA)
                colour = mixed(rgba(AURORA[int(turn)]), rgba(AURORA[(int(turn) + 1) % len(AURORA)]), turn % 1)
            if name == "kosmiczna" and index % 2 == 1:
                colour = mixed(colour, rgba("#ff7ad9" if index == 1 else "#5fd8ff"), .5 + .4 * math.sin(d + x * .4))
            light = 1 + rnd.uniform(-.045, .045)
            edge = (FACE - d) / ring
            if index < 4 and edge - int(edge) > .8:
                light *= .86  # a darker line between the rings
            if d > FACE - 1.2:
                light *= .72  # the shadow of the rim
            if name in WOODEN and x % 8 == 7:
                light *= .9  # the gaps of the planks under the paint
            image.putpixel((x, y), shaded(colour, light))
    if name in WOODEN:
        for _ in range(9):  # old hits
            x, y = rnd.randrange(8, 40), rnd.randrange(8, 40)
            for dx, dy, light in ((0, 0, .35), (1, 0, .62), (0, 1, .62), (-1, 0, .8), (0, -1, 1.18)):
                if distance(x + dx, y + dy) < FACE - 1:
                    image.putpixel((x + dx, y + dy), shaded(image.getpixel((x + dx, y + dy)), light))
    for _ in range(STARRY.get(name, 0)):
        x, y = rnd.randrange(SIZE), rnd.randrange(SIZE)
        if distance(x, y) < FACE - 1:
            image.putpixel((x, y), mixed(image.getpixel((x, y)), (255, 255, 255), rnd.uniform(.35, 1)))
    if name in ("lapis", "szmaragd", "diament", "ametyst", "krysztal", "purpur", "obsydian"):
        for k in range(8):  # set with small gems
            angle = math.pi / 8 + k * math.pi / 4
            x, y = (round(OUTER + math.cos(angle) * (FACE - ring * 1.5) - .5),
                    round(OUTER + math.sin(angle) * (FACE - ring * 1.5) - .5))
            gem = rgba("#f5cc4a" if name == "lapis" else middle if middle != inner else outer)
            for dx, dy, light in ((0, 0, 1.15), (1, 0, .9), (-1, 0, 1), (0, 1, .8), (0, -1, 1.1)):
                image.putpixel((x + dx, y + dy), shaded(gem, light))
    return image


def back():
    """The back of every board: spruce planks."""
    rnd = random.Random(8)
    image = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    tone = [rnd.uniform(.9, 1.08) for _ in range(6)]
    for y in range(SIZE):
        for x in range(SIZE):
            if distance(x, y) <= FACE + .6:
                light = tone[y // 8] * (.7 if y % 8 == 7 else 1) * rnd.uniform(.94, 1.05)
                image.putpixel((x, y), shaded(rgba("#7a5a34"), light))
    return image


def material(pattern, usual, light, dark):
    """What a rim is made of: a picture of 16 by 16 pixels that goes on at its edges."""
    rnd = random.Random(pattern + usual)
    image = Image.new("RGBA", (16, 16))
    grain = [[rnd.random() for _ in range(16)] for _ in range(16)]
    column = [rnd.random() for _ in range(16)]
    row = [rnd.random() for _ in range(16)]
    for y in range(16):
        for x in range(16):
            # Neighbours look alike: blots, not single dots.
            blot = (grain[y][x] + grain[y][(x + 1) % 16] + grain[(y + 1) % 16][x] + grain[y // 2 * 2][x // 2 * 2]) / 4
            tone = (blot - .5) * 1.5  # below 0 darker, above 0 lighter
            if pattern == "straw":
                tone = (column[(x + (y // 5) * 3) % 16] - .5) * 1.7 + (grain[y][x] - .5) * .5
            elif pattern == "bark":
                tone = (column[x] - .5) * 1.6 + (grain[y // 3][x] - .5) * .9
            elif pattern == "metal":
                tone = (row[y // 2] - .45) * .5 + (blot - .5) * .5 + (.7 if (x + y) % 16 in (2, 3) else 0)
            elif pattern == "gem":
                facet = math.sin((x + 2 * (y // 4)) * math.pi / 4)
                tone = .8 * facet * (1 if (y // 4 + x // 8) % 2 else -1) + blot - .5
            elif pattern == "bricks":
                joint = y % 4 == 3 or (x + (y // 4 % 2) * 4) % 8 == 7
                tone = -1 if joint else (blot - .5) * 1.3 + (.5 if y % 4 == 0 else 0)
            elif pattern == "tears":
                tone = min(0, tone)
            elif pattern == "stars":
                tone = min(0, tone) * .8
            image.putpixel((x, y), mixed(rgba(usual), rgba(light if tone > 0 else dark), min(1, abs(tone))))
    if pattern in ("tears", "stars"):
        for k in range(11 if pattern == "tears" else 7):
            x, y = rnd.randrange(16), rnd.randrange(16)
            for down in range(rnd.randrange(1, 4) if pattern == "tears" else 1):
                image.putpixel((x, (y + down) % 16), mixed(rgba(light), rgba(usual), down * .3))
    return image


def spans(inside):
    """Rows of pixels between two circles as boxes (x0, x1, y0, y1); rows that look the same go together."""
    rows = []
    for y in range(SIZE):
        row, start = [], None
        for x in range(SIZE + 1):
            there = x < SIZE and inside(distance(x, y))
            if there and start is None:
                start = x
            if not there and start is not None:
                row.append((start, x))
                start = None
        rows.append(tuple(row))
    boxes, top = [], 0
    for y in range(1, SIZE + 1):
        if y == SIZE or rows[y] != rows[top]:
            boxes += [(x0, x1, top, y) for x0, x1 in rows[top]]
            top = y
    return boxes


def ring_boxes(inside, front, behind, texture, light=0):
    """The boxes of a ring; pixels of a picture count from the top left, seen from the front (north)."""
    out = []
    for x0, x1, y0, y1 in spans(inside):
        # From the north, the left of the picture is the east side.
        element = box((OUTER - x1, OUTER - y1, front), (OUTER - x0, OUTER - y0, behind), texture, light=light)
        for face, look in element["faces"].items():
            w, h = look["uv"][2:]
            u, v = x0 % 16, y0 % 16
            look["uv"] = [min(u, 16 - w), min(v, 16 - h), min(u, 16 - w) + w, min(v, 16 - h) + h]
        out.append(element)
    return out


def sheet(z, texture, side, light=0):
    """A flat picture over the whole board."""
    element = {"from": [8 - OUTER, 8 - OUTER, 8 + z], "to": [8 + OUTER, 8 + OUTER, 8 + z],
               "faces": {side: {"uv": [0, 0, 16, 16], "texture": texture}}}
    if light:
        element["light_emission"] = light
    return element


def board(name):
    light = BOARDS[name][-1]
    pictures = "mchosting:item/lowy/trening/"
    return {
        "textures": {"face": f"{pictures}tarcza_{name}", "rim": f"{pictures}obrecz_{name}",
                     "back": pictures + "tarcza_tyl", "particle": f"{pictures}obrecz_{name}"},
        "elements": [sheet(0, "#face", "north", light), sheet(3.5, "#back", "south"),
                     *ring_boxes(lambda d: FACE < d <= OUTER, -1, 4, "#rim", light)],
    }


# ---------------------------------------------------------------- the golden field

# "x3", dark on light in the middle of the field.
TIMES_3 = ("....###", "#.#...#", ".#...##", "#.#...#", "....###")


def field_face():
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d <= 8:
                colour = "#5a2c00" if d > 7 else "#ff9d00" if d > 6 else "#ffd21f" if d > 4.9 else "#fff0a0"
                image.putpixel((x, y), rgba(colour))
    for y, row in enumerate(TIMES_3):
        for x, dot in enumerate(row):
            if dot == "#":
                image.putpixel((x + 4, y + 5), rgba("#5a2c00"))
    return image


def field():
    boxes = []
    for y in range(16):
        width = max((x for x in range(16) if math.hypot(x - 7.5, y - 7.5) <= 8), default=7) + 1
        boxes.append((16 - width, width, y))
    elements, top = [], 0
    for y in range(1, 17):
        if y == 16 or boxes[y][:2] != boxes[top][:2]:
            x0, x1 = boxes[top][:2]
            element = box((8 - x1, 8 - y, -1.5), (8 - x0, 8 - top, 0), "#edge", light=15)
            element["faces"]["north"] = {"uv": [x0, top, x1, y], "texture": "#face"}
            elements.append(element)
            top = y
    gold = "mchosting:item/lowy/trening/obrecz_zloto"
    return {"textures": {"face": "mchosting:item/lowy/trening/zlote_pole", "edge": gold, "particle": gold},
            "elements": elements}


# ---------------------------------------------------------------- the weapons in the hand

def turn(axis, degrees):
    a = math.radians(degrees)
    c, s = math.cos(a), math.sin(a)
    return {"x": [[1, 0, 0], [0, c, -s], [0, s, c]], "y": [[c, 0, s], [0, 1, 0], [-s, 0, c]],
            "z": [[c, -s, 0], [s, c, 0], [0, 0, 1]]}[axis]


def times(a, b):
    return [[sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]


def chain(*matrices):
    out = matrices[0]
    for matrix in matrices[1:]:
        out = times(out, matrix)
    return out


def moved(display, rotation, shift):
    """The display of an item in the hand, turned and moved (in blocks) the way the game does it for a used item."""
    x, y, z = display["rotation"]
    turned = times(rotation, chain(turn("x", x), turn("y", y), turn("z", z)))
    at = [v / 16 for v in display["translation"]]
    at = [sum(rotation[i][k] * at[k] for k in range(3)) + shift[i] for i in range(3)]
    b = math.asin(max(-1, min(1, turned[0][2])))
    a, c = math.atan2(-turned[1][2], turned[2][2]), math.atan2(-turned[0][1], turned[0][0])
    return {"rotation": [round(math.degrees(v), 2) for v in (a, b, c)],
            "translation": [round(v * 16, 3) for v in at], "scale": display["scale"]}


PLAIN = [[1, 0, 0], [0, 1, 0], [0, 0, 1]]
# How the game itself holds a drawn bow and a crossbow while it is loaded and once it is (ItemInHandRenderer): the
# weapon of the range is not "in use", so its models bring the same poses. A raised trident would hide the board,
# so it is only drawn back.
DRAWN = chain(turn("x", -13.935), turn("y", 35.3), turn("z", -9.785), turn("y", -45))
LOADING = chain(turn("x", -11.935), turn("y", 65.3), turn("z", -9.785), turn("y", -45))
READY = turn("y", 10)

# Six poses of each kind, as in TrainingPose: which model of the weapon, how it is turned and how it is moved.
POSES = {
    "bow": [("", turn("x", 5), (0, .02, .07)), ("", PLAIN, (0, 0, 0)),
            ("_pulling_0", DRAWN, (-.279, .183, .157)), ("_pulling_1", DRAWN, (-.279, .183, .177)),
            ("_pulling_2", DRAWN, (-.279, .183, .197)), ("_pulling_2", DRAWN, (-.279, .183, .197))],
    "crossbow": [("", chain(turn("y", 10), turn("x", 9)), (-.642, .02, .13)), ("", PLAIN, (0, 0, 0)),
                 ("_pulling_0", LOADING, (-.479, -.094, .057)), ("_pulling_1", LOADING, (-.479, -.094, .077)),
                 ("_pulling_2", LOADING, (-.479, -.094, .097)), ("_arrow", READY, (-.642, 0, 0))],
    "gun": [("", turn("x", 27), (0, .06, .14)), ("", turn("x", 11), (0, .02, .06)),
            ("", chain(turn("z", 24), turn("x", 8)), (-.1, -.07, .03)),
            ("", chain(turn("z", 38), turn("x", 14)), (-.16, -.12, .05)),
            ("", chain(turn("z", 16), turn("x", 5)), (-.06, -.04, .02)), ("", PLAIN, (0, 0, 0))],
    "trident": [None, None, ("", turn("x", -12), (0, -.18, -.1)), ("", PLAIN, (0, 0, 0)),
                ("", turn("x", 5), (-.04, -.03, .04)), ("", turn("x", 9), (-.08, -.06, .08))],
}


def poses(generator, name, kind):
    """The weapon in the six poses: small models that only change how the usual ones are held."""
    entries = []
    for step, pose in enumerate(POSES[kind]):
        if pose is None:
            entries.append({"threshold": step, "model": {"type": "minecraft:empty"}})
            continue
        suffix, rotation, shift = pose
        model = f"mchosting:item/lowy/{name}{suffix}"
        if rotation != PLAIN:
            with open(os.path.join(generator.NS, "models", "item", "lowy", f"{name}{suffix}.json"), encoding="utf-8") as f:
                held = json.load(f)
            right = moved(held["display"]["firstperson_righthand"], rotation, shift)
            generator.write_json({"parent": model, "display": {"firstperson_righthand": right}},
                                 "models", "item", "lowy", "cwiczenie", f"{name}_{step}.json")
            model = f"mchosting:item/lowy/cwiczenie/{name}_{step}"
        entries.append({"threshold": step, "model": {"type": "minecraft:model", "model": model}})
    generator.write_json({
        "hand_animation_on_swap": False,  # the pose changes at once, without the dip of a new item
        "swap_animation_scale": 0,  # and a click of the hunter does not lower the weapon either
        "model": {"type": "minecraft:range_dispatch", "property": "minecraft:custom_model_data", "entries": entries,
                  "fallback": {"type": "minecraft:model", "model": f"mchosting:item/lowy/{name}"}},
    }, "items", "lowy", "cwiczenie", f"{name}.json")


def build(generator):
    made = []

    def write(name, model, light="front"):
        display = {"gui": {"rotation": [0, 180, 0], "scale": [.34, .34, .34]}}
        generator.write_json({"gui_light": light, "display": display, **model},
                             "models", "item", "lowy", "trening", f"{name}.json", compact=True)
        generator.write_json({"model": {"type": "minecraft:model", "model": f"mchosting:item/lowy/trening/{name}"}},
                             "items", "lowy", "trening", f"{name}.json")
        made.append(name)

    for name in BOARDS:
        generator.save(painting(name), "textures", "item", "lowy", "trening", f"tarcza_{name}.png")
        generator.save(material(*BOARDS[name][0]), "textures", "item", "lowy", "trening", f"obrecz_{name}.png")
        write(f"tarcza_{name}", board(name))
    generator.save(back(), "textures", "item", "lowy", "trening", "tarcza_tyl.png")
    generator.save(field_face(), "textures", "item", "lowy", "trening", "zlote_pole.png")
    write("zlote_pole", field())
    for name, kind, *_ in generator.WEAPONS:
        poses(generator, name, kind)
        made.append(name)
    return made


if __name__ == "__main__":
    import generator

    sys.stdout.write(" ".join(build(generator)) + "\n")
