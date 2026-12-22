"""Shapes of the ocean trident (Nereus). See `legendy_attacks.py`.

The idea: the sea comes along. Every blow moves a body of water: jets from the three prongs, a curtain that hangs on the
blade and falls, a whirlpool, geysers, a tide, and at last a wave with the shadow of a whale in it. Water is deep blue
with flat lighter bands, foam is almost white and always sits on the edge that moves. What the water throws out (fish,
shells, starfish) is coral red like the coral on the shaft.
"""

import math

import numpy as np

from legendy_attack_kit import (LEAN, TURN, UPRIGHT, alongside, bands, blur, box, fbm, flat, grid, noise, over, paint, plane, puff, ribbon,
                                sheet_of, shining, soft, standing, strip, swatches, swath, swept, tone)

# A body of water, light on it, and foam.
WATER = ((0, 6, 34, 92, 0), (.14, 8, 52, 128, .55), (.34, 16, 92, 176, .8), (.56, 38, 146, 220, .9), (.78, 112, 210, 246, .96),
         (.9, 206, 246, 255, 1), (1, 252, 255, 255, 1))
FOAM = ((0, 120, 196, 226, 0), (.2, 146, 214, 238, .55), (.45, 188, 234, 248, .85), (.7, 228, 250, 255, 1), (1, 255, 255, 255, 1))
GLOW = ((0, 0, 70, 130, 0), (.16, 0, 112, 176, .35), (.4, 40, 176, 226, .75), (.65, 120, 224, 250, .95), (1, 246, 255, 255, 1))
DEEP = (7, 30, 74)


def caustics(shape, cells, seed, scroll=0.0, thin=.09):
    """The net of light on water: where two slow noises are equal."""
    a, b = fbm(shape, cells, seed, scroll), fbm(shape, cells, seed + 7, -scroll)
    return soft(thin - np.abs(a - b), 0, thin * .8)


def woda_struga(phase=0.0):
    """A jet, seen from above; it runs towards the top. Its edges are torn, drops fly beside it."""
    w, h = 48, 96
    u, v = plane(w, h)
    torn = fbm((h, w), (8, 3), 3, -phase)
    side = np.where(u < 0, noise((h, w), (9, 2), 11, -phase), noise((h, w), (9, 2), 19, -phase))
    half = .4 + .3 * side
    body = soft(half - np.abs(u), 0, .06)
    heat = body * (.5 + .34 * np.round((1 - np.abs(u) / .7) * 3) / 3 + .12 * np.round(torn * 3) / 3)
    streak = soft(.1 - np.abs(u - .3 * (noise((h, w), (4, 2), 31, -phase) - .5)), 0, .05)
    edge = body * soft(np.abs(u) - half + .15, 0, .06)
    heat = np.maximum(heat, np.maximum(streak * body, edge * .92))
    drops = (np.abs(u) > half + .05) * (np.abs(u) < .95) * soft(fbm((h, w), (16, 8), 44, -phase), .7, .76)
    return paint(np.maximum(heat, drops * .8), WATER, 9)


def woda_lina(phase=0.0):
    """A rope of water: two strands twisted around each other, two turns to the length of the model."""
    w, h = 48, 96
    u, v = plane(w, h)
    heat = np.zeros((h, w))
    for k in (0, 1):
        turn = TURN * (v + phase) + k * math.pi
        x, near = .42 * np.sin(turn), .5 + .5 * np.cos(turn)
        strand = np.abs(u - x)
        heat = np.maximum(heat, soft(.3 - strand, 0, .06) * (.34 + .3 * near) + soft(.12 - np.abs(u - x + .08), 0, .06) * (.2 + .34 * near))
    drops = (np.abs(u) > .66) * soft(fbm((h, w), (12, 6), 21, -phase), .72, .78) * .7
    return paint(np.maximum(heat, drops), WATER, 9)


