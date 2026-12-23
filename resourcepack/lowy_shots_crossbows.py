"""The shots of the crossbows of Łowcy ({@code lowy_shots.py})."""

import math
import random

from PIL import Image, ImageDraw

from lowy_shots_kit import (around, ball, box, clear, disc, extruded, faded, glowing, grain, mirrored, rgba, ring, sheet,
                            shine, speckled)

KITS = {}
MODELS = {}


def kit(name, textures, models):
    """Adds models that share their textures."""
    KITS[name] = textures
    MODELS.update({key: (name, elements) for key, elements in models.items()})


# ---------------------------------------------------------------- Kusza traperska: a bear trap on a chain

def chain():
    """A block of chain, for ShotFx.stretch: four links, every second one turned."""
    out = []
    for i in range(4):
        start, end = -8.6 + i * 4, -3.4 + i * 4
        wide, thin = (1.7, .5) if i % 2 == 0 else (.5, 1.7)
        side = (.6, 0) if i % 2 == 0 else (0, .6)
        for way in (-1, 1):  # the two long sides of the link
            x, y = way * (wide - .5) if side[0] else 0, way * (thin - .5) if side[1] else 0
            out.append(box((x - .5, y - .5, start), (x + .5, y + .5, end), "#steel"))
        for z in (start, end - .9):
            out.append(box((-wide, -thin, z), (wide, thin, z + .9), "#steel"))
    return out


def trap_jaw():
    """Half of a bear trap, lying open: the hinge is the x axis, the bow reaches forward and its teeth point up."""
    tooth = [box((-1.2, 1, 12), (1.2, 3.6, 14), "#light"), box((-.65, 3.6, 12.4), (.65, 6, 13.6), "#light")]
    return [
        *ring("#steel", 13, 2.2, 2.4, start=101.25, count=8),
        *around(tooth, [112.5 + i * 22.5 for i in range(7)]),
        *mirrored([box((11.4, -1.7, -1.7), (15.4, 1.7, 1.7), "#dark")]),
    ]


kit("traper", {
    "steel": speckled("#8b929b", "#666d77", "#b9c0c8", 81, 90),
    "light": speckled("#cdd3da", "#a3abb5", "#ffffff", 82, 60),
    "dark": speckled("#4c515a", "#383c44", "#6b717b", 83, 90),
    "rust": speckled("#8a5a3a", "#6b4128", "#ab7548", 84, 90),
    "wood": grain("#7a5230", "#5b3b20", "#96683f", 85),
}, {
    "traper_belt": [
        box((-1, -1, -8), (1, 1, 9), "#wood"),
        box((-1.5, -1.5, -9.4), (1.5, 1.5, -7), "#dark"),
        box((-2.8, -.5, -11.6), (2.8, .5, -8.6), "#steel"),
        box((-1.8, -.5, -13.8), (1.8, .5, -11.6), "#steel"),
        box((-.7, -.5, -16), (.7, .5, -13.8), "#light"),
        box((-.5, -2.8, -11.6), (.5, 2.8, -8.6), "#steel"),
        box((-.5, -1.8, -13.8), (.5, 1.8, -11.6), "#steel"),
        box((-1.6, -1.6, 7), (1.6, 1.6, 10.4), "#dark"),
        *mirrored([box((1, -.25, 2.6), (3.2, .25, 7), "#rust")]),
    ],
    "traper_lancuch": chain(),
    "traper_szczeka": trap_jaw(),
    "traper_podstawa": [
        box((-15, -1.8, -1.6), (15, -.6, 1.6), "#dark"),
        box((-1.6, -1.8, -13), (1.6, -.6, 13), "#dark"),
        box((-4.6, -.8, -4.6), (4.6, .4, 4.6), "#rust"),
        box((-3.4, .3, -3.4), (3.4, .9, 3.4), "#steel"),
        *mirrored([box((14.6, -2, -3), (19.6, -.4, 3), "#steel"), box((14.6, .2, -3), (19.6, 1.6, 3), "#steel"),
                   box((18.4, -2, -3), (20.4, 1.6, 3), "#dark")]),  # the springs
    ],
    "traper_kolek": [
        box((-1.1, -8, -1.1), (1.1, 6, 1.1), "#dark"),
        box((-2, 5.4, -2), (2, 7.8, 2), "#steel"),
        *ring("#steel", 2.6, .8, .8, steps=8),
    ],
})


# ---------------------------------------------------------------- Kusza strażnika: knights' shields and a sword of light

