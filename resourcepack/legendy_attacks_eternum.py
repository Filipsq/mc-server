"""Shapes of the Blade of the Creator (Eternum): a sign drawn with compasses, white light that falls apart into colours,
and a world that grows where it has shone.

The spear of light (Solaris) is only white and gold and leaves nothing behind. Here the light is white in the middle,
every edge of it shimmers in all colours, and what stays for a moment is alive: grass, flowers, crystals, small trees and
a piece of blue sky. See `legendy_attacks.py`.
"""

import math

import numpy as np
from PIL import Image, ImageDraw

from legendy_attack_kit import UPRIGHT, alongside, bands, blur, crossed, fbm, flat, grid, noise, over, paint, pen, plane, sheet_of, shining, soft, standing, swath, swept, tone

HUES = np.array(((255, 118, 200), (255, 172, 104), (255, 226, 110), (146, 240, 156), (92, 224, 255), (168, 144, 255)), float)
GOLD = [(0, 214, 138, 24, 0), (.18, 214, 138, 24, .55), (.4, 246, 184, 52, .92), (.65, 255, 216, 98, 1), (.85, 255, 242, 186, 1), (1, 255, 255, 250, 1)]
GREEN = ((58, 142, 74), (76, 176, 80), (104, 206, 88), (146, 230, 104), (196, 246, 138))
PETALS = (((255, 132, 204), (255, 236, 150)), ((255, 255, 255), (255, 206, 80)), ((255, 214, 92), (238, 132, 60)), ((178, 150, 255), (255, 246, 190)), ((120, 226, 255), (255, 255, 255)))


# ---------------------------------------------------------------- brushes

def rainbow(hue, steps=12):
    """The colours behind a prism, once round for 0..1, in flat steps."""
    at = np.floor((np.asarray(hue, float) % 1) * steps) / steps * len(HUES)
    k = at.astype(int)
    part = (at - k)[..., None]
    return HUES[k % len(HUES)] * (1 - part) + HUES[(k + 1) % len(HUES)] * part


def prism(heat, hue, levels=9, steps=12):
    """Light: white where it is strong, and coloured where it ends."""
    h = bands(heat, levels)
    white = np.interp(h, (0, .3, .72, 1), (0, .1, .82, 1))[..., None]
    out = np.zeros((*h.shape, 4))
    out[..., :3] = (rainbow(np.broadcast_to(hue, h.shape), steps) * (1 - white) + 255 * white) / 255
    out[..., 3] = np.interp(h, (0, .1, .3, .6, 1), (0, .4, .74, .95, 1))
    return out


def polar(n):
    u, v = grid(n)
    return u, v, np.hypot(u, v), (np.arctan2(v, u) / (2 * math.pi)) % 1


def segment(x, z, a, b):
    """The distance to a line between two points and how far along it (0..1) one is."""
    dx, dz = b[0] - a[0], b[1] - a[1]
    s = np.clip(((x - a[0]) * dx + (z - a[1]) * dz) / (dx * dx + dz * dz), 0, 1)
    return np.hypot(x - a[0] - s * dx, z - a[1] - s * dz), s


def ray(x, z, a, b, wide, taper=1.0):
    """A straight ray from `a` to `b`, thinner towards its end."""
    off, s = segment(x, z, a, b)
    return np.clip(1 - off / (wide * (1 - taper * s ** 1.5) + 1e-6), 0, 1) ** .8 * (s < 1)


def compass(n, reach, thin=1.0):
    """The sign: seven circles that cross in a flower, inside two rings. Its lines, and how many circles lie over a point."""
    r = reach * .45
    middles = [(0, 0)] + [(r * math.cos(math.radians(60 * k + 30)), r * math.sin(math.radians(60 * k + 30))) for k in range(6)]

    def draw(d, at, unit):
        circle = lambda x, y, size, wide, shade=255: d.ellipse([at(x - size, y - size), at(x + size, y + size)], outline=shade, width=max(1, int(wide * thin * unit)))
        circle(0, 0, reach, .036)
        circle(0, 0, reach * .925, .016, 210)
        for x, y in middles:
            circle(x, y, r, .024, 235)
        for k in range(12):
            c, s = math.cos(math.radians(30 * k)), math.sin(math.radians(30 * k))
            size = .032 if k % 2 else .02
            d.ellipse([at(.962 * reach * c - size, .962 * reach * s - size), at(.962 * reach * c + size, .962 * reach * s + size)], fill=255)
    u, v = grid(n)
    cover = sum((np.hypot(u - x, v - y) < r).astype(int) for x, y in middles)
    return pen(n, draw), cover


# ---------------------------------------------------------------- light

def stw_smuga():
    """The way of the blade: white light, and behind it the colours it is made of, further and further apart."""
    n = 160
    u, v, r, t = swept(n, 142)
    out = np.zeros((n, n, 4))
    on = (t < 1) & (r < .98)
    haze = np.where(on & (r > .4), .2 * np.clip(1 - t, 0, 1) ** 1.3 * np.clip((r - .4) / .2, 0, 1), 0)
    out = over(prism(haze, .5 * t + .2 * r, 6), out)
    for k in range(6):
        middle = .93 - (.05 + .5 * t ** 1.1) * k / 5
        half = .052 * (1 - t) + .014
        band = np.where(on, np.clip(1.15 - np.abs(r - middle) / half, 0, 1) * np.clip(1.05 - t, 0, 1) ** .55, 0)
        out = over(prism(band * (.98 - .5 * soft(t, 0, .4)), (k + .5) / 6, 9, 6), out)
    edge = np.where(on, np.clip(1 - t / .05, 0, 1) * soft(r, .24, .4) + np.clip(1.1 - np.abs(r - .95) / .03, 0, 1) * np.clip(1 - t * 1.6, 0, 1), 0)
    return over(prism(np.clip(edge, 0, 1), .13), out)


def stw_znak():
    """The sign as the blade draws it, in thin gold lines."""
    n = 128
    u, v, r, a = polar(n)
    line, _ = compass(n, .95)
    halo = blur(line, 3) * 1.1
    return over(paint(line, GOLD, 9), over(prism(np.clip(halo, 0, .42), a, 6), np.zeros((n, n, 4))))