def woda_zaslona(phase=0.0):
    """A curtain of falling water: a lip of foam on top, below it strands that end at different heights."""
    w, h = 128, 96
    u, v = plane(w, h)
    down = (v + 1) / 2
    lanes = noise((h, w), (1, 26), 4)
    fall = noise((h, w), (5, 30), 8, phase)
    ends = .66 + .34 * noise((h, w), (1, 13), 15)
    lip = .07 + .035 * np.sin(u * 13 + TURN * phase) + .03 * noise((h, w), (1, 9), 23)
    body = (down > lip - .04) & (down < ends)
    heat = np.where(body, .3 + .28 * np.round(lanes * 3) / 3 + .22 * np.round(fall * 2) / 2, 0)
    bright = body * soft(fall * .6 + lanes * .5, .74, .8) * .9
    foam = soft(.075 - np.abs(down - lip - .05), 0, .03) * (.75 + .25 * fall)
    tears = (down > ends - .05) * (down < ends + .1) * soft(noise((h, w), (12, 40), 33, phase), .66, .72) * .85
    fade = np.clip((1 - np.abs(u)) / .1, 0, 1)
    out = paint(np.maximum.reduce([heat, bright, tears]), WATER, 9)
    out[..., 3] *= fade
    top = paint(foam, FOAM, 6)
    top[..., 3] *= fade
    return over(top, out)


def woda_smuga():
    """The way of the trident through the air: three streams, one for each prong, foam on the outer one."""
    n = 176
    u, v, r, t = swept(n, 156)
    alive = (t > 0) & (t < 1)
    age = np.clip(1 - t, 0, 1)
    wave = .012 * np.sin(np.degrees(np.arctan2(u, v)) / 7)
    heat = np.zeros((n, n))
    for middle, wide, power in ((.9, .06, 1), (.76, .05, .82), (.62, .04, .7)):
        off = np.abs(r - middle - wave)
        heat = np.maximum(heat, soft(wide * (.35 + .65 * age) - off, 0, .02) * power * (.45 + .4 * age))
    sheet = np.where((r > .5) & (r < .95), (.16 + .2 * np.round(fbm((n, n), (14, 14), 5) * 3) / 3) * age, 0)
    foam = soft(.03 + .02 * fbm((n, n), (24, 24), 9) - np.abs(r - .955 - wave), 0, .02) * (.5 + .5 * age)
    out = paint(np.where(alive, np.maximum(heat, sheet), 0), WATER, 9)
    return over(paint(np.where(alive, foam, 0), FOAM, 6), out)


def spiral(r, a, arms, wind):
    return ((a / TURN * arms + wind * np.log(np.maximum(r, .03))) % 1)


def woda_wir():
    """A whirlpool from above: bands of water that wind into a dark throat, foam on their edges."""
    n = 192
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    lane = spiral(r, a, 3, 1.25)
    rim = .93 + .03 * np.sin(5 * a) + .02 * np.sin(9 * a + 2)
    inside = r < rim
    heat = np.where(inside, .22 + .4 * lane * soft(r, .1, .5) + .1 * np.round(fbm((n, n), (12, 12), 6) * 3) / 3, 0)
    foam = np.where(inside, soft(lane, .8, .93) * soft(r, .16, .3) * (.6 + .4 * noise((n, n), (18, 18), 12)), 0)
    foam = np.maximum(foam, soft(.035 - np.abs(r - rim + .02), 0, .02))
    throat = tone(soft(.3 - r, 0, .24) * .85, DEEP)
    out = over(throat, paint(heat, WATER, 9))
    return over(paint(foam, FOAM, 6), out)


def woda_kaluza(phase=0.0):
    """A puddle: a dark pool with a light rim, rings that run outwards and a few glints."""
    n = 128
    u, v = grid(n)
    r, a, w = np.hypot(u, v), np.arctan2(v, u), phase * TURN
    edge = .82 + .05 * np.sin(3 * a + .6) + .035 * np.sin(5 * a + 2) + .02 * np.sin(8 * a - w)
    inside = r < edge
    broken = soft(fbm((n, n), (10, 10), 27), .4, .5)
    ring = soft(.5 + .5 * np.sin(r * 21 - w), .88, .97) * soft(r, .08, .2) * soft(edge - r, .06, .2) * broken
    # Glints lie in the bow of the rim, on the side the light comes from.
    glint = soft(.02 - np.abs(r - edge + .15), 0, .012) * soft(np.cos(a + 2.2), .72, .86) + soft(.014 - np.abs(r - edge + .22), 0, .01) * soft(np.cos(a + 2.0), .9, .96)
    heat = np.where(inside, .27 + .12 * np.round(fbm((n, n), (8, 8), 2) * 2) / 2 + .1 * np.round((1 - r / edge) * 2) / 2 * -1 + .06, 0)
    heat = np.maximum(heat, np.where(inside, np.maximum(ring * .66, glint * .95), 0))
    heat = np.maximum(heat, soft(.035 - np.abs(r - edge), 0, .02) * .92)
    return paint(heat, WATER, 9)


