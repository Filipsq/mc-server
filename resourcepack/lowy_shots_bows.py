"""The shots of the bows of Łowcy ({@code lowy_shots.py})."""

import math
import random

from PIL import Image, ImageDraw

from lowy_shots_kit import (FADING, around, ball, box, clear, disc, extruded, faded, flame, glowing, grain, mirrored,
                            picture, rgba, ring, scales, sheet, shine, speckled, twisted)

KITS = {}
MODELS = {}


def kit(name, textures, models):
    """Adds models that share their textures."""
    KITS[name] = textures
    MODELS.update({key: (name, elements) for key, elements in models.items()})


# ---------------------------------------------------------------- Łuk myśliwego: an arrow with a lasso

def feather():
    """The vane of an arrow: white, with the hunter's red stripes."""
    image = speckled("#f1ece0", "#d5cdbb", "#ffffff", 12, 60)
    draw = ImageDraw.Draw(image)
    for x in (1, 2, 6):
        draw.line((x, 0, x, 15), fill=rgba("#c4432e"))
    return image


def hunter_arrow():
    return [
        box((-.8, -.8, -9), (.8, .8, 12), "#wood"),
        box((-1.9, -.5, -12), (1.9, .5, -8.4), "#stone"),  # head: two crossed blades
        box((-1.1, -.5, -14.4), (1.1, .5, -12), "#stone"),
        box((-.4, -.4, -16.4), (.4, .4, -14.4), "#stone"),
        box((-.5, -1.9, -12), (.5, 1.9, -8.4), "#stone"),
        box((-.5, -1.1, -14.4), (.5, 1.1, -12), "#stone"),
        box((-1.5, -1.5, -7.8), (1.5, 1.5, -4), "#rope"),  # the end of the lasso, wound around the shaft
        box((-1.3, -1.3, 4.2), (1.3, 1.3, 5.6), "#rope"),
        *mirrored([box((.7, -.15, 6), (3.9, .15, 11.6), "#feather")]),
        box((-.15, .7, 6), (.15, 3.9, 11.6), "#feather"),
        box((-.15, -3.9, 6), (.15, -.7, 11.6), "#feather"),
    ]


kit("mysliwy", {
    "wood": grain("#a87b46", "#8a6236", "#c79a60", 1),
    "rope": twisted("#dcc089", "#a5824b"),
    "stone": speckled("#8d8f94", "#6c6e74", "#c4c7cd", 2),
    "feather": feather(),
}, {
    "mysliwy_strzala": hunter_arrow(),
    "mysliwy_lina": [box((-1, -1, -8), (1, 1, 8), "#rope")],  # a block of rope, for ShotFx.stretch
    "mysliwy_petla": [
        *ring("#rope", 8, 1.5, 1.5),
        box((-1.6, -1.5, 6.6), (1.6, 1.5, 9.6), "#rope"),  # the knot
        box((-.6, -5, 8.2), (.6, 0, 9.4), "#rope"),
    ],
    "mysliwy_kolek": [
        box((-1.3, -8, -1.3), (1.3, 6, 1.3), "#wood"),
        box((-1.9, 5, -1.9), (1.9, 7.6, 1.9), "#wood"),
        box((-1.8, 1.6, -1.8), (1.8, 4, 1.8), "#rope"),
    ],
})


# ---------------------------------------------------------------- Łuk cisowy: roots and a yew

def yew_crown(seed, wide, high):
    """A heap of dark needles with red berries."""
    rnd = random.Random(seed)
    boxes = [box((-wide * .72, -high * .5, -wide * .62), (wide * .72, high * .5, wide * .62), "#needles"),
             box((-wide * .6, -high * .36, -wide * .8), (wide * .6, high * .4, wide * .8), "#dark"),
             box((-wide * .5, high * .4, -wide * .46), (wide * .46, high * .78, wide * .5), "#needles"),
             box((-wide * .26, high * .74, -wide * .24), (wide * .22, high, wide * .28), "#light")]
    for i in range(9):
        x, y, z = (rnd.uniform(-1, 1) for _ in range(3))
        half = wide * rnd.uniform(.2, .32)
        spot = (x * wide * .7, y * high * .36, z * wide * .66)
        boxes.append(box([round(v - half, 2) for v in spot], [round(v + half, 2) for v in spot],
                         "#light" if i % 3 == 0 else "#needles"))
    for i in range(12):
        face = 1 if i % 2 else -1
        x, y = rnd.uniform(-.66, .66) * wide, rnd.uniform(-.4, .36) * high
        z = face * wide * .84
        boxes.append(shine((x - .8, y - .8, z - .8), (x + .8, y + .8, z + .8), "#berry"))
    return boxes