def stw_witraz():
    """The same sign when it catches fire: every field of it is a pane of coloured glass."""
    n = 128
    u, v, r, a = polar(n)
    line, cover = compass(n, .95)
    pane = np.array((0, .22, .46, .72, .9, .9, .9, .9))[cover] * (.75 + .35 * np.clip(1 - r, 0, 1))
    glass = prism(np.where(r < .86, pane, 0), a + .16 * (cover % 2) + .1 * cover, 8)
    glass[..., 3] *= .86
    out = over(prism(np.maximum(line, blur(line, 1.6)), a, 9), glass)
    heart = np.clip(1.35 - r / .17, 0, 1)
    return over(prism(heart, a), out)


def stw_krzyz(phase):
    """A cross of rays that stands on the ground; its edges run through all colours."""
    w, h = 80, 176
    u, v = plane(w, h)
    x, y = u * w / 2, (v + 1) / 2 * h
    bar = .36 * h
    above = np.clip((bar - y) / bar, 0, 1)
    half = np.where(y < bar, 8.5 * (1 - above ** 1.4), 8.5 + 3.5 * np.clip((y - bar) / (h - bar), 0, 1) ** 2)
    up = np.clip(1.06 - np.abs(x) / np.maximum(half, .3), 0, 1) ** .75
    side = 7.6 * (1 - np.clip(np.abs(u) / .98, 0, 1) ** 1.5)
    across = np.where(side > .2, np.clip(1.06 - np.abs(y - bar) / np.maximum(side, .3), 0, 1) ** .75, 0)
    heart = np.clip(1.3 - np.hypot(x, y - bar) / 17, 0, 1)
    slant = np.minimum(np.abs(x - (y - bar)), np.abs(x + (y - bar))) / 1.41
    small = np.clip(1 - slant / 2.6, 0, 1) * np.clip(1 - np.hypot(x, y - bar) / 30, 0, 1)
    heat = np.maximum.reduce([up, across, heart, small])
    return prism(heat, phase + y / h * .9 + .35 * np.abs(u), 9)


def stw_blysk():
    """The flash of a hit: four long points and four short ones."""
    n = 96
    u, v, r, a = polar(n)
    long_ = np.maximum(np.clip(1 - np.abs(u) / (.075 * np.clip(1 - np.abs(v), 0, 1) + 1e-6), 0, 1), np.clip(1 - np.abs(v) / (.075 * np.clip(1 - np.abs(u), 0, 1) + 1e-6), 0, 1))
    p, q = (u + v) / 1.414, (u - v) / 1.414
    short = np.maximum(np.clip(1 - np.abs(p) / (.06 * np.clip(1 - np.abs(q) / .56, 0, 1) + 1e-6), 0, 1), np.clip(1 - np.abs(q) / (.06 * np.clip(1 - np.abs(p) / .56, 0, 1) + 1e-6), 0, 1))
    short = np.where(r < .55, short, 0)
    heat = np.maximum.reduce([long_, short * .9, np.clip(1.35 - r / .2, 0, 1)])
    rings = np.clip(1 - np.abs(r - .5) / .03, 0, 1) * .5
    return over(prism(heat, a + .3 * r), prism(np.maximum(rings, .3 * np.clip(1 - r / .5, 0, 1)), a, 6))


def stw_iskra():
    """A spark of the first light."""
    n = 32
    u, v, r, a = polar(n)
    heat = np.maximum(np.clip(1.1 - np.abs(u) / (.2 * np.clip(1 - np.abs(v), 0, 1) ** 1.2 + 1e-6), 0, 1), np.clip(1.1 - np.abs(v) / (.2 * np.clip(1 - np.abs(u), 0, 1) ** 1.2 + 1e-6), 0, 1))
    return prism(np.maximum(heat, .34 * np.clip(1 - r / .7, 0, 1)), a, 7, 6)


def stw_promien():
    """A beam, its tip at the top."""
    w, h = 48, 160
    u, v = plane(w, h)
    y = (v + 1) / 2
    half = .5 * np.clip(y / .16, 0, 1) ** .7 * (1 - .35 * np.clip((y - .5) / .5, 0, 1))
    wave = noise((h, w), (12, 3), 21)
    heat = np.clip(1.08 - np.abs(u) / np.maximum(half, .02), 0, 1) ** .8 * (.82 + .3 * wave) * np.clip((1 - y) / .22, 0, 1) ** .5
    lines = np.clip(1 - np.abs(np.abs(u) - .72 * np.clip(y / .2, 0, 1)) / .06, 0, 1) * .62 * np.clip((1 - y) / .5, 0, 1) * (y > .1)
    return prism(np.maximum(heat, lines), 1.3 * y + .3 * np.abs(u), 9)


def stw_snop():
    """A shaft of light that stands on the ground."""
    w, h = 48, 160
    u, v = plane(w, h)
    y = (v + 1) / 2
    heat = np.clip(1 - np.abs(u) / (.5 + .4 * y), 0, 1) ** 1.2 * (.24 + .5 * y) * np.clip(y / .3, 0, 1)
    core = np.clip(1 - np.abs(u) / .14, 0, 1) * np.clip(y / .5, 0, 1) * .9
    return prism(np.maximum(heat, core), .6 * y + .4 * (u + 1) / 2, 8)


def stw_fala():
    """The front of the wave: a white line, colours behind it, and signs that run along with it."""
    n = 256
    u, v, r, a = polar(n)
    out = np.zeros((n, n, 4))
    for k in range(6):
        middle = .945 - .021 * k
        out = over(prism(np.clip(1 - np.abs(r - middle) / .016, 0, 1) * (.62 - .06 * k), (k + .5) / 6, 6, 6), out)
    tooth = np.abs(((a * 48) % 1) - .5) * 2
    rays = np.where((r > .955 - .3 * (tooth > .82)) & (r < .95), .34 * np.clip((r - .62) / .3, 0, 1), 0)
    front = np.clip(1.1 - np.abs(r - .965) / .012, 0, 1)
    return over(prism(front, a * 2), over(out, prism(rays, a * 3, 5)))


def stw_aura():
    """What glows around the blade."""
    def draw(phase):
        w, h = 48, 96
        u, v = plane(w, h)
        y = (v + 1) / 2
        flow = noise((h, w), (10, 4), 41, phase)
        half = .56 * np.clip(y / .2, .1, 1) ** .6 * (.8 + .5 * flow)
        heat = np.clip(1 - np.abs(u) / half, 0, 1) ** .7 * .56 * np.clip((1.02 - y) / .2, 0, 1)
        return prism(heat, phase + y * 1.1 + .2 * u, 6)
    return draw


# ---------------------------------------------------------------- what lies on the ground

