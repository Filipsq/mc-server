"""The goblin king as big as he should be: a brute twice as tall as the gate of his own hut, who charges like a bull in
the war camp of the Green Valley (see Lair.CAMP). How giants are drawn is in legendy_giants.py.

He fights on foot, so the party sees all of him, mostly from below: horns that point ahead when he lowers his head, a
nose ring, tusks, an axe as long as he is tall, and the pole of his clan on his back that shows him from afar.

    python3 legendy_camp.py          draws only him and what stands and flies in his camp
"""

import json
import math
import os
import random

from PIL import Image, ImageDraw

import legendy_rigs
from legendy_attack_kit import UPRIGHT, standing
from legendy_giants import FOOT, SIZE, Giant, noise, picture, plane, skins
from legendy_lair import _horn
from legendy_rigs import PACK, _mix, _rgb

KEY = "warlord"
SCALE = 2.35

# What the crown does to him: violet fire runs under his skin and his cloth is charred.
FURY = {"war_s": "war_fs", "war_sd": "war_fd", "war_b": "war_fb", "war_c": "war_fc", "eye": "glow_v", "ruby": "glow_v"}


# ---------------------------------------------------------------- skins


def _walk(rng, long, bend=.35):
    """A crooked line somewhere on the tile."""
    x, y, a = rng.uniform(0, SIZE), rng.uniform(0, SIZE), rng.uniform(0, 2 * math.pi)
    for _ in range(long):
        yield int(x) % SIZE, int(y) % SIZE
        x, y, a = x + math.cos(a), y + math.sin(a), a + rng.uniform(-bend, bend)


def _hide(base, dark, light, wart, vein=None):
    """The skin of an old goblin: mottled, creased like a boot and full of warts."""
    def paint(rng):
        big, fine = noise(rng, SIZE, 16), noise(rng, SIZE, 4)
        out = {}
        for y in range(SIZE):
            for x in range(SIZE):
                n = .66 * big(x, y) + .34 * fine(x, y)
                c = _mix(_rgb(base), _rgb(dark), max(0, min(.8, (n - .42) * 2)))
                c = _mix(c, _rgb(light), max(0, min(.6, (.40 - n) * 1.8)))
                out[x, y] = _mix(c, _rgb(dark), .35 * (rng.random() < .07))
        for _ in range(9):
            for x, y in _walk(rng, rng.randrange(9, 22), .22):
                out[x, y] = _mix(out[x, y], _rgb(dark), .62)
                out[x, (y + 1) % SIZE] = _mix(out[x, (y + 1) % SIZE], _rgb(light), .35)
        for _ in range(8):
            u, v, r = rng.uniform(4, 60), rng.uniform(4, 60), rng.uniform(1.3, 2.7)
            for x in range(int(u - r - 1), int(u + r + 2)):
                for y in range(int(v - r - 1), int(v + r + 2)):
                    d = math.hypot(x - u, y - v)
                    if d < r:
                        out[x, y] = _mix(_rgb(wart), _rgb(light), max(0, min(1, .5 - (x - u + y - v) / (2 * r))))
                    elif d < r + 1.1 and x - u + y - v > 0:
                        out[x, y] = _mix(out[x, y], _rgb(dark), .8)
        if vein:
            for _ in range(8):
                for x, y in _walk(rng, rng.randrange(12, 30), .5):
                    out[x, y] = _rgb(vein)
                    for near in ((x + 1) % SIZE, y), ((x - 1) % SIZE, y), (x, (y + 1) % SIZE), (x, (y - 1) % SIZE):
                        if out[near] != _rgb(vein):
                            out[near] = _mix(out[near], _rgb(vein), .28)
        return out
    return paint


def _folds(base, dark, light, vein=None):
    """A belly: broad soft folds, one hanging over the next."""
    def paint(rng):
        cloud, fine = noise(rng, SIZE, 16), noise(rng, SIZE, 4)
        out = {}
        for y in range(SIZE):
            for x in range(SIZE):
                v = (y + 2.4 * math.sin(x * math.pi / 32) + 3 * cloud(x, 0)) % 13
                c = _mix(_rgb(base), _rgb(dark), .34 * cloud(x, y) + .2 * fine(x, y))
                if v < 1.1:
                    c = _mix(c, _rgb(dark), .75)
                elif v < 4:
                    c = _mix(c, _rgb(light), .5 - .12 * (v - 1))
                out[x, y] = c
        if vein:
            for _ in range(9):
                for x, y in _walk(rng, rng.randrange(12, 28), .5):
                    out[x, y] = _rgb(vein)
        return out
    return paint


def _beaten(base, dark, light, stain, ornament=False):
    """Metal beaten by hand: dents, scratches, rivets along the seams and the rust that ran from them."""
    def paint(rng):
        cloud, small = noise(rng, SIZE, 16), noise(rng, SIZE, 8)
        out = {(x, y): _mix(_rgb(base), _rgb(dark), .55 * cloud(x, y) + .25 * small(x, y))
               for y in range(SIZE) for x in range(SIZE)}
        for _ in range(34):
            u, v, r = rng.uniform(0, SIZE), rng.uniform(0, SIZE), rng.uniform(1.6, 4)
            for x in range(int(u - r), int(u + r + 1)):
                for y in range(int(v - r), int(v + r + 1)):
                    d, lean = math.hypot(x - u, y - v), (x - u + y - v) / r
                    if d <= r:
                        at = x % SIZE, y % SIZE
                        out[at] = _mix(out[at], _rgb(light if lean > .5 else dark), .22 + .2 * (abs(lean) > .9))
        for _ in range(11):
            x, y, a = rng.uniform(0, SIZE), rng.uniform(0, SIZE), rng.choice((-1, 1)) * rng.uniform(.4, 1.1)
            for i in range(rng.randrange(5, 14)):
                at = int(x + i * math.cos(a)) % SIZE, int(y + i * math.sin(a)) % SIZE
                out[at] = _mix(out[at], _rgb(light), .75)
        for y in (0, 21, 42):
            for x in range(SIZE):
                out[x, y] = _mix(out[x, y], _rgb(dark), .85)
                out[x, y + 1] = _mix(out[x, y + 1], _rgb(light), .5)
                if ornament and (x + 2) % 6 < 3:
                    out[x, min(63, y + 5 + abs((x + 2) % 6 - 1))] = _rgb(dark)
            for x in range(3, SIZE, 10):
                for u, v in (0, 0), (1, 0), (0, 1), (1, 1):
                    out[(x + u) % SIZE, y + 3 + v] = _rgb(light)
                out[x, y + 5] = _mix(_rgb(dark), _rgb(stain), .3)
                if rng.random() < .6:
                    for i in range(rng.randrange(3, 9)):
                        at = (x + rng.randrange(2)) % SIZE, min(63, y + 6 + i)
                        out[at] = _mix(out[at], _rgb(stain), .7 - .06 * i)
        for y in range(SIZE):
            for x in range(SIZE):
                if small((x + 9) % SIZE, y) * .6 + cloud(y, x) * .4 > .66:
                    out[x, y] = _mix(out[x, y], _rgb(stain), .45 + .3 * rng.random())
        return out
    return paint


