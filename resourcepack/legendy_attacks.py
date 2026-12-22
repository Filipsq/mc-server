"""Shapes that belong to one weapon only: the titan's hammer (Terron) and the phoenix blade (Ignar).

`legendy_fx.py` draws white shapes every weapon shares and tints. A weapon with its own attacks (list `_wlasne` in
`efekty.yml`) gets shapes of its own here, already in colour (`tint: none`): trails, cracks, stone and dust for the
hammer; feathers, flames, wings and a whole phoenix for the blade. Names start with the weapon's theme (`tytan_`,
`feniks_`). `reka_<weapon>` is the weapon itself, held by the end of its handle: the model that strikes in the player's
hands. `bron_<weapon>` is a glowing double that swings next to a weapon which stays in the hand.

The rules of `legendy_fx.py` hold: one block large, centred on the model origin, four fade steps (`name`, `name_1` ..
`name_3`), flat shapes lie on the ground with the top of the picture pointing forward. Shapes that stand on the
ground (flames, pillars, sparks) rise from the origin and turn to the viewer (`face: upright`). Wings are hinged at the origin and reach out to the side.

`build(g)` writes the shapes; `python3 legendy_attacks.py sheet out.png` draws the pictures. Run it after
`legendy_weapons.build`, which makes the weapons the doubles are copied from.
"""

import json
import math
import os
import random
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

import legendy_weapons

FADES = (1.0, .68, .42, .2)
ROOT = os.path.dirname(os.path.abspath(__file__))
PACK = os.path.join(ROOT, "pack", "assets", "mchosting")
DOUBLES = ("ignar",)  # the hammer needs none: the one in the player's hands strikes (see `in_hands`)

# Colour ramps: (heat, red, green, blue, alpha), from the faint outer edge to the hot core.
FIRE = ((0, 120, 14, 8, 0), (.12, 150, 22, 10, .55), (.3, 214, 52, 14, .9), (.5, 255, 112, 22, 1),
        (.7, 255, 176, 44, 1), (.86, 255, 226, 110, 1), (1, 255, 252, 224, 1))
GOLD = ((0, 120, 48, 8, 0), (.12, 142, 58, 10, .5), (.32, 214, 98, 18, .92), (.52, 255, 150, 34, 1),
        (.7, 255, 196, 70, 1), (.86, 255, 232, 140, 1), (1, 255, 252, 226, 1))
DUST = ((0, 96, 80, 62, 0), (.2, 110, 92, 70, .35), (.5, 150, 128, 100, .62), (.8, 188, 166, 134, .8),
        (1, 222, 204, 172, .9))
SMOKE = ((0, 30, 18, 18, 0), (.25, 44, 26, 24, .4), (.6, 78, 44, 36, .62), (.85, 150, 66, 36, .7), (1, 232, 120, 48, .8))


# ---------------------------------------------------------------- drawing

def grid(n):
    axis = (np.arange(n) + .5) / n * 2 - 1
    u, v = np.meshgrid(axis, axis)
    return u, v


def soft(x, lo, hi):
    return np.clip((x - lo) / (hi - lo), 0, 1)


def paint(heat, ramp, levels=9):
    """Heat 0..1 to colour; a few flat bands instead of a smooth glow keep the hand-drawn look of the game."""
    h = np.round(np.clip(heat, 0, 1) * levels) / levels
    at = [stop[0] for stop in ramp]
    out = np.stack([np.interp(h, at, [stop[i] for stop in ramp]) for i in range(1, 5)], axis=-1)
    out[..., :3] /= 255
    out[..., 3] = np.where(h <= 0, 0, out[..., 3])
    return out


def over(top, bottom):
    a = top[..., 3:4]
    b = bottom[..., 3:4] * (1 - a)
    alpha = a + b
    rgb = (top[..., :3] * a + bottom[..., :3] * b) / np.maximum(alpha, 1e-6)
    return np.concatenate([rgb, alpha], axis=-1)


def noise(shape, cells, seed, scroll=0.0):
    """Smooth value noise that repeats; `scroll` 0..1 moves it once around downwards, so frames loop."""
    rng = np.random.default_rng(seed)
    cy, cx = cells
    table = rng.random((cy, cx))
    h, w = shape
    y = (np.arange(h) / h + scroll) * cy
    x = np.arange(w) / w * cx
    y0, x0 = np.floor(y).astype(int), np.floor(x).astype(int)
    fy, fx = (y - y0)[:, None], (x - x0)[None, :]
    fy, fx = fy * fy * (3 - 2 * fy), fx * fx * (3 - 2 * fx)
    at = lambda a, b: table[(y0 + a) % cy][:, (x0 + b) % cx]
    return (at(0, 0) * (1 - fy) + at(1, 0) * fy) * (1 - fx) + (at(0, 1) * (1 - fy) + at(1, 1) * fy) * fx


def fbm(shape, cells, seed, scroll=0.0):
    a = noise(shape, cells, seed, scroll)
    b = noise(shape, (cells[0] * 2, cells[1] * 2), seed + 1, scroll)
    c = noise(shape, (cells[0] * 4, cells[1] * 4), seed + 2, scroll)
    return a * .55 + b * .3 + c * .15


