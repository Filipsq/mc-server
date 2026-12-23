"""Shapes of the titan's hammer (Terron): broken ground, molten gold, stone and dust. See `legendy_attacks.py`."""

import math
import random

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

from legendy_attack_kit import (TURN, UPRIGHT, blur, cracks, facing, fbm, flat, grid, noise, over, paint, pen, puff,
                                shining, soft, star, swath, swept, face)

GOLD = ((0, 120, 48, 8, 0), (.12, 142, 58, 10, .5), (.32, 214, 98, 18, .92), (.52, 255, 150, 34, 1),
        (.7, 255, 196, 70, 1), (.86, 255, 232, 140, 1), (1, 255, 252, 226, 1))
DUST = ((0, 96, 80, 62, 0), (.2, 110, 92, 70, .35), (.5, 150, 128, 100, .62), (.8, 188, 166, 134, .8),
        (1, 222, 204, 172, .9))


def tytan_rysy():
    """The broken ground itself: dark cracks, wider than the glow that shines out of them."""
    line = cracks(192, width=2.1)
    out = np.zeros((192, 192, 4))
    out[..., :3] = np.array([24, 17, 12]) / 255
    out[..., 3] = np.round(np.clip(line, 0, 1) * 4) / 4 * .92
    return out


def tytan_zar(phase=0.0):
    """Molten gold in the cracks; it pulses outwards."""
    n = 192
    u, v = grid(n)
    r = np.hypot(u, v)
    core = cracks(n, width=.95)
    glow = blur(cracks(n, width=1.5), 3.2)
    pulse = .76 + .24 * np.sin(phase - 7 * r)
    away = 1 - .42 * np.clip(r, 0, 1)
    heat = np.maximum(core * (.62 + .38 * pulse) * away, glow * .62 * pulse * away)
    return paint(heat * soft(.99 - r, 0, .16), GOLD, 12)


# Runes as strokes in a 0..1 cell, y down: straight cuts only, the way they are carved in stone.
RUNES = (((.3, 0, .3, 1), (.3, .1, .8, .38), (.3, .62, .8, .38)), ((.5, 0, .5, 1), (.5, 0, .15, .3), (.5, 0, .85, .3)),
         ((.2, 0, .2, 1), (.8, 0, .8, 1), (.2, .32, .8, .66)), ((.5, 0, .85, .32), (.85, .32, .25, .95), (.5, 0, .15, .32), (.15, .32, .75, .95)),
         ((.3, 0, .3, 1), (.3, 0, .75, .25), (.75, .25, .3, .5), (.3, .5, .8, 1)), ((.2, .0, .8, .5), (.8, .5, .2, 1), (.8, 0, .2, .5), (.2, .5, .8, 1)),
         ((.25, 0, .25, 1), (.25, .5, .75, .1), (.25, .5, .75, .9)), ((.5, 0, .5, 1), (.15, .25, .5, .5), (.85, .25, .5, .5)))


def tytan_pieczec():
    """The titan's seal: a ring of carved runes around a hammer, pressed into the ground by the blow."""
    def draw(d, at, unit):
        for radius, width in ((.95, .034), (.64, .026)):
            x0, y0 = at(-radius, -radius)
            x1, y1 = at(radius, radius)
            d.ellipse([x0, y0, x1, y1], outline=255, width=int(width * unit))
        for k in range(16):  # notches between the rings
            a = 2 * math.pi * k / 16
            if k % 2 == 0:
                d.line([at(math.cos(a) * .66, math.sin(a) * .66), at(math.cos(a) * .72, math.sin(a) * .72)], fill=200, width=int(.03 * unit))
        for k in range(8):
            a = 2 * math.pi * (k + .5) / 8
            size = .22
            for x0, y0, x1, y1 in RUNES[k]:
                ends = []
                for x, y in ((x0, y0), (x1, y1)):
                    out, side = .905 - y * size, (x - .5) * size
                    ends.append(at(math.sin(a) * out + math.cos(a) * side, -math.cos(a) * out + math.sin(a) * side))
                d.line(ends, fill=255, width=int(.036 * unit))
        # The hammer in the middle, head forward.
        d.polygon([at(-.40, -.44), at(.40, -.44), at(.46, -.37), at(.46, -.13), at(.40, -.06), at(-.40, -.06), at(-.46, -.13), at(-.46, -.37)], outline=255, width=int(.04 * unit))
        d.line([at(-.16, -.44), at(-.16, -.06)], fill=230, width=int(.03 * unit))
        d.line([at(.16, -.44), at(.16, -.06)], fill=230, width=int(.03 * unit))
        d.rectangle([*at(-.07, -.06), *at(.07, .46)], outline=255, width=int(.034 * unit))
        d.polygon([at(0, -.33), at(.08, -.25), at(0, -.17), at(-.08, -.25)], fill=255)
    line = pen(160, draw)
    glow = np.asarray(Image.fromarray((line * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(2.5))) / 255
    return paint(np.maximum(line * .9, glow * .5), GOLD)


def tytan_fala():
    """A shock ring: a bright broken edge with dust thrown up behind it."""
    n = 128
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / (2 * math.pi)) % 1
    rough = np.random.default_rng(8).random(48)
    chip = rough[(a * 48).astype(int) % 48]
    outer = .95 - .05 * chip
    edge = ((r < outer) & (r > outer - .055 - .03 * chip)).astype(float) * (.7 + .3 * chip)
    body = soft(r, .5, .92) * (r < outer) * (.35 + .65 * fbm((n, n), (10, 10), 21))
    dust = paint(np.where(body > .22, body, 0), DUST, 6)
    dust[..., 3] *= .75
    return over(paint(edge, GOLD), dust)