def woda_mokro():
    """The floor after the water has gone: only a dark shine with a few lights and a thin line of foam where it ended."""
    n = 160
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    edge = .86 + .05 * np.sin(4 * a + 1) + .04 * np.sin(7 * a) + .03 * fbm((n, n), (10, 10), 3)
    inside = soft(edge - r, 0, .03)
    holes = soft(fbm((n, n), (9, 9), 14), .66, .74) * soft(r, .45, .9)
    dark = tone(inside * (1 - holes) * .46, (10, 44, 86))
    light = caustics((n, n), (6, 6), 21, 0, .05) * inside * (1 - holes) * .62
    foam = soft(.022 - np.abs(r - edge + .015), 0, .014) * soft(fbm((n, n), (20, 20), 30), .42, .5)
    return over(paint(np.maximum(foam * .8, light), FOAM, 6), dark)


def woda_krag():
    """A ripple: a ring of water with a crown of foam, torn on the outside."""
    n = 176
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    wave = .012 * np.sin(11 * a) + .01 * np.sin(17 * a + 1)
    out = .88 + wave
    band = (r < out) & (r > out - .2)
    heat = np.where(band, .26 + .5 * soft(r, out - .2, out), 0)
    second = soft(.02 - np.abs(r - .58 - wave), 0, .014) * .62
    foam = soft(.035 + .03 * fbm((n, n), (26, 26), 8) - np.abs(r - out), 0, .02)
    drops = (r > out + .03) * (r < .99) * soft(fbm((n, n), (30, 30), 18), .7, .76)
    return over(paint(np.maximum(foam, drops * .8), FOAM, 6), paint(np.maximum(heat, second), WATER, 9))


def woda_slup(phase=0.0):
    """A geyser: a column of water that shoots up, thick at the foot, with a head of foam that falls over to both sides."""
    w, h = 96, 160
    u, v = plane(w, h)
    up = (1 - v) / 2
    rise = lambda cells, seed: noise((h, w), cells, seed, -phase)
    half = .3 + .16 * np.clip(1 - up / .24, 0, 1) ** 2 + .05 * rise((7, 3), 5) + .18 * soft(up, .72, .9)
    body = soft(half - np.abs(u), 0, .05) * (up < .93 - .5 * u * u)
    lanes = np.round(rise((3, 14), 9) * 3) / 3
    heat = body * (.34 + .24 * (1 - np.abs(u) / half) + .26 * lanes)
    heat = np.maximum(heat, body * soft(rise((4, 20), 17), .74, .8) * .9)
    foam = np.zeros((h, w))
    rng = np.random.default_rng(7)
    for k in range(26):
        side = -1 if k % 2 else 1
        out = rng.uniform(0, .82)
        x, y = side * out, .95 - .34 * out ** 2 - .05 * math.sin(TURN * (phase + k / 26)) - rng.uniform(0, .07)
        size = rng.uniform(.1, .2) * (1 - .35 * out)
        d = np.hypot((u - x), (up - y) * h / w * .9)
        foam = np.maximum(foam, np.where(d < size, .7 + .3 * np.clip((up - y) * 7 + .3, -1, 1), 0))
    for k in range(9):  # and at its foot
        x = -.8 + .2 * k
        d = np.hypot(u - x, (up - .03) * h / w)
        foam = np.maximum(foam, np.where(d < .13 + .05 * math.sin(TURN * phase + k * 2), .82, 0))
    spray = (np.abs(u) > half) * (np.abs(u) < .95) * soft(noise((h, w), (30, 18), 41, phase), .78, .84) * soft(up, .1, .6) * .9
    return over(paint(np.maximum(foam, spray), FOAM, 6), paint(heat, WATER, 9))