def blur(heat, radius):
    """A soft halo around line work; `heat` is 0..1."""
    return np.asarray(Image.fromarray((np.clip(heat, 0, 1) * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(radius))) / 255


def swept(n, length):
    """Polar coordinates of a swing seen from above: `r`, and 0 at the weapon (top of the picture) to 1 at the end of
    the trail, `length` degrees behind it on the left, the way a swing from left to right leaves it."""
    u, v = grid(n)
    behind = np.degrees(np.arctan2(-u, -v)) % 360
    return u, v, np.hypot(u, v), behind / length


def pen(n, draw, scale=4):
    """Line drawings in 0..1, drawn larger and scaled down so thin lines stay clean."""
    big = Image.new("L", (n * scale, n * scale), 0)
    draw(ImageDraw.Draw(big), lambda x, y: ((x + 1) / 2 * n * scale, (y + 1) / 2 * n * scale), n * scale / 2)
    return np.asarray(big.resize((n, n), Image.BOX)).astype(float) / 255


# ---------------------------------------------------------------- the titan's hammer

def cracks(n, seed=12, width=1.0, reach=.96, cells=(5, 9, 12, 15)):
    """Broken ground: a net of cracks, wide around the blow and thinning out until single cracks run on alone."""
    u, v = grid(n)
    r = np.hypot(u, v)
    rng = np.random.default_rng(seed)
    points = [(0.0, 0.0)] if not cells[0] else []
    for ring, count in enumerate(cells):
        away = (.17, .42, .68, .93)[ring] * reach
        turn = rng.random() * 6.3
        for k in range(count):
            a = turn + 2 * math.pi * (k + rng.uniform(-.3, .3)) / count
            points.append((math.cos(a) * away * rng.uniform(.84, 1.12), math.sin(a) * away * rng.uniform(.84, 1.12)))
    wobble = .035
    x = u + wobble * (fbm((n, n), (12, 12), seed + 1) * 2 - 1)
    y = v + wobble * (fbm((n, n), (12, 12), seed + 2) * 2 - 1)
    far = np.stack([np.hypot(x - px, y - py) for px, py in points])
    order = np.sort(far, axis=0)[:2]
    owner = np.argsort(far, axis=0)[:2]
    # Every border between two pieces keeps its own strength, so the net breaks up into single cracks outside.
    pair = (np.minimum(*owner) * 131 + np.maximum(*owner) * 17) % 97
    strength = np.random.default_rng(seed + 3).random(97)[pair]
    alive = strength > soft(r, .3 * reach, .92 * reach) * .92
    wide = width * (.05 * (1 - .72 * np.clip(r / reach, 0, 1)) + .004)
    line = soft(wide - (order[1] - order[0]), 0, .018) * alive * soft(reach - r, 0, .06)
    return line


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


def star(ramp, seed, points=8, n=96):
    """The flash of a hit: uneven rays around a white heart."""
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / (2 * math.pi)) % 1
    rng = np.random.default_rng(seed)
    heat = np.zeros((n, n))
    for k in range(points * 2):
        middle = (k + rng.uniform(-.22, .22)) / (points * 2)
        tall = (rng.uniform(.8, 1) if k % 2 == 0 else rng.uniform(.4, .62))
        wide = rng.uniform(.05, .075) if k % 2 == 0 else rng.uniform(.035, .055)
        off = np.abs((a - middle + .5) % 1 - .5) * 2 * math.pi * r
        s = r / tall
        heat = np.maximum(heat, np.where((s < 1) & (off < wide * np.clip(1 - s, 0, 1)), 1.06 - .72 * s, 0))
    heat = np.maximum(heat, np.clip(1.25 - r / .3, 0, 1))
    return paint(heat, ramp, 9)


def puff(n, seed, ramp, lobes=9):
    """A cloud of round lumps lit from above, for sprites that face the viewer."""
    u, v = grid(n)
    rng = random.Random(seed)
    heat = np.zeros((n, n))
    for k in range(lobes):
        angle, away = rng.uniform(0, 2 * math.pi), rng.uniform(.1, .56)
        x, y, size = math.cos(angle) * away, math.sin(angle) * away * .8 + .05, rng.uniform(.26, .42)
        d = np.hypot(u - x, v - y)
        lit = .62 + .38 * np.clip(((y - v) * .8 + (x - u) * .3) / size, -1, 1)
        heat = np.maximum(heat, np.where(d < size, lit, 0))
    grain = fbm((n, n), (8, 8), seed + 40)
    heat = np.where(heat > 0, np.clip(heat - .35 * soft(grain, .45, .8), .12, 1), 0)
    return paint(heat, ramp, 6)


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


# ---------------------------------------------------------------- the phoenix

def feather_fan(n, reach, centre, feathers, longest, sweep, seed, phase=0.0):
    """Heat of a fan of burning feathers whose roots sit on an arc and whose tips trail inwards."""
    u, v = grid(n)
    d, phi = np.hypot(u, v - centre), np.arctan2(u, centre - v)
    half = math.asin(min(1, .98 / reach))
    depth = reach - d
    lean = phi + sweep * np.maximum(depth, 0) ** 1.3  # tips lag behind the cut
    rng = np.random.default_rng(seed)
    heat = np.zeros((n, n))
    for k in range(feathers):
        middle = (k + .5) / feathers * 2 - 1
        length = longest * (.45 + .55 * math.cos(middle * 1.35)) * rng.uniform(.82, 1.12)
        s = np.clip(depth / length, 0, 1)
        width = half / feathers * 1.25 * np.clip(1 - s, 0, 1) ** .55
        across = np.abs(lean - middle * half * .94)
        inside = (depth > 0) & (depth < length) & (across < width)
        rib = soft(width * .3 - across, 0, width * .3 + 1e-6)
        own = np.where(inside, (1 - s) ** .8 * .72 + .2 * rib * (1 - s), 0)
        heat = np.maximum(heat, own)
    flicker = noise((n, n), (8, 8), seed + 5, phase)
    heat = np.where(heat > 0, np.clip(heat + .22 * (flicker - .5), .06, 1), 0)
    rim = (depth >= 0) & (depth < .05) & (np.abs(phi) < half)
    return np.where(rim, 1, heat), depth, phi, half