def tytan_szczelina():
    """A long crack that runs away from the blow: dark stone lips, molten gold inside. The near end is at the bottom."""
    w, h, scale = 64, 256, 4
    rng = random.Random(31)

    def run(d, x, y, angle, length, wide, fill, depth):
        way = 0
        while way < length:
            step = rng.uniform(.05, .1)
            angle += rng.uniform(-.9, .9) - angle * .45
            nx, ny = x + math.sin(angle) * step * 1.4, y - math.cos(angle) * step
            thin = wide * (1 - .55 * min(1, (1 - ny) / 2)) * (1 - .6 * way / length if depth else 1)
            px = lambda a, b: ((a + 1) / 2 * w * scale, (b + 1) / 2 * h * scale)
            d.line([px(x, y), px(nx, ny)], fill=fill, width=max(1, int(thin * w * scale)))
            q = thin * w * scale / 2
            cx, cy = px(nx, ny)
            d.ellipse([cx - q, cy - q, cx + q, cy + q], fill=fill)
            if depth < 1 and rng.random() < .42:
                run(d, nx, ny, rng.choice((-1, 1)) * rng.uniform(.7, 1.2), rng.uniform(.12, .3), wide * .55, fill, depth + 1)
            x, y, way = nx, ny, way + step
            if abs(y) > .985 and way > .3 or abs(x) > .95:
                return

    def lines(wide):
        nonlocal rng
        rng = random.Random(31)
        big = Image.new("L", (w * scale, h * scale), 0)
        d = ImageDraw.Draw(big)
        run(d, 0, .97, 0, 1.93, wide, 255, 0)
        run(d, .12, .9, .3, 1.2, wide * .6, 255, 0)
        run(d, -.12, .9, -.3, .9, wide * .6, 255, 0)
        return np.asarray(big.resize((w, h), Image.BOX)).astype(float) / 255

    dark, core = lines(.24), lines(.1)
    along = np.linspace(1, 0, h)[:, None]  # 0 at the near end
    out = np.zeros((h, w, 4))
    out[..., :3] = np.array([24, 17, 12]) / 255
    out[..., 3] = np.round(dark * 4) / 4 * .92
    heat = np.maximum(core * (.98 - .34 * along), blur(lines(.16), 2.2) * .55)
    return over(paint(heat, GOLD, 12), out)


def tytan_iskry():
    """Sparks and slivers of light thrown up in a fan by a blow; the bottom of the picture is the ground."""
    n = 96
    rng = random.Random(11)
    u, v = grid(n)
    heat = np.zeros((n, n))
    for k in range(34):
        lean = rng.gauss(0, .48)
        c, s = math.sin(lean), math.cos(lean)
        near = rng.uniform(.02, .42)
        far = near + rng.uniform(.4, 1.35) * (1 - .3 * abs(lean))
        wide = rng.uniform(.02, .05)
        x, y = u - rng.uniform(-.14, .14), 1 - v
        along, across = x * c + y * s, np.abs(-x * s + y * c)
        t = (along - near) / (far - near)
        half = wide * np.clip(np.minimum(t * 5, (1 - t) * 1.25), 0, 1)
        heat = np.maximum(heat, np.where((t > 0) & (t < 1) & (across < half), 1.02 - .62 * t, 0))
    for k in range(30):  # square bits still flying
        lean, away = rng.gauss(0, .55), rng.uniform(.75, 1.85)
        x, y = math.sin(lean) * away * .85, 1 - math.cos(lean) * away
        r = rng.uniform(.014, .036)
        heat = np.maximum(heat, np.where((np.abs(u - x) < r) & (np.abs(v - y) < r), rng.uniform(.45, .95), 0))
    return paint(heat, GOLD, 10)