kit("cis", {
    "bark": grain("#7a5638", "#5b3d26", "#99714a", 3),
    "moss": speckled("#6f8f3d", "#557030", "#93b45a", 4),
    "needles": speckled("#3c6a34", "#2a4f27", "#5a8f45", 5, 110),
    "dark": speckled("#2c5029", "#1f3b1f", "#3c6a34", 6, 110),
    "light": speckled("#6d9c46", "#4f7d35", "#97c364", 7, 90),
    "berry": glowing("#ff8a72", "#d3222c"),
    "sap": glowing("#f3ffb0", "#a8d84a"),
}, {
    "cis_strzala": [
        box((-.9, -.9, 2), (.7, .7, 12), "#bark"),
        box((-.6, -.6, -5), (1, 1, 3), "#bark"),
        box((-.8, -.8, -10), (.6, .6, -4), "#bark"),
        shine((-1.2, -1.2, -13), (1.2, 1.2, -9.6), "#sap"),
        shine((-.6, -.6, -15.6), (.6, .6, -13), "#sap"),
        box((-5, .2, 2), (-.6, .6, 5.4), "#light", turn=("y", 22.5, (-.6, 0, 4))),
        box((.6, -.2, -2.4), (4.8, .2, .8), "#needles", turn=("y", -22.5, (.6, 0, -1))),
        box((-.2, .6, 6), (.2, 4.6, 9.4), "#light", turn=("x", -22.5, (0, .6, 8))),
        box((-4.4, -.4, 9), (-.6, 0, 12), "#needles", turn=("y", 22.5, (-.6, 0, 10))),
        box((.6, .1, 8), (4.6, .5, 11.4), "#light", turn=("y", -22.5, (.6, 0, 10))),
    ],
    "cis_korzen": [  # a block of root, for ShotFx.stretch
        box((-2.2, -2.2, -8.6), (2.2, 2.2, 8.6), "#bark"),
        box((-3.2, -1.2, -6), (-1.6, 1, 4), "#bark"),
        box((-1.2, 1.8, -3), (1.4, 3, 6), "#bark"),
        box((-1.8, 2, -7), (2.4, 2.8, -3.4), "#moss"),
        box((2, -1.4, 0), (3.6, 1, 1.8), "#bark"),
        box((2.6, .4, .4), (3.6, 3.6, 1.4), "#bark"),
    ],
    "cis_czubek": [
        box((-1.9, -1.9, 2.4), (1.9, 1.9, 8.6), "#bark"),
        box((-1.3, -1.3, -3), (1.3, 1.3, 2.6), "#bark"),
        box((-.7, -.7, -8), (.7, .7, -3), "#bark"),
        box((-4.6, .4, -1), (-1, .8, 2.4), "#light", turn=("y", 22.5, (-1, 0, 0))),
        box((1, .2, 1), (4.6, .6, 4.4), "#needles", turn=("y", -22.5, (1, 0, 2))),
    ],
    "cis_pien": [
        box((-3.4, -8, -3.4), (3.4, 4, 3.4), "#bark"),
        box((-2.6, 4, -2.6), (2.6, 14, 2.6), "#bark"),
        box((-5.4, -8, -2), (-3, -4, 2), "#bark"),
        box((3, -8, -2.6), (5.6, -5, 1.6), "#bark"),
        box((-2, -8, 3), (1.6, -4.6, 5.8), "#bark"),
        box((-2, -8, -5.8), (2, -5.4, -3), "#bark"),
        box((-3.6, -1, 1), (-2.4, 3, 3.6), "#moss"),
        box((2, 6, -1.2), (8, 8.4, 1.2), "#bark", turn=("z", 22.5, (2, 7, 0))),
        box((-8, 8, -1.2), (-2, 10.2, 1.2), "#bark", turn=("z", -22.5, (-2, 9, 0))),
    ],
    "cis_korona": yew_crown(11, 14, 15),
})


# ---------------------------------------------------------------- Łuk elfi: light, flowers and butterflies

def butterfly():
    """The right wing of a butterfly seen from above, its body on the left edge."""
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    draw.polygon([(0, 7), (6, 1), (13, 0), (15, 4), (12, 9), (0, 9)], fill=rgba("#2fbf71"))
    draw.polygon([(0, 8), (9, 9), (11, 13), (7, 15), (2, 13)], fill=rgba("#7de88f"))
    draw.polygon([(2, 7), (7, 3), (12, 2), (12, 5), (9, 7)], fill=rgba("#c9ff9a"))
    draw.rectangle((10, 3, 11, 4), fill=rgba("#ffffff"))
    draw.rectangle((6, 11, 7, 12), fill=rgba("#ffe98a"))
    return image


def elf_flower(petal, bud):
    """Eight petals in two rows around a glowing heart, on a stem that stands on the middle of the model."""
    wide = [box((-2.1, 8.2, 1), (2.1, 8.8, 6.4), petal, light=8), box((-1.5, 8.7, 5.8), (1.5, 9.5, 8), petal, light=8)]
    slim = [box((-1.6, 9, .8), (1.6, 9.6, 5), petal, light=10), box((-1.1, 9.5, 4.6), (1.1, 10.4, 6.4), petal, light=10)]
    return [
        box((-.6, 0, -.6), (.6, 8.4, .6), "#stem"),
        box((-4.6, 2, -1), (-.4, 2.6, 1), "#stem", turn=("z", -22.5, (-.4, 2, 0))),
        box((.4, 3.4, -1), (4.4, 4, 1), "#stem", turn=("z", 22.5, (.4, 3.4, 0))),
        *around(wide, (0, 90, 180, 270)), *around(slim, (45, 135, 225, 315)),
        shine((-1.7, 9, -1.7), (1.7, 11.2, 1.7), bud),
    ]