def feniks_ciecie(phase=0.0):
    """The cut of the phoenix blade: a white-hot edge that trails a wing of burning feathers."""
    heat, depth, phi, half = feather_fan(128, 1.25, .35, 13, 1.02, .34, 9, phase)
    fade = soft(half - np.abs(phi), 0, .16)
    return paint(heat * fade, FIRE)


def feniks_smuga(phase=0.0):
    """The way the phoenix blade went: a white-hot edge that sheds burning feathers and thins out behind."""
    n = 192
    u, v, r, t = swept(n, 160)
    alive = (t >= 0) & (t < 1)
    age = np.clip(1 - t, 0, 1)
    rng = np.random.default_rng(15)
    heat = np.zeros((n, n))
    count = 15
    for k in range(count):  # feathers rooted on the edge, their tips lag behind and point inwards
        root = (k + .1) / count
        length = (.24 + .4 * (1 - root) ** .6) * rng.uniform(.85, 1.15)
        s = np.clip((.95 - r) / length, 0, 1)
        lag = root + .2 * s ** 1.25
        wide = .05 * (1 - s) ** .5
        off = np.abs(t - lag)
        inside = alive & (r < .95) & (r > .95 - length) & (off < wide)
        rib = soft(wide * .3 - off, 0, wide * .25 + 1e-6)
        own = np.where(inside, (.84 - .5 * s + .16 * rib) * (1 - .5 * root), 0)
        heat = np.maximum(heat, own)
    flicker = fbm((n, n), (11, 11), 7, phase)
    heat = np.where(heat > 0, np.clip(heat + .26 * (flicker - .5), .08, 1), 0)
    thick = .075 * age ** .7 + .008
    edge = np.where(alive, soft(thick - np.abs(r - (.95 - thick * .4)), 0, .03) * (.5 + .5 * age), 0)
    return paint(np.maximum(heat, edge), FIRE, 10)


def feniks_krag(phase=0.0):
    """A ring of flames licking outwards along the ground, no two tongues alike."""
    n = 160
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / (2 * math.pi)) % 1
    rng = np.random.default_rng(6)
    heat = np.zeros((n, n))
    root = .6 + .03 * (noise((n, n), (7, 7), 2) * 2 - 1)
    for k in range(34):
        middle, tall = (k + rng.uniform(-.3, .3)) / 34, rng.uniform(.12, .36)
        tall *= 1 + .16 * math.sin(phase + rng.random() * 6.3)
        lean, wide = rng.uniform(.012, .05), rng.uniform(.016, .03)
        s = np.clip((r - root + .04) / tall, 0, 1)
        off = np.abs((a - middle - lean * s ** 1.4 + .5) % 1 - .5)
        inside = (r > root - .04) & (r < root - .04 + tall) & (off < wide * (1 - s) ** .7)
        heat = np.maximum(heat, np.where(inside, .98 - .68 * s, 0))
    band = soft(.045 - np.abs(r - root), 0, .035)
    inner = soft(r, .34, .6) * (r < root) * .42 * (.25 + .75 * fbm((n, n), (12, 12), 3))
    return paint(np.maximum(np.maximum(heat, band), np.where(inner > .14, inner, 0)), FIRE)


def tongue(n, seed, phase, width=.62, lean=.0):
    """One standing flame, root at the bottom of the picture; `phase` 0..1 loops."""
    u, v = grid(n)
    up = (1 - v) / 2  # 0 at the root, 1 at the tip
    sway = .16 * up * np.sin(2 * math.pi * (up * 1.1 - phase) + seed) + lean * up
    wide = width * (np.clip(up * 6, 0, 1) ** .5) * np.clip(1 - up, 0, 1) ** .72
    torn = fbm((n, n), (5, 4), seed, phase)
    d = np.abs(u - sway) / np.maximum(wide * (.72 + .55 * torn), 1e-3)
    heat = np.where(d < 1, np.clip(1 - d, 0, 1) ** .6 * (1.12 - .72 * up), 0)
    lick = (torn > .62) & (up > .42) & (d < 1.45) & (up < .92)
    heat = np.maximum(heat, np.where(lick, .3, 0))
    return heat


def feniks_plomien(phase=0.0):
    heat = np.maximum(tongue(48, 3, phase), .82 * np.roll(tongue(48, 8, (phase + .4) % 1, .34, .1), 9, axis=1))
    heat = np.maximum(heat, .8 * np.roll(tongue(48, 13, (phase + .7) % 1, .3, -.1), -10, axis=1))
    return paint(heat, FIRE, 7)


def feniks_slup(phase=0.0):
    """A pillar of fire: twisted streams rushing up, torn off at the edges and at the top."""
    n = 96
    u, v = grid(n)
    up = (1 - v) / 2
    streams = noise((n, n), (3, 11), 4, phase) * .55 + noise((n, n), (5, 17), 7, phase) * .45
    edge = noise((n, n), (7, 5), 12, phase)
    sway = .07 * np.sin(2 * math.pi * (up * 1.3 - phase))
    wide = .3 + .34 * edge + .16 * (1 - up) ** 3
    d = np.abs(u - sway) / wide
    heat = np.where(d < 1, (1 - d ** 1.7) * (.36 + .95 * streams), 0)
    torn = noise((n, n), (6, 9), 20, phase)
    heat = heat * (torn > soft(up, .55, 1) * .92)
    bits = (fbm((n, n), (9, 12), 33, phase) > .7) & (np.abs(u) < .86) & (up > .2)
    return paint(np.maximum(heat, np.where(bits, .34, 0)), FIRE, 8)