def tytan_zamach():
    """The way a heavy hammer went: a broad band of torn air and dust between two golden edges, thinning out behind."""
    n = 192
    u, v, r, t = swept(n, 172)
    alive = (t >= 0) & (t < 1)
    outer = .97 - .03 * noise((n, n), (13, 13), 5)
    inner = .46 + .26 * np.clip(t, 0, 1) ** .8
    across = (r - inner) / np.maximum(outer - inner, 1e-3)
    inside = alive & (across > 0) & (across < 1)
    lanes = np.random.default_rng(3).random(22)[np.clip((across * 22).astype(int), 0, 21)]
    torn = fbm((n, n), (11, 11), 31)
    age = np.clip(1 - t, 0, 1)
    body = np.where(inside, age ** .55 * (.42 + .58 * lanes) - .62 * torn * np.clip(t * 1.25, 0, 1) + .1, 0)
    out = paint(np.where(body > .24, body, 0), DUST, 7)
    out[..., 3] *= .9
    rims = np.maximum(soft(.075 - np.abs(across - .95), 0, .05), soft(.05 - np.abs(across - .05), 0, .04) * .7)
    rims = np.maximum(rims, soft(.022 - np.abs(across - .74), 0, .016) * .62)
    gold = np.where(inside, rims * age ** .8 * (.72 + .5 * lanes), 0)
    head = np.where(inside, soft(.1 - t, 0, .1) * .95, 0)  # the front of the hammer pushes glowing air
    rng = random.Random(4)
    bits = np.zeros((n, n))
    for k in range(34):  # gravel thrown out of the band
        a, away = math.radians(rng.uniform(6, 160)), rng.uniform(.5, .99)
        x, y, size = -math.sin(a) * away, -math.cos(a) * away, rng.uniform(.008, .02)
        bits = np.maximum(bits, np.where((np.abs(u - x) < size) & (np.abs(v - y) < size), rng.uniform(.5, .9), 0))
    return over(paint(np.maximum(np.maximum(gold, head), bits), GOLD, 10), out)


STONE = 32  # side of the stone picture; colours sit in fixed patches of it


def stone_picture():
    """Patches of rough stone in four greys, moss, haft-brown and glowing gold, for the boxes of the rock models."""
    rng = np.random.default_rng(2)
    out = np.zeros((STONE, STONE, 4))
    patches = {
        (0, 0): (112, 106, 98), (1, 0): (142, 136, 126), (2, 0): (86, 80, 74), (3, 0): (170, 163, 150),
        (0, 1): (104, 124, 66), (1, 1): (62, 57, 53), (2, 1): (255, 206, 92), (3, 1): (255, 244, 190),
        (0, 2): (128, 116, 98), (1, 2): (98, 92, 86), (2, 2): (156, 148, 136), (3, 2): (120, 114, 108),
        (0, 3): (74, 69, 64), (1, 3): (134, 128, 120), (2, 3): (90, 84, 78), (3, 3): (148, 140, 128),
    }
    for (px, py), color in patches.items():
        for y in range(8):
            for x in range(8):
                glow = (px, py) in ((2, 1), (3, 1))
                shade = 1 if glow else 1 + rng.choice([-.14, -.07, 0, 0, .06, .12])
                out[py * 8 + y, px * 8 + x] = (*[min(1, c / 255 * shade) for c in color], 1)
    return out


def stone(frm, to, patch, turn=None, glow=False):
    """A box of stone; `patch` is a cell of the stone picture."""
    px, py = patch
    faces = {}
    for side in ("north", "south", "east", "west", "up", "down"):
        a, b = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}[side]
        w, h = min(3.9, (to[a] - frm[a]) / 4 + .5), min(3.9, (to[b] - frm[b]) / 4 + .5)
        u, v = px * 4 + .05, py * 4 + .05
        faces[side] = face("s", (u, v, u + w, v + h))
    element = {"from": list(frm), "to": list(to), "faces": faces}
    if glow:
        element["light_emission"] = 15
        element["shade"] = False
    if turn:
        element["rotation"] = {"axis": turn[0], "angle": turn[1], "origin": [8, 8, 8]}
    return element