def elf_wing(side):
    tip = sorted((0, 13 * side))
    return [box((tip[0], -.05, -7), (tip[1], .05, 7), "#wing", light=15, faces=("up", "down"),
                uv=[0, 0, 16, 16] if side > 0 else [16, 0, 0, 16])]


kit("elf", {
    "light": glowing("#ffffff", "#b9ff9e"),
    "green": glowing("#d5ffb8", "#46d977"),
    "gold": glowing("#fffbe0", "#ffd95c"),
    "stem": speckled("#3fa35a", "#2f8247", "#63c878", 8),
    "white": speckled("#fdf4ff", "#e9d5f7", "#ffffff", 9),
    "pink": speckled("#ffb3e2", "#f58fd0", "#ffd9f2", 10),
    "wing": butterfly(),
}, {
    "elf_strzala": [
        shine((-.5, -.5, -8), (.5, .5, 9), "#light"),
        shine((-1.9, -.35, -11.4), (1.9, .35, -7.4), "#green"),
        shine((-1.1, -.35, -14), (1.1, .35, -11.4), "#green"),
        shine((-.4, -.35, -16.4), (.4, .35, -14), "#light"),
        shine((-.35, -1.4, -11), (.35, 1.4, -8), "#green"),
        *mirrored([
            box((.4, -.2, 3), (1.9, .2, 9.6), "#gold", light=15, turn=("y", 22.5, (.4, 0, 3))),
            box((.4, -.2, 7), (1.5, .2, 12.6), "#green", light=15, turn=("y", 22.5, (.4, 0, 7))),
        ]),
        box((-.2, .4, 5), (.2, 1.8, 11), "#gold", light=15, turn=("x", -22.5, (0, .4, 5))),
    ],
    "elf_kwiat_a": elf_flower("#white", "#gold"),
    "elf_kwiat_b": elf_flower("#pink", "#gold"),
    "elf_motyl_l": elf_wing(-1),
    "elf_motyl_p": elf_wing(1),
    "elf_wstega": [shine((-1.6, -.2, -8.4), (1.6, .2, 8.4), "#green"), shine((-.7, -.35, -8.4), (.7, .35, 8.4), "#light")],
})


# ---------------------------------------------------------------- Łuk płomieni: a fireball and a whirl of fire

FIRE = ("#fff29a", "#ffdc48", "#ffae24", "#ff7414", "#e0330f")
EMBER = ("#ffe26a", "#ffa52e", "#ef5a16", "#b5260e", "#6e150b")


def tongue(texture, wide, high, light=15):
    """A flame: two crossed pictures standing on the middle of the model."""
    flat = box((-wide, 0, 0), (wide, high, 0), texture, light=light, faces=("north", "south"), uv=[0, 0, 16, 16])
    return [{**flat, "rotation": {"axis": "y", "angle": angle, "origin": [8, 8, 8]}} for angle in (45, -45)]


kit("ogien", {
    "heart": glowing("#fff8b8", "#ffe77a"),
    "yellow": glowing("#ffef8a", "#ffc72e"),
    "orange": glowing("#ffd04a", "#ff7a1f"),
    "red": glowing("#ff8a2b", "#d92c0c"),
    "coal": speckled("#4a3733", "#2f2220", "#e2541c", 21, 90),
    "smoke": speckled("#4b423f", "#352e2c", "#625754", 22, 90),
    "a": flame(31, FIRE), "b": flame(32, FIRE), "c": flame(35, FIRE, tongues=2),
    "d": flame(36, EMBER, tongues=4),
}, {
    "ogien_kula": [
        *ball("#heart", 4.2, light=15),
        *[{**e} for e in (
            shine((-3.6, -3.6, 1), (3.6, 3.6, 6), "#yellow"),
            shine((-2.7, -2.7, 6), (2.7, 2.7, 10), "#orange"),
            shine((-1.6, -1.6, 10), (1.6, 1.6, 14), "#red"),
        )],
        box((-4.7, -1.6, -2.4), (4.7, 1.6, 4.4), "#orange", light=15, whole=True),
        box((-1.6, -4.7, -2.4), (1.6, 4.7, 4.4), "#orange", light=15, whole=True),
        *mirrored([shine((2.4, 1.6, 3), (4.4, 3.6, 8.6), "#red"), shine((1.8, -4.2, 4), (3.6, -2.2, 10.4), "#red")]),
    ],
    "ogien_jezyk_a": tongue("#a", 7, 18),
    "ogien_jezyk_b": tongue("#b", 7, 18),
    "ogien_jezyk_c": tongue("#c", 7, 18),
    "ogien_jezyk_d": tongue("#d", 7, 12),
    "ogien_kleb": ball("#heart", 7, light=15),
    "ogien_kleb_1": ball("#yellow", 7, light=15),
    "ogien_kleb_2": ball("#orange", 7, light=15),
    "ogien_kleb_3": ball("#red", 7, light=12),
    "ogien_kleb_4": ball("#smoke", 7),
    "ogien_wegiel": ball("#coal", 3, light=6),
})