def feniks_pioro():
    """A single burning feather, tip up."""
    n = 32
    u, v = grid(n)
    up = (1 - v) / 2
    x = u - .2 * (v * v - .3)
    wide = .56 * np.clip(np.sin(np.clip(up * 1.02 + .02, 0, 1) * math.pi), 0, 1) ** .55 * (1 - .3 * up)
    notch = (np.abs(v - .12 - np.abs(x) * .8) < .07) & (x > .1) | (np.abs(v + .36 - np.abs(x) * .8) < .06) & (x < -.12)
    inside = (np.abs(x) < wide) & (up > .1) & ~notch
    veins = .1 * np.sin((v + np.abs(x) * .9) * 26)
    heat = np.where(inside, .36 + .42 * (1 - up) + veins + .3 * soft(.2 - np.abs(x), 0, .18), 0)
    quill = (np.abs(x) < .065) & (up < .82)
    return paint(np.where(quill, np.where(up < .5, 1, .9), heat), FIRE, 8)


def wing_picture(n=96, phase=0.0):
    """A wing seen from above, hinge at the left edge, leading edge at the top: coverts, then long primaries."""
    u, v = grid(n)
    x, y = (u + 1) / 2, (v + 1) / 2
    heat = np.zeros((n, n))

    def feather(x0, y0, angle, length, width, base):
        nonlocal heat
        c, s = math.cos(angle), math.sin(angle)
        along, across = (x - x0) * c + (y - y0) * s, -(x - x0) * s + (y - y0) * c
        t = along / length
        half = width * np.where(t < .7, 1, np.clip((1 - t) / .3, 0, 1) ** .6)
        inside = (t > 0) & (t < 1) & (np.abs(across) < half)
        rib = soft(.22 * width - np.abs(across), 0, .2 * width)
        dark = soft(np.abs(across), .6 * width, width) * .16
        own = base - .5 * np.clip(t, 0, 1) ** 1.4 + .16 * rib - dark
        heat = np.where(inside, np.clip(own, .12, 1), heat)

    for k in range(9):  # primaries, longest at the tip of the wing
        s = k / 8
        feather(.1 + .62 * s, .24 - .06 * math.sin(s * math.pi), math.radians(82 - 74 * s ** 1.2), .52 + .22 * s ** .7 - .2 * (s > .95), .062, .74)
    for k in range(8):  # secondaries over them
        s = k / 7
        feather(.06 + .6 * s, .19 - .05 * math.sin(s * math.pi), math.radians(80 - 66 * s), .34 + .06 * s, .056, .88)
    for k in range(7):  # the short coverts by the bone
        s = k / 6
        feather(.03 + .58 * s, .15 - .04 * math.sin(s * math.pi), math.radians(76 - 58 * s), .19, .052, 1.0)
    bone = soft(.05 - np.abs(y - (.15 - .05 * np.sin(np.clip(x / .74, 0, 1) * math.pi) + .02 * x)), 0, .025) * (x < .74)
    heat = np.maximum(heat, bone)
    flicker = noise((n, n), (7, 7), 17, phase)
    edge = soft(np.hypot(x, y), .25, 1)
    return paint(np.where(heat > 0, np.clip(heat + .3 * (flicker - .5) * edge, .1, 1), 0), FIRE, 9)


def tail_picture(phase=0.0):
    """Three long tail feathers streaming down the picture, each ending in an eye of light."""
    n = 96
    u, v = grid(n)
    along = (v + 1) / 2
    heat = np.zeros((n, n))
    for side, length in ((-.42, .84), (.42, .84), (0, 1.0)):
        t = along / length
        middle = side * along ** .8 * 1.3 + .05 * np.sin(2 * math.pi * (along * 1.2 - phase) + side * 5)
        width = np.where(t < .74, .07 + .05 * t, .02 + .17 * np.sin(np.clip((t - .72) / .28, 0, 1) * math.pi) ** .7)
        inside = (t < 1) & (np.abs(u - middle) < width)
        own = .86 - .42 * t + .3 * soft(.03 - np.abs(u - middle), 0, .025)
        eye = np.hypot((u - middle) * 1.1, (t - .88) * 2.0) < .1
        heat = np.where(inside, np.where(eye, 1, own), heat)
    return paint(heat, FIRE, 8)