def boulder():
    """A lump torn out of the ground with a seam of gold in it."""
    return [
        stone((3, 4, 4), (13, 12, 12), (0, 0)), stone((4.5, 2, 5), (11.5, 4, 11), (2, 0)), stone((4, 12, 5), (10.5, 14, 11), (1, 0)),
        stone((1, 5.5, 5.5), (3, 10.5, 10.5), (2, 2)), stone((13, 5, 5), (15, 10, 9.5), (1, 3)), stone((5.5, 5.5, 2), (11.5, 11, 4), (3, 3)),
        stone((4.5, 5, 12), (10, 10, 14), (2, 3)), stone((5, 14, 6), (9, 15, 10), (0, 1)), stone((3.8, 11.9, 4.6), (6, 12.6, 9), (0, 1)),
        stone((2.8, 8, 7), (13.2, 8.8, 7.8), (2, 1), glow=True), stone((7.5, 3.8, 3.8), (8.3, 12.2, 12.2), (2, 1), glow=True),
        stone((10, 1.9, 7), (10.7, 9, 12.2), (2, 1), glow=True),
    ]


def chip():
    """A splinter of stone for debris."""
    return [stone((5, 6, 5.5), (11, 10, 10.5), (1, 0)), stone((6, 10, 6.5), (9.5, 11.5, 9.5), (3, 0)), stone((6.5, 4.5, 6), (10, 6, 9.5), (2, 0)),
            stone((3.8, 6.8, 6.6), (5, 9, 9.4), (0, 2))]


def fang():
    """A pillar of rock that bursts out of the ground: broad root, leaning steps, a sharp tip, gold in the cracks."""
    parts = []
    steps = ((8, 12, 5.2, 0, 0, (0, 0)), (11, 16, 4.3, .5, .3, (1, 0)), (15, 20.5, 3.4, 1.0, .2, (2, 2)), (19.5, 24.5, 2.4, 1.3, .6, (3, 3)), (23.5, 27.5, 1.4, 1.5, .8, (1, 0)), (27, 30, .7, 1.6, .9, (3, 0)))
    for y0, y1, half, dx, dz, patch in steps:
        parts.append(stone((8 - half + dx, y0, 8 - half * .85 + dz), (8 + half + dx, y1, 8 + half * .85 + dz), patch))
    parts += [
        stone((2.2, 8, 6), (4.6, 13, 10), (2, 0)), stone((11.6, 8, 5), (14.2, 14.5, 9), (2, 3)), stone((6, 8, 11), (10.5, 12.5, 13.6), (3, 2)),
        stone((5, 8, 2.4), (9, 11.5, 4.4), (1, 3)), stone((3.4, 12, 6.4), (5.6, 13.2, 9.4), (0, 1)),
        stone((7.6, 9, 4.05), (8.4, 15.6, 4.6), (2, 1), glow=True), stone((9.1, 15, 4.4), (9.8, 21, 5.6), (2, 1), glow=True),
        stone((4.6, 12, 7.4), (5.4, 18, 8.2), (2, 1), glow=True), stone((11.9, 9, 9.2), (12.6, 16, 10), (2, 1), glow=True),
    ]
    return parts


PICTURES = {
    "tytan_zamach": (tytan_zamach, 1, 0),
    "tytan_rysy": (tytan_rysy, 1, 0),
    "tytan_zar": (lambda p: tytan_zar(p * TURN), 4, 3),
    "tytan_pieczec": (tytan_pieczec, 1, 0),
    "tytan_fala": (tytan_fala, 1, 0),
    "tytan_szczelina": (tytan_szczelina, 1, 0),
    "tytan_blysk": (lambda: star(GOLD, 3), 1, 0),
    "tytan_pyl": (lambda: puff(48, 4, DUST), 1, 0),
    "tytan_iskry": (tytan_iskry, 1, 0),
    "tytan_kamien": (stone_picture, 1, 0),
}


def models():
    made = {name: ({"t": name}, flat("t")) for name in ("tytan_rysy", "tytan_zar", "tytan_szczelina", "tytan_pieczec", "tytan_fala")}
    made["tytan_zamach"] = ({"t": "tytan_zamach"}, swath("t"))
    made["tytan_pyl"] = ({"t": "tytan_pyl"}, facing("t"))
    made["tytan_blysk"] = ({"t": "tytan_blysk"}, shining("t"), UPRIGHT)
    made["tytan_iskry"] = ({"t": "tytan_iskry"}, shining("t", 8), UPRIGHT)
    made["tytan_glaz"] = ({"s": "tytan_kamien"}, boulder())
    made["tytan_odlamek"] = ({"s": "tytan_kamien"}, chip())
    made["tytan_kiel"] = ({"s": "tytan_kamien"}, fang())
    return made
