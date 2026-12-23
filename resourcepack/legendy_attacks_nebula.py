"""Shapes of the galaxy sword (Nebula): gas, planets and rocks, all of them on their way around something.

The blade is pink on one side and light blue on the other, and so is everything it lets go of. Clouds are painted, not
drawn with lines (that is the bow Astra), and they are full of light (the night belongs to the scythe Noctis). Where
the sword has cut, one looks out into space. See `legendy_attacks.py`.
"""

import math

import numpy as np

from legendy_attack_kit import UPRIGHT, alongside, bands, blur, box, cracks, crossed, fbm, flat, grid, noise, over, paint, pen, plane, sheet_of, shining, soft, swatches, swath, swept, tone

PINK = [(0, 26, 10, 58, 0), (.16, 66, 26, 134, .42), (.4, 156, 46, 202, .76), (.62, 255, 92, 214, .94), (.82, 255, 186, 240, 1), (1, 255, 255, 255, 1)]
BLUE = [(0, 10, 16, 62, 0), (.16, 26, 44, 146, .42), (.4, 44, 108, 232, .76), (.62, 98, 214, 255, .94), (.82, 194, 244, 255, 1), (1, 255, 255, 255, 1)]
SPACE = [(0, 8, 5, 30, .96), (.45, 26, 16, 78, .97), (.75, 70, 40, 156, .98), (1, 150, 86, 214, 1)]
HOT = [(0, 80, 20, 96, 0), (.2, 178, 44, 130, .55), (.42, 250, 104, 116, .92), (.66, 255, 190, 132, 1), (.85, 255, 236, 206, 1), (1, 255, 255, 255, 1)]
ICE = [(0, 40, 90, 200, 0), (.25, 70, 150, 236, .5), (.55, 140, 224, 255, .9), (.8, 214, 248, 255, 1), (1, 255, 255, 255, 1)]


# ---------------------------------------------------------------- brushes

def gas(heat, mix, levels=8):
    """Glowing gas: `mix` 0 is the pink side of the sword, 1 the blue one."""
    m = bands(mix, 5)[..., None]
    return paint(heat, PINK, levels) * (1 - m) + paint(heat, BLUE, levels) * m


def dots(where, count, seed, crosses=.25):
    """Single bright pixels at random places of a mask; some of them are small crosses."""
    rng = np.random.default_rng(seed)
    ys, xs = np.nonzero(where)
    out = np.zeros(where.shape)
    if not len(ys):
        return out
    h, w = where.shape
    for k in rng.choice(len(ys), min(count, len(ys)), replace=False):
        y, x = ys[k], xs[k]
        out[y, x] = 1
        if rng.random() < crosses:
            for dy, dx in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                if 0 <= y + dy < h and 0 <= x + dx < w:
                    out[y + dy, x + dx] = max(out[y + dy, x + dx], .7)
    return out


def starry(picture, where, count, seed, crosses=.25):
    light = dots(where, count, seed, crosses)
    return over(tone(light > 0, (255, 255, 255), 1) * np.where(light > .8, 1, .72)[..., None], picture)


def sphere(n, size, colours, stripes, seed, dark=(30, 14, 70)):
    """A round body lit from the upper left, drawn in few shades. `stripes` turns latitude into 0..1."""
    u, v = grid(n)
    x, y = u / size, v / size
    r = np.hypot(x, y)
    z = np.sqrt(np.clip(1 - r ** 2, 0, 1))
    lit = np.clip(-.56 * x - .62 * y + .55 * z, 0, 1)
    pattern = np.clip(stripes(x, y, z), 0, .999)
    at = np.linspace(0, 1, len(colours))
    base = np.stack([np.interp(np.round(pattern * 8) / 8, at, [c[i] for c in colours]) for i in range(3)], axis=-1) / 255
    shade = bands(np.clip(lit * 1.25 + .06, 0, 1), 6)[..., None]
    rgb = base * (.3 + .86 * shade) + np.array(dark) / 255 * (1 - shade) * .75
    rgb = np.where((shade > .95) & (noise((n, n), (9, 9), seed)[..., None] > .42), rgb * .7 + .3, rgb)
    out = np.zeros((n, n, 4))
    out[..., :3] = np.clip(rgb, 0, 1)
    out[..., 3] = r < 1
    # A thin line of light on the far edge keeps the dark side apart from what is behind it.
    rim = (r < 1) & (r > 1 - 2.4 / (n * size)) & (lit < .25)
    return over(tone(rim, (150, 110, 255), .9), out)