def feniks_znak():
    """The phoenix as a sign: wings raised, head turned, tail below. Flashes when it bursts, glows on the ground."""
    n = 160

    def draw(d, at, unit):
        def feather(x0, y0, x1, y1, wide, fill):
            dx, dy = x1 - x0, y1 - y0
            size = math.hypot(dx, dy)
            nx, ny = -dy / size * wide, dx / size * wide
            mx, my = x0 + dx * .62, y0 + dy * .62
            d.polygon([at(x0 + nx * .4, y0 + ny * .4), at(mx + nx, my + ny), at(x1, y1), at(mx - nx, my - ny), at(x0 - nx * .4, y0 - ny * .4)], fill=fill)

        for side in (-1, 1):
            for k in range(9):  # long feathers of a raised wing, from the tip down to the body
                s = k / 8
                x0, y0 = side * (.5 - .4 * s), -.3 + .24 * s
                angle = math.radians(-78 + 118 * s)
                length = .62 - .16 * s
                feather(x0, y0, x0 + side * math.cos(angle) * length, y0 + math.sin(angle) * length, .058, int(225 - 95 * s))
            for k in range(6):  # short feathers over their roots
                s = k / 5
                x0, y0 = side * (.46 - .36 * s), -.26 + .2 * s
                angle = math.radians(-70 + 100 * s)
                feather(x0, y0, x0 + side * math.cos(angle) * .3, y0 + math.sin(angle) * .3, .05, 255)
            d.line([at(side * .08, -.05), at(side * .3, -.2), at(side * .52, -.34)], fill=255, width=int(.07 * unit))  # bone
        for lean, length in ((-.44, .82), (.44, .82), (-.2, .95), (.2, .95), (0, 1.0)):  # tail with eyes of light
            feather(lean * .16, .26, lean, length * .92, .05, 215)
            x, y = at(lean * .93, length * .82)
            q = .05 * unit
            d.ellipse([x - q, y - q, x + q, y + q], fill=255)
        d.polygon([at(-.12, -.1), at(-.05, -.3), at(.07, -.32), at(.13, -.1), at(.1, .2), at(0, .38), at(-.1, .2)], fill=255)  # body
        d.polygon([at(-.05, -.28), at(-.07, -.44), at(.01, -.56), at(.1, -.55), at(.14, -.47), at(.3, -.42), at(.14, -.38), at(.07, -.28)], fill=255)  # head, beak to the right
        for tip, high in ((-.24, -.72), (-.12, -.82), (.02, -.84)):  # crest
            d.line([at(.02, -.54), at((.02 + tip) / 2 - .02, (high - .54) / 2 - .02), at(tip, high)], fill=235, width=int(.032 * unit))
            x, y = at(tip, high)
            q = .03 * unit
            d.ellipse([x - q, y - q, x + q, y + q], fill=255)
    line = pen(n, draw)
    up = (1 - grid(n)[1]) / 2
    return paint(np.maximum(line * (.62 + .38 * up), blur(line, 3.4) * .46), FIRE, 10)


def feniks_kwiat():
    """The bloom of a planted blade: petals of fire around a white heart, each with its own vein of light."""
    n = 160
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    out = np.zeros((n, n))
    ragged = noise((n, n), (13, 13), 41) - .5
    for petals, size, turn, power in ((8, .98, 0, .6), (8, .78, math.pi / 8, .74), (6, .56, .2, .9), (5, .34, 0, 1.05)):
        off = ((a + turn) * petals / (2 * math.pi) + .5) % 1 - .5
        shape = size * np.clip(np.cos(off * math.pi), 0, 1) ** .42 * (1 + .16 * ragged)
        s = r / np.maximum(shape, 1e-3)
        vein = soft(.07 - np.abs(off) * r / size * 1.6, 0, .05) * .2
        rim = soft(s, .8, 1) * .24
        out = np.where((s < 1) & (power - .3 * s > 0), np.clip(power - .34 * s + vein - rim, .12, 1), out)
    return paint(out, FIRE, 11)


def feniks_wybuch():
    """A burst of fire, torn and uneven: smoke at the rim, tongues thrown outwards, a white heart."""
    n = 160
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / (2 * math.pi)) % 1
    rng = np.random.default_rng(21)
    lumps = np.zeros((n, n))
    for k in range(26):
        angle, away, size = rng.random() * 6.3, rng.uniform(.34, .7), rng.uniform(.14, .27)
        d = np.hypot(u - math.cos(angle) * away, v - math.sin(angle) * away) / size
        lumps = np.maximum(lumps, np.where(d < 1, .3 + .28 * (1 - d) + .2 * (1 - away), 0))
    tongues = np.zeros((n, n))
    for k in range(21):
        middle, tall, wide = (k + rng.uniform(-.35, .35)) / 21, rng.uniform(.62, .99), rng.uniform(.016, .034)
        off = np.abs((a - middle + .5) % 1 - .5)
        s = r / tall
        tongues = np.maximum(tongues, np.where((s < 1) & (off < wide * np.clip(1 - s, 0, 1) ** .6 / np.maximum(r, .3) * .6), .96 - .62 * s, 0))
    core = np.clip(1.12 - r / (.5 + .16 * noise((n, n), (9, 9), 8)), 0, 1) ** .7
    grain = fbm((n, n), (12, 12), 50)
    heat = np.maximum(np.maximum(lumps - .16 * grain, tongues), core)
    smoke = puff(n, 77, SMOKE, 16)
    smoke[..., 3] *= (r < .9) * .8
    return over(paint(np.where(heat > .1, heat, 0), FIRE, 10), smoke)


def feniks_slad(phase=0.0):
    """Burnt ground: soot with embers still glowing in its cracks."""
    n = 128
    u, v = grid(n)
    r = np.hypot(u, v)
    rough = fbm((n, n), (9, 9), 14)
    soot = soft(1.02 - r - .45 * rough, 0, .35)
    out = np.zeros((n, n, 4))
    out[..., :3] = np.array([24, 14, 12]) / 255
    out[..., 3] = np.round(soot * 4) / 4 * .78
    embers = cracks(n, 23, .8, .9) * soft(.95 - r, 0, .4) * (.7 + .3 * np.sin(phase - 5 * r))
    return over(paint(embers, FIRE), out)