# ---------------------------------------------------------------- Łuk mrozu: an animal in a block of ice

def ice(alpha, cracks, seed=41):
    """A pane of ice with a white frame; {@code cracks} break it."""
    rnd = random.Random(seed)
    image = Image.new("RGBA", (32, 32), rgba("#9fe0ff", alpha))
    draw = ImageDraw.Draw(image)
    for _ in range(90):
        draw.point((rnd.randrange(32), rnd.randrange(32)), fill=rgba("#c9f1ff", alpha + 20))
    for x in (-14, 3, 9):  # light on the pane
        draw.line((x, 31, x + 28, 3), fill=rgba("#e9fbff", min(255, alpha + 45)), width=2)
    for _ in range(cracks):
        x, y = 16, 16
        way = rnd.uniform(0, 6.283)
        for _ in range(7):
            way += rnd.uniform(-.7, .7)
            to = (x + 4.4 * math.cos(way), y + 4.4 * math.sin(way))
            draw.line((x, y, *to), fill=rgba("#ffffff"), width=1)
            x, y = to
    draw.rectangle((0, 0, 31, 31), outline=rgba("#f4feff", 235))
    draw.rectangle((1, 1, 30, 30), outline=rgba("#d2f3ff", 190))
    return image


SNOWFLAKE = """
.......#.......
.....#.#.#.....
......###......
.#.....#.....#.
..#....#....#..
###.#..#..#.###
..##.#.#.#.##..
....#######....
..##.#.#.#.##..
###.#..#..#.###
..#....#....#..
.#.....#.....#.
......###......
.....#.#.#.....
.......#.......
""".split()


def ice_spike(lean):
    """A spike of ice that grows out of the ground, with two smaller ones beside it."""
    return [
        box((-3.6, -2, -3.6), (3.6, 7, 3.6), "#ice"),
        box((-2.6, 7, -2.6), (2.6, 14, 2.6), "#ice"),
        box((-1.6, 14, -1.6), (1.6, 19.4, 1.6), "#white"),
        box((-.7, 19.4, -.7), (.7, 23.4, .7), "#white"),
        box((2, -2, -2), (5, 8, 1), "#deep", turn=("z", -lean, (3, 0, 0))),
        box((2.8, 8, -1.2), (4.4, 12.4, .4), "#ice", turn=("z", -lean, (3, 0, 0))),
        box((-5, -2, -1), (-2, 6, 2), "#deep", turn=("z", lean, (-3, 0, 0))),
        box((-4.4, 6, -.2), (-2.8, 9.8, 1.4), "#ice", turn=("z", lean, (-3, 0, 0))),
        box((-6, -2, -5), (6, .8, 5), "#snow"),
    ]


kit("mroz", {
    "ice": speckled("#a5e1fb", "#7ccbf0", "#e3f8ff", 42, 80),
    "deep": speckled("#66b7e6", "#4a9bd0", "#9bdcf8", 43, 80),
    "white": speckled("#eafbff", "#c4ecfb", "#ffffff", 44, 80),
    "snow": speckled("#ffffff", "#dff1fb", "#f3fbff", 45, 60),
    "shine": glowing("#ffffff", "#c6f3ff"),
    "flake": picture(SNOWFLAKE, {"#": "#f2fdff"}),
    "pane": ice(70, 0), "pane_1": ice(85, 3), "pane_2": ice(100, 7, 47),
}, {
    "mroz_strzala": [
        box((-.7, -.7, -6), (.7, .7, 11), "#ice"),
        box((-1.9, -1.9, -10.4), (1.9, 1.9, -5), "#ice", turn=("z", 45, (0, 0, 0))),
        shine((-1.2, -1.2, -13.6), (1.2, 1.2, -10.2), "#shine", turn=("z", 45, (0, 0, 0))),
        shine((-.55, -.55, -16.6), (.55, .55, -13.4), "#shine"),
        box((-7.5, -7.5, 3), (7.5, 7.5, 3), "#flake", light=15, faces=("north", "south"), uv=[0, 0, 16, 16]),
        box((-4.6, -4.6, 8), (4.6, 4.6, 8), "#flake", light=15, faces=("north", "south"), uv=[0, 0, 16, 16]),
        *mirrored([box((1, -.5, -4), (3.4, .5, -2.4), "#white", turn=("y", 22.5, (1, 0, -3)))]),
        box((-.5, 1, -4), (.5, 3.4, -2.4), "#white", turn=("x", 22.5, (0, 1, -3))),
    ],
    "mroz_kolec_a": ice_spike(22.5),
    "mroz_kolec_b": ice_spike(33),
    "mroz_bryla": [box((-8, -8, -8), (8, 8, 8), "#pane", light=10, whole=True)],
    "mroz_bryla_1": [box((-8, -8, -8), (8, 8, 8), "#pane_1", light=10, whole=True)],
    "mroz_bryla_2": [box((-8, -8, -8), (8, 8, 8), "#pane_2", light=10, whole=True)],
    "mroz_odlamek_a": [box((-3, -1.4, -4), (3, 1.4, 2), "#ice"), box((-1.8, -1, -7.6), (1.8, 1, -4), "#white"),
                       box((-1.4, -1, 2), (2, 1, 5), "#deep")],
    "mroz_odlamek_b": [box((-2, -2.2, -3), (2, 2.2, 4), "#deep"), box((-1.2, -1.2, 4), (1.2, 1.2, 8), "#ice"),
                       box((-1, -1.4, -6), (1.6, 1, -3), "#white")],
    "mroz_platek": [sheet("#flake", 8)],
})