# ---------------------------------------------------------------- what the blade leaves

def gala_smuga():
    """The way of the blade: a tail of gas that billows and thins out, full of stars."""
    n = 160
    u, v, r, t = swept(n, 146)
    wave, small = fbm((n, n), (6, 6), 31), fbm((n, n), (13, 13), 37)
    low, high = .36 + .2 * t + .26 * (wave - .5), .95 - .2 * t + .2 * (small - .5)
    across = (r - low) / np.maximum(high - low, .02)
    on = (across > 0) & (across < 1) & (t < 1)
    body = np.sin(np.pi * np.clip(across, 0, 1)) ** .6 * np.clip(1 - t, 0, 1) ** .75 * (.42 + .95 * wave)
    edge = np.clip(1 - np.abs(r - high) / .035, 0, 1) * np.clip(1 - t * 1.5, 0, 1)
    front = np.clip(1 - t / .07, 0, 1) * np.clip((r - .2) / .3, 0, 1) * (r < .97)
    heat = np.where(on, np.clip(body, 0, .8), 0)
    heat = np.maximum(heat, np.where(t < 1, np.maximum(edge, front), 0))
    out = gas(heat, soft(across + .5 * (small - .5), .1, .9))
    return starry(out, on & (heat > .2) & (t < .9), 46, 5, .3)


def gala_oblok(blue):
    def draw():
        n = 64
        u, v = grid(n)
        wave, small = fbm((n, n), (4, 4), 11 + 7 * blue), fbm((n, n), (9, 9), 23 + 7 * blue)
        r = np.hypot(u, v * 1.12)
        heat = np.clip((1.02 - r - .5 * (1 - wave)) * 1.7, 0, 1) * (.5 + .7 * small)
        lit = .12 * np.clip(-v, 0, 1)
        heat = np.where(heat > .1, np.clip(heat + lit, 0, .86), 0)
        out = gas(heat, np.clip((.72 if blue else .1) + .9 * (small - .5) + .3 * u, 0, 1), 7)
        return starry(out, heat > .3, 9, 3 + blue, .5)
    return draw


def gala_gwiazdka():
    """One star, four points."""
    n = 32
    u, v = grid(n)
    a, b = np.abs(u), np.abs(v)
    heat = np.maximum(np.where(b < .16 * np.clip(1 - a, 0, 1) ** 1.5, 1.1 - .5 * a, 0), np.where(a < .16 * np.clip(1 - b, 0, 1) ** 1.5, 1.1 - .5 * b, 0))
    heat = np.maximum(heat, np.clip(1.4 - np.hypot(u, v) / .2, 0, 1))
    glow = .5 * np.clip(1 - np.hypot(u, v) / .72, 0, 1) ** 1.4
    return gas(np.maximum(heat, glow), soft(u, -.4, .4))


def gala_rana():
    """A cut through which one sees the stars."""
    n = 64
    u, v = grid(n)
    along, across = (u - v) / math.sqrt(2), (u + v) / math.sqrt(2)
    jag = .05 * (noise((n, n), (14, 14), 8) - .5)
    wide = .27 * np.clip(1 - (along / .98) ** 2, 0, 1) ** 1.3 + jag * np.clip(1 - np.abs(along), 0, 1)
    off = np.abs(across) - wide
    inside = off < 0
    halo = np.clip(1 - off / .2, 0, 1) ** 2 * (off >= 0) * np.clip(1.04 - np.abs(along), 0, 1) ** .6
    rim = np.clip(1 - np.abs(off) / .055, 0, 1) * (np.abs(along) < .97)
    sky = paint(.2 + .75 * fbm((n, n), (4, 4), 51) * inside, SPACE, 7) * inside[..., None]
    sky = starry(sky, off < -.05, 15, 12, .4)
    return over(gas(np.maximum(rim, halo * .62), (across > 0) * 1.0), sky)


