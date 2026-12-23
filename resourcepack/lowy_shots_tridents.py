"""The throws of the tridents of Łowcy ({@code lowy_shots.py})."""

import math
import random

from PIL import Image, ImageDraw

from lowy_shots_kit import around, box, clear, disc, glowing, mirrored, rgba, ring, sheet, shine, speckled

KITS = {}
MODELS = {}


def kit(name, textures, models):
    """Adds models that share their textures."""
    KITS[name] = textures
    MODELS.update({key: (name, elements) for key, elements in models.items()})


def trident():
    """Three prongs with barbs on a long shaft; both tridents have this shape."""
    return [
        box((-.9, -.9, -5), (.9, .9, 22), "#shaft"),
        *[box((-1.4, -1.4, z), (1.4, 1.4, z + 2), "#wrap") for z in (1, 7, 13)],
        box((-1.6, -1.6, 21), (1.6, 1.6, 23.6), "#wrap"),
        box((-6.6, -1.1, -6.4), (6.6, 1.1, -4), "#metal"),
        shine((-1.7, -1.7, -7), (1.7, 1.7, -3.6), "#glow"),
        box((-.9, -.9, -17), (.9, .9, -6), "#metal"),
        shine((-.5, -.5, -23), (.5, .5, -17), "#glow"),
        *mirrored([
            box((5, -.9, -14), (6.7, .9, -5), "#metal"),
            shine((5.4, -.5, -19), (6.3, .5, -14), "#glow"),
            box((3.8, -.5, -14), (5.2, .5, -12), "#metal"),
            box((.8, -.5, -17), (2.2, .5, -15), "#metal"),
        ]),
    ]


# ---------------------------------------------------------------- Trójząb głębin: a shark out of a pool

def water(r, angle):
    """A pool seen from above: deep in the middle, waves of light, foam at the edge."""
    edge = .93 + .04 * math.sin(angle * 9) + .03 * math.sin(angle * 4 + 2)
    if r > edge:
        return None
    if r > edge - .07:
        return "#ffffff", 235
    if r > edge - .15:
        return "#a8f5e8", 225
    wave = math.sin(r * 24 + math.sin(angle * 5) * 1.4)
    return ("#2fb7c9", 225) if wave > .72 else ("#0f7fae", 230) if r > .5 else ("#0a5a8c", 240)


def sheet_of_water(seed):
    """Water thrown up: streaks and foam on a see-through blue."""
    rnd = random.Random(seed)
    image = Image.new("RGBA", (16, 16), rgba("#2fa9d0", 175))
    draw = ImageDraw.Draw(image)
    for x in range(16):
        y = rnd.randrange(12)
        draw.line((x, y, x, y + rnd.randrange(2, 7)), fill=rgba("#a8f0ff" if rnd.random() < .5 else "#1481b5", 200))
        if rnd.random() < .6:
            draw.line((x, 0, x, rnd.randrange(3)), fill=rgba("#ffffff", 235))
    return image


def shark_teeth(y, up):
    """A row of teeth around the front of a jaw."""
    high = 1.5 if up else -1.5
    low, top = sorted((y, y + high))
    front = [box((x - .55, low, -12.2), (x + .55, top, -11.2), "#tooth") for x in (-3, -1, 1, 3)]
    sides = mirrored([box((3.5, low, z), (4.4, top, z + 1.1), "#tooth") for z in (-10, -7.6, -5.2, -2.8)])
    return front + sides