SHIELD = """
gggggggggggggggggggg
gwwwwwwwwwwwwwwwwwwg
gwbbbbbbbggbbbbbbbwg
gwbbbbbbbggbbbbbbbwg
gwbbbbbbgwwgbbbbbbwg
gwbbbbbbgwwgbbbbbbwg
gwbbgggggwwgggggbbwg
gwbbgwwwwwwwwwwgbbwg
gwbbgwwwwwwwwwwgbbwg
gwbbgggggwwgggggbbwg
gwddddddgwwgddddddwg
gwddddddgwwgddddddwg
ggwdddddgwwgdddddwgg
.gwdddddgwwgdddddwg.
.ggwddddgwwgddddwgg.
..gwddddgwwgddddwg..
..ggwdddgwwgdddwgg..
...ggwddgwwgddwgg...
....ggwddggddwgg....
.....ggwddddwgg.....
......ggwwwwgg......
.......gggggg.......
""".split()

kit("straz", {
    "g": speckled("#f2c14e", "#d49a2a", "#ffe59a", 91, 60),
    "w": speckled("#e8ecff", "#c4cbee", "#ffffff", 92, 60),
    "b": speckled("#5a6bff", "#4655dd", "#7f8dff", 93, 60),
    "d": speckled("#3f4fd6", "#3040b4", "#5a6bff", 94, 60),
    "steel": speckled("#9aa4c8", "#7a83a8", "#c4cbee", 95, 80),
    "light": glowing("#ffffff", "#dfe5ff"),
    "blue": glowing("#d6ddff", "#6a7bff"),
    "halo": clear("#8fa0ff", 88),
    "leather": speckled("#2c3480", "#1f2560", "#4351b8", 96),
}, {
    "straz_lanca": [
        shine((-.7, -.7, -12), (.7, .7, 12), "#light"),
        shine((-1.6, -1.6, -13), (1.6, 1.6, -7), "#light"),
        shine((-1, -1, -17), (1, 1, -13), "#light"),
        shine((-.45, -.45, -20), (.45, .45, -17), "#light"),
        box((-3, -3, -7), (3, 3, -5.6), "#g"),
        box((-2, -2, 2), (2, 2, 3.4), "#g"),
        *mirrored([shine((.7, -.3, 4), (3.4, .3, 11.6), "#blue", turn=("y", 12, (.7, 0, 4)))]),
        shine((-.3, .7, 4), (.3, 3.4, 11.6), "#blue", turn=("x", -12, (0, .7, 4))),
        shine((-.3, -3.4, 4), (.3, -.7, 11.6), "#blue", turn=("x", 12, (0, -.7, 4))),
    ],
    "straz_tarcza": [
        *extruded(SHIELD, 1, 1.6, shift=(0, 0, -.8)),
        box((-8, -5, 0), (8, 9.6, 1.4), "#steel"),
        box((-5, -8.4, 0), (5, -5, 1.4), "#steel"),
        box((-3.4, -1, 1.4), (3.4, 1.4, 3), "#leather"),
    ],
    "straz_miecz": [  # a great sword of light, its point ahead
        shine((-1.5, -.5, -20), (1.5, .5, 2), "#light"),
        shine((-.9, -.5, -22.4), (.9, .5, -20), "#light"),
        shine((-.4, -.45, -24), (.4, .45, -22.4), "#light"),
        shine((-2.7, -.25, -18.6), (2.7, .25, 1.4), "#blue"),
        box((-3.8, -1.1, -20.6), (3.8, 1.1, 2), "#halo", light=15, whole=True),
        box((-7, -1.3, 2), (7, 1.3, 4.6), "#g"),
        *mirrored([box((6.2, -1.6, .2), (8.6, 1.6, 4.2), "#g")]),
        shine((-1.6, -1.8, 2.2), (1.6, 1.8, 4.8), "#blue"),
        box((-1, -1, 4.6), (1, 1, 12), "#leather"),
        box((-1.8, -1.8, 12), (1.8, 1.8, 15.2), "#g"),
        shine((-1, -2.2, 12.8), (1, 2.2, 14.6), "#blue"),
    ],
})


# ---------------------------------------------------------------- Kusza burzy: bolts of lightning and a storm cloud

def storm_bolt():
    """A crossbow bolt whose head is a flash of lightning."""
    return [
        box((-.5, -.5, -3), (.5, .5, 9), "#metal"),
        box((-1.6, -.45, -5.5), (.4, .45, -2.4), "#bolt", light=15),
        box((-.4, -.45, -8.4), (1.6, .45, -4.8), "#bolt", light=15),
        box((-1.2, -.45, -11), (.5, .45, -7.7), "#bolt", light=15),
        box((-.35, -.35, -13), (.35, .35, -10.8), "#bolt", light=15),
        box((-2.4, -.2, 5.4), (2.4, .2, 9), "#deep", light=12),
        box((-.2, -2.4, 5.4), (.2, 2.4, 9), "#deep", light=12),
    ]