def gala_blysk():
    """The flash of a hit: a star with four long and four short points."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    heat = np.zeros((n, n))
    for k in range(8):
        turn = k * math.pi / 4 + .12
        x, y = np.cos(a - turn) * r, np.sin(a - turn) * r
        long, wide = (.98, .085) if k % 2 == 0 else (.56, .06)
        heat = np.maximum(heat, np.where((x > 0) & (np.abs(y) < wide * np.clip(1 - x / long, 0, 1) ** 1.2), 1.08 - .6 * x / long, 0))
    heat = np.maximum(heat, np.clip(1.5 - r / .2, 0, 1))
    heat = np.maximum(heat, .52 * np.clip(1 - np.abs(r - .46) / .05, 0, 1))
    heat = np.maximum(heat, .42 * np.clip(1 - r / .62, 0, 1))
    return gas(heat, soft(np.sin(a - .6), -.5, .5))


def gala_aura(phase):
    """Gas that streams along the blade, pink on its left and blue on its right."""
    w, h = 48, 96
    u, v = plane(w, h)
    y = (1 - v) / 2
    wave = fbm((h, w), (8, 4), 61, phase)
    wide = .34 + .5 * (wave - .3)
    side = np.abs(u)
    heat = np.clip((wide - side) / .3, 0, 1) * .62 * (.6 + .8 * wave)
    ends = np.clip(y / .1, 0, 1) * np.clip((1 - y) / .16, 0, 1)
    heat = np.where(side > .17, heat, heat * .5) * ends
    return starry(gas(heat, (u > 0) * 1.0, 7), heat > .2, 6, 70 + int(phase * 8), .4)


# ---------------------------------------------------------------- planets

def planet(n, size, colours, stripes, seed, ring=None, lean=22):
    """A planet; `ring` is (inner, outer, how blue), and its near half passes in front."""
    def draw():
        body = sphere(n, size, colours, stripes, seed)
        if not ring:
            return body
        u, v = grid(n)
        c, s = math.cos(math.radians(lean)), math.sin(math.radians(lean))
        a, b = u * c - v * s, (u * s + v * c) / .27
        rr = np.hypot(a, b)
        inner, outer, blue = ring
        t = (rr - inner) / (outer - inner)
        on = (t > 0) & (t < 1)
        gap = np.abs(t - .58) < .07
        heat = np.where(on & ~gap, .56 + .3 * np.sin(t * 19) + .2 * soft(-u, -.6, .8), 0)
        shadow = (b < 0) & (np.abs(a - .2) < size * .55)
        band = gas(np.clip(heat - .3 * shadow, 0, .92) * on * ~gap, np.full((n, n), blue), 7)
        band[..., 3] = np.where(on & ~gap, np.maximum(band[..., 3], .82), 0)
        near = (b > 0)[..., None]
        return over(band * near, over(body, band * ~near))
    return draw


def storm(x, y, z):
    """Bands of a gas planet with one round storm."""
    lat = y * .93 + x * .36
    wave = .5 + .5 * np.sin(lat * 10 + .7 * np.sin(x * 5 + 2) + .3 * np.sin(x * 11))
    eye = np.clip(1 - np.hypot((x - .28) / .3, (y - .3) / .17), 0, 1)
    return np.where(eye > 0, .9, wave * .8)


def swirl(x, y, z):
    return .5 + .5 * np.sin((y * .9 - x * .42) * 7 + 1.6 * np.sin(x * 3.2 + 1))


def craters(x, y, z):
    out = .72 + .2 * np.sin(x * 4 + y * 3)
    for cx, cy, size in ((-.35, -.1, .3), (.3, -.42, .2), (.28, .4, .27), (-.3, .52, .17), (.02, .1, .14)):
        d = np.hypot(x - cx, y - cy) / size
        out = np.where(d < 1, .18 + .3 * d, np.where(d < 1.25, 1, out))
    return out


SUNSET = [(158, 62, 84), (226, 108, 88), (255, 166, 104), (255, 214, 156), (255, 238, 206)]
DEEP = [(34, 60, 168), (52, 116, 222), (92, 186, 246), (170, 232, 255), (236, 252, 255)]
MOON = [(84, 74, 132), (118, 106, 170), (156, 144, 206), (194, 184, 234), (234, 228, 255)]


# ---------------------------------------------------------------- large things

def gala_ramie():
    """One arm of a galaxy, seen from above: from the player (the middle) out to the right and back."""
    n = 192
    u, v = grid(n)
    r = np.hypot(u, v)
    ahead = np.degrees(np.arctan2(u, -v)) % 360  # to the right of straight ahead
    middle = 4 + 104 * np.clip(r, 0, 1) ** 1.05
    wave, small = fbm((n, n), (6, 6), 81), fbm((n, n), (15, 15), 87)
    off = (ahead - middle + 180) % 360 - 180
    wide = 24 + 16 * (wave - .5)
    t = off / wide  # -1 is the front edge
    on = (np.abs(t) < 1) & (r < .99)
    heat = np.where(on, np.cos(np.pi / 2 * np.clip(t, -1, 1)) ** .8 * (.36 + .92 * wave) * np.clip((1.0 - r) / .24, 0, 1) ** .7 * np.clip(r / .12, 0, 1), 0)
    front = np.clip(1 - np.abs(t + .55) / .16, 0, 1) * (.75 + .5 * small) * np.clip((.97 - r) / .3, 0, 1) * np.clip(r / .12, 0, 1)
    haze = .24 * np.clip(1 - np.abs(off) / 52, 0, 1) * np.clip((.98 - r) / .3, 0, 1) * (off > 0)
    heat = np.clip(np.maximum(np.maximum(heat * .86, front), haze), 0, 1)
    return starry(gas(heat, soft(t + .8 * (small - .5), -.7, .5)), on & (r > .15), 70, 9, .3)


def spiral(n, seed, tight, sharp):
    """Two arms that wind out of the middle: brightness, and how far each place is behind the arm in front of it."""
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    wave = fbm((n, n), (8, 8), seed)
    turn = (a - tight * np.log(np.maximum(r, .02)) + .9 * (wave - .5)) % math.pi / math.pi
    return u, v, r, wave, np.clip(1 - np.abs(turn - .5) / .5, 0, 1) ** sharp, turn


def gala_galaktyka():
    n = 256
    u, v, r, wave, arm, turn = spiral(n, 91, 3.0, 1.35)
    small = fbm((n, n), (22, 22), 95)
    edge = np.clip((1 - r) / .4, 0, 1)
    heat = arm * (.4 + .95 * wave) * edge * np.clip(1.15 - .55 * r, 0, 1)
    core = np.clip(1.25 - r / .2, 0, 1) ** 1.1
    haze = .22 * np.clip(1 - r, 0, 1) ** .6 * (wave > .3)
    dust = (np.abs(turn - .72) < .07) & (r > .12) & (r < .8)
    heat = np.where(dust, heat * .35, heat)
    heat = np.clip(np.maximum(np.maximum(heat, haze), core), 0, 1) * (r < .995)
    out = gas(heat, soft(r + .7 * (small - .5), .18, .75), 9)
    warm = paint(core, [(0, 255, 150, 120, 0), (.3, 255, 170, 130, .6), (.7, 255, 226, 190, 1), (1, 255, 255, 255, 1)], 8)
    return starry(over(warm, out), (r > .16) & (r < .97) & (arm > .12), 190, 17, .22)


def gala_wir():
    """What falls into the hole: dark in the middle, and streaks that all run inwards."""
    n = 256
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    turned = ((a + 2.9 * np.log(np.maximum(r, .03))) / (2 * math.pi)) % 1
    table = noise((64, 512), (5, 34), 41)
    streak = table[np.clip((r * 63).astype(int), 0, 63), (turned * 511).astype(int)]
    fine = noise((64, 512), (7, 88), 43)[np.clip((r * 63).astype(int), 0, 63), (turned * 511).astype(int)]
    heat = soft(streak * .7 + fine * .3, .46, .82) * np.clip((1 - r) / .28, 0, 1) * np.clip((r - .1) / .14, 0, 1)
    ring = np.clip(1 - np.abs(r - .17) / .028, 0, 1)
    dark = tone(np.ones((n, n)), (9, 5, 32), 1) * np.clip((1 - r) / .5, 0, 1)[..., None]
    dark[..., :3] = np.array((9, 5, 32)) / 255
    dark[..., 3] = bands(np.clip((1 - r) / .55, 0, 1) ** .8, 6) * .84
    out = over(gas(np.maximum(heat * .92, ring), soft(np.sin(a * 2 + 3 * r), -.8, .8)), dark)
    return starry(out, (r > .22) & (r < .96) & (heat < .1), 90, 44, .2)


def gala_dziura(phase):
    """The black hole: a disc without any light, light that is bent around it, and the glowing plate in front."""
    n = 128
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    grain = noise((n, 256), (6, 24), 47)
    at = ((a / (2 * math.pi) + phase * .25) * 256).astype(int) % 256
    veil = grain[np.clip((r * n * .9).astype(int), 0, n - 1), at]
    bright = .9 + .16 * np.cos(a - math.pi)  # the side that turns towards the viewer
    bent = np.clip(1 - np.abs(r - .49) / .105, 0, 1) ** .75 * (.6 + .55 * veil) * bright * np.where(v < 0, 1.05, .78)
    photon = np.clip(1 - np.abs(r - .405) / .026, 0, 1)
    glow = .36 * np.clip(1 - (r - .5) / .46, 0, 1) ** 1.6 * (r > .4)
    halo = over(paint(np.clip(np.maximum(bent, photon), 0, 1), HOT, 9), gas(glow, soft(u, -.5, .5), 9))
    hole = tone(r < .39, (4, 2, 14), 1)
    line = .055 * np.clip(1 - np.abs(u) / .99, 0, 1) ** .55
    lane = (v - .05) / np.maximum(line, 1e-3)
    flow = noise((16, 256), (3, 30), 53)[np.clip(((lane + 1) * 7.9).astype(int), 0, 15), (((np.sign(u) * np.abs(u) ** .8) * .5 + phase * .25) * 256).astype(int) % 256]
    plate = np.where(np.abs(lane) < 1, np.clip(1.12 - .62 * np.abs(u) ** 1.3 - .32 * np.abs(lane) + .4 * (flow - .5), 0, 1) * (np.abs(u) < .985), 0)
    return over(paint(plate, HOT, 9), over(hole, halo))


def gala_pas():
    """A belt of rubble, seen from above."""
    n = 192
    u, v = grid(n)
    r = np.hypot(u, v)
    rng = np.random.default_rng(29)
    out = gas(.3 * np.clip(1 - np.abs(r - .84) / .13, 0, 1) * (.5 + fbm((n, n), (12, 12), 30)), soft(u, -.6, .6), 6)
    stones = np.zeros((n, n, 4))
    for _ in range(150):
        a, away, size = rng.uniform(0, 2 * math.pi), np.clip(rng.normal(.84, .055), .7, .98), rng.uniform(.01, .034)
        x, y = math.cos(a) * away, math.sin(a) * away
        d = np.maximum(np.abs(u - x) * rng.uniform(.7, 1.2), np.abs(v - y) * rng.uniform(.7, 1.2)) / size
        side = np.maximum((u - x) / size, (v - y) / size)
        lit = np.where(side > .45, .58, np.where(np.minimum(u - x, v - y) / size < -.5, 1.12, .88))
        base = np.array([(150, 138, 190), (112, 100, 156), (186, 176, 222)][rng.integers(3)]) / 255
        stones[d < 1] = np.concatenate([np.clip(base[None] * lit[d < 1][:, None], 0, 1), np.ones(((d < 1).sum(), 1))], axis=1)
    return starry(over(stones, out), np.abs(r - .84) < .12, 26, 33, .3)


def gala_orbita():
    """The way of two planets that move to the right: one stands at the top, the other follows a sixth of a circle behind."""
    n = 160
    u, v = grid(n)
    r = np.hypot(u, v)
    behind = np.degrees(np.arctan2(-u, -v)) % 360
    second = behind >= 60
    t = np.where(second, (behind - 60) / 230, behind / 90)
    line, veil = np.clip(1 - np.abs(r - .93) / .022, 0, 1), np.clip(1 - np.abs(r - .93) / .065, 0, 1)
    heat = line * np.clip(1 - t, 0, 1) ** .8 + .45 * veil * np.clip(1 - t * 1.5, 0, 1)
    return gas(np.clip(heat, 0, 1), second * 1.0)


def gala_gwiazda():
    """A star that has just been lit."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    b, c = np.abs(u), np.abs(v)
    rays = np.maximum(np.where(c < .055 * np.clip(1 - b, 0, 1) ** 1.3, 1.05 - .55 * b, 0), np.where(b < .055 * np.clip(1 - c, 0, 1) ** 1.3, 1.05 - .55 * c, 0))
    x, y = np.abs(u + v) / math.sqrt(2), np.abs(u - v) / math.sqrt(2)
    small = np.maximum(np.where(y < .04 * np.clip(1 - x / .55, 0, 1), .9 - x, 0), np.where(x < .04 * np.clip(1 - y / .55, 0, 1), .9 - y, 0))
    flame = .16 + .035 * np.sin(a * 7 + 1) + .02 * np.sin(a * 13)
    ball = np.clip(1.35 - r / flame * .62, 0, 1)
    ring = .6 * np.clip(1 - np.abs(r - .4) / .022, 0, 1)
    halo = .5 * np.clip(1 - r / .5, 0, 1) ** 1.2
    return gas(np.maximum.reduce([rays, small, ball, ring, halo]), soft(np.where(r > .33, 1, 0) + .7 * u, .1, .9))