# ---------------------------------------------------------------- Łuk dusz: ghosts and their hands

SPIRITS = ("#f4ffff", "#b8fbff", "#6feaf5", "#2fb3cf", "#1f7f9a")


def ghost(alpha, seed):
    """The see-through body of a ghost: brighter above, darker threads running down."""
    rnd = random.Random(seed)
    image = Image.new("RGBA", (16, 16), rgba("#7ff6ff", alpha))
    draw = ImageDraw.Draw(image)
    for x in range(16):
        if rnd.random() < .55:
            top = rnd.randrange(16)
            draw.line((x, top, x, top + rnd.randrange(3, 10)), fill=rgba("#4fd3e6" if rnd.random() < .6 else "#c9fdff",
                                                                        min(255, alpha + 25)))
    return image


def well(r, angle):
    """A round opening into the realm of the dead: dark in the middle, a ragged glowing rim."""
    edge = .86 + .07 * math.sin(angle * 7) + .05 * math.sin(angle * 13 + 1)
    if r > edge:
        return None
    if r > edge - .09:
        return "#e6ffff"
    if r > edge - .2:
        return "#6feaf5"
    turn = math.sin(angle * 3 + r * 9)
    return ("#12485c" if turn > .5 else "#0b3040", 245) if r > .25 else ("#061c28", 250)


kit("dusza", {
    "ghost": ghost(205, 51),
    "thin": ghost(130, 52),
    "bone": speckled("#d9fbff", "#a6e8f2", "#ffffff", 53, 60),
    "hollow": speckled("#0f3a4a", "#0a2834", "#175064", 54),
    "glow": glowing("#ffffff", "#8ff6ff"),
    "a": flame(55, SPIRITS), "b": flame(56, SPIRITS, tongues=2),
    "well": disc(32, well),
}, {
    "dusza_czaszka": [
        box((-5, -1.6, -5), (5, 6, 5), "#bone"),
        box((-4.2, 5.4, -4.2), (4.2, 7, 4.2), "#bone"),
        box((-3.6, -4.4, -5.6), (3.6, -1.4, .4), "#bone"),  # upper jaw
        *mirrored([
            box((1, -.4, -5.4), (4, 2.8, -4.4), "#hollow"),
            shine((1.8, .4, -5.8), (3.2, 1.8, -5), "#glow"),
            box((.4, -5.4, -5.5), (1.4, -4.2, -4.6), "#bone"), box((2, -5.4, -5.5), (3, -4.2, -4.6), "#bone"),
        ]),
        box((-.7, -2.4, -5.9), (.7, -.8, -5), "#hollow"),
        *[box((-7, -5, 4), (7, 9, 4), key, light=15, faces=("north", "south"), uv=[0, 0, 16, 16],
              turn=("x", 45, (0, 0, 4))) for key in ("#a",)],
        box((0, -6, 1), (0, 8, 15), "#b", light=15, faces=("east", "west"), uv=[0, 0, 16, 16],
            turn=("x", 45, (0, 1, 8))),
    ],
    "dusza_zuchwa": [
        box((-3.2, -2.2, -5), (3.2, -.4, .6), "#bone"),
        *mirrored([box((.3, -.5, -4.9), (1.2, .5, -4.1), "#bone"), box((1.8, -.5, -4.9), (2.7, .5, -4.1), "#bone")]),
    ],
    "dusza_duch": [
        box((-3.4, -3, -3.4), (3.4, 3.4, 3), "#ghost", light=12),
        box((-2.6, 3.2, -2.6), (2.6, 4.6, 2.2), "#ghost", light=12),
        box((-2.6, -2.6, 3), (2.6, 2.4, 7), "#thin", light=12),
        box((-1.6, -2, 7), (1.6, 1.4, 11), "#thin", light=12),
        box((-.8, -1.4, 11), (.8, .4, 15), "#thin", light=12),
        *mirrored([box((.9, -.2, -3.7), (2.3, 1.7, -3.2), "#hollow")]),
        box((-.7, -2, -3.7), (.7, -.9, -3.2), "#hollow"),
        *mirrored([box((3.2, -1.6, -2.6), (5.2, -.4, 0), "#ghost", light=12)]),
    ],
    "dusza_dlon": [  # the arm and the palm, the fingers sit on its upper edge
        box((-2.8, -15, -1.8), (2.8, -8, 1.8), "#thin", light=12),
        box((-3.2, -8, -2), (3.2, 0, 2), "#ghost", light=12),
        box((-5, 0, -2.2), (5, 9, 2.2), "#ghost", light=12),
        box((4.4, 1.6, -3.6), (7.4, 4.6, -.4), "#ghost", light=12, turn=("z", -22.5, (5, 3, 0))),
        box((6.2, 4, -4.4), (8.4, 8.6, -1.6), "#ghost", light=12, turn=("z", -22.5, (5, 3, 0))),
        shine((-2, 2.4, -2.6), (2, 6.4, -2.1), "#glow"),
    ],
    "dusza_palce": [
        *[e for i in range(4) for e in (
            box((-4.9 + i * 2.55, 0, -1.6), (-2.75 + i * 2.55, 5 + (i in (1, 2)), 1.2), "#ghost", light=12),
            box((-4.75 + i * 2.55, 4.6 + (i in (1, 2)), -2.4), (-2.9 + i * 2.55, 9 + (i in (1, 2)) * 1.4, 0), "#ghost",
                light=12, turn=("x", -33, (0, 4.8 + (i in (1, 2)), -.6))),
            box((-4.5 + i * 2.55, 8.4 + (i in (1, 2)) * 1.4, -2.6), (-3.1 + i * 2.55, 11 + (i in (1, 2)) * 1.4, -1), "#bone",
                light=12, turn=("x", -40, (0, 4.8 + (i in (1, 2)), -.6))),
        )],
    ],
    "dusza_studnia": [sheet("#well", 8)],
    "dusza_plomien_a": tongue("#a", 6, 14),
    "dusza_plomien_b": tongue("#b", 6, 14),
})