def woda_plusk():
    """A splash that stands on the ground: a crown of water with drops over its points."""
    w, h = 112, 80
    u, v = plane(w, h)
    up = (1 - v) / 2
    heat, foam = np.zeros((h, w)), np.zeros((h, w))
    rng = np.random.default_rng(12)
    for k in range(11):
        foot = -.62 + 1.24 * k / 10
        lean, tall = foot * rng.uniform(.4, .62), rng.uniform(.42, .74) * (1.1 - .45 * abs(foot))
        s = np.clip(up / tall, 0, 1)
        x = foot + lean * s ** 1.3
        thick = .115 * (1 - s) ** .7 + .012
        on = up < tall
        heat = np.maximum(heat, np.where(on, soft(thick - np.abs(u - x), 0, .02) * (.42 + .5 * s), 0))
        for drop in range(2):
            far = tall + .1 + .13 * drop + rng.uniform(0, .05)
            px = foot + lean * (far / tall) ** 1.3
            foam = np.maximum(foam, soft(.04 - .011 * drop - np.hypot(u - px, (up - far) * h / w * 1.0), 0, .014))
    base = soft(.13 * np.clip(1 - np.abs(u) ** 2, 0, 1) ** .5 - up, 0, .03)
    heat = np.maximum(heat, base * .55)
    foam = np.maximum(foam, soft(.05 - np.abs(up - .13 * np.clip(1 - np.abs(u) ** 2, 0, 1) ** .5), 0, .03) * .8 * (np.abs(u) < .97))
    return over(paint(foam, FOAM, 6), paint(heat, WATER, 9))


def woda_krople():
    """Drops thrown out in all directions, each with a tail that points back to the middle."""
    n = 128
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / TURN) % 1
    rng = np.random.default_rng(5)
    heat = np.zeros((n, n))
    for k in range(19):
        middle, far, size = (k + rng.uniform(-.3, .3)) / 19, rng.uniform(.46, .93), rng.uniform(.03, .062)
        off = np.abs((a - middle + .5) % 1 - .5) * TURN * np.maximum(r, .05)
        s = np.clip((r - far * .35) / (far * .65), 0, 1)
        heat = np.maximum(heat, np.where((r > far * .35) & (r < far), soft(size * s ** 1.6 - off, 0, .014) * (.4 + .5 * s), 0))
        d = np.hypot(u - math.cos(middle * TURN) * far, v - math.sin(middle * TURN) * far)
        heat = np.maximum(heat, soft(size - d, 0, .014) * .8)
        heat = np.maximum(heat, soft(size * .4 - np.hypot(u - math.cos(middle * TURN) * far + size * .25, v - math.sin(middle * TURN) * far + size * .25), 0, .01))
    core = np.clip(1 - r / .24, 0, 1)
    return paint(np.maximum(heat, core), GLOW, 9)


def woda_babel():
    """A bubble: a thin bright skin, a window of light at the top left."""
    n = 48
    u, v = grid(n)
    r = np.hypot(u, v)
    skin = soft(.1 - np.abs(r - .8), 0, .06) * (.62 + .38 * np.clip(-(u + v), -1, 1))
    inside = (r < .8) * (.16 + .16 * soft(r, .4, .8))
    light = soft(.17 - np.hypot(u + .34, (v + .38) * 1.2), 0, .06)
    small = soft(.08 - np.hypot(u - .3, v - .42), 0, .05) * .7
    return paint(np.maximum.reduce([skin, inside, light, small]), GLOW, 9)