def gala_nova():
    """A star that bursts: a thin torn shell, and threads that fly after it."""
    n = 128
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / (2 * math.pi)) % 1
    polar = lambda cells, seed: noise((64, 256), cells, seed)[np.clip((r * 63).astype(int), 0, 63), (a * 255).astype(int)]
    rough, fine, thread = polar((3, 26), 57), polar((6, 60), 58), polar((4, 84), 59)
    edge = .78 + .16 * rough + .05 * fine
    off = np.abs(r - edge)
    shell = np.clip(1 - off / (.045 + .05 * fine), 0, 1) * (.75 + .45 * rough)
    second = np.clip(1 - np.abs(r - .58 * edge) / .05, 0, 1) * .5 * soft(fine, .4, .7)
    threads = soft(thread, .52, .76) * np.clip((r - .12) / .25, 0, 1) * (r < edge) * (.45 + .5 * r)
    veil = .13 * np.clip((r - .2) / .5, 0, 1) * (r < edge) * (.6 + .8 * rough)
    core = np.clip(1.2 - r / .2, 0, 1)
    heat = np.maximum.reduce([shell, second, threads, veil, core]) * (r < .99)
    return starry(gas(heat, soft(r + .5 * (rough - .5), .4, .9)), (r < .95) & (r > .4), 34, 59, .4)