# ---------------------------------------------------------------- Łuk smoka: the dragon of the End

def membrane(skin, bone, edge):
    """A wing seen from above, the shoulder on the left: skin between three bones, torn at the back."""
    image = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    draw.polygon([(0, 3), (30, 0), (31, 4), (27, 13), (29, 20), (21, 21), (20, 30), (11, 25), (5, 31), (0, 24)],
                 fill=rgba(skin))
    rnd = random.Random(4)
    for _ in range(90):
        x, y = rnd.randrange(32), rnd.randrange(32)
        if image.getpixel((x, y))[3]:
            draw.point((x, y), fill=rgba(edge, 255))
    for tip in ((30, 2), (28, 19), (20, 29), (5, 30)):
        draw.line((1, 5, *tip), fill=rgba(bone), width=2)
    return image


def dragon_head():
    return [
        box((-3.5, -2.5, -4), (3.5, 3.5, 4), "#skin"),
        box((-2.6, -1.6, -10), (2.6, 1.4, -4), "#skin"),  # snout
        box((-2.9, 1.2, -10.2), (2.9, 2.1, -3.6), "#spike"),  # ridge over the snout
        *mirrored([
            box((1.1, 1.7, -10.1), (2.1, 2.7, -8.8), "#horn"),  # nostril
            box((3.2, .9, -3), (3.9, 2.3, -.9), "#glow", light=15),  # eye
            box((2.4, 2.4, -3.4), (4.3, 3.2, -.4), "#spike"),  # brow
            box((1.6, 3, 1), (3.1, 4.6, 6), "#horn", turn=("x", 22.5, (0, 3, 1))),  # horn
            box((1.9, 4.8, 5), (2.9, 5.9, 10), "#horn", turn=("x", 22.5, (0, 3, 1))),
            box((3.3, -1.5, 1.5), (5.4, 1.2, 3.6), "#spike", turn=("y", -22.5, (3.3, 0, 2))),  # cheek
            box((1.6, -2.5, -9.6), (2.3, -1.4, -8.8), "#horn"),  # fang
        ]),
    ]


def dragon_jaw():
    return [
        box((-2.3, -1.1, -6), (2.3, 0, .5), "#skin"),
        box((-1.8, -.1, -5.6), (1.8, .3, -.4), "#glow", light=15),  # the fire inside
        *mirrored([box((1.5, 0, -5.8), (2.1, 1, -5.1), "#horn"), box((1.6, 0, -3.6), (2.1, .7, -3), "#horn")]),
    ]


def dragon_body(width, spike):
    half = width / 2
    return [
        box((-half, -half, -5.2), (half, half, 5.2), "#skin"),
        box((-half + .8, -half - .4, -4.8), (half - .8, -half + .1, 4.8), "#belly"),
        box((-.6, half, -3.4), (.6, half + spike, -.6), "#spike"),
        box((-.6, half, 1), (.6, half + spike * .8, 3.6), "#spike"),
    ]


