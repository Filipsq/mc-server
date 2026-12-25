"""Avar, the Golden Lance, as big as he should be: a knight of the sun three times as tall as a man, who fences in the
court of his temple in the Golden Dunes (see Lair.COURT). How giants are drawn is in legendy_giants.py.

He wears the head of a falcon, like the statues in the corners of the court, and the wings of one: they are folded over
his back until he becomes the Seraph of the Sun, and then they are nothing but light. A third set of his models is hewn
out of stone, because nobody knows that he is no statue until the sun falls on him.

    python3 legendy_court.py          draws only him and what stands and flies in his court
"""

import json
import math
import os
import random

from PIL import Image, ImageDraw

import legendy_rigs
from legendy_attack_kit import UPRIGHT, standing
from legendy_camp import _steel, _walk, _weave
from legendy_giants import FINE, FOOT, SIZE, Giant, blocks, noise, picture, plane, skins
from legendy_rigs import PACK, _mix, _rgb

KEY = "lancer"
SCALE = 1.8
# Texels from the edge of one feather to the next in the skins of his wings.
QUILL = 5

# What the sun does to him: light shines out of the marble, his cloth burns and his feathers are rays.
FURY = {"sol_m": "sol_mf", "sol_md": "sol_mf", "sol_f": "sol_ff", "sol_c": "sol_cf", "sol_lf": "sol_ff", "aqua": "sun"}
# The statue: everything on him is of the same stone.
STONE = {name: "sol_s" for name in ("sol_m", "sol_md", "sol_g", "sol_gd", "sol_l", "sol_lf", "sol_n", "sol_w", "sol_f",
                                    "sol_c", "aqua", "ruby", "sun", "black")}


# ---------------------------------------------------------------- skins


def _marble(base, shade, vein, gold, light=None):
    """Polished marble: soft clouds and veins, a few of them of gold; light: what shines out of the cracks instead."""
    def paint(rng):
        cloud, fine, out = noise(rng, SIZE, 32), noise(rng, SIZE, 8), {}
        for y in range(SIZE):
            for x in range(SIZE):
                n = .7 * cloud(x, y) + .3 * fine(x, y)
                out[x, y] = _mix(_rgb(base), _rgb(shade), max(0, min(.75, (n - .34) * 1.5)))
        for i in range(13):
            # Every vein goes on over the edge of the tile and has a softer twin beside it.
            x, y, a = rng.uniform(0, SIZE), rng.uniform(0, SIZE), rng.choice((.9, 1.1, 2.2)) + rng.uniform(-.2, .2)
            tone = _rgb(gold) if i % 4 == 0 else _rgb(vein)
            for _ in range(rng.randrange(18, 48)):
                at = int(x) % SIZE, int(y) % SIZE
                beside = (at[0] + 1) % SIZE, at[1]
                if light and i % 4 != 1:
                    out[at] = _rgb(light)
                    out[beside] = _mix(out[beside], _rgb(gold), .6)
                else:
                    out[at] = _mix(out[at], tone, .75)
                    out[beside] = _mix(out[beside], tone, .22)
                x, y, a = x + math.cos(a), y + math.sin(a), a + rng.uniform(-.34, .34)
        return out
    return paint


