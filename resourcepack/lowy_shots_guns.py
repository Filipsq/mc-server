"""The shots of the guns of Łowcy ({@code lowy_shots.py})."""

import math
import random

from PIL import Image, ImageDraw

from lowy_shots_kit import (FADING, ball, box, card, clear, disc, extruded, faded, glowing, mirrored, picture, rgba, ring,
                            sheet, shine, speckled)

KITS = {}
MODELS = {}


def kit(name, textures, models):
    """Adds models that share their textures."""
    KITS[name] = textures
    MODELS.update({key: (name, elements) for key, elements in models.items()})


def letters(image, names):
    """The rows of letters for {@code extruded} of a small drawing: {@code names} is colour to letter."""
    return ["".join(names.get(image.getpixel((x, y)), ".") for x in range(image.width)) for y in range(image.height)]


# ---------------------------------------------------------------- Pistolet łowcy: a sight, a bullet and its case

def sight():
    """The hunter's sight, white so that the plugin can colour it."""
    image = Image.new("RGBA", (48, 48), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    white = rgba("#ffffff")
    for start in (12, 102, 192, 282):  # four arcs with gaps for the lines of the cross
        draw.arc((4, 4, 43, 43), start, start + 66, fill=white, width=3)
        draw.arc((13, 13, 34, 34), start + 12, start + 54, fill=white, width=1)
    for a, b in (((23, 0), (24, 13)), ((23, 34), (24, 47)), ((0, 23), (13, 24)), ((34, 23), (47, 24))):
        draw.rectangle((*a, *b), fill=white)
    draw.rectangle((22, 22, 25, 25), fill=white)
    return image


def bullet(shell, band):
    return [
        box((-1.7, -1.7, -1), (1.7, 1.7, 5.4), shell),
        box((-1.9, -1.9, 2.4), (1.9, 1.9, 3.6), band),
        box((-1.35, -1.35, -3.8), (1.35, 1.35, -1), shell),
        box((-.85, -.85, -5.8), (.85, .85, -3.8), shell),
        box((-.4, -.4, -6.8), (.4, .4, -5.8), shell),
    ]


kit("pistolet", {
    "brass": speckled("#d9a441", "#b07d28", "#ffdf94", 121, 60),
    "copper": speckled("#c9743a", "#a35726", "#f0a56c", 122, 60),
    "dark": speckled("#3a3d44", "#292b31", "#565a63", 123),
    "smoke": speckled("#c9ccd2", "#aeb2ba", "#e6e8ec", 124, 80),
    "heat": glowing("#fff7d0", "#ffb52e"),
}, {
    "pistolet_kula": [*bullet("#copper", "#brass"), shine((-1.2, -1.2, 5.4), (1.2, 1.2, 7.4), "#heat")],
    "pistolet_luska": [
        box((-1.8, -1.8, -4.6), (1.8, 1.8, 4), "#brass"),
        box((-1.2, -1.2, -4.8), (1.2, 1.2, -4.5), "#dark"),
        box((-2.2, -2.2, 4), (2.2, 2.2, 5.2), "#brass"),
    ],
    "pistolet_dym": [
        *ball("#smoke", 5),
        box((2, -1, -4), (6.4, 3, 1), "#smoke"), box((-6, -3, -1), (-2, 1.4, 3.6), "#smoke"),
        box((-2, 2.4, 1), (2.6, 6.2, 5), "#smoke"),
    ],
})
kit("celownik", {"sight": sight()}, {"celownik": [card("#sight", 8, tint=True)]})


# ---------------------------------------------------------------- Rewolwer szeryfa: a cylinder and a sheriff's star

def cylinder():
    """The front of a revolver's cylinder: six chambers with golden rims."""
    size = 17
    image = Image.new("RGB", (size, size), "#000000")
    draw = ImageDraw.Draw(image)
    middle = (size - 1) / 2
    draw.ellipse((0, 0, size - 1, size - 1), fill="#0000d0", outline="#0000a0")
    for i in range(6):
        angle = i * math.pi / 3 + math.pi / 6
        x, y = middle + 5.1 * math.sin(angle), middle - 5.1 * math.cos(angle)
        for dx in range(-2, 3):
            for dy in range(-2, 3):
                spot = (round(x) + dx, round(y) + dy)
                if abs(dx) + abs(dy) < 4:
                    image.putpixel(spot, (0, 0, 9) if abs(dx) + abs(dy) < 2 or dx == dy == 0 else (0, 0, 7))
    for dx, dy in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
        image.putpixel((int(middle) + dx, int(middle) + dy), (0, 0, 7))
    return letters(image, {(0, 0, 208): "s", (0, 0, 160): "d", (0, 0, 9): "k", (0, 0, 7): "g"})


def badge():
    """The star of a sheriff: five points with balls on them, a round plate in the middle."""
    size = 23
    big = Image.new("RGB", (size * 8, size * 8), "#000000")
    draw = ImageDraw.Draw(big)
    middle = size * 4

    def star(far, near, colour):
        points = []
        for i in range(10):
            out = (far if i % 2 == 0 else near) * 8
            angle = i * math.pi / 5
            points.append((middle + out * math.sin(angle), middle - out * math.cos(angle)))
        draw.polygon(points, fill=colour)

    star(10.6, 5.2, "#0000a0")
    star(8.6, 4.4, "#0000d0")
    for i in range(5):
        angle = i * 2 * math.pi / 5
        x, y = middle + 9.8 * 8 * math.sin(angle), middle - 9.8 * 8 * math.cos(angle)
        draw.ellipse((x - 13, y - 13, x + 13, y + 13), fill="#0000f0")
    draw.ellipse((middle - 34, middle - 34, middle + 34, middle + 34), fill="#0000a0")
    draw.ellipse((middle - 26, middle - 26, middle + 26, middle + 26), fill="#0000f0")
    small = big.resize((size, size), Image.NEAREST)
    return letters(small, {(0, 0, 208): "s", (0, 0, 160): "d", (0, 0, 240): "l"})


kit("rewolwer", {
    "s": speckled("#a9b0bb", "#868d99", "#dfe4ea", 131, 60),
    "d": speckled("#5f6570", "#474c56", "#868d99", 132, 60),
    "k": speckled("#17181c", "#0e0f12", "#24262c", 133),
    "g": speckled("#f2b93b", "#cf9022", "#ffe08a", 134, 60),
    "copper": speckled("#b5651d", "#8f4c12", "#e0934a", 135, 60),
    "heat": glowing("#fff7d0", "#ffb52e"),
}, {
    "rewolwer_kula": [*bullet("#g", "#copper"), shine((-1.2, -1.2, 5.4), (1.2, 1.2, 8), "#heat")],
    "rewolwer_bebenek": [
        *extruded(cylinder(), 1, 7),
        *ring("#s", 7.4, 1, 1, steps=4)[:0],
        box((-2, -2, 3.4), (2, 2, 7), "#d"), box((-1, -1, -5), (1, 1, -3.4), "#g"),
    ],
})
kit("szeryf", {
    "s": speckled("#ffcf4d", "#f0b22e", "#ffe890", 136, 60),
    "d": speckled("#c98a1c", "#a66c10", "#e6ab3a", 137, 60),
    "l": speckled("#fff0a8", "#ffdf75", "#ffffff", 138, 40),
}, {"rewolwer_gwiazda": extruded(badge(), 1, 2.4, light=10)})


# ---------------------------------------------------------------- Karabin tropiciela: footprints, a scout and a lock

PAW = """
................
....##....##....
...####..####...
...####..####...
...####..####...
.##.##....##.##.
####........####
####..####..####
####.######.####
.##.########.##.
...##########...
...##########...
...##########...
....###..###....
................
................
""".split()


def scan():
    """The net of light that runs over the animal."""
    image = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    for i in range(0, 32, 5):
        draw.line((i, 0, i, 31), fill=rgba("#4dff9a", 90))
        draw.line((0, i, 31, i), fill=rgba("#4dff9a", 90))
    draw.rectangle((0, 0, 31, 31), outline=rgba("#c9ffe0", 235), width=2)
    return image


kit("karabin", {
    "hull": speckled("#2f4a3d", "#223a2f", "#446a57", 141, 80),
    "plate": speckled("#8fa39a", "#6f837a", "#c2d2ca", 142, 60),
    "dark": speckled("#1d2622", "#141b18", "#2f3d36", 143),
    "glow": glowing("#f0fff6", "#4dff9a"),
    "halo": clear("#4dff9a", 80),
    "rotor": disc(32, lambda r, a: ("#d8f5e6", 120) if r < .97 and (r > .86 or abs(math.sin(a)) < .2 and r > .1)
                  else ("#9fc9b4", 50) if r < .9 else None),
    "scan": scan(),
}, {
    "karabin_kula": [
        shine((-.8, -.8, -7), (.8, .8, 8), "#glow"),
        shine((-.4, -.4, -10), (.4, .4, -7), "#glow"),
        box((-1.6, -1.6, -5), (1.6, 1.6, 9), "#halo", light=15, whole=True),
    ],
    "karabin_naroznik": [  # the corner of a box of light, its arms along x, y and z
        shine((-.7, -.7, -.7), (6, .7, .7), "#glow"), shine((-.7, .7, -.7), (.7, 6, .7), "#glow"),
        shine((-.7, -.7, .7), (.7, .7, 6), "#glow"),
    ],
    "karabin_dron": [
        box((-4, -1.6, -5), (4, 2, 5), "#hull"),
        box((-3, 2, -3.4), (3, 3, 4), "#plate"),
        box((-2.4, -3.6, -4.8), (2.4, -1.4, -.8), "#dark"),
        shine((-1.4, -3.2, -5.4), (1.4, -1.6, -4.7), "#glow"),
        shine((-1.2, -4, -3.8), (1.2, -3.5, -1.8), "#glow"),
        *[e for x in (-1, 1) for z in (-1, 1) for e in (
            box((x * 7 - 3.4, .2, z * 6 - .7), (x * 7 + 3.4, 1.2, z * 6 + .7), "#plate"),
            box((x * 9.6 - 1.1, 0, z * 6 - 1.1), (x * 9.6 + 1.1, 3, z * 6 + 1.1), "#dark"),
            {**sheet("#rotor", 5.6), "from": [x * 9.6 + 2.4, 11.2, z * 6 + 2.4], "to": [x * 9.6 + 13.6, 11.2, z * 6 + 13.6]},
        )],
        *mirrored([shine((3.8, -.4, 2), (4.4, .6, 4.4), "#glow")]),
    ],
    "karabin_skan": [sheet("#scan", 8)],
})
for step, left in FADING.items():
    kit("karabin_lapa" + step, {"paw": faded(picture(PAW, {"#": "#5dffa6"}), left)},
        {"karabin_lapa" + step: [sheet("#paw", 8)]})


# ---------------------------------------------------------------- Snajperka kosmiczna: a satellite and its beam

def panel():
    image = Image.new("RGBA", (16, 16), rgba("#1b3f8f"))
    draw = ImageDraw.Draw(image)
    for i in range(0, 16, 5):
        draw.line((i, 0, i, 15), fill=rgba("#8ad8ff"))
        draw.line((0, i, 15, i), fill=rgba("#8ad8ff"))
    draw.line((2, 13, 13, 2), fill=rgba("#4f86e0"))
    return image


kit("kosmos", {
    "hull": speckled("#e6eaf2", "#bfc6d4", "#ffffff", 151, 50),
    "dark": speckled("#4a5064", "#363b4c", "#6b7288", 152, 70),
    "foil": speckled("#f0b84a", "#d1922a", "#ffe08a", 153, 90),
    "panel": panel(),
    "cyan": glowing("#ffffff", "#8ad8ff"),
    "violet": glowing("#f3dcff", "#b45cff"),
    "core": clear("#ffffff", 255), "mid": clear("#8ad8ff", 120), "out": clear("#b45cff", 60),
}, {
    "kosmos_pocisk": [
        shine((-.9, -.9, -10), (.9, .9, 8), "#cyan"),
        shine((-.45, -.45, -14), (.45, .45, -10), "#cyan"),
        box((-1.5, -1.5, -3), (1.5, 1.5, 3), "#hull"),
        *mirrored([shine((1.4, -.3, 1), (3.6, .3, 7), "#violet", turn=("y", 15, (1.4, 0, 1)))]),
        shine((-.3, 1.4, 1), (.3, 3.6, 7), "#violet", turn=("x", -15, (0, 1.4, 1))),
        shine((-.3, -3.6, 1), (.3, -1.4, 7), "#violet", turn=("x", 15, (0, -1.4, 1))),
    ],
    "kosmos_pierscien": ring("#cyan", 8, .9, .9, light=15, whole=True),
    "kosmos_satelita": [
        box((-3.4, -4, -3.4), (3.4, 5, 3.4), "#foil"),
        box((-3.8, 4, -3.8), (3.8, 6.4, 3.8), "#hull"),
        box((-1.8, 6.4, -1.8), (1.8, 8, 1.8), "#dark"),
        box((-.4, 8, -.4), (.4, 13, .4), "#hull"),
        shine((-.9, 12.6, -.9), (.9, 14.4, .9), "#violet"),
        box((-2.4, -8, -2.4), (2.4, -4, 2.4), "#dark"),  # the cannon points down
        box((-3.4, -10.4, -3.4), (3.4, -8, 3.4), "#hull"),
        shine((-2, -11.2, -2), (2, -10.2, 2), "#cyan"),
        *mirrored([
            box((3.4, -.6, -.6), (7, .6, .6), "#dark"),
            box((7, -.3, -5), (23, .3, 5), "#panel", light=6),
            box((14.6, -.5, -5.3), (15.4, .5, 5.3), "#hull"),
        ]),
        shine((-1.2, 0, -3.9), (1.2, 2.4, -3.2), "#cyan"), shine((-1.2, 0, 3.2), (1.2, 2.4, 3.9), "#cyan"),
    ],
    "kosmos_promien": [  # a block of the beam, for ShotFx.stretch
        box((-1.6, -1.6, -8), (1.6, 1.6, 8), "#core", light=15), box((-3.2, -3.2, -8), (3.2, 3.2, 8), "#mid", light=15),
        box((-5.2, -5.2, -8), (5.2, 5.2, 8), "#out", light=15),
    ],
    "kosmos_namiar": [shine((-.3, -.3, -8), (.3, .3, 8), "#violet")],
})


# ---------------------------------------------------------------- Strzelba burzy: ball lightning between coils

kit("tesla", {
    "white": clear("#ffffff", 255),
    "inner": clear("#c9f0ff", 115), "outer": clear("#3f74f0", 70),
    "arc": glowing("#ffffff", "#7fd0ff"),
    "metal": speckled("#5b6b8c", "#46536f", "#8294b8", 161, 80),
    "dark": speckled("#2b3347", "#1e2434", "#404a63", 162, 80),
    "copper": speckled("#d17a3a", "#a85a24", "#f5a868", 163, 60),
}, {
    "tesla_kula": [
        *ball("#white", 2.6, light=15), *ball("#inner", 4, light=15), *ball("#outer", 5.6, light=15),
        *[shine(a, b, "#arc") for a, b in (((4, -.4, -.4), (7.4, .4, .4)), ((-7, 1, -.4), (-3.6, 1.8, .4)),
                                           ((-.4, 4, .6), (.4, 7.2, 1.4)), ((.6, -7, -1), (1.4, -3.8, -.2)),
                                           ((-1.2, -.4, 4), (-.4, .4, 7.2)), ((.4, .6, -7), (1.2, 1.4, -4)))],
    ],
    "tesla_cewka": [  # stands on the middle of the model
        box((-4, 0, -4), (4, 2, 4), "#dark"),
        box((-1.6, 2, -1.6), (1.6, 14, 1.6), "#metal"),
        *[box((-2.5, y, -2.5), (2.5, y + 1.3, 2.5), "#copper") for y in (3, 5.2, 7.4, 9.6, 11.8)],
        *ring("#metal", 3.8, 2, 2, steps=8, whole=False)[:0],
        box((-3.8, 14, -3.8), (3.8, 16, 3.8), "#metal"),
        box((-2.2, 15.6, -2.2), (2.2, 18, 2.2), "#dark"),
        shine((-1.6, 18, -1.6), (1.6, 21, 1.6), "#arc"),
    ],
})


# ---------------------------------------------------------------- Działo gwiezdne: a star that collapses and bursts

def granules(seed, heart, warm, hot):
    """The boiling face of a star."""
    rnd = random.Random(seed)
    image = Image.new("RGBA", (16, 16), rgba(warm))
    for _ in range(46):
        x, y = rnd.randrange(16), rnd.randrange(16)
        colour = rgba(heart if rnd.random() < .6 else hot)
        for dx, dy in ((0, 0), (1, 0), (0, 1)):
            image.putpixel(((x + dx) % 16, (y + dy) % 16), colour)
    return image


def halo(r, angle):
    """The ring around a star: white inside, then gold, pink and violet, gone at the edge."""
    if r < .5 or r > .99:
        return None
    k = (r - .5) / .49
    band = math.sin(k * 31) * .5 + .5
    colour = "#ffffff" if k < .1 else "#fff1a8" if k < .3 else "#ffb3f0" if k < .55 else "#b48cff" if k < .8 else "#7a5cff"
    return colour, int((235 - 150 * k) * (.7 + .3 * band))


def globe(seed, sea, land, other):
    rnd = random.Random(seed)
    image = speckled(sea, sea, other, seed, 30)
    draw = ImageDraw.Draw(image)
    for _ in range(5):
        x, y = rnd.randrange(16), rnd.randrange(16)
        draw.rectangle((x, y, x + rnd.randrange(2, 6), y + rnd.randrange(1, 4)), fill=rgba(land))
    return image


def striped(colours):
    image = Image.new("RGBA", (16, 16))
    draw = ImageDraw.Draw(image)
    for y in range(16):
        draw.line((0, y, 15, y), fill=rgba(colours[(y // 2) % len(colours)]))
    return image


kit("slonce", {
    "face": granules(171, "#fffbe0", "#ffe26a", "#ffb52e"),
    "hot": granules(172, "#ffffff", "#fff3b0", "#ffe26a"),
    "black": speckled("#0b0618", "#05020c", "#1d1040", 173),
    "rim": glowing("#ffffff", "#c9a8ff"),
    "earth": globe(174, "#3f8fe0", "#4fbf6a", "#ffffff"),
    "mars": striped(("#e07a4a", "#f0a05c", "#c95f3a", "#f5c08a")),
    "ice": globe(176, "#a77aff", "#6fe0d0", "#e2ccff"),
    "ring": disc(32, lambda r, a: ("#ffe0b0", 210) if .62 < r < .98 and int(r * 22) % 3 else None),
}, {
    "slonce_kula": [
        *[{**e, "light_emission": 15} for e in ball("#face", 7)],
        box((-4.8, -4.7, -4.8), (4.8, 4.7, 4.8), "#hot", light=15, turn=("y", 45, (0, 0, 0))),
        box((-4.7, -4.8, -4.8), (4.7, 4.8, 4.8), "#hot", light=15, turn=("x", 45, (0, 0, 0))),
    ],
    "slonce_biel": [
        *[{**e, "light_emission": 15} for e in ball("#hot", 7)],
        box((-4.8, -4.7, -4.8), (4.8, 4.7, 4.8), "#hot", light=15, turn=("z", 45, (0, 0, 0))),
    ],
    "slonce_mrok": [*ball("#black", 5), *ring("#rim", 7.4, .8, .8, light=15, whole=True)],
    "slonce_planeta_a": ball("#earth", 4, light=8),
    "slonce_planeta_b": [*ball("#mars", 3.6, light=8),
                         {**sheet("#ring", 7.4), "rotation": {"axis": "z", "angle": 22.5, "origin": [8, 8, 8]}}],
    "slonce_planeta_c": ball("#ice", 3, light=8),
})
for step, left in FADING.items():
    kit("slonce_pierscien" + step, {"halo": faded(disc(64, halo), left)},
        {"slonce_pierscien" + step: [sheet("#halo", 8)]})