def stw_slad():
    """Where the first cut strikes: a line, and a bar across it. 3.6 wide and 5.4 long."""
    w, h = 96, 144
    u, v = plane(w, h)
    x, z = u * 1.8, (1 - v) / 2 * 5.4
    heat = np.maximum(ray(x, z, (0, .1), (0, 5.3), .2, .8), np.maximum(ray(x, z, (0, 3.75), (1.7, 3.75), .17, .9), ray(x, z, (0, 3.75), (-1.7, 3.75), .17, .9)))
    off = np.hypot(x, z - 3.75)
    heat = np.maximum(heat, np.maximum(np.clip(1.1 - np.abs(off - .8) / .06, 0, 1) * .8, np.clip(1.2 - off / .3, 0, 1)))
    haze = .3 * np.maximum(np.clip(1 - np.abs(x) / .55, 0, 1) * soft(z, .2, 1.6) * soft(5.2 - z, 0, 1), np.clip(1 - np.abs(z - 3.75) / .5, 0, 1) * np.clip(1 - np.abs(x) / 1.7, 0, 1))
    return prism(np.maximum(heat, haze), .16 * z + .2 * np.abs(x), 9)


def stw_iks():
    """Where the cross strikes: two rays that cross, one between them. 5.2 by 5.2."""
    n = 144
    u, v = grid(n)
    x, z = u * 2.6, (1 - v) / 2 * 5.2
    heat = .7 * ray(x, z, (0, .1), (0, 5.1), .13, .8)
    for s in (-1, 1):
        end = (s * (1.56 - 5.1 * .5), 5.1 * .866)
        heat = np.maximum(heat, ray(x, z, (s * 1.56, .05), end, .24, .75))
    off = np.hypot(x, z - 2.7)
    heat = np.maximum(heat, np.maximum(np.clip(1.1 - np.abs(off - 1.0) / .06, 0, 1) * .75, np.clip(1.25 - off / .42, 0, 1)))
    haze = np.where(off < 1.0, .26, 0)
    return prism(np.maximum(heat, haze), np.arctan2(z - 2.7, x) / (2 * math.pi) + .1 * off, 9)


