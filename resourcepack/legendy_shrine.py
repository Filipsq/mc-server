"""The Jade Kitsune as tall as she should be: a white fox of seven blocks with nine tails, who guards the shrine in the
bamboo (see Lair.SHRINE). How giants are drawn is in legendy_giants.py.

Her tails hang down in the model, link under link, so that one picture runs along the whole tail, from white fur to the
jade flame at its tip; the plugin lifts them (VixenMotion). She wears a mask of jade, a rope of straw with paper strips
round her neck and marks of light on her fur. As the Nine Flames she is a red fox who burns, half of her mask is gone.

    python3 legendy_shrine.py        draws only her and what she plays with
"""

import json
import math
import os
import random

from PIL import Image, ImageDraw

import legendy_giants
import legendy_rigs
from legendy_attack_kit import UPRIGHT, standing
from legendy_camp import SKINS as CAMP
from legendy_court import SKINS as COURT
from legendy_crater import SKINS as CRATER
from legendy_crater import _spread
from legendy_giants import FOOT, SIZE, noise, picture, plane, skins
from legendy_glade import Fungus
from legendy_rigs import PACK, _mix, _rgb

KEY = "vixen"
SCALE = 2.7
WHERE = os.path.join(PACK, "textures", "item", "legendy")
# Pictures that move have so many frames; the game keeps only one of them in its atlas.
FRAMES = 8

# What becomes of her when nine flames take hold of her.
FURY = {"shr_w": "shr_f", "shr_wd": "shr_fd", "shr_j": "krag_fa", "shr_rope": "krag_d", "coral": "sun",
        "shr_leg": "shr_fleg", "shr_tail": "shr_ftail", "shr_fringe": "shr_ffringe", "shr_mark": "shr_fmark",
        "shr_flame": "shr_fflame", "foxfire": "sun"}


# ---------------------------------------------------------------- skins


def _fur(base, dark, light, locks=96):
    """Long soft fur: locks that lie over each other, each with a bright back and a shadow beside its tip."""
    def paint(rng):
        cloud, fine, out = noise(rng, SIZE, 16), noise(rng, SIZE, 4), {}
        for y in range(SIZE):
            for x in range(SIZE):
                out[x, y] = _mix(_rgb(base), _rgb(dark), .30 * cloud(x, y) + .30 * fine(x, y))
        for a, b, t in sorted(_spread(rng, locks), key=lambda p: -p[1]):
            long, wide, bend = 11 + 7 * t, 2.7 + 1.1 * t, rng.uniform(-3, 3)
            tone = rng.uniform(-.12, .16)
            for i in range(int(long) + 1):
                v = i / long
                half, mid = wide * math.sqrt(max(0, 1 - v)) * min(1, .45 + 2 * v), a + bend * v * v
                for x in range(math.floor(mid - half), math.ceil(mid + half) + 1):
                    u, at = (x - mid) / max(.6, half), (x % SIZE, int(b + i) % SIZE)
                    if abs(u) > 1:
                        continue
                    c = _mix(_rgb(light), _rgb(base), max(0, min(1, .15 + .75 * v + tone + .25 * u)))
                    if u > .45:
                        c = _mix(c, _rgb(dark), .28 + .40 * v)
                    out[at] = _mix(c, out[at], .12)
        return out
    return paint


def _jade(base, dark, light, vein):
    """Polished stone: clouds in its depth, pale veins, and gleams that are not where one expects them."""
    def paint(rng):
        big, small, out = noise(rng, SIZE, 16), noise(rng, SIZE, 8), {}
        for y in range(SIZE):
            for x in range(SIZE):
                n = .6 * big(x, y) + .4 * small(x, y)
                c = _mix(_rgb(base), _rgb(dark), max(0, min(.9, (n - .45) * 2.6)))
                c = _mix(c, _rgb(light), max(0, min(.8, (.42 - n) * 2.8)))
                line = abs(math.sin((x + y * .6 + 16 * big(y, x)) * math.pi / 16))
                out[x, y] = _mix(c, _rgb(vein), .75 * max(0, 1 - line / .16))
        for a, b, t in _spread(rng, 12):
            for i in range(3 + int(4 * t)):
                at = (int(a + i) % SIZE, int(b - i * .5) % SIZE)
                out[at] = _mix(out[at], (255, 255, 255), .7)
        return out
    return paint