kit("glebiny", {
    "shaft": speckled("#1f7f86", "#145c66", "#3fae9f", 181, 80),
    "wrap": speckled("#d9c08a", "#b59860", "#f5e6bd", 182, 60),
    "metal": speckled("#5fd0b0", "#3da88f", "#b0f5de", 183, 80),
    "glow": glowing("#f0fffb", "#7fffd4"),
}, {"glebiny_trojzab": trident()})
kit("rekin", {
    "back": speckled("#4a7f9c", "#386680", "#6ba3bf", 184, 90),
    "belly": speckled("#e4f2f5", "#c3dbe2", "#ffffff", 185, 60),
    "tooth": speckled("#ffffff", "#e6eef0", "#ffffff", 186, 30),
    "mouth": speckled("#b8384a", "#8f2433", "#d95a6a", 187, 60),
    "eye": speckled("#10161c", "#080b0e", "#1c2630", 188),
    "glow": glowing("#f0fffb", "#7fffd4"),
}, {
    "rekin_glowa": [
        box((-5, .4, -5), (5, 6.4, 7), "#back"),
        box((-4.4, 1, -10.6), (4.4, 5.6, -5), "#back"),
        box((-3.2, 1.8, -14.4), (3.2, 4.8, -10.6), "#back"),
        box((-4.4, -.4, -12), (4.4, 1, 6), "#belly"),
        box((-3.4, -.6, -10.6), (3.4, -.3, 5), "#mouth"),
        *shark_teeth(-.4, False),
        *mirrored([
            box((4.6, 2.6, -6), (5.3, 4.2, -4.2), "#eye"), shine((5.1, 3.4, -5.6), (5.4, 4, -5), "#glow"),
            *[box((4.9, .8, z), (5.2, 5, z + .7), "#eye") for z in (2, 3.8, 5.6)],
        ]),
    ],
    "rekin_szczeka": [  # hangs on a hinge at the middle of the model
        box((-4.2, -2.6, -15), (4.2, -.4, 0), "#belly"),
        box((-3.4, -.5, -14), (3.4, -.1, -1), "#mouth"),
        *[{**e, "from": [e["from"][0], e["from"][1] - .4, e["from"][2] - 3],
           "to": [e["to"][0], e["to"][1] - .4, e["to"][2] - 3]} for e in shark_teeth(0, True)],
    ],
    "rekin_tulow": [
        box((-5.8, 0, -8), (5.8, 6.6, 8), "#back"), box((-5.2, -4.4, -8), (5.2, 0, 8), "#belly"),
        box((-4, 6.4, -6), (4, 7.6, 7), "#back"),
        box((-.9, 7.4, -3), (.9, 11, 4.6), "#back"), box((-.8, 11, -.4), (.8, 14, 4.8), "#back"),
        box((-.7, 14, 2), (.7, 16.4, 5.4), "#back"),
        *mirrored([box((5, -2, -3), (13, -.8, 2.4), "#back", turn=("z", -22.5, (5, -1.4, 0))),
                   box((11, -2, -.4), (16.4, -1, 3.2), "#back", turn=("z", -22.5, (5, -1.4, 0)))]),
    ],
    "rekin_ogon": [
        box((-3.8, -2.6, -8), (3.8, 4.8, 1), "#back"), box((-2.4, -1.4, 1), (2.4, 3.4, 8), "#back"),
        box((-3.2, -3.4, -8), (3.2, -2, 0), "#belly"),
        box((-.8, 2, 6.4), (.8, 8, 10.4), "#back"), box((-.7, 7, 8.4), (.7, 13, 12.4), "#back"),
        box((-.8, -4.6, 7), (.8, 1, 10.6), "#back"), box((-.7, -8, 9), (.7, -4, 12), "#back"),
    ],
    "rekin_pletwa": [  # what is seen of it above the water
        box((-2.6, -1.4, -7), (2.6, .6, 7), "#back"),
        box((-1, .4, -4.4), (1, 5, 4.4), "#back"), box((-.9, 5, -1.6), (.9, 9.4, 4.8), "#back"),
        box((-.8, 9.4, 1.4), (.8, 12.8, 5.6), "#back"), box((-.6, 12.8, 3.8), (.6, 15, 6.6), "#back"),
    ],
})
kit("woda", {"pool": disc(48, water), "a": sheet_of_water(191), "b": sheet_of_water(192), "foam": clear("#ffffff", 235)}, {
    "woda_tafla": [sheet("#pool", 8, light=9)],
    "woda_plusk": [  # a crown of water that stands on the middle of the model
        *around([box((-2.6, 0, 6), (2.6, 9, 7.6), "#a", light=10), box((-1.5, 9, 6.8), (1.5, 13.4, 8.2), "#b", light=10),
                 box((-.8, 13.6, 7.6), (.8, 15.4, 9.2), "#foam", light=12)], range(0, 360, 45)),
        *around([box((-1.6, 0, 3.4), (1.6, 13, 4.8), "#b", light=10), box((-.8, 13, 3.8), (.8, 17, 5), "#a", light=10)],
                [22.5 + i * 60 for i in range(6)]),
    ],
    "woda_kropla": [box((-1.4, -1.4, -1.4), (1.4, 1.4, 1.4), "#a", light=10),
                    box((-.8, 1.4, -.8), (.8, 2.8, .8), "#foam", light=12)],
    "woda_wstega": [box((-1.3, -.5, -8.4), (1.3, .5, 8.4), "#a", light=10)],
})


# ---------------------------------------------------------------- Trójząb sztormu: a whirlwind full of lightning

def gust(seed, high):
    """A ring of torn wind: pieces of a hoop at different heights, some of them missing."""
    rnd = random.Random(seed)
    out = []
    for i in range(16):
        if rnd.random() < .22:
            continue
        wide, y = rnd.uniform(.5, 1.6), rnd.uniform(-high, high)
        long = 8 * math.tan(math.pi / 16) + .3
        texture = "#white" if rnd.random() < .35 else "#wind" if rnd.random() < .6 else "#deep"
        out += around([box((-long, y - wide, 7.4), (long, y + wide, 8), texture, light=12)], [i * 22.5])
    return out


kit("sztorm", {
    "shaft": speckled("#3a2f8f", "#2a2170", "#5a4cc0", 201, 80),
    "wrap": speckled("#e6e2ff", "#c2baf0", "#ffffff", 202, 60),
    "metal": speckled("#a9b8e8", "#8494cf", "#e0f0ff", 203, 80),
    "glow": glowing("#ffffff", "#9ed8ff"),
    "white": clear("#ffffff", 200), "wind": clear("#cfe6ff", 130), "deep": clear("#7f7bd8", 120),
}, {
    "sztorm_trojzab": trident(),
    "sztorm_wir_a": gust(204, 2), "sztorm_wir_b": gust(207, 2),
})