def _engraved(base, dark, light, spark):
    """Gold: brushed, and in every other band the feathers of a falcon are engraved."""
    def paint(rng):
        cloud, brush, out = noise(rng, SIZE, 16), [rng.random() for _ in range(2 * SIZE)], {}
        for y in range(SIZE):
            for x in range(SIZE):
                row, v = divmod(y, 16)
                shine = max(0, 1 - abs((x + y * .5) % 48 - 18) / 11)
                c = _mix(_rgb(base), _rgb(dark), .34 * cloud(x, y) + .16 * brush[x + y // 5])
                c = _mix(c, _rgb(light), .55 * shine)
                if v == 0:
                    c = _mix(c, _rgb(dark), .8)
                elif v == 1:
                    c = _mix(c, _rgb(light), .7)
                elif row % 2 == 1:
                    line, w = divmod(v - 2, 5)
                    u = (x + 4 * (line % 2)) % 8 - 3.5
                    edge = 4.4 - u * u * .30
                    if abs(w - edge) < .75:
                        c = _mix(c, _rgb(dark), .72)
                    elif abs(u) < .6 and w < edge:
                        c = _mix(c, _rgb(dark), .3)
                    elif 0 < edge - w < 2:
                        c = _mix(c, _rgb(light), .3)
                out[x, y] = c
        for _ in range(26):
            out[rng.randrange(SIZE), rng.randrange(SIZE)] = _rgb(spark)
        return out
    return paint


def _lapis(base, dark, light, fleck):
    """Lapis lazuli: deep blue with pale clouds and flecks of gold."""
    def paint(rng):
        cloud, fine, out = noise(rng, SIZE, 16), noise(rng, SIZE, 4), {}
        for y in range(SIZE):
            for x in range(SIZE):
                n = .6 * cloud(x, y) + .4 * fine(x, y)
                c = _mix(_rgb(base), _rgb(dark), max(0, min(.8, (n - .4) * 2.2)))
                c = _mix(c, _rgb(light), max(0, min(.7, (.36 - n) * 3)))
                out[x, y] = c if rng.random() > .022 else _mix(c, _rgb(fleck), .8)
        return out
    return paint


def _pleats(base, dark, light):
    """Fine linen in narrow pleats."""
    def paint(rng):
        cloud, wide, x, folds = noise(rng, SIZE, 16), [], 0, {}
        while x < SIZE:
            step = rng.choice((4, 5, 5, 6))
            for k in range(step):
                folds[(x + k) % SIZE] = k / step
            x += step
        return {(x, y): _mix(_mix(_rgb(light), _rgb(base), min(1, 2 * folds[x])), _rgb(dark),
                             max(0, folds[x] - .45) * 1.3 + .18 * cloud(x, y) + .1 * (y % 2))
                for y in range(SIZE) for x in range(SIZE)}
    return paint


def _plume(base, dark, light, shaft):
    """Feathers side by side, each QUILL texels wide: barbs that slant away from a shaft, here and there a gap."""
    def paint(rng):
        cloud, out = noise(rng, SIZE, 16), {}
        gaps = [rng.random() for _ in range(256)]
        for y in range(SIZE):
            for x in range(SIZE):
                u = x % QUILL - QUILL // 2
                barb = y + abs(u)
                c = _mix(_rgb(base), _rgb(dark), .40 * (barb % 3 == 0) + .22 * cloud(x, y) + (.22 if u == 2 else 0))
                if barb % 3 == 1:
                    c = _mix(c, _rgb(light), .5)
                if gaps[(barb // 3 * 7 + x // QUILL * 31) % 256] < .10 and abs(u) == 2:
                    c = _mix(c, _rgb(dark), .8)
                out[x, y] = _mix(c, _rgb(shaft), .75) if u == 0 else c
        return out
    return paint


def _mail(base, dark, light):
    """Rings of dark steel, one row through the next."""
    def paint(rng):
        cloud, out = noise(rng, SIZE, 16), {}
        for y in range(SIZE):
            for x in range(SIZE):
                row, v = divmod(y, 4)
                u = (x + 2 * (row % 2)) % 4
                c = _mix(_rgb(base), _rgb(dark), .4 * cloud(x, y) + (.75 if v == 3 or u == 0 and v else 0))
                out[x, y] = _mix(c, _rgb(light), .6) if v == 0 and u in (1, 2) else c
        return out
    return paint


def _hewn(base, dark, light):
    """Sandstone that has stood in the wind for a thousand years: layers, pits and the marks of a chisel."""
    def paint(rng):
        cloud, fine, out = noise(rng, SIZE, 16), noise(rng, SIZE, 4), {}
        layer = [rng.random() for _ in range(SIZE)]
        for y in range(SIZE):
            for x in range(SIZE):
                bed = layer[int(y + 2.4 * cloud(x, 0)) % SIZE]
                c = _mix(_rgb(base), _rgb(dark), .32 * bed + .3 * cloud(x, y) + .12 * fine(x, y))
                out[x, y] = _mix(c, _rgb(light), .5 * (bed < .2) + .25 * (rng.random() < .08))
        for _ in range(22):
            for x, y in _walk(rng, rng.randrange(2, 7), .1):
                out[x, y] = _mix(out[x, y], _rgb(dark), .6)
                out[x, (y + 1) % SIZE] = _mix(out[x, (y + 1) % SIZE], _rgb(light), .4)
        return out
    return paint


# name -> (painter, shading from top to bottom, whether it glows)
SKINS = {
    "sol_m": (_marble("f4efe2", "cfc4ad", "a99c86", "dba83f"), .24),
    "sol_md": (_marble("c9bda6", "9c8f78", "766a56", "b98a34"), .26),
    "sol_mf": (_marble("fff3d2", "e8c98c", "b98a4a", "ff9d2e", "fffbe6"), .10, True),
    "sol_g": (_engraved("e2a62f", "93610f", "ffe695", "fff8d8"), .30),
    "sol_gd": (_engraved("a8741c", "5d3a0c", "dcae4e", "ffe08a"), .32),
    "sol_l": (_lapis("2747b4", "152762", "5f86e6", "f2c45a"), .26),
    "sol_n": (_mail("3b4356", "1c212e", "8a97b4"), .26),
    "sol_w": (_pleats("efe6d2", "b8a888", "fffaf0"), .22),
    "sol_f": (_plume("efe9dc", "b9ab92", "ffffff", "d59f3c"), .16),
    "sol_lf": (_plume("2f55c4", "17296a", "7ba0f0", "e8b64c"), .20),
    "sol_ff": (_plume("ffdc72", "f59a25", "fff8d6", "ffffff"), .06, True),
    "sol_c": (_weave("23409e", "111f55", "4f74d8"), .26),
    "sol_cf": (_weave("e8641c", "9c2410", "ffc24a"), .10, True),
    "sol_e": (_steel("dfe3e8", "9aa3b2", "ffffff"), .16),
    "sol_s": (_hewn("d6c394", "a08a5c", "efe0b8"), .30),
}


def pictures():
    """What is painted and not worn: the winged sun on his cape, and the face of a mirror."""
    where = os.path.join(PACK, "textures", "item", "legendy")

    # the sun with its wings, embroidered in gold thread
    k = 4
    big = Image.new("L", (SIZE * k, SIZE * k))
    draw, mid = ImageDraw.Draw(big), 31.5 * k
    for i in range(16):
        a, long = i * math.pi / 8, (13.5 if i % 2 else 17) * k
        draw.polygon([(mid + math.sin(a + s) * r, mid * .92 - math.cos(a + s) * r)
                      for s, r in ((-.13, 9 * k), (0, long), (.13, 9 * k))], fill=255)
    draw.ellipse((mid - 8 * k, mid * .92 - 8 * k, mid + 8 * k, mid * .92 + 8 * k), fill=255)
    draw.ellipse((mid - 5.4 * k, mid * .92 - 5.4 * k, mid + 5.4 * k, mid * .92 + 5.4 * k), fill=0)
    draw.ellipse((mid - 3.4 * k, mid * .92 - 3.4 * k, mid + 3.4 * k, mid * .92 + 3.4 * k), fill=255)
    for s in (-1, 1):
        for i in range(6):
            a = math.radians(98 + i * 11)
            x, y = mid + s * 9 * k, mid * 1.16 + i * 1.6 * k
            u, v = math.sin(a) * (22 - 2.6 * i) * k, -math.cos(a) * (22 - 2.6 * i) * k
            draw.line((x, y, x + s * u, y + v), fill=255, width=int(2.1 * k))
    small, rng = big.resize((SIZE, SIZE), Image.LANCZOS), random.Random(1301)
    tile, thread = Image.new("RGBA", (SIZE, SIZE)), noise(rng, SIZE, 4)
    for y in range(SIZE):
        for x in range(SIZE):
            if small.getpixel((x, y)) > 120:
                c = _mix(_rgb("f3c04c"), _rgb("9a6414"), .55 * thread(x, y) + .22 * ((x + y) % 3 == 0))
                tile.putpixel((x, y), tuple(int(v) for v in c) + (255,))
    tile.save(os.path.join(where, "r_sol_sign.png"))

    # a mirror of bronze: clouded, scratched, a dull gleam across it; and the same one when the sun is in it
    for name, tones in (("mirror", ("8d7a58", "4e4433", "cdbb8e", "e9dcb4")), ("mirror_lit", ("ffe083", "ffb02e", "fff6cf", "ffffff"))):
        rng = random.Random(1302)
        cloud, tile = noise(rng, SIZE, 16), Image.new("RGBA", (SIZE, SIZE))
        out = {}
        for y in range(SIZE):
            for x in range(SIZE):
                d, gleam = math.hypot(x - 31.5, y - 31.5), max(0, 1 - abs((x - y * .8) % 58 - 20) / 9)
                c = _mix(_rgb(tones[0]), _rgb(tones[1]), .75 * cloud(x, y))
                c = _mix(c, _rgb(tones[2]), .8 * gleam)
                if name == "mirror_lit":
                    c = _mix(_rgb(tones[3]), c, min(1, max(0, (d - 8) / 20)))
                    if d > 12 and (math.atan2(y - 31.5, x - 31.5) * 8 / math.pi) % 1 < .3:
                        c = _mix(c, _rgb(tones[3]), .7)
                if 25.4 < d < 27:
                    c = _mix(c, _rgb(tones[1]), .85)
                out[x, y] = c
        for _ in range(9):
            for x, y in _walk(rng, rng.randrange(6, 18), .05):
                out[x, y] = _mix(out[x, y], _rgb(tones[3]), .6)
        for (x, y), c in out.items():
            if math.hypot(x - 31.5, y - 31.5) < 31.8:
                tile.putpixel((x, y), tuple(int(v) for v in c) + (255,))
        tile.save(os.path.join(where, "r_sol_%s.png" % name))


# ---------------------------------------------------------------- the knight


def ring(k, bone, mat, r, wide, z, deep):
    """A hoop of sixteen pieces that looks along z."""
    long = 2 * (r + wide / 2) * math.tan(math.pi / 16)
    for i in range(-2, 3):
        turn = ("z", i * 22.5, (0, 0, 0)) if i else None
        for s in (-1, 1):
            k.b(bone, mat, -long / 2, s * r - wide / 2, z, long, wide, deep, turn)
            if abs(i) < 2:
                k.b(bone, mat, s * r - wide / 2, -long / 2, z, wide, long, deep, turn)


def feather(k, bone, mat, x, long, z, turn=None):
    """A feather that hangs from the arm of a wing, its shaft in the middle; and its mirror image."""
    k.p(bone, mat, x, -long, z, QUILL / FINE, long, .5, turn)
    texel = 16 / SIZE
    left = k.count // 2 % (SIZE // QUILL) * QUILL * texel
    for side in ("_r", "_l"):
        for face in ("north", "south"):
            k.boxes[bone + side][-1]["faces"][face]["uv"] = [left, 0, left + QUILL * texel, round(long * FINE * texel, 3)]


def draw(look):
    k = Giant(SCALE)
    b, m, p = k.b, k.m, k.p
    fury = look == "fury"
    k.swap = {"fury": FURY, "stone": STONE}.get(look, {})
    k.bone("hips", None, 0, 21, 0)
    k.bone("cloth", "hips", 0, .4, 3.7)
    k.pair("tasset", "hips", 4.5, .8, 0)
    k.bone("spine", "hips", 0, 2.4, 0)
    k.bone("chest", "spine", 0, 5.8, 0)
    k.bone("head", "chest", 0, 10.6, .4)
    k.bone("crest", "head", 0, 7.8, -1.4)
    k.bone("halo", "chest", 0, 14.4, -6.8)
    k.pair("upper", "chest", 8.4, 7.8, 0)
    k.pair("lower", "upper", .9, -9.2, 0)
    k.pair("paw", "lower", 0, -9.4, 0)
    k.bone("lance", None, 0, 0, 0)          # held by his hands, it hangs from none of his bones
    k.bone("point", "lance", 0, 0, 23)
    k.bone("cape", "chest", 0, 8.4, -5)
    k.bone("cape2", "cape", 0, -13, 0)
    k.pair("wing", "chest", 3, 6.2, -5.8)
    k.pair("wing2", "wing", 12.4, 0, 0)
    k.pair("thigh", "hips", 3.5, -.6, 0)
    k.pair("shin", "thigh", .3, -9, 0)
    k.pair("foot", "shin", 0, -8.8, 0)

    # hips: mail, two belts, a scarab for a buckle
    b("hips", "sol_n", -4.4, -2.4, -3, 8.8, 4.8, 6)
    b("hips", "sol_g", -5, 1.3, -3.6, 10, 1.7, 7.2)
    b("hips", "sol_c", -4.8, -3.6, -3.3, 9.6, 2, 3)
    m("hips", "sol_gd", .6, -.5, 2.8, 4.8, 1.3, .9, ("z", 22.5))
    b("hips", "sol_g", -1.8, -.2, 3.1, 3.6, 3.4, 1.2)
    b("hips", "aqua", -1.1, .4, 4, 2.2, 2.3, .8)
    m("hips", "sol_l", 1.6, .6, 3.3, 2.8, 1.5, .8, ("z", 22.5))
    m("hips", "sol_g", 1.6, 1.9, 3.3, 3.2, .6, .9, ("z", 22.5))

    # an apron of white linen with a band of lapis down its middle
    b("cloth", "sol_w", -3.6, -13.4, -.5, 7.2, 13.6, .9)
    m("cloth", "sol_w", 3, -10.6, -.8, 1.4, 10.4, .9, ("z", 0))
    b("cloth", "sol_c", -1.8, -14.8, .15, 3.6, 14.8, .6)
    m("cloth", "sol_g", 1.6, -14.8, .1, .6, 14.6, .85)
    b("cloth", "sol_g", -2.4, -15.8, 0, 4.8, 1.2, 1)
    for x in (-1.9, -.4, 1.1):
        b("cloth", "sol_g", x, -17.4, .15, .8, 1.7, .7)
    b("cloth", "sol_g", -3.8, -13.8, -.65, 7.6, .8, 1.1)
    for y in (-4.6, -8.4, -12.2):
        b("cloth", "sol_g", -1.05, y, .45, 2.1, 2.1, .5, ("z", 45))
        b("cloth", "aqua", -.5, y + .55, .7, 1, 1, .4, ("z", 45))

    # plates on both hips, one feather over the next
    p("tasset", "sol_g", -1, -.6, -3.2, 1.7, 1.3, 6.4)
    for i, (mat, low, wide) in enumerate((("sol_l", 9.6, 4.4), ("sol_g", 7.6, 5.6), ("sol_m", 5.6, 6.6))):
        p("tasset", mat, -.9 + i * .45, -low, -wide / 2, .9, low - .2, wide, ("z", 0))
        p("tasset", "sol_g", -1 + i * .45, -low - .7, -wide / 2 + .6, 1.1, .9, wide - 1.2)
    p("tasset", "aqua", 1, -3.4, -.8, .6, 1.6, 1.6, ("x", 45))

    # waist: mail with bands of marble that grow broader towards the chest
    b("spine", "sol_n", -3.6, -1, -2.6, 7.2, 7.4, 5.2)
    for y, w, d in ((.2, 7.8, 5.8), (2.2, 8.6, 6.2), (4.2, 9.6, 6.6)):
        b("spine", "sol_m", -w / 2, y, -d / 2, w, 1.5, d)
        b("spine", "sol_gd", -w / 2 + .3, y - .35, -d / 2 + .2, w - .6, .5, d - .4)
    b("spine", "sol_g", -.7, -.2, 2.8, 1.4, 6.2, .8)

    # chest: a breastplate with the winged sun on it, a broad collar of lapis and gold
    b("chest", "sol_m", -5.2, -1, -3.5, 10.4, 5, 7)
    b("chest", "sol_m", -6.9, 3, -4.1, 13.8, 6.2, 8.2)
    m("chest", "sol_m", .4, 2.8, 3, 6, 4.8, 2)
    m("chest", "sol_md", 5.4, -.6, -2.6, 1.2, 4.2, 5.2, ("z", -22.5))
    b("chest", "sol_g", -.7, -1.2, 3.3, 1.4, 4.4, 1.6)
    m("chest", "sol_g", .3, 1.9, 3.1, 5.6, .9, 1.8, ("z", 22.5))
    k.disc("chest", "sol_g", 5, 2.6, 4.5, 1.2)
    k.disc("chest", "sun", 5, 1.5, 5, 1.1)
    for i, (mat, y, long) in enumerate((("sol_g", 5.6, 5), ("sol_l", 4.4, 4.2), ("sol_g", 3.3, 3.2))):
        m("chest", mat, 2, y, 4.7 - i * .1, long, 1.2, .9, ("z", 22.5))
    for i, (mat, w, y, d) in enumerate((("sol_g", 13.4, 7, 9.4), ("sol_l", 12.2, 7.9, 9), ("aqua", 10.8, 8.8, 8.4),
                                        ("sol_g", 9.4, 9.4, 7.6), ("sol_l", 7.6, 10, 6.6))):
        b("chest", mat, -w / 2, y, -d / 2 + .2, w, 1.1 if mat != "aqua" else .7, d)
    b("chest", "sol_n", -2.3, 9.4, -2.3, 4.6, 3.2, 4.6)
    b("chest", "sol_gd", -3.8, 2, -5.8, 7.6, 7.4, 2)
    k.disc("chest", "sol_g", 6, 2.2, -6.6, 1.2)

    # head: the helm of a falcon. Its brows meet over the beak, the eyes burn, and striped cloth falls behind it.
    b("head", "sol_m", -3.5, .4, -3.6, 7, 7.4, 6.8)
    b("head", "sol_m", -2.9, 7.6, -3, 5.8, 1.3, 5.8)
    b("head", "sol_md", -2.9, -.8, -1.8, 5.8, 1.7, 4.6)
    m("head", "black", .7, 2.8, 2.9, 2.9, 2.5, .7)
    m("head", "sun", 1.05, 3.4, 3.35, 2.2, 1.15, .5)
    m("head", "sol_g", .2, 5, 2.6, 4.1, 1.5, 1.9, ("z", 22.5))
    m("head", "sol_l", 2.5, .2, 2.75, 1, 3, 1)
    m("head", "sol_l", 3.1, 0, .6, .8, 1.2, 2.6)
    b("head", "sol_g", -1.5, 3.4, 2.9, 3, 3.6, 2.2)
    b("head", "sol_g", -1.2, 2, 4, 2.4, 2.8, 2.2, ("x", 22.5))
    b("head", "sol_g", -.8, .5, 5.2, 1.6, 2.4, 1.5)
    b("head", "sol_gd", -.55, -.5, 5.6, 1.1, 1.3, 1)
    b("head", "sol_gd", -1, .5, 2.9, 2, 1.4, 2)
    b("head", "sol_g", -3.9, 6.2, -4, 7.8, 1.4, 7.8)
    b("head", "sol_g", -.75, 6.8, 3.2, 1.5, 2.6, 1.2)
    b("head", "sol_g", -1.05, 9, 3.5, 2.1, 1.5, 1.9)
    b("head", "ruby", -.5, 7.6, 4.1, 1, 1.2, .6)
    for i in range(6):
        mat, y, w = ("sol_l", "sol_g")[i % 2], 5.4 - i * 1.75, 4.2 + i * .36
        m("head", mat, 3.2, y, -3.6, w - 3.2, 1.75, 4.4 - i * .12)
        b("head", mat, -w + .2, y, -4.9 + i * .06, 2 * w - .4, 1.75, 1.9)
    m("head", "sol_l", 3.6, -5, -.4, 1.5, 5.2, 1.7)
    m("head", "sol_g", 3.5, -6, -.5, 1.7, 1.1, 1.9)
    # at the temples the wings of the falcon
    for i, (a, long) in enumerate(((-45, 6.4), (-22.5, 6.8), (0, 5.6))):
        m("head", ("sol_g", "sol_f", "sol_lf")[i], 4 + i * .35, 3.6, -1.6, .8, long, 1.9, ("x", a, (4, 4.2, -.6)))
    m("head", "sol_g", 3.7, 3, -1.6, 1.5, 2.2, 2.4, ("x", 45))

    # a crest of feathers from the brow to the neck
    for i, (a, long, mat) in enumerate(((22.5, 5, "sol_g"), (0, 6.6, "sol_f"), (-22.5, 7.4, "sol_g"), (-45, 7.6, "sol_lf"))):
        b("crest", mat, -.7 + .05 * i, -.4, -1.1, 1.4 - .1 * i, long, 2.2, ("x", a, (0, 0, 0)))
        b("crest", "sol_f" if mat == "sol_g" else "sol_g", -.5, long - .6, -.7, 1, 1.6, 1.4, ("x", a, (0, 0, 0)))
    for i, (a, long, mat) in enumerate(((22.5, 7, "sol_f"), (0, 6.4, "sol_g"))):
        b("crest", mat, -.6 + .05 * i, -1, -long, 1.2, 2, long, ("x", a, (0, 0, 0)))

    # the disc of the sun behind his shoulders
    r = 10.4 if fury else 8.6
    ring(k, "halo", "sol_g", r, 1.5, -.6, 1.2)
    ring(k, "halo", "sun", r - 1.1, .6, -.35, .7)
    for i in range(-2, 3):
        turn = ("z", i * 22.5, (0, 0, 0)) if i else None
        long, wide = ((5.4, 1.9) if i % 2 == 0 else (3, 1.5)) if not fury else ((8, 2.3) if i % 2 == 0 else (4.6, 1.8))
        mat = "sun" if fury else "sol_g"
        for s in (-1, 1):
            for step, (w, h) in enumerate(((wide, long * .55), (wide * .55, long * .5))):
                far = r + .6 + step * long * .5
                b("halo", mat, -w / 2, far if s > 0 else -far - h, -.4, w, h, .8, turn)
                if abs(i) < 2:
                    b("halo", mat, far if s > 0 else -far - h, -w / 2, -.4, h, w, .8, turn)
    for a in (0, 45):
        b("halo", "sol_gd", -r, -.4, -.3, 2 * r, .8, .6, ("z", a) if a else None)
        b("halo", "sol_gd", -.4, -r, -.3, .8, 2 * r, .6, ("z", a) if a else None)

    # arms: feathers of gold, marble and lapis over the shoulders
    p("upper", "sol_n", -1.7, -9.4, -1.8, 3.6, 10, 3.6)
    p("upper", "sol_m", -2.1, -8.2, -2.3, 4.4, 5, 4.6)
    p("upper", "sol_g", -2.3, -4.2, -2.5, 4.8, 1, 5)
    p("upper", "sol_g", -2.3, -8.7, -2.5, 4.8, 1, 5)
    p("upper", "sol_m", -2.4, .4, -3.7, 7, 2.6, 7.4)
    p("upper", "sol_g", -2, 2.6, -3, 5.8, 1.4, 6)
    p("upper", "sol_g", -2.6, .1, -3.9, 7.4, .9, 7.8)
    p("upper", "aqua", 3.9, 1.2, -.8, 1, 1.6, 1.6, ("x", 45))
    for row, (mat, x, y, long, wide) in enumerate((("sol_lf", 3.2, -5.6, 5, 5.8), ("sol_f", 3.7, -3.7, 5, 7), ("sol_g", 4.1, -1.8, 3.6, 7.8))):
        n = 3 + row % 2
        for i in range(n):
            z = -wide / 2 + i * wide / n
            p("upper", mat, x, y - (.7 if i in (0, n - 1) and row < 2 else 1.2), z + .1, .8, long, wide / n - .2, ("z", 22.5, (2.4, 1, 0)))
    p("lower", "sol_n", -1.6, -9, -1.7, 3.2, 10, 3.4)
    p("lower", "sol_m", -2.1, -8.4, -2.3, 4.2, 6.6, 4.6)
    p("lower", "sol_g", -2.4, -2.4, -2.6, 4.8, 1.1, 5.2)
    p("lower", "sol_g", -2.4, -9, -2.6, 4.8, 1.1, 5.2)
    p("lower", "sol_l", 1.9, -7.6, -1.2, .8, 4.8, 2.4)
    for i, (y, long, mat) in enumerate(((-2.6, 6, "sol_f"), (-4.4, 5.2, "sol_g"), (-6.2, 4.4, "sol_f"))):
        p("lower", mat, .6, y - .6, -2.6, .7, long, 1.6, ("x", -22.5, (0, y, -2.4)))
    # a small shield like the sun on the left forearm
    s = 5.4 * .4142
    for a in (0, 45, -45):
        b("lower_l", "sol_g", -3.6, -5 - s, -5.4, 1, 2 * s, 10.8, ("x", a) if a else None)
        b("lower_l", "sol_l", -3.9, -5 - s * .72, -3.9, .8, 2 * s * .72, 7.8, ("x", a) if a else None)
        b("lower_l", "sun", -4.2, -5 - s * .3, -1.7, .8, 2 * s * .3, 3.4, ("x", a) if a else None)
    b("lower_l", "sol_g", -3.6, -5 - 5.4, -s, 1, 10.8, 2 * s)
    b("lower_l", "sol_l", -3.9, -5 - 3.9, -s * .72, .8, 7.8, 2 * s * .72)
    b("lower_l", "sun", -4.2, -5 - 1.7, -s * .3, .8, 3.4, 2 * s * .3)

    # gauntlets, closed round a shaft that runs along z
    p("paw", "sol_n", -1.8, -3.2, -2.2, 3.8, 3.8, 4.4)
    p("paw", "sol_g", -2.1, -1.2, -2.4, 4.4, 1.9, 4.8)
    for i in range(3):
        p("paw", "sol_n", -2, -4.2, -2.2 + i * 1.5, 4, 2, 1.35)
        p("paw", "sol_g", 1.4, -3.6, -2.15 + i * 1.5, 1, 1.7, 1.25)
    p("paw", "sol_n", -2.6, -2.6, 1, 1.8, 1.7, 2)

    # legs: slender, in marble; the knees are winged and the boots have talons
    p("thigh", "sol_n", -2, -9, -2.1, 4.2, 9.6, 4.2)
    p("thigh", "sol_m", -2.5, -7, -2.7, 5.1, 6, 5.4)
    p("thigh", "sol_g", -2.7, -7.6, -2.9, 5.5, 1, 5.8)
    p("thigh", "sol_g", -.5, -6.6, 2.4, 1.1, 5.2, .7)
    p("shin", "sol_n", -1.7, -8.4, -1.8, 3.4, 9, 3.6)
    p("shin", "sol_m", -2.1, -8.4, -2.3, 4.2, 6.8, 4.8)
    p("shin", "sol_md", -.5, -7.6, 2.3, 1, 5.6, .8)
    p("shin", "sol_g", -2, -1.8, .7, 4, 3.8, 2.6)
    p("shin", "sol_l", -1, -1, 3, 2, 2.2, .7)
    p("shin", "sol_g", -2.4, -8.8, -2.6, 4.8, 1.2, 5.4)
    for i, (a, long) in enumerate(((-45, 4.6), (-22.5, 4))):
        p("shin", ("sol_g", "sol_f")[i], 1.9 + i * .3, -.4, .2, .7, long, 1.5, ("x", a, (2, 0, .8)))
    for i in range(3):
        p("shin", ("sol_f", "sol_g", "sol_f")[i], -1.6 + i * 1.1, -4.6 - (i == 1), -3, 1.05, 5, 1.1, ("x", 22.5, (0, 0, -2)))
    p("foot", "sol_m", -2.2, -2.6, -2.6, 4.4, 3.4, 5.6)
    p("foot", "sol_g", -2.4, -2.6, -2.8, 4.8, .9, 6)
    for i in range(3):
        x = -2.35 + i * 1.6
        p("foot", "sol_g", x, -2.6, 2.6, 1.5, 1.9, 3.2)
        p("foot", "sol_gd", x + .25, -2.6, 5.4, 1, 1.2, 1.9)
    p("foot", "sol_gd", -.6, -2.6, -4.4, 1.2, 1.5, 2.2)

    # the lance runs along z, with a ribbon under the guard
    b("lance", "sol_g", -.8, -.8, -23.4, 1.6, 1.6, 46.6)
    for z, d in ((-14, 7), (-1, 7)):
        b("lance", "sol_c", -1, -1, z, 2, 2, d)
        b("lance", "sol_g", -1.25, -1.25, z - .5, 2.5, 2.5, .8)
        b("lance", "sol_g", -1.25, -1.25, z + d - .3, 2.5, 2.5, .8)
    b("lance", "sol_g", -1.7, -1.7, -23.9, 3.4, 3.4, 2.6)
    b("lance", "aqua", -1, -1, -24, 2, 2, 1)
    k.disc("lance", "sol_g", 0, 3.7, 9, 1.1)
    k.disc("lance", "sol_l", 0, 2.9, 10, 1.1)
    k.disc("lance", "sol_g", 0, 2, 11, 1.5)
    b("lance", "sol_m", -1.3, -1.3, 12.4, 2.6, 2.6, 9.4)
    for z in (13.4, 16.4, 19.4):
        b("lance", "sol_l", -1.45, -1.45, z, 2.9, 2.9, 1)
    for i, (z, long) in enumerate(((13, 8.6), (15, 6.4))):
        b("lance", ("sol_c", "sol_w")[i], -.35 + i * .2, -1 - long, z, .5, long, 2)
        b("lance", "sol_g", -.45 + i * .2, -1.8 - long, z, .7, .9, 2)

    # its point: a leaf of pale steel between two horns, with light down its middle
    k.disc("point", "sol_g", 0, 2.7, -1.4, 2.2)
    b("point", "sun", -1.2, -1.2, .4, 2.4, 2.4, 1)
    for i in range(2):
        put = lambda mat, u, v, z, w, h, d: b("point", mat, *((u, v, z, w, h, d) if i == 0 else (v, u, z, h, w, d)))
        put("sol_g", -5, -.7, .4, 10, 1.4, 1.7)
        if i == 0:
            m("point", "sol_g", 3.9, -.6, 1.6, 1.3, 1.2, 3.4, ("y", -22.5))
            m("point", "sol_e", 3.4, -.45, 4.4, 1, .9, 3, ("y", -22.5))
        for z, w, d in ((1.6, 4.4, 6), (7.4, 3.2, 4), (11.2, 2, 3), (14, 1, 2.2)):
            put("sol_e", -w / 2, -.5 + z * .02, z, w, 1 - z * .04, d)
    b("point", "sun", -.7, -.7, 1.4, 1.4, 1.4, 11)
    if fury:
        m("point", "sun", 2.2, -.35, 3, 1, .7, 9, ("y", -22.5))
        for s_ in (0, 45):
            b("point", "sun", -.9, -.9, 13.6, 1.8, 1.8, 2.6, ("z", s_) if s_ else None)

    # the cape in two halves, narrower than his back
    b("cape", "sol_c", -5.8, -13.2, -.9, 11.6, 13.4, .9)
    m("cape", "sol_g", 5.1, -13.2, -1.1, .9, 13.2, 1.3)
    b("cape", "sol_g", -6.2, -.8, -1.4, 12.4, 1.7, 1.9)
    b("cape2", "sol_c", -6.2, -9.6, -.9, 12.4, 9.8, .85)
    m("cape2", "sol_g", 5.5, -9.6, -1.1, .9, 9.8, 1.25)
    b("cape2", "sol_g", -6.4, -10.6, -1.1, 12.8, 1.2, 1.25)
    for i in range(6):
        b("cape2", ("sol_g", "sol_c")[i % 2], -6.2 + i * 2.1, -12.8 - (i % 2) * .8, -.9, 1.9, 2.4 + (i % 2) * .8, .8)
    if look != "stone":
        k.paint("cape", "sol_sign", (-5, -13.4, -1.06), (5, -1.4, -1.06), ("north",))

    # wings: their arm runs along +x and three rows of feathers hang from it, one over the next
    long = 1.12 if fury else 1
    p("wing", "sol_g", -1.8, -1.9, -1.6, 3.6, 3.8, 3.2)
    p("wing", "sol_g", -.6, -1, -1, 13.4, 2, 2)
    p("wing", "sol_gd", 0, .8, -.7, 12, .8, 1.4)
    for i in range(6):
        x, tall, z = .1 + i * 2.05, (11 + i * 1.3) * long, .14 * (i % 3)
        feather(k, "wing", "sol_f", x, tall, -.85 + z)
        p("wing", "sol_g", x + .55, -tall - 1.2, -.8 + z, 1.6, 1.5, .4)
        feather(k, "wing", "sol_g", x, 7 + i * .5, -.1 + z)
        feather(k, "wing", "sol_lf", x, 3.9 + i * .25, .45 + z)
    p("wing2", "sol_g", -1.3, -1.4, -1.2, 2.6, 2.8, 2.4)
    p("wing2", "sol_g", -.6, -.8, -.8, 12.4, 1.6, 1.6)
    for i, (x, tall, a) in enumerate(((-.3, 18.6, 0), (1.6, 20, 0), (3.5, 21, 0), (5.4, 21.6, 0), (7.3, 21.8, 0),
                                      (8.2, 21, 22.5), (10, 19.4, 22.5), (9.2, 17, 45), (10.6, 14.6, 45))):
        tall, z = min(22.4, tall * long), .14 * (i % 3)
        turn = ("z", a, (x + 1.25, 0, 0)) if a else None
        feather(k, "wing2", "sol_f", x, tall, -.85 + z, turn)
        p("wing2", "sol_g", x + .55, -tall - 1.2, -.8 + z, 1.6, 1.5, .4, turn)
        if i < 7:
            feather(k, "wing2", "sol_g", x, 9.4 - i * .4, -.1 + z, turn)
            feather(k, "wing2", "sol_lf", x, 5 - i * .25, .45 + z, turn)
    return k


# ---------------------------------------------------------------- what stands and flies in his court


def sand():
    """The wall of sand: billows that roll over each other. Its body goes on over the edges of the picture, and of its
    crest only the billows themselves are there."""
    where, frames, rng = os.path.join(PACK, "textures", "item", "legendy"), 16, random.Random(1303)
    tones = [_rgb(c) for c in ("7d4f24", "996430", "b57d3f", "cd9950", "e2b468", "f3cf88", "fde7b0")]
    grain = [[rng.uniform(-.5, .5) for _ in range(SIZE)] for _ in range(SIZE)]
    for name, count, low in (("sand", 64, 0), ("crest", 40, 26)):
        # Where a billow is, how large, how far it rolls while the picture goes round, and how far it lies behind.
        puffs = sorted(((rng.uniform(0, SIZE), rng.uniform(low, SIZE), rng.uniform(6, 13), rng.choice((-1, 1)))
                        for _ in range(count)), key=lambda p: p[1])
        strip = Image.new("RGBA", (SIZE, SIZE * frames))
        for f in range(frames):
            out, turn = {}, f / frames
            for i, (px, py, r, way) in enumerate(puffs):
                if name == "sand":
                    py = (py - SIZE * turn) % SIZE
                else:
                    py, r = py + 3 * math.sin(2 * math.pi * (turn + i * .37)), r * (1 + .12 * math.cos(2 * math.pi * (turn + i * .61)))
                px = px + 4 * way * math.sin(2 * math.pi * (turn + i * .23))
                for y in range(math.floor(py - r), math.ceil(py + r) + 1):
                    if name == "crest" and not 0 <= y < SIZE:
                        continue
                    for x in range(math.floor(px - r), math.ceil(px + r) + 1):
                        u, v = (x - px) / r, (y - py) / r
                        d = u * u + v * v
                        ragged = grain[y % SIZE][x % SIZE]
                        if d > 1 + .35 * ragged:
                            continue
                        # A ball lit from above, darker where it goes into the one before it.
                        light = .56 - .46 * v - .16 * u * way - .34 * d * d + .26 * ragged
                        out[x % SIZE, y % SIZE] = light
            for (x, y), light in out.items():
                shade = light + (.10 - .22 * y / SIZE if name == "crest" else -.06)
                strip.putpixel((x, SIZE * f + y), tones[max(0, min(6, int(7 * shade)))] + (255,))
            if name == "sand":
                for y in range(SIZE):
                    for x in range(SIZE):
                        if (x, y) not in out:
                            strip.putpixel((x, SIZE * f + y), tones[1 if grain[y][x] > 0 else 0] + (255,))
        file = os.path.join(where, "r_sol_%s.png" % name)
        strip.save(file)
        with open(file + ".mcmeta", "w") as out:
            json.dump({"animation": {"frametime": 2, "width": SIZE, "height": SIZE}}, out)


def ray():
    """The great ray: white in its heart, gold towards its edges, and light runs along it."""
    where, wide, frames = os.path.join(PACK, "textures", "item", "legendy"), 32, 4
    strip, rng = Image.new("RGBA", (wide, wide * frames)), random.Random(1304)
    run = noise(rng, SIZE, 8)
    for f in range(frames):
        for y in range(wide):
            for x in range(wide):
                off = abs(x - 15.5) / 16 + .16 * (run(2 * x, (2 * y + 16 * f) % SIZE) - .5)
                if off > .92:
                    continue
                c = _rgb("ffffff") if off < .34 else _rgb("fff3b0") if off < .5 else _rgb("ffcf4a") if off < .7 else _rgb("ff9a1e")
                strip.putpixel((x, wide * f + y), c + (255,))
    file = os.path.join(where, "r_sol_ray.png")
    strip.save(file)
    with open(file + ".mcmeta", "w") as out:
        json.dump({"animation": {"frametime": 1, "width": wide, "height": wide}}, out)


def props():
    """What stands and flies in his court. The plugin gives each its size (LancerProps)."""
    k = Giant(1)
    b, m = k.b, k.m
    y = FOOT

    # What a mirror stands on, and the mirror: its foot is a stalk of papyrus, and it is held by the horns of a cow.
    k.bone("foot", None, 0, 0, 0)
    b("foot", "sol_s", -8, y, -8, 16, 2.4, 16)
    b("foot", "sol_s", -6.2, y + 2.4, -6.2, 12.4, 2.4, 12.4)
    b("foot", "sol_g", -5.4, y + 4.6, -5.4, 10.8, 1, 10.8)
    b("foot", "sol_l", -4.4, y + 5.4, -4.4, 8.8, 1.4, 8.8)
    b("foot", "sol_g", -3, y + 6.6, -3, 6, 1.2, 6)
    for name in ("mirror", "mirror_lit"):
        k.bone(name, None, 0, 0, 0)
        b(name, "sol_l", -1.7, y + 7, -1.7, 3.4, 9, 3.4)
        for i, w in enumerate((5, 7, 9)):
            b(name, ("sol_g", "sol_l", "sol_g")[i], -w / 2, y + 12.6 + i * 1.5, -2 - i * .3, w, 1.5, 4 + i * .6)
        b(name, "sol_g", -2.2, y + 8.4, -2.2, 4.4, 1, 4.4)
        mid = 7.6
        long = 2 * 12.8 * math.tan(math.pi / 16)
        for i in range(-2, 3):
            turn = ("z", i * 22.5, (0, mid, 0)) if i else None
            for s in (-1, 1):
                b(name, "sol_g", -long / 2, mid + s * 12 - 1, -1.3, long, 2, 2.6, turn)
                if abs(i) < 2:
                    b(name, "sol_g", s * 12 - 1, mid - long / 2, -1.3, 2, long, 2.6, turn)
        k.bow(name, "sol_m", 3.4, y + 17, 0, ((22.5, 6, 2.2, 0), (45, 5.4, 2, 0), (67.5, 5, 1.6, 0), (90, 4, 1.2, 0)))
        for z, side in ((.5, "south"), (-.5, "north")):
            k.paint(name, "sol_" + name, (-11.6, mid - 11.6, z), (11.6, mid + 11.6, z), (side,))
        if name == "mirror_lit":
            k.painted = [(bone, {**e, **({"shade": False, "light_emission": 15} if bone == name else {})}) for bone, e in k.painted]

    # One of the hoops of light that go round him while nothing can hurt him.
    k.bone("hoop", None, 0, 0, 0)
    ring(k, "hoop", "sol_g", 21, 2.4, -.7, 1.4)
    ring(k, "hoop", "sun", 21, .9, -.95, 1.9)
    for i in range(-2, 3):
        turn = ("z", i * 22.5, (0, 0, 0)) if i else None
        for s in (-1, 1):
            b("hoop", "aqua" if i % 2 else "sun", -.9, s * 21 - .9, -1.2, 1.8, 1.8, 2.4, turn)

    # A feather of light, its quill down: it falls like a javelin.
    k.bone("feather", None, 0, 0, 0)
    b("feather", "sol_g", -.7, -20, -.7, 1.4, 40, 1.4)
    for i, (at, w) in enumerate(((-9, 3.4), (-4, 5.4), (1, 6.8), (6, 7), (11, 6), (16, 4))):
        b("feather", "sol_ff", -w, at, -.3, 2 * w, 5.4, .6)
        b("feather", "sol_ff", -.3, at + .8, -w * .6, .6, 5, 1.2 * w)
    b("feather", "sun", -1.1, -22, -1.1, 2.2, 5, 2.2)
    k.write("court", table=False)

    # The wall of sand: three sheets that lean over each other, so that it has a depth, and its crest.
    sheets = []
    for z, low, high, a in ((5, -16, 9, -22.5), (0, -16, 16, 0), (-5, -16, 9, 22.5)):
        e = plane("sand", -8, low, z, 16, min(16, high - low), 0, None, (0, 0, 16, 16))
        if a:
            e["rotation"] = {"origin": [8, low + 8, z + 8], "axis": "x", "angle": a}
        sheets.append(e)
        if a == 0:
            sheets.append(plane("sand", -8, 0, z, 16, 8, 0, None, (0, 8, 16, 16)))
            sheets.append(plane("crest", -8, 8, z, 16, 16, 0))
        else:
            e = plane("crest", -8, low + 16, z, 16, 12, 0, None, (0, 4, 16, 16))
            e["rotation"] = {"origin": [8, low + 8, z + 8], "axis": "x", "angle": a}
            sheets.append(e)
    picture("court_sand", {t: "mchosting:item/legendy/r_sol_" + t for t in ("sand", "crest")}, sheets)

    # The great ray, three blocks long: sheets through its middle, so that it is round from everywhere. The game lights
    # them from above, so whatever looks down is left out.
    def sheet(turn):
        return {**plane("t", -8, 0, -24, 16, 0, 48, turn), "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#t"}}}
    picture("court_ray", {"t": "mchosting:item/legendy/r_sol_ray"},
            [sheet(None), sheet(("z", 45)), sheet(("z", -45)), {**plane("t", 0, -8, -24, 0, 16, 48), "faces": {
                side: {"uv": [0, 0, 16, 16], "texture": "#t", "rotation": 90} for side in ("east", "west")}}])

    blocks("court_obelisk", stone, STUMP + 1, TALL, 1, 3)
    blocks("court_drum", lambda x, h, z: stone(x, h + 3, z), 1, 3, 1)


# How high an obelisk is and what is left of it; the same numbers as in CourtLair, like the blocks it is made of.
TALL, STUMP = 16, 2


def stone(dx, h, dz):
    """CourtLair.stone: the picture on a block of an obelisk over its foot, or None."""
    if max(abs(dx), abs(dz)) > 1:
        return None
    if h >= TALL - 1:
        return None if h == TALL and (dx or dz) else "gold_block"
    return "chiseled_sandstone" if abs(dx) + abs(dz) == 1 and h % 3 == 1 else "polished_granite"


def build():
    skins(SKINS, 1300)
    pictures()
    sand()
    ray()
    for look in ("fury", "stone"):
        k = draw(look)
        if look == "stone":
            # His lance is of gold also as long as he is of stone.
            for bone in ("lance", "point"):
                k.boxes.pop(bone)
        k.write(KEY + "_" + look)
        os.remove(os.path.join(legendy_rigs.TABLES, "%s_%s.txt" % (KEY, look)))
    draw(None).write(KEY)
    props()


if __name__ == "__main__":
    build()