def gala_krag():
    """A wave of gas that runs over the floor."""
    n = 160
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    wave, small = fbm((n, n), (9, 9), 63), fbm((n, n), (20, 20), 65)
    front = .95 - .05 * small
    t = (front - r) / (.24 + .16 * wave)
    heat = np.where(t > 0, np.clip(1 - t, 0, 1) ** 1.1 * (.55 + .7 * wave), 0)
    heat = np.maximum(heat, np.clip(1 - np.abs(r - front + .015) / .022, 0, 1))
    return starry(gas(heat, soft(np.sin(a * 2 + .6) + .8 * (small - .5), -.6, .6)), (t > 0) & (t < .9), 40, 67, .3)


def gala_fala():
    """The same wave for the black hole, which is as wide as a house: a thin front and torn threads of gas."""
    n = 256
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    wave, small = fbm((n, n), (7, 7), 121), fbm((n, n), (34, 34), 123)
    front = .955 - .03 * wave
    t = (front - r) / (.13 + .12 * wave)
    torn = soft(np.sin(a * 23 + 9 * r + 7 * wave) * .5 + small, .55, 1.05)
    heat = np.where(t > 0, np.clip(1 - t, 0, 1) ** 1.4 * torn * .8, 0)
    heat = np.maximum(heat, np.clip(1 - np.abs(r - front) / .011, 0, 1) * (.72 + .4 * small))
    return starry(gas(heat, soft(np.sin(a * 2 + .6) + .8 * (wave - .5), -.6, .6)), (t > 0) & (t < .9), 60, 125, .4)