def meadow(w, h, mask, seed, thick=1.0):
    """Grass seen from above, 16 pixels a block, with flowers in it. It frays where `mask` runs out."""
    rng = np.random.default_rng(seed)
    grass, patch = noise((h, w), (max(2, h // 3), max(2, w // 3)), seed), fbm((h, w), (max(2, h // 20), max(2, w // 20)), seed + 1)
    shade = np.clip(.62 * patch + .5 * grass + rng.uniform(-.16, .16, (h, w)), 0, .999)
    out = np.zeros((h, w, 4))
    out[..., :3] = np.array(GREEN)[(shade * len(GREEN)).astype(int)] / 255
    out[..., 3] = (mask + rng.uniform(-.3, .3, (h, w)) > .5) * thick
    ys, xs = np.nonzero(mask > .55)
    for k in rng.choice(len(ys), min(len(ys), int(len(ys) / 34)), replace=False):
        y, x = ys[k], xs[k]
        petal, heart = PETALS[int(patch[y, x] * 7 + rng.integers(0, 2)) % len(PETALS)]
        for dy, dx in ((0, 1), (1, 0), (0, -1), (-1, 0)):
            if 0 <= y + dy < h and 0 <= x + dx < w:
                out[y + dy, x + dx] = [*(np.array(petal) / 255), 1]
        out[y, x] = [*(np.array(heart) / 255), 1]
    return out


def stw_sciezka():
    """A path of light through a meadow, 3 wide and 8 long; its far end is at the top."""
    w, h = 48, 128
    u, v = plane(w, h)
    y = (1 - v) / 2
    mask = np.clip((1 - np.abs(u) ** 2.2) * 2.6, 0, 1) * soft(y, 0, .1) * soft(1 - y, 0, .08)
    way = np.clip(1.1 - np.abs(u + .1 * np.sin(y * 9)) / (.2 * (1 - .55 * y)), 0, 1) * soft(y, .02, .1) * soft(1 - y, 0, .06)
    return over(prism(way, 1.4 * y, 8), meadow(w, h, mask, 51))


def stw_ogrod():
    """An arm of the garden, 8 wide and 12 long, its foot at the bottom: meadows on both sides of a way of light."""
    w, h = 128, 192
    u, v = plane(w, h)
    y = (1 - v) / 2
    wide = .72 + .28 * soft(y, 0, .4)
    mask = np.clip((1 - (np.abs(u) / wide) ** 3) * 2.4, 0, 1) * soft(1 - y, 0, .1)
    bend = .16 * np.sin(y * 7)
    way = np.clip(1.1 - np.abs(u - bend) / .15, 0, 1) * soft(1 - y, .02, .2)
    out = meadow(w, h, mask, 57, .94)
    # Stones of light along the way.
    for k in range(9):
        at = .07 + .1 * k
        for s in (-1, 1):
            off = np.hypot((u - .16 * math.sin(at * 7) - s * .27) * 4, (y - at) * 12)
            out = over(prism(np.clip(1.2 - off / .3, 0, 1), .11 * k + .2 * (s > 0), 6), out)
    return over(prism(way * .9, 1.2 * y, 8), out)


def branches(seed, spread, depth=5):
    """A tree that light draws on the ground: each branch ends in two smaller ones."""
    rng = np.random.default_rng(seed)
    lines = []

    def grow(x, z, angle, long, wide, left):
        ex, ez = x + long * math.sin(math.radians(angle)), z + long * math.cos(math.radians(angle))
        lines.append(((x, z), (ex, ez), wide, left))
        if left:
            for s in (-1, 1):
                grow(ex, ez, angle + s * rng.uniform(.75, 1.15) * spread, long * rng.uniform(.6, .72), wide * .62, left - 1)
    return lines, grow


def tree(parts, leaves, n=192, size=9.4):
    """Draws branches seen from above: the hand is at the bottom, `size` blocks ahead is the top."""
    u, v = grid(n)
    x, z = u * size / 2, (1 - v) / 2 * size
    heat, hue = np.zeros((n, n)), np.zeros((n, n))
    for a, b, wide, left in parts:
        off, s = segment(x, z, a, b)
        line = np.clip(1.12 - off / (wide * (1 - .3 * s)), 0, 1) ** .8
        hue = np.where(line > heat, .1 * (a[1] + s * (b[1] - a[1])), hue)
        heat = np.maximum(heat, line)
    out = prism(np.maximum(heat, .32 * blur(heat, 5)), hue, 9)
    rng = np.random.default_rng(5)
    for lx, lz, big in leaves:
        off = np.hypot(x - lx, z - lz)
        turn = np.arctan2(z - lz, x - lx) + rng.uniform(0, 6)
        shape = big * (.62 + .38 * np.abs(np.cos(turn * 2.5)))
        out = over(prism(np.where(off < shape, .5 + .5 * np.clip(1 - off / (big * .5), 0, 1), 0), rng.uniform(0, 1), 5), out)
    return out


def stw_pien():
    """The trunk: straight ahead for nine blocks, with short twigs."""
    lines = [((0, .2), (0, 9.1), .3, 9)]
    leaves = []
    rng = np.random.default_rng(3)
    for k in range(7):
        z, s = 1.3 + 1.12 * k, (-1) ** k
        ex, ez = s * rng.uniform(.5, .8), z + rng.uniform(.5, .8)
        lines.append(((0, z), (ex, ez), .11, 1))
        leaves.append((ex, ez, .2))
    leaves.append((0, 9.0, .34))
    return tree(lines, leaves)


def stw_galezie():
    """The two big branches: they leave the trunk after a third of the way and go 36 degrees to the sides."""
    lines, leaves = [], []
    rng = np.random.default_rng(8)
    for s in (-1, 1):
        dx, dz = s * math.sin(math.radians(36)), math.cos(math.radians(36))
        at = lambda far: (dx * far, 3.15 + dz * far)
        lines.append((at(0), at(5.8), .26, 5))
        leaves.append((*at(5.7), .32))
        for k in range(5):
            far, turn = 1.0 + .95 * k, s * 36 + (-1) ** k * rng.uniform(34, 50)
            x, z = at(far)
            long = rng.uniform(.75, 1.1)
            ex, ez = x + long * math.sin(math.radians(turn)), z + long * math.cos(math.radians(turn))
            lines.append(((x, z), (ex, ez), .1, 1))
            leaves.append((ex, ez, .2))
    return tree(lines, leaves)


def stw_korona():
    """A crown of leaves around the end of a branch, seen from above."""
    n = 80
    u, v, r, a = polar(n)
    out = np.zeros((n, n, 4))
    for ring, count, reach, big in ((0, 11, .74, .24), (1, 8, .48, .22), (2, 5, .24, .18)):
        for k in range(count):
            turn = 2 * math.pi * (k + .5 * ring) / count
            c, s = math.cos(turn), math.sin(turn)
            along, side = (u * c + v * s - reach) / big, (-u * s + v * c) / (big * .52)
            leaf = np.clip(1.15 - np.hypot(along, side), 0, 1)
            shade = np.array(GREEN)[min(4, 1 + ring + k % 2)]
            body = tone(leaf > .12, shade, 1)
            out = over(tone((leaf > .12) & (np.abs(side) < .16), (232, 255, 190), .9), over(body, out))
    star = np.clip(1.25 - r / .2, 0, 1)
    return over(prism(star, a, 7), out)


def stw_pieczec():
    """The seal of the judgement: a wheel in the middle and five circles around it, one ahead. 10 blocks wide."""
    n = 192
    u, v, r, a = polar(n)
    five = [(.64 * math.sin(math.radians(72 * k)), -.64 * math.cos(math.radians(72 * k))) for k in range(5)]

    def draw(d, at, unit):
        circle = lambda x, y, size, wide, shade=255: d.ellipse([at(x - size, y - size), at(x + size, y + size)], outline=shade, width=max(1, int(wide * unit)))
        circle(0, 0, .52, .02)
        circle(0, 0, .47, .009, 190)
        for x, y in five:
            circle(x, y, .345, .02)
            circle(x, y, .295, .009, 190)
            circle(x, y, .07, .016, 230)
        for k in range(5):
            d.line([at(*five[k]), at(*five[(k + 2) % 5])], fill=235, width=int(.017 * unit))
            d.line([at(*five[k]), at(*five[(k + 1) % 5])], fill=170, width=int(.01 * unit))
    line = pen(n, draw)
    inside = sum((np.hypot(u - x, v - y) < .345).astype(int) for x, y in five) + (r < .52)
    pane = prism(np.where(inside > 0, .15 + .07 * np.minimum(inside, 3), 0), a + .12 * inside, 9)
    return over(prism(np.clip(line * 1.05, 0, 1), a, 9), over(prism(blur(line, 2.5) * .5, a, 6), pane))


def stw_potok():
    """Light that floods a floor, 8 wide: rays that all come from the gate at the bottom."""
    w, h = 128, 256
    u, v = plane(w, h)
    y = (1 - v) / 2
    x = np.abs(u)
    streak, fine = noise((h, w), (3, 14), 71), noise((h, w), (5, 30), 73)
    lines = soft(.6 * streak + .5 * fine, .52, .86)
    end = soft(1 - y, 0, .18)
    body = (.3 + .62 * lines) * np.clip((.92 - x) / .1, 0, 1) * (1 - .4 * x) * end
    middle = np.clip(1.05 - x / (.16 * (1 - .4 * y)), 0, 1) * end
    out = prism(np.maximum(body, middle), .62 + .3 * x, 9)
    for k in range(5):  # the colours run along both sides of it
        out = over(prism(np.clip(1.1 - np.abs(x - .95 + .04 * k) / .024, 0, 1) * end * (.95 - .1 * k), (k + .5) / 5 * .8, 7, 10), out)
    return out


# ---------------------------------------------------------------- what grows

def canvas(w, h):
    picture = Image.new("RGBA", (w, h))
    return picture, ImageDraw.Draw(picture)


def bloom(d, x, y, size, kind):
    """A flower seen from the front, a few pixels across."""
    petal, heart = PETALS[kind % len(PETALS)]
    dark = tuple(int(c * .8) for c in petal)
    for k in range(5):
        turn = math.radians(72 * k - 90)
        px, py = x + size * .62 * math.cos(turn), y + size * .62 * math.sin(turn)
        d.ellipse([px - size * .46, py - size * .46, px + size * .46, py + size * .46], fill=(*(dark if k in (2, 3) else petal), 255))
    d.ellipse([x - size * .34, y - size * .34, x + size * .34, y + size * .34], fill=(*heart, 255))


def blade_of_grass(d, x, foot, lean, high, wide, k):
    dark, light = GREEN[1 + k % 2], GREEN[3 + k % 2]
    steps = 7
    for i in range(steps):
        t0, t1 = i / steps, (i + 1) / steps
        p0, p1 = (x + lean * t0 ** 1.8, foot - high * t0), (x + lean * t1 ** 1.8, foot - high * t1)
        colour = tuple(int(a * (1 - t0) + b * t0) for a, b in zip(dark, light))
        d.line([p0, p1], fill=(*colour, 255), width=max(1, round(wide * (1 - t0 * .8))))


def stw_trawa():
    """A tuft of grass with small flowers, 2 wide and 1.33 high."""
    w, h = 48, 32
    picture, d = canvas(w, h)
    rng = np.random.default_rng(81)
    for k in range(30):
        x = 5 + 38 * rng.random()
        away = 1 - abs(x - 24) / 26
        blade_of_grass(d, x, h - 1, rng.uniform(-6, 6), 8 + 17 * away * rng.uniform(.55, 1), 2.4, k)
    for k, (x, y) in enumerate(((12, 13), (21, 7), (31, 10), (38, 16), (26, 17))):
        d.line([(x, y), (x + (24 - x) * .15, h - 1)], fill=(*GREEN[1], 255))
        bloom(d, x, y, 3.4, k)
    return np.asarray(picture) / 255


def stw_kwiaty():
    """Three tall flowers with leaves."""
    w, h = 48, 64
    picture, d = canvas(w, h)
    for k, (x, y, lean) in enumerate(((13, 24, -5), (35, 20, 6), (24, 9, 0))):
        d.line([(24 + lean * .4, h - 1), (x - lean * .3, (y + h) / 2), (x, y)], fill=(*GREEN[1], 255), width=2)
        for s in (-1, 1):
            lx, ly = x - lean * .3 + s * 5, (y + h) / 2 + 6 + 5 * (s > 0)
            d.polygon([(x - lean * .1, ly + 4), (lx - s * 2, ly - 3), (lx + s * 3, ly - 4), (lx, ly + 2)], fill=(*GREEN[2 + (s > 0)], 255))
        bloom(d, x, y, (7, 7.4, 8.6)[k], (3, 4, 0)[k])
    for k in range(10):
        blade_of_grass(d, 12 + 2.6 * k, h - 1, (-1) ** k * 4, 12 + 7 * (k % 3), 2, k)
    return np.asarray(picture) / 255


def shard(d, foot, tip, wide, colours):
    """A crystal: a dark side, a light side and a cut tip."""
    (x0, y0), (x1, y1) = foot, tip
    dx, dy = x1 - x0, y1 - y0
    long = math.hypot(dx, dy)
    nx, ny = -dy / long * wide, dx / long * wide
    neck = .76
    px, py = x0 + dx * neck, y0 + dy * neck
    left = [(x0 - nx * .6, y0 - ny * .6), (px - nx, py - ny), (x1, y1), (px + nx * .2, py + ny * .2), (x0 + nx * .1, y0 + ny * .1)]
    right = [(x0 + nx * .6, y0 + ny * .6), (px + nx, py + ny), (x1, y1), (px + nx * .2, py + ny * .2), (x0 + nx * .1, y0 + ny * .1)]
    d.polygon(left, fill=(*colours[1], 255))
    d.polygon(right, fill=(*colours[0], 255))
    d.line([(px + nx * .2, py + ny * .2), (x1, y1)], fill=(255, 255, 255, 255))
    d.line([(px + nx * .2, py + ny * .2), (x0 + nx * .1, y0 + ny * .1)], fill=(*colours[2], 255))


GEMS = (((86, 190, 246), (150, 232, 255), (230, 252, 255)), ((240, 110, 202), (255, 170, 230), (255, 232, 250)), ((250, 196, 84), (255, 230, 150), (255, 252, 226)))


def stw_krysztal():
    """A group of crystals, light blue, pink and gold."""
    w, h = 48, 64
    picture, d = canvas(w, h)
    for foot, tip, wide, gem in (((16, 62), (5, 30), 4, 1), ((32, 62), (43, 26), 4.4, 2), ((20, 63), (15, 14), 5, 0), ((29, 63), (32, 8), 5.6, 1), ((24, 63), (23, 24), 5, 0), ((36, 63), (39, 44), 3, 0), ((11, 63), (9, 46), 3, 2)):
        shard(d, foot, tip, wide, GEMS[gem])
    return np.asarray(picture) / 255


def little_tree(crown, seed):
    """A young tree with a white trunk and a round crown of one colour."""
    def draw():
        w, h = 80, 96
        picture, d = canvas(w, h)
        rng = np.random.default_rng(seed)
        d.polygon([(36, h - 1), (45, h - 1), (42, 50), (38, 50)], fill=(244, 236, 220, 255))
        d.polygon([(42, h - 1), (46, h - 1), (43, 50), (41, 50)], fill=(206, 188, 170, 255))
        for y in (62, 71, 80, 88):
            d.line([(37 + y % 3, y), (40 + y % 4, y)], fill=(150, 126, 112, 255))
        d.line([(40, 62), (28, 44)], fill=(226, 212, 194, 255), width=3)
        d.line([(41, 58), (54, 42)], fill=(206, 188, 170, 255), width=3)
        for shade, shift, part in ((0, (2, 3), 1.0), (1, (0, 0), .92), (2, (-3, -4), .66), (3, (-5, -8), .34)):
            for k in range(26):
                turn, far = 2.4 * k, math.sqrt(k / 26)
                x, y = 40 + 27 * far * part * math.cos(turn) + shift[0], 31 + 21 * far * part * math.sin(turn) + shift[1]
                size = rng.uniform(5, 8) * (.7 + .3 * part)
                d.ellipse([x - size, y - size * .86, x + size, y + size * .86], fill=(*crown[shade], 255))
        for k in range(12):
            x, y = 40 + rng.uniform(-24, 24), 30 + rng.uniform(-17, 17)
            d.ellipse([x - 1.6, y - 1.6, x + 1.6, y + 1.6], fill=(255, 255, 240, 255))
        return np.asarray(picture) / 255
    return draw


def stw_motyl():
    """A butterfly with open wings."""
    n = 32
    u, v = grid(n)
    x = np.abs(u)
    upper = np.hypot((x - .5) / .44, (v + .32 + .3 * (x - .5)) / .4)
    lower = np.hypot((x - .38) / .3, (v - .42 - .2 * (x - .4)) / .36)
    out = np.zeros((n, n, 4))
    for shape, colour in ((lower, (255, 150, 220)), (upper, (110, 222, 255))):
        out = over(tone(shape < 1, (66, 52, 120), 1), out)
        out = over(tone(shape < .78, colour, 1), out)
        out = over(tone(shape < .34, (255, 252, 236), 1), out)
    return over(tone((x < .07) & (v > -.5) & (v < .56), (66, 52, 120), 1), out)


def stw_pioro():
    """A feather."""
    n = 32
    u, v = grid(n)
    x, y = (u + v) / 1.414, (u - v) / 1.414
    inside = np.abs(y + .1 * x ** 2) < .32 * np.sqrt(np.clip(1 - (x / .98) ** 2, 0, 1)) * (1 - .25 * x)
    comb = (np.floor((x * 7 + np.abs(y) * 5)) % 2 == 0)
    out = tone(inside, (255, 255, 255), 1)
    out = over(tone(inside & comb & (y > 0), (206, 218, 250), 1), out)
    return over(tone((np.abs(y) < .05) & (np.abs(x) < 1.2) & (x < .9) & (np.hypot(u, v) < 1.25), (255, 208, 104), 1), out)


# ---------------------------------------------------------------- the sky

def heaven(w, h, seed, phase=0.0, sun=None):
    """A bright summer sky with white clouds."""
    y = np.linspace(0, 1, h)[:, None] * np.ones((h, w))
    top, low = np.array((38, 132, 246)), np.array((176, 232, 255))
    rgb = top * (1 - y[..., None]) + low * y[..., None]
    rgb = np.round(rgb / 12) * 12
    heap = fbm((h, w), (max(3, h // 22), max(3, w // 22)), seed, phase)
    cloud = heap + .28 * (y - .45)
    for level, colour in ((.56, (214, 236, 255)), (.62, (240, 248, 255)), (.69, (255, 255, 255))):
        rgb = np.where((cloud > level)[..., None], np.array(colour), rgb)
    if sun:
        x = np.linspace(0, 1, w)[None, :] * np.ones((h, w))
        far = np.hypot((x - sun[0]) * w / h, y - sun[1])
        for size, colour, part in ((.34, (255, 246, 196), .4), (.2, (255, 250, 214), .7), (.1, (255, 255, 246), 1)):
            rgb = np.where((far < size)[..., None], rgb * (1 - part) + np.array(colour) * part, rgb)
    out = np.ones((h, w, 4))
    out[..., :3] = np.clip(rgb, 0, 255) / 255
    return out


def stw_niebo(phase):
    """The air is torn open, and behind it is the sky."""
    w, h = 80, 128
    u, v = plane(w, h)
    y = (v + 1) / 2
    ragged = noise((h, w), (22, 2), 91)[:, :1] * .5 + noise((h, w), (9, 2), 93)[:, :1] * .5
    half = .84 * np.sin(np.pi * np.clip(y, 0, 1)) ** .8 * (.72 + .5 * ragged)
    lean = .16 * np.sin(y * 7)
    off = np.abs(u - lean)
    inside = off < half - .07
    rim = np.clip(1.25 - np.abs(off - half) / .1, 0, 1) * (half > .03)
    halo = np.clip(1 - (off - half) / .3, 0, 1) * .3 * (off >= half) * (half > .06)
    view = heaven(w, h, 95, phase)
    view[..., 3] = inside
    return over(prism(rim, 1.5 * y + phase, 8), over(view, prism(halo, 1.5 * y, 5)))


# ---------------------------------------------------------------- what flies and falls

def stw_sierp():
    """A sickle of light, its back to the right: one half of a bracket around the sky."""
    w, h = 64, 128
    u, v = plane(w, h)
    x, y = u * w / h, v
    big, small = np.hypot(x + .62, y) - 1.02, np.hypot(x + .92, y) - 1.12
    inside = (big < 0) & (small > 0)
    across = np.where(inside, small / np.maximum(small - big, 1e-6), 0)
    heat = np.where(inside, .28 + .8 * across ** 1.6, 0)
    glow = np.where(~inside, np.clip(1 - np.maximum(big, 0) / .07, 0, 1) * (small > 0) * .3, 0)
    return prism(np.maximum(heat, glow), .5 * (y + 1) + .45 * (1 - across), 10)


def feather(d, root, tip, wide, body, shade, line):
    (x0, y0), (x1, y1) = root, tip
    dx, dy = x1 - x0, y1 - y0
    long = max(1e-6, math.hypot(dx, dy))
    nx, ny = -dy / long * wide, dx / long * wide
    at = lambda t, s: (x0 + dx * t + nx * s, y0 + dy * t + ny * s)
    outline = [at(0, -.4), at(.35, -1), at(.8, -.92), at(1, 0), at(.8, .92), at(.35, 1), at(0, .4)]
    d.polygon(outline, fill=body, outline=line)
    d.polygon([at(0, 0), at(.35, 1), at(.8, .92), at(1, 0)], fill=shade)
    d.line([at(0, 0), at(.94, 0)], fill=line, width=2)


def stw_skrzydla():
    """The judgement: a pillar of light with two wings, which stands on the ground."""
    w, h, k = 192, 240, 3
    picture = Image.new("RGBA", (w * k, h * k))
    d = ImageDraw.Draw(picture)
    line = (166, 176, 232, 255)
    for s in (-1, 1):
        root = (w / 2 + s * 8, 104)
        for row, (count, first, last, long, wide, body, shade) in enumerate((
                (9, 28, -62, 84, 7.5, (255, 255, 255, 255), (218, 228, 252, 255)), (8, 22, -58, 56, 7, (255, 252, 236, 255), (240, 226, 196, 255)), (6, 12, -52, 30, 6.5, (255, 238, 176, 255), (246, 204, 104, 255)))):
            for i in range(count):
                t = i / (count - 1)
                turn = math.radians(first + (last - first) * t)
                far = long * (.66 + .34 * math.sin(math.pi * (.2 + .7 * t)))
                foot = (root[0] + s * (4 + 13 * t), root[1] - 13 * t)
                tip = (foot[0] + s * far * math.cos(turn), foot[1] + far * math.sin(turn))
                feather(d, (foot[0] * k, foot[1] * k), (tip[0] * k, tip[1] * k), wide * k * .8, body, shade, line)
    wings = np.asarray(picture.resize((w, h), Image.BOX)).astype(float) / 255
    wings[..., 3] = np.where(wings[..., 3] > .45, 1, 0)
    u, v = plane(w, h)
    x, y = np.abs(u) * w / 2, (v + 1) / 2
    half = 6 + 13 * y ** 3
    beam = np.clip(1.12 - x / half, 0, 1) ** .7 * np.clip(y / .1, 0, 1)
    halo = np.clip(1 - x / (half * 2.1), 0, 1) * .34 * np.clip(y / .16, 0, 1)
    foot = np.clip(1 - np.hypot(x / 62, (y - 1) * h / 26), 0, 1) ** .8
    glow = .3 * np.clip(blur(wings[..., 3], 6) * 1.2, 0, 1)
    out = over(wings, prism(np.maximum(glow, halo), 1.4 * y + .4 * np.abs(u), 6))
    return over(prism(np.maximum(beam, foot), 1.6 * y, 9), out)


def stw_ostrze():
    """One of twelve small blades, made of nothing but light. Its point is at the bottom."""
    w, h = 32, 80
    u, v = plane(w, h)
    y = (v + 1) / 2
    half = np.where(y < .24, .15, .4 * np.clip((1 - y) / .3, 0, 1) ** .8)
    blade = np.clip(1.2 - np.abs(u) / np.maximum(half, .02), 0, 1) * (y > .02)
    guard = np.clip(1.2 - np.abs(y - .25 + .07 * np.abs(u)) / .03, 0, 1) * (np.abs(u) < .86)
    pearl = np.clip(1.3 - np.hypot(u, (y - .04) * h / w * 2) / .24, 0, 1)
    return over(paint(np.maximum(guard, pearl), GOLD, 7), prism(blade, 1.2 * y, 8))


def stw_rana():
    """The mark of a hit: a cut of light through a small sign."""
    n = 80
    u, v, r, a = polar(n)
    line, _ = compass(n, .7, 1.25)
    p, q = (u + v) / 1.414, (u - v) / 1.414
    slit = np.clip(1.15 - np.abs(p) / (.13 * np.sqrt(np.clip(1 - q ** 2, 0, 1)) + 1e-6), 0, 1) * (np.abs(q) < .98)
    return over(prism(slit, .5 * q + .6, 9), prism(line * .74, a, 7))


# ---------------------------------------------------------------- the gate

OPEN, STRAIGHT = 3.5, 4.0  # half the opening of the gate, and how high its sides are before the round begins


def stw_wrota():
    """The left wing of the gate, 3.5 wide and 7.5 high: white marble in a frame of gold. The hinge is on the left, and the
    flower on it is whole only when both wings are closed."""
    w, h = 80, 176
    u, v = plane(w, h)
    x, y = (u + 1) / 2 * OPEN, (1 - v) / 2 * 7.5
    top = STRAIGHT + np.sqrt(np.clip(OPEN ** 2 - (OPEN - x) ** 2, 0, None))
    inside = y < top
    edge = np.minimum.reduce([x, OPEN - x, y, (top - y) * .8])
    grain = fbm((h, w), (14, 6), 131)
    marble = np.stack([np.interp(bands(grain, 5), (0, .5, 1), c) for c in ((214, 240, 255), (216, 238, 252), (240, 244, 250))], axis=-1) / 255
    out = np.concatenate([marble, inside[..., None].astype(float)], axis=-1)

    def gold(where, lit):
        return paint(np.where(where & inside, lit, 0), GOLD, 8)
    frame = edge < .34
    out = over(gold(frame, np.clip(.86 - 1.3 * np.abs(edge - .13) + .16 * (1 - x / OPEN), .3, .95)), out)
    out = over(tone(inside & (np.abs(edge - .36) < .03), (140, 86, 24), .85), out)
    for low, high in ((.55, 1.9), (5.3, 6.4)):  # panels with a round boss
        box = np.minimum.reduce([x - .62, OPEN - .62 - x, y - low, np.minimum(high, top - .6) - y])
        out = over(gold(np.abs(box - .05) < .06, np.full(u.shape, .62)), out)
        boss = np.hypot(x - 1.75, y - (low + high) / 2)
        out = over(gold(boss < .3, np.clip(1 - boss / .4 + .25 * (y > (low + high) / 2), .3, 1)), out)
    # Half of the sign in the middle; its other half is on the other wing.
    far, turn = np.hypot(x - OPEN, y - 3.7), np.arctan2(y - 3.7, x - OPEN)
    r = 1.45 * .45 * 2
    rings = np.minimum(np.abs(far - 1.5), np.abs(far - 1.34))
    for k in range(6):
        c, s = math.cos(math.radians(60 * k + 30)), math.sin(math.radians(60 * k + 30))
        rings = np.minimum(rings, np.abs(np.hypot(x - OPEN - .67 * c, y - 3.7 - .67 * s) - .67))
    out = over(prism(np.where((far < 1.5) & inside, .24 + .2 * (np.cos(turn * 6) > 0), 0), turn / 6.28 + far * .2, 9), out)
    out = over(gold(rings < .055, np.full(u.shape, .8)), out)
    for hy in (.9, 3.0, 5.0):  # hinges
        out = over(gold((np.abs(y - hy) < .12 - .03 * x) & (x < 1.5), np.clip(.9 - 2 * np.abs(y - hy), .3, 1)), out)
    return out


def stw_luk():
    """The frame of the gate: two pillars, a round arch, a star on top. 9.6 wide and 9.2 high."""
    w, h = 208, 208
    u, v = plane(w, h)
    x, y = u * 4.8, (1 - v) / 2 * 9.2
    ax = np.abs(x)
    out = np.zeros((h, w, 4))
    far = np.where(y < STRAIGHT, ax, np.hypot(x, y - STRAIGHT))
    band = (far > OPEN - .04) & (far < OPEN + .84)
    along = np.where(y < STRAIGHT, y / .9, STRAIGHT / .9 + np.arctan2(np.maximum(y - STRAIGHT, 0), ax) * 4.3)
    t = (far - OPEN) / .84
    stone = np.clip(.82 - .55 * np.abs(t - .42) - .1 * (np.floor(along) % 2), .2, 1)
    out = over(paint(np.where(band, stone, 0), GOLD, 8), out)
    out = over(tone(band & (np.abs((along % 1) - .5) > .46) & (t > .2) & (t < .82), (150, 92, 24), .8), out)
    out = over(tone(band & (t > .3) & (t < .7), (246, 250, 255), .92), out)
    gem = np.hypot(((along % 1) - .5) * .9, (t - .5) * .84)
    out = over(prism(np.where(band, np.clip(1.25 - gem / .17, 0, 1), 0), np.floor(along) * .13, 6), out)
    for low, high, wide in ((0, .55, .28), (STRAIGHT - .3, STRAIGHT + .1, .2)):  # the foot and the head of a pillar
        block = (y > low) & (y < high) & (ax > OPEN - wide) & (ax < OPEN + .84 + wide)
        out = over(paint(np.where(block, np.clip(.95 - .8 * (high - y) / (high - low), .3, 1), 0), GOLD, 8), out)
    off = np.hypot(x, y - 8.38)
    out = over(prism(np.maximum(np.clip(1.15 - np.minimum(ax / (.16 * np.clip(1 - np.abs(y - 8.38) / .86, 0, 1) + 1e-6), np.abs(y - 8.38) / (.16 * np.clip(1 - ax / 1.3, 0, 1) + 1e-6)), 0, 1), np.clip(1.3 - off / .34, 0, 1)), .5 + .3 * x, 8), out)
    return out


def stw_jasnosc():
    """What is behind the gate: a morning sky in the shape of the opening."""
    w, h = 160, 176
    u, v = plane(w, h)
    x, y = u * OPEN, (1 - v) / 2 * 7.5
    far = np.where(y < STRAIGHT, np.abs(x), np.hypot(x, y - STRAIGHT))
    view = heaven(w, h, 141, 0, (.5, .56))
    turn = np.arctan2(y - 3.3, x)
    off = np.hypot(x, y - 3.3)
    beams = (np.cos(turn * 14) > .35) * np.clip(1 - off / 5, 0, 1) * .5
    white = np.clip(np.maximum(beams, 1.2 - off / 1.5), 0, 1)[..., None]
    view[..., :3] = view[..., :3] * (1 - white) + white
    view[..., 3] = (far < OPEN) * .96
    return view


# ---------------------------------------------------------------- models

def looks():
    """The blade begins at (16, 15) of the sprite, which is (8, -1) of the model, and is 26 long."""
    return {"reka_eternum_swiatlo": ({"o": "stw_aura"}, [sheet_of("o", "z", -1, 17, -2, 29, at=8), sheet_of("o", "x", -1, 17, -2, 29, at=8)])}


def mirror(sheets):
    for sheet in sheets:
        for side in sheet["faces"].values():
            side["uv"] = [16 - side["uv"][0], side["uv"][1], 16 - side["uv"][2], side["uv"][3]]
    return sheets


def models():
    made = {}
    for name in ("stw_slad", "stw_iks", "stw_sciezka", "stw_ogrod", "stw_pien", "stw_galezie", "stw_korona", "stw_pieczec", "stw_potok", "stw_fala"):
        made[name] = ({"t": name}, flat("t"))
    for name in ("stw_znak", "stw_witraz"):  # the sign on the ground
        made[name + "_ziemia"] = ({"t": name}, flat("t"))
    made["stw_smuga"] = ({"t": "stw_smuga"}, swath("t"))
    for name in ("stw_znak", "stw_witraz", "stw_blysk", "stw_iskra", "stw_rana", "stw_motyl", "stw_pioro", "stw_niebo", "stw_sierp"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    made["stw_sierp_l"] = ({"t": "stw_sierp"}, mirror(shining("t")), UPRIGHT)
    # What stands on the ground has its foot at the place of the layer and is one block high before it is scaled.
    for name in ("stw_krzyz", "stw_trawa", "stw_kwiaty", "stw_krysztal", "stw_drzewko_a", "stw_drzewko_b", "stw_snop", "stw_skrzydla", "stw_ostrze", "stw_luk", "stw_jasnosc"):
        made[name] = ({"t": name}, shining("t", 8), UPRIGHT)
    made["stw_wrota"] = ({"t": "stw_wrota"}, standing("t", 8, 24, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["stw_wrota_p"] = ({"t": "stw_wrota"}, mirror(standing("t", -8, 8, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0))), UPRIGHT)
    made["stw_promien"] = ({"t": "stw_promien"}, crossed("t", .3))
    made["stw_promien_bok"] = ({"t": "stw_promien_bok"}, *alongside("t", 3.0, .9))
    return made


ROSE = ((214, 92, 164), (246, 132, 194), (255, 178, 214), (255, 222, 230))
MINT = ((52, 166, 160), (92, 210, 186), (150, 238, 200), (218, 255, 222))
PICTURES = {
    "stw_smuga": (stw_smuga, 1, 1), "stw_znak": (stw_znak, 1, 1), "stw_witraz": (stw_witraz, 1, 1), "stw_krzyz": (stw_krzyz, 6, 2), "stw_blysk": (stw_blysk, 1, 1), "stw_iskra": (stw_iskra, 1, 1),
    "stw_promien": (stw_promien, 1, 1), "stw_promien_bok": (lambda: np.rot90(stw_promien(), 3), 1, 1), "stw_snop": (stw_snop, 1, 1), "stw_fala": (stw_fala, 1, 1), "stw_aura": (stw_aura(), 4, 2),
    "stw_slad": (stw_slad, 1, 1), "stw_iks": (stw_iks, 1, 1), "stw_sciezka": (stw_sciezka, 1, 1), "stw_ogrod": (stw_ogrod, 1, 1), "stw_pien": (stw_pien, 1, 1), "stw_galezie": (stw_galezie, 1, 1), "stw_korona": (stw_korona, 1, 1),
    "stw_pieczec": (stw_pieczec, 1, 1), "stw_potok": (stw_potok, 1, 1),
    "stw_trawa": (stw_trawa, 1, 1), "stw_kwiaty": (stw_kwiaty, 1, 1), "stw_krysztal": (stw_krysztal, 1, 1), "stw_drzewko_a": (little_tree(ROSE, 151), 1, 1), "stw_drzewko_b": (little_tree(MINT, 153), 1, 1),
    "stw_motyl": (stw_motyl, 1, 1), "stw_pioro": (stw_pioro, 1, 1), "stw_niebo": (stw_niebo, 4, 3), "stw_sierp": (stw_sierp, 1, 1), "stw_skrzydla": (stw_skrzydla, 1, 1), "stw_ostrze": (stw_ostrze, 1, 1), "stw_rana": (stw_rana, 1, 1),
    "stw_wrota": (stw_wrota, 1, 1), "stw_luk": (stw_luk, 1, 1), "stw_jasnosc": (stw_jasnosc, 1, 1),
}