# name -> (picture maker, frames, ticks per frame). A maker with several frames takes the phase of the loop.
TURN = 2 * math.pi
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
    "feniks_blysk": (lambda: star(FIRE, 9), 1, 0),
    "feniks_ciecie": (feniks_ciecie, 4, 2),
    "feniks_smuga": (feniks_smuga, 4, 2),
    "feniks_krag": (lambda p: feniks_krag(p * TURN), 4, 2),
    "feniks_plomien": (feniks_plomien, 6, 2),
    "feniks_slup": (feniks_slup, 6, 1),
    "feniks_pioro": (feniks_pioro, 1, 0),
    "feniks_skrzydlo": (lambda p: wing_picture(96, p), 4, 2),
    "feniks_ogon": (tail_picture, 6, 2),
    "feniks_znak": (feniks_znak, 1, 0),
    "feniks_kwiat": (feniks_kwiat, 1, 0),
    "feniks_wybuch": (feniks_wybuch, 1, 0),
    "feniks_dym": (lambda: puff(48, 9, SMOKE), 1, 0),
    "feniks_slad": (lambda p: feniks_slad(p * TURN), 4, 4),
}


def frames(name):
    maker, count, _ = PICTURES[name]
    return [maker()] if count == 1 else [maker(k / count) for k in range(count)]


def picture(pixels, fade=1.0):
    data = np.clip(pixels, 0, 1).copy()
    data[..., 3] *= fade
    data[data[..., 3] <= 0] = 0
    return Image.fromarray(np.round(data * 255).astype(np.uint8), "RGBA")


# ---------------------------------------------------------------- models

def face(texture, uv, tint=0):
    return {"uv": [round(x, 3) for x in uv], "texture": "#" + texture, "tintindex": tint}


def sheet_of(texture, axis, u0, u1, v0, v1, at=8.0, uv=(0, 0, 16, 16), turn=None, origin=(8, 8, 8)):
    """A two-sided picture. axis y: lies flat, `v0` is its forward edge; axis z: stands across the view; axis x: along it.

    For standing pictures `v0`..`v1` are heights. `turn` is (axis, angle).
    """
    if axis == "y":
        element = {"from": [u0, at, v0], "to": [u1, at, v1], "faces": {
            "up": face(texture, uv), "down": face(texture, (uv[0], uv[3], uv[2], uv[1]))}}
    elif axis == "z":
        element = {"from": [u0, v0, at], "to": [u1, v1, at], "faces": {
            "north": face(texture, uv), "south": face(texture, uv)}}
    else:
        element = {"from": [at, v0, u0], "to": [at, v1, u1], "faces": {
            "east": face(texture, uv), "west": face(texture, uv)}}
    element["shade"] = False
    element["light_emission"] = 15
    if turn:
        element["rotation"] = {"axis": turn[0], "angle": turn[1], "origin": list(origin)}
    return element


def flat(texture):
    return [sheet_of(texture, "y", 0, 16, 0, 16)]


def facing(texture):
    return [sheet_of(texture, "z", 0, 16, 0, 16)]


LEAN = 40
# See `standing`: flattens the leaning sheets into one upright picture.
UPRIGHT = {"fixed": {"scale": [1, round(1 / math.sin(math.radians(LEAN)), 4), .001]}}


def lying(texture, x0, x1, z0, z1, y, uv, turn):
    """A sheet seen only from the side it calls up. `turn` is (axis, angle) around the middle of the model's ground plan."""
    return {"from": [round(x0, 4), round(y, 4), z0], "to": [round(x1, 4), round(y, 4), z1], "shade": False, "light_emission": 15,
            "faces": {"up": face(texture, uv)}, "rotation": {"axis": turn[0], "angle": turn[1], "origin": [8, round(y, 4), 8]}}


def standing(texture, x0, x1, foot, top, uv, other):
    """An upright picture as bright as one that lies on the ground, from `foot` to `top`.

    The game lights item models by the direction their faces point: up is full light, sideways little more than half,
    so standing flames would look brown. The light goes by the axis nearest to the face, taken before the model is
    scaled. These sheets lean back far enough to count as facing up; the `fixed` transform of the model (`UPRIGHT`)
    then presses them flat, and they stand upright in full light. One sheet for each side: `uv` seen from behind,
    `other` from the front.
    """
    middle = 8 + ((foot + top) / 2 - 8) * math.sin(math.radians(LEAN))
    half = (top - foot) / 2
    return [lying(texture, x0, x1, 8 - half, 8 + half, middle, uv, ("x", LEAN)),
            lying(texture, x0, x1, 8 - half, 8 + half, middle, other, ("x", -LEAN))]


def shining(texture, foot=0.0):
    """A picture like a sign: 16 high, standing in full light, and never mirrored."""
    return standing(texture, 0, 16, foot, foot + 16, (0, 0, 16, 16), (16, 16, 0, 0))


# See `gliding`: the transform that turns one of its two sheets over, in the plane across the flight.
OVER = -45
PULL = 4  # the most the game allows
GLIDING = {"fixed": {"rotation": [0, 0, OVER], "scale": [1, PULL, 1]}}


def gliding(texture, side, reach, z0, z1):
    """A wing that is in full light from above and from below, hinged at the middle, `reach` wide.

    A flat sheet is dark on its lower side. Here two sheets lean to different sides and both count as facing up (see
    `standing`). The transform `GLIDING` stretches and turns the model, and then the effect has to press it flat: its
    height must be about a fiftieth of its width (`scale: [3, 0.06, 3]`). The stretched sheets come out in one plane,
    one of them upside down: that is the side seen from below, still lit from above.
    """
    lean, over = math.radians(LEAN), math.radians(OVER)
    sheets = []
    for angle in (-LEAN, LEAN):
        # How far the end of the sheet gets from the hinge after the transform, for each unit of its width.
        pull = math.cos(over) * math.cos(lean) - math.sin(over) * PULL * math.sin(math.copysign(lean, angle))
        edge = 8 + side * reach / pull
        uv = (0, 0, 16, 16) if edge > 8 else (16, 0, 0, 16)
        sheets.append(lying(texture, min(8, edge), max(8, edge), z0, z1, 8, uv, ("z", angle)))
    return sheets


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