def storm_cloud(light=0):
    """A heap of puffs: big ones in the middle, small ones around them, flat and dark below."""
    rnd = random.Random(21)
    boxes = [((-12, -3, -8), (12, 4, 8), "#cloud"), ((-9, -4, -11), (8, 2, 11), "#cloud"),
             ((-9, 3, -6), (5, 9, 6), "#cloud"), ((-3, 2, -5), (9, 7, 7), "#cloud"),
             ((-9, -5.5, -6), (9, -2.5, 6), "#dark"), ((-5, -7, -3), (6, -5, 4), "#dark")]
    for i in range(13):
        angle, half = i * 6.283 / 13, rnd.uniform(2, 3.6)
        x, y, z = 13.5 * math.cos(angle), rnd.uniform(-2.4, 1.6), 9.5 * math.sin(angle)
        boxes.append(((x - half * 1.2, y - half * .8, z - half), (x + half * 1.2, y + half * .8, z + half), "#cloud"))
    return [box([round(v, 1) for v in a], [round(v, 1) for v in b], texture, light=light) for a, b, texture in boxes]


def lightning():
    """One straight piece of a flash, a block long: a white core in a blue glow. The plugin strings pieces together
    and scales them."""
    return [box((-half, -half, -8), (half, half, 8), texture, light=15)
            for texture, half in (("#core", .5), ("#shine", 1.5))]


STORM = {
    "metal": speckled("#7f93b8", "#5d6f93", "#aebedb", 8),
    "bolt": glowing("#ffffff", "#9ee7ff"),
    "deep": glowing("#9ee7ff", "#3b6bff"),
    "cloud": speckled("#4d566d", "#464e64", "#566079", 9, 90),
    "dark": speckled("#333a4e", "#2d3345", "#3b4359", 10, 90),
    "core": clear("#f6feff", 255),
    "shine": clear("#7fd0ff", 78),
}
kit("burza", STORM, {
    "burza_belt": storm_bolt(),
    "burza_chmura": storm_cloud(),
    "burza_piorun": lightning(),
})
kit("burza_blysk", {  # the same cloud while a flash is inside it
    "cloud": speckled("#6b7ba6", "#62719b", "#7889b6", 9, 90),
    "dark": speckled("#dff1ff", "#bfe0ff", "#ffffff", 10),
}, {"burza_chmura_blysk": storm_cloud(light=15)})


# ---------------------------------------------------------------- Kusza Endu: bolts out of portals

def starry(r, angle):
    """The inside of a portal: a whirl of the night with stars, brighter at the rim."""
    if r > .98:
        return None
    turn = math.sin(angle * 4 + r * 8)
    if r > .86:
        return "#f6dcff" if turn > 0 else "#c58bff"
    if r > .72:
        return "#a45df0" if turn > -.3 else "#7d3bd0"
    star = math.sin(r * 91 + angle * 37) * math.sin(angle * 23 - r * 57)
    if star > .86:
        return "#ffffff"
    if star < -.86:
        return "#8ff6e0"
    return "#4a1f8a" if turn > .45 else "#2b0f57" if turn > -.4 else "#1a0838"


def end_gate():
    """A lying portal: a ring of dark crystals with glowing shards around a hole full of stars."""
    crystal = [box((-1.2, -1.4, 9.6), (1.2, 1.4, 12), "#crystal", light=10),
               shine((-.6, -.7, 12), (.6, .7, 15.4), "#glow")]
    small = [box((-.8, -1, 9.8), (.8, 1, 12.6), "#crystal", light=8)]
    return [sheet("#stars", 9.4), *ring("#dark", 9.8, 1.6, 2.2),
            *around(crystal, range(0, 360, 60)), *around(small, [a for a in range(0, 360, 20) if a % 60])]


kit("end", {
    "dark": speckled("#3a1d63", "#291247", "#5b3494", 101, 90),
    "crystal": speckled("#b47bf5", "#8f4fdf", "#e8c8ff", 102, 70),
    "glow": glowing("#ffffff", "#e0a8ff"),
    "teal": glowing("#dcfff6", "#2fd9b0"),
    "stars": disc(48, starry),
}, {
    "end_belt": [
        box((-.8, -.8, -7), (.8, .8, 9), "#dark"),
        box((-1.9, -1.9, -11), (1.9, 1.9, -6), "#crystal", light=12, turn=("z", 45, (0, 0, 0))),
        shine((-1.1, -1.1, -14), (1.1, 1.1, -10.6), "#glow", turn=("z", 45, (0, 0, 0))),
        shine((-.5, -.5, -17), (.5, .5, -13.8), "#glow"),
        shine((-1.6, -1.6, -3), (1.6, 1.6, 0), "#teal"),
        *mirrored([box((.8, -.3, 3.6), (4, .3, 9.4), "#crystal", light=10, turn=("y", 15, (.8, 0, 3.6)))]),
        box((-.3, .8, 3.6), (.3, 4, 9.4), "#crystal", light=10, turn=("x", -15, (0, .8, 3.6))),
        box((-.3, -4, 3.6), (.3, -.8, 9.4), "#crystal", light=10, turn=("x", 15, (0, -.8, 3.6))),
    ],
    "end_portal": end_gate(),
    "end_odlamek": [box((-1.3, -1.3, -4), (1.3, 1.3, 3), "#crystal", light=10), shine((-.7, -.7, -6.4), (.7, .7, -4), "#glow")],
})