def gala_krater():
    """Where the comet fell."""
    n = 160
    u, v = grid(n)
    r = np.hypot(u, v)
    wave = fbm((n, n), (10, 10), 71)
    line = cracks(n, 73, 1.1, .97, (6, 9, 11, 13))
    dark = tone(np.ones((n, n)), (20, 12, 40), 1)
    dark[..., 3] = bands(np.clip((.8 - r + .3 * (wave - .5)) / .5, 0, 1), 5) * .8
    heart = np.clip(1.1 - r / .22, 0, 1) * .8
    return over(gas(np.maximum(line * np.clip(1.2 - .8 * r, 0, 1), heart), soft(r + .5 * (wave - .5), .25, .7)), dark)


def gala_ogon():
    """The tail of the comet: its head is at the top."""
    w, h = 48, 128
    u, v = plane(w, h)
    y = (v + 1) / 2
    streak = noise((h, w), (4, 12), 75)
    wide = .3 + .55 * y ** .7
    side = np.abs(u) / wide
    heat = np.clip(1 - side, 0, 1) ** .7 * (1 - y) ** .85 * (.5 + .8 * streak)
    heat = np.maximum(heat, np.clip(1.1 - np.hypot(u / .62, (y - .09) / .1), 0, 1))
    return starry(gas(heat, soft(1 - side + .4 * (streak - .5), .05, .7)), (heat > .18) & (y > .2), 16, 77, .4)