def _straw(base, dark, light):
    """A rope of rice straw: strands laid round each other, and blades that stand off."""
    def paint(rng):
        fine, out = noise(rng, SIZE, 4), {}
        for y in range(SIZE):
            for x in range(SIZE):
                v = (x + y * .5) % 8 / 8
                ridge = math.sin(v * math.pi)
                c = _mix(_rgb(dark), _rgb(base), min(1, .1 + 1.2 * ridge))
                c = _mix(c, _rgb(light), max(0, ridge - .6) * 1.5 + .25 * (((x * 2 - y) // 2) % 3 == 0) * ridge)
                out[x, y] = _mix(c, _rgb(dark), .25 * fine(x, y))
        return out
    return paint


# name -> (painter, shading from top to bottom, whether it glows)
SKINS = {
    "shr_w": (_fur("f1ece9", "a9a2bd", "ffffff"), .16),
    "shr_wd": (_fur("cbc3cd", "837b98", "e9e3ea"), .18),
    "shr_j": (_jade("2fb389", "0c6352", "93f2c9", "e4fff2"), .26),
    "shr_rope": (_straw("e6cc8e", "86642f", "fff3cb"), .14),
    # The Nine Flames.
    "shr_f": (_fur("ea5a1e", "8a1710", "ffb347"), .12, True),
    "shr_fd": (_fur("a62a14", "4c0b0e", "e2611f"), .14, True),
    "shr_fw": (_fur("ffe0a2", "d98a3c", "fffbe6"), .12, True),
}


def _save(name, tile, frames=1):
    path = os.path.join(WHERE, "r_" + name + ".png")
    tile.save(path)
    if frames > 1:
        with open(path + ".mcmeta", "w", encoding="utf-8") as f:
            json.dump({"animation": {"frametime": 2, "width": SIZE, "height": SIZE}}, f)


def _shades(stops, v):
    """The colour at v between stops of (place, colour)."""
    for (a, one), (b, two) in zip(stops, stops[1:]):
        if v <= b:
            return _mix(_rgb(one), _rgb(two), max(0, (v - a) / (b - a)))
    return _rgb(stops[-1][1])


def _strip(name, seed, stops, dark, ragged, frames=1, glows=False):
    """Fur that changes its colour from the top to the bottom of the picture, with tongues where it does."""
    legendy_giants.SKINS[name] = (None, 0, glows)
    rng = random.Random(seed)
    cloud, fine = noise(rng, SIZE, 16), noise(rng, SIZE, 4)
    p, q = rng.uniform(0, 6), rng.uniform(0, 6)
    strands = [rng.random() for _ in range(SIZE)]
    tile = Image.new("RGB", (SIZE, SIZE * frames))
    for frame in range(frames):
        go = frame * 2 * math.pi / frames
        for x in range(SIZE):
            turn = x * 2 * math.pi / SIZE
            for y in range(SIZE):
                tongue = 3.4 * math.sin(3 * turn + p + go) + 2.6 * math.sin(7 * turn + q - 2 * go) + 7 * (cloud(x, y) - .5)
                tongue += 5 * (strands[(x + y // 12) % SIZE] - .5)
                at = x + 1.1 * math.sin((y + 20 * cloud(x, y)) * math.pi / 32)
                i = math.floor(at)
                wave = strands[i % SIZE] * (1 - at + i) + strands[(i + 1) % SIZE] * (at - i)
                c = _shades(stops, (y + ragged * tongue * min(1, y / 14, (SIZE - y) / 9)) / (SIZE - 1))
                c = _mix(c, _rgb(dark), .24 * max(0, 1 - wave / .3) + .10 * fine(x, y))
                c = _mix(c, (255, 255, 255), .5 * max(0, wave - .72))
                tile.putpixel((x, frame * SIZE + y), tuple(int(v) for v in c))
    _save(name, tile, frames)


def _fringe(name, seed, tones):
    """Four hems of sixteen texels each: short locks, locks in the shade, long feathers, and gold thread."""
    rng, k = random.Random(seed), 4
    big = Image.new("RGBA", (SIZE * k, SIZE * k))
    draw = ImageDraw.Draw(big)
    for row, (base, dark, light, long, wide) in enumerate(tones):
        top = row * 16
        for layer, tone in enumerate((dark, base, light)):
            step = wide * (1.05 if layer < 2 else 2.2)
            n = round(SIZE / step)
            for i in range(-1, n + 1):
                x = (i + .5 * (layer % 2) + rng.uniform(-.2, .2)) * SIZE / n
                deep = long * (1, .86, .62)[layer] * rng.uniform(.78, 1)
                bend = rng.uniform(-.7, .9) * wide * .8
                half = wide * (.72, .62, .34)[layer]
                points = [(x - half, top), (x + half, top), (x + half * .8 + bend * .4, top + deep * .55),
                          (x + bend, top + deep), (x - half * .6 + bend * .3, top + deep * .5)]
                draw.polygon([(a * k, max(top, min(top + 15.6, b)) * k) for a, b in points],
                             fill=tuple(int(v) for v in _rgb(tone)) + (255,))
    _cut(big).save(os.path.join(WHERE, "r_" + name + ".png"))


def _cut(big, least=110):
    """A large drawing made small, with edges that are either there or not."""
    small, tile = big.resize((SIZE, SIZE), Image.LANCZOS), Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        for x in range(SIZE):
            *c, a = small.getpixel((x, y))
            if a > least:
                tile.putpixel((x, y), tuple(c) + (255,))
    return tile


def _brush(points, wide):
    """A stroke of a brush along the points, thick in the middle and pointed at its ends."""
    left, right, n = [], [], len(points) - 1
    for i, (x, y) in enumerate(points):
        (a, b), (c, d) = points[max(0, i - 1)], points[min(n, i + 1)]
        long = math.hypot(c - a, d - b) or 1
        half = wide * math.sin(math.pi * min(1, .06 + (i / n) ** .8 * .94)) ** .7
        left.append((x - (d - b) / long * half, y + (c - a) / long * half))
        right.append((x + (d - b) / long * half, y - (c - a) / long * half))
    return left + right[::-1]


def _marks(name, tones):
    """Marks of light, painted on her fur with a brush: a whirl, three flames, what is on her brow, and on her cheek."""
    k = 8
    big = Image.new("L", (SIZE * k, SIZE * k))
    draw = ImageDraw.Draw(big)

    def stroke(points, wide):
        draw.polygon([(x * k, y * k) for x, y in _brush(points, wide)], fill=255)

    # a whirl that throws flames off
    stroke([(16 + (1.5 + 10.2 * t / 40) * math.cos(.7 + t * .235), 17 + (1.5 + 10.2 * t / 40) * math.sin(.7 + t * .235)) for t in range(41)], 1.9)
    for a, r, long in ((-.4, 11.5, 6), (-1.4, 12, 7), (3.6, 11, 5)):
        x, y = 16 + r * math.cos(a), 17 + r * math.sin(a)
        stroke([(x + long * t / 10 * math.cos(a - .9 + .09 * t), y + long * t / 10 * math.sin(a - .9 + .09 * t)) for t in range(11)], 1.3)
    # three flames beside each other
    for i, (x, high) in enumerate(((39, 17), (47.5, 25), (56, 19))):
        stroke([(x + 3.2 * math.sin(t * .42 + i * .3), 29 - high * t / 12) for t in range(13)], 2.3)
    # the flame on her brow, with two drops beside it
    for s in (1, -1):
        stroke([(16 + s * (6.2 * math.sin(math.pi * t / 12) * (1 - .3 * t / 12)), 60 - 24 * t / 12) for t in range(13)], 1.5)
        stroke([(16 + s * (9 + 2.6 * math.sin(t * .3)), 55 - 12 * t / 10) for t in range(11)], 1.2)
    stroke([(16, 57 - 11 * t / 8) for t in range(9)], 2.1)
    # two strokes under each other for a cheek
    for y, long in ((41, 25), (49, 20), (56.5, 14)):
        stroke([(35 + long * t / 12, y + 2.4 * math.sin(t * .26)) for t in range(13)], 1.7)
    small, tile = big.resize((SIZE, SIZE), Image.LANCZOS), Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        for x in range(SIZE):
            a = small.getpixel((x, y))
            if a > 96:
                c = _mix(_rgb(tones[0]), _rgb(tones[1]), max(0, min(1, (a - 130) / 125)) * (.35 + .65 * ((y % 32) / 32)))
                tile.putpixel((x, y), tuple(int(v) for v in c) + (255,))
    tile.save(os.path.join(WHERE, "r_" + name + ".png"))


def _paper():
    """What is made of paper: a strip folded to a zigzag, and a charm with a spell on it in red ink."""
    k = 8
    big = Image.new("RGBA", (SIZE * k, SIZE * k))
    draw = ImageDraw.Draw(big)
    x, y, wide, high = 4, 0, 13, 15.6
    for i in range(4):
        tone = (252, 250, 244, 255) if i % 2 == 0 else (214, 212, 224, 255)
        lean = 5
        draw.polygon([(a * k, b * k) for a, b in ((x, y), (x + wide, y + 1.5), (x + wide + lean, y + high + 1.5), (x + lean, y + high))], fill=tone)
        draw.line([((x + wide) * k, (y + 1.5) * k), ((x + wide + lean) * k, (y + high + 1.5) * k)], fill=(176, 172, 192, 255), width=k)
        x, y = x + 3.4 * (1 if i % 2 == 0 else -1) + (0 if i % 2 else 1), y + high
    draw.rectangle((34 * k, 1 * k, 61 * k, 63 * k), fill=(250, 238, 196, 255))
    draw.rectangle((36 * k, 3 * k, 59 * k, 61 * k), outline=(196, 40, 30, 255), width=k)
    ink = (178, 22, 22, 255)
    for a, b, c, d in ((41, 9, 54, 9), (47.5, 6, 47.5, 24), (41, 15, 54, 15), (40, 21, 55, 21), (43, 21, 40, 29), (52, 21, 55, 29),
                       (41, 33, 54, 33), (43, 33, 43, 43), (52, 33, 52, 43), (43, 38, 52, 38), (40, 45, 55, 45)):
        draw.line((a * k, b * k, c * k, d * k), fill=ink, width=int(1.9 * k))
    draw.rectangle((42 * k, 49 * k, 53 * k, 58 * k), fill=(206, 34, 28, 255))
    draw.rectangle((44 * k, 51 * k, 51 * k, 56 * k), outline=(255, 226, 190, 255), width=int(1.2 * k))
    _cut(big).save(os.path.join(WHERE, "r_shr_paper.png"))


def _flame(name, seed, tones):
    """A flame that burns in a circle of eight pictures; tones: from its rim to its heart."""
    rng = random.Random(seed)
    slow, fast = noise(rng, SIZE, 16), noise(rng, SIZE, 8)
    tile = Image.new("RGBA", (SIZE, SIZE * FRAMES))
    for frame in range(FRAMES):
        rise = frame * SIZE / FRAMES
        for y in range(SIZE):
            v = 1 - y / (SIZE - 1)
            half = 25 * (1 - v) ** .62 * min(1, .42 + 3.2 * v)
            sway = 7 * v * v * math.sin(2 * math.pi * (v * 1.1 - frame / FRAMES))
            for x in range(SIZE):
                n = .62 * slow(x, (y + rise) % SIZE) + .38 * fast(x, (y + 2 * rise) % SIZE)
                d = abs(x - 31.5 - sway) / max(1, half)
                heat = 1 - d + (n - .5) * (.5 + 1.25 * v)
                if heat <= .06:
                    continue
                heat -= .22 * v
                tone = tones[0] if heat < .13 else tones[1] if heat < .32 else tones[2] if heat < .56 else tones[3]
                tile.putpixel((x, frame * SIZE + y), _rgb(tone) + (255,))
    _save(name, tile, FRAMES)


def _seated():
    """The shadow of a fox with nine tails who sits with the moon behind her: her feet are at the top of the picture."""
    k = 8
    big = Image.new("L", (SIZE * k, SIZE * k))
    draw = ImageDraw.Draw(big)

    def shape(points):
        draw.polygon([(x * k, y * k) for x, y in points], fill=255)

    for i in range(9):
        a = (i - 4) * .30
        points = [(32 + 6 * math.sin(a) + (3 + 33 * t / 14) * math.sin(a * (1 + .25 * t / 14)),
                   10 + (3 + 33 * t / 14) * math.cos(a * (1 + .25 * t / 14))) for t in range(15)]
        shape(_brush(points, 4.3))
    # A seam of light keeps herself apart from her tails, or nobody would see her ears.
    for wide, tone in ((2.4, 0), (0, 255)):
        draw.ellipse(((22 - wide) * k, -9 * k, (42 + wide) * k, (23 + wide) * k), fill=tone)
        draw.ellipse(((24 - wide) * k, (20 - wide) * k, (40 + wide) * k, (37 + wide) * k), fill=tone)
        for s in (1, -1):
            ear = [(32 + s * (.6 - wide * .4), 33), (32 + s * (8.4 + wide), 25), (32 + s * (8.8 + wide * .9), 48 + wide * 1.8)]
            draw.polygon([(x * k, y * k) for x, y in ear], fill=tone)
    small = big.resize((SIZE, SIZE), Image.LANCZOS)
    tile = Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        for x in range(SIZE):
            a = small.getpixel((x, y))
            if a > 40:
                tile.putpixel((x, y), (8, 10, 26, int(a * (.80 - .22 * y / SIZE))))
    tile.save(os.path.join(WHERE, "r_shr_shadow.png"))


def _white(name, paint, k=8):
    """Something white with soft edges, which gets its colour from the plugin."""
    big = Image.new("L", (SIZE * k, SIZE * k))
    paint(ImageDraw.Draw(big), k)
    small, tile = big.resize((SIZE, SIZE), Image.LANCZOS), Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        for x in range(SIZE):
            a = small.getpixel((x, y))
            if a > 20:
                tile.putpixel((x, y), (255, 255, 255, a))
    tile.save(os.path.join(WHERE, "r_" + name + ".png"))


def _track(draw, k):
    """The track of a fox."""
    def toe(x, y, wide, high, turn):
        s, c = math.sin(turn), math.cos(turn)
        draw.polygon([((x + wide * math.cos(t) * c - high * math.sin(t) * s) * k, (y + wide * math.cos(t) * s + high * math.sin(t) * c) * k)
                      for t in (i * math.pi / 16 for i in range(32))], fill=255)

    for s in (1, -1):
        toe(32 + s * 8, 16, 5.4, 9, s * .10)
        toe(32 + s * 20.5, 28, 5, 8.6, s * .42)
    draw.polygon([(x * k, y * k) for x, y in ((32, 30), (40, 38), (47, 50), (43, 57), (36, 54), (32, 53), (28, 54), (21, 57), (17, 50), (24, 38))], fill=255)


def _floor(draw, k):
    """The plate under a lantern: a flower of seven petals in two rings."""
    def ring(r, wide, tone):
        draw.ellipse(((32 - r) * k, (32 - r) * k, (32 + r) * k, (32 + r) * k), fill=tone)
        draw.ellipse(((32 - r + wide) * k, (32 - r + wide) * k, (32 + r - wide) * k, (32 + r - wide) * k), fill=70)

    ring(31, 3, 255)
    ring(25.5, 1.4, 190)
    for i in range(7):
        a = i * 2 * math.pi / 7
        for r, wide, tone in ((21, 6.4, 255), (17.5, 3.6, 110)):
            points = [(32 + (5 + (r - 5) * t / 12) * math.sin(a), 32 - (5 + (r - 5) * t / 12) * math.cos(a)) for t in range(13)]
            draw.polygon([(x * k, y * k) for x, y in _brush(points, wide)], fill=tone)
    draw.ellipse((27.5 * k, 27.5 * k, 36.5 * k, 36.5 * k), fill=255)


def _moon():
    """The full moon, white, with seas and craters; the plugin gives it its colour."""
    rng = random.Random(1660)
    cloud, fine = noise(rng, SIZE, 16), noise(rng, SIZE, 8)
    tile = Image.new("RGBA", (SIZE, SIZE))
    pits = [(a, b, 1.6 + 3.4 * t * t) for a, b, t in _spread(rng, 22)]
    for y in range(SIZE):
        for x in range(SIZE):
            d = math.hypot(x - 31.5, y - 31.5)
            if d > 31.4:
                continue
            n = .7 * cloud(x, y) + .3 * fine(x, y)
            c = _mix((255, 253, 244), (176, 184, 208), max(0, min(1, (n - .50) * 5)) * .85)
            for a, b, r in pits:
                far = math.hypot(x - a, y - b)
                if far < r:
                    c = _mix(c, (150, 158, 186), .42)
                elif far < r + 1 and y > b:
                    c = _mix(c, (255, 255, 255), .7)
            c = _mix(c, (206, 214, 236), max(0, (d - 24) / 9) * .55)
            tile.putpixel((x, y), tuple(int(v) for v in c) + (255,))
    tile.save(os.path.join(WHERE, "r_shr_moon.png"))

    rng = random.Random(1661)
    cloud, fine, tile = noise(rng, SIZE, 16), noise(rng, SIZE, 8), Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        for x in range(SIZE):
            u, v = (x - 31.5) / 31.5, (y - 33) / 20
            n = .65 * cloud(x, y) + .35 * fine(x, y)
            deep = 1 - u * u - v * v * (1.5 if v > 0 else 1) + (n - .5) * 1.5
            if deep > 0:
                c = _mix((58, 66, 104), (150, 162, 206), max(0, min(1, .5 - .6 * v + (n - .5))))
                tile.putpixel((x, y), tuple(int(t) for t in c) + (int(min(1, deep * 2.4) * 238),))
    tile.save(os.path.join(WHERE, "r_shr_cloud.png"))


def _lamp():
    """The paper of a lantern: ribs of bamboo under it, and it is brightest where the light is behind it."""
    legendy_giants.SKINS["shr_lamp"] = (None, 0, False)
    rng = random.Random(1662)
    fine, tile = noise(rng, SIZE, 8), Image.new("RGB", (SIZE, SIZE))
    for y in range(SIZE):
        for x in range(SIZE):
            v = abs(y - 31.5) / 31.5
            c = _mix((255, 255, 255), (176, 168, 170), .75 * v * v + .16 * fine(x, y))
            if y % 8 == 7:
                c = _mix(c, (92, 80, 84), .55)
            elif y % 8 == 0:
                c = _mix(c, (255, 255, 255), .5)
            tile.putpixel((x, y), tuple(int(t) for t in c))
    tile.save(os.path.join(WHERE, "r_shr_lamp.png"))


def _film():
    """The skin of light in a gate through which she comes: threads that sway, white, eight pictures."""
    rng = random.Random(1663)
    cloud, tile = noise(rng, SIZE, 16), Image.new("RGBA", (SIZE, SIZE * FRAMES))
    strands = [(rng.uniform(0, SIZE), rng.uniform(.5, 1), rng.choice((1, 2)), rng.uniform(0, 6)) for _ in range(15)]
    for frame in range(FRAMES):
        go = frame * 2 * math.pi / FRAMES
        for y in range(SIZE):
            lines = [((x + 2.6 * math.sin(y * 2 * math.pi / SIZE * n + p + go)) % SIZE, k) for x, k, n, p in strands]
            for x in range(SIZE):
                light = max(k * max(0, 1 - min(abs(x - a), SIZE - abs(x - a)) / 2.1) for a, k in lines)
                a = 58 + 60 * cloud(x, int(y + frame * SIZE / FRAMES) % SIZE) + 150 * light
                tile.putpixel((x, frame * SIZE + y), (255, 255, 255, int(min(255, a))))
    _save("shr_film", tile, FRAMES)


def pictures():
    """All that is not simply a skin."""
    white = ((0, "f6f2f0"), (.30, "f4f0ee"), (.42, "dcf6e6"), (.54, "8fe9be"), (.70, "34c795"), (.86, "12a07f"), (.94, "6ff0c0"), (1, "c4ffe4"))
    _strip("shr_tail", 1610, white, "6f9a94", 1.0, FRAMES)
    _strip("shr_dark", 1610, white[:3] + ((.50, "b9c6c0"), (.62, "7c8789"), (.82, "4b5359"), (1, "2f353c")), "3a4046", 1.0)
    _strip("shr_ftail", 1611, ((0, "c93414"), (.25, "ee5f1c"), (.45, "ff9226"), (.66, "ffc53c"), (.84, "ffd95e"), (1, "fff0a4")), "8e1a0c", 1.5, FRAMES, True)
    _strip("shr_leg", 1612, ((0, "f3eeec"), (.40, "f0ebea"), (.47, "8fb7b4"), (.52, "2b6a6b"), (.74, "174349"), (1, "0e2a33")), "0b2028", 1.1)
    _strip("shr_fleg", 1613, ((0, "ea5a1e"), (.38, "dd4d18"), (.46, "8e2413"), (.54, "35161a"), (.80, "1e1218"), (1, "150d13")), "0d080c", 1.1)
    _fringe("shr_fringe", 1614, (("f3eeec", "b5aec6", "ffffff", 11, 3.4), ("cdc5cf", "8d85a1", "e8e2e9", 10, 3.2),
                                 ("f3eeec", "a9d8c6", "ffffff", 15.6, 4.2), ("e9b442", "8f5f12", "ffe9a0", 12, 1.7)))
    _fringe("shr_ffringe", 1614, (("ea5a1e", "8a1710", "ffb347", 11, 3.4), ("a62a14", "4c0b0e", "e2611f", 10, 3.2),
                                  ("f0701e", "a01c10", "ffd45e", 15.6, 4.2), ("e9b442", "8f5f12", "ffe9a0", 12, 1.7)))
    _marks("shr_mark", ("0fa77c", "8dffd2"))
    _marks("shr_fmark", ("ffb32c", "fff6bd"))
    _paper()
    _flame("shr_flame", 1620, ("17cc90", "3df2ac", "7dffcd", "beffe4"))
    _flame("shr_fflame", 1621, ("f0480f", "ff8a20", "ffca44", "fff29a"))
    _seated()
    _white("shr_paw", _track)
    _white("shr_plate", _floor)
    _moon()
    _lamp()
    _film()


# ---------------------------------------------------------------- the fox


# How long the picture of a tail and that of a leg are, in units.
TAIL, LEG = 29.5, 22.5
TAILS = 9
# How much larger her head is than the rest of a fox like her.
HEAD = 1.4


class Fox(Fungus):
    """A giant with parts that are there more than once, and with pictures that run along a limb."""

    def __init__(self, scale):
        super().__init__(scale)
        # Everything is drawn so many times larger than it is said to be, and put so far from its place.
        self.zoom, self.off = 1, (0, 0, 0)

    def _at(self, point):
        return tuple(v * self.zoom + o for v, o in zip(point, self.off))

    def b(self, bone, mat, x, y, z, w, h, d, r=None):
        if r and len(r) > 2:
            r = (r[0], r[1], self._at(r[2]))
        super().b(bone, mat, *self._at((x, y, z)), *(v * self.zoom for v in (w, h, d)), r)

    def sheet(self, bone, texture, lo, hi, faces, turn=None):
        super().sheet(bone, texture, self._at(lo), self._at(hi), faces, turn and (turn[0], turn[1], self._at(turn[2])))

    def limb(self, bone, mat, x, top, z, w, h, d, at, long, turn=None, glows=False):
        """A box that hangs down from top. It shows the part of a picture that begins at units under the upper end of
        a limb which is so long; see _strip."""
        self.b(bone, mat, x, top - h, z, w, h, d, turn)
        e, u = self.boxes[bone][-1], self.count * 3 % 9
        v0, v1 = (max(0, min(16, 16 * v / long)) for v in (at, at + h))
        for side, face in e["faces"].items():
            wide = min(16, .5 * (d if side in ("east", "west") else w))
            a = round(min(u, 16 - wide), 2)
            low, high = (v0, min(16, v0 + .5 * d)) if side == "up" else (max(0, v1 - .5 * d), v1) if side == "down" else (v0, v1)
            face["uv"] = [a, round(low, 2), round(a + wide, 2), round(high, 2)]
        if glows:
            e["light_emission"] = 15

    def fringe(self, bone, row, x, y, z, w, h, axis="z", turn=None):
        """A hem of fur that hangs down from y: across the body, or along it (axis x: the side it looks to)."""
        u = self.count * 5 % 8
        self.count += 1
        uv, back = [u, 4 * row, u + min(8, w * .5), 4 * row + 3.95], [u + min(8, w * .5), 4 * row, u, 4 * row + 3.95]
        at = turn + ((x + (w / 2 if axis == "z" else 0), y, z + (0 if axis == "z" else w / 2)),) if turn else None
        if axis == "z":
            self.sheet(bone, "shr_fringe", (x, y - h, z), (x + w, y, z), {"north": back, "south": uv}, at)
        else:
            self.sheet(bone, "shr_fringe", (x, y - h, z), (x, y, z + w), {"east": back, "west": uv}, at)

    def mark(self, bone, uv, lo, hi, side, turn=None):
        """A mark of light on her fur; it shines whatever light she stands in."""
        self.sheet(bone, "shr_mark", lo, hi, {side: uv}, turn)
        self.painted[-1][1].update(shade=False, light_emission=15)

    def blaze(self, bone, x, y, z, wide, high, down=False):
        """A flame of two sheets that stand crosswise, with its foot at the point."""
        uv = {s: ((0, 16, 16, 0) if down else (0, 0, 16, 16)) for s in ("north", "south", "east", "west")}
        lo, hi = (y - high, y) if down else (y, y + high)
        for turn in (("y", 45, (x, y, z)), ("y", -45, (x, y, z))):
            self.sheet(bone, "shr_flame", (x - wide / 2, lo, z), (x + wide / 2, hi, z), {s: uv[s] for s in ("north", "south")}, turn)
            self.painted[-1][1].update(shade=False, light_emission=15)


def side(k, bone, s):
    """Draws on one side of her: x is counted from her middle outwards."""
    def put(mat, x, y, z, w, h, d, r=None):
        k.b(bone, mat, x if s > 0 else -x - w, y, z, w, h, d, r if s > 0 else k._mirror(r))
    return put


# From the root of a tail to its tip: (where a piece begins, where it ends, how wide it is).
BRUSH = ((-.8, 3.6, 2.0), (3.0, 6.8, 2.8), (6.2, 10.0, 3.7), (9.0, 13.2, 4.6), (12.6, 19.9, 5.5), (18.4, 22.6, 5.3),
         (22.0, 25.2, 4.2), (24.6, 27.4, 2.9), (27.0, 29.5, 1.5))
LINK = 9.5


def tail(k, bone, link, mat, x=0.0, y=0.0, z=0.0, plain=False, fire=True):
    """One of the three links of a tail, hanging down from the point; plain: with fewer boxes."""
    for n in range(3 * link, 3 * link + 3):
        a, b, w = BRUSH[n]
        top, glows = y - (a - LINK * link), link == 2
        k.limb(bone, mat, x - w / 2, top, z - w / 2, w, b - a, w, max(0, a), TAIL, glows=glows)
        if n and not plain:
            v = w * .92
            k.limb(bone, mat, x - v / 2, top, z - v / 2, v, b - a - .1, v, max(0, a), TAIL, ("y", 45, (x, top, z)), glows)
    if link == 2 and fire:
        k.blaze(bone, x, y - 8.6, z, 5.2, 7.4, down=True)


def ear(k, bone, s):
    """A tall ear, broad at its root; what it hears with is warm and pink, its tip is dark."""
    put = side(k, bone, s)
    for y, high, inner, outer in ((-1, 2.6, -2.3, 2.3), (1.4, 2.2, -2, 1.9), (3.4, 2, -1.6, 1.5), (5.2, 1.9, -1.15, 1.1), (6.9, 1.6, -.7, .7)):
        put("shr_leg" if y > 5 else "shr_w", inner, y, -.9, outer - inner, high, 1.7 - .1 * y)
        if y > 5:
            k.boxes[bone][-1]["faces"] = {f: {**v, "uv": [2, 11, 4, 13]} for f, v in k.boxes[bone][-1]["faces"].items()}
    for y, high, inner, outer in ((-.6, 2.2, -1.5, 1.5), (1.4, 2, -1.2, 1.1), (3.2, 1.8, -.8, .7)):
        put("coral", inner, y, .4 - .1 * y, outer - inner, high, .75)
    k.fringe(bone, 0, -1.9, 1.4, 1.25, 3.8, 2.8, turn=("x", -22.5))


def head(k, bone):
    """Her head without the mask, from its joint on: a broad brow, cheeks that end in tufts, and a small pointed muzzle."""
    b, m = k.b, k.m
    b(bone, "shr_w", -4, -.6, -3.4, 8, 6, 6)
    b(bone, "shr_w", -3.2, 5.2, -2.9, 6.4, 1, 4.8)
    b(bone, "shr_w", -3.1, 3.4, 1.4, 6.2, 2, 2.6, ("x", 22.5))
    b(bone, "shr_fw", -3.4, -.8, 2.4, 6.8, 3, 1)
    # her muzzle, which grows narrower twice
    b(bone, "shr_w", -2, -.9, 2.8, 4, 2.9, 2.9)
    b(bone, "shr_w", -1.45, -.8, 5.4, 2.9, 2.3, 2.7)
    m(bone, "shr_fw", .2, -1, 5.3, 1.35, 1.5, 2.6)
    b(bone, "shr_w", -1.1, 1, 2.6, 2.2, 1.5, 5.2, ("x", 22.5, (0, 2, 3)))
    b(bone, "black", -.8, .5, 7.6, 1.6, 1.2, .9)
    b(bone, "black", -.2, -.7, 7.85, .4, 1.3, .35)
    m(bone, "black", .15, -.75, 7.8, .9, .3, .35)
    # fangs
    m(bone, "bone", .8, -1.9, 6.6, .55, 1.2, .6)
    # cheeks: they stand off to both sides and end in tufts
    m(bone, "shr_fw", 3.4, -1.2, -1.6, 1.8, 3.8, 3.2)
    m(bone, "shr_fw", 4.4, -1.6, -1.9, 1.7, 3, 2.6, ("z", 22.5))
    for s in (1, -1):
        for x, y, z, w, h, turn in ((3.4, 2.2, 1.7, 4.4, 5, 45), (3, .4, 2.1, 4, 4, 22.5), (3.8, 3.4, .4, 4.6, 6, 45), (3.4, 1.4, -1.4, 4.4, 6.4, 22.5)):
            k.fringe(bone, 0, s * x - w / 2, y, z, w, h, turn=("z", s * turn))
    # eyes: slanted, rimmed with black, and they shine
    m(bone, "black", 1, 1.7, 2.9, 3.1, 1.9, .9, ("z", 22.5))
    m(bone, "foxfire", 1.45, 2, 3.25, 2.3, 1.2, .8, ("z", 22.5))
    m(bone, "black", 2.35, 1.9, 3.5, .6, 1.4, .7, ("z", 22.5))
    m(bone, "bone", 1.95, 2.85, 3.6, .4, .4, .65)
    # strokes under her eyes
    for s in (1, -1):
        uv = (8.5, 9.6, 14.6, 14.8)
        k.mark(bone, uv if s > 0 else (uv[2], uv[1], uv[0], uv[3]), (s * 5.3, -1.4, -1.6), (s * 5.3, 1.8, 1.6), "east" if s > 0 else "west")


def jaw(k, bone):
    k.b(bone, "shr_fw", -1.5, -1, -.6, 3, 1.1, 4.6)
    k.b(bone, "mouth", -1.1, 0, 0, 2.2, .3, 3.6)
    k.b(bone, "coral", -.7, .2, .4, 1.4, .35, 3.1)
    k.m(bone, "bone", .75, 0, 3.2, .45, .85, .5)
    k.fringe(bone, 1, -1.6, -.8, .6, 3.2, 3.2, turn=("x", 22.5))


def mask(k, bone, s):
    """One half of her mask, from the bridge of her nose outwards: a brow, a beak and the rim of a cheek."""
    put, j = side(k, bone, s), "shr_j"
    put(j, 0, 2.6, -.4, 2.6, 2, 1.1)
    put(j, 2, 3, -.7, 2.4, 1.9, 1.2, ("z", 22.5))
    put("sol_g", 0, 4.3, -.5, 2.6, .55, 1.4)
    put("sol_g", 2, 4.7, -.8, 2.6, .55, 1.4, ("z", 22.5))
    put("sol_g", 0, 2.3, -.3, 1.5, .45, 1.15)
    # between her eyes and down her nose
    put(j, 0, .4, -.1, .95, 2.4, .9)
    put(j, 0, .3, .2, .85, .9, 3.8, ("x", 22.5, (0, .9, .3)))
    put("sol_g", .8, .2, .2, .35, .6, 3.6, ("x", 22.5, (0, .9, .3)))
    # under her eye
    put(j, 1.3, -1.7, -.3, 2.5, 1, .9, ("z", 22.5))
    put(j, 3.4, -.8, -1, .9, 2.4, 1.2, ("z", -22.5))
    put("sol_g", 1.3, -2.1, -.2, 2.7, .4, .9, ("z", 22.5))
    # a crescent of gold over her brow
    put("sol_g", 0, 4.7, .2, .9, 1, .6)
    put("sol_g", .7, 5.1, .2, 1.4, .65, .6, ("z", 22.5))
    put("sol_g", 1.7, 5.8, .2, 1.4, .55, .6, ("z", 45))
    put("sol_g", 2.55, 6.5, .25, .45, 1.4, .5, ("z", -22.5))
    # a cord with a tassel
    put("war_c", 4.3, 2.6, -2.6, .7, .8, 1.4)
    put("war_c", 5.4, -3.2, -2.4, .5, 6, .5)
    put("war_c", 4.6, 2.5, -2.4, 1.2, .5, .5)
    put("gold", 5.2, -4, -2.6, .9, .9, .9)
    put("war_c", 5.25, -6.4, -2.55, .8, 2.5, .8)


def ring(k, bone, mat, r, y, z, wide, high, x=0.0):
    """A hoop of eight pieces that lies flat."""
    s = r * .4142 + wide * .25
    for turn in (None, ("y", 45, (x, y, z))):
        for t in (1, -1):
            k.b(bone, mat, x - s, y, z + t * r - wide / 2, 2 * s, high, wide, turn)
            k.b(bone, mat, x + t * r - wide / 2, y, z - s, wide, high, 2 * s, turn)


def rope(k, bone, y, z, fury):
    """A rope of straw round her neck, thick like her leg, with folded paper on it."""
    ring(k, bone, "shr_rope", 5.6, y, z, 2.5, 2.4)
    ring(k, bone, "shr_rope", 5.7, y + .5, z, 3, 1.3)
    if fury:
        return
    uv = (.4, 0, 5.6, 16)
    for x, ahead, turn in ((-3.7, 6.2, 0), (3.7, 6.2, 0)):
        k.sheet(bone, "shr_paper", (x - 1.4, y - 6.4, z + ahead), (x + 1.4, y + .3, z + ahead), {"south": uv, "north": (uv[2], 0, uv[0], 16)},
                ("x", -22.5, (x, y, z + ahead)))
    for s in (1, -1):
        for at in (1.8, -3):
            k.sheet(bone, "shr_paper", (s * 7, y - 6.4, z + at - 1.4), (s * 7, y + .3, z + at + 1.4), {"east": uv, "west": (uv[2], 0, uv[0], 16)},
                    ("z", s * 22.5, (s * 7, y, z + at)))


def bell(k, bone):
    """The bell of a shrine, on a red cord."""
    k.b(bone, "war_c", -.5, -1.8, -.5, 1, 2.6, 1)
    k.m(bone, "war_c", .3, -1.4, -.4, 2, 1, .9, ("z", 22.5))
    k.octa(bone, "gold", 1.2, -2.2, .8)
    k.octa(bone, "gold", 2.1, -5, 2.9)
    k.octa(bone, "gold", 1.4, -5.6, .8)
    k.octa(bone, "sol_gd", 2.35, -3.9, .7)
    k.b(bone, "black", -1.4, -5.1, -2.25, 2.8, .5, 4.5)


def draw(fury):
    k = Fox(SCALE)
    b, m, p = k.b, k.m, k.p
    k.swap = FURY if fury else {"shr_fw": "shr_w"}
    k.bone("hips", None, 0, 17.6, -8)
    k.bone("chest", "hips", 0, 1, 13)
    k.bone("neck", "chest", 0, 2.4, 4.8)
    k.bone("head", "neck", 0, 5, 4.4)
    k.bone("jaw", "head", 0, -.9 * HEAD, 3.2 * HEAD)
    k.bone("mask", "head", 0, 1.2 * HEAD, 3.6 * HEAD)
    k.pair("ear", "head", 2.5 * HEAD, 5.8 * HEAD, -.8 * HEAD)
    k.bone("bell", "chest", 0, .2, 10.8)
    for i in range(TAILS):
        a = (i - (TAILS - 1) / 2) * .36
        n = str(i + 1)
        k.bone("tail" + n, "hips", 2.7 * math.sin(a), 1.6 + 1.9 * math.cos(a), -5.2)
        k.bone("mid" + n, "tail" + n, 0, -LINK, 0)
        k.bone("tip" + n, "mid" + n, 0, -LINK, 0)
    k.pair("thigh", "hips", 3.3, -1.2, -1.4)
    k.pair("shin", "thigh", .3, -7.8, 0)
    k.pair("foot", "shin", 0, -7.8, 0)
    k.pair("upper", "chest", 3.7, -3.6, 1.2)
    k.pair("lower", "upper", .2, -6.8, 0)
    k.pair("paw", "lower", 0, -7, 0)

    # her trunk: deep at the chest and thin at the waist
    b("hips", "shr_w", -4, -4.2, -5, 8, 8, 8)
    b("hips", "shr_w", -3.1, 3.4, -4.6, 6.2, 1.2, 8.6)
    b("hips", "shr_w", -3, -3, -6.2, 6, 6, 2)
    b("hips", "shr_w", -3.3, -3, 2.6, 6.6, 6.4, 8)
    b("hips", "shr_wd", -2.7, -4.6, -3, 5.4, 1.3, 13)
    b("chest", "shr_w", -4.5, -5.4, -4.8, 9, 9.6, 9.6)
    b("chest", "shr_w", -3.5, 3.8, -4.6, 7, 1.2, 8.8)
    b("chest", "shr_fw", -3.7, -4.2, 4.2, 7.4, 7.6, 1.8)
    b("chest", "shr_wd", -3, -6.6, -3.8, 6, 1.6, 8)
    for z, w in ((-3.4, 4.6), (1.6, 5), (6, 4.4)):
        k.fringe("hips", 1, -w / 2, -4.6, z, w, 4)
    for s in (1, -1):
        k.fringe("hips", 1, s * 2.6, -4.2, -3, 11, 4, "x")
        k.fringe("chest", 0, s * 3.6, -5, -4.4, 9.4, 4.6, "x", ("z", s * 22.5))
        # behind her thighs
        k.fringe("hips", 2, s * 3.4, 2, -8.2, 5, 8, "x", ("x", 22.5))
    # a saddle cloth of red silk with a hem of gold, and jade along her back
    b("hips", "war_c", -4.35, -.6, -1.4, 8.7, 4.7, 6.2)
    b("hips", "sol_g", -4.5, -1.2, -1.6, 9, .8, 6.6)
    b("hips", "sol_g", -4.45, -1.2, -1.7, 8.9, 5.6, .7)
    b("hips", "sol_g", -4.45, -1.2, 4.4, 8.9, 5.6, .7)
    b("hips", "war_c", -3.4, 4, -1.3, 6.8, .9, 6)
    for s in (1, -1):
        k.fringe("hips", 3, s * 4.55, -1, -1.4, 6.2, 2.6, "x")
    for bone, places in (("hips", (-3.6, .2, 4)), ("chest", (-4.6, -.8))):
        for i, z in enumerate(places):
            y = 4.4 if bone == "hips" else 4.6
            b(bone, "sol_g", -2.3, y, z - .3, 4.6, .8, 3.4)
            b(bone, "shr_j", -1.9, y + .5, z, 3.8, 1, 2.8)
            b(bone, "shr_j", -.6, y + 1, z + .3, 1.2, 2.2, 2, ("x", -22.5))
    # guards of jade on her shoulders
    m("chest", "sol_g", 4.1, .6, -2, 1, 3.9, 5.6, ("z", -22.5))
    m("chest", "shr_j", 4.6, 1, -1.6, 1, 3.1, 4.8, ("z", -22.5))

    # her collar: fur over fur, and the rope of the shrine on it
    for z, y, w, h in ((6.1, 3.4, 9, 8.6), (6.7, 1.4, 8, 8), (6.4, -1.4, 6.4, 7)):
        k.fringe("chest", 2, -w / 2, y, z, w, h, turn=("x", -22.5))
    for s in (1, -1):
        for z, y, h in ((-1.4, 4.4, 8), (1, 2.6, 8)):
            k.fringe("chest", 2, s * 4.4, y, z, 7, h, "x", ("z", s * 22.5))
    rope(k, "chest", 1.6, 4.4, fury)
    if fury:
        # Of the rope only embers are left.
        k.boxes["bell"] = []
        k.swap = {}
        b("bell", "krag_d", -.5, -1.8, -.5, 1, 2.6, 1)
        k.swap = FURY
    else:
        bell(k, "bell")

    b("neck", "shr_w", -3.4, -3, -3, 6.8, 5.6, 7.6)
    b("neck", "shr_w", -3, .6, -.8, 6, 5.6, 7)
    for i, (y, z) in enumerate(((6.2, -.4), (4.2, -1.8), (2, -3))):
        k.fringe("neck", 2, -3 - .4 * i, y, z, 6 + .8 * i, 6.6, turn=("x", 22.5))
        for s in (1, -1):
            k.fringe("neck", 0, s * (2.9 + .3 * i), y, -3.4, 6.4, 5.6, "x", ("z", s * 22.5))
    for y in (6.4, 3.6):
        k.fringe("neck", 0, -2.8, y, 3.2, 5.6, 5.4, turn=("x", -22.5))

    k.zoom = HEAD
    head(k, "head")
    jaw(k, "jaw")
    for s in (1, -1):
        ear(k, "ear" + ("_r" if s > 0 else "_l"), s)
    # The Nine Flames has lost one half of it.
    for s in (1,) if fury else (1, -1):
        mask(k, "mask", s)
    k.mark("mask", (1, 8.6, 7, 15.2), (-1.7, 1.9, .95), (1.7, 5, .95), "south")
    k.painted[-1][1]["faces"]["south"]["texture"] = "#shr_fmark"
    k.zoom = 1

    # legs: white above, as dark as ink below, with rings of gold
    p("thigh", "shr_w", -2.1, -6.2, -3.2, 4.4, 8.6, 6.8)
    p("thigh", "shr_w", -1.7, -9, -2.2, 3.6, 3.6, 4.8)
    p("upper", "shr_w", -1.9, -7.4, -2.5, 3.8, 9.6, 5.2)
    for tag, s in (("_r", 1), ("_l", -1)):
        whirl, flames = (.4, .6, 7.8, 7.8), (8.2, .6, 15.6, 7.8)
        flip = lambda uv: uv if s > 0 else (uv[2], uv[1], uv[0], uv[3])
        k.mark("thigh" + tag, flip(whirl), (s * 2.36, -4.8, -3), (s * 2.36, 1.8, 3.4), "east" if s > 0 else "west")
        k.mark("upper" + tag, flip(flames), (s * 1.96, -5.4, -2.6), (s * 1.96, .6, 2.6), "east" if s > 0 else "west")
        for bone, x, top, z, w, h, d, at in (("shin", 0, 1.2, .1, 3, 6.4, 4, 6.4), ("shin", 0, -4.4, 0, 2.3, 4.6, 2.9, 12),
                                             ("foot", 0, .9, 0, 2.2, 6, 2.6, 15.6), ("lower", 0, .8, 0, 2.8, 5.4, 3.2, 7.6),
                                             ("lower", 0, -4.2, 0, 2.3, 4.4, 2.6, 12.6)):
            k.limb(bone + tag, "shr_leg", x - w / 2, top, z - d / 2, w, h, d, at, LEG)
        k.fringe("shin" + tag, 2, -1.2, .6, -2, 2.4, 5, turn=("x", 22.5))
        k.fringe("lower" + tag, 2, -1.2, .4, -1.6, 2.4, 5.4, turn=("x", 22.5))
        for bone, floor in (("foot", -6.2), ("paw", -2.6)):
            k.limb(bone + tag, "shr_leg", -1.8, floor + 2.4, -1.7, 3.6, 2.4, 5, 20, LEG)
            for i in range(3):
                k.limb(bone + tag, "shr_leg", -1.75 + 1.2 * i, floor + 1.7, 3.1, 1.1, 1.7, 1.3 + .4 * (i == 1), 20.6, LEG)
                b(bone + tag, "sol_g", -1.4 + 1.2 * i, floor, 4.3 + .4 * (i == 1), .45, .6, .8)
    p("foot", "sol_g", -1.5, -2.2, -1.7, 3, .9, 3.4)
    p("foot", "shr_j", -1.35, -3.1, -1.55, 2.7, .9, 3.1)
    p("lower", "sol_g", -1.5, -6.6, -1.7, 3, .9, 3.4)
    p("lower", "shr_j", -1.35, -7.5, -1.55, 2.7, .9, 3.1)
    p("paw", "shr_leg", -1.3, -1, -1.5, 2.6, 1.8, 3)

    for i in range(TAILS):
        n = str(i + 1)
        for link, bone in enumerate(("tail", "mid", "tip")):
            tail(k, bone + n, link, "shr_tail")
    return k


def ashes():
    """The tips of her tails when their flames are out."""
    k = Fox(SCALE)
    for i in range(TAILS):
        k.bone("tip%d" % (i + 1), None, 0, 0, 0)
        tail(k, "tip%d" % (i + 1), 2, "shr_dark", fire=False)
        for e in k.boxes["tip%d" % (i + 1)]:
            e.pop("light_emission", None)
    k.write(KEY + "_dark", table=False)


def spread(k, bone, angle, x, y, z, mat="shr_tail"):
    """A tail that stands still at so many degrees from upright, a multiple of 22.5, positive to her right (+x)."""
    s, lies = (1 if angle > 0 else -1), abs(angle) > 45
    turn = 90 * s - angle if lies else -angle
    at = ("z", turn, (x, y, z)) if turn else None
    for a, b, w in BRUSH:
        a = max(0, a)
        if lies:
            k.b(bone, mat, x + (a if s > 0 else -b), y - w / 2, z - w / 2, b - a, w, w, at)
        else:
            k.b(bone, mat, x - w / 2, y + a, z - w / 2, w, b - a, w, at)
        e, v0, v1 = k.boxes[bone][-1], 16 * a / TAIL, 16 * b / TAIL
        if b > 2 * LINK:
            e["light_emission"] = 15
        u = min(k.count * 3 % 9, 16 - w * .5)
        ends = ("east", "west") if lies else ("up", "down")
        for side_, face in e["faces"].items():
            if side_ in ends:
                far = side_ == ("up" if not lies else "east" if s > 0 else "west")
                v = max(0, v1 - .5 * w) if far else v0
                face["uv"] = [round(t, 2) for t in (u, v, u + w * .5, min(16, v + .5 * w))]
                continue
            face["uv"] = [round(t, 2) for t in ((u, v0, u + w * .5, v1) if lies else (u, v1, u + w * .5, v0))]
            if lies:
                face["rotation"] = 90 if (side_ == "north") == (s > 0) else 270
    if mat == "shr_tail":
        far = math.radians(angle)
        k.blaze(bone, x + 28.6 * math.sin(far), y + 28.6 * math.cos(far), z, 5.2, 7)


def sitting(fury):
    """She sits: one of the nine foxes of whom only one is she. The tails are in three pieces, so that they can sway."""
    k = Fox(SCALE)
    b, m = k.b, k.m
    k.swap = FURY if fury else {"shr_fw": "shr_w"}
    k.bone("body", None, 0, 12, 0)
    k.bone("head", "body", 0, 10.6, 5.2)
    k.bone("fan_m", "body", 0, 6.5, -7.6)
    k.bone("fan_r", "body", 12, .5, -7.8)
    k.bone("fan_l", "body", -12, .5, -7.8)
    k.off = (0, -12, 0)
    c = "body"
    b(c, "shr_w", -4.4, 1, -8.6, 8.8, 8.4, 8.8)
    b(c, "shr_w", -4, 5, -5.6, 8, 13.4, 8, ("x", 22.5))
    b(c, "shr_w", -4.4, 9.4, -2, 8.8, 8.4, 7.4)
    b(c, "shr_fw", -3.4, 7.6, 4, 6.8, 9.6, 1.8)
    b(c, "shr_w", -3.2, 16, -.6, 6.4, 7, 7, ("x", 22.5))
    m(c, "shr_w", 3, .8, -7, 3, 8.4, 8.4)
    m(c, "shr_w", 3.3, 6.6, -5.4, 2.4, 3.4, 5.6)
    for s in (1, -1):
        flip = lambda uv: uv if s > 0 else (uv[2], uv[1], uv[0], uv[3])
        out = "east" if s > 0 else "west"
        k.mark(c, flip((.4, .6, 7.8, 7.8)), (s * 6.06, 1.4, -6.6), (s * 6.06, 8, 0), out)
        k.mark(c, flip((8.2, .6, 15.6, 7.8)), (s * 4.46, 10.4, -1.6), (s * 4.46, 16.4, 3.8), out)
        # her hind feet lie before her, her fore feet stand between them
        for x, top, z, w, h, d, at in ((3.2, 2.4, -.4, 3.4, 2.4, 6.6, 20), (1.4, 11.4, 3.2, 2.9, 5.6, 3.2, 5.6), (1.5, 6.4, 3.4, 2.6, 6.2, 2.8, 11),
                                       (1.2, 2, 3, 3.2, 2, 5, 20.5)):
            k.limb(c, "shr_leg", x if s > 0 else -x - w, top, z, w, h, d, at, LEG)
        b(c, "sol_g", 1.35 if s > 0 else -4.25, 3, 3.2, 2.9, .9, 3.2)
        k.fringe(c, 0, s * 4.5, 12, -3.4, 7.4, 5, "x", ("z", s * 22.5))
        k.fringe(c, 2, s * 4, 19, -2.6, 7, 8, "x", ("z", s * 22.5))
        for i in range(3):
            b(c, "sol_g", s * (2 + .95 * i) - .2, 0, 7.6, .4, .6, .7)
    for z, y, w, h in ((5.9, 18.4, 9, 8), (6.2, 15.6, 7.6, 7.4)):
        k.fringe(c, 2, -w / 2, y, z, w, h, turn=("x", -22.5))
    rope(k, c, 16.6, 2.4, fury)
    if not fury:
        k.off = (0, 3.4, 9)
        bell(k, c)
    k.off = (0, 0, 0)

    k.zoom = HEAD
    head(k, "head")
    k.off = (0, -.9 * HEAD, 3.2 * HEAD)
    jaw(k, "head")
    for s in (1, -1):
        k.off = (s * 2.5 * HEAD, 5.8 * HEAD, -.8 * HEAD)
        ear(k, "head", s)
    k.off = (0, 1.2 * HEAD, 3.6 * HEAD)
    for s in (1,) if fury else (1, -1):
        mask(k, "head", s)
    k.zoom, k.off = 1, (0, 0, 0)
    for bone, angles, x, y in (("fan_m", (-22.5, 0, 22.5), 0, -14.5), ("fan_r", (45, 67.5, 90), -12, -8.5), ("fan_l", (-45, -67.5, -90), 12, -8.5)):
        for i, angle in enumerate(angles):
            spread(k, bone, angle, x + 1.6 * math.sin(math.radians(angle)), y, .9 * (i % 2))
    return k


def leaping(fury):
    """She leaps: stretched, with all her tails behind her."""
    k = Fox(SCALE)
    b, m = k.b, k.m
    k.swap = FURY if fury else {"shr_fw": "shr_w"}
    k.bone("body", None, 0, 0, 0)
    k.bone("tails", "body", 0, 1.4, -25.4)
    c = "body"
    b(c, "shr_w", -4, -4, -12, 8, 8, 9)
    b(c, "shr_w", -3.3, -3, -3.4, 6.6, 6.4, 6)
    b(c, "shr_w", -4.4, -5, 1.4, 8.8, 9.4, 8.4)
    b(c, "shr_fw", -3, -6, 1.6, 6, 1.4, 8)
    b(c, "war_c", -4.3, -.4, -8.6, 8.6, 4.7, 6)
    b(c, "sol_g", -4.5, -1, -8.8, 9, .8, 6.4)
    for i, z in enumerate((-10.6, -6.6, -2.6, 1.4, 5.4)):
        b(c, "sol_g", -2.3, 4.2, z - .3, 4.6, .8, 3.4)
        b(c, "shr_j", -1.9, 4.7, z, 3.8, 1, 2.8)
        b(c, "shr_j", -.6, 5.2, z + .3, 1.2, 2.2, 2, ("x", -22.5))
    b(c, "shr_w", -3.2, -1.6, 7.4, 6.4, 6.4, 6)
    for s in (1, -1):
        # the legs of both ends, stretched away from each other
        for x, y, z, w, h, d, angle, mat, at in ((2, -10.4, -12.4, 4, 9.4, 5.4, 45, "shr_w", 0), (2.4, -17, -12, 2.5, 8, 2.9, 45, "shr_leg", 13),
                                                 (1.9, -10.6, 5, 3.4, 8.6, 4.6, -45, "shr_w", 0), (2.1, -17.6, 5.4, 2.4, 8.4, 2.7, -45, "shr_leg", 13)):
            x0, pivot = x if s > 0 else -x - w, (0, -3, -9 if angle > 0 else 6)
            if mat == "shr_w":
                k.b(c, mat, x0, y, z, w, h, d, ("x", angle, pivot))
            else:
                k.limb(c, mat, x0, y + h, z, w, h, d, at, LEG, ("x", angle, pivot))
        k.fringe(c, 0, s * 3.8, -3.6, -3, 11, 4.6, "x", ("z", s * 22.5))
        k.fringe(c, 2, s * 3.6, 3.4, 5, 8, 8, "x", ("z", s * 22.5))
    rope(k, c, .6, 9.4, fury)
    k.zoom = HEAD
    for draws, x, y, z in ((head, 0, 2, 11), (jaw, 0, .8, 15.4)):
        k.off = (x, y, z)
        draws(k, c)
    for s in (1, -1):
        k.off = (s * 3.5, 2 + 7.2, 9.4)
        ear(k, c, s)
    k.off = (0, 3.7, 16)
    for s in (1,) if fury else (1, -1):
        mask(k, c, s)
    k.zoom, k.off = 1, (0, 0, 0)
    for axis, angle, x, y in (("y", -22.5, 1, 1.2), ("y", 0, 0, 2), ("y", 22.5, -1, 1.2), ("y", -22.5, 1.4, -1.6), ("y", 0, 0, -1.8), ("y", 22.5, -1.4, -1.6),
                              ("x", 22.5, -2.6, 1.8), ("x", 22.5, 0, 2.2), ("x", 22.5, 2.6, 1.8)):
        trails(k, "tails", axis, angle, x, y, 12.6)
    return k


def trails(k, bone, axis, angle, x, y, z):
    """A tail that streams behind her, towards -z."""
    at = (axis, angle, (x, y, z)) if angle else None
    for a, b, w in BRUSH:
        a = max(0, a)
        k.b(bone, "shr_tail", x - w / 2, y - w / 2, z - b, w, w, b - a, at)
        e, v0, v1 = k.boxes[bone][-1], 16 * a / TAIL, 16 * b / TAIL
        if b > 2 * LINK:
            e["light_emission"] = 15
        u = min(k.count * 3 % 9, 16 - w * .5)
        for side_, face in e["faces"].items():
            if side_ in ("north", "south"):
                v = v0 if side_ == "south" else max(0, v1 - .5 * w)
                face["uv"] = [round(t, 2) for t in (u, v, u + w * .5, min(16, v + .5 * w))]
            elif side_ == "up":
                face["uv"] = [round(t, 2) for t in (u, v1, u + w * .5, v0)]
            elif side_ == "down":
                face["uv"] = [round(t, 2) for t in (u, v0, u + w * .5, v1)]
            else:
                face["uv"] = [round(t, 2) for t in (u, v0, u + w * .5, v1)]
                face["rotation"] = 90 if side_ == "west" else 270


# ---------------------------------------------------------------- what she plays with


def _tinted(name):
    """From now on the plugin gives a thing its colour; what takes it has faces with a tintindex."""
    path = os.path.join(PACK, "items", "legendy", name + ".json")
    with open(path, encoding="utf-8") as f:
        item = json.load(f)
    item["model"]["tints"] = [{"type": "minecraft:dye", "default": -1}]
    with open(path, "w", encoding="utf-8") as f:
        json.dump(item, f, separators=(",", ":"))


def _tints(elements):
    for e in elements:
        for face in e["faces"].values():
            face["tintindex"] = 0
    return elements


def kit():
    """What is left of her in the end: a little white fox with one tail."""
    k = Fox(1)
    b, m = k.b, k.m
    k.swap = {"shr_fw": "shr_w"}
    k.bone("body", None, 0, 7.4, 0)
    k.bone("head", "body", 0, 2.2, 5)
    k.bone("tail", "body", 0, 1, -5)
    k.bone("legs_a", "body", 0, -1.6, 0)
    k.bone("legs_b", "body", 0, -1.6, 0)
    b("body", "shr_w", -2.4, -2.2, -5.4, 4.8, 4.8, 10.8)
    b("body", "shr_wd", -1.9, -2.7, -4.6, 3.8, .8, 9)
    b("body", "shr_w", -1.9, -.4, 3.6, 3.8, 4.4, 3)
    k.fringe("body", 2, -2, 1.6, 6.8, 4, 4.4, turn=("x", -22.5))
    # A thread of the old rope, with the bell on it.
    b("body", "war_c", -2.1, 1.4, 4.4, 4.2, .7, 2.4)
    b("body", "gold", -.7, -.2, 6.5, 1.4, 1.4, 1.3)
    k.zoom = .82
    head(k, "head")
    k.off = (0, -.74, 2.6)
    jaw(k, "head")
    for s in (1, -1):
        k.off = (s * 2.05, 4.76, -.66)
        ear(k, "head", s)
    k.zoom, k.off = 1, (0, 0, 0)
    for z, w, d, at in ((-3, 2, 3.4, 3), (-6, 3, 3.4, 9), (-9.4, 3.8, 3.8, 14), (-12.4, 3, 3.2, 21), (-14.4, 1.7, 2.2, 26)):
        k.b("tail", "shr_tail", -w / 2, -w / 2, z, w, w, d)
        for face in k.boxes["tail"][-1]["faces"].values():
            face["uv"] = [2, 16 * at / TAIL, 2 + w * .5, min(16, 16 * (at + d) / TAIL)]
    for bone, spots in (("legs_a", ((1.3, 3.8), (-1.3, -3.6))), ("legs_b", ((-1.3, 3.8), (1.3, -3.6)))):
        for x, z in spots:
            k.limb(bone, "shr_leg", x - .85, .6, z - .9, 1.7, 5.6, 1.9, 9, LEG)
            k.limb(bone, "shr_leg", x - 1, -4.6, z - 1, 2, 1.2, 2.8, 20, LEG)
    k.write(KEY + "_kit")


def lantern():
    """A lantern of paper that takes any colour, between two lids of black wood, with a tassel. Its middle is the middle
    of the model."""
    k = Fox(1)
    k.bone("lantern", None, 0, 0, 0)
    for r, y, high in ((5.4, -8.6, 2.6), (7.6, -6.2, 12.4), (5.4, 6, 2.6)):
        s, first = r * .4142, len(k.boxes["lantern"])
        for turn in (None, ("y", 45, (0, y, 0))):
            k.b("lantern", "shr_lamp", -r, y, -s, 2 * r, high, 2 * s, turn)
            k.b("lantern", "shr_lamp", -s, y, -r, 2 * s, high, 2 * r, turn)
        v0, v1 = 16 * (8.6 - y - high) / 17.2, 16 * (8.6 - y) / 17.2
        for e in _tints(k.boxes["lantern"][first:]):
            for side_, face in e["faces"].items():
                face["uv"] = [1, max(0, v0), 7, min(16, v1)] if side_ not in ("up", "down") else [1, 0, 7, 1]
    for y, r, high in ((-9.8, 4.2, 1.6), (8.4, 4.2, 1.6)):
        k.octa("lantern", "black", r, y, high)
    for y in (-9.1, 8.8):
        k.octa("lantern", "gold", 4.5, y, .7)
    k.b("lantern", "gold", -.4, 10, -.4, .8, 3, .8)
    k.b("lantern", "war_c", -.5, -12.4, -.5, 1, 3, 1)
    k.b("lantern", "gold", -1, -13.2, -1, 2, 1.2, 2)
    k.b("lantern", "war_c", -.9, -18, -.9, 1.8, 5, 1.8)
    k.write("shrine", table=False)
    _tinted("shrine_lantern")


def _burns(k, bone, *turns):
    """Sheets of fire that stand crosswise. Not more than it takes, or one would see little but their rims."""
    for turn in turns:
        k.sheet(bone, "shr_flame", (-11.5, FOOT + 1, -.1), (11.5, FOOT + 32, .1), {"south": (0, 0, 16, 16), "north": (0, 0, 16, 16)},
                turn and ("y", turn, (0, 0, 0)))
        k.painted[-1][1].update(shade=False, light_emission=15)


def wisp(fury):
    """A flame that has become a little fox: it runs about with a face, two ears and nothing else but fire."""
    k = Fox(1)
    k.swap = FURY if fury else {"shr_fw": "shr_w"}
    k.bone("wisp", None, 0, 0, 0)
    _burns(k, "wisp", 0, 45, -45)
    k.zoom, k.off = 1, (0, FOOT + 8.6, 2.4)
    head(k, "wisp")
    k.off = (0, FOOT + 7.7, 5.6)
    jaw(k, "wisp")
    for s in (1, -1):
        k.off = (s * 2.5, FOOT + 14.4, 1.6)
        ear(k, "wisp", s)
    # The same without a face, for the flames that only fly.
    k.bone("flame", None, 0, 0, 0)
    _burns(k, "flame", 45, -45)
    k.write("shrine_fury" if fury else "shrine", table=False)


def shard():
    """The half of her mask that breaks off, see mask."""
    k = Fox(1)
    k.zoom = HEAD
    k.bone("shard", None, 0, 0, 0)
    mask(k, "shard", -1)
    k.write("shrine", table=False)


def sheets():
    """What is as thin as paper or light. All of it lies in the middle of its model."""
    tex = lambda name: {"t": "mchosting:item/legendy/r_" + name}

    def flat(wide, tinted=True):
        e = plane("t", -wide / 2, 0, -wide / 2, wide, 0, wide)
        return [{**e, "faces": {"up": {**e["faces"]["up"], **({"tintindex": 0} if tinted else {})}}}]

    def stands(wide, high, tinted=True, uv=(0, 0, 16, 16)):
        e = plane("t", -wide / 2, -high / 2, 0, wide, high, 0, uv=uv)
        return _tints([e]) if tinted else [e]

    picture("shrine_plate", tex("shr_plate"), flat(32))
    picture("shrine_paw", tex("shr_paw"), flat(16))
    picture("shrine_shadow", tex("shr_shadow"), flat(32, False))
    picture("shrine_moon", tex("shr_moon"), stands(32, 32))
    picture("shrine_cloud", tex("shr_cloud"), stands(48, 32))
    picture("shrine_film", tex("shr_film"), stands(16, 16))
    for name in ("plate", "paw", "moon", "cloud", "film"):
        _tinted("shrine_" + name)
    # a piece of a ring of fire, a block wide and as high
    for name, texture in (("shrine_wave", "shr_flame"), ("shrine_fury_wave", "shr_fflame")):
        picture(name, tex(texture), standing("t", 0, 16, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    # a charm: paper with a spell, which stands on its lower edge
    x, y, w, h = -4, FOOT, 8, 18
    front = {"uv": [8.4, .2, 15.4, 15.8], "texture": "#t"}
    edge = {"uv": [9, 1, 9.4, 2], "texture": "#t"}
    paper = {"from": [x + 8, y + 8, 7.7], "to": [x + w + 8, y + h + 8, 8.3], "light_emission": 15,
             "faces": {"south": front, "north": front, "east": edge, "west": edge, "up": edge, "down": edge}}
    picture("shrine_charm", tex("shr_paper"), [paper])


def borrow(table, *names):
    """Skins of another giant, which are in the pack anyway."""
    for name in names:
        paint, depth, *glows = table[name]
        legendy_giants.SKINS.setdefault(name, (paint, depth, bool(glows)))


def build():
    borrow(COURT, "sol_g", "sol_gd")
    borrow(CAMP, "war_c")
    borrow(CRATER, "krag_fa", "krag_d")
    skins(SKINS, 1600)
    pictures()
    draw(True).write(KEY + "_fury")
    os.remove(os.path.join(legendy_rigs.TABLES, KEY + "_fury.txt"))
    draw(False).write(KEY)
    ashes()
    for look in (True, False):
        for name, pose in (("sit", sitting), ("leap", leaping)):
            pose(look).write("%s_%s%s" % (KEY, "fury_" * look, name), table=not look)
        wisp(look)
    kit()
    lantern()
    shard()
    sheets()


if __name__ == "__main__":
    build()