# ---------------------------------------------------------------- Kusza otchłani: tentacles out of a rift

def abyss(r, angle):
    """The hole in the ground: black, with a torn violet rim."""
    edge = .84 + .08 * math.sin(angle * 5 + 1) + .06 * math.sin(angle * 11)
    if r > edge:
        return None
    if r > edge - .06:
        return "#d9b8ff"
    if r > edge - .15:
        return "#8a3dff"
    if r > edge - .26:
        return "#4b1490"
    return "#1c0638" if math.sin(angle * 4 - r * 11) > .3 else "#0d0220"


def veins(base, dark, glow, seed):
    """Dark flesh with glowing threads."""
    rnd = random.Random(seed)
    image = speckled(base, dark, base, seed, 90)
    draw = ImageDraw.Draw(image)
    for _ in range(3):
        x, y = rnd.randrange(16), rnd.randrange(16)
        for _ in range(6):
            to = (x + rnd.choice((-1, 0, 1)) * 2, y + rnd.choice((0, 1, 2)))
            draw.line((x, y, *to), fill=rgba(glow))
            x, y = to
    return image


kit("otchlan", {
    "flesh": veins("#3d1266", "#2a0a4a", "#8a3dff", 111),
    "dark": veins("#230640", "#16032b", "#5c1fb0", 112),
    "sucker": speckled("#c78bff", "#9a52ee", "#ecd2ff", 113, 50),
    "white": speckled("#efe2ff", "#cdb4ee", "#ffffff", 114, 40),
    "iris": glowing("#fff1b8", "#c04bff"),
    "slit": speckled("#0a0016", "#050009", "#1c0638", 115),
    "glow": glowing("#ffffff", "#b388ff"),
    "hole": disc(48, abyss),
}, {
    "otchlan_kula": [
        *ball("#dark", 5),
        *[shine([v - 1 for v in spot], [v + 1 for v in spot], "#glow")
          for spot in ((4.6, 1.4, -1.6), (-4.4, -1.6, 1.8), (1.2, 4.7, 1.4), (-1.6, -4.6, -1.2), (1.6, -1.2, -4.8))],
        *[box((-3, -3 + i * 2, 3 + i * 2), (3 - i * 1.6, 1 + i, 7 + i * 3), "#flesh") for i in range(3)],
    ],
    "otchlan_macka": [  # a block of a tentacle: suckers below, a ridge above
        box((-2.6, -2.2, -8.6), (2.6, 2.6, 8.6), "#flesh"),
        box((-1.8, 2.4, -8), (1.8, 3.4, 8), "#dark"),
        *[box((-1.7, -3.2, z), (1.7, -2, z + 3), "#sucker", light=9) for z in (-7.4, -2, 3.4)],
        *[box((-.6, 3.2, z), (.6, 4.8, z + 1.6), "#sucker", light=9) for z in (-5, 3)],
    ],
    "otchlan_koniec": [
        box((-2, -1.8, 3), (2, 2, 9), "#flesh"),
        box((-1.4, -1.2, -2.4), (1.4, 1.5, 3), "#flesh"),
        box((-.8, -.6, -7), (.8, 1.1, -2.4), "#dark"),
        shine((-.45, -.2, -10), (.45, .7, -7), "#glow"),
        *[box((-1.1, -2.6, z), (1.1, -1.4, z + 2), "#sucker", light=9) for z in (0, 4.6)],
    ],
    "otchlan_oko": [
        *ball("#white", 7),
        shine((-3.6, -3.6, -8.2), (3.6, 3.6, -6.8), "#iris"),
        box((-1, -3.4, -8.7), (1, 3.4, -8), "#slit"),
        *[box((-7.4, y, x), (-6.4, y + .5, x + 4), "#sucker") for x, y in ((-3, 1), (0, -2))],
    ],
    "otchlan_powieka": [  # the upper lid of the open eye; turned over it is the lower one
        box((-7.9, 4.8, -7.4), (7.9, 7.9, 7.4), "#flesh"),
        box((-7.9, 2.4, 2), (7.9, 5.2, 7.9), "#flesh"),
        box((-6.8, 6, -8.8), (6.8, 7.9, -7), "#dark"),
        *[box((x - .5, 6.6, -10.4), (x + .5, 7.6, -8.6), "#sucker") for x in (-5, -1.7, 1.7, 5)],
    ],
    "otchlan_dziura": [sheet("#hole", 8)],
})