def gala_lod():
    """A piece of ice."""
    n = 32
    u, v = grid(n)
    inside = (np.abs(u) / (.42 - .1 * v) + np.abs(v) / .95) < 1
    heat = np.where(inside, np.where(u < -.06, .92, np.where(u < .16, .7, .42)) + .1 * (v < -.4), 0)
    edge = inside & (np.abs(u) / (.42 - .1 * v) + np.abs(v) / .95 > .82)
    return paint(np.where(edge, .97, heat), ICE, 9)


# ---------------------------------------------------------------- models

def rock(frm, to, patch, turn=None):
    return box(frm, to, patch, turn)


def asteroid():
    """A rock with craters and a little ice."""
    return [
        rock((3, 4, 3.5), (12.5, 12, 12.5), 0), rock((4.5, 2.4, 5), (11, 4, 11), 1), rock((4, 12, 5), (11, 13.8, 11.4), 2),
        rock((1.4, 5.4, 5), (3, 10.6, 11), 1), rock((12.5, 5, 4.6), (14.4, 11, 10.8), 0), rock((5, 5, 1.8), (11.4, 11.2, 3.5), 2),
        rock((4.4, 5.4, 12.5), (10.8, 10.8, 14.2), 1), rock((4.6, 3.6, 3), (11.6, 12.4, 13), 3, ("y", 45)),
        rock((5.6, 13.6, 6.4), (8.4, 14.1, 9.4), 4), rock((14, 6.6, 6), (14.7, 9, 8.6), 4), rock((6.4, 6.4, 1.2), (9, 9.2, 1.9), 4), rock((1, 7, 7.4), (1.5, 9, 9.6), 4),
        rock((10.6, 11.4, 3.2), (13, 13, 6), 5, ("y", 22.5)), rock((3, 3, 10.6), (5.2, 5.4, 13), 5, ("y", -22.5)),
    ]