def woda_blask():
    """The flash of a hit: light broken by water into rays of different length, with a soft heart."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / TURN) % 1
    rng = np.random.default_rng(3)
    heat = np.zeros((n, n))
    for k in range(9):
        middle, far, thick = (k + rng.uniform(-.28, .28)) / 9, rng.uniform(.55, .97), rng.uniform(.1, .17)
        off = np.abs((a - middle + .5) % 1 - .5) * TURN * r
        heat = np.maximum(heat, soft(thick * np.clip(1 - r / far, 0, 1) ** .9 - off, 0, .03) * (1 - .45 * r))
    core = np.clip(1.3 - r / .3, 0, 1)
    halo = np.clip(1 - r / .6, 0, 1) * .42
    return paint(np.maximum.reduce([heat, core, halo]), GLOW, 9)


def woda_tafla(phase=0.0):
    """The skin of a wave, from its foamy crest (top) down to its foot: strands of water that are pulled upwards."""
    w, h = 192, 96
    u, v = plane(w, h)
    down = (v + 1) / 2
    x = np.arange(w) / w
    lanes = noise((h, w), (2, 34), 3)
    pull = noise((h, w), (5, 40), 9, -phase)
    light = caustics((h, w), (4, 12), 17, -phase, .06)
    heat = .2 + .34 * (1 - down) + .16 * np.round(lanes * 3) / 3 + .14 * np.round(pull * 2) / 2
    heat = np.maximum(heat, light * .74 * (1 - .4 * down))
    crest = .15 + .06 * np.sin(x * TURN * 5 + 1)[None, :] + .05 * noise((h, w), (1, 21), 29)
    fingers = noise((h, w), (2, 44), 37, -phase) * .32
    foam = soft(crest + fingers - down, 0, .05) * (.72 + .28 * noise((h, w), (10, 60), 43, -phase))
    foot = soft(down - .985 + .06 * noise((h, w), (1, 26), 51) ** 1.6, 0, .02) * .9
    out = paint(heat, WATER, 9)
    out[..., 3] = np.where(foam > 0, 1, .86)
    return over(paint(np.maximum(foam, foot), FOAM, 6), out)


def woda_czolo(phase=0.0):
    """The hollow face of a wave, from under its curl (top) down to its foot: thin water with the light behind it. It is
    always in the shade of the curl, so it is painted in stronger colours than the rest."""
    w, h = 192, 96
    u, v = plane(w, h)
    down = (v + 1) / 2
    pull = noise((h, w), (4, 46), 9, -phase)
    lanes = noise((h, w), (2, 30), 3)
    heat = .92 - .62 * down ** .7 + .12 * (np.round(pull * 3) / 3 - .5) + .1 * (np.round(lanes * 3) / 3 - .5)
    strand = soft(.05 - np.abs(noise((h, w), (3, 52), 21, -phase) - .5), 0, .03) * (1 - .6 * down)
    glass = ((0, 0, 60, 150, .92), (.25, 0, 104, 206, .94), (.5, 14, 160, 246, .96), (.75, 60, 224, 255, 1), (1, 170, 255, 255, 1))
    out = paint(np.clip(np.maximum(heat, strand * .98), .02, 1), glass, 9)
    foam = soft(.07 + .05 * noise((h, w), (1, 40), 51) - (1 - down), 0, .03)
    return over(paint(foam, FOAM, 6), out)


def woda_piana(phase=0.0):
    """The edge of water that runs over the floor, seen from above: foam in front (top), behind it thin water that ends."""
    w, h = 160, 64
    u, v = plane(w, h)
    back = (v + 1) / 2
    x = np.arange(w) / w * TURN
    edge = .16 + .07 * np.sin(3 * x)[None, :] + .05 * np.sin(7 * x + 1)[None, :] + .03 * noise((h, w), (1, 30), 5)
    on = back > edge
    bubbles = fbm((h, w), (8, 26), 12, phase)
    foam = np.where(on, soft(.17 + .15 * bubbles - (back - edge), 0, .05), 0)
    lace = np.where(on, soft(.055 - np.abs(bubbles - .5), 0, .04) * soft(1 - back, 0, .8) * .75, 0)
    water = np.where(on, (.44 - .3 * back) * soft(1 - back, 0, .4), 0)
    fade = np.clip((1 - np.abs(u)) / .06, 0, 1)
    out = over(paint(np.maximum(foam, lace), FOAM, 6), paint(water, WATER, 9))
    out[..., 3] *= fade
    return out


def woda_wieloryb():
    """The shadow of a whale that swims in the wave, its head on the left."""
    w, h = 160, 80
    u, v = plane(w, h)
    x, y = u, v * h / w
    t = np.clip((x + .92) / 1.5, 0, 1)
    top, belly = -.02 - .2 * np.sin(t ** .62 * math.pi) ** .8, .04 + .15 * np.sin(t ** .8 * math.pi) ** .9
    drift = .05 * np.sin(t * 3)
    body = (x > -.93) & (x < .58) & (y > top + drift) & (y < belly + drift)
    tail = (x > .5) & (x < .66) & (np.abs(y - .02 - .05 * np.sin(3)) < .035 + .02 * (x - .5))
    fluke = np.abs(y - .02) < np.where((x > .62) & (x < .92), .24 * np.sin(np.clip((x - .6) / .34, 0, 1) * math.pi * .62), 0)
    notch = np.abs(y - .02) < np.clip((x - .8) * .7, 0, 1)
    fin = (x > -.42) & (x < -.08) & (y > .1) & (y < .1 + .24 * np.clip(1 - np.abs((x + .1 - (y - .1) * .9) / .16), 0, 1))
    hump = (x > .16) & (x < .34) & (y < 0) & (y > top + drift - .05 * np.clip(1 - np.abs((x - .27) / .08), 0, 1))
    shape = (body | tail | (fluke & ~notch) | fin | hump).astype(float)
    ink = tone(blur(shape, .8), (4, 20, 58), .82)
    lines = np.zeros_like(shape)
    for k in range(4):  # folds of the throat
        lines = np.maximum(lines, soft(.008 - np.abs(y - drift - belly + .03 + .028 * k), 0, .006) * (x < -.12 - .06 * k) * (x > -.86) * shape)
    eye = soft(.017 - np.hypot(x + .6, y - .03), 0, .01)
    rim = np.clip(shape - blur(shape, 1.4), 0, 1) * 1.1
    return over(paint(np.maximum.reduce([lines * .5, eye * .9, rim * .55]), GLOW, 9), ink)


# ---------------------------------------------------------------- what the water throws out

CORAL, ROSE, CREAM, WHITE, BLUE, NAVY, SAND, BLACK = range(8)


def woda_zycie():
    return swatches(((255, 104, 92), (255, 158, 140), (255, 226, 204), (255, 255, 255), (60, 170, 226), (24, 62, 122), (246, 196, 110), (18, 24, 40)), .06, 9)


def fish():
    """A small fish, its head ahead."""
    return [box((6.6, 5.4, 3), (9.4, 10.6, 10), CORAL), box((6.9, 6.2, 1.4), (9.1, 9.8, 3.2), ROSE), box((6.5, 5.3, 4.6), (9.5, 10.7, 5.8), CREAM), box((6.5, 5.6, 7.6), (9.5, 10.4, 8.6), CREAM),
            box((7.2, 6.6, 10), (8.8, 9.4, 11.6), CORAL), box((7.6, 7.4, 11), (8.4, 11.6, 14), ROSE, turn=("x", 30), origin=(8, 8, 11.4)), box((7.6, 4.4, 11), (8.4, 8.6, 14), ROSE, turn=("x", -30), origin=(8, 8, 11.4)),
            box((7.6, 10.4, 5), (8.4, 12.4, 8.6), ROSE, turn=("x", -14), origin=(8, 10.4, 7)), box((6.3, 8.2, 2.4), (9.7, 9.2, 3.4), BLACK),
            box((9.2, 6.6, 6), (11.4, 7.2, 8), ROSE, turn=("z", -24), origin=(9.2, 7, 7)), box((4.6, 6.6, 6), (6.8, 7.2, 8), ROSE, turn=("z", 24), origin=(6.8, 7, 7))]


def starfish():
    """A starfish that lies flat."""
    parts = [box((6.2, 7.2, 6.2), (9.8, 9.2, 9.8), CORAL), box((6.6, 7.1, 6.6), (9.4, 9.4, 9.4), ROSE, turn=("y", 45))]
    for k in range(5):
        parts += [box((6.7, 7.3, 1.8), (9.3, 8.9, 7), CORAL, turn=("y", 72 * k)), box((7.4, 8.7, 2.8), (8.6, 9.3, 7), SAND, turn=("y", 72 * k)), box((7.1, 7.4, .6), (8.9, 8.7, 2), ROSE, turn=("y", 72 * k))]
    return parts


def shell():
    """A scallop, its fan ahead."""
    parts = [box((6, 7, 10.6), (10, 9, 12.4), SAND)]
    for k, angle in enumerate((-52, -26, 0, 26, 52)):
        parts.append(box((6.9, 7.2 + .05 * k, 3.2 + abs(angle) * .03), (9.1, 8.9 + .05 * k, 11), CREAM if k % 2 else ROSE, turn=("y", -angle), origin=(8, 8, 11.4)))
    return parts


# ---------------------------------------------------------------- the wave

# The outline of a wave that runs ahead (-z), in pixels: from the tip of its curl over the inner face down to the foot,
# and from the crest down its back. A sheet that leans more than 45 degrees counts as a wall for the game and gets less
# light, so the back is nowhere steeper than that.
FACE = ((.8, 11.4), (1.2, 13.0), (3.4, 13.9), (5.5, 13.2), (6.9, 11.2), (7.4, 8.4), (6.8, 5.6), (5.0, 2.9), (1.6, .4))
SPINE = ((1.2, 13.0), (3.4, 15.1), (5.8, 15.4), (8.6, 14.0), (11.4, 11.4), (14.2, 8.7), (17.0, 6.1), (20.0, 3.8), (23.6, 1.9), (29.0, .2))


def skin(texture, outline, wide=24.0):
    """Sheets along an outline, as wide as the model may be; the picture runs down it once."""
    size = [math.hypot(z1 - z0, y1 - y0) for (z0, y0), (z1, y1) in zip(outline, outline[1:])]
    parts, done, whole = [], 0.0, sum(size)
    for ((z0, y0), (z1, y1)), long in zip(zip(outline, outline[1:]), size):
        z, y = (z0 + z1) / 2, (y0 + y1) / 2
        angle = math.degrees(math.atan2(-(y1 - y0), z1 - z0))
        # A sheet that would stand on its head is laid the other way round, picture and all.
        v0, v1 = done / whole * 16, (done + long) / whole * 16
        if angle > 90 or angle < -90:
            angle, v0, v1 = angle - math.copysign(180, angle), v1, v0
        sheet = sheet_of(texture, "y", 8 - wide, 8 + wide, z - long / 2 - .06, z + long / 2 + .06, at=y, uv=(0, v0, 16, v1), turn=("x", round(angle, 3)), origin=(8, y, z))
        parts.append(sheet)
        done += long
    return parts


def wave():
    """The whole wave, standing on the ground: its hollow face and its back."""
    stand = lambda outline: [(z, y + 8) for z, y in outline]
    return skin("f", stand(FACE)) + skin("t", stand(SPINE))


PICTURES = {
    "woda_struga": (woda_struga, 4, 1),
    "woda_lina": (woda_lina, 4, 1),
    "woda_zaslona": (woda_zaslona, 4, 1),
    "woda_smuga": (woda_smuga, 1, 0),
    "woda_wir": (woda_wir, 1, 0),
    "woda_kaluza": (woda_kaluza, 4, 2),
    "woda_mokro": (woda_mokro, 1, 0),
    "woda_krag": (woda_krag, 1, 0),
    "woda_slup": (woda_slup, 4, 1),
    "woda_plusk": (woda_plusk, 1, 0),
    "woda_krople": (woda_krople, 1, 0),
    "woda_babel": (woda_babel, 1, 0),
    "woda_blask": (woda_blask, 1, 0),
    "woda_tafla": (woda_tafla, 4, 2),
    "woda_czolo": (woda_czolo, 4, 2),
    "woda_piana": (woda_piana, 4, 3),
    "woda_wieloryb": (woda_wieloryb, 1, 0),
    "woda_chmura": (lambda: puff(64, 6, FOAM), 1, 0),
    "woda_zycie": (woda_zycie, 1, 0),
}


def crossed(texture, wide):
    """A long picture on two sheets that cross along the way ahead, so it shows from every side; `wide` in blocks."""
    half = 8 * wide
    return [sheet_of(texture, "y", 8 - half, 8 + half, 0, 16, turn=("z", a)) for a in (LEAN, -LEAN)]


def models():
    made = {name: ({"t": name}, flat("t")) for name in ("woda_wir", "woda_kaluza", "woda_mokro", "woda_krag")}
    made["woda_smuga"] = ({"t": "woda_smuga"}, swath("t"))
    made["woda_piana"] = ({"t": "woda_piana"}, [sheet_of("t", "y", -12, 28, 0, 16)])
    for name in ("woda_krople", "woda_babel", "woda_blask", "woda_chmura"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    # These stand on the ground.
    made["woda_slup"] = ({"t": "woda_slup"}, standing("t", 3.2, 12.8, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["woda_plusk"] = ({"t": "woda_plusk"}, standing("t", -3.2, 19.2, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["woda_zaslona"] = ({"t": "woda_zaslona"}, standing("t", -2.67, 18.67, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["woda_wieloryb"] = ({"t": "woda_wieloryb"}, strip("t", 2, .9), UPRIGHT)
    made["woda_struga"] = ({"t": "woda_struga"}, crossed("t", .25))
    made["woda_lina"] = ({"t": "woda_lina"}, crossed("t", .25))
    made["woda_fala"] = ({"t": "woda_tafla", "f": "woda_czolo"}, wave())
    for name, parts in (("woda_rybka", fish), ("woda_rozgwiazda", starfish), ("woda_muszla", shell)):
        made[name] = ({"s": "woda_zycie"}, parts())
    return made