def dragon_tail():
    return [
        box((-1.1, -1.1, -5.2), (1.1, 1.1, 3), "#skin"),
        box((-.5, 1, -3), (.5, 2.4, -1), "#spike"),
        box((-3, -.4, 2), (3, .4, 5), "#spike"),  # the blade at the end
        box((-1.7, -.4, 5), (1.7, .4, 7.6), "#spike"),
        box((-.6, -.4, 7.6), (.6, .4, 9.6), "#glow", light=15),
    ]


def spirit_wing(side):
    tip = 23 * side
    skin = sorted((0, tip))
    return [box((skin[0], 0, -6), (skin[1], 0, 14), "#wing", light=15, faces=("up", "down"),
                uv=[0, 0, 16, 16] if side > 0 else [16, 0, 0, 16])]


def dragon_wing(side):
    """Joined to the body at the origin; the plugin beats it around the z axis."""
    tip = 23 * side
    skin, bone, claw = (sorted(pair) for pair in ((0, tip), (0, 21 * side), (20 * side, tip)))
    return [
        box((skin[0], -.1, -6), (skin[1], .1, 14), "#wing", faces=("up", "down"),
            uv=[0, 0, 16, 16] if side > 0 else [16, 0, 0, 16]),
        box((bone[0], -.7, -6.2), (bone[1], .7, -4.8), "#skin"),
        box((claw[0], -.5, -8.4), (claw[1], .5, -5.4), "#horn"),
    ]