PLUME = 32


def plume_picture():
    """Patches of the phoenix's body, from red down to white heat, with feather-like steps inside each."""
    out = np.zeros((PLUME, PLUME, 4))
    patches = ((176, 30, 12), (222, 66, 16), (255, 118, 24), (255, 160, 36), (255, 200, 70), (255, 228, 128), (255, 250, 220), (74, 14, 10))
    for k, color in enumerate(patches):
        px, py = k % 4 * 8, k // 4 * 8
        for y in range(8):
            for x in range(8):
                scale = 1.08 if (x + (y // 2) * 2) % 4 < 2 else .92
                out[py + y, px + x] = (*[min(1, c / 255 * scale) for c in color], 1)
    out[16:, :, 3] = 0
    return out


def plume(frm, to, heat, turn=None, origin=(8, 8, 8)):
    px, py = heat % 4 * 4, heat // 4 * 4
    faces = {side: face("p", (px + .2, py + .2, px + 3.8, py + 3.8)) for side in ("north", "south", "east", "west", "up", "down")}
    element = {"from": list(frm), "to": list(to), "faces": faces, "shade": False, "light_emission": 15}
    if turn:
        element["rotation"] = {"axis": turn[0], "angle": turn[1], "origin": list(origin)}
    return element


def phoenix_body():
    """The bird without its wings, flying forward (towards -z): beak, crest, neck, breast and a streaming tail."""
    return [
        plume((5.6, 5.2, 4), (10.4, 9.8, 10), 2), plume((6.1, 4.6, 3), (9.9, 8.6, 6.5), 4),  # back and breast
        plume((6.3, 6, 10), (9.7, 9.2, 14), 1), plume((6.9, 6.8, 14), (9.1, 8.8, 17), 0),  # rump
        plume((6.6, 6.6, -.5), (9.4, 10, 4.5), 3, ("x", 22.5), (8, 8, 4)),  # neck
        plume((6.2, 9.2, -4.6), (9.8, 12.6, -.6), 4), plume((6.6, 12.6, -4), (9.4, 13.3, -1), 5),  # head
        plume((7.2, 9.7, -7.2), (8.8, 11, -4.6), 6), plume((7.5, 9.1, -8), (8.5, 10, -6.2), 6),  # beak
        plume((5.9, 10.8, -3.8), (6.3, 11.8, -2.8), 6), plume((9.7, 10.8, -3.8), (10.1, 11.8, -2.8), 6),  # eyes
        plume((7.6, 12.4, -2.5), (8.4, 17.6, -1), 5, ("x", 45), (8, 12.6, -2)), plume((6.5, 12.2, -2), (7.1, 16.2, -.8), 3, ("x", 45), (8, 12.6, -2)),  # crest
        plume((8.9, 12.2, -2), (9.5, 16.2, -.8), 3, ("x", 45), (8, 12.6, -2)),
        plume((4.6, 7.4, 4.6), (5.6, 9.6, 8.4), 4), plume((10.4, 7.4, 4.6), (11.4, 9.6, 8.4), 4),  # shoulders
        plume((6.8, 3.4, 8.6), (7.5, 4.8, 12), 5), plume((8.5, 3.4, 8.6), (9.2, 4.8, 12), 5),  # legs drawn back
        sheet_of("o", "y", 0, 16, 14, 32, at=8.2), sheet_of("o", "x", 14, 32, 3, 13, at=8.0),
    ]


def tail_uv(element):
    """The tail picture runs from the body backwards: its top edge is the root on both sheets."""
    for side, data in element["faces"].items():
        if side in ("east", "west"):
            data["uv"] = [0, 0, 16, 16]
            data["rotation"] = 270 if side == "east" else 90
    return element


def models():
    """Name -> (textures by letter, elements, and the transforms of pictures that shine)."""
    made = {name: ({"t": name}, flat("t")) for name in
            ("tytan_rysy", "tytan_zar", "tytan_szczelina", "tytan_pieczec", "tytan_fala", "feniks_krag", "feniks_slad")}
    # The way of a swing: two sheets a little apart, so that the band still shows when it is seen from its edge.
    for name in ("tytan_zamach", "feniks_smuga"):
        made[name] = ({"t": name}, [sheet_of("t", "y", 0, 16, 0, 16, at=7.8), sheet_of("t", "y", .3, 15.7, .3, 15.7, at=8.3)])
    # A cut that flies gets a second, tilted sheet for the same reason.
    made["feniks_ciecie"] = ({"t": "feniks_ciecie"}, flat("t") + [sheet_of("t", "y", 0, 16, 0, 16, turn=("x", 22.5))])
    for name in ("tytan_pyl", "feniks_dym"):
        made[name] = ({"t": name}, facing("t"))
    for name in ("tytan_blysk", "feniks_blysk", "feniks_pioro", "feniks_wybuch", "feniks_znak"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    for name in ("tytan_iskry", "feniks_plomien", "feniks_slup"):  # these stand on the ground
        made[name] = ({"t": name}, shining("t", 8), UPRIGHT)
    made["feniks_godlo"] = ({"t": "feniks_znak"}, flat("t"))
    made["feniks_kwiat"] = ({"t": "feniks_kwiat"}, flat("t"))
    made["tytan_glaz"] = ({"s": "tytan_kamien"}, boulder())
    made["tytan_odlamek"] = ({"s": "tytan_kamien"}, chip())
    made["tytan_kiel"] = ({"s": "tytan_kamien"}, fang())
    body = phoenix_body()
    made["feniks_cialo"] = ({"p": "feniks_piora", "o": "feniks_ogon"}, [tail_uv(e) if "west" in e["faces"] and len(e["faces"]) == 2 else e for e in body])
    # The wings, hinged at the middle: for a bird in flight, and standing upright with the leading edge up.
    for name, side in (("p", 1), ("l", -1)):
        made["feniks_skrzydlo_" + name] = ({"w": "feniks_skrzydlo"}, gliding("w", side, 24, 0, 24), GLIDING)
        x0, x1, uv = (8, 32, (0, 0, 16, 16)) if side > 0 else (-16, 8, (16, 0, 0, 16))
        made["feniks_wachlarz_" + name] = (
            {"w": "feniks_skrzydlo"}, standing("w", x0, x1, -8, 16, uv, (uv[0], 16, uv[2], 0)), UPRIGHT)
    return made


def double(g, weapon):
    """A see-through double of a weapon that fades like every effect shape."""
    folder = ("textures", "item", "legendy", "fx")
    source = os.path.join(PACK, "textures", "item", "legendy", "bron", weapon + ".png")
    skin = Image.open(source).convert("RGBA")
    with open(source + ".mcmeta", encoding="utf-8") as f:
        clock = json.load(f)
    with open(os.path.join(PACK, "models", "item", "legendy", "bron", weapon + ".json"), encoding="utf-8") as f:
        elements = json.load(f)["elements"]
    name = "bron_" + weapon
    for step, fade in enumerate((.92, .62, .36, .16)):
        suffix = "" if step == 0 else f"_{step}"
        data = np.asarray(skin).copy()
        data[..., 3] = np.round(data[..., 3] * fade)
        g.save(Image.fromarray(data, "RGBA"), *folder, name + suffix + ".png")
        g.write_json(clock, *folder, name + suffix + ".png.mcmeta", compact=True)
        texture = {"t": "mchosting:item/legendy/fx/" + name + suffix}
        model = {"parent": "mchosting:item/legendy/fx/" + name, "textures": texture} if step else {"textures": texture, "elements": elements}
        g.write_json(model, "models", "item", "legendy", "fx", name + suffix + ".json", compact=True)
        write_item(g, name + suffix)


def in_hands(g, weapon):
    """The weapon that strikes in the player's hands: the same model with the end of its handle on the origin."""
    end = legendy_weapons.handle_end(legendy_weapons.finish(weapon, legendy_weapons.WEAPONS[weapon][0]()))
    name = "reka_" + weapon
    g.write_json({"parent": "mchosting:item/legendy/bron/" + weapon,
                  "display": {"fixed": {"translation": [round(-c, 3) + 0.0 for c in end]}}},
                 "models", "item", "legendy", "fx", name + ".json", compact=True)
    write_item(g, name)


def write_item(g, name):
    g.write_json({"model": {
        "type": "minecraft:model", "model": "mchosting:item/legendy/fx/" + name,
        "tints": [{"type": "minecraft:dye", "default": -1}],
    }}, "items", "legendy", "fx", name + ".json")


def build(g):
    folder = ("textures", "item", "legendy", "fx")
    drawn = {name: frames(name) for name in PICTURES}
    drawn["tytan_kamien"] = [stone_picture()]
    drawn["feniks_piora"] = [plume_picture()]
    made = models()
    for step, fade in enumerate(FADES):
        suffix = "" if step == 0 else f"_{step}"
        for name, pictures in drawn.items():
            images = [picture(p, fade) for p in pictures]
            strip = Image.new("RGBA", (images[0].width, images[0].height * len(images)))
            for i, image in enumerate(images):
                strip.paste(image, (0, i * image.height))
            g.save(strip, *folder, name + suffix + ".png")
            if len(images) > 1:
                g.write_json({"animation": {"frametime": PICTURES[name][2]}}, *folder, name + suffix + ".png.mcmeta")
        for name, (textures, elements, *display) in made.items():
            texture = {k: "mchosting:item/legendy/fx/" + v + suffix for k, v in textures.items()}
            model = {"textures": texture, "elements": elements}
            if display:
                model["display"] = display[0]
            if step:
                model = {"parent": "mchosting:item/legendy/fx/" + name, "textures": texture}
            g.write_json(model, "models", "item", "legendy", "fx", name + suffix + ".json", compact=True)
            write_item(g, name + suffix)
    for weapon in DOUBLES:
        double(g, weapon)
    for weapon in legendy_weapons.SWINGING:
        in_hands(g, weapon)
    return sorted(made) + ["bron_" + weapon for weapon in DOUBLES]


def sheet(path):
    cell, cols = 268, 6
    names = list(PICTURES) + ["tytan_kamien", "feniks_piora"]
    out = Image.new("RGBA", (cols * cell, (len(names) + cols - 1) // cols * cell), (58, 62, 74, 255))
    for i, name in enumerate(names):
        pixels = stone_picture() if name == "tytan_kamien" else plume_picture() if name == "feniks_piora" else frames(name)[0]
        tile = picture(pixels)
        tile = tile.resize((256 * tile.width // max(tile.size), 256 * tile.height // max(tile.size)), Image.NEAREST)
        out.alpha_composite(tile, (i % cols * cell + 6, i // cols * cell + 6))
    out.save(path)


if __name__ == "__main__":
    if sys.argv[1] == "sheet":
        sheet(sys.argv[2])