def _pelt(base, dark, tip, wide=6, high=15):
    """Long hair in pointed locks which lie over each other."""
    def paint(rng):
        cloud, tone, out = noise(rng, SIZE, 16), {}, {}
        hair = [rng.random() for _ in range(SIZE)]
        for y in range(SIZE):
            for x in range(SIZE):
                c = _mix(_rgb(base), _rgb(dark), .9)
                for row in range(y // high - 1, y // high + 1):
                    shift = wide // 2 * (row % 2)
                    col, u = (x + shift) // wide, (x + shift) % wide - (wide - 1) / 2
                    t = tone.setdefault((row, col), rng.random())
                    v, reach = y - row * high, high * (2 - .25 * t - abs(u + .8 * (t - .5)) / (wide / 2) * 1.15)
                    if not 0 <= v <= reach:
                        continue
                    c = _mix(_rgb(base), _rgb(dark), .35 * t + .3 * cloud(x, y) + .3 * (hair[(x * 7 + row) % SIZE] > .6))
                    c = _mix(c, _rgb(tip), max(0, min(1, (v / reach - .45) / .5)) * (.55 + .35 * t))
                    if reach - v < 1.3:
                        c = _mix(c, _rgb(dark), .7)
                    break
                out[x, y] = c
        return out
    return paint


def _leather(base, dark, light, thread):
    """Straps that have seen many wars: cracks, worn edges and coarse stitches."""
    def paint(rng):
        cloud, fine = noise(rng, SIZE, 8), noise(rng, SIZE, 4)
        out = {}
        for y in range(SIZE):
            for x in range(SIZE):
                v = y % 16
                c = _mix(_rgb(base), _rgb(dark), .5 * cloud(x, y) + .3 * fine(x, y))
                if v == 0:
                    c = _mix(c, _rgb(dark), .8)
                elif v == 1:
                    c = _mix(c, _rgb(light), .55)
                elif v == 3 and x % 5 < 3:
                    c = _mix(c, _rgb(thread), .8)
                elif v == 4 and x % 5 < 3:
                    c = _mix(c, _rgb(dark), .7)
                out[x, y] = c
        for _ in range(12):
            for x, y in _walk(rng, rng.randrange(5, 14), .6):
                out[x, y] = _mix(out[x, y], _rgb(dark), .6)
        return out
    return paint


def _weave(base, dark, light):
    """Coarse cloth in heavy folds, stained and worn."""
    def paint(rng):
        cloud, stain, out = noise(rng, SIZE, 16), noise(rng, SIZE, 8), {}
        for y in range(SIZE):
            for x in range(SIZE):
                fold = .5 + .5 * math.sin((x + 5 * cloud(x, y)) * 2 * math.pi / 16)
                c = _mix(_rgb(light), _rgb(base), min(1, .35 + fold))
                c = _mix(c, _rgb(dark), max(0, fold - .55) * 1.5)
                c = _mix(c, _rgb(dark), .14 * ((x + y) % 2) + .10 * (y % 4 == 0))
                if stain(x, y) > .68:
                    c = _mix(c, _rgb(dark), .45)
                elif rng.random() < .03:
                    c = _mix(c, _rgb(light), .6)
                out[x, y] = c
        return out
    return paint


def _bone(base, dark, light):
    """Old bone: pits, hairline cracks, dirt where the rain does not reach."""
    def paint(rng):
        cloud, fine = noise(rng, SIZE, 16), noise(rng, SIZE, 4)
        out = {}
        for y in range(SIZE):
            for x in range(SIZE):
                n = .6 * cloud(x, y) + .4 * fine(x, y)
                c = _mix(_rgb(light), _rgb(base), min(1, n * 1.7))
                out[x, y] = _mix(c, _rgb(dark), max(0, n - .52) * 1.8 + .5 * (rng.random() < .025))
        for _ in range(8):
            for x, y in _walk(rng, rng.randrange(6, 20), .7):
                out[x, y] = _mix(out[x, y], _rgb(dark), .75)
        return out
    return paint


def _timber(base, dark, light, along=False):
    """Rough boards with their grain, knots and nails; along: the grain runs from left to right."""
    def paint(rng):
        cloud, out = noise(rng, SIZE, 8), {}
        lines = [rng.random() for _ in range(SIZE)]
        boards = [rng.random() for _ in range(8)]
        knots = [(rng.uniform(3, 13) + 16 * i, rng.uniform(6, 58), rng.uniform(1.4, 2.6)) for i in range(4)]
        for y in range(SIZE):
            for x in range(SIZE):
                bend = min((abs(y - v) + abs(x - u) for u, v, r in knots), default=99)
                g = lines[int(x + 1.5 * math.sin(y * .11 + x // 16) + (3 if bend < 5 else 0)) % SIZE]
                c = _mix(_rgb(base), _rgb(dark), .55 * g + .25 * cloud(x, y) + .2 * boards[x // 16])
                c = _mix(c, _rgb(light), .5 * (g < .16))
                for u, v, r in knots:
                    d = math.hypot(x - u, (y - v) * .7)
                    if d < r + 1.4:
                        c = _mix(c, _rgb(dark), .85 if abs(d - r) < .8 or d < .9 else .3)
                if x % 16 == 0:
                    c = _mix(c, _rgb(dark), .9)
                elif x % 16 == 1:
                    c = _mix(c, _rgb(light), .35)
                elif y in (4, 5, 58, 59) and x % 16 in (7, 8):
                    c = _mix(_rgb(dark), (0, 0, 0), .4) if y in (5, 59) else _rgb("8c95a4")
                out[(y, x) if along else (x, y)] = c
        return out
    return paint


def _steel(base, dark, light):
    """A blade: the marks of the grindstone and a broad cold gleam."""
    def paint(rng):
        cloud, grind = noise(rng, SIZE, 16), [rng.random() for _ in range(2 * SIZE)]
        out = {}
        for y in range(SIZE):
            for x in range(SIZE):
                shine = max(0, 1 - abs((x + y * .6) % 40 - 14) / 9)
                c = _mix(_rgb(base), _rgb(dark), .45 * cloud(x, y) + .3 * grind[x + y // 3])
                out[x, y] = _mix(c, _rgb(light), .75 * shine + .3 * (grind[x + y // 3] < .12))
        for _ in range(7):
            for x, y in _walk(rng, rng.randrange(3, 9), .1):
                out[x, y] = _mix(out[x, y], _rgb(dark), .7)
        return out
    return paint


# name -> (painter, shading from top to bottom)
SKINS = {
    "war_s": (_hide("66923a", "3a5c24", "8fb650", "7ba244"), .30),
    "war_sd": (_hide("476d2a", "29451b", "678f3b", "5a8035"), .28),
    "war_b": (_folds("a9b06a", "757c46", "d0d29a"), .28),
    "war_fs": (_hide("3a5536", "1c2e20", "587a4c", "4a6942", "b45cff"), .24),
    "war_fd": (_hide("28402a", "131f17", "42603b", "365233", "9a48f0"), .22),
    "war_fb": (_folds("727c58", "434c38", "98a27a", "c884ff"), .24),
    "war_i": (_beaten("6a7382", "3d4450", "b3bfce", "8a4c26"), .36),
    "war_id": (_beaten("434a57", "262b35", "7d8999", "6b3a20"), .34),
    "war_g": (_beaten("dda136", "91601a", "ffe28c", "a8701f", True), .34),
    "war_f": (_pelt("5a3d28", "2f1e14", "9a7148"), .26),
    "war_fl": (_pelt("8f8272", "544a40", "dcd2c0"), .26),
    "war_l": (_leather("744a2b", "3f2616", "a5743f", "d9b27a"), .30),
    "war_c": (_weave("a8262b", "560f18", "d4513f"), .28),
    "war_fc": (_weave("4a2a5c", "1f1028", "7c4a92"), .26),
    "war_h": (_horn("d9c49a", "7c5f3c", "f7ebcc"), .28),
    "war_ht": (_horn("4a3b30", "1f1814", "7d6750"), .30),
    "war_o": (_bone("d9c89f", "7d6843", "f3e8c8"), .28),
    "war_w": (_timber("7a5432", "3f2818", "a67c4c"), .28),
    "war_wa": (_timber("6b4629", "362113", "94693e", True), .28),
    "war_e": (_steel("a9b4c4", "6c7788", "f6fbff"), .24),
    "war_r": (_bone("8d8a80", "55534d", "b7b4a8"), .34),
}


def pictures():
    """What is painted and not worn: the sign of the clan (a crowned skull with the horns of a bull), the head of a war
    drum and the face on a shield."""
    where = os.path.join(PACK, "textures", "item", "legendy")

    def sign(draw, x, y, k, colour, hole):
        at = lambda *points: [(x + u * k, y + v * k) for u, v in points]
        # horns
        for s in (-1, 1):
            draw.polygon(at((s * 7, 1), (s * 13, 0), (s * 17, -5), (s * 16.5, -12), (s * 20, -6), (s * 19, 2), (s * 14, 6),
                            (s * 7, 6)), fill=colour)
        # skull
        draw.polygon(at((-9, -3), (-7, -7), (7, -7), (9, -3), (9, 6), (6, 9), (5, 15), (-5, 15), (-6, 9), (-9, 6)), fill=colour)
        for s in (-1, 1):
            draw.polygon(at((s * 2, 2), (s * 7, -1), (s * 7, 4), (s * 3, 5)), fill=hole)
            draw.polygon(at((s * 4, 11), (s * 7.5, 13), (s * 9, 7), (s * 10, 14), (s * 7, 17), (s * 4, 15)), fill=colour)
        draw.polygon(at((0, 5), (1.6, 9), (-1.6, 9)), fill=hole)
        for u in (-3, 0, 3):
            draw.line(at((u, 11.5), (u, 15)), fill=hole)
        # crown
        draw.polygon(at((-8, -9), (-10, -17), (-5, -12.5), (0, -20), (5, -12.5), (10, -17), (8, -9)), fill=colour)

    # the sign alone, worn through in places
    rng = random.Random(1201)
    tile = Image.new("RGBA", (SIZE, SIZE))
    sign(ImageDraw.Draw(tile), 31.5, 34, 1.35, (238, 190, 84, 255), (0, 0, 0, 0))
    cloud = noise(rng, SIZE, 8)
    for y in range(SIZE):
        for x in range(SIZE):
            r, g, b, a = tile.getpixel((x, y))
            if a and cloud(x, y) * .7 + rng.random() * .3 > .74:
                tile.putpixel((x, y), (0, 0, 0, 0))
            elif a:
                light = 1.08 - .3 * cloud(y, x)
                tile.putpixel((x, y), (min(255, int(r * light)), int(g * light), int(b * light), 255))
    tile.save(os.path.join(where, "r_war_sign.png"))

    # the head of a drum: a stretched hide, laced at its edge, the sign painted with a brush
    rng = random.Random(1202)
    hide, tile = _bone("cdb486", "8a6a40", "ead9b0")(rng), Image.new("RGBA", (SIZE, SIZE))
    paint = Image.new("L", (SIZE, SIZE))
    sign(ImageDraw.Draw(paint), 31.5, 35, 1.15, 255, 0)
    brush = noise(rng, SIZE, 4)
    for y in range(SIZE):
        for x in range(SIZE):
            c, d = hide[x, y], math.hypot(x - 31.5, y - 31.5)
            c = _mix(c, _rgb("6d4c2a"), max(0, min(.7, (d - 20) / 16)))
            if paint.getpixel((x, y)) and brush(x, y) < .74:
                c = _mix(c, _rgb("9c1f22"), .86)
            if 27 < d < 29:
                c = _rgb("40291a")
            tile.putpixel((x, y), tuple(int(v) for v in c) + (255 if d < 31.6 else 0,))
    tile.save(os.path.join(where, "r_war_drum.png"))

    # a shield: three boards, an iron rim and a grin with too many teeth
    rng = random.Random(1203)
    wood, tile = _timber("7c4a2c", "3c2114", "a9703f")(rng), Image.new("RGBA", (SIZE, SIZE))
    for at, c in wood.items():
        tile.putpixel(at, tuple(int(v) for v in c) + (255,))
    draw = ImageDraw.Draw(tile)
    for s in (-1, 1):
        at = lambda *points: [(31.5 + s * u, v) for u, v in points]
        draw.polygon(at((5, 20), (22, 12), (24, 22), (14, 28)), fill=(232, 214, 170, 255))
        draw.polygon(at((10, 21), (19, 16), (19, 22), (13, 25)), fill=(150, 26, 28, 255))
    draw.polygon([(8, 36), (20, 39), (43, 39), (55, 36), (50, 52), (31, 57), (13, 52)], fill=(120, 18, 22, 255))
    for i in range(7):
        x = 12 + i * 6
        draw.polygon([(x, 37.5), (x + 5, 38), (x + 2.5, 45)], fill=(236, 224, 190, 255))
        draw.polygon([(x + 2, 53 + 2 * (2 < i < 5) - (i in (0, 6))), (x + 6, 53), (x + 4, 47)], fill=(236, 224, 190, 255))
    draw.rectangle((0, 0, 63, 63), outline=(74, 82, 96, 255), width=4)
    draw.rectangle((3, 3, 60, 60), outline=(38, 43, 53, 255), width=1)
    for x in (1, 21, 41, 60):
        for y in (1, 60):
            draw.rectangle((x, y, x + 1, y + 1), fill=(170, 182, 198, 255))
            draw.rectangle((y, x, y + 1, x + 1), fill=(170, 182, 198, 255))
    tile.save(os.path.join(where, "r_war_shield.png"))


def wave():
    """What runs over the ground when a war drum is struck: dust with a crest of light that rolls on. Its left side goes on
    where its right side ends."""
    wide, high, frames = 64, 32, 3
    strip = Image.new("RGBA", (wide, high * frames))
    tones = [_rgb(c) for c in ("4f3621", "7d5630", "c07a2c", "f0a83a", "ffdf7e", "fffbe4")]
    for f in range(frames):
        rng = random.Random(1204)
        torn, dust = noise(rng, wide, 4), noise(rng, wide, 8)
        for x in range(wide):
            # Four breakers, each steeper on the side it falls to.
            at = (4 * x / wide + f / frames) % 1
            top = 19 + 11 * (at / .72 if at < .72 else (1 - at) / .28) ** 1.6 + 1.6 * torn(x, 11 * f)
            for up in range(high):
                k = up / top
                if k >= 1:
                    continue
                # Streaks of light stand in the dust, so that it looks as fast as it is.
                streak = .5 + .5 * math.sin(2 * math.pi * (8 * x / wide + .16 * up))
                heat = 5.4 * k ** 1.7 + 1.1 * streak * k - .9 * dust(x, up + 9 * f)
                if up < 7 and torn(x + 17, 3 * up + 7 * f) > .55 + .05 * up:
                    continue
                strip.putpixel((x, high * (f + 1) - 1 - up), tones[max(0, min(5, round(heat)))] + (255,))
    file = os.path.join(PACK, "textures", "item", "legendy", "r_war_wave.png")
    strip.save(file)
    with open(file + ".mcmeta", "w") as out:
        json.dump({"animation": {"frametime": 2, "width": wide, "height": high}}, out)
    picture("camp_wave", {"t": "mchosting:item/legendy/r_war_wave"},
            standing("t", 0, 16, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)


# ---------------------------------------------------------------- the king


class Brute(Giant):
    """A giant with horns and with signs painted on cloth."""

    def __init__(self, scale):
        super().__init__(scale)
        self.painted = []

    def bow(self, bone, mat, x, y, z, links, both=True):
        """A horn: links of (angle from the ground, length, thickness, step ahead), each where the last one ended."""
        put = self.m if both else self.b
        for angle, long, thick, ahead in links:
            a = math.radians(angle)
            u, v, w = x + math.cos(a) * long / 2, y + math.sin(a) * long / 2, z + ahead / 2
            if abs(angle) <= 45:
                put(bone, mat, u - long / 2 - .4, v - thick / 2, w - thick / 2, long + .8, thick, thick,
                    ("z", angle) if angle else None)
            else:
                put(bone, mat, u - thick / 2, v - long / 2 - .4, w - thick / 2, thick, long + .8, thick,
                    ("z", angle - 90) if angle != 90 else None)
            x, y, z = x + math.cos(a) * long, y + math.sin(a) * long, z + ahead

    def paint(self, bone, texture, lo, hi, faces):
        """A picture on a sheet without thickness."""
        e = {"from": [round(v + 8, 3) for v in lo], "to": [round(v + 8, 3) for v in hi],
             "faces": {side: {"uv": [0, 0, 16, 16], "texture": "#" + texture} for side in faces}}
        self.painted.append((bone, e))

    def write(self, key, table=True):
        for bone, e in self.painted:
            self.boxes[bone].append(e)
        super().write(key, table)


def draw(fury):
    k = Brute(SCALE)
    b, m, p = k.b, k.m, k.p
    if fury:
        k.swap = FURY
    k.bone("hips", None, 0, 16.6, 0)
    k.bone("cloth", "hips", 0, -1, 7.4)
    k.bone("spine", "hips", 0, 2.6, 0)
    k.bone("chest", "spine", 0, 8.4, .8)
    k.bone("head", "chest", 0, 6, 9)
    k.bone("jaw", "head", 0, -.6, 1)
    k.bone("crown", "head", 0, 12.2, .6)
    k.pair("ear", "head", 7, 3.4, -1)
    k.pair("upper", "chest", 14.4, 5.4, 0)
    k.pair("lower", "upper", 1, -12.4, 0)
    k.pair("paw", "lower", 0, -12.6, 0)
    k.bone("axe", None, 0, 0, 0)            # held by both hands, it hangs from none of his bones
    k.bone("cape", "chest", 0, 7, -8.8)
    k.bone("cape2", "cape", 0, -14.4, 0)
    k.bone("pole", "chest", -8.6, 2, -9.6)
    k.bone("flag", "pole", 0, 19.4, 1)
    k.pair("thigh", "hips", 6, -.8, 0)
    k.pair("shin", "thigh", .6, -8.2, 0)
    k.pair("foot", "shin", 0, -6.2, 0)

    # hips: a belt as wide as a man is tall, its buckle is the skull of a small bull
    b("hips", "war_l", -9.6, -3, -6.8, 19.2, 5.6, 13.8)
    b("hips", "war_f", -9, -5.8, -6.2, 18, 3.6, 12.6)
    b("hips", "war_g", -10, 1.7, -7.2, 20, 1.4, 14.6)
    b("hips", "war_g", -9.9, -3.3, -7.1, 19.8, 1.1, 14.4)
    b("hips", "war_o", -3.4, -2.8, 6.8, 6.8, 5.8, 2.6)
    b("hips", "war_o", -2.2, -5.4, 7, 4.4, 3, 2.2)
    m("hips", "black", .9, -1, 9.05, 1.9, 1.9, .5)
    m("hips", "black", .3, -4.4, 8.9, .8, 1, .5)
    k.bow("hips", "war_ht", 3, 1.6, 8.2, ((22.5, 3.2, 1.7, .2), (67.5, 2.8, 1.2, .3)))
    for z, w in ((-5, 4.6), (.2, 5.2)):
        m("hips", "war_i", 8.8, -8.6, z, 1.9, 9, w, ("z", 22.5, (9.4, .5, 0)))
        m("hips", "war_g", 8.7, -9.4, z - .1, 2.1, 1.3, w + .2, ("z", 22.5, (9.4, .5, 0)))
    # trophies on his belt: small skulls on the left, a horn on the right
    for x, y, z, r in ((-10.4, -7.4, 5.4, 3.3), (-12.4, -10, 3.2, 3)):
        b("hips", "war_o", x, y, z, r, r, r)
        b("hips", "war_o", x + .5, y - 1, z + .6, r - 1, 1.2, r - 1.2)
        b("hips", "black", x + .3, y + 1, z + r - .1, .9, 1, .4)
        b("hips", "black", x + r - 1.2, y + 1, z + r - .1, .9, 1, .4)
        b("hips", "war_l", x + r / 2 - .3, y + r, z + r / 2 - .3, .6, 4, .6)
    b("hips", "war_h", 8.4, -6.8, 6.2, 2.2, 5.4, 2.2, ("z", 22.5))
    b("hips", "war_g", 7.4, -2.6, 6, 2.6, 1.3, 2.6, ("z", 22.5))

    # loincloth, in front only: it swings with the steps
    b("cloth", "war_c", -4.8, -12.4, -.6, 9.6, 12, 1.1)
    for x, w, h in ((-4.8, 2.7, 2.4), (-2.1, 2.6, 4.6), (.5, 1.9, 1.6), (2.4, 2.4, 3.6)):
        b("cloth", "war_c", x, -12.4 - h, -.5, w, h + .3, .95)
    b("cloth", "war_g", -5.1, -2.6, -.7, 10.2, 1.2, 1.4)
    m("cloth", "war_g", 4, -12.6, -.7, 1, 10.2, 1.35)
    k.paint("cloth", "war_sign", (-3.8, -10.8, .62), (3.8, -3.2, .62), ("south",))

    # belly: bare, round, and somebody once tried to open it
    b("spine", "war_s", -10.6, -2.2, -6.8, 21.2, 12.2, 13.6)
    b("spine", "war_b", -8.8, -1.8, 6, 17.6, 10.8, 3.6)
    b("spine", "war_b", -6.8, -.6, 8.6, 13.6, 8.2, 2)
    m("spine", "war_s", 9.8, -.8, -4.8, 1.7, 8.4, 9.4)
    b("spine", "war_sd", -9, -1.8, -8, 18, 10.8, 2)
    b("spine", "black", -.7, 1, 10.3, 1.4, 1.7, .5)
    scar = "glow_v" if fury else "mouth"
    b("spine", scar, -5.4, 5.2, 10.35, 9, .8, .5, ("z", 22.5))
    for i in range(4):
        b("spine", "war_id", -4.8 + i * 2.1, 3 + i * .9, 10.4, .7, 3, .7, ("z", 22.5))
    if fury:
        b("spine", scar, 1.6, .4, 10.35, 4.4, .7, .5, ("z", -45))
        m("spine", scar, 6.4, 1.6, 9.3, 2.6, .7, .5, ("z", 22.5))

    # chest: a barrel that leans over the belly, two straps and an iron boss where they cross
    b("chest", "war_s", -13.2, -2, -7.8, 26.4, 12.4, 14.8)
    m("chest", "war_b", .5, .2, 6.4, 10.4, 7.6, 2.8)
    m("chest", "war_s", 10.2, 1.4, 5.4, 3.4, 6.4, 2.6)
    b("chest", "war_sd", -.7, .4, 6.8, 1.4, 7, 1.6)
    b("chest", "war_sd", -10.6, -3.2, -6.8, 21.2, 2.2, 13)
    b("chest", "war_sd", -11.4, -1.4, -9.4, 22.8, 11, 2.2)
    m("chest", "war_s", 7, 6.4, -5.2, 8.4, 5.6, 10.4, ("z", -22.5))
    for a in (22.5, -22.5):
        b("chest", "war_l", -13.4, 2.8, 8.5 + a / 100, 26.8, 2.7, 1.1, ("z", a))
    b("chest", "war_i", -3.6, .8, 9.1, 7.2, 7.2, 1.7, ("z", 45))
    b("chest", "war_g", -2.7, 1.7, 9.9, 5.4, 5.4, 1.4, ("z", 45))
    b("chest", "ruby", -1.7, 2.7, 10.6, 3.4, 3.4, 1.1)
    # the mantle: the hides of three wolves
    b("chest", "war_f", -14.2, 7.4, -9.2, 28.4, 4.8, 15.4)
    b("chest", "war_fl", -10.4, 10.6, -9.8, 20.8, 3.2, 9.6)
    b("chest", "war_f", -7.4, 12.6, -8.6, 14.8, 2.6, 6.4)
    for i in range(9):
        x, long = -14.4 + i * 3.2, 5.4 + (i * 5) % 4 * .8 - abs(i - 4) * .35
        b("chest", ("war_fl", "war_f")[i % 2], x, 9.8 - long, 5.2 + (i % 2) * .5, 3.2, long, 2.2, ("x", -22.5))
        b("chest", ("war_f", "war_fl")[i % 2], x, 9.4 - long, -10.4 - (i % 2) * .4, 3.2, long + 1, 2, ("x", 22.5))
    # teeth of everything he ever ate, on a string
    for i in range(9):
        x, drop = (i - 4) * 2.1, abs(i - 4) ** 2 * .28
        b("chest", "war_o", x - .6, 1.4 + drop, 9.3 - abs(i - 4) * .25, 1.2, 3.2 - .3 * abs(i - 4), 1.1)
    # neck
    b("chest", "war_sd", -6.4, 3.6, 5, 12.8, 9.2, 8)

    # head: a low skull under an iron cap; all jaw and brow, small wicked eyes, the nose of a pig with a bull's ring
    b("head", "war_s", -6.6, -1.2, -4.6, 13.2, 9.4, 11.8)
    b("head", "war_sd", -5.6, -2.4, -4, 11.2, 2, 8.6)
    b("head", "war_sd", -7, 5, 5, 14, 2.6, 4)
    m("head", "war_sd", .6, 4.8, 6.6, 6.8, 2.2, 2.9, ("z", 22.5))
    m("head", "war_s", 4.4, -1.6, 5.2, 3, 3.6, 3, ("y", 22.5))
    m("head", "black", 1.6, 1.7, 6.8, 4.8, 3.9, .9)
    m("head", "eye", 2.2, 2.1, 7.2, 3.7, 2.8, .9)
    m("head", "bright" if fury else "black", 3.3, 2.1, 7.85, .95, 2.8, .4)
    b("head", "war_s", -2, 1, 6.8, 4, 5.6, 3, ("x", -22.5))
    b("head", "war_s", -2.9, -.8, 7.6, 5.8, 3.6, 4.2)
    b("head", "war_sd", -2.2, -1.3, 10.4, 4.4, 3.4, 1.9)
    m("head", "black", .7, -.8, 12, 1.1, 1.5, .5)
    m("head", "war_g", 1.3, -3.2, 11.2, .9, 3.4, .9)
    b("head", "war_g", -2.2, -4, 11.2, 4.4, .95, .95)
    b("head", "mouth", -5.4, -2, .4, 10.8, 1.2, 7.6)
    for x, h in ((-5, 1.6), (-3.2, 2.4), (-1, 1.5), (.9, 1.8), (2.5, 2.6), (4.2, 1.5)):
        b("head", "war_o", x, -1.4 - h, 6.6, 1.3, h + .4, 1.2)
    # the cap, its rim, a guard before the nose and plates over the cheeks
    b("head", "war_i", -7.4, 7, -5.4, 14.8, 4, 13.6)
    b("head", "war_i", -6.2, 10.6, -4.4, 12.4, 1.8, 11)
    b("head", "war_g", -7.8, 6.5, -5.8, 15.6, 1.4, 14.4)
    b("head", "war_id", -1.3, 2.8, 8.6, 2.6, 5.6, 1.1)
    b("head", "war_g", -.7, 3.4, 9.2, 1.4, 7, .8)
    b("head", "war_id", -7, .4, -6.4, 14, 7, 1.7)
    m("head", "war_i", 6.7, -2, -2.6, 1.4, 9, 6.8)
    m("head", "war_g", 6.8, -2.6, -2.8, 1.5, 1.2, 7.2)
    # horns: out, up and at last ahead
    m("head", "war_id", 6.8, 6.8, -3, 2.6, 5.8, 5.8)
    k.bow("head", "war_ht", 8.6, 9.4, 0, ((0, 3, 4.8, 0),))
    k.bow("head", "war_h", 11, 9.4, 0, ((22.5, 4.6, 4.2, .4), (45, 4, 3.6, .8), (90, 4, 3, 1.2)))
    k.bow("head", "war_ht", 18.1, 18, 2.4, ((112.5, 3.4, 2.2, 1.2), (112.5, 2, 1.2, .8)))
    m("head", "war_g", 13.4, 9.6, -2, 1.5, 5, 5.2, ("z", 45))

    # jaw: an underbite like a drawer, two tusks with gold on them, a beard in one tail
    b("jaw", "war_s", -6, -5, -1.6, 12, 4.2, 9.6)
    b("jaw", "war_sd", -4.6, -6.4, .6, 9.2, 1.8, 7)
    b("jaw", "mouth", -5, -1, -.6, 10, .6, 8)
    m("jaw", "war_h", 4.2, -3, 6, 2.4, 3.6, 2.3, ("z", -22.5))
    m("jaw", "war_g", 4.5, -1.6, 5.8, 2.7, 1.1, 2.7, ("z", -22.5))
    m("jaw", "war_h", 5.4, -.1, 6.2, 1.8, 2.8, 1.8, ("z", -22.5))
    m("jaw", "war_h", 6.2, 2, 6.5, 1.1, 2.2, 1.1)
    for x, h in ((-2.7, 1.8), (-.9, 1.3), (1.1, 1.7)):
        b("jaw", "war_o", x, -1.2, 6.8, 1.5, h, 1.1)
    b("jaw", "war_f", -2.4, -8.4, 4.6, 4.8, 3, 2.6)
    b("jaw", "war_g", -1.8, -9.6, 4.8, 3.6, 1.4, 2.4)
    b("jaw", "war_f", -1.5, -12.4, 5, 3, 3, 2)
    b("jaw", "war_f", -.8, -14.2, 5.3, 1.6, 2, 1.4)

    # crown: beaten out of the gold of the valley and wedged on the cap
    b("crown", "war_g", -5.8, -.4, -4.8, 11.6, 2.4, 9.8)
    b("crown", "war_id", -5, 1.2, -4, 10, .9, 8.2)
    for x, h, a in ((-5.8, 3.4, 22.5), (-3.3, 4.4, 0), (-1.1, 6.4, 0), (1.3, 4, 0), (3.6, 3.6, -22.5)):
        b("crown", "war_g", x, 1.2, 3.6, 2.1, h, 1.4, ("z", a) if a else None)
        b("crown", "war_g", x + .5, 1.2 + h, 3.8, 1.1, 1.4, 1, ("z", a, (x + 1, 1.2 + h / 2, 4.2)) if a else None)
    for z, h in ((-4.2, 3), (-1.6, 4.4), (1, 3.4)):
        m("crown", "war_g", 4.5, 1.2, z, 1.3, h, 2)
    for x, h in ((-3.8, 3), (-1, 4.6), (1.8, 3.2)):
        b("crown", "war_g", x, 1.2, -4.8, 2.1, h, 1.3)
    b("crown", "ruby", -1.4, -.4, 4.6, 2.8, 2.6, .9)
    m("crown", "ruby", 3.2, -.1, 4.6, 1.7, 1.7, .7)
    if fury:
        # The Shadow burns in it.
        for x, z, w, h, a in ((-2.6, -2.4, 5.2, 13, 0), (-5.2, -2, 3.8, 9.4, 22.5), (1.6, -2.2, 3.8, 10.8, -22.5),
                              (-3.4, .8, 3, 10, 0), (.6, .6, 2.8, 8.6, 0), (-1.8, -4.4, 3, 9, 0)):
            turn = ("z", a, (x + w / 2, 1, 0)) if a else None
            b("crown", "glow_v", x, 1, z, w, h, w, turn)
            b("crown", "bright", x + w * .28, 1 + h * .3, z + w * .3 + .5, w * .44, h * .5, w * .44 + .3, turn)
            b("crown", "glow_v", x + w * .24, .7 + h, z + w * .24, w * .52, h * .34, w * .52, turn)

    # ears: long, torn, with rings in one of them
    p("ear", "war_s", -.8, -2.2, -1.2, 5.4, 5, 2.4)
    p("ear", "war_b", .2, -1.4, .8, 4.2, 3.2, .8)
    p("ear", "war_s", 4.2, -1.2, -1, 4.6, 3.9, 2)
    p("ear", "war_sd", 8.2, -.2, -.8, 3.6, 2.6, 1.5)
    p("ear", "war_sd", 11.4, .9, -.5, 2.6, 1.2, 1)
    for x, y in ((5, -2.8), (8.6, -1.6)):
        b("ear_r", "war_g", x, y, -.4, 1.9, 2.2, .7)

    # upper arms like barrels
    p("upper", "war_s", -4.8, -12.8, -4.9, 10.2, 15.8, 9.8)
    p("upper", "war_s", -5.5, -9.8, -5.6, 11.8, 7.6, 11.2)
    p("upper", "war_sd", -5.2, -1.4, -5.3, 11.2, 4.4, 10.6)
    p("upper", "war_l", -5.4, -12.6, -5.4, 11.4, 2.3, 10.8)
    p("upper", "war_g", -5.8, -4.2, -5.9, 12.4, 1.1, 11.8)
    for i in range(3):
        p("upper", "war_b", 6.1, -9.4 + i * 1.5, -3.6 + i * .7, .35, .6, 5.6, ("x", 22.5))
    # right shoulder: three plates of iron with spikes
    b("upper_r", "war_i", -5, 2, -7.4, 13.6, 4.6, 14.8)
    b("upper_r", "war_i", -3.4, 6, -5.8, 10.4, 1.8, 11.6)
    for x, y, h in ((4, -2.4, 5.2), (5.4, -6.4, 5)):
        b("upper_r", "war_id", x, y, -7.6, 4.6, h, 15.2, ("z", 22.5, (2, 1, 0)))
        b("upper_r", "war_g", x + .1, y - .8, -7.8, 4.7, 1.2, 15.6, ("z", 22.5, (2, 1, 0)))
    b("upper_r", "war_g", -5.2, 1.4, -7.6, 14, 1.2, 15.2)
    for x, y, z, w, h, a in ((-1.2, 7, -1.7, 3.6, 5, 0), (3.8, 5.8, -1.9, 3.8, 6, -22.5), (7, 3, -1.7, 3.4, 5.4, -45)):
        b("upper_r", "war_h", x, y, z, w, h, w, ("z", a) if a else None)
        lean = math.radians(-a)
        u = x + w / 2 + math.sin(lean) * (h / 2 + 1.2)
        v = y + h / 2 + math.cos(lean) * (h / 2 + 1.2)
        b("upper_r", "war_ht", u - w * .27, v - 1.6, z + w * .23, w * .54, 3.4, w * .54, ("z", a) if a else None)
    # left shoulder: the skull of a boar he killed with his hands
    b("upper_l", "war_f", -8.4, 1, -7, 13.6, 4.4, 14)
    for i in range(4):
        b("upper_l", ("war_f", "war_fl")[i % 2], -9.6, -2.8 + (i % 2) * .6, -6.8 + i * 3.4, 2, 6, 3.3, ("z", -22.5))
    b("upper_l", "war_o", -7.3, 4.4, -6.2, 10, 5, 7.8)
    b("upper_l", "war_o", -6, 9, -5.4, 7.4, 1.5, 5.6)
    b("upper_l", "war_o", -5.6, 4, 1.2, 6.6, 4, 5.4)
    b("upper_l", "war_o", -4.7, 3.6, 6.2, 4.8, 3.4, 4.6)
    b("upper_l", "war_h", -2.8, 7.6, -5.8, 1, 3.6, 12.6)
    for s in (-1, 1):
        b("upper_l", "black", -2.3 + s * 3.4 - 1.3, 6, 1.4, 2.6, 2.4, .6)
        b("upper_l", "black", -2.3 + s * 5 - .3, 6, -3, .6, 2.4, 3.4)
        b("upper_l", "black", -2.3 + s * 1.2 - .6, 4.8, 10.6, 1.2, 1.4, .5)
        b("upper_l", "war_o", -2.3 + s * 4.4 - 1, 3, -4.6, 2, 2.4, 9)
        b("upper_l", "war_h", -2.3 + s * 3.8 - .8, 3, 7, 1.6, 5.4, 1.6, ("z", -22.5 * s))
        b("upper_l", "war_h", -2.3 + s * 4.9 - .5, 7.4, 7.2, 1, 2.6, 1.1)

    # forearms wider than the upper arms, in leather and iron
    p("lower", "war_s", -4.9, -10, -4.8, 10.2, 12, 9.8)
    p("lower", "war_s", -5.6, -7.6, -5.5, 11.6, 7, 11.2)
    p("lower", "war_l", -6, -10.8, -6, 12.4, 6.4, 12.2)
    p("lower", "war_i", 3.4, -11, -5, 3.6, 8.6, 10.2)
    p("lower", "war_g", 3.3, -3.2, -5.2, 3.9, 1.3, 10.6)
    p("lower", "war_g", -6.3, -11.4, -6.3, 13, 1.3, 12.8)
    for y in (-9.4, -5.8):
        p("lower", "war_h", 6.6, y, -1.2, 3, 2.4, 2.4)
        p("lower", "war_ht", 9.4, y + .55, -.65, 2, 1.3, 1.3)

    # fists closed round a haft that runs along z; the fingers go round it, the claws end on the inner side
    p("paw", "war_s", -3.8, -4.6, -5.2, 8.4, 6.4, 10.4)
    p("paw", "war_sd", -4.2, -1, -5, 8.8, 3, 10)
    for i in range(3):
        z = -5.4 + i * 3.7
        p("paw", "war_s" if i % 2 else "war_sd", -4.4, -7, z, 9.2, 3.6, 3.3)
        p("paw", "war_s", 3.2, -6.2, z + .1, 2.6, 5, 3.1, ("z", -22.5))
        p("paw", "war_sd", -5.6, -6.8, z + .2, 2.4, 4.4, 2.9)
        p("paw", "war_ht", -5.9, -3, z + .8, 1.7, 2.4, 1.7)
    p("paw", "war_sd", -5.4, -2.6, 3.4, 5, 3.4, 4, ("y", 22.5))
    p("paw", "war_ht", -3.6, -2.4, 6.8, 2.4, 2.2, 1.9, ("y", 22.5))

    # legs: short, bowed, in fur trousers
    p("thigh", "war_f", -5.2, -8.6, -5.4, 10.4, 10.8, 11)
    p("thigh", "war_fl", -5.4, -9.4, -5.6, 10.8, 2.6, 11.4)
    p("shin", "war_s", -4.3, -6.6, -4.2, 8.8, 8, 8.8)
    p("shin", "war_i", -3.6, -3, 3.8, 7.4, 6.4, 2.4)
    p("shin", "war_g", -3.8, 2.8, 3.7, 7.8, 1.1, 2.7)
    p("shin", "war_h", -1.2, -.8, 6, 2.6, 2.6, 3.2, ("x", -22.5))
    p("shin", "war_l", -4.7, -6.4, -4.6, 9.6, 2.2, 9.6)
    p("foot", "war_sd", -4.5, -1.4, -5, 9.2, 4.4, 12.6)
    p("foot", "war_l", -4.8, 1.6, -5.2, 9.8, 1.6, 10)
    for i in range(3):
        x = -4.7 + i * 3.2
        p("foot", "war_s", x, -1.4, 6.8, 3, 3.6, 4.6)
        p("foot", "war_ht", x + .6, -1.4, 10.8, 1.8, 2, 3)

    # the axe: its haft runs along z, the great blade hangs below it, a hook of the same iron stands above
    b("axe", "war_wa", -1.3, -1.3, -19, 2.6, 2.6, 42)
    b("axe", "war_l", -1.55, -1.55, -11.4, 3.1, 3.1, 8.6)
    b("axe", "war_l", -1.55, -1.55, .4, 3.1, 3.1, 8.6)
    b("axe", "war_i", -2, -2, -21.6, 4, 4, 3.4)
    b("axe", "war_h", -1, -1, -23.8, 2, 2, 2.6)
    b("axe", "war_id", -2.4, -3.4, 11.4, 4.8, 6.8, 9.6)
    b("axe", "war_g", -2.7, -2.2, 10.4, 5.4, 4.4, 1.5)
    b("axe", "war_g", -2.7, -2.2, 20.6, 5.4, 4.4, 1.5)
    b("axe", "war_i", -1.7, -7.4, 11.8, 3.4, 4.6, 8.6)
    b("axe", "war_i", -1.4, -11.4, 9.6, 2.8, 4.6, 12.8)
    b("axe", "war_id", -1.55, -10.6, 12, 3.1, 2.6, 8.2)
    b("axe", "war_e", -1, -15.2, 6.8, 2, 4.4, 17)
    b("axe", "war_e", -.7, -17.6, 8.6, 1.4, 2.8, 13.6)
    b("axe", "war_e", -.9, -13.4, 4.2, 1.8, 7, 3.4, ("x", 22.5))
    b("axe", "war_e", -.6, -11.6, 2, 1.2, 4.4, 2.4, ("x", 22.5))
    b("axe", "war_e", -.9, -12.6, 20.4, 1.8, 6, 3.2, ("x", -22.5))
    b("axe", "war_i", -1.6, 3, 12.8, 3.2, 4.2, 6.8)
    b("axe", "war_e", -1, 6.8, 11.2, 2, 3.4, 9.6)
    b("axe", "war_e", -.7, 9.8, 9, 1.4, 2.6, 7, ("x", -22.5))
    b("axe", "war_o", -2, -2.4, 21.4, 4, 4.2, 2.4)
    b("axe", "ruby", -1.9, -9.2, 14.8, 3.8, 1.9, 2.6)
    b("axe", "war_c", -1.7, -3, 8.6, 3.4, 4.2, 1.9)
    b("axe", "war_c", -.6, -8.4, 8.2, 1, 6, 2)
    if fury:
        b("axe", "glow_v", -1.1, -18.3, 8.2, 2.2, 1, 14.4)
        b("axe", "glow_v", -1.5, -12.6, 10.4, 3, .9, 11)
        b("axe", "glow_v", -1.1, 10, 11, 2.2, .8, 9.4)

    # the cape in two halves, so that it bends; the sign of the clan on it
    b("cape", "war_c", -12.4, -14.4, -1, 24.8, 14.6, 1.3)
    m("cape", "war_c", 11.2, -14, -1.3, 1.8, 13, 2)
    b("cape", "war_f", -13, -2.6, -1.8, 26, 4, 2.8)
    b("cape2", "war_c", -12.4, -8.6, -1, 24.8, 9, 1.2)
    for i, h in enumerate((5, 3, 6.4, 4, 2.6, 5.6, 3.4)):
        b("cape2", "war_c", -12.4 + i * 3.56, -8.6 - h, -1, 3.4, h + .3, 1.1)
    k.paint("cape", "war_sign", (-8.4, -17.2, -1.12), (8.4, -.4, -1.12), ("north",))

    # the pole of his clan: a skull on top and a torn banner under it
    b("pole", "war_w", -1, -7, -1, 2, 28.6, 2)
    for y in (-5, 6, 16.4):
        b("pole", "war_l", -1.3, y, -1.3, 2.6, 2, 2.6)
    b("pole", "war_w", -9, 18.6, -.9, 18, 1.7, 1.7)
    for s in (-1, 1):
        b("pole", "war_g", s * 9 - .8, 18.2, -1.2, 1.6, 2.5, 2.4)
    b("pole", "war_o", -2.8, 19.6, -1.6, 5.6, 4.4, 4.8)
    b("pole", "war_o", -1.8, 17.8, .6, 3.6, 2.4, 2.4)
    m("pole", "glow_v" if fury else "black", .7, 21, 3, 1.4, 1.5, .5)
    k.bow("pole", "war_h", 2.6, 22, .4, ((0, 2.6, 1.6, 0), (45, 2, 1.2, 0)))
    b("flag", "war_c", -7.6, -15, -.4, 15.2, 15.4, .9)
    for i, h in enumerate((3.4, 6.6, 1.8, 5, 2.6)):
        b("flag", "war_c", -7.6 + i * 3.05, -15 - h, -.4, 2.95, h + .3, .85)
    b("flag", "war_g", -7.9, -1.6, -.6, 15.8, 1.3, 1.3)
    k.paint("flag", "war_sign", (-6.6, -15.2, .58), (6.6, -2, .58), ("south",))
    k.paint("flag", "war_sign", (-6.6, -15.2, -.48), (6.6, -2, -.48), ("north",))
    return k


# ---------------------------------------------------------------- his people


def goblin(k, bone, z, arms, vest, hat, holds=None, low=0.0, cheers=True):
    """One goblin in one piece, his feet on the ground at z: arms is "up", "ahead" or "wide", holds what is in his right
    hand. All his looks are those of legendy_goblins.py."""
    def b(mat, x, y, w, *size, r=None):
        if r and len(r) > 2:
            r = (r[0], r[1], (r[2][0], FOOT + r[2][1] - low, z + r[2][2]))
        k.b(bone, mat, x, FOOT + y - low, z + w, *size, r)

    def m(mat, x, y, w, *size, r=None):
        b(mat, x, y, w, *size, r=r)
        if r:
            r = (r[0], r[1] if r[0] == "x" else -r[1]) + (((-r[2][0], r[2][1], r[2][2]),) if len(r) > 2 else ())
        b(mat, -x - size[0], y, w, *size, r=r)

    m("skin", .5, low, -1.4, 2.7, 5.4 - low, 2.8)
    m("skin_d", .4, low, -1.5, 2.9, 1.4, 4.8)
    b(vest, -3.5, 5, -2.2, 7, 6.2, 4.4)
    b("belly", -2.3, 5.6, 1.6, 4.6, 4, 1)
    b("leather", -3.7, 4.6, -2.4, 7.4, 1.2, 4.9)
    b("skin", -3.9, 11, -2.7, 7.8, 5.6, 6.4)
    b("skin_d", -4, 14.2, 3, 8, 1, 1.2)
    b("skin", -1.1, 11.9, 3.4, 2.2, 2.4, 2.4)
    m("eye", .9, 12.9, 3.5, 2.2, 1.4, .5)
    if cheers:
        b("mouth", -2.6, 10.6, 3.2, 5.2, 1.5, .8)
        m("bone", 1.4, 10.6, 3.5, .8, 1.3, .7)
    m("skin", 3.6, 12.6, -.8, 4.2, 2.4, 1.2, r=("z", 22.5))
    m("skin_d", 6.9, 14.5, -.6, 2.4, 1.4, .9, r=("z", 22.5))
    if hat == "pot":
        b("iron", -4.2, 15.2, -3, 8.4, 2.4, 7)
        b("iron_d", -3, 17.4, -2, 6, 1.2, 5)
        b("bone", -.7, 18.4, -.3, 1.4, 3, 1.4)
    elif hat == "hood":
        b("fur", -4.3, 14.8, -3.2, 8.6, 2.6, 6.8)
        b("fur_l", -4.3, 10.4, -3.4, 8.6, 5, 1.3)
        m("bone", 2.6, 17, -.4, 1.2, 3, 1.2, r=("z", -22.5))
    elif hat == "crest":
        for i in range(4):
            b("cloth", -.8, 15.8 + (i % 2) * .8, -3 + i * 1.7, 1.6, 3.2, 1.6)
    if arms == "up":
        m("skin", 3.3, 9.6, -1.1, 2.3, 7.4, 2.3, r=("z", -22.5))
        m("skin_d", 5.2, 16, -1.3, 2.7, 2.7, 2.7)
        hand = 6.5, 17.3, 0
    elif arms == "ahead":
        m("skin", 3.3, 8.2, -.6, 2.3, 2.4, 6.4, r=("x", -22.5))
        m("skin_d", 3.1, 9.4, 4.8, 2.7, 2.7, 2.7)
        hand = 4.4, 10.8, 6.1
    else:
        m("skin", 3.2, 6.4, -1.1, 2.3, 5, 2.3, r=("z", 22.5))
        m("skin_d", 4.4, 4.8, -1.2, 2.7, 2.6, 2.7)
        hand = 5.7, 6.1, .2
    x, y, w = hand
    if holds == "axe":
        b("wood", x - .6, y - 3, w - .6, 1.2, 11, 1.2)
        b("iron", x - .5, y + 4, w - .5, 4.4, 4, 1)
        b("blade", x + 3.4, y + 3.4, w - .4, 1, 5.2, .8)
    elif holds == "spear":
        b("wood", x - .5, y - 9, w - .5, 1, 17, 1)
        b("blade", x - .9, y + 7.6, w - .4, 1.8, 2.6, .8)
        b("blade", x - .5, y + 10, w - .4, 1, 1.4, .8)
        b("cloth", x - .7, y + 5.8, w - .7, 1.4, 1.4, 1.4)
    elif holds == "torch":
        b("wood", x - .6, y - 3, w - .6, 1.2, 8, 1.2)
        b("fire", x - 1.1, y + 4.6, w - 1.1, 2.2, 2.6, 2.2)
        b("bright", x - .6, y + 6.2, w - .6, 1.2, 2.2, 1.2)
    elif holds == "clubs":
        for s in (1, -1):
            b("wood", s * x - .6, y - 1.6, w - .6, 1.2, 8, 1.2)
            b("bone", s * x - 1.4, y + 5.2, w - 1.4, 2.8, 3.2, 2.8)


def _round(k, bone, mat, y, r, z, deep):
    """A thick eight-sided disc that looks along z."""
    s = r * .4142
    k.b(bone, mat, -r, y - s, z, 2 * r, 2 * s, deep)
    k.b(bone, mat, -s, y - r, z, 2 * s, 2 * r, deep)
    for a in (45, -45):
        k.b(bone, mat, -r, y - s, z, 2 * r, 2 * s, deep, ("z", a))


def _wheel(k, bone, x, y, z, r, wide):
    """The same, looking along x."""
    s = r * .4142
    k.b(bone, "war_w", x, y - s, z - r, wide, 2 * s, 2 * r)
    k.b(bone, "war_w", x, y - r, z - s, wide, 2 * r, 2 * s)
    for a in (45, -45):
        k.b(bone, "war_w", x, y - s, z - r, wide, 2 * s, 2 * r, ("x", a))
    k.b(bone, "war_id", x - .4, y - 1.6, z - 1.6, wide + .8, 3.2, 3.2, ("x", 45))


def props():
    """What stands and flies in his camp. The plugin gives each its size (WarlordProps)."""
    k = Brute(1)
    b, m = k.b, k.m
    y = FOOT

    # A war drum on its side, on a stand of beams: the painted head looks along z, a step for the drummer is behind it.
    for bone in ("drum", "wreck"):
        k.bone(bone, None, 0, 0, 0)
        m(bone, "war_w", 7.6, y, -7, 3, 15, 13, ("z", 22.5))
        b(bone, "war_w", -15, y, -7.6, 30, 3, 3.4)
        b(bone, "war_w", -15, y, 3.6, 30, 3, 3.4)
        b(bone, "war_wa", -7, y, -22, 14, 11, 9)
        b(bone, "war_l", -7.3, y + 8, -22.3, 14.6, 2, 9.6)
    mid = y + 18
    _round(k, "drum", "war_w", mid, 13, -8.4, 16.4)
    _round(k, "drum", "war_c", mid, 14, -4.4, 8.6)
    _round(k, "drum", "war_id", mid, 13.7, -8.8, 2)
    _round(k, "drum", "war_id", mid, 13.7, 6, 2)
    _round(k, "drum", "war_g", mid, 14.3, -.9, 1.8)
    for z, side in ((8.3, "south"), (-9.1, "north")):
        k.paint("drum", "war_drum", (-13.4, mid - 13.4, z), (13.4, mid + 13.4, z), (side,))
    b("drum", "war_o", -3, y + 31.4, -2.6, 6, 5, 5.6)
    b("drum", "war_o", -2, y + 30.2, 2, 4, 2.6, 2.2)
    m("drum", "black", .7, y + 33, 2.9, 1.5, 1.6, .5)
    k.bow("drum", "war_h", 2.8, y + 34.6, 0, ((22.5, 3.6, 1.8, 0), (67.5, 3, 1.3, 0)))
    # what is left of it: broken staves, a hoop and the torn hide
    for x, h, w, a in ((-12, 9, 5, 22.5), (-6.4, 13, 5.4, 0), (-.6, 7, 5, 22.5), (4.6, 11, 5, -22.5), (9.4, 6, 4, -45)):
        b("wreck", "war_w", x, y + 5, -5 + (x * 3) % 5, w, h, 2.4, ("z", a) if a else None)
        b("wreck", "war_c", x + .2, y + 7, -4.2 + (x * 3) % 5, w - .4, h - 4, 2.4, ("z", a) if a else None)
    b("wreck", "war_id", -13, y + 3.4, 5.4, 25, 2.2, 1.6, ("z", 22.5))
    b("wreck", "war_r", -9, y + 2.6, 2, 11, 1, 10, ("x", 22.5))
    b("wreck", "war_o", 4, y + 3, 6.4, 5.6, 4.6, 5, ("y", 22.5))

    # The drummer, both clubs up and both down; three kinds of goblins who watch the fight; the guards of the throne.
    for name, arms, low in (("drummer_a", "up", 0), ("drummer_b", "ahead", 1)):
        k.bone(name, None, 0, 0, 0)
        goblin(k, name, 0, arms, "cloth", "crest", "clubs", low)
    for i, (vest, hat, holds) in enumerate((("leather", "pot", "axe"), ("cloth", "hood", "spear"), ("plum", "crest", "torch"))):
        for frame, arms, low in (("a", "up", 0), ("b", "ahead" if i != 1 else "wide", 1.2)):
            name = "fan%d_%s" % (i + 1, frame)
            k.bone(name, None, 0, 0, 0)
            goblin(k, name, 0, arms, vest, hat, holds, low)
            # From the yard nobody sees their backs or their soles.
            for e in k.boxes[name]:
                if "rotation" not in e:
                    e["faces"].pop("north")
                    e["faces"].pop("down")
    # The smallest one, who wore the crown, as he runs.
    for frame, arms in (("a", "up"), ("b", "wide")):
        k.bone("runt_" + frame, None, 0, 0, 0)
        goblin(k, "runt_" + frame, 0, arms, "leather", None)
    k.bone("guard", None, 0, 0, 0)
    goblin(k, "guard", -4, "ahead", "leather", "pot", "spear", 0, False)
    b("guard", "war_w", -10.6, y + .6, 2.6, 21.2, 25.4, 2)
    b("guard", "war_id", -2.4, y + 10.6, 4.2, 4.8, 4.8, 1.6, ("z", 45))
    k.paint("guard", "war_shield", (-11, y + .2, 4.75), (11, y + 26.4, 4.75), ("south",))
    k.paint("guard", "war_shield", (-11, y + .2, 2.45), (11, y + 26.4, 2.45), ("north",))
    k.bone("shield", None, 0, 0, 0)
    b("shield", "war_w", -10.6, -12.7, -1, 21.2, 25.4, 2)
    k.paint("shield", "war_shield", (-11, -13.1, 1.15), (11, 13.1, 1.15), ("south",))
    k.paint("shield", "war_shield", (-11, -13.1, -1.15), (11, 13.1, -1.15), ("north",))

    # A catapult: the frame on its wheels, and the arm, which turns round the middle of its own model.
    k.bone("catapult", None, 0, 0, 0)
    m("catapult", "war_w", 7.4, y + 5, -20, 3.6, 4.4, 40)
    for z in (-19, -3, 15):
        b("catapult", "war_wa", -9, y + 5.6, z, 18, 3.4, 4)
    for z in (-13, 12):
        _wheel(k, "catapult", 11.4, y + 7, z, 7, 2.6)
        _wheel(k, "catapult", -14, y + 7, z, 7, 2.6)
    m("catapult", "war_w", 7.6, y + 9, -1.6, 3.2, 17, 4)
    m("catapult", "war_w", 7.9, y + 9, 4.6, 2.6, 17, 3, ("x", -22.5))
    b("catapult", "war_w", -11.4, y + 24.4, -2, 22.8, 4, 4.4)
    b("catapult", "war_l", -4, y + 24, -2.6, 8, 5, 5.6)
    b("catapult", "war_l", -7.4, y + 10, -1.6, 14.8, 3.6, 3.6)
    m("catapult", "war_h", 10.8, y + 25, -1, 5, 2.2, 2.2, ("z", 22.5))
    b("catapult", "war_o", -2.6, y + 26.6, 1.4, 5.2, 4.8, 3)
    m("catapult", "black", .6, y + 28.4, 4.1, 1.3, 1.4, .5)
    k.bone("arm", None, 0, 0, 0)
    b("arm", "war_wa", -1.7, -1.7, -22, 3.4, 3.4, 28)
    b("arm", "war_l", -2.1, -2.1, -12, 4.2, 4.2, 3)
    b("arm", "war_l", -2.4, -2.4, -2, 4.8, 4.8, 4)
    b("arm", "war_id", -4.4, .6, -24, 8.8, 1.8, 8)
    for x, z, w, d in ((-5.2, -24, 1.6, 8), (3.6, -24, 1.6, 8), (-5.2, -17.6, 10.4, 1.6)):
        b("arm", "war_id", x, 1.6, z, w, 3.2, d)
    b("arm", "war_r", -3.4, -5, 2.4, 6.8, 7, 5.6)

    # A boulder with violet fire in its cracks, wrapped in chains.
    k.bone("rock", None, 0, 0, 0)
    b("rock", "glow_v", -5.7, -5.7, -5.7, 11.4, 11.4, 11.4)
    for i, (x, u, z, w, h, d, turn) in enumerate((
            (-7.4, -5, -5.6, 14.8, 9.4, 10.4, None), (-5.4, -7.6, -5, 10, 15.2, 9.4, ("y", 22.5)),
            (-5, -5.4, -7.6, 9.6, 10, 15.2, ("x", 22.5)), (-6.6, -6.4, -4, 9, 12.6, 9.6, ("z", 45)),
            (-4, -6.6, -6.6, 9.6, 9.6, 12.8, ("z", -22.5)), (-6.4, -4, -6.6, 12.6, 9, 9.4, ("y", -45)))):
        b("rock", "war_r", x, u, z, w, h, d, turn)
    b("rock", "war_id", -8.2, -.8, -8.2, 16.4, 1.6, 16.4)
    b("rock", "war_id", -.8, -8.2, -8.2, 1.6, 16.4, 16.4)

    # A bomb with a face, and the spark that eats its fuse.
    k.bone("bomb", None, 0, 0, 0)
    for w, h, a in ((13, 9, 0), (12.6, 9, 45), (9, 13, 0), (8.8, 13, 45)):
        b("bomb", "war_id", -w / 2, y + 7 - h / 2, -w / 2, w, h, w, ("y", a) if a else None)
    b("bomb", "war_i", -2.4, y + 13, -2.4, 4.8, 2.2, 4.8)
    b("bomb", "war_f", -.8, y + 15, -.8, 1.6, 4.6, 1.6, ("z", -22.5))
    m("bomb", "war_o", 1.1, y + 7.4, 5.9, 3, 2.6, 1.1)
    m("bomb", "black", 1.8, y + 7.8, 6.8, 1.5, 1.5, .5)
    b("bomb", "war_o", -3.4, y + 3.6, 5.9, 6.8, 2, 1.1)
    for x in (-2.4, -.5, 1.4):
        b("bomb", "black", x, y + 3.6, 6.7, .8, 2, .5)
    k.bone("spark", None, 0, 0, 0)
    for a in (0, 45):
        b("spark", "fire", -2.6, -2.6, -2.6, 5.2, 5.2, 5.2, ("y", a) if a else None)
    b("spark", "bright", -1.6, -1.6, -3, 3.2, 3.2, 6, ("z", 45))

    # Splinters: a beam and a bone.
    k.bone("beam", None, 0, 0, 0)
    b("beam", "war_wa", -10, -1.6, -1.6, 20, 3.2, 3.2)
    b("beam", "war_wa", 6, -1, -1, 6, 2, 2, ("y", 22.5))
    k.write("camp", table=False)
    for i in range(len(TRUNKS)):
        trunk(i)
    log()


# ---------------------------------------------------------------- the trunks

# Where they stand and how high they are; the same numbers as in Lair.TRUNKS and CampLair.TALL.
TRUNKS, TALL, STUMP = ((-10, -7), (10, -7), (-10, 8), (10, 8)), (13, 11, 12, 14), 2
_WRAP = (1 << 64) - 1


def _random(x, z, seed):
    """Wilds.random"""
    h = x * 0x9E3779B97F4A7C15 & _WRAP ^ z * 0xC2B2AE3D27D4EB4F & _WRAP ^ seed * 0x165667B19E3779F9 & _WRAP
    for _ in range(2):
        h = (h ^ h >> 32) * 0xD6E8FEB86659FD93 & _WRAP
    return ((h ^ h >> 32) & 0xFFFFFFFF) / 4294967296


def _noise(x, z, size, seed):
    """Wilds.noise"""
    u, v = x / size, z / size
    i, j = math.floor(u), math.floor(v)
    a, b = ((t * t * (3 - 2 * t)) for t in (u - i, v - j))
    top = _random(i, j, seed) * (1 - a) + _random(i + 1, j, seed) * a
    return top * (1 - b) + (_random(i, j + 1, seed) * (1 - a) + _random(i + 1, j + 1, seed) * a) * b


def wood(i, dx, h, dz):
    """CampLair.wood: the picture on a block of a trunk, or None."""
    high = TALL[i] - int(5 * _random(dx, dz, i + 60))
    if math.hypot(dx, dz) >= 2.4 or not 1 <= h <= high:
        return None
    sx, sz = (math.copysign(1, v) for v in TRUNKS[i])
    if (dx * sx == -2 or dz * sz == -2) and abs(h - 5) <= 1 and abs(dz if dx * sx == -2 else dx) <= 1:
        return "red_terracotta" if h == 5 and (dz if dx * sx == -2 else dx) == 0 else "white_terracotta"
    bare = h >= high - 1 or _noise(3 * (dx + 9 * dz), h * .45, 2, i + 61) > .8
    return "stripped_oak_log" if bare else "oak_log"


def _blocks(name, at, low, tall, wide):
    """A model of real blocks, four units large each; only what one can see of them."""
    near = {"west": (-1, 0, 0), "east": (1, 0, 0), "down": (0, -1, 0), "up": (0, 1, 0), "north": (0, 0, -1), "south": (0, 0, 1)}
    elements, used = [], set()
    for x in range(-wide, wide + 1):
        for z in range(-wide, wide + 1):
            for h in range(low, tall + 1):
                mat = at(x, h, z)
                faces = {} if mat is None else {
                    side: {"uv": [0, 0, 16, 16], "texture": "#" + mat} for side, (dx, dh, dz) in near.items()
                    if not low <= h + dh <= tall or at(x + dx, h + dh, z + dz) is None}
                if not faces:
                    continue
                used.add(mat)
                base = [4 * x + 6, 4 * (h - low) - 16, 4 * z + 6]
                elements.append({"from": base, "to": [v + 4 for v in base], "faces": faces})
    picture(name, {m: "minecraft:block/" + m for m in sorted(used)}, elements)


def trunk(i):
    """The part of a trunk that comes down when he fells it, block for block as it stood there."""
    _blocks("camp_trunk%d" % i, lambda x, h, z: wood(i, x, h, z), STUMP + 1, TALL[i], 2)


def log():
    """A piece of a trunk that has burst."""
    _blocks("camp_log", lambda x, h, z: "oak_log" if abs(x) + abs(z) < 2 and h > 1 or x == z == 0 else None, 1, 4, 1)


def build():
    skins(SKINS, 1200)
    pictures()
    wave()
    draw(True).write(KEY + "_fury")
    draw(False).write(KEY)
    os.remove(os.path.join(legendy_rigs.TABLES, KEY + "_fury.txt"))
    props()


if __name__ == "__main__":
    build()