DRAGON = {
    "skin": scales("#241a33", "#120c1c", "#5a3f7c"),
    "belly": speckled("#5b3b78", "#45295f", "#7a55a0", 3),
    "horn": speckled("#d9cfe6", "#a897bd", "#ffffff", 5),
    "glow": glowing("#ffe0ff", "#ff6bf0"),
    "spike": speckled("#a020c0", "#7a1496", "#d75cf0", 6),
}
kit("smok", {**DRAGON, "wing": membrane("#6a2a92", "#1c1428", "#8436b0")}, {
    "smok_glowa": dragon_head(),
    "smok_szczeka": dragon_jaw(),
    "smok_szyja": dragon_body(4.6, 1.8),
    "smok_tulow": dragon_body(6.6, 2.6),
    "smok_biodra": dragon_body(5, 2),
    "smok_ogon": dragon_tail(),
    "smok_skrzydlo_l": dragon_wing(-1),
    "smok_skrzydlo_p": dragon_wing(1),
})
for step, left in FADING.items():  # the wings of its spirit: light with holes
    kit("smok_duch" + step, {"wing": faded(membrane("#c44dff", "#ffd9ff", "#ff8df6"), left * 215 // 255)},
        {f"smok_duch_{side}{step}": spirit_wing(way) for side, way in (("l", -1), ("p", 1))})


# ---------------------------------------------------------------- Łuk gwiazd: a comet and the stars it calls

STAR = """
......yy......
......yy......
.....yhhy.....
.....yhhy.....
yyyyyhwwhyyyyy
yyhhhwwwwhhhyy
..yyhwwwwhyy..
...yhwwwwhy...
...yhwwwwhy...
..yhwwhhwwhy..
..yhhhyyhhhy..
.yhhyy..yyhhy.
.yyy......yyy.
""".split()

kit("gwiazda", {
    "w": speckled("#fffbd0", "#fff3a0", "#ffffff", 60, 50),
    "h": speckled("#ffee85", "#ffe25c", "#fff9c0", 61, 40),
    "y": speckled("#ffd34d", "#ffb52e", "#ffe98a", 62, 60),
    "white": glowing("#ffffff", "#fff3b0"),
    "pink": glowing("#ffe3fb", "#ff7af5"),
    "blue": glowing("#e8f8ff", "#7ab8ff"),
    "night": glowing("#d9ccff", "#6a4dff"),
}, {
    "gwiazda_duza": extruded(STAR, 2.2, 4.4, light=15),
    "gwiazda_mala": [
        shine((-1.4, -1.4, -1.4), (1.4, 1.4, 1.4), "#white"),
        *[shine([-v for v in half], half, "#pink") for half in ((4.6, .7, .7), (.7, 4.6, .7), (.7, .7, 4.6))],
    ],
    "gwiazda_iskra": [
        shine((-1.2, -1.2, -1.2), (1.2, 1.2, 1.2), "#white"),
        *[shine([-v for v in half], half, "#blue") for half in ((3.6, .6, .6), (.6, 3.6, .6), (.6, .6, 3.6))],
    ],
    "gwiazda_nic": [shine((-.7, -.7, -8), (.7, .7, 8), "#night")],
})


# ---------------------------------------------------------------- Łuk feniksa: the bird that burns and comes back

def plumage(seed, colours, rows=4):
    """Rows of small round feathers, each darker at its edge."""
    rnd = random.Random(seed)
    image = Image.new("RGBA", (16, 16), rgba(colours[0]))
    draw = ImageDraw.Draw(image)
    high = 16 // rows
    for row in range(rows):
        shift = 2 if row % 2 else 0
        for x in range(-2, 16, 4):
            tone = colours[rnd.randrange(len(colours) - 1)]
            draw.pieslice((x + shift, row * high - 2, x + shift + 4, row * high + high), 0, 180, fill=rgba(tone))
            draw.arc((x + shift, row * high - 2, x + shift + 4, row * high + high), 0, 180, fill=rgba(colours[-1]))
    return image


def wing_feathers(hand):
    """A wing of the phoenix from above, the shoulder on the left and the front edge above: red coverts, then orange
    quills with golden tips that burn out at the back. {@code hand} is its outer half."""
    image = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    quills = 7
    for i in range(quills):
        left = 32 * i / quills
        long = 25 + 4 * math.sin(i * 1.7) if not hand else 31 - 17 * (i / quills) ** 1.6
        for part, colour in ((1, "#ffd9a0"), (.86, "#ffac4a"), (.68, "#ff7a2a"), (.46, "#f04a1c")):
            draw.polygon([(left, 4), (left + 4.6, 4), (left + 4.3, long * part - 2), (left + 2.2, long * part),
                          (left + .3, long * part - 2)], fill=rgba(colour))
        draw.line((left + 2, 6, left + 2, long * .9), fill=rgba("#fff0d6"))
    for x in range(-2, 32, 4):  # the coverts
        draw.pieslice((x, 1, x + 6, 11), 0, 180, fill=rgba("#c9260c"))
        draw.pieslice((x + 2, -3, x + 8, 7), 0, 180, fill=rgba("#e8420f"))
        draw.arc((x + 2, -3, x + 8, 7), 0, 180, fill=rgba("#ff9a3d"))
    return image


def phoenix_wing(side, hand):
    long = 17 * side
    skin = sorted((0, long))
    uv = [0, 0, 16, 16] if side > 0 else [16, 0, 0, 16]
    deep = 15 if hand else 14
    return [
        box((skin[0], -.15, -3), (skin[1], .15, deep), "#hand" if hand else "#wing", light=15, faces=("up", "down"),
            uv=uv),
        box((skin[0], -.8, -3.6), (skin[1], .8, -1.6), "#plume"),
    ]


kit("feniks", {
    "plume": plumage(71, ("#e8420f", "#ff6a1f", "#d43009", "#a81f07")),
    "gold": plumage(72, ("#ffb02e", "#ffd34d", "#ff9a24", "#e87212")),
    "beak": speckled("#ffd34d", "#e8a51f", "#fff0a0", 73, 40),
    "fire": glowing("#fff8b8", "#ffd84a"),
    "ember": glowing("#ffd04a", "#ff5a1a"),
    "wing": wing_feathers(False), "hand": wing_feathers(True),
    "tail": flame(74, ("#fff3b0", "#ffd34d", "#ff9a24", "#ef4a12", "#c9260c"), 16, 32, tongues=1),
}, {
    "feniks_glowa": [
        box((-2.8, -2.6, -3.4), (2.8, 2.8, 3), "#plume"),
        box((-2.2, 2.4, -2.6), (2.2, 3.6, 2.6), "#gold"),
        box((-1.6, -1.4, -6), (1.6, 1, -3.2), "#beak"),
        box((-.9, -1.2, -8), (.9, .4, -5.8), "#beak"),
        box((-.5, -2.4, -8.4), (.5, -.6, -7.2), "#beak"),  # the hook of the beak
        *mirrored([shine((2.4, .2, -2.6), (3.1, 1.7, -1), "#fire"), box((2.3, 1.6, -3), (3.2, 2.4, -.4), "#gold")]),
        *[box((-.5 + x, 3, 0), (.5 + x, 3.9, 9 - abs(x)), "#ember", light=15, turn=("x", 33 - abs(x) * 6, (0, 3, 0)))
          for x in (-1.9, 0, 1.9)],
    ],
    "feniks_szyja": [box((-2.2, -2.2, -4), (2.2, 2.2, 4), "#plume"), box((-1.8, -2.8, -3.6), (1.8, -2, 3.6), "#gold")],
    "feniks_tulow": [
        box((-3.6, -3.4, -6), (3.6, 3.2, 5), "#plume"),
        box((-3, -4.4, -5.4), (3, -3.2, 4), "#gold"),
        box((-2.8, -2.6, 5), (2.8, 2.6, 8), "#plume"),
        *mirrored([box((1, -6.4, 2), (2, -4, 3.2), "#beak"), box((.6, -7, -.4), (2.4, -6.2, 3.4), "#beak")]),
    ],
    "feniks_pioro": [  # a feather of the tail, a burning ribbon
        box((-3.4, 0, 0), (3.4, 0, 22), "#tail", light=15, faces=("up", "down"), uv=[0, 0, 16, 16]),
        shine((-1.4, -.5, 15), (1.4, .5, 19), "#fire"),
    ],
    "feniks_skrzydlo_l": phoenix_wing(-1, False),
    "feniks_skrzydlo_p": phoenix_wing(1, False),
    "feniks_lotka_l": phoenix_wing(-1, True),
    "feniks_lotka_p": phoenix_wing(1, True),
})