def looks():
    """The blade begins at (16, 14) of the sprite, which is (8, -2) of the model, and is 27 long."""
    return {"reka_nebula_mglawica": ({"o": "gala_aura"}, [sheet_of("o", "z", -3, 19, -4, 28, at=8), sheet_of("o", "x", -3, 19, -4, 28, at=8)])}


def models():
    made = {}
    for name in ("gala_ramie", "gala_galaktyka", "gala_wir", "gala_pas", "gala_orbita", "gala_krag", "gala_fala", "gala_krater"):
        made[name] = ({"t": name}, flat("t"))
    mirrored = flat("t")
    for side in mirrored[0]["faces"].values():
        side["uv"] = [16 - side["uv"][0], side["uv"][1], 16 - side["uv"][2], side["uv"][3]]
    made["gala_ramie_l"] = ({"t": "gala_ramie"}, mirrored)
    made["gala_smuga"] = ({"t": "gala_smuga"}, swath("t"))
    for name in ("gala_oblok_r", "gala_oblok_n", "gala_gwiazdka", "gala_rana", "gala_blysk", "gala_planeta_a", "gala_planeta_b", "gala_planeta_c", "gala_dziura", "gala_gwiazda", "gala_nova", "gala_lod"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    made["gala_ogon"] = ({"t": "gala_ogon"}, crossed("t", .3))
    made["gala_ogon_bok"] = ({"t": "gala_ogon_bok"}, *alongside("t", 3.0, 1.0))  # the same tail, seen from the side
    made["gala_skala"] = ({"s": "gala_kamien"}, asteroid())
    return made


PICTURES = {
    "gala_smuga": (gala_smuga, 1, 1), "gala_oblok_r": (gala_oblok(0), 1, 1), "gala_oblok_n": (gala_oblok(1), 1, 1), "gala_gwiazdka": (gala_gwiazdka, 1, 1), "gala_rana": (gala_rana, 1, 1), "gala_blysk": (gala_blysk, 1, 1),
    "gala_aura": (gala_aura, 4, 2), "gala_ramie": (gala_ramie, 1, 1), "gala_galaktyka": (gala_galaktyka, 1, 1), "gala_wir": (gala_wir, 1, 1), "gala_dziura": (gala_dziura, 4, 2), "gala_pas": (gala_pas, 1, 1), "gala_orbita": (gala_orbita, 1, 1),
    "gala_gwiazda": (gala_gwiazda, 1, 1), "gala_nova": (gala_nova, 1, 1), "gala_krag": (gala_krag, 1, 1), "gala_fala": (gala_fala, 1, 1), "gala_krater": (gala_krater, 1, 1), "gala_ogon": (gala_ogon, 1, 1), "gala_ogon_bok": (lambda: np.rot90(gala_ogon(), 3), 1, 1), "gala_lod": (gala_lod, 1, 1),
    "gala_planeta_a": (planet(80, .48, SUNSET, storm, 101, (.6, .97, 0.0), 20), 1, 1), "gala_planeta_b": (planet(80, .44, DEEP, swirl, 103, (.56, .94, .1), -24), 1, 1), "gala_planeta_c": (planet(48, .92, MOON, craters, 105), 1, 1),
    "gala_kamien": (lambda: swatches([(128, 116, 170), (98, 86, 142), (152, 140, 196), (112, 100, 156), (52, 42, 92), (150, 226, 255)], .1, 107), 1, 1),
}
